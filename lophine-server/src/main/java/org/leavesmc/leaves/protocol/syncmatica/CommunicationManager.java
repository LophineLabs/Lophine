/*
 * This file is part of Leaves (https://github.com/LeavesMC/Leaves)
 *
 * Leaves is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Leaves is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Leaves. If not, see <https://www.gnu.org/licenses/>.
 */

package org.leavesmc.leaves.protocol.syncmatica;

import com.mojang.authlib.GameProfile;
import fun.bm.lophine.config.modules.function.protocol.SyncmaticaProtocolConfig;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.leavesmc.leaves.protocol.core.LeavesProtocol;
import org.leavesmc.leaves.protocol.core.ProtocolHandler;
import org.leavesmc.leaves.protocol.syncmatica.exchange.*;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static fun.bm.lophine.LophineLogger.LOGGER;

@LeavesProtocol.Register(namespace = "syncmatica")
public class CommunicationManager implements LeavesProtocol {

    protected static final Collection<ExchangeTarget> broadcastTargets = ConcurrentHashMap.newKeySet();
    protected static final Map<UUID, Boolean> downloadState = new ConcurrentHashMap<>();
    protected static final Map<UUID, Exchange> modifyState = new ConcurrentHashMap<>();
    protected static final Rotation[] rotOrdinals = Rotation.values();
    protected static final Mirror[] mirOrdinals = Mirror.values();
    private static final int MAX_SUB_REGION_MODIFICATIONS = 4096;
    private static final Object DOWNLOAD_LOCK = new Object();
    private static final Map<UUID, List<ServerPlacement>> downloadingFile = new ConcurrentHashMap<>();
    private static final Map<ExchangeTarget, ServerPlayer> playerMap = new ConcurrentHashMap<>();

    public CommunicationManager() {
    }

    @Nullable
    public static GameProfile getGameProfile(final ExchangeTarget exchangeTarget) {
        final ServerPlayer player = playerMap.get(exchangeTarget);
        return player == null ? null : player.getGameProfile();
    }

    @ProtocolHandler.PlayerJoin
    public static void onPlayerJoin(ServerPlayer player) {
        final ExchangeTarget newPlayer = player.connection.exchangeTarget;
        final VersionHandshakeServer hi = new VersionHandshakeServer(newPlayer);
        playerMap.put(newPlayer, player);
        final GameProfile profile = player.getGameProfile();
        SyncmaticaProtocol.getPlayerIdentifierProvider().updateName(profile.id(), profile.name());
        startExchangeUnchecked(hi);
    }

    @ProtocolHandler.PlayerLeave
    public static void onPlayerLeave(ServerPlayer player) {
        final ExchangeTarget oldPlayer = player.connection.exchangeTarget;
        broadcastTargets.remove(oldPlayer);
        final Collection<Exchange> potentialMessageTarget = oldPlayer.getExchanges();
        if (potentialMessageTarget != null) {
            for (final Exchange target : potentialMessageTarget) {
                target.close(false);
                notifyClose(target);
            }
        }
        playerMap.remove(oldPlayer);
    }

    @ProtocolHandler.PayloadReceiver(payload = SyncmaticaPayload.class)
    public static void onPacketGet(ServerPlayer player, SyncmaticaPayload payload) {
        try {
            onPacket(player.connection.exchangeTarget, payload.packetType(), payload.data());
        } catch (IllegalArgumentException | IndexOutOfBoundsException exception) {
            LOGGER.warn("Rejected malformed Syncmatica packet {} from {}", payload.packetType(), player.getScoreboardName(), exception);
        }
    }

    public static void onPacket(final @NotNull ExchangeTarget source, final Identifier id, final FriendlyByteBuf packetBuf) {
        Exchange handler = null;
        final Collection<Exchange> potentialMessageTarget = source.getExchanges();
        if (potentialMessageTarget != null) {
            for (final Exchange target : potentialMessageTarget) {
                if (target.checkPacket(id, packetBuf)) {
                    target.handle(id, packetBuf);
                    handler = target;
                    break;
                }
            }
        }
        if (handler == null) {
            handle(source, id, packetBuf);
        } else if (handler.isFinished()) {
            notifyClose(handler);
        }
    }

