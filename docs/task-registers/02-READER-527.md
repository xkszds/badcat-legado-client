# 第二类专属编号 527｜按 HTML 首个 base[href] 语义处理空 href

- 日期：2026-12-24；基线 main `f29117d96c840cc39410a4348f8a46d9e0d3b51a`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：`AGENTS.md` 第二类旧阅读器迁移路线、五大类边界、Task526/525/524/418、外部 stylesheet resolver 生产调用链，以及固定上游 WebView 配置与章节 HTML 呈现上下文。
- 根因：`extractDocumentBaseHref()` 以前跳过空白 `href`，寻找“第一个非空 base URL”。HTML 语义是第一个带 `href` 属性的 `<base>` 生效；空字符串/仅 C0 空白的 URL reference 解析回当前文档 URL，后续 `<base href>` 不能接管。旧实现因此可能把后续 CDN base 错当成当前文档 base，导致 CSS/字体等相对资源请求到错误主机。
- 修复：扫描到第一个具有 `href` 属性的 base 元素即停止；按 HTML URL 输入边界仅去除首尾 C0 控制字符/空格，保留空字符串作为有效 reference。没有 `href` 属性的 base 元素仍跳过。空 reference 沿现有生产链传入 `AnalyzeUrl(mUrl, baseUrl = chapterBaseUrl)`，由既有 URL resolver 解析回章节文档 URL。
- 实际调用链：`LegadoPageLayoutInputResolver.resolve()` 调用 `LegadoPageExternalStylesheetResolver.resolve()`；后者从章节 HTML 取 base href，将其与 `chapterBaseUrl` 交给 `AnalyzeUrl`，再用解析后的 base URL 请求相对 stylesheet。此次修复不新增旁路，不改变请求 owner、认证头或 CSS 顺序。
- 回归源码：原 first-nonblank 用例更名为 first-href 属性用例；新增空字符串 href、boolean href、实体解码后仅含 C0 空白的 href 均阻止后续 base 接管。原“无 href 属性的 base 不阻断后续有效 base”覆盖保留。
- 迁移边界：只修复 HTML base URL 选择语义；不代表 CSS/HTML 全量等价，不迁移 AdMark/DOM injection，不删除 WebView fallback。
- 状态：生产代码与 JVM 回归源码已修改；静态调用链复核完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 `[skip ci]`，不改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 528。
