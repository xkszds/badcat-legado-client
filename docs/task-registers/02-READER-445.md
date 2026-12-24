# 第二类专属编号 445｜章节加载生命周期回归测试源码兼容修正

- 日期：2026-12-24；基于 main `1b3bd2083cc57026061e7d864998c8d5778f6f6c`；承接任务 444。
- 静态复审任务444新增源码契约时发现测试本身误用 Kotlin `String.substringAfter`：把 Int 起始偏移传给第二参数（该参数是 missingDelimiterValue:String），会导致测试源码编译失败。
- 修复为先用 `substring(index)` 截取起始范围，再执行 `substringAfter`；断言目标仍覆盖 loadChapterAt 的最终 mainHandler completion，不改生产行为。
- 状态：测试源码静态复核完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。下一条第二类专属编号 446。

