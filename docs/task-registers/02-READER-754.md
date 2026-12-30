# 第二类专属编号 754｜释放阅读宿主销毁后的选区放大镜资源

- 日期：2026-12-28；基线 main：`bffbb78ee47eb4e78699aca622d3b4e0dd6e27a6`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 753。
- 缺口：任务 753 已在手势终止、View detach 和 host destroy 时 dismiss Magnifier，但永久销毁时仍保留 `selectionMagnifier` 强引用。普通 detach 与 Activity/reader host 永久销毁的生命周期语义不同：前者可能重新挂载并复用 View，后者应释放 View 对平台放大镜对象的缓存引用。
- 修复：新增 `releaseTextMagnifier()`，按 dismiss → `selectionMagnifier = null` 顺序释放；`onReaderHostDestroyed()` 改用释放入口。普通 `onDetachedFromWindow()` 继续只 dismiss，不清空实例，避免可重新挂载的 View 不必要重建。
- 真实调用链：`SourceChapterActivity.onDestroy → pageReaderView.onReaderHostDestroyed → releaseTextMagnifier → dismissTextMagnifier → selectionMagnifier = null`；普通 View detach 仍走 dismiss-only 路径。
- 上游依据：固定 `ReadView.kt@330e606c4d57e08adc056ff8ab7a4132c784da9` 的 `onDestroy()` 调用 `dismissTextMagnifier()`；本地 Canvas 将平台对象惰性缓存于 View，因此在永久 host destroy 时额外清空缓存引用，同时保留 detach 可复用性。
- 回归源码：扩展 `nativeSelectionHandleDragShowsAndDismissesPinnedMagnifier` contract，覆盖 ACTION_DOWN、ACTION_POINTER_DOWN、disabled cleanup、ACTION_UP/CANCEL、View detach、host destroy，以及 release 中先 dismiss 后置空的顺序。
- 验证边界：仅静态源码审查；Gradle/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类均未运行，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。下一条第二类专属编号 755。
