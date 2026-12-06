package carpet.mixins;

import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = Objective.class, remap = false)
public interface Objective_scarpetMixin {
    @Mutable @Accessor("criteria")
    void setCriterion(ObjectiveCriteria criterion);
}
