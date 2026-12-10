package fun.bm.lophine.carpet.rules;

import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.feature.HugeFungusFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = HugeFungusFeature.class, remap = false)
public abstract class HugeFungusFeatureMixin {
    // Only the second planted() call gates isHuge. Keep native height checks
    // and the record's planted field controlling destruction and placement.
    @Redirect(method = "place(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/feature/HugeFungusFeature;planted()Z", ordinal = 1), require = 1)
    private boolean lophine$allowPlantedHugeFungus(HugeFungusFeature feature) {
        return feature.planted() && CarpetSettings.thickFungusGrowth == CarpetSettings.FungusGrowthMode.FALSE;
    }

    @Redirect(method = "place(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextFloat()F", ordinal = 0), require = 1)
    private float lophine$hugeFungusChance(RandomSource random) {
        HugeFungusFeature feature = (HugeFungusFeature) (Object) this;
        if (feature.planted() && CarpetSettings.thickFungusGrowth == CarpetSettings.FungusGrowthMode.ALL) {
            return 0.0F;
        }
        return random.nextFloat();
    }
}
