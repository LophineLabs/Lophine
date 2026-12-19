package fun.bm.lophine.config.modules.function.protocol;

import me.earthme.luminol.api.config.annotation.ConfigClassInfo;
import me.earthme.luminol.api.config.annotation.ConfigInfo;
import me.earthme.luminol.api.config.enums.EnumConfigCategory;
import me.earthme.luminol.config.ConfigManager;
import me.earthme.luminol.config.ConfigPaths;
import me.earthme.luminol.config.ConfigsInstance;

@ConfigClassInfo(category = EnumConfigCategory.FUNCTION, name = "jade", directory = {"protocol"})
public class JadeProtocolConfig {
    @ConfigInfo(name = "enabled")
    public static volatile boolean enabled = false;

    public static final int MAX_POSITION_DEVIATION_LIMIT = 1000;

    @ConfigInfo(name = "max_position_deviation")
    public static volatile int maxPositionDeviation = 21;

    public static int positionDeviation() {
        return Math.clamp(maxPositionDeviation, 0, MAX_POSITION_DEVIATION_LIMIT);
    }

    public static boolean setPositionDeviation(int value) throws ReflectiveOperationException {
        var module = JadeProtocolConfig.class.getAnnotation(ConfigClassInfo.class);
        var field = JadeProtocolConfig.class.getField("maxPositionDeviation");
        String key = ConfigPaths.resolve(module, field.getAnnotation(ConfigInfo.class));
        var config = ConfigManager.getConfigs("lophine");
        return config != null && config.applySingleConfig(key, value, true) != ConfigsInstance.SingleConfigResult.UNKNOWN_KEY;
    }
}
