# 第二类专属编号 485｜统一连续滚动边界与 TalkBack 可见页范围

- 日期：2026-12-24；基线 main `06b6f7606f15861e727b659d50c5dec965cb65e8`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器真实功能迁移，再建设多阅读器平台，最后做各阅读器 UI；本任务继续第二类 Canvas 正文滚动/无障碍迁移，不建平台空壳，不删除 WebView fallback。
- 根因一（滚动边界）：`LegadoPageScrollGeometry.maxOffset()` 在最后一页短于 viewport 时返回“最后一页起点”，而不是“章节总内容高度 - viewport”。这会允许滚动到正文结束后仍留下空白 viewport；与阅读内容真实底边不符。旧 `canNavigateAccessibility()` 与 Task484 事件元数据又自行用 `sum(pageHeights) - viewport` 计算另一套最大值，导致 fling/clamp、滚动动作、事件范围互相不一致。
- 根因二（可见页范围）：Task484 把连续滚动事件的 `fromIndex/toIndex` 都设置成锚点 `pageIndex`。固定上游页面模型允许不同高度的 TextPage；一个 viewport 可同时与多个 TextPage 相交，AccessibilityEvent 的 from/to 应表达当前可见项目范围，而不是仅报告起始锚点。
- 修复：统一 `maxOffset` 为 `max(contentHeight - viewportHeight, 0)`，短末页不再制造尾部空白；`canNavigateAccessibility`、fling/clamp（经既有 geometry）与滚动事件/节点 RangeInfo 全部消费同一 geometry 最大 offset。新增 `accessibilityVisiblePageRange()`：连续滚动通过 pinned measured page stack 的 `visiblePages()` 给出首/末可见页，离散模式报告当前页。根节点 `isScrollable` 改为实际可否前后导航；连续滚动 RangeInfo 改用像素 offset/max offset，离散模式保留页码范围。
- 上游依据：固定上游 `TextChapterLayout.kt` 为图片/文本测量设置不同的 `TextPage.height`，图片可触发分页、文本行按实际高度增长；固定 `TextPage.height` 是每页实际内容高度，不能假定末页必定填满 viewport。页面坐标/UTF-16 chapterPosition 契约未改变。
- 回归源码：geometry test 新增短末页边界（内容高 1500、viewport 800，最大 offset 必须为 700）；reader contract 锁定可见页 from/to、RangeInfo 与事件/导航统一使用同一 geometry，且无实际滚动能力时不误报 scrollable。
- 状态：生产 geometry/reader、两组回归源码、第二类索引、quick-start 与本任务登记同步；仅静态源码/固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总清单验证结果。WebView fallback 保留。下一条第二类专属编号 486。
