package fun.bm.lophine.carpet.scarpet;

import carpet.fakes.AbstractContainerMenuInterface;
import carpet.script.value.ScreenValue;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.List;

@ExtendModule(module = "carpet", part = "scarpet")
@Mixin(value = AbstractContainerMenu.class, remap = false)
public abstract class AbstractContainerMenuMixin implements AbstractContainerMenuInterface {
    @Shadow
    @Final
    private List<ContainerListener> containerListeners;
    @Shadow
    public List<DataSlot> dataSlots;

    @Override
    public List<ScreenValue.ScarpetScreenHandlerListener> carpetScreenListeners() {
        return this.containerListeners.stream()
                .filter(ScreenValue.ScarpetScreenHandlerListener.class::isInstance)
                .map(ScreenValue.ScarpetScreenHandlerListener.class::cast).toList();
    }

    @Override
    public boolean callButtonClickListener(int button, Player player) {
        throw new UnsupportedOperationException("Scarpet menu decisions require the interpreter continuation runtime");
    }

    @Override
    public boolean callSelectRecipeListener(ServerPlayer player, RecipeHolder<?> recipe, boolean all) {
        throw new UnsupportedOperationException("Scarpet menu decisions require the interpreter continuation runtime");
    }

    @Override
    public DataSlot getDataSlot(int index) {
        return this.dataSlots.get(index);
    }
}
