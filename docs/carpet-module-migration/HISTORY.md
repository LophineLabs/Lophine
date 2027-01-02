# Remaining Carpet migration ledger
Plan: <WORKSPACE>/CARPET_REMAINING_PLAN.md

## Preserved completed stages
- Base/full compile and two-stage binary pipeline; four-case lifecycle/module toggle matrix passed before this batch.
- Full historical inventory: 589 origin/path rows, 398 targets, 1434 hunks, 443 historical Java source records.

## Current integration batch
- 10 local rule mixins: native disabled baseline and 11 missing enabled behaviors established RED; GREEN pending.
- Player protocol: codec/native placement RED, targeted compile; command admission review fixed by explicit correlated rejection pending full native-safe implementation.
- 8 Scarpet native interfaces: 9 native checks established RED; GREEN pending.
- 45 historical helper dependencies restored annotation-only, exact provenance verified, joint javac and helper probes pass. Dormant helpers are not migrated rules.
- First combined createBundlerJar compile passed (1m55s); does not establish Mixin injection or behavioral success.

## Review findings and implementation choices
- Piston admission must fail entire resolve on denied/unloaded reads; obsidian sentinel alone may silently detach sticky neighbors. Fix in progress, side/back tests required.
- Ruling: clientCommand remains explicitly rejected with correlated error until native preprocessing/rate limiting and scoped output capture are implemented; do not execute commands through a security bypass. Compatibility cost: remote Carpet command UI not functional yet; normal Minecraft commands unaffected.
- Scarpet callbacks require owner snapshot, script-runtime decisions, and owner validation/replay. Do not gate by a global monitor; root and continuation worker port historical actor design.
- Ruling: retain all E-drive working artifacts and logs because user forbids commits/GitHub and needs local progress. No skill cleanup removes this only record.

## Ownership / shared interfaces
| Work item | Owned files | Shared boundary / ruling |
|---|---|---|
| Rules | imported carpet/lophine/rules, rules resource | Root exports0006, native ownership checked before piston reads |
| Protocol | imported player, network, Logger/Registry | Root exports0007; no direct arbitrary script callbacks |
| Scarpet bridges | imported scarpet | Root exports0008; continuation worker may replace menu implementation |
| Aux helpers | direct full-only carpet-module Java | Root wires full-only source root; no hooks until behavior tested |
| Continuation | separate package/helpers, menu bridge | No unsafe shared VM execution; coordinate lifecycle and ScreenValue edits |
| Build/config | build.gradle.kts.patch + applied, module manifest | Root only; one Gradle process; export imported edits before destructive import |

No main repository staging, commits, pushes or GitHub activity. All files/caches/runtimes under <WORKSPACE>.

## Integration follow-up
- Initial complete two-stage build: PASS 9m18s, language files1643/1643 zh_cn/zh_tw. First artifact SHA3405FBC3F572F9F2DA622657DCF556EDD0F3577575BE93BB092D004F0EE794F0.
- First actual launch FAILED before bootstrap: MixinExtras0.4.1 casts Redirect.at as AnnotationNode; FabricMixin0.17.4 emits list. Native isolated reproduction gives exact same ClassCastException.
- Local Clip dependency changed to MixinExtras0.5.5, whose official release explicitly fixes FabricMixin0.17.4 Redirect compatibility. Local publication PASS21s; same compiled native TntBlockMixin RED/GREEN compatibility test now passes.
- Refined piston snapshots rule once at resolveHEAD; source-only deterministic RED/GREEN transitions100→12 and12→100 passed.
- Callback-bearing ScreenValue constructor now explicitly rejects before host lookup, listener attachment or opening. Native callback execution remains pending full VM/actor closure.
- Four menu continuation prerequisites copied to full-only direct source; constructor, state validation, one-shot replay, retirement and native receipt fixtures prepared; native server validation pending.
- Patch re-import content hashes:0006–0008 all29 touchedJava files exactly match exported new blob IDs. Existing earlier WorldAccess patch index hash differs after historical whitespace fixing; this predates these29files, not represented as new replay failure.
- Ruling: four freshly adapted continuation files inherit repository/historical licenses; removed unsubstantiated MIT SPDX claims from staging before import. No author permission to relicense inferred.
- Next eight rules have nativeRED probe; maxEntityCollisions OFF baseline currently fails, so that fixture must be repaired before interpreting its enabled failure.

## Batch1 actual native validation (complete subset)
- Corrected launcher SHA D1A15AEB200C0BF71A81D8EB201A05871B6D3B19066B0AABC259D92138173732.
- Rules16/16 PASS (native Paper cancellation, OFF+ON, unloaded sticky rear/lateral denial, reload+same resolver, default unchanged); normal exit0.
- Player native lifecycle/HI-HELLO/codecs/rule sync/reconnect/memory/logger metadata PASS; command payload still explicit rejection in this artifact.
- Scarpet9/9 actual native field/interfaces PASS. Menu read-only listener snapshot only, not UDF callbacks.
- Native menu continuation3/3 PASS: actual registered player/native menu snapshot and invalidation, pre-open callback rejection, actual button packet replay exactly once. Pure helper decision/retirement tests separate.
- Menu fixture corrected twice: real entity registry establishes ownership; real EmbeddedChannel and Bukkit inventory view fulfill native tick/close contracts. Production ownership checks retained.

## Batch2 actual native validation and review
- Sourcepatch0009 adds8rules via9mixins; compiled/exported/reimported; initial native10/10 PASS artifact SHA35DBE9C91B1FE734FD481E44182632417688E7683DC57E670FF2BB327EA817A1.
- Final lifecycle4matrix full/disabled/same-dir switched disabled/full all PASS, normal exits/noERROR. Full576 Carpet classes, base0; runtimeSHA matches compile artifacts.
- Added review regressions produce exactly2 expected native RED failures: explicit collisioncap10 above Paper8; plugin-created ping event explicitMOTD preserved.
- MOTD now scoped to native PaperServerListPingEventImpl constructor. Collision uses operation snapshot and positive configured cap for all3 native budget reads; bounds candidates only when cramming disabled. Cramming enabled keeps native complete query because passengers can hide non-passenger threshold in bounded prefix.
- Ruling: preserve native cramming query over historical bounded max(cap,cramming) prefix. Cost: enabled cramming retains full collision candidate scan; avoids suppressing legitimate damage in mixed passenger crowds. Actual mixed-passenger health regression not yet executed.
- Forceload direct-field defensive clamp restored1..20,000,000.
- Client native-command admission staged6files+state/scope tests; exact-source permissions preserved. ReviewP1 silent-error capture assigned fix beforeactivation. Pending nativeRED/GREEN, no claim active yet.
- Fakeplayer native spawn/tick/kill/save migration and five additional Scarpet interfaces now separate staged work; no source overlap, no parallel Gradle processes.

## Current continuation checkpoint
- Root applied 0010 fake lifecycle and0011 five entity/native bridges. All11source patches reimported and build4 PASS3m44; strict namespace validator51Mixinclasses PASS. LocalClip2296class files byte-identical; two-patch full/base chain PASS.
- Build4 SHA FB92EEBA5AE3B47C7C44E352CE29B42A395E6379D36B548EA5C2EAFC85D6E712 is a diagnostic artifact, not a completed functional release.
- Native command admission now truly executes through preprocessing/source/rate accounting, but standard ServerPlayer output has a native PacketSendListener callback, so callback-preserving transport capture missed it. Actual native fixture returned correct numeric result but lacked output list.
- Fix in build5: high-level ServerPlayer.sendSystemMessage injects at NEW system-chat packet, after acceptsSystemMessages and before transport listener registration. Existing callback-bearing low-level sends remain native. Strict descriptor/count1 and same-listener/overlay scope retained.
- Native fake GREEN advanced through executor rejection, duplicate admission, separate-region command coordinates and closed command-block reply, then RED at initial ACK. Native movement baselines needed resetPosition before actual teleport accept handler. Fix in0010 SHA BA9A6EB9B7B678A2FCFD9C7887F2DEBD641F9BDC65B7C64A24A823A5C1004E09; building5 now.
- Five extra bridges enforce TickThread entity owner before exposing/mutating native state. Probe mobs/horses registered and cleaned up; targeted compile passed. Formal GREEN pending.
- Captured-only helpers moved out of protected Mixin package: carpet.lophine.command. NativeRED IllegalClassLoadError reproduced before move; static zip namespace regression added.
- Scarpet interpreter/actor runtime lane and logger/HUD delivery are separate active staging tasks. Runtime48expression guests serialize, unlock while awaiting real native tail, epoch rejection and receipt completion unit checks pass; not yet lifecycle integrated.
- No GitHub actions or main-repository staging/commits/pushes. All work and runtime files remain under E drive task root.
## 本轮原生验证与 runtime 首段合入

- batch5 full clip SHA256 D40CB0748EEAF330CA471C35549CB4E7851A8E278D1340C51D765C4B595D308E，构建成功，52项严格 Mixin namespace 检查通过。
- 命令原生验证通过：7个载荷请求、插件预处理取消/改写、权限与原生 source、同步文字捕获、普通/延迟文字不误捕获、非法字符原生踢出事件及调度退役。测试断言修正为6次成功命令回调及结果[1,7,11,13,19,23]；被权限过滤的命令由 Commands.finishParsing 返回 null，原生不会调用结果回调。没有改变生产逻辑去凑计数。
- 假人原生完整探针 FAKEPLAYER_PASS，退出0，无强杀；resetPosition后 native ACK 恢复。日志 logs/carpet-fakeplayer-build5-green-harness.log。
- Scarpet 第二批5接口全部原生通过：command-source/mob-ai/living-jump/breaking-progress/horse-inventory，退出0。
- 0010 staged的3个跨线程热设置改为volatile已合入，等待下一次正式重导入/构建；保持其余既有19个volatile字段。
- 0012 四个 imported 源的 interpreter/host epoch/context与10处循环终止检查已按原文件SHA核对后单独导出；4个direct helper合入。移除未证实的MIT SPDX，沿用仓库许可。公开脚本命令/事件/关闭入口未接管，不能宣称任意Scarpet世界API已线程安全。
- runtime phase1经过root阅读actor锁、真实tail、epoch和异常路径；专项验证包含真实48次UDF更新与循环8→1。原生跨区actor探针等待下一构建。task/task_thread/coroutine仍未迁移，phase2 RED 已复现 task UDF 逃离解释器。
- logger/HUD 暂存仍未交付验证，不合入未完成文件。三个子agent本轮均因workspace credits结束；root继续可独立完成的构建与回归，不反复重试代理。
## 受管任务与日志/HUD首批集成

