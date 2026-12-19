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

import java.util.Set;

public record ReceiveDataPayload(CompoundTag tag) implements LeavesCustomPayload {
    private static final int MAX_SIZE = 16 * 1024;
    private static final Set<String> TARGET_KEYS = Set.of("EntityId", "BlockId", "x", "y", "z");

    public static void send(ServerPlayer player, CompoundTag data) {
        CompoundTag limited = limitSize(data, MAX_SIZE);
        if (limited != null) ProtocolUtils.sendPayloadPacket(player, new ReceiveDataPayload(limited));
    }

    // Jade 26.3 bounds both the reply and the removal work. Keep the identity used to match a delayed reply.
    static @org.jetbrains.annotations.Nullable CompoundTag limitSize(CompoundTag data, int limit) {
        if (data.sizeInBytes() <= limit) return data;
        CompoundTag trimmed = data.copy();
        for (int attempt = 0; attempt < 10; ++attempt) {
            String key = largestKey(trimmed, true);
            if (key == null) return null;
            Tag value = trimmed.get(key);
            if (value instanceof CompoundTag provider && !provider.isEmpty()) {
                provider.remove(largestKey(provider, false));
            } else {
                trimmed.remove(key);
            }
            if (trimmed.sizeInBytes() <= limit) return trimmed;
        }
        return null;
    }

    private static @org.jetbrains.annotations.Nullable String largestKey(CompoundTag tag, boolean root) {
        int largest = -1;
        String selected = null;
        for (var entry : tag.entrySet()) {
            if (root && TARGET_KEYS.contains(entry.getKey())) continue;
            int size = entry.getValue().sizeInBytes();
            if (size > largest) {
                largest = size;
                selected = entry.getKey();
            }
        }
        return selected;
    }

    @ID
    private static final Identifier PACKET_RECEIVE_DATA = JadeProtocol.id("receive_data");

    @Codec
    private static final StreamCodec<FriendlyByteBuf, ReceiveDataPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.COMPOUND_TAG, ReceiveDataPayload::tag, ReceiveDataPayload::new
    );
}
