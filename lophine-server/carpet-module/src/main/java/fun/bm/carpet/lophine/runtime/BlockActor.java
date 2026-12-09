package fun.bm.carpet.lophine.runtime;

import ca.spottedleaf.moonrise.common.util.TickThread;
import carpet.script.exception.InternalExpressionException;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.papermc.paper.threadedregions.RegionizedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Only immutable block state crosses back to the guest. No chunk load is requested by the owner read.
 */
@ExtendModule(module = "carpet", part = "carpet")
public final class BlockActor {
    private BlockActor() {
    }

    public static BlockState readLoaded(ScarpetInterpreter interpreter, ServerLevel world, BlockPos position) {
        var context = interpreter.currentContext();
        if (!(context.host.scriptServer() instanceof carpet.script.CarpetScriptServer scripts) || scripts.server != world.getServer())
            throw new IllegalArgumentException("Scarpet block actor belongs to another Minecraft server");
        BlockPos captured = position.immutable();
        if (!world.levelUnloadStateLock.acquireRead())
            throw new InternalExpressionException("Scarpet world is unloading");
        return interpreter.callOwner(task -> {
            var queue = RegionizedServer.getInstance().taskQueue;
            var nativeTask = queue.createTickTaskQueue(world, captured.getX() >> 4, captured.getZ() >> 4, task);
            if (!nativeTask.queue()) throw new InternalExpressionException("Scarpet block actor was rejected");
        }, () -> {
            if (!TickThread.isTickThreadFor(world, captured))
                throw new IllegalStateException("Scarpet block read reached the wrong region");
            BlockState state = world.getBlockStateIfLoaded(captured);
            if (state == null) throw new InternalExpressionException("Scarpet block is not loaded");
            return state;
        }, world.levelUnloadStateLock::releaseRead);
    }
}
