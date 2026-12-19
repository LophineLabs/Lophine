package fun.bm.lophine.carpet.runtime;

import carpet.script.Context;
import carpet.script.ScriptHost;
import carpet.script.ScriptServer;
import carpet.script.exception.ExitStatement;
import carpet.script.exception.InternalExpressionException;
import carpet.script.value.Value;
import fun.bm.morninggloryclip.annotation.ExtendModule;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Server-local guest execution. Native actors receive an operation and never acquire the guest permit.
 */
@ExtendModule(module = "carpet", part = "carpet")
public final class ScarpetInterpreter {
    private static final ThreadLocal<ScarpetInterpreter> ACTIVE = new ThreadLocal<>();
    private final ScriptServer scripts;
    private final ReentrantLock permit = new ReentrantLock(true);
    private final ThreadLocal<Context> current = new ThreadLocal<>();
    private final Object admission = new Object();
    private final Map<Thread, Context> guests = new HashMap<>();
    private final Set<OwnerCall<?>> actors = new java.util.HashSet<>();
    private final CompletableFuture<Void> drained = new CompletableFuture<>();
    private final CompletableFuture<Void> ordinaryDrained = new CompletableFuture<>();
    private final Map<ScriptHost, ClosingEpoch> closingHosts = new java.util.IdentityHashMap<>();
    private final Map<Object, ClosingEpoch> closingFrames = new java.util.IdentityHashMap<>();
    private volatile boolean ordinaryFrozen;
    private volatile boolean stopping;

    public ScarpetInterpreter(ScriptServer scripts) {
        this.scripts = scripts;
    }

    public boolean hasActiveWork() {
        synchronized (admission) {
            return !guests.isEmpty() || !actors.isEmpty() || ordinaryFrozen || stopping;
        }
    }

    private void validate(Context context) {
        synchronized (admission) {
            if (stopping) throw new IllegalStateException("Scarpet interpreter is stopping");
            if (context.host == null || context.host.scriptServer() != scripts || scripts.interpreter() != this)
                throw new IllegalArgumentException("Scarpet context belongs to another interpreter");
            ClosingEpoch closing = closingFrames.get(context.executionIdentity());
            if (closing != null) {
                if (closing.revoked || closing.host != context.host || closing.epoch != context.executionEpoch()
                        || closing.epoch != context.host.executionEpoch() || !context.host.isTerminating())
                    throw new IllegalStateException("Scarpet closing execution was invalidated");
                return;
            }
            if (ordinaryFrozen) throw new IllegalStateException("Scarpet ordinary admission is frozen");
            if (context.host.isTerminating() || context.executionEpoch() != context.host.executionEpoch())
                throw new InternalExpressionException("Scarpet app closed while its execution was suspended");
        }
    }

    public <T> CompletableFuture<T> submit(Context context, Supplier<T> action) {
        return submit(context, action, null, false);
    }

    /**
     * Opaque coordinator-only grant; ordinary host/context APIs cannot construct it.
     */
    static final class ClosingEpoch {
        private final ScarpetInterpreter interpreter;
        private final ScriptHost host;
        private final long epoch;
        private final CompletableFuture<Void> drained = new CompletableFuture<>();
        private boolean sealed;
        private boolean revoked;

        private ClosingEpoch(ScarpetInterpreter interpreter, ScriptHost host) {
            this.interpreter = interpreter;
            this.host = host;
            this.epoch = host.executionEpoch();
        }
    }

    ClosingEpoch beginClosingHost(ScriptHost host) {
        synchronized (admission) {
            if (!ordinaryFrozen || !ordinaryDrained.isDone() || stopping)
                throw new IllegalStateException("Closing requires the actual ordinary drain");
            if (host == null || host.scriptServer() != scripts || scripts.interpreter() != this)
                throw new IllegalArgumentException("Closing host belongs to another interpreter");
            if (!host.isTerminating()) throw new IllegalStateException("Host has not been invalidated");
            if (closingHosts.containsKey(host)) throw new IllegalStateException("Host close already began");
            var closing = new ClosingEpoch(this, host);
            closingHosts.put(host, closing);
            return closing;
        }
    }

