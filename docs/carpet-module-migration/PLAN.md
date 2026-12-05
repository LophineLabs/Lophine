# 剩余 Carpet 功能迁移总计划

> 发布说明：这是本地执行计划的归档。原文的不提交要求适用于验证阶段；用户随后授权向 Suisuroru/Lophine 发布此检查点。其余功能范围、测试要求和禁止操作主服的限制保留。

> 执行来源 CARPET_MODULE_HANDOFF.md 与原 mixin-injections.md。使用 writing-plans/subagent-driven-development 逐项推进；已有生命周期批次作为基线，不把单批通过称为全量完成。

**目标**：按来源逐项恢复剩余 Carpet/Scarpet/AMS/ORG/TIS 功能，保留可移除模块、Folia线程归属、默认关闭时原行为与可重放补丁。
**工作根目录**：<WORKSPACE>。全部源码、缓存、测试、报告在E；主仓库不暂存、不提交、不推送，不操作GitHub。
**架构**：扩展源码和Mixin属于可选carpet模块；主干Minecraft保持无Carpet调用。源自旧extend的新增辅助类按来源归入模块；Mixin required与defaultRequire保持严格。每批先测试缺失行为，再实现并验证实际规则，不靠命令能显示判断完成。

## 批次与完成条件

- [x] 前序base/full Java编译、两段打包、模块开关启动验证。
- [x] 前序核心生命周期、基础脚本调度/tick/关闭、4个accessor、真实全局应用与模块开关矩阵。
- [x] 生成原始全部注入的逐项库存，记录origin/path/hunks/helper依赖、已迁移/部分/待迁移状态。库存解析与源patch对照，不能只按编号口算。
- [x] 普通方块/物品/局部区域规则前两批（18条规则/26项原生检查通过，第三批3条/10项build8 GREEN通过）：逐个读旧patch与pristineMixin和当前目标方法，建立原版差异测试，再注册模块Mixin。
- [x] 玩家登录退出、共享注册状态并发、Carpet握手和载荷解码/分发，重连/退出/不同区域线程与原生命令准入均实服验证。后续更多payload另按库存迁移。
- [ ] Scarpet剩余容器/实体/世界/命令/事件接口，逐个补齐Mixin协议，建立正反例和所有权验证。
- [ ] 假人行为与保存/登录迁移：native准入、transport、动作、传送ACK、退出保存已通过；clean restart自动名册已通过seed/resume/disabled三阶段；shadow、热世界卸载与崩溃恢复待迁移。
- [ ] HUD、计时、mobcaps/生成采样、维度事件：Global TPS/packets与日志owner投递已过实服测试；mobcaps、counter、Scarpet HUD及更多producer仍待迁移。
- [ ] 活塞/红石/区块/爆炸等复杂规则，按旧Folia修复语义迁移，保持事件和时序。
- [ ] AMS/ORG/TIS按原来源逐项迁移辅助类与目标注入，避免全部塞入公共补丁。
- [ ] 全量库存复核，所有已宣称完成项均关联源码、补丁与实际验证；保留未测/不兼容项，不能伪称完整。

## 每批固定步骤

1. 读目标方法、调用路径、现有Lophine/Paper修改，定位冲突与区域所有者。
2. 真实差异测试：同一隔离环境中规则off/on、基础产物缺失行为先失败。
3. 修改导入树的独立包；每个批次配置独立namespace防止普通Carpet类被误当Mixin，ExtendModule+remap=false。
4. 按来源导出source-patch，配置清单full-only；不可只改ignored源码。
5. 顺序执行完整编译、启动与行为测试；多agent共享目录时只允许一个Gradle构建，禁止import覆盖未导出的编辑。
6. 独立复核，修复重要问题后重导入比较内容哈希，验证base无类/配置与full正确重建。
7. 更新库存和当前状态，存E盘测试包；不结束整个目标直到逐项工作已处理或出现必须外部输入的实际阻塞。

## 当前分工

- root：总清单、集成/导出、构建slot、服务器验证和复核协调。
- carpet_rule_batch：首批局部规则，仅carpet.lophine.rules和该批config，行为探针在validation/carpet-rules。
- carpet_player_protocol：玩家/协议，仅carpet.lophine.player与协议处理类和该批config，线程安全与握手测试。
- carpet_inventory：只读解析旧清单/patch，输出库存和依赖报告，不改源码或运行Gradle。

## 决策约束

- 用户明确要求继续所有剩余迁移，不能以本批10个规则通过代替整体完成。
- 区域范围不可盲目扩张；需要跨区状态时调度到所有者并以完成语义返回，不绕过线程检查。
- 暂不修改上游引用或发布版本；Clip/Weight继续本地构建，Gradle init确保Clip实际来自本地。
- 原有carpetVersion字符串数字依赖限制、预置配置兼容及默认规则值须在相关批次审查。
