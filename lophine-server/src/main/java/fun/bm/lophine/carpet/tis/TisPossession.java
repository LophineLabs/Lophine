// SPDX-License-Identifier: LGPL-3.0-or-later
// Adapted from Carpet TIS Addition, copyright 2026 Fallen_Breath and contributors.
package fun.bm.lophine.carpet.tis;

import ca.spottedleaf.moonrise.common.util.TickThread;
import carpet.script.external.ScarpetNativeWork;
import carpet.script.external.ScarpetPlayerInventoryGate;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.logging.LogUtils;
import fun.bm.lophine.carpet.CarpetFakePlayer;
import fun.bm.lophine.carpet.CarpetFakePlayerPacketListener;
import fun.bm.lophine.carpet.CarpetPlayerBirths;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.network.protocol.common.ClientboundTransferPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.commands.GameModeCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.leavesmc.leaves.protocol.servux.litematics.ServuxLitematicsProtocol;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static fun.bm.lophine.carpet.tis.TisPossessionCommand.*;

/**
 * The network connection never leaves the account region. Each role keeps its own game
 * listener and packet processor. The session monitor orders clientbound traffic against
 * protocol changes. Never wait for another owner or invoke a plugin under that monitor.
 */
public final class TisPossession {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<TisPossession> SESSIONS = new HashSet<>();
    private static final long SWITCH_TIMEOUT = 30_000L;

    private enum Phase {RESERVED, RETURNING, ACK, CONFIGURATION, REJOIN, SYNC_BODY, SYNC_ACCOUNT, ACTIVE, CLOSED}

    private final MinecraftServer server;
    private final ServerPlayer account;
    private final CarpetFakePlayer body;
    private final ServerGamePacketListenerImpl game;
    private final CarpetFakePlayerPacketListener target;
    private final CraftPlayer accountOwner;
    private final CraftPlayer bodyOwner;
    private final NameAndId accountProfile;
    private final NameAndId bodyProfile;
    private final PossessionPackets mapping;
    private final PendingMessages pending = new PendingMessages();

    private volatile Phase phase = Phase.RESERVED;
    private volatile boolean returning;
    private volatile boolean activity;
    private volatile boolean bodyCreative;
    private volatile boolean mayCopyData;
    private volatile long started = Util.getMillis();
    private PossessionConfiguration configuration;

    private TisPossession(MinecraftServer server, ServerPlayer account, CarpetFakePlayer body,
                          ServerGamePacketListenerImpl game, CarpetFakePlayerPacketListener target) {
        this.server = server;
        this.account = account;
        this.body = body;
        this.game = game;
        this.target = target;
        this.accountOwner = account.getBukkitEntity();
        this.bodyOwner = body.getBukkitEntity();
        this.accountProfile = account.nameAndId();
        this.bodyProfile = body.nameAndId();
        this.mapping = new PossessionPackets(accountProfile.id(), bodyProfile.id());
    }

    private static TisPossession session(ServerPlayer player) {
        var listener = player.connection;
        return listener == null ? null : listener.connection.tisPossession;
    }

    public static boolean busy(ServerPlayer player) {
        return session(player) != null;
    }

    public static void checkTransfer(CommandSourceStack source, ServerPlayer player) throws CommandSyntaxException {
        var session = session(player);
        if (session == null || session.account != player) return;
        String name = session.accountProfile.name();
        Component reason;
        if (session.returning) {
            reason = message("transfer.detach_in_progress", "%1$s is still detaching and cannot transfer yet", name);
        } else if (session.phase == Phase.RESERVED) {
            reason = message("transfer.pending_attachment", "%1$s has an attachment pending and cannot transfer yet", name);
        } else {
            reason = message("transfer.must_detach", "%1$s must detach before transferring", name);
        }
        if (!(source.getEntity() instanceof ServerPlayer))
            reason = TisTranslations.translateText(reason, TisTranslations.serverLanguage());
        throw new SimpleCommandExceptionType(reason).create();
    }

