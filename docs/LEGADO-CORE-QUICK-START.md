# Legado 核心任务快速入口

> 最近更新：2026-12-12；main HEAD 开始时实时读取，不在文档中固定 SHA。

> 本文件只保留当前导航、状态、边界和唯一下一步；历史过程统一留在总清单和第三类分册，避免重复维护。

## 每次必读顺序

1. `AGENTS.md`：最高优先级的持久规则、六阶段开发顺序和授权边界。
2. 本文件：当前状态、阻塞项和唯一下一步。
3. `docs/project-completion-checklist.md`：只读“快速状态摘要”和最新日期记录；历史按需查，不通读全文。
4. `03-LEGADO-RUNTIME-INDEX.md`：只读第三类范围、分册规则和当前登记状态。
5. `03-LEGADO-CI-SUMMARY.md`：只读第三类覆盖范围、用途、最新登记和当前状态；不再加载逐条历史 CI 分册。
6. 只有涉及 PoC-3 / nested AJAX 时，才读取 `docs/audits/legado-runtime-poc3-service-contract-map.md` 的相关章节（当前门槛 §21.4–§21.6、§24.8–§24.12）及对应源码/测试。

## 当前基线（2026-12-12）

- 仓库：`xkszds/badcat-legado-client`。
- 唯一开发分支：`main`。
- main 的 exact HEAD 每次开始任务时从 GitHub `refs/heads/main` 实时读取；不在长期清单里硬编码 SHA，避免清单提交后立刻过期。
- 固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。不得静默升级。
- 第三类最新登记：0952；登记范围 0601–0952，共 352 条，剩余 0 条。
- 第一阶段——官方上游模型与无损序列化：已完成正式验收。Run #32 attempt 2（Actions ID `48662230003`）完整成功；集成契约 524/524、Room JVM 15/15、Android Room Instrumentation 65/65 均为 0 failures/errors/skipped。当前进入第 2 阶段 AnalyzeRule / AnalyzeUrl。0921–0924 已补齐 scalar HTML entity、type 二进制响应/data URI、type+HEAD 方法语义及主机限定 DNS；0925–0931 已完成 source proxy 配置、HTTP/SOCKS4/SOCKS5 transport、认证、redirect、连接复用及 CONNECT/SOCKS5 生命周期边界。0932 完成组合静态审计；0933 补齐上游 trust-all TLS 与 domain-global CookieStore；0934 又修正 HTTPS redirect 开关耦合、proxy client cache key、CookieJar marker 的保存门禁，并确保即使书源关闭 CookieJar 保存也仍读取既有 CookieStore；0935 补齐非 URL source-key CookieStore namespace；0936 对齐 XML response prolog/bodyJs 分支；0937 对齐默认 HTTP headers 与 User-Agent null sentinel；0938 接入 AppConfig.userAgent 持久化和上游默认值；0940 对齐响应 BOM/HTTP charset/HTML meta/ICU 检测顺序；0941 修正 `escape` 与空 charset 的 factory 校验；0942 以固定上游 ICU detector 替换 Android ICU 近似实现，并确认 encodedQuery/encodedForm safe set 一致；0943 完成 status/retry/redirect response 元数据审计；0944 审计自动解压和响应大小安全边界；0945 核对 URL-option 分支门禁；0946 接入 per-source concurrentRate 限流。TLS 不验证证书链/主机名、HTTPS 可降级到 HTTP、同一 registrable domain 的 Cookie 会跨书源共享，均为上游原样行为且存在明确安全/隐私风险。第二阶段测试源码尚未执行，不得视为通过；生产 Rhino/WebView/BaseSource 仍延后至第三阶段。
- 迁移边界：当前实际执行的旧数据迁移仅覆盖 `legado-book-sources.json`（AtomicFile）；Badcat 收藏/文件夹/阅读进度/书签/阅读历史仍未迁移。原版应用的 `/data/data/com.hhm.verticalsearch/` 与 `hhmss.db` 不属于本项目迁移输入，继续只读保护，不直接访问或改写。

## 六阶段开发顺序（不可跳序）

1. 官方上游模型与无损序列化：字段、默认值、nullable、未知字段、枚举/联合类型、嵌套对象及导入导出 round-trip。
2. 完整 AnalyzeRule / AnalyzeUrl：规则分派、选择器、集合/标量、变量、URL/options、脚本和替换。
3. Rhino 扩展 API、BaseSource 与 JS 生命周期：Java helper ABI、jsLib/mainJs、嵌套作用域、来源隔离、取消和执行限制。
4. 统一搜索、详情、目录、正文链：共享来源/运行时/请求上下文，分页和分阶段错误。
5. 批量正文、缓存令牌与持久化：批量加载、缓存身份/失效、持久状态、恢复和容量限制。
6. 最后才做坏坏猫 UI 集成与完整验收；保留原 UI，不用 UI 掩盖引擎缺失。

这六个是**开发阶段**，不是测试的“两层”。测试第一层包含自写功能/契约测试、固定版本 Rhino 依赖校验、受限 Rhino 宿主测试和第三类单元测试；第一层整体完成后，才进入第二层八大类完整验收。第二层仍受单独授权约束。

## 当前实施状态

- **0952（RuleAnalyzer top-level operator 分割与递归组合语义）：** 固定上游 `RuleAnalyzer.splitRule("&&", "||", "%%")` 在最早的 top-level 分隔符处确定当前 operator，只继续切分同类 operator；`AnalyzeByJSoup.getStringList/getElements` 随后递归处理各 branch。组合语义为 `&&` 合并所有非空结果、`||` 首个非空结果短路、`%%` 按位置交错且行数由第一个非空结果限定。本地 `RuleExpressionTokenizer.splitByFirstTopLevelOperator` 与 `RuleCombinationEvaluator.evaluateNested/evaluateNestedResult` 的递归、优先级和交错边界一致；嵌套括号/方括号/引号/转义保护覆盖现有测试。静态对照，无代码修改、未执行测试。

- **0951（RuleAnalyzer.trim 前缀清理语义）：** 对照固定上游 `RuleAnalyzer.trim()`，普通 legacy 根标记会连续消耗所有前导 `@` 与 ASCII 控制/空白字符，而非只去掉一个标记。本地 `normalizeLegacyRootMarker` 和 `@@` forced-default CSS 路径现统一使用相同 `dropWhile` 规则；保留显式 `@css/@xpath/@json/@regex/@js` 分派和 `@href/@attr(...)` 的当前根属性适配。新增重复 `@@@` 与 `@ + tab + space` 两项输入的等价回归测试；`CssRuleEvaluatorTest` 累计 30 项。未执行 Gradle/单测/CI。

- **0950（AnalyzeByJSoup scalar 输出与 URL 属性原始值审计）：** 对照固定上游 `getResultLast`：`@html` 会移除 script/style 后输出所选 Elements 的 outerHtml；`@all` 保留完整 outerHtml；`@text/@ownText` 直接用 Jsoup 提取；普通属性（包括 href/src）先返回原始 attr 值并去重。当前 `CssRuleEvaluator` 的 `@html/@all/text/ownText` 行为一致；主 `LegadoRuleExpressionDispatcher` 明确传 `resolveUrls=false`，所以 AnalyzeRule 的 href/src 保留原始相对值；可选 `resolveUrls=true` 仅用于 convenience selector API，不提前改变主规则链语义。0949 已对齐 textNodes ASCII trim。静态审计，无代码修改、未执行测试。

