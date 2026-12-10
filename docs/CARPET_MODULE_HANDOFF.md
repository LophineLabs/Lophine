# 可选地毯（carpet）模块化改造 —— 进度与接管说明

> 面向接手的开发者。记录已完成的架构、可复现管线、当前状态、剩余工作与操作方式。
> 分支：Lophine `exp/new-module-framework-test`；配套插件 ComfreyWeight（同机 `D:/Git-Objects/ComfreyWeight`）。
> 版本：`mcVersion=26.3`、`weightVersion=1.0.6-SNAPSHOT`、`clipVersion=1.0.6-SNAPSHOT`、`foliaRef=b5c780830a3987889675871592c76668f37d88cb`。

---

## 1. 最终架构（务必先理解，勿再反复）

- **carpet = 一个依赖 MC 源码编译的独立模块**（“地毯依赖我们”，不是主干包含地毯）。
- **主干 `lophine-server/src/minecraft/java` 保持无地毯**（R1 曾把 `0131-0134` 等地毯 MC 补丁烘进主干，已回退）。carpet 对 MC 的改动改用 **mixin 编译期注入**（而非把钩子写进主干 MC 源码），否则会出现 main↔carpet 编译期循环依赖。
- **dev 构建始终含地毯（full）**；**version-1（无地毯）由 clip 的 base/full 两段生成**：
  - patch1 = vanilla → base（无地毯）
  - patch2 = base → base+carpet（full）
  - 运行期 `-Dmorninggloryclip.disableModule=carpet` 丢 patch2 → 得无地毯版。
- carpet 源码来自 **pristine 上游 fabric-carpet**，钉提交 `c6d48ab48551f28d367cfcce8a948414c2ca5f74`（= tag v26.3）。导入后逐文件移植（fabric-strip / AT / redirect / mixin）。

---

## 2. 当前状态（已验证）

- **主干无地毯 base 编译：绿**（`applyAllPatches` 干净 + `:lophine-server:compileJava -PcarpetBase` BUILD SUCCESSFUL）。
- **含地毯 full 编译：carpet 错误已从 101 降到 34**（见下表），仅剩 5 个文件（语义移植）。
- 所有 carpet 移植改动 **持久可重放**（source-patches + AT 文件都在主仓），重导入不会丢。

### 收敛过程（full 编译 carpet 错误行数）
| 阶段 | 动作 | 错误 |
|---|---|---|
| N4a | 首次拿到 carpet 真实错误面 | 101 |
| N4b-1 | `[blacklist]` 排 client/render 文件 | 74 |
| N4b-2 | fabric-strip CarpetServer/CarpetSettings/SettingsManager | 59 |
| N4c-0 | compileOnly sponge-mixin + 重加 4 个 mixin accessor 接口 | 46 |
| N4c-2 | blacklist CarpetRulePrinter（Fabric bootstrap） | 41 |
| N4c-3 | `build-data/lophine.at` widen 3 个 private/protected 成员 | 38 |
| N4c-4 | EquipmentInventory Container overrides + WorldAccess 天气签名 | 34 |

### 剩余 5 个 carpet 文件（待处理）
- `carpet/patches/EntityPlayerMPFake.java` —— `CommonListenerCookie` record 构造签名变化（按当前 MC 记录组件补齐参数）。
- `carpet/script/value/ScreenValue.java` —— `LecternMenu(...)` 构造不匹配 + `Container` 抽象方法 + client 屏（screen/handler）。
- `carpet/network/ServerNetworkHandler.java` —— 引用被 blacklist 的 `CarpetClient` 常量（需 client/server 拆分：把 HELLO/HI/CarpetPayload 等 server 侧常量抽到不受 client 影响处）。
- `carpet/script/external/Carpet.java`、`Vanilla.java` —— Fabric mod 元数据（`FabricLoader.getInstance().getModContainer/getAllMods/VersionPredicate/SemanticVersion`）→ Paper 插件等价（或直接桩化）。

> 后续 N3：让 `createMorninggloryclipJar` 真正产出两份 jar → patch1/patch2，并跑 `disableModule=carpet` 端到端验证（见 §5）。

---

## 3. 关键机制与文件位置

### 3.1 导入（ComfreyWeight 插件）
- 任务 `importExtendRepos`（core 插件，注册在 lophine-server）。
- 顶层配置：`build-data/comfreyweight.conf`
  - `[settings] importDir = carpet`（**导入到仓库根** `D:/Git-Objects/Lophine/carpet`）
  - `[imports] carpet = comfreyweight/carpet.conf`
- 每仓配置：`build-data/comfreyweight/carpet.conf`
  - `[repo] url / ref / module=carpet / part=carpet / path=fabric-carpet / patchDir=carpet-module/source-patches`
  - `[sources] src/main`（只导代码；合并进 `<importDir>/<path>`，保留 `src/main/java/...`）
  - `[redirect]`（yarn→mojmap 的 `class`/`var` 重命名，**目前为空**，按需填）
  - `[blacklist]`（不导入的文件 glob；已排 mixins/client/部分 client 文件/CarpetRulePrinter 等）
- 导入结果落在 **仓库根 `extra-module/fabric-carpet`**，是独立 git 仓；主仓 `.gitignore` 忽略 `/extra-module/`。
- **导入是破坏性重克隆**：`deleteIfPresent` + 重新 clone → 任何直接改在树里的内容都会被冲掉。**必须用 source-patches 持久化**（见 3.2）。
- 已验证：重导入后 `importExtendRepos` 依次提交 base（含 `@ExtendModule`）→ 自动 `git apply source-patches/*.patch` → 提交 “Apply N carpet source patch(es)”。

### 3.2 carpet 移植改动的持久化：source-patches
- 目录：**`lophine-server/carpet-module/source-patches/`**（主仓跟踪）。
- 现有补丁（按序应用）：
  - `0001-fabric-strip-core.patch` —— CarpetServer/CarpetSettings/SettingsManager 去 Fabric（版本常量、`EnvType.CLIENT`→false、`getConfigDir`→`config/`、`isDevelopmentEnvironment`→false）。
  - `0002-mixin-accessors.patch` —— 重加 4 个 `carpet/mixins/*Accessor` 接口（ExplosionAccessor/Objective_scarpetMixin/PoiRecord_scarpetMixin/Scoreboard_scarpetMixin）+ 去掉 BlockPistonBehaviourInterface 对已删 mixin 的死 import。
  - `0003-container-weather-adapt.patch` —— EquipmentInventory 补 Container 抽象方法；WorldAccess `setWeatherParameters(ServerLevel,...)`。
