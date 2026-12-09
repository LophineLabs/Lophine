package fun.bm.carpet.lophine.scarpet2;

import carpet.fakes.InventoryBearerInterface;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@ExtendModule(module = "carpet", part = "scarpet")
@Mixin(value = AbstractHorse.class, remap = false)
public abstract class AbstractHorseMixin implements InventoryBearerInterface {
    @Shadow
    public SimpleContainer inventory;

    @Override
    public Container getCMInventory() {
        ca.spottedleaf.moonrise.common.util.TickThread.ensureTickThread((net.minecraft.world.entity.Entity) (Object) this, "Scarpet native bridge requires the entity owner");
        return this.inventory;
    }
}
