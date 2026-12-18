// SPDX-License-Identifier: LGPL-3.0-or-later
package org.leavesmc.leaves.protocol.servux;

import ca.spottedleaf.moonrise.common.util.TickThread;
import io.papermc.paper.threadedregions.RegionizedServer;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import org.jspecify.annotations.Nullable;

/** Collect detached references first, then serialize each structure on the region owning its start. */
final class ServuxStructureScan {
    private ServuxStructureScan() {
    }

    static CompletableFuture<Map<Structure, LongSet>> references(ServerLevel world, Collection<ChunkPos> chunks) {
        return bySection(world, chunks, positions -> {
            Map<Structure, LongSet> result = new HashMap<>();
            for (var pos : positions) {
                ServuxStructuresProtocol.getReferencesFromChunk(pos.x(), pos.z(), world, result);
            }
            return result;
        }).thenApply(groups -> {
            Map<Structure, LongSet> result = new HashMap<>();
            for (var group : groups) {
                group.forEach((structure, starts) -> result.computeIfAbsent(structure, ignored -> new LongOpenHashSet()).addAll(starts));
            }
            return result;
        });
    }

    static CompletableFuture<ListTag> structures(ServerLevel world, Map<Structure, LongSet> references) {
        // A single chunk can have multiple starts. Preserve the structure key when grouping by position.
        Map<ChunkPos, List<Structure>> starts = new HashMap<>();
        references.forEach((structure, positions) -> {
            var iterator = positions.iterator();
            while (iterator.hasNext()) {
                starts.computeIfAbsent(ChunkPos.unpack(iterator.nextLong()), ignored -> new ArrayList<>()).add(structure);
            }
        });
        return bySection(world, starts.keySet(), positions -> {
            var context = StructurePieceSerializationContext.fromLevel(world);
            var registry = context.registryAccess().lookupOrThrow(Registries.STRUCTURE);
            ListTag tags = new ListTag();
            for (ChunkPos pos : positions) {
                if (!TickThread.isTickThreadFor(world, pos.x(), pos.z())) continue;
                var chunk = world.getChunkIfLoadedImmediately(pos.x(), pos.z());
                if (chunk == null) continue;
                for (Structure structure : starts.get(pos)) {
                    appendStructure(tags, context, registry, pos, chunk.getStartForStructure(structure));
                }
            }
            return tags;
        }).thenApply(groups -> {
            ListTag result = new ListTag();
            for (var group : groups) result.addAll(group);
            return result;
        });
    }

    static void appendStructure(ListTag tags, StructurePieceSerializationContext context, Registry<Structure> registry,
                                ChunkPos pos, @Nullable StructureStart start) {
        if (start == null) return;
        Structure structure = start.getStructure();
        if (structure == null) return;
        var id = registry.getKey(structure);
        if (id == null) return;

        // In 26.4 the save format stores the registry ID outside the start tag. Servux needs it in the reply.
        CompoundTag tag = start.createTag(context, pos);
        tag.putString("id", id.toString());
        var type = BuiltInRegistries.STRUCTURE_TYPE.getKey(structure.type());
        if (type != null) tag.putString("Type", type.toString());
        tag.putBoolean("ExpandBox", structure.terrainAdaptation() != TerrainAdjustment.NONE);
        tags.add(tag);
    }

    private static <T> CompletableFuture<List<T>> bySection(ServerLevel world, Collection<ChunkPos> chunks,
                                                            Function<List<ChunkPos>, T> read) {
        var local = new ArrayList<ChunkPos>();
        var remote = new Long2ObjectOpenHashMap<List<ChunkPos>>();
        for (ChunkPos pos : chunks) {
            if (TickThread.isTickThreadFor(world, pos.x(), pos.z())) {
                local.add(pos);
            } else if (world.getChunkIfLoadedImmediately(pos.x(), pos.z()) != null) {
                remote.computeIfAbsent(world.regioniser.getSectionKey(pos), ignored -> new ArrayList<>()).add(pos);
            }
        }
        if (remote.isEmpty()) {
            return CompletableFuture.completedFuture(local.isEmpty() ? List.of() : List.of(read.apply(local)));
        }

        // One task per remote section. Always recheck loading and ownership after a split or unload.
        List<CompletableFuture<T>> snapshots = new ArrayList<>(remote.size() + 1);
        if (!local.isEmpty()) snapshots.add(CompletableFuture.completedFuture(read.apply(local)));
        for (var group : remote.values()) {
            var first = group.getFirst();
            var task = new CompletableFuture<T>();
            snapshots.add(task);
            RegionizedServer.getInstance().taskQueue.queueTickTaskQueue(world, first.x(), first.z(), () -> {
                try {
                    if (!world.getServer().isRunning() || world.getServer().getLevel(world.dimension()) != world) {
                        task.cancel(false);
                    } else {
                        task.complete(read.apply(group));
                    }
                } catch (RuntimeException error) {
                    task.completeExceptionally(error);
                }
            });
        }
        return CompletableFuture.allOf(snapshots.toArray(CompletableFuture[]::new))
                .thenApply(ignored -> snapshots.stream().map(CompletableFuture::resultNow).toList());
    }
}
