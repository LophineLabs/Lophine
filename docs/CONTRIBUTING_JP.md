# Lophine への貢献

[English](./CONTRIBUTING_EN.md) | [中文（简体）](./CONTRIBUTING.md) | [中文（繁體）](./CONTRIBUTING_ZH_TW.md) | **日本語**

Lophine への貢献をありがとうございます。PR には問題、実装方法、検証結果を記載し、変更内容と保守コストをレビューできるようにしてください。コーディングエージェントを使用する場合は、ルートの [AGENTS.md](../AGENTS.md) にも従ってください。

## 開発環境と最初のビルド

- Git と JDK 25 を用意し、リポジトリ付属の Gradle Wrapper を使用します。現在のコンパイル用ツールチェーンと CI は Java 25 を使用します。
- Minecraft のバージョン、Folia の基準コミット、プラグインのバージョンは `gradle.properties`、`settings.gradle.kts`、各モジュールのビルド設定で確認してください。
- Windows では OS と Git の長いパス対応を有効にしてください。[Windows の説明](https://learn.microsoft.com/windows/win32/fileio/maximum-file-path-limitation)と [Git for Windows FAQ](https://gitforwindows.org/faq.html#i-get-errors-trying-to-check-out-files-with-long-path-names)を参照できます。
- 個人アカウントの Fork と、対象ブランチを基にした作業ブランチを推奨します。最初に `git status` を確認し、既存の変更を保持してください。

コマンドはメインリポジトリのルートで実行します。例は PowerShell 用です。Linux/macOS では `.\gradlew.bat` を `./gradlew` に置き換えてください。

```powershell
java -version
git --version
.\gradlew.bat applyAllPatches --console=plain --stacktrace --no-daemon
.\gradlew.bat :lophine-server:compileJava --console=plain --no-daemon
.\gradlew.bat createPaperclipJar --console=plain --no-daemon
```

Paperclip JAR は `lophine-server/build/libs/` に出力されます。`applyAllPatches` は上流ソースを準備し、各層のパッチを適用します。初回は依存関係をダウンロードします。適用により生成ディレクトリが再作成される場合があるため、既存の生成ソース変更は先に保存またはパッチへ書き出してください。

## 正しい編集対象を選ぶ

Lophine は ComfreyWeight による多層パッチ構成で、Folia、Paper、Minecraft のソースを使用します。直接管理するファイルと、パッチ適用で生成するファイルでは手順が異なります。

| 変更対象 | 編集場所 | メインリポジトリの保存先 |
| --- | --- | --- |
| Lophine 独自の実装、設定、リソース、テスト | `lophine-server/src/main/`、`lophine-server/src/test/` | ファイルを直接コミット |
| Lophine の新規 API とテスト | `lophine-api/src/main/`、`lophine-api/src/test/` | ファイルを直接コミット |
| Minecraft Java | `lophine-server/src/minecraft/java/` | `lophine-server/minecraft-patches/features/` |
| Minecraft 標準リソース | `lophine-server/src/minecraft/resources/` | 現在、この層には機能パッチの書き出しタスクがありません |
| Paper サーバーのソース、リソース、テスト | `paper-server/` | `lophine-server/paper-patches/features/` |
| 既存の Paper/Bukkit API | `paper-api/` | `lophine-api/paper-patches/features/` |
| Folia 独自のサーバーまたは API ファイル | `folia-server/`、`folia-api/` | 対応するモジュールの `folia-patches/features/`（設定されている場合） |
| モジュールのビルドスクリプト | `lophine-*/build.gradle.kts` | 対応するモジュールの既存の `build.gradle.kts.patch` を直接編集 |

パッチ適用後のソースやビルドスクリプトは通常、メインリポジトリの Git 管理対象外です。これらのファイルだけを編集すると、パッチの再適用時に変更が失われます。Lophine 独自のクラス、リソース、テストはパッチを生成せず、メインリポジトリで直接管理します。これらのディレクトリに追加した新規ファイルもコミットに含めてください。

## 機能パッチの選び方と書き出し方

**ファイル単位のパッチ（per-file patches）の生成は禁止です。** 小規模な変更や、隔離した作業コピーでの一時的な書き出しにもこのルールを適用します。

**既存機能の修正は、必ず対応する既存の機能パッチ（`features/*.patch`）に組み込んでください。** 変更対象が上流の 1 ファイルだけの場合や、そのファイルが元のパッチに含まれていなかった場合も同様です。修正や取り消しのために別のパッチを追加してはいけません。複数の機能にまたがる修正は、機能ごとに分けてそれぞれのパッチに組み込みます。

### 既存機能を修正する

生成されたソースには独立した Git 履歴があります。対象ディレクトリで `git rev-parse --show-toplevel` と `git status` を実行し、すべてのパッチを適用した状態で開発と検証を行います。実装と呼び出し元を調べ、`git log` と `git blame` で対象機能のコミットを特定してください。`file` タグはその層の File Patches コミットを指します。`file..HEAD` で後続の機能コミットを一覧できます。

以下は Minecraft の例です。ファイルのパスは生成リポジトリを基準とした相対パスに、`<target-hash>` は対象機能のコミットハッシュに置き換えてください。リベースが他の作業に影響する場合は、隔離した作業コピーを使います。メインリポジトリではこのリベースを実行しないでください。

```powershell
git -C lophine-server/src/minecraft/java log --oneline file..HEAD
git -C lophine-server/src/minecraft/java add -- path/to/ChangedClass.java
git -C lophine-server/src/minecraft/java commit --fixup=<target-hash>
git -C lophine-server/src/minecraft/java rebase -i --autosquash '<target-hash>^'
```

リベースの実行計画を確認し、修正が元の機能コミットに統合され、後続のコミットとその順序が維持されることを確かめてから保存します。競合が発生した場合は、各変更がどの機能に属するかを確認して解決してから続行してください。

### 独立した機能を追加する

新しい独立した機能を追加する場合は、対応する生成リポジトリで実装と検証を行い、機能コミットを作成します。ここでも Minecraft を例にします。

```powershell
git -C lophine-server/src/minecraft/java status --short
git -C lophine-server/src/minecraft/java add -- path/to/ChangedClass.java
git -C lophine-server/src/minecraft/java commit -m "Describe the feature"
```

### 機能パッチを書き出して確認する

メインリポジトリのルートで、対象の層に対応するコマンドを `--dry-run` 付きで実行し、タスクの実行計画を確認します。ファイル単位のパッチを再生成するタスクが含まれていないことを確認したら、`--dry-run` だけを外して再実行します。依存タスクによるファイル単位のパッチ生成を防ぐため、**`-x` とその直後の完全なタスク名は必ず残してください。** 他の層のタスクは `.\gradlew.bat tasks --all :lophine-server:tasks --all --console=plain` で確認できます。

| 対象の層 | 書き出し前の確認 |
| --- | --- |
| Minecraft Java | `.\gradlew.bat :lophine-server:rebuildMinecraftFeaturePatches -x :lophine-server:rebuildMinecraftFilePatches --dry-run` |
| Paper サーバー | `.\gradlew.bat :lophine-server:rebuildPaperServerFeaturePatches -x :lophine-server:rebuildPaperServerFilePatches --dry-run` |
| Paper API | `.\gradlew.bat :rebuildPaperApiFeaturePatches -x :rebuildPaperApiFilePatches --dry-run` |
| Folia サーバー | `.\gradlew.bat :lophine-server:rebuildFoliaServerFeaturePatches -x :lophine-server:rebuildFoliaServerFilePatches --dry-run` |
| Folia API | `.\gradlew.bat :rebuildFoliaApiFeaturePatches -x :rebuildFoliaApiFilePatches --dry-run` |

書き出し後は、ステージ済みの変更や未追跡ファイルも含めて、すべての変更を確認します。

```powershell
git status --short --untracked-files=all
git diff HEAD -- '*.patch'
git diff --check HEAD
```

既存機能の修正では、変更されたパッチが対象機能のものだけであり、新しいパッチファイルが作成されていないことを確認してください。無関係な書式やパッチのメタデータの変更は差分から除外します。隔離した作業コピーか、未保存の変更がないことを確認した生成ツリーで `applyAllPatches` を再実行し、再適用後のソースを検証してください。

## 所有元、スタイル、互換性

- Carpet、Scarpet、共通統合は Carpet パッチに置きます。AMS、ORG、TIS は出典ごとのパッチに分け、同一クラス内も設定の `section` と実装を基に分類します。固定番号ではなく現在のファイル名を確認してください。
- パッチの分割や並べ替えでは、意図した動作変更がない限り最終ソースツリーを元と一致させます。後続パッチの内容と必要な適用順序を保持してください。
- 周囲のコードスタイルに従います。上流変更には意味のある `// Lophine - ...` または `// Lophine start/end - ...` を付け、上流コメント、著者、ライセンス情報を保持します。複雑な機能はパッチコミット本文で理由と保守上の要点を説明してください。
- Folia ではエンティティ、チャンク、可変状態のスレッド所有権を確認し、リージョン間スケジュール、アンロード、削除、停止処理を追ってください。非同期実行だけではスレッド安全性を説明できません。
- プラグインイベント、API 契約、永続化形式、既定設定の互換性を保ちます。性能変更では仕組み、シナリオ、測定結果を示し、予測を実測値として扱わないでください。

## 設定とローカライズ

既存の `@ConfigClassInfo`、`@ConfigInfo`、共通の `ConfigPaths` を使用し、読み込み、既定値、実行時変更、保存、旧パス移行を確認します。コメント更新ではユーザー値を保持してください。Carpet 拡張は `carpet` 階層と出典別の section を使います。

<!-- Lophine: AI 翻訳ここから - 簡体字中国語の原文 (docs/CONTRIBUTING.md) を AI が翻訳した箇所です。ネイティブの方による確認を歓迎します -->

設定名や説明を変更したら、`lophine-server/src/main/resources/assets/lophine/lang/zh_cn.json` の該当キーを直接更新し、書式プレースホルダーを保持してください。簡体字中国語は Crowdin の元言語であり、貢献者がリポジトリに直接コミットする唯一のロケールです。`assets/lophine/markdown/zh_cn/` 配下の原文書も同じ扱いになります。

`en_us` や `zh_tw` を含むその他のすべてのロケールは [Crowdin プロジェクト](https://crowdin.com/project/lophine) で翻訳されます。`.github/workflows/auto-update-upstream.yml` の `lang` ジョブが毎日簡体字中国語のソースをアップロードし、全訳文をダウンロードして `lang/` と `markdown/` の対応ファイルを上書きし、`crowdin-sync-daily` ブランチの PR として届けます。機能 PR でこれらの訳ファイルを直接編集しないでください。次の同期で置き換えられます。訳文の修正は Crowdin 上で行ってください。

```powershell
.\gradlew.bat verifyLangFiles --console=plain
```

このタスクは `zh_cn.json` だけを検証します（JSON 構造、キーが文字列、値が空でない文字列）。他の言語ファイルは Crowdin 同期で生成されるため検証対象ではなく、成功しても各ロケールの完全性やキーの整合は保証されません。`sortLangKeys` は Crowdin 訳文を含むすべての言語ファイルの順序を書き換えます。整列が必要なときに実行し、差分全体を確認してください。

<!-- Lophine: AI 翻訳ここまで -->

## 検証と PR

変更範囲に合った検証を選びます。ドキュメントだけの変更にサーバーのコンパイルは不要です。

```powershell
git diff --check
.\gradlew.bat :lophine-api:compileJava :lophine-server:compileJava --console=plain --no-daemon
.\gradlew.bat :lophine-server:test --tests 'package.RelevantTest' --console=plain --no-daemon
```

テストフィルターは実在するテストに置き換えます。パッチ変更では隔離コピー、または未保存の変更がないことを確認した生成ツリーで `applyAllPatches` を再実行してください。サーバーを配布する場合は `createPaperclipJar` をビルドします。API 変更は実装と呼び出し元を併せて確認し、プロトコルやプラグイン互換性は対応するクライアント／プラグインとの実際の通信で検証します。

`runDevServer` はソースセット出力を使用するため、Java 変更後は再コンパイルと再起動が必要です。独立したテストディレクトリと明示的な設定を使い、本番ワールドは使用しないでください。EULA は実行者自身が読み、同意するか判断します。任意のテストプラグインは `test-plugin.settings.gradle.kts` で有効にできます。

PR 前にメインと生成リポジトリの差分を確認し、必要な変更をパッチに書き出して、キャッシュ、ビルド成果物、実行ワールド、無関係な変更を除外してください。問題と発生条件、最終動作、互換性やスレッドへの影響、実施した検証、未検証範囲を説明します。コンパイル成功は実クライアント検証の代わりにはなりません。貢献者はコードと説明を理解し、責任を持ってください。意味のある AI 支援を受けた場合は正確に説明し、出力を確認してください。
