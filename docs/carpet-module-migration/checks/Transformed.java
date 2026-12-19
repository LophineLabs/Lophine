import java.lang.classfile.Attributes;
import java.lang.classfile.AnnotationValue;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.attribute.RuntimeVisibleAnnotationsAttribute;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/** Verify the provenance of executable methods without loading any game class. */
public final class Transformed {
    private static final String MERGED = "Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;";
    private static final Map<String, String> EXPECTED = new TreeMap<>();

    private final Map<String, Integer> methods = new TreeMap<>();
    private final Map<String, Integer> calls = new TreeMap<>();

    private static void nativeMixin(String mixin, String target) {
        EXPECTED.put("carpet.mixins." + mixin, target);
    }

    private static void localMixin(String mixin, String target) {
        EXPECTED.put("fun.bm.lophine.carpet.mixin." + mixin, target);
    }

    static {
        nativeMixin("ServerPlayer_scarpetEventMixin", "ServerPlayer");
        nativeMixin("PlayerList_scarpetEventsMixin", "PlayerList");
        nativeMixin("LivingEntity_scarpetEventsMixin", "LivingEntity");
        nativeMixin("Player_scarpetEventsMixin", "Player");
        nativeMixin("ServerGamePacketListenerImpl_scarpetEventsMixin", "ServerGamePacketListenerImpl");
        nativeMixin("PersistentEntitySectionManager_scarpetMixin", "EntityLookup");
        nativeMixin("MinecraftServer_tickspeedMixin", "RegionizedProfiler$Handle");
        nativeMixin("DefaultRedstoneWireEvaluator_redstoneMixin", "DefaultRedstoneWireEvaluator");
        nativeMixin("RedstoneWireBlock_fastMixin", "RedstoneWireBlock");
        nativeMixin("Level_movableBEMixin", "Level");
        nativeMixin("PistonBaseBlock_movableBEMixin", "PistonBaseBlock");
        nativeMixin("PistonMovingBlockEntity_movableBEMixin", "PistonMovingBlockEntity");
        nativeMixin("ChestBlock_customStickyMixin", "ChestBlock");
        nativeMixin("ChunkHolder_scarpetChunkCreationMixin", "NewChunkHolder");
        nativeMixin("ChunkMap_scarpetChunkCreationMixin", "ChunkMap");
        nativeMixin("LevelEntityGetterAdapter_scarpetMixin", "EntityLookup");
        nativeMixin("ThreadedLevelLightEngine_scarpetChunkCreationMixin", "ThreadedLevelLightEngine");
        nativeMixin("CloneCommands_fillUpdatesMixin", "CloneCommands");
        nativeMixin("PerfCommand_permissionMixin", "PerfCommand");
        nativeMixin("ReloadCommand_reloadAppsMixin", "ReloadCommand");
        localMixin("RegionScheduleHandleMixin", "TickRegionScheduler$RegionScheduleHandle");
        localMixin("LevelChunkMixin", "LevelChunk");
    }

    private void inspect(ClassModel target, String shortName) {
        var declared = new HashMap<String, String>();
        for (var method : target.methods()) {
            if (method.code().isEmpty()) continue;
            var annotations = method.findAttribute(Attributes.runtimeVisibleAnnotations())
                    .map(RuntimeVisibleAnnotationsAttribute::annotations).orElse(List.of());
            for (var annotation : annotations) {
                if (!annotation.className().equalsString(MERGED)) continue;
                for (var element : annotation.elements()) {
                    if (!element.name().equalsString("mixin")
                            || !(element.value() instanceof AnnotationValue.OfString value)) continue;
                    String mixin = value.stringValue();
                    if (!EXPECTED.containsKey(mixin)) continue;
                    if (!EXPECTED.get(mixin).equals(shortName)) throw new AssertionError(mixin + " on " + shortName);
                    methods.merge(mixin, 1, Integer::sum);
                    declared.put(method.methodName().stringValue() + method.methodType().stringValue(), mixin);
                }
            }
        }
        // A bridge implemented on a target can be called through an interface from
        // another class. Its direct same-class count may legitimately be zero.
        for (var method : target.methods()) {
            if (method.code().isEmpty()) continue;
            for (var element : method.code().get()) {
                if (!(element instanceof InvokeInstruction call)
                        || !call.owner().asInternalName().equals(target.thisClass().asInternalName())) continue;
                String mixin = declared.get(call.name().stringValue() + call.type().stringValue());
                if (mixin != null) calls.merge(mixin, 1, Integer::sum);
            }
        }
    }

    private void report() {
        int count = 0;
        int sites = 0;
        for (var entry : EXPECTED.entrySet()) {
            String name = entry.getKey();
            int merged = methods.getOrDefault(name, 0);
            int callers = calls.getOrDefault(name, 0);
            count += merged;
            sites += callers;
            System.out.printf("%s -> %s  methods=%d  sameClassInvocations=%d%n", name, entry.getValue(), merged, callers);
        }
        var absent = new TreeSet<>(EXPECTED.keySet());
        absent.removeAll(methods.keySet());
        if (!absent.isEmpty()) throw new AssertionError("Missing transformed methods: " + absent);
        System.out.println("TRANSFORM PASS " + methods.size() + " mixins, " + count
                + " merged methods, " + sites + " same-class call sites");
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Expected the Mixin debug export class directory");
        var check = new Transformed();
        var files = ClassFile.of();
        try (var paths = Files.walk(Path.of(args[0]))) {
            for (Path path : paths.filter(f -> f.toString().endsWith(".class")).toList()) {
                String shortName = path.getFileName().toString().replace(".class", "");
                if (EXPECTED.containsValue(shortName)) check.inspect(files.parse(path), shortName);
            }
        }
        check.report();
    }
}
