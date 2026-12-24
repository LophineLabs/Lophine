// SPDX-License-Identifier: MIT
package carpet.script.external;

import net.minecraft.world.entity.Entity;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/**
 * Observes complete native operations and every dynamically appended replay, without waiting.
 */
public final class ScarpetNativeWork {
    private static final ThreadLocal<Token> CURRENT = new ThreadLocal<>();
    private static final WeakIdentityMap<CompletableFuture<?>, Token> DEPENDENCIES = new WeakIdentityMap<>();
    private static final WeakIdentityMap<net.minecraft.server.MinecraftServer, Boolean> DRAINING = new WeakIdentityMap<>();

    private enum FailureOrigin {GUEST, NATIVE}

    private static final WeakIdentityMap<Throwable, FailureOrigin> FAILURE_ORIGINS = new WeakIdentityMap<>();
    private static final WeakIdentityMap<CompletableFuture<?>, Boolean> GUEST_FUTURES = new WeakIdentityMap<>();

    private ScarpetNativeWork() {
    }

    /**
     * Interpreter failures retain their public Throwable; identity metadata is set before publication.
     */
    static void markGuestFailure(Throwable failure) {
        Throwable cause = unwrap(failure);
        if (!(cause instanceof GuestContinuationFailure))
            FAILURE_ORIGINS.computeIfAbsent(cause, ignored -> FailureOrigin.GUEST);
    }

    /**
     * Only a complete observer with no failed native child carries this marker.
     */
    public static boolean onlyGuestFailure(Throwable failure) {
        Throwable cause = unwrap(failure);
        return cause instanceof GuestContinuationFailure && FAILURE_ORIGINS.get(cause) != FailureOrigin.NATIVE;
    }

    private static final class GuestContinuationFailure extends RuntimeException {
        final java.lang.ref.WeakReference<CompletableFuture<?>> observation;
        final Object value;

        GuestContinuationFailure(Throwable cause) {
            this(cause, null, null);
        }

        GuestContinuationFailure(Throwable cause, CompletableFuture<?> observation, Object value) {
            super("Guest callbacks failed after the native body was admitted", cause);
            this.observation = new java.lang.ref.WeakReference<>(observation);
            this.value = value;
        }
    }

    /**
     * Recovers only this direct observer's real body value. Its original receipt remains failed and enrolled in its parent.
     */
    @SuppressWarnings("unchecked")
    public static <T> CompletableFuture<T> recoverGuestValue(CompletableFuture<T> observed) {
        if (observed.isDone() && !observed.isCompletedExceptionally()) return observed;
        var recovered = observed.handle((value, failure) -> {
            if (failure == null) return value;
            Throwable cause = unwrap(failure);
            if (onlyGuestFailure(cause) && cause instanceof GuestContinuationFailure marker && marker.observation.get() == observed)
                return (T) marker.value;
            throw new java.util.concurrent.CompletionException(cause);
        });
        aliasDependency(recovered, observed);
        return recovered;
    }

    public static final class Token {
        private final java.lang.ref.WeakReference<Entity> owner;
        private volatile Entity activeOwner;
        private volatile Token parent;
        private final AtomicReference<java.util.Set<Token>> prerequisites = new AtomicReference<>();
        private final AtomicInteger pending = new AtomicInteger(1);
        private final AtomicReference<Throwable> failure = new AtomicReference<>();
        private final AtomicReference<Throwable> guestFailure = new AtomicReference<>();
        private final AtomicReference<CompletableFuture<Void>> finished = new AtomicReference<>();
        private volatile Throwable terminalError;
        private volatile boolean terminated;

        private Token(Entity owner, Token parent) {
            this.owner = new java.lang.ref.WeakReference<>(owner);
            this.activeOwner = owner;
            this.parent = parent;
        }

        public Entity owner() {
            Entity active = activeOwner;
            return active == null ? owner.get() : active;
        }

        private boolean isDone() {
            return terminated;
        }

        private CompletableFuture<Void> finishedFuture() {
            CompletableFuture<Void> existing = finished.get();
            if (existing != null) return existing;
            CompletableFuture<Void> created = new CompletableFuture<>();
            if (finished.compareAndSet(null, created)) {
                if (terminated) completeFinished(created, terminalError);
                return created;
            }
            return finished.get();
        }

