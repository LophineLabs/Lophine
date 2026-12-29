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

import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import org.leavesmc.leaves.protocol.core.LeavesCustomPayload;
import org.leavesmc.leaves.protocol.jade.JadeProtocol;
import org.leavesmc.leaves.protocol.jade.accessor.BlockAccessor;
import org.leavesmc.leaves.protocol.jade.provider.ServerDataProvider;
import org.leavesmc.leaves.protocol.jade.util.JadeCodec;

import java.util.List;
import java.util.Objects;

import static org.leavesmc.leaves.protocol.jade.JadeProtocol.blockDataProviders;

public record RequestBlockPayload(BlockAccessor.SyncData data,
                                  List<@Nullable ServerDataProvider<BlockAccessor>> dataProviders) implements LeavesCustomPayload {

    @ID
    private static final Identifier PACKET_REQUEST_BLOCK = JadeProtocol.id("request_block");

    private static final StreamCodec<ByteBuf, List<ServerDataProvider<BlockAccessor>>> PROVIDERS =
            ByteBufCodecs.<ByteBuf, ServerDataProvider<BlockAccessor>>list()
                    .apply(ByteBufCodecs.idMapper(
                            $ -> Objects.requireNonNull(blockDataProviders.idMapper()).byId($),
                            $ -> Objects.requireNonNull(blockDataProviders.idMapper()).getIdOrThrow($)));

    private static final StreamCodec<RegistryFriendlyByteBuf, RequestBlockPayload> NATIVE = StreamCodec.composite(
            BlockAccessor.SyncData.STREAM_CODEC,
            RequestBlockPayload::data,
            PROVIDERS,
            RequestBlockPayload::dataProviders,
            RequestBlockPayload::new);

    @Codec
    private static final StreamCodec<RegistryFriendlyByteBuf, RequestBlockPayload> CODEC =
            StreamCodec.of(NATIVE::encode, RequestBlockPayload::decode);

    private static RequestBlockPayload decode(RegistryFriendlyByteBuf buf) {
        int start = buf.readerIndex();
        RequestBlockPayload request;
        try {
            request = NATIVE.decode(buf);
        } catch (RuntimeException failure) {
            RequestBlockPayload alternate = tryCrossVersionArmor(buf, start);
            if (alternate != null) return alternate;
            throw failure;
        }
        // A color can itself contain a valid empty compound and provider count.
        // Prefer the native layout whenever it accounts for the entire frame.
        if (buf.isReadable()) {
            ItemStack display = request.data().serversideRep();
            if (display.has(DataComponents.ADDITIONAL_TRADE_COST) || display.has(DataComponents.DYE)
                    || display.has(DataComponents.TOOLTIP_DISPLAY)) {
                RequestBlockPayload alternate = tryCrossVersionArmor(buf, start);
                if (alternate != null) return alternate;
            }
        }
        return request;
    }

    private static @Nullable RequestBlockPayload tryCrossVersionArmor(RegistryFriendlyByteBuf buf, int start) {
        int failedAt = buf.readerIndex();
        buf.readerIndex(start);
        try {
            boolean details = buf.readBoolean();
            BlockHitResult hit = BlockHitResult.STREAM_CODEC.decode(buf);
            if (JadeCodec.skipCrossVersionArmor(buf)) {
                var data = new BlockAccessor.SyncData(details, hit, ItemStack.EMPTY, JadeCodec.REQUEST_DATA.decode(buf));
                var providers = PROVIDERS.decode(buf);
                if (!buf.isReadable()) return new RequestBlockPayload(data, providers);
            }
        } catch (RuntimeException ignored) {
            // Keep the native failure and its byte offset for Leaves diagnostics.
        }
        buf.readerIndex(failedAt);
        return null;
    }
}
