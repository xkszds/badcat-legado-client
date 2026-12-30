# 第二类专属编号 461｜旧 scrollY 书签恢复后回写稳定 Canvas 锚点

- 日期：2026-12-24；基线 main `15facf06d9b4f74132ea9ac631bb981d23b7d39b`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 真实缺口：任务 432/433 已让 WebView fallback 的新书签保存稳定 paragraph ID/viewport offset，也让旧 scrollY 恢复后保存章节级视口；但旧书签恢复调用 `saveCurrentScrollPosition()` 只写章节滚动 key。原书签自己的 `chapter_bookmark_*_viewport_item/offset` 没有被回写，因此该书签每次跳转仍依赖旧 DOM/scrollY，无法完成一次性 Canvas 锚点迁移。
- 修复：从 `jumpToChapterBookmark()` 将原书签 key 传入 `restoreLegacyBookmarkInWebView()`。旧书签缺少 paragraph ID 时，无论 WebView 已就绪还是需等待 `onPageFinished`，恢复 scrollY 后都通过现有 `persistReaderViewport(bookmarkKey, chapterUrl, documentVersion)` 采集并写回原书签的稳定 paragraph ID 与 viewport offset；章节级阅读位置仍照常保存。
- 生命周期与身份：延迟恢复额外保留 bookmark key、chapter URL、documentVersion；`onPageFinished` 只有三者仍属于当前章节/文档时才消费 pending scrollY 和回写书签，避免快速切章后把旧书签位置写入新章节。每次新恢复会覆盖/清除先前 pending bookmark 状态；原有 URL/document fence、WebView 按需创建及 fallback 行为不变。
- 回归源码：扩展 `SourceChapterReadAloudHostContractTest.webViewBookmarksPersistStableAnchorsAndLegacyScrollIsNotTreatedAsNativePage`，锁定书签 key 从跳转到恢复的传递、旧书签同步/延迟恢复均回写锚点，以及延迟回调的章节 URL/documentVersion 门禁。
- 上游边界：固定上游 `TextChapterLayout.kt` 以 TextChapter 测量章节并生成带 UTF-16 chapterPosition 的 TextPage；本修复只把 Badcat 旧书签恢复后的 renderer-neutral UTF-16 段落锚点持久化到原书签，不修改上游分页、测量或 page-position 契约。
- 迁移边界：完成的是旧 scrollY 书签的渐进式数据迁移，不代表 DOM 书签恢复已完全退役；新锚点仍由兼容 WebView DOM 在首次迁移时采集，后续 Canvas 可通过现有 sourceLayoutMap 映射恢复。旧 WebView fallback 必须保留。
- 状态：生产代码、源码契约和第二类索引/quick-start/418 退役审计已同步；仅静态逐行审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、原始 APK/数据；未访问服务器。下一条第二类专属编号 462。
