# Legado 核心 Room 实体单一所有者与迁移边界审计

- Audit / Task：\`R3-LEGADO-ROOM-ENTITY-OWNER-MIGRATION-AUDIT-20261210-0728\`
- 审计日期：2026-12-10
- Badcat 仓库：\`xkszds/badcat-legado-client\`
- 起始基线：\`main\` / \`238c0d5474965e3744ff01a537bc7b622c10816f\`
- 固定上游：\`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a\`
- 审计性质：静态 source/schema/DAO/caller/owner inventory；未运行 Gradle、测试、CI、数据库、设备或 APK。

## 1. 结论

**当前 Badcat 只有 pinned Room schema 的契约描述，没有实际 Room 数据库，也没有 Book / BookChapter / SearchBook 的持久化仓储。** 现有数据分散在 AtomicFile、多个 SharedPreferences、内存态和独立章节缓存中。直接添加 Room DAO 而不迁移/替换旧写入路径，会产生双 writer、数据分叉和不可恢复的数据丢失风险。

建议后续按“单一 owner + 一次性幂等迁移”建立 Badcat 的 Legado Core persistence boundary：

1. 以一个新的、范围明确的 \`LegadoCoreDatabase\` 作为 BookSource、Book、BookChapter、SearchBook 的唯一持久化 owner；按 pinned 四个实体的列/主键/索引/外键/转换器契约实现，不把完整上游 27-entity AppDatabase 直接搬入。
2. Badcat 专有的收藏/文件夹/阅读进度/像素书签/阅读历史采用独立 extension tables 或明确保留的独立 owner；不得强行塞进上游语义不同的 BookGroup、Bookmark、ReadRecord 字段。
3. 章节正文缓存继续作为独立 cache owner；它不是 BookChapter 元数据表，不应与 TOC 持久化混为一谈。
4. 迁移期间旧文件和 SharedPreferences 先只读保留；只有新 DB 完成事务导入、数量/身份/摘要核对并切换所有调用方后，才允许移除旧 writer。迁移成功标记必须和数据导入处于同一 DB transaction，保证 crash 后可幂等重试。
5. 不在本审计中添加 Room 依赖、DAO、数据库、迁移代码或改写现有写入调用方。

## 2. Pinned 上游 schema 与数据库边界

### 2.1 四个核心实体

本地 \`LegadoPinnedRoomSchema\` 是静态契约元数据，不是 Room 实现。该契约覆盖四张核心表共 102 列：

| Entity | 表 | 列数 | 主键 | 关键约束 |
|---|---|---:|---|---|
| BookSource | \`book_sources\` | 33 | \`bookSourceUrl\` | 同列非唯一索引；六类规则列使用 TypeConverters |
| Book | \`books\` | 34 | \`bookUrl\` | \`(name, author)\` 唯一索引；\`readConfig\` converter |
| BookChapter | \`chapters\` | 17 | \`(url, bookUrl)\` | \`bookUrl\` 索引；\`(bookUrl,index)\` 唯一索引；FK 到 books，ON DELETE CASCADE |
| SearchBook | \`searchBooks\` | 18 | \`bookUrl\` | \`bookUrl\` 唯一索引、\`origin\` 索引；FK 到 book_sources.bookSourceUrl，ON DELETE CASCADE |

- BookSource 六个 typed columns：ExploreRule、SearchRule、BookInfoRule、TocRule、ContentRule、ReviewRule。
- Book 的 \`readConfig\` 使用 pinned converter。
- BookChapter 与 SearchBook 使用实体直接列；不能擅自将它们整体 JSON 化来替代列语义。
- Book 的阅读进度字段包括 \`durChapterIndex\`、\`durChapterPos\`、\`durChapterTime\`；上游 Book.kt 明确 \`durChapterPos\` 是章节文本中的字符位置，不等于 Badcat WebView 的像素 \`scrollY\`。

### 2.2 不能直接复制完整 AppDatabase

Pinned \`AppDatabase.kt\` 的数据库版本为 **113**，完整实体列表为 27 个实体，除上述四个核心实体外，还包含 BookGroup、ReplaceRule、SearchKeyword、Cookie、RSS、Bookmark、ReadRecord、Cache、TTS、RuleSub、DictRule、Server、AutoTaskRule、Highlight、BookMemo 等产品域。

Pinned \`DatabaseMigrations.kt\` 包含从早期版本到 113 的大量手写迁移和 AutoMigrationSpec；其历史版本链并不是一个可以跳过的空壳。把 Badcat 的四实体 schema metadata 标成 version 113，或只复制四个实体却声称兼容完整 AppDatabase 113，都是错误的。

**建议**：Badcat 自己的核心数据库应使用明确的独立数据库名和 schema version，从第一版开始记录 schema JSON 与迁移；四个上游核心表保留 pinned schema 语义，Badcat 专有扩展表另行命名。不得冒用上游 AppDatabase 的 identity hash 或 migration history。

## 3. 上游 DAO / transaction 语义

### 3.1 BookSource

- 主身份是 \`bookSourceUrl\`。
- \`BookSourceDao.insertSources\` 使用 \`OnConflictStrategy.REPLACE\`；上层 \`insert\` 在一个 \`@Transaction\` 中写入 source 并重置对应 check state。
- source URL 被多个调用路径作为稳定 source ID；删除 source 会通过 SearchBook 的 origin 外键级联清除关联搜索结果。
- 导入重复 URL 的最终语义是同一 ID 后写覆盖，不是拒绝重复。

### 3.2 Book / BookChapter

- Book 主键是 \`bookUrl\`，同时 \`(name,author)\` 唯一；导入可能因 name/author 唯一索引替换另一 bookUrl。
- BookDao 的 insert/replace 是事务操作。replace 会保留 customCoverUrl、persistedCoverUrl、readConfig，并在 bookUrl 变化时迁移较新的 memo；不能简单 delete + insert 丢弃这些状态。
- \`replaceBookAfterSourceChange\` 在同一 transaction 内提交 Book 和 BookChapter 列表；这是书源切换后书籍/目录一致性的边界。
- BookChapter 主键为 \`(url,bookUrl)\`，索引 \`(bookUrl,index)\` 唯一，insert 使用 REPLACE；删除 Book 时章节通过外键级联。

### 3.3 SearchBook

- SearchBook 主键 \`bookUrl\`，origin 指向 BookSource URL；插入使用 REPLACE。
- DAO 有按 name/author 清理、按 time 清理过期记录的语义；不能将搜索结果永久堆积，也不能把 origin/source 过滤省略。
- 当前 Badcat 搜索结果是请求返回的内存数据，没有对应的 durable SearchBook store。

### 3.4 与 Badcat UI 记录的语义不同

- 上游 \`Bookmark\` 主键是时间戳，字段是 bookName/bookAuthor/chapterIndex/chapterPos/bookText/content。
- 上游 \`ReadRecord\` 主键是 deviceId/bookName/author，含 readTime、lastRead、章节索引/位置及书籍快照。
- 上游 \`BookGroup\` 使用 Long groupId/bitmask 语义。
- 这些均不等价于 Badcat 当前的 sourceId/bookUrl/chapterUrl/scrollY、UUID 文件夹和每书最近阅读记录；不可直接字段对字段复制。

## 4. Badcat 当前数据 owner 矩阵

| 数据域 | 当前 owner / 存储 | 身份与格式 | 当前事实与边界 |
|---|---|---|---|
| BookSource | \`FileBookSourceCatalog\` | \`filesDir/legado-book-sources.json\`；AtomicFile + process-wide Mutex；sourceId=bookSourceUrl | 保存完整 raw JSON，导入按 URL 合并、后项覆盖；这是 metadata catalog，不是 Room |
| Book | 无完整 durable entity store | detail/search 通过 intent、内存模型传递 | FavoriteBooks 只存收藏快照，不是完整 Book；ReadConfig model contract 也未接到 DB |
| BookChapter / TOC | \`SourceBookActivity\` 内存列表 | sourceId/bookUrl 与章节列表；切换页面后重新取 TOC | 没有独立持久化 TOC/BookChapter store |
| SearchBook | 搜索服务/页面内存结果 | source search 返回列表 | 没有 durable SearchBook 表或过期清理仓储 |
| FavoriteBook / Folder | \`badcat_favorites\` SharedPreferences | JSON 数组；book key=(sourceId,bookUrl)，folderId 为 UUID 字符串 | books/folders 分开写；replaceAll/deleteFolder 会先后写两个 key，不是跨表事务 |
| 当前章节 | \`badcat_reading_progress\` SharedPreferences | \`last_chapter_<Base64(sourceId\\nbookUrl)>\` | 存当前 chapterUrl，不存上游 Book 的完整实体 |
| 阅读像素位置 | 同一 \`badcat_reading_progress\` | \`chapter_scroll_<Base64(sourceId\\nbookUrl\\nchapterUrl)>\` → Int | 值是 WebView pixel scrollY，不是上游 durChapterPos 字符索引 |
| Badcat 书签 | 同一 \`badcat_reading_progress\` | \`chapter_bookmark_<Base64(sourceId\\nbookUrl\\nchapterUrl)>\` → Int；另外三个 key 存 book/title/time | 多 key 组成一条记录；语义不同于上游 Bookmark |
| 阅读历史 | \`badcat_reading_history\` SharedPreferences | JSON array；save 时按 (sourceId,bookUrl) 替换旧记录 | 仅保留最近章节信息；不含上游 ReadRecord 的 readTime、deviceId、作者身份/快照字段 |
| 正文缓存 | \`FileChapterContentCache\` | \`filesDir/legado_chapter_cache\`；AtomicFile；SHA-256(sourceId/bookUrl/chapterIndex/chapterUrl); URL-only legacy entries migrate only when the persisted chapter index and URL are uniquely verified | 单条 4 MiB、总量 64 MiB，按 lastModified 淘汰；缓存 title/text/next/previous/savedAt，不是 TOC 元数据 |
| 书源登录/Cookie/脚本 KV | 多个 SharedPreferences stores | 按 sourceId/URL 等隔离 | 属于登录/运行时状态，不应随 Book/Chapter 表迁移误删 |
| 阅读设置/阅读时长/外观设置 | 多个 SharedPreferences | 各自 preference namespace | 不是 Book entity；若后续迁移到 DataStore，须独立保留兼容 |

### 4.1 关键调用路径

- \`BadcatReadingEngineFactory\` 创建 \`FileBookSourceCatalog\`、\`FileChapterContentCache\` 并注入 Search/Detail/TOC/Content services。
- \`SourceBookActivity\` / \`SourceChapterActivity\` 直接访问 \`badcat_reading_progress\`；加载章节时写 last chapter 并调用 \`ReadingHistoryActivity.save\`。
- \`BookmarkActivity\` 从同一个 \`badcat_reading_progress\` 扫描 \`chapter_bookmark_\` key，并逐条删除多 key 记录。
- \`FavoriteBooks\` 在 \`FavoritesActivity.kt\` 内直接读写 \`badcat_favorites\` 的 books/folders JSON。
- \`ReadingHistoryActivity\` 独立读写 \`badcat_reading_history\` 的 records JSON。
- \`app/build.gradle.kts\` 当前没有 androidx.room / room-runtime / room-ktx / room-compiler 依赖；\`settings.gradle.kts\` 只有 app、integration-contract、legado-rhino 三个模块。

## 5. 身份键与迁移风险

1. **Book identity 冲突**：上游 Book 主键只有 bookUrl，且 name+author 唯一；Badcat FavoriteBook 用 (sourceId,bookUrl)。相同 URL 在不同 source 下可能是两个收藏身份，不能无损压成单个 Book 行。
2. **SearchBook identity 冲突**：上游 SearchBook 以 bookUrl 为主键，origin 是 source URL；相同 bookUrl 的多来源结果会按 REPLACE 语义竞争。不能直接假设 UI 的 source-scoped 搜索结果和 SearchBook 的全局唯一身份一致。
3. **BookChapter/cache identity 不同**：上游章节主键 (url,bookUrl)，Badcat 正文缓存还包含 sourceId。cache key 不应改成只按 bookUrl/chapterUrl，否则不同书源的正文可能互相污染。
4. **进度单位不同**：Badcat scrollY 是 WebView 像素；上游 durChapterPos / Bookmark.chapterPos 是文本字符位置。禁止未经 reader-layout 语义转换就直接复制。
5. **Bookmark 语义不同**：Badcat bookmark 包含 sourceId/bookUrl/chapterUrl/scrollY 和展示标签；上游 Bookmark 是 time PK、书名/作者、章节索引/位置及文本内容。应保留 Badcat extension table。
6. **History 语义不同**：Badcat history 是每 (sourceId,bookUrl) 最近章节快照；上游 ReadRecord 是每设备/书名/作者的累计阅读记录。不可将 Badcat history 覆盖成 ReadRecord。
7. **Folder 语义不同**：Badcat folderId 是 UUID 字符串；上游 BookGroup 是 Long ID/bitmask。应保留独立 Badcat folder 表或明确映射层，不能把 UUID 截断/哈希成 Long。
8. **跨 owner 非原子**：FavoriteBooks 的 books/folders、阅读进度/书签多 key、history、source file 分属不同 owner；迁移时不能假设一个 SharedPreferences apply 或 AtomicFile 写入能覆盖所有数据。
9. **旧数据解析容错会丢记录**：现有 favorites/history UI 解析会跳过 malformed/缺字段项。迁移必须先保留原始快照、计数 invalid entries，不得把“成功解析的条数”当作完整迁移证明。

## 6. 建议的一次性迁移与 owner 切换方案

### 6.1 目标 owner

- \`LegadoCoreDatabase\`：BookSource、Book、BookChapter、SearchBook 四个 pinned 核心实体；所有生产 reads/writes 经同一个 repository/DAO 层。
- 同库 Badcat extension tables：FavoriteBook/FavoriteFolder、ReaderProgress、ReaderBookmark、ReadingHistory（字段保留原始 sourceId/bookUrl/chapterUrl/scrollY/labels/time）；不伪装成上游 Bookmark/ReadRecord/BookGroup。
- \`FileChapterContentCache\` 暂时继续独立，保持 sourceId 维度和现有容量/淘汰策略；未来若改 cache owner，另做 cache token/TTL/invalidations 审计。
- 登录 Cookie、登录 session、脚本 KV 和用户偏好继续由各自 store 管理；不要把敏感凭据迁入普通 Book/BookSource 行。

### 6.2 幂等导入顺序

1. 备份并冻结旧 owner 的写入入口；所有 UI/engine 调用先经 StorageFacade，迁移期间不能同时向旧 store 与 Room 双写。
2. 从 \`legado-book-sources.json\` 读取完整 bytes，保留原始文件副本；按 pinned codec 解码，source URL 重复时按 upstream REPLACE/最后记录胜出规则确定目标行，并保留每条原始 JSON。
3. 解析 favorites/folders、reader progress/bookmarks、reading history 的原始 SharedPreferences；迁移前记录 key/record count 和稳定摘要。对 malformed/unknown keys 保留原始快照并报告，不能静默丢弃。
4. 在一个 Room transaction 内写入四类核心实体、Badcat extension records 和 migration metadata marker；marker 包含 schema version、legacy snapshot digest、导入计数与迁移版本。transaction rollback 时不得留下“已迁移”标记。
5. commit 后重开 DB，按主键、唯一索引、外键关系、字段值、raw JSON、扩展记录数量/摘要逐项核对；旧文件/SharedPreferences 保持只读备份。
6. 只有 StorageFacade 所有读写调用方切换完、数据核对通过并有明确恢复路径后，才允许清理旧 writer。不要在首次 Room commit 后立刻删除旧文件。
7. 若启动时 DB 不可用或 migration marker 不完整，保持旧 owner 可读并进入明确恢复状态；不得静默创建空库覆盖旧数据。

### 6.3 必须保留的 DAO 语义

- BookSource URL REPLACE 与 source check state 的事务边界。
- Book 的 (name,author) 唯一约束与 upsert/replace 保留 readConfig、cover、memo 的行为。
- Book + BookChapter 一起更新的事务。
- BookChapter 的复合主键、(bookUrl,index) 唯一约束、Book 删除级联。
- SearchBook 的 bookUrl REPLACE、origin FK cascade、按 time 清理过期。
- 原始 BookSource JSON 未知字段保留；Room rule converter typed column 与 raw JSON codec 的职责边界仍要分开。

## 7. 尚未关闭的决策 / 下一步

- 确认第一版 LegadoCoreDatabase 的确切 entity 集合、表名、索引、外键、DB name 和 schema export 路径。
- 逐个列出 \`FileBookSourceCatalog\` 所有生产 callers，定义从 AtomicFile owner 切换到 Room repository 的唯一写入入口。
- 定义 Badcat extension entities 的稳定主键、是否保留历史记录多条、删除 source/book 时是否保留 favorites/history/bookmarks。
- 明确 Book unique(name,author) 与 FavoriteBook composite(sourceId,bookUrl) 同时存在时的冲突策略。
- 为旧 preferences malformed/unknown values 定义备份/恢复策略和迁移失败的可观察状态。
- 再登记实现任务，才能增加 Room plugin/dependencies、entities/DAOs/repositories、migration runner 和迁移测试。

## 8. 本次审计的最终范围

- 已静态核对 pinned 四实体 schema、AppDatabase 113 / 27 entities / migration chain、BookSource/Book/BookChapter/SearchBook DAO、BookSourceChange transaction，以及 Badcat 当前文件/SharedPreferences/cache/UI callers。
- 新增 owner matrix、identity mismatch、DAO transaction requirements 和一次性幂等迁移方案。
- **未修改**生产代码、测试、Gradle、依赖、数据库、Manifest、workflow、UI 或用户数据；未执行测试/构建/CI/APK/设备验证。
- Task 0728：AUDIT COMPLETE / IMPLEMENTATION NOT STARTED。
- Task 0727 / 0726：测试源码已提交但未执行，不能计为通过。
- 第一阶段官方模型与无损序列化仍未验收完成；真实 Room DB/DAO/迁移尚未实现。


## 2026-12-10 状态补记（Room 部分实施后）

本审计前半部分记录的是 Room 实施前的 owner 基线；以下现状以当前 `main` 源码为准，并覆盖文中“尚无 Room 数据库/DAO”的历史描述：

- 已有独立 `LegadoCoreDatabase`（`legado-core-v1.db`，schema version 1），包含四个 pinned 上游核心实体、四张 raw JSON 扩展表和迁移 marker 表；`app/schemas` 尚不存在，Room schema export、KSP、Gradle 与 Instrumentation 均未实际运行。
- `FileBookSourceCatalog` 现在是兼容 facade，委托 `LegadoRoomBookSourceCatalog`；书源 Room 是当前 live owner，旧 `legado-book-sources.json` 仅作为 AtomicFile 一次性迁移输入。
- `LegadoCoreModelStore` 已有 Book/Chapter/SearchBook 的 typed/raw 保存、读取、导入、导出及一致快照校验 API；`books()`、`bookSnapshot()`、`searchBook()`、`searchBooks(sourceId)` 均已存在。Book/Chapter/SearchBook API 尚未接入统一搜索/详情/目录生产读写链；该接线属于后续阶段，不应重复新增同名 API。
- Badcat 收藏/文件夹、阅读进度、书签、阅读历史、Cookie/session/script KV 与章节正文缓存仍由各自旧 owner 管理，尚未迁移为 Room 扩展实体。仓库没有 `hhmss.db` schema 或迁移证据，不能猜表结构；原版数据继续只读保护。
- 迁移必须保留 Badcat 自身身份语义：收藏 `(sourceId,bookUrl)`、文件夹 UUID、阅读像素 `scrollY`、多 key 书签及最近章节历史，不能直接映射为上游 Book/BookGroup/Bookmark/ReadRecord 的主键或字符位置。

**当前判断：** 第一阶段仍为 PARTIAL / NOT VERIFIED。后续继续补齐第一阶段可验证的模型/Room/schema/迁移闭环；不得提前进入 AnalyzeRule，也不得将后续生产链路接线冒充第一阶段完成。本补记仅来自 GitHub 源码静态审查，不代表测试或 CI 通过。


## 2026-12-10 固定上游模型字段集合复核（0833）

直接读取 pinned 上游 revision `330e606c4d57e08adc056ff8ab7a4132c784da9a` 的四个实体源文件，与本地投影构造器逐项比对，持久字段名集合一致：BookSource 33 项、Book 34 项、BookChapter 17 项、SearchBook 18 项。仓库已有 `pinnedEntityProjectionFieldNamesMatchUpstreamConstructors` 契约测试覆盖字段集合，核心字段类型守卫也已存在。

Room schema 生成配置并非缺失：`app/build.gradle.kts` 配置 KSP `room.schemaLocation` 为 `app/schemas`，数据库注解 `exportSchema = true`。但 `app/schemas` 当前没有生成文件，故只有配置与静态 manifest 对照，尚无 Room/KSP 实际 schema export 证据。测试和 KSP 仍未执行；第一阶段继续 PARTIAL / NOT VERIFIED。
