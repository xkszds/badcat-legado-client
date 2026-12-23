# 第二类专属编号 417｜原生滚动视图尺寸变化保留 UTF-16 视口锚点

- 日期：2026-12-24；基于 main `65a9e6ea4d1789ec76f600e60bc2527fa5e12054`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 412–416。
- 根因：`LegadoPageReaderView.onSizeChanged()` 在宽/高变化时（旋转、分屏、窗口尺寸调整）把连续滚动模式的 `scrollOffsetPx` 直接重置为 `pageOffset(pageIndex)`。这会丢弃当前页内部的实际滚动偏移。Activity 在 `pageReaderView.addOnLayoutChangeListener` 中将 `scheduleNativePageLayout()` post 到后续主线程任务；其中 `preserveReaderPositionForRerender()` 之后才调用 `nativeParagraphViewportSnapshot()`，因此 415/416 的 UTF-16 行锚点和 viewport pixel offset 已经基于被重置的位置采集，重排版/回退/书签会保存错误位置。
- 修复：新增 `LegadoPageScrollGeometry.preserveOffsetForViewportResize()`，保留旧绝对滚动偏移，仅当新 viewport 使其超过章节合法最大滚动量时 clamp 到章节边界。ReaderView 尺寸变化时使用该函数，并通过 `updatePageIndexFromScroll(notifyHost=false)` 按新 viewport 重算页索引，不再吸附页首。这样 Activity 后续保存的 first-visible line + viewport offset 仍指向尺寸变化前的阅读位置。
- 回归：新增几何用例覆盖宽度/高度变化后页内偏移保留、viewport 变高导致章节末端 max offset 缩小时 clamp、viewport 变矮时原位置不变；扩展 ReaderView 调用链契约，确保 onSizeChanged 使用保留偏移并重算页索引，且不再调用 pageOffset(pageIndex) 重置。
- 上游对照：固定上游 `PageView.contentViewTop` / `TextLine.lineTop` 定义页面正文坐标；本地滚动栈使用实测页高与绝对 scroll offset。该修复只改变视口尺寸变化时的本地滚动状态保留，不改变 pinned 页测量或翻页规则。
- 状态：生产调用链与回归源码已修改并静态审查；**NOT RUN**：未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK。提交使用 `[skip ci]`，不触发自动验证；旧 WebView fallback 保留，第二层八大类验收未启动。
