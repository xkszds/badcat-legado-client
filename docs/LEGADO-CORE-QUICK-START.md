# 第五类专属编号 195｜阻止片段跳转和查询重排冒充同章续页（2027-01-03，待 CI）

- 静态复核 #193 的同章 URL 门禁发现两个边界：仅改变 fragment 的 URL 会被当作新续页；同一组 query 参数仅调整顺序时，解析后的参数 map 相同，旧逻辑也会接受。两者都可能把同一正文重复装入分页队列。
- 修复统一分页身份判断：完全相同的原始 URL 仍可作为合并序列的首个页面；续页 URL 不允许携带 fragment；同 path 续页必须且只能改变一个明确分页 query 参数；不同 path 只允许数字页后缀变化且 query 完全不变。保留跨 origin、跨章节路径及章节身份 query 变化拒绝。
- 新增 JSON nextPageUrl、fragment、query 重排拒绝回归，并保留数字页后缀正向样本。未放宽安全边界、未改五章验收门槛。上一 SHA adf5658dee6ceba546ace7f40a7f5d70ccc172f4 第一层 #705 的 integration-contract step 已通过，App JVM suite 尚在运行；新 SHA 将重新执行第一层及第五类 API28/API35 E2E，旧 SHA 结果不作为新 SHA 通过证据。
- 第二层八大类验收不启动；不访问停用服务器/私有 API，不绕过登录/VIP/付费/验证码，不修改原版 APK/DEX/原始数据或 workflow。

# 第五类专属编号 194｜校准动态捕获生产链源码契约回归（2027-01-03，待 CI）

- 第一层 run 53333802709（SHA 12b3667392bf542d96c09d11ca280079fea9beb2）完成 1,885 项 App JVM 测试，其中 6 项失败，全部集中在 BadcatWapProductionChainContractTest 的旧源码字符串断言：作者回退仍假定无条件继承旧选书；DOM 重试上限仍写死为 5；目录章节关联仍检查旧变量 url；详情解析仍假定 html 非空；独立章节 handoff 仍假定 Activity extra 在当前分支直接使用 url；独立章节识别仍假定 html 非空。逐项对照当前生产调用链后，校准断言以锁定现有安全边界，不改生产行为、不删测试、不降低功能门槛。
- 第五类 E2E run 53333802536（同 SHA）instrumentation 编译成功；API28 step 已失败，API35 step 当时仍运行。该轮 API28 失败原因尚未从可用日志/artifact 确认，不将其误记为已修复或通过；本次新 SHA 会按工作流 concurrency 策略重新执行 API28/API35。
- 本次只更新源码契约回归与第五类状态文档；SPA/AJAX/JSON、同章分页和动态连续阅读生产实现保持不变。待新 SHA 第一层及 API28/API35 E2E 实际结果确认。真实公开网站五章门槛不变；第二层八大类验收不启动；不访问停用服务器/私有 API，不绕过登录/VIP/付费/验证码，不修改原版 APK/DEX/原始数据或 workflow。

# 第五类专属编号 193｜修复 JSON 目录回归、RE 分页夹具及 WebView 续页策略引用（2027-01-03，待 CI）

- 第一层 run 53331553697（SHA f41e683e275a41e44fa2e4361ed190dc68d925af）1437 项中 2 项失败。JSON TOC 回归只提供章节列表却未提供 bookName/fallbackBookName，生产解析器按契约拒绝缺少作品身份的目录；修正 fixture 增加 bookName。RE 分页回归把表达式误写入 pageRule，而生产适配器读取 nextPageRule；修正 fixture 使用 nextPageRule，保留实际 RE 提取断言。
- WebView E2E 编译日志发现 BadcatWapChapterUrlPolicy 未定义。将同源且同章续页 URL 校验收敛到 integration-contract 的 BadcatWapDynamicContent.isSameOriginSameChapterPage，并由生产 WebView 调用；继续拒绝跨 origin、跨章节路径和章节身份 query 变化。
- 旧 SHA 0c7b335119ba56b2aee8dfa7f991cdd7ed46593e 的 E2E 编译失败不是最新 SHA 的通过/失败证据；本次修复提交后重新核对同 SHA 第一层与 API28/API35 E2E。未降低断言、未跳过测试。

# 第五类专属编号 192｜校准 JSON query 章节身份变化回归样本（2027-01-03，待 CI）

- #191 修正新增回归样本：将跨章节 query 变化样本放入已识别的 JSON nextUrl 字段，确保测试实际覆盖 query-only 章节身份变化，而不是落入未知字段后被解析器自然忽略。

# 第五类专属编号 191｜约束 query 分页不得更改章节身份参数（2027-01-03，待 CI）

- #190 再次收紧 query 路由边界：仅比较 path 不足以区分 /read?id=1 与 /read?id=2 两个章节。现在同章续页必须保持路径身份，并且 query 只能不变或仅改变一个明确分页参数（page/p/pageno/pagenum/pageindex/chapterpage/cp）；章节 ID 等其他 query 变化会拒绝。新增结构化正文与 XPath 回归，覆盖相同路径但章节 ID 改变的情况。

# 第五类专属编号 190｜覆盖 WAP 搜索链直达详情页的早期 JSON 捕获（2027-01-03，待 CI）

- #189 补充入口边界：WAP 搜索模式下用户可能从公开搜索结果直接打开详情页，详情页尚无已登记目录会话或章节路由，故早期监听条件同时覆盖 WAP 搜索会话；普通非 WAP 浏览器仍需已选小说上下文/已知目录章节/明确章节路由才注入。

# 第五类专属编号 189｜提前捕获小说页面启动阶段的 AJAX/JSON 响应（2027-01-03，待 CI）

- #188 静态复查发现 JSON fetch/XHR 监听器原先只在 onPageFinished 后注入，页面启动阶段已经完成的 JSON 请求会丢失，不能覆盖全部 AJAX/JSON-only 页面。现在仅对已选小说上下文、目录会话内章节或明确章节 URL，在 onPageStarted 尽早注入监听器；自动滚动仍保持关闭，只有后续捕获确认小说上下文时才启用，避免普通网页被自动滚动。

# 第五类专属编号 188｜加强同章分页路径边界防止误并下一章（2027-01-03，待 CI）

- #187 深入检查同章分页边界后发现：JSON 的泛化 nextUrl 字段以及同 Host 的跨章节路径可能进入分页队列；当页面标题仅返回通用“网页章节”时，原合并器仅比较 Host/标题，存在把下一章误拼进当前章的风险。现在 JSON 下一页候选、HTML 页累积器和结构化正文累积器均额外要求同路径或仅分页序号后缀；新增通用标题下跨章节路径拒绝回归。

# 第五类专属编号 187｜补齐 JSON 目录 query-only 相对章节链接解析（2027-01-03，待 CI）

- #186 后续静态追踪补查 JSON 目录入口：章节链接同样可能是 query-only 相对 URL（例如 ?chapter=1），原 JSON TOC 解析仍走 Java URI.resolve 并丢失详情路径末段。统一复用修正后的相对 URL 解析器，并新增 JSON TOC query-only 回归；仍需新 SHA CI 确认。

# 第五类专属编号 186｜修复 SPA/AJAX/JSON 分页静态复查发现的 URL 与重叠正文回归（2027-01-03，待 CI）

- #185 静态复查发现并修正三类同章分页回归：Java URI 对 query-only 相对地址会错误丢失当前章节路径末段，统一修正 JSON 与 XPath/RE 分页 URL 解析；重叠段落测试夹具将第二页换行写成字面量反斜杠+n，改为真实换行，保留正文去重与锚点不完整断言。新增/保留现有 query-only URL 回归，需新 SHA 第一层及 API28/API35 E2E 实际结果确认；本记录不提前宣称通过。

# 第五类专属编号 185｜实现 SPA/AJAX/JSON、同章分页与动态连续阅读支持（2027-01-03，待 CI）

- WebView 生产捕获链增加 MutationObserver、History API 路由轮询与有界自动滚动；动态 DOM 快照最多 8 份、每份最多 512 KiB，滚动最多 20 步，触发懒加载/无限滚动后等待页面静稳再捕获。SPA pushState/replaceState 路由由原生轮询识别，不再只依赖 onPageFinished。
- fetch/XHR JSON 响应捕获限制为最多 16 个 payload、单个最多 2 MiB、总量最多 4 MiB。新增 JSON 正文、JSON 目录、JSON nextPageUrl 与顶层 JSON 文档解析；只接受明确正文/章节字段、同 Host 章节链接与安全 HTTP(S) 资源，拒绝脚本/嵌入控件/事件属性/不安全链接；图片继续走既有 Legado 安全 URL normalizer。
- 动态 DOM 快照按当前静态/已跨页验证 PPRule 提取正文容器，按段落去重合并；检测到多个章节标题边界或超限时 fail-closed，不将多章串接。没有已验证规则时，仍沿用原有候选发现与跨页验证，不把单次快照发现规则直接持久化。
- 同章分页同时支持 contentRule.nextPageRule（XPath/RE）与 JSON nextPageUrl。只接受同 Host、同路径或仅带分页序号后缀的续页 URL，排除“下一章/下一回”链接；每页再次核对章节标题，循环/跨章/跨 Host 拒绝；最多 32 页，按顺序合并并重定位图片/链接/命名锚点 UTF-16 偏移，发生重复段落导致偏移不可靠时明确标记 anchor completeness=false。
- 新增 integration-contract 回归：JSON-only 目录/正文/下一页解析、同章分页路径识别、跨章拒绝、动态段落去重、分页正文及锚点偏移；新增 API28/API35 生产 WebView E2E fixture，覆盖 SPA pushState、动态 DOM 追加与 JSON-only 正文 Canvas handoff。
- 本轮按用户要求先完成全部代码与回归，不提前启动 CI。提交后再对同一 SHA 跑第一层和第五类 API28/API35 E2E；真实公开站点五章验收仍须单独看实际日志，不把本地 fixture 通过等同站点适配通过。第二层八类验收未启动；不访问停用服务器/私有 API，不绕过登录/VIP/付费/验证码，不修改原版 APK/DEX/原始数据。

