# Legado 核心任务快速入口

> 本文件只保留当前导航、状态、边界和唯一下一步；历史过程统一留在总清单和第三类分册，避免重复维护。

## 每次必读顺序

1. `AGENTS.md`：最高优先级的持久规则、六阶段开发顺序和授权边界。
2. 本文件：当前状态、阻塞项和唯一下一步。
3. `docs/project-completion-checklist.md`：只读“快速状态摘要”和最新日期记录；历史按需查，不通读全文。
4. `03-LEGADO-RUNTIME-INDEX.md`：只读第三类范围、分册规则和当前登记状态。
5. `03-LEGADO-CI-SUMMARY.md`：只读第三类覆盖范围、用途、最新登记和当前状态；不再加载逐条历史 CI 分册。
6. 只有涉及 PoC-3 / nested AJAX 时，才读取 `docs/audits/legado-runtime-poc3-service-contract-map.md` 的相关章节（当前门槛 §21.4–§21.6、§24.8–§24.12）及对应源码/测试。

## 当前基线（2026-12-10）

- 仓库：`xkszds/badcat-legado-client`。
- 唯一开发分支：`main`。
- main 的 exact HEAD 每次开始任务时从 GitHub `refs/heads/main` 实时读取；不在长期清单里硬编码 SHA，避免清单提交后立刻过期。
- 固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。不得静默升级。
- 第三类最新登记：0833；登记范围 0601–0833，共 233 条，剩余 0 条。
- 当前开发阶段：六阶段中的第 1 阶段——官方模型与无损序列化。0729 Room 持久化已进入部分源码实施，但尚未验证，第一阶段未完成。
- 迁移边界：当前实际执行的旧数据迁移仅覆盖 `legado-book-sources.json`（AtomicFile）；Badcat 收藏/文件夹/阅读进度/书签/阅读历史仍未迁移。原版应用的 `/data/data/com.hhm.verticalsearch/` 与 `hhmss.db` 不属于本项目迁移输入，继续只读保护，不直接访问或改写。

## 六阶段开发顺序（不可跳序）

1. 官方上游模型与无损序列化：字段、默认值、nullable、未知字段、枚举/联合类型、嵌套对象及导入导出 round-trip。
2. 完整 AnalyzeRule / AnalyzeUrl：规则分派、选择器、集合/标量、变量、URL/options、脚本和替换。
3. Rhino 扩展 API、BaseSource 与 JS 生命周期：Java helper ABI、jsLib/mainJs、嵌套作用域、来源隔离、取消和执行限制。
4. 统一搜索、详情、目录、正文链：共享来源/运行时/请求上下文，分页和分阶段错误。
5. 批量正文、缓存令牌与持久化：批量加载、缓存身份/失效、持久状态、恢复和容量限制。
6. 最后才做坏坏猫 UI 集成与完整验收；保留原 UI，不用 UI 掩盖引擎缺失。

这六个是**开发阶段**，不是测试的“两层”。测试第一层包含自写功能/契约测试、固定版本 Rhino 依赖校验、受限 Rhino 宿主测试和第三类单元测试；第一层整体完成后，才进入第二层八大类完整验收。第二层仍受单独授权约束。

## 当前实施状态

