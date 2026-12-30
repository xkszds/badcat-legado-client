# 第二类专属编号 816｜删除旧 DOM-only 书签恢复与保存分支

- 日期：2026-12-28；基于 main `c2d07a95852ca3917c21ad888dc2fa137212f1de`；承接任务815。
- 用户已接受历史 DOM-only 书签/像素位置无法在 Canvas 阅读器中恢复。任务815已删除 page-finished bookmark/viewport restore；本任务继续清理仍可能把旧 DOM 书签转成 UTF-16 位置、排队等待 WebView、或调用旧 DOM viewport restore 的路径。
- 修改：
  1. `saveChapterBookmark` 只允许在 native page layout ready 时创建可恢复书签；保存 source UTF-16/native page/Canvas viewport anchor，不再把 ScrollView scrollY 或 WebView DOM viewport capture 当作新书签。
  2. `jumpToChapterBookmark` 只读取 renderer-neutral `_position_utf16` 与 `_native_page`；不再从旧 `_viewport_item` paragraph identity 推导 source position。旧 DOM-only 记录立即显示“当前原生阅读器无法恢复位置”，不创建 pending request。
  3. `applyPendingReaderBookmarkIfReady` 继续处理 Canvas source/page anchor；无可用 native anchor 时清 pending 并明确提示。
  4. 删除 `restorePendingReaderBookmarkInWebViewIfReady`、`restoreLegacyBookmarkInWebView`、bookmark restore generation 和 fallback scroll/paragraph fields。
  5. 从 `LegacyReaderDomAnchorState` 删除 pendingBookmark DOM fields 与 clear method；保留 Canvas highlight、native fallback viewport 与当前 viewport state。
  6. 不清除数据库/SharedPreferences 中既有旧书签记录或键值；只是停止恢复旧 DOM-only anchor。
- 回归源码：更新 `LegacyReaderDomAnchorStateTest` 与 `SourceChapterReadAloudHostContractTest`，锁定新书签 native-only、旧 DOM-only bookmark 明确失败且不残留 WebView restore request。
- 验证：Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：817。
