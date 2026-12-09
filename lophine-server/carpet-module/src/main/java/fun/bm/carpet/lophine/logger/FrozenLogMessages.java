package fun.bm.carpet.lophine.logger;

import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

/**
 * An owned wire copy of a logger's components, including siblings and styles.
 */
@ExtendModule(module = "carpet", part = "carpet")
public final class FrozenLogMessages {
    private final byte[][] encoded;

    private FrozenLogMessages(byte[][] encoded) {
        // capture() creates each array and never gives the caller access to them.
        this.encoded = encoded;
    }

    public static FrozenLogMessages capture(RegistryAccess registries, Component[] messages) {
        byte[][] encoded = new byte[messages.length][];
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        try {
            for (int index = 0; index < messages.length; ++index) {
                buffer.clear();
                ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buffer, messages[index]);
                encoded[index] = new byte[buffer.readableBytes()];
                buffer.readBytes(encoded[index]);
            }
        } finally {
            buffer.release();
        }
        return new FrozenLogMessages(encoded);
    }

    public Component[] decode(RegistryAccess registries) {
        Component[] messages = new Component[encoded.length];
        for (int index = 0; index < encoded.length; ++index) {
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(
                    Unpooled.wrappedBuffer(encoded[index]).asReadOnly(), registries);
            try {
                messages[index] = ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buffer);
            } finally {
                buffer.release();
            }
        }
        return messages;
    }
}
