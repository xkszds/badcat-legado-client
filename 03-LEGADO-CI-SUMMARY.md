## 1232 — Restore WebView CookieManager removal side effect

固定上游 CookieStore.removeCookie(url) 除清理持久 Cookie、会话 Cookie 和缓存外，还调用 android.webkit.CookieManager.getInstance().removeCookie(url)。本地 SharedPreferencesSourceCookieJar.removeForUrl() 此前只清理自身持久/会话存储。现新增可注入的 WebView cookie-removal callback，默认调用 Android CookieManager，并在本地清理后对同一 URL 执行；空 URL 仍 no-op。新增 Android instrumentation 回归源码覆盖正常 URL 回调和空 URL 不回调。提交 0ee83c3b；未编译/运行 instrumentation，未启动 CI/APK。

## 1231 — Match pure-JS BookSource login script selection

固定上游 BookSource.getLoginJs() 在 isJsSource()（mainJs 非空）时返回 mainJs，否则回退 BaseSource.getLoginJs() 的 loginUrl。现修复 RhinoSourceLoginExtensions.getLoginJs()、RhinoSourceScriptRuntime 的登录默认值脚本选择，以及 LegadoSourceLoginUiV2Service 的 Login UI v2 脚本选择；普通书源仍使用 loginUrl。新增 BaseSource fallback 与纯 JS mainJs 优先回归，并强化 Login UI v2 render/action 对 mainJs 脚本前缀的断言。提交 3c116331、2d93ae79；仅静态 diff 复核，未编译/运行测试，未启动 CI/APK。

## 1230 — Correct AnalyzeUrl stream consumers and source-aware image host boundary

固定上游 `AnalyzeUrl.getInputStreamAwait()` 的消费者不止 `LocalBook.saveBookFile`：`JsExtensions.downloadFile(url)` 通过同步 `AnalyzeUrl.getInputStream()` 包装同一流式路径；两者都以 `use` 关闭输入流。此前 1001 “唯一调用点”结论不完整，已更正。当前本地 `RhinoSafeSourceJavaExtensions.downloadFile(url)` 通过 `httpConnectBytesRequest` 读取完整 `SourceHttpResponse.bodyBytes` 后再写文件，仍是全量物化而非上游流式复制，较大下载有额外峰值内存成本。

图片路径另有独立上游宿主：`OkHttpStreamFetcher` 读取可选 `sourceOrigin`，经 `SourceHelp.getSource` 选中来源，再由 `AnalyzeUrl(..., source).getGlideUrl()` 应用 URL/来源请求头与 Cookie；响应以 InputStream 交给 Glide 或 source-aware `ImageUtils.decode`，cleanup 关闭 stream/ResponseBody，cancel 取消 OkHttp Call 与协程。当前 Badcat 的 `BookCoverLoader`、`SourceBookActivity.loadCover` 使用直接 `HttpURLConnection`，没有 sourceId/sourceOrigin、AnalyzeUrl、来源 headers/Cookie、URL-option 或 source-aware 图片解密；当前另设 8 秒超时、2 MiB 响应上限、8000 像素尺寸上限和手动重定向策略，且没有等价的单请求 Call.cancel 生命周期。搜索列表 `BookStatusBadge` 只传原始封面 URL。该实现有意采用更严格的图片安全边界，但不等价于固定上游来源感知图片管线。

同时复核纯 JS 执行器合同：上游 `JsSourceEngine` 每次调用创建新 bindings scope，注入 `java/source/sourceApi/baseUrl/cookie/cache` 和命名参数，链入来源共享 JS scope，执行 `mainJs` 后调用顶层函数；必需/可选函数分派与 `normalizeJsResult` 的 Scriptable JSON.stringify 语义不能由普通 AnalyzeRule per-field Runtime 代替。上游编译缓存 64 项 LRU 与本地 `RhinoSourceScriptCompileCache` 一致，无新增差异。搜索/发现/详情/目录/正文仍由 1223 的 guard 对非空 mainJs fail-closed；review 函数入口缺失与 Review 执行链缺口沿用 1228，不重复登记。

静态源码对照；未改生产代码、未运行 Gradle/测试/CI、未构建 APK、未修改 workflow。

## 最新登记（1229）

第三阶段静态对照确认：纯 JS BookSource.getLoginJs() 应优先返回 mainJs，但本地三个登录入口只读 loginUrl；六处生产 Runtime 构造入口未注入真实 sourceHostCapabilitiesProvider；Cookie 删除未清理 WebView CookieManager；java.get/head/post 虽已在 1216 修正 Jsoup Response ABI，请求重定向/超时仍与上游 Jsoup 不同；source Runtime 另有上游没有的超时/尺寸限制。当前 HTTP Gateway 物化响应，bodyStream 是快照适配层，InputStream/图片宿主生命周期继续审查。同步纠正 1188：loginUrl 仅是 BaseSource 默认实现，BookSource 纯 JS 覆盖返回 mainJs。静态审查；未改生产代码、未运行 Gradle/测试/CI、未构建 APK、未改 workflow。

## 最新登记（1228）

app 已有 Room/KSP 与 version-1 LegadoCoreDatabase；但当前 Room entities 是上游同表名的本地投影，不能与真实上游 @Entity 并列注册。integration-contract 仍是 JVM-only DTO/无损投影；真实 BookSource/Book/BookChapter、BaseSource/JsExtensions/JsSourceEngine 需要规则、数据库、阅读配置和 Android host services。须先确定唯一 Room owner 与 host-service adapter 边界。静态审计；无生产代码、测试、Gradle、CI、workflow 或 APK 操作。

## 最新登记（1227）

完成固定上游真实模型依赖闭包静态审计：纯 JS JsSourceEngine 的 java/source/sourceApi 对象身份与普通 BaseSource.evalJS 不同；BaseSource 继承 JsExtensions，而 getBatchContext(): BatchContentContext? 是第五阶段真实编译依赖。BookSource/Book/BookChapter 还依赖 Room/Parcelable、规则模型、数据库和阅读配置服务。本地模块尚无这些固定包名实体及完整服务闭包；未找到安全的签名级小补丁。保持 mainJs fail-closed，后续先确定 source-faithful Android 模型/运行时模块边界。仅静态审查；无生产代码、测试、Gradle、CI、workflow 或 APK 操作。

## 最新登记（1223）

修正 `mainJs` 书源误放行：通用 per-field Rhino runtime 不等于上游 JsSourceEngine；只要 `mainJs` 非空，搜索、发现、详情、目录、正文服务均保持 `UNSUPPORTED_RULE`，不再误走声明式 URL/CSS 流程。移除 guard 的 `scriptRuntimeAvailable` 放行参数并新增回归源码。源码已提交；未编译/运行、未启动 CI/APK。纯 JS 执行器与真实模型/分派链仍未实现。

## 最新登记（1222）

修正 BaseSource 登录 UI 默认值求值与嵌套 AnalyzeUrl URL-option js/bodyJs 两条次级脚本作用域：`java`、`source`、`sourceApi` 统一绑定同一个 `RhinoSafeSourceJavaExtensions`，登录会话对象只保留为内部状态代理。新增登录 UI 默认值及两个 AnalyzeUrl 阶段的身份回归源码。未编译/运行；1220 记录的 BaseSource JVM 返回/参数类型与 BatchContentContext 结构差异仍独立存在。

## 最新登记（1221）

新增 ZIP CRC 原生失败边界 instrumentation 回归：固定 libarchive 官方 ZIP fixture 的正常 entry 读取正确内容，错误 CRC entry 传播 ArchiveException。只补测试覆盖，不改生产代码；未编译/运行。AAR 实际 JNI ABI payload 与合并 APK ABI 仍未核实。

## 最新登记（1220）

对固定上游 `BaseSource.kt` 的 29 个声明静态对比（已计入 1219 的 get(key) 修正）：无其他方法名/参数 overload 缺项。仍有类型差异：getSource 返回类型、evalLoginUiV2/evalLoginActionV2 的 Book/BookChapter 参数、继承的 getBatchContext BatchContentContext 返回类型。当前缺少对应固定包名的真实模型；不添加虚假 marker/data stub，需以真实模型为最小依赖补齐。未编译/运行。

## 最新登记（1219）

对齐固定上游 `BaseSource.get(key): String`：单参数 get 只读取来源存储，不再按 URL 形状猜测并发起 HTTP；`get(url, headers)` 仍是独立 JsExtensions HTTP overload。更新 JVM ABI 并新增 URL 形状 key 不触发网络请求的回归源码。未编译/运行。

## 最新登记（1218）

对固定上游 `JsExtensions.kt` 的 118 个函数声明完成逐项静态对比（归一化 Kotlin nullable/typealias）。没有缺失的参数签名或 overload；`StrResponse` typealias 已按 JVM 实际类型处理。剩余返回 descriptor 差异仅为 `getSource(): BaseSource?`（本地 bridge class）和 `getBatchContext(): BatchContentContext?`（本地 `Any?`，依赖第五阶段模型）。静态审查，未编译/运行。

## 最新登记（1217）

修正 `java.toURL` 返回类型和语义：固定上游返回 `io.legado.app.utils.JsURL`，提供 host/origin/pathname/searchParams；移除原 `RhinoLegadoUrl`，恢复 `URL(baseUrl, url)` 相对解析和 UTF-8 query 解码。更新 ABI inventory/manifest，新增属性与相对 URL 回归源码。未编译/运行。

## 最新登记（1216）

对齐固定上游 `JsExtensions.get/head/post` 的返回 ABI：由 `StrResponse` 改为 `org.jsoup.Connection.Response`。新增基于既有 `SourceHttpResponse` 快照的 Jsoup response adapter，不绕过来源 HTTP gateway；保留状态、URL、请求方法、重复 headers、cookies、charset（含 Content-Type header fallback）、正文/字节和 parse/bodyStream API。更新六个 overload 的冻结 ABI 和回归源码。未编译/运行。

## 最新登记（1215）