- 0726：六类 BookSource Room rule converter typed round-trip、legacy JSON-string 和跨列类型拒绝测试源码已补齐；未执行。
- 0727：六类 BookSource 规则编辑后无损导出矩阵已补齐；未执行。
- 0728：完成 Room 单一数据所有者、身份键、事务和迁移边界静态审计。
- 0729：已新增独立 `LegadoCoreDatabase`（`legado-core-v1.db`，schema v1）、四实体 102 列映射、DAO、converters、raw JSON extension、Room-backed BookSource repository 和旧 AtomicFile 幂等迁移；`FileBookSourceCatalog` 已改为 Room facade。
- 0730：修复 `LegadoCoreModelStore.saveBook` 对同一 `bookUrl` 使用 REPLACE 导致章节外键级联删除的问题；同 URL 改为 Room UPDATE，仅新 URL/`(name, author)` 身份冲突沿用上游 REPLACE。扩展 Android Room 回归矩阵：更新后 TOC 保留、future Book 字段保留、Book/Chapter/SearchBook raw 扩展随父行级联清理、SearchBook 过期清理同步删除 raw 扩展；未执行。
- 0831：新增 `LegadoCoreModelStore.searchBook(bookUrl)` 单条 SearchBook 读取入口；在单一 Room transaction 中校验 typed/raw 身份集合、BookSource 父项和已知字段投影，保留 future 字段；新增 Instrumentation 测试源码，Android Room 测试源码总数 58 项，未执行。
- 0832：复核 Room/迁移 owner 边界并校正审计文档：`FileBookSourceCatalog` 已是 Room 兼容 facade，Book/Chapter/SearchBook 读取 API 已存在但尚未接入统一生产链；Badcat 收藏/文件夹/进度/书签/历史等仍未迁移。`hhmss.db` 无仓库 schema 证据，原版数据保持只读。此项为源码/文档审计，不是 CI 或测试通过。
- 0833：重新对照固定上游四个实体构造器与本地投影：BookSource 33、Book 34、BookChapter 17、SearchBook 18 个持久字段均逐项匹配；现有契约测试已覆盖字段名/类型。Room `exportSchema=true` 与 KSP `room.schemaLocation=$projectDir/schemas` 已配置，但 `app/schemas` 尚无生成文件，KSP/Room schema export 和测试仍未执行。此项为上游源码静态核对，不代表构建或测试通过。
- 0731：新增 app 层 Room 注解契约测试，直接读取四个生产实体的 `@Entity`、主键、索引、外键级联策略和 `@ColumnInfo.defaultValue`，逐项对照 pinned 上游 schema manifest；未执行。
- 0732：新增 Book+TOC 替换事务失败回滚测试，故意触发 `(bookUrl,index)` 唯一索引冲突，断言父书籍、原目录及两类 future raw JSON 均回滚保留；未执行。
- 0733：新增真实文件数据库 close/reopen 测试，覆盖 Book、BookChapter、SearchBook、BookSource 四类记录及各自 future JSON 字段跨数据库重开持久化；未执行。
- 0734：依据固定上游实际导出的 `AppDatabase/113.json`，修正 pinned Room manifest 与其单元测试中 Book 五个字符串列的 SQL 默认值为 `''`（此前误登记为空文本）；生产实体定义本身已匹配上游；未执行测试。
- 0735：继续逐项比对 schema 113，修正 pinned manifest 与测试中 `Book.origin` SQL 默认值为 `'loc_book'`（此前遗漏 SQL 字符串引号）；生产实体定义本身已匹配上游；未执行测试。
- 0736：静态脚本将 pinned manifest 与固定上游 `AppDatabase/113.json` 的四张表逐项比对，列名、affinity/nullable、主键、索引、SQL 默认值、外键六项全部匹配；这是 manifest 对照结果，不代表 Room 注解测试或 Gradle 已运行。
- 0737：扩展 app 层 Room 契约测试，检查 `LegadoCoreDatabase` 的版本、schema 导出标志及九张核心/原始 JSON/迁移表注册；并逐一检查四张 raw JSON 扩展表到其精确父实体主键的 CASCADE 外键关系。测试源码已提交，尚未执行。
- 0738：新增四实体富字段 Room mapper 往返测试，以非默认值覆盖 BookSource 六类规则、Book/ReadConfig、BookChapter、SearchBook 的字段映射和嵌套值；四份 JSON fixture 静态 JSON.parse 全部有效，Gradle 测试尚未执行。
- 0739：修复 Book/BookSource 新快照替换旧快照时丢失旧未知字段的问题：新增递归 `mergeUnknownFields`，新快照提供的已知值（含显式 null）优先，旧快照中缺失的未知顶层/嵌套字段补回；Room `saveBook`、`replaceBookAndChapters` 与书源目录 `persist`（导入/启用状态更新）均接入合并；新增 Room 书源重复导入更新回归测试。新增模型层规则字符串/对象形态与 Book/ReadConfig/ParagraphAnchor 未知字段测试，以及 Room 保存替换回归测试；测试源码未执行。
- 0740：对照固定上游 `BookSourceDao.update` 的 UPDATE 语义，修复 `setEnabled` 仍经 REPLACE 写入、导致 `searchBooks.origin` 外键级联清空搜索结果的问题。BookSource DAO 增加按 URL 查询与 `@Update`；状态切换使用 UPDATE，导入新增/覆盖仍保留上游 REPLACE 语义；新增 Android Room 回归测试验证切换启用状态后 SearchBook 与 raw JSON 保留。测试源码未执行。
- 0741：修复 BookChapter 与 SearchBook 新快照替换时旧未知字段丢失；目录替换前捕获旧章节 raw 扩展，搜索结果更新按 bookUrl 合并未知字段；新增 Android Room 回归测试，未执行。
- 0742：修复 previousBookUrl 换源/身份变更时旧章节 raw 扩展未迁移；替换前捕获目标与旧身份的章节扩展，按 (url, bookUrl) 精确匹配、按 URL 回退；新增 Android Room 回归测试，未执行。
- 0743：修复未传 previousBookUrl、但新 Book 因 (name, author) 唯一索引替换旧 Book 时章节未知字段丢失；将隐式被替换的旧 Book 纳入章节 raw 扩展候选，并按目标/显式旧身份/唯一索引冲突身份优先级回退；新增 Android Room 回归测试，未执行。
- 0744：修复父 Book 快照将 `readConfig` 显式置 null、但存储层保留旧本地配置时嵌套 future 字段丢失；当父 JSON 无可用嵌套对象时，以保留的 ReadConfig 自身 raw JSON 为合并基线；新增模型层与 Android Room 回归测试，未执行。
- 0745：补齐固定上游 `INITIAL_GSON` 的无类型 Map 转换：递归处理对象/数组/null/布尔/字符串，整数与整值小数统一转 Long，非整数转 Double，并设置 `LONG_OR_DOUBLE` 数字策略；新增嵌套 Map/数组数值语义测试源码，未执行。
- 0746：修复无修改模型 round-trip 仍将原始 JSON 重新格式化的问题；当 Gson 序列化后的已知模型字段与解码基线相同时，直接返回原始 rawJson 文本，保留空白、转义和数字字面形式；新增 pretty JSON 精确往返测试，未执行。
- 0747：修复 ReadConfig Room 列解码先 JsonElement.toString() 导致原始空白/数字字面形式提前丢失的问题；校验 JSON 后直接用原始列文本解码，新增 ReadConfig 列不修改时精确往返测试，未执行。
- 0748：修复 Book/BookChapter/SearchBook 数组元素经 JsonElement.toString() 规范化的问题，新增原始对象切片扫描与边界测试，未执行。
- 0749：修复 BookSource 数组导入丢失元素原始 JSON 文本的问题，新增原始对象切片与边界测试，未执行。
- 0750：修复快照合并 no-op 重写 incoming 原文的问题，递归合并无字段变化时保留原始文本，新增顶层/嵌套精确文本测试，未执行。
- 0751：主 BookSource codec 复用共享受限导入器并保留单对象/数组元素原始文本；新增 codec 回归测试，未执行。
- 0752：修复无类型 Map 数字转换的 Long 边界精度误判，改用 BigDecimal 精确判断，新增上下界/指数测试，未执行。
- 0753：六类 BookSource Room 规则列 converter 增加 transient rawJson 与 lossless 编码，保留未知字段和原始文本；新增规则回归测试，未执行。
- 0754：修复同批次重复 bookUrl 的 SearchBook 快照未继承批次前项未知字段的问题；新增 Android Room 回归测试，未执行。
- 0755：SearchBook typed row 存在但 raw extension 缺失时拒绝有损覆盖，新增 Android Room 回归测试，未执行。
- 0756：Book/Chapter/SearchBook 读取、Book/TOC 更新和 BookSource catalog 读写均检查 raw extension 完整性；缺失时 fail-closed，新增四组 Android Room 回归测试，未执行。
- 0757：继续校验 raw extension 内容完整性，不只检查扩展行是否存在；Book、Chapter、SearchBook、BookSource 解码后均核对 JSON 内主键与 Room 行主键一致，空/非法 JSON 由受限解码器拒绝；所有对应读取和快照更新路径均使用校验结果。新增四类身份错配 Android Room 回归测试源码，未执行。
- 0758：修复 BookSource 生命周期路径绕过双表完整性的问题：启用状态更新、删除前都必须确认 typed row 与 raw JSON 同时存在、身份一致且所有已知列投影一致；raw 缺失、身份错配、启用状态/其他已知字段分歧时拒绝状态修改和删除。旧 AtomicFile 迁移改为识别仅剩 .bak 的中断写入并让 AtomicFile.openRead 恢复最后提交版本；新增状态/删除完整性与 .bak 恢复 Android Room 回归测试源码，未执行。
- 0759：将 typed/raw 已知字段投影一致性校验扩展到 Book、BookChapter、SearchBook 的读取和覆盖路径；TOC 替换前逐条核对旧章节 typed/raw；BookSource 导入/状态写入在 Room 事务内再次核验旧 typed/raw 投影，缩小并发写入窗口。新增 Android Room 回归测试覆盖三类模型已知字段分歧的读取、Book/SearchBook 覆盖及 TOC 替换拒绝；新增旧书源迁移损坏 JSON 失败后修复重试、失败不写 marker/不部分导入测试源码，未执行。
- 0760：修复 BookSource setEnabled 事务外读取旧快照、再进入写事务的竞态：现在在同一 Room transaction 内读取 typed/raw、校验一致性、仅修改 enabled 并写回；抽出 persistInTransaction 避免嵌套写事务。catalog validatedRawSources 将 typed/raw 集合读取、身份与全字段投影校验放进单一只读事务快照。新增状态切换保留当前元数据及 future JSON 字段的 Android Room 测试源码；新增 AtomicFile 迁移重复执行不覆盖 Room 后续编辑、重复 sourceId 按最后快照胜出且 marker 计数去重的测试源码，未执行。
- 0761：修复固定上游 INITIAL_GSON 无类型数字转换中 `number` 局部变量未定义的源码缺陷，恢复原始 Number 的 Double 回退路径；扩展 Long 精度测试，覆盖超过 IEEE-754 精确整数范围的 `9007199254740993` 与整值小数字面形式。测试未执行。
- 0762：修复同批 SearchBook 重复项中前项 `rawJson` 为空字符串时，被误当作有效批次快照、从而跳过 Room 旧 raw 扩展读取的问题；改为空白快照回退校验 Room typed/raw，保留已存 future 字段并避免重复项绕过 raw 缺失 fail-closed。新增 Android Room 回归测试源码，未执行。
- 0763：对照固定上游 `BookType.text=8` 与实体默认值，补齐 Book、BookChapter、SearchBook、ReadConfig 的缺省字段契约测试；明确 Book 的 SQL 列默认值 0 与 Kotlin 模型 `type=8` 是不同语义，不误改上游默认值。测试未执行。
- 0764：新增 `LegadoCoreModelStore.deleteBook` 安全删除入口：同一 Room transaction 内先校验 Book typed/raw 完整性，再核对全部 Chapter typed/raw 身份集合及已知字段投影，只有完整一致才执行 FK cascade；缺失或错配时拒绝删除。新增 Android Room 测试覆盖缺 raw、字段分歧、正常级联清理，未执行。
- 0765：修复过期 SearchBook 清理直接按时间删除 typed 行、未校验 raw 扩展的问题；新增 `olderThan` 预查询，在同一 Room transaction 内先逐条校验待清理 SearchBook 的 raw 身份和全部已知字段，再执行级联删除。新增多条记录测试覆盖缺失 raw、typed/raw 分歧时整批不删除，以及修复后 typed/raw 同步清理，未执行。
- 0766：修复 BookSource 删除只校验书源本身、未校验其外键级联的 SearchBook 子记录的问题；删除前在同一事务内遍历该来源全部 SearchBook，校验 raw 存在、身份及已知字段投影一致后才允许来源级联删除。新增 Android Room 测试覆盖依赖 raw 缺失/错配时拒删，以及完整数据时正常级联清理，未执行。
- 0767：修复旧书源迁移在 JSON 解码/模型校验之前就写入一次性 pre-Room 备份的问题。现在先完成完整解码、重复 sourceId 收敛和 BookSource codec/model 解码验证，再创建备份；损坏输入不会占用唯一备份槽，修复后的有效源文件可以被完整保留。新增损坏输入修复重试测试，未执行。
- 0768：补齐迁移在 Room 写事务失败时的崩溃窗口测试：用 SQLite 触发器注入父表插入失败，验证有效原文件备份已持久化、BookSource typed/raw 行和 migration marker 全部回滚；移除故障后重试成功，并核对 marker SHA-256 与原始字节及去重计数。测试未执行。
- 0769：修复旧书源迁移对已存在 Room 书源使用 REPLACE 的潜在外键级联风险；迁移现在复用事务内 `persistInTransaction(replaceExisting=false)`，已有来源使用 UPDATE，并合并已有/旧文件 future 字段，避免级联删除关联 SearchBook。新增已有书源带 SearchBook 子记录的迁移回归测试，未执行。
- 0770：补上 migration marker 提交前的读回校验：在同一 Room transaction 内逐个重新读取迁入的 BookSource typed row 与 raw extension，校验身份及所有已知字段投影一致后才写 marker；任何一条缺失/错配都会回滚整个迁移。新增 SQLite AFTER INSERT 故障注入测试，验证 raw 被篡改时 typed/raw/marker 全部回滚，移除故障后可重试成功，未执行。
- 0771：修复 Book 以不同 bookUrl、相同 (name, author) 执行上游 REPLACE 时未预校验旧 TOC 的问题；现在同一 Room 事务内先核对旧章节 typed/raw 身份集合和所有已知字段投影，缺失/错配时 fail-closed；新增缺 raw、raw 已知字段分歧及正常 REPLACE 级联语义测试源码，未执行。
- 0772：修复一次 importJson 内重复 sourceId 在最终去重前直接覆盖、导致较早快照中的未知字段丢失的问题；按输入顺序递归合并未知字段，最后快照仍决定已知字段；新增重复来源导入测试源码，未执行。
- 0773：新增固定上游 INITIAL_GSON primitive coercion 契约测试，覆盖数字/布尔转 String、对象转 JSON 文本、数值 Int 截断和非数值 Int 回退 null；未执行。
- 0774：新增 omitted 与 explicit null 差异测试，覆盖 BookSource.enabledCookieJar 默认 true 与显式 null，并验证 Book 显式 null 的原始 wire 文本保留；未执行。
- 0775：补齐六类 BookSource rule adapter 的 primitive→String、Int 截断及显式 null 契约测试；未执行。
- 0776：补齐 ReadConfig.startDate 的 ISO 字符串/旧对象/非法日期解码及 ISO 导出契约测试；未执行。
- 0777：补齐 BookSource 全部构造字段缺省值矩阵测试；未执行。
- 0778：新增固定上游 BookType bit flags/union mask 与 BookSourceType 独立类别常量，覆盖多类型组合、状态位排除和数字兼容测试；未执行。
- 0779：补齐 Book、BookChapter、SearchBook、ReadConfig 构造默认值矩阵，覆盖 Book 的本地来源标识、文本类型默认值，以及 `effectiveReadConfig()` 与 ReadConfig 自身默认值的区别；新增固定上游 `loc_book` / `webDav::` 标识常量；未执行。
- 0780：新增 mapper field inventory 守卫测试，反射比对四类固定上游模型与 Room entity 的持久字段集合，防止上游模型新增字段而 mapper/Room 列遗漏；未执行。
- 0781：新增六类 BookSource rule 空对象默认值测试，逐一核对 Explore/Search/BookInfo/TOC/Content/Review 默认字段，尤其 Review.enabled=false 与 Content.maxBatchSize=null；未执行。
- 0782：修复 Room typed/raw 一致性检查把嵌套规则/ReadConfig 的 transient `rawJson` 当成业务字段比较，导致等价快照被误拒绝；比较时只归一化 transient 元数据，不改业务字段；新增 Android Room 回归测试，未执行。
- 0783：将四类 mapper 的字段守卫升级为双向逐字段值断言，实际验证 BookSource/Book/Chapter/SearchBook 每个持久字段在 mapper 与 projection 中传递一致；未执行。
- 0784：新增文件型 Room 数据库 close/reopen 测试，覆盖 ReadConfig/ParagraphAnchor 与六类规则中的嵌套 future 字段，修改已知字段后验证未知字段仍保留；未执行。
- 0785：补齐六类 Room 规则列 converter 的 legacy JSON-string 输入矩阵，逐项验证空白/转义原文精确保留、无修改写回原文及编辑已知字段后保留嵌套 future 字段；未执行。
- 0786：补齐六类规则列 converter 对损坏 JSON、数组、数字、布尔、字符串根和 JSON null 的拒绝矩阵；未执行。
- 0787：补齐 ReadConfig Room converter 的空白/格式化 JSON 精确往返，以及修改 dailyChapters/ParagraphAnchor 后保留两层 future 字段测试；未执行。
- 0788：补齐 ReadConfig Room converter 的 null、JSON null、损坏 JSON、数组、数字、布尔和字符串根输入矩阵；未执行。
- 0789：新增 Android Room 端到端回归：legacy JSON-string 规则经 Room 写入/读取、书源覆盖编辑和导出后，已知字段更新、规则嵌套及父级 future 字段均保留；未执行。
- 0790：复核 0782 的嵌套 transient rawJson 归一化后发现只清理了 Room Entity 一侧，mapper 从原始父 JSON 解码得到的模型侧 rawJson 仍参与相等比较；现对 Book/BookSource 两侧同时归一化，再比较全部业务字段。0789 legacy JSON-string Room 闭环回归覆盖该路径；未执行。
- 0791：新增 SearchBook 批量写入故障注入回归：先有一条既存 typed/raw 快照，再在同一批次更新它并插入触发 SQLite ABORT 的第二条；验证事务回滚恢复旧已知字段、旧 future 字段及 raw 扩展，且失败记录两表均不存在；未执行。
- 0792：新增 BookSource 批量导入故障注入回归：先有既存来源，再同批更新该来源并插入触发 SQLite ABORT 的第二来源；验证 import 返回 Failure，首条来源 typed/raw 更新整体回滚、原始 future 字段不丢失，失败来源两表均不存在；未执行。
- 0793：新增 BookSource setEnabled 事务故障注入回归：让 typed UPDATE 成功后 raw 扩展 INSERT 触发 SQLite ABORT，验证接口返回 Failure，enabled 状态、typed 行和原始 future 字段整体回滚；未执行。
- 0794：修复六类 BookSource Room 规则列的 legacy JSON-string 解码缺陷：解析器已提取内层 JSON 文本，却仍把外层 JSON 字符串传给 Gson，导致合法旧格式被解码为 null；现统一用内层原文解码，仍保留精确 rawJson 和 malformed fail-closed 行为。
- 0795：新增 pinned model contract 回归，直接覆盖六类规则列 legacy JSON-string 解包、内层原文精确保留和损坏内层 JSON fail-closed；未执行。
- 0796：新增 Book `saveBook` 故障注入回归，在 typed UPDATE 后让 raw 扩展写入失败，验证旧模型字段和 future raw 字段整体回滚；未执行。
- 0797：新增 Book+TOC 替换故障注入回归，在父书/新章节 typed 写入及旧目录删除后让 chapter raw 写入失败，验证父书、旧 TOC 和两层 future 字段整体恢复；未执行。
- 0798：修正无类型 Map 数字转换，严格复刻固定上游 `MapDeserializerDoubleAsIntFix` 的 `ceil(Double) == Long.toDouble()` 判断；新增近整数舍入与指数下溢边界回归，未执行。
- 0799：修正规则 adapter 对 JSON primitive 的分派，按上游对所有 primitive 调用 `INITIAL_GSON.fromJson(asString, Rule)`；数值/布尔 primitive 在 BookSource 整体解码时失败，Room 列 converter 仍按上游失败回落 null；新增模型边界测试，未执行。
- 0800：修复父模型自身没有 rawJson、但嵌套规则/ReadConfig 带有原始快照时，Gson 序列化会丢弃嵌套 future 字段的问题；新增 BookSource 规则与 Book ReadConfig 回归，未执行。
- 0801：修复 `OkHttpSourceRequestClient.execute` 重试循环导致 `try` 表达式推断为 `Any` 的编译错误：先保存最新响应，重试结束后显式返回 `EngineResult.Success`；保持重试次数与 HTTP 状态策略不变。
- 0802：新增本地 HTTP server 回归，先返回 503、重试后返回 200，断言请求两次且结果为 Success；测试源码尚未执行。
- 0803：静态对照固定上游六类 Rule 构造器，新增字段 inventory 守卫，逐一锁定 Explore/Search/BookInfo/TOC/Content/Review 的持久字段集合，防止上游字段变更后投影模型静默漏字段；测试源码尚未执行。
- 0804：增加六类 Rule 字段 Java 类型守卫：四类规则全部 String，Content.maxBatchSize 为 nullable Integer，Review.enabled 为 primitive boolean；防止字段名相同但类型偏差破坏 Gson/Room 契约；测试源码尚未执行。
- 0729 测试源码覆盖 schema/字段、mapper、raw JSON、FK cascade、迁移重试/损坏恢复和事务回滚；这些测试**尚未运行**。KSP/Gradle 编译、Room schema 实际导出、DAO/迁移测试均未执行；pinned manifest 与上游 schema 113 的静态逐项对照已完成。
- Book/BookChapter/SearchBook DAO 尚未接入 search/detail/TOC 生产读写链。Badcat 收藏、文件夹、像素进度、书签、历史、Cookie/session/script KV 和章节正文 cache 不在本次迁移范围。
- Run #5362（Actions Run ID `48439854707`）曾在 `app:compileDebugKotlin` 失败；修复后尚未重跑，不能作为通过证据。
- Rhino nested AJAX 的 Gate #1–#6 均未完成验证；Gate #4 request-policy roots parity 仍有差距；PoC-3 为 NOT APPROVED；生产 nested `java.ajax` 保持 fail-closed。

