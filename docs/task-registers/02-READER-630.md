# 第二类专属编号 630｜将书签、视口、迁移和高亮锚点清理收口到状态 owner

- 日期：2026-12-26；基线 main：`d90d4144f3a4bd7554d798e23e210c2f48a9813d`；承接任务 629；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：task626 将 pending DOM anchor 字段迁入 LegacyReaderDomAnchorState，但 Activity 仍逐字段重置 bookmark/viewport/legacy-scroll migration/highlight 状态；清理职责分散，容易遗漏成组字段或误清其他 owner 的状态。
- 修复：状态 owner 新增 `clearPendingBookmarkRequest`、`clearPendingViewport(clearScrollY)`、`clearPendingLegacyScrollMigration`、`clearPendingHighlightPosition`。SourceBookActivity 的 page-finished、书签恢复、章节切换、Canvas hand-off、native page layout 和高亮定位路径改为调用组清理方法。
- 所有权语义：`clearPendingViewport()` 默认只清 viewport item/offset，不清 scrollY；只有原本同时清理 scrollY 的 Activity 路径显式传 `clearScrollY = true`。`clearPendingNativeFallbackViewport(expectedAnchor)` 继续按 expectedAnchor + itemId + offsetPx 精确清理，不得删除较新的同段落视口快照。
- 上游边界：固定上游 ReadBookActivity 在 pause/save 时持久化章节位置；这里管理的是 Badcat WebView/Canvas hand-off 的瞬态 DOM fallback anchors，不替代 Room Book progress，也不修改上游 Bookmark chapterPos 契约。
- 回归源码：LegacyReaderDomAnchorStateTest 覆盖 bookmark/viewport/migration/highlight 各组独立清理、scrollY 默认保留、显式清理 scrollY、旧 fallback 不误删新 viewport；SourceChapterReadAloudHostContractTest 锁定 Activity 真实调用清理方法。
- 状态：生产调用链与回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：631。