    public static boolean paused(ServerPlayer player) {
        return player instanceof CarpetFakePlayer && session(player) != null;
    }

    public static boolean controlled(ServerPlayer player) {
        var session = session(player);
        return session != null && session.body == player && session.driving();
    }

    public static boolean detachedBody(ServerPlayer player) {
        var current = session(player);
        if (current == null || current.account != player) return false;
        Phase phase = current.phase;
        return phase != Phase.RESERVED && phase != Phase.CLOSED && phase != Phase.SYNC_ACCOUNT;
    }

    private boolean driving() {
        Phase now = phase;
        return !returning && (now == Phase.SYNC_BODY || now == Phase.ACTIVE);
    }

    static boolean permits(boolean accountOp, int accountLevel, boolean fakeOp, int fakeLevel) {
        return (accountOp || !fakeOp) && accountLevel >= fakeLevel;
    }

    private boolean permissionsMatch() {
        var players = server.getPlayerList();
        return permits(players.isOp(accountProfile), server.getProfilePermissions(accountProfile).level().id(),
                players.isOp(bodyProfile), server.getProfilePermissions(bodyProfile).level().id());
    }

    private static void require(boolean accepted, String reason) {
        if (!accepted) throw new IllegalStateException(reason);
    }

    private static void checkLive(ServerPlayer player) {
        TickThread.ensureTickThread(player, "Possession must prepare each player on its owning region");
        if (player.isRemoved() || player.hasDisconnected() || !player.isAlive() || player.wonGame
                || CarpetPlayerBirths.playerPending(player) || player.connection == null
                || !player.connection.isAcceptingMessages()) {
            throw error("players_must_be_alive", "Both players must be alive and online");
        }
    }

    private static void checkAccount(MinecraftServer server, ServerPlayer player) {
        checkLive(player);
        require(!player.isFakePlayer() && server.getPlayerList().getPlayer(player.getUUID()) == player
                && server.getPlayerList().realPlayers.contains(player)
                && player.connection.connection.getPacketListener() == player.connection
                && player.connection.hasClientLoaded() && !player.isChangingDimension(), "A fully loaded player is required");
        require(!ScarpetNativeWork.isDraining(server) && server.isRunning(), "Server stopping");
        var vehicle = player.getRootVehicle();
        if (vehicle != player && vehicle.getControllingPassenger() == player) {
            throw error("dismount_before_attaching", "Dismount before attaching");
        }
        require(TisPossessionCommand.enabled(player.createCommandSourceStack()), "Possession permission denied");
    }

    static CompletableFuture<Integer> attach(CommandSourceStack source, ServerPlayer account, CarpetFakePlayer fake) {
        var server = source.getServer();
        return TisCommandContinuations.then(TisCommandContinuations.owned(account, () -> {
            checkAccount(server, account);
            var active = session(account);
            if (active != null) {
                if (active.returning) throw error("wait_for_switch", "You are still detaching. Try again shortly");
                if (active.phase != Phase.ACTIVE)
                    throw error("operation_in_progress", "An attachment request is already pending");
                throw error("detach_before_attaching", "You are already attached. Use %1$s first", detachCommand());
            }
            require(account.getBukkitEntity().canSee(fake.getBukkitEntity()), "Target is not visible");
            return account.connection;
        }), game -> TisCommandContinuations.owned(fake, () -> {
            checkLive(fake);
            if (!fake.carpetPlacementReady || !(fake.connection instanceof CarpetFakePlayerPacketListener)
                    || server.getCarpetFakePlayers().getBot(fake.getUUID()) != fake) {
                throw error("target_must_be_fake", "The target must be an online Carpet fake player");
            }
            var session = new TisPossession(server, account, fake, game, (CarpetFakePlayerPacketListener) fake.connection);
            if (!session.permissionsMatch())
                throw error("higher_target_permissions", "The target has higher permissions");
            session.reserve();
            // A Scarpet command can already be part of an accepted inventory operation.
            // Return its admission result before waiting for the two inventory gates.
            session.schedule(session.bodyOwner, fake, session::prepare);
            return 1;
        }));
    }

