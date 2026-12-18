// SPDX-License-Identifier: MIT
// Adapted from Fabric Carpet 85ab030d, copyright (c) 2020 gnembon.
package carpet.script.utils;

import carpet.script.CarpetEventServer;
import carpet.script.external.ScarpetNativeContinuations;
import carpet.script.external.ScarpetNativeWork;
import carpet.script.external.ScarpetPlayerInventoryGate;
import carpet.script.external.ScarpetRuntime;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundPlaceRecipePacket;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import carpet.script.exception.InternalExpressionException;
import carpet.script.value.BooleanValue;
import carpet.script.value.ListValue;
import carpet.script.value.MapValue;
import carpet.script.value.NumericValue;
import carpet.script.value.ScreenValue;
import carpet.script.value.StringValue;
import carpet.script.value.Value;
import carpet.script.value.ValueConversions;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.jspecify.annotations.Nullable;

public final class ScreenActions
{
    private static final Map<String, ContainerInput> SLOT_ACTIONS = Map.of(
            "pickup", ContainerInput.PICKUP, "quick_move", ContainerInput.QUICK_MOVE,
            "swap", ContainerInput.SWAP, "clone", ContainerInput.CLONE, "throw", ContainerInput.THROW,
            "quick_craft", ContainerInput.QUICK_CRAFT, "pickup_all", ContainerInput.PICKUP_ALL);

    private static final ScopedValue<Action> ACTIVE = ScopedValue.newInstance();

    private static final class Action {
        final AbstractContainerMenu menu;
        boolean cancelled;
        boolean rejected;

        Action(AbstractContainerMenu menu) {
            this.menu = menu;
        }
    }

    private ScreenActions() {}

    // These hooks report Paper event outcomes only for the current synthetic action.
    public static void cancel(AbstractContainerMenu menu) {
        if (ACTIVE.isBound() && ACTIVE.get().menu == menu) ACTIVE.get().cancelled = true;
    }

    public static void reject(AbstractContainerMenu menu) {
        if (ACTIVE.isBound() && ACTIVE.get().menu == menu) ACTIVE.get().rejected = true;
    }

    public static Value perform(ScreenValue screen, String name, MapValue data) {
        ContainerInput click = SLOT_ACTIONS.get(name);
        Set<String> fields = click == null ? switch (name) {
            case "button" -> Set.of("button");
            case "select_recipe" -> Set.of("recipe", "craft_all");
            case "select_trade" -> Set.of("trade");
            case "rename" -> Set.of("name");
            case "beacon_effects" -> Set.of("primary", "secondary");
            default -> throw new InternalExpressionException("Unknown screen action: " + name);
        } : click == ContainerInput.QUICK_CRAFT ? Set.of("slot", "button", "quick_craft_stage") : Set.of("slot", "button");
        for (Value key : data.getMap().keySet()) {
            if (!key.getString().equals("state_id") && !fields.contains(key.getString())) {
                throw new InternalExpressionException("Unknown parameter for screen action '" + name + "': " + key.getString());
            }
        }
        if (!screen.isOpen()) return result(screen, "rejected", "stale_screen");
        ServerPlayer player = screen.getPlayer();
        CompletableFuture<Value> actual = ScarpetRuntime.atEntity(player, () -> {
            String rejection = check(screen, data);
            if (rejection != null) return rejected(screen, rejection);
            return click == null ? execute(screen, name, data) : click(screen, click, data);
        });
        if (actual.isDone() && !actual.isCompletedExceptionally()) return actual.getNow(Value.NULL);
        return ScarpetRuntime.await(actual);
    }

    private static String check(ScreenValue screen, MapValue data) {
        if (!screen.isOpen()) return "stale_screen";
        ServerPlayer player = screen.getPlayer();
        if (player.isDeadOrDying()) return "dead";
        if (player.isSpectator()) return "spectator";
        if (player.isImmobile() || !screen.getMenu().stillValidWithApi(player) || ScarpetPlayerInventoryGate.paused(player))
            return "invalid_menu";
        if (data.has(StringValue.of("state_id"))
                && integer(data.get(StringValue.of("state_id")), "state_id", 0, Integer.MAX_VALUE) != screen.getMenu().getStateId())
            return "stale_state";
        return null;
    }

