# 第二类专属编号 751｜迁移双指替换预览与临时正文状态恢复

- 日期：2026-12-28；基线 main：a0c4aee19a7dba5a14e74ac96ccd5cd421c5481b；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：总清单、`AGENTS.md`、`02-READER-INDEX.md`、`docs/LEGADO-CORE-QUICK-START.md`、第二类审计 `02-READER-418.md`、任务750，以及固定上游 `ReadView.kt`、`ReadBook.kt`、`AppConfig.kt`、`PreferKey.kt`、`ContentProcessor.kt`。
- 缺口：固定上游 `ReadView` 的 `twoFingerReplacePreview` 手势在两指稳定按住后显示当前替换规则相反状态的章节预览，松开/取消时恢复原章节与阅读位置；本地此前只有 `PreferKey.twoFingerReplacePreview` 常量，没有 AppConfig 读取、设置入口、手势入口或临时正文状态闭环。
- 修复：AppConfig 从既有 DefaultSharedPreferences 读取该偏好，阅读设置页使用同一偏好键提供开关；Canvas View 暴露严格的两指起始条件与手势取消入口，Activity 接管两指事件流、移动取消、长按触发和释放恢复。预览从 Legado `BookHelp` 读取原始章节，经过 `CssChapterContentParser` 与真实 `ContentProcessor`，使用 `!book.getUseReplaceRule()` 生成相反替换状态，不修改持久化 Book 配置。
- 位置/状态：按 pinned `resolveReplacePreviewPosition` 的 anchor 语义将当前 body UTF-16 位置映射到预览正文；图片节点 offset 使用相邻文本双侧 anchor 重映射，若替换触及锚点上下文则 fail-closed，不复用失效位置。原文、标题、BookContent、图片锚点完整性、高亮 markup 和原始位置均保存在临时快照中；预览位置只通过内存 override 交给布局，不写入持久化进度键。预览期间跳过阅读进度与朗读快照更新；松开、章节切换、暂停或销毁时取消过期请求并恢复原状态。
- 回归源码：新增 position/image-anchor resolver JVM 测试和 Activity/View/偏好/恢复链 contract。仅完成静态源码审查与固定上游对照；未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK。没有修改 workflow、没有启动/取消 CI、没有访问服务器、没有操作原始 APK/原始数据。
- 安全边界：本任务只迁移第二类阅读器交互；不改变第三类书源抓取/规则执行职责，不删除旧阅读器主体或 WebView fallback。旧阅读器退役仍受任务418列明的正文/CSS/资源/AdMark/DOM兼容与验收门槛约束。
