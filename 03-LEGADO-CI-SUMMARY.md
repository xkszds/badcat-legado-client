# 第三类 Legado Runtime 验证简表

> 只保留第三类覆盖范围、重要验证证据和当前状态；不维护逐 CI 流水账。登记序号不等于 Actions 次数或通过数量。

## 当前状态

- 第三类登记至1014；当前开发仍处六阶段第2阶段 AnalyzeRule / AnalyzeUrl。1001 已确认 HTTP response body 读取期间具备取消和关闭路径；1002 已核对 XML prolog/bodyJs 分支及 metadata/bodyBytes 保留；1003 补齐普通文本 StrResponse.callTime；1004 补齐 isTest 普通文本异常响应与负 callTime 映射；1005 修正 AnalyzeRule 组合 branch 重新推断 selector mode 的上游差异；1006 对齐外层 `@CSS:` 前缀在 scalar/collection/typed object getElements 的行为；1007 核对 `@@` 强制默认 CSS 模式与组合分支行为，新增 dispatcher 测试源码，82项，未执行；1008 核对 initial-payload `@@` 在 NativeObject/LinkedTreeMap shortcut 中的属性键语义，新增 initial payload 测试源码39项，未执行；1009 修正 JSONPath inner `@Json:` branch 被重复剥前缀，新增 dispatcher 回归，83项，未执行；1010 核对 JSONPath getStringList/getList/getObject 的 null/scalar/List/object 结果形状，新增 adapter 测试8项、dispatcher84项，均未执行；1011 对齐 innerRule 嵌套 getString 的 &&/||、newline、null/missing fallback 与 %% 非运算符，新增 dispatcher 测试85项；1012 核对 JSON scalar getString 仅支持 &&/||、getStringList 额外支持 %% 交错，dispatcher87项；1013 对齐 XPath scalar getString 仅支持 &&/||、list getStringList/getElements 额外支持 %% 交错，接入 context/static scalar URL，dispatcher88项；1014 修正 Default/CSS 非 URL scalar 空列表应返回 null 并跳过后续段，URL getString0 仍回退 baseUrl，dispatcher89项，均未执行。第二阶段新增测试源码尚未执行，不视为通过。

## 覆盖范围

1. 官方模型与无损序列化：BookSource、Book、BookChapter、ReadConfig、未知字段和导入导出。
2. AnalyzeRule / AnalyzeUrl：CSS、XPath、JSONPath、Regex、变量、替换、scalar/collection 规则。
3. Rhino、java.*、BaseSource、jsLib/mainJs、JS bridge、作用域隔离、取消和执行限制。
4. HTTP/URL、headers、Cookie、登录态、TLS、重试和超时。
5. 搜索、分页、详情、目录、章节 URL、正文、换源与上下章。
6. Android 宿主、WebView、持久化、缓存和 Badcat 集成。
7. 契约/单元/集成/Instrumentation、固定上游对照和分阶段真实书源验证。

## 重要验证证据

