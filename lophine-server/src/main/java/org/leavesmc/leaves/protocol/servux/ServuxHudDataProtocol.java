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
import com.mojang.serialization.DataResult;
import fun.bm.lophine.config.modules.function.protocol.ServuxProtocolConfig;
import fun.bm.lophine.utils.concurrent.AbstractConcurrentTable;
import fun.bm.lophine.utils.concurrent.OptimizedConcurrentTable;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.saveddata.WeatherData;
import org.jetbrains.annotations.NotNull;
import org.leavesmc.leaves.protocol.core.LeavesCustomPayload;
import org.leavesmc.leaves.protocol.core.LeavesProtocol;
import org.leavesmc.leaves.protocol.core.ProtocolHandler;
import org.leavesmc.leaves.protocol.core.ProtocolUtils;
import org.leavesmc.leaves.protocol.servux.logger.DataLogger;

import javax.annotation.Nonnull;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@LeavesProtocol.Register(namespace = "servux")
public class ServuxHudDataProtocol implements LeavesProtocol {

    public static final int PROTOCOL_VERSION = 3;
    private static final int LEGACY_PROTOCOL_VERSION = 2;

    private static final Map<ServerPlayer, Integer> players = new ConcurrentHashMap<>();
    private static final int updateInterval = 80;

    private static final Map<ServerPlayer, List<DataLogger.Type>> loggerPlayers = new ConcurrentHashMap<>();
    private static final Map<DataLogger.Type, DataLogger<?>> LOGGERS = new ConcurrentHashMap<>();
    private static final AbstractConcurrentTable<DataLogger.Type, ServerPlayer, Tag> DATA = new OptimizedConcurrentTable<>(false, false, true);

    private static final AtomicBoolean SPAWN_CHANGED = new AtomicBoolean();

    public static void spawnChanged() {
        SPAWN_CHANGED.set(true);
    }

    @ProtocolHandler.Init
    private static void initializeLoggers() {
        if (!LOGGERS.isEmpty()) {
            return;
        }
        for (DataLogger.Type type : DataLogger.Type.VALUES) {
            DataLogger<?> entry = type.init();
            if (entry != null) {
                LOGGERS.put(type, entry);
            }
        }
    }

    @ProtocolHandler.PlayerLeave
    private static void onPlayerLeave(ServerPlayer player) {
        players.remove(player);
        loggerPlayers.remove(player);
        DATA.clearXZ(player);
    }

    @ProtocolHandler.PayloadReceiver(payload = HudDataPayload.class)
    public static void onPacketReceive(ServerPlayer player, HudDataPayload payload) {
        if (!TickThread.isTickThreadFor(player)) {
            player.getBukkitEntity().taskScheduler.schedule(current -> {
                if (current == player && !player.hasDisconnected()) onPacketReceive(player, payload);
            }, null, 1L);
            return;
        }
        switch (payload.packetType) {
            case PACKET_C2S_METADATA_REQUEST -> {
                int version = payload.nbt.getIntOr("version", -1);
                if (version == LEGACY_PROTOCOL_VERSION || version == PROTOCOL_VERSION) {
                    players.put(player, version);
                    sendHudMetadata(player);
                }
            }
            case PACKET_C2S_SPAWN_DATA_REQUEST -> {
                if (players.containsKey(player)) refreshSpawnMetadata(player);
            }
            case PACKET_C2S_RECIPE_MANAGER_REQUEST -> {
                if (players.containsKey(player)) refreshRecipeManager(player);
            }
            case PACKET_C2S_DATA_LOGGER_REQUEST -> {
                if (players.containsKey(player)) refreshLoggers(player, payload.nbt);
            }
            case PACKET_C2S_UNREGISTER_REPLY -> {
                players.remove(player);
                loggerPlayers.remove(player);
                DATA.clearXZ(player);
            }
        }
    }

