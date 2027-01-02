// From https://github.com/Winds-Studio/Leaf/blob/dde98e918ab9338fde5c14467c7e0522e4bd9dae/leaf-server/src/main/java/org/dreeam/leaf/util/FastBitRadixSort.java
// Original license: https://github.com/Winds-Studio/Leaf/blob/dde98e918ab9338fde5c14467c7e0522e4bd9dae/LICENSE.md

package org.dreeam.leaf.util;

import net.minecraft.core.Position;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

public final class FastBitRadixSort {

    private static final int SMALL_ARRAY_THRESHOLD = 11;
    private static final long[] LONGS = new long[0];
    private long[] bitsBuffer = LONGS;

    // PlayerSensor previously used an ordered stream. Keep its tie order without retaining
    // player references or changing the item and living-entity sensor buffers.
    private int[] playerOrder = it.unimi.dsi.fastutil.ints.IntArrays.EMPTY_ARRAY;

    public void sort(Object[] entities, int size, Position target) {
        sort(entities, size, target, null);
    }

    public void sortPlayers(Object[] players, int size, Position target) {
        if (size - 1 <= SMALL_ARRAY_THRESHOLD) {
            sort(players, size, target);
            return;
        }
        if (this.playerOrder.length < size) this.playerOrder = new int[size];
        for (int i = 0; i < size; i++) this.playerOrder[i] = i;
        sort(players, size, target, this.playerOrder);
    }

    private void sort(Object[] entities, int size, Position target, int @Nullable [] order) {
        if (size <= 1) {
            return;
        }

        if (this.bitsBuffer.length < size) {
            this.bitsBuffer = new long[size];
        }
        double tx = target.x();
        double ty = target.y();
        double tz = target.z();
        if (size - 1 <= SMALL_ARRAY_THRESHOLD) {
            for (int i = 0; i < size; i++) {
                this.bitsBuffer[i] = Double.doubleToRawLongBits(((Entity) entities[i]).distanceToSqr(tx, ty, tz));
            }
            insertionSort(entities, this.bitsBuffer, 0, size - 1, null);
            return;
        }

        long orBits = 0L;
        long andBits = -1L;
        for (int i = 0; i < size; i++) {
            long key = Double.doubleToRawLongBits(((Entity) entities[i]).distanceToSqr(tx, ty, tz));
            this.bitsBuffer[i] = key;
            orBits |= key;
            andBits &= key;
        }

        int firstBit = highestDifferingBit(orBits, andBits);
        if (firstBit >= 0) fastRadixSort(entities, this.bitsBuffer, 0, size - 1, firstBit, order);
    }

    private static int highestDifferingBit(long orBits, long andBits) {
        long differingBits = (orBits ^ andBits) & Long.MAX_VALUE;
        return 63 - Long.numberOfLeadingZeros(differingBits);
    }

    private static void fastRadixSort(
            Object[] ents,
            long[] bits,
            int low,
            int high,
            int bit,
            int @Nullable [] order
    ) {
        if (low >= high) return;
        if (high - low <= SMALL_ARRAY_THRESHOLD) {
            insertionSort(ents, bits, low, high, order);
            return;
        }
        if (bit < 0) {
            if (order != null) {
                it.unimi.dsi.fastutil.Arrays.quickSort(low, high + 1,
                        (a, b) -> Integer.compare(order[a], order[b]), (a, b) -> swap(ents, bits, order, a, b));
            }
            return;
        }

        int i = low;
        int j = high;
        final long mask = 1L << bit;
        long leftOrBits = 0L;
        long leftAndBits = -1L;
        long rightOrBits = 0L;
        long rightAndBits = -1L;

        while (i <= j) {
            while (i <= j && (bits[i] & mask) == 0) {
                leftOrBits |= bits[i];
                leftAndBits &= bits[i];
                i++;
            }
            while (i <= j && (bits[j] & mask) != 0) {
                rightOrBits |= bits[j];
                rightAndBits &= bits[j];
                j--;
            }
            if (i < j) {
                leftOrBits |= bits[j];
                leftAndBits &= bits[j];
                rightOrBits |= bits[i];
                rightAndBits &= bits[i];
                swap(ents, bits, order, i++, j--);
            }
        }

        if (low < j) {
            fastRadixSort(ents, bits, low, j, highestDifferingBit(leftOrBits, leftAndBits), order);
        }
        if (i < high) {
            fastRadixSort(ents, bits, i, high, highestDifferingBit(rightOrBits, rightAndBits), order);
        }
    }

    private static void insertionSort(
            Object[] ents,
            long[] bits,
            int low,
            int high,
            int @Nullable [] order
    ) {
        for (int i = low + 1; i <= high; i++) {
            int j = i;
            Object currentEntity = ents[j];
            long currentBits = bits[j];
            int rank = order == null ? 0 : order[j];

            while (j > low && (bits[j - 1] > currentBits
                    || order != null && bits[j - 1] == currentBits && order[j - 1] > rank)) {
                if (order != null) order[j] = order[j - 1];
                ents[j] = ents[j - 1];
                bits[j] = bits[j - 1];
                j--;
            }
            ents[j] = currentEntity;
            bits[j] = currentBits;
            if (order != null) order[j] = rank;
        }
    }

    private static void swap(Object[] ents, long[] bits, int @Nullable [] order, int a, int b) {
        if (order != null) {
            int rank = order[a];
            order[a] = order[b];
            order[b] = rank;
        }

        Object tempEntity = ents[a];
        ents[a] = ents[b];
        ents[b] = tempEntity;

        long tempBits = bits[a];
        bits[a] = bits[b];
        bits[b] = tempBits;
    }
}
