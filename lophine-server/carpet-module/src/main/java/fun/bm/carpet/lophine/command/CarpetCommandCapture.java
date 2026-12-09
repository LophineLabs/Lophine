package fun.bm.carpet.lophine.command;

import carpet.network.CarpetProtocol;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.commands.CommandResultCallback;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import java.util.concurrent.CompletableFuture;

/**
 * Scoped native admission and execution; requests are never associated by command text.
 */
@ExtendModule(module = "carpet", part = "carpet")
public final class CarpetCommandCapture {
    private static final ThreadLocal<Frame> ADMITTING = new ThreadLocal<>();
    private static final ThreadLocal<Frame> EXECUTING = new ThreadLocal<>();

    private CarpetCommandCapture() {
    }

    @ExtendModule(module = "carpet", part = "carpet")
    public static final class Frame {
        private final Object listener;
        public final CarpetCommandRequest request;
        private CommandSource nativeSource;
        private boolean parsed;

        private Frame(Object listener, CarpetCommandRequest request) {
            this.listener = listener;
            this.request = request;
        }
    }

    public static CompletableFuture<CarpetCommandRequest.Result> submit(ServerGamePacketListenerImpl listener, String id, String command) {
        ca.spottedleaf.moonrise.common.util.TickThread.ensureTickThread(listener.player, "Carpet command admission must run on the owning player region");
        Connection connection = listener.connection;
        var terminal = new CompletableFuture<CarpetCommandRequest.Result>();
        var request = new CarpetCommandRequest(id, result -> {
            // Completion is independent of delivery: a disconnected peer cannot receive a packet.
            terminal.complete(result);
            if (connection.isConnected()) connection.send(reply(result));
        });
        int maxLength = me.earthme.luminol.config.modules.fixes.LongCommandSupportConfig.enabled
                ? 32767 : ServerboundChatCommandPacket.MAX_CHAT_PACKET_INPUT_SIZE;
        if (command.length() > maxLength) {
            request.failure("Command exceeds the native chat-command packet input limit.");
            request.rejectIfUnscheduled();
            return terminal;
        }
        admit(listener, request, () -> listener.handleChatCommand(new ServerboundChatCommandPacket(command)));
        return terminal;
    }

    public static void admit(Object exactListener, CarpetCommandRequest request, Runnable nativeAdmission) {
        Frame previous = ADMITTING.get();
        ADMITTING.set(new Frame(exactListener, request));
        try {
            nativeAdmission.run();
        } catch (RuntimeException | Error failure) {
            request.failure("Native command admission failed: " + failure.getClass().getSimpleName());
            throw failure;
        } finally {
            restore(ADMITTING, previous);
            request.rejectIfUnscheduled();
        }
    }

    public static Frame admitting(Object exactListener) {
        Frame frame = ADMITTING.get();
        return frame != null && frame.listener == exactListener ? frame : null;
    }

    public static void execute(Frame frame, Runnable nativeCommand) {
        frame.request.execute(() -> {
            Frame previous = EXECUTING.get();
            EXECUTING.set(frame);
            try {
                nativeCommand.run();
                if (!frame.parsed)
                    frame.request.failure("Native command was cancelled or disconnected before parsing.");
            } finally {
                // Completion may run CompletableFuture dependents synchronously. They are
                // outside the native command and must never inherit packet capture scope.
                restore(EXECUTING, previous);
            }
        });
    }

    public static CommandSourceStack decorate(Object exactListener, CommandSourceStack original) {
        Frame frame = executing(exactListener);
        if (frame == null) return original;
        frame.parsed = true;
        frame.nativeSource = original.source;
        // Native withCallback preserves source identity, Bukkit sender, permissions,
        // signer, entity, position, rotation, anchor, silence and original callback.
        CommandSourceStack capture = original.withCallback(frame.request::result, CommandResultCallback::chain);
        capture.bypassSelectorPermissions = original.bypassSelectorPermissions;
        return capture;
    }

    public static boolean capturePacket(Object exactListener, Packet<?> packet) {
        Frame frame = executing(exactListener);
        if (frame == null || !(packet instanceof ClientboundSystemChatPacket chat) || chat.overlay()) return false;
        return captureMessage(exactListener, chat.content(), false);
    }

    public static boolean captureMessage(Object exactListener, Component message, boolean overlay) {
        Frame frame = executing(exactListener);
        if (frame == null || overlay) return false;
        frame.request.output(message.getString());
        return true;
    }

    public static void captureFailure(CommandSourceStack stack, Component message) {
        Frame frame = EXECUTING.get();
        // The injection runs only at the guarded native emission site. Keep the
        // same predicate defensively for direct API callers and suppressed clones.
        if (frame != null && frame.nativeSource == stack.source && !stack.isSilent() && stack.source.acceptsFailure())
            frame.request.failure(message.getString());
    }

    private static Frame executing(Object exactListener) {
        Frame frame = EXECUTING.get();
        return frame != null && frame.listener == exactListener ? frame : null;
    }

    private static void restore(ThreadLocal<Frame> storage, Frame previous) {
        if (previous == null) storage.remove();
        else storage.set(previous);
    }

    private static ClientboundCustomPayloadPacket reply(CarpetCommandRequest.Result result) {
        CompoundTag body = new CompoundTag();
        body.putString("id", result.id());
        body.putInt("return", result.returnValue());
        if (result.error() != null) body.putString("error", result.error());
        if (!result.output().isEmpty()) {
            ListTag output = new ListTag();
            result.output().forEach(line -> output.add(StringTag.valueOf(line)));
            body.put("output", output);
        }
        CompoundTag envelope = new CompoundTag();
        envelope.put("clientCommand", body);
        return new ClientboundCustomPayloadPacket(new CarpetProtocol.CarpetPayload(envelope));
    }
}
