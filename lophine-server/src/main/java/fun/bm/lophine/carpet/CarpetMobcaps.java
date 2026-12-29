// SPDX-License-Identifier: LGPL-3.0-only
package fun.bm.lophine.carpet;

import fun.bm.lophine.config.modules.experiment.GlobalEntitiesCounter;
import fun.bm.lophine.utils.EntitiesCounterUtil;
import io.papermc.paper.threadedregions.TickRegionScheduler;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Read local spawn state only on its owning region. Scheduler threads can switch regions between ticks.
 * Default reads are the current region's snapshot. GlobalEntitiesCounter switches HUD and Scarpet to that module.
 */
public final class CarpetMobcaps {
    private static volatile Map<ServerLevel, Snapshot> LEVELMAP = Map.of();

    private CarpetMobcaps() {
    }

    public record Snapshot(int chunks, Map<MobCategory, Integer> counts, Map<MobCategory, Integer> limits,
                           boolean global) {
        public Snapshot {
            counts = Map.copyOf(counts);
            limits = Map.copyOf(limits);
        }
    }

    private static Snapshot localSnapshot(ServerLevel level) {
        var region = TickRegionScheduler.getCurrentRegion();
        if (region == null || region.getData().world != level) return null;
        var state = level.getChunkSource().getLastSpawnState();
        if (state == null) return null;
        var counts = new EnumMap<MobCategory, Integer>(MobCategory.class);
        var limits = new EnumMap<MobCategory, Integer>(MobCategory.class);
        for (var category : MobCategory.values()) {
            counts.put(category, state.getMobCategoryCounts().getInt(category));
            limits.put(category, NaturalSpawner.globalLimitForCategory(level, category, state.getSpawnableChunkCount()));
        }
        return new Snapshot(state.getSpawnableChunkCount(), counts, limits, false);
    }

    public static void globalTick(MinecraftServer server) {
        Map<ServerLevel, Snapshot> next = null;
        for (ServerLevel level : server.getAllLevels()) {
            var mode = GlobalEntitiesCounter.modeFor(level);
            if (!mode.isEnabled()) continue;
            Object2IntOpenHashMap<MobCategory> map = mode.isDefaultModule()
                    ? EntitiesCounterUtil.getMobsMap(level)
                    : EntitiesCounterUtil.getGlobalCounts(level);
            if (map == null) continue;
            int chunks = EntitiesCounterUtil.getSpawnableChunkCount(level);
            var counts = new EnumMap<MobCategory, Integer>(MobCategory.class);
            var limits = new EnumMap<MobCategory, Integer>(MobCategory.class);
            for (var category : MobCategory.values()) {
                counts.put(category, map.getInt(category));
                limits.put(category, NaturalSpawner.globalLimitForCategory(level, category, chunks));
            }
            if (next == null) next = new HashMap<>();
            next.put(level, new Snapshot(chunks, counts, limits, true));
        }
        LEVELMAP = next == null ? Map.of() : Map.copyOf(next);
    }

    public static Snapshot globalOrElseLocal(ServerLevel level) {
        if (level == null) return null;
        if (GlobalEntitiesCounter.modeFor(level).isEnabled()) {
            return LEVELMAP.get(level);
        }
        return localSnapshot(level);
    }

    public static void reset() {
        LEVELMAP = Map.of();
    }
}