- #182 实际 CI：第一层 run 53298232690（SHA 7017596937c8d7bb6eb5baf7834663c58442ce7a）成功。第五类 E2E run 53298232681 instrumentation 编译成功；API28 8 项中 1 项失败（听雨），API35 8 项中 2 项失败（听雨、17K），0 项被跳过。知途、逐浪、好心情用例在 API28/API35 均通过；17K 本轮失败是《仙尊重生我妈卖鱼供我复读》详情页仅列出 2 个可用目录章节，无法满足五章样本。听雨第3章页面明确标记(1/2)，导航“下一页”指向同章续页，不满足独立章节门槛。历史 #178 的 17K 双端五章证据仍保留，但 #182 新样本不算通过。
- #181 首轮 CI 结果：第一层 run 53297751717（SHA a14bee04ad1f9325223f0bbf999383a832cbdada）1417 项中 1 项失败；听雨章节标题推断把页面标题尾缀“ - 听雨中文网”误并入“第2章”，#182 改为优先取可见 H1 的章节名；若 H1 没有章节号则仅取文档标题中的章节编号。
- 第五类 run 53297751667 的 instrumentation 编译失败：新 17K TOC 测试使用了未导入的 assertEquals，#182 改用现有 assertTrue；API28 因编译失败跳过，API35 也未完成真实网站测试（同时记录到一次 adb exit code 1）。不能把这轮视作站点验证结果。
- #183 扩大覆盖：猫扑中文 /{workSlug}/{opaqueChapterId}.html 新增保守 DOM 识别、作品级规则作用域、章节标题/书名推断和回归；真实五章 WebView 样本待 API28/API35 验证。17K 改用目录确有五章且每章预检均超过1,000字的《在枫吟》第四卷第1–5章；听雨同章分页改为拒绝续页冒充章节的回归，不计入通过站点。
- #184 根因诊断：a948a98 第五类 API35 8 项中 2 项失败（17K 目录未返回第四卷预期章节；猫扑首章页面标记“第1页”，生产候选正文仅815字符，未交接 Canvas）。API28 同 SHA 也失败，需按 artifact 核实双端失败明细；不能把页面加载视为净化通过。
- #184 首个生产修复：当静态 Badcat listRule 只命中部分卷/分组时，额外运行严格同 Host TOC 候选分析；仅当候选集更大、至少3条且所有标题符合章节标题白名单时，用于当前目录快照。发现规则不直接持久化，仍须跨页验证后才能保存。新增多卷目录回归；同章分页聚合、SPA/AJAX/JSON动态响应仍未实现。
- #180 第一层 run 53295935991（SHA aa489a6a9a26664a9babb367ac219305dd9ea129）失败于一条新增回归断言：测试误把作品详情 /novel/example 当作 NovelStella 章节路径；#181 改为实际章节路径 /example/chapter-one，修正测试预期，不改生产逻辑。
- #180 第五类 run 53295936139：API28 的 7 项 instrumentation 全部通过；API35 的 7 项中 6 项通过（知途、逐浪、好心情、契约测试等），17K 第五章因正文片段包含 Canvas 尚不支持的嵌入控件/不安全链接而被生产安全检查以 UNSUPPORTED_RULE 拒绝，故该样本未持久化规则。不能降低安全门槛或登记该轮 17K 双端通过。
- #181 将 17K 样本改为从真实详情目录动态选取《仙尊重生我妈卖鱼供我复读》第 31–35 章（书号 3688893），不再硬编码可能含嵌入控件的旧章节；测试先通过生产 WebView 解析详情/目录，再依目录链接打开连续五章。安全拒绝逻辑保持不变。
## 2027-01-02 | 第五类 #181 扩展听雨中文网数字章节路由覆盖（待 CI）

- 扩展目标从已通过的传统多页面站点继续覆盖另一种目录/章节 URL 组织：听雨中文网使用 /info/{bookId}/{chapterIndex}.html，数字路径本身不作为充分章节证据。
- 新增保守识别：必须同时满足 info 路由、章节编号标题、同作品上一章/下一章链接和有效正文候选；章节规则按 bookId 隔离，避免所有 /info 页面共用同一规则。章节标题从可见标题或 document.title 提取，作品名从标题章节标记前缀提取。
- 新增两页分析器回归和五个连续真实章节 WebView → PPRule → Canvas 验证，目标作品《经久》，URL id 1–5 对应第 2–6 章；每章≥1,000 字符、五章≥5,000 字符、标题/排噪/跨页 XPath/持久化标准不变。若实际页面分页或正文不满足门槛，必须据真实 DOM 诊断，不把同章分页算成连续章节。
- 同时修正 #180 新增的 NovelStella 存储隔离断言：有效章节路由是 /{workSlug}/{chapterSlug}，不是作品详情 /novel/{workSlug}；这是测试样本路径校准，不改变生产逻辑。
- #180 第一层 run 53295935991 的 integration-contract 回归失败来自上述错误测试 URL 预期；#180 第五类 run 53295936139 API28 仍在执行、API35 pending。#181 新 SHA 将重新触发第一层和第五类 API28/API35；本条不表示听雨或好心情已通过。
- 不访问停用服务器/私有 API，不绕过登录/VIP/验证码，不启动第二层八类验收，不修改原版 APK/DEX/原始数据。

## 2027-01-02 | 第五类 #180 修正好心情 query 章节路由的规则存储作用域（待 CI）

- #179 第一层 run 53295116527（SHA eb8ca7195d681ec601d5e1878afd9a1f7512abbf）失败：integration-contract 1416 项中 1 项失败，失败测试为 recognizesGoodMoodArchiveChapterQueryRoutesAndKeepsOneHostLearningScope。
- 精确原因：/novel/chapter?id=... 被通用两段式 NovelStella 作品 slug 规则误分类，实际 storage key 为 www.goodmood.asia#content-work:novel，而该站共用 query endpoint 应使用 Host 级 key www.goodmood.asia。不是章节 URL 识别失败，也不是 API28 兼容问题。
- #180 在通用 /novel/{workSlug} 规则前显式排除 /novel/chapter 查询章节端点，保持其 Host 级学习作用域；保留真正 /novel/{workSlug} 路由的按作品隔离，并增加回归断言。没有放宽正文或五章验收条件。
- #179 第五类 E2E run 53295116505 的 instrumentation 编译成功，API28 仍在运行，API35 尚待执行；不得把好心情记为通过。#180 新 SHA 将自动触发第一层与第五类 E2E，按精确 SHA 分别检查。
- 不访问停用服务器/私有 API，不绕过登录/VIP/验证码，不启动第二层八类验收，不修改原版 APK/DEX/原始数据。


- #178 已通过：第一层 run 53291781479（SHA a608d709de0a6e2e9b06221c977cc04b4bec6fe6）成功；第五类 run 53291781505 的 API28、API35 两步均执行成功，每端 6 项 instrumentation 测试均 0 失败、0 跳过。
- #178 的三站连续五章结果均通过双 API：17K、知途、逐浪。API35 日志还确认 17K 第五章生产捕获出现瞬时空 DOM 时，已验证规则仍保留，后续独立 DOM 检查和五页跨页验证成功。
- #179 新增好心情原创文学只读档案站《边陲野村》连续第 1–5 章真实 WebView 测试，使用目录明确链接的五个章节 ID（165765、165766、165779、165803、165837），不是把同章分页当作多章。
- 新站继续使用生产 WebView → PPRule → Canvas 路径和统一严格门槛：每章≥1,000 字符、五章合计≥5,000 字符、标题匹配、排除档案元数据/导航噪声、五页同 Host/不同 URL、跨页 XPath 验证及规则持久化。新增 integration-contract 回归锁定该站 query 路由和 Host 级学习作用域。
- #179 待新 SHA 第一层及 API28/API35 真实 WebView 运行；当前 App 级双 API通过站点数仍为 3，不能提前将好心情登记为通过。第二层八类验收不启动；未访问停用服务器/私有 API，未登录或绕过付费/VIP/验证码，未修改原版 APK/DEX/原始数据。

## 2027-01-02 | 第五类 #177 逐浪章节标题兼容与 17K 规则失效诊断（待 CI）

- #176 第五类 E2E run 53281606434（SHA 64d73bd7100af8cae9173e121978bdd18c6fe417）API28/API35 均实际执行；每端 6 项测试中 2 项失败。逐浪页面完成加载且正文候选可用，但 DOM 只有通用 H2，章节名位于 document.title，旧识别器强制要求 H1，导致未交接 Canvas。现仅对严格数字书号/章节号路由允许编号中文 document.title 作为章节标题证据，仍要求正文候选及同书上一章/下一章链接。
- 17K API28 在第 5 章、API35 在第 4 章丢失已验证规则。日志显示旧 XPath 在 WebView DOM 上仍通过单页安全检查，但 stored-rule 正文提取未成功，随后 fallback 候选仍能提取正文；增加仅记录失败码/原因、XPath 与候选摘要的诊断，不记录正文或 DOM 原文，下一轮据此定位失效环节。
- 知途 API35 五章测试通过；API28 需独立报告核实，不能登记双端通过。正文阈值保持每章≥1,000、五章合计≥5,000；第二层八类验收不启动。

## 2027-01-02 | 第五类 #176 更换知途当前正式章节路由并补强站点失败诊断（待 CI）

- #175 第一轮真实站点 E2E：第一层 CI 成功；第五类 API28/API35 均执行，但两端都在逐浪首次 Canvas handoff、17K 第 4/5 章规则持续性及知途旧 stories 子域访问处失败。
- 公开页面复核确认旧 stories.knowpaths.com/read 路由已不是当前知途阅读器正式页面入口；当前正式页面为 www.knowpaths.com/works/{work}/chapters/{chapter}/，首五章可公开阅读。更新为《苍山血脉》连续第 1–5 章，不再把旧子域 URL 当作现行站点入口。
- 增加知途正式路由的保守识别：必须是四段 works/work/chapters/chapter 路由、编号中文 h2/h3 章节标题、同作品下一章链接和已通过正文候选发现；同作品使用独立规则存储 key。书名取 h1，章节标题优先取编号 h2/h3。
- 强化失败诊断：Canvas 未交接时只输出页面标题、h1/h2/h3、上一章/下一章链接、URL 路由识别结果及正文候选 XPath/长度/段落/链接比例；不输出正文或完整 DOM。每章交接后记录现存规则 XPath、前一已验证 XPath 在当前页的检查结果和当前候选列表，以定位 17K 章节结构漂移。
- 正文量门槛进一步提高：每章至少 1,000 字符，连续五章合计至少 5,000 字符，避免只提取到短片段仍算章节成功。 没有放宽链接比例、排除规则、同 Host/不同 URL 或跨页验证门槛；没有把页面加载成功等同净化通过。逐浪和 17K 的问题仍需按新诊断证据修复。
- 知途单元 fixture 为第二章补齐第三章导航目标；同时确认正式 URL 中的 chapters 路径按既有显式章节 URL 规则识别，DOM 识别测试另行验证同作品导航和正文候选。
- 本 SHA 仅是新诊断/兼容修复待验证，不登记任何新增站点通过。API28/API35 模拟器测试仍须分别通过；第二层八类验收不启动。