- **1014（Default/CSS scalar null result）：** `AnalyzeByJSoup.getString` 空列表返回 null；`getString0` 空列表返回 `""`。本地非 URL Default/CSS scalar 已恢复 null intermediate 和后续段跳过，URL path 保留 getString0/baseUrl fallback。dispatcher89项测试源码，未执行；无新增 Actions 验证。
- **1013（XPath scalar/list operators）：** scalar `getString` 仅分割 `&&/||`；`getStringList/getElements` 额外支持 `%%` 交错。新增 scalar XPath helper，接入 context/static scalar URL；列表路径不变。dispatcher88项测试源码，未执行；无新增 Actions 验证。
- **1013（XPath scalar getString operators）：** `getString` only splits `&&/||`; `%%` remains a single XPath expression; `getStringList/getElements` keep `%%` interleave. Context/static URL scalar routes use the dedicated helper; URL scalar joins all nodes. Dispatcher88 test sources,未执行；无新增 Actions 验证。
- **1012（JSON scalar getString operators）：** scalar `getString` only splits `&&/||`; `%%` stays in the JSONPath expression, while `getStringList` keeps interleave. Added scalar helper and routed context/static URL scalar JSON paths; dispatcher87 test sources,未执行；无新增 Actions 验证。
- **1011（AnalyzeByJsonPath innerRule getString）：** nested getString only splits `&&/||`, joins non-empty results by newline, ignores `%%`; null→`"null"`, missing/empty leaves token unresolved and triggers original-rule fallback. Added nested helper and JSON codeMode brace protection; dispatcher85 test sources,未执行；无新增 Actions 验证。
- **1010（AnalyzeByJsonPath result shapes）：** getStringList wraps scalar/null/object and stringifies List items; getList accepts only List and keeps null until final unwrap; getObject preserves raw result. Current adapter/SourceRule paths match pinned upstream; adapter8/dispatcher84 test sources,未执行；无新增 Actions 验证。
- **1009（AnalyzeByJsonPath outer-only @Json mode）：** SourceRule 仅外层识别 `@Json:`；inner combination branch 原样交给 JSONPath read。新增 SourceRule 专用 raw-branch scalar/collection/typed pipeline adapter，覆盖显式 `@Json:` 与 `contentIsJson=true` 的 outer JSON mode；dispatcher 测试83项，未执行；无新增 Actions 验证。
- **1008（initial-payload `@@` shortcut）：** NativeObject outer `@@` forces Default and property lookup before JSON inference; LinkedTreeMap reads the stripped first-rule key directly. Current implementation matches pinned upstream; 2 tests added, initial payload suite 39项，未执行；无新增 Actions 验证。
- **1007（AnalyzeRule `@@` forced default CSS）：** outer `@@` 锁定 Default mode 并移除前缀；inner `@@` 只由 RuleAnalyzer 清理，不重建 SourceRule。静态/context scalar、collection、typed getElement 的路径对照固定上游，无生产改动；新增1项 dispatcher 回归源码，82项，未执行；无新增 Actions 验证。
- **1006（AnalyzeByJSoup outer @CSS prefix）：** 固定上游只在外层 SourceRule 构造时识别 `@CSS:`；内层裸 `@CSS:` 不会重新声明模式。更新 scalar、collection、typed object getElements 与 getElement 分支；dispatcher 测试源码81项，未执行；无新增 Actions 验证。
- **1005（AnalyzeRule combined branch mode）：** 外层 SourceRule 决定 selector mode，inner combination branch 由同一 mode engine 解释。修正 branch 重新 `parseSingle()` 导致 CSS `/`/`# 第三类 Legado Runtime 验证简表

> 只保留第三类覆盖范围、重要验证证据和当前状态；不维护逐 CI 流水账。登记序号不等于 Actions 次数或通过数量。

## 当前状态

- 第三类登记至1007；当前开发仍处六阶段第2阶段 AnalyzeRule / AnalyzeUrl。1001 已确认 HTTP response body 读取期间具备取消和关闭路径；1002 已核对 XML prolog/bodyJs 分支及 metadata/bodyBytes 保留；1003 补齐普通文本 StrResponse.callTime；1004 补齐 isTest 普通文本异常响应与负 callTime 映射；1005 修正 AnalyzeRule 组合 branch 重新推断 selector mode 的上游差异；1006 对齐外层 `@CSS:` 前缀；1007 核对 `@@` 强制 DEFAULT/CSS 模式继承。第二阶段新增测试源码尚未执行，不视为通过。

## 覆盖范围

1. 官方模型与无损序列化：BookSource、Book、BookChapter、ReadConfig、未知字段和导入导出。
2. AnalyzeRule / AnalyzeUrl：CSS、XPath、JSONPath、Regex、变量、替换、scalar/collection 规则。
3. Rhino、java.*、BaseSource、jsLib/mainJs、JS bridge、作用域隔离、取消和执行限制。
4. HTTP/URL、headers、Cookie、登录态、TLS、重试和超时。
5. 搜索、分页、详情、目录、章节 URL、正文、换源与上下章。
6. Android 宿主、WebView、持久化、缓存和 Badcat 集成。
7. 契约/单元/集成/Instrumentation、固定上游对照和分阶段真实书源验证。

## 重要验证证据

 误切 XPath/JSONPath、XPath inner `@XPath:` 被剥前缀；新增 scalar/collection/getElement 测试源码，dispatcher 当前80项，未执行。未启动 Actions。
- **1004（AnalyzeUrl isTest / negative callTime）：** 固定上游仅在普通文本 executeStrRequest try-catch 内转换异常；type/hex 与 URL 初始化/URL js 预处理不转换；OkHttp URL/header/proxy 请求构造属于 try 内错误。新增默认关闭的 gateway isTest 映射，覆盖 SocketTimeout -2、UnknownHost -3、Connect -4、Socket -5、SSL -6、InterruptedIOException timeout -1、其他 -7；生成 HTTP 200/OK 合成错误响应；SourceRequestFactory 保留请求构造异常 cause；type-null data URI 作为普通文本请求先限流再映射 -7；合成错误响应以 AnalyzeUrl.url 原始值构造，url 由 OkHttp Request.Builder canonicalize。新增3项 SourceHttpGatewayTest 测试源码（当前 29 项），未执行；无新增 Actions 验证。
- **1003（StrResponse.callTime）：** 普通文本 callTime 在 per-source 限流后开始，覆盖 transport/body consumption 与 bodyJs；type/hex response 固定0。新增确定性时钟测试验证20ms累计与type归零；SourceHttpGatewayTest 26项，未执行。无新增 Actions 验证；raw Response full object 仍为后续宿主 ABI 边界。
- **1002（XML prolog / bodyJs / response metadata）：** XML declaration 缺失时按上游前置并跳过 bodyJs；已有 declaration/非 XML 才执行 bodyJs；type 仍提前返回。新增测试验证 null→字符串 null、HTTP metadata 与原始 bytes 保留；SourceHttpGatewayTest 25项，未执行。无新增 Actions 验证。
- **1000（getInputStreamAwait boundary）：** 上游输入流路径为 data URI→ByteArrayInputStream，否则 HTTP response.body.byteStream；与 type/hex StrResponse 分开。本地 SourceHttpGateway 无 InputStream API，bodyBytes 完整物化；type-null string request 仍不放宽 data URI gate。InputStream/image host contract 属 Phase 3 BaseSource 接线，无生产改动。
- **0999（data URI query/type response）：** method-aware `urlNoQuery`（POST保留、其他首个?截断）、fragment不移除；type response对齐 StrResponse 200/OK、hex、localhost fallback、空 headers/null Content-Type。新增 query/fragment/method/metadata测试；Base64 URI8项、factory35项、transport61项，未执行。
- **0998（Base64.DEFAULT parity）：** Android 9/API28 Base64.DEFAULT 与 Java MIME decoder 在 non-alphabet SKIP、optional padding、invalid/excess padding 上一致；保留 pinned dataUriRegex 换行截断与 marker-only `isBase64`。新增5项 data URI 测试源码，未执行；无生产行为改动。
- **0997（test-source compile / response error / cancellation）：** 修复Run #207报告的8个测试源 overload/generic/import/escape问题及OkHttp fixtures；解压/response stream非取消异常归类NETWORK，取消传播并关闭资源。移除HTTP与Base64 data URI本地8 MiB限制，按上游完整读取；新增 malformed Brotli NETWORK、gzip取消和>8MiB回归源码。transport60项，未执行；Run #207未重跑。
- **0996（decompression integration audit）：** 对齐 `promisesBody()`/`ResponseBody.EMPTY`、gzip/raw-deflate/Brotli、Content-Type 保留、解压后 Content-Encoding/Length 移除、显式 Accept-Encoding/Range 不接管、完整解压后 HTTP body 与 data URI 读取（0997移除本地8 MiB上限）；新增3项测试，transport60项，未执行。0944 deflate 旧结论已由0995/0996 supersede。 Actions Run #207（head `11b67a6`）`compileKotlin` 成功、`compileTestKotlin` 失败，未运行测试；错误集中在多处既有 test source 的重载/泛型推断、缺少 `assertSame` import 与非法转义。未报告 `OkHttpSourceRequestClientTest` 编译错误。Run #204/#205 的生产编译错误已在后续 main 修正，仍待新验证。
- **0995（AnalyzeUrl transparent decompression）：** 对齐 pinned DecompressInterceptor：仅无显式 Accept-Encoding 且无 Range 时协商 gzip/deflate/br；解压后移除 Content-Encoding/Length。接入 gzip/raw-deflate/Brotli 0.1.2，按上游完整读取解压后 HTTP body 与 base64 data URI，不设本地 8 MiB cap；新增 gzip、deflate、Range 测试源码未执行，Brotli 现已有静态压缩 fixture。纠正历史 0944 结论。
- **0994（AnalyzeUrl text response charset fallback）：** 默认 Android Gateway 注入固定上游 ICU4J detector；响应解码顺序为 UTF-8 BOM→HTTP charset→精确小写 head byte pair→大小写不敏感 regex→ICU→UTF-8；meta charset 原样交给 Charset.forName。`LegadoResponseTextDecoderTest` 11项，未执行；bodyBytes 保留解压后的 entity bytes，gzip/deflate/Brotli 由0995/0996单独覆盖。
- **0993（final HTTP response status/metadata）：** HTTP 4xx/5xx 在 retry 额度耗尽后仍返回 Response data，不转换为 transport failure；保留最终 status/message/URL、重复 headers、body 与 bytes。新增404回归测试，transport 47项，未执行；无生产差异。
- **0992（redirect response metadata / multi Set-Cookie）：** 每个带 marker 的 exchange 保存全部 `Cookie.parseAll` 结果；两个 Set-Cookie 字段在同域 redirect follow-up 均被携带。最终响应保留 status/final URL/repeated headers/body bytes。新增测试扩展，transport 46项，未执行；无生产差异。上游 registrable-domain name/value CookieStore 会忽略 path/Secure 隔离。
- **0991（redirect follow-up）：** OkHttp 5.4.0 与固定上游一致；POST 301/302/303→GET/drop body，307/308 保留 method/body，跨 host Authorization 剥离、显式 Cookie 继续合并，HTTPS→HTTP 允许。新增302/307 回归测试，transport 46项，未执行；无生产差异。
- **0990（CookieStore redirect lifecycle）：** 对齐 source-key/explicit/URL-domain Cookie merge 顺序、redirect 每 exchange 加载与保存、CookieJar marker、persistent/session 和4096限制；新增同域302 Set-Cookie follow-up 测试，OkHttp transport 45项，未执行；无生产差异。
- **0989（AnalyzeUrl status retry）：** retry status 检查提前到 ResponseBody 消费之前；retryable 4xx/5xx 先 close unread response 再重发，IO failure 不进入 status retry。新增截断 503 body 回归测试，OkHttp transport 44项，未执行。type/hex、XML prolog/bodyJs 优先级由现有测试覆盖。
- **0988（AnalyzeUrl/BaseSource header 与 URL-option coercion）：** URL-option headers 的 nested object/array 按 Gson `LinkedTreeMap`/`List` `toString()` 字符串化；malformed options/header root 按上游忽略，retry 非 numeric 回退0，invalid Long-typed option 使整个 UrlOption 失效，string typed fields 接受 primitive/object/array 文本。BaseSource headers 按 StringJsonDeserializer 转换 primitive/object/array，malformed JSON 忽略、null value fail。`LegadoUrlResolverTest` 41项、`SourceRequestFactoryTest` 34项，未执行；WebView/WebJS 延后第三阶段。
- **0987（method fallback / regex null capture）：** AnalyzeUrl 未知 method 统一回退 GET；AnalyzeByRegex scalar null optional capture 按上游 NPE 传播，collection 仍为空字符串。Fail-closed 按输入校验、便捷适配器、第三阶段 host、后续 service 分层。测试源码计数：request factory 33、regex 27、dispatcher 79；未执行。
- **0986（getElement replacement）：** 对齐 mode dispatch 后 `result.toString()` replacement；null→`"null"` 也参与；第三个 `##` first-match 只返回首个被替换匹配子串。实现已覆盖，无生产改动；新增1项 dispatcher test，78项，未执行。
- **0985（scalar getElement WebJS decode）：** 对齐固定上游 getOrNull 行为，malformed JSON、array/scalar root、JSON null 作为 null 中间值；新增1项 dispatcher 测试覆盖三种输入，当前78项，未执行。
- **0984（collection-root final unwrap parity）：** 对照固定上游确认 clean List identity/过滤、Array copy、NativeArray 延迟读取、Scriptable.NOT_FOUND identity 过滤、scalar empty 与 CSS/XPath/JSON/Regex/WebJS typed outputs 已由当前 main 覆盖。LegadoCollectionStageValueTest 11项、LegadoCollectionPipelineEvaluatorTest 33项测试源码，未执行。
- **0981（AnalyzeRule collection-root `@put` 与 callback 异常边界）：** 对齐上游 `SourceRule.putMap` 的 HashMap iteration；JSON null/空白 valueRule 经 `getString` 写为空字符串，空白规则跳过 nested evaluator。保留每段 @put 先于 null-check、原始 typed payload、collection 不执行 makeUpRule/replacement 和 mode-native stage values。另将 raw JS/WebJS host callback 普通异常转换为 UNKNOWN Failure，CancellationException 原样传播。新增 HashMap/null-put 与 callback exception/cancellation 测试源码，`LegadoCollectionPipelineEvaluatorTest` 29项，未执行。
- **0980（AnalyzeUrl URL template dispatch）：** 固定上游 `AnalyzeUrl.replaceKeyPageJs()` 将所有 `{{...}}` 作为 JavaScript；`SourceHttpGateway` 已移除 JSONPath URL 开关，统一交由 JS evaluator。JSONPath/SourceRule 模板继续只用于非 URL 规则字段。Gateway 测试源码改为默认路径覆盖，未运行 Gradle/单测/CI。
- **0980（AnalyzeUrl URL-template entry semantics）：** AnalyzeUrl gateway 的 {{...}} 默认按 JavaScript 处理，不再把 URL 字符串交给 JSONPath parser；search/explore/detail/TOC/content 均关闭 gateway JSONPath，AnalyzeRule parser source+runtime overload 保留 JSONPath 字段展开。新增1项 SourceHttpGatewayTest，当前24项，未执行。
- **0979（AnalyzeUrl URL reference resolution parity）：** 按 pinned NetworkUtils.getAbsoluteURL/getBaseUrl 新增 java.net.URL reference resolver；source URL parsing 与 HTTP(S) transport gate 分离，transport gate 在脚本/编码后执行；按用户要求允许来源 URL userinfo，并记录凭据发送风险；外部不可信链接仍使用严格 WebUrlResolver。新增 address resolver 5 项、LegadoUrlResolver 38 项、SourceRequestFactory 33 项测试源码，均未执行。
- **0978（AnalyzeUrl resolved baseUrl script lifecycle）：** AnalyzeUrl.analyzeUrl 更新 baseUrl 后执行 URL-option js；bodyJs 继续使用该 baseUrl。LegadoResolvedUrl 保留 resolved origin，gateway/Rhino bounded evaluator 新增 context-aware 调用；前置 @js/嵌入模板保留 source baseUrl。URL-option js 返回值不再 trim。新增2项回归测试源码，未执行。
- **0977（AnalyzeUrl escape charset 与 query 单次编码）：** 固定上游确认 charset 只用于 query/form 编码；响应正文不使用 UrlOption.charset。允许精确小写 `escape`；resolver→factory 保留 raw-query absolute URL，并在 URL-option JS 后只编码一次。修正 DNS/type 已支持却仍断言 unsupported 的过时测试。Resolver 37 项、Factory 31 项测试源码，未执行。
- **0976（SourceRule JSON 字段投影去重）：** `SourceRuleResolver` 与 `SelectorLegadoRuleRuntime` 共用 `SourceRuleObject.parseStringFields`，只把 JSON string primitive 当作可执行规则；新增1项 `SourceRuleResolverTest`（当前7项），未执行。`LegadoAnalyzeRuleUrl` 的宽松上游 URL 解析与 `WebUrlResolver` 的请求目的地安全校验语义不同，保留分离。
- **0975（组合表达式重复逻辑收敛）：** dispatcher 的 scalar 与 collection 分支现共用 `RuleCombinationEvaluator.evaluateNestedResult`；leading-colon regex 模式递归透传，collection leaf 保留 selector-first regex fallback。新增2项回归测试源码；未执行 Gradle/单测/CI，不代表测试通过。当前第二阶段仍未获得新的运行验证证据。
- **0973（getStringList URL 完整 SourceRule 链）：** context-enabled `evaluateSourceRuleUrls` 已接入完整多段 pipeline；逐段执行 `@put`、`makeUpRule`、selector/JS/WebJS，并对每段 List 项或标量 String 应用 replacement；最终 String 按换行拆分，URL 在整条链结束后才绝对化、过滤空结果并按首次出现顺序去重。此处不做 HTML4 unescape、不回退 baseUrl；无 context static path、initial-payload 快捷分支和 collection-root `getElements` 继续分离。新增5项 dispatcher 测试源码，`LegadoRuleExpressionDispatcherTest` 75 项；未运行 Gradle/单测/CI，不能视为通过。
- **0967（nested @get/@put 回调与共享 SourceRule cache 接线）：** 在 `LegadoSourceRulePreparer.prepare` 中，遇到 nested rule reference 时先调用 `Session.getOrCreateSingleSourceRule(rule, contentIsJson)` 再进入 host callback；`applyPutValues` 则先调用 `splitSourceRuleCacheString(valueRule, contentIsJson)`，对应上游 `putRule -> getString`，不能误用 nested single-rule cache。`contentIsJson` 已从 scalar/element/collection/initial-payload 调用链传递到 prepare/applyPutValues，确保首次 cache miss 按当前 JSON mode 解析，后续 cache hit 仍遵循 raw-rule key。更新 `LegadoSourceRuleContext` 契约，要求 host 从同一 session 读取预热后的缓存项。新增2项 preparer 测试：nested helper 只缓存单个 JSON SourceRule；@put 普通 getString 缓存保留 JSON+JS 两段。`LegadoSourceRulePreparerTest` 21 项；未运行 Gradle/单测/CI，不能视为通过。
- **0966（缓存 SourceRule 的 mutable replacement execution state）：** 为每个 `ParsedLegadoSourceRule` 增加独立 `LegadoSourceRuleExecutionState`，由缓存中的 parsed 对象持有；`LegadoSourceRulePreparer.prepare` 每次重新展开动态片段，但仅在本次展开结果包含相应 `##` 段时更新 `replaceRegex`、`replacement`、`replaceFirst`，缺失段沿用此前值，匹配上游 `SourceRule.makeUpRule` 的 sticky 字段赋值。缓存 scalar/string-list 同一 parsed 对象跨调用保留状态；allInOne getElement/getElements 每次重新 parse，获得新状态，不会串到其他规则。新增2项 preparer 测试覆盖首次带 suffix 后续不带、首次无 suffix 后续再带。`LegadoSourceRulePreparerTest` 17 项；未运行 Gradle/单测/CI，不能视为通过。
- **0965（AnalyzeRule nested SourceRule cache sharing 与 replacement state gap audit）：** 对照固定上游 `getOrCreateSingleSourceRule`：它与 `splitSourceRuleCacheString` 共用同一个 `stringRuleCache` 和原始规则文本 key，但缓存值不同——普通 getString 解析可产生多段 SourceRule，nested helper 只构造一个 SourceRule。先后调用顺序会影响同 key 返回单段还是多段；`getOrPutLimit(key,16)` 只在 map 当前 size<16 时插入，不淘汰、不限制普通 `getOrPut` 增长。新增 `Session.getOrCreateSingleSourceRule` 复现共享 key/值与16项插入门槛，并在 `LegadoSourceRuleContext` 约定 nested host callback 通过该 API 取缓存；新增2项 parser 测试。另审计发现缓存 `SourceRule.makeUpRule` 的 `replaceRegex/replacement/replaceFirst` 在后续 expanded rule 缺少对应 `##` 段时不会清空，旧 replacement 会跨调用保留；该差异在0966实现。
- **0964（AnalyzeRule `stringRuleCache` 缓存键、生命周期与 sticky Regex 交互）：** 固定上游 `stringRuleCache` 是 `AnalyzeRule` 实例级 `HashMap<String, List<SourceRule>>`，键仅为原始规则文本；`getString/getStringList` 走 `splitSourceRuleCacheString`，`getElement/getElements/getElementsRaw` 走不缓存的 `splitSourceRule(allInOne=true)`。缓存 miss 使用当时的 `isRegex/isJSON` 状态解析；cache hit 直接复用首次解析结果，不会因后续 `isRegex` sticky 变更或 content JSON 标志变化而重解析。`setContent` 会更新 `isJSON` 但不清空该缓存。当前本地 `Session` 采用相同 raw-text-only key；scalar/string-list/URL/initial-payload 入口走缓存，allInOne element/collection 入口绕过缓存。新增 parser 2 项、dispatcher 1 项测试，覆盖精确键、content flag 不入键、sticky mode hit/miss 与 getElement uncached 分派。测试源码计数：parser 21、dispatcher 63、collection pipeline 24。未运行 Gradle/单测/CI。
- **0963（AnalyzeRule JS/WebJS 双阶段扫描、重叠与空脚本边界）：** 对照固定上游 `AppPattern.JS_PATTERN` / `WebJS_PATTERN` 与 `AnalyzeRule.splitSourceRule`：先完整扫描 JS pattern，再独立扫描 WebJS pattern；不是按字符位置统一排序。`@js:` 分支贪婪捕获至规则末尾，因此第二轮 WebJS 仍可能从已被 JS 捕获的文本中再次命中，产生重叠/非时间顺序的段；WebJS 至少需要 5 个字符；空 `<js></js>` 和尾部 `@js:` 都会产生空 JS 段。当前 parser 已保留上游双 matcher 顺序和正则，未改生产解析代码；新增 3 项 parser 测试覆盖 greedy overlap、WebJS 第二轮晚于后续 JS 的顺序、空脚本与 4/5 字符门槛；新增 scalar dispatcher 与 collection pipeline 各 1 项集成测试，确认重叠分段的回调顺序及输入传递。测试源码计数：parser 19、dispatcher 62、collection pipeline 24。未运行 Gradle/单测/CI，不能视为通过。

