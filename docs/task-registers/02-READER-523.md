# 第二类专属编号 523｜按 HTML ASCII 空白识别 disabled 属性边界

- 日期：2026-12-24；基线 main：`3056620c5cfaa71619d2f8328ef4a416a4bea543`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：`AGENTS.md` 第二类迁移路线与 WebView fallback 门槛、`docs/PROJECT-TASK-CATEGORIES.md`、`02-READER-INDEX.md`、quick-start、Task522/521/418，以及 pinned `WebViewPool.kt`。
- 根因：Task522 的 `hasHtmlAttribute()` 已按属性 token 名比较，但分隔符仍使用 Kotlin `Char.isWhitespace()`。HTML tokenizer 只把 TAB、LF、FF、CR、SPACE 作为 ASCII whitespace；NBSP 等 Unicode 空格在未加引号的属性值中是普通字符。比如 `title=keep disabled` 中的 NBSP 不会开始新属性，旧扫描器却会把后半段误认成 boolean `disabled`，错误屏蔽真实 stylesheet。
- 修复：新增精确 `isHtmlWhitespace()`，将属性名、属性间距及未加引号属性值边界统一改为 HTML ASCII whitespace；不改变合法 TAB/换行分隔的真实 boolean disabled 语义。
- 实际接线：修复仍位于共享 `hasHtmlAttribute()`，同时影响 `isStylesheetLink()` 的最终文档顺序筛选与 `extractStylesheetHrefs()` 的 CSS 请求筛选，避免两条路径出现不同结果。
- 回归源码：新增 JVM 回归：NBSP 位于未加引号的 title 值内部时 stylesheet 必须保留；TAB 分隔真正的 disabled 属性时 stylesheet 必须被排除；同时断言 href extraction 与 link predicate 一致。
- 上游核对：固定上游 `WebViewPool.kt` 在 `preInitWebView()` 启用 JavaScript，回收时也执行 disable→enable；因此 noscript 按 scripting-enabled raw-text 处理的既有边界继续成立。本任务仅校准 HTML ASCII whitespace token 语义，不改变上游 CSS 或 WebView 生命周期。
- 迁移边界：仅修复 disabled 属性 token 分隔符，不宣称 HTML/CSS 完整等价；WebView fallback 保留，AdMark/DOM injection、SVG/特殊资源和真实书源/API28/35 验收仍独立未闭合。
- 验证边界：完成静态源码与测试源码审查；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。使用 `[skip ci]`，不修改 workflow、不访问服务器、不操作原始 APK/数据。
