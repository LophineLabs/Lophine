package fun.bm.carpet.lophine.xpguard;

import ca.spottedleaf.moonrise.common.util.TickThread;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Owner checks for the additional synchronous XP work, outside the Mixin package.
 */
@ExtendModule(module = "carpet", part = "carpet")
public final class XpPickupOwner {
    private XpPickupOwner() {
    }

    public static boolean ownsPlayer(Player player, Level level) {
        return TickThread.isTickThreadFor(player) && !player.isRemoved() && player.level() == level;
    }

    public static boolean ownsPair(Player player, Entity orb, Level level) {
        return ownsPlayer(player, level) && TickThread.isTickThreadFor(orb)
                && !orb.isRemoved() && orb.level() == level;
    }
}
