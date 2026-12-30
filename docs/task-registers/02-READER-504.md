# 第二类专属编号 504｜外部正文链接复用上游打开确认流程

- 日期：2026-12-24；基线 main `19657a96800eccef6798d500c8eabfc0ca681ee5`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Canvas 已将相对链接解析为安全的 HTTP(S) 目标，并优先处理同文档锚点/目录章节跳转；但剩余外部链接直接启动 `ACTION_VIEW`，绕过固定上游 `ContentTextView.click()` 使用的 `OpenUrlConfirmActivity`。用户无法在打开外部站点前确认目标，行为与旧阅读器不同，也削弱了书源正文链接的安全提示。
- 修复：外部链接分支改为启动仓库现有 `SourceOpenUrlConfirmActivity`，通过上游兼容 extra `uri` 传入已解析的 HTTP(S) URL。该 Activity 已负责 URL scheme/host 校验、展示目标地址和用户确认；用户确认后才执行 ACTION_VIEW。目录内章节跳转与同文档 fragment 定位保持原样。
- 调用链：Canvas link hit-test/TalkBack click → `onLinkClick` → `LegadoPageLinkTargetResolver` → 同文档锚点/目录章节优先；外部目标 → `SourceOpenUrlConfirmActivity(uri)` → `SourceExternalUrlPolicy` → 用户确认 → `ACTION_VIEW`。
- 回归源码：更新 `LegadoPageReaderLayoutCoordinatorContractTest.canvasExternalLinksUseThePinnedUserConfirmationGate`，检查内部导航仍优先、外部链接必须走确认 Activity，且回调不再直接构造 ACTION_VIEW；同时锁定确认 Activity 消费 `uri` 并在正向按钮后打开。
- 上游对照：固定上游 `ContentTextView.click()` 对 HTML link 使用 `OpenUrlConfirmActivity(uri)`；此修复在 Badcat 适配层复用现有兼容确认 Activity，不改变链接 URL 解析或 fragment 语义。
- 验证边界：仅静态生产调用链/回归源码/固定上游语义复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 505。