- 应用时机：`importExtendRepos` 在 base 提交后 `git apply`（`--whitespace=fix`），成功再 commit。补丁路径是 **相对 carpet 仓根**（`src/main/java/carpet/...`）。

### 3.3 访问变换器（AT）
- 文件：**`build-data/lophine.at`**（activeFork=lophine → `additionalAts` = `buildDataDir/lophine.at`；buildDataDir = 仓库根/build-data）。
- 流程：`collectLophineATsFromPatches` + `mergeLophineATs(firstFile=lophine.at)` → `runLophineSetup`（JST 应用到 `src/minecraft/java`）。
- **格式 = FML/Forge AT**（不是 Fabric AW）：
  - 字段：`public-f <类.点分> <字段名>`（**无 JVM 描述符**！例 `public-f net.minecraft.commands.CommandSourceStack namesProvider`）
  - 方法：`public <类> <方法>(<描述符>)<返回>`
  - 类/嵌套类：`public <类>` 或 `public <Outer>$<Inner>`
  - 参考 paper.at：`public-f net.minecraft.server.MinecraftServer storageSource`
- 当前已含：`CommandSourceStack$NamesProvider`、`CommandSourceStack namesProvider`、`BlockBehaviour UPDATE_SHAPE_ORDER`、`MinecraftServer$ReloadableResources`。
- ⚠️ 描述符写成 `L...;` 会让 `mergeLophineATs` 报 `Invalid FML access transformer line`。
- 生效需 `applyAllPatches` 让 `runLophineSetup` 真正重跑（改 `.at` 会失效该链）。

### 3.4 Mixin API
- carpet 里的 `@Mixin/@Accessor/@Invoker` 接口需要 Mixin API 在编译类路径：
  - 根 `build.gradle.kts` repositories 已加 `https://maven.fabricmc.net/`。
  - `lophine-server/build.gradle.kts(.patch)` 已加 `compileOnly("net.fabricmc:sponge-mixin:0.17.4+mixin.0.8.7")`。
- 运行时 mixin 注入由 MorninggloryClip 负责（本阶段只解决编译）。

### 3.5 编译开关（在 `lophine-server/build.gradle.kts.patch`）
- `-PcarpetBase`：**默认 full（含地毯）**；置该属性 → 排除 carpet 源集 + `buildDir` 改到 `lophine-server/build-base`（隔离，供 clip 的无地毯 base 二次编译）。
- `-PfakeplayerModule`：**默认排除** fakeplayer/bot 源（其 lophine-api 已删，26.4 计划移除）；置该属性才纳入。
- sourceSets.main 里 carpet：`java.srcDir(file("../extra-module/fabric-carpet/src/main/java"))` + resources（**路径是 `../extra-module/...`**，因为导入在仓库根）。
- `.gitignore`：`/extra-module/`（旧 `/carpet/` 兼容保留）、`/lophine-server/build-base/`。

### 3.6 clip 两补丁骨架（已搭，未端到端验证）
- `coreExt.baseServerJar`（`build.gradle.kts` 里设）→ `createBaseBundlerJar`（无 ExtendModule 的 version-1）→ `createPaperclipJar` staged（base→part）→ patch1/patch2。
- `createMorninggloryclipJar` 已加：`compileBaseServerJar`（RunNestedBuild，`extraProjectProperties=carpetBase=true`）跑 `:lophine-server:copyBaseServerJar` 把无地毯 server jar 拷到 `build-base/lophine-server.jar`；`paperweight.baseServerJar` 指向它；`createPaperclipJar dependsOn compileBaseServerJar`。

---

## 4. 提交清单（便于对照）

**Lophine（`exp/new-module-framework-test`，倒序）：**
```
56122fd N4c-4 batch1: EquipmentInventory + WorldAccess (38->34)
ef87e7b N4c-3: fix lophine.at to FML format
1297aba N4c-3: add build-data/lophine.at
70d73e9 N4c-2 batch: blacklist CarpetRulePrinter (46->41)
5eedbb0 N4c-0: fabric maven + compileOnly sponge-mixin + accessors (46)
e8ef7a2 carpet.conf: [repo] patchDir
4f414d1 N4b-2: fabric-strip core (74->59)
a7bed39 N4b: blacklist client/render (101->74)
ee6f5fc -PfakeplayerModule toggle
d722d2f Revert fakeplayer api restore (改用编译期排除)
35df0b3 (被 d722d2f 回退) restore fakeplayer api  —— 半成品，勿再走
f08a7bf carpet 移到仓库根
64cbf46 gitignore build-base
dc74f3d N5 exclude fakeplayer (base 编绿)
bef59fd N2 骨架 (两份 jar / patch1/patch2)
c0e77c0 gate carpet srcDir / 修路径
39a5367 rebuild patches (用户；重编号，解决旧 0084 冷冲突)
22d8143 用户改动
8653c5b N1 mixin 注入清单导出 (398 类/1434 处)
94fa76d Revert R1 (回退主干地毯 MC 补丁)
```
**ComfreyWeight（倒序关键项）：**
```
a833d01 importExtendRepos 应用 [repo]patchDir source-patches
b3a2903 import 到仓库根（importRootDir）
49db45d RunNestedBuild extraProjectProperties（传 -P）
429eef4 compileJava/processResources dependsOn importExtendRepos
ffc3072 处理后的基线提交（@ExtendModule 属源码不进补丁）
522dd52 weight: importRepo(name) DSL（单仓刷新；调用点未接，见 §6）
daa3e13 保留 src/main/java 布局
d2c47cc/d92ad69 只导入 [sources]、落追踪 git 仓
e782ef0 每仓配置文件 + [imports] 索引
4cfbfb1 [blacklist] 生效
```

**参考工作单**：`lophine-server/carpet-module/mixin-injections.md`（MC 侧待转 mixin 的 398 类/1434 注入点清单，从旧 `carpet-module/extend/0131-0134,0158` 导出）。

---

## 5. 剩余工作（建议顺序）

