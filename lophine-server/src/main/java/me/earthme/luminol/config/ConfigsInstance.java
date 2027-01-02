package me.earthme.luminol.config;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.mojang.logging.LogUtils;
import fun.bm.lophine.utils.ServerI18nUtil;
import io.papermc.paper.threadedregions.RegionizedServer;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import me.earthme.luminol.api.config.*;
import me.earthme.luminol.api.config.annotation.*;
import me.earthme.luminol.api.config.enums.EnumConfigCategory;
import me.earthme.luminol.api.config.enums.EnumConfigData;
import me.earthme.luminol.api.config.enums.EnumLoadType;
import me.earthme.luminol.api.config.enums.EnumRunnableType;
import me.earthme.luminol.commands.config.ConfigCommand;
import me.earthme.luminol.utils.ClassLoadUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Configuration instance manager that handles loading, reloading and managing configuration modules.
 */
public class ConfigsInstance implements LuminolConfigsInstance {
    public final Logger logger = LogUtils.getClassLogger();

    // Basic configuration properties
    private final ClassLoader loader;
    private final File baseConfigFolder;
    private final File baseConfigFile;
    private final String name;          // Used to transform config to another config system
    private final String commandName;   // Used to register command
    private final String pack;          // Used to find all classes
    private final ConfigsInstanceHooks hooks;
    /**
     * Fields typed as {@link WorldValue}. {@code null} means this instance does not
     * keep a per-level copy of those keys.
     */
    private final Map<String, Field> worldConfigFields;

    // Storage collections
    private final Map<Object, Set<Exception>> allInstanced = new HashMap<>(); // add exception to map to store exceptions
    private final Map<String, Object> stagedConfigMap = new HashMap<>();
    private final Map<String, Object> defaultvalueMap = new HashMap<>();
    private final Map<Integer, String> uniqueIdMap = new Int2ObjectArrayMap<>();
    private final Map<String, String[]> suggestionsMap = new HashMap<>();

    // Constants and state flags
    public volatile boolean alreadyInit = false;
    private volatile boolean postingCommand = false;
    private CommentedFileConfig configFileInstance = null;

    /**
     * Private constructor to create a configuration instance
     */
    protected ConfigsInstance(
            @NotNull ClassLoader loader,
            @NotNull File base,
            @NotNull String name,
            @NotNull String file_name,
            @NotNull String command_name,
            @NotNull String pack,
            @NotNull ConfigsInstanceHooks hooks,
            @Nullable Map<String, Field> worldConfigFields
    ) {
        this.loader = loader;
        this.baseConfigFolder = base;
        this.name = name;
        this.pack = pack;
        this.commandName = command_name;
        this.baseConfigFile = new File(base, file_name);
        this.hooks = hooks;
        this.worldConfigFields = worldConfigFields;
    }

    // Lifecycle management methods
    // ========================================================================

    /**
     * Setup the configuration latch by registering the command
     */
    public synchronized void setupLatch() {
        if (alreadyInit || postingCommand) {
            return;
        }
        Runnable runLater = () -> {
            ConfigCommand command = new ConfigCommand(name, commandName, this);
            command.register();
            alreadyInit = true;
            postingCommand = false;
        };
        ConfigManager.runLater(runLater);
        postingCommand = true;
    }

    /**
     * Reload configuration with default settings (keeping comments)
     */
    public void reload() {
        reload(true);
    }

    /**
     * Reload configuration with option to keep comments
     */
    public void reload(boolean keepComments) {
        reload(keepComments, true);
    }

    public void reload(boolean keepComments, boolean needGlobal) {
        if (needGlobal) {
            RegionizedServer.ensureGlobalTickThread("Reload " + baseConfigFile.getName() + " off global region thread!");
        }
        Object snapshot = hooks.beforeReload(this);
        runUnloadTasks();
        dropAllInstanced();
        try {
            preLoadConfig(keepComments);
            finalizeLoadConfig();
            hooks.afterReload(this, snapshot);
            ConfigManager.reloadWorldOverlays(this);
        } catch (Exception e) {
            logger.error("Fail to load config file of {}.", name, e);
        }
    }

    /**
     * Initialize configuration if this config not register in server load stage
     */
    @Override
    public void initialize() throws IOException {
        preLoadConfig(true);
        ConfigManager.acceptTransformedConfigs();
        ConfigManager.runTaskBeforeFinalLoad();
        finalizeLoadConfig();
    }

    /**
     * Reload configuration asynchronously
     */
    public @NotNull CompletableFuture<Void> reloadAsync(boolean keepComments) {
        return CompletableFuture.runAsync(() -> reload(keepComments), task -> RegionizedServer.getInstance().addTask(() -> {
            try {
                task.run();
            } catch (Exception e) {
                logger.error("Fail to reload config of {}", name, e);
            }
        }));
    }

    /**
     * Clear all instantiated modules
     */
    public void dropAllInstanced() {
        allInstanced.clear();
    }

    /**
     * Run unload tasks for all modules
     */
    public void runUnloadTasks() {
        for (Object module : Set.copyOf(allInstanced.keySet())) {
            invokeNeedRunMethods(module, EnumRunnableType.ON_UNLOAD, null);
        }
    }

    /**
     * Finalize configuration loading by calling @NeedRun(ON_LOADED) methods for all modules
     */
    public void finalizeLoadConfig() {
        // Snapshot before iterating: an ON_LOADED hook may legitimately trigger another reload
        // of this same instance (e.g. the language config reloads localized comments), which
        // would otherwise mutate this map while it is being iterated.
        for (Map.Entry<Object, Set<Exception>> entry : Set.copyOf(allInstanced.entrySet())) {
            invokeNeedRunMethods(entry.getKey(), EnumRunnableType.ON_LOADED, entry.getValue());
        }
        // if the config load with exceptions but allowed, remove exceptions from the map
        allInstanced.replaceAll((_, _) -> null);
        setupLatch();
        saveConfigs();
        if (isWorldConfig()) {
            ConfigManager.refreshWorldSnapshots();
        }
    }

