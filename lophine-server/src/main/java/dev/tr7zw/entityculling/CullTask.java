package dev.tr7zw.entityculling;

import ca.spottedleaf.moonrise.common.util.TickThread;
import com.logisticscraft.occlusionculling.OcclusionCullingInstance;
import com.logisticscraft.occlusionculling.cache.OcclusionCache;
import com.logisticscraft.occlusionculling.util.Vec3d;
import fun.bm.lophine.config.modules.experiment.RayTrackingEntityTrackerConfig;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.TimeUnit;

/**
 * Per-viewer server adaptation of EntityCulling. The tracker already supplies nearby candidates
 * after Paper range and visibility checks. All mutable state follows the viewer on its owner.
 */
public final class CullTask {
    private static final long VISIBLE_GRACE = TimeUnit.SECONDS.toNanos(1);
    private static final int MAX_DENSE_REACH = 64;

    private final ServerPlayer viewer;
    private final Level level;
    private final int distance;
    private final int hitboxLimit;
    private final boolean skipMarkers;
    private final long interval;
    private final DefaultChunkDataProvider provider;
    private final IntOpenHashSet hidden = new IntOpenHashSet();
    private final Int2LongOpenHashMap visibleUntil = new Int2LongOpenHashMap();
    private final Vec3d camera = new Vec3d(0, 0, 0);
    private final Vec3d min = new Vec3d(0, 0, 0);
    private final Vec3d max = new Vec3d(0, 0, 0);
    private OcclusionCullingInstance rays;
    private boolean checking;
    private long lastCheck;
    private long lastCleanup;

    private CullTask(ServerPlayer viewer, int distance, int hitboxLimit, boolean skipMarkers, long interval) {
        this.viewer = viewer;
        this.level = viewer.level();
        this.distance = distance;
        this.hitboxLimit = hitboxLimit;
        this.skipMarkers = skipMarkers;
        this.interval = interval;
        this.provider = new DefaultChunkDataProvider(this.level);
    }

    public static @Nullable CullTask tick(Player player, @Nullable CullTask previous) {
        if (!RayTrackingEntityTrackerConfig.enabled.get() || !(player instanceof ServerPlayer viewer)
                || !TickThread.isTickThreadFor(viewer) || viewer.tickCount <= 10 || viewer.isRemoved()
                || viewer.isSpectator() || viewer.getCamera() != viewer) return null;
        int distance = RayTrackingEntityTrackerConfig.tracingDistance.get();
        int limit = RayTrackingEntityTrackerConfig.hitboxLimit.get();
        if (distance <= 0 || limit <= 0) return null;
        boolean markers = RayTrackingEntityTrackerConfig.skipMarkerArmorStands.get();
        long interval = TimeUnit.MILLISECONDS.toNanos(Math.max(0, RayTrackingEntityTrackerConfig.checkIntervalMs.get()));
        boolean replace = previous == null || previous.viewer != viewer || previous.level != viewer.level()
                || previous.distance != distance || previous.hitboxLimit != limit || previous.skipMarkers != markers
                || previous.interval != interval;
        CullTask task = replace ? new CullTask(viewer, distance, limit, markers, interval) : previous;
        task.begin(System.nanoTime(), replace);
        return task;
    }

    void begin(long now, boolean first) {
        this.checking = first || now - this.lastCheck >= this.interval;
        if (!this.checking) return;
        this.lastCheck = now;
        if (first || now - this.lastCleanup >= VISIBLE_GRACE) {
            this.lastCleanup = now;
            this.visibleUntil.values().removeIf((long deadline) -> now - deadline >= 0);
        }
        this.hidden.clear();
        if (this.rays != null) this.rays.resetCache();
    }

