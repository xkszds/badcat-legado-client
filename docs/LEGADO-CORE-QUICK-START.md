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
- 当前最新第三类记录：1487。1487 已迁入 BookSource 范围的 `SourceHelp`：按 sourceId 从现有 Room-backed `FileBookSourceCatalog` 读取并从保留 rawJson 物化真实 BookSource、校验身份；导入使用 pinned 18+ host list；启用、BookSourcePart/单本/批量删除与排序修复均走现有 Room writer。新增 `removeAll()` 在一个事务内先验证全部 typed source/raw JSON/SearchBook 子记录，再执行任何 cascade，避免批量删除中途失败造成部分删除；`adjustSortNumber()` 使用 lossless persist 保留未知 JSON。删除成功后清理 SourceConfig、shared JS globals 和 AppCacheManager source variables。RSS CRUD 因无 RSS catalog/article writer 明确 fail-closed；视频播放因 UI/service owner 缺失 fail-closed；ReadBook/AudioPlay/ReadManga 活动 reader fallback 未迁入，当前 getSource 需要显式 sourceId。新增批量删除原子性、排序修复保留未知字段 instrumentation 源码（未执行），并迁入 pinned 18PlusList.txt。1486 SourceConfig 评分/来源归属清理已迁入；1485 pooled BackstageWebView 和 source-aware host 已迁入，isRule JS bridge 仍 fail-closed。SourceVerificationHelp/VerificationResult 的 attempt correlation/UI lifecycle、ThemeConfig、OnLineImportActivity、BottomWebViewDialog、完整 WebJsExtensions/RssJsExtensions bridge 仍未闭合；BatchContentContext 属 Phase 5，暂不提前实现。所有测试未执行；Cronet artifacts 未下载，Gradle/CI/APK 未执行。

## 执行约束

- 原始 APK 和原始本地数据只读，不覆盖、不迁移、不修改。
- 不访问服务器，不使用低配 SSH 服务器；优先使用仓库源头和 GitHub Actions。
- 第三阶段未全部闭合前，不启动第一层 CI 或八大类完整验收；不得擅自修改 workflow 或触发 CI。
- 每个依赖必须是真实 pinned 上游类型/实现或有明确 host contract 的生产适配；新增测试源码必须注明是否实际执行。
- 只优先处理正常使用会导致崩溃、白屏、页面打不开、书源搜索/解析失败、正文不加载、登录失败、数据丢失或功能不可用的问题。
- 所有未闭合项、依赖缺口、排除项和验证状态同步写入第三类索引与总清单，避免重复排查。

## 唯一下一步

迁入 pinned `SourceVerificationHelp` 的 attempt correlation 与结果生命周期：先移植真实 `VerificationResult` 类型、按 source/attempt key 隔离的状态机、等待/超时/取消/清理语义，再接到 `RhinoSourceHostCapabilities` 的 browser/verification host seam。当前缺少 VerificationCodeActivity/WebViewActivity 等 UI owner，因此 UI 启动必须显式 fail-closed，不能伪造成功或空结果。随后迁入 ThemeConfig 与在线导入/BottomWebViewDialog UI host；完整 WebJsExtensions/RssJsExtensions bridge 在这些服务契约闭合后再接通。BatchContentContext 继续留在 Phase 5。
