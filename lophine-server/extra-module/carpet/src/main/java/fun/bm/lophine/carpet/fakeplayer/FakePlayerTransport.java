package fun.bm.lophine.carpet.fakeplayer;

import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.network.PacketListener;

@ExtendModule(module = "carpet", part = "carpet")
public interface FakePlayerTransport {
    void carpet$bindSyntheticListener(PacketListener listener);
}
