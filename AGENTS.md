# Instructions for Coding Agents

These instructions apply throughout the Lophine repository. Read the relevant
parts of [the contribution guide](docs/CONTRIBUTING_EN.md) before changing code.
The [Simplified Chinese guide](docs/CONTRIBUTING.md) is also available. Inspect
the current checkout and Gradle task definitions when a documented path or task
does not match the working tree.

## Project and toolchain

Lophine is a Folia-based Minecraft server fork with Paper API compatibility.
Use the checked-in Gradle wrapper and JDK 25. The Minecraft version and upstream
Folia revision are recorded in `gradle.properties`; use those revisions when
comparing upstream behavior. Do not update upstream references as incidental
cleanup.

On Windows, use `.\gradlew.bat`; on Linux and macOS, use `./gradlew`. Keep paths
and commands portable instead of embedding a contributor's local JDK location.

## Locate the persistent editing target

The build combines tracked Lophine sources with applied upstream sources:

| Area | Applied or direct source | Persistent changes |
| --- | --- | --- |
| Lophine implementation and resources | `lophine-server/src/main/` | Edit tracked files directly |
| Minecraft implementation | `lophine-server/src/minecraft/java/` | `lophine-server/minecraft-patches/` |
| Paper server implementation | `paper-server/` | `lophine-server/paper-patches/` |
| Folia server implementation | `folia-server/` | `lophine-server/folia-patches/` when configured |
| Paper API | `paper-api/` | `lophine-api/paper-patches/` |
| Folia API | `folia-api/` | `lophine-api/folia-patches/` when configured |
| Module build scripts | Applied `lophine-*/build.gradle.kts` | Corresponding `build.gradle.kts.patch` |

Confirm the actual path and owning patch before editing. Several applied trees
and module build scripts are ignored by Git and can be replaced by patch tasks.
A change made only in an ignored tree is not a persistent repository change.
Inspect nested Git repositories separately from the main repository.

## Patch workflow and ownership

**Never generate single-file (per-file) patches.** This rule overrides the
contribution guide's per-file workflow, including for small changes and
temporary exports in isolated checkouts.

**Fixes to existing features must be merged into the corresponding existing
feature patches (`features/*.patch`).** This applies even if the fix touches
only one upstream file or the owning patch has never touched that file before.
Do not add a separate follow-up patch for a fix or revert.

1. Inspect the branch, HEAD, staged changes, unstaged changes, and untracked
   files. Read the relevant applied source, callers, and existing patches.
2. If applied sources are missing, prepare them with `applyAllPatches` when
   source preparation is within the task's scope. Preserve any existing applied
   source edits before running tasks that recreate those trees.
3. Edit directly maintained Lophine files in place. For applied upstream
   sources, trace ownership through the implementation and Git history. Fold
   each part of a fix into its owning generated feature commit before export.
   Preserve later commits and isolate rebases that would affect other work.
4. Use fully qualified feature export tasks. Check the task graph with
   `--dry-run` and exclude per-file rebuild dependencies with `-x`. Use
   `tasks --all` to identify the corresponding tasks for other layers.

   ```powershell
   .\gradlew.bat :lophine-server:rebuildMinecraftFeaturePatches -x :lophine-server:rebuildMinecraftFilePatches
   .\gradlew.bat :lophine-server:rebuildPaperServerFeaturePatches -x :lophine-server:rebuildPaperServerFilePatches
   ```

5. Review every exported file, including untracked files. For an existing
   feature fix, verify that only the owning feature patches changed and no
   new patch files were created. Keep unrelated formatting and patch metadata
   out of the diff. Reapply changed patches in an isolated checkout or a
   verified clean generated tree, then validate the resulting source.

Patch tasks can update local Git history inside generated repositories. Keep
that work scoped to the patch being changed; use isolation when other edits
would be overwritten. Do not commit generated source files into the main
repository. If the user requests source-only work, report which changes still
need export instead of exporting them automatically.

