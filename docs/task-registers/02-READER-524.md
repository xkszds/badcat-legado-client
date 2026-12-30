# 第二类专属编号 524｜HTML 属性解析遵循 ASCII token 与首个重复属性

- 日期：2026-12-24；基线 main `dd583a7705458c9ce20471a25d35e86c66302f20`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：`AGENTS.md` 第二类旧阅读器迁移路线与 WebView fallback 门槛、五大类边界、`02-READER-INDEX.md`、quick-start、Task523/522/418，以及固定上游 `WebViewPool.kt` 的 JS-enabled WebView 配置。
- 根因：Task523 只修正了 disabled 专用扫描器；通用 `parseAttributes()` 仍用 Unicode 正则 `\s` 切分属性和值，并用 `associate` 让后出现的重复属性覆盖首个属性。这会把 NBSP 错当成 HTML 属性分隔符、错误拆分 `rel` token/伪造 `media` 属性，并违背 HTML duplicate-attribute first-wins 语义。旧 `hasHtmlAttribute()` 还把属性名中的斜杠误作属性边界，可能把 `data/disabled` 错判为独立 `disabled`。
- 修复：以统一的有界属性 tokenizer 解析所有资源标签属性：仅 TAB/LF/FF/CR/SPACE 是 HTML 空白；未加引号值保留 NBSP 与斜杠；属性名允许斜杠；重复属性保留第一次出现；boolean 属性与有值属性统一进入同一 Map。disabled 检查复用该解析结果；`rel` token 列表同样只按 HTML ASCII whitespace 分隔。
- 实际调用链：`extractDocumentBaseHref()`、`extractStylesheetHrefs()`、`isStylesheetLink()`、`resolve()` inline-style media 读取和 `orderedStylesheets()` 全部复用同一 `parseAttributes()`；CSS 请求过滤与最终样式顺序不再有独立属性语义。
- 回归源码：新增 JVM 回归覆盖 NBSP 未加引号值、NBSP 不分隔 rel token、首个重复 rel/href 生效，以及属性名中的斜杠不产生伪 disabled；原 Task522/523 的 disabled 边界继续由原测试覆盖。
- 迁移边界：只闭合 HTML 资源标签属性解析的一组 tokenizer 差异；不代表 HTML/CSS 全量等价，不迁移 DOM injection/AdMark，不删除 WebView fallback。
- 状态：生产代码与 JVM 回归源码已修改并静态审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 `[skip ci]`，不改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 525。

