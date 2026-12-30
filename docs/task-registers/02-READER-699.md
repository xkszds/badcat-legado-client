# 第二类专属编号 699｜拒绝空 MathML token 导致的原生内容丢失

- 日期：2026-12-27；基线 main：`c138d3dfb80cdbb62c635eb879356cfb6f7d928d`；承接任务698；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游边界：固定上游正文 HTML 仍由 Android Spanned/StaticLayout 测量并由 TextHtmlColumn 绘制；没有独立 MathML 空 token 修复或二维公式布局层。本任务只收紧 Badcat 已接入的安全 MathML token 子集，不改变章节数据契约。
- 缺口：HTML/Spanned 转换会使空 MathML token 不产生任何字符；原 parser 允许空 `mi/mn/mo/mtext/ms`，因此 malformed `mfrac/msup/msub/msqrt/mrow` 可能在原生布局中静默丢失操作数，生成看似完整但语义残缺的公式。
- 修复：活动 token 元素必须有文本节点且不得包含子元素；`mrow` 必须至少有一个非空 token；`msup/msub` 的两个 token 操作数都必须非空；`mfrac` 两个直接/分组操作数分别必须有实际内容；`msqrt` 至少必须含一个非空表达式 token。合法 `mtext` 内部空白仍可保留，但不能单独充当空分数/根式操作数。所有拒绝继续使用既有 `html-mathml-inline-unsupported` fail-closed 路径，按需回退 WebView。
- 回归源码：Android parser instrumentation 覆盖分子/分母/分组 token/根式/上下标/mrow 空 token，以及 whitespace-only mtext 作为唯一操作数；JVM contract 锁定非空 token/mrow 门禁。未运行测试。
- 影响边界：不改变合法公式输出、source-map synthetic anchors、原始 UTF-16 坐标、Canvas 测量和 WebView fallback；不增加 MathML 标签或宣称二维排版完成。
- 验证边界：静态 diff、调用链和固定上游契约复核；Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体和 WebView fallback 保留。
