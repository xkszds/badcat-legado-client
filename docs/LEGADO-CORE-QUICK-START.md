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
- 当前最新第三类记录：1478。1478 已将 Media3 HTTP DataSource 接入已安装的共享 SourceRequestClient.executeOwned()：同步 open 在 IO 协程中等待 caller-owned response，close 可取消未完成请求或关闭响应；实现 DataSpec Range、206 校验、服务器以 200 忽略 Range 时本地跳过、gzip/identity、状态码/响应头/最终 URI/长度与 transfer 回调。已恢复 pinned ExoPlayer player/media-source factory，并接入 100 MiB SimpleCache/LRU CacheDataSource；ResolvingDataSource 在缓存查找前解包 URL+headers，DefaultDataSource 保留本地 file/content URI。没有创建独立 OkHttpClient/CookieStore。1478 新增 206/200 Range、open-ended Range、416 和 close-during-open 回归源码（未执行）；当前 DataSource 明确仅支持 GET、无请求体，DataSpec POST/HEAD/二进制请求体语义仍未闭合。1477 ResolvingDataSource URL/header 解包、1476 MediaItem URL+🚧+JSON headers、1475 Media3 1.10.1/InputStreamDataSource、1474 登录头透传、1473 GlideUrl/GlideHeaders、1472 multipart、1471 mutable headerMap/CookieStore、1464–1470 Cronet/AnalyzeUrl 基础迁入均已有源码；所有新增测试仍未执行。Cronet artifacts 未下载，Gradle/CI/APK 未执行。

## 执行约束

- 原始 APK 和原始本地数据只读，不覆盖、不迁移、不修改。
- 不访问服务器，不使用低配 SSH 服务器；优先使用仓库源头和 GitHub Actions。
- 第三阶段未全部闭合前，不启动第一层 CI 或八大类完整验收；不得擅自修改 workflow 或触发 CI。
- 每个依赖必须是真实 pinned 上游类型/实现或有明确 host contract 的生产适配；新增测试源码必须注明是否实际执行。
- 只优先处理正常使用会导致崩溃、白屏、页面打不开、书源搜索/解析失败、正文不加载、登录失败、数据丢失或功能不可用的问题。
- 所有未闭合项、依赖缺口、排除项和验证状态同步写入第三类索引与总清单，避免重复排查。

## 唯一下一步

下一步先闭合 Media3 DataSpec 的 POST/HEAD 与二进制请求体语义：扩展现有 SourceHttpRequest/OkHttpSourceRequestClient 的可重放字节请求体契约，并保持唯一共享 transport、CookieStore、Range 与响应所有权；补回归源码后，再继续 Glide fetcher/decoder option parity、WebView/webJs host 依赖及全部 JsExtensions 调用点复核。Cronet artifacts/Gradle/运行时验证仍未执行；当前不运行 CI。