    private static CompletableFuture<Value> rejected(ScreenValue screen, String reason) {
        return CompletableFuture.completedFuture(result(screen, "rejected", reason));
    }

    // Capture guest decisions on the interpreter, then return to the owning region.
    // An old window ID, changed cursor or replaced inventory must not receive the click.
    private static CompletableFuture<Value> act(ScreenValue screen, List<Supplier<Boolean>> callbacks, Supplier<Boolean> operation) {
        ServerPlayer player = screen.getPlayer();
        if (callbacks.isEmpty()) return apply(screen, operation);
        var valid = ScarpetNativeContinuations.menuStillValid(player);
        return ScarpetRuntime.captureDecisions(callbacks).thenCompose(ScarpetRuntime.captureNativeFunction(cancelled ->
                ScarpetRuntime.atEntityFuture(player, () -> {
                    if (cancelled || !screen.isOpen() || !valid.get() || player.isDeadOrDying() || player.isSpectator()
                            || player.isImmobile() || ScarpetPlayerInventoryGate.paused(player))
                        return CompletableFuture.completedFuture(result(screen, "cancelled", null));
                    return apply(screen, operation);
                }).thenCompose(value -> value)));
    }

    private static CompletableFuture<Value> apply(ScreenValue screen, Supplier<Boolean> operation) {
        ServerPlayer player = screen.getPlayer();
        Action action = new Action(screen.getMenu());
        var actual = ScarpetNativeWork.observeNative(player, () -> {
            player.resetLastActionTime();
            return ScopedValue.where(ACTIVE, action).call(operation::get);
        });
        ScarpetPlayerInventoryGate.trackAccepted(player, actual);
        return actual.thenCompose(ScarpetRuntime.captureNativeFunction(accepted ->
                ScarpetRuntime.atEntityFuture(player, () -> {
                    if (screen.isOpen()) screen.getMenu().broadcastChanges();
                    if (action.cancelled) return result(screen, "cancelled", null);
                    if (!accepted || action.rejected) return result(screen, "rejected", "not_allowed");
                    return result(screen, "processed", null);
                })));
    }

    private static CompletableFuture<Value> click(ScreenValue screen, ContainerInput action, MapValue data) {
        AbstractContainerMenu menu = screen.getMenu();
        ServerPlayer player = screen.getPlayer();
        Value slotValue = required(data, "slot");
        int slot = slotValue.isNull() ? AbstractContainerMenu.SLOT_CLICKED_OUTSIDE :
                integer(slotValue, "slot", 0, menu.slots.size() - 1);
        Value buttonValue = data.get(StringValue.of("button"));
        int button = buttonValue.isNull() ? (action == ContainerInput.CLONE ? 2 : 0) :
                integer(buttonValue, "button", 0, 40);
        switch (action) {
            case SWAP -> {
                if (button > 8 && button != 40) throw new InternalExpressionException("'swap' button must be 0..8 or 40 for the offhand");
            }
            case CLONE -> {
                if (button != 2) throw new InternalExpressionException("'clone' button must be 2");
                if (!player.hasInfiniteMaterials()) return rejected(screen, "not_allowed");
            }
            case QUICK_CRAFT -> {
                if (button > 2) throw new InternalExpressionException("'quick_craft' button must be 0, 1 or 2");
                if (!AbstractContainerMenu.isValidQuickcraftType(button, player)) return rejected(screen, "not_allowed");
                int stage = integer(required(data, "quick_craft_stage"), "quick_craft_stage", 0, 2);
                if (stage == 1 && slotValue.isNull()) throw new InternalExpressionException("Adding a drag slot requires a slot index");
                button = AbstractContainerMenu.getQuickcraftMask(stage, button);
            }
            default -> {
                if (button > 1) throw new InternalExpressionException("This screen action's button must be 0 or 1");
            }
        }
        // Force a full authoritative sync: there is no client prediction for a script click.
        var packet = new ServerboundContainerClickPacket(menu.containerId, -1, (short) slot, (byte) button, action,
                Int2ObjectMaps.emptyMap(), HashedStack.EMPTY);
        List<Supplier<Boolean>> callbacks = new ArrayList<>();
        for (var listener : menu.carpetScreenListeners())
            callbacks.add(() -> listener.onSlotClick(player, action, slot, packet.buttonNum()));
        return act(screen, callbacks, () -> {
            ScarpetRuntime.runReplaying(packet, () -> player.connection.handleContainerClick(packet));
            return true;
        });
    }