    /**
     * Refresh localized comments in the configuration file without unloading modules,
     * mutating live values, or re-registering commands and permissions.
     */
    public synchronized void refreshComments() {
        if (configFileInstance == null || allInstanced.isEmpty()) {
            return;
        }
        for (Object singleConfigModule : allInstanced.keySet()) {
            ConfigClassInfo configClassInfo = getConfigClassInfo(singleConfigModule);
            if (configClassInfo == null || configClassInfo.category() == EnumConfigCategory.REMOVED) {
                continue;
            }
            final List<String> category = buildConfigCategoryPath(configClassInfo);
            final String fullConfigBasePath = String.join(".", category);
            handleClassLevelComments(fullConfigBasePath, false);

            for (Field field : singleConfigModule.getClass().getDeclaredFields()) {
                if (!isManagedConfigField(field)) {
                    continue;
                }
                DoNotLoad doNotLoad = field.getAnnotation(DoNotLoad.class);
                if (doNotLoad != null && doNotLoad.when() == EnumLoadType.ALWAYS) {
                    continue;
                }
                ConfigInfo configInfo = field.getAnnotation(ConfigInfo.class);
                if (configInfo == null) {
                    continue;
                }
                applySectionComments(configClassInfo, configInfo, false);
                final String fullConfigKeyName = ConfigPaths.resolve(configClassInfo, configInfo);
                if (configFileInstance.contains(fullConfigKeyName)) {
                    applyFieldComment(fullConfigKeyName, field);
                }
            }
        }
        saveConfigs();
    }

    // Configuration loading methods
    // ========================================================================

    /**
     * Preload configuration with default settings (keeping comments)
     */
    public void preLoadConfig() {
        preLoadConfig(true);
    }

    /**
     * Preload configuration with option to keep comments
     */
    public void preLoadConfig(boolean keepComments) {
        baseConfigFolder.mkdirs();

        if (!baseConfigFile.exists()) {
            try {
                baseConfigFile.createNewFile();
            } catch (IOException e) {
                logger.error("Failed to create config file {}", baseConfigFile.getName(), e);
            }
        }
        if (configFileInstance != null) {
            configFileInstance.close();
        }

        configFileInstance = hooks.synchronousFileWrites()
                ? CommentedFileConfig.builder(baseConfigFile).sync().build()
                : CommentedFileConfig.of(baseConfigFile);
        configFileInstance.load();

        try {
            instanceAllModule();
            migrateConfigSections();
            hooks.aroundLoadModules(this, () -> loadAllModules(keepComments));
        } catch (Exception e) {
            logger.error("Failed to load config modules!", e);
            throw new RuntimeException(e);
        }

        saveConfigs();
    }

    /**
     * Move old section keys onto their current paths before modules read the file.
     */
    private void migrateConfigSections() {
        for (Object module : allInstanced.keySet()) {
            ConfigClassInfo classInfo = getConfigClassInfo(module);
            for (Field field : module.getClass().getDeclaredFields()) {
                ConfigInfo info = field.getAnnotation(ConfigInfo.class);
                if (info == null || info.section().isEmpty() || !isManagedConfigField(field)
                        || field.getAnnotation(DoNotLoad.class) != null)
                    continue;
                String legacy = ConfigPaths.legacy(classInfo, info);
                String target = ConfigPaths.resolve(classInfo, info);
                if (legacy.equals(target) || !configFileInstance.contains(legacy)) continue;
                if (!configFileInstance.contains(target)) {
                    configFileInstance.set(target, configFileInstance.get(legacy));
                    String comment = configFileInstance.getComment(legacy);
                    if (comment != null) configFileInstance.setComment(target, comment);
                }
                configFileInstance.remove(legacy);
                List<String> parents = new ArrayList<>(List.of(legacy.split("\\.")));
                parents.removeLast();
                while (!parents.isEmpty()) {
                    String parent = String.join(".", parents);
                    Object value = configFileInstance.get(parent);
                    if (!(value instanceof UnmodifiableConfig table) || !table.isEmpty()) break;
                    configFileInstance.remove(parent);
                    parents.removeLast();
                }
            }
        }
    }

    /**
     * Load all configuration modules
     */
    private void loadAllModules(boolean keepComments) {
        if (worldConfigFields != null) worldConfigFields.clear();
        hooks.beforeLoadModules(this, alreadyInit);
        Map<Object, Set<Exception>> stagedMap = new HashMap<>();
        for (Object instanced : allInstanced.keySet()) {
            Set<Exception> exceptions = loadForSingle(instanced, keepComments);
            if (exceptions != null) {
                stagedMap.put(instanced, exceptions);
            }
        }

        allInstanced.putAll(stagedMap);
        hooks.afterLoadModules(this, alreadyInit);
    }

    /**
     * Instantiate all configuration modules
     */
    private void instanceAllModule() throws NoSuchMethodException, InvocationTargetException,
            InstantiationException, IllegalAccessException {
        for (Class<?> clazz : ClassLoadUtil.getClasses(pack, loader)) {
            ConfigClassInfo configClassInfo = getConfigClassInfo(clazz);
            if (configClassInfo != null) {
                allInstanced.put(clazz.getConstructor().newInstance(), null);
            }
        }
    }

    /**
     * Load configuration for a single module
     */
    private @Nullable Set<Exception> loadForSingle(@NotNull Object singleConfigModule, boolean keepComments) {
        ConfigClassInfo configClassInfo = getConfigClassInfo(singleConfigModule);

        // Build configuration path and handle class comments
        final List<String> category = buildConfigCategoryPath(configClassInfo);
        final String fullConfigBasePath = String.join(".", category);
        handleClassLevelComments(fullConfigBasePath, keepComments);

        // Process each field in the module
        Field[] fields = singleConfigModule.getClass().getDeclaredFields();
        Set<Exception> exception = new HashSet<>();
        for (Field field : fields) {
            try {
                processConfigField(field, singleConfigModule, keepComments);
            } catch (Exception e) {
                exception.add(e);
            }
        }
        return exception.isEmpty() ? null : exception;
    }

