# 第二类专属编号 755｜永久销毁时回收选区与触摸追踪状态

- 日期：2026-12-28；基线 main：`351bd6ffbeb9d124ac7c8370cffc0291c4fcfdb3`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 754。
- 缺口：任务754释放了永久 host destroy 时缓存的 Magnifier，但仍未清理 native Canvas 的触摸/选区状态。固定上游 `ReadView.onDestroy()` 明确在关闭放大镜外调用触摸取消和 `curPage.cancelSelect()`；本地 `onReaderHostDestroyed()` 当时未清空 START/END handle、选区对象、UTF-16 anchors、长按标志、连续滚动 pointer/dragging 和 VelocityTracker。
- 修复：永久销毁路径在释放 Magnifier 后清空 `selectionLongPressTriggered`、`activeSelectionHandle`、`selectedTextSelection`、两个 UTF-16 selection anchors 与 `scrollDragging`；active pointer 重置为 `MotionEvent.INVALID_POINTER_ID`；VelocityTracker 先 recycle 再置 null。普通 `onDetachedFromWindow()` 不执行永久销毁清理，保留 detach/reattach 的可复用状态。
- 调用链：`SourceChapterActivity.onDestroy → pageReaderView.onReaderHostDestroyed → stopAutoPage/clear pause owners/reset gesture/cancel page turn/remove long-press/release magnifier/clear selection and scroll tracking/recycle VelocityTracker`。
- 上游依据：固定 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的 `ReadView.onDestroy()` 执行 `cancelTouchGestures()`、`dismissTextMagnifier()`、`curPage.cancelSelect()`；本地以 Canvas 实际状态字段完成等价销毁回收，不引入 WebView/旧 renderer 依赖。
- 回归源码：扩展 `nativeSelectionHandleDragShowsAndDismissesPinnedMagnifier` contract，覆盖所有选区字段、scroll drag/pointer 和 VelocityTracker recycle-before-null。
- 验证边界：仅静态源码审查；Gradle/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类均未运行，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。下一条第二类专属编号 756。
