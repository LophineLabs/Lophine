package fun.bm.carpet.lophine.rules;

import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = ItemInstance.class, remap = false)
public interface ItemInstanceMixin {
    @Inject(method = "getMaxStackSize()I", at = @At("HEAD"), cancellable = true, require = 1)
    private void lophine$emptyShulkerStackSize(CallbackInfoReturnable<Integer> cir) {
        if (CarpetSettings.shulkerBoxStackSize > 1
            && (Object) this instanceof ItemStack stack
            && stack.getItem() instanceof BlockItem blockItem
            && blockItem.getBlock() instanceof ShulkerBoxBlock
            && !stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems().iterator().hasNext()) {
            cir.setReturnValue(CarpetSettings.shulkerBoxStackSize);
        }
    }
}
