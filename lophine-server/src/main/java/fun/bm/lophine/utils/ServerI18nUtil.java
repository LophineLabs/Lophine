package fun.bm.lophine.utils;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import fun.bm.lophine.config.modules.function.LanguageConfig;
import fun.bm.lophine.utils.markdown.MarkdownArgs;
import fun.bm.lophine.utils.markdown.MarkdownI18n;
import fun.bm.lophine.utils.markdown.MarkdownTemplate;
import io.papermc.paper.ServerBuildInfo;
import io.papermc.paper.threadedregions.RegionizedServer;
import me.earthme.luminol.config.ConfigManager;
import me.earthme.luminol.config.ConfigsInstance;
import net.kyori.adventure.text.Component;
import net.minecraft.locale.DeprecatedTranslationsInfo;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.*;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/*
 * authored by: Helvetica Volubi <suisuroru@blue-millennium.fun>
 * modified by: Lumine1909 <133463833+Lumine1909@users.noreply.github.com>
 * Some diffs form Leaves
 */
public class ServerI18nUtil {
    private static final Logger logger = LogUtils.getClassLogger();
    private static final String VERSION = ServerBuildInfo.buildInfo().minecraftVersionId();
    private static final String BASE_PATH = "cache/lophine/" + VERSION + "/";
    private static final CustomLocaleLoader customLocales = new CustomLocaleLoader(Path.of(BASE_PATH, "external"), VERSION);
    private static final Map<String, Pair<String, List<String>>> registeredLanguage = register();
    private static final String manifestUrl = "https://launchermeta.mojang.com/mc/game/version_manifest.json";
    private static final String resourceBaseUrl = "https://resources.download.minecraft.net/";
    // pre-load
    private static CompletableFuture<Void> preloadTask;
    // final-load
    private static volatile boolean init;
    // paths
    private static String langPath;
    private static String assetsPath;
    private static String versionPath;
    private static String manifestPath;
    private static String packMcmetaPath;
    private static String langJsonPath;
    private static volatile String targetLangName;

    private static Map<String, Pair<String, List<String>>> register() {
        Map<String, Pair<String, List<String>>> paths = new HashMap<>();
        register(paths, "lophine", "assets/lophine/lang", "assets/lophine/markdown", List.of("zh_cn", "en_us"));
        return Map.copyOf(paths);
    }

    private static void register(Map<String, Pair<String, List<String>>> paths, @NotNull String registerName, @Nullable String jsonBase, @Nullable String markdownBase, @Nullable List<String> defaultLang) {
        List<String> lang = defaultLang == null ? List.of("en_us") : defaultLang.isEmpty() ? List.of("en_us") : defaultLang;
        if (jsonBase != null) paths.put(registerName, new Pair<>(normalizePath(jsonBase, true, true), lang));
        if (markdownBase != null) MarkdownI18n.add(normalizePath(markdownBase, false, true), lang);
    }

    private static String normalizePath(String path, boolean prefix, boolean suffix) {
        boolean edited = false;
        boolean hasPrefix = path.startsWith("/");
        if (!hasPrefix && prefix) {
            path = "/" + path;
            edited = true;
        } else if (hasPrefix && !prefix) {
            path = path.substring(1);
            edited = true;
        }

        boolean hasSubfix = path.endsWith("/");
        if (!hasSubfix && suffix) {
            path += "/";
            edited = true;
        } else if (hasSubfix && !suffix) {
            path = path.substring(0, path.length() - 1);
            edited = true;
        }

        return edited ? normalizePath(path, prefix, suffix) : path;
    }

    public static void reload() {
        String language = LanguageConfig.lang;
        if (Objects.equals(language, targetLangName)) {
            return;
        }
        init(true);
    }

    public static void init() {
        init(false);
    }

