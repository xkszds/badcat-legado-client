# 第二类专属编号 562｜修复 onPause 阅读进度同步重复触发与视口回调竞态

- 日期：2026-12-25；基线 main：`0b0d0bd2630d703905cf52661498e12e53a465bf`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 561。
- 根因：WebView fallback 的 onPause 分支把同步动作同时传给异步 DOM 视口采集，又在分支结束后无条件立即调用。一次 pause 会先用旧 paragraph anchor 发起同步，随后 DOM 回调再排入第二次同步；`pendingReaderProgressSync` 虽避免并发丢请求，却不能消除重复 WebDAV 比较/上传，也不能保证首次使用最新视口。
- 修复：引入线程安全的一次性 `ReaderProgressSyncCompletion`。WebView 分支优先等待 DOM anchor 回调，并设置 500ms 兜底；回调、兜底或异常/不可采集路径无论谁先完成都只触发一次。native/debug/release 路径保持原有保存/同步策略，移除 WebView 分支的无条件第二次调用。
- 生命周期：`persistReaderViewport` 在不可采集、过期文档 fence、无可见段落、evaluateJavascript 同步异常等路径均完成回调；异步回调中的位置写入仍严格校验 documentVersion、chapter URL 与 WebView URL。
- 回归源码：新增 `ReaderProgressSyncCompletionTest` 覆盖多次完成只执行一次；扩展 `SourceChapterReadAloudHostContractTest` 锁定 DOM callback、500ms fallback、一次性 completion 和视口回调 finally。
- 固定上游：pinned `ReadView.kt` / `ReadBook.kt` 仅规定保存当前阅读位置后执行同步；本缺陷来自 Badcat 新宿主将异步 DOM 采集与立即同步同时触发，不修改 Legado 上游模型或同步协议。
- 边界：不改变 WebDAV 比较/上传/恢复策略、BookProgress 格式、阅读位置坐标、原始 APK/数据或书源正文；不访问服务器。旧阅读器主体、WebView fallback 与历史位置兼容保留。
- 验证：仅完成静态源码与固定上游契约审查；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK。未修改 workflow，使用 `[skip ci]`。下一条第二类专属编号 563。

