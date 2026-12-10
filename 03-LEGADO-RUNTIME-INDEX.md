# 第三类 Legado Runtime CI 总索引

> 凡历史 CI、代码改动、测试或验收与第三类能力有关，全部纳入，不因旧分类或旧名称排除。按原始 CI 编号/历史顺序登记；每册最多 200 个纳入条目。

## 第三类范围
1. 模型/书源兼容：BookSource、Book、BookChapter、ReadConfig 序列化、导入导出。
2. 规则引擎：AnalyzeRule/AnalyzeUrl、CSS、XPath、JSONPath、正则、集合/标量、变量与替换。
3. Rhino/Legado JS：java.*、java.ajax、URL/卡片脚本、jsLib/mainJs、JS 扩展、隔离与生命周期。
4. HTTP/URL/Cookie/登录态：编码、重定向、headers、cookies、TLS、状态码、重试、超时。
5. 搜索发现：GET/POST、bookList、字段规则、分页。
6. 书籍详情：元数据抽取、详情脚本、目录 URL 解析。
7. 目录：多页目录、章节 URL、排序、去重、增量更新。
8. 正文阅读：正文提取、内容脚本、上下章、解码、替换及搜索→详情→目录→正文完整链路。
9. WebView/Android 桥：异步桥、验证码/登录页面交互、API 级别差异。
10. 缓存生命周期：写入、恢复、失效、清理、异常恢复。
11. Android 集成：接回 Badcat、保留既有 UI、JVM/模拟器/API/安装运行/端到端验收。
12. 导入诊断与回归夹具：书源导入兼容、分阶段错误、fixture 与回归。

## 每个 CI 的现行标注字段
- 原始 CI 编号、第三类子类、纳入理由。
- GitHub Actions Run ID、Attempt、workflow、触发事件、时间、URL、结论。
- Commit SHA、分支。
- 每个 Job/Step 的状态；明确成功、失败、跳过。
- 实际跑通的功能/API/调用链（写明输入、处理、输出，不能只写测试通过）。
- 测试类/用例/fixture、设备与 Android API 级别、命令。
- 失败日志、未执行步骤；区分应用缺陷与上游 403/404/429/5xx、TLS、超时。
- 书源探测/搜索/详情/目录/正文分阶段结果。
- 编译、单元、集成、Android/API、真实端到端分层验收。
- 日志、artifact、测试报告、代码路径及复核日期。
- 最终状态：已核实通过 / 部分通过 / 失败 / 运行中 / 待核查 / 缺证据。

没有证据的字段必须写“待核查”，不得推断。编译通过或单一 JVM 测试通过不等于端到端通过。

## 分册规则
- 本索引记录总进度；每册最多 200 个第三类纳入序号。
- 0001–0200：03-LEGADO-CI-0001-0200.md；0201–0400：03-LEGADO-CI-0201-0400.md；后续每册递增 200。
- 分册序号不是 GitHub run number；每项必须保留原始 CI 编号。

## 历史回填基线（来自此前交接，尚未本次逐条取证）
- #3200–#3225：26 条曾登记，现行字段/证据待复核。
- #3300–#3349：50 条曾登记，现行字段/证据待复核。
- 合计 76 条历史登记线索；不得直接视为已核实通过。
- #3226–#3299：74 条待逐项检查并判断是否第三类。
- #3350–#3357：8 条待补证。
- #3358–#3399：42 条待确认是否纳入。
- #3129 及更早历史：必须继续向前回溯；CI #3156 的旧交接状态曾为运行中，需核实最终结果。

## 当前总状态
- 唯一开发分支为 `main`；exact HEAD 每次开始任务时从 GitHub `refs/heads/main` 实时读取，不在索引中固定 SHA。
- 第三类第四册最新登记 0729（0601–0729，共 129 条，剩余 71 条）；0729 为 PARTIAL IMPLEMENTATION / NOT VERIFIED。
- 当前核心主线处于六阶段开发顺序的第 1 阶段：官方模型与无损序列化。Room/KSP/DAO/迁移测试尚未执行，Book/BookChapter/SearchBook DAO 尚未接入生产 search/detail/TOC 路径。
- 第三类范围已明确；历史全量回溯未完成。76 条历史登记线索仍须逐条按现行证据标准复核，不得直接视为已核实通过。
- 六阶段开发顺序以 `AGENTS.md` 和快速入口为准；历史 CI 分册只作可追溯证据，不替代当前主线，也不得导致阶段跳序。
- 真实逻辑与端到端调用链优先，不以源码存在或编译通过代替验收。
## 2026-11-24 历史回溯补充
- 已从 GitHub Actions 实际 job/step 与日志回填早期 Run #43705149699（SDK setup 失败）、#43707974288（contract tests + pinned Rhino restore + APK build 成功）、#43719899764（另含 bounded Rhino replacement host tests，成功）。三者已分别标记失败/部分通过/部分通过；均未证明真实书源端到端。
- 新增 CI 实现提交归档：0178e2c、c2055f5、f9f2e6c、8848c89、2583c81、37a24fd、504cd0d、563a6bd；具体功能与状态见 03-LEGADO-CI-0001-0200.md。
- 当前第三类纳入序号 0001–0142 有历史/本轮登记线索；其中 0077–0079 是已核查 job/step 的 GitHub Actions run，0080–0090 是已检查代码/测试/文档的历史提交。0001–0076 仍待按同一证据标准逐条复核。
- 下一步继续回溯更早的提交和 Actions 记录；不得把历史摘要中的 CI #3200 等编号与 GitHub Actions Run ID 混用。
## 2026-11-24 第二轮历史回溯补充
- 第三类纳入序号已扩展至 0142；分册 0001–0200 当前有 142 条登记线索。
- 0077–0079：3 条真实 GitHub Actions run，已核对 job/step 与部分原始日志；1 条 SDK 环境失败、2 条部分通过；未有真实书源端到端通过。
- 0080–0090：11 条更早的书源字段映射、规则路由、规则 tokenizer/组合行为实现/测试/文档提交。测试提交对应 combined status 与 PR-triggered workflow 查询均为空，因此标记缺证据/待核查，未记通过。
- 历史范围仍需继续追查；本轮 GitHub 仓库可检索历史目前追溯到项目早期的模型/规则基础提交，未找到历史交接中 CI #3129 等编号与 GitHub Actions Run ID 的映射关系，二者继续分开保存。

## 2026-11-24 第三轮历史补录
- 第三类纳入序号扩展至 0154；第一分册当前登记 154 条，剩余 46。
- 本轮补录 0143–0154：早期搜索服务、多页目录分页、CSS TOC 测试、持久化书源目录、搜索 URL 解析/测试、Android 开发阅读入口、search→detail→TOC→chapter fixture 测试、导入重复 ID 与字段类型校验。
- 上述提交的 combined status 均为空或未取得；测试代码与 fixture 链路不等于 CI 已运行，更不等于真实书源端到端验收。
- AGENTS.md 已重新读取；继续按其要求将搜索、详情、目录、正文分阶段核验，并区分应用缺陷与上游站点/网络故障。


