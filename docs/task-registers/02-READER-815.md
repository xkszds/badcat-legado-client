# 第二类专属编号 815｜删除旧 WebView page-finished bookmark/viewport restore 链

- 日期：2026-12-28；基于 main `5c1f25d5eec6c6ee6e5a4fc772a352d1a527f7dc`；承接任务814。
- 用户已明确接受历史 DOM bookmark/viewport restore 能力随正文 WebView renderer/fallback 退役。任务810-812已删除像素进度迁移 producer、adapter 分支和 orphan state；任务814已移除 AdBlock/AdMark WebView injection。当前 page-finished restore 已无合法 renderer owner。
- 修改：
  1. 从 `SourceChapterActivity` 删除 `onLegacyReaderPageFinished` 与 `restoreLegacyReaderPageFinished` 整段旧 DOM bookmark/viewport restore，包括 WebView scrollY、DOM paragraph anchor、旧书签像素 fallback 与 native-fallback viewport 的 page-finished handoff。
  2. 删除 `LegacyReaderPageFinishedRestoreAdapter` 及其专属测试。
  3. `LegacyReaderWebViewHost` 的 page-finished dispatch 暂保留 host API，但 reader Activity 显式传 no-op callback；下一阶段继续删除整个 reader WebView host。
  4. 保留 Canvas fragment navigation：跨章节 link 仍设置 `pendingReaderFragmentChapterUrl/pendingReaderFragmentId`，native layout 发布后由 `applyPendingReaderFragmentIfReady()` 使用 `layout.anchorLayoutPositions` 和 `pageReaderView` 定位。不得删除这些 Canvas 状态。
  5. 保留 Canvas 原生书签/高亮/链接与进度逻辑；旧 DOM-only 书签/viewport anchor 不再恢复，不清除其持久化原值。
- 回归源码：更新 `SourceChapterReadAloudHostContractTest` 与 `BadcatPurificationModelsTest`，删除依赖旧 page-finished restore 的断言，新增 page-finished chain retired 与 Canvas fragment map 保留的 contract。
- 验证：Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：816。