## 不可越过的边界

- 原版 APK、原版应用数据只读；新客户端独立包名、签名和数据目录，不覆盖原应用。
- 优先 GitHub；不把低内存服务器作为主构建环境。
- 未经用户明确授权：不启动/重跑/取消 CI，不修改 workflow，不构建或交付 APK，不做大规模真实书源验收，不进入第二层八大类验收。
- 先规划再成组修改；提交前核对 diff、文件路径、序号和引用。源码/测试存在不等于验证通过。
- 每次任务结束记录：修改内容、文件、实际验证证据、CI 状态、未解决问题和唯一下一步。

## 唯一下一步

继续第一阶段。0811 已修复 BookSource raw DAO 全量查询隐藏孤立扩展行的问题，并将 Book/Chapter/SearchBook 的读、导出和目标身份写入路径补齐 raw-only orphan 检查；新增 BookSource 与其余三类模型的孤立 raw 行故障注入测试源码，尚未执行。0798–0800 已对齐 pinned Gson Map 数字/Rule primitive 行为，并修复新父模型无 rawJson 时嵌套 future 字段丢失；0801–0802 修复当前 CI 编译阻塞并补充 HTTP 重试回归。当前第一阶段模型/序列化源码与回归已进一步补齐（0803 六类 Rule 字段集合守卫、0804 六类 Rule 字段类型守卫、0805 六类核心模型字段类型与 List<Long> 泛型守卫、0806 rawJson wire 隔离及 ParagraphAnchor 固定 wire shape），模型契约测试源码共 58 项，均未执行；0807 新增 3 个 Room 无损导出入口及 2 项 Instrumentation 测试源码；0808 新增 Book/Book+TOC/SearchBook JSON 导入入口和 2 项原子性/回滚 Instrumentation 测试源码；0809 新增同一 Room 事务快照导出 Book+TOC 的配对接口及快照一致性回归源码；0810 新增四类模型统一事务快照导出接口及 future 字段回归源码；0811 修复 BookSource raw 全量 DAO 查询通过 INNER JOIN 隐藏孤立扩展行的问题，并将 Book/Chapter/SearchBook 读、导出和对应写入路径补齐 typed/raw 身份集合检查，新增孤立 raw 行故障注入回归源码，均尚未执行；但仍未完成验收：Run #5790（Actions ID `48499839177`）在 `:integration-contract:compileKotlin` 失败，错误位于 `OkHttpSourceRequestClient.kt:57`（期望 `EngineResult<SourceHttpResponse>`，推断 `Any`）；已在 0801 修复源码，但修复后尚未重新编译。该 workflow 后续模型测试、Rhino 测试、APK assemble 和 live probes 均跳过；未产出 APK。Room Instrumentation（当前 48 项源码）、Room JVM 契约测试（15 项源码）、KSP/Room schema export 仍未执行，`app/schemas` 不存在。后续必须先获得第一层专用测试执行授权/环境；当前唯一 workflow 是完整 Android build + live probes，未经明确授权不重跑。未经授权不修改 workflow、不构建 APK、不进入第二层验收。