    protected static void handle(ExchangeTarget source, @NotNull Identifier id, FriendlyByteBuf packetBuf) {
        if (id.equals(PacketType.REQUEST_LITEMATIC.identifier)) {
            final UUID syncmaticaId = packetBuf.readUUID();
            final ServerPlacement placement = SyncmaticaProtocol.getSyncmaticManager().getPlacement(syncmaticaId);
            if (placement == null) {
                return;
            }
            final File toUpload = SyncmaticaProtocol.getFileStorage().getLocalLitematic(placement);
            final UploadExchange upload;
            try {
                upload = new UploadExchange(placement, toUpload, source);
            } catch (final FileNotFoundException e) {
                e.printStackTrace();
                return;
            }
            startExchange(upload);
            return;
        }
        if (id.equals(PacketType.REGISTER_METADATA.identifier)) {
            final ServerPlacement placement = receiveMetaData(packetBuf, source);
            if (SyncmaticaProtocol.getSyncmaticManager().getPlacement(placement.getId()) != null) {
                cancelShare(source, placement);
                return;
            }

            final GameProfile profile = getGameProfile(source);
            if (profile == null) {
                return;
            }
            final PlayerIdentifier playerIdentifier = SyncmaticaProtocol.getPlayerIdentifierProvider().createOrGet(profile);
            if (!placement.getOwner().equals(playerIdentifier)) {
                placement.setOwner(playerIdentifier);
                placement.setLastModifiedBy(playerIdentifier);
            }

            synchronized (DOWNLOAD_LOCK) {
                final LocalLitematicState localState = SyncmaticaProtocol.getFileStorage().getLocalState(placement);
                if (!localState.isLocalFileReady()) {
                    if (localState == LocalLitematicState.DOWNLOADING_LITEMATIC) {
                        downloadingFile.computeIfAbsent(placement.getHash(), key -> new ArrayList<>()).add(placement);
                        return;
                    }
                    try {
                        download(placement, source);
                    } catch (final Exception e) {
                        e.printStackTrace();
                    }
                    return;
                }
            }

            addPlacement(source, placement);
            return;
        }
        if (id.equals(PacketType.REMOVE_SYNCMATIC.identifier)) {
            final UUID placementId = packetBuf.readUUID();
            final ServerPlacement placement = SyncmaticaProtocol.getSyncmaticManager().getPlacement(placementId);
            if (placement != null) {
                final GameProfile profile = getGameProfile(source);
                if (profile == null || !profile.id().equals(placement.getOwner().uuid)) {
                    return;
                }

                final Exchange modifier = getModifier(placement);
                if (modifier != null) {
                    modifier.close(true);
                    notifyClose(modifier);
                }
                SyncmaticaProtocol.getSyncmaticManager().removePlacement(placement);
                for (final ExchangeTarget client : broadcastTargets) {
                    final FriendlyByteBuf newPacketBuf = new FriendlyByteBuf(Unpooled.buffer());
                    newPacketBuf.writeUUID(placement.getId());
                    client.sendPacket(PacketType.REMOVE_SYNCMATIC.identifier, newPacketBuf);
                }
            }
        }
        if (id.equals(PacketType.MODIFY_REQUEST.identifier)) {
            final UUID placementId = packetBuf.readUUID();
            final ModifyExchangeServer modifier = new ModifyExchangeServer(placementId, source);
            if (modifier.getPlacement() == null) {
                LOGGER.warn("Could not find placement for modify request {}", placementId);
                return;
            }
            startExchange(modifier);
        }
    }

