# 第二类专属编号 740｜修复 MOBI/KF6/KF8 目录章节索引重复

- 日期：2026-12-28；基于 main e07c0b0eeb6459160258c81bf4529f841690515a；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：KF6/KF8 的 TOC append 只把列表位置写进 URL 前缀，却未设置 BookChapter.index；模型默认值为 0，而章节表对 (bookUrl,index) 有唯一约束，多个目录项会发生索引冲突，进度/缓存身份也不唯一。
- 修复：新增生产共用的 appendMobiTocChapter，KF6/KF8 两条路径均通过同一入口追加；以当前列表长度同时设置 index 与 URL 序号，并保留卷节点 skip 标记和前一章节 nextUrl 边界。前置章节已有 index 时继续顺延。
- 上游核对：固定上游 MobiFile 同样遗漏 index 写入；本地修复以 pinned BookChapter 的唯一索引契约和现有 Room 唯一约束为依据，限于 MOBI 目录生成，不改 KF6/KF8 正文段落拼接规则。
- 回归源码：新增 MobiFileChapterIdentityTest，覆盖前置章节后的连续唯一索引、卷节点 skip 语义、nextUrl 以及 KF6/KF8 共用生产追加器。
- 状态：生产源码与回归源码静态复核；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行。旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：741。

---
