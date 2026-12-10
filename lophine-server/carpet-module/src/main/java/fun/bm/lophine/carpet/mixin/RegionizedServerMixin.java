package fun.bm.lophine.carpet.mixin;

import fun.bm.lophine.carpet.LophineCarpetLifecycle;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.papermc.paper.threadedregions.RegionizedServer;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = RegionizedServer.class, remap = false)
public abstract class RegionizedServerMixin {
    @Inject(method = "globalTick(J)V", at = @At("TAIL"))
    private void lophine$globalTick(long tickCount, CallbackInfo ci) {
        LophineCarpetLifecycle.globalTick(MinecraftServer.getServer());
    }
}
