// Adapted from Carpet TIS Addition 1.85.1 (LGPL-3.0-or-later).
package fun.bm.lophine.carpet.tis;

import ca.spottedleaf.moonrise.common.util.TickThread;
import carpet.script.external.ScarpetNativeWork;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import fun.bm.lophine.carpet.CarpetCommandPermissions;
import fun.bm.lophine.carpet.CarpetFakePlayer;
import fun.bm.lophine.carpet.CarpetFakePlayerPacketListener;
import fun.bm.lophine.carpet.config.modules.GeneralCompatConfig;
import io.netty.channel.ChannelFutureListener;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketType;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.configuration.ClientboundFinishConfigurationPacket;
import net.minecraft.network.protocol.configuration.ServerboundFinishConfigurationPacket;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import org.jspecify.annotations.Nullable;
import org.leavesmc.leaves.plugin.MinecraftInternalPlugin;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;
import static net.minecraft.commands.suggestions.SuggestionContext.suggest;
import static net.minecraft.network.protocol.common.CommonPacketTypes.*;
import static net.minecraft.network.protocol.game.GamePacketTypes.*;

/**
 * Routes gameplay to the Carpet body while the real connection stays on the account's region.
 * Both players must be owned by the current region for every forwarded input packet.
 */
public final class TisPossession {
    private static final Component INTERRUPTED = Component.literal("The Carpet possession session was interrupted.");
    private static final Set<PacketType<?>> BODY_INPUT = Set.of(
        SERVERBOUND_ACCEPT_TELEPORTATION, SERVERBOUND_ATTACK, SERVERBOUND_BUNDLE_ITEM_SELECTED,
        SERVERBOUND_CHUNK_BATCH_RECEIVED, SERVERBOUND_CLIENT_TICK_END, SERVERBOUND_CONTAINER_BUTTON_CLICK,
        SERVERBOUND_CONTAINER_CLICK, SERVERBOUND_CONTAINER_CLOSE, SERVERBOUND_CONTAINER_SLOT_STATE_CHANGED,
        SERVERBOUND_EDIT_BOOK, SERVERBOUND_INTERACT, SERVERBOUND_MOVE_PLAYER_POS, SERVERBOUND_MOVE_PLAYER_POS_ROT,
        SERVERBOUND_MOVE_PLAYER_ROT, SERVERBOUND_MOVE_PLAYER_STATUS_ONLY, SERVERBOUND_MOVE_VEHICLE,
        SERVERBOUND_PADDLE_BOAT, SERVERBOUND_PICK_ITEM_FROM_BLOCK, SERVERBOUND_PICK_ITEM_FROM_ENTITY,
        SERVERBOUND_PLACE_RECIPE, SERVERBOUND_PLAYER_ABILITIES, SERVERBOUND_PLAYER_ACTION, SERVERBOUND_PLAYER_COMMAND,
        SERVERBOUND_PLAYER_INPUT, SERVERBOUND_PLAYER_LOADED, SERVERBOUND_PUNCH,
        SERVERBOUND_RECIPE_BOOK_CHANGE_SETTINGS, SERVERBOUND_RECIPE_BOOK_SEEN_RECIPE, SERVERBOUND_RENAME_ITEM,
        SERVERBOUND_SELECT_TRADE, SERVERBOUND_SET_BEACON, SERVERBOUND_SET_CARRIED_ITEM,
        SERVERBOUND_SET_CREATIVE_MODE_SLOT, SERVERBOUND_SIGN_UPDATE, SERVERBOUND_USE_ITEM_ON, SERVERBOUND_USE_ITEM
    );
    private static final Set<PacketType<?>> ACCOUNT_INPUT = Set.of(
        SERVERBOUND_CHAT, SERVERBOUND_CHAT_ACK, SERVERBOUND_CHAT_COMMAND, SERVERBOUND_CHAT_COMMAND_SIGNED,
        SERVERBOUND_CHAT_SESSION_UPDATE, SERVERBOUND_COMMAND_SUGGESTION, SERVERBOUND_CONFIGURATION_ACKNOWLEDGED,
        SERVERBOUND_CLIENT_INFORMATION, SERVERBOUND_CUSTOM_PAYLOAD, SERVERBOUND_KEEP_ALIVE,
        SERVERBOUND_PONG, SERVERBOUND_RESOURCE_PACK, SERVERBOUND_CUSTOM_CLICK_ACTION
    );
    private static final SuggestionProvider<CommandSourceStack> BOT_NAMES = (context, builder) ->
        suggest(context.getSource().getServer().getPlayerList().getPlayers().stream()
            .filter(CarpetFakePlayer.class::isInstance).map(ServerPlayer::getScoreboardName), builder);

