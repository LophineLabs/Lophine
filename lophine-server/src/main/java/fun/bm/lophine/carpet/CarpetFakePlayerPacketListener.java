/*
 * This file is part of Lophine.
 * Portions derived from Leaves (https://github.com/LeavesMC/Leaves).
 * This file is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This file is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this file. If not, see <https://www.gnu.org/licenses/>.
 */

package fun.bm.lophine.carpet;

import fun.bm.lophine.carpet.tis.TisPossession;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.leavesmc.leaves.plugin.MinecraftInternalPlugin;

public class CarpetFakePlayerPacketListener extends ServerGamePacketListenerImpl {

    public CarpetFakePlayerPacketListener(MinecraftServer server, CarpetFakePlayer bot) {
        this(server, bot, new FakePlayerConnection());
    }

    private CarpetFakePlayerPacketListener(MinecraftServer server, CarpetFakePlayer bot, FakePlayerConnection connection) {
        super(server, connection, bot, CommonListenerCookie.createInitial(bot.gameProfile, false));
        connection.bind(this);
    }

    @Override
    public void send(@NotNull Packet<?> packet, @Nullable ChannelFutureListener listener) {
        if (this.connection.tisPossession != null) this.connection.send(packet, listener);
    }

    @Override
    public void sendPlayerChatMessage(PlayerChatMessage message, ChatType.Bound chatType) {
        // Synthetic connections never acknowledge signed chat. Possession uses the account's listener for chat.
    }

    @Override
    public void disconnect(@NotNull DisconnectionDetails disconnectionInfo) {
        CarpetFakePlayer fake = (CarpetFakePlayer) this.player;
        Runnable remove = () -> {
            if (fake.hasDisconnected()) return;
            var cause = disconnectionInfo.disconnectionReason().flatMap(io.papermc.paper.connection.DisconnectionReason::game)
                    .orElse(org.bukkit.event.player.PlayerKickEvent.Cause.UNKNOWN);
            var leave = disconnectionInfo.quitMessage().map(io.papermc.paper.adventure.PaperAdventure::asAdventure)
                    .orElseGet(() -> net.kyori.adventure.text.Component.translatable("multiplayer.player.left",
                            net.kyori.adventure.text.format.NamedTextColor.YELLOW, fake.getBukkitEntity().displayName()));
            var event = new org.bukkit.event.player.PlayerKickEvent(fake.getBukkitEntity(),
                    io.papermc.paper.adventure.PaperAdventure.asAdventure(disconnectionInfo.reason()), leave, cause);
            if (this.server.isRunning() && !event.callEvent()) return;
            fake.quitReason = org.bukkit.event.player.PlayerQuitEvent.QuitReason.KICKED;
            this.server.getCarpetFakePlayers().removeAsync(fake, CarpetFakePlayerManager.RemoveReason.KICK, null, true, false, event.leaveMessage());
        };
        if (ca.spottedleaf.moonrise.common.util.TickThread.isTickThreadFor(fake)) remove.run();
        else fake.getBukkitEntity().getScheduler().execute(MinecraftInternalPlugin.INSTANCE, remove, null, 1L);
    }

    @Override
    public boolean isAcceptingMessages() {
        return !this.player.hasDisconnected();
    }

    @Override
    public void tick() {
        if (TisPossession.controlled(this.player)) super.tick();
        else ((CarpetFakePlayer) this.player).networkTick();
    }

    @Override
    public boolean hasClientLoaded() {
        return !TisPossession.controlled(this.player) || super.hasClientLoaded();
    }

    public static class FakePlayerConnection extends Connection {

        public FakePlayerConnection() {
            super(PacketFlow.SERVERBOUND);
            CarpetSyntheticPlayerChannel.bind(this);
        }

        private void bind(CarpetFakePlayerPacketListener listener) {
            this.packetListener = listener;
        }

        @Override
        public void tick() {
            if (this.isConnected() && this.packetListener instanceof CarpetFakePlayerPacketListener listener)
                listener.tick();
        }

        @Override
        public void flushChannel() {
        }

        @Override
        public boolean isConnected() {
            return this.packetListener instanceof CarpetFakePlayerPacketListener listener && !listener.player.hasDisconnected();
        }

        @Override
        public void disconnect(@NotNull DisconnectionDetails details) {
            if (this.packetListener instanceof CarpetFakePlayerPacketListener listener) listener.disconnect(details);
        }

        @Override
        public boolean isConnecting() {
            return false;
        }

        @Override
        public boolean isMemoryConnection() {
            return false;
        }

        @Override
        public void send(@NotNull Packet<?> packet, @javax.annotation.Nullable ChannelFutureListener channelFutureListener, boolean flag) {
            var session = this.tisPossession;
            if (session != null) session.send(this, packet, channelFutureListener, flag);
        }
    }
}
