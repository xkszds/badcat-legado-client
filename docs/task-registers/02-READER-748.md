# 第二类专属编号 748｜将高亮规则 JSON 导出限制前移到序列化过程

- 日期：2026-12-28；基于 main 9e29fcb55ca37db68e2d11e5dc9124ea0e54133d；承接任务 747。
- 复核发现：任务747 的导出在 Gson 先生成完整 String/ByteArray 后才检查 8 MiB，虽然阻止了超限文件写出，但没有限制序列化峰值内存。
- 修复：新增受限 ByteArrayOutputStream，Gson 通过 UTF-8 Writer 直接序列化；每次写入前检查剩余容量，达到 8 MiB 即拒绝，避免先构造完整超大 JSON 字符串。导入仍使用任务747的流式字节上限。
- 回归源码：新增 ReaderHighlightRuleFileEncodingBoundsTest，覆盖 UTF-8 精确上限、超限写入中止和非法上限；manager contract 改为锁定 bounded encoder 实际调用。
- 状态：生产导出调用链与回归源码静态复核；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行。
- 下一条第二类专属编号：749。

---
