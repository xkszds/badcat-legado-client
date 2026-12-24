# 第二类专属编号 521｜隔离 SVG/MathML 外来内容中的伪文档 CSS 资源

- 日期：2026-12-24；基线 main `bd342c7bf8348b37b786e0501269d93b1e0b1ba1`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：AGENTS.md 第二类迁移顺序与 fallback 退役门槛、五大类职责边界、第二类索引、quick-start、Task520、Task418 退役审计；固定上游 `WebViewPool.kt` 与 `TextChapterLayout.kt`。上游 WebView 配置源码确认 JS-enabled 环境（同一初始化段先禁用再启用 JavaScript）；第二类 scanner 仅识别活动 HTML 文档资源，不得把 SVG/MathML 命名空间内的同名元素当作 HTML document base/stylesheet。
- 根因：scanner 已跟踪 `foreignContentDepth`，并对 SVG/MathML 中的 `plaintext` 保守 fail-closed，但资源收集条件只检查 `templateDepth`。因此 SVG/MathML 内的 `base`、`link rel=stylesheet`、`style` 会混入 HTML 文档资源集合：伪 base 可改写后续 CSS 请求基准，伪 link 可触发错误请求，外来内容 style 会污染原生 stylesheet 顺序。
- 修复：`style` 仍按 raw-text 边界跳过其内容，但只有 `foreignContentDepth == 0 && templateDepth == 0` 才作为 HTML 文档 inline stylesheet 收集；`base/link` 也必须同时处于 HTML 活动文档树、非 template、非 foreign content。外来内容中的标签不会污染文档资源；外层真实资源顺序不变。
- 实际调用链：同一 `scanHtmlResourceTags()` 被 `extractDocumentBaseHref()`、`extractStylesheetHrefs()`、`resolve()` 的 inline style 处理及 `orderedStylesheets()` 复用，修复同时覆盖 base 选择、CSS 请求和最终 native style order，不是孤立 helper。
- 回归源码：新增 JVM 测试覆盖 SVG/MathML 内伪 base/link/style、SVG style 中伪 link、外层真实 base/link/style 与 ordered stylesheet 顺序。
- 迁移边界：该项只隔离外来命名空间元素与 HTML 文档资源；不声称 SVG 内部 CSS 的图形渲染已全量等价，也不关闭 WebView fallback。AdMark/DOM injection、特殊资源 fixture、真实书源和 API28/35 仍未完成。
- 验证边界：仅静态生产调用链、固定上游配置和回归源码审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 `[skip ci]`，不改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 522。

