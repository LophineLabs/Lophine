package fun.bm.carpet.lophine.rules2;
import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@ExtendModule(module="carpet",part="carpet")
@Mixin(value=Item.class,remap=false)
public abstract class MissingToolsMixin {
 @Inject(method="getDestroySpeed",at=@At("HEAD"),cancellable=true,require=1)
 private void carpet$glassTool(ItemStack stack,BlockState state,CallbackInfoReturnable<Float> cir) {
  if(CarpetSettings.missingTools && state.getSoundType()==SoundType.GLASS && stack.is(ItemTags.PICKAXES)) {
   var tool=stack.get(DataComponents.TOOL);
   if(tool!=null)cir.setReturnValue(tool.getMiningSpeed(Blocks.STONE.defaultBlockState()));
  }
 }
}
