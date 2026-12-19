package fun.bm.lophine.carpet.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import fun.bm.lophine.carpet.CarpetResourceReloadCoordinator;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.papermc.paper.threadedregions.TickRegionScheduler;
import io.papermc.paper.threadedregions.TickRegions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.BooleanSupplier;

/** Nonblocking admission for the two short global Scarpet registry changes during reload. */
@ExtendModule(module = "carpet", part = "scarpet")
@Mixin(value = TickRegionScheduler.RegionScheduleHandle.class, remap = false)
public abstract class RegionScheduleHandleMixin {
    @Shadow @Final public TickRegions.TickRegionData region;
    @Shadow protected long lastTickStart;
    @Shadow protected abstract void updateScheduledStart(long next);
    @Shadow public abstract boolean isMarkedAsNonSchedulable();

    @Inject(method = "hasTasks", at = @At("HEAD"), cancellable = true)
    private void lophine$pendingWork(CallbackInfoReturnable<Boolean> cir) {
        if (this.region != null && CarpetResourceReloadCoordinator.regionsPaused()) cir.setReturnValue(false);
    }

    @WrapMethod(method = "runTasks")
    private boolean lophine$betweenTicks(BooleanSupplier canContinue, Operation<Boolean> original) {
        if (this.region == null) return original.call(canContinue);
        if (!CarpetResourceReloadCoordinator.tryEnterRegion()) return !this.isMarkedAsNonSchedulable();
        try {
            return original.call(canContinue);
        } finally {
            CarpetResourceReloadCoordinator.exitRegion();
        }
    }

    @WrapMethod(method = "runTick")
    private boolean lophine$tick(Operation<Boolean> original) {
        if (this.region == null) return original.call();
        if (!CarpetResourceReloadCoordinator.tryEnterRegion()) {
            long now = System.nanoTime();
            this.lastTickStart = now;
            this.updateScheduledStart(now + TickRegionScheduler.TIME_BETWEEN_TICKS);
            return !this.isMarkedAsNonSchedulable();
        }
        try {
            return original.call();
        } finally {
            CarpetResourceReloadCoordinator.exitRegion();
        }
    }
}
