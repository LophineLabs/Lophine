package me.earthme.luminol.config;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import fun.bm.lophine.carpet.CarpetConfigHooks;
import me.earthme.luminol.api.config.TransformLogic;
import me.earthme.luminol.api.config.WorldValues;
import me.earthme.luminol.api.config.annotation.TransformedConfig;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

public class ConfigManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(ConfigManager.class);
    private static boolean initialized = false;
    private static final ConfigsInstanceBuilder builder = new ConfigsInstanceBuilder();
    private static final Map<String, ConfigsInstance> configfiles = new HashMap<>();
    private static final Map<String, WorldConfigHolder> worldHolders = new ConcurrentHashMap<>();
    private static final Collection<Runnable> runnableBeforeFinalLoad = new ConcurrentLinkedQueue<>();
    private static final Set<TransformingConfig> needTransformedConfigs = ConcurrentHashMap.newKeySet();
    private static final Set<Runnable> toRunLater = ConcurrentHashMap.newKeySet();
    // night-config's AsyncFileConfig debounces save() on a shared executor that the server
    // shuts down before the pending write runs. Its private saveNow() writes immediately on the
    // calling thread, which is what we flush at shutdown so no modification is lost.
    private static final Method ASYNC_SAVE_NOW = resolveAsyncSaveNow();

    private static Method resolveAsyncSaveNow() {
        try {
            Class<?> asyncClass = Class.forName("com.electronwill.nightconfig.core.file.AsyncFileConfig");
            Method method = asyncClass.getDeclaredMethod("saveNow");
            method.setAccessible(true);
            return method;
        } catch (Throwable t) {
            LOGGER.warn("Could not resolve night-config AsyncFileConfig.saveNow(); pending async config saves may be lost on shutdown", t);
            return null;
        }
    }

    /**
     * Register extra {@link ConfigsInstance}s with {@link #registerConfig} before calling this,
     * then they are included in the same preload.
     */
    public static void initConfigs() {
        WorldValues.setInstance(new ServerWorldValues()); // before config start register, make sure world values instance init
        registerConfig(builder.of("luminol", "me.earthme.luminol.config.modules"));
        registerConfig(builder.of("lophine", "fun.bm.lophine.config.modules")); // add lophine global config
        // Lophine start - add carpet config
        registerConfig(builder.of(
                new File("lophine_config"),
                "lophine_carpet",
                "lophine_carpet_config.toml",
                "lophinecarpetconfig",
                "fun.bm.lophine.carpet.config.modules",
                CarpetConfigHooks.INSTANCE,
                false
        ));
        // Lophine end - add carpet config
        preLoad();
    }

    public static void registerConfig(ConfigsInstance config) {
        configfiles.put(config.getName(), config);
    }

    public static void preLoad() {
        runForEachConfig(ConfigsInstance::preLoadConfig);
        acceptTransformedConfigs();
        runForEachConfig(ConfigsInstance::runBeforeServerInit);
    }

    public static void loadConfigFiles() {
        runTaskBeforeFinalLoad();
        // Finalize loading
        runForEachConfig(ConfigsInstance::finalizeLoadConfig);
        initialized = true;
    }

    public static void registerRunnableBeforeFinalLoad(Runnable runnable) {
        if (initialized) return;
        runnableBeforeFinalLoad.add(runnable);
    }

    public static void registerTransformedConfig(@NotNull String origin, @NotNull String target, @NotNull String originKey, @NotNull String targetKey, TransformedConfig transformedConfig) {
        if (initialized) return;
        needTransformedConfigs.add(new TransformingConfig(transformedConfig, origin, target, originKey, targetKey));
    }

    public static ConfigsInstance getConfigs(String name) {
        return configfiles.get(name);
    }

    public static ConfigsInstanceBuilder getBuilder() {
        return builder;
    }

    static void runTaskBeforeFinalLoad() {
        runnableBeforeFinalLoad.forEach(Runnable::run);
        runnableBeforeFinalLoad.clear();
    }

    public static void saveConfigs() {
        saveConfigs(true);
    }

    public static void saveConfigs(boolean sync) {
        CompletableFuture<Void> future = submitForEachConfig(ConfigsInstance::saveConfigs);
        if (sync) future.join();
        saveWorldConfigs();
    }

    /**
     * Flush any configuration save that is still pending (debounced but not yet written to disk)
     * and block until it has hit disk. Triggered at server shutdown so modifications made just
     * before shutdown are not dropped by the executor teardown. Does not run during normal
     * operation.
     */
    public static void awaitPendingSaves() {
        for (ConfigsInstance config : configfiles.values()) {
            flushToDisk(config.getFileInstance());
        }
        for (WorldConfigHolder holder : worldHolders.values()) {
            holder.flush();
        }
    }

    static void flushToDisk(CommentedFileConfig file) {
        if (file == null) {
            return;
        }
        try {
            if (ASYNC_SAVE_NOW != null && file.getClass().getSimpleName().equals("AsyncFileConfig")) {
                ASYNC_SAVE_NOW.invoke(file);
            } else {
                file.save();
            }
        } catch (Throwable t) {
            LOGGER.error("Failed to flush config {} to disk", file.getNioPath(), t);
        }
    }

    public static WorldConfigHolder loadWorldConfigs(@NotNull String worldName, @NotNull File worldFolder) {
        List<String> names = new ArrayList<>();
        List<WorldConfigInstance> loaded = new ArrayList<>();
        for (ConfigsInstance config : configfiles.values()) {
            if (!config.isWorldConfig()) {
                continue;
            }
            WorldConfigInstance instance = WorldConfigInstance.load(config, worldName, worldFolder);
            if (instance != null) {
                names.add(config.getName());
                loaded.add(instance);
            }
        }
        WorldConfigHolder holder = new WorldConfigHolder(
                worldName,
                names.toArray(new String[0]),
                loaded.toArray(new WorldConfigInstance[0])
        );
        WorldConfigHolder previous = worldHolders.put(worldName, holder);
        if (previous != null && previous != holder) {
            previous.close();
        }
        return holder;
    }

    public static WorldConfigHolder loadWorldConfigs(@NotNull Level level) {
        return loadWorldConfigs(level.getWorld().getName(), level.getWorld().getWorldFolder());
    }

    public static @Nullable WorldConfigHolder getWorldConfigs(String worldName) {
        return worldHolders.get(worldName);
    }

    public static void saveWorldConfigs() {
        worldHolders.values().forEach(WorldConfigHolder::save);
    }

    public static void unloadWorldConfigs(String worldName, boolean save) {
        WorldConfigHolder holder = worldHolders.remove(worldName);
        if (holder == null) {
            return;
        }
        if (save) {
            holder.save();
        }
        holder.close();
    }

    static void reloadWorldOverlays(ConfigsInstance parent) {
        if (!parent.isWorldConfig()) {
            return;
        }
        for (WorldConfigHolder holder : worldHolders.values()) {
            holder.reload(parent.getName());
        }
    }

    /**
     * Rebuild every loaded level's world-config copy from live globals plus that world's overrides.
     */
    static void refreshWorldSnapshots() {
        for (WorldConfigHolder holder : worldHolders.values()) {
            holder.rebuildSnapshot();
        }
    }

    public static void acceptTransformedConfigs() {
        Set<ConfigsInstance> toReload = new HashSet<>();
        for (TransformingConfig entry : needTransformedConfigs) {
            TransformedConfig transformedConfig = entry.info();
            ConfigsInstance origin = getConfigs(entry.origKey());
            ConfigsInstance target = getConfigs(entry.tarKey());
            if (origin == null || target == null) continue;
            CommentedFileConfig originConfig = origin.getFileInstance();
            CommentedFileConfig targetConfig = target.getFileInstance();

            final String oldConfigKeyName = entry.origPath();
            final String newConfigKeyName = entry.tarPath();
            Object oldValue = originConfig.get(oldConfigKeyName);
            if (oldValue != null) {
                boolean success = true;
                if (transformedConfig.transform()) {
                    try {
                        for (Class<? extends TransformLogic> logic : transformedConfig.transformLogic()) {
                            oldValue = logic.getDeclaredConstructor().newInstance().transform(oldValue);
                        }
                        targetConfig.set(newConfigKeyName, oldValue);
                        if (transformedConfig.transformComments()) {
                            targetConfig.setComment(newConfigKeyName, originConfig.getComment(oldConfigKeyName));
                        }
                    } catch (Exception e) {
                        success = false;
                        target.logger.error("Failed to transform removed config {}!", transformedConfig.name());
                    }
                }

                if (success) origin.removeConfig(oldConfigKeyName, transformedConfig.directory());
            }
            toReload.add(target);
            toReload.add(origin);
        }
        toReload.forEach(ConfigsInstance::saveConfigs);
        needTransformedConfigs.clear(); // free space when all done
    }

    public static void reloadComments() {
        for (ConfigsInstance config : Set.copyOf(configfiles.values())) {
            config.refreshComments();
        }
    }

    /**
     * Run {@code action} against every registered {@link ConfigsInstance} concurrently without waiting for them.
     */
    private static CompletableFuture<Void> submitForEachConfig(@NotNull Consumer<ConfigsInstance> action) {
        return CompletableFuture.allOf(configfiles.values().stream()
                .map(config -> CompletableFuture.runAsync(() -> action.accept(config)))
                .toArray(CompletableFuture[]::new));
    }

    /**
     * Run {@code action} against every registered {@link ConfigsInstance} concurrently and block until all of them finish.
     */
    private static void runForEachConfig(@NotNull Consumer<ConfigsInstance> action) {
        submitForEachConfig(action).join();
        invokeRunLater();
    }

    public static void runLater(Runnable runnable) {
        toRunLater.add(runnable);
    }

    public static void invokeRunLater() {
        if (toRunLater.isEmpty()) {
            return;
        }
        List<Runnable> tasks = List.copyOf(toRunLater);
        toRunLater.clear();
        tasks.forEach(Runnable::run);
    }
}
