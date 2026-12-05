# Carpet 模块迁移阶段改动说明

更新：2026-12-05。主线目标：完成交接文档第3步剩余Mixin迁移；第4步base/full构建链路已打通，随功能批次重复验证。不是完整Carpet已经完成。全部工作在E盘，不提交或推送GitHub。

## 构建与模块基础

- Clip、Weight使用本地构建；base不包含Carpet，full包含可选Carpet模块。
- 两段补丁为原版→base、base→full，后一段标记carpet；配置关闭模块时启动base。不是运行中热卸载。
- Mixin按独立包和配置注册，严格校验注入位置；普通helper不放入已配置Mixin包子树。
- 持久变更在carpet-module/source-patches、直接维护的carpet-module/src和对应build.gradle.kts.patch；不能只留在会被重导入的生成树。

## 已落地功能批次

| 批次/归属文件 | 代码改动 | 实际验证与边界 |
| --- | --- | --- |
| 0001–0005 | 去除Fabric依赖、访问接口、容器/天气兼容、服务端桥接、生命周期Mixin | base/full编译和启动通过；后续生命周期功能继续更新所属补丁 |
| 0006、0009、0014、0015 | 前四批局部规则，包括工具/方块规则、TNT初速度、飞行速度/阻力及放置旋转等 | 合计24条规则、51项原生行为检查；不代表完整TNT/红石/爆炸机制已迁移 |
| 0007 | Carpet玩家握手、载荷与原生命令准入 | 登录/重连、权限、预处理取消/改写、回复、限流与退役验证 |
| 0008、0011 | Scarpet部分原生接口与容器/实体前置适配 | 已验证子集；任意菜单UDF回调仍拒绝，不宣称完整脚本API可用 |
| 0010及所属生命周期适配 | 假人登录、跨区ACK、退出保存、正常重启驻留名册恢复 | seed/resume/disabled实服验证；shadow、动作持久化与崩溃恢复待做 |
| 0012及直接runtime helper | 受管解释器、任务/上下文、owner执行、冻结与授权closing前置 | bootstrap与原生回归；公共script/事件/正式stop gate尚未全部接入 |
| 0013 | Logger/HUD订阅、快照、owner投递、Global TPS/MSPT与包计数 | 跨区原生测试；mobcaps、counter、更多producer待做 |
| 0016 | xpNoCooldown合并球拾取与事件兼容，owner/移除边界 | 22项native+1项config核心检查，另7项回调验收；2项诊断单独记。退休/跨区/重启/压力等覆盖仍待补 |

完整字段、目标类、每项来源和测试日志见CARPET_MIGRATION_INVENTORY.json、CARPET_BATCH_IMPLEMENTATION_SNAPSHOT.json与CARPET_REMAINING_LEDGER.md。表格是概览，不替代逐hunk库存。

## 关闭协调与跨区清理子阶段

| 阶段 | 改动 | 当前结论 |
| --- | --- | --- |
| phase3–5 | guest生命周期、CloseScope票据、Global/Entity owner适配 | 已有bootstrap与原生子集验证；不授予异步线程直接读写世界权限 |
| phase6 / batch14 | 精确ArmorStand标记移除、原生子任务等待、Moonrise真实终态检查 | 两个真实owner验证通过；保留batch13失败证据，未用超时伪造成功 |
| phase7A / batch16 | ScarpetInterpreter、EntityActor共享异步owner提交，私有actual回执先登记后发布，取消视图不提前完成真实任务 | 26项bootstrap及两owner实服测试通过；既有marker/closing回归通过 |
| phase7B / staging | CloseScope、GlobalActor、MarkerRemoval与新MarkerScan，有限快照、去重、按世界租约与失败聚合 | 原候选28项bootstrap通过，但独立review发现双世界中断继续发布、探针同步及禁用suppression时错误丢失；正在补回归和修正。未集成、未做NMS扫描实测 |
| 后续 | 生产者冻结、公共/host关闭路由、真实dump顺序、native pre-halt gate | 未接线；不得将dormant helper通过说成完整停服协调完成 |