## 2027-01-02 | 第五类 #175 扩展多站连续五章真实 WebView 验证（待 CI）

- 基线 main：9fa442e7f5b947119335ccd6a4e9b7fa6b9d55fd；增加 2 个中文小说网站，测试扩展为 3 站 × 每站连续 5 章（共 15 个章节页面/设备）。
- 17K：连续第 1–5 章；知途：同一作品连续第 2–6 章（query 路由）；逐浪：免费目录中的连续第 1–5 章（数字书号/章节号 .html 路由）。
- 每章必须完成生产 WebView → PPRule 正文提取 → Canvas handoff，正文至少 500 字符；第 1 章不得保存规则，第 2 章起必须已验证持久化；首章候选 XPath 必须在全部 5 份 DOM 上通过生产跨页验证。
- 校验章节 URL 的 Host、path、query、fragment，只有显式记录的 17K www→h5 canonical redirect 可变 Host。日志只记录标题、长度、XPath 诊断，不记录小说正文或 DOM 原文。
- 逐浪数字章节 URL 不走宽泛显式 URL 分支；只有已加载 DOM 同时满足数字书号/章节号路径、编号中文章节标题、同 Host 同书号上一章/下一章链接及正文候选时，才按独立章节处理。
- API 28/API 35 分别运行 3 站测试；CI 结果待新 SHA 实际运行，不预先登记通过。第二层八类验收不启动。

# 第五类当前执行状态（2027-01-02，#174 保留待验证正文候选）

- 第五类 E2E #33（run `53274707878`，SHA `135a4b9999e81cf59e8c496324857db71608c9f6`）已完成。SDK/KVM/Gradle/AndroidTest 编译通过；API28 与 API35 两个真实 WebView step 均实际执行，两个 step 都在真实 17K 测试的 verified content XPath 持久化断言失败。两个 API 的其他两项测试通过；artifact `18456860817` 可用。
- API35 真实 DOM 诊断：首章与第二章均完成加载；两页均发现 `/body[1]/div[1]/section[1]/article[1]`，置信度均为 1.0；首章候选在两页上的生产跨页验证返回 `Success(true)`。这排除了“最终 DOM 无候选”与“XPath 本身不能跨页命中”作为该次 API35 失败的解释。
- 静态追踪发现 `observeChapterSample` 会在空候选快照时删除先前待验证候选；同 URL 的空重试快照也会删除该样本。WebView 捕获最多重试 5 次，动态正文可能在早期快照中尚未出现，导致第一章样本被清空，后续完整第二章只能成为新的第一样本。该状态丢失路径与最终 DOM 候选可跨页验证、但 overlay 为空的现象一致。
- #174 修正为：空候选快照不清除最近有效的待验证样本；有候选但跨页验证不通过时仍按原逻辑更新样本。双页、不同 URL、同 Host、正文质量/噪声排除和持久化门槛全部保留。新增 Robolectric 回归覆盖同 URL 与第二 URL 的瞬时空 DOM 快照后，完整第二章仍可验证并持久化。
- 新 SHA 的第一层与第五类 CI 待按精确 SHA 检查；在两端真实站点测试通过前，17K 不登记为 API28/API35 双端通过。没有访问停用服务器/私有 API，没有启动第二层八类验收。

# 第五类当前执行状态（2027-01-02，#173 API 双端独立执行）

- 用户已明确授权调整第五类 WebView E2E workflow。当前 SHA `e2c9f1d0a49d76240ba970ade30456e3edeeb9e9` 的 API28 失败会使默认后续 API35 step 被跳过，导致无法取得独立 API35 结果。
- #173 仅为 API35 step 增加 `if: ${{ !cancelled() }}`：API28 step 失败后仍执行 API35；workflow 被主动取消时不启动后续模拟器任务。两个 API 的测试命令、断言、设备版本、KVM 配置和 artifact 上传均保持不变。
- Job 总结仍按两步结果计算：任一 API 失败则第五类 job 失败；不会将单端成功标记为双端通过。API35 结果可独立观察，API28/35 均保留真实站点验收门槛。
- 新提交将自动触发第五类 E2E；按精确 SHA 跟踪两个 API 的结果。第一层 workflow 不在本次路径触发范围内；第二层八类验收未启动。

# 第五类当前执行状态（2027-01-02，#31 结果更新）

- 当前基线 SHA `1edb9d415b0d6af8620ca901c00e9a6ba9b91095`：第一层 #680（run `53229997092`）成功，完整 App JVM 单元测试通过；第五类 E2E #31（run `53229997124`）API28 三项全部通过（含真实 17K 双章节），API35 两项通过、真实 17K 规则持久化断言失败。
- API35 日志证明两章均触发 `onPageFinished`，正文提取与推荐区排除断言通过；第二章之后没有生成可加载的跨页验证正文 XPath。具体失败点尚未区分候选发现为空、候选 XPath 跨页验证失败或持久化分支。
- SSL callback 日志出现 Chromium `net_error -201` / `primaryError=4`，但 Android `onReceivedSslError` 回调本身没有主框架标记，旧日志的 `mainFrameSslError` 标签不可靠；不能将其当作主文档 TLS 失败根因。已改为中性 `sslErrorCallback`。
- #172 增加 API35 真实 DOM 候选诊断：只在 instrumentation 进程内存中读取两章 HTML，调用生产候选分析器和跨页验证器，日志只输出 XPath/评分/长度/段落/链接比例，不输出或持久化 DOM/正文。待新 SHA CI 报告确定最小生产修复。
- 17K 目前仅 API28 真实站点通过，API35 失败，因此站点整体仍未通过双 API 验收；全体真实小说网站 API28/API35 双端验收尚未完成。不得把 API28 单端通过记成站点整体通过。

- 最新 main `f8dd34d8517b08d5f822d51bda884dfbf16b2980` 的第五类 WebView E2E #29（run `53228341401`，SHA `f8dd34d8517b08d5f822d51bda884dfbf16b2980`）已完成：SDK/KVM/Gradle、主 APK 与 AndroidTest instrumentation 编译成功；API28 共运行 3 项，2 项通过，真实 17K 测试失败；API35 因 API28 前置失败跳过。
- 真实 17K 第一章等待 90 秒仍未启动 Canvas。现场 DOM：最终 URL 保持在目标章节，页面标题已出现，但 `document.readyState=loading`、正文文本长度 0、HTML 长度 2134。生产捕获脚本只接受 `readyState=complete`，所以未进入正文识别/PPRule/XPath/Canvas 解析链。
- 日志没有足够证据判定具体网络、TLS、HTTP 或反爬原因；不放宽生产捕获条件，不把该失败误记为 XPath/Canvas 缺陷。17K 未通过，真实 Android WebView 小说网站通过数仍为 0。
- 下一步先补主文档生命周期及网络错误诊断，区分 onPageFinished 缺失、页面持续 loading 与主框架请求失败；再决定修复 WebView 生命周期接线或更换当前不可稳定加载的公开章节样本。只有完整 DOM 进入生产链后才验证双章节正文、规则持久化与 Canvas 交接。

# 第五类当前执行状态（2027-01-02）

- #165 已新增 17K 真实 Android WebView 双章节测试。首次 run `53225182518`（SHA `177eca79922253d79865edf3b5b1cb45ed8a426e`）API28 失败于 URL 完整字符串断言；修正查询参数比较后，run `53226436900`（SHA `56182e6707ca60483a327b55a609e8d70a0fae0f`）完成 instrumentation 编译并启动 API28 真实 WebView，但失败于 Host 断言：17K 将 `www.17k.com` 重定向到 `h5.17k.com`。API35 因 API28 失败被跳过。
- #166 仅修正真实站点验收断言：允许 17K 已观测到的精确 HTTPS canonical Host 对 `www.17k.com → h5.17k.com`，同时要求章节 path、有效端口一致，并拒绝任意其他 Host/HTTP/路径变化。生产 PPRule Host 选择、章节同源门禁及安全策略未放宽；新增正反向 instrumentation 回归。
- 当前 17K 仍未通过：失败发生在第一章交接 URL 检查处，尚未执行第二章抽样、正文 XPath 双页验证及规则持久化断言。真实 Android WebView 站点通过数仍为 0；不能将 Canvas Activity 被启动误记为正文净化通过。
- 新 SHA 提交后按精确 SHA 跟踪第五类 WebView E2E 的 API28/API35；只有两端均完成两章提取、正文噪声排除、规则持久化和 Canvas 交接后，才将 17K 记为通过。之后再扩展逐浪、知途、溪马、听雨、七猫等不同结构站点。
- #164 的 25 站公开网页预检不等于 App 级通过；本地合成 HTML E2E 也不替代真实站点验证。不得用多个章节冒充多个站点。
- 不访问停用服务器/私有 API，不登录或绕过 VIP/付费/验证码，不恢复自动网站探索器，不启动第二层八类验收。
# 第五类当前执行状态（2027-01-02，#28 结果更新）

- #28（run `53227178998`，SHA `acc44160258c86be3225729631ab486ed8eddb0e`）已完成：SDK、KVM、Gradle、instrumentation 编译成功；API28 运行 3 项测试，其中 2 项通过，真实 17K 测试失败；API35 被跳过。
- 本次真实 17K 失败已越过 URL canonical Host 断言，失败点变为 90 秒内没有启动 Canvas reader Activity。现有日志不足以区分 DOM 未加载、正文识别失败、页面内容被挑战页替换或解析失败；不得猜测为反爬或放宽生产解析门槛。
- #167 增加失败现场诊断：当 Canvas Activity 未启动时，从当前生产 WebView 读取最终 URL、document.title、readyState、正文文本长度/前 1200 字符及 HTML 长度，随断言输出。只增强诊断，不改生产逻辑、不更改通过条件。
- 当前真实 Android WebView 站点通过数仍为 0。#28 的两个通过测试不代表真实 17K 通过；API35 未执行。
- 下一步按 #167 新日志确定根因，再决定修复生产代码或将站点标记为当前环境无法验证；只有 API28/API35 两端真实两章正文、规则持久化和 Canvas 交接全部通过后才记站点通过。

