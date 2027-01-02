/*
 * This file is part of Leaves (https://github.com/LeavesMC/Leaves)
 *
 * Leaves is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Leaves is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Leaves. If not, see <https://www.gnu.org/licenses/>.
 */

package org.leavesmc.leaves.protocol.servux;

import ca.spottedleaf.moonrise.common.util.TickThread;
import com.mojang.logging.LogUtils;
import fun.bm.lophine.config.modules.function.protocol.ServuxProtocolConfig;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import org.jetbrains.annotations.NotNull;
import org.leavesmc.leaves.protocol.core.LeavesCustomPayload;
import org.leavesmc.leaves.protocol.core.LeavesProtocol;
import org.leavesmc.leaves.protocol.core.ProtocolHandler;
import org.leavesmc.leaves.protocol.core.ProtocolUtils;
import org.slf4j.Logger;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;


// Powered by Servux(https://github.com/sakura-ryoko/servux)

@LeavesProtocol.Register(namespace = "servux")
public class ServuxStructuresProtocol implements LeavesProtocol {
    private static final Logger LOGGER = LogUtils.getClassLogger();

    public static final int PROTOCOL_VERSION = 3;
    private static final int updateInterval = 40;
    private static final Map<Integer, ServerPlayer> players = new ConcurrentHashMap<>();
    private static final Map<UUID, Map<ChunkPos, Timeout>> timeouts = new ConcurrentHashMap<>();
    private static final Map<UUID, Identifier> playerDimensions = new ConcurrentHashMap<>();
    private static volatile int retainDistance;

    @ProtocolHandler.PlayerJoin
    public static void onPlayerJoin(ServerPlayer player) {
        sendMetaData(player);
    }

    @ProtocolHandler.PayloadReceiver(payload = StructuresPayload.class)
    public static void onPacketReceive(ServerPlayer player, StructuresPayload payload) {
        if (!TickThread.isTickThreadFor(player)) {
            player.getBukkitEntity().taskScheduler.schedule(current -> {
                if (current == player && !player.hasDisconnected()) onPacketReceive(player, payload);
            }, null, 1L);
            return;
        }
        switch (payload.packetType()) {
            case PACKET_C2S_STRUCTURES_REGISTER -> {
                if (payload.nbt().getIntOr("version", -1) >= PROTOCOL_VERSION && ServuxProtocolConfig.structureProtocol) {
                    onPlayerSubscribed(player);
                }
            }
            case PACKET_C2S_REQUEST_SPAWN_METADATA -> ServuxHudDataProtocol.refreshSpawnMetadata(player); // move to
            case PACKET_C2S_STRUCTURES_UNREGISTER -> onPlayerLoggedOut(player);
        }
    }

    @ProtocolHandler.PlayerLeave
    public static void onPlayerLoggedOut(@NotNull ServerPlayer player) {
        if (!players.remove(player.getId(), player)) return;
        timeouts.remove(player.getUUID());
        playerDimensions.remove(player.getUUID());
    }

    @ProtocolHandler.Ticker
    public static void tick() {
        MinecraftServer server = MinecraftServer.getServer();
        long tickCounter = System.currentTimeMillis() / 50;
        retainDistance = server.getPlayerList().getViewDistance() + 2;
        for (ServerPlayer player : players.values()) {
            if (player.hasDisconnected()) {
                continue;
            }
            if (TickThread.isTickThreadFor(player)) {
                tickPlayer(player, tickCounter);
            } else {
                player.getBukkitEntity().taskScheduler.schedule(entity -> {
                    if (entity == player && !player.hasDisconnected() && players.get(player.getId()) == player) {
                        tickPlayer(player, tickCounter);
                    }
                }, null, 1L);
            }
        }
    }

    private static void tickPlayer(@NotNull ServerPlayer player, long tickCounter) {
        Identifier dimension = player.level().dimension().identifier();
        Identifier previousDimension = playerDimensions.put(player.getUUID(), dimension);
        if (previousDimension != null && !previousDimension.equals(dimension)) {
            initialSyncStructures(player, initialScanRadius(player), tickCounter);
        } else {
            refreshTrackedChunks(player, tickCounter);
        }
    }

    public static void onStartedWatchingChunk(ServerPlayer player, LevelChunk chunk) {
        if (players.get(player.getId()) == player) {
            addChunkTimeoutIfHasReferences(player.getUUID(), chunk, System.currentTimeMillis() / 50);
        }
    }

