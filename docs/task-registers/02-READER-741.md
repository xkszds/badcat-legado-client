# 第二类专属编号 741｜修复 MOBI KF8 最后一章丢失首个 section

- 日期：2026-12-28；基于 main cc4d7aeec1f0626a7a0adb5b1c547c690708a00d；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：KF8 正文始终先调用 getTextByHref(chapter.url, nextSectionHref)。最后一章没有 nextUrl 时，上游解析器的 next position 为空并返回空字符串；后续 section 循环从 section.next 开始，导致当前章节首个 section 被跳过。
- 修复：生产路径新增 resolveMobiKf8InitialSectionContent；存在可解析的下一位置时保留有界片段读取，最后一章/无效下一位置时读取当前 section 全文；有界读取抛出异常时回退当前 section，避免静默丢失开头正文。
- 上游核对：固定 KF8Book.getTextByHref 在 nextPos 为空时明确返回空串；getSectionText 可读取完整当前 section。修复仅调整 MobiFile KF8 初始 section 选择，不改 KF6、章节拼接顺序或资源解析。
- 回归源码：扩展 MobiFileChapterIdentityTest，覆盖无 next position、正常有界读取、无效范围回退及生产调用链接线。
- 状态：生产源码与回归源码静态复核；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行。旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：742。

---
