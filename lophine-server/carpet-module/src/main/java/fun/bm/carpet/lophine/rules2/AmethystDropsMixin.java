package fun.bm.carpet.lophine.rules2;

import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BuddingAmethystBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = Block.class, remap = false)
public abstract class AmethystDropsMixin {
    @Inject(method = "playerDestroy(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/item/ItemStack;ZZ)V", at = @At("TAIL"), require = 1)
    private void carpet$silkAmethyst(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state, BlockEntity entity, ItemStack tool, boolean includeDrops, boolean dropExp, CallbackInfo ci) {
        if (includeDrops && CarpetSettings.movableAmethyst && (Object) this instanceof BuddingAmethystBlock && tool.is(ItemTags.PICKAXES)
                && EnchantmentHelper.getItemEnchantmentLevel(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), tool) > 0) {
            Block.popResource(level, pos, Items.BUDDING_AMETHYST.getDefaultInstance());
        }
    }
}