---

# 第五类当前验证状态（2027-01-02）

- 第五类 #164 已复查既有 20 个主要站 + 5 个小型/独立中文小说站：14 站返回某种首页文本，11 站本轮无可读文本/访问失败；其中番茄 JS 壳、SFACG 加载壳、笔趣阁456英文跳转均不算中文小说正文结构通过。
- 对纵横、七猫、17K、逐浪、溪马、吾爱字书、好心情、听雨、知途等继续检查作品/目录/章节页。发现溪马同章 1/3 分页、听雨章节 1/2 分页，以及七猫末章后的推荐正文混入风险；纵横抽样章节受 VIP/登录墙限制。
- 本轮仍只是外部公开页面结构预检。网页文本不是 Android WebView 原始 DOM；没有在 App 内执行分析器、生成/持久化规则或检查 Canvas 正文，App 级站点通过数仍为 0。既有 WebView E2E #25 API28/API35 通过的是本地合成 HTML fixture，不代表公开站点通过。
- 当前 main `382c96a4177662aa0e7c676a8068b381474dfd4e`：第一层 #678 成功；WebView E2E #25 在前一生产代码 SHA `83a0e94029f31bba9d328ee86039174e5d6c8c61` 的 API28/API35 均成功。当前 SHA 尚无新的 APK Debug Build 成功结果。
- 不访问停用服务器/小说站点私有 API，不登录或绕过 VIP/付费/验证码，不恢复自动网站探索器。

---

