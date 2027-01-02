package carpet.script.value;

import ca.spottedleaf.moonrise.common.util.TickThread;
import carpet.script.CarpetScriptHost;
import carpet.script.CarpetScriptServer;
import carpet.script.Context;
import carpet.script.exception.*;
import carpet.script.external.ScarpetRuntime;
import carpet.script.external.Vanilla;
import carpet.script.utils.ScreenActions;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jspecify.annotations.Nullable;

import java.util.*;

import static net.minecraft.world.inventory.MenuType.*;

public class ScreenValue extends Value {
    // Value.reboundedTo and deepcopy clone handles. Keep one lifecycle for all aliases.
    private final ScreenValue reference = this;
    private final AbstractContainerMenu screenHandler;
    private final ScreenHandlerInventory inventory;
    private final @Nullable Component name;
    private final String typestring;
    private final CarpetScriptHost host;
    private final ServerPlayer player;
    private final CarpetScriptServer scriptServer;
    private final long generation;
    private final boolean owned;
    private volatile boolean closed;
    private volatile @Nullable FunctionValue callback;
    private @Nullable ScarpetScreenHandlerListener listener;
    private volatile boolean inCallback;

    public static Map<String, ScarpetScreenHandlerFactory> screenHandlerFactories;

    static {
        screenHandlerFactories = new HashMap<>();
        screenHandlerFactories.put("anvil", AnvilMenu::new);
        screenHandlerFactories.put("beacon", BeaconMenu::new);
        screenHandlerFactories.put("blast_furnace", BlastFurnaceMenu::new);
        screenHandlerFactories.put("brewing_stand", (syncId, playerInventory) -> new BrewingStandMenu(syncId, playerInventory, new SimpleContainer(5), new SimpleContainerData(2)));
        screenHandlerFactories.put("cartography_table", CartographyTableMenu::new);
        screenHandlerFactories.put("crafting", CraftingMenu::new);
        screenHandlerFactories.put("enchantment", EnchantmentMenu::new);
        screenHandlerFactories.put("furnace", FurnaceMenu::new);
        screenHandlerFactories.put("generic_3x3", (syncId, playerInventory) -> new ChestMenu(GENERIC_3x3, syncId, playerInventory, new SimpleContainer(9), 1));
        screenHandlerFactories.put("generic_9x1", (syncId, playerInventory) -> new ChestMenu(GENERIC_9x1, syncId, playerInventory, new SimpleContainer(9), 1));
        screenHandlerFactories.put("generic_9x2", (syncId, playerInventory) -> new ChestMenu(GENERIC_9x2, syncId, playerInventory, new SimpleContainer(9 * 2), 2));
        screenHandlerFactories.put("generic_9x3", (syncId, playerInventory) -> new ChestMenu(GENERIC_9x3, syncId, playerInventory, new SimpleContainer(9 * 3), 3));
        screenHandlerFactories.put("generic_9x4", (syncId, playerInventory) -> new ChestMenu(GENERIC_9x4, syncId, playerInventory, new SimpleContainer(9 * 4), 4));
        screenHandlerFactories.put("generic_9x5", (syncId, playerInventory) -> new ChestMenu(GENERIC_9x5, syncId, playerInventory, new SimpleContainer(9 * 5), 5));
        screenHandlerFactories.put("generic_9x6", (syncId, playerInventory) -> new ChestMenu(GENERIC_9x6, syncId, playerInventory, new SimpleContainer(9 * 6), 6));
        screenHandlerFactories.put("grindstone", GrindstoneMenu::new);
        screenHandlerFactories.put("hopper", HopperMenu::new);
        screenHandlerFactories.put("lectern", (syncId, playerInventory) -> new LecternMenu(syncId, new SimpleContainer(1), new SimpleContainerData(1), playerInventory));
        screenHandlerFactories.put("loom", LoomMenu::new);
        screenHandlerFactories.put("merchant", MerchantMenu::new);
        screenHandlerFactories.put("shulker_box", (syncId, playerInventory) -> new ShulkerBoxMenu(syncId, playerInventory, new SimpleContainer(9 * 3)));
        screenHandlerFactories.put("smithing", SmithingMenu::new);
        screenHandlerFactories.put("smoker", SmokerMenu::new);
        screenHandlerFactories.put("stonecutter", StonecutterMenu::new);
    }


