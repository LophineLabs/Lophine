package fun.bm.carpet.lophine.scarpet;

import carpet.fakes.PortalProcessorInterface;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.entity.PortalProcessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@ExtendModule(module = "carpet", part = "scarpet")
@Mixin(value = PortalProcessor.class, remap = false)
public abstract class PortalProcessorMixin implements PortalProcessorInterface {
    @Shadow private int portalTime;
    @Override public void setPortalTime(int time) { this.portalTime = time; }
}
