package fun.bm.carpet.lophine.rules;

import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = FlowingFluid.class, remap = false)
public abstract class FlowingFluidMixin {
    @Inject(method = "canHoldAnyFluid(Lnet/minecraft/world/level/block/state/BlockState;)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"),
        cancellable = true, require = 1)
    private static void lophine$protectWashableBlocks(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        // The native LiquidBlockContainer branch has already returned here.
        if (CarpetSettings.liquidDamageDisabled) {
            cir.setReturnValue(state.isAir() || state.is(Blocks.WATER) || state.is(Blocks.LAVA));
        }
    }
}