    protected static void handleExchange(Exchange exchange) {
        if (exchange instanceof DownloadExchange) {
            final ServerPlacement p = ((DownloadExchange) exchange).getPlacement();
            final List<ServerPlacement> queued;
            synchronized (DOWNLOAD_LOCK) {
                setDownloadState(p, false);
                queued = downloadingFile.remove(p.getHash());
            }

            if (exchange.isSuccessful()) {
                addPlacement(exchange.getPartner(), p);
                if (queued != null) {
                    for (final ServerPlacement placement : queued) {
                        addPlacement(exchange.getPartner(), placement);
                    }
                }
            } else {
                cancelShare(exchange.getPartner(), p);
                if (queued != null) {
                    for (final ServerPlacement placement : queued) {
                        cancelShare(exchange.getPartner(), placement);
                    }
                }
            }
            return;
        }
        if (exchange instanceof VersionHandshakeServer && exchange.isSuccessful()) {
            if (playerMap.containsKey(exchange.getPartner())) {
                broadcastTargets.add(exchange.getPartner());
            }
        }
        if (exchange instanceof ModifyExchangeServer && exchange.isSuccessful()) {
            final ServerPlacement placement = ((ModifyExchangeServer) exchange).getPlacement();
            for (final ExchangeTarget client : broadcastTargets) {
                final FeatureSet featureSet = client.getFeatureSet();
                if (featureSet == null) {
                    continue;
                }
                if (featureSet.hasFeature(Feature.MODIFY)) {
                    final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
                    buf.writeUUID(placement.getId());
                    putPositionData(placement, buf, client);
                    if (featureSet.hasFeature(Feature.CORE_EX)) {
                        buf.writeUUID(placement.getLastModifiedBy().uuid);
                        buf.writeUtf(placement.getLastModifiedBy().getName());
                    }
                    client.sendPacket(PacketType.MODIFY.identifier, buf);
                } else {
                    final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
                    buf.writeUUID(placement.getId());
                    client.sendPacket(PacketType.REMOVE_SYNCMATIC.identifier, buf);
                    sendMetaData(placement, client);
                }
            }
        }
    }

    private static void addPlacement(final ExchangeTarget t, final @NotNull ServerPlacement placement) {
        if (!SyncmaticaProtocol.getSyncmaticManager().addPlacementIfAbsent(placement)) {
            cancelShare(t, placement);
            return;
        }
        for (final ExchangeTarget target : broadcastTargets) {
            if (target.getFeatureSet() != null) {
                sendMetaData(placement, target);
            }
        }
    }

    private static void cancelShare(final @NotNull ExchangeTarget source, final @NotNull ServerPlacement placement) {
        final FriendlyByteBuf FriendlyByteBuf = new FriendlyByteBuf(Unpooled.buffer());
        FriendlyByteBuf.writeUUID(placement.getId());
        source.sendPacket(PacketType.CANCEL_SHARE.identifier, FriendlyByteBuf);
    }

    public static void sendMetaData(final ServerPlacement metaData, final ExchangeTarget target) {
        final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        putMetaData(metaData, buf, target);
        target.sendPacket(PacketType.REGISTER_METADATA.identifier, buf);
    }

    public static void putMetaData(final @NotNull ServerPlacement metaData, final @NotNull FriendlyByteBuf buf, final @NotNull ExchangeTarget exchangeTarget) {
        final FeatureSet featureSet = requireFeatureSet(exchangeTarget);
        buf.writeUUID(metaData.getId());

        String fileName = metaData.getName();
        if (featureSet.hasFeature(Feature.DISPLAY_NAME)) {
            fileName += ".litematic";
        }
        buf.writeUtf(SyncmaticaProtocol.sanitizeFileName(fileName));
        buf.writeUUID(metaData.getHash());

        if (featureSet.hasFeature(Feature.DISPLAY_NAME)) {
            buf.writeUtf(metaData.getDisplayName(), 32767);
        }

        if (featureSet.hasFeature(Feature.CORE_EX)) {
            final PlayerIdentifier owner = metaData.getOwner();
            final PlayerIdentifier lastModifiedBy = metaData.getLastModifiedBy();
            buf.writeUUID(owner.uuid);
            buf.writeUtf(owner.getName());
            buf.writeUUID(lastModifiedBy.uuid);
            buf.writeUtf(lastModifiedBy.getName());
        }

        if (featureSet.hasFeature(Feature.VERSION)) {
            buf.writeVarInt(metaData.getLitematicVersion());
            buf.writeVarInt(metaData.getDataVersion());
        }

        putPositionData(metaData, buf, exchangeTarget);
    }