    private void prepare() {
        ScarpetPlayerInventoryGate.whenIdle(body, () -> {
            checkLive(body);
            require(!returning && phase == Phase.RESERVED && body.connection == target, "Target changed");
            endActions(body);
            return null;
        }).thenCompose(ignored -> ScarpetPlayerInventoryGate.whenIdle(account, () -> {
            checkAccount(server, account);
            require(account.connection == game && phase == Phase.RESERVED && !returning && permissionsMatch()
                    && accountOwner.canSee(bodyOwner), "Attachment cancelled");
            beginSwitch();
            return null;
        })).whenComplete((ignored, error) -> {
            if (error != null) failed(error);
        });
    }

    private void reserve() {
        synchronized (SESSIONS) {
            var current = target.connection.tisPossession;
            if (current != null && current.phase == Phase.ACTIVE) {
                throw error("target_already_attached", "Another player is already attached to %1$s", bodyProfile.name());
            }
            if (game.connection.tisPossession != null || current != null) {
                throw error("operation_in_progress", "An attachment request is already pending");
            }
            require(game.connection.isConnected() && game.connection.getPacketListener() == game, "Account disconnected");
            SESSIONS.add(this);
            game.connection.tisPossession = this;
            target.connection.tisPossession = this;
        }
    }

    static boolean detach(ServerPlayer player) {
        var session = session(player);
        if (session == null || session.account != player) return false;
        session.returning = true;
        return true;
    }

    public static void returnToAccount(ServerPlayer player) {
        var session = session(player);
        if (session != null) session.returning = true;
    }

    public static void disconnected(ServerGamePacketListenerImpl listener) {
        var session = listener.connection.tisPossession;
        if (session == null) return;
        if (session.game == listener) session.close();
        else session.returning = true;
    }

    public static void shutdown(MinecraftServer server) {
        List<TisPossession> sessions;
        synchronized (SESSIONS) {
            sessions = List.copyOf(SESSIONS);
        }
        for (var session : sessions) if (session.server == server) session.close();
    }

    private void endActions(ServerPlayer player) {
        TickThread.ensureTickThread(player, "Possession must close a menu on the player region");
        if (player.containerMenu != player.inventoryMenu || !player.inventoryMenu.getCarried().isEmpty()
                || !player.inventoryMenu.carpetScreenListeners().isEmpty()) {
            player.closeContainer();
        } else {
            player.carpetInvalidateMenu();
        }
        player.stopUsingItem();
        player.setLastClientInput(Input.EMPTY);
        player.setKnownMovement(Vec3.ZERO);
        player.xxa = player.zza = 0;
        player.setJumping(false);
        player.setShiftKeyDown(false);
        player.setSprinting(false);
        player.connection.tisResetMovement();
    }

    private void beginSwitch() {
        endActions(account);
        TisSpeedTestCommand.preparingPossession(account);
        ServuxLitematicsProtocol.discardUpload(account);
        mayCopyData = accountOwner.hasPermission("minecraft.nbt.copy");
        var next = new PossessionConfiguration(server, this, game);
        game.tisStartSwitch(() -> {
            synchronized (this) {
                require(phase == Phase.RESERVED || phase == Phase.RETURNING, "Switch already in progress");
                configuration = next;
                started = Util.getMillis();
                phase = Phase.ACK;
                next.start();
            }
        });
    }

    public synchronized boolean acknowledge(ServerGamePacketListenerImpl listener) {
        if (game != listener || phase != Phase.ACK) return false;
        phase = Phase.CONFIGURATION;
        configuration.acknowledged();
        return true;
    }

