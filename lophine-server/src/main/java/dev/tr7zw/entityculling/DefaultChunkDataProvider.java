package dev.tr7zw.entityculling;

import ca.spottedleaf.moonrise.common.util.TickThread;
import com.logisticscraft.occlusionculling.DataProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * One synchronous ray on the viewer region. Never retain a chunk between rays.
 */
public final class DefaultChunkDataProvider implements DataProvider {
    private final Level level;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private LevelChunk chunk;
    private int chunkX;
    private int chunkZ;

    public DefaultChunkDataProvider(Level level) {
        this.level = level;
    }

    @Override
    public boolean prepareChunk(int x, int z) {
        if (this.chunk != null && this.chunkX == x && this.chunkZ == z) return true;
        this.chunkX = x;
        this.chunkZ = z;
        this.chunk = TickThread.isTickThreadFor(this.level, x, z) ? this.level.getChunkIfLoaded(x, z) : null;
        return this.chunk != null;
    }

    @Override
    public boolean isOpaqueFullCube(int x, int y, int z) {
        return this.chunk != null && (x >> 4) == this.chunkX && (z >> 4) == this.chunkZ
                && !this.level.isOutsideBuildHeight(y) && this.chunk.getBlockState(this.cursor.set(x, y, z)).isSolidRender();
    }

    @Override
    public void cleanup() {
        this.chunk = null;
    }
}
