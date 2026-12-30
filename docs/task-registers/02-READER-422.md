# 第二类专属编号 422｜原生进度与位置持久化脱离旧 WebView/ScrollView

- 日期：2026-12-24；基于 main `be6cbf210e55d7da3ccfbd4ae9410e96f7efe48f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 419–421 的 renderer 生命周期解耦。
- 根因：`updateReaderProgress()` 在判断 renderer 类型前同时要求 `chapterProgress` 和 `body` 已初始化，导致 Canvas/段落分支虽然从自己的测量页/列表计算进度，仍被 WebView 初始化状态挡住。`saveCurrentScrollPosition()` 同样在 native/paragraph 分支前要求旧 `readerScroll` 初始化，使原生位置持久化仍依赖 legacy ScrollView。
- 修复：进度更新只先检查共享进度控件；Canvas 与段落模式各自计算并返回，只有 legacy DOM 进度计算前才检查 WebView。位置保存先检查章节身份，再优先交给 Canvas/段落 renderer；只有旧 DOM 分支才要求 `readerScroll` 初始化并读取其 scrollY。
- 回归：新增 `nativeProgressAndPositionPersistenceDoNotRequireLegacyViews`，锁定 native/paragraph 分支先于旧视图初始化门禁，且 DOM progress/scroll 仍保留原有 guard。
- 边界：不删除 WebView、ScrollView 或 DOM fallback；不改变进度算法、书签格式或 pinned Legado 页测量契约。仅解除原生阅读状态对旧 renderer 容器初始化的错误依赖。
- 状态：生产代码、Activity 源码契约与第二类状态文档同步；完成 GitHub 静态复核。Gradle/JUnit/Instrumentation/API28/35/CI **NOT RUN**，未构建 APK；无 workflow 修改、无服务器访问、未触碰原始 APK/数据。
