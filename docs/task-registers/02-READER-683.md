# 第二类专属编号 683｜同文档内有限重试 DOM 视口锚点恢复

- 日期：2026-12-27；基线 main：`579b9132273ad058c5d24f401f54891c8dcb8604`；承接任务682；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 根因：任务682已经在 DOM restore 返回 false/null 且无 pixel fallback 时保留 paragraph anchor，但它只把 anchor 放回 pending state，实际恢复入口仅由 WebView `onPageFinished` 调用。当前文档不会因为保留状态而自动再次触发 page-finished；所以“后续页面可重试”并不等于当前加载文档可重试，短暂 DOM/layout timing failure 缺少同文档重试。
- 修复：在 `LegacyReaderDomViewportAdapter` 增加有界 `restoreParagraphViewportWithRetry`，默认最多三次 evaluate；首次 false/null 后通过 Activity 提供的 UI scheduler 在32ms后重试同一文档。成功立即完成；达到上限后将最后结果交回 Activity 既有 pixel fallback/anchor retain 分支。每次 evaluation callback 与整体完成各有 once guard；chapter/document fence 失效、scroll generation 被用户操作取消或 scheduler 无法排队时立即停止，不继续操作旧文档。
- 实际调用链：`SourceChapterActivity.restoreLegacyReaderPageFinished` → `LegacyReaderDomViewportAdapter.restoreParagraphViewportWithRetry` → `LegacyReaderWebViewHost.ScopedWebViewJavascriptExecutor`；Activity 以 `restoreIsCurrent() && readerScrollState.isProgrammatic` 作为重试 fence，并通过 `WebView.postDelayed({ retry() }, 32ms)` 调度；耗尽后仍由原 Activity fallback/retain 分支决策。其他 DOM text-position/native fallback 调用仍使用原一次性方法，不扩大重试范围。
- 回归源码：扩展 `LegacyReaderDomViewportAdapterTest`，覆盖 false/null 后同文档恢复成功、达到最大次数后只回调一次、重复单次 callback 不得抢先成功、document fence 过期停止重试和 scheduler 无法排队；扩展 Activity contract 锁定有限次数、32ms UI 调度与 scroll/document fence。
- 固定上游：pinned `ReadBookActivity.onPause()` 仍先调用 `ReadView.updateScrollReadPosition()` 再 `ReadBook.saveRead()`；本任务只改善 Badcat legacy DOM fallback 的短暂锚点恢复时序，不改变 Legado Bookmark/chapterPos、Canvas progress 或上游分页/保存语义。
- 安全边界：不改变 source/book/chapter identity、documentVersion、JS lease owner、AdBlock/AdMark 注入顺序、历史 preference keys、DOM paragraph ID 格式或像素 fallback 语义；不删除旧阅读器主体/WebView fallback。
- 验证：仅完成源码、固定上游、测试源码和实际调用链接线静态审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：684。
