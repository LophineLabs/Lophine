package fun.bm.lophine.carpet.player;

import carpet.fakes.ServerGamePacketListenerImplInterface;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.network.Connection;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = ServerCommonPacketListenerImpl.class, remap = false)
public interface ServerCommonPacketListenerMixin extends ServerGamePacketListenerImplInterface {
    @Override
    @Accessor("connection")
    Connection getConnection();
}