    private static CompletableFuture<Value> execute(ScreenValue screen, String name, MapValue data) {
        ServerPlayer player = screen.getPlayer();
        AbstractContainerMenu menu = screen.getMenu();
        List<Supplier<Boolean>> callbacks = new ArrayList<>();
        return switch (name) {
            case "button" -> {
                int button = integer(required(data, "button"), "button", 0, Integer.MAX_VALUE);
                var packet = new ServerboundContainerButtonClickPacket(menu.containerId, button);
                for (var listener : menu.carpetScreenListeners())
                    callbacks.add(() -> listener.onButtonClick(player, button));
                yield act(screen, callbacks, () -> {
                    ScarpetRuntime.runReplaying(packet, () -> player.connection.handleContainerButtonClick(packet));
                    return true;
                });
            }
            case "select_recipe" -> selectRecipe(screen, string(required(data, "recipe"), "recipe"),
                    data.get(StringValue.of("craft_all")).getBoolean());
            case "select_trade" -> {
                if (!(menu instanceof MerchantMenu merchant)) throw new InternalExpressionException("'select_trade' requires a merchant menu");
                int trade = integer(required(data, "trade"), "trade", 0, merchant.getOffers().size() - 1);
                var packet = new ServerboundSelectTradePacket(trade);
                for (var listener : menu.carpetScreenListeners())
                    callbacks.add(() -> listener.onAction(player, name, tradeData(trade)));
                yield act(screen, callbacks, () -> {
                    if (trade >= merchant.getOffers().size()) return false;
                    ScarpetRuntime.runReplaying(packet, () -> player.connection.handleSelectTrade(packet));
                    return true;
                });
            }
            case "rename" -> {
                if (!(menu instanceof AnvilMenu anvil)) throw new InternalExpressionException("'rename' requires an anvil menu");
                String itemName = string(required(data, "name"), "name");
                if (itemName.length() > AnvilMenu.MAX_NAME_LENGTH) throw new InternalExpressionException("Anvil name is too long");
                for (var listener : menu.carpetScreenListeners())
                    callbacks.add(() -> listener.onAction(player, name, renameData(itemName)));
                yield act(screen, callbacks, () -> {
                    anvil.setItemName(itemName);
                    return true;
                });
            }
            case "beacon_effects" -> {
                if (!(menu instanceof BeaconMenu beacon)) throw new InternalExpressionException("'beacon_effects' requires a beacon menu");
                Optional<Holder<MobEffect>> primary = effect(player, data.get(StringValue.of("primary")));
                Optional<Holder<MobEffect>> secondary = effect(player, data.get(StringValue.of("secondary")));
                for (var listener : menu.carpetScreenListeners())
                    callbacks.add(() -> listener.onAction(player, name, beaconData(primary, secondary)));
                // A rejected programmatic selection must not disconnect the client.
                yield act(screen, callbacks, () -> beacon.updateEffects(primary, secondary));
            }
            default -> throw new InternalExpressionException("Unknown screen action: " + name);
        };
    }

