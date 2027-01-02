// SPDX-License-Identifier: MIT
package carpet.script.external;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Committed native explosion packets complete on their actual recipients, including foreign regions.
 */
public final class ScarpetExplosionPackets {
    private ScarpetExplosionPackets() {
    }

    private static final long REMOTE_PACKET_TIMEOUT_MILLIS = 5_000L;

    private record Packet(ServerLevel world, Vec3 center, float radius, int count, double range, double rangeSquared,
                          boolean audible,
                          ParticleOptions particle, Holder<SoundEvent> sound,
                          WeightedList<ExplosionParticleInfo> blockParticles, Map<Integer, Vec3> impulses) {
    }

    public static CompletableFuture<Void> send(ServerExplosion explosion, int count, ParticleOptions small, ParticleOptions large,
                                               WeightedList<ExplosionParticleInfo> blocks, Holder<SoundEvent> sound) {
        if (explosion.wasCanceled) return CompletableFuture.completedFuture(null);
        var world = explosion.level();
        var sent = ScarpetAttribution.refreshExplosion(explosion).thenCompose(attribution -> ScarpetExplosionActors.world(world, BlockPos.containing(explosion.center()), () -> {
            if (explosion.wasCanceled) return null;
            double range = fun.bm.lophine.carpet.config.modules.GeneralCompatConfig.explosionPacketRange;
            if (!Double.isFinite(range) || range < 0.0D) range = 64.0D;
            boolean audible = true;
            var source = explosion.getDirectSourceEntity();
            if (source != null) {
                var state = attribution.get(source);
                if (state == null)
                    throw new IllegalStateException("No current owner sound metadata for explosion source");
                audible = !state.silent();
            }
            var impulses = explosion.carpetHitPlayerIds();
            var packet = new Packet(world, explosion.center(), explosion.radius(), count, range, range * range, audible, explosion.isSmall() ? small : large, sound, blocks, Map.copyOf(impulses));
            // Fast path: when the entire packet range is owned by the current region, deliver directly
            // without fanning out across every region and dimension on the server.
            if (ownsPacketRange(world, packet.center, packet.range)) {
                var realPlayers = world.getServer().getPlayerList().realPlayers;
                for (ServerPlayer recipient : world.getLocalPlayers()) {
                    if (containsIdentity(realPlayers, recipient)) deliver(packet, recipient);
                }
                return null;
            }
            return packet;
        })).thenCompose(packet -> {
            if (packet == null) return CompletableFuture.completedFuture(null);
            // Multi-region fallback: only fan out to real players in this dimension who are not already retired.
            List<ServerPlayer> recipients = new java.util.ArrayList<>();
            for (ServerPlayer player : world.getServer().getPlayerList().realPlayers) {
                if (player.isRemoved() || player.hasDisconnected()) continue;
                if (player.level() != packet.world) continue;
                if (player.getBukkitEntity().taskScheduler.isRetiredOffThread()) continue;
                recipients.add(player);
            }
            if (recipients.isEmpty()) return CompletableFuture.completedFuture(null);
            return ScarpetExplosionPacketBarrier.fanOut(CompletableFuture.completedFuture(recipients), recipient -> send(packet, recipient));
        });
        ScarpetNativeWork.record(sent);
        return sent;
    }

    private static boolean ownsPacketRange(ServerLevel world, Vec3 center, double range) {
        double minX = center.x - range, maxX = center.x + range, minZ = center.z - range, maxZ = center.z + range;
        if (!Double.isFinite(minX) || !Double.isFinite(maxX) || !Double.isFinite(minZ) || !Double.isFinite(maxZ))
            return false;
        if (minX < Integer.MIN_VALUE || maxX > Integer.MAX_VALUE || minZ < Integer.MIN_VALUE || maxZ > Integer.MAX_VALUE)
            return false;
        return ca.spottedleaf.moonrise.common.util.TickThread.isTickThreadFor(
                world,
                net.minecraft.util.Mth.floor(minX) >> 4,
                net.minecraft.util.Mth.floor(minZ) >> 4,
                net.minecraft.util.Mth.floor(maxX) >> 4,
                net.minecraft.util.Mth.floor(maxZ) >> 4
        );
    }

    private static boolean containsIdentity(List<ServerPlayer> players, ServerPlayer target) {
        for (ServerPlayer player : players) {
            if (player == target) return true;
        }
        return false;
    }

    private static void deliver(Packet packet, ServerPlayer recipient) {
        if (!recipient.isRemoved() && !recipient.hasDisconnected() && recipient.level() == packet.world
                && recipient.distanceToSqr(packet.center) < packet.rangeSquared) {
            recipient.connection.send(new ClientboundExplodePacket(packet.center, packet.radius, packet.count,
                    Optional.ofNullable(packet.impulses.get(recipient.getId())),
                    packet.particle, packet.sound, packet.blockParticles, packet.audible));
        }
    }

    private static CompletableFuture<Void> send(Packet packet, ServerPlayer recipient) {
        if (ca.spottedleaf.moonrise.common.util.TickThread.isTickThreadFor(recipient)) {
            deliver(packet, recipient);
            return CompletableFuture.completedFuture(null);
        }
        var done = new CompletableFuture<Void>();
        ScarpetNativeWork.record(done);
        boolean scheduled = recipient.getBukkitEntity().taskScheduler.schedule(owned -> {
            try {
                if (owned == recipient) deliver(packet, recipient);
                done.complete(null);
            } catch (Throwable failure) {
                done.completeExceptionally(failure);
            }
        }, retired -> done.complete(null), 1L);
        if (!scheduled) {
            done.complete(null);
            return done;
        }
        // A stalled foreign region or unresponsive fake-player scheduler must never freeze an explosion caller forever.
        return done.completeOnTimeout(null, REMOTE_PACKET_TIMEOUT_MILLIS, java.util.concurrent.TimeUnit.MILLISECONDS);
    }
}