1. **N4c-4 batch2**：`EntityPlayerMPFake`（CommonListenerCookie 构造）、`ScreenValue`（LecternMenu 构造 + Container override + client 屏）。
2. **N4c-5**：`ServerNetworkHandler` ↔ `CarpetClient` 拆分；`script/external/Carpet`/`Vanilla` 的 Fabric mod 元数据 → Paper 等价。
3. **补全 mixin**：把 `mixin-injections.md` 里的 MC 侧注入逐条做成 carpet 模块的 `@Mixin`（配 mixin.json 注册，让 MorninggloryClip 运行时注入）——这是让 carpet **功能**真正生效（不只是编译过）的大工程。
4. **N3 端到端**：full 编过后，跑 `createMorninggloryclipJar` 产出 base/full 两份 jar + patch1/patch2，验证 `disableModule=carpet` 丢 patch2。
5. fakeplayer 作为独立模块正式接回（含 lophine-api + MC 侧）。

---

## 6. 已知遗留 / 注意

- **`weight.importRepo(name)` 方法**已加（单仓刷新任务），但在 `lophine-server` 的 `paperweight { importRepo("carpet") }` 调用**未解析**（`PAPERWEIGHT_EXTENSION` 名被 core/patcher/source-generator 多插件复用）。要用需换独立访问器名或确认扩展绑定；当前靠 `compileJava` 触发 `importExtendRepos` 全量导入。
- ComfreyWeight 测试的 `reposDir` 约定会落到 `paperweight-core/carpet`，跑测试后需清理 / 指到 temp。

---

## 7. 每批改动的标准工作流（务必照做，否则丢改动）

1. 编辑 `extra-module/fabric-carpet/src/main/java/...` 目标文件（或用 `generateRedirectDraft` 生成 `[redirect]` 候选填 `carpet.conf`）。
2. 快速验证（**跳过重导入，保留你的在树编辑**）：
   ```powershell
   .\gradlew.bat :lophine-server:compileJava -x importExtendRepos --no-configuration-cache --console=plain --no-daemon
   ```
3. 满意后导出为补丁（**必须用 `--output`，PowerShell 的 `>` 会变 UTF-16 破坏字节**）：
   ```powershell
   git -C extra-module/fabric-carpet add -A
   git -C extra-module/fabric-carpet diff --cached --output="D:/Git-Objects/Lophine/lophine-server/carpet-module/source-patches/000N-xxx.patch"
   git -C extra-module/fabric-carpet reset -q
   ```
4. 提交该补丁到主仓；跑普通 `:lophine-server:compileJava`（会触发重导入 + 自动应用 0001..000N）确认可重放、错误数不回弹。

### 常用验证命令
```powershell
# 完整重推导（AT/source-patches/补丁），较久
.\gradlew.bat applyAllPatches --no-configuration-cache --console=plain --no-daemon
# 无地毯 base 编译（应绿）
.\gradlew.bat :lophine-server:compileJava -PcarpetBase --no-configuration-cache --console=plain --no-daemon
# 含地毯 full 编译（看 carpet 错误数）
.\gradlew.bat :lophine-server:compileJava --no-configuration-cache --console=plain --no-daemon
# 单独重导入（改了 carpet.conf 的 [blacklist]/[redirect]/patchDir 后）
.\gradlew.bat :lophine-server:importExtendRepos --refresh-dependencies --no-configuration-cache --console=plain --no-daemon
# 改了 ComfreyWeight 后需重装到 mavenLocal
cd D:/Git-Objects/ComfreyWeight; .\gradlew.bat :paperweight-core:publishToMavenLocal --console=plain --no-daemon
```

---

## 8. 踩过的坑（避免重复）

- **carpet 在仓库根**，不是 `lophine-server/carpet`；srcDir 用 `../extra-module/fabric-carpet/...`。
- **改 ComfreyWeight 后**：Lophine 通过 mavenLocal 取 `1.0.6-SNAPSHOT`，通常 `--refresh-dependencies` 生效；若扩展方法（如 importRepo）不解析，见 §6 的名冲突。
- **PowerShell**：不支持 `&&`/三元；`Out-File`/`>` 破坏字节（导出补丁用 `git ... --output`）；`Stop-Process` 清卡死的 decompiler fork；日志里中文错误是 GBK 乱码（`Get-Content -Encoding Default`）。
- **`macheRemapJar` 报 `final_output.jar already exists`** → 删 `lophine-server/build/tmp/macheRemapJar` 重跑。
- **全量清缓存后**冷重建偶发 `macheDecompileJar` 卡死 → 杀残留 java 进程 + 删 `build/tmp/macheDecompileJar` 重跑。
- **`applyAllPatches`（patcher RunNestedBuild）不会触发 `importExtendRepos`**；靠 `compileJava/processResources dependsOn importExtendRepos` 保证导入先跑。
- **`compileJava` 与 `applyAllPatches` 同跑会乱序**（外层 compile 可能用未重推导的旧树）；验证 AT/重导入生效时，先单独 `applyAllPatches`，再单独 `compileJava`。
- **单文件多抽象方法**（如 Container）时 javac 一次报一个 → 直接把接口全部抽象方法读出来一次性补齐。
- **@Mixin 接口**需 compileOnly sponge-mixin；但**直接成员访问**（private/protected）用 **AT（lophine.at）**，不是 accessor 接口。

---

## 9. 快速自检：接手后先跑

```powershell
# 1) 主干无地毯应能干净应用 + 编绿
.\gradlew.bat applyAllPatches --no-configuration-cache --console=plain --no-daemon
.\gradlew.bat :lophine-server:compileJava -PcarpetBase --console=plain --no-daemon   # 期望 BUILD SUCCESSFUL
# 2) 含地毯 full 当前约 34 个 carpet 编译错误（5 个文件），见 §2 剩余清单
.\gradlew.bat :lophine-server:compileJava --console=plain --no-daemon
```

有问题按 §7 工作流继续推进即可。

---

## 10. 修订方向（2026-12-06，覆盖 §1 的 mixin 部分）

经复查，此前“把 fabric-carpet 原生 `carpet/mixins/**` 全部 `[blacklist]` 删掉、再由 Lophine 在 `fun.bm.carpet.lophine.*`（rules/rules2/player/scarpet/fakeplayer/xp 等 `*Mixin`）重写一整套 mixin”的做法予以推翻，改为：

