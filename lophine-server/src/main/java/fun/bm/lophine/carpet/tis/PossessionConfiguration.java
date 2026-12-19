// SPDX-License-Identifier: LGPL-3.0-or-later
// Adapted from Carpet TIS Addition, copyright 2026 Fallen_Breath and contributors.
package fun.bm.lophine.carpet.tis;

import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.ServerboundClientInformationPacket;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.network.protocol.configuration.ClientboundFinishConfigurationPacket;
import net.minecraft.network.protocol.configuration.ConfigurationProtocols;
import net.minecraft.network.protocol.configuration.ServerboundAcceptCodeOfConductPacket;
import net.minecraft.network.protocol.configuration.ServerboundFinishConfigurationPacket;
import net.minecraft.network.protocol.configuration.ServerboundSelectKnownPacks;
import net.minecraft.network.protocol.cookie.ServerboundCookieResponsePacket;
import net.minecraft.network.protocol.game.ClientboundStartConfigurationPacket;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/**
 * A short configuration exchange resets the vanilla LocalPlayer. No second login, spawn task,
 * ownership transfer or world removal takes place. Only protocol changes run on the channel.
 */
public final class PossessionConfiguration extends ServerConfigurationPacketListenerImpl {
    private final TisPossession session;
    private final ServerGamePacketListenerImpl game;

    PossessionConfiguration(MinecraftServer server, TisPossession session, ServerGamePacketListenerImpl game) {
        super(server, game.connection, game.tisCookie());
        this.game = game;
        this.session = session;
        this.switchToMain = game.player; // Folia continues ticking this connection on the account region.
    }

    void start() {
        // Queue behind any pending anti-xray work. Change the codec in the same event-loop task as the terminal packet.
        connection.sendPacketAndScheduleNettyTask(ClientboundStartConfigurationPacket.INSTANCE, true,
                () -> connection.setupOutboundProtocol(ConfigurationProtocols.CLIENTBOUND));
    }

    void acknowledged() {
        connection.setupInboundProtocol(ConfigurationProtocols.SERVERBOUND, this);
        connection.sendPacketAndScheduleNettyTask(ClientboundFinishConfigurationPacket.INSTANCE, true,
                () -> connection.setupOutboundProtocol(GameProtocols.CLIENTBOUND_TEMPLATE.bind(
                        RegistryFriendlyByteBuf.decorator(server.registryAccess()))));
    }

    @Override
    public void handleConfigurationFinished(ServerboundFinishConfigurationPacket packet) {
        connection.setupInboundProtocol(GameProtocols.SERVERBOUND_TEMPLATE.bind(
                RegistryFriendlyByteBuf.decorator(server.registryAccess()), game), game);
        session.configured(this);
    }

    @Override
    public void tick() {
        game.tick();
    }

    @Override
    public void onDisconnect(DisconnectionDetails details) {
        game.onDisconnect(details);
    }

    @Override
    public void disconnect(DisconnectionDetails details) {
        game.disconnect(details);
    }

    @Override
    public void disconnectAsync(DisconnectionDetails details) {
        game.disconnectAsync(details);
    }

    @Override
    public void handleKeepAlive(ServerboundKeepAlivePacket packet) {
        game.handleKeepAlive(packet);
    }

    @Override
    public void handlePong(ServerboundPongPacket packet) {
        game.handlePong(packet);
    }

    @Override
    public void handleCookieResponse(ServerboundCookieResponsePacket packet) {
        game.handleCookieResponse(packet);
    }

    @Override
    public void handleResourcePackResponse(ServerboundResourcePackPacket packet) {
        game.handleResourcePackResponse(packet);
    }

    @Override
    public void handleClientInformation(ServerboundClientInformationPacket packet) {
        game.handleClientInformation(packet);
    }

    @Override
    public void handleCustomPayload(ServerboundCustomPayloadPacket packet) {
        // The existing game listener retains plugin registrations. Never replay a partial upload.
    }

    @Override
    public void handleCustomClickAction(ServerboundCustomClickActionPacket packet) {
        // No dialogs are open during this exchange.
    }

    @Override
    public void handleSelectKnownPacks(ServerboundSelectKnownPacks packet) {
        throw new IllegalStateException("Unexpected pack selection during possession");
    }

    @Override
    public void handleAcceptCodeOfConduct(ServerboundAcceptCodeOfConductPacket packet) {
        throw new IllegalStateException("Unexpected code of conduct during possession");
    }
}