- **0949（AnalyzeByJSoup scalar textNodes trim 语义）：** 固定上游 `AnalyzeByJSoup.getResultLast("textNodes")` 对每个 direct TextNode 使用 `trim { it <= ' ' }`，只裁剪 ASCII 控制字符/空格；本地此前使用 Kotlin `trim()`，会额外裁剪 NBSP 等 Unicode whitespace。现改为与上游相同的 predicate，并新增 `&nbsp;alpha&nbsp;` 回归测试，确保 U+00A0 保留。`CssRuleEvaluatorTest` 增至 29 项；未执行 Gradle/单测/CI。

- **0948（AnalyzeByJSoup ElementsSingle 根索引与 special selector head 对齐）：** 固定上游 `ElementsSingle.getElementsSingle/findIndexSet` 对照本地 `LegadoElementIndex/CssRuleEvaluator`，补齐 `.0`、`!0`、`[0]` 等空 selector 根索引（空 head 取 `parent.children()`）；允许 `step=0` 并按上游归一化为窗口长度，因此只选 start；`class/tag/id/text` special head 按 `beforeRule.split('.')` 只取 `rules[0]/rules[1]`，分别调用 Jsoup `getElementsByClass/getElementsByTag/Collector(Evaluator.Id)/getElementsContainingOwnText`，移除此前非上游的多 class 交集扩展。新增 index root/zero-step 2 项、CSS special head/root index 1 项测试源码；未执行 Gradle/单测/CI。

- **0947（BaseSource.putConcurrent / source key 更新契约审计）：** 固定上游 `BaseSource.putConcurrent(value)` 只调用 `updateConcurrentRate(getKey(), value)` 更新进程级记录，不直接改写 `concurrentRate` 属性；`BookSource.getKey()` 对应 `bookSourceUrl`，本地 engine `BookSource.id` 从 `LegadoBookSource.sourceId` 原样投影，非 URL/TTS key 也不做归一化。当前 `LegadoConcurrentRateLimiter.updateConcurrentRate` 已对齐 N/M、正整数、无效输入保留旧记录、保留既有窗口时间/频次的行为；`LegadoBookSourceCodec.toEngineSource()` 已透传 concurrentRate。**未完成边界：** Rhino/BaseSource 的 `java.putConcurrent` ABI 和来源管理更新时的调用仍在第三阶段；本阶段只提供 limiter 与更新入口，不伪造 BaseSource。静态对照，无代码修改、未执行测试。

- **0946（AnalyzeUrl per-source concurrentRate limiter）：** 按固定上游 `ConcurrentRateLimiter.kt` 移植进程级 source-keyed request-frequency window：`N/M` 表示 M 毫秒窗口内最多 N 次；正整数表示 1 次/M 毫秒；空值/`0` 关闭；首请求占用一次，后续按频率计数、窗口到期重置，超额时 suspend `delay` 后循环重试，支持取消；新增 `updateConcurrentRate` 静态入口，保留既有窗口时间/频次。`SourceHttpGateway` 默认接入 `SourceRequestRateLimiter`，普通文本请求可通过 `skipRateLimit` 绕过；HTTP `type` 二进制请求仍限流，Base64 data URI 快速路径不占用限流记录。新增 gateway 1 项、limiter 5 项及 BookSource codec projection 1 项测试源码；`SourceHttpGatewayTest` 累计 22 项，`LegadoConcurrentRateLimiterTest` 5 项，`LegadoBookSourceCodecTest` 22 项；`BookSource.concurrentRate` 由 `LegadoBookSource.toEngineSource()` 无损透传；未执行 Gradle/单测/CI。**阶段边界：** `batch` 级预占位、blocking API、`java.ajaxAll` 的 skipRateLimit ABI 和 BaseSource.putConcurrent host wiring 仍留在第三阶段，不宣称已完成。

- **0945（AnalyzeUrl URL-option 执行门禁审计）：** 对照固定上游 `AnalyzeUrl.init/analyzeUrl/getStrResponseAwait/getByteArrayIfDataUri`，URL option `js` 在 type/data URI 分支前执行；`type` 响应跳过 `bodyJs`、WebView 与 `webJs`，但 HTTP type 仍经过 `getResponseAwait`；Base64 data URI 需要 `type`，在 HTTP/CookieStore/并发限流之前直接返回；普通文本的 `webView/webJs` 在本地保持 fail-closed，避免伪装成已实现。以上执行顺序与当前 resolver/gateway 门禁一致。发现 per-source `concurrentRate` limiter 尚未接入，作为独立 AnalyzeUrl gap 登记到 0946 处理；不提前接生产 WebView/Rhino/BaseSource。

- **0944（OkHttp 自动解压与 bounded response 上限审计）：** 固定上游与本地均使用 OkHttp 5.4.0；未显式设置 `Accept-Encoding` 时由 BridgeInterceptor 自动 gzip，并在上层读取 body 前解压、移除 `Content-Encoding/Content-Length`；显式 source `Accept-Encoding` 时沿用 OkHttp 原生透明解压门禁；deflate 不做额外自定义解压。当前本地 `maxResponseBytes=8 MiB` 在解压后的 HTTP body 读取阶段生效，data URI 也有解码上限；固定上游 `ResponseBody.bytes()` 没有此上限。这是项目既有 bounded-transport 内存安全控制，不属于可随上游兼容自动删除的 TLS/代理/Cookie 行为；按 AGENTS 的独立安全控制边界保留并明确记录差异。未改源码、未运行测试/CI。

- **0943（AnalyzeUrl HTTP status/retry/redirect response 元数据审计）：** 固定上游 `OkHttpUtils.newCallResponse` 与 `StrResponse` 对照本地 transport：2xx 直接返回；300–399 作为 redirect 结果不重试；其他已完成 HTTP status 在 retry 额度内重试；中间响应体消费并关闭后再重试；IOException 不由该 wrapper 重试。最终 `SourceHttpResponse` 保留 status code/message、最终 request URL、全部 response header values（含重复字段/Location）、解码 body 与原始 bytes；0939 已新增最终 redirect URL、Location 和重复 header 值回归测试。当前 `shouldRetryHttpResponse` 条件与上游一致，未发现需修改的代码差异。静态审计；未执行 Gradle/单测/CI。

- **0942（固定上游 ICU charset detector 与 encodedQuery/encodedForm 静态审计）：** 复核固定上游 `NetworkUtils.encodedQuery/encodedForm` 的 256 字符 allowlist、合法 `%HH` 跳过规则及 `AnalyzeUrl.queryEncoder` RFC3986 safe set，与本地 encoder 完全一致，无需改动。为避免 0940 使用 Android ICU 与上游 fork 检测结果不一致，改为 vendoring 固定 commit 的 8 个 `io.legado.app.lib.icu4j` Java 源文件（保留 Unicode/IBM copyright/license 头），Android factory 改用该上游同包 `CharsetDetector`；新增 GB18030 HTML 检测 Android Instrumentation 测试源码 1 项。`LegadoResponseTextDecoder` 的注入式检测顺序不变；新增的 ICU 实现为固定上游源代码，不代表已编译或运行。未运行 Gradle/单测/Instrumentation/CI。

