package fun.bm.carpet.lophine.fakeplayer.mixin;

import fun.bm.carpet.lophine.fakeplayer.FakePlayerAdmission;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = PlayerList.class, remap = false)
abstract class PlayerListMixin implements FakePlayerAdmission {
    @Shadow
    @Final
    private Object connectionsStateLock;
    @Shadow
    @Final
    private Map<String, Connection> connectionByName;
    @Shadow
    @Final
    private Map<UUID, Connection> connectionById;

    @Shadow
    public abstract ServerPlayer getPlayer(UUID uuid);

    @Shadow
    public abstract ServerPlayer getPlayerByName(String name);

    @Shadow
    public abstract boolean pushPendingJoin(String name, UUID uuid, Connection connection);

    @Override
    public boolean carpet$reserveSyntheticLogin(String name, UUID id, Connection connection) {
        String normalizedName = name.toLowerCase(Locale.ROOT);
        synchronized (this.connectionsStateLock) {
            // The native conflict path disconnects incumbents. Decline under the same lock
            // before calling it, including logins that have not reached the world yet.
            if (this.connectionByName.containsKey(normalizedName) || this.connectionById.containsKey(id)
                    || this.getPlayerByName(normalizedName) != null || this.getPlayer(id) != null) {
                return false;
            }
            return this.pushPendingJoin(normalizedName, id, connection);
        }
    }
}