    protected interface ScarpetScreenHandlerFactory {
        AbstractContainerMenu create(int syncId, Inventory playerInventory);
    }

    public ScreenValue(ServerPlayer player, String type, Component name, @Nullable FunctionValue callback, Context c) {
        this(player, type.toLowerCase(Locale.ROOT), name, openScreen(player, type, name, callback), c, true);
        setCallback(callback);
    }

    private ScreenValue(ServerPlayer player, String type, @Nullable Component name, AbstractContainerMenu menu, Context c, boolean owned) {
        this.player = player;
        this.typestring = type;
        this.name = name;
        this.screenHandler = menu;
        this.inventory = new ScreenHandlerInventory(menu);
        this.host = (CarpetScriptHost) c.host;
        this.scriptServer = (CarpetScriptServer) c.host.scriptServer();
        this.generation = player.carpetMenuGeneration;
        this.owned = owned;
    }

    public static ScreenValue current(ServerPlayer player, Context c) {
        TickThread.ensureTickThread(player, "Read the active Scarpet menu");
        AbstractContainerMenu menu = player.containerMenu;
        String type;
        if (menu instanceof InventoryMenu) type = "inventory";
        else if (menu instanceof HorseInventoryMenu) type = "horse";
        else if (menu instanceof NautilusInventoryMenu) type = "nautilus";
        else {
            var id = menu.menuType == null ? null : BuiltInRegistries.MENU.getKey(menu.menuType);
            type = id == null ? "unknown" : ValueConversions.of(id).getString();
        }
        return new ScreenValue(player, type, null, menu, c, false);
    }

    private static AbstractContainerMenu openScreen(ServerPlayer player, String type, Component name, @Nullable FunctionValue callback) {
        TickThread.ensureTickThread(player, "Open a Scarpet menu");
        if (callback != null) callback.checkArgs(4);
        ScarpetScreenHandlerFactory factory = screenHandlerFactories.get(type.toLowerCase(Locale.ROOT));
        if (factory == null) throw new ThrowStatement(type, Throwables.UNKNOWN_SCREEN);
        if (player.carpetClosingMenu)
            throw new InternalExpressionException("Cannot open a screen during a close callback; schedule it instead");
        MenuProvider provider = new SimpleMenuProvider((id, inventory, owner) -> factory.create(id, inventory), name);
        OptionalInt id = player.openMenu(provider);
        if (id.isEmpty() || player.containerMenu.containerId != id.getAsInt())
            throw new InternalExpressionException("Unable to open screen for player " + player.getScoreboardName());
        return player.containerMenu;
    }

    public boolean close() {
        if (reference != this) return reference.close();
        if (closed) return false;
        if (!TickThread.isTickThreadFor(player)) return ScarpetRuntime.atEntity(player, this::close);
        if (!isOpen()) return false;
        player.closeContainer();
        invalidate();
        return true;
    }

    public boolean isOpen() {
        if (reference != this) return reference.isOpen();
        if (closed) return false;
        if (!TickThread.isTickThreadFor(player)) {
            try {
                return ScarpetRuntime.atEntity(player, this::isOpen);
            } catch (InternalExpressionException retired) {
                if (!ScarpetRuntime.retiredOperation(retired)) throw retired;
                closed = true;
                host.untrackScreen(this);
                return false;
            }
        }
        if (isCurrentMenu()) return true;
        invalidate();
        return false;
    }

    private boolean isCurrentMenu() {
        return !player.isRemoved() && !player.hasDisconnected() && player.containerMenu == screenHandler
                && player.carpetMenuGeneration == generation && !player.carpetClosingMenu;
    }

    private void invalidate() {
        closed = true;
        if (listener != null) {
            screenHandler.removeSlotListener(listener);
            listener = null;
        }
        host.untrackScreen(this);
    }

