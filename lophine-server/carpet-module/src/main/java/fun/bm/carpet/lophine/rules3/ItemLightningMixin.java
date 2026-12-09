package fun.bm.carpet.lophine.rules3;

import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = ItemEntity.class, remap = false)
public abstract class ItemLightningMixin extends Entity {
    @Shadow(remap = false)
    private int age;

    protected ItemLightningMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    // ItemEntity inherits this callback from Entity. Keep the complete native
    // fire/damage/event path except for the historical <= 8 tick protection.
    @Override
    public void thunderHit(ServerLevel level, LightningBolt lightning) {
        if (!CarpetSettings.lightningKillsDropsFix || this.age > 8) {
            super.thunderHit(level, lightning);
        }
    }
}