- batch6正式构建13前的12个source-patch重放成功，产物SHA A597303FF924E0FC94F41DABCF01745D541FDD0E40A0E1D0E0E8CD866CF3B9C4；首段真实跨区actor读取原生PASS，两段SHA链/本地Clip2296类一致/52Mixin namespace及full、disabled、同目录disabled→full矩阵全通过。
- 受管任务第二段已折入0012（维护原有解释器补丁）。独立审查发现混合入口按生产者而非调用者等待的P2；真正双向RED后修复，复核通过，reviewed-green.log八项探针通过。详细验证边界见validation/carpet-runtime/phase2/TRANSFER.md。
- 日志/HUD首批按新功能导出0013：新的owner投递/冻结消息/会话与订阅代数、全局TPS与包计数来源、生命周期新增HUD发布入口。其增加了HUD调用而非替换既有生命周期行为，未修改基础MC源。defaultLoggers跨global配置与owner登录读取补充volatile。
- 日志独立源码审查未发现新增P1/P2；旧Registry仍会在monitor内调用扩展注册及可重写生命周期方法，这是继承的局限，不冒充解决。新formatter明确在monitor外。
- 日志真实batch6 RED有12项准确行为失败、两个不同区域和原生Connection读写入口，正常退出；targeted javac、Mojang富文本独立快照与6worker共120万收/240万发计数窗口通过。实服GREEN待build7。
- build7编译/打包中，所有13个source-patch重放成功。未启用mobcaps、hopper counter、Scarpet HUD或TNT/explosion/trajectory的原生producer注入。
- build7正式构建成功，SHA256 A272CE10AA14487D1E50B2338ECD8F26EE0A2A3F78FC036B83F97B2C52033221，53个严格Mixinnamespace、本地Clip2296class逐字节与两段补丁SHA链验证通过。
- 同一task→BlockActor真实Folia探针从batch6失败(0)转为batch7 PASS，两个不同区域返回95/95，正常stop退出0。
- 跨区日志/HUD实服GREEN通过（真实chat owner、富文本冻结、会话与订阅代数、Global TPS/packet共享窗口、插件API footer与清除），正常stop退出0。日志logs/carpet-logger-build7-native-green-harness.log。
## 第三批局部规则与完整双段重建

- batch7完整四轮启动/禁用/同目录切换矩阵全部通过：full615个Carpet类，base0，新增检查覆盖fun/bm/lophine/carpet、模块mixin资源和assets隔离。玩家协议HELLO、规则同步、重连、memory、nullable logger订阅回归也通过。
- 第三批3条规则原生RED精确5失败，5项原有兼容行为通过。独立复核无P1/P2。ItemEntity继承thunderHit覆盖与historical一致；TNT仅指定constructor RETURN改初速度，保留一发原生RNG、动量移除优先。TNT非null owner与xo/yo/zo保留仅有源码证据，探针未直接断言。
- 已核对FREEZE哈希、应用精确3个volatile字段、导出0014，并注册严格rules3 config。build8运行完整nested base+full构建，不跳过基础端。所有工作E盘，不提交GitHub。
- 已保存关闭协调精确审计CARPET_CLOSE_COORDINATOR_PLAN.md；现有stopPart2在halt和保存之后，不能当新actor关闭的起点。先实现不接native入口的freeze/receipt前置，避免未完成actor被伪标记完成。
## 2026-12-05 继续与阶段核对

- 已复核build7四轮模块矩阵全部完成，full615类、base0类与资源helper隔离；无需重跑相同未变更产物的相同测试来冒充新进度。
- 当前正在运行build8完整nested base/full，不使用-x compileBaseServerJar；14个sourcepatch均重放。第三批规则独立复核正式无P1/P2，等待full产物原生GREEN。
- 关闭下一段仅暂存freezeOrdinary与CloseScope真实receipt前置；不接native stop，不伪造超时完成。假人自动名册下一段仅在validation暂存，尚未宣称可用。
## build8完整验证完成与phase3集成

- 完整nested base/full构建成功(6m4s)，batch8 SHA7B8AB64314658C1413AD91277FD95C27A554AE80777EE2B67EC07B9E33D6D6A4。新base SHA F1E0143D550F175909F70CA19948D58495631506C16BBB94B90D0750A37F5CE2，0个Carpet类及模块helper/resources。
- 第三批3规则10项原生GREEN、55严格Mixinnamespace、本地Clip2296class、两段SHA链、76个latest源postimage哈希、3语言文件1643key验证均通过。规则测试出现外部Minecraft服务连接超时WARN，但无需外部玩家的本地探针及正常退出均成功；不是隐藏错误。
- batch8四轮full/disabled/同目录disabled→full全部通过，full617类，运行SHA匹配，退出0，无强杀。
- phase3只集成已冻结并独立复核的ScarpetInterpreter与CloseScope两direct源；未改3个overlap，不需要重导0012，也未启用native stop gate。root独立重跑11项Java探针通过。missingAPI RED证明新API缺失，不冒充历史行为bug。两future只报告真实quiescence/actualprovider receipts；没有超时伪造成功。
- build9打包中；nativefreeze baselineRED正在测试batch8，再用build9验证。phase4 closing授权与Context/task身份在独立validation暂存，尚未接入。
- 假人resident自动恢复baseline对照真实两次启动：种子+真实dat保存通过，重启缺失按预期失败；均正常stop退出0。尚未实现自动名册GREEN。
- build9已打包，SHA B5D26DF7669E07404127B72607B76194BE4A0DA4665C95995C5CCFDC9A372207，两段SHA链与55Mixin通过。新nativefreeze运行95/95、freeze=true且正常退出0，但不能把该路径称无问题：日志出现cooperative sleep取消被Expression报Unexpected exception，已记录行为RED并加严runner要求。phase4writer和reviewer已接收，修复后重跑，不掩盖真正native错误。
## build9冻结检查与phase4/名册联合集成

- batch9 SHA B5D26DF7669E07404127B72607B76194BE4A0DA4665C95995C5CCFDC9A372207，nativefreeze返回95/95和freeze=true且退出0，但正常取消打印意外异常，未视为最终通过。runner已加严，无该错误才能GREEN。
- phase4实际Expression+Log4j appender复现该错误。修复保留真实native/RuntimeException/Error，仅生命周期失效转为ExitStatement；活跃脚本自愿interrupt仍执行sleep可选表达式，已关闭执行不运行该表达式。
- phase4增强了fixture：真实SharedConstants/Bootstrap初始化、failed()拒绝LinkageError/AssertionError并限定已知取消/准入异常、FixtureFailureProbe验证守卫。此前旧未bootstrap的泛化negative PASS存在初始化异常误满足的局限，已明确记录，不拿它代替最新证据。
- 最新phase417个真实bootstrap探针全部退出0且有显式PROBE_RUNNER_PASS，独立复核无P1/P2，三生产源hash绑定后集成。Context/CarpetContext合入既有0012，runtime direct文件保持full-only；未启用真正native关闭gate。
- 假人名册7Java与2owningpatches/descriptor/3localecomments经独立复核无P1/P2，root严格重放实际14个补丁且全部7源匹配。置入0005与0010，未新增覆写修复patch。保留historicalkey/defaultfalse，仅支持clean restart；native成功文件替换receipt作为保存证明，旧dat不算成功。
- build10正在完整nested base/full联合重建（语言注释是共享资源，重新构建base）。结束后按顺序测：干净取消freeze、授权closing guest→task→BlockActor、resident seed/resume/disabled、原有假人生命周期与最终开关矩阵。至今未操作GitHub或主服务器。
- root再次严格重放当前14个联合补丁，全部7个名册源匹配。将0013生命周期重叠文件的index/hunk偏移元数据重基到更新后的0005上，归一化语义比较确认没有改变任何源码增删；生成源码未变。当前0006～0014的80个latest文件postimage哈希全部匹配，证据logs/carpet-batch10-source-replay-hashes.json。
- root独立重跑17个真实bootstrap探针完成，日志logs/carpet-runtime-phase4-root-verified.log含17显式marker及PHASE4_VERIFY_PASS；并非仅引用worker结果。
## 第10批实服结果与配置桥接缺口

- batch10完整nested base/full构建成功(7m31s)，SHA46AC285EDA92EB9C2ED32098BEA303F133DA4F9D1B33081EB40ADCE5A9414680。新base SHA78C8A0A35964056331B7E4F23D6DAAFE8624832E6C00661D4ADEF4D3EC8209E5；56个Mixinnamespace、base0类/模块helper资源隔离、本地Clip2296class、两段SHA链、3语言1643keys均通过。
- 严格nativefreeze GREEN：95/95;freeze=true，无Unexpected Scarpet错误，正常退出0；nativeclosing授权root封口后task跨区读取GREEN：95/95;closing=95，正常退出0。这是受控Java协调入口实证，不代表完整native stop gate已启用。
- 名册seed保存PASS，resume没有恢复，后续disabled未执行；保留该FAIL，不宣称名册完整。根因读取代码与实际Jar确认：FakePlayerResidenceConfig.class存在，但CarpetConfigHooks.class不存在。CarpetAccess静态反射缓存null，使ConfigManager根本不注册lophine_carpet，TOMLtrue未载入，故未写出名册。
- 已新增full-only direct CarpetConfigHooks，INSTANCE实现默认ConfigsInstanceHooks，激活真实genericloader；独立复核无P1/P2，默认路径/转换/回调保留。增强名册探针先验证桥接与实际开关，失败会产生ROSTER_FAIL config marker而非异步静默throw。build11正在编译打包，配置与恢复必须重新实测，不能只凭源码宣称修复。
- phase5三direct源已按冻结hash集成，19个bootstrapped probes与独立复核通过，原生featureabsenceRED在batch10正常stop退出0。新Global/Entity只读actors尚待11原生GREEN，没有removal/provider/gate声称。
- 第四批局部规则nativeRED真实15项中5项准确缺失、10项native兼容通过，正常退出0。三条creativeFlySpeed/creativeFlyDrag/placementRotationFix正在validation/carpet-rules4实现；xpNoCooldown跨实体/事件/修补/合并的完整语义另列待办，未偷换成局部toggle。
- batch11构建成功，SHA F90577300EAF647E4FA2A41A6965C4A13E477585FDB012FF84CA347E97AC4898，实际Jar同时存在FakePlayerResidenceConfig与CarpetConfigHooks；56Mixin及两段SHA链通过。
- 新只读Global/Entity actor真实Folia GREEN：两个区域的actualExpression结果11/10、全局worldhandle list不可变、marker true/false、owner fixture discard后stale scheduler明确失败且真实完成、owned cleanup/ticket释放均通过，无Scarpet意外错误；退出0。
- 配置桥接新增适配器源码复核无P1/P2；名册11三阶段从fresh目录启动，增强探针验证真实已加载开关，结果仍待实测。

