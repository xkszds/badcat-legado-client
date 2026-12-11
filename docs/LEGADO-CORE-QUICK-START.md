# Legado 核心任务快速入口

> 本文件只保留当前导航、状态、边界和唯一下一步；历史过程统一留在总清单和第三类分册，避免重复维护。

## 每次必读顺序

1. `AGENTS.md`：最高优先级的持久规则、六阶段开发顺序和授权边界。
2. 本文件：当前状态、阻塞项和唯一下一步。
3. `docs/project-completion-checklist.md`：只读“快速状态摘要”和最新日期记录；历史按需查，不通读全文。
4. `03-LEGADO-RUNTIME-INDEX.md`：只读第三类范围、分册规则和当前登记状态。
5. `03-LEGADO-CI-SUMMARY.md`：只读第三类覆盖范围、用途、最新登记和当前状态；不再加载逐条历史 CI 分册。
6. 只有涉及 PoC-3 / nested AJAX 时，才读取 `docs/audits/legado-runtime-poc3-service-contract-map.md` 的相关章节（当前门槛 §21.4–§21.6、§24.8–§24.12）及对应源码/测试。

## 当前基线（2026-12-11）

- 仓库：`xkszds/badcat-legado-client`。
- 唯一开发分支：`main`。
- main 的 exact HEAD 每次开始任务时从 GitHub `refs/heads/main` 实时读取；不在长期清单里硬编码 SHA，避免清单提交后立刻过期。
- 固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。不得静默升级。
- 第三类最新登记：0877；登记范围 0601–0877，共 277 条，剩余 0 条。
- 第一阶段——官方上游模型与无损序列化：已完成正式验收。Run #32（ID `48662230003`，attempt 2，SHA `20d20e29`）完整成功；集成契约 524/524、Room JVM 15/15、Android Room Instrumentation 65/65，均 0 failures/errors/skipped；Rhino 固定依赖/扩展源码校验、KSP/schema export、Instrumentation 编译成功，artifact 中存在 `LegadoCoreDatabase/1.json`。这次运行覆盖 `20d20e2` 的嵌套 ReadConfig typed/raw 同步修复。当前进入第 2 阶段：完整 AnalyzeRule / AnalyzeUrl；0857 已新增 callback-driven SourceRule preparer 与首次替换适配，0858 补齐混合运算符顺序和捕获组边界，0859 已接入受控 scalar/collection dispatcher；JS/WebJS 仍依赖宿主回调，collection Regex 捕获行已由独立二维结果 API 补齐；CSS direct-mode/raw href/src 与 JSONPath 内嵌规则已补齐；0867 修复 CSS collection 组合分支错误传播；0868 对齐 JSONPath collection 列表/null 语义；0869 对齐 XPath XML/HTML 解析上下文与表格片段包装；0870 新增保留 JsoupXpath 原始 JXNode 的 collection API 与 XPath-only SourceRule 分派入口，避免 Element/String/Number/Boolean/Date 值类型在集合边界被提前字符串化。0871 新增 AnalyzeRule scalar URL 结果适配器，复现 JSoup getString0 首项/空串行为及 isUrl 空值回退 baseUrl、非空值按 redirectUrl 绝对化；HTTP(S)/base64 data URL 保留，javascript 前缀在 redirectUrl 存在时丢弃。新增 6 项 URL 适配测试源码，未执行；适配器尚未接入生产 AnalyzeRule dispatcher/gateway。0872 静态审查发现 SourceRequestFactory 已以 named arguments 传入 origin/serverId，但私有 createRequest 签名与 SourceHttpRequest 构造未接收这两个字段，导致当前源码存在编译阻塞；现已补齐参数与字段透传。既有 factory 测试已覆盖 origin/serverId 断言，但未执行。0873 对齐 AnalyzeUrl 可选网络 options：timeout 整数/整数字符串解析和非法值忽略、followRedirects nullable boolean、webView 上游 truthiness、dnsIp/resolveIp/type/webJs 空值边界，以及 charset/origin/js/bodyJs 空白归一化。新增 5 项 resolver 测试源码，LegadoUrlResolverTest 累计 28 项，均未执行。0874 对齐 AnalyzeUrl.init 对 source baseUrl 的首个逗号+对象 options 后缀剥离；baseUrl options 不会误当成当前请求 options。新增 2 项 resolver 测试源码，LegadoUrlResolverTest 累计 31 项，未执行；0875 对齐 URL option headers 对 null/字符串/数字/布尔标量值的字符串化，复杂对象值仍明确拒绝。0876 对齐 AnalyzeUrl URL option js/bodyJs 的 null 返回语义：URL js 为 null 时保留原解析 URL，bodyJs 为 null 时按上游 Any?.toString() 结果写为字符串 null。新增 2 项 SourceHttpGateway 测试源码，累计 14 项，未执行。0877 修正 URL option js 的观察时序：script 收到原始 query，request transport URL 仍保留安全编码形式；js 非空结果在 SourceRequestFactory 阶段再按 charset 编码。新增 1 项 resolver 和 1 项 gateway 测试源码，均未执行。仍未接生产宿主、未接生产 Rhino。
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

