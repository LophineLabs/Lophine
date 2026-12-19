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

package net.caffeinemc.mods.lithium.common.block.entity;

import net.minecraft.world.level.chunk.LevelChunk;

public interface SleepingBlockEntity {
    LevelChunk.RebindableTickingBlockEntityWrapper lithium$getTickWrapper();

    void lithium$setTickWrapper(LevelChunk.RebindableTickingBlockEntityWrapper tickWrapper);

    default boolean lithium$startSleeping() {
        LevelChunk.RebindableTickingBlockEntityWrapper wrapper = this.lithium$getTickWrapper();
        if (wrapper == null || wrapper.getTileEntity() != this || wrapper.lithium$isSleeping()) {
            return false;
        }
        wrapper.lithium$setSleeping(true);
        return true;
    }

    default void wakeUpNow() {
        LevelChunk.RebindableTickingBlockEntityWrapper wrapper = this.lithium$getTickWrapper();
        if (wrapper != null && wrapper.getTileEntity() == this) {
            wrapper.lithium$setSleeping(false);
        }
    }

    default boolean isSleeping() {
        LevelChunk.RebindableTickingBlockEntityWrapper wrapper = this.lithium$getTickWrapper();
        return wrapper != null && wrapper.getTileEntity() == this && wrapper.lithium$isSleeping();
    }
}