## batch11 收尾与第四批规则构建

- batch11 名册 seed/resume/disabled 三阶段全部 PASS，真实配置桥接/开关、native 数据保存恢复、死亡/移除排除与 disabled 名册 hash 不变均通过，正常 stop 退出0，无强杀。读写失败的 batch10 记录保留，不覆盖历史。
- batch11 四轮 full/disabled/同目录切换全部 PASS，full627、base0，runtime SHA 匹配，日志 logs/carpet-batch11-lifecycle-matrix.log。
- 第四批三个规则的独立审查无 P1/P2，已合入严格 Mixin 及 full-only manifest。0015 用独立临时 index 导出新增文件真实 blob metadata，比较去除 index 行后的语义差异完全相同；主仓库 index 未动。
- 0006～0015 最新83文件 postimage 全部匹配。batch12 正在 fast full 构建，复用已验证且本次未改的 base；仍须 SHA 链和真实 GREEN，未提前把规则数记为24。
- 按 subagent-driven-development/verification-before-completion 继续既有计划；phase6 窄范围 marker removal 仅暂存，不接 native stop、不运行并行构建。所有工作留 E 盘。
## batch12 GREEN 与精确 marker provider 集成

- batch12打包3m44s成功，SHA185000B767AAFC1278BDD54533B552D38D91838AEA0CF761C780D7C3BDD63459。第四批3规则15/15 native GREEN，正常stop退出0；累计24局部规则/51检查，不包括xpNoCooldown或全部TNT。
- 假人生命周期回归PASS；full/disabled/同目录disabled→full四轮均PASS，full630/base0，runtime SHA一致。59严格Mixin、Clip2296字节一致、SHA链、83源内容通过，证据logs/carpet-batch12-*及carpet-rules4-native-green-*。
- phase6 exact ArmorStand removal provider FD5F3E3B601E6AA674DBD5A923AD75B16437C667B32B70F0AD77596A0AB2CE7F，经独立生产审查无P1/P2，27个native源hash一致；20个bootstrap探针/21零退出结果。root独立marker boundary探针PASS。
- 已复制单个full-only direct包私有helper，不改源patch或生命周期。真实native featureabsenceRED进行中；native fixture review发现publishguest后observer注册失败可能提前释放ticket/host的P2，writer在validation修复并复核，生产provider不受该fixture缺陷影响。未宣称实际NMSprovider已GREEN。
## phase6 对照与验证器修正

- package-private生产provider复核仍为CLEAN，fd5f3冻结不变。native fixture P2已修复：实际guest完成回调先登记，再注册可失败的observer/watchdog；调度拒绝只记录FAIL，不取消真实guest/child、不提前释放ticket或关闭host。新增实际CompletableFuture顺序回归先RED后GREEN，独立复核CLEAN。
- 测试runner文件锁问题在E盘小fixture真实复现，退出后先Flush/Dispose日志writer再读；不是服务器或生产provider错误。第一次nativeRED实际退出0但runner退出1，保留为失败记录。
- 修正后nativeRED-r2完整PASS：仅准确ClassNotFoundException carpet.lophine.runtime.MarkerRemoval被识别为featureabsence；服务器正常初始化、stop退出0，无强杀。日志logs/carpet-marker-removal-native-red-r2-harness.log。
- 冻结nativeprobe JAR SHA2616600C0F821452A0685EC448685D4CDA288104AD4E0FA300C54031C0E8735C，runner E0A5E1B2A5A7E34AA8F20B90B933D34D540383522040FAEDE48945198BAA1E96。等待build13用同一probe实际GREEN。
## batch13 原生 readiness 诊断（尚未 GREEN）

- batch13构建3m21s成功，SHA D64AEB7F3803BEB36ACC5625C12F95FC733D804894824F4644B607E3CC592D98；59严格Mixin、full632/base0、Clip2296字节、两段链、83源内容通过。
- 第一次真实nativeGREEN失败在guardedBoundary fixture组合断言，尚未进入真实queuedprovider；正常stop退出0不等于行为PASS。日志logs/carpet-marker-removal-native-green-harness.log与对应console保留。
- 证据：防移除guard真实生效；spawn后entities tl=0/v=false；EntityLookup.get(id/UUID)会mask不可访问实体，而hasEntity查询原始map。先冻结原probe2616600C，添加不改变断言和就绪条件的before/after逐flag诊断，02C68FDD probe-r1独占fresh server进行中。不修改生产fd5f3，不跳过terminal检查。
- 下一局部规则XP只读审计/23核心case规约已冻结并校验25文件hash；正确区分config pin与0131原patch pin。新的独立worker只准备test-firstnativeprobe，未改生产，不宣称XP RED/GREEN。
## phase6 原生完成检查的实际缺陷定位

- green-r3已达到真实entityticking/visible/tickCount>0，guard原断言通过；正式queuedprovider却terminal=false，故不是前序readiness错误。保留logs/carpet-marker-removal-native-green-r3-harness.log。
- 仅测试plugin增加失败路径owner诊断，同batch13再次真实复现：两owner removed=true/reasonDISCARDED，raw ID/UUID map不存在，trackerNull=true，regionEntity/Ticking=false，accessible/loaded=false，retired=true；唯一nullCallback=false。反射显示actualcallback为EntityLookup.NoOpCallback.INSTANCE。
- 根因：Entity.hasNullCallback()仅判别EntityInLevelCallback.NULL，而当前Moonrise移除链设置另一个NoOpCallback.INSTANCE。该provider错误地要求原版singleton，所以实际完整移除仍被拒绝；这是真实适配缺陷，不是正常停服即PASS。
- 最小候选仅3谓词更改：callback精确匹配public Moonrise NoOp；id/UUID用!hasEntity检查底层映射，避免get的visibilitymask假阴性。候选SHA EE916D2CEBC32775C07AB3001017DEDB4E2E87D792ED9891C3C4089BB274384F，位于validation/carpet-runtime/phase6/terminal-fix。targetedjavac+实际boundaryprobe通过，等待独立review；尚未替换live。原fd5f3/历史日志保持不变，不改原生hasNullCallback。
## 最小终态修正已复核并持久集成

- 独立review核验EE916D2C候选，仅3行terminal变化，判定CLEAN。当前Entity.levelCallback及MoonriseNoOp公开，无需新增Accessor/Mixin；所有其他proof与实际receipt/lease保持不变。不修改原生hasNullCallback全局语义。
- 已按旧/new hash锁定复制至full-only直接源码，开始batch14fastfull（base资源未变，复用已验证base）；build日志logs/carpet-batch14-marker-terminal-build.log。普通guard/readiness/featureabsence旧探针保持历史记录。
- 为真实RED→GREEN比较，已恢复经独立复核readinessprobe原字节jar34857298/source61F16582，诊断版本另存native-terminal-evidence。新版使用同一个测试，不删除或放松完成断言。
## batch14 精确 provider 原生 GREEN

- build14成功3m43s，SHA ADF46CC0B344E8DEC31475211ED7BB59797A24B421426F8196A86812525583C2；59严格Mixin、full632/base0、模块资源隔离、Clip2296、两段SHA链和83源内容通过。
- 使用同一已复核readinessprobe 34857298，在fresh两owner(0,0)/(64,64)实测GREEN。真实guest→current owner→discard，guard被防止时明确失败且恢复；正常移除达到完整terminal，原cause=null对应EntityRemoveEvent0、remove-world事件1；事件登记的真实NativeWork child完成前guest保持pending，owned cleanup后成功返回。
- 日志logs/carpet-marker-removal-native-green-batch14-harness.log与-console.log，结果-results.txt；normalstop退出0，无强杀。原batch13 terminal predicate真实RED→最小3行修正→batch14同probeGREEN，不是放松assertion。
- batch14四轮模块矩阵进行中；仍不宣称wholemarker扫描、关闭回调、nativegate或任意plugin async已完成。XP23核心探针准备中，尚无feature运行结果。
## batch14 四轮模块矩阵收尾

- full、disabled、同目录disabled→full四轮全部通过，exit0/Forcedfalse；full原生69F791B47700C636F7B2D125D8E3F03554FC8D4565044556AFAD6730191976D8，base78C8A0A3均与实际runtime一致。full632类/base0且模块helpers/resources隔离。
- 最新完成构建、两段打包/Clip、严格Mixin、源重放、实际provider与模块切换的包为artifacts/Lophine-26.3-Carpet-batch14-test.jar；不称整个Carpet完成。
- XP探针在独立validation准备+复核中，接着在fresh实际服跑23核心case的功能缺失基线，现阶段未把静态审计记作功能RED。
## XP 首次实际原生基线 RED 完整通过

- 使用完整batch14构建与冻结测试jar9E179DA0，fresh目录carpet-xp-red-build14、loopback25594。真实createFake→Bukkit/native UUID+name/world/connection准入→entity owner→真实playerTouch/aiStep；不是未注册player或模拟目标函数。
- 全23核心结果完整：22native中11FEATURE_RED（T03,T04,T08,T10,T11,T13,T14,T15,T16,T19,T20）、11兼容PASS；T23仅STATIC_CONFIG_RED(field must be volatile)，不是native功能RED。独立原生XP/count/delay/damage/P/C/M/X/R oracle匹配；actualruntime69F791...与预期对应。normalstop exit0、无强杀，runner返回EXPECTED_NATIVE_RED。
- 日志logs/carpet-xp-native-red-build14-harness.log与validation/carpet-xp-probe/runs/carpet-xp-red-build14。O01～O11未实现，未宣称全owneredgecoverage。
- 独立review指出GREEN证明力度P2：只验证P/C/R边界不能证明M/X逐份交错。writer正在最小强化精确eachorbtrace，重冻结后fresh重复RED，不修改生产去凑计数。旧基线保留。
## XP 严格事件顺序基线与下一实现

