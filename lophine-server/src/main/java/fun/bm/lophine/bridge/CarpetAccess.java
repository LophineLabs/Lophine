package fun.bm.lophine.bridge;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import me.earthme.luminol.api.config.ConfigsInstanceHooks;

/**
 * Always-compiled accessor for a few Lophine/carpet primitives that core (Leaves/Luminol) code
 * depends on, so that core does not hold a compile-time dependency on the carpet module and carpet
 * can be removed as an independent module. Each lookup resolves lazily; when the carpet module is
 * absent the accessors return a safe default (feature is disabled in that case).
 */
public final class CarpetAccess {
    private CarpetAccess() {
    }

    private static final String CLOCK_CLASS = "fun.bm.lophine.carpet.CarpetServerClock";
    private static final String WOOL_CONFIG_CLASS = "fun.bm.lophine.carpet.config.modules.WoolHopperCounterConfig";

    // CarpetServerClock.gameTime() -> long
    private static final MethodHandle GAME_TIME = staticMethod(CLOCK_CLASS, "gameTime", MethodType.methodType(long.class));
    // WoolHopperCounterConfig.hopperCounters -> boolean (static field)
    private static final MethodHandle WOOL_HOPPER_COUNTERS = staticField(WOOL_CONFIG_CLASS, "hopperCounters");

    // CarpetConfigHooks.INSTANCE -> ConfigsInstanceHooks (static field); null when carpet module absent.
    private static final Object CARPET_CONFIG_HOOKS = staticInstance("fun.bm.lophine.carpet.CarpetConfigHooks", "INSTANCE");

    /** Game tick used for hopper-counter timing; -1 when the carpet clock is unavailable (feature off). */
    public static long gameTime() {
        if (GAME_TIME == null) {
            return -1L;
        }
        try {
            return (long) GAME_TIME.invoke();
        } catch (Throwable ignored) {
            return -1L;
        }
    }

    /** Whether the wool hopper-counter carpet rule is enabled; false when the module is absent. */
    public static boolean woolHopperCounterEnabled() {
        if (WOOL_HOPPER_COUNTERS == null) {
            return false;
        }
        try {
            return (boolean) WOOL_HOPPER_COUNTERS.invoke();
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Carpet's config-hooks instance (implements the core ConfigsInstanceHooks), or null when absent. */
    public static ConfigsInstanceHooks carpetConfigHooks() {
        return CARPET_CONFIG_HOOKS instanceof ConfigsInstanceHooks hooks ? hooks : null;
    }

    private static MethodHandle staticMethod(String owner, String name, MethodType type) {
        try {
            Class<?> clazz = Class.forName(owner, false, CarpetAccess.class.getClassLoader());
            return MethodHandles.lookup().findStatic(clazz, name, type);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static MethodHandle staticField(String owner, String name) {
        try {
            Class<?> clazz = Class.forName(owner, false, CarpetAccess.class.getClassLoader());
            return MethodHandles.lookup().findStaticGetter(clazz, name, boolean.class);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object staticInstance(String owner, String fieldName) {
        try {
            Class<?> clazz = Class.forName(owner, false, CarpetAccess.class.getClassLoader());
            return clazz.getField(fieldName).get(null);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