- **0941（AnalyzeUrl charset 特殊值 escape 与空值语义）：** 固定上游 `AnalyzeUrl.encodeParams` 明确：charset 为 null/空串时按 UTF-8 并启用 already-encoded 检查；精确小写 `escape` 时不创建 Charset，按 UTF-16 code unit 使用 `EncoderUtils.escape` 输出 `%XX/%uXXXX`，且不跳过已有百分号编码。本地 encoder 已实现该规则，但 factory 之前错误地用 `Charset.forName()` 拒绝 `escape` 和空串。现仅对非空且非 `escape` 值调用 `Charset.forName()` 校验，保留 exact-case 上游行为；factory 回归测试覆盖 query、POST form、空 charset。修改现有 1 项测试源码，`SourceRequestFactoryTest` 仍为 30 项；未执行 Gradle/单测/CI。

- **0940（AnalyzeUrl response charset 与 BOM/HTML 编码检测）：** 固定上游 `OkHttpUtils.ResponseBody.text()` 证明 `UrlOption.charset` 只用于 query/form 参数编码，不覆盖响应正文解码；响应顺序为移除 UTF-8 BOM → HTTP Content-Type charset → `<head>` 内 meta charset/http-equiv → `EncodingDetect` fallback → UTF-8。此前本地把 request charset 直接用于响应解码，且未移除 BOM/做 meta 检测。现将 `SourceHttpRequest.responseCharset` 明确改为 `requestCharset`（只表示请求参数编码），transport 响应解码不再读取该值；新增 `LegadoResponseTextDecoder`，按上游顺序解析，并由 Android factory 注入固定上游 `io.legado.app.lib.icu4j.CharsetDetector` fallback；source factory 对 text/type 两条路径都验证 request charset，type 仍走 hex 原始字节分支。新增 decoder 6 项、transport 1 项测试源码，factory 原有 charset 测试扩展为 text/type 双路径；当前 factory 30、transport 43、decoder 6，均未执行 Gradle/单测/CI。

- **0938（AppConfig.userAgent 持久化与默认值接入）：** 对照固定上游 `PreferKey.userAgent`、`AppConfig.getPrefUserAgent()` 和 pinned `CronetMainVersion=152.0.0.0`，新增 Android `SharedPreferencesSourceHttpSettings`，持久化键名 `userAgent`，空白值回退到上游默认 Windows/Chrome UA；`BadcatReadingEngineFactory` 将该设置作为 live `defaultUserAgentProvider` 接入默认 OkHttp transport，并暴露 `sourceHttpSettings()` 供后续设置 UI 调用。新增 1 项 Android Instrumentation 测试源码，覆盖默认值、自定义持久化和空白回退，未执行。自定义注入的 `requestClient` 由调用者自行负责 UA 策略。

- **0937（AnalyzeUrl HTTP 默认请求头与 User-Agent sentinel）：** 对照固定上游 `HttpHelper`，OkHttp application interceptor 现在按上游追加 `Keep-Alive: 300`、`Connection: Keep-Alive`、`Cache-Control: no-cache`；`User-Agent: null` 精确 sentinel 会移除显式 UA，允许 OkHttp 后续 fallback；新增可选 `defaultUserAgentProvider`，仅在请求未提供 UA 时调用，显式 source UA 优先。新增 transport 2 项测试源码，`OkHttpSourceRequestClientTest` 累计 41 项，未执行。**未完成项：** 上游 `AppConfig.userAgent` 的持久化设置和默认值尚未接入本地 Android 设置；当前未配置 provider 时仍使用 OkHttp 自身 UA fallback，不能宣称全局 UA 已完全兼容。

- **0936（AnalyzeUrl XML response 与 bodyJs 分支顺序）：** 对照固定上游 `AnalyzeUrl.executeStrRequest` 与 `AppPattern.xmlContentTypeRegex`，补齐 XML Content-Type 匹配 `(application|text)/\\w*\\+?xml.*`；普通文本响应若为 XML 且 body 去空白后不以 `<?xml` 开头，则在原始 body 前加 `<?xml version="1.0"?>` 并直接返回，不执行 `bodyJs`；已有 XML declaration 时才继续执行 `bodyJs`。`type` 二进制响应不进入该分支。新增 `SourceHttpGatewayTest` 2 项测试源码，累计 21 项；未执行 Gradle/单测/CI。

- **0935（AnalyzeUrl 非 URL 书源 CookieStore 命名空间）：** 固定上游 `AnalyzeUrl.init/setCookie` 在 source key 不是 URL 时以 `source.getKey()` 作为 CookieStore domain fallback；先合并该 source-key Cookie 与显式请求 Cookie（显式值覆盖 source-key 值），再由网络层合并请求 URL registrable-domain Cookie（URL-domain 值最终覆盖同名项）。本地此前只读取 URL 域名 Cookie，漏掉 TTS/非 URL source key。现为 `SourceHttpRequest` 增加可选 `cookieStoreKey`，factory 对非 HTTP(S) source id 透传；transport 通过内部 request tag 注入一次 source-key Cookie，并在发出首个 network request 前清除 tag，避免跨 redirect 重复注入；URL-domain Cookie 仍逐 network exchange 加载。Android CookieStore 的 get/set/replace/remove 与 memory fallback 支持非 URL namespace。新增 SourceRequestFactory 1 项、OkHttp transport 1 项、Android CookieStore helper 1 项测试源码；测试源码累计分别为 factory 30、transport 39、Android CookieStore 7，均未执行。固定上游静态对照 `AnalyzeUrl.kt`、`CookieManager.kt`、`CookieStore.kt`、`HttpHelper.kt`；未运行 Gradle/单测/CI。

- **0934（AnalyzeUrl 代理与 CookieStore 残留上游对齐）：** 对照固定上游 `AnalyzeUrlNetworkOptions.buildRequestClient`、`HttpHelper.getProxyClient`、`CookieManager`、`CookieStore`，修正 `followRedirects` 同步控制 `followSslRedirects`；proxy client cache 仅以 ProxyConfig 为 key，不再按 sourceId 或 CookieJar 保存开关拆分；CookieStore 改为应用级 provider，始终读取并合并持久/会话 Cookie（存储值覆盖显式同名值），只有请求带 `CookieJar` marker 才保存响应 Cookie；OkHttp 自动 CookieJar 回调改为 no-op，避免关闭保存开关仍写入。补齐上游空 Cookie 名/空值解析及 persistent-only clear 行为，保留空合并时原始 Cookie header。新增/调整 redirect 与 Cookie 回归测试；`OkHttpSourceRequestClientTest` 38 项、`LegadoCookieStoreJarTest` 5 项、`SharedPreferencesSourceCookieJarTest` 6 项，均未执行 Gradle/单测/CI。仅静态检查，不代表运行通过。
- **0933（AnalyzeUrl 代理/TLS/redirect/Cookie 上游兼容收尾）：** 按固定上游完成 HTTPS→HTTP redirect 允许策略、trust-all TLS/hostname verifier、跨 source 的 registrable-domain CookieStore、persistent/session 分层、显式 Cookie 与存储 Cookie 合并（存储值优先）、CookieJar 请求标记、每个 network response（含 redirect）保存、4096 字符裁剪、set 覆盖/replace 合并/remove 域桶语义；旧 source-scoped SharedPreferences Cookie 数据做一次性迁移并保留旧偏好备份。0933 proxy client cache 移除 sourceId；0934 再移除 CookieJar 保存开关，并修正此前 followSslRedirects 固定开启及 CookieJar 关闭时不加载已存 Cookie 的残留。代理配置解析继续与上游 HttpProxyConfig 一致。新增 transport/Cookie/TLS/app Cookie 测试源码；静态检查，未运行 Gradle/单测/CI。
- **0932（AnalyzeUrl 代理/DNS/timeout/redirect/Cookie 组合审计）：** 固定上游与本地静态对照确认 proxy+dnsIp 互斥、原始 host DNS override、redirect host fallback、代理路由跨 redirect 保持、CONNECT/SOCKS5 取消与超时边界；timeout 的 read/call 派生规则一致。此前记录的 HTTPS downgrade 与 Cookie sourceId 隔离差异已在 0933 按用户上游兼容要求修正。未改源码、未新增测试、未运行 Gradle/单测/CI。


