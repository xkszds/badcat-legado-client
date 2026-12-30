# 第二类专属编号 814｜移除阅读器 AdBlock/AdMark WebView 注入 callback

- 日期：2026-12-28；基于 main `9b8b2ae739f5cc5f075ada7a64e91956f0985c47`；承接任务813。
- 用户已明确接受旧阅读器独有的 AdBlock/AdMark WebView 页面净化 callback 暂时丢失。任务813已解除 `requiresWebViewForUrl` 对 Canvas layout 的阻断；本任务移除只服务于旧正文 WebView 的净化 adapter 注入。
- 修改：
  1. 从 `SourceBookActivity` 与 `SourceChapterActivity` 删除 `BadcatWebViewPurificationAdapter` 字段及 factory 初始化；detail/reader 不再持有 reader-side injection adapter。
  2. `onLegacyReaderPageFinished` 直接进入仍暂时保留的 bookmark/viewport page-finished restore，不再先调用 `webViewPurificationAdapter.onPageFinished`、不再执行注入失败重试/恢复双分支。
  3. 删除仅供注入的 `latestReaderSourceUrl` 状态及赋值；`latestReaderBaseUrl` 的文档身份 fence 仍保留。
  4. 保留 `BadcatPurificationCoordinator`、URL policy 与模型，因为它们可能仍服务非 reader WebView；不删除规则运行时或其它应用内 WebView。
- 回归源码：更新 `SourceChapterReadAloudHostContractTest` 与 `BadcatPurificationModelsTest`，锁定 reader page-finished restore 不再等待或调用净化注入，同时保留 coordinator URL policy 测试。
- 后续：page-finished bookmark/viewport restore 本身仍属旧 DOM renderer 路径；任务815继续拆除该恢复链和其 adapter，保留 Canvas 原生书签/链接/片段能力。
- 验证：Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：815。
