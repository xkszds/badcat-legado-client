# 第二类专属编号 820｜解除非阅读器 WebView 净化适配器对旧 reader host 的耦合

- 日期：2026-12-29；基于 main `4467480580cfbc36804e5c1d7180fc7811ccdf0c`；承接第二类任务818/819，并核对第四类 AdBlock/AdMark 登记簿与 `BadcatReadingEngineFactory` 暴露的通用 WebView adapter。
- 任务边界：正文 reader WebView renderer/fallback 已在818删除；第四类 WebView 注入/AdMark coordinator 仍作为非 reader WebView 能力保留。本轮不删除 `BadcatWebViewPurificationAdapter`、`requiresWebViewForUrl` capability query、AdMark/AdBlock 数据或页面注入策略。
- 改动：
  1. `WebViewPurificationInjectionLifecycle.begin` 删除无行为作用的 `hasScript` 参数；匹配当前 URL 就建立 generation ticket，即使该页没有注入脚本，也能使旧页面回调失效。
  2. `BadcatWebViewPurificationAdapter` 的 KDoc/回调注释改为 host-agnostic：evaluator 由拥有该 WebView 的调用方提供；本 adapter 不接管 WebSettings、JS enablement 或页面专属后续动作。删除对已退役 `LegacyReaderWebViewHost`、reader DOM restoration 和 shared JS lease 的描述。
  3. `requiresWebViewForUrl` 保留为非 reader WebView consumer 的 capability query；`BadcatReadingEngineFactory.webViewPurificationAdapter()` 明确为非 reader WebView adapter 入口。更新模型契约测试命名，继续锁定 Canvas reader 不消费该 capability query。
  4. WebView lifecycle 测试改用通用 host URL，并验证有脚本/无脚本页面均能建立 generation ticket。
  5. 更新第四类登记簿的 cross-category note：reader fallback 已退役，但通用非 reader WebView 注入与 AdMark/AdBlock 任务边界仍保留。
- 验证：NOT RUN；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层验收/APK；未修改 workflow、未触发/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：821。