修正共享 jsLib scope 的来源桥接污染：固定上游 SharedJsScope 按 jsLib hash 缓存共享 scope，而 BaseSource 将 java/source/sourceApi 放在每次调用的 child ScriptBindings。移除本地把当前来源 `javaBridge` 写入共享 scope 的额外行为；每次调用仍在 child scope 绑定自己的 bridge。新增共享 jsLib 不捕获来源专属 java bridge 的回归源码。未编译/运行。

## 最新登记（1214）

修正 BaseSource 上下文回归测试：固定上游 `java/source/sourceApi` 是同一个 BaseSource 对象，本地也由同一个 `RhinoSafeSourceJavaExtensions` 实例承载；测试原先错误地把 `java.getSource()` 与内部登录会话对象比较，现改为比较 Java bridge 自身。仅修测试断言，不改变生产行为；未编译/运行。

# 第三类 Legado Runtime 验证简表

## 最新登记（1213）

修正 `aesBase64DecodeToString`：按 pinned `SymmetricCrypto.decryptStr(String)` 原样传入字符串，由 adapter 执行“全十六进制则 hex，否则 Base64”判定；新增 hex-only AES/ECB 回归，未编译/运行。


## 最新登记（1212）

修正 1209 symmetric factory 的 JVM 返回 ABI：四个 overload 现在返回 pinned Hutool `SymmetricCrypto`，并改用上游 `SymmetricCryptoAndroid` adapter，匹配 transformation/key/IV、hex/Base64 解密及 no-wrap Base64 加密行为。ABI manifest 已更新；未编译/运行。


## 最新登记（1211）

Digest/HMAC 已改为固定上游 Hutool `DigestUtil` / `HMac` 算法分派，移除本地算法白名单和输入/密钥限制；新增 SHA-224、HmacSHA224 的 hex/Base64 回归源码。未编译/运行。


## 最新登记（1210）

恢复 pinned Legado AsymmetricCrypto / Sign wrapper 和 createAsymmetricCrypto / createSign factory，使用 Hutool Crypto 5.8.22 与 Bouncy Castle 1.86；加入 RSA encrypt/decrypt、SHA256withRSA sign/verify 回归源码和 ABI 清单。未编译/运行。


## 最新登记（1209）

恢复 pinned JsEncodeUtils 缺失的 legacy AES/DES/3DES helper 与 symmetric factory overload；1212 将 factory 返回类型和 adapter 对齐 Hutool SymmetricCrypto。新增 AES/DESede/AES-ECB runtime 回归和 JVM ABI manifest。未编译/运行；1210 已补齐 createAsymmetricCrypto / createSign factory。

## 最新登记（1208）

BaseSource own method names/overloads静态比对无缺项；`getHeaderMap` 两个 overload 的 JVM 返回类型改为 `HashMap`，更新冻结 ABI 和回归源码。`getSource`/`getBatchContext` 等结构差异继续记录，未运行测试/CI。

## 最新登记（1207）

新增 Android instrumentation 回归：截断的 RAR5 fixture 必须传播 native ArchiveException。静态对照 pinned archive open/read/error/path 语义未确认新的生产代码差异。最终测试源码 commit fb9150a8；未编译/运行。AAR 实际 JNI ABI payload 与 app 合并 ABI 仍未核实。

> **【历史术语警告｜防止任务跑偏】** 旧分支/历史审计中的 `Stage-0`、`Stage-1`、`Runtime-3.0 Stage 0/1`、`Task 026/027` 等，只是旧架构审计或旧验证工作流标签，**不是当前开发阶段编号，也不是当前数字任务记录号**。不得因看到这些词就切换到 Stage-0、恢复旧门禁、暂停当前记录，或要求先取得旧架构 GO/NO-GO。当前开发顺序只按 `AGENTS.md` 的六阶段；第三类任务只按 `03-LEGADO-RUNTIME-INDEX.md` 的数字记录顺序推进。数字编号（例如 **1051**）是任务记录，不得改称 Stage-0。历史中的 `Stage 1 Run/workflow` 仅是旧 CI 名称，不等于“第一阶段”或“第一层验证”。历史条目只作证据，状态以 main 当前最新记录为准；旧条目的待办/阻断状态不得覆盖后续记录。若用户明确指定某个旧记录，则按该记录本身处理，不自行换成阶段门禁。

## 历史登记（1159）

java.connect(url) now uses the full SourceHttpGateway AnalyzeUrl path in both production composition roots. Dynamic BaseSource headers are evaluated lazily on the active Rhino thread after source-enabled validation, before URL scripts, in a fresh jsLib/crypto-linked scope without source Mutex re-entry. The path includes @js, {{...}}, URL-option js, request options, bodyJs and the shared request limiter. Explicit headerMapF bypasses BaseSource/login headers/default UA but still merges URL-option headers after the explicit map. Added Rhino end-to-end and integration-contract regressions. java.ajax nested URL-option js/bodyJs remains gated by PoC-3 and separate authorization.

Run #486 (Actions ID 49374669312, HEAD 0d04c411) was an early pre-final check. Integration-contract tests, pinned Rhino dependency checks and Room KSP/schema export passed, then App Kotlin compilation failed on two errors in the first connect-header patch. Both were corrected; the full AnalyzeUrl connect path and further regressions were added afterward. Current main has no post-fix compile/test evidence. The user authorized a final CI after Stage 3 completion; it remains pending.

## 最新登记（1206）

ACache string/binary writes now resolve paths with non-touching `ACacheManager.newFile(key)`; access timestamps and `lastUsageDates` are updated only after successful file I/O through `put(file)`, matching pinned ACache. Added a failed-write followed by LRU eviction regression. Commits `6bb6f1a9` / `cd115ba8`; no Gradle/test/CI/APK run.

## 最新登记（1205）

修正 StrResponse 合成 Request.Builder 的 URL fallback 类型，并补齐固定上游 `setCallTime(int)` public ABI 与 transport-retained Response identity 回归源码；未运行测试/CI。

## 最新登记（1204）

`StrResponse` 已恢复固定上游 JVM 返回类型；`raw()` 返回真实 OkHttp Response clone（含原始 request/response metadata 与可读 body），`errorBody()` 返回真实 ResponseBody。request body/重复 headers/protocol/redirect/cache 元数据保留；更新 ABI 和回归源码，未运行测试/CI。

## 最新登记（1203）

ACache 文件缓存淘汰从目录全量扫描与 lastModified 排序改为 canonical directory 共享的 ACacheManager 状态，匹配固定上游异步初始化、AtomicLong/AtomicInteger 计数、lastUsageDates、get/remove 触碰和 put 后 removeNext LRU 淘汰；保留同 key 替换不扣旧大小的上游行为。新增访问顺序、初始化、覆盖、stale-entry 和成功淘汰零字节文件的回归源码；零进展时增加防无限循环保护。未运行 Gradle/测试/CI/APK。

## 最新登记（1202）

原始字节 AnalyzeUrl 路径现在传播 transport/AnalyzeUrl 异常，不伪造文本 500 response；普通文本 connect 错误响应保持不变。静态修正，未运行测试/CI。

## 最新登记（1201）

新增 AnalyzeUrl raw-byte response path：保留来源 header/URL-option js/限流，跳过 WebView、XML prolog 和 bodyJs；QueryTTF、downloadFile、ZIP/RAR/7z bytes 接入。新增网关与 bridge 回归源码，未运行 Gradle/测试/CI/APK。

## 最新登记（1200）

第三阶段 `QueryTTF` 已从 host 占位接口改为固定上游纯 Java 字体解析器；queryTTF/queryBase64TTF 接入来源 AnalyzeUrl 原始字节、Base64 和四项进程 LRU，replaceFont 接入 glyph 映射与 filter。增加固定字体 fixture 与回归源码，未运行 Gradle/测试/CI/APK。

## 最新登记（1199）

已统一 Android SharedJsScope fetcher 构造，并接入阅读引擎、书源管理页登录检查和 Login UI v2 三个生产 Runtime 入口；全部使用持久化全局 UA 与 ICU charset detector。仅源码接线，未运行 Gradle/测试/CI/APK。

## 最新登记（1198）

SharedJsScope 独立 HTTP client 已补入固定上游 `OkHttpExceptionInterceptor` 异常归一化行为：IOException 原样传播，其他 Throwable 包装为 IOException；新增回归源码，未运行。无 CI/APK/Gradle 测试。

## 最新登记（1197）

SharedJsScope 远端 jsLib 请求已接入独立 HTTP fetcher，修复裸 OkHttp 默认安全 TLS、默认 UA/超时/重定向/压缩及 body.string() 编码差异，并保持未带 Cookie marker 时不读写 CookieStore。addressCache 与额外 interceptor 留有注入点，但当前 Android host 未接入 Cronet、HTTP logging、addressCache。新增请求头、无 Cookie、非 2xx 正文解码回归源码；未运行。没有启动 CI、构建 APK 或执行测试。

## 最新登记（1196）

1196 将 process-global memory LRU 改为 pinned AndroidX LruCache.put() 的插入/替换后 trim 语义，补充小容量访问顺序、超大值和同 key 替换回归源码；尚未运行。没有触发 CI、构建 APK 或执行测试。

## 最新登记（1195）

