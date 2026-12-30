# 第二类专属编号 761｜锁定空白折叠后的正文坐标映射

- 日期：2026-12-28；承接第二类任务760；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 本次写入：扩展 HTML Spanned parser instrumentation 回归，针对 `white-space: normal` 在连续空格/tab/换行折叠后，精确断言可见后续文本的 source→layout 与 layout→source 坐标一致；同时锁定被折叠的源空白仍映射到折叠后边界。
- 保护目标：书签、文本选择、章节阅读进度和章节内锚点均复用同一 UTF-16 source/layout map；仅检查字符串长度不足以证明这些调用方坐标正确。
- 保留边界：HTML `<pre>`、`pre-wrap`、`pre-line`、`nowrap`、`break-spaces` 继续 fail-closed。尚未将保留空白语义迁入 Canvas；不得仅移除 fallback gate。
- 本次未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；不将新增回归断言记作验证通过。旧阅读器主体与 WebView fallback 保留。
