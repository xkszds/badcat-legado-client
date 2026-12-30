# 第二类专属编号 631｜修复 WebView DOM 脚本执行门禁与净化文档身份错配

- 日期：2026-12-26；基线 main：`d6b796e96523c5c0c1adce9199237ea65f8512f2`；承接任务 630；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：`LegacyReaderWebViewHost` 将 JavaScript 关闭，但 Activity 仍直接调用 `evaluateJavascript` 进行 DOM 段落快照/恢复、朗读高亮和选区定位；未配置 AdBlock 注入时没有任何路径开启 JS，普通 fallback 页面因此无法可靠执行内部 DOM 脚本。
- 根因二：purification adapter 用 source URL 同 `webView.url` 做文档身份比较；但 HTML 由 `loadDataWithBaseURL(latestReaderBaseUrl, ...)` 加载，`webView.url` 是 reader base URL，source URL 与 base URL 不同，注入会被错误拒绝。
- 修复：新增 `ScopedWebViewJavascriptExecutor`，所有 Activity DOM 脚本和 AdBlock/AdMark 注入共用同一 lease；并发评估引用计数、最后回调恢复原始 JS 状态、导航时递增 generation 并恢复基线、旧回调不得修改新文档设置、同步异常释放 lease。Activity 不再直接调用 WebView.evaluateJavascript。
- URL fence：adapter 单独接收 source URL（用于 `BadcatPurificationUrlPolicy.injectionForPage`）和 document/base URL（用于同 `webView.url` 的生命周期 ticket），修正两种 URL 身份混用。
- 实际调用链：SourceChapterActivity DOM scripts → LegacyReaderWebViewHost → ScopedWebViewJavascriptExecutor；`onLegacyReaderPageFinished(view, sourceUrl, baseUrl)` → purification adapter（source URL 规则匹配、base URL 文档 fence）→ 同一个 host evaluator。
- 回归源码：新增 `ScopedWebViewJavascriptExecutorTest` 覆盖临时启用/恢复、并发、跨导航迟到回调、同步异常与原本启用状态保留；扩展 `SourceChapterReadAloudHostContractTest` 锁定 DOM evaluator 共用、source/document URL 分离和直接调用清除。
- 安全边界：JS 不长期启用；不增加 JavascriptInterface，file/content access 继续 false。API28/35 WebView 运行时仍需验证。
- 上游依据：Android WebView 官方文档说明 JavaScript 默认关闭，页面执行 JavaScript 需显式启用；`evaluateJavascript` 在当前页面上下文异步执行。固定 Legado Bookmark/ReadView 契约未修改。
- 状态：生产调用链与回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：632。
