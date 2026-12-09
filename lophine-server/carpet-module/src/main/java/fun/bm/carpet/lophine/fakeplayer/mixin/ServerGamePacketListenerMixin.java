package fun.bm.carpet.lophine.fakeplayer.mixin;

import ca.spottedleaf.moonrise.common.util.TickThread;
import carpet.patches.EntityPlayerMPFake;
import carpet.patches.FakeClientConnection;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = ServerGamePacketListenerImpl.class, remap = false)
abstract class ServerGamePacketListenerMixin {
    @Shadow
    public ServerPlayer player;
    @Shadow
    private int awaitingTeleport;
    @Shadow
    private @Nullable Vec3 awaitingPositionFromClient;

    @Shadow
    public abstract void handleAcceptTeleportPacket(ServerboundAcceptTeleportationPacket packet);

    @Shadow
    public abstract void resetPosition();

    @Inject(method = "<init>(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/network/Connection;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/server/network/CommonListenerCookie;)V",
            at = @At("RETURN"), require = 1, expect = 1, allow = 1)
    private void carpet$bindFakeSession(MinecraftServer server, Connection connection, ServerPlayer player,
                                        CommonListenerCookie cookie, CallbackInfo ci) {
        if (player instanceof EntityPlayerMPFake && connection instanceof FakeClientConnection fake) {
            fake.bind((ServerGamePacketListenerImpl) (Object) this);
        }
    }

    @Inject(method = "tick()V", at = @At("HEAD"), cancellable = true, require = 1, expect = 1, allow = 1)
    private void carpet$tickSyntheticSession(CallbackInfo ci) {
        if (this.player instanceof EntityPlayerMPFake fake) {
            // Connection.tick is region-owned. Run player simulation once without the real
            // client's position rewind or its keepalive and client-loading timers.
            if (fake.connection.connection.isConnected() && !fake.wonGame) {
                Vec3 awaiting = this.awaitingPositionFromClient;
                if (awaiting != null) {
                    ChunkPos destination = ChunkPos.containing(BlockPos.containing(awaiting));
                    if (!TickThread.isTickThreadFor(fake.level(), destination.x(), destination.z(), 1)) {
                        // The native handler requires the destination and its neighbours to
                        // belong to this region. Wait for the normal Folia ticket handoff.
                        ci.cancel();
                        return;
                    }
                    // The real listener refreshes movement baselines every tick; the synthetic
                    // listener must initialize them before its native acknowledgement.
                    this.resetPosition();
                    this.handleAcceptTeleportPacket(new ServerboundAcceptTeleportationPacket(this.awaitingTeleport,
                            awaiting.x(), awaiting.y(), awaiting.z(), fake.getYRot(), fake.getXRot()));
                }
                if (fake.connection.connection.isConnected()) {
                    fake.doTick();
                }
            }
            ci.cancel();
        }
    }

    @Inject(method = "hasClientLoaded()Z", at = @At("HEAD"), cancellable = true, require = 1, expect = 1, allow = 1)
    private void carpet$syntheticClientLoaded(CallbackInfoReturnable<Boolean> cir) {
        if (this.player instanceof EntityPlayerMPFake) {
            cir.setReturnValue(true);
        }
    }
}
