package fun.bm.carpet.lophine.player;

import fun.bm.carpet.lophine.command.CarpetCommandCapture;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = CommandSourceStack.class, remap = false)
public abstract class CommandFailureMixin {
    @Inject(method = "sendFailure(Lnet/minecraft/network/chat/Component;Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/commands/CommandSource;sendSystemMessage(Lnet/minecraft/network/chat/Component;)V"), require = 1, allow = 1)
    private void carpet$failure(Component message, boolean style, CallbackInfo ci) {
        CarpetCommandCapture.captureFailure((CommandSourceStack) (Object) this, message);
    }
}
