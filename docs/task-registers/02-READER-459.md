# 第二类专属编号 459｜按 CSS media-type 语义忽略非屏幕媒体类型

- 日期：2026-12-24；基于 main 80ff1f74236c813f2614e605e873b85328d81402；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接 456–458。
- 真实缺口：共享 classifyScreenMedia() 已支持 screen/all/print 与部分否定媒体类型，但把 speech、projection 等语法上简单有效、在 screen 环境必然不匹配的 media type 归为 UNSUPPORTED。这会使 HTML link/style、CSS @import 和 @media 因无关媒体规则整体回退 WebView。
- 上游边界：固定上游 TextChapterLayout.kt 负责 TextChapter 测量/分页并以 HtmlCompat 处理 HTML；本地 CSS media query 环境判定属于 Badcat 原生 HTML/CSS 适配，不改变上游测量或绘制契约。
- 修复：共享分类器解析简单 ASCII media-type identifier 与可选 only/not 前缀。screen/all 正向命中；其余简单 media type 在 screen 下不命中；not 对该确定结果取反。逗号列表仍按 OR 归并；复合 feature query、非法前缀及未知复杂语法继续 UNSUPPORTED/fail-closed。
- 回归：JVM resolver tests 覆盖 speech/projection、not speech、逗号组合、link/import 提取和 inline style cache identity；Android parser instrumentation 覆盖 @media speech 忽略、@media not speech 应用、only projection 忽略及 source UTF-16 map。既有 viewport feature query fail-closed 测试保持不变。
- 迁移边界：本项将旧 WebView 中一类合法非屏幕媒体条件的忽略语义迁入共享原生 CSS 管线；不表示 CSS/HTML 全量等价，不迁移 DOM injection/AdMark，不删除 WebView fallback。
- 状态：生产代码、JVM/Instrumentation 回归源码及第二类状态文档已同步；完成静态审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 460。