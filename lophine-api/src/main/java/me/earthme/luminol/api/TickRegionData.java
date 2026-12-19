package me.earthme.luminol.api;

import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

/**
 * A mirror of folia's tick region data
 */
public interface TickRegionData {
    /**
     * Get the world it's currently holding
     *
     * @return the world
     */
    @NotNull World getWorld();

    /**
     * Get the current tick count
     *
     * @return the current tick count
     */
    long getCurrentTickCount();

    /**
     * Get the region stats
     *
     * @return the region stats
     */
    @NotNull RegionStats getRegionStats();
}
