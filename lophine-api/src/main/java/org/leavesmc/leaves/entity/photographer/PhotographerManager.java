/*
 * This file is part of Leaves (https://github.com/LeavesMC/Leaves)
 *
 * Leaves is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Leaves is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Leaves. If not, see <https://www.gnu.org/licenses/>.
 */

package org.leavesmc.leaves.entity.photographer;

import org.bukkit.Location;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.leavesmc.leaves.replay.BukkitRecorderOption;

import java.util.Collection;
import java.util.UUID;

public interface PhotographerManager {
    @Nullable Photographer getPhotographer(@NotNull UUID uuid);

    @Nullable Photographer getPhotographer(@NotNull String id);

    @Nullable Photographer createPhotographer(@NotNull String id, @NotNull Location location);

    @Nullable Photographer createPhotographer(@NotNull String id, @NotNull Location location, @NotNull BukkitRecorderOption recorderOption);

    void removePhotographer(@NotNull String id);

    void removePhotographer(@NotNull UUID uuid);

    void removeAllPhotographers();

    @NotNull Collection<Photographer> getPhotographers();
}
