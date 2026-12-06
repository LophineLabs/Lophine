package fun.bm.carpet.lophine.scarpet;

import carpet.fakes.FoodDataInterface;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@ExtendModule(module = "carpet", part = "scarpet")
@Mixin(value = FoodData.class, remap = false)
public abstract class FoodDataMixin implements FoodDataInterface {
    @Shadow public float exhaustionLevel;
    @Override public float getCMExhaustionLevel() { return this.exhaustionLevel; }
    @Override public void setExhaustion(float value) { this.exhaustionLevel = value; }
}
