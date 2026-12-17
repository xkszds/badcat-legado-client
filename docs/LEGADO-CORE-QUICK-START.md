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
- 当前最新第三类记录：1486。1486 已迁入 pinned `SourceConfig` 的评分读写与 source-owned preference cleanup；清理前从现有 Room-backed `FileBookSourceCatalog` 读取受保护 source IDs，并按 pinned 最长 source 前缀规则处理重叠名称。目录读取失败时 fail-closed，不把目录错误当成空目录；未新增数据库或第二个书源写入者。新增 SourceConfig source-prefix 单测源码（未执行）。1485 已迁入非 rule WebView 服务栈和 source-aware host：真实 BookSource 从保留 rawJson 物化，使用 getHeaderMap(true)、source tag、BackstageWebView/WebViewPool；isRule JS bridge 仍 fail-closed，WebJsExtensions/RssJsExtensions 未迁入。当前 SourceHelp 仍未闭合：还需书源查询/增删改、18+ 过滤、排序、AppCacheManager/SharedJsScope 清理及活动 reader source 选择；ReadBook/AudioPlay/ReadManga 上下文类和 RSS catalog writer 当前缺失。SourceVerificationHelp/VerificationResult 的验证 flight 与 UI lifecycle、BatchContentContext（Phase 5，暂不提前实现）、ThemeConfig、OnLineImportActivity、BottomWebViewDialog 仍未迁入。所有新增测试未执行；Cronet artifacts 未下载，Gradle/CI/APK 未执行。

## 执行约束

- 原始 APK 和原始本地数据只读，不覆盖、不迁移、不修改。
- 不访问服务器，不使用低配 SSH 服务器；优先使用仓库源头和 GitHub Actions。
- 第三阶段未全部闭合前，不启动第一层 CI 或八大类完整验收；不得擅自修改 workflow 或触发 CI。
- 每个依赖必须是真实 pinned 上游类型/实现或有明确 host contract 的生产适配；新增测试源码必须注明是否实际执行。
- 只优先处理正常使用会导致崩溃、白屏、页面打不开、书源搜索/解析失败、正文不加载、登录失败、数据丢失或功能不可用的问题。
- 所有未闭合项、依赖缺口、排除项和验证状态同步写入第三类索引与总清单，避免重复排查。

## 唯一下一步

迁入 pinned `SourceHelp` 的书源服务行为：先用现有 `FileBookSourceCatalog`/Room writer 实现真实 BookSource 查询、批量删除事务、启用/导入/排序与 rawJson 保留；删除时按顺序清理 `SourceConfig`、`AppCacheManager` 和 `clearSharedGlobalStateBySourceKey`。活动 reader source 通过真实 source context/保留 rawJson 解析，不伪造缺失的 ReadBook/AudioPlay/ReadManga；RSS 操作在 RSS catalog writer 缺失时明确 fail-closed。随后迁入 SourceVerificationHelp 的 attempt correlation 与 UI host seam。BatchContentContext 继续留在 Phase 5，不提前实现。
