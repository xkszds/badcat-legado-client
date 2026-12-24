# 第二类专属编号 458｜统一 CSS @media 与 stylesheet media-type 判定

- 日期：2026-12-24；基于 main `67183c42a0c2cc016f69e6d0bfd66ffbf82e1c5f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 455–457。
- 旧阅读器功能迁移缺口：HTML `<link media>`、`<style media>` 与 CSS `@import media` 已由 456/457 使用共享 screen media-list 分类器，但原生 CSS parser 的 `expandSupportedMediaRules()` 仍独立硬编码只接受 all/screen/only screen/print。合法的 `@media not print` 因此在原生章节样式解析阶段触发 fallback；`not screen` / `not all` 也无法正确作为屏幕不匹配条件忽略。这使旧 WebView 继续承担原本可由 Canvas 正确显示的标准 CSS 样式。
- 修复：CSS parser 改为直接调用 `LegadoPageExternalStylesheetResolver.classifyScreenMedia()`，与 link/style/import 共用同一确定性分类器和逗号 OR 语义。ACTIVE 才递归展开，INACTIVE 安全忽略，UNSUPPORTED 继续 fail-closed；嵌套媒体规则同样走共享分类器。
- 回归源码：扩展 `LegadoPageHtmlSpannedParserTest`，覆盖 not print 生效、not screen/not all 忽略、逗号 OR 混合、嵌套否定查询及 source UTF-16 map；复杂 viewport feature query 仍由既有测试锁定 fail-closed。
- 上游边界：固定上游 `TextChapterLayout.kt` 负责章节模型到测量页的排版，并不解析本地 HTML stylesheet media query。此项是 Badcat HTML/CSS 输入适配闭环，不改变 Legado 测量、分页或绘制契约。
- 迁移边界：该修复将一类旧 WebView CSS 呈现能力迁入原生 CSS parser，减少不必要 fallback；不等于 CSS/HTML 全量等价，不迁移任意 DOM 注入/AdMark JSBridge，不删除 WebView fallback。
- 状态：生产 parser、Android instrumentation 回归源码、第二类索引、quick-start 与 418 退役审计已同步；仅静态源码复核。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 459。
