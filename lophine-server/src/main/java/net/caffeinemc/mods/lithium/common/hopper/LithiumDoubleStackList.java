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

import net.caffeinemc.mods.lithium.api.inventory.LithiumInventory;
import net.caffeinemc.mods.lithium.common.block.entity.inventory_change_tracking.InventoryChangeTracker;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Class to allow DoubleInventory to have LithiumStackList optimizations.
 * The objects should be immutable and their state should be limited to the first and second inventory.
 * Other state must be managed carefully, as at any time objects of this class may be replaced with new instances.
 */
public class LithiumDoubleStackList extends LithiumStackList {
    private final LithiumStackList first;
    private final LithiumStackList second;
    final LithiumDoubleInventory doubleInventory;

    private long signalStrengthChangeCount;
    private long patternChangeCount;
    private ComparatorUpdatePattern firstPattern;
    private ComparatorUpdatePattern secondPattern;

    public LithiumDoubleStackList(LithiumDoubleInventory doubleInventory, LithiumStackList first, LithiumStackList second, int maxCountPerStack) {
        super(maxCountPerStack);
        this.first = first;
        this.second = second;
        this.doubleInventory = doubleInventory;
    }

    public static LithiumDoubleStackList getOrCreate(LithiumInventory firstInv, LithiumInventory secondInv, LithiumStackList first, LithiumStackList second) {
        LithiumDoubleStackList parentStackList = first.parent;
        if (parentStackList == null || parentStackList != second.parent || parentStackList.first != first || parentStackList.second != second) {
            if (parentStackList != null) {
                parentStackList.doubleInventory.lithium$emitRemoved();
            }
            LithiumDoubleInventory newDoubleInventory = new LithiumDoubleInventory(firstInv, secondInv);
            parentStackList = new LithiumDoubleStackList(newDoubleInventory, first, second, newDoubleInventory.getMaxStackSize());
            newDoubleInventory.setDoubleStackList(parentStackList);
            first.parent = parentStackList;
            second.parent = parentStackList;
        }
        return parentStackList;
    }

    @Override
    public long getModCount() {
        return this.first.getModCount() + this.second.getModCount();
    }

    @Override
    public void changedALot() {
        throw new UnsupportedOperationException("Call changed() on the inventory half only!");
    }

    @Override
    public void changed() {
        throw new UnsupportedOperationException("Call changed() on the inventory half only!");
    }

    @Override
    public ItemStack set(int index, ItemStack element) {
        if (index >= this.first.size()) {
            return this.second.set(index - this.first.size(), element);
        } else {
            return this.first.set(index, element);
        }
    }

    @Override
    public void add(int slot, ItemStack element) {
        throw new UnsupportedOperationException("Call add(int value, ItemStack element) on the inventory half only!");
    }

    @Override
    public ItemStack remove(int index) {
        throw new UnsupportedOperationException("Call remove(int value, ItemStack element) on the inventory half only!");
    }

    @Override
    public void clear() {
        this.first.clear();
        this.second.clear();
    }

    @Override
    public int getSignalStrength(Container inventory) {
        //signal strength override state has to be stored in the halves, because this object may be replaced with a copy at any time
        boolean signalStrengthOverride = this.first.hasSignalStrengthOverride() || this.second.hasSignalStrengthOverride();
        if (signalStrengthOverride) {
            return 0;
        }
        int cachedSignalStrength = this.cachedSignalStrength;
        if (cachedSignalStrength == -1 || this.getModCount() != this.signalStrengthChangeCount) {
            cachedSignalStrength = this.calculateSignalStrength(Integer.MAX_VALUE);
            this.signalStrengthChangeCount = this.getModCount();
            this.cachedSignalStrength = cachedSignalStrength;
            return cachedSignalStrength;
        }
        return cachedSignalStrength;
    }

    @Override
    public void setReducedSignalStrengthOverride() {
        this.first.setReducedSignalStrengthOverride();
        this.second.setReducedSignalStrengthOverride();
    }

    @Override
    public void clearSignalStrengthOverride() {
        this.first.clearSignalStrengthOverride();
        this.second.clearSignalStrengthOverride();
    }