    /**
     * Get ConfigClassInfo annotation from a config module
     */
    private ConfigClassInfo getConfigClassInfo(Object singleConfigModule) {
        Class<?> clazz = singleConfigModule instanceof Class<?> ? (Class<?>) singleConfigModule : singleConfigModule.getClass();
        return clazz.getAnnotation(ConfigClassInfo.class);
    }

    /**
     * Build configuration category path from ConfigClassInfo annotation
     */
    private List<String> buildConfigCategoryPath(ConfigClassInfo configClassInfo) {
        final List<String> category = new ArrayList<>();
        String name = configClassInfo.category().getBaseKeyName();
        if (name != null) category.add(name);
        category.addAll(List.of(configClassInfo.directory()));
        category.add(configClassInfo.name());
        return category;
    }

    private void applySectionComments(ConfigClassInfo module, ConfigInfo entry, boolean keepComments) {
        String[] directories = entry.directory();
        if (entry.section().isEmpty() && directories.length == 0) {
            return;
        }
        List<String> path = ConfigPaths.section(module, entry);
        if (!entry.section().isEmpty()) {
            handleClassLevelComments(String.join(".", path), keepComments);
        }
        for (String directory : directories) {
            path.add(directory);
            handleClassLevelComments(String.join(".", path), keepComments);
        }
    }

    private void applyFieldComment(String fullConfigKeyName, Field field) {
        String comments = ServerI18nUtil.getLocalizedText(name + "." + fullConfigKeyName + ".comment");
        if (isWorldValueField(field)) {
            String worldHint = ServerI18nUtil.getLocalizedText("luminol.config.file.is_world_config");
            if (!worldHint.isBlank()) {
                comments = comments.isBlank() ? worldHint : comments + "\n" + worldHint;
            }
        }
        if (!comments.isBlank()) {
            configFileInstance.setComment(fullConfigKeyName, comments);
        }
    }

    /**
     * Handle class-level comments for configuration
     */
    private void handleClassLevelComments(String fullConfigBasePath, boolean keepComments) {
        final String existingComment = configFileInstance.getComment(fullConfigBasePath);
        final String localizedComment = ServerI18nUtil.getLocalizedText(name + "." + fullConfigBasePath + ".comment");
        if (!keepComments) {
            // Force reset to localized default
            if (!localizedComment.isBlank()) {
                configFileInstance.setComment(fullConfigBasePath, localizedComment);
            }
        } else if (existingComment == null || existingComment.isBlank()) {
            // Only fill in when blank
            if (!localizedComment.isBlank()) {
                configFileInstance.setComment(fullConfigBasePath, localizedComment);
            }
        }
    }

    /**
     * Process a single configuration field
     */
    private void processConfigField(Field field, @NotNull Object singleConfigModule,
                                    boolean keepComments) throws IllegalAccessException {
        if (!isManagedConfigField(field)) {
            return;
        }

        // Check for special annotations
        DoNotLoad doNotLoad = field.getAnnotation(DoNotLoad.class);
        boolean skipLoad = doNotLoad != null && doNotLoad.when() == EnumLoadType.ALWAYS;
        boolean doNotReload = alreadyInit && doNotLoad != null && doNotLoad.when() == EnumLoadType.RELOAD;
        ConfigInfo configInfo = field.getAnnotation(ConfigInfo.class);

        if (configInfo == null) return;

        // Build full configuration key
        ConfigClassInfo moduleInfo = getConfigClassInfo(singleConfigModule);
        final String fullConfigKeyName = ConfigPaths.resolve(moduleInfo, configInfo);
        applySectionComments(moduleInfo, configInfo, keepComments);

        if (!alreadyInit) {
            uniqueIdMap.put(uniqueIdMap.size(), fullConfigKeyName);
        }

        if (skipLoad) return;

        field.setAccessible(true);
        Object currentValue = readConfigValue(field);
        if (currentValue instanceof Enum) {
            currentValue = ((Enum<?>) currentValue).name();
        }
        boolean removed = getConfigClassInfo(singleConfigModule).category() == EnumConfigCategory.REMOVED;

        if (worldConfigFields != null && isWorldValueField(field) && !removed) {
            worldConfigFields.put(fullConfigKeyName, field);
            Object live = field.get(null);
            if (live instanceof WorldValue<?> key) {
                WorldValues.bind(key, this.name, fullConfigKeyName);
            }
        }

        // Store default value if not initialized
        if (!alreadyInit && !removed) {
            defaultvalueMap.put(fullConfigKeyName, currentValue);
        }

        // Handle missing or removed configurations
        if (!configFileInstance.contains(fullConfigKeyName) || removed) {
            handleMissingOrRemovedConfig(field, fullConfigKeyName, configInfo, removed, doNotReload);
        } else {
            // Handle existing configurations
            handleExistingConfig(field, fullConfigKeyName, configInfo, doNotReload, keepComments);
        }

        // handle tasks need processed before config finalized
        if (!alreadyInit && hooks.registerFieldBeforeFinalLoad()) {
            for (Method method : singleConfigModule.getClass().getDeclaredMethods()) {
                NeedRun needRun = method.getAnnotation(NeedRun.class);
                if (needRun != null && needRun.when() == EnumRunnableType.BEFORE_FINAL_LOAD) {
                    method.setAccessible(true);
                    ConfigManager.registerRunnableBeforeFinalLoad(() ->
                            invokeNeedRunMethods(singleConfigModule, EnumRunnableType.BEFORE_FINAL_LOAD, null)
                    );
                }
            }
        }
    }

