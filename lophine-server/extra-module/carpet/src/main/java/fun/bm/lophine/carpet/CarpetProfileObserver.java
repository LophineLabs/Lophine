package fun.bm.lophine.carpet;

import ca.spottedleaf.leafprofiler.LProfilerRegistry;
import io.papermc.paper.threadedregions.TickRegionScheduler;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Independent observation of native Folia timers; never acquires a native profiler handle.
 */
@fun.bm.morninggloryclip.annotation.ExtendModule(module = "carpet", part = "carpet")
public final class CarpetProfileObserver {
    private static final Object LIFECYCLE = new Object();
    private static final Map<Thread, Work> WORK = new ConcurrentHashMap<>();
    private static final ThreadLocal<Work> CURRENT_WORK = new ThreadLocal<>();
    private static final ThreadLocal<ArrayDeque<Span>> TIMERS = ThreadLocal.withInitial(ArrayDeque::new);
    private static volatile Session active;
    private static final Key GLOBAL = new Key("global", -1L);
    private static final Scope NOOP = new Scope(null);

    private CarpetProfileObserver() {
    }

    public record Key(String dimension, long regionId) {
    }

    public record Timing(long nanos, long selfNanos, long calls) {
    }

    public record RegionResult(Key key, Map<String, Timing> timers, Map<String, Long> counters) {
    }

    public record Result(long startNanos, long endNanos, List<RegionResult> regions) {
    }

    static final class Work {
        private Key key;
        private int id;
        private String name;
        private long start;
        private Span span;
        private boolean finished = true;
        private net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;

        // Owners reuse one slot. A window snapshot only sees a complete publication.
        synchronized void enter(Key key, int id, String name, long start) {
            if (!finished && finish(active, start)) TIMERS.get().clear();
            this.key = key;
            this.id = id;
            this.name = name;
            this.start = start;
            this.finished = false;
            Session session = active;
            if (session != null) begin(session);
        }

        synchronized Span begin(Session session) {
            // A delayed callback may still hold the previous window after its
            // replacement already attached this work. Never replace that new root.
            if (finished || session.end != Long.MAX_VALUE) return null;
            if (span == null || span.session != session)
                span = session.begin(key, id, name, start, null);
            return span;
        }

        synchronized boolean finish(Session session, long now) {
            if (finished) return false;
            // The window can start after this owner publishes its work but before the
            // global actor observes it. Attach before removal so that tail is retained.
            if (session != null) begin(session);
            finished = true;
            if (span == null) return false;
            span.finish(now);
            span = null;
            return true;
        }
    }

    static final class Session {
        final long start;
        private final ConcurrentHashMap<Key, Record> records = new ConcurrentHashMap<>();
        private volatile long end = Long.MAX_VALUE;

        Session(long start) {
            this.start = start;
        }

        private Record record(Key key) {
            Record existing = records.get(key);
            if (existing != null) return existing;
            synchronized (this) {
                if (end != Long.MAX_VALUE) return null;
                return records.computeIfAbsent(key, Record::new);
            }
        }

        Span begin(Key key, int id, String name, long now, Span parent) {
            Record record = record(key);
            if (record == null) return null;
            synchronized (record) {
                if (record.closed || end != Long.MAX_VALUE) return null;
                Span span = new Span(this, record, id, name, Math.max(start, now), parent);
                record.open.put(span, Boolean.TRUE);
                return span;
            }
        }

        void counter(Key key, String name, long count) {
            Record record = record(key);
            if (record == null) return;
            synchronized (record) {
                if (!record.closed && end == Long.MAX_VALUE) record.counters.merge(name, count, Long::sum);
            }
        }

        Result finish(long now) {
            List<Record> all;
            synchronized (this) {
                if (end != Long.MAX_VALUE) throw new IllegalStateException("Profile already closed");
                end = Math.max(start, now);
                all = new ArrayList<>(records.values());
            }
            List<RegionResult> result = new ArrayList<>(all.size());
            for (Record record : all) {
                synchronized (record) {
                    // Children commit first so inclusive and self times have the same clipped endpoint.
                    for (Span span : new ArrayList<>(record.open.keySet())) finishSpan(span, end);
                    record.closed = true;
                    Map<String, Timing> timers = new HashMap<>();
                    record.timers.forEach((name, value) -> timers.put(name,
                            new Timing(value.nanos, value.selfNanos, value.calls)));
                    result.add(new RegionResult(record.key, Map.copyOf(timers), Map.copyOf(record.counters)));
                }
            }
            return new Result(start, end, List.copyOf(result));
        }
    }