## 2026-11-24 大规模回溯第四轮
- 第一分册已满：0001–0200，共 200 条。
- 本轮补录 0155–0200 共 46 条，按 GitHub commit created_at 顺序；范围包括 JSONPath/XPath 求值与组合边界、Legado URL 参数编码、regex deadline、书源导入去重/严格 UTF-8/5 MiB 限制、搜索 fixture 接线、章节安全 WebView 与阅读进度同步。
- 本轮检索 20 组关键词，初步得到 368 个去重提交候选；仅对其中按历史时间靠前且与第三类直接相关的 46 条完成本册登记，剩余候选继续去重、审 diff、分册登记。
- 新增记录未发现真实书源端到端验收通过证据；无 Actions 证据处保持待核查/缺证据。Run #43719899764 与已有纳入序号 0079 交叉引用，不重复当作新的 run 通过记录。
- 下一分册：03-LEGADO-CI-0201-0400.md，序号从 0201 开始。


## 2026-11-24 大规模回溯第五轮
- 第二分册已创建：03-LEGADO-CI-0201-0400.md。
- 新增 0201–0230（30 条），补回 platform-neutral ReadingEngine contract、CSS selector evaluator、source-scoped OkHttp/Cookie、详情服务、Android composition root、TOC/详情 URL 安全校验、详情→目录→正文本地 fixture。
- fixture 使用 fake HTTP，不能等同真实书源或 Android 设备端到端；无 Actions 证据处保持待核查/缺证据。
- 本轮另有 15 组检索、228 个去重命中；后续重点核查 TOC 安全/分页、Cookie 持久化与 Rhino bridge、mainJs/jsLib、PPRule、规则引擎和真实 source smoke。
- 本批为历史补录，部分提交日期早于第一分册末尾；纳入序号维持唯一追加，真实 commit 时间单独保留。需要继续制作全量时间线校正表。


## 2026-11-24 Actions 深度核查补充
- 新增 8 条独立 Actions 运行记录：原始 CI/run_number #3350–#3357，第三类纳入序号 0231–0238；每条保留 Run ID、commit SHA、Job ID、时间和 workflow URL。
- 8/8 assemble-debug jobs success；第三类 runtime unit suite、authentic Legado runtime model contract tests、RuleAnalyzer Android instrumentation、CookieManager API 28、WebView provider API 35、APK assemble/DEX RuleAnalyzer class verification steps 均 success。
- 8 次日志均确认笔仙阁 GBK POST search→detail→TOC AJAX→chapter content 与品书斋 search→detail→1650-chapter TOC→chapter content 两条指定 live smoke PASS。#3350 artifacts 已检查，包含 13.45 MB APK、unit test reports、API28/API35 RuleAnalyzer instrumentation reports、JS ABI/dependency closure 与 live source smoke reports。
- 同一公共源 sweep 中仍存在站点 403/444/404、TLS/timeout、redirect loop 和空结果；这些被分阶段记录，不归因于引擎功能，也不把单个 PASS 泛化为所有书源兼容。
- 第二分册目前登记 38 条（0201–0238）；继续大规模关键词与 CI 历史回溯。


## 2026-11-24 大规模 Actions 区间复核：#3358–#3399
- 第二分册新增 42 条独立 CI 记录（纳入序号 0239–0280），对应 Actions run_number #3358–#3399。
- 区间结论：38 success、2 failure（#3361、#3389）、2 cancelled（#3398、#3399）。
- 38 次成功 run 均逐条核对 assemble-debug Job 的 53/53 step summaries 为 success；38 份 job logs 均逐条确认笔仙阁 GBK POST search→detail→TOC AJAX→content 与品书斋 search→detail→TOC→content 两条指定 live smoke PASS。
- #3361 因 Kotlin Parcelize Gradle plugin 2.4.20 无法解析而在 contract unit tests 阶段失败，后续步骤跳过；#3389 因 Maven Central HTTP 429 无法下载 Robolectric native runtime dependency，unit suite 在依赖解析阶段失败；#3398/#3399 在 Android SDK platform/build-tools 安装时被取消，后续验收跳过。
- 公开源 sweep 的 403/444/404/timeout/空结果与上述两条指定书源 E2E 分开统计，不归咎为通用引擎缺陷。
- 第二分册当前登记至 0280，共 80 条（0201–0280）；下一轮继续 #3400 之后和历史提交/测试线索，并补查原始 CI #3129 及更早。


## 2026-11-24 Actions 深查：#3400–#3431
- 第二分册新增 32 条（纳入序号 0281–0312），对应 Actions run_number #3400–#3431；head commits 均为 docs 类历史回填/索引变更，因此作为仓库快照 CI 证据登记，不宣称这些提交增加了 runtime 功能。
- 区间统计：11 success、3 failure（#3409、#3410、#3414）、18 cancelled。
- 11 个成功 run 均核对 53/53 steps success；逐条 job logs 均有笔仙阁与品书斋四阶段 live E2E PASS。
- #3409 的 SharedPreferencesSourceScriptKeyValueStoreTest 两项失败；#3414 的 SourceLoginSessionTest 多项失败，涉及 source namespace cleanup 与 login/session 迁移、加密、header/cookie 行为，属于真实单元测试回归线索。
- #3410 API 35 WebView instrumentation 失败，日志见 emulator ADB device offline；需区分 runner 环境故障与功能缺陷。
- 18 个取消 run 无完整验收结论；连续 push 并发取消/部分 run 未创建 job。
- 第二分册当前登记至 0312，共 112 条（0201–0312）。


## 2026-11-24 大规模历史代码回溯补录：0313–0373
- 新增 61 条，第二分册登记至 0373，共 173 条，剩余 27 条。
- 覆盖章节同章多页正文、URL cycle/redirect/fragment 安全、per-source durable Cookie、章节缓存 freshness/offline fallback、Login UI v2/mainJs、source login session helpers、java.getCookie、PPRule protobuf/video/comic 子集、Kuwo/Bixiange live smoke 脚本。
- PPRule 是 Badcat 自有媒体规则邻接能力，单独标注，不与 Legado RuleAnalyzer 完整兼容混为一谈。
- 测试源码和文档不当作测试通过；live smoke 脚本需与 Actions head_sha/run/job/log 做一一映射后才能标记通过。


