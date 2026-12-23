# 第二类专属编号 436｜HTML parser Kotlin 正则转义修正

- 日期：2026-12-24；基于 main `e074154f7c4f6af6e6753101747c40af358b3ad7`；承接任务 435。
- 根因：任务 435 的 parser 编辑中，三个普通 Kotlin 字符串内的正则 `\\s` 被误降为单反斜杠 `\s`，使 Kotlin 普通字符串出现非法转义并阻断编译；新加入的三引号 raw regex 使用单反斜杠则是正确的，不能一概替换。
- 修复：只恢复 HTML closing-tag 与 attribute 正则普通字符串的双反斜杠；保留 font-feature-settings raw regex 的单反斜杠。新增源码契约锁定普通 Kotlin 字符串与 raw regex 的不同转义规则，避免后续自动编辑再次破坏。
- 回归：新增 ReaderCssDocumentTest 检查三个普通字符串正则含 Kotlin escaped whitespace，并拒绝单反斜杠错误形态。
- 状态：生产 parser 转义已修正，源码契约已补，完成静态逐行检查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号为 437。

