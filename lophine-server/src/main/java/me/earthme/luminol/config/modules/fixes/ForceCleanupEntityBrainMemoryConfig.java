package me.earthme.luminol.config.modules.fixes;

import me.earthme.luminol.api.config.WorldValue;
import me.earthme.luminol.api.config.WorldValues;
import me.earthme.luminol.api.config.annotation.ConfigClassInfo;
import me.earthme.luminol.api.config.annotation.ConfigInfo;
import me.earthme.luminol.api.config.enums.EnumConfigCategory;

@ConfigClassInfo(category = EnumConfigCategory.FIXES, name = "force_cleanup_drop_non_owned_entity_memory_module")
public class ForceCleanupEntityBrainMemoryConfig {
    @ConfigInfo(name = "enabled_for_entity")
    public static final WorldValue<Boolean> enabledForEntity = WorldValues.key(false);

    @ConfigInfo(name = "enabled_for_entity_list")
    public static final WorldValue<Boolean> enabledForEntityList = WorldValues.key(false);

    @ConfigInfo(name = "enabled_for_nearest_living_entities")
    public static final WorldValue<Boolean> enabledForNearestLivingEntities = WorldValues.key(false);

    @ConfigInfo(name = "enabled_for_block_pos")
    public static final WorldValue<Boolean> enabledForBlockPos = WorldValues.key(false);

    @ConfigInfo(name = "enabled_for_position_tracker")
    public static final WorldValue<Boolean> enabledForPositionTracker = WorldValues.key(false);
}