## 2026-11-24 Live source smoke SHA→Actions 映射补充
- 新增 0374–0377 四条独立 Actions 记录，映射 #2147（success）、#2114/#2122/#2132（cancelled）到具体 live smoke commits。
- #2147：26/26 steps success；笔仙阁与品书斋真实 search→detail→TOC→content PASS；上传 235-source corpus 中精华书阁 1/4 完整通过，另外 3 个候选超时；public source GET sweep 14 个、8 个非空 HTTP 200。
- #2114/#2122/#2132 均未完整执行相关 smoke；取消不记通过。#2147 的 workflow 版本不含后续完整 API28/35 instrumentation 与完整第三类 app unit suite。
- 第二分册登记至 0377，共 177 条，剩余 23 条。


## 2026-11-24 大规模回溯第六轮：0378–0400
- 第二分册补录 23 条并封册：0201–0400，共 200 条。
- 补齐 PPRule 两阶段视频/剧集解析、漫画 URL 安全、protobuf 未知 group 保留与嵌套字段预算；source CookieJar 内存容量上限；Rhino 中文转换、source variables、ajax/KV/time/cookie helper；URL options suffix、相对 java.get URL、TOC 增量加载、importScript 与 WebView UA。
- 对历史 Actions runs #1880–#2187 按 head_sha 检索，未找到本批 23 个 commit 的精确 run 映射；全部按证据缺口登记，不宣称通过。
- 新建第三册：03-LEGADO-CI-0401-0600.md，下一条从 0401 开始。
- 本轮 15 组关键词搜索得到 323 个第二册未登记候选；与第一册合并去重后仍有 290 个候选提交待逐项审查。候选数不等于有效第三类条目。


## 2026-11-24 大规模回溯第七轮：0401–0559
- 第三分册 `03-LEGADO-CI-0401-0600.md` 新增至 0559，共 159 条，距离封册 0600 还差 41 条。
- 本轮补齐 11/18 Rhino Java selector bridge、put literal/selector、direct @get、全文 replaceRegex、原生 JS Array、source cache/Cookie mutation/file cache、WebView UA、JSONPath URL placeholder、Nyasama public source smoke、Legado embedded selector dispatch、multi-class selector、公开 source compatibility corpus，以及 11/19–11/20 source closure 架构 gate。
- 本轮新增并核实了 11/18–11/20 多组 Actions：#1886（392 tests 中 4 failed）、#1899（Rhino extension Kotlin 编译失败）、#2080（Nyasama JSON search fixture 1 failed）、#2205（CssRuleEvaluator.kt:328 Missing return statement）；这些是真实代码/测试缺陷线索，不能归为外部网络故障。
- #2097/#2101 的 public source smoke step 虽随 job success 结束，但脚本自身分别出现 simple_css / re 未定义，必须记为 probe 部分失败。
- #2135/#2140/#2187/#2208/#2942/#3441 的两条固定真实书源（笔仙阁、品书斋）四阶段 search→detail→TOC→content 有 PASS；上传 235-source 语料每次抽样只有 1/4 PASS，不能宣传全量书源通过。
- #2942 source-closure 审计统计 1,186 source files、16/16 seeds、661 reachable files、6,303 import edges；文档明确不是 compiler-complete closure，不能作为 upstream 完整运行时编译通过证明。
- 最新清单 push 触发的 #3438–#3452 另登记 15 条：1 success（#3441）、13 cancelled、1 in_progress（#3452）。#3452 最后检查仍在运行，结论未定。
- 当前分册进度：第一册 0001–0200、第二册 0201–0400、第三册 0401–0559；第三册余 41 条，满 200 后创建 `03-LEGADO-CI-0601-0800.md`。


## 2026-11-24 第三册封册与第四册启动：0401–0600
- 第三册 03-LEGADO-CI-0401-0600.md 已补满 200 条（0401–0600），封册。
- 本轮历史回溯新增 11/15–11/17 的 Legado tokenizer、selector-only adapter、URL resolver、HTTP query/form encoding、Rhino sandbox、Rhino source isolation、jsLib lexical scope、bounded replacement host、安全访问限制等 41 条（0560–0600）。
- 早期 #9–#360 的大量 Actions run 均因 setup Android SDK 的 sdkmanager tools package not found 而失败，后续 tests/APK skipped；不得当成功验收。
- #500/#501 contract test 编译失败（SourceChapterContentServiceTest.kt:115 lambda 签名不匹配）；#507 app compile 因缺少 androidx.annotation.Keep 失败；#519 Rhino security test 9 项中 1 项失败；#520/#521/#522 后续 bounded Rhino tests/build 通过。
- #517/#520/#521/#522 仅证明 bounded replacement Rhino host 的类访问、ProcessBuilder 实例化阻断、timeout recovery、System dangerous methods 阻断；不等于完整 Legado Java ABI。
- 新建第四册 03-LEGADO-CI-0601-0800.md，下一条从 0601 开始。
- 当前分册进度：0001–0200、0201–0400、0401–0600；第四册开始为空册。


## 2026-11-24 第四册回溯进度：0601–0647
- 第四册 03-LEGADO-CI-0601-0800.md 已新增 47 条（0601–0647），剩余 153 条容量。
- 新增 11/15–11/18 早期历史：Rhino Android module/Gradle integration、AnalyzeUrl js/bodyJs、Cookie storage limits/clear/nullable key、WebView purification bridge、Legado @@/chained/index selector、PPRule regex/XPath/video/comic extraction 与安全 redirect、章节正文 fail-closed/raw get。
- 早期 #225–#246 等 Actions 多因 setup Android SDK 的 sdkmanager tools package not found 失败；未执行测试/APK。#1285/#1417/#1588/#1657/#1697 等成功仅代表相应 bounded tests/build。
- 最新 #3452 已完成，结论 cancelled：contract tests、Rhino host tests、APK build/upload 成功，但 Nyasama smoke 被取消，public probe 与后续 E2E skipped；故只能记部分通过。
- #3453–#3457 新增 5 条 ledger-triggered CI：#3454 部分通过（Feisuzhong E2E PASS，Pinshuzhai E2E cancelled）；#3457 笔仙阁与品书斋 E2E PASS、tests/APK success，但 235-source corpus step cancelled，run conclusion cancelled。
- 当前分册：0001–0200、0201–0400、0401–0600 已封册；第四册 0601–0647，剩余 153 条。


## 2026-12-09 第四册继续：第三类纳入序号 0648
- 第四册新增 0648；当前登记范围 0601–0648，共 48 条，容量剩余 152 条。
- 0648 对应 Rhino 专用 nested eval API 与引擎上下文恢复测试源码；该 API 是 nested java.ajax js/bodyJs 的前置能力，不代表后者已接入。
- 本轮没有 Actions/CI 证据；测试和编译待执行。不得将源码存在误记为测试通过。
- 当时误写的新增条目序号 0648 已更正为 0690；第四册连续登记范围为 0601–0690。历史条目仍有待核查/缺证据项，登记总数不等于通过数。


- 代码复核修正：保留原 `evalSuspend(String, VarScope)` 的 `@Throws(ScriptException::class)` 注解归属，并将递归上限测试断言收紧为 `RhinoRecursionError`（该类型继承 `Error`，不是 `RuntimeException`）。仍未运行测试/编译。