    private static void addChunkTimeoutIfHasReferences(final UUID uuid, LevelChunk chunk, final long tickCounter) {
        final ChunkPos pos = chunk.getPos();

        // Do not read a remote chunk's mutable reference sets on the viewer's region.
        if (!TickThread.isTickThreadFor(chunk.getLevel(), pos.x(), pos.z())
                || chunk.getAllReferences().values().stream().anyMatch(set -> !set.isEmpty())) {
            timeouts.computeIfAbsent(uuid, ignored -> new ConcurrentHashMap<>())
                    .computeIfAbsent(pos, ignored -> new Timeout(tickCounter - ServuxProtocolConfig.structureTimeout));
        }
    }

    public static void onPlayerSubscribed(@NotNull ServerPlayer player) {
        if (players.putIfAbsent(player.getId(), player) == null) {
            playerDimensions.put(player.getUUID(), player.level().dimension().identifier());
        } else {
            LOGGER.warn("{} re-register servux:structures", player.getScoreboardName());
        }

        sendMetaData(player);
        initialSyncStructures(player, initialScanRadius(player), System.currentTimeMillis() / 50);
    }

    private static int initialScanRadius(ServerPlayer player) {
        // The raw player override is -1 when the send distance is inherited.
        int distance = player.getBukkitEntity().getSendViewDistance();
        return (distance > 0 ? distance : player.getBukkitEntity().getWorld().getViewDistance()) + 2;
    }

    private static void sendMetaData(ServerPlayer player) {
        CompoundTag tag = new CompoundTag();
        tag.putString("name", "structure_bounding_boxes");
        tag.putString("id", StructuresPayload.CHANNEL.toString());
        tag.putInt("version", PROTOCOL_VERSION);
        tag.putString("servux", ServuxProtocol.SERVUX_STRING);
        tag.putInt("timeout", ServuxProtocolConfig.structureTimeout);

        sendPacket(player, new StructuresPayload(StructuresPayloadType.PACKET_S2C_METADATA, tag));
    }

    public static void initialSyncStructures(ServerPlayer player, int chunkRadius, long tickCounter) {
        ChunkPos center = player.getLastSectionPos().chunk();
        var chunks = new ArrayList<ChunkPos>();
        for (int x = center.x() - chunkRadius; x <= center.x() + chunkRadius; ++x) {
            for (int z = center.z() - chunkRadius; z <= center.z() + chunkRadius; ++z) {
                chunks.add(new ChunkPos(x, z));
            }
        }
        timeouts.put(player.getUUID(), new ConcurrentHashMap<>());
        scan(player, chunks, tickCounter);
    }

    private static void scan(ServerPlayer player, Collection<ChunkPos> chunks, long tickCounter) {
        ServerLevel world = player.level();
        deliver(player, world, ServuxStructureScan.references(world, chunks), references -> {
            if (!references.isEmpty()) sendStructures(player, references, tickCounter);
        });
    }

    private static <T> void deliver(ServerPlayer player, ServerLevel world, CompletableFuture<T> work, Consumer<T> send) {
        // The timeout map changes with every registration or dimension switch.
        UUID id = player.getUUID();
        var subscription = timeouts.get(id);
        if (subscription == null) return;
        work.whenComplete((value, failure) -> {
            if (failure != null) {
                if (world.getServer().isRunning()) LOGGER.debug("Servux structure scan ended for {}", id, failure);
                return;
            }
            Runnable apply = () -> {
                if (players.get(player.getId()) == player && timeouts.get(id) == subscription
                        && player.level() == world && !player.hasDisconnected() && ServuxProtocolConfig.structureProtocol) {
                    send.accept(value);
                }
            };
            if (TickThread.isTickThreadFor(player)) apply.run();
            else player.getBukkitEntity().taskScheduler.schedule(current -> {
                if (current == player) apply.run();
            }, null, 1L);
        });
    }

    public static Map<Structure, LongSet> getStructureReferences(ServerLevel world, ChunkPos center, int chunkRadius) {
        Map<Structure, LongSet> references = new HashMap<>();

        for (int cx = center.x() - chunkRadius; cx <= center.x() + chunkRadius; ++cx) { // Leaves - Paper 26.1: ChunkPos record accessors
            for (int cz = center.z() - chunkRadius; cz <= center.z() + chunkRadius; ++cz) { // Leaves - Paper 26.1: ChunkPos record accessors
                getReferencesFromChunk(cx, cz, world, references);
            }
        }

        return references;
    }