## 第16批产物与验证

- 完整依赖包：artifacts/Lophine-26.3-Carpet-batch16-bundled-test.jar。
- 瘦身包：artifacts/Lophine-26.3-Carpet-batch16-test.jar。构建最终正常完成（20分29秒），移除111项可下载依赖，保留3项；此前远程校验等待不是服务端卡死。
- 两包对应相同full运行时SHA：4BC48DAC35937F857CDEB09FEB7A0E316BFE7B8F16E280F81566946A1B7E9ABF；base SHA：78C8A0A35964056331B7E4F23D6DAAFE8624832E6C00661D4ADEF4D3EC8209E5。
- 完整依赖包四轮模块矩阵全部通过（Done/Probe=true、exit0、无强杀）。瘦身包已验证本地Clip2296class字节、61个严格Mixin、full637/base0、两段补丁SHA链；独立四轮启动矩阵也已全部通过（exit0、无强杀），结果见logs/carpet-batch16-slim-startup-matrix-results.json。

## 每次后续更新要求

每一阶段写明：旧行为与目标、改动文件和来源、线程归属、失败对照、通过证据、性能成本与未验证边界。集成前独立复核；构建前先持久导出；运行包与源码哈希对应。主仓库暂存/提交/推送继续保持为空。
## 第17批：结构方块保存忽略规则

- 持久文件：carpet-module/source-patches/0017-carpet-structure-ignored-rule.patch（新增StructureIgnoredMixin和CarpetSettings声明volatile）；直接资源lophine-carpet-rules5.mixins.json、META-INF/lophine/module-mixins.list。
- 行为：在原生保存的忽略列表上追加配置方块，保留STRUCTURE_VOID和调用者已有忽略项。无效配置回退到默认；正常命令验证仍拒绝未知ID；source-null同步和重置按当前规则文本生效。
- 旧包实际对照：10项检查中stone、airSourceNull、explicitStone恰好3项失败，均是实际捕获palette不匹配。新包使用同一冻结probe/JAR，10项全部PASS，正常stop退出0无强杀。
- 完整依赖包artifacts/Lophine-26.3-Carpet-batch17-bundled-test.jar，SHA0696C935D844C5BFBA7F5A5BD5385665EFCC3B424BC3FF2F532675379A9F0B94；full SHA20D615DDB7F38E6EC4A5593CAAB8776E4BCE4AFAB9AB36C386579CA176EE18C0。构建3分30秒成功，17/17源码补丁重放，87最新源内容一致；62严格Mixin、full638/base0、Clip2296类与两段SHA链通过。
- 禁用Carpet默认捕获检查与四轮模块切换矩阵仍在收尾；候选独立代码审查未完成，已有独立范围审计和root自查，不能冒称独立批准。

## phase7B本轮修正与root复跑

原候选独立review暴露普通中断继续后续世界、suppression-disabled丢失败和fixture竞态；修正复核又发现重复endpoint在中断点未登记租约及异常合并重复克隆造成高分配。作者保留4个精确行为RED并逐项修正，root完整重跑targeted javac+28bootstrap全部通过，原始证据未覆盖。有限快照清理仍在隔离目录，最终独立复核、NMS扫描、dump/密集终态成本/目的世界独立租约测试未完成，因此未集成正式运行包或stop gate。
## 第17批验证闭环完成

新版四轮模块矩阵全部通过，full20D615.../base78C8...对应，Done/Probe=true、exit0/Forced=false。构建清单artifacts/Lophine-26.3-Carpet-batch17-build-manifest.json。结构规则native10/10、禁用默认捕获1/1和四轮切换均完成。最终独立候选复核待补，不称总体迁移或贡献审查完成。phase7B仍隔离待复核与NMS/dump/lease证据，未混入17运行包。主索引为空、未提交或推送。矩阵脚本结束后的自动JSON复制因LASTEXITCODE未设而跳过，root按四项SHA与结果重新核验后手动冻结；不影响原有实服结果。