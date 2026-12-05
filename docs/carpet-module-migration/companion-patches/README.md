# Clip / Weight 配套改动

当前迁移分支保存 Lophine 源码；配套工具的实际源码已按独立源码树和原历史分别放到同一协作仓库的 [clip](https://github.com/Suisuroru/Lophine/tree/clip) 与 [weight](https://github.com/Suisuroru/Lophine/tree/weight) 分支。下面两份固定基线补丁继续保留，便于重放和核对；未向官方工具仓库推送。

可直接克隆对应协作分支，无须再次应用下表补丁：

```powershell
git clone --single-branch --branch clip https://github.com/Suisuroru/Lophine.git MorninggloryClip
git clone --single-branch --branch weight https://github.com/Suisuroru/Lophine.git ComfreyWeight
```

分支中的功能变更与下面的补丁一致，另外附有各自的改动及测试说明。若选择下文的官方固定基线方式，才需要手动应用补丁；不要重复应用。

| 仓库 | 固定基线 | 补丁 |
| --- | --- | --- |
| [MorninggloryClip](https://github.com/LophineLabs/MorninggloryClip) | `aa8d6a5632101ba11818a5bbc33cb7b65b3f2bd7` | [MorninggloryClip.patch](MorninggloryClip.patch) |
| [ComfreyWeight](https://github.com/LophineLabs/ComfreyWeight) | `a833d01375e37ae851e7a90dc41da66f36ca5e1f` | [ComfreyWeight.patch](ComfreyWeight.patch) |

[manifest.json](manifest.json) 列出补丁 SHA256、变更文件和重放结果。导出使用临时索引，未更改这两个工作仓库的真实索引。已在各自基线 `git archive` 的隔离副本应用补丁，并逐文件比较 LF 规范化内容。

Clip 改动接入内置模块 Mixin 清单，确保实际激活的 server JAR 参与变换，禁用模块不误用父加载器的旧清单，并保留现有 Leaves 插件 Mixin 路径。配套测试覆盖 full、disabled、base 和 plugin。

Weight 改动处理缺失可选 patch 目录，调整两段补丁的模块命名/输入与清单处理，并有两项聚焦回归测试。具体实现以补丁为准。

## 在独立目录重建

在项目目录之外选择自己的 `<BUILD_ROOT>`，使用 JDK 25；不要覆盖有未保存修改的已有 clone。

```powershell
git clone https://github.com/LophineLabs/MorninggloryClip.git
git -C MorninggloryClip switch --detach aa8d6a5632101ba11818a5bbc33cb7b65b3f2bd7
git -C MorninggloryClip apply --check <LOPHINE>/docs/carpet-module-migration/companion-patches/MorninggloryClip.patch
git -C MorninggloryClip apply <LOPHINE>/docs/carpet-module-migration/companion-patches/MorninggloryClip.patch

git clone https://github.com/LophineLabs/ComfreyWeight.git
git -C ComfreyWeight switch --detach a833d01375e37ae851e7a90dc41da66f36ca5e1f
git -C ComfreyWeight apply --check <LOPHINE>/docs/carpet-module-migration/companion-patches/ComfreyWeight.patch
git -C ComfreyWeight apply <LOPHINE>/docs/carpet-module-migration/companion-patches/ComfreyWeight.patch
```

替换上面的占位路径。让三个构建共用明确的本地 Maven 目录；在每个 PowerShell 构建会话设置：

```powershell
$env:JAVA_TOOL_OPTIONS = '"-Dmaven.repo.local=<BUILD_ROOT>/maven-local"'
$env:GRADLE_USER_HOME = '<BUILD_ROOT>/gradle-home'
```

若已有必须保留的 `JAVA_TOOL_OPTIONS`，应追加该选项而不是覆盖。根据本机实际路径替换占位符，Gradle/临时目录也可放入自己的专用磁盘。

分别进入 Clip 和 Weight 根目录执行：

```powershell
.\gradlew.bat publishToMavenLocal --console=plain --no-daemon --max-workers=2
```

Lophine 的插件解析已支持 `mavenLocal()`。为确保运行包使用刚构建的 Clip，在专用 `GRADLE_USER_HOME/init.d/local-clip.gradle` 放入以下配置，勿写入系统全局配置：

```groovy
gradle.beforeProject { project ->
    def localRepository = project.repositories.mavenLocal()
    project.repositories.exclusiveContent {
        forRepositories(localRepository)
        filter { includeModule('fun.bm', 'morninggloryclip') }
    }
}
```

之后按主说明构建 Lophine。Clip 自带 `test-built-in-mixins.ps1`；使用 `-Launcher` 指向本地 Maven 中生成的 `morninggloryclip-1.0.6-SNAPSHOT.jar`。Weight 聚焦检查：

```powershell
.\gradlew.bat :paperweight-core:test --tests 'fun.bm.comfreyweight.core.tasks.patching.ScanExtendPartsManifestTest' :paperweight-lib:test --tests 'io.papermc.paperweight.tasks.CreatePaperclipJarTest' --console=plain --no-daemon --max-workers=2
```
