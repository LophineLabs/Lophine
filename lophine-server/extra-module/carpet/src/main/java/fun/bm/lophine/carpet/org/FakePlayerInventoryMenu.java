// SPDX-License-Identifier: LGPL-3.0-only
package fun.bm.lophine.carpet.org;

import ca.spottedleaf.moonrise.common.util.TickThread;
import carpet.CarpetSettings;
import carpet.fakes.ServerPlayerInterface;
import carpet.helpers.EntityPlayerActionPack;
import carpet.helpers.EntityPlayerActionPack.Action;
import carpet.helpers.EntityPlayerActionPack.ActionType;
import carpet.patches.EntityPlayerMPFake;
import fun.bm.lophine.utils.ServerI18nUtil;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.objects.PlayerSprite;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ArmorSlot;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;
import org.bukkit.Location;
import org.bukkit.craftbukkit.entity.CraftHumanEntity;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.HumanEntity;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.InventoryHolder;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Nearby-only subset of Lophine's former ORG player-inventory menus. */
@ExtendModule(module = "carpet", part = "carpet")
public final class FakePlayerInventoryMenu extends ChestMenu {
    private static final int OFFHAND = 7;
    private static final int STORAGE_START = 18;
    private static final int HOTBAR_START = 45;
    private enum Panel {
        INVENTORY(MenuType.GENERIC_9x6, 6, STORAGE_START),
        EXTRA(MenuType.GENERIC_9x3, 3, 27);

        final MenuType<?> type;
        final int rows;
        final int topSize;
        final int specialSlots;

        Panel(MenuType<?> type, int rows, int specialSlots) {
            this.type = type;
            this.rows = rows;
            this.topSize = rows * 9;
            this.specialSlots = specialSlots;
        }

        int inventorySlot(int raw) {
            if (this == EXTRA) return -1;
            if (raw >= 1 && raw <= 4) return 40 - raw;
            if (raw == OFFHAND) return 40;
            if (raw >= STORAGE_START && raw < HOTBAR_START) return raw - 9;
            if (raw >= HOTBAR_START && raw < this.topSize) return raw - HOTBAR_START;
            return -1;
        }

        boolean isControl(int raw) {
            return raw >= 0 && raw < this.specialSlots && this.inventorySlot(raw) < 0;
        }
    }

