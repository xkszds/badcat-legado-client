# 第二类专属编号 679｜收口旧像素进度转 DOM 锚点的迁移状态机

- 日期：2026-12-27；基线 main：`d66b21e43b4564cbb9c9920b8bc101f87905bc8c`；承接任务678；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：旧像素进度迁移在 Activity 的 native layout gate 中直接读写 pending chapter/documentVersion；page-finished 回调又直接比对字段并清理。迁移启动、旧文档重新加载、章节切换清理和成功完成分散在两处，容易使旧回调清理新章节状态。
- 迁移：扩展 `LegacyReaderPositionMigration` 为完整状态机，集中负责 pending migration 的身份匹配、stale lease 清理、首次迁移创建、已加载 WebView 的 invalidate 决策和带 expected/current chapter+document fence 的完成清理。Activity 仍读取用户偏好/原生 source position、决定何时调用 WebView document adapter，并在迁移完成后触发 Canvas layout；page-finished restore adapter 继续负责历史状态消费。
- 回归：扩展 `LegacyReaderPositionMigrationTest`，覆盖同一 pending lease 不重复创建/失效、新迁移只在旧文档已加载时 invalidate、stale lease 清理后重新评估、过期完成回调不得清除当前迁移，以及成功完成只清理匹配 lease。更新 Activity contract，确保状态转换不再直接散落于 Activity。
- 边界：不改变 SharedPreferences key、像素/source UTF-16 坐标、DOM anchor capture/restore、书签优先级、Legado Bookmark 模型或 WebView fallback；旧阅读器主体与 fallback 保留。
- 验证：仅 GitHub 源码、当前 reader call chain 与 JVM 回归源码静态审查；Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未启动 CI、未访问服务器、未操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：680。
