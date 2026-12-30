# 第二类专属编号 491｜朗读位置更新也必须取消过期的待恢复滚动目标

- 日期：2026-12-24；基线 main `aaa5265553beb4cacdeee1b7ec38db9903eab03d`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：第二类先完成旧 Badcat 阅读器功能迁移，再建设多阅读器平台，最后开发各模块 UI；本任务继续 Canvas 阅读位置与朗读跟随的真实调用链迁移，不提前建设平台，不删除 WebView fallback。
- 根因：Task490 修复了进入 `scrollToLayoutPosition()` 的新请求取消旧 pending，但朗读跟随有一条更早的调用方门禁：`setReadAloudPosition()` 先通过 `sourceLayoutMap.sourceToLayout()` 映射源文本坐标，再查 `ReadAloudPageOffsetTable.pageIndexForPosition()`；映射失败或页表暂时没有对应页时会提前返回/跳过滚动调用。因此，先前有效的朗读/书签目标已排队时，后到的朗读位置即使不能映射，也不会进入 Task490 的清理点，旧目标仍可能在首次 View 布局时恢复，造成朗读高亮与实际滚动位置倒退。
- 上游对照：固定上游 `TextPage.charSize` / `chapterPosition` 以 UTF-16 坐标表达已测量页范围；`TextChapterLayout.onPageCompleted()` 在更新行位置与渲染高度后才发布页。朗读位置的源坐标到测量页坐标存在独立映射阶段，不能假设每个回调都一定得到有效页索引。
- 修复：`setReadAloudPosition()` 一进入即清除旧 `pendingScrollTarget`，再执行 source→layout 映射和 page-offset lookup。有效新朗读位置继续走原有滚动/离散翻页逻辑；映射失败或页表未覆盖时 fail-closed，绝不让旧的待恢复位置在稍后复活。没有改变有效朗读位置、高亮段落或页面回调行为。
- 调用链：朗读服务位置回调 → `setReadAloudPosition()` 先 supersede 旧 pending → sourceLayoutMap 映射 → pageOffsetTable 查找 → 有效位置才滚动/翻页；任一映射失败都不会保留先前请求。
- 回归源码：新增 reader contract，锁定 pending 清理位于 source-map 失败返回及 page-index 查询之前，防止上层早退绕过 Task490 的统一滚动恢复门禁。
- 状态：生产代码、reader contract、第二类索引、quick-start 与本任务登记同步；完成静态源码和固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总清单验证结果。WebView fallback 保留。下一条第二类专属编号 492。
