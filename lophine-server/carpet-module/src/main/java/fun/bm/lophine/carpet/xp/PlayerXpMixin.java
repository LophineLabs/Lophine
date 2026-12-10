package fun.bm.lophine.carpet.xp;

import ca.spottedleaf.moonrise.common.util.TickThread;
import carpet.CarpetSettings;
import fun.bm.lophine.carpet.xpguard.XpPickupOwner;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

import java.util.List;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = Player.class, remap = false)
public abstract class PlayerXpMixin {
    @Shadow(remap = false)
    private void touch(Entity entity) {
        throw new AssertionError("Mixin shadow");
    }

    @Inject(method = "aiStep()V",
            at = @At(value = "INVOKE", target = "Ljava/util/List;isEmpty()Z"),
            locals = LocalCapture.CAPTURE_FAILHARD, cancellable = true,
            remap = false, require = 1, expect = 1, allow = 1)
    private void lophine$touchAllXp(CallbackInfo ci, AABB pickupArea, List<Entity> entities, List<Entity> orbs) {
        if (!CarpetSettings.xpNoCooldown) {
            return;
        }
        Player player = (Player) (Object) this;
        if (!TickThread.isTickThreadFor(player)) {
            ci.cancel();
            return;
        }
        Level level = player.level();
        if (!XpPickupOwner.ownsPlayer(player, level)) {
            ci.cancel();
            return;
        }
        // All native non-orb touches already ran. Use their original collection order.
        for (Entity orb : orbs) {
            if (!XpPickupOwner.ownsPlayer(player, level)) {
                ci.cancel();
                return;
            }
            if (!XpPickupOwner.ownsPair(player, orb, level)) {
                continue;
            }
            this.touch(orb);
            if (!XpPickupOwner.ownsPlayer(player, level)) {
                // Do not reach shoulder/inventory work on a retired or different owner.
                ci.cancel();
                return;
            }
        }
        // Only the fresh native local list is cleared; no extra RNG draw is made.
        orbs.clear();
    }
}
