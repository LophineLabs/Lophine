package fun.bm.carpet.lophine.fakeplayer.mixin;

import carpet.fakes.ServerPlayerInterface;
import carpet.helpers.EntityPlayerActionPack;
import com.mojang.authlib.GameProfile;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = ServerPlayer.class, remap = false)
abstract class ServerPlayerMixin implements ServerPlayerInterface {
    @Unique
    private EntityPlayerActionPack carpet$actionPack;
    @Unique
    private volatile boolean carpet$invalidEntity;

    @Override
    public EntityPlayerActionPack getActionPack() {
        return this.carpet$actionPack;
    }

    @Override
    public void invalidateEntityObjectReference() {
        this.carpet$invalidEntity = true;
    }

    @Override
    public boolean isInvalidEntityObject() {
        return this.carpet$invalidEntity;
    }

    @Inject(method = "<init>(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/server/level/ServerLevel;Lcom/mojang/authlib/GameProfile;Lnet/minecraft/server/level/ClientInformation;)V",
            at = @At("RETURN"), require = 1, expect = 1, allow = 1)
    private void carpet$initActionPack(MinecraftServer server, ServerLevel level, GameProfile profile,
                                       ClientInformation information, CallbackInfo ci) {
        this.carpet$actionPack = new EntityPlayerActionPack((ServerPlayer) (Object) this);
    }

    @Inject(method = "tick()V", at = @At("HEAD"), require = 1, expect = 1, allow = 1)
    private void carpet$tickActionPack(CallbackInfo ci) {
        this.carpet$actionPack.onUpdate();
    }
}