    private static final class Record {
        final Key key;
        final Map<String, MutableTiming> timers = new HashMap<>();
        final Map<String, Long> counters = new HashMap<>();
        final IdentityHashMap<Span, Boolean> open = new IdentityHashMap<>();
        boolean closed;

        Record(Key key) {
            this.key = key;
        }
    }

    private static final class MutableTiming {
        long nanos, selfNanos, calls;
    }

    static final class Span {
        final Session session;
        final Record record;
        final int id;
        final String name;
        final long start;
        final Span parent;
        final List<Span> children = new ArrayList<>();
        long childrenNanos;
        volatile boolean done;

        Span(Session session, Record record, int id, String name, long start, Span parent) {
            this.session = session;
            this.record = record;
            this.id = id;
            this.name = name;
            this.start = start;
            this.parent = parent != null && parent.session == session && parent.record == record && !parent.done ? parent : null;
            if (this.parent != null) this.parent.children.add(this);
        }

        void finish(long now) {
            synchronized (record) {
                finishSpan(this, Math.min(now, session.end));
            }
        }
    }

    private static void finishSpan(Span span, long end) {
        if (span.done) return;
        while (!span.children.isEmpty()) finishSpan(span.children.getLast(), end);
        long nanos = Math.max(0L, end - span.start);
        MutableTiming timing = span.record.timers.computeIfAbsent(span.name, ignored -> new MutableTiming());
        timing.nanos += nanos;
        timing.selfNanos += Math.max(0L, nanos - span.childrenNanos);
        timing.calls++;
        span.done = true;
        span.record.open.remove(span);
        if (span.parent != null) {
            span.parent.childrenNanos += nanos;
            span.parent.children.remove(span);
        }
    }

    public static boolean active() {
        return active != null;
    }

    static Session begin(long now) {
        synchronized (LIFECYCLE) {
            if (active != null) throw new IllegalStateException("Profile already active");
            Session session = new Session(now);
            // Publish before taking the snapshot: newly entering/leaving owners attach
            // themselves to this same window without taking the lifecycle monitor.
            active = session;
            // These snapshots were taken by their owners. Do not inspect foreign world data here.
            WORK.keySet().removeIf(owner -> !owner.isAlive());
            for (Work work : WORK.values()) work.begin(session);
            return session;
        }
    }

    static Result finish(Session session, long now) {
        synchronized (LIFECYCLE) {
            if (active == session) active = null;
            return session.finish(now);
        }
    }

    public static void reset() {
        synchronized (LIFECYCLE) {
            if (active != null) {
                active.finish(System.nanoTime());
                active = null;
            }
            for (Work work : WORK.values()) work.finish(null, System.nanoTime());
            WORK.clear();
            CURRENT_WORK.remove();
            TIMERS.remove();
        }
    }

    private static Key currentRegion() {
        var region = TickRegionScheduler.getCurrentRegion();
        var data = TickRegionScheduler.getCurrentRegionizedWorldData();
        return region == null || data == null ? null : new Key(data.world.dimension().identifier().toString(), region.id);
    }

    private static Key timerRegion() {
        // Most timers are nested in a work scope. Reuse its immutable key for this owner.
        Work work = CURRENT_WORK.get();
        return work == null || work.finished ? currentRegion() : work.key;
    }

    private static Work ownerSlot() {
        Thread owner = Thread.currentThread();
        Work work = CURRENT_WORK.get();
        if (work == null || WORK.get(owner) != work) {
            work = new Work();
            WORK.put(owner, work);
            CURRENT_WORK.set(work);
        }
        return work;
    }

