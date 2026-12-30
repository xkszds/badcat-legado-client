# 第二类专属编号 484｜TalkBack 滚动事件提供真实视口范围元数据

- 日期：2026-12-24；基线 main `ba609fa77609481530ccf69f2b5495f0d8faa641`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：继续先完成旧 Badcat 阅读器迁移，再建设多阅读器平台，最后做 UI；本任务属于第二类 Canvas 无障碍行为迁移，不建设平台空壳，不删除 WebView fallback。
- 根因：Task482/483 已在滚动、resize 后发送 `TYPE_VIEW_SCROLLED`，但生产 View 没有覆盖 `onInitializeAccessibilityEvent()`。因此该事件只携带类型/source 等基础信息，没有填充当前页范围、itemCount、scrollY/maxScrollY 等位置元数据。TalkBack/辅助服务无法从事件本身获知视口的真实滚动位置和范围；仅在节点查询时提供 RangeInfo 不能代替滚动事件元数据。
- 修复：为 `TYPE_VIEW_SCROLLED` 填充阅读器 className、scrollable、itemCount、fromIndex/toIndex、scrollX/Y 与 maxScrollX/Y。连续滚动模式使用真实 `scrollOffsetPx` 与章节总高度减 viewport 的最大 offset；离散翻页模式使用当前 pageIndex 和 `pageCount - 1` 作为逻辑纵向位置/范围；空章节安全归零。非滚动类事件不改变默认初始化行为。
- 上游依据：固定上游 `TextPage.chapterPosition` 仍是章节 UTF-16 页首位置，`TextPage` 页面模型不提供 Android View 滚动事件元数据；该元数据应由本地 View 根据其实际滚动模式和 viewport 几何生成，不改上游分页与正文位置契约。
- 回归源码：新增 reader contract 锁定连续滚动真实 offset/max offset、离散页索引范围、itemCount 和 from/to index，以及事件类型门禁。
- 状态：生产代码、reader contract、第二类索引、quick-start 和任务登记同步；仅静态源码/固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未修改 workflow、未访问服务器、未操作原始 APK/原始数据、未改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 485。
