package fun.bm.carpet.lophine.rules4;

import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = LivingEntity.class, remap = false)
public abstract class CreativeFlySpeedMixin {
    @Shadow(remap = false)
    protected abstract float getFlyingSpeed();

    @Inject(method = "getFrictionInfluencedSpeed(F)F", at = @At("HEAD"),
            cancellable = true, remap = false, require = 1, expect = 1, allow = 1)
    private void lophine$creativeFlySpeed(float blockFriction, CallbackInfoReturnable<Float> cir) {
        double multiplier = CarpetSettings.creativeFlySpeed;
        if (multiplier != 1.0D && (Object) this instanceof Player player
                && player.getAbilities().flying && !player.onGround()) {
            cir.setReturnValue(this.getFlyingSpeed() * (float) multiplier);
        }
    }
}
