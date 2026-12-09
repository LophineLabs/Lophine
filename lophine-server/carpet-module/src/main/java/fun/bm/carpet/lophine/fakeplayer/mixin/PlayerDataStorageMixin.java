package fun.bm.carpet.lophine.fakeplayer.mixin;

import carpet.fakes.MinecraftServerInterface;
import carpet.patches.EntityPlayerMPFake;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import io.papermc.paper.threadedregions.RegionShutdownThread;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.PlayerDataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.nio.file.Path;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = PlayerDataStorage.class, remap = false)
abstract class PlayerDataStorageMixin {
    @WrapOperation(method = "save(Lnet/minecraft/world/entity/player/Player;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/util/Util;safeReplaceFile(Ljava/nio/file/Path;Ljava/nio/file/Path;Ljava/nio/file/Path;)V"),
            require = 1, expect = 1, allow = 1)
    private void carpet$trackResidentPlayerSave(Path target, Path temporary, Path backup, Operation<Void> original,
                                                Player player) {
        if (!(player instanceof EntityPlayerMPFake) || !(Thread.currentThread() instanceof RegionShutdownThread)) {
            original.call(target, temporary, backup);
            return;
        }
        // Util.safeReplaceFile calls this same routine with rollback enabled and discards its result.
        if (Util.safeReplaceOrMoveFile(target, temporary, backup, false)) {
            ((MinecraftServerInterface) MinecraftServer.getServer()).getFakePlayerRoster().playerDataSaved(player.getGameProfile().id());
        }
    }
}
