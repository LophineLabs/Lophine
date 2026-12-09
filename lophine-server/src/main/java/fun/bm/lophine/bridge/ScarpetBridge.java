package fun.bm.lophine.bridge;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Core-side bridge for the carpet region-lease / scarpet native-work primitives that Leaves'
 * Servux paste depends on. It holds no compile-time dependency on the carpet module: methods are
 * resolved reflectively and, when the carpet module is absent, fall back to safe passthrough
 * behaviour (no draining, plain supplier execution). With the carpet module present it delegates to
 * the real primitives, preserving existing threading semantics.
 */
public final class ScarpetBridge {
    private ScarpetBridge() {
    }

    private static final String NATIVE_WORK = "carpet.script.external.ScarpetNativeWork";
    private static final String REGION_LEASE = "fun.bm.lophine.carpet.CarpetRegionLease";

    private static final MethodHandle IS_DRAINING = staticMethod(NATIVE_WORK, "isDraining",
            MethodType.methodType(boolean.class, MinecraftServer.class));
    private static final MethodHandle OBSERVE_NATIVE = staticMethod(NATIVE_WORK, "observeNative",
            MethodType.methodType(CompletableFuture.class, Entity.class, Supplier.class));
    private static final MethodHandle TRACK_NATIVE = staticMethod(NATIVE_WORK, "trackNative",
            MethodType.methodType(CompletableFuture.class, MinecraftServer.class, CompletableFuture.class));
    private static final MethodHandle RUN_VALUE = staticMethod(REGION_LEASE, "runValue",
            MethodType.methodType(CompletableFuture.class, ServerLevel.class, int.class, int.class, int.class, int.class, Function.class));
    // fun.bm.lophine.carpet.servux.ScarpetServuxNative.spawnNativeAsync(Entity, ServerLevel) -> CompletableFuture<Void>
    private static final MethodHandle SERVUX_SPAWN_NATIVE = staticMethod("fun.bm.lophine.carpet.servux.ScarpetServuxNative", "spawnNativeAsync",
            MethodType.methodType(CompletableFuture.class, Entity.class, ServerLevel.class));

    /**
     * Region-threaded Servux entity-tree spawn provided by the carpet module, or {@code null} when the
     * module is absent (callers then spawn synchronously on the owning region thread).
     */
    @Nullable
    @SuppressWarnings("unchecked")
    public static CompletableFuture<Void> spawnEntityAndPassengersNativeAsync(Entity entity, ServerLevel world) {
        if (SERVUX_SPAWN_NATIVE == null) {
            return null;
        }
        try {
            return (CompletableFuture<Void>) SERVUX_SPAWN_NATIVE.invoke(entity, world);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean isDraining(MinecraftServer server) {
        if (IS_DRAINING == null) {
            return false;
        }
        try {
            return (boolean) IS_DRAINING.invoke(server);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static <T> CompletableFuture<T> observeNative(@Nullable Entity owner, Supplier<T> operation) {
        if (OBSERVE_NATIVE == null) {
            return CompletableFuture.completedFuture(operation.get());
        }
        try {
            @SuppressWarnings("unchecked")
            CompletableFuture<T> future = (CompletableFuture<T>) OBSERVE_NATIVE.invoke(owner, operation);
            return future;
        } catch (Throwable problem) {
            CompletableFuture<T> failed = new CompletableFuture<>();
            failed.completeExceptionally(problem);
            return failed;
        }
    }

    public static <T> CompletableFuture<T> trackNative(MinecraftServer server, CompletableFuture<T> actual) {
        if (TRACK_NATIVE == null) {
            return actual;
        }
        try {
            @SuppressWarnings("unchecked")
            CompletableFuture<T> tracked = (CompletableFuture<T>) TRACK_NATIVE.invoke(server, actual);
            return tracked;
        } catch (Throwable ignored) {
            return actual;
        }
    }

    public static <T> CompletableFuture<T> runValue(ServerLevel world, int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ, Function<Object, T> action) {
        if (RUN_VALUE == null) {
            return CompletableFuture.completedFuture(action.apply(null));
        }
        try {
            @SuppressWarnings("unchecked")
            CompletableFuture<T> result = (CompletableFuture<T>) RUN_VALUE.invoke(world, minChunkX, minChunkZ, maxChunkX, maxChunkZ, (Function<Object, T>) action);
            return result;
        } catch (Throwable problem) {
            CompletableFuture<T> failed = new CompletableFuture<>();
            failed.completeExceptionally(problem);
            return failed;
        }
    }

    private static MethodHandle staticMethod(String owner, String name, MethodType type) {
        try {
            Class<?> clazz = Class.forName(owner, false, ScarpetBridge.class.getClassLoader());
            return MethodHandles.lookup().findStatic(clazz, name, type);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
