// SPDX-License-Identifier: MIT
package carpet.script.external;

import ca.spottedleaf.moonrise.common.util.TickThread;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import org.leavesmc.leaves.plugin.MinecraftInternalPlugin;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Native explosion phases remain actor-owned while their real guest decisions are suspended.
 */
public final class ScarpetExplosionActors {
    private ScarpetExplosionActors() {
    }

    public static <T> CompletableFuture<T> world(ServerLevel world, BlockPos position, Supplier<T> operation) {
        if (TickThread.isTickThreadFor(world, position)) {
            try {
                Supplier<T> target = ScarpetRuntime.hasGuestFrame()
                        ? ScarpetRuntime.captureNativeContinuation(operation) : operation;
                return CompletableFuture.completedFuture(target.get());
            } catch (Throwable failure) {
                CompletableFuture<T> failed = CompletableFuture.failedFuture(failure);
                ScarpetNativeWork.record(failed);
                return failed;
            }
        }
        CompletableFuture<T> completed = new CompletableFuture<>();
        ScarpetNativeWork.record(completed);
        try {
            Supplier<T> captured = ScarpetRuntime.captureNativeContinuation(operation);
            world.getServer().server.getRegionScheduler().execute(MinecraftInternalPlugin.INSTANCE, world.getWorld(), position.getX() >> 4, position.getZ() >> 4, () -> completeNow(completed, captured));
        } catch (Throwable failure) {
            completed.completeExceptionally(failure);
        }
        return completed;
    }

    private static <T> void completeNow(CompletableFuture<T> completed, Supplier<T> operation) {
        if (completed.isDone()) return;
        try {
            completed.complete(operation.get());
        } catch (Throwable failure) {
            completed.completeExceptionally(failure);
        }
    }

    public static <T> CompletableFuture<T> entity(Entity entity, Supplier<T> operation) {
        return entity(entity, operation, null);
    }

    /**
     * Yield past this tick, then revalidate the entity's current or retired owner.
     */
    public static <T> CompletableFuture<T> entityLater(Entity entity, Supplier<T> operation) {
        return entity(entity, operation, null, !TickThread.isShutdownThread());
    }

    /**
     * RegionScheduler.execute may drain again in the same tick; a budget yield needs a delayed task.
     */
    public static <T> CompletableFuture<T> worldLater(ServerLevel world, BlockPos position, Supplier<T> operation) {
        if (TickThread.isShutdownThread()) return world(world, position, operation);
        CompletableFuture<T> result = new CompletableFuture<>();
        ScarpetNativeWork.record(result);
        Supplier<T> captured = ScarpetRuntime.captureNativeContinuation(operation);
        try {
            world.getServer().server.getRegionScheduler().runDelayed(MinecraftInternalPlugin.INSTANCE, world.getWorld(),
                    position.getX() >> 4, position.getZ() >> 4, ignored -> completeNow(result, captured), 1L);
        } catch (Throwable failure) {
            result.completeExceptionally(failure);
        }
        return result;
    }

    /**
     * A leftover bot whose actor has retired cannot accept a new explosion hit.
     */
    public static boolean retiredFakePlayer(Entity entity) {
        return entity instanceof fun.bm.lophine.carpet.CarpetFakePlayer
                && entity.getBukkitEntity().taskScheduler.isRetiredOffThread();
    }

    private static <T> CompletableFuture<T> entity(Entity entity, Supplier<T> operation, Supplier<T> unadmittedRetirement) {
        return entity(entity, operation, unadmittedRetirement, false);
    }

