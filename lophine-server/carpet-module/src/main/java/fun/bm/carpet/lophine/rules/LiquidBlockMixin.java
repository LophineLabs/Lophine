package fun.bm.carpet.lophine.rules;

import carpet.CarpetSettings;
import ca.spottedleaf.moonrise.common.util.TickThread;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.LevelEvent;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = LiquidBlock.class, remap = false)
public abstract class LiquidBlockMixin {
    @Redirect(method = "shouldSpreadLiquid(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z",
        at = @At(value = "INVOKE", target = "Lorg/bukkit/craftbukkit/event/CraftEventFactory;handleBlockFormEvent(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"),
        require = 2, expect = 2, allow = 2)
    private boolean lophine$renewableCobbledDeepslate(Level level, BlockPos pos, BlockState formedState, int flags) {
        // The native water-contact branch already chose cobblestone only for
        // flowing lava. Source lava still forms obsidian; basalt is unchanged.
        if (CarpetSettings.renewableDeepslate && formedState.is(Blocks.COBBLESTONE)
            && level.dimension() == Level.OVERWORLD && pos.getY() < 0) {
            formedState = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        }
        return CraftEventFactory.handleBlockFormEvent(level, pos, formedState, flags);
    }

    @Inject(method = "shouldSpreadLiquid(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z",
        at = @At("TAIL"), cancellable = true, require = 1)
    private void lophine$renewableBlackstone(Level level, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (!CarpetSettings.renewableBlackstone || !state.getFluidState().is(FluidTags.LAVA)) return;
        for (Direction direction : Direction.values()) {
            if (direction == Direction.DOWN) continue;
            BlockPos neighbor = pos.relative(direction);
            if (!TickThread.isTickThreadFor(level, neighbor)) continue;
            BlockState neighborState = level.getBlockStateIfLoaded(neighbor);
            if (neighborState != null && neighborState.is(Blocks.BLUE_ICE)) {
                if (CraftEventFactory.handleBlockFormEvent(level, pos, Blocks.BLACKSTONE.defaultBlockState(), Block.UPDATE_ALL)) {
                    level.levelEvent(LevelEvent.LAVA_FIZZ, pos, 0);
                }
                cir.setReturnValue(false);
                return;
            }
        }
    }
}
