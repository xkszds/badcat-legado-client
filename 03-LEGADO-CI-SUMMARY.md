# 第三类 Legado Runtime 历史 CI 简表

> 本文件取代旧的四册逐条 CI 历史文档。只保留覆盖范围、作用和当前状态；不再维护逐个 Run/Commit/Job/Step 的流水账。

## 第三类的作用

第三类用于持续补齐和核对 Legado 核心运行能力，避免重复开发、重复验证和把局部测试误认为完整兼容。它覆盖：

1. **模型与书源数据**：BookSource、Book、BookChapter、ReadConfig；导入导出、默认值、未知字段和无损序列化。
2. **规则解析**：AnalyzeRule / AnalyzeUrl、CSS、XPath、JSONPath、正则、集合/标量、变量和替换。
3. **JavaScript 运行时**：Rhino、java.* 扩展、BaseSource、jsLib/mainJs、脚本作用域、隔离、取消和执行限制。
4. **网络与登录态**：URL 构造、HTTP 方法、headers、Cookie、登录会话、TLS、重试和超时。
5. **阅读执行链**：搜索、分页、详情、目录、章节 URL、正文提取、换源和上下章。
6. **Android 宿主**：WebView、JS bridge、API 兼容、持久化、缓存和 Badcat 集成。
7. **验证与诊断**：契约测试、单元/集成/Instrumentation、固定上游依赖校验、真实书源分阶段结果，以及应用缺陷与站点/网络异常区分。

## 历史登记范围

- 第三类登记序号：0001–0858。
- 原记录分册范围：0001–0200、0201–0400、0401–0600、0601–0813（旧分册已移除）；当前登记至 0858。
- 登记序号包含历史 Actions 运行、代码提交、测试/审计任务等不同类型，**不等于登记序号数量次 CI，也不等于已通过验证的项目数**。
- 历史验证结果不能合并成“第三类已通过”；已取消的 Actions 运行不纳入必读记录，只保留对当前判断有用的成功/失败结果与未解决问题。
- 旧分册已从当前工作树删除；Git 历史仍保留删除前的版本，需要追溯时可从仓库提交历史查找，不在日常任务中重新加载。

## 历史分册原本的主要作用

| 原登记范围 | 主要记录用途 |
|---|---|
| 0001–0200 | 最早的模型、书源导入、规则基础、搜索/目录/正文链路与早期 Actions 线索 |
| 0201–0400 | 引擎接口与 Android 接入、选择器/变量、Cookie/HTTP、目录/正文、PPRule，以及部分真实书源和 Actions 证据 |
| 0401–0600 | Rhino helpers/cache、URL/AnalyzeUrl、JSONPath、Cookie/WebView、规则解析、PPRule 与公共源 smoke |
| 0601–0813 | Rhino/JS bridge、AnalyzeUrl/nested AJAX、HTTP 策略、模型无损序列化、Room schema/DAO/迁移审计与实施 |

## 当前最新任务（简记）
- **0843（验证证据）：** 专用 Stage 1 Run #24：539 项集成/JVM 测试全部通过，KSP/schema export 和 Android Instrumentation Kotlin 编译成功；Instrumentation 安装测试 APK 时发生完整性验证超时，实际 0 项运行。仅测试 workflow 已在临时模拟器关闭包验证，Run #25 进行中；Stage 1 仍未完成。
- **0844（验证与修复）：** 专用 Stage 1 Run #25：539 项集成/JVM 测试通过，KSP/schema export 与 Instrumentation 编译通过；Android Instrumentation 64 项实际运行，35 通过、29 失败。已修复动态默认值误判和测试夹具问题。
- **当前状态（0858）：** 第一阶段已由 Run #32 attempt 2 正式验收。第二阶段 parser 有 11 项测试源码；静态 SourceRule dispatcher 新增 6 项测试源码，已区分 scalar/collection-root，并实现静态 CSS/XPath/JSONPath 组合分支语义（|| fallback、&& 拼接、%% 按首个非空分支行数交错）。通用组合 evaluator 的三条 %% 路径已统一该行数边界并增加回归测试。动态/脚本/正则/替换/多段规则仍 fail-closed。0857 新增 callback-driven SourceRule preparer 和首次替换适配，preparer 测试源码 4 项；0858 新增混合运算符顺序与 $0/$1 捕获边界回归源码；parser 12 项、preparer 6 项、组合 evaluator 11 项测试源码均未执行 Gradle/测试/CI，preparer 未接入生产链，完整 AnalyzeRule 未完成。