    public static void sendHudMetadata(ServerPlayer player) {
        CompoundTag metadata = new CompoundTag();
        metadata.putString("name", "hud_data");
        metadata.putString("id", HudDataPayload.CHANNEL.toString());
        metadata.putInt("version", players.getOrDefault(player, PROTOCOL_VERSION));
        metadata.putString("servux", ServuxProtocol.SERVUX_STRING);
        if (ServuxProtocolConfig.hudLoggerProtocol) {
            CompoundTag nbt = new CompoundTag();
            for (DataLogger.Type type : DataLogger.Type.VALUES) {
                nbt.putBoolean(type.getSerializedName(), isLoggerTypeEnabled(type));
            }
            metadata.put("Loggers", nbt);
        }
        putWorldData(metadata, player);

        sendPacket(player, new HudDataPayload(HudDataPayloadType.PACKET_S2C_METADATA, metadata));
    }

    public static void refreshSpawnMetadata(ServerPlayer player) {
        CompoundTag metadata = new CompoundTag();
        metadata.putString("id", HudDataPayload.CHANNEL.toString());
        metadata.putString("servux", ServuxProtocol.SERVUX_STRING);
        putWorldData(metadata, player);

        sendPacket(player, new HudDataPayload(HudDataPayloadType.PACKET_S2C_SPAWN_DATA, metadata));
    }

    public static void refreshRecipeManager(ServerPlayer player) {
        Collection<RecipeHolder<?>> recipes = MinecraftServer.getServer().getRecipeManager().getRecipes();
        CompoundTag nbt = new CompoundTag();
        ListTag list = new ListTag();

        recipes.forEach((recipeEntry -> {
            DataResult<Tag> dr = Recipe.DIRECT_CODEC.encodeStart(player.registryAccess().createSerializationContext(NbtOps.INSTANCE), recipeEntry.value());

            if (dr.result().isPresent()) {
                CompoundTag entry = new CompoundTag();
                entry.putString("id_reg", recipeEntry.id().registry().toString());
                entry.putString("id_value", recipeEntry.id().identifier().toString());
                entry.put("recipe", dr.result().get());
                list.add(entry);
            }
        }));

        nbt.put("RecipeManager", list);
        sendPacket(player, new HudDataPayload(HudDataPayloadType.PACKET_S2C_NBT_RESPONSE_START, nbt));
    }

    public static void refreshWeatherData(ServerPlayer player) {
        if (!ServuxProtocolConfig.hudShareWeatherStatus
                || !ServuxProtocol.hasPermissionLevel(player, ServuxProtocolConfig.hudWeatherPermissionLevel)) {
            return;
        }
        ServerLevel level = MinecraftServer.getServer().overworld();
        if (!level.getGameRules().get(GameRules.ADVANCE_WEATHER)) { // Leaves - Paper 26.1: RULE_WEATHER_CYCLE -> ADVANCE_WEATHER, getBoolean -> get
            return;
        }

        CompoundTag nbt = new CompoundTag();
        nbt.putString("id", HudDataPayload.CHANNEL.toString());
        nbt.putString("servux", ServuxProtocol.SERVUX_STRING);

        // Leaves - Paper 26.1: weather state moved from PaperLevelOverrides to saveddata.WeatherData
        final WeatherData weatherData = level.getWeatherData();
        if (weatherData.isRaining() && weatherData.getRainTime() > -1) {
            nbt.putInt("SetRaining", weatherData.getRainTime());
            nbt.putBoolean("isRaining", true);
        } else {
            nbt.putBoolean("isRaining", false);
        }

        if (weatherData.isThundering() && weatherData.getThunderTime() > -1) {
            nbt.putInt("SetThundering", weatherData.getThunderTime());
            nbt.putBoolean("isThundering", true);
        } else {
            nbt.putBoolean("isThundering", false);
        }

        if (weatherData.getClearWeatherTime() > -1) {
            nbt.putInt("SetClear", weatherData.getClearWeatherTime());
        }

        sendPacket(player, new HudDataPayload(HudDataPayloadType.PACKET_S2C_WEATHER_TICK, nbt));
    }

