# 第二类专属编号 482｜连续滚动同一阅读锚点时仍刷新 TalkBack 虚拟节点

- 日期：2026-12-24；基线 main `1671e413ca2aa4b0e1301a5190898ae55f5d1492`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完整迁移旧 Badcat 阅读器，再建设多阅读器平台，最后开发 UI；本任务仍属于 Canvas/TalkBack 无障碍迁移，不建设平台空壳，不删除 WebView fallback。
- 根因：`dispatchPageChanged()` 以 `pageIndex + currentChapterPositionUtf16` 去重并在相同锚点时直接 return。连续滚动时，视口可以在首个可见 measured line 未变化的情况下继续移动；后续链接/图片/按钮离开或进入 viewport、链接可见标签变化时，旧逻辑既不重新检查焦点目标，也不发送虚拟树变更/滚动事件。TalkBack 因而可能保留已不可见的虚拟焦点或过期节点文本/边界。
- 修复：将阅读进度回调与无障碍维护拆开。只有章节页码/UTF-16 锚点变化时才调用 `onPageChanged`；每次滚动通知仍重新枚举当前虚拟目标、清除已离开 viewport 的焦点，并比较稳定的 `(virtualId, label)` 快照，目标集合/标签变化时发送 `TYPE_WINDOW_CONTENT_CHANGED`。连续滚动 offset 发生实际变化时发送 `TYPE_VIEW_SCROLLED`，让 provider 在 TalkBack 查询时返回最新节点边界。换章/清章重置快照和 offset 基线，避免跨章节比较。
- 上游依据：固定上游 `TextChapterLayout.kt` 在 `onPageCompleted()` 中先执行 `upLinesPosition()` / `upRenderHeight()`，再将完成页加入章节页集合并通知消费者；`TextPage.chapterPosition` 是页首 UTF-16 位置。连续滚动 viewport 几何独立于该章节阅读锚点，因此不能用锚点去重来跳过可见节点维护。本任务不改变上游分页/UTF-16 契约。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定无障碍目标枚举不受阅读锚点去重短路、离屏焦点清除、目标/标签快照、滚动 offset 事件和章节生命周期重置。静态核对目标状态流及 provider 读取路径。
- 状态：生产代码与 reader contract、第二类索引、quick-start 和任务登记同步；仅静态源码/上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未修改 workflow、未访问服务器、未操作原始 APK/原始数据、未改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 483。
