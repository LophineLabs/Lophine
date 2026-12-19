// SPDX-License-Identifier: LGPL-3.0-or-later
// Adapted from Carpet TIS Addition, copyright 2026 Fallen_Breath and contributors.
package fun.bm.lophine.carpet.tis;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.chat.RemoteChatSession;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.*;
import net.minecraft.network.protocol.cookie.ClientboundCookieRequestPacket;
import net.minecraft.network.protocol.cookie.ServerboundCookieResponsePacket;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Entry;
import net.minecraft.network.protocol.ping.ClientboundPongResponsePacket;
import net.minecraft.network.protocol.ping.ServerboundPingRequestPacket;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityTypes;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Per-client mappings. No entity or shared broadcast packet is modified. */
final class PossessionPackets {
    private final UUID account;
    private final UUID body;
    private final UUID alias;
    private final Set<UUID> visible = new HashSet<>();
    private RemoteChatSession.Data chat;

    PossessionPackets(UUID account, UUID body) {
        this.account = account;
        this.body = body;
        UUID replacement;
        do {
            UUID random = UUID.randomUUID();
            long high = 0x5449534100000000L | (random.getMostSignificantBits() & 0xffffffffL);
            UUID candidate = new UUID(high, random.getLeastSignificantBits());
            // Preserve the default skin and waypoint color derived from the UUID hash.
            replacement = new UUID(high, candidate.getLeastSignificantBits()
                    ^ Integer.toUnsignedLong(candidate.hashCode() ^ account.hashCode()));
        } while (replacement.equals(body) || replacement.equals(account));
        alias = replacement;
    }

    boolean isVisible(UUID id) {
        return visible.contains(id);
    }

    UUID toClient(UUID id) {
        return id.equals(body) ? account : id.equals(account) ? alias : id;
    }

    UUID toServer(UUID id) {
        return id.equals(alias) ? account : id.equals(account) ? body : id;
    }

    static boolean common(Packet<?> packet) {
        return packet instanceof ClientboundDisconnectPacket || packet instanceof ClientboundKeepAlivePacket
                || packet instanceof ClientboundPingPacket || packet instanceof ClientboundResourcePackPushPacket
                || packet instanceof ClientboundResourcePackPopPacket || packet instanceof ClientboundCookieRequestPacket
                || packet instanceof ClientboundStoreCookiePacket;
    }

    static boolean notification(Packet<?> packet) {
        return packet instanceof ClientboundSystemChatPacket system && !system.overlay()
                || packet instanceof ClientboundDisguisedChatPacket || packet instanceof ClientboundPlayerChatPacket
                || packet instanceof ClientboundLowDiskSpaceWarningPacket || packet instanceof ClientboundTabListPacket;
    }

    static boolean playerList(Packet<?> packet) {
        return packet instanceof ClientboundPlayerInfoUpdatePacket || packet instanceof ClientboundPlayerInfoRemovePacket;
    }

    static boolean forAccount(Packet<?> packet) {
        return common(packet) || notification(packet) || playerList(packet)
                || packet instanceof ClientboundCommandsPacket || packet instanceof ClientboundCommandSuggestionsPacket
                || packet instanceof ClientboundDeleteChatPacket || packet instanceof ClientboundCustomChatCompletionsPacket
                || packet instanceof ClientboundPongResponsePacket || packet instanceof ClientboundCustomPayloadPacket
                || packet instanceof ClientboundDebugSamplePacket || packet instanceof ClientboundGameRuleValuesPacket
                || packet instanceof ClientboundServerLinksPacket || packet instanceof ClientboundServerDataPacket;
    }

