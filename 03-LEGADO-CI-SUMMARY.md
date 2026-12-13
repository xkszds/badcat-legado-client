# 第三类 Legado Runtime 验证简表

> 只保留覆盖范围、重要验证证据、最新登记与当前状态；不维护逐条 CI 流水账。登记序号不等于 Actions 次数或通过数量。

## 覆盖范围与作用

第三类覆盖固定上游 Legado 核心运行时：官方模型与无损序列化、AnalyzeRule/AnalyzeUrl、CSS/XPath/JSONPath/Regex、变量/替换、Rhino/JS bridge/BaseSource、HTTP/URL/headers/Cookie/TLS/retry、搜索至正文执行链、WebView/Android 宿主、缓存/持久化及分阶段测试。

**作用：** 以 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 为唯一兼容基准，记录真实差异、回归源码与验证状态；区分引擎缺陷和书源站点/网络故障。

## 当前状态

- 第三类登记至 **1060**；当前为六阶段第 2 阶段 AnalyzeRule / AnalyzeUrl。
- 第一阶段已由专用 Stage 1 Run #32 attempt 2 正式验收：Actions ID `48662230003`；集成契约 524/524、Room JVM 15/15、Android Room Instrumentation 65/65，均 0 failures/errors/skipped。
- 第二阶段新增回归测试源码尚未执行；不得以源码存在、GitHub 回读或第一阶段结果代替第二阶段验证。
- 1055 的非预期自动工作流结果：Stage 1 Run #445（Actions ID `49053933174`）与 #451（`49053995665`）均在 integration contract tests 步骤失败；Android debug Run #5966（`49054101896`）在 contract unit tests 步骤失败，APK assemble 被跳过。均不是获授权验证，不能视为通过；没有手动启动/取消。后续提交必须使用 `[skip ci]`。
- **未验证的编译风险：** Run #345（Actions ID `48975885014`）曾因 dispatcher 重复声明失败；7aa3201 清理重复 helper，3fd67f2 修正 DEFAULT/XPATH/JSON 分支代码块边界，但没有后续编译证据。
- 本轮没有运行 Gradle/单元测试、没有手动 dispatch/cancel CI、没有修改 workflow、没有构建 APK、没有使用服务器；原版 APK 和原版数据保持只读。后续文档/源码提交使用 `[skip ci]`。
- 1053 的 SourceRule Regex 已按上游移除本地输入/表达式/阶段/匹配/捕获组/输出/时间上限；这恢复了上游可执行范围，也带来灾难性回溯、CPU 长时间占用和大结果集内存耗尽风险。通用非 SourceRule helper 与净化 URL matcher 仍保留独立限制。

## 最新登记（1060）

- **1060（AnalyzeUrl page token 惰性尖括号匹配）：** 固定上游 `Pattern.compile("<(.*?)>")` 允许 page token 内容包含额外 `<`；本地 matcher 原先排除内部尖括号。现按上游惰性匹配并新增嵌套 token 回归源码。生产提交 `7063c591`；测试提交 `9b3add10`。未运行 Gradle/测试/CI，不代表验证通过。

- **1059（AnalyzeUrl URI 预编码与最终 query suffix 一致性）：** 修正 1058 后发现 resolver 中间 URI 仍按 `#` 截断、URL-option JS 原始后缀恢复不完整，造成 `?q=中文#chapter` 最终可能将 `%` 双重编码。现 resolver 预编码/恢复与最终请求统一按 first-`?` 完整后缀处理，保留空 `?`；新增 resolver 与 gateway 端到端回归源码。生产提交 `9d182fb0`；resolver 测试 `a1838885`；gateway 测试 `11a9bbe6`。未运行 Gradle/测试/CI，不代表验证通过。

- **1058（AnalyzeUrl GET/HEAD query 与 fragment 分割顺序）：** 固定上游按第一个 `?` 拆分，后缀全部作为 query（包括其后的 `#fragment`），OkHttp `encodedQuery()` 将 query 放在 fragment 前；空 query marker 保留。本地此前先按 `#` 截断，现修正为 first-`?` 语义并新增三项回归源码。生产提交 `bd736576`；测试提交 `491928b6`，HEAD 覆盖扩展 `eb9870c3`。未运行 Gradle/测试/CI，不代表验证通过。

- **1057（AnalyzeUrl URL-option headers 数值反序列化分支）：** 固定上游直接 JSON object 通过 `Any?` / `LONG_OR_DOUBLE` 保留 `3.0` 为 Double；JSON-string headers 经 `getHeaderMap()` 解析为 `Map<String, Any>`，通过 `MapDeserializerDoubleAsIntFix` 将 `3.0` 转为 Long。本地此前统一投影会改写直接对象的 header 文本。现按两种输入形态分流并新增回归源码。生产提交 `eab9e6af`；测试提交 `e2b98955`，fixture 修正 `cb1ab243`。未运行 Gradle/测试/CI，不代表验证通过。

