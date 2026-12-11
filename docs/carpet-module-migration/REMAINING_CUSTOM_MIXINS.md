# Remaining custom Carpet mixins

Snapshot after the native player bridge migration on 2026-12-11. Baseline `76ec7f57`; 31 custom classes and31 native mixins (62 total,14 configurations).

Two codec classes are conditional migration candidates. The other 29 preserve bridge or compatibility contracts; they are not a backlog that can be removed by renaming packages. This inventory covers registered mixins, not every helper or every unimplemented Carpet feature.

| Class (`fun.bm.lophine.carpet.` prefix) | Function | Classification |
| --- | --- | --- |
| `player.ClientboundPayloadMixin` | 游戏和配置阶段发出的 Carpet payload codec 追加 | 可继续迁移，但须适配或成组替换 |
| `player.ServerboundPayloadMixin` | 服务端收到的 Carpet payload codec 定点追加 | 可继续迁移，但须适配或成组替换 |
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

## Conditional candidates and constraints


### `fun.bm.lophine.carpet.player.ClientboundPayloadMixin`

原生 pristine 在 CustomPacketPayload.codec 全局入口递归调用并用 CarpetTaintedList 防重；自定义只复制目标 packet 的既有列表后追加 server-safe CarpetProtocol codec，保留其 fallback。原生引用已移除的客户端 CarpetClient，且其全局覆盖面与 packet 定点追加不同。这是专用服务端/协议兼容与作用域取舍，不是 Folia 线程模型必然要求自定义包；可以适配原生实现，但不能直接启用。 本项明确要求 gameplay/configuration 两处命中；只覆盖一处会丢失其中一种协议阶段。

### `fun.bm.lophine.carpet.player.ServerboundPayloadMixin`

原生 pristine 在 CustomPacketPayload.codec 全局入口递归调用并用 CarpetTaintedList 防重；自定义只复制目标 packet 的既有列表后追加 server-safe CarpetProtocol codec，保留其 fallback。原生引用已移除的客户端 CarpetClient，且其全局覆盖面与 packet 定点追加不同。这是专用服务端/协议兼容与作用域取舍，不是 Folia 线程模型必然要求自定义包；可以适配原生实现，但不能直接启用。



## Validation boundary

The native-player baseline and replacement passed the same25 checks; prior101 regressions and module enabled/disabled/reenabled passed. The operator accepted manual behavior, with logs confirming handshake, settings/script feedback and fake-player commands; separate reconnect and same-name respawn are not independently log-verified. The test server stopped normally. See [the player migration checkpoint](NATIVE_PLAYER_BRIDGES_20261211.md) and [scoped receipts](records/native-player-bridges-20261211.json). The earlier flight/structure results remain in their own checkpoint.