- 第一层 #677（SHA `83a0e94029f31bba9d328ee86039174e5d6c8c61`）1883 项 JVM 测试中 1 项失败：`LegadoPageReaderViewContractTest.nativeReaderConsumesMeasuredPagesAndOwnsPageNavigationAndImageLifecycle` 第127行仍断言 reader `TextPaint.wordSpacing` 使用 API26 门槛，与 #824 已修正的 API29 生产门槛冲突；生产代码在 API28 不访问该属性。已将过期源码契约断言更新为 API29，等待新 SHA 第一层复测。第五类 WebView E2E #25 已通过 KVM、instrumentation 编译，API28真实 WebView 测试仍运行；Android debug build #6036 仍运行。
- 第二类 #825：用户撤回最低 API 提升决定，minSdk 恢复为 28；第五类 WebView E2E 与第二类 reader instrumentation 设备矩阵恢复为 API 28 + API 35。compileSdk / targetSdk 保持 36。
- 第二类 #824 / 第五类 #153 修复 `TextPaint.wordSpacing` API 可用性：原生属性从 API29 起提供；API29+ 才可访问该属性；API28 使用默认字距且不得调用 getter/setter。
- 第五类 #152 修复第一层 #672 暴露的本地归档源码契约过期断言：生产代码通过 `commitLocalBookImport` 的 `persistArchiveUri` 注入回调并在事务内调用，测试原先要求旧的直接调用 `book.persistArchiveUri(archiveCopyUri)`，因此误报失败。回归现改为同时检查默认持久化回调与事务内调用点；保留归档 staging、原子发布及事务边界断言。新 SHA 第一层待 Actions 验证，不代表测试已通过。
- 第五类 #151 修复 API28/35 WebView E2E 的模拟器加速配置：#19 原始日志证明 /dev/kvm 存在但 runner 无读写权限，且 workflow 显式启用 TCG（ANDROID_I_WANT_MY_TCG=yes），导致 -accel off、API28 冷启动 327143ms、ADB ShellCommandUnresponsive 并最终安装超时。workflow 现先配置 KVM udev 权限，两个 API 均强制硬件加速并执行 -accel-check，移除 TCG 退路；新 SHA 的真实 instrumentation 结果仍待 Actions 验证。
- 第五类 #150 修复 #671 的两项剩余 JVM 失败：独占一行的 Canvas 命名锚点现在延迟到下一段文本/图片并在块分隔换行后记录，保持 UTF-16 offset 与正文对齐；本地归档契约断言按生产代码实际传入的 temporaryArchiveUri 校准。#671 共1883项测试、2项失败（上述锚点偏移与过期归档变量名断言）；integration-contract 测试成功。WebView E2E #19 instrumentation 编译成功，但 API28 在安装 app APK 时 adb install-multiple 超过 360 秒超时，未进入 instrumentation，API35 因前置失败跳过；这是设备安装基础设施失败，不是 WebView 测试通过或产品断言失败。新 SHA 待第一层和 E2E 自动复测。
- 第五类 #149 修复 #670 中 PPRule 首段缩进对未知自定义标签的误判：缩进判断改在 HTML 标签剥除前读取原始片段；同步校准本地书籍源码契约以匹配当前生产调用（归档类型组合、事务命名参数、失败清理 owner 及本地朗读目录位置），并让图片 JSON option 回归通过 Jsoup 验证解码后的 src 属性。#670 的 7 项失败中本轮只处理已确认的 formatter 首段缩进与 4 项本地书籍契约/图片 option 断言；Canvas chapter-end 锚点偏移仍未修复。新 SHA 第一层待实际结果；WebView #18 仍在 API28，API35 pending。
- 第五类 #148 修复 WebView E2E #11 在 API 28 构建阶段的 `:app:mergeDebugJavaResource` 冲突：Hutool crypto/core 同时携带 `META-INF/INDEX.LIST`，Android packaging 仅排除该重复索引元数据；旧 #11 未进入 PPRule instrumentation，API35 被跳过，新 SHA 的 API28/35 待实际验证。#147 修复 #663 的 Kotlin Unicode 空白 API 编译阻断；新 SHA 第一层仍需确认。#146 的 PPRule 首段缩进/Unicode 空白逻辑与 chapter-end 锚点偏移仍待测试报告验证。
# 第五类当前执行摘要（2027-01-02）
- 第五类 #147 修复 #663 的 integration-contract 编译阻断：Kotlin `Char` 不提供 `isSpaceChar()` 扩展，改用 `java.lang.Character.isSpaceChar(it)`，保留 U+3000 Unicode 空白识别。#663 因编译失败未运行测试、无报告 artifact；新 SHA 第一层待实际结果。#146 的 PPRule 首段缩进/Unicode 空白逻辑仍待新 SHA 测试验证，chapter-end 锚点偏移 1 UTF-16 unit 与其他失败仍待处理。
- 第五类 #138 修复 PPRule 注释在 Jsoup DOM 解析前未剥离的问题：注释中的伪块标签曾被解析为真实节点并污染 Canvas 文本分隔；复用既有注释规则先清理再构建 DOM。该修复仅覆盖 #661 的一个已确认失败，其他第一层失败继续逐项定位；新 SHA 自动触发的第一层与 WebView E2E 结果待核实。
- 第五类 #137 修复第一层 #171 暴露的 PPRule 文本投影首段重复缩进/尾部全角空格与命名锚点 id 重复；WAP 章节 URL 门禁同时拒绝页面/章节 fragment。第五类 #8 已确认 API28 模拟器 boot 成功，但 instrumentation 因 workflow 多行 script 中的反斜杠被当作 Gradle task `\\` 而未执行；API28/35 Gradle 命令改为单行，待新 SHA 重新验收。其余第一层失败仍在定位。
- 第三类 #379 修复 HTTP response body 读取期间的取消关闭竞态：对照 pinned `OkHttpUtils.Call.await()`，取消 handler 只调用 `Call.cancel()`，Response 由回调线程通过 `response.use` 关闭；增加回归捕获取消 handler 异常并验证 socket 断开。新 SHA 第一层待运行。
- #170 补齐 #169 的最后一个 Kotlin test compile 字面量转义：`finallyBlock` 清理断言中第二处 `$archiveKey` 改为 `\$archiveKey`。已检查该文件所有 `$` 用法，源码文本匹配项均显式转义。#169 SHA 的第一层运行按原状态保留；#170 新 SHA 自动触发最新第一层验证。
- #169 修复第一层 #657 暴露的 app JVM 测试编译错误：章节 fixture 的 `$it章` 插值改为 `${it}章`；`SourceChapterLocalBookContractTest` 补 `assertFalse` import，并转义用于匹配生产源码的 `${source.name}`、`$archiveKey` 字面量。未删除或跳过任何测试；#170 补齐遗漏的第二处转义。
- #168 修正 #167 的 workflow YAML 层级错误：#167 的 `env` 曾被放入 `with` 参数映射，导致新 run #7 在 job 创建前失败（无 jobs），未验证 TCG。现 API28/35 两个 step 均按 `uses → env → with` 正确分层，`ANDROID_I_WANT_MY_TCG: "yes"` 与原有 emulator action inputs 同级；旧 #6 结束为 cancelled（非通过），新 run #8 已创建 job，正在编译 Android instrumentation，API28/35 尚未开始。
- #167 的目标仍是让 API28/35 在 GitHub Runner 上使用 TCG 软件模拟；不能将 YAML 解析成功等同 emulator boot 或真实 WebView instrumentation 通过。
- 同 SHA `e0e4ce1` 的第一层 #657：`:integration-contract:test` 与固定 Rhino 校验成功，`:app:compileDebugUnitTestKotlin` 因本条修复的测试源码编译错误失败；未进入 app JVM unit tests。
- #166 修复 WAP XPath 根上下文：JsoupXpath `JXDocument.create(Document)` 以 `Document.children()`（html 元素）作为上下文，生成路径必须从 `/body[1]/...` 或 `/head[1]/...` 开始，不能重复包含 `/html[1]`。新增 evaluator 与 analyzer 根路径回归；待第一层/第五类 E2E 按精确 SHA 验证。
- #165 已修复同级 DOM 节点被误写成祖先的问题；#656 显示其后仍有独立根上下文错误，已在 #166 修正，不能把 #165 单独视为通过。
- #163 首轮 AndroidTest 编译暴露测试源码自身的 nullable source-map/decoration 断言、损坏 HTML 字符串、重复局部变量、Cookie isolation rule 可见性、ImageProvider 导入及 archive-copy helper 旧名；已按当前 API 修正并增加 WAP 候选失败原因输出，供下一轮首层回归定位。第五类 API28/35 尚未启动。
- #162 首次真实 CI 编译发现并修复 Android instrumentation 编译前的主源码错误：ReaderImagePreview 损坏的 import、BookLocalUriExtensions 字符串插值、PdfFile 缺失 File import/未处理 nullable PFD、WebViewActivity 孤立的 wapCrawlerController 清理引用。第五类 E2E workflow 现在监听 app 主源码/AndroidTest/Gradle 配置变更，修复提交将自动重跑；API28/35 尚待本次重跑。
- #161 修复第五类真实 WebView 验收无法自动启动：专属 05-pprule-webview-e2e.yml 现在在 main 的相关 WebView/PPRule 生产源码、instrumentation 或自身工作流变更时由 push.paths 自动运行，同时保留手动入口；不命中第一层路径，第二类两条工作流仍仅手动触发；同时从通用 Android APK 构建的 push 触发中排除该 workflow 文件，避免额外构建/在线探测并发。提交后需按精确 SHA 跟踪 Actions，未出结果前不记通过。详见 docs/task-registers/05-PPRULE.md #161。
- #160 已补真实 Android WebView E2E instrumentation 与独立 API28/35 验收工作流：覆盖双详情页身份/目录规则生成持久化、双章节正文规则持久化及 Canvas reader 启动。使用合成本地 DOM fixture，不代表25个公开站点通过；真实 instrumentation/API28/35 尚待本次自动运行验证。详见 docs/task-registers/05-PPRULE.md #160。
- #159 完成25个中文小说网站公开页面结构预检：20个主要样本中13个首页返回可读文本、7个未得到可读首页文本；5个小型/独立中文样本中4个可读，有毒小说具体作品页不可访问。逐浪、毛豆、听雨、知途、浮光取得不同章节页面结构观察；溪马同篇分页、吾爱字书作者注记、七猫推荐混入、SFACG章节不可访问等列为风险/未通过样本。该轮不是App级通过：未取得真实Android WebView DOM，自动正文识别、规则生成/持久化及阅读时Canvas净化均未验证；站点App通过数0。未运行测试/Gradle/Android/CI/APK，未访问停用服务器。详见 docs/task-registers/05-PPRULE.md #159。
- #158 本地文件读取失败增加直接恢复入口：阅读器目录/正文失败时提示用户，可跳转本地书架并自动为原 bookUrl 打开 SAF 重新选择；沿用原有文件身份校验，不将权限/Provider错误自动误判为文件丢失。源码契约已添加，NOT RUN。
- #158 修复本地导入数据库/URI 映射半提交：Book/BookChapter DAO 与持久 URI 映射置于同一 Room 事务失败边界，映射失败回滚书籍/目录并恢复原 URI；新书、既有书籍回归 instrumentation 与源码契约已添加，NOT RUN。Room 与 SharedPreferences 跨介质断电/进程崩溃原子性仍不保证。
- #158 EPUB 资源路径解码：章节图片相对路径与 getImage() 共用保留字面 + 的 URI 解码，避免 URLDecoder 将文件名加号误转为空格；新增加号、%2B 与 %20 单元回归源码，NOT RUN。UMD 当前只提供封面数据，章节图片资源接口返回 null，不宣称支持 UMD 正文内嵌图片；MOBI KF6/KF8 已通过 href 读取资源，但尚未完成 Canvas 端到端验证。
- #158 SAF 授权生命周期：导入/重新选择失败时仅释放本次新取得的持久 READ grant，保留此前已存在的授权；ZIP/RAR/7Z 原始归档先写入 app-private staging 并完成目录预检，再发布最终持久 AtomicFile archive 副本，成功后释放源 Provider 授权。新增 JVM lease 回归源码，NOT RUN。
- #158 压缩包多条目导入逐条隔离失败，准确汇总成功数量和失败文件名/原因，不再因一个坏条目隐藏前面已成功的导入；新增源码契约，NOT RUN。
- #158 重复导入与归档重导入先验证章节目录身份（URL/标题/卷标/字节范围）；归档先预解析临时文件，验证后才原子替换持久文件，防止旧目录指向新内容。新增 instrumentation，NOT RUN。
- #158 本地导入防止 name+author 唯一索引冲突时静默 REPLACE 原书：不同 bookUrl 的同名同作者导入会在事务内拒绝，保留原目录/进度；新增 instrumentation，NOT RUN。
- #158 归档重导入先在临时目录解压并验证所有既有书籍目录，全部通过后才原子替换持久 archive 副本，防止失败预检覆盖旧恢复备份；SAF grant 在最终持久 archive AtomicFile 副本成功发布后立即释放；临时 staging 仅用于预检。新增源码契约，NOT RUN。
- #158 归档导入提交补齐：Book origin/type、Book/BookChapter、持久本地 URI 与 archive URI 映射现由同一 Room 事务失败边界提交；映射失败回滚书籍/目录并恢复两份旧 URI。新增新书/旧书 instrumentation，NOT RUN。
- #158 归档导入先将原始 ZIP/RAR/7Z 写入 app-private AtomicFile staging 并从 staging 解压；所有既有书籍目录预检通过后才发布持久 archive 副本，再逐条发布书籍文件和 Book/TOC/URI。恢复只依赖持久副本，不依赖原始 Provider；新增中断替换回归源码，NOT RUN。
- #158 进一步保护重复导入同一归档：解压后的书籍文件也通过 AtomicFile 原子替换，避免覆盖既有 Book 正在引用的同一路径时因中断留下残缺正文；新增中断/成功替换 instrumentation 回归源码，NOT RUN。
- #158 重新选择文件现在将 Book/BookChapter 与 URI 映射置于统一 Room 事务失败边界，映射失败时回滚目录并恢复旧 URI；授权仅在事务成功后保留，失效进度索引同步重置。新增源码契约，NOT RUN。
- #158 历史中间修复记录（已被上方统一事务实现取代）：曾先完成 Book DAO 更新再提交持久 URI 映射，以避免 DAO 失败时提前切换文件位置；当前重选以 `commitLocalBookImport` 事务失败边界为准。
- #158 历史中间修复记录（现由统一事务覆盖）：重复导入曾在 Book/BookChapter DAO 写入成功后持久化本次 URI；当前普通导入和压缩包导入均由 `commitLocalBookImport` 统一协调 Book/TOC 与 URI 映射，并在映射失败时补偿恢复。
- #158 修复归档恢复覆盖风险：恢复文件先经 AtomicFile 写入本地/文件系统目标；SAF 目标先写入同目录临时文档，再通过提供方重命名交换，失败时保留或恢复旧文件；不支持安全重命名的 Provider 明确失败，不直接截断原文件。新增中断恢复保留旧文件与成功替换 instrumentation 回归源码，NOT RUN。
- #158 修复归档恢复解压缓存串用：恢复不再使用按压缩包 basename 共享的默认 ArchiveTemp；每次恢复使用独立 cache staging 目录，并在成功或异常后 finally 删除，避免同名归档并发覆盖及旧解压文件残留。新增 JVM 行为回归与生产链源码契约，NOT RUN。
- 第二类 #1918 保留 EPUB XHTML head 中的 base/link/style CSS 资源声明：正文提取不再丢弃 head 的 stylesheet link 与 style block；专用 HtmlFormatter 保留 base/link/style 标记并继续剥离 script，inline style 可进入既有 Canvas CSS resolver，活动外链 stylesheet 能被识别并按 #1917 的本地 fail-closed 边界拒绝静默无样式渲染。新增 formatter JVM 与 EPUB runtime instrumentation 回归源码，NOT RUN；EPUB archive stylesheet/@import/@font-face 读取仍未实现。
- 第二类 #1917 修复本地书籍进入共享 Canvas 布局时因不存在持久 BookSource 而失败：为身份匹配的 localTag/localTag::archive 书籍构造仅存在于内存且 disabled 的 BookSource envelope，不查询书源目录；本地评论 provider 直接为空；本地 CSS 仅允许 inline 安全子集，外链 stylesheet、@import、@font-face 在 EPUB archive resource bridge 完成前 fail-closed，不得借用 AnalyzeUrl 访问网络。JVM 回归源码已添加，NOT RUN。EPUB 外链 CSS 与嵌入字体实际加载仍未完成。
- 第二类 #1914（正文接入）将本地目录/正文接入既有 Canvas、分页、进度与朗读链；不恢复旧正文 WebView fallback。新增调用链源码契约，NOT RUN。
- 第二类 #1916（承接 #1914 的图片资源任务）将本地 HTML 图片锚点映射到 Canvas；本地 EPUB/MOBI/AZW/AZW3 相对资源直接走 book-scoped ImageProvider resolver；UMD 分派明确走本地格式 API，但 `UmdFile.getImage()` 当前返回 null，正文内嵌图仍不支持，带显式 scheme 或 protocol-relative 的外部图片仍走 Glide；图片格式化保留安全 alt/title/尺寸/style 等元数据并剥离事件/未知属性；预览、刷新、保存均使用解析后的本地资源 URL，不查询在线书源；本地点击走预览而不调用 BookSource 脚本；PDF 页码图片直达 PdfRenderer Bitmap resolver。UMD 正文图仍受格式 API 限制；字体/其他特殊资源和真实格式端到端未闭合，源码契约 NOT RUN。
- #158 本轮开始接入真实本地书架入口：新增 SAF 多文件导入、本地书籍列表及现有 Book/BookChapter DAO 持久化，支持 TXT/EPUB/PDF/MOBI/AZW/AZW3/UMD；保留 content URI 作为 bookUrl 身份并请求持久读取授权。SourceBookActivity 已增加本地书籍目录加载分支；SourceChapterActivity 已将本地目录/正文接入既有 Canvas、分页、进度和朗读路径，并通过 BookHelp 与 Legado ContentProcessor 处理。书架已支持同格式 SAF 重新选择与 SHA-256(bookUrl) 键控的持久 URI 映射，重新解析目录不一致时拒绝替换；源码尚未编译/运行，图片资源和设备级恢复验证仍未闭合，#158 未完成。
- #158 修复本地文件恢复链首批缺口：EPUB/MOBI 的 BookHelp 描述符入口委托 LocalBook，PDF 复用该入口；stream/PFD 失效后重新按配置目录唯一定位，压缩包与包内成员唯一/精确匹配；读取失败不再伪装正文，避免 EPUB 正文缓存污染。追加修复 SAF 权限撤销/Provider 暂时故障被误判为文件丢失并按 basename 误匹配的问题：只有明确缺失才允许回退，取消/权限/其他 Provider 错误原样传播；未解决的旧 URI 不再缓存，后续调用可重新发现移动后的文件；URI helper 将空流/空 PFD 明确映射为 FileNotFoundException。新增 PFD 重新定位、重复压缩包、失败正文不缓存、权限/取消分类及迟到文件重新发现 instrumentation 源码，NOT RUN。同格式 SAF 重新选择、持久 URI 映射与压缩包导入已接入；图片资源和设备级恢复验证仍未闭合，#158 未完成。
- #157 修复本地书籍 URI 回退查找的同名误匹配：默认书籍目录/导入目录仍按原顺序优先，但每个被查询目录需在固定深度5、最多100个目录预算内确认唯一文件；出现两个同名文件或扫描不完整时明确拒绝，不再静默打开第一个错误文件。新增默认目录、导入目录重复 basename 拒绝及默认目录优先级 Android instrumentation 源码，NOT RUN。
- #156 修复 EPUB 物化缓存身份碰撞：原 `downloadDir/epub/<originName>` 会让不同 SAF URI/本地书籍只因同名文件而共用 ZIP；书籍主键是 `bookUrl`，数据库只对 `name+author` 做唯一约束，并不保证 `originName` 唯一。现在以 `SHA-256(bookUrl)` 作为独立缓存文件名，清理保留集合也按同一身份键计算；旧 basename 缓存不做猜测式迁移，启动清理后由当前源文件重新物化。新增相同 basename、不同 URI 的缓存身份回归源码，NOT RUN。
- #155 闭合 content-URI EPUB 归档缓存生命周期：`getEpubFile` 与失效清理共用进程级 owner 锁，替换通过 `AtomicFile` 完整发布；启动时依据当前书架 EPUB `originName` 清除孤儿归档。新增 Android instrumentation 回归覆盖失败替换保留旧文件、孤儿清理及 owner 锁互斥；未运行。固定上游 `clearInvalidCache` 会清理 epub 目录，当前 fork 原先缺少对应入口；本轮只补 EPUB 清理，不扩展到上游其他缓存/临时文件清理。
- #154 完成 `book_cache` 非正文/图片辅助文件与 fence 覆盖审查：正文由 `ContentSaveFence + AtomicFile` 管理，图片由 `ImageCacheFence`、按路径锁及 `AtomicFile` 管理，`.nr` marker 已在 #153 纳入 fence；`.reversed` 只有删除点，没有生产写入者；目录合并递归覆盖所有文件。未发现其他 per-book 辅助文件生产写入路径，因此无生产代码改动、无新增测试。确认同级 `downloadDir/epub` 属独立缓存，转 #155 审查。

