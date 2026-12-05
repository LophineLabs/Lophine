# 验证记录与复测

这是部分功能迁移的证据，不是整个 Carpet 测试套件全部通过的声明。

## 已保存结果

| 范围 | 实际结果 | 记录 |
| --- | --- | --- |
| 第17批源码与完整打包 | 17/17源码补丁重放，87最新源postimage，62严格Mixin类；完整依赖包构建3分30秒成功 | `records/batch17-build-manifest.json`、`batch17-source-replay.json` |
| 结构保存新规则 | 同一完整探针：旧16包10项中准确失败3项；新17包10/10通过 | `records/log-excerpts.json` |
| 无Carpet默认捕获 | 独立无Carpet依赖探针1/1通过；原完整探针不能在base加载的失败也保留 | `records/log-excerpts.json` |
| 模块切换 | full、disabled、同目录disabled→full四项均Done/Probe=true、exit0、无强杀，运行时SHA分别对应full/base | `records/batch17-module-matrix.json` |
| Clip一致性与补丁链 | 2296个本地Clip class字节相同，原版→base→full的输入/输出/补丁哈希和carpet标签一致；full638/base0 | 第17批build manifest |
| XP核心 | 22项native和1项config通过，合计23；非全部补充案例 | `records/xp-core-batch15.json` |
| XP补充边界 | 7项验收通过，另2项仅为原生单份诊断；O05/O08–O11仍待测 | `records/xp-edge-batch15.json` |
| 异步owner与清理前置 | 第16批两个真实owner及child/取消视图/兄弟失败通过；marker与closing-r2回归通过 | `records/log-excerpts.json`、第16批manifest |
| 配套构建检查 | Clip四模式通过；Weight两个聚焦用例报告各1项、0失败/错误，Gradle成功（可复用up-to-date结果） | `records/log-excerpts.json` |

`log-excerpts.json` 只抽取检查标记与终态，记录原始日志SHA256；它不是完整日志。原机器路径已替换为占位符。历史XP结果的pending列表只描述当时状态，后续补充覆盖以另一份edge结果为准，不能简单把所有数字相加为全功能覆盖率。

## 保留的失败

- batch13 marker终态曾错误识别Moonrise回调；batch14修正后通过，后续16回归通过。
- closing首次runner在日志writer仍打开时读文件导致验证失败；修正测试runner后fresh r2通过，不把首次计为完整通过。
- 第17批首次base检查插件直接链接Carpet异常类型，模块关闭时插件不能加载。未修改生产代码来迁就它，改用独立无Carpet依赖探针后fresh r2通过。
- phase7B隔离候选的中断/重复租约/异常诊断/测试竞态与分配问题有失败对照；尚未集成，本次没有上传其候选源码或声称原生扫描通过。

## 结构规则原生复测

源码位于 `lophine-server/carpet-module/verification/structure`，两份Java与原验证源码字节相同；[source-hashes.json](../../lophine-server/carpet-module/verification/structure/source-hashes.json)可核对。编译入口只准备测试插件，不接受EULA、不启动服务器。

```powershell
.\lophine-server\carpet-module\verification\structure\Build-Probes.ps1 -RuntimeJar <FULL_RUNTIME_JAR> -LibrariesDirectory <TEST_SERVER_LIBRARIES>
```

`RuntimeJar` 是实际解包后的原生full服务端，例如 `versions/26.3/lophine-26.3.jar`，不是外层启动器。依赖目录应包含该测试构建实际使用的API和运行库。输出在测试源目录的忽略项`build/`中，不应提交。

在自行准备并接受EULA的独立测试目录，以loopback和新世界运行。full场景只安装输出的`CarpetRules5Probe.jar`，在`-jar`前加`-Dn3.expectCarpet=true`；base场景只安装`CarpetRules5BaseProbe.jar`，并加`-Dn3.expectCarpet=false -Dmorninggloryclip.disableModule=carpet`。不要把两个探针同时装入同一服，也不要在生产世界运行。

full探针在真实region owner加载的单区块中放置5格样本与真实结构方块，调用原生保存到内存，验证精确相对位置/方块palette、规则source-null同步/重置、无效值回退、命令拒绝及原调用者排除项。最后恢复样本、移除内存模板和chunk ticket，不做磁盘模板保存。base探针无Carpet符号依赖，验证默认捕获与模块类缺失。

应获得`RULES5_PASS count=10 failures=0`或base的`count=1`。必须另外确认正常`stop`、进程退出0，以及没有异常/强杀；收到PASS标记本身不等于所有启动和停机路径已验证。

## 未覆盖项

真实客户端结构编辑协议、扩大结构尺寸、客户端渲染、其他插件复杂并发、完整Scarpet API、全世界清理/正式停机gate、假人崩溃恢复，以及其余未迁移规则，不在这些检查的保证范围内。最终候选独立代码审查也尚未完成。
