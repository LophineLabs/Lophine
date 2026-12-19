package fun.bm.lophine.carpet;

import java.lang.management.ManagementFactory;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static fun.bm.lophine.carpet.CarpetProfileObserver.*;

/** Standalone deterministic checks using synthetic timestamps and two real worker threads. */
public final class ProfileProbe {
    private static int checks;

    private ProfileProbe() {}

    private static void verify(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
        checks++;
    }

    private static Timing timing(Result result, Key key, String name) {
        return result.regions().stream().filter(region -> region.key().equals(key))
                .findFirst().orElseThrow().timers().get(name);
    }

    private static void idle(Key key, int loops) {
        for (int i = 0; i < loops; i++) {
            startWork(key, 7, "Full Tick", i);
            stopWork(7, i + 1);
        }
    }

    private static Void work(Key key, int id, String name, long start, long end,
                             CountDownLatch ready, CountDownLatch stop) throws InterruptedException {
        startWork(key, id, name, start);
        ready.countDown();
        try {
            if (!stop.await(10, TimeUnit.SECONDS)) throw new AssertionError("Missed handoff");
        } finally {
            stopWork(id, end);
        }
        return null;
    }

    private static void handoff() throws Exception {
        var workers = Executors.newFixedThreadPool(2);
        try {
            for (int i = 0; i < 100; i++) {
                var ready = new CountDownLatch(2);
                var stopA = new CountDownLatch(1);
                var stopB = new CountDownLatch(1);
                var keyA = new Key("a", i * 2L);
                var keyB = new Key("b", i * 2L + 1);
                var a = workers.submit(() -> work(keyA, 1, "Full Tick", 20, 61, ready, stopA));
                var b = workers.submit(() -> work(keyB, 2, "In Between Tick", 18, 92, ready, stopB));

                // Both threads have already entered their work when the window opens.
                verify(ready.await(10, TimeUnit.SECONDS), "parallel publication");
                Session first = begin(40);
                stopA.countDown();
                a.get(10, TimeUnit.SECONDS);
                Result firstResult = finish(first, 80);
                verify(firstResult.regions().size() == 2, "region count");
                verify(timing(firstResult, keyA, "Full Tick").equals(new Timing(21, 21, 1)), "clipped A");
                verify(timing(firstResult, keyB, "In Between Tick").equals(new Timing(40, 40, 1)), "clipped B");

                // B spans both windows. The gap must not be attributed to either sample.
                Session second = begin(82);
                stopB.countDown();
                b.get(10, TimeUnit.SECONDS);
                Result secondResult = finish(second, 100);
                verify(secondResult.regions().size() == 1, "second window");
                verify(timing(secondResult, keyB, "In Between Tick").equals(new Timing(10, 10, 1)), "B next window");
                verify(finish(begin(101), 104).regions().isEmpty(), "no stale roots");
            }
        } finally {
            workers.shutdownNow();
            workers.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    private static void nestedTimers(Key key) {
        Session session = begin(101);
        var root = session.begin(key, 1, "parent", 90, null);
        var child = session.begin(key, 2, "child", 114, root);
        var leaf = session.begin(key, 3, "leaf", 120, child);
        session.counter(key, "amount", 3);
        Result result = finish(session, 132);
        verify(timing(result, key, "parent").equals(new Timing(31, 13, 1)), "inclusive");
        verify(timing(result, key, "child").equals(new Timing(18, 6, 1)), "self");
        verify(timing(result, key, "leaf").equals(new Timing(12, 12, 1)), "child clipped");
        verify(result.regions().getFirst().counters().get("amount") == 3L, "counter");
        leaf.finish(400);
        root.finish(410);
        verify(!active(), "inactive after late timer stops");
    }

    private static void reloadGate() {
        var gate = new CarpetResourceReloadCoordinator.Gate();
        verify(gate.enter(), "first admission");
        var ack = gate.pause();
        verify(!ack.isDone() && !gate.enter(), "reject during pause");
        gate.exit();
        verify(ack.isDone(), "drain");
        gate.resume();
        verify(gate.enter(), "after resume");
        gate.exit();
    }

    public static void main(String[] args) throws Exception {
        reset();
        try {
            Key key = new Key("fixture", 0);
            nestedTimers(key);
            handoff();
            reloadGate();
            System.out.println("PROFILE PASS " + checks + " checks");
            // Diagnostic only. This is not a throughput or server performance benchmark.
            if (ManagementFactory.getThreadMXBean() instanceof com.sun.management.ThreadMXBean heap
                    && heap.isThreadAllocatedMemorySupported() && heap.isThreadAllocatedMemoryEnabled()) {
                idle(key, 100_000);
                long before = heap.getCurrentThreadAllocatedBytes();
                idle(key, 1_000_000);
                long bytes = heap.getCurrentThreadAllocatedBytes() - before;
                System.out.println("Fixed-key idle pairs=1000000 allocated=" + bytes + " bytes");
            }
        } finally {
            reset();
        }
    }
}
