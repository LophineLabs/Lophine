package fun.bm.carpet.lophine.scarpet;

import carpet.fakes.BrainInterface;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import java.util.Map;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemorySlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@ExtendModule(module = "carpet", part = "scarpet")
@Mixin(value = Brain.class, remap = false)
public abstract class BrainMixin implements BrainInterface {
    @Shadow @Final private Map<MemoryModuleType<?>, MemorySlot<?>> memories;
    @Override public Map<MemoryModuleType<?>, MemorySlot<?>> getMemoriesCM() { return this.memories; }
}
