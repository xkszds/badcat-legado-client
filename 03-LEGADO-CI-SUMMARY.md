# 第三类 Legado Runtime 验证简表

> 只保留覆盖范围、重要验证证据、最新登记与当前状态；不维护逐条 CI 流水账。登记序号不等于 Actions 次数或通过数量。

## 当前状态

- 第三类登记至 **1052**；当前处于六阶段第 2 阶段 AnalyzeRule / AnalyzeUrl，固定上游为 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一阶段已由专用 Stage 1 Run #32 attempt 2 正式验收；第二阶段新增测试源码尚未执行，不得视为通过。
- **Run #345（Actions ID 48975885014）于 2026-12-12 失败：** integration-contract compileKotlin 报 LegadoRuleExpressionDispatcher.kt 中 unsupportedSourceRule(String) 重复声明。提交 7aa3201 后 GitHub 回读确认重复声明已清理，但未重跑 CI，修复仍未验证。
- 本轮未手动运行 Gradle/单元测试、未手动 dispatch/cancel CI、未构建 APK；但此前逐文件提交到 main 自动触发 push Actions。四个运行 49003853731、49003872739、49004167502、49004171919 均在 LegadoRuleExpressionDispatcher.kt:825–858 编译失败，四个中间运行 49003857815、49003860828、49003865024、49003868603 被后续 push 自动取消。已在 3fd67f2 对 dispatcher 缺失的 when 分支代码块边界作 source-only 修复，未重新验证。未修改 workflow、未使用服务器；原版 APK 和原版数据继续只读。

## 最新登记（1052）

