// Adapted from ScarpetNativeContinuations.MenuSnapshot at Lophine ee503265c3b885f5a01f35f0a0ecaaaa67a8f24f.
package fun.bm.carpet.lophine.continuation;

import ca.spottedleaf.moonrise.common.util.TickThread;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Owner-only capture and validation; no live slot or carried stack escapes into guest code.
 */
@ExtendModule(module = "carpet", part = "scarpet")
public final class MenuSnapshot {
    private final AbstractContainerMenu menu;
    private final ServerLevel level;
    private final int state;
    private final List<ItemStack> slots;
    private final ItemStack carried;

    private MenuSnapshot(ServerPlayer player) {
        this.menu = player.containerMenu;
        this.level = player.level();
        this.state = this.menu.getStateId();
        this.slots = this.menu.slots.stream().map(slot -> slot.getItem().copy()).toList();
        this.carried = this.menu.getCarried().copy();
    }

    public static MenuSnapshot capture(ServerPlayer player) {
        TickThread.ensureTickThread(player, "Scarpet menu capture must own its player");
        return new MenuSnapshot(player);
    }

    public boolean valid(ServerPlayer player) {
        TickThread.ensureTickThread(player, "Scarpet menu validation must own its player");
        if (player.isRemoved() || player.level() != this.level || player.containerMenu != this.menu
                || this.menu.getStateId() != this.state || !this.menu.stillValid(player)
                || this.menu.slots.size() != this.slots.size() || !ItemStack.matches(this.carried, this.menu.getCarried())) {
            return false;
        }
        for (int i = 0; i < this.slots.size(); i++) {
            if (!ItemStack.matches(this.slots.get(i), this.menu.slots.get(i).getItem())) return false;
        }
        return true;
    }
}
