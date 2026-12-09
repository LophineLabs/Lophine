package fun.bm.carpet.lophine.rules2;

import carpet.CarpetSettings;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.server.commands.ForceLoadCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = ForceLoadCommand.class, remap = false)
public abstract class ForceLoadLimitMixin {
    @ModifyConstant(method = "lambda$changeForceLoad$0", constant = @Constant(longValue = 256L), require = 1, expect = 1, allow = 1)
    private static long carpet$forceLoadLimit(long original, @Share("carpetLimit") LocalIntRef limit) {
        int configured = Math.clamp(CarpetSettings.forceloadLimit, 1, 20_000_000);
        limit.set(configured);
        return configured;
    }

    @ModifyConstant(method = "lambda$changeForceLoad$0", constant = @Constant(intValue = 256), require = 1, expect = 1, allow = 1)
    private static int carpet$forceLoadError(int original, @Share("carpetLimit") LocalIntRef limit) {
        return limit.get();
    }
}