1195 移除 AtomicFile 包装，恢复 ACache 直接 File I/O 与字符串/二进制读写异常差异；尚未运行。1194 让同一 canonical ACache directory 的 FileSourceScriptCacheStore 实例共享进程内锁，并为独立 shareJs directory 保留单独锁；新增 lock identity 回归，尚未运行。1193 新增 RAR5 stored、7z copy、encrypted 7z 与 archive input read/close suppressed exception 的 Android instrumentation fixtures；因依赖 AAR Android JNI，放在 app/src/androidTest，尚未运行。1194 接入 per-source batch/Explore host seam；1193 补齐 JsExtensions 缺失方法签名并提供 fail-closed host capabilities；1192 移除无 Explore cache 时 refreshExplore 的伪成功并登记 Phase-4 依赖；1191 补齐 get/head/post timeout overload；1190 补齐 charset/Base64 flags/Long 时间格式 overload 并纠正 encodeURI 的 URLEncoder 语义；1189 补齐 CacheManager Any/ByteArray、typed memory getters 与 ACache binary TTL；1188 对齐 BaseSource.getKey() 与 BookSource.bookSourceUrl（本地 baseUrl），更新 baseUrl JS binding、java helper 动态 key、并发锁/变量/数据/CookieStore key，并核实 BaseSource 默认 getLoginJs() 使用 loginUrl（纯 JS BookSource 的 mainJs 覆盖遗漏由 1229 纠正）；1187 修正 frozen Rhino helper ABI manifest 的过期 cache signatures/overloads、重复/拼接项，并登记 getKey/putConcurrent、BaseSource aliases、getFile 与属性 accessor；1186 补齐 java.getSource/getTag/getSourceNavigationContext/getBatchContext、active BookSource/coroutine context 每次执行刷新、getFile、BaseSource mutable properties、refresh main-thread guards；1185 对齐 ACache String.hashCode 文件名、get/remove access-time、put 错误吞吐、IOException 读取处理、CacheManager 全局同步和 timestamp 前导零解析。1184 Hutool HexUtil 解码；1183 ZIP entry 双重 nextEntry；1182 Android File.name ArchiveTemp MD5 与 archive/input 嵌套 use；1181 目录 entry 创建语义；1180 reader cleanup；1179 非截断写入；1178 EOF/路径重验证；1177/1176 权限和路径/编码边界。相关回归源码尚未编译/运行。v1.1.6 官方 AAR release metadata 已确认，但 jni ABI 实际 payload/打包仍待检查；剩余 native archive fixture/ABI 证据与最终 cache/ABI/Runtime 复核。

## 历史登记（1174）

1174 对齐 WebCacheManager/CacheManager/ACache 与文件 helper：cache 对象采用 pinned String/Int overloads、Unit/String? 返回类型及 get(key, onlyDisk)；CacheManager 普通字符串与 cacheFile 使用全局 namespace，ACache 文件值使用上游 13 位时间戳 TTL 前缀、严格过期边界及 50,000,000-byte 磁盘 LRU。downloadFile URL suffix 解析对齐 UrlUtil/CustomUrl（非法、空或超过 5 字符回退 ext）；readTxtFile/getTxtInFolder 对齐 EncodingDetect 文件采样；归档越界抛 SecurityException。新增相关回归源码，尚未编译/运行。libarchive 1.1.6 AAR native ABI/实际打包和归档边界行为仍待审查。

## 历史登记（1173）

1173 将归档解压改为流式 I/O：从 app-private 文件存储流式读取归档，并将 entry 数据直接流式写入目标文件；RAR/7z entry bytes/text 仍沿 AnalyzeUrl response-byte 路径。归档 reader 在首个匹配 entry 后停止，路径解析允许解压根目录本身但仍拒绝目录逃逸。新增 file-store streaming regression 源码，尚未编译/运行。1.1.6 AAR native ABI/实际打包、entry 名称编码、目录/符号链接、加密/损坏归档和异常传播仍待复核。

## 历史登记（1172）

1172 对齐 CacheManager/ACache app-global 语义：普通 cache 与 cacheFile 共用全局持久 key/TTL namespace；cache.putFile/getFile 使用全局 ACache namespace 和 50,000,000-byte 磁盘 LRU；putMemory/getFromMemory 使用全局 50 MiB LRU；source clear 不删除全局缓存。修正 remote jsLib cache lookup，使 get/put/remove 使用相同 namespace 与 URL-MD5 key。确认 ArchiveTemp 在生产 FileStore 初始化时按 cache root 一次性清理/重建，并新增生命周期回归。新增跨 source cache/TTL/memory 回归源码，尚未编译/运行。1.1.6 AAR native ABI 实际打包检查及归档格式/目录/符号链接差异仍待审查。

## 历史登记（1171）

1171 接入固定版本 libarchive 1.1.6，新增 ZIP/RAR/7z 解压入口与 RAR/7z entry bytes/text overloads，解压输出 ArchiveTemp/MD5(archive filename)，并对归档 entry 做 canonical path confinement。AnalyzeUrl type 已透传到 SourceHttpResponse，downloadFile 优先用显式 type、否则 URL suffix。新增 transport/runtime/path/ABI 回归源码，尚未编译/运行。1.1.6 AAR native ABI 实际打包检查、ArchiveTemp 进程启动清理与 CacheManager/ACache 全局缓存语义已在 1172 修订；1173 将归档解压改为流式 I/O。1.1.6 AAR native ABI 实际打包检查与归档边界行为复核仍待处理。

## 历史登记（1170）

1170 新增独立 app-private local file store，downloadFile 使用 MD5(URL) 相对路径，readFile/readTxtFile/deleteFile/getTxtInFolder 使用普通路径；移除 download/cache/ZIP entry 的 8 MiB 本地限制。尚未编译/运行。

## 历史登记（1169）

1169 将 downloadFile/cacheFile/网络 ZIP 读取切换到 AnalyzeUrl connect；按原始字节进行 CharsetDetector 编码识别；deleteFile 改为 Boolean。其 token 文件语义已由 1170 的 externalCache 文件路径实现替代。回归源码未运行。

## 历史登记（1168）

1168 增加 java.ajaxTestAll(urls, timeoutMillis)，逐个按序 GET 并通过 SourceHttpRequest.timeoutMillis 覆盖超时，测试请求不走 source rate limiter；新增 ABI 与 runtime 回归，尚未编译/运行。

## 历史登记（1167）

1167 增加 readFile、cacheFile TTL、charset-aware readTxtFile、ZIP entry bytes/text helpers，并保留下载原始 bytes；新增 ABI 与 runtime 回归源码，尚未编译/运行。8 MiB cap、RAR/7z 和完整归档解压仍待补齐。

## 历史登记（1166）

1166 增加 toNumChapter，按上游处理第…章、全角数字和中文数字；新增 ABI 与运行时回归源码，尚未编译/运行。

## 历史登记（1165）

1165 端口 SourceLock singleFlight/lock/tick，包含重入、超时、引用计数和 LRU 计数器；新增 ABI 与运行时回归源码，尚未编译/运行。

## 历史登记（1164）

1164 对齐 SharedJsScope 的 JSON-map 远端 jsLib 加载、按序执行、源私有缓存及 refreshJSLib 缓存删除/重新下载；新增确定性回归源码，尚未编译/运行。

## 历史登记（1163）

1163 增加 JsExtensions getSourceNavigationContext/getBatchContext 与 refreshExplore/refreshJSLib；refreshJSLib 只失效内存脚本作用域并保留持久数据，refreshExplore 因无本地缓存为空操作。新增 ABI 与回归源码，尚未编译/运行。

## 历史登记（1162）

1162 增加 BaseSource getTag/getSource、getHeaderMap、evalJS、evalLoginUiV2/evalLoginActionV2；getHeaderMap 在 active Rhino thread 解析动态 header、补默认 WebView UA 并按标志合并登录头。putConcurrent 已接入共享限流。新增 ABI 和 Rhino 回归，尚未编译/运行；refreshExplore/refreshJSLib 仍待补齐。

## 历史登记（1161）

1161 对齐 BaseSource login-info AES 存储、legacy loginUi 默认值与递归保护、Login UI v2 空 map、login() 生命周期及 source put/get 命名空间；新增 AES 固定向量和 Rhino 回归，尚未编译/运行。evalLoginUiV2/evalLoginActionV2、refreshExplore/refreshJSLib/putConcurrent 仍待补齐。

## 最新登记（1160）

1160 对齐 BaseSource login-info / variable helper ABI：nullable getLoginInfo、Boolean/raw putLoginInfo、MutableMap/StringJsonDeserializer getLoginInfoMap、void setVariable/putVariable；更新 ABI 与 Rhino 回归源码。legacy loginUi 默认初始化与 AES at-rest 仍待补齐。尚未编译/运行。

## 最新登记（1159）

java.connect 已复用完整 SourceHttpGateway / AnalyzeUrl 阶段，包括 URL 模板、URL-option JS、HTTP options、bodyJs 和来源限流；dynamic BaseSource header 保持当前 Rhino thread + jsLib-only scope。headerMapF bypass 语义及 raw response null/repeated header 行为有回归源码。未编译/运行。

## 历史登记（1158）

1157 已完成 connect(url) 的动态 BaseSource header 求值；1159 将其接入完整 SourceHttpGateway AnalyzeUrl 流程（URL 模板/options、bodyJs、headerMapF 合并语义和共享限流），不重入 source Mutex。1158 扩展安全 raw response/request 元数据和 errorBody 文本包装，并更新 ABI 冻结；errorBody-only body() null 语义与 raw 重复 header last-value 也已补测。当前 main 尚未获得修复后编译/运行证据。

Run #485（Actions ID `49370271165`）由 1156 测试提交 push 意外触发，241 项 App 单测中 2 项失败；两项测试预期已在 1157 更正。Run #486（Actions ID `49374669312`，HEAD `0d04c411`）在集成契约、Rhino pinned dependency、Room KSP/schema export 通过后，App Kotlin 编译因两个 connect-header 编译错误失败；错误已修正，随后又完成完整 AnalyzeUrl connect 接线与回归。Run #486 是提前中间检查，不是最终验证。两次 workflow 均额外包含 Room KSP/schema export 与 Android Room instrumentation，超出严格第一层范围；不取消、不重跑。用户本轮已明确授权第三阶段补齐后启动最终 CI；workflow 不修改。

## 最新登记（1155）

已拆分 direct `java.get/head/post` 与 `java.connect(url)` 请求回调；direct helpers 不自动合并 BaseSource headers，connect 使用独立 AnalyzeUrl 回调，显式 headerMapF override 保持独立。1157 已完成 connect 动态 header 的 active-Rhino-thread 求值与生产请求交接；该登记仅保留历史变更记录。回归源码尚未编译/运行，无修复后 CI 证据。

