# 第二类专属编号 419｜朗读高亮状态与 Canvas/段落 renderer 解耦

- 日期：2026-12-24；基于 main `8988bcfa5ad6f54fd7c1cb65efb812ecb10581f0`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务418的旧 renderer 退役门槛。
- 根因：`applyReadAloudHighlight()` 虽然已有 Canvas 和实验段落 renderer 分支，但在进入分支前统一要求 WebView 已初始化且 `readerDocumentVersion` 仍匹配。这样原生朗读高亮仍被旧 DOM 文档生命周期门控；Canvas/段落 renderer 实际不读取 DOM，却无法独立接收有效朗读进度；清理高亮时也存在相同的 WebView 初始化前置门槛。
- 修复：将 renderer-neutral 的会话、章节身份、正文有效性和 speech-generation 校验保留在公共入口；Canvas 与段落 renderer 先各自更新/清理高亮和滚动状态。仅旧 DOM fallback 分支才检查 WebView 初始化与 document version，再执行 DOM TreeWalker/Range 高亮及滚动。没有改变 WebView fallback 本身，也没有移除旧 DOM 实现。
- 回归：新增 `nativeAndParagraphReadAloudHighlightsDoNotDependOnTheLegacyWebViewDocument`，锁定 Canvas/段落分支先于 WebView-only gate，并确保设置/清理两条路径不再依赖 WebView 初始化或文档版本。
- 迁移边界：本任务只迁移朗读高亮的 renderer 生命周期门控，不代表 DOM 高亮/所有 CSS、资源、交互、段落 renderer 或净化依赖已迁移。WebView 仍每章加载，fallback 仍保留；不得删除旧阅读器。
- 状态：生产代码和源码契约回归已修改并静态复核；**NOT RUN**：未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/数据。
