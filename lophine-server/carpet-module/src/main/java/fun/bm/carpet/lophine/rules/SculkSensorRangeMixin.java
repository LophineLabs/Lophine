package fun.bm.carpet.lophine.rules;

import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(targets = "net.minecraft.world.level.block.entity.SculkSensorBlockEntity$VibrationUser", remap = false)
public abstract class SculkSensorRangeMixin {
    // Only change the native fallback; Paper's per-block rangeOverride returns first.
    @ModifyConstant(method = "getListenerRadius()I", constant = @Constant(intValue = 8), require = 1)
    private int lophine$sensorRange(int original) {
        return CarpetSettings.sculkSensorRange == 8 ? original : CarpetSettings.sculkSensorRange;
    }
}
