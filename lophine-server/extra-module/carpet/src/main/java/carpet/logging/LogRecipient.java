package carpet.logging;

import ca.spottedleaf.moonrise.common.util.TickThread;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.papermc.paper.threadedregions.TickRegionScheduler;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.bukkit.craftbukkit.entity.CraftPlayer;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * An immutable identity for one successful native login, with owner-local HUD state.
 */
@ExtendModule(module = "carpet", part = "carpet")
final class LogRecipient {
    final String name;
    final ServerPlayer player;
    final CraftPlayer bukkit;
    final RegistryAccess registries;
    final HUDController.PlayerHud hud = new HUDController.PlayerHud();
    private final ServerGamePacketListenerImpl connection;
    private final MinecraftServer server;
    private final UUID id;

    LogRecipient(String name, ServerPlayer player) {
        TickThread.ensureTickThread(player, "Carpet logger login must use the player owner");
        this.name = name;
        this.player = player;
        this.bukkit = player.getBukkitEntity();
        this.connection = player.connection;
        this.server = player.level().getServer();
        this.id = player.getUUID();
        this.registries = server.registryAccess();
    }

    boolean isOnOwnerRegion() {
        // The running region's entity set can be checked without reading a foreign player's level or connection.
        var region = TickRegionScheduler.getCurrentRegionizedWorldData();
        return region != null && region.hasEntity(player);
    }

    boolean isLiveOnOwner() {
        TickThread.ensureTickThread(player, "Carpet logger delivery must use the player owner");
        return LoggerRegistry.isCurrent(this)
                && !bukkit.taskScheduler.isRetiredOffThread()
                && player.connection == connection
                && !player.isRemoved()
                && connection.isAcceptingMessages()
                && server.getPlayerList().getPlayer(id) == player;
    }

    void schedule(Consumer<ServerPlayer> delivery) {
        bukkit.taskScheduler.schedule(owner -> {
            // A CraftEntity scheduler can outlive its original native entity binding.
            if (owner == player && isLiveOnOwner()) {
                delivery.accept(player);
            }
        }, null, 1L);
    }
}
