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
- 当前最新第三类记录：1424。1424 补齐 ReadRecordBook/ReadRecordShow 与 pinned DAO 查询/聚合/搜索/时长/元数据重命名/legacy-author 删除接口，新增 validated Room Flow 和跨设备 bulk insert metadata merge；新增 Android instrumentation 回归源码未执行。活动 ReadBook 状态解除和 Book.migrateTo() 仍未闭合。1423 恢复 ReadRecord.saveWithCover() 的 pinned 阅读时长累加、未知作者解析、更新快照保留和 metadata merge；新增 source-aware Glide 封面下载/解码校验/原子持久化、本地文件保留与引用清理，并接入 Book 删除前快照事务。新增 Android instrumentation 回归源码未执行。ReadRecordDao 聚合/搜索/元数据编辑 API、活动 ReadBook 状态解除、Book.migrateTo() 及完整 ReadBook/BookHelp/ContentProcessor 仍未闭合。1422 为 ReadRecord insert/update/delete 增加覆盖已有 raw JSON 的完整性校验，并新增未知字段保留 instrumentation 回归源码；未执行。Book.delete() 的历史快照保存已接通，但活动 ReadBook 状态解除仍待真实 ReadBook owner；ReadRecord.saveWithCover/阅读时长/持久封面缓存和完整 DAO 查询/元数据 API 仍未闭合。1421 接通 appDb.readRecordDao、BookChapterDao.getChapter 和 Book 删除前历史快照保存，再通过现有校验 store 删除 Book/TOC；新增 Android instrumentation 回归源码未执行。ReadRecord.saveWithCover/阅读时长聚合/持久封面缓存与 Book.migrateTo() 仍未闭合。1420 已在唯一 LegadoCoreDatabase 中增加 ReadRecord typed/raw 持久化和 3→4 migration，迁入 ReadRecord runtime model 与同步 store 操作；未执行测试。Book 删除前快照与级联接线已接通；ReadRecord.saveWithCover/阅读时长聚合/持久封面缓存和 Book.migrateTo() 仍待补齐。1419 修正同步 Book store 与 BookChapter 标题替换错误消息的 Kotlin 字符串模板转义，并修正 nullable JS-book 测试断言；未执行测试。1418 已接通同步 Book DAO/store 与 Book.save()，不使用 runBlocking，事务内保留 raw JSON、ReadConfig、自定义封面并验证 TOC cascade；新增 instrumentation 回归源码未执行。Book.delete()/migrateTo() 的真实 reader/history/service 依赖仍未闭合。1417 修正 JS replacement 使用 pinned quoteReplacementJs 并修正 nullable book 测试访问；测试源码未执行。1416 恢复 BookChapter.getDisplayTitle() 的 pinned 标题清理/转换/逐规则替换/超时禁用/取消与异常语义，复用现有 deadline-aware regex/Rhino host，并补齐 null-book JS 绑定和 quoteReplacementJs；新增 JVM 回归源码未执行。1415 修正绝对 URL 测试中的 JSON 字符串为合法 Kotlin triple-quoted literal，并将 CI 摘要最新登记同步到 1415；测试源码仍未执行。1414 修正 BookChapter URL option 回归 fixture 的 Kotlin 字符串语法，并扩展 SearchBook.toBook()/Book.toSearchBook() 的 HTML 缓存传递覆盖；测试源码仍未执行。1413 已迁入 SearchBook runtime 模型与双向 projection mapper，恢复 Book.toSearchBook()/SearchBook.toBook()，并恢复 BookChapter.getAbsoluteURL() 的固定上游 option suffix 处理；新增 JVM 回归源码未执行。SearchBook 不注册第二个 Room owner。BookChapter.getDisplayTitle() 的 timed regex/JS replacement 依赖、Book save/delete/migrate/typed DAO、BookHelp/ContentProcessor 与 ReadBook 服务仍未闭合。1411 已迁入 pinned Book/BookChapter 运行时数据模型首段（完整持久字段、Parcelable、Book.ReadConfig 与变量行为），新增 domain↔projection 显式映射，并将 BookChapter.update() 接入现有 appDb→LegadoCoreModelStore→Room/raw-JSON 单一 owner；新增 JVM mapper 与 Android instrumentation 回归源码，均未执行。该记录仅是 runtime model 首段：Book save/delete/migrate/read-history 与 typed BookDao、BookChapter display-title/URL 方法、SearchBook、BookHelp/ContentProcessor 服务仍未闭合。1410 已将现有唯一 LegadoCoreDatabase/LegadoCoreModelStore 接入 appDb 进程级生产门面，并扩展 singleton instrumentation 回归源码（未执行）；未新增数据库/实体/占位 DAO。真实 Book/BookChapter runtime 类型、domain↔projection mapper 和 pinned typed DAO 仍未闭合。1409 已审查 pinned ReadBook 的真实依赖图并修正执行顺序（仅审计）：先 Book/BookChapter runtime 类型与现有单一 Room/raw-JSON store/DAO 桥接，再支持模型与 BookHelp/ContentProcessor，最后迁移完整 ReadBook 生命周期 owner。1408 恢复 AppConfig.optimizeRender 的 API 24+ 能力判定与偏好语义并扩展 Android instrumentation 回归源码（未运行）；CanvasRecorder 绘制实现仍未迁入。1407 补齐 ReadBook 使用的六个偏好。1406 补齐 BookHelp/ContentProcessor 的五个偏好；1405 补齐 Book 的三个偏好。
- 已覆盖：Book/BookChapter/SearchBook 的 Room projection 与 raw JSON lossless mapping；保持 LegadoBookEntity/LegadoBookChapterEntity 为单一 Room owner。ReadBookConfig 与 PageAnim 已迁入但未验证；Book 直接依赖的三个 AppConfig 偏好已接通但未验证。尚未闭合：ReadRecord.saveWithCover/阅读时长聚合/持久封面缓存和完整 ReadRecordDao 元数据/查询 API；Book.migrateTo() 的 BookHelp/ContentProcessor/TOC 原子迁移、BookChapter TOC DAO 查询/批量更新与 BookSource/AnalyzeUrl 等依赖；完整 ReadBook 状态 owner 和 CanvasRecorder 绘制实现仍未迁入。Book.save()/基础 BookDao 与 BookChapter.update() 已接通唯一 Room/raw-JSON store。

