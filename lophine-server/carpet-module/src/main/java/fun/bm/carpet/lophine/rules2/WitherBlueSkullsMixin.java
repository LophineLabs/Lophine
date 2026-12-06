package fun.bm.carpet.lophine.rules2;
import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
@ExtendModule(module="carpet",part="carpet")
@Mixin(value=WitherBoss.class,remap=false)
public abstract class WitherBlueSkullsMixin {
 @ModifyConstant(method="performRangedAttack(ILnet/minecraft/world/entity/LivingEntity;)V",constant=@Constant(floatValue=0.001F),require=1,expect=1,allow=1)
 private float carpet$blueSkullProbability(float original) { return CarpetSettings.moreBlueSkulls ? 0.1F : original; }
}
