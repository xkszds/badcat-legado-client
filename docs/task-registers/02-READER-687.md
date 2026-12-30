# 第二类专属编号 687｜过期文档回调也必须释放自己的程序化滚动租约

- 日期：2026-12-27；基线 main：`ef73adcb79b00fb2484247b82907349fafd8ade4`；承接任务686；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务686让 WebView 导航取消时旧 evaluator callback 以 null 完成，并加入 host document-generation fence；继续审查 Activity callback 发现 `restoreLegacyReaderPageFinished` 的 `onRestored` 仍把 `completeProgrammaticScroll(scrollGeneration)` 放在 `restoreIsCurrent()` 内。文档 generation 已过期时，旧 callback 虽已送达，却不会释放它自己持有的 scroll generation，造成 `readerScrollState.isProgrammatic` 悬挂；同步异常 catch 分支也有同样的短路顺序。
- 修复：callback/catch 一旦结算，先调用带 generation 参数的 `completeProgrammaticScroll`；只有该 generation 确实仍为当前值且 document/chapter/host fence 仍有效时，才执行 pixel fallback、持久化或进度更新。若用户滚动或新程序化滚动已取得所有权，旧 generation completion 返回 false，不会清除新状态。
- 实际调用链：`ScopedWebViewJavascriptExecutor.onNavigationStarted` → canceled callback(null) → `LegacyReaderDomViewportAdapter` completion → Activity `onRestored` → release own scroll generation → current-document-only fallback/persistence。新旧文档相同 URL 时仍由 host generation 隔离。
- 回归源码：新增 Activity contract，要求 callback 与同步异常 catch 均先完成本次 generation，再检查 `restoreIsCurrent()`；原有 `ReadAloudReaderScrollStateTest` 已覆盖用户滚动使旧 generation 失效、不能完成新状态的语义。
- 固定上游：不改变 pinned Legado 的可见行采集、`ReadBook.saveRead()`、Bookmark.chapterPos 或 Canvas 进度契约。
- 验证边界：源码/测试/调用链静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：688。
