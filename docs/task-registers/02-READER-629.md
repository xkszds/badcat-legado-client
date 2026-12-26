# 第二类专属编号 629｜修正 fallback 状态回归测试的方法嵌套结构

- 日期：2026-12-26；基线 main：`c0e5d4f446b23ff03cc05fc15ce06b00f074de1a`；承接任务 628；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：任务628新增的 `staleAsyncFallbackCompletionCannotClearAReplacementAnchor` 因文本插入位置落在 `stateStartsWithoutPendingLegacyOrNativeAnchors` 方法体内部，虽然源码文本包含测试函数名，但 Kotlin 不允许在该位置声明带 `@Test` 的局部函数，测试源码会编译失败。
- 修复：重写 `LegacyReaderDomAnchorStateTest` 为三个同级测试方法；保留默认状态、精确 viewport ownership、同段落新 offset、不同段落新 viewport，以及旧 expectedAnchor 不得清理新 fallback identity 的断言。生产逻辑不变。
- 回归源码结构复核：确认三个 `@Test` 均直接位于测试类作用域，不嵌套在其他函数体内；JUnit `assertFalse` 导入存在。
- 状态：测试源码静态结构审查；未运行 Kotlin/JUnit/Gradle 编译、Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：630。
