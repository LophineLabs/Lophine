package fun.bm.carpet.lophine.runtime;

import carpet.script.CarpetScriptServer;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.papermc.paper.threadedregions.RegionizedServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Immutable handle snapshots only. Each later world actor must acquire its own unload lease.
 */
@ExtendModule(module = "carpet", part = "carpet")
public final class GlobalActor {
    private GlobalActor() {
    }

    public static List<ServerLevel> snapshotWorlds(ScarpetInterpreter interpreter) {
        var frame = interpreter.currentContext();
        if (!(frame.host.scriptServer() instanceof CarpetScriptServer scripts))
            throw new IllegalArgumentException("Global world actor requires a Minecraft script service");
        MinecraftServer server = scripts.server;
        return snapshot(interpreter, RegionizedServer.getInstance()::addTask, server::getAllLevels, () -> {
            RegionizedServer.ensureGlobalTickThread("Scarpet world snapshot requires the global owner");
            if (MinecraftServer.getServer() != server)
                throw new IllegalStateException("Scarpet server changed before global snapshot");
        });
    }

    static <E> List<E> snapshot(ScarpetInterpreter interpreter, Consumer<Runnable> dispatch,
                                Supplier<? extends Iterable<E>> source, Runnable ownerCheck) {
        return interpreter.callOwner(dispatch, () -> {
            ownerCheck.run();
            var captured = new ArrayList<E>();
            source.get().forEach(captured::add);
            return List.copyOf(captured);
        }, () -> {
        });
    }
}
