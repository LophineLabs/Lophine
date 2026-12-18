package me.earthme.luminol.config.modules.function;

import io.anonymous.anonymous.data.BufferedLinearRegionFileFlusher;
import io.anonymous.anonymous.enums.EnumRegionFormat;
import me.earthme.luminol.api.config.annotation.ConfigClassInfo;
import me.earthme.luminol.api.config.annotation.ConfigInfo;
import me.earthme.luminol.api.config.annotation.DoNotLoad;
import me.earthme.luminol.api.config.annotation.NeedRun;
import me.earthme.luminol.api.config.enums.EnumConfigCategory;
import me.earthme.luminol.api.config.enums.EnumLoadType;
import me.earthme.luminol.api.config.enums.EnumRunnableType;
import me.earthme.luminol.config.IllegalFormatConversionExceptionWithOrigin;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

@ConfigClassInfo(category = EnumConfigCategory.FUNCTION, name = "region_format")
public class RegionFormatConfig {
    @DoNotLoad(when = EnumLoadType.RELOAD)
    @ConfigInfo(name = "format", allowAutoReset = false)
    public static EnumRegionFormat regionFormat = EnumRegionFormat.MCA;
    @DoNotLoad(when = EnumLoadType.RELOAD)
    @ConfigInfo(name = "blinear_compression_level")
    public static int blinearCompressionLevel = 1;
    @DoNotLoad(when = EnumLoadType.RELOAD)
    @ConfigInfo(name = "blinear_io_flush_delay_ms")
    public static int blinearIoFlushDelayMs = 3000;
    @DoNotLoad(when = EnumLoadType.RELOAD)
    @ConfigInfo(name = "blinear_io_thread_count")
    public static int blinearIoThreadCount = 6;

    @DoNotLoad
    public static volatile BufferedLinearRegionFileFlusher blinearFlusher = null;

    @NeedRun(when = EnumRunnableType.ON_LOADED)
    public void onLoaded(@Nullable Set<Exception> exs) {
        if (exs != null) {
            for (Exception e : exs) {
                if (e instanceof IllegalFormatConversionExceptionWithOrigin) {
                    throw new RuntimeException("Invalid region format: " + ((IllegalFormatConversionExceptionWithOrigin) e).getOrigin().toString());
                }
            }
        }

        startFlusherIfEnabled();
    }

    private static synchronized void startFlusherIfEnabled() {
        if (regionFormat == EnumRegionFormat.B_LINEAR && blinearFlusher == null) {
            checkCompressionLevel();
            blinearFlusher = new BufferedLinearRegionFileFlusher(blinearIoThreadCount, 20, blinearIoFlushDelayMs);
        }
    }

    public static void closeFlusherIfEnabled() {
        if (blinearFlusher != null) {
            MinecraftServer.LOGGER.info("Shutting down buffered linear flusher threads for 60 seconds");

            blinearFlusher.shutdown();
        }
    }

    private static void checkCompressionLevel() {
        if (RegionFormatConfig.blinearCompressionLevel > 23 || RegionFormatConfig.blinearCompressionLevel < 1) {
            MinecraftServer.LOGGER.error("BufferedLinear region compression level should be between 1 and 22 in config: {}", RegionFormatConfig.blinearCompressionLevel);
            MinecraftServer.LOGGER.error("Falling back to compression level 1.");
            RegionFormatConfig.blinearCompressionLevel = 1;
        }
    }
}