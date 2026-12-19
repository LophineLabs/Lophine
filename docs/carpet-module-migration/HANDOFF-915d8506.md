# Carpet on Lophine 26.3 after 915d8506

This audit follows the 34 classes left out of the module at `915d85065f32014ab62c128a949bf4ef5b0bdc3a` on `exp/new-module-framework-test`. It covers the server import of Fabric Carpet `c6d48ab48551f28d367cfcce8a948414c2ca5f74` against Folia `b5c780830a3987889675871592c76668f37d88cb`. The additional modules, client classes and import blacklist are unchanged. Patches 0027 through 0039 supply the imported changes. One shared [ConfigManager](../../lophine-server/src/main/java/me/earthme/luminol/config/ConfigManager.java) fix serializes command and default permission publication for both the base and full builds. New tests live under [checks](checks/).

The [source patches](../../lophine-server/extra-module/carpet/source-patches/) and [module sources](../../lophine-server/extra-module/carpet/src/main/) are the durable files. The generated `extra-module/fabric-carpet` checkout is disposable after export. The [test record](HISTORY.md) gives the observed results and scope.

## Operator notes

- Both launchers default to the full server. To start the base server, put `-Dmorninggloryclip.disableModule=carpet` **before** `-jar`. Remove it to enable Carpet again. Stop normally between launches.
- `movableBlockEntities` and `fastRedstoneDust` still default to false. Let moving containers finish before switching the entire module off or migrating the world to a server without this implementation. Keeping the module loaded and changing the rule allows a transfer already in progress to finish.
- `/profile health <ticks>` and `/profile entities <ticks>` use windows of 20 through 24,000 global ticks. Regional elapsed time is summed across owners. Parallel work can exceed wall time. `/perf start` records about ten seconds unless stopped with `/perf stop`. Its ZIP under `debug/profiling` includes global tick time, completed region work, between-tick work, memory and available process CPU samples. The default permission level is 4. The live `perfPermissionLevel` rule accepts 2 or 4.
- `/clone` retains the native syntax, filters, strict mode and overlap rules. Source and destination must be loaded, in the same dimension, and covered by a single owner with a 32-block physics margin. Plain console requests can be sent to that owner. Player commands and synchronous result consumers must already be there. In-flight pistons are refused before the first write.
- `/reload` and `/minecraft:reload` require the vanilla permission and both Scarpet command permissions. They reload loaded Scarpet apps and persist data pack selection for the next restart. Live data pack registries and Bukkit plugins stay in place. Test app changes in a disposable world. Missing files, invalid syntax and active tasks prevent retirement. A later initialization failure attempts to load the prior source. Earlier script side effects and external resources cannot be rolled back by that fallback.
- `relight(x,y,z)` requests a Starlight rebuild of a resident chunk. True acknowledges admission. Owner publication and client packets follow asynchronously. The Java bridge exposes a completion future. The caller can cancel its own view without cancelling the lighting work.
- **`reset_chunk` changes world data.** Use a disposable world or a verified backup. It requires owner-level permissions and Scarpet execution access. It supports 1 through 8 resident, entity-ticking chunks on one owner in an unmodified flat world with structure generation disabled, fixed biome and no carvers, features, custom populators or fluid layers. Modified biomes, blending, pending upgrades, entities, block entities, POIs, saved chunk plugin data, fluids and unsupported generators refuse the batch. The server block modification limit still applies. A direct owner call returns the affected chunk and restored block counts. The server console gets a queued count followed by the actual result. A queued count alone does not establish success.
- Restore uses an independent `ProtoChunk` produced by the flat generator. It keeps each live Moonrise holder in place. All targets pass validation before writes. The owner restores changed states with native heightmap and light updates, then clears scheduled ticks and block events for those chunks and resets inhabited time. A failed block write rolls back earlier matching writes in reverse order. Crash recovery and arbitrary plugin interventions are outside this guarantee. Ordinary noise terrain, decorated worlds and live holder replacement remain unsupported.
- An app that mutates shared state in several steps should use Scarpet's `synchronize()`. Independent regions can call a global app at the same time. Callbacks execute on the current player or entity owner. Global and dimension tick callbacks have global command contexts and confer no local entity or chunk ownership.

