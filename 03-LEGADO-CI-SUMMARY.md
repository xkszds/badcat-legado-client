# 第三类 Legado Runtime 验证简表

> 只保留覆盖范围、重要验证证据、最新登记与当前状态；不维护逐条 CI 流水账。登记序号不等于 Actions 次数或通过数量。

## 当前状态

- 第三类登记至 **1041**；当前处于六阶段第 2 阶段 AnalyzeRule / AnalyzeUrl，固定上游为 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一阶段已由专用 Stage 1 Run #32 attempt 2 正式验收；第二阶段新增测试源码尚未执行，不得视为通过。
- **Run #345（Actions ID 48975885014）于 2026-12-12 失败：** integration-contract compileKotlin 报 LegadoRuleExpressionDispatcher.kt 中 unsupportedSourceRule(String) 重复声明。提交 7aa3201 后 GitHub 回读确认重复声明已清理，但未重跑 CI，修复仍未验证。
- 本轮未运行 Gradle、单元测试、CI 或 APK 构建；未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK 和原版数据继续只读。

## 最新登记（1041）

**1041（跨阶段修复 AnalyzeUrl 显式 `headerMapF` 覆盖与精确 `proxy` 提取）：** 用户明确授权为修补兼容错误越阶。本轮按固定上游 `AnalyzeUrl(headerMapF=...)` 和 `JsExtensions.connect(url, header, callTimeout)` 修复此前 1040 审计确认的缺口，并覆盖 1041 的 proxy 顺序：
- `SourceRequestFactory.create(..., headerMapOverride=true)` 将显式 map（包括空 map）作为唯一选中的 header map，不解析/合并 BaseSource source headers；null/无效 JSON 在 Rhino bridge 处回退普通 connect 路径。
- 精确小写 `proxy` 在选中的 map 中先被提取为代理配置并从普通 headers 移除；普通 URL-option headers 是在 source proxy 提取后再合并，因此 URL-option 的 `proxy` 保留为普通 HTTP header；大小写不同的 `Proxy` 也不触发提取。
- 显式 override 不注入默认 User-Agent，并在 `SourceHttpRequest.bypassLoginHeaders` 标记下阻止 `SourceLoginSessionRequestClient` 重新注入保存的 login headers。
- `RhinoSafeSourceJavaExtensions.connect(url, headers)` 区分 null/解析失败与合法空 map：前者继承 source headers，后者清空 source headers；非空 map 完全替代 source headers。通过专用 override callback 接入生产 `BadcatReadingEngineFactory`；未接线的 override callback fail-closed。
- 新增/扩展 SourceRequestFactory 回归：非空 override、空 map 清除、source proxy 不泄漏到 override、override proxy 提取、URL-option proxy 保留普通 header、精确大小写、malformed source header 不参与 override；新增 login session bypass 回归和 Rhino connect null/empty/non-empty 区分回归。
- 生产提交：`020912ee2bc70c245914ab4aa6a9e2a9d6a5c813`、`5adc8073061c870016f0436ba162dc9035fce0b7`、`4216169af10a3b6b725acc0a18af2f38fa089d45`、`a384a765cb002a33a0487089162a22c5255de63e`、`ba6738d89b0a3619fa36e26d27096d2ec9fc1ca3`、`46ed8e62d4b06e572f99be89207d614626f45dda`、`be68dabb6ca5f062f10272229ce9cf906702c647`、`0481ed23613332b265e754bcb45ecbcfd0fe0f5e`；测试提交：`3b46ddf17e0fd9d881e7ad60f0b51d182a03db39`、`faeeb06e268735b82ff2ae21ae95fdced78310d5`、`e1572a05927270bb9bb7c050dc4205e69115b0c2`、`f7095ccffbffc4a3e5b1872f052d6bded7bb4c66`。
- 已从 GitHub 回读修改文件并核对接线；未运行 Gradle、测试、CI 或 APK 构建，因此新增回归源码**尚未执行，不代表通过**。未启动/取消 CI，未改 workflow，未用服务器；原版 APK/数据保持只读。