## 2026-12-09 第四册序号校正与最新进度
- 复核第四册全部条目标题：原有连续范围为 0601–0689（89 条）；本轮 Rhino nested eval 新增条目正确追加为 0690。
- 当前第四册登记范围 0601–0690，共 90 条，剩余 110 条容量。此前误将新条目标记为 0648，已在第四册更正为 0690；原有 0648–0689 不变。
- 0690 对应 Rhino nested eval 引擎前置实现与测试源码。新增主动协程取消检查和 nested eval 内部同线程/同 Context 断言；仍未运行 Gradle 或 CI，状态为待验证，不计为通过。
- 第三类总登记条目数不等于通过数；历史记录仍按真实 Actions job/step 与测试证据分别标注。


## 2026-12-09 第四册最新进度：第三类 0691
- 新增 0691：冻结 Rhino Java helper JVM ABI 清单，并增加反射对照测试源码；覆盖运行时注入的 java/source/cache/cookie helper 与返回包装类。
- Manifest/测试尚未运行，不能记为 ABI gate 通过；未启动 CI。第四册范围更新为 0601–0691，共 91 条，容量剩余 109 条。

- 0691 ABI inventory 复核补充：selector list wrapper 继承的 Java 21 AbstractList/Collection/List/Iterable 公共方法纳入 manifest；反射测试改为检查继承方法，排除 Object、synthetic/bridge/static。未执行，不能记为通过。


## 2026-12-09 第四册最新进度：第三类 0692
- 0692：Legado URL `retry` 默认修正为 0；reading engine composition root 不再注入默认重试/截断显式 retry；新增 factory-level request-policy 测试源码。
- 测试未运行。完整两个 Android composition roots parity 仍待补齐；第四册当前范围 0601–0692，共 92 条，剩余容量 108 条。


## 2026-12-09 当前状态补充（纳入序号 0693）
- 0693：修正 `BadcatReadingEngineFactory` 的 java.ajax timeout 覆盖，使两个 Android composition roots 直接使用相同 `LegadoUrlResolver + SourceRequestFactory` 请求构造；gateway app test 增加默认/显式选项测试源码。
- 该改动尚未 Gradle 编译/测试；reading root 独立 JVM integration seam 尚缺，双根同输入实际请求 parity 未通过，不得将 gate 标为完成。
- 第一层其余 gate 与 Rhino ABI manifest 均待执行；PoC-3 NOT APPROVED。未启动 CI、未构建 APK、未开始第二层验收。
- 第三类最新纳入序号：0693（本序号与原始 CI 编号、Actions Run ID 分开管理）。


## 2026-12-09 当前状态补充（第三类纳入序号 0694）
- 0694：新增共享 `LegadoJavaAjaxRequestAdapter`，reading/gateway composition roots 共用 URL option 解析、SourceRequestFactory 构造、HTTP 2xx 检查和 8 MiB body 上限；增加四项 adapter 测试源码。
- 两根传入的 client 仍不同：reading root 使用 durable login-session wrapper，gateway root 使用注入 client；登录态/Cookie 装饰差异需独立覆盖。
- 测试未运行；PoC-3 NOT APPROVED。未触发 CI、未构建 APK、未开始第二层验收。
- 第三类最新纳入序号：0694。


## 2026-12-09 当前状态补充（第三类纳入序号 0695）
- 0695：新增 `RhinoHostFailure` typed envelope，修复 java.ajax adapter 丢失 EngineErrorCode/cause；Rhino runtime cause-chain 恢复 typed failure，并优先保留 CancellationException。
- 新增 adapter/runtime 测试源码覆盖 transport code/cause、HTTP 503、响应超限和 Rhino 包装后的 NETWORK 恢复；尚未 Gradle 编译/执行。
- PoC-3 NOT APPROVED；未触发 CI、未构建 APK、未进入第二层。
- 第三类最新纳入序号：0695。


## 2026-12-09 当前状态补充（第三类纳入序号 0696）
- 0696：扩展 Rhino java.ajax typed host error gate 测试源码，覆盖 INVALID_SOURCE、UNSUPPORTED_RULE、RULE_TIMEOUT 的错误码恢复，以及 parent cancellation 经 Rhino wrapper 后仍传播为 CancellationException。
- 测试源码未执行；PoC-3 NOT APPROVED；未触发 CI、未接 nested AJAX、未进入第二层。
- 第三类最新纳入序号：0696。


## 2026-12-09 第四册最新进度：第三类 0697

- 0697：修正 Rhino wrapper cause chain 中嵌套 host timeout 与父 Job cancellation 的优先级。先检查 evaluation Job；父 Job 已取消则保留父取消；父 Job 仍活动时，识别嵌套 TimeoutCancellationException 并返回 RULE_TIMEOUT。
- 新增两项回归测试源码；未运行 Gradle/测试，不能记为 gate #6 通过。未启动 Actions、未使用服务器、未构建 APK、未进入第二层。
- 第四册范围 0601–0697，共 97 条，容量剩余 103 条；第三类最新纳入序号 0697。


## 2026-12-09 当前 main 与第三类最新状态（0698）

- 本轮开始 main HEAD：`4f712490a3254e760a5681fc3ff8ab0bde381f43`；本轮结束 main HEAD：`0250ff72ef296b79de9b9bc012b2793300829470`；第三类 0697 已提交后，当前新增 0698 修复 `java.ajax` URL option `js`/`bodyJs` 被静默忽略的问题。
- `LegadoUrlResolver` 会解析两种脚本字段；`SourceRequestFactory` 仅构造静态 HTTP 请求；`LegadoJavaAjaxRequestAdapter` 原先未处理脚本字段。0698 现于 nested evaluator 未批准时返回 typed `UNSUPPORTED_RULE`，确保零请求；增加相应测试源码。
- 普通 `SourceHttpGateway` 已有 URL js-before-request / bodyJs-after-response 实现，但 nested `java.ajax` 不可据此视为兼容。PoC-3 gate #1 app-level no-second-source-Mutex 证明和 gate #2 nested ajax 时序/请求次数测试仍未完成。
- 0698 仅源码修改；Gradle/单测未执行，未启动 Actions、未使用服务器、未打 APK。PoC-3 NOT APPROVED。第三类最新纳入序号 0698；第四册范围 0601–0698，共 98 条，剩余 102 条。


