## 1649 — Add bounded, read-only EPUB image-resource dimension lookup (PARTIAL)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d154f909625dcae6c71fa0fc85abd03426838f4c`。
- Corrected the PFD-backed ZIP stream's short-read and EOF semantics in the preceding 1649 commit. This follow-up adds a direct EPUB image-resource path to `LegadoCachedImageDimensions` without constructing the cover-writing `EpubFile` owner.
- The resolver uses the read-only `BookHelp.getBookPFD(book)`, looks up the archive entry with the exact pinned `URLDecoder.decode(href, "UTF-8")` behavior, rejects declared entries above 16 MiB, and enforces the same 16 MiB cap against actual decompressed bytes (reading at most one probe byte beyond the cap). It closes each entry stream before closing `AndroidZipFile`, which owns/closes the descriptor.
- Raster dimensions use `BitmapFactory.Options.inJustDecodeBounds`; SVG falls back to the existing `SvgUtils.getSize(InputStream)`. No image cache write, cover write or bitmap allocation is performed. Synthetic `cover.jpeg` remains unresolved because it is an OPF-derived virtual resource, not a literal ZIP entry; unsupported formats and malformed resources remain null. MOBI remains unresolved.
- Added source-contract coverage for the no-side-effect ZIP path plus executable bounded-reader unit cases for exact-limit, over-limit, short reads and zero-length bulk-read fallback. Tests NOT EXECUTED.
- Pagination is still not complete: the real TextChapterLayout/page producer and immutable chapter-bound ChapterProvider review inputs remain open. No Gradle/build/CI/APK/workflow/server action. Default WebView UI and original APK/data untouched.

# Legado core quick start

> **【历史术语警告｜防止任务跑偏】** 旧分支/历史审计中的 Stage-0、Stage-1、Runtime-3.0 Stage 0/1、Task 026/027 等，只是旧架构审计或旧验证工作流标签，不是当前开发阶段编号，也不是当前数字任务记录号。不得因看到这些词就切换阶段、恢复旧门禁或暂停当前主线。当前开发顺序只按 AGENTS.md 的六阶段；第三类任务只按 03-LEGADO-RUNTIME-INDEX.md 的数字记录顺序推进。数字编号（例如 1051）是任务记录，不得改称 Stage-0。历史条目的待办/阻断状态不得覆盖 main 后续记录。

> 最近更新：2026-12-18。每次开始和写入前都从 GitHub 实时读取 main HEAD；本文件不固定分支 SHA。

## 每次必读顺序

1. AGENTS.md：持久规则、六阶段顺序、授权边界。
2. 本文件：当前基线和唯一下一步。
3. docs/project-completion-checklist.md：快速状态摘要和最新记录。
4. 03-LEGADO-RUNTIME-INDEX.md：第三类范围、分册规则和最新记录。
5. 03-LEGADO-CI-SUMMARY.md：验证范围和当前状态。
6. 只有重开已排除项时才读 docs/audits/legado-core-exclusions.md。
7. 只有涉及 PoC-3/nested AJAX 时，才读 docs/audits/legado-runtime-poc3-service-contract-map.md 的 §21.4–§24。

## 当前基线

- 仓库：xkszds/badcat-legado-client；唯一开发分支：main。
- 固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；不得静默升级。
- 最新第三类任务记录：1649（进行中）；已修正 PFD EOF/ZIP 短读，并接入只读 EPUB ZIP-entry 图片尺寸探测：16 MiB 解压上限、pinned href 解码、流先于 ZIP/PFD 关闭；synthetic cover、MOBI 和真实分页生产者仍未闭合。回归测试 NOT EXECUTED；1647 已为未缓存 PDF 页增加只读 PdfRenderer 元数据尺寸解析；1648 确认 EPUB 可绕过封面初始化直接访问 ZIP entry，但必须限制解压字节并正确关闭 stream/PFD，synthetic cover 另行处理；MOBI 完整 parser 会解压全部文本记录，不可用于图片尺寸探测。真实 ChapterProvider review 输入仍待接入页面生产者。
- 1616–1617 已将可选段落阅读器图片 click 脚本接入现有工厂创建的 RhinoSourceScriptRuntime/BaseSource evaluator，并恢复固定上游 SourceLoginJsExtensions 作为 java 对象；原生 book/chapter 与原始 result 仍由 source.evalJS 绑定，复用 source-scoped locks/cache/shared jsLib scope 和章节/Activity 生命周期 fence。原始图片 src expression（包括逗号加 JSON options 后缀）被保留；无 click 脚本的图片仍走现有 PhotoView 预览。默认 WebView 阅读 UI 未改变。
- HTTP TTS 已从 1594–1599 接入 retained-session ExoPlayer 有界播放列表、可取消 Downloader、重试/静音回退策略、同章/下一章预取及基础 follow/EventBus 状态；这些仍是源码接线状态，运行验证未完成。
- 1617 已闭合图片 click 脚本 java 对象与固定上游 SourceLoginJsExtensions 的源码接线差异；真实设备/Rhino runtime 行为尚未验证。1618–1619 已补齐可选列表的 UTF-16 章节位置/行索引映射、进度/seek/bookmark 回退、无障碍滚动动作、阅读操作辅助动作和列表尾部视口空间。1620–1623 已确认非零 pageIndex 必须来自真实 TextPage.chapterPosition，且全局排版状态、图片缓存副作用和书评宽度均不能省略。1624 进一步确认当前 main 尚无 ChapterProvider/TextChapterLayout/TextChapter/TextPage/TextLine/ImageProvider/ReadBook/JsSourceReview；现有阅读会话只持有 Badcat DTO，必须先迁入最小排版核心和真实模型桥接，不能只复制 ReadBookConfig 或添加未使用快照。不能用 WebView/RecyclerView 估算替代。
- 1616–1619 的 parser/reader-host 回归测试源码尚未执行；1620–1621 为依赖/生命周期审计；1622 新增分页偏移契约测试源码并接入朗读事件消费者，但未提供真实分页结果。所有相关测试均为 NOT EXECUTED；不得声称编译、单测、运行时、模拟器、真实书源 E2E 或 APK 验证通过。

