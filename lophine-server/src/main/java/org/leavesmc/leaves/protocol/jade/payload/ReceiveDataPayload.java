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
import org.jspecify.annotations.Nullable;
import org.leavesmc.leaves.protocol.core.LeavesCustomPayload;
import org.leavesmc.leaves.protocol.core.ProtocolUtils;
import org.leavesmc.leaves.protocol.jade.JadeProtocol;

import java.util.Set;

public record ReceiveDataPayload(CompoundTag tag) implements LeavesCustomPayload {
    private static final int MAX_SIZE = 16 * 1024;
    private static final int MAX_SINGLEPLAYER_SIZE = 1024 * 1024;
    private static final String TRUNCATED = "JadeDataTooLarge";
    private static final Set<String> TARGET_KEYS = Set.of("EntityId", "BlockId", "x", "y", "z", TRUNCATED);

    public static void send(ServerPlayer player, CompoundTag data) {
        int limit = player.level().getServer().isSingleplayerOwner(player.nameAndId()) ? MAX_SINGLEPLAYER_SIZE : MAX_SIZE;
        CompoundTag reply = limitSize(data, limit);
        if (reply != null) ProtocolUtils.sendPayloadPacket(player, new ReceiveDataPayload(reply));
    }

    static @Nullable CompoundTag limitSize(CompoundTag data, int limit) {
        if (data.sizeInBytes() <= limit) {
            return data;
        }

        CompoundTag trimmed = data.copy();
        trimmed.putBoolean(TRUNCATED, true);
        while (trimmed.sizeInBytes() > limit) {
            // A provider can stop being the largest after one child is removed.
            String key = largestKey(trimmed, true);
            if (key == null) return null; // The target alone cannot fit.
            Tag value = trimmed.get(key);
            if (value instanceof CompoundTag provider) {
                String child = largestKey(provider, false);
                if (child != null) {
                    provider.remove(child);
                    continue;
                }
            }
            trimmed.remove(key);
        }
        return trimmed;
    }

    private static @Nullable String largestKey(CompoundTag data, boolean root) {
        String largest = null;
        int size = -1;
        for (String key : data.keySet()) {
            if (root && TARGET_KEYS.contains(key)) continue;
            int current = data.get(key).sizeInBytes();
            if (current > size) {
                largest = key;
                size = current;
            }
        }
        return largest;
    }

    @ID
    private static final Identifier PACKET_RECEIVE_DATA = JadeProtocol.id("receive_data");

    @Codec
    private static final StreamCodec<FriendlyByteBuf, ReceiveDataPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.COMPOUND_TAG, ReceiveDataPayload::tag, ReceiveDataPayload::new
    );
}
