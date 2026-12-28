# 第二类专属编号 811｜删除 PageFinishedRestoreAdapter 中的孤儿像素迁移分支

- 日期：2026-12-28；基于 main `194dcbb8357fa54e4ed502d1947d1f8e87cf02f8`；承接任务810。
- 任务810已删除 Activity 中的 migration producer、Canvas layout gate、save completion lease 与 pause wait；因此 PageFinishedRestoreAdapter 的 migration lease matching、readLegacyScrollY 兜底和 stale viewport suppression 已没有任何生产创建者。
- 修改：
  1. 从 `LegacyReaderPageFinishedRestoreAdapter.Plan` 删除 migration chapter/document identity 与 match 字段。
  2. 从 `consume()` 删除 `readLegacyScrollY` 参数、migration lease 比对、额外旧 scrollY 读取与 viewport suppression；只保留 bookmark fallback target 和当前 viewport item/offset。
  3. 从 `SourceBookActivity` 移除传给 planner 的旧像素读取 lambda。
  4. 删除 adapter tests 中只覆盖 migration lease 的两个场景，更新 bookmark planner 调用签名；保留匹配/过期书签、viewport 与 native fallback 相关测试。
  5. `LegacyReaderDomAnchorState` 的 `pendingLegacyScrollMigration*` 两个字段和清理方法暂时保留但已无生产消费者；任务812继续删除字段并更新 state tests。
- 数据边界：不清空、不重写任何旧 scrollY、bookmark、viewport 或 native position preferences；旧 DOM-only anchor 无法恢复的情况仍按已授权的 Canvas-only 退役策略处理。
- 回归源码：更新 `LegacyReaderPageFinishedRestoreAdapterTest`；SourceChapterActivity contract 已由任务810锁定 Activity migration producer 不存在。
- 验证：Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：812。
