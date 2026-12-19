# Carpet 可选模块迁移：阶段性代码交付

> See the [26.3 follow-up to 915d8506](HANDOFF-915d8506.md) for the current registration list, operator limits and verification results. The checkpoint below records an earlier state.

这是基于 `exp/new-module-framework-test`、基线提交 `56122fd416f3a6d293b6aea1bf7f822fdc95ffdf` 的阶段性检查点，**不是完整 Carpet 迁移完成版**。

本次提交包含已集成到第 17 批测试构建的持久代码、Clip/Weight 配套补丁、代码改动说明和测试记录。不包含构建缓存、服务器世界、运行包、认证信息或尚未集成的 phase7B 扫描候选。

同一协作仓库中，[clip](https://github.com/Suisuroru/Lophine/tree/clip) 与 [weight](https://github.com/Suisuroru/Lophine/tree/weight) 分支分别保存对应工具的实际源码和原历史；本分支继续保存 Lophine。

## 阅读顺序

1. [当前状态与未完成范围](STATUS.md)
2. [按阶段的代码改动](CHANGES.md)
3. [原始执行计划](PLAN.md)和[逐批历史记录](HISTORY.md)
4. [验证说明](TESTING.md)与 [records](records/)
5. [配套仓库补丁和构建方法](companion-patches/README.md)

原执行记录里的 `<WORKSPACE>` 表示本地隔离工作目录；其中的历史 `validation/` 和 `test-server/` 路径是证据来源，不是声称这些目录全部随仓库上传。可公开的结构化结果、日志摘录及其原文件 SHA256 已放入 `records/`；没有上传原始运行世界和所有二进制探针。

## 持久代码如何组织

| 位置 | 内容 |
| --- | --- |
| `lophine-server/carpet-module/source-patches/0001–0017` | 对固定版本 Carpet 导入源码的可重放改动，包含功能 Mixin |
| `lophine-server/carpet-module/src/main/java` | full-only 的生命周期、假人、owner/任务、协议、日志和兼容辅助类 |
| `lophine-server/carpet-module/src/main/resources` | 严格 Mixin 配置与模块配置清单 |
| `lophine-server/build.gradle.kts.patch` | full-only source set、本地模块资源、base/full 两段构建与可选模块清单 |
| `lophine-server/minecraft-patches/features/0061-…patch` | 与既有访问转换后的源码对齐的补丁上下文；此处没有新增 Carpet 调用 |
| `lophine-server/src/main/resources/assets/lophine/lang` | 驻留假人仅承诺正常停机后恢复的说明 |
| `lophine-server/carpet-module/verification/structure` | 本批结构保存功能的真实原生探针源码及可移植编译入口 |

Carpet 开启时，启动器应用 `原版→base→full` 两段补丁；禁用时只运行无 Carpet 的 base。总开关需要重启，不做运行时卸载。导入日志的 `0 redirected` 指未使用自动 `[redirect]` 草稿，不表示没有 Mixin；本检查点实际注册了 62 个严格校验的 Mixin 类。

## 当前保证与边界

- 第 17 批结构保存规则：旧包 3 项准确行为失败，新包 10 项通过；单独的无 Carpet 探针通过；四轮启停切换全部正常退出。
- base 不含 Carpet 类，full 含 638 个 Carpet 类；本地 Clip 类字节、两段 SHA 链和 87 个最新导入源码 postimage 均已检查。
- 已集成的解释器/owner/关闭前置 helper 仍有 dormant 部分。不要把它们的内部测试通过解释为公共 `/script`、所有事件、世界/实体 API 或正式停机 gate 已全部接入。
- phase7B 的有限扫描候选未上传到运行代码：最终独立复核、原生扫描及部分 dump/目的世界租约/密集成本测试仍缺失。
- 第 17 批最终候选有独立范围审计和实现者自查；最后独立候选代码审查未完成，不能把本检查点当作已有独立批准。后续提交前仍应总体复核。
- 其余假人行为、HUD/producer、复杂活塞/红石/区块/爆炸及 AMS/ORG/TIS 迁移仍待继续。

## 构建

使用 JDK 25。先按[配套构建说明](companion-patches/README.md)准备 Clip/Weight，然后在本仓库运行：

```powershell
.\gradlew.bat applyAllPatches --console=plain --no-daemon
.\gradlew.bat :lophine-server:createPaperclipJar verifyLangFiles --no-configuration-cache --console=plain --no-daemon --max-workers=2
```

首次依赖准备需要网络；缓存完备后才可加 `--offline`。正式重建应完整生成 base/full，不应直接照抄历史快速验证中的 `-x compileBaseServerJar`。完整依赖包由 `createPaperclipJar` 生成；瘦身任务 `createMorninggloryclipJar` 还会独立访问 Maven 校验依赖，即使 Gradle 传入 `--offline` 也可能等待网络。

`records/` 中的 JAR 哈希识别已经测试的本地构建，并非承诺不同提交时间、Git 元数据或环境下重建能得到相同 ZIP 字节。没有把这些 JAR 提交进源码仓库。

## AI 辅助

迁移、诊断、探针、补丁草稿、文档和部分复核由 AI 协助完成。记录区分编译、隔离探针与真实服务端结果，也保留失败与未测范围；提交者仍需负责后续代码审阅和实际验证。