1. **用原生 mixin**：`carpet.conf [blacklist]` 去掉 `carpet/mixins/**`，让 fabric-carpet 自带 mixin 进入导入；逐条把 `@Shadow/@Accessor/@Inject` 的目标从 yarn 适配到 mojmap；提供 `mixin.json` + `META-INF/lophine/module-mixins.list` 让 MorninggloryClip 在激活模块时注册。只有确实无法复用的才自写。
2. **Lophine 新类放独立文件**：Lophine 自写的生命周期/协议/辅助（以及少量必须自写的 mixin）作为独立文件放在 `lophine-server/carpet-module/src/main/java`（已在编译源集），**不再由 source-patch 以 `new file` 注入导入树**（当前 `extra-module/fabric-carpet/src/main/java/{carpet,fun/bm}/carpet/lophine/**` 就是被注入进去的，应迁出并删除）。

**前置阻塞（必须先解）**：当前 clean `importExtendRepos` 只应用 10/17 source-patches（0002/0004/0005/0007/0008/0010/0013 失败）——这些补丁把新文件 create 之后又被后续 hunk modify，且改已有文件的 hunk 上下文与 fresh base 不符。要么先让 17/17 干净重放，要么（更符合修订方向）直接把这些 new-file 从补丁里拿出、改成独立文件，补丁只保留对原生已有文件的修改。（历史；现已 feature-patch 化，见 §18）

**建议执行顺序**：① 修好补丁可重放 / 把新类移出补丁 → ② 取消 mixin blacklist、纳入原生、写 mixin.json → ③ 逐条适配原生 mixin 到 mojmap → ④ 删除重写的那批 `fun.bm.carpet.lophine.*Mixin`、Lophine 非 mixin 类移 `carpet-module` → ⑤ full 编译收敛，再走 §2/§5 的 N3 两段补丁验证。

命名现状：`carpet.lophine` 已重命名为 `fun.bm.carpet.lophine`（Lophine `cc5beebd`）；clip/weight 新类已置于 `fun.bm.morninggloryclip` / `fun.bm.comfreyweight` 并强推到 `ps`（clip `e42c0b28`、weight `044f2a68`）。改用原生 mixin 后，重写的 rules-mixin 那批可删。

---

## 11. 配置缓存与 CI 打包状态（2026-12-07）

- `gradle.properties` 全局设 `org.gradle.configuration-cache=true`；`.github/workflows/build.yml` 的 `applyAllPatches` / `createMorninggloryclipJar` / `generateDevelopmentBundle publish` 各步**都不带** `--no-configuration-cache`（那只是本地排障临时加的），也就是说 CI 一直是**带配置缓存**在跑，没有可“去掉”的 flag。
- 本次迁移唯一的配置缓存违规点是 `writeCarpetModuleManifest`：它的 `doLast` 闭包捕获了脚本级对象（`gson` 以及顶层 `val`），触发 “cannot serialize Gradle script object references”。已在 Lophine `bc8e5c43` 修复——去掉 gson（改字符串模板），并把 `carpetMinecraftVersion` / `carpetModuleManifestFile` hoist 成 `register { }` 块内的局部 `val`，使闭包只捕获 Provider。
- 验证：`:lophine-server:createMorninggloryclipJar` 带配置缓存运行 `BUILD SUCCESSFUL` 且打印 “Configuration cache entry stored.”（0 problems）。`applyAllPatches` 的任务图**不含** `writeCarpetModuleManifest`（该任务只挂在 `createPaperclipJar` 上），未受影响、仍 CC-clean。
- 结论：**CI 无需任何 flag 改动即可带配置缓存构建**，既不用加也不用删 `--no-configuration-cache`。
- 补丁字节层面的 CRLF→LF 稳健性由 weight 侧 `ImportExtendRepos`（`ps/weight` `b2439228`）在应用前归一化保证，**不依赖 `.gitattributes`**（因此已回滚 `834ceefd` 的 eol=lf 规则）。

---

## 12. 原生 mixin 注册与去重（方法/规则级，进行中）（2026-12-08）

当前状态：`:lophine-server:compileJava` 已绿（hybrid，提交 `cd17eb2d`）。原生 mixin 已【编译进模块但未接线】——`module-mixins.list` 仅挂 13 个重写 `lophine-carpet*.mixins.json`，原生未激活 → 无双重注入，运行行为不变。

原生 `carpet.mixins.json`：169 server + 15 client；导入树含 162 server（7 个被 carpet.conf 排除：ServerGamePacketListenerImpl/_connection、CustomPacketPayload_networkStuff、ServerLevel_scarpet/tick、LevelChunk_movableBE、PlayerList_fakePlayers）。可按“present 且 server”生成 `carpet-native-server.mixins.json`（package `carpet.mixins`，162 条）。

方法级重叠（原生 125 目标类 ∩ 重写 47 → 39 共享类），但**方法重叠 ≠ 规则重叠**，已用 `CarpetSettings.<rule>` token 核对：

- **确认可删（native 有同名规则，删重写 + 接 native 对应 mixin，行为等价）：8 个**
  MovableAmethyst(`movableAmethyst`)、MissingTools(`missingTools`)、EntityCollisionLimit(`maxEntityCollisions`)、CreativeFlySpeed(`creativeFlySpeed`)、PoweredRail(`railPowerLimit`)、PrimedTntMotion(`tntPrimerMomentumRemoved`/`hardcodeTNTangle`)、DesertShrubs(`desertShrubs`)、WitherBlueSkulls(`moreBlueSkulls`)。
- **假阳性（方法重叠但 native 无此规则，必须保留重写）：1 个** — StructureIgnored(`structureBlockIgnored`)，无对应 native 规则 mixin；按方法重叠删会静默丢该规则。
- **TRIM（含 Folia 独有方法 + 一个与 native 同名方法）：3 个** — MinecraftServer(`runServer` dup，保 `loadLevel/stopPart2/stopServer`)、PlayerList(`placeNewPlayer` dup，保 `remove`)、Connection(`sendPacket` dup，保 `channelRead0`)。处理：从 native 配置里【排除】注入该同名方法的那个 native mixin，重写整份保留，避免那一个方法双重注入。
- **KEEP（37）：** 多为 accessor/abstract 或 Lophine/Folia 独有注入方法，native 不注入这些方法 → 无冲突，保留。

**正确落地步骤（每一步都要运行期验证；编译与 createMorninggloryclipJar 都【不会】报出错误接线）：**
1. 生成 native 配置，但【排除】任何与“保留重写”共享 (类, 方法) 的 native mixin（尤其 TRIM 3 的对应原生）；
2. 写入 `module-mixins.list`；
3. 仅删确认的 8 个真重复重写 mixin 文件 + 从对应 `lophine-carpet-rules*.json` 移除其条目；StructureIgnored 与 TRIM/KEEP 全保留；
4. 重编 + `createMorninggloryclipJar`；
5. 受控启服（`runMorninggloryclip`，单独目录 + eula，短启即停）看 mixin 注入日志有无 duplicate/conflict，并抽验那 8 条规则仍生效。

