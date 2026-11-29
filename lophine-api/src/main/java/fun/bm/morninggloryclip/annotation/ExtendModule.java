package fun.bm.morninggloryclip.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a class as belonging to an extension module slice.
 * <p>
 * Classes annotated with this are introduced by ExtendModule patches / imported extension sources,
 * which are applied after all base patches during clip building. At runtime, individual parts can be
 * disabled via {@code -Dmorninggloryclip.disablePart=xxx}, causing their associated secondary patches
 * to be skipped and the jar to be rebuilt from the base (version 1) result.
 * <p>
 * This mirrors the launcher-side annotation in MorninggloryClip so that server sources and downstream
 * plugins can compile against the stamped extension classes. The two definitions share the same fully
 * qualified name and are loaded in separate class loaders (launcher vs server), so they never interact
 * at runtime; the clip reads the part from {@code patches.list}, not from this annotation.
 *
 * @param module the module identifier (e.g. "carpet", "leaves")
 * @param part   the slice identifier within the module (e.g. "core", "ams", "tis", "org")
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface ExtendModule {
    String module();

    String part();
}