- 独立复核P2已关闭，测试每orb使用完整List.equals，含P,C,M,X,M,X,M,X,R逐份修补/发XP顺序。新sourceC047BDE2、JAR4CE617C561447A01439D91D4F7CC6BDFB826DCAFC721EB64865210D811AAC1E9与旧probe分别冻结。
- fresh carpet-xp-red-build14-r2实际完整EXPECTED_NATIVE_RED，11FEATURE_RED+11兼容PASS+T23static1，23ID和原生数值/事件oracle及真实runtimehash均匹配。exit0/normalStoptrue/Forcedfalse。日志logs/carpet-xp-native-red-build14-r2-harness.log，验证JSON位于validation/carpet-xp-probe/runs/carpet-xp-red-build14-r2/validation.json。
- XP实现worker只在validation/carpet-xp-rule暂存完整两入口+volatile，尚未合入live、不宣称GREEN；新增循环owner边界与精确事件顺序保留。
- phase7只读扫描设计PLAN.md已冻结94920DCE。先实现独立async actual OwnerCall前置的stageA，不接scanner/gate；另worker在validation/carpet-runtime/phase7a暂存，保持root单Gradle/server。
## XP 持久集成与batch15构建

- 实现经独立review boundedCLEAN，6staging/6replay/3patch hash15/15匹配；2Mixins+外包helper+settings1volatile+严格fullonlyconfig/list。
- 初次整合被baseline bytehash防护拦截，尚未写文件；root核实仅liveSettings CRLF/stagedbaselineLF，规范化内容完全相同（normalizedSHA95B488...）。只为已证明CRLF差异增加baseline规范化校验，不忽略语义差异。
- 六文件按hash集成；在生成Carpet repo用E盘独立临时GIT_INDEX_FILE导出0016-carpet-xp-no-cooldown.patch，去index metadata后的语义差异与已评审sourcepatch精确一致，主仓index未动。
- import重放16patch后86个latestsourcepostimage匹配，严格namespace61项通过。batch15打包进行中，尚无核心nativeGREEN。
- 实现边界：Paper拾取取消与冷却原生先行，merged每份真实repair+ExpChange、末份原生；allorbs在非orb后按局部list原顺序执行，无额外RNG。新增循环owner失效取消尾部，但native单份repair内部callback仍是现有边界，补充O测试准备中。
## batch15 XP 核心原生 GREEN

- 构建成功3m25s，clip SHA DFCD49E919E2060170C79CE9510EF77BA462925825575C77DA228A5E7B2B4501；full runtime16B5BB469907C4EC92B98D7E5BFA5C6E9778AAD920F3A62787A3ADDC7555A61F，base不变。61严格Mixin与源postimages86通过，full635，Clip2296字节一致，两段链通过。
- fresh carpet-xp-green-build15，完全同一stricttraceprobe4CE617C5：22native+1config共23全部PASS，CORE_GREEN_ONLY。真实private shadows/locals/四injection实际激活成功，native mending、Paper取消/改值、Merged/all-orbs/精确M-X交错/关闭规则原行为通过；normalstop exit0、无强杀。
- 日志logs/carpet-xp-native-green-build15-harness.log，实际报告test-server/carpet-xp-green-build15/xp-probe-results.json和validation/carpet-xp-probe/runs/...；没有改测试凑GREEN。原14严格RED-r2与本次15GREEN有对应actualnativehash。
- XP新增循环callback/非orb顺序等关键O01/O02/O03/O04/O06/O07独立边界探针准备中，尚不把核心23PASS称XP全覆盖。其他O05/O08/O09/O10/O11仍明确pending，native单份repair内部回调边界未解决。
- batch15四轮模块开关矩阵进行中。phase7a asyncactual-owner仅validation，真实发现的发布后freeze丢ledger/earlydependency复制edge问题仍实现复核中，不混入已通过版本。
- batch15四轮模块矩阵均PASS，full635/base0且可切换，actualruntimeSHA和artifactchain一致，exit0/Forcedfalse；最新已验证核心包与buildmanifest已保存artifacts。不提交GitHub。
## XP 回调与顺序边界实测

- 独立edge测试plugin4EDE1E56044C422CA7336388E634E37E4FBEAA3B823D3BB9B3E2D4D119FBF1E9与13项freeze经审查。review先修正真实nullcause discard不发R的fixture错误，使用native discard(PLUGIN)并精确验证PLUGIN/PICKUP；补逐orbcount防负数相抵。未修改生产凑测试。
- 同probe先batch14 Compare，再batch15 Green：fresh隔离服端口25592。Compare只采集旧行为，不标EXPECTED_RED；新版7边界断言全PASS+2原生单份诊断，EDGE_SLICE_GREEN_ONLY，normalstop exit0无强杀。
- O01真实非orb observer调用super、actualquery混排且非orb触碰先于全部P；O02单颗P取消不阻断其余；O03 C true→false/17、O04 P false→true验证历史动态读点；O06分别M/X回调PLUGIN移除当前orb停止新增XP/count；O07回调移除下一颗时跳过它不重复给分。
- O06-M原生单份内部仍可写入repair damage8，off诊断保留真实结果，不声称修复原生内部callback安全。O05玩家退休、O08跨区teleport、O09独立moduleabsence XP、O10持久化/重启、O11乘客/压力等仍pending。
- 证据logs/carpet-xp-edge-{compare-build14,green-build15}-harness.log与validation/carpet-xp-edge-probe/runs各validation.json/结果。core23GREEN、这7验收和2diagnostic分开统计，不写成32项全功能PASS。
## phase7a 原生验证与打包网络等待

- root独立重跑phase7a联合javac+26真实bootstrap探针全部通过，27零退出/26显式marker；最终verification.json与原冻结manifest44项证据hash恢复一致（运行中finishedfalse为临时状态，未冒称已完成）。
- 按原base/candidate哈希集成两个fullonly direct文件，不改NativeWork/import/sourcepatch，不接scanner/public/event/stop gate。batch16编译与createPaperclipJar已完成；createMorninggloryclipJar卡在自定义HTTP Maven校验，线程dump确认FutureTask.get→HttpClient.send/fetch，不是服务器线程或Carpet代码停顿。offline Gradle不控制该自定义HTTP步骤。
- 已将完整依赖版Paperclip冻结为artifacts/Lophine-26.3-Carpet-batch16-bundled-test.jar，SHA6F49D9FCA1636ED4A28A174AAE1A619AD455D850C012E545C3868832EFE0E08D；本地Clip2296class与两段补丁链/61namespace校验通过，full4BC48DAC35937F857CDEB09FEB7A0E316BFE7B8F16E280F81566946A1B7E9ABF、base78C8...一致。瘦身任务继续等待，未改变源码或伪造cache标记。
- 新原生fixture经独立复核CLEAN，并先修正两个实际fixture race（accepted-before-entered提前seal、scope完成假设viewrelay已完成），受控RED→GREEN留证。jar924B1883D07AB10A8EF13C0537D3A2F0F11375F1928FAD82EC10880116CA9F39。
- batch15 exactNoSuchMethod(readAsync指定signature) absenceRED完整通过，normalstop0/无强杀；同probe bundled16 GREEN：两个真实owners normal+siblingFailure，单guest派A/B，B独立完成，A视图cancel不提前结束actualscope/真实child/Aworldreadlease，3globalticks后释放真实child，精确兄弟失败仍等真实scope，ownedcleanup完成。normalstop0，无强杀。
- 这证明dormant实际回执前置，非allworldlease、全marker扫描或完整native shutdown gate。正在用同full16回归既有closing/native marker；phase7b scanner仅validation实现。
## batch16 原生旧入口回归与验证器文件锁

- 新async原生normal/siblingFailure GREEN后，既有marker provider真实两owner回归也PASS，normalstop0/无强杀，日志carpet-marker-regression-build16-harness.log。
- 第一次closing实服功能95/95;closing=95、正常退出0，但旧Run-NativeRuntimeCheck.ps1在writer尚打开时ReadAllText(strict无意外错误检查)产生同进程文件锁，runner退出1；该次不记完整PASS。备份原脚本后仅加WaitForExit后的Flush/Dispose，AST通过，不改生产逻辑。
- fresh closing-regression-build16-r2已完整PASS，95/95;closing=95、strict无UnexpectedScarpet错误、normalstop0、无强杀。firstFAIL与r2GREEN均保留；不是忽略检查。
- 当前batch16完整依赖版四轮模块矩阵进行中；thin任务仍等待远程Maven HTTP，仅持有一个Gradle，不并行重建。单native server依次运行。
## 文档阶段核对：第16批完整依赖包矩阵完成

- 实读 carpet-batch16-bundled-startup-matrix-results.json，四项 Done/Probe=true、ExitCode=0、Forced=false；运行时 full/base SHA 与前述冻结包一致。更新 CURRENT_STATUS 首页到完整依赖版16，并注明历史段落是当时状态，保留失败证据。
- phase7B交接已到：4候选文件、28 bootstrap 检查与targeted javac通过。仅staging结果；独立review、集成及NMS实测仍待执行，不能等同正式关闭流程已启用。
## 本轮继续迁移：构建日志收齐与phase7B审查

- 收齐session51094：BUILD SUCCESSFUL in20m29s，瘦身移除111库/保留3库；先前计划停止远程检查的动作不作已执行事实。完整/瘦身16运行时full均4BC48...，瘦身SHA24A8B852FA6EA08C9AB714CFBB6C144BAE3AE712484AF496C9D87379772175CC。已重验61Mixin/full637/base0、2296本地Clip类、两段SHA链；瘦身独立启动矩阵进行中。
- phase7B独立review发现ordinary interrupt被当作单世界失败后继续下一世界、fixture信号发布顺序不严谨及disabled-suppression会丢后续异常。禁止集成原候选，已安排先真实RED再最小修正并复核。
- Ruling: 按技能使用独立阶段复核与只读下一批范围审计，隔离目录写入；不创建C盘worktree，不动主索引和GitHub，延续用户指定E盘现有实验分支。
- 新增CARPET_STAGE_CHANGELOG.md，区分功能批次、关闭协调子阶段、已实服验证和仅staging。
## 第五批局部规则：结构保存忽略项

- 范围仅structureBlockIgnored，新增严格ModifyArg1处和volatile rule text；保存范围、客户端尺寸协议、Paper原忽略列表保持原路径。独立范围审计已完成，尺寸/渲染距离/服务器列表采样另行处理。
- 实际batch16 RED tenchecks/3featurefail（stone,airSourceNull,explicitStone），其余7PASS；normalstop exit0无强杀。候选定向javac通过，持久导出0017；主索引无改动。正在batch17完整编译与实测，尚未计完成规则。
- 复核限制：当前最终候选仅root自查+独立前置范围审计；最后审查agent资源额度错误，未生成最终候选独立批准。phase7B候选同样仍待最终独立复核，保持隔离，不提前集成。root正在独立重跑28bootstrap检查。
## 第17批：结构方块保存忽略规则