- #153 修复章节重复标题 `.nr` marker 绕过正文缓存清理/迁移 fence：marker 读写、删除、目录扫描统一使用 `contentSaveFence → BookHelp owner monitor`；ContentProcessor marker set 改为并发集合，单书/global clear 清理内存状态，目录迁移（含部分失败）后按源/目标实际文件刷新缓存。新增 Android instrumentation 与 JVM 源码契约回归，NOT RUN；未触发 CI。
- #152 复核缓存迁移与图片读取同步边界：BookHelp 迁移在同一 owner monitor 内先失效源/目标 folder generation，再递归合并；本地归档提取与网络图片写入均通过按绝对路径锁及 generation 复核，目标文件通过同目录临时文件完成后才 rename 暴露。ImageProvider 可能持有迁移前已打开的旧文件读取，但 bitmap key 属旧 generation，迁移后不会再次命中；未发现需改生产代码的同步缺陷。新增 JVM 回归锁定 fallback 复制期间最终目标路径始终不可见，完成后才出现完整文件。测试 NOT RUN；未触发 CI。

- #151 完成缓存目录合并失败恢复边界复核：递归子项按名称稳定排序，保证部分合并失败后重试顺序可预测；新增 JVM 回归覆盖第一子项已完整迁移、第二子项复制中断后保留源文件、重试后全部完成，以及文件↔目录类型冲突时 fail-closed 且不删除源/目标。测试 NOT RUN；未触发 CI。


- #150 修复缓存目录递归合并的复制回退可恢复性：当同卷 rename 失败时，原实现直接 copyTo 最终目标；若复制中断留下部分目标文件，下一次重试会把该残缺目标误认为有效冲突并删除完整源文件。现改为同目录临时文件复制，完整复制后再 rename 发布；失败清理临时文件并保留源文件，递归子项沿用同一策略。新增 JVM 回归模拟半途复制异常、确认目标不存在/源完整保留，并验证重试成功。测试 NOT RUN；未触发 CI。
- 唯一开发主线：`main`；本轮执行基线 main `3ea493dd7935c4c31bcfcf27d7d8409b6c567500`。EPUB/PDF/MOBI 图片此前直接创建文件并复制 InputStream，绕过 BookHelp owner 锁、AtomicFile 和 image generation；现统一经 `BookHelp.cacheLocalImage`，与网络图片共享按绝对缓存路径注册的锁，提取期间若清理/迁移则因 generation 变化拒绝迟到发布，并原子写入。新增清理竞态 Android instrumentation 回归源码，NOT RUN。#148 递归合并缓存目录并双侧失效目标 Bitmap；#147 将全局/单书/单图 generation 纳入 bitmap key。#135–#157 未运行 Kotlin/JUnit、Gradle、Android、真实 WebView/Canvas；#146 的25站结果只是网页文本结构观察，不是 App PPRule 通过。
- 用户主动打开普通 HTTP(S) 页面后才自动检查当前 DOM；不自动搜站/遍历网站/预置20站入口。原20站+5小站只作外部跨站兼容测试样本。
- 编号103移除自动网站探索器；104/105补齐短目录、表格目录和章节查询参数；106修复 jsoup XPath 根路径；107/108补齐直达章节入口并修复旧选书上下文阻断；109收紧章节 URL 信号及身份关联，防止同 Host 不同作品串用身份。
- #110 清理未接入生产链的同章续页发现/合并辅助代码；当前 WAP 章节按单响应进入 Canvas，只保留同源 URL 门禁。单章节导航禁用，缺失/不支持内容明确提示，不恢复旧 WebView 回退。
- #111 将 WAP 目录候选发现/双页验证的去重键统一为解析后的绝对章节 URL，与原版小说 TransList 及当前目录解析器的首次出现去重语义对齐；回归源码已补，尚未运行。
- #112 对20个常见站点+5个小站进行手动外部结构预检；17站有可读页面文本、8站未取得可读正文。发现 NovelStella 与 Katalepsis 的直达章节路由不满足 URL-only 识别条件。
- #115 收紧正文双页验证门槛，并按 NovelStella 作品 slug / 日期型 WordPress 系列 slug 隔离独立章节的验证样本与持久化规则，阻止同 Host 不同作品串用 XPath；新增分析器、存储和生产链契约回归源码，尚未运行。
- #116 将20个主要样本+5个小站全部替换为中文小说网站，逐站手动预检公开首页/详情/目录/正文结构；观察到独立章节、详情正文混合、章节页内目录、(1/n)分页、VIP截断、JS壳、连续加载和TXT下载等结构。15站页面可见正文或正文片段，其余为列表/详情、读取受限、VIP/占位或下载页；这只是公开网页预检，不是App真实WebView/PPRule自动净化验证。
- #117 修复正文候选发现和双页验证对嵌套中文广告、推荐、评论区域的漏检；增加三项 DOM 回归源码，覆盖外层容器混合、仅有混合容器和第二页污染。Kotlin/JUnit 尚未编译/运行，不计真实站点或 App 通过。
- #118 增加生成正文 XPath 的逐页运行时复核：当前页必须精确命中单一正文容器，并重新排除作品简介、VIP/付费解锁区、广告/推荐/评论等嵌套噪声；失效规则清除后重新学习。新增后续页面规则漂移、多节点命中、详情简介混合和 VIP 截断回归源码，尚未运行。
- #114 修复 #113 独立章节 DOM 识别回调线程：DOM 分析留在 Dispatchers.IO，结果通过 execute 的 onSuccess/onError（默认 Dispatchers.Main）回调 Activity，避免后台线程触碰 WebView/Activity UI；修正生产链契约中的旧作品名回退断言，并增加线程边界源码断言。源码已复核，测试未运行。
- #113 增加有界 DOM 语义识别：NovelStella 两段 slug + 同 Host 作品 breadcrumb + 长正文；Katalepsis 日期路径 + 编号标题 + Next Chapter + 长正文。旧选书上下文不匹配时先在 ViewModel IO 上下文识别当前 DOM，只有识别成功才进入独立章节链；不识别时不串用旧身份。新增正负向回归源码，未运行。
- #119 修复 Legado JS 类型化原始 HTML 正文分支遗漏 ContentRule.title 与章节元数据保存的问题；单章和批量路径均按 Legado 标题/标题图片语义更新章节元数据，回归源码尚未运行。
- #120 修复批量 raw-response 的 detached chapter 元数据在 canonical 身份快照重建时丢失的问题；提交时仅合并解析后的 title/imgUrl，保留 canonical bookUrl/index 和其余目录字段；回归源码尚未运行。
- #121 静态追完批量 JS raw-response→PPRule→BookHelp 缓存、missing chapters→单章重试全链；部分失败立即单章回退，全量未保存则停止本会话批量预取、留待前台单章加载。未发现需改生产代码的缺陷；本轮只记录调用链与预取策略边界。
- #122 修复类型化 JS raw HTML 单章分支丢失 `nextChapterUrl` 的 Legado JS 上下文：单章优先使用调用方传值，否则按上游语义从 Room 目录取下一章/第0章；批量逐章解析复用同一回退。新增源码契约回归，尚未运行。
- #123 对三类高风险章节结构增加通用保护：长连续重复预览块去重并保留后续完整正文；明确登录/VIP截断与 `第(1/3)页` 同章分页拒绝输出；清理已观察到的纵横反复制水印。分页未猜测请求上下文，不绕过登录/VIP。回归源码已补，未运行。
- #124 对纵横拆分水印增加重复字符/分隔符识别；对多处独立“第X章/第X回”标题 fail-closed，任意语义不连贯段落仍不靠猜测删除。
- #125 将水印识别扩展到被 span/em/b/i 拆开的相邻 TextNode；只在最小正文块内匹配，保留段落/标题/列表边界。
- #126 合并完整水印与 legacy 后缀的重叠命中区间，按倒序安全删除；文本 run 在 br 和块级元素处断开，并覆盖容器中段落外的 inline 文本。
- #127 扩展水印文本 run 的 HTML 块级边界，覆盖 section/article/blockquote、h1-h6、列表、表格单元格等，防止跨独立结构拼接误删。
- #129 多章节标题检测覆盖 p/h1-h6；重复段落去重仅在同父容器的连续直接子 p run 内执行，跨 section/container 或 aside 等结构不再拼接。#130 审查嵌套 section 的父子遍历与倒序删除，增加每个嵌套容器独立去重且保留 aside/续段的回归源码。#131 核对 contentRule XPath 多节点消费路径；当前只取首节点，既有回归锁定该行为，但原版 DEX 证据尚不足以证明多节点消费语义，暂不擅自改变。
- Web/WAP 搜索净化链与 Legado JS/raw-response 书源净化链保持独立。小说范围内不接入漫画/视频。
- 验证边界：#120–#145 新增 Kotlin/JUnit 回归源码未编译/运行；#131–#141 包含静态语义/调用链审查；当前环境未运行 Gradle/Android 构建、真实 WebView 或 JS 书源→PPRule→Canvas 端到端。#121 为静态调用链审查。未触发 CI，提交使用 `[skip ci]`；不访问停用服务器，不修改原版 APK/DEX/原始数据。