- **1052（AnalyzeRule Regex 多段无匹配短路）：** 固定上游 `AnalyzeByRegex.getElement/getElements` 在每一段 `&&` 执行前先检查 `matcher.find()`；中间阶段没有匹配时立即返回 null/空集合，不会把空字符串传给下一段继续匹配。本地 `evaluate`、`evaluateScalar`、`evaluateRowsWithStages` 和 `evaluateSourceRuleElementRow` 此前在中间阶段无匹配时仍继续下一段，诸如 `missing&&^# 第三类 Legado Runtime 验证简表

> 只保留覆盖范围、重要验证证据、最新登记与当前状态；不维护逐条 CI 流水账。登记序号不等于 Actions 次数或通过数量。

## 当前状态

- 第三类登记至 **1052**；当前处于六阶段第 2 阶段 AnalyzeRule / AnalyzeUrl，固定上游为 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一阶段已由专用 Stage 1 Run #32 attempt 2 正式验收；第二阶段新增测试源码尚未执行，不得视为通过。
- **Run #345（Actions ID 48975885014）于 2026-12-12 失败：** integration-contract compileKotlin 报 LegadoRuleExpressionDispatcher.kt 中 unsupportedSourceRule(String) 重复声明。提交 7aa3201 后 GitHub 回读确认重复声明已清理，但未重跑 CI，修复仍未验证。
- 本轮未手动运行 Gradle/单元测试、未手动 dispatch/cancel CI、未构建 APK；但此前逐文件提交到 main 自动触发 push Actions。四个运行 49003853731、49003872739、49004167502、49004171919 均在 LegadoRuleExpressionDispatcher.kt:825–858 编译失败，四个中间运行 49003857815、49003860828、49003865024、49003868603 被后续 push 自动取消。已在 3fd67f2 对 dispatcher 缺失的 when 分支代码块边界作 source-only 修复，未重新验证。未修改 workflow、未使用服务器；原版 APK 和原版数据继续只读。

 会在空字符串上匹配成功，凭空生成结果。现四条执行路径均在中间阶段匹配数为 0 时按各自上游结果形状短路；新增回归源码覆盖普通 collection、scalar、capture rows、SourceRule rows 和 SourceRule element row。生产提交 `1f0e6a30bca2087786a812a0a22134582da96f31`；测试提交 `360455a4b6363699f259d1809f3e77b39fb08c75`。固定上游源码对照与 GitHub diff 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

## 上一项登记（1051）

- **1051（AnalyzeUrl enabledCookieJar nullable 语义）：** 固定上游 `AnalyzeUrl` 初始化 `enabledCookieJar = source?.enabledCookieJar == true`；只有严格为 `true` 才启用 CookieStore，`false`、显式 `null` 或无 source 都禁用。本地 `SourceRequestFactory` 原先使用 `source.enabledCookieJar != false`，会把显式 `null` 错误当作启用。现改为 `== true`，新增 `null` 回归测试；已有 true 默认和 false 测试共同覆盖三态。生产提交 `51f8847d5f1a4871a61aebee511dba2c1b7279ca`；测试提交 `5a09c34c0fc3e438515f9990f28a136029cac8dd`。固定上游源码对照和 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

## 上一项登记（1050）

- **1050（AnalyzeRule 默认 CSS HTML 解析器上游语义）：** 固定上游 `AnalyzeByJSoup.parse(doc: Any)` 对非 Element/JXNode 的文本输入使用共享 `parseSourceHtml()`；该解析器将 HTML namespace 的标签设为 self-closing，尤其让书源常见的 `<a/>` 立即闭合。本地 CSS payload parser 此前使用默认 Jsoup HTML parser，会忽略非 void 标签的 self-closing 标记，导致 `<a/>tail<a>two</a>` 等旧书源 HTML 的 DOM 结构与上游不同。现 CSS HTML 文本解析改为 pinned `TagSet.Html + Parser.htmlParser().tagSet(tags)`，XML 仍走 XML parser，并保留本地 baseUri；新增 JS 返回 HTML 字符串后进入 CSS scalar/list SourceRule 的回归源码。生产提交 `5e56ccd6eadb0afaa7d9890d8a2f205f9e472f10`、`48b941f8ea10ec543da75fb57f07b7756c25bf60`；测试提交 `ca0522b7f4168bfe471fe45ff6be419c40980a0e`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

## 上一项登记（1049）

- **1049（AnalyzeRule 默认 CSS 原生 DOM payload 传递）：** 固定上游 `AnalyzeByJSoup.parse(doc: Any)` 对 `Element` 直接复用、对元素型 `JXNode` 使用其 `asElement()`，其他类型才按 `toString()` 解析。本地 context-enabled scalar/list SourceRule 默认 CSS 分支此前统一从 `SourceDocument.body` 重建 DOM，JS 返回的 Element/JXNode 会丢失原节点上下文。现将 `CssRuleEvaluator` 的 scalar 选择路径重构为基于既有 root Element 执行，并新增 `evaluateFromPayload()`；dispatcher scalar/list 两条默认 CSS 分支均直接传递原生 payload，普通文本输入仍保留原 URL baseUri。新增 JS→JXNode→CSS scalar/list 回归源码。生产提交 `4ab737882f39747388b5507eef203f3009effc1a`、`551eaad8a2eb5115cf25cbe4206a731223e174c3`；测试提交 `d80f753cedd36e3f005aaa4cfd264c80dfd9fe4f`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

## 上一项登记（1048）

- **1048（AnalyzeRule JS→XPath 原生 payload 传递）：** 固定上游 `AnalyzeByXPath.parse(doc: Any)` 对 `JXNode`（元素节点保持原节点）、Jsoup `Document`、`Element`、`Elements` 有专门分派，其他类型才按 `toString()` 解析。本地完整 scalar/list SourceRule dispatcher 此前将中间值写入 `SourceDocument.body` 后调用仅接受文本的 XPath 入口，导致 JS 返回的原生 `JXNode` 丢失节点上下文。现新增 payload-aware XPath scalar/list 入口：scalar 复用 `AnalyzeByXPath.getString` 的 `&&/||` 语义，list 复用原生节点选择并映射 `asString()`；两条完整 SourceRule 链均直接传递当前 payload。新增 JS→JXNode→XPath scalar/list 回归源码。生产提交 `6631e36ab37f6021e92f55fa16ad79f798ea6e14`、`3a76d2da772670b75f65ed840d0ddb8c7bb49b37`；测试提交 `d6dc628ece6f85264b5ebc7cd79aa1ed38c6f7cf`、`ecefb5a3687b169e763c039966062867c52e3ef8`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

## 上一项登记（1047）

- **1047（AnalyzeRule JS→JSONPath 原生 payload 传递）：** 固定上游 `AnalyzeByJSonPath.parse(json: Any)` 对非 String 输入直接 `JsonPath.parse(json)`；JS SourceRule 返回的 Map/List 会原样作为下一 JSON SourceRule 的输入。本地 scalar/list 链此前把中间 `Any` 转成 `current.toString()` 塞进 `SourceDocument.body`，Kotlin Map/List 文本不是 JSON，导致 `@Json:` 后续阶段解析失败或取空。现新增 payload-aware JSON scalar/list 入口，并让两条完整 SourceRule 链将当前原生值直接交给 JSONPath；新增 JS→Map→JSON scalar、JS→List<Map>→JSON list 回归源码。生产提交 `2ce9210a026bc8b9162f2200456e53126e9c617d`、`b1c71e3454e88d3835be8b5e55583371c88d72bd`、`f13d9e1681a3111e91139dbba21ba77ba93e45ff`；测试提交 `ba0e608c04411df190504f3a62f93269c21285e9`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

## 上一项登记（1046）

- **1046（AnalyzeRule 捕获组非字符串 List 元素类型语义）：** 固定上游 SourceRule.makeUpRule() 将结果按 List<String?> 读取捕获组；List 元素按 String 类型访问，null 不插入文本，非字符串元素不会被主动 toString() 转换；非 List 输入仍回退原始 $n token。本地此前使用 List<*> 并调用 toString()，额外接受并字符串化任意对象。现改为 List<String?> typed access；新增 null 捕获与非字符串元素类型转换失败的回归源码。生产提交 167045d796dd4f56c61b7662f808b7de112f834e；测试提交 8f6bd0a79a3d8de799c061c251a66887e9dd3785。固定上游静态对照与 GitHub 回读完成；未运行测试/Gradle/CI。

## 上一项登记（1045）

- **1045（AnalyzeRule `$01` 前导零捕获编号回退）：** 固定上游 `splitRegex()` 将 `$01` 的数字部分解析为索引 1，但仍把原始 token `$01` 存入 `ruleParam`；`makeUpRule()` 在输入不是 List 时回退插入原 token，因此结果保留 `$01`。本地 parser 此前只保存规范化索引 `1`，preparer 回退时会错误输出 `$1`。现改为保留原始捕获 token，执行列表捕获时再解析索引；新增 parser/preparer 回归覆盖 `$01` 对 List 与 scalar 的不同结果。仅固定上游静态对照与 GitHub 回读；测试未执行。

## 上一项登记（1044）

- **1044（AnalyzeRule `$0` 参数计数与 NativeObject 快捷分支）：** 固定上游 `SourceRule.splitRegex()` 会把每个 `$n`（包括 `$0`）记录为独立 ruleParam；仅索引大于 0 的项作为 capture 引用替换，`$0` 仍按普通字面文本保留，但计入 `getParamSize()`。本地 parser 此前将 `$0` 与相邻字面量合并，导致 `NativeObject` 的 `getString/getStringList` 可能误走 property lookup，而非在参数数大于 1 时返回展开规则。现保留独立 literal part，新增 parser 与 NativeObject list 回归源码。仅固定上游静态对照和 GitHub 回读；未运行 Gradle/测试/CI。

## 上一项登记（1043）

- **1043（AnalyzeRule `@put` 非 primitive JSON 值投影）：** 固定上游 `StringJsonDeserializer` 对 JSON primitive 使用 `asString`、null 映射为空值（随后 `getString(null)` 写入空字符串）、对象/数组映射为紧凑 JSON 文本。本地 `LegadoSourceRuleParser` 此前忽略数组值，导致 `@put:{"items":[1,"two",null]}` 丢失变量；现按上游投影保留 object/array JSON 文本（当前 `@put` 正则语法可直接覆盖数组；嵌套对象值仍受上游相同捕获语法限制）。新增 parser 回归覆盖数组、primitive、null。仅源码静态对照与 GitHub 回读；未运行 Gradle/测试/CI。

## 上一项登记（1042）

**1042（BaseSource 登录头同站门禁与 URL-option 覆盖顺序，跨阶段最小桥接）：**
- 固定上游：原始 mUrl 在 URL-option js 前做同站判断；source/default headers 后加 login headers，URL-option 最后按精确键名覆盖。
- main 已新增初始 URL 元数据、same-site eligibility、source/login/option 分层 headers；relative URL 回退 baseUrl；不可解析域名与裸 public suffix fail-open；source URL 的 @js: 后缀先剥离。
- 跨站只抑制自动 saved login headers，显式 URL-option headers 保留；1041 headerMapF bypass 与默认 UA 时序保持不变。新增 factory/login-session 回归源码。
- 提交：19e635e、5011a51、1b155bc、54fe19b、a25b51f、357e527、c552d22、b560658。
- 本地 Gradle/测试未运行。逐文件 push 自动触发 Actions：49003853731、49003872739 在既有 LegadoRuleExpressionDispatcher.kt 编译错误处失败；49003857815、49003860828、49003865024、49003868603 被后续 push 自动取消；49004167502、49004171919 后续均失败。未手动 dispatch/cancel。1042 尚未验收。
- 第三阶段动态 source header JS 与 putLoginHeader() 的 CookieStore side-effect 仍未接入。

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

## 下一步

继续第二阶段固定上游 AnalyzeRule / AnalyzeUrl 尚未覆盖的执行边界审计，不重复 1047–1052。1052 已修正 Regex 中间阶段无匹配时仍继续后续 stage 的差异；1051 修正 enabledCookieJar nullable 语义。1047–1052 新增回归测试源码均未执行。此前 NativeObject 参数计数、AnalyzeUrl type 限流/data URI/bodyJs/WebView/callTime、UrlOption 字段映射均已审计；webViewDelayTime 实际执行仍属第三阶段 WebView 宿主能力。3fd67f2 dispatcher 修复仍未编译验证。后续文档提交使用 [skip ci]，不得擅自 dispatch/cancel CI。
