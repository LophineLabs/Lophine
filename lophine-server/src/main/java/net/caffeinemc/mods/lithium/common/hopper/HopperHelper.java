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

import net.caffeinemc.mods.lithium.common.util.DirectionConstants;
import net.caffeinemc.mods.lithium.common.world.WorldHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public class HopperHelper {

    public static boolean tryMoveSingleItem(Container to, ItemStack stack, @Nullable Direction fromDirection) {
        ItemStack transferChecker;
        if (to.lithium$itemInsertionTestRequiresStackSize1() && stack.getCount() > 1) {
            transferChecker = stack.copy();
            transferChecker.setCount(1);
        } else {
            transferChecker = stack;
        }

        WorldlyContainer toSided = to instanceof WorldlyContainer ? ((WorldlyContainer) to) : null;
        if (toSided != null && fromDirection != null) {
            int[] slots = toSided.getSlotsForFace(fromDirection);

            for (int slotIndex = 0; slotIndex < slots.length; ++slotIndex) {
                if (tryMoveSingleItem(to, toSided, stack, transferChecker, slots[slotIndex], fromDirection)) {
                    return true; //caller needs to take the item from the original inventory and call to.markDirty()
                }
            }
        } else {
            int j = to.getContainerSize();
            for (int slot = 0; slot < j; ++slot) {
                if (tryMoveSingleItem(to, toSided, stack, transferChecker, slot, fromDirection)) {
                    return true; //caller needs to take the item from the original inventory and call to.markDirty()
                }
            }
        }
        return false;
    }

    public static boolean tryMoveSingleItem(Container to, @Nullable WorldlyContainer toSided, ItemStack transferStack, ItemStack transferChecker, int targetSlot, @Nullable Direction fromDirection) {
        ItemStack toStack = to.getItem(targetSlot);
        if (to.canPlaceItem(targetSlot, transferChecker) && (toSided == null || toSided.canPlaceItemThroughFace(targetSlot, transferChecker, fromDirection))) {
            int toCount;
            if (toStack.isEmpty()) {
                ItemStack singleItem = transferStack.split(1);
                to.setItem(targetSlot, singleItem);
                return true; //caller needs to call to.markDirty()
            } else if (toStack.getMaxStackSize() > (toCount = toStack.getCount()) && to.getMaxStackSize() > toCount && ItemStack.isSameItemSameComponents(toStack, transferStack)) {
                transferStack.shrink(1);
                toStack.grow(1);
                return true; //caller needs to call to.markDirty()
            }
        }
        return false;
    }

    // Lithium 9692ab5/f3fc4d9 - measure the entire container in slot order. Subtracting a
    // single weight from the final sum rounds differently for non-power-of-two limits.
    static ComparatorUpdatePattern determineComparatorUpdatePattern(Container source, LithiumStackList measured, int start, int end) {
        if (source instanceof HopperBlockEntity || !(source instanceof BaseContainerBlockEntity)) {
            return ComparatorUpdatePattern.NO_UPDATE;
        }
        WorldlyContainer sided = source instanceof WorldlyContainer container ? container : null;
        int[] available = sided == null ? null : sided.getSlotsForFace(Direction.DOWN);
        int first = -1;
        if (available != null) {
            for (int slot : available) {
                ItemStack stack = measured.get(start + slot);
                if (!stack.isEmpty() && sided.canTakeItemThroughFace(slot, stack, Direction.DOWN)) {
                    first = start + slot;
                    break;
                }
            }
            if (first == -1) return ComparatorUpdatePattern.NO_UPDATE;
        }

        float total = 0.0F;
        float minimum = Float.POSITIVE_INFINITY;
        float firstReduced = 0.0F;
        int size = measured.size();
        for (int i = 0; i < size; i++) {
            ItemStack stack = measured.get(i);
            if (stack.isEmpty()) continue;
            int limit = Math.min(measured.maxCountPerStack, fun.bm.lophine.carpet.org.OrgGameplayHelper.vanillaMaxStackSize(stack));
            int count = stack.getCount();
            // Match Leaves' clamp for overstacked containers.
            float weight = Math.min(1.0F, (float) count / limit);
            minimum += weight;
            if (i >= start && i < end && (available == null || (containsSlot(available, i - start)
                    && sided.canTakeItemThroughFace(i - start, stack, Direction.DOWN)))) {
                if (first == -1) first = i;
                float reduced = Math.min(1.0F, (float) (count - 1) / limit);
                minimum = Math.min(minimum, total + reduced);
                firstReduced += first == i ? reduced : weight;
            } else {
                firstReduced += weight;
            }
            total += weight;
        }
        if (first == -1) return ComparatorUpdatePattern.NO_UPDATE;
        int signal = Mth.lerpDiscrete(total / size, 0, 15);
        if (Mth.lerpDiscrete(minimum / size, 0, 15) == signal) return ComparatorUpdatePattern.UPDATE;
        return Mth.lerpDiscrete(firstReduced / size, 0, 15) != signal
                ? ComparatorUpdatePattern.DECREMENT_UPDATE_INCREMENT_UPDATE
                : ComparatorUpdatePattern.UPDATE_DECREMENT_UPDATE_INCREMENT_UPDATE;
    }

    private static boolean containsSlot(int[] slots, int target) {
        for (int slot : slots) if (slot == target) return true;
        return false;
    }

    public static Container replaceDoubleInventory(Container blockInventory) {
        if (blockInventory instanceof CompoundContainer doubleInventory) {
            doubleInventory = LithiumDoubleInventory.getLithiumInventory(doubleInventory);
            if (doubleInventory != null) {
                return doubleInventory;
            }
        }
        return blockInventory;
    }

    public static void updateHopperOnUpdateSuppression(Level level, BlockPos pos, int flags, LevelChunk worldChunk, boolean stateChange) {
        if ((flags & Block.UPDATE_NEIGHBORS) == 0 && stateChange) {
            //No block updates were sent. We need to update nearby hoppers to avoid outdated inventory caches being used

            //Small performance improvement when getting block entities within the same chunk.
            Map<BlockPos, BlockEntity> blockEntities = WorldHelper.areNeighborsWithinSameChunk(pos) ? worldChunk.getBlockEntities() : null;
            if (blockEntities == null || !blockEntities.isEmpty()) {
                for (Direction direction : DirectionConstants.ALL) {
                    BlockPos offsetPos = pos.relative(direction);
                    //Directly get the block entity instead of getting the block state first. Maybe that is faster, maybe not.
                    BlockEntity hopper = blockEntities != null ? blockEntities.get(offsetPos) : level.lithium$getLoadedExistingBlockEntity(offsetPos);
                    if (hopper instanceof HopperBlockEntity hopperBlockEntity) {
                        hopperBlockEntity.lithium$invalidateCacheOnNeighborUpdate(direction == Direction.DOWN);
                    }
                }
            }
        }
    }
}
