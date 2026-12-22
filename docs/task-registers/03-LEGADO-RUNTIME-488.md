### 第三类专属编号 488｜修复第一层失败中确认的 BaseSource ABI 与 Raw AnalyzeUrl 测试宿主缺口

- 日期：2026-12-23；承接记录 487；审查基线 main：095e499aeeba62ba49544ad837a106224072bc7a；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层 Run 51089538998（workflow 448736911，event=push，SHA 095e499aeeba62ba49544ad837a106224072bc7a）的 integration-contract、固定 Rhino artifact 与 12 份扩展源码检查通过；`:app:testDebugUnitTest` 执行约 2 分 11 秒后失败，1,311 项中 157 项失败。它不是 45 分钟超时；失败分布跨 Rhino/宿主、Room/模型、阅读器、媒体及其他测试类别。
- 逐条日志确认本次闭合的三项第三类缺口：
  1. 固定 BaseSource 的 `evalJS(String, ScriptBindings.() -> Unit = {})` 仅有 Kotlin 默认参数，不会生成 Java/Rhino 可反射的一参数 JVM overload。导航 wrapper 只覆写双参数形式，书源脚本调用 `source.evalJS('...')` 报 `Can't find method ...evalJS(string)`。在 `SourceNavigationBoundBaseSource` 显式增加一参数 overload，并委托双参数导航上下文实现。
  2. `supportsSourceScopedLegadoTextDownloadReadAndDelete` 与 `downloadFileUsesSharedExternalCacheRelativeFileStore` 的 direct-runtime fixture 只注入文本 `sourceConnectRequest`。固定上游 `BaseSource.downloadFile` 使用 Raw AnalyzeUrl streaming host，因此实际落入 fail-closed 默认 callback。两项测试改为注入 `sourceConnectAnalyzeUrlBytesStream`，通过真实 InputStream 消费字节并返回无 body response snapshot；生产传输路径不变。
  3. 大字节数组回归直接读取 Rhino Java String 的 `.length`，实际得到反射方法对象而非 JS 字符数。显式 `String(...)` 转换后再读 `.length`，不添加非上游 helper ABI。
- 本次只修改导航 BaseSource wrapper 与三个对应测试点；未改 pinned 上游、生产 HTTP transport、规则语义、工作流、45 分钟限制、PoC-3 门禁或第二层范围。
- 其他失败未被错误归类为本次已修复：AppConfig 未初始化的 JVM fixture、其余 Rhino host/ABI 差异、静态源码测试路径、Room/模型测试、阅读器/媒体测试等仍须按唯一责任类别追踪。尤其不得把 157 项失败概括为一个超时问题。
- 执行边界：源码与回归已静态复核；本次未在本地运行 Gradle/JUnit。真实 app 源码/测试改动命中第一层 `app/src/main/**` 与 `app/src/test/**` push filter，按既有第一层授权通过一次原子 main 提交触发 workflow 448736911；只跟踪该精确 SHA，不启动第二层、不改 workflow、不构建 APK、不访问服务器、不触碰原始 APK/数据。验证状态仍以该 SHA 的 Actions 结果为准。
- 任务归属说明：用户最新活动仍是第三类第 6 项宿主接入；本记录是第一层失败证据揭示的第 3 项 BaseSource/JS ABI 跨项依赖修复，不改变六项顺序，也不宣称第 3 项整体完成。
- 状态：THREE CONFIRMED RHINO ABI/FIXTURE GAPS CORRECTED; SOURCE REVIEWED; FIRST-LAYER REVALIDATION TRIGGERED BY REAL CODE CHANGE; NOT VERIFIED UNTIL EXACT-SHA RUN COMPLETES.