    public boolean isCulled(Entity entity) {
        if (!TickThread.isTickThreadFor(this.viewer) || !TickThread.isTickThreadFor(entity)
                || this.viewer.level() != this.level || entity.level() != this.level || entity == this.viewer
                || this.viewer.isSpectator() || this.viewer.getCamera() != this.viewer || this.viewer.isRemoved()
                || entity.isRemoved() || entity.getType().skipRaytracningCheck || entity.isForcedVisible()
                || entity.isCurrentlyGlowing() || entity.isPassenger() || entity.isVehicle()
                || this.skipMarkers && entity instanceof ArmorStand stand && (stand.isMarker() || stand.isInvisible())) {
            return false;
        }

        double x = this.viewer.getX(), y = this.viewer.getEyeY(), z = this.viewer.getZ();
        double distanceSquared = entity.position().distanceToSqr(x, y, z);
        if (!(distanceSquared < (double) this.distance * this.distance)) return false;
        AABB box = entity.getBoundingBox();
        if (box == null || box.getXsize() > this.hitboxLimit || box.getYsize() > this.hitboxLimit
                || box.getZsize() > this.hitboxLimit) return false;

        int id = entity.getId();
        if (!this.checking) return this.hidden.contains(id);
        long deadline = this.visibleUntil.get(id);
        if (deadline != 0 && this.lastCheck - deadline < 0) return false;
        if (!project(box, entity.getDeltaMovement(), this.min, this.max)) return false;
        if (this.rays == null) {
            // A dense cache costs 2 * distance^3 bytes per viewer. Larger configured distances
            // still trace the full ray without allocating an unbounded cube.
            this.rays = this.distance <= MAX_DENSE_REACH
                    ? new OcclusionCullingInstance(this.distance, this.provider)
                    : new OcclusionCullingInstance(this.distance, this.provider, Uncached.INSTANCE, 0.5);
        }
        if (this.camera.x != x || this.camera.y != y || this.camera.z != z) {
            this.camera.set(x, y, z);
            this.rays.resetCache();
        }
        try {
            if (!this.rays.isAABBVisible(this.min, this.max, this.camera)) {
                this.hidden.add(id);
                return true;
            }
        } finally {
            this.provider.cleanup();
        }
        this.hidden.remove(id);
        this.visibleUntil.put(id, this.lastCheck + VISIBLE_GRACE);
        return false;
    }

    /**
     * Include up to five ticks of travel, capped at ten blocks in each direction.
     */
    static boolean project(AABB box, Vec3 velocity, Vec3d min, Vec3d max) {
        double dx = Math.clamp(velocity.x * 5.0, -10.0, 10.0);
        double dy = Math.clamp(velocity.y * 5.0, -10.0, 10.0);
        double dz = Math.clamp(velocity.z * 5.0, -10.0, 10.0);
        min.set(box.minX + Math.min(0, dx), box.minY + Math.min(0, dy), box.minZ + Math.min(0, dz));
        max.set(box.maxX + Math.max(0, dx), box.maxY + Math.max(0, dy), box.maxZ + Math.max(0, dz));
        // Bound the voxel walk even for plugin-supplied hitboxes or an excessive configured limit.
        double cells = (max.x - min.x + 3) * (max.y - min.y + 3) * (max.z - min.z + 3);
        return cells <= 64 * 64 * 64 && min.x > Integer.MIN_VALUE + 2.0 && max.x < Integer.MAX_VALUE - 2.0
                && min.y > Integer.MIN_VALUE + 2.0 && max.y < Integer.MAX_VALUE - 2.0
                && min.z > Integer.MIN_VALUE + 2.0 && max.z < Integer.MAX_VALUE - 2.0;
    }

    private enum Uncached implements OcclusionCache {
        INSTANCE;

        @Override
        public void resetCache() {
        }

        @Override
        public void setVisible(int x, int y, int z) {
        }

        @Override
        public void setHidden(int x, int y, int z) {
        }

        @Override
        public int getState(int x, int y, int z) {
            return 0;
        }

        @Override
        public void setLastHidden() {
        }

        @Override
        public void setLastVisible() {
        }
    }
}
