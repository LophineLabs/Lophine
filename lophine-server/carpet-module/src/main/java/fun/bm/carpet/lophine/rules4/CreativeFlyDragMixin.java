package fun.bm.carpet.lophine.rules4;

import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = LivingEntity.class, remap = false)
public abstract class CreativeFlyDragMixin {
    @ModifyConstant(method = "travelInAir(Lnet/minecraft/world/phys/Vec3;)V",
            constant = @Constant(floatValue = 0.91F), remap = false, require = 1, expect = 1, allow = 1)
    private float lophine$creativeFlyDrag(float original) {
        double drag = CarpetSettings.creativeFlyDrag;
        if (drag != 0.09D && (Object) this instanceof Player player
                && player.getAbilities().flying && !player.onGround()) {
            // The native AIR_DRAG_MODIFIER calculation still follows this base.
            return (float) (1.0D - drag);
        }
        return original;
    }
}
