package fun.bm.lophine.carpet;

import ca.spottedleaf.moonrise.common.util.TickThread;
import carpet.CarpetSettings;
import carpet.fakes.ChunkHolderInterface;
import carpet.fakes.SimpleEntityLookupInterface;
import carpet.script.exception.InternalExpressionException;
import carpet.script.external.Vanilla;
import fun.bm.lophine.carpet.command.CarpetCommandFeedback;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.papermc.paper.threadedregions.RegionizedServer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A plain superflat generator can reconstruct the entire terrain of a chunk
 * without consuming a neighbor, merging structures or running decoration.
 * Keep the live holder and its storage streams. Refuse all other generators.
 */
@ExtendModule(module = "carpet", part = "carpet")
public final class CarpetChunkReset {
    // Bound synchronous work independently of the number of blocks that differ.
    public static final int MAX_CHUNKS = 8;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

    private CarpetChunkReset() {
    }

    private record Change(BlockPos pos, BlockState before, BlockState after) {}

    private static InternalExpressionException denied(String reason) {
        return new InternalExpressionException("reset_chunk: " + reason);
    }

    public static Map<String, Integer> request(CommandSourceStack source, List<ChunkPos> positions) {
        if (!Commands.LEVEL_OWNERS.check(source.permissions()) || !Vanilla.ServerPlayer_canScriptACE(source)) {
            throw denied("requires owner and script permissions");
        }
        ServerLevel world = source.getLevel();
        if (positions.isEmpty() || positions.size() > MAX_CHUNKS) throw denied("expected 1 to " + MAX_CHUNKS + " chunks");
        ChunkPos first = positions.getFirst();
        if (TickThread.isTickThreadFor(world, first)) {
            return Vanilla.ChunkMap_regenerateChunkRegion(world.getChunkSource().chunkMap, positions);
        }
        if (!RegionizedServer.isGlobalTickThread() || source.source != source.getServer() || source.getEntity() != null) {
            throw denied("the source must own the target region");
        }
        // Only an unbound server command may transfer. Retain the exact resident identities,
        // so unloading/reloading between submission and execution cannot retarget the request.
        List<ChunkPos> targets = List.copyOf(new LinkedHashSet<>(positions));
        List<LevelChunk> chunks = new ArrayList<>(targets.size());
        for (ChunkPos pos : targets) {
            LevelChunk chunk = world.getChunkSource().getChunkAtIfLoadedImmediately(pos.x(), pos.z());
            if (chunk == null) throw denied("target is not loaded");
            chunks.add(chunk);
        }
        world.moonrise$getChunkTaskScheduler().scheduleChunkTask(first.x(), first.z(), () -> {
            try {
                for (int i = 0; i < targets.size(); i++) {
                    ChunkPos pos = targets.get(i);
                    if (world.getChunkIfLoadedImmediately(pos.x(), pos.z()) != chunks.get(i)) throw denied("target changed");
                }
                var report = Vanilla.ChunkMap_regenerateChunkRegion(world.getChunkSource().chunkMap, targets);
                CarpetCommandFeedback.send(source, Component.literal("reset_chunk " + report), false);
            } catch (InternalExpressionException failure) {
                CarpetCommandFeedback.send(source, Component.literal(failure.getMessage()), true);
            } catch (RuntimeException failure) {
                CarpetSettings.LOG.error("Scarpet chunk reset failed", failure);
                CarpetCommandFeedback.send(source, Component.literal("reset_chunk failed"), true);
            }
        });
        return Map.of("requested_chunks", targets.size(), "queued_chunks", targets.size());
    }

    public static Map<String, Integer> restore(ServerLevel world, List<ChunkPos> requested) {
        Set<ChunkPos> targets = new LinkedHashSet<>(requested);
        if (targets.isEmpty() || targets.size() > MAX_CHUNKS) throw denied("expected 1 to " + MAX_CHUNKS + " chunks");
        for (ChunkPos pos : targets) {
            if (!TickThread.isTickThreadFor(world, pos.x(), pos.z(), 2)) throw denied("targets must have a common region owner");
        }
        if (world.getServer().hasStopped() || world.getServer().getLevel(world.dimension()) != world
                || !world.levelUnloadStateLock.acquireRead()) throw denied("world is closing");
        try {
            return restoreOwned(world, targets);
        } finally {
            world.levelUnloadStateLock.releaseRead();
        }
    }