    /**
     * Handle missing or removed configuration entries
     */
    private void handleMissingOrRemovedConfig(Field field, String fullConfigKeyName,
                                              ConfigInfo configInfo, boolean removed, boolean doNotReload) throws IllegalAccessException {
        // Process transformed configurations
        processTransformedConfigs(field, fullConfigKeyName, removed);

        // Handle removed configurations
        if (removed) {
            configFileInstance.remove("removed");
            return;
        }

        // Skip if value already exists
        if (configFileInstance.get(fullConfigKeyName) != null) {
            return;
        }

        // Validate default value
        Object currentValue = readConfigValue(field);
        if (alreadyInit && hooks.restoreMissingToDefault() && defaultvalueMap.containsKey(fullConfigKeyName)) {
            currentValue = tryTransform(field, defaultvalueMap.get(fullConfigKeyName));
            if (!doNotReload) writeConfigValue(field, currentValue);
        }
        if (currentValue instanceof Enum) {
            currentValue = ((Enum<?>) currentValue).name();
        } else if (currentValue instanceof List<?> list) {
            if (!list.isEmpty() && list.getFirst() instanceof Enum<?>) {
                List<String> stringList = new ArrayList<>();
                for (Object item : list) {
                    if (item instanceof Enum<?> e) {
                        stringList.add(e.name());
                    } else {
                        stringList.add(item.toString());
                    }
                }
                currentValue = stringList;
            }
        }
        if (currentValue == null) {
            throw new UnsupportedOperationException("Config " + configInfo.name() + "tried to add an null default value!");
        }

        applyFieldComment(fullConfigKeyName, field);

        configFileInstance.add(fullConfigKeyName, currentValue);
    }

    /**
     * Process transformed configurations
     */
    private void processTransformedConfigs(Field field, String fullConfigKeyName, boolean removed) {
        for (TransformedConfig transformedConfig : field.getAnnotationsByType(TransformedConfig.class)) {
            final String oldConfigKeyName = String.join(".", transformedConfig.directory()) + "." + transformedConfig.name();

            if (!(Objects.equals(transformedConfig.originInstance(), "") || Objects.equals(transformedConfig.originInstance(), name))) {
                ConfigManager.registerTransformedConfig(transformedConfig.originInstance(), name,
                        oldConfigKeyName, fullConfigKeyName, transformedConfig);
            } else {
                Object oldValue = configFileInstance.get(oldConfigKeyName);
                if (oldValue != null) {
                    boolean success = true;

                    if (transformedConfig.transform() && !removed) {
                        try {
                            for (Class<? extends TransformLogic> logic : transformedConfig.transformLogic()) {
                                oldValue = logic.getDeclaredConstructor().newInstance().transform(oldValue);
                            }
                            configFileInstance.set(fullConfigKeyName, oldValue);
                        } catch (Exception e) {
                            success = false;
                            logger.error("Failed to transform removed config {}!", transformedConfig.name());
                        }

                        if (transformedConfig.transformComments()) {
                            configFileInstance.setComment(fullConfigKeyName,
                                    configFileInstance.getComment(oldConfigKeyName));
                        }
                    }

                    if (success) {
                        removeConfig(oldConfigKeyName, transformedConfig.directory());
                    }

                    applyFieldComment(fullConfigKeyName, field);

                    if (!removed && configFileInstance.get(fullConfigKeyName) != null) {
                        break;
                    }
                }
            }
        }
    }

    /**
     * Handle existing configuration entries
     */
    private void handleExistingConfig(Field field, String fullConfigKeyName,
                                      ConfigInfo configInfo, boolean doNotReload,
                                      boolean keepComments) throws IllegalAccessException, IllegalFormatConversionException {
        // Handle existing configurations
        Object actuallyValue = getActualConfigValue(fullConfigKeyName, field);

        IllegalFormatConversionException e0 = null;

        // Transform value if needed
        try {
            actuallyValue = tryTransform(field, actuallyValue);
            configFileInstance.set(fullConfigKeyName, actuallyValue);
        } catch (IllegalFormatConversionException e) {
            if (configInfo.allowAutoReset()) {
                actuallyValue = tryTransform(field, defaultvalueMap.get(fullConfigKeyName));
                e0 = e;
                logger.error("Failed to transform config {}, because of annotation of allowAutoReset, reset to default!", fullConfigKeyName);
            } else {
                logger.error("Failed to transform config {}, because of annotation of allowAutoReset, keep old value!", fullConfigKeyName);
                throw e;
            }
        }

        // Update field value if hot reload is supported
        if (!doNotReload) {
            writeConfigValue(field, actuallyValue);
        }

        if (!keepComments) {
            applyFieldComment(fullConfigKeyName, field);
        }

        // Store suggestions for command completion
        if (!alreadyInit) {
            CommandSuggestions commandSuggestions = field.getAnnotation(CommandSuggestions.class);
            if (commandSuggestions != null) {
                suggestionsMap.put(fullConfigKeyName, commandSuggestions.suggest());
            }
        }
        if (e0 != null) throw e0;
    }

    /**
     * Read the complete requested file without consuming staged values during cross-rule validation.
     */
    @Override
    public Object peekConfigValue(String key) {
        Object value = stagedConfigMap.containsKey(key)
                ? stagedConfigMap.get(key) : configFileInstance.get(key);
        if (value == null) value = defaultvalueMap.get(key);
        return value instanceof String text ? parseListFromString(text) : value;
    }

    @Override
    public void restoreDefaultFields() {
        for (Object module : allInstanced.keySet()) {
            ConfigClassInfo classInfo = getConfigClassInfo(module);
            for (Field field : module.getClass().getDeclaredFields()) {
                ConfigInfo info = field.getAnnotation(ConfigInfo.class);
                DoNotLoad loading = field.getAnnotation(DoNotLoad.class);
                if (info == null || !isManagedConfigField(field) || loading != null) continue;
                String key = ConfigPaths.resolve(classInfo, info);
                if (!defaultvalueMap.containsKey(key)) continue;
                try {
                    field.setAccessible(true);
                    writeConfigValue(field, tryTransform(field, defaultvalueMap.get(key)));
                } catch (IllegalAccessException failure) {
                    throw new IllegalStateException("Cannot restore default for " + key, failure);
                }
            }
        }
    }

