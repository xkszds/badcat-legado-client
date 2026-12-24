# 第二类专属编号 443｜朗读与进度排队回调的 Activity 生命周期门禁

- 日期：2026-12-24；基于 main `e3115d04ec5bda6e72de8b994da79770b3aa2a96`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 442。
- 根因：WebView callback 生命周期门禁已覆盖 DOM/书签/朗读/fallback 的 evaluateJavascript 与 post，但 ReadAloudReaderHost 的 chapter/visible chapter 请求、同步进度、延迟高亮清理/状态更新仍可能在 Activity finishing/destroyed 后访问 UI；SeekBar 的 WebView scroll post 也可能在章节切换或销毁后操作旧 WebView。
- 修复：朗读请求入口与 mainHandler 回调均检查 finishing/destroyed；脱离或销毁后不再回调外部 onLoaded 或驱动章节切换。Canvas/DOM 朗读进度、高亮、清理与状态 UI 回调增加生命周期门禁。SeekBar legacy WebView 滚动捕获 documentVersion/chapterUrl，并在 post 执行时复核 Activity、body 初始化和当前 WebView URL。
- 上游边界：固定上游 ReadBookActivity 以 lifecycleScope 管理异步任务，并在 onDestroy 清理 TTS/ReadView；Badcat 自定义 ReadAloudReaderHost 与 Handler/EventBus 需在宿主侧补等价生命周期 fence。本次不改变分页和朗读语义。
- 回归：新增 `readAloudAndSeekCallbacksAreFencedAfterActivityShutdown`，覆盖 chapter/visible request、sync/highlight/clear/status、SeekBar post 的生命周期及章节身份门禁。
- 状态：生产代码、源码契约和第二类状态文档同步；静态审查完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。下一条第二类专属编号 444。