    public static synchronized void init(boolean reload) {
        String language = LanguageConfig.lang;
        if ("en_us".equals(language) || !language.matches(FileResolver.LANGUAGE_NAME)) {
            if (!"en_us".equals(language)) logger.warn("Invalid language code '{}', using en_us", language);
            targetLangName = "en_us";
            Language.inject(Language.DEFAULT_INSTANCE);
            MarkdownI18n.reload("en_us");
            loadConfigI18n();
            init = true;
            return;
        }
        targetLangName = language;
        logger.info("Starting load language: {}", language);
        if (!LanguageConfig.full_blocking_load || reload) {
            init = true;
            CompletableFuture.runAsync(() -> resolveLanguage(language, true));
        } else {
            resolveLanguage(language, false);
        }
    }

    private static void resolveLanguage(String language, boolean async) {
        CustomLocaleLoader.Pack pack = customLocales.load(language);
        synchronized (ServerI18nUtil.class) {
            // A config change can supersede a pending index or ZIP download.
            if (!language.equals(targetLangName) || !language.equals(LanguageConfig.lang)) return;
            if (pack != null) {
                loadCustomLanguage(language, pack);
                return;
            }
            langPath = BASE_PATH + "lang/" + language + ".json";
            langJsonPath = "minecraft/lang/" + language + ".json";
            if (async) {
                preloadTask.thenRunAsync(() -> loadI18n(language, 2));
            } else {
                loadI18n(language, 2);
            }
        }
    }

    private static void loadCustomLanguage(String language, CustomLocaleLoader.Pack pack) {
        Map<String, String> translations = new HashMap<>();
        Language.parseTranslations(translations::put, "/assets/minecraft/lang/en_us.json");
        boolean chinese = language.startsWith("zh_");
        Path chineseCache = Path.of(BASE_PATH, "lang", "zh_cn.json");
        if (chinese && Files.isRegularFile(chineseCache)) {
            try (InputStream stream = Files.newInputStream(chineseCache)) {
                Map<String, String> cached = new HashMap<>();
                Language.loadFromJson(stream, cached::put);
                translations.putAll(cached);
            } catch (IOException | RuntimeException e) {
                logger.warn("Unable to read cached zh_cn translations for {}", language, e);
            }
        }
        try (InputStream stream = Language.class.getResourceAsStream(CustomLocaleLoader.bundledPath(language))) {
            if (stream != null) Language.loadFromJson(stream, translations::put);
        } catch (IOException | RuntimeException e) {
            logger.warn("Failed to load bundled language {}", language, e);
        }
        String lophineLangPath = registeredLanguage.get("lophine").getFirst();
        Language.parseTranslations(translations::put, lophineLangPath + "en_us.json");
        if (chinese) Language.parseTranslations(translations::put, lophineLangPath + "zh_cn.json");
        translations.putAll(pack.translations());
        Language.inject(createLangInstance(translations, false));
        MarkdownI18n.reloadWithOverrides(language, List.of(chinese ? "zh_cn" : "en_us"), pack.templates());
        if (pack.translations().isEmpty()) {
            logger.info("Loaded fallback translations for {}", language);
        } else {
            logger.info("Successfully loaded language: {}", language);
        }
        loadConfigI18n();
        init = true;
    }

    public static void preInit() {
        assetsPath = BASE_PATH + "assets.json";
        versionPath = BASE_PATH + VERSION + ".json";
        manifestPath = BASE_PATH + "manifest.json";
        packMcmetaPath = BASE_PATH + "pack.mcmeta";
        preloadTask = CompletableFuture.runAsync(() -> preLoadI18n(2));
    }

