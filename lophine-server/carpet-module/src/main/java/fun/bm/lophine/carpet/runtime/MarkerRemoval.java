package fun.bm.lophine.carpet.runtime;

import ca.spottedleaf.moonrise.common.util.TickThread;
import carpet.script.CarpetScriptServer;
import carpet.script.exception.InternalExpressionException;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Dormant exact-class marker provider; package-private mutation admission until native validation.
 */
@ExtendModule(module = "carpet", part = "carpet")
final class MarkerRemoval {
    enum Outcome {SKIPPED, REMOVED}

    private MarkerRemoval() {
    }

    static Outcome remove(ScarpetInterpreter interpreter, Entity candidate, String markerTag) {
        var frame = interpreter.currentContext();
        if (!(frame.host.scriptServer() instanceof CarpetScriptServer scripts))
            throw new IllegalArgumentException("Marker removal requires a Minecraft script service");
        Objects.requireNonNull(markerTag);
        var published = candidate.getBukkitEntityRaw();
        if (published == null)
            throw new InternalExpressionException("Marker candidate has no published owner endpoint");
        return EntityActor.read(interpreter, (EntityActor.Endpoint<Entity>) (run, retired) ->
                published.taskScheduler.schedule(run, ignored -> retired.run(), 1L), current -> {
            TickThread.ensureTickThread(current, "Marker removal requires the current entity owner");
            if (current.level().getServer() != scripts.server)
                throw new IllegalStateException("Marker moved to another Minecraft service");
        }, current -> {
            if (current.isRemoved() || current.getType() != EntityTypes.ARMOR_STAND
                    || !current.entityTags().contains(markerTag)) return Outcome.SKIPPED;
            if (current.getClass() != ArmorStand.class)
                throw new IllegalStateException("Marker removal cannot admit overridden ArmorStand behavior");
            var world = (ServerLevel) current.level();
            return nativeBoundary(current, world.levelUnloadStateLock::acquireRead,
                    world.levelUnloadStateLock::releaseRead, () -> {
                        // Preserve original marker cleanup reason/cause/events, including LivingEntity.remove.
                        // discard() supplies DISCARDED and null cause; do not invent a PLUGIN event cause.
                        current.discard();
                        return Outcome.REMOVED;
                    }, () -> terminal(current, world));
        });
    }

    private static boolean terminal(Entity current, ServerLevel world) {
        TickThread.ensureTickThread(current, "Marker terminal proof requires its native owner");
        var region = world.getCurrentWorldData();
        var published = current.getBukkitEntityRaw();
        return current.level() == world
                && current.isRemoved() && current.getRemovalReason() == Entity.RemovalReason.DISCARDED
                && current.levelCallback == ca.spottedleaf.moonrise.patches.chunk_system.level.entity.EntityLookup.NoOpCallback.INSTANCE
                && !world.moonrise$getEntityLookup().hasEntity(current.getId())
                && !world.moonrise$getEntityLookup().hasEntity(current.getUUID())
                && current.moonrise$getTrackedEntity() == null
                && !region.hasEntity(current) && !region.hasEntityTickingEntity(current)
                && java.util.Arrays.stream(world.moonrise$getEntityLookup().getAllCopy()).noneMatch(entity -> entity == current)
                && java.util.stream.StreamSupport.stream(region.getLoadedEntities().spliterator(), false).noneMatch(entity -> entity == current)
                && published != null && published.taskScheduler.isRetired();
    }

    /**
     * Native body is synchronous; explicit recorded children remain part of its observation.
     * A separate enrolled release receipt makes lease cleanup part of the parent lifetime,
     * independent of CompletableFuture callback ordering. No owner waits for child completion.
     */
    static <T> T nativeBoundary(Entity owner, BooleanSupplier acquire, Runnable release,
                                Supplier<T> operation, BooleanSupplier terminal) {
        if (NativeWork.capture() == null)
            throw new IllegalStateException("Marker native boundary requires an observed owner operation");
        if (!acquire.getAsBoolean()) throw new IllegalStateException("Marker world is unloading");
        var leaseReleased = new CompletableFuture<Void>();
        try {
            NativeWork.record(leaseReleased);
        } catch (Throwable enrollmentFailure) {
            try {
                release.run();
            } catch (Throwable releaseFailure) {
                enrollmentFailure.addSuppressed(releaseFailure);
            }
            throw enrollmentFailure;
        }
        var value = new AtomicReference<T>();
        CompletableFuture<T> actual;
        try {
            actual = NativeWork.observeNative(owner, () -> {
                T result = operation.get();
                if (!terminal.getAsBoolean())
                    throw new IllegalStateException("Native marker removal did not reach its terminal state");
                value.set(result);
                return result;
            });
        } catch (Throwable setupFailure) {
            try {
                release.run();
                leaseReleased.complete(null);
            } catch (Throwable releaseFailure) {
                leaseReleased.completeExceptionally(releaseFailure);
            }
            throw setupFailure;
        }
        actual.whenComplete((ignored, nativeFailure) -> {
            try {
                release.run();
                leaseReleased.complete(null);
            } catch (Throwable releaseFailure) {
                leaseReleased.completeExceptionally(releaseFailure);
            }
        });
        // Parent NativeWork already observes actual and leaseReleased. It cannot publish
        // this value successfully before both native descendants and release settle.
        return value.get();
    }
}