- **0972（outer scalar URL 完整 SourceRule 链）：** context-enabled evaluateSourceRuleUrl 接入完整 scalar pipeline；Default mode 使用 getString0 首项语义，XPath/JSON 保持 getString 合并语义；无 context static URL 路径同样按 mode 区分首项/合并；nested getString 保持默认 isUrl=false/unescape=true，outer 结束后再 unescape 并 URL resolve。新增4项 dispatcher 测试源码（累计70项）；未运行 Gradle/单测/CI，不能视为通过。getStringList(isUrl=true) 多段链缺口随后由 0973 补齐。
- **0971（nested getString HTML unescape 与 outer URL/string 时序）：** 固定上游 nested getString(ruleList) 使用默认 isUrl=false/unescape=true；nested 先完成自身 HTML4 unescape 且不做 URL 绝对化，outer string/URL 再完成自身 unescape，outer URL 最后做 baseUrl/redirectUrl 处理。修正 context KDoc，新增 dispatcher 与 URL adapter 两项回归测试源码（分别 66 项、11 项总数）；未运行 Gradle/单测/CI，不能视为通过。动态 nested outer-URL 端到端链仍未接入，保持 fail-closed。
- **0970（nested `{{rule}}` content scope、@put 顺序与 replacement 时机）：** 对照固定上游 `getString(ruleList)`：`@put` 先于 `makeUpRule` 执行并使用 AnalyzeRule 原始 content；随后 `makeUpRule` 的 `@get`/inline JS 使用当前 stage result，但 nested `getString(ruleList)` 不传 `mContent`，仍使用原始 content。修正 Preparer nested callback 从 current content 改用 `putContent`，并修正 scalar dispatcher 的 `putContent` 从 `document.body` 改为 `document.initialPayload?.raw ?: document.body`，保留 typed initial payload。nested callback contract 明确必须返回 nested getString 已完成自身 replacement 的结果；outer `##` suffix 在 nested 文本插入后解析，并在 outer selector 输出后应用。已有异常转 typed Failure 与 CancellationException 原样传播边界；新增 preparer 2 项（current-stage/original-content 分离、nested/outer replacement 时机）及 dispatcher 1 项（typed initial payload 传给 @put）测试源码。当前 `LegadoSourceRulePreparerTest` 25 项、`LegadoRuleExpressionDispatcherTest` 65 项；未运行 Gradle/单测/CI。
- **0969（scalar getString 传递 contentIsJson 到 makeUpRule/@put nested cache）：** 修正 `evaluateSourceRuleString` 调用 `LegadoSourceRulePreparer.prepare` 时遗漏 `contentIsJson` 的差异；此前 outer SourceRule 在 JSON 内容下执行 `@put` 时，valueRule 的 `splitSourceRuleCacheString` 可能按 DEFAULT 而非 JSON mode 缓存，导致 nested host callback 看到错误模式。现将同一 JSON 标志传入 prepare，使 `@put` ordinary string cache 与 `{{rule}}` single-rule cache 都继承上游 `AnalyzeRule.isJSON`。新增 dispatcher 回归测试：JSON 文档中的 `@put` valueRule `items` 在 host callback 读取缓存时必须为 JSON mode，并确认变量写入与后续 scalar 结果。测试源码计数：parser 24、dispatcher 64、preparer 21、collection pipeline 24。未运行 Gradle/单测/CI。

- **0968（nested `{{rule}}` callback 与 cached SourceRule 对象复用）：** 新增4项 `LegadoSourceRulePreparerTest`：同一 Session 中重复执行嵌套 XPath rule 时，host callback 通过 `getOrCreateSingleSourceRule` 两次取得同一个 ParsedSourceRule 及同一 `executionState`；当原始规则已由 `splitSourceRuleCacheString` 缓存为多段时，nested callback 也返回并复用该既有多段列表，而不会改成单段；另覆盖 `makeUpRule` 的 nested token 与 `putRule` 的 `@put` 在 host callback 前分别预填 single-rule cache / ordinary split cache 的时机。`LegadoSourceRulePreparerTest` 21 项。未运行 Gradle/单测/CI。