**1040（AnalyzeUrl 显式 `headerMapF` 覆盖语义审计；审计完成，桥接修复延后第三阶段）：** 固定上游 `AnalyzeUrl` 构造器先执行 `(headerMapF ?: source?.getHeaderMap(hasLoginHeader && isLoginHeaderSite(mUrl)))`，因此任何非 null `headerMapF`（包括空 Map）整体替代 BaseSource source headers、默认 User-Agent 与 login headers；null 才回退 BaseSource headers。选中的 map 中精确小写 `proxy` 在初始化时提取为代理配置并从普通 header 移除；之后 URL-option `headers` 仍按精确键名写入/覆盖该 map。固定上游 `JsExtensions.ajax(url)`、`connect(url)` 不传 `headerMapF`，应继承 source headers；`connect(url, header, timeout)` 将可解析 JSON header map 作为非 null override 传入，`{}` 也会清空 BaseSource headers，null/解析失败则回退 source headers。当前本地 `RhinoSafeSourceJavaExtensions.connect(url, headers)` 将 `null` 与 `{}` 都解析成空 Map，再经 `RhinoSourceScriptRuntime.sourceHttpRequest` → `BadcatReadingEngineFactory` → `SourceRequestFactory.create`；factory 始终合并 source headers 与显式 headers，故非空 override 仍错误保留 source headers，空 override 也无法表达“清空”。`java.ajax(url)` 无显式 header-map 参数，继承 source headers 属正确方向，不应误改为 override。该缺口位于 Rhino Java bridge 与 login-session policy 的联动：若仅修改 request factory 而不同时抑制 `SourceLoginSessionRequestClient` 注入的 login headers，仍无法复现上游完整 override 语义。因此本轮只完成静态审计，不改产品代码/测试，不提前进入第三阶段。无 Gradle、测试、CI、APK、服务器操作；原版 APK/数据保持只读。

**1039（AnalyzeUrl 默认 User-Agent 与 URL-option header 顺序）：** 固定上游 BaseSource.getHeaderMap() 先解析 source headers；若不存在任何大小写变体的 User-Agent，先插入 AppConfig.userAgent；再按 hasLoginHeader 与初始 URL 同站判断合并 login header；AnalyzeUrl.analyzeUrl() 最后按精确键名应用 URL-option headers。此前本地 transport 在所有 headers 合并后才尝试补默认 UA，导致仅提供小写 user-agent 的 URL-option header 错误抑制默认 UA。现为 SourceHttpRequest 增加显式默认 UA 插入时序标记：默认 UA 在 URL-option headers 之前加入；精确 User-Agent option 替换默认值，大小写不同的 option key 与默认 UA 并存；直接 transport 调用保留原 fallback。新增 factory 与真实 socket transport 回归源码。生产提交 ba3ad8d5e98d1a7d3db0161bcf7fd67b99b80dd5、6542b08f7bf4a90a1b5ab9a7e988ea7db58326ab、3bea0e1da8d22929de2b5d24fe6cb6415aa14623；测试提交 a8ef49ac00402aabe305d92ea8d73064942f7139、bfae02067e7cba02f99946ed29e24d527a5e45c5。固定上游对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不视为验证通过。**阶段边界：** 当前 SourceLoginSessionRequestClient 仍把 login headers 以大小写不敏感方式在 URL-option headers 之后覆盖，并未实现上游 isLoginHeaderSite() 同站门禁；动态 source header JS 与 putLoginHeader() 的 CookieStore side-effect 也尚未接入。这些属于第三阶段 BaseSource/Rhino host adapter，不在本次第二阶段改动范围，必须在第三阶段按固定上游一并修正。

## 覆盖范围

1. 官方模型与无损序列化：BookSource、Book、BookChapter、ReadConfig、未知字段及导入导出。
2. AnalyzeRule / AnalyzeUrl：CSS、XPath、JSONPath、Regex、变量、替换、scalar/collection、URL/options、headers、cookies、TLS、重试与超时。
3. Rhino、java.*、BaseSource、jsLib/mainJs、JS bridge、作用域、取消与执行限制。
4. 搜索、分页、详情、目录、章节 URL、正文、换源与上下章。
5. Android/WebView 宿主、持久化、缓存与 Badcat 集成。
6. 契约、单元、集成、Instrumentation、固定上游对照和分阶段真实书源验证。

## 重要验证证据

- **第一阶段正式验收通过：** Run #32 attempt 2（Actions ID 48662230003，SHA 20d20e29afc6af4f02b56c44b626ce83705cb668）；集成契约 524/524、Room JVM 15/15、Android Room Instrumentation 65/65，均 0 failures/errors/skipped。
- **当前未解决验证项：** Run #345 的编译修复尚无后续验证；第二阶段新增测试源码尚未执行。不得用 Run #32 的第一阶段结果替代第二阶段验证。

## 下一步（1042）

**1042（BaseSource 登录头同站门禁与 URL-option 覆盖顺序）：** 对照固定上游 `isLoginHeaderSite(mUrl)` 和 `BaseSource.getHeaderMap()`，修正普通 source 请求的登录头同站判定，以及登录头与 URL-option headers 的精确键名/优先顺序。允许跨阶段修改所需 host/request model，但不得改变已修复的 headerMapF override bypass 语义；补回归测试，未经授权不启动 CI。
