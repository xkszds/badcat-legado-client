# 第二类专属编号 424｜段落模式退出的旧 DOM 视口恢复绑定当前 fallback 文档

- 日期：2026-12-24；基于 main `b39b4e0809cf2c5612f58bbcb4e0b595414f9afd`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 418–423 的旧 renderer 依赖迁移。
- 根因：`exitParagraphMode()` 在 Canvas 尚未完成/不可用时，直接对 `body` 执行段落 ID 的 DOM 滚动恢复。任务 420 已允许 Canvas 主路径不加载隐藏 WebView HTML，任务 423 只封住进入段落模式时读取旧 DOM 的路径；退出路径仍可能对上一章休眠 WebView 执行 evaluateJavascript，或在 UI post 等待期间跨章节/跨文档执行恢复。
- 修复：退出段落模式时，只有 WebView 已初始化、URL 与当前 `latestReaderBaseUrl` 匹配、页面加载完成且正文高度有效，才允许安排 DOM 视口恢复；post 回调执行前再次校验捕获的 `readerDocumentVersion`、章节 URL、当前 WebView URL 和加载状态。fallback 尚未就绪时不读取旧 DOM，保留段落 viewport item/offset，让原生布局失败后的按需 fallback 文档加载及既有 `onPageFinished` 恢复链处理。
- 上游对照：固定上游 `TextChapterLayout`（`330e606c4d57e08adc056ff8ab7a4132c784da9`）基于 `TextChapter`/正文模型计算段落与页面位置，不要求旧 WebView DOM；本修复只限制 Badcat 的 DOM fallback 恢复入口，不改变上游 UTF-16/段落定位语义。
- 回归：新增 `paragraphModeExitRestoresDomAnchorOnlyIntoCurrentCompletedFallbackDocument`，锁定 DOM 恢复必须通过当前文档 URL/加载状态门禁，且 UI post 回调在 evaluateJavascript 前再次通过文档版本、章节和加载状态 fence。
- 边界：只闭合段落模式退出时旧 DOM 视口恢复的 stale-document 风险；不删除 WebView、DOM fallback、实验段落 RecyclerView 或第四类净化适配器，不宣称新旧阅读器整体等价。
- 状态：生产代码、Activity 源码契约、快速启动清单、第二类索引/登记簿及构建状态已同步；GitHub 静态复核后提交。Gradle/JUnit/Instrumentation/API28/35/CI **NOT RUN**，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。
- 下一条第二类专属编号为 425。
