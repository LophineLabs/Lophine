# Native player bridges checkpoint

Follow-up to `76ec7f575e3e3d539de7a150a89a2968c74c654d`, 2026-12-11. It preserves the active behavior while replacing three custom mixins with their imported Carpet origins.

## Implementation

| Removed custom class | Native replacement | Existing owning patch |
| --- | --- | --- |
| `fakeplayer.mixin.ServerPlayerMixin` | `ServerPlayer_actionPackMixin` |0010|
| `player.ServerCommonPacketListenerMixin` | `ServerGamePacketListenerImpl_coreMixin` |0007|
| `player.ServerGamePacketListenerMixin` | `ServerGamePacketListenerimpl_connectionMixin` |0007|

All native names above belong to `carpet.mixins`; the lowercase `impl` in the receive class is the upstream spelling. The blacklist now imports that original source. The other two payload codec mixins remain unchanged.

The action pack keeps its original native storage, constructor-return initialization and tick-head update. The existing volatile invalid-reference flag and interface methods remain. Native public `actionPack` storage replaces the old private `carpet$actionPack`; this is a reviewed visibility/name difference, with no direct in-tree consumer. Unrelated Scarpet event mixins are not enabled.

The Connection bridge targets the common superclass that actually owns the final field, preserving both configuration and game listener coverage. It does not add the native class's extra logout callback. Payload reception retains `PacketUtils` rescheduling, then the explicit player-owner assertion, dispatch and cancellation. Non-Carpet payloads continue down the existing path.

The 17 source patches retain their authors/dates; only0007 and0010 gained native changes. No repair patch was added. A strict PREINIT native-player configuration registers the three classes once. Current registry:14 configurations,31custom+31native=62. Retained custom sources were checked against the previous inventory and are unchanged.

## Validation and boundaries

- Frozen new baseline probes: action pack10 and network15 checks passed on the previously accepted runtime. Its production sources match76ec7f57 despite the artifact's5047610 build label.
- Replacement: the same25 checks passed; the prior101-case suite also passed. Runtime servers stopped normally with exit0, no forced termination.
- Module enabled/disabled/reenabled checks passed, matching the full/base/full runtime hashes and normal exit0 in all three runs.
- Complete JDK25 base/full compilation, Paperclip packaging and language checks passed (5m43s). All17 patches reimported; processed native base and all three source postimages matched the prepared history. Packaged old classes are absent; base has no Carpet module classes/resources.
- Independent source, fixture and runner reviews were performed. Two pre-runtime runner issues (late completion advancing after abort, invalid kill after failed process start) were corrected and the exact failure cases rechecked. They were external test harness changes, not server changes.
- Probes use registered disposable fake players, actual native tick/listener paths, owner-thread replies, restoration of original providers/listeners/membership and owner verification of world entity retirement. Missing fixtures and cleanup failures reject PASS.
- The network oversized-command test deliberately bypasses the wire envelope to test the command gate; it does not claim oversized network acceptance. Receive cancellation is source/compiled-annotation audited because the existing common fallback is a no-op for Carpet and reply counts alone cannot prove cancellation.
- The operator reported normal manual behavior. Logs confirm real-client Carpet handshake, settings/script feedback and fake-player spawn, movement, stop, sneak, unsneak and deletion without related errors. This manual log does not separately record reconnect, rule-speed editing or same-name respawn; those are not claimed as independently log-verified steps. Automated and manual results do not establish complete Carpet compatibility.

## Local artifact and evidence

`Lophine-76ec7f57-native-player-bridges-test.jar`

- Launcher SHA256: `4ED758383362C5D705C7212EBE9239375E956184014E582B570BE01380642E8E`
- Full SHA256: `79E08AE0A5D85CEF026C902A724A34108E7931D6C3432C23F9825BCF745FE54F`
- Base SHA256: `2292004890852EBA4E39B51F5E8589A80E6CF6A4EE9060ACFADE54E484569C38`

Raw local evidence is kept in the task workspace under `.superpowers/sdd/native-player-three-20261211-plan`, then archived to `validation/native-player-three-20261211`. It is not claimed to be uploaded. The remaining inventory is31custom classes, with only the two packet-codec mixins still classified as conditional native migration candidates. The remaining29 retain bridge, threading, Paper event or rule-semantic contracts.

Scoped structured receipts are in [records/native-player-bridges-20261211.json](records/native-player-bridges-20261211.json). They distinguish the baseline25, replacement25, prior101, module matrix and real-client evidence/limits. The remaining inventory is [listed separately](REMAINING_CUSTOM_MIXINS.md).

Implementation, diagnosis, probes, documentation and read-only reviews were AI-assisted. Real-client operator acceptance is recorded separately when completed.

A fresh loopback manual server was started after automated validation. The actual runtime hash matched the final full artifact, zero plugins were loaded, and console Carpet settings / script2 / anchored-script5 checks passed. After operator acceptance it stopped normally at13:22:56 (Asia/Shanghai), exit0, no forced termination; the process exited and port25594 was released. Independent final review found no blocking issue within the stated scope.

