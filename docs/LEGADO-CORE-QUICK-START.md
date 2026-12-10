# Legado 核心任务快速入口（每次新会话先读）

> 目的：避免每次加载数万字历史清单。此文件是导航与当前状态快照，不替代证据原文；有冲突时以当前 main 源码、对应审计文档和真实 CI 记录为准。

## 每次必读顺序（控制在小范围）

1. `AGENTS.md`：持久规则与用户授权边界。
2. 本文件：当前任务、阻塞门槛、下一步。
3. `docs/project-completion-checklist.md`：只读本文下方的“快速状态摘要”和最新日期记录；不要默认通读历史正文。
4. `03-LEGADO-RUNTIME-INDEX.md`：只读总索引的范围、分册映射和最新状态。
5. `03-LEGADO-CI-0601-0800.md`：只读 0726–0728 及当前相关条目；需要追查具体历史 CI 时，再按编号打开对应条目，不整册加载。
6. 处理 PoC-3 / nested ajax 时，读取审计 §21.4–§21.6、§24.8–§24.12 和涉及的源码/测试；不要先读整份审计报告。

## 当前项目基线（2026-12-10）

- 仓库：`xkszds/badcat-legado-client`；本轮开始 main exact HEAD：`fe44aa4329f949615da005e58e0fdceceaa2a749`；第三类最新登记 0728（0601–0728，共 128 条）。
- 当前目标：补齐 Legado 核心；严格按六阶段顺序推进，当前第一阶段官方模型与无损序列化；不跳层，不进入第二层八大类验收。
- 0704 已按 pinned upstream `AnalyzeUrl.evalJS` 作用域拓扑加入 source-specific nested shared scope 与 per-stage child `ScriptBindings`；子作用域只链接 source jsLib/crypto shared layer 和 source shared-global handle，不继承调用者 lexical/rule-scope 变量。jsLib 初始化处于现有 source evaluation timeout 内，source jsLib hash 变化会使旧 scopes 失效。
- 0704 测试源码覆盖 var/let/const result shadowing、caller lexical isolation、child local declarations、jsLib helper、shared globalThis、URL-js/bodyJs 独立局部变量、source Mutex 单次获取；另覆盖 jsLib 从空变为非空时重建 scopes。均未执行。
- Run #5362（ID `48439854707`）失败在 app:compileDebugKotlin，实际 bounded Rhino host tests 未执行；已修复缺失 EngineResult import 和 resolved.js smart cast。APK 与 live-source probes 均 skipped；修复后未重跑。
- **验证仍未完成：** 0704 与前序新增测试源码尚未 Gradle 编译/执行；PoC-3 仍 **NOT APPROVED**。production composition roots 未接 nested evaluator，生产 nested java.ajax 仍 fail-closed。
- 六项 §21.6 deterministic gate：#1/#2 有应用层测试源码但未执行；#3 现有 typed error/cancellation 源码覆盖，本轮 0705 补 active transport cancellation 组合测试源码；#4 request-policy roots parity 仍有差距；#5 ABI manifest/reflection test 已有源码；#6 cancellation precedence 源码已加入。所有 gate 均未执行/未通过。
- 唯一安全验证方式仍未建立：当前 Android workflow 会在测试后继续 APK assemble/live-source probes；不启动该宽范围 workflow。不得把 Run #5362 当作 Layer-1-only 证据。


## 分支基线与收敛决策（2026-12-10）

