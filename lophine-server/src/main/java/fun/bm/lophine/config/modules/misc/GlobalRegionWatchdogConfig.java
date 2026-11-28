package fun.bm.lophine.config.modules.misc;

import me.earthme.luminol.api.config.annotation.ConfigClassInfo;
import me.earthme.luminol.api.config.annotation.ConfigInfo;
import me.earthme.luminol.api.config.annotation.DoNotLoad;
import me.earthme.luminol.api.config.enums.EnumConfigCategory;
import me.earthme.luminol.api.config.enums.EnumLoadType;

@ConfigClassInfo(category = EnumConfigCategory.MISC, name = "global-region-watchdog")
public class GlobalRegionWatchdogConfig {
    @ConfigInfo(name = "enabled")
    @DoNotLoad(when = EnumLoadType.RELOAD)
    public static boolean enabled = false;

    @ConfigInfo(name = "timeout-ms")
    @DoNotLoad(when = EnumLoadType.RELOAD)
    public static long timeoutMs = 60000L;
}
