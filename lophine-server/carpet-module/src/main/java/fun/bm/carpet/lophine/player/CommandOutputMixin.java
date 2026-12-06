package fun.bm.carpet.lophine.player;

import fun.bm.carpet.lophine.command.CarpetCommandCapture;

import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = ServerCommonPacketListenerImpl.class, remap = false)
public abstract class CommandOutputMixin {
    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V", at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void carpet$output(Packet<?> packet, ChannelFutureListener callback, CallbackInfo ci) {
        // Callback-bearing transport packets retain the native delivery and completion contract.
        if (callback == null && CarpetCommandCapture.capturePacket(this, packet)) {
            ci.cancel();
        }
    }
}
