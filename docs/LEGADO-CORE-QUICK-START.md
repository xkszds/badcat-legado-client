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
- 当前最新第三类记录：1425。1425 为 ReadRecord 标量查询增加 typed/raw 校验，并恢复 vararg update/delete 的整批事务语义，避免损坏行导致部分写入；新增 Android instrumentation 回归源码未执行。1424 已恢复 ReadRecord 聚合/搜索/元数据/Room Flow 与跨设备 metadata 合并。下一步按依赖顺序闭合 Book.migrateTo() 的 BookHelp、ContentProcessor 与 TOC 原子迁移；活动 ReadBook 状态解除仍待真实 ReadBook owner。
- 已覆盖：Book/BookChapter/SearchBook 的 Room projection 与 raw JSON lossless mapping；保持 LegadoBookEntity/LegadoBookChapterEntity 为单一 Room owner。ReadBookConfig 与 PageAnim 已迁入但未验证；Book 直接依赖的三个 AppConfig 偏好已接通但未验证。尚未闭合：ReadRecord.saveWithCover/阅读时长聚合/持久封面缓存和完整 ReadRecordDao 元数据/查询 API；Book.migrateTo() 的 BookHelp/ContentProcessor/TOC 原子迁移、BookChapter TOC DAO 查询/批量更新与 BookSource/AnalyzeUrl 等依赖；完整 ReadBook 状态 owner 和 CanvasRecorder 绘制实现仍未迁入。Book.save()/基础 BookDao 与 BookChapter.update() 已接通唯一 Room/raw-JSON store。

## 执行约束

- 原始 APK 和原始本地数据只读，不覆盖、不迁移、不修改。
- 不访问服务器，不使用低配 SSH 服务器；优先使用仓库源头和 GitHub Actions。
- 第三阶段未全部闭合前，不启动第一层 CI 或八大类完整验收；不得擅自修改 workflow 或触发 CI。
- 每个依赖必须是真实 pinned 上游类型/实现或有明确 host contract 的生产适配；新增测试源码必须注明是否实际执行。
- 只优先处理正常使用会导致崩溃、白屏、页面打不开、书源搜索/解析失败、正文不加载、登录失败、数据丢失或功能不可用的问题。
- 所有未闭合项、依赖缺口、排除项和验证状态同步写入第三类索引与总清单，避免重复排查。

## 唯一下一步

按 pinned 上游 Book.migrateTo() 依赖顺序闭合 BookHelp、ContentProcessor、BookSource/AnalyzeUrl 及 BookChapter TOC DAO 查询/批量更新，建立单事务迁移与 raw JSON 保留回归；之后补齐活动 ReadBook 状态解除和完整 ReadBook 生命周期 owner。所有 DAO 继续复用唯一 LegadoCoreDatabase，不注册重复实体。当前不运行 CI。
