# 第二类专属编号 672｜子元素覆盖 font-family 时保留继承的 oblique 字体样式

- 日期：2026-12-27；基线 main：`7cc961ea901e9e111a9b2b87e9df2e17a7dcf2f1`；承接任务671；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：HTML/CSS parser 将每个元素的声明转换为嵌套 Spanned。父元素声明 `font-style: oblique <angle>` 后，子元素只声明新的 `font-family` 时，父级 CssTypefaceSpan 虽保留了视觉 skew，但子级 CssTypefaceSpan 仅从 Typeface.ITALIC 读取继承样式；oblique 角度并不编码在 Typeface.ITALIC 中。子级因此按 normal face 选字体，再继承父级的残余 skew。若父级正好使用 exact-angle @font-face，父级残余 skew 为0，子级便丢失 oblique 字体面语义；若子级家族有独立 oblique face，也无法选中。
- 修复：HTML 规范化遍历维护每个元素的 computed inherited font-style。子元素显式覆盖 font-family、但未覆盖 font-style 且继承值为 oblique 时，将继承的 oblique 角度物化到该子元素自己的 native CSS span；子级 resolver 因此按其新 font-family 选择正确的 oblique @font-face，缺少该面时也按同一角度走 synthetic skew。子级显式声明 normal/italic/oblique 时保持自身级联值，不注入父值；不改变普通继承、字体下载、缓存和 fallback owner。
- 生产调用链：CSS selector/inline cascade → `normalizeHtmlCss` 元素栈与 `computedFontStyle` → 子级 native CSS span → `parseCssSpanSpec` → `CssTypefaceSpan` → `resolveTypefaceMatch` → TextPaint → StaticLayout → ReaderView Canvas。
- 回归源码：新增 Android parser instrumentation，构造父级 exact-angle oblique 字体面、子级新 family 同时提供 normal/oblique 两面，检查子级最终 TextPaint 选择新 family 的 oblique face，而非 normal face；并检查 exact match 不重复施加 skew。
- 上游边界：固定 Legado `TextChapterLayout.kt` 继续以 Spanned/StaticLayout 测量，`TextHtmlColumn.kt` 继续按 TextPaint 绘制；继承属性与 @font-face 选择属于 Badcat CSS bridge，本任务不改上游分页/章节模型。
- 验证：仅完成源码、测试源码和真实调用链静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体和 WebView fallback 保留。
- 下一条第二类专属编号：673。