    private static Map<String, Integer> restoreOwned(ServerLevel world, Set<ChunkPos> targets) {
        var generator = world.getChunkSource().getGenerator();
        if (generator.getClass() != FlatLevelSource.class || !(generator.getBiomeSource() instanceof FixedBiomeSource)
                || world.worldGenSettings.options().generateStructures() || !world.getWorld().getPopulators().isEmpty()) {
            throw denied("requires an unmodified flat generator with structures disabled");
        }
        FlatLevelSource flat = (FlatLevelSource) generator;
        var biome = flat.settings().getBiome();
        var generation = flat.getBiomeGenerationSettings(biome);
        if (generation.getCarvers().iterator().hasNext() || generation.features().stream().anyMatch(features -> features.size() != 0)
                || flat.settings().getLayers().stream().anyMatch(state -> state == null || unsafe(state))) {
            throw denied("decorated, fluid and stateful flat layers cannot be regenerated independently");
        }
        var data = world.getCurrentWorldData();
        if (world.isDebug() || data.captureBlockStates || data.captureTreeGeneration
                || fun.bm.lophine.config.modules.experiment.RedStoneConfig.oldBlockRemoveBehaviour.get()) {
            throw denied("cannot isolate block changes in this world");
        }
        int budget = world.getGameRules().get(GameRules.MAX_BLOCK_MODIFICATIONS);
        List<Change> changes = new ArrayList<>();
        List<LevelChunk> chunks = new ArrayList<>();
        for (ChunkPos pos : targets) {
            if (!world.getWorldBorder().isWithinBounds(pos)) throw denied("outside the world border");
            var holder = world.moonrise$getChunkTaskScheduler().chunkHolderManager.getChunkHolder(pos.x(), pos.z());
            LevelChunk chunk = holder == null ? null : ((ChunkHolderInterface) (Object) holder).carpet$resetCandidate();
            if (chunk == null) throw denied("chunk is not ready or contains persistent data");
            if (!((SimpleEntityLookupInterface<?>) world.moonrise$getEntityLookup()).getChunkEntities(pos).isEmpty()
                    || !world.getEntities(null, new AABB(pos.getMinBlockX(), world.getMinY(), pos.getMinBlockZ(),
                    pos.getMaxBlockX() + 1, world.getMaxY() + 1, pos.getMaxBlockZ() + 1)).isEmpty()) {
                throw denied("chunk contains entities");
            }
            chunks.add(chunk);
            ProtoChunk generated = new ProtoChunk(pos, UpgradeData.EMPTY, world, world.palettedContainerFactory(), null);
            // This exact vanilla generator completes inline. Never join a generation future on an owner.
            var terrain = flat.buildTerrain(generated, Blender.empty(), world.getChunkSource().randomState(),
                    world.structureManager(), world.getBiomeManager(), null, Set.of(biome));
            if (terrain.getNow(null) != generated) throw denied("generator did not complete inline");
            for (int index = 0; index < chunk.getSections().length; index++) {
                var current = chunk.getSection(index);
                var expected = generated.getSection(index);
                for (int y = 0; y < 4; y++) for (int z = 0; z < 4; z++) for (int x = 0; x < 4; x++) {
                    if (!current.getNoiseBiome(x, y, z).equals(biome)) throw denied("biome data differs from the generator");
                }
                if (current.hasOnlyAir() && expected.hasOnlyAir()) continue;
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    BlockState before = current.getBlockState(x, y, z);
                    BlockState after = expected.getBlockState(x, y, z);
                    if (before == after) continue;
                    if (unsafe(before)) throw denied("stateful blocks, POIs and fluids require a full generation transaction");
                    if (changes.size() >= budget) throw denied("block modification limit exceeded");
                    BlockPos at = new BlockPos(pos.getMinBlockX() + x, world.getMinY() + index * 16 + y, pos.getMinBlockZ() + z);
                    changes.add(new Change(at, before, after));
                }
            }
        }
        applyChanges(world, changes);
        for (LevelChunk chunk : chunks) {
            ChunkPos pos = chunk.getPos();
            BoundingBox box = new BoundingBox(pos.getMinBlockX(), world.getMinY(), pos.getMinBlockZ(),
                    pos.getMaxBlockX(), world.getMaxY(), pos.getMaxBlockZ());
            world.getBlockTicks().clearArea(box);
            world.getFluidTicks().clearArea(box);
            world.clearBlockEvents(box);
            chunk.setInhabitedTime(0L);
            chunk.markUnsaved();
        }
        return Map.of("requested_chunks", targets.size(), "affected_chunks", chunks.size(), "restored_blocks", changes.size());
    }

    // All targets pass admission before the first write. Use real Level writes so
    // heightmaps, light checks, anti-xray and block packets follow the native path.
    private static void applyChanges(ServerLevel world, List<Change> changes) {
        int applied = 0;
        try {
            for (Change change : changes) {
                if (world.getBlockState(change.pos) != change.before) throw denied("target changed during reset");
                applied++;
                if (!world.setBlock(change.pos, change.after, FLAGS) || world.getBlockState(change.pos) != change.after) {
                    throw denied("a block could not be restored");
                }
            }
        } catch (RuntimeException failure) {
            while (applied > 0) {
                Change change = changes.get(--applied);
                try {
                    BlockState current = world.getBlockState(change.pos);
                    if (current == change.before) continue;
                    if (current != change.after || !world.setBlock(change.pos, change.before, FLAGS)
                            || world.getBlockState(change.pos) != change.before) {
                        throw new IllegalStateException("Could not roll back " + change.pos);
                    }
                } catch (RuntimeException rollback) {
                    failure.addSuppressed(rollback);
                }
            }
            if (failure.getSuppressed().length != 0) {
                throw new IllegalStateException("Incomplete chunk reset rollback", failure);
            }
            throw failure;
        }
    }

    private static boolean unsafe(BlockState state) {
        return state.hasBlockEntity() || !state.getFluidState().isEmpty() || PoiTypes.hasPoi(state);
    }
}
