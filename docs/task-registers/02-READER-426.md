# 第二类专属编号 426｜WebView fallback 异步视口恢复增加当前 URL 门禁

- 日期：2026-12-24；基于 main `73ba47f76aa1ed744230d4ab57e9fd717c3bba8c`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接第二类 425 的页面完成回调文档身份门禁。
- 根因：`onPageFinished()` 入口校验回调 URL 并捕获 `readerDocumentVersion`，但待恢复书签/滚动位置的 `view.post` 只检查版本与 programmatic-scroll generation；段落 viewport 的 `evaluateJavascript` 完成回调也只检查版本与 generation。若 WebView 在回调排队/执行期间切换了当前文档 URL，而 Activity 的 reader document version 尚未变化，旧回调仍可能把 scrollY 写入新文档，或清除 pending fallback anchor、保存错误位置并更新进度。
- 修复：书签/滚动 `view.post` 在 `scrollTo` 前同时要求捕获版本、原回调 URL、WebView 当前 URL 与当前 `latestReaderBaseUrl` 一致；段落 viewport 的 JS 完成回调先结束所属 scroll generation，再要求版本、回调 URL、当前 WebView URL 全部匹配，才允许清理 pending anchor、持久化位置或更新进度。
- 上游对照：固定上游 `ReadBookActivity.updateParagraphMode()` 直接切换原生阅读视图与段落视图；`TextChapterLayout` 消费章节模型，不存在 Badcat fallback WebView 的异步滚动回调。本修复只隔离 Badcat 兼容 fallback 的文档身份，不改变上游分页/段落语义。
- 回归：新增 `stalePageFinishedBookmarkPostCannotScrollIntoAnotherWebViewDocument` 与 `stalePageFinishedViewportRestoreCannotMutateAnotherWebViewDocument`，分别锁定 post/JS 完成回调的版本、回调 URL、当前 WebView URL 门禁先于滚动、pending 状态清理、位置保存和进度更新。
- 边界：只闭合同一 reader version 内 WebView URL 变化时的异步视口恢复竞态；不删除 WebView、DOM fallback、段落 RecyclerView 或第四类净化适配器，不宣称新旧阅读器整体等价。
- 状态：生产代码、Activity 源码契约、第二类索引/登记簿、快速启动和构建状态已同步；完成 GitHub 源码静态复核。Gradle/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。
- 下一条第二类专属编号为 427。