- **0962（AnalyzeRule `isRegex` 跨 dispatcher 调用状态回归）：** 在 0960 的 `Session` 基础上，确认 `LegadoRuleExpressionDispatcher` 与 `LegadoCollectionPipelineEvaluator` 通过同一 `LegadoSourceRuleContext.sourceRuleParserSession` 读取状态。新增跨入口测试：同一 context 先执行 allInOne `:Book` 后，后续 `@XPath:` 按上游 sticky Regex mode 作为字面规则；新 context 则正常识别 XPath。该行为要求宿主 override `sourceRuleParserSession` 并返回稳定实例；默认 getter 每次新建 Session，不会自动跨调用持久化。`LegadoRuleExpressionDispatcherTest` 增至 61 项。未运行 Gradle/单测/CI。
- **0961（AnalyzeRule collection-root raw SourceRule semantics correction）：** 对照固定上游 `AnalyzeRule.getElement/getElements` 与 `SourceRule` 构造器，collection-root 只执行 `putRule`，不调用 `makeUpRule`；`@get`、`{{ }}`、`$n`、`##replacement` 保留在构造后的 `SourceRule.rule` 中并原样交给对应 mode。修正 `LegadoCollectionPipelineEvaluator`、`evaluateSourceRuleCollectionStage`、带 context 的 `evaluateSourceRuleElements` 和 `evaluateSourceRuleRegexRows`：移除错误的 parts/suffix fail-closed 门禁，各 mode 改用 `rawRule`；`@put` 仍在 null 检查前执行。新增4项回归测试覆盖 Regex `$1` 字面保留、`##...` 后缀保留及 pipeline/typed-stage/dispatcher 三个入口。测试源码计数：collection pipeline 23、typed collection 7、dispatcher 61；均未运行 Gradle/单测/CI，不能视为通过。
- **0960（AnalyzeRule `isRegex` parser session）：** 对照固定上游确认 `isRegex` 是 `AnalyzeRule` 实例字段：allInOne 规则以 `:` 开头时置 true，后续同实例解析继续继承，新实例重置。新增 `LegadoSourceRuleParser.Session` 保存该状态；`LegadoSourceRuleContext.sourceRuleParserSession` 为宿主提供 session，dispatcher、initial-payload 和 collection pipeline 从 context 取用。默认 getter 每次返回新 Session；复用同一 AnalyzeRule 生命周期的宿主必须 override 为稳定实例。新增 parser session/脚本分段测试；`LegadoSourceRuleParserTest` 16 项。未运行 Gradle/单测/CI。




- **历史非兼容性运行：** Run #5795（Actions ID `48879557006`，Android debug build）由文档提交 push 自动触发，最终状态 failure；它不是 Legado Stage 1 兼容性验证证据。不得把它当作本轮授权的引擎验证。

- **Run #85（Actions ID `48827754610`，SHA `6660efb2`）：** Stage 1 专用 workflow 在 `integration-contract:compileKotlin` 失败；集成契约测试未执行，后续 Rhino/KSP/Room/Instrumentation 步骤全部跳过。日志定位两个源码编译错误：`LegadoRuleExpressionDispatcher.kt:30` 空规则分支返回错误泛型；`XPathRuleEvaluator.kt:37` 缺少 Jsoup `Tag` 导入。当前 main 已修复这两处，但修复后尚未重新编译/验证；不得将 Run #85 记为通过。


- **0958（RuleAnalyzer trim/splitRule 空阶段与 codeMode 语义补齐）：** 对照固定上游 `RuleAnalyzer.trim()/splitRule()`，补齐组合 branch 的重复前置 `@`/ASCII 控制空白清理；连续或尾随 `@` 的空 selector stage 与空 final suffix 返回空结果，不再错误映射为 `children()`；空组合 branch 不执行 selector callback。`RuleExpressionTokenizer` 增加 `codeMode`，普通规则模式遵循上游引号内反斜杠不转义引号，JSONPath code mode 遵循反斜杠转义；codeMode 由 `RuleCombinationEvaluator` 递归保留并接入 JSONPath scalar/list/collection；不匹配 closing delimiter 按上游保留为字面字符。新增 CSS 2 项、tokenizer 2 项、组合 evaluator 2 项测试源码；当前 `CssRuleEvaluatorTest` 33 项、`RuleExpressionTokenizerTest` 11 项、`RuleCombinationEvaluatorTest` 13 项。未运行 Gradle/单测/CI。
- **0957（AnalyzeRule replacement suffix 在 scalar/getElement/collection-root 的时机审计；collection-root 细节已由 0961 更正）：** 固定上游 `getString/getStringList` 在每个 SourceRule stage 后对 scalar 字符串或 list item 应用 replacement；`getElement` 对单个原生结果 `toString()` 后整体替换。`getElements/getElementsRaw` 不调用 `makeUpRule`，所以不执行 replacement 处理，但 `##...` 后缀不会被剥离，而是仍留在原始 `SourceRule.rule` 并作为 mode 输入。0961 已修正本地 collection pipeline：传递 `rawRule`，不把 suffix 或动态 token 误判为需执行的 makeUpRule 阶段。0956 已修正 `###` first-match 返回仅匹配子串的语义。静态审计与后续源码修正，未执行测试。

- **0956（AnalyzeRule `##` / `###` SourceRule replacement 输出语义）：** 固定上游 `AnalyzeRule.replaceRegex`：普通 `##regex##replacement` 全局替换；第三个 `##` 使 `replaceFirst=true`，只对第一条匹配子串执行替换并返回该子串（不保留原输入前后缀）；无匹配返回空串；正则编译失败时 first 模式返回 replacement，普通模式退回 literal replace。本地 `ParsedLegadoRule.apply` 此前调用通用 `replace(replaceFirst=true)`，会保留未匹配前后缀；现改为调用专用 `replaceSourceRule`，并新增首匹配子串/无匹配两项测试。`LegadoRuleReplacementTest` 增至 5 项；未执行 Gradle/单测/CI。

- **0955（AnalyzeByRegex scalar/collection capture group 差异审计）：** 固定上游 `getElement` 只取 final stage 第一条 match，输出 group 0 与所有 capture；可选 group 未参与匹配时通过 `!!` 抛异常。`getElements` 则输出所有 match rows，未匹配的可选 group 转为空串。当前本地 `evaluateSourceRuleElementRow` 取首行、对 null capture 返回 typed `PARSE` failure（不复现上游 NPE crash）；`evaluateSourceRuleRows` 输出所有 rows 并用 `orEmpty()`，两条分支未混用。此处只保留更可诊断的 typed error，不改变成功结果语义。静态审计，无代码修改、未执行测试。

- **0954（AnalyzeByRegex SourceRule `&&` stage split 初次审计；结论已由 0959 更正）：** 初次误将上游视为字面 `split("&&")` 并保留空 pattern。0959 重新核对 `AnalyzeRule.getElement/getElementsRaw/getElements` 调用点后确认，实际上游传入 `rule.splitNotBlank("&&")`；空白 stage 会被过滤。请以 0959 为准，不再沿用本条原结论。

- **0953（@CSS: 显式 CSS 与 @@ default-mode parser 分派）：** 对照固定上游 `AnalyzeByJSoup.SourceRule/getStringList/getElements`：`@CSS:` 进入直接 Jsoup selector 路径，collection 直接 `Element.select`；scalar 仅把最后一个 `@suffix` 当 extraction，不应用 ElementsSingle index/chained selector。普通/default 模式经 `RuleAnalyzer.trim` 后走 ElementsSingle 与 `@` 链；`@@` 作为多余根标记清理后仍走 default mode。当前 `CssRuleEvaluator` 的 `explicitCss` 禁用 chained/index parser，保留末尾 extraction；`@@` 进入 default chain；既有回归测试覆盖两种路径。静态审计，无代码修改、未执行测试。

- **0952（RuleAnalyzer top-level operator 分割与递归组合语义）：** 固定上游 `RuleAnalyzer.splitRule("&&", "||", "%%")` 在最早的 top-level 分隔符处确定当前 operator，只继续切分同类 operator；`AnalyzeByJSoup.getStringList/getElements` 随后递归处理各 branch。组合语义为 `&&` 合并所有非空结果、`||` 首个非空结果短路、`%%` 按位置交错且行数由第一个非空结果限定。本地 `RuleExpressionTokenizer.splitByFirstTopLevelOperator` 与 `RuleCombinationEvaluator.evaluateNested/evaluateNestedResult` 的递归、优先级和交错边界一致；嵌套括号/方括号/引号/转义保护覆盖现有测试。静态对照，无代码修改、未执行测试。

- **0951（RuleAnalyzer.trim 前缀清理语义）：** 对照固定上游 `RuleAnalyzer.trim()`，普通 legacy 根标记会连续消耗所有前导 `@` 与 ASCII 控制/空白字符，而非只去掉一个标记。本地 `normalizeLegacyRootMarker` 和 `@@` forced-default CSS 路径现统一使用相同 `dropWhile` 规则；保留显式 `@css/@xpath/@json/@regex/@js` 分派和 `@href/@attr(...)` 的当前根属性适配。新增重复 `@@@` 与 `@ + tab + space` 两项输入的等价回归测试；`CssRuleEvaluatorTest` 累计 30 项。未执行 Gradle/单测/CI。

- **0950（AnalyzeByJSoup scalar 输出与 URL 属性原始值审计）：** 对照固定上游 `getResultLast`：`@html` 会移除 script/style 后输出所选 Elements 的 outerHtml；`@all` 保留完整 outerHtml；`@text/@ownText` 直接用 Jsoup 提取；普通属性（包括 href/src）先返回原始 attr 值并去重。当前 `CssRuleEvaluator` 的 `@html/@all/text/ownText` 行为一致；主 `LegadoRuleExpressionDispatcher` 明确传 `resolveUrls=false`，所以 AnalyzeRule 的 href/src 保留原始相对值；可选 `resolveUrls=true` 仅用于 convenience selector API，不提前改变主规则链语义。0949 已对齐 textNodes ASCII trim。静态审计，无代码修改、未执行测试。

