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

package org.leavesmc.leaves.protocol.jade.payload;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.leavesmc.leaves.protocol.core.LeavesCustomPayload;
import org.leavesmc.leaves.protocol.core.ProtocolUtils;
import org.leavesmc.leaves.protocol.jade.JadeProtocol;

import java.util.Comparator;
import java.util.Set;

public record ReceiveDataPayload(CompoundTag tag) implements LeavesCustomPayload {
    private static final int MAX_SIZE = 16 * 1024;
    private static final int MAX_SINGLEPLAYER_SIZE = 1024 * 1024;
    private static final String TRUNCATED = "JadeDataTooLarge";
    private static final Set<String> TARGET_KEYS = Set.of("EntityId", "BlockId", "x", "y", "z", TRUNCATED);

    public static void send(ServerPlayer player, CompoundTag data) {
        int limit = player.level().getServer().isSingleplayerOwner(player.nameAndId()) ? MAX_SINGLEPLAYER_SIZE : MAX_SIZE;
        ProtocolUtils.sendPayloadPacket(player, new ReceiveDataPayload(limitSize(data, limit)));
    }

    static CompoundTag limitSize(CompoundTag data, int limit) {
        if (data.sizeInBytes() <= limit) {
            return data;
        }

        CompoundTag trimmed = data.copy();
        trimmed.putBoolean(TRUNCATED, true);
        // Preserve the fields Jade uses to match this reply with the current target.
        var removableKeys = trimmed.keySet().stream()
            .filter(key -> !TARGET_KEYS.contains(key))
            .sorted(Comparator.comparingInt((String key) -> trimmed.get(key).sizeInBytes()).reversed())
            .toList();
        for (String key : removableKeys) {
            if (trimmed.sizeInBytes() <= limit) {
                break;
            }
            Tag providerData = trimmed.get(key);
            if (providerData instanceof CompoundTag provider) {
                var providerKeys = provider.keySet().stream()
                    .sorted(Comparator.comparingInt((String child) -> provider.get(child).sizeInBytes()).reversed())
                    .toList();
                for (String child : providerKeys) {
                    if (trimmed.sizeInBytes() <= limit) {
                        break;
                    }
                    provider.remove(child);
                }
            }
            if (trimmed.sizeInBytes() > limit) {
                trimmed.remove(key);
            }
        }
        return trimmed;
    }

    @ID
    private static final Identifier PACKET_RECEIVE_DATA = JadeProtocol.id("receive_data");

    @Codec
    private static final StreamCodec<FriendlyByteBuf, ReceiveDataPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.COMPOUND_TAG, ReceiveDataPayload::tag, ReceiveDataPayload::new
    );
}
