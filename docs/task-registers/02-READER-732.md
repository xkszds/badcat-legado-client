# 第二类专属编号 732｜旧 WebView fallback 仅路由顶层导航

- 日期：2026-12-28；基于 main `3b8a2ceb303bf41b5b01097e8b65fa0103084010`；承接任务731；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：现代 `shouldOverrideUrlLoading(WebResourceRequest)` 对所有请求都调用 Activity 导航路由，没有检查 `isForMainFrame`。嵌入章节中的 iframe/子框架导航会被当成主文档链接拦截，可能破坏旧章节中嵌入内容的加载与交互。
- 修复：WebView 已销毁仍拒绝导航；现代 callback 对明确的子框架请求返回 `false`，交由 WebView 自己加载；仅主框架请求进入既有 Activity 安全路由。请求为空/URL 无效仍 fail-closed；旧字符串 callback 保持原行为。
- 回归源码：扩展 `SourceChapterReadAloudHostContractTest`，锁定子框架 guard 先于 URL 解析和 Activity dispatch，且销毁/无效请求仍被拒绝。
- 上游对照：固定 Legado `ReadBookActivity.kt` 未提供对应的 Badcat 顶层 Activity 路由实现；该边界属于 Android `WebResourceRequest.isForMainFrame` callback 契约，不改 Legado 规则/正文数据语义。
- 验证边界：仅进行源码静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI/构建/APK。未修改 workflow、未访问服务器、未操作原始 APK/数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：733。

---

