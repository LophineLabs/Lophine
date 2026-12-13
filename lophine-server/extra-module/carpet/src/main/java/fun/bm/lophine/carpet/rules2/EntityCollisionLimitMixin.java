package fun.bm.lophine.carpet.rules2;

import carpet.CarpetSettings;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.papermc.paper.configuration.WorldConfiguration;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = LivingEntity.class, remap = false)
public abstract class EntityCollisionLimitMixin {
    @Inject(method = "pushEntities", at = @At("HEAD"), require = 1)
    private void carpet$collisionSnapshot(CallbackInfo ci, @Share("carpetCollisionLimit") LocalIntRef limit) {
        limit.set(CarpetSettings.maxEntityCollisions);
    }

    @Redirect(method = "pushEntities", at = @At(value = "FIELD", target = "Lio/papermc/paper/configuration/WorldConfiguration$Collisions;maxEntityCollisions:I"), require = 3, expect = 3, allow = 3)
    private int carpet$collisionBudget(WorldConfiguration.Collisions collisions, @Share("carpetCollisionLimit") LocalIntRef limit) {
        return limit.get() > 0 ? limit.get() : collisions.maxEntityCollisions;
    }

    @Redirect(method = "pushEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getPushableEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"), require = 1, expect = 1, allow = 1)
    private List<Entity> carpet$collisionCandidates(Level level, Entity pusher, AABB box, @Share("carpetCollisionLimit") LocalIntRef limit) {
        int configured = limit.get();
        // Cramming counts non-passengers after a chance roll. A bounded prefix can
        // hide that threshold behind passengers, so retain its complete native query.
        if (configured <= 0 || ((ServerLevel) level).getGameRules().get(GameRules.MAX_ENTITY_CRAMMING) > 0) {
            return level.getPushableEntities(pusher, box);
        }
        List<Entity> candidates = new ArrayList<>();
        var pushable = EntitySelector.pushableBy(pusher);
        level.getEntities(EntityTypeTest.forClass(Entity.class), box, candidate -> candidate != pusher && pushable.test(candidate), candidates, configured);
        return candidates;
    }
}
