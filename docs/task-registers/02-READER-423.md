# 第二类专属编号 423｜段落模式 DOM 锚点绑定当前 fallback 文档

- 日期：2026-12-24；基于 main `e4eed326e7ef7fdffdba5578db4d2671e20adc62`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 418–422 的旧 renderer 依赖迁移。
- 根因：Canvas 成功路径不再为每章加载 WebView HTML，但实验段落模式在 Canvas 布局尚未完成、且旧 WebView 仍保留上一章 DOM 时，仍可能因 `body.contentHeight > 0` 读取该旧 DOM 的段落锚点。回调只检查章节 URL 和模式开关，没有检查 document version、当前 WebView URL 或加载完成状态，可能把上一章同序号段落误当成本章位置。
- 修复：仅当 WebView 已加载完成且 `body.url == latestReaderBaseUrl` 时才允许读取 DOM 锚点；回调额外校验捕获的 `readerDocumentVersion`、当前章节 URL、WebView 当前 URL/加载状态及段落模式开关。当前 fallback 文档未就绪时直接以空锚点进入段落列表，不读取休眠 WebView 的旧 DOM；Canvas 可用时仍优先使用 Canvas 的 UTF-16/viewport anchor。
- 上游对照：固定上游 `TextChapterLayout`（`330e606c4d57e08adc056ff8ab7a4132c784da9`）以 `TextChapter`、`BookContent` 和测量配置生成分页，不依赖 WebView DOM；本修复只收紧 Badcat 的 fallback 锚点读取边界，不改上游分页与段落位置语义。
- 回归：新增 `paragraphModeReadsDomAnchorOnlyFromCurrentCompletedFallbackDocument`，锁定当前文档 URL/加载状态门禁先于 DOM evaluate，且异步回调必须先通过文档版本、章节和加载状态 fence 才能应用锚点。
- 边界：只修复段落模式从旧 DOM 读取位置时的 stale-document 风险；不删除 RecyclerView 段落 renderer、WebView、DOM fallback 或第四类净化适配器，不宣称新旧阅读器已整体等价。
- 状态：生产代码、Activity 源码契约和第二类状态文档已同步；完成 GitHub 静态审查。Gradle/JUnit/Instrumentation/API28/35/CI **NOT RUN**，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。
- 下一条第二类专属编号为 424。
