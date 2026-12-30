# 第二类专属编号 749｜将多重 CSS text-shadow 从 WebView fallback 迁入原生 Canvas

- 日期：2026-12-28；基线 main：`6dae6838c42b2cfc4b15b351ae2d8ae3bbac23f9`；承接任务 748；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：任务656只支持单层 text-shadow，多层逗号列表在 native CSS gate 和 Spanned parser 中被拒绝，整页转入 WebView fallback；Canvas 的单次 Paint.setShadowLayer 也无法表达 CSS 阴影列表。
- 修复：native gate 与 parser 均按括号/引号深度拆分顶层逗号，最多接受 4 层；每层独立校验偏移、blur、颜色/currentColor 与数值边界，任何非法层仍 fail-closed。CSS none 继续作为显式空列表 marker 覆盖继承。
- 实际调用链：CSS profile / inline style / stylesheet → ReaderCssDocument native projection → parseCssSpanSpec → 非度量 CssTextShadowSpan → measured LegadoPageHtmlColumn.textShadows → ReaderView → LegadoPageHighlightRenderer。渲染器在基线位移变换内按 CSS 列表逆序用独立 Paint 副本绘制各层，再执行原文字绘制；HighlightStyle 自身阴影仍由最终 paint 保留，与 CSS 阴影共存。currentColor 按列的基础 CSS 文字色解析。
- 坐标与布局：阴影 marker 不参与 StaticLayout 度量；Canvas 阴影绘制位于 column baselineShift 变换内，不改变 UTF-16 source map、章节位置、分页、链接命中或图片坐标。单层兼容 getter 保留，已有单层使用点不需要迁移。
- 回归源码：更新 ReaderCssDocumentTest、LegadoPageHtmlSpannedParserTest、LegadoPageHtmlLayoutProducerTest 与 ReaderPageView contract，覆盖多层合法/非法列表、rgb/rgba 函数逗号、层顺序、颜色和 source map。
- 状态：仅源码与契约静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类/构建/APK；未修改 workflow，未访问服务器，未触碰原始 APK/数据。旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：750。
