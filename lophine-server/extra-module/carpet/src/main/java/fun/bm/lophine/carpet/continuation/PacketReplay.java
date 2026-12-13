// Adapted from ScarpetRuntime.runReplaying at Lophine ee503265c3b885f5a01f35f0a0ecaaaa67a8f24f.
package fun.bm.lophine.carpet.continuation;

import fun.bm.morninggloryclip.annotation.ExtendModule;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Replay permission belongs to this packet object on this owner invocation only.
 */
@ExtendModule(module = "carpet", part = "scarpet")
public final class PacketReplay {
    private static final ThreadLocal<Set<Object>> ACTIVE = new ThreadLocal<>();

    private PacketReplay() {
    }

    public static boolean isReplaying(Object packet) {
        Set<Object> active = ACTIVE.get();
        return active != null && active.contains(packet);
    }

    public static void run(Object packet, Runnable replay) {
        Set<Object> active = ACTIVE.get();
        if (active == null) {
            active = Collections.newSetFromMap(new IdentityHashMap<>());
            ACTIVE.set(active);
        }
        boolean added = active.add(packet);
        try {
            replay.run();
        } finally {
            if (added) active.remove(packet);
            if (active.isEmpty()) ACTIVE.remove();
        }
    }
}
