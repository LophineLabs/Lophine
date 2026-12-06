package carpet.mixins;

import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = PoiRecord.class, remap = false)
public interface PoiRecord_scarpetMixin
{
    @Accessor("freeTickets")
    int getFreeTickets();

    @Invoker
    boolean callAcquireTicket();
}