    private static CompletableFuture<Value> selectRecipe(ScreenValue screen, String name, boolean craftAll) {
        ServerPlayer player = screen.getPlayer();
        if (!(screen.getMenu() instanceof RecipeBookMenu menu))
            throw new InternalExpressionException("'select_recipe' requires a recipe-book menu");
        var manager = player.level().getServer().getRecipeManager();
        var id = ResourceKey.create(Registries.RECIPE, InputValidator.identifierOf(name));
        RecipeHolder<?> recipe = manager.byKey(id).orElseThrow(() -> new InternalExpressionException("Unknown recipe: " + name));
        if (!player.getRecipeBook().contains(id) || !supportsRecipe(menu, recipe.value())) return rejected(screen, "not_allowed");
        List<RecipeDisplayEntry> displays = new ArrayList<>();
        manager.listDisplaysForRecipe(id, displays::add);
        if (displays.isEmpty()) return rejected(screen, "not_allowed");
        List<Supplier<Boolean>> callbacks = new ArrayList<>();
        if (CarpetEventServer.Event.PLAYER_CHOOSES_RECIPE.isNeeded())
            callbacks.add(() -> CarpetEventServer.Event.PLAYER_CHOOSES_RECIPE.onRecipeSelected(player, id.identifier(), craftAll));
        for (var listener : menu.carpetScreenListeners())
            callbacks.add(() -> listener.onSelectRecipe(player, recipe, craftAll));
        var packet = new ServerboundPlaceRecipePacket(menu.containerId, displays.getFirst().id(), craftAll);
        return act(screen, callbacks, () -> {
            if (manager != player.level().getServer().getRecipeManager() || !player.getRecipeBook().contains(id)) return false;
            ScarpetRuntime.runReplaying(packet, () -> player.connection.handlePlaceRecipe(packet));
            return true;
        });
    }

    private static boolean supportsRecipe(RecipeBookMenu menu, Recipe<?> recipe) {
        if (recipe.placementInfo().isImpossibleToPlace()) return false;
        if (menu instanceof AbstractCraftingMenu crafting) {
            if (recipe.getType() != RecipeType.CRAFTING) return false;
            if (recipe instanceof ShapedRecipe shaped) {
                return shaped.getWidth() <= crafting.getGridWidth() && shaped.getHeight() <= crafting.getGridHeight();
            }
            return recipe.placementInfo().ingredients().size() <= crafting.getGridWidth() * crafting.getGridHeight();
        }
        return switch (menu.getRecipeBookType()) {
            case FURNACE -> recipe.getType() == RecipeType.SMELTING;
            case BLAST_FURNACE -> recipe.getType() == RecipeType.BLASTING;
            case SMOKER -> recipe.getType() == RecipeType.SMOKING;
            default -> false;
        };
    }

    public static Value recipes(ScreenValue screen) {
        ServerPlayer player = screen.getPlayer();
        AbstractContainerMenu menu = screen.getMenu();
        var context = SlotDisplayContext.fromLevel(player.level());
        List<Value> result = new ArrayList<>();
        if (menu instanceof StonecutterMenu stonecutter) {
            var entries = stonecutter.getVisibleRecipes().entries();
            for (int i = 0; i < entries.size(); i++) {
                var recipe = entries.get(i).recipe();
                result.add(map(Map.of(
                        StringValue.of("recipe"), recipe.recipe().<Value>map(holder -> ValueConversions.of(holder.id())).orElse(Value.NULL),
                        StringValue.of("button"), NumericValue.of(i),
                        StringValue.of("result"), ListValue.wrap(recipe.optionDisplay().resolveForStacks(context).stream()
                                .map(stack -> ValueConversions.of(stack, player.registryAccess()))))));
            }
        }
        else if (menu instanceof RecipeBookMenu book) {
            player.level().getServer().getRecipeManager().getLearnableRecipes().stream()
                    .filter(recipe -> player.getRecipeBook().contains(recipe.id()) && supportsRecipe(book, recipe.value()))
                    .sorted(java.util.Comparator.comparing(recipe -> recipe.id().identifier().toString()))
                    .forEach(recipe -> result.add(map(Map.of(
                            StringValue.of("recipe"), ValueConversions.of(recipe.id()),
                            StringValue.of("button"), Value.NULL,
                            StringValue.of("result"), ListValue.wrap(recipe.value().display().stream()
                                    .flatMap(display -> display.result().resolveForStacks(context).stream())
                                    .map(stack -> ValueConversions.of(stack, player.registryAccess())))))));
        }
        else {
            throw new InternalExpressionException("'recipes' requires a recipe-book or stonecutter menu");
        }
        return ListValue.wrap(result);
    }