## 历史记录规则

- 当前状态只在本文件维护；完整过程写入 `docs/project-completion-checklist.md` 的日期日志。
- 第三类只保留简明用途、覆盖范围、最新任务和当前状态；不再创建逐 CI 历史分册。
- 第三类纳入序号、原始 CI 编号、GitHub Actions Run ID、Commit SHA 各自独立，不混用。
- CI 结论只记录当前任务实际验证的功能与结果，并链接必要的 Actions 原始记录；源码存在、编译成功或单一 JVM 测试成功都不能代替端到端验收。
- 已取消的历史 CI 不再保留在必读清单；只保留对当前决策重要的 CI 通过/失败证据和仍未解决的结果。

- 0805：新增固定上游 BookSource、Book、BookChapter、SearchBook、ReadConfig、ParagraphAnchor 六类核心投影的 Java 持久字段类型守卫；同时校验 ReadConfig.manualReplaceRuleIds 的 List<Long> 泛型元素类型，防止 nullable 装箱类型、数值宽度、嵌套模型类型或集合元素类型漂移。对照固定上游构造属性静态核验完成；测试源码尚未执行，Gradle/KSP/Room schema export 仍未验证。
- 0806：新增新建模型序列化边界测试，确认 BookSource/Book/Rule/ReadConfig 的 transient rawJson 快照不会泄漏到上游 JSON 字段；ParagraphAnchor 只输出固定的 chapterUrl/itemId/chapterPosition 三个业务字段，同时已知业务字段正常输出、嵌套 future 字段继续保留；测试源码尚未执行。
- 0807：为 Room 持久化 Book、BookChapter、SearchBook 增加同一事务快照下的无损 JSON 导出入口；每条记录导出前校验 typed row 与 raw JSON 扩展的身份及已知字段一致性，缺失/错配时 fail-closed。新增导出与 future 字段保留、缺失 raw 扩展拒绝导出的 Android Instrumentation 测试源码；尚未执行。
- 0808：为 Book/BookChapter/SearchBook 补齐 JSON 导入入口：Book 对象/数组批量导入在单一 Room 事务内写入；Book+TOC JSON 快照复用原子替换路径；SearchBook JSON 导入复用批量未知字段合并路径。新增导入-导出 future 字段往返、TOC 所属书籍错配拒绝、Book 批量中途写入失败整体回滚的 Android Instrumentation 测试源码；尚未执行。
- 0809：新增 `exportBookSnapshotJson(bookUrl)`，在同一个 Room transaction 中读取并校验 Book 与全部 Chapter typed/raw 对，再分别生成保持上游原生 wire shape 的 Book JSON 和 Chapter 数组 JSON，避免调用方先后调用两个独立导出方法时遇到并发目录刷新造成混合快照。补充 future 字段、父子导出和不存在 Book fail-closed 测试源码；尚未执行。
- 0810：新增 `exportCompleteSnapshotJson()`，在一个 Room transaction 内导出 BookSource、Book、BookChapter、SearchBook 四类完整模型快照；逐表校验 typed/raw 身份集合和已知字段投影，保留 future 字段，四类 raw extension 任一缺失都会拒绝导出。新增四类 future 字段与缺失扩展回归源码，尚未执行。
- 0811：修复 BookSource raw DAO 全量查询使用 INNER JOIN 导致孤立 raw 行被隐藏的问题；改为独立全表扫描，并按 typed 书源排序恢复目录顺序。新增 Book/Chapter/SearchBook 全量 typed/raw 身份集校验，覆盖读取、导出和目标身份写入，raw-only 孤立记录不再被静默忽略或覆盖。新增 JVM DAO 查询契约和 Android SQLite 外键关闭后的孤立 raw 行故障注入测试源码；未执行。


