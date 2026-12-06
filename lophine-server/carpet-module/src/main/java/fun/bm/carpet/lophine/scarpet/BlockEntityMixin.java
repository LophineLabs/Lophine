package fun.bm.carpet.lophine.scarpet;

import carpet.fakes.BlockEntityInterface;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

@ExtendModule(module = "carpet", part = "scarpet")
@Mixin(value = BlockEntity.class, remap = false)
public abstract class BlockEntityMixin implements BlockEntityInterface {
    @Shadow @Final @Mutable protected BlockPos worldPosition;
    @Override public void setCMPos(BlockPos pos) { this.worldPosition = pos; }
}
