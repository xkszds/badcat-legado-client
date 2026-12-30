# 第二类专属编号 684｜封闭 DOM 视口延迟重试中的同步异常

- 日期：2026-12-27；基线 main：`bd04a41d15aca747542471bc49d36dc698898cf2`；承接任务683；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务683的 Activity try/catch 只包围 `restoreParagraphViewportWithRetry` 的首次同步调用。首次 false/null 后，后续 attempt 由 `WebView.postDelayed` 在原 try/catch 返回后触发；如果第二/第三次 `evaluateJavascript` 因 WebView 销毁、JS lease 或 evaluator 临时异常同步抛出，异常会逃出 UI runnable，可能造成主线程崩溃，且 completion 不回调，programmatic-scroll generation 无法正常结束。
- 修复：将异常保护下沉到 adapter 的每次 attempt 内。延迟 attempt evaluator 抛错时按一次失败结果处理，在剩余次数内继续有界重试；达到次数上限、document/scroll fence 失效或调度器拒绝/抛错时，以 null 完成一次性 callback，让 Activity 走既有 pixel fallback/anchor retain 分支。若 evaluator 已同步回调后又抛错，attempt once guard 阻止二次完成；不改变成功结果、三次上限或32ms调度。
- 调用链：`SourceChapterActivity.restoreLegacyReaderPageFinished` → `LegacyReaderDomViewportAdapter.restoreParagraphViewportWithRetry` → 每轮 `ScopedWebViewJavascriptExecutor.evaluate`；每轮 evaluator 与 retry scheduler 异常均在 adapter 边界内收口，Activity 原有 documentVersion/chapter/scroll-generation fence 与 fallback owner 不变。
- 回归源码：新增延迟第二轮 evaluator 同步抛错后第三轮成功、所有 evaluator attempt 抛错后只完成一次 null、scheduler 抛错安全完成；Activity contract 锁定每轮 catch、调度异常保护、attempt once guard 与次数上限。
- 固定上游：pinned `ReadBookActivity.onPause()` 仍先 `ReadView.updateScrollReadPosition()` 再 `ReadBook.saveRead()`；本任务只修复 Badcat DOM fallback 的 evaluator retry 异常生命周期，不改变 Legado Bookmark/chapterPos、Canvas progress、章节分页或持久化语义。
- 安全边界：不修改 JS lease owner、AdBlock/AdMark 注入顺序、历史 preference keys、DOM paragraph ID、pixel fallback 语义；不删除旧阅读器主体/WebView fallback。
- 验证边界：完成当前 main、生产 adapter/Activity 调用链、回归源码及固定上游静态审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：685。
