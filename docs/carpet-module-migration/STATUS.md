# Carpet 模块迁移当前状态

> See the [26.3 follow-up to 915d8506](HANDOFF-915d8506.md) for the current registration list, operator limits and verification results. The checkpoint below records an earlier state.

更新：2026-12-05。全部工作位于 <WORKSPACE>；Lophine分支exp/new-module-framework-test，HEAD56122fd416f3a6d293b6aea1bf7f822fdc95ffdf。本目录整理为Suisuroru/Lophine的阶段检查点；测试期间未操作主服。历史记录中的未提交要求描述当时状态，本次发布已获用户授权。

## 对应交接文档哪一步

主线为第3步“补全Mixin和相关功能线程适配”；第4步base/full两段构建与模块切换链路已经打通，每个功能批次继续回归。不是仍卡在最初的N3编译错误，也不是全部Carpet已迁移。

扩展功能以full-only源码与严格Mixin接入。import日志的“0 redirected”表示没有使用自动[redirect]生成项，不等于没有Mixin；当前实际注册的62个Mixin类已通过namespace隔离检查。模块禁用运行base，无Carpet类/模块helper资源；启用运行full。开关需要重启，不做热卸载。

## 当前运行包

- 最新完成新增功能实测：artifacts/Lophine-26.3-Carpet-batch17-bundled-test.jar。
- launcher SHA256：0696C935D844C5BFBA7F5A5BD5385665EFCC3B424BC3FF2F532675379A9F0B94。
- full SHA256：20D615DDB7F38E6EC4A5593CAAB8776E4BCE4AFAB9AB36C386579CA176EE18C0。
- base SHA256：78C8A0A35964056331B7E4F23D6DAAFE8624832E6C00661D4ADEF4D3EC8209E5（未改变共享base源码，因此本批复用已验证base）。
- full638个Carpet类、base0；62个严格Mixin类、2296个本地Clip class字节、两段补丁SHA链、87个最新导入源postimage全部通过。
- 构建3分30秒成功，17/17 source patches重放。新增规则实服10/10通过，禁用模块原生默认捕获1/1通过，均正常stop/exit0、无强杀。第17批四轮切换矩阵全部通过，运行时SHA对应full/base，均exit0/无强杀；构建清单见artifacts/Lophine-26.3-Carpet-batch17-build-manifest.json。
- 第16批完整依赖与瘦身两种包都已完成四轮模块矩阵；瘦身构建最终成功（20分29秒，移除111库/保留3库），并非已取消。

## 已验证功能子集

- 前四批24条局部规则/51项原生行为检查：含工具/方块规则、TNT初速度、creativeFlySpeed/Drag、placementRotationFix等；不代表完整TNT/爆炸/红石迁移。
- 0016 xpNoCooldown：22native+1config核心检查通过，额外7项回调验收通过；2项原生单份诊断单独记录，O05/O08–O11仍待补。
- 0017 structureBlockIgnored：保留调用者和STRUCTURE_VOID忽略项，追加当前配置。实际旧包3项准确失败，新包10项全部通过；模块禁用默认捕获也通过。尺寸上限/客户端渲染/协议未混入。
- 玩家登录/退出、Carpet握手与规则载荷、原生命令准入/权限/插件预处理取消改写/回复/限流/退役均有原生子集验证。
- 假人创建、跨区ACK、退出保存、clean restart驻留名册恢复seed/resume/disabled已通过；不等于shadow/动作完整持久化/崩溃恢复。
- Scarpet部分容器/实体原生接口、受管解释器与上下文、task/协程/owner等待让出执行权、epoch冻结和授权closing前置已验证；任意菜单UDF仍拒绝。
- Logger/HUD owner投递、快照、会话订阅代数、Global TPS/MSPT/包计数、插件footer保留恢复已验证。
- phase6精确ArmorStand marker provider：真实两owner移除终态、回调/索引/追踪/退休和真实native child等待通过；保留batch13失败→14修正证据。
- phase7A异步actual-owner：26bootstrap以及真实两个owner/视图取消/真实child/读租约/兄弟失败通过；既有marker与closing-r2回归通过。未接正式stop gate。

## 当前未集成的候选与审查边界

phase7B仅在validation/carpet-runtime/phase7b：4个helper候选，有限世界快照/原始endpoint去重/私有actual回执/按世界读租约。独立初审发现的问题已逐项先RED再修正；root再次targeted javac+28bootstrap通过，原始冻结证据保留。

最后独立复核agent遇资源额度错误，最终候选尚无独立CLEAN报告；不将其视为已审批或已实服验证。候选未进入运行包。fake dump、密集真实终态开销、目的世界独立租约/late-child、NMS扫描仍待完成。

第17批新规则已有独立前置范围审计和root自查，最终候选的额外独立代码复核同样未完成；留待后续总体审查，不称已完成贡献审查。

## 后续工作

1. 第17批四轮切换矩阵及构建清单已完成，后续批次继续保持同样检查。
2. 完成phase7B最终复核及缺失的测试，再决定接入和原生扫描验证；不开启未证明的正式关闭流程。
3. 继续剩余Scarpet公共/script事件/世界实体库存API、假人shadow/热卸载与动作持久化。
4. 继续mobcaps/counter/ScarpetHUD与更多producer，活塞/红石/区块/爆炸以及AMS/ORG/TIS规则。
5. 正式关闭流程需在halt前冻结生产者、保留owner调度、完成真实任务/marker清理和dump；不能靠超时或取消future假装完成。

## 文档入口

- CARPET_STAGE_CHANGELOG.md：按阶段的简明改动说明。
- CARPET_REMAINING_PLAN.md：总体计划和每批验收要求。
- CARPET_REMAINING_LEDGER.md：逐批决策、真实失败/修正、验证和限制。
- CARPET_CLOSE_COORDINATOR_PLAN.md：关闭流程专项设计。
- CARPET_MIGRATION_INVENTORY.json / CARPET_BATCH_IMPLEMENTATION_SNAPSHOT.json：589来源行/398目标/1434hunk库存与当前62Mixin类的实现证据；只标partial，不以编译覆盖全部hunk。
- validation各子目录：冻结源码、差异、哈希、TRANSFER/审查报告与测试证据。旧status快照保留在validation/review/CARPET_CURRENT_STATUS.before-batch17.md，历史失败不删除。