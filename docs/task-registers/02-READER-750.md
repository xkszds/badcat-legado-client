# 第二类专属编号 750｜恢复 Legado 九宫格偏好并修正进度比较空值收窄

- 日期：2026-12-28；基线 main：`b1196c27e1b7ac1cc3b16aca0f8cc2ca41f6afde`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 失败证据：Run 51835787244 的 reader JVM job 在 `:app:compileDebugKotlin` 报告 `LegadoPageReaderView.kt` 对九项 `AppConfig.clickAction*` 的引用未解析；Run 51835787167 同 SHA 报告 `ReaderProgressSyncPolicy.kt` 对 nullable `BookProgress` 的属性访问无法通过编译。
- 修复一：在本地 AppConfig 补齐 pinned 上游 `pageTouchClick` 和九个 `clickActionTL/TC/TR/ML/MC/MR/BL/BC/BR` 的读写属性，全部读写既有 DefaultSharedPreferences/PreferKey；默认值逐项对齐 pinned AppConfig（pageTouchClick=0，九项为 2/2/1/2/0/1/2/1/1）。这使 Canvas 九宫格点击配置真正读写用户原有偏好，而不是新增偏好空间。
- 修复二：将 nullable `BookProgress?` 显式收窄为非空 `progress` 局部变量，再按 pinned 比较顺序判断本地/远端章节索引和 UTF-16 位置；不改变比较语义。
- 上游核对：固定版本 `AppConfig.kt` 的九宫格默认值与 `pageTouchClick` 默认值已逐项对照；`BookProgress.kt` 确认字段为 `durChapterIndex` 与 `durChapterPos`。
- 验证：仅完成 GitHub 源码与历史 CI 日志静态核对；本次未运行 Gradle/JUnit/Android instrumentation/CI，未构建 APK。提交使用 `[skip ci]`，不触发验证；此前两个失败 run 仍是失败证据，不能把本修复记作已通过。
- 安全边界：未修改原始 APK/数据、未访问服务器、未修改 workflow、未触发或取消 CI。WebView fallback 和旧阅读器保留。