## 最新登记（1154）

普通 SourceHttpGateway 已将 BaseSource 动态 header 求值提前到 URL 脚本和 URL-option JS 之前，并新增执行顺序回归。1155/1157 后，Java helper 与 connect 请求来源拆分也已完成；全部相关回归仍未编译/运行，无 CI 证据。

## 最新登记（1153）

已部分修正 1147：移除默认动态 header 中错误的 `result/book/chapter` 注入；1156 后续完成 fresh ScriptBindings + jsLib-only 生命周期，1157 将同一规则用于 connect 动态 header。未编译/运行，无 CI 证据。

## 最新登记（1152）

BaseSource Login CookieStore removal 缺少宿主时，RhinoSourceLoginExtensions 默认回调 fail-closed，不再静默留下旧 Cookie；新增直接构造回归源码。未编译/运行。1144–1151 均无新 CI 证据；后续 1157 已完成 connect 动态 header，但 `java.ajax` URL-option js/bodyJs 仍受 PoC-3 门槛约束。

**验证边界：** 用户定义第一层仅含功能/契约测试、固定 Rhino 依赖检查、受限 Rhino host 测试和第三类 App 单测。现有 Stage 1 workflow 额外执行 Room KSP/schema export 与 Android Room instrumentation；不得将其当作严格第一层入口启动。不得改 workflow 来缩减范围。

> 只保留覆盖范围、重要验证证据、最新登记与当前状态；不维护逐条 CI 流水账。登记序号不等于 Actions 次数或通过数量。

## 覆盖范围与作用

第三类覆盖固定上游 Legado 核心运行时：官方模型与无损序列化、AnalyzeRule/AnalyzeUrl、CSS/XPath/JSONPath/Regex、变量/替换、Rhino/JS bridge/BaseSource、HTTP/URL/headers/Cookie/TLS/retry、搜索至正文执行链、WebView/Android 宿主、缓存/持久化及分阶段测试。

**作用：** 以 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 为唯一兼容基准，记录真实差异、回归源码与验证状态；区分引擎缺陷和书源站点/网络故障。

## 当前状态

- 第三类登记至 **1207**；以 `03-LEGADO-RUNTIME-INDEX.md` 顶部记录为准。
- 第一阶段正式验收已通过；Stage 1 #475（Actions ID `49231317445`，HEAD `6e76a035`）14 步全绿，仅证明该 HEAD，不覆盖其后第三阶段新增代码。该 workflow 还包含 Room KSP/schema export 与 Android Room instrumentation，不得误当作严格第一层专用入口。
- 第三阶段 1204 恢复固定上游 StrResponse 与真实 OkHttp Response/ResponseBody ABI；1205 修正合成 Response URL fallback 并补齐 setCallTime ABI；1206 修复 ACache 写入失败时提前触碰 LRU 的差异；1207 增加截断 RAR5 native 异常传播 instrumentation 回归。新增回归均未运行。
- 本轮静态复核 pinned CacheManager/ACache：deadline/onlyDisk、memory LRU sizeOf、ACache TTL 边界、get/remove access-time、put 后淘汰和同 key 替换计数均无新增差异；1206 是确认的失败写入路径差异，已修复。
- 归档代码已对照固定上游 ArchiveUtils/ArchivePathUtils/LibArchiveUtils；RAR5、7z copy、加密 entry 与 input-close suppressed-exception instrumentation fixtures 已添加，仍未在 Android ABI 上执行。
- libarchive v1.1.6 release metadata 与固定 tag CMake/Java loadLibrary 源码已核实；Badcat app minSdk 28 且未设 abiFilters。AAR 实际 `jni/<abi>/libarchive-jni.so` 清单及合并 APK ABI 仍未验证，不能由默认构建配置推断。
- 第三阶段新增代码与回归源码尚无修复后 Gradle/CI 证据；Run #485/#486 属于较早基线历史失败，不代表当前 HEAD 结果。
- `java.ajax` URL-option js/bodyJs 生产接线继续受 PoC-3 六项 gate 与单独授权约束。
- 本轮仅提交测试源码与文档，提交均使用 `[skip ci]`；查询确认测试提交与当前 HEAD 均未触发 workflow。没有启动/取消 CI、修改 workflow、构建 APK 或使用服务器；原版 APK 与原版数据保持只读。
- 第一层授权仅在第三阶段全部补齐后使用；现有 workflow 的额外 Room 检查边界不变。第二层八大类验收仍需单独授权。

## 最新登记（1144）

`putLoginHeader()` now invokes the source CookieStore replacement callback using exact `Cookie` then lowercase `cookie` precedence before persisting the login header; `removeLoginHeader()` clears the saved header and the source CookieStore key. Runtime wiring and regression source are committed, not yet executed. Stage 1 #475 passed on the preceding `6e76a035` baseline and does not validate this change. No APK or instrumentation result is claimed.

## 最新登记（1142）

Run #468’s five remaining failures were traced to test expectation/fixture errors: NativeObject multi-parameter shortcut output, outer XPath mode with a literal inner prefix, explicit Cookie retention plus shared in-memory CookieStore test isolation, a duplicated `@text` suffix, and an overlapping paginated URL fixture. Test-only corrections are recorded in the runtime index; no production behavior was changed. First-layer validation remains pending.

## 最新登记（1141）

The Gzip cancellation regression now runs its request coroutine on `Dispatchers.IO`; previously the test blocked the `runBlocking` event loop while waiting for the request latch, so it never exercised cancellation. Test harness only; validation pending.

## 最新登记（1140）

Correct the 0991 cross-host redirect claim: OkHttp 5.4.0 removes Authorization on a cross-host redirect but retains an explicitly supplied Cookie header. The earlier 0991 “Cookie retained” conclusion was correct; the later 1140 reversal was incorrect and is now corrected in the regression. The test clears the process-wide in-memory CookieStore to avoid cross-test leakage. Validation pending.

## 最新登记（1139）

`resolveSourceRule()` now checks the complete parsed SourceRule before static resolution, rejecting @put/@get, embedded JS and replacement suffixes instead of silently discarding dynamic metadata. The full context-aware AnalyzeRule path owns dynamic execution. Validation pending.

## 最新登记（1138）

BookInfo `init` is `AnalyzeRule.getElement`, not `getStringList`; preserve the native JSON object and serialize it as valid JSON for subsequent fields and @put. Validation pending.

## 最新登记（1137）

Pinned `AnalyzeRule.SourceRule.putMap` uses `HashMap<String, String>`. The parser previously returned `mapValues()` (insertion-ordered `LinkedHashMap`), changing sequential `@put` side effects. Convert to HashMap; this reopens and completes the behavior described by 0981. Also correct stale expectations for AnalyzeUrl null key/page, search page=1, Java URL query-only references, user-info preservation and Android Base64 padding. Run #461 showed 36/1153 failures; 1136's two regressions passed. Validation pending.

## 最新登记（1136）

Pinned `AnalyzeByXPath.getElements("")` returns null. Corrected the `getElement` SourceRule dispatcher and collection pipeline to preserve null and skip later selector/JS execution while still applying later `@put` preparation. Added focused regressions. Run #460 and Android debug #5967 failed before test execution on unrelated parent-existing test compile errors; 1136 tests remain unverified.

## 最新登记（1135）

Pinned normal text requests enter the limiter before request construction; type HTTP requests enter `getResponseAwait()`'s limiter regardless of `skipRateLimit`. AnalyzeUrl parameter-encoding errors happen during initialization and fail before the limiter. Gateway request-setup failures now follow the upstream admission rule; only matching type Base64 Data URIs bypass. Regressions cover invalid headers, type HTTP skip, non-matching and matching Data URIs, and unsupported charset. Source/test commits `12051636`, `17bd8daa`, `92631470`; no Gradle/tests/CI/APK run.

## 最新登记（1134）

Pinned `AnalyzeUrl.getStrResponseAwait(type != null)` delegates to `getByteArrayAwait()`; its HTTP path calls `getResponseAwait()`, which always acquires the source limiter. `skipRateLimit` does not bypass that nested call. Base64 data URIs return before `getResponseAwait()` and remain unthrottled. Current main restores this behavior; regression covers text default/skip, type HTTP default/skip, and data URI bypass. Source/test commits `5e5d5624` / `0ad1f908`; no Gradle/tests/CI/APK run.

## 最新登记（1133）

Pinned `AnalyzeUrl.key` and `page` default to null. Corrected the gateway, URL script/Rhino binding path, and TOC/chapter HTTP call sites so they do not substitute empty key, book name, or pagination counter. Added detail, TOC, chapter URL and Rhino null-binding regressions. Key commits `9e56cb80`, `9f9a631a`, `eeadc570`, `29e6fee9`, `62ab4389`, `ed9e26cd`, `f71edfb1`, `76d8c969`, `0caf715e`; no Gradle/tests/CI/APK run.

## 最新登记（1132）

Pinned `AnalyzeUrl.page` is nullable and defaults to null; `evalJS(jsStr, result = null)` preserves null page/result values. Corrected local URL script evaluation to pass nullable page, bind `{{...}}` result as null, and keep numeric page values typed in Rhino. Added gateway and Rhino regression sources. Key commits `e1d99967`, `5b5351cb`, `dad98125`, `f9e8ad63`, `03efba39`; no Gradle/tests/CI/APK run.

## 最新登记（1131）

The initial 1131 audit was incomplete: it stopped at `getStrResponseAwait()` and missed the nested HTTP byte path `getByteArrayAwait() → getResponseAwait()`, which always acquires the source limiter. The corrected behavior is recorded in 1134: type HTTP requests are limited even when `skipRateLimit=true`; Base64 data URIs return before `getResponseAwait()` and bypass the limiter.

## 最新登记（1130）

