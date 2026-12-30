# 第二类专属编号 455｜原生 CSS screen/all media rule 支持

- 日期：2026-12-24；基于 main `4ca70311fb09ae1ed19e718e91fdadea1e2bd071`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 418 旧阅读器退役审计。
- 真实缺口：`LegadoPageHtmlSpannedParser.normalizeHtmlCss()` 将所有 `@media` 一概标记为 `html-css-at-rule-unsupported`。即使 `@media screen`、`@media all` 与 reader 当前文档环境完全确定，也会让整个章节 fail-closed 到旧 WebView；常见书源/EPUB 样式因此无必要地阻断 Canvas。
- 上游边界：固定上游 `TextChapterLayout.kt` 是原生章节排版实现，并不提供 WebView CSS media-query 环境；本地扩展仅在 reader 当前环境可确定的 screen/all/only screen 下扁平化规则，print-only 规则不进入屏幕布局。宽度、方向、偏好特征等需要完整 viewport media evaluation 的查询继续 fail-closed，不猜测匹配结果。
- 修复：在 CSS comments 清理后、font-face 提取前，以带引号/括号/花括号深度跟踪的扫描器解析 `@media` 块；支持 `all`、`screen`、`only screen` 和 `print` 的逗号组合，保留原有规则顺序，递归支持有界嵌套，丢弃 print-only 子树。未知 media query、格式错误及超过嵌套深度上限均返回明确 unsupported reason，保留 WebView fallback。
- 回归：新增 parser instrumentation，覆盖 screen/all 样式实际应用、print 样式不污染屏幕、only-screen 与逗号列表、嵌套 media 扁平化、source-layout UTF-16 映射不变，以及 `screen and (min-width: 600px)` 继续 fail-closed。
- 退役边界：本任务只关闭一类可确定 CSS media-query 回退；不代表所有 CSS/HTML 等价，不迁移任意 DOM injection/AdMark，不删除 WebView fallback。AdMark markRules / bridge / report / confirm UI 仍按第四类独立登记处理。
- 状态：生产代码、instrumentation 源码、第二类索引、quick-start、418 退役审计后续记录与本任务登记同步；仅静态复核。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。下一条第二类专属编号 456。
