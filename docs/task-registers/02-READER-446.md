# 第二类专属编号 446｜章节加载生命周期测试的函数体提取断言修正

- 日期：2026-12-24；基于 main `bec9a48a7523a370f7a07dac4e38e77941b0fd70`；承接任务 445。
- 复核任务444新增测试时发现：loadChapterAt 提取结果包含参数声明，直接断言整个字符串以函数体内生命周期 guard 开头会恒失败。
- 修复：测试先以函数体分隔符 `    ) {\n` 提取 loadBody，再对入口、stale worker 和最终 completion 分支执行断言；生产代码不变。
- 状态：源码契约静态复核完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。下一条第二类专属编号 447。