    public static void getReferencesFromChunk(int chunkX, int chunkZ, Level world, Map<Structure, LongSet> references) {
        if (!TickThread.isTickThreadFor(world, chunkX, chunkZ)) return;
        ChunkAccess chunk = world.getChunkIfLoadedImmediately(chunkX, chunkZ);
        if (chunk == null) return;
        chunk.getAllReferences().forEach((structure, starts) -> {
            if (!starts.isEmpty())
                references.computeIfAbsent(structure, ignored -> new LongOpenHashSet()).addAll(starts);
        });
    }

    public static void sendStructures(ServerPlayer player, Map<Structure, LongSet> references, long tickCounter) {
        ServerLevel world = player.level();
        deliver(player, world, ServuxStructureScan.structures(world, references), structures -> {
            if (structures.isEmpty()) return;
            addOrRefreshTimeouts(player.getUUID(), references, tickCounter);
            CompoundTag data = new CompoundTag();
            data.put("Structures", structures);
            sendPacket(player, new StructuresPayload(StructuresPayloadType.PACKET_S2C_STRUCTURE_DATA_START, data));
        });
    }

    // Compatibility helpers for local callers. The wire path above preserves multiple starts per chunk.
    public static ListTag getStructureList(Map<ChunkPos, StructureStart> structures, ServerLevel world) {
        ListTag list = new ListTag();
        StructurePieceSerializationContext ctx = StructurePieceSerializationContext.fromLevel(world);

        for (Map.Entry<ChunkPos, StructureStart> entry : structures.entrySet()) {
            ChunkPos pos = entry.getKey();
            if (!TickThread.isTickThreadFor(world, pos.x(), pos.z()) || !entry.getValue().isValid()) continue;
            CompoundTag tag = entry.getValue().createTag(ctx, pos);
            tag.putBoolean("ExpandBox", entry.getValue().getStructure().terrainAdaptation()
                    != net.minecraft.world.level.levelgen.structure.TerrainAdjustment.NONE);
            list.add(tag);
        }

        return list;
    }

    public static Map<ChunkPos, StructureStart> getStructureStarts(ServerLevel world, Map<Structure, LongSet> references) {
        Map<ChunkPos, StructureStart> starts = new HashMap<>();

        for (Map.Entry<Structure, LongSet> entry : references.entrySet()) {
            Structure structure = entry.getKey();
            LongSet startChunks = entry.getValue();
            LongIterator iter = startChunks.iterator();

            while (iter.hasNext()) {
                ChunkPos pos = ChunkPos.unpack(iter.nextLong()); // Leaves - Paper 26.1: ChunkPos constructor replaced with unpack

                if (!TickThread.isTickThreadFor(world, pos.x(), pos.z())) continue;
                ChunkAccess chunk = world.getChunkIfLoadedImmediately(pos.x(), pos.z());
                StructureStart start = null;
                if (chunk != null) {
                    start = chunk.getStartForStructure(structure);
                }

                if (start != null) {
                    starts.put(pos, start);
                }
            }
        }

        return starts;
    }

    public static void refreshTrackedChunks(ServerPlayer player, long tickCounter) {
        UUID uuid = player.getUUID();
        Map<ChunkPos, Timeout> map = timeouts.get(uuid);

        if (map != null) {
            sendAndRefreshExpiredStructures(player, map, tickCounter);
        }
    }

    public static void sendAndRefreshExpiredStructures(ServerPlayer player, Map<ChunkPos, Timeout> map, long tickCounter) {
        Set<ChunkPos> positionsToUpdate = new HashSet<>();

        for (Map.Entry<ChunkPos, Timeout> entry : map.entrySet()) {
            Timeout out = entry.getValue();

            if (out.needsUpdate(ServuxProtocolConfig.structureTimeout, tickCounter)) {
                positionsToUpdate.add(entry.getKey());
            }
        }

        if (!positionsToUpdate.isEmpty()) {
            ChunkPos center = player.getLastSectionPos().chunk();
            List<ChunkPos> chunks = new ArrayList<>();

            for (ChunkPos pos : positionsToUpdate) {
                if (isOutOfRange(pos, center)) {
                    map.remove(pos);
                } else {
                    chunks.add(pos);

                    Timeout timeout = map.get(pos);

                    if (timeout != null) {
                        timeout.setLastSync(tickCounter);
                    }
                }
            }

            if (!chunks.isEmpty()) scan(player, chunks, tickCounter);
        }
    }

    protected static boolean isOutOfRange(ChunkPos pos, ChunkPos center) {
        return Math.abs(pos.x() - center.x()) > retainDistance || Math.abs(pos.z() - center.z()) > retainDistance; // Leaves - Paper 26.1: ChunkPos record accessors
    }

