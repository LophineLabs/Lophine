package fun.bm.lophine.bridge;

import net.minecraft.world.entity.Entity;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Always-compiled accessor for the optional fakeplayer/bot module primitives that kept core code
 * (Servux PCA sync, luminol waypoints, Leaves update-suppression reporting) references. The
 * fakeplayer module is a separate, disableable module (and slated for removal in 26.4); when it is
 * absent these accessors report "not a fake player / not a bot", which is the correct default.
 */
public final class FakeplayerBridge {
    private FakeplayerBridge() {
    }

    private static final String BOT_CLASS = "org.leavesmc.leaves.bot.ServerBot";

    // Entity.isFakePlayer() is contributed by the fakeplayer module; null when absent.
    private static final MethodHandle IS_FAKE_PLAYER = virtualMethod("net.minecraft.world.entity.Entity", "isFakePlayer", MethodType.methodType(boolean.class));

    /**
     * Whether the entity is a fake player; false when the fakeplayer module is absent.
     */
    public static boolean isFakePlayer(Entity entity) {
        if (entity == null) {
            return false;
        }
        if (IS_FAKE_PLAYER != null) {
            try {
                return (boolean) IS_FAKE_PLAYER.invoke(entity);
            } catch (Throwable ignored) {
            }
        }
        return isServerBot(entity);
    }

    /**
     * Whether the object is a {@code org.leavesmc.leaves.bot.ServerBot}; false when the module is absent.
     */
    public static boolean isServerBot(Object object) {
        if (object == null) {
            return false;
        }
        try {
            Class<?> bot = Class.forName(BOT_CLASS, false, FakeplayerBridge.class.getClassLoader());
            return bot.isInstance(object);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static MethodHandle virtualMethod(String owner, String name, MethodType type) {
        try {
            Class<?> clazz = Class.forName(owner, false, FakeplayerBridge.class.getClassLoader());
            return MethodHandles.lookup().findVirtual(clazz, name, type);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
