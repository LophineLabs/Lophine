package fun.bm.lophine.carpet.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import fun.bm.lophine.carpet.CarpetPerf;
import fun.bm.lophine.carpet.CarpetProfileObserver;
import fun.bm.lophine.carpet.CarpetProfileService;
import fun.bm.lophine.carpet.LophineCarpetLifecycle;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.papermc.paper.threadedregions.RegionizedServer;
import io.papermc.paper.threadedregions.scheduler.FoliaGlobalRegionScheduler;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = RegionizedServer.class, remap = false)
public abstract class RegionizedServerMixin {
    @WrapMethod(method = "globalTick(J)V")
    private void lophine$globalTick(long tickCount, Operation<Void> original) {
        CarpetProfileService.startGlobalTick();
        CarpetPerf.beginTick();
        try (var tick = CarpetProfileObserver.global("Full Tick")) {
            original.call(tickCount);
            try (var carpet = CarpetProfileObserver.global("Carpet")) {
                LophineCarpetLifecycle.globalTick(MinecraftServer.getServer());
            }
        } finally {
            try {
                CarpetPerf.endTick();
            } finally {
                CarpetProfileService.endGlobalTick();
            }
        }
    }

    @WrapOperation(method = "globalTick(J)V", at = @At(value = "INVOKE",
            target = "Lio/papermc/paper/threadedregions/scheduler/FoliaGlobalRegionScheduler;tick()V"))
    private void lophine$globalTasks(FoliaGlobalRegionScheduler scheduler, Operation<Void> original) {
        try (var ignored = CarpetProfileObserver.global("Global Scheduler")) {
            original.call(scheduler);
        }
    }

    @WrapOperation(method = "globalTick(J)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/dedicated/DedicatedServer;handleConsoleInputs()V"))
    private void lophine$console(DedicatedServer server, Operation<Void> original) {
        try (var ignored = CarpetProfileObserver.global("Console Commands")) {
            original.call(server);
        }
    }

    @WrapMethod(method = "globalTick(Lnet/minecraft/server/level/ServerLevel;J)V")
    private void lophine$worldTick(ServerLevel world, long tickCount, Operation<Void> original) {
        try (var ignored = CarpetProfileObserver.globalWorld(world, "World Tick")) {
            original.call(world, tickCount);
        }
    }

    @WrapMethod(method = "tickConnections")
    private void lophine$connections(Operation<Void> original) {
        try (var ignored = CarpetProfileObserver.global("Connections")) {
            original.call();
        }
    }

    @WrapMethod(method = "autoSaveMaps")
    private void lophine$maps(Operation<Void> original) {
        try (var ignored = CarpetProfileObserver.global("Map Autosave")) {
            original.call();
        }
    }
}