    static boolean accountInput(Packet<?> packet) {
        return packet instanceof ServerboundChatPacket || packet instanceof ServerboundChatCommandPacket
                || packet instanceof ServerboundChatCommandSignedPacket || packet instanceof ServerboundChatAckPacket
                || packet instanceof ServerboundChatSessionUpdatePacket || packet instanceof ServerboundCommandSuggestionPacket
                || packet instanceof ServerboundCustomClickActionPacket || packet instanceof ServerboundCustomPayloadPacket
                || packet instanceof ServerboundClientInformationPacket || packet instanceof ServerboundKeepAlivePacket
                || packet instanceof ServerboundResourcePackPacket || packet instanceof ServerboundPongPacket
                || packet instanceof ServerboundCookieResponsePacket || packet instanceof ServerboundPingRequestPacket
                || packet instanceof ServerboundChangeDifficultyPacket || packet instanceof ServerboundLockDifficultyPacket
                || packet instanceof ServerboundSetGameRulePacket || packet instanceof ServerboundDebugSubscriptionRequestPacket
                || packet instanceof ServerboundChangeGameModePacket || packet instanceof ServerboundConfigurationAcknowledgedPacket
                || packet instanceof ServerboundClientCommandPacket command
                && command.getAction() == ServerboundClientCommandPacket.Action.REQUEST_GAMERULE_VALUES;
    }

    // Explicit list so a new command, privileged editor or plugin channel never runs with the fake profile by default.
    static boolean bodyInput(Packet<?> packet) {
        return packet instanceof ServerboundMovePlayerPacket || packet instanceof ServerboundPlayerInputPacket
                || packet instanceof ServerboundClientTickEndPacket || packet instanceof ServerboundPlayerCommandPacket
                || packet instanceof ServerboundUseItemOnPacket || packet instanceof ServerboundUseItemPacket
                || packet instanceof ServerboundAttackPacket || packet instanceof ServerboundInteractPacket
                || packet instanceof ServerboundPlayerActionPacket || packet instanceof ServerboundPunchPacket
                || packet instanceof ServerboundPlayerAbilitiesPacket || packet instanceof ServerboundAcceptTeleportationPacket
                || packet instanceof ServerboundMoveVehiclePacket || packet instanceof ServerboundPaddleBoatPacket
                || packet instanceof ServerboundContainerClickPacket || packet instanceof ServerboundContainerButtonClickPacket
                || packet instanceof ServerboundContainerClosePacket || packet instanceof ServerboundContainerSlotStateChangedPacket
                || packet instanceof ServerboundRenameItemPacket || packet instanceof ServerboundSetBeaconPacket
                || packet instanceof ServerboundSelectTradePacket || packet instanceof ServerboundSetCarriedItemPacket
                || packet instanceof ServerboundSelectBundleItemPacket || packet instanceof ServerboundEditBookPacket
                || packet instanceof ServerboundSignUpdatePacket || packet instanceof ServerboundPlaceRecipePacket
                || packet instanceof ServerboundRecipeBookChangeSettingsPacket || packet instanceof ServerboundRecipeBookSeenRecipePacket
                || packet instanceof ServerboundSeenAdvancementsPacket || packet instanceof ServerboundSetCreativeModeSlotPacket
                || packet instanceof ServerboundSpectatorActionPacket || packet instanceof ServerboundTeleportToEntityPacket
                || packet instanceof ServerboundPickItemFromBlockPacket || packet instanceof ServerboundPickItemFromEntityPacket
                || packet instanceof ServerboundChunkBatchReceivedPacket || packet instanceof ServerboundPlayerLoadedPacket
                || packet instanceof ServerboundClientCommandPacket command
                && command.getAction() == ServerboundClientCommandPacket.Action.REQUEST_STATS;
    }