    private static <T> CompletableFuture<T> entity(Entity entity, Supplier<T> operation, Supplier<T> unadmittedRetirement, boolean later) {
        if (unadmittedRetirement != null && retiredFakePlayer(entity)) {
            if (ScarpetRuntime.hasGuestFrame()) ScarpetRuntime.captureNativeContinuation(operation);
            return CompletableFuture.completedFuture(unadmittedRetirement.get());
        }
        if (!later && (TickThread.isTickThreadFor(entity) || TickThread.isShutdownThread())) {
            Supplier<T> target = ScarpetRuntime.hasGuestFrame()
                    ? ScarpetRuntime.captureNativeContinuation(operation) : operation;
            try {
                ScarpetRetiredActors.capture(entity);
                T value = target.get();
                // Publish the final owner before completion callbacks can dispatch a death tail.
                ScarpetRetiredActors.capture(entity);
                return CompletableFuture.completedFuture(value);
            } catch (Throwable failure) {
                CompletableFuture<T> failed = CompletableFuture.failedFuture(failure);
                ScarpetNativeWork.record(failed);
                return failed;
            }
        }
        Supplier<T> captured = ScarpetRuntime.captureNativeContinuation(operation);
        CompletableFuture<T> result = new CompletableFuture<>();
        ScarpetNativeWork.record(result);
        try {
            Runnable rejected = () -> {
                if (unadmittedRetirement != null && entity instanceof fun.bm.lophine.carpet.CarpetFakePlayer)
                    result.complete(unadmittedRetirement.get());
                else retired(entity, captured, result, 0, later);
            };
            boolean scheduled = entity.getBukkitEntity().taskScheduler.schedule(ignored -> runEntity(entity, captured, result),
                    ignored -> rejected.run(), 1L);
            if (!scheduled) rejected.run();
        } catch (Throwable failure) {
            result.completeExceptionally(failure);
        }
        return result;
    }

    public static <T> CompletableFuture<T> area(Explosion explosion, ScarpetAttribution.Token attribution, Supplier<T> operation) {
        BlockPos center = BlockPos.containing(explosion.center());
        int radius = (int) Math.ceil(explosion.radius() * 2D) + 2;
        int minX = (center.getX() - radius) >> 4, maxX = (center.getX() + radius) >> 4, minZ = (center.getZ() - radius) >> 4, maxZ = (center.getZ() + radius) >> 4;
        // Attribution is immutable metadata, not an extra block footprint. A distant
        // shooter must not make an explosion load every chunk between both actors.
        // Foreign source calculator calls already use their own source actor and block view.
        Supplier<T> captured = ScarpetRuntime.captureNativeContinuation(() -> ScarpetAttribution.with(attribution, operation));
        // An owned, already-loaded footprint stays on this tick. Ticket-backed
        // runValue always queues after drainTasks and delays Wind Burst.
        CompletableFuture<T> done = fun.bm.lophine.carpet.CarpetRegionLease.runOwnedPhaseValue((ServerLevel) explosion.level(), minX, minZ, maxX, maxZ, lease -> captured.get());
        ScarpetNativeWork.record(done);
        return done;
    }

    private static <T> void runEntity(Entity entity, Supplier<T> operation, CompletableFuture<T> result) {
        if (result.isDone()) return;
        try {
            ScarpetRetiredActors.capture(entity);
            T value = operation.get();
            // Publish the final owner before completion callbacks can dispatch a death tail.
            ScarpetRetiredActors.capture(entity);
            result.complete(value);
        } catch (Throwable failure) {
            result.completeExceptionally(failure);
        }
    }

    private static <T> void retired(Entity entity, Supplier<T> operation, CompletableFuture<T> result, int attempts) {
        retired(entity, operation, result, attempts, false);
    }

