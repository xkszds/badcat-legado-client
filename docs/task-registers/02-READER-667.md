# 第二类专属编号 667｜接通 @font-face oblique 字体面匹配与 Canvas 测量

- 日期：2026-12-26；基线 main：`5ddca0d0182b5c33851e480d422c561635b81e09`；承接任务666；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口根因：普通 CSS `font-style:oblique` 已由任务663接入 TextPaint skew，但 `LegadoPageCssFontResolver.FontFace`、字体缓存 key 与 `selectFontFaceKey` 仅建模 normal/italic。解析 `@font-face` 时拒绝 oblique descriptor，导致可按章节 CSS 预加载的字体整章回退 WebView。
- 修复：字体面模型新增独立 oblique angle；支持默认14deg及单一 [-30deg,30deg] 的 deg 角度 descriptor。key 明确区分 normal/italic/oblique，先按 oblique 角度最近匹配，再按 CSS 字重匹配；CSS oblique span 在选中 oblique face 时使用该 Typeface 且不重复施加 synthetic skew，无匹配 oblique face 时仍沿用普通 CSS oblique 的有界 TextPaint skew 路径。既有 normal/italic matcher 保持原有 API/行为。
- 安全边界：仅支持单角度、deg、[-30,30]；角度范围描述符、多角度、rad/grad、超范围及其它未建模 descriptor 继续 fail-closed 到 WebView。字体下载的书源上下文、URL fallback、请求 generation fence、16 faces/单字体4MiB/总计8MiB/15秒限制及缓存所有权不变。用户自定义 CSS profile 不获得外部字体下载权限。
- 实际调用链：Activity 布局输入解析 → `LegadoPageCssFontResolver.resolve/parseFontFaceRules` → Legado `AnalyzeUrl` 下载与章节级 Typeface map → immutable layout input → `LegadoPageHtmlSpannedParser.normalizeHtmlCss` / `CssTypefaceSpan` → MetricAffectingSpan 更新测量 TextPaint → StaticLayout measured columns → ReaderView Canvas。新增 Android instrumentation 锁定 stylesheet @font-face → 实际 Spanned span → TextPaint Typeface/skew；JVM 回归锁定解析、角度匹配和非法语法拒绝。
- 上游对照：固定 Legado 的章节排版仍以 Android Spanned/TextPaint/StaticLayout 为测量契约；CSS @font-face 下载与 face descriptor 匹配是 Badcat 原生 CSS 扩展，不篡改上游 Book/Chapter 模型或 TextChapterLayout 契约。
- 验证：仅完成源码静态复核；未运行 Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；WebView fallback 和旧阅读器主体继续保留。
- 下一条第二类专属编号：668。

---

