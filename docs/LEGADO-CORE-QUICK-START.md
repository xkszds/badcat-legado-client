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
- 当前最新第三类记录：1390。1390 迁入 pinned ZipUtils、ArchivePathUtils 与 DebugLog，并保留安全路径检查/解压回归源码；未运行。1390。1389 补入 pinned PreferKey、PunctuationCompressMode 与 ResourceThemeGeneration 依赖及回归源码，未运行，作为 ReadBookConfig/Book 运行时闭包的前置。1388。1388 迁入 pinned Bookmark Parcelable 模型及回归源码；并确认 Book/BookChapter 的 Room 投影、typed/raw JSON 原子持久化和无损导出已由 LegadoRoomEntityMapper/LegadoCoreModelStore 覆盖，不重复创建 Room owner。未运行。1387。1387 修复 FileUtils instrumentation 断言的缺失右括号，未运行。1386 修正 FileUtils 回归源码中的 nullable ByteArray 断言与文件名映射表达式，未运行。1385 补入 pinned FileUtils/ConvertUtils app-runtime utility 依赖及 Android instrumentation 回归源码（未运行），供 RuleBigDataHelp/BookHelp 后续真实服务闭包使用；1384 修复 Throwable.stackTraceStr 并精简快速入口。1374–1375 已加入 BookSourceCheckState 元数据表及 BookSourcePart Room view；1377–1382 补入 NetworkUtils、ACache、ReplaceRule、StringExtensions 等前置依赖；1383 补入 pinned AndroidX 依赖。具体范围以 03-LEGADO-RUNTIME-INDEX.md 顶部记录为准。
- 已覆盖：Book/BookChapter/SearchBook 的 Room projection 与 raw JSON lossless mapping；保持 LegadoBookEntity/LegadoBookChapterEntity 为单一 Room owner。尚未闭合：真实 Book/BookChapter app-runtime 类型、服务及其与现有 projection store 的桥接、AnalyzeUrl、BaseSource、BookSource、JsExtensions、BatchContentContext、BookSourceExtensions、ConcurrentRateLimiter、JsSourceEngine，以及 BookSourcePart.getBookSource()/toBookSource() 的无损映射。

## 执行约束

- 原始 APK 和原始本地数据只读，不覆盖、不迁移、不修改。
- 不访问服务器，不使用低配 SSH 服务器；优先使用仓库源头和 GitHub Actions。
- 第三阶段未全部闭合前，不启动第一层 CI 或八大类完整验收；不得擅自修改 workflow 或触发 CI。
- 每个依赖必须是真实 pinned 上游类型/实现或有明确 host contract 的生产适配；新增测试源码必须注明是否实际执行。
- 只优先处理正常使用会导致崩溃、白屏、页面打不开、书源搜索/解析失败、正文不加载、登录失败、数据丢失或功能不可用的问题。
- 所有未闭合项、依赖缺口、排除项和验证状态同步写入第三类索引与总清单，避免重复排查。

## 唯一下一步

继续闭合真实 Book/BookChapter app-runtime 类型与服务，复用现有无损 Room projection/store，不重复迁移数据库实体，再接入 AnalyzeUrl、BaseSource/BookSource、JsExtensions/BatchContentContext，最后完成 BookSourceExtensions、ConcurrentRateLimiter、JsSourceEngine 的生产调用链。全部闭合并完整审查后再统一汇报；当前不运行 CI。