    private static <T> void retired(Entity entity, Supplier<T> operation, CompletableFuture<T> result, int attempts, boolean later) {
        if (result.isDone()) return;
        var location = ScarpetRetiredActors.lastOwner(entity);
        if (location == null || attempts == 8) {
            result.completeExceptionally(new IllegalStateException("Native explosion entity lost its final owner"));
            return;
        }
        try {
            if (!later && TickThread.isTickThreadFor(location.world(), location.position())
                    && ScarpetRetiredActors.matchesLastOwner(entity, location)) {
                runEntity(entity, operation, result);
                return;
            }
            Runnable run = () -> {
                if (!ScarpetRetiredActors.matchesLastOwner(entity, location)) {
                    retired(entity, operation, result, attempts + 1);
                    return;
                }
                runEntity(entity, operation, result);
            };
            if (later)
                location.world().getServer().server.getRegionScheduler().runDelayed(MinecraftInternalPlugin.INSTANCE,
                        location.world().getWorld(), location.position().getX() >> 4, location.position().getZ() >> 4, ignored -> run.run(), 1L);
            else
                location.world().getServer().server.getRegionScheduler().execute(MinecraftInternalPlugin.INSTANCE, location.world().getWorld(),
                        location.position().getX() >> 4, location.position().getZ() >> 4, run);
        } catch (Throwable failure) {
            result.completeExceptionally(failure);
        }
    }

    public static <T> CompletableFuture<T> blocks(net.minecraft.world.level.ServerExplosion explosion, java.util.Collection<BlockPos> positions, Supplier<T> operation) {
        return blocks(explosion, positions, operation, false);
    }

    /**
     * A completed block phase retains no live chunk references across its following owner dispatch.
     */
    public static <T> CompletableFuture<T> blockPhase(net.minecraft.world.level.ServerExplosion explosion, java.util.Collection<BlockPos> positions, Supplier<T> operation) {
        var held = blocks(explosion, positions, () -> ScarpetNativeWork.recoverGuestValue(ScarpetNativeWork.observeNative(null, operation)), true);
        var actual = held.thenCompose(ScarpetRuntime.captureNativeFunction(value -> value));
        ScarpetNativeWork.record(actual);
        return actual;
    }

    private static <T> CompletableFuture<T> blocks(net.minecraft.world.level.ServerExplosion explosion, java.util.Collection<BlockPos> positions, Supplier<T> operation, boolean ownedPhase) {
        BlockPos center = BlockPos.containing(explosion.center());
        int minX = center.getX() >> 4, maxX = minX, minZ = center.getZ() >> 4, maxZ = minZ;
        for (BlockPos position : positions) {
            minX = Math.min(minX, position.getX() >> 4);
            maxX = Math.max(maxX, position.getX() >> 4);
            minZ = Math.min(minZ, position.getZ() >> 4);
            maxZ = Math.max(maxZ, position.getZ() >> 4);
        }
        Supplier<T> captured = ScarpetRuntime.captureNativeContinuation(operation);
        CompletableFuture<T> completed = ownedPhase
                ? fun.bm.lophine.carpet.CarpetRegionLease.runOwnedPhaseValue(explosion.level(), minX, minZ, maxX, maxZ, lease -> captured.get())
                : fun.bm.lophine.carpet.CarpetRegionLease.runValue(explosion.level(), minX, minZ, maxX, maxZ, lease -> captured.get());
        ScarpetNativeWork.record(completed);
        return completed;
    }

    /**
     * Admits one actual target phase, including all its post-hit effects, before a snapshot can pause that target.
     */
    public static <T> CompletableFuture<T> admitTarget(Entity target, Supplier<CompletableFuture<T>> acceptedNativePhase) {
        return admitTarget(target, acceptedNativePhase, null);
    }

    /**
     * Retirement may skip an unadmitted bot, never an already accepted hit or its children.
     */
    public static CompletableFuture<Void> admitExplosionTarget(Entity target, Supplier<CompletableFuture<Void>> acceptedNativePhase) {
        return admitTarget(target, acceptedNativePhase, () -> CompletableFuture.completedFuture(null));
    }

