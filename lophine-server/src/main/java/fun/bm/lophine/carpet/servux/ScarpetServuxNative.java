package fun.bm.lophine.carpet.servux;

import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.leavesmc.leaves.protocol.servux.litematics.utils.EntityUtils;

/**
 * Carpet/scarpet-module implementation of region-threaded Servux entity-tree spawning. It lives under
 * {@code fun/bm/lophine/carpet/**} and is therefore excluded from the base (version-1) build. Core
 * Servux code reaches it reflectively through {@link fun.bm.lophine.bridge.ScarpetBridge} and falls
 * back to synchronous spawning when this module is absent.
 */
public final class ScarpetServuxNative {
    private ScarpetServuxNative() {
    }

    /**
     * Native root-add result governs all passengers; no queued false can discard the passenger tail.
     */
    public static CompletableFuture<Void> spawnNativeAsync(Entity entity, ServerLevel originalWorld) {
        var actual = new CompletableFuture<Void>();
        carpet.script.external.ScarpetNativeWork.record(actual);
        carpet.script.external.ScarpetNativeWork.trackNative(originalWorld.getServer(), actual);
        try {
            var body = carpetSpawnTree(entity, originalWorld);
            carpet.script.external.ScarpetNativeWork.aliasDependency(actual, body);
            body.whenComplete((ignored, failure) -> {
                if (failure == null) actual.complete(null);
                else actual.completeExceptionally(failure);
            });
        } catch (Throwable failure) {
            actual.completeExceptionally(failure);
        }
        return actual;
    }

    private static <T> CompletableFuture<T> carpetActor(Entity entity, java.util.function.Supplier<T> operation) {
        var actual = carpet.script.external.ScarpetExplosionActors.entity(entity, () ->
                        carpet.script.external.ScarpetNativeWork.recoverGuestValue(carpet.script.external.ScarpetNativeWork.observeNative(entity, operation)))
                .thenCompose(value -> value);
        carpet.script.external.ScarpetNativeWork.record(actual);
        return actual;
    }

    private static CompletableFuture<Void> carpetSpawnTree(Entity entity, ServerLevel originalWorld) {
        return carpetActor(entity, () -> entity.passengers).thenCompose(carpet.script.external.ScarpetRuntime.captureNativeFunction(passengers ->
                carpetActor(entity, () -> entity.blockPosition().immutable())
                        .thenCompose(carpet.script.external.ScarpetRuntime.captureNativeFunction(origin ->
                                fun.bm.lophine.carpet.org.OrgBlockDropRouting.worldNative(originalWorld, origin,
                                        () -> originalWorld.carpetAddFreshEntityNativeAsync(entity, org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.DEFAULT))))
                        .thenCompose(value -> value).thenCompose(carpet.script.external.ScarpetRuntime.captureNativeFunction(added -> {
                            if (!added || passengers.isEmpty())
                                return CompletableFuture.completedFuture(null);
                            CompletableFuture<Void> tail = CompletableFuture.completedFuture(null);
                            for (Entity passenger : passengers)
                                tail = tail.thenCompose(carpet.script.external.ScarpetRuntime.captureNativeFunction(ignored ->
                                        carpetActor(entity, () -> new net.minecraft.world.phys.Vec3(entity.getX(), entity.getY() + entity.getPassengerRidingPosition(passenger).y(), entity.getZ()))
                                                .thenCompose(carpet.script.external.ScarpetRuntime.captureNativeFunction(position -> carpetActor(passenger, () -> {
                                                    passenger.snapTo(position.x, position.y, position.z, passenger.getYRot(), passenger.getXRot());
                                                    EntityUtils.setEntityRotations(passenger, passenger.getYRot(), passenger.getXRot());
                                                    carpet.script.external.ScarpetRetiredActors.capture(passenger);
                                                    return null;
                                                }))).thenCompose(carpet.script.external.ScarpetRuntime.captureNativeFunction(ignoredPosition -> carpetSpawnTree(passenger, originalWorld)))));
                            carpet.script.external.ScarpetNativeWork.record(tail);
                            return tail;
                        }))));
    }
}
