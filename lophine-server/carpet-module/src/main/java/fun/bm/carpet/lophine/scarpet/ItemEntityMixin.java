package fun.bm.carpet.lophine.scarpet;

import carpet.fakes.ItemEntityInterface;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@ExtendModule(module = "carpet", part = "scarpet")
@Mixin(value = ItemEntity.class, remap = false)
public abstract class ItemEntityMixin implements ItemEntityInterface {
    @Shadow
    public int pickupDelay;

    @Override
    public int getPickupDelayCM() {
        return this.pickupDelay;
    }
}