    private static void putWorldData(@NotNull CompoundTag metadata, ServerPlayer player) {
        boolean shareSeed = ServuxProtocolConfig.hudMetadataShareSeed
                && ServuxProtocol.hasPermissionLevel(player, ServuxProtocolConfig.hudSeedPermissionLevel);
        putWorldData(metadata, MinecraftServer.getServer(), players.getOrDefault(player, PROTOCOL_VERSION), shareSeed);
    }

    static void putWorldData(CompoundTag metadata, MinecraftServer server, int version, boolean shareSeed) {
        var spawn = server.getRespawnData().globalPos();
        BlockPos spawnPos = spawn.pos();
        metadata.putString("spawnDimension", spawn.dimension().identifier().toString());
        metadata.putInt("spawnPosX", spawnPos.getX());
        metadata.putInt("spawnPosY", spawnPos.getY());
        metadata.putInt("spawnPosZ", spawnPos.getZ());
        if (version == LEGACY_PROTOCOL_VERSION) {
            metadata.putInt("spawnChunkRadius", server.findRespawnDimension().getGameRules().get(GameRules.RESPAWN_RADIUS));
        }

        if (shareSeed) {
            metadata.putLong("worldSeed", server.overworld().getSeed());
        }
    }

    public static void refreshLoggers(ServerPlayer player, @Nonnull CompoundTag nbt) {
        if (!player.getBukkitEntity().hasPermission("servux.provider.hud_data.logger")) {
            player.sendSystemMessage(Component.translatable("servux.hud_data.error.insufficient_for_loggers", "any"));
            return;
        }

        if (nbt.isEmpty()) {
            return;
        }

        EnumSet<DataLogger.Type> list = EnumSet.noneOf(DataLogger.Type.class);

        for (String key : nbt.keySet()) {
            DataLogger.Type type = DataLogger.Type.fromStringStatic(key);

            if (type != null && nbt.getBooleanOr(key, false)) {
                list.add(type);
            }
        }
        if (!list.isEmpty()) {
            loggerPlayers.put(player, List.copyOf(list));
        } else {
            loggerPlayers.remove(player);
        }
        DATA.clearXZ(player);
    }

    private static boolean isLoggerTypeEnabled(DataLogger.Type type) {
        return ServuxProtocolConfig.hudEnabledLoggers.contains(type.getSerializedName());
    }

    @ProtocolHandler.Ticker
    public void protocolTick() {
        boolean refreshSpawn = SPAWN_CHANGED.getAndSet(false);
        if (!refreshSpawn && !ServuxProtocolConfig.hudShareWeatherStatus) return;
        for (ServerPlayer player : players.keySet()) {
            if (TickThread.isTickThreadFor(player)) {
                refreshWorldData(player, refreshSpawn);
            } else {
                player.getBukkitEntity().taskScheduler.schedule(current -> {
                    if (current == player) refreshWorldData(player, refreshSpawn);
                }, null, 1L);
            }
        }
    }

    private static void refreshWorldData(ServerPlayer player, boolean refreshSpawn) {
        if (!players.containsKey(player) || player.hasDisconnected()) return;
        if (refreshSpawn) refreshSpawnMetadata(player);
        refreshWeatherData(player);
    }

