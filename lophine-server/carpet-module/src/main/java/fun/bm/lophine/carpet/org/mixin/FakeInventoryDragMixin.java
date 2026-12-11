// SPDX-License-Identifier: LGPL-3.0-only
package fun.bm.lophine.carpet.org.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import fun.bm.lophine.carpet.org.FakePlayerInventoryMenu;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = AbstractContainerMenu.class, remap = false)
abstract class FakeInventoryDragMixin {
    @WrapOperation(method = "doClick(IILnet/minecraft/world/inventory/ContainerInput;Lnet/minecraft/world/entity/player/Player;)V",
            at = @At(value = "INVOKE", target = "Lorg/bukkit/event/inventory/InventoryDragEvent;callEvent()Z"),
            require = 1, expect = 1, allow = 1)
    private boolean carpet$validateFakeInventoryDrag(InventoryDragEvent event, Operation<Boolean> original) {
        if (!((Object) this instanceof FakePlayerInventoryMenu menu)) {
            return original.call(event);
        }
        menu.beginDragEvent(event.getOldCursor());
        boolean result = original.call(event);
        if (!menu.mayContinueDrag()) {
            event.setCancelled(true);
            return false;
        }
        return result;
    }
}
