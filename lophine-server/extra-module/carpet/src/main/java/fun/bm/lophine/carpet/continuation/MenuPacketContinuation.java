// Adapted from the menu subset of ScarpetNativeContinuations and ScarpetRuntime.deferAcceptedDecisions
// at Lophine ee503265c3b885f5a01f35f0a0ecaaaa67a8f24f. VM submission remains an explicit prerequisite.
package fun.bm.lophine.carpet.continuation;

import ca.spottedleaf.moonrise.common.util.TickThread;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundPlaceRecipePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;

/**
 * Dormant menu packet adapter. No Mixin invokes it until the serialized interpreter callback bridge is ready.
 * The supplied decision must enqueue guest work; it must never evaluate a UDF on the source region thread.
 */
@ExtendModule(module = "carpet", part = "scarpet")
public final class MenuPacketContinuation {
    private record Pending(MinecraftServer server, NativeDecisionContinuation.Operation operation) {
    }

    private static final Map<ServerPlayer, Map<Object, Pending>> PENDING = new IdentityHashMap<>();

    private MenuPacketContinuation() {
    }

    public static NativeDecisionContinuation.Operation click(ServerGamePacketListenerImpl connection,
                                                             ServerboundContainerClickPacket packet, Supplier<? extends CompletionStage<Boolean>> decision) {
        return defer(connection, packet, packet.containerId(), decision, () -> connection.handleContainerClick(packet));
    }

    public static NativeDecisionContinuation.Operation button(ServerGamePacketListenerImpl connection,
                                                              ServerboundContainerButtonClickPacket packet, Supplier<? extends CompletionStage<Boolean>> decision) {
        return defer(connection, packet, packet.containerId(), decision, () -> connection.handleContainerButtonClick(packet));
    }

    public static NativeDecisionContinuation.Operation recipe(ServerGamePacketListenerImpl connection,
                                                              ServerboundPlaceRecipePacket packet, Supplier<? extends CompletionStage<Boolean>> decision) {
        return defer(connection, packet, packet.containerId(), decision, () -> connection.handlePlaceRecipe(packet));
    }

    private static NativeDecisionContinuation.Operation defer(ServerGamePacketListenerImpl connection, Object packet,
                                                              int container, Supplier<? extends CompletionStage<Boolean>> decision, Runnable replay) {
        Objects.requireNonNull(decision);
        ServerPlayer player = connection.player;
        TickThread.ensureTickThread(player, "Scarpet menu packet admission must own its player");
        if (PacketReplay.isReplaying(packet) || player.isSpectator() || player.containerMenu.containerId != container
                || !player.containerMenu.stillValid(player)) return null;
        MenuSnapshot snapshot = MenuSnapshot.capture(player);
        CompletableFuture<Boolean> captured = new CompletableFuture<>();
        NativeDecisionContinuation.Operation operation;
        synchronized (PENDING) {
            Map<Object, Pending> pending = PENDING.computeIfAbsent(player, ignored -> new IdentityHashMap<>());
            Pending existing = pending.get(packet);
            if (existing != null) return existing.operation();
            operation = NativeDecisionContinuation.defer(captured,
                    (action, retired) -> player.getBukkitEntity().taskScheduler.schedule(owned -> {
                        if (owned != player || player.isRemoved()) retired.run();
                        else {
                            TickThread.ensureTickThread(player, "Scarpet menu continuation must own its player");
                            action.run();
                        }
                    }, ignored -> retired.run(), 1L),
                    () -> player.connection == connection && !player.hasDisconnected() && snapshot.valid(player),
                    () -> {
                        PacketReplay.run(packet, replay);
                        return CompletableFuture.completedFuture(null);
                    }, () -> {
                        if (player.connection == connection && !player.hasDisconnected())
                            player.containerMenu.sendAllDataToRemote();
                        return CompletableFuture.completedFuture(null);
                    });
            pending.put(packet, new Pending(player.level().getServer(), operation));
        }
        operation.completion().whenComplete((ignored, failure) -> {
            synchronized (PENDING) {
                Map<Object, Pending> pending = PENDING.get(player);
                if (pending == null) return;
                Pending current = pending.get(packet);
                if (current != null && current.operation() == operation) pending.remove(packet);
                if (pending.isEmpty()) PENDING.remove(player);
            }
        });
        try {
            Objects.requireNonNull(decision.get(), "Menu callback must report its actual decision").whenComplete((cancelled, failure) -> {
                if (failure == null) captured.complete(cancelled);
                else captured.completeExceptionally(failure);
            });
        } catch (Throwable failure) {
            captured.completeExceptionally(failure);
        }
        return operation;
    }

    /**
     * Called by the coordinated runtime shutdown, before retiring its pending owner schedulers.
     */
    public static void cancelPending(MinecraftServer server, Throwable failure) {
        NativeDecisionContinuation.Operation[] operations;
        synchronized (PENDING) {
            operations = PENDING.values().stream().flatMap(pending -> pending.values().stream())
                    .filter(pending -> pending.server() == server).map(Pending::operation)
                    .toArray(NativeDecisionContinuation.Operation[]::new);
        }
        for (NativeDecisionContinuation.Operation operation : operations) operation.cancelPending(failure);
    }
}