## 2026-12-09 Gate #1 应用层嵌套执行架构审查（第三类 0699）
- `java.ajax` 同步 host callback 仍运行在 Rhino 线程；`RhinoSyncHttpBridge.execute` 才是切换到 IO transport 的边界。
- nested evaluator 必须在同步 callback 中捕获并复用当前 scope，通过 `RhinoScriptEngine.evalNested` 执行；HTTP bridge 只处理纯 transport。URL-js 在 transport 前执行，bodyJs 在响应返回原 Rhino 线程后执行。
- 需拆分 adapter 的同步准备阶段与 suspend transport 阶段；严禁 nested callback 调用 `runtime.evaluate()` 重新获取 `sourceLocks[source.id]`。
- 第三类最新纳入序号：0699；第四册 0601–0699，共 99 条，剩余 101 条。Gate #1 未通过，PoC-3 NOT APPROVED。


## 2026-12-09 Gate #1 应用层同步嵌套执行测试源码（第三类 0700）
- `RhinoSourceScriptRuntime` 新增可选 `sourceAjaxHostCall` 同步回调 seam；传入的 evaluator 直接调用 `RhinoScriptEngine.evalNested`，并复用当前 runtime scope。默认生产路径不变，仍走原 `sourceAjax` + `RhinoSyncHttpBridge`。
- 新增 `onSourceEvaluationLockRequested` 观测点与真实 runtime → `java.ajax` 测试源码，覆盖 active Rhino Context/线程保持、外层 lexical `let` 变量读写、host callback 参数和 source Mutex 请求次数为 1。
- 仅测试 seam，不接入 production composition roots，不实现 URL-js/bodyJs transport；0698 fail-closed 保持。未运行 Gradle/CI，Gate #1 尚未通过，PoC-3 NOT APPROVED。
- 第三类最新序号 0700；第四册 0601–0700，共 100 条，剩余 100 条。


## 2026-12-09 Gate #2 adapter 阶段拆分（第三类 0701）
- `LegadoJavaAjaxRequestAdapter` 提供同步 `prepare`、suspend `executeTransport`、同步 `complete` 三阶段；URL-js 可在 transport 前执行，bodyJs 在 response 返回后执行。旧 `execute()` 无 evaluator，继续 fail-closed。
- 新增 URL-js-before-transport、bodyJs-after-response、URL-js failure 0 request、bodyJs failure 1 request 测试源码。当前只证明 adapter 阶段契约，不证明 Rhino scope/Context/thread 集成，Gate #2 未通过。
- 未执行 Gradle/CI；生产 composition roots 不变；PoC-3 NOT APPROVED；第三类最新序号 0701。


## 2026-12-10 Gate #1/#2 应用层嵌套 AJAX 集成测试源码（第三类 0702）

- 新增应用层测试路径：`RhinoSourceScriptRuntime` optional host seam 连接 0701 `LegadoJavaAjaxRequestAdapter.prepare → executeTransport → complete`，内存 `SourceRequestClient` 作为唯一网络 fixture。
- 两个 nested script stage 通过 `evalNested(script,result)` 在同一 active `ScriptBindings`/Rhino thread/Context 执行；临时 `result` 属性在 finally 恢复。HTTP transport 通过 `RhinoSyncHttpBridge` 在 IO worker 执行。
- 修正 bridge 创建边界：只传 evaluation Job，避免 `RhinoContextElement` 被传播到 IO worker；保留父 Job cancellation/timeout 链接。测试要求 transport worker 的 `Context.getCurrentContext()` 为 null。
- 测试源码覆盖 URL-js → transport → bodyJs、URL 改写、响应 body 绑定、lexical state、外层 result 恢复、单 HTTP 请求、source Mutex 单次请求；0701 adapter tests 已包含 URL-js failure 0 request / bodyJs failure 1 request。
- production composition roots 未接入该 seam，nested `java.ajax` 未启用。当前唯一 Android workflow 会继续组装 APK 并执行 live-source probes，不符合 Layer-1-only 范围；未触发 CI，未运行 Gradle。验证 BLOCKED / NOT RUN，Gate #1/#2 未通过，其他 gate 未执行，PoC-3 NOT APPROVED。
- 第三类最新纳入序号：0702；第四册范围 0601–0702，共 102 条，剩余 98 条。

- 0702 补充应用层异常回归：bodyJs 在单次 transport 后抛错，确认 outer result 与 lexical source state 在 finally 后恢复并可由下一次 evaluate 读取。仅增加测试源码，未执行。


## 2026-12-10 第三类 0703：nested AJAX binding parity 风险登记
- 固定上游 `AnalyzeUrl.evalJS` 每次创建新 `ScriptBindings`，将本阶段 `result` 放在新 bindings，并链到 source jsLib shared scope / crypto fallback；与 0702 在外层持久 scope 临时覆盖 result 的实现不同。
- 0702 当前 `var result` fixture 不覆盖词法 `let/const result`；nested JS 访问/修改调用者 lexical `let` 的断言也未被上游语义证明。
- 0703 已登记：下一步先实现独立 child bindings 与 source shared-state parity，再补 scope isolation tests。仅静态核对，未执行测试；0702 Gate #1/#2 未通过，其他 gates 未执行，PoC-3 NOT APPROVED。
- 第三类最新纳入序号：0703；第四册 0601–0703，共 103 条，剩余 97 条。


### Actions 触发异常（2026-12-10）
- 0703 文档提交触发宽范围 Android workflow Run #5362（ID `48439854707`）。Job steps 包含 Layer-1 tests 后继续 APK assemble 和 live-source probes；不作为 Layer-1-only 验证，不据此标 gate 通过。
- 当前连接无取消该 workflow run 的可用动作；后续文档提交使用 `[skip ci]`。


## 2026-12-10 第三类 0704：nested AJAX child-binding parity 实现（源码未验证）
- 新增 source-specific nested shared scope，初始化 restricted crypto shim 与 jsLib；persistent rule scope 与每阶段 child scope 都链接到该 shared layer 和同一 source shared-global handle。
- 每个 URL-js/bodyJs 阶段创建新的 ScriptBindings，仅复制安全 host bindings/请求注入参数，并独立设置 baseUrl/result；不暴露调用者 rule scope 的 lexical/普通变量。
- 新增测试源码覆盖 var/let/const result、caller lexical isolation、child-local declaration、jsLib helper、shared globalThis、URL/body 阶段独立 scope 和 Mutex 单次请求。
- 未运行 Gradle/单测/CI；生产 composition roots 未接线；PoC-3 NOT APPROVED。第四册范围 0601–0704，共 104 条，剩余 96 条。


### 2026-12-10 Run #5362 failure evidence and source correction
- Run 5362 / ID 48439854707：contract unit tests、pinned Rhino artifact restore/hash verify、extension source restore 成功；bounded Rhino host step 在 app:compileDebugKotlin 失败，故实际单元测试未执行。
- 编译失败原因已定位为 BadcatReadingEngineFactory 缺 EngineResult import，以及 LegadoJavaAjaxRequestAdapter 跨模块 resolved.js smart cast。代码已修复，尚未重跑验证。APK/live probes 均 skipped。


