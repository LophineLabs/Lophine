package fun.bm.lophine.utils;

import com.mojang.logging.LogUtils;
import net.minecraft.locale.Language;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Handles the custom language provided by the user outside of the jar.
 *
 * <p>The custom language is only used when the server language is set to {@code custom},
 * and its layout inside {@code lophine_config/lang} is:
 * <pre>
 * lophine_config/lang/custom.json      translation keys
 * lophine_config/lang/custom/&lt;key&gt;.md markdown documents
 * </pre>
 * The bundled {@code en_us} resources are released as the template of that language,
 * and only missing files are written so that user edits are never overwritten.
 */
public final class CustomLanguageLoader {
    public static final String CUSTOM_LANG = "custom";
    public static final String TEMPLATE_LANG = "en_us";
    public static final Path BASE_DIR = Path.of("lophine_config", "lang");
    private static final String LANG_RESOURCE_ROOT = "/assets/lophine/lang/";
    private static final String MARKDOWN_RESOURCE_ROOT = "/assets/lophine/markdown/";
    private static final Logger logger = LogUtils.getClassLogger();

    private CustomLanguageLoader() {
    }

    public static boolean isCustomLang(@Nullable String lang) {
        return lang != null && CUSTOM_LANG.equalsIgnoreCase(lang.trim());
    }

    public static @NotNull Path jsonFile(String lang) {
        return BASE_DIR.resolve(lang + ".json");
    }

    public static @NotNull Path markdownDir(String lang) {
        return BASE_DIR.resolve(lang);
    }

    /**
     * Releases the bundled {@code en_us} translations and markdown documents as the template
     * of {@code lang}. Files that already exist are kept untouched.
     */
    public static void ensureTemplates(String lang) {
        try {
            Files.createDirectories(BASE_DIR);
            exportJsonTemplate(lang);
            exportMarkdownTemplates(lang);
        } catch (Exception e) {
            logger.warn("Failed to release language templates to {}", BASE_DIR.toAbsolutePath(), e);
        }
    }

    /**
     * Loads the custom translation file of the given language.
     *
     * <p>The file is parsed into a temporary map first, so a broken file never leaves partially
     * applied translations behind and the caller can fall back to the built-in resources.
     *
     * @return {@code true} only when the file exists and was parsed completely
     */
    public static boolean loadJson(String lang, BiConsumer<String, String> output) {
        Path file = jsonFile(lang);
        if (!Files.isRegularFile(file)) {
            return false;
        }
        Map<String, String> loaded = new HashMap<>();
        try (InputStream input = Files.newInputStream(file)) {
            Language.loadFromJson(input, loaded::put);
        } catch (Exception e) {
            logger.warn("Failed to load custom language file {}, falling back to the built-in language", file.toAbsolutePath(), e);
            return false;
        }
        loaded.forEach(output);
        logger.info("Loaded custom language file: {}", file.toAbsolutePath());
        return true;
    }

    private static void exportJsonTemplate(String lang) throws Exception {
        Path target = jsonFile(lang);
        if (Files.exists(target)) {
            return;
        }
        try (InputStream input = FileResolver.open(LANG_RESOURCE_ROOT + TEMPLATE_LANG + ".json")) {
            Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
        }
        logger.info("Released language template: {}", target.toAbsolutePath());
    }

    private static void exportMarkdownTemplates(String lang) throws Exception {
        List<FileResolver.Resource> resources = FileResolver.find(MARKDOWN_RESOURCE_ROOT + TEMPLATE_LANG, null, ".md");
        if (resources.isEmpty()) {
            return;
        }
        Path directory = markdownDir(lang);
        Files.createDirectories(directory);
        for (FileResolver.Resource resource : resources) {
            Path target = directory.resolve(resource.name() + ".md");
            if (Files.exists(target)) {
                continue;
            }
            try (InputStream input = FileResolver.open(resource.path())) {
                Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        logger.info("Released markdown language templates: {}", directory.toAbsolutePath());
    }
}
