# 第二类专属编号 787｜迁移非零 margin/padding shorthand 到 Canvas

- 日期：2026-12-28；基于 main `063cb01dd81f219c4933263393089266cadbca7e`；承接任务786；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 缺口与边界

- 任务786已接通非零 `margin-right`/`padding-right` longhand 的 StaticLayout trailing indent，但 `margin`/`padding` shorthand 仍只接受零值；常见的 `margin: 4px 8px`、`padding: 2pt 3pt` 仍会导致整章退回 WebView。
- 本任务只开放可精确映射的有界子集：1–4 个非负 `px`/`pt` 值或零值（含 `0%`），每个绝对数值不超过 4096 CSS 单位；非零百分比、负值、非零 unitless、相对单位、函数值及超过四项继续 fail-closed。行内元素即使右侧值为零，只要 shorthand 仍含有左/上/下盒模型几何，也必须 fallback。

## 生产调用链

- `ReaderCssDocument.renderNativeRules` 用 quote/parenthesis-aware tokenization 检查 1–4 项 shorthand；每项必须为有界 px/pt 或零值。
- `LegadoPageHtmlSpannedParser.parseCssSpanSpec` 按 CSS top/right/bottom/left 展开；每次 `margin` 声明重置 margin 四边，每次 `padding` 声明重置 padding 四边，后续 longhand 只覆盖对应边，前置 longhand 会被后续 shorthand 重置。margin 与 padding 的四边独立。
- 展开后的 left/right 分别复用 `LeadingMarginSpan` 与任务786的 `CssRightInsetSpan`/StaticLayout `rightIndents`；top/bottom 复用现有首末行 `LineHeightSpan`。不插入字符，不改变 source/layout UTF-16 map。
- 固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的 `TextChapterLayout.kt` 使用 `StaticLayout.Builder.setIndents(null, HangingLineWidth.rightIndents(...))`；`HangingLineWidth.kt` 明确说明 indent 数组不足时末项会重复。沿用任务786按 UTF-16 上界预留数组的实现，不另造布局算法。
- 垂直 margin/padding 继续采用现有首末行间距模型；不声称浏览器 margin collapsing 等价。仅块级标签进入原生路径。

## 回归源码

- JVM projection：1/2/3/4 项 shorthand、px/pt、零与 0% 接受；非零百分比、负值、非零 unitless、相对单位及五项值拒绝。
- Parser instrumentation：CSS 四边展开、margin/padding 独立 reset、longhand 前后覆盖、right inset 合并与零值 no-op。
- Measured Canvas producer instrumentation：真实行宽收窄/重排、垂直间距、后续未缩进段落不继承前段 right indent、source/layout UTF-16 长度保持。

## 边界与验证

- 仅完成源码、调用链与回归源码静态审查；Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/CI NOT RUN，未构建 APK。
- 不删除旧阅读器主体或 WebView fallback；未访问服务器、未修改原始 APK/原始数据、未修改 workflow。