    @Override
    public void runComparatorUpdatePatternOnFailedExtract(Container inventory) {
        if (!(inventory instanceof CompoundContainer compound)) return;

        // Each half emits its own updates, but the comparator observes both halves.
        long revision = this.getModCount();
        if (this.firstPattern == null || this.patternChangeCount != revision || this.carpetOrgHasShadows()) {
            this.firstPattern = HopperHelper.determineComparatorUpdatePattern(compound.container1, this, 0, this.first.size());
            this.secondPattern = HopperHelper.determineComparatorUpdatePattern(compound.container2, this, this.first.size(), this.size());
            this.patternChangeCount = revision;
        }
        if (compound.container1 instanceof net.minecraft.world.level.block.entity.BlockEntity firstEntity) {
            this.firstPattern.apply(firstEntity, this);
        }
        if (compound.container2 instanceof net.minecraft.world.level.block.entity.BlockEntity secondEntity) {
            this.secondPattern.apply(secondEntity, this);
        }
    }

    @Override
    public long extractionRevision() {
        return this.first.extractionRevision() + this.second.extractionRevision();
    }

    @Override
    public void rollbackFailedExtract(long before, int slot) {
        if (slot < this.first.size()) {
            this.first.rollbackFailedExtract(before - this.second.extractionRevision(), slot);
        } else {
            this.second.rollbackFailedExtract(before - this.first.extractionRevision(), slot - this.first.size());
        }
    }

    @NotNull
    @Override
    public ItemStack get(int index) {
        return index >= this.first.size() ? this.second.get(index - this.first.size()) : this.first.get(index);
    }

    @Override
    public int size() {
        return this.first.size() + this.second.size();
    }

    public void setNextInventoryModificationCallback(@NotNull InventoryChangeTracker nextInventoryModificationCallback) {
        throw new UnsupportedOperationException("Call setNextInventoryModificationCallback() on the inventory halves only!");
    }

    public void removeInventoryModificationCallback(@NotNull InventoryChangeTracker inventoryModificationCallback) {
        this.first.removeInventoryModificationCallback(inventoryModificationCallback);
        this.second.removeInventoryModificationCallback(inventoryModificationCallback);
    }

    @Override
    public boolean hasSignalStrengthOverride() {
        throw new UnsupportedOperationException("Call hasSignalStrengthOverride() on the inventory halves only!");
    }

    @Override
    int calculateSignalStrength(int inventorySize) {
        //Super call is fine here, since only correctly initialized fields are used
        return super.calculateSignalStrength(inventorySize);
    }

    @Override
    public boolean maybeSendsComparatorUpdatesOnFailedExtract() {
        return this.firstPattern != ComparatorUpdatePattern.NO_UPDATE || this.secondPattern != ComparatorUpdatePattern.NO_UPDATE
                || this.patternChangeCount != this.getModCount();
    }

    @Override
    public boolean carpetOrgHasShadows() {
        return this.first.carpetOrgHasShadows() || this.second.carpetOrgHasShadows();
    }

    @Override
    public int getOccupiedSlots() {
        return this.first.getOccupiedSlots() + this.second.getOccupiedSlots();
    }

    @Override
    public boolean isFull() {
        return this.first.isFull() && this.second.isFull();
    }

    @Override
    public boolean isFullExact() {
        return this.first.isFullExact() && this.second.isFullExact();
    }

    @Override
    public void changedInteractionConditions() {
        this.first.changedInteractionConditions();
        this.second.changedInteractionConditions();
    }

    @Override
    public void lithium$notify(@Nullable ItemStack publisher, int subscriberData) {
        throw new UnsupportedOperationException("Call lithium$notify() on the inventory halves only!");
    }

    @Override
    public void lithium$forceUnsubscribe(ItemStack publisher, int subscriberData) {
        throw new UnsupportedOperationException("Call lithium$forceUnsubscribe() on the inventory halves only!");
    }

    @Override
    public void lithium$notifyCount(ItemStack stack, int index, int newCount) {
        throw new UnsupportedOperationException("Call lithium$notifyCount() on the inventory halves only!");
    }
}
