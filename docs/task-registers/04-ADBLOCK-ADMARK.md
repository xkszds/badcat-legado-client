## 2026-12-29 cross-category update｜第二类任务 818–820

正文 reader WebView fallback 已退役（第二类818/819）。第四类 `BadcatWebViewPurificationAdapter`、`requiresWebViewForUrl` capability query 与 AdMark/AdBlock coordinator 仍保留给非 reader WebView consumer；它们不再参与 `SourceBookActivity` 的章节渲染或 fallback 决策。第二类820移除 adapter 注释中对已删除 `LegacyReaderWebViewHost`/reader DOM restore/shared JS lease 的耦合，并将 lifecycle ticket 简化为 URL + generation，不改变注入策略、AdMark 语义或 WebSettings 所有权。

---

# 第四类专属登记簿：AdBlock / AdMark

专属编号从 1 开始。归类依据是任务主要交付目标为原版广告净化、广告拦截、广告标记、WebView 广告注入、AdMark 服务或净化设置交互。

## 已分类记录

# 第四类专属编号 1｜WebView 净化注入异步回调不得覆盖后续文档设置

- 日期：2026-12-24；基于 main `3b68667fb9444d21f18e8d78f04ed7917a77501a`；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。此项主归属第四类 AdBlock/AdMark；第二类阅读器是使用 WebView fallback 的受影响调用方。
- 根因：`BadcatWebViewPurificationAdapter.onPageFinished()` 在注入脚本前临时开启 WebView JavaScript，并在 `evaluateJavascript` 完成回调中无条件按本次调用捕获的 `wasJavaScriptEnabled` 恢复。若章节文档在回调前切换，旧回调可能关闭新文档的 JavaScript；连续注入页面时，第二次调用还可能把第一次临时开启的 `true` 误认为原始设置，造成最终状态泄漏。
- 修复：新增纯 JVM 可测的 `WebViewPurificationInjectionLifecycle`，按每个 WebView 串行追踪 generation、当前 page URL 和首次注入前的原始 JavaScript 状态。每次页面完成（包括无注入脚本的页面）都会推进 generation；只有最新 generation 且 WebView URL 仍匹配的回调才恢复设置。若回调 URL 与 WebView 当前 URL 已不一致，则不注入且保留待恢复基线，交给下一次匹配页面接管。连续注入沿用最初状态；新页面无脚本时在 URL 匹配后恢复待处理状态。适配器以 WeakHashMap 关联 WebView 生命周期，避免强持有已销毁页面。
- 回归：新增 `BadcatWebViewPurificationAdapterTest`，覆盖旧文档回调跨章节、连续注入沿用原始设置、相同 URL 的旧 generation、无脚本页面 URL 不匹配时保留待恢复状态，以及过期 URL 不启动注入等场景。
- 上游对照：固定上游 `ReadBookActivity.updateParagraphMode()` 由原生 reader/paragraph views 同步切换，没有该 Badcat WebView 注入回调。任务只加固 Badcat 的 WebView 广告注入生命周期，不改变 Legado 阅读器模式或 AdBlock/AdMark 规则语义。
- 边界：修复只解决净化脚本回调对后续 WebView 文档 JavaScript 设置的竞态；不删除第二类的 WebView fallback，不改变注入策略，不宣称新旧阅读器整体等价。
- 状态：生产适配器与纯 JVM 回归源码、第四类登记簿、快速启动和构建状态同步。仅做 GitHub 源码静态复核；Gradle/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第四类专属编号为 2。

## 待恢复/核对

其余全局登记记录尚待恢复原始正文；不根据文件名或相邻任务编号推断归属。


## 2026-12-24 cross-category note｜第二类阅读器 448

- 当 Badcat WebView injection toggle + script 对当前 HTTP(S) page 生效时，Canvas reader 现在会 fail closed 到 WebView fallback，保证已验证的自定义 DOM 注入不被原生 renderer 静默跳过。
- 这不等于 AdMark 已执行：`markRules` 仍是 opaque values；原始 onDeleteAd bridge 的调用签名、DOM 删除语义、长按标记流程和真实 WebView Provider 验收仍待原始 DEX/运行证据。禁止将 markRules 当 CSS selector 或自行构造回调协议。


## 第四类专属编号 2｜恢复 AdMark DEX callback contract（2026-12-24）

- 证据文件：Library 中原版 坏坏猫_1.5.0.5(2).apk SHA-256 a62c16d99547854ff313f229649762f2d7898b4e2e0dc66574df4c43fa62480e；脱壳 DEX ZIP com.hhm.verticalsearch.zip SHA-256 f747fa1c684ef568e3da1d857dbebdcbb7687e2db4c58a4390282948f5681d10。原 APK 只读检查，未修改。
- DEX 已确认：registerWebViewHandler 注册 JSBridge handler 名 adMark；handler 进入 WebViewInjectHelper.handleAdMark，读取 JsAdMarkInfo(host, markRule, urlPattern)，校验 markRule/页面 URL 并显示“确定标记该广告？”确认框。
- 确认后创建 DbAdMark（host、urlPattern、markRule、isServer=false、version=0、时间戳与 ID），经 AdMark presenter/repository 提交报告；API 字符串路径为 adMark/issued 与 adMark/report。Protobuf AdMarkRuleItem 字段为 urlPattern + repeated markRules；AdMarkReportRequest 字段含 host、markRule、urlPattern、base。
- 报告成功后，原逻辑将单个 markRule 放入一项 ArrayList，序列化成 JSON 字符串（形如 ["rule"]），再调用 CustomWebView.callHandler("onDeleteAd", payload, callback)。原 APK 的 WebViewJavascriptBridge.js 暴露 _handleMessageFromNative；页面侧 onDeleteAd handler 执行 DOM 删除。现有 webViewDeleteCallbackPayloads() 只构造 payload，不执行 transport。
- 仍未迁移：新 app 尚未接入原 JSBridge queue transport / adMark handler、issued/report API 与认证、确认 UI、页面侧 onDeleteAd handler。不得把 opaque markRules 当 CSS selector；不得仅因 payload 形状正确就宣称广告删除闭环完成。
- 回归：新增 payload JSON 转义测试；静态 DEX/源码审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。下一条第四类专属编号为 3。
