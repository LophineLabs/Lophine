# 为 Lophine 贡献代码

[English](./CONTRIBUTING_EN.md) | **中文（简体）** | [中文（繁體）](./CONTRIBUTING_ZH_TW.md) | [日本語](./CONTRIBUTING_JP.md)

感谢你参与 Lophine。请在 PR 中说明问题、实现方式和验证结果，让维护者能够理解变更及其维护成本。使用编码代理时，还需遵循根目录的 [AGENTS.md](../AGENTS.md)。

## 开发环境与首次构建

- 安装 Git 和 JDK 25，使用仓库自带的 Gradle Wrapper。当前编译工具链和 CI 都使用 Java 25。
- Minecraft 版本、Folia 基准及插件版本以 `gradle.properties`、`settings.gradle.kts` 和模块构建配置为准。
- Windows 下请启用系统和 Git 的长路径支持，参见 [Windows 文档](https://learn.microsoft.com/windows/win32/fileio/maximum-file-path-limitation)与 [Git for Windows FAQ](https://gitforwindows.org/faq.html#i-get-errors-trying-to-check-out-files-with-long-path-names)。
- 建议使用个人账户 Fork，在与目标分支对应的工作分支上开发。先检查 `git status`，保留已有修改。

以下命令均在主仓库根目录执行。示例使用 PowerShell；Linux/macOS 请将 `.\gradlew.bat` 替换为 `./gradlew`。

```powershell
java -version
git --version
.\gradlew.bat applyAllPatches --console=plain --stacktrace --no-daemon
.\gradlew.bat :lophine-server:compileJava --console=plain --no-daemon
.\gradlew.bat createPaperclipJar --console=plain --no-daemon
```

Paperclip JAR 输出到 `lophine-server/build/libs/`。`applyAllPatches` 准备上游源码并应用各层补丁；首次运行需要下载依赖。运行前保存或导出已有生成源码修改，应用补丁可能重新创建这些目录。

## 找到正确的修改位置

Lophine 使用 ComfreyWeight 的多层补丁流程，基于 Folia，并继承 Paper 和 Minecraft 源码。直接维护的文件与应用补丁生成的文件需要分别处理。

| 修改范围 | 编辑位置 | 主仓库保存位置 |
| --- | --- | --- |
| Lophine 自有实现、配置、资源及测试 | `lophine-server/src/main/`、`lophine-server/src/test/` | 直接提交文件 |
| Lophine 新增 API 及测试 | `lophine-api/src/main/`、`lophine-api/src/test/` | 直接提交文件 |
| Minecraft Java | `lophine-server/src/minecraft/java/` | `lophine-server/minecraft-patches/features/` |
| Minecraft 原版资源 | `lophine-server/src/minecraft/resources/` | 当前没有对应的功能补丁导出任务 |
| Paper 服务端源码、资源及测试 | `paper-server/` | `lophine-server/paper-patches/features/` |
| 现有 Paper/Bukkit API | `paper-api/` | `lophine-api/paper-patches/features/` |
| Folia 自有服务端或 API 文件 | `folia-server/`、`folia-api/` | 对应模块的 `folia-patches/features/`，以当前配置为准 |
| 模块构建脚本 | `lophine-*/build.gradle.kts` | 直接维护对应模块已有的 `build.gradle.kts.patch` |

主仓库通常忽略应用补丁后的源码和构建脚本，只改这些文件无法保留变更。Lophine 自有的类、资源和测试直接在主仓库维护，无须生成补丁。提交时记得将这些目录中的新增文件加入 Git 跟踪。

## 功能补丁的归属与导出

**禁止生成单文件补丁（per-file patches）**，包括小范围修改和隔离副本中的临时导出。

**修复已有功能必须合并到对应的现有功能补丁（`features/*.patch`）中。** 即使只改一个上游文件，或原补丁从未涉及该文件，也必须遵守。禁止另加修复补丁或回退补丁。修复涉及多个功能时，按归属分别合入。

### 修复已有功能

生成源码有独立的 Git 历史。先在目标目录运行 `git rev-parse --show-toplevel` 和 `git status`，在完整应用补丁的源码上开发和验证。结合实现、调用方、`git log` 和 `git blame` 确认所属功能提交。`file` 标记该层的 File Patches 提交，使用 `file..HEAD` 查看后续功能提交。

以下以 Minecraft 为例。将示例路径替换为相对于生成仓库的实际文件路径，将 `<target-hash>` 替换为所属功能提交的哈希。若变基会影响其他工作，先使用隔离副本。禁止在主仓库执行这次变基。

```powershell
git -C lophine-server/src/minecraft/java log --oneline file..HEAD
git -C lophine-server/src/minecraft/java add -- path/to/ChangedClass.java
git -C lophine-server/src/minecraft/java commit --fixup=<target-hash>
git -C lophine-server/src/minecraft/java rebase -i --autosquash '<target-hash>^'
```

检查并保存变基计划，确保修复合入原功能提交，并保留后续提交及顺序。如有冲突，按功能归属解决后再继续。

### 新增独立功能

为独立的新功能创建补丁时，先在对应的生成仓库实现并验证功能，再创建功能提交。以下仍以 Minecraft 为例。

```powershell
git -C lophine-server/src/minecraft/java status --short
git -C lophine-server/src/minecraft/java add -- path/to/ChangedClass.java
git -C lophine-server/src/minecraft/java commit -m "Describe the feature"
```

### 导出并检查

在主仓库根目录选择对应层的命令，用 `--dry-run` 检查任务图。确认任务图中没有单文件补丁重建任务后，去掉 `--dry-run` 再执行，**保留 `-x` 及其后的完整任务名**，防止 Gradle 连带生成单文件补丁。其他层的任务可用 `.\gradlew.bat tasks --all :lophine-server:tasks --all --console=plain` 查询。

| 修改层 | 导出前检查 |
| --- | --- |
| Minecraft Java | `.\gradlew.bat :lophine-server:rebuildMinecraftFeaturePatches -x :lophine-server:rebuildMinecraftFilePatches --dry-run` |
| Paper 服务端 | `.\gradlew.bat :lophine-server:rebuildPaperServerFeaturePatches -x :lophine-server:rebuildPaperServerFilePatches --dry-run` |
| Paper API | `.\gradlew.bat :rebuildPaperApiFeaturePatches -x :rebuildPaperApiFilePatches --dry-run` |
| Folia 服务端 | `.\gradlew.bat :lophine-server:rebuildFoliaServerFeaturePatches -x :lophine-server:rebuildFoliaServerFilePatches --dry-run` |
| Folia API | `.\gradlew.bat :rebuildFoliaApiFeaturePatches -x :rebuildFoliaApiFilePatches --dry-run` |

导出后检查所有改动，包括暂存区和未跟踪文件。

```powershell
git status --short --untracked-files=all
git diff HEAD -- '*.patch'
git diff --check HEAD
```

修复已有功能时，确认只有对应的功能补丁发生变化，且没有新增补丁文件。排除无关的格式和补丁元数据变化。在隔离副本或确认没有未保存修改的生成树中重新运行 `applyAllPatches`，验证重放后的源码。

## 归属、代码风格与兼容性

- Carpet、Scarpet 和公共适配归入 Carpet 补丁；AMS、ORG、TIS 按来源放入各自补丁。同一类中的混合改动也按配置 `section` 和实际实现划分。先检查当前文件名，不依赖固定补丁编号。
- 拆分或重排补丁后，完整生成源码应与原版本一致，除非本次明确修改行为。保留后续补丁内容和必要应用顺序。
- 遵循相邻代码风格。上游代码修改使用有意义的 `// Lophine - ...` 或 `// Lophine start/end - ...` 标记，保留上游注释、作者与许可证。复杂功能在补丁提交正文解释原因和维护要点。
- Folia 代码需确认实体、区块和可变状态的线程归属，检查跨区域调度、卸载、移除及停服过程，不能仅以“异步执行”作为线程安全依据。
- 保持插件事件、API 契约、持久化格式和默认配置兼容。性能修改应说明机制、场景和测量结果，不能将推测写成已测收益。

## 配置与本地化

使用现有 `@ConfigClassInfo`、`@ConfigInfo` 和共享 `ConfigPaths`，检查读取、默认值、运行时修改、保存及旧路径迁移。注释刷新应保留用户值。Carpet 扩展沿用 `carpet` 层级和对应来源的 section。

配置名称或说明变化时，直接更新 `lophine-server/src/main/resources/assets/lophine/lang/zh_cn.json` 中受影响的键，保留格式占位符。简体中文是 Crowdin 的源语言，也是贡献者唯一直接提交到仓库的语种；`assets/lophine/markdown/zh_cn/` 下的源文档同理。

其他语言（含 `en_us`、`zh_tw`）在 [Crowdin 项目](https://crowdin.com/project/lophine)上翻译。`.github/workflows/auto-update-upstream.yml` 的 `lang` 任务每日上传简体中文源文件，下载全部译文覆盖 `lang/` 与 `markdown/` 下的对应文件，并通过 `crowdin-sync-daily` 分支自动创建或更新同步 PR。不要在功能 PR 中手工编辑这些译文文件，改动会被下一次同步覆盖；译文修正请在 Crowdin 上提交。

```powershell
.\gradlew.bat verifyLangFiles --console=plain
```

该任务只校验 `zh_cn.json`：JSON 结构、键为字符串、值为非空字符串。其他语言文件由 Crowdin 同步产生，不参与校验，因此通过不代表各语种完整或与简体中文键对齐。`sortLangKeys` 会重写全部语言文件（含 Crowdin 译文）的顺序，仅在需要排序时执行，并检查全部改动。

## 验证与提交 PR

按修改范围选择检查，纯文档变更不必编译服务端：

```powershell
git diff --check
.\gradlew.bat :lophine-api:compileJava :lophine-server:compileJava --console=plain --no-daemon
.\gradlew.bat :lophine-server:test --tests 'package.RelevantTest' --console=plain --no-daemon
```

测试过滤器需替换为实际测试。补丁变更应在隔离副本或确认无未保存修改的生成树中重新运行 `applyAllPatches`；交付服务端时再构建 `createPaperclipJar`。API 变更同时检查实现与调用方，协议或插件兼容性需验证相应客户端/插件的实际交互。

`runDevServer` 使用源码集输出，Java 修改后需重新编译并重启。用独立测试目录和明确配置验证，不使用生产世界；运行者自行阅读 EULA 并决定是否接受。可选测试插件通过 `test-plugin.settings.gradle.kts` 启用。

PR 前检查主仓库与生成仓库的差异，确认源码已导出，不夹带缓存、构建产物、运行世界或无关修改。描述问题及触发条件、最终行为、兼容性或线程影响、实际检查和未验证范围。编译通过不能替代真实客户端验证。贡献者应理解并负责代码与说明；如使用 AI 辅助，请如实说明有意义的参与方式，并复核输出。
