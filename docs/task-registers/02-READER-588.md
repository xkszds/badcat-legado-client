# 第二类专属编号 588｜选区起点统一映射并接入 Legado 前台朗读会话

- 日期：2026-12-26；基线 main：`60cf40b0e65f9b216e89f6d77500011712169834`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 587。
- 上游依据：pinned `ReadView.aloudStartSelect()` 从当前选择起点进入朗读服务；本地 `ReadAloudPlaybackService.startParagraph(context, sessionId, positionUtf16)` 已有 foreground service/paragraph queue/host session 完整通路，不能另建 TTS service 或从当前页开头播放。
- 根因：任务587 的选区书签已取得 Canvas layout UTF-16 选区起点，但书签保存分支仍以当前页位置为优先，未把 selection offset 映射为原文；同时选区菜单缺少原版“从此处开始朗读”动作，无法按 Legado 当前章节/后续章节 speech queue 播放。
- 修复：抽取 `sourcePositionForSelectionLayout`，统一通过 `LegadoPageReaderProgress.sourcePosition` + `sourceLayoutMap` 映射 selection layout UTF-16 → 原始章节 UTF-16；选区书签优先使用该映射位置，普通书签继续使用当前阅读位置。新增“从此处开始朗读”，将当前章节目录和 snapshot 更新到已有 `ReadAloudReaderSession`，调用 pinned `ReadAloudPlaybackService.startParagraph`，保持 service 的 TTS/HTTP-TTS、章节队列、进度同步与生命周期所有权。
- 真实调用链：Canvas selection → source UTF-16 mapping → (bookmark preferences/BookmarkActivity restore) 或 (ReadAloudReaderSession.updateSnapshot → ReadAloudPlaybackService.startParagraph → existing paragraph speech queue)。
- 回归源码：扩展 `SourceChapterReadAloudHostContractTest` 和 `SourceBookActivityNativeBookmarkContractTest`，锁定 source map 转换、session snapshot 起点、foreground paragraph service 调用和书签同源 offset。
- 边界：不更改 ReadAloudPlaybackService 的 engine/HTTP TTS/media lifecycle，不更改 UTF-16 selection、章节内容、分页/绘制、旧 WebView fallback；“朗读选中文字”继续由 pinned TTS helper 完成，“从此处开始朗读”使用 Legado 阅读朗读会话。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：589。
