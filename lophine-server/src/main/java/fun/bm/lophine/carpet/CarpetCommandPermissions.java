package fun.bm.lophine.carpet;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.CommandPermissionLevels;

import java.util.Locale;

public final class CarpetCommandPermissions {
    private CarpetCommandPermissions() {
    }

    public static boolean canUse(CommandSourceStack source, Object value) {
        if (value instanceof Boolean enabled) return enabled;
        return switch (value.toString().toLowerCase(Locale.ROOT)) {
            case "true", "0" -> true;
            case "1" -> CommandPermissionLevels.LEVEL_MODERATORS.check(source.permissions());
            case "ops", "2" -> CommandPermissionLevels.LEVEL_GAMEMASTERS.check(source.permissions());
            case "3" -> CommandPermissionLevels.LEVEL_ADMINS.check(source.permissions());
            case "4" -> CommandPermissionLevels.LEVEL_OWNERS.check(source.permissions());
            default -> false;
        };
    }
}