    private static void preLoadI18n(int retryTime) {
        try {
            if (!Files.exists(Path.of(assetsPath))) {
                downloadAssets(true);
            }
            if (!Files.exists(Path.of(packMcmetaPath))) {
                downloadPackMcmeta(true);
            }
        } catch (UnsupportedLanguageException e) {
            logger.warn("Unsupported language: {}", LanguageConfig.lang);
            // Fallback to English
            final ConfigsInstance configsInstance = ConfigManager.getConfigs("lophine");
            configsInstance.setConfig(new String[]{"function", "language", "lang"}, "en_us");
            configsInstance.reloadAsync(true);
        } catch (Exception e) {
            if (e instanceof MalformedJsonException malformedJson) {
                malformedJson.clean();
            }
            logger.warn("Failed to download language list file: ", e);
            if (retryTime > 0) {
                preLoadI18n(retryTime - 1);
            } else {
                logger.error("Failed to download language list file for many times, skip pre-load language.");
            }
        }
    }

    private static synchronized void loadI18n(String lang, int retryTime) {
        if (!lang.equals(LanguageConfig.lang) || !lang.equals(targetLangName)) {
            return;
        }
        try {
            if (!Files.exists(Path.of(langPath))) {
                downloadLang(true);
            }
            Language.inject(createLangInstance());
            logger.info("Successfully loaded language: {}", lang);
            loadConfigI18n();
        } catch (Exception e) {
            if (e instanceof MalformedJsonException malformedJson) {
                malformedJson.clean();
            }
            logger.warn("Failed to load language file for {}", lang, e);
            if (retryTime > 0) {
                loadI18n(lang, retryTime - 1);
            } else {
                logger.error("Failed to load for many times, use default lang \"en_us\" instead");
            }
        } finally {
            init = true;
        }
    }

    private static void loadConfigI18n() {
        if (!LanguageConfig.allowAutoResetComments) {
            return;
        }
        if (init) {
            // Update the loaded config on the same scheduler as runtime config changes.
            RegionizedServer.getInstance().addTask(ServerI18nUtil::refreshConfigComments);
        } else {
            refreshConfigComments();
        }
    }

    private static void refreshConfigComments() {
        try {
            logger.info("Start trying to load localized comments.");
            ConfigManager.reloadComments();
            logger.info("Loaded all comments.");
        } catch (RuntimeException e) {
            logger.warn("Failed to load localized comments", e);
        }
    }

    private static void fetchResource(JsonObject langEntry, String langPath) throws IOException, InterruptedException {
        String hash = langEntry.get("hash").getAsString();
        if (hash == null || hash.length() < 2) {
            throw new IllegalArgumentException("Invalid hash value");
        }

        String langUrl = resourceBaseUrl + hash.substring(0, 2) + "/" + hash;
        fetchAndSave(langUrl, langPath);
    }

    private static void downloadLang(boolean fetchFromAssets) throws Exception {
        JsonObject json;
        if (!Files.exists(Path.of(assetsPath)) || (json = loadJson(assetsPath)) == null) {
            if (fetchFromAssets) {
                downloadAssets(true);
                downloadLang(false);
            }
            return;
        }

        JsonObject langEntry = json.getAsJsonObject("objects").getAsJsonObject(langJsonPath);

        if (langEntry == null) {
            throw new UnsupportedLanguageException();
        }

        fetchResource(langEntry, langPath);
    }

    private static void downloadPackMcmeta(boolean fetchFromAssets) throws Exception {
        JsonObject json;
        if (!Files.exists(Path.of(assetsPath)) || (json = loadJson(assetsPath)) == null) {
            if (fetchFromAssets) {
                downloadAssets(true);
                downloadPackMcmeta(false);
            }
            return;
        }

        JsonObject objects = json.getAsJsonObject("objects");
        JsonObject packEntry = objects == null ? null : objects.getAsJsonObject("pack.mcmeta");
        if (packEntry == null) {
            logger.warn("Asset index does not contain pack.mcmeta");
            return;
        }

        fetchResource(packEntry, packMcmetaPath);
    }

