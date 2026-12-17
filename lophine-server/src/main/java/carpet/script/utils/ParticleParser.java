package carpet.script.utils;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.ParticleArgument;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleOptions;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ParticleParser {
    private static final Map<String, ParticleOptions> particleCache = new ConcurrentHashMap<>();

    private static ParticleOptions parseParticle(String name, RegistryAccess lookup) {
        try {
            var context = new net.minecraft.commands.ParseContext.Simple(
                    net.minecraft.server.permissions.PermissionSet.NO_PERMISSIONS, lookup, net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS,
                    net.minecraft.commands.arguments.ValidationWrapper.Provider.IMMEDIATE, null);
            return ParticleArgument.INSTANCE.parse(new StringReader(name), context);
        } catch (CommandSyntaxException e) {
            throw new IllegalArgumentException("No such particle: " + name);
        }
    }

    public static @Nullable ParticleOptions getEffect(@Nullable String name, RegistryAccess lookup) {
        if (name == null) {
            return null;
        }
        return particleCache.computeIfAbsent(name, particle -> parseParticle(particle, lookup));
    }

    public static void resetCache() {
        particleCache.clear();
    }
}