        private void addPrerequisite(Token prerequisite) {
            if (prerequisite == null || prerequisite == this || prerequisite.isDone() || this.terminated) return;
            java.util.Set<Token> set = prerequisites.get();
            if (set == null) {
                java.util.Set<Token> created = java.util.concurrent.ConcurrentHashMap.newKeySet();
                set = prerequisites.compareAndSet(null, created) ? created : prerequisites.get();
            }
            if (set == null) return;
            if (this.terminated) {
                prerequisites.set(null);
                return;
            }
            if (set.add(prerequisite)) {
                if (this.terminated || prerequisite.isDone()) {
                    set.remove(prerequisite);
                    return;
                }
                final java.util.Set<Token> target = set;
                prerequisite.finishedFuture().whenComplete((ignored, err) -> target.remove(prerequisite));
            }
        }

        private void recordFailure(Throwable problem) {
            if (problem != null) {
                Throwable cause = unwrap(problem);
                if (cause instanceof GuestContinuationFailure marker && FAILURE_ORIGINS.get(cause) != FailureOrigin.NATIVE)
                    guestFailure.compareAndSet(null, marker.getCause());
                else if (FAILURE_ORIGINS.computeIfAbsent(cause, ignored -> FailureOrigin.NATIVE) == FailureOrigin.GUEST)
                    guestFailure.compareAndSet(null, cause);
                else failure.compareAndSet(null, cause);
            }
        }

        private void retain() {
            for (; ; ) {
                int count = pending.get();
                if (count == 0)
                    throw new IllegalStateException("Native work was appended after its owner scope finished");
                if (count == Integer.MAX_VALUE) throw new IllegalStateException("Too many pending native operations");
                if (pending.compareAndSet(count, count + 1)) return;
            }
        }

        private boolean tryFinishSync(Throwable problem) {
            recordFailure(problem);
            if (!pending.compareAndSet(1, 0)) return false;
            finish();
            return true;
        }

        private void release(Throwable problem) {
            recordFailure(problem);
            int count = pending.decrementAndGet();
            if (count < 0) throw new IllegalStateException("Native work scope closed twice");
            if (count == 0) {
                finish();
            }
        }

        private void finish() {
            Throwable error = failure.get();
            if (error == null && guestFailure.get() != null)
                error = new GuestContinuationFailure(guestFailure.get());
            this.terminalError = error;
            this.terminated = true;
            try {
                CompletableFuture<Void> target = finished.get();
                if (target != null) completeFinished(target, error);
            } finally {
                // Break retention cycles through activeOwner, parent chain, and prerequisite DAG once completed.
                activeOwner = null;
                parent = null;
                java.util.Set<Token> prereqs = prerequisites.getAndSet(null);
                if (prereqs != null) prereqs.clear();
            }
        }

        private static void completeFinished(CompletableFuture<Void> target, Throwable error) {
            if (error == null) target.complete(null);
            else target.completeExceptionally(error);
        }
    }

    /**
     * The supplier is invoked by its native owner; this observer does not inspect entity state.
     */
    public static <T> CompletableFuture<T> observeNative(Entity owner, Supplier<T> operation) {
        Token previous = CURRENT.get();
        Token token = new Token(owner, previous);
        T syncValue = null;
        Throwable problem = null;
        CURRENT.set(token);
        try {
            syncValue = operation.get();
        } catch (Throwable failure) {
            problem = failure;
            FAILURE_ORIGINS.put(unwrap(failure), FailureOrigin.NATIVE);
        } finally {
            restore(previous);
        }
        if (token.tryFinishSync(problem)) {
            Throwable error = token.terminalError;
            if (error == null) return CompletableFuture.completedFuture(syncValue);
            CompletableFuture<T> failed = new CompletableFuture<>();
            Throwable published = onlyGuestFailure(error)
                    ? new GuestContinuationFailure(unwrap(error).getCause(), failed, syncValue)
                    : error;
            failed.completeExceptionally(published);
            if (previous != null) previous.recordFailure(published);
            return failed;
        }
        final T capturedValue = syncValue;
        var result = new CompletableFuture<T>();
        try {
            registerDependency(result, token);
            token.finishedFuture().whenComplete((ignored, failure) -> {
                if (failure == null) result.complete(capturedValue);
                else if (onlyGuestFailure(failure))
                    result.completeExceptionally(new GuestContinuationFailure(unwrap(failure).getCause(), result, capturedValue));
                else result.completeExceptionally(failure);
            });
            // A nested native operation belongs to its still-running outer owner operation too.
            if (previous != null) record(result);
        } finally {
            token.release(null);
        }
        return result;
    }