Reclassified the 1129 XPath null finding as a false positive after checking the complete pinned `AnalyzeByXPath.parse(Any)` path: non-element JXNode payloads are stringified and reparsed as JXDocument, so the proposed direct `JXNode.sel() == null` state is unreachable through this evaluator. Reverted the unnecessary production branch and corrected the regression to expect an empty scalar/list result for the stringified text payload. Revert/test commits `8ee3047` / `0ce038b`; no Gradle/tests/CI/APK run.

## 最新登记（1128）

Corrected the local AnalyzeUrl data-URI decoder to preserve Android Base64.DEFAULT padding positions with an explicit input-stream state machine. The previous filter-then-count approach could accept misplaced padding (for example `Y=Q=` / `=YQ=`). Added focused regressions for misplaced padding and terminal padding behavior. Source/test commits `517ddec` / `6c2946a`; no Gradle/tests/CI/APK run. Current-main first-layer validation remains pending.

## 最新登记（1127）

Corrected AnalyzeUrl Data URI matching against the actual upstream call path: `AnalyzeUrl.getByteArrayIfDataUri()` uses `dataUriRegex.find()`, not the separate `StringExtensions.isDataUrl().matches()` helper. Reverted the 1125 whole-input change and changed the LF regression to expect prefix capture. Source/test commits `1e2ead5` / `4dec659`, test-name clarification `93fb918`; no Gradle/tests/CI/APK run.

## 最新登记（1126）

Corrected the data URI regression fixture to contain a real runtime LF rather than a literal backslash+n. 1127 then corrected the assertion to follow AnalyzeUrl's `Regex.find()` call path. Test-only commit `d0fa685`; no Gradle/tests/CI/APK run.

## 登记（1125，错误改动已由 1127 撤销）

The `matches()` change incorrectly applied `StringExtensions.isDataUrl()` semantics to AnalyzeUrl's separate `getByteArrayIfDataUri()` path. 1127 restored the correct `Regex.find()` behavior.

## 最新登记（1124）

Corrected a missed Android `Base64.DEFAULT` padding edge: two `=` characters after a complete four-character tuple (for example `AAAA==`) are invalid upstream but were accepted locally. Tightened the remainder condition and added two regressions. Source/test commits `b30f14d` / `f34f8e0`; no Gradle/tests/CI/APK run. Current-main validation remains pending.

## 最新登记（1123）

Fixed the CSS SourceDocument collection entrypoint to use the pinned XML/HTML parser path and added a case-sensitive XML collection regression. Source/test only; no Gradle/tests/CI/APK run. Current-main validation remains pending.
## 最新登记（1122）

Static Phase 2 comparison found no new mismatch in AnalyzeByJSoup typed payload parsing or XML/HTML root construction; added exclusion EX-RULE-04. No Gradle/tests/CI/APK run. Current-main first-layer validation remains pending.
## 最新登记（1121）

Static Phase 2 comparison found no new mismatch in AnalyzeUrl query/form encoding or AnalyzeByRegex SourceRule extraction/replacement; added exclusion records EX-URL-04 and EX-REGEX-01. No Gradle/tests/CI/APK run. Current-main first-layer validation remains pending.
## 最新登记（1120）

Corrected the 1119 HTTPS CONNECT fixture response literal to emit actual CRLF bytes in `200 Connection Established`; no production change. No Gradle/tests/CI/APK run. Current-main validation remains pending.
## 最新登记（1119）

OkHttp calls proxyAuthenticator with a synthetic 407 (`Proxy-Authenticate: OkHttp-Preemptive`) before HTTPS CONNECT. The 1118 fixture still expected an unauthenticated first CONNECT followed by a second authenticated CONNECT; that contradicted preemptive proxy authentication. The test now asserts Basic credentials on the first CONNECT and returns 200 before the deliberately closed fixture fails TLS. Test fixture only; no Gradle/tests/CI/APK run. Current-main validation remains pending.
## 最新登记（1118）

1118's persistent-connection fixture was still based on reactive two-step authentication and is superseded by 1119. Proxy remains unverified; no current-main test or CI run has occurred.

## 最新登记（1117）

Run #459 XPath scalar failures were partly invalid test assumptions: pinned JsoupXpath 2.5.3 does not register `boolean()` or `string()`. The three native scalar assertions now use supported XPath expressions (`1=1` and `'Alpha'`) that preserve Boolean/String result types. No production change and no test/CI run. The fourth old XPath failure came from repeating `@xpath:` on the second `||` branch; current main already corrects this to a raw XPath branch. All four historical XPath failures are explained as test-contract mismatches; current-main validation is pending. HTTP proxy CONNECT remains open.

## 最新登记（1116）

Gzip cancellation repair: the active OkHttp `Response` is now retained during body consumption and explicitly closed by the coroutine cancellation handler in addition to `Call.cancel()`. The existing decompression-cancellation regression remains the focused check. No Gradle/tests/CI run has verified this source change; Stage 1 remains incomplete. Proxy CONNECT remains open; the four historical XPath test failures are explained as test-contract mismatches, but current-main validation is pending.

## 最新登记（1115）

Run #459 (Actions ID `49134636492`) ran against older source HEAD `409481a2c14f3b67c0e888236f74a56bf6f2a5a4` and failed 58 of 1145 integration-contract tests. Follow-up pinned-upstream triage corrected CSS malformed-selector handling, explicit CSS marker dispatch, BookInfo JSON init scalar extraction, and several test expectations whose old assertions contradicted upstream behavior. Four XPath native-collection failures have been traced to invalid test expressions (unsupported `boolean()` / `string()` and repeated `@xpath:` mode prefix); current main corrects the test inputs. Authenticated HTTP proxy CONNECT and gzip cancellation failures remain open. No Stage 1 run has validated current main; no Gradle/CI/APK run or workflow change was performed in 1115.

## 最新登记（1114）

Stage 1 compile blockers repaired on source: CSS `runCatching` now returns `EngineResult.Success(emptyList())` on the empty-result path; duplicate `scalarString(JsonElement)` removed, retaining pinned Gson StringJsonDeserializer coercion. Boolean primitive regression added. No Gradle/tests/CI/APK run; prior Runs #457/#458 failed on the parent HEAD before later workflow steps.

## 最新登记（1113）

Current-main static review of redirect Cookie persistence, authenticated HTTP proxy CONNECT and gzip decompression cancellation found no new production mismatch. The corresponding focused regression methods are present, but none has been run on current HEAD. The stale statement that SSL redirects are disabled was corrected: current main enables `followSslRedirects` by default and toggles it with `followRedirects`, matching pinned upstream. No Gradle/tests/CI/APK run.

## 最新登记（1112）

AnalyzeUrl direct UrlOption Any fields now validate Gson LONG_OR_DOUBLE finite-number semantics. Non-finite values in direct headers/body/webView/timeout/followRedirects invalidate the whole options object, including invalid earlier duplicate values; JSON-string headers retain the separate MapDeserializerDoubleAsIntFix behavior. Focused regression source added; no Gradle/tests/CI/APK run.

## 最新登记（1111）

AnalyzeUrl nullable Long options now mirror Gson JsonReader.nextLong(): parse Long first, then fall back to Double-to-Long with equality check. This preserves upstream boundary coercions while rejecting non-integral fractions and invalidating the whole UrlOption object. Focused regression source added; no Gradle/tests/CI/APK run.

## 最新登记（1110）

AnalyzeByJSoup ElementsSingle index parsing now follows pinned ASCII-only whitespace scanning, rejects non-upstream plus-sign/Unicode-whitespace index forms, preserves integer-overflow exceptions, handles spaces before bracket exclusion markers, and preserves raw SourceRule whitespace until the ElementsSingle stage. Focused regression source added; no Gradle/tests/CI/APK run.

## 最新登记（1109）

AnalyzeUrl UrlOption now follows pinned Gson 2.14 typed-field behavior: nullable retry uses boxed Integer/JsonReader.nextInt semantics (numeric strings and exact integral forms accepted; fractions/out-of-range invalidate the whole options object). String fields preserve StringJsonDeserializer coercion (primitive asString; object/array compact JSON; null remains null). Streaming replay preserves invalid earlier retry/Long duplicate-field failures and dnsIp/resolveIp last-occurrence semantics. Focused regression source added; no Gradle/tests/CI/APK run.

## 最新登记（1108）

WebUrlResolver now matches NetworkUtils.getAbsoluteURL for non-HTTP schemes: only HTTP(S) absolute URLs and Base64 data URLs return early; file/other schemes pass through URL(base, relativePath), including file:/// → file:/ canonicalization. Updated regression source; no Gradle/tests/CI/APK run.

## 最新登记（1107）

SourceRule href/src suffixes now return raw attributes for default and explicit @CSS: execution; ordinary CSS API URL resolution remains unchanged. TOC chapter URL credentials are preserved and stale credential-free error wording removed. Added a binary type-response redirect regression to lock original AnalyzeUrl URL metadata. No Gradle/tests/CI/APK run.

## 最新登记（1106）

SourceRequestFactory 对普通 prepared URL 使用已校验 HttpUrl 的规范化结果；legacy %uXXXX URL 保留原文至 Request.Builder。修正大写 scheme/额外 authority slash 回归；TOC credential-bearing next URL 按固定上游 NetworkUtils.getAbsoluteURL 保留 user-info，更新过时测试预期和错误提示。未运行 Gradle/测试/CI。

## 最新登记（1105）

CSS 默认 SourceRule 根节点最终提取/空中间 selector 语义、BaseSource source-header JSON strictness 与 AnalyzeUrl type 二进制响应合成元数据已按固定上游修正并补充回归源码。未运行 Gradle/测试/CI；不代表验证通过。DNS IPv4-mapped IPv6 暂缓。Run #456 45 项失败来自落后当前 main 330 个提交的旧 HEAD，不能当作当前 HEAD 失败结论；历史代理、重定向、取消用例仍待第一层当前 HEAD 验证。

## 最新登记（1104）

