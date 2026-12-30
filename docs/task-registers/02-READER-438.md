# 第二类专属编号 438｜退役实验 RecyclerView 段落 renderer

- 日期：2026-12-24；基于 main `244bb2f81bec819e67cdf775755b4d36aa330373`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`；承接任务 430–437。
- 根因：任务 430 已把历史段落模式偏好映射为 Canvas `PageAnim.scrollPageAnim`，但 Activity 仍创建隐藏 RecyclerView/ReaderParagraphAdapter，保留不可达的 enter/exit、DOM 锚点、滚动、进度、书签和朗读分支；这些死代码继续增加状态所有权与回归维护成本。
- 修复：从 SourceChapterActivity 删除 RecyclerView 初始化/布局、段落 adapter 状态、段落 renderer 进度与 seek/音量/书签/朗读分支、无调用者的段落模式切换与视口恢复函数。移除 ReaderParagraphAdapter、ReaderParagraphItems、ReaderParagraphPosition、ParagraphModeCompatibility 及其专用测试。历史 preference key 不变，仍在原生布局请求中选择 Canvas 连续滚动。
- 兼容边界：保留 native UTF-16 paragraph anchor、WebView DOM paragraph ID 的旧书签/视口兼容、按需 WebView fallback、HTML/CSS builder、朗读 DOM fallback 和 WebView purification 回调；本任务不代表旧 WebView 已可删除。
- 回归：更新 SourceChapterReadAloudHostContractTest，验证旧 RecyclerView renderer 不再进入 Activity 调用链、历史偏好继续映射 Canvas、原生/DOM 朗读和进度/书签路径保持分流；保留现有旧书签 source UTF-16 映射与 WebView fallback 身份门禁用例。
- 状态：生产调用链与回归源码已修改，静态源码审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 439。

