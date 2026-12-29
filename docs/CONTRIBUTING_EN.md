# Contributing to Lophine

**English** | [中文（简体）](./CONTRIBUTING.md) | [中文（繁體）](./CONTRIBUTING_ZH_TW.md) | [日本語](./CONTRIBUTING_JP.md)

Thank you for contributing to Lophine. Explain the problem, implementation, and validation in your PR so reviewers can assess the change and its maintenance cost. Coding agents must also follow [AGENTS.md](../AGENTS.md) in the repository root.

## Environment and first build

- Install Git and JDK 25, and use the checked-in Gradle wrapper. The compilation toolchain and CI currently use Java 25.
- Read `gradle.properties`, `settings.gradle.kts`, and module build configuration for the Minecraft version, Folia baseline, and plugin versions.
- On Windows, enable long paths in the OS and Git; see the [Windows documentation](https://learn.microsoft.com/windows/win32/fileio/maximum-file-path-limitation) and [Git for Windows FAQ](https://gitforwindows.org/faq.html#i-get-errors-trying-to-check-out-files-with-long-path-names).
- Prefer a personal fork and a working branch based on the intended target. Inspect `git status` and preserve existing work.

Run commands from the main repository root. Examples use PowerShell; on Linux/macOS replace `.\gradlew.bat` with `./gradlew`.

```powershell
java -version
git --version
.\gradlew.bat applyAllPatches --console=plain --stacktrace --no-daemon
.\gradlew.bat :lophine-server:compileJava --console=plain --no-daemon
.\gradlew.bat createPaperclipJar --console=plain --no-daemon
```

The Paperclip JAR is written to `lophine-server/build/libs/`. `applyAllPatches` prepares upstream sources and applies all layers; the first run downloads dependencies. Save or export applied-source work first, as patch application can recreate those directories.

## Find the correct editing target

Lophine uses ComfreyWeight for layered patching on top of Folia, Paper, and Minecraft. Directly maintained files and applied upstream files require different workflows.

| Change | Editing location | Persistent location in the main repository |
| --- | --- | --- |
| Lophine implementation, configuration, resources, and tests | `lophine-server/src/main/`, `lophine-server/src/test/` | Commit files directly |
| New Lophine API and tests | `lophine-api/src/main/`, `lophine-api/src/test/` | Commit files directly |
| Minecraft Java | `lophine-server/src/minecraft/java/` | `lophine-server/minecraft-patches/features/` |
| Vanilla Minecraft resources | `lophine-server/src/minecraft/resources/` | No feature export task is currently available for this layer |
| Paper server sources, resources, and tests | `paper-server/` | `lophine-server/paper-patches/features/` |
| Existing Paper/Bukkit API | `paper-api/` | `lophine-api/paper-patches/features/` |
| Folia-owned server or API files | `folia-server/`, `folia-api/` | The module's `folia-patches/features/` directory, when configured |
| Module build scripts | `lophine-*/build.gradle.kts` | Edit the module's existing `build.gradle.kts.patch` directly |

The main repository normally ignores applied sources and build scripts. Changes made only there will be lost when patches are reapplied. Maintain Lophine-owned classes, resources, and tests directly in the main repository without generating patches. Include new files in those directories in your commit.

## Feature patch ownership and export

**Never generate single-file (per-file) patches.** This includes small changes and temporary exports in isolated checkouts.

**Merge fixes to existing features into the corresponding existing feature patches (`features/*.patch`).** This applies even if the fix touches only one upstream file or the owning patch has never touched that file before. Do not add a separate fix or revert patch. If a fix spans multiple features, fold each part into its owning patch.

### Fix an existing feature

Applied sources have independent Git histories. Run `git rev-parse --show-toplevel` and `git status` in the target directory. Develop and validate against the fully applied source tree. Trace the implementation and its callers with `git log` and `git blame` to identify the owning feature commit. The `file` tag marks the layer's File Patches commit. Use `file..HEAD` to list the feature commits that follow it.

In the Minecraft example below, replace the example path with the file's path relative to the generated repository and `<target-hash>` with the owning feature commit's hash. Use an isolated copy if the rebase would affect other work. Never run this rebase in the main repository.

```powershell
git -C lophine-server/src/minecraft/java log --oneline file..HEAD
git -C lophine-server/src/minecraft/java add -- path/to/ChangedClass.java
git -C lophine-server/src/minecraft/java commit --fixup=<target-hash>
git -C lophine-server/src/minecraft/java rebase -i --autosquash '<target-hash>^'
```

Review and save the rebase plan. Verify that it folds the fix into the original feature commit and preserves later commits and their order. Resolve conflicts according to feature ownership before continuing.

### Add a new feature

For a new, independent feature, implement and validate it in the corresponding generated repository, then create a feature commit. This example uses Minecraft.

```powershell
git -C lophine-server/src/minecraft/java status --short
git -C lophine-server/src/minecraft/java add -- path/to/ChangedClass.java
git -C lophine-server/src/minecraft/java commit -m "Describe the feature"
```

### Export and review

From the main repository root, run the command for the affected layer with `--dry-run` to inspect the task graph. Confirm that no per-file rebuild tasks will run. Remove `--dry-run` to export, **keeping `-x` and the fully qualified task name that follows it**. This prevents Gradle from generating per-file patches as a dependency. To find tasks for other layers, run `.\gradlew.bat tasks --all :lophine-server:tasks --all --console=plain`.

| Layer | Check before export |
| --- | --- |
| Minecraft Java | `.\gradlew.bat :lophine-server:rebuildMinecraftFeaturePatches -x :lophine-server:rebuildMinecraftFilePatches --dry-run` |
| Paper server | `.\gradlew.bat :lophine-server:rebuildPaperServerFeaturePatches -x :lophine-server:rebuildPaperServerFilePatches --dry-run` |
| Paper API | `.\gradlew.bat :rebuildPaperApiFeaturePatches -x :rebuildPaperApiFilePatches --dry-run` |
| Folia server | `.\gradlew.bat :lophine-server:rebuildFoliaServerFeaturePatches -x :lophine-server:rebuildFoliaServerFilePatches --dry-run` |
| Folia API | `.\gradlew.bat :rebuildFoliaApiFeaturePatches -x :rebuildFoliaApiFilePatches --dry-run` |

Review all changes after export, including staged and untracked files.

```powershell
git status --short --untracked-files=all
git diff HEAD -- '*.patch'
git diff --check HEAD
```

For an existing feature fix, verify that only the owning feature patches changed and no new patch files were created. Exclude unrelated formatting and patch metadata changes. Reapply with `applyAllPatches` in an isolated checkout or a generated tree verified to have no unsaved changes, then validate the resulting source.

## Ownership, style, and compatibility

- Keep Carpet, Scarpet, and shared integration in the Carpet patch. Group AMS, ORG, and TIS changes by origin, using configuration `section` annotations and implementation evidence even within one class. Inspect current filenames rather than relying on fixed patch numbers.
- A split or reorder should reproduce the original complete source tree unless behavior changes are intended. Preserve subsequent patch contents and necessary application order.
- Follow surrounding style. Mark upstream edits with meaningful `// Lophine - ...` or `// Lophine start/end - ...` comments and retain upstream comments, authorship, and licenses. Explain complex features and maintenance constraints in the patch commit body.
- For Folia code, verify ownership of entities, chunks, and mutable state through region scheduling, unloading, removal, and shutdown. Running asynchronously is not a thread-safety argument.
- Preserve plugin events, API contracts, persisted formats, and configuration defaults. Explain performance mechanisms, scenarios, and measurements; do not report predictions as measured gains.

## Configuration and localization

Use the existing `@ConfigClassInfo`, `@ConfigInfo`, and shared `ConfigPaths`. Check loading, defaults, runtime edits, persistence, and legacy path migration. Comment refreshes must preserve user values. Carpet extensions retain the `carpet` hierarchy and their source-specific sections.

<!-- Lophine: AI translation start - translated from the Simplified Chinese source (docs/CONTRIBUTING.md); native-speaker review welcome -->

Update affected configuration names and descriptions directly in `lophine-server/src/main/resources/assets/lophine/lang/zh_cn.json`, preserving formatting placeholders. Simplified Chinese is the Crowdin source language and the only locale contributors commit to the repository; source documents under `assets/lophine/markdown/zh_cn/` follow the same rule.

Every other locale, including `en_us` and `zh_tw`, is translated on the [Crowdin project](https://crowdin.com/project/lophine). The `lang` job in `.github/workflows/auto-update-upstream.yml` uploads the Simplified Chinese sources daily, downloads all translations, overwrites the matching files under `lang/` and `markdown/`, and delivers them through the `crowdin-sync-daily` pull request. Do not hand-edit those translation files in a feature PR; the next sync replaces them. Submit translation fixes on Crowdin instead.

```powershell
.\gradlew.bat verifyLangFiles --console=plain
```

This task validates only `zh_cn.json`: JSON structure, string keys, and non-blank string values. The other locale files are produced by the Crowdin sync and are not checked, so passing does not establish their coverage or key alignment. `sortLangKeys` rewrites the ordering of every language file, including Crowdin translations. Run it when sorting is needed and review the full diff.

<!-- Lophine: AI translation end -->

## Validation and pull requests

Choose checks appropriate to the change. Documentation-only changes do not require server compilation:

```powershell
git diff --check
.\gradlew.bat :lophine-api:compileJava :lophine-server:compileJava --console=plain --no-daemon
.\gradlew.bat :lophine-server:test --tests 'package.RelevantTest' --console=plain --no-daemon
```

Replace the test filter with an existing test. For patch changes, rerun `applyAllPatches` in an isolated copy or an applied tree verified to have no unsaved changes. Build `createPaperclipJar` when delivering a server. Check API implementations and callers together; protocol or plugin compatibility needs interactions with the affected clients or plugins.

`runDevServer` uses source-set output, so Java changes require recompilation and restart. Use a separate test directory and explicit configuration, not production worlds. The operator must read the EULA and decide whether to accept it. Enable the optional test plugin through `test-plugin.settings.gradle.kts`.

Before opening a PR, review main and generated repository diffs. Export required source changes and exclude caches, build output, runtime worlds, and unrelated edits. Describe the problem and trigger, resulting behavior, compatibility or threading effects, actual checks, and unverified scope. Compilation does not replace real client testing. Contributors must understand and own their code and explanations; disclose meaningful AI assistance honestly and review its output.
