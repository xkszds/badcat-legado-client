# 第二类专属编号 454｜修复 HTML 锚点属性解析的 Kotlin 正则转义

- 日期：2026-12-24；基于 main `c49672a6ea8cec060e69d5f35583752ad58b763c`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 453。
- 根因：复核 453 的 parser 链时发现 `LegadoPageHtmlSpannedParser.attribute()` 的普通 Kotlin 字符串把正则空白类写成未转义的 `\s`，包括属性赋值两侧空白及未加引号值分支；Kotlin 编译器会把它视为非法字符串转义，导致该 parser 源文件无法编译，453 的锚点功能无法进入可执行状态。
- 修复：将普通字符串中的正则反斜杠正确转义为 `\\s`，保留原有双/单引号及无引号属性值匹配语义；未改变 HTML 解析、source map 或 Canvas 跳转行为。
- 回归：新增 Android instrumentation，覆盖 `id = unquoted` 与 `name = 'legacy'` 两种带等号空白的锚点属性，并断言锚点仍映射到对应正文 UTF-16 source offset。复核同文件其余正则空白类均处于 Kotlin raw string 或已正确转义的普通字符串中。
- 上游边界：固定上游 `TextChapterLayout` 继续负责 HTML 正文分块/排版契约；本次是 Badcat parser 的 Kotlin 源码编译修复，不改变 pinned 上游分页或 HTML 语义。
- 状态：生产代码、回归源码、第二类索引、quick-start 与专属任务登记同步；完成静态源码复核。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。WebView fallback 保留。下一条第二类专属编号 455。
