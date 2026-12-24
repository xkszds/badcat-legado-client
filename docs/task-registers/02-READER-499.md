# 第二类专属编号 499｜无障碍翻页先解绑朗读跟随再触发同步进度回调

- 日期：2026-12-24；基线 main `e1a60df2dbe7648cfeb5137aed7b44e739058504`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器真实功能迁移，再建设可扩展多阅读器平台，最后开发各阅读器 UI。本任务只修复原版阅读器 Canvas 无障碍导航与朗读状态的时序一致性，不提前建设平台，不删除 WebView fallback。
- 根因：Task498 将 `onUserPageNavigation` 放在 `nextPage()/previousPage()` 返回之后。实际 Activity 的 `onPageChanged` 回调会同步更新阅读进度、调用 `ReadAloudReaderHostRegistry.updateProgress()` 并刷新 `readAloudSession` 快照；Canvas 在 `noAnimScrollPage` 和无动画页切换路径中可在翻页方法返回前同步派发该回调。因此无障碍翻页可能先以仍处于 TTS follow 的状态提交新位置，再解绑跟随，产生状态顺序竞争。
- 修复：无障碍翻页先调用 `canNavigateAccessibility(forward)` 做完整预检；预检通过后先执行既有 `onUserPageNavigation`（进入 user-scroll 状态、解绑 TTS follow、清理朗读高亮），再调用 `nextPage()/previousPage()`。预检与实际导航共用章节/页数据、翻页动画、滚动忙碌状态、viewport 和可见页有效性条件；边界、未测量、动画/拖动进行中仍不会提前解绑。无障碍节点也不再在翻页忙碌期间暴露可执行动作。
- 调用链：TalkBack root ACTION_SCROLL → helper → readiness preflight → Activity user-navigation callback / detach TTS follow → Canvas next/previous → synchronous onPageChanged → progress registry/session snapshot。保证状态解绑先于同步进度回调。
- 回归源码：更新 `accessibilityPageNavigationDetachesReadAloudFollowBeforeSynchronousPageChangeCallbacks`，锁定预检 → detach → next/previous 的顺序，并检查预检覆盖章节页数据、忙碌状态与连续滚动视口/可见页条件。仅增加源码契约，未执行测试。
- 上游对照：固定上游 `PageView.kt` 保持页面内容与分页展示职责；此时序问题来自 Badcat Canvas host 的 Android accessibility action 与 Activity 同步回调接线，不改变 Legado 的页模型、页码语义或上游分页算法。
- 验证边界：完成 Activity → reader callback → page navigation 的静态调用链与固定上游源码复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据、未修改总完成清单验证记录。WebView fallback 保留。下一条第二类专属编号 500。