    public static void putPositionData(final @NotNull ServerPlacement metaData, final @NotNull FriendlyByteBuf buf, final @NotNull ExchangeTarget exchangeTarget) {
        final FeatureSet featureSet = requireFeatureSet(exchangeTarget);
        final ServerPosition origin = metaData.getOrigin();
        buf.writeBlockPos(origin.getBlockPosition());
        buf.writeUtf(origin.getDimensionId());
        buf.writeInt(metaData.getRotation().ordinal());
        buf.writeInt(metaData.getMirror().ordinal());

        if (featureSet.hasFeature(Feature.CORE_EX)) {
            final Map<String, SubRegionPlacementModification> modificationData = metaData.getSubRegionData().getModificationData();
            if (modificationData == null) {
                buf.writeInt(0);
                return;
            }

            final Collection<SubRegionPlacementModification> regionData = modificationData.values();
            buf.writeInt(regionData.size());

            for (final SubRegionPlacementModification subPlacement : regionData) {
                buf.writeUtf(subPlacement.name);
                buf.writeBlockPos(subPlacement.position);
                buf.writeInt(subPlacement.rotation.ordinal());
                buf.writeInt(subPlacement.mirror.ordinal());
            }
        }
    }

    public static ServerPlacement receiveMetaData(final @NotNull FriendlyByteBuf buf, final @NotNull ExchangeTarget exchangeTarget) {
        final FeatureSet featureSet = requireFeatureSet(exchangeTarget);
        final UUID id = buf.readUUID();

        final String fileName = SyncmaticaProtocol.sanitizeFileName(buf.readUtf(32767));
        final UUID hash = buf.readUUID();

        final String displayName = featureSet.hasFeature(Feature.DISPLAY_NAME)
                ? buf.readUtf(32767)
                : null;

        PlayerIdentifier owner = PlayerIdentifier.MISSING_PLAYER;
        PlayerIdentifier lastModifiedBy = PlayerIdentifier.MISSING_PLAYER;

        if (featureSet.hasFeature(Feature.CORE_EX)) {
            final PlayerIdentifierProvider provider = SyncmaticaProtocol.getPlayerIdentifierProvider();
            owner = provider.createOrGet(buf.readUUID(), buf.readUtf(32767));
            lastModifiedBy = provider.createOrGet(buf.readUUID(), buf.readUtf(32767));
        }

        int litematicVersion = -1;
        int dataVersion = -1;
        if (featureSet.hasFeature(Feature.VERSION)) {
            litematicVersion = readSchematicVersion(buf, "litematic version");
            dataVersion = readSchematicVersion(buf, "data version");
        }

        final ServerPlacement placement = new ServerPlacement(
                id, fileName, displayName, hash, owner, litematicVersion, dataVersion
        );
        placement.setLastModifiedBy(lastModifiedBy);

        receivePositionData(placement, buf, exchangeTarget);

        return placement;
    }

    public static void receivePositionData(final @NotNull ServerPlacement placement, final @NotNull FriendlyByteBuf buf, final @NotNull ExchangeTarget exchangeTarget) {
        final FeatureSet featureSet = requireFeatureSet(exchangeTarget);
        final BlockPos pos = buf.readBlockPos();
        final String dimensionId = buf.readUtf(32767);
        final Rotation rot = readOrdinal(rotOrdinals, buf.readInt(), "rotation");
        final Mirror mir = readOrdinal(mirOrdinals, buf.readInt(), "mirror");
        placement.move(dimensionId, pos, rot, mir);

        if (featureSet.hasFeature(Feature.CORE_EX)) {
            final SubRegionData subRegionData = placement.getSubRegionData();
            subRegionData.reset();
            final int limit = buf.readInt();
            if (limit < 0 || limit > MAX_SUB_REGION_MODIFICATIONS) {
                throw new IllegalArgumentException("Invalid sub-region modification count: " + limit);
            }
            for (int i = 0; i < limit; i++) {
                subRegionData.modify(buf.readUtf(32767), buf.readBlockPos(), readOrdinal(rotOrdinals, buf.readInt(), "sub-region rotation"), readOrdinal(mirOrdinals, buf.readInt(), "sub-region mirror"));
            }
        }
    }

    private static @NotNull FeatureSet requireFeatureSet(final @NotNull ExchangeTarget exchangeTarget) {
        final FeatureSet featureSet = exchangeTarget.getFeatureSet();
        if (featureSet == null) {
            throw new IllegalArgumentException("Syncmatica feature set is not initialized");
        }
        return featureSet;
    }

    private static <T> T readOrdinal(T[] values, int ordinal, String name) {
        if (ordinal < 0 || ordinal >= values.length) {
            throw new IllegalArgumentException("Invalid " + name + " ordinal: " + ordinal);
        }
        return values[ordinal];
    }

