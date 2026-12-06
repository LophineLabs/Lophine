package fun.bm.carpet.lophine.fakeplayer;

import fun.bm.morninggloryclip.annotation.ExtendModule;
import java.util.UUID;
import net.minecraft.network.Connection;

@ExtendModule(module = "carpet", part = "carpet")
public interface FakePlayerAdmission {
    boolean carpet$reserveSyntheticLogin(String name, UUID id, Connection connection);
}
