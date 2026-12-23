# 第二类专属编号 421｜延迟初始化路径安全隐藏原生阅读器视图

- 日期：2026-12-24；基于 main `21fb5174e4931c966938d2535d50f1dbb6fd8242`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务420。
- 根因：任务420为 `renderReaderDocument()` 增加“`pageReaderView` 尚未初始化时直接加载 legacy fallback”的分支，但在该分支之前仍无条件执行 `pageReaderView.visibility = View.GONE`。字段是 `lateinit`，因此未初始化路径会先抛 `UninitializedPropertyAccessException`，fallback 分支永远无法到达。
- 修复：隐藏 Canvas View 时增加 `::pageReaderView.isInitialized` 门禁；未初始化时不触碰该字段，继续进入既有 `ensureLegacyReaderDocumentLoaded()` fallback。已初始化路径仍隐藏 Canvas 并按原有方式调度 native layout。
- 上游边界：固定上游 `TextChapterLayout` 是基于章节模型/测量配置的布局任务；本修复只校正 Badcat Activity 的 View 生命周期接线，不修改 Legado 分页测量或模型契约。
- 回归：新增 `lazyReaderViewPathNeverDereferencesUninitializedPageReaderView`，锁定延迟初始化 guard 与该方法中无裸的顶层 `pageReaderView.visibility = View.GONE` 写入。
- 状态：生产代码、源码契约和第二类状态文档已同步；完成 GitHub 静态复核。Gradle/JUnit/Instrumentation/API28/35/CI **NOT RUN**，未构建 APK。无 workflow 修改、无服务器访问、未触碰原始 APK/数据；旧 WebView fallback 继续保留。
