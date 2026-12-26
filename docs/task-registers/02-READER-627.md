# 第二类专属编号 627｜清理旧 fallback 锚点时保留同段落的新视口位置

- 日期：2026-12-26；基线 main：`0b5c8d75c97d65c9d7928c6ca6e320627af91701`；承接任务 626；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`LegacyReaderDomAnchorState.clearPendingNativeFallbackViewport()` 只比较旧 fallback 快照的 paragraph `itemId`。如果同一段落在 fallback 清理前已产生更新的 viewport offset，旧快照清理会误删新位置；之前测试只覆盖不同段落 ID，漏掉同段落滚动的竞态。
- 修复：清理旧 fallback viewport 时同时比较 `itemId` 与 `offsetPx`，仅当当前 pending viewport 与旧 fallback 快照完全一致时才清除；始终清除旧 fallback 自身的身份/正文快照字段。新位置即使仍在同一段落，也不会被旧状态误删。
- 实际调用链：Canvas/WebView hand-off 保存 `pendingNativeFallbackViewportAnchor` → 用户滚动/`persistReaderViewport` 更新当前 `pendingViewportItemId`/`pendingViewportOffsetPx` → 旧 fallback 无效/被书签覆盖时调用 `clearPendingNativeFallbackViewport`。修复保证清理旧 owner 不会覆盖更新后的滚动快照。
- 上游边界：固定上游 `ReadView.kt` 的可见阅读位置以章节正文 `chapterPosition` 为核心，`Bookmark.kt` 持久化非负 `chapterPos`；WebView paragraph+pixel viewport 是 Badcat 私有兼容元数据。该修复只保护本地瞬态快照所有权，不修改 Legado Bookmark 契约、持久化 key 或阅读位置格式。
- 回归源码：扩展 `LegacyReaderDomAnchorStateTest`，覆盖完全相同快照应清除、同 paragraph 但新 offset 应保留、不同 paragraph 应保留。
- 状态：生产 state owner 与单元回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：628。
