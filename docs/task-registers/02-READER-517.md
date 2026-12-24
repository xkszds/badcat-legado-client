# 第二类专属编号 517｜HTML plaintext 元素终止后续资源扫描

- 日期：2026-12-24；基线 main `babb71c6c73f70daa282ad1b461eeaddce221c1a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：复核 AGENTS.md 第二类迁移路线、五大类边界、第二类索引、quick-start、Task516、Task418 退役审计、固定上游 pin 与当前外部 CSS resolver。
- 根因：Task516 的 scanner 已跳过 script/style/textarea/title 等有结束标签的 raw-text 元素，但 HTML 的 `plaintext` 元素会让 tokenizer 从其起点直到文档 EOF 都按文本处理，不存在匹配的结束标签。旧 scanner 仍会继续搜索其后的 `<base>`、`<link>`、`<style>` 字符串，将正文文本误认成真实资源。
- 修复：确认处于 HTML 内容时，遇到真实 `<plaintext>` opening tag 即终止当前文档资源扫描；对 SVG/MathML 外来内容中的同名标签不擅自套用 HTML EOF 语义，而是 fail-closed。注释、属性、script/raw-text 中的伪标签仍由既有边界逻辑忽略。
- 回归源码：新增 JVM 测试覆盖 plaintext 前真实 base/link/style 保留、plaintext 后伪资源忽略、最终 orderedStylesheets 顺序，以及 SVG 外来内容中的 plaintext 形标签触发 fail-closed。
- 上游/迁移边界：只修复外部 CSS 资源发现的 HTML tokenizer EOF 边界；不改变 Legado CSS 声明、selector、media、请求上下文或分页模型，不代表 HTML/CSS 全量等价。
- 验证边界：仅静态源码与回归源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；WebView fallback 保留，不修改 workflow、不访问服务器、不操作原始 APK/数据。
