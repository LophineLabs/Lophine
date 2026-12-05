package local.rules5;

import carpet.CarpetServer;
import carpet.CarpetSettings;
import carpet.api.settings.InvalidRuleValueException;
import ca.spottedleaf.moonrise.common.util.TickThread;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StructureMode;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.plugin.java.JavaPlugin;

/** Exercises native structure capture and the actual Carpet rule setter. */
public final class Rules5Probe extends JavaPlugin {
    private static final BlockPos ROW = new BlockPos(8, 100, 8);
    private static final BlockPos STRUCTURE = new BlockPos(8, 100, 7);
    private static final Vec3i SIZE = new Vec3i(5, 1, 1);
    private final List<String> failures = new ArrayList<>();
    private final List<String> details = new ArrayList<>();
    private final List<String> passes = new ArrayList<>();
    private final List<Identifier> names = new ArrayList<>();
    private int serial;
    private World world;
    private ServerLevel level;

    @Override public void onEnable() {
        world = Bukkit.getWorlds().stream().filter(w -> w.getEnvironment() == World.Environment.NORMAL).findFirst().orElseThrow();
        level = ((CraftWorld) world).getHandle();
        world.getChunkAtAsync(0, 0).thenAccept(ignored -> Bukkit.getRegionScheduler().run(this, world, 0, 0, task -> ready(0)))
            .exceptionally(error -> { fail("fixture", error); finish(); return null; });
    }

    private void ready(int attempt) {
        if (attempt == 0) world.addPluginChunkTicket(0, 0, this);
        if (!level.isPositionEntityTicking(ROW)) {
            if (attempt < 100) { Bukkit.getRegionScheduler().runDelayed(this, world, 0, 0, task -> ready(attempt + 1), 1); return; }
            fail("fixture", new AssertionError("chunk never became entity ticking")); finish(); return;
        }
        BlockState[] saved = new BlockState[6];
        String old = null;
        Block oldCached = null;
        boolean carpet = Boolean.getBoolean("n3.expectCarpet");
        try {
            expect(TickThread.isTickThreadFor(level, ROW) && TickThread.isTickThreadFor(level, STRUCTURE), "fixture owner");
            for (int i = 0; i < 5; i++) saved[i] = level.getBlockState(ROW.offset(i, 0, 0));
            saved[5] = level.getBlockState(STRUCTURE);
            Block[] blocks = {Blocks.STONE, Blocks.AIR, Blocks.STRUCTURE_VOID, Blocks.DIRT, Blocks.GOLD_BLOCK};
            for (int i = 0; i < 5; i++) level.setBlock(ROW.offset(i, 0, 0), blocks[i].defaultBlockState(), 2);
            level.setBlock(STRUCTURE, Blocks.STRUCTURE_BLOCK.defaultBlockState(), 2);
            if (carpet) { old = CarpetSettings.structureBlockIgnored; oldCached = CarpetSettings.structureBlockIgnoredBlock; }
            check("default", () -> { if (carpet) set("minecraft:structure_void"); capture(false, List.of(), "0=minecraft:stone,1=minecraft:air,3=minecraft:dirt,4=minecraft:gold_block"); });
            if (carpet) {
                check("stone", () -> { set("minecraft:stone"); capture(false, List.of(), "1=minecraft:air,3=minecraft:dirt,4=minecraft:gold_block"); });
                check("airSourceNull", () -> { set("minecraft:air"); capture(false, List.of(), "0=minecraft:stone,3=minecraft:dirt,4=minecraft:gold_block"); });
                check("reset", () -> { set("minecraft:structure_void"); capture(false, List.of(), "0=minecraft:stone,1=minecraft:air,3=minecraft:dirt,4=minecraft:gold_block"); });
                check("malformedFallback", () -> { set("minecraft:stone"); set("Bad Id!"); capture(false, List.of(), "0=minecraft:stone,1=minecraft:air,3=minecraft:dirt,4=minecraft:gold_block"); });
                check("unknownFallback", () -> { set("minecraft:stone"); set("rules5:unregistered"); capture(false, List.of(), "0=minecraft:stone,1=minecraft:air,3=minecraft:dirt,4=minecraft:gold_block"); });
                check("explicitStone", () -> { set("minecraft:stone"); capture(true, List.of(Blocks.AIR, Blocks.DIRT), "4=minecraft:gold_block"); });
                check("explicitAir", () -> { set("minecraft:air"); capture(true, List.of(Blocks.AIR, Blocks.DIRT), "0=minecraft:stone,4=minecraft:gold_block"); });
                check("rejectMalformed", () -> reject("Bad Id!"));
                check("rejectUnknown", () -> reject("rules5:unregistered"));
            } else {
                expect(!classPresent("carpet.CarpetServer"), "Carpet must be absent in base");
            }
        } catch (Throwable error) { fail("setup", error); }
        finally {
            try {
                if (carpet && old != null) { set(old); CarpetSettings.structureBlockIgnoredBlock = oldCached; }
                for (int i = 0; i < 5; i++) if (saved[i] != null) level.setBlock(ROW.offset(i, 0, 0), saved[i], 2);
                if (saved[5] != null) level.setBlock(STRUCTURE, saved[5], 2);
                names.forEach(level.getStructureTemplateManager()::remove);
                world.removePluginChunkTicket(0, 0, this);
            } catch (Throwable error) { fail("cleanup", error); }
            finish();
        }
    }

