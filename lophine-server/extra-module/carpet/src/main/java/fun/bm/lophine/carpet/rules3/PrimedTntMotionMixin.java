package fun.bm.lophine.carpet.rules3;

import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = PrimedTnt.class, remap = false)
public abstract class PrimedTntMotionMixin {
    @Inject(method = "<init>(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/entity/LivingEntity;)V",
            at = @At("RETURN"), remap = false, require = 1, expect = 1, allow = 1)
    private void lophine$initialMotion(Level level, double x, double y, double z, LivingEntity owner, CallbackInfo ci) {
        // Retain the native constructor RNG call and all fuse/owner writes.
        // Snapshot each published setting once for this constructor operation.
        double angle = CarpetSettings.hardcodeTNTangle;
        boolean removeMomentum = CarpetSettings.tntPrimerMomentumRemoved;
        PrimedTnt tnt = (PrimedTnt) (Object) this;
        if (angle != -1.0D) {
            tnt.setDeltaMovement(-Math.sin(angle) * 0.02D, 0.2D, -Math.cos(angle) * 0.02D);
        }
        // Historical Carpet ordering: removal takes precedence over fixed angle.
        if (removeMomentum) {
            tnt.setDeltaMovement(0.0D, 0.20000000298023224D, 0.0D);
        }
    }
}
