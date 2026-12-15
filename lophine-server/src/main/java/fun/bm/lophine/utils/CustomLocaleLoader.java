package fun.bm.lophine.utils;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import fun.bm.lophine.utils.markdown.MarkdownParser;
import fun.bm.lophine.utils.markdown.MarkdownTemplate;
import net.minecraft.locale.Language;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class CustomLocaleLoader {
    record Pack(Map<String, String> translations, Map<String, MarkdownTemplate> templates) {}

    private static final Logger LOGGER = LogUtils.getClassLogger();
    private static final String REPOSITORY = "LophineLabs/custom-lang";
    private static final String LEGACY_LANGUAGE = "zh_jqm";
    private static final Pattern VERSION = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]*");
    private static final Pattern RELEASE_TAG = Pattern.compile("[A-Za-z0-9._-]+");
    private static final Pattern TEMPLATE = Pattern.compile("lophine\\.command\\.tps\\.[a-z_.]+\\.md");
    private static final Pattern SHA256 = Pattern.compile("[0-9a-f]{64}");
    private static final int MAX_BYTES = 2 * 1024 * 1024;
    private final Path root;
    private final String version;
    private final Map<String, Pack> loaded = new HashMap<>();
    private JsonObject languages;

    CustomLocaleLoader(Path root, String version) {
        this.root = root;
        this.version = version;
    }

    private JsonObject fetchLanguages() throws IOException {
        if (!VERSION.matcher(version).matches()) throw new IOException("Invalid Minecraft version");
        JsonObject manifest = fetchJson("https://raw.githubusercontent.com/" + REPOSITORY
                + "/refs/heads/ver/" + version + "/release.json", 64 * 1024);
        if (manifest.has("languages")) return manifest.getAsJsonObject("languages");
        // Releases published before the multi-language index only specified a tag.
        if (!manifest.has("tag")) throw new IOException("Missing language index");
        JsonObject legacy = new JsonObject();
        legacy.add(LEGACY_LANGUAGE, manifest.get("tag"));
        return legacy;
    }

    // A null result delegates to Mojang. An indexed language stays custom even if its download fails.
    synchronized @Nullable Pack load(String language) {
        Pack existing = loaded.get(language);
        if (existing != null) return existing;
        // Keep the original single-language cache readable across upgrades.
        Path cache = LEGACY_LANGUAGE.equals(language) ? root : root.resolve(language);
        String asset = "lophine-" + version + "-" + language + ".zip";
        String directory = "locale/" + version + "/" + language + "/";
        Path current = cache.resolve("current.sha256");
        try {
            if (languages == null) languages = fetchLanguages();
            if (!languages.has(language)) return null;
            String tag = languages.get(language).getAsString();
            if (!RELEASE_TAG.matcher(tag).matches() || !tag.startsWith(version + "-" + language + "-")) {
                throw new IOException("Invalid Release tag for " + version + "/" + language);
            }
            JsonObject release = fetchJson("https://api.github.com/repos/" + REPOSITORY + "/releases/tags/" + tag, 256 * 1024);
            if (!tag.equals(release.get("tag_name").getAsString())) throw new IOException("Release tag mismatch");
            String hash = assetHash(release, asset);
            Path zip = cache.resolve(hash + ".zip");
            boolean downloaded = false;
            Pack pack;
            try {
                pack = readCached(cache, hash, directory);
            } catch (IOException | RuntimeException missingOrInvalid) {
                byte[] bytes = fetch("https://github.com/" + REPOSITORY + "/releases/download/" + tag + "/" + asset, MAX_BYTES);
                pack = verifyAndParse(bytes, hash, directory);
                Files.createDirectories(cache);
                replace(zip, bytes);
                downloaded = true;
            }
            String previous = Files.exists(current) ? Files.readString(current).trim() : "";
            if (!hash.equals(previous)) {
                replace(current, hash.getBytes(StandardCharsets.US_ASCII));
                if (SHA256.matcher(previous).matches()) {
                    try {
                        Files.deleteIfExists(cache.resolve(previous + ".zip"));
                    } catch (IOException ex) {
                        LOGGER.warn("Could not remove previous language pack", ex);
                    }
                }
            }
            loaded.put(language, pack);
            LOGGER.info("Verified Release {} from ver/{} SHA-256 {} ({}): {} translations, {} TPS templates", tag, version, hash,
                    downloaded ? "downloaded" : "cache hit", pack.translations.size(), pack.templates.size());
            return pack;
        } catch (IOException | RuntimeException unavailable) {
            LOGGER.warn("Unable to update {} from {}/ver/{}: {}", language, REPOSITORY, version, unavailable.toString());
            if (languages == null && !Files.isRegularFile(current) && Language.class.getResource(bundledPath(language)) == null) {
                return null;
            }
            try {
                Pack cached = readCached(cache, Files.readString(current).trim(), directory);
                LOGGER.info("Loaded verified offline locale {}", language);
                return cached;
            } catch (IOException | RuntimeException invalid) {
                LOGGER.warn("No verified cache for {}, falling back to built-in resources: {}", language, invalid.toString());
                return new Pack(Map.of(), Map.of());
            }
        }
    }

    static String bundledPath(String language) {
        return "/assets/lophine/vanilla-lang/" + language + ".json";
    }

    private static String assetHash(JsonObject release, String assetName) throws IOException {
        for (var item : release.getAsJsonArray("assets")) {
            var asset = item.getAsJsonObject();
            if (!assetName.equals(asset.get("name").getAsString())) continue;
            String digest = asset.get("digest").getAsString();
            if (digest.startsWith("sha256:") && SHA256.matcher(digest.substring(7)).matches()) {
                return digest.substring(7);
            }
            throw new IOException("Missing SHA-256 digest for " + assetName);
        }
        throw new IOException("Release has no " + assetName);
    }

    private static Pack readCached(Path cache, String hash, String directory) throws IOException {
        if (!SHA256.matcher(hash).matches()) throw new IOException("Invalid cached digest");
        try (InputStream in = Files.newInputStream(cache.resolve(hash + ".zip"))) {
            return verifyAndParse(readBounded(in, MAX_BYTES), hash, directory);
        }
    }

    private static Pack verifyAndParse(byte[] bytes, String hash, String directory) throws IOException {
        try {
            String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            if (!actual.equals(hash)) throw new IOException("Language pack SHA-256 mismatch");
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
        Map<String, String> translations = new HashMap<>();
        Map<String, MarkdownTemplate> templates = new HashMap<>();
        String markdownDirectory = directory + "markdown/";
        int remaining = MAX_BYTES;
        try (var zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null;) {
                byte[] content = readBounded(zip, remaining);
                remaining -= content.length;
                String path = entry.getName();
                if (path.equals(directory + "vanilla.json")) {
                    Language.loadFromJson(new ByteArrayInputStream(content), translations::put);
                } else if (path.startsWith(markdownDirectory)) {
                    String name = path.substring(markdownDirectory.length());
                    if (TEMPLATE.matcher(name).matches()) {
                        String text = new String(content, StandardCharsets.UTF_8).replace("\r\n", "\n").stripTrailing();
                        templates.put(name.substring(0, name.length() - 3), MarkdownParser.parse(text));
                    }
                }
            }
        }
        if (!translations.containsKey("death.attack.player") || !translations.containsKey("chat.type.advancement.task")
                || !templates.containsKey("lophine.command.tps.server.report")) {
            throw new IOException("Incomplete language pack in " + directory);
        }
        return new Pack(Map.copyOf(translations), Map.copyOf(templates));
    }

    private static JsonObject fetchJson(String url, int limit) throws IOException {
        return JsonParser.parseString(new String(fetch(url, limit), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static byte[] fetch(String url, int limit) throws IOException {
        var connection = (HttpURLConnection) URI.create(url).toURL().openConnection();
        connection.setRequestProperty("User-Agent", "Lophine-ServerLocale");
        connection.setConnectTimeout(6000);
        connection.setReadTimeout(8000);
        try (InputStream in = connection.getInputStream()) {
            return readBounded(in, limit);
        } finally {
            connection.disconnect();
        }
    }

    private static byte[] readBounded(InputStream in, int limit) throws IOException {
        byte[] bytes = in.readNBytes(limit + 1);
        if (bytes.length > limit) throw new IOException("Language pack exceeds size limit");
        return bytes;
    }

    private static void replace(Path path, byte[] bytes) throws IOException {
        Path temp = Files.createTempFile(path.getParent(), "locale-", ".tmp");
        try {
            Files.write(temp, bytes);
            Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
