package fun.bm.carpet.lophine.scarpet2;

import carpet.fakes.MobEntityInterface;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.HashMap;
import java.util.Map;

@ExtendModule(module = "carpet", part = "scarpet")
@Mixin(value = Mob.class, remap = false)
public abstract class MobMixin implements MobEntityInterface {
    @Shadow
    @Final
    protected GoalSelector goalSelector;
    @Shadow
    public GoalSelector targetSelector;
    @Shadow
    public boolean persistenceRequired;

    @Unique
    private Map<String, Goal> carpet$temporaryTasks;

    @Override
    public GoalSelector getAI(boolean target) {
        ca.spottedleaf.moonrise.common.util.TickThread.ensureTickThread((net.minecraft.world.entity.Entity) (Object) this, "Scarpet native bridge requires the entity owner");
        return target ? this.targetSelector : this.goalSelector;
    }

    @Override
    public Map<String, Goal> getTemporaryTasks() {
        ca.spottedleaf.moonrise.common.util.TickThread.ensureTickThread((net.minecraft.world.entity.Entity) (Object) this, "Scarpet native bridge requires the entity owner");
        if (this.carpet$temporaryTasks == null) {
            this.carpet$temporaryTasks = new HashMap<>();
        }
        return this.carpet$temporaryTasks;
    }

    @Override
    public void setPersistence(boolean persistent) {
        ca.spottedleaf.moonrise.common.util.TickThread.ensureTickThread((net.minecraft.world.entity.Entity) (Object) this, "Scarpet native bridge requires the entity owner");
        this.persistenceRequired = persistent;
    }
}