## The 34 original entries

The numbers are the earlier audit IDs. A class can be covered through an existing owner or a different backend without loading that class. The [registration list](../../lophine-server/extra-module/carpet/src/main/resources/META-INF/lophine/module-mixins.list) references ten strict configurations. Their package-qualified entries contain 152 of the 166 imported classes and 14 local classes.

| ID | Imported class | Disposition and effective path |
| --- | --- | --- |
| 112 | `ServerPlayer_scarpetEventMixin` | Enabled. Statistics use the accepted increment. Death follows Paper cancellation. Successful placement distinguishes death respawn, dimension travel and same-world migration. |
| 89 | `PlayerList_scarpetEventsMixin` | Enabled. Live registration, player apps, reference retirement on exit and failed removal, and global resource refresh. Folia reuses the player at respawn. |
| 67 | `LivingEntity_scarpetEventsMixin` | Enabled. The common Paper damage path emits both sides of PvP once. Consumption reuses Paper's cancellation branch. The local jump adapter was retired with its owner checks retained. |
| 94 | `Player_scarpetEventsMixin` | Enabled. Collision, admitted attacks, interaction cancellation and permanent vehicles. |
| 106 | `ServerGamePacketListenerImpl_scarpetEventsMixin` | Enabled. Owner-scheduled chat decisions stay in the ordered chain. Both command paths, player inputs, hand and menu actions preserve acknowledgements and corrections. |
| 79 | `PersistentEntitySectionManager_scarpetMixin` | Enabled on Moonrise `EntityLookup`. Only successful admissions emit events. Disk loads and transfers are distinguished from first admission. |
| 69 | `MinecraftServer_coreMixin` | Supplied by the existing local lifecycle. A second registration would repeat startup and tick callbacks. |
| 71 | `MinecraftServer_scarpetMixin` | Supplied by the local server bridge. One tick per loaded standard dimension on the global cadence. Manual whole-server ticks and direct registry replacement remain unavailable. |
| 72 | `MinecraftServer_tickspeedMixin` | Enabled on `RegionizedProfiler.Handle`. Reads the existing paired timers without storing state on a shared no-op handle. |
| 13 | `BoundTickingBlockEntity_profilerMixin` | Covered by 72 through the paired `tileEntityTimingId` inside the real ticker. |
| 21 | `ChunkMap_profilerMixin` | Covered by 72 through `PROCESS_UNLOADS`, which encloses Moonrise unload processing and autosave. |
| 102 | `ServerChunkCache_profilerMixin` | Covered by 72 through `SPAWN_TICK`. Patch 0026 remains the sole spawn-cycle tracker. |
| 103 | `ServerFunctionManager_profilerMixin` | Inactive. Folia omits the vanilla function tick. This migration does not start running data pack functions on the global thread. |
| 31 | `DefaultRedstoneWireEvaluator_redstoneMixin` | Enabled. The calculation bridge checks ownership. |
| 98 | `RedstoneWireBlock_fastMixin` | Enabled. Default wire updates can select Paper's per-region turbo queue. Explicit Eigencraft, Alternate Current, experimental evaluation and Bukkit current changes retain their paths. |
| 62 | `Level_movableBEMixin` | Enabled. A local `LevelChunkMixin` substitutes the original block entity in the native factory during a scoped placement. |
| 81 | `PistonBaseBlock_movableBEMixin` | Enabled. Revalidate container identities, viewers, source and target ownership, paired chests and blocks scheduled for destruction after the piston event and before extraction. |
| 84 | `PistonMovingBlockEntity_movableBEMixin` | Enabled. Save `carriedTileEntityCM` across rule changes. Omit inventory from client updates. Consume once on normal landing, early finish or destruction. |
| 16 | `ChestBlock_customStickyMixin` | Enabled. Both halves must agree on block, facing and connection. A blocked partner stops the move. |
| 19 | `ChunkHolder_scarpetChunkCreationMixin` | Enabled on `NewChunkHolder` to validate resident chunk, entity and POI data. |
| 22 | `ChunkMap_scarpetChunkCreationMixin` | Enabled for the restricted flat reset above. General regeneration cannot safely replace all three Moonrise storage streams. |
| 58 | `LevelEntityGetterAdapter_scarpetMixin` | Enabled on Moonrise's entity lookup. Enumerates a single owned slice. |
| 126 | `ThreadedLevelLightEngine_scarpetChunkCreationMixin` | Enabled. The request uses an identified ticket, the area-dependent queue, both available light engines and owner-side publication. |
| 36 | `DynamicGraphMinFixedPoint_resetChunkInterface` | Superseded by the Starlight backend. Its vanilla graph invokers are unused. |
| 56 | `LayerLightSectionStorage_scarpetChunkCreationMixin` | Superseded. Starlight derives the vertical section range from the dimension. |
| 55 | `LayerLightEngine_scarpetChunkCreationMixin` | Superseded. No vanilla layer removal request is needed. |
| 59 | `LevelLightEngine_scarpetChunkCreationMixin` | Superseded. Starlight selects the available block and sky engines. |
| 127 | `ThreadedLevelLightEngine_scarpetMixin` | Superseded. Its fixed-height reset loop would miss valid sections. |
| 23 | `CloneCommands_fillUpdatesMixin` | Enabled. All native executors pass through the ownership gate. The command carries its update setting to the owner. |
| 78 | `PerfCommand_permissionMixin` | Enabled. Live permission checks and a dedicated global metrics recorder. |
| 99 | `ReloadCommand_reloadAppsMixin` | Enabled. The global queue serializes reloads and waits for player-owned close and start callbacks. |
| 17 | `ChunkAccess_warningsMixin` | Inactive upstream. Suppressing normal generation warnings would change diagnostics. |
| 53 | `Ingredient_scarpetMixin` | Empty upstream class. |
| 125 | `TheEndGatewayBlockEntity_creativeNoClipMixin` | No executable injection in the imported source. |

