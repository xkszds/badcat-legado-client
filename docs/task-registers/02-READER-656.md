# 第二类专属编号 656｜将单层 CSS text-shadow 接入原生 Canvas 阅读器

- 日期：2026-12-26；基线 main：`eca4ac5eeb43881da019c243ab0152b450a4c75d`；承接任务 655。
- 缺口：`ReaderCssDocument.allowedProperties` 已允许用户 CSS 使用 `text-shadow`，WebView 文档可渲染，但 `renderNativeRules` 不接受该属性，因此含单层文字阴影的 CSS profile 会整页转入 WebView fallback；HTML Spanned parser、measured column 和 Canvas painter 也没有 text-shadow 数据通路。
- 修复：native CSS gate 与 Spanned parser 同步支持一个有界阴影：2 个偏移长度、可选非负 blur、可选颜色/currentColor；允许 `none` 清除祖先继承阴影。支持 px/pt 与 unitless zero，限制数值范围；多重阴影、calc/var、非法颜色/长度仍 fail-closed，继续使用原 WebView fallback。
- 实际调用链：CSS profile / inline style / stylesheet → ReaderCssDocument.renderNativeRules → normalizeHtmlCss / parseCssSpanSpec → CssTextShadowSpan → LegadoPageCssTextShadow → LegadoPageHtmlLayoutProducer measured column → LegadoPageReaderView TextPaint.setShadowLayer → Canvas。
- 状态与坐标：shadow marker 是非度量 CharacterStyle；不改变 StaticLayout glyph metrics、章节 UTF-16/sourceLayoutMap、图片/链接坐标或点击范围。Canvas 只在有阴影的 HTML column 使用独立 TextPaint 副本，currentColor 在最终文字颜色确定后解析，避免污染共享 Paint。
- 继承语义：measured column 选择最内层 shadow marker；显式 `text-shadow:none` 保留 reset marker 并覆盖父元素阴影；未声明属性继续继承父元素 marker。
- 回归源码：ReaderCssDocumentTest 覆盖 native gate 有效/非法值；LegadoPageHtmlSpannedParserTest 覆盖 rgba/currentColor、px/pt、none 覆盖继承、多重阴影拒绝和 source map；LegadoPageHtmlLayoutProducerTest 覆盖 measured column 与源偏移；ReaderPageViewContractTest 锁定实际 Canvas setShadowLayer 接线。
- 验证：源码静态审查；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：657。
