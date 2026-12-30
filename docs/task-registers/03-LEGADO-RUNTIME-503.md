# 第三类专属编号 503｜第六项：真实 Android 宿主端到端验收测试接线

- 日期：2026-12-23。
- 起始 main HEAD：`d85956850391e2b67014520dd3e95689a95b1de9`。
- 固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 承接：第三类 499 的生产调用链静态复核；记录 502 的第一层 PoC-3 六项门禁精确 SHA 执行结果。当前用户任务选择仍是第三类第六项，不切换到第二类原生阅读器分页。

## 目标与差异

生产路径已接通 Factory、统一 ReadingEngine、搜索、详情、目录、native 单章 WebBook 与 BookHelp 缓存 owner。缺失的是 Android instrumentation 真正执行这条路径的证据。旧 `BadcatRuntimeHostAndroidTest` 仅检查 singleton/registry 身份，不能证明端到端数据流。

## 本次代码

1. 扩展 `app/src/androidTest/java/app/badcat/client/BadcatRuntimeHostAndroidTest.kt`，新增 `androidHostRunsSearchDetailTocAndNativeContentThroughBookHelpPersistence`。
2. 以真实 `BadcatReadingEngineFactory` 创建 engine；只替换可注入的 BookSourceCatalog 和 SourceRequestClient，前者提供单个完整 rawJson CSS source，后者按请求 URL 返回固定搜索/详情/目录/正文 HTML，未知 URL 返回 NETWORK failure。
3. 依次执行 `searchPage → bookDetailWithFallback → chaptersIncrementalFromDetail`。按真实宿主保存边界，将 Book 与 TOC BookChapter 写入 instrumentation 目标应用 Room，再执行 `chapterContent`，由生产 `LegadoBookContentProcessor` 进入 pinned `WebBook.getContentAwait(needSave=true)`。
4. 断言四阶段请求到达受控 transport、解析结果正确、阅读器返回正文包含 fixture 内容，并通过 `BookHelp.hasContent/getContent` 证明正文缓存落盘且可读。
5. 每轮使用唯一 bookUrl/name/author/chapterUrl；finally 清理该书 BookHelp 缓存与 Room Book（级联清除章节），并恢复测试前 AnalyzeUrlHttpRuntime client/limiter 和 BadcatReadingEngineRegistry engine/task-runtime，避免共享进程污染。
6. 为 registry 增加仅供测试清理使用的 internal `restoreForTests`；默认生产注册行为不变。

## 审查边界

- 对照 Factory 注入点、SourceReadingEngine detail-to-TOC 路径、LegadoBookContentProcessor 的 source/book/chapter identity guards、固定 WebBook 单章入口及 BookHelp 单一缓存/token owner。
- 使用真实 appDb facade/Room adapter；没有伪称 in-memory Room 可替代全局 appDb。唯一键空间和 finally 清理隔离本测试数据，不替换进程级数据库单例。
- 没有修改 pinned upstream、workflow、生产网络策略或 UI；没有开放 nested AJAX、URL-option JS/bodyJs/WebView。
- 未访问服务器、未触碰原始 APK/原始用户数据。

## 验证状态

**SOURCE + ANDROID INSTRUMENTATION TEST AUTHORED; STATIC REVIEW ONLY; NOT RUN.**

未运行 Gradle/JUnit/Android instrumentation/CI，未构建 APK。该测试是第二层 Android instrumentation 验收证据，不代表第二层八大类已启动或通过。第一层既有 Run #585 仍只对 SHA `3394aa3341ed550cc87090e85d6fc70fc8ddbaf4` 有效，不外推到本次新 SHA。总必读清单验证记录未修改（本轮未取得该项写入授权）。
