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
- 当前最新第三类记录：1434。1434 修正本地 TXT BookType 位掩码比较的 Kotlin 优先级，并修正 instrumentation 测试使用 appCtx.cacheDir；测试未执行。1433 恢复本地 TXT 章节读取：BookHelp.getContent 缓存缺失时按 BookChapter.start/end 精确读取本地文件/Content URI 字节区间，并按 Book.charset 解码；本地 TXT 的 hasContent/getChapterFiles 与远程缓存区分。新增 Android instrumentation 回归源码未执行。下一步迁移 EPUB 解析与本地图片/资源服务。1432 修正 ContentSaveFence 首次写入时未创建 state 的缺口：首次成功保存即登记 version/fileName，后续目录迁移/全局清理才能正确使旧 token 失效；全局清缓存也会先递增全部 token。新增 Android instrumentation 回归源码未执行。1431 将 BookHelp 真实章节缓存/AtomicFile 写入、cache-folder migration、ContentSaveFence 令牌与 stale-write rejection 接入同一个 externalFiles/book_cache owner，并把 ContentProcessor .nr 标记统一到该目录。Android instrumentation 回归源码新增未执行；Android 相关测试已从 JVM 测试源移出。下一步补齐 BookHelp 本地 TXT/EPUB、图片资源下载/提交和无效缓存清理，再接入真实 ReadBook 生命周期；BookSource/AnalyzeUrl runtime host 与活动 ReadBook 状态解除仍未闭合。
- 已覆盖：Book/BookChapter/SearchBook/ReadRecord 的 Room projection 与 raw JSON lossless mapping；保持现有 projection entity 为唯一 Room owner。ReadRecord.saveWithCover、时长累计、封面持久化和完整 ReadRecordDao 查询/聚合/元数据 API 已迁入。Book.migrateTo() 的 pinned 章节匹配/进度迁移、Book+TOC 单事务替换与 BookChapter TOC DAO 已迁入；ContentHelp、ContentProcessor 和 BookHelp 的远程章节缓存读写/原子保存/缓存迁移/stale-write fencing/同标题标记已迁入。尚未闭合：BookHelp 本地 TXT/EPUB、图片资源下载/提交和无效缓存清理，BookSource/AnalyzeUrl 真实 runtime host；活动 ReadBook 状态解除、完整 ReadBook 生命周期 owner 与 CanvasRecorder 绘制实现仍未迁入。

## 执行约束

- 原始 APK 和原始本地数据只读，不覆盖、不迁移、不修改。
- 不访问服务器，不使用低配 SSH 服务器；优先使用仓库源头和 GitHub Actions。
- 第三阶段未全部闭合前，不启动第一层 CI 或八大类完整验收；不得擅自修改 workflow 或触发 CI。
- 每个依赖必须是真实 pinned 上游类型/实现或有明确 host contract 的生产适配；新增测试源码必须注明是否实际执行。
- 只优先处理正常使用会导致崩溃、白屏、页面打不开、书源搜索/解析失败、正文不加载、登录失败、数据丢失或功能不可用的问题。
- 所有未闭合项、依赖缺口、排除项和验证状态同步写入第三类索引与总清单，避免重复排查。

## 唯一下一步

下一步迁移 BookHelp 剩余真实文件/图片/章节内容服务，并把 ContentProcessor 接入真实 ReadBook 加载/缓存/章节回调生命周期；随后审查 BookSource/AnalyzeUrl 真实 runtime host，再迁移完整 ReadBook owner并解除删除活动书籍状态。所有 DAO 继续复用唯一 LegadoCoreDatabase，不注册重复实体。当前不运行 CI。
