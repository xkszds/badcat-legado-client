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


## 第四类专属编号 3｜补齐原版 AdBlock / AdMark 净化体系证据与执行边界（2026-12-29）

- 基线：main `e3cc414acdc747e0f4c251fb8e4421579ae6075b`。本记录承接第四类编号 1（WebView 注入生命周期）与编号 2（AdMark DEX callback contract）；本次是只读逆向证据归档，不代表新 app 已完成原版净化移植。
- 原版资产与机制边界：
  - `assets/js.proto` 是 WAP 搜索结果净化脚本包（约 407,556 bytes；scriptCode 约 405,134 bytes，另含 version/signature/bookDetailScript）。脚本含百度、360、搜狗、神马搜索注入器，使用 MutationObserver/XHR 处理动态结果，按 WAP 小说/漫画/视频 Host 列表过滤并聚合搜索结果，再经 WebViewJavascriptBridge 的 `onBookInfo` 回传原生。它不是章节正文过滤脚本，也不是 AdBlock 服务端下发脚本。
  - AdBlock 的页面广告过滤是独立 WebView 管线：`CustomWebChromeClient.onPageFinish()` → `handleAdBlock()` → `WebViewInjectHelper.initWebViewGetAdUrlPatternList()`；本地没有 URL pattern 时通过页面桥接 `getInfoFromJS` 取回并持久化 pattern 列表，再交由页面侧 helper 处理匹配广告元素。
  - 另有 `CustomWebChromeClient.onReceivedTitle()` → `handleInjectAdBlock()`，从 `key_ad_block_js_inject` 读取 JS 并通过 `loadJS()` 注入。该 JS 与 `assets/js.proto` 的 WAP 搜索脚本是不同来源、不同用途。
  - AdMark issued response 包含 code/message/version/markItems/adBlockJsInject；markItems 按 host 分组，AdMarkRuleItem 保存 urlPattern 与 repeated markRules。urlPattern 是 JSON 整数数组，原版转为斜杠分隔模式并匹配 URL；markRules 不能据此推断为 CSS selector。
  - 用户在网页长按标记广告时，JSBridge `adMark` → `WebViewInjectHelper.handleAdMark()` → JsAdMarkInfo 校验与确认 → DbAdMark 本地保存 → AdMark report；成功后将单个 markRule 包装为 JSON 字符串数组，经 `callHandler("onDeleteAd", payload, callback)` 交给页面侧删除。原生 DEX 已确认 bridge 名称和 payload 形状，但页面侧 DOM 删除脚本语义仍未完整恢复。
- 关键区分：WAP 搜索结果净化、AdBlock URL-pattern/页面脚本过滤、AdMark 用户标记与服务同步，是三条不同链路；不能与 Legado ReplaceRule 或第五类 PPRule 合并。PPRule 的 `trans.proto`、小说/漫画/视频规则及 TransEngine 执行链归第五类，不在本第四类记录中实现或计数。
- 当前 app 状态与缺口：
  - 已有独立的原版广告过滤开关、注入脚本设置、Badcat WebView purification adapter、AdMark 本地模型/存储与 URL-pattern matcher；保留为非 reader WebView consumer 使用。
  - 第二类任务 818/819 已删除正文 reader WebView renderer/fallback，任务 820 解耦通用 adapter。故第四类 adapter 不再接入章节 Canvas 阅读链，只能服务非 reader WebView；不得将历史 reader 注入记录描述为当前章节净化能力。
  - 尚未闭合：原版完整页面侧 AdBlock JS / getInfoFromJS 实现、AdMark issued/report 网络契约与认证、JSBridge queue transport、adMark handler/确认 UI、页面侧 onDeleteAd DOM 删除实现，以及与当前非 reader WebView host 的真实端到端验收。不得猜测私有 API、伪造凭据、将 markRules 当 CSS/JS 执行。
- 证据来源：用户 Library 中原版坏坏猫 1.5.0.5 APK 与脱壳 DEX ZIP，只读解析；对应详细记录见 `docs/badcat-original-purification-evidence.md`。未修改 APK/DEX/原始数据，未访问服务器，未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。
- 下一条第四类专属编号：4。


## 第四类专属编号 4｜明确 AdBlock 设置仅作用于非阅读器 WebView（2026-12-30）

- 第二类任务 818/819 已物理退役正文 reader WebView renderer/fallback，820 已将第四类 adapter 与 reader lifecycle 解耦；但广告设置页仍把脚本描述为“网页阅读场景”能力，容易误导为 Canvas 正文阅读仍会执行该脚本。
- 修正设置页开关名称与说明：明确它只控制非阅读器 WebView 中用户已配置的网页过滤脚本；Canvas 正文阅读不消费该设置。没有扩大脚本注入范围，也没有把手动脚本配置描述为原版 AdBlock URL-pattern 自动净化已完成。
- 只读复核原版 APK（3,177 个 ZIP entries）：相关独立资源为通用 assets/WebViewJavascriptBridge.js 与 WAP 搜索用途的 assets/js.proto；两者均不包含 getInfoFromJS 或 onDeleteAd 字符串。DEX 已确认的 handler 名称与 payload 形状不足以恢复页面侧函数实现。没有访问服务器。
- 仍未闭合：原版 AdBlock getInfoFromJS 页面实现/完整注入脚本、AdMark issued/report 与认证、adMark bridge/确认 UI、页面侧 onDeleteAd DOM 删除语义和非 reader WebView 端到端验收。不得用猜测 CSS selector、DOM 删除脚本或私有 API 替代证据。
- 新增 BadcatPurificationModelsTest.purificationSettingsDescribeOnlyNonReaderWebViewScriptScope 回归源码；未运行 Gradle/JUnit/Instrumentation/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/DEX/原始数据。
- 下一条第四类专属编号：5。
