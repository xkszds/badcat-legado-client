# 第二类专属编号 628｜为异步 fallback 完成回调增加锚点所有权门禁

- 日期：2026-12-26；基线 main：`7b6802e2926d9c987820c24a0cc9fd3aa1815f0a`；承接任务 627；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务627保护了同段落新 offset，但异步 WebView `evaluateJavascript` 完成回调仍调用无条件 `clearPendingNativeFallbackViewport()`。若旧脚本回调晚于同一 Activity 的新 rerender/Canvas hand-off，旧回调可能清除新 fallback anchor 的身份/正文快照，即使新 anchor 的 offset 已不同。
- 修复：state owner 的清理操作接受可选 expectedAnchor；异步恢复回调和 page-finished 恢复分支传入其发起时捕获的快照，只有当前 fallback anchor 仍等于该快照才允许清理。无参数调用仍用于明确的同步失效/章节切换/Activity 销毁清理；当前 viewport 继续要求 itemId+offsetPx 精确匹配才删除。
- 实际调用链：旧 WebView JS restore → Activity documentVersion/scrollGeneration fence → `clearPendingNativeFallbackViewport(expectedAnchor)` → `LegacyReaderDomAnchorState` owner equality fence。新 hand-off 替换旧快照后，旧异步回调不能清理新状态。
- 回归源码：新增 `staleAsyncFallbackCompletionCannotClearAReplacementAnchor`，模拟旧 JS 回调等待期间同一段落出现新 offset/正文快照，断言旧 expectedAnchor 被拒绝且新 fallback identity 与 viewport 完整保留；保留 task627 对同段落新 offset 的独立回归。
- 上游边界：pinned Legado `ReadView.kt` 的阅读位置以章节 `chapterPosition` 为基础，`Bookmark.kt` 持久化非负 `chapterPos`；DOM viewport/fallback 是 Badcat 私有兼容层。本修复不改变上游书签模型或持久化数据。
- 状态：生产异步调用链和 state-owner 回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：629。
