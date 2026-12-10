package fun.bm.lophine.carpet.player;

import carpet.network.CarpetProtocol;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.ArrayList;
import java.util.List;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = ServerboundCustomPayloadPacket.class, remap = false)
public abstract class ServerboundPayloadMixin {
    @ModifyArg(method = "<clinit>", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;codec(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$FallbackProvider;Ljava/util/List;)Lnet/minecraft/network/codec/StreamCodec;"), index = 1)
    private static List<CustomPacketPayload.TypeAndCodec<? super FriendlyByteBuf, ?>> carpet$codec(
            List<CustomPacketPayload.TypeAndCodec<? super FriendlyByteBuf, ?>> original) {
        var types = new ArrayList<>(original);
        types.add(new CustomPacketPayload.TypeAndCodec<>(CarpetProtocol.CarpetPayload.TYPE, CarpetProtocol.CarpetPayload.STREAM_CODEC));
        return types;
    }
}