---


# 第五类专属编号 101｜同 URL 重载时旧 DOM 回调不得清除新 generation 的抓取状态（2027-01-01）

- 修复 WAP 目标页 DOM 捕获的同 URL 重载竞态：旧 generation 的 evaluateJavascript 回调此前会在发现 generation 过期后，仍按 URL 清除 `wapPageCaptureInFlightUrl`；若新文档恰好使用同一 URL，该标记已属于新文档，旧回调会错误释放新请求状态。
- 详情页解析成功/失败回调也统一先检查 Activity 生命周期、文档 generation 与当前 WebView URL，再释放当前 URL 的 in-flight 标记或安排重试。过期回调不再改写新文档的捕获状态；当前 generation 的失败仍按既有最多5次退避重试。
- 新增生产链源码契约回归，分别锁定 evaluateJavascript 过期回调不清标记、详情页成功/失败回调先执行 generation/URL 门禁再释放标记。小说目录仍只解析当前响应的静态 listRule；不添加未经原版证据支持的多响应分页。
- 仅修复 WAP 搜索→DOM→PPRule→Canvas 捕获链；Legado JS/raw-response 书源链保持独立。未访问停用服务器或外部网站，未修改原版 APK/DEX/原始数据及 workflow。测试/Gradle/构建/CI 未运行；真实 Android WebView 重载竞态仍需后续端到端验收。下一编号102。

---

# 第五类专属编号 100｜WAP 目标页 DOM 延迟补齐的有界重试（2026-12-31）

- 修复 WAP 目标详情页/章节页只在 onPageFinished 后抓取一次 DOM 的缺口：目录由异步脚本稍后填充或正文首次响应尚未完整时，原链路可能把空目录/失败正文当作最终结果，且没有自动再次采样。
- WebViewActivity 现在按目标 URL 与文档 generation 维护独立抓取次数；DOM 为空、章节解析失败、详情页目录仍为空时，以递增短延迟重新抓取，最多5次。只有目录至少包含一章或正文成功解析后才标记该目标页捕获完成。
- 每次重试都重新检查页面 URL、generation、Activity 生命周期及目标书籍上下文；页面导航后清零旧计数，旧页面回调不能污染新页面。达到上限后明确提示停止重试，不无限轮询。
- 仅对 WAP 搜索→WebView DOM→PPRule→Canvas 链生效；不改变 Legado JS/raw-response 独立书源链，不引入推测性的目录多响应分页，不保存 DOM/正文。
- 新增生产链源码契约回归，锁定重试次数上限、延迟调度、导航 generation/URL 门禁及空目录不提前标记完成。按先完善后验证要求，测试、Gradle、构建、CI 均 NOT RUN；没有 Android 设备 WebView 实测，因此不能据此声称真实站点异步加载已通过。
- 未访问停用服务器或外部网站；未修改原版 APK/DEX/原始数据或 CI workflow。下一编号101。

---
# 第五类专属编号 98｜原生阅读器相邻章节复用自动生成正文规则（2026-12-31）

- 修复 WAP 首章进入 Canvas 后，点击上一章/下一章会走 `BadcatWapReaderActivity.loadChapter()` 的独立原生请求路径；该路径此前只要求静态 PPRule，绕过已验证正文规则与候选学习，导致无静态规则的网站可能只能读首章。
- 相邻章节现在仍严格限制为已净化目录中的精确 URL，并继续使用原生 `AnalyzeUrl`、当前章节 Referer/Cookie、同 Host 重定向门禁；Host 无静态小说规则时允许构造空规则上下文，不放宽 URL/Host 安全边界。
- 正文提取顺序调整为：静态 PPRule → 已验证生成规则 → 当前章节候选学习。已验证规则在当前页失效时删除并重新学习；新候选必须经过 `BadcatWapPageParser.extractSafeNovelContentHtml` 二次安全提取，之后才交给 `CssChapterContentParser` 和 Canvas。第二个不同章节样本仍由原有跨页验证决定是否持久化。
- 扩展阅读器与生产链源码契约，锁定相邻章节真实调用已验证规则加载、失效清理和候选学习，而非仅覆盖首章 WebView 入口。
- 仅修改 WAP DOM 搜索→Canvas 链；Legado JS/raw-response 书源链保持独立。未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据或 CI workflow。按先完善后验证要求，测试、Gradle、构建、CI 均 NOT RUN。下一编号99。

---
# 第五类专属编号 97｜首次页面候选即时试用，跨页验证后才持久化（2026-12-31）

- 修复首次遇到无静态 PPRule 的 WAP 详情页/目录/正文时，学习器虽发现候选却返回 null，导致当前页面无法使用候选继续解析、必须等下一次不同页面访问才可能进入目录或正文的问题。
- 三类学习入口（书名/作者、目录、正文）现在都允许当前 DOM 的首个受限候选仅在当前解析请求中试用；第二个不同 URL、同一安全 Host 的样本仍必须使用同一 XPath 通过原有双页语义验证，才会写入 verified overlay。单页候选不会被 loadVerified* 读取，也不会持久化。
- 同 URL 重复观察时更新待验证样本；若当前页面不再产生候选则清除该 URL 对应的旧待验证样本，避免陈旧 DOM 候选继续参与后续验证。跨页验证全部不匹配时，以当前页面候选替换待验证样本，并允许当前页试用。
- 更新 Robolectric 回归源码：首次详情页、正文页和书名/作者字段应返回可试用候选，但 verified store 仍为空；第二个不同页面通过后才读取得到持久化规则。扩展生产链源码契约。
- 仅修改 WAP DOM 搜索净化链；静态 PPRule 仍优先，Legado JS/raw-response 书源链完全独立。未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据或 CI workflow。按先完善后验证要求，测试/Gradle/构建/CI 均 NOT RUN。下一编号98。

---

# 第五类专属编号 95｜多候选 XPath 跨页面匹配，避免排名波动阻断规则学习（2026-12-31）

- 修复自动规则学习只保留单页排名第一 XPath 的脆弱点：正文、目录、书名、作者每份 DOM 样本现在最多保留前5个受限候选；第二个不同页面逐个用同一 XPath 做跨页验证，只有在两个样本都通过对应安全/语义门禁后才持久化。
- 若首选候选在另一页不成立，会继续尝试该样本其余候选；全部失败时才用新页面候选列表替换待验证样本。持久化仍只写 XPath、置信度、样本 URL、版本、验证状态和时间，不写 DOM/正文。
- 新增正文候选排序反转的回归测试源码，锁定排名第一 XPath 不同但稳定候选仍可跨页验证；扩展生产链契约，锁定三类候选均使用多候选匹配。测试/Gradle/构建/CI 均 NOT RUN。
- 仅改 WAP DOM 搜索净化链；Legado JS/raw-response 书源链保持独立。未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据及 CI workflow。下一编号96。

---

# 第五类专属编号 94｜已验证身份规则的运行时语义复核（2026-12-31）

- 修复已持久化书名/作者 XPath 在运行时只检查“非空”而未复核字段语义的问题：规则跨详情页验证后若在当前页返回“排行榜/搜索/导航”等通用标签，现判定为不可信，立即失效并回退桥接元数据，不让错误值覆盖书名/作者。
- 将书名/作者标量合理性校验集中为共享函数，双页学习验证与运行时加载复核使用同一字段长度、控制字符及通用标签门禁；静态原版 PPRule 优先级不变。
- 新增通用标签跨页拒绝、异常长度/控制字符及生产链调用契约测试源码。按先完善后验证要求，测试、Gradle、构建和 CI 均 NOT RUN。
- 仅修改 WAP DOM 搜索净化链；Legado JS/raw-response 独立书源链不调用该学习器。未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据或 CI workflow。下一编号95。

---

# 第五类专属编号 93｜静态身份规则失效后的生成学习与桥接兜底修复（2026-12-31）

- 修复详情页书名/作者静态 XPath 在当前页面提取失败时仍留在本次解析配置的问题：失败字段会从本次 WAP 解析配置中隔离，再尝试读取/学习对应生成规则；没有已验证生成规则时，允许使用搜索桥接书名/作者，不会被失效静态规则提前中断。
- BadcatWapPageParser.parseBookIdentity 对静态身份规则提取失败改为进入对应桥接字段兜底；取消信号仍由 evaluator/协程上下文传播，不把取消转换为普通失败。
- 修复刚学成目录 XPath 的最终解析分支误用 baseConfig 而非 identityConfig 的问题，避免重新解析目录页时丢失已选用的生成书名/作者规则。
- 新增解析器静态身份规则失效后使用桥接字段的单元测试源码；扩展生产链源码契约，锁定静态字段失效隔离和最终生成目录解析保留 identityConfig。全部测试 NOT RUN；未运行 Gradle/JUnit/Robolectric/构建/CI。
- 仅修复 WAP DOM 搜索链，不触碰 Legado JS/raw-response 独立链；未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据或 CI workflow。下一编号94。

