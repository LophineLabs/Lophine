# Native creative flight and structure ignore migration

Local checkpoint, 2026-12-11. Baseline: `5047610a9f1af39be607f493b68534c89bf5e26f`.
Weight `045dee1ba5ab0fc17e9596dd693d42214c8b0700` was built, tested and published to the local Maven repository. Clip remains `ab183ac8dfaca405b0770f134285158a72f73699`.
Focused manual acceptance of these three migrated behaviors is complete; see the progress below.

## Persistent implementation

| Removed custom mixin | Reused native mixin | Owning source patch |
| --- | --- | --- |
| `rules4.CreativeFlySpeedMixin` | `carpet.mixins.LivingEntity_creativeFlyMixin` | `0014-carpet-local-rules-fourth-batch.patch` |
| `rules4.CreativeFlyDragMixin` | `carpet.mixins.LivingEntity_creativeFlyMixin` | same patch |
| `rules5.StructureIgnoredMixin` | `carpet.mixins.StructureBlockEntity_limitsMixin` | `0016-carpet-structure-ignored-rule.patch` |

The native flight handlers retain the existing player/flying/airborne predicates, one volatile rule snapshot, exact injection descriptors and `require/expect/allow=1`. The following Paper `AIR_DRAG_MODIFIER` computation remains intact. The upstream portal restriction is omitted because the previous implementation did not enable it.

The structure handler retains dynamic string parsing, invalid/null/unknown fallback to `STRUCTURE_VOID`, caller ignore entries, deduplication and original-list identity when already present. It does not activate the upstream structure-size injections or depend on the cached ignored-block field.

The empty rules4/rules5 JSON configurations and their manifest rows were removed. Both native classes are registered once in `carpet-native-rules.mixins.json`. There are now 13 configurations and 62 registered mixins: 34 custom, 17 native rules and 11 native accessors. Five remaining custom classes are conditional migration candidates; the other 29 retain compatibility or bridge contracts and are not a simple rename backlog.

The generated feature history was edited in an isolated local clone, preserving the authors and dates of all 17 patches. Only 0014 and 0016 changed. Export used `:lophine-server:rebuildExtendSourcePatches` with the importer excluded while preserving those edits; the normal build then reimported all 17 patches. Both resulting native sources matched the intended postimages.

## Build and runtime evidence

- Weight scanner/packaging focused tests and `publishToMavenLocal`: passed.
- Latest baseline `applyAllPatches`, full `createPaperclipJar` and `verifyLangFiles`: passed.
- Replacement base/full compilation and language verification: passed. Final repackaging passed after removing two stale, unregistered JSON files from the generated resource output; tracked source did not need another change.
- Unmodified baseline and final replacement: the same five frozen probe JARs passed 101/101 checks each: regression 10, item 21, XP 23, flight 25, structure 22. Both servers stopped normally with exit 0 and no forced termination.
- Enabled, disabled and reenabled runs passed. Runtime hashes matched full/base/full respectively. The base archive contained no Carpet module classes or Mixin resources.
- Independent read-only production-diff review found no defect. This is a focused migration review, not approval of every Carpet feature.

An initial baseline F04 failure was a fixture error: `Player.getSpeed()` reads `MOVEMENT_SPEED`, whereas `LivingEntity.setSpeed()` writes a different field. The corrected fixture explicitly sets, verifies and restores the attribute while retaining the original 0.2 assertion. The failed run and correction evidence were preserved; production code was not changed to satisfy that test.

Default outer `git diff --check` reports canonical single-space blank context lines in the generated patch files. Direct sources passed the normal check; patch checks passed with only `blank-at-eol` disabled. Actual added Java lines were reviewed separately. Patch context was not stripped or corrupted to suppress these reports.

## Final local artifact

`Lophine-5047610a-native-flight-structure-test.jar`

- Launcher SHA256: `2A13E99838E7EA6F72098135582BC6762F60B7924633C73150035FD4D99C9840`
- Full SHA256: `A03904825288AA730F47F5E4F19B3865FBF29040DE1D8028FE81BEE7A585DA39`
- Base SHA256: `063265EF780A12120468B2AD7544515A92253F409F6D9590C6A7B0E3F0748FE5`

The local evidence folder is `validation/native-three-20261211` in the task workspace, outside the source checkout. It contains build logs, frozen manifests, baseline/replacement receipts, module matrix, independent review, the complete 34-class inventory and manual instructions. These local probes, runtime worlds and binary artifacts are not claimed to be committed alongside this document.

## Manual boundary

A fresh loopback-only server was started with the final runtime and no test plugins. `/carpet`, `/script run 1+1` and `/execute anchored eyes run script run 2+3` returned the expected settings, 2 and 5. The user's real-client results are recorded below.

The two creative flight rules are described upstream as client-side settings. Server fake-player/NMS behavior was checked automatically; a vanilla client showing unchanged movement after a server rule edit is not evidence of a regression. Visible speed/drag changes require a compatible Carpet client and rule synchronization. Both speed and drag have been confirmed by the user. Structure GUI save/load also passed the ignored-stone check below. No new structure-limit or portal behavior was introduced.

### Manual progress

The user installed a Carpet client and confirmed that creative flight speed changed as expected, then confirmed normal flight drag behavior. This confirms both visible flight behaviors for that client setup.

For structure testing, initial attempts selected size detection without saving; a later sample accidentally contained only red wool. Neither attempt counted as a feature pass. After resetting the isolated fixture, GUI save at 11:36:05 and load at 11:36:34 succeeded. The user screenshot shows target red wool, birch planks and gold. The actual saved 3x1x1 NBT contains only wood at x=1 and gold at x=2, omitting stone at x=0. This verifies ignored-stone save/load while preserving the preexisting target block. The default-rule restoration branch was covered automatically but not separately repeated manually.

Four earlier read-only `execute if block` console diagnostics raised a null regional world-data error from the global thread. Those failed queries were preserved as diagnostic errors, not accepted as block-state evidence. Fixture reset used the native `setblock` command's region task dispatch; no production code was changed for this diagnostic issue.

The three focused manual checks are accepted; this does not establish complete Carpet compatibility. The test server stopped normally at 11:37:11 (Asia/Shanghai), exit 0, no forced termination; its process exited and loopback port was released.

## Published records

See [the remaining custom mixin inventory](REMAINING_CUSTOM_MIXINS.md) and [the structured test receipts](records/native-flight-structure-20261211.json). Local binary/runtime evidence remains outside this source checkout.
