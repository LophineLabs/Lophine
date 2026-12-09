package fun.bm.carpet.lophine.rules2;

import ca.spottedleaf.moonrise.common.util.TickThread;
import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = Guardian.class, remap = false)
public abstract class GuardianConversionMixin extends Monster {
    protected GuardianConversionMixin(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    public void thunderHit(ServerLevel supplied, LightningBolt lightning) {
        if (CarpetSettings.renewableSponges && !this.isRemoved() && !((Object) this instanceof ElderGuardian) && supplied == this.level()) {
            TickThread.ensureTickThread(this, "Carpet guardian conversion must own its entity");
            ElderGuardian elder = new ElderGuardian(EntityTypes.ELDER_GUARDIAN, this.level());
            elder.snapTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
            elder.finalizeSpawn(supplied, supplied.getCurrentDifficultyAt(this.blockPosition()), EntitySpawnReason.CONVERSION, null);
            elder.setNoAi(this.isNoAi());
            if (this.hasCustomName()) {
                elder.setCustomName(this.getCustomName());
                elder.setCustomNameVisible(this.isCustomNameVisible());
            }
            if (supplied.addFreshEntity(elder, org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.LIGHTNING)) {
                this.discard(org.bukkit.event.entity.EntityRemoveEvent.Cause.TRANSFORMATION);
                return;
            }
        }
        super.thunderHit(supplied, lightning);
    }
}
