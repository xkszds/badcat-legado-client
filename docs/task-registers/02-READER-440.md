# 第二类专属编号 440｜延迟 WebView 回调的销毁生命周期门禁

- 日期：2026-12-24；基于 main `35830f6f50f19d2f9236a4c1bc58a64f7e2f2408`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 439。
- 根因：任务 439 将 WebView 改为按需实例化并在 onDestroy stopLoading/destroy，但旧 WebViewClient 的 onPageFinished、内部 post/evaluateJavascript 完成回调，以及书签/视口/朗读/fallback 回调仍可能在 Activity finishing/destroyed 后继续读取 WebView URL/状态、写入进度或访问 UI。documentVersion/URL fence 只能识别章节切换，不能识别 Activity 生命周期结束。
- 修复：onPageFinished 入口在调用净化适配器前检查 Activity 生命周期；所有可能触碰 WebView 的延迟 post/evaluateJavascript 回调先检查 isFinishing/isDestroyed，必要时再次检查 body 初始化。音量翻页的 WebView post 任务执行前也检查 Activity 生命周期和 body 初始化。保留已有 documentVersion、章节 URL、WebView URL 与 scroll-generation fence。
- 回归：新增 `legacyWebViewCallbacksCannotTouchViewsAfterActivityDestruction`，覆盖净化回调前门禁、页面完成后的 post/evaluateJavascript、viewport persist、bookmark restore、native fallback restore 与音量翻页排队任务。
- 上游边界：固定上游 `TextChapterLayout`（`330e606c4d57e08adc056ff8ab7a4132c784da9`）以协程布局生命周期和章节模型管理分页；Badcat 的 WebView fallback 是本地兼容路径，故本任务只强化宿主 Activity 生命周期终止后的回调隔离，不修改 Legado 页面布局语义。
- 状态：生产代码、源码契约和第二类状态文档同步；完成 GitHub 源码静态审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。下一条第二类专属编号 441。