- 持久文件：carpet-module/source-patches/0017-carpet-structure-ignored-rule.patch（新增StructureIgnoredMixin和CarpetSettings声明volatile）；直接资源lophine-carpet-rules5.mixins.json、META-INF/lophine/module-mixins.list。
- 行为：在原生保存的忽略列表上追加配置方块，保留STRUCTURE_VOID和调用者已有忽略项。无效配置回退到默认；正常命令验证仍拒绝未知ID；source-null同步和重置按当前规则文本生效。
- 旧包实际对照：10项检查中stone、airSourceNull、explicitStone恰好3项失败，均是实际捕获palette不匹配。新包使用同一冻结probe/JAR，10项全部PASS，正常stop退出0无强杀。
- 完整依赖包artifacts/Lophine-26.3-Carpet-batch17-bundled-test.jar，SHA0696C935D844C5BFBA7F5A5BD5385665EFCC3B424BC3FF2F532675379A9F0B94；full SHA20D615DDB7F38E6EC4A5593CAAB8776E4BCE4AFAB9AB36C386579CA176EE18C0。构建3分30秒成功，17/17源码补丁重放，87最新源内容一致；62严格Mixin、full638/base0、Clip2296类与两段SHA链通过。
- 禁用Carpet默认捕获检查与四轮模块切换矩阵仍在收尾；候选独立代码审查未完成，已有独立范围审计和root自查，不能冒称独立批准。

## phase7B本轮修正与root复跑

原候选独立review暴露普通中断继续后续世界、suppression-disabled丢失败和fixture竞态；修正复核又发现重复endpoint在中断点未登记租约及异常合并重复克隆造成高分配。作者保留4个精确行为RED并逐项修正，root完整重跑targeted javac+28bootstrap全部通过，原始证据未覆盖。有限快照清理仍在隔离目录，最终独立复核、NMS扫描、dump/密集终态成本/目的世界独立租约测试未完成，因此未集成正式运行包或stop gate。
## Native GREEN and disabled-probe correction

- Batch17 build: BUILD SUCCESSFUL in3m30s, source patches17/17 reapplied. Actual full20D615DDB7F38E6EC4A5593CAAB8776E4BCE4AFAB9AB36C386579CA176EE18C0. Same source/JAR probe from RED ran10/10 GREEN, normal stop0/Forced=false.
- Initial disabled test failed because the full probe's exception table directly referenced carpet.api.settings.InvalidRuleValueException; JVM plugin verification correctly could not load it when Carpet absent. This was a test-plugin failure, not a production compatibility defect. First run preserved under carpet-rules5-disabled-build17; normal stop0 but Probe=false, runner exit1, not counted PASS.
- Added separate BaseRules5Probe with no Carpet symbolic type references (only Class.forName string absence check). Does actual native5-cell capture and exact palette/size check under region owner, restores owned fixture and unloads in-memory template. Separate base JAR SHA852D8D7A337531F6E9A7DB48158A948C8E42FFA32DF3679DF73191541EF2607F. Original full probe and source/JAR hashes unchanged.
- Fresh disabled-r2 passed1/1, Carpet class absent, actual base78C8A0A35964056331B7E4F23D6DAAFE8624832E6C00661D4ADEF4D3EC8209E5, normal stop0/Forced=false. Runner selects standalone base plugin, not bundled Carpet test stubs. All first failure evidence retained.
- Package checks62 strict Mixin classes (script prints classes, not62namespace configs), full638/base0,87 latest imported source postimages,2296 local Clip class bytes, SHA chain passed. Four-case final module matrix running separately.
## 第17批验证闭环完成

新版四轮模块矩阵全部通过，full20D615.../base78C8...对应，Done/Probe=true、exit0/Forced=false。构建清单artifacts/Lophine-26.3-Carpet-batch17-build-manifest.json。结构规则native10/10、禁用默认捕获1/1和四轮切换均完成。最终独立候选复核待补，不称总体迁移或贡献审查完成。phase7B仍隔离待复核与NMS/dump/lease证据，未混入17运行包。主索引为空、未提交或推送。矩阵脚本结束后的自动JSON复制因LASTEXITCODE未设而跳过，root按四项SHA与结果重新核验后手动冻结；不影响原有实服结果。

## 2026-12-11 local native flight/structure checkpoint

Three custom mixins were replaced by two adapted native classes in existing patches 0014/0016. Baseline and replacement passed the same 101 checks, and the module enabled/disabled/reenabled matrix passed. Focused manual speed, drag and ignored-stone GUI save/load checks passed; the test server stopped normally. The remaining inventory is 34 custom classes; see the published inventory and receipts in this checkpoint. See [the checkpoint](NATIVE_FLIGHT_STRUCTURE_20261211.md) for scope, hashes, fixture correction and validation limits.

## 2026-12-11 native player bridges checkpoint

Three further custom classes now use native actionPack, Connection and payload-receive mixins in existing patches0007/0010. Frozen baseline25 and replacement25 passed, prior101 regressions passed, and enabled/disabled/reenabled runs exited normally. The operator accepted manual behavior; logs confirm handshake, script/settings feedback and fake-player commands. Test server stopped normally, exit0. Remaining:31custom classes, two conditional codec candidates. See [change notes](NATIVE_PLAYER_BRIDGES_20261211.md), [scoped receipts](records/native-player-bridges-20261211.json) and [inventory](REMAINING_CUSTOM_MIXINS.md) for exact scope and limits.

## 2026-12-11 native codec checkpoint

The two remaining codec candidates now use one adapted native source in existing patch0007. Packet-scoped behavior is preserved; no global codec factory injection was enabled. Baseline/replacement35, prior25+101 and module enabled/disabled/reenabled passed. Actual transformed counts are client2/server1; all runtime tests stopped normally. Remaining29 custom classes retain compatibility/bridge contracts; no conditional candidates remain in the prior inventory. Focused manual Carpet menu/reconnect and Jade growth-display checks followed; flight testing was operator-reported and rule changes are logged. Both manual runs stopped normally, exit0. Publication was authorized after these checks. See [change notes](NATIVE_CODECS_20261211.md) and [receipts](records/native-codecs-20261211.json).

## 2026-12-11 GCA six-row fake-player inventory checkpoint

Source patch0018 and a full-only ORG helper restore default-off nearby access to an online Carpet fake player's inventory, equipment/offhand and GCA action controls. Physical mappings41/control13 preserve Folia admission, guarded transfers and cursor cleanup; equipment callbacks occur after committed transfers. JDK25 base/full packaging, languages, final48 focused cases, prior161 and full/base/full matrix passed. One interrupted run was a fixture flight-state error, corrected without changing production. The previous29 compatibility classes remain, with one new drag safety hook (30custom/32native/62total,15configs). The operator authorized submission after real-client interactions; individual visual/control checklist outcomes were not separately reported. See [changes, decisions and limits](FAKE_PLAYER_GCA_20261211.md).

## 2026-12-14 three-row extra-panel checkpoint

Sneak interaction now opens the default GCA three-row extra panel (sneak, continuous jump, quit and inert placeholders); ordinary interaction retains six rows. Changes are limited to the existing helper and three language files, with all18 source patches and registered Mixins unchanged. The native owner-scheduled fake disconnect and Folia/item-conservation boundaries remain. Packaging/languages,30 focused+48 inventory+161 prior cases and the three-stage module matrix passed. One range fixture was corrected to preserve refunded items while selecting an empty main hand; the earlier failure is retained. The operator accepted real-client interactions and authorized publication after normal stop0. Maintainer updates through `aeb65662` are preserved in the publication base. See [scope, decisions and test evidence](FAKE_PLAYER_EXTRA_PANEL_20261214.md).

## 2026-12-15 native Scarpet accessors and predicate completion

The full build now reads Java and resources from `extra-module/carpet`. The base build still excludes Carpet. The module registers five imported Mixins for block and tag predicates, spawn potential, and command removal through the dispatcher and node interfaces. This brings the total to 37 native and 30 local Mixins. Patch 0019 lets Brigadier use the registered block predicate type for suggestions. The command context holds a predicate result only after parsing succeeds. It cannot supply the argument parser.

- On `0841bb6f` with these changes, JDK 25 packaging, language verification, five interface checks, 239 regression checks and the enabled/disabled/reenabled sequence passed.
- Two loads of a Scarpet app with a `<blockpredicate>` argument reproduced 22 completion failures before patch 0019. After the fix, all 22 matched vanilla suggestions and replacement ranges, including incomplete block IDs, properties and tags. All six command outputs were unchanged.
- The operator reported two successful client rounds. The server log captured block and tag commands, an unload and reload, and a tag command after reload. The eight suggestion errors seen in the earlier session did not recur. Normal shutdown saved all worlds and player data and exited with code 0.
- After integrating `26b673f6`, `:lophine-server:jar verifyLangFiles` passed. All 19 Carpet core patches applied. Only `META-INF/MANIFEST.MF` differed from the tested server JAR. The import task reported unapplied AMS and TIS patches and a missing ORG patch directory. Extension behavior was outside this test.

## 2026-12-16 native quasi-connectivity and cactus placement

Registered five existing Carpet Mixins in `carpet-native-rules.mixins.json` (42 native and 30 local). Pistons, dispensers and droppers now use the configured quasi-connectivity range. With `flippinCactus` enabled, an offhand cactus reverses horizontal placement and hopper output. Vertical hopper output stays downward. The piston bridge exposes the extension check for rotation. The main-hand rotation entry point remains unregistered.

- On `7b23e23c` with these registrations, JDK 25 packaging, language verification, 239 regression checks and the enabled/disabled/reenabled sequence passed. The same probe found 12 differences from the expected behavior in 79 baseline cases. All 79 passed after registration, along with 15 sticky piston bridge checks.
- A local Folia server passed 18 block-state checks across ranges 0, 1 and 2 and eight hopper and carved pumpkin placement checks using a Carpet fake player. These checks covered activation and facing. They did not cover projectile delivery or client rendering.
- Four console `execute if block` queries during setup threw a null world-data exception. The live checks used region-scheduled `fill ... replace` predicates. No further errors appeared through normal shutdown and the server exited with code 0.

## 2026-12-16 native creative flight collisions, structure packets and mob caps

Registered five existing Carpet Mixins (47 native and 30 local). With `creativeNoClip` enabled, creative flyers bypass player collisions and shulker box pushes. Standing and wall item placement ignores the flying player while checking other obstacles. Structure packets accept six extra integers for offsets and sizes and clamp them to `structureBlockLimit`. Mob cap adjustments use the original category limits. Rule defaults are unchanged.

