# 第二类专属编号 641｜阻止 CSS 装饰线跨越零宽未装饰列错误合并

- 日期：2026-12-26
- 基线 main：`eb9e966eb7c26168e515f40a5571745d8660a14d`
- 固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`
- 承接任务：640
- 归属：第二类（原生阅读器 Canvas / HTML CSS 绘制）

## 根因

任务640把有装饰的 HTML 字符列按几何相邻性合并。几何连续本身不足以证明两个装饰列在逻辑文本流中相邻：HTML 测量列允许零宽度（`requireValidColumnRange` 允许 `endPx == startPx`），例如零 advance 的文本/控制字符可能位于两段有装饰字符之间。此时只靠 start/end 坐标会把逻辑上被未装饰列隔开的两段错误合并，装饰线可能跨越不应覆盖的内容。固定上游 `TextChapterLayout.kt@330e606c` 按 Spanned UTF-16 字符序列逐项生成 TextHtmlColumn/ImageColumn/ReplacementSpan 列；列序列本身是比几何相邻更强的逻辑边界证据。

## 修复

- 给 decoration segment 增加 `breakBefore`，表达生产列序列中是否出现了未装饰列。
- ReaderView 在每行遍历全部 measured columns 时，对普通文本列、图片、按钮、review 图标、水平线、未装饰 HTML 列及无效/零粗细装饰列设置 pending barrier。
- 下一段有效 CSS 装饰 segment 消费该 barrier；run builder 先 flush 之前的 run，再处理新 segment。
- 真正连续的 decorated HTML columns 仍可合并；逻辑上有未装饰列即使宽度为零也不会跨越。
- 不改变正文文本绘制、测量、分页、UTF-16 source map、命中区域或现有线型 painter。

## 生产调用链

`LegadoPageHtmlLayoutProducer` 按 Spanned/UTF-16 列顺序生成 typed columns
→ `LegadoPageReaderView` 按完整 line.columns 序列收集 decoration segments 与逻辑 barrier
→ `LegadoPageCssDecorationRuns.merge` 在 `breakBefore` 处 flush
→ Canvas `drawCssDecorationLine`。

## 回归源码

- `LegadoPageCssDecorationRunsTest.logicalUnstyledColumnBreaksRunsEvenWhenItHasNoMeasuredAdvance`：验证几何相接但逻辑上存在零宽未装饰列时必须分段。
- `LegadoPageReaderViewContractTest`：锁定生产 painter 对所有非装饰列设置 barrier，并将 barrier 传入真实 merge 路径。

## 验证边界

本轮不运行 Gradle/Kotlin 编译、JVM JUnit、Android instrumentation、API 28/35、第一层 CI、第二层八大类验收或 APK 构建；不修改 workflow、不访问服务器、不操作原始 APK/原始数据。源码与文档静态审查完成后提交，使用 `[skip ci]`。

- 下一条第二类专属编号：642。