- **1104（AnalyzeUrl dnsIp/resolveIp 重复字段顺序）：** 本地 JsonObject 折叠重复键，无法复现上游 Gson @SerializedName alternate 的流式最后出现语义。现保留 STRICT → LEGACY_STRICT 校验，并用 JsonReader 读取顶层别名最后出现值；新增交错重复、反向交错、末尾 null 与嵌套字段隔离回归源码。未运行 Gradle/测试/CI。

## 最新登记（1103）

- **1103（WebJS JSON 解码上游 Gson 语义）：** 对齐 getElements 的 LEGACY_STRICT 与 null-entry 整体失败、getElement Map 数值 adapter/LinkedTreeMap identity、getStringList StringJsonDeserializer；新增回归源码，未运行测试/CI。

## 最新登记（1102）

- **1102（AnalyzeUrl headers JSON-string strictness）：** 字符串形式 headers 改用上游默认 GSON（LEGACY_STRICT）解析，保留 MapDeserializerDoubleAsIntFix 等价数值转换；新增有效 map 与 fully-lenient-only 语法拒绝回归源码。未运行 Gradle/测试/CI。

## 最新登记（1101）

- **1101（纠正 AnalyzeRule / AnalyzeUrl 变量 owner 混淆）：** 修正 AnalyzeRule.get()/put() 的 owner 顺序及 1098 历史错误；明确 AnalyzeUrl.extraParams 不属于 AnalyzeRule。只修正契约 KDoc 与文档，未实现 Android host，未运行测试/CI。

## 最新登记（1100）

- **1100（纠正 1097 的 LEGACY_STRICT 回归预期）：** Gson 2.14 LEGACY_STRICT 不等同 fully LENIENT，单引号与未加引号 key 被拒绝；将 1097 回归改为 STRICT 失败后 LEGACY_STRICT 接受大写 TRUE，并增加拒绝 fully-lenient-only 语法测试。生产实现不变，未运行测试/CI。

## 最新登记（1099）

- **1099（AnalyzeUrl URL-option Gson strictness）：** 固定上游先用 GSONStrict 解析 UrlOption，失败后用默认 GSON（LEGACY_STRICT）重试；本地 JsonParser.parseString() 是 LENIENT，额外接受注释、未加引号 key、单引号等上游拒绝的语法。现改为 STRICT → LEGACY_STRICT 两阶段 Gson，移除单引号预处理；新增 fallback 与拒绝非上游语法回归源码。未运行测试/CI。

## 最新登记（1098）

- **1098（旧变量 owner 契约记录，已由 1101 纠正）：** 原记录把 AnalyzeUrl.extraParams 错套到 AnalyzeRule.get()，并遗漏 book/source owner；以 1101 的固定上游复核结果为准。

## 最新登记（1097）

- **1097（SourceRule @put 非规范 JSON 回退）：** 固定上游先用 GSONStrict 解析 Map<String, String>，失败后用默认 GSON（LEGACY_STRICT）重试；该模式不等同 fully LENIENT，单引号与未加引号 key 会被拒绝。生产实现为 strict + LEGACY_STRICT 两阶段解析及 StringJsonDeserializer 等价转换；1097 回归预期已由 1100 纠正。提交 2a210b07d8a6cb1e4cde47670550c3652237aae1；未运行 Gradle/测试/CI。

## 最新登记（1096）

- **1096（NativeObject JSONPath 空规则返回值）：** 固定上游 `getString("")` 返回 null、`getStringList("")` 返回空列表，均不执行 reader；本地 NativeObject JSON mode 现按 STRING / STRING_LIST 返回相应空值并跳过 callback。新增 scalar/list 空规则回归源码；未运行 Gradle/测试/CI。
- **1095（NativeObject JSONPath getString / getStringList 分离契约）：** 固定上游 AnalyzeByJSonPath.getString() 与 getStringList() 使用不同入口：scalar 仅组合 &&/||，List 结果换行连接，其他值（含 null）调用 toString()；list 组合 &&/||/%%，List 元素逐项字符串化，标量（含 null）成为单元素列表；两者读取异常分别回退空文本/空列表。当前 NativeObjectPayload 增加分离的 typed host callbacks；旧 raw callback 仅保留单一路径转换，遇到组合/内嵌规则且无 typed callback 时 fail-closed，避免伪装成完整上游行为。scalar/list 分别调用对应 callback，replacement 仍由既有 SourceRule 层执行。修正 JSONPath null/List/标量及异常回归预期，新增 typed callback 分流与错误回退测试。JS、属性访问、LinkedTreeMap 与 collection raw/final pipeline 未改。尚无 Android 生产 Rhino host 调用点接入这两个 typed callbacks；新增测试源码未执行。未运行 Gradle/测试/CI，未构建 APK；所有提交带 [skip ci]。

## 最新登记（1094）

- **1094（AnalyzeUrl useWebView 调用参数语义）：** 固定上游 getStrResponseAwait() 以 this.useWebView && useWebView 决定普通文本请求是否进入 WebView；调用参数 false 时，即使 URL-option webView=true 也应走普通 HTTP。resolved request factory 与普通 gateway 现增加末尾默认 true 的 useWebView 参数并透传；默认仍 fail-closed，type != null 二进制旁路不变，普通 HTTP 继续执行 bodyJs 而不执行 webJs；嵌套 java.ajax 保持默认 true。新增 GET/POST、body/headers 与 bodyJs 回归源码。未运行 Gradle/测试/CI。
- **1092（CSS SourceRule 单层组合分派与 mode-specific analyzer 直达）：** 固定上游 `AnalyzeByJSoup.getStringList()` / `getElements()` 仅调用一次 `RuleAnalyzer.splitRule("&&", "||", "%%")`；各 CSS 分支内部的混合操作符必须保留给 CSS selector 解析，不能递归当成新组合规则。此前本地底层 CSS evaluator 已改为单层 split，但 SourceRule dispatcher 仍先递归 `evaluateCombined()` 再调用 CSS evaluator，形成二次拆分，真实 scalar、URL-list、collection 和配置 selector 路径仍有差异。现将完整表达式直接交给对应 analyzer：CSS 由 `CssRuleEvaluator` 单层拆分；XPath / JSONPath 由各自 evaluator 按上游递归；Regex 保留独立 `&&` stage 运行；generic dispatcher 与 `SelectorLegadoRuleRuntime` 同样按外层 mode 直达，避免 double-split。保留 CSS/XPath selector Failure 立即传播、JSONPath 普通 path-read error 转空结果后 fallback 的既有边界。新增 tokenizer、CSS scalar/collection、SourceRule static/context、generic dispatcher、configured CSS runtime 回归源码。生产提交 `d131ddfa27bf523c45faadfe43f7e6654d4f57b1`、`ccad7e7969d231f5cd256da6760a74e7f980ac66`、`6aa5ce0b690f4b5a2dca57840ffe7b50b8bd41bc`、`16c9a3949de237e694fe81d255b69650ee521a7f`、`0a959543c5ee78c8e9cf725549d4c20ef6b4961a`、`dfae66240e5dfe70bbaf4aa4432c72c0c68d5b7e`、`c949081d6d5ad2c214cad24d2f6df33a3a85d5fd`、`f5fc999bdc2bbff9213725e0d9c11a53ac4ad78d`；测试提交 `77fcb80e2e2a71c25370abbe9f3ff5cc8e72ef51`、`fa7029645aa73e097b7f99438f2954626a03a180`、`1bdd8be707fe8053ffb0130ac90b9ee3dab3be88`、`a5a0c32b19cd0d9a8158b9e422f10e75150bde2d`、`2dae5e2caea4f2eb262c1c6354e9fbf8b61697cd`、`542ebe7233957379556ee035d970b1ae4fde7dd9`。未运行 Gradle/测试/CI。

- **1085（CSS RuleAnalyzer 链式拆分与 raw branch 空白）：** 对齐 `RuleAnalyzer.splitRule("@")` 的 selector-specific balancing 与原始分支空白保留；CSS default mode 仅执行 leading trim，suffix 空白保留；显式 `@CSS:` scalar 使用 `lastIndexOf('@')`。生产 `8bef02284ba26bf4776b3361605861d874abfd0b`、`5cbb04fb8692cd07408a03b193d5cff6819d201b`、`84ab8986809d`、`c6c8e58f2a98`、`42efffcb82e4`、`403640bda346`、`f1d53a6f982c`、`23080414b771`。未运行测试/CI。
- **1086（撤销非上游 root-attribute shortcut）：** `RuleAnalyzer.trim()` 会移除普通规则开头的 `@` 与 ASCII 空白；`@href` 因而成为 selector `href`，不是 root 属性提取。现移除 `CssRuleEvaluator` / dispatcher 的 root-attribute shortcut，保留 `li@data-volume` 这类元素属性读取；CSS 与 dispatcher tests 改为断言 `@href` 选择 `<href>` 并读取其属性。生产 `b2b0eb40455ab79fbc623f1bf2e8ea47c8c219e7`；测试 `208a69be1bb8e5f05162b6900fd8e68353aac192`、`ab54008998a97a4d04867ae213d8f8e6e86dbabf`。未运行测试/CI。
- **1088（AnalyzeUrl UrlOption WebView delay metadata）：** `UrlOption.webViewDelayTime` 是 `Long?`，读取时取 `max(0, value ?: 0)`；resolver 现将其保存在 `LegadoResolvedUrl.webViewDelayTimeMillis`，包括数字字符串与负值钳制。只保留元数据，实际 WebView 延时执行仍在第三阶段。新增 resolver regression 源码，未运行 Gradle/测试/CI。
- **1089（AnalyzeUrl baseUrl 与 login-header 决策时序纠正）：** 上游构造器 `init` 在 `initUrl()` 前以原始 `mUrl` 与 source baseUrl 决定登录头；`analyzeUrl()` 解析初始 `urlNoOption` 后更新运行时 baseUrl；URL-option JS 只改写 url，不再改变 baseUrl。现 resolver 将运行时 baseUrl 与 constructor-time loginHeaderBaseUrl 分离，gateway 不再在 URL-option JS 后重写两者。新增 relative/protocol-relative 登录头、跨域 URL-option JS 后 bodyJs baseUrl 与非 HTTP baseUrl fallback 回归源码。生产 `ee10be443292e863d8a71d29fb436adfae37f627`、`cd9861d3c21077103e2ac68ed0ecc98f8d050def`；测试 `42d32a67388abf7e5be384177b3c66f79eedad85`、`2d9c53fdcde34649e6627691e83b383192af3a19`、`be5d360d396ec308b8416f86d31b59b3b54b7e86`。未运行测试/CI。
- **1090（CSS default SourceRule leading-@ special mode）：** 普通规则开头 `@` 由 `RuleAnalyzer.trim()` 去除后，`getResultLast()` 仍按最后 token 精确识别 `text` / `textNodes` / `ownText` / `html` / `all`；本地无 suffix 分支现通过 `parseValueMode()` 匹配这些特殊值模式，普通 token 仍作为属性名。新增 `@text` / `@all` regression 源码。生产 `e5be9c12293e0142c8e5341606753ae6ed302323`；测试 `dcb3271ee835991d44e084bdf4f7bc8d97f7d4a2`。未运行测试/CI。
- **1091（CSS getResultLast 模式大小写与 raw branch 尾空白）：** `getResultLast()` 特殊 token 大小写敏感，本地解析改为 exact compare；SourceRule default CSS 分支不再整体 trim，保留 RuleAnalyzer leading-only trim 后的尾空白。新增 XML case-sensitive attribute 与 `@text || @missing` 回退回归源码。生产 `5afd099e965f6436fe888f920eec01b648759a15`、`c405b9cd1453099447affab8044c70c8824c1032`；测试 `4c2495158feda937047d877f6f3ec025b00a72fe`、`9d007fefdbe3ad6fa2de35c23bff51ff5636fda2`。未运行测试/CI。

