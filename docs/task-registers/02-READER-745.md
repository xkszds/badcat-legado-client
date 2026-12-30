# 第二类专属编号 745｜修复高亮规则管理 contract 的编译与实际调用断言

- 日期：2026-12-28；基于 main 1c893b2bf30ee657e6dee975a2aa1a163fb369c5；承接任务 738–739。
- 缺口：SourceChapterHighlightRuleContractTest 使用 assertFalse 却未导入；同时管理页 contract 断言 DAO insert/update(candidate)，但生产实现实际先计算 maxOrder 并调用 insert(candidate.copy(order = nextOrder))，编辑则从 Room 重读 latest 后 update(latest.copy(...))。这会造成测试编译失败及错误的源码契约断言。
- 修复：补齐 JUnit assertFalse import；将 contract 断言改为与真实生产调用一致的候选插入排序和 latest-copy 更新入口，不改业务实现。
- 依赖核对：app/build.gradle.kts 使用 JUnit 4.13.2，assertFalse/assertTrue 均为可用 JUnit API。
- 状态：对照管理 Activity、DAO 方法签名、实体字段及测试断言做静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK。
- 下一条第二类专属编号：746。

---