    private static void downloadAssets(boolean fetchFromVersion) throws Exception {
        JsonObject json;
        if (!Files.exists(Path.of(versionPath)) || (json = loadJson(versionPath)) == null) {
            if (fetchFromVersion) {
                downloadVersion(true);
                downloadAssets(false);
            }
            return;
        }

        JsonObject assetIndex = json.getAsJsonObject("assetIndex");
        String assetUrl = assetIndex.get("url").getAsString();
        fetchAndSave(assetUrl, assetsPath);
    }

    private static void downloadVersion(boolean fetchFromManifest) throws Exception {
        JsonObject json;
        if (!Files.exists(Path.of(manifestPath)) || (json = loadJson(manifestPath)) == null) {
            if (fetchFromManifest) {
                fetchAndSave(manifestUrl, manifestPath);
                downloadVersion(false);
            }
            return;
        }

        String versionUrl = null;
        for (JsonElement element : json.getAsJsonArray("versions")) {
            String id = element.getAsJsonObject().get("id").getAsString();
            String url = element.getAsJsonObject().get("url").getAsString();
            if (VERSION.equals(id)) {
                versionUrl = url;
                break;
            }
        }

        if (versionUrl == null) {
            throw new RuntimeException("Could not find version URL");
        }

        fetchAndSave(versionUrl, versionPath);
    }

