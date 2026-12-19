package fun.bm.lophine.carpet;

import ca.spottedleaf.moonrise.common.util.TickThread;
import ca.spottedleaf.moonrise.patches.chunk_system.scheduling.ChunkTaskScheduler;
import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/** One loaded chunk per request. Only Moonrise's area queue may replace Starlight nibble arrays. */
@ExtendModule(module = "carpet", part = "carpet")
public final class CarpetRelight {
    private static final ConcurrentHashMap<LevelChunk, CarpetRelight> PENDING = new ConcurrentHashMap<>();

    private final ServerLevel world;
    private final ChunkPos pos;
    private final LevelChunk chunk;
    private final ChunkTaskScheduler scheduler;
    private final CompletableFuture<Boolean> completion = new CompletableFuture<>();

    private CarpetRelight(ServerLevel world, ChunkPos pos, LevelChunk chunk) {
        this.world = world;
        this.pos = pos;
        this.chunk = chunk;
        this.scheduler = world.moonrise$getChunkTaskScheduler();
    }

    public static CompletableFuture<Boolean> request(ServerLevel world, ChunkPos pos) {
        // The full-chunk index is safe for off-owner presence checks. Never load a target.
        LevelChunk chunk = world.getChunkSource().getChunkAtIfLoadedImmediately(pos.x(), pos.z());
        if (chunk == null || world.getServer().hasStopped() || world.levelUnloadStateLock.isReadReferencingBlocked()) {
            return CompletableFuture.completedFuture(false);
        }
        CarpetRelight job = new CarpetRelight(world, pos, chunk);
        CarpetRelight existing = PENDING.putIfAbsent(chunk, job);
        if (existing != null) return existing.completion.copy();
        job.completion.whenComplete((ok, failure) -> {
            PENDING.remove(chunk, job);
            if (failure != null) CarpetSettings.LOG.error("Scarpet could not relight chunk {}", pos, failure);
        });
        try {
            if (TickThread.isTickThreadFor(world, pos)) job.start();
            else job.scheduler.scheduleChunkTask(pos.x(), pos.z(), job::start);
        } catch (RuntimeException failure) {
            job.completion.completeExceptionally(failure);
        }
        return job.completion.copy();
    }

    private boolean current() {
        return !world.getServer().hasStopped() && !completion.isDone()
                && !world.levelUnloadStateLock.isReadReferencingBlocked()
                && world.getServer().getLevel(world.dimension()) == world
                && world.getChunkSource().getChunkAtIfLoadedImmediately(pos.x(), pos.z()) == chunk;
    }

    private void start() {
        if (!current() || !chunk.isLightCorrect() || !world.levelUnloadStateLock.acquireRead()) {
            completion.complete(false);
            return;
        }
        Long id = ChunkTaskScheduler.getNextChunkRelightId();
        boolean held = false;
        try {
            held = scheduler.chunkHolderManager.addTicketAtLevel(ChunkTaskScheduler.CHUNK_RELIGHT, pos, ChunkLevel.FULL_CHUNK_LEVEL, id);
            if (!held) {
                world.levelUnloadStateLock.releaseRead();
                completion.complete(false);
                return;
            }
            // The backend reads the surrounding light sections. Serialize intersecting jobs
            // with ordinary light and generation work, without waiting on a tick thread.
            scheduler.radiusAwareScheduler.queueTask(pos.x(), pos.z(), 2, () -> run(id));
        } catch (RuntimeException failure) {
            if (held) release(id);
            else world.levelUnloadStateLock.releaseRead();
            completion.completeExceptionally(failure);
        }
    }

    private void run(Long id) {
        try {
            boolean lit = false;
            try {
                if (current()) {
                    ThreadedLevelLightEngine engine = world.getChunkSource().getLightEngine();
                    // Starlight supplies the actual build range and the world's sky/block engines.
                    int[] updated = new int[1];
                    engine.starlight$getLightEngine().relightChunks(Set.of(pos), null, count -> updated[0] = count);
                    lit = updated[0] == 1;
                }
            } finally {
                // Release our exact hold before exposing completion, including on exceptions.
                release(id);
            }
            if (lit && current()) scheduler.scheduleChunkTask(pos.x(), pos.z(), this::publish);
            else completion.complete(false);
        } catch (Throwable failure) {
            completion.completeExceptionally(failure);
            if (failure instanceof Error error) throw error;
        }
    }

    private void release(Long id) {
        try {
            scheduler.chunkHolderManager.removeTicketAtLevel(ChunkTaskScheduler.CHUNK_RELIGHT, pos, ChunkLevel.FULL_CHUNK_LEVEL, id);
        } finally {
            world.levelUnloadStateLock.releaseRead();
        }
    }

    private void publish() {
        try {
            if (!current()) {
                completion.complete(false);
                return;
            }
            chunk.markUnsaved();
            var source = world.getChunkSource();
            var players = source.chunkMap.getPlayers(pos, false);
            if (!players.isEmpty()) {
                var packet = new ClientboundLightUpdatePacket(pos, source.getLightEngine(), null, null);
                for (var player : players) {
                    if (player.connection != null) player.connection.send(packet);
                }
            }
            completion.complete(true);
        } catch (RuntimeException failure) {
            completion.completeExceptionally(failure);
        }
    }

    public static void shutdown() {
        PENDING.forEach((chunk, job) -> job.completion.complete(false));
    }
}
