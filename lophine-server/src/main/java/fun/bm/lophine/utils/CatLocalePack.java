package fun.bm.lophine.utils;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import fun.bm.lophine.utils.markdown.MarkdownParser;
import fun.bm.lophine.utils.markdown.MarkdownTemplate;
import net.minecraft.locale.Language;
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

record CatLocalePack(Map<String, String> translations, Map<String, MarkdownTemplate> templates) {
    private static final Logger LOGGER = LogUtils.getClassLogger();
    private static final String REPOSITORY = "wdsj-cmd/-";
    private static final Pattern VERSION = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]*");
    private static final Pattern RELEASE_TAG = Pattern.compile("[A-Za-z0-9._-]+");
    private static final Pattern TEMPLATE = Pattern.compile("lophine\\.command\\.tps\\.[a-z_.]+\\.md");
    private static final Pattern SHA256 = Pattern.compile("[0-9a-f]{64}");
    private static final int MAX_BYTES = 2 * 1024 * 1024;
    private static CatLocalePack loaded;

    static synchronized CatLocalePack load(Path cache, String version) {
        if (loaded != null) return loaded;
        String branch = "ver/" + version;
        String asset = "lophine-" + version + "-zh_jqm.zip";
        String directory = "locale/" + version + "/zh_jqm/";
        Path current = cache.resolve("current.sha256");
        try {
            if (!VERSION.matcher(version).matches()) throw new IOException("Invalid Minecraft version");
            JsonObject manifest = fetchJson("https://raw.githubusercontent.com/" + REPOSITORY + "/refs/heads/" + branch + "/release.json", 4096);
            String tag = manifest.get("tag").getAsString();
            if (!RELEASE_TAG.matcher(tag).matches() || !tag.startsWith(version + "-zh_jqm-")) {
                throw new IOException("Invalid Release tag for " + branch);
            }
            JsonObject release = fetchJson("https://api.github.com/repos/" + REPOSITORY + "/releases/tags/" + tag, 256 * 1024);
            if (!tag.equals(release.get("tag_name").getAsString())) throw new IOException("Release tag mismatch");
            String hash = assetHash(release, asset);
            Path zip = cache.resolve(hash + ".zip");
            boolean downloaded = false;
            CatLocalePack pack;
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
            loaded = pack;
            LOGGER.info("Verified Release {} from {} SHA-256 {} ({}): {} translations, {} TPS templates", tag, branch, hash,
                    downloaded ? "downloaded" : "cache hit", pack.translations.size(), pack.templates.size());
        } catch (IOException | RuntimeException unavailable) {
            LOGGER.warn("Unable to update zh_jqm from {}: {}", branch, unavailable.toString());
            try {
                loaded = readCached(cache, Files.readString(current).trim(), directory);
                LOGGER.info("Loaded verified offline locale zh_jqm");
            } catch (IOException | RuntimeException invalid) {
                LOGGER.warn("Using bundled zh_jqm: {}", invalid.toString());
                loaded = new CatLocalePack(Map.of(), Map.of());
            }
        }
        return loaded;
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

    private static CatLocalePack readCached(Path cache, String hash, String directory) throws IOException {
        if (!SHA256.matcher(hash).matches()) throw new IOException("Invalid cached digest");
        try (InputStream in = Files.newInputStream(cache.resolve(hash + ".zip"))) {
            return verifyAndParse(readBounded(in, MAX_BYTES), hash, directory);
        }
    }

    private static CatLocalePack verifyAndParse(byte[] bytes, String hash, String directory) throws IOException {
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
            throw new IOException("Incomplete zh_jqm language pack");
        }
        return new CatLocalePack(Map.copyOf(translations), Map.copyOf(templates));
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
        Path temp = Files.createTempFile(path.getParent(), "zh_jqm-", ".tmp");
        try {
            Files.write(temp, bytes);
            Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
