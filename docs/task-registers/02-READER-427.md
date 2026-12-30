# 第二类专属编号 427｜段落 renderer 排队回调绑定完整章节与布局身份

- 日期：2026-12-24；基于 main `fb494b3054e6d581278c86f3c1b288e1a2b86513`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接第二类 426 的 WebView fallback URL 回调门禁。
- 根因：实验段落 renderer 的 DOM 锚点读取回调只比较 reader document version、chapter URL 和 WebView URL；而 `enterParagraphMode()` 的进度 post、`restoreParagraphViewport()` 的 RecyclerView scroll post 没有在执行时复核章节/布局身份。RecyclerView Adapter 使用同步 `notifyDataSetChanged()`，但 View.post 仍可能跨过章节替换或同 URL 的目录项切换；旧回调可能把旧章节索引/偏移应用到新段落列表，或用新章节数据更新旧排队任务的进度。
- 修复：为阅读器章节建立统一身份校验，包含 source ID、book URL、chapter URL、目录稳定 index、正文 hash 和 image-anchor hash；DOM 锚点异步回调在进入段落模式前校验完整身份；段落模式进度 post 与视口恢复 post 在执行前校验当前章节身份、当前 renderer 模式及已提交段落布局的身份元数据。旧回调直接退出。
- 上游对照：固定上游 `ReadBookActivity.updateParagraphMode()` 在主线程按当前 `TextChapter` 同步切换 read/paragraph views，`renderParagraphContent()` 仅对当前 chapter 调用 `setChapter` / `scrollToPosition`；Badcat 的 DOM evaluate 与 RecyclerView View.post 是本地异步兼容入口，因此额外以章节与布局身份 fence，不改变上游段落定位语义。
- 回归：新增 `paragraphModeDomAnchorCallbackRequiresFullChapterIdentity` 与 `paragraphModeQueuedProgressAndViewportRestoreRequireCurrentLayoutIdentity`，锁定 source/book/chapter/index/text/image identity 捕获、DOM callback 门禁先于 renderer 切换，以及进度/滚动 post 的布局身份门禁。
- 边界：只隔离段落 renderer 异步回调跨章节/跨布局竞态；不删除实验段落 RecyclerView、WebView fallback、DOM fallback 或第四类净化依赖，不宣称新旧阅读器整体等价。
- 状态：生产调用链、Activity 源码契约、第二类索引/登记簿、快速启动和构建状态已同步；完成 GitHub 源码静态复核。Gradle/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。
- 下一条第二类专属编号为 428。