    @ProtocolHandler.Ticker(tickerId = "logger")
    public void loggerTick() {
        if (!ServuxProtocolConfig.hudLoggerProtocol || loggerPlayers.isEmpty()) {
            return;
        }

        long currentTime = System.currentTimeMillis() / 50;
        if (currentTime % Math.max(1, ServuxProtocolConfig.hudUpdateInterval) == 0) {
            MinecraftServer server = MinecraftServer.getServer();
            loggerPlayers.forEach((player, list) -> {
                for (DataLogger.Type type : list) {
                    DataLogger<?> logger = LOGGERS.get(type);
                    if (logger == null || !isLoggerTypeEnabled(type)) continue;
                    Tag ret = logger.getResult(server, this, player);
                    if (ret != null) {
                        applyData(type, player, ret);
                    }
                }
            });
        }

        loggerPlayers.forEach((player, list) -> {
            CompoundTag nbt = new CompoundTag();
            for (DataLogger.Type type : list) {
                List<Tag> data0 = DATA.getZ(type, player);
                if (data0.isEmpty()) continue;
                Tag data = data0.getFirst();
                if (data != null) {
                    DATA.remove(type, player, data);
                    if (isLoggerTypeEnabled(type)) nbt.put(type.getSerializedName(), data);
                }
            }
            if (!nbt.isEmpty() && loggerPlayers.get(player) == list) {
                sendPacket(player, new HudDataPayload(HudDataPayloadType.PACKET_S2C_DATA_LOGGER_TICK, nbt));
            }
        });
    }

    public void applyData(DataLogger.Type type, ServerPlayer player, Tag tag) {
        // A region task can finish after the client changed its logger subscriptions.
        List<DataLogger.Type> list = loggerPlayers.get(player);
        if (list != null && list.contains(type) && isLoggerTypeEnabled(type)) DATA.put(type, player, tag);
    }

    @Override
    public boolean isActive() {
        return ServuxProtocolConfig.hudMetadataProtocol;
    }

    @Override
    public int tickerInterval(String tickerID) {
        return tickerID.equals("logger") ? 1 : updateInterval;
    }

    public static void sendPacket(ServerPlayer player, HudDataPayload payload) {
        Integer version = players.get(player);
        if (version == null) {
            return;
        }
        if (payload.packetType == HudDataPayloadType.PACKET_S2C_NBT_RESPONSE_START) {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            if (version == LEGACY_PROTOCOL_VERSION) {
                buffer.writeNbt(payload.nbt);
            } else {
                ServuxDataByteBuf.write(buffer, payload.nbt);
            }
            PacketSplitter.send(ServuxHudDataProtocol::sendWithSplitter, buffer, player);
        } else {
            ProtocolUtils.sendPayloadPacket(player, new HudDataPayload(payload.packetType, payload.nbt, payload.buffer, version));
        }
    }

    private static void sendWithSplitter(ServerPlayer player, FriendlyByteBuf buf) {
        sendPacket(player, new HudDataPayload(HudDataPayloadType.PACKET_S2C_NBT_RESPONSE_DATA, buf));
    }

    public enum HudDataPayloadType {
        PACKET_S2C_METADATA(1),
        PACKET_C2S_METADATA_REQUEST(2),
        PACKET_S2C_SPAWN_DATA(3),
        PACKET_C2S_SPAWN_DATA_REQUEST(4),
        PACKET_S2C_WEATHER_TICK(5),
        PACKET_C2S_RECIPE_MANAGER_REQUEST(6),
        PACKET_S2C_DATA_LOGGER_TICK(7),
        PACKET_C2S_DATA_LOGGER_REQUEST(8),
        PACKET_C2S_UNREGISTER_REPLY(9),
        // For Packet Splitter (Oversize Packets, S2C)
        PACKET_S2C_NBT_RESPONSE_START(10),
        PACKET_S2C_NBT_RESPONSE_DATA(11);

        public final int type;

        HudDataPayloadType(int type) {
            this.type = type;
            Helper.ID_TO_TYPE.put(type, this);
        }

        public static HudDataPayloadType fromId(int id) {
            return Helper.ID_TO_TYPE.get(id);
        }

        private static final class Helper {
            static Map<Integer, HudDataPayloadType> ID_TO_TYPE = new HashMap<>();
        }
    }

