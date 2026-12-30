# 第二类专属编号 513｜修正图片预览 contract 字符串插值并锁定双回调

- 日期：2026-12-24；基线 main `ad09a78509ae5acc9a0b65c72ef11024aec3b989`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task511 新增的 `ReaderImagePreviewContractTest` 用普通 Kotlin 字符串匹配生产源码中的字面 `$it`，但测试自身未转义美元符号，Kotlin 会将其解析为模板变量并产生 unresolved reference，导致该回归源码不能编译。另一个断言只检查调用字符串存在，未锁定两个章节预览回调都传入 alt。
- 修复：将匹配字符串中的美元符号转义为字面量 `\$it`；用计数断言确认 `onImageClick` 与 `onImagePreview` 两个章节图片预览调用都传递 `column.altText`，而评论图片预览仍使用原三参数调用。
- 回归源码：修正 `ReaderImagePreviewContractTest` 的 Kotlin 字符串模板错误，并新增两处调用数量断言。NOT RUN。
- 验证边界：这是静态发现并修复的测试源码编译缺陷；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；WebView fallback 保留。
- 下一条第二类专属编号 514。
