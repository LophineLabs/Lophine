package local.rules5;

import ca.spottedleaf.moonrise.common.util.TickThread;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.plugin.java.JavaPlugin;

/** Base-only native compatibility probe; has no Carpet linkage. */
public final class BaseRules5Probe extends JavaPlugin {
    private World world;
    private ServerLevel level;
    private final BlockPos row = new BlockPos(8, 100, 8);
    @Override public void onEnable() {
        world = Bukkit.getWorlds().stream().filter(w -> w.getEnvironment() == World.Environment.NORMAL).findFirst().orElseThrow();
        level = ((CraftWorld) world).getHandle();
        world.getChunkAtAsync(0, 0).thenAccept(ignored -> Bukkit.getRegionScheduler().run(this, world, 0, 0, task -> run(0)));
    }
    private void run(int attempt) {
        if (attempt == 0) world.addPluginChunkTicket(0, 0, this);
        if (!level.isPositionEntityTicking(row)) {
            if (attempt < 100) { Bukkit.getRegionScheduler().runDelayed(this, world, 0, 0, task -> run(attempt + 1), 1); return; }
            finish(new AssertionError("base fixture not ticking")); return;
        }
        var id = Identifier.fromNamespaceAndPath("rules5", "base_capture");
        List<BlockState> old = new ArrayList<>();
        Throwable problem = null;
        try {
            if (!TickThread.isTickThreadFor(level, row)) throw new AssertionError("base capture owner");
            try { Class.forName("carpet.CarpetServer", false, getClass().getClassLoader()); throw new AssertionError("Carpet present in base"); }
            catch (ClassNotFoundException expected) { }
            var blocks = List.of(Blocks.STONE, Blocks.AIR, Blocks.STRUCTURE_VOID, Blocks.DIRT, Blocks.GOLD_BLOCK);
            for (int i = 0; i < 5; i++) { old.add(level.getBlockState(row.offset(i, 0, 0))); level.setBlock(row.offset(i, 0, 0), blocks.get(i).defaultBlockState(), 2); }
            if (!StructureBlockEntity.saveStructure(level, id, row, new Vec3i(5, 1, 1), true, "base", false, List.of())) throw new AssertionError("native capture failed");
            var template = level.getStructureTemplateManager().get(id).orElseThrow();
            var captured = new TreeMap<Integer, String>();
            if (!template.getSize().equals(new Vec3i(5, 1, 1)) || template.palettes.size() != 1) throw new AssertionError("base size/palette");
            for (var info : template.palettes.getFirst().blocks()) {
                if (info.pos().getY() != 0 || info.pos().getZ() != 0 || captured.put(info.pos().getX(), BuiltInRegistries.BLOCK.getKey(info.state().getBlock()).toString()) != null) throw new AssertionError("base relative position");
            }
            if (!captured.equals(java.util.Map.of(0,"minecraft:stone",1,"minecraft:air",3,"minecraft:dirt",4,"minecraft:gold_block"))) throw new AssertionError("base native palette=" + captured);
        } catch (Throwable error) { problem = error; }
        finally {
            try {
                for (int i = 0; i < old.size(); i++) level.setBlock(row.offset(i, 0, 0), old.get(i), 2);
                level.getStructureTemplateManager().remove(id);
                world.removePluginChunkTicket(0, 0, this);
            } catch (Throwable cleanup) { if (problem == null) problem = cleanup; else problem.addSuppressed(cleanup); }
            finish(problem);
        }
    }
    private void finish(Throwable problem) {
        String result = problem == null ? "RULES5_PASS count=1 failures=0\nfailed=\npassed=baseNativeDefault\n" : "RULES5_FAIL count=1 failures=1\nfailed=baseNativeDefault\n" + problem;
        try { Files.writeString(Path.of("carpet-rules5-result.txt"), result); }
        catch (Exception write) { getLogger().log(java.util.logging.Level.SEVERE, "result write", write); }
        if (problem != null) getLogger().log(java.util.logging.Level.SEVERE, "base probe failed", problem);
        getLogger().info(result.trim());
    }
}
