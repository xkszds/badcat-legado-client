# 第二类专属编号 570｜同步自动翻页暂停 owner 重构后的回归契约

- 日期：2026-12-26；基线 main：`31c2cfb64e98186d2a2d8cae54a500a6fcecf8d6`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 569。
- 根因：任务 569 将单一 `pauseAutoPage()/resumeAutoPage()` API 替换为 lifecycle、Dialog instance、touch 三类独立 owner API，但此前两个既有契约测试仍断言已删除的旧方法名：`LegadoPageReaderViewContractTest.disabledReaderHostRejectsTouchAndRootAccessibilityNavigation` 仍要求 disabled-touch cleanup 调用 `resumeAutoPage()`；`SourceChapterReadAloudHostContractTest.nativeCanvasAutoTurnUsesPinnedSpeedAndHasLifecycleControls` 仍要求 View 暴露旧 pause/resume 方法。它们与当前生产实现不一致，会在测试执行时失败，造成 569 的回归套件无法通过。
- 修复：disabled-touch contract 改为断言只释放 `resumeAutoPageForTouch()`；自动翻页宿主 contract 改为断言新的生命周期、Dialog owner 与 touch owner API，删除对旧 API 的过期要求。任务 569 新增的 owner 状态/嵌套 Dialog/生命周期 contract 保持不变。
- 固定上游：重新核对 `LegadoTeam/legado/app/src/main/java/io/legado/app/ui/book/read/page/AutoPager.kt@330e606c4d57e08adc056ff8ab7a4132c784da9`：上游 AutoPager 仍以 isRunning/isPausing 管理 pause/resume；本任务不改上游调度语义，只校准 Badcat 宿主重构后的测试契约。
- 范围：仅两处回归测试断言与本任务登记/快速状态同步；不修改生产逻辑，不改自动翻页行为，不改变旧阅读器主体/WebView fallback。
- 状态：源码与测试文本静态核对；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/数据。
- 下一条第二类专属编号：571。
