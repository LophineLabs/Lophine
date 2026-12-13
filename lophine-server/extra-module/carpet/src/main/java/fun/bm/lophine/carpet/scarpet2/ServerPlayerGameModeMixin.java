package fun.bm.lophine.carpet.scarpet2;

import carpet.fakes.ServerPlayerInteractionManagerInterface;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@ExtendModule(module = "carpet", part = "scarpet")
@Mixin(value = ServerPlayerGameMode.class, remap = false)
public abstract class ServerPlayerGameModeMixin implements ServerPlayerInteractionManagerInterface {
    @Shadow
    protected ServerLevel level;
    @Shadow
    @Final
    protected ServerPlayer player;
    @Shadow
    private boolean isDestroyingBlock;
    @Shadow
    private BlockPos destroyPos;
    @Shadow
    private int lastSentState;

    @Override
    public @Nullable BlockPos getCurrentBreakingBlock() {
        ca.spottedleaf.moonrise.common.util.TickThread.ensureTickThread(this.player, "Scarpet native bridge requires the entity owner");
        return this.isDestroyingBlock ? this.destroyPos : null;
    }

    @Override
    public int getCurrentBlockBreakingProgress() {
        ca.spottedleaf.moonrise.common.util.TickThread.ensureTickThread(this.player, "Scarpet native bridge requires the entity owner");
        return this.isDestroyingBlock ? this.lastSentState : -1;
    }

    @Override
    public void setBlockBreakingProgress(int progress) {
        ca.spottedleaf.moonrise.common.util.TickThread.ensureTickThread(this.player, "Scarpet native bridge requires the entity owner");
        this.lastSentState = Mth.clamp(progress, -1, 10);
        this.level.destroyBlockProgress(-this.player.getId(), this.destroyPos, this.lastSentState);
    }
}
