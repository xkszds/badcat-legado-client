# 第二类专属编号 757｜View detach 时终止跨挂载的瞬态阅读手势

- 日期：2026-12-28；基线 main：`d513f70a7c4cc369e69b7442f9e8f26c29ca07da`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 756。
- 根因：永久销毁已在任务756清理待确认高亮双击与 `downAt`，但普通 `onDetachedFromWindow()` 只关闭 Magnifier、清长按和翻页状态。View 被临时移出窗口后重新挂载时，第一次高亮 tap 的 target/time/坐标、双指替换预览第一触点时间戳，以及下拉书签动画/偏移仍可能残留；跨 detach 的触摸流不可能合法完成。
- 上游对照：固定版本 `ReadView.onDestroy()` → `cancelTouchGestures()` → `cancelNonPdfGestures()`，其中清理 highlight tap、长按与 pull-bookmark gesture。当前本地 detach 需要处理本 View 的瞬态状态，但不能在普通 detach 清空用户文本选区或永久释放可复用 Magnifier 实例。
- 修复：本地 `onDetachedFromWindow()` 在既有 Magnifier dismiss 后，取消 `highlightTapPolicy`、将 `downAt` 归零，并通过 `resetPullBookmarkGesture(animate = false)` 取消动画、清除候选/状态/偏移；保留选区本身、普通 detach 的 Magnifier 引用和既有 image/accessibility 清理行为。重新挂载后的手势必须从新 ACTION_DOWN 建立状态。
- 真实调用链：Android View detach → `LegadoPageReaderView.onDetachedFromWindow()` → pending highlight policy / replace-preview first-touch gate / pull-bookmark animator cleanup；Activity 无需额外入口，重新 attach 继续复用同一 Canvas View。
- 回归：扩展 `SourceChapterReadAloudHostContractTest.nativeSelectionHandleDragShowsAndDismissesPinnedMagnifier`，断言 detach 分支清理双击策略、按下时间与下拉书签动画，并核对取消策略先于时间戳复位。
- 上游差异边界：未照搬 `curPage.closePdfRenderer()`。本地 PDF 页面可能共享静态 renderer/cache，当前任务没有证明该 renderer 由单个 View 独占；在缺少 ownership/ref-count 证据时，单 View detach/host destroy 关闭共享 renderer 会有误伤风险。固定上游 `pageDelegate?.onDestroy()` 在本地由 `cancelPageTurn()`、Scroller force-finish 和 transient gesture cleanup 覆盖；不引入空的 delegate 生命周期层。
- 验证：仅 GitHub 源码静态审查与提交后文件复核；未运行 Gradle/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类，未构建 APK。按项目必读清单，代码提交授权不自动包含验证授权。未访问服务器、未修改原始 APK/原始数据或 workflow；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：758。
