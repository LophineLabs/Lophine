package fun.bm.lophine.bridge;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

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

    // CarpetServerClock.gameTime() -> long
    private static final MethodHandle GAME_TIME = staticMethod(CLOCK_CLASS, "gameTime", MethodType.methodType(long.class));

    /**
     * Game tick used for hopper-counter timing; -1 when the carpet clock is unavailable (feature off).
     */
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

    /**
     * Whether the wool hopper-counter rule is enabled. Its Lophine config holder
     * ({@code WoolHopperCounterConfig}) was removed with the TOML bridge, so this is permanently
     * disabled here; wool hopper counting is expected to be governed by carpet's native config when
     * reintroduced. Kept as an accessor so existing callers stay unchanged.
     */
    public static boolean woolHopperCounterEnabled() {
        return false;
    }

    // ---- ORG item shadow groups / overstack (fun.bm.lophine.carpet.org.*) ----
    private static final MethodHandle ORG_VANILLA_MAX_STACK = staticMethod("fun.bm.lophine.carpet.org.OrgGameplayHelper", "vanillaMaxStackSize", MethodType.methodType(int.class, net.minecraft.world.item.ItemStack.class));
    private static final MethodHandle ORG_EMPTY_CONTAINER = staticMethod("fun.bm.lophine.carpet.org.OrgGameplayHelper", "emptyContainer", MethodType.methodType(boolean.class, net.minecraft.world.item.component.ItemContainerContents.class));
    private static final MethodHandle ORG_SHADOW_MANAGED = staticMethod("fun.bm.lophine.carpet.org.OrgItemShadowGroups", "managed", MethodType.methodType(boolean.class, net.minecraft.world.item.ItemStack.class));
    private static final MethodHandle ORG_SHADOW_REVISION = staticMethod("fun.bm.lophine.carpet.org.OrgItemShadowGroups", "revision", MethodType.methodType(long.class, net.minecraft.world.item.ItemStack.class));

    /**
     * Vanilla max stack size honouring ORG overstack; falls back to the stack's own max when the module is absent.
     */
    public static int orgVanillaMaxStackSize(net.minecraft.world.item.ItemStack stack) {
        if (ORG_VANILLA_MAX_STACK == null) {
            return stack.getMaxStackSize();
        }
        try {
            return (int) ORG_VANILLA_MAX_STACK.invoke(stack);
        } catch (Throwable ignored) {
            return stack.getMaxStackSize();
        }
    }

    /**
     * ORG empty-container predicate; defaults to "no non-empty stacks" when the module is absent.
     */
    public static boolean orgEmptyContainer(net.minecraft.world.item.component.ItemContainerContents contents) {
        if (ORG_EMPTY_CONTAINER == null) {
            return !contents.nonEmptyItems().iterator().hasNext();
        }
        try {
            return (boolean) ORG_EMPTY_CONTAINER.invoke(contents);
        } catch (Throwable ignored) {
            return !contents.nonEmptyItems().iterator().hasNext();
        }
    }

    /**
     * Whether ORG manages this stack's shadow group; false when the module is absent.
     */
    public static boolean orgItemShadowManaged(net.minecraft.world.item.ItemStack stack) {
        if (ORG_SHADOW_MANAGED == null) {
            return false;
        }
        try {
            return (boolean) ORG_SHADOW_MANAGED.invoke(stack);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * ORG shadow-group revision; 0 when the module is absent.
     */
    public static long orgItemShadowRevision(net.minecraft.world.item.ItemStack stack) {
        if (ORG_SHADOW_REVISION == null) {
            return 0L;
        }
        try {
            return (long) ORG_SHADOW_REVISION.invoke(stack);
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    // ---- AMS update-suppression (holder GeneralCompatConfig removed with the TOML bridge; defaults) ----
    public static boolean amsUpdateSuppressionSilent() {
        return false;
    }

    public static String amsUpdateSuppressionCrashFix() {
        return "false";
    }

    // ---- CarpetMessenger ----
    private static final MethodHandle CARPET_PRINT_SERVER_MSG = staticMethod("fun.bm.lophine.carpet.CarpetMessenger", "print_server_message", MethodType.methodType(void.class, net.minecraft.server.MinecraftServer.class, net.minecraft.network.chat.Component.class));

    /**
     * Routes a server chat message through Carpet's messenger; no-op when the module is absent.
     */
    public static void carpetPrintServerMessage(net.minecraft.server.MinecraftServer server, net.minecraft.network.chat.Component message) {
        if (CARPET_PRINT_SERVER_MSG == null || server == null) {
            return;
        }
        try {
            CARPET_PRINT_SERVER_MSG.invoke(server, message);
        } catch (Throwable ignored) {
        }
    }

    // ---- CarpetAlternativeBlockPlacement ----
    private static final MethodHandle CARPET_FIRST_DIR_PROP = staticMethod("org.leavesmc.leaves.protocol.CarpetAlternativeBlockPlacement", "getFirstDirectionProperty", MethodType.methodType(net.minecraft.world.level.block.state.properties.EnumProperty.class, net.minecraft.world.level.block.state.BlockState.class));

    /**
     * First directional property of a block state, matching the carpet alternative-placement helper; vanilla fallback when absent.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.core.Direction> firstDirectionProperty(net.minecraft.world.level.block.state.BlockState state) {
        if (CARPET_FIRST_DIR_PROP != null) {
            try {
                return (net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.core.Direction>) CARPET_FIRST_DIR_PROP.invoke(state);
            } catch (Throwable ignored) {
            }
        }
        for (net.minecraft.world.level.block.state.properties.Property<?> property : state.getBlock().getStateDefinition().getProperties()) {
            if (property instanceof net.minecraft.world.level.block.state.properties.EnumProperty<?> enumProperty
                    && enumProperty.getValueClass() == net.minecraft.core.Direction.class) {
                return (net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.core.Direction>) (net.minecraft.world.level.block.state.properties.EnumProperty) enumProperty;
            }
        }
        return null;
    }

    private static MethodHandle staticMethod(String owner, String name, MethodType type) {
        try {
            Class<?> clazz = Class.forName(owner, false, CarpetAccess.class.getClassLoader());
            return MethodHandles.lookup().findStatic(clazz, name, type);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
