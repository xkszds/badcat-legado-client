# 第二类专属编号 439｜WebView fallback 延迟实例化

- 日期：2026-12-24；基于 main `15fc3d7add30cba76a989cb73cd62ee0dca02cce`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`；承接任务 438。
- 根因：Canvas 已是常规阅读路径且 WebView 文档仅在 fallback 时加载，但 WebView 对象仍在 onCreate 无条件构造、挂入 readerContent；正常阅读仍承担 WebView 初始化/内存开销。
- 修复：将完整 WebView 子类、设置、滚动监听、WebViewClient 和净化 onPageFinished 接入迁入 createLegacyReaderWebView()；readerContent 初始只添加 Canvas View。ensureLegacyReaderDocumentLoaded() 先幂等创建 WebView，再走原 ReaderCssDocument HTML builder。native 成功路径不创建 WebView。
- 生命周期/状态：对 lazy body/readerScroll 访问加初始化保护；旧书签跳转触发 fallback 创建；Canvas 音量翻页不依赖 WebView；seek 在无 renderer 的过渡态复位 scroll state；主题/进度/滚动保存只访问已创建 WebView；onDestroy 停止并销毁已创建 WebView。
- 兼容：保留 WebView JavaScript/file/content access 限制、DOM 锚点恢复、历史 scrollY/书签、WebView purification callback；不删除 fallback。
- 回归：新增 legacyWebViewIsCreatedOnlyForNativeFallback 源码契约测试；静态调用链审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。下一条第二类专属编号 440。

