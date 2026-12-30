# 第二类专属编号 533｜全屏图片预览保留 alt 原文与 NBSP URL

- 日期：2026-12-24；基线 main：`93a34f98940784185f4fd3cf86099e7d580f6985`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 Task532/511/510。
- 根因：Task511 已把 ImageColumn.altText 接入兼容预览与直接预览的 PhotoView.contentDescription，但 ReaderImagePreview 仍用 `imageDescription.trim()`，会在最后一跳破坏 Task532 已统一保留的 alt 原文（含首尾空格/纯空格）。同一入口的 `url.isBlank()` 也把合法输入数据中的 NBSP 当成空 URL，与 Task532 的 HTML URL 边界相冲突。
- 修复：PhotoView 描述只对真正空字符串/缺失 alt 使用旧回退，非空 alt 原文逐字进入 contentDescription；图片 URL 入口只拒绝空字符串，不把 NBSP 当作 Unicode 空白过滤。没有改写 URL、Glide source owner、sourceId、预览生命周期或评论图片调用。
- 实际调用链：活动 HTML/普通正文 img → canonical src 与原始 alt → measured ImageColumn → SourceChapterActivity 两条章节图片预览回调 → ReaderImagePreview.show(url, sourceId, imageDescription) → URL empty guard / PhotoView.contentDescription / Glide.load(url)。固定上游 TextChapterLayout.setTypeHtml() 以 ImageSpan.source 作为图片来源并沿 ImageProvider 加载；本修复只闭合 Badcat 预览入口的字符串边界，不改变上游图片请求 owner。
- 回归源码：扩展 ReaderImagePreviewContractTest，锁定 imageDescription 不再 trim、URL 只检查 isEmpty、拒绝 url.isBlank 回退；原有两条章节图片回调都传入 column.altText 的数量断言保留。
- 边界：仅修复第二类全屏图片预览的 alt/URL 字符串边界；不宣称 HTML/DOM/CSS 或旧阅读器完整等价，不删除 WebView fallback。
- 状态：生产代码、contract 与项目索引已同步并静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 534。
