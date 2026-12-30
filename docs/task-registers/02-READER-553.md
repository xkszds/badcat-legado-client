# 第二类专属编号 553｜Canvas 进度条按原文坐标精确定位

- 日期：2026-12-25；基线 main：`b0b0ff5defda649f2189da7a74bd938b43efd564`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 552。
- 旧阅读器保留能力迁移：章节进度条是旧阅读器持续提供的直接定位能力。Canvas 已接管进度条，但旧接线只按 `ReadAloudPageOffsetTable.chapterLength/pageStarts` 计算目标页并调用 `showPage()`。当 HTML 替换导致源文本 UTF-16 与测量布局 UTF-16 长度不同，进度百分比的分母也错误使用布局长度；连续滚动模式更只能跳到目标所在测量页的页首，不能恢复进度条对应的正文位置。
- 修复：Canvas 进度百分比优先使用当前 `sourceLayoutMap.sourceLengthUtf16` 作为原文长度；拖动进度条时先按原文长度计算 source UTF-16 目标，再通过 `LegadoPageReaderProgress.layoutPosition()` 映射为标题+正文的 Canvas 布局坐标，调用 `pageReaderView.showLayoutPosition()`。这样连续滚动可定位到目标正文行，离散分页仍由 Canvas 根据布局位置选择对应页。
- 兼容：source map 或布局结果不可用时，保留原有 page-offset table → pageIndex → `showPage()` 回退；旧 WebView fallback 的像素滚动路径不变，不丢弃历史进度兼容。
- 真实调用链：SeekBar `onStopTrackingTouch` → source length / source UTF-16 percent → `LegadoPageReaderProgress.layoutPosition` → `LegadoPageReaderView.showLayoutPosition` → 连续滚动精确恢复或离散页选择；`updateReaderProgress()` 使用相同 source length 计算百分比，保证显示与拖动坐标同源。
- 固定上游：pinned `TextChapterLayout.kt` 发布的 `TextPage.chapterPosition` 是测量布局坐标；Badcat 的 `LegadoPageSourceLayoutMap` 负责 HTML/source 替换前后的原文与布局坐标映射。该修复消费既有上游坐标契约，不改固定上游。
- 回归源码：扩展 `SourceChapterReadAloudHostContractTest.nativeCanvasSeekBarMapsSourceProgressBackToLayoutCoordinates`，锁定 source-length 分母、source→layout 映射、Canvas 精确定位及旧 page-index fallback；既有 `LegadoPageReaderProgressTest` 已覆盖替换 HTML 后的双向坐标映射。
- 验证状态：仅完成生产源码、回归源码、固定上游契约与静态调用链审查；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 边界：仅迁移并校准 Canvas 进度条的原文坐标定位，不代表旧阅读器全部保留能力已迁移，也不代表旧阅读器主体/WebView fallback 可删除。下一条第二类专属编号 554。
