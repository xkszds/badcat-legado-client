# 第二类专属编号 441｜Activity finishing 阶段保留最后一次 DOM 视口持久化

- 日期：2026-12-24；基于 main `24caa988142fd465e7b22ed06444ddedbf8847f7`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 440。
- 复审发现：任务 440 将 `persistReaderViewport()` 的 evaluateJavascript 完成回调也设置为 finishing/destroyed 均退出。Activity 的 onPause 会同步保存旧 scrollY 并发起最后一次 DOM paragraph anchor/offset 采集；若 finishing 标志先于 JS callback，过度门禁会丢弃最后一份锚点快照，降低进程重建后的视口恢复精度。
- 修复：仅对真正 `isDestroyed` 或 WebView 未初始化的回调退出；Activity finishing 但尚未销毁时，允许该回调完成纯 SharedPreferences 持久化。onPageFinished、书签恢复、朗读高亮、fallback 视口恢复和 UI/滚动回调仍保持 finishing/destroyed 门禁。
- 回归：扩展 `legacyWebViewCallbacksCannotTouchViewsAfterActivityDestruction`，断言 viewport callback 先检查 destroyed/body 初始化，而不是 finishing；同时保留其它 WebView/UI callback 的 finishing/destroyed 断言。
- 状态：生产代码、源码契约和第二类文档同步；GitHub 静态复审完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。下一条第二类专属编号 442。

