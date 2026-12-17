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
- 当前最新第三类记录：1481。1481 已迁入 pinned `ImageUtils.decode/skipDecode`，使用真实 `BaseSource/Book/BookSource/RssSource`，解密脚本收到 `book/result/src`；新增原子 `MangaImageContext` 保存实际 Book/BookSource。注册表可按 `book.origin` 从引擎目录读取未改写的 `rawJson`，实例化真实 app BookSource 并核验 source ID，DTO 仅作查找描述。Glide `mangaOption` 已接入 AnalyzeUrl.getGlideUrl 的 URL/header/cookie 与同一 `SourceRequestClient.executeOwned()`，按配置执行 imageDecode 并保留 caller-owned stream 生命周期；已迁入 `LegadoDataUrlLoader`，仅 mangaOption 开启时处理 data URI。新增 BookSource 原始 JSON 实例化、manga Glide 共享传输、data URI Glide 和 ImageUtils passthrough 回归源码（未执行）。当前尚无 manga reader UI 调用点安装/清理上下文；完整 ReadManga 阅读器生命周期/UI 不宣称完成。AsyncRecycleBitmapPool 与 Glide 进度回调仍未闭合。1480 已恢复 GlideUrl fetcher/sourceOrigin/LoadOnlyWifi 和 String→File；1479 已补齐 Media3 GET/POST/HEAD 与 raw bodyBytes；1478 已接入共享 Media3 DataSource、Range/响应生命周期和 100 MiB 缓存链。所有测试仍未执行；Cronet artifacts 未下载，Gradle/CI/APK 未执行。

## 执行约束

- 原始 APK 和原始本地数据只读，不覆盖、不迁移、不修改。
- 不访问服务器，不使用低配 SSH 服务器；优先使用仓库源头和 GitHub Actions。
- 第三阶段未全部闭合前，不启动第一层 CI 或八大类完整验收；不得擅自修改 workflow 或触发 CI。
- 每个依赖必须是真实 pinned 上游类型/实现或有明确 host contract 的生产适配；新增测试源码必须注明是否实际执行。
- 只优先处理正常使用会导致崩溃、白屏、页面打不开、书源搜索/解析失败、正文不加载、登录失败、数据丢失或功能不可用的问题。
- 所有未闭合项、依赖缺口、排除项和验证状态同步写入第三类索引与总清单，避免重复排查。

## 唯一下一步

下一步迁入 pinned `AsyncRecycleBitmapPool` 的异步回收行为和 Glide 图片下载进度回调：复核 `ProgressManager` 的 URL-option 去除、监听注册/完成移除语义，并在共享 owned-response InputStream 上报告进度，不新增 HTTP interceptor/client；随后复核漫画上下文 install/clear 的实际 reader 调用点及所有 Glide 图片选项。所有验证仍按授权边界执行；第三阶段未闭合前不运行 CI。