    @Override
    public @NotNull Set<Object> getInstancedModules() {
        return Collections.unmodifiableSet(allInstanced.keySet());
    }

    @Override
    public void runBeforeFinalLoad(@NotNull Object module) {
        invokeNeedRunMethods(module, EnumRunnableType.BEFORE_FINAL_LOAD, null);
    }

    @Override
    public void registerBeforeFinalLoad(@NotNull Runnable runnable) {
        ConfigManager.registerRunnableBeforeFinalLoad(runnable);
    }

    /**
     * Get the actual configuration value, handling staged values
     */
    private Object getActualConfigValue(String fullConfigKeyName) {
        Object actuallyValue;
        if (stagedConfigMap.containsKey(fullConfigKeyName)) {
            actuallyValue = stagedConfigMap.get(fullConfigKeyName);
            if (actuallyValue == null) {
                actuallyValue = defaultvalueMap.get(fullConfigKeyName);
            }
            if (actuallyValue instanceof String v) {
                actuallyValue = parseListFromString(v);
            }
            stagedConfigMap.remove(fullConfigKeyName);
        } else {
            actuallyValue = configFileInstance.get(fullConfigKeyName);
        }
        return actuallyValue;
    }

    private Object getActualConfigValue(String fullConfigKeyName, Field field) {
        Object value = getActualConfigValue(fullConfigKeyName);
        if (field != null && value instanceof List<?> list && !list.isEmpty() && list.getFirst() instanceof String) {
            Class<?> elementType = getListElementType(field);
            if (elementType != null && elementType.isEnum()) {
                List<Object> transformedList = new ArrayList<>();
                for (Object item : list) {
                    String enumValue = item.toString();
                    Object enumConstant = Arrays.stream(elementType.getEnumConstants())
                            .filter(e -> ((Enum<?>) e).name().equalsIgnoreCase(enumValue))
                            .findFirst()
                            .orElseThrow(() -> new IllegalArgumentException("No enum constant " + elementType.getSimpleName() + "." + enumValue));
                    transformedList.add(enumConstant);
                }
                return Collections.unmodifiableList(transformedList);
            }
        }
        return value;
    }

    // Configuration manipulation methods
    // ========================================================================

    /**
     * Remove a configuration entry
     */
    public void removeConfig(String name, String[] keys) {
        configFileInstance.remove(name);
        Object configAtPath = configFileInstance.get(String.join(".", keys));
        if (configAtPath instanceof UnmodifiableConfig && ((UnmodifiableConfig) configAtPath).isEmpty() || configAtPath == null) {
            removeConfig(keys);
        }
    }

    /**
     * Remove a configuration entry
     */
    public void removeConfig(String key) {
        // split on literal dot to get path segments
        removeConfig(key, key.split("\\."));
    }

    /**
     * Recursively remove configuration entries
     */
    private void removeConfig(String[] keys) {
        configFileInstance.remove(String.join(".", keys));
        Object configAtPath = configFileInstance.get(String.join(".", Arrays.copyOfRange(keys, 1, keys.length)));
        if (configAtPath instanceof UnmodifiableConfig && ((UnmodifiableConfig) configAtPath).isEmpty()) {
            removeConfig(Arrays.copyOfRange(keys, 1, keys.length));
        }
    }

    /**
     * Set configuration value by keys array
     */
    public boolean setConfig(String[] keys, Object value) {
        return setConfig(String.join(".", keys), value);
    }

    /**
     * Parse a list from string representation
     */
    public Object parseListFromString(String input) {
        if (input.startsWith("[") && input.endsWith("]")) {
            String content = input.substring(1, input.length() - 1).trim();

            if (content.isEmpty()) {
                return new ArrayList<>();
            }

            List<String> result = new ArrayList<>();
            StringBuilder current = new StringBuilder();
            boolean inQuotes = false;
            boolean escapeNext = false;

            for (int i = 0; i < content.length(); i++) {
                char c = content.charAt(i);

                if (escapeNext) {
                    current.append(c);
                    escapeNext = false;
                } else if (c == '\\') {
                    escapeNext = true;
                } else if (c == '"') {
                    inQuotes = !inQuotes;
                } else if (c == ',' && !inQuotes) {
                    result.add(current.toString().trim());
                    current = new StringBuilder();
                } else {
                    current.append(c);
                }
            }

            if (!current.isEmpty()) {
                result.add(current.toString().trim());
            }

            return result.stream().map(s -> {
                if (s.startsWith("\"") && s.endsWith("\"") && s.length() >= 2) {
                    return s.substring(1, s.length() - 1);
                }
                return s;
            }).collect(Collectors.toList());
        }
        return input;
    }

    /**
     * Convert a list to its string representation
     */
    public String parseStringFromList(List<?> list) {
        String ret;
        if (list.isEmpty()) {
            return "[]";
        }
        if (list.getFirst() instanceof String) {
            ret = list.stream()
                    .map(obj -> {
                        String str = obj.toString();
                        if (str.contains(",") || str.contains("\"") || str.contains(" ") || str.contains("[")) {
                            str = str.replace("\"", "\\\"");
                            return "\"" + str + "\"";
                        }
                        return str;
                    })
                    .collect(Collectors.joining(", ", "[", "]"));
        } else if (list.getFirst() instanceof Number) {
            ret = list.stream()
                    .map(Object::toString)
                    .collect(Collectors.joining(", ", "[", "]"));
        } else if (list.getFirst() instanceof Enum<?>) {
            ret = list.stream()
                    .map(obj -> {
                        String str = ((Enum<?>) obj).name();
                        return "\"" + str + "\"";
                    })
                    .collect(Collectors.joining(", ", "[", "]"));
        } else {
            ret = list.stream()
                    .map(obj -> {
                        String str;
                        try {
                            str = (String) list.getFirst().getClass().getMethod("transformInList").invoke(obj);
                        } catch (Exception e) {
                            str = null;
                        }
                        return "\"" + str + "\"";
                    })
                    .collect(Collectors.joining(", ", "[", "]"));
        }
        return ret;
    }