    <T> CompletableFuture<T> submitClosing(ClosingEpoch epoch, Context frame, Supplier<T> action) {
        return submit(frame, action, epoch, true);
    }

    CompletableFuture<Void> sealClosingHost(ClosingEpoch epoch) {
        synchronized (admission) {
            requireOwned(epoch);
            epoch.sealed = true;
        }
        signalIfDrained();
        return epoch.drained.copy();
    }

    private void requireOwned(ClosingEpoch epoch) {
        if (epoch == null || epoch.interpreter != this || closingHosts.get(epoch.host) != epoch)
            throw new IllegalArgumentException("Closing epoch belongs to another interpreter");
    }

    private void admit(Context frame, ClosingEpoch root) {
        if (root != null) {
            requireOwned(root);
            if (root.sealed || root.revoked || stopping || frame.host != root.host
                    || frame.executionEpoch() != root.epoch || root.host.executionEpoch() != root.epoch)
                throw new IllegalStateException("Closing root is stale or sealed");
            ClosingEpoch existing = closingFrames.get(frame.executionIdentity());
            if (existing != null && existing != root)
                throw new IllegalArgumentException("Context belongs to another closing epoch");
            closingFrames.put(frame.executionIdentity(), root);
        } else if (ordinaryFrozen) {
            Context caller = current.get();
            ClosingEpoch inherited = closingFrames.get(frame.executionIdentity());
            if (activeGuest() != this || caller == null || inherited == null
                    || closingFrames.get(caller.executionIdentity()) != inherited)
                throw new IllegalStateException("Only an active closing guest can submit its matching descendant");
        }
        validate(frame);
    }

    /**
     * Checkpoints use the active execution's VM, including duplicated/UDF/task frames.
     */
    public void checkpoint(Context frame) {
        if (activeGuest() != this) throw new IllegalStateException("Checkpoint requires the active guest");
        validateContinuation(frame);
    }

    /**
     * Expected lifecycle cancellation is control flow inside an expression, not a code error.
     */
    private void validateContinuation(Context frame) {
        synchronized (admission) {
            if (frame.host == null || frame.host.scriptServer() != scripts || scripts.interpreter() != this)
                throw new IllegalArgumentException("Scarpet context belongs to another interpreter");
            ClosingEpoch closing = closingFrames.get(frame.executionIdentity());
            boolean cancelled = stopping || (closing == null
                    ? ordinaryFrozen || frame.host.isTerminating() || frame.executionEpoch() != frame.host.executionEpoch()
                    : closing.revoked || closing.host != frame.host || closing.epoch != frame.executionEpoch()
                    || closing.epoch != frame.host.executionEpoch() || !frame.host.isTerminating());
            if (cancelled) throw new ExitStatement(Value.NULL);
            validate(frame);
        }
    }

    private <T> CompletableFuture<T> submit(Context context, Supplier<T> action, ClosingEpoch root, boolean closingRoot) {
        var actual = new CompletableFuture<T>();
        var inherited = NativeWork.capture();
        NativeWork.recordGuest(actual);
        var guest = Thread.ofVirtual().name("Scarpet interpreter").unstarted(() -> {
            try {
                permit.lockInterruptibly();
                T value;
                try {
                    validate(context);
                    current.set(context);
                    ACTIVE.set(this);
                    value = NativeWork.with(inherited, () -> {
                        try {
                            return action.get();
                        } catch (Throwable failure) {
                            NativeWork.markGuestFailure(failure);
                            throw failure;
                        }
                    });
                    // The expression boundary translates ExitStatement into a normal Scarpet value.
                    validate(context);
                } finally {
                    ACTIVE.remove();
                    current.remove();
                    permit.unlock();
                }
                actual.complete(value);
            } catch (Throwable failure) {
                NativeWork.markGuestFailure(failure);
                actual.completeExceptionally(failure);
            } finally {
                synchronized (admission) {
                    guests.remove(Thread.currentThread());
                }
                signalIfDrained();
            }
        });
        try {
            synchronized (admission) {
                if (closingRoot) requireOwned(root);
                admit(context, root);
                guests.put(guest, context);
                try {
                    guest.start();
                } catch (Throwable failure) {
                    guests.remove(guest);
                    throw failure;
                }
            }
        } catch (Throwable failure) {
            NativeWork.markGuestFailure(failure);
            actual.completeExceptionally(failure);
        }
        var view = actual.copy();
        NativeWork.aliasDependency(view, actual);
        return view;
    }

