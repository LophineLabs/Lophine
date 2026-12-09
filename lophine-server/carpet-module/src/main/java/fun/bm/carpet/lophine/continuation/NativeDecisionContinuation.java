// Adapted from ScarpetRuntime.deferAcceptedDecisions at Lophine ee503265c3b885f5a01f35f0a0ecaaaa67a8f24f.
package fun.bm.carpet.lophine.continuation;

import fun.bm.morninggloryclip.annotation.ExtendModule;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Guest decisions never run native bodies; owner admission owns replay and its real completion.
 */
@ExtendModule(module = "carpet", part = "scarpet")
public final class NativeDecisionContinuation {
    public enum Outcome {REPLAYED, RESYNCHRONIZED}

    @FunctionalInterface
    public interface OwnerScheduler {
        boolean schedule(Runnable action, Runnable retired);
    }

    private NativeDecisionContinuation() {
    }

    public static Operation defer(CompletionStage<Boolean> decision, OwnerScheduler owner,
                                  BooleanSupplier valid, Supplier<? extends CompletionStage<?>> replay,
                                  Supplier<? extends CompletionStage<?>> resynchronize) {
        Operation operation = new Operation(owner, valid, replay, resynchronize);
        Objects.requireNonNull(decision).whenComplete(operation::decided);
        return operation;
    }

    public static final class Operation {
        private static final int WAITING = 0, QUEUED = 1, RUNNING = 2, FINISHED = 3;
        private final AtomicInteger phase = new AtomicInteger(WAITING);
        private final CompletableFuture<Outcome> completion = new CompletableFuture<>();
        private final OwnerScheduler owner;
        private final BooleanSupplier valid;
        private final Supplier<? extends CompletionStage<?>> replay;
        private final Supplier<? extends CompletionStage<?>> resynchronize;

        private Operation(OwnerScheduler owner, BooleanSupplier valid, Supplier<? extends CompletionStage<?>> replay,
                          Supplier<? extends CompletionStage<?>> resynchronize) {
            this.owner = Objects.requireNonNull(owner);
            this.valid = Objects.requireNonNull(valid);
            this.replay = Objects.requireNonNull(replay);
            this.resynchronize = Objects.requireNonNull(resynchronize);
        }

        /**
         * A view cannot prematurely cancel the actual native operation's completion receipt.
         */
        public CompletionStage<Outcome> completion() {
            return this.completion.minimalCompletionStage();
        }

        /**
         * Host invalidation may cancel unadmitted work, never a running native body or its tails.
         */
        public boolean cancelPending(Throwable failure) {
            Objects.requireNonNull(failure);
            for (; ; ) {
                int current = this.phase.get();
                if (current >= RUNNING) return false;
                if (this.phase.compareAndSet(current, FINISHED)) {
                    this.completion.completeExceptionally(failure);
                    return true;
                }
            }
        }

        private void decided(Boolean cancelled, Throwable failure) {
            if (!this.phase.compareAndSet(WAITING, QUEUED)) return;
            try {
                boolean scheduled = this.owner.schedule(() -> this.resume(cancelled, failure),
                        () -> this.cancelPending(new IllegalStateException("Entity retired before Scarpet menu continuation")));
                if (!scheduled) this.cancelPending(new IllegalStateException("Entity scheduler retired"));
            } catch (Throwable rejected) {
                this.cancelPending(rejected);
            }
        }

        private void resume(Boolean cancelled, Throwable failure) {
            if (!this.phase.compareAndSet(QUEUED, RUNNING)) return;
            boolean synchronize = failure != null || Boolean.TRUE.equals(cancelled);
            Throwable problem = failure;
            if (!synchronize) {
                try {
                    synchronize = !this.valid.getAsBoolean();
                } catch (Throwable invalid) {
                    synchronize = true;
                    problem = invalid;
                }
            }
            Outcome outcome = synchronize ? Outcome.RESYNCHRONIZED : Outcome.REPLAYED;
            Throwable decisionFailure = problem;
            try {
                CompletionStage<?> actual = Objects.requireNonNull(
                        (synchronize ? this.resynchronize : this.replay).get(), "Native continuation must report actual completion");
                actual.whenComplete((ignored, nativeFailure) -> this.finished(outcome, decisionFailure, nativeFailure));
            } catch (Throwable nativeFailure) {
                this.finished(outcome, decisionFailure, nativeFailure);
            }
        }

        private void finished(Outcome outcome, Throwable decisionFailure, Throwable nativeFailure) {
            if (!this.phase.compareAndSet(RUNNING, FINISHED)) return;
            if (nativeFailure != null) {
                if (decisionFailure != null && nativeFailure != decisionFailure)
                    nativeFailure.addSuppressed(decisionFailure);
                this.completion.completeExceptionally(nativeFailure);
            } else if (decisionFailure != null) {
                this.completion.completeExceptionally(decisionFailure);
            } else {
                this.completion.complete(outcome);
            }
        }
    }
}
