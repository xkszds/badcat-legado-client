# 第二类专属编号 560｜迁移本书内搜索

- 日期：2026-12-25；基线 main：`0c1ba062e1d854f71b732af96a73440f415573d9`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 559。
- 旧阅读器语义：固定上游 `ReadView.kt` action 11 调用 `ReadBookActivity.openSearchActivity(null)`；`SearchContentActivity.startContentSearch` 遍历目录缓存正文，`SearchContentViewModel.searchChapter` 经 `ContentProcessor` 处理。支持全书/向下/向上、替换净化、正则、结果上下文；方向搜索复用 `ChapterTitleParser`、隐藏标题和段首缩进坐标。
- 原缺口：新 `SourceChapterActivity` action 11 只显示“本书内搜索尚未迁移”，且不能误接全局书源检索 `engine.searchPage`。
- 修复：action 11 接入全屏本书内搜索界面；从当前书籍和 Room 目录读取稳定 `(chapterIndex, chapterUrl)` 身份，使用 `BookHelp.getContent` 读取本地正文/远程缓存正文；远程未缓存章节跳过，不触发额外网络请求。每章使用固定 `ContentProcessor`，并按用户选项控制替换净化。
- 选项：全书/当前向下/当前向上、替换净化、正则均复用 `PreferKey.contentSearchScope/contentSearchReplace/contentSearchRegex` 持久化；匹配大小写与固定上游一致。方向搜索复用 `ReadBookConfig.splitChapterTitle/titleMode/paragraphIndent` 与固定上游 `directionalContentSearchText` 语义。
- 定位：结果保存章节索引/URL、标题前缀、匹配 ordinal 与有界 SHA-256 + 上下文锚点，不复制整章文本；每章摘要在该章搜索中复用，匹配枚举检查协程取消；跳章后用当前渲染正文重新解析锚点，通过 `LegadoPageReaderProgress.layoutPosition` 与 `sourceLayoutMap` 将原文 UTF-16 匹配范围映射到 Canvas 布局坐标，再由 `LegadoPageReaderView.selectLayoutRange` 滚动并高亮。连续滚动/分页均处理同页命中。
- 兼容边界：WebView fallback 保留；其字面搜索通过 WebView `findAllAsync/findNext` 定位，fallback 暂不支持正则定位。向上/向下搜索要求当前原生阅读位置可由 source map 精确映射；不可映射时明确提示改用全书搜索。远程未缓存章节按固定上游行为跳过，不触发额外网络请求。
- 回归源码：新增 `ReaderContentSearchTest` 覆盖字面/正则、非法正则、方向过滤、向上逆序、标题隐藏/段首缩进、锚点变化后的唯一上下文恢复、歧义拒绝及搜索取消；新增 `SourceChapterContentSearchContractTest` 锁定 action11、Book/Chapter/cache/ContentProcessor 调用链、选项持久化、Canvas source-map 映射及 WebView fallback。新增 View 的 UTF-16 range selection API。
- 边界：不调用全局书源搜索；不修改书源、原始正文缓存或原始 APK/数据；不删除旧阅读器主体、WebView host 或 fallback。action 12 进度同步仍待迁移。
- 验证：完成固定上游源码对照、生产调用链静态审查及回归源码审查；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK。未修改 workflow、未访问服务器。验证清单未写入，等待独立验证授权。
- 状态：PRODUCTION CALL-CHAIN PATCH + REGRESSION SOURCE ADDED; NOT RUN。下一条第二类专属编号 561（迁移九宫格 action 12 进度同步）。
