# 第二类专属编号 526｜CSS media 查询仅按 CSS ASCII 空白修剪

- 日期：2026-12-24；基线 main `793e47de266e91d11bd365c9ce4b3ed44df49058`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：第二类迁移路线、Task525/524/418、`LegadoPageExternalStylesheetResolver.classifyScreenMedia()` 及 WebView/CSS media 解析语义。
- 根因：media classifier 在进入 tokenizer 前用 Kotlin `trim()` / `isBlank()` 处理字符串；这些 API 会把 NBSP 等 Unicode 空白当作空白，但 CSS whitespace token 仅包含 TAB/LF/FF/CR/SPACE。属性值 `media=" screen"` 因此被错误修剪成 `screen` 并直接进入原生 CSS，而浏览器 CSS media tokenizer 不会把 NBSP 当作空格。
- 修复：新增按既有 ASCII whitespace predicate 实现的 `trimCssWhitespace()`；classifier 外层输入和逗号分支只移除 CSS ASCII whitespace，空查询检测改为 trim 后是否为空。复杂/非法条件仍 fail-closed。
- 实际调用链：link `media`、inline `style media`、CSS `@import` 和 `@media` 均复用 `classifyScreenMedia()`；修复统一覆盖外部资源过滤、inline style 与 CSS parser。
- 回归源码：新增 JVM 回归覆盖前导/尾随 NBSP 必须保持 UNSUPPORTED、ASCII TAB/SPACE/LF 仍正常识别，以及 NBSP media link 在资源提取时 fail-closed。
- 迁移边界：只修正 CSS media token 的空白边界，不代表 CSS/HTML 全量等价；WebView fallback 保留。
- 状态：生产代码与 JVM 回归源码已修改并静态审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 `[skip ci]`，不改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 527。