    /**
     * Set configuration value by key
     */
    public boolean setConfig(String key, Object value) {
        if (configFileInstance.contains(key) && configFileInstance.get(key) != null) {
            stagedConfigMap.put(key, value);
            return true;
        }
        return false;
    }

    public enum SingleConfigResult {
        UPDATED, UNCHANGED, SAVED_FOR_RESTART, UNKNOWN_KEY
    }

    public synchronized SingleConfigResult applySingleConfig(final String key, final Object value, final boolean persist) throws IllegalAccessException {
        for (Object module : allInstanced.keySet()) {
            ConfigClassInfo classInfo = getConfigClassInfo(module);
            if (classInfo == null) continue;
            for (Field field : module.getClass().getDeclaredFields()) {
                ConfigInfo info = field.getAnnotation(ConfigInfo.class);
                if (info == null || !isManagedConfigField(field))
                    continue;
                if (!ConfigPaths.resolve(classInfo, info).equals(key)) continue;
                DoNotLoad loading = field.getAnnotation(DoNotLoad.class);
                if (loading != null && loading.when() == EnumLoadType.ALWAYS) return SingleConfigResult.UNKNOWN_KEY;
                field.setAccessible(true);
                Object converted = tryTransform(field, value);
                if (loading != null && loading.when() == EnumLoadType.RELOAD) {
                    if (!persist)
                        throw new IllegalStateException("This rule requires a server restart; use setDefault to save it.");
                    configFileInstance.set(key, converted);
                    stagedConfigMap.remove(key);
                    saveConfigs();
                    return SingleConfigResult.SAVED_FOR_RESTART;
                }
                Object previous = readConfigValue(field);
                boolean changed = !Objects.equals(previous, converted);
                if (changed) {
                    invokeNeedRunMethods(module, EnumRunnableType.ON_UNLOAD, null);
                    writeConfigValue(field, converted);
                    stagedConfigMap.remove(key);
                    invokeNeedRunMethods(module, EnumRunnableType.BEFORE_FINAL_LOAD, null);
                    invokeNeedRunMethods(module, EnumRunnableType.ON_LOADED, null);
                    if (isWorldConfig(key)) {
                        ConfigManager.refreshWorldSnapshots();
                    }
                    hooks.afterValueChanged(this, field, previous, readConfigValue(field));
                }
                stagedConfigMap.remove(key);
                if (persist) {
                    configFileInstance.set(key, converted);
                    saveConfigs();
                }
                return changed ? SingleConfigResult.UPDATED : SingleConfigResult.UNCHANGED;
            }
        }
        return SingleConfigResult.UNKNOWN_KEY;
    }

    /**
     * Attempt to transform a value to target type
     */
    private Object tryTransform(Field field, Object value) throws IllegalAccessException {
        Optional<Object> customized = hooks.tryTransform(this, field, value);
        if (customized.isPresent()) {
            return customized.get();
        }
        Class<?> targetType = configValueType(field);
        if (!targetType.isAssignableFrom(value.getClass())) {
            try {
                if (targetType == Integer.class) {
                    value = Integer.parseInt(value.toString());
                } else if (targetType == Double.class) {
                    value = Double.parseDouble(value.toString());
                } else if (targetType == Boolean.class) {
                    value = Boolean.parseBoolean(value.toString());
                } else if (targetType == Long.class) {
                    value = Long.parseLong(value.toString());
                } else if (targetType == Float.class) {
                    value = Float.parseFloat(value.toString());
                } else if (targetType == String.class) {
                    value = value.toString();
                } else if (targetType.isEnum()) {
                    String enumValue = value.toString();
                    // ignore case to match enum
                    value = Arrays.stream(targetType.getEnumConstants())
                            .filter(e -> ((Enum<?>) e).name().equalsIgnoreCase(enumValue))
                            .findFirst()
                            .orElseThrow(() -> new IllegalArgumentException("No enum constant " + targetType.getSimpleName() + "." + enumValue));
                } else if (List.class.isAssignableFrom(targetType) && value instanceof List<?> valueList) {
                    if (!valueList.isEmpty() && valueList.getFirst() instanceof String) {
                        Class<?> elementType = getListElementType(field);

                        if (elementType != null && elementType.isEnum()) {
                            List<Object> transformedList = new ArrayList<>();
                            for (Object item : valueList) {
                                String enumValue = item.toString();
                                Object enumConstant = Arrays.stream(elementType.getEnumConstants())
                                        .filter(e -> ((Enum<?>) e).name().equalsIgnoreCase(enumValue))
                                        .findFirst()
                                        .orElseThrow(() -> new IllegalArgumentException("No enum constant " + elementType.getSimpleName() + "." + enumValue));
                                transformedList.add(enumConstant);
                            }
                            value = Collections.unmodifiableList(transformedList);
                        }
                    }
                }
            } catch (Exception e) {
                logger.error("Failed to transform value {}!", value);
                throw new IllegalFormatConversionExceptionWithOrigin((char) 0, targetType, value);
            }
        }
        return value;
    }

    private static boolean isManagedConfigField(Field field) {
        int modifiers = field.getModifiers();
        if (!Modifier.isStatic(modifiers)) {
            return false;
        }
        if (isWorldValueField(field)) {
            return Modifier.isFinal(modifiers);
        }
        return !Modifier.isFinal(modifiers);
    }

    private static boolean isWorldValueField(Field field) {
        return field != null && WorldValue.class.isAssignableFrom(field.getType());
    }

    private static Object readConfigValue(Field field) throws IllegalAccessException {
        Object live = field.get(null);
        if (live instanceof WorldValue<?> key) {
            return key.global();
        }
        return live;
    }

    private static void writeConfigValue(Field field, Object value) throws IllegalAccessException {
        Object live = field.get(null);
        if (live instanceof WorldValue<?> key) {
            key.setGlobal(value);
            return;
        }
        field.set(null, value);
    }