    void configured(PossessionConfiguration listener) {
        synchronized (this) {
            if (configuration != listener || phase != Phase.CONFIGURATION) return;
            phase = Phase.REJOIN;
            configuration = null;
        }
        schedule(accountOwner, account, () -> {
            game.tisResetChat();
            // Snapshot visibility on the account region after the handshake. Keep queuing changes
            // until the destination region has sent its login and the new player list.
            var initialPlayers = PossessionSync.visiblePlayers(server, account);
            if (returning || !account.isAlive() || !permissionsMatch() || !accountOwner.canSee(bodyOwner)) {
                returning = true;
                resync(account, initialPlayers);
            } else {
                schedule(bodyOwner, body, () -> {
                    if (returning || !body.isAlive() || body.hasDisconnected() || !body.carpetPlacementReady || !permissionsMatch()) {
                        restoreAccount();
                    } else {
                        resync(body, initialPlayers);
                    }
                });
            }
        });
    }

    private void restoreAccount() {
        returning = true;
        schedule(accountOwner, account, () -> resync(account, PossessionSync.visiblePlayers(server, account)));
    }

    private void schedule(CraftPlayer owner, ServerPlayer expected, Runnable action) {
        Runnable retired = () -> {
            if (phase == Phase.CLOSED) return;
            if (expected == body && phase == Phase.REJOIN) restoreAccount();
            else failed(new IllegalStateException("Player retired during possession"));
        };
        if (!owner.taskScheduler.schedule(owned -> {
            if (phase == Phase.CLOSED) return;
            if (owned != expected || expected.isRemoved() || expected.hasDisconnected()) {
                retired.run();
                return;
            }
            try {
                action.run();
            } catch (Throwable error) {
                failed(error);
            }
        }, ignored -> retired.run(), 1L)) retired.run();
    }

    private void resync(ServerPlayer player, ClientboundPlayerInfoUpdatePacket initialPlayers) {
        TickThread.ensureTickThread(player, "Possession must snapshot the body on its owner");
        boolean attach = player == body;
        if (attach) bodyCreative = player.hasInfiniteMaterials();
        var login = PossessionSync.login(server, player);
        synchronized (this) {
            if (phase != Phase.REJOIN) return;
            phase = attach ? Phase.SYNC_BODY : Phase.SYNC_ACCOUNT;
            pending.remember(initialPlayers);
            game.connection.tisSend(login, null, true);
            game.connection.tisSend(attach ? mapping.rewrite(initialPlayers) : initialPlayers, null, true);
        }
        PossessionSync.resend(server, player, server.getProfilePermissions(accountProfile));
        if (attach) schedule(accountOwner, account, this::finishSwitch);
        else finishSwitch();
    }

    private void finishSwitch() {
        TickThread.ensureTickThread(account, "Possession must restore account state on the account owner");
        boolean attach = phase == Phase.SYNC_BODY;
        if (phase == Phase.CLOSED) return;
        game.tisStartSwitch(() -> {
            synchronized (this) {
                if (phase == Phase.CLOSED) return;
                // The account queue and signed chat share the same ordering fence as the terminal packet.
                pending.drain();
                phase = attach ? Phase.ACTIVE : Phase.SYNC_ACCOUNT;
            }
        });
        if (!attach) close();
        if (pending.refreshPlayers) {
            // ADD_PLAYER alone cannot replace a profile from a dropped REMOVE_PLAYER update.
            game.send(new ClientboundPlayerInfoRemovePacket(List.copyOf(pending.added)));
            game.send(PossessionSync.visiblePlayers(server, account));
        }
        pending.resetPlayers();
        if (pending.lost > 0) {
            account.sendSystemMessage(message("undelivered_messages", "Missed %1$s messages while switching to %2$s (%3$s ms)",
                    pending.lost, attach ? bodyProfile.name() : accountProfile.name(), Util.getMillis() - started));
            pending.lost = 0;
        }
        if (!attach) server.getPlayerList().sendPlayerPermissionLevel(account, false);
        server.getCommands().sendCommands(account);
        accountOwner.sendSupportedChannels();
        org.leavesmc.leaves.protocol.core.LeavesProtocolManager.sendPlayChannels(account);
        account.sendSystemMessage(attach
                ? message("attached", "Attached to %1$s. Use %2$s to return.", bodyProfile.name(), detachCommand())
                : message("detached", "Detached from %1$s", bodyProfile.name()));
    }

