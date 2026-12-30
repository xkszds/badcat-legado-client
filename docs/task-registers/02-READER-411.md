# 第二类专属编号 411｜原生段首标点悬挂设置接入正文分页

- 日期：2026-12-23；基于 main `62299c9660c2efaa25d52631f7754bda3a0788cb`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `TextChapterLayout` 从 `ReadBookConfig.hangingPunctuation`、实际段落缩进和 `HangingPunctuationRule` 计算段首引号悬挂宽度，再同时交给 `ZhLayout` 首行容量和 `LineColumnLayout` 列坐标；原生正文链未捕获该开关，段落 producer 的 hanging 参数始终为默认 0，导致原生分页忽略用户设置。
- 修复：Activity 在请求快照中捕获开关与本章实际缩进文本；Coordinator、BodyProducer 将二者传入每段 ParagraphProducer。按 pinned 引号集合与首个强方向字符 RTL 门禁计算实际悬挂宽度；ZhLayout 使用首行额外容量，StaticLayout 使用 pinned 的扩展布局宽度与 right indents；自然/两端对齐列都使用同一悬挂宽度，保持标点列命中区域与正文起点一致。
- 回归：新增 Activity→Coordinator→Body→Paragraph 调用链契约；新增 Android instrumentation 覆盖 ZhLayout/StaticLayout 的悬挂列坐标、正文起点、首行容量、UTF-16 文本保持，以及 RTL/无缩进拒绝悬挂。
- 上游边界：仅复现 pinned `TextChapterLayout.hangingPunctuationWidth`、`HangingPunctuationRule`、`HangingLineWidth` 与 `LineColumnLayout.hangingWidth/natural/justifiedFirst` 的正文路径；不改变 HTML 段落、标题、书源 WebView 或 CSS fail-closed 行为。
- 验证：已完成源码调用链静态复查；Gradle/JUnit/Android instrumentation/API 28/35/第一层 CI 未运行（本轮未启动验证）；未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。旧 WebView fallback 保留，第二层八大类验收未启动。