- 0812：书源删除前改为全量核对 SearchBook typed/raw 身份集合及已知字段投影，避免 `bySource()` 漏掉 raw-only orphan；扩展 Android Room 故障注入回归，确认删除失败且书源/搜索记录保留。测试源码尚未执行。

- 0813：修复 Book 与 BookSource 删除入口在 typed 父行缺失时直接返回 false、从而掩盖 raw-only 孤立扩展的问题；现在只有父行、raw 扩展和关联章节均不存在才视为幂等无操作。扩展 Android 故障注入测试覆盖孤立 Book raw 与 BookSource raw 删除拒绝及记录保留；测试源码未执行。

- **0814：** 书源覆盖导入前增加 SearchBook typed/raw 全量一致性门禁，防止 Room REPLACE 级联删除搜索结果时遗留 raw-only 扩展；新增现有 Instrumentation 用例断言损坏快照时拒绝覆盖并保留原书源/搜索数据。测试源码未执行。

- 0815：修正 BookSource 删除时 SearchBook raw 完整性校验范围。只校验该来源实际级联删除的 typed/raw 子记录，并识别属于该来源的 raw-only 孤立记录；其他来源的有效 raw-only 孤立记录不再无故阻断本次删除。新增目标来源 orphan 拒删、无关来源 orphan 不阻断及级联保留测试源码；未执行。