- **0931（HTTP CONNECT 握手取消与超时）：** 新增 2 项 transport 测试源码，覆盖取消挂起的 HTTPS CONNECT 后关闭 proxy socket，以及 CONNECT 响应等待受 read timeout 限制；`OkHttpSourceRequestClientTest` 累计 36 项。静态审查，未执行 Gradle/单测/CI。

- **0930（HTTP proxy HTTPS CONNECT 与连接复用）：** 新增 HTTPS CONNECT 407→Basic 认证测试及同一 source/proxy 的 HTTP keep-alive 连接复用测试；`OkHttpSourceRequestClientTest` 累计 34 项。静态审查，未执行 Gradle/单测/CI。

- **0929（HTTP proxy 认证与跨 host 请求头）：** 对照固定上游 CookieManager 与 OkHttp redirect/authenticator 行为，确认跨 host redirect 移除 Authorization、保留显式 Cookie；HTTP proxy 首个 407 后发送 Basic，第二次 407 停止重试。新增 2 项 transport 测试源码，`OkHttpSourceRequestClientTest` 累计 32 项，未执行 Gradle/单测/CI。

- **0928（代理重定向与 Cookie 域隔离）：** 上游与本地均由 source-scoped OkHttpClient 保持 proxy 路由跨 redirect；CookieJar 在每个 redirect URL 上重新按域匹配。本地继续拒绝 HTTPS downgrade 与带 credentials 的 redirect URL。新增 1 项跨 host proxy redirect/Cookie domain 回归测试，`OkHttpSourceRequestClientTest` 累计 30 项，未执行 Gradle/单测/CI。

- **0927（SOCKS5 代理连接生命周期）：** 对照固定上游 `Socks5Proxy.kt` 核对 connect timeout、SO_TIMEOUT、socket close、Call.cancel 与远端 DNS 语义；本地 transport 与上游边界一致，未发现需要改变生产代码的差异。新增 3 项 SOCKS5 tunnel 测试源码，覆盖远端 hostname HTTP 请求、取消关闭握手 socket、握手 connect timeout；`OkHttpSourceRequestClientTest` 累计 29 项，未执行 Gradle/单测/CI。

- **0926（AnalyzeUrl HTTP/SOCKS 代理客户端）：** 对照固定上游 `HttpProxyConfig.kt`、`HttpHelper.getProxyClient/parseProxyConfig`、`Socks5Proxy.kt`，新增 HTTP/SOCKS4/SOCKS5 配置解析、标准/旧式认证格式、HTTP 407 首次 Basic 挑战、SOCKS5 RFC 1929 认证与远端 DNS。SourceHttpRequest 携带 proxy 配置；factory 消费精确小写 source-header `proxy` 并拒绝与 dnsIp 并用；OkHttp 客户端按 sourceId/cookie policy/proxy config 隔离。新增 parser 8 项、SOCKS5 protocol 3 项测试源码；SourceRequestFactoryTest 29 项、OkHttpSourceRequestClientTest 26 项，均未执行 Gradle/单测/CI。

- **0925（AnalyzeUrl source proxy header 边界）：** 对照固定上游 `AnalyzeUrl.init()` 与 `getClient()`，确认精确小写 `proxy` 是书源客户端配置，不是普通 HTTP 请求头；上游同时禁止 proxy 与 dnsIp 并用。本地尚无 proxy-aware transport，现已从 source header 消费该字段：空白值移除不发送，非空值明确返回 UNSUPPORTED_RULE；与 dnsIp 同时出现返回 INVALID_SOURCE。新增 4 项 factory 测试源码，SourceRequestFactoryTest 累计 26 项。未运行 Gradle/单测/CI；HTTP/SOCKS5 代理客户端仍未实现。

- **0924（AnalyzeUrl dnsIp/resolveIp 主机限定 DNS）：** 对照固定上游 `AnalyzeUrlNetworkOptions.kt`，补齐 IPv4/IPv6 字面地址列表解析、`resolveIp` 旧别名、按最终请求 URL host 精确覆盖 DNS、其他 host 回退基础 DNS；请求链已从 resolver 透传至 OkHttp client。新增 DNS helper 4 项、resolver 1 项测试源码；LegadoUrlResolverTest 37 项、SourceRequestFactoryTest 22 项、OkHttpSourceRequestClientTest 20 项，均未执行 Gradle/单测/CI。

- **0923（AnalyzeUrl type 请求方法语义）：** 对照固定上游 `getStrResponseAwait(type != null) → getByteArrayAwait() → getResponseAwait()`，确认二进制响应不走普通字符串请求分支；上游 `getResponseAwait()` 仅 POST 发 POST，其余方法（包括 HEAD）均发 GET。本地 `SourceRequestFactory` 原先把 type+HEAD 透传成 HEAD，已修正为 GET；普通文本 HEAD 仍保持 HEAD。新增 1 项 factory 回归测试，`SourceRequestFactoryTest` 累计 22 项。仅静态核对和源码检查，未运行 Gradle/单测/CI。

- **0922（AnalyzeUrl type 二进制响应与 base64 data URI）：** 对照固定上游 `getStrResponseAwait/getByteArrayAwait`：非空 type 走原始字节路径并输出小写 hex，绕过 WebView/webJs/bodyJs，但保留 URL-option js 在取字节前执行；空白 type 归一为 null。`SourceHttpResponse` 新增可选 `bodyBytes`，普通文本响应仍按 charset 解码并同时保留原始 bytes；type HTTP 响应不做文本解码。base64 `data:` URI 在 transport 内联解码，不创建 HTTP 请求，并受 `maxResponseBytes`（默认 8 MiB）限制。data URI 工厂分支提前返回，跳过 headers/cookies/HTTP 参数构造；HTTP type 分支仍按 charset 编码 query/form，但不使用 charset 解码响应。新增 resolver 3 项、gateway 1 项、OkHttp transport 3 项测试源码；分别累计 36/19/19，均未执行 Gradle/单测/CI。

