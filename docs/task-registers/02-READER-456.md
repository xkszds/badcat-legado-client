# 第二类专属编号 456｜统一 HTML 样式资源的 screen media list 判定

- 日期：2026-12-24；基于 main `dd1ea705c3affddb3aa2888fcdc8abbed1100ad1`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 455。
- 真实缺口：455 已让 CSS parser 展开确定的 `@media only screen`，但外部样式资源解析器对 HTML `<link media>`、`<style media>` 与 CSS `@import media` 仍只接受空值、`all`、`screen`，只识别单独的 `print`。因此合法的 `only screen`、`screen, print` 会在请求/资源解析阶段整体 fail-closed，parser 的 media 支持无法覆盖这些真实资源入口。
- 修复：新增共享的确定性 screen media-list 分类器；按 CSS 逗号 OR 语义识别 `all`、`only all`、`screen`、`only screen` 为 active，纯 `print` / `only print` 列表为 inactive；含 viewport feature query、未知条件或畸形列表继续 unsupported/fail-closed。统一应用于 link href 提取、inline style 解析、@import 展开及 inline stylesheet cache key。混合列表只要含确定 active 分支即可应用；纯 print 不发起请求且不进入屏幕样式。
- 回归源码：扩展 `LegadoPageExternalStylesheetResolverTest`，覆盖 link/style/import 的 only-screen 与逗号组合、print-only 排除、active/inactive cache identity，以及未知 feature query 继续拒绝。
- 上游边界：固定上游 `TextChapterLayout.kt` 负责章节模型到测量页的排版，不负责 Badcat HTML link/style/import 资源采集；本项修复属于本地 HTML/CSS 资源适配，不改 Legado 分页测量契约。
- 退役边界：仅关闭 HTML stylesheet media 类型/列表与 CSS parser 之间的一类不一致；不代表 CSS/HTML 全面等价，不迁移 DOM injection/AdMark，不删除 WebView fallback。
- 状态：生产代码与 JVM 回归源码、第二类索引、quick-start、418 退役审计后续记录同步；完成静态差异复核。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。下一条第二类专属编号 457。

