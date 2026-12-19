package fun.bm.lophine.carpet.command;

import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.papermc.paper.threadedregions.RegionizedServer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Rejoin a live recipient after an asynchronous command without retaining a region handle. */
@ExtendModule(module = "carpet", part = "carpet")
public final class CarpetCommandFeedback {
    private CarpetCommandFeedback() {
    }

    public static void send(CommandSourceStack source, Component message, boolean error) {
        if (source.getServer().hasStopped() || source.isSilent()) return;
        Runnable reply = () -> {
            if (error) source.sendFailure(message);
            else source.sendSuccess(() -> message, false);
        };
        Entity entity = source.getEntity();
        if (entity != null) {
            entity.getBukkitEntity().taskScheduler.scheduleOrExecute((Entity current) -> {
                if (current == entity && !current.isRemoved()
                        && (!(current instanceof ServerPlayer player) || !player.hasDisconnected())) reply.run();
            });
        } else if (source.source == source.getServer()) {
            if (RegionizedServer.isGlobalTickThread()) reply.run();
            else RegionizedServer.getInstance().addTask(reply);
        } else {
            var pos = net.minecraft.core.BlockPos.containing(source.getPosition());
            RegionizedServer.getInstance().taskQueue.queueOrExecuteTickTask(source.getLevel(),
                    pos.getX() >> 4, pos.getZ() >> 4, reply);
        }
    }
}
