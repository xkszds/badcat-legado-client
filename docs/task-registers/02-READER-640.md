# 第二类专属编号 640｜修复原生 CSS 装饰线逐字绘制导致的线型断裂

- 日期：2026-12-26
- 基线 main：`9d1ad53c5aed9ac281d3dbd8e896c8ca674abf7c`
- 固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`
- 承接任务：639
- 归属：第二类（原生阅读器 Canvas / HTML CSS 绘制）

## 问题与根因

HTML parser/producer 为保持逐字 UTF-16 坐标与命中测试，将 Spanned 文本拆成逐 code point 的 `LegadoPageHtmlColumn`。原 Canvas painter 又在每个列内单独调用装饰线绘制：solid 视觉上不明显，但 dotted/dashed 的 DashPathEffect 和 wavy 的 Path 起始相位会在每个字符处重置，造成点线/虚线按字重复，波浪线在字间反相或断开。CSS 装饰线应沿连续文字 run 绘制，而不是每个 glyph 独立重启 pattern。

## 实现

- 新增 `LegadoPageCssDecorationRuns`，将相邻且 paint 元数据一致的 segment 合并为连续 run。
- 合并条件包括：几何边缘相接、源顺序的 LTR/RTL 方向保持一致、颜色/线型/粗细一致、underline/strike-through/overline 各自基线一致。
- 任意空隙、方向切换、装饰线种类变化或绘制属性变化均切断 run；不跨图片/按钮等非文本列。
- `LegadoPageReaderView` 保持逐列文本绘制与原有点击/选区/朗读命中逻辑，只把装饰线收集为 segments，并在当前测量行的文本列完成后合并绘制。
- 连续 run 的 dotted/dashed pattern 与 wavy Path 只初始化一次，保留既有 double/solid/dotted/dashed/wavy Canvas 绘制算法和最终文字颜色/字体度量。

## 生产调用链

`LegadoPageHtmlSpannedParser` decoration markers
→ `LegadoPageHtmlLayoutProducer` measured UTF-16 columns
→ `LegadoPageReaderView` 收集实际 paint color、stroke width 与各线基线
→ `LegadoPageCssDecorationRuns.merge`
→ `drawCssDecorationLine`
→ Canvas。

## 上游对照与边界

固定上游 `TextChapterLayout.kt@330e606c` 将 HTML 内容整体解析为 Spanned，再使用 StaticLayout 测量行；Badcat 的 Canvas 装饰线是本地扩展。本任务修复本地 renderer 从 glyph 粒度误用 pattern 的问题，不修改上游正文分块、StaticLayout、分页、UTF-16 source map、图片/链接坐标或阅读状态。旧阅读器主体和 WebView fallback 保留。

## 回归源码

- `LegadoPageCssDecorationRunsTest`：LTR/RTL 连续段合并；空隙、线型、颜色、基线和装饰种类变化切断 run。
- `LegadoPageReaderViewContractTest`：锁定 ReaderView 在真实逐行 Canvas 绘制链路中调用 run merge，并沿用既有 decoration painter。

## 验证与授权边界

本轮只进行代码与文档修改及源码级核对；未运行 Gradle/Kotlin 编译、JVM JUnit、Android instrumentation、API 28/35、第一层 CI、第二层八大类验收或 APK 构建。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。

- 下一条第二类专属编号：641。
