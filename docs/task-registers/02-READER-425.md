# 第二类专属编号 425｜WebView 页面完成回调的延迟段落模式应用增加文档身份门禁

- 日期：2026-12-24；基于 main `63bc45e62bcdfe6f6354ec10737e592ef5cc2179`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 418–424 的旧 renderer 依赖迁移。
- 根因：`onPageFinished()` 入口虽已验证回调 URL 是当前 `latestReaderBaseUrl`，但末尾仍将 `updateReaderProgress()` 与 `applyParagraphModePreference()` 放入无身份校验的 `view.post`。若回调入队后章节切换、Canvas 重新布局并生成新 document version，旧页面完成回调仍可能在新章节上触发段落模式切换/进度更新；段落模式函数会读取当前偏好并改变 renderer 可见性，因此这不是无害的旧回调。
- 修复：在页面完成回调入口捕获 `readerDocumentVersion`；延迟 post 执行前再次要求捕获版本仍匹配、回调 URL 仍是当前 `latestReaderBaseUrl`、WebView 当前 URL 也匹配。过期回调直接退出，不再更新进度或重新应用段落模式。已有 bookmark、DOM viewport 和 JS evaluate 回调的独立文档门禁保持不变。
- 上游对照：固定上游 `ReadBookActivity.updateParagraphMode()`（同一 SHA）直接按当前生命周期状态切换原生 `readView` 与 `paragraphReadView`，没有 WebView 的异步 `onPageFinished → post` 状态入口。Badcat 仍保留旧 WebView fallback，因此该额外异步入口必须以自身 document version fence 隔离；不改变上游分页/段落定位契约。
- 回归：新增 `staleWebViewPageFinishedPostCannotApplyParagraphModeToANewerChapter`，锁定 document version 捕获发生在 post 前，且 post 内版本/URL 门禁先于进度更新与段落模式应用。
- 边界：只闭合 WebView 页面完成后的延迟状态回调跨章节污染风险；不删除 WebView、DOM fallback、段落 RecyclerView 或净化适配器，不宣称新旧阅读器整体等价。
- 状态：生产代码、Activity 源码契约、快速启动清单、第二类索引/登记簿和构建状态已同步；GitHub 静态复核后提交。Gradle/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。
- 下一条第二类专属编号为 426。