- 0816：继续修复 BookSource 删除边界：typed BookSource 父行和 raw 扩展均缺失时，不再忽略仍指向该来源的 SearchBook typed/raw 子记录；只有父行、raw 扩展及所有子记录都不存在时才允许幂等 no-op。新增缺父来源但仍有搜索子记录时拒绝删除测试；未执行。

- 0817：将 BookSource 覆盖导入/REPLACE 的 SearchBook cascade 完整性检查也改为仅校验本批次实际覆盖的来源；避免其他来源的孤立 raw 快照阻断无关来源导入。复用 0815/0816 的来源归属识别、typed/raw identity 与投影校验；新增无关 orphan 不阻断目标来源覆盖的回归源码，未执行。

- 0818：修复 BookSource 导入/迁移的 typed/raw 孤立身份边界：`persistInTransaction` 现在要求 BookSource typed parent 与 raw extension 同时存在或同时不存在；raw-only orphan 不再被迁移或导入路径悄悄重新挂接/覆盖。新增 AtomicFile legacy migration 故障注入测试，验证迁移失败、不创建 typed parent、不改写原 raw JSON、marker 不提交；同时修正 0817 替换测试，恢复 SQLite FK 后验证真实 REPLACE cascade，并确认无关来源 raw-only orphan 保留。Android Instrumentation 源码总数 53；未执行。

