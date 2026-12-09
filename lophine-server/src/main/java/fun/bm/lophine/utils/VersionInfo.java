package fun.bm.lophine.utils;

import io.papermc.paper.ServerBuildInfo;

import java.util.Arrays;

public class VersionInfo {
    public static final String MINECRAFT_VERSION = ServerBuildInfo.buildInfo().minecraftVersionId();
    public static final int[] VERSION_ARRAY = Arrays.stream(ServerBuildInfo.buildInfo().minecraftVersionId().split("\\."))
            .mapToInt(Integer::parseInt).toArray();
    public static final String VERSION = MINECRAFT_VERSION + "-lophine-"
            + ServerBuildInfo.buildInfo().asString(ServerBuildInfo.StringRepresentation.VERSION_SIMPLE);
}