- **0921（AnalyzeRule scalar HTML4 unescape 时序）：** 对照固定上游 AnalyzeRule.getString，补齐普通 SourceRule 多段 scalar/string 链末尾的 HTML4 entity unescape；scalar URL 结果在 baseUrl/redirectUrl 处理前 unescape 一次。将同一 helper 用于 initial payload，避免 URL 路径先解码后被 URL adapter 再次解码；getStringList URL 列表不做 scalar unescape。新增 URL adapter、普通 scalar dispatcher、LinkedTreeMap URL initial payload 三项回归测试源码。仅静态检查，未运行 Gradle/单测/CI；下一步 0923 继续第二阶段剩余语义，不接生产 Rhino/WebView/BaseSource。
- **0920（AnalyzeUrl 重试执行边界审计）：** 对照当前 resolver、request factory 与 OkHttp transport，确认 retry 默认 0、负数归零且不设人为 0–5 上限；transport 只对已完成的非 2xx、非 3xx HTTP 响应重试，网络 IOException 不做 wrapper 层重试，重试前响应体由 awaitResponse 消费并关闭。此行为与现有固定上游 retry 合同记录一致；未改代码，仅静态审计，未运行 Gradle/单测/CI。
- **0918（AnalyzeRule.getElement 初始对象修复与 CSS/XPath 组合结果审计）：** 静态审计确认 CSS typed selector 组合通过 `RuleCombinationEvaluator` 保留 `Elements` 顺序与分支语义，XPath 组合保留 `JXNode` 列表；`getElement` replacement 按上游对单个原生结果 `toString()` 后统一执行，而非逐元素替换。审计同时发现 0917 声称的 initial payload 修复未完整落入 `evaluateSourceRuleElement`：起始值仍取 `document.body`，且 `putContent` 引用了未定义的 `originalContent`。已在 main 修复为 `document.initialPayload?.raw ?: document.body`，并将同一原始对象传给每段 @put。该修复仅静态检查，未运行 Gradle/单测/CI；dispatcher 测试源码仍为 55 项。0919 已进一步修复 collection-root 初始 payload 保真；后续任务已推进至 0923；当前唯一下一步以本节末尾为准，不接生产 Rhino/WebView/BaseSource。
- **0919（AnalyzeRule.getElements 初始 payload 保真）：** 发现 collection pipeline 首段与每段 @put 仍使用 `document.body`，会把显式分类的 Gson LinkedTreeMap / Rhino NativeObject 丢失或字符串化；已改为从 `document.initialPayload?.raw ?: document.body` 初始化原始对象，并将该原始对象传给每段 @put。CSS/XPath/JSONPath 首段统一走 typed payload consumer，避免首段与后续段输入语义分叉。新增 1 项 collection pipeline 回归测试源码，测试源码计数 21 项；静态检查，未运行 Gradle/单测/CI。后续任务已推进，当前唯一下一步见本文件末尾，不接生产 Rhino/WebView/BaseSource。
- **0916（AnalyzeRule.getElement 多段原生对象链）：** 将 0915 的单段入口扩展为多段 SourceRule 循环：每段按上游顺序执行 @put→makeUpRule→null 检查→mode 分派→replacement；CSS 输出 Jsoup Elements，XPath 输出 JXNode 列表，JSONPath 返回原始对象，Regex 返回首个 capture row，JS 通过 raw Any? callback，WebJS 仅接受 object/null。跨段保持原生对象身份，只有 replacement 将结果转成 String。新增两项多段链/空值后 @put 回归测试源码；dispatcher 测试源码 53 项。未运行 Gradle/单测/CI。后续 selector 组合与 suffix 审计已延续至 0917/0918。

- **0914（AnalyzeUrl retry 上游语义）：** 固定上游 `UrlOption.retry` 为 nullable Int，默认 0；`newCallResponse` 仅将负数 clamp 到 0，不设 5 次上限。本地 resolver/factory/transport 已移除 0–5 硬限制，新增 resolver/factory/transport 回归测试源码；`OkHttpSourceRequestClientTest` 16 项。未运行 Gradle/单测/CI。该项后续核对已推进至 0917。

- **0913（AnalyzeUrl 空白 body/headers 归一化）：** 对照固定上游 `UrlOption.setBody/setHeaders`，确认空白 body 必须归一为 null，空白 headers 字符串必须归一为空配置；本地 resolver 已修正并新增 1 项回归测试，LegadoUrlResolverTest 源码计数更新为 33。未运行 Gradle/单测/CI。后续静态缺口审计已推进至 0917，不接生产 Rhino。

- **0912（任务门禁纠正）：** 复核发现 0911 后“立即接生产 Rhino adapter”的导航与 `AGENTS.md` 六阶段顺序冲突；生产 Rhino 宿主接线属于第三阶段，当前第二阶段不得越级。0912 改为第二阶段剩余缺口盘点与不依赖生产宿主的契约补齐。Run #5795 已结束且失败，是文档 push 意外触发的 Android debug build，不是 Legado 兼容性验证；本轮未运行 Gradle/单测/CI。