- 0819：修复新增 BookSource 父记录会意外重新挂接历史孤儿 SearchBook 子记录的风险。无论普通导入还是 AtomicFile 迁移，创建缺失父来源前都检查该来源 typed/raw SearchBook 子记录；存在子记录则 fail-closed。新增导入与迁移两项 FK bypass 故障注入回归测试；批量新来源检查合并为一次 typed/raw 扫描，避免大批导入重复扫描。Android Instrumentation 源码总数 51；未执行。

- 0820：`replaceBookAndChapters(previousBookUrl=...)` 现在检查显式旧 Book URL 的 typed parent/raw extension 双向身份一致性；raw-only 或 typed-only 的旧身份不再被静默忽略后继续换源替换。新增 Android FK bypass/缺 raw 故障注入回归源码；未执行。
- 0821：修复新建 Book 父记录可能重新挂接孤儿 TOC 的风险。`saveBook` 与 `replaceBookAndChapters` 在目标 Book 父行不存在时，要求目标身份下 typed Chapter 与 raw Chapter 均为空，避免外部绕过 FK 留下的孤儿目录被 metadata save 隐式接管，或被完整快照覆盖。新增 typed+raw orphan 和 raw-only orphan 两类故障注入回归源码；未执行。
- **0822：** 修复 SearchBook 过期清理只检查 `olderThan()` 返回的 typed 行、漏检时间字段不可用的 raw-only orphan 的问题；现在先在同一 Room transaction 校验全量 SearchBook typed/raw 身份集合和已知字段投影，再执行过期级联删除。新增 FK bypass 注入 raw-only orphan 的 Android Instrumentation 回归源码；测试未执行。Android Instrumentation 源码总数 54 项。
- **0823：** 修复旧 AtomicFile 书源迁移对重复 `sourceId` 只保留最后一条 JSON、导致前序记录中的未知字段丢失的问题；迁移现在按输入顺序递归合并未知字段，最后一条仍覆盖已知字段，并以扩展后的回归断言锁定行为。Android Instrumentation 测试源码总数仍为 54 项；未执行。

