package fun.bm.carpet.lophine.scarpet;

import carpet.fakes.BlockStateArgumentInterface;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.commands.arguments.blocks.BlockInput;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@ExtendModule(module = "carpet", part = "scarpet")
@Mixin(value = BlockInput.class, remap = false)
public abstract class BlockInputMixin implements BlockStateArgumentInterface {
    @Shadow @Final private CompoundTag tag;
    @Override public CompoundTag getCMTag() { return this.tag; }
}
