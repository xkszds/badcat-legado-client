# 第二类专属编号 682｜DOM 视口恢复失败时保留锚点并安全回退

- 日期：2026-12-27；基线 main：`5d1ad67cc4c18634029a07baff54bcd34c13afaa`；承接任务681；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 根因：`LegacyReaderPageFinishedRestoreAdapter.consume` 在 DOM paragraph restore 真正完成前就清除 pending viewport ID/offset。若 `evaluateJavascript` 同步抛错、异步结果为 false/null，且没有 legacy pixel scrollY fallback，阅读位置请求就被永久丢弃；后续相同文档无法重试。另，任务681拆分 page-finished 恢复函数时遗留多余类级右花括号，提前关闭 `SourceChapterActivity`，后续成员方法落到类外。
- 修复：DOM restore 成功路径保持原行为；失败时优先 pixel fallback。无 pixel fallback 时，通过 `retainViewportForRetry` 仅在 chapter URL/documentVersion 双重 fence 匹配、且 state 尚无更新 viewport capture 时重新登记原 paragraph ID/offset，避免旧 callback 覆盖新滚动位置。DOM evaluator 同步异常与异步 false/null 统一走 fallback/retain；callback delivery guard 防止重复消费。native fallback anchor 改为在实际恢复成功后清理；移除多余类级右花括号。
- 实际调用链：`SourceChapterActivity.onLegacyReaderPageFinished` → `BadcatWebViewPurificationAdapter.onPageFinished` page-ready callback → `restoreLegacyReaderPageFinished` → `LegacyReaderPageFinishedRestoreAdapter.consume` → `LegacyReaderDomViewportAdapter.restoreParagraphViewport` → `LegacyReaderWebViewHost.ScopedWebViewJavascriptExecutor`；失败分支经 pixel fallback 或 fenced viewport requeue 返回待恢复状态。
- 回归源码：扩展 `LegacyReaderPageFinishedRestoreAdapterTest`，覆盖同文档重试、stale chapter/document 拒绝重试及不覆盖更新 viewport；扩展 `SourceChapterReadAloudHostContractTest`，锁定 Activity 异常恢复接线和成员方法仍处于 Activity 类作用域。
- 固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a` 的 `ReadBookActivity.onPause()` 先调用 `ReadView.updateScrollReadPosition()` 再 `ReadBook.saveRead()`；`ReadView.updateScrollReadPosition()` 仅在 view 可见、布局有效、当前章节对象匹配时采集可见行位置。此任务不改变上游 Bookmark/chapterPos、Canvas 位置或朗读状态语义。
- 安全边界：不改变历史 preference keys、Legado Bookmark 模型、WebView fallback 触发条件、AdBlock/AdMark 规则语义或 JS lease ownership；不删除旧阅读器主体/WebView fallback。
- 验证：完成 GitHub 当前 main、固定上游源码和回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：683。
