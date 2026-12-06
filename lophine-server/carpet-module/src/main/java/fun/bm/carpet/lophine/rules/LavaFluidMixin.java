package fun.bm.carpet.lophine.rules;

import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.LavaFluid;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = LavaFluid.class, remap = false)
public abstract class LavaFluidMixin {
    @Redirect(method = "spreadTo(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;Lnet/minecraft/world/level/material/FluidState;)V",
        at = @At(value = "INVOKE", target = "Lorg/bukkit/craftbukkit/event/CraftEventFactory;handleBlockFormEvent(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"), require = 1)
    private boolean lophine$renewableDeepslate(Level level, BlockPos pos, BlockState formedState, int flags) {
        // Keep native downward-lava/water checks, event cancellation and fizz.
        if (CarpetSettings.renewableDeepslate && formedState.is(Blocks.STONE)
            && level.dimension() == Level.OVERWORLD && pos.getY() < 0) {
            formedState = Blocks.DEEPSLATE.defaultBlockState();
        }
        return CraftEventFactory.handleBlockFormEvent(level, pos, formedState, flags);
    }
}
