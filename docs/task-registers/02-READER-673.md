# 第二类专属任务 673｜正确解析带空白的 CSS !important 优先级标记

- 日期：2026-12-27
- 基线 main：`22db36bb763bb742cc52776021146aec69320bcc`
- 承接：第二类任务672
- 固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`

## 必读与边界

- 已读取 `AGENTS.md`、`docs/project-completion-checklist.md`、`docs/LEGADO-CORE-QUICK-START.md`、`02-READER-INDEX.md`、`docs/reader-css-customization.md`、任务672登记簿及 CSS parser/Android instrumentation 源码。
- 已读取固定上游 `TextChapterLayout.kt` 与 `TextHtmlColumn.kt`：章节 HTML 仍由 Spanned/StaticLayout 测量，TextHtmlColumn 仍基于测量列和 TextPaint 绘制。本任务不改变上游正文布局、分页、模型或绘制契约。
- 只修复 Badcat 原生 CSS declaration/cascade bridge；不扩大 CSS property 支持，不更改未知值 fail-closed 或 WebView fallback。

## 缺口与根因

`parseCssDeclarations` 以 `value.endsWith("!important")` 识别声明优先级，只能接受 `!important` 连写。CSS Syntax 的重要标记允许分隔符 `!` 与关键字 `important` 之间出现空白。合法 `! important` 因而被当作属性值的一部分，破坏重要声明优先级；对颜色、字体等 native 受限属性还可能导致解析失败，整章回退 WebView。

## 实现

- 在声明解析层增加统一尾部优先级标记解析：大小写不敏感识别 `important`，允许关键字前有空白，并要求关键字前的有效标记为 `!`。
- 去除优先级标记后保留真实属性值，产出原有 `CssDeclaration(value, important)`，复用现有 cascade merge；未匹配尾部标记的普通值不被误判。
- 保持 stylesheet specificity/order、important 与 normal 的优先级关系、inline style 合并顺序和 fallback owner 不变。

## 真实调用链

embedded/external stylesheet 与 inline style → `parseCssDeclarations` → `CssDeclaration` → `applyCssRulesToTag` → `normalizeHtmlCss` → `parseCssSpanSpec` → CSS Spans → Legado Spanned/StaticLayout → ReaderView Canvas。

## 回归源码

Android `LegadoPageHtmlSpannedParserTest` 新增用例：
- stylesheet `p { color: blue ! important }` 压过更高 specificity 的普通 `#id { color: red }`；
- inline `style="color: blue ! important"` 压过 stylesheet 的 `#id { color: red !important }`；
- 检查解析无 unsupported reason，且最终 ForegroundColorSpan 为预期颜色。

## 验证与安全边界

- 仅静态审查生产源码、测试源码、固定上游契约及同步文档。
- Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK：NOT RUN。
- 未修改 workflow；未启动或取消 CI；未访问服务器；未操作原始 APK/原始本地数据；旧阅读器主体与 WebView fallback 保留。
- 本次提交使用 `[skip ci]`，不启动验证。

## 下一步

第二类专属编号：674。