- **0949（AnalyzeByJSoup scalar textNodes trim 语义）：** 固定上游 `AnalyzeByJSoup.getResultLast("textNodes")` 对每个 direct TextNode 使用 `trim { it <= ' ' }`，只裁剪 ASCII 控制字符/空格；本地此前使用 Kotlin `trim()`，会额外裁剪 NBSP 等 Unicode whitespace。现改为与上游相同的 predicate，并新增 `&nbsp;alpha&nbsp;` 回归测试，确保 U+00A0 保留。`CssRuleEvaluatorTest` 增至 29 项；未执行 Gradle/单测/CI。

- **0948（AnalyzeByJSoup ElementsSingle 根索引与 special selector head 对齐）：** 固定上游 `ElementsSingle.getElementsSingle/findIndexSet` 对照本地 `LegadoElementIndex/CssRuleEvaluator`，补齐 `.0`、`!0`、`[0]` 等空 selector 根索引（空 head 取 `parent.children()`）；允许 `step=0` 并按上游归一化为窗口长度，因此只选 start；`class/tag/id/text` special head 按 `beforeRule.split('.')` 只取 `rules[0]/rules[1]`，分别调用 Jsoup `getElementsByClass/getElementsByTag/Collector(Evaluator.Id)/getElementsContainingOwnText`，移除此前非上游的多 class 交集扩展。新增 index root/zero-step 2 项、CSS special head/root index 1 项测试源码；未执行 Gradle/单测/CI。

- **0947（BaseSource.putConcurrent / source key 更新契约审计）：** 固定上游 `BaseSource.putConcurrent(value)` 只调用 `updateConcurrentRate(getKey(), value)` 更新进程级记录，不直接改写 `concurrentRate` 属性；`BookSource.getKey()` 对应 `bookSourceUrl`，本地 engine `BookSource.id` 从 `LegadoBookSource.sourceId` 原样投影，非 URL/TTS key 也不做归一化。当前 `LegadoConcurrentRateLimiter.updateConcurrentRate` 已对齐 N/M、正整数、无效输入保留旧记录、保留既有窗口时间/频次的行为；`LegadoBookSourceCodec.toEngineSource()` 已透传 concurrentRate。**未完成边界：** Rhino/BaseSource 的 `java.putConcurrent` ABI 和来源管理更新时的调用仍在第三阶段；本阶段只提供 limiter 与更新入口，不伪造 BaseSource。静态对照，无代码修改、未执行测试。

- **0946（AnalyzeUrl per-source concurrentRate limiter）：** 按固定上游 `ConcurrentRateLimiter.kt` 移植进程级 source-keyed request-frequency window：`N/M` 表示 M 毫秒窗口内最多 N 次；正整数表示 1 次/M 毫秒；空值/`0` 关闭；首请求占用一次，后续按频率计数、窗口到期重置，超额时 suspend `delay` 后循环重试，支持取消；新增 `updateConcurrentRate` 静态入口，保留既有窗口时间/频次。`SourceHttpGateway` 默认接入 `SourceRequestRateLimiter`，普通文本请求可通过 `skipRateLimit` 绕过；HTTP `type` 二进制请求仍限流，Base64 data URI 快速路径不占用限流记录。新增 gateway 1 项、limiter 5 项及 BookSource codec projection 1 项测试源码；`SourceHttpGatewayTest` 累计 22 项，`LegadoConcurrentRateLimiterTest` 5 项，`LegadoBookSourceCodecTest` 22 项；`BookSource.concurrentRate` 由 `LegadoBookSource.toEngineSource()` 无损透传；未执行 Gradle/单测/CI。**阶段边界：** `batch` 级预占位、blocking API、`java.ajaxAll` 的 skipRateLimit ABI 和 BaseSource.putConcurrent host wiring 仍留在第三阶段，不宣称已完成。

- **0945（AnalyzeUrl URL-option 执行门禁审计）：** 对照固定上游 `AnalyzeUrl.init/analyzeUrl/getStrResponseAwait/getByteArrayIfDataUri`，URL option `js` 在 type/data URI 分支前执行；`type` 响应跳过 `bodyJs`、WebView 与 `webJs`，但 HTTP type 仍经过 `getResponseAwait`；Base64 data URI 需要 `type`，在 HTTP/CookieStore/并发限流之前直接返回；普通文本的 `webView/webJs` 在本地保持 fail-closed，避免伪装成已实现。以上执行顺序与当前 resolver/gateway 门禁一致。发现 per-source `concurrentRate` limiter 尚未接入，作为独立 AnalyzeUrl gap 登记到 0946 处理；不提前接生产 WebView/Rhino/BaseSource。

- **0944（OkHttp 自动解压与 bounded response 上限审计；deflate 结论已被0995/0996 supersede）：** 旧记录称 pinned upstream 不做自定义 deflate 解压，与固定 SHA 的 `DecompressInterceptor` 不符；现以0995/0996为准。旧 8 MiB HTTP/data URI cap 已由0997按用户上游兼容要求移除；大 payload 内存风险明确记录。当前 main 已按固定上游移除 HTTP response 与 base64 data URI 的本地 8 MiB 限制；大 payload 内存风险明确记录。未改源码、未运行测试/CI。

- **0943（AnalyzeUrl HTTP status/retry/redirect response 元数据审计）：** 固定上游 `OkHttpUtils.newCallResponse` 与 `StrResponse` 对照本地 transport：2xx 直接返回；300–399 作为 redirect 结果不重试；其他已完成 HTTP status 在 retry 额度内重试；中间响应体消费并关闭后再重试；IOException 不由该 wrapper 重试。最终 `SourceHttpResponse` 保留 status code/message、最终 request URL、全部 response header values（含重复字段/Location）、解码 body 与原始 bytes；0939 已新增最终 redirect URL、Location 和重复 header 值回归测试。当前 `shouldRetryHttpResponse` 条件与上游一致，未发现需修改的代码差异。静态审计；未执行 Gradle/单测/CI。

- **0942（固定上游 ICU charset detector 与 encodedQuery/encodedForm 静态审计）：** 复核固定上游 `NetworkUtils.encodedQuery/encodedForm` 的 256 字符 allowlist、合法 `%HH` 跳过规则及 `AnalyzeUrl.queryEncoder` RFC3986 safe set，与本地 encoder 完全一致，无需改动。为避免 0940 使用 Android ICU 与上游 fork 检测结果不一致，改为 vendoring 固定 commit 的 8 个 `io.legado.app.lib.icu4j` Java 源文件（保留 Unicode/IBM copyright/license 头），Android factory 改用该上游同包 `CharsetDetector`；新增 GB18030 HTML 检测 Android Instrumentation 测试源码 1 项。`LegadoResponseTextDecoder` 的注入式检测顺序不变；新增的 ICU 实现为固定上游源代码，不代表已编译或运行。未运行 Gradle/单测/Instrumentation/CI。

- **0941（AnalyzeUrl charset 特殊值 escape 与空值语义）：** 固定上游 `AnalyzeUrl.encodeParams` 明确：charset 为 null/空串时按 UTF-8 并启用 already-encoded 检查；精确小写 `escape` 时不创建 Charset，按 UTF-16 code unit 使用 `EncoderUtils.escape` 输出 `%XX/%uXXXX`，且不跳过已有百分号编码。本地 encoder 已实现该规则，但 factory 之前错误地用 `Charset.forName()` 拒绝 `escape` 和空串。现仅对非空且非 `escape` 值调用 `Charset.forName()` 校验，保留 exact-case 上游行为；factory 回归测试覆盖 query、POST form、空 charset。修改现有 1 项测试源码，`SourceRequestFactoryTest` 仍为 30 项；未执行 Gradle/单测/CI。

- **0940（AnalyzeUrl response charset 与 BOM/HTML 编码检测）：** 固定上游 `OkHttpUtils.ResponseBody.text()` 证明 `UrlOption.charset` 只用于 query/form 参数编码，不覆盖响应正文解码；响应顺序为移除 UTF-8 BOM → HTTP Content-Type charset → `<head>` 内 meta charset/http-equiv → `EncodingDetect` fallback → UTF-8。此前本地把 request charset 直接用于响应解码，且未移除 BOM/做 meta 检测。现将 `SourceHttpRequest.responseCharset` 明确改为 `requestCharset`（只表示请求参数编码），transport 响应解码不再读取该值；新增 `LegadoResponseTextDecoder`，按上游顺序解析，并由 Android factory 注入固定上游 `io.legado.app.lib.icu4j.CharsetDetector` fallback；source factory 对 text/type 两条路径都验证 request charset，type 仍走 hex 原始字节分支。新增 decoder 6 项、transport 1 项测试源码，factory 原有 charset 测试扩展为 text/type 双路径；当前 factory 30、transport 43、decoder 6，均未执行 Gradle/单测/CI。

- **0938（AppConfig.userAgent 持久化与默认值接入）：** 对照固定上游 `PreferKey.userAgent`、`AppConfig.getPrefUserAgent()` 和 pinned `CronetMainVersion=152.0.0.0`，新增 Android `SharedPreferencesSourceHttpSettings`，持久化键名 `userAgent`，空白值回退到上游默认 Windows/Chrome UA；`BadcatReadingEngineFactory` 将该设置作为 live `defaultUserAgentProvider` 接入默认 OkHttp transport，并暴露 `sourceHttpSettings()` 供后续设置 UI 调用。新增 1 项 Android Instrumentation 测试源码，覆盖默认值、自定义持久化和空白回退，未执行。自定义注入的 `requestClient` 由调用者自行负责 UA 策略。

- **0937（AnalyzeUrl HTTP 默认请求头与 User-Agent sentinel）：** 对照固定上游 `HttpHelper`，OkHttp application interceptor 现在按上游追加 `Keep-Alive: 300`、`Connection: Keep-Alive`、`Cache-Control: no-cache`；`User-Agent: null` 精确 sentinel 会移除显式 UA，允许 OkHttp 后续 fallback；新增可选 `defaultUserAgentProvider`，仅在请求未提供 UA 时调用，显式 source UA 优先。新增 transport 2 项测试源码，`OkHttpSourceRequestClientTest` 累计 41 项，未执行。**未完成项：** 上游 `AppConfig.userAgent` 的持久化设置和默认值尚未接入本地 Android 设置；当前未配置 provider 时仍使用 OkHttp 自身 UA fallback，不能宣称全局 UA 已完全兼容。