- **0911（AnalyzeRule collection-root 最终解包审计）：** 对照固定上游确认 List/Array/NativeArray 的最终解包、null/NOT_FOUND 过滤与跨阶段对象身份规则。本地 stage contract 保留 List/Array identity，NativeArray 通过显式 wrapper 保留宿主对象并延迟读取；但生产 Rhino runtime 尚未接入 `fromRhinoResult`、真实 `Scriptable.NOT_FOUND` 与 NativeArray reader，真实书源中的 NativeArray 仍可能被最终解包丢弃。静态审计完成，未改运行时代码、未执行测试/CI。后续静态缺口审计已推进至 0917；生产 NativeArray/NOT_FOUND host adapter 延后至第三阶段。\n- **0910（AnalyzeByJSonPath getObject/getList 与 collection 入口）：** 固定上游 `getObject` 只返回 `ctx.read(rule)` 的原始对象，不做集合转换；`getList` 对单路径严格按 `List<Any>` 读取并复制为 `ArrayList`，标量、数组、null/非 List 与读取异常均回退空列表；组合 `&&/||/%%` 先递归分支，跳过空列表，`||` 首个非空短路，`%%` 由首个非空列表定行且交错时跳过 null。`AnalyzeRule.getElement` 的 JSON mode 调 `getObject`，`getElementsRaw/getElements` 的 JSON mode 调 `getList`；collection pipeline 每个 JSON stage 现统一复用 `LegadoJsonPathResultAdapter.parse/getList`，不再单独接受 Java Array，也区分 payload parse Failure 与路径读取空结果。新增 `getObject` 原始 API 入口并补充类型/异常矩阵测试源码；未执行 Gradle/单测/CI，生产 Rhino host 未接线。
- **0909（AnalyzeByJSonPath innerRule 与 scalar/list 组合）：** splitRule 选择最早顶层运算符，再按同一运算符切分并递归；scalar getString 只拆 &&/||，list getStringList 拆 &&/||/%%。scalar && 顺序换行拼接、|| 首个非空短路；list && 顺序拼接、|| 首个非空短路、%% 按位置交错并由首个非空列表定行数。innerRule 仅替换返回非空的平衡 {$...} token；未解析 token 按上游 innerRule 游标推进规则保留，无成功替换时回退完整原规则。路径读取异常分别回退空字符串/空列表。新增独立 LegadoJsonPathRuleAdapter 与 6 项测试源码；未执行 Gradle/单测/CI，生产 Rhino host 未接线。
- **0908（AnalyzeByJSonPath raw result 与 scalar/list 解包）：** 固定上游 parse：ReadContext 原样复用、String 解析、其他对象直接 parse；raw read 保留 Any?。getString 对 List 换行拼接、其他值含 null 调 toString；getStringList 对 List 逐项字符串化、标量含 null 包成单元素列表；getList 仅接收 List 并复制 ArrayList，非 List 不转集合。读取失败时上游分别回退空字符串/空列表；新 adapter 的 raw API 保留 typed Failure。确认 NOT_FOUND 过滤仅属于 AnalyzeRule.getElements 最终 JS collection unwrap，不属于 JSONPath adapter。新增 7 项测试源码；未运行 Gradle/单测/CI，生产 Rhino host 未接线。
- **0907（第二阶段 NativeObject raw result 与 preparer callback 边界）：** 固定上游确认 NativeObject scalar JS/JSONPath 结果按原始对象 `toString()`，null 最终为空串；getStringList 对 String 拆行、对 List 仅做擦除后的 `as? List<String>`，不逐项 stringify，null/Undefined/NOT_FOUND/数组等非 List 在普通模式返回 null、URL 模式返回空列表。新增 JS/JSONPath scalar/list 值矩阵测试。修正 preparer 对 @put nested-rule、变量写入、@get、nested-rule/JS 插值 callback 的异常边界：普通异常转 typed Failure，CancellationException 原样传播；新增 null/Undefined/NOT_FOUND/数组插值格式化和异常/取消矩阵。initial payload 测试源码累计 32 项，preparer 15 项；均未执行 Gradle/单元测试/CI。生产 Rhino host 仍未接线。
- **0906（第二阶段 Rhino typed result adapter 与 getStringList 类型契约）：** 对照固定上游 `AnalyzeRule.getStringList`，修正最终 nullable `List<String>?` 返回契约：String 按换行拆分；非 URL 模式只执行擦除后的 `as? List<String>`（不逐项 stringify）；URL 模式只对 List 逐项绝对化，非 List 返回空列表。因此 JS/JSONPath 的 NativeArray、Array、Scriptable.NOT_FOUND/其他非 List 结果按上游分别返回 null 或空 URL 列表。新增显式 Rhino collection adapter：固定 NativeArray 精确类名识别、由 host 提供 NOT_FOUND 单例和数组读取 callback，保留 NativeArray 原始身份到下一阶段，元素读取 callback 延迟到最终解包以观察后续 JS 修改，仅最终解包过滤 null/NOT_FOUND；异常转 typed Failure、CancellationException 原样传播。pipeline 支持 adapter wrapper，避免二次包装。新增 initial payload 3 项、stage adapter 4 项、pipeline 2 项测试源码；对应计数 29/11/20，未执行 Gradle/单元测试/CI。生产 Rhino/WebView host 仍未接线。
- **0905（第二阶段初始 payload 标量解包与列表结果矩阵）：** 对照固定上游 `AnalyzeRule.getString/getStringList`，NativeObject/LinkedTreeMap scalar stringification 后补 HTML entity unescape（jsoup Parser entity decoder，覆盖 named/numeric entity）；NativeObject JS/JSONPath List 保留原始列表值，补逐项 replacement 和 URL list 绝对化/去重测试。initial payload adapter 测试源码累计 26 项；未运行 Gradle/单元测试/CI。
- **0904（第二阶段 getStringList nullable 与 LinkedTreeMap 原始键语义）：** 对齐固定上游 null 返回、String 换行拆分、非 URL 非 List→null、URL 非 List→空列表；URL List 继续绝对化/去空/去重。修正 evaluator 与 dispatcher 的 nullable result contract。新增 `ParsedLegadoSourceRule.rawRule`，保留 SourceRule 构造后（剥离 mode prefix/@put）、makeUpRule 前的原始 key；LinkedTreeMap scalar/list 快捷分支按该 key 读取，不错误剥离 `##replacement` 后缀或展开动态 token。新增 4 项回归测试，initial payload adapter 测试累计 20 项；未运行 Gradle/单元测试/CI。
- **0903（第二阶段 NativeObject 参数数量与 host callback 边界）：** 对照固定上游 `330e606c` 的 `SourceRule.getParamSize() == ruleParam.size`、`makeUpRule` 逆序展开及 `getString/getStringList` 分支，确认 NativeObject 先 put→makeUpRule，再按 JS→JSON→paramCount>1→property lookup 分派；新增参数数量矩阵测试。NativeObject 的 makeUpRule、JS、JSONPath、property callbacks 已增加异常转 typed Failure 的保护，并保持 CancellationException 原样传播。新增 6 项测试源码，initial payload adapter 测试累计 16 项；未运行 Gradle/单元测试/CI，生产 Rhino host 尚未接线。
- **0902（第二阶段初始 payload 快捷分支）：** 为 `SourceDocument` 增加可选、显式分类的 `LegadoInitialPayload`，只允许精确识别的 Gson `LinkedTreeMap` 与固定 Rhino `NativeObject` 适配器进入特殊首段分支；普通 Map/对象不做猜测。实现 NativeObject / LinkedTreeMap 的 scalar `getString` 与 list `getStringList` 首段语义，NativeObject 的属性读取、JSONPath 与 JS 由明确 host callbacks 提供；LinkedTreeMap 只按首段 rule 直接取键，跳过 @put/makeUpRule/selector/replacement。URL scalar 保留 baseUrl/redirectUrl，URL list 保留逐项绝对化与去重。dispatcher 已接 scalar string、scalar URL 与 URL-list 入口。新增 10 项测试源码，覆盖精确类型识别、快捷分支跳过行为、原始对象身份、list/URL 输出和无 payload fail-closed；未运行 Gradle/单元测试/CI，生产 Rhino host 尚未接线。

- **最新 CI 状态：** Run #85（ID `48827754610`）失败于 `integration-contract:compileKotlin`；dispatcher 空规则分支泛型错误与 XPathRuleEvaluator 缺少 Jsoup `Tag` 导入已在当前 main 修复，但尚未重新编译验证。不得将该 Run 记为通过；未启动新 CI。

- **0901（第二阶段 scalar JS 原始结果保真）：** 新增 `evaluateJavaScriptResult` 原始 `Any?` 回调；scalar JS mode 现在保留 null 与对象值，null 不执行 replacement，非 null 对象只在 replacement 需要字符串时才转成字符串，未替换对象可原样交给下一 JS segment。新增 2 项 dispatcher 测试源码：null + 后续 @put 行为、Map 对象跨 JS segment 的身份保持；dispatcher 测试源码累计 49 项，未执行。

- **0900（第二阶段 @get 变量作用域与初始 payload 分支审计）：** 对照固定上游 `AnalyzeRule.get/put` 确认变量读取优先级为 localBindings（显式空值也直接返回）→ bookName/title 特殊值 → chapter/book/ruleData/source 的首个非空值；写入优先级为 chapter→book→ruleData→source。`LegadoSourceRuleContext` 仅提供 get/put callback，没有生产 owner，因此已明确记录宿主必须实现的契约，不虚构存储对象；新增 1 项 preparer 测试源码验证 @get 委托和显式空值保留。上游初始 `NativeObject` 与 `LinkedTreeMap` 是 `getString/getStringList` 的独立首段快捷分支，当前 `SourceDocument.body` 仅为 String，无法保真承载；scalar JS callback 也只能返回 String，无法表达 JS null/原始对象。替换顺序已核对为 put→makeUpRule→selector（空规则且有 suffix 时跳过 selector）→suffix；LinkedTreeMap 快捷分支例外，直接首键取值并跳过其余阶段。未运行 Gradle/测试/CI。

