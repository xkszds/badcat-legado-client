# 第二类专属编号 691｜让历史书签锚点在同章节 WebView 重载时可续接

- 日期：2026-12-27；基线 main：552661fd9e4d2d3b756555ababb82a1e415d5eae；承接任务690；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：全调用点审查发现 restoreLegacyBookmarkInWebView 在直接恢复前清除 pending bookmark state。若 host generation 失效但 chapter/documentVersion 未变，旧 callback 虽被正确 fence，却会丢弃本次用户书签跳转；原状态只在 WebView 尚未就绪分支暂存。persistReaderViewport 的 capture callback 也只校验 documentVersion/chapter/URL，同 URL 重载时仍可能把旧文档 snapshot 写入当前偏好。
- 修复：为 bookmark restore 增加 Activity request generation，旧请求不能覆盖后续书签请求；同章节/同 documentVersion 的 host navigation cancellation 时，将 bookmark key、pixel fallback 与专属 viewport itemId/offset 重新排入 pending state，等待新文档 page-finished 消费。LegacyReaderPageFinishedRestoreAdapter 优先消费匹配当前章节/文档的 bookmark 专属 anchor，不覆盖通用 pending viewport。persistReaderViewport capture 增加 host document-generation fence，迟到快照只回调未持久化，不写入旧锚点。
- 实际调用链：书签跳转 → restoreLegacyBookmarkInWebView → host evaluator → generation stale 时回存 bookmark request → 新文档 onPageFinished → LegacyReaderPageFinishedRestoreAdapter.consume → DOM/pixel restore → 原 bookmark key 的 viewport persistence；Canvas→WebView 与其它 DOM callbacks 保持任务690的异常/取消闭环。
- 回归源码：新增 PageFinishedRestoreAdapter JVM 测试，证明 bookmark 专属 anchor 优先于旧通用 viewport并正确消费；扩展 Activity contract 锁定 request-generation ownership、重排队字段与 capture callback host-generation fence。
- 固定上游：不改变 pinned Legado Bookmark.chapterPos、ReadBook.saveRead() 或 Canvas source-position 契约；新增字段仅是 Badcat 历史 DOM 书签兼容状态。
- 验证边界：静态源码/测试契约审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 [skip ci]。
- 下一条第二类专属编号：692。