- **0877（第二阶段 AnalyzeUrl URL js/query 编码时序）：** 对齐上游 URL option js 在 query/form 编码前执行；LegadoResolvedUrl 新增 urlForScript 保留原始 query，SourceHttpGateway 将其传给 js evaluator，js 非空结果后由 SourceRequestFactory 按 charset 编码。安全 transport url 仍在 resolver 中预编码供无脚本路径使用。新增 1 项 resolver + 1 项 gateway 测试源码，SourceHttpGatewayTest 累计 14 项，未执行。
- **0876（第二阶段 AnalyzeUrl URL js/bodyJs null 语义）：** 对照固定上游 AnalyzeUrl.analyzeUrl/executeStrRequest，URL option js 返回 null 时不覆盖已解析 URL；bodyJs 返回 null 时写入字符串 null。新增 2 项 SourceHttpGateway 测试源码，累计 13 项，未执行。
- **0875（第二阶段 AnalyzeUrl URL option headers 值转换）：** 对照 UrlOption.getHeaderMap 后的 entry.value.toString() 行为，headers 的 null 值转换为字符串 null，字符串/数字/布尔值保留其标量文本；复杂对象/数组仍 fail-closed。新增 1 项 resolver 测试源码，LegadoUrlResolverTest 累计 31 项，未执行。
- **0874（第二阶段 AnalyzeUrl baseUrl options 边界）：** 对齐固定上游 AnalyzeUrl.init：source baseUrl 中首个逗号后紧跟 JSON 对象的 options 后缀在 URL 解析前剥离，不会被误当成当前请求的 method/headers/body；新增 2 项 resolver 测试源码，LegadoUrlResolverTest 累计 30 项，未执行。
- **0873（第二阶段 AnalyzeUrl 可选网络 options 语义）：** 对照固定上游 AnalyzeUrlNetworkOptions 与 UrlOption getter，timeout 接受正整数/整数字符串/整数值浮点并忽略非法或越界值；followRedirects 对无效/null 返回 null；webView 仅 null、空串、false、字符串 false 视为关闭，其余启用并继续 fail-closed；dnsIp/resolveIp/type/webJs 仅非空配置时拒绝；charset/origin/js/bodyJs 空白值归一化为 null。新增 5 项 resolver 测试源码，LegadoUrlResolverTest 累计 28 项，未执行。
- **0872（第二阶段 AnalyzeUrl 元数据请求透传修复）：** 修复 SourceRequestFactory 的 origin/serverId named-argument 签名不匹配，并将两项元数据继续写入 SourceHttpRequest；既有测试包含 origin/serverId 断言，未执行。
- **0871（第二阶段 AnalyzeRule scalar URL 结果语义）：** 对照固定上游 AnalyzeByJSoup.getString0、AnalyzeRule.getString(isUrl=true) 与 NetworkUtils.getAbsoluteURL(URL?, String)，新增独立标量 URL 结果适配器：只取首项；无结果/空白结果回退 baseUrl；非空结果相对 redirectUrl 解析；保留 HTTP(S) 与 base64 data URL；有 redirectUrl 时丢弃 javascript 前缀；无 redirectUrl 时仅 trim。新增 6 项测试源码，未执行；尚未接入生产 dispatcher/gateway。
- **0870（第二阶段 XPath typed collection 保真）：** 新增 `XPathRuleEvaluator.evaluateNodes(): EngineResult<List<JXNode>>`，组合分支直接传递原始 JXNode；原 `evaluateElements(): List<String>` 改为兼容转换层。新增 `evaluateSourceRuleXPathNodes`，仅接受静态 XPath SourceRule 分支，混合 CSS/JSON/Regex 明确拒绝。新增 4 项 XPath 测试源码，覆盖 Number/Boolean/String 类型、组合节点保真、SourceRule 分派与旧字符串适配；XPath evaluator 测试源码累计 11 项。未执行测试；尚未接入生产 `AnalyzeRule.getElements` 完整链。
- **0869（第二阶段 XPath 解析上下文与 collection 回归）：** 对照固定上游 `AnalyzeByXPath.strToJXDocument`，补齐 XML 声明触发 XML parser、HTML 使用 Legado `SourceHtmlParser` TagSet、`</td>`/`</tr>`/`</tbody>` 片段补齐 table/tr 外壳；新增 XML 大小写敏感、td 片段和 collection 顺序/重复/错误传播 3 项 XPath 测试源码。collection adapter 仍将 JXNode 转为字符串，尚未复现上游 `getElements()` 原始节点对象返回；未执行测试。
- **0868（第二阶段 JSONPath collection 列表语义）：** 对齐固定上游 `AnalyzeByJSonPath.getList()`：collection 只接受列表结果，不把单对象/标量包装成单元素列表；保留列表中的 null 槽位与重复项，输出边界将 null 表示为 `null`，`%%` 交错仍按上游跳过 null。新增 2 项 JSONPath evaluator 回归测试源码，未执行。
- **0867（第二阶段 CSS collection 错误传播）：** 集合选择器改用结果感知组合执行；`&&`/`%%` 任一分支解析失败会向上传递 Failure，`||` 仍允许后续有效分支 fallback。新增 CSS evaluator 1 项回归测试，覆盖拼接/交错失败传播及 fallback；未执行测试。
- **0866（第二阶段 AnalyzeUrl 元数据贯通）：** 将 origin/serverID 从 LegadoResolvedUrl 继续传递至 SourceHttpRequest，供上层来源/WebDAV 解析使用，不映射为 HTTP header/body。新增 factory 传播测试源码；未执行测试。
- **0865（第二阶段 AnalyzeUrl 元数据保真）：** 对照固定上游 AnalyzeUrl.UrlOption，origin 与 serverID 不再在 URI 解析时静默丢弃；作为独立元数据保存在 LegadoResolvedUrl，不错误映射为 HTTP header/body。新增 2 项测试源码（正常元数据保留、非整数 serverID 拒绝）；未执行测试。
- **0864（第二阶段 CSS SourceRule 值后缀边界）：** 对齐上游 `AnalyzeByJSoup.getResultLast`：scalar SourceRule 的默认 CSS 规则若无最终 `@value` 后缀返回空结果，不再擅自把裸 selector 当作 text；显式 `@CSS:` direct selector 必须带最终 value suffix，否则 fail-closed。通用 `CssRuleEvaluator` 继续保留旧版 bare-selector-to-text 便捷行为，避免破坏既有非 SourceRule 调用。新增 dispatcher 1 项测试源码；未执行测试。
- **0863（第二阶段 JSONPath collection 值类型）：** 对照上游 `AnalyzeByJSonPath.getList` 的对象返回语义，collection adapter 对 String/Number/Boolean primitive 输出不再添加 JSON 引号，Map/List/Array 等复合值仍序列化为独立 JSON fragment，保持原始顺序和重复项；避免把字符串章节/书名误传成带引号的 JSON 文本。新增 JSONPath evaluator 1 项测试源码；未执行测试。
- **0862（第二阶段 JSONPath 内嵌规则与空项保序）：** 对照固定上游 `AnalyzeByJSonPath.innerRule("{$.")`，补齐平衡 `{...}` 内嵌 JSONPath 求值、多 token 顺序替换、组合分支内插值和无成功替换时回退原 JSONPath；scalar JSONPath 列表保留空字符串项与原顺序，不再提前过滤；tokenizer 结构错误转换为受控 Failure，空 SourceRule scalar/collection 入口返回空结果。新增 JSONPath 5 项、dispatcher 2 项测试源码；未执行测试。
- **0861（第二阶段 CSS selector 上游模式与属性值）：** 在解析结果中保留 `@CSS:` direct-CSS 标记，避免被误当成默认模式的 `@` 链式 selector；SourceRule scalar 提取 `href/src` 返回原始属性值，URL 绝对化留给 `AnalyzeRule.getString(isUrl)` / AnalyzeUrl；`href/src` 与普通属性一样过滤空值并去重。通用 CSS evaluator 保留默认 URL 归一化行为以兼容既有调用。新增 CSS 1 项、dispatcher 3 项测试源码；未执行测试。
- **0860（第二阶段 Regex collection 捕获行）：** 对照固定上游 `AnalyzeByRegex.getElements`，新增 `evaluateRows`，保留每次匹配的二维结构（group 0 + 所有捕获组），并按 `&&` 中间阶段先拼接完整匹配、最后阶段逐条输出捕获行；通用 Regex 保留平衡字符类分段，而 SourceRule 专用入口按上游字面 `&&` 拆段；加入匹配数、捕获组数、输出量、阶段数与共享 deadline 限制。新增 `evaluateSourceRuleRegexRows`，仅接受 all-in-one 前置冒号 Regex 单段规则，执行 `@put` 后返回二维捕获行；无法保真表达的动态 makeUp token、替换后缀和非 Regex 模式明确拒绝。新增 Regex evaluator 5 项、dispatcher 3 项测试源码；未运行 Gradle/测试/CI。
- **0859（第二阶段 SourceRule 执行链接入，源码登记非验证）：** 将 preparer 接入 scalar/string dispatcher，按 segment 顺序执行 @put、@get、{{ }}、捕获组、JS/WebJS 回调、CSS/XPath/JSONPath 选择及替换后缀；补齐仅替换后缀 segment 继续使用前段结果的行为。新增 collection-root context overload：按上游 getElements 仅执行 @put，不执行 makeUpRule 或替换；支持静态 CSS/XPath/JSONPath 和 JSON 数组形式的 JS/WebJS 返回，显式拒绝无法保真表达的 Regex 捕获行（由 0860 独立二维 API 处理）、动态 makeUp token、替换后缀和多段 collection。新增空替换后缀识别，避免 `##` 被误判为静态规则。新增 dispatcher 11 项、parser 1 项测试源码；未运行 Gradle/测试/CI，JS/WebJS 仍需宿主回调，未接生产 Rhino。
- **0858（第二阶段混合规则与 SourceRule 边界）：** 对照固定上游 `RuleAnalyzer.splitRule`，补充首个顶层分隔符驱动的混合 `&&`/`||`/`%%` 递归顺序夹具；修正 `$0` 必须保留字面量、`$1–$99` 才是捕获引用，并对齐捕获列表缺项/非列表回退；修正 `###` 首次替换无匹配返回空、无效正则返回 replacement。新增组合规则 2 项、parser 1 项、preparer 3 项测试源码；未运行 Gradle/测试/CI。
- **0857（第二阶段 SourceRule 动态预处理）：** 新增回调驱动的 SourceRule preparer，按上游顺序执行 @put 值求值/写入、@get 变量读取、$1–$99 捕获引用、{{ }} 内嵌 JS/规则引用（包括单斜杠 XPath），并在动态展开后拆分 ## 替换后缀；新增首次替换语义适配（### 只返回首个匹配片段、无匹配为空）。新增 5 项 preparer 测试源码；未运行 Gradle/测试/CI，尚未接入生产规则链。
- **0856（第二阶段组合结果行数对齐）：** 复核固定上游三个 selector evaluator，确认 `%%` 的交错行数严格取首个非空分支的 `indices`，而不是所有分支的最大长度；修正通用 `RuleCombinationEvaluator` 的递归、结果感知和普通三条执行路径，新增空首分支回归测试，并同步修正 SourceRule 组合预期。未运行 Gradle/测试/CI。
- **0855（第二阶段组合 SourceRule 执行）：** 将固定上游 `RuleAnalyzer` 的组合分支语义接入静态 SourceRule：`||` 首个非空分支、`&&` 结果顺序拼接、`%%` 按索引交错，行数以第一个非空分支为上限（后续分支更长的尾部不追加）；每个分支独立继承/识别 CSS、XPath、JSONPath 模式。补齐 scalar/collection、XPath→CSS 回退、JSON 模式继承和选择器引号/括号内运算符边界测试。parser 12 项，dispatcher 本阶段 6 项新增测试源码；未运行 Gradle/测试/CI。
- **0854（第二阶段组合规则边界）：** 静态 SourceRule 适配器现在检测顶层组合运算符；组合规则尚未接入上游分支语义时明确 fail-closed，新增 1 项 dispatcher 回归测试。parser fixture 11 项、dispatcher 新增测试 5 项；未运行 Gradle/测试/CI。
- **0853（第二阶段集合根适配）：** 为静态 SourceRule 增加独立 collection-root 执行入口，按 CSS/XPath/JSONPath 类型调用对应集合 evaluator；保留 scalar 与 collection 两种调用语义，新增 1 项 dispatcher 回归测试。parser fixture 11 项、dispatcher 新增测试 4 项；未运行 Gradle/测试/CI。
- **0852（第二阶段静态规则接入）：** 将 SourceRule parser 的单段静态 selector 子集接入 dispatcher；只允许 CSS/XPath/JSON 静态表达式，动态变量、JS/WebJS、Regex、替换后缀和多段规则 fail-closed。补齐 JSON 内容上下文跨 JS/WebJS 分段传递，新增 1 项 parser 边界测试和 3 项 dispatcher 测试。parser fixture 共 11 项；均未运行 Gradle/测试/CI。
- **0851（第二阶段 SourceRule 边界夹具）：** 在 0850 的 syntax-only parser 上新增 4 项固定上游边界测试源码，覆盖 malformed @put 的移除行为、多段 @put 后值覆盖、捕获组与替换后缀隔离、额外 ## 分隔符保留；parser fixture 共 10 项。未运行 Gradle/测试/CI，未接 dispatcher。
- **0850（第二阶段规则解析基础）：** 新增固定上游 AnalyzeRule.SourceRule 语法解析器骨架，覆盖 Mode 分类、splitSourceRule 的 <js>/@js:/@webjs: 分段、@put 字符串变量、@get:{}、{{ }}、$1–$99 捕获组引用和 ## 替换后缀；只解析不执行 JS/变量。新增 6 项 parser fixture 源码；未运行 Gradle/测试/CI，尚未接入 selector dispatcher 或生产链。