    public void onHostClosed() {
        if (reference != this) {
            reference.onHostClosed();
            return;
        }
        callback = null;
        if (closed) return;
        var cleanup = ScarpetRuntime.atEntityFuture(player, () -> {
            try {
                if (owned) close();
            } finally {
                invalidate();
            }
            return null;
        }).exceptionally(failure -> {
            closed = true;
            host.untrackScreen(this);
            if (!ScarpetRuntime.retiredOperation(failure)) {
                CarpetScriptServer.LOG.warn("Could not release a Scarpet screen for {}", player.getUUID(), failure);
            }
            return null;
        });
        carpet.script.external.ScarpetNativeWork.record(cleanup);
        if (!TickThread.isTickThread()) ScarpetRuntime.await(cleanup);
    }

    public void setCallback(@Nullable FunctionValue function) {
        if (reference != this) {
            reference.setCallback(function);
            return;
        }
        TickThread.ensureTickThread(player, "Update a Scarpet menu callback");
        if (function != null) {
            function.checkArgs(4);
            requireOpen();
        }
        host.clearScreenCallbacks(this);
        updateCallback(function);
    }

    public void removeCallback() {
        reference.updateCallback(null);
    }

    private void updateCallback(@Nullable FunctionValue function) {
        callback = function;
        if (!closed && (owned || function != null)) {
            if (!host.trackScreen(this)) {
                onHostClosed();
                return;
            }
            if (listener == null) addListenerCallback();
        } else {
            if (listener != null) screenHandler.removeSlotListener(listener);
            listener = null;
            host.untrackScreen(this);
        }
    }

    public boolean belongsTo(Context context) {
        return context.host == host;
    }

    private boolean callListener(ServerPlayer player, String action, Map<Value, Value> data) {
        FunctionValue function = callback;
        if (function == null || inCallback || (!action.equals("close") && !isOpen())) return false;
        Value playerValue = EntityValue.of(player);
        Value actionValue = StringValue.of(action);
        Value dataValue = MapValue.wrap(new HashMap<>(data));
        List<Value> args = Arrays.asList(this, playerValue, actionValue, dataValue);
        CommandSourceStack source = player.createCommandSourceStack().withPermission(Vanilla.MinecraftServer_getRunPermissionLevel(player.level().getServer()));
        return ScarpetRuntime.enqueueCallback(scriptServer.server, () -> callListenerOwned(player, source, args, function));
    }

    private boolean callListenerOwned(ServerPlayer player, CommandSourceStack source, List<Value> args, FunctionValue function) {
        CarpetScriptHost appHost = scriptServer.getAppHostByName(host.getName());
        if (!host.ownsScreenCallbacks(appHost) || inCallback || callback != function) return false;
        CarpetScriptHost executingHost = appHost.retrieveForExecution(source, player);
        inCallback = true;
        try {
            Value cancelValue = executingHost.callUDF(source, function, args);
            return cancelValue.getString().equals("cancel");
        } catch (InvalidCallbackException | IntegrityException error) {
            CarpetScriptServer.LOG.error("Got exception when running screen event call ", error);
            return false;
        } finally {
            inCallback = false;
        }
    }

