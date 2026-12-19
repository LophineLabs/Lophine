package fun.bm.lophine.carpet.mixin;

import ca.spottedleaf.moonrise.common.util.TickThread;
import carpet.fakes.WorldChunkInterface;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = LevelChunk.class, remap = false)
public abstract class LevelChunkMixin implements WorldChunkInterface {
    @Shadow @Final private ServerLevel level;
    @Unique private @Nullable BlockEntity lophine$placing;

    // Stage one object on the owning chunk only. Nested placements restore the outer
    // scope. Consumption by the factory is the receipt, even if physics immediately
    // breaks the restored block or starts a second piston movement.
    @Override
    public @Nullable BlockState setBlockStateWithBlockEntity(BlockPos pos, BlockState state, BlockEntity entity, int flags) {
        if (!TickThread.isTickThreadFor(this.level, pos) || !pos.equals(entity.getBlockPos())
                || !entity.isValidBlockState(state) || entity.getLevel() != this.level
                || this.level.getChunkIfLoadedImmediately(pos.getX() >> 4, pos.getZ() >> 4) != (Object) this) return null;
        var data = this.level.getCurrentWorldData();
        if (data.captureTreeGeneration || data.captureBlockStates) return null;
        BlockState old = this.level.getBlockState(pos);
        if (!old.is(Blocks.MOVING_PISTON) || ((LevelChunk) (Object) this).getBlockEntity(pos) != null) return null;
        BlockEntity previous = this.lophine$placing;
        this.lophine$placing = entity;
        try {
            // The piston already detached its own entity. An IMMEDIATE lookup in
            // preRemoveSideEffects would create and empty the incoming container.
            this.level.setBlock(pos, state, flags | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS);
            return this.lophine$placing == null ? old : null;
        } finally {
            this.lophine$placing = previous;
        }
    }

    @WrapOperation(method = {"setBlockState", "createBlockEntity"}, require = 2, allow = 2,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/EntityBlock;newBlockEntity(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
    private @Nullable BlockEntity lophine$restore(EntityBlock block, BlockPos pos, BlockState state, Operation<BlockEntity> original) {
        BlockEntity entity = this.lophine$placing;
        if (entity == null || !pos.equals(entity.getBlockPos()) || !entity.isValidBlockState(state)) {
            return original.call(block, pos, state);
        }
        this.lophine$placing = null;
        entity.setBlockState(state);
        return entity;
    }
}
