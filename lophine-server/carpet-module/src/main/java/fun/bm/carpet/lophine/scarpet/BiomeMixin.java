package fun.bm.carpet.lophine.scarpet;

import carpet.fakes.BiomeInterface;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@ExtendModule(module = "carpet", part = "scarpet")
@Mixin(value = Biome.class, remap = false)
public abstract class BiomeMixin implements BiomeInterface {
    @Shadow @Final private Biome.ClimateSettings climateSettings;
    @Override public Biome.ClimateSettings getClimateSettings() { return this.climateSettings; }
}