    private enum Phase { ATTACHING, POSSESSED, DETACHING, CLOSED }

    private final MinecraftServer server;
    private final ServerPlayer account;
    private final CarpetFakePlayer bot;
    private final ServerGamePacketListenerImpl accountListener;
    private final CarpetFakePlayerPacketListener botListener;
    private volatile Phase phase = Phase.ATTACHING;
    private volatile long switchDeadline;

    private TisPossession(ServerPlayer account, CarpetFakePlayer bot, CarpetFakePlayerPacketListener listener) {
        this.server = account.level().getServer();
        this.account = account;
        this.bot = bot;
        this.accountListener = account.connection;
        this.botListener = listener;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(root("possession"));
        dispatcher.register(root("possess").then(argument("target", StringArgumentType.word()).suggests(BOT_NAMES)
            .executes(context -> attach(context, StringArgumentType.getString(context, "target")))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> root(String name) {
        return literal(name)
            .requires(source -> enabled(source))
            .then(literal("attach").then(argument("target", StringArgumentType.word()).suggests(BOT_NAMES)
                .executes(context -> attach(context, StringArgumentType.getString(context, "target")))))
            .then(literal("detach").executes(TisPossession::detach));
    }

    private static boolean enabled(CommandSourceStack source) {
        return CarpetCommandPermissions.canUse(source, GeneralCompatConfig.commandPossession);
    }

    public static boolean canAttach(CommandSourceStack source) {
        return enabled(source) && source.getEntity() instanceof ServerPlayer player && !player.isFakePlayer();
    }

    public static int attach(CommandContext<CommandSourceStack> context, String name) {
        CommandSourceStack source = context.getSource();
        if (!enabled(source) || !(source.getEntity() instanceof ServerPlayer account) || account.isFakePlayer()
            || !TickThread.isTickThreadFor(account) || ScarpetNativeWork.isDraining(source.getServer())) return 0;
        if (!(source.getServer().getPlayerList().getPlayerByName(name) instanceof CarpetFakePlayer bot)
            || !TickThread.isTickThreadFor(bot) || bot.level() != account.level()) {
            source.sendFailure(Component.literal("Choose a live Carpet fake player in your region."));
            return 0;
        }
        if (!(bot.connection instanceof CarpetFakePlayerPacketListener botListener)
            || botListener.possession != null || account.connection.tisPossession != null
            || !account.connection.isAcceptingMessages() || !account.connection.hasClientLoaded()
            || !account.isAlive() || !bot.isAlive() || bot.hasDisconnected() || !bot.carpetPlacementReady || bot.carpetShadow
            || bot.isPassenger() || account.isPassenger() || bot.isSpectator() || account.isSpectator()
            || source.getServer().getPlayerList().isOp(bot.nameAndId())
            || bot.hasInfiniteMaterials() && !account.hasInfiniteMaterials()) {
            source.sendFailure(Component.literal("This Carpet fake player cannot be possessed in its current state."));
            return 0;
        }
        TisPossession session = new TisPossession(account, bot, botListener);
        endActions(account);
        endActions(bot);
        account.connection.tisPossession = session;
        botListener.possession = session;
        session.beginSwitch();
        return 1;
    }

    private static int detach(CommandContext<CommandSourceStack> context) {
        if (context.getSource().getEntity() instanceof ServerPlayer account && TickThread.isTickThreadFor(account)) {
            TisPossession session = account.connection.tisPossession;
            if (session != null && session.phase == Phase.POSSESSED) {
                session.startDetach();
                return 1;
            }
        }
        context.getSource().sendFailure(Component.literal("You do not have an active possession session."));
        return 0;
    }

    private static void endActions(ServerPlayer player) {
        if (player.containerMenu != player.inventoryMenu) player.closeContainer();
        player.carpetActionPack.stopAll();
        player.stopUsingItem();
        player.setLastClientInput(Input.EMPTY);
    }

    private boolean canForward() {
        return phase == Phase.POSSESSED && canControlHere();
    }

    private boolean canControlHere() {
        return TickThread.isTickThreadFor(account) && TickThread.isTickThreadFor(bot)
            && account.level() == bot.level() && account.isAlive() && bot.isAlive() && !bot.hasDisconnected()
            && account.connection == accountListener && bot.connection == botListener
            && !bot.isChangingDimension() && !account.isChangingDimension() && !account.isSpectator() && !bot.isSpectator()
            && enabled(account.createCommandSourceStack())
            && !account.level().getServer().getPlayerList().isOp(bot.nameAndId())
            && (!bot.hasInfiniteMaterials() || account.hasInfiniteMaterials());
    }

    private void beginSwitch() {
        org.leavesmc.leaves.protocol.servux.litematics.ServuxLitematicsProtocol.discardIncompleteUpload(account);
        switchDeadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(15);
        accountListener.tisBeginPossessionSwitch();
    }

    private void startDetach() {
        phase = Phase.DETACHING;
        releaseBot();
        beginSwitch();
    }

    private void releaseBot() {
        Runnable release = () -> {
            if (botListener.possession != this) return;
            botListener.possession = null;
            if (bot.isAlive() && !bot.hasDisconnected()) endActions(bot);
        };
        if (TickThread.isTickThreadFor(bot)) release.run();
        else if (!bot.getBukkitEntity().getScheduler().execute(MinecraftInternalPlugin.INSTANCE, release,
            () -> botListener.possession = null, 1L)) botListener.possession = null;
    }

    public void tickAccount() {
        if (phase == Phase.POSSESSED && !canForward()) startDetach();
        else if ((phase == Phase.ATTACHING || phase == Phase.DETACHING) && System.nanoTime() - switchDeadline >= 0L) {
            accountListener.connection.disconnect(INTERRUPTED);
        }
    }

    public boolean tickBot() {
        if (canForward()) botListener.tisTickControlledPlayer();
        return phase != Phase.CLOSED && phase != Phase.DETACHING;
    }

    public void disconnect() {
        phase = Phase.CLOSED;
        accountListener.tisPossession = null;
        releaseBot();
    }

    public void bodyUnavailable() {
        if (account.getBukkitEntity().getScheduler().execute(MinecraftInternalPlugin.INSTANCE, () -> {
            if (phase == Phase.POSSESSED) startDetach();
            else if (phase == Phase.ATTACHING) accountListener.connection.disconnect(INTERRUPTED);
        }, null, 1L)) return;
        accountListener.connection.disconnect(INTERRUPTED);
    }

    public static boolean routeOnOwner(ServerGamePacketListenerImpl listener, Packet<?> packet) {
        return listener.tisPossession != null && !ACCOUNT_INPUT.contains(packet.type());
    }

    public boolean handleBodyPacket(Packet<?> packet) {
        if (!routeOnOwner(accountListener, packet)) return false;
        if (BODY_INPUT.contains(packet.type()) && canForward()) handleGamePacket(packet, botListener);
        return true;
    }

    @SuppressWarnings("unchecked")
    private static void handleGamePacket(Packet<?> packet, ServerGamePacketListenerImpl listener) {
        ((Packet<ServerGamePacketListener>) packet).handle(listener);
    }

    public boolean allowAccountOutput(Packet<?> packet) {
        if (packet instanceof ClientboundKeepAlivePacket) return true;
        return phase == Phase.POSSESSED && (packet instanceof ClientboundPlayerChatPacket
            || packet instanceof ClientboundSystemChatPacket || packet instanceof ClientboundDisguisedChatPacket
            || packet instanceof ClientboundDeleteChatPacket || packet instanceof ClientboundCommandsPacket
            || packet instanceof ClientboundCommandSuggestionsPacket || packet instanceof ClientboundPlayerInfoUpdatePacket
            || packet instanceof ClientboundPlayerInfoRemovePacket || packet instanceof ClientboundTabListPacket
            || packet instanceof ClientboundDisconnectPacket || packet instanceof ClientboundCustomPayloadPacket);
    }

    public void sendBodyPacket(Packet<?> packet, @Nullable ChannelFutureListener completion) {
        if (phase == Phase.POSSESSED && accountListener.isAcceptingMessages() && !packet.isTerminal()
            && !(packet instanceof ClientboundKeepAlivePacket) && !allowAccountOutput(packet)) {
            accountListener.connection.send(packet, completion, true);
        }
    }

    public static boolean hideEntity(Entity entity, ServerPlayer viewer) {
        if (!(viewer.connection instanceof CarpetFakePlayerPacketListener listener)) return false;
        TisPossession session = listener.possession;
        return session != null && session.phase == Phase.POSSESSED
            && (entity == session.account || !session.account.getBukkitEntity().canSee(entity.getBukkitEntity()));
    }

    public ServerConfigurationPacketListenerImpl configuration(Connection connection, CommonListenerCookie cookie) {
        return new Reconfiguration(connection, cookie);
    }

    public final class Reconfiguration extends ServerConfigurationPacketListenerImpl {
        private boolean finishScheduled;

        Reconfiguration(Connection connection, CommonListenerCookie cookie) {
            super(TisPossession.this.server, connection, cookie);
            this.switchToMain = account;
        }

        @Override
        public void returnToWorld() {
            this.send(ClientboundFinishConfigurationPacket.INSTANCE);
        }

        @Override
        public void handleConfigurationFinished(ServerboundFinishConfigurationPacket packet) {
            if (finishScheduled) return;
            finishScheduled = true;
            if (!account.getBukkitEntity().getScheduler().execute(MinecraftInternalPlugin.INSTANCE, this::finishOnOwner,
                () -> this.connection.disconnect(INTERRUPTED), 1L)) this.connection.disconnect(INTERRUPTED);
        }

        private void finishOnOwner() {
            if (!this.connection.isConnected() || accountListener.tisPossession != TisPossession.this) return;
            var codec = RegistryFriendlyByteBuf.decorator(this.server.registryAccess());
            this.connection.setupOutboundProtocol(GameProtocols.CLIENTBOUND_TEMPLATE.bind(codec));
            ServerPlayer body = account;
            if (phase == Phase.ATTACHING && canControlHere() && botListener.possession == TisPossession.this) {
                phase = Phase.POSSESSED;
                body = bot;
            } else {
                TisPossession.this.disconnect();
            }
            accountListener.tisFinishPossessionSwitch();
            this.connection.setupInboundProtocol(GameProtocols.SERVERBOUND_TEMPLATE.bind(codec, accountListener), accountListener);
            this.server.getPlayerList().tisResyncPossession(account, body);
            account.getBukkitEntity().sendSupportedChannels();
            org.leavesmc.leaves.protocol.core.LeavesProtocolManager.sendPlayChannels(account);
            account.sendSystemMessage(Component.literal(body == account ? "Returned to your player." : "Possessing " + bot.getScoreboardName() + "."));
        }

        @Override
        public void tick() {
            keepConnectionAlive();
            tickAccount();
        }

        @Override
        public void onDisconnect(DisconnectionDetails details) {
            accountListener.onDisconnect(details);
        }
    }
}