- 0726：六类 BookSource Room rule converter typed round-trip、legacy JSON-string 和跨列类型拒绝测试源码已补齐；未执行。
- 0727：六类 BookSource 规则编辑后无损导出矩阵已补齐；未执行。
- 0728：完成 Room 单一数据所有者、身份键、事务和迁移边界静态审计。
- 0729：已新增独立 `LegadoCoreDatabase`（`legado-core-v1.db`，schema v1）、四实体 102 列映射、DAO、converters、raw JSON extension、Room-backed BookSource repository 和旧 AtomicFile 幂等迁移；`FileBookSourceCatalog` 已改为 Room facade。
- 0730：修复 `LegadoCoreModelStore.saveBook` 对同一 `bookUrl` 使用 REPLACE 导致章节外键级联删除的问题；同 URL 改为 Room UPDATE，仅新 URL/`(name, author)` 身份冲突沿用上游 REPLACE。扩展 Android Room 回归矩阵：更新后 TOC 保留、future Book 字段保留、Book/Chapter/SearchBook raw 扩展随父行级联清理、SearchBook 过期清理同步删除 raw 扩展；未执行。
- 0831：新增 `LegadoCoreModelStore.searchBook(bookUrl)` 单条 SearchBook 读取入口；在单一 Room transaction 中校验 typed/raw 身份集合、BookSource 父项和已知字段投影，保留 future 字段；新增 Instrumentation 测试源码，Android Room 测试源码总数 58 项，未执行。
- 0832：复核 Room/迁移 owner 边界并校正审计文档：`FileBookSourceCatalog` 已是 Room 兼容 facade，Book/Chapter/SearchBook 读取 API 已存在但尚未接入统一生产链；Badcat 收藏/文件夹/进度/书签/历史等仍未迁移。`hhmss.db` 无仓库 schema 证据，原版数据保持只读。此项为源码/文档审计，不是 CI 或测试通过。
- 0833：重新对照固定上游四个实体构造器与本地投影：BookSource 33、Book 34、BookChapter 17、SearchBook 18 个持久字段均逐项匹配；现有契约测试已覆盖字段名/类型。Room `exportSchema=true` 与 KSP `room.schemaLocation=$projectDir/schemas` 已配置，但 `app/schemas` 尚无生成文件，KSP/Room schema export 和测试仍未执行。此项为上游源码静态核对，不代表构建或测试通过。
- 0834：复核第一阶段模型/Room 源码和现有测试覆盖，确认主要阻塞仍是模型契约 59 项、Room JVM 15 项、Android Room Instrumentation 58 项未执行，以及没有 `app/schemas` 实际生成产物；修正唯一下一步入口。仅静态审查/文档校正，不代表测试或 CI 通过。
- 0835：重新统计 Android Instrumentation 测试源文件：`LegadoCoreRoomPersistenceTest` 58 项，独立的 `LegadoBookSourceMigrationTest` 5 项，合计 63 项；此前“58 项”仅指核心 Room 持久化类，遗漏迁移类。模型契约 59 项、Room JVM 契约 15 项保持不变。仅静态计数，不代表任何测试已执行。
- 0836：修复 `replaceBookAndChapters(previousBookUrl)` 在目标 Book 已存在时未校验待删除旧 Book 的 raw JSON 已知字段投影的问题；新增损坏旧快照拒绝删除及数据保留 Instrumentation 回归测试。Android Room Instrumentation 源码现为 64 项（核心持久化 59 + 书源迁移 5）；仅源码修改/静态核对，未执行测试。
- 0837：对照固定上游 `BookSource.kt`，发现本地 `LegadoUpstreamBookSource` 遗漏按 `bookSourceUrl` 的身份相等/hashCode，修复为与上游一致，并新增相同 URL 不同元数据仍相等、不同 URL 不相等及 Set 去重契约测试源码。模型契约测试源码由 59 项增至 60 项；未执行测试/Gradle/CI。
- 0838：对照固定上游 `ContentRule.toString()`，修复本地 `LegadoContentRule` 数据类默认字符串包含 `rawJson` 且无条件输出批量字段的问题；恢复上游字段顺序，并仅在批量字段至少一项非 null 时追加批量字段。新增普通/批量两种字符串契约测试源码；模型契约测试源码由 60 项增至 61 项，未执行测试/Gradle/CI。
- 0839：对照固定上游六类规则均为普通 data class 的字段相等语义，修复本地 Explore/Search/BookInfo/TOC/Content/Review 六类投影将内部 `rawJson` 纳入 `equals/hashCode` 的问题；仅比较上游持久字段，并新增六类规则 rawJson 格式差异相等及 hashCode 一致契约测试源码。模型契约测试源码由 61 项增至 62 项，未执行测试/Gradle/CI。
- 0840：对照固定上游六类 Rule 的构造器默认值及自定义 JSON deserializer 分支，新增缺省规则属性、空对象默认值、显式 null、legacy JSON-string 四种输入形态的契约矩阵；覆盖 ReviewRule.enabled 默认 false，以及六类规则在 BookSource 缺省时为 null。模型契约测试源码由 62 项增至 63 项，未执行测试/Gradle/CI。
- 0842：在集中静态审查的 ReplaceRule 分支发现 `LegadoReplaceRuleCodec` 缺省 `order` 错用 0，而固定上游 `ReplaceRule.order` 构造器默认 `Int.MIN_VALUE`；已修复并新增缺省值/显式 0 回归测试。ReplaceRule codec 测试源码 9 项，未执行。
- 0843：专用验证 Run #24 已实际执行集成契约测试（含模型契约 63 项与 ReplaceRule codec 9 项）、Room JVM 契约 15 项、KSP/schema export 和 Android Instrumentation Kotlin 编译；合计 JVM/集成测试 539 项全通过，生成 `app/schemas/.../1.json`。Android Instrumentation 未运行（0 项），因 API 35 模拟器安装测试 APK 时 `INSTALL_FAILED_VERIFICATION_FAILURE` 完整性验证超时。已在仅测试用 workflow 中关闭临时模拟器的包验证，Run #25 正在验证；第一阶段仍 PARTIAL / NOT VERIFIED。
- 0847：修复类型化 Book 更新时嵌套 ReadConfig 的旧 rawJson 覆盖新字段问题；保存前用嵌套旧 wire JSON 与当前 typed ReadConfig 执行 lossless merge，确保 Room 列与父快照都写入编辑值，同时保留 future 字段。修复提交 `20d20e2`；专用 CI #32 验证中。
- 0848：Run #31 完整通过：集成契约 524/524、Room JVM 15/15、Android Room Instrumentation 65/65；KSP/schema export 与 Android 测试编译成功。该运行基于 `8b4d32b`。
- 0849：Run #32 attempt 2 对 `20d20e2` 完整通过；再次核对 524 项集成、15 项 Room JVM、65 项 Android Room Instrumentation XML，全部零失败/错误/跳过；schema artifact 存在。第一阶段正式验收通过，进入第二阶段 AnalyzeRule / AnalyzeUrl。Book/Chapter/SearchBook DAO 接入统一生产阅读链仍属于后续第 4 阶段，不把它误作模型/序列化阶段失败。
- 0844：专用验证 Run #25 已实际执行 Android Room Instrumentation 64 项，35 项通过、29 项失败；集成/JVM 539 项、KSP/schema export、Instrumentation Kotlin 编译均通过。失败分析确认 Book 的 `latestChapterTime/lastCheckTime/durChapterTime` 与 SearchBook `time` 为上游动态构造默认值，原始 JSON 缺省时二次解码会误判 typed/raw 不一致；另修正测试中 REPLACE 触发外键级联、缺失来源父行、错误断言参数/JSON 节点类型及迁移备份预期。已补齐 Room 投影的 rawProjectionJson 基线、动态默认值校验、DAO UPDATE 和回归夹具；Android Instrumentation 源码增至 65 项（核心 60 + 迁移 5），Run #26 正在验证。第一阶段仍 PARTIAL / NOT VERIFIED。
- 0841：对第一阶段做整轮静态审查：复核四个核心实体字段/类型投影、六类 Rule 默认值与 primitive/legacy-string 分派、嵌套未知字段与原始 wire 文本保留、BookSource/Book/Chapter/SearchBook 的 Room mapper/DAO/typed-raw 校验、导入导出快照和 AtomicFile 迁移边界。未发现可由固定上游和当前源码直接证实的新缺陷；确认 Book/Chapter/SearchBook API 仍未接入统一生产链。模型契约 63 项、Room JVM 15 项、Android Instrumentation 64 项源码均未执行；KSP/Room schema export 无生成产物，未启动 Actions。第一阶段仍 PARTIAL / NOT VERIFIED。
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
- Run #5362（Actions Run ID `48439854707`）曾在 `app:compileDebugKotlin` 失败；后续已有专用 Layer-1 测试运行，不能用该旧失败替代当前验证证据。
- Rhino nested AJAX 的 Gate #1–#6 均未完成验证；Gate #4 request-policy roots parity 仍有差距；PoC-3 为 NOT APPROVED；生产 nested `java.ajax` 保持 fail-closed。

