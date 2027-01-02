package fun.bm.lophine.utils.markdown;

import com.mojang.logging.LogUtils;
import fun.bm.lophine.utils.CustomLanguageLoader;
import fun.bm.lophine.utils.FileResolver;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MarkdownI18n {
    private static final Logger LOGGER = LogUtils.getClassLogger();
    private static volatile List<MarkdownI18n> instances = List.of();
    private static volatile Map<String, MarkdownTemplate> cache = Map.of();

    private final String RESOURCE_ROOT;
    private final List<String> DEFAULT_LANG;

    public MarkdownI18n(String path, List<String> defaultLang) {
        RESOURCE_ROOT = path;
        DEFAULT_LANG = defaultLang;
    }

    public static void add(String name, List<String> defaultLang) {
        List<MarkdownI18n> list = new ArrayList<>(instances);
        list.add(new MarkdownI18n(name, defaultLang));
        instances = List.copyOf(list);
    }

    public static void reload(String targetLang) {
        Map<String, MarkdownTemplate> compiled = new LinkedHashMap<>();
        for (MarkdownI18n instance : instances) {
            instance.reload(targetLang, instance.DEFAULT_LANG, compiled);
        }
        cache = Map.copyOf(compiled);
    }

    /**
     * Loads the bundled documents of the default languages first and then the documents
     * of the custom language directory, so the custom files take the final priority.
     *
     * <p>When the custom documents cannot be loaded completely, the bundled documents are kept
     * as the fallback and the custom files are ignored entirely.
     *
     * @return {@code true} only when every custom document was loaded successfully
     */
    public static boolean reloadCustom(String customLang) {
        Map<String, MarkdownTemplate> compiled = new LinkedHashMap<>();
        for (MarkdownI18n instance : instances) {
            instance.reload(null, instance.DEFAULT_LANG, compiled);
        }
        cache = Map.copyOf(compiled);
        Map<String, MarkdownTemplate> custom = new LinkedHashMap<>(compiled);
        for (MarkdownI18n instance : instances) {
            if (!instance.loadCustomLang(customLang, custom)) {
                return false;
            }
        }
        cache = Map.copyOf(custom);
        return true;
    }

    public void reload(String targetLang, List<String> defaultLang, Map<String, MarkdownTemplate> compiled) {
        for (String lang : defaultLang) {
            loadLang(lang, compiled);
        }
        if (targetLang != null && !targetLang.isBlank() && !defaultLang.contains(targetLang)) {
            loadLang(targetLang, compiled);
        }
    }

    public static @NotNull MarkdownTemplate get(String key) {
        MarkdownTemplate template = cache.get(key);
        return template != null ? template : MarkdownParser.parse("");
    }

    private void loadLang(String lang, Map<String, MarkdownTemplate> into) {
        try {
            for (FileResolver.Resource resource : FileResolver.find(RESOURCE_ROOT + lang, null, ".md")) {
                String source = read(resource.path());
                if (source == null) {
                    continue;
                }
                into.put(resource.name(), MarkdownParser.parse(strip(source)));
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to load markdown for language {}", lang, e);
        }
    }

    /**
     * Loads the custom documents of {@code lang} into {@code into}.
     *
     * <p>The documents are parsed into a temporary map first, so a broken directory never leaves
     * partially applied templates behind and the caller can fall back to the bundled documents.
     *
     * @return {@code false} only when the directory exists but cannot be loaded completely
     */
    private boolean loadCustomLang(String lang, Map<String, MarkdownTemplate> into) {
        Path directory = CustomLanguageLoader.markdownDir(lang);
        if (!Files.isDirectory(directory)) {
            return true;
        }
        Map<String, MarkdownTemplate> loaded = new LinkedHashMap<>();
        try {
            for (FileResolver.Resource resource : FileResolver.findInDirectory(directory, null, ".md")) {
                String source = readFile(Path.of(resource.path()));
                if (source == null) {
                    return false;
                }
                loaded.put(resource.name(), MarkdownParser.parse(strip(source)));
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to load custom markdown for language {}, falling back to the bundled documents", lang, e);
            return false;
        }
        into.putAll(loaded);
        return true;
    }

    private static String read(String path) {
        try (InputStream stream = MarkdownI18n.class.getResourceAsStream(path)) {
            if (stream == null) {
                return null;
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.warn("Failed to read markdown resource {}", path, e);
            return null;
        }
    }

    private static String readFile(Path path) {
        try {
            return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOGGER.warn("Failed to read custom markdown file {}", path, e);
            return null;
        }
    }

    private static String strip(String source) {
        if (source.startsWith("\uFEFF")) {
            source = source.substring(1);
        }
        source = source.replace("\r\n", "\n").replace('\r', '\n');
        if (source.endsWith("\n")) {
            return source.substring(0, source.length() - 1);
        }
        return source;
    }
}
