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

package org.leavesmc.leaves.bot.agent.actions;

import ca.spottedleaf.moonrise.common.util.TickThread;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.FinePositionResolver;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Entity;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.leavesmc.leaves.bot.ServerBot;
import org.leavesmc.leaves.command.CommandContext;
import org.leavesmc.leaves.entity.bot.actions.CraftBotAction;
import org.leavesmc.leaves.entity.bot.actions.CraftLookAction;

public class ServerLookAction extends AbstractBotAction<ServerLookAction> {

    private Vector pos = new Vector();
    private @Nullable Target target;

    // A late sample belongs to this selection only. The target's region never touches the bot.
    private static final class Target {
        final ServerPlayer player;
        volatile @Nullable Vec3 position;
        volatile boolean retired;
        volatile boolean pending;

        Target(ServerPlayer player) {
            this.player = player;
        }

        void sample() {
            if (retired || pending) return;
            if (TickThread.isTickThreadFor(player)) {
                capture(player);
                return;
            }
            pending = true;
            if (!player.getBukkitEntity().taskScheduler.schedule(this::capture, ignored -> retire(), 1L)) retire();
        }

        private void capture(net.minecraft.world.entity.Entity current) {
            if (current != player || player.isRemoved() || player.hasDisconnected()) {
                retire();
                return;
            }
            position = player.position();
            pending = false;
        }

        private void retire() {
            retired = true;
            pending = false;
        }
    }

    public ServerLookAction() {
        super("look");
        this.addArgument("player", ArgumentTypes.player()).setOptional(true);
        this.fork(1);
        this.addArgument("location", ArgumentTypes.finePosition());
    }

    @Override
    public void loadCommand(@NotNull CommandContext context) throws CommandSyntaxException {
        PlayerSelectorArgumentResolver playerSelectorResolver = context.getArgumentOrDefault("player", PlayerSelectorArgumentResolver.class, null);
        FinePositionResolver positionResolver = context.getArgumentOrDefault("location", FinePositionResolver.class, null);
        CommandSourceStack source = context.getSource();
        if (playerSelectorResolver == null && positionResolver == null) {
            CommandSender sender = context.getSender();
            if (sender instanceof Entity entity) {
                this.setPos(entity.getLocation().toVector());
            } else {
                throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().create();
            }
        } else if (playerSelectorResolver != null) {
            CraftPlayer player = (CraftPlayer) playerSelectorResolver.resolve(source).getFirst();
            this.setTarget(player.getHandle());
        } else {
            this.setPos(positionResolver.resolve(source).toVector());
        }
    }

    @Override
    @NotNull
    public CompoundTag save(@NotNull CompoundTag nbt) {
        super.save(nbt);
        Target target = this.target;
        Vec3 point = target == null ? null : target.position;
        if (target != null && !target.retired && TickThread.isTickThreadFor(target.player))
            point = target.player.position();
        nbt.putDouble("x", point == null ? this.pos.getX() : point.x);
        nbt.putDouble("y", point == null ? this.pos.getY() : point.y);
        nbt.putDouble("z", point == null ? this.pos.getZ() : point.z);
        return nbt;
    }

    @Override
    public void load(@NotNull CompoundTag nbt) {
        super.load(nbt);
        this.setPos(new Vector(
                nbt.getDouble("x").orElse(0.0),
                nbt.getDouble("y").orElse(0.0),
                nbt.getDouble("z").orElse(0.0)
        ));
    }

    public void setPos(Vector pos) {
        this.pos = pos;
    }

    public Vector getPos() {
        return this.pos;
    }

    public void setTarget(@Nullable ServerPlayer player) {
        this.target = player == null ? null : new Target(player);
    }

    public @Nullable ServerPlayer getTarget() {
        Target target = this.target;
        return target == null || target.retired ? null : target.player;
    }

    @Override
    public void tryTick(ServerBot bot) {
        Target target = this.target;
        if (target != null && !this.isCancelled() && this.getDoNumberRemaining() != 0 && this.getTickToNext() <= 0) {
            target.sample();
            // Wait for the first remote position before firing a plugin event or consuming an action.
            if (target.position == null && !target.retired) return;
        }
        super.tryTick(bot);
    }

    @Override
    public boolean doTick(@NotNull ServerBot bot) {
        Target target = this.target;
        Vec3 point = target == null ? null : target.position;
        if (target != null && !target.retired) {
            if (TickThread.isTickThreadFor(target.player)) point = target.player.position();
            else if (point == null) {
                target.sample();
                return false;
            }
        }
        // Vector.subtract mutates its receiver. Never change a configured position on each tick.
        Vector aim = point == null ? pos.clone() : new Vector(point.x, point.y, point.z);
        bot.look(aim.subtract(bot.getLocation().toVector()), false);
        return true;
    }

    @Override
    public CraftBotAction<?, ServerLookAction> asCraft() {
        return new CraftLookAction(this);
    }
}