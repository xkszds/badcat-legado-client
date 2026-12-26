# 第二类专属编号 619｜抽离旧 WebView 视口与正文锚点脚本并接入真实回退链

- 日期：2026-12-26；基线 main：`121c2cc474e52c1442b3c140e12ee6e22ec918e4`；承接任务 618；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：旧 WebView 兼容路径的 DOM 选择器、视口快照、段落恢复与 UTF-16 文本节点定位脚本仍内嵌在 SourceBookActivity。Activity 同时承担 WebView 生命周期、文档身份 fence、异步回调与 DOM 脚本细节，旧 renderer 兼容职责尚未形成独立边界。
- 修复：新增 `LegacyReaderDomAnchorScripts`，集中生成首个可见段落快照、段落 viewport 恢复和段内 UTF-16 文本位置恢复脚本。通过 `JSONObject.quote` 安全编码段落 ID，并拒绝不符合稳定 `p:<index>:<offset>` 格式的身份及负文本偏移。
- 实际调用链：SourceBookActivity.persistReaderViewport → captureFirstVisibleParagraph；onLegacyReaderPageFinished / restoreLegacyBookmarkInWebView / restorePendingNativeFallbackViewportIfReady → restoreParagraphViewport；applyPendingHighlightPositionIfReady → restoreTextPosition。所有 WebView evaluateJavascript、章节/documentVersion/URL fence、programmatic scroll generation、持久化与失败 fallback 仍由 Activity 原样拥有。
- 回归源码：扩展 ReaderViewportSnapshotTest 覆盖脚本选择器、可见段落条件、JSON 引号、恶意 ID 拒绝、UTF-16 TreeWalker 与负偏移；更新 SourceChapterReadAloudHostContractTest 锁定 Activity 对 adapter 的真实调用。
- 兼容边界：本任务只抽离 DOM 脚本生成，不改变 HTML builder、WebView fallback 触发条件、DOM 进度/书签数据格式、净化回调、Canvas sourceLayoutMap 或上游 Legado 行为。旧 WebView 仍是按需兼容 renderer，不能删除。
- 状态：生产调用链与回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：620。
