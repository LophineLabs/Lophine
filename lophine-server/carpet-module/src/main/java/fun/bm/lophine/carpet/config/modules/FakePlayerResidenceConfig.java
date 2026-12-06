package fun.bm.lophine.carpet.config.modules;

import fun.bm.morninggloryclip.annotation.ExtendModule;
import me.earthme.luminol.api.config.annotation.ConfigClassInfo;
import me.earthme.luminol.api.config.annotation.ConfigInfo;
import me.earthme.luminol.api.config.enums.EnumConfigCategory;

@ExtendModule(module = "carpet", part = "carpet")
@ConfigClassInfo(category = EnumConfigCategory.ROOT, name = "fakeplayer", directory = {"carpet"})
public class FakePlayerResidenceConfig {
    @ConfigInfo(name = "fakePlayerResident")
    public static volatile boolean fakePlayerResident = false;
}