    private void capture(boolean direct, List<Block> exclusions, String expected) {
        expect(TickThread.isTickThreadFor(level, ROW), "capture owner");
        Identifier id = Identifier.fromNamespaceAndPath("rules5", "capture_" + serial++);
        names.add(id);
        boolean result;
        if (direct) result = StructureBlockEntity.saveStructure(level, id, ROW, SIZE, true, "rules5", false, exclusions);
        else {
            StructureBlockEntity entity = (StructureBlockEntity) level.getBlockEntity(STRUCTURE);
            expect(entity != null, "real placed structure block entity");
            entity.setMode(StructureMode.SAVE); entity.setStructureName(id);
            entity.setStructurePos(ROW.subtract(STRUCTURE)); entity.setStructureSize(SIZE);
            result = entity.saveStructure(false);
        }
        expect(result, "native capture returned false");
        var template = level.getStructureTemplateManager().get(id).orElseThrow();
        expect(template.getSize().equals(SIZE), "native size changed");
        expect(template.palettes.size() == 1, "native palette count");
        Map<Integer, String> states = new TreeMap<>();
        for (var entry : template.palettes.getFirst().blocks()) {
            expect(entry.pos().getY() == 0 && entry.pos().getZ() == 0, "relative position changed");
            expect(states.put(entry.pos().getX(), BuiltInRegistries.BLOCK.getKey(entry.state().getBlock()).toString()) == null, "duplicate capture position");
        }
        String actual = states.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).collect(java.util.stream.Collectors.joining(","));
        expect(actual.equals(expected), "palette actual=" + actual + " expected=" + expected);
    }

    private static void set(String text) throws InvalidRuleValueException {
        CarpetServer.settingsManager.getCarpetRule("structureBlockIgnored").set(null, text);
        expect(CarpetSettings.structureBlockIgnored.equals(text), "actual rule setter did not publish text");
    }
    private void reject(String value) throws Exception {
        set("minecraft:structure_void");
        try { CarpetServer.settingsManager.getCarpetRule("structureBlockIgnored").set(MinecraftServer.getServer().createCommandSourceStack(), value); }
        catch (InvalidRuleValueException expected) { expect(CarpetSettings.structureBlockIgnored.equals("minecraft:structure_void"), "rejection changed rule"); return; }
        throw new AssertionError("command source accepted invalid block id");
    }
    private boolean classPresent(String name) throws Exception {
        try { Class.forName(name, false, getClass().getClassLoader()); return true; }
        catch (ClassNotFoundException expected) { return false; }
    }
    private void check(String name, Checked test) { try { test.run(); passes.add(name); getLogger().info("RULES5_CHECK_PASS " + name); } catch (Throwable error) { fail(name, error); } }
    private void fail(String name, Throwable error) { failures.add(name); details.add(name + "=" + error.getClass().getName() + ":" + error.getMessage()); getLogger().log(java.util.logging.Level.SEVERE, "RULES5_CHECK_FAIL " + name, error); }
    private void finish() {
        String text = "RULES5_" + (failures.isEmpty() ? "PASS" : "FAIL") + " count=" + (passes.size() + failures.size()) + " failures=" + failures.size() + "\nfailed=" + String.join(",", failures) + "\npassed=" + String.join(",", passes) + "\n" + String.join("\n", details) + "\n";
        try { Files.writeString(Path.of("carpet-rules5-result.txt"), text); }
        catch (Exception error) { getLogger().log(java.util.logging.Level.SEVERE, "result write failed", error); }
        getLogger().info(text.trim());
    }
    private static void expect(boolean value, String message) { if (!value) throw new AssertionError(message); }
    @FunctionalInterface private interface Checked { void run() throws Exception; }
}
