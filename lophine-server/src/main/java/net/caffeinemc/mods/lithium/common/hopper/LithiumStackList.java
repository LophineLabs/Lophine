/*
 * This file is part of Lithium
 *
 * Lithium is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Lithium is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Lithium. If not, see <https://www.gnu.org/licenses/>.
 */

package net.caffeinemc.mods.lithium.common.hopper;

import net.caffeinemc.mods.lithium.api.inventory.LithiumDefaultedList;
import net.caffeinemc.mods.lithium.common.block.entity.inventory_change_tracking.InventoryChangeTracker;
import net.caffeinemc.mods.lithium.common.util.change_tracking.ChangeSubscriber;
import net.minecraft.core.NonNullList;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class LithiumStackList extends NonNullList<ItemStack> implements LithiumDefaultedList, ChangeSubscriber.CountChangeSubscriber<ItemStack> {
    final int maxCountPerStack;

    protected int cachedSignalStrength;
    private ComparatorUpdatePattern cachedComparatorUpdatePattern;

    private boolean signalStrengthOverride;

    private long modCount;
    private int occupiedSlots;
    private int fullSlots;
    private int overfullSlots;

    LithiumDoubleStackList parent; //only used for double chests

    InventoryChangeTracker nextInventoryModificationCallback;

    public LithiumStackList(NonNullList<ItemStack> original, int maxCountPerStack) {
        super(original.list, ItemStack.EMPTY);
        this.maxCountPerStack = maxCountPerStack;

        this.cachedSignalStrength = -1;
        this.cachedComparatorUpdatePattern = null;
        this.modCount = 0;
        this.signalStrengthOverride = false;

        this.occupiedSlots = 0;
        this.fullSlots = 0;
        this.overfullSlots = 0;
        int size = this.size();
        for (int i = 0; i < size; i++) {
            ItemStack stack = this.get(i);
            if (!stack.isEmpty()) {
                this.occupiedSlots++;
                this.updateFullSlots(stack, 0, stack.getCount());
                stack.lithium$subscribe(this, i);
            }
        }

        this.nextInventoryModificationCallback = null;
    }

    public LithiumStackList(int maxCountPerStack) {
        super(null, ItemStack.EMPTY);
        this.maxCountPerStack = maxCountPerStack;
        this.cachedSignalStrength = -1;
        this.nextInventoryModificationCallback = null;
    }

    public long getModCount() {
        long result = this.modCount;
        for (ItemStack stack : this)
            if (fun.bm.lophine.carpet.org.OrgItemShadowGroups.managed(stack))
                result = 31L * result + fun.bm.lophine.carpet.org.OrgItemShadowGroups.revision(stack);
        return result;
    }

    public void changedALot() {
        this.changed();

        //fix the slot mapping of all stacks in the inventory
        //fix occupied/full slot counters
        this.occupiedSlots = 0;
        this.fullSlots = 0;
        this.overfullSlots = 0;
        int size = this.size();
        for (int i = 0; i < size; i++) {
            ItemStack stack = this.get(i);
            if (!stack.isEmpty()) {
                this.occupiedSlots++;
                this.updateFullSlots(stack, 0, stack.getCount());
                stack.lithium$unsubscribe(this);
            }
        }
        for (int i = 0; i < size; i++) {
            ItemStack stack = this.get(i);
            if (!stack.isEmpty()) {
                stack.lithium$subscribe(this, i);
            }
        }

    }

    /**
     * Method that must be invoked before or after a change of the inventory to update important values. If done too
     * early or too late, behavior might be incorrect.
     */
    public void changed() {
        this.cachedSignalStrength = -1;
        this.cachedComparatorUpdatePattern = null;
        this.modCount++;

        InventoryChangeTracker inventoryModificationCallback = this.nextInventoryModificationCallback;
        if (inventoryModificationCallback != null) {
            this.nextInventoryModificationCallback = null;
            inventoryModificationCallback.lithium$emitContentModified();
        }
    }

    @Override
    public ItemStack set(int index, ItemStack element) {
        ItemStack previous = super.set(index, element);

        //Handle vanilla's item stack resurrection in HopperBlockEntity extract(Hopper hopper, Inventory inventory, int slot, Direction side):
        // Item stacks are set to 0 items, then back to 1. Then inventory.set(index, element) is called.
        // At this point, the LithiumStackList unsubscribed from the stack when it reached 0.
        // Handle: If the previous == element, and the stack is not subscribed, we handle it as if an empty stack was replaced.
        if (previous == element && !element.isEmpty()) {
            boolean isSubscribed = previous.lithium$isSubscribedWithData(this, index);
            if (!isSubscribed) {
                previous = ItemStack.EMPTY;
            }
        }

        if (previous != element) {
            if (!previous.isEmpty()) {
                previous.lithium$unsubscribeWithData(this, index);
            }
            if (!element.isEmpty()) {
                element.lithium$subscribe(this, index);
            }

            this.occupiedSlots += (previous.isEmpty() ? 1 : 0) - (element.isEmpty() ? 1 : 0);
            if (!previous.isEmpty()) this.updateFullSlots(previous, previous.getCount(), 0);
            if (!element.isEmpty()) this.updateFullSlots(element, 0, element.getCount());
            this.changed();
        }

        if (fun.bm.lophine.carpet.org.OrgItemShadowGroups.managed(previous) || fun.bm.lophine.carpet.org.OrgItemShadowGroups.managed(element))
            this.changedALot();
        return previous;
    }

    @Override
    public void add(int slot, ItemStack element) {
        super.add(slot, element);
        if (!element.isEmpty()) {
            element.lithium$subscribe(this, this.indexOf(element));
        }
        this.changedALot();
    }

    @Override
    public ItemStack remove(int index) {
        ItemStack previous = super.remove(index);
        if (!previous.isEmpty()) {
            previous.lithium$unsubscribeWithData(this, index);
        }
        this.changedALot();
        return previous;
    }

    @Override
    public void clear() {
        int size = this.size();
        for (int i = 0; i < size; i++) {
            ItemStack stack = this.get(i);
            if (!stack.isEmpty()) {
                stack.lithium$unsubscribeWithData(this, i);
            }
        }
        super.clear();
        this.changedALot();
    }

    public boolean hasSignalStrengthOverride() {
        return this.signalStrengthOverride;
    }

    public int getSignalStrength(Container inventory) {
        if (this.signalStrengthOverride) {
            return 0;
        }
        if (this.carpetOrgHasShadows()) return this.calculateSignalStrength(inventory.getContainerSize());
        int signalStrength = this.cachedSignalStrength;
        if (signalStrength == -1) {
            return this.cachedSignalStrength = this.calculateSignalStrength(inventory.getContainerSize());
        }
        return signalStrength;
    }

    /**
     * [VanillaCopy] {@link net.minecraft.world.inventory.AbstractContainerMenu#getRedstoneSignalFromContainer(Container)}
     *
     * @return the signal strength for this inventory
     */
    int calculateSignalStrength(int inventorySize) {
        float f = 0.0F;

        inventorySize = Math.min(inventorySize, this.size());
        for (int j = 0; j < inventorySize; ++j) {
            ItemStack itemStack = this.get(j);
            if (!itemStack.isEmpty()) {
                f += org.leavesmc.leaves.util.ItemOverstackUtils.getItemStackSignalStrength(this.maxCountPerStack, itemStack);
            }
        }

        return inventorySize == 0 ? 0 : Mth.lerpDiscrete(f / inventorySize, 0, 15);
    }

    public void setReducedSignalStrengthOverride() {
        this.signalStrengthOverride = true;
    }

    public void clearSignalStrengthOverride() {
        this.signalStrengthOverride = false;
    }


    public void runComparatorUpdatePatternOnFailedExtract(Container inventory) {
        if (inventory instanceof BlockEntity blockEntity) {
            if (this.cachedComparatorUpdatePattern == null || this.carpetOrgHasShadows()) {
                this.cachedComparatorUpdatePattern = HopperHelper.determineComparatorUpdatePattern(inventory, this, 0, this.size());
            }
            this.cachedComparatorUpdatePattern.apply(blockEntity, this);
        }
    }

    public boolean maybeSendsComparatorUpdatesOnFailedExtract() {
        return this.cachedComparatorUpdatePattern == null || this.cachedComparatorUpdatePattern != ComparatorUpdatePattern.NO_UPDATE;
    }

    public int getOccupiedSlots() {
        if (this.carpetOrgHasShadows()) {
            int occupied = 0;
            for (ItemStack stack : this) if (!stack.isEmpty()) occupied++;
            return occupied;
        }
        return this.occupiedSlots;
    }

    private void updateFullSlots(ItemStack stack, int oldCount, int newCount) {
        int limit = fun.bm.lophine.carpet.org.OrgGameplayHelper.vanillaMaxStackSize(stack);
        this.fullSlots += (newCount >= limit ? 1 : 0) - (oldCount >= limit ? 1 : 0);
        this.overfullSlots += (newCount > limit ? 1 : 0) - (oldCount > limit ? 1 : 0);
    }

    // Lithium 5355457 - vanilla uses >= for insertion but == for the extracting hopper.
    public boolean isFull() {
        return this.carpetOrgHasShadows() ? this.checkShadowFull(false) : this.fullSlots == this.size();
    }

    public boolean isFullExact() {
        return this.carpetOrgHasShadows() ? this.checkShadowFull(true)
                : this.fullSlots == this.size() && this.overfullSlots == 0;
    }

    private boolean checkShadowFull(boolean exact) {
        for (ItemStack stack : this) {
            if (stack.isEmpty()) return false;
            int limit = fun.bm.lophine.carpet.org.OrgGameplayHelper.vanillaMaxStackSize(stack);
            if (exact ? stack.getCount() != limit : stack.getCount() < limit) return false;
        }
        return true;
    }

    /**
     * Physical revision for the owner-only extraction loop, after it has excluded all item shadows.
     */
    public long extractionRevision() {
        return this.modCount;
    }

    /**
     * Undo only the matched remove/restore notifications, never a concurrent inventory edit.
     */
    public void rollbackFailedExtract(long before, int slot) {
        if (this.modCount == before + 2) this.modCount = before;
    }

    public boolean carpetOrgHasShadows() {
        for (ItemStack stack : this) if (fun.bm.lophine.carpet.org.OrgItemShadowGroups.managed(stack)) return true;
        return false;
    }

    @Override
    public void changedInteractionConditions() {
        this.changed();
    }


    /**
     * Links the stack list to the corresponding block entity to propagate the next inventory change
     */
    public void setNextInventoryModificationCallback(@NotNull InventoryChangeTracker nextInventoryModificationCallback) {
        if (this.nextInventoryModificationCallback != null && this.nextInventoryModificationCallback != nextInventoryModificationCallback) {
            this.nextInventoryModificationCallback.emitCallbackReplaced();
        }
        this.nextInventoryModificationCallback = nextInventoryModificationCallback;
    }

    public void removeInventoryModificationCallback(@NotNull InventoryChangeTracker inventoryModificationCallback) {
        if (this.nextInventoryModificationCallback != null && this.nextInventoryModificationCallback == inventoryModificationCallback) {
            this.nextInventoryModificationCallback = null;
        }
    }

    @Override
    public void lithium$notify(@Nullable ItemStack publisher, int subscriberData) {
        //Item component changes: LithiumStackList does not care about this
    }

    @Override
    public void lithium$forceUnsubscribe(ItemStack publisher, int subscriberData) {
        throw new UnsupportedOperationException("Cannot force unsubscribe on a LithiumStackList!");
    }

    @Override
    public void lithium$notifyCount(ItemStack stack, int index, int newCount) {
        assert stack == this.get(index);
        int count = stack.getCount();
        if (newCount <= 0) {
            stack.lithium$unsubscribeWithData(this, index);
        }
        this.occupiedSlots -= newCount <= 0 ? 1 : 0;
        this.updateFullSlots(stack, count, newCount);

        this.changed();
    }
}
