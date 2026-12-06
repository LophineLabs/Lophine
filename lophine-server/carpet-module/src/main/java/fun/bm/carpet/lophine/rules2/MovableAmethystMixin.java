package fun.bm.carpet.lophine.rules2;
import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.level.block.BuddingAmethystBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@ExtendModule(module="carpet",part="carpet")
@Mixin(value=BlockBehaviour.BlockStateBase.class,remap=false)
public abstract class MovableAmethystMixin {
 @Shadow public abstract net.minecraft.world.level.block.Block getBlock();
 @Inject(method="getPistonPushReaction",at=@At("HEAD"),cancellable=true,require=1)
 private void carpet$amethystPush(CallbackInfoReturnable<PushReaction> cir) {
  if(CarpetSettings.movableAmethyst && this.getBlock() instanceof BuddingAmethystBlock)cir.setReturnValue(PushReaction.PUSH_PULL);
 }
}