### 2026-12-10 Run #5362 最终结果更新
- Run #5362 / ID 48439854707 已 completed / failure。contract unit tests、pinned Rhino artifact 恢复与哈希校验、Rhino extension sources 恢复成功；bounded Rhino host tests 步骤在 app:compileDebugKotlin 失败，实际单元测试未执行。
- 编译错误定位为 BadcatReadingEngineFactory 缺 EngineResult import、LegadoJavaAjaxRequestAdapter 对跨模块 resolved.js 的 smart cast 不允许；已在后续提交修复。APK assemble 与 live-source probes 均 skipped。
- 不重跑该 broad workflow；Run #5362 不计 PoC-3 gate 通过。


## 2026-12-10 第三类 0705：nested AJAX parent cancellation transport regression
- 新增运行时集成测试源码：从 RhinoSourceScriptRuntime 的 java.ajax host seam 进入 RhinoSyncHttpBridge，等待 transport 开始后取消 owning parent Job；断言 transport finally 被执行，异常保持 CancellationException 而非 RULE_TIMEOUT。
- 该测试补齐 Gate #3 对“父取消会取消 active transport”的组合路径覆盖；既有 typed host error code 测试继续覆盖 NETWORK/INVALID_SOURCE/UNSUPPORTED_RULE/RULE_TIMEOUT。
- 测试未编译/执行；不接生产 roots、不启动 CI、不构建 APK。Gate #3 未验证，PoC-3 NOT APPROVED。第四册范围 0601–0705，共 105 条，剩余 95 条。


## 2026-12-10 第三类 0706：Legado method fallback parity
- URL method 选项按固定上游改为 POST/HEAD 特殊处理，其余（包括 PUT/PATCH/PROPPATCH/REPORT/DELETE/OPTIONS/未知值）回退 GET；新增 resolver/request-policy 回归测试。
- 新增两个独立 adapter client wrapper 的 request equality 测试，验证共享 adapter 构造结果一致；不是 Android factories 直接集成测试，Gate #4 仍未完整。
- 未执行 Gradle/CI；PoC-3 NOT APPROVED。第四册 0601–0706，共 106 条，剩余 94 条。


## 2026-12-10 第三类 0707：AnalyzeUrl retry/timeout parity
- 默认 timeout 对齐上游 15s connect / 60s read / 15s write / 60s call；URL timeout 仅设置 read，derived call=max(60s,2×read)，cap Int.MAX_VALUE。
- 显式 retry 改为仅重试非 2xx、非 3xx 的完成响应；去掉额外 IOException 重试；response 在 retry 前已由 awaitResponse 消费并关闭。OkHttp 内建连接恢复仍保留。
- 移除 reading root java.get/java.request 隐藏 15s timeout 和强制 redirect override。HTTPS downgrade 安全阻断保留。
- 未运行 Gradle/CI；PoC-3 NOT APPROVED。第四册 0601–0707，共 107 条，剩余 93 条。


## 2026-12-10 第三类 0708：固定 Gson 与 BookSource 导入包装语义（源码未验证）
- 新增固定上游 INITIAL_GSON/GSON 转换器语义适配：String/Int/LocalDate coercion、六类规则对象/legacy JSON-string dispatch；保留 rawJson 无损载体。
- 新增 sourceUrls 导入包装、URL 条目校验和 BookSource list export fixture。
- 测试源码未运行，未启动 CI；第四册 0601–0708，共 108 条。


## 2026-12-10 第三类 0708 补充：BookSource codec 真实入口接线（源码未验证）
- LegadoBookSourceCodec 的实际 decodeObject 现映射固定上游 LegadoUpstreamBookSource + pinned Gson 转换器，保留原始 JSON 和本地导入安全上限。
- 更新 codec fixtures 以覆盖 upstream String/Int coercion、legacy rule object 和 array rule null fallback；测试未运行。


## 2026-12-10 第三类 0709：变更感知的递归模型无损导出（源码未验证）
- 新增基于原始投影与当前模型差异的字段合并，支持嵌套 ReadConfig/ParagraphAnchor 递归更新，保留未知字段与未改动显式 null。
- ReadConfig 独立保留 rawJson 并提供 lossless export。新增字段变更与未知嵌套属性 fixture，未运行。
- 第四册 0601–0709，共 109 条。


## 2026-12-10 第三类 0710：BookSource typed projection 回写与日期双向序列化（源码未验证）
- 修复 BookSource codec 仅输出 rawJson 导致 typed 字段编辑丢失的问题；导出路径统一经 pinned upstream projection + change-aware recursive merge，`toEngineSource().rawJson` 与用户导出一致。
- 支持嵌套 rule JSON-string 递归合并，保留 legacy wire shape 与未知规则字段；LocalDate 适配器补齐 ISO 字符串写出，保留旧日期对象读取。
- 新增 BookSource 修改字段导出、legacy rule string unknown field、LocalDate serialization fixtures；未执行 Gradle/测试/CI。
- 第四册当前范围 0601–0710，共 110 条，剩余 90 条。

- 0710 补充：按固定上游 `BookSourceImport.kt` 修正导入边界，`bookSourceUrl` 必填、`bookSourceName` 可缺省为空字符串；新增 codec fixture，未执行。


## 2026-12-10 第三类 0711：实体集合导出与导入包装边界 fixtures（源码未验证）
- 新增 Book、BookChapter、SearchBook 数组级 typed 修改回写测试；覆盖单条记录更新、nullable 清除、ReadConfig 手动替换 ID 列表变更与每条记录未知字段保留。
- 对照固定 Gson 字符串适配器，补 sourceUrls 中数字与对象条目 coercion fixture；补 BookSourceType / BookType 未知数值与位掩码保留 fixture。
- 未执行 Gradle/测试/CI；不表示集合导出已运行通过。第四册当前范围 0601–0711，共 111 条，剩余 89 条。

- 0712：ReadConfig Room converter parity 源码新增，涵盖 null/malformed、Int/LocalDate adapters 和未知字段变更保留；测试未执行。第一阶段仍进行中。

- 0713：ParagraphAnchor 三个 required constructor 参数已按 pinned upstream 修正；缺失字段测试源码新增，未执行。

- 0714：区分 Book.config getter 的 legacy null-column 默认（useGlobalAudioSkip=true）与 ReadConfig 构造默认 false，新增 effectiveReadConfig projection 和测试源码，未执行。

- 0715：新增六个核心模型投影的字段名集合契约测试；Room 持久化边界已确认 BookSource 与 Book 分别声明 TypeConverters；BookChapter/SearchBook 是直接 Room 实体列。未执行。

- 代码复核修正：ReadConfig nullable Int 测试按固定上游 Gson 对 `Int?` 的实际 wrapper adapter 调整为数值输入；`encodeReadConfigColumn(null)` 固定输出 JSON `null`，避免 Kotlin/Java Gson 多重重载对 null 的编译歧义；修正 BookSource 重复 ID 错误消息中的字符串插值转义。以上仅源码静态修正，未运行。


