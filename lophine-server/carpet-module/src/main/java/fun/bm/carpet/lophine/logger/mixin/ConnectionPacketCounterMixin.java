package fun.bm.carpet.lophine.logger.mixin;

import fun.bm.lophine.carpet.CarpetPacketCounter;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = Connection.class, remap = false)
public abstract class ConnectionPacketCounterMixin {
    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"))
    private void carpet$countIncomingPacket(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
        CarpetPacketCounter.received();
    }

    @Inject(method = "sendPacket", at = @At("HEAD"))
    private void carpet$countOutgoingPacket(Packet<?> packet, ChannelFutureListener listener, boolean flush, CallbackInfo ci) {
        CarpetPacketCounter.sent();
    }
}