    private static int readSchematicVersion(final FriendlyByteBuf buf, final String name) {
        final int version = buf.readVarInt();
        if (version < -1 || version > 1_000_000) {
            throw new IllegalArgumentException("Invalid " + name + ": " + version);
        }
        return version;
    }

    public static void download(final ServerPlacement syncmatic, final ExchangeTarget source) throws NoSuchAlgorithmException, IOException {
        if (!SyncmaticaProtocol.getFileStorage().getLocalState(syncmatic).isReadyForDownload()) {
            throw new IllegalArgumentException(syncmatic.toString() + " is not ready for download local state is: " + SyncmaticaProtocol.getFileStorage().getLocalState(syncmatic).toString());
        }
        final File toDownload = SyncmaticaProtocol.getFileStorage().createLocalLitematic(syncmatic);
        final Exchange downloadExchange = new DownloadExchange(syncmatic, toDownload, source);
        setDownloadState(syncmatic, true);
        try {
            startExchange(downloadExchange);
        } catch (final RuntimeException e) {
            downloadExchange.close(false);
            synchronized (DOWNLOAD_LOCK) {
                setDownloadState(syncmatic, false);
                final List<ServerPlacement> queued = downloadingFile.remove(syncmatic.getHash());
                if (queued != null) {
                    for (final ServerPlacement placement : queued) {
                        cancelShare(source, placement);
                    }
                }
            }
            throw e;
        }
    }

    public static void setDownloadState(final @NotNull ServerPlacement syncmatic, final boolean b) {
        if (b) {
            downloadState.put(syncmatic.getHash(), Boolean.TRUE);
        } else {
            downloadState.remove(syncmatic.getHash());
        }
    }

    public static boolean getDownloadState(final @NotNull ServerPlacement syncmatic) {
        return downloadState.getOrDefault(syncmatic.getHash(), false);
    }

    public static boolean tryAcquireModifier(final @NotNull ServerPlacement syncmatic, final @NotNull Exchange exchange) {
        return modifyState.putIfAbsent(syncmatic.getHash(), exchange) == null;
    }

    public static void releaseModifier(final @NotNull ServerPlacement syncmatic, final @NotNull Exchange exchange) {
        modifyState.remove(syncmatic.getHash(), exchange);
    }

    public static void setModifier(final @NotNull ServerPlacement syncmatic, final @Nullable Exchange exchange) {
        if (exchange == null) {
            modifyState.remove(syncmatic.getHash());
        } else {
            modifyState.put(syncmatic.getHash(), exchange);
        }
    }

    public static Exchange getModifier(final @NotNull ServerPlacement syncmatic) {
        return modifyState.get(syncmatic.getHash());
    }

    public static void startExchange(final @NotNull Exchange newExchange) {
        if (!broadcastTargets.contains(newExchange.getPartner())) {
            throw new IllegalArgumentException(newExchange.getPartner().toString() + " is not a valid ExchangeTarget");
        }
        startExchangeUnchecked(newExchange);
    }

    protected static void startExchangeUnchecked(final @NotNull Exchange newExchange) {
        newExchange.getPartner().getExchanges().add(newExchange);
        newExchange.init();
        if (newExchange.isFinished()) {
            notifyClose(newExchange);
        }
    }

    public static void notifyClose(final @NotNull Exchange e) {
        if (e.getPartner().getExchanges().remove(e)) {
            handleExchange(e);
        }
    }

    public void sendMessage(final @NotNull ExchangeTarget client, final MessageType type, final String identifier) {
        final FeatureSet featureSet = client.getFeatureSet();
        if (featureSet != null && featureSet.hasFeature(Feature.MESSAGE)) {
            final FriendlyByteBuf newPacketBuf = new FriendlyByteBuf(Unpooled.buffer());
            newPacketBuf.writeUtf(type.toString());
            newPacketBuf.writeUtf(identifier);
            client.sendPacket(PacketType.MESSAGE.identifier, newPacketBuf);
        } else {
            final ServerPlayer player = playerMap.get(client);
            if (player != null) {
                player.sendSystemMessage(Component.literal("Syncmatica " + type.toString() + " " + identifier));
            }
        }
    }

    @Override
    public boolean isActive() {
        return SyncmaticaProtocolConfig.enabled;
    }
}
