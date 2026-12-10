package fun.bm.lophine.carpet.player;

import fun.bm.lophine.carpet.command.CarpetCommandCapture;
import fun.bm.lophine.carpet.command.CarpetCommandRequest;
import fun.bm.lophine.carpet.command.CommandAdmissionBridge;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.papermc.paper.threadedregions.EntityScheduler;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = ServerGamePacketListenerImpl.class, remap = false)
public abstract class NativeClientCommandMixin implements CommandAdmissionBridge {
    @Override
    public CompletableFuture<CarpetCommandRequest.Result> carpet$runClientCommand(String id, String command) {
        return CarpetCommandCapture.submit((ServerGamePacketListenerImpl) (Object) this, id, command);
    }

    @Redirect(method = "tryHandleChat", at = @At(value = "INVOKE", target = "Lio/papermc/paper/threadedregions/EntityScheduler;schedule(Ljava/util/function/Consumer;Ljava/util/function/Consumer;J)Z"), require = 1, allow = 1)
    private boolean carpet$schedule(EntityScheduler scheduler, Consumer<Entity> run, Consumer<Entity> retired, long delay) {
        var frame = CarpetCommandCapture.admitting(this);
        if (frame == null) return scheduler.schedule(run, retired, delay);
        if (!frame.request.queued()) throw new IllegalStateException("Carpet command scheduled more than once");
        final boolean accepted;
        try {
            accepted = scheduler.schedule(entity -> CarpetCommandCapture.execute(frame, () -> {
                if (((ServerPlayer) entity).hasDisconnected())
                    frame.request.failure("Player disconnected before native command execution.");
                run.accept(entity);
            }), entity -> {
                try {
                    if (retired != null) retired.accept(entity);
                } finally {
                    frame.request.retire();
                }
            }, delay);
        } catch (RuntimeException | Error failure) {
            frame.request.failure("Native entity scheduler rejected command execution.");
            frame.request.retire();
            throw failure;
        }
        if (!accepted) frame.request.retire();
        return accepted;
    }

    @Redirect(method = "parseCommand", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;createCommandSourceStack()Lnet/minecraft/commands/CommandSourceStack;"), require = 1, allow = 1)
    private CommandSourceStack carpet$captureSource(ServerPlayer player) {
        return CarpetCommandCapture.decorate(this, player.createCommandSourceStack());
    }
}