    private static Class<?> configValueType(Field field) throws IllegalAccessException {
        Object live = readConfigValue(field);
        if (live != null) {
            return live.getClass();
        }
        throw new IllegalStateException("Config field " + field + " has no default value");
    }

    private Class<?> getListElementType(Field field) {
        java.lang.reflect.Type genericType = field.getGenericType();
        if (genericType instanceof java.lang.reflect.ParameterizedType parameterizedType) {
            java.lang.reflect.Type[] typeArguments = parameterizedType.getActualTypeArguments();
            if (typeArguments.length > 0 && typeArguments[0] instanceof Class) {
                return (Class<?>) typeArguments[0];
            }
        }
        return null;
    }

    /**
     * Save configuration to file
     */
    public void saveConfigs() {
        configFileInstance.save();
    }

    /**
     * Reset configuration by key
     */
    public void resetConfig(String key) {
        stagedConfigMap.put(key, null);
    }

    // Configuration retrieval methods
    // ========================================================================

    /**
     * Get default configuration value as string
     */
    public Object getDefaultConfig(String key) {
        return defaultvalueMap.get(key);
    }

    /**
     * Get configuration value as string by key
     */
    public String getConfig(String key) {
        return getConfigOrigin(key).toString();
    }

    /**
     * Get original configuration value by key
     */
    public <T> T getConfigOrigin(String key) {
        return configFileInstance.get(key);
    }

    @Override
    public boolean isWorldConfig() {
        return worldConfigFields != null;
    }

    @Override
    public boolean isWorldConfig(String key) {
        return worldConfigFields != null && worldConfigFields.containsKey(key);
    }

    public Set<String> getWorldConfigKeys() {
        return worldConfigFields != null ? Collections.unmodifiableSet(worldConfigFields.keySet()) : Collections.emptySet();
    }

    public List<String> completeWorldConfigPath(String partialPath) {
        Set<String> worldKeys = getWorldConfigKeys();
        List<String> result = new ArrayList<>();
        for (String suggestion : completeConfigPath(partialPath)) {
            for (String worldKey : worldKeys) {
                if (worldKey.equals(suggestion) || worldKey.startsWith(suggestion + ".")) {
                    result.add(suggestion);
                    break;
                }
            }
        }
        return result;
    }

    public List<String> getSingleWorldConfig(String key) {
        List<String> list = new ArrayList<>();
        for (String check : getSingleConfig(key)) {
            if (isWorldConfig(check)) {
                list.add(check);
            }
        }
        return list;
    }

    public List<String> getAllWorldConfigPaths(String currentPath) {
        return getWorldConfigKeys().stream()
                .filter(k -> k.startsWith(currentPath))
                .sorted()
                .toList();
    }

    /**
     * Resolve a world-config key for {@code level} from that level's copy.
     * Missing world values fall back to the global default.
     * Keys that are not {@link WorldValue} fields always use the global value.
     */
    @SuppressWarnings("unchecked")
    public <T> T getForWorld(@Nullable net.minecraft.world.level.Level level, String key) {
        if (level != null && isWorldConfig(key)) {
            WorldConfigHolder holder = level.luminolWorldConfig();
            if (holder != null) {
                return holder.get(this.name, key);
            }
        }
        return (T) getLiveFallback(key);
    }

    @SuppressWarnings("unchecked")
    <T> T getLiveFallback(String key) {
        if (worldConfigFields != null) {
            Field field = worldConfigFields.get(key);
            if (field != null) {
                try {
                    field.setAccessible(true);
                    Object live = readConfigValue(field);
                    if (live != null) {
                        return (T) live;
                    }
                } catch (IllegalAccessException ignored) {
                }
            }
        }
        if (configFileInstance != null) {
            T fileValue = configFileInstance.get(key);
            if (fileValue != null) {
                return fileValue;
            }
        }
        return (T) defaultvalueMap.get(key);
    }

    Object convertValue(String key, Object value) throws IllegalAccessException {
        if (worldConfigFields == null || value == null) {
            return value;
        }
        Field field = worldConfigFields.get(key);
        if (field == null) {
            return value;
        }
        field.setAccessible(true);
        return tryTransform(field, value);
    }

    /**
     * Get configuration suggestions by key
     */
    public String[] getConfigSuggestions(String key) {
        return suggestionsMap.get(key);
    }

    /**
     * Get the underlying configuration file instance
     */
    public CommentedFileConfig getFileInstance() {
        return configFileInstance;
    }

    /**
     * Get the name of the configuration instance
     */
    public String getName() {
        return name;
    }

    public File getBaseConfigFolder() {
        return baseConfigFolder;
    }

    // Configuration path completion methods
    // ========================================================================

    /**
     * Complete configuration path based on partial path
     */
    public List<String> completeConfigPath(String partialPath) {
        List<String> allPaths = getAllConfigPaths(partialPath);
        List<String> result = new ArrayList<>();

        for (String path : allPaths) {
            String remaining = path.substring(partialPath.length());
            if (remaining.isEmpty()) continue;

            int dotIndex = remaining.indexOf('.');
            String suggestion = (dotIndex == -1)
                    ? path
                    : partialPath + remaining.substring(0, dotIndex);

            if (!result.contains(suggestion)) {
                result.add(suggestion);
            }
        }
        return result;
    }

    /**
     * Get single configuration entries under a key
     */
    public List<String> getSingleConfig(String key) {
        List<String> list = new ArrayList<>();
        if (!key.endsWith(".")) {
            key += ".";
        }
        List<String> checkList = completeConfigPath(key);
        for (String check : checkList) {
            if (completeConfigPath(check + ".").isEmpty()) {
                list.add(check);
            }
        }
        return list;
    }

    /**
     * Get all configuration paths starting with current path
     */
    public List<String> getAllConfigPaths(String currentPath) {
        return defaultvalueMap.keySet().stream()
                .filter(k -> k.startsWith(currentPath))
                .toList();
    }