    /** Called in send order under the session monitor. Only account player-list packets establish visibility. */
    Packet<?> rewrite(Packet<?> packet) {
        if (packet instanceof ClientboundPlayerInfoUpdatePacket update) return playerInfo(update);
        if (packet instanceof ClientboundPlayerInfoRemovePacket remove) {
            visible.removeAll(remove.profileIds());
            return new ClientboundPlayerInfoRemovePacket(remove.profileIds().stream().map(this::toClient).toList());
        }
        if (packet instanceof ClientboundAddEntityPacket add && add.getType() == EntityTypes.PLAYER) {
            if (!visible.contains(add.getUUID())) return null;
            UUID uuid = toClient(add.getUUID());
            if (!uuid.equals(add.getUUID())) {
                return new ClientboundAddEntityPacket(add.getId(), uuid, add.getX(), add.getY(), add.getZ(),
                        add.getXRot(), add.getYRot(), add.getType(), add.getData(), add.getMovement(), add.getYHeadRot());
            }
        }
        if (packet instanceof ClientboundTrackedWaypointPacket waypoint) {
            var id = waypoint.waypoint().id().left().orElse(null);
            if (id != null && !id.equals(toClient(id))) {
                return new ClientboundTrackedWaypointPacket(waypoint.operation(), waypoint.waypoint().tisWithId(toClient(id)));
            }
        }
        if (packet instanceof ClientboundSetEntityDataPacket data) return entityData(data);
        if (packet instanceof ClientboundBundlePacket bundle) return bundle(bundle);
        return packet;
    }

    @SuppressWarnings("unchecked")
    private Packet<?> bundle(ClientboundBundlePacket bundle) {
        var packets = new ArrayList<Packet<? super ClientGamePacketListener>>();
        boolean changed = false;
        for (var packet : bundle.subPackets()) {
            var mapped = rewrite(packet);
            if (mapped == null) return null; // Skip the complete pairing of a hidden player.
            changed |= mapped != packet;
            packets.add((Packet<? super ClientGamePacketListener>) mapped);
        }
        return changed ? new ClientboundBundlePacket(packets) : bundle;
    }

    private Packet<?> entityData(ClientboundSetEntityDataPacket data) {
        var serializer = EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE;
        ArrayList<SynchedEntityData.DataValue<?>> copy = null;
        for (int i = 0; i < data.packedItems().size(); ++i) {
            var item = data.packedItems().get(i);
            if (item.serializer() != serializer || !(item.value() instanceof Optional<?> value)
                    || !(value.orElse(null) instanceof EntityReference<?> reference)) continue;
            UUID id = reference.getUUID();
            if (id.equals(toClient(id))) continue;
            if (copy == null) copy = new ArrayList<>(data.packedItems());
            copy.set(i, new SynchedEntityData.DataValue<>(item.id(), serializer, Optional.of(EntityReference.of(toClient(id)))));
        }
        return copy == null ? data : new ClientboundSetEntityDataPacket(data.id(), copy);
    }

    private Packet<?> playerInfo(ClientboundPlayerInfoUpdatePacket packet) {
        boolean add = packet.actions().contains(Action.ADD_PLAYER);
        boolean initialize = packet.actions().contains(Action.INITIALIZE_CHAT);
        boolean hasBody = false;
        Entry accountEntry = null;
        for (Entry entry : packet.entries()) {
            if (add) visible.add(entry.profileId());
            if (entry.profileId().equals(body)) hasBody = true;
            if (entry.profileId().equals(account)) {
                accountEntry = entry;
                if (initialize) chat = entry.chatSession();
            }
        }
        if (!hasBody && accountEntry == null) return packet;
        var entries = new ArrayList<Entry>(packet.entries().size() + 1);
        for (Entry entry : packet.entries()) {
            UUID id = toClient(entry.profileId());
            if (id.equals(entry.profileId())) {
                entries.add(entry);
                continue;
            }
            var profile = entry.profile();
            var mapped = profile == null ? null : new GameProfile(id, profile.name(), profile.properties());
            entries.add(new Entry(id, mapped, entry.listed(), entry.latency(), entry.gameMode(), entry.displayName(),
                    entry.showHat(), entry.listOrder(), id.equals(account) ? chat : null));
        }
        // Signed player messages still refer to the physical login UUID.
        if (!hasBody && accountEntry != null && initialize && !add) {
            entries.add(new Entry(account, null, false, 0, accountEntry.gameMode(), null, false, 0, chat));
        }
        return new ClientboundPlayerInfoUpdatePacket(packet.actions(), entries);
    }
}