- **0828（源码登记，不是 CI 运行）：** 补齐固定上游 BookChapter/SearchBook 身份相等的反向边界断言；模型契约测试源码仍为 59 项，未执行，无 CI 通过证据。
- **0829（源码登记，不是 CI 运行）：** 新增 Book 完整集合读取 API，读取前校验全量 typed/raw 身份及字段投影，测试覆盖排序、future 字段与 raw 缺失拒绝；Android Instrumentation 测试源码 56 项，未执行，无 CI 通过证据。
- **0830（源码登记，不是 CI 运行）：** 新增类型化 `bookSnapshot(bookUrl)`，在单一 Room transaction 中返回同一时点的 Book 与有序 TOC，并校验 typed/raw 完整性；新增无损字段/顺序/null 测试源码。Android Instrumentation 测试源码 57 项，未执行，无 CI 通过证据。
- **0831（源码登记，不是 CI 运行）：** 新增 `searchBook(bookUrl)` 单条 SearchBook 读取 API，在单一 Room transaction 中校验全量 typed/raw 身份、来源父项及已知字段投影；新增 future 字段保留与缺失记录 null 测试源码。Android Instrumentation 测试源码 58 项，未执行，无 CI 通过证据。
- **0832（源码审计登记，不是 CI 运行）：** 校正 Room/迁移 owner 现状：`FileBookSourceCatalog` 已委托 Room；Book/Chapter/SearchBook 仓储 API 已存在但尚未接入统一生产链；Badcat 收藏/文件夹/进度/书签/历史仍未迁移；`hhmss.db` 无仓库 schema 证据，原版数据继续只读。未运行测试，无 CI 通过证据。
- **0835（源码计数审计，不是 CI 运行）：** Android Room Instrumentation 测试类重新核数为 63 项（核心持久化 58 + 书源迁移 5）；模型契约 59 项、Room JVM 契约 15 项不变。全部测试仍未执行；无 Gradle/KSP/schema export 或 CI 通过证据。
- **0836（源码修复登记，不是 CI 运行）：** 显式 previousBookUrl 换源替换现先校验旧 Book raw JSON 与 typed 投影一致，再允许父行级联删除；新增损坏旧快照拒绝及数据保留 Instrumentation 测试源码。Room Instrumentation 源码 64 项，仍未执行；无新增 CI 通过证据。
- **0837（源码修复登记，不是 CI 运行）：** 对齐固定上游 `BookSource.equals/hashCode` 的 `bookSourceUrl` 身份语义，新增身份相等/Set 去重契约测试源码；模型契约测试源码 60 项，未执行，无新增 CI 通过证据。
- **0838（源码修复登记，不是 CI 运行）：** 对齐固定上游 `ContentRule.toString()` 的字段顺序和批量字段条件，避免本地数据类字符串暴露内部 `rawJson`；新增普通/批量规则字符串契约测试源码。模型契约测试源码 61 项，未执行，无新增 CI 通过证据。
- **0839（源码修复登记，不是 CI 运行）：** 对齐固定上游六类 Rule data class 的 `equals/hashCode` 字段范围，排除内部 `rawJson`；新增六类规则身份一致性契约测试源码。模型契约测试源码 62 项，未执行，无新增 CI 通过证据。
- **0840（源码/测试补齐登记，不是 CI 运行）：** 补齐六类 Rule 缺省/空对象/显式 null/legacy JSON-string 默认值契约矩阵，覆盖 ReviewRule.enabled=false；模型契约测试源码 63 项，未执行，无新增 CI 通过证据。
- **0841（整轮静态审查，不是 CI 运行）：** 复核第一阶段模型、规则、无损序列化、Room 映射/DAO、导入导出与迁移边界；未发现可由固定上游和当前源码直接证实的新缺陷。模型契约 63 项、Room JVM 15 项、Android Room Instrumentation 64 项仍未执行；KSP/Room schema export 无产物。
- **0842（源码修复，不是 CI 运行）：** 修复 ReplaceRule codec 缺省 `order` 为固定上游 `Int.MIN_VALUE`，新增缺省值/显式 0 回归测试；ReplaceRule codec 测试源码 9 项，未执行，无新增 CI 通过证据。

