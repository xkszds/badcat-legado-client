# 第二类专属编号 670｜修正 @font-face oblique 0deg 匹配边界

- 日期：2026-12-27；基线 main：`8474a1a79d5804522e6effd23a6b7a8ffac8bbe3`；承接任务669；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务669的方向匹配为 targetAngle==0 单独分支，并将 normal face 排在正向 oblique face 之前。CSS Fonts 4 §5.2 将 0deg 纳入“angle >= 0deg 且 < 11deg”分支；该分支应先检查正向 oblique 候选（从小角度到大角度），再生成 synthetic oblique，随后检查正向 italic、负向 oblique 与负向 italic。旧顺序会在 0deg 请求时错选 normal face，跳过更优的正向 oblique face。
- 修复：0deg 现在先选 exact oblique:0，再按角度升序选正向 oblique face；无正向 face 时才选 normal face 供 TextPaint synthetic skew，之后 italic，最后负向 oblique。CSS weight rank 仍在样式/角度阶段之后。
- 生产调用链：CSS `@font-face font-style:oblique 0deg` → `parseFontFaceRules` → oblique face key → `selectFontFaceKey` → `resolveTypefaceMatch` → `CssTypefaceSpan` → TextPaint/StaticLayout → ReaderView Canvas。未增加辅助空壳，不改变字体请求、缓存和 fallback owner。
- 回归：解析器新增 `oblique 0deg` descriptor；matcher 覆盖正向角度升序、exact zero、正向 face 优先于 synthetic normal、normal 优先 italic、italic 优先负向 oblique，以及负向候选从接近0开始回退。
- 上游对照：固定 Legado `ContentTextView.kt`、`TextHtmlColumn.kt`、`TextChapterLayout.kt`（commit `330e606c4d57e08adc056ff8ab7a4132c784da9`）继续使用 Android Canvas/TextPaint/Spanned/StaticLayout 正文测量与绘制契约；字体匹配属于 Badcat CSS 扩展。规范依据 W3C CSS Fonts Module Level 4 §5.2（2026-12-03 Working Draft）：https://www.w3.org/TR/css-fonts-4/#font-matching-algorithm。仅修复离散单角度 face 的 0deg 边界，不扩展变量字体或范围描述符。
- 验证边界：本轮只更新生产代码、JVM 回归源码与文档；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体和 WebView fallback 保留。
- 下一条第二类专属编号：671。