---

# 第五类专属编号 92｜详情页书名与作者 XPath 自动学习及双页验证（2026-12-31）

- 新增 WAP 详情页书名/作者候选发现：优先识别语义明确的 h1、Open Graph/title meta、author meta、book-title/author 等标记；候选通过原有 PPRule XPath 标量提取器复核，并限制 DOM、候选数量、文本长度及安全 Host。
- 书名与作者分别独立学习；同一安全 Host 的两个不同详情 URL 必须都能由同一 XPath 提取合理标量，才会保存为已验证规则。仅保存 XPath、置信度、样本 URL、版本、验证状态和时间，不保存 DOM/页面正文。
- WAP 详情生产链静态 bookNameRule/authorRule 有效时继续优先；静态规则缺失或当前页无有效结果时，才读取已验证覆盖或观察新样本。桥接书名/作者仍作为最终兜底；已保存规则在当前页失效会清除覆盖，不会强行覆盖桥接值。生成身份规则会继续传递到目录规则解析分支。
- 新增分析器跨页验证、跨 Host/重复 URL 拒绝、持久化双样本激活和生产链接线回归源码；全部测试 NOT RUN，未运行 Gradle/JUnit/Robolectric/构建/CI。下一编号93。
- 本编号仅覆盖 WAP DOM 搜索链，不调用 Legado JS/raw-response 书源链；未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据或 CI workflow。真实 Android WebView→Canvas、API28/API35/Room API35 验收仍待完整功能完善后统一执行。

---

# 第五类专属编号 91｜生成目录规则激活时保留书籍作者上下文（2026-12-31）

- 修复 WAP 目录规则在第二个详情页样本上刚通过双页验证并立即用于解析时，最后一次 parsePage 调用遗漏 fallbackAuthor 的问题。首次解析和读取已持久化目录规则的分支原本会传递作者，刚学习成功的分支却可能把作者丢失，导致目录识别成功但作者元数据为空。
- 将桥接作者上下文补齐到新生成目录规则的解析分支；静态 authorRule 仍优先，只有静态规则未提取到作者时才使用桥接作者，不改变书名优先级、规则验证条件或 Legado JS/raw-response 链路。
- 扩展 WAP 生产链源码契约，专门锁定刚完成双页学习后重新解析的分支必须传递 fallbackAuthor。
- 本编号仅修复生产调用链上下文遗漏；书名/作者独立 XPath 候选自动生成仍未实现。所有测试 NOT RUN，未运行 Gradle/JUnit/Robolectric/构建/CI；未访问停用服务器或外部网页，未修改原版 APK/DEX/原始数据及 CI workflow。下一编号92。

# 第五类专属编号 90｜WAP 目录与正文 XPath 自动发现、双页验证和本地覆盖（2026-12-31）

- 修复编号89的 XPath 字符串模板与导航标记处理；Host 归一化与离线 PPRule 目录保持同一边界：HTTP(S)、拒绝凭据/非法端口、IDN 转 ASCII、仅按 Host 匹配且不把端口纳入键。XPath 长度、DOM 节点数、候选分析次数和样本 URL 均有上限。
- 扩展 DOM 分析器：正文容器候选与详情页目录链接候选分开分析；目录候选排除导航/登录/站内跳转/片段锚点，只接受同 Host 安全章节链接。DOM 节点、文档长度和候选 XPath 执行次数均有上限。
- 新增应用私有已验证规则覆盖层：正文规则须由两个不同章节页验证；目录规则须由两个不同详情页验证。只持久化 XPath、置信度、样本 URL、版本、验证状态和时间，不持久化 DOM/正文 HTML；失效规则可删除并重新学习。
- WAP WebView→Canvas 生产链优先使用原版静态 PPRule；静态目录缺失/未产出章节时才尝试已验证目录覆盖；静态正文规则提取失败时才回退到已验证/新学习正文规则。Legado JS/raw-response 书源链保持独立，不调用此 WAP DOM 学习器。
- 新增 integration-contract 分析器回归源码和 app Robolectric 覆盖层回归源码；按“先完善完再验证”要求，本编号所有测试均 NOT RUN，未派发 CI。编号89既有 Run #648 的 Kotlin 编译问题已纳入修复，需在后续完整功能完成后统一验证。
- 书名继续使用静态 `bookNameRule` 或 WAP 导航桥接书名；作者优先使用静态 `authorRule`，缺失时回退到桥接 `author`。尚未生成独立书名/作者 XPath 规则候选。真实 Android WebView→Canvas 端到端验收及 API28/API35/Room API35 第二层验收仍未完成。不能标记第五类自动规则生成全量完成。
- 未访问停用服务器或外部网站；未修改原版 APK/DEX/原始数据；未修改 CI workflow。下一编号91。


## 第五类 #124｜拆分水印与多章节标题混杂保护（2027-01-01）

- 安全正文 HTML 提取器现在识别纵横反复制水印的重复字符/分隔符变体；只删除完整特征序列，不删除普通“下载小说”短语。
- 正文中若出现两个或更多独立的“第X章/第X回”标题段落，整章 fail-closed；只有一个章节标题时保留。此规则是结构性保护，不是语义一致性识别器。
- 任意不连贯段落的跨作品识别仍未解决，必须取得可复现的真实 DOM fixture 或章节身份信号后再做；禁止凭词汇猜测删正文。
- 新增测试源码未运行；Kotlin/JUnit、Gradle、Android/WebView 验证 NOT RUN。未触发 CI。


## 第五类 #125｜跨内联节点水印清理（2027-01-01）

- 水印识别现在在单个最小正文块内合并文本节点后匹配，可识别被 span/em/b/i 等标签拆开的重复字符水印，再按原节点偏移删除。
- 匹配不会跨 p、标题或列表项边界；正常正文前后文本保留。新增源码回归覆盖内联拆分命中及跨段落不误删。
- Biquge 无明确章节标记的语义混杂仍未解决；没有可靠正文身份基准/真实 DOM fixture 时不做语义猜测或删段。
- Kotlin/JUnit、Gradle、Android/WebView 未运行；不触发 CI。


## 2027-01-02｜第五类 #149：修复 PPRule formatter Kotlin 调用语法

- 第一层 #664 与 WebView E2E #13 均在 `HtmlFormatter.kt:68` 因 `ensureLeadingParagraphIndent` 被放在 `formatKeepMedia(...)` 右括号外而 Kotlin 语法失败；两条任务均未进入测试执行。
- 已将命名参数移入 `formatKeepMedia(...)` 参数列表，保留 PPRule 专用首段缩进逻辑；现有 `HtmlFormatterTest` 覆盖首段缩进、注释边界、块分隔和锚点偏移。
- 新 SHA 的第一层及 WebView E2E 结果必须以 Actions 实际报告为准；源码修复不代表测试通过。未访问停用服务器/外站，未修改原版 APK/DEX/原始数据或 workflow。


## 2027-01-02｜CI 最新 SHA 优先执行策略

- 第一层 `legado-stage1-tests.yml` 与第五类 WebView E2E `05-pprule-webview-e2e.yml` 均使用各自独立的 concurrency group，并将 `cancel-in-progress` 设为 `true`。
- 同一 workflow/ref 的较新 push run 启动时，GitHub Actions 自动取消仍在运行的旧 SHA run；两条 workflow 互不取消，避免第一层与 WebView E2E 相互抢占或误取消。
- 该设置只对新 run 启动后生效，不能追溯取消修改前已启动的 run；不启动第二层八类手动验收。


## 2027-01-02｜第一层 #667 失败项修复推进

- #667（SHA fefd83cfba53a4f5149d335f5e8e84b9783ea7a9）实际执行 3,295 项测试，23 项失败、0 error；失败跨第二类 reader/PPRule、第三类 Rhino/AnalyzeUrl、第五类 WAP/JS raw-response，不按单一根因处理。
- 已针对可确认的生产问题修复图片缓存排队请求的 fence snapshot 时序；修复 PPRule formatter 对未知自定义标签的首段误缩进；将 pre 纳入 Canvas 块边界，修正章节末锚点偏移。相关源代码契约改为验证当前真实生产调用（缓存文件预览、事务化本地书籍导入、parser 多行调用），没有删除断言。
- 新 SHA 需重新跑第一层并跟踪 WebView E2E；尚未验证通过，不把这轮改动记为 CI 通过。第二层八类验收未启动。

- 追加修正回归夹具：跨书籍 image mutex 测试让两个不同路径的 owner 同时持锁；AnalyzeUrl 测试安装独立的 SharedJsScope runtime fixture；Rhino ajaxAll 计数改为线程安全集合；reader/local-book/PPRule 源码契约按当前生产实现验证，不以过期字符串格式误报缺陷。此批测试修订仍需新 SHA CI 实测。

- #667 的 PPRule projection 根因已追到 parser 分支选择：安全 formatter 已剥除所有标签后，parseRenderedContent 进入 plain-text fallback，原 fallback 未按 Unicode 空白规范化。现已增加 plainTextToReadableContent，按 isWhitespace + Character.isSpaceChar 规范化全角缩进/空白行；pre 仍作为块边界，需新 SHA 第一层确认锚点偏移回归。

## 2027-01-02｜第五类 WebView 诊断回调作用域编译修复

- 最新 SHA `2085255d7317d2ab48c6829f0ef9c24256648d8f` 的第一层 #?? 与第五类 WebView E2E #?? 均在 `:app:compileDebugKotlin` 失败：`WebViewActivity.kt:483` 的 `CustomWebChromeClient.onProgressChanged` 无法解析 `isLive17kDiagnosticSession`。
- 根因是诊断 matcher 被声明在兄弟内部类 `CustomWebViewClient` 中；`CustomWebChromeClient` 无法访问该私有成员。将 matcher 上移到外层 `WebViewActivity`，供两个内部客户端共同调用，并新增生产链源码契约锁定作用域。
- 本次只修复 Kotlin 可见性/作用域，不改变页面捕获门槛、PPRule 解析、网络行为或验收断言。修复后的新 SHA 必须重新通过 CI 编译；API28/API35 真实站点测试仍不能提前视为通过。
