# 第二类专属编号 812｜删除 DOM anchor state 中的孤儿迁移 lease 字段

- 日期：2026-12-28；基于 main `e703727bda71584076848984bd19d08468bd3f71`；承接任务811。
- 任务810已切断 Activity migration producer，任务811已删除 PageFinishedRestoreAdapter 的 migration matching/旧 scrollY reader/stale viewport suppression；因此 `LegacyReaderDomAnchorState` 中的 `pendingLegacyScrollMigrationChapterUrl`、`pendingLegacyScrollMigrationDocumentVersion` 与 `clearPendingLegacyScrollMigration()` 已无任何生产消费者。
- 修改：删除上述两个瞬态字段和清理方法；将 state unit test 中的“migration + highlight”混合测试拆成只覆盖 highlight identity fence 的测试。其余 bookmark、scrollY、viewport、native fallback 与 highlight 状态组保持原样。
- 数据边界：不清除、不迁移、不重写任何 SharedPreferences 旧位置/书签/viewport/native source position；只删除内存中已无消费者的 migration lease 字段。
- 回归源码：更新 `LegacyReaderDomAnchorStateTest`；Activity/PageFinished adapter 在任务810/811已无这些字段的生产引用。
- 验证：Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：813。
