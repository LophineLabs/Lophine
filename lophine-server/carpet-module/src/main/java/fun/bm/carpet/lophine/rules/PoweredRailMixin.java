package fun.bm.carpet.lophine.rules;

import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.level.block.PoweredRailBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = PoweredRailBlock.class, remap = false)
public abstract class PoweredRailMixin {
    @ModifyConstant(method = "findPoweredRailSignal(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;ZI)Z",
        constant = @Constant(intValue = 8), require = 1)
    private int lophine$railPowerLimit(int original) {
        return CarpetSettings.railPowerLimit == 9 ? original : CarpetSettings.railPowerLimit - 1;
    }
}
