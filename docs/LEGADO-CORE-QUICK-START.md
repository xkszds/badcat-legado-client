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
- 当前最新第三类记录：1456。1456 新增 SharedHttpHelperAdapter，复用注入的 SourceRequestClient 提供 newCallResponse/newCallResponseBody/newCallStrResponse 响应 API，保留 raw Response 快照与 StrResponse callTime；回归源码未执行。此为响应 API 子集，不代表完整 HttpHelper：Request.Builder helpers、InputStream/二进制/multipart、Cronet、AnalyzeUrl 仍未闭合。1455 已审查 HttpHelper/Cronet 与现有 HTTP owner 的重叠；1454 迁入 pinned RequestMethod enum，1453 接入共享 ConcurrentRateLimiter，1452 迁入 RssSource/扩展与真实 BookSource JSON 桥接，1451 迁入 JsExtensions/BaseSource/BookSource/RssArticle 模型。已覆盖项不得重复迁入。当前真正缺口：AnalyzeUrl 对外 API/完整 runtime、HttpHelper 与 Cronet HTTP 支撑、BackstageWebView/PooledWebView/WebViewPool/WebJsExtensions、SourceHelp/SourceVerificationHelp、BatchContentContext、AnalyzeRule/WebBook 及其 UI host 依赖。`java.connect` 已走 SourceHttpGateway（审计 §24.17），不代表 AnalyzeUrl API 已完整迁入；`java.ajax` 嵌套 js/bodyJs 仍按 §21.6 保持未批准/未接通。

## 执行约束

- 原始 APK 和原始本地数据只读，不覆盖、不迁移、不修改。
- 不访问服务器，不使用低配 SSH 服务器；优先使用仓库源头和 GitHub Actions。
- 第三阶段未全部闭合前，不启动第一层 CI 或八大类完整验收；不得擅自修改 workflow 或触发 CI。
- 每个依赖必须是真实 pinned 上游类型/实现或有明确 host contract 的生产适配；新增测试源码必须注明是否实际执行。
- 只优先处理正常使用会导致崩溃、白屏、页面打不开、书源搜索/解析失败、正文不加载、登录失败、数据丢失或功能不可用的问题。
- 所有未闭合项、依赖缺口、排除项和验证状态同步写入第三类索引与总清单，避免重复排查。

## 唯一下一步

继续补齐 pinned OkHttpUtils 的 Request.Builder 构造 helpers 与上传/字节/流响应能力；必须沿用现有 SourceRequestClient 单一 owner，先补齐 raw-response/stream 语义及资源生命周期，再闭合 CronetLoader/runtime artifact 和初始化，最后接 AnalyzeUrl。不要复制第二套 HTTP client。当前不运行 CI。
