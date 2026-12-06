package carpet.script.external;

import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.papermc.paper.ServerBuildInfo;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

// Lophine - expose actual dedicated-server components instead of Fabric Loader metadata.
@ExtendModule(module = "carpet", part = "carpet")
public final class ServerMetadata
{
    private ServerMetadata() {}

    public static Map<String, String> versions()
    {
        Map<String, String> versions = new LinkedHashMap<>();
        ServerBuildInfo build = ServerBuildInfo.buildInfo();
        versions.put("minecraft", build.minecraftVersionId());
        versions.put("carpet", CarpetSettings.carpetVersion);
        versions.put(build.brandId().value(), build.asString(ServerBuildInfo.StringRepresentation.VERSION_SIMPLE));
        // Lophine - Fabric's Java builtin describes the specification, not the runtime patch release.
        versions.put("java", System.getProperty("java.specification.version").replaceFirst("^1\\.", ""));
        // Plugin names are normalized to lowercase IDs. Built-in IDs win collisions.
        for (Plugin plugin : Bukkit.getPluginManager().getPlugins())
        {
            versions.putIfAbsent(plugin.getPluginMeta().getName().toLowerCase(Locale.ROOT), plugin.getPluginMeta().getVersion());
        }
        return versions;
    }
}
