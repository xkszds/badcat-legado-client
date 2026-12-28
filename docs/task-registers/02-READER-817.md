# 第二类专属编号 817｜删除失效 WebView 章节链接导航链

- 日期：2026-12-29；基于 main `7fcd050cea500ac812d860689c202c78c2c7381c`；承接任务816；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 任务806已将阅读正文切换为 Canvas-only；任务815/816已删除 WebView page-finished 位置恢复与 DOM-only 书签恢复。复核当前生产调用点后，`LegacyReaderWebViewHost` 的 top-level URL interception 仅由旧 Activity 导航 handler 消费；该 handler 只做 WebView fragment 滚动/旧 DOM 锚点恢复及章节路由，Canvas 已有独立的链接/fragment 处理链。
- 清理：从 `SourceChapterActivity` 删除 `handleLegacyReaderNavigation` 与 `scrollLegacyReaderFragment`；从 `LegacyReaderWebViewHost` 删除 `dispatchNavigation` 注入及两种 `shouldOverrideUrlLoading` 拦截；从 `LegacyReaderDomViewportAdapter` 删除仅供旧 WebView 链使用的 `scrollToFragment`。不影响 WebView host 的页面生命周期隔离、JS evaluator、触摸/滚动回调（后续仍需按剩余调用链继续清理）。
- Canvas 边界：保留 `pendingReaderFragmentChapterUrl/pendingReaderFragmentId`、`applyPendingReaderFragmentIfReady()`、`layout.anchorLayoutPositions` 和原生页面定位；不改变 LegadoPageLinkTargetResolver 的 Canvas link 目标解析。
- 回归源码：将旧 WebView link-routing 测试替换为契约，锁定 Activity/host/viewport adapter 不再包含 legacy navigation，并确认 Canvas fragment anchor 路径仍存在。
- 验证：仅完成 GitHub 源码静态审查；Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：818。