    public String getConfigPathById(int id) {
        return uniqueIdMap.get(id);
    }

    // Data retrieval methods
    // ========================================================================

    /**
     * Get configuration data
     */
    public Map<String, Map<EnumConfigData, Object>> getData(Collection<String> list, Collection<EnumConfigData> features) {
        Map<String, Map<EnumConfigData, Object>> map = new TreeMap<>();
        for (String key : list) {
            Map<EnumConfigData, Object> dataMap = new EnumMap<>(EnumConfigData.class);
            for (EnumConfigData feature : features) {
                switch (feature) {
                    case EnumConfigData.REAL_VALUE -> dataMap.put(feature, configFileInstance.get(key));
                    case EnumConfigData.VALUE -> dataMap.put(feature, parseDataToReadable(configFileInstance.get(key)));
                    case EnumConfigData.STRING_VALUE ->
                            dataMap.put(feature, parseDataToReadable(configFileInstance.get(key)).toString());
                    case EnumConfigData.COMMENT -> {
                        String comment = configFileInstance.getComment(key);
                        if (comment == null || comment.isEmpty()) {
                            comment = null;
                        }
                        dataMap.put(feature, comment);
                    }
                    case EnumConfigData.SUGGESTIONS -> {
                        String[] suggestions = getConfigSuggestions(key);
                        if (suggestions == null) {
                            if (configFileInstance.get(key) instanceof Enum<?> enumValue) {
                                Enum<?>[] values = enumValue.getClass().getEnumConstants();
                                suggestions = new String[values.length];
                                for (Enum<?> enumValue1 : values) {
                                    suggestions[enumValue1.ordinal()] = enumValue1.name();
                                }
                            }
                        }
                        dataMap.put(feature, suggestions);
                    }
                    case EnumConfigData.LOCALIZED_NAME -> {
                        String name = ServerI18nUtil.getLocalizedText(getName() + "." + key);
                        if (name.isEmpty()) {
                            name = ServerI18nUtil.getFormatedLocalizedTextOrDefault("general." + key, key);
                        }
                        dataMap.put(feature, name);
                    }
                    case EnumConfigData.UNIQUE_ID -> {
                        for (int i = 0; i < uniqueIdMap.size(); i++) {
                            if (uniqueIdMap.get(i).equals(key)) {
                                dataMap.put(feature, i);
                                break;
                            }
                        }
                    }
                    case EnumConfigData.CAN_DEFINED_BY_WORLD -> dataMap.put(feature, isWorldConfig(key));
                }
            }
            map.put(key, dataMap);
        }
        return map;
    }

    public Map<String, Map<EnumConfigData, Object>> getWorldData(WorldConfigInstance world, Collection<String> list, Collection<EnumConfigData> features) {
        Map<String, Map<EnumConfigData, Object>> map = getData(list, features);
        for (String key : list) {
            Map<EnumConfigData, Object> dataMap = map.get(key);
            if (dataMap == null) {
                continue;
            }
            Object value = world.get(key);
            if (dataMap.containsKey(EnumConfigData.VALUE)) {
                dataMap.put(EnumConfigData.VALUE, parseDataToReadable(value));
            }
            if (dataMap.containsKey(EnumConfigData.REAL_VALUE)) {
                dataMap.put(EnumConfigData.REAL_VALUE, value);
            }
            if (dataMap.containsKey(EnumConfigData.STRING_VALUE)) {
                Object readable = parseDataToReadable(value);
                dataMap.put(EnumConfigData.STRING_VALUE, readable == null ? null : readable.toString());
            }
        }
        return map;
    }

    private Object parseDataToReadable(Object value) {
        if (value instanceof List<?> list1) {
            return parseStringFromList(list1);
        } else if (value instanceof Enum) {
            return ((Enum<?>) value).name();
        }
        return value;
    }

    /**
     * Clean up unused configuration entries
     */
    public void clean() {
        Map<String, Object> validValues = new HashMap<>();
        Map<String, String> validComments = new HashMap<>();
        for (String key : defaultvalueMap.keySet()) {
            validValues.put(key, configFileInstance.get(key));
            validComments.put(key, configFileInstance.getComment(key));
        }
        configFileInstance.clear();
        validValues.forEach(configFileInstance::set);
        validComments.forEach(configFileInstance::setComment);
        saveConfigs();
    }

    public void runBeforeServerInit() {
        for (Map.Entry<Object, Set<Exception>> entry : allInstanced.entrySet()) {
            invokeNeedRunMethods(entry.getKey(), EnumRunnableType.BEFORE_SERVER_INIT, entry.getValue());
        }
    }

    private void invokeNeedRunMethods(Object module, EnumRunnableType type, @Nullable Set<Exception> exs) {
        for (Method method : module.getClass().getDeclaredMethods()) {
            NeedRun needRun = method.getAnnotation(NeedRun.class);
            if (needRun != null && needRun.when() == type) {
                Runnable runnable = () -> {
                    try {
                        method.setAccessible(true);
                        Class<?>[] paramTypes = method.getParameterTypes();
                        Object[] args = new Object[paramTypes.length];
                        for (int i = 0; i < paramTypes.length; i++) {
                            if (CommentedFileConfig.class.isAssignableFrom(paramTypes[i])) {
                                args[i] = configFileInstance;
                            } else if (Set.class.isAssignableFrom(paramTypes[i])) {
                                args[i] = exs;
                            }
                        }
                        Object invokeTarget = Modifier.isStatic(method.getModifiers()) ? null : module.getClass().getDeclaredConstructor().newInstance();
                        method.invoke(invokeTarget, args);
                    } catch (Exception e) {
                        logger.error("Failed to invoke @NeedRun({}) method {} on {}",
                                type, method.getName(), module.getClass().getSimpleName(), e);
                        throw new RuntimeException(e);
                    }
                };
                if (needRun.mustRunInMainThreadWhenInit()) {
                    ConfigManager.runLater(runnable);
                } else {
                    runnable.run();
                }
            }
        }
    }
}
