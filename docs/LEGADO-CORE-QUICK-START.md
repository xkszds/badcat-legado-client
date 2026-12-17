# Legado 核心任务快速入口

> **【历史术语警告｜防止任务跑偏】** 旧分支/历史审计中的 Stage-0、Stage-1、Runtime-3.0 Stage 0/1、Task 026/027 等，只是旧架构审计或旧验证工作流标签，不是当前开发阶段编号，也不是当前数字任务记录号。不得因看到这些词就切换阶段、恢复旧门禁或暂停当前主线。历史状态以 main 顶部最新数字记录为准。

> 最近更新：2026-12-17。main HEAD 每次开始与写入前从 GitHub 实时读取，不在文档中固定 SHA。

## 每次必读顺序

1. AGENTS.md：持久规则、阶段顺序、授权边界。
2. 本文件：当前状态和唯一下一步。
3. docs/project-completion-checklist.md：只读快速状态摘要及最新记录。
4. 03-LEGADO-RUNTIME-INDEX.md：只读第三类范围、分册规则及最新记录。
5. 03-LEGADO-CI-SUMMARY.md：只读 CI 覆盖范围和当前状态。
6. 涉及第二阶段差异时读取 docs/audits/legado-core-exclusions.md；只按重开条件处理已排除项。
7. 只有涉及 PoC-3/nested AJAX 时，才读取 docs/audits/legado-runtime-poc3-service-contract-map.md 的 §21.4–§21.6、§24.8–§24.12。

## 当前基线

- 仓库：xkszds/badcat-legado-client。
- 唯一开发分支：main；写入前核对 HEAD，提交使用旧 HEAD 作 expected SHA，提交后重新核对分支和清单。
- 固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a；不得静默升级。
- 当前主线：第三阶段上游核心差异闭合。真实上游类型、服务和依赖必须迁移；不得用 DTO、Any?、marker 或空实现冒充闭合。
- 当前最新第三类记录：1476。1476 已恢复 pinned ExoPlayerHelper.createMediaItem(url, headers) 的 URL+🚧+JSON headers 编码，并将 AnalyzeUrl.getMediaItem() 接入该入口；新增回归源码（未执行）。这仅闭合 MediaItem 编码，不代表 ResolvingDataSource、共享 SourceRequestClient Media3 网络 DataSource、Range/取消/响应关闭或缓存链已完成。1475 已迁入 pinned Media3 1.10.1 依赖基线和 InputStreamDataSource，保留 DataSpec 区间/长度、流生命周期与 EOF 语义，新增 Android instrumentation 回归源码（未执行）；1475 已迁入 pinned Media3 1.10.1 依赖基线和 InputStreamDataSource，保留 DataSpec 区间/长度、流生命周期与 EOF 语义，新增 Android instrumentation 回归源码（未执行）；1474 已补齐 SourceLoginSessionRequestClient.executeOwned() 的登录头透传，为 Media3 live DataSource 保留 caller-owned response；新增回归源码（未执行）。1473 已恢复 pinned AnalyzeUrl.getGlideUrl(): GlideUrl 与 GlideHeaders，保留 source/URL-option headers 和 CookieStore 合并，并新增回归源码（未执行）；1472 已迁入 AnalyzeUrl.upload() multipart 共享请求契约，支持可重放 File/ByteArray/String 文件 part、普通字段、文件名/MIME 与 subtype；实际 MultipartBody 由现有 SourceRequestClient 构建并复用 CookieStore、限流、重试和响应处理。新增回归源码（未执行）。1471 已补齐 AnalyzeUrl 可变 headerMap 写回共享 SourceRequestFactory、source proxy 分离及 CookieStore/CookieJar 标记语义，新增回归源码（未执行）。1470 已迁入 pinned AnalyzeUrl.UrlOption/paramPattern 与 AnalyzeUrlNetworkOptions 解析/DNS helper，新增 ABI 回归源码（未执行）。1469 新增固定包名 AnalyzeUrl app adapter，将 JsExtensions 现有网络调用接入 BadcatReadingEngineFactory 已有的 SourceLoginSessionRequestClient/CookieStore/共享限流器；新增静态选项/查询编码/skipRateLimit 回归源码（未执行）。1468 已迁入 CronetHelper/engine、回调与上传 provider、CronetInterceptor，并通过 app 注入点接入现有 per-proxy OkHttpSourceRequestClient/CookieStore；未下载 artifact 或执行 Gradle。1467 修正 Cronet BuildConfig 版本字符串字面量转义；1466 已迁入 Cronet 152 动态 native loader 字节码适配、CronetLoader 与版本 BuildConfig/JAR/proguard 接线（尚未下载 artifact 或执行 Gradle）。1464 已迁入 Cronet 152 版本锁定、七个 Java JAR/五 ABI 下载任务和上游 MD5 manifest（未执行下载）；1465 补齐 pinned AppConfig.isCronet 与 customHosts/hostMap 偏好读取及回归源码。HTTP helper 与 caller-owned response adapter 已有源码，但所有相关回归尚未执行。AnalyzeUrl 的 GlideUrl/GlideHeaders ABI 已恢复，但完整 Glide fetcher/decoder 选项与 ExoPlayerHelper、URL+headers MediaItem/ResolvingDataSource、共享 SourceRequestClient 网络 DataSource/缓存链、WebView/webJs 和完整异常/计时语义仍未闭合；Cronet artifacts 未下载。所有新增测试源码均未执行。

## 执行约束

- 原始 APK 和原始本地数据只读，不覆盖、不迁移、不修改。
- 不访问服务器，不使用低配 SSH 服务器；优先使用仓库源头和 GitHub Actions。
- 第三阶段未全部闭合前，不启动第一层 CI 或八大类完整验收；不得擅自修改 workflow 或触发 CI。
- 每个依赖必须是真实 pinned 上游类型/实现或有明确 host contract 的生产适配；新增测试源码必须注明是否实际执行。
- 只优先处理正常使用会导致崩溃、白屏、页面打不开、书源搜索/解析失败、正文不加载、登录失败、数据丢失或功能不可用的问题。
- 所有未闭合项、依赖缺口、排除项和验证状态同步写入第三类索引与总清单，避免重复排查。

## 唯一下一步

继续迁入 pinned ResolvingDataSource 与缓存链；网络 DataSource 必须复用现有 SourceRequestClient.executeOwned() 和 caller-owned response，正确处理 DataSpec Range、同步 open/close 取消和响应关闭，不得实例化 stock OkHttpDataSource 的独立 client；随后闭合 Glide fetcher/decoder option parity、WebView/webJs host 依赖并复核全部 JsExtensions 调用点。当前 adapter 已复用 SourceLoginSessionRequestClient、同一 CookieStore 与限流器。Cronet artifacts/Gradle/运行时验证未执行；当前不运行 CI。
