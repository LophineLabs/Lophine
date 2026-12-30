package fun.bm.lophine.carpet;

import carpet.CarpetServer;
import carpet.CarpetSettings;
import carpet.logging.HUDController;
import carpet.script.CarpetEventServer;
import carpettisaddition.CarpetTISAdditionServer;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.papermc.paper.threadedregions.RegionizedServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

/**
 * Lifecycle work shared by the optional module's Mixin hooks.
 */
@ExtendModule(module = "carpet", part = "carpet")
public final class LophineCarpetLifecycle {
    private static boolean gameStarted;

    private LophineCarpetLifecycle() {
    }

    public static synchronized void gameStarted() {
        if (gameStarted) {
            return;
        }
        CarpetTISAdditionServer.init();
        CarpetServer.onGameStarted();
        gameStarted = true;
    }

    /**
     * Global callbacks have the same ownership constraints as Folia console commands.
     * They must schedule entity/chunk work onto its owning region.
     * The HUD publishes only global metrics and schedules each frame on its recipient.
     */
    public static void globalTick(MinecraftServer server) {
        RegionizedServer.ensureGlobalTickThread("Carpet global lifecycle must run on the global tick thread");
        if (CarpetServer.minecraft_server != server) return;
        HUDController.publishBuiltInFrame(server);
        if (CarpetServer.scriptServer == null
                || CarpetServer.scriptServer.stopAll) {
            return;
        }
        CarpetServer.scriptServer.tickStart = System.nanoTime();
        CarpetServer.scriptServer.tick();
        CarpetSettings.impendingFillSkipUpdates.set(false);
        CarpetServer.extensions.forEach(extension -> extension.onTick(server));
        // Upstream emits TICK after the core scheduler and extension callbacks.
        // Work scheduled by this event starts on the next scheduler pass.
        if (server.tickRateManager().runsNormally()) {
            CarpetEventServer.Event.TICK.onTick(server);
            // Legacy dimension ticks select a command context once per global tick.
            // They do not grant region ownership or advance the level a second time.
            if (CarpetEventServer.Event.NETHER_TICK.isNeeded() && server.getLevel(Level.NETHER) != null) {
                CarpetEventServer.Event.NETHER_TICK.onTick(server);
            }
            if (CarpetEventServer.Event.ENDER_TICK.isNeeded() && server.getLevel(Level.END) != null) {
                CarpetEventServer.Event.ENDER_TICK.onTick(server);
            }
        }
    }
}