- On `79801759`, JDK 25 packaging with ComfreyWeight and MorninggloryClip 1.0.6 and language verification passed. Both launchers passed the same 131 checks. The previous build missed 24 of 51 expectations and lacked the handlers for the other 80 checks. All nine injected calls were present in the transformed classes.
- The full launcher passed 94 redstone and placement checks, 33 interface and command checks, 239 earlier regressions and the enabled/disabled/reenabled sequence.
- With the limit set to 96, the saved 64 × 3 × 3 structure contained a diamond block at relative position (63, 0, 2). The operator confirmed that loading restored it after removal. Hostile cap commands accepted 140, 35 and 70 in sequence.
- Console commands issued immediately at startup hit a null world during setup. After delaying the commands, the client session and normal shutdown logged no errors. The server saved worlds and player data and exited with code 0.

## 2026-12-17 native Carpet coral, cactus, piston and logging Mixins

Registered ten native Mixins (57 native and 30 local). The first five cover coral plants and fans, cactus rotation by hand and dispenser, and piston interactions with players. Patch 0020 uses `Vec3.with` to change only the piston axis for fake players on slime. This avoids a missing compiler-generated enum switch class after Mixin transformation.

The other five cover arrow, throwable and falling block trajectories, pathfinding and fake player movement. Patch 0021 hooks the shared arrow constructor and Bukkit removal overload, forwards removal causes and preserves the target of Paper's pathfinding event. Timing runs only with pathfinding subscribers. Rule defaults are unchanged.

- On `ef4389f5`, JDK 25 packaging with ComfreyWeight and MorninggloryClip 1.0.6 and language verification passed. Both launchers passed the same 137 rule and 49 movement and logging checks. The first batch alone missed 26 of the 49 expectations.
- All 497 previous checks passed, including 131 flight, structure and mob cap checks, 94 redstone and placement checks, 33 interface and command checks and 239 earlier regressions. Disabling Carpet selected the base JAR. Reenabling it restored the original full JAR hash.
- The live client displayed projectile samples with position and velocity tooltips. The operator confirmed that the slime piston moved the fake player on retest. The server saved all worlds and player data and exited normally.

## 2026-12-17 native Carpet player and world rules

Registered ten native Mixins (67 native and 30 local). Explosion experience and piglin brute placement use the upstream implementations. Patch 0022 adapts the other eight for Paper and Folia. It keeps placement visibility checks, velocity events and shoulder release handling, respects a disabled Spigot player sample, limits structure lookups to the owning region and handles summoned lightning after the destination region adds the entity.

- On `20e81390` with these changes, JDK 25 produced the full launcher. The slim packaging task passed on retry with the same full JAR after a remote lookup stalled. Language verification passed. Both launchers passed 91 targeted checks, 21 checks with a logged-in fake player and 186 checks from the preceding batch. The 497 earlier checks and all three Carpet enable, disable and reenable stages passed.
- In a live world, local `/spawn list` queries showed husks below a desert pyramid roof, shulkers in an end city and piglins, brutes and hoglins in a bastion. Brute placement changed from allowed to denied when support was missing. These queries check spawn eligibility, not long-term spawn rates. Server list queries returned zero and one sample at limits 0 and 1.
- Separate console and distant-region `/spawn list` errors also reproduced on `79801759` and `ef4389f5`. This batch leaves command scheduling unchanged.

## 2026-12-17 native Carpet entity events, pistons and structure placement

Registered 20 native Mixins and retired six local adapters (87 native and 24 local). Patch 0023 connects Scarpet movement, removal and tick events to Paper's entity paths. It also handles fake player control and freezing, including passengers, and keeps horse inventory access on the owning thread. Patch 0024 preserves Folia ownership checks for mob AI and piston reads, uses the checked neighbor state for chain adhesion, and respects Paper's drop, spawn and sensor overrides. Scarpet structure placement uses runtime heightmaps and skips postprocessing marks while generation checks are suppressed.

- On `f395332f` with these changes, JDK 25 offline packaging and language verification passed using the existing base JAR and local imports. Replaying all 24 Carpet patches reproduced all 411 source files after line ending normalization.
- Full and slim launchers each passed the same 404 checks (58 entity, 48 piston and world, 298 prior). Both had the expected 44 transformed call sites. Nine additional checks covered structure placement and postprocessing. All 497 earlier checks passed. Disabling and reenabling Carpet selected the expected base and full JARs.
- In the live world, the stone moved with the chain while the vertical end rod stayed behind. The pool contained an elder guardian after the lightning test. Player statistics recorded two budding amethyst blocks mined, one collected, and travel by horse and minecart. The operator changed the push limit and sensor range. Logs alone do not establish the visual result of each toggle.
- The fake player was already far from spawn before the first movement command. Its final recorded horizontal speed was zero, but the earlier displacement remains unexplained. The earlier console errors from `execute if block` and `/spawn list` occurred before the manual run. No new server errors appeared during the run or shutdown. The server saved all worlds and player data and exited with code 0.

## 2026-12-18 native Carpet menu, player and region hooks

Registered 40 Carpet Mixins (127 native and 14 local). Six use the existing source unchanged. Patch 0025 adapts 34 and replaces ten local adapters. It keeps update suppression scoped to commands and interactions, reads the current region's neighbor updater, and hooks accepted block placements and trades at Paper's event boundaries.

- On `58511860` with these changes, replaying all 25 patches reproduced 390 Java files and 21 resources after line ending normalization. JDK 25 packaging reused the existing base JAR and imports. Language verification passed. The slim build used cached checksums and retained three libraries that could not be verified online.
- All 37 target classes loaded. Both launchers passed 27 new checks covering menu listeners, recipe cancellation, reach, hopper counting, ticket lookup and update handling. Earlier regressions passed, including 48 inventory and 30 extra panel checks. Enabling, disabling and reenabling Carpet selected the expected full, base and full JARs.
- The live client reported 64 stone and 16 apples, then confirmed a white counter reset. The operator confirmed the fill update toggle on a second run. Server logs recorded enchanting, trading, dimension changes and successful reconnects. A status query returned the customized MOTD. No server errors occurred during the manual run. The client advertised a different Carpet version.
- Creative chunk generation was exercised. Existing chunk ticket behavior, plugin cancellation and repricing, and end-to-end Scarpet menu scripts remain unverified. Region profiling, pregeneration caching and Scarpet and extension login callbacks remain outside this batch.

## 2026-12-19 native Carpet spawning and explosions

Patch 0026 registers five native Mixins and retires the local TNT motion adapter (132 native and 13 local). Each Folia region collects spawn results for its own tick and discards unfinished or stale cycles. Repeated rounds share Paper's spawn budget. Merged TNT retains a prime event for each charge. Scarpet receives the block list after Bukkit filtering and before destruction.

- On `0a6ddf2a` with these changes, all 26 patches reproduced 390 Java sources and 21 resources. JDK 25 offline packaging reused the existing base and imports. Language verification passed.
- A live tracking report showed 3125% full rounds. The report now includes full rounds in the denominator for all three percentages and keeps the original denominator for spawns per attempt. The same probe reproduced 3125% on the earlier build and reported 96.9% full and 3.1% successful on the corrected build.
- The final full build passed 32 spawn checks, eight TNT checks, 37 checks covering Scarpet and related hooks, and seven checks across two regions. Earlier module switching and slim checks preceded the reporting fix. An earlier startup failed while copying default permissions and passed on retry. Its cause remains unconfirmed.
- Live reports before and after disabling simulated spawning each summed to 100% within one tracking session. TNT runs used block protection and different entity counts, so they do not establish a performance gain. The server saved all worlds and player data and exited with code 0.

## 2026-12-20 Carpet on Folia after 915d8506

The [34-entry audit](HANDOFF-915d8506.md) follows `915d85065f32014ab62c128a949bf4ef5b0bdc3a` on `exp/new-module-framework-test`. The pins remain Minecraft 26.3, Folia `b5c78083`, Carpet `c6d48ab4` and Clip and Weight 1.0.6. Of 166 imported classes, 152 are now registered. The ten strict configurations also list 14 local classes. Ten of the 14 unregistered native classes have other implementations, one targets an inactive function tick and three are empty or intentionally inactive.

- Patches 0027–0030 and 0034 connect player, network and entity events. Folia reuses the player on respawn. A completed quit retires the reference. Chat cancellation joins the existing ordered chain after the decision on the player owner. Per-player apps, event snapshots and command refreshes retain their separate lifetimes.
- Patch 0031 observes native region timers and global windows. The observer reuses one work slot per worker. It records nested timers only during a sample. Global elapsed time and the sum of simultaneous region times are different quantities.
- Patches 0032 and 0033 select a per-region wire queue and carry moving block entities. A test plugin replaced a breakable torch with obsidian during a piston event. The first implementation overwrote the replacement. Patch 0033 now rechecks the destruction list and container identities before detaching cargo. The changed target, a replacement chest of the same type, and an unchanged torch all passed their respective cases. Moving inventory is persisted and excluded from client update tags.
- Patches 0035–0039 restore loaded-chunk relighting, owner-local clone, Folia metrics, serialized app reload and a restricted flat-world reset. Normal terrain regeneration, cross-region clone, synchronous registry replacement, Bukkit plugin reload and manual whole-server ticks remain unavailable. See the audit for admission criteria and failure semantics.
- One slim launcher restart failed while re-enabling Carpet. The stack led from parallel `ConfigsInstance.finalizeLoadConfig` calls through command registration to `PaperPermissionManager.getDefaultPermissions`, where copying a changing set failed in `LinkedHashMap.keysToArray`. The shared `ConfigManager` now serializes initial finalization and comment refreshes on the caller. Preloading and independent saves retain the existing worker paths. With four common-pool workers, the unmodified baseline ran 808 of 808 probe callbacks off the caller and reached four concurrent callbacks. The new base and full builds each ran all 808 on the caller with a peak of one. This reproduces the concurrency condition and does not prove the cause of every historical startup failure.

### Build and replay

Used Zulu JDK 25.0.4 and Gradle Wrapper 9.9.2. The commands below omit common console, stack trace and worker options.

