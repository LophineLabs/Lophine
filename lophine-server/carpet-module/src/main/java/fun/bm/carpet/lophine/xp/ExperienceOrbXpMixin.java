package fun.bm.carpet.lophine.xp;

import ca.spottedleaf.moonrise.common.util.TickThread;
import carpet.CarpetSettings;
import fun.bm.carpet.lophine.xpguard.XpPickupOwner;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.bukkit.craftbukkit.event.CraftEventFactory;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = ExperienceOrb.class, remap = false)
public abstract class ExperienceOrbXpMixin {
    @Shadow(remap = false) public int count;

    @Shadow(remap = false) public abstract int getValue();

    // The target is private; an abstract/protected shadow changes its JVM contract.
    @Shadow(remap = false)
    private int repairPlayerItems(ServerPlayer player, int amount) {
        throw new AssertionError("Mixin shadow");
    }

    @Inject(method = "playerTouch(Lnet/minecraft/world/entity/player/Player;)V",
        at = @At("HEAD"), cancellable = true, remap = false, require = 1, expect = 1, allow = 1)
    private void lophine$clearXpDelay(Player player, CallbackInfo ci) {
        if (!CarpetSettings.xpNoCooldown || !(player instanceof ServerPlayer)) {
            return;
        }
        ExperienceOrb orb = (ExperienceOrb) (Object) this;
        if (!TickThread.isTickThreadFor(player) || !TickThread.isTickThreadFor(orb)
            || !XpPickupOwner.ownsPair(player, orb, player.level())) {
            ci.cancel();
            return;
        }
        player.takeXpDelay = 0;
    }

    @Redirect(method = "playerTouch(Lnet/minecraft/world/entity/player/Player;)V",
        at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Player;takeXpDelay:I",
            opcode = Opcodes.PUTFIELD), remap = false, require = 1, expect = 1, allow = 1)
    private void lophine$writeXpDelay(Player player, int eventCooldown) {
        // The native Paper cooldown event has already run. Read the rule after its callback.
        if (!CarpetSettings.xpNoCooldown) {
            player.takeXpDelay = eventCooldown;
            return;
        }
        ExperienceOrb orb = (ExperienceOrb) (Object) this;
        if (TickThread.isTickThreadFor(player) && XpPickupOwner.ownsPair(player, orb, player.level())) {
            player.takeXpDelay = 0;
        }
        // The cancellable success hook below stops the native tail if ownership was lost.
    }

    @Inject(method = "playerTouch(Lnet/minecraft/world/entity/player/Player;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;take(Lnet/minecraft/world/entity/Entity;I)V"),
        cancellable = true, remap = false, require = 1, expect = 1, allow = 1)
    private void lophine$consumeMergedXp(Player player, CallbackInfo ci) {
        if (!CarpetSettings.xpNoCooldown || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        ExperienceOrb orb = (ExperienceOrb) (Object) this;
        if (!TickThread.isTickThreadFor(player) || !TickThread.isTickThreadFor(orb)) {
            ci.cancel();
            return;
        }
        Level level = player.level();
        if (!XpPickupOwner.ownsPair(player, orb, level)) {
            ci.cancel();
            return;
        }
        // Preserve the historical rule read at loop entry, and leave the last unit native.
        while (this.count > 1) {
            if (!XpPickupOwner.ownsPair(player, orb, level)) {
                ci.cancel();
                return;
            }
            int remaining = this.repairPlayerItems(serverPlayer, this.getValue());
            if (!XpPickupOwner.ownsPair(player, orb, level)) {
                ci.cancel();
                return;
            }
            if (remaining > 0) {
                int amount = CraftEventFactory.callPlayerExpChangeEvent(player, orb, remaining).getAmount();
                if (!XpPickupOwner.ownsPair(player, orb, level)) {
                    ci.cancel();
                    return;
                }
                player.giveExperiencePoints(amount);
            }
            if (!XpPickupOwner.ownsPair(player, orb, level)) {
                ci.cancel();
                return;
            }
            this.count--;
        }
        // Original take, native repair/XP, count decrement and PICKUP removal follow unchanged.
    }
}