**决策：** 已生成过 162 条 native 配置做静态核对，发现按方法重叠盲删会误删 StructureIgnored 等 Lophine/AMS/TIS 规则；且完全接线需逐 (类,方法,规则) 排除 + 运行期验证。当前环境（僵尸 gradle worker 反复重启、IDE 索引）不宜做静默运行时改动，故停在“native 编译进、未接线”的绿色安全态，按上表推进才是稳当路径。

### 12.1 实际交换 + 审查后的关键教训（2026-12-08）

已安全交换 **5 条**规则到原生（批次 1；批次 2 后累计 **13 条**，见 §12.2）（`Item_missingToolsMixin`/`WitherBoss_moreBlueMixin`/`SaplingBlock_desertShrubsMixin`/`BlockBehaviourBlockStateBase_mixin`/`PoweredRailBlock_powerLimitMixin`，提交 `3d8e4b68`，审查回退 2 条后为 `e2f51be6`）；接线文件为 `lophine-server/carpet-module/src/main/resources/carpet-native-rules.mixins.json`，已写入 `module-mixins.list`。

**教训 —— 按“方法重叠”删重写有两类隐蔽风险，必须逐条比对注入语义，不能只看规则名/方法名重叠：**
1. **重写接了 Paper/Folia 专有 API**：`EntityCollisionLimitMixin` 读 `io.papermc.paper.configuration.WorldConfig$Collisions.maxEntityCollisions`（按世界 paper 配置）+ `Level.getPushableEntities`（Paper 方法）；而原生 `LivingEntity_maxCollisionsMixin` 读全局 `CarpetSettings`。按方法重叠换过去会**丢失 Lophine 的按世界配置集成** → 已回退。
2. **原生 mixin 是重写的超集（注入更多方法/规则）**：原生 `PrimedTntMixin` 除 `<init>` 动量外还注入 `tick`（mergeTNT）、`explode`；重写 `PrimedTntMotionMixin` 只做 `<init>`。换过去会**过度激活**上游 mergeTNT 等规则 → 已回退。

**安全交换某条重写的最小准则（三条全满足才做，且仍需运行期确认）：**
- (a) 原生与重写的 `@Mixin` 目标类相同；
- (b) 重写注入的每个 `(方法, @At/机制)` 都被原生**等价覆盖**，且原生**不引入重写没有的额外注入**（否则＝过度激活/行为变更）；
- (c) 原生不丢失重写依赖的 Paper/Folia 专有 API 来源；且不与任何“保留重写”共享 `(类, 方法)`（否则＝双重注入）。

另：`StructureIgnored`（`structureBlockIgnored`）是**假阳性**——方法重叠但原生无该规则，必须保留重写。

### 12.2 已交换清单与批次方法学（2026-12-09）

累计已把 **13 条**规则从重写切到原生（`carpet-native-rules.mixins.json` 现 14 个原生 mixin 类，因 LiquidBlock 由两条原生合并替换），提交：批次 1 `e2f51be6`、批次 2 `eff7c6aa`。
- **批次 1（5）**：missingTools、moreBlueSkulls、desertShrubs、movableAmethyst、railPowerLimit。
- **批次 2（8）**：liquidDamageDisabled、silverFishDropGravel、shulkerBoxStackSize、renewableDeepslate（LavaFluid+LiquidBlock）、renewableBlackstone、tntDoNotUpdate、placementRotationFix、xpNoCooldown。

**可复用的静态筛选流水线（只读代码、不运行）：**
1. 索引原生（`extra-module/fabric-carpet/src/main/java/carpet/mixins/*.java`，present 且 server）：目标类 → 注入方法集（解析 `@Mixin` 与 `@Inject|@Redirect|@Modify*` 的 `method=`）。
2. 索引当前保留重写（`carpet-module/src/main/java/fun/bm/carpet/lophine/**/*.java`）。
3. 对每个重写 R（目标类 T、方法集 Ms），逐条判定（**全部满足**才纳入 swap）：
   - R 未使用 Paper/Folia 专有 API（`io.papermc` / `getPushableEntities` / `WorldConfig` / region / folia）；
   - R 有 @Inject（非纯 accessor/abstract）；
   - T 上的原生方法集 **== Ms**（重写被完全覆盖，**且原生不是超集**，否则＝过度激活，如 PrimedTnt）；
   - 规则 token 一致（`CarpetSettings.<rule>` 同名）——**区分“真重复 vs 同方法不同规则”的关键**（StructureIgnored 假阳性就栽在这）；
   - 该原生 `(T,方法)` 不与其他保留重写重合（否则＝双重注入）；
   - 无接口耦合（`implements carpet.fakes.*Interface` 且被别处 cast 消费需单独判，如 ConnectionPacketCounter）。
4. 满足则：删重写 `.java` + 从对应 `lophine-carpet-*.json` 移条目 + 原生类加入 `carpet-native-rules.mixins.json` + 接 `module-mixins.list`。
5. `:lophine-server:compileJava` + `createMorninggloryclipJar` 复验（0 冲突 / 0 错误），**最后必须受控启服**确认无 `Mixin apply failed`/duplicate 且规则数值/时序一致——静态判据到此为止，运行期是唯一最终裁断。

**尚未处理**：TRIM 3（MinecraftServer/PlayerList/Connection，保留重写并从 native 排除同名方法）、CreativeFlySpeed（与 CreativeFlyDrag 在 travelInAir 冲突）、StructureIgnored（原生无该规则）、ConnectionPacketCounter（接口/日志耦合）、其余 accessor/Folia-only 重写。

### 12.3 假阳性 #2 与“纯增补”候选（2026-12-09）

**假阳性 #2 — `ConnectionPacketCounterMixin`（方法相同但计数子系统不同，必须保留）**：重写 `@Mixin(Connection)` 注入 `channelRead0`/`sendPacket` → 调 `fun.bm.lophine.carpet.CarpetPacketCounter.received()/sent()`（**Lophine 自己的包统计**）；原生 `Connection_packetCounterMixin` 同两个方法 → `carpet.logging.logHelpers.PacketCounter.totalIn/totalOut++`（carpet 的 /log 计数）+ `implements ClientConnectionInterface`。方法重叠但**写入目标不同**，删重写会断 Lophine 包统计 → 保留。教训：**(类,方法) 相同不代表同目的**，删前必须读两侧注入体（计数/写入目的地）。故静态可删重写的集合到此**穷尽于 13 条**。

