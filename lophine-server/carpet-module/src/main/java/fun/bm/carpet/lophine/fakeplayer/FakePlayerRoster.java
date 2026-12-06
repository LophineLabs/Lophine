package fun.bm.carpet.lophine.fakeplayer;

import carpet.CarpetSettings;
import carpet.patches.EntityPlayerMPFake;
import carpet.patches.FakeClientConnection;
import fun.bm.lophine.carpet.config.modules.FakePlayerResidenceConfig;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.Util;
import net.minecraft.world.level.storage.LevelResource;
import org.jspecify.annotations.Nullable;

@ExtendModule(module = "carpet", part = "carpet")
public final class FakePlayerRoster {
    private final Set<UUID> placed = ConcurrentHashMap.newKeySet();
    private final Set<UUID> savedAtShutdown = new HashSet<>();
    private @Nullable List<NameAndId> shutdownSnapshot;

    public void placed(UUID id) {
        if (FakePlayerResidenceConfig.fakePlayerResident) {
            this.placed.add(id);
        }
    }

    public void restore(MinecraftServer server) {
        if (!FakePlayerResidenceConfig.fakePlayerResident) {
            return;
        }
        try {
            CompletableFuture.supplyAsync(() -> readForRestore(server), Util.ioPool())
                .thenCompose(entries -> restoreSequentially(server, entries))
                .exceptionally(failure -> {
                    if (!server.hasStopped()) {
                        CarpetSettings.LOG.error("Cannot load the Carpet fake player roster", unwrap(failure));
                    }
                    return null;
                });
        } catch (RejectedExecutionException rejected) {
            CarpetSettings.LOG.error("Cannot schedule Carpet fake player roster loading", rejected);
        }
    }

    private static List<NameAndId> readForRestore(MinecraftServer server) {
        try {
            CompoundTag roster = read(file(server));
            List<NameAndId> entries = new ArrayList<>();
            for (String name : roster.keySet().stream().sorted().toList()) {
                identity(roster, name).ifPresentOrElse(entries::add,
                    () -> CarpetSettings.LOG.warn("Ignoring invalid Carpet fake player roster entry {}", name));
            }
            return entries;
        } catch (IOException failure) {
            throw new CompletionException(failure);
        }
    }

    private static CompletableFuture<Void> restoreSequentially(MinecraftServer server, List<NameAndId> entries) {
        CompletableFuture<Void> restored = CompletableFuture.completedFuture(null);
        for (NameAndId identity : entries) {
            restored = restored.thenCompose(ignored -> {
                if (!server.isRunning() || server.hasStopped() || !FakePlayerResidenceConfig.fakePlayerResident) {
                    return CompletableFuture.completedFuture(null);
                }
                return EntityPlayerMPFake.resumeFake(server, identity).handle((bot, failure) -> {
                    if (failure != null && !server.hasStopped()) {
                        CarpetSettings.LOG.warn("Could not restore resident fake player {}", identity.name(), unwrap(failure));
                    }
                    return null;
                });
            });
        }
        return restored;
    }

    // Called on RegionShutdownThread before PlayerList sends its shutdown disconnect packets.
    public void capture(MinecraftServer server) {
        if (!FakePlayerResidenceConfig.fakePlayerResident || org.spigotmc.SpigotConfig.disablePlayerDataSaving) {
            return;
        }
        List<NameAndId> identities = new ArrayList<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player instanceof EntityPlayerMPFake fake && !fake.isAShadow
                && player.connection != null
                && player.connection.connection instanceof FakeClientConnection transport && !transport.isClosing()) {
                identities.add(new NameAndId(player.getGameProfile()));
            }
        }
        this.shutdownSnapshot = List.copyOf(identities);
    }

    public void playerDataSaved(UUID id) {
        if (this.shutdownSnapshot != null) {
            this.savedAtShutdown.add(id);
        }
    }

    // Called after Folia's native final player save and before it releases the world storage lock.
    public void save(MinecraftServer server) {
        List<NameAndId> snapshot = this.shutdownSnapshot;
        this.shutdownSnapshot = null;
        if (snapshot == null) {
            return;
        }

        Path target = file(server);
        try {
            CompoundTag roster = read(target);
            // A previously placed bot that is absent now was removed. Preserve entries that
            // never placed and entries whose current player-data file is unavailable.
            Set<UUID> replace = new HashSet<>(this.placed);
            List<NameAndId> savedIdentities = new ArrayList<>();
            for (NameAndId entry : snapshot) {
                if (this.savedAtShutdown.contains(entry.id())) {
                    savedIdentities.add(entry);
                    replace.add(entry.id());
                } else {
                    replace.remove(entry.id());
                    CarpetSettings.LOG.warn("The final native player save did not complete for resident fake player {}", entry.name());
                }
            }
            for (String name : List.copyOf(roster.keySet())) {
                if (identity(roster, name).filter(entry -> replace.contains(entry.id())).isPresent()) {
                    roster.remove(name);
                }
            }
            for (NameAndId entry : savedIdentities) {
                CompoundTag saved = new CompoundTag();
                saved.store("uuid", UUIDUtil.CODEC, entry.id());
                saved.putString("name", entry.name());
                roster.put(entry.name().toLowerCase(Locale.ROOT), saved);
            }
            if (!roster.isEmpty() || Files.exists(target)) {
                writeAtomically(target, roster);
            }
        } catch (IOException | RuntimeException failure) {
            CarpetSettings.LOG.error("Cannot save the Carpet fake player roster; keeping the prior file", failure);
        } finally {
            this.placed.clear();
            this.savedAtShutdown.clear();
        }
    }

    private static Optional<NameAndId> identity(CompoundTag roster, String key) {
        return roster.getCompound(key).flatMap(data -> {
            String name = data.getStringOr("name", "");
            return name.isBlank() ? Optional.empty() : data.read("uuid", UUIDUtil.CODEC).map(id -> new NameAndId(id, name));
        });
    }

    private static Throwable unwrap(Throwable failure) {
        return failure instanceof CompletionException && failure.getCause() != null ? failure.getCause() : failure;
    }

    private static CompoundTag read(Path file) throws IOException {
        return Files.notExists(file) ? new CompoundTag() : NbtIo.readCompressed(file, NbtAccounter.defaultQuota());
    }

    private static void writeAtomically(Path target, CompoundTag roster) throws IOException {
        Files.createDirectories(target.getParent());
        Path temporary = Files.createTempFile(target.getParent(), "carpet-fake-players-", ".dat.tmp");
        try {
            NbtIo.writeCompressed(roster, temporary);
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("carpet/fake_players.dat");
    }
}