    /**
     * The caller's active execution, independent of how a task value was originally created.
     */
    public static ScarpetInterpreter activeGuest() {
        ScarpetInterpreter interpreter = ACTIVE.get();
        return interpreter != null && interpreter.permit.isHeldByCurrentThread() ? interpreter : null;
    }

    public boolean isExecutingGuest() {
        return current.get() != null;
    }

    Context currentContext() {
        Context frame = current.get();
        if (frame == null || !permit.isHeldByCurrentThread())
            throw new IllegalStateException("Scarpet owner calls require the active interpreter");
        validateContinuation(frame);
        return frame;
    }

    @FunctionalInterface
    public interface InterruptibleSupplier<T> {
        T get() throws InterruptedException;
    }

    /**
     * Only a managed guest can release its interpreter permit around a blocking wait.
     */
    public <T> T suspend(InterruptibleSupplier<T> operation) throws InterruptedException {
        Context frame = currentContext();
        permit.unlock();
        boolean failed = false;
        try {
            return operation.get();
        } catch (RuntimeException | Error failure) {
            failed = true;
            throw failure;
        } finally {
            permit.lock();
            if (!failed) validateContinuation(frame);
        }
    }

    /**
     * Retains the existing Scarpet monitor, but never waits for it while holding the guest permit.
     */
    public <T> T withMonitor(Object monitor, java.util.function.Supplier<T> operation) {
        Context frame = currentContext();
        permit.unlock();
        boolean failed = false;
        try {
            synchronized (monitor) {
                permit.lock();
                try {
                    validateContinuation(frame);
                    return operation.get();
                } finally {
                    permit.unlock();
                }
            }
        } catch (RuntimeException | Error failure) {
            failed = true;
            throw failure;
        } finally {
            permit.lock();
            if (!failed) validateContinuation(frame);
        }
    }

    public <T> T awaitGuest(java.util.concurrent.CompletableFuture<T> future) {
        try {
            return suspend(() -> {
                try {
                    return future.get();
                } catch (java.util.concurrent.ExecutionException failed) {
                    Throwable cause = failed.getCause();
                    if (cause instanceof RuntimeException runtime) throw runtime;
                    if (cause instanceof Error error) throw error;
                    throw new InternalExpressionException(cause.toString());
                }
            });
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new InternalExpressionException("Scarpet task interrupted");
        }
    }

    // release belongs to this call even on rejection. Dispatch must enqueue without waiting for native work.
    <T> T callOwner(Consumer<Runnable> dispatch, Supplier<T> body, Runnable release) {
        return callOwner((operation, reject) -> dispatch.accept(operation), body, release);
    }

    @FunctionalInterface
    interface OwnerDispatcher {
        void dispatch(Runnable operation, Consumer<Throwable> reject);
    }

    /**
     * Runtime-only enrollment handle. Callers cannot complete or cancel the actual receipt.
     */
    static final class OwnerReceipt<T> {
        private final CompletableFuture<T> actual;

        private OwnerReceipt(CompletableFuture<T> actual) {
            this.actual = actual;
        }

        CompletableFuture<T> view() {
            var view = actual.copy();
            NativeWork.aliasDependency(view, actual);
            return view;
        }

        void record(CloseScope.Ticket producer) {
            producer.record(actual);
        }
    }

    /**
     * Publishes owner work without waiting for its body or descendants. Trusted runtime only.
     */
    <T> OwnerReceipt<T> callOwnerAsync(CloseScope.Ticket producer, OwnerDispatcher dispatch, Supplier<T> body, Runnable release) {
        Context frame = ownerFrame(release);
        OwnerCall<T> job = submitOwner(frame, dispatch, body, release, producer, true);
        validateContinuation(frame);
        return new OwnerReceipt<>(job.receipt);
    }

    private Context ownerFrame(Runnable release) {
        try {
            return currentContext();
        } catch (Throwable failure) {
            try {
                release.run();
            } catch (Throwable cleanupFailure) {
                addFailure(failure, cleanupFailure);
            }
            throw failure;
        }
    }

