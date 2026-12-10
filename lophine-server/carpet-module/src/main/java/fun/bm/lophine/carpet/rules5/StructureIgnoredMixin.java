package fun.bm.lophine.carpet.rules5;

import carpet.CarpetSettings;
import fun.bm.morninggloryclip.annotation.ExtendModule;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.List;
import java.util.stream.Stream;

@ExtendModule(module = "carpet", part = "carpet")
@Mixin(value = StructureBlockEntity.class, remap = false)
public abstract class StructureIgnoredMixin {
    @ModifyArg(
            method = "saveStructure(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/resources/Identifier;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Vec3i;ZLjava/lang/String;ZLjava/util/List;)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;fillFromWorld(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Vec3i;ZLjava/util/List;)V"
            ),
            index = 4,
            require = 1,
            expect = 1,
            allow = 1
    )
    private static List<Block> carpet$ignoredBlock(List<Block> original) {
        String configured = CarpetSettings.structureBlockIgnored;
        Identifier id = configured == null ? null : Identifier.tryParse(configured);
        Block ignored = id == null ? Blocks.STRUCTURE_VOID : BuiltInRegistries.BLOCK.getOptional(id).orElse(Blocks.STRUCTURE_VOID);
        if (original.contains(ignored)) return original;
        return Stream.concat(original.stream(), Stream.of(ignored)).toList();
    }
}
