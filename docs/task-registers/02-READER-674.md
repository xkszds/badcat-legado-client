# 第二类专属任务 674｜让用户 CSS profile 的 !important 穿过安全净化与原生投影

- 日期：2026-12-27
- 基线 main：`38801db430109725cb51d740f96126058bad7e4a`
- 承接：第二类任务673
- 固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`

## 必读与执行边界

- 已读取总必读清单 `docs/project-completion-checklist.md`、`AGENTS.md`、第二类索引、快速启动文档、CSS customization guide、任务673登记簿，以及 ReaderCssDocument、HTML Spanned parser、JVM 与 Android instrumentation 测试。
- 已复核固定上游 `TextChapterLayout.kt` 的 HTML Spanned → StaticLayout 测量路径，以及 `TextHtmlColumn.kt` 的 TextPaint/Canvas 绘制路径。任务不改变上游布局/绘制契约。
- 代码与文档操作按项目既有统一授权执行；验证、构建、APK、CI/workflow、服务器、原始 APK/数据仍按独立授权边界处理。

## 缺口与根因

任务673只修复 `LegadoPageHtmlSpannedParser.parseCssDeclarations`。用户 CSS profile 的真实入口还存在两道阻断：

1. `ReaderCssDocument.sanitizeDeclarations` 把任何含 `important` 的值全部拒绝，且安全字符白名单不允许 `!`，所以合法的 `!important` / `! important` 在 profile 预览、WebView 输出和 native CSS 投影前就被丢弃。
2. `renderNativeRules` 把声明尾部 marker 一并交给颜色、font-style、decoration 等 native value gate，导致即使 sanitizer 放行也会把合法值误判为 unsupported。

因此任务673的 parser 能力没有通过用户 profile 业务链真正可用。

## 实现

- 增加终端 priority marker 提取：识别大小写不敏感的 `important`，允许 `!` 与关键字之间有 CSS 空白；只剥离末尾 marker。
- `sanitizeDeclarations` 对剥离后的原值执行既有字符集、长度、属性 allowlist 和危险值检查；仅在值合法时规范化输出 ` !important`。
- 非终端 `important`、空值、URL、expression、javascript、未知属性和不支持语法仍拒绝。
- `renderNativeRules` 使用 marker 之外的值执行原有受限 property gate，同时保留输出声明的 priority marker。
- 由于 `sanitizeDeclarations` 同时供 profile preview、WebView renderRules 和 nativeCss 使用，三个入口共享相同的 priority 保留行为；native 入口不额外放宽 CSS property/value 子集。

## 真实调用链

profile JSON/private preferences → `activeCss/nativeCss` → `renderRules/renderNativeRules` → `sanitizeDeclarations` → priority extraction + property allowlist/value gate → scoped CSS → `LegadoPageHtmlSpannedParser.normalizeHtmlCss` → `parseCssDeclarations/applyCssRulesToTag` → Spanned CSS spans → Legado measured HTML columns/StaticLayout → ReaderView Canvas。

## 回归源码

- JVM `ReaderCssDocumentTest`：compact/spaced/case-insensitive priority marker；非终端 keyword 与危险值拒绝；native gate 对去 marker 值执行 property-specific 校验；preview/WebView CSS 保留规范化 marker。
- Android `LegadoPageHtmlCssNativeTest`：隔离保存并恢复真实 `reader_css_profiles/profiles_v1` 偏好，经过 `ReaderCssDocument.nativeCss` 读取 profile JSON、净化和 native projection，再进入 `additionalCss` 与 HTML parser；重要声明压过 ID 高 specificity 普通规则；inline important 压过 stylesheet important；source UTF-16 map 往返不变。

## 固定上游边界

pinned `TextChapterLayout.kt` 仍以 HTML Spanned/StaticLayout 测量，`TextHtmlColumn.kt` 仍基于 TextPaint 绘制。本次修复只补 Badcat CSS profile sanitizer/native projection 与现有 parser/cascade 的连接，不修改 Legado 正文模型、分页或绘制逻辑。

## 验证与安全边界

- 已做源码、生产调用链、测试源码、文档和 pinned upstream 静态审查。
- Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK：NOT RUN；未获本轮验证授权，不启动。
- 未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。
- 提交使用 `[skip ci]`。

## 下一步

第二类专属编号：675。
