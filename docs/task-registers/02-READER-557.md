# 第二类专属编号 557｜迁移下拉切换章节书签手势

- 日期：2026-12-25；基线 main：`40b93beaeca1d3efc48dc0e87394a652173d02b6`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 556。
- 旧阅读器能力：pinned ReadView 在 ACTION_DOWN 时，仅当 AppConfig.pullToToggleBookmark 开启、无选中文本、未运行自动翻页，且非连续滚动或当前连续滚动位置在章节顶部时启用下拉候选；向下垂直拖动超过 touchSlop 后拖动当前页，达到 AppConfig.pullBookmarkDistance（未配置时 6×touchSlop）后在抬起时调用 toggleBookmark；取消/未达阈值时回弹。
- 缺口：Canvas View 无下拉书签手势；Activity 只有保存书签，没有从手势切换/取消当前章节书签的业务入口。
- 修复：新增纯 JVM LegadoPagePullBookmarkGesture，复用 pinned classify/distance/page-offset 规则；Canvas ACTION_DOWN 根据选区、自动翻页和 scroll mode 的 chapter-top 状态建立候选；ACTION_MOVE 只接受向下主导的拖动，取消长按选择并更新画布整体 Y 偏移；ACTION_UP 达阈值才调用 onToggleBookmark，未达阈值回弹；ACTION_CANCEL、章节 submit/clear 和 host destroy 均清除状态/动画。
- Activity 接线：新增 toggleChapterBookmark()，按当前章节唯一身份查找已保存书签；存在则删除主 position、chapter index、native page/source UTF-16/viewport anchor 与 title/book/time 元数据；不存在则复用现有 saveChapterBookmark() 保存当前原文坐标。不会误删其他章节或同 URL 不同 index 的书签。
- 回归源码：新增 LegadoPagePullBookmarkGestureTest 覆盖方向判定、阈值 fallback、位移上限；扩展 Activity/View contract 锁定 AppConfig gate、scroll-top fence、手势 dispatch 与稳定书签删除。
- 迁移收尾复核：每次新触摸 down 都先取消上一次回弹 animator 并归零位移；取消手势的 ACTION_CANCEL 单独清理状态。toggle 删除同时考虑精确 chapter-index key 与只有在 storedIndex/唯一 URL 身份可确认时的 legacy URL key，避免同 URL 多章节时误删其他书签。
- 边界复核：ACTION_POINTER_DOWN 取消 pull-bookmark 候选；书签关联键删除改用显式 lambda；Task555 action11 保持“本书内搜索待迁移”而不误跳全局书源搜索，action13 使用 BaseReadAloudService.isPlay 切换朗读。
- 验证：仅静态源码和 pinned ReadView 手势链审查；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 边界：只迁移 pull-to-toggle-bookmark 手势及当前章节 bookmark toggle；旧阅读器主体/WebView fallback 仍不得删除。下一条第二类专属编号 558。