    // Lophine start - track the target phase and retire unadmitted optional hits
    private static <T> CompletableFuture<T> admitTarget(Entity target, Supplier<CompletableFuture<T>> acceptedNativePhase,
                                                        Supplier<CompletableFuture<T>> unadmittedRetirement) {
        // Create the observer INSIDE the captured supplier: restoring the initiating flags must not replace its new token or target privilege.
        Supplier<CompletableFuture<T>> admitted = ScarpetRuntime.captureNativeContinuation(() -> targetPhase(target, acceptedNativePhase));
        Supplier<CompletableFuture<T>> admission = () -> {
            if (target instanceof net.minecraft.server.level.ServerPlayer player && !player.isRemoved() && ScarpetPlayerInventoryGate.paused(player))
                return ScarpetPlayerInventoryGate.enqueuePaused(player, admitted, unadmittedRetirement);
            return admitted.get();
        };
        CompletableFuture<T> completed = (unadmittedRetirement == null ? entity(target, admission)
                : entity(target, admission, unadmittedRetirement)).thenCompose(result -> result);
        ScarpetNativeWork.record(completed);
        return completed;
    }

    private static <T> CompletableFuture<T> targetPhase(Entity target, Supplier<CompletableFuture<T>> phase) {
        var observed = ScarpetNativeWork.observeNative(target, () -> {
            if (target instanceof net.minecraft.server.level.ServerPlayer player) {
                try (var accepted = ScarpetPlayerInventoryGate.acceptedScope(player)) {
                    // Fence this target's effects, not the enclosing explosion, which may still need another paused player.
                    // This receipt is gate metadata only; recording it into its own token would await itself.
                    if (!player.isRemoved())
                        ScarpetPlayerInventoryGate.trackAccepted(player, ScarpetNativeWork.completionOf(ScarpetNativeWork.capture()));
                    CompletableFuture<T> actual = phase.get();
                    ScarpetNativeWork.record(actual);
                    return actual;
                }
            }
            CompletableFuture<T> actual = phase.get();
            ScarpetNativeWork.record(actual);
            return actual;
        });
        var actual = ScarpetNativeWork.recoverGuestValue(observed).thenCompose(result -> result);
        ScarpetNativeWork.aliasDependency(actual, observed);
        if (target instanceof net.minecraft.server.level.ServerPlayer player && !player.isRemoved())
            ScarpetPlayerInventoryGate.trackAccepted(player, actual);
        return actual;
    }

    // Lophine end - track the target phase and retire unadmitted optional hits

    /**
     * Returns the real native damage result after all dynamically created damage/death work, never the provisional false.
     */
    public static CompletableFuture<Boolean> hurt(Entity target, ServerLevel world, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return admitTarget(target, () -> hurtAccepted(target, world, source, amount));
    }

    private static CompletableFuture<Boolean> hurtAccepted(Entity target, ServerLevel world, net.minecraft.world.damagesource.DamageSource source, float amount) {
        java.util.List<Entity> related = new java.util.ArrayList<>();
        if (source.getEntity() != null) related.add(source.getEntity());
        if (source.getDirectEntity() != null) related.add(source.getDirectEntity());
        CompletableFuture<Boolean> completed = ScarpetAttribution.snapshot(related).thenCompose(attribution ->
                entity(target, () -> ScarpetAttribution.with(attribution, () -> {
                    var before = ScarpetDamageContinuations.pendingResult(target);
                    var deferred = new java.util.concurrent.atomic.AtomicReference<CompletableFuture<Boolean>>();
                    var actual = ScarpetNativeWork.observeNative(target, () -> {
                        boolean immediate = target.hurtServer(world, source, amount);
                        var after = ScarpetDamageContinuations.pendingResult(target);
                        if (after != null && after != before) deferred.set(after);
                        return immediate;
                    });
                    return ScarpetNativeWork.recoverGuestValue(actual).thenCompose(immediate -> deferred.get() == null ? CompletableFuture.completedFuture(immediate) : deferred.get());
                }))).thenCompose(result -> result);
        ScarpetNativeWork.record(completed);
        return completed;
    }

    public static CompletableFuture<ScarpetAttribution.Token> currentAttribution(Explosion explosion) {
        CompletableFuture<ScarpetAttribution.Token> current = ScarpetAttribution.refreshExplosion(explosion);
        ScarpetNativeWork.record(current);
        return current;
    }
}
