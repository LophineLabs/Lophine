package fun.bm.carpet.lophine.rules;

import carpet.CarpetSettings;
import ca.spottedleaf.moonrise.common.util.TickThread;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = PistonStructureResolver.class, priority = 420, remap = false)
public abstract class PistonPushLimitMixin {
    @Unique private boolean lophine$pushAdmissionFailed;
    @Unique private int lophine$pushLimitForResolve;

    @Inject(method = "resolve()Z", at = @At("HEAD"), require = 1)
    private void lophine$resetPushAdmission(CallbackInfoReturnable<Boolean> cir) {
        this.lophine$pushAdmissionFailed = false;
        // A command can publish a new rule while this region is traversing.
        // Use one value for both the depth limit and admission of every read.
        this.lophine$pushLimitForResolve = CarpetSettings.pushLimit;
    }

    @Inject(method = "resolve()Z", at = @At("RETURN"), cancellable = true, require = 5, expect = 5, allow = 5)
    private void lophine$rejectUnadmittedPush(CallbackInfoReturnable<Boolean> cir) {
        // Synthetic blockers terminate traversal safely, but the native sticky
        // rear/side paths can accept them. Reject the complete plan before the
        // caller can publish a piston event or mutate any world blocks.
        if (this.lophine$pushAdmissionFailed) cir.setReturnValue(false);
    }

    @ModifyConstant(method = "addBlockLine(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z",
        constant = @Constant(intValue = 12), require = 3, expect = 3, allow = 3)
    private int lophine$pushLimit(int original) {
        return this.lophine$pushLimitForResolve == 12 ? original : this.lophine$pushLimitForResolve;
    }

    @Redirect(method = "resolve()Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"),
        require = 2, expect = 2, allow = 2)
    private BlockState lophine$ownedResolvePath(Level level, BlockPos pos) {
        return this.lophine$readOwnedPushPath(level, pos);
    }

    @Redirect(method = "addBlockLine(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"),
        require = 4, expect = 4, allow = 4)
    private BlockState lophine$ownedBlockLine(Level level, BlockPos pos) {
        return this.lophine$readOwnedPushPath(level, pos);
    }

    @Redirect(method = "addBranchingBlocks(Lnet/minecraft/core/BlockPos;)Z",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"),
        require = 2, expect = 2, allow = 2)
    private BlockState lophine$ownedStickyBranches(Level level, BlockPos pos) {
        return this.lophine$readOwnedPushPath(level, pos);
    }

    @Unique
    private BlockState lophine$readOwnedPushPath(Level level, BlockPos pos) {
        if (this.lophine$pushLimitForResolve == 12) return level.getBlockState(pos);
        // Include adjacent block updates in the ownership check. Configured limits
        // must not expand a piston operation into unowned or unloaded chunks.
        if (TickThread.isTickThreadFor(level, pos, 1)) {
            BlockState state = level.getBlockStateIfLoaded(pos);
            if (state != null) return state;
        }
        this.lophine$pushAdmissionFailed = true;
        return Blocks.OBSIDIAN.defaultBlockState();
    }
}
