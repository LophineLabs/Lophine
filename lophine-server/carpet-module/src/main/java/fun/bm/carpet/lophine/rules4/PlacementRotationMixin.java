package fun.bm.carpet.lophine.rules4;

import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = Direction.class, remap = false)
public abstract class PlacementRotationMixin {
    @Redirect(method = "orderedByNearest(Lnet/minecraft/world/entity/Entity;)[Lnet/minecraft/core/Direction;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F", remap = false),
        remap = false, require = 1, expect = 1, allow = 1)
    private static float lophine$placementYaw(Entity entity, float partialTick) {
        return CarpetSettings.placementRotationFix ? entity.getYRot(partialTick) : entity.getViewYRot(partialTick);
    }
}
