package fun.bm.lophine.utils.markdown;

import com.mojang.logging.LogUtils;
import fun.bm.lophine.utils.FileResolver;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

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
        reloadWithOverrides(targetLang, null, Map.of());
    }

    public static void reloadWithOverrides(String targetLang, @Nullable List<String> defaultLang, Map<String, MarkdownTemplate> overrides) {
        Map<String, MarkdownTemplate> compiled = new LinkedHashMap<>();
        for (MarkdownI18n instance : instances) {
            instance.reload(targetLang, defaultLang == null ? instance.DEFAULT_LANG : defaultLang, compiled);
        }
        compiled.putAll(overrides);
        cache = Map.copyOf(compiled);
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
