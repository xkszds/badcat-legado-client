# 第二类专属编号 810｜切断旧像素进度迁移的 Activity 生产入口

- 日期：2026-12-28；基于 main `1491ce902ae5615b973b5a96a653a479535f46eb`；承接任务809；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 用户已明确接受正文 WebView renderer/fallback 退役后，历史 DOM/像素进度迁移及 DOM-only 书签兼容能力暂时丢失；旧 preference 原值不清空。任务806已关闭正文 WebView 创建/加载入口，807移除 DOM 朗读 adapter，808移除 WebView 阅读进度计算，809移除高亮/搜索的 DOM 导航分支。
- 根因：Activity 仍保留 `shouldMigrateLegacyScrollPosition → LegacyReaderPositionMigration.prepare`，会让 Canvas layout 因旧 scrollY 先触发 DOM capture/reload；save callback 还会组合 migration completion lease，pause 则为等待 WebView viewport callback 延迟进度同步。此路径在 Canvas-only 生产入口关闭后已无有效 renderer owner。
- 修改：
  1. 删除 `LegacyReaderPositionMigration` runtime 状态机及专属 JVM 测试文件。
  2. 从 `SourceChapterActivity` 删除 migration import、`legacyScrollMigrationCompletionCallback`、`shouldMigrateLegacyScrollPosition` 与 Canvas layout 的 prepare/capture/reload 分支。
  3. `saveCurrentScrollPosition` 直接把当前 renderer 可用的 viewport callback 传给 `persistReaderViewport`，不再包裹 migration lease；该 callback 仍保留给旧 page-finished bookmark/viewport owner，避免误删尚未拆除的独立职责。
  4. pause 保存不再等待 DOM callback；保存当前可用位置后立即继续原有本地/WebDAV 同步。
  5. 不清理、不重写 SharedPreferences 中旧 scrollY、viewport、native source/page position keys。
- 当前残留（明确留给任务811）：`LegacyReaderDomAnchorState` 中的 `pendingLegacyScrollMigration*` 字段、`LegacyReaderPageFinishedRestoreAdapter` 中的 dormant migration matching/old-scroll reader 分支及对应 adapter tests 仍存在，但已无 Activity migration producer；下一任务从该 adapter/state 中物理删除这些孤儿分支，不把它们误当成仍可用的 renderer 兼容功能。
- 回归源码：更新 `SourceChapterReadAloudHostContractTest`，锁定 Activity layout/save/pause 不再依赖 migration owner，并确认 migration adapter 文件已删除。
- 验证：Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN；未修改 workflow、未启动/取消 CI、未访问服务器、未修改原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：811。