    public static void addOrRefreshTimeouts(final UUID uuid, final Map<Structure, LongSet> references, final long tickCounter) {
        Map<ChunkPos, Timeout> map = timeouts.computeIfAbsent(uuid, (u) -> new ConcurrentHashMap<>());

        for (LongSet chunks : references.values()) {
            for (Long chunkPosLong : chunks) {
                final ChunkPos pos = ChunkPos.unpack(chunkPosLong); // Leaves - Paper 26.1: ChunkPos constructor replaced with unpack
                map.computeIfAbsent(pos, (p) -> new Timeout(tickCounter)).setLastSync(tickCounter);
            }
        }
    }

    public static void sendPacket(ServerPlayer player, StructuresPayload payload) {
        if (payload.packetType() == StructuresPayloadType.PACKET_S2C_STRUCTURE_DATA_START) {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            ServuxDataByteBuf.write(buffer, payload.nbt());
            PacketSplitter.send(ServuxStructuresProtocol::sendWithSplitter, buffer, player);
        } else {
            ProtocolUtils.sendPayloadPacket(player, payload);
        }
    }

    private static void sendWithSplitter(ServerPlayer player, FriendlyByteBuf buf) {
        sendPacket(player, new StructuresPayload(StructuresPayloadType.PACKET_S2C_STRUCTURE_DATA, buf));
    }

    @Override
    public int tickerInterval(String tickerID) {
        return updateInterval;
    }

    @Override
    public boolean isActive() {
        return ServuxProtocolConfig.structureProtocol;
    }

    public enum StructuresPayloadType {
        PACKET_S2C_METADATA(1),
        PACKET_S2C_STRUCTURE_DATA(2),
        PACKET_C2S_STRUCTURES_REGISTER(3),
        PACKET_C2S_STRUCTURES_UNREGISTER(4),
        PACKET_S2C_STRUCTURE_DATA_START(5),
        PACKET_S2C_SPAWN_METADATA(10),
        PACKET_C2S_REQUEST_SPAWN_METADATA(11),
        PACKET_S2C_WEATHER_DATA(12);

        public final int type;

        StructuresPayloadType(int type) {
            this.type = type;
            Helper.ID_TO_TYPE.put(type, this);
        }

        public static StructuresPayloadType fromId(int id) {
            return Helper.ID_TO_TYPE.get(id);
        }

        private static final class Helper {
            static Map<Integer, StructuresPayloadType> ID_TO_TYPE = new HashMap<>();
        }
    }

    public record StructuresPayload(StructuresPayloadType packetType, CompoundTag nbt,
                                    FriendlyByteBuf buffer) implements LeavesCustomPayload {

        @ID
        public static final Identifier CHANNEL = ServuxProtocol.id("structures");

        @Codec
        public static final StreamCodec<FriendlyByteBuf, StructuresPayload> CODEC = StreamCodec.of(
                (buf, payload) -> {
                    buf.writeVarInt(payload.packetType().type);
                    if (payload.packetType().equals(StructuresPayloadType.PACKET_S2C_STRUCTURE_DATA)) {
                        buf.writeBytes(payload.buffer().readBytes(payload.buffer().readableBytes()));
                    } else {
                        buf.writeNbt(payload.nbt());
                    }
                },
                buf -> {
                    int i = buf.readVarInt();
                    StructuresPayloadType type = StructuresPayloadType.fromId(i);
                    if (type == null) {
                        throw new IllegalStateException("invalid packet type received");
                    } else if (type.equals(StructuresPayloadType.PACKET_S2C_STRUCTURE_DATA)) {
                        return new StructuresPayload(type, new FriendlyByteBuf(buf.readBytes(buf.readableBytes())));
                    } else {
                        return new StructuresPayload(type, buf.readNbt());
                    }
                }
        );

        public StructuresPayload(StructuresPayloadType packetType, CompoundTag nbt) {
            this(packetType, nbt, null);
        }

        public StructuresPayload(StructuresPayloadType packetType, FriendlyByteBuf buffer) {
            this(packetType, new CompoundTag(), buffer);
        }
    }

    public static class Timeout {
        private volatile long lastSync;

        public Timeout(long currentTick) {
            this.lastSync = currentTick;
        }

        public boolean needsUpdate(int timeout, long currentTick) {
            return timeout == -1 || currentTick - this.lastSync >= timeout;
        }

        public void setLastSync(long tickCounter) {
            this.lastSync = tickCounter;
        }
    }
}
