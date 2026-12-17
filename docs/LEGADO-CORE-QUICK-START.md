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
- 当前最新第三类记录：1453。1453 新增 BaseSource-facing ConcurrentRateLimiter，withLimit/withLimitBlocking/updateConcurrentRate 统一委托现有 process-wide LegadoConcurrentRateLimiter，避免重复并发计数状态；仅静态审查，未编译/测试。1452 迁入 RssSource、BaseSource/BookSource extensions 和真实 BookSource raw-JSON 解析桥接。1452 迁入 pinned RssSource、BaseSourceExtensions、BookSourceExtensions，并通过 validated raw-JSON accessor 将 BookSourcePart 接入真实 BookSource 模型；ExploreInfoMapStore 继续作为唯一 explore UI cache owner。仅静态审查，未编译/测试。1451 迁入 JsExtensions/BaseSource/BookSource/RssArticle 模型源文件，依赖闭包仍未闭合。1451 迁入 pinned JsExtensions 默认 JS API、BaseSource 合约、BookSource 实体/模型和 RssArticle；BookSource 不注册为第二个 Room owner，现有 raw-JSON source catalog 继续负责持久化。仅迁入源文件，整个 runtime 依赖闭包尚未编译闭合。剩余依赖包括 SourceHelp/SourceVerificationHelp、BackstageWebView、ConcurrentRateLimiter、BaseSource/BookSource extensions、BatchContentContext、AnalyzeRule/AnalyzeUrl、RssSource/WebBook 及 UI host。1450 迁入 pinned BookListRule 接口，闭合现有 ExploreRule/SearchRule 的直接父类型缺口；仅静态源码核对，未编译/测试。1449 已补 imageSaveVersion 代际快照 API；1448 图片缓存路径、AtomicFile 单图写入与 Bitmap/SVG 校验。真实 app BookSource/BaseSource/JsExtensions/AnalyzeUrl runtime、ImageUtils 解密、图片下载/正文图片多文件事务、图片保留与全局缓存清理仍未闭合。已补齐 imageSaveVersion 代际快照 API，并增加写入、替换、无效缓存删除的版本递增断言源码（未执行）。1448 迁入 per-book 图片缓存路径、AtomicFile 单图写入及 Bitmap/SVG 校验；远程下载和多文件事务仍未闭合。迁入 BookHelp 每本书图片缓存路径/后缀、AtomicFile 单图写入、图片尺寸缓存失效、删除版本递增及 Bitmap/SVG 缓存校验；Android instrumentation 回归源码已添加但未执行。此为图片缓存基础切片，远程 AnalyzeUrl/BookSource 下载、ImageUtils 解密、多文件正文+图片事务、图片保留策略及全局无效缓存清理仍未闭合。1447 迁入 Server/WebDavConfig、servers Room 表/DAO、CustomUrl 属性与 per-server WebDAV Authorization。

## 执行约束

- 原始 APK 和原始本地数据只读，不覆盖、不迁移、不修改。
- 不访问服务器，不使用低配 SSH 服务器；优先使用仓库源头和 GitHub Actions。
- 第三阶段未全部闭合前，不启动第一层 CI 或八大类完整验收；不得擅自修改 workflow 或触发 CI。
- 每个依赖必须是真实 pinned 上游类型/实现或有明确 host contract 的生产适配；新增测试源码必须注明是否实际执行。
- 只优先处理正常使用会导致崩溃、白屏、页面打不开、书源搜索/解析失败、正文不加载、登录失败、数据丢失或功能不可用的问题。
- 所有未闭合项、依赖缺口、排除项和验证状态同步写入第三类索引与总清单，避免重复排查。

## 唯一下一步

继续迁入 pinned AnalyzeUrl 并接入现有 SourceHttpGateway/SourceScriptRuntime，补齐 URL 上下文、ruleData/chapter 变量、响应和字节流 API；随后闭合 BackstageWebView、SourceHelp/SourceVerificationHelp、BatchContentContext、AnalyzeRule/WebBook 及 UI host 依赖。当前不运行 CI。