    private <T> OwnerCall<T> submitOwner(Context frame, OwnerDispatcher dispatch, Supplier<T> body, Runnable release,
                                         CloseScope.Ticket producer, boolean async) {
        OwnerCall<T> job = new OwnerCall<>(frame, body, release);
        Throwable dispatchFailure = null;
        try {
            synchronized (admission) {
                validate(frame);
                actors.add(job);
            }
            job.observeLifetime();
            // Enrollment precedes dispatch, even if continuation validation later prevents returning the handle.
            if (async) java.util.Objects.requireNonNull(producer).record(job.receipt);
            NativeWork.record(job.receipt);
            // Even an inline dispatcher is a native boundary, with no guest execution authority.
            ACTIVE.remove();
            current.remove();
            permit.unlock();
            try {
                dispatch.dispatch(job::run, job::reject);
            } finally {
                permit.lock();
                current.set(frame);
                ACTIVE.set(this);
            }
        } catch (Throwable failure) {
            dispatchFailure = failure;
            job.reject(failure);
        } finally {
            if (dispatchFailure == null) job.dispatched.complete(null);
            else job.dispatched.completeExceptionally(dispatchFailure);
        }
        return job;
    }

    /**
     * Native retirement may reject only unclaimed work; running native bodies keep their actual receipts.
     */
    <T> T callOwner(OwnerDispatcher dispatch, Supplier<T> body, Runnable release) {
        Context frame = ownerFrame(release);
        OwnerCall<T> job = submitOwner(frame, dispatch, body, release, null, false);

        permit.unlock();
        boolean nativeFailed = false;
        try {
            return job.receipt.get();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new InternalExpressionException("Scarpet interpreter interrupted");
        } catch (ExecutionException failed) {
            nativeFailed = true;
            Throwable cause = failed.getCause();
            if (cause instanceof RuntimeException runtime) throw runtime;
            if (cause instanceof Error error) throw error;
            throw new InternalExpressionException(cause.toString());
        } finally {
            permit.lock();
            if (!nativeFailed) validateContinuation(frame);
        }
    }

    private final class OwnerCall<T> {
        final CompletableFuture<T> receipt = new CompletableFuture<>();
        final CompletableFuture<Void> dispatched = new CompletableFuture<>();
        final CompletableFuture<T> actual = new CompletableFuture<>();
        final AtomicBoolean claimed = new AtomicBoolean();
        NativeWork.Token lifetime;
        final Context frame;
        final Supplier<T> body;

        OwnerCall(Context frame, Supplier<T> body, Runnable release) {
            this.frame = frame;
            this.body = body;
            // A fast owner or stop can finish before dispatch returns. Both must finish while the lease is held.
            CompletableFuture.allOf(dispatched, actual).whenComplete((ignored, failure) -> {
                Throwable problem = failureOf(actual);
                problem = addFailure(problem, failureOf(dispatched));
                try {
                    release.run();
                } catch (Throwable cleanupFailure) {
                    problem = addFailure(problem, cleanupFailure);
                }
                try {
                    if (problem == null) receipt.complete(actual.resultNow());
                    else receipt.completeExceptionally(problem);
                } finally {
                    synchronized (admission) {
                        actors.remove(this);
                    }
                    signalIfDrained();
                }
            });
        }

        void observeLifetime() {
            // Real owner-call envelope: pending through receipt, including dispatch and release.
            // Start without an inherited observer so failed parent enrollment can still clean it up.
            NativeWork.without(() -> NativeWork.observeNative(null, () -> {
                lifetime = NativeWork.capture();
                NativeWork.record(receipt);
                return null;
            }));
        }

        void reject(Throwable failure) {
            if (claimed.compareAndSet(false, true)) actual.completeExceptionally(failure);
        }

        void run() {
            if (!claimed.compareAndSet(false, true)) return;
            try {
                validate(frame);
                Supplier<CompletableFuture<T>> observe = () -> NativeWork.observeNative(null, body);
                CompletableFuture<T> observation = NativeWork.with(lifetime, observe);
                observation.whenComplete((value, failure) -> {
                    if (failure == null) actual.complete(value);
                    else actual.completeExceptionally(failure);
                });
            } catch (Throwable failure) {
                actual.completeExceptionally(failure);
            }
        }
    }