    public static Value trades(MerchantMenu menu, ServerPlayer player) {
        List<Value> result = new ArrayList<>();
        for (int i = 0; i < menu.getOffers().size(); i++) {
            var offer = menu.getOffers().get(i);
            result.add(map(Map.of(
                    StringValue.of("trade"), NumericValue.of(i),
                    StringValue.of("buy"), ValueConversions.of(offer.getCostA(), player.registryAccess()),
                    StringValue.of("buy_second"), ValueConversions.of(offer.getCostB(), player.registryAccess()),
                    StringValue.of("sell"), ValueConversions.of(offer.getResult(), player.registryAccess()),
                    StringValue.of("uses"), NumericValue.of(offer.getUses()),
                    StringValue.of("max_uses"), NumericValue.of(offer.getMaxUses()),
                    StringValue.of("xp"), NumericValue.of(offer.getXp()),
                    StringValue.of("available"), BooleanValue.of(!offer.isOutOfStock()))));
        }
        return ListValue.wrap(result);
    }

    public static Value patterns(LoomMenu menu) {
        List<Value> result = new ArrayList<>();
        var patterns = menu.getSelectablePatterns();
        for (int i = 0; i < patterns.size(); i++) {
            result.add(map(Map.of(
                    StringValue.of("button"), NumericValue.of(i),
                    StringValue.of("pattern"), patterns.get(i).unwrapKey().<Value>map(key -> ValueConversions.of(key.identifier())).orElse(Value.NULL))));
        }
        return ListValue.wrap(result);
    }

    public static Map<Value, Value> tradeData(int trade) {
        return Map.of(StringValue.of("trade"), NumericValue.of(trade));
    }

    public static Map<Value, Value> renameData(String name) {
        return Map.of(StringValue.of("name"), StringValue.of(name));
    }

    public static Map<Value, Value> beaconData(Optional<Holder<MobEffect>> primary, Optional<Holder<MobEffect>> secondary) {
        return Map.of(StringValue.of("primary"), effectValue(primary), StringValue.of("secondary"), effectValue(secondary));
    }

    private static Value effectValue(Optional<Holder<MobEffect>> effect) {
        return effect.flatMap(Holder::unwrapKey).<Value>map(key -> ValueConversions.of(key.identifier())).orElse(Value.NULL);
    }

    private static Optional<Holder<MobEffect>> effect(ServerPlayer player, Value value) {
        if (value.isNull()) return Optional.empty();
        String name = string(value, "effect");
        Registry<MobEffect> registry = player.registryAccess().lookupOrThrow(Registries.MOB_EFFECT);
        MobEffect effect = registry.getOptional(InputValidator.identifierOf(name))
                .orElseThrow(() -> new InternalExpressionException("Unknown effect: " + name));
        return Optional.of(registry.wrapAsHolder(effect));
    }

    private static Value required(MapValue data, String name) {
        Value key = StringValue.of(name);
        if (!data.has(key)) throw new InternalExpressionException("Missing screen action parameter: " + name);
        return data.get(key);
    }

    private static String string(Value value, String name) {
        if (!(value instanceof StringValue)) throw new InternalExpressionException("Screen action parameter '" + name + "' must be a string");
        return value.getString();
    }

    private static int integer(Value value, String name, int min, int max) {
        double number = NumericValue.asNumber(value, name).getDouble();
        if (!Double.isFinite(number) || number != Math.rint(number) || number < min || number > max) {
            throw new InternalExpressionException("Screen action parameter '" + name + "' must be an integer from " + min + " to " + max);
        }
        return (int) number;
    }

    private static MapValue map(Map<Value, Value> values) {
        return MapValue.wrap(new HashMap<>(values));
    }

    private static Value result(ScreenValue screen, String status, @Nullable String reason) {
        return map(Map.of(
                StringValue.of("status"), StringValue.of(status),
                StringValue.of("reason"), reason == null ? Value.NULL : StringValue.of(reason),
                StringValue.of("state_id"), screen.isOpen() ? NumericValue.of(screen.getMenu().getStateId()) : Value.NULL));
    }
}
