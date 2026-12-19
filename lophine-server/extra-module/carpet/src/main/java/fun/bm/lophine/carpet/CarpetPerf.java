package fun.bm.lophine.carpet;

import ca.spottedleaf.leafprofiler.LProfilerRegistry;
import carpet.CarpetSettings;
import fun.bm.lophine.carpet.command.CarpetCommandFeedback;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.papermc.paper.threadedregions.RegionizedServer;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FileUtil;
import net.minecraft.util.FileZipper;
import net.minecraft.util.Util;
import net.minecraft.util.profiling.EmptyProfileResults;
import net.minecraft.util.profiling.ProfileResults;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.metrics.MetricCategory;
import net.minecraft.util.profiling.metrics.MetricSampler;
import net.minecraft.util.profiling.metrics.profiling.ActiveMetricsRecorder;
import net.minecraft.util.profiling.metrics.profiling.ServerMetricsSamplersProvider;
import net.minecraft.util.profiling.metrics.storage.MetricsPersister;
import org.apache.commons.io.FileUtils;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;

/** Vanilla ten-second metrics recorder driven by the Folia global tick. */
@ExtendModule(module = "carpet", part = "carpet")
public final class CarpetPerf {
    private static volatile @Nullable CarpetPerf current;
    private final CommandSourceStack requester;
    private final long started = System.nanoTime();
    private final AtomicLong ticks = new AtomicLong();
    private final AtomicLong tasks = new AtomicLong();
    private final ActiveMetricsRecorder recorder;
    private Profiler.@Nullable Scope scope;
    private boolean stopping;

    private CarpetPerf(CommandSourceStack source) {
        this.requester = source;
        // The vanilla runtime registry enumerates unrelated event loops from a WeakHashMap.
        // Only sample this JVM and owner-published durations on the dedicated global loop.
        var metrics = new HashSet<MetricSampler>();
        metrics.add(ServerMetricsSamplersProvider.tickTimeSampler(Util.timeSource()));
        metrics.add(MetricSampler.create("completed region ticks ns", MetricCategory.TICK_LOOP, () -> ticks.getAndSet(0L)));
        metrics.add(MetricSampler.create("between ticks ns", MetricCategory.TICK_LOOP, () -> tasks.getAndSet(0L)));
        metrics.add(MetricSampler.create("heap MiB", MetricCategory.JVM, () ->
                (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576.0));
        if (java.lang.management.ManagementFactory.getOperatingSystemMXBean() instanceof com.sun.management.OperatingSystemMXBean os) {
            metrics.add(MetricSampler.create("process CPU percent", MetricCategory.CPU, () -> os.getProcessCpuLoad() * 100.0));
        }
        this.recorder = ActiveMetricsRecorder.createStarted(ignored -> metrics, Util.timeSource(),
                work -> Util.ioPool().execute(() -> {
                    try {
                        work.run();
                    } catch (RuntimeException failure) {
                        abort(failure);
                    }
                }), new MetricsPersister("server"), this::stopped, this::save);
    }

    public static int request(CommandSourceStack source, boolean start) {
        RegionizedServer.getInstance().addTask(() -> {
            if (source.getServer().hasStopped()) return;
            CarpetPerf active = current;
            if (start) {
                if (active != null || source.getServer().isRecordingMetrics()) {
                    CarpetCommandFeedback.send(source, Component.translatable("commands.perf.alreadyRunning"), true);
                    return;
                }
                try {
                    current = new CarpetPerf(source);
                } catch (RuntimeException failure) {
                    CarpetSettings.LOG.error("Could not start Folia metrics", failure);
                    CarpetCommandFeedback.send(source, Component.translatable("commands.perf.reportFailed"), true);
                    return;
                }
                CarpetCommandFeedback.send(source, Component.translatable("commands.perf.started"), false);
            } else if (active == null || active.stopping) {
                CarpetCommandFeedback.send(source, Component.translatable("commands.perf.notRunning"), true);
            } else {
                active.stopping = true;
                active.recorder.end();
            }
        });
        return 0;
    }

    public static void beginTick() {
        CarpetPerf active = current;
        if (active == null) return;
        try {
            active.recorder.startTick();
            active.scope = Profiler.use(active.recorder.getProfiler());
        } catch (RuntimeException failure) {
            active.abort(failure);
        }
    }

    public static void endTick() {
        CarpetPerf active = current;
        if (active == null || active.scope == null) return;
        try {
            active.scope.close();
            active.recorder.endTick();
        } catch (RuntimeException failure) {
            active.abort(failure);
        } finally {
            active.scope = null;
        }
    }

    static void completedWork(int id, long start, long end) {
        CarpetPerf active = current;
        if (active == null) return;
        long nanos = Math.max(0L, end - Math.max(start, active.started));
        if (id == LProfilerRegistry.TICK) active.ticks.addAndGet(nanos);
        else if (id == LProfilerRegistry.IN_BETWEEN_TICK) active.tasks.addAndGet(nanos);
    }

    public static void shutdown() {
        CarpetPerf active = current;
        current = null;
        if (active != null) active.recorder.cancel();
    }

    private void stopped(ProfileResults results) {
        if (current == this) current = null;
        if (results == EmptyProfileResults.EMPTY) return;
        double seconds = results.getNanoDuration() / 1.0E9;
        int count = results.getTickDuration();
        CarpetCommandFeedback.send(requester, Component.translatable("commands.perf.stopped",
                String.format(Locale.ROOT, "%.2f", seconds), count,
                String.format(Locale.ROOT, "%.2f", seconds > 0.0 ? count / seconds : 0.0)), false);
    }

    private void save(Path report) {
        try {
            String prefix = Util.getFilenameFormattedDateTime() + "-folia-" + SharedConstants.getCurrentVersion().id();
            String name = FileUtil.findAvailableName(MetricsPersister.PROFILING_RESULTS_DIR, prefix, ".zip");
            try (FileZipper zip = new FileZipper(MetricsPersister.PROFILING_RESULTS_DIR.resolve(name))) {
                zip.add(Path.of("system.txt"), "Minecraft " + SharedConstants.getCurrentVersion().id() + "\nJava " + Runtime.version()
                        + "\nTick time is the global tick duration in ns. Regional values sum work completed between samples. "
                        + "Parallel work can exceed wall time.\n");
                zip.add(report);
            }
            CarpetCommandFeedback.send(requester, Component.translatable("commands.perf.reportSaved", name), false);
        } catch (IOException | RuntimeException failure) {
            reportFailure(failure);
        } finally {
            try {
                FileUtils.deleteDirectory(report.toFile());
            } catch (IOException failure) {
                CarpetSettings.LOG.warn("Could not remove temporary metrics files", failure);
            }
        }
    }

    // Optional instrumentation must never prevent the underlying global tick from running.
    private void abort(RuntimeException failure) {
        if (current == this) current = null;
        try {
            recorder.cancel();
        } catch (RuntimeException cleanup) {
            failure.addSuppressed(cleanup);
        }
        reportFailure(failure);
    }

    private void reportFailure(Throwable failure) {
        CarpetSettings.LOG.error("Folia performance recording failed", failure);
        CarpetCommandFeedback.send(requester, Component.translatable("commands.perf.reportFailed"), true);
    }
}