## 2026-12-10 第三类 0716：固定 Room schema / 外键 / converter 边界契约（源码未验证）
- 对照 pinned Legado revision `330e606c4d57e08adc056ff8ab7a4132c784da9a`，新增 `LegadoPinnedRoomSchema`，固定四个实体表名、主键、索引、外键和删除级联语义。
- 修正 0715 的 Room converter 记录：BookSource 与 Book 都声明 TypeConverters；BookSource 转换六类规则对象，Book 转换 ReadConfig；BookChapter/SearchBook 直接映射实体列。
- 新增测试源码覆盖 schema/primary keys/indexes/foreign keys/converter properties；未执行测试或编译。当前 app 无真实 Book/BookChapter/SearchBook Room store，schema contract 不代表 DB 接线完成。
- 未启动/取消 CI、未改 workflow、未构建 APK。第四册当前范围 0601–0716，共 116 条，剩余 84 条。


## 2026-12-10 第三类 0717：pinned Room SQL defaults 与模型构造默认值分离（源码未验证）
- 固定上游 revision 330e606c4d57e08adc056ff8ab7a4132c784da9a，从 BookSource/Book/BookChapter/SearchBook 实体注解提取全部 @ColumnInfo(defaultValue=...)，新增 LegadoRoomEntityContract.columnDefaults。
- 明确 SQL schema 默认值不等于 Kotlin/Gson 新对象默认值：BookSource.enabledCookieJar Kotlin default=true、Room SQL default="0"；Book.type Kotlin default=BookType.text(8)、Room SQL default="0"。分别以 schema contract 与 model fixture 锁定。
- 新增默认值测试源码覆盖四个实体及 ReadConfig；未执行 Gradle/测试，不能标记通过。
- 未接 Room runtime、未改 workflow、未启动/取消 CI、未构建 APK。当前第一阶段继续进行中。第四册 0601–0717，共 117 条，剩余 83 条。


## 2026-12-10 第三类 0718：六类规则模型字段清单契约（源码未验证）
- 固定上游 revision 330e606c4d57e08adc056ff8ab7a4132c784da9a，静态提取六类规则实体构造字段并与 projection 比对：ExploreRule 10、SearchRule 11、BookInfoRule 12、TocRule 10、ContentRule 13、ReviewRule 30，字段名集合全部匹配。
- 扩展 pinnedEntityProjectionFieldNamesMatchUpstreamConstructors 反射测试，将六类规则字段也纳入锁定。测试未运行，不能标记通过。
- 同步静态核对 Book/BookSource/BookChapter/SearchBook 主实体字段名集合均匹配；无 Room runtime、CI、APK 或第二层验收。第四册 0601–0718，共 118 条，剩余 82 条。


## 2026-12-10 第三类 0719：BookSource 重复 URL 导入/导出上游语义（源码未验证）
- 对照 pinned BookSourceImport.kt 与 SourceHelp/BookSourceDao：数组导入不拒绝重复 bookSourceUrl，DAO 使用 OnConflictStrategy.REPLACE。
- 移除 codec decode/encode 的重复 source URL 拒绝；重复记录按原始顺序保留，rawJson 独立保留各自未知字段。FileBookSourceCatalog 既有 LinkedHashMap 合并行为对同 ID 后项覆盖，和 DAO REPLACE 的最终值一致。
- 新增重复 URL 两条记录的 decode→encode round-trip fixture；未运行测试/编译。未启动/取消 CI、未修改 workflow、未构建 APK。第四册 0601–0719，共 119 条，剩余 81 条。


## 2026-12-10 第三类 0720：BookSource import helper 安全边界一致性（源码未验证）
- LegadoUpstreamModelJson.decodeBookSourceImport 现在复用 LegadoBookSourceCodec.validateImportDocumentBounds，统一 5 MiB UTF-8、64 层 JSON 限制。
- 数组来源、sourceUrls URL 列表限制 2000 条；单来源对象限制 512 字段，避免模型辅助入口绕过实际 codec 的本地安全边界。保留上游 sourceUrls 空数组和 Gson String coercion 语义。
- 新增超大文档、超量 URL 与超量字段 fixtures；未运行 Gradle/测试。未启动/取消 CI、未修改 workflow、未构建 APK。第四册 0601–0720，共 120 条，剩余 80 条。


## 2026-12-10 第三类 0721：四类 Room entity 全列/SQLite affinity 契约（源码未验证）
- 固定上游 revision 330e606c4d57e08adc056ff8ab7a4132c784da9a，为 BookSource/Book/BookChapter/SearchBook 补齐全部持久化列清单；每列锁定字段名、SQLite affinity 和 nullable。
- 列数分别为 33/34/17/18，合计 102；涵盖 Room TypeConverter 对应 TEXT 列和 BookChapter/SearchBook 直接映射列。
- 新增测试将 schema manifest 与四个 projection 的非 transient 实例字段集合交叉核对，防止模型字段与持久化列悄然漂移。
- 测试未运行、Gradle 未编译；无 Actions、无 workflow 修改、无 APK。第四册 0601–0721，共 121 条，剩余 79 条。


## 2026-12-10 第三类 0722：BookSource import wrapper 字段上限与 UTF-8 预检（源码未验证）
- validateImportDocumentBounds 先用 String 字符数挡住必然超限输入，再计算 UTF-8 实际字节数；减少超大字符串被拒绝前的额外整份 byte array 分配。
- sourceUrls wrapper 根对象增加 512 字段上限，避免非 source import helper 的包装路径绕过字段限制。
- 新增超量 wrapper 字段和多字节 UTF-8 超限 fixtures；未运行测试/编译。无 Actions、workflow 修改或 APK。第四册 0601–0722，共 122 条，剩余 78 条。


## 2026-12-10 第三类 0723：Room 列 Kotlin/JVM 类型精确契约（源码未验证）
- 0721 的 102 列 manifest 增加 jvmType，逐列记录固定上游 Kotlin 属性在 JVM 上的字段类型；测试与四个 projection 的反射字段类型交叉核对。
- 特别区分 Kotlin nullable boxed 与 non-null primitive：Int/Integer、Long/Long、Boolean/Boolean 等，不再只靠字段名推断类型一致。
- 静态契约源码未执行；无 Gradle/Actions/workflow/APK 操作。第四册 0601–0723，共 123 条，剩余 77 条。


## 2026-12-10 第三类 0724：BookSource 六类 Room rule converter contract（源码未验证）
- 新增 LegadoBookSourceRuleKind 与统一 Room 列读写 helper，覆盖 Explore/Search/BookInfo/TOC/Content/Review 六类 typed rule converter。
- 读侧复用 pinned Gson rule adapters，支持 object 和 legacy JSON-string；null/JSON null/malformed 返回 null。写侧 null 输出 JSON null，并拒绝错误 rule 类型写入其他列。
- 未声称 Room converter 本身保留未知字段；lossless 原文保留仍由 BookSource rawJson/递归合并层负责。测试未运行。第四册 0601–0724，共 124 条，剩余 76 条。


