# 第二类专属编号 678｜迁出旧 DOM 朗读段落高亮与清理执行

- 日期：2026-12-27；基线 main：`239d7b2feb2bf4f93ec66b7ddf166d33d58e5150`；承接任务677；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游契约：固定版本 `ReadAloud.kt` 的 `ParagraphTtsStart` 携带 bookUrl/chapterIndex/itemId/chapterPosition，`BaseReadAloudService.kt` 以段落 `chapterPosition` 发布事件；Badcat 当前使用规范化章节文本的 UTF-16 position 驱动 DOM/Canvas 高亮。本任务不改变事件字段、朗读进度或 native Canvas highlight。
- 迁移：新增 `LegacyReaderDomReadAloudAdapter`，接管旧 WebView 的 DOM 段落选择、`read-aloud-active` class 更新、按 UTF-16 位置定位文本节点并跟随滚动，以及高亮清理脚本。Activity 保留 Canvas/DOM renderer 分流、speechGeneration、documentVersion/chapter URL/lifecycle fence、scrollGeneration 完成与进度持久化。
- 修复：原 Activity 清理路径把 `null` 传给 WebView host 的非空 JS callback；适配器提供默认 no-op callback，统一通过 host 的 scoped JS lease 执行，避免绕过 WebViewHost 执行入口。
- 回归：新增 3 项 JVM adapter 测试，覆盖段落区间匹配/相邻段落与最后段落 fallback、follow 开关控制滚动、DOM 高亮清理与 JS 回调透传；更新 Activity contract，锁定 native highlight 优先、DOM fallback adapter 接线、Activity 不再直接构造 DOM 高亮脚本。
- 边界：不更改 Legado 朗读服务、paragraph event、UTF-16 mapping、native Canvas 高亮、历史进度/书签或 WebView fallback 条件；旧阅读器主体及 WebView fallback 保留。
- 验证：仅进行 GitHub 源码、固定上游朗读事件契约和回归源码静态审查；Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未启动 CI、未访问服务器、未操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：679。