## 不可越过的边界

- 原版 APK、原版应用数据只读；新客户端独立包名、签名和数据目录，不覆盖原应用。
- 优先 GitHub；不使用低内存服务器作为主构建环境。
- 用户已授权专用 Stage 1 test-only workflow 的验证；此授权不包含 APK 构建 workflow、分发 APK、取消其他运行或第二层八大类验收。
- 不擅自修改 workflow；除已授权的专用 Stage 1 验证外，不启动/重跑/取消 CI。
- 先规划再成组修改；每次 update_file 前刷新目标 SHA；普通文档提交使用 [skip ci]。源码/测试存在不等于验证通过。
- 每次任务结束记录修改、实际验证证据、CI 状态、未解决问题和唯一下一步。

## 唯一下一步

继续第 2 阶段，不进入 Rhino/BaseSource。0870 已新增原始 JXNode typed collection API 与 XPath-only SourceRule 分派入口，但尚未接生产 AnalyzeRule.getElements。0871 对齐 scalar URL 结果首项/空值回退/redirectUrl 绝对化；0872 修复 origin/serverId 请求透传签名；0873 对齐 timeout/followRedirects/webView 与可选字段空值；0874 对齐 baseUrl options 后缀剥离；0875 对齐 URL option headers 标量/null 字符串化；0876 对齐 URL js/bodyJs 的 null 返回；0877 对齐 URL option js 先于 query 编码执行，保留 raw query 给脚本，transport 在脚本结果后按 charset 编码。