    private static byte[] fetch(String urlString) throws IOException, InterruptedException {
        try {
            HttpResponse<String> response;
            try (HttpClient httpClient = HttpClient.newHttpClient()) {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(urlString))
                        .timeout(Duration.ofSeconds(10))
                        .build();
                response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            }

            int responseCode = response.statusCode();
            if (responseCode != 200) {
                logger.info("Unexpected response code: {}", responseCode);
                logger.info("Response body: {}", response.body());
                throw new UnsupportedEncodingException("Unexpected response code");
            } else {
                return response.body().getBytes();
            }
        } catch (Exception e) {
            logger.warn("Error in getting info!");
            throw e;
        }
    }

    private static void fetchAndSave(String url, String savePath) throws IOException, InterruptedException {
        byte[] data = fetch(url);
        Path outputPath = Path.of(savePath);
        Files.createDirectories(outputPath.getParent());
        Files.write(outputPath, data, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
    }

    private static boolean isLanguageRightToLeft(String lang) {
        if (lang == null || lang.isEmpty() || "en_us".equals(lang)) {
            return false;
        }
        try {
            if (packMcmetaPath == null) {
                return false;
            }
            if (!Files.exists(Path.of(packMcmetaPath))) {
                downloadPackMcmeta(true);
            }
            JsonObject json = loadJson(packMcmetaPath);
            if (json == null) {
                return false;
            }
            JsonObject language = json.getAsJsonObject("language");
            JsonObject info = language == null ? null : language.getAsJsonObject(lang);
            if (info == null) {
                return false;
            }
            JsonElement bidirectional = info.get("bidirectional");
            return bidirectional != null && bidirectional.isJsonPrimitive() && bidirectional.getAsBoolean();
        } catch (Exception e) {
            logger.warn("Failed to resolve RTL metadata for language {}", lang, e);
            return false;
        }
    }

    private static JsonObject loadJson(String path) {
        try {
            byte[] data = Files.readAllBytes(Paths.get(path));
            return JsonParser.parseString(new String(data)).getAsJsonObject();
        } catch (JsonSyntaxException e) {
            logger.warn("Corrupt json file!");
            throw new MalformedJsonException(e, path);
        } catch (Exception e) {
            logger.warn("Failed to load local JSON!");
            return null;
        }
    }

    private static Language createLangInstance() throws IOException {
        Map<String, String> map = new HashMap<>();
        parseTranslations(map::put);
        loadLophineI18n(map::put);
        MarkdownI18n.reload(targetLangName);
        return createLangInstance(map, isLanguageRightToLeft(targetLangName));
    }

    private static Language createLangInstance(Map<String, String> map, boolean defaultRightToLeft) {
        DeprecatedTranslationsInfo.loadFromDefaultResource().applyToMap(map);
        final Map<String, String> map1 = Map.copyOf(map);
        return new Language() {
            @Override
            public @NotNull String getOrDefault(@NotNull String key, @NotNull String defaultValue) {
                return map1.getOrDefault(key, defaultValue);
            }

            @Override
            public boolean has(@NotNull String id) {
                return map1.containsKey(id);
            }

            @Override
            public boolean isDefaultRightToLeft() {
                return defaultRightToLeft;
            }

            @Override
            public @NotNull FormattedCharSequence getVisualOrder(@NotNull FormattedText text) {
                return I18nBidi.visualOrder(text, defaultRightToLeft);
            }
        };
    }

    private static void loadLophineI18n(BiConsumer<String, String> bi) {
        loadLophineI18nDefault(bi);
        for (String targetPath : registeredLanguage.keySet()) {
            String targetFile = targetPath + targetLangName + ".json";
            if (Language.class.getResource(targetFile) != null) {
                Language.parseTranslations(bi, targetFile);
            }
        }
    }

    public static void loadLophineI18nDefault(BiConsumer<String, String> bi) {
        for (Map.Entry<String, Pair<String, List<String>>> entry : registeredLanguage.entrySet()) {
            String targetPath = entry.getKey();
            for (String lang : entry.getValue().getSecond()) {
                String targetFile = targetPath + lang + ".json";
                if (Language.class.getResource(targetFile) != null) {
                    Language.parseTranslations(bi, targetFile);
                }
            }
        }
    }

    private static void parseTranslations(BiConsumer<String, String> output) throws IOException {
        Path filePath = Path.of(langPath);
        try (InputStream fileStream = Files.newInputStream(filePath)) {
            Language.loadFromJson(fileStream, output);
        } catch (NoSuchFileException e) {
            logger.warn("Couldn't find language file: {}", langPath);
            throw e;
        } catch (JsonSyntaxException e) {
            throw new MalformedJsonException(e, langPath);
        } catch (Exception e) {
            logger.warn("Failed to load language from filesystem {}", filePath);
            throw e;
        }
    }

    public static @NotNull String getLocalizedText(String key) {
        return getLocalizedTextOrDefault(key, "");
    }

    public static @NotNull String getLocalizedTextOrDefault(String key, String defaultValue) {
        String current = Language.getInstance().getOrDefault(key, null);
        if (current != null) return current;
        return Language.DEFAULT_INSTANCE.getOrDefault(key, defaultValue);
    }

    public static @NotNull String getFormatedLocalizedText(String key, Object... args) {
        String template = ServerI18nUtil.getLocalizedText(key);
        for (int i = 0; i < args.length; i++) {
            template = template.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return template;
    }

    public static @NotNull String getFormatedLocalizedTextOrDefault(String key, String defaultValue, Object... args) {
        String template = ServerI18nUtil.getLocalizedTextOrDefault(key, defaultValue);
        for (int i = 0; i < args.length; i++) {
            template = template.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return template;
    }

    public static @NotNull MarkdownTemplate getMarkdownTemplate(String key) {
        return MarkdownI18n.get(key);
    }

    public static @NotNull Component getLocalizedComponent(String key) {
        return getMarkdownTemplate(key).render();
    }

    public static @NotNull Component getLocalizedComponent(String key, MarkdownArgs args) {
        return getMarkdownTemplate(key).render(args);
    }

    public static boolean isInit() {
        return init;
    }

    private static class UnsupportedLanguageException extends Exception {
    }

    private static class MalformedJsonException extends RuntimeException {
        private final Path path;

        protected MalformedJsonException(Throwable root, String path) {
            super(root);
            this.path = Path.of(path);
        }

        public void clean() {
            try {
                Files.delete(path);
            } catch (IOException e) {
                logger.info("Failed to delete malformed JSON file: {}", path);
            }
        }
    }
}
