package fun.bm.carpet.lophine.rules2;
import ca.spottedleaf.moonrise.common.util.TickThread;
import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@ExtendModule(module="carpet",part="carpet")
@Mixin(value=SaplingBlock.class,remap=false)
public abstract class DesertShrubsMixin {
 @Inject(method="advanceTree",at=@At("HEAD"),cancellable=true,require=1)
 private void carpet$dryDesert(ServerLevel level,BlockPos pos,BlockState state,RandomSource random,CallbackInfo ci) {
  if(!CarpetSettings.desertShrubs || state.getValue(SaplingBlock.STAGE)!=1 || !TickThread.isTickThreadFor(level,pos,4)
     || !level.getBiome(pos).is(BiomeTags.HAS_DESERT_PYRAMID))return;
  for(BlockPos at:BlockPos.betweenClosed(pos.offset(-4,-4,-4),pos.offset(4,1,4))) {
   BlockState nearby=level.getBlockStateIfLoaded(at);
   if(nearby==null || nearby.getFluidState().is(FluidTags.WATER))return;
  }
  level.setBlock(pos,Blocks.DEAD_BUSH.defaultBlockState(),Block.UPDATE_ALL);
  ci.cancel();
 }
}
