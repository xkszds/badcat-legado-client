# 第二类专属编号 808｜移除旧 WebView 阅读进度计算器

- 日期：2026-12-28；基于 main `bcc4e315d6227ac6fb50aade1463d2e1ea572b3b`；承接任务807；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 清理范围

- 任务806关闭正文 WebView 创建/加载入口、任务807删除 DOM 朗读适配器后，`SourceChapterActivity.updateReaderProgress()` 仍保留旧 WebView 分支：从 `body.scrollY/contentHeight/scale/height` 计算像素进度、页数和电量显示。正文 WebView 已不再创建，该分支不可达。
- 删除该旧 DOM progress 分支，保留 Canvas 当前页、原文 source UTF-16 长度、sourceLayoutMap、page offset table 计算百分比与页数的逻辑；不改动 Canvas SeekBar 的 source→layout 映射、章节进度持久化、云端进度同步。
- 删除只被上述旧 DOM 分支使用的 `ReaderProgressMetrics.kt`、`ReaderProgressMetricsTest.kt` 和 Activity 中不再使用的电量采样时间戳字段。扩展 `nativeProgressAndPositionPersistenceDoNotRequireLegacyViews` contract，明确进度计算不再读取 WebView。

## 数据与边界

- 不清空、不重写历史 SharedPreferences 的旧 scrollY/viewport key；不改变现有 native UTF-16 position key、native page key、Legado chapter progress 或书签记录。
- 本任务没有删除 `saveCurrentScrollPosition()` 中剩余的 legacy WebView scroll 保存/DOM viewport capture，也没有删除 DOM bookmark restore、旧像素进度迁移、WebView host、page-finished/净化回调、HTML builder。它们仍有调用点和专属回归契约，需继续按真实依赖链拆除，不能把本任务视为旧阅读器物理删除完成。
- 不删除 `ReaderCssDocument` 的 CSS parser/projection 能力；不触碰其它用途的 WebView 或 AdBlock/AdMark 规则引擎。

## 静态复核与验证边界

- 静态源码复核确认 `updateReaderProgress()` 不再引用 `body` 或 `ReaderProgressMetrics`，保留 Canvas source-layout/page progress。回归源码已更新。
- Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK 均 NOT RUN。未修改 workflow，未启动/取消 CI，未访问服务器，未修改原始 APK/原始本地数据。
- 下一条第二类专属编号：809。
