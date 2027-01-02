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

package org.leavesmc.leaves.protocol.jade.util;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public class JadeCodec {
    // Jade v9 embeds a client-version ItemStack without a version or length prefix.
    // The legacy color IDs mean additional_trade_cost and dye on 26.4.1, both VarInts.
    private record ArmorLayout(int sharedComponentCount, int dyedColorId) {
    }

    private static final ArmorLayout ARMOR_1_21_11 = new ArmorLayout(40, 42);
    private static final ArmorLayout ARMOR_26_3 = new ArmorLayout(45, 47);

    public static final StreamCodec<RegistryFriendlyByteBuf, ItemStack> BLOCK_REPRESENTATION = StreamCodec.of(
            ItemStack.OPTIONAL_STREAM_CODEC::encode, JadeCodec::readBlockRepresentation
    );

    private static ItemStack readBlockRepresentation(RegistryFriendlyByteBuf buf) {
        int start = buf.readerIndex();
        int count = buf.readVarInt();
        if (count == 0) return ItemStack.EMPTY;
        if (count < 0) throw new DecoderException("Invalid Jade block representation count");

        int itemId = buf.readVarInt();
        if (itemId < 0) throw new DecoderException("Invalid Jade block representation item ID");
        if (buf.ids().idHolderMapOrThrow(Registries.ITEM).byId(itemId) == null) {
            // A client-only display item has no server holder. The following component patch
            // still has to decode exactly before the request NBT and provider IDs can be read.
            DataComponentPatch.STREAM_CODEC.decode(buf);
            return ItemStack.EMPTY;
        }
        buf.readerIndex(start);
        return ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
    }

    // Only skip a complete legacy leather horse armor patch after native decoding failed.
    // The block and its providers are resolved from the server world.
    public static boolean skipCrossVersionArmor(RegistryFriendlyByteBuf buf) {
        if (buf.readVarInt() <= 0) return false;
        ArmorLayout layout = switch (buf.readVarInt()) {
            case 1260 -> ARMOR_1_21_11; // cookie on 26.4.1
            case 1411 -> ARMOR_26_3; // player head on 26.4.1
            default -> null;
        };
        if (layout == null) return false;

        int added = buf.readVarInt();
        int removed = buf.readVarInt();
        int limit = layout.sharedComponentCount() + 1;
        if (added < 1 || added > limit || removed < 0 || removed > limit - added) return false;

        var types = buf.ids().idMapOrThrow(Registries.DATA_COMPONENT_TYPE);
        long seen = 0;
        boolean legacyFormat = false;
        for (int i = 0; i < added + removed; i++) {
            int id = buf.readVarInt();
            // Only the common registry prefix and the known color ID are supported.
            if (id < 0 || (id >= layout.sharedComponentCount() && id != layout.dyedColorId())) return false;
            long bit = 1L << id;
            if ((seen & bit) != 0) return false;
            seen |= bit;
            if (i >= added) continue;
            if (id == layout.dyedColorId()) {
                buf.skipBytes(Integer.BYTES);
                legacyFormat = true;
            } else {
                var type = types.byIdOrThrow(id);
                if (type == DataComponents.TOOLTIP_DISPLAY) {
                    // Before 26.4 the stream starts with hideTooltip, without the new splitLines flag.
                    if (buf.readUnsignedByte() > 1) return false;
                    int hidden = buf.readVarInt();
                    if (hidden < 0 || hidden > types.size()) return false;
                    for (int j = 0; j < hidden; j++) types.byIdOrThrow(buf.readVarInt());
                    legacyFormat = true;
                } else {
                    type.streamCodec().decode(buf);
                }
            }
        }
        return legacyFormat;
    }

    public static final StreamCodec<ByteBuf, CompoundTag> REQUEST_DATA = StreamCodec.of(
            ByteBufCodecs.COMPOUND_TAG::encode,
            buf -> {
                // An invalid tag ID would otherwise build a full crash report on the network thread.
                if (!buf.isReadable() || buf.getByte(buf.readerIndex()) != Tag.TAG_COMPOUND) {
                    throw new DecoderException("Expected a compound tag in Jade request data");
                }
                return ByteBufCodecs.COMPOUND_TAG.decode(buf);
            }
    );

    public static final StreamCodec<ByteBuf, Object> PRIMITIVE_STREAM_CODEC = new StreamCodec<>() {
        @Override
        public @NotNull Object decode(@NotNull ByteBuf buf) {
            byte b = buf.readByte();
            if (b == 0) {
                return false;
            } else if (b == 1) {
                return true;
            } else if (b == 2) {
                return ByteBufCodecs.VAR_INT.decode(buf);
            } else if (b == 3) {
                return ByteBufCodecs.FLOAT.decode(buf);
            } else if (b == 4) {
                return ByteBufCodecs.STRING_UTF8.decode(buf);
            } else if (b > 20) {
                return b - 20;
            }
            throw new IllegalArgumentException("Unknown primitive type: " + b);
        }

        @Override
        public void encode(@NotNull ByteBuf buf, @NotNull Object o) {
            switch (o) {
                case Boolean b -> buf.writeByte(b ? 1 : 0);
                case Number n -> {
                    float f = n.floatValue();
                    if (f != (int) f) {
                        buf.writeByte(3);
                        ByteBufCodecs.FLOAT.encode(buf, f);
                    }
                    int i = n.intValue();
                    if (i <= Byte.MAX_VALUE - 20 && i >= 0) {
                        buf.writeByte(i + 20);
                    } else {
                        ByteBufCodecs.VAR_INT.encode(buf, i);
                    }
                }
                case String s -> {
                    buf.writeByte(4);
                    ByteBufCodecs.STRING_UTF8.encode(buf, s);
                }
                case Enum<?> anEnum -> {
                    buf.writeByte(4);
                    ByteBufCodecs.STRING_UTF8.encode(buf, anEnum.name());
                }
                case null -> throw new NullPointerException();
                default ->
                        throw new IllegalArgumentException("Unknown primitive type: %s (%s)".formatted(o, o.getClass()));
            }
        }
    };
}