    public record HudDataPayload(HudDataPayloadType packetType, CompoundTag nbt,
                                 FriendlyByteBuf buffer, int protocolVersion) implements LeavesCustomPayload {

        @ID
        public static final Identifier CHANNEL = ServuxProtocol.id("hud_metadata");

        @Codec
        public static final StreamCodec<FriendlyByteBuf, HudDataPayload> CODEC = StreamCodec.of(
                (buf, payload) -> {
                    buf.writeVarInt(payload.packetType().type);
                    switch (payload.packetType()) {
                        case PACKET_S2C_NBT_RESPONSE_DATA ->
                                buf.writeBytes(payload.buffer(), payload.buffer().readerIndex(), payload.buffer().readableBytes());
                        // The handshake remains vanilla network NBT in both protocol versions.
                        case PACKET_C2S_METADATA_REQUEST, PACKET_S2C_METADATA -> buf.writeNbt(payload.nbt());
                        case PACKET_C2S_SPAWN_DATA_REQUEST,
                             PACKET_S2C_SPAWN_DATA, PACKET_S2C_WEATHER_TICK, PACKET_C2S_RECIPE_MANAGER_REQUEST,
                             PACKET_C2S_DATA_LOGGER_REQUEST, PACKET_S2C_DATA_LOGGER_TICK -> {
                            if (payload.protocolVersion() == LEGACY_PROTOCOL_VERSION) {
                                buf.writeNbt(payload.nbt());
                            } else {
                                ServuxDataByteBuf.write(buf, payload.nbt());
                            }
                        }
                        case PACKET_C2S_UNREGISTER_REPLY -> ServuxDataByteBuf.write(buf, payload.nbt());
                    }
                },
                buf -> {
                    HudDataPayloadType type = HudDataPayloadType.fromId(buf.readVarInt());
                    if (type == null) {
                        throw new IllegalStateException("invalid packet type received");
                    }
                    switch (type) {
                        case PACKET_S2C_NBT_RESPONSE_DATA -> {
                            return new HudDataPayload(type, new FriendlyByteBuf(buf.readBytes(buf.readableBytes())));
                        }
                        case PACKET_C2S_METADATA_REQUEST, PACKET_S2C_METADATA -> {
                            CompoundTag nbt = buf.readNbt();
                            if (nbt == null) {
                                throw new IllegalArgumentException("Missing Servux HUD metadata");
                            }
                            return new HudDataPayload(type, nbt, null, nbt.getIntOr("version", -1));
                        }
                        case PACKET_C2S_SPAWN_DATA_REQUEST,
                             PACKET_S2C_SPAWN_DATA, PACKET_S2C_WEATHER_TICK,
                             PACKET_C2S_RECIPE_MANAGER_REQUEST, PACKET_C2S_DATA_LOGGER_REQUEST,
                             PACKET_S2C_DATA_LOGGER_TICK -> {
                            // A v2 compound starts with TAG_COMPOUND; a v3 length prefix
                            // is at most 16 MiB and cannot start with that byte.
                            if (buf.getUnsignedByte(buf.readerIndex()) == Tag.TAG_COMPOUND
                                    || (buf.readableBytes() == 1 && buf.getByte(buf.readerIndex()) == Tag.TAG_END)) {
                                CompoundTag nbt = buf.readNbt();
                                return new HudDataPayload(type, nbt == null ? new CompoundTag() : nbt, null, LEGACY_PROTOCOL_VERSION);
                            }
                            return new HudDataPayload(type, ServuxDataByteBuf.read(buf, 16 * 1024 * 1024));
                        }
                        case PACKET_C2S_UNREGISTER_REPLY -> {
                            ServuxDataByteBuf.skip(buf);
                            return new HudDataPayload(type, new CompoundTag());
                        }
                    }
                    throw new IllegalStateException("invalid packet type received");
                }
        );

        public HudDataPayload(HudDataPayloadType type, CompoundTag nbt) {
            this(type, nbt, null, PROTOCOL_VERSION);
        }

        public HudDataPayload(HudDataPayloadType type, FriendlyByteBuf buffer) {
            this(type, new CompoundTag(), buffer, PROTOCOL_VERSION);
        }
    }
}