    public static Token capture() {
        return CURRENT.get();
    }

    /**
     * Metadata-only lifetime view for an inventory gate; never record this view into its own token.
     */
    public static CompletableFuture<Void> completionOf(Token token) {
        if (token == null) return CompletableFuture.completedFuture(null);
        if (token.isDone()) {
            Throwable error = token.terminalError;
            return error == null ? CompletableFuture.completedFuture(null) : CompletableFuture.failedFuture(error);
        }
        var view = token.finishedFuture().copy();
        registerDependency(view, token);
        return view;
    }

    /**
     * Pause ordinary world/input producers while actual actor continuations are still drained.
     */
    public static void beginDrain(net.minecraft.server.MinecraftServer server) {
        DRAINING.put(server, Boolean.TRUE);
        fun.bm.lophine.carpet.org.OrgPlayerInventoryMenus.beginDrain(server);
        fun.bm.lophine.carpet.CarpetPlayerBirths.beginDrain(server);
    }

    public static boolean isDraining(net.minecraft.server.MinecraftServer server) {
        return DRAINING.get(server) != null;
    }

    /**
     * Register the complete actual native job before exposing a cancellation-safe caller view.
     */
    public static <T> CompletableFuture<T> trackNative(net.minecraft.server.MinecraftServer server, CompletableFuture<T> actual) {
        ScarpetNativeRemovals.trackCaller(server, actual);
        var caller = actual.copy();
        aliasDependency(caller, actual);
        return caller;
    }

    /**
     * The shutdown coordinator keeps region actors alive through all registered native tails.
     */
    public static CompletableFuture<Void> whenIdle(net.minecraft.server.MinecraftServer server) {
        return ScarpetNativeRemovals.whenIdle(server);
    }

    /**
     * What {@link #whenIdle(net.minecraft.server.MinecraftServer)} still awaits, for coordinator logs.
     */
    public static String describePending(net.minecraft.server.MinecraftServer server) {
        return ScarpetNativeRemovals.describePending(server)
                + ", player births=" + fun.bm.lophine.carpet.CarpetPlayerBirths.pendingCount(server);
    }

    public static <T> T without(Supplier<T> operation) {
        Token previous = CURRENT.get();
        if (previous == null) return operation.get();
        CURRENT.set(null);
        try {
            return operation.get();
        } finally {
            restore(previous);
        }
    }

    public static void without(Runnable operation) {
        without(() -> {
            operation.run();
            return null;
        });
    }

    public static Token dependencyOf(CompletableFuture<?> future) {
        if (future == null) return CURRENT.get();
        Token observed = DEPENDENCIES.get(future);
        return observed == null ? CURRENT.get() : observed;
    }

    public static Token knownDependencyOf(CompletableFuture<?> future) {
        return future == null ? null : DEPENDENCIES.get(future);
    }

    public static void aliasDependency(CompletableFuture<?> alias, CompletableFuture<?> original) {
        if (alias == null || original == null || alias.isDone()) return;
        Token token = DEPENDENCIES.get(original);
        if (token != null) registerDependency(alias, token);
    }

    private static void registerDependency(CompletableFuture<?> future, Token token) {
        if (future == null || token == null || future.isDone()) return;
        DEPENDENCIES.put(future, token);
        if (future.isDone()) {
            DEPENDENCIES.remove(future, token);
            return;
        }
        future.whenComplete((ignored, failure) -> DEPENDENCIES.remove(future, token));
    }

    private static Token registerOrGetDependency(CompletableFuture<?> future, Token token) {
        if (future == null || token == null) return null;
        if (future.isDone()) return DEPENDENCIES.get(future);
        boolean[] inserted = new boolean[1];
        Token existing = DEPENDENCIES.computeIfAbsent(future, ignored -> {
            inserted[0] = true;
            return token;
        });
        if (inserted[0]) {
            if (future.isDone()) DEPENDENCIES.remove(future, token);
            else future.whenComplete((ignored, failure) -> DEPENDENCIES.remove(future, token));
        }
        return existing;
    }

