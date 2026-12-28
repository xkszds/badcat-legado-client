# 第二类专属编号 813｜解除 Badcat DOM 净化策略对 Canvas 阅读的阻断

- 日期：2026-12-28；基于 main `64e00ee4d5e267d26701638e5de9016885ed86de`；承接任务812。
- 真实问题：`scheduleNativePageLayout()` 先调用 `webViewPurificationAdapter.requiresWebViewForUrl(currentChapterUrl)`，一旦规则策略判定章节 URL 依赖 DOM/WebView，就直接 return，转而等待旧 fallback viewport。正文 WebView renderer 已关闭，这会让该类章节无法进入 Canvas 排版，形成阅读白屏/不可用路径。
- 修改：删除 reader layout 的 `requiresWebViewForUrl` early-return 与 fallback handoff。Canvas 继续执行 CSS 投影、章节输入校验和 native page layout；用户已接受旧 AdBlock/AdMark WebView callback 的功能损失，因此 URL policy 不再把章节挡在 Canvas 之外。保留 `BadcatPurificationCoordinator` / URL policy 本身，避免误删非 reader WebView 消费者。
- 回归源码：将 `nativeReaderKeepsDomPurificationOnTheWebViewFallbackPath` 改为 `nativeReaderDoesNotBlockCanvasOnWebViewPurificationRequirement`，锁定 Canvas layout 不再查询该 gate，同时保留 coordinator URL policy 本身。
- 范围：不删除 page-finished purification injection、WebView host 或其它 reader DOM helpers；这些旧 reader-only callback/host 将在后续任务继续退役。非 reader WebView、规则运行时、CSS 编辑器预览不动。
- 验证：Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：814。