    private void addListenerCallback() {
        this.listener = new ScarpetScreenHandlerListener() {
            @Override
            public boolean onAction(ServerPlayer player, String action, Map<Value, Value> data) {
                return ScreenValue.this.callListener(player, action, data);
            }

            @Override
            public boolean onSlotClick(ServerPlayer player, ContainerInput actionType, int slot, int button) {
                Map<Value, Value> data = new HashMap<>();
                data.put(StringValue.of("slot"), slot == AbstractContainerMenu.SLOT_CLICKED_OUTSIDE ? Value.NULL : NumericValue.of(slot));
                if (actionType == ContainerInput.QUICK_CRAFT) {
                    data.put(StringValue.of("quick_craft_stage"), NumericValue.of(AbstractContainerMenu.getQuickcraftHeader(button)));
                    button = AbstractContainerMenu.getQuickcraftType(button);
                }
                data.put(StringValue.of("button"), NumericValue.of(button));
                return ScreenValue.this.callListener(player, actionTypeToString(actionType), data);
            }

            @Override
            public boolean onButtonClick(ServerPlayer player, int button) {
                Map<Value, Value> data = new HashMap<>();
                data.put(StringValue.of("button"), NumericValue.of(button));
                return ScreenValue.this.callListener(player, "button", data);
            }

            @Override
            public void onClose(ServerPlayer player) {
                if (closed) return;
                invalidate();
                ScreenValue.this.callListener(player, "close", Map.of());
            }

            @Override
            public boolean onSelectRecipe(ServerPlayer player, RecipeHolder<?> recipe, boolean craftAll) {
                Map<Value, Value> data = new HashMap<>();
                data.put(StringValue.of("recipe"), ValueConversions.of(recipe.id()));
                data.put(StringValue.of("craft_all"), BooleanValue.of(craftAll));
                return ScreenValue.this.callListener(player, "select_recipe", data);
            }

            @Override
            public void slotChanged(AbstractContainerMenu handler, int slotId, ItemStack stack) {
                // Native broadcastChanges iterates its live listener list. Never unregister from that iteration.
                if (callback == null || inCallback || closed || !isCurrentMenu()) return;
                Map<Value, Value> data = new HashMap<>();
                data.put(StringValue.of("slot"), NumericValue.of(slotId));
                data.put(StringValue.of("stack"), ValueConversions.of(stack, player.level().registryAccess()));
                ScreenValue.this.callListener(ScreenValue.this.player, "slot_update", data);
            }

            @Override
            public void dataChanged(AbstractContainerMenu handler, int property, int value) {
            }
        };
        screenHandler.addSlotListener(listener);
    }

    private DataSlot getPropertyForType(Class<? extends AbstractContainerMenu> screenHandlerClass, String requiredType, int propertyIndex, String propertyName) {
        if (screenHandlerClass.isInstance(this.screenHandler)) {
            return Vanilla.AbstractContainerMenu_getDataSlot(this.screenHandler, propertyIndex);
        }
        if (!this.isOpen()) {
            throw new InternalExpressionException("Screen property cannot be accessed, because the screen is already closed");
        }
        throw new InternalExpressionException("Screen property " + propertyName + " expected a " + requiredType + " screen.");
    }

    private DataSlot getProperty(String propertyName) {
        return switch (propertyName) {
            case "fuel_progress" -> getPropertyForType(AbstractFurnaceMenu.class, "furnace", 0, propertyName);
            case "max_fuel_progress" -> getPropertyForType(AbstractFurnaceMenu.class, "furnace", 1, propertyName);
            case "cook_progress" -> getPropertyForType(AbstractFurnaceMenu.class, "furnace", 2, propertyName);
            case "max_cook_progress" -> getPropertyForType(AbstractFurnaceMenu.class, "furnace", 3, propertyName);
            case "level_cost" -> getPropertyForType(AnvilMenu.class, "anvil", 0, propertyName);
            case "page" -> getPropertyForType(LecternMenu.class, "lectern", 0, propertyName);
            case "beacon_level" -> getPropertyForType(BeaconMenu.class, "beacon", 0, propertyName);
            case "primary_effect" -> getPropertyForType(BeaconMenu.class, "beacon", 1, propertyName);
            case "secondary_effect" -> getPropertyForType(BeaconMenu.class, "beacon", 2, propertyName);
            case "brew_time" -> getPropertyForType(BrewingStandMenu.class, "brewing_stand", 0, propertyName);
            case "brewing_fuel" -> getPropertyForType(BrewingStandMenu.class, "brewing_stand", 1, propertyName);
            case "enchantment_power_1" -> getPropertyForType(EnchantmentMenu.class, "enchantment", 0, propertyName);
            case "enchantment_power_2" -> getPropertyForType(EnchantmentMenu.class, "enchantment", 1, propertyName);
            case "enchantment_power_3" -> getPropertyForType(EnchantmentMenu.class, "enchantment", 2, propertyName);
            case "enchantment_seed" -> getPropertyForType(EnchantmentMenu.class, "enchantment", 3, propertyName);
            case "enchantment_id_1" -> getPropertyForType(EnchantmentMenu.class, "enchantment", 4, propertyName);
            case "enchantment_id_2" -> getPropertyForType(EnchantmentMenu.class, "enchantment", 5, propertyName);
            case "enchantment_id_3" -> getPropertyForType(EnchantmentMenu.class, "enchantment", 6, propertyName);
            case "enchantment_level_1" -> getPropertyForType(EnchantmentMenu.class, "enchantment", 7, propertyName);
            case "enchantment_level_2" -> getPropertyForType(EnchantmentMenu.class, "enchantment", 8, propertyName);
            case "enchantment_level_3" -> getPropertyForType(EnchantmentMenu.class, "enchantment", 9, propertyName);
            case "banner_pattern" -> getPropertyForType(LoomMenu.class, "loom", 0, propertyName);
            case "stonecutter_recipe" -> getPropertyForType(StonecutterMenu.class, "stonecutter", 0, propertyName);
            default -> throw new InternalExpressionException("Invalid screen property: " + propertyName);
        };

    }

