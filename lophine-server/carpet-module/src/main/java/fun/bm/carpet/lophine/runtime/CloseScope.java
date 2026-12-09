package fun.bm.carpet.lophine.runtime;

import fun.bm.morninggloryclip.annotation.ExtendModule;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Explicit provider enrollment, not a native-work detector or execution capability.
 * Enroll before publishing a dispatch. An open ticket can enroll descendants after
 * root admission is sealed; providers must close it only when they can append no more.
 * Only actual provider receipts belong here, never a cancellable caller view.
 */
@ExtendModule(module = "carpet", part = "carpet")
public final class CloseScope {
    private final Object admission = new Object();
    private final CompletableFuture<Void> drained = new CompletableFuture<>();
    private long pending;
    private boolean sealed;
    private Throwable failure;

    public Ticket begin() {
        synchronized (admission) {
            if (sealed) throw new IllegalStateException("Close scope admission is sealed");
            retain();
            return new Ticket();
        }
    }

    /**
     * Seals only root producers; already enrolled producers may still append real children.
     */
    public CompletableFuture<Void> seal() {
        synchronized (admission) {
            sealed = true;
        }
        signalIfDrained();
        return drained.copy();
    }

    private void retain() {
        if (pending == Long.MAX_VALUE) throw new IllegalStateException("Too many close scope receipts");
        ++pending;
    }

    private void settle(Throwable problem) {
        synchronized (admission) {
            if (problem != null) {
                if (failure == null) failure = problem;
                else if (failure != problem) failure.addSuppressed(problem);
            }
            if (--pending < 0L) throw new IllegalStateException("Close scope settled twice");
        }
        signalIfDrained();
    }

    private void signalIfDrained() {
        Throwable problem;
        synchronized (admission) {
            if (!sealed || pending != 0L) return;
            problem = failure;
        }
        if (problem == null) drained.complete(null);
        else drained.completeExceptionally(problem);
    }

    public final class Ticket implements AutoCloseable {
        private boolean closed;

        private Ticket() {
        }

        private void requireOpen() {
            if (closed) throw new IllegalStateException("Close scope producer is closed");
        }

        /**
         * Transfer append authority before dispatching an asynchronous descendant.
         */
        public Ticket fork() {
            synchronized (admission) {
                requireOpen();
                retain();
                return new Ticket();
            }
        }

        /**
         * Enroll a real receipt before the producer closes; its failure never drops siblings.
         */
        public void record(CompletableFuture<?> actual) {
            Objects.requireNonNull(actual);
            synchronized (admission) {
                requireOpen();
                retain();
            }
            actual.whenComplete((ignored, problem) -> settle(problem));
        }

        @Override
        public void close() {
            synchronized (admission) {
                if (closed) return;
                closed = true;
            }
            settle(null);
        }
    }
}