    /**
     * Keep the in-progress root visible even outside a window. A stable region on
     * the same worker doesn't allocate a key or modify the worker map on each tick.
     */
    public static void startWork(int id) {
        var region = TickRegionScheduler.getCurrentRegion();
        var data = TickRegionScheduler.getCurrentRegionizedWorldData();
        if (region == null || data == null) return;
        Work work = ownerSlot();
        var dimension = data.world.dimension();
        Key key = work.key;
        if (key == null || key.regionId != region.id || work.dimension != dimension) {
            key = new Key(dimension.identifier().toString(), region.id);
            work.dimension = dimension;
        }
        work.enter(key, id, timerName(id), System.nanoTime());
    }

    static void startWork(Key key, int id, String name, long now) {
        Work work = ownerSlot();
        work.dimension = null;
        work.enter(key, id, name, now);
    }

    public static void stopWork(int id) {
        stopWork(id, System.nanoTime());
    }

    static void stopWork(int id, long now) {
        Work work = CURRENT_WORK.get();
        if (work == null || work.finished || work.id != id) return;
        if (work.finish(active, now)) TIMERS.get().clear();
        CarpetPerf.completedWork(id, work.start, now);
    }

    private static String timerName(int id) {
        var entry = LProfilerRegistry.GLOBAL_REGISTRY.getById(id);
        return entry == null ? "Unknown native timer " + id : entry.name();
    }

    private static Span parent(Session session, Key key) {
        ArrayDeque<Span> stack = TIMERS.get();
        while (!stack.isEmpty() && stack.peekLast().done) stack.removeLast();
        Span span = stack.peekLast();
        if (span != null && span.session == session && span.record.key.equals(key)) return span;
        Work work = CURRENT_WORK.get();
        return work == null ? null : work.begin(session);
    }

    public static void startTimer(int id) {
        Session session = active;
        if (session == null) return;
        Key key = timerRegion();
        if (key == null) return;
        Span span = session.begin(key, id, timerName(id), System.nanoTime(), parent(session, key));
        if (span != null) TIMERS.get().addLast(span);
    }

    /**
     * Called for the otherwise no-op native dynamic timer path.
     */
    public static int startDynamic(Supplier<String> name) {
        if (active == null) return -1;
        int id = LProfilerRegistry.GLOBAL_REGISTRY.getOrCreateType(
                ca.spottedleaf.profiler.ProfilerRegistry.ProfileType.TIMER, name.get());
        startTimer(id);
        return id;
    }

    public static void startDynamicTimer(int id, Supplier<String> name) {
        Session session = active;
        if (session == null) return;
        Key key = timerRegion();
        if (key == null) return;
        Span span = session.begin(key, id, id < 0 ? name.get() : timerName(id), System.nanoTime(), parent(session, key));
        if (span != null) TIMERS.get().addLast(span);
    }

    public static void stopTimer(int id) {
        if (active == null) return;
        // Old closed spans are cheap to prune on the next callback, without a thread ownership handoff.
        ArrayDeque<Span> stack = TIMERS.get();
        if (stack.isEmpty()) return;
        for (var iterator = stack.descendingIterator(); iterator.hasNext(); ) {
            Span span = iterator.next();
            if (span.id != id) continue;
            span.finish(System.nanoTime());
            iterator.remove();
            break;
        }
        while (!stack.isEmpty() && stack.peekLast().done) stack.removeLast();
    }

    public static void addCounter(int id, long count) {
        Session session = active;
        if (session == null) return;
        Key key = timerRegion();
        if (key != null) session.counter(key, timerName(id), count);
    }

    public static Scope global(String name) {
        Session session = active;
        if (session == null) return NOOP;
        Span span = session.begin(GLOBAL, Integer.MIN_VALUE, name, System.nanoTime(), parent(session, GLOBAL));
        if (span == null) return NOOP;
        TIMERS.get().addLast(span);
        return new Scope(span);
    }

    public static Scope globalWorld(net.minecraft.server.level.ServerLevel world, String name) {
        if (active == null) return NOOP;
        return global(world.dimension().identifier() + " - " + name);
    }

    public static final class Scope implements AutoCloseable {
        private final Span span;

        private Scope(Span span) {
            this.span = span;
        }

        @Override
        public void close() {
            if (span == null) return;
            span.finish(System.nanoTime());
            TIMERS.get().removeLastOccurrence(span);
        }
    }
}
