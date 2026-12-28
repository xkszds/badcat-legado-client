# 第二类专属编号 796｜闭合普通正文装饰性图片 alt 的 Canvas 传播与朗读

- 普通 TEXT 正文图片的显式空 alt 与缺失 alt 三态，已在 planner、inline/standalone measured image 与宿主朗读投影补充回归；NOT RUN。下一条第二类专属编号：797。

---

# 第二类专属编号 795｜保留显式空 alt 图片的装饰性无障碍语义

- 显式 `alt=""` 与缺失 alt 分开保留；无 accessibility action 的装饰性图片不进入 TalkBack 虚拟节点/宿主朗读描述；仍可预览或执行书源点击的图片保留通用动作名称。回归源码已补，NOT RUN。下一条第二类专属编号：796。

---

# 第二类专属编号 794｜合并 inline SVG 的 title 与 desc 无障碍描述

- 安全 inline SVG 的 title 与 desc 按名称优先、描述随后合并为 Canvas 图片 alt；复用现有 ImageColumn/TalkBack 节点，不扩展 SVG 白名单。回归源码已补，NOT RUN。下一条第二类专属编号：795。

---

# 第二类专属编号 791｜将安全单注音 HTML ruby 迁入 Canvas

- 安全简单 ruby 的活动 HTML 节点校验、RubySpan 度量、measured HTML column 和 Canvas 注音绘制已接入；复杂结构与 ruby 专属 CSS fail-closed。
- parser instrumentation 与生产链 contract 源码已补，NOT RUN。下一条第二类专属编号：792。

---

# 第二类专属编号 790｜收紧 CSS box shorthand 数值上限与 inline fail-closed

- ReaderCssDocument 与 Spanned parser 对 px/pt box inset 统一使用 4096 CSS 单位上限；inline span 上产生非零几何的 shorthand 与四边 longhand fail-closed；全零 no-op 保留。
- profile→Canvas shorthand 回归源码已补，4097px/pt 与 inline zero-right shorthand 负例已补；NOT RUN。下一条第二类专属编号：791。

---

# 第二类专属编号 787｜迁移非零 margin/padding shorthand 到 Canvas

- 日期：2026-12-28；基于 main `063cb01dd81f219c4933263393089266cadbca7e`；承接任务786；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 生产链：native CSS projection 接受有界 1–4 值非负 px/pt/zero shorthand；Spanned parser 按 CSS top/right/bottom/left 展开，保留 shorthand reset 与 longhand 覆盖的声明顺序；left/right 复用 LeadingMarginSpan/StaticLayout rightIndents，top/bottom 复用首末行高度 span。回归源码已补，NOT RUN；旧 WebView fallback 保留。下一条第二类专属编号：788。

---

# 第二类专属编号 668｜按目标斜角补齐 @font-face oblique 最近字体面的残余倾斜

- 日期：2026-12-27；基线 main：`aff5fcc1be0030935f979251ff56c0f0e48aa13c`；承接任务667；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：任务667已按 oblique 角度最近匹配 @font-face，但当请求角度与选中 face descriptor 不同（例如请求20deg、只有10deg face）时，旧逻辑把 synthetic skew 直接清零，最终只显示10deg face，未达到 CSS 请求角度。仅在角度完全相同时清零才正确。
- 修复：ResolvedTypeface 增加 residual skew；按目标角度与所选 face descriptor 的 shear 系数之差计算剩余 TextPaint.textSkewX。完全匹配时残余为0；最近 face 角度不同时只叠加差值；无 oblique face 时仍走完整 synthetic skew。normal/italic 及字体面选择、下载限制和缓存行为不变。
- 实际调用链：CSS @font-face descriptor → face key/nearest-angle matcher → resolveTypefaceMatch → CssTypefaceSpan.updateMeasureState/updateDrawState → TextPaint.textSkewX → StaticLayout measured columns → ReaderView Canvas。JVM 回归覆盖 exact/positive/negative residual；Android instrumentation 通过内嵌 stylesheet、实际 Spanned spans 与 TextPaint 检查 exact-angle 与 nearest-angle 两条路径。
- 上游边界：固定 Legado 正文布局仍使用 Android Spanned/TextPaint/StaticLayout 契约；本修复只调整 Badcat CSS 字体面与 TextPaint 之间的斜切增量，不改 Book/Chapter/TextChapterLayout 模型。
- 验证：仅静态源码/调用链审查；未运行 Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；旧阅读器主体和 WebView fallback 保留。
- 下一条第二类专属编号：669。

---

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

# 第二类专属编号 666｜修正快速启动文档滞后的阅读器任务状态

- 日期：2026-12-26；基线 main：`2e73307e44d64b9571a55cdb4ab6c82aec1d2934`；承接任务665；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 发现：第二类索引与专属登记簿已将任务665列为最新任务、下一条编号为666，但 `docs/LEGADO-CORE-QUICK-START.md` 仍把任务663列为最新任务，并错误地把下一条编号写成665。快速启动文档因此会把后续执行引向已完成的旧记录，和 main 当前索引/登记簿冲突。
- 修复：将快速启动摘要更新为任务666，并保留任务665的具体 oblique instrumentation 修复说明；同步第二类索引与登记簿的顶部记录，使三处编号、最新状态和下一条编号一致。
- 范围审查：这是必读入口状态同步，不改变生产代码、测试代码、CSS 能力边界或阅读器运行行为。任务665确认的 `@font-face` oblique descriptor 仍走 WebView fallback；旧阅读器主体与 fallback 继续保留。没有把本次文档同步误记为功能迁移或验证通过。
- 验证：静态检查三个必读入口及独立任务记录的编号、链接和下一条编号；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类/APK。文档-only 提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：667。

---

# 第二类专属编号 665｜修复 oblique 原生 CSS 解析的过期回归契约

- 日期：2026-12-26；基线 main：`b15f14bcd6cbe1c800aeb444acaa71bb1782c0df`；承接任务664；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务663已将普通 CSS `font-style:oblique`、默认14deg及有界单一 deg 角度接入 Spanned/Canvas；但 `LegadoPageHtmlSpannedParserTest` 仍保留任务543时期“oblique 必须 fail-closed”的旧断言。该测试与当前生产解析器及任务663/664回归相矛盾，执行对应 Android instrumentation 时会把已支持功能错误判为失败。
- 修复：将旧测试改为覆盖 stylesheet 的 normal/italic/default oblique/10deg oblique，以及 inline -12deg oblique；对每种样式检查实际 `MetricAffectingSpan` 更新后的 TextPaint skew/typeface，而不是只检查解析结果。越界角度、多角度和非 deg 单位仍明确断言 fail-closed。
- 实际调用链：活动 stylesheet/inline CSS → `parseCssSpanSpec()` → `CssTypefaceSpan.updateMeasureState()` → `TextPaint.textSkewX` → measured HTML column → ReaderView Canvas；本任务修复的是这条生产链对应的 instrumentation 契约，不增加辅助空壳或改变生产行为。
- 上游对照：固定 Legado `TextHtmlColumn.kt` 已持有并应用 TextPaint 的斜切属性；Badcat 的 `LegadoPageHtmlColumn`/ReaderView 已在任务663接通对应值。本任务不修改上游模型或字体下载契约。
- 边界：`@font-face` 的 oblique face descriptor 仍不支持并继续 WebView fallback；本任务不把该边界误记为已完成，也不删除 WebView fallback。
- 验证：仅完成源码/测试契约静态复核；未运行 Gradle、Kotlin 编译、JUnit、Android instrumentation、API28/API35、第一层 CI、第二层八大类或 APK 构建。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：666。

---

# 第二类专属编号 664｜收口 oblique 继承回归并复审阅读器当前边界

- 日期：2026-12-26；基线 main：`7968b86ff31da3c766bc104b229848299065471b`；承接任务 663。
- 回归修正：将 `font-style:normal` 测试改为嵌套在 oblique 父元素内部，实际验证子元素清除继承 skew；修正 Kotlin 位运算断言括号，避免断言表达式解析歧义。生产代码不变。
- 必读复核：AGENTS.md、LEGADO-CORE-QUICK-START.md、PROJECT-TASK-CATEGORIES.md、project-completion-checklist.md、02-READER-INDEX.md、任务662/663记录；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的 ContentTextView、TextHtmlColumn、HighlightDraw、TextChapterLayout。确认上游以 Spanned/StaticLayout/Canvas 为正文布局基础；Badcat DOM 注入与 WebView fallback 属兼容层。
- 当前已迁移证据复核：
  - 阅读器手势/键盘滚轮/自动翻页/九宫格动作/进度与本书搜索：任务553–564。
  - 选区、朗读、词典、书签、高亮编辑/备注：任务586–606及后续记录。
  - WebView host 生命周期、AdBlock/AdMark JS lease、URL/document fence、异常和并发回调隔离：任务546–551、631–635；这些能力仍服务于 fallback，不代表 DOM 页面已原生化。
  - HTML 属性/tokenizer、raw-text/template/foreign-content、base URL、图片 alt/资源与预览：任务511–532；未声称完整 HTML5/SVG/MathML 等价。
  - DOM 书签 ID/source UTF-16/旧 scrollY 迁移回退：任务622–625；兼容链继续保留。
  - 原生 CSS 子集：任务578、580–645、656–663；复杂/未知语法 fail-closed 到 WebView。
- 当前未闭合边界：DOM-only/JS 驱动页面仍依赖 WebView fallback；HTML5/SVG/MathML 与特殊资源语义未完成全量等价证明；CSS 仍有多重 text-shadow、@font-face oblique、from-font、现代颜色语法及部分 feature cascade 等 fallback；旧 DOM/像素位置和历史书签兼容虽有 fence/迁移逻辑，仍需完整设备验收。
- 退役规则：不得删除旧阅读器主体、WebView fallback 或新阅读器仍依赖的兼容层；只有正文/CSS/图片资源/进度/书签/朗读/链接交互等等价接管并完成规定验收后才允许退役。
- 验证：本轮仅 GitHub 源码与 pinned upstream 静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类/APK。无验证授权，不触发验证；未访问服务器、未修改 workflow、未操作原始 APK/数据。
- 下一条第二类专属编号：665。

---

# 第二类专属编号 663｜为原生 Canvas CSS font-style 增加 oblique 斜体角度

- 日期：2026-12-26；基线 main：`c0e364d3a02d87556eb7fa9399e86a79aca46534`；承接任务 662。
- 缺口：native CSS gate/parser 只接受 normal/italic，普通 stylesheet/inline 的 `font-style:oblique` 及角度均 fail-closed；但 LegadoPageHtmlColumn 已捕获 `textSkewX`，ReaderView 已将其写入 Canvas TextPaint，实际绘制链已有能力。
- 修复：普通 CSS 声明支持 `oblique` 默认 14deg，以及单一有界 `deg` 角度 [-30deg,30deg]；通过 `-tan(angle)` 写入 TextPaint.textSkewX，不伪装成 Typeface italic。normal/italic 显式清零继承 skew；子元素未声明 font-style 时保留父级 skew。非法单位、超范围和多角度语法 fail-closed。
- 保留边界：`@font-face` 的 oblique face descriptor 仍不支持，因为现有 custom Typeface matcher 只能选择 normal/italic face；该场景继续 WebView fallback。
- 调用链：CSS profile/inline style → ReaderCssDocument font-style gate → parseCssSpanSpec → CssTypefaceSpan.updateMeasureState/updateDrawState → measured metricPaint.textSkewX → LegadoPageHtmlColumn.textSkewX → ReaderView paint.textSkewX → Canvas。
- 回归：ReaderCssDocumentTest 覆盖 normal/italic/default oblique/±30deg 和非法角度；LegadoPageHtmlCssNativeTest 覆盖默认14deg、负角度、italic/normal 清零及超范围拒绝；layout producer test 检查 textSkewX 进入真实 measured column；ReaderView contract 锁定 Canvas 应用。
- 文档：更新 reader-css-customization.md，区分普通 CSS oblique 与 @font-face oblique descriptor 的能力边界。
- 验证：仅源码静态审查；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：664。

---

# 第二类专属编号 662｜将 em 单位 CSS text-shadow 接入原生 Canvas

- 日期：2026-12-26；基线 main：`a59069f457171429d9bcd6e269ed8646b9a30b89`；承接任务 661。
- 缺口：任务656已支持单层 text-shadow 的 px/pt 与 currentColor，但常见的 em 偏移/模糊值仍触发 WebView fallback；模型只有绝对 px 字段，无法在不同字号的继承文本列上解析相对长度。
- 修复：`LegadoPageCssTextShadow` 增加 dxEm/dyEm/blurEm，并提供 `resolve(textSizePx)`；parser 对每个 shadow 长度分别保留 px/pt 或 em，限制 em 比例和 blur 非负；native CSS gate 同步允许 bounded em。Canvas ReaderView 在最终 TextPaint.textSize/color 确定后解析相对长度并设置 shadow；Spanned CharacterStyle 路径也使用相同 resolve 逻辑。
- 继承语义：text-shadow 的 em 保持相对值，继承到不同字号子元素时按该 text run 的字号解析；currentColor 继续按当前元素的 color 解析（任务658已按 CSS Color 4 锁定）。
- 调用链：CSS profile / inline style → ReaderCssDocument native gate → parseCssTextShadow → LegadoPageCssTextShadow(px+em) → measured HTML column → ReaderView TextPaint.resolve(textSize) → setShadowLayer → Canvas。
- 回归：ReaderCssDocumentTest 覆盖 em 接受/rem 拒绝；Spanned parser test 覆盖混合 em/px 与 resolve 数值；layout producer test 覆盖父级 em shadow 继承到 20px/40px 文本列时分别解析；ReaderView contract 锁定实际 resolve 后绘制。
- 文档：更新 reader-css-customization.md，明确单层 shadow 支持单位与多层/复杂语法 fallback 边界。
- 验证：仅源码静态核对；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：663。

---

# 第二类专属编号 661｜修正 em/百分比装饰粗细的声明元素字号解析

- 日期：2026-12-26；基线 main：`c061f9909e85a55520155bf5f328657545fe81fc`；承接任务 660。
- 复核：任务660把 em/% 粗细乘以每个 measured child column 的 textSize，这是错误的。CSS Text Decoration Level 4 规定 text-decoration-thickness 不继承，但父元素产生的 decoration 会延伸到后代；相对值按 decoration originating element 的 font-size 计算，厚度在整段装饰范围内保持一致，不随子元素字号变化。规范：https://www.w3.org/TR/css-text-decor-4/#text-decoration-thickness-property
- 修复：为同一次 `applyCssSpanSpec` 产生的 `CssFontSizeSpan` 与 `CssTextDecorationThicknessSpan` 加入 ownerToken；measured producer 对相对厚度查找覆盖完整 decoration span 的字号 span，按范围从外到内应用。优先同 owner 的字号、较大范围祖先字号；同范围祖先按 Spanned span 顺序识别，排除后关闭合的子元素字号。最终将 fraction × originating fontSize 解析为固定 px，所有后代列复用。
- 调用链：CSS style → applyCssSpanSpec ownerToken → CssFontSizeSpan/CssTextDecorationThicknessSpan → measured producer resolve owner font size → LegadoPageHtmlColumn.decorationThicknessPx → Canvas painter。
- 回归：新增父元素 20px + 0.5em 装饰、子元素 40px/10px 字号的恒定 10px 测试；新增父级字号 span 与子级内容范围相同的嵌套场景，确保不误取子字号；同一元素自身 40px + 0.5em 仍为 20px。
- 文档：更正任务660的“每列字号解析”说明，改为 decoration originating element 字号；列出 CSSWG 规范边界。
- 验证：源码与 CSSWG 规范静态对照；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：662。

---

# 第二类专属编号 660｜将 em 单位的 text-decoration-thickness 接入原生测量

- 日期：2026-12-26；基线 main：`3d0d9d8c97202b53833f7bf8c7e94569d6ca022f`；承接任务 659。
- 缺口：native CSS gate 与 Spanned parser 已支持 text-decoration-thickness 的 px/pt/%/auto/0，但拒绝常用的 em；Canvas measured column 已有 `decorationThicknessFraction × metricPaint.textSize` 的相对尺寸路径，因此无需另造布局模型。
- 修复：native gate 与 parser 接受有界非负 em 值，并将 em 数值写入既有 fraction 字段；producer 按每个 column 的实际 textSize 解析为 px。保留 px/pt/%/auto/0 行为，负值、超范围、rem、calc、var 和 from-font 继续 fail-closed。
- 调用链：CSS profile / inline style → ReaderCssDocument native gate → parseCssSpanSpec → CssTextDecorationThicknessSpan → measured HTML column `decorationThicknessFraction` → `fraction × metricPaint.textSize` → Canvas decoration painter。
- 回归：ReaderCssDocumentTest 将 0.5em 纳入有效值并保留 rem 拒绝；Spanned parser test 检查 em fraction；layout producer test 检查 0.5em 在 20px 字体下解析为 10px，且源偏移不变。
- 文档：更新 reader-css-customization.md，列出原生支持单位和 WebView fallback 边界。
- 验证：仅源码静态核对；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：661。

---

# 第二类专属编号 659｜补齐原生 CSS font-variant-caps OpenType 模式

- 日期：2026-12-26；基线 main：`61ce9ba65cfe50f64d23cfc915daaa6f38d5875e`；承接任务 658。
- 缺口：reader CSS guide 明确记录原生路径只支持 `small-caps`，`all-small-caps`、`petite-caps`、`all-petite-caps`、`unicase`、`titling-caps` 均 fail-closed；但这些值可通过标准 OpenType feature tags 映射到现有 `CssFontFeatureSpan → TextPaint.fontFeatureSettings → measured column → Canvas` 调用链。
- 修复：`font-variant` / `font-variant-caps` 支持 `normal`、`small-caps`、`all-small-caps`、`petite-caps`、`all-petite-caps`、`unicase`、`titling-caps`，分别映射 `normal`、`'smcp' 1`、`'smcp' 1, 'c2sc' 1`、`'pcap' 1`、`'pcap' 1, 'c2pc' 1`、`'unic' 1`、`'titl' 1`。native CSS gate 同步校验值；与低层 `font-feature-settings` 同时出现时 fail-closed，避免当前 native cascade 错误覆盖。
- 调用链：CSS profile / inline style → ReaderCssDocument validation → parseCssSpanSpec → CssFontFeatureSpan → TextPaintMetrics/HTML measured column → ReaderView TextPaint.fontFeatureSettings → Canvas glyph shaping。
- 回归：ReaderCssDocumentTest 覆盖所有标准 caps 值、非法 shorthand 与混用低层 feature 的 fallback；LegadoPageHtmlCssNativeTest 覆盖每种值最终写入 TextPaint 的 feature tag，并覆盖混用属性 fail-closed。
- 文档：更新 reader-css-customization.md，明确支持的值、OpenType 映射和组合属性的安全边界。
- 验证：仅源码静态对照；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：660。

---

# 第二类专属编号 658｜按 CSS Color 4 修正 text-shadow currentColor 继承语义

- 日期：2026-12-26；基线 main：`8f48856f7fe858ce9b46e9e910c2b0d4ba5c6a53`；承接任务 657。
- 复核：任务657把继承的 text-shadow currentColor 固化为声明元素颜色，这是错误的。W3C CSS Color Module Level 4 规定 currentcolor 关键字本身计算值保持为关键字；在非 color 属性中，其 used value 取该元素自身 color，因此继承 text-shadow 的 currentColor 在子元素上应按子元素自己的 color 解析。参考：https://www.w3.org/TR/2026/CRD-css-color-4-20261020/
- 修复：撤销任务657对 producer 的颜色跨度预解析，恢复 measured column 只携带最近的 `CssTextShadowSpan.shadow`；Canvas 绘制阶段仍通过 `shadow.color ?: paint.color` 按每个文字 column 的最终颜色解析 currentColor。显式颜色不变，none 仍由最内层 marker 重置。
- 回归：将 layout producer 测试修正为父元素声明 currentColor 阴影、子元素只改 color 时继承阴影跟随子元素颜色；子元素自声明 currentColor 阴影时仍使用自身颜色。
- 结论：任务657的“按声明元素固化 currentColor”实现已被本任务撤销；任务656的逐列解析实现恢复，并由 CSS Color 4 规范和回归测试锁定。
- 验证：规范对照与源码静态审查；Gradle/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：659。

---

# 第二类专属编号 657｜按声明元素解析继承 text-shadow 的 currentColor

- 日期：2026-12-26；基线 main：`d2b7af9c800ddebae727f072588878e08df84d1c`；承接任务 656。
- 发现：任务656将 `currentColor` 延迟到每个 Canvas column 的最终文字颜色解析。CSS `text-shadow` 是继承属性，currentColor 应按声明元素的 computed color 计算；若父元素声明红色阴影、子元素只覆盖文字颜色为蓝色，不能让继承的阴影随子元素变蓝。
- 修复：measured column 选择最内层 `CssTextShadowSpan`；当 shadow color 为 currentColor 时，沿该 shadow span 的完整范围寻找最近且覆盖整个声明范围的 `ForegroundColorSpan`，优先同元素/最近祖先的 computed color；排除只覆盖子元素的局部颜色 span；无显式颜色时回退阅读器基础文字色。显式颜色保持原值，`none` 仍重置。
- 调用链：Spanned span ranges → measured producer 的 shadow-span/covering-color resolution → immutable `LegadoPageCssTextShadow` → Canvas TextPaint；不改 sourceLayoutMap、章节偏移或命中范围。
- 回归源码：增加父元素 currentColor 阴影继承到子元素时仍保留父色、子元素自行声明 currentColor 阴影时使用子色的 layout producer 测试。
- 验证：仅源码静态核对；Gradle/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：658。

---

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

---

# 第二类专属编号 655｜补齐多个嵌入式 JS 块的顺序格式化回归

- 日期：2026-12-26；基线 main：\`c5a56653225c59eb4557fe914704383913968752\`；承接任务 654；固定 Legado 上游：LegadoTeam/legado@\`330e606c4d57e08adc056ff8ab7a4132c784da9\`。
- 审查：任务654的 formatter scanner 已支持多个 \`<js>...</js>\` 块，并在每块之间保留普通文本；现有新增测试只覆盖单个块、\`@js:\`、\`@webjs:\` 和失败回退，没有直接锁定多块顺序，导致任务说明超出了实际回归覆盖。
- 修复：新增多个 \`<js>\` 块的顺序测试，断言 formatter 收到的 body 顺序、每个 wrapper 的重建结果及块间/前后普通文本均保留。
- 边界：仅补测试，不改生产 formatter；不运行 Gradle/JUnit/CI/APK。
- 下一条第二类专属编号：656。

---

# 第二类专属编号 654｜补齐上游 CodeEditViewModel 的嵌入式 JS 包装格式化

- 日期：2026-12-26；基线 main：\`473134bb21e7ff918467759eb73d1aa477e8d78c\`；承接任务 653；固定 Legado 上游：LegadoTeam/legado@\`330e606c4d57e08adc056ff8ab7a4132c784da9\`。
- 上游差异：固定上游 \`CodeEditViewModel.formatCode\` 在完整 \`{{...}}\` 表达式外，还会识别 \`<js>...</js>\`、\`@js:\` 和 \`@webjs:\`，仅格式化嵌入脚本并保留对应标记与相邻普通文本。任务652的初版 formatter 只处理完整双花括号表达式，其余文本整体格式化，可能破坏带嵌入 JS 的规则。
- 修复：新增 \`formatReplaceRuleScript\` 顺序扫描嵌入标记；逐块调用固定 js-beautify，保留 \`<js>\` / \`@js:\` / \`@webjs:\` 包装和前后普通文本；支持多个 \`<js>\` 块；遇到未闭合 \`</js>\` 或任一块格式化失败时整体返回原文，禁止部分改写。无包装普通 JS 仍走原有 formatter；完整 \`{{...}}\` 仍由既有专用分支优先处理。
- 调用链：替换内容 Sora → 格式化 → ReplaceRuleCodeFormatter → formatReplaceRuleScript → formatRuleExpression / embedded JS marker scan → offline js-beautify → 原始包装重建 → Sora Content → 原替换字段 TextWatcher/Preview/保存链。
- 回归源码：扩展 \`ReplaceRuleCodeFormatterTest\` 覆盖 \`<js>\`、\`@js:\`、\`@webjs:\`、多块、普通 JS、缺失闭合标签和 formatter 失败时不部分写回。
- 验证：源码与固定上游函数静态对照；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：655。

---

# 第二类专属编号 653｜修正 CSS wavy 原生支持后的矛盾回归断言

- 日期：2026-12-26；基线 main：`e8c59f0361407dab733423bd8193bae01548e577`；承接任务 652；固定 Legado 上游：LegadoTeam/legado@`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 发现：当前生产代码 `ReaderCssDocument.renderNativeRules` 与 `LegadoPageHtmlSpannedParser` 已接受 `text-decoration-style:wavy`，Canvas painter 与 measured-column 也有 wavy 路径；任务 637/638/640 已完成迁移。但 `ReaderCssDocumentTest.nativeCssProjectionAcceptsOnlyCanvasDecorationStyles` 仍断言 wavy 必须返回 null，与同文件后续测试及生产能力直接矛盾，会使 JVM 测试失败。
- 修复：将旧断言改为要求 wavy 原生投影成功，并保留 `blink` 未支持时 fail-closed 的断言；不改生产解析器、Canvas 绘制或 WebView fallback。
- 回归范围：对照 ReaderCssDocument native gate、Spanned parser、measured HTML column、Canvas painter 与任务 637/638/640 的实际生产调用链；检查同文件重复 wavy 测试后，确认矛盾只来自该历史断言。
- 验证：源码静态核对；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类/APK 均 NOT RUN。未修改 workflow、未访问服务器、未操作原始 APK/数据。
- 下一条第二类专属编号：654。

---

# 第二类专属编号 652｜将固定上游 JavaScript 格式化接入替换规则编辑器

- 日期：2026-12-26；基线 main：`d8d241503a195789389bb1c81ba2462841e1ac57`；承接任务 651；固定 Legado 上游：LegadoTeam/legado@`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定版本 `ReplaceEditActivity` 的全屏编辑实际调用 `CodeEditActivity`；`CodeEditViewModel.formatCode` 对 JavaScript 使用随 APK 打包的 `scripts/beautify.min.js`，通过 js-beautify 格式化，并对完整 `{{...}}` 规则表达式保留双花括号包装。
- 缺口：任务 650/651 已迁入 Sora TextMate、运行时成员补全、查找/替换、全选、撤销/重做，但替换内容编辑仍缺少上游始终提供的“格式化”操作；匹配表达式是正则而非 JavaScript，不应错误开放脚本格式化。
- 修复：迁入固定上游 js-beautify 资产及 MIT 许可证；新增离线 formatter，将输入以 Base64 传入本地生成文档，CSP 禁止网络、图片、字体、媒体、frame、object、base URL 与 form 请求；仅替换内容的 Sora 编辑器显示格式化动作，匹配正则和 safe textarea/EditText fallback 不显示。完整 `{{...}}` 表达式只格式化内部并保留 wrapper；空表达式不调用 formatter。
- 生命周期与竞态：格式化作为 Activity lifecycleScope 子任务；Dialog dismiss 取消任务，BackstageWebView 收到协程取消后释放 pooled WebView；格式化结果回写前校验 Dialog 仍存活且编辑文本未被用户修改，避免迟到结果覆盖新输入。
- 实际调用链：ReplaceRuleActivity/SourceBookActivity → ReplaceRuleEditorActivity → replacementInput 全屏 Sora → 格式化按钮 → ReplaceRuleCodeFormatter → 本地 js-beautify → Sora Content → 原字段 TextWatcher → ReplaceRulePreview → catalog.upsert。
- 回归源码：新增 `ReplaceRuleCodeFormatterTest` 覆盖规则表达式包装/空表达式/普通文本边界、离线资产与 CSP，并锁定 Activity 真实入口只对替换内容开放格式化、取消和迟到结果门禁。
- 验证：仅完成源码与固定上游静态对照；Gradle/依赖解析/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类/APK 均 NOT RUN。未修改 workflow、未访问服务器、未操作原始 APK/数据；提交使用 [skip ci]。
- 下一条第二类专属编号：653。

---

# 第二类专属编号 636｜统一 WebView JS 设置所有权并修复过期调用契约

- 日期：2026-12-26；基线 main：`1aa9d7156d1771e8025fe6562fcd6de642c4af60`；承接任务 635；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：任务631已将 Activity DOM 脚本和 AdBlock/AdMark 注入接到 LegacyReaderWebViewHost 的 ScopedWebViewJavascriptExecutor，但 BadcatWebViewPurificationAdapter 仍保留旧的 WebSettings JavaScript 基线/恢复分支。生产调用虽然传入共享 evaluator，adapter 仍重复读取 WebSettings 并维护一份已不再负责恢复的 originalJavaScriptEnabled 状态，形成双重生命周期 owner 和误导性回退路径。
- 根因二：BadcatPurificationModelsTest 仍断言旧的两参数 onPageFinished 调用文本；生产 Activity 已传入 source URL、document/base URL 和 host evaluator，旧断言与当前真实签名不一致，会造成回归测试误报失败。
- 修复：adapter 现在必须接收 host evaluator，不再直接读取/修改 WebSettings、不再直接调用 WebView.evaluateJavascript；ScopedWebViewJavascriptExecutor 是唯一 JS 设置 lease owner。保留 adapter 的 per-WebView page-generation ticket，仅负责 source/document URL fence 与旧注入回调隔离；有效无脚本页面也推进 generation，过期 URL 不改变当前 ticket。Activity 真实调用保持 source URL 用于净化规则匹配、base/document URL 用于 WebView 页面身份判断。
- 回归：重写 WebViewPurificationInjectionLifecycleTest，覆盖不同 URL 旧 callback、相同 URL 旧 generation、当前无脚本页面使旧 ticket 失效、迟到 URL 不污染当前 ticket。修正 BadcatPurificationModelsTest 的真实三参数调用契约；扩展 SourceChapterReadAloudHostContractTest 锁定 adapter 不再触碰 WebSettings/直接执行 WebView JS，必须走 host evaluator。
- 固定上游对照：pinned `ReadBookActivity.onPause()` 在 `ReadBook.saveRead()` 前调用 `ReadView.updateScrollReadPosition()`；pinned `Bookmark` 仍以 chapterIndex/chapterPos/bookText/content 保存书签正文、位置和摘录；这些上游进度/书签语义不因 WebView 注入执行器重构而改变。pinned Legado ReadView 不负责 Badcat 注入页面 ticket；本任务属于 Badcat WebView fallback 与第四类净化适配器之间的调用边界。
- 状态：生产 Activity → adapter → host evaluator → ScopedWebViewJavascriptExecutor 真实链路源码已调整；静态源码/契约审查完成。Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI 均未运行，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：637。

---

# 第二类专属编号 635｜补齐 WebView JavaScript lease 的异常与重复回调回归

- 日期：2026-12-26；基线 main：`682b86e0eccdfc2cef3ee522c7311b4309971c21`；承接任务 633/634；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核 task633 的异常/一次性完成分支：生产执行器已在开启 JS 同步失败时释放刚申请的计数，并为每个异步 evaluation 使用 once guard；原测试只覆盖 evaluateScript 抛错，未直接锁定 WebSettings 开启失败与重复 callback。
- 回归补齐：模拟首次 setJavaScriptEnabled(true) 抛错后再次执行成功，验证失败 lease 不泄漏且原始 false 状态保留；模拟同一 callback 重复到达，验证它不能提前释放另一条并发请求的 lease。
- 生产逻辑不变；真实调用链仍为 SourceChapterActivity/BadcatWebViewPurificationAdapter → LegacyReaderWebViewHost → ScopedWebViewJavascriptExecutor。与 task634 的 script-free document 输入边界互补。
- 状态：新增两项直接调用生产执行器的 JVM 回归源码并完成静态结构审查；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI 均未运行，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：636。

---

# 第二类专属编号 634｜锁定临时 JavaScript lease 的无脚本正文输入边界

- 日期：2026-12-26；基线 main：`0f2209bc7ebf323e666543f6878de3203ac53031`；承接任务 633；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 风险边界：任务631/633让 WebView 在内部 DOM 脚本执行期间短暂启用 JavaScript；若书源正文或标题以原始 HTML 注入 fallback 文档，脚本标签、事件属性或 javascript: 链接可能在该窗口执行。
- 源码追踪：SourceChapterActivity.loadHighlightMarkup → ReaderHighlightMarkup.build → ReaderCssDocument.build → ensureLegacyReaderDocumentLoaded → WebView.loadDataWithBaseURL。正文/标题 markup 由应用生成；普通章节文本与书名/章节名经过 HTML escape；高亮 markup 对每个文本片段 escape，CSS style 仅由类型化 HighlightStyle 投影；用户 CSS 仍经过 selector/property/value allowlist。未发现将书源原始 HTML 直接拼入该 fallback document 的调用点。
- 回归：ReaderHighlightMarkupTest 新增恶意 script/img onerror/a javascript URL 输入，验证它们只作为转义文本出现、不生成可执行 HTML 元素；SourceChapterReadAloudHostContractTest 锁定 Activity → highlight builder → escaped markup → fallback document 的真实生产链及标题/正文转义。
- 安全边界：不改变 WebView JavaScript lease、DOM 脚本、净化规则、章节内容或 Canvas 渲染；本任务只锁定当前 script-free fallback document 的输入来源和转义契约。若未来新增原始 HTML/富文本资源，必须先定义 sanitizer/allowlist，不得直接透传。
- 状态：生产调用链静态追踪完成，新增真实生产 builder 回归与 Activity 接线契约源码；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI 均未运行，未构建 APK。旧 WebView fallback 保留；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：635。

---

# 第二类专属编号 633｜原子化 WebView JavaScript lease 获取与恢复

- 日期：2026-12-26；基线 main：`78d2985375e5f50ed7aac86593ce0774c9e60ef5`；承接任务 632；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务631的 lease 计数在同步区内更新，但最后一个请求释放 lease 后，原始 JavaScript 设置在锁外恢复。若另一个线程恰在恢复写入前申请新 lease，它会把旧 lease 临时开启的 `true` 错记为新基线；旧恢复随后关闭 JS，新请求完成时又可能恢复为 `true`，导致 WebView 的 JavaScript 状态泄漏。
- 修复：将基线快照、引用计数、启用、最后释放恢复和导航失效恢复统一放入同一把锁；每个 evaluate callback 的一次性完成标记也在该锁下更新。新 lease 只能在旧基线完成恢复后读取设置，旧 generation 的迟到 callback 仍不能修改新文档设置。同步启用失败会释放本次计数并尝试恢复原始设置。
- 实际调用链：SourceChapterActivity / BadcatWebViewPurificationAdapter → LegacyReaderWebViewHost.evaluateJavascript → ScopedWebViewJavascriptExecutor.evaluate；不改变 DOM 脚本、净化脚本、source/document URL fence 或 WebView fallback 路由。
- 回归源码：新增并发竞态回归，使用 latch 暂停最后一个 lease 的恢复，同时让第二个线程申请 lease；断言第二个请求不能在恢复完成前读取临时设置，完成后仍恢复最初关闭状态。保留临时启用/恢复、重叠请求、导航迟到回调、同步执行异常及原本开启状态测试。
- 固定上游对照：pinned `ReadBookActivity.onPause()` 先调用 `ReadView.updateScrollReadPosition()` 再 `ReadBook.saveRead()`；`ReadView.updateScrollReadPosition()` 以当前可见页的章节位置为准；`Bookmark.chapterPos` 是持久化章节位置，`BookmarkDialog` 更新同一 Bookmark 后写入 DAO。本任务不改变这些位置/书签数据契约，只修复 Badcat WebView 内部 DOM 执行器的生命周期同步。
- 状态：生产执行器和并发回归源码已修改；完成源码级控制流/锁范围/Activity evaluator 接线静态审查。Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI 均未运行，未构建 APK；不修改 workflow、不访问服务器、不操作原始 APK/原始数据。旧 WebView fallback 保留。
- 下一条第二类专属编号：634。

---

# 第二类专属编号 632｜将词典规则选择条迁移为上游 TabLayout

- 日期：2026-12-26；基线 main：`4dc5d4d1baf74f7a22d4d85d0bd36dd289134aef`；承接任务 631；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：pinned `DictDialog.kt` 使用 Material `TabLayout`，每个启用的 DictRule 作为 tab.tag；tab selected 时调用 `DictViewModel.dict`，并按规则数量在 `MODE_FIXED/GRAVITY_FILL` 与 `MODE_SCROLLABLE/GRAVITY_CENTER` 间切换。
- 缺口：本地已支持多词典并列查询，但使用两层 HorizontalScrollView + LinearLayout 自制按钮条，没有 Material tab selected indicator/selected state，也没有上游按规则数自适应的 fixed/scrollable 行为。
- 修复：使用仓库已有 Material 依赖，替换为 `TabLayout`；规则数 <=4 使用 fixed/fill，否则 scrollable/center；tab.tag 保存 DictRule，OnTabSelectedListener 调用现有 `querySelectionDictionary`；dialog show 后选中首 tab 自动查询。保留下方 HTML 规则按钮容器、Markdown/HTML 渲染、Glide 图片、图片长按、buttonClick 和 generation fence。
- 真实调用链：启用规则 DAO → TabLayout tabs → selected DictRule → IO `DictRule.search(word)` → 原结果 view；切换 tab 递增 selectionDictionaryGeneration，迟到结果仍被丢弃；dismiss 仍清理 GlideImageGetter。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定 TabLayout、fixed/scrollable 阈值、tab tag、selected callback、首 tab 选择及旧 HorizontalScrollView 选择条移除。
- 文档差异校准：同时修正 task586/587/589/592 历史边界，反映 task610/612 替换规则原生编辑器、task613 书签摘录/备注双字段、task609 全书高亮管理、task598/600 Markdown/图片与 task594 HTML 回调已完成。
- 状态：生产词典 UI 调用链与回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：633。

---

# 第二类专属编号 631｜修复 WebView DOM 脚本执行门禁与净化文档身份错配

- 日期：2026-12-26；基线 main：`d6b796e96523c5c0c1adce9199237ea65f8512f2`；承接任务 630；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：`LegacyReaderWebViewHost` 将 JavaScript 关闭，但 Activity 仍直接调用 `evaluateJavascript` 进行 DOM 段落快照/恢复、朗读高亮和选区定位；未配置 AdBlock 注入时没有任何路径开启 JS，普通 fallback 页面因此无法可靠执行内部 DOM 脚本。
- 根因二：purification adapter 用 source URL 同 `webView.url` 做文档身份比较；但 HTML 由 `loadDataWithBaseURL(latestReaderBaseUrl, ...)` 加载，`webView.url` 是 reader base URL，source URL 与 base URL 不同，注入会被错误拒绝。
- 修复：新增 `ScopedWebViewJavascriptExecutor`，所有 Activity DOM 脚本和 AdBlock/AdMark 注入共用同一 lease；并发评估引用计数、最后回调恢复原始 JS 状态、导航时递增 generation 并恢复基线、旧回调不得修改新文档设置、同步异常释放 lease。Activity 不再直接调用 WebView.evaluateJavascript。
- URL fence：adapter 单独接收 source URL（用于 `BadcatPurificationUrlPolicy.injectionForPage`）和 document/base URL（用于同 `webView.url` 的生命周期 ticket），修正两种 URL 身份混用。
- 实际调用链：SourceChapterActivity DOM scripts → LegacyReaderWebViewHost → ScopedWebViewJavascriptExecutor；`onLegacyReaderPageFinished(view, sourceUrl, baseUrl)` → purification adapter（source URL 规则匹配、base URL 文档 fence）→ 同一个 host evaluator。
- 回归源码：新增 `ScopedWebViewJavascriptExecutorTest` 覆盖临时启用/恢复、并发、跨导航迟到回调、同步异常与原本启用状态保留；扩展 `SourceChapterReadAloudHostContractTest` 锁定 DOM evaluator 共用、source/document URL 分离和直接调用清除。
- 安全边界：JS 不长期启用；不增加 JavascriptInterface，file/content access 继续 false。API28/35 WebView 运行时仍需验证。
- 上游依据：Android WebView 官方文档说明 JavaScript 默认关闭，页面执行 JavaScript 需显式启用；`evaluateJavascript` 在当前页面上下文异步执行。固定 Legado Bookmark/ReadView 契约未修改。
- 状态：生产调用链与回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：632。

---

# 第二类专属编号 630｜将书签、视口、迁移和高亮锚点清理收口到状态 owner

- 日期：2026-12-26；基线 main：`d90d4144f3a4bd7554d798e23e210c2f48a9813d`；承接任务 629；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：task626 将 pending DOM anchor 字段迁入 LegacyReaderDomAnchorState，但 Activity 仍逐字段重置 bookmark/viewport/legacy-scroll migration/highlight 状态；清理职责分散，容易遗漏成组字段或误清其他 owner 的状态。
- 修复：状态 owner 新增 `clearPendingBookmarkRequest`、`clearPendingViewport(clearScrollY)`、`clearPendingLegacyScrollMigration`、`clearPendingHighlightPosition`。SourceBookActivity 的 page-finished、书签恢复、章节切换、Canvas hand-off、native page layout 和高亮定位路径改为调用组清理方法。
- 所有权语义：`clearPendingViewport()` 默认只清 viewport item/offset，不清 scrollY；只有原本同时清理 scrollY 的 Activity 路径显式传 `clearScrollY = true`。`clearPendingNativeFallbackViewport(expectedAnchor)` 继续按 expectedAnchor + itemId + offsetPx 精确清理，不得删除较新的同段落视口快照。
- 上游边界：固定上游 ReadBookActivity 在 pause/save 时持久化章节位置；这里管理的是 Badcat WebView/Canvas hand-off 的瞬态 DOM fallback anchors，不替代 Room Book progress，也不修改上游 Bookmark chapterPos 契约。
- 回归源码：LegacyReaderDomAnchorStateTest 覆盖 bookmark/viewport/migration/highlight 各组独立清理、scrollY 默认保留、显式清理 scrollY、旧 fallback 不误删新 viewport；SourceChapterReadAloudHostContractTest 锁定 Activity 真实调用清理方法。
- 状态：生产调用链与回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：631。

---

# 第二类专属编号 629｜修正 fallback 状态回归测试的方法嵌套结构

- 日期：2026-12-26；基线 main：`c0e5d4f446b23ff03cc05fc15ce06b00f074de1a`；承接任务 628；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：任务628新增的 `staleAsyncFallbackCompletionCannotClearAReplacementAnchor` 因文本插入位置落在 `stateStartsWithoutPendingLegacyOrNativeAnchors` 方法体内部，虽然源码文本包含测试函数名，但 Kotlin 不允许在该位置声明带 `@Test` 的局部函数，测试源码会编译失败。
- 修复：重写 `LegacyReaderDomAnchorStateTest` 为三个同级测试方法；保留默认状态、精确 viewport ownership、同段落新 offset、不同段落新 viewport，以及旧 expectedAnchor 不得清理新 fallback identity 的断言。生产逻辑不变。
- 回归源码结构复核：确认三个 `@Test` 均直接位于测试类作用域，不嵌套在其他函数体内；JUnit `assertFalse` 导入存在。
- 状态：测试源码静态结构审查；未运行 Kotlin/JUnit/Gradle 编译、Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：630。

---

# 第二类专属编号 628｜为异步 fallback 完成回调增加锚点所有权门禁

- 日期：2026-12-26；基线 main：`7b6802e2926d9c987820c24a0cc9fd3aa1815f0a`；承接任务 627；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务627保护了同段落新 offset，但异步 WebView `evaluateJavascript` 完成回调仍调用无条件 `clearPendingNativeFallbackViewport()`。若旧脚本回调晚于同一 Activity 的新 rerender/Canvas hand-off，旧回调可能清除新 fallback anchor 的身份/正文快照，即使新 anchor 的 offset 已不同。
- 修复：state owner 的清理操作接受可选 expectedAnchor；异步恢复回调和 page-finished 恢复分支传入其发起时捕获的快照，只有当前 fallback anchor 仍等于该快照才允许清理。无参数调用仍用于明确的同步失效/章节切换/Activity 销毁清理；当前 viewport 继续要求 itemId+offsetPx 精确匹配才删除。
- 实际调用链：旧 WebView JS restore → Activity documentVersion/scrollGeneration fence → `clearPendingNativeFallbackViewport(expectedAnchor)` → `LegacyReaderDomAnchorState` owner equality fence。新 hand-off 替换旧快照后，旧异步回调不能清理新状态。
- 回归源码：新增 `staleAsyncFallbackCompletionCannotClearAReplacementAnchor`，模拟旧 JS 回调等待期间同一段落出现新 offset/正文快照，断言旧 expectedAnchor 被拒绝且新 fallback identity 与 viewport 完整保留；保留 task627 对同段落新 offset 的独立回归。
- 上游边界：pinned Legado `ReadView.kt` 的阅读位置以章节 `chapterPosition` 为基础，`Bookmark.kt` 持久化非负 `chapterPos`；DOM viewport/fallback 是 Badcat 私有兼容层。本修复不改变上游书签模型或持久化数据。
- 状态：生产异步调用链和 state-owner 回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：629。

---

# 第二类专属编号 627｜清理旧 fallback 锚点时保留同段落的新视口位置

- 日期：2026-12-26；基线 main：`0b5c8d75c97d65c9d7928c6ca6e320627af91701`；承接任务 626；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`LegacyReaderDomAnchorState.clearPendingNativeFallbackViewport()` 只比较旧 fallback 快照的 paragraph `itemId`。如果同一段落在 fallback 清理前已产生更新的 viewport offset，旧快照清理会误删新位置；之前测试只覆盖不同段落 ID，漏掉同段落滚动的竞态。
- 修复：清理旧 fallback viewport 时同时比较 `itemId` 与 `offsetPx`，仅当当前 pending viewport 与旧 fallback 快照完全一致时才清除；始终清除旧 fallback 自身的身份/正文快照字段。新位置即使仍在同一段落，也不会被旧状态误删。
- 实际调用链：Canvas/WebView hand-off 保存 `pendingNativeFallbackViewportAnchor` → 用户滚动/`persistReaderViewport` 更新当前 `pendingViewportItemId`/`pendingViewportOffsetPx` → 旧 fallback 无效/被书签覆盖时调用 `clearPendingNativeFallbackViewport`。修复保证清理旧 owner 不会覆盖更新后的滚动快照。
- 上游边界：固定上游 `ReadView.kt` 的可见阅读位置以章节正文 `chapterPosition` 为核心，`Bookmark.kt` 持久化非负 `chapterPos`；WebView paragraph+pixel viewport 是 Badcat 私有兼容元数据。该修复只保护本地瞬态快照所有权，不修改 Legado Bookmark 契约、持久化 key 或阅读位置格式。
- 回归源码：扩展 `LegacyReaderDomAnchorStateTest`，覆盖完全相同快照应清除、同 paragraph 但新 offset 应保留、不同 paragraph 应保留。
- 状态：生产 state owner 与单元回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：628。

---

# 第二类专属编号 626｜将旧 WebView 锚点待处理状态移出 Activity

- 日期：2026-12-26；基线 main：`e3998f62ad7c9d8bbf42a7b7a0e5829981d7edd2`；承接任务 625；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：task619 已抽离 DOM 脚本生成，但 SourceBookActivity 仍直接持有 WebView/native Canvas 交接期间的 pending scrollY、bookmark fallback、bookmark identity/documentVersion、legacy-scroll migration、viewport item/offset、native fallback anchor identity 和 highlight UTF-16 定位字段，DOM 状态生命周期仍与大型 Activity 耦合。
- 修复：新增 `LegacyReaderDomAnchorState`，集中拥有这些待处理锚点字段及 native fallback viewport 的条件清理；SourceBookActivity 的保存/恢复、章节切换、WebView page-finished、Canvas hand-off、书签跳转、高亮定位和 rerender 调用链全部改为读写该 state owner。Activity 仍负责 current source/book/chapter、readerDocumentVersion、latestReaderBaseUrl、isFinishing/isDestroyed、异步 callback 与 programmatic-scroll fence。
- 回归源码：新增 LegacyReaderDomAnchorStateTest，覆盖默认空状态、清理 native fallback anchor 时只删除其拥有的 viewport、不误删不同 paragraph 的新 viewport；更新 SourceChapterReadAloudHostContractTest 锁定 Activity 实际接入 state owner 及关键 fence。
- 兼容边界：仅抽离瞬态 pending state，不改变 Room Book progress、SharedPreferences bookmark key、DOM anchor 格式、WebView fallback 触发门禁或 Canvas sourceLayoutMap；旧 WebView 仍不可删除。
- 状态：生产调用链与回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：627。

---

# 第二类专属编号 625｜损坏的历史 DOM 书签锚点安全回退

- 日期：2026-12-26；基线 main：`4e2c282b9dd6a2163a38b0d883d4d7761a15fd43`；承接任务 624；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务619将旧 WebView DOM 段落身份限制为稳定的 `p:<index>:<offset>` 并在脚本生成器中严格拒绝非法 ID，但章节书签恢复路径直接从 SharedPreferences 读取 `_viewport_item`，没有执行同样的校验。损坏/旧版本残留的字符串会在 `restoreLegacyBookmarkInWebView` 调用严格生成器时抛出异常，打断阅读页恢复；合法格式但属于其他正文版本的旧段落 ID 也不应压过仍可用的 source UTF-16 位置。此外，`_position_utf16` 只排除了缺省哨兵，负值或超出正文长度的损坏值会被 layout mapper clamp 到章节首尾，造成错误跳转。
- 修复：
  1. 在 `LegacyReaderDomAnchorScripts` 提供统一的 `isValidParagraphIdentity`，脚本构造器和恢复入口共用同一格式规则。
  2. 书签恢复只接受格式正确且能在当前章节段落表中解析的 DOM ID；否则优先使用范围内的 source UTF-16 位置，再回退旧像素位置。
  3. source UTF-16 位置仅接受 `0..normalizedChapterText.length`；损坏值不再被 mapper 静默夹到首/尾。
  4. `restoreLegacyBookmarkInWebView` 再做一次防御性校验；无效 ID 清空 viewport offset 并走已有 scrollY 恢复/重新捕获锚点路径。原生 fallback 的待恢复快照也在执行脚本前校验。
- 实际调用链：BookmarkActivity/章节书签 SharedPreferences → `jumpToChapterBookmark` → 当前章节 paragraph/source-position 解析 → `restoreLegacyBookmarkInWebView` → `LegacyReaderDomAnchorScripts` → WebView evaluateJavascript；无效历史数据走既有像素回退并可重新持久化稳定锚点。Canvas source-map、书签 key、进度、章节身份 fence 与旧数据均不重写。
- 上游依据：固定上游 `Bookmark.kt` 以非负 `chapterPos` 保存章节位置，`BookmarkDialog.kt` 编辑摘录/备注并写回同一 Bookmark；旧 WebView paragraph ID 是 Badcat 自有兼容元数据，不属于 Legado Bookmark 契约。未修改 pinned upstream。
- 回归源码：扩展 `ReaderViewportSnapshotTest` 覆盖合法/空值/负字段/注入式/错误格式 ID；扩展 `SourceBookActivityNativeBookmarkContractTest` 锁定当前章节 ID 解析、UTF-16 范围门禁、像素 fallback 与原生 fallback 保护。
- 边界：只修复历史书签/视口元数据的损坏输入处理；不更改正常书签位置、DOM 数据格式、Canvas 布局、WebView fallback 条件或原始用户数据，不删除旧阅读器主体。
- 状态：生产调用链、回归源码及文档完成静态审查；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 任务编号校正：按实际提交先后将并行写入中的重复 task619 分别恢复为唯一的 619（DOM 脚本抽离）、620（备份 I/O worker）、621（批量合并 worker）、622（列表异步加载与分页）、623（空状态换行修正）、624（空状态回归断言修正）；本记录使用 625。历史实现与提交未回滚。
- 下一条第二类专属编号：626。

---

# 第二类专属编号 624｜修正书签空状态测试的断言层级与导入

- 日期：2026-12-26；基线 main：`5b097e5a7c5d258d260653d77e76e878e8d7765b`；承接任务 623；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：任务623新增的空状态断言仍直接比较整个源文件中的转义文本，未提取 Kotlin 字符串本体；并且使用了 assertFalse 却未导入对应 JUnit 静态断言，导致测试源码本身可能编译失败。
- 修复：显式导入 `org.junit.Assert.assertFalse`；从生产源码提取空状态字符串本体，断言其以单层 `\\n` 开始且不以双层 `\\\\n` 开始，避免源文件转义层级与运行时字符串语义混淆。
- 状态：回归源码静态复核，未运行 Gradle/JUnit/Kotlin 编译/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：625。

---

# 第二类专属编号 623｜校正书签空状态换行回归与实际字符串

- 日期：2026-12-26；基线 main：`12085000d69eca23db7f29c03daaba8eaa0997ab`；承接任务 622；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核任务622提交后发现：源文件仍保留双反斜杠+n，原因是补丁文本转义层级不正确；此前新增的测试也检查了错误的 Kotlin 字符串层级，不能证明界面实际显示换行。
- 修复：直接按字符序列将源码的两个反斜杠+n 替换为一个反斜杠+n；回归改为提取空状态字符串本体，断言它以单层 Kotlin newline escape 开始并拒绝双层转义。
- 状态：已复查源文件实际字符序列和回归源码；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：624。

---

# 第二类专属编号 622｜书签管理列表异步加载并分页呈现

- 日期：2026-12-26；基线 main：`4a064286e6773ebe4256b88c01a6f33e4c7ba9bd`；承接任务 621；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务616允许最多10,000条备份导入；虽然任务620/621已将文件 I/O、解析和批量写入移至后台，书签 Activity 的 `refresh()` 仍在主线程遍历/解码全部 SharedPreferences key、排序并为每条记录创建多个 View。导入大备份后刷新会造成 UI 卡顿和瞬时大量 View 分配。
- 修复：书签列表读取、身份 key 解码与排序移至既有单线程 Executor；主线程通过 Handler 与 list-generation fence 接收结果。列表按每页100条呈现，提供上一页/下一页，避免一次创建全部书签卡片；刷新取消旧列表 Future，Activity 销毁时递增 generation 并取消列表任务。
- 实际调用链：onCreate/onResume/导入成功/编辑/删除/清空 → refresh → worker readBookmarks/sort → main Handler generation fence → renderBookmarkList 当前页100条 → 分页导航；导出仍在同一 worker 读取全量书签，不受 UI 当前页限制。
- 回归源码：扩展 `BookmarkActivitySelectionBookmarkContractTest`，锁定异步读取、回调门禁、每页100条与分页导航。
- 状态：生产列表刷新/呈现调用链与 Activity contract 回归源码已同步；静态源码审查，验证未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：623。

---

# 第二类专属编号 621｜书签批量合并写入移出主线程

- 日期：2026-12-26；基线 main：`ff3593bb730a3909e7d9a1097f579734b866f918`；承接任务 619；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务620已把 SAF 文件读取/解析和 JSON/Markdown 导出移至 worker，但复审实际确认回调仍在主线程遍历最多10,000条记录并逐条构造 SharedPreferences Editor；大备份合并仍可能卡顿，形成“文件在后台、数据批量提交在前台”的半闭环。
- 修复：用户确认合并后，将所有书签 key 与附属 metadata 的 Editor 构造、批量 put/remove 和 apply 移入同一串行 worker；写入完成后才通过主线程生命周期/generation fence 刷新列表并显示成功。失败时显示错误，不提前报告成功；原子单 Editor 合并、相同 key 覆盖、无关 key 保留的语义不变。
- 实际调用链：解析完成 → 合并确认 → `runBookmarkIoTask` worker 批量写入 → 主线程回调 → refresh/成功提示；导入数据不再在主线程遍历。
- 回归源码：扩展 `BookmarkActivityImportContractTest`，锁定 merge loop 和 Editor.apply 位于 worker task，刷新只在成功回调执行。
- 状态：生产合并调用链与 Activity contract 回归源码已同步；静态源码复核，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：622。

---

# 第二类专属编号 620｜书签备份导入导出移出主线程并闭合 Activity 生命周期

- 日期：2026-12-26；基线 main：`023d2b19d5d8659c1c3c218a81e0bb3f45b7dd13`；承接任务 618；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：task614–616 的 SAF 书签 JSON/Markdown 导入导出已经形成可用链路，但导入文件读取与 UTF-8/JSON 解析（最多 5 MiB、10,000 条）以及导出时 SharedPreferences 遍历、序列化和 DocumentProvider 写入均直接在 Activity 主线程执行；大备份或慢速云盘/文档提供器会冻结书签管理 UI。
- 修复：统一使用 Activity 私有单线程 Executor 执行导入解析与 JSON/Markdown 导出；通过主线程 Handler 回传结果，只有 Activity 仍有效且 generation 未变化时才显示确认框/Toast。重复文件任务被串行门禁拒绝；Activity 销毁时递增 generation、取消在途 Future 并 shutdownNow，避免后台任务回调访问已销毁 Activity。
- 实际调用链：SAF result → `runBookmarkIoTask` → worker stream/codec 或 prefs/serializer/output stream → main Handler → lifecycle/generation fence → 导入合并确认或成功/失败反馈。导入确认与 SharedPreferences 原子合并仍在主线程执行；书签 key、锚点、数据格式和合并语义不变。
- 回归源码：扩展 `BookmarkActivityImportContractTest` 与 `BookmarkActivityExportContractTest`，锁定 import/export worker、主线程回调、generation/Activity 销毁门禁、Future 取消与 Executor 关闭。
- 固定上游：pinned `AllBookmarkActivity.kt` / `AllBookmarkViewModel.kt` 将文件导出放入 ViewModel 后台 execute；本地保留原生 Activity/SharedPreferences 与版本化 JSON，不复制上游 Room/DAO UI。
- 状态：生产导入/导出调用链及 Activity lifecycle 清理、两份 Activity contract 回归源码、索引/quick-start/任务登记同步；仅静态源码复核，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：621。

---

# 第二类专属编号 619｜抽离旧 WebView 视口与正文锚点脚本并接入真实回退链

- 日期：2026-12-26；基线 main：`121c2cc474e52c1442b3c140e12ee6e22ec918e4`；承接任务 618；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：旧 WebView 兼容路径的 DOM 选择器、视口快照、段落恢复与 UTF-16 文本节点定位脚本仍内嵌在 SourceBookActivity。Activity 同时承担 WebView 生命周期、文档身份 fence、异步回调与 DOM 脚本细节，旧 renderer 兼容职责尚未形成独立边界。
- 修复：新增 `LegacyReaderDomAnchorScripts`，集中生成首个可见段落快照、段落 viewport 恢复和段内 UTF-16 文本位置恢复脚本。通过 `JSONObject.quote` 安全编码段落 ID，并拒绝不符合稳定 `p:<index>:<offset>` 格式的身份及负文本偏移。
- 实际调用链：SourceBookActivity.persistReaderViewport → captureFirstVisibleParagraph；onLegacyReaderPageFinished / restoreLegacyBookmarkInWebView / restorePendingNativeFallbackViewportIfReady → restoreParagraphViewport；applyPendingHighlightPositionIfReady → restoreTextPosition。所有 WebView evaluateJavascript、章节/documentVersion/URL fence、programmatic scroll generation、持久化与失败 fallback 仍由 Activity 原样拥有。
- 回归源码：扩展 ReaderViewportSnapshotTest 覆盖脚本选择器、可见段落条件、JSON 引号、恶意 ID 拒绝、UTF-16 TreeWalker 与负偏移；更新 SourceChapterReadAloudHostContractTest 锁定 Activity 对 adapter 的真实调用。
- 兼容边界：本任务只抽离 DOM 脚本生成，不改变 HTML builder、WebView fallback 触发条件、DOM 进度/书签数据格式、净化回调、Canvas sourceLayoutMap 或上游 Legado 行为。旧 WebView 仍是按需兼容 renderer，不能删除。
- 状态：生产调用链与回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：620。

---

# 第二类专属编号 618｜校准全书高亮管理与词典 Markdown 的上游差异记录

- 日期：2026-12-26；基线 main：`df121be9a74c5a039aff6140733fd5e3c28159a7`；承接任务 617；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 审查一：task589/task603 与 02-READER-INDEX 中仍写“全书高亮管理列表未迁移”，但 task609 已新增生产 `ReaderHighlightActivity`，并在 AndroidManifest 注册；SourceBookActivity 阅读工具 action 15 可实际打开。Activity 读取共享 `ReaderSelectionHighlightStore`，支持跨书/章节搜索、摘录/备注展示、复制、备注编辑、单条删除、清空和按 source/book/chapter/index/UTF-16 位置打开；`ReaderHighlightManagementTest` 覆盖 store/manifest/菜单/Canvas 定位调用链。原边界已过期。
- 审查二：task595/quick-start 仍称 Markwon Markdown、表格与图片长按未迁移，但 task598 已引入 pinned Markwon 4.6.2 core/Glide/HTML/table 渲染，task600 已接入 AsyncDrawableSpan 图片长按 PhotoDialog；该描述已过期。
- 固定上游复核：pinned `DictDialog.kt` 的 `<md>` 分支调用 `TextView.setMarkdown(markwon, markdown, imgOnLongClickListener)`；pinned `ViewExtensions.kt` 的 `setMarkdown` 只登记 AsyncDrawableSpan 图片范围并处理图片长按，未创建 `TextViewTagHandler`。只有非 Markdown HTML 分支创建 `TextViewTagHandler`，并把 button/image onclick 分别交给 `DictRule.buttonClick`。因此“Markdown 自定义按钮回调”不是 pinned 上游支持的能力，不应作为待迁移差异，也不应自行发明 Markdown button 语法。
- 修订：同步修正 task589/603/595/600 的历史边界、第二类索引、quick-start、主登记簿和项目进度摘要；不改生产行为、不删除 WebView fallback，不改变书源规则执行。
- 状态：完成生产 Activity/manifest/菜单/回归源码与 pinned 上游方法调用静态对照；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：619。

---

# 第二类专属编号 617｜删除书签时完整清理作者、摘录与备注元数据

- 日期：2026-12-26；基线 main：`42563e530c9084efbf52aa345498243f73cf6a38`；承接任务 616；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：两条真实删除调用链均只清理部分书签字段。全书书签管理删除遗漏 `chapter_bookmark_author_$raw`；目录章节书签删除除遗漏作者外，还遗漏该书签的 `_selected_text` 摘录和 `_content` 备注。残留 key 会在删除后继续占用 SharedPreferences，并可能在相同稳定 key 再次建立时显示旧作者/摘录/备注。
- 修复：BookmarkActivity 单条删除补齐作者 metadata；SourceBookActivity 章节书签删除补齐作者、选区摘录和备注字段。保留原子 Editor 删除、既有章节索引/原文位置/native page/viewport 清理，不触碰其他书签、阅读进度或正文缓存。全量清空仍按 `chapter_bookmark_` 前缀删除，已覆盖这些 metadata。
- 实际调用链：BookmarkActivity 书签行 → 删除确认 → SharedPreferences Editor；SourceBookActivity 目录章节书签 → 删除确认 → SharedPreferences Editor。两条路径均清理同一 bookmark owner 的全部附属字段。
- 回归源码：扩展 `BookmarkActivitySelectionBookmarkContractTest` 与 `SourceBookActivityNativeBookmarkContractTest`，分别锁定管理页删除与目录删除的作者/摘录/备注及位置锚点清理。
- 状态：生产删除调用链、回归源码、第二类索引、第二类登记簿和 quick-start 已同步；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：618。

---

# 第二类专属编号 616｜书签 JSON 备份导入与导出闭环

- 新增版本化 JSON SAF 导入，整文件严格校验后确认合并；保留原 bookmarkKey 和阅读锚点，不清空未匹配的本地书签。
- 静态源码复核，未运行验证。

---

# 第二类专属登记簿｜当前索引最新 636

> 当前任务顺序与下一专属编号以仓库根目录 `02-READER-INDEX.md` 为准；最新详细记录见 `docs/task-registers/02-READER-636.md`。


---

# 第二类专属编号 611｜替换规则 @js 预览上下文词法识别修正

- 修正自由 book/chapter 上下文引用检测；成员属性、对象键、字符串/注释/正则字面量不再误报，模板插值中的自由引用仍被拒绝。
- 回归覆盖合法属性与对象键、字符串/注释/正则字面量、模板插值和真正上下文访问；仅静态审查，NOT RUN。

---

# 第二类专属登记簿｜当前索引最新 611

> 当前任务顺序与下一专属编号以仓库根目录 `02-READER-INDEX.md` 为准；最新详细记录见 `docs/task-registers/02-READER-611.md`。

---

# 第二类专属编号 467｜为 Canvas 阅读器补齐 TalkBack 翻页动作

- 日期：2026-12-24；基线 main `92218670190ad5b2ae592b4612891dd9629bfde9`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务 466 已让 TalkBack 读取正文，但 View 仍未向无障碍服务声明可滚动状态、页范围或标准滚动动作；读屏用户只能听当前页描述，无法通过 TalkBack 的标准“向前/向后滚动”手势翻页。
- 修复：Canvas View 的无障碍节点公开当前页范围（RangeInfo）、可滚动状态和仅在确实存在前/后内容时出现的标准 `ACTION_SCROLL_FORWARD/BACKWARD`。动作复用既有 `nextPage()/previousPage()`，因此普通分页和连续滚动均走原有翻页/滚动逻辑；连续滚动边界按实际 viewport 与总内容高度判断，不误报可滚动方向。
- 事件：当无障碍焦点位于阅读器且当前章节位置发生变化时发送 `TYPE_VIEW_SCROLLED`，让 TalkBack 重新读取更新后的章节/页码/可见正文；首次发布章节不发送伪滚动事件。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定标准节点动作、页范围、连续滚动边界判断和焦点滚动事件。
- 上游边界：固定上游 `PageView.kt` / `TextPage.kt` 仍提供阅读页与 measured page 语义；此处为 Android View/Accessibility host 补充，不修改上游分页或章节 UTF-16 坐标契约。
- 边界：这补齐阅读器级前后翻页的 TalkBack 标准动作，不代表链接、按钮、评论、图片的独立虚拟节点和焦点导航已完成；WebView fallback 保留，不删除旧 renderer。
- 状态：生产代码、源码契约、第二类索引、quick-start 和专属登记簿同步；静态调用链审查。未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 468。


# 第二类专属登记簿｜当前索引最新 467

> 当前任务顺序与下一专属编号以仓库根目录 `02-READER-INDEX.md` 为准；最新详细记录见 `docs/task-registers/02-READER-467.md`，上一项 466 见对应任务文件。此登记簿下方保留较早历史条目，不能将旧标题误读为当前编号。

# 第二类专属编号 466｜Canvas 阅读正文接入 TalkBack 无障碍描述

- 日期：2026-12-24；基线 main `a20847c9d8500aeb4777900ecc24b63fa5d62b3a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：旧 WebView 的 DOM 文本天然进入 Android 无障碍树；Canvas `LegadoPageReaderView` 虽可聚焦，但 `contentDescription` 仅播报“第几页/共几页”，屏幕阅读器无法读取页面正文。旧阅读器与 Canvas 的正文交互迁移尚未达到无障碍等价。
- 修复：新增有界 `LegadoPageAccessibilityDescription`，组合章节标题、页码和实际可见行文本；连续滚动按 viewport 与测量行几何只提取当前可见行，双页按 chapter UTF-16 顺序排序；空白/图片行和按钮标签提供可读回退。描述长度限制 4000 UTF-16 单元且不会截断代理对。
- 更新时机：章节提交/清空、离散页切换，以及连续滚动的拖动/惯性滚动都刷新描述；连续滚动即使页索引不变、可见行变化也会更新，且仅在描述变化时写入 View。
- 回归源码：新增 JVM helper 测试覆盖章节/页码/正文、空章节、空白行、页码钳制和代理对安全截断；扩展 Canvas reader contract 锁定可见行几何、按钮标签与实时描述接线。
- 边界：这补齐 Canvas 主 View 的正文可朗读文本，不等于完整 WebView 无障碍树等价；链接、图片替代文本、评论/书评及按钮的独立虚拟节点/焦点操作仍需后续迁移。WebView fallback 保留，不删除旧 renderer。
- 状态：生产代码与回归源码、第二类索引、quick-start、任务登记簿和项目清单已同步；仅静态源码/调用链审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 467。


# 第二类专属编号 452｜净化脚本使用真实章节 URL

- 日期：2026-12-24；基于 main `45df1d65a2c9d112bf34b3d3dc7d9fafcdfa1c93`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：懒 WebView 以 `https://reader.invalid/<documentVersion>/` 作为 `loadDataWithBaseURL` base；onPageFinished 原先把回调的 synthetic URL 传给 BadcatPurificationUrlPolicy，导致 file/relative chapter 也可能被误判为 HTTP(S)，与 native fallback gate 使用的 currentChapterUrl 不一致。
- 修复：新增 `latestReaderSourceUrl` 并在每次创建 document 时捕获真实 currentChapterUrl；通过现有 URL/documentVersion fence 的 onPageFinished 将该真实 URL 传给 purification adapter。synthetic base 保留给 WebView origin，不再用于来源策略。
- 回归：新增 contract test 断言真实 URL 捕获和 adapter 参数，禁止传入 synthetic `url.orEmpty()`。
- 状态：生产回调链与源码契约已更新；静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。下一条第二类专属编号 453。

# 第二类专属编号 451｜清理朗读高亮中的已退役段落 renderer 注释

- 日期：2026-12-24；基于 main `c25226c7974a3c9f5ebf64d7c0fc920d9493d5b7`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 450。
- 根因：任务 438 已删除独立 RecyclerView 段落 renderer，但 `SourceChapterActivity.applyReadAloudHighlight()` 仍把 Canvas 与“optional paragraph renderer”并列描述，容易误导维护者认为第二套 renderer 仍存在。
- 修复：将注释收敛为 Canvas 是当前原生高亮 owner；不改高亮分支、进度同步、WebView fallback 或朗读行为。
- 回归：扩展 `SourceChapterReadAloudHostContractTest.nativeReadAloudHighlightsDoNotDependOnTheLegacyWebViewDocument`，禁止 Activity 阅读器代码重新出现已退役 renderer 注释。
- 上游边界：固定上游 `ReadBookActivity/ReadView` 仍是 Legado 正文宿主；本次只清理 Badcat 已退役实现的陈旧描述，不改上游分页/朗读语义。
- 状态：生产注释、源码契约和第二类状态文档同步；完成静态源码复核。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。WebView fallback 保留。下一条第二类专属编号 452。

# 第二类专属编号 449｜Canvas 相对链接与目录跳章

- 日期：2026-12-24；基于 main `34c48befdd74cf7d10115eb5aecc4a6255b05513`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Canvas 链接回调只接受绝对 HTTP(S) scheme；Legado HTML 的相对章节链接没有 scheme，会被拦截；匹配目录的章节链接也没有复用当前阅读器目录导航。
- 修复：新增纯 Kotlin `LegadoPageLinkTargetResolver`，以当前章节 URL 解析相对、协议相对和绝对链接；只允许有效 HTTP(S) host 且拒绝 userInfo。Activity 先将解析后的 document URL 与目录非 volume 章节匹配，命中则 `loadChapterAt`，否则外部 HTTP(S) 交给 ACTION_VIEW。fragment 保留；同文档 fragment 目前给出明确“不支持锚点定位”提示，不伪造滚动实现。
- 回归：新增 resolver JVM tests（relative/protocol-relative/fragment/credential/file/content/javascript/malformed）和 Activity 接线契约。
- 状态：生产链接调用链与测试源码已更新；静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。下一条第二类专属编号 450。

# 第二类专属编号 448｜Badcat DOM 净化脚本 fallback 门禁

- 日期：2026-12-24；基于 main `e74c4e82f1639efa9e9cacf65811c45a2ae9a335`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Canvas 原生阅读路径不经过 WebView `onPageFinished`，因此启用的 Badcat 任意 DOM 注入脚本会被跳过，造成旧阅读器净化行为丢失。
- 修复：新增 `BadcatPurificationUrlPolicy.requiresWebViewForPage` 与 `BadcatWebViewPurificationAdapter.requiresWebViewForUrl`，复用既有 script-enabled + HTTP(S) URL policy；`scheduleNativePageLayout` 在 CSS/native layout 前检查，需执行脚本时调用 `restorePendingNativeFallbackViewportIfReady()`，确保懒创建 WebView、加载 HTML 并由原 onPageFinished adapter 注入。
- 边界：只保障已验证的 Badcat page-injection script 不被 Canvas 静默绕过；AdMark `markRules` 仍为 opaque data，本任务未执行其 DOM 删除语义，也不宣称已实现。WebView fallback 继续保留。
- 回归：新增纯 JVM policy tests 与 Activity→adapter→fallback 源码契约；静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。下一条第二类专属编号 449。

# 第二类专属编号 447｜按显示开关过滤图片尺寸请求

- 日期：2026-12-24；基于 main `0f8bc2b883bdbdb7135d56b1d1cea0f178dacb45`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Activity 无条件把章节标题图和所有正文 HTML 图片加入 imageSources；LayoutInputResolver 只要 enableImage 或 showTitleImage 就遍历整个列表，调用 pinned ImageProvider.getImageSize（内部先 cacheImage）。关闭正文图片但保留标题图时，正文图片仍会下载/缓存；隐藏标题时也可能下载标题图。
- 修复：visibleImageSources 按 showTitle && showTitleImage 与 enableImage 分别过滤，保持 title-first 顺序和稳定去重；Activity 只传入可见资源，titleImageSource 也按两个标题开关门禁。修正 resolver 文件头关于“不下载/不缓存”的错误注释。
- 回归：新增 visibleImageSources 单测覆盖开关组合、隐藏标题、空源与去重；新增 Activity→resolver 源码接线契约。
- 状态：生产调用链、单测、接线契约和文档已修改；静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。下一条第二类专属编号 448。

# 第二类专属编号 446｜章节加载生命周期测试的函数体提取断言修正

- 日期：2026-12-24；基于 main `bec9a48a7523a370f7a07dac4e38e77941b0fd70`；承接任务 445。
- 复核任务444新增测试时发现：loadChapterAt 提取结果包含参数声明，直接断言整个字符串以函数体内生命周期 guard 开头会恒失败。
- 修复：测试先以函数体分隔符 `    ) {\n` 提取 loadBody，再对入口、stale worker 和最终 completion 分支执行断言；生产代码不变。
- 状态：源码契约静态复核完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。下一条第二类专属编号 447。

# 第二类专属编号 445｜章节加载生命周期回归测试源码兼容修正

- 日期：2026-12-24；基于 main `1b3bd2083cc57026061e7d864998c8d5778f6f6c`；承接任务 444。
- 静态复审任务444新增源码契约时发现测试本身误用 Kotlin `String.substringAfter`：把 Int 起始偏移传给第二参数（该参数是 missingDelimiterValue:String），会导致测试源码编译失败。
- 修复为先用 `substring(index)` 截取起始范围，再执行 `substringAfter`；断言目标仍覆盖 loadChapterAt 的最终 mainHandler completion，不改生产行为。
- 状态：测试源码静态复核完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。下一条第二类专属编号 446。

# 第二类专属编号 444｜异步章节加载完成回调的销毁门禁

- 日期：2026-12-24；基于 main `ce937048c5c75ba68e5d22b0d4ae59a1c31c308a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 443。
- 根因：任务 443 已保护朗读请求排队入口与执行回调，但请求进入 `loadChapterAt` 后仍有 worker → mainHandler 完成路径：Activity destroyed 时原逻辑会主动调用 `onLoaded(null)`；章节请求被更新代替时，stale worker callback 也只检查 request generation，可能在 Activity teardown 后触发外部朗读回调。
- 修复：loadChapterAt 入口拒绝 finishing/destroyed 请求；stale worker 回调仅在 Activity 仍 active 且朗读请求仍有效时回调；最终 mainHandler 完成回调在 finishing/destroyed 时直接退出，不再调用外部回调；章节被新请求取代时只向仍有效的 host 请求返回 null。
- 数据/状态：保留正常运行中的章节切换、失败/越界回调和 request-generation 取消语义；Activity teardown 不再向已 detach 的 ReadAloudSession 派发迟到回调。
- 回归：新增 `readAloudChapterLoadCompletionDoesNotCallbackAfterShutdown`，覆盖入口门禁、stale worker callback 和最终 completion callback。
- 状态：生产调用链、源码契约与第二类文档同步；静态审查完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。下一条第二类专属编号 445。

# 第二类专属编号 443｜朗读与进度排队回调的 Activity 生命周期门禁

- 日期：2026-12-24；基于 main `e3115d04ec5bda6e72de8b994da79770b3aa2a96`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 442。
- 根因：WebView callback 生命周期门禁已覆盖 DOM/书签/朗读/fallback 的 evaluateJavascript 与 post，但 ReadAloudReaderHost 的 chapter/visible chapter 请求、同步进度、延迟高亮清理/状态更新仍可能在 Activity finishing/destroyed 后访问 UI；SeekBar 的 WebView scroll post 也可能在章节切换或销毁后操作旧 WebView。
- 修复：朗读请求入口与 mainHandler 回调均检查 finishing/destroyed；脱离或销毁后不再回调外部 onLoaded 或驱动章节切换。Canvas/DOM 朗读进度、高亮、清理与状态 UI 回调增加生命周期门禁。SeekBar legacy WebView 滚动捕获 documentVersion/chapterUrl，并在 post 执行时复核 Activity、body 初始化和当前 WebView URL。
- 上游边界：固定上游 ReadBookActivity 以 lifecycleScope 管理异步任务，并在 onDestroy 清理 TTS/ReadView；Badcat 自定义 ReadAloudReaderHost 与 Handler/EventBus 需在宿主侧补等价生命周期 fence。本次不改变分页和朗读语义。
- 回归：新增 `readAloudAndSeekCallbacksAreFencedAfterActivityShutdown`，覆盖 chapter/visible request、sync/highlight/clear/status、SeekBar post 的生命周期及章节身份门禁。
- 状态：生产代码、源码契约和第二类状态文档同步；静态审查完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。下一条第二类专属编号 444。

# 第二类专属编号 442｜HighlightSpacing metric-style 行高/基线一致性

- 日期：2026-12-24；基于 main `f6ea9714301993d236d1c06aa3d0dce590c82b23`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `HighlightSpacing.resolve` 在 `style.changesTextMetrics` run 上用 styled paint + ink bounds 写入 `Insets.textAscent/textDescent`；本地 `LegadoPageParagraphLayoutProducer.prepareHighlightedParagraph` 只在 `resolvedFontSize != null` 时填充 `fontMetricsByUtf16`，letterSpacing-only metric spans 被漏掉。
- 修复：按 `style.changesTextMetrics` 统一采集每个 UTF-16 code point 的 styled ascent/descent，供 ZhLayout 与 StaticLayout 的逐行 lineTop/base/bottom 计算。保持原宽度覆盖、标点压缩、列坐标与 source map 不变。
- 回归：扩展 coordinator contract 断言使用完整 metric-style predicate；新增 ZhLayout letterSpacing metric highlight 的行边界、正文拼接与 UTF-16 连续性 Android instrumentation 用例；既有 fontSize 高度测试保留。
- 状态：源码和回归已更新，静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。下一条第二类专属编号 443。

# 第二类专属编号 441｜Activity finishing 阶段保留最后一次 DOM 视口持久化

- 日期：2026-12-24；基于 main `24caa988142fd465e7b22ed06444ddedbf8847f7`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 440。
- 复审发现：任务 440 将 `persistReaderViewport()` 的 evaluateJavascript 完成回调也设置为 finishing/destroyed 均退出。Activity 的 onPause 会同步保存旧 scrollY 并发起最后一次 DOM paragraph anchor/offset 采集；若 finishing 标志先于 JS callback，过度门禁会丢弃最后一份锚点快照，降低进程重建后的视口恢复精度。
- 修复：仅对真正 `isDestroyed` 或 WebView 未初始化的回调退出；Activity finishing 但尚未销毁时，允许该回调完成纯 SharedPreferences 持久化。onPageFinished、书签恢复、朗读高亮、fallback 视口恢复和 UI/滚动回调仍保持 finishing/destroyed 门禁。
- 回归：扩展 `legacyWebViewCallbacksCannotTouchViewsAfterActivityDestruction`，断言 viewport callback 先检查 destroyed/body 初始化，而不是 finishing；同时保留其它 WebView/UI callback 的 finishing/destroyed 断言。
- 状态：生产代码、源码契约和第二类文档同步；GitHub 静态复审完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。下一条第二类专属编号 442。

# 第二类专属编号 440｜延迟 WebView 回调的销毁生命周期门禁

- 日期：2026-12-24；基于 main `35830f6f50f19d2f9236a4c1bc58a64f7e2f2408`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 439。
- 根因：任务 439 将 WebView 改为按需实例化并在 onDestroy stopLoading/destroy，但旧 WebViewClient 的 onPageFinished、内部 post/evaluateJavascript 完成回调，以及书签/视口/朗读/fallback 回调仍可能在 Activity finishing/destroyed 后继续读取 WebView URL/状态、写入进度或访问 UI。documentVersion/URL fence 只能识别章节切换，不能识别 Activity 生命周期结束。
- 修复：onPageFinished 入口在调用净化适配器前检查 Activity 生命周期；所有可能触碰 WebView 的延迟 post/evaluateJavascript 回调先检查 isFinishing/isDestroyed，必要时再次检查 body 初始化。音量翻页的 WebView post 任务执行前也检查 Activity 生命周期和 body 初始化。保留已有 documentVersion、章节 URL、WebView URL 与 scroll-generation fence。
- 回归：新增 `legacyWebViewCallbacksCannotTouchViewsAfterActivityDestruction`，覆盖净化回调前门禁、页面完成后的 post/evaluateJavascript、viewport persist、bookmark restore、native fallback restore 与音量翻页排队任务。
- 上游边界：固定上游 `TextChapterLayout`（`330e606c4d57e08adc056ff8ab7a4132c784da9`）以协程布局生命周期和章节模型管理分页；Badcat 的 WebView fallback 是本地兼容路径，故本任务只强化宿主 Activity 生命周期终止后的回调隔离，不修改 Legado 页面布局语义。
- 状态：生产代码、源码契约和第二类状态文档同步；完成 GitHub 源码静态审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。下一条第二类专属编号 441。

# 第二类专属编号 439｜WebView fallback 延迟实例化

- 日期：2026-12-24；基于 main `15fc3d7add30cba76a989cb73cd62ee0dca02cce`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`；承接任务 438。
- 根因：Canvas 已是常规阅读路径且 WebView 文档仅在 fallback 时加载，但 WebView 对象仍在 onCreate 无条件构造、挂入 readerContent；正常阅读仍承担 WebView 初始化/内存开销。
- 修复：将完整 WebView 子类、设置、滚动监听、WebViewClient 和净化 onPageFinished 接入迁入 createLegacyReaderWebView()；readerContent 初始只添加 Canvas View。ensureLegacyReaderDocumentLoaded() 先幂等创建 WebView，再走原 ReaderCssDocument HTML builder。native 成功路径不创建 WebView。
- 生命周期/状态：对 lazy body/readerScroll 访问加初始化保护；旧书签跳转触发 fallback 创建；Canvas 音量翻页不依赖 WebView；seek 在无 renderer 的过渡态复位 scroll state；主题/进度/滚动保存只访问已创建 WebView；onDestroy 停止并销毁已创建 WebView。
- 兼容：保留 WebView JavaScript/file/content access 限制、DOM 锚点恢复、历史 scrollY/书签、WebView purification callback；不删除 fallback。
- 回归：新增 legacyWebViewIsCreatedOnlyForNativeFallback 源码契约测试；静态调用链审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。下一条第二类专属编号 440。

# 第二类专属编号 438｜退役实验 RecyclerView 段落 renderer

- 日期：2026-12-24；基于 main `244bb2f81bec819e67cdf775755b4d36aa330373`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`；承接任务 430–437。
- 根因：任务 430 已把历史段落模式偏好映射为 Canvas `PageAnim.scrollPageAnim`，但 Activity 仍创建隐藏 RecyclerView/ReaderParagraphAdapter，保留不可达的 enter/exit、DOM 锚点、滚动、进度、书签和朗读分支；这些死代码继续增加状态所有权与回归维护成本。
- 修复：从 SourceChapterActivity 删除 RecyclerView 初始化/布局、段落 adapter 状态、段落 renderer 进度与 seek/音量/书签/朗读分支、无调用者的段落模式切换与视口恢复函数。移除 ReaderParagraphAdapter、ReaderParagraphItems、ReaderParagraphPosition、ParagraphModeCompatibility 及其专用测试。历史 preference key 不变，仍在原生布局请求中选择 Canvas 连续滚动。
- 兼容边界：保留 native UTF-16 paragraph anchor、WebView DOM paragraph ID 的旧书签/视口兼容、按需 WebView fallback、HTML/CSS builder、朗读 DOM fallback 和 WebView purification 回调；本任务不代表旧 WebView 已可删除。
- 回归：更新 SourceChapterReadAloudHostContractTest，验证旧 RecyclerView renderer 不再进入 Activity 调用链、历史偏好继续映射 Canvas、原生/DOM 朗读和进度/书签路径保持分流；保留现有旧书签 source UTF-16 映射与 WebView fallback 身份门禁用例。
- 状态：生产调用链与回归源码已修改，静态源码审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 439。

# 第二类专属编号 437｜CSS profile 到原生 HTML 列模型端到端回归

- 日期：2026-12-24；基于 main `06bf465c89897059eabd4bc90962d29f4ee8f1b0`；承接任务 435/434。
- 缺口：任务 434/435 分别覆盖 native CSS 投影、CSS span 与 TextPaint，但缺少一个测试把真实 profile selector、ReaderCssDocument 输出、additionalCss 解析、StaticLayout 测量及最终 LegadoPageHtmlColumn 连接起来，不能仅凭分层测试证明 profile 到 Canvas column 的整条链闭合。
- 修复：新增 instrumentation 集成用例：从 `.reader-paragraph` profile 规则经 `ReaderCssDocument.renderNativeRules` 生成 CSS，交给 `LegadoPageHtmlSpannedParser.parseWithSourceMap(additionalCss)`，再传入 `LegadoPageHtmlLayoutProducer.produce(parsedOverride)`；断言最终 HTML column 捕获 wordSpacingPx 与 fontFeatureSettings，且 sourceLayoutMap 正反映射保持原始 UTF-16 位置。
- 边界：只增加真实调用链的回归覆盖，不改变生产逻辑；测试尚未运行，不能宣称运行时通过。
- 状态：端到端 instrumentation 源码已补并完成静态审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号为 438。

# 第二类专属编号 436｜HTML parser Kotlin 正则转义修正

- 日期：2026-12-24；基于 main `e074154f7c4f6af6e6753101747c40af358b3ad7`；承接任务 435。
- 根因：任务 435 的 parser 编辑中，三个普通 Kotlin 字符串内的正则 `\\s` 被误降为单反斜杠 `\s`，使 Kotlin 普通字符串出现非法转义并阻断编译；新加入的三引号 raw regex 使用单反斜杠则是正确的，不能一概替换。
- 修复：只恢复 HTML closing-tag 与 attribute 正则普通字符串的双反斜杠；保留 font-feature-settings raw regex 的单反斜杠。新增源码契约锁定普通 Kotlin 字符串与 raw regex 的不同转义规则，避免后续自动编辑再次破坏。
- 回归：新增 ReaderCssDocumentTest 检查三个普通字符串正则含 Kotlin escaped whitespace，并拒绝单反斜杠错误形态。
- 状态：生产 parser 转义已修正，源码契约已补，完成静态逐行检查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号为 437。

# 第二类专属编号 435｜原生 CSS font-feature-settings 映射到 TextPaint

- 日期：2026-12-24；基于 main `65919500ad2b803f39cdd68b15bfe91f38d9e8aa`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 434。
- 根因：Reader CSS profiles 的 WebView allowedProperties 接受 OpenType `font-feature-settings`，但 native allowlist 未接受；HTML parser 虽有 CssFontFeatureSpan（服务 font-variant），却没有解析直接 font-feature-settings 声明。合法的字体特性规则因此导致 native CSS projection 失败或无法进入 native span。
- 修复：把 `font-feature-settings` 纳入 profile/native allowlist；复用现有 CssFontFeatureSpan，解析 `normal` 或最多 16 个四字符 ASCII OpenType tag，支持默认值、on/off、0–65535 整数，拒绝重复 tag、非法 tag、超界值及任意函数表达式。measure/draw 共用同一 apply 逻辑；normal 在两个阶段都清空 feature settings，避免 metric mismatch。现有 TextPaintMetrics、HTML columns、Canvas draw 已传递 fontFeatureSettings，无需新平行模型。
- 上游/调用链：沿现有 `CssFontFeatureSpan → TextPaint.fontFeatureSettings → LegadoPageTextPaintMetrics → LegadoPageHtmlColumn → LegadoPageReaderView` 真实链路接通，不创建 helper-only 路径；sourceLayoutMap 不变。
- 回归：新增 native CSS projection 单测与 parser instrumentation，覆盖合法 feature tags、on/off 规范化、normal 的 measure/draw 一致、source offset 保持及非法/重复/超界值 fail-closed。
- 边界：仅支持安全子集 OpenType tags；其他 CSS 仍按原 fail-closed WebView fallback，不删除 WebView。
- 状态：生产 allowlist/parser/span 与 unit/instrumentation 源码已补；静态审查完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号为 436。

# 第二类专属编号 434｜原生 CSS word-spacing 迁移到 TextPaint

- 日期：2026-12-24；基于 main `8ca5a57f82a399787dd8f31a905ba619e4307536`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 433。
- 根因：CSS profile 的 WebView 安全白名单已经接受 `word-spacing`，但 `ReaderCssDocument.renderNativeRules` 的 native allowlist 和 `LegadoPageHtmlSpannedParser.CssSpanSpec` 都不支持该属性；合法的阅读 CSS 因此让整个 native CSS projection 返回 null，章节被迫退回 WebView。下游 HTML layout/paint metrics、Canvas draw/highlight 已具备 API26+ wordSpacing 采集与应用能力。
- 修复：将 word-spacing 加入 native profile 投影；CSS span parser 支持 `normal`、有界 px/pt/em、零值，并通过双阶段 MetricAffectingSpan 同时设置 measure/draw TextPaint.wordSpacing；em 在最终字体尺寸上计算。超限、calc 等不支持值仍 fail-closed，不伪造布局。现有 sourceLayoutMap 不变。
- 上游/调用链：复用 Android API26+ TextPaint.wordSpacing 与现有 LegadoPageHtmlLayoutProducer/LegadoPageReaderView wordSpacing metrics 管线，接通 CSS profile → native CSS sanitizer → CSS span → StaticLayout measurement → Canvas draw。
- 回归：新增 native CSS 投影单测；新增 instrumentation 覆盖 px/em/normal 的 TextPaint 结果、font-size 顺序、source offset 保持与 calc fail-closed。
- 边界：仅补齐 word-spacing；其他未建模 CSS 仍走原 WebView fallback。本任务不删除 WebView，也不声称 CSS 全量兼容。
- 状态：生产 CSS allowlist/parser span 与 unit/instrumentation 源码已补；静态审查完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号为 435。

# 第二类专属编号 433｜旧书签回退后即时保留 Canvas 可接管视口锚点

- 日期：2026-12-24；基于 main `36a4fb57894aa657d1ea39ca43330c1c15ca8aeb`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 432。
- 根因：任务 432 已将 WebView DOM paragraph ID/offset 持久化并让 Canvas 优先映射，但 DOM 查询是异步回调；旧 scrollY 书签恢复后若用户立即触发字体/主题/尺寸重排，Canvas 可能在 preferences 写入完成前开始布局，导致本次进程内仍没有可用 pending anchor。onPageFinished 的 scrollY 恢复分支此前也未主动保存恢复后的 DOM viewport。
- 修复：当前章节的 `persistReaderViewport` 回调解析到稳定快照后，先同步更新 Activity 的 `pendingViewportItemId/pendingViewportOffsetPx`，再写 SharedPreferences；onPageFinished 完成 bookmark/scrollY 恢复后调用 `saveCurrentScrollPosition()`，旧书签直接回退滚动后同样立即保存当前位置。这样后续 Canvas rerender 无需等待磁盘异步写入即可消费当前章节锚点。
- 回归：扩展书签契约，锁定 viewport snapshot callback 同时更新 pending 内存状态；锁定 fallback scroll restore 后触发保存，确保异步持久化前 Canvas 仍能接管。
- 边界：不改变书签数据格式、不把 scrollY 转成伪 UTF-16、不删除 WebView fallback；历史旧书签仍由 WebView 首次恢复，之后才迁入 Canvas 锚点。
- 状态：生产状态/异步回调与回归契约已补；静态源码审查完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号为 434。

# 第二类专属编号 432｜书签锚点迁移与旧 scrollY 兼容回退

- 日期：2026-12-24；基于 main `d051699f3331efffc6be4801b023c9b811484e7f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 431。
- 根因：旧 WebView 书签只保存 scrollY，并把 `_native_page` 写成 -1；Canvas 跳转却把缺失的 `_native_page` 默认成 scrollY，导致旧像素偏移被误当页码并 clamp 到错误页面。WebView 保存书签时也未把 DOM paragraph ID/viewport offset 写入 bookmark key，无法在新 Canvas 可映射时接管。
- 修复：WebView fallback 保存书签后，按当前 documentVersion/URL/加载完成门禁异步持久化稳定 paragraph ID 与 viewport offset；跳转时优先用 bookmark UTF-16 或 paragraph ID 映射 Canvas source/layout position。明确区分缺失 native page（-1）与真实页码；没有可映射锚点的旧 scrollY 书签，按需切换到 WebView fallback 并使用原 scrollY/DOM 锚点恢复，不再将 scrollY 解释为页码。恢复 fallback 时显式恢复 WebView 可见性，保留文档 URL 与 generation 回调门禁。
- 上游/兼容边界：Legado 正常阅读状态以章节 source/layout position 表示；Badcat 历史书签采用 WebView scrollY。迁移优先使用 DOM paragraph ID 转 source UTF-16；只有旧记录确实没有锚点时才保留 WebView scrollY 兼容路径。
- 回归：扩展 Activity 契约，锁定 WebView bookmark anchor 持久化、native page 缺失值为 -1、paragraph ID 到 source 位置映射、旧 scrollY 走 fallback、fallback 文档可见性及 URL 门禁。
- 边界：不删除 WebView、旧 HTML/CSS、DOM 朗读高亮或第四类 purification 依赖；旧 scrollY 书签仍需 WebView fallback，不能宣称历史书签已全部原生化。
- 状态：书签保存/跳转/按需 fallback 调用链、Activity 源码契约、第二类索引/登记簿/快速启动/构建状态/项目清单已同步；静态审查完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号为 433。

# 第二类专属编号 431｜Canvas 接管旧 WebView 视口锚点与像素偏移

- 日期：2026-12-24；基于 main `175fac76313b74eda257d2bc2424fad15ea6cb15`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 430。
- 根因：Canvas 成功布局后的初始恢复只读取 `nativeScrollPositionKey` 与旧页码；旧 WebView fallback 保存的稳定 DOM 段落 ID（`_viewport_item`）和 viewport pixel offset（`_viewport_offset`）未被 Canvas 接管路径读取。章节从旧 fallback 切换到 Canvas 时，若没有原生 UTF-16 进度 key，会回到默认页，丢失旧阅读位置。
- 修复：布局提交时按 source/book/chapter 对应的视口 key 读取旧 DOM item ID；通过当前章节的 `ReadAloudTextMap.paragraphs(expectedText)` 精确解析为 source UTF-16 起点；原生保存的 UTF-16 位置优先，旧 DOM 锚点只作为兼容回退。连续滚动模式通过 sourceLayoutMap 映射后，连同持久化 viewport pixel offset 调用 `showLayoutPosition`；离散分页仍按 source position 选择包含页。成功恢复后清空内存 pending anchor，持久化数据保留。
- 上游对照：固定上游章节位置以正文坐标/布局位置驱动分页；Badcat 的旧 WebView 位置以 DOM paragraph ID 与 viewport offset 表示，因此迁移时必须通过相同章节文本的 ReadAloudTextMap 转换，不直接把 WebView scrollY 当作 Canvas 坐标。
- 回归：扩展 Activity 源码契约，锁定旧 DOM ID → UTF-16 → sourceLayoutMap → Canvas layout position 的真实接线与 offset 恢复；补充段落 ID 与 UTF-16 起点一致性单元断言。
- 边界：只关闭旧 WebView 视口状态切换到 Canvas 时的位置丢失；不删除 WebView fallback、DOM 朗读高亮、CSS/HTML 兼容或第四类净化依赖，不宣称新旧阅读器整体等价。
- 状态：生产恢复调用链、Activity 源码契约、ReadAloudTextMap 单元断言和第二类文档已同步；静态源码审查完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号为 432。

# 第二类专属编号 430｜实验段落模式迁入原生 Canvas 连续滚动

- 日期：2026-12-24；基于 main `67416b59a8374ccbe434b6683a870a8c64b03dfb`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 429。
- 根因：历史 `KEY_PARAGRAPH_MODE` 会把章节从 Canvas 主 renderer 切换到独立 `ReaderParagraphAdapter + RecyclerView`，造成第二套正文测量、图片、进度、书签和朗读状态路径；该 renderer 与 Canvas 的完整 CSS/资源/高亮能力不一致，且仍有 DOM 锚点兼容分支。
- 修复：保留原 SharedPreferences key，避免用户设置丢失；将其语义改为“连续滚动阅读模式”，在实际 Canvas 布局请求中把有效 PageAnim 设为 pinned Legado 已支持的 `PageAnim.scrollPageAnim`。Canvas 支持的所有模式现在都发布到 `LegadoPageReaderView`，不再因该偏好跳过 Canvas 或启用独立 RecyclerView；若 Canvas 对当前章节 fail-closed，仍按既有门禁进入 WebView fallback。
- 上游对照：固定上游 `ReadBookActivity` 的 `PageAnim.scrollPageAnim` 是正式阅读模式；上游段落阅读模式仍是独立 ParagraphReadView。本任务只把 Badcat 的实验偏好映射到原生 Canvas 连续滚动，不声称实现了上游 ParagraphReadView 的全部专属交互，也不改变上游正文模型/章节定位。
- 回归：将原“实验段落 renderer 可激活”源码契约改为锁定旧 preference key 兼容、Canvas 连续滚动模式覆盖、Canvas 主 renderer 不受 paragraph flag 阻断、模式切换重排由 Canvas 接管。
- 边界：ReaderParagraphAdapter 及其旧代码暂留待完整调用链复核/删除；本任务未删除 WebView、HTML/CSS fallback、DOM bookmark/朗读兼容或第四类 WebView purification 依赖。WebView 仍是原生布局不支持时的实际 fallback，不能宣布新旧阅读器等价或退役完成。
- 状态：生产 Activity 与设置 UI、源码契约和第二类索引/登记簿/快速启动/构建状态/项目清单已同步；完成静态源码审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号为 431。

# 第二类专属编号 429｜Canvas 布局与 fallback 章节身份改为精确快照

- 日期：2026-12-24；基于 main `5fc2e9ff98b3f3832b19bcd8d47824f932876d83`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 428。
- 根因：任务 428 关闭了段落 renderer 的正文/图片锚点 hash 身份碰撞，但 Canvas 布局仍用正文/标题 hash 和 bodyBlocks hash 校验异步请求；Canvas 已发布布局的持久化身份也保存正文/标题 hash。原生布局失败后待恢复的 fallback viewport 另用正文 hash 判断章节是否仍匹配。哈希碰撞会使旧 Canvas 结果或旧 fallback 视口状态被误认为当前章节。
- 修复：Canvas 布局请求的 current predicate 改为正文、标题字符串精确相等，bodyBlocks 与当前 ProcessedBookContent.textList 使用 List 精确相等；发布成功时保存正文 String、正文块 List、标题 String 快照，持久化身份 helper 逐项精确比较。待恢复 fallback viewport 同样保存/比较正文 String 快照。所有布局失效/销毁路径同步清空新快照字段。
- 上游对照：固定上游 `ReadBookActivity` 以当前 `TextChapter`/BookChapter 模型执行同步布局与状态提交；Badcat Canvas 使用异步布局 job 与延迟 fallback viewport，因此必须用本地不可变快照保护异步结果，不改变上游章节内容或分页契约。
- 回归：扩展 `nativeReaderPositionPersistenceIsBoundToChapterIdentityAndSourceOffsets`，锁定 Canvas 正文/正文块/标题精确身份、请求 current predicate 的精确 List 比较，以及 fallback viewport 精确正文快照，防止重新引入 hash 身份。
- 边界：只消除 Canvas 布局发布/持久化及 fallback viewport 的章节哈希碰撞窗口；不删除 WebView fallback、段落 renderer 或第四类净化依赖，不宣称新旧阅读器等价。
- 状态：生产调用链、Activity 源码契约、第二类索引/登记簿、快速启动、构建状态和项目完成清单已同步；完成 GitHub 源码静态复核。Gradle/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。
- 下一条第二类专属编号为 430。


# 第二类专属编号 428｜段落 renderer 章节身份改为无碰撞精确快照

- 日期：2026-12-24；基于 main `e6d63a6be11e5eec458b203dee7d8cb17ef79e50`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 427。
- 根因：任务 427 已把 source/book/chapter/stable index 与正文、图片锚点纳入回调身份，但正文和图片锚点只比较 Kotlin `hashCode()`。哈希不是唯一身份；不同正文或不同图片锚点列表存在碰撞可能，可能让同 URL/目录项的旧段落回调错误通过身份门禁。
- 修复：DOM 锚点读取、进入段落模式的进度 post、视口恢复 post 均捕获不可变正文 String 快照与 `currentChapterImageAnchors.toList()` 快照；章节身份 helper 改为正文字符串和 data-class 图片锚点列表精确相等。段落布局提交元数据也保存精确快照，持久化和回调校验统一比较相同快照，不再依赖 hash 值。
- 上游对照：固定上游 `ReadBookActivity.updateParagraphMode()/renderParagraphContent()` 按当前 `TextChapter` 同步切换 renderer 并提交当前章节；Badcat 的异步 DOM/RecyclerView 回调需自行建立身份 fence。本次只提高本地 fence 的身份判定精度，不改变上游段落语义。
- 回归：扩展 `paragraphModeDomAnchorCallbackRequiresFullChapterIdentity` 与 `paragraphModeQueuedProgressAndViewportRestoreRequireCurrentLayoutIdentity`，锁定精确 String/List 快照捕获、提交及相等校验，并防止回退到 hash 身份。
- 边界：只消除任务 427 章节身份哈希碰撞窗口；不删除实验段落 RecyclerView、旧 WebView fallback、DOM fallback 或第四类净化依赖，不宣称新旧阅读器等价。
- 状态：生产调用链、Activity 源码契约及第二类索引/登记簿、快速启动、构建状态和项目完成清单已同步；完成 GitHub 源码静态复核。Gradle/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。
- 下一条第二类专属编号为 429。


# 第二类专属编号 427｜段落 renderer 排队回调绑定完整章节与布局身份

- 日期：2026-12-24；基于 main `fb494b3054e6d581278c86f3c1b288e1a2b86513`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接第二类 426 的 WebView fallback URL 回调门禁。
- 根因：实验段落 renderer 的 DOM 锚点读取回调只比较 reader document version、chapter URL 和 WebView URL；而 `enterParagraphMode()` 的进度 post、`restoreParagraphViewport()` 的 RecyclerView scroll post 没有在执行时复核章节/布局身份。RecyclerView Adapter 使用同步 `notifyDataSetChanged()`，但 View.post 仍可能跨过章节替换或同 URL 的目录项切换；旧回调可能把旧章节索引/偏移应用到新段落列表，或用新章节数据更新旧排队任务的进度。
- 修复：为阅读器章节建立统一身份校验，包含 source ID、book URL、chapter URL、目录稳定 index、正文 hash 和 image-anchor hash；DOM 锚点异步回调在进入段落模式前校验完整身份；段落模式进度 post 与视口恢复 post 在执行前校验当前章节身份、当前 renderer 模式及已提交段落布局的身份元数据。旧回调直接退出。
- 上游对照：固定上游 `ReadBookActivity.updateParagraphMode()` 在主线程按当前 `TextChapter` 同步切换 read/paragraph views，`renderParagraphContent()` 仅对当前 chapter 调用 `setChapter` / `scrollToPosition`；Badcat 的 DOM evaluate 与 RecyclerView View.post 是本地异步兼容入口，因此额外以章节与布局身份 fence，不改变上游段落定位语义。
- 回归：新增 `paragraphModeDomAnchorCallbackRequiresFullChapterIdentity` 与 `paragraphModeQueuedProgressAndViewportRestoreRequireCurrentLayoutIdentity`，锁定 source/book/chapter/index/text/image identity 捕获、DOM callback 门禁先于 renderer 切换，以及进度/滚动 post 的布局身份门禁。
- 边界：只隔离段落 renderer 异步回调跨章节/跨布局竞态；不删除实验段落 RecyclerView、WebView fallback、DOM fallback 或第四类净化依赖，不宣称新旧阅读器整体等价。
- 状态：生产调用链、Activity 源码契约、第二类索引/登记簿、快速启动和构建状态已同步；完成 GitHub 源码静态复核。Gradle/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。
- 下一条第二类专属编号为 428。


# 第二类专属编号 426｜WebView fallback 异步视口恢复增加当前 URL 门禁

- 日期：2026-12-24；基于 main `73ba47f76aa1ed744230d4ab57e9fd717c3bba8c`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接第二类 425 的页面完成回调文档身份门禁。
- 根因：`onPageFinished()` 入口校验回调 URL 并捕获 `readerDocumentVersion`，但待恢复书签/滚动位置的 `view.post` 只检查版本与 programmatic-scroll generation；段落 viewport 的 `evaluateJavascript` 完成回调也只检查版本与 generation。若 WebView 在回调排队/执行期间切换了当前文档 URL，而 Activity 的 reader document version 尚未变化，旧回调仍可能把 scrollY 写入新文档，或清除 pending fallback anchor、保存错误位置并更新进度。
- 修复：书签/滚动 `view.post` 在 `scrollTo` 前同时要求捕获版本、原回调 URL、WebView 当前 URL 与当前 `latestReaderBaseUrl` 一致；段落 viewport 的 JS 完成回调先结束所属 scroll generation，再要求版本、回调 URL、当前 WebView URL 全部匹配，才允许清理 pending anchor、持久化位置或更新进度。
- 上游对照：固定上游 `ReadBookActivity.updateParagraphMode()` 直接切换原生阅读视图与段落视图；`TextChapterLayout` 消费章节模型，不存在 Badcat fallback WebView 的异步滚动回调。本修复只隔离 Badcat 兼容 fallback 的文档身份，不改变上游分页/段落语义。
- 回归：新增 `stalePageFinishedBookmarkPostCannotScrollIntoAnotherWebViewDocument` 与 `stalePageFinishedViewportRestoreCannotMutateAnotherWebViewDocument`，分别锁定 post/JS 完成回调的版本、回调 URL、当前 WebView URL 门禁先于滚动、pending 状态清理、位置保存和进度更新。
- 边界：只闭合同一 reader version 内 WebView URL 变化时的异步视口恢复竞态；不删除 WebView、DOM fallback、段落 RecyclerView 或第四类净化适配器，不宣称新旧阅读器整体等价。
- 状态：生产代码、Activity 源码契约、第二类索引/登记簿、快速启动和构建状态已同步；完成 GitHub 源码静态复核。Gradle/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。
- 下一条第二类专属编号为 427。


# 第二类专属编号 425｜WebView 页面完成回调的延迟段落模式应用增加文档身份门禁

- 日期：2026-12-24；基于 main `63bc45e62bcdfe6f6354ec10737e592ef5cc2179`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 418–424 的旧 renderer 依赖迁移。
- 根因：`onPageFinished()` 入口虽已验证回调 URL 是当前 `latestReaderBaseUrl`，但末尾仍将 `updateReaderProgress()` 与 `applyParagraphModePreference()` 放入无身份校验的 `view.post`。若回调入队后章节切换、Canvas 重新布局并生成新 document version，旧页面完成回调仍可能在新章节上触发段落模式切换/进度更新；段落模式函数会读取当前偏好并改变 renderer 可见性，因此这不是无害的旧回调。
- 修复：在页面完成回调入口捕获 `readerDocumentVersion`；延迟 post 执行前再次要求捕获版本仍匹配、回调 URL 仍是当前 `latestReaderBaseUrl`、WebView 当前 URL 也匹配。过期回调直接退出，不再更新进度或重新应用段落模式。已有 bookmark、DOM viewport 和 JS evaluate 回调的独立文档门禁保持不变。
- 上游对照：固定上游 `ReadBookActivity.updateParagraphMode()`（同一 SHA）直接按当前生命周期状态切换原生 `readView` 与 `paragraphReadView`，没有 WebView 的异步 `onPageFinished → post` 状态入口。Badcat 仍保留旧 WebView fallback，因此该额外异步入口必须以自身 document version fence 隔离；不改变上游分页/段落定位契约。
- 回归：新增 `staleWebViewPageFinishedPostCannotApplyParagraphModeToANewerChapter`，锁定 document version 捕获发生在 post 前，且 post 内版本/URL 门禁先于进度更新与段落模式应用。
- 边界：只闭合 WebView 页面完成后的延迟状态回调跨章节污染风险；不删除 WebView、DOM fallback、段落 RecyclerView 或净化适配器，不宣称新旧阅读器整体等价。
- 状态：生产代码、Activity 源码契约、快速启动清单、第二类索引/登记簿和构建状态已同步；GitHub 静态复核后提交。Gradle/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。
- 下一条第二类专属编号为 426。

# 第二类专属编号 424｜段落模式退出的旧 DOM 视口恢复绑定当前 fallback 文档

- 日期：2026-12-24；基于 main `b39b4e0809cf2c5612f58bbcb4e0b595414f9afd`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 418–423 的旧 renderer 依赖迁移。
- 根因：`exitParagraphMode()` 在 Canvas 尚未完成/不可用时，直接对 `body` 执行段落 ID 的 DOM 滚动恢复。任务 420 已允许 Canvas 主路径不加载隐藏 WebView HTML，任务 423 只封住进入段落模式时读取旧 DOM 的路径；退出路径仍可能对上一章休眠 WebView 执行 evaluateJavascript，或在 UI post 等待期间跨章节/跨文档执行恢复。
- 修复：退出段落模式时，只有 WebView 已初始化、URL 与当前 `latestReaderBaseUrl` 匹配、页面加载完成且正文高度有效，才允许安排 DOM 视口恢复；post 回调执行前再次校验捕获的 `readerDocumentVersion`、章节 URL、当前 WebView URL 和加载状态。fallback 尚未就绪时不读取旧 DOM，保留段落 viewport item/offset，让原生布局失败后的按需 fallback 文档加载及既有 `onPageFinished` 恢复链处理。
- 上游对照：固定上游 `TextChapterLayout`（`330e606c4d57e08adc056ff8ab7a4132c784da9`）基于 `TextChapter`/正文模型计算段落与页面位置，不要求旧 WebView DOM；本修复只限制 Badcat 的 DOM fallback 恢复入口，不改变上游 UTF-16/段落定位语义。
- 回归：新增 `paragraphModeExitRestoresDomAnchorOnlyIntoCurrentCompletedFallbackDocument`，锁定 DOM 恢复必须通过当前文档 URL/加载状态门禁，且 UI post 回调在 evaluateJavascript 前再次通过文档版本、章节和加载状态 fence。
- 边界：只闭合段落模式退出时旧 DOM 视口恢复的 stale-document 风险；不删除 WebView、DOM fallback、实验段落 RecyclerView 或第四类净化适配器，不宣称新旧阅读器整体等价。
- 状态：生产代码、Activity 源码契约、快速启动清单、第二类索引/登记簿及构建状态已同步；GitHub 静态复核后提交。Gradle/JUnit/Instrumentation/API28/35/CI **NOT RUN**，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。
- 下一条第二类专属编号为 425。

# 第二类专属编号 423｜段落模式 DOM 锚点绑定当前 fallback 文档

- 日期：2026-12-24；基于 main `e4eed326e7ef7fdffdba5578db4d2671e20adc62`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 418–422 的旧 renderer 依赖迁移。
- 根因：Canvas 成功路径不再为每章加载 WebView HTML，但实验段落模式在 Canvas 布局尚未完成、且旧 WebView 仍保留上一章 DOM 时，仍可能因 `body.contentHeight > 0` 读取该旧 DOM 的段落锚点。回调只检查章节 URL 和模式开关，没有检查 document version、当前 WebView URL 或加载完成状态，可能把上一章同序号段落误当成本章位置。
- 修复：仅当 WebView 已加载完成且 `body.url == latestReaderBaseUrl` 时才允许读取 DOM 锚点；回调额外校验捕获的 `readerDocumentVersion`、当前章节 URL、WebView 当前 URL/加载状态及段落模式开关。当前 fallback 文档未就绪时直接以空锚点进入段落列表，不读取休眠 WebView 的旧 DOM；Canvas 可用时仍优先使用 Canvas 的 UTF-16/viewport anchor。
- 上游对照：固定上游 `TextChapterLayout`（`330e606c4d57e08adc056ff8ab7a4132c784da9`）以 `TextChapter`、`BookContent` 和测量配置生成分页，不依赖 WebView DOM；本修复只收紧 Badcat 的 fallback 锚点读取边界，不改上游分页与段落位置语义。
- 回归：新增 `paragraphModeReadsDomAnchorOnlyFromCurrentCompletedFallbackDocument`，锁定当前文档 URL/加载状态门禁先于 DOM evaluate，且异步回调必须先通过文档版本、章节和加载状态 fence 才能应用锚点。
- 边界：只修复段落模式从旧 DOM 读取位置时的 stale-document 风险；不删除 RecyclerView 段落 renderer、WebView、DOM fallback 或第四类净化适配器，不宣称新旧阅读器已整体等价。
- 状态：生产代码、Activity 源码契约和第二类状态文档已同步；完成 GitHub 静态审查。Gradle/JUnit/Instrumentation/API28/35/CI **NOT RUN**，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。
- 下一条第二类专属编号为 425。

# 第二类专属编号 422｜原生进度与位置持久化脱离旧 WebView/ScrollView

- 日期：2026-12-24；基于 main `be6cbf210e55d7da3ccfbd4ae9410e96f7efe48f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 419–421 的 renderer 生命周期解耦。
- 根因：`updateReaderProgress()` 在判断 renderer 类型前同时要求 `chapterProgress` 和 `body` 已初始化，导致 Canvas/段落分支虽然从自己的测量页/列表计算进度，仍被 WebView 初始化状态挡住。`saveCurrentScrollPosition()` 同样在 native/paragraph 分支前要求旧 `readerScroll` 初始化，使原生位置持久化仍依赖 legacy ScrollView。
- 修复：进度更新只先检查共享进度控件；Canvas 与段落模式各自计算并返回，只有 legacy DOM 进度计算前才检查 WebView。位置保存先检查章节身份，再优先交给 Canvas/段落 renderer；只有旧 DOM 分支才要求 `readerScroll` 初始化并读取其 scrollY。
- 回归：新增 `nativeProgressAndPositionPersistenceDoNotRequireLegacyViews`，锁定 native/paragraph 分支先于旧视图初始化门禁，且 DOM progress/scroll 仍保留原有 guard。
- 边界：不删除 WebView、ScrollView 或 DOM fallback；不改变进度算法、书签格式或 pinned Legado 页测量契约。仅解除原生阅读状态对旧 renderer 容器初始化的错误依赖。
- 状态：生产代码、Activity 源码契约与第二类状态文档同步；完成 GitHub 静态复核。Gradle/JUnit/Instrumentation/API28/35/CI **NOT RUN**，未构建 APK；无 workflow 修改、无服务器访问、未触碰原始 APK/数据。

# 第二类专属编号 421｜延迟初始化路径安全隐藏原生阅读器视图

- 日期：2026-12-24；基于 main `21fb5174e4931c966938d2535d50f1dbb6fd8242`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务420。
- 根因：任务420为 `renderReaderDocument()` 增加“`pageReaderView` 尚未初始化时直接加载 legacy fallback”的分支，但在该分支之前仍无条件执行 `pageReaderView.visibility = View.GONE`。字段是 `lateinit`，因此未初始化路径会先抛 `UninitializedPropertyAccessException`，fallback 分支永远无法到达。
- 修复：隐藏 Canvas View 时增加 `::pageReaderView.isInitialized` 门禁；未初始化时不触碰该字段，继续进入既有 `ensureLegacyReaderDocumentLoaded()` fallback。已初始化路径仍隐藏 Canvas 并按原有方式调度 native layout。
- 上游边界：固定上游 `TextChapterLayout` 是基于章节模型/测量配置的布局任务；本修复只校正 Badcat Activity 的 View 生命周期接线，不修改 Legado 分页测量或模型契约。
- 回归：新增 `lazyReaderViewPathNeverDereferencesUninitializedPageReaderView`，锁定延迟初始化 guard 与该方法中无裸的顶层 `pageReaderView.visibility = View.GONE` 写入。
- 状态：生产代码、源码契约和第二类状态文档已同步；完成 GitHub 静态复核。Gradle/JUnit/Instrumentation/API28/35/CI **NOT RUN**，未构建 APK。无 workflow 修改、无服务器访问、未触碰原始 APK/数据；旧 WebView fallback 继续保留。

# 第二类专属编号 420｜Canvas 主路径按需创建旧 WebView 正文文档

- 日期：2026-12-24；基于 main `2cc207b603458e1b305292e451310229792be670`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 418 的 WebView 退役顺序与 419 的 renderer 生命周期解耦。
- 根因：即使 Canvas 最终成功接管正文，`renderReaderDocument()` 仍先调用 `ReaderCssDocument.build()` 生成完整 HTML，再无条件执行 `body.loadDataWithBaseURL()`。因此每次章节渲染、主题重绘、恢复前台都会额外创建/解析/布局一份隐藏 DOM；实验段落 renderer 也会在重绘时加载不使用的 WebView 文档。Canvas 本身从 `currentChapterBookContent`、章节身份 fence、CSS projection 和原生 layout producer 获取正文，不需要先读取这份 DOM。
- 上游边界：固定 Legado `TextChapterLayout` 消费 `TextChapter`、`BookContent` 与测量配置生成分页；它不要求先创建 WebView HTML。Badcat 的 `ReaderCssDocument` 是本地 fallback/CSS profile 适配层，不应成为 Canvas 成功路径的先决步骤。
- 修复：将 HTML 构建和 `loadDataWithBaseURL()` 移入按文档版本幂等的 `ensureLegacyReaderDocumentLoaded()`。普通渲染先隐藏 WebView 并直接调度 Canvas；实验段落 renderer 保持自己的列表呈现，不再物化旧 DOM。只有 native CSS/章节/内容模型/布局/映射等既有 fail-closed 分支调用 fallback restore 时，才生成并加载对应版本 HTML。旧 DOM 位置恢复、书签/滚动回调和 `webViewPurificationAdapter.onPageFinished()` 均保留在真实 fallback 加载完成后执行。
- 回归：新增 `canvasAndParagraphRenderersDoNotMaterializeLegacyHtmlUnlessFallbackIsNeeded`，锁定 Canvas/段落主路径不调用 HTML builder/loadData、fallback loader 的版本幂等与原 WebView 净化回调保留。
- 退役边界：这只把旧 WebView 从“每章无条件加载”降为“原生不支持时按需加载”，没有删除 WebView、DOM 脚本、旧书签兼容或第四类净化适配器；原生不支持的 CSS/HTML/资源/交互仍安全回退。必须继续逐项迁移和验收，未达到删除条件。
- 状态：生产代码、源码契约回归和第二类状态文档已同步；仅完成 GitHub 源码静态复核，Gradle/JUnit/Instrumentation/API 28/35/CI **NOT RUN**，未构建 APK。无 workflow 修改、无服务器访问、未触碰原始 APK/数据。

# 第二类专属编号 419｜朗读高亮状态与 Canvas/段落 renderer 解耦

- 日期：2026-12-24；基于 main `8988bcfa5ad6f54fd7c1cb65efb812ecb10581f0`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复：Canvas/段落 renderer 的朗读高亮先按会话、章节和 speech generation 更新；仅旧 DOM fallback 依赖 WebView 初始化与 document version。
- 回归：新增 Activity 源码契约，确保 WebView-only gate 位于原生分支之后。
- 状态：源码已修改并静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；WebView 按需 fallback 保留。下一条 421。

# 第二类专属编号 418｜旧 WebView 阅读器职责迁移与退役门槛复审

- 日期：2026-12-24；审查基线 main `154282f0d857c16f17cd0825185c69e7adf6006a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 用户目标：先将旧阅读器承担的全部实际用途迁移到新原生阅读器，再删除旧阅读器；不得先删后补，也不得把 Canvas 已有部分功能误判为整体替代。
- 本记录是源码/调用链复审，不代表迁移完成或验证通过。下一条第二类专属编号为 419。
- 复审全文：`docs/task-registers/02-READER-418.md`。

# 第二类专属编号 417｜原生滚动视图尺寸变化保留 UTF-16 视口锚点

- 日期：2026-12-24；基于 main `65a9e6ea4d1789ec76f600e60bc2527fa5e12054`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 412–416。
- 根因：`LegadoPageReaderView.onSizeChanged()` 在宽/高变化时（旋转、分屏、窗口尺寸调整）把连续滚动模式的 `scrollOffsetPx` 直接重置为 `pageOffset(pageIndex)`。这会丢弃当前页内部的实际滚动偏移。Activity 的 `pageReaderView.addOnLayoutChangeListener` 将 `scheduleNativePageLayout()` post 到后续主线程任务；其中 `preserveReaderPositionForRerender()` 之后才调用 `nativeParagraphViewportSnapshot()`，因此 415/416 的 UTF-16 行锚点和 viewport pixel offset 已经基于被重置的位置采集，重排版/回退/书签会保存错误位置。
- 修复：新增 `LegadoPageScrollGeometry.preserveOffsetForViewportResize()`，保留旧绝对滚动偏移，仅当新 viewport 使其超过章节合法最大滚动量时 clamp 到章节边界。ReaderView 尺寸变化时使用该函数，并通过 `updatePageIndexFromScroll(notifyHost=false)` 按新 viewport 重算页索引，不再吸附页首。这样 Activity 后续保存的 first-visible line + viewport offset 仍指向尺寸变化前的阅读位置。
- 回归：新增几何用例覆盖宽度/高度变化后页内偏移保留、viewport 变高导致章节末端 max offset 缩小时 clamp、viewport 变矮时原位置不变；扩展 ReaderView 调用链契约，确保 onSizeChanged 使用保留偏移并重算页索引，且不再调用 pageOffset(pageIndex) 重置。
- 上游对照：固定上游 `PageView.contentViewTop` / `TextLine.lineTop` 定义页面正文坐标；本地滚动栈使用实测页高与绝对 scroll offset。该修复只改变视口尺寸变化时的本地滚动状态保留，不改变 pinned 页测量或翻页规则。
- 状态：生产调用链与回归源码已修改并静态审查；**NOT RUN**：未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK。提交使用 `[skip ci]`，不触发自动验证；旧 WebView fallback 保留，第二层八大类验收未启动。


# 第二类专属编号 416｜视口锚点保留被边缘裁切的首个可见行

- 日期：2026-12-24；基于 main `2e1c1918b7edaebed2fee062cb24137d0572e775`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 415。
- 根因：415 的 `firstVisibleScrollLine()` 使用 `LegadoPageTextLine.isVisible()` 选择锚点。该方法是绘制/触摸可见性语义：普通文本行被视口边缘裁切后，只有可见比例超过 60% 才算 visible。用户滚动停在一行末尾/开头、首行仅剩少量像素时，该首个实际相交行会被跳过，`currentChapterPositionUtf16` 和 `currentViewportOffsetPx` 组合成下一行锚点，保存/书签/模式切换仍发生跳行。
- 修复：新增纯几何 `LegadoPageScrollGeometry.intersectsViewport()`，按行区间与 viewport 的严格相交关系选择锚点（top < viewportBottom 且 bottom > viewportTop），不复用绘制/触摸的 60% 阈值。ReaderView 的位置与偏移共用该首个相交行；完全位于视口外的行仍被排除。保留 `isVisible()` 原语义，不影响页面显示、命中测试或绘制。
- 回归：新增几何用例覆盖首行仅 2/20 px 可见、恰好贴边但不相交、以及视口底部部分相交；扩展 ReaderView 契约，确保位置锚点走 intersectsViewport 而不再走 isVisible 阈值。
- 验证边界：源码与调用链静态复查；**NOT RUN**：未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK。未修改 workflow；提交使用 `[skip ci]`，不触发自动验证。旧 WebView fallback 保留，第二层八大类验收未启动。


# 第二类专属编号 415｜原生 Canvas 保存真实视口偏移而非固定零值

- 日期：2026-12-24；基于 main `34e6fd5ab8cdf8b0a0405afc22acc4670bc74fbb`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 412–414。
- 根因：414 把 `nativeParagraphViewportSnapshot()` 接入原生书签，但底层 `NativeReaderParagraphAnchor.resolve()` 始终返回 `ReaderViewportSnapshot(paragraph.id, 0)`。因此保存的 viewport offset 永远是 0；413/414 的恢复 API 虽能接受偏移，真实 Activity 调用链却没有提供 Canvas 当前可见行的屏幕坐标。相同缺口还影响原生位置写入通用 viewport key、重排版 fallback 和 Canvas→段落模式切换。
- 上游/坐标核对：固定上游 `PageView.contentViewTop` 将页面根视图与正文 TextView 顶边合并；pinned `TextChapterLayout` 的 TextLine 坐标包含正文布局的 top padding。本地 Canvas 在 `onDraw` 中以 `paddingTop + pageStackOffset - scrollOffset` 绘制行，因此应以同一外层 viewport 坐标保存行顶，而不能恒定写零。
- 修复：`LegadoPageReaderView` 新增 `currentViewportOffsetPx`，与 `currentChapterPositionUtf16` 共用同一 first-visible measured line 选择器；偏移由 `paddingTop + pageStart + lineTop - scrollOffset` 计算并取整。纯几何计算下沉到 `LegadoPageScrollGeometry.viewportOffsetForLine()`。Activity 将真实偏移传给 `NativeReaderParagraphAnchor.resolve()`，让所有既有 snapshot 调用者（书签、生命周期保存、重排版 fallback、进入段落模式）都保存真实 viewport-relative offset；离散翻页模式仍返回 0，保持其页索引语义。
- 回归：新增几何测试覆盖跨页堆叠/滚动/顶部 inset 后的负偏移；新增 Anchor 测试确保非零 offset 不被吞掉；扩展 ReaderView 与 Activity 接线契约，锁定真实 first-visible line → geometry → snapshot 的路径。
- 状态：生产调用链与回归源码已修改并静态审查；**NOT RUN**：未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK。没有修改 workflow 或触发验证；旧 WebView fallback 保留，第二层八大类验收未启动。


# 第二类专属编号 414｜原生 Canvas 书签保留视口锚点与像素偏移

- 日期：2026-12-23；基于 main `fc108394c5b303d8ae20b9d4a1b57e46e5995c0f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 413。
- 根因：原生 Canvas 保存书签时只记录 source UTF-16 位置与 page index，跳转虽能通过 sourceLayoutMap 回到正文位置，却未保存当前可见段落 ID 和 viewport-relative pixel offset；连续滚动模式会把书签位置吸附到测量行顶部，无法复现保存时屏幕位置。段落模式本身已有 item/offset 持久化，造成不同 renderer 的书签精度不一致。
- 修复：保存原生书签时同时捕获 request-fenced `nativeParagraphViewportSnapshot()`，将段落 item ID 与 viewport offset 写入该书签独立键；snapshot 缺失时主动清理旧 viewport 元数据，避免旧书签位置串用。跳转时读取 offset 并传给 `LegadoPageReaderView.showLayoutPosition`；连续滚动模式通过 source/layout map 与 Canvas top inset 还原同一屏幕位置，离散翻页模式仍按布局位置选页。旧书签无 offset 时默认 0，source map 不可用仍使用旧 page-index fallback。
- 回归：扩展 `SourceBookActivityNativeBookmarkContractTest`，锁定原生书签保存 viewport snapshot/item/offset、跳转时恢复 offset 的实际 Activity 接线；几何偏移和 Canvas inset 数值回归由 413 的 `LegadoPageScrollGeometryTest` 覆盖。
- 状态：生产代码与回归源码已修改；静态审查完成。**NOT RUN**：未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK。旧 WebView fallback 保留，第二层八大类验收未启动。


# 第二类专属编号 413｜段落模式退出时按 UTF-16 锚点和视口偏移恢复 Canvas

- 日期：2026-12-23；基于 main `367ec5a7f61e4ecbf95a11db16ef40930f1dfd83`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 412。
- 根因：段落模式退出时旧逻辑只把可见段落映射成 source UTF-16，再调用 `pageOffsetTable.pageIndexForPosition()` 和 `showPage()`。这会丢弃段落在 RecyclerView 中的 viewport-relative pixel offset；连续滚动模式还会直接跳到整页起点，而不是恢复同一正文行。跨阅读模式切换因此会发生可见跳动，且长段落/图片混排时定位误差更明显。
- 修复：从已持久化的 `viewport_position_utf16` 读取原文位置（缺失时再从稳定段落 ID 回退），经当前原生布局的 `sourceLayoutMap.sourceToLayout()` 和标题布局长度转换为 Canvas chapter-layout UTF-16；调用 `showLayoutPosition(layoutPosition, pendingViewportOffsetPx)`。连续滚动模式按测量行 top 减去保存的 viewport offset 计算滚动量并 clamp 到章节边界；离散翻页模式仍按布局位置选中所属页，保持现有翻页语义。source map 不可用时保留旧 page-index 兼容回退。
- 回归：扩展 `LegadoPageScrollGeometryTest`，覆盖负/正 viewport offset 与章节边界 clamp；扩展 `SourceChapterReadAloudHostContractTest`，锁定 Activity 从 source UTF-16 → source/layout map → Canvas layout position + viewport offset 的真实接线。
- 上游/调用链：沿 pinned `TextChapterLayout` 的 chapter-position/page-index 语义检查本地 `LegadoPageReaderView.showLayoutPosition`；将原先只支持 read-aloud/bookmark 的布局位置入口扩展为可恢复视口锚点，不改变上游测量页/正文坐标。
- 状态：生产代码与回归源码已修改；完成静态源码审查。**NOT RUN**：未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK；不将源码存在记为通过。旧 WebView fallback 保留，第二层八大类验收未启动。


# 第二类专属编号 412｜原生阅读进度按章节身份隔离并跨翻页模式持久化

- 日期：2026-12-23；基于 main `61ebf8f551ee58f923d826c054d668e6f96accfb`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 本任务接续 410 的布局失效/WebView 可见性修复与 411 的段首标点悬挂接线；保留 411 的 hanging-punctuation 请求快照和 ZhLayout/StaticLayout 调用链，不回退其实现。

## 根因

- `renderReaderDocument()` 在章节 URL/正文/索引更新后仍会调用位置保存；只判断 `nativePageReaderActive` 或 `paragraphModeActive` 会把上一章 Canvas 页码或旧段落 rows 的 viewport 写进新章节 key。
- 原生位置此前主要在连续滚动模式保存 source UTF-16，封面/滑动/仿真/无动画等模式只保存页码；字体、CSS、窗口尺寸或段首标点布局变化后，旧页码不再对应相同正文位置。
- 段落 adapter 的旧 rows 在新章节 `renderReaderDocument()` 进入时尚未提交新 rows；仅检查模式开关无法证明可见列表属于当前章节。
- task410 已让原生布局失效时 WebView fallback 可见，但布局/CSS失败后仍可能展示隐藏期间的旧 WebView 滚动位置；进程重建时原生位置也未同步到通用段落 viewport key。
- 原生分页进度、书签、朗读位置和跨模式恢复依赖 sourceLayoutMap；若缺失或覆盖长度与正文不一致，不能安全发布原生分页。
- WebView 程序化滚动回调把 `completeProgrammaticScroll()` 放在 documentVersion 条件的短路表达式后；旧文档回调一旦过期就不完成 generation，`isProgrammatic` 可能一直保持 true，后续用户滚动和 viewport 持久化被错误抑制。

## 修复

- 增加独立 `nativePageLayoutFence`，校验 session/request generation/source/book/chapter/stable catalog index/text length；额外校验正文 hash、标题 hash 和当前 `BookContent` 对象身份。布局请求发布前校验 bodyBlocks hash；常规翻页保存只做 O(1) 对象身份检查，避免每次翻页对整章 blocks 重新计算 hash。
- stable catalog index 使用 `chapters[currentIndex].index`，不使用可能被异步目录刷新改变的列表位置；布局 current predicate、`isNativePageLayoutForCurrentChapter()` 和 `isNativePageReviewContextCurrent()` 全部采用同一稳定索引，防止同章目录刷新误判，也避免不同章误用同一页状态。
- `persistNativePagePosition()` 在所有 native page animation 模式都保存 source UTF-16 anchor；重排版使用 `pageOffsetTable.pageIndexForPosition()` 重新计算页码，只有连续滚动模式再恢复页内 layout offset。旧版本只有 page index 的数据保留兼容 fallback；越界 source position 会先 clamp，映射失败则回退旧 page index。
- 原生位置在生命周期保存/章节切换/重排版时，同步写入通用 chapter viewport item/offset/source position；因此进程重建后的段落模式与 WebView fallback 可从同一段落附近恢复。普通翻页回调不重复计算整章段落表。
- 段落 rows 保存 source/book/chapter URL/stable index/text hash/image-anchor hash；`persistParagraphViewport()` 只有在 adapter rows 身份与当前章节完全一致时才保存，并同步更新 native source-position key。
- fallback snapshot 同时记录 source/book/chapter URL/stable index/text hash；恢复前验证完整身份、`body.url == latestReaderBaseUrl` 和 WebView 已加载完成。onPageFinished 成功、fallbackTarget 兜底、章节切换和 bookmark 优先路径都会清理/消费对应快照，避免旧章节或旧滚动位置覆盖新状态。
- 原生布局发布前强制 `sourceLayoutMap` 存在且 `sourceLengthUtf16 == sourceText.length`；不满足时沿用 task410 的 WebView fallback，不发布无法映射进度/书签的 Canvas 页面。
- 所有 WebView 程序化滚动完成回调都先调用 `completeProgrammaticScroll(generation)`，再判断 documentVersion/chapter 是否仍有效；旧文档回调不再因短路条件留下 programmatic 状态。

## 上游契约

- 固定上游 `TextPage.chapterPosition` 表示该页首行在章节中的位置；`TextChapter.getReadLength(pageIndex)` 以对应页的 `chapterPosition` 返回阅读位置，`getPageIndexByCharIndex` 则按章节字符位置反查页索引。本地保存 source UTF-16、重排后反查 pageOffsetTable，与此契约一致。
- 保留 task411 pinned `TextChapterLayout` 段首标点悬挂的开关、缩进和 RTL 处理；本任务只统一阅读位置身份和持久化，不改其排版语义。

## 回归与验证边界

- 扩展 `SourceChapterReadAloudHostContractTest`，覆盖稳定目录 index、native layout fence、review fence、所有翻页模式 source anchor、段落 rows 身份、通用 viewport 持久化、WebView fallback 当前文档门禁、bookmark 优先级、sourceLayoutMap 完整性、章节切换保存顺序，以及过期 WebView 回调必须先完成 programmatic scroll generation。
- 生产 Activity 调用链、回归源码及第二类索引/快速启动/任务登记已同步；本轮仅做 GitHub 源码静态审查，Gradle/JUnit/Android instrumentation/API28/35/第一层 CI 未执行，未构建 APK。
- 未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；第二层八大类验收未启动。
- 这是一项阅读位置/生命周期闭环修复，不代表旧阅读器已经可以删除；CSS/混合正文、资源、链接交互、完整功能等价与整体验收仍须完成。


# 第二类专属编号 411｜原生段首标点悬挂设置接入正文分页

- 日期：2026-12-23；基于 main `62299c9660c2efaa25d52631f7754bda3a0788cb`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `TextChapterLayout` 从 `ReadBookConfig.hangingPunctuation`、实际段落缩进和 `HangingPunctuationRule` 计算段首引号悬挂宽度，再同时交给 `ZhLayout` 首行容量和 `LineColumnLayout` 列坐标；原生正文链未捕获该开关，段落 producer 的 hanging 参数始终为默认 0，导致原生分页忽略用户设置。
- 修复：Activity 在请求快照中捕获开关与本章实际缩进文本；Coordinator、BodyProducer 将二者传入每段 ParagraphProducer。按 pinned 引号集合与首个强方向字符 RTL 门禁计算实际悬挂宽度；ZhLayout 使用首行额外容量，StaticLayout 使用 pinned 的扩展布局宽度与 right indents；自然/两端对齐列都使用同一悬挂宽度，保持标点列命中区域与正文起点一致。
- 回归：新增 Activity→Coordinator→Body→Paragraph 调用链契约；新增 Android instrumentation 覆盖 ZhLayout/StaticLayout 的悬挂列坐标、正文起点、首行容量、UTF-16 文本保持，以及 RTL/无缩进拒绝悬挂。
- 上游边界：仅复现 pinned `TextChapterLayout.hangingPunctuationWidth`、`HangingPunctuationRule`、`HangingLineWidth` 与 `LineColumnLayout.hangingWidth/natural/justifiedFirst` 的正文路径；不改变 HTML 段落、标题、书源 WebView 或 CSS fail-closed 行为。
- 验证：已完成源码调用链静态复查；Gradle/JUnit/Android instrumentation/API 28/35/第一层 CI 未运行（本轮未启动验证）；未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。旧 WebView fallback 保留，第二层八大类验收未启动。

# 第二类专属编号 410｜原生布局失效时 WebView fallback 可见性与请求失效闭环

- 日期：2026-12-23；基于 main `c293279b0deed90f9e0028f1c9bd1b113f03a23c`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：原生布局调度在读取 native CSS、检查章节正文和高亮兼容性之前就可能提前 return；若调度由 Canvas viewport 变化触发，旧 Canvas 已失效但 WebView 仍隐藏，页面会空白。另一个明确错误是翻页动画不支持时把包含 WebView 的父容器 `readerContent` 设为 GONE，再把其子 WebView 设为 VISIBLE，子视图仍不可见。
- 修复：只有段落列表模式或 View 尚未初始化时才不切换 renderer；其余调度先保存当前 Canvas UTF-16 位置、递增 request generation、取消旧布局 job、清除旧 native 状态，并先恢复 `readerContent + body` 可见，再进行 CSS/章节/高亮检查。unsupported animation 和异常路径均显式显示父容器及 WebView fallback。旧异步布局不能在失效后发布。
- 回归：扩展 `SourceChapterReadAloudHostContractTest`，锁定取消旧请求/清除状态/显示 fallback 先于 CSS early-return gate，并断言 unsupported animation 与异常路径不隐藏 readerContent。
- 边界：修复第二类阅读器 renderer 切换时的可见性与生命周期，不扩大原生 CSS 支持范围，不删除 WebView fallback，也不触碰书源 WebView/原始 APK/原始数据。
- 验证：完成源码级调用顺序审查；Gradle/JUnit/Android instrumentation/API 28/35、第一层 CI 均 NOT RUN（本轮未授权验证）；未构建 APK、未修改 workflow、未访问服务器。第二层八大类验收未启动。

# 第二类专属编号 409｜显式高亮的纯文本剩余间距与 ReviewColumn 对齐

- 日期：2026-12-23；基于 main `98ed09a59ba37ce88e25c6db7330824580662d05`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `HighlightSpacing.resolve` 为显式 `reserveTextSpace` run 计算 first/last cell 的 before/after Insets，再由 `TextChapterLayout.applyHighlightSpacing` 移动边界列及后续列。Badcat 纯文本 `PaddingGlyphSpan` 已把用户请求的基础 padding 放进初始测量，但 `LegadoPageHighlightSpacing` 将显式 run 当作“全部已保留”而跳过剩余 inset；当 PILL/字体墨迹需要的 clearance 大于请求 padding 时，文字/相邻图片会缺少剩余间距。另一个偏差是显式 run 后面仍有正文时，错误地把 residual 作为段尾 ReviewColumn gap 再加一次。
- 修复：显式纯文本 run 按 `cellPadding` 的完整 ink/cap clearance 减去 `PaddingGlyphSpan` 已保留的 requested padding，只把 residual before/after 分别放到 run 首尾 cell；之后的列自然获得位移，图片宽度和 UTF-16 placeholder 不变。HTML Spanned run 继续使用已有的第二次 HTML layout，把完整 Insets 写入 ReplacementSpan 并从列边界扣除，避免重复应用。显式 run 后仍有文本时不产生额外段尾 ReviewColumn gap；run 到达段尾时，纯文本只补 residual，HTML 则使用完整 gap。非显式 overlay/PILL 的图片避让和 residual gap 路径保持不变。
- 回归：新增 Android instrumentation 覆盖显式纯文本对相邻图片只补 residual、图片宽度不变；覆盖显式 run 后有正文时不重复加 ReviewColumn gap，以及 run 位于段尾时保留 residual gap。
- 上游差异闭环：按 pinned `HighlightSpacing.resolve` 的 before/after Insets 与 `TextChapterLayout.applyHighlightSpacing` 语义，将“已由 Spanned/ReplacementSpan 预留的部分”和“后置 spacing resolver 需要补齐的部分”区分开；HTML 与 plain-text 两条测量管线分别处理，不混用 padding 语义。
- 边界：只修复显式高亮间距在原生纯文本布局中的剩余间距/ReviewColumn 位置，不代表所有 HighlightStyle、CSS、分页绘制或旧阅读器功能已经等价；旧 WebView 仍保留。
- 验证状态：生产算法与 Android instrumentation 回归源码已更新；本轮未运行 Gradle/JUnit/Android instrumentation/API28/35/第一层 CI，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；第二层八大类验收未启动。

# 第二类专属编号 408｜原生 CSS 接管普通文本与混合章节

- 日期：2026-12-23；基于 main `98ed09a59ba37ce88e25c6db7330824580662d05`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：ReaderCssDocument 将普通章节文本包装为 `.reader-root > .reader-content > .reader-paragraph`；原生布局却把 TEXT block 送入 ZhLayout，不消费 HTML Spanned CSS，因此 Activity 与 BodyProducer 对任何混合/纯文本 CSS 章节直接回退 WebView。
- 修复：普通 TEXT block 在用户 CSS 生效时，按相同 DOM ancestry 包装为 reader-paragraph，并复用 pinned HTML Spanned parser / HTML layout producer；普通文本先 HTML-escape，仅保留 ChapterContentPlan 已识别的图片标签。构造 TEXT 原文到 Spanned UTF-16 的显式 source map：普通字符一对一、图片标签映射到 ImageSpan 占位符、段尾合成换行。若 HTML parser 改写非预期字符、图片映射不完整或 CSS 声明不受支持，整章仍 fail-closed 保留 WebView。
- 生成段落基线同步传递阅读器 line-spacing 与 indentation；用户 profile CSS 在基线之后应用，保持同等 selector 的级联覆盖顺序。
- Activity 移除“只要存在普通文本就拒绝 native CSS”的早期 guard，真正把混合/纯文本章节交给 native CSS 布局管线；不支持的 CSS 仍由 `ReaderCssDocument.nativeCss()` / parser 拒绝。
- 新增 Android instrumentation 回归：混合 TEXT + <usehtml> 的普通段落应用颜色/块级 margin 且 source map 完整；含 inline image 的 TEXT block 保留图片列和原文坐标；普通文本的 `<` / `&` 字符通过 HTML escape 后保持原文映射。
- 上游对照：pinned `TextChapterLayout` 对普通文本走 `setTypeText`，对 `<usehtml>` 走 `setTypeHtml`；Badcat 的 ReaderCssDocument 额外给普通正文建立 `.reader-paragraph` CSS scope。本任务补的是 Badcat CSS profile 与原生 Spanned producer 的接合，不改变 Legado 原始正文分块/图片请求契约。
- 边界：本记录仅关闭“CSS profile 导致普通文本/混合章节必然回退”的一条缺口；不代表所有 CSS 属性/选择器、分页/绘制差异、图片/链接/按钮/朗读/进度/书签等整体等价，也不允许删除旧 WebView。
- 验证状态：生产调用链、回归源码和文档已更新；本轮未运行 Gradle/JUnit/Android instrumentation/API 28/35/第一层 CI，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；第二层八大类验收未启动。

# 第二类专属编号 404｜修复双页阅读器回归测试的 ParagraphEdge 必填参数缺失

- 日期：2026-12-23；基线 main：`e3c32225b12423fdf014aa32d118029bec990f59`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 失败证据：第一层 Run #589（workflow 448736911，event=push，SHA `e3c32225b12423fdf014aa32d118029bec990f59`）中 integration-contract 与固定 Rhino artifact/source 校验通过；App JVM 套件未能启动，`:app:compileDebugUnitTestKotlin` 在 `LegadoPageDoublePageComposerTest.kt:145:47` 报 `No value passed for parameter 'explicit'`。
- 根因：双页段评范围回归直接构造 `LegadoPageHighlightSpacing.ParagraphEdge`，只传了 padding 与 reviewGap，漏传必填的 `explicit`。该用例只验证段落范围与 residual reviewGap，不声明显式预留水平 padding；生产解析器中显式标记来自 `resolvedHorizontalPadding != null && reserveTextSpace`。
- 修复：测试 fixture 明确传入 `explicit = false`。不改生产模型、测量/绘制、段评几何或 WebView fallback。
- 边界：仅第二类双页 ReviewColumn 回归 fixture；原生阅读器继续保留未接管能力的 WebView fallback，不删除书源 WebView 兼容能力；不改 workflow、依赖、原始 APK/原始数据，不访问服务器。
- 验证：静态检查本次 fixture 参数与生产 `ParagraphEdge` 定义一致；Gradle/JUnit/第一层 CI **NOT RUN**。当前 first-layer 与 second-category reader workflow 的 push path 都包含 `app/src/test/**`；无可用 workflow_dispatch 写入工具，若按 push 自动触发会同时启动第二层 reader acceptance。为遵守只执行第一层的边界，本提交使用 `[skip ci]`，不触发任一 workflow。

# 第二类专属编号 403｜双页 ReviewColumn 覆盖拆分标题 offset=2 的完整回归

- 日期：2026-12-23；基线 main：`4cd36bbb967fc90f4e9cbc88b63f3d0202fc79ab`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：402 已修复 `columnBounds()` 默认从章节 style snapshot 读取动态 `reviewTitleOffset`，单页 producer 已覆盖 offset=2，双页 composer 原有回归只覆盖 offset=0。双页路径虽然共用 metrics，但缺少 offset=2 时 count/key/callback ID 同源的直接执行断言。
- 补齐：新增 `doublePageReviewUsesCapturedOffsetTwoForCountKeyAndCallbackIds`，构造两页正文段号3/4与 offset=2 的 review snapshot，经过真实 `LegadoPageDoublePageComposer.compose()`，同时断言左右列 reviewId=[1,2]、count=[4,5]、key 与章节快照一致；不以辅助解析器单测替代生产 composer 调用。
- 边界：仅第二类双页 ReviewColumn 动态标题偏移回归；不改变生产代码、第三类规则/JS、书源数据、WebView fallback、原始 APK/原始数据。
- 验证：测试源码和生产调用链静态复核；Gradle/JUnit、第一层 CI、API28/35 reader acceptance 待本次授权验证结果。未构建 APK、未访问服务器。

# 第二类专属编号 402｜ReviewColumn 几何计数统一使用章节捕获的动态 offset

- 日期：2026-12-23；基线 main：`c421443d7c8c47b9dc9ea2364a46f28ee9989fe4`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务401已把章节动态 `reviewTitleOffset`（0/1/2）捕获进 `LegadoPageStyleSnapshot`，ReviewSnapshot 的 key 与 callback reviewId 也读取该值；但 `LegadoPageReviewLayoutMetrics.columnBounds()` 的默认参数仍硬编码为1。单页 producer 与双页 composer 都未显式传参，因此实际 count 查找继续按1计算：隐藏标题（offset=0）或拆分标题（offset=2）时，ReviewColumn 可能缺失或绑定到错误计数，造成 count/key/callback 不一致。
- 修复：`columnBounds` 的默认 offset 改为同一 style snapshot 的 `reviewTitleOffset`，让单页与双页几何查询、count、key、callback ID 共用章节级不可变值；保留显式 offset 参数供定向调用。
- 回归：Metrics 测试新增 offset=0/2 的 columnBounds count/key 断言；单页 producer 新增 offset=2 的 count/key/reviewId 用例；双页 composer 将 offset=0 回归扩展为同时断言左右两列的 count、key 与 callback ID。测试源码已补，NOT RUN。
- 边界：仅第二类原生阅读器 ReviewColumn 动态标题偏移；不改第三类 ReviewRuleParser/JsSourceReview、不改书源数据、详情规则门槛、WebView fallback、原始 APK/原始数据。
- 验证：静态追踪 Activity 捕获 → style snapshot → ReviewLayoutMetrics → 单页 producer/双页 composer → ReviewColumn 点击回调；对照 pinned `TextChapterLayout.reviewTitleOffset` 与 `ChapterProvider.getReviewCount`。Gradle/JUnit/Android instrumentation/API28/35/CI NOT RUN；未构建 APK、未修改 workflow、未访问服务器。

# 第二类专属登记簿：阅读器

专属编号从 1 开始，按本登记簿内第二类任务的登记顺序连续递增；不得使用全局登记号作为专属编号。全局登记号仅作为括号内追溯字段。当前已登记 1–412，下一条必须使用 413。归类依据为阅读器页面、章节内容呈现、分页/排版、图片显示、翻页/滚动、阅读高亮、朗读及阅读体验。

## 当前 mainline 继续补齐记录

# 第二类专属编号 401｜按章节标题模式捕获动态 ReviewTitleOffset

- 日期：2026-12-23；基线 main：`bdb30dd5f9838f38fa4bd79be5f3ddf4893e649f`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：继续对照 pinned `TextChapterLayout` 发现 `reviewTitleOffset` 并非固定1：当 titleMode=2、非卷章且有正文时为0；其他模式按标题是否被拆分为1或2。任务400虽补上回退分支，但把动态 offset 固定为1，标题隐藏/拆分章节仍会出现段评 count/key 与 callback paraIndex 不一致。
- 修复：在 Activity 的请求构建边界使用 pinned `ChapterTitleParser.split`、titleMode、isVolume 与正文存在性计算 offset，并将其写入不可变 `LegadoPageStyleSnapshot`；范围约束为0..2。ReviewSnapshot count/key 的 `LegadoPageReviewLayoutMetrics`、单页 ReviewColumn producer、双页 composer 和点击回调 ID 统一消费同一快照值。恢复普通书源详情的 `detailContentRule` 非空门槛，因为 pinned `ReviewDetailDialog` 与 `ReviewController` 都明确要求 detailListRule 与 detailContentRule 同时配置；此前本地放宽与上游 UI 契约不符。
- 回归：新增 offset 0/1/2 的 ID 边界测试、单页 count/key/callback 一致性测试、双页 callback ID 测试；Activity source-contract 锁定上游标题拆分与 offset 捕获，并确认 detailContentRule 门槛与 pinned 行为一致。源码已补，NOT RUN。
- 边界：第二类原生阅读器段评章节索引兼容；不修改第三类解析器/JS review、书源数据、原始 APK/原始数据或 WebView fallback。
- 验证：静态对照 pinned `TextChapterLayout.reviewTitleOffset`、`ChapterProvider.getReviewCount`、`ContentTextView.resolveReviewId` 与 `ReviewDetailDialog`；Gradle/JUnit/Android instrumentation/API28/35/CI NOT RUN。未构建 APK、未修改 workflow、未访问服务器。

# 第二类专属编号 400｜ReviewColumn reviewId 首段回退与上游回调语义对齐

- 日期：2026-12-23；基线 main：`00b8afd9f048b0a91f3a6c4997636333fb52426c`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务399在单页 producer 和双页 composer 中直接使用 `paragraphNumber - 1`。固定上游 `ContentTextView.resolveReviewId` 的实际规则是：计算 `paragraphNum - reviewTitleOffset`，仅当结果大于0时采用；否则回退原始 `paragraphNum`。首段边界会被本地错误映射为0，造成首段段评详情使用错误的 paraIndex（Activity 还会将0拒绝为无效 ID）。
- 修复：新增纯 Kotlin `LegadoPageReviewId.resolve`，标题固定映射为上游段评摘要键 -1；正文严格复刻上游 offset 后大于0才采用、否则回退原 paragraphNumber。单页 producer 与双页 composer 共用该解析器。该记录最初将回退 offset 固定为1；后续任务401按章节标题模式补齐动态0/1/2 offset。普通书源详情仍保留 pinned UI 的 detailListRule + detailContentRule 双重必需门槛。
- 回归：新增首段边界纯 JVM 测试（paragraphNumber 1、2、3 及标题）；Activity source-contract 锁定两条布局路径调用统一 ID 解析器，并确认普通书源详情保留 pinned detailListRule + detailContentRule 双重必需门槛。源码已补，NOT RUN。
- 边界：第二类原生阅读器段评点击 ID 与详情规则兼容；不修改第三类 ReviewRuleParser/JsSourceReview、书源数据、WebView fallback、原始 APK/原始数据。
- 验证：静态源码与 pinned `ContentTextView.resolveReviewId` / `ReviewRuleParser.parseDetailPage` 契约对照；Gradle/JUnit/Android instrumentation/API28/35/CI NOT RUN。未构建 APK、未修改 workflow、未访问服务器。

# 第二类专属编号 399｜接通原生 ReviewColumn 段评详情交互

- 日期：2026-12-23；基线 main：`bedc80a646bb931b5ee098ae422d3b2ff545f750`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：原生 Canvas 的 ReviewColumn 已完成计数、SVG 绘制和命中测试，但 Activity 点击回调仅把 reviewKey 写入状态栏；ReviewColumn 没有保留上游回调所需的 reviewId，且没有把当前分页请求的 Book/BookChapter/BookSource 交给详情加载器。
- 修复：ReviewColumn 在单页与双页路径均保存上游 reviewId（标题 -1，正文 paragraphNumber - titleOffset）和同一摘要快照中的 paragraphData；原生布局发布时由 Activity 保存 request-fenced Book/BookChapter/BookSource 引用（不保留整份正文副本），点击时校验 session/source/book/chapter/index/generation 与书源规则 hash。JS 书源调用 pinned `JsSourceReview.getReviewDetailAwait`，普通书源调用 `AnalyzeUrl + ReviewRuleParser.parseDetailPage`；详情 UI 展示评论、已内嵌回复、图片/语音入口并支持下一页。切章、重新排版、关闭对话框时取消请求；详情链不读取全局 ReadBook/ChapterProvider 游标。
- 回归：扩展单页/双页 ReviewColumn 测试，锁定标题/正文 reviewId；新增 Activity source-contract 回归，锁定 JS/普通书源详情 API、request fence 与无全局游标访问。源码已补，NOT RUN。
- 边界：第二类原生阅读器 ReviewColumn 点击/详情交互；复用第三类现有书源详情 API，不修改第三类实现、上游规则或数据获取链。WebView fallback、原始 APK/原始数据均不变。
- 验证：静态源码审查；Gradle/JUnit/Android instrumentation/API28/35/CI NOT RUN，未构建 APK、未修改 workflow、未访问服务器。

# 第二类专属编号 398｜将 HTML wordSpacing 全链路门槛校准到上游 API 26

- 日期：2026-12-23；基线 main：`242016319471c557f0af4dd1079bf4d2fc1aeccb`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务396/397将 HTML `wordSpacing` 的读取、恢复、测量/绘制比较和显式高亮边界恢复统一限制为 API 29+。固定上游 `TextLine.kt` 明确以 `Build.VERSION_CODES.O`（API 26）作为 wordSpacing 可用门槛，并在运行时探测 `wordSpacingWorking`；因此 API 28（项目最低支持 API）之前的完整路径被错误跳过，HTML 字形 advance、HighlightSpacing padding 和 fill ink bounds 会丢失 wordSpacing。
- 修复：将 paint snapshot capture/restore、HTML producer capture 与 measure/draw parity、HighlightSpacing paint-state comparison/rebuild、HighlightRenderer fill/decorations/explicitPaddingBounds、ReaderView Canvas 绘制全部统一为 API 26+；API 25 以下保持不访问。任务396/397历史说明同步更正，明确旧门槛由本任务纠正。
- 回归：将 MetricAffectingSpan paint snapshot、measure/draw mismatch fail-closed、HTML metric-run advance/padding 和 explicit fill bounds instrumentation 提升到 API 26+；扩展 ReaderView JVM source-contract，逐一锁定 snapshot、producer、spacing、renderer、Canvas 的 API26 门槛。API28 是项目 minSdk 设备，相关 instrumentation 可在其上执行；本轮未运行。
- 边界：仅第二类原生 HTML 字形度量/高亮几何的平台 API 门槛；不改变 HTML parser 语义、UTF-16 坐标、书源运行时、WebView fallback、原始 APK/原始数据。
- 验证：源码静态审查完成；Gradle/JUnit/Android instrumentation/API28/35/CI NOT RUN，未构建 APK。

# 第二类专属编号 397｜显式高亮边界测量保留 HTML wordSpacing

- 日期：2026-12-23；基线 main：`939ded16c837ebd06e3602a15c1e3421ff3f649e`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务396已将 HTML `wordSpacingPx` 贯通到列模型、HighlightSpacing、ReaderView Canvas、fill/decorations paint 和 run 合并；但 `LegadoPageHighlightRenderer.explicitPaddingBounds` 为显式高亮水平 padding 重新创建 HTML 基础 paint 时仍遗漏 wordSpacing。含空格的 HTML 文本因此按无 wordSpacing 的 ink bounds 计算 fill 左右边界，可能裁掉实际绘制文字的高亮背景/胶囊边缘。
- 修复：在显式边界测量的 HTML paint 重建路径中，API 26+ 恢复列捕获的 `wordSpacingPx`；API 25 及以下不访问该 API。其余字体、字距、UTF-16 和 fallback 行为不变。
- 回归：新增 API 26+ Android instrumentation `htmlWordSpacingExpandsExplicitHighlightFillBoundsOnApi26Plus`，用带空格的 serif HTML 列对比普通与加大 wordSpacing 时的显式高亮 fill 右边界，锁定边界随实际字形 advance 扩展。
- 边界：第二类原生阅读器显式高亮 ink/fill 几何；不改变 HTML 解析、章节坐标、书源运行时、WebView fallback、原始 APK/原始数据。回归源码已补，未运行。

# 第二类专属编号 396｜HTML wordSpacing 从测量贯通到原生绘制

- 日期：2026-12-23；基线 main：`ee71aead89f1034afb1a4c065ca69db3403d7a81`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Android 8.0（API 26）起 `TextPaint.wordSpacing` 会影响空格字形 advance，但 HTML 列模型没有保存该值。HTML producer 的 measure/draw paint 一致性检查未比较 wordSpacing；即使 StaticLayout 按该值完成测量，列模型、HighlightSpacing metric-run 重建 paint、原生 Canvas 绘制及高亮相邻列合并都丢失该状态，造成空间测量和绘制不一致。
- 修复：HTML 列增加有限值校验的 `wordSpacingPx`（API 25 及以下固定为 0）；producer 捕获该值并在 API 26+ 比较 measure/draw 两套 paint；HighlightSpacing 重建基础 paint 时恢复 wordSpacing 并按其状态拆分 metric run；ReaderView Canvas 绘制及 HighlightRenderer 的填充/装饰 paint 恢复该值；高亮 run 合并条件也纳入 wordSpacing，防止不同字距列共享同一绘制几何。
- 回归：扩展 HTML MetricAffectingSpan paint 快照测试；新增 measure/draw wordSpacing 不一致时 fail-closed 的 API 26+ 测试；新增 API 29+ 高亮 metric-run 空格 advance/padding 对照及 ReaderView 源码契约回归。API 25 及以下路径不访问 wordSpacing API。
- 边界：第二类 HTML 原生排版/高亮绘制 paint 状态传递；不改变 Legado 书源/HTML 解析规则、UTF-16 坐标、WebView fallback 策略或原始 APK/原始数据。回归源码已补，未运行。

# 第二类专属编号 395｜MetricAffecting 高亮 run 保留 HTML 基础字形度量边界

- 日期：2026-12-23；基线 main：`691bdcfbdd9d2e648e4711e44de5817ac490f29b`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游的 `TextHtmlColumn` 继承 `TextBaseColumn`，因此可参与 metric run；但本地 `LegadoPageHtmlColumn` 额外保留 HTML/CSS 的 typeface、textScaleX、skew、letterSpacing、font feature/variation、locale 与 fake-bold 状态。原 394 实现只按 style/baseTextSize/UTF-16 连续性合并 run，并始终使用首列所在行的基础 paint；当纯文本与 CSS 字体不同的 HTML 列相邻时，会把 HTML 字形错误地按纯文本字体测量，且可能污染后续纯文本列的宽度。
- 修复：每列先重建真实未高亮基础 paint；HTML 列叠加其捕获的 CSS shaping 状态。仅当样式、baseTextSize、UTF-16 连续性和基础 shaping paint 状态一致时才合并 metric run；不同 HTML 字体/缩放/字距边界处拆 run。相同 paint 的 HTML 与普通文本仍可合并，保持跨列 Android 15 letterSpacing 边界语义。
- 回归：新增 `metricHighlightRunSplitsWhenHtmlBasePaintChanges`，用 serif 普通文本、condensed/scaled HTML 字体、后续普通文本构成同一高亮区间，验证按各列真实基础 paint 计算的 padding，并确认混合整串测量与 HTML 独立测量存在差异。
- 边界：第二类 HighlightSpacing 的 MetricAffecting 高亮 advance；不改变 HTML 布局测量、UTF-16 坐标、图片所有权、书源运行时、WebView fallback 或原始 APK/原始数据。回归源码已补，未运行。

# 第二类专属编号 394｜MetricAffecting 高亮按连续样式 run 测量 advance

- 日期：2026-12-23；基线 main：`7bbe6e3b257cd43a3fc1be8ab3a5e2d31fe94113`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `HighlightSpacing.Cell.advance` 优先使用 `metrics.contentWidth`；上游在前置 metric pass 中将连续、同样式、同 baseTextSize 且 UTF-16 连续的 TextBaseColumn 拼成一个 run，应用一次完整 HighlightDraw paint 后测量，再按各列 UTF-16 长度切分。此前本地 advance 对每个列单独调用 `getTextWidthsCompat`，在 Android 15 会把 letterSpacing 首尾补偿重复加到人为列边界，造成高亮 padding/相邻图片净空偏差。
- 修复：增加与上游一致的 metric-run 测量与每列宽度分配；`advance()` 优先使用 metric-run advance，再回退到 native HTML/paragraph advance。
- 回归：新增 `metricHighlightAdvanceShapesAdjacentColumnsAsOneStyledRun`，使用 serif “To” 拆成两个连续列，按整段 styled paint 的 UTF-16 宽度计算预期 padding。
- 边界：仅第二类 HighlightSpacing 的 MetricAffectingSpan advance；不改变章节 UTF-16 坐标、基础段落测量、HTML CSS 支持策略、书源运行时、WebView fallback 或原始 APK/原始数据。

# 第二类专属编号 393｜HighlightSpacing 按完整段落测量 UTF-16 advance

- 日期：2026-12-23；基线 main：`81a36113a1cc87385d0378f3aff51cffcb3f80f3`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游先将整个段落（含图片等非文本列的 U+FFFC 占位）拼成一个字符串，再对每种 baseTextSize 调用一次 `getTextWidthsCompat`，之后按各列 UTF-16 范围切片累计。此前本地实现按 TextColumn 连续 run 分段，标题甚至逐列测量，丢失跨列/图片占位上下文；Android 15 的 letter-spacing 边缘 advance 会因此偏差。
- 修复：改为 pinned 段落级字符串与逐 UTF-16 宽度数组；按 baseTextSize 分配 native advance；HTML 文本列及 HTML 行图片继续采用已测量列宽；标点压缩仍按段落首行是否 HTML/标题统一门控。
- 回归：新增 `titleNativeAdvanceUsesWholeParagraphWidthsAcrossColumnBoundaries`，覆盖标题被拆成多个文本列时的段落级测量，并在 API 35 检查跨列 letter-spacing 边缘 advance 不丢失。
- 边界：第二类原生阅读器 HighlightSpacing native advance；不改变章节 UTF-16 坐标、HTML 已测量列宽、图片列宽、书源运行时、WebView fallback 策略或原始 APK/原始数据。
- 验证：完成 pinned `HighlightSpacing.resolve` 段落测量算法对照与调用链静态复查；Android instrumentation/Gradle/API 28/35/CI NOT RUN。未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。

# 第二类专属编号 392｜标题高亮邻接间距按上游 UTF-16 字符宽度计算

- 日期：2026-12-23；基线 main：`685f130c4138f5fcb92bdbb4c17841b87c50934b`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `HighlightSpacing.resolve` 对非 HTML、非 HTML 列的标题文本同样使用 `getTextWidthsCompat` 逐 UTF-16 单元累加；本地 `measureNativeAdvances` 将 `isTitle` 与 HTML 合并，改用整串 `Paint.measureText`，会把 kerning/shaping 的整串宽度误当作逐单元 native advance，导致标题段落末尾的 reviewGap 计算偏差。
- 修复：HTML 列仍使用其测量列宽/HTML 专用 advance；标题文本改为与 pinned 上游一致的 `getTextWidthsCompat` 字符宽度累加，并保留列宽上限；不对标题应用标点压缩。
- 回归：新增 `titleNativeAdvanceUsesPinnedPerUtf16WidthsForReviewGap`，使用 serif “To” 形成整串 kerning 与逐字符宽度差异，验证标题末尾 reviewGap 使用逐 UTF-16 宽度。
- 边界：第二类原生阅读器 HighlightSpacing；不改变章节文本、UTF-16 锚点、HTML advance、书源运行时、WebView fallback 策略或原始 APK/原始数据。
- 验证：完成 pinned `HighlightSpacing.resolve` 对照及生产调用链静态审查；Android instrumentation/Gradle/API 28/35/CI NOT RUN。未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。

# 第二类专属编号 391｜WebView fallback 保留 PILL 高亮自动视觉边界且不改变排版宽度

- 日期：2026-12-23；基线 main：`d12b57656a319a9016a573154d82a9262ef183e3`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `HighlightSpacing.Cell.padding` 会为 PILL 计算自动胶囊半径；当没有显式 `horizontalPadding` 时，该半径用于视觉边界及相邻图片间距，而非高亮文字本身的 inline advance。原生 fallback 未投影这层自动视觉留白；若只加 CSS padding 又会错误增加换行宽度。
- 修复：PILL 且没有显式 `horizontalPadding` 时，CSS fallback 按 pinned 上游的 `(textSize * 1.06 + 4dp) / 2 * pillPaddingScale` 同时输出正 `padding-inline` 与等量负 `margin-inline`，用以扩展每行片段的视觉边界并抵消排版 advance。显式 padding 分支保持 390 的 reserve/overlay 语义。
- 回归：`pillOverlayPaddingPreservesPinnedAutomaticLayoutAdvance` 覆盖无显式 padding 的 PILL（正负自动补偿）、显式 overlay PILL（显式正负补偿）及显式 reserveTextSpace PILL（只保留正 padding）。
- 边界：仅第二类 WebView fallback 的 PILL 高亮 CSS 投影；不改变 native Canvas 几何、PILL 绘制、书源运行时、用户规则数据、WebView fallback 策略或原始 APK/原始数据。
- 验证：完成 pinned `HighlightSpacing.Cell.padding/layoutPadding`、`explicit` 分支及相邻图片间距调用链的静态对照；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN。未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。

# 第二类专属编号 390｜WebView fallback 保留非占位高亮的视觉水平边界

- 日期：2026-12-23；基线 main：`df2e122d6ce132ab68c3144572397f27f7724b42`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：389 将 CSS padding 限制为 `reserveTextSpace=true`，避免 overlay-only 样式改变 WebView 行宽，但也一起丢掉了 native `LegadoPageHighlightRenderer.explicitPaddingBounds` 所保留的视觉边界。native 的 `reserveTextSpace=false` 意味着只不改变排版 advance，并不意味着抹掉绘制边界。
- 修复：只要存在有效 `resolvedHorizontalPadding`，CSS 都输出 `padding-inline` 和 `box-decoration-break:clone`；仅当 `reserveTextSpace=false` 时增加等量负 `margin-inline` 抵消 inline padding 对行宽的贡献。这样保留视觉/装饰边界，同时不把视觉间距计入排版 advance；显式预留空间仍只使用 padding。
- 回归：替换 389 的过窄断言，覆盖 reserved fill、reserved no-fill、无 fill overlay-only、带 fill overlay-only 四种组合；检查 clone、padding 和负 margin 的组合及有/无预留差异。
- 边界：仅第二类现有 WebView fallback 高亮 CSS 投影；不改变 native Canvas 的测量/绘制、书源运行时、用户规则数据、WebView fallback 保留策略或原始 APK/原始数据。
- 验证：完成生产调用链与 native `explicitPaddingBounds` 语义静态对照；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN，未构建 APK、未修改 workflow、未访问服务器。

# 第二类专属编号 389｜WebView 高亮回退按 reserveTextSpace 投影水平间距

- 日期：2026-12-23；基线 main：`4bfd4c7b301f101a111aa2f69d47932313260899`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`ReaderHighlightMarkup.cssStyle` 仅在 `fill != 0` 时输出 `padding-inline`，因此无背景填充但设置了 `horizontalPadding + reserveTextSpace=true` 的高亮规则在 WebView fallback 中丢失间距；反过来，`reserveTextSpace=false` 的 overlay-only padding 被 CSS padding 投影会改变行布局，违反 `HighlightStyle` 的显式预留语义。
- 修复：将 padding 投影移出 fill 分支，并仅在 `reserveTextSpace=true` 时输出。背景填充与水平间距独立；overlay-only 样式不再借助 CSS padding 改变 WebView 排版。
- 回归：扩展 `ReaderHighlightMarkupTest.horizontalPaddingIsProjectedIndependentlyOfFillOnlyWhenReserved`，覆盖无 fill 的 reserved padding、无 fill 的 overlay-only padding，以及有 fill 但不预留空间的 overlay-only padding。
- 范围：第二类阅读器 WebView fallback 的高亮 CSS 投影；不改变 native Canvas 的 HighlightSpacing、书源运行时、用户高亮数据、阅读器 UI、WebView fallback 保留策略或原始 APK/原始数据。
- 验证：仅源码与回归测试静态审查；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN，未构建 APK、未修改 workflow、未访问服务器。

# 第二类专属编号 388｜校准第二类专属登记簿并复核 ZhLayout/PDF 资源链

- 日期：2026-12-23；基线 main：`f6b5b0f190cad1901340e657803bffe7e35834a8`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 清单缺口：快速启动清单与 `02-READER-INDEX.md` 已到 387，但 `docs/task-registers/02-READER.md` 的登记说明和记录内容停在 383/下一条 384。该冲突会导致第二类专属编号重复或错类。
- 修复：将专属登记簿编号状态校准为 1–388、下一条 389；把当前索引已登记的 384–387 详细记录补入主登记簿，并同步快速启动、第二类索引和项目完成清单的当前状态。历史全局编号不替代第二类专属编号。
- 技术复查：固定上游 `ZhLayout.kt` 与 `TextMeasure.kt` 在当前 main 中逐字一致；复核 `ParagraphTextMetrics` 的 UTF-16 行边界/标点压缩适配、ZhLayout producer 的行高/字体指标和列绘制偏移；复核 `SourceBookActivity → LegadoPageReaderView.requestImage → PdfFile.renderPageBitmap/renderRegion` 的 PDF 本地资源链及 request generation、Bitmap 所有权交接、PdfRenderer 同步锁。未确认新的可复现生产缺陷，因此不做无依据的生产代码改动。
- 验证：本轮仅静态源码与固定上游对照；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN，未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。


# 第二类专属编号 387｜双页 ReviewColumn 回归覆盖部分 UTF-16 范围重叠

- 日期：2026-12-23；基线 main：`a83c7559bfe0361e47d641914979b1cfe4c5d811`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复查 386 后发现回归边界不足：原测试的第二行与 ParagraphEdge 完全不相交，只能证明按段落号匹配会泄漏，不能区分“完整覆盖”与“任意范围相交”两种错误实现。
- 加强 `LegadoPageDoublePageComposerTest.duplicateParagraphNumbersDoNotLeakReviewGapAcrossDifferentSourceRanges`：同一个 edge 范围设为 UTF-16 0..12；左行 0..4 被完整覆盖，右行 10..15 仅部分重叠。断言左侧 ReviewColumn 应用 8px residual gap，右侧仍保持无 gap 的原始位置。
- 生产代码复核：双页 composer 与普通 ReviewColumn producer 均要求 edge 完整覆盖当前行；`LegadoPageTextLine` 初始化约束保证 `chapterPosition + text.length` 不溢出。本次无需重复改动生产逻辑。
- 边界：仅增强第二类双页高亮尾部间距的防退化回归；不改生产排版、普通单页、review count/key、第三类运行时、UI、WebView fallback、原始 APK/原始数据。
- 验证：完成固定上游 `HighlightSpacing.resolve` 对照及双页/普通 producer 源码静态审查；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN。未构建 APK、未修改 workflow、未访问服务器。

# 第二类专属编号 386｜双页合成按 UTF-16 段落范围匹配高亮尾部间距

- 日期：2026-12-23；基线 main：`c018756dc0d0e275e503b4843fcc8ff9af1a1c5e`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：高亮段落编号可能在不同 HTML/title runs 或重建段落间重复；普通 ReviewColumn 路径同时校验 UTF-16 源范围，但双页合成器仅按 paragraphNumber 取 residual review gap，可能把一段高亮间距泄漏到同编号的另一段。
- 修复：双页合成器现在要求 ParagraphEdge 的 UTF-16 范围完整覆盖当前行，才允许应用其 reviewGapPx；保留 paragraphNumber 作为辅助约束。
- 回归：新增重复 paragraphNumber、不同 source range 的双页几何回归；验证第一段应用间距、第二段不偏移。NOT RUN。

# 第二类专属编号 385｜原生连续滚动书签保存并恢复精确正文位置

- 日期：2026-12-23；基线 main：`38af63d80719c76d6f6d4ca4dc4c2eaf1cde3f8c`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：连续滚动阅读器书签只保存页码，跳转也只恢复页起点；同一测量页内的准确正文位置被丢失。
- 修复：保存时复用 source/layout map 写入原正文 UTF-16 偏移；跳转时反向映射到测量布局并调用 `showLayoutPosition()`；旧书签继续使用页码 fallback。
- 回归：补充替换片段 source→layout 位置映射测试及 Activity 保存/恢复 source contract；NOT RUN。

# 第二类专属编号 384｜统一限制原生阅读器图片解码尺寸与 LRU 单图预算

- 日期：2026-12-23；基线 main：`bd37e86e7e7dabc85489bf09c02f5c6a77ce6904`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：第二类 383 已闭合 EPUB/MOBI provider、SVG 与 PDF Bitmap 的所有权登记，但没有闭合图片尺寸与 8 MiB reader LRU 的容量关系。Glide 成功分支直接复制原始解码尺寸；provider 即使收到测量尺寸也可能返回更大的缓存 Bitmap；SVG intrinsic fallback 也可按原图尺寸分配。超过 LRU 容量的单个图片会在 put 时立即淘汰，无法稳定留在 reader cache，且会反复请求/解码。
- 修复：新增纯 Kotlin `LegadoPageReaderBitmapBounds`，每张 reader-owned ARGB_8888 图片限制为最多 1 Mi 像素/4096px 单边（约 4 MiB），为 8 MiB LRU 至少保留两个最大尺寸条目的空间。Glide 在 measured image size 入口先执行有界 `override`；Glide、provider、SVG 与转移所有权的 Bitmap 在进入 LRU 前统一规范化到该预算。仅回收显式转移所有权的源 Bitmap；Glide/provider 原始缓存 Bitmap 仍由各自 owner 管理。请求代次、取消与过期清理路径不变。
- 回归：新增 `LegadoPageReaderBitmapBoundsTest`，覆盖普通尺寸保留、超大图像素/边长预算、极端宽高比和非法尺寸；reader source contract 将继续锁定 Glide bounded override、provider/SVG 统一规范化及 LRU 所有权顺序。
- 边界：第二类原生阅读器图片内存预算；不改变图片 URL/请求语义、BookHelp 持久缓存、pinned ImageProvider 所有权、PDF renderer、阅读器 UI、第三类运行时、原始 APK/原始数据。
- 验证：源码与固定上游契约静态审查；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN；未构建 APK、未访问服务器、未修改 workflow。

# 第二类专属编号 383｜统一回收 EPUB/MOBI 复制品与 SVG 回退 Bitmap

- 日期：2026-12-23；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceBookActivity` 的 EPUB/MOBI 图片回退调用 pinned `ImageProvider.getImage()`。上游实现可能返回 `ImageProvider.bitmapLruCache` 中的共享 Bitmap（错误占位图也可能是共享单例）；阅读器为了独立 LRU 生命周期复制它，但复制品此前没有加入 `ownedReaderBitmaps`。同一回退函数中 `SvgUtils.createBitmap()` 创建的 Bitmap 也没有登记。两条路径的 Bitmap 在阅读器 LRU 替换、淘汰或 `clearImageRequests()/clearChapter()/detach` 时会失去引用却不回收。
- 上游所有权核对：固定上游 `ImageProvider.getImage()` 命中时直接返回 `getNotRecycled(vFile.absolutePath)`；解码新图后放入 `bitmapLruCache`。其 LRU 的 `entryRemoved` 负责回收非共享错误占位图。因此调用方不得回收原始 provider Bitmap，只能回收自己复制出来的 Bitmap。
- 修复：以 `ownedFallbackBitmap` 记录最终实际交付的自有 Bitmap，覆盖三种来源：防御性 ARGB_8888 复制品、SVG 独立解码结果、显式转移所有权的 PDF Bitmap。异常/取消和过期请求会回收尚未交付的自有 Bitmap；成功交付时先将同一实例登记到 `ownedReaderBitmaps`，再放入 LRU，由既有 `entryRemoved` 统一处理替换、淘汰和清空。provider 原始缓存 Bitmap 始终不回收。
- 回归：扩展 `LegadoPageReaderLayoutCoordinatorContractTest`，锁定复制品/SVG/PDF 的所有权登记、登记先于 LRU 插入、取消/过期清理，以及 pinned `ImageProvider` 返回缓存共享实例并由自身 LRU 回收的边界。
- 范围：第二类阅读器图片缓存生命周期；不改变 pinned ImageProvider、BookHelp 持久缓存、图片请求/网络语义、PDF 尺寸预算、阅读器 UI、第三类运行时、原版 APK 或原始数据。
- 验证：只完成固定上游源码对照、生产调用链审查、回归源码审查和提交前静态差异检查。Gradle/JUnit/Android instrumentation/API 28/35/CI 均 NOT RUN，未构建 APK，未修改 workflow，未访问服务器。提交使用 `[skip ci]`，不启动验证。


# 第二类专属编号 382｜PILL-only 间距按真实文字 advance 而非 justified 列宽计算

- 日期：2026-12-23；基于 main `db7e253ff2789020ade688c8d6cf4351ad775362`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `HighlightSpacing.Cell.advance` 在没有 metric Insets/nativeAdvance 时使用 `min(column.end - column.start, paint.measureText(text))`，因为 justified 列宽在后续 reflow 时可能消失。PILL-only 不触发 paragraph-native advance 预计算（见 381）；本地 `advance()` 的无样式邻接文本分支却直接返回 measured column width，可能把 justification 空间误当作真实字宽，低估相邻图片/高亮需要保留的间距。
- 修复：无 metric style 且无 nativeAdvance 时，按 pinned 规则用当前 text size 的普通 Paint 测量文字，并与列宽取较小值；显式 padding 的 paragraph-native advance 与 metric-style measurement 保持原路径。
- 回归：新增 `pillOnlyClearanceUsesMeasuredAdvanceInsteadOfJustifiedNeighbourWidth`，构造 30px justified 邻接列但实际文字较窄的布局，验证 PILL-only clearance 仍按实际文字宽度保留空间，同时图片自身宽度不变。
- 边界：第二类 HighlightSpacing 的邻接 advance parity；不改变显式 horizontal padding、HTML measured advance、标点压缩门禁、分页正文或第三类运行时。
- 验证：完成 pinned `Cell.advance` 对照与调用链审查；新增 Android instrumentation 回归源码，NOT RUN。未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK，未修改 workflow，未访问服务器。


# 第二类专属编号 381｜PILL-only 高亮间距不应触发段落标点压缩

- 日期：2026-12-23；基于 main `557c800aa3b16edc15ca72dc9b037ee6edc176f1`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `HighlightSpacing.resolve` 只有在段落存在 `resolvedHorizontalPadding` 时才预计算段落 native advances。单独 PILL fill 的 `layoutPadding` 仍需参与图片间距，但不应触发 `PunctuationCompressor.beginParagraph`。本地 `measureNativeAdvances` 的早退条件却使用 `needsSpacing`，把 PILL-only 也当作显式水平 padding；启用 All/Adjacent 标点压缩时，会缩短前置标点的 native advance，错误增加 PILL 与相邻图片之间的 after-inset。
- 修复：段落 native advance 预计算改为仅在任一高亮样式具有 `resolvedHorizontalPadding` 时触发；PILL-only 仍由既有 `cellPadding` 与相邻图片 clearance 逻辑处理，但不再错误继承段落标点压缩。
- 回归：新增 `pillOnlyClearanceDoesNotApplyParagraphPunctuationCompression`，先确认固定压缩器确实缩短全角标点，再比较同一图片/文字/ PILL 布局在 None 与 All 模式下的图片几何，要求两者完全一致。
- 边界：第二类 HighlightSpacing 的上游语义 parity；不改变显式水平 padding 的压缩路径、正文分页、图片宽度、UTF-16 坐标、第三类请求或 WebView fallback。
- 验证：完成 pinned 上游条件对照及源码审查；新增 Android instrumentation 回归源码，NOT RUN。未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK，未修改 workflow，未访问服务器。


# 第二类专属编号 380｜修复 HighlightSpacing 对 HTML 原生 advance 的测量偏差

- 日期：2026-12-23；基于 main `f7baf797c63abfda73b28e97fbab354d279eb247`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：本地 `LegadoPageHighlightSpacing.measureNativeAdvances()` 对 `LegadoPageHtmlColumn` 重新调用 `TextPaint.measureText(column.text)`，并以其与列宽的较小值作为 native advance。固定上游 `TextHtmlColumn.nativeAdvance` 明确为已测量的 `end - start`；HTML 列宽来自同一次 `StaticLayout`，已经包含字距和平台边界补偿。重新测量丢失这些信息，在 HTML 字符与高亮/图片相邻时低估 HTML advance，错误地把本应由 HTML 列吸收的间距转嫁给图片；API 35 letter-spacing edge compensation 尤其容易触发。
- 修复：HTML 列的 native advance 直接使用其已测量 `endPx - startPx`，与 pinned `TextHtmlColumn.nativeAdvance` 一致；普通 TextColumn 仍按段落原生字宽/标点压缩规则计算。没有改图片自身宽度、UTF-16 占位、CSS 样式或上游模型。
- 回归：扩展 `nativeHtmlAdvanceUsesMeasuredColumnWidthWhenPillClearanceCrossesHtmlText`，给 HTML 列设置 letterSpacing，构造已测量 20px HTML 列并在其后放置图片；断言图片保持原始 30–90px 区间，防止重新测量文本宽度后产生错误平移。
- 边界：第二类原生阅读器 HighlightSpacing 与 HTML/图片几何；不改第三类请求、WebView fallback、阅读器 UI、原版 APK/原始数据。
- 验证：完成 pinned 上游字段/调用链静态对照及差异审查；新增 Android instrumentation 回归源码，NOT RUN。未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK，未修改 workflow，未访问服务器。


# 第二类专属编号 379（全局登记 1923）｜阅读器图片 LRU 回收 Glide 独立 Bitmap 副本

- 日期：2026-12-23；基于 main `f050769b75b674ce3a14dc56c92bbb22bb914ef3`；固定上游 Legado：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 归属：第二类原生阅读器图片缓存生命周期；与全局登记 1914–1917 的 PDF 有界渲染、Bitmap 内存预算、所有权回收属于同一阅读器 LRU，但本记录只处理此前遗漏的 Glide 成功解码分支。
- 根因：`LegadoPageReaderView.requestImage()` 的 `onResourceReady` 会将 Glide 的 Bitmap 复制为独立 ARGB_8888 Bitmap，随后立即清除 Glide target 并将副本放入 view LRU；但没有把副本加入 `ownedReaderBitmaps`。LRU 的 `entryRemoved` 只回收登记在该集合中的 Bitmap，因此副本在替换、淘汰或 `clearImageRequests()/clearChapter()/detach` 时会从 LRU 移除却不回收，造成 native pixel 内存滞留。
- 修复：在释放 Glide target 后、插入 LRU 前，将独立副本登记为 view-owned。现有 `entryRemoved` 统一负责在替换、淘汰和清空时移除所有权记录并回收副本；仍由 Glide 持有的原始 resource 不加入该集合，避免错误回收 Glide 资源。PDF/provider 转移所有权路径保持原样。
- 回归：扩展 `successfulGlideImageReleasesTargetAfterRetainingAnIndependentBitmap`，要求副本所有权登记先于 LRU 插入；保留原始 Glide resource 与 fallback 所有权边界断言。
- 边界：只修复第二类阅读器 view LRU 的 Glide 独立副本生命周期；不改 PDF 渲染尺寸、PdfRenderer、BookHelp 持久缓存、ImageProvider 上游语义、第三类请求、原版 APK/原始数据或 UI。
- 验证：完成源码调用链审查与提交前静态差异复核；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK。提交使用 `[skip ci]`，不启动验证；未修改 workflow，未访问服务器。

# 第二类专属编号 378（全局登记 1922）｜直接验证 unsupportedReason 的发布资格行为

- 日期：2026-12-23；基于 main `2fa989b8c58da631e2608edc227b58126390a039`；承接 1921。
- 缺口：1921 的回归只用源码字符串断言门禁表达式，未构造有效完成章节和完整页偏移表，因此没有实际执行 `Result.isPublishable` 的 true/false 行为。
- 修复：测试现在构造完整 fence、已完成章节、已完成页面和匹配的页偏移表；先确认无诊断时可发布，再给同一有效布局注入 `unsupportedReason` 并断言不可发布，同时保留 Activity WebView fallback 调用点断言。
- 上游边界：`LegadoPageReaderLayoutCoordinator.Result` 是 Badcat request-fenced 发布协调器，不是 pinned Legado 的上游模型；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。本修复只增强项目自身发布门禁回归，不改变上游排版语义。
- 验证：新增 JVM 行为回归源码，未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/数据。

# 第二类专属编号 377（全局登记 1921）｜unsupportedReason 纳入原生页面发布门禁

- 修复 1919 的最后一段调用链：Coordinator.Result.isPublishable 现在要求 unsupportedReason == null；否则 SourceBookActivity 的现有 publishability guard 拒绝 Canvas 发布，保留 WebView 正文。
- 新增 coordinator-to-Activity JVM 契约，锁定 unsupportedReason 门禁和实际调用点。未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI。

# 第二类专属编号 376（全局登记 1920）｜连续滚动阅读进度按当前可见正文位置计算

- 日期：2026-12-23；基于 main `1fd5ca50b9493eef8b16dc1807ec373ac21b94cb`；固定上游 Legado `330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：连续滚动时 `LegadoPageReaderView.currentChapterPositionUtf16` 已随首条可见测量行变化，Activity 的朗读进度同步也映射到原正文 UTF-16 位置；但进度条百分比仍只读取 `ReadAloudPageOffsetTable.pageStarts[pageIndex]`，因此同一屏幕页内滚动不会更新百分比。
- 修复：新增 `LegadoPageReaderProgress`，统一把当前测量布局位置扣除标题布局长度后经 `LegadoPageSourceLayoutMap` 映射回原正文 UTF-16 位置，并以章节正文长度安全计算百分比；仅在映射缺失时回退到页起点。Activity 的朗读进度发布和进度条使用同一位置映射，避免两套位置语义分叉。
- 回归：新增纯 JVM 测试，覆盖同一测量页内位置变化、HTML 替换片段映射、映射缺失回退及百分比边界。
- 边界：仅修复第二类原生阅读器连续滚动进度显示；不改变分页、正文 source map、朗读位置、WebView/段落模式、阅读进度持久化或第三类正文抓取。
- 验证：仅完成源码静态审查与提交前差异复核；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK、未访问服务器、未修改 workflow 或原始 APK/数据。

# 第二类专属编号 375（全局登记 1919）｜用户 CSS 与混合/纯文本章节的 fail-closed 边界

- 原生 HTML Spanned CSS 只覆盖 <usehtml> block；如果同一章节还含普通 TEXT block，ZhLayout 分支不消费 additionalCss。现在在 body producer 入口检测并返回 unsupported block，整个章节保留 WebView，而不是悄悄发布部分应用了 CSS 的 Canvas 页面。
- 同时将块级 inset 的首/末行 LineHeightSpan 判定改为行区间与 span 区间相交，避免 span 起止点位于换行行内时漏掉首/末行间距。
- 新增混合 TEXT + <usehtml> profile 回退 Android 回归；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI。

# 第二类专属编号 374（全局登记 1918）｜原生阅读器用户 CSS 的有界块级边距/内边距测量

- Native HTML CSS 支持块元素的 margin-left/padding-left 与 margin-top/padding-top/margin-bottom/padding-bottom；映射到每行 leading inset 和首末行垂直 metrics。只接受有界绝对 px/pt 或 0；未建模属性继续 WebView fallback。
- 新增 profile 投影、HTML parser 与真实 measured-layout 回归源码；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI。混合/纯文本章节的 user CSS 仍未支持。

# 第二类专属编号 373（全局登记 1917）｜原生图片回退异常隔离与取消语义保持

- 日期：2026-12-23；基于 main `2040c4c2472c1ec9a534795318203bf8df5e0ae4`；固定上游 Legado `330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `ImageProvider.cacheImage` 在 IO 上执行 EPUB/PDF/MOBI archive 提取、文件创建与流复制，这些操作可抛出 IOException 等异常；`PdfFile.renderPageBitmap` 也可能在 renderer/文件初始化边界失败。原生 reader 的 `onLoadFailed` 将 resolver 放入 `CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)` 的独立 launch，只捕获 CancellationException；普通异常会成为未处理协程异常并传播到主线程，破坏图片失败应局部降级的边界。
- 修复：在图片 fallback 的 resolver/SVG 解码边界增加普通 Exception 隔离，失败返回 null 让该图片保持未加载状态，不影响阅读 Activity；CancellationException 仍单独回收转移所有权的 Bitmap 并重新抛出，保持章节切换/detach 的取消语义。只在确实转移所有权时回收 provider Bitmap。
- 回归：扩展 reader layout contract，验证普通异常隔离分支存在、取消仍重抛且拥有权 Bitmap 会回收。
- 上游依据：固定 Legado `ImageProvider.cacheImage` 使用 `withContext(IO)` 调用 EpubFile/PdfFile/MobiFile 与文件流复制，没有统一吞掉这些 IO 异常；`getImage` 仅对 Bitmap decode 自身做 runCatching，不能覆盖前置 cacheImage。
- 边界：第二类阅读器图片 fallback；不改 ImageProvider 上游语义、书源网络请求、Glide 主路径、WebView 回退或第三类实现。
- 验证：仅完成源码和契约静态审查；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK、未访问服务器、未修改 workflow、未改写总必读清单的验证记录。

# 第二类专属编号 372（全局登记 1916）｜PDF 原生页 Bitmap 与阅读器 LRU 内存预算闭合

- 日期：2026-12-23；基于 main `b5182c7f0394f65641707b1780da0ef097d06261`；固定上游 Legado `330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：1914 的 PDF 单页 Bitmap 上限为 8 Mi 像素（ARGB_8888 约 32 MiB），但 `LegadoPageReaderView` 的图片 LRU 容量只有 8 MiB。超出 LRU 容量的最新 Bitmap 会被立即逐出，PDF 页可能无法显示；直接转交给 LRU 的 Bitmap 后续被逐出时也没有明确释放所有权。
- 修复：新增纯 Kotlin `PdfReaderBitmapBounds`，将 PDF 页 Bitmap 限制为最多 2 Mi 像素（ARGB_8888 约 8 MiB），同时限制单边 8192px，并在四舍五入后再次校验总像素。尺寸计算独立可测。
- 生命周期：阅读器 LRU 只追踪显式转交所有权的 PDF/provider Bitmap；条目被替换、淘汰或清空时回收这些自有 Bitmap，不触碰仍由 Glide 管理的资源。
- 回归：新增 `PdfReaderBitmapBoundsTest` 覆盖原尺寸保留、极端尺寸、像素预算舍入边界和非法尺寸；增加 reader contract 锁定 8 MiB LRU 与自有 Bitmap 淘汰释放。
- 边界：只调整第二类 PDF 原生阅读器资源预算与 Bitmap 所有权；不改 PDF 页内容/比例来源、封面缓存、非 PDF ImageProvider、第三类请求或原版 APK/数据。
- 验证：只新增测试源码，未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI；未构建 APK、未访问服务器、未修改 workflow。

# 第二类专属编号 371（全局登记 1915）｜补齐 EPUB/MOBI 原生图片资源缓存落盘与解码链

- 根因：原生布局测量优先用只读 EPUB ZIP/MOBI PDB 探针取得图片尺寸；该路径不会写 BookHelp 图片缓存。阅读时 Glide 对相对 archive href 加载失败后，旧 fallback 直接调用 `ImageProvider.getImage()`，而该方法只解码已有缓存文件，不会读取 EPUB/MOBI archive，最终导致“尺寸测量成功但图片显示为错误占位”。
- 修复：将 reader bitmap resolver 改为 suspend 回调；PDF 继续使用有界 PdfRenderer 直接渲染并转移 Bitmap 所有权；其他图片在 IO fallback 中先调用 pinned `ImageProvider.cacheImage(book, source, sourceModel)`，再调用 `ImageProvider.getImage()`。缓存写入失败时保留 ImageProvider 错误位图回退，取消异常仍向上传播；该顺序复用现有 EPUB/MOBI archive 资源提取和 BookHelp 缓存，不新增文件格式解析器。
- 回归：扩展 `LegadoPageReaderLayoutCoordinatorContractTest`，锁定 suspend resolver、cacheImage 先于 getImage、PDF 独立直渲染分支。
- 状态：源码/契约已提交，NOT RUN；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK、未访问服务器、未改 workflow/原始 APK/数据。

# 第二类专属编号 370（全局登记 1914）｜PDF 原生阅读图片接入有界直接渲染

- PDF 页码图片在原生阅读器中跳过 BookHelp 持久图片缓存与整页 JPEG 中转，直接通过 PdfRenderer 绘制到按测量列尺寸创建的 Bitmap；单边上限 8192px、总像素上限 8MP。Bitmap 所有权转交阅读器 LRU，取消/过期请求释放未交付结果；非 PDF 图片路径不变。
- 新增 JVM 源码契约锁定 PDF 直接渲染和非 PDF ImageProvider 路径；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI。

# 第二类专属编号 369（全局登记 1913）｜将前台朗读服务接入阅读器工具入口

- 阅读器工具菜单新增“朗读控制”；从当前 reader snapshot 的 UTF-16 progress 启动既有 ReadAloudPlaybackService，并可暂停/继续、段落/章节跳转、停止及切换朗读跟随。
- 复用同一 ReadAloudReaderSession 与 facade，新增 Activity-to-facade JVM 源码契约；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI。

# 第二类专属编号 368（全局登记 1912）｜原生 Canvas 阅读器选区端点手柄与精确调整

- 选区首尾测量列绘制可触摸端点；拖动时映射到最近的实测文本列，可独立调整起点/终点，端点不能交叉或落入 surrogate pair 内部，文本始终从章节 layout text 的 UTF-16 范围切片。
- 新增 JVM 回归覆盖端点前后移动和交叉边界夹紧；源码已写入，未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI。

# 第二类专属编号 367（全局登记 1911）｜原生 Canvas 阅读器长按选词与复制

- 原生阅读页新增长按文本/HTML 列选中，支持拖动扩展跨词/跨行选区、选区绘制与复制对话框；选择范围沿用 measured column 的 UTF-16 layout offsets，不重算页面布局，不影响图片/按钮/评论点击和翻页手势。
- 新增 `LegadoPageTextSelectionTest` 覆盖普通文本、HTML 链接文本和非文本/空白列拒绝选择。源码与回归已写入；未运行 Gradle/JUnit/Android instrumentation。

# 第二类专属编号 366（全局登记 1910）｜最终章节发布时冻结页面行与测量列

- `LegadoPageTextChapter` 通过全部坐标/页范围不变量后，冻结其所有页面行；冻结前仍允许测量、ReviewColumn 附加及双页组合。
- `LegadoPageTextLine.addColumn/removeColumns` 对已发布行 fail-fast，`isLeftLine` 改为只读；新增回归验证发布后无法追加或删除测量列。
- 当前仅完成源码与回归审查，未运行 Gradle/JUnit/API 28/35/CI；不宣称第二类通过。

# 第二类专属编号 365（全局登记 1909）｜原生阅读器独立验收入口

- 用户已授权第二类验证 workflow 与 Android instrumentation 编译阻塞修复。
- 新增 reader 专项 workflow：reader JVM 回归 + Android instrumentation 编译 + API 28 与 API 35 模拟器执行；测试范围覆盖分页/Canvas/HTML/CSS/字体/图片/高亮/配置/书签/朗读/BookHelp/EPUB。
- 上轮 Room 专项编译错误涉及全局 androidTest 源码，已按真实生产 API 修正测试夹具；不更改生产阅读器行为。
- 从第一层 workflow push paths 移除仅 Android instrumentation 的触发项，避免测试源码修改重复触发第一层 JVM workflow。
- 当前精确 SHA 结果待运行；第二类仍 NOT VERIFIED，必须以两个 API 版本的 connected test XML 与 reader JVM XML 为准。

# 第二类专属编号 364（全局登记 1908）｜校准 Run 512132 的 SVG fallback 静态契约

- 日期：2026-12-23；承接第二类 1907；基线 main：`36b618703596f9e6feb5b31f977787473cd59aea`。
- 第一层 Run 51213260502（workflow 448736911，event=push，SHA `36b618703596f9e6feb5b31f977787473cd59aea`）中，`LegadoPageReaderLayoutCoordinatorContractTest.svgBitmapFallbackAndFailedTargetCleanupAreRequestFenced` 失败；这是 13 项失败中唯一第二类阅读器项，必须与第三类 Rhino/host 失败分开登记。
- 逐行核对生产源码 `LegadoPageReaderView.kt`：SVG fallback 的缓存文件检查在 `let` lambda 中，真实语句是 `return@let null`（源码约第 1258 行），并非 `return@withContext null`。测试只锁定了错误的旧标签，不代表图片 generation fence、fallback job cancel、Glide target cleanup 等运行行为有缺陷。
- 仅将静态契约断言改为检查真实的 `return@let null`；其余请求代次守卫、失败 target 清理、SVG 尺寸 fallback 和图片去重断言保持不变。不改阅读器生产行为。
- 分类：第二类原生阅读器静态契约；不得计入第三类 496。提交后由同一第一层 workflow 自动覆盖；本记录不宣称通过。
- Run 51216991290（workflow 448736911，push SHA `23e22c49dbbc1d0002ea5d2cd75f67edb3c3b7ef`）中该 reader contract 未再失败；该轮 App JVM 失败仅剩第三类 3 项。第二类 1908 的静态契约校准已通过第一层复验。


# 第二类专属编号 363（全局登记 1907）｜校准 Run 511616 暴露的原生阅读器静态契约

- 日期：2026-12-23；承接记录 1906；基线 main：f04f23388db6be65149ccd9f6303f7550502974e。
- 第一层证据：Run 51161680958（workflow 448736911，SHA f04f23388db6be65149ccd9f6303f7550502974e）中 1,312 项 App JVM tests 有 4 项第二类阅读器静态契约失败；没有将它们混入第三类 Rhino runtime。
- 复核发现这 4 项测试锁定了旧变量名/旧实现形态，而当前生产代码已正确使用：标题图片 producer 明确关闭 standalone singleImageStyle；SVG intrinsic size 从当前 fallback file.absolutePath 读取；段落字距按 letterSpacing * textSize 计算；续读 source map 为 nullable 并通过安全调用执行 sourceMap?.sourceToLayout(...)。
- 仅更新静态契约断言以检查当前真实生产路径；不修改阅读器布局、图片生命周期、分页或用户可见行为，不删除测试、不放宽运行时行为。
- 分类：第二类原生阅读器；与第三类 19 项独立。未改 workflow、未访问服务器、未触碰原始 APK/数据、未启动第二层八大类验收。
- 状态：4 项第二类契约已校准，待新 SHA 第一层自动复验；不宣称通过。

# 第二类专属编号 362（全局登记 1906）｜修复正文 HTML 源偏移并校准原生阅读器契约回归

- 日期：2026-12-23；基线 main：`d388e1f9db7b9aee955bb32b3f9a7ee81ef60606`；依据第二类索引与记录 1905。
- 第一层证据：Run 51150511957（workflow 448736911，SHA `d388e1f9db7b9aee955bb32b3f9a7ee81ef60606`）进入 1,312 项 App JVM tests 后失败。第二类命中包括 ChapterContentPlan、ReaderLayoutCoordinator、ReaderView、ReviewLayoutMetrics 契约。
- 生产缺陷：`LegadoPageChapterContentPlan.create` 对 `<usehtml>` 内容计算的 `sourceTextStartUtf16` 仅保留块内偏移，未加当前块的 `sourceOffset`。HTML 块位于章节中段时，绝对 source offset 小于 block start，触发模型 invariant 并中断整章阅读布局。修复为 `sourceOffset + html.sourceStartUtf16`，使用 `Math.addExact` 防溢出；现有测试预期的绝对偏移 25 得以成立。
- 回归契约复核：ReaderLayoutCoordinator/ReaderView 的部分静态测试仍锁定旧变量名和旧实现形态（旧的 prefix/suffix helper、title highlight offset、distinctBy、旧 detach 顺序等），而当前实现已采用 segmentText/flushTextSegment、逐行 title highlight mapping、requested-set 去重、独立 simulation geometry。将断言改为检查当前真实代码路径，不改生产阅读行为。
- ReviewColumn 测试原先错误断言左栏无几何；该 fixture 的有效边界是 445–499，修正为明确验证 start/end，避免把正确边界误报为失败。
- 分类：第二类阅读器；不得登记到第三类 Rhino runtime。没有改动原版 APK/数据、CI workflow 或第二层八大类验收。
- 状态：HTML 绝对 source offset 与 reader/view 契约修复已通过 `:app:compileDebugUnitTestKotlin` 编译；Run 51161023192 仅剩第三类纯 JS fixture 的模型类型不匹配，等待修订 SHA 第一层重验。

# 第二类专属编号 361（全局登记 1905）｜第一层失败记录中的原生阅读器测试夹具与主题边界修正

- 日期：2026-12-23；来源：原第三类记录 489 中的第二类内容；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 归类纠正：以下全部属于第二类阅读器，不得计入第三类 Legado runtime 完成项：
  1. `LegadoPageSourceLayoutMapTest`：原始章节末尾 UTF-16 换行必须先由 `skipSource(1)` 消耗，再追加 synthetic segment。
  2. 双页 `ReviewColumnGeometry.start`：viewport 1000、左页边界 500、列宽 54、1px edge inset，左栏范围 445–499；paragraph 3 的 review ID 按 `paragraphNum - titleOffset` 得到 2。
  3. CSS 字体匹配先选择请求的 italic/normal，再按 CSS weight 顺序回退；仅有 400 italic 候选时，700 italic 请求应选 400 italic。
  4. 图片规则夹具：固定上游 `AppPattern.imgPattern` 会匹配 `data-src` 子串；空 `src` 才能有效验证空图片地址不解析。RIGHT 对齐使用小于 viewport 的图片，避免正常缩放掩盖对齐差异。
  5. per-image Text 的大小写混合不属于精确 `text/TEXT` inline 分支；验证其 reviewCount 时提供图片尺寸。阅读器静态契约路径统一相对 app module 根目录；批量正文身份守卫限定在 `getContentBatchAwait`。
- 原始提交：`c986cf35`、`e5fce569`、`1c361e86`、`7155f8b7`。生产主题 BottomWebViewDialog 不在本记录，另归第一类。
- 验证：上述改动来自旧 SHA 的失败修复；未有当前 main SHA 的第一层运行证明，仍 NOT VERIFIED。不得将旧 Run 511134 的结果当作当前代码结果。

# 第二类专属编号 360（全局登记 1904）｜高亮相邻多段 after-inset 按最大值合并而不累加

- 日期：2026-12-23；基于 main `e22fd19d7aae326b41acb23e18d0833d2f6fc760`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核：第三类无关；本项属于第二类高亮/原生分页。当前 `LegadoPageHighlightSpacing` 已按 pinned `HighlightSpacing` 的 `max(old.after, padding - distance)` 合并前置图片 after-inset，图片宽度和 UTF-16 占位保持不变；此前 Android 回归只覆盖单段高亮与溢出回退，未锁定多个相邻高亮段同时靠近同一图片时不得把间距累加。
- 补充回归：新增 `adjacentHighlightRunsMergePrecedingImageAfterInsetsByMaximumNotSum`，将“仅较大高亮段”与“较小段 + 较大段相邻”两种布局比较，锁定图片最终位置一致、图片宽度不变，并保留行宽约束。
- 状态：ANDROID REGRESSION SOURCE ADDED; NOT RUN。未修改生产渲染逻辑；未运行 Gradle/JUnit/Android instrumentation/编译/API 28/35/真实章节 E2E；未启动 CI、未构建 APK、未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。

### 第二类专属编号 1｜全局登记 1388

**原始标题：** Add the pinned Bookmark Parcelable model and reconcile Book/Chapter persistence coverage

- Ported the pinned upstream Bookmark entity/Parcelable model into app runtime. It is not registered in LegadoCoreDatabase, so it does not create a second Room owner or change the current database schema.
- Added Android instrumentation regression source for a full Parcelable round-trip of all Bookmark fields. Test source not executed.
- Re-audited the existing Book/BookChapter persistence path: LegadoRoomEntityMapper maps every projected field, while LegadoCoreModelStore atomically pairs typed Room rows with raw JSON, validates identity sets and exports losslessly. This is already covered; do not duplicate the projection or add another Book/Chapter Room owner.
- Remaining gap is the actual pinned app-runtime Book/BookChapter classes and their service/DAO bridge to the existing projection store. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/Bookmark.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 2｜全局登记 1389

**原始标题：** Add pinned reader-configuration leaf dependencies

- Ported pinned PreferKey, PunctuationCompressMode and ResourceThemeGeneration into app runtime. These are concrete leaves of the upcoming ReadBookConfig/Book service closure, not substitute config objects.
- Added JVM regression source for punctuation mode key parsing/flags and Android instrumentation regression source for theme-generation invalidation/publication. Neither test was executed.
- ReadBookConfig, its default-data/assets dependencies and Book/BookChapter service integration remain open. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/config/ReadBookConfig.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 3｜全局登记 1390

**原始标题：** Add pinned ZIP utilities and shared archive path validation

- Ported pinned ZipUtils, ArchivePathUtils and DebugLog into app runtime. DebugLog only adapts the generated BuildConfig package to this app's namespace; archive path canonicalization and ZIP extraction semantics remain pinned.
- Added the upstream ArchivePathUtils regression suite covering same-prefix sibling traversal, absolute paths, normalized child paths, symlink escape and safe ZIP extraction. Test source not executed.
- ZipUtils now closes one ReadBookConfig dependency branch; BitmapUtils, DefaultData/readConfig assets and the remaining reader configuration services remain open. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/ArchiveUtils.kt`、`app/src/main/java/io/legado/app/utils/compress/ZipUtils.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 4｜全局登记 1391

**原始标题：** Add pinned BitmapUtils and the RenderScript replacement toolkit

- Ported the pinned upstream BitmapUtils implementation and its exact renderscript-intrinsics-replacement-toolkit dependency. Added the pinned JitPack repository required to resolve the GitHub-hosted artifact.
- Added Android instrumentation regression source for PNG detection/image-size cache behavior and Toolkit resize/blur dimensions. Test source not executed.
- BitmapUtils and ZipUtils are now available as ReadBookConfig utility dependencies; ReadBookConfig's DefaultData/assets, preference extensions and remaining service dependencies are still open. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/BitmapUtils.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 5｜全局登记 1394

**原始标题：** Migrate the pinned reader configuration runtime

- Ported pinned ReadBookConfig, ReadTipConfig and ReaderInfoTemplate, plus the exact upstream default read-config asset. Adapted the generated R package to app.badcat.client and isolated DefaultData.readConfigs behind ReadBookConfigDefaults so unrelated Room owners are not imported.
- Reused the now-present 1390–1393 ZIP, bitmap, preference, color, file-context and Coroutine dependencies; added only the reader-tip arrays/strings and background color resources required by the pinned config API.
- Added JVM regression sources for legacy underline import, shared-style normalization, bounds and config serialization, plus Android asset-loading coverage. Not executed.
- ReadBookConfig runtime/preset loading is migrated but unverified. Real Book/BookChapter service types and their AnalyzeUrl/BaseSource/JsExtensions dependency cycle remain open. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/config/ReadBookConfig.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 6｜全局登记 1397

**原始标题：** Add the pinned SVG rendering utility dependency

- Ported pinned SvgUtils, including bounded SVG text input and bitmap sizing limits, and added the exact upstream androidsvg-aar 1.4 runtime dependency.
- Added JVM regression sources for aspect-ratio scaling, target bounds, maximum bitmap dimensions/pixels and invalid dimensions. Not executed.
- This closes one independent BookHelp media utility dependency only; ImageUtils, local-book readers, BookHelp/ContentProcessor, Book/BookChapter and the AnalyzeUrl/BaseSource/JsExtensions cycle remain open. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/SvgUtils.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 7｜全局登记 1398

**原始标题：** Port the pinned native archive reader utility

- Ported pinned LibArchiveUtils using the existing libarchive 1.1.6 app dependency and the already-migrated ArchivePathUtils path-containment guard.
- Added Android instrumentation regression source for ZIP entry reads/listing, safe extraction and rejection of parent-directory traversal. Not executed.
- This closes the native archive-reader leaf used by BookHelp/JsExtensions; ArchiveUtils still awaits the FileDoc storage abstraction, and Book/BookChapter/AnalyzeUrl/BaseSource/JsExtensions remain open. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/compress/LibArchiveUtils.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 8｜全局登记 1400

**原始标题：** Migrate the FileDoc and archive file-access host

- Ported pinned FileDocExtensions, DocumentUtils, RealPathUtil and ArchiveUtils, plus the core Uri stream/byte/PFD/request-body operations required by FileDoc and archives.
- Added the Context.checkSelfUriPermission host helper and Android instrumentation source for local FileDoc read/write/list plus ZIP listing/extraction through the archive facade.
- UI picker/permission-driven Uri.readUri(Activity/Fragment) overloads remain explicitly outside this core file-access slice; they are not represented as migrated. Tests not executed; no Gradle/CI/APK/server action.
- This closes the SAF/local-file/archive facade dependency, not BookHelp/local-book integration or the Book/BookChapter/AnalyzeUrl/BaseSource/JsExtensions service cycle.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/FileDocExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 9｜全局登记 1407

**原始标题：** Add the pinned ReadBook preference leaves

- Added the six remaining direct AppConfig preference properties used by pinned ReadBook: manualReplaceRule, readBarStyleFollowPage, syncBookProgress, enableReadRecord, readAloudFollowManualPage, and paragraphReadMode, with exact upstream keys/defaults and mutability.
- Extended Android instrumentation regression source to cover their defaults and persisted preference behavior. Test source remains unexecuted.
- ReadBook still has an unresolved optimizeRender dependency on CanvasRecorderFactory, which is not present in the current app; this record does not substitute a hardcoded capability. The full ReadBook state owner and its remaining model/service dependencies remain open. No Gradle/build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/config/ReadBookConfig.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 10｜全局登记 1408

**原始标题：** Restore pinned optimizeRender capability semantics

- Added AppConfig.optimizeRender using the exact pinned capability predicate (API 24+) and the existing default preference key, defaulting to false. This inlines the factory's `isSupport` predicate without introducing an incomplete CanvasRecorder implementation.
- Extended Android instrumentation regression source to verify disabled-by-default and API-gated enabled behavior. Test source remains unexecuted.
- This closes the AppConfig property contract only. Actual CanvasRecorder implementations remain required by reader rendering call sites; the real ReadBook state owner and its remaining dependencies are still open. No Gradle/build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/config/AppConfig.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 11｜全局登记 1420

**原始标题：** Add the ReadRecord snapshot persistence owner

- Added the pinned ReadRecord runtime model, display-metadata helpers, combined-author codec and progress/cover snapshot fields. The runtime model retains its pinned Entity metadata but is not registered as a second Room owner.
- Added LegadoReadRecordEntity and its DAO to the existing LegadoCoreDatabase (version 4) with a 3→4 migration. The existing database is still the only Room owner; its readRecord row stores rawJson alongside typed fields so unknown backup fields survive edits.
- Added blocking read-record read/insert/update/delete/unknown-author operations with typed/raw round-trip checks and atomic snapshot-transform support. Added explicit runtime/entity mapping.
- This is the persistence foundation only; appDb.readRecordDao, Book.saveReadRecordSnapshot(), Book.delete(), and their integration regression are the next task. ReadRecord.saveWithCover/read-time aggregation and persistent cover-file cache remain open. No tests/build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/ReadRecord.kt`、`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 12｜全局登记 1421

**原始标题：** Connect ReadRecord DAO and snapshot-before-delete behavior

- Registered LegadoReadRecordEntity in the existing LegadoCoreDatabase and corrected the 3→4 migration SQL to use the exact unescaped table/index identifiers; the table remains in the same single Room database.
- Added the process-singleton appDb.readRecordDao adapter, BookChapterDao.getChapter(bookUrl,index), and Book.saveReadRecordSnapshot(). Snapshot refresh uses the current chapter's rendered title, existing title replacement rules, chapter index/position and display cover, with one atomic typed/raw ReadRecord update.
- Restored Book.delete(): save the existing device/book/author ReadRecord snapshot first, then delete the Book and TOC through the validated cascade owner. No history row is fabricated when none exists.
- Added Android instrumentation source for snapshot-before-cascade and singleton adapter identity. Tests remain unexecuted. ReadRecord.saveWithCover/read-time aggregation/persistent cover cache, full ReadRecordDao metadata/query methods and Book.migrateTo() remain open. No CI/build/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/ReadRecord.kt`、`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 13｜全局登记 1422

**原始标题：** Enforce ReadRecord typed/raw validation on every write and delete

- Hardened ReadRecord insert/update/delete so an existing row must pass typed-column/raw-JSON parity validation before it can be overwritten or removed. Snapshot updates and unknown-author resolution already used the same guard.
- Added Android instrumentation source that seeds a future unknown JSON field, updates a typed ReadRecord field, and verifies the unknown field survives the write.
- Clarified remaining behavior gaps: Book.delete() now preserves the ReadRecord snapshot before database cascade, but active ReadBook detachment is still pending the real ReadBook owner; ReadRecord.saveWithCover/read-time aggregation/persistent cover cache and full DAO metadata/query methods remain open.
- Tests remain unexecuted; no CI/build/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/ReadRecord.kt`、`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 14｜全局登记 1423

**原始标题：** Restore ReadRecord elapsed-time persistence and durable cover ownership

- Restored pinned ReadRecord.saveWithCover(): chapter-title refresh, blank-author resolution for elapsed sessions, additive non-negative elapsed-time accumulation against the stored total, preservation of a newer stored snapshot, metadata merge, and post-transaction cover request.
- Added the appDb transaction host and a typed/raw-validated conditional cover-URL update in the existing LegadoCoreRoomStore. The downloaded cover is attached only if the stored row still references the URL that was fetched; raw unknown fields are merged and parity remains checked.
- Added ReadRecordCoverCache using the existing source-aware SourceCoverModel/ReadingEngine fetch path, Wi-Fi-only setting, Glide decode validation, bounded request timeout, atomic file installation under externalFiles/readRecordCovers, local-file retention, and reference-based pruning. It does not introduce another network stack or cache database.
- Updated Book.saveReadRecordSnapshot() to refresh the rendered title and retain local cover files inside the snapshot transaction, then queue a remote cover copy after commit.
- Added Android instrumentation source for elapsed-time accumulation/unknown-field preservation and local cover retention across Book deletion. Tests remain unexecuted; no build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/ReadRecord.kt`、`app/src/main/java/app/badcat/client/ReadRecordCoverCache.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 15｜全局登记 1424

**原始标题：** Restore the ReadRecord DAO query and display-metadata contract

- Added pinned ReadRecordBook/ReadRecordShow models and the DAO surface for device rows, grouped history summaries, total reading time, search, per-device duration, latest metadata, display-name lookup, metadata timestamps, rename, legacy-author removal and clear/delete operations.
- Added Room observation of ReadRecord rows; flow emissions validate typed/raw parity before exposing runtime models. Grouped summaries aggregate duration across devices and select the newest snapshot using the pinned tie-break order.
- Bulk insert now groups rows by physical title/author identity, resolves the newest display metadata across devices, merges unknown JSON fields, and propagates metadata to existing device rows without losing raw extensions. Destructive bulk operations validate every affected row before deleting.
- Corrected the ReadRecord cover downloader to retain non-null FutureTarget handles locally before awaiting them, avoiding nullable mutable-target smart-cast issues.
- Added Android instrumentation source for multi-device aggregation and display metadata rename. Tests remain unexecuted; no build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/ReadRecord.kt`、`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 16｜全局登记 1425

**原始标题：** Enforce typed/raw validation on scalar reads and vararg DAO mutations

- Changed per-device read-time lookup and latest metadata timestamp to validate the typed ReadRecord row(s) against raw JSON before returning scalar values.
- Restored pinned vararg update/delete transaction boundaries: all existing rows are validated before any mutation, preventing partial batches when one raw extension is corrupt. Missing update keys remain no-ops.
- Added Android instrumentation regression source for corrupt-row scalar reads and all-or-nothing vararg update/delete. Tests remain unexecuted; no build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/ReadRecord.kt`、`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 17｜全局登记 1428

**原始标题：** Migrate pinned paragraph re-segmentation and BookContent result model

- Migrated the complete pinned ContentHelp.reSegment paragraph reconstruction algorithm and its quote/dialogue-aware splitting helpers without simplifying the upstream behavior or replacing the random split heuristic.
- Migrated BookContent with same-title-removal status, rendered paragraph list, effective replacement rules, title length and display title; its string form retains newline joining.
- Added deterministic JVM regression source for repeated chapter-heading removal, paragraph text retention and BookContent rendering. Tests remain unexecuted.
- Updated the live checklist: BookHelp.getDurChapter/Book.migrateTo and atomic Book+TOC/TOC DAO are now closed; the next dependency is ContentProcessor's file-backed same-title cache and content-rule lifecycle. No build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/ContentHelp.kt`、`app/src/main/java/io/legado/app/help/book/BookContent.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 18｜全局登记 1433

**原始标题：** Restore local TXT chapter byte-range reading

- Added LocalTextBookReader for the pinned local-TXT chapter contract: resolve file/content URIs, seek to BookChapter.start, read exactly the stored byte range, decode with the Book charset and normalize leading padding.
- BookHelp.getContent() now falls back to this local TXT reader when no cached chapter file exists; hasContent/getChapterFiles distinguish local TXT books from remote cached chapters.
- Added Android instrumentation source covering a real temporary TXT file, byte offsets, UTF-8 decoding, local cache semantics and chapter content retrieval. Tests remain unexecuted; no build/CI/APK/server action.
- EPUB/UMD/PDF/MOBI readers, image/resource services and invalid-cache cleanup remain open.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/LocalTextBookReader.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 19｜全局登记 1434

**原始标题：** Correct local TXT type checks and instrumentation context

- Parenthesized the local TXT bit-mask check so Kotlin evaluates the BookType mask before comparing it with zero.
- Corrected the local TXT instrumentation fixture to use the app application context instead of an undefined test variable.
- No other production behavior changed. Tests remain unexecuted; no build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/LocalTextBookReader.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 20｜全局登记 1435

**原始标题：** Wire local TXT reads and close cache-token invalidation

- Connected the previously added LocalTextBookReader to both BookHelp.getContent entry points as a cache-miss fallback; local TXT hasContent/getChapterFiles now distinguish local TXT files from remote chapter-cache files using the pinned local/type/extension contract.
- Corrected ContentSaveFence.writeIfCurrent() to materialize state on the first successful write. Added invalidateAll() and invoke it before global cache deletion, so outstanding tokens cannot publish after clearCache().
- Added/updated Android instrumentation regressions for local TXT file byte ranges and first-write/global-invalidation behavior. Tests remain unexecuted; no Gradle/build/CI/APK/server action.
- Remaining in this BookHelp sequence: EPUB/UMD/PDF/MOBI readers and file descriptor/archive dependencies, image/resource fetch and atomic commit, then invalid-cache cleanup.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/LocalTextBookReader.kt`、`app/src/main/java/io/legado/app/help/book/BookHelp.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 21｜全局登记 1436

**原始标题：** Harden local TXT descriptor ownership and fixture identity

- Use ParcelFileDescriptor.AutoCloseInputStream for Content URI reads so the descriptor has one explicit owner and is closed exactly once after the byte-range read.
- Corrected the local TXT instrumentation fixture to include the pinned filename identity (originName ending in .txt), ensuring the BookHelp local-TXT dispatch branch is actually exercised.
- Android instrumentation source updated but not executed; no Gradle/build/CI/APK/server action. EPUB parser dependencies remain the next item.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/LocalTextBookReader.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 22｜全局登记 1437

**原始标题：** Restore pinned local Book URI resolution and file-type dispatch

- Added AppConfig.defaultBookTreeUri/importBookPath preference hosts and Book local-file extensions for TXT/UMD/PDF/MOBI/archive identity.
- Added Book.getLocalUri() with direct URI/path validation, SAF default-book-tree lookup, import-directory fallback, bounded FileDoc search and runtime-only URI caching; cache invalidation leaves the persistent Book URL unchanged.
- Routed LocalTextBookReader through Book.getLocalUri(), so relocated local TXT files and SAF Content URIs use the same production resolver.
- Added Android instrumentation regression source for direct URI caching, stale-path recovery from both configured roots, local file-type dispatch and BookHelp/LocalTextBookReader integration. Tests remain unexecuted; no build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/BookLocalUriExtensions.kt`、`app/src/main/java/io/legado/app/model/localBook/LocalBook.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 23｜全局登记 1438

**原始标题：** Restore local EPUB parser and BookHelp file-descriptor services

- Migrated the pinned EpubFile/EpubToc/CloseableCache/BaseLocalBookParse runtime and wired the pinned epublib ZIP/OPF/NCX parser source into the app source set.
- Added BookHelp.getBookPFD() for file and SAF Content URIs, getEpubFile() with the pinned externalFiles/epub materialization path, and EPUB-aware chapter cache read/repair/materialization. LocalBook now provides local TXT/EPUB content dispatch, URI-backed input streams and the pinned cover-path convention.
- Added Android instrumentation source constructing a minimal EPUB package and exercising OPF/NCX chapter extraction, chapter content, BookHelp cache and ZipFile access. Tests remain unexecuted; no Gradle/build/CI/APK/server action.
- Explicit remaining LocalBook gap: pinned archive restoration and WebDAV remote-file recovery are not migrated. UMD/PDF/MOBI reader dispatch, image/resource fetch/atomic commit and invalid-cache cleanup remain open.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/localBook/EpubFile.kt`、`app/src/main/java/io/legado/app/help/book/BookHelp.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 24｜全局登记 1439

**原始标题：** Align BookHelp local-TXT predicate with Book URI extensions

- Corrected BookHelp.hasContent() to use the Book.isLocalTxt extension introduced by 1437; removed the stale BookType import. This prevents a compile-time unresolved reference after the local-file predicate moved into BookLocalUriExtensions.
- The EPUB/EPUBL runtime implementation remains at 1438; Android instrumentation and builds remain unexecuted. No CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/BookHelp.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 25｜全局登记 1440

**原始标题：** Migrate the pinned UMD local-book reader and dispatch

- Migrated the exact pinned `UmdFile` reader implementation from `330e606c4d57e08adc056ff8ab7a4132c784da9`, including UmdReader parsing, metadata/cover extraction, chapter list/content, image contract and per-book parser cache invalidation.
- Extended the production `LocalBook` entry point to dispatch EPUB/UMD chapter lists, content, images and metadata, while retaining the existing local-TXT content reader and cover-path convention.
- UMD parser sources were already present in the app source set; no duplicate UMD dependency was added. The UMD reader uses the existing URI resolver and file input stream.
- Static API/source comparison only. No Gradle compile, JVM/Android tests, CI, APK build or server access. PDF/MOBI readers, archive restore/WebDAV recovery, image/resource fetch/atomic commit and invalid-cache cleanup remain open.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/localBook/UmdFile.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 26｜全局登记 1441

**原始标题：** Migrate the pinned PDF local-book reader and display metrics

- Migrated the pinned `PdfFile` implementation, including PdfRenderer descriptor ownership, bounded page batching (10 pages/chapter), page-image streaming, cover generation, metadata fallback and closeable per-book cache.
- Migrated the exact pinned `SystemUtils` display/power service helper used by PDF rendering; its Splitties system-service dependency is already declared. Existing BitmapUtils.toInputStream, FileUtils file creation and Uri.isContentScheme host methods satisfy the PDF reader calls.
- Wired PDF chapter-list/content/image/metadata dispatch and parser-cache invalidation through the production LocalBook entry point. No duplicate dependencies were introduced.
- Static API/source comparison only. No Gradle compile, JVM/Android tests, CI, APK build or server access. MOBI parser/runtime, archive restore/WebDAV recovery, image/resource fetch/atomic commit and invalid-cache cleanup remain open.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/localBook/PdfFile.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 27｜全局登记 1442

**原始标题：** Migrate the pinned MOBI/KF6/KF8 reader and parser dependency closure

- Migrated the pinned `MobiFile` reader and the complete in-app MOBI parser source tree: PDB/MOBI headers, KF6/KF8 sections, NCX/TOC/index metadata, resource extraction and PalmDOC/HUFF/CDIC decompression.
- Connected MOBI chapter list/content/image/metadata and per-book parser-cache invalidation through the production `LocalBook` entry point. The parser uses existing `BookHelp.getBookPFD()`, BitmapUtils, FileUtils, HtmlFormatter and Jsoup APIs.
- Dependency review: parser sources use Android SparseArray, AndroidX Core Pools, Java NIO/IO and the already-declared Jsoup dependency; no additional external dependency was added.
- Static source/import/API review only. No Gradle compile, JVM/Android tests, CI, APK build or server access. Archive restore/WebDAV recovery, image/resource fetch/atomic commit and invalid-cache cleanup remain open.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/localBook/MobiFile.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 28｜全局登记 1443

**原始标题：** Restore missing local books from their original archive

- Added the pinned archive-name/URI resolution contract and local-book stream recovery: only recognized missing-file failures trigger recovery; permission/security errors and cancellation are propagated without being mistaken for deleted files.
- Restores the matching archived entry through the existing ArchiveUtils/libarchive path, writes it to the configured SAF or filesystem book directory with canonical-path confinement, clears the affected reader caches, and updates only the runtime URI cache (persistent book identity remains unchanged).
- Added JVM regression source for missing-file classification, including permission-denied, cancellation, SAF missing-file and existing-file cases. Test source has not been executed.
- Static source review only; no Gradle compile/test, CI, APK build or server access. WebDAV remote-file recovery and image/resource fetch/atomic commit plus invalid-cache cleanup remain open.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/localBook/LocalBookWebDavRecovery.kt`、`app/src/main/java/io/legado/app/utils/ArchiveUtils.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 29｜全局登记 1444

**原始标题：** Keep local archive recovery independent of the not-yet-migrated CustomUrl host

- Removed the premature dependency on the unported `CustomUrl` runtime from archive filename resolution. Local archive restoration now resolves the final path segment through Android Uri parsing, with a plain-path fallback.
- Explicit WebDAV-origin archive URL option/attribute normalization remains deferred until the pinned WebDAV/CustomUrl host is migrated; this avoids a false claim that WebDAV recovery is already complete.
- Static reference check only. No Gradle compile/test, CI, APK build or server access.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/localBook/LocalBookWebDavRecovery.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 30｜全局登记 1445

**原始标题：** Connect missing local-book recovery to configured WebDAV

- Added a bounded WebDAV recovery transport using the existing Legado WebDAV URL/account/password/directory/auto-restore preferences. It supports explicit WebDAV-origin file URLs and exact-name lookup under the configured default `books/` directory.
- PROPFIND listing is parsed as XML; the selected download URL is constrained to the same scheme/host/port as the configured WebDAV root. GET downloads stream directly into the configured local-book directory. Archive downloads feed the existing archive restore path; direct book downloads invalidate the matching reader cache and update only the runtime URI cache.
- Added AppConfig accessors for already-existing preference keys and URL-option stripping for WebDAV-origin values. No new external dependency; OkHttp and Jsoup are already declared.
- Scope limitation: per-server `serverID` authorization lookup still requires the pinned Server entity/DAO and AnalyzeUrl/CustomUrl host, which are not present in this app source tree. This record does not claim that branch is closed. Static source review only; no Gradle compile/test, CI, APK build or server access.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/localBook/LocalBookWebDavRecovery.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 31｜全局登记 1446

**原始标题：** Close the WebDAV recovery runtime URI cache reference

- Static post-commit review found that the direct-file WebDAV branch called the existing Book.cacheLocalUri extension without importing its package. Added the explicit extension import so the production source resolves the runtime URI cache write.
- No behavior change beyond resolving the missing symbol. Static reference review only; no Gradle compile/test, CI, APK build or server access. Per-server serverID authorization remains open.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/localBook/LocalBookWebDavRecovery.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 32｜全局登记 1448

**原始标题：** Migrate per-book image cache validation and atomic single-image publication

- Added the pinned per-book image cache key/path and suffix contract, AtomicFile-backed image publication, image-size-cache invalidation, version increments on image replacement/deletion, and bitmap/SVG validation for chapter image resources.
- Added Android instrumentation source covering SVG acceptance, atomic byte-for-byte publication, malformed-image rejection and invalid-cache deletion. Test source has not been executed.
- This is the image-cache primitive slice only. AnalyzeUrl/real BookSource-backed remote fetch, source-specific ImageUtils decode, multi-file chapter+image resource transaction, image retention cleanup and global invalid-cache cleanup remain open. No Gradle compile/test, CI, APK build or server access.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/BookHelp.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 33｜全局登记 1449

**原始标题：** Expose image cache generation snapshots for stale-write fencing

- Added the pinned imageSaveVersion snapshot API over the per-image generation counter and extended the Android instrumentation source to assert generation increments on publication, replacement and invalid-cache deletion.
- This completes the local image-cache invalidation token surface needed by the next multi-resource transaction step; no remote fetch or multi-file transaction is claimed. Test source remains unexecuted; no Gradle compile/test, CI, APK build or server access.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/BookHelp.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第二类专属编号 34｜全局登记 1475

**原始标题：** Migrate pinned InputStreamDataSource and Media3 dependency baseline

- Migrated the pinned Legado `InputStreamDataSource` implementation under the original package, preserving DataSpec position/length handling, transfer lifecycle callbacks, unknown-length EOF behavior and known-length truncation errors. The DataSource owns only the supplied InputStream; it does not create an HTTP client.
- Added the pinned Media3 1.10.1 `media3-exoplayer` and `media3-datasource-okhttp` dependencies, matching the fixed upstream version catalog. Added Android instrumentation regression source for range reads, unknown-length streams and premature EOF.
- This closes the reusable stream adapter/dependency foundation only. It does not yet migrate `ExoPlayerHelper`, the URL+headers MediaItem encoding/ResolvingDataSource, HTTP/cache lifecycle, or the shared-transport-backed Media3 network DataSource. Do not wire Media3's stock OkHttpDataSource.Factory to a new client; the next step must adapt the existing `SourceRequestClient.executeOwned()` response lifecycle.
- Static source review only; instrumentation tests have not been executed. No Gradle, CI, APK, artifact download or server action.



### 第二类专属编号 35｜全局登记 1476

**原始标题：** Restore pinned MediaItem URL+headers encoding

- Replaced AnalyzeUrl.getMediaItem()'s URI-only result with the pinned ExoPlayerHelper.createMediaItem(url, headers) contract. The URL is followed by the upstream 🚧 delimiter and Gson JSON Map<String,String>; AnalyzeUrl first applies its existing CookieStore/header merge.
- Added the original-package ExoPlayerHelper.createMediaItem() adapter and regression tests for ordered headers and empty headers. This is the MediaItem encoding slice only: ResolvingDataSource, shared SourceRequestClient-backed Media3 network DataSource, Range/close cancellation and the 100 MiB cache chain remain open. No independent OkHttp client is created.
- Static source review only. Tests have not been executed; no Gradle, CI, APK, artifact download or server action.



### 第二类专属编号 36｜全局登记 1477

**原始标题：** Restore pinned ResolvingDataSource URL/header resolution

- Added a production ResolvingDataSource.Factory adapter that unwraps the pinned 🚧 + Gson header payload before the supplied upstream DataSource opens. It merges MediaItem headers over existing DataSpec headers and preserves position, length, key, flags and customData. Malformed header JSON follows upstream behavior: strip the encoded suffix and continue without decoded headers.
- The factory accepts its upstream DataSource.Factory from the caller and owns no HTTP client. This does not yet supply the required shared SourceRequestClient network factory, Range/status/response-owner lifecycle or the 100 MiB cache chain; those remain open.
- Added unit regression sources for delimiter removal, header precedence, metadata preservation, plain URLs and malformed JSON. Tests have not been executed; no Gradle, CI, APK, artifact download or server action.



### 第二类专属编号 37｜全局登记 1478

**原始标题：** Migrate Media3 HTTP playback onto the shared owned-response transport

- 分类复核：主要交付是阅读器媒体播放/图片加载；复用第三类共享请求传输属于关联能力，不改变第二类主分类。
- 日期：2026-12-17。
- Added `SharedTransportHttpDataSource`, a Media3 `HttpDataSource` backed exclusively by the installed `SourceRequestClient.executeOwned()`. The synchronous `open()` contract is bridged on `Dispatchers.IO`; `close()` cancels a pending coroutine/Call or the handed-off live response body. No stock `OkHttpDataSource.Factory`, new `OkHttpClient`, or second CookieStore is created.
- Implemented DataSpec Range generation, 206 range validation, local skip when a server ignores Range with 200, gzip/identity negotiation, response status/header/final-URI/content-length exposure, bounded error-body capture, transfer callbacks, and caller-owned response cleanup. The first playback adapter intentionally accepts GET without a body; DataSpec POST/HEAD and binary POST-body parity remain open.
- Restored the pinned ExoPlayer player/media-source factory path and a 100 MiB `SimpleCache`/LRU `CacheDataSource` chain, with `DefaultDataSource` preserving local file/content URI dispatch. Added the explicit Media3 database dependency. ResolvingDataSource runs before the cache so the encoded URL is normalized before cache lookup.
- Added regression sources for 206 Range, 200 Range fallback, open-ended Range, 416 status mapping and close-during-open cancellation. Tests have not been executed. Static source review only; no Gradle, CI, APK, artifact download or server action.



### 第二类专属编号 38｜全局登记 1479

**原始标题：** Complete Media3 DataSpec method and raw-byte body transport

- 分类复核：主要交付是阅读器媒体播放/图片加载；复用第三类共享请求传输属于关联能力，不改变第二类主分类。
- 日期：2026-12-17。
- Appended replayable `SourceHttpRequest.bodyBytes` without changing existing positional constructor arguments. `OkHttpSourceRequestClient` now snapshots raw bytes into a repeatable OkHttp RequestBody and sends only an explicitly supplied Content-Type; no charset conversion or string-body coercion is applied. Conflicting string/raw/multipart bodies are rejected.
- Media3 `SharedTransportHttpDataSource` now dispatches GET, POST and HEAD DataSpecs through the same `executeOwned()` transport. POST payloads are copied as raw bytes; GET/HEAD bodies fail explicitly rather than being silently dropped. Existing Range, CookieStore, cancellation and response-owner behavior is retained.
- Added DataSource regression sources for POST binary bytes and HEAD, plus an integration-contract local HTTP fixture that checks exact binary bytes received by OkHttp. Tests have not been executed. Static source review only; no Gradle, CI, APK, artifact download or server action.



### 第二类专属编号 39｜全局登记 1480

**原始标题：** Restore GlideUrl fetcher over the shared transport

- 分类复核：主要交付是阅读器媒体播放/图片加载；复用第三类共享请求传输属于关联能力，不改变第二类主分类。
- 日期：2026-12-17。
- Registered a dedicated `GlideUrl → InputStream` ModelLoader/DataFetcher instead of Glide's default URLConnection fetcher. It sends the live `GlideUrl` headers through the installed `SourceRequestClient.executeOwned()`, uses the existing CookieStore keying, and closes/cancels the caller-owned response with Glide lifecycle callbacks. No OkHttp client or CookieStore is created.
- Restored `loadOnlyWifi` and `sourceOrigin` options. When sourceOrigin is supplied, the loader resolves the installed ReadingEngine source and delegates to its existing source-aware `fetchCoverImage()` path, preserving source `coverDecodeJs`. The ReadingEngine factory now publishes the already-created engine for this loader; it does not construct another engine or transport.
- Migrated pinned String-to-File `FilePathLoader` and registered it ahead of Glide's default loader.
- Added instrumentation regression sources for direct shared-transport GlideUrl loading and sourceOrigin/coverDecodeJs delegation, plus FilePathLoader unit sources. Tests have not been executed. `mangaOption` remains explicitly fail-closed until the pinned `ReadManga.book` decoder host is migrated; `LegadoDataUrlLoader`, async bitmap-pool recycling and progress callbacks also remain open. Static source review only; no Gradle, CI, APK, artifact download or server action.



### 第二类专属编号 40｜全局登记 1481

**原始标题：** Restore manga image decoding and data-URI loading over the shared transport

- 日期：2026-12-17。
- Migrated the pinned `ImageUtils.decode/skipDecode` dispatch for real `BaseSource`, `Book`, `BookSource` and `RssSource` instances. Image-decode scripts receive the pinned `book`, `result` and `src` bindings; Rhino execution remains on the owning coroutine context.
- Added an atomic `MangaImageContext` containing the app's actual `Book` and `BookSource` objects. `BadcatReadingEngineRegistry.installMangaContext(book)` locates the source by `book.origin`, materializes the real pinned app `BookSource` from the catalog's untouched `rawJson`, and verifies its source identity. The engine DTO is only a lookup descriptor, never passed to `BaseSource.evalJS`.
- `SharedGlideUrlDataFetcher` now handles `mangaOption`: it builds the pinned `AnalyzeUrl.getGlideUrl()` context from the active Book/BookSource, forwards its resolved headers/cookies through the same `SourceRequestClient.executeOwned()`, keeps the live response owner for undecoded streams, and runs `ImageUtils.decode(..., isCover=false, source, book)` for configured manga image rules. No second OkHttp client or CookieStore is created.
- Migrated and registered `LegadoDataUrlLoader` for `String → InputStream` only when `mangaOption` is enabled. It uses `AnalyzeUrl.getByteArrayAwait()`, the same live manga context and `ImageUtils` decoder, with coroutine/stream cancellation.
- Added regression sources for actual BookSource materialization, manga GlideUrl shared transport/headers/cookies, data-URI Glide decode and ImageUtils no-rule passthrough. Tests have not been executed. The current repository has no manga reader UI call site yet; the explicit context-install/clear API is ready for that later integration. Full `ReadManga` reader lifecycle/UI is not claimed complete.
- Static source review only. No Gradle, CI, APK, artifact download or server action.

### 第二类专属编号 41｜全局登记 1482

**原始标题：** Restore async bitmap recycling and manga image progress callbacks

- 日期：2026-12-17。
- Migrated the pinned process-wide single-thread `globalExecutor` and `AsyncRecycleBitmapPool`; Glide bitmap `put()` now returns after queueing the recycle operation, while the underlying `BitmapPool` still owns all other pool methods.
- Restored pinned Glide memory sizing, the async bitmap pool, ImageDecoder bitmap support, disk-cache sizing and release log-level policy in `BadcatGlideModule`. The module initializes the app's real `AppConst`/`AppConfig` host context before reading preferences.
- Migrated `OnProgressListener`, `ProgressManager` and `ProgressResponseBody`. URL-option suffixes are normalized using the same public `AnalyzeUrl.paramPattern`; callbacks are posted to the main looper and completion removes the listener.
- Manga Glide requests now wrap the existing caller-owned response body with `ProgressResponseBody` and acquire the already-installed source-keyed `AnalyzeUrlHttpRuntime` limiter before transport. This matches pinned `okHttpClientManga` behavior without adding an interceptor, client or CookieStore.
- Added instrumentation regression sources for off-caller-thread bitmap recycling and URL-option-aware manga progress completion/removal. Tests have not been executed. Static source review only; no Gradle, CI, APK, artifact download or server action.

### 第二类专属编号 42｜全局登记 1483

**原始标题：** Restore Glide public loader options and ImageLoader facade

- 日期：2026-12-17。
- Restored the pinned `OkHttpModelLoader` option/loader ABI and `OkHttpModeLoaderFactory` name as adapters to `SharedGlideUrlModelLoader`. Existing `loadOnlyWifi`, `sourceOrigin` and `manga` options now resolve to the same shared-transport options; Glide registration uses the pinned factory facade, not a second loader/client.
- Migrated the pinned `ImageLoader` facade for path auto-detection, Fragment/Lifecycle requests, Bitmap loads with sourceOrigin, File loads and Drawable/Uri/Bitmap/ByteArray/resource overloads. Added the pinned `RequestManager.lifecycle(Lifecycle)` observer adapter.
- Corrected `LegadoDataUrlLoader` option semantics to match upstream: unspecified manga option still accepts data: URLs; only an explicit `mangaOption=false` declines the model. The Data URL instrumentation regression now exercises the default option path; added unit source for unspecified/false option selection.
- The repository still has no local `GlideImageGetter`/HTML reader call site or manga-reader lifecycle to install/clear the image context. Those UI host connections remain open; no placeholder call site was invented.
- Tests have not been executed. Static source review only; no Gradle, CI, APK, artifact download or server action.

### 第二类专属编号 43｜全局登记 1484

**原始标题：** Restore HTML GlideImageGetter, SVG/data-URI and GIF lifecycle

- 日期：2026-12-17。
- Migrated the pinned `GlideImageGetter` HTML ImageGetter: inline SVG/data-URI decoding through existing `SvgUtils`, UrlOption parsing/width/style alignment, cached Glide targets, sourceOrigin option, GIF animation lifecycle, TextView invalidation/layout notification and lifecycle-bound requests.
- The pinned appDb facade in this repository intentionally has no `bookSourceDao`; the getter resolves its real `BookSource` from the already-installed `MangaImageContext` (which is materialized from the retained raw BookSource JSON by `BadcatReadingEngineRegistry.installMangaContext(book)`). No second Room owner or blocking DB lookup was added.
- Corrected the Glide module's `java.io.File` import for its existing String→File registration and clarified the Data URL loader's explicit-false-only option behavior.
- Added an instrumentation regression source for inline SVG data URI bounds. Tests have not been executed. There is still no active manga/HTML reader call site in this repository to install/clear the context or own the getter lifecycle; the helper itself is migrated, but UI hookup is not claimed complete.
- Static source review only; no Gradle, CI, APK, artifact download or server action.

### 第二类专属编号 44｜全局登记 1539

**原始标题：** Migrate pinned highlight matching and text-anchor helpers

- 日期：2026-12-18。
- Migrated the pinned `HighlightRuleMatcher`, `HighlightMatcher`, `HighlightTextBuilder` and `HighlightAnchor` implementations from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This closes the pure matching/layout-range/anchor helper dependency: literal and regex matching, title/body scope, cancellation/deadline handling, the shared 10,000-match cap, per-column style resolution and stable text anchors.
- Added the pinned `HighlightRuleMatcherTest` source. It is source-only and has not been executed.
- Boundary: the current Badcat `SourceChapterActivity` is a separate WebView reader, not upstream `ReadBook`/Canvas page pipeline. This record does not claim live Room rule observation, WebView markup/style application, or reader refresh. Those remain the next reader integration task. No Gradle, CI, APK, artifact download or server action.

### 第二类专属编号 45｜全局登记 1540

**原始标题：** Connect persisted highlight rules to the WebView reader

- 日期：2026-12-18。
- Connected the current `SourceChapterActivity` to the existing `appDb.highlightRuleDao`: chapter content is matched off the UI thread using the pinned `HighlightRuleMatcher`; the current reader's script-free HTML document receives escaped, bounded inline spans for title/body ranges. Navigation loads compute rules with the chapter; returning from import/editor triggers an asynchronous DAO refresh in `onResume`, fenced by chapter identity and refresh generation while preserving scroll position.
- Added a focused `ReaderHighlightMarkupTest` source for escaped HTML, body/title scope and cancellation. It is source-only and has not been executed.
- Host boundary: this WebView renderer maps supported style fields to CSS; `fontPath`/reserved text geometry are not reproduced by the upstream Canvas renderer, and are not claimed. This does not replace upstream ReadBook/Canvas. No Gradle, CI, APK, artifact download or server action.

### 第二类专属编号 46｜全局登记 1577

**原始标题：** Migrate cancellable HTTP TTS download and atomic audio-file cache

- 日期：2026-12-18。
- Migrated pinned `downloadCancellable` and `checkedAudioStream`: blocking downloader work runs interruptibly on IO, cancellation invokes the underlying downloader's cancel callback, completion joins the cancellation watcher, and the first-byte probe rejects empty audio without consuming the byte or closing a valid stream.
- Migrated pinned `HttpTtsFileCache`: audio is copied to a sibling temporary file, cancellation is checked around reads and before publication, empty/failed streams leave no final file, and the completed file is atomically exposed under a publication lock without replacing another concurrent completed download.
- Added the pinned downloader and file-cache regression sources for empty audio, cancellation, blocked reads, interrupted transfers, partial-file cleanup, cache reuse and concurrent publication. Tests are present but unexecuted.
- This closes only the standalone HTTP TTS download/cache leaf dependencies. `HttpReadAloudService`, `BaseReadAloudService`, `ReadAloud`, system TTS, MediaSession/notification lifecycle and reader integration remain open. No Gradle, CI, APK, server or UI action.

### 第二类专属编号 47｜全局登记 1578

**原始标题：** Migrate media focus and system TTS support primitives

- 日期：2026-12-18。
- Migrated pinned `MediaHelp` media-session action flags, AudioFocusRequestCompat creation/request, and the silent-audio MediaPlayer workaround. Added the exact upstream silent audio asset and pinned `androidx.media:media:1.8.0` compatibility dependency.
- Migrated the pinned `TTS` system TextToSpeech helper with queue-flush/add behavior, utterance callbacks, stop/shutdown lifecycle and delayed idle cleanup; added the pinned `Status` playback constants and the missing TTS initialization-failure string.
- Added a source-contract regression for media focus, system TTS queue/lifecycle, dependency and resource registration. Test source is present but unexecuted.
- This closes only media/system-TTS support primitives. The real active-reader state owner, chapter/text/paragraph position bridge, BaseReadAloudService, HttpReadAloudService, ReadAloud facade and reader integration remain open. No Gradle, CI, APK, server or UI action.

### 第二类专属编号 48｜全局登记 1579

<text>**同号多标题保留：** 当前历史清单对该全局编号存在 2 个不同标题。以下原始片段均保留，暂按同一主类别、同一全局号归档，不重复计入全局登记数。</text>

**源登记片段 1｜原始标题：** Introduce a typed read-aloud reader-host adapter (PARTIAL)

- 日期：2026-12-18。
- Added `ReadAloudReaderSnapshot`, `ReadAloudReaderHost` and a weak-reference `ReadAloudReaderHostRegistry`; the bridge exposes the actual source/book/chapter/text snapshot, callback-based chapter loading and status reporting without retaining an Activity or using `Any?`.
- Connected the existing `SourceChapterActivity` to the host contract. Snapshot fields are safely published across service threads; chapter requests/status changes are marshalled to the main thread; chapter callbacks return after rendering; registry detach is identity-checked.
- Existing WebView reader layout and controls are unchanged. Added registry and reader-host source-contract tests; not executed.
- NOT CLOSED: stable paragraph/image UTF-16 position mapping, explicit previous/next helpers, read-aloud progress-to-reader synchronization, process-scoped session continuity after Activity destruction, and service-lost-host recovery. This is a host-adapter foundation only, not BaseReadAloudService/HttpReadAloudService playback. No Gradle, CI, APK, server or UI redesign.

**源登记片段 2｜原始标题：** Migrate paragraph speech items, chunk queue and event-driven prefetch state

- 日期：2026-12-18。
- Migrated the pinned ParagraphItem/ParagraphPositionRange data model and ParagraphItems collector. It preserves stable display-item identity, UTF-16 canonical chapter offsets across split/reflowed text, source-order HTML text/images, title identity and image progress positions without changing rendered layout.
- Migrated ParagraphSpeechQueue, ParagraphPrefetchState and SpeechFollowState. Speech chunks honor engine input limits, sentence boundaries and surrogate pairs; prefetch counts complete readable display items, is event-driven with one attempt/load per target, and discards stale session results; manual detachment can continue speech without moving the visible reader.
- Added pinned ParagraphItems, speech-queue, prefetch-state and follow-state regression sources. These are pure model/service helpers; no ReadAloud/MediaSession/reader UI was added or changed. Tests are present but unexecuted; no Gradle, CI, APK or server action.
- Remaining playback dependency graph: BaseReadAloudService, HttpReadAloudService, ReadAloud/TTSReadAloudService and notification/MediaSession lifecycle still depend on the pinned ReadBookActivity, TextChapter, ChapterProvider, ParagraphAloudHighlight/ParagraphPosition and reader state owners absent from this WebView-based host. Map and adapt real reader contracts; do not add empty placeholders or claim playback works.

### 第二类专属编号 49｜全局登记 1580

**原始标题：** Add UTF-16 paragraph mapping and read-aloud progress synchronization (PARTIAL)

- 日期：2026-12-18。
- Added `ReadAloudTextMap` to normalize CRLF/CR and produce stable paragraph ranges in UTF-16 coordinates, matching Kotlin String and WebView JavaScript offsets (including supplementary-plane emoji).
- Reader paragraph DOM now carries invisible `data-read-aloud-start/end` attributes; the fallback document path does the same. The host snapshot exposes paragraph ranges, supports previous/next chapter requests, and can scroll the existing WebView to a spoken UTF-16 position without changing reader styling/layout.
- The weak registry now retains the last immutable snapshot after Activity detach and exposes `hostAvailable=false`; a future service can finish the current chapter and stop safely at the boundary if the Activity host disappears. Session clear does not detach an active reader.
- Added UTF-16 map, registry, reader host and markup regression sources; not executed.
- NOT CLOSED: current `ChapterContent` is text-only and has no typed image anchors; Activity destruction still loses the live ReadingEngine/TOC session, so background playback cannot yet load the next chapter without a process-scoped session. BaseReadAloudService/HttpReadAloudService remain open. No Gradle, CI, APK, server or UI redesign.

### 第二类专属编号 50｜全局登记 1581

**原始标题：** Add process-scoped read-aloud session with retained ReadingEngine/TOC

- 日期：2026-12-18。
- Added `ReadAloudReaderSession`, which owns the existing `ReadingEngine` instance, source/book identity, immutable `BookChapter` TOC, current text/paragraph snapshot and UTF-16 progress. It serializes chapter loads and can load previous/next chapters without an Activity.
- Connected `SourceChapterActivity` to create one session, publish TOC updates and chapter snapshots, and attach the host plus session to the registry. The registry now supports explicit service retain/release, preserves a session after Activity destruction only while retained, and clears it when the service releases it.
- Added regression sources for loading the next chapter through the existing engine after retention and clamping UTF-16 progress. Test sources are present but unexecuted.
- NOT CLOSED: no typed image anchors yet because `ChapterContent` is text-only; BaseReadAloudService/HttpReadAloudService still need to retain/release and consume this session. No Gradle, CI, APK, server or UI redesign.

### 第二类专属编号 51｜全局登记 1582

**原始标题：** Add typed chapter image anchors with UTF-16 offsets

- 日期：2026-12-18。
- Extended `ChapterContent` with typed `ChapterImageAnchor` entries (resolved source URL, alt text, stable ID and UTF-16 text offset) plus an explicit `imageAnchorsComplete` flag. Existing constructors remain source-compatible through default fields; cached ChapterContent now carries the additional metadata.
- Replaced text-only HTML cleanup with ordered image-node extraction. Image nodes do not inject visible placeholder characters; offsets point into the exact normalized text. Relative image URLs resolve against the final response URL; missing/unresolvable URLs mark the mapping incomplete.
- Preserved image offsets across content fragments and paginated pages. If JavaScript `replaceRegex` or book text purification changes the body text, anchors are dropped and completeness is set false rather than retaining stale offsets.
- Propagated image anchors through the process-scoped ReadAloudReaderSession and active reader snapshot. Added parser, pagination, replacement-invalidation and session propagation regression sources; not executed.
- The existing reader still does not render images; this change only preserves image positions for read-aloud synchronization and does not alter UI. BaseReadAloudService/HttpReadAloudService remain open. No Gradle, CI, APK or server action.

### 第二类专属编号 52｜全局登记 1583

**原始标题：** Migrate ChapterStopTimer policy helper

- 日期：2026-12-18。
- Migrated the pinned pure `ChapterStopTimer` policy helper: bounded chapter-stop count, natural chapter-completion countdown, and sleep-timer increment policy.
- Added focused unit tests for bounds, completion, disabled state and timer increment behavior. Upstream static tests that assume unrelated AudioPlayService/SleepTimerDialog files were intentionally not copied.
- This is a BaseReadAloudService dependency only; it does not yet wire notifications, service lifecycle or playback. Tests not executed; no Gradle, CI, APK or server action.

### 第二类专属编号 53｜全局登记 1584

**原始标题：** Bridge reader snapshots into the existing paragraph speech queue

- 日期：2026-12-18。
- Added `ReadAloudParagraphMapper`: converts typed reader paragraph/image anchors into the existing `ParagraphItem`/`ParagraphPositionRange` model consumed by `ParagraphSpeechQueue`.
- Text paragraphs are split at image offsets so speech chunks retain exact UTF-16 chapter positions; image items remain zero-width, ordered display items and are excluded from spoken text by the existing queue. Unresolved image URLs are not fabricated; surrounding text remains speakable.
- Added regression sources for image/text ordering, supplementary-character offsets, unresolved images and speech-queue continuity. Tests not executed.
- This prepares BaseReadAloudService integration but does not yet start playback or alter reader UI. No Gradle, CI, APK or server action.

### 第二类专属编号 54｜全局登记 1585

**原始标题：** Add foreground TTS playback service over the retained reader session

- 日期：2026-12-18。
- Added `ReadAloudPlaybackService`, an Android foreground service that retains/releases the existing `ReadAloudReaderSession`, consumes `ReadAloudParagraphMapper` + `ParagraphSpeechQueue`, and speaks the current chapter through the platform `TextToSpeech` engine.
- Added MediaSession transport controls and media metadata, audio-focus handling (including transient-focus resume), noisy-audio pause, a non-reference-counted partial wake lock, foreground media-playback notification/channel, and explicit teardown of TTS, MediaSession, focus, wake lock, notification and retained session.
- Playback progress is mapped back to UTF-16 chapter offsets and synchronized through `ReadAloudReaderHostRegistry`. Previous/next chapter requests use the active reader host when available and the retained `ReadingEngine` session after Activity detach. Stale utterance/chapter callbacks are fenced by a generation counter; pause/resume retains the current speech offset.
- Registered the service with `mediaPlayback` foreground type and added the required foreground-service/wake-lock permissions. Added a source-contract regression test.
- This is an adapted playback-service foundation, **not full pinned BaseReadAloudService parity**: phone-call listener/preferences, chapter-stop/sleep-timer wiring, upstream ReadAloud facade, explicit MediaButtonReceiver integration, HTTP TTS service and reader UI entry point remain open. The existing reader UI/layout is unchanged; service start is exposed as an API but not wired into a menu.
- Tests not executed. No Gradle, CI, APK, artifact download or server action.

### 第二类专属编号 55｜全局登记 1586

**原始标题：** Migrate active-session headset and media-button routing

- 日期：2026-12-18。
- Added a dedicated `ReadAloudMediaButtonReceiver` and registered it for `ACTION_MEDIA_BUTTON`. The active playback service supplies the explicit mutable broadcast PendingIntent required for the system to attach the KeyEvent.
- Routes PLAY/PAUSE/PLAY_PAUSE/HEADSETHOOK/NEXT/PREVIOUS/STOP only to an already-running playback service; the receiver never starts an orphan foreground service when no read-aloud session exists.
- Honors the pinned `mediaButtonPerNext` preference: previous/next keys navigate chapters when enabled, otherwise they skip to the adjacent complete speech item using `ParagraphSpeechQueue.adjacentItemStart`, preserving multi-chunk paragraph identity. Chapter-boundary fallback uses the retained reader session.
- Added receiver/manifest/service contract assertions. Tests not executed; no Gradle, CI, APK or server action. No reader UI changes.
- Remaining BaseReadAloudService gaps include phone-call state handling/preferences, ChapterStopTimer and sleep-timer state/event/notification wiring, upstream ReadAloud facade and HTTP TTS service integration.

### 第二类专属编号 56｜全局登记 1587

**原始标题：** Migrate incoming-call pause/resume policy and live preference wiring

- 日期：2026-12-18。
- Matched the pinned `BaseReadAloudService` condition: phone-state monitoring is enabled only when both `ignoreAudioFocus` and `pauseReadAloudWhilePhoneCalls` are true. Changes to either default SharedPreferences key register/unregister the listener while the service is alive.
- Added runtime `READ_PHONE_STATE` permission handling and manifest declaration. The listener pauses only if playback was active when ringing began, resumes on `CALL_STATE_IDLE` only for that service-paused session, and leaves `CALL_STATE_OFFHOOK` unchanged. Permission denial or revocation fails closed; teardown unregisters listener/preferences and clears pending resume state.
- Extracted `ReadAloudCallPausePolicy` and added regression sources for ringing/idle, already-paused playback, OFFHOOK and reset; extended service/manifest contract assertions. Tests NOT EXECUTED.
- This closes the incoming-call preference/listener edge for the adapted playback service; it does not claim full `BaseReadAloudService` parity. ChapterStopTimer/sleep-timer lifecycle and notification/event wiring, upstream ReadAloud facade, HttpReadAloudService and reader UI entry point remain open. No UI layout changes. No Gradle, CI, APK or server action.

### 第二类专属编号 57｜全局登记 1588

**原始标题：** Wire chapter-stop and sleep-timer state into foreground playback

- 日期：2026-12-18。
- Connected the pinned `ChapterStopTimer` policy to real playback lifecycle: natural chapter completion decrements the chapter-stop count; reaching zero stops the service before loading another chapter. Manual chapter navigation does not consume the count.
- Added minute timer initialization from the existing `ttsTimer` preference, bounded set/add timer operations, chapter-stop configuration, a cancellable minute loop, and pause-aware countdown (paused playback does not consume minutes; chapter-loading transitions do not accidentally pause the timer).
- Published `READ_ALOUD_DS` and `READ_ALOUD_CHAPTER_STOP` updates through the existing EventBus, reflected remaining time/count in the playback notification, and added an “延长定时” notification action plus service dispatch APIs for the upcoming ReadAloud facade.
- Timer job and ChapterStopTimer state are cleared on service teardown. Extended service contract regression assertions. Tests NOT EXECUTED; no Gradle, CI, APK or server action. Existing reader UI/layout unchanged.
- Remaining: migrate the upstream `ReadAloud` control facade, pinned `HttpReadAloudService`, playback lifecycle edge coverage, and reader UI entry point.

### 第二类专属编号 58｜全局登记 1589

**原始标题：** Add a typed ReadAloud control facade over the retained session (PARTIAL)

- 日期：2026-12-18。
- Added `io.legado.app.model.ReadAloud` as the single public control facade for the current Badcat playback session. Play requires an explicit retained session ID and UTF-16 start position; pause/resume/stop, previous/next paragraph, previous/next chapter and sleep-timer commands route to the existing `ReadAloudPlaybackService`.
- Added service-side main-thread dispatch methods and an `isRun` state view. Commands are rejected when no playback service is active; no orphan service or second reader/session is created.
- Added facade contract regression source. Tests NOT EXECUTED. This is the current-session control subset, not full pinned upstream facade parity: upstream engine selection/HTTP-TTS ownership, ReadBook follow-state, event-bus play entry and HttpReadAloudService integration remain open. No reader UI changes. No Gradle, CI, APK or server action.

### 第二类专属编号 59｜全局登记 1590

**原始标题：** Migrate pinned HTTP TTS request, validation and atomic audio preparation (PARTIAL)

- 日期：2026-12-18。
- Added `HttpTtsSpeechEngine`: resolves speech text/rate through the existing `AnalyzeUrl` shared transport and `HttpTTS` source context, including source headers/CookieStore, source variable, login header and `loginCheckJs` response transformation.
- Validates returned content type, rejects text/JSON and empty audio, checks cancellation through the existing `checkedAudioStream` + `downloadCancellable` path, and publishes completed files through `HttpTtsFileCache`. Cache identity includes chapter, URL, rate, source variable, login header and exact speech text.
- Migrated pinned pause-duration normalization, paragraph/chapter pause predicates, 12-item queue capacity, and PCM silent-WAV generation. Added focused helper/provider contract regression sources. Tests NOT EXECUTED.
- Boundary: provider and cache preparation are implemented but not yet connected to ExoPlayer playback or per-book/global TTS engine selection. No claim of `HttpReadAloudService` completion; no reader UI changes. No Gradle, CI, APK or server action.

### 第二类专属编号 60｜全局登记 1591

**原始标题：** Connect HTTP TTS audio preparation to the retained-session player (PARTIAL)

- 日期：2026-12-18。
- `ReadAloudPlaybackService` resolves HTTP TTS selection from persisted book `ReadConfig.ttsEngine` first, then global `appTtsEngine`; numeric IDs resolve through the existing `appDb.httpTTSDao`. Missing/invalid selection falls back to platform TextToSpeech.
- Connected `HttpTtsSpeechEngine.prepareAudio` to Media3 ExoPlayer within the same foreground service, MediaSession and retained `ReadAloudReaderSession`. It plays atomic cached/downloaded paragraph audio, maps paragraph-start progress to UTF-16 offsets, inserts pinned pause audio only between distinct paragraph items, and continues across chapters using the existing reader session.
- Pause/resume preserves a prepared ExoPlayer item; cancellation during download closes the active response stream, fences stale callbacks and restarts through the atomic cache path. Chapter/paragraph navigation clears the prior media item and request. ExoPlayer is released with the service. Added service integration contract regression source. Tests NOT EXECUTED.
- Boundary: this is non-streaming sequential HTTP TTS playback. Pinned streaming queue/prefetch, full retry/fallback/error parity, named system-TTS engine selection, complete ReadAloud follow/event-bus facade and reader UI entry point remain open. No UI layout changes. No Gradle, CI, APK or server action.

### 第二类专属编号 61｜全局登记 1592

**原始标题：** Migrate per-book/global HTTP and named system TTS engine selection

- 日期：2026-12-18。
- Reproduced pinned `ReadAloud.ttsEngine` precedence: a nonblank per-book `Book.ReadConfig.ttsEngine` overrides global `appTtsEngine`. Numeric values resolve through the existing `HttpTTSDao`; JSON `SelectItem<String>` values select the named Android system TTS engine; blank/invalid/missing HTTP IDs fall back to the default system engine.
- Deferred TextToSpeech construction until the reader session and engine choice are known. Added initialization-generation fencing so stale async callbacks from a replaced engine/session cannot start playback; switching to HTTP TTS shuts down system TTS, switching back releases ExoPlayer, and an unavailable named system engine falls back once to the platform default. Engine lookup failure safely falls back to default system TTS.
- Added pure engine-selection regression tests and expanded service integration contract coverage. Tests NOT EXECUTED. No Gradle, CI, APK or server action. Reader UI/layout unchanged.

### 第二类专属编号 62｜全局登记 1593

**原始标题：** Add bounded, cancellable HTTP TTS paragraph-file prefetch (PARTIAL)

- 日期：2026-12-18。
- While the current HTTP TTS paragraph plays, the retained-session service now prefetches up to the next eleven paragraph audio files through the existing `HttpTtsSpeechEngine` and atomic cache (current item + at most eleven prefetched = 12-item bound).
- Added a pure prefetch-end calculation and regression cases for empty, short, full and out-of-range windows. Prefetch is opportunistic: errors do not interrupt the current paragraph; foreground playback retries a missing file on demand.
- Prefetch is generation-fenced and cancelled on pause, seek, chapter change, engine replacement and service teardown; stream cancellation closes the active response through the existing cancellable downloader. Added service integration contract assertions. Tests NOT EXECUTED.
- Boundary: this is bounded file prefetch, not the pinned Media3 streaming playlist/12-item player queue. Streaming DataSource/Downloader queue and full retry/fallback parity remain open. No reader UI changes. No Gradle, CI, APK or server action.

### 第二类专属编号 63｜全局登记 1594

**原始标题：** Migrate the HTTP TTS streaming DataSource/Downloader owners (PARTIAL)

- 日期：2026-12-18。
- Added a response-owning `HttpTtsSpeechEngine.openAudioStream`: it uses the same pinned `AnalyzeUrl` request, source headers/CookieStore, loginCheckJs and audio validation, and closes the OkHttp response when Media3 closes the supplied stream.
- Added `HttpTtsStreamingMediaSourceFactory` with Media3 `SimpleCache` (128 MiB LRU), `CacheDataSource`, `CacheDataSink`, existing `InputStreamDataSource`, `DefaultMediaSourceFactory` and `DefaultDownloaderFactory`. The upstream supplier opens audio only through `HttpTtsSpeechEngine`; no independent HTTP client/cookie owner is created.
- Added stable media IDs containing session ID, playback generation and paragraph index, plus source-contract tests for stream ownership, cache/downloader construction and ID fencing. Tests NOT EXECUTED.
- Boundary: streaming DataSource/Downloader factory is source-present but not yet connected to the active ExoPlayer playlist or bounded downloader worker. Do not mark streaming queue or full `HttpReadAloudService` complete. No UI changes. No Gradle, CI, APK or server action.

### 第二类专属编号 64｜全局登记 1595

**原始标题：** Connect HTTP TTS streaming to the retained-session ExoPlayer queue (PARTIAL)

- 日期：2026-12-18。
- Connected `HttpTtsStreamingMediaSourceFactory` to `ReadAloudPlaybackService` when `PreferKey.streamReadAloudAudio` is enabled; the existing non-streaming cached-file path remains the fallback when disabled.
- Added a bounded Media3 playlist producer and bounded Downloader channel. Player queue capacity includes speech and inserted pause items and is capped at 12; the producer waits for slots, the worker is cancellable, and completed playlist items are trimmed on media transitions.
- Added session/generation/index-fenced speech and pause media IDs. Media transitions synchronize speech index, pause state and UTF-16 paragraph-start progress. Queue completion advances the retained reader session to the next chapter; pause/resume retains the streaming playlist. Seek, chapter replacement, engine replacement and service teardown invalidate the queue and close the active downloader/cache owner.
- Added source-contract assertions for service connection, bounded queue, media transitions and cancellation. Tests NOT EXECUTED. No Gradle, CI, APK or server action; existing reader UI/layout unchanged.
- Boundary: runtime playback, real TTS provider behavior, retry/silent fallback parity, cross-chapter speculative prefetch and full upstream ReadAloud follow/EventBus parity remain unverified/open. This is not full `HttpReadAloudService` parity.

### 第二类专属编号 65｜全局登记 1596

**原始标题：** Match HTTP TTS retry, silent fallback and empty streaming-queue completion (PARTIAL)

- 日期：2026-12-18。
- Matched pinned HttpReadAloudService.getSpeakStream: consecutive network timeout/connection errors retry until the shared counter exceeds five; other download/provider errors use the upstream silent MP3 fallback until that same threshold; a successful audio response resets the counter.
- ScriptException and Rhino WrappedException propagate instead of being converted to silence. Both cached-file preparation and Media3 streaming use the same response-owning stream/error policy; cancellation still closes the active response. The fallback uses the repository's existing R.raw.silent_sound.
- Closed the 1595 empty-playlist edge: if a streaming producer finishes without adding any speech/pause media item (for example, all speech chunks are blank), the retained session advances instead of waiting forever for STATE_ENDED.
- Added focused policy regression cases for network retry limit, non-network silent fallback, threshold failure and success reset, plus service contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK or server action; reader UI/layout unchanged.
- Boundary: actual provider playback, streaming body-read failures after a stream is handed to Media3, cross-chapter speculative prefetch and full upstream ReadAloud follow/EventBus parity remain unverified. This is not full HttpReadAloudService parity.

### 第二类专属编号 66｜全局登记 1597

**原始标题：** Add next-chapter HTTP TTS prefetch and ReadAloud follow-state parity (PARTIAL)

- 日期：2026-12-18。
- Added a serialized, non-mutating ReadAloudReaderSession.prefetchChapter(index) path. It reuses the retained ReadingEngine and TOC, shares the chapter-load mutex, and returns an immutable next-chapter snapshot without replacing the current speech/reader cursor.
- HTTP TTS now speculatively prepares the first ten readable speech items of the next chapter into the existing atomic cache. The job is generation-fenced, cancellable with the existing prefetch lifecycle, opportunistic on failure, and runs for streaming and non-streaming HTTP TTS playback.
- Connected upstream follow semantics to the existing SpeechFollowState: start/stop restores follow; manual chapter navigation detaches it; READ_ALOUD_FOLLOW is posted on state changes; the typed ReadAloud facade exposes follow state and detach/restore controls. Detached speech progress no longer scrolls the visible reader.
- Chapter advancement now uses the speech snapshot's exact chapter index. When follow is detached, it loads the next speech chapter through the retained session rather than incorrectly advancing from the manually navigated visible chapter. When following, it requests that exact chapter index through the active reader host.
- Added regression sources for non-mutating chapter prefetch, detached progress, follow facade and host/service wiring. Tests NOT EXECUTED. No Gradle, CI, APK or server action; reader UI/layout unchanged.
- Boundary: prefetch timing/benefit and TTS provider concurrency are not runtime-verified; upstream page-level follow/highlight and paragraph-mode lifecycle/EventBus events are not fully reproduced. This does not claim full ReadAloud/HttpReadAloudService parity.

### 第二类专属编号 67｜全局登记 1598

**原始标题：** Restore read-aloud playback/progress and paragraph lifecycle EventBus signals (PARTIAL)

- 日期：2026-12-18。
- Matched pinned BaseReadAloudService event contracts: ALOUD_STATE now emits Status.PLAY, Status.PAUSE, and Status.STOP; TTS_PROGRESS emits the bounded UTF-16 speech offset; paragraph start/stop events carry the upstream ParagraphTtsStart and ParagraphTtsStopped payload shapes.
- Exposed the current speech chapter index and chapter UTF-16 start through the ReadAloud facade; values track snapshot changes and progress, and reset when the active service stops.
- Corrected the existing playback-service contract test to assert the exact-index chapter load introduced in 1597 rather than the superseded loadNext/loadPrevious calls.
- Added source-contract assertions for playback state, progress, paragraph lifecycle events, and facade cursor fields. Tests NOT EXECUTED. No Gradle, CI, APK or server action; reader UI/layout unchanged.
- Boundary: event producers and payload contracts are source-connected, but no reader-side subscriber/highlight renderer is wired to these events yet; full upstream playByEventBus, paragraph-reader entry/exit and page-level follow/highlight behavior remain open.

### 第二类专属编号 68｜全局登记 1599

**原始标题：** Connect READ_ALOUD_PLAY EventBus entry to retained-session playback (PARTIAL)

- 日期：2026-12-18。
- Added the pinned READ_ALOUD_PLAY Bundle producer (play, pageIndex, startPos) to ReadAloud.playByEventBus.
- The active playback service now subscribes once per service instance, dispatches events on its main thread, routes valid requests through the retained reader session, and closes the AutoCloseable subscription during teardown. play=false prepares the selected position without automatically resuming playback.
- The current Badcat reader stores whole-chapter UTF-16 offsets but has no page-offset table. Page zero is mapped directly to the chapter offset; non-zero page indexes are explicitly rejected rather than silently producing a wrong location. The event path is available only while the playback service is active, matching the upstream observer lifecycle.
- Added regression source for page-zero clamping and unsupported page rejection, plus facade contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK, server action or UI/layout change.
- Boundary: non-zero page mapping, reader-side progress/highlight subscribers, paragraph-reader entry/exit and full page-level follow remain open. Third-category ReadAloud work remains PARTIAL.

### 第二类专属编号 69｜全局登记 1600

**原始标题：** Connect reader-side paragraph speech events and transient WebView highlight (PARTIAL)

- 日期：2026-12-18。
- The existing SourceChapterActivity now subscribes to paragraph-start, paragraph-stop, playback-stop and follow-detached events. Each subscription is closed during Activity teardown; callbacks are book/session/chapter filtered before touching the current reader.
- Paragraph start events select the matching WebView paragraph by its canonical UTF-16 chapter offset. The existing syncReadAloudProgress path now applies the same active paragraph marker while scrolling to speech progress. Playback stop, matching paragraph stop and follow detach clear the marker.
- Added a subtle transient CSS state to the existing reader paragraph style; it does not add controls, alter layout or replace user CSS profiles. No pagination or paragraph-reader screen was introduced.
- Extended reader-host contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK, server action or UI-layout redesign.
- Boundary: reader-side TTS_PROGRESS still uses the existing host progress bridge rather than a separate EventBus observer; paragraph-reader entry/exit and page-level paging/follow semantics remain open.

### 第二类专属编号 70｜全局登记 1601

**原始标题：** Connect paragraph-item playback commands to the retained reader session (PARTIAL)

- 日期：2026-12-18。
- Added the pinned paragraph-play and paragraph-chapter command entry points to the existing typed ReadAloud facade and the single foreground playback service. Commands carry the retained session ID, canonical UTF-16 position, optional stable paragraph item ID, requested play state and preserve-playback-state flag; stale/mismatched session commands are rejected.
- Paragraph start resolves the requested stable item ID before falling back to the canonical chapter offset, then enters the same existing TTS/HTTP-TTS queue, cache, progress and EventBus lifecycle. Paragraph chapter navigation is accepted only while paragraph mode is active and follow is attached. No second service, reader screen, UI control or layout change was introduced.
- Added focused queue-index and facade/service contract regression sources. Tests NOT EXECUTED. No Gradle, CI, APK, server action or UI-layout redesign.
- Boundary: the original Legado paragraph-reader viewport/session, visible paragraph-mode preference switching, paused viewport restore, and non-zero paginated page mapping remain unsupported by the current WebView host; this entry point does not claim full paragraph-reader UI parity.

### 第二类专属编号 71｜全局登记 1602

**原始标题：** Fence and cancel paragraph chapter transitions (PARTIAL)

- 日期：2026-12-18。
- Added explicit paragraph-chapter waiting state and a retained Job for detached-session chapter loading. Starting a new chapter transition cancels the previous detached load; results are accepted only for the current playback generation, and paragraph-mode results additionally require the service to still be waiting for that chapter. Preparing the accepted snapshot clears the waiting state.
- Added a facade/service cancellation entry matching the pinned cancelParagraphChapterPlayback lifecycle: it invalidates the generation, cancels the retained detached load, stops current TTS/HTTP playback, clears transient paragraph announcement state and leaves playback paused. Service teardown also cancels the chapter job. Existing follow-attached host callbacks remain generation-fenced even though the Activity host does not expose a cancellable request handle.
- Added focused generation/wait-state unit regression sources and service/facade contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK, server action or UI/layout change.
- Boundary: upstream's ReadBook-owned paragraph viewport, detached manual-navigation fallback and complete page/session transition behavior remain unsupported by the WebView host; no UI was added and third-category completion is not claimed.

### 第二类专属编号 72｜全局登记 1603

**原始标题：** Make attached reader-host chapter requests cancellable (PARTIAL)

- 日期：2026-12-18。
- Extended the retained reader-host contract with a cancellation hook. SourceChapterActivity now assigns a generation to each read-aloud chapter request, checks it before starting and before rendering worker results, and invalidates it on cancellation/teardown. A stale completion can no longer overwrite a newer chapter or deliver an obsolete callback.
- ReadAloudPlaybackService retains the active host request owner and cancels it when a paragraph chapter transition is superseded, explicitly cancelled, a new session starts, or the service is destroyed. Detached session loads continue to use the cancellable Job path added in 1602. Existing reader controls/layout are unchanged.
- Added reader-host and service contract assertions plus a host cancellation regression. Tests NOT EXECUTED. No Gradle, CI, APK, server action or UI/layout change.
- Boundary: cancellation invalidates host completion/rendering but does not interrupt an already-running synchronous engine call on the Activity's single-thread executor; upstream paragraph-reader viewport and detached manual-navigation fallback remain open.

### 第二类专属编号 73｜全局登记 1604

**原始标题：** Preserve detached paragraph chapter navigation semantics (PARTIAL)

- 日期：2026-12-18。
- Added a visible-reader chapter navigation request to the retained host contract. When paragraph playback is active and follow is attached, changeParagraphChapter continues moving the speech chapter through the retained service/session. When the service is absent, not in paragraph mode, or follow is detached, the command now falls back to the existing SourceChapterActivity chapter navigation path, which detaches speech follow and moves only the visible reader.
- Added host and facade/service contract regression assertions. Existing reader buttons, layout and WebView document remain unchanged. Tests NOT EXECUTED; no Gradle, CI, APK or server action.
- Boundary: original Legado paragraph-reader viewport and paragraph-mode preference/UI entry remain unsupported; this only closes the chapter-navigation fallback contract for the existing WebView reader.

### 第二类专属编号 74｜全局登记 1605

**原始标题：** Remove misplaced reader-session initialization from book detail (FIXED, TEST NOT RUN)

- 日期：2026-12-18。
- Removed an invalid paragraph read-aloud session assignment from the SourceBookActivity setup. The assignment referenced readAloudSessionId and readAloudSession, which are members of the later SourceChapterActivity class, and accessed the lateinit engine before its initialization. The actual reader-session initialization remains in SourceChapterActivity after its engine is created.
- Added a source-contract regression asserting that the book-detail Activity section does not reference reader-session state. No reader controls, layout, WebView document, UI, data, or upstream engine behavior changed.
- Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, or original-app/data action.
- Boundary: this closes only the misplaced initialization defect; it does not claim completion of the original paragraph-reader viewport/session or full ReadAloud parity.

### 第二类专属编号 75｜全局登记 1606

**原始标题：** Initialize the retained reader session in the reader Activity (FIXED, TEST NOT RUN)

- 日期：2026-12-18。
- Corrected the 1605 relocation: SourceChapterActivity now initializes its ReadAloudReaderSession immediately after creating the ReadingEngine and reading source/book identifiers, before ReadAloudReaderHostRegistry.attach. The misplaced detail-Activity reference remains removed. This prevents the reader's lateinit session from being accessed before initialization when the host registers.
- Added a source-contract regression checking the required order: engine creation < session initialization < host registration. The existing regression also ensures SourceBookActivity has no reader-session references. No UI/layout, WebView, book data, engine semantics, or original app/data changed.
- Tests NOT EXECUTED. No Gradle, CI, APK, workflow, or server action.
- Boundary: fixes reader-session initialization ordering only; the original paragraph-reader viewport/session, entry/exit controls and page-level paging semantics remain open.

### 第二类专属编号 76｜全局登记 1607

**原始标题：** Coordinate manual reader viewport scrolling with speech follow (PARTIAL, TEST NOT RUN)

- 日期：2026-12-18。
- Compared the pinned Legado `ParagraphScrollState` / `ParagraphReadView` behavior with the existing WebView reader. The upstream contract distinguishes manual user scrolling from programmatic viewport restoration, invalidates stale speech-follow requests when the user navigates, and rejects delayed positioning callbacks from superseded generations.
- Added the same scroll-state coordinator to the existing WebView host. Touch-drag, seek-bar and volume-page navigation detach speech follow; user scroll invalidates pending speech/restore work. Chapter/document replacement fences delayed highlight callbacks by document version and chapter URL. Speech progress still uses the existing UTF-16 WebView paragraph mapping; no native paragraph screen or UI/layout change was introduced.
- Added focused state-machine unit tests and source-contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server or original-app/data action.
- Boundary: closes manual-scroll/programmatic-scroll/speech-follow arbitration only. Stable paragraph-item viewport persistence by item ID plus pixel offset, entry/exit switching, and non-zero page-index mapping remain open; third-category completion is not claimed.

### 第二类专属编号 77｜全局登记 1608

**原始标题：** Persist reader viewport by stable paragraph identity (PARTIAL, TEST NOT RUN)

- 日期：2026-12-18。
- The pinned ParagraphReadView viewport contract stores book URL, chapter URL, top paragraph item ID and pixel offset. The WebView reader previously persisted only absolute scrollY. The existing ReadAloudTextMap already generated stable `p:start:end` IDs, but neither HTML renderer exposed them as DOM attributes.
- Both normal and highlight-markup paragraph renderers now emit `data-read-aloud-id`. The existing reader captures the first visible paragraph plus its viewport-relative top offset, persists it alongside legacy scrollY, and restores by paragraph ID/offset after document load. Bookmarks retain their existing absolute-pixel behavior; missing/changed IDs fall back to legacy scrollY. No reader UI/layout or separate paragraph screen was added.
- The asynchronous item-ID restoration callback also refreshes the existing progress indicator after the final viewport position is known.
- Added focused viewport-snapshot parsing tests and source-contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server or original-app/data action.
- Boundary: stable viewport persistence is source-connected; native paragraph-mode entry/exit, accessibility list behavior and page-index mapping remain open. Third-category completion is not claimed.

### 第二类专属编号 78｜全局登记 1609

**原始标题：** Add removable experimental paragraph reading mode (PARTIAL, TEST NOT RUN)

- 日期：2026-12-18。
- Added an opt-in `experimental_paragraph_read_mode` switch to the existing Reader Settings page. It defaults OFF. The same SourceChapterActivity now hosts a RecyclerView paragraph list beside the retained WebView and switches visibility in place; no separate Activity or default reader UI change.
- The experimental list is built from the existing stable UTF-16 `ReadAloudTextMap` ranges. It carries item-ID/viewport-offset restoration across WebView/list entry and exit, chapter changes and pause/resume; manual list scrolling detaches speech follow; paragraph-start events highlight and optionally follow the active item. Volume paging, seek progress and chapter bookmarks have list-mode paths.
- The feature is deliberately isolated behind one preference key and `ReaderParagraphAdapter.kt`, so it can be removed later without changing the Legado engine, retained read-aloud service/session or default WebView reader. The regression contract checks that the optional mode remains inside the existing Activity.
- This is an experimental text-only vertical list, not a claim of full pinned `ParagraphReadView` parity: embedded chapter images, upstream native page/index mapping, and the complete upstream view-coordination/accessibility contract remain open. Existing WebView remains the default and fallback.
- Added a focused source-contract regression. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server or original-app/data action.
- Boundary: optional in-Activity paragraph presentation is source-connected; full upstream paragraph item/image/page semantics and third-category completion are not claimed.

### 第二类专属编号 79｜全局登记 1610

**原始标题：** Keep image-bearing chapters in the original WebView reader (PARTIAL, TEST NOT RUN)

- 日期：2026-12-18。
- Audited the 1609 experimental text-only paragraph list against the existing ChapterContent image-anchor contract. The adapter has no image-row renderer or source-aware image loading lifecycle, so entering it for an image-bearing chapter silently omitted chapter images.
- Added a fail-closed compatibility predicate: paragraph-list mode is allowed only when image anchors are complete and the chapter has zero image anchors. Chapters with images or incomplete image metadata remain in the original WebView reader, with a concise status explanation; if the current experimental list was active, it is exited before hiding the WebView.
- The preference remains opt-in/default-off and is not rewritten. No Legado engine, image transport, default UI, layout, chapter data or original app/data behavior changed.
- Added focused predicate unit coverage and a SourceChapterActivity source-contract assertion. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server or artifact action.
- Boundary: prevents silent image loss; full paragraph-mode image rows, image loading/zoom/accessibility and upstream page/index parity remain open. Third-category completion is not claimed.

### 第二类专属编号 80｜全局登记 1611

**原始标题：** Defer paragraph-mode activation until chapter content is ready (FIXED IN SOURCE, TEST NOT RUN)

- 日期：2026-12-18。
- Review of task 1610 found an ordering defect: the reader called applyParagraphModePreference during Activity creation, before the initial chapter was loaded. Empty image-anchor state could therefore activate the text-only list prematurely; a later image-bearing chapter might remain hidden because paragraphModeActive was already true.
- Paragraph mode now refuses activation while chapter text is empty. The current chapter's optional mode is reevaluated after the matching WebView document finishes loading, when ChapterContent text and image-anchor completeness are available. Existing image-bearing/incomplete-image fallback remains fail-closed.
- Added regression coverage for content-readiness gating and source-contract assertions for the early-return and post-document reevaluation. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Boundary: closes activation-order regression; image rows/loading in the experimental list and full upstream page/index parity remain open. Third-category completion is not claimed.

### 第二类专属编号 81｜全局登记 1612

**原始标题：** Render source-aware image rows in the optional paragraph reader (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Compared the pinned upstream ParagraphReadView/ParagraphItems image-row contract with the current chapter image-anchor model. The optional paragraph adapter now builds one ordered text/image row sequence from UTF-16 image offsets, splitting text rows around inline images and retaining image order at shared offsets and paragraph boundaries.
- Image rows use the existing shared Glide URL loader with the current source ID as sourceOrigin, so requests retain the app's source-aware HTTP/header/cookie path instead of issuing raw independent image requests. Recycled/detached image rows clear Glide requests. Speech highlighting continues to target only text rows using their canonical UTF-16 ranges; viewport/bookmark identity also accepts stable image anchor IDs.
- Complete image-anchor chapters may now use the opt-in paragraph list; incomplete image metadata still falls back to the original WebView. The default WebView reader and its UI remain unchanged.
- Added focused builder regressions for inline UTF-16 splitting, same-offset image order, paragraph-start and trailing images, plus activation-predicate coverage. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Boundary: image rows and source-aware loading are source-connected but not runtime-verified; full-screen image zoom/click behavior, exact upstream page/index mapping and full accessibility/view coordination remain open. Third-category completion is not claimed.

### 第二类专属编号 82｜全局登记 1613

**原始标题：** Preserve viewport handoff across mixed text/image rows (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Mixed image rows can split one legacy WebView paragraph ID into multiple UTF-16 text rows. The paragraph adapter now resolves the legacy `p:start:end` viewport ID to the first overlapping text row, preserving the existing entry/bookmark restoration path.
- When the first visible list row is an image, leaving paragraph mode now maps its viewport to the nearest adjacent text row before restoring the WebView. Reader teardown detaches the adapter so its attached Glide image requests are cleared. This avoids leaving stale image requests or losing the viewport solely because the anchor row has no matching WebView paragraph node.
- Added source-contract assertions for viewport ID resolution and adapter teardown. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Boundary: this closes the mixed-row viewport handoff and request teardown source paths; exact upstream page/index mapping, image zoom/click behavior and full accessibility coordination remain open. Third-category completion is not claimed.

### 第二类专属编号 83｜全局登记 1614

**原始标题：** Add zoomable preview for paragraph image rows (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Compared the pinned upstream ParagraphReadView image-row callback and PhotoView behavior. The optional paragraph adapter now exposes an image-row click callback; SourceChapterActivity opens the existing Legado PhotoView in a full-screen dialog. PhotoView retains its pinch/double-tap zoom and single-tap close interaction.
- Preview image requests reuse the existing Glide loader with OkHttpModelLoader.sourceOriginOption set to the current source ID; dismissing the dialog clears the image request. The feature remains inside the opt-in paragraph reader and does not change the default WebView UI.
- Added a source-contract regression for adapter click routing, PhotoView use, source-origin propagation and request cleanup. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Boundary: ChapterImageAnchor now retains upstream imageClick JS metadata, but source-defined click scripts are not yet executed in this optional list; the pinned source.evalJS context bridge remains open. Exact page/index mapping and complete accessibility/view coordination also remain open. Third-category completion is not claimed.

### 第二类专属编号 84｜全局登记 1615

**原始标题：** Preserve pinned image URL options and click-script metadata (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Compared the pinned `ReadBookActivity.oldClickImg` and `AnalyzeUrl.paramPattern` behavior. Chapter image parsing now separates the URL from the upstream comma-plus-JSON option suffix, resolves only the actual image URL, and retains the optional `click` script on `ChapterImageAnchor`.
- In the opt-in paragraph reader, images without a click script continue to open the existing zoomable preview. Images with a source click script no longer incorrectly open the preview; the UI reports that the script execution bridge is not yet connected. This is an explicit partial compatibility boundary, not a claim that the script executes. Default WebView reading UI is unchanged.
- Added a parser regression for URL-option separation and click-script retention. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Remaining: connect the pinned source.evalJS lifecycle with the exact `java`/`book`/`chapter`/`result` bindings and cancellation/lifecycle fencing before claiming click-script execution. Exact page/index mapping and complete accessibility/view coordination also remain open.

### 第二类专属编号 85｜全局登记 1616

**原始标题：** Execute source image click scripts in the pinned reader context (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Retained the original image `src` expression, including its comma-plus-JSON options suffix, separately from the resolved display URL. This preserves the upstream `result` binding without reconstructing or normalizing source text.
- Optional paragraph image taps with a `click` option now load the persisted BookSource, Book and current BookChapter, then invoke the already factory-installed `RhinoSourceScriptRuntime` BaseSource evaluator with native `book`, `chapter` and original `result` bindings. It reuses the existing source-scoped execution/cache locks and shared jsLib scope; no parallel Rhino engine is created. Taps without a click script still open the zoomable image preview.
- Reader lifecycle fences reject stale chapter/source context, cancel a previous click job when superseded, and cancel on Activity teardown. The default WebView UI is unchanged.
- Added parser metadata and reader-host contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Compatibility boundary: the current app's BaseSource evaluator binds `java` to the actual BaseSource object (which implements the JsExtensions contract); pinned legacy ReadBookActivity used its Activity-backed `SourceLoginJsExtensions` wrapper. Activity-only helper behavior is therefore not claimed as exact parity and must be closed separately. Runtime execution has not been validated.

### 第二类专属编号 86｜全局登记 1617

**原始标题：** Restore the pinned SourceLoginJsExtensions image-click host (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Added the pinned SourceLoginJsExtensions Java host over the existing RssJsExtensions; image-click scripts now receive this host as java, while the real persisted BookSource, Book, BookChapter and original result remain bound by source.evalJS.
- The reader now uses FragmentActivity so the existing lifecycle and support-Dialog APIs are available without switching to an AppCompat theme or changing the reader layout. RssJsExtensions accepts an explicit current-reader Book/BookChapter provider and retains its original global ReadBook/AudioPlay/VideoPlay fallback for existing callers.
- Migrated the pinned login callbacks, copy, browser and HTTP-TTS cache helpers. Cache clearing stops the current Badcat playback service before deleting its existing cacheDir/httpTTS files; it does not call the upstream-only upReadAloudClass() API.
- Added focused source-contract regression coverage for the host binding and reader-context provider. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Remaining: optional paragraph reader exact page/index mapping and full accessibility/view coordination. Third-category completion is not claimed.

### 第二类专属编号 87｜全局登记 1618

**原始标题：** Map paragraph-list indexes to canonical chapter positions and coordinate accessibility scrolling (PARTIAL, TEST NOT RUN)

- 日期：2026-12-18。
- Added one canonical UTF-16 position/index mapper for text and image rows. Image rows retain their source chapter offset but no longer inflate progress percentages or distort seek-bar targets; bookmark and viewport snapshots also persist a canonical UTF-16 fallback alongside stable item IDs.
- Paragraph-mode seek now resolves the requested chapter position to the containing text/image row; displayed progress follows the top row's chapter offset instead of the RecyclerView row count.
- Matched the pinned ParagraphReadView accessibility scroll contract: accessibility scroll-forward/backward/up/down actions detach read-aloud follow and invalidate stale user-scroll state. Switching between the optional list and WebView explicitly hides the inactive view's accessibility descendants.
- Added pure position-mapping regressions and reader-host source-contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Remaining: the current reader is continuous WebView/RecyclerView content, not the pinned TextChapter paged layout. Non-zero READ_ALOUD_PLAY pageIndex therefore still has no truthful page-offset table; accessibility focus transfer between modes and upstream TextChapter page-based progress remain open. Third-category completion is not claimed.

### 第二类专属编号 88｜全局登记 1619

**原始标题：** Complete paragraph-list accessibility actions and end-of-list coordination (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Added the pinned paragraph text accessibility action as a separate “阅读操作” action routed to the existing reader-tools menu; normal text selection remains available and is not intercepted. Image rows retain their accessible descriptions and click behavior.
- Added the upstream trailing-space behavior to the optional RecyclerView: the final row can be positioned at the top of the viewport, and item decorations are recalculated when either the list viewport or the final row's measured height changes (including image load).
- Together with 1618, accessibility scroll actions detach speech follow and inactive WebView/list descendants are hidden while switching modes. The default WebView reader and its UI remain unchanged.
- Added reader-host and adapter source-contract assertions. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Remaining: a truthful page-offset table for non-zero READ_ALOUD_PLAY pageIndex and upstream TextChapter page-based progress; current WebView/RecyclerView reader has no pinned paged TextChapter layout. Third-category completion is not claimed.

### 第二类专属编号 89｜全局登记 1620

**原始标题：** Audit the pinned TextChapter page-offset dependency closure (AUDIT COMPLETE, MIGRATION OPEN)

- 日期：2026-12-18。
- Confirmed the pinned `READ_ALOUD_PLAY` contract: `BaseReadAloudService.newReadAloud()` resolves the chapter start as `TextChapter.getReadLength(pageIndex) + startPos`; `getReadLength()` returns the selected `TextPage.chapterPosition`. Page indexes are therefore generated by actual `TextChapterLayout` output, not by a fixed character count or a RecyclerView row number.
- Compared the pinned reader tree at `330e606c4d57e08adc056ff8ab7a4132c784da9` with current main: 49 upstream files exist under the page/paragraph reader packages; only 2 are present in the current corresponding package paths (47 missing). The selected core layout files (`TextChapterLayout`, `ChapterProvider`, `TextLine`, `TextPage`, column types) also import 64 project symbols not resolved by the current tree-path check, including `BookContent`, `ReadBookConfig`, image/review helpers, text metrics, drawing and canvas-recording support.
- The existing `SourceChapterActivity` uses WebView plus an optional RecyclerView and retains whole-chapter UTF-16 coordinates. It has no `TextChapter`/`TextPage` instances or measured page-start table. Treating RecyclerView row indexes, WebView scroll fractions, or estimated character lengths as pinned page indexes would be incorrect.
- No production code or test source changed in this audit. The existing page-zero path remains valid; non-zero page indexes remain explicitly rejected rather than mapped to a guessed offset. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Next implementation: port the minimum pinned `BookContent -> TextChapterLayout -> TextChapter/TextPage.chapterPosition` layout path as a non-visual page-offset provider, close its exact config/image/text-metric dependencies and isolate its global `ChapterProvider` state/lifecycle. Feed its measured offsets into the existing retained read-aloud service without replacing the default WebView UI. Add fixture coverage for page starts, page-local `startPos`, incomplete layout and cancellation before enabling non-zero page indexes.

### 第二类专属编号 90｜全局登记 1621

**原始标题：** Prove the pinned page-layout path cannot run against shared reader globals (AUDIT COMPLETE, ISOLATION OPEN)

- 日期：2026-12-18。
- Inspected the exact pinned implementations rather than introducing a speculative adapter. `TextChapterLayout` is 1,827 lines and directly reads `ChapterProvider` global layout metrics/paints in 36 places and `ReadBookConfig` in 12 places; it also reaches `AppConfig`, `ReadBook`, `ImageProvider`, `JsSourceReview`, `appDb` and `BookHelp`. `TextPage` and `TextLine` also read the same global provider/config and allocate/use canvas-recording and drawing objects.
- `ChapterProvider` is a process-wide mutable object. Its style/layout/size paths replace shared paints, dimensions, metrics and review-provider state; `upViewSize` can post `EventBus.UP_CONFIG`. `TextChapterLayout` starts asynchronous IO work, may save source images, resolves image dimensions, refreshes global review columns, and owns a cancellable page channel. A background call would therefore share state and side effects with other readers, not merely calculate offsets.
- A synchronized wrapper is insufficient: ordinary reader code does not acquire that wrapper, and the upstream singleton exposes shared mutable fields. Calling `upStyle`/`upViewSize` or constructing the pinned layout in the current WebView reader could alter live reader state. Do not do so.
- No production code or test source changed. The page-zero path remains valid; non-zero page indexes remain rejected until an isolated, real page layout exists. Static source review only; tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Next: extract a per-layout immutable configuration/metrics context from `ChapterProvider`, then decouple page/line construction from canvas recording and live review/UI side effects while preserving the pinned pagination algorithm. Only after source-aware image dimensions, title/review widths, cancellation and exact page-start fixtures are covered may measured offsets be connected to the retained read-aloud service.

### 第二类专属编号 91｜全局登记 1622

**原始标题：** Add a typed measured-page-offset contract to the retained read-aloud path (SOURCE UPDATED, PRODUCER OPEN)

- 日期：2026-12-18。
- Added immutable `ReadAloudPageOffsetTable` to the reader snapshot contract. It accepts only non-empty measured chapter UTF-16 offsets beginning at zero, strictly increasing and bounded by the exact chapter length; it defensively copies the supplied list and records whether layout is complete.
- The READ_ALOUD_PLAY resolver now follows pinned `TextPage.chapterPosition + startPos` semantics for non-zero page indexes only when the supplied table is complete and matches the current chapter length. Negative indexes, incomplete/mismatched tables and out-of-range pages fail closed; page zero retains the existing whole-chapter UTF-16 behavior.
- The retained session and weak-host snapshot copies preserve a defensive copy of the offset table. The current WebView/RecyclerView host still supplies no measured table, so it cannot unlock non-zero page playback. No page lengths are estimated and no UI changes.
- Added focused test source for valid page starts, page-local startPos, incomplete/mismatched tables, invalid measurements, negative indexes and chapter-bound clamping. Tests NOT EXECUTED; no Gradle, CI, APK, workflow, server or original-app/data action.
- Remaining: produce this table from the pinned TextChapterLayout's actual TextPage.chapterPosition values using isolated per-layout metrics and no shared ChapterProvider/rendering side effects. This is a contract/consumer step only; page-layout migration remains OPEN.

### 第二类专属编号 92｜全局登记 1623

**原始标题：** Audit the non-visual page-layout dependency boundary (AUDIT COMPLETE, CONTEXT EXTRACTION OPEN)

- 日期：2026-12-18。
- Confirmed that a no-op `CanvasRecorder` is technically possible because the pinned recorder contract is a small interface, but this alone does not isolate pagination: `TextPage` and `TextLine` still read global `ChapterProvider` paints, dimensions and `ReadBookConfig` fields while constructing lines and measuring text.
- `TextChapterLayout` directly reads global state for padding, paints/font metrics, view dimensions, double-page mode, indent width, title/paragraph spacing, punctuation mode, title alignment, review widths and source context. It also calls global review-column mutation helpers when pages complete.
- Image sizing is not read-only in the pinned implementation: `ImageProvider.getImageSize()` calls `cacheImage()`, which may call `BookHelp.saveImage()` and persist a downloaded image. Passing `saveChapterData=false` to `TextChapterLayout` suppresses the separate chapter-image save job, but does not suppress these per-image cache writes. Therefore it is not a safe read-only page-offset mode.
- Review support is layout-affecting, not merely decorative: source review capability and chapter-scoped review counts reserve title/paragraph widths and can add review columns. Dropping review widths would change line breaks and therefore page-start offsets.
- The current `BookContent` model carries only title-removal state, text list, replacement rules and title metadata. The current reader host is an engine-backed WebView/RecyclerView snapshot, not an upstream `Book`/`BookChapter`/source-aware layout context. A correct producer must explicitly bridge the current chapter/source into the pinned model and preserve image dimensions and review geometry.
- No production code or test source changed in this audit. 1622's measured-offset contract is wired to the consumer, but no producer exists; non-zero page playback remains unavailable. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Next: extract an immutable per-layout style/geometry snapshot from `ChapterProvider` and `ReadBookConfig`; introduce a source-aware image-dimension resolver that can distinguish existing cached dimensions from required network fetches without silently changing pagination; snapshot chapter review widths before layout; then inject a no-op recorder into the layout-only path. Preserve the pinned line-breaking algorithm exactly.

### 第二类专属编号 93｜全局登记 1624

**原始标题：** Audit the concrete headless-layout context and reader-model bridge (AUDIT COMPLETE, CORE PORT REQUIRED)

- 日期：2026-12-18。
- Rechecked the exact pinned reader tree against current `main`. The app already contains `ReadBookConfig`, the upstream `Book`/`BookChapter`/`BookSource` models and `BookContent`, but it does not contain the pinned `ChapterProvider`, `TextChapterLayout`, `TextChapter`, `TextPage`, `TextLine`, `ImageProvider`, `ReadBook` or `JsSourceReview` implementation. Therefore a style snapshot cannot be extracted from an existing app-side page-layout provider; the minimum layout core and its context boundary must first be ported/refactored.
- The pinned `ChapterProvider.upStyle()` creates typefaces, paints, font metrics, indent width and line/title spacing from `ReadBookConfig`; `upLayout()` derives double-page mode and visible geometry from real view dimensions, `AppConfig`, page animation and configured paddings. `upViewSize()` mutates that process-wide singleton and can post `EventBus.UP_CONFIG`. Copying `ReadBookConfig.Config` alone is not a complete metric/geometry snapshot, and calling these singleton methods from a headless job is not safe.
- Pinned `TextPage` and `TextLine` continue reading the global provider/config while positioning/measuring lines; their drawing-only code also reads global paints and rendering preferences. The isolated path must pass a per-layout context through line/page construction and keep render-only behavior out of the measurement path without changing pinned line breaking.
- The active `SourceChapterActivity` (nested in `SourceBookActivity.kt`) and `ReadAloudReaderSession` currently retain the engine plus Badcat `BookChapter`/`ChapterContent` DTOs, not the upstream `Book`, `BookChapter`, `BookSource` and `BookContent` objects expected by the pinned layout. The engine source DTO carries raw source JSON, which is a possible exact source bridge, but there is no current reader-side mapper; flattened `ChapterContent.text` also does not preserve all `BookContent` title/replacement metadata. Do not synthesize missing source or chapter fields.
- Chapter review counts/keys and calculated widths are chapter-scoped layout inputs; omitting them changes line wrapping. The current tree has no pinned `JsSourceReview` provider to snapshot. Likewise, pinned `ImageProvider.getImageSize()` calls `cacheImage()`, so the headless producer needs an explicit source-aware, non-persisting image-size path rather than `saveChapterData=false`.
- No production code or test source changed: adding a config-only snapshot or no-op recorder now would be unconsumed scaffolding and would not isolate pagination. The 1622 measured-offset consumer remains wired, but no real producer exists; non-zero page indexes remain rejected. Tests NOT EXECUTED. No Gradle, CI, APK, workflow, server, UI redesign or original-app/data action.
- Next: port the minimum pinned layout core together with an explicit engine-to-upstream model bridge; replace global `ChapterProvider` reads with immutable per-layout paint/metric/geometry and chapter-review snapshots; add a source-aware image-size resolver that cannot persist images; then generate page starts from actual `TextPage.chapterPosition` values and connect the existing offset table. Preserve the default WebView UI and exact pinned pagination semantics.

### 第二类专属编号 94｜全局登记 1625

**原始标题：** Persist Legado models and close the single-owner BookContent pipeline (IN PROGRESS; PAGINATION CORE OPEN)

- 日期：2026-12-18。
- Both TOC parser paths retain the real parent `bookUrl` and each page's `finalUrl`; `BookDetail.kind/wordCount` and the pinned `AppConfig.tocCountWords` behavior are retained.
- A successful detail + complete non-empty TOC is committed through the existing lossless `replaceBookAndChaptersBlocking` transaction. Existing read progress/configuration, group/custom cover, matching chapter word-count/variable/image metadata and unknown raw JSON are retained; chapter metadata preservation follows the pinned `tocCountWords` gate. Failed detail/TOC loads never replace persisted data.
- The parsed `BookChapter` object flows through `ReadingEngine.chapterContent(..., chapter)`, `SourceChapterContentService`, reader navigation and `ReadAloudReaderSession`. Initial reader entry resolves the real chapter from same-source Room data, falling back to the exact live TOC entry; the production source engine rejects URL-only requests. Per-chapter `baseUrl` reaches replacement context.
- Production now uses the pinned Android `ContentProcessor.getContent` as the sole title/body transformation owner. It resolves real persisted `Book`/`BookChapter`, refreshes the shared DAO-backed rule catalog, respects per-book replace/re-segment/chinese settings, and keeps the separate reader heading from being duplicated in body text. The prior parallel `CatalogLegadoBookTextReplacement` path is no longer injected into production.
- `ChapterContent` carries the `BookContent` snapshot (paragraphs, same-title result, effective rules, title length and display title). The bounded AtomicFile cache now retains parsed raw body, raw image anchors and the processed snapshot; fresh cache hits re-run current BookContent rules. Invisible private-use markers recover exact image offsets after paragraph processing; missing/changed markers fail closed rather than estimating offsets.
- Added parser, persistence, chapter-model, BookContent marker/cache and production-wiring regression sources. Tests NOT EXECUTED; static source review only. No Gradle, CI, APK, workflow, server, original APK or original-data action.
- Pinned `ReviewRuleParser` and `JsSourceReview` are now present with their upstream unit-test suites; they are prerequisites for a per-chapter immutable review snapshot, but are not yet wired into page layout.
- NOT CLOSED: port/isolate the pinned pagination core; give each layout immutable paints/font metrics/geometry/review snapshots; replace global `ChapterProvider` state; isolate image-size resolution from persistent cache side effects; produce true offsets from `TextPage.chapterPosition` and connect the existing 1622 consumer. No completion claim.

### 第二类专属编号 95｜全局登记 1626

**原始标题：** Preserve processed BookContent across retained reader sessions (SOURCE UPDATED, PAGINATION CORE OPEN)

- 日期：2026-12-18。
- Corrected a handoff gap: `ChapterContent` already carried the complete platform-neutral `ProcessedBookContent` snapshot, but `ReadAloudReaderSession` flattened it to text/paragraphs and discarded same-title state, effective replacement-rule snapshots, title length and display title.
- Added defensive-copy semantics for `ProcessedBookContent` and carried it into `ReadAloudReaderSnapshot`. Host-registry and retained-session snapshot copies now preserve the nested lists without sharing caller-owned mutable list instances.
- Added a focused retained-session regression source covering the complete metadata handoff. Test source has NOT BEEN EXECUTED.
- This closes only the processed-content DTO handoff; it does not synthesize or claim real upstream `Book`/`BookChapter`/`BookSource` model availability in the layout worker. The pinned pagination core, immutable per-layout metrics/review geometry, side-effect-free image sizing and measured `TextPage.chapterPosition` producer remain open. Default WebView UI unchanged.
- No Gradle, CI, APK, workflow, server, original APK or original-data action. Continue from 1626.

### 第二类专属编号 96｜全局登记 1627

**原始标题：** Close deep-copy propagation for processed reader snapshots (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Post-1626 review found one missed registry branch: `currentState()` stored a shallow snapshot copy and returned the host snapshot directly, so processed BookContent metadata could escape the defensive-copy boundary. The same issue applied to retained-session snapshot reads.
- Added one `ReadAloudReaderSnapshot.immutableCopy()` boundary covering paragraph/image lists, measured-page offsets and nested `ProcessedBookContent` lists. Host attach/detach/current-state/progress paths and session update/read/load paths now use it consistently.
- Extended host-registry regression sources to assert BookContent survives both attached and detached snapshot paths. Tests NOT EXECUTED.
- This is a defensive handoff correction only; no upstream pagination classes or measured page offsets have been migrated. Default WebView UI unchanged. No Gradle, CI, APK, workflow, server or original-app/data action. Continue with the pinned layout/model bridge.

### 第二类专属编号 97｜全局登记 1628

**原始标题：** Preserve BookContent in the live SourceChapterActivity snapshot producer (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Follow-up inspection found the active Activity's `readAloudSnapshot()` reconstructs a new snapshot from its own fields and had not copied the session's processed BookContent. The host registry therefore preferred this incomplete Activity snapshot over the complete retained-session snapshot and could overwrite the 1626 metadata.
- Added an Activity-owned immutable `currentChapterBookContent` field, populated from each successful `ChapterContent` render and copied into the live reader snapshot. Failed chapter loads leave the currently displayed chapter metadata intact.
- Extended the existing SourceChapterActivity host contract test to require both the render assignment and snapshot handoff. Test NOT EXECUTED.
- This closes the live WebView host's BookContent handoff only. It does not introduce upstream page layout, change default WebView UI, or enable non-zero page indexes. No Gradle, CI, APK, workflow, server or original-app/data action.

### 第二类专属编号 98｜全局登记 1629

**原始标题：** Add an identity-checked bridge to the real pinned pagination models (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Added `LegadoPageLayoutModels.resolve`, which loads the real `BookSource` through the single `SourceHelp` source owner and the real persisted `Book`/`BookChapter` through the existing Room model store. It carries the exact immutable `ProcessedBookContent` snapshot; it does not reconstruct models from UI strings or config DTOs.
- Resolution fails closed on missing/ambiguous chapters, volume rows, missing models, and source/book/chapter identity mismatches; work runs on IO and coroutine cancellation propagates.
- Added a source-contract regression for the four-model bridge. Test NOT EXECUTED.
- Boundary: this creates the verified real-model input bundle only. It is not yet called by a page-layout producer, does not snapshot geometry/review widths, does not isolate ChapterProvider, and does not produce measured TextPage offsets. Default WebView UI unchanged. No Gradle, CI, APK, workflow, server or original-app/data action.

### 第二类专属编号 99｜全局登记 1630

**原始标题：** Snapshot source review counts and keys per real chapter layout (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Extended the real-model resolver to call the pinned `JsSourceReview.getReviewSummaryAwait(source, book, chapter)` using the exact resolved BookSource/Book/BookChapter. The result is copied into an immutable chapter-scoped `LegadoPageLayoutReviewSnapshot` (paragraph counts and stable keys), rather than installed into process-wide `ChapterProvider` review callbacks.
- Unsupported review returns null according to the pinned source capability path; execution/cancellation errors are not silently converted into an empty review result.
- Extended the model-bridge source contract to require this exact chapter-scoped review snapshot. Test NOT EXECUTED.
- This captures the review inputs only; the pinned geometry calculation and rendering columns are not yet migrated or isolated, and measured page offsets remain unavailable. Default WebView UI unchanged. No Gradle, CI, APK, workflow, server or original-app/data action.

### 第二类专属编号 100｜全局登记 1631

**原始标题：** Add a side-effect-free cached image-dimension resolver (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Pinned upstream `ImageProvider.getImageSize` calls `cacheImage`, which can invoke `BookHelp.saveImage` and persist a downloaded image during layout. Added `LegadoCachedImageDimensions.readExisting`: it measures only an already-existing book image file using the upstream bitmap/SVG dimension readers; missing files return null without downloading or writing.
- The future page producer must treat a missing dimension as unresolved and keep its measured-offset table incomplete; it must not substitute a guessed image size or silently trigger the content cache.
- Added a source-contract regression that rejects the upstream cache/download/write path. Test NOT EXECUTED.
- This supplies only the read-only dimension primitive. It is not yet connected to TextChapterLayout, does not handle uncached remote/local-archive images, and does not produce page offsets. Default WebView UI unchanged. No Gradle, CI, APK, workflow, server or original-app/data action.

### 第二类专属编号 101｜全局登记 1632

**原始标题：** Remove the unconsumed review-summary shortcut; retain the pinned geometry contract (SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18。
- Rechecked the pinned call graph after 1630: `TextChapterLayout` obtains review counts and title/paragraph width reservations through `ChapterProvider.getReviewCount`, `hasReviewCountProvider` and the provider's review-column geometry. Calling `JsSourceReview.getReviewSummaryAwait` directly in the model resolver did not populate that provider and was not consumed by the pinned layout algorithm.
- Removed that unconnected summary fetch/property rather than retaining duplicate, unused review state. The real Book/BookChapter/BookSource/ProcessedBookContent bridge remains unchanged. Review geometry must be migrated with the actual ChapterProvider per-layout provider contract, not approximated from a side API.
- Updated the model bridge contract test accordingly. Test NOT EXECUTED.
- No page producer or measured offsets are claimed. Default WebView UI unchanged. No Gradle, CI, APK, workflow, server or original-app/data action.

### 第二类专属编号 102｜全局登记 1633

**原始标题：** Map the full pinned per-layout global-state dependency surface (AUDIT RECORDED, PORT NOT YET STARTED)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- The pinned `TextChapterLayout` reads `ChapterProvider` geometry/paints/FontMetrics, spacing, double-page and review providers; it also reads `ReadBookConfig` directly, uses `ReadBook.bookSource`, and calls the side-effecting upstream `ImageProvider.getImageSize/cacheImage` paths. Replacing only the ChapterProvider singleton with a captured metrics object would therefore still leave cross-chapter/global reads and image-cache writes.
- The dependency is wider than the layout class: pinned `TextPage` reads ChapterProvider padding, visible dimensions, content Paint and line spacing plus ReadBookConfig bottom-justify; pinned `TextLine` reads ChapterProvider Paints/FontMetrics/padding/visible bounds and directly reads ReadBook/ReadBookConfig for book-image and underline behavior. These three classes must share one explicit layout context, including drawing-time line state, not just a constructor-time geometry snapshot.
- `ChapterProvider` itself combines (a) pure geometry/paint inputs, (b) chapter-scoped review count/key providers and mutable review-column refresh, and (c) UI/global lifecycle, event posting, delayed size updates and shared bitmap cache. Only the first two categories belong in an isolated page-layout instance; UI/event lifecycle and shared caches must not be invoked by a headless pagination worker. Review callbacks must be attached to the exact chapter/context and must never be installed in the global singleton.
- Next implementation boundary: port the pinned TextLine/TextPage/TextChapter and TextChapterLayout dependency closure together with an explicit per-layout context; convert direct ReadBook/ReadBookConfig/ImageProvider calls into captured real model/config values and read-only image dimensions; preserve all line/page algorithms. Do not create a standalone metrics snapshot that no real layout consumes. Only after the context is wired through all three classes can measured `TextPage.chapterPosition` be emitted.
- No production source or tests changed in 1633. Tests/Gradle/CI/APK not run; default WebView UI and original APK/data untouched. Non-zero page indexes remain unavailable.

### 第二类专属编号 103｜全局登记 1634

**原始标题：** Establish the compile-closed upstream pagination port boundary (AUDIT RECORDED, NO SOURCE PORT YET)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Rechecked the pinned import closure against the current `main` tree before attempting a source copy. The five mutually coupled core files are all absent: `TextChapterLayout` (about 1,800 lines), `ChapterProvider` (about 800), `TextLine` (760), `TextPage` (403), and `TextChapter` (391). Copying any one or the layout class alone cannot compile or execute the upstream algorithm.
- Direct internal import scan reports 30 unresolved references in TextChapterLayout, 12 in ChapterProvider, 22 in TextLine, 10 in TextPage, and 5 in TextChapter (the counts include nested symbols/companions as well as top-level types). Critical absent closure includes BaseColumn/TextBaseColumn/TextColumn/TextHtmlColumn/ImageColumn/ReviewColumn, ContentTextView/HighlightDraw, CanvasRecorderFactory, ReadBook, ImageProvider, ChapterProvider and the three page entities. Some other imports resolve through nested/generated symbols and must be validated by exact source paths, not blindly copied.
- Therefore the next source port must be a compile-closed, algorithm-preserving slice, not a partial file drop: migrate the five core files together with the exact column/entity/recording dependencies they actually use; split UI-only drawing and lifecycle adapters only where static call-graph proof shows they are not required for pagination. The per-layout context must be threaded into the real TextLine/TextPage/TextChapterLayout path and replace their direct global reads; no parallel simplified pager or unused metrics DTO.
- This record adds the exact implementation boundary and missing closure to prevent repeated partial-port attempts. No production/test source changed in 1634. Tests/Gradle/CI/APK not run; default WebView UI and original APK/data untouched. Non-zero page indexes remain unavailable.

### 第二类专属编号 104｜全局登记 1635

**原始标题：** Port the pinned canvas-recorder and object-pool dependency slice (SOURCE PORTED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Migrated the exact upstream `utils/canvasrecorder` implementation and its `utils/objectpool` support: recorder interfaces/base, API 23 Picture recorder, API 29 RenderNode recorder, bitmap fallback, locking wrapper, factory, drawing extensions, Canvas/Picture/RenderNode pools and synchronized object-pool adapters (16 Kotlin files total).
- Verified the current app already supplies the required AppConfig.optimizeRender, Glide bitmap pool, appCtx, AndroidX Pools/annotations and core graphics extensions; no duplicate target paths existed before migration.
- Small isolation seam: retained the upstream `create(locked)` behavior, and added `create(locked, optimizeRender)` so a future per-layout caller can pass its captured render preference without rereading global AppConfig. The default overload remains source-compatible and preserves the upstream setting.
- This is a real dependency slice required by pinned TextLine/TextPage rendering, not a pagination producer. It does not claim measured page offsets or non-zero page indexes. The remaining page entities/columns, drawing host and layout/provider closure still need migration and per-layout context wiring.
- Source-only review completed for the imported package and its internal imports. No test source added; tests/Gradle/CI/APK not run. No workflow change, default WebView UI change, server use, or original APK/data access.

### 第二类专属编号 105｜全局登记 1636

**原始标题：** Add focused regression source for recorder invalidation state (TEST SOURCE ADDED, NOT EXECUTED)

- 日期：2026-12-18；新增 `CanvasRecorderStateTest`，覆盖正常录制后变为 clean、录制期间发生 invalidate 时仍保持 dirty、下一次完整录制后恢复 clean。
- Test follows the pinned upstream state regression and targets the actual `CanvasRecorderState` implementation introduced in 1635; no source-only grep assertion or mock pager is used.
- Test source has not been executed. No Gradle, CI, APK, workflow or server activity. The recorder dependency remains a supporting rendering component, not a pagination producer; measured page offsets remain unavailable.

### 第二类专属编号 106｜全局登记 1637

**原始标题：** Port pinned chapter-title and hanging-line layout primitives (SOURCE PORTED, TESTS NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Migrated the exact upstream `ChapterTitleParser` and `HangingLineWidth` implementations plus their matching upstream JUnit tests. These preserve supported chapter-prefix splitting (including full-width spacing and volume/extra chapters) and first-line-only hanging punctuation width, including StaticLayout ceil/right-indent behavior.
- This is an algorithm-preserving helper slice only, not the full page producer. It is not yet connected to `ZhLayout`/`TextChapterLayout`, does not produce `TextPage.chapterPosition`, and does not enable non-zero page indexes.
- Test sources are added but NOT EXECUTED. No Gradle, CI, APK, workflow, server, default WebView UI, original APK or original-data action. Continue with the remaining compile-closed upstream layout/entity/column/context closure.

### 第二类专属编号 107｜全局登记 1638

**原始标题：** Port pinned Chinese line-breaking and text-measure primitives (SOURCE PORTED, TESTS NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Migrated the exact upstream `ZhLayout`, `TextMeasure` and `LineColumnLayout` implementations into the matching Legado package. `ZhLayout` consumes the previously ported `HangingLineWidth`; the line-column primitive preserves the pinned natural/justified placement and hanging-punctuation coordinate rules.
- Added `LineColumnLayoutTest` for indent bounds, hanging punctuation geometry, natural placement, glyph-gap justification, word-spacing justification and the distinct hanging-column kind.
- This is a utility/dependency slice, not a connected page producer: `TextChapterLayout` is not yet present/wired to these classes, no real `TextPage.chapterPosition` values are produced, and non-zero page indexes remain unavailable. No UI or default WebView reader changes.
- Test source is added but NOT EXECUTED. No Gradle, CI, APK, workflow, server, original APK or original-data action. Continue with the real page-entity/column and per-layout context closure; do not add unused snapshots or a parallel pager.

### 第二类专属编号 108｜全局登记 1639

**原始标题：** Audit the upstream page-entity import closure before porting (AUDIT ONLY, NO SOURCE CHANGE)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Re-read pinned `TextLine`, `TextPage`, and `TextChapter` against the actual target tree. Their apparent entity names are not self-contained model files: `TextLine` has 21 unresolved app imports including `ContentTextView`, `HighlightDraw`, `ChapterProvider`, `ReadBook`, paint/highlight helpers and column implementations; `TextPage` has 9 unresolved imports including `ContentTextView`, `ChapterProvider`, `TextChapter`, columns and resource `R`; `TextChapter` has 5 unresolved imports including `TextChapterLayout`, `LayoutProgressListener`, `HighlightSpacing`, `BookHighlight` and a binary-search helper.
- The target already contains the official `Book`, `BookChapter`, `BookContent`, and `HighlightStyle` sources, but not the page drawing host, provider, paragraph entity or several rendering helpers. A blind copy of any one page entity would leave the source tree uncompilable; replacing missing behavior with DTO/empty stubs would violate the checklist.
- No production source or test source changed in this audit. Do not alter the default WebView UI to fake closure. Next: map the exact upstream page drawing/provider support closure, separate reusable pagination state from the existing UI host only where the pinned call graph permits, then migrate the smallest genuinely compile-closed slice before taking the page entities.
- No tests/build/CI/APK/workflow/server/original APK/original data action. Third-stage completion is not claimed.

### 第二类专属编号 109｜全局登记 1640

**原始标题：** Audit exact column/entity closure after 1639 (AUDIT ONLY; NO SOURCE CHANGE)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Re-read the pinned column/entity sources and compared their package paths with the current target tree. All seven column files are absent: `BaseColumn`, `TextBaseColumn`, `TextColumn`, `TextHtmlColumn`, `ImageColumn`, `ReviewColumn`, and `ButtonColumn`; `TextParagraph` and `TextPos` are also absent.
- This is not a standalone pure-column slice: `BaseColumn.draw` requires the missing `ContentTextView` and every column stores a `TextLine`; text columns additionally require highlight/config/render helpers; HTML columns read `ChapterProvider`; image columns directly call `ImageProvider`/ReadBook and UI toast/cache helpers; review columns read `ChapterProvider` geometry. `TextParagraph` requires the missing `TextLine` entity. Porting these files individually would not compile or preserve pinned behavior.
- `TextPos` is locally self-contained apart from AndroidX `@Keep`, but copying it alone would be unused scaffolding and would not close a real pagination call path; it was deliberately not migrated. `PageDirection` likewise does not close the page producer.
- The exact next closure must include the real `ContentTextView`/drawing contract and `TextLine` dependency graph, while separating drawing-time UI effects from measured layout only where the pinned call graph proves this safe. In particular, image dimension reads must remain side-effect-free and review geometry must remain chapter-scoped. Do not replace any upstream column with a DTO/no-op implementation.
- No production source or test source changed. No tests/Gradle/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched. No page producer, measured `TextPage.chapterPosition`, or non-zero page indexes are claimed. Third-stage completion is not claimed.

### 第二类专属编号 110｜全局登记 1641

**原始标题：** Separate pinned TextLine/TextPage layout state from drawing state (SOURCE-CALL-GRAPH AUDIT)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a82f7035181ef513b589e75981c2646ed772e63d`。
- Read the full pinned `TextLine.kt` and `TextPage.kt` and enumerated their direct state reads. `TextLine` is not a plain line model: construction creates a recorder; layout helpers `upTopBottom()` and `isVisible()` read global `ChapterProvider` geometry; model getters `textPaint`, `textColor`, and `textFontMetrics` read global paints/config; drawing methods read `ReadBookConfig`, `ReadBook`, `ChapterProvider`, `HighlightDraw`, `ContentTextView` and per-column draw methods. Thus merely moving `draw()` behind an interface is insufficient—the model's layout and rendering properties are interleaved.
- `TextPage` has the same coupling: construction captures global top padding and creates a recorder; `upLinesPosition()` reads global bottom-justify and ChapterProvider line spacing/visible bounds; message-page `format()` builds lines from global width/paint/padding; page draw/render/record paths require `ContentTextView`, drawing and recorder. Its `chapterPosition` is derived from the first actual line, so it cannot be produced by the existing independent geometry helpers alone.
- Corrected dependency inventory against current main: `PaintPool`, `HighlightGeometry`, and the full `CanvasRecorderFactory`/recorder implementation already exist in target. They are not migration gaps. Prior broad dependency descriptions must not be read as requiring duplicate copies. `ContentTextView`, `HighlightDraw`, page columns, `ChapterProvider`, and the pinned page entities remain absent.
- The smallest safe architecture boundary is now explicit: introduce a per-layout immutable/captured geometry + paint/config context and make `TextLine`/ `TextPage` consume it for every layout-affecting read; separately retain the pinned draw contract for the eventual view adapter. This is a cross-file refactor of the pinned model semantics, not a standalone helper copy. Do not substitute local/global singleton reads, default paints, or estimated offsets. Before implementation, enumerate every read and mutation of ChapterProvider/ReadBookConfig across `TextChapterLayout`, `TextLine`, and `TextPage`, then design a constructor/threaded context preserving upstream defaults for the existing reader.
- No production or test source changed. No tests/Gradle/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched. No measured page producer or non-zero page indexes are claimed; third-stage completion remains open.

### 第二类专属编号 111｜全局登记 1642

**原始标题：** Enumerate the full pinned pagination context and ChapterProvider lifecycle (SOURCE-CALL-GRAPH AUDIT)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `9b40b0459054a5186bc656906486ad963013aeb0`。
- Re-read the full pinned `ChapterProvider`, `TextChapterLayout`, `TextLine`, `TextPage`, `ReadBook`, and reader Activity sources. This extends 1641 from the two page entities to the actual producer and host lifecycle.
- Exact captured inputs in `TextChapterLayout`: ChapterProvider paddings, title/content paints, text heights and FontMetrics, title/paragraph spacing, visible width/height, view width, double-page mode and indent width; ReadBookConfig title-number spacing, paragraph indent, title mode/alignment, Chinese layout, full justification, hanging punctuation, punctuation compression and title splitting; AppConfig special-style adaptation; real Book page animation; chapter-scoped review count/width and source review capability. These constructor fields are captured once, but paint references are mutable objects, not immutable values.
- Further live reads/writes remain inside the producer and entities: TextChapterLayout checks/refreshes global review providers, appends review columns, reads `ReadBook.bookSource`, calls `ImageProvider.getImageSize/cacheImage`, and changes the shared content paint color for message formatting. TextLine reads live ChapterProvider paints/metrics/padding/visible bounds, ReadBookConfig underline/color options, AppConfig render/E-Ink flags and ReadBook image-book state. TextPage reads live bottom-justify config and ChapterProvider line-spacing/visible geometry/paint for page positioning and message-page formatting. Therefore a constructor-only snapshot in TextChapterLayout does not isolate the complete algorithm.
- ChapterProvider lifecycle is process-wide: `init` calls `upStyle()`; style refresh replaces shared paints/metrics and derives spacing from ReadBookConfig; `upViewSize` posts a delayed size update; `upLayout` derives double-page and geometry from AppConfig, ReadBook page animation, device form factor and ReadBookConfig padding, and posts `EventBus.UP_CONFIG` on size changes. Review count/key providers are mutable singleton callbacks keyed by chapter index. ReadBookActivity installs them for the active chapter and clears them on failure/transition; refreshing review columns mutates existing TextLine columns/coordinates and invalidates their recorders.
- Isolation requirements are now concrete: capture independent copies of all three layout paints (including the review paint where consumed), FontMetrics and geometry; capture every layout/draw-affecting ReadBookConfig/AppConfig value; keep any content-paint color mutation local; bind review counts/keys to the exact resolved chapter without installing callbacks into the singleton; bind source/book identity and image-size resolution to the same real Book/BookChapter/BookSource. Image dimensions must remain read-only for pagination, while any cache/download writes remain outside the layout worker. The existing `LegadoPageLayoutModels` bridge supplies the real model identity/content but does not yet supply this rendering context.
- No independent compile-closed source slice was found: a context type alone would be unused scaffolding, while copying ChapterProvider alone would retain UI lifecycle/event/global review behavior. No production or test source changed. Tests NOT EXECUTED; no Gradle/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched; measured page offsets and non-zero page indexes remain unavailable.
- Next: implement the captured context as an actual constructor dependency threaded through the pinned TextChapterLayout → TextPage/TextLine creation and all layout-affecting reads, with a chapter-owned review snapshot and read-only image resolver. Port the exact page algorithm and its required column/entity/drawing closure as one compile-closed unit; preserve the existing default WebView UI and do not add a parallel pager or singleton-backed fallback.

### 第二类专属编号 112｜全局登记 1643

**原始标题：** Trace TextChapterLayout execution inputs, content conversion and write paths (SOURCE-CALL-GRAPH AUDIT)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `296490cd62e6b9ce9ad45b85ffff7714ce96b4c0`。
- Re-read the complete pinned `TextChapter` constructor/page-index contract and the first-page pipeline in `TextChapterLayout`, then compared them with the current real-model bridge and content processor.
- Pinned `TextChapterLayout` constructor is not a pure function: it launches an IO coroutine immediately. With `saveChapterData=true`, it invokes `BookHelp.saveImages` before layout. Setting it false avoids that initial batch image persistence, but does NOT make layout read-only: the pinned parser still calls `ImageProvider.getImageSize` on title/body/inline images and invokes `ImageProvider.cacheImage` in multiple image branches. It also reads `ReadBook.bookSource` directly in review capability and image resolution. Thus a headless page-offset worker must inject a side-effect-free image-dimension resolver and the exact BookSource, and must not rely on the upstream ImageProvider cache path.
- Exact real content bridge gap: target `LegadoPageLayoutModels` resolves real persisted Book/BookChapter/BookSource and holds `ProcessedBookContent`; pinned `TextChapterLayout` consumes native `BookContent` (`textList`, native `ReplaceRule` list, title metadata) and its `TextChapter` owns page collection, chapter identity, title/body flags, effective native replace rules and the layout lifecycle. `LegadoBookContentProcessor` currently returns the platform-neutral immutable snapshot (including effective-rule fields), but no verified lossless conversion back to native `BookContent`/native `ReplaceRule` has been established. Do not construct a partial BookContent with dropped rules or synthesize a TextChapter page holder that bypasses pinned semantics.
- Pinned page index is derived only from actual `TextPage.chapterPosition`; `TextChapter.getReadLength(pageIndex)` reads the selected page's real chapterPosition. The layout's own `chapterPosition()` advances using actual final-line chapterPosition/charSize/paragraph-end and pending text. No current WebView/paragraph offset mapper can substitute for this.
- Constructor's `saveChapterData=false` is necessary for measurement but insufficient by itself. Remaining unsafe calls include cached-image dimension lookup that may itself call cacheImage, cacheImage writes, global source cursor reads, global review provider reads/mutations, and paint mutation. Image dimensions must use `LegadoCachedImageDimensions.readExisting`; missing dimensions must leave the map incomplete rather than guess. Existing bridge already checks source/book/chapter identity; preserve it as the model entry point.
- No compile-closed production slice is safe to add yet: a converter without exact native ReplaceRule identity would be lossy; a TextChapter shell without the pinned layout lifecycle would be scaffolding; a direct TextChapterLayout invocation would still write/cache images and read mutable global cursor/providers. No production or test source changed. Tests NOT EXECUTED; no Gradle/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched.
- Next: trace the pinned native ReplaceRule origin/identity and exact `ContentProcessor.getContent` output ownership, then define a lossless native BookContent handoff from the existing processor (or change the bridge to retain the native result only within the Android layer). In parallel, specify a per-layout image resolver and chapter-bound review snapshot as explicit TextChapterLayout inputs, then port the producer/entities/columns together with all remaining live global reads removed. No singleton fallback, dropped replacement rules, guessed image dimensions or altered default reader UI.

### 第二类专属编号 113｜全局登记 1644

**原始标题：** Restore the native pinned BookContent from the lossless engine snapshot

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fcb0a745f0762243a39d910c00ab51c19803254d`。
- Compared the complete pinned `ReplaceRule` model with `EffectiveReplaceRuleSnapshot`: every persisted field is represented (id, name, group, pattern, replacement, scope, scopeTitle, scopeSource, scopeContent, excludeScope, isEnabled, isRegex, timeoutMillisecond, order). The only omitted member is editor-only transient `previewText`; `regex` is derived from pattern. These do not alter the `ContentProcessor.getContent` output contract.
- Added `ProcessedBookContent.toPinnedBookContentWithoutEmbeddedTitle()`, restoring native Android `BookContent` and native `ReplaceRule` instances. It preserves same-title flag, paragraph list, nullable-vs-empty effective-rule list, all persisted rule fields and titleLength. It intentionally keeps native `BookContent.displayTitle=null`: production always calls pinned `getContent(includeTitle=false)`, while `ProcessedBookContent.displayTitle` is the separately resolved chapter heading and must not be confused with the embedded content title.
- Connected the restored native value as `LegadoPageLayoutModels.nativeContent`; the bridge now contains both the immutable platform-neutral cache snapshot and the native pinned content value derived from it. No Room owner or source model is mutated.
- Added focused regression source covering every ReplaceRule persisted field, chapter-title separation, defensive text-list copy and null-vs-empty effective rules; extended the real-model bridge contract source to require the native content property.
- Tests NOT EXECUTED. No Gradle/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched. This closes only the DTO→native BookContent handoff; it does NOT migrate TextChapterLayout, remove ImageProvider writes/global cursor reads, or produce real TextPage.chapterPosition offsets.
- Next: trace and isolate the pinned image dimension path so pagination can resolve dimensions without ImageProvider cache/download writes; then migrate the ChapterProvider review count/key contract into an actual chapter-bound per-layout input (the Task 1630 summary shortcut was removed in 1632 because it was not consumed). Continue with the producer/entities/columns as one compile-closed unit. Third-stage completion remains open.

### 第二类专属编号 114｜全局登记 1645

**原始标题：** Audit read-only image dimension parity and review-state availability

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1032465d35c70eed7c0ddc6c4bfb5e404ff12ca4`。
- Re-read pinned `ImageProvider.cacheImage/getImageSize`, `BookHelp.getImage/isImageExist/saveImage`, all image call sites in `TextChapterLayout`, and the target `LegadoCachedImageDimensions`.
- Pinned `getImageSize` always calls `cacheImage`: remote sources may call `BookHelp.saveImage` and write downloaded bytes; EPUB/PDF/MOBI books open embedded images through `EpubFile.getImage`, `PdfFile.getImage` or `MobiFile.getImage`, then write those streams to the book image cache. It then reads raster dimensions, falls back to SVG dimensions, and finally returns the private error bitmap's dimensions when decoding fails.
- Target `LegadoCachedImageDimensions.readExisting` is correctly side-effect-free for already-cached files, but it only checks `BookHelp.getImage(...).isFile`. Therefore it does not reproduce pinned behavior for uncached local EPUB/PDF/MOBI resources even though those resources can be opened from their local containers without a network request. For remote uncached images, returning null is an intentional fail-closed boundary; silently using the pinned error-bitmap size would hide missing dimensions and falsely claim exact measured offsets.
- Pinned `TextChapterLayout` uses image dimensions in title images, HTML images and inline ImageSpan placement; separate `cacheImage` calls create render resources for text-style image columns. Dimension lookup affects line/page geometry; the later image-column cache writes are render-resource preparation and can be separated from the pure layout stage only if the actual drawing host takes ownership of loading. The current resolver is not injected into TextChapterLayout because that producer has not yet been migrated.
- Review-state correction: the earlier Task 1630 summary-snapshot experiment was explicitly removed by Task 1632 after call-graph review showed it was not consumed by the pinned ChapterProvider contract. Current `LegadoPageLayoutModels` has no review snapshot. Do not refer to an already-present snapshot; the actual chapter-scoped review provider must be designed and migrated with the real layout context.
- No production/test source changed in this audit. Tests NOT EXECUTED; no Gradle/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched; no measured TextPage offsets or non-zero page indexes are claimed.
- Next: extend the read-only image resolver for local archive streams using the pinned EPUB/MOBI/PDF accessors without writing cache files, with bounded decoding and exact failure semantics; keep remote misses unresolved until the ordinary content/image path has populated the cache. Then pass the resolver into the actual page producer and defer image-column cache/download work to the rendering host. Separately migrate ChapterProvider review count/key callbacks into a real immutable chapter-bound input; do not resurrect the removed unconsumed JsSourceReview shortcut.

### 第二类专属编号 115｜全局登记 1646

**原始标题：** Block unsafe local-archive image probing; define read-only boundary

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `8dddfe76ce48451ffe7b19ea64f44834f1a99c66`。
- Re-read the pinned `ImageProvider`, `EpubFile`, `MobiFile`, `PdfFile`, `SvgUtils`, `ChapterProvider` and the target cached-image contract. The local-book accessors are not safe to call from a nominally read-only measurement resolver: their cached parser objects are constructed through constructors that perform cover initialization; when a cover file is absent, EPUB/MOBI/PDF initialization can write a cover image. This occurs before/around the accessor's returned image stream and is outside the target resolver's current cache-write guard.
- PDF `getImage(href)` parses the page index, renders a complete page bitmap through `openPdfPage` at screen-width scale, then converts that bitmap to a stream. Calling it only to inspect dimensions can therefore incur large page-render allocations and does not constitute bounded metadata probing.
- MOBI/EPUB image streams are archive resources, but invoking their current public accessors can initialize the side-effecting parser/cache owner. Do not call them from page measurement until a separately proven read-only accessor exists. Do not instantiate parallel parser owners or bypass their synchronization/lifecycle casually.
- Therefore no production resolver change is safe in this slice. Keep `LegadoCachedImageDimensions.readExisting` limited to already-existing cached files; remote and uncached archive misses remain null/incomplete. Do not return the upstream error-bitmap size as a fabricated exact dimension. The current source-contract test remains relevant but does not prove runtime read-only behavior.
- Review provider remains a separate unresolved dependency: pinned `ChapterProvider` owns mutable singleton count/key callbacks and refreshes existing `TextPage` columns when providers change. The callbacks are installed/cleared by reader lifecycle and keyed by chapter index; no current immutable chapter-bound input is present in `LegadoPageLayoutModels`. Do not resurrect the removed unconsumed Task 1630 summary snapshot.
- No production/test source changed; tests NOT EXECUTED; no Gradle/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched; no measured page offsets or non-zero page indexes are claimed.
- Next: inspect lower-level EPUB/MOBI container APIs and PDF page metadata access that can be opened without constructing the cover-writing local-book owners; prove bounded input/stream lifetime and no writes before adding a resolver. In parallel, map the exact review callback installation, chapter-index fencing and refresh dependencies into the actual page-layout context; only add it together with the producer that consumes it.

### 第二类专属编号 116｜全局登记 1647

**原始标题：** Resolve uncached PDF page dimensions from read-only page metadata

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `bf83f29f4605920e99fce47a24a5ec28ba928b89`。
- Extended `LegadoCachedImageDimensions`: existing cached raster/SVG behavior is unchanged; when the cache file is absent and the book is a local PDF, parse the numeric page href and open the document through the same `Book.getLocalUri()`/read-only `ParcelFileDescriptor` pattern as pinned `PdfFile.readPdf()`.
- The resolver opens only the requested `PdfRenderer.Page`, reads page width/height, and calculates the output `Size` using pinned `SystemUtils.screenWidthPx` scaling. This exactly mirrors the dimensions of pinned `openPdfPage()` output without calling `Page.render`, allocating a bitmap, or writing the image cache. Invalid page indexes, missing descriptors, invalid dimensions and decode/open failures remain unresolved (`null`); cached-but-undecodable files do not silently fall back to another dimension source.
- Added source-contract regression coverage for the PDF metadata path and the no-render/no-write boundary. Tests NOT EXECUTED.
- Review callback audit: pinned `ReadBookActivity.applyReviewSummary` captures immutable `SummaryResult.counts/keys` and a chapter index in closures, installs both via `ChapterProvider.setReviewProviders`, then calls `readView.upContent(resetPageOffset=false)`. Request tokens and a composite book/source/rule/chapter key fence async completion; stale chapter results are rejected. Clear paths invalidate the request token and call `clearReviewProviders`; `ChapterProvider` refreshes current/previous/next chapter columns when the provider changes. A real headless input therefore needs immutable count/key maps, chapter identity/index and a version/key fence; applying it must not touch the Activity or global singleton. No unused snapshot was added.
- EPUB/MOBI still require a lower-level read-only resource lookup: `EpubFile` and `MobiFile` constructors invoke `upBookCover(true)`; although `EpubReader.readEpubLazy(AndroidZipFile,...)` and `MobiReader.readMobi(PFD)` appear to expose lower-level parser entry points, their ownership, close behavior and bounded resource-stream behavior need dedicated proof before use. PDF metadata is now closed without that risk.
- No Gradle/test/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched; no real TextPage offsets or non-zero page indexes are claimed. Third-stage pagination remains open.
- Next: prove a bounded, independently owned EPUB/MOBI archive reader that avoids cover initialization and preserves parser synchronization/stream lifetime; then migrate the actual review count/key maps into the page producer's immutable chapter-bound context and connect both inputs to the compile-closed TextChapterLayout/entity/column unit.

### 第二类专属编号 117｜全局登记 1648

**原始标题：** Audit lower-level EPUB/MOBI archive access and bounded stream constraints

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `9dbc780667434a94c99528c6be585b9ed7e004e6`。
- EPUB finding: `BookHelp.getBookPFD(book)` opens the resolved local document read-only. `AndroidZipFile(ParcelFileDescriptor, originName)` itself only retains that descriptor; `getEntry/getInputStream` reads the ZIP central directory and returns a bounded-to-compressed-entry `PartialInputStream`, optionally wrapped in `InflaterInputStream`. This lower-level route can avoid constructing `EpubFile`, whose init calls `upBookCover(true)`. The lazy `EpubReader.readEpubLazy` route is less suitable for a measurement probe because `ResourcesLoader` still materializes non-lazy resources and the EpubBook owns a live ZIP provider.
- Before implementing the direct EPUB path, cap *decompressed* bytes (compressed entry size alone does not prevent a ZIP bomb), normalize href exactly as pinned `EpubFile.getImage` does (`URLDecoder.decode(..., UTF-8)`), close each entry stream before closing `AndroidZipFile` (its close also closes the PFD), and handle synthetic `cover.jpeg` separately because it resolves through OPF cover metadata rather than a literal ZIP entry. If a resource exceeds the cap or is unsupported, return null and keep geometry incomplete.
- MOBI finding: calling `MobiReader.readMobi(PFD)` is not a bounded image-only lookup. It constructs KF6/KF8 models; `MobiBook.init` builds offsets by decompressing every text record, and KF6/KF8 constructors parse sections/NCX. `PDBFile.getRecordData(index)` allocates the entire record into a ByteBuffer. Do not invoke this full parser or allocate untrusted record sizes for image measurement. A safe MOBI resolver needs a dedicated bounded PDB record reader and exact KF6 `recindex:` / KF8 resource URI mapping, or must remain unresolved.
- Review provider contract confirmed: `ReadBookActivity.applyReviewSummary` supplies immutable-summary-backed count/key callbacks plus chapter index to `ChapterProvider.setReviewProviders`, then refreshes existing current/adjacent page columns. The callback data is `SummaryResult.counts` and `SummaryResult.keys`; callbacks are chapter-index fenced. Async results are fenced by request token and a composite book/source/rule/chapter key; clear paths invalidate the token and clear the singleton providers. The headless equivalent must snapshot both maps and carry book/source/chapter identity, chapter index and the request/version key, then be consumed directly by each layout; it must not call Activity, ReadBook cursor or singleton providers.
- No production/test source changed in this audit. The 1647 PDF metadata resolver and source-contract regression remain in main; tests NOT EXECUTED. No Gradle/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched.
- Next: implement the direct EPUB ZIP-entry stream path with a strict decompressed-byte limit and explicit stream/descriptor ownership; keep synthetic cover and MOBI misses unresolved until exact safe mapping is proven. In parallel, define the immutable chapter-bound review input at the actual page producer boundary and migrate it together with its consumer, not as an unused snapshot.

### 第二类专属编号 118｜全局登记 1649

**原始标题：** Complete bounded read-only EPUB image-resource lookup (PARTIAL)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `12fedc317ef650d8f1612a9349309078e376a2c7`。
- PFD-backed ZIP stream short-read/EOF handling is corrected. Uncached ordinary EPUB resources now use the read-only `BookHelp.getBookPFD(book)` + `AndroidZipFile` path, exact pinned `URLDecoder.decode(href, "UTF-8")` lookup, a 16 MiB declared and actual decompressed-byte cap, and entry-stream-before-ZIP/PFD closure.
- Synthetic `cover.jpeg` now follows the pinned OPF selection path without creating `EpubFile`: bounded `META-INF/container.xml` and OPF reads (1 MiB each), pinned `PackageDocumentReader.read` cover selection, lazy ZIP-backed resources, and bounded cover-stream decoding. ZIP entry enumeration is capped at 20,000 resources. No cover/cache writes or bitmap allocation occur.
- Raster bounds use `BitmapFactory.Options.inJustDecodeBounds`; SVG falls back to `SvgUtils.getSize(InputStream)`. Unsupported/malformed/over-limit resources remain unresolved. MOBI remains unresolved because its full parser decompresses all text records and PDB record allocation is unbounded.
- Added source-contract checks for ordinary EPUB and OPF cover paths plus bounded-reader unit cases for exact-limit, over-limit, short reads and zero-length bulk-read fallback. Tests NOT EXECUTED.
- Real TextChapterLayout/page producer and immutable chapter-bound ChapterProvider review inputs remain open. No Gradle/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched.

### 第二类专属编号 119｜全局登记 1650

**原始标题：** Add bounded read-only MOBI image-resource lookup (PARSER ADDED; DISPATCH FIXED IN 1651)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c454ef1256baeb35f0754c8b8d93eb5d8146beca`。
- Added an image-only bounded PDB reader for local MOBI/AZW3 books. It was initially not dispatched by `LegadoCachedImageDimensions`; Task 1651 connects it. It reads the 78-byte PDB header, a bounded 16-bit record-offset table, record 0 (max 1 MiB), an optional KF8 boundary header, and only the requested image record (max 16 MiB). Unsigned offsets stay Long, offsets must be monotonic and inside the file, and positional reads loop until complete.
- Mirrors pinned KF6 `recindex:N` and KF8 `kindle:embed:ID` base-32 mapping; `flow`, malformed IDs, invalid boundaries, unsupported URIs and out-of-range records fail closed. Hybrid KF6/KF8 selection follows the pinned boundary-record check while retaining the initial MOBI header resourceStart.
- Does not construct `MobiReader`, `MobiBook` or `MobiFile`; therefore it does not decompress text records, create full-book offsets, or invoke cover initialization/cache writes. Only image bounds are decoded; SVG fallback remains bounded to the already-capped record bytes.
- Added locator contract tests and source-contract coverage. Fixed a stale EPUB test assertion that did not match the production fallback branch. The missing resolver dispatch is recorded and fixed in Task 1651. Tests NOT EXECUTED; static review only.
- Real `TextChapterLayout` page producer, measured `TextPage.chapterPosition` offsets and immutable chapter-bound ChapterProvider review inputs remain open. No Gradle/test/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched.

### 第二类专属编号 120｜全局登记 1651

**原始标题：** Connect bounded MOBI dimensions to the image resolver (SOURCE COMPLETE; NOT VERIFIED)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7efe12721f220e0a648a57fad8f610306affb91a`。
- Follow-up audit found Task 1650's PDB reader existed but `LegadoCachedImageDimensions.readExisting()` still dispatched only PDF and EPUB. The earlier Task 1650 statement that MOBI was connected was inaccurate; no MOBI image request could reach that reader.
- Added the missing `Book.isMobi` dispatch branch to the existing read-only image-dimension entry point. MOBI now follows the same cache-first behavior as other local books, then the bounded PDB reader for uncached local MOBI/AZW3 images; unsupported/remote/malformed/oversized resources remain unresolved.
- Added a resolver-dispatch contract test so a future refactor cannot silently leave the PDB reader orphaned. Existing KF6/KF8 locator tests remain. Tests NOT EXECUTED; source review only.
- This closes only the resolver dispatch. The page producer still does not call `readExisting`; actual `TextChapterLayout`/ImageColumn injection, immutable chapter-scoped Review input and measured `TextPage.chapterPosition` remain open. No Gradle/test/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched.

### 第二类专属编号 121｜全局登记 1652

**原始标题：** Migrate pinned punctuation compression engine primitive (SOURCE ADDED; PRODUCER NOT YET CONNECTED)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `05afd9d56200d1eea518d28f1e88a1240b46a06b`。
- Migrated pinned `PunctuationCompressRule` and `PunctuationCompressor` verbatim into the Legado page-provider package, together with the upstream `PunctuationCompressRuleTest` regression suite. The target already contains the exact pinned `PunctuationCompressMode` enum; it is reused without duplication.
- Covers punctuation classes, adjacent-pair decisions, variation-selector/multi-codepoint exclusion, glyph-bearing-aware trim width and draw offsets; compressor retains per-paint glyph metrics, paragraph exclusions, zero-width grouping, line-end compression and per-position state.
- This is a real upstream layout primitive migration, **not** a functioning pagination path: `TextChapterLayout` does not yet call it, and this change produces no measured `TextPage.chapterPosition`. The page producer, immutable chapter layout context, Review inputs and read-only image injection remain open.
- Regression tests added but NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action. Default Badcat WebView UI and original APK/data untouched.

### 第二类专属编号 122｜全局登记 1653

**原始标题：** Connect paragraph code-point measurement to UTF-16 punctuation compression (ADAPTER ADDED; PAGE PRODUCER OPEN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `73856e3e700ef0bb099d34ea6179bbda39f2297e`。
- Added `ParagraphTextMetrics` as the real paragraph-level adapter between existing `TextMeasure.measureTextSplit` code-point tokens and the pinned `PunctuationCompressor` UTF-16 position contract. It maps each code point to its original UTF-16 start, keeps supplementary characters as one layout word, carries paragraph compression state across line ranges, and exposes line-end width mutation plus glyph draw offsets.
- Added Android instrumentation regression sources for supplementary-character position alignment, adjacent punctuation, line-end compression and excluded UTF-16 positions. Tests NOT EXECUTED.
- This closes only the paragraph-metrics adapter; it does not create `TextPage`, `TextLine`, measured `chapterPosition`, or connect `TextChapterLayout`. Immutable chapter layout context, chapter-scoped Review input, read-only image injection and the actual page producer remain open. No Gradle/test/build/CI/APK/workflow/server action. Default Badcat WebView UI and original APK/data untouched.

### 第二类专属编号 123｜全局登记 1654

**原始标题：** Expose exact paragraph-to-chapter UTF-16 boundaries (OFFSET API ADDED; PAGE PRODUCER OPEN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c57f3f4c235983de09a03c3c7f5e2b54bd537655`。
- Exposed `ParagraphTextMetrics.utf16OffsetAt` for every code-point boundary, including the exclusive paragraph end. The page producer can now create line/chapter positions from original source-text offsets without summing rendered widths or splitting supplementary characters.
- Extended the Android instrumentation regression to assert the complete UTF-16 boundary sequence across a supplementary character. Tests NOT EXECUTED.
- This is still paragraph input/position plumbing only: no `TextLine`, `TextPage`, `TextChapterLayout` producer or measured `chapterPosition` is present. Immutable layout context, chapter-scoped Review, read-only image injection and the real producer closure remain open. No Gradle/test/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched.

### 第二类专属编号 124｜全局登记 1655

**原始标题：** Produce source-aligned measured paragraph-line records (LINE METRICS API ADDED; PAGE PRODUCER OPEN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `eaec15a7acb831b4d110b5a66c6cd50a4ae44d02`。
- Added `ParagraphTextMetrics.measureLine`: consumes the exact code-point range chosen by the upstream-compatible line breaker, applies optional non-final-line punctuation compression in paragraph order, and returns line text, original UTF-16 chapter start/end, post-compression per-code-point widths, measured width and glyph draw offsets as one record.
- Added instrumentation regressions for supplementary-code-point line boundaries, compressed glyph metrics and empty-line rejection. Tests NOT EXECUTED.
- This is now a usable measured-line boundary for the future producer, but it does not choose line breaks, create TextLine/TextPage, apply Review/image geometry, or generate measured page offsets. The pinned TextChapterLayout producer and immutable layout context remain open. No Gradle/test/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched.

### 第二类专属编号 125｜全局登记 1656

**原始标题：** Correct paragraph line-metrics compression dispatch (SOURCE FIXED; PAGE PRODUCER OPEN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `837b76b7c30317d094cc701f7f06dc8f352563b8`。
- Corrected the line-metrics flag name so it cannot shadow the `compressLineEnd` member call, and compute glyph offsets once per measured line. This removes an ambiguous Kotlin call and avoids repeating the compressor offset lookup.
- No new test run; the existing Task 1655 instrumentation cases cover the behavior but remain NOT EXECUTED. This correction does not create a line breaker or page producer. No Gradle/test/build/CI/APK/workflow/server action.

### 第二类专属编号 126｜全局登记 1657

**原始标题：** Connect pinned ZhLayout line breaking to measured source offsets (CHINESE LINE PATH CONNECTED; PAGE PRODUCER OPEN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a949551a72a3fee18451445b85e1894beebb976d`。
- Added `ParagraphTextMetrics.breakIntoZhLines`, which invokes the existing pinned-compatible `ZhLayout` using the paragraph's punctuation-adjusted widths, translates its UTF-16 boundaries back to exact code-point ranges, and emits contiguous `ParagraphLineMetrics` with original chapter offsets. Non-final lines apply the pinned line-end compressor in order; malformed boundaries inside surrogate pairs fail closed.
- Added Android instrumentation regressions for contiguous Chinese lines, line-end compression, and supplementary-character boundary preservation. Tests NOT EXECUTED.
- This connects only the Chinese `ZhLayout` branch. StaticLayout/hanging-punctuation branches, title/paragraph/image/Review geometry, TextLine/TextPage construction and measured page offsets remain open. No Gradle/test/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched.

### 第二类专属编号 127｜全局登记 1658

**原始标题：** Unify StaticLayout and ZhLayout measured-line adaptation (BOTH LINE-BREAKER PATHS CONNECTED; PAGE PRODUCER OPEN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3f4837790000ec29bde32cf7efefc4520c5716a6`。
- Added one `measureLayoutLines(Layout)` adapter that consumes exact `getLineStart/getLineEnd` UTF-16 ranges from either Android `StaticLayout` or pinned `ZhLayout`, validates paragraph identity and code-point boundaries, skips empty ranges, and applies line-end punctuation compression only to non-final layout lines. The ZhLayout entry point now delegates to this shared path.
- Added an Android instrumentation regression for wrapped StaticLayout text with a supplementary character and contiguous source offsets. Tests NOT EXECUTED.
- This connects both line-breaker-to-measured-line branches, but still does not port paragraph/title/image/Review geometry, create upstream TextLine/TextPage, split measured pages or populate the measured page-offset table. No Gradle/test/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched.

### 第二类专属编号 128｜全局登记 1659

**原始标题：** Restore the measured-line result model declaration (SOURCE CLOSURE FIXED; PAGINATION OPEN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `66dde4de8f452fbdaec5fe5a81453fd0d88a0e5f`。
- Source review of the 1658 adapter exposed a missing `ParagraphLineMetrics` declaration: the adapter referenced the result shape but no production Kotlin source declared it. Added the explicit internal immutable result model with source UTF-16 range, measured widths, aggregate width, draw offsets and compression state, including basic range/width invariants.
- Existing line-metric instrumentation sources cover the constructed fields; NOT EXECUTED. This closes a source-level type omission only; no claim of compilation or pagination. TextLine/TextPage production and measured page offsets remain open. No Gradle/test/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched.

### 第二类专属编号 129｜全局登记 1660

**原始标题：** Add paragraph chapter base to measured line positions (ABSOLUTE UTF-16 HANDOFF CORRECTED; PAGE PRODUCER OPEN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7e1fc3e68ad22c6923ff0a8906815561b36217ee`。
- Source review found that ParagraphTextMetrics emitted paragraph-local UTF-16 offsets in fields named `chapterStartUtf16/chapterEndUtf16`. Pinned TextChapterLayout assigns `TextLine.chapterPosition = chapterStart + layout.getLineStart(lineIndex)`; later paragraphs therefore require their absolute chapter base. Added a validated `chapterStartUtf16` input to the paragraph metrics factory and apply it only when emitting line records. Line breaking, compressor indexes, excluded-position arrays and glyph-offset lookups remain paragraph-local, avoiding a coordinate-system change inside the compressor.
- Added instrumentation regression sources for supplementary-code-point line records at a non-zero chapter base and wrapped StaticLayout ranges. Tests NOT EXECUTED. This corrects the line-to-chapter coordinate handoff only; it does not create TextLine/TextPage, page splitting, title/Review/image geometry or a measured page-offset table. No Gradle/test/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched.

### 第二类专属编号 130｜全局登记 1661

**原始标题：** Keep punctuation exclusions paragraph-local after chapter-base support (COORDINATE CONTRACT CLARIFIED)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `9930d31b0e7c2ee5003b05fbd81c8e83a89b405d`。
- Follow-up source review clarified that `excludedPositions` is sized and consumed against the paragraph's own UTF-16 string, not the full chapter. Corrected the API contract/error text to say paragraph-local and added a non-zero chapter-base regression source proving exclusions still target the original paragraph-local code unit while emitted line positions are absolute chapter offsets.
- Tests NOT EXECUTED. This is a coordinate-contract clarification only; no TextLine/TextPage producer or page-offset table was added. No Gradle/test/build/CI/APK/workflow/server action; default WebView UI and original APK/data untouched.

### 第二类专属编号 131｜全局登记 1672

**原始标题：** Preserve measured page offsets when reader host refreshes the same chapter snapshot (PHASE 3; SOURCE UPDATED, REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `bd54db9abad79536f90032fa510dd7ef33e60eb9`。
- The reader host currently reconstructs its snapshot from Activity fields and leaves `pageOffsetTable` null. The process-scoped session can hold a measured table independently; blindly replacing its snapshot with the host copy would discard those offsets. Session refresh now retains an existing table only when session/source/book/chapter URL/index and exact chapter text all still match and the table length matches the UTF-16 text length. A changed chapter or changed text drops the table.
- Registry attach/current-state/detach now publish the session's merged immutable snapshot after applying a host refresh, so the host's null table cannot temporarily hide or overwrite a same-chapter measured table. Added a regression source for preservation and chapter-change invalidation.
- Regression source NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action. This is lifecycle protection for the future real page producer, not a page producer: no TextChapterLayout has been migrated or connected, no offsets are yet generated, and Phase 3 remains open. Reader UI and original APK/data remain untouched.
- Next: continue the pinned TextChapterLayout dependency closure and integrate the actual producer into the chapter-load generation fence; derive page starts exclusively from generated TextPage.chapterPosition. Keep review count/key maps chapter-bound and immutable, inject bounded read-only image dimensions, and do not revive unused review-summary DTOs or fake columns.

### 第二类专属编号 132｜全局登记 1673

**原始标题：** Close the pinned pagination producer dependency map before porting entities (PHASE 3; SOURCE AUDIT ONLY)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `525d6c5c984a28ee57068c03c1c3e39c5734b445`。
- Re-counted the pinned `ui/book/read/page` tree: 43 Kotlin source files; current target contains 7. The missing production closure is not a single layout class: it includes `TextChapterLayout`, `TextChapter`, `TextPage`, `TextLine`, `TextParagraph`, and all seven concrete column classes (`BaseColumn`, `TextBaseColumn`, `TextColumn`, `TextHtmlColumn`, `ImageColumn`, `ReviewColumn`, `ButtonColumn`). The existing paragraph measurement helpers are only leaf-level measurement pieces.
- The pinned `TextChapterLayout` constructor snapshots global `ChapterProvider` geometry/paints and `ReadBookConfig`/ `AppConfig` flags. Its active algorithm also reads `ReadBook.bookSource`, `JsSourceReview`, review counts/width/refresh callbacks, and writes via `ImageProvider.cacheImage`, `appDb.bookChapterDao.upWordCount`, and `BookHelp.saveImages`. Image dimensions are queried at title-image, inline-image and body-image paths. Therefore copying the layout file as-is would retain global reader cursor coupling and write side effects; replacing those with null/no-op stubs would not preserve upstream behavior.
- Call-graph boundary: `TextChapterLayout` uses actual `TextLine`/ `TextPage` geometry and column creation/reflow. Drawing entry points (`ContentTextView`, `HighlightDraw`, CanvasRecorder) are not direct layout inputs, but line/page render-height metadata and column geometry remain part of the page result. They may be separated only through a real renderer contract while preserving measured behavior; no fake columns or reduced page DTOs.
- Migration gate: first define the immutable per-layout input from resolved Book/BookChapter/BookSource/BookContent, viewport and paint metrics, style flags, chapter/request fence, and immutable chapter-bound review count/key maps. Then port the actual entities and concrete columns as a compile-closed group, inject the bounded read-only image-dimension resolver at every measurement site, remove layout-time image cache/database writes from the measurement path, and wire the real producer into chapter loading. The resulting page starts must come only from generated `TextPage.chapterPosition`.
- No source/test changed in this audit; no tests/Gradle/build/CI/APK/workflow/server action. This record narrows the next implementation slice; it does not close the page producer or Phase 3. Default WebView reader UI and original APK/data remain untouched.

### 第二类专属编号 133｜全局登记 1674

**原始标题：** Add immutable request-scoped pagination input contract (PHASE 3; SOURCE + REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `61009bb8fec77048375376f9b8662b1ea4daa8f0`。
- Added `LegadoPageLayoutInput.kt`: a request-scoped envelope retaining the exact resolved pinned Book/BookChapter/BookSource/BookContent models while snapshotting the session/request/chapter identity fence, viewport insets, scalar paint metrics, layout style flags, chapter-bound review count/key maps, and already-available image dimensions.
- The contract rejects incomplete/mismatched model identity, invalid viewport geometry, non-finite paint/style metrics, invalid review IDs/counts, and invalid image dimensions. Review maps are defensive unmodifiable copies; unknown review counts remain distinct from zero. No global ReadBook/ChapterProvider lookup, image fetch/cache write, Room write, or fabricated geometry is introduced.
- Added focused contract regression sources for exact generation/chapter fencing, viewport geometry, finite metrics, review snapshot defensive copying and unknown-vs-zero behavior. Tests NOT EXECUTED; compilation unverified.
- This is the first immutable-input boundary required by 1673, not a page producer: no upstream TextChapterLayout/entities/columns have been migrated, no TextPage.chapterPosition offsets are generated, and Phase 3 remains open. Default WebView UI, original APK/data, workflows and CI state are unchanged. No Gradle/build/CI/APK/server action.
- Next: thread this input through the real pinned TextChapterLayout and its actual TextLine/TextPage/column closure; replace global ChapterProvider reads with chapter-bound snapshot access and use the bounded read-only image-size resolver at every measurement site. Do not introduce no-op renderers or DTO columns.

### 第二类专属编号 134｜全局登记 1675

**原始标题：** Resolve immutable chapter-bound review snapshots for pagination (PHASE 3; SOURCE + REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `f0edda8ff88621d0394385b90753f1962e62404d`。
- Added `LegadoPageReviewSnapshotResolver`: it resolves the pinned `JsSourceReview.getReviewSummaryAwait(source, book, chapter)` against the exact `LegadoPageLayoutModels`, validates source/book/chapter/index identity against the layout fence, and rechecks the caller's request-generation predicate after the suspending JS call. A stale result is discarded; a missing upstream provider remains distinct from an available provider with an empty summary.
- Added immutable snapshot lookup helpers matching the pinned `ChapterProvider.getReviewCount` paragraph/title ID mapping and key lookup, without installing or reading mutable global ChapterProvider callbacks or `ReadBook.durChapterIndex`.
- Added focused regression sources for title ID `-1`, paragraph ID offset, missing/zero counts, key mapping and unavailable-provider behavior. Tests NOT EXECUTED; compilation unverified.
- This is the review-input capture slice consumed by the upcoming isolated layout port; it does not yet create TextChapterLayout/TextPage or measured offsets. Existing WebView UI, original APK/data, workflows and CI remain unchanged. No Gradle/build/CI/APK/server action.
- Next: migrate the real pinned TextChapter/TextPage/TextLine/column closure and make the layout consume this snapshot plus read-only image dimensions. Do not route through global ChapterProvider or synthesize page offsets.

### 第二类专属编号 135｜全局登记 1676

**原始标题：** Assemble request-fenced immutable pagination inputs from real chapter resources (PHASE 3; SOURCE + REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5747ef515b17bfd9b026103872bd6a4c14480615`。
- Added `LegadoPageLayoutInputResolver`, which validates the source/book/chapter/index fence against resolved pinned models, captures review summaries only when review layout is enabled, and rechecks request currency before and after suspending resource reads.
- The resolver snapshots only already-available image dimensions through `LegadoCachedImageDimensions.readExisting`; it does not call ImageProvider, download/cache images, or invent dimensions. Missing/unreadable resources remain unresolved. Duplicate/blank image source references are excluded.
- Added focused regression coverage for nullable/invalid/valid image-size conversion. Test NOT EXECUTED; compilation unverified.
- Corrected the runtime index to include record 1675, which was present in quick-start/checklist/CI summary but missing from the index. This adds immutable-input assembly; it still does not generate TextPage instances or measured offsets. WebView UI, original APK/data, workflows and CI unchanged. No Gradle/build/CI/APK/server action.
- Next: port and wire the pinned page entities/column/layout closure; derive offsets only from generated TextPage.chapterPosition.

### 第二类专属编号 136｜全局登记 1677

**原始标题：** Replace global review geometry reads with immutable per-layout metrics (PHASE 3; SOURCE + REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d3cd959571cc356869a0d57c626c4f25efaa73b0`。
- Extended the immutable style snapshot with the optional SVG review-icon aspect ratio captured for the layout. Added `LegadoPageReviewLayoutMetrics` to resolve chapter-bound review counts/keys and reproduce pinned `ChapterProvider` review height scaling (50–200 clamp), SVG aspect fallback/cap, visible-width cap, trailing inset and single/double-page start geometry using only the captured review snapshot, paint metrics and viewport.
- This is the immutable review-geometry provider slice for the upcoming real TextChapterLayout/ReviewColumn port; it does not install or read global ChapterProvider callbacks and does not fabricate TextPage positions. Regression sources cover count/key mapping, scale clamping, SVG ratio fallback, width cap and page-edge geometry. Tests NOT EXECUTED; compilation unverified.
- Default WebView UI, original APK/data, workflows and CI unchanged. No Gradle/build/CI/APK/server action. Phase 3 remains open.
- Next: use this per-layout provider while porting the real pinned TextLine/TextPage/ReviewColumn closure; keep rendering-only bitmap/cache calls outside measurement and wire only generated TextPage.chapterPosition into the page-offset table.

### 第二类专属编号 137｜全局登记 1678

**原始标题：** Match pinned ReviewColumn SVG count and bitmap sizing contract (PHASE 3; SOURCE + REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1ef05397b1bbf3ae9fa5811c0b0f967da911ff60`。
- Extended the immutable per-layout review geometry adapter with the exact pinned `ChapterProvider.getReviewCountText` 999 display cap and `ReviewColumn` rounded positive SVG bitmap request dimensions. Non-positive counts produce no icon request; geometry continues to use captured chapter review values, paint sizes, viewport and SVG aspect ratio only.
- Added regression coverage for count formatting, title/body bitmap dimensions and no-icon cases. Tests NOT EXECUTED; compilation unverified. This closes the SVG sizing contract needed by the upcoming concrete ReviewColumn port, not the actual column/layout producer or page offsets.
- WebView UI, original APK/data, workflows and CI unchanged. No Gradle/build/CI/APK/server action; Phase 3 remains open.
- Next: migrate the real TextLine/TextPage and concrete ReviewColumn path to consume the immutable per-layout metrics, preserving drawing behavior while excluding global ChapterProvider and cache/config reads from layout measurement.

### 第二类专属编号 138｜全局登记 1679

**原始标题：** Correct ReviewColumn bitmap request height to pinned 90% rule (PHASE 3; SOURCE + REGRESSION UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `4ae98e9d2c7f3f8cd06a2e55af452900058a74bb`。
- Rechecked the actual pinned `ReviewColumn.drawToCanvas`: the SVG bitmap request uses the full column width but only `height * 0.9f` for its requested height. Corrected `LegadoPageReviewLayoutMetrics.iconSize` to round that 90% height (minimum one pixel), instead of incorrectly requesting the full configured height. Updated title/body regression expectations accordingly.
- Tests NOT EXECUTED; compilation unverified. This fixes a concrete upstream parity mismatch in the immutable review-render input contract; the concrete ReviewColumn/TextLine/TextPage execution closure and page producer remain open.
- WebView UI, original APK/data, workflows and CI unchanged. No Gradle/build/CI/APK/server action; Phase 3 remains open.
- Next: migrate the actual review column and text/page entities to consume immutable layout metrics without global ChapterProvider reads in measurement; keep drawing bitmap generation as a renderer-side operation.

### 第二类专属编号 139｜全局登记 1680

**原始标题：** Match ReviewColumn effective image-line draw geometry (PHASE 3; SOURCE + REGRESSION UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `4bf837fa1fc9202d21a3747f39097750e0a24252`。
- Corrected the review SVG sizing adapter to accept the actual ReviewColumn bounds and effective draw height, rather than recomputing a nominal width from the default review geometry. This preserves custom/highlight-gap column widths. Added the pinned image-line height clamp used by `ReviewColumn.draw` and the separate 90%-height image touch target used by `ReviewColumn.isTouch`.
- Regression sources cover actual column-bound dimensions, zero/invalid geometry, image-line draw-height clamping and image touch height. Tests NOT EXECUTED; compilation unverified. This is still a renderer-input contract slice; the actual ReviewColumn/TextLine/TextPage execution closure and page producer remain open.
- WebView UI, original APK/data, workflows and CI unchanged. No Gradle/build/CI/APK/server action; Phase 3 remains open.
- Next: migrate real TextLine/ReviewColumn with the captured per-layout review provider, preserving draw/touch behavior without global ChapterProvider access; then close TextPage/page production.

### 第二类专属编号 140｜全局登记 1681

**原始标题：** Capture pinned review SVG aspect ratio in immutable page inputs (PHASE 3; SOURCE + REGRESSION UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `43f6de6003b91be8ab7ed06610d41164083bfddd`。
- Extended `LegadoPageLayoutInputResolver.resolve` with an optional explicit review SVG template snapshot. When supplied, it parses the exact pinned template after replacing `{{count}}` with `88`, matching `ChapterProvider.getReviewIconAspectRatio`, and stores only the finite positive ratio in the immutable style snapshot. SVG parsing runs off the caller thread; pagination does not read mutable `ReadBookConfig`.
- Added focused regression source for placeholder substitution, whitespace normalization, invalid/NaN/zero ratios and parser failure; the test explicitly imports the internal capture helper. Tests NOT EXECUTED; compilation unverified. Existing callers must pass the captured `ReadBookConfig.reviewIconSvg` value when wiring the real producer; no caller or TextPage producer is claimed complete here.
- WebView UI, original APK/data, workflows and CI unchanged. No Gradle/test/build/CI/APK/server action. Phase 3 remains open.
- Next: pass the captured SVG template at the future real layout-input call site, then migrate and wire the concrete TextLine/ReviewColumn/TextPage production closure.

### 第二类专属编号 141｜全局登记 1682

**原始标题：** Snapshot bounded review SVG template with immutable layout style (PHASE 3; SOURCE + REGRESSION UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `efc2d755e2612ad2c4333106ee2e4ee6eea26570`。
- Extended `LegadoPageStyleSnapshot` to retain the normalized review SVG template as immutable renderer input, alongside its captured aspect ratio. The snapshot enforces the pinned SvgUtils 512 KiB parser bound; blank/oversized templates fail closed to null. Resolver captures the normalized template and parses its `{{count}}` → `88` aspect ratio off-thread.
- Added regression source for whitespace normalization and the 512 KiB boundary; a malformed assertion found during post-commit static review was corrected before validation. Tests NOT EXECUTED; compilation unverified. No real ReviewColumn renderer consumes this template yet, and no production caller supplies the template.
- WebView UI, original APK/data, workflows and CI unchanged. No Gradle/test/build/CI/APK/server action. Phase 3 remains open.
- Next: migrate the real ReviewColumn/TextLine dependency closure to consume this immutable SVG template and review snapshot; do not introduce a parallel fake column model.

### 第二类专属编号 142｜全局登记 1683

**原始标题：** Port chapter-bound ReviewColumn geometry and hit testing (PHASE 3; SOURCE + REGRESSION UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `501771349db792720fc0709c4e6057d18cd13f71`。
- Extended the immutable review metrics with a chapter-bound column-bounds result, matching pinned ReviewColumn horizontal hit expansion (including image-line behavior), image vertical hit region, and SVG bitmap draw rectangle placement/centering. Column creation now uses the captured paragraph count, actual measured text end, page side, viewport and review width; absent/zero-count reviews produce no column.
- Added regression cases for double-page bounds, strict horizontal touch edges, image touch bounds, centered/non-centered bitmap placement, invalid bitmap dimensions and no-review omission. A missing pair of JUnit assertion imports was caught by static review and corrected; tests remain NOT EXECUTED and compilation unverified.
- This is the real ReviewColumn geometry/hit-test port only; Canvas drawing and the TextLine/TextPage/TextChapterLayout producer are not yet integrated. No global ChapterProvider, ReadBook cursor, image cache, database or UI access was introduced.
- WebView UI, original APK/data, workflows and CI unchanged. No Gradle/test/build/CI/APK/server action. Phase 3 remains open.
- Next: migrate the pinned TextLine and column interfaces as a compile-closed group, then wire these bounds into measured line construction.

### 第二类专属编号 143｜全局登记 1684

**原始标题：** Migrate ReviewColumn Canvas renderer with immutable inputs (PHASE 3; SOURCE + REGRESSION UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fd64d648c1a7eaad81fd2c303f563bf87088f44c`。
- Added a concrete chapter-scoped ReviewColumn renderer using the immutable review metrics and measured column bounds. It ports upstream SVG bitmap destination sizing/placement, image-vs-text effective height, vector/path fallback and count text rendering, plus image-specific two-axis hit testing.
- SVG bitmap generation remains an explicit caller-supplied input from the captured style template; the renderer does not read ChapterProvider/ReadBook, global config, image caches, network, or database. Fallback drawing restores the caller's Paint style.
- Added regression coverage for immutable column count/text and text/image touch behavior. Static review corrected the image hit-test sample to the pinned baseline-relative touch band; tests remain NOT EXECUTED and compilation unverified. The renderer is not yet attached to upstream TextLine/TextPage construction; full page production remains open.
- WebView UI, original APK/data, workflows and CI unchanged. No Gradle/test/build/CI/APK/server action. Phase 3 remains open.
- Next: migrate TextLine's measured geometry/column ownership and connect this renderer without restoring global reader cursor dependencies.

### 第二类专属编号 144｜全局登记 1686

**原始标题：** Port chapter/page state and concrete measured column contracts (PHASE 3; SOURCE + REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0d906c7935b25abe01b68ae6e207f635c278b1dc`。
- Added immutable chapter/page/paragraph entities whose page read lengths come from the first measured line's actual UTF-16 `chapterPosition`, not summed text lengths. Added bounded page lookup, previous/next page positions, content/unread extraction and paragraph reconstruction.
- Added distinct measured text, HTML, image and button column contracts. Text ranges are UTF-16; image placeholders consume one layout position; hit-testing preserves the pinned BaseColumn x-range behavior and allows the density-converted image touch extension to be supplied explicitly.
- Added regression sources for measured page offsets, paragraph reconstruction, UTF-16 surrogate-pair ranges and concrete column hit contracts. Static review completed; tests NOT EXECUTED and compilation unverified.
- This closes the page/chapter state and concrete-column model slice only. It does NOT claim a real TextChapterLayout producer, generated TextPage offsets, full pinned TextLine drawing, or end-to-end pagination. WebView UI, original APK/data, workflows and CI unchanged; no Gradle/test/build/CI/APK/server action.
- Next: migrate the pinned TextChapterLayout producer against the immutable layout input, create measured lines/pages using the already-ported measurement helpers, and publish page offsets only from those measured pages.

### 第二类专属编号 145｜全局登记 1688

**原始标题：** Assemble measured TextLine snapshots into immutable TextPage groups (PHASE 3; SOURCE + REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `17a314ff3872081cd0cc83cf0d47e740127cf918`。
- Added a pure measured-line page assembler. It groups already-measured lines by the captured page-height boundary, translates line Y geometry into page-local coordinates, retains each line's measured columns and UTF-16 chapter offset, and creates immutable TextPage/TextChapter snapshots.
- Added regression sources for vertical-boundary page splitting, page-local geometry translation, measured column ownership, incomplete-page state and empty input.
- Scope is intentionally limited to the measured-line -> page transition. It does NOT yet port upstream TextChapterLayout text shaping/StaticLayout, title/body construction, HTML/image parsing, punctuation/justification, or production invocation. No page offsets are published to the reader yet.
- Tests NOT EXECUTED; compilation unverified. No UI, original APK/data, workflow, CI, Gradle/build/APK/server action.
- Next: port the pinned TextChapterLayout measurement and column-production path against captured paints and immutable inputs; then call this assembler from that producer and publish measured page offsets.

### 第二类专属编号 146｜全局登记 1689

**原始标题：** Add a pinned paragraph-to-measured-line producer (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b022f59cb46d3c7109dc62aa2fd8d52a7e901db7`。
- Added a paragraph-scoped producer that invokes the existing pinned `ParagraphTextMetrics` adapter with either `StaticLayout` or `ZhLayout`, preserving absolute UTF-16 chapter offsets, punctuation line-end compression, title compression opt-out, measured paint baseline and explicit vertical line spacing.
- Added Android instrumentation regression sources for wrapped Latin/supplementary text, Chinese ZhLayout, contiguous source offsets, title handling and invalid paint/line-height geometry.
- This is a real paragraph line-measurement producer, but it is NOT yet the complete TextChapterLayout producer: title/body orchestration, image/HTML parsing, inline image spans, concrete per-glyph TextColumn/ImageColumn construction, justification/highlight spacing, page-boundary decisions and production reader invocation remain open. The output lines currently carry no drawing columns.
- Tests NOT EXECUTED; compilation unverified. No UI, original APK/data, workflow, CI, Gradle/build/APK/server action.
- Next: migrate TextChapterLayout's paragraph orchestration and column-placement helpers, then connect measured columns and page assembly without approximating unsupported branches.

### 第二类专属编号 147｜全局登记 1690

**原始标题：** Emit pinned natural text columns from measured paragraph lines (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `17986e11b02a3bb2469506b43eed62c81508f423`。
- Paragraph producer now maps measured code-point widths and punctuation draw offsets into concrete chapter-scoped `LegadoPageTextColumn` values using the pinned `LineColumnLayout.natural` coordinate algorithm. Each column retains exact UTF-16 chapter start/end and per-glyph draw offset; first body line indentation is represented as measured column geometry. Assembler now receives real columns rather than empty column lists from this producer.
- Added Android instrumentation regression sources for supplementary-character UTF-16 ranges, punctuation draw offsets, ordered natural column geometry and first-line indentation.
- Still incomplete: upstream first-line/middle-line full justification, hanging punctuation, highlight spacing, HTML spans, image/review placeholder substitution and click metadata, title/body orchestration, upstream variable line-height metrics, full chapter pagination orchestration and reader publication. No claim of complete TextChapterLayout parity.
- Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: port pinned TextChapterLayout first/middle/final line selection and justification inputs/columns, then HTML/image source substitution and chapter-level orchestration.

### 第二类专属编号 148｜全局登记 1691

**原始标题：** Port pinned full-justification line-column branches (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `20fa159ff133047e1a7a3b75f9b91eb88d37fa41`。
- Paragraph producer now routes configured non-final lines through pinned `LineColumnLayout.justifiedFirst` (indented first line) or `LineColumnLayout.justified` (middle line); final paragraph lines remain natural. It preserves computed indent width, justification start/gap, word-spacing-vs-letter-spacing choice, and hanging state in measured line snapshots. Natural layout also accepts the pinned hanging-width/padding inputs.
- Added instrumentation regression source for first-line full justification and final-line natural fallback.
- Remaining: exact upstream paragraph line-role orchestration (caller must identify final lines correctly), highlight spacing lookup, renderer application of spacing metadata, source/image/review columns, variable per-line font metrics, HTML spans and chapter/page production wiring. This does not complete full TextChapterLayout.
- Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: migrate chapter paragraph segmentation and source substitution/HTML/image column production, then bind line roles and page assembly in a real chapter producer.

### 第二类专属编号 149｜全局登记 1692

**原始标题：** Derive paragraph line roles from measured output (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `8a5a4465182dafe57d6f57b7f764a0a5045bde84`。
- Removed the caller-wide `isParagraphFinalLine` switch. A single complete-paragraph measurement now identifies its actual final measured line: with full justification enabled, the first and middle lines use the pinned justified-first/justified algorithms and only the final line remains natural. This removes the previous ambiguity where one boolean incorrectly classified every line in the paragraph.
- Clamp first-line indentation to the number of measured code points on that line before calling the pinned column helper, preventing a short first line from indexing beyond its measured words. Natural text columns, UTF-16 source ranges and draw offsets remain unchanged.
- Updated the instrumentation regression to assert first-line justification, middle-line justification and final-line natural fallback in one paragraph production call.
- Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Remaining: highlight spacing lookup and renderer application, HTML/image/review columns and metadata, variable per-line font metrics, title/body/chapter orchestration, actual page assembly invocation and reader page-offset publication. Third-stage pagination remains incomplete.
- Next: migrate the pinned chapter-level paragraph segmentation and HTML/source/image substitution path, then connect the complete measured line stream to page assembly.

### 第二类专属编号 150｜全局登记 1693

**原始标题：** Attach chapter review columns during measured page assembly (PHASE 3; SOURCE + UNIT REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `cbbddb68dfbe5b8c9ca0a62c7a67cd0f6fe07b1e`。
- Connected the existing immutable ChapterProvider review count/key snapshot to the measured-line -> page assembly seam. The assembler now attaches concrete ReviewColumn instances before TextLine ownership is finalized; title and paragraph IDs use the captured count/key mapping, and double-page placement requires explicit per-line left/right flags.
- Review columns retain the chapter review key alongside count, bounds, image/text touch semantics and captured line geometry. Disabled or unavailable review providers add no columns. Chapter identity and text length are checked against the assembler context to prevent cross-chapter reuse.
- Added unit regression sources for title/body review keys, assembly ownership, disabled/unavailable providers and double-page side placement.
- Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Remaining: highlight-spacing lookup/geometry, HTML/image/source substitution into measured columns, title/body/paragraph chapter orchestration, variable per-line metrics, actual reader invocation and page-offset publication. Third-stage remains incomplete.
- Next: connect source/image placeholder substitution and chapter paragraph segmentation to the same measured-line pipeline without invoking upstream cache writes or mutable reader globals.

### 第二类专属编号 151｜全局登记 1694

**原始标题：** Retain the full request fence in review-column inputs (PHASE 3; SOURCE REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1f886061399209184cb01a4c992f45015618c254`。
- Review-column layout inputs now retain the complete `LegadoPageLayoutFence` (session, request generation, source, book, chapter identity/index and chapter text length), rather than reducing it to chapter-only scalar fields. The normal constructor path derives the snapshot from the same `LegadoPageLayoutInput`; assembler still rejects chapter mismatch before attaching columns.
- Removed an unnecessary style/provider precondition that could reject a valid immutable snapshot constructed by tests or callers when review display is disabled; the producer itself remains responsible for returning no columns when disabled/unavailable.
- Regression source now builds the complete fence and explicitly asserts malformed double-page side flags are rejected.
- Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Remaining pagination gaps unchanged: chapter text orchestration, HTML/image/source substitutions, highlight spacing, variable per-line metrics, actual reader invocation and page-offset publication. Third-stage remains incomplete.

### 第二类专属编号 152｜全局登记 1695

**原始标题：** Add immutable chapter body segmentation plan (PHASE 3; SOURCE + UNIT REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `f8e6e51f9ab1b427bd5db0d114c12a159a9bea34`。
- Added a side-effect-free chapter body planner mirroring pinned `TextChapterLayout` dispatch for opt-in `[newpage]`, `<usehtml>` and ordinary text blocks. It preserves raw source UTF-16 offsets and extracts the pinned quoted-`src` image-tag form with exact tag ranges.
- Special directives remain ordinary text when special-style adaptation is disabled. Image references are metadata only: no size lookup, cache write, download, BookChapter mutation or reader-global access. Each block separately retains raw source length so HTML extraction cannot corrupt source-range validation.
- Added unit regression sources for dispatch, HTML extraction, paragraph offsets, exact image ranges, disabled special-style handling and malformed image tags.
- Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Remaining: feed the plan into paragraph measurement; immutable image width/size policy; HTML span measurement and HTML/image columns; source-to-layout mapping, highlight spacing, variable per-line metrics, production reader invocation and page-offset publication. Third-stage remains incomplete.
- Next: consume this plan in the chapter producer and connect plain-text blocks to the existing paragraph measurement pipeline; keep HTML/image handling unresolved until their pinned metrics and image-size inputs are available.

### 第二类专属编号 153｜全局登记 1696

**原始标题：** Connect plain chapter blocks to paragraph measurement (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `44d43194bea4c09c904468be96d12c9d55a9ae1f`。
- Added a chapter-body producer that consumes record 1695's immutable dispatch plan and invokes the existing pinned paragraph measurement producer for ordinary text blocks. It carries the running chapter-layout UTF-16 position and paragraph number, emits explicit page-break offsets, and follows upstream's no-extra-newline behavior for `[newpage]`.
- HTML and inline-image blocks stop the producer explicitly; they are not flattened into plain text and no guessed layout offsets are emitted. Image-size resolution, image replacement/columns, HTML spans, highlight spacing and page-break-aware assembly remain separate open work.
- Added Android instrumentation regression sources for ordinary text measurement, page-break position accounting, HTML stop behavior and inline-image stop behavior. Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: implement HTML span measurement and image/source replacement with immutable inputs, then add page-break-aware page assembly and chapter-level title/body orchestration. Third-stage remains incomplete.

### 第二类专属编号 154｜全局登记 1697

**原始标题：** Add explicit UTF-16 source-to-layout mapping primitives (PHASE 3; SOURCE + UNIT REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `4b0249acb65dc8ed61de9de7e0e24f7a52a6ae0b`。
- Added a bidirectional immutable UTF-16 map with distinct source-backed, replacement, removed and synthetic spans. It models image-tag placeholders, removed `[newpage]` markup and synthetic paragraph newlines without guessing offsets; removed spans map to the following visible layout boundary, and synthetic spans retain an explicit source anchor.
- Extended the chapter content plan to retain the exact original source range of extracted `<usehtml>` bodies, including leading whitespace and supplementary characters. This fixes the prior ambiguity where extracted HTML text length differed from its original source range.
- Added focused JVM regression sources for supplementary-plane UTF-16 text, image replacement, removed page-break markup, synthetic newlines, invalid/incomplete maps and HTML body source ranges.
- This is a mapping contract and planner correction only: it is not yet consumed by the production chapter producer; HTML entity decoding/Spanned offsets, image sizing/columns, title orchestration, page-break-aware assembly and reader publication remain open. Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: make the chapter producer emit this map from its exact upstream transformations, then use the mapped measured positions to build HTML/image columns and page-break-aware pages.

### 第二类专属编号 155｜全局登记 1698

**原始标题：** Make measured page assembly consume explicit [newpage] boundaries (PHASE 3; SOURCE + UNIT REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `cbf7ede7e6075a15c541c58e429830440cf3a011`。
- Extended the measured-line assembler to consume ordered absolute UTF-16 page-break offsets. A break now finishes the current non-empty page before the first measured line at/after that boundary, even when the page-height limit would otherwise fit both lines; leading/trailing breaks do not create empty pages.
- Rejects out-of-range, unordered and mid-line break offsets rather than silently splitting text or manufacturing positions. Existing measured line geometry, columns, review attachment and actual first-line chapter positions remain authoritative.
- Added JVM regression sources for explicit page splitting, empty-page suppression and invalid break offsets. Tests NOT EXECUTED; compilation unverified.
- This closes only the assembler's page-break consumer contract. The chapter-body producer's emitted offsets are not yet connected to this assembler; source/layout mapping consumption, HTML/image/title orchestration and production reader/page-offset publication remain open. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: wire the chapter producer's page-break offsets and source/layout map into one request-fenced chapter layout producer, then add real HTML/image column paths.

### 第二类专属编号 156｜全局登记 1699

**原始标题：** Align chapter source coordinates with native BookContent text (PHASE 3; SOURCE + UNIT REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `f54f8f094a2c1d3cb9d5a7d645499b2f264f5ebd`。
- Corrected the chapter plan's original-source coordinate length to match pinned `BookContent.toString()` / `textList.joinToString("\\n")`: separators exist only between body blocks, not after the final block. Block starts remain unchanged; the final block now ends exactly at the native source length.
- Added a regression for the native joined-text length and a map regression proving that TextChapterLayout's final synthetic layout newline maps to the end boundary of the source rather than inventing an original source character.
- This fixes a one-UTF-16-unit-per-chapter trailing-coordinate drift in the planner/map contract. The full producer still must construct and consume the map for actual transformations. Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: build the source/layout map from every pinned body transformation and pass its mapped positions through measured columns, HTML/image handling and actual page assembly.

### 第二类专属编号 157｜全局登记 1700

**原始标题：** Connect complete plain-text source mapping to the chapter body producer (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c7603c9f121f35cc8db2d239a9fe6952d7d1c517`。
- Added a chapter-plan mapper that builds a complete body-local source/layout map for the currently supported exact branches: ordinary text keeps its source span and receives the upstream synthetic newline; [newpage] markup and its inter-block separator are removed without advancing layout coordinates.
- The body producer now returns that map and asserts its layout length matches the actual measured cursor. HTML and image blocks remain explicit stop points and return no complete map rather than fabricating parsed/image offsets.
- Extended instrumentation regressions to verify map lengths, source positions across a removed [newpage] block and fail-closed behavior for HTML/image chapters. Tests NOT EXECUTED; compilation unverified.
- This connects mapping to the producer only for ordinary text/page-break-only chapters. HTML Spanned/entity mapping, image replacement/columns, title offsets, assembler invocation and production reader publication remain open. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: pass complete producer output into the page assembler with the same request fence, then publish only mapped measured page starts to the reader/read-aloud session.

### 第二类专属编号 158｜全局登记 1701

**原始标题：** Map measured page starts back through the chapter source/layout map (PHASE 3; SOURCE + UNIT REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `2fe02d8d83e81e15c58cf67793999232d4781918`。
- Added a preferred page-offset mapping overload that consumes the exact body-local source/layout map. It keeps page starts sourced from measured `TextPage.chapterPosition`, removes only the title layout prefix, and translates the remaining measured position back to native `BookContent.toString()` UTF-16 coordinates.
- Rejects chapter-length mismatches, invalid measured positions and non-monotonic mapped page starts; no character-count or image-offset guessing is used.
- Added JVM regressions for [newpage] removal, synthetic newline mapping, source-length mismatch and unmapped page positions. Tests NOT EXECUTED; compilation unverified.
- This supplies the exact source-coordinate conversion contract but does not yet publish the resulting table from a production page producer into the live reader/read-aloud snapshot. HTML/image chapters still fail closed until their source maps exist. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: connect the request-fenced page producer to the measured page assembler and publish only the resulting measured/mapped table through the existing reader-host snapshot contract.

### 第二类专属编号 159｜全局登记 1702

**原始标题：** Require measured pagination to begin at chapter offset zero (PHASE 3; SOURCE + UNIT REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `f7b33cadae90a7f498314a268489ba47634500a5`。
- Tightened the source-layout page-offset overload to reject a measured page list whose first `TextPage.chapterPosition` is not zero. The mapper no longer silently manufactures a zero source offset for a truncated/non-origin page sequence.
- Added a regression for non-zero first measured page positions. Tests NOT EXECUTED; compilation unverified.
- This is a validation correction to the page-offset contract; production page assembly and reader publication remain open. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.

### 第二类专属编号 160｜全局登记 1703

**原始标题：** Connect chapter body output to page assembly and measured source offsets (PHASE 3; SOURCE + UNIT REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `88ee2c1752719cddc1c10b2ab8bf6d684bcd31fb`。
- Added one assembler entry point that consumes the body producer result, combines caller-supplied measured title lines, passes the producer's [newpage] offsets into the measured page assembler, and derives the read-aloud page table from the resulting pages' actual chapter positions through the complete source/layout map.
- The page table is withheld when the body map is absent/inconsistent or the producer is incomplete; HTML/image stop paths cannot publish guessed page coordinates.
- Added JVM regressions for the plain-text + [newpage] producer → page assembly → source offset path and for refusing a complete table on unsupported HTML. Tests NOT EXECUTED; compilation unverified.
- This closes the pure producer-to-assembler-to-offset path for plain-text/page-break-only chapters. It is not yet invoked by SourceChapterActivity or published into ReadAloudReaderSession; HTML/image/title production, full request-fenced reader invocation and rendering parity remain open. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: connect the assembled result to a request-fenced live reader update without substituting WebView scroll estimates for measured TextPage positions; then migrate HTML/image/title branches.

### 第二类专属编号 161｜全局登记 1704

**原始标题：** Reset page-local Y after explicit [newpage] splits (PHASE 3; SOURCE + UNIT REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7d827b14bed02b6c93343cbd12385eb1be30258a`。
- Static review found that the new forced-break branch finished the previous page but retained its old pageTop, leaving the next page's first line at a non-zero page-local Y. The assembler now resets pageTop/pageBottom to the next measured line's actual top immediately after a forced split.
- Extended the producer-to-assembler regression to assert the first line on the new page starts at local Y=0. Tests NOT EXECUTED; compilation unverified.
- This is a correctness fix within the plain-text/[newpage] assembly path. HTML/image/title production and request-fenced live reader publication remain open. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.

### 第二类专属编号 162｜全局登记 1705

**原始标题：** Measure pinned global TEXT-style inline images as placeholder columns (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `f636c2fdb6fd1a735907beca67a1cd1e5c67d0be`。
- Migrated the pinned global `imageStyle=TEXT` branch: each exact `AppPattern.imgPattern` image tag becomes one `袮` layout placeholder; the placeholder width uses upstream `measureText("袮") * 1.5556f`; the measured text column is replaced by a typed `LegadoPageImageColumn` without performing an image-size lookup; an optional already-captured size is retained when available. No download/cache lookup is performed.
- Extended the source/layout mapper so each image tag maps to its one-character placeholder. The global TEXT branch does not require image dimensions or trigger image loading; non-TEXT image styles still stop the chapter before the image block.
- Added instrumentation regressions for inline placeholder width/source mapping and missing-size fail-closed behavior. Tests NOT EXECUTED; compilation unverified.
- This closes only the pinned global TEXT inline-image branch. Per-image URL options/style/click handling, FULL/SINGLE/LEFT/RIGHT standalone image geometry, HTML images, HTML Spanned columns, title image and actual reader publication remain open. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: port per-image URL options and non-inline image placement using captured dimensions, then HTML spans and request-fenced page publication.

### 第二类专属编号 163｜全局登记 1706

**原始标题：** Preserve per-image inline style, width and click URL options (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c3753d107ea96932398418de3d8991bb9f63ef92`。
- Ported the pinned `AnalyzeUrl.paramPattern` + JSON option handling for per-image inline `style`, `width` and `click`. Lowercase `text` maps to `袮`, uppercase `TEXT` maps to `꧁`; both use the pinned review-character width. Width options scale only from a captured image size and the captured visible width; click actions are retained on `LegadoPageImageColumn`.
- The pinned global TEXT style continues to bypass per-image options and does not require image-size lookup. Non-inline styles remain fail-closed until their separate page-image geometry is implemented; a width option without a captured size is also fail-closed.
- Added instrumentation regressions for JSON option parsing, width scaling, click retention and non-inline stop behavior. Tests NOT EXECUTED; compilation unverified.
- This closes only inline per-image `text`/`TEXT` options. Standalone FULL/SINGLE/LEFT/RIGHT image geometry, HTML images/Spanned columns, title image, full highlight-spacing geometry and live reader publication remain open. No Gradle/build/CI/APK/workflow/UI/original APK/data/server action.
- Next: migrate standalone image page geometry with exact page-height/centering rules, then HTML spans and request-fenced reader publication.

### 第二类专属编号 164｜全局登记 1707

**原始标题：** Port standalone image placement into chapter measurement and page assembly (PHASE 3; SOURCE + REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `461921b71a5e51f2147762122acb718e1d6a1a21`。
- Added request-input-only standalone image geometry for the pinned FULL/SINGLE/LEFT/RIGHT/default branches. FULL uses visible width and pinned overflow behavior (including scroll-page overflow); SINGLE reserves a page and preserves vertical centering; ordinary images are bounded by the viewport and LEFT/RIGHT preserve horizontal alignment. URL-option width/click and the one-character UTF-16 image placeholder are retained.
- Connected non-inline image matches in the chapter-body producer to the standalone geometry result and measured page assembler. Image-owned page starts now reset page origin without erasing SINGLE centering; scroll FULL images may exceed the viewport without an unintended page split. Source/layout mapping still consumes the complete image tag as one layout placeholder.
- Standalone dimensions are read only from the immutable captured image-size map. No image download/cache write, database mutation, original APK/data access, or UI change was introduced.
- Added JVM geometry/assembler regressions and Android instrumentation coverage for standalone image placement, source offsets and click retention. Tests NOT EXECUTED; compilation unverified.
- This closes standalone image geometry for the current ordinary-text image path only. HTML Spanned/image/button columns, title/title-image orchestration, complete highlight-spacing geometry and request-fenced production reader publication remain open. No Gradle/build/CI/APK/workflow/server action.
- Next: implement HTML Spanned line/column measurement with exact image/button span offsets and source mapping, then title/title-image orchestration, highlight geometry and live request-fenced publication.

### 第二类专属编号 165｜全局登记 1708

**原始标题：** Preserve horizontal page origin for standalone image columns (PHASE 3; SOURCE + INSTRUMENTATION REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `9da3b27c40d9de69edc1e3a98d4c39cba838e657`。
- Static review of the newly connected image path found that standalone geometry supported an absolute horizontal origin, but the chapter-body producer always left it at zero. Added an immutable scalar input for the origin and passed it through to the image column; the regression now asserts that the page inset is preserved.
- This prevents images from being shifted left when the content viewport begins after reader padding or a double-page column origin. It does not introduce a new renderer or alter the Badcat UI.
- Regression source UPDATED, NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server action.
- Next remains HTML Spanned/image/button column production and exact source mapping; title/title-image, complete highlight-spacing geometry and request-fenced live reader publication remain open.

### 第二类专属编号 166｜全局登记 1709

**原始标题：** Map standalone and inline image tags to one measured UTF-16 placeholder (PHASE 3; SOURCE + ANDROID REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 4146ff74705fbf393368820f18300adf019a7aff.
- Fixed a concrete coordinate-space defect in LegadoPageChapterBodyLayoutProducer: image matches are located in the original source string, but the pinned layout replaces each complete <img> tag with exactly one UTF-16 placeholder. The producer previously reused raw-source cursors as measured chapter offsets and advanced the layout cursor by the full HTML tag length. This made text/image positions after an image incorrect and caused the producer cursor to disagree with the source/layout map for image-bearing blocks.
- Added a separate transformed layoutCursor: ordinary text advances by its measured UTF-16 length, every inline or standalone image advances by one, and the synthetic block newline advances by one. Source matching still uses the original sourceCursor; image click/source metadata remains unchanged.
- Replaced the standalone-image regression with a two-image case asserting both measured chapter positions, click metadata, source-to-layout conversion, total layout length and producer cursor. Test source UPDATED, NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action. Existing UI is unchanged.
- Remaining independent-image work is not declared complete: HTML Spanned image spans, title-image orchestration and request-fenced live reader publication remain open.

### 第二类专属编号 167｜全局登记 1710

**原始标题：** Match pinned SINGLE image page ownership on an empty page (PHASE 3; SOURCE + JVM REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main f328448e6557b5365e33fcc87d1d014455ad8dae.
- Compared the actual pinned TextChapterLayout.setTypeImage branch: SINGLE calls prepareNextPageIfNeed() only when durY > 0f. The local standalone-image producer incorrectly set startsNewPage=true unconditionally, so the first SINGLE image on an empty chapter/page was treated as a page transition. This could manufacture an empty leading page and shift the image's page index.
- Corrected the branch to start a new page only when currentTopPx > 0f; vertical centering remains applied after the page-origin decision. Added a regression proving a first landscape SINGLE image remains on page zero and is centered, while the existing non-empty-page case still advances.
- Source + JVM regression UPDATED, NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action. UI unchanged. Remaining HTML Spanned/image, title-image, highlight geometry and live reader publication work is not claimed complete.

### 第二类专属编号 168｜全局登记 1711

**原始标题：** Reset measured page-local Y after explicit [newpage] (PHASE 3; SOURCE + ANDROID REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main d37de80ab4f49079769f6d3911161a0450425d31.
- Traced the explicit PAGE_BREAK path against pinned TextChapterLayout: `[newpage]` calls `prepareNextPageIfNeed()`, which completes the current page and resets `durY = 0f`. The body producer previously emitted only the chapter offset and left its local `top` unchanged, so all following measured lines retained the previous page's Y coordinate even though the assembler split the page.
- Reset the producer's page-local Y to zero at the same boundary while preserving the source/layout chapter offset and no-synthetic-newline rule. Extended the existing Android regression to assert that the first measured line after [newpage] starts at Y=0.
- Source + Android regression UPDATED, NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action. UI unchanged. HTML Spanned/image columns, title-image orchestration, highlight geometry and live reader publication remain open.

### 第二类专属编号 169｜全局登记 1712

**原始标题：** Preserve case-sensitive per-image TEXT dispatch (PHASE 3; SOURCE + ANDROID REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 1ca6964de8a662fb59495ee68e05a82b4190839b.
- Compared the pinned TextChapterLayout per-image `when(style)` dispatch: only exact lowercase `text` and uppercase `TEXT` are inline placeholders; mixed-case values fall through to standalone image layout. The local parser incorrectly used equals(ignoreCase=true), treating mixed-case `Text` as an inline placeholder and assigning the wrong placeholder semantics.
- Changed per-image dispatch to exact case-sensitive matching while preserving the separate global image-style TEXT check (which is case-insensitive upstream). Added an Android regression requiring mixed-case `Text` to produce standalone image geometry and preserve click/size metadata.
- Source + Android regression UPDATED, NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action. UI unchanged; HTML Spanned and title-image production remain open.

### 第二类专属编号 170｜全局登记 1713

**原始标题：** Preserve SINGLE centering without creating an empty leading page (PHASE 3; SOURCE + JVM REGRESSION CORRECTED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 1f07a3ba94d6bb1566e507e7a8edcd6a7e6e477b.
- Corrected the interpretation introduced in record 1710. Pinned `setTypeImage(SINGLE)` does not call `prepareNextPageIfNeed()` when `durY == 0`, but the local `startsNewPage` flag also tells the measured assembler to keep the page-local origin at zero. The assembler calls `finishPage()` only when the current page already contains lines; therefore setting this flag for the first image does not create an empty leading page. It is required to preserve the upstream vertical-centering Y coordinate instead of normalizing it to zero.
- Restored `startsNewPage = true` for SINGLE and corrected the regression expectation. The existing assembler regression `imageOwnedPageKeepsSingleStyleVerticalCenteringAtPageOrigin` verifies one page only and retains the image's centered top/bottom coordinates. Record 1710's claim that false avoids an empty leading page was incorrect and is superseded by this fix.
- Source + JVM regression UPDATED, NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action. UI unchanged.

### 第二类专属编号 171｜全局登记 1714

**原始标题：** Resolve title-image URL options with the pinned title-specific dispatch (PHASE 3; SOURCE + JVM REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 10827230ddc28c7f8abd2106bbae704feaeb9d60.
- Compared `TextChapterLayout.getTextChapter()` title-image handling with the ordinary body-image path. Title images always parse per-image `style`, `width` and `click` options before falling back to the global style; exact `text` and `TEXT` become different inline placeholders, while mixed-case styles remain standalone. This differs from the body producer's global-TEXT fast path, which intentionally bypasses per-image options.
- Added `resolveTitle()` to the existing image-options parser and a distinct immutable title-image result. It applies the pinned integer width scaling and small-image default, preserves click even for global TEXT mode, allows explicit inline styles without cached dimensions, and fails closed when standalone dimensions are unavailable. No image I/O/cache mutation is performed.
- Added JVM regressions for title `text`/`TEXT`, click retention, percentage width, small-image default, mixed-case fallback and missing-dimension fail-closed behavior. Tests NOT EXECUTED; compilation unverified. This closes title-image option resolution only; title text/image measurement and title-page orchestration remain open. No Gradle/build/CI/APK/workflow/server/original-app/data action; UI unchanged.

### 第二类专属编号 172｜全局登记 1715

**原始标题：** Preserve pinned HTML button/HR spans during <usehtml> parsing (PHASE 3; PARSER + ANDROID REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main d24aba74bede9147a28c840d0d5cbb2a93c0586e.
- Added an isolated Spanned parser for the pinned custom <button> and <hr> TagHandler behavior. Button markup is replaced by its visible name while retaining the exact @onclick: action and measured ReplacementSpan range; HR retains the upstream em-dash plus newline placeholder and vertical metrics. Android Spanned UTF-16 offsets are preserved; no reader/global-state or image-cache access occurs.
- Added Android regressions for button text/action/span range, HR placeholder/range, and the no-delimiter plain-text fallback. Tests NOT EXECUTED; compilation unverified.
- This closes only HTML custom-tag parsing; StaticLayout HTML lines, image spans, HTML source mapping and final HTML columns are not yet connected to the chapter producer. No Gradle/build/CI/APK/workflow/server/original-app/data action; UI unchanged.

### 第二类专属编号 173｜全局登记 1716

**原始标题：** Match exact pinned HTML span measurement metrics (PHASE 3; SOURCE CORRECTION, REGRESSION SOURCE RETAINED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main acfdb069f090a4d7fc4ac2e9f1730658db9f8819.
- Follow-up source comparison corrected the new parser's span metrics to the pinned TagHandler exactly: button width truncates measured text plus horizontal padding before adding margins; HR width truncates the measured placeholder; both spans update only the upstream ascent/descent fields and leave top/bottom untouched.
- No new test execution or build. Existing 1715 Android regression source remains NOT EXECUTED. Full HTML StaticLayout/image columns/source mapping remain open; no CI/APK/workflow/server/original-app/data action; UI unchanged.

### 第二类专属编号 174｜全局登记 1717

**原始标题：** Connect title-image options to measured standalone geometry (PHASE 3; SOURCE + JVM REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7cfd6410df679ba39cd188d15f3878f76516d9b6`。
- Added `LegadoPageTitleImageLayoutProducer`: title-specific URL options feed the shared pinned standalone-image geometry producer, retaining title ownership, chapter position, click action, width scaling, page-origin/centering and scroll-page behavior. Inline `text`/`TEXT` images are handed back to the title text caller without creating standalone image lines; missing standalone dimensions fail closed.
- Added JVM regressions for title FULL geometry with percentage width/click, inline review-placeholder handoff and missing-dimension failure.
- This closes the title-image option-to-geometry adapter only. It does NOT yet measure title text, merge inline placeholders into title text, calculate title spacing/title offsets, or orchestrate title/body pagination. Tests NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action; UI unchanged.

### 第二类专属编号 175｜全局登记 1718

**原始标题：** Correct title FULL image regression to pinned viewport scaling (PHASE 3; REGRESSION SOURCE CORRECTED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b39a4104313d9f3ce7e4f7c8f5e607232a4bcdc0`。
- Static review caught an incorrect expectation in record 1717's new test: the URL width option first scales the captured source dimensions, but pinned `setTypeImage(FULL)` then expands the image to the full visible width while preserving the scaled aspect ratio. Corrected the expected measured bounds and final geometry from 240×120 to 480×240 at the 480 px viewport, retaining the 12 px horizontal origin and click action.
- Regression source CORRECTED, NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action; UI unchanged.

### 第二类专属编号 176｜全局登记 1719

**原始标题：** Add title text measurement and title-page placement producer (PHASE 3; SOURCE + ANDROID REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `16201536c541fc28b9a2b1b183971cd28ceb7bf1`。
- Added `LegadoPageTitleTextLayoutProducer`, reusing the chapter's pinned StaticLayout/ZhLayout paragraph shaper with title punctuation-compression opt-out. It preserves UTF-16 title offsets, marks paragraph 0/title lines, applies title top spacing, title line/paragraph spacing, optional empty-content/SINGLE vertical centering, and START/CENTER/END column positioning. It returns the exact title layout length and next body Y.
- Added Android regressions for title UTF-16 measurement/top spacing, centered-column translation without offset mutation, and vertical-centering/top-spacing floor.
- Scope is deliberately bounded: this producer does not yet merge inline title-image placeholders, apply asynchronous title-review insets/spacing, or coordinate a standalone title image with body layout. It must be wired by the chapter orchestrator before claiming end-to-end title support. Regression source NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action; UI unchanged.

### 第二类专属编号 177｜全局登记 1720

**原始标题：** Orchestrate standalone title image before title text (PHASE 3; SOURCE + ANDROID REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d51b55a40293db11ce0d8fa7d3b1408ba0d94dee`。
- Added `LegadoPageChapterTitleLayoutProducer` to connect the existing title-image and title-text producers in the pinned `getTextChapter()` order. A standalone title image contributes its one-character UTF-16 placeholder before title text; title text retains its UTF-16 start, and its trailing synthetic newline is included in `titleLayoutLengthUtf16`.
- Added Android regressions for image-before-text ordering, image click/source column retention, emoji UTF-16 title length and inline-image fail-closed behavior.
- Inline title-image placeholders are still explicitly incomplete because their image-column mapping is not yet merged into title text. Asynchronous title-review insets/spacing, HTML Spanned layout, highlight geometry and live reader publication remain open. Regression source NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action; UI unchanged.

### 第二类专属编号 178｜全局登记 1721

**原始标题：** Bind measured title output to body start and final chapter assembly (PHASE 3; SOURCE + JVM REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `361e228bd5ab3c1eac9b1d4472c5dade2b74cfc5`。
- Added the body's absolute UTF-16 start to its result and a chapter-level assembler entry point that derives the context title length from the measured title, checks that body measurement starts exactly at the title boundary, and prevents an incomplete title from publishing a complete chapter/page-offset table.
- Added JVM regression coverage for title/body offset continuity, derived title length and stale-offset rejection. This closes the title-result → body-result → measured assembler contract only; production reader wiring, inline title-image mapping, review insets, HTML Spanned layout and full highlight geometry remain open. Tests NOT RUN; compilation unverified. No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

### 第二类专属编号 179｜全局登记 1722

**原始标题：** Reject body lines and page breaks before the measured title boundary (PHASE 3; SOURCE + JVM REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `cd53b0b0bd97586934c17d7529ea59d02b9bb1b3`。
- Tightened chapter assembly beyond checking the producer's declared body start: every measured body line and page-break offset must also be at or after the title's measured UTF-16 boundary, and the body's final cursor cannot move backwards. Added a regression for a stale body line even when the declared start is correct.
- This closes the title/body boundary validation gap in the isolated assembler. Regression source NOT RUN; compilation unverified. Production reader wiring, inline title-image mapping, review insets, HTML Spanned layout and full highlight geometry remain open. No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

### 第二类专属编号 180｜全局登记 1723

**原始标题：** Inline title-image columns and pagination Phase 3 naming (SOURCE + REGRESSION SOURCE ADDED, NOT RUN)

- 固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 将 pinned `text`/`TEXT` 单字符占位符纳入标题文本测量流，再替换为带图片源与点击元数据的类型化图片列；独立标题图片顺序和标题/正文 UTF-16 边界保持不变。
- 当前实现位于 `LegadoPageTitleTextLayoutProducer`、`LegadoPageChapterTitleLayoutProducer`、`LegadoPageTitleImageLayoutProducer` 与 `LegadoPageTextChapter`；标题图片 Android 回归源码已存在。
- 回归源码未执行，编译未验证。分页迁移的 HTML Spanned/source map、标题 review inset、高亮几何、实时阅读器发布、请求生命周期及端到端验收仍未全部闭合；本条不代表阅读器或分页迁移完成。无 CI/APK/服务器操作。

### 第二类专属编号 181｜全局登记 1724

**原始标题：** Preserve UTF-16/code-point distinction for inline title-image width (SOURCE + REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `80b08b32d75f262fd573fbfdcca95f7dd63aba1e`。
- Corrected the title inline-image width override index to use Unicode code-point count, while retaining UTF-16 chapter positions. The Android regression now places a supplementary emoji before the inline placeholder to exercise both coordinate systems.
- Regression source UPDATED, NOT EXECUTED; compilation unverified.
- The six pagination closure groups remain open except for the implemented inline-title-image column slice: full HTML Spanned/source mapping; title-review inset integration; full review/highlight geometry; live reader invocation and page-offset publication; request-generation lifecycle/cancellation; executed regression and end-to-end validation. Do not claim pagination Phase 3 complete.
- Pagination Phase 3 is the independent third-category page-layout migration workstream, not core roadmap Phase 3 (Rhino/BaseSource/JS lifecycle). No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

### 第二类专属编号 182｜全局登记 1725

**原始标题：** Fence every reader chapter load against newer navigation (SOURCE + REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `616eb58c994e9f34c77a3d48de12d3133a241e58`。
- Added a reader-wide chapter-load generation independent of the read-aloud callback generation. Initial content and delayed TOC publication both check the captured generation; chapter navigation checks it after content fetch and again before rendering, so a stale queued result cannot overwrite the latest chapter. Activity teardown invalidates the chapter generation.
- Extended the existing reader host contract regression to require the generation field, capture/check points and teardown invalidation. Regression source ADDED, NOT EXECUTED; compilation unverified.
- This closes stale chapter-result fencing for the existing reader load path. It does not forcibly interrupt an already-running synchronous engine request, nor does it replace the separate pending page-layout generation/job cancellation still required by pagination Phase 3.
- HTML Spanned StaticLayout/image/link/button columns and exact source mapping, title-review integration, complete highlight geometry, real measured-page producer publication, page-layout cancellation/resource release, and executed end-to-end regression remain open. No Gradle/build/CI/APK/workflow/server/original-app/data action; existing UI unchanged.

### 第二类专属编号 183｜全局登记 1726

**原始标题：** Fence initial-load failure UI and complete stale navigation callbacks (SOURCE + REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fb6dfa3e36e8bc95c66171ceeeed752d3517844d`。
- Follow-up review found two remaining edges in the new chapter generation fence: an obsolete initial-load failure could still replace the current status message, and a superseded chapter worker could exit without completing its still-current read-aloud callback. Both now check the generation; stale callback completion is suppressed if the read-aloud request itself has already been superseded.
- Extended reader host source-contract assertions for both edges. Regression source UPDATED, NOT EXECUTED; compilation unverified.
- This closes the remaining callback/status edges for chapter-load generation fencing. It still does not forcibly interrupt synchronous engine work or implement the independent page-layout job/generation lifecycle.
- HTML Spanned StaticLayout/image/link/button columns and exact source mapping, title-review integration, complete highlight geometry, real measured-page producer publication, page-layout cancellation/resource release, and executed end-to-end regression remain open. No Gradle/build/CI/APK/workflow/server/original-app/data action; existing UI unchanged.

### 第二类专属编号 184｜全局登记 1727

**原始标题：** Measure HTML Spanned blocks and connect body dispatch (SOURCE + ANDROID REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `638e4ba8157ef8bcef0a15cd04ed5e1087ddf40f`。
- Added a dedicated Spanned/StaticLayout producer and connected it to chapter-body dispatch. It emits typed HTML text/link columns, button hit columns, horizontal-rule columns and inline image columns when the pinned image-option resolver can resolve them. Unsupported or unresolved standalone HTML images fail closed rather than being flattened into text.
- HTML markup-to-Spanned source mapping is still not exact: body sourceLayoutMap remains null for HTML, so the assembler must not mark the chapter complete or publish read-aloud page offsets. This record closes only the first HTML measurement/dispatch slice, not full HTML support or live reader publication.
- Updated the body regression and added Android HTML layout regression sources. NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action; existing reader UI unchanged.

### 第二类专属编号 185｜全局登记 1728

**原始标题：** Correct HTML rule column source range and preserve pinned StaticLayout spacing (SOURCE REVIEW CORRECTION, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `f2b2e4993bc218d6f02b669a43bd1372de90f66f`。
- Static review of record 1727 corrected two HTML producer details before validation: horizontal-rule display metadata is now separate from its one-character UTF-16 source range, and HTML StaticLayout no longer inherits the ordinary paragraph line-spacing multiplier (the pinned HTML path uses StaticLayout defaults).
- HTML source mapping remains null for <usehtml>, and standalone HTML images remain fail-closed until their page-break/image dispatch is integrated. Regression sources remain NOT EXECUTED; compilation unverified. No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

### 第二类专属编号 186｜全局登记 1729

**原始标题：** Replace obsolete HTML fail-stop regression with measured-dispatch coverage (REGRESSION SOURCE CORRECTED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `22e3946a819e89cf26e1e690d8d2adb65f38a5a4`。
- Follow-up review found the body test still asserted the old HTML fail-stop contract even though the new producer is now dispatched. Replaced it with assertions for measured HTML line positions, styled text/link columns, and the deliberate null source map.
- Test source corrected but NOT EXECUTED; compilation unverified. HTML source mapping, standalone HTML image page dispatch, live reader publication, title-review/highlight completion and page-layout lifecycle remain open. No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

### 第二类专属编号 187｜全局登记 1730

**原始标题：** Measure HTML inline images before Spanned shaping (SOURCE + ANDROID REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `44bb8a4a8e08ac8b33b45dec8fa6b00e5fd6204b`。
- HTML ImageGetter now receives the immutable cached image-size snapshot and visible width, applies the pinned per-image width option before StaticLayout shaping, and sets the placeholder drawable bounds. The HTML producer uses the same option resolver and rejects an image when its actual dimensions are unavailable instead of accepting a collapsed zero-width span.
- Added Android regression sources for ImageGetter dimensions and the measured inline HTML image column. NOT EXECUTED; compilation unverified.
- HTML original-markup/Spanned source mapping remains null; standalone HTML image page dispatch, live reader measured-page publication, title-review/highlight completion and page-layout lifecycle remain open. No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

### 第二类专属编号 188｜全局登记 1731

**原始标题：** Repair HTML image-parser call formatting found during source review (SOURCE CORRECTION, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `6d82357468079ffc8ace7c68df36819013a6b50e`。
- Follow-up review caught a literal escaped-newline sequence in the new HTML producer's ImageGetter call. Replaced it with valid Kotlin multiline syntax; the call now passes captured image dimensions and visible width to the parser.
- Source corrected; regression sources remain NOT EXECUTED and compilation unverified. HTML source mapping, standalone image page dispatch and live reader publication remain open. No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

### 第二类专属编号 189｜全局登记 1732

**原始标题：** Match HTML image-option dispatch and retain click actions (SOURCE + ANDROID REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `90ba18b1c99e58f56f858a8a7965db95647ce367`。
- HTML now uses a dedicated image-option resolver matching the pinned HTML branch: per-image style overrides global style, text/TEXT matching is case-insensitive for HTML, and URL click actions survive inline image-column creation. This intentionally remains separate from ordinary body-image case-sensitive dispatch.
- Updated the HTML image regression to cover scaled dimensions and click retention. NOT EXECUTED; compilation unverified. Standalone HTML image page dispatch and exact HTML source mapping remain open, so HTML chapters cannot yet publish complete page-offset tables. No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

### 第二类专属编号 190｜全局登记 1733

**原始标题：** Trace pinned HTML image layout and source-mapping contract (UPSTREAM REVIEW; IMPLEMENTATION OPEN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `e886071f514739be4b1f4599d964f5a4fd2a65e8`。
- Compared the complete pinned `TextChapterLayout.setTypeHtml()` image branch with the local HTML producer. Upstream first parses HTML to Spanned and records source segments; while shaping each line, an `ImageSpan` with URL options resolves per-image style/width/click. A style whose uppercase value is `TEXT` becomes an inline image column; every other style dispatches to `setTypeImage(..., htmlSourcePosition = charIndex)`, which owns standalone image geometry/page transitions and source-image mapping. An ImageSpan without URL options also dispatches through the global image style.
- Local `resolveHtml()` currently handles only the inline TEXT branch; `LegadoPageHtmlLayoutProducer` returns incomplete with `html-standalone-image-requires-page-dispatch` for other styles. The local `Html.fromHtml()` result also has no exact raw-markup-to-Spanned source map, so arithmetic offsets are unsafe for entities, removed tags, generated newlines and image spans. The pinned `recordHtmlSource()` / `ParagraphItems` mapping semantics must be ported or equivalently reproduced before a complete source-layout map can be published.
- This record corrects the implementation target; it does not claim the gap fixed. No production source or regression was changed in this review; tests remain NOT EXECUTED and compilation unverified. Next: implement standalone HTML image dispatch with page ownership and exact source mapping together, then add mixed inline/standalone/entity/newline/click/page-boundary regressions. No build/CI/APK/workflow/server/original-app/data action; UI unchanged.

### 第二类专属编号 191｜全局登记 1734

**原始标题：** Dispatch standalone HTML ImageSpans through pinned image-page geometry (SOURCE + ANDROID REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ee93da4d26b7acafaa848fb80fda27933e89c570`。
- HTML ImageSpan handling now resolves both inline and standalone styles. Inline images remain columns on the HTML line; non-TEXT images call the existing standalone image geometry producer with the HTML UTF-16 placeholder position, resolved width/style/click, viewport geometry, page animation mode, paragraph spacing and touch extension. The standalone image line is emitted at the same point in the line walk as pinned `setTypeImage()`, before the containing HTML text line is appended.
- The chapter-body producer now passes its captured viewport/image-layout parameters into the HTML producer. HTML image resolution also preserves the upstream default standalone style when no global style is configured. Added an Android regression for a SINGLE-style HTML image, including source position, page ownership, geometry and click retention.
- **This closes standalone HTML image geometry dispatch only.** Raw-markup-to-Spanned source mapping remains unimplemented; HTML body sourceLayoutMap remains null, so chapter completion and page-offset publication remain fail-closed. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original-app/data action; UI unchanged.

### 第二类专属编号 192｜全局登记 1735

**原始标题：** Keep HTML standalone-image lines in monotonic chapter order (SOURCE + ANDROID REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `df3f31d266b4c1213996accd7f2a1755181db1d7`。
- Follow-up assembler-contract review found that emitting a standalone image before its containing HTML line left measured chapter positions out of order (the image placeholder can occur after the line's initial text). The HTML producer now flushes the preceding text segment, emits the one-UTF-16-unit standalone image line at its exact placeholder position, and continues with the following segment. This preserves monotonic source positions and keeps text before/after the image on the correct sides of the image-owned page transition.
- Extended the HTML standalone-image regression to assert nondecreasing measured chapter positions.
- Raw-markup-to-Spanned mapping remains open and HTML sourceLayoutMap remains null. Regression sources NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original-app/data action; UI unchanged.

### 第二类专属编号 193｜全局登记 1736

**原始标题：** Add fail-closed HTML raw-to-Spanned UTF-16 mapping and compose it into chapter offsets (SOURCE + REGRESSION SOURCES ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ee908cb0c257484f2991d5712bae1095cb26bf0a`。
- Added a parser side-channel aligning raw HTML UTF-16 ranges with the actual Android `Html.fromHtml(FROM_HTML_MODE_COMPACT)` Spanned output. Ordinary text is source-backed; decoded entities and image tags are replacement segments; removed tags and button action suffixes are skipped; generated BR/block newlines and HR output are synthetic/tag replacements. Supplementary Unicode is processed by code point while preserving UTF-16 boundaries. Unmatched visible characters/spans and non-newline output gaps fail closed.
- Composed the HTML-local map into the chapter-wide map, including extracted `<usehtml>` wrapper ranges and inter-block separators. Corrected HTML cursor accounting to match pinned `setTypeHtml()`: HTML contributes its parsed Spanned length only; it does not receive the ordinary-text block's additional synthetic newline.
- Added Android regressions for entity decoding, BR-generated newline, numeric supplementary entity, image-tag replacement, and full HTML block composition; added a JVM regression for preserving replacement/synthetic segments when composing maps. All tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original-app/data action; UI unchanged.

### 第二类专属编号 194｜全局登记 1737

**原始标题：** Integrate right-title review inset and pinned review-column edge geometry (SOURCE + REGRESSION SOURCES ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d72475472bad67fc1efe0351e9e0f6f8268d0136`。
- Captured right-title mode and source review capability in the immutable layout snapshot. When no summary provider exists, JS review-function capability or configured rule-review summary URL can reserve title space; when a provider exists, the actual title count decides. The chapter-title producer now applies the pinned trailing inset only for right-aligned review-capable titles with body content, non-volume chapters and non-SINGLE image style, and carries inset/padding/applied metadata through measured lines into assembled TextLines.
- Review columns are now suppressed for non-right-aligned title lines. Corrected review-column placement to use the pinned 1.dp page-edge inset rather than reader right padding. Added resolver, title-producer, assembly-retention, left-title gating and exact edge-position regression sources.
- Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original-app/data action; UI unchanged.

### 第二类专属编号 195｜全局登记 1738

**原始标题：** Preserve line-local paint metrics and paragraph boundaries for highlight layout (SOURCE + REGRESSION SOURCE ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `9cf7dc76bee94f7d64365872931a08249a69da31`。
- Added an immutable per-line TextPaint snapshot (font metrics, typeface, size/scale/skew, letter spacing, density, color/flags and supported font/word-spacing settings) with private-paint reconstruction. Ordinary paragraph and HTML StaticLayout producers capture it once per layout; the page assembler preserves it on the owned TextLine.
- Propagated the pinned paragraph-end boundary through measured lines and retained HTML line identity. Ordinary paragraph producers mark only the final measured line as paragraph end; HTML producers mark StaticLayout paragraph-ending segments. Text columns now retain the upstream paragraph-indent role emitted by LineColumnLayout, rather than losing the kind in the callback.
- Added an assembler regression for paint snapshot, HTML/paragraph-end flags and indent-column retention. This is a prerequisite contract only: HighlightSpacing calculation/drawing is not yet ported or connected to a live page renderer. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original-app/data action; WebView UI unchanged.
- Remaining pagination closure: image-placeholder highlight drawing/spacing parity (image columns are not text MetricAffectingSpan targets), full body-image and ZhLayout/title-image metric/padding parity, custom CSS and remaining HTML span/font-provider parity, double-page/remaining animations, API 28/35 rendering, and executed focused/end-to-end regressions. Metric reflow around images is supported only for adjacent text ranges that do not touch image placeholders.

### 第二类专属编号 196｜全局登记 1739

**原始标题：** Exercise paragraph metadata and reconstructed paint in Android layout regressions (ANDROID REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ae7682b35f543c4f7a389b8227bd00dfb24267a3`。
- Extended the Android paragraph-producer regressions to assert that only the final wrapped line carries the paragraph-end flag, indent columns retain the upstream indent role, and every emitted text line captures paint metrics.
- Added a TextPaint round-trip regression for size, scale, skew, letter spacing, density, color, typeface and font ascent/descent, using a reconstructed private paint from the immutable snapshot.
- Test source updated; NOT EXECUTED. This validates the producer contract only and does not close native HighlightSpacing drawing or live reader publication. No CI/workflow/build/APK/server/original-app/data action.

### 第二类专属编号 197｜全局登记 1740

**原始标题：** Migrate pinned highlight geometry primitives and upstream regression fixtures (SOURCE + TEST ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `4e57358c969b7b530fd6dc914a30e425ba62eae9`。
- Ported the pinned pure `HighlightGeometry` contract unchanged: pill clearance/radius, fill bands, strike/glyph positions, underline render bounds and wave point generation.
- Added the pinned geometry regression fixture covering pill clipping/clearance, glyph metrics, wave bounds, underline extents and fill-band clamping. This closes the geometry utility dependency only; it does not claim HighlightSpacing calculation or Canvas drawing is wired into the independent page renderer.
- Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original-app/data action.

### 第二类专属编号 198｜全局登记 1741

**原始标题：** Trace independent pagination into the active reader and identify the renderer boundary (CALL-CHAIN AUDIT; MIGRATION STILL OPEN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `cedee715405c79eadd067bce7bf30092954aef0a`。
- Re-read the required project instructions, quick-start, completion status, third-category index and CI summary. Compared the pinned `HighlightSpacing` / `HighlightDraw` sources with the current independent column/line model.
- Production call-site search confirms the independent `LegadoPageChapterTitleLayoutProducer`, `LegadoPageChapterBodyLayoutProducer`, `LegadoPageTextLayoutAssembler` and `LegadoPageLayoutInputResolver` currently have no live reader invocation. Their references are declarations and regression sources, not the active reader flow.
- Traced `SourceChapterActivity`: `renderReaderDocument()` feeds `ReaderCssDocument.build()` into `WebView.loadDataWithBaseURL()`; optional paragraph mode uses `ReaderParagraphAdapter` / `RecyclerView`. `readAloudSnapshot()` omits `pageOffsetTable`, leaving its default null. No production assignment currently publishes an independently measured page table.
- Pinned `HighlightSpacing` is coupled to the old `TextChapter`, `TextLine`, `BaseColumn` / `TextBaseColumn` / `TextHtmlColumn`, `ChapterProvider`, `ReadBookConfig`, `PaintPool`, `HighlightDraw` and native page renderer. Those old page entities/renderer are absent from the current tree; the independent model has different typed columns and no Canvas text renderer. Copying the old file unchanged would not compile or satisfy request-scoped isolation.
- **Safety decision:** do not attach native measured page offsets to the WebView/RecyclerView reader. Those are different layout coordinate systems; doing so would misreport page numbers and speech jumps. Do not claim highlight geometry is complete from the geometry helper alone.
- No production source changed in this record. No CI, workflow, build/APK, server, original APK or original data action. All pagination closure groups remain open where not explicitly completed by records 1736–1740.
- Required next implementation boundary: provide a real request-fenced page-rendering host that consumes the independent chapter model while preserving the existing reader appearance/behavior; then connect measured layout, HighlightSpacing/HighlightDraw, cancellation/publication and page-offset consumers to that same renderer. Until that host exists, native page-offset publication and end-to-end page validation must remain disabled.

### 第二类专属编号 199｜全局登记 1742

**原始标题：** Match SINGLE-image page ownership to pinned setTypeImage (SOURCE + REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `af293d9d8bf32e438486953f607eae6b17b9d0d1`。
- Rechecked the pinned `TextChapterLayout.setTypeImage()`: SINGLE image layout calls `prepareNextPageIfNeed()` only when the current page Y (`durY`) is greater than zero. The local producer had regressed to setting `startsNewPage=true` even for a first image at Y=0.
- Corrected the SINGLE branch to start a new page only when `currentTopPx > 0f`, while preserving vertical centering and the existing non-empty-page transition. Updated the first-image regression to require no page break at Y=0; the existing Y=80 case continues to require a page break.
- This repairs the image geometry/page-ownership contract only; the independent page model is still not wired to the active WebView/RecyclerView reader. Regression source NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 200｜全局登记 1743

**原始标题：** Preserve upstream default standalone dispatch for body images (SOURCE + REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b1b5bfc9ed52a998f1c1c328f3aa2c8e4b6d37e3`。
- Compared the pinned body-image branch: when no per-image style is supplied, small images use the inline `text` placeholder, while a larger image with no global style falls through to the ordinary standalone `setTypeImage()` branch. The local resolver instead returned null for the latter, marking an otherwise measurable chapter incomplete.
- Added the explicit `DEFAULT` standalone dispatch sentinel for body images when both per-image and global styles are absent. Added regressions for large-image standalone fallback (including click retention) and the unchanged small-image inline placeholder.
- This closes the missing-style dispatch gap only; missing cached dimensions still fail closed, and no image is downloaded or cached by the resolver. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 201｜全局登记 1744

**原始标题：** Begin the native measured-page reader host (RENDERER ADDED; LIVE ACTIVITY WIRING OPEN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `738850397c7d26b26aa6e286b4ec7b4c20bb5040`。
- Added `LegadoPageReaderView`, a native single-page Canvas host that consumes the immutable measured `LegadoPageTextChapter` directly. It draws captured TextPaint columns, HTML text/rules, measured image columns, review-column fallback and button actions; it owns horizontal page navigation, page-start UTF-16 publication, column hit testing and source-aware Glide image requests with detach cleanup.
- Corrected the prior 1742 regression: pinned SINGLE image behavior must retain `startsNewPage=true` even for the first image. The assembler's empty-page finish is a no-op, while the page-origin reset is necessary to preserve the vertically centered line coordinates. Restored that contract and corrected its first-image regression. Record 1742's opposite claim is superseded.
- Added a source-contract regression for the native view. This is a real renderer component, but it is NOT YET wired into `SourceChapterActivity`: live model/config snapshot creation, request-fenced producer orchestration, UI handoff/fallback, progress/bookmark/read-aloud synchronization and full HTML/review style drawing remain open. No claim of active-reader integration.
- Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 202｜全局登记 1745

**原始标题：** Connect real title/body producers into one request-fenced layout coordinator (SOURCE + CONTRACT REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `63cb94735ed336e39643f4de7e73f59e8b2b1264`。
- Added `LegadoPageReaderLayoutCoordinator`: clones caller paints, creates the pinned chapter-content plan, runs title-image/title-text and body text/HTML/image producers in the same request, attaches request-scoped review columns, assembles measured pages, and exposes a publishability predicate requiring a complete chapter and complete source-mapped page-offset table.
- Cancellation and generation freshness are checked before/after every producer stage; stale requests throw cancellation rather than returning a publishable chapter. Missing body blocks or page-offset maps remain explicit incomplete results.
- This coordinator is not yet invoked by `SourceChapterActivity`; model/config capture and Activity-to-native-view handoff remain the next live integration step. The renderer and coordinator are now real production components, not yet the active screen. Regression sources NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 203｜全局登记 1746

**原始标题：** Wire measured native pages into SourceChapterActivity with WebView fallback (LIVE READER PATH ADDED; NOT VALIDATED)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d3a16dcd5f13e241fc39d5dff76dbb19838c486f`。
- Connected the actual `SourceChapterActivity` chapter result to the real Legado model bridge, request-fenced image/review input resolver, title/body layout coordinator and native Canvas page view. Layout is attempted only when the persisted Book/BookChapter/BookSource identities resolve and the processed body text exactly matches the reader's UTF-16 text; unresolved images, incomplete source maps, stale requests or mismatched read-aloud coordinates retain the existing WebView.
- Native pages are now an alternate live reader surface in the existing reader container. Added chapter-scoped source-aware image click/preview handling, HTML link opening, button/review feedback, page swipe navigation, native page-index persistence/bookmarks, seek/progress mapping and measured page-table publication to read-aloud snapshots. The experimental paragraph-list mode still takes precedence and falls back to WebView.
- Added page-offset lookup by UTF-16 position and a live Activity source-contract regression. The renderer still does not yet reproduce the full pinned HighlightSpacing/HighlightDraw style system, all HTML span decorations, font-provider behavior, double-page layout, or every page-turn animation. Native display must remain fail-closed to WebView when required inputs are absent.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 204｜全局登记 1747

**原始标题：** Tighten native reader page lifecycle and coordinate handoff (SOURCE + REGRESSION ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `bc143f682fd66b48f32d5742eb1509a425fd0bc2`。
- Corrected the live body-text join to use the same single UTF-16 newline separator as the pinned chapter-content plan; without this, multi-block chapter lengths could not match and the page map would fail closed.
- Native image requests are now limited to the visible page, cancelled/fenced on page changes and view detachment, and re-requested on attachment. Corrected image Canvas coordinates so view padding is applied once, not twice.
- Added user-page-navigation detachment from speech follow; manual page changes now persist their source UTF-16 start to the retained read-aloud session. Native bookmarks store page index separately from the legacy WebView pixel bookmark to avoid cross-mode coordinate corruption. Coordinator input length now validates only against the actual requested body blocks.
- Added focused page-offset lookup regression source. Remaining parity gaps are still open: complete highlight drawing, HTML style fidelity, font-provider parity, double-page and animation, and fully executed validation. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 205｜全局登记 1748

**原始标题：** Enforce one-to-one page-table publication and normalize image request URLs (SOURCE REVIEW UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c2d49d4cb299e0f734ec7c9b0d0c2dcd5c369172`。
- Tightened native layout publishability: the measured page-offset table must contain exactly one source-coordinate page start per rendered page, in addition to matching chapter length and completion. This prevents page-index consumers from indexing a deduplicated/incomplete source map as though it were one-to-one with the renderer.
- The native page image loader now strips the pinned AnalyzeUrl comma/JSON option suffix before passing the URL to Glide, while retaining the original expression for option/click semantics. A new layout request clears the prior chapter's image targets and page snapshot before measurement.
- The Activity continues to fall back to WebView whenever layout/model/image/page-map requirements fail. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 206｜全局登记 1749

**原始标题：** Connect source-to-layout offsets to native read-aloud highlighting (SOURCE PATH ADDED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0d4150104cff9da2d2ce2b096792b9e8f9e3efc4`。
- Extended the assembled chapter result to retain its verified source/layout map. The native page view now maps the read-aloud UTF-16 source position through that map and the measured title prefix into the exact typed text/HTML/image column, draws a transient active-column background, and follows the corresponding measured page without feeding a layout offset back into the source-coordinate progress store.
- Connected the native Activity's speech-follow and clear-highlight paths to the new source-to-layout bridge. The page table remains publishable only when page starts and rendered page count are one-to-one.
- This is the transient read-aloud highlight path, not the full pinned HighlightSpacing/HighlightDraw style system or persistent/manual highlight decoration. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 207｜全局登记 1750

**原始标题：** Preserve full-height reader layout across native and paragraph mode handoff (SOURCE + CONTRACT UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d6b254cfcdb561f10660ed66a5f2c1a19bb5782c`。
- Corrected the new layered reader container's visibility arbitration: when the experimental paragraph list is active, the entire native/WebView content frame is hidden so the list retains the full reading viewport; returning restores the frame and chooses the complete native page host or the WebView fallback.
- Manual native page swipes now detach speech follow and clear the transient speech highlight. Stop/clear events also clear hidden native highlights while paragraph mode is active, preventing stale highlighting when switching back.
- Extended the existing Activity contract regression for the full-height container handoff. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 208｜全局登记 1751

**原始标题：** Rebuild native pages after reader-style changes and preserve title-image click scripts (SOURCE UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `73cb7fc4ff346003a10953a57ba48b282e78a051`。
- Style/font/spacing/theme document rebuilds now invalidate and clear the previous measured page result before rendering. If the user was in paragraph-list mode, leaving it schedules a fresh native layout rather than reusing pages measured with stale settings; WebView remains visible until the new result is complete.
- Title images and other page images without a matching body anchor now still retain their original AnalyzeUrl expression and click script through a chapter-scoped synthetic anchor. Image preview uses the stripped URL, while the source runtime receives the original expression.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 209｜全局登记 1752

**原始标题：** Match native title/body paint defaults to the active Legado reader config (SOURCE UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `8c0345580077d1b166d2ece74102a529d2c94d55`。
- Native paint capture now follows the configured body font family/weight and letter spacing; title size uses the configured titleSize with the pinned zero-means-body-size fallback, title color uses the explicit title color when present, title font follows the resolved title font, and title weight preserves the `-1` follow-body behavior. Title line spacing uses the configured tenths value.
- This improves the scalar paint snapshot but does not yet port ChapterProvider's font-file resolution, full Paint state, or every reader paint option. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 210｜全局登记 1753

**原始标题：** Keep custom CSS and highlighted HTML on the compatible WebView path (SOURCE + FALLBACK POLICY UPDATED)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b845add59ff0cf2e7a7ee4b3557264c555f28b20`。
- Exposed a read-only active-CSS check and made native pagination fail closed to the existing WebView whenever an enabled custom CSS profile or non-empty rendered highlight markup is active. This prevents the new Canvas host from silently discarding user CSS/manual highlight styling it does not yet reproduce.
- Native paragraph indentation now avoids applying a second indent when the processed chapter content already carries the pinned indentation.
- Native rendering remains an incremental path: unsupported CSS/highlight chapters continue using the existing WebView. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 211｜全局登记 1754

**原始标题：** Allow native pagination when highlight markup has no active matches (SOURCE + REGRESSION UPDATED)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fd1daa399ca8b37c6a8948de9105238105ac8c2c`。
- The chapter loader always builds paragraph HTML, even when no highlight rule matched. The previous fallback gate treated any non-empty paragraph markup as styled highlights and therefore prevented native pagination from activating. Added an explicit `hasHighlights` bit to the markup result and now retain WebView only when there are actual matched highlight ranges.
- Custom CSS remains a WebView fallback; actual highlight matches remain a WebView fallback until native persistent highlight drawing is implemented.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 212｜全局登记 1755

**原始标题：** Add reader tap-zone navigation and restrict native links to HTTP(S) (SOURCE UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `11b36cfc3ff9d195f2a88b950cf6db01e43da74b`。
- Native reader now supports left/right edge tap page turns, center tap to open the reader tools, and keeps image/link/button/review hit testing ahead of the page zones. User-initiated page turns detach read-aloud follow.
- HTML link activation is restricted to HTTP/HTTPS; non-web schemes are blocked rather than passed to Android intent resolution.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 213｜全局登记 1756

**原始标题：** Persist native page progress through the same periodic lifecycle hook (SOURCE UPDATED)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `030359bb7370ad0a54e55184295e3b971b53c099`。
- The periodic progress persistence hook now routes to the native page-index key when the Canvas reader is active and to paragraph viewport persistence in paragraph mode, avoiding accidental writes of the hidden WebView's stale scrollY over the active reader position.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 214｜全局登记 1757

**原始标题：** Keep the Canvas column renderer exhaustive for future typed column variants (SOURCE REVIEW UPDATED)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5a45cc53af1276729d4d17a40cd977189cd07d27`。
- Added an explicit no-op fallback for unrecognized measured column types so future typed column additions cannot make the native Canvas renderer fail Kotlin exhaustiveness checks or accidentally draw with an unrelated branch.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 215｜全局登记 1758

**原始标题：** Align live-reader contract test with source-to-layout speech mapping (TEST SOURCE UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `6d9e8effe7e95dd5dbd7ba39c0258230f70aaf4d`。
- Updated the Activity contract test to assert the actual retained source-layout map and native view speech-position handoff, rather than an obsolete direct page-index call that was replaced by the source-to-layout highlight bridge.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 216｜全局登记 1759

**原始标题：** Keep coordinator contract regression aligned with stricter page-table validation (TEST SOURCE UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `8641f1369d4f0204d873a616273a3d56a6c38e6b`。
- Updated the coordinator source-contract regression after publishability was strengthened to require a complete page table with one-to-one page-start/rendered-page cardinality. The test now checks both conditions instead of the superseded simple completion predicate.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 217｜全局登记 1760

**原始标题：** Render supported persistent Legado highlights in the native Canvas reader (SOURCE + REGRESSION SOURCES ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0443c22cca64aae2b93600c6ac490e630f40fa7b`。
- Extended the shared highlight markup snapshot to retain exact matcher-produced UTF-16 ranges. The native Activity maps title/body matches through the assembled chapter source/layout map before publishing the immutable page model.
- Added Canvas rendering for compatible highlight fills, text color/weight/italic/shadow, underline, strike, box and emphasis. Continuous fill/decor runs are grouped across adjacent measured columns; paragraph-indent columns remain excluded.
- Styles that change measured text metrics, reserve horizontal padding, or require custom font loading still use WebView fallback; custom CSS remains WebView-only. Added matcher-offset, source/layout mapping, unsupported-style gating and Activity/renderer contract regressions.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action. Remaining: full HighlightSpacing metrics/padding, custom font-provider parity, complete HTML span styles, double-page layout, remaining page animations and authorized end-to-end validation.

### 第二类专属编号 218｜全局登记 1761

**原始标题：** Fail closed on pill-cap and mixed HTML text-metric highlight geometry (SOURCE + REGRESSION SOURCES UPDATED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1f2dcc215e06334852832af331819304e609be96`。
- Source comparison against pinned `TextLine.drawHighlightFills()` found that PILL fills need measured ink clearance, horizontal cap padding, and independently resolved left/right radii. The native renderer does not yet carry those geometry inputs, so PILL fill matches now remain on WebView rather than rendering an inaccurate capsule.
- Fill runs now split when measured text size or HTML base metrics differ; underline/strike/box runs also split across incompatible text/HTML metrics. This prevents one HTML span's font metrics from being reused for adjacent differently-sized spans.
- Added PILL fallback and metric-run contract regressions. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action. Remaining: full HighlightSpacing/pill-cap geometry, text-metric and horizontal-padding support, custom font-provider parity, complete HTML span styling, double-page layout, remaining page animations and authorized end-to-end validation.

### 第二类专属编号 219｜全局登记 1762

**原始标题：** Make native highlight support gate independently reject unsupported PILL geometry (SOURCE + EXISTING REGRESSION ALIGNED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3195ffbb420eed1ba845b5da1f9d557e410b057f`。
- Call-chain review found that Activity's markup gate rejected PILL fills, and the existing renderer contract test also required `LegadoPageHighlightRenderer.supports()` to reject them, but the renderer-level predicate omitted the PILL condition. Added the same fail-closed geometry condition to the renderer predicate so direct callers cannot bypass the WebView fallback policy.
- Existing PILL regression assertion now matches the implementation. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action. Full HighlightSpacing geometry, metric/padding layout support, custom font-provider parity, complete HTML span styling, double-page layout and remaining page animations remain open.

### 第二类专属编号 220｜全局登记 1763

**原始标题：** Route unsupported highlight geometry to WebView before native chapter measurement (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7035e90aa291903dda78cbabcbb52489a37a567a`。
- The live Activity previously built the complete native chapter before checking whether the mapped highlight ranges were supported. Metric-changing, horizontal-padding, custom-font and PILL styles therefore paid the full native layout cost only to fall back to WebView afterward. Added an early check against the already captured matcher snapshot before resolving native layout inputs or measuring the chapter; the later renderer support check remains as defense in depth.
- Added an Activity contract regression asserting the fallback gate precedes the native layout coordinator. This does not claim HighlightSpacing support: exact second-pass reflow remains open. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 221｜全局登记 1764

**原始标题：** Freeze native reader layout request inputs at submission time (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `eed3abe6c939778b279396e857e2a53c43aea078`。
- The coordinator executes on `Dispatchers.Default`, but its Request previously retained the caller's List and mutable TextPaint references until the coroutine copied them. A caller/config update between submission and worker execution could therefore change the chapter text or measured font metrics under an unchanged request fence. Request now copies the body blocks into an unmodifiable snapshot and privately snapshots both paints at construction; paint access returns fresh copies. The layout worker continues using isolated paints.
- Added a source contract regression for the immutable list and paint snapshots. Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action. Exact HighlightSpacing second-pass reflow remains open.

### 第二类专属编号 222｜全局登记 1765

**原始标题：** Preserve common HTML inline style spans in native measured columns (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `755cdbc4bfa0dac5242a94b6f9d3c7825ae0531e`。
- The native HTML producer already measured Spanned text and retained font size, foreground color and links, but dropped standard bold/italic, underline, strike-through and background-color spans when converting each UTF-16 character into a typed HTML column. Added immutable style metadata to `LegadoPageHtmlColumn`, extracted the exact Android spans from the parsed Spanned ranges, and applied those styles during Canvas drawing without changing the StaticLayout-measured positions.
- Added an Android regression covering all five inline style forms. Tests NOT EXECUTED; compilation and device rendering remain unverified. This closes only these common inline spans, not the complete HTML span contract (font family/typeface, superscript/subscript, relative baseline, margins/padding and other custom spans remain open). No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 223｜全局登记 1766

**原始标题：** Preserve superscript and subscript baseline shifts in native HTML columns (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `12d4f58ccf50add8331d585e78d964477ec8c925`。
- The measured HTML producer already retained font size, color, links and common inline decorations, but dropped Android's `SuperscriptSpan`/`SubscriptSpan` baseline displacement when converting Spanned characters to typed Canvas columns. It now captures the actual span-adjusted TextPaint baselineShift, stores it as immutable column metadata, and applies it consistently to glyphs, background fills and inline underline/strike geometry. StaticLayout remains the source of line wrapping and vertical metrics.
- Extended the HTML Android regression with `<sup>` and `<sub>` cases asserting opposite baseline-shift directions. Tests NOT EXECUTED; compilation and device rendering remain unverified. This closes only superscript/subscript baseline drawing, not all HTML typography (font-family resolution, custom spans, and spacing/reflow remain open). No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 224｜全局登记 1767

**原始标题：** Preserve HTML MetricAffectingSpan typeface in native columns (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b77b49d67928e1aab07fa16db4bf0b328321f9bf`。
- Continued tracing the native HTML conversion: StaticLayout measured Android MetricAffectingSpan runs, but Canvas columns previously retained only size/color/bold/italic and baseline shift. This caused HTML `<font face>`/TypefaceSpan runs to be measured with one family and drawn with the base reader family. The producer now applies the actual MetricAffectingSpan draw-state updates to a private TextPaint snapshot, stores a differing resolved Typeface on the immutable HTML column, and the Canvas renderer uses it for that run. Superscript/subscript baseline shift now comes from the same complete span pass, avoiding a separate incomplete span dispatch.
- Added a `<font face='monospace'>` regression asserting that the resolved run typeface is retained. Android tests NOT EXECUTED; API 28/35 rendering and compilation remain unverified. This covers standard typeface spans, not custom font-provider loading, full CSS font fallback, or the HighlightSpacing second-pass reflow. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 225｜全局登记 1768

**原始标题：** Keep native highlight decorations aligned with HTML font metrics (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c11eb4ba2e4fd75380828a6f591383923a88b5fa`。
- Follow-up call-chain review after 1767 found a real downstream omission: the HTML glyph renderer applied the retained Typeface and superscript/subscript baseline shift, but the persistent-highlight decoration renderer still measured/drew underline, strike and box runs with the base line paint. It also merged adjacent HTML columns with incompatible font metrics into one decoration run. Decoration drawing now uses the HTML run's Typeface/bold/italic state and shifted baseline; adjacent runs split when text size, typeface, bold/italic or baseline shift differ, and HTML/plain runs cannot be merged as if they shared metrics.
- Extended the native reader contract regression to guard the exact decoration paint and run-splitting path. Test NOT EXECUTED; compilation and visual verification remain unverified. This closes decoration parity for retained standard HTML run metrics only; full HighlightSpacing second-pass reflow, horizontal padding/PILL geometry and custom font-provider parity remain open. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 226｜全局登记 1769

**原始标题：** Route compatible custom-font highlights through the pinned native font provider (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c869835c749213828fa7924d3ff8b3e504cd8d2a`。
- Call-chain review found both the early Activity markup gate and renderer support predicate rejected every non-empty `resolvedFontPath`, despite the pinned `HighlightDraw.obtainTextPaint()` path resolving `ChapterProvider.getHighlightTypeface()` and preserving the original text advance when the font does not change layout metrics. Compatible custom-font persistent highlights therefore never reached the native path. The gates now allow non-metric custom-font styles; decoration runs use the same pinned styled-paint helper for font metrics and split when font path/bold/italic differs.
- Added markup and native-renderer contract regressions for custom-font compatibility and decoration paint reuse. Tests NOT EXECUTED; compilation and visual/API 28/35 verification remain unverified. This closes only compatible persistent-highlight fontPath rendering; HighlightSpacing reflow, PILL/horizontal-padding geometry, metric-changing styles, custom CSS and remaining HTML custom-font behavior remain open. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 227｜全局登记 1770

**原始标题：** Preserve complete MetricAffectingSpan paint state in native HTML columns (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `41c58981de8ed639f4ab224fcb9cddd52d1ff8d8`。
- The native HTML producer previously retained only text size, typeface and baseline shift from MetricAffectingSpan, while StaticLayout measured the complete styled paint. Canvas therefore lost textScaleX, textSkewX, letterSpacing, fake-bold, font-feature and font-variation state for custom/extended metric spans. The producer now applies each run's MetricAffectingSpan set once to a private TextPaint snapshot, stores all shaping/draw properties on the immutable HTML column, and the Canvas glyph/highlight-decoration paths consume and compare those exact values. The follow-up source audit also found the renderer's sameBaseTextMetrics call had no definition; added the metric-aware implementation rather than leaving a latent compile failure.
- Added an Android regression that injects a custom MetricAffectingSpan and asserts the complete paint state survives into measured columns, plus reader contract guards. Tests NOT EXECUTED; compilation and API 28/35 visual verification remain unverified. This does not close HighlightSpacing second-pass reflow, PILL/horizontal-padding geometry, metric-changing persistent highlights, custom CSS, unsupported HTML spans, double-page layout or page animations. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 228｜全局登记 1771

**原始标题：** Fail closed for HTML paragraph spans not drawn by the native Canvas host (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b1abd7ebfa226b5b726efc462d8bd754e7fb3e21`。
- Call-chain audit found StaticLayout honored HTML BulletSpan/QuoteSpan and other paragraph drawing spans, but the native column model retained only glyph columns; publishing those chapters silently omitted bullets, quote stripes and line backgrounds. The HTML producer now rejects unsupported non-standard LeadingMarginSpan, LineBackgroundSpan and unknown ReplacementSpan before creating a publishable native layout. Standard leading-margin geometry remains measured by StaticLayout; known image/button/horizontal-rule replacement spans retain their dedicated producers. The live coordinator therefore keeps these unsupported chapters on the established WebView fallback.
- Added Android regressions for unordered-list and blockquote HTML. Tests NOT EXECUTED; compilation and API 28/35 rendering remain unverified. This is a correctness guard, not a claim that native list/quote drawing is implemented. HighlightSpacing second-pass reflow, PILL/horizontal-padding geometry, metric-changing highlight styles, custom CSS, remaining HTML span drawing, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 229｜全局登记 1772

**原始标题：** Render HTML BulletSpan and QuoteSpan through immutable page-line decorations (SOURCE + ANDROID/UNIT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d5e74772d18a447106142a23fbf5448aca028287`。
- Replaced the temporary 1771 fallback for standard HTML list/blockquote spans with actual measured decorations: the HTML producer derives bullet center/radius and quote stripe bounds from StaticLayout line geometry and pinned Android span metrics; immutable decorations travel through measured-line input, page-local assembly and the live Canvas reader. Unknown LeadingMarginSpan, LineBackgroundSpan and ReplacementSpan types still fail closed, so unsupported decorations cannot silently vanish.
- Added Android list/blockquote production regressions, page-local coordinate assembly regression and reader draw-contract assertions. Tests NOT EXECUTED; compilation and visual/API 28/35 verification remain unverified. HighlightSpacing second-pass reflow, PILL/horizontal-padding geometry, metric-changing highlight styles, custom CSS, other unsupported HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 230｜全局登记 1773

**原始标题：** Translate native highlight geometry from line-local to page-local coordinates (SOURCE + ANDROID PIXEL REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a6bb08d525da04c0e3595df7ddeac1d390b46f21`。
- A renderer coordinate audit found `HighlightGeometry.fillBand`, `drawEmphasis` and `drawRun` consume line-local Y coordinates, while the Canvas host draws directly in page-local coordinates. The old code therefore placed fill bands, emphasis marks and box bounds at the wrong vertical position on every non-first line. Fill bands now compute against baseline minus line top and add the page offset; emphasis and underline/strike/box drawing translate the Canvas to the measured line origin and use local baseline/height.
- Added Android pixel regressions for fill, box and emphasis placement on a line starting below page origin. Tests NOT EXECUTED; compilation and visual/API 28/35 verification remain unverified. HighlightSpacing second-pass reflow, PILL/horizontal-padding geometry, metric-changing highlight styles, custom CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 231｜全局登记 1774

**原始标题：** Port upstream rounded PILL fill caps into the native highlight renderer (SOURCE + ANDROID/UNIT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a64181e19d85ace497ce43d2484844df5af3abaa`。
- Ported the pinned `TextLine.drawHighlightFills` capsule geometry: derive padding from the measured fill band, compute left/right ink-aware cap radii with `HighlightGeometry.pillRadiusX`, clip caps against adjacent non-text columns, and draw in page-local coordinates. Both the early markup gate and renderer support gate now allow PILL styles without explicit horizontal padding or metric-changing spans.
- Added native compatibility and Android pixel regressions for rounded caps. Tests NOT EXECUTED; compilation and visual/API 28/35 verification remain unverified. The full HighlightSpacing second pass, explicit horizontal padding, metric-changing highlight styles, custom CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 232｜全局登记 1775

**原始标题：** Fail closed for HTML CSS that the native parser cannot reproduce (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c4979e5d8d932dd686c90cf8dd0a04344e2b7e7d`。
- The native HTML path uses Android Spanned/StaticLayout but does not implement arbitrary inline CSS, embedded stylesheets or class/id selector resolution. It previously could publish a native page after silently dropping these CSS declarations. The producer now detects style blocks, linked stylesheets and class/id/style attributes before measurement and returns a non-publishable result so the live reader retains the WebView rendering for that chapter.
- Added Android regressions for inline style, class selector and linked stylesheet cases. Tests NOT EXECUTED; compilation and API 28/35 visual verification remain unverified. This is a fail-closed correctness guard, not native CSS support. HighlightSpacing second-pass reflow, explicit horizontal padding, metric-changing highlights, full CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 233｜全局登记 1776

**原始标题：** Apply HTML superscript/subscript baseline shift to native highlight fill geometry (SOURCE + ANDROID PIXEL REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `8e797276e44d8618e2806ddccfe7b208b7899b66`。
- Follow-up rendering audit found HTML columns already moved glyphs and underline/box decorations by `baselineShiftPx`, but fill bands still used the unshifted line baseline. Superscript/subscript highlights therefore painted at the wrong vertical position. Fill-band measurement now includes the first run column's captured baseline shift, which also feeds PILL ink/cap clearance.
- Added an Android pixel regression for a superscript-like HTML column using BASELINE fill. Test NOT EXECUTED; compilation and API 28/35 visual verification remain unverified. Full HighlightSpacing second-pass reflow, explicit horizontal padding, metric-changing highlight styles, custom CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 234｜全局登记 1777

**原始标题：** Preserve LocaleSpan/TextPaint textLocales through native HTML measurement and drawing (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `937404e6690eb9a20843c6adf019c8a8300122f4`。
- HTML MetricAffectingSpan capture previously omitted TextPaint.textLocales. LocaleSpan could therefore measure with one language shaping context and be drawn with the device default locale. The immutable HTML column now retains LocaleList, and both the Canvas reader and highlight ink-measurement path restore it; run grouping also treats locale changes as distinct metrics.
- Extended the custom MetricAffectingSpan Android regression to set/assert a non-default locale and added reader contract assertions. Tests NOT EXECUTED; compilation and API 28/35 verification remain unverified. HighlightSpacing second-pass reflow, explicit horizontal padding, metric-changing highlight styles, custom CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 235｜全局登记 1778

**原始标题：** Fence MetricAffectingSpan measure/draw divergence and correct locale run grouping (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ba01705959d72e67518e401d50fe84c953faabad`。
- Final source review found two issues: the native HTML producer captured only MetricAffectingSpan draw state without checking that StaticLayout's measure state matched it, and LocaleList was duplicated in one run comparator but omitted from decoration-run grouping. The producer now captures measure and draw TextPaint independently and fails closed to WebView when any retained metric/shaping property differs; locale is compared exactly once in both run-grouping paths. The superscript fill regression fixture was also corrected to avoid overlapping duplicate columns.
- Added an Android regression for deliberately divergent measure/draw spans and strengthened reader contract assertions. Tests NOT EXECUTED; compilation and API 28/35 verification remain unverified. HighlightSpacing second-pass reflow, explicit horizontal padding, metric-changing highlight styles, custom CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 236｜全局登记 1779

**原始标题：** Add request-fenced second-pass measurement for native metric highlights (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `744608af284506a14bc3c2d9f65f0b3e199c1249`。
- SourceBookActivity snapshots original UTF-16 highlight ranges and title-source length into the request, and fences publication against source/book identity, body snapshot, title/highlight-markup identity or range changes, and viewport size/padding changes. The coordinator performs the first body/source-map pass, maps ranges into layout coordinates, then re-runs supported body paragraphs with pinned MetricAffectingSpan paint state and run-level advances before final chapter assembly. It verifies the second source map maps every matcher range identically; final pages, source map and read-aloud offsets come from the second pass.
- The measured path supports body font-size, highlight letter-spacing and custom-font metric styles on plain StaticLayout text. Run widths preserve pinned API 35 half-letter-spacing edge compensation and review-marker width semantics; paragraph-indent columns remain excluded. Metric + PILL and explicit horizontal-padding combinations, title metrics, ZhLayout, HTML, images and [newpage] remain on WebView. Existing PILL-only caps and page-coordinate drawing are preserved.
- Added Android wrapping/line-height, letter-spacing, indent, final page-boundary and read-aloud-offset regressions plus contract/gate tests. NOT EXECUTED; compilation and API 28/35 rendering remain unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 237｜全局登记 1780

**原始标题：** Add request-fenced metric-highlight measurement for plain chapter titles (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `15802eda2d186c36ffef0e7df17bc8cb12b778a2`。
- Closed the title-side gap left by 1779: title orchestration and paragraph production now accept immutable highlight ranges. The coordinator performs an initial title pass, then remeasures supported title metric ranges with the pinned MetricAffectingSpan path before body measurement; body metric ranges retain their separate source-map-checked second pass.
- Support is bounded to plain StaticLayout titles whose displayed UTF-16 text exactly matches the captured title source, with no title image, ZhLayout, vertical-centering special mode, horizontal padding, PILL geometry, or range crossing the title/body separator. Unsupported cases remain on WebView. Title vertical extent now comes from measured line bounds.
- Added Android title-width/line-height and coordinator contract regressions. NOT EXECUTED; compilation and API 28/35 rendering remain unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 238｜全局登记 1781

**原始标题：** Fence title metric remeasurement against chapter-offset drift (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `00d085ffbd2953af334cc8c939192fb6aab475bf`。
- Tightened record 1780: the unstyled and metric-styled title passes must retain exactly the same UTF-16 title layout length before the styled result can feed body measurement. A changed anchor length now rejects publication rather than allowing body/page/read-aloud offsets to drift.
- Corrected the concise CI summary to state the supported plain-title second pass explicitly. Added a coordinator contract assertion for the offset fence. NOT EXECUTED; no CI/workflow/build/APK/server action.

### 第二类专属编号 239｜全局登记 1782

**原始标题：** Enable metric-changing highlights with PILL geometry on the measured native path (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`；基于 main `c0c90d82d3e0aadb9976d21930787f2f127b4be1`。
- Removed the blanket metric+PILL fallback from the early markup gate, native renderer support predicate and coordinator. Metric spans already trigger the request-fenced StaticLayout remeasurement; PILL fill geometry is derived from the resulting measured font size/ink band and does not itself change text advances. The coordinator still rejects explicit horizontal padding, title/body boundary-crossing ranges, and unsupported HTML/image/ZhLayout metric cases.
- Updated unit expectations for combined/overlapping/separate metric and PILL rules, and added a renderer support regression. Tests NOT EXECUTED; compilation and API 28/35 pixel verification remain unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 240｜全局登记 1783

**原始标题：** Align metric/PILL compatibility regression expectations with the measured path (TEST SOURCE CORRECTED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`；基于 main `8c4d146cd4ddab378b778df79a4a35e2546ec9dc`。
- Corrected the focused markup regression to assert native compatibility for a single combined metric+PILL rule, overlapping metric/PILL rules, and separate metric and PILL ranges. The renderer support regression added in 1782 remains in place.
- Source assertions are present; tests NOT EXECUTED and API 28/35 pixel output remains unverified. No CI/workflow/build/APK/server action.

### 第二类专属编号 241｜全局登记 1784

**原始标题：** Measure reserved highlight padding in the live StaticLayout reader path (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `e99d1283dd0d24f7c174c021839451fe24b6ea02`。
- Native markup/renderer no longer blanket-reject horizontal-padding highlights. For `reserveTextSpace=true`, the coordinator includes padding ranges in the request-fenced second measurement, and the paragraph producer applies per-codepoint ReplacementSpan advances only at the highlighted run's outer glyphs. The spans preserve measured font metrics, remain breakable between code points, and the immutable Canvas columns retain the leading glyph draw offset. For `reserveTextSpace=false`, layout advances remain unchanged; fill/decoration geometry derives ink-aware requested padding from measured columns. Unsupported HTML/image/ZhLayout/title-image cases remain on WebView.
- Added Android regressions for reserved-space wrapping/origin, overlay-only no-reflow, ink-edge fill bounds, markup gate and coordinator contract. Tests NOT EXECUTED; no Gradle, API 28/35, CI, workflow, APK or server action.

### 第二类专属编号 242｜全局登记 1785

**原始标题：** Keep per-range padding geometry split and strengthen reflow regression (SOURCE REVIEW CORRECTED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`；基于 main `cd0b96e7baf80b75ec85ee0e875b4285e8577b6b`。
- Follow-up review keeps underline/strike/box runs split when adjacent highlight ranges request different horizontal padding, so each ink-edge calculation uses its own geometry. Tightened the reserved-padding paragraph regression to require an actual additional StaticLayout line at the chosen narrow width.
- Regression sources only; NOT EXECUTED. No CI/workflow/build/APK/server action.

### 第二类专属编号 243｜全局登记 1786

**原始标题：** Keep native highlight gate getter valid after coordinator-owned fallback (SOURCE CORRECTED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `dc8201a2382c968bcb44b00dad2046b40fdeabe2`。
- Final source review corrected the compatibility property to an expression-bodied getter. Native eligibility is no longer prematurely rejected by the markup adapter; the request-fenced coordinator remains responsible for rejecting unsupported title/body/HTML/image/ZhLayout measured combinations and retaining WebView fallback.
- Source corrected; tests NOT EXECUTED. No CI/workflow/build/APK/server action.

### 第二类专属编号 244｜全局登记 1787

**原始标题：** Wire PILL and horizontal-padding paragraph clearance to adjacent image columns (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `157effe221d7aa4914650582804a6b7283298d6f`。
- Added a request-local HighlightSpacing resolver and connected it after the coordinator's final measured body pass. It resolves the mapped chapter highlight ranges against immutable measured columns, computes PILL/horizontal-padding clearance, and reserves residual horizontal space on adjacent image columns without changing chapter text, UTF-16 positions, source/layout mapping, or page-offset inputs.
- Added Android instrumentation regressions for PILL-to-image clearance and unchanged geometry without highlights.
- This closes only the measured adjacent-image clearance slice. Full upstream paragraph-edge/HTML inset parity, HTML/image/ZhLayout/title-image metric and padding parity, custom CSS/remaining HTML spans, double-page layout, remaining page animations, API 28/35 rendering and authorized end-to-end validation remain open. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 245｜全局登记 1788

**原始标题：** Match pinned per-cell highlight ink clearance and measured neighbour advances (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1a73ac5ccf5a29675675e6329d8b82d6c0a071f6`。
- Follow-up source review replaced the initial radius-only estimate with the pinned per-cell ink-bound clearance calculation, including styled HTML paint state, PILL clearance, box minimums and Android 15 letter-spacing edge compensation. Neighbour traversal now uses the smaller of measured column advance and the matching paint-measured text width.
- Added Android instrumentation coverage distinguishing overlay-only padding (no layout/image inset) from reserveTextSpace padding (residual image clearance is applied), alongside the PILL and unchanged-geometry regressions.
- Source and tests are committed; tests NOT EXECUTED and compilation remains unverified. Full HTML paragraph insets/ParagraphEdge consumption and the other open pagination closure groups remain outstanding. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 246｜全局登记 1789

**原始标题：** Fail closed for HTML highlight paragraph-edge spacing until HTML reflow is wired (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `226a04774e0599a1a371a024ed04f5e075b73912`。
- Upstream `TextChapterLayout.setTypeHtml` consumes `HighlightSpacing.paragraphEdges` by applying paragraph leading insets before `StaticLayout`. The current native HTML producer does not yet consume those edges; the post-measurement resolver alone cannot reproduce that reflow. The coordinator now rejects native publication for chapters containing HTML when body PILL/horizontal-padding highlights could require paragraph-edge spacing, retaining the existing WebView path rather than silently dropping the inset.
- Added a source contract regression proving the fallback guard precedes body measurement. This is a correctness guard, not HTML paragraph-edge implementation. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 247｜全局登记 1790

**原始标题：** Feed PILL paragraph-edge clearance into HTML StaticLayout reflow (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fae9421572a87acfa0904cf67bdbdfba79551422`。
- Ported the pinned HTML paragraph-edge step: the first request-fenced body measurement resolves PILL-only paragraph edges, the coordinator re-runs the body with those edges, and the HTML producer applies `LeadingMarginSpan.Standard(leftInset + rightInset)` before `StaticLayout`. The second source/layout map and paragraph-edge geometry must match the first pass before publication. UTF-16 text/source mapping remains unchanged.
- Fixed HTML paragraph identity so each actual newline-terminated paragraph receives its own paragraph number, and carried the next paragraph number into following body blocks. This prevents separate HTML paragraphs from being merged by the shared spacing resolver.
- Explicit horizontal-padding highlights inside HTML remain on WebView because their per-glyph ReplacementSpan advances are not yet ported. CSS, HTML metric highlights, image/ZhLayout/title-image metric parity, double-page/animations and API 28/35 rendering remain open. Added HTML measurement, paragraph identity, coordinator and source-contract regressions. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 248｜全局登记 1791

**原始标题：** Port HTML reserveTextSpace padding through per-codepoint ReplacementSpan measurement (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `88be183be57b35811fe1e422a3db62aff35a0158`。
- Native HTML now consumes mapped highlight ranges for padding-only `reserveTextSpace` rules. It applies breakable per-codepoint ReplacementSpans with copied font metrics, pinned API 35 half-letter-spacing edge compensation and ink-aware run clearance from the first-pass ParagraphEdge; measured Canvas columns exclude the reserved before/after advance so glyph drawing stays on the actual ink position. Paragraph-edge spans are still applied before StaticLayout, and the request-fenced second pass verifies the unchanged UTF-16 source map and edge geometry.
- The coordinator admits HTML only when the body metric ranges are padding-only (no metric-changing style and no ZhLayout); HTML explicit padding no longer falls back. The post-layout resolver avoids double-reserving adjacent images for HTML spans already measured into the layout, while retaining the existing plain-text image-clearance path.
- HTML metric-changing highlight styles, CSS, remaining HTML span/font-provider gaps, image/ZhLayout/title-image metric parity, double-page/animations and API 28/35 rendering remain open. Added HTML glyph-position/source-map, spacing and coordinator contract regressions. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 249｜全局登记 1792

**原始标题：** Reflow native HTML font-size and letter-spacing highlight runs (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0a7b25e016358d6827d257d50694f9a6f86804ae`。
- HTML highlight `fontSize`/`letterSpacing` now use a dedicated `HtmlHighlightMetricsSpan` in the request-fenced second body measurement. The measured Spanned stream drives StaticLayout reflow, while HTML column metadata retains the base HTML paint so the Canvas renderer applies highlight metrics exactly once. Existing HTML MetricAffectingSpan measure/draw parity checks remain in place; reserved padding and PILL paragraph-edge handling compose with the metric span path.
- Coordinator now admits body metric highlights for non-ZhLayout chapters whose blocks are supported native HTML, page-break, or text-without-inline-image blocks. Unsupported CSS, unsupported HTML spans, image-bearing ordinary text blocks, and ZhLayout combinations still fail closed to WebView.
- Added font-size HTML reflow/source-map regression and coordinator contract coverage. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 250｜全局登记 1793

**原始标题：** Admit safe ZhLayout letter-spacing and reserved-padding reflow (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5e93c94a1416c79c8615ef78d06d956199a8af8a`。
- The native paragraph producer now uses its existing per-codepoint width-override and draw-offset path for ZhLayout letter-spacing and reserved horizontal padding. The coordinator admits these safe body metric ranges when block types are native-supported, but keeps ZhLayout font-size highlights on WebView because the current ZhLayout line-height model cannot yet represent variable per-run font metrics. StaticLayout HTML/text font-size highlights remain supported.
- Added ZhLayout letter-spacing wrap, reserved-padding draw-offset and font-size fail-closed regressions plus coordinator contract coverage. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 251｜全局登记 1794

**原始标题：** Admit safe ZhLayout title letter-spacing and reserved-padding reflow (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `62c6818f387c9aca186839277eb9499d22f7eaeb`。
- Chapter-title metric highlights now share the safe ZhLayout subset: letter-spacing and reserved horizontal padding can reflow title lines when there is no title image and vertical-centering mode is off. UTF-16 title-anchor length is still compared between unstyled and measured title passes before body offsets are published. ZhLayout font-size title highlights remain on WebView until variable per-run line-height metrics are implemented.
- Added chapter-title ZhLayout letter-spacing reflow/anchor-length regression and coordinator gate coverage. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 252｜全局登记 1795

**原始标题：** Allow text metric reflow around measured inline/standalone images (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fc76ade9777d46d6c04d5445ccb5a138ca89563e`。
- Removed the coordinator's blanket rejection of metric-highlight chapters containing image-bearing text blocks. The existing body producer already measures each image as one UTF-16 placeholder and continues measuring surrounding text segments; the request-fenced second pass now uses that path when mapped metric ranges stay outside image placeholders.
- Added an explicit overlap guard: any metric/reserved-padding range intersecting an inline, standalone or HTML image column remains on WebView because the image placeholder itself is not a text MetricAffectingSpan target. Source/layout length and image chapter positions are unchanged.
- Replaced the stale “stop before inline image” Android test with a regression proving font-size reflow on both neighbouring text segments while image position and source/layout map remain stable. Added coordinator and reader contract coverage. Tests NOT EXECUTED; compilation unverified. This is not full image metric/padding parity. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 253｜全局登记 1796

**原始标题：** Port pinned per-line font metrics into ZhLayout highlight reflow (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `33bd7c754c628e9db0942ba4cc4e5d7e33069335`。
- Fixed the ZhLayout metric path against the pinned `TextChapterLayout` line-metric algorithm. ZhLayout returns zero for Layout line-top/baseline/bottom APIs, so the previous generic “measured metric run” branch collapsed vertical geometry whenever letter-spacing or reserved-padding width overrides were present. ZhLayout now advances each line using its measured base line height and per-line ascent/descent; font-size runs capture styled-paint font/ink bounds per UTF-16 code point and expand only the lines they touch.
- Removed the coordinator's ZhLayout font-size fallback for supported text/title ranges. The existing title-anchor UTF-16 equality fence, request-fenced second pass, image/title-image/centering restrictions and image-placeholder overlap guard remain in force.
- Added regressions for non-zero ZhLayout line progression under letter-spacing, per-line font-size height changes in body and title, and stable UTF-16 positions/anchors. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 254｜全局登记 1797

**原始标题：** Reflow title text metrics beside inline title-image placeholders (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5275fc2f4c792470ba97105ab7565cb268614798`。
- The coordinator now admits title metric ranges when the pinned title-image resolver confirms the image uses an inline `text`/`TEXT` placeholder; standalone title images remain on WebView for metric-highlight requests. The title orchestrator also passes the pinned global SINGLE-image centering mode into title-text layout so reflow is measured before vertical placement.
- Fixed inline title-image width override indexing to use the UTF-16 text length (the placeholder's actual layout position), not Unicode code-point count. This preserves correct image anchors after supplementary characters such as emoji.
- Added a regression for font-size reflow on title text with an inline image, stable placeholder/source/click metadata and unchanged title layout length; added coordinator contract coverage. Tests NOT EXECUTED; compilation unverified. Standalone title-image metric/padding parity remains open. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 255｜全局登记 1798

**原始标题：** Keep title metric reflow aligned after standalone title-image placeholder (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3a835c715baca32345f841646eb27fc10f5c7c6b`。
- Title metric requests now remain on the measured path when the pinned title-image resolver can produce either an inline placeholder or a standalone image with captured dimensions. Unresolved standalone images still fail closed.
- The title orchestrator shifts title-text-relative highlight ranges by the exact one-unit UTF-16 prefix consumed by a standalone title image; inline images remain appended to title text and receive no shift. This keeps partial ranges attached to the same text glyphs and preserves the title/image chapter anchors.
- Added a regression using an emoji title and a one-code-unit highlight at the first title glyph after a standalone image; it checks image/title positions, measured font-size height and stable total title length. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 256｜全局登记 1799

**原始标题：** Preserve metric-highlight reflow across body image placeholders (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `dc52e81f735ccf8d8436bf38eb61fd2c7f72fb25`。
- Removed the coordinator's chapter-wide WebView fallback when a body metric-highlight range intersects an inline/standalone image placeholder. The pinned model assigns ImageColumn one UTF-16 position, but ImageColumn is not a TextBaseColumn/MetricAffectingSpan target; the native body producer already splits source text around each image and measures the prefix/suffix independently. Keeping the original mapped range therefore applies metrics to neighbouring text while leaving image geometry and its one-unit anchor unchanged.
- Updated the Android body-layout regression to use one font-size range spanning text + image placeholder + following text, asserting both text segments reflow while the image anchor, source/layout length and producer cursor remain stable. Updated coordinator contract coverage for the split-measurement path. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 257｜全局登记 1800

**原始标题：** Scope HTML padding suppression to its measured run (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `4a4cb2f5c2932f7b60adc50d3c8bce38736ee47d`。
- Fixed a mixed-content paragraph spacing leak: an HTML explicit-padding run no longer suppresses residual image clearance for a separate plain-text explicit-padding run elsewhere in the same paragraph. The previous paragraph-wide HTML check incorrectly treated unrelated runs as already measured by HTML ReplacementSpans; the decision is now scoped to the current contiguous run, preserving the existing no-double-reservation behavior for HTML runs.
- Added an Android regression with an HTML run, a separate plain-text run and an adjacent image. Test NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 258｜全局登记 1801

**原始标题：** Use measured HTML advance for adjacent image clearance (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3dee9bd1368fba62cbe5093d0ba8a8529a3b58c2`。
- Corrected neighbour traversal for HTML columns: their `startPx/endPx` are taken from StaticLayout and already include Layout-only advances such as letter spacing. Capping that measured advance with `Paint.measureText` (which omits some Layout-only spacing) undercounted the HTML run and could unnecessarily inset an adjacent image for a PILL highlight. HTML now uses its measured column advance; ordinary text retains the upstream conservative measured/paint-width minimum.
- Added an Android regression where the HTML measured advance exceeds its paint width and verifies the adjacent image geometry remains unchanged. Test NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 259｜全局登记 1802

**原始标题：** Measure highlight neighbour clearance at the effective font size (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7089cf016a40e3423637daece0517e46052349d8`。
- Corrected a pinned Cell metric mismatch: local PILL radius and text-neighbour advance previously used the unstyled paragraph text size, while the upstream cell uses `HighlightDraw.textSize(baseTextSize, style)`. The resolver now uses the effective highlighted font size for both the cap radius and ordinary-text advance; HTML continues to use its StaticLayout measured advance. This prevents a font-size + PILL highlight from reserving incorrect clearance against adjacent images.
- Added an Android regression combining a larger highlighted font size, PILL geometry and an adjacent image. Test NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 260｜全局登记 1803

**原始标题：** Make the styled-font image-clearance regression discriminating (TEST FIXED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `2cc5a41e50fb2a8060691e99640d1ddcc9c24c36`。
- Tightened the 1802 Android regression so the chosen glyph width is explicitly asserted to fall below the base-font PILL cap but above the highlighted-font cap. This ensures the test fails with the old base-font advance/radius behavior and passes only when both use the effective highlighted size.
- Test NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 261｜全局登记 1804

**原始标题：** Make the styled-font clearance regression device-independent (TEST REFINED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ccee9ea5ea85b954ce5b0448e831ec0ea75a669f`。
- Refined the 1802/1803 regression to derive a textScaleX between the base-font and highlighted-font PILL thresholds from the runtime's actual font metrics. This keeps the test discriminating without depending on a hard-coded Roboto glyph width or assuming a fixed scaled-density value.
- Test NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 262｜全局登记 1805

**原始标题：** Preserve upstream inline-image aspect ratio in the native Canvas reader (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `39d6c0713c84aac90799990f0cb0e9ee01f7e29b`。
- Compared the pinned `ImageColumn.draw`: standalone image lines fill their measured line bounds, but inline images use the measured column width to preserve the decoded bitmap's aspect ratio and center vertically; tall inline images may extend above/below the text line. The native reader previously stretched every bitmap to the full line rectangle.
- Added `LegadoPageImageGeometry` and routed Canvas image drawing through it. The image paint now follows the upstream `AppConfig.useAntiAlias` setting. Added Android regressions for wide/tall inline images, standalone image bounds and invalid dimensions.
- Tests NOT EXECUTED; compilation and device rendering unverified. No CI/workflow/build/APK/server/original APK/data action.

### 第二类专属编号 263｜全局登记 1806

**原始标题：** Port image reviewCount badges through the native reader image-column pipeline (SOURCE + REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `bcf836e9c69b12125c0534d69a0f0435e23d8368`。
- Compared pinned `ImageColumn.parseImageReviewOption` and `ImageColumn.draw`: only exact per-image `text`/`TEXT` options with a positive `reviewCount` and a nonblank click action replace the inline bitmap with the review badge. Previously the native parser discarded `reviewCount`, so the Canvas reader downloaded/drew the image and never exposed the review action.
- Carried the validated count through body, HTML and title image resolution into the real `LegadoPageImageColumn`; the production Canvas renderer now draws the count badge instead of requesting/drawing the bitmap, keeps the existing image click callback, and derives icon height from the captured review scale. Global TEXT mode retains its separate upstream fast path.
- Added JVM option-resolution regressions and an Android body-producer integration regression covering count, click, scale and no-image-size inline behavior. Tests NOT EXECUTED; compilation and device rendering unverified. No CI/workflow/APK/server/original APK/data action.

### 第二类专属编号 264｜全局登记 1807

**原始标题：** Restrict image reviewCount to the explicit upstream URL style option (SOURCE + JVM REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fb609932d88253287b5c5a7de628ddbfc198a70a`。
- A second pass over pinned `parseImageReviewOption(src, click)` found that it inspects the literal URL-option `style`, not the effective style inferred from global settings or small-image defaults. Tightened body, HTML and title parsing so only explicit exact `text`/`TEXT` options can activate `reviewCount`; inferred inline style and mixed-case style cannot.
- Extended the JVM regression for a small image whose effective style defaults to `text` but whose URL options omit `style`; it must remain an ordinary image. Tests NOT EXECUTED; compilation unverified. No CI/workflow/APK/server/original APK/data action.

### 第二类专属编号 265｜全局登记 1808

**原始标题：** Render the captured Legado review SVG in the native Canvas reader (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c91b2d2023d537cf06ed64dfbd533ac4217b917a`。
- Completed the review-icon rendering path that had remained a fallback-only port: the immutable layout input already captured the review SVG template and aspect ratio, but the native view passed `null` to every ReviewColumn draw. The Activity now publishes those captured values with the measured chapter.
- Added a bounded 1 MiB bitmap LRU keyed by count and requested dimensions, uses the pinned `{{count}}` replacement and rejects unsupported aspect ratios / invalid SVG just as upstream does. Both ordinary chapter ReviewColumns and image-option reviewCount badges use the cache; the existing vector/text fallback remains when SVG is absent or invalid. No global ReadBookConfig or ChapterProvider reads were introduced.
- Added Android SVG cache/render regressions and updated reader/Activity contract tests for the live snapshot-to-Canvas call chain. Tests NOT EXECUTED; compilation and device rendering unverified. No CI/workflow/APK/server/original APK/data action.

### 第二类专属编号 266｜全局登记 1809

**原始标题：** Match upstream review-icon maximum page-width ratio (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0b4f1092df04d2864cb1d258184f042a12a894cd`。
- The final comparison of `ChapterProvider.getReviewWidth` showed the native Activity snapshot used a 0.2 page-width cap while pinned upstream uses `reviewIconMaxPageWidthRatio = 0.5f`. Corrected the captured style input so both normal ReviewColumns and inline image review badges receive upstream-sized geometry.
- Added an Activity contract assertion for the pinned 0.5 ratio. Tests NOT EXECUTED; compilation/device verification remains pending.

### 第二类专属编号 267｜全局登记 1810

**原始标题：** Capture and apply upstream review-icon paint color (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5815977b303d43d48a8cf9959812921e70e97ab2`。
- Pinned `ChapterProvider.upStyle` applies `ReadBookConfig.reviewIconColor`, otherwise lightens the content color in night mode or darkens it in day mode; fallback review text is 45% of body text size and centered. The native renderer previously used its generic text color. Captured the resolved review color in the immutable style snapshot and applies it to both normal and inline-image fallback badges.
- Added a reader Activity contract assertion for the snapshot-to-view color handoff. Tests NOT EXECUTED; compilation/device verification remains pending.

### 第二类专属编号 268｜全局登记 1811

**原始标题：** Clamp inline review-badge scale to the pinned 50–200% range (SOURCE + ANDROID REGRESSION UPDATED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `784c5b61c015ca2ce076c43a4a22522c950c5aa5`。
- `ChapterProvider.getReviewHeight` clamps the configured review scale to 50–200%. Applied the same clamp when producing inline image review-badge geometry for body, HTML and title images; previously those paths multiplied by the raw setting while ordinary ReviewColumns used the clamped value.
- Updated the Android producer regression to verify a 250% input is rendered at the upstream 200% cap. Tests NOT EXECUTED; compilation/device verification remains pending.

### 第二类专属编号 269｜全局登记 1812

**原始标题：** Propagate per-book scroll-page animation semantics into native image layout (SOURCE + ACTIVITY CONTRACT UPDATED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0223c08d338a3352b6b338345f5413b0c3cd18bc`。
- Pinned `TextChapterLayout` captures `book.getPageAnim()` and checks `PageAnim.scrollPageAnim` when laying out FULL images: scroll-page mode must not force the page break/clipping used by other page-turn modes. The native title/body producers already accept this immutable request flag, but `SourceBookActivity` omitted it, so every book silently used the default `false`. The live Activity now passes the resolved book's own page-animation setting into the same request-fenced layout pipeline.
- Added a reader Activity contract assertion for the real call-site handoff. This closes the image-layout semantic mismatch only; native animated page-turn rendering (cover/slide/simulation/scroll) and double-page presentation remain separate open reader work. Tests NOT EXECUTED; no Gradle/CI/APK/device verification.

### 第二类专属编号 270｜全局登记 1813

**原始标题：** Match pinned punctuation-compressed paragraph advances in native highlight/image clearance (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `32bee4c5f12b13e9c174bda683868275c1f56817`。
- Pinned `HighlightSpacing.resolve` measures paragraph-native advances with `getTextWidthsCompat` and `PunctuationCompressor` under the active punctuation mode before traversing neighbours. The native resolver previously relied only on measured column bounds / `Paint.measureText`, which could overestimate the residual distance across compressed full-width punctuation and leave an adjacent image without the required highlight clearance.
- Passed the immutable request's `punctuationMode` into all spacing passes; native text advances are now measured per paragraph/base font size with the pinned punctuation compressor. HTML continues to use its measured StaticLayout advance, and metric-changing text continues to use its second-pass measured width. No global `ReadBookConfig` or `ChapterProvider` reads were added.
- Added an Android regression proving adjacent punctuation compression changes the remaining image inset without changing chapter UTF-16 positions. Test NOT EXECUTED; compilation/device verification pending. No CI/workflow/APK/server/original APK/data action.

### 第二类专属编号 271｜全局登记 1814

**原始标题：** Preserve upstream review-column gap after highlighted paragraph edges (SOURCE + REGRESSION SOURCES ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b3ba896577ca0f00b846cc5ecf95992fd2f4f028`。
- Pinned `HighlightSpacing.resolve` adds the residual highlight padding to the paragraph's trailing `Insets.after` when a PILL/explicit-padding run reaches a paragraph end with a review column. The native pipeline previously computed `ParagraphEdge` and `ReviewColumn` independently, so the review icon could touch or overlap the highlight capsule.
- Extended the immutable paragraph edge with its paragraph number and residual review gap, calculated from the same measured trailing-cell advances (including record 1813 punctuation compression). Passed the edge snapshot through the coordinator and chapter assembler; the review producer applies the gap only to a paragraph-ending line with an actual review count. No global ChapterProvider/ReadBookConfig reads were added.
- Added Android spacing and JVM review-column regressions plus a coordinator/assembler handoff contract. Tests NOT EXECUTED; compilation/device verification pending. No CI/workflow/APK/server/original APK/data action.

### 第二类专属编号 272｜全局登记 1815

**原始标题：** Apply paragraph-edge highlight spacing to title pages and title review columns (SOURCE + REGRESSION SOURCES ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `f02ff3fd1422f9d59f4d5284883ec87fbac67b33`。
- The coordinator previously resolved `HighlightSpacing` only for `mappedBodyHighlights`; title highlights were drawn but title-image adjacency and paragraph-end title ReviewColumn gaps were not passed through the same measured spacing path.
- Resolve title ranges from the same request-fenced source/layout map after the final title metric pass, apply the measured title columns, and merge title paragraph edges with body edges before the assembler. The existing assembler → ReviewColumnProducer handoff now covers both title and body paragraphs, including title image placeholders and title review counts. No global reader cursor/config reads.
- Added title paragraph-end review geometry and coordinator handoff regressions. Tests NOT EXECUTED; compilation/device verification pending. No CI/workflow/APK/server/original APK/data action.

### 第二类专属编号 273｜全局登记 1816

**原始标题：** Native cover/slide/no-animation page transitions; explicit fallback for simulation/scroll (SOURCE + GEOMETRY REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ed238e8f1f5853fbc664d6734c488c1ee3524485`。
- The native measured-page view previously changed pages immediately for every stored `PageAnim` value. It now receives the persisted book page-animation mode and implements pinned horizontal cover/slide transitions with finger tracking, 300 ms proportional settle animation, cover-edge shadow, adjacent-page image prefetch, and an 8 MiB bitmap LRU. `noAnim` remains immediate.
- Simulation and continuous-scroll modes are deliberately not presented as native-supported: `SourceChapterActivity` leaves the existing WebView reader visible for those modes rather than silently substituting an incorrect animation. The native view is selected only for cover/slide/no-animation.
- Added pure geometry tests for cover/slide forward/backward offsets and a contract for the explicit fallback. Tests NOT EXECUTED; Android compilation/device verification pending. No CI/workflow/APK/server/original APK/data action.

### 第二类专属编号 274｜全局登记 1817

**原始标题：** Guard concurrent page turns and clear native readiness on unsupported animation fallback (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；基于 main `1d48579e96078bdfd9bbea8b04cc23c25ff7b4c0`。
- Follow-up review found two lifecycle hazards in 1816: a second programmatic page request could overlap an active animator, and the WebView fallback left `nativePageReady` true, allowing paragraph-mode exit to reactivate a native view for unsupported simulation/scroll modes.
- Navigation now rejects overlapping transitions; unsupported-mode fallback clears native readiness, offset table and native layout result before exposing WebView. Added a contract assertion for this state reset. Test NOT EXECUTED; no CI/workflow/APK/server/original APK/data action.

### 第二类专属编号 275｜全局登记 1818

**原始标题：** Include PILL-only ranges in punctuation-aware native neighbour advances (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；基于 main `2f923a30661b6e2913affe7c82a19e601ae355e6`。
- Final review found record 1813's native paragraph advance prepass was gated only by explicit `resolvedHorizontalPadding`. Pinned `needsSpacing` also includes overlay-only PILL ranges, so those ranges still used `Paint.measureText` and could miss punctuation-compressed residual image clearance.
- The prepass now runs for every paragraph containing any `needsSpacing` style, including PILL-only overlays. Added a PILL-only regression with adjacent full-width punctuation and an image placeholder. Test NOT EXECUTED; no CI/workflow/APK/server/original APK/data action.

### 第二类专属编号 276｜全局登记 1819

**原始标题：** Wire pinned continuous-scroll delegate into the native Canvas reader (SOURCE + ACTIVITY + GEOMETRY/CONTRACT REGRESSION ADDED; PURE GEOMETRY ASSERTIONS RUN; ANDROID/JUNIT NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `307bba316fe7df27edac4f8d6b32b2a66c89999c`。
- Compared pinned `ScrollPageDelegate` and `ContentTextView.scroll`: the native view now stacks measured TextPages by their actual variable heights (not fixed full-screen strides), draws every page intersecting the viewport, supports vertical drag and bounded velocity fling, maps hit tests back to the visible measured page/line, and prefetches adjacent visible-page images. Next/previous taps advance from the last/first visible line to preserve upstream line overlap; image-book pages and non-TEXT visible pages containing image/empty content use a viewport-sized step.
- The live Activity now admits `PageAnim.scrollPageAnim` into the native Canvas reader and captures the pinned `AppConfig.noAnimScrollPage` plus image-book/TEXT-image-style settings as an immutable view snapshot. Visible layout UTF-16 positions map through the request-fenced source map for progress/read-aloud updates. Scroll source position is persisted per source/book/chapter only in scroll mode and restored through the inverse source map; changing to another animation mode no longer overwrites that saved scroll position.
- Added variable-height/oversized-last-page scroll geometry and reader/Activity contract regressions. Pure geometry assertions were executed with `kotlinc` and passed. JUnit/Gradle, Android compilation, API 28/35 emulator and device rendering were NOT run; no CI/workflow/APK/server/original APK/data action.
- Native simulation page-curl and double-page layout remain open. HTML/CSS/font-provider, remaining image/title-image/ZhLayout metric/padding and complete HighlightSpacing parity also remain open. Do not treat this narrow scroll closure as completion of the third category.

### 第二类专属编号 277｜全局登记 1820

**原始标题：** Connect native Canvas simulation page curl to the live reader (SOURCE + ACTIVITY + GEOMETRY REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a142d4eb07882896c19280f45e32c134a9804a73`。
- Added a native Canvas simulation-curl path to the measured-page reader: it snapshots only the current/adjacent immutable measured pages, clips the visible leaf and mirrored folded face along a quadratic fold, renders a moving soft fold shadow, tracks horizontal finger drag, settles through the existing guarded page-turn animator, and prefetches target-page images. Snapshot bitmaps are invalidated on page publication/turn, image arrival, size changes, cancellation and detach.
- Enabled `PageAnim.simulationPageAnim` in the request-fenced live Activity pipeline. Simulation no longer falls back to the WebView solely because of the animation mode; chapter/source-map/progress/read-aloud/image/link callbacks continue through the existing native reader host.
- Added pure JVM fold-progress/fold-edge geometry regressions and Activity/Canvas contract assertions. Tests NOT EXECUTED; Android compilation, API 28/35 rendering and real-chapter gesture/device verification remain pending. No CI/workflow/APK/server/original APK/data action.
- This is a native simulation-curl implementation, not a claim of pixel-identical parity with every upstream shadow/drag edge. Double-page layout, full HTML/CSS/font-provider, remaining image/title-image/ZhLayout metric/padding and complete HighlightSpacing parity remain open.

### 第二类专属编号 278｜全局登记 1821

**原始标题：** Port the pinned horizontal double-page setting into the live Canvas chapter pipeline (SOURCE + COMPOSER + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fc010b1af0e1f36ab69d01172138358eb06b6184`。
- Read pinned `ChapterProvider.upLayout`, `TextChapterLayout.prepareNextPageIfNeed`, `TextLine.isLeftLine`, `TextPage.leftLineSize/doublePage`, `ContentTextView.touch` and `ChapterProvider.getReviewWidth`. Captured mode semantics: off/always/landscape/landscape-or-tablet, with double-page disabled for scroll-page animation.
- The live Activity captures double-page mode in the immutable viewport; the real title/body producers measure at half-page content width. The coordinator joins consecutive measured pages into left/right spread pages, translates typed-column and paragraph-decoration X geometry, preserves UTF-16 positions and leftLineSize, recomputes review-column placement against the correct half-page edge, and rebuilds the read-aloud page-offset table from spread starts. Touch dispatch explicitly respects left/right ownership.
- Added composer regressions for spread pairing, odd final pages, translated right-column bounds, left/right ownership and review-column edges, plus Activity/coordinator/view contract coverage. NOT EXECUTED. Android compilation, instrumentation, API 28/35 and real-chapter gesture/hit-test verification remain pending.
- No CI/workflow/APK/server/original APK/data action. Remaining third-category parity: exact upstream SimulationPageDelegate fold geometry/drag edges; remaining HTML/CSS/font-provider and image/title-image/ZhLayout metric/padding differences; complete image-placeholder highlight drawing/spacing; final API 28/35 and real-chapter acceptance.

### 第二类专属编号 279｜全局登记 1822

**原始标题：** Port upstream simulation-curl geometry and close HTML button/link rendering (SOURCE + VIEW + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `132ada7cf1b2da6c8c7a31c8458cade4257dcdab`。
- Simulation curl now uses the pinned `SimulationPageDelegate` Bezier control/start/end/intersection construction, four-corner selection, fold-back reflection matrix, separate front/back clipping paths, drag corner tracking and settle/cancel touch trajectories. Current/target snapshots remain lifecycle-fenced and are invalidated on page, image, size and detach changes. Gradient shadows are a Canvas approximation and are not yet claimed pixel-identical.
- Closed a real HTML button rendering defect: the native view previously painted the `@onclick:` action string as the visible button. The measured button column now retains its label separately from its action, paints the upstream rounded accent button and label, and keeps the action on the existing click callback. HTML links and the active read-aloud HTML span now use the upstream accent text color.
- Added four-corner Bezier geometry regressions, exact-corner stability coverage, button-label producer assertions and view contract assertions. The pure geometry Kotlin source was compiled locally and its sweep executed; Android/JUnit tests NOT EXECUTED.
- Clarification to record 1821: double-page mode `1` is always-on; modes `2` and `3` require non-scroll animation. No CI/workflow/APK/server/original APK/data action.
- Remaining third-category parity still requires the remaining HTML/CSS and custom-font edge cases, full image/title-image/ZhLayout metric and padding comparison, complete highlight placeholder/spacing parity, and API 28/35 plus real-chapter device acceptance.

### 第二类专属编号 280｜全局登记 1823

**原始标题：** Align non-gesture simulation turns with upstream horizontal delegate start points (SOURCE + CONTRACT ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `68d9cc6e255f5fdc96c74221e97aa24f5b0730ed`。
- Corrected programmatic simulation turns to match `HorizontalPageDelegate.nextPageByAnim/prevPageByAnim`: next starts from the right edge at 90% width with upstream top/bottom start-Y choice; previous starts from the left/bottom edge and travels off the left side. Previously the native previous-turn path initialized at the right edge and could animate only a one-pixel distance.
- Extended the reader-view contract to pin the Bezier path and both programmatic start positions. Pure geometry Kotlin compilation/sweep remains PASS; Android/JUnit tests NOT RUN. No CI/workflow/APK/server/original APK/data action.
- Third-category work remains open; this is a targeted lifecycle/animation correction, not a claim that the complete reader migration is finished.

### 第二类专属编号 281｜全局登记 1824

**原始标题：** Close double-page preference/config and viewport lifecycle gaps (SOURCE + CONTRACT ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `57307e6538e37689f1943911310b929c2d76a65e`。
- Closed a live compile/API gap: `SourceBookActivity` already read `AppConfig.doublePageHorizontal`, but `AppConfig` had no getter. Added the getter backed by the pinned `PreferKey.doublePageHorizontal`.
- Matched integer half-screen geometry for odd viewport widths in both spread composition and left/right hit testing. Added a narrow split-screen guard that keeps single-column layout if half-width insets leave no usable content area.
- Reader viewport size changes now re-run the request-fenced native layout so orientation/multi-window resizing cannot leave stale single/double-page geometry. Double-page review columns are attached once by the spread composer; the coordinator skips the redundant pre-composition single-page review pass.
- Added regression assertions for AppConfig preference access, all four upstream preference modes, split-screen guard, resize-triggered remeasurement, single review pass, and odd-width right-column offset. Tests NOT EXECUTED; Android compilation, API 28/35 and real-chapter dual-page rendering/touch remain unverified. No CI/workflow/APK/server/original APK/data action.
- Remaining third-category parity: exact SimulationPageDelegate visual/shadow parity, remaining HTML/CSS/custom-font cases, image/title-image/ZhLayout metric and padding, complete HighlightSpacing behavior, and final device acceptance.

### 第二类专属编号 282｜全局登记 1825

**原始标题：** Parse inline and embedded e-book CSS without forcing WebView fallback (SOURCE + SOURCE-MAP + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `869373d8efafa8a5b954d1bccd6097ff85230123`。
- Removed the blanket native HTML rejection of every `style`, `class` and `id` attribute. Embedded `<style>` blocks are now parsed and inlined onto matching elements before Android Html parsing; supports tag, class, ID, compound, descendant and child selectors, selector lists, source-order/specificity cascade and `!important`. Existing inline CSS is merged last. Common text CSS (color/background, font size/weight/family/style, underline and alignment) then flows through the same Android Spanned pipeline used by upstream.
- Style/script blocks are removed from rendered text and skipped by the original-markup source-map scanner, preserving visible UTF-16 source anchors. External linked stylesheets, @font-face downloads and pseudo/attribute selectors are not fetched/resolved; they remain explicit CSS parity gaps rather than triggering a blanket WebView fallback.
- Added Android parser regressions for stylesheet class/ID/child selectors, inline CSS spans, script removal and source-map round-tripping. CSS selector/cascade helper syntax and matching were smoke-compiled locally; Android parser tests NOT EXECUTED.
- No CI/workflow/APK/server/original APK/data action. Remaining HTML work: broader CSS selector/property parity, custom @font-face/local font-provider resolution, API 28/35 rendering verification and complex malformed-HTML cases.

### 第二类专属编号 283｜全局登记 1826

**原始标题：** Match HighlightSpacing paragraph boundaries and paragraph-wide edge aggregation (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fedad17eccd3b11cb03a8e5d47a526ecbf9c0b2e`。
- Replaced paragraph grouping by `paragraphNumber` with the pinned `TextLine.isParagraphEnd` boundary walk. This prevents repeated paragraph numbers from joining separate paragraphs and lets a soft page/line wrap remain inside one paragraph.
- Highlight edge padding is now aggregated once per paragraph using the maximum run padding and combined explicit-padding state; the residual review gap is retained for the paragraph tail. Review-column placement now matches both paragraph number and the edge's UTF-16 range, preventing a repeated paragraph number from borrowing another paragraph's review gap.
- Added Android/JVM regression sources for repeated paragraph numbers beside images, multiple highlight runs in one paragraph, paragraph-wide edge range, and range-scoped review gap. Static source/contract checks PASS; Android/JUnit tests NOT EXECUTED. No CI/workflow/APK/server/original APK/data action.
- Remaining HighlightSpacing parity: complete per-cell inset/metric result parity and native HTML advance behavior still need upstream-level fixtures, followed by API 28/35 and real-chapter verification.

### 第二类专属编号 284｜全局登记 1827

**原始标题：** Repair HighlightSpacing paragraph-edge source compile blockers (SOURCE FIX; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `990bde05029dc41f404266a5cc07b941cfa7d1cb`。
- Fixed undefined references introduced by the record 1826 paragraph-edge aggregation: resolve now reads paragraph-end and paragraph-number metadata from `measuredLines[tail.lineIndex]` and passes `measuredLines` to native-advance calculations. The file no longer references nonexistent `lines` or `tail.line` members inside `resolve`.
- Existing regressions cover repeated paragraph numbers, paragraph-end segmentation, max edge aggregation, trailing-text review gap and punctuation-compressed advances. No Android/JUnit compile or execution; no CI/workflow/APK/server/original APK/data action.

### 第二类专属编号 285｜全局登记 1828

**原始标题：** Execute native HTML button actions through the live source Rhino runtime (SOURCE + CALLBACK + LIFECYCLE CONTRACT ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `990bde05029dc41f404266a5cc07b941cfa7d1cb`。
- Closed the button action callback gap: native HTML buttons now invoke their retained `@onclick:` script through the factory-installed source Rhino runtime instead of merely printing the action string in the status view. Execution supplies `result = null`, `java`, `book` and `chapter`, matching the pinned upstream button execution context.
- Added a separate generation-fenced button job; a newer button action, chapter navigation and Activity destruction cancel stale execution. Errors are surfaced as a short Toast and logged.
- Added reader-view contract assertions for action dispatch, Rhino context, result binding and cancellation. Android/JUnit tests NOT EXECUTED; no CI/workflow/APK/server/original APK/data action.

### 第二类专属编号 286｜全局登记 1829

**原始标题：** Measure native HTML advances for highlight/image neighbour spacing (SOURCE + INSTRUMENTATION REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c492df9e821d9326fe3167835d8a6ec480c6eda0`。
- Closed the remaining native HTML neighbour-width gap in `HighlightSpacing`: HTML text cells now measure their native advance with the captured line paint and the HTML column's own typeface, size, scale, skew, letter spacing, font features, variation settings and locales. Adjacent-image clearance consumes this native advance instead of the full StaticLayout column box.
- Text/HTML producers continue to apply their own padding and metric spans; paragraph-edge aggregation, `isParagraphEnd` segmentation and UTF-16-scoped review gaps remain connected to the same live layout coordinator.
- Added an Android instrumentation regression for a pill-highlighted text cell followed by a narrower native HTML cell and an image. Static source assertions PASS; instrumentation/JUnit tests NOT EXECUTED. API 28/35 visual and real-chapter verification remain pending. No CI/workflow/APK/server/original APK/data action.

### 第二类专属编号 287｜全局登记 1830

**原始标题：** Match upstream simulation fold-back shadow width on both Bezier axes (SOURCE + JVM REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d26145f5d33a0070a7e9f67f0383fe8f76a33561`。
- Compared the native fold-back shadow in `LegadoPageReaderView.drawSimulationPageCurl` with pinned `SimulationPageDelegate.drawCurrentBackArea`. Upstream derives the folder-shadow width from the minimum of the horizontal and vertical Bezier midpoint-to-control distances; the native renderer previously used only the horizontal distance, making the folded-page shadow too wide for asymmetric curl geometry.
- Added the pure geometry helper `folderShadowHalfWidth` using both axes and wired the live Canvas renderer to it. Added a JVM regression with deliberately asymmetric horizontal/vertical distances to prevent regression.
- Source and regression added; JVM/Android tests NOT EXECUTED and compilation unverified. GradientDrawable-vs-Canvas shadow raster parity, API 28/35 rendering and real-chapter gesture verification remain open. No CI/workflow/APK/server/original APK/data action; existing UI unchanged.

### 第二类专属编号 288｜全局登记 1831

**原始标题：** Match simulation shadow gradient direction for all four fold corners (SOURCE + JVM REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5e7fa5f57dbf13e666220d4b24f1a4afcf192b31`。
- Compared the pinned `SimulationPageDelegate` GradientDrawable orientations with the native Canvas LinearGradient coordinates. The native renderer previously kept all palettes left-to-right/top-to-bottom, while upstream reverses folder/back/front shadow orientation for the opposite corner family.
- Added a copy-safe palette orientation helper and applied the pinned direction to folded-back, folder and both front-shadow gradients. The previous record 1830 two-axis folder-shadow width correction remains intact. Added a JVM regression for forward/reversed palettes and caller-array immutability.
- Source and regression added; JVM/Android tests NOT EXECUTED and compilation unverified. GradientDrawable raster parity, API 28/35 rendering and real-chapter gesture verification remain open. No CI/workflow/APK/server/original APK/data action; existing UI unchanged.

### 第二类专属编号 289｜全局登记 1832

**原始标题：** Extend embedded CSS matching to common structural and attribute selectors (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `4c8b417f5fcc771063d12db73ed142d705585d23`。
- Extended the native embedded-CSS matcher with `:first-child`, `:nth-child(an+b)`, `:first-of-type`, `:nth-of-type(an+b)`, `:root`, simple `:not(...)`, and attribute existence/equality/token/prefix/suffix/substring selectors. Sibling indices are tracked per parent/type; style/script elements remain as empty DOM nodes for selector indexing while their original source ranges are excluded from visible text/source maps. Common malformed adjacent paragraphs auto-close for correct sibling matching.
- Added parser regressions for `:nth-child`, `:not`, `[data-kind=...]`, `[class~=...]`, inline CSS and source-map preservation. The selector/pseudo/attribute helper subset compiled and passed a local Kotlin smoke sweep; Android parser tests NOT EXECUTED.
- Still unsupported: adjacent/general sibling combinators, last/only/empty-child and pseudo-element selectors, advanced attribute flags, external stylesheet fetching and @font-face resolution. No CI/workflow/APK/server/original APK/data action.

### 第二类专属编号 290｜全局登记 1833

**原始标题：** Apply CSS :not() argument specificity during embedded stylesheet cascade (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3ea2876fb3ec49f78f85a71f9567a88fffdb58f8`。
- Follow-up review of record 1832 found a real cascade defect: `:not(#id)` was counted as a single pseudo-class (10) instead of inheriting its argument specificity (100). This could let a competing ID selector incorrectly override a higher-specificity negation selector.
- Added per-compound specificity calculation; `:not(...)` now contributes the maximum supported argument specificity, while other supported pseudo-classes retain pseudo-class specificity. The computed value feeds the existing source-order/specificity cascade used by the live HTML parser.
- Added an Android parser regression where `p:not(#excluded)` must override `#headline`. Source/test added; Android/JUnit tests NOT EXECUTED. External stylesheets, @font-face/font provider, unsupported sibling/pseudo-element selectors and API 28/35 rendering remain open. No CI/workflow/APK/server/original APK/data action; UI unchanged.

### 第二类专属编号 291｜全局登记 1834

**原始标题：** Support adjacent and general sibling combinators in native embedded CSS (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3d9452617b27ff10bf2db1b34a8440e4811da348`。
- Extended the live embedded-CSS DOM matcher with adjacent-sibling (`+`) and general-sibling (`~`) combinators. Each parsed element retains its preceding siblings; matching now walks the actual preceding-sibling and ancestor paths, including chained selectors, instead of rejecting both combinators.
- Added an Android parser regression proving `.lead + p` affects only the adjacent paragraph while `.lead ~ p` affects all following sibling paragraphs. Existing child/descendant matching and source-map generation remain on the same parser path.
- Source/test added; Android/JUnit tests NOT EXECUTED. External stylesheets, @font-face/font provider, pseudo-elements/last-child family, broader CSS properties and API 28/35 rendering remain open. No CI/workflow/APK/server/original APK/data action; UI unchanged.

### 第二类专属编号 292｜全局登记 1835

**原始标题：** Bound CSS sibling-selector memory to a linked previous-sibling chain (SOURCE OPTIMIZATION; LOCAL SMOKE PASSED)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3e7b6d4f1019e2d10d48fd21be2be8d99da611d6`。
- Replaced per-element copies of the full previous-sibling list with one linked `previousSibling` reference. Adjacent `+` checks the immediate previous element; general sibling `~` walks the linked chain. This keeps retained sibling history linear in the number of elements instead of quadratic for long chapters.
- Local Kotlin smoke compilation passed for the linked adjacent/general sibling matching logic. Android parser/JUnit tests NOT EXECUTED; no CI/workflow/APK/server/original APK/data action.

### 第二类专属编号 293｜全局登记 1836

**原始标题：** Isolate native punctuation advances from HTML cells in HighlightSpacing (SOURCE + INSTRUMENTATION REGRESSION ADDED; LOCAL SMOKE PASSED)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3e7b6d4f1019e2d10d48fd21be2be8d99da611d6`。
- Reworked native neighbour-advance measurement into contiguous homogeneous runs: plain-text runs use their own captured paint metrics and punctuation compression; HTML columns use their own captured HTML paint and native measured text advance; images/other columns break runs. A first HTML line can no longer disable punctuation compression for following plain-text lines or lend its paint metrics to unrelated text.
- Added a regression where an HTML first line precedes highlighted plain text, adjacent punctuation and an image; adjacent punctuation compression must affect remaining image clearance. Local Kotlin smoke compilation passed for the run-isolation logic. Android/JUnit tests NOT EXECUTED; no CI/workflow/APK/server/original APK/data action.

### 第二类专属编号 294｜全局登记 1837

**原始标题：** Correct simulation back/front shadow gradient orientation against pinned drawable axes (SOURCE + JVM REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `6e7676433e61847b89535e1bbb2b190b0fc22f7b`。
- Re-opened the exact `SimulationPageDelegate` shadow constructors and found two direction defects still present after record 1831: the back-page palette was reversed for right-top/left-bottom although upstream uses LEFT_RIGHT there, and the second front shadow did not reverse for the opposite BOTTOM_TOP corner family.
- Added one corner-to-gradient direction contract: right-top/left-bottom use LEFT_RIGHT/TOP_BOTTOM (no palette reversal); top-left/bottom-right use RIGHT_LEFT/BOTTOM_TOP (reverse). Applied it to the back-page and both front-shadow gradients; the folder shadow already followed the same mapping.
- Added a four-corner JVM regression. This corrects the earlier record 1831 direction claim; full raster parity (GradientDrawable edge interpolation, rotated bounds/clipping and pixel comparison) remains open. Tests NOT EXECUTED. No CI/workflow/APK/server/original APK/data action; UI unchanged.

### 第二类专属编号 295｜全局登记 1838

**原始标题：** Match simulation shadow alpha, integer bounds and upstream second-front extent (SOURCE + JVM REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fc1831923808c2bef8b4c3f226eb3efa55010268`。
- Compared each local Canvas shadow with the pinned `GradientDrawable.setBounds` calls. Fixed three additional raster mismatches: upstream shadow terminal colors are transparent `0x00111111` (not translucent `0x11111111`); bounds are integer-truncated before drawing; and the second front shadow shifts its horizontal extent when its control-point distance exceeds the page diagonal.
- Corrected folder-width calculation to truncate each Bezier midpoint before measuring its control-point distance, matching upstream's `.toInt()` semantics. Added pure geometry for exact second-front integer bounds and palette constants, all consumed by the live Canvas renderer.
- Added JVM regressions for fractional midpoint rounding, transparent alpha and distance-adjusted second-front bounds. Raster/device verification and Android/JUnit execution remain pending. No CI/workflow/APK/server/original APK/data action; UI unchanged.

### 第二类专属编号 296｜全局登记 1839

**原始标题：** Route both front-shadow draw sites through the pinned transparent palette (SOURCE + JVM REGRESSION UPDATED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `11b0d1d40cdc14f10c1324e1905ff8a8ec3be713`。
- Final call-site audit after 1838 found the second front-shadow draw still carried the old translucent `0x11111111` literal even though the first front shadow and back shadow had been corrected. Replaced the remaining literal with the shared pinned `0x80111111, 0x00111111` palette provider.
- Removed the extra one-pixel minimum clamp from folder-shadow width; upstream uses the computed Bezier width directly, including zero-width degenerate bounds.
- Tightened the palette regression name to explicitly cover both front-shadow drawable color stops. Local helper smoke remains PASS; Android/JUnit tests NOT EXECUTED. No CI/workflow/APK/server/original APK/data action; UI unchanged.

### 第二类专属编号 297｜全局登记 1840

**原始标题：** Guard zero-width back-page shadow after upstream integer bound truncation (SOURCE + JVM REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `44d1d7224dddfa05171c45babf9a90519d87469b`。
- Integer `GradientDrawable.setBounds` parity exposed an edge case: a very narrow back-shadow width can truncate to equal left/right coordinates. Upstream drawable safely paints no pixels for that empty bound, while constructing a native `LinearGradient` with equal endpoints can throw.
- Added the exact integer back-shadow bound calculation and skipped shader construction/drawing when its width is zero. Added a regression for the collapsed-bound case; local Kotlin helper smoke is separate from the Android/JUnit test, which remains NOT EXECUTED.
- No CI/workflow/APK/server/original APK/data action; UI unchanged.

### 第二类专属编号 298｜全局登记 1841

**原始标题：** Preserve the pinned first-line paragraph gate for HighlightSpacing punctuation compression (SOURCE + INSTRUMENTATION REGRESSION UPDATED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3d4eabd6f253d8f80fcf437dde50f26aff402c95`。
- A pinned-source recheck found record 1836 had changed an upstream semantic: `HighlightSpacing.resolve` gates punctuation compression for the whole paragraph using `paragraph.first().line.isHtml/isTitle`. It does not re-enable compression on later plain-text runs when the first line is HTML/title.
- Restored the paragraph-wide first-line gate while retaining separate captured paint/advance measurement for native-text and HTML runs. Updated the instrumentation regression to assert that an HTML first line keeps subsequent plain-text punctuation uncompressed, as pinned upstream specifies.
- This corrects the contrary claim in record 1836; no CI/workflow/APK/server/original APK/data action. Android/JUnit test NOT EXECUTED.

### 第二类专属编号 299｜全局登记 1842

**原始标题：** Resolve uncached chapter images with the pinned ImageProvider before native measurement (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `2b0b08511ca4db66f814f90107dee3346a742a53`。
- Traced title/body image positions through `SourceBookActivity` → `LegadoPageLayoutInputResolver` → title/body producers. The resolver only read existing cached/local dimensions; uncached remote images were silently omitted from `imageSizes`, making the native producer reject otherwise valid chapters as `title-image-unresolved` / `unsupported-body-block`. The pinned `TextChapterLayout` instead calls `ImageProvider.getImageSize(book, src, bookSource)`, which caches the image and returns its intrinsic dimensions (including the upstream error-image fallback).
- Kept the bounded read-only EPUB/PDF/MOBI/cache metadata readers as the first path; when they cannot resolve dimensions, now call the pinned `ImageProvider.getImageSize` with the exact resolved Book and BookSource. Request-fence checks remain before and after each image, and cancellation is rethrown. This is scoped to the new app's own Legado image cache; it does not access the original app package/data.
- Added a source-contract regression proving the live resolver falls back through the real pinned model/source pair. Tests NOT EXECUTED; network-backed image success/failure and chapter E2E remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

### 第二类专属编号 300｜全局登记 1843

**原始标题：** Load native reader images from the exact book-scoped cache used during measurement (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `526f684a7c6f829a2dfc601a74f26e0cfc902382`。
- Followed the image lifecycle after 1842: the resolver now uses pinned `ImageProvider.getImageSize` to cache remote/EPUB/PDF/MOBI assets, but the Canvas view still passed every source string to Glide as a URL. Relative local-book hrefs and PDF/MOBI resource identifiers therefore had valid measured dimensions but no decodable file path at draw time.
- Added a request-scoped `BookHelp.getImage(models.book, source)` file resolver to the live Activity → Canvas view publication path. The view now prefers an existing book-scoped cached file for bitmap decoding, while data/network URLs retain the existing source-aware Glide path. Clearing a chapter clears the resolver to avoid retaining a previous Book.
- Added a contract regression for the measured-cache → file-decoder path and lifecycle clearing. Tests NOT EXECUTED; real EPUB/PDF/MOBI bitmap decode and chapter E2E remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

### 第二类专属编号 301｜全局登记 1844

**原始标题：** Add request-fenced SVG bitmap fallback and release failed image targets (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5f88d280ed9eb2c42a443c14556dede510d49679`。
- Rechecked the native bitmap decoder against pinned `ImageProvider.getImage`: upstream explicitly falls back from BitmapUtils to `SvgUtils.createBitmap`, while the Canvas view's Glide `asBitmap()` path had no SVG decoder registered. A failed Glide target also remained in the target map, suppressing later requests for that URL.
- Added a request-generation-fenced SVG file fallback using the measured target dimensions and `SvgUtils.createBitmap` on `Dispatchers.IO`; stale results are discarded, successful Glide loads cancel fallback work, and page/chapter image clearing cancels all fallback jobs. Failed targets are removed so later visible-page requests can retry.
- Added a source-contract regression. Tests NOT EXECUTED; SVG raster comparison, actual image retry and device E2E remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

### 第二类专属编号 302｜全局登记 1845

**原始标题：** Close native image request lifecycle on reader detach (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a459ce17b1afb50f1c06d01153768e1fd5d128c1`。
- Lifecycle review found that request-generation fencing handled chapter/page replacement but the native View did not release in-flight Glide targets or SVG fallback jobs when detached. Added detach cleanup through the existing single `clearImageRequests()` owner; attach already re-requests the visible page, so reattachment restores images without retaining stale targets.
- Replaced a potentially ambiguous Job method reference with an explicit cancellation lambda. Added a contract regression for detach/reattach behavior. Tests NOT EXECUTED; device lifecycle and bitmap recycling behavior remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

### 第二类专属编号 303｜全局登记 1846

**原始标题：** Resolve user-selected TTF/OTF and content-URI fonts in the native Canvas reader (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3c77601302cbe6658fec62fd3ec23e0f9743a380`。
- Pinned `ChapterProvider.getTypeface/loadTypeface/getPaints` was compared with the live native Activity. The native path used `Typeface.create(fontPath, style)`, which treats a selected file path or `content://` URI as a family name and silently falls back instead of loading the user's chosen TTF/OTF.
- Added a shared native typeface resolver matching upstream file-path and content-URI loading (FileDescriptor/Typeface.Builder on API 26+, RealPathUtil below API 26), system fallback selection, invalid-path reset/save, and upstream body/title weight rules including API 28 light/900 weights. Wired it before TextPaint snapshots are captured.
- Added a source-contract regression. Tests NOT EXECUTED; API 28 content-URI permission/path behavior, custom-font raster parity and Android compilation remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

### 第二类专属编号 304｜全局登记 1847

**原始标题：** Keep resolved custom typefaces in the shared request scope for both paints (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5b8be5c0b65db758c0b352bc730932a3b7c0a322`。
- Immediate call-chain review after 1846 found the title base Typeface had been declared inside the body TextPaint initializer but was consumed by the following title TextPaint initializer. Moved both resolved base typefaces into the enclosing request scope so body/title paint creation shares the same captured font objects and the code compiles lexically.
- Added a contract regression that verifies declaration/use scope ordering. Tests NOT EXECUTED; Android compilation remains unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

### 第二类专属编号 305｜全局登记 1848

**原始标题：** Match pinned title-size offsets and legacy title/body weight semantics (SOURCE + JVM/CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3373e2c02facd4ccf7ddb48720663c334bd5e6c9`。
- Re-read pinned `ChapterProvider.getPaints` and `ReadBookConfig`: `titleSize` is an additive SP offset (`textSize + titleSize`), not an absolute size ratio. The native reader had treated it as an absolute multiplier, shrinking titles when a positive offset was configured.
- Corrected native title sizing to add the configured offset to the active reader body size. Corrected weight dispatch: upstream body bold uses `Typeface.BOLD` (not synthetic weight 900); unset titleBold (`-1`) inherits the pinned legacy bold/normal title choice from `textBold`, while light weight remains API-28-gated.
- Added JVM regressions for additive/negative title offsets and all title/body weight branches, plus a live Activity contract assertion. This explicitly corrects record 1846's inaccurate “900” parity claim. Tests NOT EXECUTED; Android/JUnit compilation and API 28/35 font raster checks remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

### 第二类专属编号 306｜全局登记 1849

**原始标题：** Match upstream split-title, title-number and title-image layout ordering (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ff3101ee97a7f2a10358d561fde48a6c906d705d`。
- Native title layout now uses the pinned `ChapterTitleParser.split` behavior for chapter-number/title pairs and newline-separated title paragraphs. Number lines copy the already-resolved title paint (including selected custom typeface), override upstream title-number color/size, and apply title-number spacing after the number paragraph.
- Fixed title top spacing to precede standalone title images (not be inserted after them), applied title bottom spacing only when the title block is visible, and attached inline title images to the first non-number line. Highlight ranges are remapped from original title UTF-16 offsets to emitted per-line layout offsets; review-column application is limited to the final visual line of each title paragraph.
- Added split-title paint/spacing, visible-empty/hidden-title spacing, standalone image top spacing, inline image placement after a number line, and coordinator/Activity wiring regressions. Local Kotlin smoke confirmed the pinned title split and source offsets; Android/JUnit tests NOT EXECUTED. No CI/workflow/APK/server/original APK/data action.

### 第二类专属编号 307｜全局登记 1850

**原始标题：** Convert supported inline and embedded CSS into native Spanned styles (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 640e4df9a87cf216525f7b983908afe44baa09d4。
- The CSS cascade previously wrote merged declarations back to style attributes, but Android Html.fromHtml does not translate arbitrary CSS style attributes into spans. Inline CSS without a matching embedded rule was also bypassed by the normalizer early return, silently losing font/color styles.
- Added a CSS wrapper-span bridge on the actual HTML parser path for supported color/background, generic font-family, bold/normal, italic/normal, px/pt/em/% font sizes, underline/line-through and text alignment. Embedded class rules and inline declarations now share the same specificity/important cascade; source-map offsets remain based on original HTML.
- Unsupported layout-affecting declarations, custom @font-face families, pseudo/unsupported selectors and external linked stylesheets fail closed to the existing WebView instead of publishing a visually incorrect native page. Added parser and producer regressions for inline and embedded styles, source-map preservation and native column metadata. Tests NOT EXECUTED; Android/JUnit compilation and API 28/35 rendering remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

### 第二类专属编号 308｜全局登记 1851

**原始标题：** Preserve CSS typeface weight in published native HTML columns (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；基于 main 13a283c5e6d996aa650b3403965846bddc90f191。
- Follow-up through the real HTML producer found that CSS font-weight was applied to TextPaint by the new MetricAffectingSpan bridge, but the immutable Canvas column metadata still derived bold/italic only from StyleSpan. That would measure bold CSS correctly yet draw it as regular text.
- Column metadata now also captures the resolved TextPaint Typeface style, so measurement, immutable page model and Canvas draw agree. Qualified CSS span callbacks through the parser singleton to avoid nested-class scope ambiguity; tightened the producer regression to inspect the actual emitted run. Tests NOT EXECUTED; Android/JUnit compilation and rendering remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

### 第二类专属编号 309｜全局登记 1852

**原始标题：** Complete reverse sibling and empty-element CSS structural selectors (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main e4d03e58b4c743ee437bb634011710c07598d8a6。
- Added a lightweight prepass over normalized HTML tags to compute each element's total sibling count, same-type sibling count and empty-content state before the cascade runs. This keeps the existing linked previous-sibling chain and avoids quadratic sibling copies.
- Native embedded CSS now matches :last-child, :only-child, :nth-last-child(an+b), :last-of-type, :only-of-type, :nth-last-of-type(an+b) and :empty in addition to the previously supported first/nth selectors. Added regressions for last-child, nth-last-child and only-of-type cascade application. Tests NOT EXECUTED; malformed-HTML edge cases and Android/JUnit compilation remain unverified. Pseudo-elements, external stylesheets and broader CSS properties remain fail-closed. No CI/workflow/APK/server/original-app/data action.

### 第二类专属编号 310｜全局登记 1853

**原始标题：** Use native glyph advance for HighlightSpacing clearance on justified lines (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 9cd958d4d40c4df517fe8452434c46dc5cdca076。
- Compared local HighlightSpacing.cellPadding with pinned HighlightSpacing.Cell.padding: upstream subtracts Cell.advance, which prefers metric content width/native paragraph advance and only falls back to measured text. The native port instead subtracted the full column bounds, which can include justification stretch and therefore under-reserve the gap before an adjacent image.
- Changed the clearance calculation to use the same request-scoped native advance helper already used by neighbour traversal. Added a regression with a 100px justified text cell containing a short glyph followed by an image; expected clearance must follow glyph width, not the stretched column. Tests NOT EXECUTED; Android/JUnit and API 35 rendering remain unverified. No CI/workflow/APK/server/original-app/data action.

### 第二类专属编号 311｜全局登记 1854

**原始标题：** Measure metric-highlight advances with the complete styled TextPaint (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 9e76ae8de66ab858911e64c53e0ae6194f1bbcb3。
- Follow-up against pinned HighlightSpacing.Cell.advance found that metric-changing highlights (font size/letter spacing) were measured with only a changed textSize. The native path omitted the active highlight letterSpacing/font paint and used measureText rather than the pinned getTextWidthsCompat per-codepoint advance.
- The metric branch now builds the complete HighlightDraw paint, measures per-codepoint widths, sums the actual run advance and recycles the paint. Added a negative-letter-spacing regression proving the adjacent image receives the larger required clearance. Tests NOT EXECUTED; Android/JUnit and API 35 rendering remain unverified. No CI/workflow/APK/server/original-app/data action.

### 第二类专属编号 312｜全局登记 1855

**原始标题：** Measure inline body images inside the surrounding text paragraph (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main c2f8104bcd2bf38d9965e36f4969f0fa8ca843fb。
- The body producer previously flushed text before each inline image, measured the one-character image placeholder as a standalone paragraph line, then measured the suffix separately. This split an upstream TextChapterLayout/ImageSpan inline run into multiple vertical lines even when the text and image fit together.
- Inline image placeholders now stay in the same measured paragraph invocation as surrounding prefix/suffix text, with per-offset width overrides and a source-position-preserving replacement to ImageColumn after layout. Only true standalone image styles split the paragraph. Added a regression requiring “before + inline image + after” to share a measured line and retain source-map mapping. Tests NOT EXECUTED; Android/JUnit compilation, mixed-image wrapping and real chapter rendering remain unverified. No CI/workflow/APK/server/original-app/data action.

### 第二类专属编号 313｜全局登记 1856

**原始标题：** Avoid double-reserving explicit highlight padding beside images (SOURCE + ANDROID REGRESSION UPDATED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 9f6b8a203a72691b89704850b034c0f20489888a。
- Re-reading the pinned HighlightSpacing explicit branch exposed that explicit reserveTextSpace is already carried by text-column Insets/ReplacementSpan advances; upstream does not run the overlay-only adjacent-image shrink path for that branch. The local port incorrectly skipped this only for HTML cells and could double-reserve plain-text image spacing.
- The adjacent-image residual clearance now runs only for non-explicit overlay/PILL styles. Updated the 1853/1854 regressions to assert native glyph/metric advance through paragraph-edge padding while explicit text padding does not move the image a second time. Tests NOT EXECUTED; Android/JUnit and API 28/35 rendering remain unverified. No CI/workflow/APK/server/original-app/data action.

### 第二类专属编号 314｜全局登记 1857

**原始标题：** Parse embedded CSS rule boundaries without breaking quoted delimiters (SOURCE + ANDROID REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 68b01b09e5b542645e09da2dffddec73690cf3ec。
- The embedded CSS rule regex treated every brace as a rule delimiter and stripped comment markers even inside quoted strings. A valid attribute selector such as `[data-token="a{b}"]` could therefore be split into a malformed selector and lose its style.
- Replaced regex splitting with quote/escape/parenthesis/bracket-aware comment and rule scanning. Malformed/unclosed rule blocks and malformed declarations now fail closed to the existing WebView path instead of publishing a partial native style cascade. Added quoted-brace and malformed-block regressions. Tests NOT EXECUTED; Android/JUnit compilation and real-source CSS fixtures remain unverified.

### 第二类专属编号 315｜全局登记 1858

**原始标题：** Fence native pagination against same-length chapter-content divergence (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 68b01b09e5b542645e09da2dffddec73690cf3ec。
- The live Activity previously checked only UTF-16 length between `ProcessedBookContent.textList.joinToString("\\n")` and `ChapterContent.text` before publishing native source/layout offsets. A same-length but different string could pass and make visible page content disagree with read-aloud, progress and source-map anchors.
- Native publication now requires exact equality after the CRLF/CR normalization used by `ReadAloudTextMap`, while retaining the UTF-16 length checks. Added a source-contract regression proving the content fence runs before Legado model resolution/layout. Tests NOT EXECUTED; no Gradle/CI/APK/device action.

### 第二类专属编号 316｜全局登记 1859

**原始标题：** Support CSS ::before/::after generated text with synthetic source mapping (SOURCE + ANDROID REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 820decc5a5886a99a99588c30927f9406b85b541。
- Embedded CSS pseudo-element selectors were previously rejected. The native parser now supports simple `::before`/`::after` content strings and `attr(name)`, applies supported color/font spans, and marks generated text as synthetic in the UTF-16 source/layout map. Unsupported counters, quotes, void-element pseudo content and unsupported pseudo styles fail closed to WebView.
- Added before/after rendering, attribute-content, style-span and source-map regressions. Tests NOT EXECUTED; Android/JUnit compilation, real book-source fixtures and API 28/35 rendering remain unverified. No CI/workflow/APK/server/original-app/data action.

### 第二类专属编号 317｜全局登记 1860

**原始标题：** Close CSS pseudo-element selector scope and resolver context (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 69d4863d69df672c79e692af09951acbdc3f8585。
- Follow-up review found the pseudo resolver referenced the ancestor chain before its local declaration and the selector parser could accept class suffixes after a pseudo-element. Moved the captured ancestor context before the resolver and made pseudo-elements terminal in their compound; unsupported suffixes continue to fail closed.
- Added a regression for invalid `p::before.extra` selectors. Tests NOT EXECUTED; Android/JUnit compilation and API 28/35 rendering remain unverified. No CI/workflow/APK/server/original-app/data action.

### 第二类专属编号 318｜全局登记 1861

**原始标题：** Load linked chapter stylesheets through the pinned Legado source request context (SOURCE + TESTS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main bf0bf3011dac7330db3d463f69eb7c05e179674d。
- Native HTML layout previously ignored `<link rel="stylesheet">` resources. Added a bounded resolver that fetches them through pinned `AnalyzeUrl` using the actual `BookSource`, `Book`, `BookChapter` and chapter base URL, with shared source headers/cookies and `useWebView=false`; stylesheet order is preserved relative to embedded `<style>` blocks.
- Active screen/all stylesheets are capped at 8 files, 512 KiB each and 2 MiB total, with a 15-second per-request timeout. Missing/failed/unsupported media or resources fail closed to the existing WebView reader; print/alternate/disabled stylesheets are skipped. Added extraction/order/bounds and external-CSS source-map regressions. Tests NOT EXECUTED; authenticated real-source CSS fixtures and API 28/35 rendering remain unverified. No CI/workflow/APK/server/original-app/data action.

### 第二类专属编号 319｜全局登记 1862

**原始标题：** Remove stale fallback that blocked successfully loaded external stylesheets (SOURCE + EXISTING REGRESSION; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 578dfbe262c9d5af28494e1aa1dd11ee05e52dfb。
- Final call-chain review found the old unconditional `html-external-stylesheet-unsupported` gate still rejected every linked stylesheet after the new resolver had successfully fetched it. Removed that stale gate; a linked stylesheet now reaches the native CSS cascade when its source-context response is present, and still fails closed when the resource is missing.
- The external CSS Android regression already asserts the resolved color span and original HTML source offset. Tests NOT EXECUTED; Android/JUnit compilation and authenticated source fixtures remain unverified. No CI/workflow/APK/device action.

### 第二类专属编号 320｜全局登记 1863

**原始标题：** Expand linked-stylesheet @import rules through the same Legado request context (SOURCE + UNIT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main ee3dfdd83a8e015328670ccfe345a1ab7a8ddb9e。
- Linked external CSS now expands top-level `@import url(...)` and quoted imports recursively using the same `AnalyzeUrl` BookSource/Book/BookChapter context, resolving nested relative URLs against the imported stylesheet response URL. Screen/all imports are expanded, print imports are skipped, and unsupported media/syntax fail closed.
- Added quote/comment-aware import parsing plus bounds for depth (4), total CSS files (16), per-file size (512 KiB) and aggregate size (2 MiB); cycles and request failures fail closed to WebView. Embedded `<style>` @import and `@font-face` font loading remain open. Unit regressions added; tests NOT EXECUTED. No CI/workflow/APK/device/server action.

### 第二类专属编号 321｜全局登记 1864

**原始标题：** Resolve embedded CSS imports and source-provided @font-face before native pagination (SOURCE + REGRESSIONS ADDED)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5fcab3a7ecc2fb74ec29e8d800347f2a8071a975`。
- Embedded `<style>` `@import` statements now use the same bounded recursive `AnalyzeUrl` request context as linked stylesheets. Inline stylesheet content is keyed by a stable SHA-256 identity, preserving original document order and source-map offsets; print styles are skipped and unsupported media/syntax fail closed.
- Added source-provided `@font-face` resolution before pagination measurement. Relative font URLs are resolved against the stylesheet response URL; font bytes use the actual BookSource/Book/BookChapter request context and a bounded response stream (4 MiB per font, 8 MiB aggregate, 16 faces, 15-second request timeout). Loaded typefaces are carried in the immutable layout input and applied by the native Spanned measurement/draw path, with request fencing and a bounded source/book/resource/face cache. Missing, malformed or unsupported font resources keep the WebView fallback rather than publishing incorrectly measured native pages.
- Added regressions for inline stylesheet identity/import expansion inputs, relative font URL resolution, @font-face descriptor parsing and URL alternatives, custom Typeface spans and original source-map preservation. No CI/workflow/APK/device/server action.

### 第二类专属编号 322｜全局登记 1865

**原始标题：** Preserve numeric CSS font-weight through native measurement and drawing (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d5c3e2a7d29fd746a3e45d5e1d47b4be03361519`。
- Follow-up through the live CSS span path found that the @font-face loader already parsed 100–900 face descriptors, but the actual CSS-to-Spanned parser accepted only normal/bold/400/700 and reduced every custom face lookup to 400 or 700. Valid rules such as `font-weight:500` and `800` therefore failed closed or selected the wrong face.
- CSS font-weight now retains the numeric 100–900 hundred-step value in the immutable span spec and calls Android's API-28 Typeface weight/italic overload for both custom and system families. The exact requested weight and inherited italic state flow into custom @font-face matching; normal/bold map to 400/700. Unsupported lighter/bolder and nonstandard descriptors remain fail-closed.
- Added Android regression coverage for 500 and 800 custom-font spans, asserting the Typeface weight applied to measurement/draw. Tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/device/server/original-app/data action.

### 第二类专属编号 323｜全局登记 1866

**原始标题：** Preserve CSS letter-spacing in native HTML pagination metrics (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a0ea28ec5583478ae4d38fcb147483e0d4ad02b3`。
- The native CSS span bridge now handles `letter-spacing` values used by real e-book stylesheets: `normal`, unitless zero, signed px/pt lengths and em lengths. Lengths are converted to Android TextPaint's em-based letterSpacing after the active font size is applied, so StaticLayout measurement and the immutable Canvas column snapshot share the same spacing.
- The HTML producer already snapshots letterSpacing into measured column metadata and validates measure/draw paint parity; this change connects the previously rejected CSS property to that live path rather than adding a separate renderer. Added Android regressions for positive px spacing after font-size and negative em spacing. Tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/device/server/original-app/data action.

### 第二类专属编号 324｜全局登记 1867

**原始标题：** Apply source CSS line-height before native page measurement (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `115f361f230468d064c68cb56af6ad1071f7c689`。
- The native CSS span bridge now translates `line-height` values into a LineHeightSpan consumed by Android StaticLayout before page measurement. Supported forms are `normal`, unitless multipliers, percentages, em, px and pt; malformed/negative values remain fail-closed. Relative forms derive their line box from the active font metrics, so same-element font-size changes are reflected in pagination.
- The measured HTML producer already publishes line top/bottom from StaticLayout, so the resulting vertical metrics flow into immutable page columns and Canvas page assembly without a parallel layout path. Added an Android regression asserting a 2× line-height expands the measured line box. Tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/device/server/original-app/data action.

### 第二类专属编号 325｜全局登记 1868

**原始标题：** Bound native CSS metric values before StaticLayout publication (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d7f1abdbc6115b8f6dca81cacad1ad961ab266af`。
- Static review of the newly connected font-size, letter-spacing and line-height spans found that finite but extreme CSS numbers could still overflow TextPaint/StaticLayout metrics or create impractically large line advances. Added a shared 4096 CSS metric-value ceiling and reject out-of-range font-size, signed letter-spacing and nonnegative line-height values through the existing fail-closed native-to-WebView boundary.
- Added Android regressions proving oversized font-size, letter-spacing and line-height declarations do not publish native layout. Tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/device/server/original-app/data action.

### 第二类专属编号 326｜全局登记 1869

**原始标题：** Bound relative CSS font and line metrics to prevent runaway page geometry (SOURCE + ANDROID REGRESSION UPDATED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1aa40c6e3e4352bc6d0fb5e4674f512b853a38c7`。
- Follow-up on record 1868 found that a raw-value ceiling alone still admitted `font-size:4096em`, `line-height:100em` and `letter-spacing:100em`; these are finite but can inflate measured text and page geometry by orders of magnitude. Relative font-size, line-height and letter-spacing scales are now additionally capped at 16× (or ±16em for letter spacing), while absolute px/pt values retain the 4096 authored-value ceiling.
- Extended the Android fail-closed regression with oversized relative values. Tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/device/server/original-app/data action.

### 第二类专属编号 327｜全局登记 1870

**原始标题：** Map CSS super/sub vertical alignment into native baseline spans (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1dc0306aebf28de8893555f648b83de85e0e9020`。
- Added native handling for CSS `vertical-align:super`, `sub` and `baseline`. Super/sub use Android's existing metric-affecting spans, so their baseline shifts are captured by the existing HTML column metric snapshot and carried into native Canvas drawing; baseline is a supported no-op. Unsupported top/middle/bottom/length values remain fail-closed rather than being silently mislaid.
- Added Android regressions for both baseline directions and for unsupported vertical alignment. Tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/device/server/original-app/data action.

### 第二类专属编号 328｜全局登记 1871

**原始标题：** Match CSS @font-face selection order for weight and style (SOURCE + UNIT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `705fab58f05351d51268a45fa1076c326b2ffa34`。
- Rechecking the native font-face selection found a parity gap: choosing the numerically nearest weight can select 700 instead of 900 for a requested 800 when both are present, depending on stylesheet order. Replaced nearest-distance selection with CSS weight matching order for 100–300, 400–500 and 600–900 ranges; an available requested italic/normal style is preferred before weight fallback, then Android applies the requested weight to the selected face.
- Added pure unit regressions for 800 tie-breaking, 500 fallback ordering and italic-style preference. Tests NOT RUN; Android/JUnit compilation and actual font raster behavior remain unverified. No CI/workflow/APK/device/server/original-app/data action.

### 第二类专属编号 329｜全局登记 1872

**原始标题：** Honor ordered CSS font-family fallback lists in native HTML spans (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3e55f88b0421285fdf344ac01197a963c8bd4d04`。
- The native HTML CSS parser previously selected only the first comma-separated `font-family` value. A missing/unloaded custom family therefore rejected the entire native chapter even when a later generic family was valid; commas inside quoted family names were also split incorrectly.
- Added a quote/escape-aware family-list tokenizer and select the first available loaded `@font-face` family or supported generic family in declaration order (including the `system-ui` alias). Malformed lists and lists with no resolvable family remain fail-closed to WebView. This does not fetch additional resources or change user-profile CSS permissions.
- Added Android regressions for a quoted family name containing a comma followed by a valid generic fallback, and for malformed quoted input. Tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/server/device/original-app/data action.

### 第二类专属编号 330｜全局登记 1873

**原始标题：** Preserve quoted comment markers in source @font-face descriptors (SOURCE + UNIT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `33bf43788203048921caa0370ce7362eb35c3ba8`。
- The @font-face parser previously removed comments with a regex, which could delete literal `/*...*/` text inside quoted family names and font URLs. Reused the native parser's quote/escape-aware comment scanner for each font-face descriptor body; malformed unclosed comments remain fail-closed.
- Added a unit regression with comment markers inside both a quoted family name and URL, plus an ordinary removable comment. Tests NOT RUN; Android/JUnit compilation and actual font loading remain unverified. No CI/workflow/APK/device/server/original-app/data action.

### 第二类专属编号 331｜全局登记 1874

**原始标题：** Apply CSS small-caps font features in native HTML columns (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `dbabdf10f76708bba4e06f6269e9a3e8e11c0d40`。
- Added native support for `font-variant:small-caps` and `font-variant-caps:small-caps` by applying the OpenType `smcp` feature through a MetricAffectingSpan. The existing HTML producer already snapshots font-feature settings into measured columns and checks measure/draw parity, so this setting affects actual pagination and Canvas rendering. `normal` resets feature settings; unsupported variant modes remain fail-closed.
- Added Android regressions for both small-caps properties and unsupported all-small-caps. Tests, Android compilation and API 28/35 font rendering NOT RUN. No CI/workflow/APK/device/server/original-app/data action.

### 第二类专属编号 332｜全局登记 1875

**原始标题：** Accept CSS line-height:normal as an explicit native no-op (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `4b6b7020c151578755bc2bd0662b2b305a7749cf`。
- The line-height parser handled numeric and length values but treated `normal` as if no supported property had been parsed. A standalone valid `line-height:normal` therefore produced a null span spec and incorrectly forced the whole chapter to WebView. Added an explicit declaration-presence marker so normal is accepted without adding a LineHeightSpan or changing platform default metrics.
- Added an Android regression asserting no unsupported reason and no extra LineHeightSpan for normal. Tests, Android compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/device/server/original-app/data action.

### 第二类专属编号 333｜全局登记 1876

**原始标题：** Resolve source CSS against the document's first HTML base URL (SOURCE + UNIT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `26b0907910cec4fffbe8a77644402eb50c2892c4`。
- Found a request-context gap in the real external stylesheet path: linked `<link href>`, inline `@import` and inline `@font-face url()` were resolved against the chapter URL even when the source HTML declared a first `<base href>`. The resolver now reads the first nonblank base href in document order, entity-decodes it, resolves it through the same Legado AnalyzeUrl BookSource/Book/BookChapter context, and uses the resulting HTTP(S) URL for linked stylesheets, imports and inline font-face URLs.
- Non-HTTP(S) base schemes fail closed; request-generation checks bracket base resolution. Added unit regressions for first-base selection, HTML entity decoding and scheme rejection. Tests NOT RUN; no CI/workflow/APK/device/server/original-app/data action.

### 第二类专属编号 334｜全局登记 1877

**原始标题：** Route compatible user reader CSS through the live native HTML pagination pipeline (SOURCE + REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0066462f0da6938a9617c842afc58f55b3dafa84`。
- Enabled user-profile CSS is projected from WebView `.reader-root` selectors to isolated `<usehtml>` fragments and carried immutably through Activity → LayoutInputResolver → LayoutInput → Coordinator → ChapterBodyProducer → HtmlLayoutProducer → Spanned parser. Rules merge after source CSS without injecting markup, preserving original UTF-16 source-map offsets; spans participate in StaticLayout measurement and Canvas draw.
- Native profile CSS accepts only text paint/metric properties already supported by the Spanned bridge. Unsupported selectors/declarations, layout-box properties, and mixed/plain-text chapters retain WebView rather than silently dropping styles.
- Added JVM projection/fail-closed tests and Android source-map/style-span regressions. Tests, compilation and API 28/35 rendering NOT RUN. No CI/workflow/APK/server/device/original-app/data action.

### 第二类专属编号 335｜全局登记 1878

**原始标题：** Strengthen the user-CSS live-pipeline contract and keep regression sources compile-safe (TEST SOURCE + CHECKLIST UPDATED; NOT RUN)

- 日期：2026-12-20；基于 main `2178e40483c377b0e25d37b148f597625faf7e33`。
- Corrected the native CSS projection JVM test to use its existing assertion imports and added a cross-layer contract test proving the active profile CSS value reaches the Spanned parser through the real Activity/input/coordinator/body/HTML producer chain.
- Tests and compilation NOT RUN. No CI/workflow/APK/server/device action.

### 第二类专属编号 336｜全局登记 1879

**原始标题：** Project reader wrapper selectors onto the actual <usehtml> fragment tree (SOURCE + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；基于 main `700d858650858b207ec20f5bd171205ca80be971`。
- 原生 source fragment 不包含 WebView 文档合成的 `.reader-root` / `.reader-content` 包装祖先。CSS 投影现在会移除这些包装层，并将 document-root 选择器映射到 fragment 根节点；header/title/footer 由独立标题与布局生产器负责，因此相关选择器 fail closed。
- 当前实现保留在 `ReaderCssDocument.renderNativeRules()`；`ReaderCssDocumentTest` 覆盖 content wrapper 移除、直接子选择器及不支持的 header/title 区域。
- 测试、编译、API 28/35 渲染均 NOT RUN；无 CI/APK/服务器操作。

### 第二类专属编号 337｜全局登记 1880

**原始标题：** Correct whitespace handling when removing synthetic reader wrapper combinators (SOURCE + REGRESSION UPDATED; NOT RUN)

- 日期：2026-12-20；基于 main `533e8846e969b10cf9d276fc748e54bdfc9d1089`。
- 静态复查发现 Kotlin raw string 中的包装层移除正则多转义了一层，导致需要去除空白/组合符的后代选择器无法正确投影。已修正正则，并补充 direct-child selector 回归。
- 当前实现仍位于 `ReaderCssDocument.renderNativeRules()` 的 wrapper selector projection 路径；回归源码位于 `ReaderCssDocumentTest`。
- 测试、编译均 NOT RUN；无 CI/APK/服务器操作。

### 第二类专属编号 338｜全局登记 1881

**原始标题：** Fail closed for reader container rules that cannot be represented without wrapper nodes (SOURCE + REGRESSION UPDATED; NOT RUN)

- 日期：2026-12-20；基于 main `b9189365d6a0d3dd94ecac3dd2b751ba6277fc5f`。
- Further cascade review found that mapping an exact `.reader-content`/document-root rule to universal `*` would apply inherited container styles directly to every nested element and could override nested author styles. Exact container-only selectors now remain on WebView; descendant selectors such as `.reader-content p` still project to the matching source fragment descendants.
- Added a regression for container-only fail-closed behavior. Tests/compile NOT RUN; no CI/workflow/APK/server/device action.

### 第二类专属编号 339｜全局登记 1882

**原始标题：** Match upstream HTML highlight paragraph insets without double-counting page margins (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Compared pinned `TextChapterLayout.highlightLineInsets()` and `setTypeHtml()`: the upstream LeadingMarginSpan reserves only the deficit beyond existing left/right page padding. The native HTML producer previously reserved twice the full edge padding, over-narrowing lines whenever the configured page margins were nonzero. The measured HTML path now carries both viewport margins through the live coordinator/body producer and computes `max(edge-left,0)+max(edge-right,0)`, capped to the available line width.
- Added Android regression coverage for asymmetric margins, margins already larger than the highlight edge, and the width cap. Tests/compile/API 28/35 NOT RUN. No CI/workflow/APK/server/device action.

### 第二类专属编号 340｜全局登记 1883

**原始标题：** Saturate extreme HTML highlight insets without integer overflow (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- The residual left/right HTML highlight inset sum uses Long arithmetic before applying the line-width cap, preventing Int overflow from extreme finite values.
- Added a Float.MAX_VALUE regression. Tests/compile NOT RUN; no CI/workflow/APK/server/device action.

### 第二类专属编号 341｜全局登记 1884

**原始标题：** Reconcile current native-reader open items with already-landed stylesheet/font-provider work (STATUS + CHECKLIST CORRECTION)

- 日期：2026-12-20；核对当前 main 与记录 1864、1876、1877–1883。
- Corrected the concise status summary: linked/external stylesheet resolution and source @font-face/custom font loading are implemented in source; their authenticated fixtures and API 28/35 rendering remain unverified, not unimplemented. Current open work is narrowed to advanced pseudo rules, broader CSS/layout-box parity, mixed/plain user-profile CSS, local EPUB/MOBI/PDF/SVG decode E2E, title-image/custom-font raster parity, ZhLayout metric/padding and remaining HighlightSpacing combinations.
- No code, CI, workflow, build/APK, server or device action.

### 第二类专属编号 342｜全局登记 1885

**原始标题：** Preserve supported font-variant-caps in saved reader CSS profiles (SOURCE + JVM REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；基于 main `af60eef088874c5154d7f5cf03dc44ebfdcf6569`。
- The native HTML span parser already supports `font-variant-caps: small-caps`, but the saved-profile sanitizer omitted the property and removed it before the native bridge. Added it to the shared CSS profile allowlist so WebView rendering and native profile projection retain the same supported declaration.
- Added a JVM projection regression. Tests/compile NOT RUN; no CI/workflow/APK/server/device action.

### 第二类专属编号 343｜全局登记 1886

**原始标题：** 修复原生阅读器图片请求作用域并闭合 SVG 回退调用链（SOURCE + JVM CONTRACT REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `fb2338f876ec6a7774139c3b1237a82b8ed41ff0`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 根因：`requestImage(url)` 的异步 Glide 回调引用了方法作用域之外的 `cachedFile` 与 `column`，但两者原先在目标对象之后/其他方法上下文中定义，SVG 解码尺寸和缓存文件并未与请求绑定；该实现存在编译级错误。
- 修复：页面请求保留去重后的不可变 `LegadoPageImageColumn`；请求开始时捕获该列的尺寸与书籍作用域缓存文件，再创建 Glide target；SVG 失败回退只使用同一列尺寸和同一缓存文件；保留 sourceId、request generation、View detach 清理与 Glide source-origin 选项。真实 `SourceBookActivity → BookHelp.getImage → setImageFileResolver → ReaderView` 调用链无需旁路。
- 更新 reader contract regression，锁定列上下文传递、缓存文件先于异步 target 捕获、尺寸绑定及按 source 去重。
- 测试、编译、API 28/35 和真实 EPUB/PDF/MOBI/SVG 章节验收均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

### 第二类专属编号 344｜全局登记 1887

**原始标题：** 修复无测量尺寸 SVG 图片回退的空值调用链（SOURCE + JVM CONTRACT REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `930439c8815082c299567d4070cd1eecbe2538b1`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`LegadoPageImageColumn.imageSize` 按模型契约允许为 null（例如 HTML/本地图片尺寸无法预先解析）；1886 的 SVG 失败回退却直接读取 `imageSize.widthPx/heightPx`，仍有 Kotlin 可空类型编译错误，并会阻断这类图片的回退。
- 修复：SVG 回退在同一书籍缓存文件上读取 SVG intrinsic size；测量尺寸存在时按测量宽高约束栅格化，缺失时使用 intrinsic 宽度并保持原始纵横比；无效/不可读尺寸安全返回 null，不伪造尺寸。Glide 正常解码、sourceId/request-generation fencing 和 detach 清理不变。
- 回归契约覆盖 nullable imageSize、intrinsic-size fallback 与 fail-closed；测试/编译/API 28/35/真实书籍 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

### 第二类专属编号 345｜全局登记 1888

**原始标题：** 闭合 Glide 成功图片的资源所有权与 View 生命周期（SOURCE + JVM CONTRACT REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `291fbdb6bd7b1c4ac40a80cd3dfed55bfa5bf590`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Glide `CustomTarget` 在 `onResourceReady` 后仍持有解码资源，旧实现立即从 `targets` 移除 target，导致后续翻页/切章/Activity detach 时 `clearImageRequests()` 无法清理已成功的请求，资源所有权脱离 View 生命周期。
- 修复：成功回调先复制为阅读器 LRU 独立持有的 ARGB_8888 bitmap，再从 target 集合移除并显式 Glide.clear；clear 回调发生在 LRU put 前，避免误删新缓存。复制失败时保留 target 在受管集合中，使既有清理路径仍可释放原资源。失败/SVG 回退及请求代次逻辑保持不变。
- 增加成功资源复制、clear 顺序和失败复制保留受管 target 的 contract regression。测试/编译/API 28/35/真实章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

### 第二类专属编号 346｜全局登记 1889

**原始标题：** 保留普通翻页间的图片缓存并限定完整清理生命周期（SOURCE + JVM CONTRACT REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `9897dacad923ef7f8d690b78eaa2c074af023a73`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 根因：普通分页调用 `setPage()` 时默认执行 `clearImageRequests()`，同时递增请求代次、取消所有未完成图片请求并清空 8 MiB LRU；因此已解码图片在翻页后无法复用，跨页图片和预取请求也会被无谓取消。
- 修复：移除普通页面导航对整组图片资源的清理；当前章节内的请求继续受同一 request generation 管理，LRU 继续跨页复用。完整清理仍保留在 `clearChapter()` 和 `onDetachedFromWindow()`，章节身份/生命周期边界不变。
- 新增 contract regression，约束普通 `setPage` 不清空缓存/请求，同时章节清理和 View detach 仍执行完整清理。测试、编译、API 28/35 和真实图片章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

### 第二类专属编号 347｜全局登记 1890

**原始标题：** 去重 SVG 回退任务并保护跨章节同 URL 的任务所有权（SOURCE + JVM CONTRACT REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `2c84a49f14cca9d9347f9c955665635d06f49014`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 根因：Glide 失败后启动的 SVG 解码任务没有在请求入口去重；滚动/预取再次遇到同一图片时会重复发起 Glide。任务完成/取消时按 URL 无条件删除 map 项，还可能误删新章节同 URL 的新任务，导致新任务脱离章节清理集合。
- 修复：请求入口将已登记的 SVG fallback 视为同一 URL 的在途请求；fallback 使用 LAZY 启动，先登记后运行；finally 仅在 map 仍指向自身 Job 时移除，保证取消、异常、成功均收尾且旧章节不能移除新章节任务。
- 新增 contract regression 覆盖 fallback 去重、先登记后启动和 Job 身份保护。测试、编译、API 28/35 和真实 SVG 章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

### 第二类专属编号 348｜全局登记 1891

**原始标题：** 使用 HTML 解析器同源规则收集正文图片尺寸输入（SOURCE + ANDROID REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `4c9f00375303e42380deeedc04c46487717ce376`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 根因：Activity 在布局输入解析前仅用双引号正则提取 `<img src="...">`；实际 HTML Spanned parser 支持单引号、无引号、大小写不敏感及实体解码。格式合法但非双引号的图片因此未进入 ImageProvider 尺寸解析，随后 HTML ImageGetter 只能得到 1px 透明占位尺寸，破坏真实图片排版。
- 修复：在实际 parser 内新增同源 `collectImageSources`，沿用相同的 tag-end、attribute、entity-decoding 规则，忽略注释/script/style 内容；SourceBookActivity 的真实图片尺寸输入链改用该收集器，标题图仍单独纳入。
- 新增 Android regression 覆盖单双引号、无引号、实体解码、注释/script/style 排除和去重。测试、编译、API 28/35 和真实 HTML 图片章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

### 第二类专属编号 349｜全局登记 1892

**原始标题：** Glide 解码失败时回退到固定上游 ImageProvider（SOURCE + JVM CONTRACT REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `a27681c5c263a161b7d59e07ed6320bb5c8ea4af`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：原生 Canvas reader 的 Glide `onLoadFailed` 只尝试缓存 SVG；非 SVG 的损坏/不支持图片会从 target 集合移除后直接留白。固定上游 `ImageColumn.draw` 始终调用 `ImageProvider.getImage(book, src, columnWidth, lineHeight)`，其解码失败会返回 Legado 的错误图片占位。
- 修复：SourceBookActivity 将真实 `Book` 作用域的 `ImageProvider.getImage` 注入 ReaderView；请求遍历保留所属测量行高度，Glide 失败后在 IO 线程按列宽/行高调用上游 provider，将返回 bitmap 复制为阅读器独立资源后写入同一 LRU。request-generation、LAZY fallback Job 登记/身份清理、SVG intrinsic fallback、章节清理和 View detach 生命周期保持不变。
- 新增 reader contract regression，覆盖 Activity→View 注入、列宽/行高、IO 解码、独立 bitmap 复制及请求代次/Job 清理。测试、编译、API 28/35 和真实 EPUB/PDF/MOBI/SVG 章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

### 第二类专属编号 350｜全局登记 1893

**原始标题：** 高亮邻接间距不再压缩图片列宽（SOURCE + ANDROID REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `813d90d6b8e20e3d74e1725033be33f1407f8676`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：本地 `LegadoPageHighlightSpacing.reserveAdjacentImage` 通过缩短 ImageColumn 的 start/end 来腾出高亮间距；固定上游 `HighlightSpacing` 将相邻图片 Insets 合并为最大 before/after，随后以原 contentWidth 保留完整图片列宽，不能把图片横向压扁。多段高亮邻接同一图片时，逐次修改还会累积缩窄。
- 修复：改为按 (line,column) 聚合最大 before inset，在所有高亮 run 计算完成后整体平移图片列的 start/end，保持原宽度和纵横比；图片位于高亮文字之前时不再错误缩窄图片。UTF-16 位置、点击范围和图片源不变。
- 新增 Android regression 覆盖图片宽度保留、多个高亮 run 取最大间距而非累加、图片前后两种邻接方向。测试、编译、API 28/35 和真实图片章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

### 第二类专属编号 351｜全局登记 1894

**原始标题：** 将书源身份与图片解码模式纳入 Glide 磁盘缓存键（SOURCE + ANDROID REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `62a0c280ead2723d513e3539b8d63be03db6e375`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：SharedGlideUrlModelLoader 的 `sourceOriginOption` 和 `mangaOption` 使用 Glide memory-only Option，但 fetcher 的 source key 仅为 `ObjectKey(model)`。同 URL 在不同书源下可能走不同 ReadingEngine 请求/图片解密路径，磁盘数据缓存却仍共享同一键。
- 修复：新增稳定的 `SharedGlideUrlCacheKey`，保留 GlideUrl 自身 URL/headers 摘要，并把 sourceOrigin 的 null/非 null、UTF-8 长度和值，以及 manga 解码模式纳入磁盘 key；请求 fetcher 继续使用同一份已解析 options，避免缓存身份与实际 transport 分叉。
- 新增 Android regression，验证同 URL 不同 sourceOrigin、同 source 不同 manga mode 得到不同 source key。测试、编译、API 28/35 和真实跨书源图片 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

### 第二类专属编号 352｜全局登记 1895

**原始标题：** 固定漫画图片请求上下文并合并重复的 Reader detach 清理（SOURCE + REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `55b327f7e7cc51e8f19b0bb6323e0dd443c77216`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：漫画 Glide 请求在 fetcher 执行时才读取全局 `MangaImageContext`。如果阅读器在请求排队期间切换漫画书籍，旧 URL 可能使用新书的 Book/BookSource 进行 AnalyzeUrl 和 ImageUtils.decode，缓存身份也无法区分同源不同书的书籍级解密结果。
- 修复一：在 `buildLoadData` 时原子捕获 Book/BookSource snapshot，将 bookUrl、source key 纳入 Glide source/disk cache key，并将同一 snapshot 传给 fetcher；请求解析、限速、cookie 和解密始终使用该请求所属上下文，不再在异步执行时读取可变全局状态。
- 根因二：`LegadoPageReaderView` 存在两个同签名 `onDetachedFromWindow` override，属于 Kotlin 编译级重复声明；较早的 override 还会遗漏模拟页 bitmap 与 review icon bitmap 清理。
- 修复二：删除不完整重复 override，保留统一 detach 清理路径；新增 contract regression 锁定唯一 override 及图片请求、模拟页和 review bitmap 的生命周期清理。新增 Android regression：锁定同 URL 不同漫画 Book 的 cache key 隔离，并直接构造 fetcher、在异步请求启动前切换全局 MangaImageContext，验证实际 HTTP source/header 仍来自创建请求时捕获的 Book/BookSource。
- 源码与回归测试已写入 main；Gradle/JUnit/Android 编译、API 28/35 和真实跨书漫画图片 E2E 均 NOT RUN。未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

### 第二类专属编号 353｜全局登记 1896

**原始标题：** 允许无原始尺寸的 HTML TEXT 行内图片进入原生分页（SOURCE + ANDROID REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `f0edd4dcaee4bae64df6571d7339a6f2bdd0bde6`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：HTML Spanned parser 在尺寸缺失时给 ImageSpan 1px 透明 Drawable；布局生产器又在判断 inline/TEXT 之前强制要求原始尺寸，导致本应由行内文本占位宽度承载的 TEXT 图片直接退出原生分页。固定上游 TextChapterLayout 将 HTML ImageSpan 作为行内 ImageColumn，列宽来自 StaticLayout 字符测量；ImageColumn 绘制时再按列宽/行高调用 ImageProvider，不要求 ImageColumn 持有图片原始尺寸。
- 修复：解析 HTML 时为无尺寸 ImageSpan 提供基于当前 TextPaint 的占位字形宽度和字体行高；TEXT 图片在缺少 intrinsic size 时仍生成 nullable-imageSize 的行内 ImageColumn，沿用现有 source map、点击命中、阅读进度/朗读位置和 reader 图片请求链。非行内/独立图片仍要求真实尺寸，缺失时继续 fail-closed 到 WebView，不伪造尺寸。
- 新增 Android instrumentation regression：覆盖无尺寸 HTML TEXT 图片仍发布原生行内图片列、列宽等于测量占位字形、click/source-map 保留；并覆盖无尺寸 standalone 图片仍拒绝原生分页。测试/编译/API 28/35/真实章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

### 第二类专属编号 354｜全局登记 1897

**原始标题：** 统一标题 TEXT 图片与正文的占位列宽（SOURCE + ANDROID REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `2318cdf63f55d07eeb9c8a847a63b25ebd7f1908`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：正文行内图片统一使用 `measureText("袮") * 1.5556` 作为 pinned `reviewCharWidth`；标题行内图片却按实际 placeholder glyph 测量再乘 1.5556。对 `TEXT` 标题图片占位符 `꧁`，这会产生与正文及上游 `getTextWidthsCompat(..., reviewCharWidth)` 不一致的列宽，影响标题换行、对齐和图片绘制/点击命中几何。
- 修复：将占位宽度比例提取为共享常量；标题和正文统一基于 `袮` 的字宽计算 reviewCharWidth，保留 UTF-16 一格占位、图片源和 click 行为。
- 新增 Android instrumentation assertion，锁定 `TEXT` 标题图片列宽与共享 pinned reviewCharWidth 一致。未运行测试/编译/API 28/35；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

### 第二类专属编号 355｜全局登记 1898

**原始标题：** 原生分页支持 CSS 计数器与引号伪元素内容（SOURCE + ANDROID REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `1126baca0cbdde8689cf60479bb50681fab82f90`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：原生 HTML CSS 规范化器只接受伪元素字符串与 `attr()`，对电子书常见的 `counter()`、`counters()`、`open-quote/close-quote` 直接回退 WebView；计数声明也会被错误送入文本样式解析。
- 修复：按元素维护嵌套 counter/quote scope；支持 counter-reset/increment、counter()/counters()、decimal/leading-zero、alpha/latin、Roman 样式，以及可配置嵌套 quotes、open/close/no-open/no-close-quote；延迟生成 `::after` 内容，确保读取子树结束后的计数和引号深度，并固定伪元素选择器的祖先快照。非法声明、未知计数样式和不支持语法仍 fail-closed。
- 新增 Android 回归覆盖项目递增、嵌套 counter scope、可配置及嵌套引号顺序。测试/编译/API 28/35/真实书源章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

### 第二类专属编号 356｜全局登记 1899

**原始标题：** 原生分页支持伪元素计数器声明（SOURCE + ANDROID REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `ac8f6b6dea890427d8aa5ac762820eed98469f62`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：1898 已支持元素级 `counter-reset/increment` 与伪元素 `counter()/counters()` 内容，但 `::before/::after` 自身的 `counter-increment`、`counter-reset`、`counter-set`、`quotes` 仍被当作视觉 CSS 声明送入 Span parser，导致常见 `li::before { counter-increment: list-item; content: counter(list-item) }` 无法进入原生分页。
- 修复：伪元素生成时建立独立 counter/quote scope；按 reset → increment → set 顺序执行声明，increment/set 更新最近可见的已有计数器，reset 留在伪元素局部 scope；`::before` 在子节点前执行，延迟的 `::after` 在子树结束后执行。上述结构声明不再进入视觉 Span parser；元素本身也复用同一 counter 执行逻辑，并补齐 `counter-set`。
- 新增 Android 回归覆盖伪元素 before 兄弟递增、after 子树结束时递增、counter-set 最近作用域更新及伪元素局部 reset。测试/编译/API 28/35/真实书源章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

### 第二类专属编号 357｜全局登记 1900

**原始标题：** 原生分页接通绝对单位 text-indent（SOURCE + ANDROID/JVM REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `a2aab4eb97694034fa8a18d746302facf41fa051`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：用户 CSS 保存层已允许 `text-indent`，但原生 CSS 投影的属性白名单漏掉它，HTML Span parser 也未实现；因此带段首缩进的 CSS profile 会整条回退 WebView，源 CSS 也无法生成原生布局。
- 修复：原生 CSS 投影现在允许绝对 `px/pt/0` `text-indent`；HTML Spanned parser 将其转换为 density-aware `LeadingMarginSpan.Standard(firstLine, 0)`，只影响段落首行并保持源文本 UTF-16/source-map offsets 不变。仅对块级元素应用；相对 `em/%` 和行内元素仍 fail-closed，避免猜测继承字体度量或错误缩进整段。其它布局盒属性仍留在 WebView。
- 新增 Android regression 覆盖 px/pt、首行与后续行缩进、相对单位和行内元素 fail-closed；JVM contract regression 覆盖 profile 投影。测试/编译/API 28/35/真实章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

### 第二类专属编号 358｜全局登记 1901

**原始标题：** 修正 text-indent 原生投影的正则转义（SOURCE REVIEW FIX; REGRESSION ALREADY PRESENT; NOT RUN）

- 日期：2026-12-20；基于 main `50921a85d06b0b7258236aee702465d1eebafda2`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复查发现：1900 的 native CSS profile 值校验正则在 Kotlin raw string 中多转义了一层，导致合法的 `12px/9pt` 也会被拒绝，虽然 Spanned parser 已具备对应测量实现。
- 修复：将小数点转义改为正则所需的单层转义；既有 JVM regression 已直接断言 `text-indent: 12px` 通过、`2em` 拒绝。未运行测试/编译/API 28/35/真实章节 E2E；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。


### 第二类专属编号 359｜全局登记 1903

**原始标题：** 原生高亮间距补齐前置图片 after-inset 并对溢出安全回退（SOURCE + ANDROID REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-21；基于 main `ee9f1e92fa6314dbcfbf22fe2ef704d866369ace`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `HighlightSpacing.resolve` 会同时向高亮 run 前后搜索最近的 ImageColumn，并分别写入 `Insets.after/before`；本地实现此前只处理高亮 run 后方的图片，前方图片没有 trailing clearance，不能完整复现相邻图片的双向间距。
- 修复：新增前向图片扫描与 after-inset；图片自身宽度和 UTF-16 占位不变，只平移其后的实测列；before-inset 同样平移图片及后续列。将最大行宽作为不可变输入，若额外间距导致列越界或遇到无法平移的列类型，返回明确 unsupportedReason，由真实 coordinator 放弃原生发布并保留 WebView 回退。
- 新增 Android 回归：覆盖前置图片保持原始宽度、后续文字列获得间距、UTF-16 范围不变，以及间距溢出时 fail-closed。测试/编译/API 28/35/真实章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。


## 待核对边界

- 601–1901 中未在现存来源找到逐条正文的编号保持空白，不推断为历史上绝对不存在。
- 1897–1901 已纳入本次顺序核对，不再作为提前预分类；以上编号依次分配。
- 来源中的重复全局编号以一个全局号归档，重复标题及各自内容均保留并注明，不重复分配类别专属编号。




# 第二类专属编号 793｜将 MathML mfenced 自定义括号与分隔符迁入 Canvas

- 日期：2026-12-28；基线 main：`34fdc7903528ba008ce046b790be7e361fa1327f`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 旧阅读器差异：WebView/浏览器按 MathML `mfenced` 的 `open`、`close`、`separators` 属性呈现公式；新 Canvas 已支持默认圆括号与逗号，但把任意 `mfenced` 属性拒绝为 unsupported，导致方括号、花括号及自定义分隔公式仍回退 WebView。
- 生产迁移：MathML HTML5 tracked prepass 对 `open/close/separators` 做属性白名单和有界校验（每项最多 8 个 UTF-16 单元、拒绝控制字符与代理项；分隔符忽略空白）；将每个活动 mfenced 配置按 DOM 顺序传递给 TagHandler。TagHandler 在现有 MathMlGeneratedSpan/source-map synthetic anchor 路径生成自定义开/闭符号与分隔符，分隔符按 MathML 规则逐项消费，超出配置长度时重复最后一个分隔符。空字符串可显式抑制对应符号；未知属性、超限或控制字符仍 fail-closed。
- 兼容边界：不改变 HTML 源长度、章节 UTF-16 位置、分页测量或 Canvas 绘制契约；复杂二维 MathML、未支持属性与 CSS cascade 仍保留 WebView fallback。旧阅读器主体与 fallback 不删除。
- 回归源码：扩展 Android parser instrumentation，覆盖自定义开闭符号、分隔符序列/末项重复、source-map anchor 与超长属性拒绝。源码已补，未运行。
- 验证：Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/CI/APK NOT RUN；未访问服务器、未修改 workflow、未触碰原始 APK/数据。


# 第二类专属编号 794｜合并 inline SVG 的 title 与 desc 无障碍描述

- 安全 inline SVG 的预处理原先使用首个 `title, desc` 作为图片 alt；当 SVG 同时有 title 与 desc 时只保留 title，丢失描述信息。
- 生产链现在按 title→desc 顺序读取首个直接子节点的非空文本并合并为 alt，沿用 ImageColumn 与 ReaderView TalkBack 虚拟节点。
- Android parser instrumentation 覆盖 title+desc 合并和 desc-only；未运行验证。旧 WebView fallback 保留。