- **唯一后续工作基线：\`main\`。** 当前仓库的 \`AGENTS.md\` 与本快速入口均以 \`main\` 上的模型/序列化第一阶段为当前主线；本轮确认 main exact HEAD 为 \`6c8a5f27eac5eab4053f4d7d65d14e58e8d7eaa1\`。
- \`integration/legado-upstream-runtime\` 与 \`main\` 从共同祖先 \`24d0aa36b89a78c76eb3c16dde9f27bdbcafd6d2\` 分叉；GitHub compare 显示 integration 独有 3,605 commits，main 独有 270 commits。两边不属于可安全快进的同一条提交线，差异包含大量运行时源码、测试、工作流和历史 CI/审计文件。
- **不做整支合并、rebase、force-push 或删除分支。** 这会把不同阶段的代码/验证记录混杂，且违反保留 exact-SHA 历史的要求。保留 integration 分支作为旧 Runtime-3.0 架构审计快照；其 §24.438/§24.439 等审计仅作参考，不自动视为 main 的当前状态或验收证据。
- 以后所有模型/序列化补齐、任务登记和提交统一写入 \`main\`；只有逐项核对后确实需要的独立审计结论才迁移为新的 main 记录。CI 仍按授权门禁执行，不因分支收敛自动触发或取消。

## 不可越过的边界

- 原版 APK、原版应用数据只读；不覆盖原应用或其数据。
- 优先 GitHub；不把低内存服务器作为主构建环境。
- **未经用户明确授权，不启动/重跑/取消 CI，不修改工作流，不做第二层八大类完整验收，不做大规模真实书源导入/验收，不构建或交付 APK。**
- 当前只允许推进第一层：自写功能契约测试、固定版本 Rhino 依赖校验、受限 Rhino 宿主测试、第三类单元测试。
- 先完整规划再一次性提交；不连续试错式提交。提交前检查 diff、文件路径、编号和引用；文档/测试源码存在不等于验证通过。
- 每次结束记录：做了什么、改哪些文件、验证证据、CI 是否启动（默认否）、遗留阻塞、唯一下一步。不得把“未运行”写成“通过”。

## User-defined large-scale Legado completion order (authoritative)

The user explicitly set this sequence; it overrides any older suggested ordering that puts UI reconstruction or vertical-slice integration first. Complete each phase with upstream-version-pinned contracts, fixtures, regression tests and evidence before advancing; do not claim completion from source presence or compilation alone.

1. Official upstream models and lossless serialization: reproduce pinned upstream data models, defaults, nullable/unknown fields, enum/union behavior, nested objects, and import/export round-trip without dropping or rewriting source data.
2. Full AnalyzeRule / AnalyzeUrl execution: implement upstream rule dispatch and semantics, selector engines, collection/scalar behavior, variables, URL construction/options, scripts and rule replacement.
3. Rhino extension APIs, BaseSource and JS lifecycle: complete Java helper ABI and extension APIs, BaseSource-compatible source context, jsLib/mainJs, nested scopes, source isolation, lifecycle, cancellation and bounded execution.
4. Unified search, detail, TOC and chapter-content execution chain: connect the same source/runtime/request context through search -> detail -> TOC -> content, including pagination and stage-specific errors.
5. Batch chapter content, cache tokens and persistence: implement batch loading, cache identity/token semantics, invalidation, durable state, recovery and bounded storage.
6. Only after the core phases: Badcat UI integration and complete acceptance. Preserve the existing UI; UI integration must not be used to mask incomplete engine semantics.

Do not reorder these phases for convenience. The first five are engine/core completion; the sixth is the final integration and acceptance phase. Existing CI authorization boundaries remain unchanged: do not start/cancel CI, modify workflows, build APKs, or enter the separate second-layer eight-category acceptance without explicit authorization.

## 当前下一步（唯一主线）

继续严格推进第一阶段：官方上游模型与无损序列化。0726 已补齐六类 BookSource Room rule converter 的 typed round-trip 与 30 个跨列错配拒绝断言，测试未执行。0727 已补齐六类 BookSource 规则编辑后无损导出/原 wire 形态回归矩阵，测试源码尚未执行。0728 已完成 Room 核心实体 owner / DAO / identity / migration 边界审计；结论和迁移方案见 `docs/audits/legado-model-storage-owner-migration-audit.md`。当前仍未接入真实 Room DB。已完成固定版本 BookSource/Book/BookChapter/SearchBook/ReadConfig 与六类规则的主要 typed projection、Gson coercion、BookSource codec 修改回写、legacy rule string 递归合并、LocalDate 双向适配、ReadConfig Room converter contract、Book.config legacy null-column 默认语义及实体字段清单契约源码。固定上游 BookSource 与 Book 均声明 Room TypeConverters：BookSource 转换六类规则对象，Book 转换 readConfig；BookChapter 与 SearchBook 是直接实体列。当前 app 尚无这些实体的统一 Legado 持久化 store，模型 codec 仍未接入书籍/章节真实存储。已新增固定上游 Room 表结构、外键、converter 和 SQL column default 契约；0717 另锁定 SQL 默认值与 Kotlin 构造默认值的差异，并补齐四个实体及 ReadConfig 默认值 fixture；已对照固定上游 BookSourceImport/BookSourceDao 修正重复书源 URL 语义：上游数组导入允许重复 URL，DAO 以 REPLACE 写入；codec 现在保留重复记录的导入/导出顺序，后续 catalog 合并按 sourceId 最后写入覆盖。sourceUrls/BookSourceImport helper 已补齐与实际 codec 相同的 5 MiB、64 层、2000 条来源 URL、512 字段边界，避免辅助导入入口绕过本地安全限制。0721 增加四类 Room entity 全部持久化列的名称、SQLite affinity、nullable 标记契约，并将其与四个模型 projection 的实例字段集合交叉锁定。0722 进一步收紧导入预检：超出 5 MiB 的超长字符串先按字符数拒绝，避免先分配完整 UTF-8 副本；sourceUrls wrapper 根对象也限制 512 字段，防止绕过单来源对象的字段上限。0723 将 Room 列契约进一步扩展为 Kotlin→JVM 字段类型契约，逐项区分 Int/int、Int?/Integer、Long/long、Long?/Long、Boolean/boolean、Boolean?/Boolean，并核对所有六类规则及 ReadConfig 转换类型。0724 为 BookSource 六类 Room rule converter 增加统一的 pinned Gson 列读写入口，覆盖 object、legacy JSON-string、null、JSON null、malformed、写出 null 和类型错配拒绝；不把 Room typed converter 的未知字段能力夸大为 lossless，未知字段继续由 rawJson 合并层保留。0725 补齐六类 Room rule converter 对 legacy JSON-string、数组及数字 primitive 的回归 fixture，确认只有上游允许的 object/JSON-string 能生成规则对象，其他形态回落 null。0728 已完成真实实体数据库 owner/迁移边界审计。**唯一下一步：登记并实现 LegadoCoreDatabase 四实体、DAOs、BookSource 单 writer repository 与旧 AtomicFile/SharedPreferences 幂等迁移；** 在数据库接线、迁移和第一阶段验证完成前不进入 AnalyzeRule/AnalyzeUrl。既有 Gate #3–#6 / PoC-3 仍保持独立阻塞记录，不得宣称通过。Gate #4 目前仅有 resolver/factory-level 请求默认值和选项透传测试，尚未证明两个 Android roots 在相同输入下实际生成完全相同的 SourceHttpRequest；reading root 的 durable login-session client 与 gateway root 注入 client 的差异也需要明确隔离测试。Gate #1/#2 的应用层 nested AJAX fixture 和 0704 child-scope parity 均未执行；Gate #3 的 0705 parent-cancel-active-transport 也未执行；Gate #5 ABI manifest 未执行；Gate #6 timeout/parent-cancellation precedence 未执行。所有 gate 通过前生产 nested AJAX 保持 fail-closed。

## 历史记录如何读取

- 第三类序号当前登记到 0728；本轮 parent cancellation → active transport regression 已登记 0705。不得重复分配序号。
- 纳入序号 ≠ 原始 CI 编号 ≠ Actions Run ID；不得混用。
- 历史条目用于追溯，不是当前状态。判断通过必须看对应 commit SHA、run/job/step 和 artifact；仅有源码或文档不算通过。
- 不需要扫描全部旧 CI；仅当当前失败/接口/测试明确关联某条历史记录时才打开对应条目。


### 0706 method fallback correction

- 按固定上游 AnalyzeUrl method mapping，URL option 仅 POST/HEAD 保留专用方法，其他方法值回退 GET。resolver 与 SourceRequestPolicyParityTest 已增加回归源码；app adapter 两个独立 client wrapper 的请求相等性测试已加入。
- 该 app 测试验证共享 adapter 的 request construction，不直接实例化两个 Android factory；Gate #4 仍未完成。未运行 Gradle/CI。


### 0707 retry / timeout policy correction

- OkHttp defaults aligned to connect 15s/read 60s/write 15s/call 60s. URL option timeout now changes read timeout only; derived call timeout is max(60s, 2×read), capped to Int.MAX_VALUE. Reading-root java.get/java.request no longer force hidden 15s timeout/redirect overrides.
- Retry policy now retries completed non-2xx/non-3xx responses only, closes consumed responses before retry, and removes the separate application-level IOException retry loop. OkHttp's own retryOnConnectionFailure remains enabled. HTTPS downgrade blocking remains intentional.
- Tests are authored but not run; Gate #4 remains unverified.


### 2026-12-10 用户确认的大规模补齐顺序

## User-defined large-scale Legado completion order (authoritative)

The user explicitly set this sequence; it overrides any older suggested ordering that puts UI reconstruction or vertical-slice integration first. Complete each phase with upstream-version-pinned contracts, fixtures, regression tests and evidence before advancing; do not claim completion from source presence or compilation alone.

1. Official upstream models and lossless serialization: reproduce pinned upstream data models, defaults, nullable/unknown fields, enum/union behavior, nested objects, and import/export round-trip without dropping or rewriting source data.
2. Full AnalyzeRule / AnalyzeUrl execution: implement upstream rule dispatch and semantics, selector engines, collection/scalar behavior, variables, URL construction/options, scripts and rule replacement.
3. Rhino extension APIs, BaseSource and JS lifecycle: complete Java helper ABI and extension APIs, BaseSource-compatible source context, jsLib/mainJs, nested scopes, source isolation, lifecycle, cancellation and bounded execution.
4. Unified search, detail, TOC and chapter-content execution chain: connect the same source/runtime/request context through search -> detail -> TOC -> content, including pagination and stage-specific errors.
5. Batch chapter content, cache tokens and persistence: implement batch loading, cache identity/token semantics, invalidation, durable state, recovery and bounded storage.
6. Only after the core phases: Badcat UI integration and complete acceptance. Preserve the existing UI; UI integration must not be used to mask incomplete engine semantics.

Do not reorder these phases for convenience. The first five are engine/core completion; the sixth is the final integration and acceptance phase. Existing CI authorization boundaries remain unchanged: do not start/cancel CI, modify workflows, build APKs, or enter the separate second-layer eight-category acceptance without explicit authorization.


### 第一阶段进度：官方 BookSource 模型与无损序列化（进行中）

- 对照固定上游 BookSource.kt（revision 330e606c4d57e08adc056ff8ab7a4132c784da9a），扩展 LegadoBookSource typed projection，补入 bookUrlPattern/customOrder/concurrentRate/coverDecodeJs/bookSourceComment/variableComment/lastUpdateTime/respondTime/weight/exploreScreen/ruleReview/eventListener/customButton。
- enabledCookieJar 显式保留 nullable 语义；ruleReview 纳入 typed projection 与规则对象校验；rawJson 继续作为完整文档保真载体，导出/启停修改保留未知顶层字段与未知嵌套规则字段。
- 新增覆盖完整字段投影、null、ruleReview、未知字段及 JSON 结构 round-trip 的契约测试源码。尚未运行测试/编译，不能标记通过。
- 本轮新增固定版本 Book/BookChapter/SearchBook/ReadConfig/ParagraphAnchor typed projection，覆盖数据库实体持久化字段（不含运行时缓存/Room/Parcelable行为）；LocalDate 使用 ISO-8601 适配；每个实体保留 rawJson 作为未知字段/null 的无损导出载体。
- 新增覆盖 Book/ReadConfig 嵌套配置、段落锚点、章节 nullable 位置/fragment、SearchBook 默认字段、六类规则实体字段及未知嵌套属性的 fixtures/契约测试源码。仍未运行 Gradle/测试，不能标记通过。
- 仍需完成：将 BookSource typed projection 与统一 rawJson 导入/导出入口贯通；逐项核对 BookSource/Book/BookChapter/SearchBook/ReadConfig 字段类型和上游 Gson/Room converter 的差异；补充畸形类型/旧格式/空对象/显式 null/时间默认策略测试。


### 第一阶段补齐追加：类型边界与集合导入导出

- 对 BookSource、Book、BookChapter、SearchBook、ReadConfig 的已知字段加入 JSON 类型严格校验，避免 Gson 将错误类型静默转换为默认值；嵌套 ReadConfig/ParagraphAnchor 和六类规则对象也做结构检查。
- 新增 Book/BookChapter/SearchBook 单对象与数组导入入口，以及逐实体保留 rawJson 的数组导出入口；未知嵌套属性仍由原始 JSON 保存。
- 新增错误类型拒绝、单对象/数组导入、未知字段导出 fixtures。尚未运行测试或编译。


- 进一步补齐六类规则实体的已知字段类型矩阵：规则字符串字段必须为 string/null，ContentRule.maxBatchSize 必须为整数/null，ReviewRule.enabled 必须为 boolean/null；未知规则字段仍保留在 rawJson。新增各规则实体错误类型拒绝 fixture，未执行。


- 明确区分 Kotlin 上游非空属性与可空属性：显式 null 对非空字段拒绝，缺失字段仍按构造默认值处理；BookSource.enabledCookieJar、ReadConfig.useReplaceRule、BookChapter.start/end 等可空字段保留显式 null。新增默认值与 nullable/non-null 对照 fixture，未执行。


### 第一阶段追加：固定上游 Gson / 导入包装格式对齐（源码未验证）

- 重新对照 pinned GsonExtensions.kt：模型解码器现按 INITIAL_GSON/GSON 的 StringJsonDeserializer、IntJsonDeserializer、LocalDateTypeAdapter 行为处理 primitive/object、数字截断与旧 {year,month,day} 日期格式；六类规则恢复 object / legacy JSON-string / 非对象返回 null 的上游分派。
- 删除先前错误地把上游 Gson 可接受/转换的字段一律拒绝的模型层严格校验；原始 rawJson 仍保留输入中的显式 null、未知字段和原始值。独立应用导入安全 codec 的大小/深度/重复 ID 限制不变。
- 新增 sourceUrls 导入包装解析（含 allowSourceUrls 开关、null/空 URL 拒绝）、BookSource 列表无损导出、LocalDate 旧对象、Gson coercion fixtures。
- 追加修正测试文件的 JsonParser import 缺失。以上仅源码核对与编辑，未运行 Gradle/测试。


- 0708 后续复核：发现模型层过度严格校验与固定上游 Gson coercion 不一致；已将实际 BookSource codec 接到 pinned upstream typed model + Gson adapter，并保持文件大小/JSON 深度/数量/重复 URL 安全限制。规则字段 numeric/object coercion、ContentRule.maxBatchSize Int 转换及 array rule -> null 均有新测试源码，尚未执行。
- 旧“拒绝所有错误类型/显式 null”模型层测试策略已被 0708 的上游 Gson parity 修正取代；当前以 pinned Gson 行为为准，rawJson 保留原始值。独立安全边界仍保留。


- 0708 codec 接线细化：六类规则的运行时 JSON 从上游 typed rule projection 生成；已知字段按 Gson coercion 规范化，同时将未知嵌套字段合并保留。源文档 rawJson 仍保持输入结构。此处新增测试源码未执行。


- 0708 codec null safety补充：模型层仍保留上游 raw JSON 中显式 null；导入投影遇到 Kotlin 非空属性被 Gson 反射赋 null 时，使用上游构造默认值作安全投影，书源 URL 仍必须非空。此行为尚未运行测试。


### 第一阶段追加：已知字段可修改的递归无损导出（源码未验证）

- rawJson 导出不再只是原文直返：按 pinned Gson 反序列化基线与当前 typed projection 比较，仅合并发生变化的已知字段；未知字段、显式 null 和未修改的原始值保持不动。
- 对 ReadConfig、ParagraphAnchor 及其他同包嵌套投影递归合并，避免修改书名/阅读设置时丢失未来版本嵌套属性；字段主动置空时按上游 Gson 默认不输出 null 的规则移除该字段。
- ReadConfig 增加独立 rawJson 与 lossless export 入口；新增修改 Book/ReadConfig 已知字段、保留未知顶层/嵌套字段及显式 null 的 fixtures，未执行。


### 2026-12-10 第一阶段追加：BookSource 修改后无损导出接线与 LocalDate 双向适配（源码未验证）

- 修复实际缺口：`LegadoBookSourceCodec.encode` 此前只把 `rawJson` 原文放入数组，修改 `LegadoBookSource` typed 字段后会静默丢失修改。现在编码时将 typed projection 回写到固定上游模型，再通过变更感知递归合并导出；`toEngineSource().rawJson` 也使用同一编码结果。
- 递归合并支持原始 rule 字段为 JSON object 或 legacy JSON-string；编辑规则时只更新已知字段，保留未知嵌套属性，并保留原始 object/string wire 形态。
- LocalDate adapter 增加序列化端，ISO 字符串与旧 `{year,month,day}` 对象均可读，修改/新建 ReadConfig 可按上游格式写成 ISO 字符串。
- 新增 BookSource typed 字段/规则编辑导出、engine projection rawJson、nullable 字段清除、legacy rule string 递归合并和 LocalDate 写出 fixtures。均未执行。

- Pinned `BookSourceImport.kt` 对照确认：导入只强制要求 `bookSourceUrl`，`bookSourceName` 缺失时模型默认空字符串；已修正旧 codec 测试对“缺少名称”的错误拒绝预期，新增可导入/无损导出的 fixture。测试未执行。

- 0711 扩展集合导出 fixtures：BookChapter/SearchBook 数组中编辑单项、清空 nullable 字段、保留每项未知字段；Book 数组同时修改 ReadConfig 手动替换规则 ID 列表并保留未知嵌套属性。另覆盖 sourceUrls 对数字/对象条目的上游 String coercion，以及未知 source/book type 数值的原样保留。未执行。

- 0712 核对固定上游 `Book.Converters` 后，新增 ReadConfig Room 字符串列转换契约：null/JSON null/畸形输入返回 null，null 配置写出 JSON `null`；有效配置按 pinned Gson 的 Int/LocalDate 适配解码，并在修改时保留未知嵌套字段。新增 converter fixtures，未执行。

- 0713 对照固定上游 `Book.ParagraphAnchor` 构造器后，移除投影中不属于上游的三个默认值；缺失 chapterUrl/itemId 不再被客户端伪造为空字符串，新增 Gson unsafe-allocation / raw wire 保留 fixture。未执行。

- 0714 对照上游 `Book.config` getter：当 Room `readConfig` 列为 null 时，Book 运行时配置默认 `useGlobalAudioSkip=true`；这与独立持久化 `ReadConfig()` 默认 false 不同。模型新增 `effectiveReadConfig()` 表达该差异，新增 legacy-book/default-config fixtures，未执行。

- 0715 新增 pinned entity projection field-name contract：对 BookSource、Book、BookChapter、SearchBook、ReadConfig、ParagraphAnchor 的实例字段集合逐项锁定上游构造器字段，防止后续遗漏或引入自创字段；测试源码未运行。

- 代码复核修正：ReadConfig nullable Int 测试按固定上游 Gson 对 `Int?` 的实际 wrapper adapter 调整为数值输入；`encodeReadConfigColumn(null)` 固定输出 JSON `null`，避免 Kotlin/Java Gson 多重重载对 null 的编译歧义；修正 BookSource 重复 ID 错误消息中的字符串插值转义。以上仅源码静态修正，未运行。


### 2026-12-10 0716：pinned Room schema contract（源码未验证）

- 新增 `LegadoPinnedRoomSchema`，按固定上游实体注解记录 `book_sources`、`books`、`chapters`、`searchBooks` 的主键、索引、外键与 CASCADE 关系；这是 platform-neutral schema contract，不是 Room 数据库实现。
- 纠正 0715 记录的 converter 范围表述：固定上游 `BookSource` 与 `Book` 均声明 `@TypeConverters`；前者转换六类 rule 对象，后者转换 `readConfig`。BookChapter/SearchBook 没有独立字段 converter，按 Room 实体列映射。
- 新增四个 schema contract 测试源码；未运行 Gradle/测试，未启动 CI、未修改 workflow、未构建 APK。当前 app 仍没有 Book/BookChapter/SearchBook 的实际 Room store。


### 2026-12-10 — Task 0726 source closeout

- Added six-rule Room converter typed encode/decode round-trip coverage, legacy JSON-string round-trip coverage for all six rule types, and all 30 wrong-column type rejection combinations.
- Explicitly covers ContentRule.maxBatchSize and ReviewRule.enabled. Production converter, schema, Room runtime and database ownership remain unchanged.
- Test source only; no Gradle/unit test, CI, APK or second-layer validation was run. Exact current main HEAD is recorded in the project checklist.


### 2026-12-10 — Task 0727 registration

- 任务 0727 登记：覆盖 BookSource 六类规则在导入→编辑→导出后的已知字段更新、未知嵌套字段保留，以及 object / legacy JSON-string 原始形态保持。
- 起始 main HEAD：\`6c8a5f27eac5eab4053f4d7d65d14e58e8d7eaa1\`；允许修改仅为 \`LegadoBookSourceCodecTest.kt\` 与本任务文档。
- 不改生产 codec、Room/DAO、schema、Gradle、workflow；不触发 CI、不构建 APK。


### 2026-12-10 — Task 0727 source closeout

- Added a six-rule BookSource import → edit → export regression matrix.
- Covers known-field mutation, per-rule unknown nested field retention, top-level future field retention, object vs legacy JSON-string wire-shape preservation, re-decode of all six edited rules, and the \`toEngineSource().rawJson\` export path.
- ContentRule.maxBatchSize and ReviewRule.enabled are explicitly checked after mutation.
- Test source only; no Gradle/unit test or CI was run.


### Task 0727 exact source/test snapshot

- Test-source commit: \`90f2c30cee4ac5c4e1d19a12dfecc7e3d6efaab1\`.
- Added the six-rule import/edit/export lossless regression matrix. Tests have not been executed; no CI was started.


### 2026-12-10 — Task 0728 registration

- 任务 0728 登记：只读核对 pinned Room 四类核心实体与 Badcat 当前持久化所有者，形成唯一 writer / 迁移 / 事务 / identity 决策证据。
- 起始 main HEAD：\`fe44aa4329f949615da005e58e0fdceceaa2a749\`；审计范围不包含生产代码、测试、Gradle、workflow 或数据迁移实现。


### 2026-12-10 — Task 0728 audit closeout

- Completed the pinned Room schema/DAO/transaction and Badcat storage-owner inventory.
- Confirmed there is no Room runtime/database in the current app; model schema metadata is contract-only.
- Recorded identity mismatches and an idempotent single-writer migration plan in \`docs/audits/legado-model-storage-owner-migration-audit.md\`.
- No production/test/Gradle/workflow changes, no CI/build/APK/device execution.


### 2026-12-10 — Task 0728 current handoff

- Task 0728 audit commit: \`18b6fb1c6bfe5d153775d74eda191e94558724fd\`.
- The next registered implementation must build the real Room core store and single-writer migration described in \`docs/audits/legado-model-storage-owner-migration-audit.md\`; do not create a second parallel writer or copy the full upstream 27-entity AppDatabase blindly.


### 2026-12-10 0729 当前实施任务

- 第三类最新登记 0729：实现独立 LegadoCoreDatabase 四实体 Room、DAO、BookSource 单一 repository 和 AtomicFile 旧数据幂等迁移。任务范围与安全门槛见 `03-LEGADO-CI-0601-0800.md` 的 0729。
- 0728 已确认当前 app 无真实 Room DB；当前 BookSource 仍由 AtomicFile owner。0729 登记不代表代码已实现。
- 固定上游仍为 `330e606c4d57e08adc056ff8ab7a4132c784da9a`；唯一开发分支 main；CI/APK/第二层验收保持关闭。