- **0936（AnalyzeUrl XML response 与 bodyJs 分支顺序）：** 对照固定上游 `AnalyzeUrl.executeStrRequest` 与 `AppPattern.xmlContentTypeRegex`，补齐 XML Content-Type 匹配 `(application|text)/\\w*\\+?xml.*`；普通文本响应若为 XML 且 body 去空白后不以 `<?xml` 开头，则在原始 body 前加 `<?xml version="1.0"?>` 并直接返回，不执行 `bodyJs`；已有 XML declaration 时才继续执行 `bodyJs`。`type` 二进制响应不进入该分支。新增 `SourceHttpGatewayTest` 2 项测试源码，累计 21 项；未执行 Gradle/单测/CI。

- **0935（AnalyzeUrl 非 URL 书源 CookieStore 命名空间）：** 固定上游 `AnalyzeUrl.init/setCookie` 在 source key 不是 URL 时以 `source.getKey()` 作为 CookieStore domain fallback；先合并该 source-key Cookie 与显式请求 Cookie（显式值覆盖 source-key 值），再由网络层合并请求 URL registrable-domain Cookie（URL-domain 值最终覆盖同名项）。本地此前只读取 URL 域名 Cookie，漏掉 TTS/非 URL source key。现为 `SourceHttpRequest` 增加可选 `cookieStoreKey`，factory 对非 HTTP(S) source id 透传；transport 通过内部 request tag 注入一次 source-key Cookie，并在发出首个 network request 前清除 tag，避免跨 redirect 重复注入；URL-domain Cookie 仍逐 network exchange 加载。Android CookieStore 的 get/set/replace/remove 与 memory fallback 支持非 URL namespace。新增 SourceRequestFactory 1 项、OkHttp transport 1 项、Android CookieStore helper 1 项测试源码；测试源码累计分别为 factory 30、transport 39、Android CookieStore 7，均未执行。固定上游静态对照 `AnalyzeUrl.kt`、`CookieManager.kt`、`CookieStore.kt`、`HttpHelper.kt`；未运行 Gradle/单测/CI。
- **0934（AnalyzeUrl 代理与 CookieStore 残留上游对齐）：** 修正 `followRedirects` 与 `followSslRedirects` 同步开关、proxy cache key 仅按 ProxyConfig、CookieStore always-load/marker-only-save 与 OkHttp 自动 CookieJar 回调 no-op；补齐 CookieStore 空名称/空值和 persistent-only clear 语义。新增 redirect/Cookie 回归测试源码，未执行 Gradle/单测/CI。

- **0933（AnalyzeUrl 代理/TLS/redirect/Cookie 上游兼容收尾）：** 对齐 HTTPS downgrade 与 trust-all TLS、domain-global CookieStore、persistent/session、explicit Cookie merge、CookieJar marker、redirect response 保存、4096 裁剪、set/replace/remove、旧偏好迁移及跨 source proxy client cache。新增 OkHttpSourceRequestClientTest 代理/Cookie 测试源码、Cookie adapter 4 项、TLS 2 项、Android CookieStore 5 项；均未执行 Gradle/单测/CI。安全影响已记录：跳过证书/hostname 验证、允许 HTTPS 降级、跨 source 共享域 Cookie。WebView cookie 双向同步与 login-header side effects 延后到对应 Android 阶段。
- **0932（AnalyzeUrl 代理/DNS/timeout/redirect/Cookie 组合审计）：** 固定上游对照确认 proxy+dnsIp 互斥、host-scoped DNS 与 redirect fallback、proxy redirect 路由、timeout 派生、CONNECT/SOCKS5 生命周期边界；上述两项差异已由0933按上游要求修正。仅静态审查，未改代码、未运行测试/CI。
- **0931（HTTP CONNECT 握手取消与超时）：** 新增 2 项 transport 测试源码，覆盖取消挂起 CONNECT 后关闭 proxy socket，以及 CONNECT 响应等待受 read timeout 限制；`OkHttpSourceRequestClientTest` 36 项，未执行 Gradle/单测/CI。
- **0930（HTTP proxy HTTPS CONNECT 与连接复用）：** 新增 HTTPS CONNECT 407→Basic 认证测试与同一 source/proxy keep-alive 连接复用测试源码，`OkHttpSourceRequestClientTest` 34 项，未执行 Gradle/单测/CI。
- **0929（HTTP proxy 认证与跨 host 请求头）：** 固定上游 CookieManager 会合并显式 Cookie 与目标域 Cookie；OkHttp 跨 host redirect 移除 Authorization、保留显式 Cookie。HTTP proxy 首个 407 challenge 后发送 Basic，第二次 407 停止重试。新增 2 项 transport 测试源码，`OkHttpSourceRequestClientTest` 32 项，未执行 Gradle/单测/CI。
- **0928（代理重定向与 Cookie 域隔离）：** source-scoped proxy client 在跨 host redirect 后继续使用 proxy 路由；CookieJar 对每个 redirect URL 按域匹配，避免 reader 域 Cookie 发送给 cdn host。新增 1 项跨 host proxy redirect/Cookie domain 测试源码，`OkHttpSourceRequestClientTest` 累计 30 项，未执行 Gradle/单测/CI。
- **0927（SOCKS5 代理连接生命周期）：** 对照固定上游 `Socks5Proxy.kt` 核对 connect timeout、握手 `SO_TIMEOUT`、delegate socket close、OkHttp `Call.cancel()` 与 SOCKS5 远端 DNS；未发现生产 transport 语义缺口。新增 3 项 SOCKS5 tunnel 测试源码，`OkHttpSourceRequestClientTest` 累计 29 项，未执行 Gradle/单测/CI。
- **0926（AnalyzeUrl HTTP/SOCKS 代理客户端）：** 固定上游支持 HTTP/SOCKS4/SOCKS5、标准/旧式认证配置、HTTP 407 首次 Basic 挑战、SOCKS5 RFC1929 用户名/密码与远端 DNS。已新增 proxy parser、SOCKS5 socket factory/protocol；factory 消费 source-header proxy 并拒绝与 dnsIp 并用；OkHttp client 按 sourceId/cookie policy/proxy config 隔离。新增 parser 8 项、SOCKS5 protocol 3 项测试源码；SourceRequestFactoryTest 29 项、OkHttpSourceRequestClientTest 26 项，均未执行 Gradle/单测/CI。
- **0924（AnalyzeUrl dnsIp/resolveIp 主机限定 DNS）：** 补齐 IPv4/IPv6 literal 列表解析和旧 `resolveIp` 别名，DNS override 仅作用于原始 URL host，其他 host 回退基础 DNS；请求参数已透传至 OkHttp scoped Dns。新增 DNS helper 4 项、resolver 1 项、factory 透传断言和 transport 集成测试源码；resolver/factory/transport 测试源码计数 37/22/20，均未执行 Gradle/单测/CI。
- **0923（AnalyzeUrl type 请求方法语义）：** 对照固定上游 `getStrResponseAwait(type != null) → getByteArrayAwait() → getResponseAwait()`，确认二进制响应不走普通字符串请求分支；上游 `getResponseAwait()` 仅 POST 发 POST，其余方法（包括 HEAD）均发 GET。本地 `SourceRequestFactory` 原先把 type+HEAD 透传成 HEAD，已修正为 GET；普通文本 HEAD 仍保持 HEAD。新增 1 项 factory 回归测试，`SourceRequestFactoryTest` 累计 22 项。仅静态核对和源码检查，未运行 Gradle/单测/CI。
- **0922（AnalyzeUrl type 二进制响应与 base64 data URI）：** 对照固定上游 `getStrResponseAwait/getByteArrayAwait`：非空 type 走原始字节路径并输出小写 hex，绕过 WebView/webJs/bodyJs，但保留 URL-option js 在取字节前执行；空白 type 归一为 null。`SourceHttpResponse` 新增可选 `bodyBytes`，普通文本响应仍按 charset 解码并同时保留原始 bytes；type HTTP 响应不做文本解码。base64 `data:` URI 在 transport 内联解码，不创建 HTTP 请求，按固定上游完整解码，不设本地 8 MiB 限制。data URI 工厂分支提前返回，跳过 headers/cookies/HTTP 参数构造；HTTP type 分支仍按 charset 编码 query/form，但不使用 charset 解码响应。新增 resolver 3 项、gateway 1 项、OkHttp transport 3 项测试源码；分别累计 36/19/19，均未执行 Gradle/单测/CI。
- **0921（AnalyzeRule scalar HTML4 unescape 时序）：** 普通 scalar/string 链在最终字符串化后执行 HTML4 unescape；scalar URL 在 baseUrl/redirectUrl 处理前解码一次。initial payload URL 路径统一传原始值，避免双重解码；getStringList URL 列表不受 scalar 解码影响。新增 3 项回归测试源码，未执行 Gradle/单测/CI。
- **0920（AnalyzeUrl 重试执行边界审计）：** resolver 默认 retry=0、负数归零且无 0–5 上限；transport 只对非 2xx/非 3xx 已完成 HTTP 响应重试，不对 IOException 做 wrapper 层重试；重试前响应体已消费并关闭。静态审计，未改代码、未运行 Gradle/单测/CI，无新增验证证据。
- **0919（AnalyzeRule.getElements 初始 payload 保真）：** collection-root pipeline 首段与每段 @put 改用显式 `initialPayload.raw`（无 payload 时回退 body）；CSS/XPath/JSONPath 首段统一使用 typed payload consumer。新增 1 项 LinkedTreeMap JSONPath/原始对象 identity 测试源码，collection pipeline 测试源码累计 21 项。仅静态检查，未运行 Gradle/单测/CI，无新增验证证据。
- **0918（AnalyzeRule.getElement 初始 payload 与 CSS/XPath 组合结果）：** CSS/XPath 组合结果保留各自原生 Elements/JXNode 形状，replacement 按整个 stage result 的 toString() 执行；修复 getElement adapter 的 initialPayload.raw 初始化及 @put 原始对象作用域。仅静态审计和源码修复，未运行 Gradle/单测/CI，无新增验证证据。

