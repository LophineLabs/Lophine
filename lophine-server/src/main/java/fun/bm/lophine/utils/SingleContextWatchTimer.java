package fun.bm.lophine.utils;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.util.Objects;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;

public class SingleContextWatchTimer<Ctx> extends Thread {
    private static final Logger LOGGER = LogUtils.getLogger();

    private volatile Config config;
    private final Consumer<Ctx> onTimeout;
    private final Ctx toMonitor;

    private volatile long lastActiveNanos = System.nanoTime();
    private volatile boolean stopped = false;
    private boolean started = false;

    public SingleContextWatchTimer(String name, Config config, Consumer<Ctx> onTimeout, Ctx toMonitor) {
        super(name + " Timer Thread");
        this.setDaemon(true);
        this.config = config;
        this.onTimeout = Objects.requireNonNull(onTimeout, "onTimeout");
        this.toMonitor = toMonitor;
    }

    public void config(Config conf) {
        synchronized (this) {
            this.config = conf;
            LockSupport.unpark(this);
        }
    }

    public void bootstrap() {
        synchronized (this) {
            if (this.config == null) {
                throw new IllegalStateException("Null config!");
            }
            if (this.started || this.stopped) {
                return;
            }
            this.started = true;
            this.lastActiveNanos = System.nanoTime();
            this.start();
        }
    }

    public void keepalive() {
        this.lastActiveNanos = System.nanoTime();
    }

    public void shutdown(boolean wait) {
        this.stopped = true;
        LockSupport.unpark(this);

        if (wait) {
            try {
                this.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Override
    public void run() {
        while (!this.stopped) {
            final Config currConfig = this.config;
            if (currConfig == null || currConfig.timeoutNanos() <= 0L) {
                LockSupport.park();
                continue;
            }

            final long timeoutNanos = currConfig.timeoutNanos();
            final long elapsedNanos = System.nanoTime() - this.lastActiveNanos;
            final long remainingNanos = timeoutNanos - elapsedNanos;

            if (remainingNanos > 0L) {
                LockSupport.parkNanos(remainingNanos);
                continue;
            }

            if (this.stopped) {
                return;
            }

            // Re-check after wakeup to avoid firing if a keepalive arrived concurrently.
            if (System.nanoTime() - this.lastActiveNanos <= timeoutNanos) {
                continue;
            }

            try {
                this.onTimeout.accept(this.toMonitor);
            } catch (Throwable throwable) {
                LOGGER.error("Watch timer '{}' timeout callback threw an exception", this.getName(), throwable);
            }
            return;
        }
    }

    public record Config(long timeoutNanos) {
    }
}
