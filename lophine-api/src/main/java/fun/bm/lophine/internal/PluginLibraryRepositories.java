package fun.bm.lophine.internal;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.regex.Pattern;
import org.eclipse.aether.repository.RemoteRepository;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@ApiStatus.Internal
public final class PluginLibraryRepositories {
    static final String GLOBAL_CENTRAL = "https://maven-central.storage-download.googleapis.com/maven2";
    static final String CHINA_CENTRAL = "https://maven.aliyun.com/repository/central";
    private static final String CHINA_REPOSITORY_ID = "lophine-central-cn";
    private static final Duration COUNTRY_TIMEOUT = Duration.ofSeconds(5);
    private static final Pattern COUNTRY_CODE = Pattern.compile("[A-Z]{2}");
    private static final String CONFIGURED_CENTRAL = configuredCentral(
        System.getenv("PAPER_DEFAULT_CENTRAL_REPOSITORY"),
        System.getProperty("org.bukkit.plugin.java.LibraryLoader.centralURL")
    );

    private PluginLibraryRepositories() {
    }

    public static String defaultCentral() {
        return CONFIGURED_CENTRAL == null ? GLOBAL_CENTRAL : CONFIGURED_CENTRAL;
    }

    static @Nullable String configuredCentral(@Nullable String environment, @Nullable String systemProperty) {
        return environment == null ? systemProperty : environment;
    }

    public static List<RemoteRepository> withRegionalMirror(List<RemoteRepository> repositories) {
        return withRegionalMirror(repositories, CONFIGURED_CENTRAL, () -> Location.IN_CHINA);
    }

    static List<RemoteRepository> withRegionalMirror(List<RemoteRepository> repositories, @Nullable String configuredCentral, BooleanSupplier inChina) {
        if (configuredCentral != null) {
            return repositories;
        }

        int centralIndex = -1;
        for (int index = 0; index < repositories.size(); ++index) {
            RemoteRepository repository = repositories.get(index);
            if (repository.getId().equals(CHINA_REPOSITORY_ID) || matchesUrl(repository, CHINA_CENTRAL)) {
                return repositories;
            }
            if (centralIndex == -1 && matchesUrl(repository, GLOBAL_CENTRAL)
                && repository.getAuthentication() == null && repository.getProxy() == null
                && !repository.isBlocked() && !repository.isRepositoryManager()) {
                centralIndex = index;
            }
        }

        if (centralIndex == -1 || !inChina.getAsBoolean()) {
            return repositories;
        }

        RemoteRepository central = repositories.get(centralIndex);
        RemoteRepository mirror = new RemoteRepository.Builder(CHINA_REPOSITORY_ID, central.getContentType(), CHINA_CENTRAL)
            .setReleasePolicy(central.getPolicy(false))
            .setSnapshotPolicy(central.getPolicy(true))
            .build();
        List<RemoteRepository> regional = new ArrayList<>(repositories);
        regional.add(centralIndex, mirror);
        return regional;
    }

    private static boolean matchesUrl(RemoteRepository repository, String url) {
        return repository.getUrl().equals(url) || repository.getUrl().equals(url + "/");
    }

    private static final class Location {
        // Resolve lazily when a plugin first needs the default repository. Failed lookups are cached too.
        private static final boolean IN_CHINA = detectChina(List.of(
            new CountryEndpoint(URI.create("https://ipinfo.io/country"), Function.identity()),
            new CountryEndpoint(URI.create("https://api.ip.sb/geoip"), PluginLibraryRepositories::jsonCountry)
        ), COUNTRY_TIMEOUT);
    }

    static String jsonCountry(String body) {
        return JsonParser.parseString(body).getAsJsonObject().get("country_code").getAsString();
    }

    static boolean detectChina(List<CountryEndpoint> endpoints, Duration timeout) {
        HttpClient client = HttpClient.newBuilder().connectTimeout(timeout).followRedirects(HttpClient.Redirect.NORMAL).build();
        var executor = Executors.newVirtualThreadPerTaskExecutor();
        try {
            List<Callable<String>> lookups = new ArrayList<>(endpoints.size());
            for (CountryEndpoint endpoint : endpoints) {
                lookups.add(() -> lookupCountry(client, endpoint, timeout));
            }
            return "CN".equals(executor.invokeAny(lookups, timeout.toNanos(), TimeUnit.NANOSECONDS));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException | TimeoutException exception) {
            return false;
        } finally {
            executor.shutdownNow();
            client.shutdownNow();
        }
    }

    private static String lookupCountry(HttpClient client, CountryEndpoint endpoint, Duration timeout) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(endpoint.uri())
            .timeout(timeout)
            .header("User-Agent", "Lophine-Plugin-Libraries")
            .GET()
            .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Country lookup returned HTTP " + response.statusCode());
        }
        String country = endpoint.decode().apply(response.body()).strip().toUpperCase(Locale.ROOT);
        if (!COUNTRY_CODE.matcher(country).matches()) {
            throw new IOException("Invalid country code");
        }
        return country;
    }

    record CountryEndpoint(@NotNull URI uri, @NotNull Function<String, String> decode) {
    }
}
