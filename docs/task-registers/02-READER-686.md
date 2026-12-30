# 第二类专属编号 686｜让 WebView 导航取消可靠完成旧文档异步回调

- 日期：2026-12-27；基线 main：`99cbd1fa03860977c0606b481130e0c22c952056`；承接任务685；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`ScopedWebViewJavascriptExecutor.onNavigationStarted()` 只清空 pending evaluation 计数并恢复 JavaScript 设置，却不完成旧 evaluation 的调用方 callback。WebView 在导航/销毁时可以丢弃旧 `evaluateJavascript` callback；DOM 视口重试因此可能永久保留 Activity 的 programmatic-scroll generation，净化 page-ready 也可能永久等待。若简单回调 null，DOM retry 又可能把 null 当作短暂失败并误打到同 URL 的新文档。
- 修复：执行器为每个 pending evaluation 保留 callback 与 generation；导航时在锁内一次性标记并清除旧请求、恢复原 JS 基线，锁外逐一以 null 完成 callback，隔离单个消费者异常；迟到的原始 WebView callback 通过同一 once guard 忽略。WebView host 在 page-start 增加独立 document generation，提供当前文档 fence；已销毁 host 的新 evaluation 立即 callback(null)。Activity 在净化 page-ready、DOM restore 入口和每轮 retry 的 `restoreIsCurrent` 中共同校验 host document generation，避免取消结果触发对新文档的重试。
- 实际调用链：`SourceChapterActivity.onLegacyReaderPageFinished` → `BadcatWebViewPurificationAdapter` → `LegacyReaderWebViewHost.evaluateJavascript` → `ScopedWebViewJavascriptExecutor`；导航/销毁取消 callback 后，由 Activity 的 generation/document/scroll fence 决定是否继续恢复或完成旧任务。Canvas 主路径不依赖该 WebView；历史 DOM/pixel 位置迁移和不支持页面 fallback 继续按需使用。
- 回归源码：扩展 `ScopedWebViewJavascriptExecutorTest` 覆盖导航时多个 pending callback 各自 null 一次、迟到旧结果不重复回调、新文档 lease 正常工作、一个取消消费者抛错不阻止其他 callback；扩展 `LegacyReaderDomViewportAdapterTest` 覆盖导航取消后旧 DOM restore 完成一次且不调度重试；扩展 Activity/host contract 锁定 host navigation generation 贯穿 page-ready 与 DOM restore fence。
- 固定上游：pinned `ReadBookActivity.onPause()` 仍先采集 `ReadView.updateScrollReadPosition()` 再 `ReadBook.saveRead()`；`ReadView.updateScrollReadPosition()` 仍仅在可见、布局可用且当前章节对象匹配时采集。任务不改变 Bookmark.chapterPos、Canvas progress、章节内容或位置持久化 key。
- 验证边界：完成源码、测试源码、固定上游和实际调用链静态审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：687。