    public Value queryProperty(String propertyName) {
        if (propertyName.equals("name")) {
            return name == null ? Value.NULL : FormattedTextValue.of(name);
        }
        if (propertyName.equals("open")) {
            return BooleanValue.of(this.isOpen());
        }
        if (propertyName.equals("type")) return StringValue.of(typestring);
        if (propertyName.equals("player")) return EntityValue.of(player);
        if (!TickThread.isTickThreadFor(player))
            return ScarpetRuntime.atEntity(player, () -> queryProperty(propertyName));
        if (propertyName.equals("valid")) return BooleanValue.of(isOpen() && screenHandler.stillValid(player));
        requireOpen();
        switch (propertyName) {
            case "container_id":
                return NumericValue.of(screenHandler.containerId);
            case "state_id":
                return NumericValue.of(screenHandler.getStateId());
            case "slot_count":
                return NumericValue.of(screenHandler.slots.size());
            case "cursor":
                return ValueConversions.of(screenHandler.getCarried(), player.registryAccess());
            case "slots":
                return slots();
            case "crafting_grid":
                if (!(screenHandler instanceof AbstractCraftingMenu crafting)) return Value.NULL;
                return MapValue.wrap(new HashMap<>(Map.of(
                        StringValue.of("width"), NumericValue.of(crafting.getGridWidth()),
                        StringValue.of("height"), NumericValue.of(crafting.getGridHeight()),
                        StringValue.of("slots"), ListValue.wrap(crafting.getInputGridSlots().stream().map(slot -> NumericValue.of(slot.index))),
                        StringValue.of("result_slot"), NumericValue.of(crafting.getResultSlot().index))));
            case "recipes":
                return ScreenActions.recipes(this);
            case "trades":
                if (!(screenHandler instanceof MerchantMenu merchant))
                    throw new InternalExpressionException("'trades' requires a merchant menu");
                return ScreenActions.trades(merchant, player);
            case "patterns":
                if (!(screenHandler instanceof LoomMenu loom))
                    throw new InternalExpressionException("'patterns' requires a loom menu");
                return ScreenActions.patterns(loom);
        }
        DataSlot property = getProperty(propertyName);
        return NumericValue.of(property.get());
    }

    public Value modifyProperty(String propertyName, List<Value> lv) {
        if (!TickThread.isTickThreadFor(player)) {
            List<Value> captured = carpet.script.external.ActorFunctions.snapshotArguments(lv);
            return ScarpetRuntime.atEntity(player, () -> modifyProperty(propertyName, captured));
        }
        requireOpen();
        if (Set.of("name", "open", "type", "player", "valid", "container_id", "state_id", "slot_count",
                "cursor", "slots", "crafting_grid", "recipes", "trades", "patterns").contains(propertyName)) {
            throw new InternalExpressionException("Screen property '" + propertyName + "' is read-only");
        }
        DataSlot property = getProperty(propertyName);
        int intValue = NumericValue.asNumber(lv.get(0)).getInt();
        property.set(intValue);
        this.screenHandler.broadcastChanges();
        return Value.TRUE;
    }