**“纯增补”候选（不是去重，而是启用 Lophine 未重写的上游 carpet 规则）**：经静态筛选，当前有 **132 个 present server 原生 mixin**（105 个目标类）注入的 `(类,方法)` 与保留重写**零冲突**，接线只会新增上游行为、不会双重注入。属**产品取舍**（Lophine 之前可能故意不启用）+ **逐个确认依赖**（`*_scarpet*` 需 Scarpet 活跃；`Player_fakePlayersMixin`/`TickRateManager_fakePlayersMixin` 等属已暂缓的 fakeplayer 模块；涉 client/`CarpetClient` 的需先确认）+ **运行期验证**。

构建候选名单的方法（只读代码）：对每个 present 原生 mixin，若其所有注入 `(类,方法)` 均不在“保留重写”的 `(类,方法)` 集合内 → 候选。例（部分）：`AbstractArrowMixin`、`BlockEntity_movableBEMixin`、`Entity_scarpetEventsMixin`、`Explosion_optimizedTntMixin`、`Level_tickMixin`、`Level_movableBEMixin`、`MobMixin`、`NaturalSpawnerMixin`、`PistonBaseBlock_movableBEMixin`、`ServerGamePacketListenerImpl_coreMixin`、`ServerPlayer_scarpetEventMixin`、`ThreadedLevelLightEngine_scarpetChunkCreationMixin` 等。完整 132 条可用上述脚本重新列出。

**建议**：先完成已交换 13 条的运行期验证；再按产品优先级分批开启“纯增补”（每批同样走 compileJava + createMorninggloryclipJar + 受控启服）。

### 12.4 Native field-bridge batch (2026-12-09)

Replaced three standalone Scarpet field bridges with their existing imported Carpet mixins:
- `scarpet.BiomeMixin` -> `Biome_scarpetMixin`.
- `scarpet.BlockEntityMixin` -> `BlockEntity_movableBEMixin`.
- `scarpet.BlockInputMixin` -> `BlockInput_scarpetMixin`.

The native classes are registered in `lophine-carpet-accessors.mixins.json`; the three old registrations and source files are removed. The imported implementations only expose climate settings, write the block-entity position, and expose block-input NBT. Registering the block-entity bridge does not enable the separate movable-block-entity piston mixins. Module ownership remains `carpet`. There are now 42 custom mixins, 14 native rule mixins and 7 native accessors (63 registered classes in total).

Validation:
- Rebuilt Clip `e42c0b28` and Weight `b2439228` into the local Maven repository successfully.
- Compiled the three imported mixins and their interfaces with JDK 25. A focused harness used the production accessor configuration and the current Clip transformer against the previously validated 26.3 named server JAR (SHA-256 `20d615ddb7f38e6ec4a5593caab8776e4bce4afab9ab36c386579ca176ee18c0`). It passed six checks: climate-field identity; NBT identity, subsequent mutation and null; and two position writes. The position check uses an unregistered object allocated without its constructor; it does not test moving a live block entity or piston behavior.
- The actual `BuiltInMixinConfigs.discover` retains the accessor configuration when enabled and filters Carpet configurations when `carpet` is disabled. A negative control that omits the three replacement registrations fails at the missing `BiomeInterface` cast.
- Native Biome shadow metadata emits a missing-`@Final` warning; the focused injection and getter still pass. No imported-source metadata was changed in this batch.
- `git diff --check` passes. Full source preparation is blocked before server compilation: `applyAllPatches` fails at the existing `0061-Anonymous-Object-Leaves-lithium-sleeping-block-entit.patch` with a missing three-way-merge blob for `ChunkData.java`. This batch does not alter that patch. The frozen-runtime checks are not a rebuild, integrated startup test, or base/full launch matrix for the latest branch; those remain pending.

## 13. 运行期排障：carpet 模块 mixin 整层失效的真实根因（更正，2026-12-11）

**症状**：含 carpet 的产物启动后，`/carpet`、scarpet `/run`、所有 carpet 规则一度全部失效（模块 mixin 整层未 apply），但服务器能正常启动、不崩。

**真实根因（更正此前误判）**：失效来自 **Gradle 解析到旧的远端 MorninggloryClip 快照**（`repo.bacteriawa.com` 上的 `fun.bm:morninggloryclip:1.0.6-SNAPSHOT`），而那次 `morninggloryclip(...)` 依赖只在 `subprojects.repositories`（无 `mavenLocal()`）里解析 → 命中远端旧包。该旧 clip **不含 `BuiltInMixinConfigs` 的 module-mixin 引导**（不读 `META-INF/lophine/module-mixins.list`、不调 `Mixins.addConfiguration`），于是 `lophine-carpet*.mixins.json` 等模块 config 从未被注册 → 其中所有 `@Mixin`（含 `CommandsMixin`）不 apply。真正修复 = 让构建解析到**含 module-mixin 引导的正确 clip**（本地 `publishToMavenLocal`，并把 `mavenLocal()` 纳入 `subprojects` 依赖解析仓库 + `--refresh-dependencies`，见 §18 与提交 `f9b51f7f`；跨机/CI 长期须把 clip 发布到 bacteriawa）。

**关于 `@env(PREINIT)`（撤销此前双重误判）**：`@env(PREINIT)` 由所装 Mixin 解析器经 `Phase.forName` 解析，**PREINIT 本身有效**；clip 引导环境的 transformer phase 即 PREINIT，config 因此被选择并 apply（精确机制与受控实验见 §17）。反倒是我之前把 config 改成 `@env(DEFAULT)`（提交 `28c2a9b1`）在拿到正确 clip 后与 PREINIT 引导环境**不匹配 → config 不被选择**（见 §17），既没把握 clip 引导这一真正开关，又反向把能用的 PREINIT 改成不匹配的 DEFAULT。现已改回 `@env(PREINIT)`（`faee047a`/§17），起服与受控检查均验证生效。注意：`getInitialPhase()` 返回值本身不足以决定（§17 受控实验：仅改 initial-phase 仍不激活，改在注册后又会跳过 PREINIT 的 MixinExtras 插件）。

