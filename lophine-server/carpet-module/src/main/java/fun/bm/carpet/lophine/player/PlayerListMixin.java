package fun.bm.carpet.lophine.player;

import carpet.logging.LoggerRegistry;
import carpet.network.ServerNetworkHandler;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * These callbacks run on the player's owning region, after successful placement.
 */
@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = PlayerList.class, remap = false)
public abstract class PlayerListMixin {
    @Inject(method = "placeNewPlayer", at = @At("RETURN"))
    private void carpet$joined(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
        ServerNetworkHandler.onPlayerJoin(player);
        LoggerRegistry.playerConnected(player);
        // Scarpet and extension callbacks need a separate Folia-aware executor.
        // They access global script state and live entity state in the same callback.
    }

    @Inject(method = "remove(Lnet/minecraft/server/level/ServerPlayer;Lnet/kyori/adventure/text/Component;)Lnet/kyori/adventure/text/Component;", at = @At("HEAD"))
    private void carpet$left(ServerPlayer player, net.kyori.adventure.text.Component message,
                             CallbackInfoReturnable<net.kyori.adventure.text.Component> cir) {
        ServerNetworkHandler.onPlayerLoggedOut(player);
        LoggerRegistry.playerDisconnected(player);
    }
}
