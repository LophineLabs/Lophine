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

package org.leavesmc.leaves.protocol;

import ca.spottedleaf.moonrise.common.util.TickThread;
import fun.bm.lophine.config.modules.function.protocol.AppleSkinProtocolConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.gamerules.GameRules;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.leavesmc.leaves.protocol.core.Context;
import org.leavesmc.leaves.protocol.core.LeavesProtocol;
import org.leavesmc.leaves.protocol.core.ProtocolHandler;
import org.leavesmc.leaves.protocol.core.ProtocolUtils;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@LeavesProtocol.Register(namespace = "appleskin")
public class AppleSkinProtocol implements LeavesProtocol {

    public static final String PROTOCOL_ID = "appleskin";

    private static final Identifier SATURATION_KEY = id("saturation");
    private static final Identifier EXHAUSTION_KEY = id("exhaustion");
    private static final Identifier NATURAL_REGENERATION_KEY = id("natural_regeneration");

    private static final float MINIMUM_EXHAUSTION_CHANGE_THRESHOLD = 0.01F;

    private static final Map<ServerPlayer, Float> previousSaturationLevels = new ConcurrentHashMap<>();
    private static final Map<ServerPlayer, Float> previousExhaustionLevels = new ConcurrentHashMap<>();
    private static final Map<ServerPlayer, Boolean> previousNaturalRegeneration = new ConcurrentHashMap<>();

    private static final Map<UUID, Set<String>> subscribedChannels = new ConcurrentHashMap<>();

    @Contract("_ -> new")
    public static Identifier id(String path) {
        return Identifier.tryBuild(PROTOCOL_ID, path);
    }

    @ProtocolHandler.PlayerJoin
    public static void onPlayerLoggedIn(@NotNull ServerPlayer player) {
        resetPlayerData(player);
    }

    @ProtocolHandler.PlayerLeave
    public static void onPlayerLoggedOut(@NotNull ServerPlayer player) {
        subscribedChannels.remove(player.getUUID());
        resetPlayerData(player);
    }

    @ProtocolHandler.MinecraftRegister(onlyNamespace = true)
    public static void onPlayerSubscribed(@NotNull Context context, Identifier id) {
        subscribedChannels.computeIfAbsent(context.profile().id(), k -> ConcurrentHashMap.newKeySet()).add(id.getPath());
    }

    static Set<String> getSubscribedChannels(UUID uuid) {
        return subscribedChannels.get(uuid);
    }

    static void clearSubscribedChannels(UUID uuid) {
        subscribedChannels.remove(uuid);
    }

    @ProtocolHandler.Ticker
    public static void tick() {
        for (UUID uuid : subscribedChannels.keySet()) {
            ServerPlayer player = MinecraftServer.getServer().getPlayerList().getPlayer(uuid);
            if (player == null || player.hasDisconnected()) {
                continue;
            }
            if (TickThread.isTickThreadFor(player)) {
                syncPlayer(player);
            } else {
                player.getBukkitEntity().taskScheduler.schedule(entity -> {
                    if (entity instanceof ServerPlayer serverPlayer) {
                        syncPlayer(serverPlayer);
                    }
                }, null, 1L);
            }
        }
    }

    private static void syncPlayer(@NotNull ServerPlayer player) {
        if (player.hasDisconnected()) {
            return;
        }
        Set<String> channels = subscribedChannels.get(player.getUUID());
        if (channels == null || channels.isEmpty()) {
            return;
        }

        FoodData data = player.getFoodData();
        for (String channel : channels) {
            switch (channel) {
                case "saturation" -> {
                    float saturation = data.getSaturationLevel();
                    Float previousSaturation = previousSaturationLevels.get(player);
                    if (previousSaturation == null || saturation != previousSaturation) {
                        ProtocolUtils.sendBytebufPacket(player, SATURATION_KEY, buf -> buf.writeFloat(saturation));
                        previousSaturationLevels.put(player, saturation);
                    }
                }

                case "exhaustion" -> {
                    float exhaustion = data.exhaustionLevel;
                    Float previousExhaustion = previousExhaustionLevels.get(player);
                    if (previousExhaustion == null || Math.abs(exhaustion - previousExhaustion) >= MINIMUM_EXHAUSTION_CHANGE_THRESHOLD) {
                        ProtocolUtils.sendBytebufPacket(player, EXHAUSTION_KEY, buf -> buf.writeFloat(exhaustion));
                        previousExhaustionLevels.put(player, exhaustion);
                    }
                }

                case "natural_regeneration" -> {
                    boolean regeneration = player.level().getGameRules().get(GameRules.NATURAL_HEALTH_REGENERATION);
                    Boolean previousRegeneration = previousNaturalRegeneration.get(player);
                    if (previousRegeneration == null || regeneration != previousRegeneration) {
                        ProtocolUtils.sendBytebufPacket(player, NATURAL_REGENERATION_KEY, buf -> buf.writeBoolean(regeneration));
                        previousNaturalRegeneration.put(player, regeneration);
                    }
                }
            }
        }
    }

    @ProtocolHandler.ReloadServer
    public static void onServerReload() {
        disableAllPlayer();
    }

    public static void disableAllPlayer() {
        for (ServerPlayer player : MinecraftServer.getServer().getPlayerList().getPlayers()) {
            onPlayerLoggedOut(player);
        }
        subscribedChannels.clear();
        previousExhaustionLevels.clear();
        previousSaturationLevels.clear();
        previousNaturalRegeneration.clear();
    }

    private static void resetPlayerData(@NotNull ServerPlayer player) {
        previousExhaustionLevels.remove(player);
        previousSaturationLevels.remove(player);
        previousNaturalRegeneration.remove(player);
    }

    @Override
    public int tickerInterval(String tickerID) {
        return AppleSkinProtocolConfig.syncTickInterval;
    }

    @Override
    public boolean isActive() {
        return AppleSkinProtocolConfig.enabled;
    }
}
