# 第二类专属编号 698｜安全 MathML indexed root（mroot）线性语义接入 Canvas

- 日期：2026-12-27；基线 main：`8af287d19fdee0431b7dec9588b384ff79b3ebb9`；承接任务697；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游边界：固定上游 `TextChapterLayout` 仍以 Android Spanned/StaticLayout 测量 HTML 文本列，`TextHtmlColumn` 逐列绘制；没有可直接复用的二维 indexed-root MathML renderer。此任务不伪称二维根号指数排版已完成。
- 实现：活动 MathML allowlist 增加 `mroot`，仅接受恰好两个操作数：radicand 在前、index 在后；每个操作数只允许直接 token 或单层 mrow（mrow 内只允许非空 token），拒绝空操作数、额外子节点、嵌套表达式、属性和其它未知结构。原生线性文本明确输出 `root(radicand,index)`，不把指数错误地画成普通基线文本，也不伪造二维根号上标。
- 生产调用链：HTML5 tracked tree/source ranges → MathML allowlist → TagSoup TagHandler 生成 `root(`、逗号和 `)` → Spanned/StaticLayout → measured HTML columns → ReaderView Canvas。生成文本使用现有 `MathMlGeneratedSpan` 和 source-map synthetic anchors；radicand/index 的原始 UTF-16 source→layout 映射保持精确。
- 回归源码：Android parser instrumentation 覆盖直接/分组 radicand、index、prefix/separator/suffix source anchors，以及缺失/多余/空/嵌套操作数 fallback；HTML producer instrumentation 覆盖完整线性表示进入 measured columns；JVM contract 锁定 allowlist 与生产接线。
- 呈现边界：这是可读的线性语义表示，不是 MathML 原生二维 indexed radical；二维根号横线/指数定位、多层嵌套、munder/mover、矩阵/表格、CSS cascade 仍 fail-closed 到按需 WebView。
- 验证边界：仅静态源码、diff、生产调用链及固定上游契约审查；Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未启动/取消 CI、未构建 APK、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体和 WebView fallback 保留。
