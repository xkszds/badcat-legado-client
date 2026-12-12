# 第三类 Legado Runtime 验证简表

> 只保留覆盖范围、重要验证证据、最新登记与当前状态；不维护逐条 CI 流水账。登记序号不等于 Actions 次数或通过数量。

## 当前状态

- 第三类登记至 **1039**；当前处于六阶段第 2 阶段 AnalyzeRule / AnalyzeUrl，固定上游为 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一阶段已由专用 Stage 1 Run #32 attempt 2 正式验收；第二阶段新增测试源码尚未执行，不得视为通过。
- **Run #345（Actions ID 48975885014）于 2026-12-12 失败：** integration-contract compileKotlin 报 LegadoRuleExpressionDispatcher.kt 中 unsupportedSourceRule(String) 重复声明。提交 7aa3201 后 GitHub 回读确认重复声明已清理，但未重跑 CI，修复仍未验证。
- 本轮未运行 Gradle、单元测试、CI 或 APK 构建；未启动/取消 CI，未修改 workflow，未使用服务器；原版 APK 和原版数据继续只读。

## 最新登记（1039）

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

## 下一步（1040）

继续第二阶段，审计固定上游 AnalyzeUrl(headerMapF=...) 的显式 header-map override：确认它如何整体替代 BaseSource source/default/login headers，以及本地 java.ajax/connect 对应入口是否错误地继续合并书源 headers。仅在当前 main 和固定上游差异确认后修改；不提前接入第三阶段动态 BaseSource/Rhino header 执行。
