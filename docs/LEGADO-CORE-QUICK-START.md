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
- 当前最新第三类记录：1446。1446 修正 WebDAV direct-file restore 对 Book.cacheLocalUri 的缺失 import，静态符号审查；未编译/测试。1445 接通全局 WebDAV 恢复，但 per-server serverID 授权仍缺 Server entity/DAO 与 AnalyzeUrl/CustomUrl host。1445 接通基于现有全局 WebDAV 设置的缺失本地书籍恢复：显式 WebDAV-origin URL 下载，或在自动恢复启用时按文件名 PROPFIND 精确查找；同源约束下载 URL，归档文件复用 1443 restore，普通书籍清理 reader cache 并更新运行时 URI。静态源码审查，未编译/测试。per-server serverID 授权仍缺 Server entity/DAO 与 AnalyzeUrl/CustomUrl host，未闭合。1444 修正 archiveName host 依赖，1443 本地归档恢复。

## 执行约束

- 原始 APK 和原始本地数据只读，不覆盖、不迁移、不修改。
- 不访问服务器，不使用低配 SSH 服务器；优先使用仓库源头和 GitHub Actions。
- 第三阶段未全部闭合前，不启动第一层 CI 或八大类完整验收；不得擅自修改 workflow 或触发 CI。
- 每个依赖必须是真实 pinned 上游类型/实现或有明确 host contract 的生产适配；新增测试源码必须注明是否实际执行。
- 只优先处理正常使用会导致崩溃、白屏、页面打不开、书源搜索/解析失败、正文不加载、登录失败、数据丢失或功能不可用的问题。
- 所有未闭合项、依赖缺口、排除项和验证状态同步写入第三类索引与总清单，避免重复排查。

## 唯一下一步

补齐 pinned per-server WebDAV serverID 授权解析所需的 Server entity/DAO 与 AnalyzeUrl/CustomUrl 元数据 host；随后迁移图片资源下载/原子提交和无效缓存清理。之后接通 ContentProcessor 与真实 ReadBook 加载/缓存/章节回调生命周期，再审查 BookSource/AnalyzeUrl 真实 runtime host、完整 ReadBook owner 和活动书籍状态解除。当前不运行 CI。
