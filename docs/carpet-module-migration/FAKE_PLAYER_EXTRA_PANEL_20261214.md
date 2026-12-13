# Nearby fake-player extra control panel

Follow-up to `0a53d1e5`, 2026-12-14. The operator approved the bounded three-row GCA extra panel and accepted the real-client test, then authorized submission to the existing `exp/new-module-framework-test` branch. The original tested source and runtime evidence are retained below; maintainer updates through `aeb65662` are integrated before publication.

## Interaction and layout

The existing default-off `openFakePlayerInventory` rule and empty-main-hand interaction now select an immutable menu mode when opened:

| Interaction | Menu |
| --- | --- |
| Ordinary right-click | Existing six-row inventory, 54 top slots and 90 total |
| Sneak + right-click | Three-row extra panel, 27 top slots and 63 total |

Releasing sneak after opening does not change the active menu. Extra slot0 toggles the target's actual sneaking state; slot1 toggles native continuous JUMP; slot26 requests native fake-player disconnect. Slots2–25 are inert red stained glass placeholders. State icons use the structure-void/barrier models, with translated labels and a translated target-name title. The local reference is installed GCA `2.12.10-mc26.3+build.105`; resource packs may render these models differently.

The extra panel exposes no real target inventory or ender slots. All27 top slots reject item writes, removal, creative cloning, swaps, shift transfers, throws, pickup-all and drag placement. Only ordinary left/right pickup with an empty cursor activates a control. Bottom inventory operations continue through native handling; extra-mode shift transfer is inert. No ender-chest or custom-command subsystem is added.

## Ownership and conservation

Both modes retain same-world, connected/live, at-most-eight-block and both-entity-owner admission. The existing drag-event Mixin, pending-cursor refund and stale-menu protection are reused. Extra mode omits equipment snapshots and notifications because it has no real equipment slots. Main-mode inventory/armor/offhand mappings remain unchanged.

Quit uses captured native close components rather than blindly calling `closeContainer`: both that method and the CraftBukkit close-event helper reread the current menu after callbacks, which can consume a newly opened replacement. The extra control dispatches the captured close event, checks viewer ownership/current-menu identity, sends the original close ID and invokes idempotent native removal/refund. It checks identity again before transferring the captured view and completing the native close epilogue. This second boundary also covers a full-inventory refund whose drop listener opens another menu. Deferring the transfer until after refund avoids duplicate registration in the default crafting viewer list.

Access is checked again after callbacks before the target's existing owner-scheduled disconnect request. No target state is read after that request. Callback invalidation can abort quit while still allowing safe cleanup. The native fake-player lifecycle and its one-tick scheduled disconnect are unchanged. Jump Off removes the continuous action, consistent with the six-row controls; it does not schedule the legacy UI's extra one-shot jump.

## Persistent scope

Changes are limited to the existing full-only `FakePlayerInventoryMenu` helper and five keys in each of English, Simplified Chinese and Traditional Chinese. All18 source patches remain byte-identical, including owning patch0018; no native source, Mixin, Clip or Weight change is needed.

## Validation

- The preserved six-row runtime reached a genuine native sneaking interaction and opened top54/total90. The final frozen probe records this isolated shape mismatch as semantic RED; all admission prerequisites and fixture retirement passed, the rule was restored and normal stop exited0.
- The first source freeze was corrected during independent review: the captured inventory transfer now happens after cursor refund and only while the old menu remains current. The final extra-panel probe checks the default crafting viewer count as well as cursor, dropped-item and replacement-menu conservation.
- JDK25 base/full packaging and language verification passed in7m33s. All18 source patches reapplied, with unchanged native postimages. The three language files have1661 keys and zero Chinese fallback keys.
- Final30 focused cases, unchanged six-row48 and previous161 checks passed (239 automatic checks). Full/base/full activation also passed all three stages. Every automatic runtime stopped normally with exit0 and no forced termination.
- The first30-case candidate run passed29 cases; its eight-block boundary fixture failed because native cursor refund put9 diamonds into the selected main hand. The corrected fixture selects an empty hotbar slot, verifies admission at9/8 blocks and preserves all9 diamonds. Both failed and corrected evidence are retained; production source and runtime were unchanged for this fixture correction.
- The manually tested launcher is `Lophine-0a53d1e5-extra-panel-test.jar` (SHA256 `7F7B936388C1723BD32464460CCD470D1E7241D3488073AD9D144C8BBBD55591`); full runtime SHA256 is `4604110E0A2F74258097753D74917AD9751C56AC7F7E3FC3BB347C58BD725D39`. See [the scoped receipt](records/fake-player-extra-panel-20261214.json) for hash bindings and validation limits.
- The operator reported all tested interactions normal. The uninstrumented client session logged two native `BagTest` disconnects with reason `Killed`, one intervening respawn, no exception stacks or error entries, and a normal `stop` with all worlds and player data saved, exit0. Individual button clicks and visual outcomes were not separately logged. The differing client Carpet-version warning did not accompany a failure.

## Upstream integration

Before publication, the remote branch had advanced by `ae2ca7a2` and `aeb65662`. Fast-forward integration preserves removal of the1000 obsolete `lophine_carpet` language keys per locale and the default-preserving `CarpetAccess` cleanup. This change still adds only five keys per locale. The menu helper's canonical Git blob remains `80d545969c29698536bbe6c91352ff8299d4b202`; checkout newline conversion is distinct from a source change. Integrated artifact hashes and separate regression receipts are recorded under `upstreamIntegration` in the scoped receipt. Human acceptance belongs to the earlier runtime above; a second human test of the integrated artifact is not claimed.

The integrated JDK25 build passed in7m42s, including18/18 source patches and language verification (661 keys per locale, zero Chinese fallback keys). The new launcher SHA256 is `AB0831A11C8A55ADB1B94742F49600BDF54B64B60B636D5F81E42C912ED446EF`; full SHA256 is `C3399E8BAA2CEE89446F3A345F55B43C9D9F3B1EA6A6F0E91CD954E764F6F0C9` and base SHA256 is `BE72DF1B60424C6C5DA85A3BFB13FD3DB32F79460554D8DA3361996C7CC174E9`.

Full logs, probe sources, rejected fixtures and JARs remain local. AI assisted implementation, diagnosis, probes and independent review. Runtime configurations and worlds are outside the source change.
