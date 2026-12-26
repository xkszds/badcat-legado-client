# 第二类专属编号 677｜迁出 page-finished 历史进度与书签恢复状态消费

- 日期：2026-12-27；基线 main：`39986b0204e1dcdb389dd4a08715468110c80e8e`；承接任务676；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因与边界：`SourceChapterActivity.onLegacyReaderPageFinished` 同时持有 WebView page/document fence、AdBlock/AdMark 净化注入调用、历史 DOM bookmark/scrollY/viewport 元数据匹配、旧像素进度读取、pending 状态一次性消费和后续 UI/滚动执行，混合了状态规划与 Android 生命周期。Legado 固定上游 `Bookmark` 仅以非负 `chapterPos` 保存章节位置；paragraph ID、viewport offset、旧 scrollY 是 Badcat 历史兼容元数据，不扩写成 Legado Bookmark 字段。
- 迁移：新增 `LegacyReaderPageFinishedRestoreAdapter`，将当前 document 匹配的 bookmark 目标/key、bookmark pixel fallback、历史 scroll migration fence、旧 scrollY 读取决策、DOM viewport anchor 选择与 pending bookmark/viewport 一次性消费迁出 Activity。Activity 仍在入口校验页面 URL/生命周期，并负责 WebView scroll、scroll generation、文档版本/URL fence、进度保存、native fallback 清理和后续 UI 更新。
- 回归：新增 3 项 JVM 状态规划测试，覆盖匹配书签优先级和消费、匹配旧像素迁移时读取 scrollY 并抑制旧 DOM anchor、过期 bookmark/migration 不污染当前章节；修复已有 Activity contract 中与任务675/676后生产代码不符的旧断言（document adapter 已迁出 builder/load、viewport callback 已改由 adapter 执行、purification adapter 使用三参数 page URL/当前 document URL 契约）。
- 安全边界：不改变历史 preference keys、Legado Bookmark 模型、书签 source UTF-16/Canvas 映射、WebView fallback 条件、AdBlock/AdMark 净化职责或 JS lease。旧阅读器主体与 WebView fallback 保留。
- 验证：只做 GitHub 源码、pinned upstream Bookmark 模型和回归源码静态审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动 CI、未访问服务器、未操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：678。