**其它排除项**（静态核实，仍成立）：
- 不缺 Bukkit 桥接：玩家命令走 `server.getCommands().getDispatcher()`，正是 `CommandsMixin` 注入的同一 `Commands.dispatcher`；`PaperBrigadier.moveBukkitCommands` 把插件命令并入该 dispatcher。
- 非 `settingsManager==null` 早退：`CarpetServer.onGameStarted()` 第一行即 `settingsManager = new SettingsManager(...)`；若它抛异常会直接崩服，而非静默无命令。
- 非 `ce18c50b` 格式化（仅重排，签名未变）。

**判据经验（更新）**：整层功能（不只一个命令）集体失效时，先确认**运行期实际解析到的 clip 是否含 module-mixin 引导**——boot 日志里 Paperclip 的 `Bootstrapping mixin environment; built-in module configurations: {…}` 是否列出这些 config；再看 `@env` / 单个 mixin / 注入时序。SNAPSHOT 依赖要防“远端旧快照遮蔽本地”（见 §18 依赖解析注意）。

**状态**：clip 修正后 carpet 模块 mixin 全部 apply，13 条规则已接原生 + 其余重写保留；后续原生切换见 §15/§16/§17。

## 14. clip 侧 runMorninggloryclip 启动崩溃修复（2026-12-10，已 publish）

**症状**：`runMorninggloryclip` 在 "Applying patches" 后崩溃：`java.lang.NullPointerException: Cannot invoke "java.nio.file.Path.getFileSystem()" because "path" is null` 于 `Paperclip.savePartState`（`Files.createDirectories`），服务器未起。

**根因**：`Paperclip.setupClasspath` 里 `repoDir = Path.of(System.getProperty("bundlerRepoDir", ""))`；`runMorninggloryclip` 任务未设 `bundlerRepoDir` → repoDir 为空/相对 → 旧 `savePartState` 对相对 `stateFile` 取 `getParent()==null` → `Files.createDirectories(null)` → NPE。

**修复（clip 分支，两个新提交，均已 `publishToMavenLocal`）**：
- `08d1eee9`：`savePartState` 加 null/空父目录防护（`repoDir==null` 或 `parent==null` 直接 return），`stateFile` 走 `toAbsolutePath()`。空/相对 repoDir 时落盘到 cwd，不再 NPE。
- `ab183ac8`：`invalidateStalePartOutputs` 的 `repoDir.resolve(...)`（stateFile 与 stale 输出）统一 `.toAbsolutePath()`，使读侧与写侧路径一致。

**影响面**：`bundlerRepoDir` 有值时行为不变；仅防御 + 对称化。审查确认 part-state 正常落盘不受影响（toAbsolutePath 不改变目标位置），读写指向同一文件。

**与 §13 的关系（重要）**：这是一处**独立的启动 NPE**，与 §13 的“mixin 整层失效”没有因果——修 NPE 只让 `runMorninggloryclip` 能起服；carpet 是否 apply 取决于解析到的 clip 是否含 module-mixin 引导（§13）。此前把二者混为一条因果链是错的。（note：`08d1eee9` 提交标题带 UTF-8 BOM，属显示问题；`ab183ac8` 已无。）

## 15. Native command-source bridge (2026-12-10)

Replace the standalone `scarpet2.CommandSourceStackMixin` with the imported
`CommandSourceStack_scarpetMixin` in the existing accessor configuration. Both
implement `CommandSourceStackInterface.setupPrivates` for the same five fields;
no new rule or hook is enabled. Remove the old source and registration to avoid
double injection. The registered total remains 63 classes: 38 custom, 14 native
rule mixins and 11 native accessors. Module ownership remains `carpet`.

Validation on `c6e5ff29` with the then-current PREINIT configurations and locally
built Clip/Weight: JDK 25 base/full compilation and `createMorninggloryclipJar`
passed; the focused bridge harness passed 10/10, including real
`CommandSourceStack` and `SnoopyCommandSource` construction and callback checks.
Enabled -> disabled -> enabled startup checks exited normally with code 0.
A negative control without the replacement registration failed at the expected
interface cast. These checks do not establish arbitrary Scarpet script coverage.

This change is ported onto `6543d8f4` without reverting its DEFAULT targets,
formatting or version changes. The earlier runtime results are not an integrated
runtime acceptance of that newer baseline. Controlled phase checks still found
a PREINIT/DEFAULT selection discrepancy with the tested Clip launcher; resolving
that separately recorded issue is outside this bridge change.


## 16. Paper/Folia contracts in native rule mixins (2026-12-10)

Keep the native registrations and restore five compatibility groups through
existing imported-source patches, without adding another patch or standalone
mixin:

- `0006-carpet-local-rules.patch`: treat padded empty shulker contents as empty;
  preserve Paper block-form events, cancellation and fizz behavior for renewable
  deepslate/blackstone; check loaded region ownership before reading neighbors.
- `0015-carpet-local-rules-fourth-batch.patch`: use the entity body yaw for
  placement rotation without requiring an unavailable `EntityInterface` bridge.
  Leave the existing native cactus behavior unchanged.
- `0016-carpet-xp-no-cooldown.patch`: retain pickup/cooldown/experience events,
  per-unit mending order and merged-orb consumption. Recheck ownership, world and
  removal after callbacks; cancellation must not consume extra orb units.

Historical comparison used the same 33 frozen cases before batch 2
(`fcb76181`: 33 PASS) and after it (`eff7c6aa`: 16 PASS, 17 failures).
Both needed the same existing 0061 context-only repair to build. Relevant
Minecraft sources and runtime dependencies matched. This isolates the five
regression groups to that native-rule switch rather than the later field bridge.

The repaired local baseline was `c6e5ff29` plus the command-source bridge above,
with PREINIT configurations and locally built Clip/Weight. JDK 25 targeted
compilation, clean replay of all 16 imported source patches and
`createMorninggloryclipJar` (base/full) passed. The same frozen suite improved
from 16/33 to 33/33, with no previously passing case failing. Disabled and
re-enabled launches completed and stopped normally with exit code 0. A separate
loopback client session by the operator also behaved as expected. The tested
full-server SHA-256 is
`5cb8d3e1436d50a89895645a20466396646d739097166246bbe18d49a6f21017`.

These results do not establish integrated acceptance of the newer DEFAULT-phase
baseline. Shulker wire decoding, live multi-region fluid boundaries, arbitrary
Scarpet scripts and additional XP stress scenarios were not covered. The
shulker regression case uses a padded-empty constructor edge; ordinary empty
and non-empty boxes already passed. No Clip/Weight source or CI configuration
changes are included. Diagnosis, implementation and harness work were
AI-assisted; automated results were supplemented by the operator's client test.