- Exported the Carpet commits in a disposable generated checkout with `:lophine-server:rebuildExtendSourcePatches -x :lophine-server:importExtendRepos` and the task repository filter set to `carpet`. Kept the original bytes of 0001–0026. Reimported via `:lophine-server:importExtendRepos`. The filtered base and all 39 successive tree IDs matched. The final tree is `24f3a30d9dc9d053aae339a4d7c0b0cb5211f769`. Normalizing line endings yielded no differences across 391 Java sources and 21 resources.
- Built the local pair with `-PcarpetBase :lophine-server:copyBaseServerJar -x :lophine-server:importExtendRepos`, then `:lophine-server:createPaperclipJar :lophine-server:createMorninggloryclipJar verifyLangFiles -x :lophine-server:compileBaseServerJar -x :lophine-server:importExtendRepos`. Both stages used the verified import. Both Chinese catalogs passed with 661 of 661 keys.
- The 35 code and registration changes were applied as a Git patch to another clean checkout. The unfiltered wrapper tasks `applyAllPatches` and `:lophine-server:createPaperclipJar verifyLangFiles :lophine-server:createMorninggloryclipJar` passed offline with the nested base build. The six upstream source and resource trees matched after line-ending normalization. The main checkout compiled the source again. The independent build reused a Gradle cache entry for full compilation. All 12,277 full server class files matched byte for byte. The manifests carry different build times. In the base comparison, two generated local names in the debug table of Paper’s `EntityCommand` differed. `javap -p -c -s -l` agreed after normalizing those names. The default imports still warn about one unapplied TIS patch, one unapplied AMS patch and a missing ORG patch directory. These additions are outside the branch’s active source sets.
- `:lophine-api:test :lophine-server:test --continue -x :lophine-server:importExtendRepos` failed. Gradle reported 479 API tests with one failure and 10,294 server tests with three failures and seven skipped. The failing test identities, exception types and messages match the separate baseline after normalizing the stream object identity. `AnnotationTest.testAll` reports 91 missing annotations. `BlockStateTest.testBlockEntityBlockStates` and `ItemStackDataComponentTest.testPot` fail during `RedStoneConfig` initialization without `WorldValues`. `MaterialReroutingTest.testBukkitClasses` reports `UpdateSuppressionEvent`. No assertion was disabled.

### Runtime verification

- `python verify.py --jar <launcher> --vanilla <local-bundler> --accept-eula --jobs 1` ran after operator acceptance for this test only. Both launchers used disposable, whitelisted loopback worlds, four region workers, an offline protocol 777 client and a local test plugin. The initial full → base → full sequence ran without a plugin. Each launcher passed 47 checks across three clean starts. Both selected the same full and base hashes and verified all 114 libraries. The slim JAR embeds three. Additional base and full runs verified that both config commands, their 16 subcommands and their OP defaults were present.
- Each final launcher passed 23 behavior cases. The main run recorded 876 explicit checks including the 47 launcher checks, plus lifecycle and disk assertions. All 31 server processes saved their worlds and exited normally. The JDK Class-File check verified the provenance of 107 executable methods from all 22 newly registered Mixins and counted 92 same-class invocation instructions. These are static counts on loaded targets.
- Early tests sometimes dispatched two batches sequentially or inspected command feedback before it arrived. The test plugin now aligns the start of the two batches and measures overlap after that alignment. Metrics checks wait for the actual duplicate rejection, health report and stop messages. The production command path never waits on a test barrier.
- Two death and respawn cycles, cancellation, disconnect and rebind, portal veto, same-world migration, entity load from disk, player-scoped apps, combat and packet corrections were exercised. Across two owners, 1,024 script callbacks and 1,024 signals were accounted for. Shared increments used Scarpet `synchronize()`. The offline probe made 709 assertions about window boundaries, nested timings and the reload gate. Allocation output for repeated synthetic keys is diagnostic only.
- All three Paper wire modes ran with rule changes and plugin current overrides. The piston checks included cancellation, paired chests, early finish, destruction, open viewers, unloaded destinations, restart while carrying 28 diamonds, and a deliberately paused moving chest across chunk unload. Clone preserved scheduled ticks and inventories and rejected moving pistons at both ends. Metrics checks read the ZIP contents from manual and timed stops. App reload rejected busy hosts and invalid syntax, restored previous code after a failed initializer, and activated a new recipe only after restart.
- Relight tests covered Y = −45, Y = 301, adjacent chunks, a distant owner, cancellation of an observer, ticket release, unload, the Nether and restart. The flat reset test restored 16 changed blocks in eight chunks, refused nine entries before mutation, and exercised a stale write through a deliberately invalid second change. Protected checks covered entities, chests, fluids, POIs, plugin data, the command modification limit and ordinary noise terrain. Earlier features were exercised through fake-player inventory and extra-panel conservation, a 64-block structure, TNT cancellation with three prime events in both modes, and rounded spawn percentages with and without simulation.
- A separate `python supplement/verify_market.py` run per launcher repeated the three switch stages and passed 18 checks on a fourth temporary server. The first test expectation missed the menu’s four slot-update callbacks. The final test verified all eight callbacks including three clicks and one close, with a cancelled click retaining seven diamonds. Plugin cancellation kept all 12 emeralds and emitted no Scarpet trade. Repricing from three to five delivered two apples and seven emeralds in change with one callback at the new price.
- No production world, authenticated client, GUI interaction, signed chat identity, third-party plugin collection or external mod interoperability was tested. A requested relight can still fail after admission. Arbitrary script or plugin side effects and recovery after process failure are outside the rollback tests. These checks do not establish a throughput improvement.

## 2026-12-22 Carpet Org Addition server sources

- Import ORG at `1c66fe69` into the full Carpet build. Replay ORG patches 0001–0003 for dedicated server sources, Bukkit inventory views and asynchronous Folia player admission. Keep the existing Carpet menus and region checks.
- Enable four Minecraft accessors and invokers and two upstream ORG interfaces targeting Carpet. Leave the extension entry point, network handlers and gameplay Mixins inactive. Fabric dependencies are compile-only.
- Reimport reproduced the same source tree. Base and full builds, language verification and both launcher modes passed. The full server contained 585 ORG classes. The base contained none. A standalone probe passed ten checks without Fabric, including slot mapping and inventory write-through. Runtime probes verified all six transformed classes. No client gameplay was tested.

## 2026-12-23 ORG save hooks and player identification

- ORG patch 0004 connects the existing coordinator to successful saves, the global autosave interval and shutdown. Capture resident data on each player's region and publish only complete, current snapshots. Saving does not initialize a dormant extension.
- Check dependencies on the active classpath. Distinguish admitted players, Carpet bots and detached inventory holders. Omit the vanilla stats cache Mixin because Paper stores stats and advancements on the player. Remove the Fabric Loader and lifecycle API compile dependencies.
- All four patches replayed. Base and full builds, language verification, ten standalone checks and the Carpet toggle and command bridge probes passed. The full build contained 587 ORG classes.
- An isolated probe initialized the coordinator and enrolled two Carpet bots at X=4 and X=2048 in separate regions. Both appeared in one autosave snapshot. Separate rule markers persisted across autosave, the experimental save-all command and normal shutdown. The command was temporarily enabled for the test. The original configuration was restored and the server restarted successfully without the probe.
- The admitted human player flag was simulated. The vanilla saveEverything fallback was checked in transformed bytecode only. Network integration, offline inventory write-back and full extension activation remain pending.

## 2026-12-23 ORG play payloads on Folia

- ORG patch 0005 replaces Fabric networking in eight files and removes the networking API compile dependency. Two Mixins announce the two serverbound channels and route their play payloads through Paper. Keep all 13 upstream packet codecs and send clientbound payloads only on channels advertised by the client.
- Run Finder tasks on the player's region. Check permissions and recheck chunk availability and ownership before each slice. Resolve librarian offers from the current job site on the owning region. Offline inventory searches remain disabled.
- All five ORG patches replayed. Base and full builds, language verification, ten standalone checks and both launcher modes passed. The full build contained 590 ORG classes. The base contained none. Both servers stopped normally. Command bridge, two-region autosave, manual save and shutdown checks passed.
- An isolated probe passed 107 protocol assertions covering all 11 clientbound codecs, both serverbound codecs, malformed inputs and channel routing. With temporary permissions and a librarian subscription, four native searches completed and a simulated connection received an enchanted book offer for 17 emeralds. Duplicate queries in the same tick and a stale job site produced no further response.
- The probes supplied permissions and subscriptions in the test process. Full ORG command and logger activation, offline inventory access and a live Fabric client session remain pending.

## 2026-12-23 ORG offline inventories on Folia

- ORG patch 0006 uses a private inventory and ender chest per viewer. Keep the upstream menus and simulated inventory. Drop the vehicle loading hook and the last two Fabric API compile dependencies. Finder reads current-version offline data without upgrading saves.
- On the viewer's region, check item counts and components across the cursor and both inventories. For changed target slots, reserve the login name and UUID, compare the saved data with the initial snapshot and atomically replace the target file. Reject stale edits and roll back failed transfers. Disk I/O is synchronous and separate player files do not share a crash-safe transaction.
- All six patches replayed. Base and full builds, language verification, both launcher modes, ten standalone checks and 103 protocol assertions passed. The final probe passed 393 assertions including repeated transfers, restart persistence, drag, equipment, login conflicts and stale data. A permission-gated Finder search located 32 diamonds.
- One simulated viewer made 220 Shift transfers over 110 ticks with an 8.5 KiB compressed save and one extra read per tick. Server-side click processing took 3.89 ms at the median and 4.99 ms at p95. The region averaged 11.78 MSPT at 20 TPS during the sampled load. This run did not measure client latency or concurrent viewers.
- A player tested both menus through a temporary local plugin and reported normal interaction. After a clean shutdown, the two saves accounted for all 32 diamonds, four named emeralds, one helmet, one shield, 18 iron ingots and three gold ingots in a hidden row. Full ORG command registration remains pending.

## 2026-12-23 ORG commands and permissions on Folia

- ORG patch 0007 registers six rules and the supported parts of `/orange`, `/finder`, `/ruleSearch`, `/xpTransfer` and `/killMe`. Extend `/player` with inventory and ender chest access. Load ORG translations through Carpet without enabling global gameplay ticks.
- Share Finder permissions between commands and packets. Default offline searches to operator level 2 and deny managed nodes if the permission file is malformed. Persist changes before updating the command tree. As upstream, successful changes do not send a chat message.
- Run searches on the requesting player's region and recheck loaded chunks and ownership on each pass. Reject cross-region inventory and XP operations. Count progress toward the next level when transferring XP at levels 0 through 31.
- All seven patches replayed. Base and full builds, language verification, both launcher modes, ten standalone checks and 103 protocol assertions passed. The final run passed 93 command checks and 393 offline checks including 220 Shift transfers and restart persistence. Transferring two of five points at levels 0, 16, 17, 31 and 32 conserved XP.
- A player found a diamond block, seven diamonds in a barrel and a villager selling diamonds. Disabling item search blocked the query and restoring permission returned the same seven diamonds. The player opened nearby and offline menus, transferred five XP both ways and tested `/killMe`. After a clean shutdown the offline sample retained the expected items and unrelated tags. The rule search heading logged a raw translation key.