- **0917（AnalyzeRule.getElement 初始 Any payload 与 Regex 首匹配）：** 起始值使用显式 initialPayload.raw，@put 使用原始对象；新增 Regex first-match 专用 API，no match→null、null capture→typed PARSE failure；新增两项测试源码，未执行 Gradle/单测/CI。
- **0916（AnalyzeRule.getElement 多段原生对象链）：** 将单段原生结果入口扩展为多段 SourceRule pipeline，按上游执行 @put/makeUpRule/null-check/mode/replacement；跨段保留 CSS Elements、XPath JXNode list、JSON raw object、Regex capture row 与 JS raw Any?，WebJS object/null；新增两项测试源码，未执行 Gradle/单测/CI。
- **0914（AnalyzeUrl retry）：** 固定上游 `UrlOption.retry` 默认 0、负数 clamp 为 0、无 0–5 上限；本地 resolver/factory/transport 已移除人为限制，新增回归测试源码，未执行 Gradle/单测/CI。
- **0913（AnalyzeUrl 空白 body/headers 归一化）：** 固定上游 `UrlOption.setBody/setHeaders` 将空白 body 归一为 null、空白 headers 归一为 null；本地 resolver 已对齐并新增 1 项回归测试源码，未执行 Gradle/单测/CI。
- **0911（AnalyzeRule collection-root 最终解包审计）：** 固定上游只将 List、Java Array、Rhino NativeArray 解包为列表；普通标量/对象返回空列表，null 与 `Scriptable.NOT_FOUND` 被过滤。NativeArray 必须保留原对象给后续阶段，并延迟到最终解包按 length 逐项读取。本地 typed stage 已提供显式 wrapper 与延迟 reader，但 `RhinoSourceScriptRuntime` 尚未调用 `fromRhinoResult`，未注入真实 NOT_FOUND 单例和 NativeArray reader；真实 Rhino NativeArray 尚不能算兼容。静态审计，未运行 Gradle/单测/CI。后续静态 AnalyzeRule/AnalyzeUrl 审计已推进至 0917；生产 Rhino host adapter 延后至第三阶段。
- **0910（AnalyzeByJSonPath getObject/getList / collection）：** 固定上游 getObject 原样返回 ctx.read(rule)；getList 严格按 List<Any> 读取并复制 ArrayList，非 List/数组/标量/null/读取异常均回退空列表。组合 &&/||/%% 跳过空分支、|| 首个非空短路、%% 以首个非空列表定行并跳过 null。AnalyzeRule.getElement 的 JSON mode 调 getObject，getElementsRaw/getElements 调 getList。当前 collection pipeline 的首段与后续 JSON stage 已统一调用 result adapter 的 parse/getList，ReadContext 复用，String/其他对象按固定上游解析；不再把 Java Array 接受为 collection。原始 getObject 保留 typed Failure；getList 读失败按上游返回空列表。测试仅扩展既有测试方法，未增加 @Test 数量；未运行 Gradle/单测/CI，无新增通过证据。
- **0909（AnalyzeByJSonPath innerRule / scalar-list 组合）：** splitRule 选最早顶层运算符并按同一运算符递归；scalar getString 只拆 &&/||，list getStringList 拆 &&/||/%%。scalar && 换行拼接、|| 首个非空短路；list && 拼接、|| 短路、%% 交错且以首个非空结果定行数。innerRule 只替换非空 nested 结果，未解析 token 按上游 innerRule 游标推进规则保留；没有成功替换则回退完整规则。路径异常分别回退空字符串/空列表。新增独立 adapter 和 6 项测试源码，未执行 Gradle/单测/CI；生产 Rhino host 未接线。
- **0908（AnalyzeByJSonPath raw result / scalar-list unwrap）：** ReadContext 复用、String/对象 parse、raw Any? 保真；getString List 换行拼接和 scalar/null toString；getStringList List 逐项字符串化、scalar/null 单项包装；getList 只接受 List 并复制 ArrayList，非 List 回空列表。raw read 保留 typed Failure；转换 API 的读取错误按上游默认值返回。确认 NOT_FOUND 过滤不属于 JSONPath analyzer。新增 7 项测试源码，未执行 Gradle/单测/CI；生产 Rhino host 未接线。
- **0907（NativeObject raw result / preparer callback）：** 固定上游标量 JS/JSONPath 原始结果 stringification 与 getStringList 的 String/List-only cast；null、Undefined、NOT_FOUND、数组和异构 List 分支已补矩阵源码。preparer 的 @put、@get、nested-rule、JS 插值回调抛异常转 typed Failure，CancellationException 原样传播。initial payload 32 项、preparer 15 项源码，未执行 Gradle/单测/CI；生产 Rhino host 未接线。
- **0906（Rhino typed result adapter / getStringList cast）：** 对齐固定上游 nullable `List<String>?` 最终 cast；不对 List 元素逐项 stringify，NativeArray/Array/NOT_FOUND 等非 List 值在非 URL 模式返回 null、URL 模式返回空列表。增加精确 NativeArray/NOT_FOUND host adapter，保留中间对象 identity，NativeArray 元素读取延迟到最终 collection unwrap 以观察后续 JS 修改，再过滤 null/NOT_FOUND；pipeline 接入显式 wrapper。新增测试源码：initial payload 29、collection stage 11、pipeline 20；未执行 Gradle/单测/CI，无新增通过证据；生产 Rhino host 未接线。

- **0905（初始 payload scalar/list 结果矩阵）：** scalar NativeObject/LinkedTreeMap 补 HTML entity unescape；NativeObject JS/JSONPath List 保真、逐项 replacement、URL list 绝对化/去重测试已新增。initial payload adapter 测试源码累计 26 项；未执行 Gradle/单元测试/CI，无新增通过证据。

- **0904（getStringList 与 LinkedTreeMap 快捷键语义）：** 修正 nullable result contract，区分 null、String 换行拆分、非 URL 非 List→null、URL 非 List→空列表；新增 pre-makeUpRule `rawRule` 并用于 LinkedTreeMap scalar/list 直接 key lookup，保留 suffix/dynamic token 原样。新增 4 项测试源码，initial payload adapter 测试累计 20 项；未执行 Gradle/单元测试/CI。

- **0903（NativeObject 参数数量与 host callback 边界）：** 对照固定上游 `330e606c` 核对 `getParamSize() == ruleParam.size` 和首段分派顺序；新增参数数量矩阵及 property/JSONPath/JS/makeUpRule callback 异常与取消边界测试。host callback 异常转 typed Failure，CancellationException 原样传播。initial payload adapter 测试源码累计 16 项；未运行 Gradle/单元测试/CI，生产 Rhino host 未接线。

- **0902（初始 payload 快捷分支）：** 新增显式 NativeObject / LinkedTreeMap typed adapter、scalar/list 首段快捷分支和 dispatcher 路由；新增 10 项测试源码。未执行 Gradle/单元测试/CI，因此没有新增通过或失败证据；生产 Rhino host 仍未接线。


- **0901（第二阶段 scalar JS 原始结果保真）：** 新增 `evaluateJavaScriptResult` 原始 `Any?` 回调并接入 scalar JS mode；null 保留并跳过 replacement，Map 等对象可保持身份传给下一 JS segment。新增 2 项 dispatcher 测试源码，累计 49 项，未执行 Gradle/测试/CI。

- **0900（第二阶段 @get 变量作用域与初始 payload 分支审计）：** 固定上游 @get localBindings/特殊 bookName-title/owner 非空回退优先级与 @put owner 写入顺序；新增 context callback 契约说明及 1 项 preparer 测试源码，未执行。确认 NativeObject/LinkedTreeMap 初始内容快捷分支尚不能由 String-only SourceDocument 表达；scalar JS String callback 不能保留 null/原始对象。replacement 时序完成静态核对，未运行 Gradle/测试/CI。