    private void requireOpen() {
        if (!isOpen()) throw new InternalExpressionException("Screen is no longer the player's active menu");
    }

    private Value slots() {
        List<Value> result = new ArrayList<>();
        for (Slot slot : screenHandler.slots) {
            result.add(MapValue.wrap(new HashMap<>(Map.of(
                    StringValue.of("index"), NumericValue.of(slot.index),
                    StringValue.of("inventory_slot"), NumericValue.of(slot.getContainerSlot()),
                    StringValue.of("player_inventory"), BooleanValue.of(slot.container == player.getInventory()),
                    StringValue.of("section"), StringValue.of(slotSection(slot)),
                    StringValue.of("x"), NumericValue.of(slot.x),
                    StringValue.of("y"), NumericValue.of(slot.y),
                    StringValue.of("active"), BooleanValue.of(slot.isActive()),
                    StringValue.of("may_pickup"), BooleanValue.of(slot.mayPickup(player)),
                    StringValue.of("max_count"), NumericValue.of(slot.getMaxStackSize())))));
        }
        return ListValue.wrap(result);
    }

    // 26.3 does not expose 26.4's Slot.getSection(). Identify the vanilla result
    // and player slots without consulting a client screen or Bukkit inventory view.
    private String slotSection(Slot slot) {
        if (slot instanceof ArmorSlot) return "armor";
        if (slot.container == player.getInventory()) {
            int index = slot.getContainerSlot();
            if (index == Inventory.SLOT_OFFHAND) return "offhand";
            return index < Inventory.getSelectionSize() ? "hotbar" : "inventory";
        }
        if (slot instanceof ResultSlot || slot instanceof FurnaceResultSlot || slot instanceof MerchantResultSlot
                || slot.container instanceof ResultContainer
                || screenHandler instanceof LoomMenu loom && slot == loom.getResultSlot()) return "result";
        if (screenHandler instanceof ChestMenu || screenHandler instanceof ShulkerBoxMenu
                || screenHandler instanceof HopperMenu || screenHandler instanceof DispenserMenu) return "container";
        return "input";
    }

    public AbstractContainerMenu getMenu() {
        return screenHandler;
    }

    public ServerPlayer getPlayer() {
        return this.player;
    }

    public Container getInventory() {
        return this.inventory;
    }

    @Override
    public String getString() {
        return this.typestring + "_screen";
    }

    @Override
    public boolean getBoolean() {
        return this.isOpen();
    }

    @Override
    public String getTypeString() {
        return "screen";
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ScreenValue screen && screen.player == player
                && screen.screenHandler == screenHandler && screen.generation == generation;
    }

    @Override
    public int hashCode() {
        return 31 * System.identityHashCode(screenHandler) + Long.hashCode(generation);
    }

    @Override
    public Tag toTag(boolean force, RegistryAccess regs) {
        if (reference.closed) return Value.NULL.toTag(true, regs);
        if (!ca.spottedleaf.moonrise.common.util.TickThread.isTickThreadFor(this.player))
            return carpet.script.external.ScarpetRuntime.atEntity(this.player, () -> toTag(force, regs)).copy();
        if (!isOpen()) {
            return Value.NULL.toTag(true, regs);
        }

        ListTag nbtList = new ListTag();
        for (int i = 0; i < this.screenHandler.slots.size(); i++) {
            ItemStack itemStack = this.screenHandler.getSlot(i).getItem();
            if (itemStack.isEmpty()) {
                nbtList.add(new CompoundTag());
            } else {
                nbtList.add(ItemStack.CODEC.encodeStart(regs.createSerializationContext(NbtOps.INSTANCE), itemStack).getOrThrow(InternalExpressionException::new));
            }
        }
        return nbtList;
    }


    public interface ScarpetScreenHandlerListener extends ContainerListener {
        default boolean onAction(ServerPlayer player, String action, Map<Value, Value> data) {
            return false;
        }