## 17. Phase activation and native item pair (2026-12-10)

The actual a11042f8 launcher with Clip ab183ac8 discovers all 14 Carpet configs,
but its current transformer environment remains PREINIT while their targets are
DEFAULT. The configs are not selected: CommandSourceStack/Biome interface checks
and the Commands registration hook are absent. With the same JAR and production
class-loader factory, changing only the config targets to PREINIT activates all
three checks. Align those 14 targets with PREINIT; leave Clip and Weight unchanged.

Correction to the explanation in section 13: the installed Mixin parser resolves
`@env(PREINIT)` through `Phase.forName`; PREINIT is valid. Calling
`getDefaultEnvironment().setSide(SERVER)` does not advance the current phase.
Merely changing the service's initial-phase return value also failed in a
controlled check; advancing after configuration registration skipped the PREINIT
MixinExtras plugin. Those experiments are diagnostic controls, not fixes.

Replace the custom `rules3.ItemLightningMixin` and `scarpet.ItemEntityMixin`
together with the already imported `carpet.mixins.ItemEntityMixin`. Its only
operations are the same age/rule-guarded superclass lightning call and raw pickup
delay getter. Remove both old registrations and source files; register the native
class once in `carpet-native-rules.mixins.json`. No imported-source patch,
thread boundary, event path or extra rule changes are needed. There are now 36
custom mixins, 15 native rule mixins and 11 native accessors (62 total).

The PREINIT-only baseline and replacement both passed the same 54 cases: 21 item
checks plus the existing 10 general/command-bridge and 23 XP cases. The frozen
item probe uses registered, region-owned items. It checks pickup delays through
both ItemEntityInterface and EntityValue's public pickup_delay query; rule on/off
at ages -32768, 0, 8 and 9; native combust/damage order and lightning attribution;
independent/both cancellations; and a changed 2.5-second combust duration. All 21
observations match before/after. Both suites completed and stopped normally with
exit code 0. This calls the actual thunderHit callback with an unregistered
lightning object; natural weather and multiple-region stress were not tested.

The replacement also passed disabled -> re-enabled startup checks, including the
previous Brain/Food/Portal and CommandSourceStack/Snoopy consumer checks, with
normal stop and no forced termination. Archive checks find PREINIT in all 14
configs, one native item registration, no duplicate registrations, neither old
item class, and no original Fabric carpet.mixins.json. The real console reports
Carpet settings and `script run 1+1` returns 2. The earlier standalone `run`
example was incorrect; it is not a valid missing-command diagnostic.

Tested full-server SHA-256:
`23a73e4b88b6acd1af17dc19fd7e26c2c5f03d7ce5a94948a1aa118f05f0f333`.
Complete test-launcher SHA-256:
`11ccb8c59af07f32ed0c44b5b2fe22e1f56d10ef57edb90f1bf0b33a9d141d14`.
The full-only `:lophine-server:createPaperclipJar` verification completed
successfully in 4m 23s. The optional slim-launcher task was stopped while waiting
in Maven HTTP checks, after the complete launcher had been produced and tested. This is not a claim
that the slim task succeeded.
client command acceptance passed at 22:12:17-22:12:31: the player opened Carpet
settings, ran `script run 1+1` (2), and ran `execute anchored eyes run script run
2+3` (5). No server exception occurred in that player window. Item-specific
client actions are not independently recorded in this log; their evidence remains
the 21 automated cases above. Diagnosis,
implementation and external test harness work were AI-assisted.

Remaining static inventory: 36 custom mixins. Eight require adaptation or a
coordinated replacement before further migration; 28 retain existing boundaries
or contracts (17 Folia, 6 compatibility, 3 without an equivalent native
implementation and 2 with distinct semantics). No direct replacement candidate
remains in the reviewed inventory. These are registered class counts, not patch
file counts, and the eight candidates are not yet approved runtime migrations.

## 18. carpet 补丁的 feature-patch 化与维护者签名（2026-12-11）

weight `aa774daa` + `045dee1b`：把 `carpet-module/source-patches/*.patch` 改成**和 MC feature patches 一样**的逐补丁提交模型。

- **`importExtendRepos`**：base 提交后打 tag **`cw-source-base`**；每个 `.patch` 各成一提交 —— `git apply --whitespace=fix`（只取 diff 主体、忽略 mbox 邮件头）+ `git add -A` + `git commit --author=<维护者> -m "<去掉 NNNN- 前缀的文件名词干>"`。失败回滚该补丁。取代旧的一次性「Apply N carpet source patch(es)」合并提交。仍保留 CRLF→LF 归一。
- **维护者身份**：新增 `@Input` 属性 `authorName`/`authorEmail`（默认 `Helvetica Volubi` / `suisuroro@blue-millennium.fun`，与 MC feature patches 一致）；target 仓库 `user.name/email` 用它。用 `git apply`+`commit --author`（而非 `git am`）以保证作者**由配置决定**、不被旧补丁里的 `From: ComfreyWeight` 继承。
- **新任务 `rebuildExtendSourcePatches`**（CoreTasks 注册，group=general，dependsOn importExtendRepos）：对每个有 `patchDir` 且打了 `cw-source-base` 的导入仓库执行 `git format-patch --diff-algorithm=myers --zero-commit --full-index --no-signature --no-stat -N -o <patchDir> cw-source-base`（等价 MC 的 `RebuildGitPatches`）。

**编辑流程**：`importExtendRepos` → 在生成的 `extra-module/fabric-carpet` 临时树里改/重组提交（`git rebase -i cw-source-base` / `amend`，保留 `cw-source-base`）→ `rebuildExtendSourcePatches` → review 并把刷新的 `.patch` 提交进 exp。补丁编号 positional（0001-…）。

**依赖生效**：Lophine 侧需解析到含此逻辑的 weight 快照（走 mavenLocal，见 `build.gradle.kts`/`settings.gradle.kts` 仓库顺序 + `--refresh-dependencies`）；要让他人/CI 生效须把 weight 发布到 bacteriawa。

**验证**：import → rebuild → 再 import，导入树 git tree hash 不变（`00c8adda`）、`compileJava` 绿、每个补丁 `From:` 均为维护者。exp：`f0c738d5` 迁移成 format-patch mbox（闭合旧 0011 空号、重排 0001-0016）；`62d2bdec` 以维护者身份重签。
