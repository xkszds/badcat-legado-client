# 第二类专属编号 703｜将受限 mrow 复合表达式接入 MathML 上下标 base

- 日期：2026-12-27；基线 main：e70f3223b77859ba23786fbc81298a169de2314e；承接任务702；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游边界：固定上游 TextChapterLayout.kt 仍将 HTML 交给 Android Spanned/StaticLayout 测量，TextHtmlColumn.kt 负责 measured text column 绘制；没有 MathML 专用二维公式排版器。本地只扩展既有 SuperscriptSpan/SubscriptSpan 度量链，不改变 Legado 章节/分页契约。
- 缺口：任务696/701的 msup/msub/mover/munder 只接受两个直接 token；当指数/下标/over/under 的 base 是合法单层 mrow（例如 (x+y)^2）时，整个 MathML root 被拒绝并回退 WebView。TagHandler 已能按第二个直接子节点的真实 Spanned 范围应用 script span，因此无需新增 renderer。
- 修复：增加严格的 validScriptBase：base 仅允许非空直接 token 或单层 mrow，mrow 内只允许非空 token、无属性、无非空直接文本；script 仍必须是第二个直接非空 token。mover/munder 的第二 token 仍拒绝 mo accent glyph，避免将二维 accent 伪装成普通上下标。TagHandler 只在 script parent 的第一个直接 operand 是 mrow 时生成括号，输出如 (x+y)2 / (a+b)i；script span 仍只覆盖第二个 token。
- 生产调用链：HTML5 tracked MathML tree/source ranges → script-base allowlist → TagHandler mrow frame + grouping MathMlGeneratedSpan → 第二直接 token SuperscriptSpan/SubscriptSpan → StaticLayout metrics → measured column baselineShiftPx → ReaderView Canvas；源 token UTF-16 映射不变。
- 回归源码：Android parser instrumentation 覆盖 msup/msub 分组 base、源 token 映射、script-only span 和 nested mrow/structured base/script-side mrow fail-closed；HTML producer instrumentation 验证 base 保持零 baseline shift、第二 token 进入上/下标度量；JVM contract 同步固定 MathML allowlist 与 grouped-base 生产门禁。
- Gradle 依赖审计：没有发现旧阅读器专属且可安全删除的第三方库。WebView 是 Android 平台 API；androidx.webkit 仍由 WebSettingsExtensions 使用；Glide 与 AndroidSVG 仍服务原生图片/SVG 路径，Jsoup 仍服务 HTML5/source-map 解析，RecyclerView 仍服务非阅读器 UI。未删除或替换这些共享依赖；本次不需要改动 Gradle 声明。
- 边界：只支持一层 token-only mrow base；嵌套 mrow、mrow 内结构化表达式、属性/多余直接文本、script 侧 mrow、mo accent 及二维 over/under 继续 fail-closed 到按需 WebView。未宣称完整 MathML 或旧 WebView 退役。
- 验证：仅静态源码、固定上游、生产调用链与回归源码审查；Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK 均 NOT RUN。未修改 workflow、未触发/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 旧阅读器主体和按需 WebView fallback 保留。下一条第二类专属编号：704。
