# 第二类专属编号 460｜CSS media query 注释预处理兼容

- 日期：2026-12-24；基线 main `f9fde9b5c78e5db82d4c582d5d91f379f4c41c2c`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 旧阅读器功能迁移缺口：CSS media query 的注释属于 CSS tokenization 前处理。共享分类器此前直接按空白拆分媒体类型，遇到 `/* ... */` 注释就把本可确定的 screen 条件判为 UNSUPPORTED，导致 HTML link/style、CSS @import 与原生 @media 规则无谓触发 WebView fallback。
- 上游边界：固定上游 `TextChapterLayout.kt`（`ui/book/read/page/provider`）消费 TextChapter 并负责测量/分页，HTML 解析通过 Android HtmlCompat；它不定义 Badcat 本地 stylesheet media-query 解析。此修复只补齐原生 HTML/CSS 输入预处理，不改变上游章节、测量和分页契约。
- 修复：在共享 `classifyScreenMedia()` 前增加带引号/转义保护的 CSS comment stripping；注释按 CSS tokenization 规则移除，不凭空插入空白；未闭合注释或引号保持 UNSUPPORTED/fail-closed。所有 link/style/import/@media 入口继续共享同一判定。
- 回归源码：JVM 覆盖媒体条件首尾注释、not 与 print 之间的注释、逗号分支、未闭合注释、link/@import 提取及 inline cache key；Android instrumentation 覆盖注释包围的 @media screen 与 not print 进入 Canvas parser，同时未闭合 @media 继续产生 unsupportedReason。
- 迁移边界：减少一类旧 WebView CSS 呈现能力的无谓回退；不代表 CSS/HTML 全量等价，不迁移 AdMark/DOM bridge，不删除 WebView fallback。
- 状态：生产代码、JVM/Instrumentation 回归源码、第二类索引、quick-start 与 418 退役审计同步；完成静态审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。未修改全局验证清单、workflow、原始 APK/数据；未访问服务器。下一条第二类专属编号 461。