    public void tick(ServerGamePacketListenerImpl listener) {
        if (listener == target) {
            bodyCreative = body.hasInfiniteMaterials();
            if (!body.isAlive() || body.hasDisconnected() || body.wonGame) returning = true;
            return;
        }
        if (listener != game || phase == Phase.CLOSED) return;
        if (activity) {
            activity = false;
            account.resetLastActionTime();
        }
        if (!account.isAlive() || account.wonGame || !permissionsMatch() || !accountOwner.canSee(bodyOwner)
                || !TisPossessionCommand.enabled(account.createCommandSourceStack())) returning = true;
        if (phase == Phase.ACTIVE && returning) {
            synchronized (this) {
                if (phase != Phase.ACTIVE) return;
                phase = Phase.RETURNING;
                started = Util.getMillis();
            }
            ScarpetPlayerInventoryGate.whenIdle(account, () -> {
                if (phase == Phase.RETURNING) beginSwitch();
                return null;
            }).whenComplete((ignored, failure) -> {
                if (failure != null) failed(failure);
            });
        } else if (phase != Phase.ACTIVE && Util.getMillis() - started > SWITCH_TIMEOUT) {
            failed(new IllegalStateException("Possession switch timed out"));
        }
    }

    private void failed(Throwable failure) {
        Phase now = phase;
        if (now == Phase.CLOSED) return;
        if (now == Phase.RESERVED && game.connection.isConnected()) {
            accountOwner.taskScheduler.schedule(owned -> {
                if (owned == account && account.connection == game && !account.hasDisconnected()) {
                    account.sendSystemMessage(message("attachment_cancelled", "Attachment to %1$s was cancelled", bodyProfile.name()));
                }
            }, null, 1L);
        } else if (game.connection.isConnected()) {
            LOGGER.warn("Failed to switch player view for {}", account.getUUID(), failure);
            // After the terminal configuration packet a play-only recovery would corrupt the stream.
            game.connection.channel.close();
        }
        close();
    }

    private void close() {
        synchronized (this) {
            if (phase == Phase.CLOSED) return;
            phase = Phase.CLOSED;
            configuration = null;
            pending.clear();
        }
        synchronized (SESSIONS) {
            SESSIONS.remove(this);
            if (game.connection.tisPossession == this) game.connection.tisPossession = null;
        }
        Runnable release = () -> {
            synchronized (SESSIONS) {
                if (target.connection.tisPossession == this) target.connection.tisPossession = null;
            }
        };
        if (!server.isRunning() || !bodyOwner.taskScheduler.schedule(owned -> {
            if (owned != body || body.isRemoved() || body.hasDisconnected() || !body.isAlive()) {
                release.run();
                return;
            }
            ScarpetPlayerInventoryGate.whenIdle(body, () -> {
                if (target.connection.tisPossession == this) endActions(body);
                return null;
            }).whenComplete((ignored, failure) -> {
                release.run();
                if (failure != null && server.isRunning())
                    LOGGER.debug("Fake player retired while releasing possession", failure);
            });
        }, ignored -> release.run(), 1L)) release.run();
    }

    public boolean creativeInput(ServerGamePacketListenerImpl listener) {
        return listener == game && driving() ? bodyCreative : listener.player.hasInfiniteMaterials();
    }

