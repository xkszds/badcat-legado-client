# 第二类专属编号 536｜原生 CSS 资源收集复用活动 HTML tokenizer

- 日期：2026-12-24；基线 main：`a25d5922df92f6affb016e967a5a9170318f71bd`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 Task535/418。
- 根因：外部样式表 resolver 已通过 `scanHtmlResourceTags()` 排除注释、script/raw-text、template、noscript 和 SVG/MathML 中的伪资源，但 `LegadoPageHtmlSpannedParser.normalizeHtmlCss()` 又用全局正则扫描 `<style>`/`<link>`。这些惰性/非活动内容中的伪 CSS 仍可能进入 Canvas 原生级联；尤其伪 `!important` 规则可覆盖真实活动样式，造成 Canvas 与 WebView 页面视觉不一致。
- 修复：原生 Spanned CSS 收集统一消费同一活动资源 tokenizer 的有序结果；style 内容、media 条件和 stylesheet link 均从 tokenized resource 读取。inactive media 忽略，unsupported media 或 scanner malformed 明确设置 unsupportedReason，保留 Activity 的 WebView fallback；不改源 HTML、source UTF-16 map、CSS selector/cascade 或 Legado 正文分页契约。
- 实际调用链：HTML chapter → `LegadoPageExternalStylesheetResolver.scanHtmlResourceTags()` → active style/link resource sequence → `normalizeHtmlCss()` → CSS media expansion/selector cascade → Spanned → HTML measured columns → Canvas。
- 上游边界：固定上游 `app/src/main/java/io/legado/app/ui/book/read/page/provider/TextChapterLayout.kt` 仍负责 Legado TextChapter/HTML 内容测量；本修复只统一 Badcat 原生 CSS 前处理的活动文档资源边界，不修改上游章节/分页模型。
- 回归源码：Android instrumentation 加入 comment、script、template、noscript、SVG foreign-content 中伪 style/link 与真实活动 style/link 混合 fixture；以伪 `!important` 红色规则验证不会覆盖真实绿色 stylesheet，同时断言活动蓝色背景和 source UTF-16 round-trip。
- 边界：仅关闭 native CSS 资源扫描与 resolver 资源扫描不一致的缺口；不宣称完整 HTML/CSS 等价，不改变 WebView fallback，不涉及第四类 AdMark。
- 状态：生产代码、Android instrumentation 回归源码与项目索引同步；仅静态源码/固定上游契约复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 537。
