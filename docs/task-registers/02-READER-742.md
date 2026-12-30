# 第二类专属编号 742｜修复 MOBI KF6 同一 section 多章重复正文

- 日期：2026-12-28；基于 main 1ea4e25cc6c615b74d4c65bff2c33554ea3a424b；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：KF6 NCX 的多个目录项可以指向同一个 page-break section 内不同 filepos；旧 getContentKF6 对每个目录项都读取整个 section，且只按 section.href 比较下一章边界，导致同一 section 的章节互相重复正文，或跨到下一章后才停止。
- 修复：新增 KF6 section slice resolver，以当前 TOC filepos 为起点；下一 TOC filepos 位于同一 section 时截断到该位置；下一章位于后续 section 时读取当前 section 剩余部分，并在进入目标 section 前停止。无下一章时保留读取到 section 末尾并继续后续未分章 section 的行为；非法起始位置 fail closed 返回 null。
- 上游核对：固定 KF6Book.getIndexByHref 按 section.end > filepos 定位，KF6Section 保存 start/end/length，原 getSectionText 返回整个 section；原 MobiFile 未按 TOC filepos 切片。本修复只在 MobiFile 章节内容装配层裁切，不改原始 section 解析和编码。
- 回归源码：扩展 MobiFileChapterIdentityTest，覆盖同 section 两章切片、跨 section 边界、无下一章和越界 filepos，并锁定生产路径使用 resolver。
- 状态：生产源码与回归源码静态复核；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行。旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：743。

---
