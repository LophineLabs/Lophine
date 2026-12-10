package fun.bm.lophine.carpet.mixin;

import carpet.CarpetServer;
import com.mojang.brigadier.CommandDispatcher;
import fun.bm.lophine.carpet.LophineCarpetLifecycle;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = Commands.class, remap = false)
public abstract class CommandsMixin {
    @Shadow
    @Final
    private CommandDispatcher<CommandSourceStack> dispatcher;

    // The two-argument constructor delegates here; the modern overload is also
    // built separately by Paper, so bootstrap must be process-wide and idempotent.
    @Inject(method = "<init>(Lnet/minecraft/commands/Commands$CommandSelection;Lnet/minecraft/commands/CommandBuildContext;Z)V", at = @At("HEAD"))
    private static void lophine$gameStarted(Commands.CommandSelection selection, CommandBuildContext context,
                                            boolean modern, CallbackInfo ci) {
        LophineCarpetLifecycle.gameStarted();
    }

    @Inject(method = "<init>(Lnet/minecraft/commands/Commands$CommandSelection;Lnet/minecraft/commands/CommandBuildContext;Z)V", at = @At("RETURN"))
    private void lophine$registerCommands(Commands.CommandSelection selection, CommandBuildContext context,
                                          boolean modern, CallbackInfo ci) {
        CarpetServer.registerCarpetCommands(this.dispatcher, selection, context);
    }
}
