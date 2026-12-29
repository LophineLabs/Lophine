package fun.bm.lophine.config.modules.experiment;

import fun.bm.lophine.enums.GlobalEntitiesCounterType;
import me.earthme.luminol.api.config.WorldValue;
import me.earthme.luminol.api.config.WorldValues;
import me.earthme.luminol.api.config.annotation.ConfigClassInfo;
import me.earthme.luminol.api.config.annotation.ConfigInfo;
import me.earthme.luminol.api.config.annotation.DoNotLoad;
import me.earthme.luminol.api.config.enums.EnumConfigCategory;
import me.earthme.luminol.api.config.enums.EnumLoadType;

@ConfigClassInfo(name = "global_entities_counter", category = EnumConfigCategory.EXPERIMENT)
public class GlobalEntitiesCounter {
    @DoNotLoad(when = EnumLoadType.RELOAD)
    @ConfigInfo(name = "version")
    public static final WorldValue<GlobalEntitiesCounterType> type = WorldValues.key(GlobalEntitiesCounterType.DISABLED);

    public static boolean isEnabled() {
        return type.get().isEnabled();
    }

    public static GlobalEntitiesCounterType modeFor(net.minecraft.server.level.ServerLevel level) {
        var configured = level.luminolWorldConfig().get(type);
        return configured != null ? configured : type.global();
    }

    public static boolean isAsync() {
        return type.get().isAsync();
    }

    public static boolean isDefaultModule() {
        return type.get().isDefaultModule();
    }
}