- **1056（AnalyzeUrl POST body JSON/XML 识别边界）：** 固定上游 `String.isJson()` 仅检查 trim 后 `{...}` / `[...]` 首尾字符，不解析 JSON；`String.isXml()` 要求 trim 后同时以 `<` 开头、`>` 结尾。本地此前用 Gson 真解析 JSON，且 XML 只检查 startsWith(`<`)，会对 malformed-but-bracketed JSON 误做表单编码，并把未闭合 XML 误判为 XML。现按上游边界检查，新增 malformed JSON object/array、incomplete XML 与完整 XML 回归源码。生产提交 `83eb6f60`；测试提交 `a5bd660c`。未运行 Gradle/测试/CI，不能视为验证通过。

## 上一项登记（1055）

- **1055（AnalyzeUrl 内嵌模板与 AnalyzeRule 变量语义分离）：** 固定上游 `AnalyzeUrl.replaceKeyPageJs()` 对每个 `{{...}}` 直接调用 `evalJS()`；URL 阶段不把 leading-@ 表达式改派 AnalyzeRule，也不执行 AnalyzeRule `@get/@put`。本地 gateway 此前复用 parser 模板路径，导致两种语义串线。现增加 `analyzeUrlMode`：URL 模板始终走 JavaScript、跳过持久变量展开；gateway 仅对 `{{` 调用该阶段；parser-owned 模板保持原语义。新增 helper/gateway 回归源码。生产提交 `448e65c8`、`4aef75a7`、`7885908b`、`5b3192cc`、`2c9cc153`；测试提交 `1bb706f5`、`0a3046a3`。固定上游与 GitHub 回读完成；未运行 Gradle/测试/CI，不代表验证通过。

## 上一项登记（1054）

- **1054（AnalyzeUrl method/retry 默认值与旧合同记录复核）：** 对照当前 `main` 的 `LegadoUrlResolver`、`SourceRequestFactory`、`SourceHttpRequest` 与 `OkHttpSourceRequestClient`，确认普通请求仅 POST→POST、HEAD→HEAD、其余方法→GET；binary `type` 请求的 HEAD→GET；`retryCount` 默认 0，显式次数原样传递，transport 仅对可重试的已完成 HTTP 响应（非成功且非 3xx）按次数重试并关闭响应，不额外增加应用层 I/O retry，OkHttp 自带 `retryOnConnectionFailure` 仍启用。**未发现当前源码缺口**；修正 PoC-3 合同映射中仍声称支持额外 method、retry 默认 1，以及误称 `js/bodyJs`、`dnsIp/type` 被静默丢弃的过期条目。仅文档修正；未运行 Gradle/测试/CI，不能视为验证通过。

## 最新登记（1053）

- **1053（AnalyzeRule Regex 资源限制上游一致性）：** 固定上游 `AnalyzeByRegex.getElement/getElements` 与 `AnalyzeRule.replaceRegex` 不限制输入长度、正则长度、`&&` 阶段数、匹配数、捕获组数、替换输出长度或执行时间。本地 SourceRule 专用入口此前套用 8 MiB、2,000 字符、8 阶段、10,000 匹配、64 捕获组和 250 ms 上限，会拒绝上游可执行的书源。现 `evaluateSourceRuleRows`、`evaluateSourceRuleElementRow` 与 `replaceSourceRule` 按上游直接执行；通用非 SourceRule helper 与净化 URL matcher 仍保留独立限制。新增超限输入/表达式/阶段/匹配/捕获组/替换输出回归源码。**风险：** 恢复上游行为会重新暴露灾难性回溯、长时间占用 CPU 与大结果集内存耗尽风险；这是明确的兼容性取舍。生产提交 `142a56093883f8fae8d771e9417f595dea5f1534`、`17b8301c32ec2bc1748ec86f78b952c13e2fee0a`；测试提交 `20e9aae3b46f3cd038fdd427fccf7d3ac7908705`、`323b7daecac487d425de989cb40e4b18220d51d1`。固定上游源码与 GitHub diff 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

## 验证层次与授权

- 第一层：当前实现的功能/契约测试、固定版本 Rhino 依赖校验、受限 Rhino host 测试、第三类单元测试；必须整体完成后才可进入第二层。
- 第二层：八大类完整验收，需用户另行明确授权。
- 不启动/取消 CI、不修改 workflow、不运行测试或构建 APK，除非用户明确授权。六阶段开发顺序仍以 `AGENTS.md` 为准。

## 下一步

继续第二阶段固定上游 AnalyzeRule / AnalyzeUrl 剩余确定性差异审计，不重复 1047–1060。3fd67f2 dispatcher 编译修复仍未验证；未获授权不启动验证。