    private static Throwable failureOf(CompletableFuture<?> future) {
        // Both inputs are already settled at the allOf callback; this never waits on a native owner.
        return future.handle((ignored, failure) -> {
            while (failure instanceof java.util.concurrent.CompletionException && failure.getCause() != null)
                failure = failure.getCause();
            return failure;
        }).resultNow();
    }

    private static Throwable addFailure(Throwable primary, Throwable next) {
        if (primary == null) return next;
        if (next != null && primary != next) primary.addSuppressed(next);
        return primary;
    }

    /**
     * Closing one app cancels its suspended guests; active native bodies retain their actual receipts.
     */
    public void closeHost(carpet.script.ScriptHost host) {
        List<Thread> closing;
        List<OwnerCall<?>> pending;
        synchronized (admission) {
            closing = guests.entrySet().stream().filter(entry -> entry.getValue().host == host).map(Map.Entry::getKey).toList();
            pending = actors.stream().filter(job -> job.frame.host == host).toList();
        }
        closing.forEach(Thread::interrupt);
        pending.forEach(job -> job.reject(new IllegalStateException("Scarpet app is closing")));
    }

    /**
     * Freezes ordinary admission without terminally stopping the service. The returned
     * view reports quiescence, not native success. Claimed actors retain their actual
     * receipts, dynamic children and releases; no owner thread waits for this drain.
     * A repeated ordinary freeze never interrupts separately authorized closing guests.
     */
    public CompletableFuture<Void> freezeOrdinary() {
        List<Thread> pendingGuests;
        List<OwnerCall<?>> pendingActors;
        synchronized (admission) {
            ordinaryFrozen = true;
            pendingGuests = guests.entrySet().stream()
                    .filter(entry -> !closingFrames.containsKey(entry.getValue().executionIdentity()))
                    .map(Map.Entry::getKey).toList();
            pendingActors = actors.stream()
                    .filter(job -> !closingFrames.containsKey(job.frame.executionIdentity())).toList();
        }
        pendingGuests.forEach(Thread::interrupt);
        pendingActors.forEach(job -> job.reject(new IllegalStateException("Scarpet ordinary admission is frozen")));
        signalIfDrained();
        return ordinaryDrained.copy();
    }

    /**
     * Stops all admission. Already admitted native bodies and their descendant receipts own the drain.
     */
    public CompletableFuture<Void> stop() {
        List<Thread> pendingGuests;
        List<OwnerCall<?>> pendingActors;
        synchronized (admission) {
            stopping = true;
            closingHosts.values().forEach(epoch -> epoch.sealed = true);
            pendingGuests = List.copyOf(guests.keySet());
            pendingActors = List.copyOf(actors);
        }
        pendingGuests.forEach(Thread::interrupt);
        pendingActors.forEach(job -> job.reject(new IllegalStateException("Scarpet interpreter is stopping")));
        signalIfDrained();
        return drained.copy();
    }

    private void signalIfDrained() {
        boolean finished;
        boolean ordinaryFinished;
        List<ClosingEpoch> closed = null;
        synchronized (admission) {
            boolean empty = guests.isEmpty() && actors.isEmpty();
            ordinaryFinished = (ordinaryFrozen || stopping) && empty;
            finished = stopping && empty;
            for (ClosingEpoch epoch : closingHosts.values()) {
                if (!epoch.sealed || epoch.revoked) continue;
                boolean hasGuest = guests.values().stream()
                        .anyMatch(frame -> closingFrames.get(frame.executionIdentity()) == epoch);
                boolean hasActor = actors.stream()
                        .anyMatch(job -> closingFrames.get(job.frame.executionIdentity()) == epoch);
                if (hasGuest || hasActor) continue;
                epoch.revoked = true;
                closingFrames.entrySet().removeIf(entry -> entry.getValue() == epoch);
                if (closed == null) closed = new java.util.ArrayList<>();
                closed.add(epoch);
            }
        }
        if (ordinaryFinished) ordinaryDrained.complete(null);
        if (closed != null) closed.forEach(epoch -> epoch.drained.complete(null));
        if (finished) drained.complete(null);
    }
}