    public static boolean mayTrack(ServerPlayer viewer, ServerPlayer other) {
        var session = session(viewer);
        if (session == null || session.body != viewer || !session.driving()) return true;
        synchronized (session) {
            return session.mapping.isVisible(other.getUUID());
        }
    }

    /**
     * Called on the physical connection after the Paper packet limiter and before packet dispatch.
     */
    public boolean intercept(PacketListener listener, Packet<?> packet) {
        if (listener != game || phase == Phase.RESERVED) return false;
        if (PossessionPackets.accountInput(packet)) {
            if (packet instanceof ServerboundConfigurationAcknowledgedPacket) return false;
            return (packet instanceof ServerboundCustomPayloadPacket || packet instanceof ServerboundChangeGameModePacket)
                    && phase != Phase.ACTIVE && phase != Phase.SYNC_ACCOUNT;
        }
        if (phase == Phase.SYNC_ACCOUNT) return false;
        if (driving() && PossessionPackets.bodyInput(packet)) enqueue(packet);
        return true;
    }

    @SuppressWarnings("unchecked")
    private void enqueue(Packet<?> packet) {
        Packet<?> actual = switch (packet) {
            case ServerboundTeleportToEntityPacket teleport ->
                    new ServerboundTeleportToEntityPacket(mapping.toServer(teleport.tisTargetId()));
            case ServerboundPickItemFromBlockPacket pick when pick.includeData() && !mayCopyData ->
                    new ServerboundPickItemFromBlockPacket(pick.pos(), false);
            case ServerboundPickItemFromEntityPacket pick when pick.includeData() && !mayCopyData ->
                    new ServerboundPickItemFromEntityPacket(pick.id(), false);
            default -> packet;
        };
        bodyOwner.schedulePacket(target, new BodyPacket(this, (Packet<ServerGamePacketListener>) actual));
    }

    private record BodyPacket(TisPossession session, Packet<ServerGamePacketListener> delegate)
            implements Packet<ServerGamePacketListener> {
        @Override
        public PacketType<? extends Packet<ServerGamePacketListener>> type() {
            return delegate.type();
        }

        @Override
        public void handle(ServerGamePacketListener listener) {
            if (listener != session.target || !session.driving() || session.target.connection.tisPossession != session)
                return;
            TickThread.ensureTickThread(session.body, "Possession packet dispatched on the wrong region");
            if (!session.body.isAlive() || session.body.isRemoved() || !session.permissionsMatch()) {
                session.returning = true;
                return;
            }
            long idle = session.body.getLastActionTime();
            delegate.handle(listener);
            if (idle != session.body.getLastActionTime()) session.activity = true;
        }
    }

    /**
     * A player may have queued a world action on their old listener just before the switch.
     */
    public static boolean admitQueued(ServerGamePacketListenerImpl listener, Packet<?> packet) {
        var session = listener.connection.tisPossession;
        if (session == null || listener != session.game || session.phase == Phase.RESERVED || session.phase == Phase.SYNC_ACCOUNT)
            return true;
        if (packet instanceof ServerboundCustomPayloadPacket && session.phase != Phase.ACTIVE) return false;
        return PossessionPackets.accountInput(packet);
    }

    /**
     * Vanilla and Paper have checked the account's game-mode permission before invoking this hook.
     */
    public boolean changeGameMode(ServerGamePacketListenerImpl listener, GameType mode) {
        if (listener != game || phase == Phase.RESERVED || phase == Phase.SYNC_ACCOUNT) return false;
        if (driving()) schedule(bodyOwner, body, () -> {
            if (driving() && permissionsMatch())
                GameModeCommand.setGameMode(body.createCommandSourceStack(), body, mode,
                        PlayerGameModeChangeEvent.Cause.GAMEMODE_SWITCHER);
        });
        return true;
    }

    public synchronized boolean deferChat(ServerGamePacketListenerImpl listener, PlayerChatMessage message, ChatType.Bound type) {
        if (listener == target) return true;
        if (listener != game || !deferring()) return false;
        pending.deferChat(() -> game.sendPlayerChatMessage(message, type));
        return true;
    }

