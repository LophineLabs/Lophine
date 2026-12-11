# Native payload codec migration

Follow-up to `d1045f110b35cae97f450fc19cd031c34ee0cb5c`, 2026-12-11. Publication to the existing experimental branch was authorized after focused manual testing.

## Intended scope

Replace `player.ClientboundPayloadMixin` and `player.ServerboundPayloadMixin` with the imported `carpet.mixins.CustomPacketPayload_networkStuffMixin` in existing source patch0007. Its original global factory injection would change unrelated callers, so this adaptation targets only the two packet classes and their static initializers: clientbound gameplay/configuration and serverbound inbound.

Preserve a copied ArrayList with one appended server-safe Carpet payload, original registration order/collision behavior, native/Leaves fallback and immutable caller lists. There is no global factory hook, recursive codec construction, deduplication or protocol size-limit change. The original native interface becomes an abstract class because its targets are classes. The unused recursion marker list is not introduced into the old representation.

## Injection count tradeoff

One shared handler is applied separately to two target classes. `require=1, expect=1, allow=2` permits the current client2/server1 matches. It weakens the previous client-specific startup guard: a future client with only one call could still satisfy the annotation. Exact current counts must therefore be checked in transformed bytecode and the three real stream tests. Mixin `expect` is a debug lower bound, not an exact equality. This is explicitly not described as an exact2 client startup assertion.

## Validation progress

Before production changes,35 frozen baseline codec checks passed and the server stopped normally, exit0, no forced termination. They cover the three public packet streams, Carpet compound/null NBT, client Brand and inbound raw Brand behavior, unknown payload bytes, decode limits and oversize encode behavior, malformed data, unrelated factories, fallback identity, duplicate collision, input list semantics and the actual Leaves Jade handshake route.

The fixture creates no entities and balances all allocated/released buffers. Its `fixtureRetired=true` means no entity fixture existed; it is not a claim that an entity retirement path was tested. Packet-local input lists cannot be directly inspected through a public hook; original local-list preservation is additionally established from the injected copied-list bytecode. Codec testing does not establish socket framing, all NBT inputs, every Leaves protocol or real client interoperability.

The replacement passed the same35 frozen codec cases. Actual Mixin-exported classes were disassembled: clientbound has two original factory calls and two injected handlers; serverbound has one of each. Each copied-list handler allocates one ArrayList and appends the headless payload. Generic-factory negative cases remained unchanged.

Complete JDK25 base/full compilation, Paperclip packaging and language checks passed in6m48s. All17 source patches reimported; the processed base and native postimage matched the prepared history. Only0007 gained source changes; the other16 patches retain their original content and all authors/dates were preserved. The packaged registry contains14 configs,29custom+32native=61. Both old codec classes are absent and base contains no Carpet module classes/resources.

The previous25 player/network checks and101 general/item/XP/flight/structure checks passed with the same frozen probes. Enabled/disabled/reenabled runs matched full/base/full hashes and all stopped normally, exit0, no forced termination. A post-run summary copy initially used the runtime directory instead of the101 runner's evidence archive; the archived101 PASS summary was checked and copied, without rerunning or changing production behavior.

Default outer diff whitespace checks report required blank patch-context markers; direct source checks passed and patch checks passed with only blank-at-eol excluded. No patch context was stripped to suppress the report. AI assisted the implementation, tests, diagnosis, documentation and independent review. This is not complete Carpet feature acceptance. Focused real-client checks were subsequently performed as recorded below.

## Focused manual client checks

On 2026-12-11, the operator connected with Carpet client26.3+v260915. `/carpet` displayed the rule categories before and after a voluntary reconnect. Logs confirm `creativeFlySpeed 2` then `1`; the operator reported completing the flight test, without an independent client speed measurement.

The fresh isolated config initially disabled Jade. After enabling only `function.protocol.jade.enabled` and restarting the same artifact, the operator screenshot showed the young sheep's `Growing time: 18m 57s`. This establishes the focused Jade entity-data path, not every Leaves protocol. No codec, Mixin or server exception appeared in the two manual-session logs. The client/server Carpet version-label warning remained visible. The requested fake-player inventory rule is absent from this experimental runtime and is outside this codec change.

Both manual runs stopped normally, exit0, without forced termination. The final Java process exited and port25594 was released. Manual setup, logs, screenshot evidence supplied in chat and shutdown receipts stay local; the manual checks did not change production source.
## Local artifact and receipts

- File: `Lophine-d1045f11-native-codecs-test.jar`
- Launcher SHA256: `889E87ABABDDEFC3A2219C17FAD866EE0AC9FE17D4A953BC9748055A10337B9C`
- Full SHA256: `BDDF9B7239CF97C1D1D331B53F0D6E4EB07596971706555670CCD63A48E875C3`
- Base SHA256: `A2A051D2566F6354FE9D7DD4CB548B13957279657B622B76092E00642B3F2161`

See [scoped records](records/native-codecs-20261211.json) and [the remaining29-class inventory](REMAINING_CUSTOM_MIXINS.md). Full binary probes, actual transformed classes, worlds and logs stay in the local task workspace and are not claimed to be uploaded. Only the scoped source, configuration and documentation belong to this checkpoint; runtime artifacts and diagnostic tools are excluded.
