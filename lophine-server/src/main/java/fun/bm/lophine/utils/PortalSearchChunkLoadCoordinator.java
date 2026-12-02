package fun.bm.lophine.utils;

import ca.spottedleaf.concurrentutil.util.Priority;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Coalesces identical in-flight chunk-area loads used by Nether portal searches.
 * Ticket ownership remains in Moonrise; this class only shares one load
 * completion among portal searches requesting the same chunk bounds.
 */
public final class PortalSearchChunkLoadCoordinator {
    @FunctionalInterface
    interface AreaLoader {
        void loadChunksAsync(
                int minChunkX,
                int maxChunkX,
                int minChunkZ,
                int maxChunkZ,
                Priority priority,
                Consumer<List<ChunkAccess>> onLoad
        );
    }

    private final AreaLoader areaLoader;
    private final ConcurrentHashMap<LoadKey, PendingLoad> inFlight = new ConcurrentHashMap<>();

    public PortalSearchChunkLoadCoordinator(final @NotNull ServerLevel world) {
        final ServerLevel nonNullWorld = Objects.requireNonNull(world, "world");
        this.areaLoader = (minX, maxX, minZ, maxZ, priority, onLoad) -> nonNullWorld.moonrise$loadChunksAsync(
                minX,
                maxX,
                minZ,
                maxZ,
                ChunkStatus.EMPTY,
                priority,
                onLoad
        );
    }

    PortalSearchChunkLoadCoordinator(final @NotNull AreaLoader areaLoader) {
        this.areaLoader = Objects.requireNonNull(areaLoader, "areaLoader");
    }

    public void loadChunksAsync(
            final @NotNull BlockPos pos,
            final int radiusBlocks,
            final @NotNull Priority priority,
            final @NotNull Consumer<List<ChunkAccess>> onLoad
    ) {
        Objects.requireNonNull(pos, "pos");
        Objects.requireNonNull(priority, "priority");
        Objects.requireNonNull(onLoad, "onLoad");
        final LoadKey key = new LoadKey(
                (pos.getX() - radiusBlocks) >> 4,
                (pos.getX() + radiusBlocks) >> 4,
                (pos.getZ() - radiusBlocks) >> 4,
                (pos.getZ() + radiusBlocks) >> 4
        );

        for (; ; ) {
            final PendingLoad existing = this.inFlight.get(key);
            if (existing != null) {
                if (existing.awaitStartAndAdd(onLoad)) {
                    return;
                }
                this.inFlight.remove(key, existing);
                continue;
            }

            final PendingLoad created = new PendingLoad(onLoad);
            if (this.inFlight.putIfAbsent(key, created) != null) {
                continue;
            }

            try {
                this.areaLoader.loadChunksAsync(
                        key.minChunkX,
                        key.maxChunkX,
                        key.minChunkZ,
                        key.maxChunkZ,
                        priority,
                        chunks -> this.complete(key, created, chunks)
                );
                created.markStarted();
            } catch (final Throwable throwable) {
                created.markFailed();
                this.inFlight.remove(key, created);
                if (throwable instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                if (throwable instanceof Error error) {
                    throw error;
                }
                throw new RuntimeException(throwable);
            }
            return;
        }
    }

    private void complete(final LoadKey key, final PendingLoad pending, final List<ChunkAccess> chunks) {
        final List<Consumer<List<ChunkAccess>>> callbacks = pending.close();
        this.inFlight.remove(key, pending);

        Throwable firstFailure = null;
        for (final Consumer<List<ChunkAccess>> callback : callbacks) {
            try {
                callback.accept(chunks);
            } catch (final Throwable throwable) {
                if (firstFailure == null) {
                    firstFailure = throwable;
                } else {
                    firstFailure.addSuppressed(throwable);
                }
            }
        }

        if (firstFailure instanceof RuntimeException runtimeException) {
            throw runtimeException;
        }
        if (firstFailure instanceof Error error) {
            throw error;
        }
        if (firstFailure != null) {
            throw new RuntimeException(firstFailure);
        }
    }

    public int inFlightRequestCount() {
        return this.inFlight.size();
    }

    private record LoadKey(int minChunkX, int maxChunkX, int minChunkZ, int maxChunkZ) {
    }

    private static final class PendingLoad {
        private static final int STATE_STARTING = 0;
        private static final int STATE_ACTIVE = 1;
        private static final int STATE_CLOSED = 2;

        private final List<Consumer<List<ChunkAccess>>> callbacks = new ArrayList<>();
        private int state = STATE_STARTING;

        private PendingLoad(final Consumer<List<ChunkAccess>> initialCallback) {
            this.callbacks.add(initialCallback);
        }

        public synchronized void markStarted() {
            if (this.state == STATE_STARTING) {
                this.state = STATE_ACTIVE;
                this.notifyAll();
            }
        }

        public synchronized void markFailed() {
            if (this.state == STATE_STARTING) {
                this.state = STATE_CLOSED;
                this.callbacks.clear();
                this.notifyAll();
            }
        }

        public synchronized boolean awaitStartAndAdd(final Consumer<List<ChunkAccess>> callback) {
            boolean interrupted = false;
            while (this.state == STATE_STARTING) {
                try {
                    this.wait();
                } catch (final InterruptedException ignored) {
                    interrupted = true;
                }
            }
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
            if (this.state != STATE_ACTIVE) {
                return false;
            }
            this.callbacks.add(callback);
            return true;
        }

        public synchronized List<Consumer<List<ChunkAccess>>> close() {
            if (this.state == STATE_CLOSED) {
                return List.of();
            }
            this.state = STATE_CLOSED;
            this.notifyAll();
            return List.copyOf(this.callbacks);
        }
    }
}