- **0899（第二阶段标量 @put 原始内容作用域）：** 将 preparer 的 putContent 与当前阶段动态 content 分离；scalar dispatcher 每段 @put 使用 document.body。新增 1 项 dispatcher 测试源码，dispatcher 测试源码累计 47 项，未执行。
- **0898（第二阶段标量 JS 插值原始值）：** 新增 1 项 preparer 测试源码，验证 raw JS interpolation 的 null/String/integral Double/fractional Double/object 格式化；preparer 测试源码累计 11 项，未执行。
- **0897（第二阶段标量 makeUpRule 动态片段）：** 新增 2 项 preparer 测试源码，验证动态片段逆序副作用与原文本顺序拼接，以及 @、$.、$[、//的嵌套规则识别边界；未执行。
- **0896（第二阶段 NativeArray 中间态身份）：** 新增 1 项跨段 pipeline 测试源码，验证宿主确认的 NativeArray 原始对象身份传入下一 JS stage；pipeline 测试源码累计 18 项，未执行，生产 Rhino adapter 尚未接入。
- **0895（第二阶段各 selector mode collection 组合语义）：** pipeline 入口新增 CSS/XPath/JSONPath `||` fallback 与 `%%` interleave、Regex `&&` 子阶段语义测试源码 4 项，pipeline 测试源码累计 17 项；未执行，生产 Rhino/WebView callbacks 仍未接入。
- **0894（第二阶段跨模式 typed collection pipeline 输入矩阵）：** 新增 CSS Elements → raw JS identity → XPath JXNode，以及 JSONPath Map 列表 → raw JS HTML 转换 → CSS Element 两条跨段测试链路。新增 2 项 pipeline 测试源码，累计 13 项，未执行；生产 Rhino/WebView raw callbacks 仍未接入。
- **0893（第二阶段 SourceRule collection 多段切分与 @put 时序核对）：** 固定上游 `splitSourceRule` 的 JS_PATTERN/WebJS_PATTERN 扫描顺序；确认 collection 每段先执行 putRule，再判断 result null；putRule 通过 `getString(valueRule)` 使用 AnalyzeRule 原始 content。当前 pipeline 已按原始 `document.body` 在 null-check 前执行 @put。新增 2 项 pipeline 测试源码，累计 11 项，未执行。
- **0892（第二阶段 typed collection pipeline）：** 新增多段 SourceRule collection pipeline 与 dispatcher 入口，逐段执行 `@put`，按 DEFAULT/XPATH/JSON/REGEX/JS/WEB_JS 分派并原样传递 typed payload；不执行 makeUpRule/replacement suffix。增加 raw JS Any? 与 WebJS object-list callback contract，默认 fail-closed，生产 Rhino/WebView host 尚未接入。JSONPath typed payload 增加组合运算支持。新增 pipeline 9 项、stage value 7 项、JSONPath 2 项测试源码，未执行；覆盖 CSS→JS→CSS、WebJS object maps、null 中间值跳过、host-confirmed NativeArray 解包。
- **0891（第二阶段 typed payload consumer 矩阵审查）：** 核对 CSS/XPath/JSONPath/Regex 各自原生 payload consumer；不存在通用 `evaluateCollectionPayloadStage` 方法，统一执行入口由 0892 pipeline 提供。
- **0890（第二阶段 Regex typed payload consumer）：** Regex 输入严格按上游 `res.toString()`，新增 raw payload 入口与 1 项测试源码，未执行。
- **0889（第二阶段 XPath typed payload consumer）：** 原生消费 JXNode、Document、Element、Elements；新增 3 项测试源码，未执行。
- **0888（第二阶段 CSS typed payload consumer）：** 原生复用 Element / Element-backed JXNode，其他对象按 `toString()` 解析；新增 3 项测试源码，未执行。
- **0887（第二阶段 JSONPath typed payload consumer）：** 新增 `JsonPathRuleEvaluator.evaluateValuesFromPayload(payload, expression)`，直接消费前一阶段的原生 `ReadContext`、JSON 字符串、Map/List 等 Any 对象；字符串按 JSON 文本解析，非字符串对象直接交给 `JsonPath.parse(Any)`，返回原生 List 值，不经 `SourceDocument.body` 中转。新增 3 项测试源码，覆盖 Map、原生 List、JSON String、数字/布尔/字符串类型保真和缺失路径空列表。仅新增源码与静态检查，未运行 Gradle/测试/CI；CSS、XPath、Regex typed consumers 已在 0888–0890 补齐单段入口，多段 dispatcher 仍未完成。

- **0886（第二阶段 collection typed consumer implementation gate）：** 复核 0885 后发现 Quick Start 与 CI Summary 仍保留“直接实现多段 dispatcher”的旧指令，与 0885 已确认的 mode-specific typed consumer adapters 前置步骤冲突。本轮先冻结多段 dispatcher 的实现入口，统一唯一下一步为 adapters + 输入类型矩阵测试。实现时 CSS/XPath/JSONPath/Regex 必须分别消费上游原生类型；不得以 `SourceDocument(body = payload.toString())` 作为通用适配。JS/WebJS 继续等待 raw host value contract。仅完成文档顺序纠偏与源码边界复核；未改生产/测试代码，未执行 Gradle、测试或 CI。

- **0885（第二阶段 collection typed consumer audit）：** 对照固定上游 `AnalyzeByJSoup`、`AnalyzeByXPath`、`AnalyzeByJSonPath`、`AnalyzeByRegex` 构造器确认跨阶段输入不能统一转字符串：CSS 对 `Element` 直接复用节点，对 `JXNode` 仅在其为 Element 时复用、否则解析其文本；其他对象（包括 `Elements`）经 `toString()` 后按 HTML 解析。XPath 对 `JXNode` 保留节点（非 Element 节点改解析其文本），对 `Document/Element/Elements` 原生建树，其他对象按字符串解析。JSONPath 对 `ReadContext` 复用，对 String 解析文本，对其他对象直接 `JsonPath.parse(Any)`。Regex 的输入是上游 `res.toString()`。这确定了后续按 Mode 建立 typed consumer adapter 的准确边界；本次仅静态审计，未改源码、未运行测试。

- 0882 新增 3 项 LegadoAnalyzeRuleUrl + 2 项 LegadoRuleExpressionDispatcher 测试源码，覆盖 getStringList(isUrl=true) 逐项绝对化、空结果过滤和绝对化后去重；adapter 9 项、dispatcher 46 项，未执行。
- 0881 新增 3 项 LegadoRuleExpressionDispatcher 测试源码，覆盖 scalar URL 首项选择、baseUrl 空结果回退、空规则和动态脚本 fail-closed；dispatcher 测试源码累计 44 项，未执行。
- 0880 新增 4 项 SourceHttpGateway 测试源码，覆盖 URL option js/bodyJs Failure 与 CancellationException 传播；gateway 测试 18 项，未执行。
- 0879 新增 4 项 URL encoder + 2 项 request factory 测试源码，覆盖 GET/HEAD query、POST form/body、精确 Content-Type、null/空白 body 与 XML/JSON 媒体类型；encoder 13 项、factory 21 项，未执行。
- 0878 对齐 AnalyzeUrl header 大小写敏感覆盖与 OkHttp addHeader 追加语义；新增 transport 测试并更新 factory 断言，transport 15 项、factory 20 项，未执行。
- 0877 新增 1 项 resolver 与 1 项 SourceHttpGateway 测试源码，验证 URL option js 先观察 raw query、脚本结果再按 charset 编码；resolver 测试 32 项、gateway 测试 14 项，未运行 Gradle/单元测试/CI。
- 0876 新增 2 项 SourceHttpGateway 测试源码，覆盖 URL option js null 保留原 URL与 bodyJs null 字符串化为 null；SourceHttpGatewayTest 累计 13 项，未运行 Gradle/单元测试/CI。
- 0875 新增 1 项 AnalyzeUrl URL option headers 标量值转换测试源码，覆盖字符串/数字/布尔/null；LegadoUrlResolverTest 累计 31 项，未运行 Gradle/单元测试/CI。
- 0874 新增 2 项 AnalyzeUrl baseUrl options 后缀剥离回归测试源码；LegadoUrlResolverTest 累计 30 项，未运行 Gradle/单元测试/CI。
- 0873 新增 5 项 AnalyzeUrl optional network options 回归测试源码，覆盖 timeout、followRedirects、webView truthiness 和 null/blank unsupported options；LegadoUrlResolverTest 共 28 项，未运行 Gradle/单元测试/CI。
- 0872 修复 SourceRequestFactory origin/serverId 元数据请求透传的签名/构造遗漏；既有 factory 测试有断言但未执行，未运行 Gradle/单元测试/CI，不构成验证通过证据。
- 0871 新增 6 项 AnalyzeRule scalar URL 结果适配测试源码，覆盖首项选择、空值回退、redirect URL 解析和 HTTP(S)/data/javascript 边界；未运行 Gradle/单元测试/CI，不构成验证通过证据。
- 0870 新增 4 项 XPath typed collection 测试源码，覆盖 Number/Boolean/String 节点类型、组合结果、SourceRule 分派与旧字符串兼容层；未运行 Gradle/单元测试/CI，不构成验证通过证据。
- 0869 新增 3 项 XPath XML/HTML 解析上下文、表格片段和 collection 顺序/重复/错误传播测试源码；未运行 Gradle/单元测试/CI，不构成验证通过证据。
- 0868 新增 2 项 JSONPath collection 列表/null 语义回归测试源码；未运行 Gradle/单元测试/CI，不构成验证通过证据。

- 0867 新增 CSS collection 组合错误传播回归测试源码；未运行 Gradle/单元测试/CI，不构成验证通过证据。

- **0884（typed collection stage contract）：** 新增类型化中间结果模型、原生 CSS Elements/JSONPath Any? evaluator 与单段 typed dispatcher；支持 CSS/XPath/JSON/Regex，JS/WebJS 与 mixed-type combination fail-closed。新增 12 项测试源码，未执行。
- **0883（collection-root 上游语义审计）：** 对照固定上游确认多段 getElements 逐段 putRule、Mode-specific Any 结果传递、最终集合解包；不调用 makeUpRule 或 replacement suffix。仅静态审计，未改代码/未运行测试。
- **第一阶段正式验收通过：** 专用 Stage 1 Run #32 attempt 2（Actions ID `48662230003`，SHA `20d20e29afc6af4f02b56c44b626ce83705cb668`）完整成功。artifact XML 已核验：集成契约 524/524、Room JVM 15/15、Android Room Instrumentation 65/65，均 0 failures/errors/skipped；Rhino 固定依赖/扩展源码校验、KSP/schema export、Instrumentation 编译成功，生成 `LegadoCoreDatabase/1.json`。
- 第一阶段之后没有新的已授权 CI 验证。本阶段新增源码不能沿用 Run #32 作为通过证据。

## 历史状态快照（已过期，详见上方当前状态）

- 唯一开发分支：`main`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 该段为历史状态快照，登记范围/最新任务已过时；当前阶段、最新登记与唯一下一步以本文件顶部“当前状态”和 Quick Start 为准。
- 0973 已接入 context-enabled `getStringList(isUrl=true)` 完整多段 SourceRule 链；0974 收敛 initial-payload 快捷路径重复解析/分派；0975 将 dispatcher 内重复的组合递归与 Failure 传播统一委托给 `RuleCombinationEvaluator.evaluateNestedResult`，保留 leading-colon regex 与 collection leaf fallback。新增2项测试源码（dispatcher 76 项、组合 reducer 14 项），均未执行。
- 当前边界：NativeObject/LinkedTreeMap 仅在显式类型识别后使用上游快捷语义；普通 Map 不猜测。NativeArray/NOT_FOUND 的生产宿主识别、Rhino/WebView/BaseSource callbacks 仍留待第3阶段。collection-root `getElements` 不调用 `makeUpRule` 或 replacement。
- 验证边界：本轮仅静态审查、源码修改与 GitHub 回读；未运行 Gradle/单测/CI/APK，未启动或取消 CI，未修改 workflow，未使用服务器；原版 APK/数据只读。不得将测试源码计数视为通过数量。
- 下一步：核对 `@CSS:` 显式前缀在 scalar getStringList 与 object/collection getElements 的分支语义。
 
## 记录规则

- 只记录影响当前决策的重要成功/失败验证证据；已取消的 Actions 不保留在必读简表。
- 源码登记、静态审查、测试源码计数不等于测试执行或通过。
- 只有检查 Actions 原始日志、测试报告和 artifacts 后，才能记录真实验证结果。
- 完整 AnalyzeRule、真实书源端到端和 APK 真机验收分别判断，不以局部编译/测试代替。
