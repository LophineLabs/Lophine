package fun.bm.lophine.carpet.mixin;

import carpet.CarpetServer;
import carpet.CarpetSettings;
import carpet.fakes.MinecraftServerInterface;
import carpet.script.CarpetScriptServer;
import fun.bm.lophine.carpet.CarpetPerf;
import fun.bm.lophine.carpet.CarpetProfileService;
import fun.bm.lophine.carpet.CarpetRelight;
import fun.bm.lophine.carpet.CarpetResourceReloadCoordinator;
import fun.bm.lophine.carpet.LophineCarpetLifecycle;
import fun.bm.lophine.carpet.fakeplayer.FakePlayerRoster;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.papermc.paper.threadedregions.RegionShutdownThread;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.Map;
import java.util.function.BooleanSupplier;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = MinecraftServer.class, remap = false)
public abstract class MinecraftServerMixin implements MinecraftServerInterface {
    @Shadow
    public LevelStorageSource.LevelStorageAccess storageSource;
    @Shadow
    private MinecraftServer.ReloadableResources resources;
    @Shadow
    private volatile Map<ResourceKey<Level>, ServerLevel> levels;

    @Unique
    private final FakePlayerRoster lophine$fakePlayerRoster = new FakePlayerRoster();
    @Unique
    private CarpetScriptServer lophine$scriptServer;
    @Unique
    private boolean lophine$carpetLoaded;
    @Unique
    private boolean lophine$carpetWorldsLoaded;
    @Unique
    private boolean lophine$carpetClosed;

    @Inject(method = "loadLevel(Ljava/lang/String;)V", at = @At("HEAD"))
    private void lophine$serverLoaded(String levelId, CallbackInfo ci) {
        if (!this.lophine$carpetLoaded) {
            LophineCarpetLifecycle.gameStarted();
            this.lophine$carpetLoaded = true;
            CarpetServer.onServerLoaded((MinecraftServer) (Object) this);
        }
    }

    // initServer has finished loading worlds, but no region has been scheduled.
    // The vanilla runServer tick loop below this call is unreachable on Folia.
    @Inject(method = "runServer", at = @At(value = "INVOKE",
            target = "Lio/papermc/paper/threadedregions/RegionizedServer;init()V", shift = At.Shift.BEFORE))
    private void lophine$worldsLoaded(CallbackInfo ci) {
        if (this.lophine$carpetLoaded && !this.lophine$carpetWorldsLoaded) {
            CarpetServer.onServerLoadedWorlds((MinecraftServer) (Object) this);
            this.lophine$carpetWorldsLoaded = true;
            CarpetSettings.LOG.warn("[Lophine Carpet] Core lifecycle enabled; global Scarpet/extension callbacks must respect Folia region ownership. Global TPS and packet HUD sources are enabled. Mobcap, counter, Scarpet HUD, and legacy force-tick/world mutation APIs require separate Folia support.");
        }
    }

    @Inject(method = "stopServer()V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/players/PlayerList;removeAll(Z)V"))
    private void lophine$captureFakePlayerRoster(CallbackInfo ci) {
        if (Thread.currentThread() instanceof RegionShutdownThread) {
            this.lophine$fakePlayerRoster.capture((MinecraftServer) (Object) this);
        }
    }

    // stopServer can first run on a live region thread. stopPart2 is reached by
    // RegionShutdownThread after the scheduler and region saves have finished.
    // Its onServerExit call exits the JVM, so a RETURN hook would never detach.
    @Inject(method = "stopPart2", at = @At("HEAD"))
    private void lophine$serverClosed(CallbackInfo ci) {
        if (!this.lophine$carpetLoaded || this.lophine$carpetClosed) {
            return;
        }
        this.lophine$carpetClosed = true;
        CarpetResourceReloadCoordinator.shutdown();
        CarpetPerf.shutdown();
        CarpetProfileService.reset();
        CarpetRelight.shutdown();
        MinecraftServer server = (MinecraftServer) (Object) this;
        if (Thread.currentThread() instanceof RegionShutdownThread) {
            this.lophine$fakePlayerRoster.save(server);
        }
        try {
            CarpetServer.onServerClosed(server);
        } catch (Throwable failure) {
            // A module callback must not prevent Folia closing storage/resources.
            CarpetSettings.LOG.error("[Lophine Carpet] Failed to close Carpet lifecycle", failure);
        } finally {
            try {
                CarpetServer.onServerDoneClosing(server);
            } catch (Throwable failure) {
                CarpetSettings.LOG.error("[Lophine Carpet] Failed to detach Carpet settings", failure);
            } finally {
                this.lophine$scriptServer = null;
                CarpetServer.scriptServer = null;
                CarpetServer.minecraft_server = null;
            }
        }
    }

    @Inject(method = "runServer", at = @At(value = "INVOKE",
            target = "Lio/papermc/paper/threadedregions/RegionizedServer;init()V", shift = At.Shift.AFTER))
    private void lophine$restoreFakePlayerRoster(CallbackInfo ci) {
        if (this.lophine$carpetWorldsLoaded) {
            this.lophine$fakePlayerRoster.restore((MinecraftServer) (Object) this);
        }
    }

    @Override
    public FakePlayerRoster getFakePlayerRoster() {
        return this.lophine$fakePlayerRoster;
    }

    @Override
    public void addScriptServer(CarpetScriptServer scriptServer) {
        this.lophine$scriptServer = scriptServer;
    }

    @Override
    public CarpetScriptServer getScriptServer() {
        return this.lophine$scriptServer;
    }

    @Override
    public LevelStorageSource.LevelStorageAccess getCMSession() {
        return this.storageSource;
    }

    @Override
    public Map<ResourceKey<Level>, ServerLevel> getCMWorlds() {
        // Legacy custom-world code must not mutate Folia's world registry directly.
        return Collections.unmodifiableMap(this.levels);
    }

    @Override
    public MinecraftServer.ReloadableResources getResourceManager() {
        return this.resources;
    }

    @Override
    public void forceTick(BooleanSupplier canContinue) {
        throw new UnsupportedOperationException("Scarpet forced server ticks are unavailable on Folia; regions tick independently");
    }

    @Override
    public void reloadAfterReload(RegistryAccess newRegistries) {
        throw new UnsupportedOperationException("Scarpet direct world-registry replacement is unavailable on Folia");
    }
}