    private boolean deferring() {
        return !pending.replaying && phase != Phase.ACTIVE && phase != Phase.RESERVED && phase != Phase.CLOSED;
    }

    public void send(Connection sender, Packet<?> packet, ChannelFutureListener callback, boolean flush) {
        if (route(sender, packet, callback, flush) || callback == null) return;
        // A suppressed packet still has a completion contract (for example a pending protocol send).
        completeDiscarded(callback);
    }

    private void completeDiscarded(ChannelFutureListener callback) {
        if (callback != null) {
            var channel = game.connection.channel;
            channel.eventLoop().execute(() -> channel.newSucceededFuture().addListener(callback));
        }
    }

    private synchronized boolean route(Connection sender, Packet<?> packet, ChannelFutureListener callback, boolean flush) {
        boolean original = sender == game.connection;
        if (!original && sender != target.connection) return false;
        if (packet instanceof ClientboundTransferPacket) return false;
        if (phase == Phase.RESERVED || phase == Phase.CLOSED) {
            if (original) sender.tisSend(packet, callback, flush);
            return original;
        }
        if (original && PossessionPackets.common(packet)) {
            sender.tisSend(packet, callback, flush);
            return true;
        }
        if (original && deferring() && (PossessionPackets.notification(packet) || PossessionPackets.playerList(packet))) {
            return pending.offer(packet, () -> game.connection.send(packet, callback, flush), () -> completeDiscarded(callback));
        }

        if (phase == Phase.SYNC_ACCOUNT) {
            if (original) sender.tisSend(packet, callback, flush);
            return original;
        }
        if (phase != Phase.ACTIVE && phase != Phase.SYNC_BODY) return false;
        if (original != PossessionPackets.forAccount(packet)) return false;
        if (!original && (returning || packet.isTerminal())) return false;
        var outgoing = mapping.rewrite(packet);
        if (outgoing == null) return false;
        game.connection.tisSend(outgoing, callback, flush);
        return true;
    }

    static final class PendingMessages {
        static final int LIMIT = 256;

        private record Delivery(Runnable send, Runnable discard) {
        }

        private final ArrayDeque<Delivery> queue = new ArrayDeque<>();
        private final Set<java.util.UUID> added = new HashSet<>();
        private Delivery lastTabList;
        int lost;
        boolean refreshPlayers;
        boolean replaying;

        void remember(ClientboundPlayerInfoUpdatePacket packet) {
            for (var entry : packet.newEntries()) added.add(entry.profileId());
        }

        boolean offer(Packet<?> packet, Runnable send, Runnable discard) {
            if (queue.size() < LIMIT) {
                queue.addLast(new Delivery(send, discard));
                if (packet instanceof ClientboundPlayerInfoUpdatePacket update) remember(update);
                return true;
            }
            if (packet instanceof ClientboundTabListPacket) {
                if (lastTabList != null) lastTabList.discard.run();
                lastTabList = new Delivery(send, discard);
                return true;
            }
            if (PossessionPackets.playerList(packet)) refreshPlayers = true;
            else ++lost;
            return false;
        }

        void deferChat(Runnable send) {
            if (queue.size() < LIMIT) queue.addLast(new Delivery(send, () -> {
            }));
            else ++lost;
        }

        void drain() {
            replaying = true;
            try {
                while (!queue.isEmpty()) queue.removeFirst().send.run();
                if (lastTabList != null) lastTabList.send.run();
            } finally {
                lastTabList = null;
                replaying = false;
            }
        }

        void resetPlayers() {
            added.clear();
            refreshPlayers = false;
        }

        void clear() {
            while (!queue.isEmpty()) queue.removeFirst().discard.run();
            if (lastTabList != null) lastTabList.discard.run();
            lastTabList = null;
        }
    }
}
