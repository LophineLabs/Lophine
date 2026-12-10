package fun.bm.lophine.carpet.perf;

import fun.bm.morninggloryclip.annotation.ExtendModule;
import java.util.Collection;
import java.util.Optional;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Carpet-Fixes port: resolve {@link RecipeManager#getRecipeFor(RecipeType, RecipeInput, Level)} without the
 * intermediate stream {@code reduce}. Walks {@link RecipeMap#byType(RecipeType)} in insertion order, invoking
 * {@code matches} on every candidate (including vanilla candidates after the first match), and keeps Paper's
 * "prefer runtime-added recipes" priority. Registered only when the optional {@code carpet} module is enabled,
 * so the no-carpet base build keeps vanilla behaviour.
 *
 * Original: carpet-fixes RecipeManager_fasterMixin (MIT), Leaf port 0088.
 */
@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = RecipeManager.class, remap = false)
public abstract class RecipeManager_getRecipeForMixin {
    @Shadow
    private RecipeMap recipes;

    @Inject(
        method = "getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;)Ljava/util/Optional;",
        at = @At("HEAD"),
        cancellable = true
    )
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void carpetFixes$removeRecipeMatchingStream(
        final RecipeType<?> type, final RecipeInput input, final Level level,
        final CallbackInfoReturnable<Optional<RecipeHolder<?>>> cir
    ) {
        if (input.isEmpty()) {
            cir.setReturnValue(Optional.<RecipeHolder<?>>empty());
            return;
        }
        RecipeHolder<?> selected = null;
        final Collection<RecipeHolder<?>> candidates = (Collection) this.recipes.byType((RecipeType) type);
        for (final RecipeHolder<?> recipe : candidates) {
            // Paper - prioritize runtime added recipes and prioritize these by insertion order.
            if (((Recipe) recipe.value()).matches(input, level) && (selected == null || recipe.runtimeAddedRecipe())) {
                selected = recipe;
            }
        }
        cir.setReturnValue(Optional.<RecipeHolder<?>>ofNullable(selected));
    }
}