## 登记（1084）

- **1084（Dispatcher 显式 `@CSS:` 空规则的数据回退）：** 固定上游 `AnalyzeRule.SourceRule` 对 `@CSS:` 保留 Default mode，并由 `AnalyzeByJSoup.SourceRule` 将空 `elementsRule` 解释为当前 Element 的 `data()`；因此 `getStringList("@CSS:")` 返回元素数据。此前 dispatcher 在 `splitOuterExplicitCss()` 后遇到空表达式直接返回空列表，绕过了已对齐的 `CssRuleEvaluator` 数据回退。现将该分支交给 `CssRuleEvaluator.evaluateFromPayload()`，保留原生 Element data 语义；新增 dispatcher 级 script data 回归。生产提交 `c45163a552297c7e836edb509e4de21c1986d9c5`；测试提交 `e45a4e19432fa05d11c8e08b3a12d68167a505aa`。未运行 Gradle/测试/CI。
- **1083（JSONPath SourceRule 空 getStringList 结果）：** 固定上游 `AnalyzeByJSonPath.getStringList("")` 在构造 RuleAnalyzer 前直接返回空列表。本地 `evaluateSourceRuleFromPayload()` 走 `evaluateInternal(..., allowRulePrefix=false)`，此前把空规则错误映射为 `UNSUPPORTED_RULE` Failure；现仅 SourceRule 路径映射为空列表，通用 selector API 的 blank-rule Failure 保留。新增 SourceRule 空规则回归。生产提交 `932ede8a2f4da6d4f8bea4c5a6b41af3eddb1ed6`；测试提交 `c552e6e015e7fc8db26866f4d947aed977bad0e4`。未运行 Gradle/测试/CI。
- **1082（CSS SourceRule 空 elementsRule 的元素数据回退）：** 固定上游 `AnalyzeByJSoup.getStringList()` 对非空 `ruleStr` 先解析 `SourceRule`；若 `elementsRule` 为空（如 `@CSS:`），返回当前 Element 的 `data()`；只有整个 `ruleStr` 为空才返回空列表。本地 `CssRuleEvaluator.evaluateFromPayload()` 此前把两种情况都当成空集合/错误。现按 `sourceRuleSemantics` 区分：空输入返回空列表，非空 SourceRule 但空 elementsRule 返回 `root.data()`。新增 `@CSS:`、`@@` 与空输入回归。生产提交 `cdcd3e50486b6fedb99df9c63a42addc93605a0a`；测试提交 `4af9527ef88a722f8ad359c78e9f8ace58e025dd`。未运行 Gradle/测试/CI。

- **1081（JSONPath getStringList / getList 内嵌规则语义回归）：** 固定上游 `AnalyzeByJSonPath.getStringList()` 在单一路径时先执行 `innerRule("{$.")`；若有成功替换，直接将替换后的规则文本作为单个字符串项返回，不再二次读取该路径。`getList()` 则直接 `ctx.read<List<Any>>(rule)`，不做 innerRule 插值，读取异常按上游返回空集合。当前 main 的 `evaluateSourceRuleFromPayload()` 与 `evaluateSourceRuleValuesFromPayload()` 已分别实现这两种语义，无需生产代码修改；新增回归锁定两者差异，防止未来把 getStringList 的插值误套到 getList。测试提交 `bed9ad43fd4eff042440bb77ae89a868c4cf1db0`。未运行 Gradle/测试/CI。
- **1080（通用 collection dispatcher `||` 错误传播）：** 固定上游 CSS/XPath collection selector 在已执行分支发生解析异常时直接传播；只有正常空结果才继续 `||`。此前 `LegadoRuleExpressionDispatcher.evaluateCollectionBranches()` 使用 `evaluateNestedResult` 默认设置，可能吞掉 CSS/XPath Failure 并继续 fallback。现启用 `failOnOrBranchError=true`；selector-first Regex fallback 仍保留在单分支 callback 内，只有 callback 最终 Failure 才中断。新增 CSS invalid-first-branch 回归。生产提交 `82a2bb0f072f35eb3ef8c14df45ba73ffce2608c`；测试提交 `aa38751fa0f288174cf66214ebfb6707f087cd87`。未运行 Gradle/测试/CI。
- **1079（SelectorLegadoRuleRuntime CSS/XPath fallback 错误传播）：** 固定上游 `AnalyzeByJSoup` / `AnalyzeByXPath` 对已执行 selector branch 的 parse exception 不做 fallback catch；`||` 只在前一 branch 正常返回空结果时继续。configured selector path 启用 `failOnOrBranchError=true`；JSONPath path-read errors 仍由 adapter 转为 `Success(emptyList())`，空结果 fallback 保留。生产提交 `6421267136f0e0465d90edade4c54473c386ff5b`；测试提交 `1e6bea32b82f6ff4a499a994b21c9b033ee0e418`。未运行测试/CI。

- **1078（CSS scalar `||` 解析失败立即中断）：** 固定上游 AnalyzeByJSoup 的 CSS selector exception 不会被 fallback 吞掉；失败分支抛错后不会执行后续 `||` 分支。本地 Task 1075 虽最终返回首个 Failure，却先把失败转成空列表交给 `evaluateNested()`，因此仍会继续运行后续分支。现将 scalar CSS 路径改用 `evaluateNestedResult(failOnOrBranchError = true)`，让已执行分支失败立即传播并停止后续分支；collection CSS 路径此前已使用该 fail-fast 入口，无需重复修改。新增组合 evaluator 回归，记录分支访问序列只包含失败的首分支。生产提交 `05f9d0b709245e8534b7e320947b440a96782a39`；测试提交 `8795593670fd0c999789fd0003f4935ceaaa7531`。未运行 Gradle/测试/CI。

- **1077（Dispatcher 跨 SourceRule 分支错误传播）：** 固定上游 AnalyzeRule 的 CSS/XPath selector exception 在已执行的 OR 分支中直接传播；JSONPath path-read error 由其 reader adapter 转为空结果后仍可 fallback。dispatcher combined paths 改为 fail-fast，并补 XPath scalar 有序分隔符处理。生产 `64dfb9e8`、`bb67d3f4`；测试 `20fa3fa7`、`1a3d8442`。未运行测试/CI。 固定上游 AnalyzeByJSoup 的 CSS selector exception 不会被 fallback 吞掉；失败分支抛错后不会执行后续 `||` 分支。本地 Task 1075 虽最终返回首个 Failure，却先把失败转成空列表交给 `evaluateNested()`，因此仍会继续运行后续分支。现将 scalar CSS 路径改用 `evaluateNestedResult(failOnOrBranchError = true)`，让已执行分支失败立即传播并停止后续分支；collection CSS 路径此前已使用该 fail-fast 入口，无需重复修改。新增组合 evaluator 回归，记录分支访问序列只包含失败的首分支。生产提交 `05f9d0b709245e8534b7e320947b440a96782a39`；测试提交 `8795593670fd0c999789fd0003f4935ceaaa7531`。未运行 Gradle/测试/CI。


- **1072（RuleAnalyzer 最早组合符与 OR 延迟分支验证）：** 上游先找最早的 && / || / %%，然后按该操作符切分；后续 || 分支在前序分支已有结果时不会执行。本地多操作符候选扫描此前会分别完整扫描所有分隔符，导致后续未执行分支里的未闭合 selector 抢先报错。现新增带允许分隔符集合的 splitByFirstTopLevelOperator：非 Regex 路径先确定最早操作符，再仅对其之前的 selector 组做上游平衡验证；JSONPath scalar nested getString 和独立合同 adapter 改用此入口。新增 tokenizer、scalar/list evaluator、adapter 回归。生产提交 7e8fba6afcdceb88dd0c11c9aa7ce27b625beb4f、157457e98f6c66f8fdd764711f2c11c47e3d79a8、455317dfa918f53056fb80f5c0f4cf7fb00119d2；测试提交 8d489915e6c7e03818ddd8f01557099368de9082、a2d66c88fbfffe00794c54a9de7a221d53034e2b、a6f559889ed5ed8cc44d22bc28dbdf8d000b3cc8。未运行测试/CI。

