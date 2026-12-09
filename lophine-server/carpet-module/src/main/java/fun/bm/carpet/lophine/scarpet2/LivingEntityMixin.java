package fun.bm.carpet.lophine.scarpet2;

import carpet.fakes.LivingEntityInterface;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@ExtendModule(module = "carpet", part = "scarpet")
@Mixin(value = LivingEntity.class, remap = false)
public abstract class LivingEntityMixin implements LivingEntityInterface {
    @Shadow
    protected boolean jumping;

    @Shadow
    public abstract void jumpFromGround();

    @Override
    public void doJumpCM() {
        ca.spottedleaf.moonrise.common.util.TickThread.ensureTickThread((net.minecraft.world.entity.Entity) (Object) this, "Scarpet native bridge requires the entity owner");
        this.jumpFromGround();
    }

    @Override
    public boolean isJumpingCM() {
        ca.spottedleaf.moonrise.common.util.TickThread.ensureTickThread((net.minecraft.world.entity.Entity) (Object) this, "Scarpet native bridge requires the entity owner");
        return this.jumping;
    }
}