第二阶段测试源码仍未执行；JS/WebJS 尚未接生产 Rhino/WebView，多段 collection 与 collection makeUp token/替换后缀仍 fail-closed。下一步核对 header 覆盖/大小写语义、GET/HEAD query 与 POST form/body 编码路径及 URL js/bodyJs 错误/取消传播。不得启动 CI、构建 APK 或使用服务器；原版 APK 和数据保持只读。

继续第 2 阶段，不进入 Rhino/BaseSource。0861 已修正 @CSS direct selector 模式与 SourceRule href/src 原始属性值/去重边界；0862 已补 JSONPath 内嵌规则插值、组合分支和空字符串保序；0863 对齐 JSONPath collection primitive 与复合对象输出；0864 对齐 CSS SourceRule 的 value suffix 必需边界。现有 scalar/string 与 collection-root dispatcher 仍是受控适配层；JS/WebJS 尚未连接生产 Rhino/WebView，多段 collection、collection makeUp token/替换后缀仍 fail-closed。所有新增测试源码未执行。

0871 已对齐 AnalyzeByJSoup.getString0 首项/空串与 AnalyzeRule.getString(isUrl=true) 的空值回退 baseUrl、非空值按 redirectUrl 绝对化语义；新增 6 项 URL 适配测试源码未执行，独立适配器尚未接生产 dispatcher/gateway。0870 原始 JXNode typed collection API 仍未接入生产 AnalyzeRule.getElements。下一步继续逐项核对 AnalyzeUrl URL 解析、header 合并优先级、options 字段默认值与请求编码时序；下一步核对 AnalyzeUrl 的 baseUrl options 剥离、URL option headers 的合并时序和 UrlOption headers 值类型转换；随后核对 query/form 编码与 js/bodyJs 阶段边界。不得启动 CI、构建 APK 或使用服务器；原版 APK 和数据保持只读。
