# 第二类专属编号 604｜修复高亮备注回归测试的 Kotlin 插值与类型断言

- 日期：2026-12-26；基线 main：3c7049d87f2fce09f4ed864a324f3c883278d796；承接任务603。
- 修复：将源码 token "$note" 在测试字符串中显式转义，避免测试自身引用未定义变量；备注字段断言改为检查 SelectionRange.note，而不是误认为绘制用 LegadoPageHighlightSourceRange 也携带备注字段。
- 不改变生产序列化格式、旧三字段兼容、UI、HTML/Canvas renderer 或数据。
- 状态：静态源码审查；Gradle/JUnit/Instrumentation/API28/35/CI/APK 未运行；使用 [skip ci]。下一条第二类专属编号605。
