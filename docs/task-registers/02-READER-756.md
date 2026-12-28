# 第二类专属编号 756｜宿主销毁时取消待确认高亮双击并清空按下时刻

- 日期：2026-12-28；基线 main：`c6bccda0fae1b8d9d7fa403375cde3f3d863867b`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 755。
- 根因：本地 `LegadoPageHighlightTapPolicy` 保存第一次双击的 target/time/coordinates，只有第二次 tap、切章/清章、长按或显式取消才清空；永久 host destroy 未调用 cancel。另 `downAt` 是 `canStartReplacePreviewGesture()` 的第一触点有效标记，host destroy 后不清零会留下过期触摸资格。
- 上游依据：固定 `ReadView.onDestroy()` 调用 `cancelTouchGestures()`；`cancelTouchGestures → cancelNonPdfGestures → curPage.cancelHighlightTap()` 清理待确认高亮 tap。本地 Canvas 对应 owner 是 `highlightTapPolicy`，需在 `onReaderHostDestroyed()` 主动 cancel。downAt reset 是本地双指预览 gate 的生命周期清理。
- 修复：在 host destroy 释放 Magnifier 后增加 `highlightTapPolicy.cancel()`，并设置 `downAt = 0L`。普通 detach/reattach 不调用永久销毁清理，保留既有复用语义。
- 生产调用链：`SourceChapterActivity.onDestroy → pageReaderView.onReaderHostDestroyed → highlightTapPolicy.cancel / downAt reset`；后续重新挂载时必须从新的 ACTION_DOWN 重新建立 downAt。
- 回归：扩展 `nativeSelectionHandleDragShowsAndDismissesPinnedMagnifier` contract，断言 host destroy 同时取消待确认高亮 tap 并清空 downAt；policy 自身已有 `explicitCancellationPreventsAStaleSecondTapFromOpening` JVM 回归。
- 验证边界：仅静态源码审查，未运行 Gradle/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。下一条第二类专属编号 757。