- **0899（第二阶段标量 @put 原始内容作用域）：** 对照上游 putRule 调用 getString(valueRule) 时不传 mContent，确认标量每段 @put 都使用 AnalyzeRule 原始 content；makeUpRule 的 @get/捕获/JS 插值仍使用当前阶段结果。为 preparer 分离 putContent 与动态 content，并在 scalar dispatcher 固定传入 document.body。新增 1 项 dispatcher 测试源码，累计 47 项，未执行。
- **0898（第二阶段标量 JS 插值原始值语义）：** 新增 evaluateJavaScriptInterpolation 原始标量回调契约；对齐上游 makeUpRule 的 null 省略、String 原样、整数 Double 去小数、其他对象 toString()。默认通过既有字符串回调兼容，宿主可覆盖提供原始值。新增 1 项 preparer 测试源码，preparer 测试源码累计 11 项，未执行。
- **0897（第二阶段标量 makeUpRule 动态片段顺序与规则引用判定）：** 对齐上游逆序执行动态片段、按原始文本顺序拼接；嵌套规则仅识别 @、$.、$[、// 前缀，单斜杠路径走 JS。新增 2 项 preparer 测试源码，未执行。
- **0896（第二阶段 NativeArray collection 中间态身份与最终解包）：** 对照固定上游 `getElements` 的 List/Array/NativeArray/null/`Scriptable.NOT_FOUND` 最终分支，复核本地只在宿主确认 Rhino NativeArray 后包装；新增跨段 fixture 验证 NativeArray 原始宿主对象传给下一 JS stage 时身份不变，最终结果仍由显式 wrapper 的元素列表解包。新增 1 项 pipeline 测试源码，累计 18 项，未执行；生产 Rhino adapter 尚未接线。
- **0895（第二阶段各 selector mode collection 组合语义）：** 在完整 collection pipeline 入口补充 CSS、XPath、JSONPath 的 `||` fallback 与 `%%` 交错夹具，并验证 Regex collection 的 `&&` 是正则抽取子阶段，不应误当作列表组合运算。新增 4 项 pipeline 测试源码，累计 17 项，未执行；生产 Rhino/WebView callbacks 仍未接线。
- **0894（第二阶段跨模式 typed collection pipeline 输入矩阵）：** 新增两条完整跨段 fixture：CSS Elements → raw JS identity → XPath JXNode consumer；JSONPath Map 列表 → raw JS 转 HTML → CSS Element consumer。测试验证中间值没有通过通用字符串化适配，最终输出仍是原生 JXNode/Element。新增 2 项 pipeline 测试源码，pipeline 测试源码累计 13 项，未执行；生产 Rhino/WebView callbacks 仍未接线。
- **0893（第二阶段 SourceRule collection 多段切分与 @put 时序核对）：** 对照固定上游 `AnalyzeRule.splitSourceRule`、`getElements`、`putRule` 确认 JS/WebJS 分段扫描顺序沿用上游的两个独立 matcher；每段先执行自己的 `putMap`，即使前一段结果为 null 也执行 @put，然后才跳过 selector。上游 `putRule` 通过 `getString(valueRule)` 读取 AnalyzeRule 原始 content，而非当前中间 payload；本地 pipeline 已按 `document.body` 在每段执行并保持 null-check 次序。新增 2 项测试源码，覆盖跨段 @put 原始 content 作用域与 null 中间值后仍执行 @put；pipeline 测试源码累计 11 项，未执行。

- **0892（第二阶段 typed collection pipeline）：** 新增 `LegadoCollectionPipelineEvaluator` 与 `LegadoRuleExpressionDispatcher.evaluateSourceRuleCollectionPipeline`，按 SourceRule 段逐段执行 `@put`，根据 DEFAULT/XPATH/JSON/REGEX/JS/WEB_JS 分派，并把前一阶段原生值交给下一阶段；collection-root 不执行 makeUpRule 或 replacement suffix。扩展 `LegadoSourceRuleContext` 的 raw JS `Any?` 回调和 WebJS 对象列表解码回调，默认实现仍 fail-closed，尚未连接生产 Rhino/WebView。JSONPath typed payload 已补 `&&`/`||`/ `%%` 组合读取。新增 pipeline 9 项、stage value 7 项、JSONPath 2 项测试源码，未执行；额外覆盖 JS null 中间结果按上游跳过后续阶段，以及宿主确认 NativeArray 后保留原生对象身份、仅在最终解包时读取元素。

- **0891（第二阶段 typed payload consumer 矩阵审查）：** 确认 CSS `evaluateElementNodesFromPayload`、XPath `evaluateNodesFromPayload`、JSONPath `evaluateValuesFromPayload`、Regex `evaluateSourceRuleRowsFromPayload` 分别消费各自原生类型；不存在通用 `evaluateCollectionPayloadStage` 方法，统一入口现由 0892 collection pipeline 提供。未运行测试/CI。

- **0890（第二阶段 Regex typed payload consumer）：** 新增 `evaluateSourceRuleRowsFromPayload`，严格按上游 `res.toString()` 把前一阶段对象交给 Regex，保留二维 group 0/捕获组行；新增 1 项测试源码，未执行。

- **0889（第二阶段 XPath typed payload consumer）：** 新增 `evaluateNodesFromPayload`，原生接受 JXNode、Document、Element、Elements；JXNode Element 继续作为上下文，其他对象按 `toString()` 解析；新增 3 项测试源码，未执行。

- **0888（第二阶段 CSS typed payload consumer）：** 新增 `evaluateElementNodesFromPayload`，原生复用 Element 和 Element-backed JXNode，非 Element JXNode/其他对象按上游 `toString()` 解析；新增 3 项测试源码，未执行。

- **0887（第二阶段 JSONPath typed payload consumer）：** 新增 `JsonPathRuleEvaluator.evaluateValuesFromPayload(payload, expression)`，直接消费前一阶段的原生 `ReadContext`、JSON 字符串、Map/List 等 Any 对象；字符串按 JSON 文本解析，非字符串对象直接交给 `JsonPath.parse(Any)`，返回原生 List 值，不经 `SourceDocument.body` 中转。新增 3 项测试源码，覆盖 Map、原生 List、JSON String、数字/布尔/字符串类型保真和缺失路径空列表。新增 typed payload 组合运算支持与 2 项测试源码；未运行 Gradle/测试/CI。

- **0886（第二阶段 collection typed consumer implementation gate）：** 复核 0885 后发现 Quick Start 与 CI Summary 仍保留“直接实现多段 dispatcher”的旧指令，与 0885 已确认的 mode-specific typed consumer adapters 前置步骤冲突。本轮先冻结多段 dispatcher 的实现入口，统一唯一下一步为 adapters + 输入类型矩阵测试。实现时 CSS/XPath/JSONPath/Regex 必须分别消费上游原生类型；不得以 `SourceDocument(body = payload.toString())` 作为通用适配。JS/WebJS 继续等待 raw host value contract。仅完成文档顺序纠偏与源码边界复核；未改生产/测试代码，未执行 Gradle、测试或 CI。

- **0885（第二阶段 collection typed consumer audit）：** 对照固定上游 `AnalyzeByJSoup`、`AnalyzeByXPath`、`AnalyzeByJSonPath`、`AnalyzeByRegex` 构造器确认跨阶段输入不能统一转字符串：CSS 对 `Element` 直接复用节点，对 `JXNode` 仅在其为 Element 时复用、否则解析其文本；其他对象（包括 `Elements`）经 `toString()` 后按 HTML 解析。XPath 对 `JXNode` 保留节点（非 Element 节点改解析其文本），对 `Document/Element/Elements` 原生建树，其他对象按字符串解析。JSONPath 对 `ReadContext` 复用，对 String 解析文本，对其他对象直接 `JsonPath.parse(Any)`。Regex 的输入是上游 `res.toString()`。这确定了后续按 Mode 建立 typed consumer adapter 的准确边界；本次仅静态审计，未改源码、未运行测试。

- **0884（第二阶段 AnalyzeRule typed collection stage）：** 新增 LegadoCollectionStageValue，明确 CSS Elements、XPath JXNode、JSON Any? 列表、Regex 二维捕获行、WebJS object list、JS raw value 与 Rhino NativeArray adapter 的类型边界；新增 CSS 原生 Elements evaluator、JSONPath raw values evaluator 和 evaluateSourceRuleCollectionStage 单段 typed 分派。该入口逐段 @put，collection 不执行 makeUpRule/replacement；JS/WebJS 因现有宿主只返回 String 而继续 fail-closed，组合混合类型暂不接通。新增 12 项 typed collection 测试源码，未执行。
- **0883（第二阶段 AnalyzeRule URL 列表结果接入）：** 新增 resolveListResults 与 evaluateSourceRuleUrls，按上游 getStringList(isUrl=true) 对每项相对 redirectUrl 绝对化、过滤空绝对结果、按绝对 URL 首次出现顺序去重；列表空结果不回退 baseUrl。新增 3 项 URL adapter + 2 项 dispatcher 测试源码，LegadoAnalyzeRuleUrlTest 累计 9 项、LegadoRuleExpressionDispatcherTest 累计 46 项，未执行。
- **0881（第二阶段 AnalyzeRule scalar URL 结果接入）：** 新增 evaluateSourceRuleUrl 静态 SourceRule URL-mode 入口：复用现有 selector dispatcher 取得结果，再调用 LegadoAnalyzeRuleUrl 处理首项、baseUrl 空结果回退和 redirectUrl 绝对化；空规则仍返回空字符串，动态/脚本/替换规则继续 fail-closed。新增 3 项 dispatcher 测试源码，LegadoRuleExpressionDispatcherTest 累计 44 项，未执行。
- **0880（第二阶段 AnalyzeUrl 脚本错误/取消传播）：** 新增 4 项 SourceHttpGateway 测试源码，覆盖 URL option js 失败阻止请求、bodyJs 失败按阶段返回、URL js/bodyJs 的 CancellationException 原样传播；SourceHttpGatewayTest 累计 18 项，未执行。
- **0879（第二阶段 AnalyzeUrl GET/HEAD/POST 编码语义）：** GET/HEAD 共用 query 编码；POST 严格按精确键名 Content-Type 判断是否表单编码；null body 转为空 form body，显式 Content-Type 下空白 body 归空，XML/JSON body 不误作表单；未配置 Content-Type 时 XML 与 JSON 都使用上游 postJson 默认媒体类型。新增 4 项 encoder、2 项 factory 测试源码，LegadoUrlParameterEncoderTest 13 项、SourceRequestFactoryTest 21 项，未执行。
- **0878（第二阶段 AnalyzeUrl header 大小写与追加语义）：** 对齐上游 LinkedHashMap：书源 header 与 URL options header 仅完全相同的键名覆盖；大小写不同的键保留为独立项；transport 使用 addHeader 追加，不合并为单值。Content-Type 分支判断改为精确键名。新增 1 项 transport 测试源码并调整/新增 3 项 factory 断言，OkHttpSourceRequestClientTest 15 项、SourceRequestFactoryTest 20 项，未执行。
- **0877（第二阶段 AnalyzeUrl URL js/query 编码时序）：** 对齐上游 URL option js 在 query/form 编码前执行；LegadoResolvedUrl 新增 urlForScript 保留原始 query，SourceHttpGateway 将其传给 js evaluator，js 非空结果后由 SourceRequestFactory 按 charset 编码。安全 transport url 仍在 resolver 中预编码供无脚本路径使用。新增 1 项 resolver + 1 项 gateway 测试源码，SourceHttpGatewayTest 累计 14 项，未执行。
## 不可越过的边界

- 原版 APK、原版应用数据只读；新客户端独立包名、签名和数据目录，不覆盖原应用。
- 优先 GitHub；不使用低内存服务器作为主构建环境。
- 用户已授权专用 Stage 1 test-only workflow 的验证；此授权不包含 APK 构建 workflow、分发 APK、取消其他运行或第二层八大类验收。
- 不擅自修改 workflow；除已授权的专用 Stage 1 验证外，不启动/重跑/取消 CI。
- 先规划再成组修改；每次 update_file 前刷新目标 SHA；普通文档提交使用 [skip ci]。源码/测试存在不等于验证通过。
- 每次任务结束记录修改、实际验证证据、CI 状态、未解决问题和唯一下一步。

## 唯一下一步

继续第 2 阶段，不进入 Rhino/BaseSource。Collection 多段 typed pipeline 的模式组合、跨模式 payload 与 NativeArray 身份边界已有代码和测试源码。0897–0898 已修正标量 makeUpRule 的动态片段逆序求值、嵌套规则前缀判定及原始 JS 标量结果格式化；0899 已将标量 @put 原始 content 与动态表达式的当前阶段 content 分离。0901 已补 scalar JS 原始结果通道；0902 已建立初始 payload typed contract 和 NativeObject/LinkedTreeMap scalar/list 快捷分支；0903 已核对固定上游 makeUpRule 参数数量与分派顺序，并补齐 host callback 异常/取消边界；0904 修正 nullable list 和 LinkedTreeMap 原始键；0905 补 scalar HTML entity unescape、JS/JSONPath list 保真、列表 replacement 与 URL list 测试；0921 已补普通 scalar/string 链末尾 unescape、scalar URL 单次 unescape，并修正 initial payload URL 双重解码；0922 已补 type 二进制响应与 base64 data URI 内联解码。唯一下一步 0953：继续第二阶段 AnalyzeRule 固定上游差异盘点；核对 `@CSS:` 显式 CSS 与 `@@` default-mode 的 parser-mode 切换、链式 selector 和最终 extraction suffix 的上游分支。不要把该工作扩展到 Rhino/BaseSource（第 3 阶段），也不要把 scalar makeUpRule/replacement 混入 collection-root。生产 Rhino/WebView callbacks 仍保持 fail-closed；不得将 scalar makeUpRule/replacement 混入 collection-root。

第二阶段测试源码均未执行；当前计数：parser 13、dispatcher 58、preparer 15、Regex 25、CSS 27、XPath 14、JSONPath 20、JSONPath result adapter 7、JSONPath scalar/list rule adapter 6、组合 evaluator 11、collection pipeline 21、stage value 11、initial payload adapter 33、AnalyzeUrl resolver 37、SourceHttpGateway 22、concurrent rate limiter 5、BookSource codec 22、ElementIndex 10、CssRuleEvaluator 30、SourceRequestFactory 30、LegadoUrlParameterEncoder 13、OkHttp transport 43、proxy parser 8、SOCKS5 protocol 3、LegadoUrlNetworkOptions 4、CookieStore adapter 5、unsafe TLS 2、app CookieStore 7、app HTTP settings Instrumentation 1、pinned ICU detector Instrumentation 1、response text decoder 6（均未执行）。源码数量不代表测试通过。不得启动 CI、构建 APK 或使用服务器；原版 APK 和数据保持只读。
