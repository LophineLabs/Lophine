package fun.bm.carpet.lophine.player;

import fun.bm.carpet.lophine.command.CarpetCommandCapture;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = ServerPlayer.class, remap = false)
public abstract class CommandPlayerOutputMixin {
    @Shadow
    public ServerGamePacketListenerImpl connection;

    // Native visibility admission has passed here; no transport completion listener
    // has been registered. Reroute the semantic message, not a callback-bearing send.
    @Inject(method = "sendSystemMessage(Lnet/minecraft/network/chat/Component;Z)V",
            at = @At(value = "NEW", target = "net/minecraft/network/protocol/game/ClientboundSystemChatPacket"),
            cancellable = true, require = 1, expect = 1, allow = 1)
    private void carpet$commandMessage(Component message, boolean overlay, CallbackInfo ci) {
        if (CarpetCommandCapture.captureMessage(this.connection, message, overlay)) ci.cancel();
    }
}