- **0726：** 六类 BookSource Room rule converter 的 typed round-trip、legacy JSON-string 和跨列错配测试。
- **0727：** 六类规则编辑后无损导出、未知字段保留和 wire shape 测试。
- **0728：** Room 核心实体单一数据所有者、身份键、事务和迁移边界审计。
- **0729：** 独立四实体 LegadoCoreDatabase、DAO、BookSource 单一 repository 和旧 AtomicFile 幂等迁移；当前为 **PARTIAL IMPLEMENTATION / NOT VERIFIED**。
- **0730：** 修复 Book 同 URL 普通更新误用 REPLACE、导致 chapters 外键级联删除的问题；扩展 Android Room 回归矩阵覆盖 TOC 保留、future Book 字段保留、raw 扩展级联清理和 SearchBook 过期清理；测试尚未执行。
- **0731：** 新增 app 层 Room 注解/主键/索引/外键/defaultValue 与 pinned schema manifest 的直接对照测试；未执行。
- **0732：** 新增 Book+TOC 替换失败时的事务回滚测试，覆盖唯一索引冲突和原始 JSON 保留；未执行。
- **0733：** 新增文件数据库 close/reopen 后 Book、BookChapter、SearchBook、BookSource 及 future JSON 字段持久化测试；未执行。
- **0734：** 对照固定上游 AppDatabase/113.json 修正 Book 五个字符串 SQL 默认值的 pinned manifest 与测试期望；未执行。
- **0735：** 继续核对 schema 113，修正 Book.origin 的 SQL 默认值为 `'loc_book'`，此前 manifest 漏掉 SQL 字符串引号；未执行。
- **0736：** 静态比较 pinned manifest 与固定上游 schema 113，四实体 schema 元数据六项全部一致；Room/KSP 真实导出仍未执行。
- **0737：** 增加 app 层 Room 数据库九表注册与四类 raw JSON 扩展外键/CASCADE 契约测试；测试源码未执行。
- **0738：** 增加四实体富字段 mapper 往返契约测试；四份 JSON fixture 静态解析有效，Gradle 测试未执行。
- **0739：** 修复 Book/BookSource 新快照替换旧快照时丢失未知字段；增加递归嵌套合并及模型/Room 回归测试；未执行。
- **0740：** 修复书源启用状态更新误用 REPLACE 导致 SearchBook 外键级联删除；已有书源改用 UPDATE，新增回归测试；未执行。
- **0741：** 修复 BookChapter/SearchBook 快照刷新时旧未知字段丢失；捕获章节旧 raw 扩展并按 SearchBook.bookUrl 合并；新增 Android 回归测试，未执行。
- **0742：** 修复书籍换源身份变更时章节未知字段丢失；在删除旧 Book 前捕获旧章节 raw 扩展并按章节 URL 回退匹配；新增 Android 回归测试，未执行。
- **0743：** 修复新 bookUrl 因 `(name, author)` 唯一索引隐式替换旧 Book 时章节未知字段未迁移；纳入隐式旧身份并按候选优先级匹配；新增 Android Room 回归测试，未执行。
- **0744：** 修复保留旧 ReadConfig 时父 Book 新快照显式 null 导致嵌套 future 字段可能丢失；嵌套投影以自身 raw JSON 为回退基线；新增模型层和 Android Room 回归测试，未执行。
- **0745：** 对齐固定上游 INITIAL_GSON 的递归无类型 Map 转换与 Long/Double 数值策略；新增嵌套 Map 数值语义测试源码，未执行。
- **0746：** 修复无修改模型往返仍重写 JSON 空白/转义/数值字面形式的问题；已知字段无变化时原样返回 rawJson，并新增精确文本往返测试，未执行。
- **0747：** 修复 ReadConfig Room 列解码先规范化 JSON、导致 0746 精确文本保留失效的问题；原始列文本直接解码并新增回归测试，未执行。
- **0748：** 修复三类模型数组解码元素时重新序列化导致 rawJson 丢失原始格式的问题；按已验证的数组边界提取原始对象切片并新增测试，未执行。
- **0749：** 修复 BookSource 数组导入元素被 JsonElement.toString() 规范化的问题，改为保留原始对象切片；新增复杂字符串分隔符/转义、嵌套容器、空数组及非法元素测试源码，未执行。
- **0750：** 修复快照合并无字段补入时仍将 incoming JSON 格式化的问题；递归合并标记真实变更，no-op 返回原始 incoming 文本；新增 Book/ReadConfig 与 BookSource 顶层/嵌套精确文本回归测试，未执行。
- **0751：** 主 BookSource codec 改用共享受限导入器并保留单对象/数组原始切片；导出只重建外层数组分隔符，withEnabled no-op 与 engine projection 保留原文；新增主 codec 回归测试，未执行。
- **0752：** 修复 INITIAL_GSON 无类型 Map 数字转换的 Long 边界误判；BigDecimal 精确检查整数/范围，超范围和非整数回退 Double；新增边界与指数数值测试，未执行。
- **0753：** 修复六类 BookSource Room 规则列 converter 编辑后丢失 future 字段/原始文本的问题；规则模型保存 transient rawJson，列编码走 lossless，覆盖普通 JSON 与 legacy JSON-string；修正 BookSource ruleJson 投影过滤，保留同名 future rawJson 字段；新增测试未执行。
- **0754：** 修复同批次重复 bookUrl 的 SearchBook 快照未继承批次前项 future 字段的问题；按输入顺序合并 raw JSON、最后快照覆盖已知字段，并新增 Android Room 回归测试源码；未执行。
- **0755：** SearchBook typed row 已存在但 raw extension 缺失时拒绝继续执行可能有损的快照覆盖；新增 DAO 查询和 Android Room 回归测试源码，未执行。
- **0756：** Book/Chapter/SearchBook 读取与 Book/TOC 更新、BookSource catalog 读写全面检查 raw extension 完整性；缺失时 fail-closed，新增 Android Room 回归测试源码，未执行。
- **0757：** 四类 raw JSON 解码后核对身份字段与 Room 行主键；空/非法内容及身份错配均 fail-closed，新增 Android Room 回归测试源码，未执行。
- **0758：** BookSource 启用/删除/catalog 读写校验 typed/raw 已知列一致性；缺失/错配时拒绝操作，并恢复仅剩 AtomicFile .bak 的旧迁移数据；新增 Android Room 回归测试源码，未执行。
- **0759：** Book、BookChapter、SearchBook 读写扩展 typed/raw 全部已知列投影一致性校验；BookSource 写入事务内二次校验；新增三类模型已知字段错配及 AtomicFile 损坏输入重试 Android Room 测试源码，未执行。
- **0760：** BookSource setEnabled 的 typed/raw 读取、校验、状态变更和保存并入同一 Room transaction；catalog 双表集合/投影校验读取固定在同一只读事务快照；新增状态切换保留元数据/future 字段、AtomicFile 迁移幂等/重复 sourceId 处理 Android Room 测试源码，未执行。
- **0761：** 修复 INITIAL_GSON 无类型数字转换 Double 回退路径引用未定义局部变量；增加超出 Double 精确整数范围的 Long 精度回归夹具，未执行。
- **0762：** 修复 SearchBook 同批重复项空 rawJson 导致跳过 Room 旧 raw extension 校验/读取的问题；新增 future 字段保留及重复批次 fail-closed Android Room 测试，未执行。
- **0763：** 对照固定上游 BookType.text=8，新增四类模型默认值契约测试；未执行。
- **0764：** 新增 Book 删除前 typed/raw 全字段及全部 Chapter raw 完整性校验，缺失/错配时 fail-closed；新增 Android Room 回归测试源码，未执行。
- **0765：** SearchBook 过期清理前全量验证待删 raw 扩展和已知字段投影，避免损坏数据随级联静默删除；测试未执行。
- **0766：** BookSource 删除前验证全部 SearchBook 子记录 raw 扩展，避免来源级联删除不完整快照；测试未执行。
- **0767：** pre-Room 备份改为仅在 legacy JSON/模型校验成功后创建，损坏输入可修复重试；测试未执行。
- **0768：** 新增迁移 Room 写入故障注入测试，核对 typed/raw/marker 回滚和 digest 重试；测试未执行。
- **0769：** legacy 迁移已有来源改用 UPDATE，避免 REPLACE 触发 SearchBook 外键级联，并保留两侧未知字段；测试未执行。
- **0770：** marker 写入前读回核验每条 migrated typed/raw 记录，SQLite trigger 故障注入覆盖错配回滚与重试；测试未执行。
- **0771：** Book 同名作者身份替换触发 REPLACE 前校验旧章节 typed/raw 完整性，避免损坏 TOC 随级联被静默清除；新增缺失/错配拒绝和正常替换测试源码，未执行。
- **0772：** 修复重复 sourceId 同批导入时前序未知字段被最终快照覆盖丢失；按输入顺序累积 future 字段，最后快照胜出已知字段；新增 Android Room 测试源码，未执行。
- **0773：** 补齐固定上游 INITIAL_GSON primitive coercion 测试源码（primitive→String、数值 Int 截断、非数值 Int→null），未执行。
- **0774：** 补齐 omitted/explicit null 默认值与原始 wire 文本保留测试源码，未执行。
- **0775–0777：** 补齐六类规则 primitive coercion/null、ReadConfig LocalDate 和 BookSource 全字段默认值契约测试源码，未执行。
- **0778：** 对齐 pinned BookType bit flags/union mask 与 BookSourceType 分类常量，新增回归测试源码，未执行。
- **0779–0780：** 补齐四类模型默认值/Book runtime ReadConfig fallback 和模型- Room 持久字段集合反射守卫测试源码，未执行。
- **0781：** 补齐六类 BookSource rule 空对象默认值契约测试源码，未执行。
- **0782：** 修复嵌套 transient rawJson 被误判为 typed/raw 业务字段分歧，新增 Android Room 回归源码，未执行。
- **0783：** 四类模型/Room mapper 双向逐字段值映射契约测试源码，未执行。
- **0784：** 文件数据库 close/reopen 的 ReadConfig/ParagraphAnchor/BookSource rule future 字段保留测试源码，未执行。
- **0785–0786：** 六类 Room rule converter legacy string wire 保留/编辑与 malformed/wrong-root 矩阵源码，未执行。
- **0787–0788：** ReadConfig Room converter 精确原文、嵌套 future 字段编辑保留及错误输入矩阵源码，未执行。
- **0789：** Android Room BookSource legacy string rule 读/写/覆盖/导出集成测试源码，未执行。
- **0790：** 修正 0782 嵌套 transient rawJson 比较只归一化 Entity 侧的遗漏；Book/BookSource 两侧同时归一化，未执行。
- **0791–0792：** 新增 SearchBook 批量写入与 BookSource 批量导入的 SQLite trigger 故障注入回滚测试源码，验证 typed/raw 双表原子性；未执行。
- **0793：** 新增 BookSource `setEnabled` typed UPDATE 成功后 raw 扩展 INSERT 失败的 SQLite trigger 回滚测试源码，未执行。
- **0794–0795：** 修复并增加六类 Room rule legacy JSON-string 内层解码契约；模型测试源码未执行。
- **0796–0797：** 增加 Book 保存、Book+TOC 替换的 SQLite typed/raw 中途失败回滚测试源码；未执行。
- **0798–0800：** 对齐 pinned Gson Map 数字/Rule primitive 行为，修复无父 rawJson 时嵌套 future 字段丢失；新增模型回归源码，未执行。
- **0801–0802：** 修复 OkHttpSourceRequestClient 返回类型编译错误并新增 503→200 重试测试源码；修复后未重编译/执行。
- **0803：** 新增固定上游六类 Rule 模型持久字段集合守卫测试源码；静态字段对照已完成，测试未执行。
- **0804：** 新增六类 Rule 模型字段 Java 类型守卫测试源码；静态类型对照已完成，测试未执行。
- **重要失败证据：** [Run #5790](https://github.com/xkszds/badcat-legado-client/actions/runs/48499839177)（Actions ID `48499839177`，HEAD `03f43af8e21ba631f9f3a7843eaa14d1f419b81e`）失败于 `:integration-contract:compileKotlin`，`OkHttpSourceRequestClient.kt:57`：expected `EngineResult<SourceHttpResponse>`, actual `Any`。该 run 在 compile 阶段失败，contract tests、Rhino tests、APK assemble/upload 和 live probes 均 skipped；没有 APK artifact。0801 已提交修复，但尚未验证。

## 重要 CI 证据

- [Run #5362](https://github.com/xkszds/badcat-legado-client/actions/runs/48439854707)：`app:compileDebugKotlin` 失败；该运行还包含 APK assemble/live-source probes，不作为第一层专用验证。后续代码修正尚未重跑，因此当前没有新的 CI 通过证据。
- 已取消的历史 Actions 运行不保留在必读简表；需要追查时再按具体提交查询原始记录。

当前 Stage 1 专用验证已真实执行 Gradle/KSP/schema export 与测试；以最近 Actions 报告为准，不再沿用旧的“全部未执行/无 schema”概述。Run #30 的 Android Instrumentation 为 65 项、64 通过、1 失败；失败根因为无父级 rawJson 的类型化 ReadConfig 编辑被 Room 旧值覆盖，已由提交 8b4d32b 修正。集成/JVM、Rhino 固定依赖校验、KSP/schema export、Android Instrumentation Kotlin 编译均成功；修复后的专用测试结果待检查。第一阶段仍 PARTIAL / NOT VERIFIED。

## 记录规则（今后）

- 本文件只维护：第三类覆盖范围、用途、最新登记号、当前状态和当前未完成项。
- 不再新增逐 CI 长篇历史分册，不复制完整 Run ID、Job/Step 日志或 commit 列表。
- 真正验证时，以 GitHub Actions 原始运行页面、日志、测试报告和 artifact 为证据；仅在当前任务记录必要的 Run URL、结论和它验证的功能。
- 每次只记录“验证了什么、结果如何、仍缺什么”；源码存在、CI job 成功、APK assemble 成功均不自动等于真实书源端到端通过。
- 历史编号、Actions Run ID、Commit SHA 是不同标识，不混用。

- **0805：** 新增固定上游六类核心投影 Java 字段类型守卫，区分 primitive/nullable boxed 类型，检查嵌套模型字段，并校验 ReadConfig.manualReplaceRuleIds 的 Long 泛型参数；静态源码对照完成，测试未执行。

- **0806：** 新增 transient rawJson 不泄漏到上游 wire JSON 的序列化边界测试，并核对 ParagraphAnchor 固定三字段 wire shape；测试源码未执行。


- **0807：** 为 Room 中的 Book、BookChapter、SearchBook 增加一致事务快照的无损 JSON 导出；导出前校验 typed/raw 身份和已知字段投影，缺失/错配拒绝导出。新增两项 Android Instrumentation 测试源码，尚未执行。

- **0808：** Book/BookChapter/SearchBook JSON 导入入口补齐；Book 数组导入在单一 Room 事务内执行，Book+TOC 导入保持父子快照原子性，SearchBook 导入复用批量合并逻辑。新增 future 字段导入/导出往返、TOC 错误归属拒绝及 Book 批量写入失败回滚 Android Instrumentation 测试源码，未执行。

- **0809：** 新增 Book+TOC 一致快照导出：一个 Room transaction 读取并校验父 Book 和所有 Chapter typed/raw，再分别输出原生 wire JSON；避免分开导出跨事务混合。增加 future 字段和缺失 Book fail-closed 回归源码，未执行。
- **0810：** 新增四类模型完整快照导出：单一 Room transaction 校验 BookSource、Book、BookChapter、SearchBook 的 typed/raw 身份集合及已知字段投影，输出四种原生 JSON 数组并保留 future 字段；新增 Instrumentation 回归源码，覆盖四类 future 字段与每类 raw extension 缺失拒绝，尚未执行。
- **0811：** 修复 BookSource raw DAO 全量扫描隐藏孤立行；Book/Chapter/SearchBook 读取、导出与目标身份写入增加 typed/raw 身份集合检查；新增 JVM/Android 故障注入回归源码，未执行。


- **0812：** BookSource 删除前全量校验 SearchBook typed/raw 身份集合和已知字段投影；新增孤立 raw 行阻止删除的 Android Room 回归源码，未执行。此登记不是 CI 运行或通过结果。

- **0813：** 修复 Book/BookSource 删除对 raw-only 孤立扩展返回静默 no-op 的问题；新增删除拒绝回归源码，尚未执行，不代表 CI 通过。

- **0814：** 为已存在书源的覆盖导入增加 SearchBook typed/raw 完整性门禁，防止 Room REPLACE 级联时遗留/丢失损坏 raw 扩展；新增 Instrumentation 回归源码，未执行，不是 CI 通过结果。

- **0815：** 修正 BookSource 删除前 SearchBook 完整性门禁的作用范围：只校验当前来源将被级联删除的 typed/raw 子记录，并识别当前来源 raw-only orphan；其他来源的 raw-only 孤立行不再无故阻断。回归测试源码已补充，尚未执行；此登记不是 CI 运行或通过结果。

- **0816：** 补齐 BookSource 父行缺失时的孤儿 SearchBook 子记录保护；typed/raw 子记录仍存在时删除拒绝，测试源码未执行。此登记不是 CI 运行或通过结果。

- **0817：** BookSource 覆盖导入前的 SearchBook typed/raw 完整性门禁改为只校验本批次实际被覆盖的来源；新增其他来源 raw-only orphan 不阻断导入的回归源码，未执行。此登记不是 CI 运行或通过结果。

- **0818：** BookSource typed/raw 缺失任一侧均拒绝导入/迁移，避免 raw-only orphan 被静默重新挂接；新增 legacy migration 故障注入源码。修正来源覆盖测试，在 FK 恢复后验证真实级联删除与跨来源 orphan 保留。测试未执行；不是 CI 运行或通过结果。

- **0819：** BookSource 新父行创建前，批量检查该来源是否已有 orphan SearchBook typed/raw 子记录；普通导入和 AtomicFile migration 均拒绝隐式重新挂接。新增两项故障注入测试源码，尚未执行；此登记不是 CI 运行或通过结果。

- **0822：** 修复 SearchBook 过期清理漏检 raw-only orphan：删除前全量校验 typed/raw 身份集合与已知字段投影；新增 FK bypass Android Instrumentation 测试源码，未执行。该登记不是 CI 运行或通过结果。
- **0823：** 修复 AtomicFile legacy migration 重复 sourceId 丢失前序 future fields；按输入顺序合并未知字段，最后快照覆盖已知字段。扩展现有 Instrumentation 测试源码，未执行；不是 CI 运行或通过结果。


- **0824（源码登记，不是 CI 运行）：** 完整四模型快照导出增加 Chapter 必须引用现存 Book、SearchBook 必须引用现存 BookSource 的父子完整性门禁；新增 FK 关闭注入孤儿 typed/raw 行的 Android Instrumentation 测试源码，尚未执行。当前仍无该修复的 CI/Gradle 验证结果。

- **0825（源码登记，不是 CI 运行）：** 孤儿 Chapter/SearchBook 的父项存在性校验从完整快照导出扩展至单项读取与导出入口；Instrumentation 测试源码已扩展但未执行，无新增 CI 通过证据。

- **0826（源码登记，不是 CI 运行）：** 换源替换的 previousBookUrl 父项缺失时，孤儿 Chapter typed/raw 行现阻断替换；已有 Android Instrumentation 方法扩展了故障注入断言，未执行。无新增 CI 通过证据。


- **0827（源码登记，不是 CI 运行）：** 固定上游 Book/BookChapter/SearchBook 的 equals/hashCode 身份分别为 `bookUrl` / `url` / `bookUrl`；SearchBook 同时按 `originOrder` 降序实现 Comparable。本地模型投影已补齐这些行为并新增契约测试。模型契约源码共 59 项；本轮未执行 Gradle 测试，无新增 CI 通过证据。

- **0833（源码审计，不是 CI 运行）：** 固定上游四实体持久字段名集合与本地投影静态匹配（33/34/17/18）；KSP schemaLocation 与 Room exportSchema 已配置，但尚无 `app/schemas` 实际生成产物。未运行测试，无 CI 通过证据。

- **0834（源码/文档审计，不是 CI 运行）：** 复核第一阶段模型/Room 测试源码和 KSP 配置，确认模型契约 59 项、Room JVM 15 项、Android Room Instrumentation 58 项仍未执行，且尚无 app/schemas 实际生成产物；Quick Start 的唯一下一步已校正为取得合规 Layer-1-only 验证路径并完成真实 schema export。未启动 Actions、未构建 APK，无新增通过证据。


- **0846（Run #30 验证与修复）：** 专用 Stage 1 Run #30 的 Android Room Instrumentation 实际运行 65 项，64 通过、1 失败、0 跳过。唯一失败 nestedTransientRawJsonDoesNotBreakRoomValidationAndParentSnapshotsStayLossless，位于 LegadoCoreRoomPersistenceTest.kt:2068；根因为 incomingWire 缺失时无条件保留 Room 旧 ReadConfig，导致类型化编辑丢失。提交 8b4d32b 修正：无 wire 快照时仅当 input.readConfig 为 null 才保留本地值。Run #30 的集成/JVM、Rhino artifact/extension 校验、KSP/schema export、Instrumentation 编译成功；修复后的专用 CI #31（ID 48661744450）已启动；前置集成/JVM、Rhino、KSP/schema export、Room JVM 已成功，Android Instrumentation Kotlin 编译正在执行。Stage 1 未完成。


- **0849（第一阶段正式验收）：** 专用 Stage 1 Run #32 attempt 2（Actions ID `48662230003`，SHA `20d20e29`）成功。已检查 artifact XML：集成契约 524/524、Room JVM 15/15、Android Room Instrumentation 65/65，均无失败/错误/跳过；固定 Rhino artifact/扩展源码校验、KSP/schema export 和 Android Instrumentation 编译成功，schema 文件存在。该运行覆盖嵌套 ReadConfig typed/raw 同步修复。第一阶段关闭，进入 AnalyzeRule / AnalyzeUrl；无 APK 构建/分发。


- **0850（第二阶段源码登记，非 CI）：** 新增固定上游 SourceRule syntax parser 与 6 项回归 fixture 源码，覆盖 mode、JS/WebJS 分段、put/get/内嵌 JS、capture refs 和 replacement suffix。未运行测试/Gradle/CI，未触发 workflow；第一阶段既有验收证据不变。
