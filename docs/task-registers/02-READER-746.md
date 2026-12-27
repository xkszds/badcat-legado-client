# 第二类专属编号 746｜闭合高亮规则导入导出的 Activity 销毁回调

- 日期：2026-12-28；基于 main a09c4011c495262511a4e490fb3f4b37162701ea；承接任务 738/739/745。
- 缺口：全局规则管理页的 reload/mutate 回调已有 isFinishing/isDestroyed fence，但文件导入和导出完成回调没有；用户在文件操作期间退出 Activity，worker 仍可能把 Toast/刷新操作投递到已销毁 Activity。
- 修复：导入/导出 worker 完成后，main handler 回调先检查 isFinishing/isDestroyed；文件 I/O 与 Room 导入仍完成其已启动操作，但不再访问已销毁 UI。扩展 contract 锁定两个 callback 都有生命周期 fence。
- 状态：对照 reload/mutate 既有生命周期模式做静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK。
- 下一条第二类专属编号：747。

---