- 0825：将父子引用完整性门禁扩展到单书目录、单来源搜索结果的读取与导出；孤儿 Chapter/SearchBook 不再仅在完整快照导出时被发现。回归断言已并入 0824 新增的 Android Instrumentation 测试方法，仍未执行。

- 0826：换源替换指定的 previousBookUrl 时，若旧 Book 父项缺失但仍残留 Chapter typed/raw 行，现拒绝把孤儿 TOC 当作迁移来源；扩展已有 Android Instrumentation 回归方法，测试未执行。

- 0827：对照固定上游实体行为，修复 `Book` / `BookChapter` / `SearchBook` 的 `equals/hashCode` 身份语义（分别按 `bookUrl` / `url` / `bookUrl`），并补齐 `SearchBook` 的 `Comparable` 降序 `originOrder` 排序；新增同一模型契约测试覆盖身份相等、hash/Set 去重和排序。模型契约测试源码 59 项；本轮未执行 Gradle 测试。

- 0828：扩展固定上游 BookChapter/SearchBook 身份相等测试，补充不同 url / bookUrl 必须不相等的边界断言；与 0827 的相同身份异元数据、hashCode、Set 去重和 SearchBook 排序测试合并在同一契约方法内。测试源码仍未执行。

- 0829：为 `LegadoCoreModelStore` 增加 `books()` 完整集合读取 API；在单一 Room transaction 内先验证全量 Book typed/raw 身份集合与字段投影，再按上游 DAO order 排序返回并保留 future 字段。新增缺失 raw 扩展 fail-closed 回归测试源码，未执行。

- 0830：新增 `LegadoCoreModelStore.bookSnapshot(bookUrl)`，在单一 Room transaction 内读取并校验 Book 与完整 TOC，避免调用方分开调用 `book()` / `chapters()` 时混合两个并发刷新时点；新增排序、future 字段保留和不存在书籍返回 null 的 Android 回归测试源码，未执行。
- 0831：新增 `LegadoCoreModelStore.searchBook(bookUrl)`，在单一 Room transaction 内校验全量 SearchBook typed/raw 集合、来源父项和已知字段投影，再返回单条无损模型；新增 future 字段保留与不存在结果返回 null 的 Android Instrumentation 测试源码，未执行。