## 执行约束

- 原始 APK 和原始本地数据只读，不覆盖、不迁移、不修改。
- 不访问服务器，不使用低配 SSH 服务器；优先使用仓库源头和 GitHub Actions。
- 第三阶段未全部闭合前，不启动第一层 CI 或八大类完整验收；不得擅自修改 workflow 或触发 CI。
- 每个依赖必须是真实 pinned 上游类型/实现或有明确 host contract 的生产适配；新增测试源码必须注明是否实际执行。
- 只优先处理正常使用会导致崩溃、白屏、页面打不开、书源搜索/解析失败、正文不加载、登录失败、数据丢失或功能不可用的问题。
- 所有未闭合项、依赖缺口、排除项和验证状态同步写入第三类索引与总清单，避免重复排查。

## 唯一下一步

继续闭合 Book/BookChapter DAO 与生命周期：Book.save 和 BookDao 基础方法已接通；下一步迁入真实 ReadRecord snapshot owner 并实现 Book.delete()，随后补齐 Book.migrateTo() 所需 BookHelp/ContentProcessor/TOC 原子迁移及 BookChapter TOC DAO 查询/批量更新。随后迁入 BookProgress/ReadRecord/Highlight/BookSource 等支持模型和 BookHelp/ContentProcessor 服务；依赖闭合后迁移完整 ReadBook 生命周期 owner，并单独补齐 CanvasRecorder 绘制实现。所有 DAO 继续复用唯一 LegadoCoreDatabase/LegadoCoreModelStore，不注册重复实体。当前不运行 CI。