## 2026-12-10 第三类 0725：Room rule converter legacy-string 与 primitive 边界（源码未验证）
- 六类 BookSource rule Room converter 增加 legacy JSON-string 解码 fixture，并确认 array/number primitive 返回 null，保持 pinned upstream JsonDeserializer dispatch 行为。
- 仅新增测试源码，未运行 Gradle/单测；无 CI/workflow/APK 操作。第四册 0601–0725，共 125 条，剩余 75 条。


## 2026-12-10 分支收敛决策

- 当前 Legado 核心开发唯一基线为 \`main\`，exact HEAD \`6c8a5f27eac5eab4053f4d7d65d14e58e8d7eaa1\`。
- \`integration/legado-upstream-runtime\` 与 main 从 \`24d0aa36b89a78c76eb3c16dde9f27bdbcafd6d2\` 分叉；integration 独有 3,605 commits、main 独有 270 commits。禁止整支 merge/rebase/force-push/删除；integration 保留为旧架构审计快照。历史审计不自动成为 main 的当前验证证据。
- 后续只在 main 登记和提交第一阶段模型/序列化任务；按需逐项迁移经核实的审计结论。CI、APK、第二层验收继续遵守单独授权门禁。


## 2026-12-10 — Task 0726 source closeout

- 六类 BookSource Room rule converter 的 typed encode/decode round-trip、legacy JSON-string round-trip 和 30 个跨列类型拒绝组合已补入测试源码。
- 当前 main exact HEAD：\`6c8a5f27eac5eab4053f4d7d65d14e58e8d7eaa1\`；测试未运行，CI 未触发；第一阶段仍未验收通过。


## 2026-12-10 — Task 0727 registration

- 注册六类 BookSource 规则导入/编辑/导出无损回归矩阵，覆盖 known field mutation、unknown nested field retention 与原始 object/string wire shape。
- 起始 main HEAD \`6c8a5f27eac5eab4053f4d7d65d14e58e8d7eaa1\`；仅允许修改 \`LegadoBookSourceCodecTest.kt\` 与任务文档；CI/APK 不启动。


## 2026-12-10 — Task 0727 source closeout

- 六类 BookSource 规则的编辑后无损导出测试源码已补齐：known field update、future nested field、top-level future field、object/string wire shape、re-decode 与 engine source export。
- 当前任务源码提交基线：\`6c8a5f27eac5eab4053f4d7d65d14e58e8d7eaa1\`；测试未运行，CI 未启动。


- 0727 exact source/test snapshot：\`90f2c30cee4ac5c4e1d19a12dfecc7e3d6efaab1\`；测试未运行。


## 2026-12-10 — Task 0728 registration

- 只读审计 pinned Room core entity owner 与 Badcat 现有文件/SharedPreferences owners、身份键、事务和迁移源。
- 起始 main HEAD \`fe44aa4329f949615da005e58e0fdceceaa2a749\`；不改生产代码/测试/Gradle，不触发 CI。


## 2026-12-10 — Task 0728 audit closeout

- 完成四类 pinned Room core entity 与 Badcat 当前文件/SharedPreferences/cache owner inventory。
- 发现当前 app 没有 Room runtime/database；Book/BookChapter/SearchBook 没有 durable store，BookSource 仍由 AtomicFile 写入。
- 记录 source/book/chapter identity 差异、Badcat favorites/folders/bookmarks/history 与上游实体语义差异，以及单一 writer + idempotent migration plan。
- 详细报告：\`docs/audits/legado-model-storage-owner-migration-audit.md\`。只做静态审计，未执行测试/CI/构建。


## 2026-12-10 — Task 0728 handoff

- Room owner/migration audit completed at \`18b6fb1c6bfe5d153775d74eda191e94558724fd\`.
- Next implementation: one \`LegadoCoreDatabase\` with pinned four core entities and DAOs, then route all BookSource callers through one Room-backed repository and add an idempotent legacy import. Do not add a second writer or copy the full 27-entity upstream AppDatabase.


## 2026-12-10 第三类 0729：LegadoCoreDatabase 实际持久化实施任务（REGISTERED）
- 从 0728 owner/migration audit 转入实施登记：独立 Room DB + pinned 四实体 + DAO + 单一 BookSource repository + 旧 AtomicFile 幂等迁移。
- 不冒用上游 AppDatabase v113；不复制完整 27 实体；Badcat 专有收藏/像素进度/书签/历史保持语义隔离。
- 起始 main HEAD：`94de16c4c074882d4d5c0bcd797a7aa4cfe9982a`；实施与验证尚未开始。CI/APK/第二层验收不启动。
- 第四册 0601–0729，共 129 条，剩余 71 条。


## 2026-12-10 第三类 0729 实施进展（main）

- 0729 已从 REGISTERED 推进到 PARTIAL IMPLEMENTATION / NOT VERIFIED。新增独立 `LegadoCoreDatabase`（`legado-core-v1.db`，schema v1），按固定上游 revision `330e606c4d57e08adc056ff8ab7a4132c784da9a` 建立 BookSource/Book/BookChapter/SearchBook 四实体 102 列映射、主键/索引/外键级联、六类 BookSource rule 与 ReadConfig converters、四类 DAO。
- 为 BookSource/Book/BookChapter/SearchBook 四类实体分别保留 raw JSON extension table；新增 `LegadoCoreModelStore`，将 Book/BookChapter/SearchBook typed row 与 raw JSON 同事务写入/读取；Book replace 支持 `(name, author)` 唯一索引冲突、本地封面/ReadConfig 保留和 `previousBookUrl` 书源切换；为旧 AtomicFile 导入新增 SHA-256 migration marker；旧 catalog 先写 `.pre-room.bak` 快照，再在同一数据库事务写入 entity/raw JSON/marker。原文件保留不删除。
- `FileBookSourceCatalog` 改为 Room repository facade，旧 AtomicFile 不再作为 live writer。Book/BookChapter/SearchBook DAO 尚未接入生产读取/写入路径。
- Room/KSP 依赖版本对齐 pinned upstream：Room 2.8.4、KSP 2.3.12。新增 app JVM 契约测试与 Android instrumentation 测试源码，覆盖 102 列/JVM 类型、converter、双向 mapper、raw JSON 保真、FK cascade、旧 AtomicFile 重复迁移、损坏输入恢复与 SQLite insert abort 事务回滚重试；未运行 Gradle/KSP/schema export/测试/CI/APK，不标记通过。当前唯一下一步为 schema/DAO/migration test matrix 与 Book/Chapter/SearchBook caller 接线。
- 当前第三类登记至 0729（0601–0729，共 129 条；剩余 71 条）。
