# Remaining custom Carpet mixins

Local snapshot after the nearby fake-player inventory addition on 2026-12-11. Baseline `30907fd8`;30 custom classes and32 native mixins (62 total,15 configurations). The previous29 compatibility classes are unchanged; one inventory safety hook is new.

The previous conditional migration candidate list is now empty. The29 previously audited classes preserve bridge or compatibility contracts; the additional class supports the newly restored inventory feature. They are not a backlog that can be removed by renaming packages. This inventory covers registered mixins, not every helper or every unimplemented Carpet feature.

| Class (`fun.bm.lophine.carpet.` prefix) | Function | Classification |
| --- | --- | --- |
| `player.CommandFailureMixin` | 原生失败消息路径的请求关联错误收集 | 保留原生命令回执桥（无同语义原生 Mixin） |
| `player.CommandOutputMixin` | 当前命令域非 overlay、无回调发送的输出收集 | 保留原生命令回执桥（无同语义原生 Mixin） |
| `player.CommandPlayerOutputMixin` | 玩家可见性准入后、传输回调创建前收集系统消息 | 保留原生命令回执桥（无同语义原生 Mixin） |
| `logger.mixin.ConnectionPacketCounterMixin` | 网络收发原子计数，供 global HUD 窗口消费 | 保留 Paper/并发兼容契约 |
| `mixin.CommandsMixin` | Paper Commands 三参数构造器的幂等引导和命令注册 | 保留 Paper/并发兼容契约 |
| `rules.SculkSensorRangeMixin` | sculkSensorRange 默认值替换并保留 Paper rangeOverride | 保留 Paper/并发兼容契约 |
| `rules2.AmethystDropsMixin` | movableAmethyst 丝触掉落，遵守 Paper includeDrops | 保留 Paper/并发兼容契约 |
| `rules2.EntityCollisionLimitMixin` | maxEntityCollisions 接入 Paper 预算及挤压语义 | 保留 Paper/并发兼容契约 |
| `rules2.ServerMotdMixin` | customMOTD 作为 Paper ping 事件默认值 | 保留 Paper/并发兼容契约 |
| `fakeplayer.mixin.ConnectionMixin` | 真实连接 listener 绑定及关闭回调接口 | 保留 Folia 桥接/所有权边界 |
| `fakeplayer.mixin.PlayerDataStorageMixin` | 停服假人 player-data 保存成功回执 | 保留 Folia 桥接/所有权边界 |
| `fakeplayer.mixin.PlayerListMixin` | 假人 pending-login 身份预留与冲突准入 | 保留 Folia 桥接/所有权边界 |
| `fakeplayer.mixin.ServerGamePacketListenerMixin` | 假人原生连接 tick、loading 与跨区 teleport ACK | 保留 Folia 桥接/所有权边界 |
| `org.mixin.FakeInventoryDragMixin` | 假人背包拖拽事件后重新验证、取消失效分配并保留原生鼠标物品返还 | 新增功能的 Folia 菜单安全桥 |
| `mixin.MinecraftServerMixin` | Folia 启动、恢复、最终保存、detach 生命周期 | 保留 Folia 桥接/所有权边界 |
| `mixin.RegionizedServerMixin` | global owner 的 Carpet/Scarpet/HUD tick | 保留 Folia 桥接/所有权边界 |
| `player.NativeClientCommandMixin` | 复用原生命令准入、实体调度与退役终态 | 保留 Folia 桥接/所有权边界 |
| `player.PlayerListMixin` | 原生加入/退出上的网络握手与 logger 清理 | 保留 Folia 桥接/所有权边界 |
| `rules.PistonPushLimitMixin` | pushLimit 单次快照、扩展活塞遍历 owner/loaded 准入 | 保留 Folia 桥接/所有权边界 |
| `rules2.ForceLoadLimitMixin` | Folia forceload 调度体的数量快照、限幅与同值报错 | 保留 Folia 桥接/所有权边界 |
| `rules2.GuardianConversionMixin` | 闪电守卫者转化的 owner、事件原因与成功后移除 | 保留 Folia 桥接/所有权边界 |
| `scarpet.AbstractContainerMenuMixin` | 菜单 listener 快照、data slot 与同步 UDF 拒绝边界 | 保留 Folia 桥接/所有权边界 |
| `scarpet2.AbstractHorseMixin` | 带实体 owner 检查的马库存访问 | 保留 Folia 桥接/所有权边界 |
| `scarpet2.LivingEntityMixin` | 带实体 owner 检查的跳跃状态接口 | 保留 Folia 桥接/所有权边界 |
| `scarpet2.MobMixin` | 带实体 owner 检查的 AI、临时任务及持久性接口 | 保留 Folia 桥接/所有权边界 |
| `scarpet2.ServerPlayerGameModeMixin` | 带玩家 owner 检查的破坏进度接口 | 保留 Folia 桥接/所有权边界 |
| `xp.PlayerXpMixin` | xpNoCooldown 原球顺序触碰及逐球所有权验证 | 保留 Folia 桥接/所有权边界 |
| `perf.RecipeManager_getRecipeForMixin` | Carpet-Fixes 配方匹配去除 stream/reduce，保留 Paper 选择顺序 | 独立性能移植类（Carpet-Fixes 来源） |
| `rules.HugeFungusFeatureMixin` | thickFungusGrowth 的栽种分支与随机数消耗语义 | 保留现有规则语义，须先拆原生捆绑功能 |
| `rules3.PrimedTntMotionMixin` | TNT 初始角度/动量规则，保留原随机数消耗 | 保留现有规则语义，须先拆原生捆绑功能 |

## Remaining work boundary

The former two conditional codec candidates have been merged into one adapted native source while retaining packet-scoped behavior. The previously audited29 custom implementations retain bridge, threading, Paper event, performance-port or rule-semantic contracts. The local fake-player inventory feature adds one scoped safety hook; it does not remove any of those29. Their future migration requires equivalent implementations, not package renaming. This does not mean all Carpet features are implemented.

## Validation boundary

Codec baseline and replacement each passed35 cases; previous25 and101 regressions and enabled/disabled/reenabled runs passed. Exact transformed client2/server1 injection counts were verified. Focused real-client Carpet menu/reconnect and Jade growth-display checks were completed; flight testing was operator-reported with rule changes logged. Both manual runs stopped normally. Publication to the existing experimental branch was authorized after these checks. See [the checkpoint](NATIVE_CODECS_20261211.md) and [receipts](records/native-codecs-20261211.json).

The [GCA six-row inventory feature](FAKE_PLAYER_GCA_20261211.md) restores equipment/offhand and action controls, with48 focused checks, prior161 checks and the module matrix passing. It adds the single drag safety hook shown above; counts are30custom/32native. The operator authorized submission after real-client interactions, without a separately reported per-control visual checklist.
