package fun.bm.lophine.carpet.fakeplayer;

import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.network.Connection;

import java.util.UUID;

@ExtendModule(module = "carpet", part = "carpet")
public interface FakePlayerAdmission {
    boolean carpet$reserveSyntheticLogin(String name, UUID id, Connection connection);
}
