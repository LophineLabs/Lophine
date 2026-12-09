package fun.bm.carpet.lophine.runtime;

import ca.spottedleaf.moonrise.common.util.TickThread;
import carpet.script.CarpetScriptServer;
import carpet.script.exception.InternalExpressionException;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Published native scheduler endpoints only; no foreign lazy wrapper creation or entity mutation.
 */
@ExtendModule(module = "carpet", part = "carpet")
public final class EntityActor {
    private EntityActor() {
    }

    public static boolean isMarker(ScarpetInterpreter interpreter, Entity candidate, String markerTag) {
        var frame = interpreter.currentContext();
        if (!(frame.host.scriptServer() instanceof CarpetScriptServer scripts))
            throw new IllegalArgumentException("Entity actor requires a Minecraft script service");
        Objects.requireNonNull(markerTag);
        // bukkitEntity is volatile. This getter does not inspect mutable state or create a wrapper.
        var published = candidate.getBukkitEntityRaw();
        if (published == null)
            throw new InternalExpressionException("Scarpet entity has no published owner endpoint");
        return read(interpreter, (Endpoint<Entity>) (run, retired) ->
                published.taskScheduler.schedule(run, ignored -> retired.run(), 1L), current -> {
            TickThread.ensureTickThread(current, "Scarpet entity read requires the current entity owner");
            if (current.level().getServer() != scripts.server)
                throw new IllegalStateException("Scarpet entity changed Minecraft service");
        }, current -> !current.isRemoved() && current.getType() == EntityTypes.ARMOR_STAND
                && current.entityTags().contains(markerTag));
    }

    @FunctionalInterface
    interface Endpoint<E> {
        boolean schedule(Consumer<E> run, Runnable retired);
    }

    /**
     * The endpoint supplies the current entity after transfer; retirement performs metadata settlement only.
     */
    static <E, T> T read(ScarpetInterpreter interpreter, Endpoint<E> endpoint,
                         Consumer<E> ownerCheck, Function<E, T> reader) {
        var call = new ReadCall<>(endpoint, ownerCheck, reader);
        return interpreter.callOwner(call::dispatch, call::read, () -> {
        });
    }

    /**
     * Internal actual enrollment, sharing the synchronous endpoint claim and owner checks.
     */
    static <E, T> ScarpetInterpreter.OwnerReceipt<T> readAsync(ScarpetInterpreter interpreter, CloseScope.Ticket producer, Endpoint<E> endpoint,
                                                               Consumer<E> ownerCheck, Function<E, T> reader) {
        var call = new ReadCall<>(endpoint, ownerCheck, reader);
        return interpreter.callOwnerAsync(producer, call::dispatch, call::read, () -> {
        });
    }

    private static final class ReadCall<E, T> {
        final AtomicReference<E> current = new AtomicReference<>();
        final AtomicBoolean offered = new AtomicBoolean();
        final Endpoint<E> endpoint;
        final Consumer<E> ownerCheck;
        final Function<E, T> reader;

        ReadCall(Endpoint<E> endpoint, Consumer<E> ownerCheck, Function<E, T> reader) {
            this.endpoint = endpoint;
            this.ownerCheck = ownerCheck;
            this.reader = reader;
        }

        void dispatch(Runnable operation, Consumer<Throwable> reject) {
            boolean accepted = endpoint.schedule(entity -> {
                if (!offered.compareAndSet(false, true)) return;
                if (entity == null) {
                    reject.accept(new IllegalArgumentException("Scarpet owner endpoint supplied no current entity"));
                    return;
                }
                current.set(entity);
                operation.run();
            }, () -> {
                if (offered.compareAndSet(false, true))
                    reject.accept(new IllegalStateException("Scarpet entity scheduler retired before read"));
            });
            if (!accepted && offered.compareAndSet(false, true))
                reject.accept(new IllegalStateException("Scarpet entity scheduler rejected read"));
        }

        T read() {
            E entity = current.get();
            ownerCheck.accept(entity);
            return reader.apply(entity);
        }
    }
}
