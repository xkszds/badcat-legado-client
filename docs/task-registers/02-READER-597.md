# 第二类专属编号 597｜修复词典图片预览空值与选区契约断言

- 日期：2026-12-26；基线 main：`3321214e376557ecd4606d6eed7da07b9d65d075`；承接任务 596；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复：ImageSpan source 先经过 nullable/blank 过滤，再传给 PhotoDialog；避免对 Java platform nullable source 使用 !!。不改变图片加载、触摸坐标和旧阅读器 fallback。
- 回归修复：SourceChapterReadAloudHostContractTest 中替换规则 JSON 的 `$useRegex` 源码 token 使用 Kotlin 转义；词典测试按实际函数边界检查 chooser/query/button handler，更新多词典方法签名、imageGetter/PhotoDialog/dismiss cleanup 断言；不再把 DictRule.buttonClick 错误断言在 query 函数体。
- 相关任务596：可配置选区操作栏/更多菜单已经写入 main，配置 key 与 pinned TextSelectMenuConfig 对齐；保留 Badcat AlertDialog 交互。
- 状态：仅静态源码复核，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK；使用 `[skip ci]`。下一条第二类专属编号：598。
