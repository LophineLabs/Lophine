package fun.bm.lophine.carpet.rules2;

import carpet.CarpetSettings;
import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(targets = "com.destroystokyo.paper.network.PaperServerListPingEventImpl", remap = false)
public abstract class ServerMotdMixin {
    @Inject(method = "<init>", at = @At("RETURN"), require = 1)
    private void carpet$defaultMotd(CallbackInfo ci) {
        String configured = CarpetSettings.customMOTD;
        if (configured != null && !configured.equals("_"))
            ((PaperServerListPingEvent) (Object) this).motd(net.kyori.adventure.text.Component.text(configured));
    }
}