    private static final EquipmentSlot[] EQUIPMENT = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND
    };
    private static final Identifier[] ARMOR_ICONS = {
            InventoryMenu.EMPTY_ARMOR_SLOT_HELMET, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
            InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS
    };
    private final ServerPlayer viewer;
    private final EntityPlayerMPFake target;
    private final Panel panel;
    private boolean removed;
    private @Nullable ItemStack unfinishedDrag;

    private FakePlayerInventoryMenu(int id, ServerPlayer viewer, EntityPlayerMPFake target, Panel panel) {
        super(panel.type, id, viewer.getInventory(), new FakeInventory(viewer, target, panel), panel.rows);
        this.viewer = viewer;
        this.target = target;
        this.panel = panel;
        for (int raw = 0; raw < panel.specialSlots; raw++) {
            Slot previous = this.getSlot(raw);
            Slot replacement = this.topSlot(previous);
            replacement.index = previous.index;
            this.slots.set(raw, replacement);
        }
    }

    private Slot topSlot(Slot previous) {
        int raw = previous.getContainerSlot();
        if (this.panel.isControl(raw)) {
            return new Slot(previous.container, raw, previous.x, previous.y) {
                @Override
                public boolean mayPlace(ItemStack stack) { return false; }

                @Override
                public boolean mayPickup(Player player) { return false; }

                @Override
                public void set(ItemStack stack) {}
            };
        }
        if (raw == OFFHAND) {
            return new Slot(previous.container, raw, previous.x, previous.y) {
                @Override
                public Identifier getNoItemIcon() { return InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD; }
            };
        }
        return new ArmorSlot(previous.container, this.target, EQUIPMENT[raw - 1], raw,
                previous.x, previous.y, ARMOR_ICONS[raw - 1]) {
            @Override
            public void setByPlayer(ItemStack stack, ItemStack previousStack) {
                // onEquipItem can run plugins; notify only after native transfer and cursor accounting.
                this.set(stack);
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return valid() && super.mayPlace(stack);
            }

            @Override
            public boolean isActive() {
                return valid() && super.isActive();
            }
        };
    }

    public static boolean open(ServerPlayer viewer, EntityPlayerMPFake target) {
        if (!canAccess(viewer, target) || !viewer.getMainHandItem().isEmpty()) {
            return false;
        }
        Panel panel = viewer.isShiftKeyDown() ? Panel.EXTRA : Panel.INVENTORY;
        Component title = panel == Panel.EXTRA
                ? localized("carpet-org-addition.menu.extra.title", "%s's extra control panel", target.getDisplayName())
                : Component.object(new PlayerSprite(ResolvableProfile.createResolved(target.getGameProfile()), true))
                        .withStyle(ChatFormatting.WHITE).append(" ").append(target.getDisplayName());
        boolean opened = viewer.openMenu(new SimpleMenuProvider(
                (id, inventory, player) -> new FakePlayerInventoryMenu(id, viewer, target, panel), title)).isPresent();
        if (viewer.containerMenu instanceof FakePlayerInventoryMenu menu) {
            menu.closeIfInvalid();
        }
        return opened;
    }

    private static boolean canAccess(ServerPlayer viewer, EntityPlayerMPFake target) {
        return CarpetSettings.openFakePlayerInventory
                && TickThread.isTickThreadFor(viewer) && TickThread.isTickThreadFor(target)
                && !viewer.isRemoved() && !target.isRemoved()
                && !viewer.isDeadOrDying() && !target.isDeadOrDying()
                && viewer.level() == target.level() && viewer.distanceToSqr(target) <= 64.0
                && viewer.connection != null && viewer.connection.connection.isConnected()
                && target.connection != null && target.connection.connection.isConnected();
    }

    private static MutableComponent localized(String key, String fallback, Object... args) {
        return Component.translatableWithFallback(key, ServerI18nUtil.getLocalizedTextOrDefault(key, fallback), args);
    }

    private boolean valid() {
        return !this.removed && canAccess(this.viewer, this.target);
    }

    private void closeIfInvalid() {
        if (!this.valid() && TickThread.isTickThreadFor(this.viewer) && this.viewer.containerMenu == this) {
            this.viewer.closeContainer(InventoryCloseEvent.Reason.CANT_USE);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return player == this.viewer && this.valid();
    }

    @Override
    public void broadcastChanges() {
        if (this.valid()) {
            super.broadcastChanges();
        } else {
            this.closeIfInvalid();
        }
    }

    @Override
    public void broadcastFullState() {
        if (this.valid()) {
            super.broadcastFullState();
        } else {
            this.closeIfInvalid();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int raw) {
        if (player != this.viewer || !this.mayContinueDrag()) {
            this.closeIfInvalid();
            return ItemStack.EMPTY;
        }
        if (this.panel == Panel.EXTRA || raw < 0 || raw >= this.slots.size() || this.panel.isControl(raw)) return ItemStack.EMPTY;
        Slot source = this.getSlot(raw);
        ItemStack stack = source.getItem();
        if (stack.isEmpty() || !source.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack before = stack.copy();
        if (raw < this.panel.topSize) {
            this.moveItemStackTo(stack, this.panel.topSize, this.slots.size(), true);
        } else {
            int equipment = this.emptyEquipmentSlot(stack);
            if (equipment >= 0) this.moveItemStackTo(stack, equipment, equipment + 1, false);
            // The native merge pass skips mayPlace; virtual icons must never be in its range.
            if (!stack.isEmpty()) this.moveItemStackTo(stack, STORAGE_START, this.panel.topSize, false);
        }
        if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) source.setByPlayer(ItemStack.EMPTY, before);
        else source.setChanged();
        source.onTake(player, stack);
        return before;
    }

    private int emptyEquipmentSlot(ItemStack stack) {
        for (int raw = 1; raw <= 4; raw++) {
            Slot armor = this.getSlot(raw);
            if (!armor.hasItem() && armor.mayPlace(stack)) return raw;
        }
        boolean offhandItem = stack.is(Items.SHIELD) || stack.has(DataComponents.FOOD) || stack.has(DataComponents.DEATH_PROTECTION);
        return offhandItem && !this.getSlot(OFFHAND).hasItem() ? OFFHAND : -1;
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return !this.panel.isControl(slot.index) && super.canDragTo(slot);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot slot) {
        return !this.panel.isControl(slot.index) && super.canTakeItemForPickAll(carried, slot);
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (player != this.viewer || !this.mayContinueDrag()) {
            this.closeIfInvalid();
            return;
        }
        if (this.panel.isControl(slot) && input != ContainerInput.QUICK_CRAFT) {
            if (this.quickcraftStatus != 0) {
                this.resetQuickCraft();
            } else if (input == ContainerInput.PICKUP && (button == 0 || button == 1) && this.getCarried().isEmpty()) {
                if (this.panel == Panel.EXTRA) {
                    this.pressExtra(slot);
                } else {
                    this.press(slot, button == 1);
                    this.closeIfInvalid();
                }
            }
            return;
        }
        ItemStack[] before = this.panel == Panel.INVENTORY ? this.copyEquipment() : null;
        try {
            super.clicked(slot, button, input, player);
        } finally {
            this.unfinishedDrag = null;
            if (this.removed) {
                // Native drag cancellation can restore a cursor onto an already closed menu.
                this.setCarried(ItemStack.EMPTY);
            } else if (before != null && this.mayContinueDrag()) {
                ItemStack[] after = this.copyEquipment();
                for (int i = 0; i < EQUIPMENT.length; i++) {
                    if (!this.mayContinueDrag()) break;
                    if (!ItemStack.matches(before[i], after[i])) {
                        this.target.onEquipItem(EQUIPMENT[i], before[i], after[i]);
                    }
                }
            }
            this.closeIfInvalid();
        }
    }

    private ItemStack[] copyEquipment() {
        ItemStack[] stacks = new ItemStack[EQUIPMENT.length];
        for (int i = 0; i < stacks.length; i++) stacks[i] = this.target.getItemBySlot(EQUIPMENT[i]).copy();
        return stacks;
    }

    private void press(int raw, boolean right) {
        EntityPlayerActionPack pack = ((ServerPlayerInterface) this.target).getActionPack();
        switch (raw) {
            case 0 -> {
                if (right) this.sortStorage();
                else pack.stopAll();
            }
            case 5 -> {
                Action attack = pack.getAction(ActionType.ATTACK);
                pack.start(ActionType.ATTACK, attack != null && attack.interval == 12 ? null : Action.interval(12));
            }
            case 6, 8 -> {
                ActionType type = raw == 6 ? ActionType.ATTACK : ActionType.USE;
                if (right) {
                    pack.executeOnce(type);
                } else {
                    Action action = pack.getAction(type);
                    pack.start(type, action != null && action.isContinuous() ? null : Action.continuous());
                }
            }
            default -> {
                if (right && raw == 9) pack.setSneaking(!this.target.isShiftKeyDown());
                else if (right && raw == 10) this.target.closeContainer();
                else pack.setSlot(raw - 8);
            }
        }
    }

    private void pressExtra(int raw) {
        switch (raw) {
            case 0 -> ((ServerPlayerInterface) this.target).getActionPack().setSneaking(!this.target.isShiftKeyDown());
            case 1 -> {
                var pack = ((ServerPlayerInterface) this.target).getActionPack();
                Action jump = pack.getAction(ActionType.JUMP);
                pack.start(ActionType.JUMP, jump != null && jump.isContinuous() ? null : Action.continuous());
            }
            case 26 -> {
                // The close listener may replace this menu or revoke access to the target.
                new InventoryCloseEvent(this.getBukkitView(), InventoryCloseEvent.Reason.PLAYER).callEvent();
                if (TickThread.isTickThreadFor(this.viewer) && this.viewer.containerMenu == this) {
                    this.viewer.connection.send(new ClientboundContainerClosePacket(this.containerId));
                    // Refunding a full inventory can fire a drop listener that opens another menu.
                    this.removed(this.viewer);
                    if (TickThread.isTickThreadFor(this.viewer) && this.viewer.containerMenu == this) {
                        this.transferTo(this.viewer.inventoryMenu, this.viewer.getBukkitEntity());
                        this.viewer.doCloseContainer();
                    }
                }
                if (canAccess(this.viewer, this.target)) this.target.kill(Component.literal("Killed"));
            }
        }
    }

    private void sortStorage() {
        var inventory = this.target.getInventory();
        List<Integer> slots = new ArrayList<>();
        List<ItemStack> stacks = new ArrayList<>();
        for (int raw = STORAGE_START; raw < this.panel.topSize; raw++) {
            int slot = this.panel.inventorySlot(raw);
            ItemStack stack = inventory.getItem(slot);
            if (slot == inventory.getSelectedSlot() || stack.getCount() > stack.getMaxStackSize()) continue;
            slots.add(slot);
            stacks.add(stack.copy());
        }
        stacks.sort(Comparator.comparing(ItemStack::isEmpty).thenComparing(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem())));
        for (int i = 0; i < slots.size(); i++) inventory.setItem(slots.get(i), stacks.get(i));
        inventory.setChanged();
    }

    public void beginDragEvent(org.bukkit.inventory.ItemStack oldCursor) {
        this.unfinishedDrag = CraftItemStack.asNMSCopy(oldCursor);
    }

    public boolean mayContinueDrag() {
        return this.valid() && this.viewer.containerMenu == this;
    }

    @Override
    public void removed(Player player) {
        if (this.removed) {
            return;
        }
        this.removed = true;
        ((FakeInventory) this.getContainer()).closed = true;
        if (this.unfinishedDrag != null) {
            // A close during the callback aborts distribution; refund before Folia detaches the viewer.
            this.setCarried(this.unfinishedDrag);
        }
        super.removed(player);
    }

    private static final class FakeInventory implements Container {
        private final ServerPlayer viewer;
        private final EntityPlayerMPFake target;
        private final Panel panel;
        private final List<HumanEntity> viewers = new ArrayList<>();
        // Templates are private to this menu. Every inventory read exposes a fresh stack.
        private final ItemStack[][] icons;
        private boolean closed;
        private int maxStack = MAX_STACK;

        private FakeInventory(ServerPlayer viewer, EntityPlayerMPFake target, Panel panel) {
            this.viewer = viewer;
            this.target = target;
            this.panel = panel;
            this.icons = new ItemStack[panel.specialSlots][2];
        }

        private boolean accessible() {
            return !this.closed && canAccess(this.viewer, this.target);
        }

        private ItemStack controlIcon(int raw) {
            if (this.panel == Panel.EXTRA) {
                boolean active = switch (raw) {
                    case 0 -> this.target.isShiftKeyDown();
                    case 1 -> {
                        Action jump = ((ServerPlayerInterface) this.target).getActionPack().getAction(ActionType.JUMP);
                        yield jump != null && jump.isContinuous();
                    }
                    default -> false;
                };
                int template = raw >= 2 && raw < 26 ? 2 : raw;
                int state = active ? 1 : 0;
                if (this.icons[template][state] == null) this.icons[template][state] = createExtraIcon(template, active);
                return this.icons[template][state].copy();
            }
            boolean active;
            if (raw >= 9) {
                active = this.target.getInventory().getSelectedSlot() == raw - 9;
            } else {
                var pack = ((ServerPlayerInterface) this.target).getActionPack();
                Action action = pack.getAction(raw == 8 ? ActionType.USE : ActionType.ATTACK);
                active = switch (raw) {
                    case 5 -> action != null && action.interval == 12;
                    case 6, 8 -> action != null && action.isContinuous();
                    default -> false;
                };
            }
            int state = active ? 1 : 0;
            if (this.icons[raw][state] == null) this.icons[raw][state] = createIcon(raw, active);
            return this.icons[raw][state].copy();
        }

        private static MutableComponent label(String suffix, String fallback, Object... args) {
            return localized("carpet-org-addition.button." + suffix, fallback, args);
        }

        private static ItemStack createExtraIcon(int raw, boolean active) {
            ItemStack icon = new ItemStack(raw == 2 ? Items.STAINED_GLASS_PANE.red() : active ? Items.BARRIER : Items.STRUCTURE_VOID);
            MutableComponent name = switch (raw) {
                case 0 -> label("action.sneak", "Sneak");
                case 1 -> label("action.jump.continuous", "Continuous jump");
                case 26 -> label("action.quit", "Quit");
                default -> label("none", "No function at this time");
            };
            icon.set(DataComponents.CUSTOM_NAME, name.withStyle(style -> style.withItalic(false).withBold(true).withColor(ChatFormatting.WHITE)));
            if (raw == 0 || raw == 1) {
                Component state = (active ? label("on", "On") : label("off", "Off"))
                        .withStyle(ChatFormatting.BOLD, active ? ChatFormatting.GREEN : ChatFormatting.RED);
                icon.set(DataComponents.LORE, new ItemLore(List.of(label("state", "State: %s", state))));
            }
            return icon;
        }

        private static ItemStack createIcon(int raw, boolean active) {
            ItemStack icon = new ItemStack(Items.APPLE, raw >= 9 ? raw - 8 : 1);
            icon.set(DataComponents.ITEM_MODEL, BuiltInRegistries.ITEM.getKey(active ? Items.BARRIER : Items.STRUCTURE_VOID));
            Component state = (active ? label("on", "On") : label("off", "Off"))
                    .withStyle(ChatFormatting.BOLD, active ? ChatFormatting.GREEN : ChatFormatting.RED);
            MutableComponent name = switch (raw) {
                case 0 -> label("action.stop.left", "Stop all actions");
                case 5 -> label("action.attack.interval", "Attack every %s ticks: %s", 12, state);
                case 6 -> label("action.attack.continuous", "Continuous attack: %s", state);
                case 8 -> label("action.use.continuous", "Continuous use: %s", state);
                default -> label("hotbar", "Hotbar slot %s", raw - 8);
            };
            icon.set(DataComponents.CUSTOM_NAME, name.withStyle(style -> style.withItalic(false).withBold(true).withColor(ChatFormatting.WHITE)));
            List<Component> lore = new ArrayList<>(2);
            if (raw != 0) lore.add(label("state", "State: %s", state));
            MutableComponent hint = switch (raw) {
                case 0 -> label("action.stop.right", "Right-click to sort inventory");
                case 6 -> label("action.attack.continuous.right", "Right-click to attack once");
                case 8 -> label("action.use.continuous.right", "Right-click to use once");
                case 9 -> label("hotbar.right.1", "Right-click to toggle sneaking");
                case 10 -> label("hotbar.right.2", "Right-click to close the fake player's current screen");
                default -> null;
            };
            if (hint != null) lore.add(hint.withStyle(ChatFormatting.GRAY));
            icon.set(DataComponents.LORE, new ItemLore(List.copyOf(lore)));
            return icon;
        }

        @Override
        public int getContainerSize() {
            return this.panel.topSize;
        }

        @Override
        public boolean isEmpty() {
            for (int slot = 0; slot < this.panel.topSize; slot++) {
                if (!this.panel.isControl(slot) && !this.getItem(slot).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            if (slot < 0 || slot >= this.panel.topSize || !this.accessible()) return ItemStack.EMPTY;
            return this.panel.isControl(slot) ? this.controlIcon(slot) : this.target.getInventory().getItem(this.panel.inventorySlot(slot));
        }

        @Override
        public ItemStack removeItem(int slot, int count) {
            int mapped = this.panel.inventorySlot(slot);
            return mapped >= 0 && this.accessible() ? this.target.getInventory().removeItem(mapped, count) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            int mapped = this.panel.inventorySlot(slot);
            return mapped >= 0 && this.accessible() ? this.target.getInventory().removeItemNoUpdate(mapped) : ItemStack.EMPTY;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            int mapped = this.panel.inventorySlot(slot);
            if (mapped >= 0 && this.accessible()) {
                this.target.getInventory().setItem(mapped, stack);
            }
        }

        @Override
        public void setChanged() {
            if (this.panel == Panel.INVENTORY && this.accessible()) {
                this.target.getInventory().setChanged();
            }
        }

        @Override
        public boolean stillValid(Player player) {
            return player == this.viewer && this.accessible();
        }

        @Override
        public void clearContent() {
            if (this.panel == Panel.EXTRA) return;
            for (int raw = 0; raw < this.panel.topSize; raw++) {
                this.setItem(raw, ItemStack.EMPTY);
            }
        }

        @Override
        public List<ItemStack> getContents() {
            List<ItemStack> contents = new ArrayList<>(this.panel.topSize);
            for (int slot = 0; slot < this.panel.topSize; slot++) {
                contents.add(this.getItem(slot));
            }
            return contents;
        }

        @Override
        public void onOpen(CraftHumanEntity player) {
            this.viewers.add(player);
        }

        @Override
        public void onClose(CraftHumanEntity player) {
            this.viewers.remove(player);
        }

        @Override
        public List<HumanEntity> getViewers() {
            return this.viewers;
        }

        @Override
        public @Nullable InventoryHolder getOwner() {
            return this.accessible() ? this.target.getBukkitEntity() : null;
        }

        @Override
        public @Nullable Location getLocation() {
            return this.accessible() ? this.target.getBukkitEntity().getLocation() : null;
        }

        @Override
        public int getMaxStackSize() {
            return this.maxStack;
        }

        @Override
        public void setMaxStackSize(int size) {
            this.maxStack = size;
        }
    }
}
