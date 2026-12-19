package fun.bm.lophine.carpet.command;

import ca.spottedleaf.moonrise.common.util.TickThread;
import carpet.CarpetSettings;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.papermc.paper.threadedregions.RegionizedServer;
import net.minecraft.commands.CommandResultCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Run the complete vanilla clone, including its scheduled tick copy, on a single owner. */
@ExtendModule(module = "carpet", part = "carpet")
public final class CarpetClone {
    private static final SimpleCommandExceptionType OWNER = new SimpleCommandExceptionType(
            Component.literal("Clone requires loaded source and destination blocks in one ticking region"));

    private CarpetClone() {
    }

    private static ServerLevel dimension(CommandContext<CommandSourceStack> context, String argument) throws CommandSyntaxException {
        for (var node : context.getNodes()) {
            if (node.getNode().getName().equals(argument)) return DimensionArgument.getDimension(context, argument);
        }
        return context.getSource().getLevel();
    }

    public static int execute(CommandContext<CommandSourceStack> context, Command<CommandSourceStack> command) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = dimension(context, "sourceDimension");
        if (level != dimension(context, "targetDimension")) throw OWNER.create();
        BlockPos a = BlockPosArgument.getBlockPos(context, "begin");
        BlockPos b = BlockPosArgument.getBlockPos(context, "end");
        BlockPos start = BlockPosArgument.getBlockPos(context, "destination");
        if (!level.isInWorldBounds(a) || !level.isInWorldBounds(b) || !level.isInWorldBounds(start)) {
            throw BlockPosArgument.ERROR_OUT_OF_WORLD.create();
        }
        BoundingBox from = BoundingBox.fromCorners(a, b);
        BlockPos end = start.offset(from.getLength());
        if (!level.isInWorldBounds(end)) throw BlockPosArgument.ERROR_OUT_OF_WORLD.create();
        // Bound all admission scans before evaluating chunk ranges. Do not overflow a volume product.
        int limit = source.getLevel().getGameRules().get(GameRules.MAX_BLOCK_MODIFICATIONS);
        if (from.getXSpan() > limit / from.getYSpan() / from.getZSpan()) {
            throw new SimpleCommandExceptionType(Component.translatable("commands.clone.toobig", limit,
                    java.math.BigInteger.valueOf(from.getXSpan()).multiply(java.math.BigInteger.valueOf(from.getYSpan()))
                            .multiply(java.math.BigInteger.valueOf(from.getZSpan())).toString())).create();
        }
        BoundingBox to = BoundingBox.fromCorners(start, end);
        boolean skip = CarpetSettings.impendingFillSkipUpdates.get() || !CarpetSettings.fillUpdates;
        if (TickThread.isTickThreadFor(level, a)) return run(context, command, level, from, to, skip);

        // An unbound console command has no live entity or synchronous result to transfer.
        // Never defer a player, command block, function or /execute store continuation.
        if (!RegionizedServer.isGlobalTickThread() || source.source != source.getServer()
                || source.getEntity() != null || source.callback() != CommandResultCallback.EMPTY
                || level.getChunkIfLoadedImmediately(a.getX() >> 4, a.getZ() >> 4) == null) throw OWNER.create();
        level.moonrise$getChunkTaskScheduler().scheduleChunkTask(a.getX() >> 4, a.getZ() >> 4, () -> {
            try {
                run(context, command, level, from, to, skip);
            } catch (CommandSyntaxException failure) {
                source.sendFailure(ComponentUtils.fromMessage(failure.getRawMessage()));
            } catch (RuntimeException failure) {
                CarpetSettings.LOG.error("Failed to clone blocks on their owner", failure);
                source.sendFailure(Component.translatable("commands.clone.failed"));
            }
        });
        return 0;
    }

    private static int run(CommandContext<CommandSourceStack> context, Command<CommandSourceStack> command, ServerLevel level,
                           BoundingBox from, BoundingBox to, boolean skip) throws CommandSyntaxException {
        if (level.getServer().hasStopped() || level.levelUnloadStateLock.isReadReferencingBlocked()
                || level.getServer().getLevel(level.dimension()) != level
                || !owned(level, from) || !owned(level, to)) throw OWNER.create();
        var data = level.getCurrentWorldData();
        if (data.captureTreeGeneration || data.captureBlockStates) throw OWNER.create();
        boolean previous = CarpetSettings.impendingFillSkipUpdates.get();
        try {
            CarpetSettings.impendingFillSkipUpdates.set(skip);
            return command.run(context);
        } finally {
            CarpetSettings.impendingFillSkipUpdates.set(previous);
        }
    }

    private static boolean owned(ServerLevel level, BoundingBox box) {
        // Include the same 32-block physics margin as Folia's fill command in the owner check.
        if (!TickThread.isTickThreadFor(level, (box.minX() - 32) >> 4, (box.minZ() - 32) >> 4,
                (box.maxX() + 32) >> 4, (box.maxZ() + 32) >> 4)) return false;
        for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) {
            for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) {
                if (level.getChunkIfLoadedImmediately(x, z) == null) return false;
            }
        }
        return true;
    }
}
