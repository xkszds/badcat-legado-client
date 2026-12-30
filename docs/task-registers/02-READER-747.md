# 第二类专属编号 747｜限制高亮规则 JSON 导入导出的内存边界

- 日期：2026-12-28；基于 main dbacc223bebd9c1b68e742b9e4169d73057ad8a3；承接任务 738/745/746。
- 缺口：全局规则管理页通过 readText() 无界读取用户选择的 JSON，再交给 Gson 建立对象图；超大文件可能造成内存峰值/崩溃。导出同样一次性生成无上限 byte array。
- 修复：新增 UTF-8 bounded reader，在读取期间按字节计数，超过 8 MiB 立即拒绝后再进入 JSON parser；导出在持有 pendingExport 前检查相同字节上限，超限提示缩小选择范围，不截断、不部分导入。
- 回归源码：新增 ReaderHighlightRuleFileBoundsTest，覆盖多字节 UTF-8 精确上限、超限与非正限制；扩展 manager contract 锁定导入/导出都使用同一上限。
- 状态：生产文件读写调用点与回归源码静态复核；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行。
- 下一条第二类专属编号：748。

---
