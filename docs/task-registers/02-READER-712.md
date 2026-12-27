# 第二类专属编号 712｜MathML mspace 保留 nobreak 换行约束

- 日期：2026-12-27；基线 main：fcebbe3c8dd235712201720b90342708d0226420；承接任务711；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游边界：固定上游 `TextChapterLayout` 将 HTML 解析为 Spanned，由 StaticLayout 测量后交给 Canvas；上游没有 MathML 专用排版器。本项只补齐可由 Android 文本布局原生表达的 MathML 空间换行约束。
- 缺口：任务707–711已将 mspace width/height/depth 接入 ReplacementSpan/StaticLayout/Canvas 测量链，但只生成 U+200B 零宽断行标记；MathML `linebreak="nobreak"` 若仍使用该标记，会错误地允许在 mspace 处换行。
- 修复：mspace allowlist 增加 `linebreak` 属性；省略或 `auto` 继续使用 U+200B 自动断行机会，`nobreak` 在 ReplacementSpan 空间 marker 两侧各插入一个 U+2060 WORD JOINER。Android `MeasuredParagraph` 会把 ReplacementSpan 覆盖的字符替换为 U+FFFC 再送入 line breaker，因此 WORD JOINER 必须留在 span 外；中心 U+200B 独立持有 MathMlSpaceSpan。原宽高深测量、源 UTF-16 anchor、TagSoup 自闭合 opening callback 和 Canvas measured columns 不变。拒绝 `newline`、`goodbreak`、`badbreak` 及未知值。
- 回归源码：Android parser 覆盖 nobreak marker、真实 advance、源标签 anchor 和不支持模式 fail-closed；producer 覆盖 WORD JOINER 作为带真实间距的 measured Canvas column；JVM contract 锁定 no-break marker 与受限模式门禁。
- 边界：仅支持 auto/nobreak；不实现 forced newline 或 good/bad break priority。旧阅读器主体和按需 WebView fallback 保留。
- 验证：仅静态源码、固定上游和回归源码审查；未运行 Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：713。