## 前一项登记（1071）

- **1071（SourceRule capture mode 按 literal segment 推断）：** 固定上游 `SourceRule.splitRegex()` 对每个非 JS/@get literal segment 单独扫描 `$\d{1,2}`，且只扫描该 segment 第一个 `##` 之前；动态 `{{...}}` / `@get:{...}` token 本身不会因内部 `$1` 改变 mode。此前本地仅扫描整条原始 rule 第一个 `##` 前的文本，会漏掉更早的 `##` / JS token 之后、后续 literal segment 中的 capture group。现按 parsed literal parts 检查，保留 `$0` 的 mode 推断和参数形状，排除动态 token 内的 `$1`。新增两项回归源码覆盖 suffix 后的 literal capture 与 JS token 内 capture 不应触发 Regex。生产提交 `726364bfbabaf876ed45738094a4a4419e9b58b9`；测试提交 `4319a63597b62d15ec8ccdaea97573cd0088efd8`；fixture 修正 `cffbb23ab399369a93d450322e5c24d80a4b4c2f`。未运行测试/CI。

## 登记（1070）

- **1070（RuleAnalyzer selector-specific + lazy balancing）：** 继续对照 `RuleAnalyzer.splitRule()` 与 `chompCodeBalanced/chompRuleBalanced`：上游只在发现分隔符后、且 selector `[` / `(` 位于该分隔符之前时才平衡该组；没有后续分隔符的残缺 selector 会原样交给选择器引擎。上游平衡也不是通用跨类型栈：普通模式只计当前 selector 的开/闭字符；codeMode 另计方括号深度，并只在方括号深度为零时计当前 selector 的括号。本地现采用 selector-specific balance helper，并先比较 separator 与 selector 的位置，避免提前拒绝尾部残缺规则。测试源码覆盖无分隔符的未闭合组、分隔符前/后的未闭合组，以及 codeMode 与普通模式对交叉括号的不同处理。生产提交 `c19e519b`、lazy 修正 `ddb10bb2`；测试提交 `3a062f32`。未运行测试/CI。

## 登记（1069）

- **1069（RuleAnalyzer 顶层分隔符扫描）：** 顶层 `consumeToAny()` / `findToAny()` 不识别反斜杠转义；`splitRule()` 只对 `[` / `(` selector group 执行平衡跳过，不保护普通 `{...}`。本地 tokenizer 此前在顶层跳过转义字符、codeMode 额外保护花括号。现限定反斜杠跳过到 selector group 内，并移除花括号对顶层 operator 的屏蔽。生产提交 `1e7b6ffec90db3e873c62882765eeeda62836087`；测试 `a7bdea552ea934b888c0bf78a4481b3deaf466bc`；注释修正 `6259b84085b4cd85ac561c13e480943dd8c3d8f5`。未运行测试/CI。
- **1068（JSONPath 未解析内嵌规则游标推进）：** 上游 `innerRule()` 在平衡 token 的回调为空时，仍从闭合位置再跳过 `inner.length`；本地此前只跳到 `close + 1`，可能重扫 token 内部 marker。现空结果分支使用 `cursor = close + 1 + marker.length`，成功替换路径不变。生产提交 `67570b30`；测试 `b72928cf`。未运行测试/CI。
- **1067（JSONPath 内嵌规则未闭合恢复）：** 固定上游 `RuleAnalyzer.innerRule("{$.")` 遇未闭合规则时跳过当前 marker 后继续扫描。本地 `JsonPathRuleEvaluator.interpolateEmbeddedRules()` 此前 `close < 0` 直接结束；现改为 `cursor = open + marker.length` 后继续。生产提交 `12f43be3`；测试 `ac834760`。未运行测试/CI。

## 登记（1068）

- **1068（JSONPath 未解析的平衡内嵌规则游标推进）：** 进一步核对上游 `RuleAnalyzer.innerRule()`：即使当前 `{$.` 规则平衡成功但回调结果为空，上游仍会在闭合位置之后再跳过一个 `inner.length`；本地此前只移动到 `close + 1`，可能再次扫描当前 token 内部的嵌套 marker。现仅在解析为空时将 `cursor` 设为 `close + 1 + marker.length`；成功替换仍从 `close + 1` 继续，`startX` 和输出拼接不变。新增嵌套未解析 token 后继续解析下一有效 marker 回归。生产提交 `67570b30`；测试提交 `b72928cf`。未运行测试/CI。

## 登记（1067）

- **1067（JSONPath 内嵌规则未闭合恢复）：** 上游 `RuleAnalyzer.innerRule("{$.")` 在当前 marker 不平衡时跳过 marker 并继续扫描。本地生产 `JsonPathRuleEvaluator.interpolateEmbeddedRules()` 原先直接 `break`；现仅推进 `cursor` 到 marker 后继续，已成功替换的前缀/`startX`/尾部拼接不变。新增三组回归源码覆盖未闭合 marker 后恢复一个或多个有效 marker，以及此前已有成功替换的情形。生产提交 `12f43be3`；测试提交 `ac834760`。未运行 Gradle/测试/CI；第二阶段差异审计未完成，第一层授权暂不使用。

## 最新登记（1066）

- **1066（JSONPath 内嵌规则平衡扫描）：** 固定上游 `RuleAnalyzer.chompCodeBalanced('{', '}')` 同时追踪 `[]` 与外层 `{}` 深度；方括号内不计花括号，引号内忽略分隔符，反斜杠在引号内外都跳过下一字符。本地扫描器此前缺少方括号深度，且只在引号内跳过转义。现按上游顺序修正并新增 regex 转义 `]`、引号内 `}`、相邻内嵌规则回归源码。生产提交 `e6799a69`；测试提交 `c16b6344`、fixture 修正 `8d6ec4f2`。未运行 Gradle/测试/CI，不代表验证通过。

## 上一项登记（1065）

- **1065（CSS record-root Element 类型修复）：** 第一层 Run #452 在 CssRuleEvaluator.kt 报 `Element.body()` 不存在，导致 `:integration-contract:compileKotlin` 失败。该路径的 root 静态类型为 Jsoup `Element`，但此前错误调用 `Document.body()`；现仅当 payload 实际是 `Document` 时取 body 的首个 record child，否则直接使用当前 Element，保持 native Element payload 语义。新增 CSS root-attribute 回归覆盖文本 fragment 与原生 Element。生产提交 `532caa57`；测试提交 `c7097378`。Run #452（Actions ID `49056642912`）失败，测试未执行；本修复尚未验证。

- **1064（RuleAnalyzer 顶层引号与组合分隔符范围）：** 固定上游 `RuleAnalyzer` 仅在平衡 `[]` / `()`（JSONPath code mode 还包括内嵌代码块）时追踪引号；顶层引号不会屏蔽 `&&/||/%%`。本地 tokenizer 此前全局保护顶层引号，现按上游限定 quote scope，新增顶层 `'left && right'` 分隔回归源码。生产提交 `90b10da8`；测试提交 `1dc47d6a`。未运行测试。
- **1063（AnalyzeUrl 内嵌模板分隔、evalJS 参数与本地上限）：** 固定上游 `RuleAnalyzer.innerRule("{{", "}}")` 使用下一个 `}}`，不解析 JavaScript 字符串/正则/注释中的括号；`AnalyzeUrl.replaceKeyPageJs()` 调用 `evalJS(it)`，不传当前 URL 作为 `result`。本地此前使用 JavaScript-aware end scanner 并向 `{{...}}` 注入当前 URL，还额外限制模板/表达式/表达式数/输出大小。现仅 AnalyzeUrl mode 改为 first-`}}`、调用 evaluator 无 result 参数，并跳过 16 KiB/256 KiB/64 KiB/512 项/512 KiB 本地模板限制；Parser-owned 模板仍保留既有限制。生产提交 `770a09c9`、`b40f2254`；测试提交 `3516cf9d`、`cb198e35`。未运行测试；Android Rhino adapter 的 result-null 绑定仍属于第三阶段宿主 ABI，不冒充已完成。
- **1062（AnalyzeUrl page token ASCII trim）：** 固定上游对选中的页码片段使用 `trim { it <= ' ' }`，不会删除 NBSP 等 Unicode 空白。本地此前使用 Kotlin `trim()`，会额外剥除 Unicode whitespace。现改为 ASCII `<= ' '` 清理，新增 NBSP 页码回归源码。生产提交 `35be0c2f`；测试提交 `1a5161bf`。未运行测试。
- **1061（RuleAnalyzer 表达式长度）：** 固定上游 `RuleAnalyzer.splitRule()` 不限制表达式长度；本地共享 `RuleExpressionTokenizer` 曾拒绝超过 16 KiB 的规则，在组合选择器进入 CSS/XPath/JSONPath 前就截断上游可执行范围。现移除该人为长度上限，新增 16 KiB 以上组合表达式回归源码。生产提交 `618fd054`；测试提交 `58160480`。未运行测试。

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

继续第三阶段只读审查：真实上游模型与纯 JS JsSourceEngine 分派/作用域/返回归一化；六处生产 Runtime 宿主能力注入；HTTP InputStream 的 downloadFile 消费与响应关闭/取消；sourceOrigin/AnalyzeUrl 图片请求的来源 headers、Cookie、解密和 Glide 生命周期。核对与 1188、1193、1201、1216、1222、1227、1228、1229 的重叠，避免重复登记。第三阶段全部补齐后才执行第一层验证；当前不运行测试/Gradle/CI/APK，不修改 workflow。

## Latest registration — 1087 (source changes only)

- AnalyzeUrl order/context parity changes and regression test sources were committed with [skip ci] to avoid triggering Actions during the ongoing upstream-difference audit.
- No Gradle tests, first-layer validation, debug APK build, or full acceptance run was started in this registration. Existing workflow runs were not cancelled.

