# 2026-12-23｜第二类原生阅读器显式高亮剩余间距修复（专属编号 409）

- 专属编号 409：显式 reserveTextSpace 纯文本高亮补齐 PaddingGlyphSpan 已预留后的 residual before/after clearance；相邻图片不缩放；段尾 ReviewColumn 仅添加未预留部分，后续仍有正文时不重复加 gap。新增 Android instrumentation 回归源码。
- 第二类专属编号：已登记 1–409，下一条 410。此处只记录实现和测试源码同步，不记录验证通过结论；旧 WebView fallback 继续保留。

# 第二类专属编号 408｜原生 CSS 接管普通文本与混合章节

- 日期：2026-12-23；基于 main `98ed09a59ba37ce88e25c6db7330824580662d05`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：ReaderCssDocument 将普通章节文本包装为 `.reader-root > .reader-content > .reader-paragraph`；原生布局却把 TEXT block 送入 ZhLayout，不消费 HTML Spanned CSS，因此 Activity 与 BodyProducer 对任何混合/纯文本 CSS 章节直接回退 WebView。
- 修复：普通 TEXT block 在用户 CSS 生效时，按相同 DOM ancestry 包装为 reader-paragraph，并复用 pinned HTML Spanned parser / HTML layout producer；普通文本先 HTML-escape，仅保留 ChapterContentPlan 已识别的图片标签。构造 TEXT 原文到 Spanned UTF-16 的显式 source map：普通字符一对一、图片标签映射到 ImageSpan 占位符、段尾合成换行。若 HTML parser 改写非预期字符、图片映射不完整或 CSS 声明不受支持，整章仍 fail-closed 保留 WebView。
- Activity 移除“只要存在普通文本就拒绝 native CSS”的早期 guard，真正把混合/纯文本章节交给 native CSS 布局管线；不支持的 CSS 仍由 `ReaderCssDocument.nativeCss()` / parser 拒绝。
- 新增 Android instrumentation 回归：混合 TEXT + <usehtml> 的普通段落应用颜色/块级 margin 且 source map 完整；含 inline image 的 TEXT block 保留图片列和原文坐标。
- 上游对照：pinned `TextChapterLayout` 对普通文本走 `setTypeText`，对 `<usehtml>` 走 `setTypeHtml`；Badcat 的 ReaderCssDocument 额外给普通正文建立 `.reader-paragraph` CSS scope。本任务补的是 Badcat CSS profile 与原生 Spanned producer 的接合，不改变 Legado 原始正文分块/图片请求契约。
- 边界：本记录仅关闭“CSS profile 导致普通文本/混合章节必然回退”的一条缺口；不代表所有 CSS 属性/选择器、分页/绘制差异、图片/链接/按钮/朗读/进度/书签等整体等价，也不允许删除旧 WebView。
- 验证状态：生产调用链、回归源码和文档已更新；本轮未运行 Gradle/JUnit/Android instrumentation/API 28/35/第一层 CI，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；第二层八大类验收未启动。
