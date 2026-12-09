package fun.bm.carpet.lophine.scarpet2;

import carpet.fakes.CommandSourceStackInterface;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.commands.CommandResultCallback;
import net.minecraft.commands.CommandSigningContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.util.TaskChainer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

@ExtendModule(module = "carpet", part = "scarpet")
@Mixin(value = CommandSourceStack.class, remap = false)
public abstract class CommandSourceStackMixin implements CommandSourceStackInterface {
    @Shadow
    @Final
    @Mutable
    private boolean silent;
    @Shadow
    @Final
    @Mutable
    private CommandResultCallback resultCallback;
    @Shadow
    @Final
    @Mutable
    private EntityAnchorArgument.Anchor anchor;
    @Shadow
    @Final
    @Mutable
    private CommandSigningContext signingContext;
    @Shadow
    @Final
    @Mutable
    private TaskChainer chatMessageChainer;

    @Override
    public void setupPrivates(
            boolean silent,
            CommandResultCallback resultCallback,
            EntityAnchorArgument.Anchor anchor,
            CommandSigningContext signingContext,
            TaskChainer chatMessageChainer
    ) {
        this.silent = silent;
        this.resultCallback = resultCallback;
        this.anchor = anchor;
        this.signingContext = signingContext;
        this.chatMessageChainer = chatMessageChainer;
    }
}