## Repeating the offline checks

Use a trusted, already extracted full 26.3 test distribution. The directory contains `versions/26.3/lophine-26.3.jar` and `libraries`. These checks use JDK 25. The [PowerShell wrapper](checks/Check-Carpet.ps1) reads that directory and compiles the probe in a temporary directory. It never starts or modifies a server.

```powershell
.\docs\carpet-module-migration\checks\Check-Carpet.ps1 -RuntimeDirectory $extractedFull
.\docs\carpet-module-migration\checks\Check-Carpet.ps1 -RuntimeDirectory $extractedFull -TransformedClasses $exportedClasses
```

[ProfileProbe](checks/ProfileProbe.java) uses synthetic timestamps to check nested timers, a worker spanning two windows, late stops, and the resource gate. One hundred paired rounds exercise two worker threads. The idle allocation figure is diagnostic and varies with the JVM.

[ConfigPublicationProbe](checks/ConfigPublicationProbe.java) runs in its own JVM. It registers eight test configurations and drives startup finalization and one hundred comment refreshes. All 808 callbacks must run on the calling thread, one at a time. This checks scheduling. The runtime test separately inspects the actual command tree and permission defaults.

The optional [Transformed](checks/Transformed.java) check expects a `.mixin.out/class` directory from an isolated full run with `-Dmixin.debug.export=true` and loaded targets. It reads class files with the JDK Class-File API and checks the Mixin provenance of executable methods on the expected targets. Interface bridges can have zero direct calls in their own class. Neither the number of methods nor the number of bytecode call sites establishes how many times a callback actually fired.

## Maintaining this layer

Use JDK 25 and the checked-in Gradle wrapper. Check the Git state of the main tree and every generated tree before importing. `importExtendRepos` replaces generated checkouts. ComfreyWeight 1.0.6 also makes the exporter depend on import, so preserve the generated commits before running it. In the isolated export checkout the explicit task was `:lophine-server:rebuildExtendSourcePatches -x :lophine-server:importExtendRepos` with its repository filter set to `carpet`. Only the new patch files were retained. Patches 0001 through 0026 keep their original metadata and bytes.

Reimport in an independent checkout and inspect the Carpet applied count in the log. The task can exit successfully despite a rejected patch. Compare every Java and resource path, the resulting tree, and the intermediate patch trees. Retain `required: true` and `defaultRequire: 1`. Keep generated checkouts, worlds, plugin binaries, dependency caches and test credentials outside the main repository.