        boolean onSlotClick(ServerPlayer player, ContainerInput actionType, int slot, int button);

        boolean onButtonClick(ServerPlayer player, int button);

        void onClose(ServerPlayer player);

        boolean onSelectRecipe(ServerPlayer player, RecipeHolder<?> recipe, boolean craftAll);
    }

    public static class ScreenHandlerInventory extends SimpleContainer implements Container {
        protected AbstractContainerMenu screenHandler;

        public ScreenHandlerInventory(AbstractContainerMenu screenHandler) {
            super(screenHandler.slots.size() + 1);
            this.screenHandler = screenHandler;
        }

        @Override
        public List<ItemStack> getContents() {
            List<ItemStack> contents = new java.util.ArrayList<>(getContainerSize());
            for (int i = 0; i < getContainerSize(); ++i) contents.add(getItem(i));
            return contents;
        }

        @Override
        public org.bukkit.inventory.InventoryHolder getOwner() {
            return this.screenHandler.getBukkitView().getPlayer();
        }

        @Override
        public org.bukkit.Location getLocation() {
            return this.screenHandler.getBukkitView().getPlayer().getLocation();
        }

        @Override
        public int getContainerSize() {
            return this.screenHandler.slots.size() + 1;
        }

        @Override
        public boolean isEmpty() {
            for (Slot slot : this.screenHandler.slots) {
                if (slot.hasItem() && !slot.getItem().isEmpty()) {
                    return false;
                }
            }
            return this.screenHandler.getCarried().isEmpty();
        }

        @Override
        public ItemStack getItem(int slot) {
            if (slot == this.getContainerSize() - 1) {
                return this.screenHandler.getCarried();
            }
            return slot >= 0 && slot < this.getContainerSize() ? this.screenHandler.slots.get(slot).getItem() : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack itemStack;
            if (slot == this.getContainerSize() - 1) {
                itemStack = this.screenHandler.getCarried().split(amount);
            } else {
                itemStack = ScreenHandlerInventory.splitStack(this.screenHandler.slots, slot, amount);
            }
            if (!itemStack.isEmpty()) {
                this.setChanged();
            }
            return itemStack;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack itemStack;
            if (slot == this.getContainerSize() - 1) {
                itemStack = this.screenHandler.getCarried();
            } else {
                itemStack = this.screenHandler.slots.get(slot).getItem();
            }
            if (itemStack.isEmpty()) {
                return ItemStack.EMPTY;
            } else {
                if (slot == this.getContainerSize() - 1) {
                    this.screenHandler.setCarried(ItemStack.EMPTY);
                } else {
                    this.screenHandler.slots.get(slot).set(ItemStack.EMPTY);
                }
                return itemStack;
            }
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (slot == this.getContainerSize() - 1) {
                this.screenHandler.setCarried(stack);
            } else {
                this.screenHandler.slots.get(slot).set(stack);
            }
            if (!stack.isEmpty() && stack.getCount() > this.getMaxStackSize()) {
                stack.setCount(this.getMaxStackSize());
            }

            this.setChanged();
        }

        @Override
        public void setChanged() {
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
            for (Slot slot : this.screenHandler.slots) {
                slot.set(ItemStack.EMPTY);
            }
            this.screenHandler.setCarried(ItemStack.EMPTY);
            this.setChanged();
        }


        public static ItemStack splitStack(List<Slot> slots, int slot, int amount) {
            return slot >= 0 && slot < slots.size() && !slots.get(slot).getItem().isEmpty() && amount > 0 ? slots.get(slot).getItem().split(amount) : ItemStack.EMPTY;
        }
    }

    private static String actionTypeToString(ContainerInput actionType) {
        return switch (actionType) {
            case PICKUP -> "pickup";
            case QUICK_MOVE -> "quick_move";
            case SWAP -> "swap";
            case CLONE -> "clone";
            case THROW -> "throw";
            case QUICK_CRAFT -> "quick_craft";
            case PICKUP_ALL -> "pickup_all";
        };
    }
}
