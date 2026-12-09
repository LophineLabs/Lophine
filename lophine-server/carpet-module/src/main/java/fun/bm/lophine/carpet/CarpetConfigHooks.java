package fun.bm.lophine.carpet;

import fun.bm.morninggloryclip.annotation.ExtendModule;
import me.earthme.luminol.api.config.ConfigsInstanceHooks;

/**
 * Activates the generic config loader for the optional module's migrated config fields.
 */
@ExtendModule(module = "carpet", part = "carpet")
public final class CarpetConfigHooks implements ConfigsInstanceHooks {
    public static final ConfigsInstanceHooks INSTANCE = new CarpetConfigHooks();

    private CarpetConfigHooks() {
    }
}
