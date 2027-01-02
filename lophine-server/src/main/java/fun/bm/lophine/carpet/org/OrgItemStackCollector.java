// SPDX-License-Identifier: MIT
// Adapted from Carpet Org Addition 1c66fe69, copyright (c) 2024 fcsailboat.
package fun.bm.lophine.carpet.org;

import it.unimi.dsi.fastutil.objects.Object2LongLinkedOpenHashMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

import java.util.function.Consumer;

/**
 * Count by item and component patch. Never retain a mutable stack as a map key.
 */
final class OrgItemStackCollector {
    private final Object2LongLinkedOpenHashMap<ItemStackTemplate> counts = new Object2LongLinkedOpenHashMap<>();

    void collect(ItemStack stack) {
        if (!stack.isEmpty()) counts.addTo(ItemStackTemplate.fromNonEmptyStack(stack, 1), stack.getCount());
    }

    ItemStack mostAbundant() {
        long most = 0;
        ItemStackTemplate best = null;
        for (var entry : counts.object2LongEntrySet()) {
            if (entry.getLongValue() > most) {
                most = entry.getLongValue();
                best = entry.getKey();
            }
        }
        return best == null ? ItemStack.EMPTY : new ItemStack(best.item(), 1, best.components());
    }

    boolean isEmpty() {
        return counts.isEmpty();
    }

    ItemStack poll() {
        if (counts.isEmpty()) return ItemStack.EMPTY;
        var key = counts.firstKey();
        var stack = new ItemStack(key.item(), 1, key.components());
        long remaining = counts.getLong(key);
        int count = (int) Math.min(remaining, Math.max(1, stack.getMaxStackSize()));
        stack.setCount(count);
        if (remaining == count) counts.removeFirstLong();
        else counts.put(key, remaining - count);
        return stack;
    }

    void drain(Consumer<ItemStack> consumer) {
        while (!isEmpty()) consumer.accept(poll());
    }
}