Keep Carpet integrations grouped by origin: vanilla Carpet and Scarpet in the
Carpet feature patch, and AMS, ORG, and TIS changes in their respective feature
patches. Use configuration `section` annotations and the actual implementation
to establish ownership, including changes mixed within one Minecraft class.
Keep genuinely shared integration in the common Carpet patch. Inspect current
filenames instead of assuming patch numbers are stable.

When splitting or reordering patches, verify that the complete resulting source
tree matches the original tree unless a behavior change was requested. Preserve
subsequent patch contents and ordering, adjusting numbering only as needed.

## Validation

Choose checks that exercise the changed behavior. Typical PowerShell commands
from the repository root are:

```powershell
.\gradlew.bat applyAllPatches --console=plain --stacktrace --no-daemon
.\gradlew.bat :lophine-server:compileJava --console=plain --stacktrace --no-daemon
.\gradlew.bat :lophine-server:test --tests 'package.RelevantTest' --console=plain --no-daemon
.\gradlew.bat verifyLangFiles --console=plain --no-daemon
git diff --check
```

Use actual existing test names in place of the example filter. Add a focused
regression test when it can meaningfully reproduce a defect. Run broader checks
when shared behavior changes or focused results leave an unresolved concern.
For documentation-only changes, review links, paths, commands, and the diff;
server compilation is not required.

Use `createPaperclipJar` when a distributable server artifact is needed. Runtime
checks should use a separate test directory and explicit server configuration.
Do not change EULA acceptance or operate an existing server or world as an
incidental validation step. `runDevServer` uses source-set output, so recompile
and restart it after relevant Java changes.

Record the commands actually run and their outcomes. Compilation, unit tests,
patch application, and a real client/server interaction establish different
things. State any untested protocol, plugin, or runtime path explicitly.

## Configuration and localization

Configuration changes must cover loading, defaults, runtime edits, persistence,
and migration where applicable. Preserve existing values during comment-only
refreshes. Use the shared configuration path handling rather than duplicating
section construction in individual consumers.

Carpet configuration uses the `carpet` hierarchy with source-specific sections
such as `ams`, `org`, and `tis`. Keep rule bindings aligned with the corresponding
configuration annotations.

Update names and descriptions for affected keys directly in
`lophine-server/src/main/resources/assets/lophine/lang/zh_cn.json`; source documents
under `assets/lophine/markdown/zh_cn/` follow the same rule. Simplified Chinese is
the Crowdin source language and the only locale contributors commit to the
repository. Every other locale, including `en_us` and `zh_tw`, is translated on the
Crowdin project and synced daily by the `lang` job in
`.github/workflows/auto-update-upstream.yml`, which overwrites the matching files
under `lang/` and `markdown/` and delivers them through the `crowdin-sync-daily`
pull request. Do not hand-edit those translation files in feature work; the next
sync replaces them, so submit translation fixes on Crowdin instead.

Preserve translation placeholders and use `verifyLangFiles` to check language
assets. That task validates only `zh_cn.json`: JSON structure, string keys, and
non-blank string values. The other locale files are Crowdin output and are not
checked, so passing does not establish their coverage or key alignment. Run
`sortLangKeys` only when the change calls for rewriting their order; it rewrites
every language file, including Crowdin translations.

## Java, threading, and compatibility

Follow surrounding Java style and retain annotations and contracts. For Folia
changes, identify which region owns each entity, chunk, and mutable object;
trace scheduling and completion through unload, retirement, and shutdown.
Preserve plugin events, native operation order, and compatibility contracts.

For hot paths, explain allocation and computational costs. Keep performance
predictions separate from measurements. Distinguish confirmed defects from
risks, and attribute findings to Lophine, upstream behavior, unsupported usage,
or unknown origin with source evidence.

## Git and communication

Preserve unrelated changes. In the main repository, stage, commit, or push only
when the user requests those actions. Publish or send project-facing messages
only when requested. Explain changes using verified behavior and evidence; do
not invent validation or speak for maintainers.

At completion, identify changed files, behavior, validation results, remaining
checks, and whether the main repository was committed or pushed. A suggested
commit message is not evidence that a commit was made.
