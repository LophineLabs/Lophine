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

package org.leavesmc.leaves.protocol.servux.litematics.utils;

import com.google.common.collect.ImmutableList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import org.leavesmc.leaves.util.TagFactory;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

public class EntityUtils {

    @Nullable
    private static Entity createEntityFromNBTSingle(CompoundTag nbt, Level world) {
        try {
            Optional<Entity> optional = EntityType.create(TagFactory.input(nbt), world, new EntitySpawnRequest(EntitySpawnReason.LOAD, false));

            if (optional.isPresent()) {
                Entity entity = optional.get();
                entity.setUUID(UUID.randomUUID());
                return entity;
            }
        } catch (Exception ignore) {
        }

        return null;
    }

    /**
     * Note: This does NOT spawn any of the entities in the world!
     *
     * @param nbt   ()
     * @param world ()
     * @return ()
     */
    @Nullable
    public static Entity createEntityAndPassengersFromNBT(CompoundTag nbt, Level world) {
        Entity entity = createEntityFromNBTSingle(nbt, world);

        if (entity == null) {
            return null;
        }
        if (nbt.contains("Passengers")) {
            ListTag tagList = nbt.getListOrEmpty("Passengers");

            for (int i = 0; i < tagList.size(); ++i) {
                Entity passenger = createEntityAndPassengersFromNBT(tagList.getCompoundOrEmpty(i), world);

                if (passenger != null) {
                    passenger.startRiding(entity, true, true);
                }
            }
        }

        return entity;
    }

    public static void spawnEntityAndPassengersInWorld(Entity entity, Level world) {
        if (world instanceof net.minecraft.server.level.ServerLevel serverWorld) {
            java.util.concurrent.CompletableFuture<Void> nativeResult =
                    fun.bm.lophine.bridge.ScarpetBridge.spawnEntityAndPassengersNativeAsync(entity, serverWorld);
            if (nativeResult != null) {
                return;
            }
        }
        spawnTreeSync(entity, world);
    }

    /**
     * Delegates to the carpet module's region-threaded native spawn when the module is present; otherwise
     * spawns synchronously on the calling (owning region) thread and returns an already-complete future.
     */
    public static java.util.concurrent.CompletableFuture<Void> carpetSpawnEntityAndPassengersNativeAsync(Entity entity, net.minecraft.server.level.ServerLevel originalWorld) {
        java.util.concurrent.CompletableFuture<Void> nativeResult =
                fun.bm.lophine.bridge.ScarpetBridge.spawnEntityAndPassengersNativeAsync(entity, originalWorld);
        if (nativeResult != null) {
            return nativeResult;
        }
        try {
            spawnTreeSync(entity, originalWorld);
            return java.util.concurrent.CompletableFuture.completedFuture(null);
        } catch (Throwable failure) {
            return java.util.concurrent.CompletableFuture.failedFuture(failure);
        }
    }

    private static void spawnTreeSync(Entity entity, Level world) {
        ImmutableList<Entity> passengers = entity.passengers;
        if (world.addFreshEntity(entity) && !passengers.isEmpty()) {
            for (Entity passenger : passengers) {
                passenger.snapTo(
                        entity.getX(),
                        entity.getY() + entity.getPassengerRidingPosition(passenger).y(),
                        entity.getZ(),
                        passenger.getYRot(), passenger.getXRot()
                );
                setEntityRotations(passenger, passenger.getYRot(), passenger.getXRot());
                spawnTreeSync(passenger, world);
            }
        }
    }

    public static void setEntityRotations(Entity entity, float yaw, float pitch) {
        entity.setYRot(yaw);
        entity.yRotO = yaw;

        entity.setXRot(pitch);
        entity.xRotO = pitch;

        if (entity instanceof LivingEntity livingBase) {
            livingBase.yHeadRot = yaw;
            livingBase.yBodyRot = yaw;
            livingBase.yHeadRotO = yaw;
            livingBase.yBodyRotO = yaw;
        }
    }
}