    static int dependencyCount() {
        return DEPENDENCIES.size();
    }

    static int guestFutureCount() {
        return GUEST_FUTURES.size();
    }

    public static boolean currentDependsOn(Token ancestor) {
        if (ancestor == null) return false;
        var currentAncestors = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Token, Boolean>());
        for (Token current = CURRENT.get(); current != null; current = current.parent) currentAncestors.add(current);
        var seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Token, Boolean>());
        var pending = new java.util.ArrayDeque<Token>();
        pending.add(ancestor);
        while (!pending.isEmpty()) {
            Token candidate = pending.removeFirst();
            if (!seen.add(candidate)) continue;
            if (currentAncestors.contains(candidate)) return true;
            java.util.Set<Token> prereqs = candidate.prerequisites.get();
            if (prereqs != null) pending.addAll(prereqs);
        }
        return false;
    }

    /**
     * Metadata for an already serialized phase; it does not change failure or retention semantics.
     */
    public static void linkDependency(CompletableFuture<?> dependent, CompletableFuture<?> prerequisite) {
        Token waiter = dependencyOf(dependent), before = dependencyOf(prerequisite);
        if (waiter != null && before != null && waiter != before) waiter.addPrerequisite(before);
    }

    public static <T> T with(Token token, Supplier<T> operation) {
        if (token == null) return operation.get();
        token.retain();
        Token previous = CURRENT.get();
        CURRENT.set(token);
        Throwable problem = null;
        try {
            return operation.get();
        } catch (Throwable failure) {
            problem = failure;
            throw failure;
        } finally {
            restore(previous);
            token.release(problem);
        }
    }

    public static void with(Token token, Runnable operation) {
        with(token, () -> {
            operation.run();
            return null;
        });
    }

    public static void record(CompletableFuture<?> future) {
        Token token = CURRENT.get();
        if (token == null || future == null) return;
        boolean guest = GUEST_FUTURES.get(future) != null;
        if (future.isDone()) {
            Throwable failure = completedFailure(future);
            if (failure != null) {
                if (guest) markGuestFailure(failure);
                token.recordFailure(failure);
            }
            return;
        }
        Token prerequisite = registerOrGetDependency(future, token);
        if (prerequisite != null && prerequisite != token) token.addPrerequisite(prerequisite);
        token.retain();
        try {
            future.whenComplete((value, failure) -> {
                if (guest && failure != null) markGuestFailure(failure);
                token.release(failure);
            });
        } catch (Throwable failure) {
            token.release(failure);
            throw failure;
        }
    }

    /**
     * Also classifies cancellation of this actual interpreter receipt before observer callbacks run.
     */
    static void recordGuest(CompletableFuture<?> future) {
        if (future == null) return;
        if (future.isDone()) {
            Throwable failure = completedFailure(future);
            if (failure != null) markGuestFailure(failure);
        } else {
            GUEST_FUTURES.put(future, Boolean.TRUE);
            if (future.isDone()) {
                Throwable failure = completedFailure(future);
                if (failure != null) markGuestFailure(failure);
                GUEST_FUTURES.remove(future);
            } else {
                future.whenComplete((ignored, failure) -> {
                    if (failure != null) markGuestFailure(failure);
                    GUEST_FUTURES.remove(future);
                });
            }
        }
        record(future);
    }

    private static Throwable completedFailure(CompletableFuture<?> future) {
        if (!future.isCompletedExceptionally()) return null;
        try {
            future.join();
            return null;
        } catch (Throwable failure) {
            return failure;
        }
    }

    private static void restore(Token previous) {
        // Keep this fixed key installed on region threads. A null token holds no native work.
        CURRENT.set(previous);
    }

    private static Throwable unwrap(Throwable failure) {
        while ((failure instanceof java.util.concurrent.CompletionException || failure instanceof java.util.concurrent.ExecutionException)
                && failure.getCause() != null) failure = failure.getCause();
        return failure;
    }
}
