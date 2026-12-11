# Nearby Carpet fake-player inventory with GCA controls

Checkpoint based on `30907fd8`, 2026-12-11. Restore the former GCA six-row layout, equipment/offhand and action buttons with Folia ownership checks and item conservation. Automatic checks passed, and the operator authorized submission after interacting with the isolated test server. Individual visual/button outcomes were not separately reported; this authorization is not recorded as a complete manual checklist pass.

## Layout and behavior

The native chest menu now has six rows. Its 54 top slots contain 41 distinct real inventory slots and 13 virtual controls:

| Raw slots | Contents or control |
| --- | --- |
| 0 | Stop actions; right-click sorts inventory |
| 1–4 | Helmet, chestplate, leggings, boots |
| 5 | Toggle attack every 12 ticks |
| 6 | Toggle continuous attack; right-click attacks once |
| 7 | Offhand |
| 8 | Toggle continuous use; right-click uses once |
| 9–17 | Select hotbar slot 1–9; right-click first toggles sneak, second closes the fake player's screen |
| 18–44 | Main inventory 9–35 |
| 45–53 | Hotbar 0–8 |

The title includes the fake player's sprite and display name. Buttons show translated names, status and hints. Item-moving inputs cannot activate or acquire buttons, including creative cloning, number/offhand swaps, shift-click, drop, pickup-all and dragging. A held cursor prevents control activation.

Only empty-main-hand access to a connected, live fake player within eight blocks on the same owning region is admitted. This restores neither remote/offline/ender inventory editing nor the deferred Leaves bot module. The default-off `openFakePlayerInventory` rule and four fake-player lifecycle Mixins remain.

## Safety and ownership

Armor slots reuse native placement, max-one and binding-curse pickup checks. The armor write defers native equip notification until the complete click or drag has committed. Pending drag refund state is cleared before notifications, and the menu rechecks ownership and identity after callbacks. An invalid old menu cannot close a newly opened replacement menu. The existing drag-event hook retains immediate native cursor refund before Folia detaches a viewer.

Shift transfers use explicit physical-slot ranges; icon slots never enter native merge ranges. The simple sort reorders independent stack copies, retains components, preserves the selected hotbar slot and over-max stacks, and excludes equipment/offhand. It does not merge stacks or reproduce the old deep shulker comparator.

Native ActionPack gains three small APIs: action lookup, continuous-state lookup and direct one-shot execution. Right-click one-shot preserves an installed continuous action. Toggle-off removes the action, rather than scheduling the old UI's extra one-shot. The old same-tick double-click heuristic is omitted so distinct rapid controls remain predictable. Native action internals can invoke plugin callbacks; this UI revalidates when the action returns and does not claim a general rewrite of those internals.

## Persistent scope

Source patch `0018-carpet-fake-player-inventory.patch` owns the native rule, fake interaction and bounded ActionPack APIs. The full-only ORG helper and scoped drag Mixin are directly maintained module sources. Thirteen button translations are added to English, Simplified Chinese and Traditional Chinese. No Clip or Weight changes are included.

## Validation status

- The four-row baseline reached the real native interaction/open path, then failed specifically on 36 top slots instead of 54. Cleanup restored the rule and retired both fixture players; normal stop exited 0. The final frozen 48-case probe repeated the same semantic baseline RED.
- A first baseline fixture could not load because its plugin manifest named the wrong Java package; it was corrected before the meaningful RED run. Right-once and sort fixture expectations were corrected to the agreed immediate-action and registry-name ordering semantics. These are fixture corrections, not reported production failures.
- The first new-runtime run passed 36 observations before a fixture failure: switching the viewer to survival for binding/attack tests cleared its flight flag. Returning to creative did not restore it, so the viewer fell from Y110 to Y96.75 while the target stayed at Y110. Saved NBT confirmed the distance failure. The fixture now restores its original flight and velocity immediately after each mode test. Production code and the runtime artifact did not change. Failed evidence remains local.
- JDK25 base/full compilation, Paperclip packaging and `verifyLangFiles` passed in 7m12s. All18 source patches replayed; all three native postimages matched, with ActionPack differing only in Git's LF/CRLF normalization. Original17 patch files remained byte-identical. Both Chinese files cover all1656 language keys.
- The corrected frozen48 probe passed every case, with restored rule, verified fake-player retirement and normal stop exit0. Cases include all41 mappings, armor placement/max-one/binding checks, offhand swaps, real attack damage and shield use with continuous-action preservation, hotbar/sneak/stop/sort,104 blocked icon-input attempts, native cancelled mixed drag, postcommit equipment-event invalidation, a committed armor drag with cursor remainder, and replacement-menu preservation. The mapped prior29 cases retain range, migration, death, disconnect, committed-drop and reentrant-drag checks.
- Prior codec35, player25 and general101 checks passed on the same full runtime:209 automatic checks including the focused48. Actual codec transforms remain client2/server1. Enabled/disabled/reenabled runs matched full/base/full, all stopped normally with exit0 and no force termination. Base contains no Carpet module classes/resources; full retains15 strict PREINIT configurations and62 registered classes (32native/30custom).
- Independent source and final evidence reviews found no confirmed blocking defect. Real-client logs confirm repeated logins to the isolated server, the differing client Carpet version warning, and the operator changing the fake player to survival. The operator then authorized submission. Individual GCA control/visual outcomes were not independently logged or supplied as a completed checklist. TPSBar was enabled only in the isolated server's runtime configuration; that configuration is excluded from the source submission.

## Frozen artifact

- Launcher: `Lophine-30907fd8-fake-gca-test.jar`, SHA256 `AFD44E4BC0186D6BBFC8D8E708A80D45A4205A8524FFC56026EAB6394AF71211`.
- Full runtime: `5F3AB6E99162DAFEE7712C5720FE4688CC4534906529307512D0CA62EC5BB91F`.
- Base runtime: `50450E75149EB90D1869714C2B17C43B35457D3B53E1F962804C49BE4D31E578`.
- Accepted probe: `35379524510728A7584F97B7A1A086A6EFFCF8186992B0798044DDFE4CEC91A7`.

See [scoped records](records/fake-player-gca-20261211.json) for runtime/probe bindings and check scope.

Full logs, fixtures, failed evidence and binaries remain local. AI assisted implementation, diagnosis, probes, documentation and independent review; the operator performed real-client interactions and authorized publication. Runtime configuration, worlds, raw logs, probes and JARs are excluded from the source submission.