## 2026-12-24 ORG gameplay rules on Folia

- ORG patches 0008 and 0009 register 20 rules and 20 upstream Mixins. Fourteen Mixins run unchanged. Adapt the Enderman, farmland and firework hooks to preserve Paper events and apply cooldowns only after successful launches.
- Check the smithing template slot directly to avoid a synthetic enum switch class. Forward Paper's drop flags when mining turtle eggs and target only the single-argument villager AI method to avoid double healing.
- All nine patches replayed. Base and full builds and language verification passed. The same launcher ran full, Carpet disabled, then full again. Both full runs passed 297 gameplay assertions, 103 network checks, 93 command checks and 393 offline inventory checks each. The disabled run passed the ORG, network and lifecycle isolation checks.

A player tested the following rules in survival on a local server. The last two rows use server predicates at the test sites. They do not measure loot or natural spawn rates.

| Rules | Result |
| --- | --- |
| `knockbackStick`, `protectionEnchantmentCompatible`, `damageEnchantmentCompatible` | The anvil accepted Knockback on a stick, Protection with Fire Protection and Sharpness with Smite. |
| `reusableSmithingTemplate` | The three modes consumed both templates, retained only the upgrade template or retained both. The probes checked ingredient counts and output. |
| `forceOpenContainer` | With solid blocks above the lids, the modes allowed no containers, only the shulker box or all three including the chest and ender chest. |
| `climbingBoat` | A player-controlled boat climbed a one-block step. |
| `canActivatesObserver`, `disableWindChargeEffect` | Using the observer from the side triggered a pulse. A player-fired wind charge left the wooden trapdoor unchanged. |
| `turtleEggFastMine`, `turtleEggFastHatch` | Silk Touch collected four eggs. After fixing unsupported sand in the test setup, three induced random ticks produced two cracks and four hatchlings. |
| `villagerHeal`, `staringEndermanNotAngry` | The villager healed and eye contact alone did not anger the Enderman. The probe observed one health point per 80 ticks. |
| `farmlandPreventStepping`, `bindingCurseInvalidation` | Farmland survived jumping and the player could remove a cursed helmet. |
| `fireworkRocketUseCooldown`, `riptideIgnoreConditions` | Fireworks had a five-tick cooldown on the ground and in flight. Riptide worked on dry land. |
| `customPiglinBarteringTime` | Setting the duration to 20 ticks shortened the adult piglin's inspection to about one second. |
| `disableOpenOrWaterDetection`, `disableWaterFreezes` | The small pool passed the open-water check and the snowy water source failed the freezing check. |
| `disableBatCanSpawn` | In the same dark room with a fixed seed, 35 of 64 spawn checks passed with the rule off and none passed with it on. |

## 2026-12-26 ORG interactions, commands and optional rules on Folia

Patches 0010 through 0013 add 60 regular rules and eight optional rules to the previous 26. The native ORG Mixin configuration gains 56 entries, including accessors. The default full build registers 86 rules. Opting into hidden functions exposes 94 and leaves their individual defaults unchanged.

| Patch | Scope |
|---|---|
| 0010 | Adapt mining, beacon range, reach, trading, pearl damage and fake player recovery to the server's interaction and login paths. |
| 0011 | Register gameplay commands and permissions. Respect Paper drop and death events, inventory limits and Folia ownership when handling players and mobs. |
| 0012 | Run player tasks on the owning region and reject remote access where required. Integrate fake player actions and menus, mail, navigation, item shadows, totems and shulker stacking. |
| 0013 | Support immediate tool effects, hostile targeting control, fake player restocking, quick shulkers, pickup range and its personal override, totem resistance and furnace experience suppression. Lock the source slot while a quick shulker is open and skip expanded pickup scans outside the owning region. |

### Verification

- On JDK 25, `importExtendRepos` applied all 13 patches against ORG `1c66fe69`. Replaying the series in an isolated Git index reproduced every imported tree. `createPaperclipJar` and `verifyLangFiles` passed with cached base inputs.
- The same launcher passed default full, opt-in full and Carpet-disabled base runs. Local probes checked ownership, event cancellation and item conservation. The opt-in run passed 97 additional checks across the eight hidden rules.
- A player completed a local test session across 32 stations. The server recorded a fake player save and recall at the same position, a seven-brick mail delivery, and four shared stones in each hand after placement. Removing the item shadow left four stones in the main hand and none in the offhand.
- The support test isolated shape updates from neighbor notifications. With `simpleUpdateSkipper` enabled, all three redstone components survived the shape update alone. Normal glass removal still dropped them. A complete update skipper machine, sustained relog memory use and concurrent multi-region load remain unverified.

Keep `forceRestock`, `autoSyncPlayerStatus`, `experienceOrbMerge` and `noToolBreak` unregistered pending separate inventory, synchronization, experience and durability checks.

## TIS Addition server integration and first five rules (2026-12-30)

The Carpet module imports TIS Addition 1.85.0 at `65721de8` as part `tis`.
Patch 0001 replays the 26.3 preprocessing against the redirected source tree.
Patches 0002 and 0003 adapt server startup, translations and rule registration.
The Full build compiles 17 selected sources and generates English and Simplified
Chinese resources. One lifecycle Mixin binds the server before Carpet reads its
configuration. The existing Carpet lifecycle handles shutdown.

The five gameplay Mixins run on the owning region. Volatile settings make rule
changes visible across Folia threads. Patch 0004 adjusts two mapped class names
and restores the four boolean declarations. The injection bodies remain upstream.

| Rule | Default | Local verification |
| --- | --- | --- |
| `snowMeltMinLightLevel` | 12 | At block light 12 and 10, only the brighter snow layer melted. With threshold 10 both melted. |
| `toughWitherRose` | false | With the rule enabled, placement succeeded on stone as well as dirt. The probe checked item consumption. |
| `undeadDontBurnInSunlight` | false | An unhelmeted zombie ignited at sky light 15 only with the rule off. Direct ignition still worked. |
| `breedingCooldownDisabled` | false | Adult cows bred repeatedly with zero cooldown. Cancelling the breed event prevented offspring. |
| `farmlandTrampledDisabled` | false | Landing kept farmland intact with the rule on. The probe checked fall damage, event cancellation and other conversions to dirt. |

### Verification

- JDK 25 and ComfreyWeight 1.0.6.1 applied all four patches. Full, Base, Paperclip and `verifyLangFiles` passed with cached inputs. Base excluded TIS. Each generated language had 1,184 keys.
- The same launcher passed initial startup, Carpet-disabled isolation, saved settings and restored defaults. An external Minecraft Services public-key timeout on the first isolation run cleared on retry. Regression probes exercised permissions, translations, cancelled events, ORG command registration and ten N3 checks.
- A player verified both settings at all five stations on a local Folia server. The snow fixture triggered a block random tick at each measured light level. The server saved worlds and players and exited normally.

The allowlist covers five of 144 rule declarations in the preprocessed source.
Other TIS commands, loggers and protocol features remain outside this batch.
Mixed rule combinations and concurrent multi-region load remain untested.

## TIS Addition gameplay and spawning (2027-01-02)

Patch 0005 enables 20 more rules from TIS 1.85.0, bringing the total to 25 of
144 declarations. Full adds 30 native Mixins and 11 supporting sources. Base
still excludes TIS. Rule fields are volatile and spawn rolls use thread-local
randomness. The hooks run on the owning thread without scheduling extra ticks.
At the TIS defaults, Paper retains its world-specific void settings and sound
broadcast range. A cancelled target change cannot grant player kill credit.

| Rules | Local checks |
| --- | --- |
| `creativeInstantTame`, `creativeNoItemCooldown`, `creativeNetherWaterPlacement` | The player tamed a wolf, cat, parrot and horse, tested repeated pearl throws and placed water in the Nether. |
| `fluidDestructionDisabled`, `turtleEggTrampledDisabled` | Water replaced the torch only with protection off. The region probe forced a trample attempt in both states. |
| `oakBalloonPercent`, `structureBlockDoNotPreserveFluid` | The 0% and 100% cases produced regular and fancy oaks. The structure test placed a waterlogged slab with the rule off and a dry slab with it on. |
| `minecartTakePassengerMinVelocity` | A cart launched at 0.2 picked up the pig at threshold 0.1 and passed it at 0.3. |
| `elytraFireworkKeepLeashConnection`, `gazeDisguiseEquipmentExtended` | The first boost retained the leash. Later samples varied without a pre-boost count. Wearing a zombie head prevented Enderman targeting. |
| `spawnBabyProbably`, `spawnJockeyProbably` | Probabilities 0 and 1 switched hoglin age and spider rider presence. |
| `spawnLeaderZombieProbably`, `leaderZombieSpawnWithMaxHealthDisabled` | A regular zombie had 20/20 health. A forced leader spawned at full boosted health or at 20 with the higher maximum intact. |
| `zombifiedPiglinDropLootIfAngryReintroduced` | An accepted player target granted 100 ticks of kill credit with the rule on. The probe also checked cancellation. Loot rates were not measured. |
| `voidRelatedAltitude`, `voidDamageAmount`, `voidDamageIgnorePlayer` | At 70 and 135 blocks below minimum Y, damage changed from 4/4 to 0/7. The creative exemption suppressed the damage event. |
| `endPortalOpenedSoundDisabled`, `witherSpawnedSoundDisabled` | The player checked both global sounds. The fixture cancelled the Wither explosion while leaving the broadcast path active. |

### Verification

- JDK 25 and ComfreyWeight 1.0.6.1 replayed all five TIS patches through
  `importExtendRepos`. An independent replay produced the same source tree.
  Full, Base, `verifyLangFiles` and `createPaperclipJar` passed using cached inputs.
- The same launcher passed initial startup, Carpet-disabled isolation, saved
  values and restored defaults. Probes checked 32 handlers across 25 target
  classes, all 20 rule registrations, invalid values, translations and prior
  TIS and command bridge regressions. Some probes called merged handlers directly.
- A player completed all 12 stations on a local Folia server. The server saved
  all worlds and players and stopped normally. Concurrent multi-region load
  and the full unit test suite remain untested.
