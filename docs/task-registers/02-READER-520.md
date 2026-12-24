# 第二类专属编号 520｜修正 HTML raw-text 结束标签与属性引号边界

- 日期：2026-12-24；基线 main `8366cfbc7759b03c62da5cf557c1ec186893603f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：AGENTS.md 第二类迁移路线、五大类边界、第二类索引、quick-start、Task519、Task418 退役审计、固定上游 pin，以及 `WebViewPool.kt` 的 JavaScript-enabled 配置和当前 HTML resource scanner。
- 根因：raw-text scanner 仅接受无属性的 `</name>` 结束标签，不能识别 HTML tokenizer 可接受的带属性/solidus 结束标签；因此合法结束标签可能令扫描器误判为未闭合并整章 fail-closed。另 `findHtmlTagEnd` 错把反斜杠当作 HTML 属性引号转义符，HTML 实际不采用该规则，可能跨越真实标签边界并漏掉后续资源。
- 修复：新增有界 appropriate-end-tag 扫描：元素名必须完整匹配且后继为 HTML ASCII whitespace、solidus 或 `>`；带属性的结束标签仍按引号边界找到真实 `>`，quoted `>` 不提前终止；移除 HTML 属性扫描中的反斜杠转义假设。
- 回归源码：新增 JVM 测试覆盖 `</scriptx>`、`< /script>`、非 ASCII 空白后的伪结束标签均不得关闭 raw-text；带 quoted-`>` 属性的真实结束标签应关闭；属性值末尾反斜杠不应吞掉后续 stylesheet link。
- 迁移边界：修复 HTML 资源发现的 tokenizer 边界，避免本可识别的文档 CSS 资源错误触发 fallback；不宣称 CSS/HTML 全量等价，不改变 Legado 章节测量/分页契约。WebView fallback 保留。
- 验证边界：仅完成静态实现与回归源码审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，不修改 workflow、不访问服务器、不操作原始 APK/数据。

