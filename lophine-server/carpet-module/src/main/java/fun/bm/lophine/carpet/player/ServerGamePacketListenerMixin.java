package fun.bm.lophine.carpet.player;

import carpet.network.CarpetProtocol;
import carpet.network.ServerNetworkHandler;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = ServerGamePacketListenerImpl.class, remap = false)
public abstract class ServerGamePacketListenerMixin {
    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void carpet$payload(ServerboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (packet.payload() instanceof CarpetProtocol.CarpetPayload payload) {
            ServerGamePacketListenerImpl listener = (ServerGamePacketListenerImpl) (Object) this;
            PacketUtils.ensureRunningOnSameThread(packet, listener, player.level());
            ca.spottedleaf.moonrise.common.util.TickThread.ensureTickThread(player, "Carpet payload must run on the owning player region");
            ServerNetworkHandler.onClientData(player, payload.data());
            ci.cancel();
        }
    }
}