- 1625 已补齐目录身份/详情字段和上游字数规则；成功详情+完整 TOC 通过无损 Room 事务写入真实 LegadoBook/BookChapter，保留阅读状态、匹配章节元数据和未知 raw JSON。真实 BookChapter 已贯穿正文服务/阅读导航/朗读会话，URL-only 生产请求失败关闭。生产正文由唯一 ContentProcessor 处理，BookContent 元数据和 raw body/原始图片锚点写入有界缓存，图片偏移通过不可见标记恢复。回归源码已添加但 NOT EXECUTED；隔离分页核心和真实 page offset 仍未完成。
- 1622 已接入严格校验的 measured-page-offset 消费契约，但当前没有生产者；1623–1624 完成了图片持久化、书评几何、全局排版状态和当前 main 缺失的上游布局核心/模型桥接审计。所有相关测试仍为 NOT EXECUTED。

## 六阶段顺序

1. 官方模型与无损序列化。
2. AnalyzeRule / AnalyzeUrl 真实执行。
3. Rhino 扩展 API、BaseSource 与 JS 生命周期。
4. 搜索、详情、目录、正文统一执行链。
5. 批量正文、缓存 token 与持久化。
6. 只有前五阶段闭合后才做坏坏猫 UI 集成和完整验收；保留现有 UI，不以 UI 遮盖引擎缺口。

## 唯一下一步

继续第三阶段分页核心：处理 EPUB synthetic `cover.jpeg` 的无副作用 OPF 资源映射（先证明准确路径）；MOBI 保持 fail-closed，除非有界 PDB/KF6/KF8 映射已证明，严格限制解压后字节数、遵循 pinned href URLDecoder 语义，并明确 InputStream/AndroidZipFile/PFD 的关闭顺序；synthetic `cover.jpeg` 暂不猜测。MOBI 不得调用会解压所有文本记录的 `MobiReader.readMobi`，须先实现/证明有界 PDB record 和 KF6/KF8 href 映射。随后将 pinned ChapterProvider 的 count/key map、book/source/chapter identity、chapter index 和 request/version fence 作为不可变输入，直接由真实 page producer 消费，禁止 Activity/ReadBook/单例回退。最终与 TextChapterLayout/entities/columns 闭合并以真实 TextPage.chapterPosition 生成偏移。缓存文件和 PDF metadata 路径保留；未解析资源继续返回 null；默认 WebView UI 不变。

## 执行边界

- 原始 APK 和原始本地数据只读，不覆盖、不迁移、不修改；不访问服务器、不使用 SSH 服务器。
- 第三阶段全部闭合前，不启动第一层 CI 或八大类完整验收；不修改 workflow、不触发 CI、不构建 APK，除非用户明确授权。
- 每次写入前重新读取 main HEAD/tree 和目标文件；单一 main、fast-forward、force=false、expected_sha 精确匹配；提交信息使用 [skip ci]。
- 生产代码、回归测试和相关清单同一原子提交；测试源码未执行时必须标注 NOT EXECUTED。
- 不用 DTO、Any?、marker、空实现或伪造回调冒充上游闭合；正常使用故障优先，避免大规模兼容性重写。
- PoC-3 nested AJAX 仍 NOT APPROVED；六项 gate 必须真实执行并全部通过后才可开启。
