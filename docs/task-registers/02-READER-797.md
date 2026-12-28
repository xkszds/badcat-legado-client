# 第二类专属编号 797｜保留 data:image 正文资源的旧 HTML 渲染兼容

- 日期：2026-12-28；基线 main：`02eb1262ee8a5db8234f78554c2ac255da92d201`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 796。
- 根因：活动 HTML 图片资源经共享 tokenizer → `collectImageSources` → `visibleImageSources` → `LegadoPageLayoutInputResolver.resolve` 进入原生尺寸预取。固定 Legado `ImageProvider.cacheImage` 只处理 EPUB/PDF/MOBI 资源或书源网络下载；`getImageSize` 在文件解码与 SVG 尺寸解析均失败时返回 error bitmap 的正尺寸，而不是失败值。对浏览器可直接解码的 `data:image/*`，这会让 Canvas 错误地发布有效尺寸，最终 `getImage` 因缓存文件不存在而绘制错误占位图，绕过仍可正确处理该资源的旧 HTML/WebView renderer。
- 修复：在原生布局输入 resolver 的图片尺寸预取之前，对当前实际可见的图片源识别 `data:image/`（大小写不敏感）；发现后返回不可发布输入，让既有 Activity fallback 恢复 WebView。隐藏的标题图/正文图仍由既有显示开关过滤，不会因不可见 data URI 触发 fallback。未修改 Legado ImageProvider、书源请求、图片缓存 owner 或 WebView HTML 资源语义。
- 实际调用链：活动 HTML tokenizer → `collectImageSources` → `visibleImageSources` → `LegadoPageLayoutInputResolver.resolve` → data-image compatibility guard → null layout input → `scheduleNativePageLayout` 既有 LegacyReaderWebViewHost fallback。防止 unsupported source 伪装成可测量 Canvas 图片。
- 回归源码：新增 resolver 单测覆盖 PNG/JPEG/SVG data URI、大写 scheme、普通 HTTP/EPUB/内部 inline-SVG 源不误判、图片隐藏开关，以及 guard 必须早于 `ImageProvider.getImageSize`。测试源码已补，未运行。
- 迁移边界：本任务没有声称 data URI 已原生解码；它保留旧阅读器的浏览器资源兼容，待未来提供有界内存解码器并接入尺寸/bitmap 同一数据源后再迁入 Canvas。旧阅读器主体与 WebView fallback 保留。
- 验证：仅静态源码与固定上游调用链审查；Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未访问服务器、未修改 workflow、未操作原始 APK/原始数据。
- 下一条第二类专属编号：798。
