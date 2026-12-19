import me.earthme.luminol.api.config.ConfigsInstanceHooks;
import me.earthme.luminol.config.ConfigManager;
import me.earthme.luminol.config.ConfigsInstance;

import java.io.File;
import java.util.concurrent.atomic.AtomicInteger;

/** Separate JVM only. Replace the registry callbacks with counters and no file or Bukkit access. */
public final class ConfigPublicationProbe extends ConfigsInstance {
    private static final Thread CALLER = Thread.currentThread();
    private static final AtomicInteger OFF_THREAD = new AtomicInteger();
    private static final AtomicInteger ACTIVE = new AtomicInteger();
    private static final AtomicInteger PEAK = new AtomicInteger();

    private int loads;
    private int refreshes;

    private ConfigPublicationProbe(String name) {
        super(ConfigPublicationProbe.class.getClassLoader(), new File("."), name, "unused.toml",
                name + "config", "unused", ConfigsInstanceHooks.NONE, null);
    }

    @Override
    public void finalizeLoadConfig() {
        if (Thread.currentThread() != CALLER) OFF_THREAD.incrementAndGet();
        PEAK.accumulateAndGet(ACTIVE.incrementAndGet(), Math::max);
        try {
            if (loads++ == 0) java.util.concurrent.locks.LockSupport.parkNanos(2_000_000L);
        } finally {
            ACTIVE.decrementAndGet();
        }
    }

    @Override
    public void reload(boolean keepComments, boolean needGlobal) {
        if (keepComments || needGlobal) throw new AssertionError("Unexpected comment refresh flags");
        refreshes++;
        finalizeLoadConfig();
    }

    public static void main(String[] args) {
        ConfigPublicationProbe[] configs = new ConfigPublicationProbe[8];
        for (int i = 0; i < configs.length; i++) {
            configs[i] = new ConfigPublicationProbe("test" + i);
            ConfigManager.registerConfig(configs[i]);
        }
        ConfigManager.loadConfigFiles();
        for (int i = 0; i < 100; i++) ConfigManager.reloadComments();
        for (var config : configs) {
            if (config.loads != 101 || config.refreshes != 100) throw new AssertionError("Missing or duplicate delivery");
        }
        System.out.println("Config finalizations=808 offThread=" + OFF_THREAD.get() + " peak=" + PEAK.get());
        if (OFF_THREAD.get() != 0 || PEAK.get() != 1) throw new AssertionError("Unsafe registry publication");
        System.out.println("CONFIG PASS");
    }
}
