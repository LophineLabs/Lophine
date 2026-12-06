package fun.bm.carpet.lophine.rules;

import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.InfestedBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = InfestedBlock.class, remap = false)
public abstract class InfestedBlockMixin {
    @Inject(method = "spawnInfestation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Silverfish;spawnAnim()V", shift = At.Shift.AFTER), require = 1)
    private void lophine$silverfishGravel(ServerLevel level, BlockPos pos, CallbackInfo ci) {
        if (CarpetSettings.silverFishDropGravel) {
            Block.popResource(level, pos, new ItemStack(Blocks.GRAVEL));
        }
    }
}
