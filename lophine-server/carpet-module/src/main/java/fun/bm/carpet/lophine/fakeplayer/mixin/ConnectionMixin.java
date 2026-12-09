package fun.bm.carpet.lophine.fakeplayer.mixin;

import fun.bm.carpet.lophine.fakeplayer.FakePlayerTransport;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = Connection.class, remap = false)
abstract class ConnectionMixin implements FakePlayerTransport {
    @Shadow
    private volatile PacketListener packetListener;

    @Override
    public void carpet$bindSyntheticListener(PacketListener listener) {
        this.packetListener = listener;
    }
}
