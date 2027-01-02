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

# 第五类专属编号 184｜补齐多卷目录的保守扩展提取（2027-01-03，待 CI）

- #183 的 API35 artifact 显示 17K 真实详情页包含第四卷连续章节，但当前静态 listRule 解析快照没有返回预期章节，测试在正文提取前失败。猫扑中文样本页标题为“第二章 完备的队伍（第1页）”，候选正文仅 815 字符，尚不足完整章节门槛。
- BadcatWapPageParser.parsePage 现在在静态目录结果之外检查同 Host 的保守 TOC 候选；只有候选章节数更多、至少 3 条、且每条标题符合中文/英文章节标题白名单时才用于当前快照。该发现结果不写入持久规则；仍需既有跨页验证流程后才可持久化。
- 新增多卷/多分组目录回归：静态规则只命中前一卷时，快照能覆盖同一作品后续卷章节，并保持 URL 去重和顺序。
- 本提交尚待第一层与第五类 API28/API35 CI；猫扑同章分页聚合、SPA 路由监听、AJAX/JSON-only 数据适配仍未完成，不能宣称已支持或通过。

# 第五类专属编号 183｜扩大小说网站与不规则章节路由覆盖（2027-01-03，待 CI）

- 新增猫扑中文 `www.mpzw.la` 的 `/{workSlug}/{opaqueChapterId}.html` 章节路由识别。opaque ID 不作为充分证据；必须有编号中文章节标题、同 Host/同作品上一章与下一章链接、有效低噪声正文候选。规则按 workSlug 隔离，补充作品名/章节标题推断与负向回归。
- 新增猫扑中文《寻宝师》第2–6章真实 WebView 样本：五个 opaque ID 来自同一作品公开目录，验证每章≥1,000字符、五章合计≥5,000、标题匹配、排行/推荐噪声排除、XPath 五页跨页验证、规则持久化及 Canvas handoff。该样本只待 CI，不提前记通过。
- 17K 五章样本改为《在枫吟》第四卷第1–5章：第二卷第3章仅864字，低于每章1,000字符门槛，故不采用；第四卷五章公开标注字数分别为1,883、1,719、4,132、8,588、2,899，均达到预检门槛。仍由生产 WebView 先解析真实目录，再选取连续章节执行五页验收。
- 听雨中文网实测《经久》第3章页面标记(1/2)，导航“下一页”指向同章续页。其原五章 E2E 样本不成立，改为拒绝把“下一页”误认“下一章”的分析器回归；同章多页仍未实现完整聚合，不登记该站五章通过。
- #182 第一层 run 53298232690 成功；第五类 run 53298232681 instrumentation 编译成功但 API28 失败于听雨分页样本、API35 失败于听雨和17K两章目录样本。知途、逐浪、好心情本轮 API28/API35 均通过；17K历史 #178 的双端五章证据保留。新 SHA 重新执行第一层及 API28/API35。
- 不降低每章1,000字符、五章5,000字符、噪声排除、同 Host/不同章节、跨页 XPath、规则持久化或 Canvas handoff 标准；不访问停用服务器/私有 API，不登录或绕过付费/VIP/验证码，不启动第二层八类验收，不修改原版 APK/DEX/原始数据。

# 第五类专属编号 182｜修复扩展覆盖 CI 回归（2027-01-02，待 CI）

- #181 第一层失败根因：听雨章节标题推断把 document.title 的站点尾缀并入章节名，回归期望“第2章”而实际为“第2章 - 听雨中文网”。修复为：H1 含章节号时保留 H1 中完整章节标题；H1 不含章节号时只提取文档标题中的章节编号，避免域名/站点尾缀污染。
- #181 第五类 E2E 编译失败根因：新增 17K 动态目录测试调用 assertEquals，但测试文件未导入；改用已导入的 assertTrue，保持五个不同章节 URL 断言不变。
- #181 首轮 CI：第一层 run 53297751717（1417 项 1 失败）；第五类 run 53297751667 API28 跳过、API35 未完成真实站点测试。#182 新 SHA 重新运行第一层及 API28/API35。
- 不降低正文长度、连续五章、去噪、跨页 XPath、规则持久化或 Canvas handoff 标准；不访问停用服务器/私有 API，不启动第二层八类验收。

- #181 首轮 CI 结果：第一层 run 53297751717（SHA a14bee04ad1f9325223f0bbf999383a832cbdada）1417 项中 1 项失败；听雨章节标题推断把页面标题尾缀“ - 听雨中文网”误并入“第2章”，#182 改为优先取可见 H1 的章节名；若 H1 没有章节号则仅取文档标题中的章节编号。
- 第五类 run 53297751667 的 instrumentation 编译失败：新 17K TOC 测试使用了未导入的 assertEquals，#182 改用现有 assertTrue；API28 因编译失败跳过，API35 也未完成真实网站测试（同时记录到一次 adb exit code 1）。不能把这轮视作站点验证结果。
- #181 扩展听雨中文网 /info/{bookId}/{chapterIndex}.html 数字章节路由：必须同时满足章节编号标题、同作品上一章/下一章链接和正文候选；规则按 bookId 隔离。新增标题/作品名推断、两页分析器回归和五章真实 WebView 测试（《经久》第 2–6 章）。同章分页 URL（如 _1.html）不得被误判为新章节。
- #180 第一层 run 53295935991（SHA aa489a6a9a26664a9babb367ac219305dd9ea129）失败于一条新增回归断言：测试误把作品详情 /novel/example 当作 NovelStella 章节路径；#181 改为实际章节路径 /example/chapter-one，修正测试预期，不改生产逻辑。
- #180 第五类 run 53295936139：API28 的 7 项 instrumentation 全部通过；API35 的 7 项中 6 项通过（知途、逐浪、好心情、契约测试等），17K 第五章因正文片段包含 Canvas 尚不支持的嵌入控件/不安全链接而被生产安全检查以 UNSUPPORTED_RULE 拒绝，故该样本未持久化规则。不能降低安全门槛或登记该轮 17K 双端通过。
- #181 将 17K 样本改为从真实详情目录动态选取《仙尊重生我妈卖鱼供我复读》第 31–35 章（书号 3688893），不再硬编码可能含嵌入控件的旧章节；测试先通过生产 WebView 解析详情/目录，再依目录链接打开连续五章。安全拒绝逻辑保持不变。
# 第五类专属编号 181｜扩展听雨中文网数字章节路由覆盖（2027-01-02，待 CI）

- 扩展目标：听雨中文网 /info/{bookId}/{chapterIndex}.html 数字章节路由。路由数字不是充分证据，必须同时验证章节编号标题、同作品上一章/下一章链接和有效正文候选。
- 新增分析器逻辑：同作品章节路由识别、按 bookId 生成规则存储作用域、章节标题/作品名推断；新增两页回归测试及五个连续真实章节 API28/API35 WebView E2E。目标样本《经久》第 2–6 章（路径 index 1–5），保留每章≥1,000、合计≥5,000、排噪、五页 XPath 验证、规则持久化和 Canvas handoff 全部门槛。
- #180 新增的 NovelStella 存储隔离断言误用了作品详情路径 /novel/example；#181 改为真实章节路径 /example/chapter-one，预期作品 slug example。
- #180 第一层 run 53295935991 integration-contract 失败待本次校准复验；第五类 run 53295936139 API28 当时仍运行、API35 pending。新 SHA 结果待 CI，不登记听雨/好心情通过。
- 不访问停用服务器/私有 API，不登录或绕过限制，不启动第二层八类验收，不修改原版 APK/DEX/原始数据。

# 第五类专属编号 180｜修正好心情 query 章节路由的规则存储作用域（2027-01-02，待 CI）

- #179 第一层 run 53295116527（SHA eb8ca7195d681ec601d5e1878afd9a1f7512abbf）失败：integration-contract 1416 项中 1 项失败，失败用例为 recognizesGoodMoodArchiveChapterQueryRoutesAndKeepsOneHostLearningScope。
- 根因已定位到 contentRuleStorageKey：路径 /novel/chapter?id=... 被宽泛的两段式 /novel/{workSlug} 规则识别为作品 slug=novel，生成 www.goodmood.asia#content-work:novel；但该站所有章节共用 query endpoint，应按 Host 作用域 www.goodmood.asia 学习。
- 修复：在通用两段式作品 slug 分支之前，明确将 /novel/chapter query endpoint 归入 Host 级 key；真正的 /novel/{workSlug} 仍保留按作品隔离，并补充回归断言。没有改变 XPath、正文质量、跨页验证、规则持久化或五章验收门槛。
- #179 第五类 E2E run 53295116505 已完成 instrumentation 编译，API28 当时仍运行、API35 pending；当前没有好心情站点通过结论。#180 新 SHA 必须重新检查第一层与 API28/API35 E2E。
- 第二层八类验收不启动；不访问停用服务器/私有 API，不登录或绕过限制，不修改原版 APK/DEX/原始数据。

# 第五类专属编号 179｜增加好心情原创文学五章真实 WebView 验证（2027-01-02，待 CI）

- #178 已通过：第一层 run 53291781479 对应 SHA a608d709de0a6e2e9b06221c977cc04b4bec6fe6，完整 job success；第五类 run 53291781505 的 API28/API35 两个 emulator step 均实际执行成功，每端 6 项测试、0 failures、0 skipped。
- #178 三个真实网站均达到双 API 连续五章门槛：17K、知途、逐浪。API35 日志显示第五章一次生产捕获快照中 stored XPath 暂未匹配（空快照、无明确安全拒绝），但 overlay 没有被删除；稍后的完整 DOM 中相同 XPath 通过检查，五章总体验收成功。
- 新增站点为好心情原创文学当前只读历史档案《边陲野村》。目录页面明确列出连续第一至第五章；章节 URL 为 https://www.goodmood.asia/novel/chapter?id=165765、165766、165779、165803、165837。网页预检已打开首章，确认标题、长正文、上一章/下一章导航；其余四个 ID 来自同一作品目录的明确章节链接。该站是历史档案，不表述为当前活跃连载平台。
- 新增独立 Android instrumentation 测试，五页均通过生产 WebView → PPRule 正文提取 → Canvas handoff；要求每章≥1,000 字符、五章合计≥5,000 字符、章节标题匹配、排除档案号/责任编辑/返回目录噪声、同 Host 不同章节 URL、规则持久化和首章 XPath 五页跨页验证。新增 integration-contract 回归验证该站 /novel/chapter?id= 显式章节路由和 Host 级规则学习作用域。
- 本记录仅为测试样本和回归新增，不代表好心情站通过。新 SHA 第一层与第五类 API28/API35 结果待 Actions 实际验证；不跳过/放宽任何断言。第二层八类验收不启动；不访问停用服务器/私有 API，不登录或绕过限制，不修改原版 APK/DEX/原始数据。

## #177 | 逐浪标题识别修复与 17K 已验证规则提取诊断

- **状态：** 源码与回归测试已准备，等待 main 自动触发的第一层及第五类 API28/API35 CI；不登记任何真实站点通过。
- **#176 实际结果：** 第五类 run 53281606434（测试 SHA 64d73bd7100af8cae9173e121978bdd18c6fe417）API28/API35 均执行，每端 6 项测试、2 项失败。逐浪失败现场为 readyState=complete、正文候选约 2,433 字符/44 段、低链接比例，但无 H1，只有通用 H2；编号章节标题存在于 document.title，原识别器只读取 H1，故 standalone chapter recognition 为 false。#177 仅在严格 /{numericBookId}/{numericChapterId}.html 路由下允许编号中文 document.title 作为标题证据，并继续强制正文候选与同书上一章/下一章链接；章节标题推断优先提取 title 中章节名，避免将作品 H2 当章节名。
- **17K 失败定位：** API28 在第 5 章、API35 在第 4 章规则持久化断言失败。API35 artifact 日志显示第 4 章的既有 XPath 在当前 WebView DOM 上仍返回 Success(true)，候选 XPath/正文长度/段落/链接比例也可发现，但 stored-rule extraction 未成功，随后 fallback 候选仍能提取正文。因此不能简单归因为 XPath DOM 漂移。#177 增加安全诊断字段（存储 XPath、当前候选摘要、提取失败码/原因），不记录正文或完整 DOM；根据下一轮证据再作最小生产修复，不放宽规则验证/正文噪声门槛。
- **知途：** API35 五章真实 WebView 测试通过；API28 当前 artifact 未保存其独立 DOM 诊断，本轮不宣称双端通过。
- **保留门槛：** 三站每站五个连续不同章节；每章至少 1,000 字符、五章至少 5,000 字符；标题正确、正文排噪、Canvas handoff；双页规则持久化及首章 XPath 对五页生产跨页验证；API28/API35 均须独立通过。
- **范围：** 只处理用户主动打开的公开免费小说章节；不访问停用服务器/私有 API，不绕过登录/VIP/验证码，不恢复自动网站探索器，不修改原版 APK/DEX/原始数据，不启动第二层八类验收。

## #176 | 更换知途当前正式章节路由并诊断 17K/逐浪失败

- **状态：** 代码、分析器回归和 E2E 诊断已更新，等待第一层及 API28/API35 第五类 CI。
- **#175 第一轮结果：** 第一层 run 53278868041（SHA 541d3013a64ef463a5241fe18e06ac8fca3e46d7）成功。第五类 run 53278937955 两个 API step 均实际执行，均失败：逐浪页面加载完成但未交接 Canvas；17K 在 API28 第 5 章、API35 第 4 章后读取不到 verified XPath；知途旧 stories 子域访问进入 Chrome error 页面。
- **知途公开入口复核：** 当前正式阅读页为 www.knowpaths.com/works/{work}/chapters/{chapter}/；《苍山血脉》第 1–5 章均公开免费。旧 stories.knowpaths.com/read 路由不再作为当前站点 E2E 样本。
- **本次修复：** 为知途四段作品/章节路由增加 DOM 后置识别，要求编号中文 h2/h3、同作品下一章链接和正文候选；规则存储按作品 slug 隔离；书名从 h1 获取，章节名优先从编号 h2/h3 获取。新增单元测试验证首章/第二章、同作品跨页 XPath 和非章节作品页拒绝。
- **诊断补强：** no-handoff 时采集页面标题、heading 标签文本、章节导航 href、显式 URL/DOM 章节识别结果和候选摘要；每个已交接章节记录当前持久化 XPath、上一条已验证 XPath 在本章的验证结果及候选摘要。日志不含小说正文或完整 DOM。
- **回归 fixture 修正：** 知途两页单元样本为第二章补齐第三章 next-link 目标；正式 URL 含 chapters 段，按既有显式章节 URL 规则应返回 true，DOM 后置识别仍独立验证正文候选和同作品导航。
- **逐浪和 17K：** 本轮不猜测根因、不放宽门槛；新 E2E 诊断将确定逐浪 DOM 识别/候选失败位置，以及 17K 在第 4/5 章出现的规则失效原因。
- **验收要求：** 每站五个不同连续章节；每章正文至少 1,000 字符、五章合计至少 5,000 字符、标题正确、页面噪声不进入正文、Canvas handoff；首章不得持久化，双页验证后必须保存；首章 XPath 必须对五页通过生产跨页验证。API28/API35 均需单独通过。
- **范围：** 仅公开免费小说章节；不访问停用服务器，不绕过付费/登录，不修改原版 APK/DEX/数据，不触发第二层八类验收。

## #175 | 增加中文小说网站并将每站连续正文样本扩展到五章

- **状态：** 代码与回归测试已准备，等待 main 提交后的第一层及第五类 E2E 实际结果。
- **样本范围：** 17K（同一作品第 1–5 章）、知途（同一作品第 2–6 章）、逐浪（免费目录第 1–5 章）。每站独立 @Test，每个 API 28/API 35 都实际打开 15 个页面（每站 5 个）。
- **逐浪公开章节地址：** https://m.zhulang.com/636313/16869.html、17521.html、18877.html、20794.html、21641.html（目录显示连续免费章节）。新增数字书号/章节号的 DOM 后置独立章节识别；不扩大显式 URL 规则，必须同时验证编号中文标题、同 Host 同书号上一章/下一章链接及正文候选；不放宽正文 XPath 质量或跨页验证条件。
- **知途公开章节地址：** https://stories.knowpaths.com/read/?chapter=85&story=75 至 chapter=89，连续第 2–6 章；handoff 必须保留 query，防止错误章节被误判为同一页面。
- **17K 公开章节地址：** https://www.17k.com/chapter/3690410/50802388.html、50802389.html、50802392.html、50802394.html、50802396.html，连续第 1–5 章。
- **每站验收：** 五个不同章节 URL；每章正文至少 500 字符且标题非空；过滤对应站点推荐/页面噪声；首章不得持久化；第二章起必须读取到已验证规则；同一首章候选 XPath 必须在全部五章 DOM 上通过生产 verifyContentCandidate；每章均完成 Canvas handoff。
- **状态隔离：** 每站开始清除请求 Host 及已批准 canonical Host 的旧 overlay；结束时清除所有实际 Host key、pending store 和 page session，防止跨次运行残留造成假通过。
- **隐私：** 日志仅输出站点、URL、章节标题、正文长度、候选 XPath 和验证结果；不输出正文片段或完整 DOM。
- **范围说明：** 听雨等分页站点暂不计入连续章节样本，避免把同一章的 1/2、2/2 页面误当成两章；后续应单独验证同章分页边界。
- **验证边界：** GitHub Actions API 28/API 35 是模拟器验证，不等同用户手机实机；不访问停用服务器，不绕过登录/VIP，不触发第二层八类验收。

# 第五类专属编号 174｜避免 WebView 空 DOM 重试清除待验证正文候选（2027-01-02）

- 第五类 E2E #33（run `53274707878`，SHA `135a4b9999e81cf59e8c496324857db71608c9f6`）中，API28/API35 真实 17K 测试均在 verified content XPath 持久化断言失败；SDK、KVM、Gradle 与 instrumentation 编译通过，两端其他两项测试通过，API28 与 API35 均实际执行。
- API35 artifact `18456860817` 的 DOM 诊断显示两章都完成加载，候选 XPath 完全相同（`/body[1]/div[1]/section[1]/article[1]`，confidence 1.0），生产跨页验证器对首章候选返回 `Success(true)`。因此本轮证据不支持把失败归因于候选发现或 XPath 跨页结构不稳定。
- 静态追踪 `BadcatWapGeneratedRuleStore.observeChapterSample`：第一章候选存入 `pendingContent` 后，若 WebView 有限重试中出现同 URL 或第二章 URL 的空候选 DOM 快照，原逻辑会删除待验证样本。之后完整第二章即使候选可用，也可能只被保存为新的第一样本，导致 verified overlay 为空。该路径与 API35 最终 DOM 的成功跨页诊断相符；API28 同样出现持久化断言失败，但本轮 artifact 未保留其独立 DOM 诊断。
- 修复仅改变空候选快照的待验证状态处理：保留最近有效样本；若当前页面有候选但无法跨页验证，则仍用当前候选替换待验证样本。没有放宽同 Host/不同 URL/正文质量/排除推荐区/持久化条件，也没有把单页候选激活为 verified rule。
- 新增 Robolectric 回归：第一章完整候选 → 第一章同 URL 空重试 → 第二章空快照 → 第二章完整 DOM，要求第二章仍与第一章交叉验证并持久化。新 SHA 第一层与第五类 CI 待实际验证；不把本次实现记录当作测试通过或 17K 站点通过。
- 未访问停用服务器/私有 API，未登录或绕过 VIP/付费/验证码，未修改原版 APK/DEX/原始数据，未启动第二层八类验收。

---

# 第五类专属编号 173｜API28/API35 WebView E2E 独立执行（2027-01-02）

- 用户明确授权修改第五类 CI workflow。当前 workflow 两个 emulator step 默认串行，API28 失败会使 API35 step 自动 skipped，无法区分 API35 自身结果。
- 在 API35 step 添加 `if: ${{ !cancelled() }}`，让其在 API28 失败后仍执行；只有整条 workflow 被取消时才跳过。没有使用 `always()`，避免取消后仍继续启动昂贵模拟器。
- 两端仍运行相同的 `:app:connectedDebugAndroidTest` instrumentation 类，API 版本分别保持 28/35；没有删测试、改变断言、允许失败、修改生产解析门槛或改变真实站点通过标准。Job 只要任一 API 失败仍然失败；artifact 上传逻辑保持不变。
- 本次 workflow 修改本身命中该 workflow 的 push path，提交后应自动触发第五类 E2E。必须按新 SHA 检查 API28 与 API35 两个 step 是否都实际执行，并分别检查测试结果和证据 artifact。第一层 CI 不由本次 workflow-only path 触发；第二层八类验收不启动。
- 未访问停用服务器/私有 API，未构建 APK，未修改原版 APK/DEX/原始数据。

---

# 第五类专属编号 172｜诊断 API35 真实 17K 正文 XPath 双页验证失败（2027-01-02）

- 第五类 E2E #31（run `53229997124`，SHA `1edb9d415b0d6af8620ca901c00e9a6ba9b91095`）已通过 SDK/KVM/Gradle、主 APK 与 AndroidTest instrumentation 编译。API28 的三项测试全部通过，其中真实 17K 双章节测试通过；API35 的两项既有测试通过，真实 17K 测试在最后的 verified content XPath 持久化断言失败。第一层 #680（run `53229997092`）成功，完整 App JVM 单元测试通过。
- API35 artifact `18438481354` 的真实站点日志显示两章均到达 `onPageFinished`，两章正文均被提取，长度/标题/推荐区排除断言通过；但第二章解析期间仍报告没有静态或跨页验证的 WAP 正文规则，最终 verified overlay 为空。失败发生在规则候选发现/跨页验证/持久化路径，尚不能进一步断言具体是哪一环。
- 日志中出现 Chromium SSL handshake `net_error -201` 和 `primaryError=4`，但 `onReceivedSslError` 回调没有 `isForMainFrame` 字段；此前日志错误标注为 `mainFrameSslError`，不能据此认定主文档 TLS 失败。现改为中性 `sslErrorCallback` 标识；没有改变既有 SSL handler 策略。
- 增强真实站点 instrumentation：在每章 Canvas handoff 后，从同一生产 WebView 内存读取当前 DOM，构造仅驻留测试进程内存的 `SourceDocument`；直接运行生产候选分析器并输出 XPath、置信度、正文长度、段落数、链接比例及首章候选跨页验证结果。日志不输出/保存 HTML 或小说正文，不改变生产解析、验证和持久化门槛。
- 目前真实 17K 只在 API28 通过；API35 未通过，故 17K 总体验收仍不通过。下一轮按新 SHA 结果检查候选诊断，定位是候选为空还是稳定 XPath 跨页验证失败，再做最小生产修复。未访问停用服务器，不登录/绕过 VIP，不启动第二层八类验收。

---

# 第五类专属编号 171｜修复 WebView 诊断 matcher 内部类作用域编译失败（2027-01-02）

- 最新 SHA `2085255d7317d2ab48c6829f0ef9c24256648d8f` 的第一层 run `53229504848` 与第五类 WebView E2E run `53229504843` 均在 `:app:compileDebugKotlin` 失败，准确错误为 `WebViewActivity.kt:483:17 Unresolved reference 'isLive17kDiagnosticSession'`。integration-contract 测试、固定 Rhino artifact 与 extension source 校验均已通过；App JVM 测试未执行，AndroidTest instrumentation 编译未完成，API28/API35 两步均 skipped。
- 根因：`isLive17kDiagnosticSession` 被声明为 `CustomWebViewClient` 内部类的 private 成员；`onProgressChanged` 位于兄弟内部类 `CustomWebChromeClient`，不能访问该成员。不是 Android API 28 兼容问题，也不是 PPRule 运行时解析失败。
- 修复：将 matcher 移至外层 `WebViewActivity`，让两个内部客户端共享；增加源码契约回归，验证 matcher 位于两个客户端声明之前且只声明一次。
- 保留所有既有测试和页面捕获条件；不改 workflow、不删测试、不降低断言。修复提交按精确 SHA 自动触发第一层与第五类 workflow，必须分别检查 Kotlin 编译、完整 JVM 测试、AndroidTest 编译及 API28/API35 运行。未访问停用服务器或私有 API，未修改原版 APK/DEX/原始数据；未启动第二层八类验收。

# 第五类专属编号 168｜17K 真实 WebView 页面停留在 loading 的失败定位（2027-01-02）

- 基于 main `f8dd34d8517b08d5f822d51bda884dfbf16b2980`，跟踪诊断提交后的第五类真实 Android WebView E2E #29（run `53228341401`，job `164835213831`）。SDK、KVM、Gradle、主 APK 与 AndroidTest instrumentation 编译均成功；API28 执行 3 项测试，前 2 项通过，真实 17K 站点测试失败；API35 因 API28 前置失败被跳过。
- 失败发生于第一章 Canvas Activity handoff 等待 90 秒超时。诊断快照：最终 URL 仍为 `https://www.17k.com/chapter/3690410/50802388.html`，标题为“监控里多了一个我_监控里多了一个我_听雾65-17K小说网”，`document.readyState=loading`，`document.body` 文本长度为 0，HTML 长度为 2134。
- 对照生产 `WebViewActivity.captureBadcatWapPage`：捕获脚本明确要求 `document.readyState === 'complete'`，未完成时返回 null 并进入有限重试；只有取得完整 HTML 后才会进入章节识别、正文候选分析和 PPRule 解析。因此本次失败尚未进入正文 XPath、双页规则验证/持久化或 Canvas handoff 的生产解析阶段。
- 当前日志未提供明确的主文档网络错误、HTTP 状态、TLS 错误或验证码证据；不能断言是反爬、站点故障或应用解析缺陷。网页搜索能看到该作品详情信息，但网页搜索结果不等于 Android WebView 已成功加载章节 DOM。
- 结论：17K 站点仍未通过；真实 Android WebView 小说网站 App 级通过数仍为 0。API28 两项通过仅是同一 instrumentation 中的其他回归；API35 未执行。不得把本次失败归咎于 PPRule XPath，也不得放宽 readyState/正文质量门槛或伪造站点通过。
- 下一步：保持生产捕获门槛不变，补充可观测的主文档加载生命周期/错误证据（onPageStarted、onPageFinished、主框架网络/HTTP/TLS 错误与页面进度），再决定这是 CI 网络/站点加载阻断还是需要修复 WebView 生命周期接线；只有 DOM 完整后才继续验证正文提取、第二章交叉验证、规则持久化及 Canvas 交接。仍不访问停用服务器/私有 API，不绕过登录、VIP、付费或验证码，不启动第二层验收。

---

# 第五类专属编号 165｜17K 真实 Android WebView 双章节净化验证（2027-01-02）

- 在既有 `BadcatWapWebViewEndToEndTest` 中新增真实公网页面测试，保留原有本地 HTML fixture 回归。测试通过生产 `WebViewActivity` 直接加载两个公开、非 VIP 的 17K 章节页：`https://www.17k.com/chapter/3690410/50802388.html`（《监控里多了一个我》首章）与 `https://www.17k.com/chapter/3690410/50806492.html`（同书最新章）。两页已分别人工打开确认可读正文，均显示独立章节标题/正文及“编辑推荐榜”推荐区。
- 每页必须由生产 WebView 完成当前页面 DOM 捕获、独立章节识别、正文候选发现、正文净化和 Canvas reader Activity handoff；检查正文长度/标题、拒绝把“编辑推荐榜”混入正文。两页属于同 Host、同作品、不同章节 URL；第二页必须与第一页交叉验证并持久化 verified content XPath。任何网络、DOM、独立章节识别、正文候选、规则持久化或 Canvas handoff 失败均使 instrumentation 失败，不 skip、不降断言。
- 测试清理本轮 Host 规则与页面会话；不登录、不调用私有 API、不访问停用服务器、不绕过 VIP/付费/验证码。未请求同章分页、未自动遍历作品链接。
- 首次运行 #53225182518（SHA `177eca79922253d79865edf3b5b1cb45ed8a426e`）：AndroidTest 编译成功；API28 的合成 HTML fixture 测试通过，真实 17K 测试在 Canvas handoff 后的完整 URL 字符串相等断言失败；API35 因 API28 前置失败跳过。该失败没有证明 17K 站点通过，也未到达两章节 XPath 持久化断言。检查发现断言把最终 WebView URL 的查询参数也纳入相等条件；后续修复改为严格比较 HTTPS、Host 与章节 path，并输出请求/交接 URL 便于定位，不忽略跨站或跨章节变化。
- 本次修复待新 SHA API28/API35 真实执行；站点通过数仍为 0。

---

# 第五类专属编号 164｜25 个中文小说网站公开页面复查（2027-01-02）

- 基于 main `382c96a4177662aa0e7c676a8068b381474dfd4e`。按既有 #159 的 20 个主要中文站 + 5 个小型/独立中文站样本逐站手动打开公开首页；对其中可读站点继续进入作品详情、目录和少量章节页。没有自动发现、批量爬取、BFS 或遍历页面外链。
- 首页检查结果：25 站中 14 站返回了某种文本内容，11 站在本轮网页访问中无可读文本或访问失败。14 个有文本的结果中，番茄只返回启用 JavaScript 的应用壳、SFACG 停留在“数据载入中”、笔趣阁456根域名跳转到英文页面，不能按中文小说正文站通过计算。其余可读样本仍只表示网页文本层可见，不代表 Android WebView DOM 可捕获。
- 继续深查了纵横、七猫、17K、逐浪、溪马、吾爱字书、好心情、听雨和知途等站点的作品/目录/章节页面。观察到详情页内嵌目录、独立目录页、独立章节 URL、VIP/登录墙、转码正文、推荐区、听书控件以及章节内部分页等多种结构。
- 重点风险：溪马《叩问仙道》同一章节明确分为 1/3、2/3 等多个页面；听雨章节页面也出现 1/2、2/2 分页。当前 Web/WAP 生产链每次只解析用户当前打开页面捕获到的 DOM，不会把同一章节的多页自动拼接，因此这些样本只能算“单页可读”，不能算完整章节通过。该边界与既有 #110 的单响应行为记录一致，不把相邻章节误合并。
- 七猫抽样的第800/801章页面在“已读完最后一章”提示后出现另一作品的推荐正文，存在推荐内容混入候选正文的风险；必须在真实 DOM 中验证正文候选是否能排除推荐区，不能只凭网页文本视图判通过。纵横样本章节出现 VIP/登录墙，未尝试绕过。
- 生产链源码复核：普通 WebView 页面完成加载后，捕获当前 document.documentElement.outerHTML，并最多进行 5 次有界重试；当前实现不遍历作品链接，也不自动请求同章分页 URL。自动分析必须仍由用户主动打开页面触发。
- 验收结论：本轮完成 25 站公开首页复查及 9 站左右的详情/目录/章节结构抽样；没有在 Android App 的真实 WebView 中运行这些公开站点的原始 DOM，因此没有执行 BadcatWapRuleCandidateAnalyzer，也没有验证 PPRule 生成/持久化、阅读时净化或 Canvas 正文一致性。**本轮 App 级站点通过数仍为 0。**
- 上一轮第五类 WebView E2E #25 已在 API 28 与 API 35 通过，但它使用本地合成 HTML fixture，只证明 WebView → PPRule → Canvas 的应用内链路，不代表任何公开站点通过。当前 main `382c96a` 的第一层 #678 也已通过；本轮未修改代码、未触发 CI、未构建 APK。
- 未访问停用服务器或小说站点私有 API；未登录、未绕过 VIP/付费/验证码；未修改原版 APK/DEX/原始数据。

---

# 第五类专属编号 155｜最低支持 API29 与 WebView 验收矩阵同步

- 按用户明确要求，应用 `minSdk` 从 28 提升到 29；API28及以下不再属于受支持安装范围。`compileSdk=36`、`targetSdk=36` 保持不变。
- 第五类 WebView E2E 设备矩阵同步为 API29 + API35，SDK 安装项移除 android-28 并增加 android-29。API29 验证最低支持系统，API35 验证较新系统。
- 第二类 reader stage2 workflow 的设备矩阵也同步从 API28/API35 改为 API29/API35；仍保持手动触发，本次不启动第二层验收。
- 之前 API28 `TextPaint.wordSpacing` 崩溃的处理仍有效：API29+ 原生属性可用；API28 fallback 仅作为防御性代码，不再宣称支持 API28。
- 新 SHA 自动触发第一层和第五类 E2E，待实际 API29/API35 instrumentation 结果；本记录不提前标记通过。

---

# 第五类专属编号 154｜API28 TextPaint wordSpacing 跨链兼容修复（2027-01-02）

- WebView E2E #22 / 第一层 #674 基于 SHA `7ca2f545830c6492efe94739ab9723eae7478d90` 暴露 reader 契约测试仍要求 API26 wordSpacing 门槛；全局复核发现 HTML 测量、Canvas/highlight 绘制、CSS span 和高亮 paint 状态比较也残留 API26 判断。API28 的 `TextPaint.wordSpacing` 方法不存在，故这些调用会导致运行时方法解析崩溃。
- 将所有生产 `TextPaint.wordSpacing` 读写/比较门槛统一为 API29；API28 保持默认字距且不调用缺失方法，API29+ 继续原生 CSS word-spacing。保留 CSS 声明解析与列模型数据，不提高 minSdk，不改 API28/API35 emulator 矩阵。
- 更新 JVM 源码契约，要求 API29 guard；将直接访问 wordSpacing 的 instrumentation 专项用例限制在 API29+，并保持 API28 完整 reader/WebView instrumentation 运行，不跳过 API28 整体测试。
- 本次代码/测试与文档同一原子提交；待新 SHA 第一层和 WebView E2E 按精确 SHA 验证。未访问停用服务器/外部小说网站，未修改 workflow、第二层验收、原版 APK/DEX/原始数据。

---

## 2027-01-02｜第五类 #151：API 28/35 WebView E2E 启用 KVM 硬件加速

- 追查 E2E #19 原始日志，确认 /dev/kvm 存在但 runner 用户没有读写权限（ProbeKVM 明确报错，kvm 组没有 runner 成员）；emulator action 因此自动关闭 Linux 硬件加速并以 -accel off 启动。workflow 又显式设置 ANDROID_I_WANT_MY_TCG=yes，允许 TCG 软件 CPU 模拟。API28 冷启动耗时 327143ms，后续 ddmlib 出现 ShellCommandUnresponsiveException，最终 adb install-multiple 超过 UTP 360 秒；这是 CI 模拟器运行方式配置错误，不是 APK/PPRule 断言失败。
- 最优修复：在 emulator action 前通过 udev 规则开放现有 /dev/kvm 给 runner 用户读写，并在 API28/API35 两个 emulator action 中强制启用硬件加速；通过 emulator 的 -accel-check 预启动检查确认 hypervisor 可用。移除 ANDROID_I_WANT_MY_TCG=yes，不再允许静默退回极慢的 TCG 软件 CPU 模拟。
- 新 SHA 自动触发的 E2E 必须在日志中确认 KVM 检测成功、硬件加速启用、API28/API35 instrumentation 实际启动并产生非零测试结果后，才可判定验收。此配置修复本身不代表 E2E 已通过；未启动第二层八类验收，未访问停用服务器/外部站点，未修改原版 APK/DEX/原始数据。

---

# 第五类专属编号150｜Canvas 命名锚点偏移与归档契约校准（2027-01-02）

- 第一层 #671（SHA c896e0496d60eef2358be181097b09f0114b0bf9）执行 1883 项 App JVM 测试，2 项失败：`HtmlFormatterTest.ppruleBlockSeparatorsKeepCanvasAnchorAndMediaOffsetsAligned` 仍出现命名锚点偏移 1 UTF-16 unit；`SourceChapterLocalBookContractTest.archiveImportsPersistSourceAndCanRestoreIntoPrivateStorage` 的断言期待 `archiveCopyUri`，而生产代码实际将 `temporaryArchiveUri` 传给 `ArchiveUtils.deCompress`。
- `CssChapterContentParser.htmlToReadableContent` 现暂存独占一行的 document-anchor marker，等下一段文本/图片确定位置并完成必要块分隔换行后再记录；连续标记保序，正文尾部锚点在最终输出长度处 flush。保留既有锚点/链接/图片偏移断言，不修改预期值。
- 本地归档契约断言改为检查真实生产调用 `ArchiveUtils.deCompress(temporaryArchiveUri, ...)`，不降低归档私有副本、AtomicFile、恢复目录及 URI 持久化约束。
- WebView E2E #19 的 instrumentation Kotlin 编译成功；API28 emulator 在安装 app APK 的 `adb install-multiple` 阶段超过 UTP 360 秒超时，未进入 instrumentation，API35 因 API28 前置失败跳过。Artifact 中 tests=0，不能将此结果记作 PPRule 通过或失败的功能断言。需继续处理 runner 安装阻塞/复测。
- #149 的首段缩进与本地书籍契约其余断言已在 #671 通过；本条修复待新 SHA 第一层复测。未修改 CI workflow、未启动第二层验收、未访问停用服务器/外部站点、未修改原版 APK/DEX/原始数据。

---

# 第五类专属编号149｜修复 PPRule 首段缩进判断并校准本地书籍源码契约（2027-01-02）

- 第一层 #670 的 1883 项 App JVM 测试中有 7 项失败。本记录处理两项已定位的独立原因：PPRule formatter 在清除标签后才判断首段标签类型，导致 `<sectional>` 这样的未知标签被误判为可缩进片段；本地书籍契约测试仍按旧实现的字段表达式/调用参数/清理变量名匹配源码。
- `HtmlFormatter.formatKeepMedia` 现在在剥除标签前依据原始 HTML 计算是否需要首段缩进；未知自定义标签不再被剥除后的纯文本误判为 inline fragment。保留标准 inline 标签首段缩进和普通 Legado 图片 formatter 行为。
- 更新本地书籍源码契约，使断言对应当前生产实现：本地朗读目录更新位于 `loadLocalInitial`；归档类型通过 `BookType.text | BookType.local | (archiveUri != null ? archive : 0)` 组合；失败清理使用 `bookForCleanup`；归档导入向事务 helper 传递命名参数 `archiveUri`。断言仍检查事务先后、目录身份、持久 URI 和授权保留顺序，不降低行为约束。
- 图片 option 测试改为通过 Jsoup 读取规范化后的 `img[src]` 属性，验证 Legado JSON option 经 HTML 属性编码/解码后仍保留原始值；不要求序列化 HTML 中出现不安全的未转义引号。
- 同轮剩余的 Canvas chapter-end document-anchor UTF-16 偏移问题仍单独跟踪；本记录不宣称 #670 全部失败已修复。Kotlin/JUnit 尚未在本地执行；新 SHA 第一层 CI 将自动复测。WebView E2E #18 仍需按原 SHA 跟踪，不能计为通过。
- 未修改 workflow、未启动第二层验收，未访问停用服务器/外部小说站点，未修改原版 APK/DEX/原始数据。

---

# 第五类专属编号148｜修复 WebView E2E Android Java resource 合并冲突（2027-01-02）

- WebView E2E #11 的 API 28 emulator 已启动，instrumentation 编译成功；执行真实测试前，`:app:mergeDebugJavaResource` 因 `hutool-crypto:5.8.22` 与 `hutool-core:5.8.22` 同时携带 `META-INF/INDEX.LIST` 而失败，API 35 因 API 28 前置失败被跳过。该次 run 没有进入 PPRule instrumentation，因此不是 PPRule 断言失败，也不能记为设备测试通过。
- 在 app Android packaging resources 中排除重复的 `META-INF/INDEX.LIST`。该文件是依赖 JAR 索引元数据，不是应用运行资源；只处理已由 Gradle 明确报告的重复路径，不排除其它资源、不改变 Hutool 依赖或测试断言。
- 新提交命中第一层与第五类 WebView workflow 的 app/build.gradle.kts push path；新 SHA 将各自排队/自动验证。第一层 #664 当前仍运行 integration-contract 测试，不取消、不重复触发；旧 #11 保留失败记录。
- 未修改 workflow、未启动第二层验收，未访问停用服务器/外部小说网站，未修改原版 APK/DEX/原始数据。

---
# 第五类专属编号147｜修复 Unicode 空白判断的 Kotlin 编译兼容性（2027-01-02）

- 第一层 #663 在执行 integration-contract 编译时明确失败：`Char.isSpaceChar()` 不是当前 Kotlin `Char` 接收者可用的扩展函数，导致 `CssChapterContentParser.kt` 第582、584行 unresolved reference；因此 #663 没有运行 integration-contract 测试，更没有进入后续 Rhino 校验与完整 App JVM 测试。
- 将两处判断改为 Java 标准库 `java.lang.Character.isSpaceChar(it)`，与 `Char.isWhitespace()` 并用，保留识别 U+3000 及其他 Unicode space character 的意图；不改变测试预期、不删测试、不跳过验证。
- #663 的报告 artifact 未生成，因为编译失败前没有测试结果文件。该修复提交将按第一层 push 路径自动触发新 SHA 验证；须先确认 integration-contract 编译与测试，再看后续完整 App JVM 报告。第五类 WebView #11/#12 按原 run 独立跟踪。
- 未修改 workflow、未启动/取消第二层验收，未访问停用服务器或外部小说站点，未修改原版 APK/DEX/原始数据。

---
# 第五类专属编号146｜PPRule 首段缩进与 Unicode 空白投影修复（2027-01-02）

- 第一层 #662 仍有 22 项 App JVM 测试失败；本记录只处理可由现有生产代码与回归直接定位的 PPRule 文本投影问题，不把其余失败归为同一根因。
- `HtmlFormatter.formatKeepImgAndSafeAnchors` 对以 inline-only 标签开头的片段，剥除标签后首行没有 block separator，导致第一段缺少既定全角缩进。PPRule 专用 `formatKeepMedia` 现在在首行未带缩进时补齐；普通 Legado `formatKeepImg` 路径保持原样。
- `CssChapterContentParser.htmlToReadableContent` 以前只用 `Char.isWhitespace()` 修剪行首/行尾；U+3000 全角空格不被该判断覆盖，导致 formatter 的段落缩进和纯空白段落进入正文。现在同时按 `isSpaceChar()` 识别 Unicode 空格，清除首尾缩进并跳过空白行。
- 保留现有回归断言，不修改预期值、不删测试、不降低锚点/图片/链接断言。`ppruleBlockSeparatorsKeepCanvasAnchorAndMediaOffsetsAligned` 的 chapter-end 锚点偏移差 1 尚未在本次处理，需结合下一轮报告继续定位。
- 下一轮第一层自动验证将同时复测上述两项；第五类 #11 API28/35 运行继续按精确 SHA 追踪。未访问停用服务器/小说站点私有 API，未修改原版 APK/DEX/原始数据，未启动第二层验收。

---
# 第五类专属编号138｜PPRule 注释预清理，阻止注释标记污染 DOM 投影（2027-01-02）

- 第一层 #661 的 HtmlFormatterTest.ppruleCommentsAreRemovedBeforeTheirMarkupCanCreateBlockSeparators 实际失败：注释中的伪段落标签在注释剥离前被 Jsoup.parseBodyFragment 解析，错误地产生正文块分隔符。
- 修复：preserveDocumentAnchors 在建立 DOM 前先使用既有 PPRule 注释规则剥离闭合/未闭合注释；随后才解析并投影真实元素 id。保留后续 formatText 清理步骤，不改变真实正文块、链接、图片或锚点语义。
- 复用现有失败回归覆盖注释中伪段落不生成 Canvas 分隔符；没有删除测试或放宽断言。
- 本次只处理已由失败栈与生产调用顺序确认的根因。第一层 #661 其余失败仍需逐项审查，不能将本修复描述为 22 项失败全部解决。API28/35 WebView E2E 仍以精确 SHA 的运行结果为准。
- 未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据或 CI workflow；未启动第二层验收。下一编号139。

---
# 第五类专属编号137｜PPRule 文本投影缩进、命名锚点与 WebView E2E 命令修复（2027-01-02）

- 第一层 #171（SHA `2c7a27a`）的 `HtmlFormatterTest` 暴露 PPRule formatter 在先插入段落缩进后又执行首行缩进替换，导致首段重复缩进；尾部全角空格也未被清理。现调整归一化顺序，并将全角段落空格纳入尾部清理，保持连续换行/空白段落归一策略。
- PPRule 安全片段把普通元素 `id` 投影为紧邻元素前的命名锚点后，移除原元素的 `id` 属性，避免链接元素同时保留 id/name 两套目标而破坏标准 href 投影；已有同值 `a[name]` 不重复插入。
- WAP 章节 URL 门禁现在同时拒绝页面 URL 和章节 URL 中的 fragment，修复原测试明确覆盖的带 fragment 页面 URL 被错误接受问题。
- 第五类 #8 API 28 模拟器已成功 boot；instrumentation 未执行，失败根因为 emulator-runner 将多行 script 分行执行，Gradle 命令末尾的反斜杠被当作独立 task `\\`。API28/35 的 Gradle instrumentation 命令改为单行；保留原 task、class filter 和所有测试。
- 本次修改不代表 PPRule/Canvas 或真实 WebView E2E 已通过；其他第一层失败继续逐项排查。未访问停用服务器/外部网站，未修改原版 APK/DEX/原始数据，未触发第二层八类验收。

---

# 第五类专属编号170｜补齐归档 staging 契约中的字面量转义（2027-01-02）

- #169 提交后的复核发现 `SourceChapterLocalBookContractTest` 还有一处 `finallyBlock.contains("local_book_archive_staging/$archiveKey")` 未转义；此前同一文件的首处已修正，但 Kotlin `String.replace` 只替换首个匹配。该处会再次被 Kotlin 当成测试变量引用。
- 将 finally 清理断言中的 `$archiveKey` 转义为字面量 `\$archiveKey`，与生产源码文本匹配意图一致；再检查全文件 `$` 使用点，剩余的 `BookType.localTag`、`${source.name}` 及两个 `$archiveKey` 均为显式转义的待匹配源码片段。
- #169 的其余修复保留。第一层 #169 对应 run 已排队/可能即将启动，仍不取消；本次额外修复会自动触发最新 SHA 的第一层，按各自 SHA 区分结果，不将旧 SHA 的失败误判为新代码结果。
- 不删除或跳过测试、不降低断言；不修改生产代码、workflow、第二层验收或原版 APK/DEX/数据。

---
# 第五类专属编号169｜第一层 app JVM 测试源码编译修复（2027-01-02）

- 第一层 run #657 的 `:integration-contract:test` 与固定 Rhino artifact/source integrity 步骤均成功；随后 `:app:compileDebugUnitTestKotlin` 失败，日志给出 7 处 Kotlin 测试源码错误，尚未进入 app JVM unit tests。
- `BadcatWapGeneratedRuleStoreTest.detail()` 中 `"第$it章"` 被 Kotlin 解析为变量 `it章`，改为 `"第${it}章"`，只修复字符串插值边界，不改变 fixture 章节标题。
- `SourceChapterLocalBookContractTest` 补入实际使用的 `assertFalse` import；对源码契约中要匹配的生产字符串 `${source.name}` 与 `$archiveKey` 进行转义，避免测试文件把这些待检查的源码片段误当成自身变量插值。
- 保留所有原有断言与测试类，不跳过/排除测试，不改变生产代码或行为。编译修复提交会命中第一层 app JVM 测试路径并自动重跑第一层；本轮只需追踪新 SHA，不触发第二层八类验收。
- 日志另出现 OkHttp cancellation handler 的 `IllegalStateException: Unbalanced enter/exit`，但它不是此次编译失败的终止原因；若后续 JVM 测试运行阶段仍出现，将按独立失败堆栈追踪。
- 不访问停用服务器/小说站点私有 API，不修改原版 APK/DEX/原始数据。

---
# 第五类专属编号168｜修正 TCG 环境变量的 workflow YAML 层级（2027-01-02）

- #167 提交后自动触发的 WebView workflow run #7 在 job 创建前即失败，GitHub Actions 未生成任何 job。复核 main 中的 YAML 发现 `env` 被放在 `with` 之后，导致 `api-level`、`target`、`script` 等原有 action inputs 错误嵌套在 `env` mapping 内，`with` 为空；因此 #7 没有验证 TCG 修复。
- 修正 API28 与 API35 两个 step 的 YAML：`uses` 后先声明 step-level `env: ANDROID_I_WANT_MY_TCG: "yes"`，再声明独立的 `with:`，将原有全部 action inputs 保持在 `with` 下。TCG 环境变量现与 action inputs 同级，action 可将其传递给 emulator 子进程。
- 保留 API28/35、x86_64 Google APIs、`-accel off`、真实 instrumentation 命令和 evidence artifact。没有更改测试断言、没有跳过 emulator、没有降低验收门槛。
- 旧 WebView run #6（SHA `e0e4ce1`）仍在运行且不取消；第一层 #657 的 integration-contract step 已成功，app JVM unit test 仍运行中。此次只修改第五类 workflow 和同步记录，不触发第一层或第二类手动验收。
- 本次 workflow push 将自动触发第五类 run #8；提交后按精确 SHA 确认其是否进入 queued/in_progress，并检查 GitHub Actions 是否成功解析 workflow/job。只有看到 emulator boot 和 instrumentation 结果后才能判断修复是否有效。
- 不访问停用服务器/小说站点私有 API，不修改原版 APK/DEX/原始数据，不修改第一层或第二类 workflow。

---
# 第五类专属编号167｜API 28/35 模拟器 TCG 软件加速启动修复（2027-01-02）

- 第五类 WebView run #5 的 API 28 job 日志明确显示 runner 以 `-accel off` 启动 Android Emulator，紧接着报错：`Software CPU emulation (-accel off) is not supported ... (or set ANDROID_I_WANT_MY_TCG=yes to force TCG software emulation)`；随后 ADB 找不到 emulator-5554，API 35 被前置失败跳过。AndroidTest instrumentation 编译已成功，这次失败属于模拟器宿主启动配置，不是 PPRule 测试断言失败。
- 修复第五类 workflow 的 API 28 与 API 35 两个 emulator-runner step，分别显式设置 `ANDROID_I_WANT_MY_TCG: "yes"`，按 Android Emulator 自身错误提示启用 TCG 软件模拟。保留现有 `-accel off`、x86_64 Google APIs 镜像、API28/35 双矩阵、90 分钟 job timeout、instrumentation 命令和报告上传；不跳过真实 WebView 测试、不改变断言、不降级设备 API。
- 当前旧 WebView run #6（SHA `e0e4ce1`）保持运行且不取消；它的 workflow 定义仍是旧配置。此次 workflow 文件 push 会按既有 push.paths 自动产生后续第五类 run；该 workflow 的 concurrency `cancel-in-progress: false` 应使新 run 等待旧 run 退出，而不是取消旧 run。提交后必须按精确 SHA 确认实际排队/启动状态。
- 同一 SHA 的第一层 run #657：`:integration-contract:test` step 已成功；`:app:testDebugUnitTest` 仍运行中。workflow-only 变更不命中第一层源码路径，不触发第一层或第二类手动验收。
- 此项修改仅处理 GitHub-hosted emulator 的 TCG 开关。即使 API28/35 模拟器成功启动，也仍须看真实 instrumentation 结果；不能将编译成功或 emulator boot 成功视为第五类通过。
- 不访问停用服务器/小说站点私有 API，不修改原版 APK/DEX/原始数据，不修改第一层或第二类 workflow。

---
# 第五类专属编号166｜WAP 生成 XPath 根上下文修正（2027-01-02）

- 第一层 #656 在 #165 提交 55856f4 上仍有 22 项 WAP analyzer 测试失败。日志明确显示最短失败表达式为 `/html[1]/body[1]/main[1]`，不再是同级段落拼接的伪祖先路径；这说明 #165 修复了祖先链，但暴露出独立的 XPath 根上下文错误。
- 对照固定上游 Legado `AnalyzeByXPath.strToJXDocument()` 与 JsoupXpath `JXDocument.create(Document)`：后者将 `Document.children()`（即 html 元素）直接作为 `JXDocument` 的 XPath context。JsoupXpath 自身 `JXDocumentTest.absolutePathTest` 使用 `/body/...`，而不是 `/html/body/...`。因此在本项目 `XPathRuleEvaluator` 的同一上下文下，自动生成路径必须从 html 的直接子节点 `head`/`body` 开始；重复添加 `/html[1]` 会令候选 XPath 不符合执行器上下文。
- 修复 `absoluteXPath()`：继续沿真实 `Element.parent()` 生成祖先链，但跳过 html 根节点，输出 `/body[1]/...` 或 `/head[1]/...`。补充 XPath evaluator 直接回归，锁定 `/body[1]/main[1]/article[1]` 可命中；更新 analyzer 所有候选类型的根路径断言，防止再次把 html 根节点写入表达式。
- #165 的同级段落祖先链修复保留；本编号修复的是其后的根上下文错误，不降级正文唯一命中、目录/身份候选、多页验证、噪声排除或安全 Host 门槛。
- 本次源码/测试变更尚未运行本地 Gradle；按仓库第一层自动 push 规则提交后，将按精确 SHA 跟踪第一层和第五类 WebView E2E。#656 仍记录为失败；第五类 #5 当前 API 28 运行中，不能将其状态提前记为通过。不得取消或重复启动现有 run。
- 不访问停用服务器/小说站点私有 API，不修改原版 APK/DEX/原始数据，不改 workflow 或第二层手动验收。

---

# 第五类专属编号165｜WAP 候选 XPath 祖先链修复（2027-01-02）

- #164 的诊断输出确认 WAP 候选 XPath 不是有效祖先路径：对同一 article 内的多个段落生成了 `/html[1]/body[1]/main[1]/article[1]/h1[1]/p[1]/p[2]/...`，把同级前序段落误当成后续段落的父节点，导致 JsoupXpath `InputMismatchException: .`，并使正文、目录和身份候选链大量失败。
- `absoluteXPath()` 已改为显式沿 `Element.parent()` 指针逐级收集真实祖先，跳过 Jsoup `#root`，反转后构造从 html 到目标节点的路径；同标签兄弟序号仍由真实 parent.children() 计算。现有 `discoversAUniqueHighConfidenceArticleXPath` 等回归将验证输出只包含真实祖先。
- #164 的水印边界回归在 #655 中已不再出现在失败列表，说明跨 section/blockquote/table-cell 的 legacy suffix 误删已由前一编号修复；当前仅剩 WAP XPath 候选发现待本次修复验证。
- 修复尚未执行 CI，不得宣称通过。第五类 #4 正在排队；本次提交将按同一 concurrency group 排队第五类 #5，并触发第一层 #656。
- 不访问停用服务器/小说站点私有 API，不修改原版 APK/DEX/原始数据。

---

# 第五类专属编号164｜XPath 失败诊断与水印块边界修复（2027-01-02）

- 第一层 #654 的 1411 项 integration-contract 测试中，22 项 WAP analyzer 回归仍失败；补充诊断后确认 `XPathRuleEvaluator` 返回 `PARSE: XPath collection evaluation failed ... InputMismatchException: .`。当前错误消息未包含具体 XPath，故为 XPath collection/scalar 失败消息加入最多160字符的受限表达式片段，以定位 JsoupXpath 解析器实际收到的表达式；下一轮按日志中的表达式继续修复，不猜测根因。
- 同轮发现 `watermarkMatchingDoesNotCrossSectionQuoteOrTableCellBoundaries` 失败：legacy suffix 正则在每个 block 独立 text run 内仍会删除以“载载...”开头的合法文本，导致把跨 section/blockquote/table-cell 的碎片误当作独立旧水印。现仅在 legacy suffix 前缀不是“载载...”时匹配；完整水印仍按同一 text run 匹配，且不跨 HTML block。已有用例同时覆盖同段 legacy suffix 清理和跨 block 正文保留。
- 第五类 E2E push.paths 扩展监听 integration-contract 主源码，因为该模块是 WAP 规则运行时依赖；保留第一层触发和第二类手动触发边界。
- 修复尚未提交/运行，不能宣称 22 项回归或水印边界已通过。此前第五类 #3 AndroidTest 全量编译通过，API28 正在执行；本次修复提交后会启动下一轮 API28/API35。
- 不访问停用服务器/小说站点私有 API，不修改原版 APK/DEX/原始数据。

---

# 第五类专属编号163｜AndroidTest 编译错误与 WAP 诊断信息修复（2027-01-02）

- #162 修复后，真实 Android instrumentation 编译继续暴露旧 AndroidTest 源码未随 API 变更同步的问题：CookieStoreBackendIsolationRule 内部类型被 public @Rule 暴露；HTML layout/spanned 测试将 nullable decoration/source-map offset 直接传给非空断言；MathML 测试存在同作用域重复 fractionParsed；图片 HTML fixture 缺少转义引号；ImageProvider 测试漏导入；archive copy 测试仍调用已统一命名的 persistLocalFileCopy 旧函数名。
- 已按现有 API 修复上述测试源码：nullable 值显式 requireNotNull、MathML 局部变量重命名、HTML 字符串闭合、Rule helper 公开、补 ImageProvider import、统一 archive helper 名称。没有屏蔽/排除任何现有 AndroidTest 类。
- 第一层 #653 另报告 integration-contract 1411 tests 中 23 项失败：22 项集中在 BadcatWapRuleCandidateAnalyzer 的 XPath 候选发现，另 1 项为 watermarkMatchingDoesNotCrossSectionQuoteOrTableCellBoundaries。已在首个 WAP 候选回归断言中补充 EngineResult failure message 输出；下一轮先读取根因，再修复生产逻辑和边界断言。
- 当前第五类 #2 的 AndroidTest 编译因上述测试源码错误失败，API28/API35 均跳过；本编号修复尚待下一轮真实编译验证，不得记为通过。
- 不访问停用服务器/小说站点私有 API，不修改原版 APK/DEX/原始数据。

---

# 第五类专属编号162｜真实 Android 编译阻塞修复（2027-01-02）

- #161 自动触发后，首次 GitHub Actions 真实运行 #1（commit a822f8c69dc90e3763f656b0e67b8805d86bb47e）成功完成 runner/JDK/SDK/Gradle 配置，但 `:app:compileDebugAndroidTestKotlin` 在 app 主源码编译阶段失败，API28/API35 均因前置编译失败而跳过。
- 按真实日志修复：`ReaderImagePreview.kt` 中字面 `\\n` 损坏的 import 分隔；`BookLocalUriExtensions.kt` 将中文后缀误并入 Kotlin `$fileDescription` 插值；`PdfFile.kt` 补 `java.io.File` import，并在 `getBookPFD()` 返回 null 时安全返回 null，避免把 nullable descriptor 传入 PdfRenderer；`WebViewActivity.kt` 删除全仓库无其他定义/引用的孤立 `wapCrawlerController` 销毁清理。
- 扩大第五类 E2E 的 push.paths 至 app 主源码、AndroidTest 和 Gradle 构建配置，因为该任务编译整个 app，任何主源码编译错误都会阻断真实 WebView instrumentation；保留与第一层、第二类工作流的独立边界。
- 本编号修复只由日志确认的 Kotlin 编译阻塞；尚未完成重跑，不能宣称编译、API28/API35 instrumentation 或 Canvas E2E 通过。修复提交将自动触发第五类 E2E，并按精确 SHA 追踪。
- 未访问停用服务器/小说站点私有 API，未修改原版 APK/DEX/原始数据。

---

# 第五类专属编号161｜真实 WebView E2E 工作流自动启动闭环（2027-01-02）

- 修复 #160 验收入口仅支持 workflow_dispatch、当前 GitHub 连接没有 dispatch 写入操作导致无法由助手启动的问题。
- 第五类专属工作流新增 push 触发器，仅监听 main 上与 WebView/PPRule 生产实现、#160 instrumentation 测试或该工作流本身直接相关的路径；保留 workflow_dispatch 作为手动入口。修改工作流文件本身即可触发本次首次运行，后续相关源码/测试改动也会自动验收。
- 触发边界已核对：第一层工作流不监听该工作流路径；第二类 reader 与 Room 两条验收仍仅 workflow_dispatch，不会随本次提交启动。另发现通用 android-build.yml 未忽略第五类 workflow 文件，导致同一 push 额外启动 Android debug build（含历史 best-effort 公共书源探测步骤）；已将第五类 workflow 路径加入其 paths-ignore，避免后续重复 fan-out。该已启动的额外 run 不属于第五类验收，且当前连接没有取消 workflow run 的能力；不把它计入第五类验证。
- 本编号只修复第五类验收的启动机制，不扩大测试结论。提交后须按精确 commit SHA 查询 workflow run、跟踪 API 28/API 35 jobs 和报告 artifact；只有真实成功结果才能更新为通过。若失败，按实际日志继续修复。
- 不访问停用服务器，不使用小说站点私有 API，不修改原版 APK/DEX/原始数据。

---

# 第五类专属编号160｜真实 Android WebView → PPRule → Canvas 端到端验收入口（2027-01-02）

- 承接 #159 的真实 DOM 验收缺口。新增 BadcatWapWebViewEndToEndTest Android instrumentation：通过正式 WebViewActivity 加载本地 HTML fixture（loadDataWithBaseURL，不访问外网），等待真实 Android WebView DOM capture，执行详情页解析、书名/作者与目录候选生成、两个不同详情页同 Host 验证和持久化；随后打开两个不同章节 URL，验证正文 XPath 双页持久化、章节正文 session 保存及 BadcatWapReaderActivity Canvas 阅读器启动。测试使用随机隔离 Host，并在 finally 清理生成规则与会话。
- 新增独立第五类手动验收工作流 .github/workflows/05-pprule-webview-e2e.yml，分别在 Android API 28 与 API 35 模拟器执行 instrumentation，并上传 Android test 报告。该工作流只允许 workflow_dispatch，不与第一层 JVM 或第二类两条手动验收工作流混跑。
- 该测试是合成 DOM 的应用内 WebView 链路验收，不代表 #159 的25个公开小说网站已通过；真实站点逐站 fixture、延迟加载/分页/推荐污染等样本仍需在取得真实 DOM 后执行。
- 本次提交只新增测试/独立手动 workflow/状态记录；未修改生产 PPRule 算法。当前 GitHub 工具没有 workflow_dispatch 写入操作，故本次不能启动该手动工作流；远程 Ubuntu 设备仍离线。instrumentation、Gradle、API28/35 尚未运行，状态 NOT RUN；不得记为通过。
- 未访问停用服务器、未调用小说站点私有 API、未修改原版 APK/DEX/原始数据或第二类工作流。

# 第五类专属编号159｜25个中文小说网站公开页面结构预检（2027-01-02）

- 本轮按“20个主要中文小说站 + 5个小型/独立中文小说站”执行人工抽样；只手动打开所选站点首页、作品页、目录和少量章节，不做自动发现、BFS、批量外链遍历或站点爬虫。历史5个英文/葡语样本不再计入中文样本。
- 20个主要样本：起点中文网（qidian.com）、晋江文学城（jjwxc.net）、纵横中文网（zongheng.com）、番茄小说（fanqienovel.com）、七猫中文网（qimao.com）、17K（17k.com）、飞卢（faloo.com）、菠萝包/轻小说（sfacg.com）、刺猬猫（ciweimao.com）、长佩（changpei.com）、书旗（shuqi.com）、起点女生/红袖（qdmm.com）、潇湘书院（xxsy.net）、逐浪（zhulang.com）、来看中文网（laikan.com）、毛豆文学（maodouwenxue.com）、笔趣阁456中文入口（biquge456.com/zh）、小说畅想/小众站（xccwx.com）、GoodMood（goodmood.asia/novels）、听雨中文网（tingyuzw.com）。
- 5个小型/独立中文样本：溪马书屋（xiaoxima.com）、吾爱字书（51zishu.com）、知途小说网（knowpaths.com）、浮光书廊（024novel.com）、有毒小说（youdu.shaoniandream.com）。其中有毒小说书库搜索结果可读，但本轮打开其具体作品页时网页工具无法访问；不计正文样本。
- 首页公开文本预检：20个主要站中13个返回可读文本/结构，7个未得到可读首页文本（其中3个返回空文本，4个网页工具访问失败）；5个小站中4个首页/目录可读，有毒小说的具体作品页不可访问。此项只表示网页文本层可读取，不等于应用 WebView 访问成功。
- 主要站章节结构样本：逐浪《天梯》两章页面均显示章节标题、作品/作者元数据、正文和末尾导航/推荐；毛豆文学《凶宅验收员》第一、二章分别有独立 reader URL、章节列表、正文与站点页脚；听雨中文网同一作品第4、5章页面具有上一章/目录/下一章、正文转码声明和推荐区。三站都观察到不同章节 URL 上的连续正文结构。
- 小站章节结构样本：知途《北海雪妖之长生药》作品页列出10章，章节页包含站点阅读头、章节目录、听书控件、正文、支持作者/评论区；抽查第4、6章为不同章节 URL。浮光书廊《无籍》系列页列出100章，/ch01/ 与 /ch02/ 为独立章节页面，正文有章节摘要、插图、分节内容和阅读导航。溪马书屋样本显示同一篇“作品相关”文章分为1/3、2/3页面，属于单篇分页，不能当作两个独立章节；吾爱字书的作品目录可读，但“开始阅读”落到作者感谢/作品相关页，最新章节链接本轮不可访问，不能计为正文通过。
- 其他风险观察：七猫当前抽样的末章文本视图显示“已读完最后一章”后接入另一作品推荐正文，网页文本抽取可能混入推荐内容，不能将该页判为正文通过；SFACG作品页可读，但实际章节链接网页工具不可访问。笔趣阁456根域名跳转到英文页，改用明确中文入口 /zh 才能看到中文书库。
- 静态生产链复核：当前 Web/WAP 路径仍以用户打开页面后的当前 WebView DOM 为输入，生成候选后必须经过同 Host 的双页验证，正文在当前页再次校验后才交给 Canvas；本轮外部网页文本视图不等同于 WebView 原始 DOM，因此没有执行或宣称 BadcatWapRuleCandidateAnalyzer 在这些站点上通过。
- 验证结论：本轮完成25站首页/页面结构公开预检，并取得5个站点的两章结构观察样本；真实 App 自动识别正文、自动生成/持久化 PPRule、阅读时净化生效、净化后 Canvas 正文一致性：均未验证，站点通过数为0（App级）。网页工具访问成功、搜索摘要、正文文本可见都不计 App 通过。
- 未运行 Kotlin/JUnit、Gradle、Android instrumentation/API28/API35、真实 Android WebView、CI 或 APK；未访问停用服务器，未调用小说站点私有 API，未修改生产代码、原版 APK/DEX、原始数据或 workflow。未触发 CI。
- 下一步：必须在应用 WebView 的实际 DOM 上逐站执行“打开作品页→识别书名/作者/目录→打开两个不同章节→候选 XPath 双页验证→生成并持久化 Host PPRule→阅读时当前页二次校验→Canvas 正文检查”；对分页文章、作者注记、推荐混入、VIP/登录墙、JS 延迟正文分别记录拒绝或失败原因。此轮无法替代 Android WebView 端到端验收。

## 第五类专属编号158｜本地书籍失效恢复与错误呈现（进行中，2027-01-02）

- 继续审查归档恢复链：固定上游 `ArchiveUtils.deCompress` 默认将解压目录按 archive filename 放入共享 `ArchiveTemp`；`LibArchiveUtils.unArchive` 对已存在目标文件复用路径写入，不能把共享目录视为每次恢复的干净输出。不同归档同名或并发恢复时可能互相覆盖/读取残留内容。修复仅作用于本地书籍恢复入口：每次调用创建 UUID 隔离 staging，显式传入 `ArchiveUtils.deCompress`，无论成功/异常都在 `finally` 删除；不修改固定上游通用 ArchiveUtils 行为。
- 新增 JVM 回归覆盖相同归档文件名的嵌套并发恢复目录隔离与成功/失败清理，并新增生产链源码契约；测试源码 NOT RUN。

- 本轮基于 main `50b401ae668340c62895c4e9b0efb4b0eb4c43c5` 继续审查 SAF 授权生命周期：原导入/重新选择在校验和解析前调用 `takePersistableUriPermission`，若文件名/目录/Provider/DAO 校验失败，新授权没有释放；ZIP/RAR/7Z 原始归档已复制到应用私有目录，后续恢复只使用私有副本，却仍永久保留原始 SAF 授权。
- 新增 `LocalBookReadGrantLease`：先识别 URI 是否已有持久读取授权；失败时只释放本次新取得的 READ grant，原有授权不受影响；成功写入书籍记录及 URI 映射后保留授权。归档源授权在原始归档 AtomicFile 私有副本发布完成后立即释放，因为书籍记录只引用私有副本。
- 新增 JVM 回归覆盖新授权失败释放、既有授权不释放、成功提交后保留；测试源码已添加，NOT RUN。未运行 Kotlin/JUnit、Gradle、Android instrumentation/API28/API35 或真实 SAF Provider 验收。

- 复核重复导入同一 ZIP/RAR/7Z 时的持久书籍文件发布：原流程对 `persistentRoot/<entry.name>` 使用 `File.copyTo(overwrite = true)`，而相同归档 URI 会复用同一私有目录，旧 Book 记录也可能继续引用该路径；进程在覆盖复制中断时会留下截断文件。现将归档本体与每个解压书籍文件统一通过 `AtomicFile` 发布，失败时保留旧完整文件；增加 Android instrumentation 回归覆盖中断替换和成功替换。测试源码已添加，NOT RUN。

- 基于 main `b3d41be7287a852ad98ddebe98fe6ec4d0c86a0e`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。承接 #157 的本地 URI 唯一性保护。
- 已确认的生产缺口：TXT/UMD 通过 `LocalBook.getBookInputStream()` 恢复失效源文件；EPUB/MOBI 通过 `BookHelp.getBookPFD()`，PDF 自己打开 descriptor，绕过同一恢复策略。另 `LocalBook.getContent()` 把读取异常返回为普通字符串，EPUB `BookHelp.readContent()` 会将非空字符串写入正文缓存；取消异常也会被宽泛 catch 转换。压缩包恢复使用 `firstOrNull()`，多个候选时可能静默选错。
- 本次已落源码改动：抽出 stream/PFD 共用的缺失文件恢复判定；`BookHelp.getBookPFD()` 委托 `LocalBook.getBookPFD()`，因此 EPUB/MOBI 与 PDF 共用同一恢复入口；失效 runtime URI 被清除后重新执行配置目录唯一定位，再尝试压缩包恢复；压缩包定位唯一 basename 匹配，包内成员精确 basename 并拒绝多个候选。读取异常记录后抛出（`CancellationException` 原样传播），不再作为正文返回。继续审查发现 `Book.getLocalUri()` 的快速探测把所有异常都 `.getOrNull()` 吞掉，SAF 权限撤销或 Provider 临时故障也会触发 basename 回退，可能把不同文件误认成原书；现改为仅对明确的缺失文件错误回退，权限/取消/其他 Provider 错误原样传播；未定位到文件时不缓存旧 URI，使后续调用可重新发现迟到/移动文件。`Uri.inputStream` / `toReadPfd` 的 null provider 返回显式转为 `FileNotFoundException`。新增 PFD 重新定位、重复压缩包、EPUB 失败不缓存、权限/取消分类和迟到文件重新发现 Android instrumentation 回归源码。
- 本轮新增：`LocalBookShelfActivity` 提供 SAF 多文件导入和本地书架；导入时保留 content URI 为 `bookUrl`，持久化读取授权，调用现有 `LocalBook.upBookInfo/getChapterList` 并写入现有 `bookDao/bookChapterDao`；`MyActivity` 增加本地书籍入口，`SourceBookActivity` 增加 localTag 目录读取分支。支持 TXT/EPUB/PDF/MOBI/AZW/AZW3/UMD；另接入 ZIP/RAR/7Z 导入：先按上游 bookFileRegex 过滤，拒绝压缩包内重复 basename，将归档和解压文件复制到应用私有持久目录，Book.origin 标记 localTag::archiveName、type 保留 archive 位，并按 bookUrl 持久化归档 URI。压缩包恢复在未配置书籍目录时回写应用私有 local_books 目录，恢复后的文件 URI 也持久化。源码未编译/运行，不能视为导入功能已通过。
- 本轮追加：`SourceChapterActivity` 的本地入口优先读取已持久化目录（缺失时重新解析并保存），本地章节通过 `BookHelp.getContent` 和 Legado `ContentProcessor` 处理后进入既有 Canvas/分页/朗读/进度路径；本地书籍跳过在线 ReadingEngine 与批量预取。替换导入同一 `bookUrl` 前先清理旧格式解析器/描述符缓存。
- 本轮追加：`BookLocalUriExtensions` 增加 SHA-256(bookUrl) 键控的 SharedPreferences 持久 URI 映射，`Book.getLocalUri()` 在原始 bookUrl 之前优先验证映射；映射明确缺失才清除，SAF 权限撤销/Provider 错误不误判。书架增加“重新选择文件”，要求原文件名和扩展名一致；清理旧解析器/描述符后重新解析，章节 URL、标题、序号、卷标及字节范围全部一致才保存映射，否则拒绝绑定。新增跨运行时缓存清空后的持久映射 instrumentation 回归源码，NOT RUN。
- 历史中间修复记录（现由 `commitLocalBookImport` 统一事务覆盖）：曾将 reselect 顺序调整为 DAO 成功后再持久化 URI，以避免 DAO 异常时先切换映射；当前重选同时提交 Book/BookChapter 与 URI 映射，并在映射失败时回滚目录/恢复旧映射。
- 历史中间修复记录（现由 `commitLocalBookImport` 统一事务覆盖）：普通重复导入曾在 Book/BookChapter DAO 写入成功后更新持久 URI，避免重启后仍回到旧 reselect 映射；当前导入同时协调 Book/TOC、本地 URI 与 archive URI 映射。
- 本地章节目录/正文消费与 Canvas 接线归第二类 #1914：通过 `BookHelp.getContent` + Legado `ContentProcessor` 进入现有 Canvas 阅读/分页/进度/朗读路径。本地图片锚点、资源 URL、预览/刷新/保存与 PDF 原生 Bitmap resolver 归承接任务 #1916；第五类 #158 仅拥有本地导入、SAF 授权、文件 URI/归档恢复和 reselect 身份保护。
- 本轮追加：ZIP/RAR/7Z 原始归档先复制到 `filesDir/local_book_archive_staging/<archive-uri-sha256>/` 的 app-private AtomicFile 临时副本，再从该副本解压到 cache staging；对所有已存在书籍逐项预解析并校验目录身份后，才把原始归档原子发布到 `filesDir/local_book_archives/<archive-uri-sha256>/` 的持久恢复目录，之后逐条原子发布解压书籍并提交 Book/TOC/URI。SAF grant 在最终持久 archive 副本成功后释放；恢复不依赖原始 Provider。预检失败不覆盖旧归档备份。新增中断替换与顺序源码契约，NOT RUN。
- #158 本地导入新增全局 name+author 唯一身份冲突保护：不同 bookUrl 的同名同作者记录在 Room 事务内拒绝覆盖，防止 Legado DAO 的 REPLACE 级联删除原书目录/进度；新增 Android instrumentation 与源码契约，NOT RUN。
- #158 重复导入/归档重导入增加目录身份保护：目录完全一致时复用原 BookChapter 行内容（含已存 wordCount/扩展字段），不以解析器默认值覆盖原章节元数据；只有旧目录为空才写入新解析目录。新增源码契约，NOT RUN。

- #158 归档重导入预检和 SAF 重新选择在解析候选文件前，先清除 LocalBook 格式解析器、BookHelp 内容/图片缓存与 ContentProcessor 同标题缓存，确保目录比对确实读取新候选 URI，而非复用旧格式/内容缓存；解析后再次清理预检缓存。新增源码契约，NOT RUN。
- #158 归档导入在成功、失败或中断的 finally 路径清理 app-private archive staging 与 cache 解压临时目录，不留下每次导入的完整副本；持久恢复 archive 与已导入书籍文件不受清理影响。新增源码契约，NOT RUN。
- #158 压缩包多书导入改为逐条处理：单个条目失败不会吞掉前面已成功导入的数量或阻止后续独立条目；结果返回成功数与逐项失败原因，界面显示真实部分成功。线程中断、InterruptedIOException、Provider OperationCanceledException 与 CancellationException 立即传播，不伪装成单条文件失败。新增源码契约，NOT RUN。
- #158 同一 bookUrl 已有 TOC 时，重复导入/归档重导入必须保持章节数量、bookUrl、index、url、title、volume flag、start/end 全部一致；归档重导入先从临时解压文件预解析目录，验证通过后才 AtomicFile 替换原持久文件，避免先覆盖正在被旧 Book 引用的文件。目录完全一致时复用原 BookChapter 行内容，保留 wordCount/扩展字段；新增目录比较 instrumentation 与源码契约，NOT RUN。
- #158 SAF 重新选择文件也改用统一 `commitLocalBookImport`：Book/BookChapter 与新 URI 映射同一 Room 事务失败边界；映射写入失败回滚目录并恢复旧 URI，授权仅在事务成功后 retain。补齐失效目录时进度索引/标题/位置同步重置，正常同目录替换保持进度。新增源码契约，NOT RUN。
- 本轮补齐压缩包导入事务边界：`importOne` 在解析前确定 archive origin/type，并将 Book/BookChapter 放入 Room 事务，并在事务回调内提交持久本地文件 URI 与 archive URI 映射；任一 URI 映射失败会回滚 Room 行并恢复两份旧映射，避免先提交普通本地书籍、再单独升级 archive 元数据造成部分导入。新增新书/既有书籍 instrumentation 与源码契约，NOT RUN。Room 与 SharedPreferences 跨介质进程崩溃原子性仍不保证。
- 尚未闭环：EPUB/MOBI 图片/字体/特殊资源在 Canvas 中的完整呈现、UMD 正文内嵌图片（当前格式 API 不提供）、文件权限丢失和替换的设备级 SAF 验收及所有格式端到端测试仍未完成。PDF 页码 Bitmap 已接入原生 resolver，但真实 PDF/Canvas 设备验收仍未运行。不得将本编号标记完成。
- 验证：新增 instrumentation 源码未运行；Kotlin 编译、Gradle/JUnit、Android instrumentation/API28/API35、真实 SAF provider 均 NOT RUN。未访问服务器/外部网站，未触发 CI、未修改 workflow、未构建 APK，未修改原版 APK/DEX/原始数据。
- 下一步：补齐 EPUB 外链 CSS 与 `@font-face` 本地资源解析；核实是否有可用 UMD 正文图片资源 API（没有则保持明确不支持）；随后运行 TXT/EPUB/PDF/MOBI/AZW/UMD/压缩包的 Canvas、进度/书签与 SAF 失效/重新选择端到端验收。

- EPUB 图片资源 URI 解码修复：章节 HTML 相对资源解析与 getImage(href) 统一使用保留字面加号的 percent-decoder；+ 不再被表单 URL 解码规则误转为空格，%2B 仍还原为加号、%20 仍还原为空格。新增 JVM 单元回归源码，NOT RUN。
- 格式资源边界核实：MOBI KF6/KF8 均通过 getResourceByHref(href) 读取资源，仍需真实 MOBI/Canvas 端到端验收；UMD UmdFile.getImage() 明确返回 null，UMD 模型当前只公开 coverData，没有章节图片资源访问 API，因此 UMD 正文内嵌图片不支持，不能以 ImageProvider 分派存在推断其已支持。后续若扩展 UMD 图片，需先取得格式/库级资源结构证据。
- 本地文件恢复错误现可从阅读器直接恢复：本地目录加载或章节正文读取失败时显示一次性确认对话框，提供“重新选择文件”入口；跳转到本地书架后自动为原 `bookUrl` 打开 SAF 选择器，仍沿用原文件名/目录身份校验和持久 URI 映射流程。新增阅读器失败提示、书架自动启动选择器的源码契约，NOT RUN。此入口不把权限错误、解析错误直接判定为文件丢失，只允许用户主动尝试重新定位。
- 本轮修复导入提交半完成：`commitLocalBookImport` 将 Book/BookChapter DAO 操作与持久 URI 映射写入置于同一个 Room 外层事务中；映射提交失败会回滚新书/目录或既有书籍/目录，并恢复原持久 URI 映射，只有事务成功返回后才保留本轮 SAF grant。新增 Android instrumentation 覆盖新书残留回滚、既有书籍目录/URI 恢复，以及源码契约；均 NOT RUN。Room 与 SharedPreferences 仍是不同持久化介质，不能据此宣称跨进程崩溃时具备真正的分布式原子性。
- 本轮未运行 Kotlin/JUnit、Gradle、Android instrumentation、API28/API35 或真实 SAF Provider；未触发 CI、未修改 workflow、未构建 APK、未访问停用服务器或外部小说网站。

---
## 第五类专属编号157｜本地书籍 URI 回退查找的同名文件歧义保护（2027-01-02）

- 基于 main `12238b922603c04e4eadbb6dd3c47e21ee5f215a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 证据：`Book.getLocalUri()` 先验证持久 `bookUrl` URI/path；失效后依次在 `defaultBookTreeUri`、`importBookPath` 调用 `FileDoc.find(originName, depth=5, maxFinds=100)`。固定上游 `FileDoc.find` 在当前目录先比较 basename，随后深度优先递归并立即返回第一个匹配项；`Book.bookUrl` 才是书籍持久主键，`originName` 不是唯一键。多个子目录存在同名文件时，回退可能把书籍 A 静默解析为书籍 B，随后正文/EPUB/PDF 等读取链均会使用错误文件。
- 修复：新增本地 URI 专用有界唯一匹配搜索，只匹配文件项，保留上游深度5与100个目录访问预算；收集到两个 basename 匹配即明确拒绝。若预算耗尽但尚未证明唯一，也 fail-closed，避免把部分扫描误当作唯一性证明。若唯一匹配则缓存运行时 URI；若无匹配则保留原有 default-root 优先、import-root 后备和最终原始 URI 行为。默认目录与导入目录的先后优先级不变；不把两根目录中的副本合并比较，以免改变上游 root 优先语义。
- 回归源码：在 `BookLocalUriInstrumentedTest` 增加默认目录重复 basename 拒绝、导入目录重复 basename 拒绝、默认目录唯一命中仍优先于导入目录多个副本三个用例。测试未运行；Kotlin/JUnit、Gradle、Android instrumentation/API28/API35、真实 SAF provider 同名双文件均 NOT RUN。
- 边界：直接有效的持久 URI 仍优先返回，不触发回退扫描；不改变 `bookUrl`、Room schema、`originName`、章节/书签关联或固定上游 `FileDoc.find` 的其他调用（例如 archive lookup）。本轮仅保护 `Book.getLocalUri()` 本地书籍恢复链。若同名歧义发生，提示用户重新选择文件，不猜测文件大小/修改时间或书名作者来做不可靠匹配。
- 未访问服务器/外部小说网站，未触发 CI、未修改 workflow、未构建 APK，未修改原版 APK/DEX/原始数据或项目总完成清单。下一编号158：审查本地文件恢复失败/歧义异常在 TXT、EPUB、PDF、MOBI 与压缩书籍各入口的呈现和错误恢复路径，确保用户能重新定位文件且不会静默回退到错误内容。

---
## 第五类专属编号156｜EPUB 同名文件缓存身份冲突与旧缓存兼容边界（2027-01-02）

- 基于 main `ad40672b23b4fd8d976945cc75ae43616e3f3cfe`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 证据：`BookHelp.getEpubFile` 原以 `File(cacheDir, book.originName)` 为缓存键。`Book.bookUrl` 是本地书籍主键/持久身份；`originName` 是文件名/回退定位字段，不是唯一键。Room `books` 表仅有 `bookUrl` 主键和 `(name, author)` 唯一索引，没有 `originName` 唯一约束。测试夹具已明确使用 `Uri.fromFile(file).toString()` 作为 `bookUrl`、`file.name` 作为 `originName`；因此不同目录或 SAF provider 中 basename 相同、书名/作者不同的两本 EPUB 可以具有不同 `bookUrl`、相同 `originName`，缓存键会发生真实身份别名。`getLocalUri()` 的回退定位也按 `originName` 搜索目录树，属于单独的源文件恢复歧义，本条只修 EPUB 缓存键，不改变其既有上游定位策略。
- 修复：新增 `EpubArchiveCache.cacheFileName(bookUrl)`，用 SHA-256 持久书籍身份生成确定性 `.epub` 缓存名；`getEpubFile` 和 `clearInvalidEpubCache` 的保留集合统一使用此键。不同 URI 即使 basename 相同也不再互相覆盖/读取；同一本书的 URI 运行时恢复不改变 `bookUrl`，因此缓存身份稳定。
- 兼容性决策：不把旧 `<originName>` 缓存猜测迁移到新身份键。旧缓存无法证明属于哪一本同名 EPUB，迁移会把可能错误的 ZIP 固化到某本书名下；旧键由启动清理视为无效缓存删除，新缓存由当前 `getLocalUri()` 成功解析的源文件重新物化。EPUB 归档缓存属于可重建缓存，不改 Room schema、书籍主键、原始 SAF 授权或原版数据。
- 回归源码：新增 Android instrumentation 覆盖相同 basename、不同 content URI 产生不同稳定缓存键；此前 #155 的原子写入、清理和锁互斥回归保留。测试未执行；Kotlin/JUnit、Gradle、Android instrumentation/API28/API35、真实 SAF 双文件同名端到端均 NOT RUN。
- 未访问服务器/外部小说网站，未触发 CI、未修改 workflow、未构建 APK，未修改原版 APK/DEX/原始数据或项目总完成清单。下一编号157：单独审查 `getLocalUri()` 在多个配置目录中按 `originName` 回退查找时的同名歧义；不得把该问题与 EPUB 缓存键修复混为一谈。

---
## 第五类专属编号155｜EPUB 归档物化缓存原子发布与失效清理生命周期（2027-01-02）

- 基于 main `edd7e343f3b1c1dd4c7d66ab51eaba2c86f255ab`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缓存边界：`BookHelp.getEpubFile` 仅在 content-URI 路径将源归档物化到 `downloadDir/epub/<originName>`；普通文件 URI 直接打开原路径。该目录与 `book_cache` 是同级独立缓存，不纳入 #150–#154 的正文/图片 fence。
- 缺陷与修复：旧实现以 `FileOutputStream(file)` 直接覆盖目标，输入流复制失败可留下半成品；并发读取可能在写入中打开残缺 ZIP；清理也没有与物化写入共享的生命周期锁。新增 `EpubArchiveCache` 进程级 owner 锁，`getEpubFile` 在同一锁内完成 freshness 判断、必要的 `AtomicFile` 替换和 `ZipFile` 打开；失败调用 `failWrite` 回滚旧归档。失效清理使用同一锁，不能在归档写入/打开临界区中删除目标。
- 清理入口：当前 fork 原先没有上游 `BookHelp.clearInvalidCache` 等效入口。新增仅针对 EPUB 归档的 `clearInvalidEpubCache`，以当前 `bookDao.all()` 中仍存在的 EPUB `originName` 为保留集合，删除 `downloadDir/epub` 中不再被书架引用的条目；在 `BadcatApplication` 完成运行时 bootstrap 后启动清理。上游同一固定 SHA 的 `BookHelp.clearInvalidCache` 同样按书架 EPUB `originName` 清理 `epub`，并由上游 App 初始化及 MainActivity 销毁生命周期调用；本轮不移植其漫画、book_cache、临时压缩包或分享 JSON 清理，避免扩大范围。
- 回归源码：新增 Android instrumentation，覆盖 AtomicFile 替换中途失败后旧完整归档仍可读、清理保留有效文件并删除孤儿、发布/清理共用互斥 owner 锁。测试源码未执行；Kotlin/JUnit、Gradle、Android instrumentation/API28/API35、真实 EPUB SAF 端到端均 NOT RUN。
- 边界：保留固定上游以 `originName` 作为缓存文件名及 `document.lastModified() > book.latestChapterTime` 的 freshness 语义；本编号不改变书籍身份、源文件重定位、EPUB 解析或 #154 的 book_cache fence。相同 `originName` 的不同 content URI 仍沿用上游文件名身份契约，需独立数据证据才调整。
- 未访问服务器/外部小说网站，未触发 CI、未修改 workflow、未构建 APK，未修改原版 APK/DEX/原始数据或项目总完成清单。下一编号156：审查同名 EPUB 的缓存身份冲突是否在现有书籍导入/迁移模型中可复现，再决定是否需要兼容性迁移。

---
## 第五类专属编号154｜book_cache 非正文/图片辅助文件与清理/迁移 fence 覆盖审查（2027-01-02）

- 基于 main `82de8139fcbfede8d8da4a8437a09683d039d649`（包含 #153 marker fence 修复）。按 per-book cache root 的实际生产读写路径逐项盘点：章节正文由私有 `writeText` 写入，调用均处于 `ContentSaveFence` 保护范围内并通过 `AtomicFile` 发布；`images/` 的本地归档与网络图片由 `cacheLocalImage/saveImage` 经按绝对路径锁、`ImageCacheFence` snapshot 复核和 `AtomicFile` 发布；`.nr` marker 的文件操作、目录扫描及 ContentProcessor 快照已由 #153 统一到 `contentSaveFence → BookHelp owner monitor`。
- 辅助文件边界：`.reversed` 只在正文替换/删除时被删除，当前生产源码未找到创建或写入它的路径；`BookCacheDirectoryMerger` 递归处理目录内所有文件/子目录，不按后缀过滤，保留既有目标优先、类型冲突 fail-closed 和临时文件发布策略。检索 `book_cache`、`bookFolder`、`BookHelp.getImage`、`getFolderName()`、`.reversed` 和 marker 调用点后，未发现正文/图片/marker 之外的其他 per-book 辅助文件生产写入者。
- 不发现本编号范围内需要修复的生产缺陷，因此不做无意义重构、不新增测试。注意 `BookHelp.getEpubFile` 将 content-URI EPUB 归档物化到同级 `downloadDir/epub`，不在 `book_cache` 内，也不由本轮 per-book 清理/迁移 fence 管理；固定上游另有 `clearInvalidCache` 清理 `epub` 与无效书籍缓存，当前 fork 未检索到对应 `clearInvalidCache` 入口。此为独立缓存生命周期，下一编号155单独审查，不混入本编号结论。
- 本轮仅源码/上游静态审查与文档登记；Kotlin/JUnit、Gradle、Android instrumentation/API28/API35、真实 WebView/Canvas 均 NOT RUN。未触发 CI、未修改 workflow、未访问停用服务器/外部小说网站、未修改原版 APK/DEX/原始数据或项目总完成清单。下一编号155：审查 `downloadDir/epub` 归档物化缓存的并发原子发布、失效/清理入口及固定上游 `clearInvalidCache` 生命周期契约。

---

## 第五类专属编号153｜章节标题标记与正文缓存清理/迁移的锁顺序统一（2027-01-01）

- 基于 main `b387e7f60cb415fe146fe5ba2b383f5dd8da2c1c`（#152）。继续审查 `ContentSaveFence` 与 BookHelp owner monitor 的跨资源锁顺序，发现章节重复标题 `.nr` marker 是同一 book_cache 目录中的独立写入路径：`setRemoveSameTitle` 直接 mkdir/create/delete，`removeSameTitle` 与 `getChapterFiles` 直接读取，均绕过 clear/migration 正在使用的 `contentSaveFence → BookHelp monitor` 顺序。
- 风险：marker 写入可能在整书/全局 clear 或目录迁移后迟到重建旧目录；并发目录扫描可能把迁移前快照重新写入 ContentProcessor；clear 删除 marker 文件后，既有 `removeSameTitleCache` 仍保留旧 HashSet 项，继续影响正文去重。
- 修复：marker 读/写/删除及章节文件列表统一走 `contentSaveFence.exclusive` 后进入 BookHelp owner monitor；marker 文件成功变更后同步更新已存在的 processor。ContentProcessor 改用并发 key set，并在实例发布后、通过同一锁顺序加载 marker 快照；避免构造期快照与并发 mutation 乱序。单书/global clear 更新内存 marker cache；迁移在成功或部分失败的 finally 中按源/目标实际文件刷新两侧 processor；同一 processor key 的旧/新书缓存使用两侧 marker union。
- 新增 Android instrumentation 源码覆盖 marker 随目录迁移、单书清理及全局清理同步；新增 JVM 源码契约锁定 marker mutation、clear、migration 的锁顺序与快照刷新。测试未运行；Kotlin/JUnit、Gradle、Android instrumentation/API28/API35、真实 WebView/Canvas 均 NOT RUN。
- 未触发 CI、未修改 workflow、未访问服务器/外部小说网站、未修改原版 APK/DEX/原始数据或项目总完成清单。下一编号154：继续审查 book_cache 目录内其他非正文/图片辅助文件写入与清理/迁移 fence 的覆盖情况。

---

## 第五类专属编号152｜缓存迁移与图片解码的同步及发布可见性审查（2027-01-01）

- 基于 main `29595ab6acb1bd3fb2911a2b5c508b758099e8f0`（#151）。沿 `BookHelp.updateCacheFolder`、`BookHelp.cacheLocalImage`、网络 `saveImage`、`BookCacheDirectoryMerger` 与 `ImageProvider.getImage` 核对锁顺序、generation 捕获/复核和最终文件可见性。
- 迁移持有 `contentSaveFence.exclusive` 与 BookHelp owner monitor，先推进源/目标 folder generation，再执行递归 merge；本地归档和网络图片均按最终绝对路径持有共享 image lock，并在 owner monitor 内复核 snapshot 后原子发布。ImageProvider 读取 bitmap identity 时也经过 BookHelp monitor。
- 迁移前已开始的 bitmap decode 可能完成当前调用，但其 key 固定为旧 generation；迁移后下一次读取将采用新 identity，旧 bitmap 不会被后续请求命中。目录 merge 的 copy fallback 在同目录临时文件完成后才 rename 到最终路径，目标文件不会暴露半成品。未发现需要修改的生产同步缺陷。
- 新增 JVM 回归锁定 fallback copy 期间最终 target 不可见、复制完成并 rename 后才出现完整文件。Kotlin/JUnit、Gradle、Android instrumentation/API28/API35、真实 WebView/Canvas 均 NOT RUN。
- 未触发 CI、未修改 workflow、未访问服务器/外部小说网站、未修改原版 APK/DEX/原始数据或项目总完成清单。下一编号153：继续检查缓存清理/迁移与章节内容 cache fence 的跨资源锁顺序；若无可复现缺陷则仅记录审查边界，不做无意义重构。

---

## 第五类专属编号151｜缓存目录合并的部分失败恢复与类型冲突边界（2027-01-01）

- 基于 main `ba78124e058431f4c65f903691321ad2f67c1a0d`（#150）。继续核对 `BookCacheDirectoryMerger` 的递归目录合并：子项逐个提交，任一子项失败会停止遍历并保留源目录及尚未处理的条目；已完成条目在目标侧完整存在，可在重试时按目标优先跳过。
- 复核文件/目录类型冲突：源文件对目标目录、源目录对目标文件均抛 IOException，不会将其中一侧覆盖或删除；这是有意 fail-closed 边界，不尝试自动改名或猜测合并策略。
- 将递归子项处理顺序固定为文件名排序，避免文件系统 listFiles 顺序变化使部分失败后的执行顺序不可预测。
- 新增 JVM 回归覆盖首项完成、次项复制失败、源数据保留与重试完成，以及双向文件/目录类型冲突时两侧数据均保留。Kotlin/JUnit、Gradle、Android instrumentation/API28/API35、真实 WebView/Canvas 均 NOT RUN。
- 未触发 CI、未修改 workflow、未访问服务器/外部小说网站、未修改原版 APK/DEX/原始数据或项目总完成清单。下一编号152：继续审查缓存迁移期间图片读取与文件合并的同步边界，避免把未完成的目标文件暴露给解码消费者。

---

## 第五类专属编号150｜缓存目录递归合并的中断复制安全与重试（2027-01-01）

- 基于 main `9da7a80f236c3691647e5d8268932a9074bddb3c`（#149）。继续审查 #148 的 `BookCacheDirectoryMerger` 文件系统回退路径，尤其是同卷 rename 不可用时的复制发布与失败恢复。
- 缺陷：文件 merge 在目标不存在时先尝试 `renameTo`；失败后原先直接 `source.copyTo(target)`。复制中途异常会留下部分目标文件，同时完整源文件仍在；下一次重试看到目标已存在，会按“目标文件优先”跳过复制并删除源文件，最终保留损坏的部分目标。
- 修复：复制回退先写入目标同目录的唯一临时文件，复制完整后再 rename 到最终目标；异常或发布失败时 finally 清理临时文件，源文件仅在最终目标已完整存在/成功发布后才删除。递归子目录传递同一 rename/copy 策略；已有目标文件优先和类型冲突 fail-closed 语义不变。
- 新增 JVM 回归：注入 rename 失败和半途 copy 异常，验证完整源文件保留、最终目标不存在、临时文件清理；随后使用真实 fallback 重试，验证目标内容完整且源文件才被移除。
- 本轮只做源码静态审查与回归源码更新；Kotlin/JUnit、Gradle、Android instrumentation/API28/API35、真实 WebView/Canvas 均 NOT RUN。未触发 CI、未修改 workflow、未访问服务器/外部小说网站、未修改原版 APK/DEX/原始数据或项目总完成清单。下一编号151：继续审查文件/目录类型冲突与部分递归合并后的可恢复性，不扩大到自动清理未知缓存文件。

---

## 第五类专属编号149｜本地归档图片写入与清理/迁移 generation 并发隔离（2027-01-01）

- 沿 `ImageProvider.cacheImage` 追踪 EPUB/PDF/MOBI 图片路径：这三类本地资源此前由 `FileUtils.createFileIfNotExist + FileOutputStream` 直接写入缓存目录，绕过 BookHelp 的 AtomicFile、BookHelp owner monitor 和 ImageCacheFence。若提取 InputStream 期间发生整书清理或缓存目录迁移，迟到写入可能在删除/移动后重新创建旧目录；若目标目录正执行递归合并，也可能与目标文件冲突或暴露半写入文件。
- 修复：本地归档图片统一进入 `BookHelp.cacheLocalImage`，与网络图片共享按最终绝对缓存路径注册的引用计数锁；在锁内捕获 folder/image generation，允许本地 EPUB/PDF/MOBI producer 读取资源时挂起，最终发布前在 BookHelp owner monitor 内复核 generation 和目标文件状态，并通过 AtomicFile 完整发布。清理或迁移发生在提取期间时，旧 snapshot 失效，迟到输入流被丢弃。
- `ImageProvider.replaceResources` 当前仅有定义、无生产调用点；真实本地归档资源落盘绕过 fence 的路径已收敛。网络图片仍使用既有 AnalyzeUrl 与相同锁/generation 机制；Web/WAP 与 Legado JS/raw-response 两条净化链不变。
- 新增 Android instrumentation 回归源码：模拟归档资源提取挂起期间执行整书缓存清理，恢复提取后确认旧资源不会重新落盘。另沿用 #147/#148 的 generation、目录合并和 PNG 像素回归源码。测试源码未执行；Kotlin/JUnit、Gradle、Android instrumentation/API28/API35、真实 WebView/Canvas 均 NOT RUN。
- 未触发 CI、未修改 workflow、未访问服务器/外部小说网站、未修改原版 APK/DEX/原始数据或项目总完成清单。

---

# 第五类专属编号148｜书籍缓存目录递归迁移与目标位图代际失效（2027-01-01）

- 基于 main `18ffef8e0391793fa141beb8d66c403141f6ad52`（#147）。主归属第五类图片缓存资源；BookHelp 目录/正文文件 owner 属第三类，ImageProvider bitmap LRU 消费属第二类，只记录跨类别依赖。
- 缺陷证据：`BookHelp.updateCacheFolder` 在目标书籍目录已存在时只遍历旧目录的顶层条目；旧、新目录同时含 `images/` 时，`renameTo` 因目标目录存在而失败，返回值被忽略，随后旧目录被递归删除，旧目录中目标尚不存在的图片和嵌套文件丢失。与此同时只推进旧书籍 folder generation，目标目录已有的 decoded bitmap 可能继续命中迁移/合并前的缓存。
- 修复：新增纯文件系统 `BookCacheDirectoryMerger`，递归合并同名目录；目标已有同名普通文件时以目标文件为准；文件/目录类型冲突或无法完成移动/删除时抛出 IOException 并保留未完成的源条目，不静默清理。BookHelp 迁移前同时推进旧、新 folder generation，再执行递归合并；目标已有图片的 bitmap identity 随目标 generation 改变。
- 回归源码：JVM 测试覆盖多层目录合并、目标文件冲突优先及旧/新 folder bitmap identity 双侧失效；Android instrumentation 源码覆盖目标图片缓存预热、冲突时保留目标像素、合并旧目录独有图片并重新解码。测试源码尚未执行。
- 仅完成源码调用链审查与回归源码更新；Kotlin/JUnit、Gradle、Android instrumentation/API28/API35、真实 WebView/Canvas 均 NOT RUN。未触发 CI、未修改 workflow、未访问服务器/外部小说网站、未修改原版 APK/DEX/原始数据或项目总完成清单。
- 下一步：继续审查资源替换与缓存目录迁移的并发边界；本次只推进了已证实的目录碰撞缺陷，不代表缓存/资源生命周期全量验收。

---

# 第五类专属编号147｜图片文件缓存 generation 与 BitmapLruCache 失效一致性（2027-01-01）

- 基于 main `0859b22e5655a6f732d9a69acf4d8456e370f142`（#146）。主归属第五类 PPRule 图片资源；BookHelp 文件缓存 owner 属第三类，Canvas 图片 bitmap 消费属第二类，只记录跨类别依赖。
- 缺陷：`BookHelp` 已有全局/单书/单图片 generation fence，但 `ImageProvider.bitmapLruCache` 仍只按图片文件绝对路径作为 key。单图删除、整书缓存清理或同路径重新发布后，旧 Bitmap（包括解码失败占位图）仍可能命中；`BookHelp.delImage`、`clearCache`、`writeImage` 不会统一同步清理该 LRU。
- 修复：`ImageCacheFence.bitmapCacheIdentity(bookFolder,imagePath)` 将 global/book/image 三层 generation 编入位图缓存身份；`BookHelp.imageBitmapCacheIdentity` 在 BookHelp owner monitor 下读取快照，与文件删除/写入/目录清理串行。ImageProvider 以 `absolutePath + identity` 为缓存 key；每次读取先移除同一路径的过期 generation，防止删除后重建文件时复用旧像素/错误占位。显式单图刷新和资源替换则移除该路径的全部 bitmap generations。
- 回归源码：ImageCacheCoordinationTest 覆盖单图/单书/全局 generation 变化；BookHelpInstrumentedTest 以不同颜色 PNG 验证单图删除重写和整书缓存清理重建后返回新 Bitmap，而不是旧缓存对象。旧 reader bitmap 所有权边界不变：Canvas reader 自己持有的副本仍由 reader LRU 管理，ImageProvider 只管理 provider Bitmap。
- 仅静态源码审查与回归源码更新；Kotlin/JUnit、Gradle、Android instrumentation/API28/API35、真实 WebView/Canvas 均 NOT RUN。未触发 CI、未修改 workflow、未访问服务器/外部小说网站、未修改原版 APK/DEX/原始数据或项目总完成清单。
- 下一编号148：继续核对图片缓存目录迁移与资源替换路径，确认新旧书籍 folder 冲突/文件合并时位图 generation 与文件身份保持一致；仅在实际调用链证明问题时修改。

---

# 第五类专属编号146｜25个中文小说站点公开页面复核与正文污染风险登记（2027-01-01）

- 基于 main `a9c438e80dba84c2b7eade013a51058fe5f2efb8`（#145）。按用户本轮明确要求，重新手动打开既定的20个主要中文小说平台与5个小站公开页面；只访问明确样本页，不登录、不绕过VIP/付费/验证码，不自动搜索站点、不遍历链接、不访问停用服务器。
- 首页/入口复核：25/25 均尝试打开；18个页面取得可读文本，7个页面没有可读行或当前访问工具无法打开。可读文本不等于章节正文可读，更不等于 PPRule 净化通过。
- 20个主要站点复核：
  1. 起点中文网（qidian.com）：首页无可读行。
  2. 纵横中文网（book.zongheng.com / read.zongheng.com）：首页、作品详情及章节页可读；章节页正文只显示片段，夹有“看全文”及转到官方 App 阅读提示，属于截断样本。
  3. 晋江文学城（m.jjwxc.net）：手机版作品详情含目录；独立 WAP 章节页能读取章节标题、导航和连续正文段落。
  4. 17K（17k.com）：首页、作品详情和章节页可读；所选章节为 VIP，页面仅显示开头片段并明确提示余下56段受限，不得绕过或计为完整正文通过。
  5. 潇湘书院（xxsy.net）：本次访问工具无法打开。
  6. 黑岩网（heiyan.com）：首页可读，未取得章节级样本。
  7. 番茄小说（fanqienovel.com）：页面显示需要启用 JavaScript，当前文本视图无法检查动态阅读正文。
  8. 刺猬猫（ciweimao.com）：本次访问工具无法打开。
  9. 创世中文网（chuangshi.qq.com）：本次访问工具无法打开。
  10. 塔读小说（tadu.com）：首页分类、推荐作品与简介可读，未取得章节级样本。
  11. 七猫中文网/梧桐中文网（wtzw.com）：首页筛选、作品列表结构可读，未取得章节级样本。
  12. 磨铁中文网（motie.cc）：首页、章节页可读；章节标记为第(1/3)页。当前网页文本视图中的正文段落出现多个明显不同作品的内容片段，属于高风险正文污染异常。
  13. 69书吧（69shuba.com）：作品详情、独立目录和 `/txt/{bookId}/{chapterId}` 章节页均可读；所选章节能显示标题、作者、目录入口及连续正文段落，是本轮结构样本中较完整的一例。
  14. 四月天小说网（4yt.net）：首页首次打开可读，后续重新打开出现访问工具错误；未取得章节级样本。
  15. QQ阅读（book.qq.com）：首页作品推荐和简介可读，未取得章节级样本。
  16. 七猫免费小说（qimao.com）：作品详情页在简介后直接嵌有首章正文；独立章节路由可读标题/元数据和阅读控件，但本次文本视图未返回章节正文。
  17. 网文欣阅/小说网（m.xs.cn）：首页作品卡片和简介可读，未取得章节级样本。
  18. 来看中文网（laikan.com）：首页无可读行。
  19. 逸云书院（yynovel.laikan.com）：首页无可读行。
  20. 锦文小说网（jw.laikan.com）：首页无可读行。
- 5个小站复核：
  21. 笔趣阁（biquuge.com）：首页及独立章节页可读；章节页含标题、上一章/目录/下一章和分页正文标记，但文本视图中的多个正文段落明显来自不同作品。
  22. 笔趣阁（biquche.com）：首页及独立章节页可读；章节页显示第(1/3)页，正文文本同样出现多个不同作品片段。
  23. 笔趣阁小说网（jiubiquge.com）：首页及独立章节页可读；章节页显示分页标记，正文文本同样出现跨作品片段。
  24. 笔趣阁（biquge1000.com）：首页分类、作品简介可读，本轮未取得章节级样本。
  25. 言情小说吧/80电子书（txt808.cc）：首页可读，本轮未取得可直接验证的在线章节正文。
- 章节级结构样本覆盖：WAP独立章节正文、作品详情/正文混合、章节独立路由、目录独立页、章节页内目录、(1/3)同章分页、VIP截断、JS阅读壳和连续正文段落。所有结果仅为公开页面结构预检。
- 高风险结论：磨铁、biquuge、biquche、jiubiquge 的网页文本视图中，单一章节标题下出现多个不相关作品片段。当前 `BadcatWapRuleCandidateAnalyzer` 的候选发现/双页验证主要检查单容器命中、正文长度、段落数量、链接文本比例、排除区域和同 Host 双样本；没有跨段落语义一致性判断。因此这些页面不能以“文本长度足够”判为通过。**但网页文本视图不是原始 HTML，也不是 Android WebView 实时 DOM**；在取得用户主动打开页面后的真实 DOM fixture 前，不能断言这些混合片段就是 App 收到的 DOM，更不能据此盲目增加语义规则或修改生产代码。
- 本轮应用侧 PPRule 自动生成、双页持久化、阅读时规则激活和 Canvas 正文结果通过数为 **0**：没有当前 Android WebView DOM 捕获，没有 App 实际运行环境。Kotlin/JUnit、Gradle/Android、真实 WebView→PPRule→Canvas、Legado JS/raw-response 书源端到端均 NOT RUN。公开网页可读、搜索摘要或浏览器文本结果均不得计作 App 净化通过。
- 未修改生产代码/测试代码；只更新第五类登记与快速启动摘要。未访问停用服务器，未登录或绕过付费限制，未修改原版 APK/DEX/原始数据/workflow，未触发 CI，未修改项目总完成清单。
- 下一编号147：回到 #145 原计划，检查图片缓存读取与 bitmap LruCache 在删除、刷新、缓存目录替换后的生命周期一致性；网站高风险混合正文样本待取得真实 DOM fixture 后再做针对性回归。

---

# 第五类专属编号145｜图片请求缓存身份、并发锁与清理生命周期（2027-01-01）

- 基于 main `aa13d74480608baa5b1351e902dc9d0808b440c3`（#144）。主归属第五类 PPRule 图片资源；BookHelp 图片字节请求/缓存 owner 属第三类，本条只登记跨类别依赖修复。
- 沿 `ImageProvider.cacheImage → BookHelp.saveImage → AnalyzeUrl.getByteArrayAwait → BookHelp.writeImage` 核对完整资源表达式、书籍目录、请求锁、缓存版本和预览取消链。缓存文件路径继续以每本书目录 + 完整 `src` 表达式 MD5 派生；URL-option 中 method/headers/body 等不同表达式因此具有不同缓存身份，不再只按裸 URL 混用。
- 修复原 `downloadImages[src]` 的并发释放竞态：等待者尚未取得 Mutex 时，先完成的 owner 会直接 `remove(src)`，使后续调用创建第二把 Mutex；现在使用 `ImageDownloadLockRegistry`，按最终书籍图片缓存绝对路径建键，获取锁前增加引用计数，持有者/等待者全部退出或取消后才移除条目。不同书籍路径互不阻塞，同一本书同一完整表达式严格串行。
- 修复清缓存/换书目录时迟到图片请求回写：新增 `ImageCacheFence` 的全局、书籍目录、单图片三级 generation。全量清理、单书清理、单图删除、成功写入及缓存目录迁移分别推进对应版本；请求在等待互斥锁前先捕获三层 snapshot，获得锁后再次确认 snapshot 和文件状态；因此清理/目录迁移期间排队的旧请求不会在清理后以新版本重新发起下载。网络和解码后再次确认三层 snapshot 才通过 AtomicFile 发布。清理/迁移的版本推进与目录操作在 BookHelp owner 锁内串行，防止清理期间新请求以新版本抢先写入后又被目录删除。
- 保持既有 `imageSaveVersion(book, src): Long` 内部契约，继续按单图版本观察写入递增；新增协调类的 JVM 回归源码覆盖同键等待者共享一把锁、等待者持锁期间注册项不被提前移除、不同书籍路径并行、单书/全局/单图失效及写入后旧 snapshot 失效。扩展 reader 生产链源码契约，锁定完整表达式缓存身份和清理/迁移 generation。
- 仅源码静态审查与回归源码更新；Kotlin/JUnit、Gradle、Android、真实 WebView/Canvas、真实书源/网络端到端均 NOT RUN。未访问停用服务器/外部小说网站，未触发 CI/修改 workflow，未修改原版 APK/DEX/原始数据或项目总完成清单。
- 下一编号146：检查图片缓存读取/bitmap LruCache 与删除、刷新、目录替换之间的生命周期一致性，确认缓存文件被清理或替换后不会继续展示旧 bitmap；仅在现有 owner 和调用点能证明问题时修改。

---

# 第五类专属编号144｜AnalyzeUrl 二进制请求选项的本地 transport 传递回归（2027-01-01）

- 基于 main `a49dfd4afaa2767987834b982f91471cac532435`（#143）。主归属第五类图片 PPRule 的请求上下文依赖核对；AnalyzeUrl/共享 HTTP transport 属第三类，本条只记录跨类别调用契约，不重复计入第三类运行时完成成果。
- 固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`：`getByteArrayAwait()` 先处理匹配的 base64 data URI，否则进行 source rate-limit admission，再按 POST-or-GET 调用共享 response/byte path；HEAD 与其他非 POST 方法在 binary path 映射为 GET。文本 `getStrResponseAwait` 的 HEAD 分支独立，不得混用。
- 静态追踪本地真实链：`AnalyzeUrl.initUrl` 解析静态 UrlOption 并在请求构造前执行受支持的 URL-option `js`；`request()` 将解析结果和构造器 callTimeout 交给 `SourceRequestFactory`；工厂把 method/headers/encoded body/request charset/read timeout/call timeout/redirect/retry/type/dnsIp/origin/serverId 写入 `SourceHttpRequest`；`SharedHttpHelperAdapter.newCallByteArray` 使用 `executeOwned` 消费响应体并关闭 owner；`OkHttpSourceRequestClient.clientFor` 将 timeout/redirect/DNS 策略应用到按 proxy 缓存的 client。
- DNS 不是仅保留字段：`dnsIp/resolveIp` 解析为 IP literal 列表，仅覆盖初始请求 Host，其他 Host 回退原 DNS；与 proxy 同时出现会拒绝。请求 `timeout` 是 read timeout，并按既有策略推导 call timeout；AnalyzeUrl 构造器显式 callTimeout 优先。redirect 同时控制普通与 HTTPS redirect；retry 由 owned-response transport 使用。charset 用于 query/form 编码，不冒充响应文本 charset。
- `origin/serverID` 保留为 `SourceHttpRequest` 元数据，不转换成 HTTP header；`type` 保留二进制/十六进制响应语义并影响特定方法规范化。URL-option `js` 在进入 transport 前执行；PPRule 本身不执行脚本。bodyJs/webView/webJs 等文本/WebView后处理不属于 byte-array 请求执行阶段，图片入口的拒绝边界仍由 #143 的图片选项解析/预检负责。
- 新增 App 层本地 fake `SourceRequestClient` 回归：通过 `AnalyzeUrl.getByteArrayAwait` 捕获完整 POST 请求，覆盖 URL-option js 改写后的 URL、UTF-8 form body、headers、read/call timeout、redirect、retry、dnsIp、origin/serverID/type 与 rate limiter admission；不建立外部连接。既有回归继续覆盖 GET/POST/HEAD binary 方法、resolver/factory 字段映射、DNS Host 范围和 transport redirect/retry 策略。
- 仅源码静态审查与回归源码更新；未运行 Kotlin/JUnit、Gradle、Android、真实 WebView/Canvas 或真实 JS 书源端到端。没有访问停用服务器/外部小说网站，没有触发 CI/修改 workflow，没有修改原版 APK/DEX/原始数据或项目总完成清单。
- 下一编号145：复核图片缓存重复并发请求的 sourceExpression 身份、缓存键与请求取消/换书生命周期，确认同 URL 不同 headers/body/method 不会共用错误缓存。

---

# 第五类专属编号143｜RawNovelHtml 图片选项、缓存回读与预览请求上下文（2027-01-01）

- 基于 main \`4d5d2bfc4aad2ff9583bee66b5225e550677c988\`（#142）。本任务主归属第五类 PPRule；涉及第二类 Canvas 图片预览消费与第三类 AnalyzeUrl/章节缓存请求契约，只登记跨类别依赖，不重复计入其他类别成果。
- 沿 JS \`RawNovelHtml\` envelope → \`BookContent.analyzeJsRawNovelContent\` → 安全 PPRule HTML → \`BookHelp\` 正文文件 → \`FileChapterContentCache\` → \`SourceChapterContentService.cachedResult\` → \`CssChapterContentParser\` 追踪。raw envelope 保留完整 HTML 字符串；文件缓存序列化/恢复 \`sourceExpression\` 与 \`imageClickScript\`；批量缓存保存安全 HTML，并在读取时重新解析恢复图片锚点，不把缓存的 \`ChapterContent(text=rawContent)\` 当作最终锚点结果。
- 发现布局选项解析器用 \`Map<String,String>\` 反序列化整个 UrlOption 对象；当 \`headers\`/\`body\` 是合法嵌套对象时，Gson 字符串适配器会使整张 Map 解析失败，导致同对象中的 \`style/width/click/reviewCount\` 一并丢失。现在改为解析 JSON 对象，只提取这些已知标量布局字段；嵌套请求对象保留给 AnalyzeUrl，不再阻断布局元数据。click 只接受字符串。
- 图片预览原先将 \`sourceExpression\` 剥成纯 URL 后直接 Glide 请求，绕过 URL-option headers/body/method。现在预览通过 \`ImageProvider.cacheImage(book, sourceExpression, source)\` 走书源感知缓存与 AnalyzeUrl 二进制请求，再从书籍图片缓存文件加载；以 source/book/chapter/index/generation 栅栏拒绝过期结果，并在换章/销毁时取消任务。点击入口优先使用列解析的 click，缺失时回退到 \`ChapterImageAnchor.imageClickScript\`。
- 固定上游 \`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9\` 的请求边界复核：布局 owner 为 \`style/width/click/reviewCount\`；二进制图片请求保留 \`method/charset/headers/body/retry/timeout/followRedirects/dnsIp/resolveIp/js/type\`，\`origin/serverID\` 保留在 AnalyzeUrl/SourceHttpRequest 元数据中。图片请求只允许 GET/POST；非 POST 却带 body、HEAD 等无法由 \`getByteArrayAwait\` 忠实表达的组合 fail-closed。仅文本/WebView 路径消费的 \`webView/webJs/bodyJs/webViewDelayTime\` 不在图片字节请求中执行，活动值 fail-closed；未知未来字段也 fail-closed。PPRule 阶段只解析和校验，不执行 \`js/click\`。
- WAP Canvas 仍不能承载完整 UrlOption 请求上下文；带任何附加选项的图片锚点继续拒绝投影，不静默丢弃 headers/body/style/click。Web/WAP DOM 与 Legado JS/raw-response 两条净化链仍独立。
- 新增/加强回归源码：单体与批量 raw HTML envelope 保留完整图片表达式；文件缓存序列化/反序列化字段及批量缓存回读重新解析契约；嵌套 headers/body 不影响布局 click/width/style；预览通过 ImageProvider 使用完整表达式；不支持的 WebView/bodyJs/未知选项、GET body、HEAD fail-closed。
- 仅静态源码审查与回归源码更新；Kotlin/JUnit、Gradle、Android、真实 WebView/Canvas、真实 JS 书源端到端均 NOT RUN。未访问停用服务器或外部小说网站，未触发 CI/修改 workflow，未修改原版 APK/DEX/原始数据或项目总完成清单。
- 下一编号144：在纯本地 fake request client 下核实 \`AnalyzeUrl.getByteArrayAwait\` 的 GET/POST、headers/body、charset、timeout、redirect/retry、dnsIp 与 \`js\` 选项传递；不访问外部小说网站，不使用服务器，不触发 CI。

---

# 第五类专属编号142｜Legado 图片 URL 附加选项与 PPRule 安全规范化（2027-01-01）

- 基于 main `251f5bc2fc39706048634df184dbd8f45c33e540`（#141）。沿 WAP DOM 与 Legado JS/raw-response 两条独立 PPRule 链追踪图片候选属性 → 安全 URL 规范化 → `CssChapterContentParser` → `ChapterImageAnchor` → Canvas/图片点击消费。
- 缺陷：Legado 图片地址允许在资源 URL 后追加 `, {…}` UrlOption。章节解析器按固定上游分隔符拆出资源 URL 与 click 脚本，但 #141 的 PPRule 规范化器把整个属性值交给 URI resolver，导致合法 URL + 选项被误拒绝；若只简单截断后缀，又会丢失样式、尺寸、请求参数及点击元数据。
- 修复：在 PPRule 图片规范化器内先识别 Legado 选项后缀，严格要求其为 JSON 对象，并验证 click 若存在必须为字符串/null；对纯 URL 部分执行原有 HTTP(S)/data 图片安全校验，再将规范化 URL 与原始完整 JSON 后缀重新组合写回 `src`。保留 style/width/reviewCount、headers/body、网络参数及其他上游 UrlOption 字段供后续消费；净化阶段只解析结构、不执行 `js/webJs/bodyJs/click` 等脚本。
- 章节解析器仍独立拆分后缀：`sourceUrl` 只含规范化资源地址，`sourceExpression` 保留完整组合表达式，`imageClickScript` 提取 click 字符串。Legado 原生阅读路径继续把完整表达式交给现有图片布局/AnalyzeUrl 请求链；WAP Canvas 投影因当前只传递 sourceUrl、不能承载请求选项上下文，对任何附加选项 fail-closed，且仍拒绝 click 交互，不静默丢弃。
- 新增回归源码覆盖懒加载候选中的多字段选项保留、URL 不污染、Canvas anchor URL/表达式/click 分离、WAP 选项拒绝，以及 malformed JSON、非对象、非字符串 click fail-closed。
- 提交后源码复查发现新用例插入时覆盖了 #141 既有 srcset/data-srcset 拒绝测试；已在同任务修正中恢复原回归用例，生产逻辑不变。
- 仅静态源码审查与回归源码更新；Kotlin/JUnit、Gradle、Android、真实 WebView/Canvas、真实 JS 书源端到端均 NOT RUN。未访问停用服务器或外部小说网站，未触发 CI/修改 workflow，未修改原版 APK/DEX/原始数据或项目总完成清单。
- 下一编号143：复核 Legado raw-response 解析、缓存往返与图片点击 sourceExpression 身份是否在规范化 URL + 选项后缀后保持一致；确认所有已保留 UrlOption 字段在请求与布局消费者中均有明确 owner，未支持字段应在对应链路 fail-closed。

---

# 第五类专属编号141｜懒加载图片候选与 Canvas 资源一致性（2027-01-01）

- 复核 #140 的共享图片 URL 规范化器与 Canvas `htmlToReadableContent`：Canvas 图片锚点只保存一个 `sourceUrl`，并优先消费 `src`；PPRule 规范化器此前会把 `data-srcset` 当作单一 URL，可能把候选描述/多候选串整体解析成伪 URL。
- 现在 `srcset` 与 `data-srcset` 只要非空就 fail-closed，因为当前 Canvas 没有 viewport/media 条件下的响应式候选选择模型；不把多候选误当作一张图。单一懒加载 URL 的优先级固定为 `data-original` → `data-src` → `data-url` → `src`，规范化后只保留绝对安全地址 `src`，并删除其余懒加载/响应式属性。
- 新增共享规范化器优先级回归，随后把规范化 HTML 交给 Canvas parser，断言 Canvas `imageAnchors.sourceUrl` 与规范化后的 `src` 完全一致；另覆盖 `srcset`/`data-srcset` 的拒绝，以及 WAP DOM 链的相同边界。提交后源码复查补齐新断言所需的 `assertTrue` 测试导入；测试仍未执行。
- 仅源码静态审查与回归源码更新；Kotlin/JUnit、Gradle、Android、真实 WebView/Canvas、真实书源端到端均 NOT RUN。未访问服务器/外部小说网站，未触发 CI 或修改 workflow，未修改原版 APK/DEX/原始数据。
- 下一编号142：继续核对图片 URL 中 Legado 图片点击选项/附加参数与 PPRule 规范化之间的兼容边界，确认不能执行或误拼 URL 的选项不会丢失/污染资源地址。

---
# 第五类专属编号140｜SVG/MathML 与小说图片资源投影边界（2027-01-01）

- 审查 WAP DOM、Legado JS/raw-response 与 Canvas HTML→文本入口：SVG/MathML 不是当前 Canvas 章节模型支持的资源类型，旧转换会把其标签剥除并把内部文字扁平化，可能造成图表/公式静默变形。两条 PPRule 安全门禁现在分别拒绝 svg/math；Canvas 通用 HTML 入口也返回 UNSUPPORTED_RULE，防止绕过 PPRule 的来源进入扁平化路径。
- `<picture><source srcset>` 的资源选择语义不在 Canvas 图片锚点模型中；PPRule 门禁拒绝 source 元素，不将未实现的响应式候选当作普通图片。普通 `<img>` 继续由原生图片锚点承载。
- WAP DOM 链此前只验证链接与事件属性，未验证 img 的 src/data-original/data-src/data-url 等资源 URL；现在复用 Legado JS/raw-response PPRule 已有的图片 URL 安全策略，对相对地址规范化为 HTTP(S) 绝对地址，拒绝 javascript/file/凭据 URL 及不支持的 SVG data URI，再交给 Canvas。后续差异复查补齐 Canvas 同样会消费的 data-url 惰性属性，避免绕过规范化。两条链的职责仍独立。
- 新增 WAP 与 JS PPRule 的 SVG/MathML/source 拒绝回归、WAP 图片资源安全/规范化回归，以及 Canvas 直接入口 SVG/MathML 不扁平化回归源码。提交后复查发现 Canvas 还消费 `data-url`，已同步纳入共享图片资源规范化并补测；此为 #140 同任务修正。
- 仅源码静态审查与回归源码更新；Kotlin/JUnit、Gradle、Android、真实 WebView/Canvas、真实书源端到端均 NOT RUN。未访问服务器/外部小说网站，未触发 CI 或修改 workflow，未修改原版 APK/DEX/原始数据。
- 下一编号141：检查图片 data URI / lazy-load 候选优先级与 image anchor 完整性，确认安全校验后的规范化地址与 Canvas 实际消费的同一资源一致。

---
# 第五类专属编号139｜Jsoup 特殊文本容器与注释投影边界（2027-01-01）

- 沿 WAP DOM 与 Legado JS/raw-response 两条独立路径追踪到 CssChapterContentParser.htmlToReadableContent。Canvas HTML 转换会移除 noscript，但两条 PPRule 安全门禁原先未拒绝它；xmp/noembed/noframes/plaintext/template 也未统一 fail-closed，可能造成隐藏/特殊容器内容被误投影或静默丢弃。
- 两条门禁分别补齐 noscript/xmp/noembed/noframes/plaintext/template 拒绝集合；不把两个净化链合并。新增每条链对这些容器以及容器内嵌套 script/style 样式文本的回归源码。
- #138 的 PPRule 专用注释规则虽可删除多行注释，但 formatter 顺序先把注释内部的 <p>/<div> 当作真实块标签转换为换行，再删除注释，导致注释里的伪标签可能制造正文段落分隔。现调整为先删除注释，再识别真实块标签；普通 Legado formatter 的旧注释和块标签行为不变。
- 新增 WAP/JS 两条链的注释中脚本字样保持惰性回归，以及 formatter 注释伪段落不制造分隔的回归。
- 仅源码静态审查与回归源码更新；Kotlin/JUnit、Gradle、Android、真实 WebView/Canvas 和 JS 书源端到端均 NOT RUN。未访问服务器/外部小说网站，未触发 CI 或修改 workflow，未修改原版 APK/DEX/原始数据。
- 下一编号140：检查特殊 HTML 元素（SVG、MathML、template 内容及图片/资源引用）在安全片段与 Canvas 资源模型之间的可表示边界；保持无法安全映射的结构 fail-closed。

---
# 第五类专属编号138｜WAP 可执行节点与安全片段注释边界（2027-01-01）

- 追踪两条小说 PPRule 安全路径：Web/WAP DOM 的 `BadcatWapPageParser.extractSafeNovelContentHtml` 直接交给 Canvas `CssChapterContentParser`；Legado JS/raw-response 单独经 `BadcatPpRuleEvaluator.extractSafeNovelContentHtml` 后再走 formatter。后者已拒绝 script/style，但 WAP parser 自己的 blockedTags 曾遗漏两者，形成门禁不一致。
- 修复 WAP parser 的拒绝名单，补充完整及未闭合 script/style 回归；同时验证普通未闭合 p 由 Jsoup 安全修复后仍保留正文，不把所有格式不完整 HTML 一概误拒绝。
- PPRule formatter 原注释正则只处理单行且遇到 `>` 会提前结束。新增仅用于 PPRule 安全 formatter 的 DOT_MATCHES_ALL 注释剥离规则，覆盖多行、注释内 `>` 与未闭合注释直到片段结尾；普通 Legado formatter 的旧正则行为不变。
- 不改变图片/链接/锚点投影，不放宽事件属性、危险 URL 或交互节点门禁；不触碰 Legado JS/raw-response 的既有独立 evaluator 门禁。
- 新增 WAP parser 与 HtmlFormatter 回归源码。仅静态源码审查；Kotlin/JUnit、Gradle、Android、真实 WebView/Canvas 和 JS 书源端到端均 NOT RUN。未访问服务器/外部小说网站，未修改原版 APK/DEX/原始数据或 workflow，未触发 CI。
- 下一编号139：继续审查 Jsoup 对不完整注释/嵌套 raw-text 元素与安全片段投影的规范化边界，确保 Canvas 只接收可表示的小说正文。

---

# 第五类专属编号137｜PPRule 安全 HTML 标签正则处理带引号的结束符（2027-01-01）

- 基于 main `368a17ef1533aa613ee1cae5c80cd9edfd540d15`（#136），并对照固定上游 Legado `330e606c4d57e08adc056ff8ab7a4132c784da9` 的 `HtmlFormatter`：普通 formatter 的旧正则/行为属于上游兼容面，本次只增强 PPRule 安全片段专用的标签识别与剥离正则。
- 缺陷：#135 的安全块边界正则以 `[^>]*` 寻找标签终止符，遇到 `data-note="left > right"` 等合法属性时会在引号内部的 `>` 处提前结束，剩余属性文本泄漏到正文；旧通用安全片段标签剥离正则也有相同的 quoted-`>` 问题。旧表达式的标签名后缺少严格边界，还可能把 `<sectional>` 当成 `<section>` 前缀匹配。
- 修复：仅对 PPRule 安全片段路径采用带引号感知的标签结束匹配：属性区允许双引号/单引号包裹的任意非匹配引号内容（包括 `>`），未加引号属性仍可跨行；标签名后要求空白、`/` 或 `>` 边界。安全块匹配和安全片段的非 img/a 标签剥离共用此边界语义；img/a 保留规则不变。普通 `wrapHtmlRegex`、`notImgHtmlRegex` 与 Legado 通用 formatter 不变。
- 新增回归源码覆盖混合大小写标签、跨行属性、单双引号中的 `>`、普通非块标签剥离及 `sectional` 前缀误匹配。
- Web/WAP DOM 和 Legado JS/raw-response 仍分别进入各自现有净化路径；不增加网站探索/网络请求，不绕过登录/VIP，不改变 Canvas 分页或原版兼容行为。
- 仅完成源码与回归测试修改及静态审查；Kotlin/JUnit、Gradle、Android、真实 WebView/Canvas 均 NOT RUN。未触发 CI、未修改 workflow、未访问服务器/外部小说网站、未修改原版 APK/DEX/原始数据；未改总完成清单验收状态。
- 下一编号138：针对安全片段中的注释、script/style 已拒绝节点和异常/未闭合标签，审查 formatter 前后 DOM 安全门禁是否仍保持 fail-closed；不得放宽已存在的安全策略。

---

# 第五类专属编号136｜PPRule 块分隔、pre 空白语义与 Canvas 锚点偏移审查（2027-01-01）

- 基于 main `44ed0f993fdbe3f64e90e83937954c04832ccca8`（#135）。沿 `HtmlFormatter.formatKeepImgAndSafeAnchors` → `formatKeepMedia` → `formatText` → `CssChapterContentParser.parseRenderedContent` → `htmlToReadableContent` 核对安全片段投影与 Canvas 文本/锚点映射。
- 确认 #135 的 `safePpRuleBlockWrapHtmlRegex` 只由 `formatKeepImgAndSafeAnchors` 传入；普通 `format`、`formatIntro`、`formatKeepImg` 仍使用固定上游 `wrapHtmlRegex`。新增的 `pre` 仅作为块边界，不能据此宣称保留代码块空白排版。
- 空白语义：`formatText` 的 `indent1Regex` 会把显式连续换行及其周围空白归一为单个换行；下游 `htmlToReadableContent` 按行 trim，并丢弃空白行。因此 `pre` 内缩进、空白段落和连续 `br` 不会保留为原样排版。这是既有文本投影归一策略，并非 #135 新引入的偏移错误；本次明确记录其行为，不擅自扩大为代码块排版功能。
- 偏移语义：Canvas 图片、链接和文档锚点均在最终 `StringBuilder` 输出位置生成；Kotlin `String.length` 与公开模型的 UTF-16 offset 定义一致。块换行先进入最终文本，随后再计算 marker 位置，因此不会沿用格式化前的旧偏移。新增集成回归覆盖 emoji（代理对）、链接范围、图片偏移、section/link/paragraph 命名锚点及 pre/空白行归一。
- 另新增连续 `br` 与空白段落回归，锁定当前投影会折叠为相邻非空段落之间的单个换行。未发现需修改生产算法的偏移缺陷。
- 源码复核同时发现 #135 原有三个分隔符测试把 `
` 写成了字面反斜杠+n，未真正断言换行；本编号将其修正为 Kotlin 换行转义 `\\n`（运行时为真实 LF），避免测试假通过。另新增 app 级 formatter→parser 回归源码及任务/证据文档；未改生产代码。Kotlin/JUnit、Gradle、Android、真实 WebView/Canvas 均 NOT RUN；不能登记为运行时通过。未触发 CI，未修改 workflow，未访问服务器/外部小说网站，未修改原版 APK/DEX/原始数据，也未修改总完成清单验收状态。
- 下一编号137：审查安全块标签正则在大小写变化、跨行属性及带引号的 `>` 属性值下的边界；仅在可复现输入证明误匹配时调整。
 
---

# 第五类专属编号135｜PPRule 安全 HTML 投影保留列表与语义块分隔（2027-01-01）

- 基于 main `fb537fd3fc5c10664fa29e150f849a625b335ffa`（#134），并对照固定上游 Legado `330e606c4d57e08adc056ff8ab7a4132c784da9` 的 HtmlFormatter。上游 wrapHtmlRegex 只为 div/p/br/hr/hN/article/dd/dl 添加换行；本项目原有普通 formatter 继承此行为。
- 缺口：Badcat 安全 PPRule 片段在交给 Canvas `CssChapterContentParser` 前先经 `HtmlFormatter.formatKeepImgAndSafeAnchors`。此前列表 `li`、表格 `td/th`、blockquote、section 等标签随后被剥除，却未转换成换行，可能把相邻列表项/单元格/语义块正文粘连。下游 HTML→文本解析已无法识别这些原标签。
- 修复：为 `formatKeepImgAndSafeAnchors` 增加独立的 PPRule 安全块边界集合，覆盖列表、定义列表、表格行/单元格、section/main/header/footer/nav/aside/figure/blockquote/pre 等常见块元素；只在此安全片段路径中把块标签投影为换行。普通 `format`、`formatIntro`、`formatKeepImg` 继续使用固定上游原始换行集合，不改变既有通用格式化语义。提交后复核 diff 时发现 `formatText` 实际替换表达式仍误引用旧 `wrapHtmlRegex`，自定义集合未生效；随后的修正提交将该表达式改为传入的 `blockWrapRegex`，使新增回归断言真正覆盖生产路径。
- 新增回归源码覆盖连续 li、td 单元格、blockquote/section 相邻块；另加普通 formatter 列表标签仍按原行为剥除且不新增换行的保护测试。
- 本修复仅属于第五类 PPRule→Canvas 输入投影边界，不接管 Canvas 页面分页/排版职责；Web/WAP DOM 链与 Legado JS/raw-response 链仍独立。未新增站点探索、请求/同章分页、VIP/登录绕过；未访问服务器或外部小说网站。
- 仅源码静态审查与回归源码新增；未执行 Kotlin/JUnit、Gradle、Android 构建或真实 WebView→PPRule→Canvas。不得登记为运行时通过。未触发 CI、未修改 workflow、未修改原版 APK/DEX/原始数据；未修改项目总完成清单验收状态。
- 下一编号136：检查 PPRule 安全片段投影中 `<pre>`/连续显式换行与空白段落的保留语义，并确认本轮新增块分隔不会改变图片/链接/文档锚点 UTF-16 偏移映射。

---
# 第五类专属编号134｜PPRule 正文投影保留 HTML id 锚点（2027-01-01）

- 基于 main `fd5061f90c4a858531f028d2505af8055e8b7e5d`（#133）。沿第五类净化调用链追踪安全片段到 Canvas 的 HTML 投影：WAP DOM / PPRule 安全提取保留元素属性，随后 `BookContent` 对已验证 Badcat 片段调用 `HtmlFormatter.formatKeepImgAndSafeAnchors`，最终由 `CssChapterContentParser.parseRenderedContent` 提取正文文本与文档锚点。
- 缺口：`CssChapterContentParser` 能把 `[id]` 与 `a[name]` 转成 Canvas `ChapterDocumentAnchor`，但 `HtmlFormatter` 在投影前会移除大多数 HTML 标签。原先 `id` 位于 `p/section/div` 等普通元素时，标签及其 id 一起消失，导致这些锚点无法进入 Canvas；只保留链接 href 并不足以保留章节内跳转目标。
- 修复：仅在 `formatKeepImgAndSafeAnchors` 的受信任 PPRule/安全片段路径中，先解析片段并把每个非空元素 id 投影为紧邻原元素之前的 `<a name="..."></a>` 锚点标记，再执行原有格式化。原有 `a[name]` 不重复生成；链接和图片保留逻辑不变。普通 `formatKeepImg` 路径不变。
- 新增 `HtmlFormatterTest.ppruleFormatterPreservesElementIdsAsCanvasNamedAnchors`，覆盖 section、paragraph、带 href 的 anchor 元素 id，并同时锁定链接仍保留。
- Web/WAP DOM 链和 Legado JS/raw-response 链仍独立；本修复只作用于两条链中明确进入 Badcat PPRule 安全片段 formatter 的结果，不扩展漫画/视频，不新增抓取或分页，不访问外部站点/停用服务器，不绕过 VIP/登录。
- 仅完成源码静态审查和回归源码新增；未执行 Kotlin/JUnit、Gradle、Android 构建或真实 WebView→PPRule→Canvas。不能登记为运行时通过。未触发 CI、未修改 workflow、未修改原版 APK/DEX/原始数据。未修改项目总完成清单的验收状态。
- 下一编号135：继续核对 PPRule 安全 HTML 到 Canvas 文本投影时的结构分隔符与特殊文本语义，避免跨块正文粘连或丢失。

---
# 第五类专属编号133｜XPath 特殊节点类型与 HTML 投影边界审查（2027-01-01）

- 基于 main `86c399357704d02b4ff32866d87fef5d27fb6b3e`，按 #132 后续项核对 XPath 的 Element、Document 子类型、Text/String、Attribute、Number、Boolean 等结果进入正文 HTML 投影时的边界。
- `org.jsoup.nodes.Document` 继承 `Element`，因此 Document 型 JXNode 会走 Element 的 outerHtml 分支，而不是非元素字符串转义分支；当前安全片段阶段仍会重新解析该 HTML，并拒绝 script/style、交互控件、事件属性及不安全 URL。没有足够原版 DEX 证据证明原版 novel content selector 会把 Document 节点作为正常正文结果，故不把该行为宣称为原版兼容，也不擅自改写 Document 的投影方式。
- Attribute/Text/String/Number/Boolean 等非 Element 结果走 `TextNode(...).outerHtml()`，作为数据而不是可执行/可解析标记；#132 已覆盖 text() 与字符串标量。本轮补充 attribute 值包含 HTML 外观文本的回归源码，并断言安全投影中不产生 img 节点、可见文本仍保留字面 `<img`。
- `extractNovelListElements` 对非 Element 结果明确拒绝；`extractContentText` 的非 Element 路径仍返回 `asString()` 纯文本，不进入 HTML 解析。Legado JS/raw-response 路径不经过此 WAP DOM 投影，不受本次变更影响。
- 原版 Badcat novel `TransEngine.transContent` 的已恢复证据只确认调用独立 helper，尚未确认该 helper 对 Document/attribute/scalar 的精确投影策略；维持证据缺口，不推断原版兼容。
- 同步 quick-start 基线至 #132。新增回归源码和文档审查，不修改生产算法；Kotlin/JUnit、Gradle、Android/WebView 均未运行。遵守当前 AGENTS 对 checklist 验收结果写入需专项授权的限制，本轮不改 `project-completion-checklist.md`，也不改变任何验收状态。未触发 CI、未访问服务器/外部站点、未修改原版 APK/DEX/原始数据。

---
# 第五类专属编号132｜XPath 非元素结果进入 HTML 投影前转义（2027-01-01）

- 基于 main `b8abde250bc85469721272049c4f073d233cfe7a`，承接 #131。沿 WAP 当前 DOM 的 XPath → `extractContentHtml` → `extractSafeNovelContentHtml` → `CssChapterContentParser` 路径核对 XPath 返回节点类型。
- `XPathRuleEvaluator` 保留 JsoupXpath 的原生 JXNode 类型，结果可能是 Element、Text/String、Number、Boolean 等。HTML 正文投影原先对 Element 使用 outerHtml，但对非 Element 直接使用 asString；随后安全投影会把该字符串再次作为 HTML fragment 解析。
- 这使 XPath `text()` 或标量结果中本来只是小说文本的字面 `<img...>` / `<script...>` 形态可能被重新解释成真实 DOM 元素，形成数据与标记混淆。修复为非 Element 结果先通过 Jsoup TextNode 序列化转义；Element 仍保留原始 outerHtml，现有图片/链接保留路径不变。
- 新增回归源码覆盖 text() 返回 HTML 外观文本及 XPath 字符串标量；断言安全投影保留转义文本、不产生 img/script 元素或事件属性。未改变 `extractContentText` 纯文本路径、标量身份提取或 Legado JS/raw-response 链。
- 仅静态源码审查和回归源码新增；Kotlin/JUnit、Gradle、Android/WebView、真实站点运行未执行，不能登记为运行时通过。未触发 CI/修改 workflow；未访问停用服务器或外部小说网站；未修改原版 APK/DEX/原始数据。下一编号133：继续核对 Element/Document 等特殊 XPath 结果类型及原版投影证据。

---
# 第五类专属编号131｜正文 XPath 多节点命中语义审查（2027-01-01）

- 基于 main `91263fea8bbca447e7fd82abf0a02ec763ef3249`，承接 #130。沿 WAP 当前 DOM → Host contentRule → `XPathRuleEvaluator.evaluateNodes` → `BadcatPpRuleEvaluator.extractContentHtml` → `extractSafeNovelContentHtml` → `CssChapterContentParser` 调用链核对多节点选择行为；Legado JS/raw-response 书源链不经过此 WAP DOM 选择链。
- 当前实现对 contentRule 的 XPath 结果只取首个节点，既有回归 `xpathContentHtmlExtractionRetainsImageAndAnchorMarkupFromFirstMatch` 已明确覆盖：重复匹配时保留首个节点的图片/链接，不把后续同选择器节点拼接进正文。
- 原版静态 DEX 证据确认小说 `TransEngine.transContent` 使用独立 XPath evaluator，但现有记录没有足够的指令级证据证明其对多节点结果究竟取首个、合并全部或采用其他处理。因此不能把当前 first-match 行为写成已证实的原版兼容结论，也不能贸然改为合并或多命中拒绝，以免破坏未确认的兼容语义。
- 结论：本轮不改生产选择逻辑；保留当前首节点行为及既有回归，明确将“原版 contentRule 多节点结果消费语义”登记为证据缺口。后续只有取得原版该方法的可复核指令/可复现行为证据，才调整选择策略。多节点规则在当前自动学习路径仍受“当前 DOM 精确命中单一正文容器”的门禁约束；此门禁不能替代对静态 Host 规则原版语义的证明。
- 同步修正 quick-start 基线至 #130 提交 `91263fea8bbca447e7fd82abf0a02ec763ef3249`，此前仍误写 #129 SHA。
- 仅静态源码、现有回归源码及原版既有证据文档审查；未运行 Kotlin/JUnit、Gradle、Android/WebView。没有外部小说网站或停用服务器访问，没有自动网站探索、VIP/登录绕过、原版 APK/DEX/原始数据修改、workflow 修改或 CI 触发。下一编号132。

---

# 第五类专属编号130｜重复段落去重与嵌套正文容器交互审查（2027-01-01）

- 基于 main `3ac371a54f3b6fdd4a72b3a659afd617467aef68`，承接 #129。按要求复核 `extractContentHtml` → `extractSafeNovelContentHtml` → 段落去重的实际边界：静态 XPath 先取首个已验证节点的 HTML；安全投影在该片段内构造独立 Jsoup DOM；去重遍历该 DOM 的元素父节点，只把同一父节点的直接子 `p` 组成候选 run。
- 逐项确认嵌套容器不会被父级扁平化：父级遇到 section/div 等元素会先结束自身段落 run；嵌套容器随后以自己的直接子段落独立处理。每个 p 只归属于一个直接父节点；删除按倒序执行，不会因前序删除改变后续待删段落索引。未发现需要修改生产算法的误删或重复处理缺陷。
- 补充回归源码：两个独立 section 各自含有一段重复预览块时，分别在各自容器内去重；两 section 之间的 aside 不参与跨容器匹配；重复块之后的正文保留。既有跨容器不删除、同容器连续重复去重及多章节标题门禁测试继续保留。
- 本轮仅增加回归源码并做静态审查；Kotlin/JUnit 未编译/运行，Gradle/Android/WebView 未运行。不能据此登记运行时通过。没有外部站点访问、服务器访问、自动网站探索、VIP/登录绕过、原版 APK/DEX/原始数据修改或 workflow/CI 操作。下一编号131。

---

# 第五类专属编号129｜修复高危险章节标题漏检与重复段落跨结构误删（2027-01-01）

- 基于 main `33785cc1a048fcf600276a8a87392e237f581ff3`，承接 #128。核对发现多章节显式标题检测仅扫描 `p,h1,h2,h3`，较低级别的合法标题元素 `h4-h6` 可漏检；重复预览去重则把整个选中片段内的所有 `p` 扁平化，可能把不同 section/container 或中间有 aside 等独立结构的段落误认为连续重复块。
- 修复一：多章节标题检测扩展到 `p,h1-h6`。仍要求至少两个完整匹配的“第X章/第X回”独立标题，单一标题不拒绝；不扩大到普通 div 文本或语义猜测。
- 修复二：重复块去重改为逐父容器扫描，只处理同一父元素的直接子 `p` 连续 run；仅忽略其间纯空白文本节点，遇到任何其他元素/非空文本/注释即切断 run。重复阈值、去重方向与段落长度门槛保持不变，避免跨 section、跨容器或跨 aside 等结构误删。
- 新增回归源码：h4+h6 两个章节标题 fail-closed；单个 h6 标题允许；两个 section 中相同的三段正文，以及被 aside 隔开的重复段落均完整保留；原有同容器连续重复预览去重用例继续覆盖既有行为。
- 仅静态源码审查与改动检查；Kotlin/JUnit、Gradle、Android/WebView 未运行，不登记运行时通过。Web/WAP DOM 与 Legado JS/raw-response 链仍独立；不自动探索网站、不访问停用服务器或外部小说站、不绕过登录/VIP、不修改原版 APK/DEX/原始数据；不触发 CI、不修改 workflow。下一编号130。

---

# 第五类专属编号128｜必读清单与当前净化状态同步核对（2027-01-01）

- 基于 main `f2e861ae3576e3a54b8fbae6963a45da454e83f4`。按 AGENTS 快速读取要求核对 AGENTS.md、quick-start、五大类边界、第五类任务登记、原版 PPRule/净化证据、PPRule evaluator 与回归源码。
- 确认第五类仅为小说 PPRule 本轮范围；Web/WAP 当前 DOM 链与 Legado JS/raw-response 书源链独立；用户主动打开页面才分析，不恢复自动网站探索；不访问停用服务器/外部小说网站，不绕过 VIP/登录，不触碰原版 APK/DEX/原始数据。
- 核对 #127 水印跨内联节点匹配现已按 HTML 块级边界切分，覆盖 section/article/blockquote、h1-h6、列表与表格单元格；回归源码覆盖跨 section/blockquote/table cell 的负向情况。没有发现足以证明应扩大删除范围的新 DOM 证据，因此不做语义猜测性删段。
- 发现 quick-start 的主线基线仍写 #125/#126，且验证摘要只覆盖到 #126；已同步为 #127 / `f2e861ae3576e3a54b8fbae6963a45da454e83f4`，并将回归源码状态覆盖至 #127。项目总清单补充本次实现/审查记录，不改写验证结论。
- 生产调用链仍通过 `BadcatWapPageParser.extractSafeNovelContentHtml` 进入静态 PPRule 安全提取；Legado raw-response 路径另走 `analyzeJsRawNovelContent`，未混用 WAP DOM 学习器。
- 仅静态源码/文档复核；Kotlin/JUnit、Gradle、Android/WebView 未运行。没有触发 CI 或修改 workflow。下一编号129。

---

# 第五类专属编号127｜扩展水印匹配的 HTML 块级边界（2027-01-01）

- 基于 main `2ad57f2dac487351ab83210be5c67da637851b1a`，承接 #126。复核发现文本 run 当前只把 p/h1-h3/li/div 视为块级边界；若水印字符分别落在两个 section、blockquote、table cell 或 h4-h6 中，遍历仍可能跨越这些结构拼接出虚假水印并误删正文。
- 修复：将 HTML 常见块级结构纳入 run 边界，包括 section/article/blockquote/figure/header/footer/nav/main、h1-h6、dl/dt/dd、table/thead/tbody/tr/th/td、ol/ul/menu、pre/form/fieldset/details/dialog、hr 等。仍允许同一连续 inline run 内跨 span/em/b/i 匹配。
- 新增回归源码：分置于相邻 section、blockquote、table cell 的水印字符不得跨结构拼接；普通章节正文保持。
- 该修复仅处理结构边界，不判断无显式标记的语义错文；Biquge 语义混杂仍未解决，不做猜测性删段。
- 仅静态源码检查；Kotlin/JUnit、Gradle、Android/WebView 未运行。Web/WAP 与 Legado JS/raw-response 链保持独立；不自动探索网站、不访问服务器、不绕过登录/VIP。未触发 CI、未修改 workflow、未动原版 APK/DEX/原始数据。下一编号128。

---

# 第五类专属编号126｜合并重叠水印命中并尊重换行边界（2027-01-01）

- 基于 main `7883b10f71b92153539b889acfa9b1ae5cee9df2`，承接 #125。复核跨 TextNode 水印算法时发现：完整水印正则命中整个“下载载载纵纵横横小小说说”，legacy 正则又命中其“纵纵横横小小说说”后缀；若分别删除，第二次仍使用第一次删除前的偏移，可能越界或破坏后续正文。
- 修复：先把完整水印与 legacy 后缀的命中区间排序并合并重叠范围，再按从后向前的顺序映射回 TextNode 删除，避免重叠区间重复修改/旧偏移。保留精确旧字符串兜底。
- 同时把文本采样改为连续 inline text run：跨 span/em/b 等内联节点仍可识别；遇到 p/h1/h2/h3/li/div 等块级边界或 br 强制切分；也覆盖被选中容器内直接位于段落外的 inline 文本，不会跨换行或块级边界拼接。
- 新增回归源码：完整水印与 legacy 后缀重叠命中安全删除；br/段落边界不误拼；根容器直接 inline 文本边界保留。
- biquuge.com 无显式章节标记的语义混杂仍未解决；没有可复现真实 DOM fixture 或可靠章节身份基准时，不做语义猜测、自动删段或跨站替换。
- 本轮仅静态审查生产源码与回归源码；Kotlin/JUnit、Gradle、Android/WebView 未运行，不能登记运行时通过。Web/WAP 与 Legado JS/raw-response 两条链仍独立；不自动探索网站、不绕过 VIP/登录、不访问服务器。未触发 CI、未改 workflow、原版 APK/DEX/原始数据未动。下一编号127。

---
# 第五类专属编号125｜跨内联节点水印清理与段落边界保护（2027-01-01）

- 基于 main `18adce6de77840e0a57c4e50cf4054a94f978186`，承接 #124。复核发现纵横水印即使已经识别分隔符，若每组字符被不同的 span/em/b 等内联节点拆开，逐个 TextNode 匹配仍无法命中。
- 实现复核补充：最小块通过显式后代遍历确定，不依赖 Jsoup `Element.select()` 是否包含自身；嵌套正文块不重复作为外层合并单元。
- 修复：在每个最小正文块（p/h1/h2/h3/li 或不含更小正文块的 div）内，按 DOM 顺序拼接文本节点建立偏移映射，在合并文本上识别完整水印，再将命中区间映射回原始 TextNode 删除；不会跨段落/标题/列表项拼接，避免把普通正文边界连接成水印。精确旧字符串兼容仍保留。
- 新增回归源码：水印字符组拆在 span/em/b/i 等节点时仍被清除，前后正常正文保留；分属不同 p 的字符组不会跨段落误删。
- biquuge.com 任意语义不连贯片段仍未解决：没有可靠的章节身份、源正文基准或可复现 DOM fixture 时，不能判断某段是错文还是作者有意引用/插叙。当前多章节显式标题保护只覆盖可见的“第X章/第X回”，不冒充语义分类器；不做词汇猜测、自动删段或跨站内容替换。
- 仅静态复核生产源码和新增回归源码；Kotlin/JUnit、Gradle、Android/WebView 未运行，不能登记运行时通过。Web/WAP 与 Legado JS/raw-response 仍独立；不自动探索/请求网站、不绕过登录/VIP、不访问服务器。未触发 CI、未改 workflow、原版 APK/DEX/原始数据未动。下一编号126。

---
# 第五类专属编号124｜拆分水印净化与多章节标题混杂 fail-closed（2027-01-01）

- 基于 main 17a20578cf90725c24029bd675c921db12d4a32a，承接 #123。针对纵横页面中拆分/重复字符水印，以及笔趣阁样本疑似混入多个章节片段的风险，扩展通用安全正文片段边界；不按站点域名写专属抓取逻辑。
- 纵横水印：除旧连续字符串外，新增只匹配完整特征序列的重复字符识别，允许字符组之间有空白或常见分隔符；普通“下载小说”等正常正文短语不删除。仅对当前选中片段的文本节点处理。
- 混杂章节防护：若正文片段内出现两个或更多独立段落/标题节点，且各自完整匹配“第X章/第X回”独立标题形式，则拒绝整个片段，避免把多章拼接当成当前章节。单个章节标题正常保留。
- 重要边界：该检查不能证明任意两段语义不连贯的小说段落来自不同作品；没有可信章节身份/正文基准时，不做关键词猜测、语义删段或自动重排。biquuge 样本中的任意语义混杂仍需取得真实 DOM fixture 后继续细化，不能宣称已完全解决。
- 新增回归源码覆盖拆分水印、普通短语保留、多章节标题拒绝及单章节标题保留。源码静态检查完成；Kotlin/JUnit/Gradle、Android/WebView 未运行，不能登记为运行时通过。
- Web/WAP 当前 DOM 与 Legado JS/raw-response 两条链保持独立；不自动探索/请求网站，不绕过 VIP/登录，不访问服务器。未触发 CI、未修改 workflow、未修改原版 APK/DEX/原始数据。下一编号125。

---
# 第五类专属编号123｜三类高风险章节结构 fail-closed 与去重净化（2027-01-01）

- 基于 main `db3cd02b117ea7719d1c407dfe027d94882bef17`，承接 #122。针对公开页面结构预检观察到的黑岩重复预览/登录截断、笔趣阁同章 `(1/3)` 分页/疑似混杂片段、纵横反复制水印/VIP 截断，修正通用小说原始 HTML 安全提取器，不为站点名称写专属自动请求逻辑。
- 重复正文：只在至少3个连续、每段归一化长度不少于8字符、合计不少于120字符且重复块占正文至少25%时去重；如果后一次重复块后还有正文续段，保留后一次完整序列并删除较早预览块。短句/单段重复不删。
- 登录/VIP 截断：遇到明确的登录后继续阅读、剩余章节解锁/订阅、看全文等提示时，整章拒绝交给 Canvas，避免把试看片段冒充完整章节；不绕过登录或付费。
- 同章分页：识别 `第(1/3)页` / `第1/3页` 等页数提示后 fail-closed。当前 WebView 捕获只提供当前页面 DOM，且没有已验证的同章分页请求上下文，因此本次不擅自发请求、不把下一章拼进本章；分页章节不会被错误标为完整。后续要支持需另立有界同源分页任务并复原请求上下文。
- 纵横已观察到的反复制水印 `下载载载纵纵横横小小说说` / `纵纵横横小小说说` 在文本节点投影前剔除；同时对 VIP/登录/“看全文”截断提示拒绝，避免把站点提示混入正文。普通小说中的一般重复词不做全局折叠。
- 新增回归源码覆盖重复预览块、反复制水印、登录截断、同章分页拒绝。源码静态检查后仍需 Kotlin/JUnit/Gradle 实际执行；没有真实 DOM fixture / Android WebView 证据前，不宣称三个网站真实运行通过。
- Web/WAP 当前 DOM 链与 Legado JS/raw-response 链保持独立；只处理用户主动打开的当前页面，不自动探索网站，不访问外链/服务器。未绕过 VIP、登录或验证码；未触发 CI、未修改 workflow、未改原版 APK/DEX/原始数据。提交使用 `[skip ci]`。下一编号124。

---
# 第五类专属编号122｜恢复 JS 原始 HTML 正文的 nextChapterUrl 规则上下文（2027-01-01）

- 基于 main `d3d6ccbdfb33c97edb60118779b641371b0ffb2d`，承接 #121。审查发现单章 JS `getContentResponse` 已收到 `nextChapterUrl`，但返回类型化原始 HTML 后，`WebBook.getContentAwait` 调用 `BookContent.analyzeJsRawNovelContent` 时丢弃了该值；新建的 `AnalyzeRule` 因而没有设置 `nextChapterUrl`，依赖该 JS 绑定的 `ContentRule.replaceRegex` / `ContentRule.title` 与普通 HTML 书源行为不一致。
- 固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的普通正文路径会先将空 `nextChapterUrl` 回退到目录中的下一章 URL，再回退到目录第 0 章 URL，并通过 `AnalyzeRule.setNextChapterUrl` 写入 JS bindings。本次按该语义补齐类型化 raw HTML 路径。
- 单章路径显式传递 `WebBook.getContentAwait` 收到的 `nextChapterUrl`；未提供时与普通正文路径一样从 Room 目录按 `chapter.index + 1` / `0` 回退。批量类型化 raw HTML 逐章复用同一解析函数，因此从已持久化目录取得该章的下一章上下文；legacy `getContent` 字符串 ABI、Web/WAP DOM 路径均不改变。
- 扩展 `BadcatJsRawNovelHtmlResponseTest` 的生产源码契约回归，锁定上游 fallback 顺序、`setNextChapterUrl` 接线、单章显式参数传递及批量路径共用解析器。
- 本轮仅完成源码/回归源码静态复核；Kotlin/JUnit、Gradle、Android 构建及真实 JS 书源→PPRule→Canvas 未运行。未触发 CI、未修改 workflow、未访问服务器/外部网站、未修改原版 APK/DEX/原始数据。提交使用 `[skip ci]`。下一编号123。

---
# 第五类专属编号121｜批量 JS 原始 HTML 与单章回退一致性审查（2027-01-01）

- 基于 main `4bae132a23a8700c80953e1f29bcd4c990235021`，承接 #120。仅审查小说 Legado JS 类型化 raw-response 批量路径与普通单章路径的一致性；Web/WAP DOM 链、legacy JS getContent 字符串链保持独立。不访问服务器/外部网站，不自动探索站点。
- 实际链路：`SourceBookActivity.scheduleBatchPrefetch` → `ReadingEngine.batchChapterContent` → `SourceReadingEngine` → `SourceChapterContentService.loadBatch` → `LegadoBookContentProcessor.processBatch` → `WebBook.getContentBatchAwait` → `JsSourceBook.getContentBatchAwait` → 类型化批量协议解析 → 每章 `analyzeJsRawNovelContent` → `BatchContentContext.saveTypedRawResponseContents` → `BookHelp.saveContent`。
- 单章回退链：批量未保存章节以稳定 `(bookUrl,index,url)` 身份返回；部分未保存时，阅读器预取器逐章调用 `engine.chapterContent`，生产处理器再进入 `WebBook.getContentAwait`，重新取得单章缓存令牌、先读缓存，未命中时重新执行 JS `getContentResponse`、相同 Host PPRule、安全正文提取、replaceRegex、ContentRule.title/标题图片解析和元数据保存。
- 对照结果：单章与批量 raw-response 共用同一正文净化/标题解析函数；两者都由 BookHelp 持有唯一缓存写入权和版本 fence。批量提交使用 canonical 章节的身份/目录字段，只合并解析得到的 title/imgUrl；失败或过期令牌写入不会标记 saved。批量上下文先 close 并释放旧 token，再生成 detached missing chapter，单章回退重新申请 token，因此不会复用已释放的批量 token。
- 预取策略边界：部分未保存章节会立即走单章回退；若整批全部未保存，当前阅读器将本次批量视为无可用批量结果，停用本阅读会话后续批量预取，不在后台对整批逐章重试；章节真正进入前台导航时仍走正常单章加载。该行为由现有 `SourceBookActivityBatchPrefetchContractTest` 明确锁定，是预取成本/避免重复请求策略，不是章节永久丢失，也不应误报为批量已成功。
- 本轮未发现需要修改生产代码的身份、元数据、token fence 或单章回退缺陷；因此不为制造代码改动增加无意义补丁。新增本编号调用链与行为边界记录。现有回归源码仍未编译/运行；没有 Gradle/JUnit、Android/WebView 设备端验证证据，不能标记批量/回退端到端通过。
- 未触发 CI、未修改 workflow、未访问服务器/外部网站、未修改原版 APK/DEX/原始数据。下一编号122。

---

# 第五类专属编号120｜批量 JS 原始 HTML 保存保留解析后的章节元数据（2027-01-01）

- 基于 main `52454c9db6920a2d774abdd606a3a08854e0f75f`，承接 #119。仅处理小说 Legado JS 类型化 raw-response 批量保存；Web/WAP DOM 链与 legacy JS getContent 字符串链保持独立。不访问服务器/外部网站，不自动探索站点。
- 根因：#119 已让批量 raw-response 在每章解析原始 HTML 时更新 detached BookChapter 的 title/imgUrl，并让 typed saver 开启 saveChapterMetadata；但 `BatchContentContext.resolveChapter(index, bookUrl)` 返回 detached copy，`saveTypedRawResponseContents` 随后只从 canonical 目录章节复制 bookUrl/index，丢弃 detached copy 的 title/imgUrl。批量模式因此仍会保存目录旧标题/旧封面，单章模式不受此问题影响。
- 修复：批量提交快照继续以 canonical 章节作为身份与其余目录字段来源，只把已解析 detached 章节的 title/imgUrl 合并进持久化副本；不信任 detached 对象可变的 bookUrl/index，不改变批次身份门禁、token fence、同步提交边界。
- 新增 BatchContentContext 回归：传入带新标题和封面 URL 的 detached chapter，断言 saver 收到更新元数据，同时 bookUrl/index 仍来自 canonical，原 canonical 对象不被修改，保存状态正确。
- 静态调用链确认 #119 的 titleRule 在批量每章解析时更新 detached chapter；#120 修复该元数据穿过批量身份快照的最后一段。测试源码未编译/运行。
- Kotlin/JUnit、Gradle、Android、真实 JS 批量书源→PPRule→缓存→Canvas 未运行；不触发 CI、不修改 workflow、不访问服务器、不修改原版 APK/DEX/原始数据。总完成清单仅追加实现记录，不修改验证状态。下一编号121。

---

# 第五类专属编号119｜Legado JS 原始 HTML 正文保留章节标题与元数据（2027-01-01）

- 基于 main `185d2a1aaf76e2947fcfe5a9b06b9d05d2bab0c8`，承接 #118。只处理小说 Legado JS/raw-response 链；与 Web/WAP 当前 DOM 学习链保持独立。不访问服务器/外部网站，不自动探索站点。
- 根因：JS 源显式返回类型化原始 HTML 时，生产链先用响应最终 URL 选取小说 Host PPRule，再提取安全正文并应用 replaceRegex；但这条新分支没有执行普通 Legado HTML 正文链的 `ContentRule.title`，也没有在单章/批量缓存保存时启用章节元数据更新。结果是正文净化正确时，书名/章节标题可能仍停留在目录标题，标题图片 URL 和 titleMD5 也未按 Legado 语义更新。
- 修复：PPRule 提取后仍以原始响应 HTML/最终 URL 建立 AnalyzeRule 上下文，执行 ContentRule.title；按上游逻辑解析标题图片、更新 chapter.title/imgUrl/titleMD5。单章类型化响应保存时启用 saveChapterMetadata；批量类型化 raw-response 的默认保存器也启用同一元数据持久化。
- 新增生产链源码契约回归，覆盖 titleRule 执行、标题图片字段、titleMD5 清理及单章/批量元数据保存开关。测试源码尚未编译/运行。
- 本任务不改变 legacy getContent 字符串契约、不把 WAP DOM 链并入 Legado JS 链、不扩展漫画/视频；PPRule Host 未命中/协议无效仍按原有失败边界处理。
- 仅完成源码和回归源码静态复核；Kotlin/JUnit、Gradle、Android、真实 JS 书源→PPRule→Canvas 未运行。未触发 CI、未访问服务器/外部网站、未修改原版 APK/DEX/原始数据/workflow；未修改总完成清单验证状态。下一编号120。

---

# 第五类专属编号118｜生成正文规则运行时复核详情混合与 VIP 截断噪声（2027-01-01）

- 基于 main `3a8607d805ba8a9d38025f3b7eb91528a53e217b`，承接 #117。只检查用户主动打开页面的当前 DOM；不自动搜索/遍历站点；25 个中文站仅作兼容样本。Web/WAP 与 Legado JS/raw-response 书源链保持独立。
- 根因：#117 已在候选发现和双页验证时排除嵌套广告/推荐/评论，但生产链对已保存的生成 XPath 直接执行 PPRule 提取；当前页若后来增加简介、付费/VIP 解锁区或其他噪声，旧规则仍可能返回混合容器。两页验证不能代替每次读取时的当前 DOM 复核。
- 修复：新增当前页生成规则复核，要求 XPath 在当前 DOM 精确命中一个正文容器，并重新检查正文长度、段落/链接比例、排除祖先及嵌套噪声。已保存规则不通过时立即失效并重新学习；本次学习得到的规则也必须通过当前页复核后才进入安全 HTML 提取和 Canvas。
- 扩充结构排除信号，覆盖作品简介/书籍信息容器、VIP/付费/解锁容器、data-vip/data-paywall/data-locked 属性，以及明确的订阅/购买/剩余内容提示。仅对结构或短 CTA 文本有明确标记的页面 fail-closed；不绕过付费、不尝试获取被截断正文。
- 新增回归源码：已验证 XPath 在后续页出现嵌套 VIP paywall 后失效；XPath 当前页扩展为多节点时拒绝；作品简介与章节正文混合时只选章节；唯一正文容器包含 VIP 截断提示时拒绝；生产链确认已保存规则先复核再提取。
- 同章多页仍不擅自抓取：原版 nextPageRule/pageJs/pageJsForSingleHtml 的完整小说请求语义与请求上下文尚未闭合；当前单响应章节保持单响应，不把下一章拼成当前章。动态 DOM 仍仅在页面完成后做最多5次、带 generation/URL 门禁的延迟重采样；超出窗口或无结构标记的隐式截断不能宣称已识别。
- 本轮只完成源码与回归源码静态复核；当前环境无 Gradle、jsoup/coroutines 依赖缓存和 Android SDK/ADB，Kotlin/JUnit、Gradle、真实 WebView→PPRule→Canvas 均未运行。未触发 CI、未访问服务器/外部网站、未修改原版 APK/DEX/原始数据/workflow；未改总项目完成清单验证状态。下一编号119。

---

# 第五类专属编号117｜正文候选与双页验证排除嵌套中文噪声区域（2027-01-01）

- 基于 main `9136ab7da1bfae5962f14d9c983c55f5fc6be507`，承接 #116。仅分析用户主动打开页面后捕获的当前 DOM；25 个中文站点只作为兼容性样本，不自动搜索、遍历或请求外链。Web/WAP 与 Legado JS/raw-response 两条净化链保持独立。
- 审查 `BadcatWapRuleCandidateAnalyzer.discoverContentCandidates` 与 `verifyContentCandidate` 发现：旧逻辑只检查候选自身/祖先是否为排除区域；外层 main/article/div 若包含嵌套推荐、评论或广告节点，仍可能被选中，且第二页验证也会接受同一混合 XPath。
- 修复：候选发现与双页验证都拒绝包含排除标签/标记后代的容器；提取共享标记判断，避免对每个后代重复向上遍历；补充中文、常见拼音及英文广告/推荐/评论标记。
- 新增三项回归源码：外层 main 包含正文与中文推荐/评论/广告同级区域时只选择正文 article；广告嵌套在唯一正文包装器内时拒绝候选；第二个验证页面出现嵌套噪声时双页验证失败。
- 当前容器有 Java/Kotlin 编译器，但没有 Gradle、仓库工作目录或 jsoup/coroutines 依赖缓存；本轮未编译/运行 Kotlin/JUnit。未执行 Android 构建或真实 WebView→PPRule→Canvas 验收；因此这些回归目前是新增未执行，不计站点通过。
- 未访问小说网站或停用服务器；未修改原版 APK/DEX/原始数据/workflow；未触发 CI。未修改总项目完成清单验证状态。下一编号118：继续检查中文详情/正文混合、VIP截断、分页及动态 DOM 的安全边界，只有拿到真实 DOM fixture 后才扩大站点通过结论。

---

# 第五类专属编号116｜中文小说网站25站公开页面结构预检（2027-01-01）

- 基于 main `06a2964ee292eb31e9b7441026619ba0580749b8`，承接 #115。本轮将外部验证样本全部限定为中文小说网站：20个主要中文小说平台 + 5个小型中文小说站。
- 验证方式：逐站手动打开公开首页、作品详情、目录或正文页面；不自动搜索、遍历、爬取站点或请求页面外链。仅观察公开页面可见结构，不登录、不绕过VIP/付费/验证码。
- 20个主要样本：
  1. 起点中文网（qidian.com）：公开页面可访问但本次页面读取未返回可读正文文本。
  2. 纵横中文网（book.zongheng.com / read.zongheng.com）：作品详情页与章节页；章节正文区域夹有分段遮挡/“看全文”提示，另有目录、上一章/下一章和阅读设置。
  3. 晋江文学城（jjwxc.net / m.jjwxc.net）：PC作品页含作品元数据和章节入口；WAP作品页列章节，WAP章节页可见长正文及下一章/目录/设置。PC页面显示需启用JavaScript提示。
  4. 17K小说网（17k.com）：分类列表→作品详情→章节页；章节页包含书名/作者/章节元数据、正文、上一章/下一章、返回目录及页尾推荐区。
  5. 潇湘书院（xxsy.net）：公开搜索索引可见分类、排行和作品列表；本次直接打开页面未能读取。
  6. 黑岩网（heiyan.com）：章节路由为 `/book/{bookId}/{chapterId}`，正文以段落形式呈现，页头含站点导航和账户/登录区。
  7. 番茄小说（fanqienovel.com）：公开索引可见榜单、最近更新和书库；直接页面显示需启用JavaScript，本次无法取得可供结构分析的完整页面文本。
  8. 刺猬猫（ciweimao.com）：独立 `/chapter/{id}` 章节页；正文、上一章/目录/下一章和VIP购买提示同页出现。
  9. 创世中文网（chuangshi.qq.com）：首页分类导航、作品卡片、简介及榜单结构。
  10. 塔读小说（tadu.com）：首页含男频/女频/书库/排行、搜索框、主编推荐及作品简介。
  11. 七猫中文网/梧桐中文网（wtzw.com）：章节页含正文、章节目录列表和评论区；VIP章节显示阅读限制提示。
  12. 磨铁中文网（motie.cc）：章节页含上一章/目录/下一章；正文标记为第(1/3)页，呈现分段章节结构。
  13. 69书吧（69shuba.com）：作品详情页展示作者、分类、字数、目录；正文使用 `/txt/{bookId}/{chapterId}` 路由。
  14. 四月天小说网（4yt.net）：章节页含书名/作者/章节字数、正文、上一章/目录/下一章；VIP章节显示剩余段落受限提示。
  15. QQ阅读（book.qq.com）：作品详情页含作品信息、目录、最新章节，并在详情页展示首章内容片段；章节阅读链接独立。
  16. 七猫免费小说（qimao.com）：作品详情页含元数据、简介、目录入口，并将首章正文直接嵌在详情页后部，属于详情/正文混合结构。
  17. 网文欣阅/小说网（xs.cn / m.xs.cn）：移动端作品页含作品元数据、简介和首章正文；目录另有独立章节列表页。
  18. 来看中文网（laikan.com）：本次首页直接读取无可读行；公开索引可见书库及作品列表。
  19. 逸云书院（yynovel.laikan.com）：公开首页/书库索引显示分类、排行和作品列表；帮助页描述章节末端自动加载下一章的连续阅读方式。
  20. 锦文小说网（jw.laikan.com）：公开章节 URL 可检索；本次页面读取未返回可读正文文本。
- 5个小型中文小说站：
  21. 笔趣阁（biquuge.com）：章节页使用 `/{category}/{bookId}/{chapterId}.html` 风格，正文段落与上一章/目录/下一章同页。
  22. 笔趣阁（biquche.com）：章节页使用 `/book/{bookId}/{chapterId}.html` 风格；本次样本正文仍显示“正在手打中”占位，不能算正文提取通过。
  23. 笔趣阁小说网（jiubiquge.com）：章节页含 `第(1/3)页` 分页标记、正文和上一章/目录/下一章。
  24. 笔趣阁（biquge1000.com）：章节页采用数字目录路径，正文为连续段落，页头含分类导航、返回目录及章节导航。
  25. 言情小说吧/80电子书（txt808.cc）：作品页为TXT下载元数据页，显示作者、状态、分类和文件大小；不是可直接在线提取的章节正文页。
- 本轮观察到的结构类别：PC/WAP双页面；章节独立路由；作品详情/正文混合；目录嵌在章节页；目录独立分页；章节正文分页(1/n)；VIP截断/提示；JavaScript页面壳；连续滚动/自动加载说明；TXT下载元数据页；正文尚在手打的占位页。
- 结果边界：15个样本页面可见章节正文或正文片段；其余样本属于首页/目录/详情可见、JavaScript/读取限制、VIP受限、正文占位或TXT下载元数据等情况。上述仅为公开网页结构预检，不是App真实WebView DOM捕获、PPRule自动生成、规则保存或阅读时生效验证。搜索摘要和网页文本视图不等同于原始HTML/实时DOM。
- 本轮没有修改生产代码或测试代码；没有运行 Kotlin/JUnit、Gradle/Android、真实WebView→PPRule→Canvas。未访问停用服务器，不修改原版APK/DEX/原始数据/workflow，不触发CI；总项目完成清单验证状态未改。
- 下一编号117：基于中文站点已观察到的页面结构继续检查当前分析器的识别边界；只有取得可复现的真实DOM样本并完成App运行链验证后，才可把站点标记为自动净化通过。

---

# 第五类专属编号115｜直达章节正文质量门槛与作品级规则隔离（2027-01-01）

- 基于 main `3c9108a560b84b4c4b95860f923c6032e4391e6d`，承接 #114。
- 正文跨页验证门槛统一提高到候选发现门槛（至少160字符）；仅单段且文本不足双倍门槛的薄容器不通过，继续检查链接文本比例与导航/推荐/广告区域排除规则。
- NovelStella 两段 slug 路由按作品 slug 隔离规则命名空间；日期型 WordPress 章节按去除末尾章节编号的系列 slug 隔离。standalone 页面参与跨页验证时，两个样本必须都通过 DOM 语义识别且规则 key 相同；跨作品或混合普通页/standalone 页拒绝互验。
- 新增分析器跨作品/薄正文回归、Robolectric 存储隔离回归和生产链契约源码。源码静态检查完成；Kotlin/JUnit、Robolectric、Gradle/Android 构建和真实 WebView→PPRule→Canvas 均 NOT RUN。
- Web/WAP 与 Legado JS/raw-response 两条链保持独立；只分析用户主动打开的当前 DOM，不访问外链或自动探索网站。未访问停用服务器/外部站点，未修改原版 APK/DEX/原始数据/workflow，未触发 CI。下一编号116。

---

# 第五类专属编号114｜独立章节 DOM 识别回调线程与回归契约修复（2027-01-01）

- 基于 main `30f8affaf1e0f0daba6ef47b6fe65481b6b3be7a`，承接 #113。
- 追踪 `BaseViewModel.execute` 与 `io.legado.app.help.coroutine.Coroutine`：execute 工作块在 `Dispatchers.IO` 执行，`onSuccess/onError` 默认经 `executeContext=Dispatchers.Main` 分发。
- #113 的 `inspectBadcatWapStandaloneChapter` 曾在 IO 工作块内部直接调用 `onResult`；Activity 回调会读取 WebView/Activity 生命周期、更新标题栏并启动 Reader Activity，构成后台线程触碰 UI 的缺陷。
- 修复：分析结果仍在 IO 线程计算；成功/失败通知改走 `onSuccess/onError` 的 Main 回调。分析异常按未识别处理；不改变 DOM 识别门槛、URL/Host 门禁或旧选书身份隔离。
- 修复 #113 生产链契约测试中遗留的旧作品名回退断言；新增回归契约锁定识别回调不在 IO 工作块直接执行。
- 只更新第五类任务记录、quick-start 和净化证据；未修改总项目完成清单的验证记录。Kotlin/JUnit、Gradle/Android 构建、真实 WebView→Canvas 未运行；未触发 CI，提交使用 `[skip ci]`。未访问外部网站/停用服务器，不修改原版 APK/DEX/原始数据/workflow。

---

# 第五类专属编号113｜特殊直达章节页的有界 DOM 语义识别（2027-01-01）

- 基于 main `25bc5796561f37536cf2b36d25bb43ca1bf9dbf3`。只在用户主动打开的当前 HTTP(S) 页面 DOM 上识别；不自动搜索、遍历或请求页面链接。20个常见站点与5个小站仍只是开发/测试样本。
- 独立章节识别要求现有正文候选质量门槛通过，并同时满足明确页面语义。
- NovelStella 类仅接受两段 slug 路径、带 breadcrumb 语义的同 Host `/novel/{bookSlug}` 面包屑、有效 h1 和合格正文；作品名只从该精确面包屑提取。
- Katalepsis 类仅接受年月日路径、h1 末尾章节编号（如 `1.1`）、同 Host “Next Chapter/下一章”链接和合格正文。普通日期博客、无作品面包屑的 slug 页面、短目录页不通过。
- 文档长度、DOM 元素数、链接数均有界；只分析当前已捕获 HTML，不跟随链接。
- WebView 不再在 DOM 读取前因旧 selected context 不匹配而丢弃页面；改在 ViewModel IO 上下文分析当前 DOM。识别成功才进入独立章节 PPRule→安全正文提取→Canvas；失败时不继承旧作品身份。无 selected 上下文时可回退原详情页解析。
- 新增正负向分析器回归源码及生产链契约源码。本轮未运行 Kotlin/JUnit、Gradle/Android 构建、真实 WebView 或 Canvas 端到端；未访问外部网站/停用服务器，未修改原版 APK/DEX/原始数据/workflow，未触发 CI。

---

# 第五类专属编号112｜25个外部小说站点结构预检及直达章节路由缺口登记（2027-01-01）

- 基于 main `18a5a2cedbe0be5ce1259e869a77d60b3f6e9ac2`。按用户要求选取20个常见站点与5个小站做手动样本预检；只打开明确样本页面，不自动搜索/遍历/爬取站点，不恢复 App 内自动探索器。停用服务器未访问。
- 首页入口尝试25/25；17个返回可读页面文本，8个未取得可读页面正文（包括页面无可读行或工具无法访问），不能把它们算成净化通过。
- 20个常见站点样本：起点（首页无可读行）、晋江（可读，但页面提示需启用 JavaScript）、纵横（首页可读；本次跟随的入口落到征文活动页而非小说）、番茄（页面返回启用 JavaScript 提示）、七猫（可读，进入作品页并观察到章节正文与目录控件）、17K（不可访问）、飞卢（首页可读，作品链接目标不可访问）、SF轻小说（可读，作品页有章节入口/章节预览且样本标为VIP）、刺猬猫（不可访问）、长佩（不可访问）、书旗（不可访问）、起点女生网（无可读行）、潇湘书院（不可访问）、逐浪（首页可读，作品页无可读正文）、来看（无可读行）、毛豆文学（作品详情列出5章并成功读取章节正文）、笔趣阁456（跳转到英文站点版本，不能视为原中文站验证通过）、新长城文学网（首页可读，所跟随链接为文章页，不能直接认定小说章节）、好心情原创文学（书目→作品详情17章→独立章节正文）、听雨中文网（首页可读，未取得明确章节样本）。
- 5个小站样本：Aluna（目录→作品详情→独立章节阅读页，样本只有1章）；SweetNovel（分类/筛选页→独立章节正文）；LitArchive（作品页显示22章→独立章节正文）；NovelStella（作品详情显示28章表格目录→独立章节正文）；Katalepsis（目录页→WordPress文章式章节页，带“Next Chapter”导航）。
- 结构观察：本次深入到作品/章节页的样本至少覆盖七种不同呈现：目录表格、列表目录、单章作品、章节正文直接嵌在作品详情页、独立 reader 路由、query 参数 chapter 路由、WordPress 日期路径文章。外部网页文本提取只能确认页面结构线索，不等于 App WebView 的原始 DOM 或 Kotlin 净化器运行结果。
- 明确发现两个直达章节路由缺口：NovelStella 章节 URL 为作品 slug/章节 slug 的两段路径；Katalepsis 使用 `/YYYY/MM/DD/slug` 文章路径，标题带 `1.1` 且正文前后有“Next Chapter”。二者均不含当前 `isExplicitChapterUrl` 所要求的 chapter/read/reader/episode 路径段、章节查询参数或 chapter 前缀文件名。若从已解析目录进入，现有会话精确 URL allowlist 可承接；若用户直接打开该章节且没有目录会话，当前 URL-only 独立章节入口不会识别它们。
- 下一项 #113：在用户主动打开的当前 DOM 上增加有界、低误判的章节页语义识别（至少覆盖“作品详情面包屑 + 长正文”与“日期路径 + 章节编号标题 + Next Chapter 导航”两类样本）；保留 selected context 不串书、同 Host、正文候选质量与两页验证门槛。不得因 URL 不明而遍历站点或抓取其他链接。
- 验证边界：本轮是外部网页结构预检，不是 App 实际净化验证。未运行 Kotlin/JUnit、Gradle/Android 构建、真实 WebView、PPRule 自动生成/持久化或 Canvas；未修改源码、原版 APK/DEX/原始数据/workflow；未访问停用服务器；未触发 CI。25个样本中不可读/错误类型页面保持“未验证”，不得计为通过。

---

# 第五类专属编号111｜目录候选按解析后章节 URL 去重并与原版 TransList 对齐（2027-01-01）

- 基于 main `ac607c1a62b3a4a0caa238011c9e2d62cd96e98c`。继续第五类小说 WAP PPRule DOM 学习器；用户主动打开网页后才分析当前 DOM，20+5 站仅为外部结构验证样本，不恢复自动探索器。Web/WAP 搜索链与 Legado JS/raw-response 书源链保持独立。
- 对照原版 DEX 证据和当前 `BadcatWapPageParser.parseNovelToc`：生产目录解析先将 href 相对当前页面解析为绝对 HTTP(S) URL，再按该 URL 首次出现去重；目录候选学习器此前却按原始 href 字符串去重，验证阶段也按原始 href 去重。
- 这会使重复入口（例如相同章节分别以相对路径、重复路径和绝对 URL 出现）被计为多个章节；相同原始 href 的重复节点还会导致候选 XPath 的选中节点数大于候选计数，从而拒绝本可用的目录规则。候选发现/跨页验证与实际解析链因此出现语义偏差。
- 新增统一的安全章节 URL 解析函数，候选发现、短目录信号校验、XPath 命中计数和双详情页验证均以解析后的绝对 URL 为唯一键；保留 HTTP(S)、无凭据、同 Host、排除详情页自身与纯片段跳转等现有边界。生产目录解析行为不变。
- 新增回归样本：同一章节重复 href、相对/绝对地址混用时，候选仍按3个不同章节计数，并能通过两个不同详情页的同 Host 验证；扩展解析器 fixture 确认相对/绝对形式重复时仍保留第一次出现的章节标题。
- 本轮只做源码审查和回归源码修改；未运行 Kotlin/JUnit、Gradle/Android 构建或真实 WebView→PPRule→Canvas；未访问外部小说网站/停用服务器，未修改原版 APK/DEX/原始数据/workflow，未触发 CI。未将未运行测试记为通过。

---

# 第五类专属编号110｜厘清同章多页正文边界并清理未接线分页辅助代码（2027-01-01）

- 基于 main `c6cb2a7ec909553a8cf83b497cfb5af7ddfe78ee`。按第五类小说净化范围执行；用户主动打开页面后才处理当前 DOM，20+5 站只作外部验证样本；不访问任何小说网站或停用服务器，不恢复自动探索器。Web/WAP 与 Legado JS/raw-response 两条链保持独立。
- 追踪 `WebViewActivity.captureBadcatWapPage` → `WebViewModel.parseBadcatWapChapter` → `CssChapterContentParser.parseRenderedContent` → `BadcatWapPageSessionRegistry` → `BadcatWapReaderActivity` 的实际生产调用链：当前每个章节只把当前已捕获 HTML 解析成一份 `ChapterContent` 并交给 Canvas；相邻章节另由 Canvas 阅读器按 TOC 精确 URL 请求。没有生产调用方抓取同一章节的续页，也没有生产调用方调用分页合并器。
- 发现旧 `BadcatWapChapterPagination` 虽注释声称识别 `rel=next`，实现实际上只看“下一页/next page”等可见标签，未读取 `rel` 属性；其 `findNextPageUrl` 与 `merge` 均未接入生产流程。不能将该测试辅助代码当成已经支持的分页能力。
- 删除未接线的续页发现/正文合并实现及其测试；将仍在生产使用的同源 URL 校验提取为 `BadcatWapChapterUrlPolicy`，保留 HTTP(S)、无凭据、同 scheme/Host/有效端口约束。此项不增加网络请求、不改变章节内容、不把“下一章”拼进当前章节。
- 单章节 Canvas 边界复核：直达章节只创建一个章节的临时会话；上一章/下一章因索引为0且也是最后一章而禁用。缺少/过期会话、章节不在允许列表、正文未解析、投影或 Canvas 布局不支持时，均走明确的不可用提示；旧 WebView 阅读回退仍不存在。
- 原版小说 PPRule 的 `nextPageRule` / `pageJs` 语义与 URL/Referer/cookie 规则没有足够证据，故不猜测、不新增同章续页抓取。若以后取得明确的同章分页证据及可复用请求上下文，再单独实现有界、同源、循环检测的续页链。
- 新增 URL origin policy 与生产链/单章节失败边界回归源码；这些源码测试尚未运行。未运行 Gradle/JUnit/Android 构建或真实 WebView→PPRule→Canvas；未访问外部网站/服务器，未修改原版 APK/DEX/原始数据/workflow，未触发 CI。提交使用 `[skip ci]`。

---

# 第五类专属编号109｜收紧直达章节 URL 信号并阻止同 Host 旧作品身份串用（2027-01-01）

- 基于 main `f5fa0aba1e3a17f5e3ef1075f25729f63bfd6a9e`。继续遵守用户主动打开页面后才分析当前 DOM、20+5 网站仅外部测试样本、无自动网站探索入口、Web/WAP 与 Legado JS/raw-response 两链独立的边界。
- 复核编号108发现：仅凭 Host 相同就把旧 selected 作品名/作者用作直达章节页身份兜底，仍可能把同一小说站内另一部作品的章节错误归入旧作品。Host 相同只证明站点相同，不证明作品身份相同。
- 修复为只有当前 URL 精确匹配 selected targetUrl/detailUrl 时才允许复用该搜索选书的书名/作者；非精确关联的独立章节页不继承旧选书身份，使用当前章节页标题推断章节名。已知目录会话仍通过精确章节 URL 关联。
- 同时移除过宽的裸 `/content/` 路径段章节信号，避免把网站帮助/条款等普通 content 页面仅凭路径误当章节；保留 chapter/read/reader/episode 路径和 chapterId 等明确查询参数/章节文件名信号，并新增负向回归样本。
- 更新生产链契约和原版净化证据记录。Kotlin/JUnit、Gradle/Android 构建、真实 WebView→PPRule→Canvas 未运行；未触发 CI，提交使用 `[skip ci]`。不访问停用服务器或外部网站，不修改原版 APK/DEX/原始数据/workflow。
- 下一步 #110：继续检查页面正文多页语义和单章节 Canvas 的可观测失败边界；不推测原版小说 PPRule 未证实的 nextPageRule/pageJs 行为。

---

# 第五类专属编号108｜修复直达章节页被旧选书上下文拦截与误绑定（2027-01-01）

- 基于 main `f931f8a1c278a36df62eb83b10e30d8860024801`。按用户最新边界继续第五类小说净化：只在用户主动打开网页后检查当前 DOM；20+5 网站仅作外部结构验证样本，不作为应用种子；Web/WAP 搜索链与 Legado JS/raw-response 书源链独立。
- 复核编号107生产调用链发现两个实际缺口：WebViewModel 使用 `BadcatWapRuleCandidateAnalyzer` 却缺少 import；WebViewActivity 无条件回退 `selected?.detailUrl`，并在 selected 上下文不匹配时直接拒绝页面捕获，导致用户从已选作品页面主动打开同 Host 章节页时，独立章节入口不可达或被旧作品上下文误绑定。
- 修复捕获门禁：普通非章节页面仍受已选作品上下文限制；显式章节 URL 可通过捕获门禁。仅当当前 URL 精确匹配 selected target/detail URL 时才复用该选书详情 URL；已知目录章节仍优先按会话精确 URL 关联。其余显式章节 URL 使用当前章节 URL 自身作为独立会话 key，不继承旧详情会话。
- 对同一 selected Host 的显式章节页，允许将已选择作品名/作者作为身份兜底；跨 Host 或无关页面不继承旧选书身份。章节标题仍优先从当前 DOM 的 h1/h2/title 推断。补齐 ViewModel analyzer import。
- 新增生产链源码契约，锁定显式章节 URL 绕过旧选书阻断、独立会话 key、精确详情上下文绑定和同 Host 身份兜底。
- Kotlin/JUnit、Gradle/Android 构建、真实 WebView→PPRule→Canvas 仍未运行；未触发 CI，提交使用 `[skip ci]`。不访问停用服务器或外部网站，不修改原版 APK/DEX/原始数据及 workflow。
- 后续 #109 应继续检查生成规则学习对直达章节页的跨章节验证样本是否足够，并核对 Canvas 阅读器单章节会话行为；不以源码契约替代设备验收。

---

# 第五类专属编号107｜无详情会话的直达章节页识别与 Canvas 交接（2027-01-01）

- 基于 main `46bbce1d0b03e48ae6b3eacd971ba6403ac7548c`。继续按第五类既定边界：用户主动打开网页后检查当前 DOM；不自动搜站、不遍历网站、不内置20站种子。Web 搜索/WAP 链与 Legado JS/raw-response 书源链保持独立。
- 修复直达章节缺口：原流程只有在当前 URL 已存在于已解析详情页 TOC 会话时才调用 `parseBadcatWapChapter`；用户直接打开章节链接、没有此前详情页会话时，页面会被当成详情页解析，正文不会进入 Canvas。
- 增加严格的显式章节 URL 信号（chapter/chapters/read/reader/episode/content 路径段、chapterId 等查询参数或带章节前缀的编号文件名）。仅有长文本不构成章节信号，避免把长简介/评论页直接当正文。
- 对符合显式路由信号的无会话页面，复用当前 Host 小说 PPRule contentRule → 已验证生成正文规则 → 当前页候选试用/跨页验证链；安全 HTML 仍经 `extractSafeNovelContentHtml` 和 `CssChapterContentParser`，创建只含当前章节的临时会话后进入现有 Canvas Activity。单页候选仍不持久化；不扩展为任意网页正文抓取。
- 新增 URL 路由、章节标题推断及 WebView→ViewModel→临时会话→Canvas 源码契约回归。测试、Gradle、Android 构建和真实 WebView 设备验收未运行；不能据此声称直达章节已在设备上通过。
- 未访问停用服务器或外部网站；未修改原版 APK/DEX/原始数据、workflow 或 CI。没有触发 CI，提交使用 `[skip ci]`。
- 仍有边界：不含强章节 URL 信号、Host 无可用静态/可学习正文候选、或 Canvas 不支持内容的页面会明确保持不可用；不做高风险的“长文本即正文”猜测。下一步应以用户提供的不同结构章节样本扩充路由信号并进行设备端到端验收。

---

# 第五类专属编号106｜恢复 jsoup 祖先顺序，修复所有自动 XPath 候选生成（2027-01-01）

- 承接编号105，基于 main 459b3cd94d4fa99b2cd43d6048c2a75902eac1cd。按统一必读规则继续第五类，不触发 CI、不构建 APK、不访问停用服务器。
- 追查上一轮 #103 的 XPath 修复：#103 将 element.parents().asReversed() 改成 element.parents()，理由是误判 jsoup 返回文档顺序。复核 jsoup 官方 API 文档确认恰好相反：Element.parents() 返回从最近父元素开始（closest first），见 https://jsoup.org/apidocs/org/jsoup/nodes/Element 。因此原改动会让 absoluteXPath 的第一个节点变成最近祖先，而非 html；紧接着 path.first().normalName() != html 就返回 null。该函数被正文、目录、书名、作者候选共同使用，故会使所有自动候选学习失效；这是对 #103 误修复的明确纠正。
- 修复：恢复 element.parents().asReversed()，并在实现旁注明 jsoup closest-first 顺序，保证绝对 XPath 从 /html[1]/... 根到叶构造。
- 回归加固：新增 assertRootedXPath；正文候选、目录候选（包括单章节入口和表格目录）、书名候选、作者候选测试均要求 XPath 以 /html[1]/ 开始。此前测试只检查 XPath 包含目标 tag/结尾，未发现错误根路径。
- 静态复核调用面：discoverContentCandidates、discoverTocCandidates、discoverIdentityCandidates 均调用 absoluteXPath；生产链由对应学习器消费这些候选。修复不改变单页候选仅试用、双详情页验证后持久化、安全 Host、DOM/候选上限、Web/WAP 与 Legado 独立等边界。
- 验证状态：源码和测试断言已更新并提交；未运行 Kotlin/JUnit（当前环境只有 Java，无 Gradle、无仓库工作树/Gradle wrapper）、未构建 Android、未进行 WebView 设备验收；本轮没有用户授权启动 CI，因此使用 [skip ci]，未启动/重跑 workflow。不得将源码静态复核描述为测试通过。
- 未访问停用服务器、未访问或修改原版 APK/DEX/原始数据、未修改 workflow；未改写总必读清单中的验证记录。下一编号107。

---

# 第五类专属编号105｜补齐表格目录与查询参数章节路由识别（2027-01-01）

- 承接编号104，基于 main e85318e0cf0b4981714da08f9281a88a8c8efdbb。重新读取总必读规则、五大类边界、quick-start、第五类登记和原版净化证据；本次只推进第五类 WAP PPRule DOM 学习器。
- 对新增5个小站继续逐页核验：Aluna 的作品详情页只有一个 Start reading 入口，章节页说明正文从 PDF 抽取并以 Page 1…Page 24 组织；SweetNovel 的作品详情/章节页具有章节链接、音频控件与单章正文；LitArchive 详情页展示25章目录并有独立 /books/{slug}/{id}/1 章节路径；NovelStella 的作品详情页以表格目录展示章节，章节地址包含 chapterId、novelId 查询参数；Katalepsis 是 WordPress 目录页链接到独立文章章节，章节页通过 Next/Next Chapter 导航。以上均为公开网页结构检查，不是 Android WebView/App 运行结果。
- 新增结构覆盖缺口：TOC_CONTAINER_TAGS 原先未枚举 table；NovelStella 类表格目录可能只能依赖祖先 div 的偶然包裹结构。短目录显式章节判断也只检查 path，未识别 NovelStella 的 chapterId 查询路由。
- 修复：把 table 纳入有界 TOC 容器扫描；短目录的章节信号识别增加 chapterId/chapter_id/chapter/episodeId/episode_id/ep 查询参数；同步修正 verifyTocCandidate 的注释，使其不再声称所有目录至少3章。安全 Host、URL 规范化、DOM/候选上限、双详情页验证与单页不持久化边界不变。
- 新增两项 JVM 回归源码：表格章节目录发现；基于 chapterId 查询参数的单入口章节识别及双详情页验证。
- 验证边界：本轮公开网页结构检查完成；Kotlin/JUnit 源码未运行，Gradle/Android 构建及真实 WebView→PPRule→Canvas 端到端未运行。没有完整本地 Gradle/Android/ADB 工作树；本轮不触发 CI、不修改 workflow、不构建 APK。
- 未访问停用服务器，未修改原版 APK/DEX/原始数据。下一编号106。

---

# 第五类专属编号104｜20+5跨站网页样本预检与单章节目录候选兼容修复（2027-01-01）

- 按用户要求，以历史20站样本为基准新增5个结构不同的小型/独立小说网站。历史20站列表从旧版 WebViewActivity.DEFAULT_WAP_CRAWL_ENTRY_URLS 的只读历史提交恢复；它们只作为外部测试样本，不回到 App 菜单/内置入口。
- 原20站：起点 https://www.qidian.com/；晋江 https://www.jjwxc.net/；纵横 https://www.zongheng.com/；番茄 https://fanqienovel.com/；七猫 https://www.qimao.com/；17K https://www.17k.com/；飞卢 https://www.faloo.com/；SF轻小说 https://book.sfacg.com/；刺猬猫 https://www.ciweimao.com/；长佩 https://www.changpei.com/；书旗 https://www.shuqi.com/；起点女生网 https://www.qdmm.com/；潇湘书院 https://www.xxsy.net/；逐浪 https://www.zhulang.com/；来看 https://www.laikan.com/；毛豆文学 https://maodouwenxue.com/；笔趣阁456 https://www.biquge456.com/；新长城文学网 https://www.xccwx.com/；好心情原创文学 https://www.goodmood.asia/novels；听雨中文网 https://www.tingyuzw.com/。
- 新增5站：Aluna https://aluna.ink/（作品正文以 PDF 提取分页文本呈现，目录仅1个阅读入口）；SweetNovel https://www.sweet-novel.net/（独立章节阅读页、音频/阅读控件，作品页显示50章但初始展示部分目录）；LitArchive https://www.litarchive.com/（书籍详情页列出22章，章节正文为常规段落）；NovelStella https://novelstella.com/（7章表格/列表式目录，章节路由携带 chapterId/novelId 查询参数）；Katalepsis https://katalepsis.net/（WordPress 长篇连载，独立目录页链接多个章节文章，章节页有前后章导航）。
- 本轮对25个入口均进行了公开网页读取尝试。原20站中13站首页能返回可读文本；7站（起点、刺猬猫、长佩、书旗、起点女生、潇湘、来看）本次读取工具没有返回可用正文/报错，不能据此断言 Android WebView 也不可访问。晋江提示需启用 JavaScript，番茄返回需启用 JavaScript 的页面。对可读取站点继续抽查了详情/目录/章节结构：七猫、17K、SF轻小说、逐浪、毛豆、笔趣阁456、好心情、听雨、新长城等；其中 SF 章节受 VIP 限制，笔趣阁456当前呈目录聚合页，新长城抽到的是文学文章而非小说章节，飞卢详情页本次网页读取失败。以上均是公开网页结构预检，不是 App 运行结果。
- 五个新增站均能读取到至少一个作品详情/章节样本：Aluna 单章节分页文本；SweetNovel 自定义章节阅读器；LitArchive 书籍详情+章节页；NovelStella 查询参数章节路由；Katalepsis WordPress 目录+文章章节。样本只用于结构观察，没有复制或保存正文内容。
- 源码复核发现 Aluna 这类单章节作品无法进入原目录学习：discoverTocCandidates 与 verifyTocCandidate 原先均要求至少3个同 Host 章节链接；即使正文页面本身可读，也无法建立包含该章节 URL 的会话，后续章节页因此不能走 parseBadcatWapChapter。这是源码可证的兼容缺口，尚不是 Android 实机失败记录。
- 已修复目录候选边界：1–2个链接的短目录仅在链接标题/目标路径包含明确阅读或章节信号时才可成为候选；跨页验证仍按两个不同详情 URL、同一 Host 执行，单页候选仍仅供当前页试用，不会提前持久化。增加“单章节阅读入口可发现并跨页验证”及“普通单链接不得误识别为目录”两项回归测试。
- 验证状态严格区分：公开网页结构预检完成；Kotlin/JUnit 回归源码已补但未运行；真实 App WebView→PPRule 自动生成/应用→Canvas 端到端未运行。当前环境没有完整 Android/Gradle/ADB 工作树，本轮按用户要求不触发 CI；不得宣称25站或新增5站已在 App 中通过。
- 未访问停用服务器，未修改原版 APK/DEX/原始数据，未启动或重跑 CI。下一编号105。

---

# 第五类专属编号103｜纠正为用户打开网页后的自动正文识别与净化（2027-01-01）

- 纠正编号102的需求理解：应用不应主动寻找、遍历或探索小说网站。用户在应用内主动打开网站，脚本才检查当前网页；20个小说网站是开发阶段由测试方选择的跨站兼容样本，不是产品内置入口或爬虫种子。
- 删除 WebView 菜单中的“小说网站自动探索/停止探索”、20个默认站点列表、隐藏 WebView crawler 容器及其多站爬虫控制器、robots/BFS 自动遍历实现和专属爬虫测试；保留用户实际阅读链路需要的正文分页、PPRule 学习器、生成规则存储、章节会话及原生 Canvas 阅读器。
- WebView 主文档完成后，对普通 HTTP(S) 网页也自动捕获当前 DOM；不再要求 EXTRA_BADCAT_WAP_SEARCH 或先从搜索桥接选择书籍。详情页继续进入现有书名/作者/目录识别与 PPRule 学习流程；用户从已识别目录打开章节时，通过有界会话按章节 URL 找回详情上下文，再进入正文净化和 Canvas。
- 维持文档 generation、当前 URL、Activity 生命周期、DOM 大小限制和最多5次退避重试，旧页面回调不得污染新页面。Legado JS/raw-response 书源解析链保持独立。
- 修复 XPath 候选分析器生成绝对路径时错误反转 Jsoup parents() 文档顺序的问题；这会导致正文、目录、书名和作者候选均无法得到 XPath，是当前10个候选分析器测试失败的共同根因。
- 增加生产链源码契约，验证普通网页自动捕获、章节 URL 会话关联及产品不再包含网站探索菜单/默认站点入口。20站真实验证仍属于外部验收任务，未在本次修改中访问网站。
- 本次按用户授权提交 main，但明确不触发 CI、不重跑 workflow；未访问停用服务器，未修改原版 APK/DEX/原始数据。当前无本地 Gradle/Android SDK 工作树，源码修改未经过本地编译、JUnit 或真实 Android WebView 验收，不能标记为已通过。
- 下一编号104。

---

# 第五类专属编号102｜第二次第一层 CI 编译阻塞修复记录（2027-01-01）

- 第一层运行 #650（commit 8d83505）已通过 integration-contract 主源码编译，但在 compileTestKotlin 阶段失败，app JVM 测试仍未开始。
- 失败点为 BadcatWapRuleCandidateAnalyzerTest.kt 的字符串模板“第$"+"it章”：Kotlin 将其解析为未定义标识符 it章。本次改为显式模板表达式“第${it}章”。
- 上一次修正的候选分析器换行/回车字符字面量已通过主源码编译；本次只修复测试源码中的模板歧义。提交后再运行一次第一层唯一 workflow，仍不启动第二层或网站外部访问。

---

# 第五类专属编号102｜第一层 CI 编译阻塞修复记录（2027-01-01）

- 首次第一层运行 #649（commit d2312a1）在 integration-contract 的 Kotlin 编译阶段失败，尚未运行 app JVM 单元测试。
- 失败点是既有 BadcatWapRuleCandidateAnalyzer.kt 将换行/回车字符写成了双重转义字符字面量，Kotlin 报 Unsupported escape sequence；本次修正为合法的 '\\n' / '\\r' 字符转义。
- 同步修正 WAP 生产链源码契约测试，使其检查可取消解析上下文 parseContext，以及章节分页实际页面 URL pageUrl；原测试仍断言旧参数，若不更新会在 app 测试阶段误报。
- 本次只提交一次后续修正，触发第一层唯一 workflow 重新验证；不启动第二层，不访问小说网站或停用服务器。后续结果以新提交 SHA 的 workflow 为准。

---

# 第五类专属编号 102｜恢复并接入有界自动多网站小说探索（2027-01-01）

- 以当前 main 的 569dcd4 为基线，重新审查历史分支的自动探索实现后，将缺失的功能适配回 main；没有把历史分支直接覆盖到当前源码。
- 新增入口驱动自动探索：默认提供20个小说网站首页作为种子；用户只需给网站入口，应用通过独立 WebView 自动发现站内链接、详情页、目录页和章节页，不要求人工枚举详情/目录/章节样本，也不按站点硬编码 XPath。
- 每站使用独立会话并顺序运行；默认每站最多120页、深度3、15分钟、至少2秒请求间隔、单页 DOM 4 MiB、每页最多300个发现链接；批次最多50个入口。精确 origin allowlist、重定向门禁、robots.txt 策略、TLS 失败关闭、取消和资源释放均保留。
- 自动发现的详情/目录/正文页接入现有 WAP WebViewModel → PPRule 静态规则/候选学习/双页验证 → Canvas 会话链；原始 DOM 只在当前回调内存中传递，不持久化。Legado JS/raw-response 书源链不调用该学习器。
- 仅对明确的同源“下一页”章节链接做章节正文拼接；“下一章”不当作同章分页。没有增加小说目录多响应分页，也没有把漫画/视频分页语义混入小说。
- 修复历史 Android session factory 的重复命名参数；robots 响应与 DOM 抓取增加大小上限；主框架跨 origin 请求在加载前拦截；爬虫 User-Agent 与 robots policy token 对齐。ViewModel 解析器接收爬虫 Job，停止批次时取消中的解析/学习不再继续交付结果。
- 新增 BFS/页数上限、robots 失败关闭、跨 origin 重定向、页面分类、显式 Host allowlist、多站会话隔离/失败继续、章节下一页同源门禁与生产接线契约测试。
- 本地 Gradle/JUnit/Android 构建未运行（当前执行环境没有完整工程工作树、Gradle/Android SDK/ADB）；本提交命中第一层唯一 workflow 的 app/src/main/** 与 app/src/test/** push 路径，提交后按精确 SHA 跟踪第一层结果。第二层 API28/API35/Room API35 未启动。
- 本轮未访问任何小说网站或停用项目服务器；没有修改原版 APK/DEX/原始数据或 CI workflow。真实 Android WebView 自动探索与 Canvas 阅读生效仍未完成实测，不能将源码/CI 结果冒充20站通过。
- 下一编号103。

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
# 第五类专属编号 99｜小说目录分页需求的原版语义边界与证据门槛（2026-12-31）

- 复核当前 WAP 目录生产链：`BadcatWapPageParser.parseNovelToc()` 对当前 `SourceDocument` 执行小说 `listRule` XPath，按 XPath 顺序提取元素的直接 `href` 与文本，安全解析 URL 并去重；`BadcatWapPageSessionRegistry` 保存的是已解析章节 URL 快照，不会自动抓取目录下一页。
- 原版 DEX/方法级证据登记确认：恢复的小说 `TransEngine.transList/transContent` 语义是当前响应的静态 `pageRule`。DEX 中出现 `nextPageRule`、`pageJs` 等字段名，不等于小说 `transList` 消费这些字段；目前没有足够证据将其解释为小说目录多响应分页。
- 因此本编号不添加推测性的目录分页器，不把漫画/视频分页语义移植到小说，也不改变现有静态单响应解析。只有取得原版小说调用点/规则样本明确证明目录分页语义，才考虑新增独立适配。
- 当前真实缺口改为证据与兼容验收：补充不同网站的详情页 DOM/目录链接样本、异步加载时序和设备 WebView→Canvas 记录；明确区分“单响应目录不完整”“动态脚本稍后补齐”“真实多响应目录分页”，分别判断，不以网页搜索工具抽取结果代替 Android WebView 原始 DOM。
- 本编号仅更新第五类专属任务登记，不修改生产代码、原版 APK/DEX/原始数据或 CI workflow；未访问停用服务器或外部网站。测试、Gradle、构建、CI 均 NOT RUN。下一步按证据补齐后再决定是否实现目录分页。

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

- 修复编号89的 XPath 字符串模板与导航标记处理；Host 归一化与离线 PPRule 目录保持同一边界：HTTP(S)、拒绝凭据/非法端口、IDN 转 ASCII、仅按 Host 匹配且不把端口纳入键。
- 扩展 DOM 分析器：正文容器候选与详情页目录链接候选分开分析；目录候选排除导航/登录/站内跳转/片段锚点，只接受同 Host 安全章节链接。DOM 节点、文档长度和候选 XPath 执行次数均有上限。
- 新增应用私有已验证规则覆盖层：正文规则须由两个不同章节页验证；目录规则须由两个不同详情页验证。只持久化 XPath、置信度、样本 URL、版本、验证状态和时间，不持久化 DOM/正文 HTML；失效规则可删除并重新学习。
- WAP WebView→Canvas 生产链优先使用原版静态 PPRule；静态目录缺失/未产出章节时才尝试已验证目录覆盖；静态正文规则提取失败时才回退到已验证/新学习正文规则。Legado JS/raw-response 书源链保持独立，不调用此 WAP DOM 学习器。
- 新增 integration-contract 分析器回归源码和 app Robolectric 覆盖层回归源码；按“先完善完再验证”要求，本编号所有测试均 NOT RUN，未派发 CI。编号89既有 Run #648 的 Kotlin 编译问题已纳入修复，需在后续完整功能完成后统一验证。
- 书名沿用静态 `bookNameRule` 或 WAP 导航桥接书名；作者优先静态 `authorRule`，缺失时回退桥接 `author`。独立书名/作者 XPath 规则候选生成尚未实现。真实 Android WebView→Canvas 端到端验收及 API28/API35/Room API35 第二层验收仍未完成。不能标记第五类自动规则生成全量完成。
- 未访问停用服务器或外部网站；未修改原版 APK/DEX/原始数据；未修改 CI workflow。下一编号91。

# 第五类专属编号 89｜WAP 正文 DOM 候选 XPath 自动发现与多页验证基础（2026-12-31）

- 新增离线 WAP 正文候选发现器：从真实捕获 DOM 中对 article/main/section/div 候选进行正文长度、段落密度、链接文本密度与导航/推荐/广告区域排除评分，生成现有 XPath 规则模型可执行的绝对 XPath 候选。
- 规则只有在同一安全 HTTP(S) Host 的至少两份页面样本上均唯一命中、正文足够且链接密度受限，才可通过候选验证；单页或跨 Host 样本不能通过。
- 这是自动生成规则的离线核心第一步，尚未接入 WebView 自动触发、书名/作者/目录生成、持久化覆盖层或阅读时激活；不得标记完整自动生成闭环。Legado JS 书源链不调用此 WAP DOM 分析器。
- 新增 integration-contract 单元测试，待第一层唯一 push CI 实际验收；第二层 API28/API35 与 Room API35 不启动。未访问停用服务器；未修改原版 APK/DEX/原始数据或 workflow。下一编号90。


## 2027-01-02｜第五类 #149：修复 PPRule formatter Kotlin 调用语法

- 第一层 #664 与 WebView E2E #13 均在 `HtmlFormatter.kt:68` 因 `ensureLeadingParagraphIndent` 被放在 `formatKeepMedia(...)` 右括号外而 Kotlin 语法失败；两条任务均未进入测试执行。
- 已将命名参数移入 `formatKeepMedia(...)` 参数列表，保留 PPRule 专用首段缩进逻辑；现有 `HtmlFormatterTest` 覆盖首段缩进、注释边界、块分隔和锚点偏移。
- 新 SHA 的第一层及 WebView E2E 结果必须以 Actions 实际报告为准；源码修复不代表测试通过。未访问停用服务器/外站，未修改原版 APK/DEX/原始数据或 workflow。


## 2027-01-02｜第五类 #152：校准本地归档 URI 持久化源码契约

- 第一层 Run #672（SHA `ab81dd102ce22274c09a8a23d14112b135880ad8`）的 1883 项 App JVM 测试中仅 1 项失败：`SourceChapterLocalBookContractTest.archiveImportsPersistSourceAndCanRestoreIntoPrivateStorage` 第 50 行仍断言旧的直接调用 `book.persistArchiveUri(archiveCopyUri)`。
- 生产实现已将 archive URI 持久化作为 `commitLocalBookImport` 的 `persistArchiveUri` 回调注入，并在 Room 事务内通过 `archiveUri?.let { persistArchiveUri(book, it) }` 执行；原断言未跟随该事务抽象，属于测试契约过期，不是生产归档映射缺失。
- 回归现检查默认回调确实调用 `target.persistArchiveUri(resolved)`，并检查事务内调用点；保留归档 staging、AtomicFile 发布、Book/TOC/URI 事务顺序及恢复路径断言。未删除/跳过测试，未改生产实现。
- 新提交将自动触发第一层 CI；只有新 SHA 的完整 JUnit 报告可确认修复结果。未启动第二层八类验收、未修改 workflow、未访问停用服务器或原版 APK/DEX/原始数据。


## 2027-01-02｜第五类 #153：修复 API 28 TextPaint wordSpacing 兼容性

- WebView E2E #21（SHA `0db37b07ace8753da90eaa781e3732bdfc9ca870`）已通过 KVM 权限步骤、Gradle、instrumentation 编译及 API 28 APK 安装/启动，随后唯一测试因 `NoSuchMethodError: TextPaint.getWordSpacing()` 崩溃。
- 根因：`LegadoPageTextPaintMetrics` 对 `TextPaint.wordSpacing` 的 getter/setter 使用 API 26 guard；API 28 系统没有该方法。将读取和恢复统一改为 `Build.VERSION.SDK_INT >= 29`，API 28 返回/保留 null；不改变 API 29+ 的字距行为。
- 新提交将自动重新运行第一层 CI 和第五类 WebView E2E；以 API 28/API 35 instrumentation 结果确认，不以编译成功代替运行时通过。


---

# 第五类专属编号 166｜允许 17K 已观测到的 canonical Host 重定向（2027-01-02）

- 复核 run `53226436900`（SHA `56182e6707ca60483a327b55a609e8d70a0fae0f`）完整日志：KVM 硬件加速、Gradle、Android instrumentation 编译、API28 APK 安装和测试启动均成功；唯一失败发生在真实站点交接 URL 断言。请求 `https://www.17k.com/chapter/3690410/50802388.html`，WebView 最终交接 `https://h5.17k.com/chapter/3690410/50802388.html`。API35 因 API28 失败被跳过。
- 根因是测试将“同 Host”错误等同于“同站点章节身份”。17K 的公开章节入口会从 `www.17k.com` canonical redirect 到 `h5.17k.com`；两个地址保持 HTTPS 与相同章节 path。之前 #165 对查询参数的放宽没有覆盖这一合法 Host 变化。
- 修正只作用于真实 17K instrumentation 断言：精确允许 `www.17k.com → h5.17k.com`，或 Host 不变；仍要求 HTTPS、相同有效端口和相同 path。加入正向 canonical redirect、同 Host 及错误 Host/路径/HTTP 负向回归。**不修改生产 URL policy**：章节 DOM 的实际 pageUrl 与当前交接 chapterUrl 仍由 `BadcatWapChapterUrlPolicy` 执行严格同源校验；PPRule 仍按实际响应 Host 选择，未扩大 Host allowlist。
- 本次失败在第一章 Canvas handoff URL 检查阶段，第二章未打开；正文提取长度/标题、推荐区排除、跨章 XPath 验证、规则持久化尚未获得本次真实站点证据。当前 App 级真实站点通过数仍为 0。
- 仅修改 Android instrumentation 测试与第五类 quick-start/专属登记；不修改 workflow、生产解析器、Legado 书源链或原版 APK/DEX/原始数据。未访问停用服务器，未绕过登录/VIP/验证码。新 SHA 的 WebView E2E 自动触发后，必须分别核对 API28/API35 的真实结果；不启动第二层八类验收。
- 下一编号 167。


---

# 第五类专属编号 167｜诊断 17K 未触发 Canvas 的真实 WebView 状态（2027-01-02）

- run `53227178998`（SHA `acc44160258c86be3225729631ab486ed8eddb0e`）完成后，API28 真实站点用例等待 90 秒未发现 `BadcatWapReaderActivity`。SDK、KVM、Gradle、instrumentation 编译成功；API28 三项中两项通过；API35 被跳过。
- 该失败发生在 Canvas Activity 监测断言处，早于章节交接 URL、正文内容长度、推荐区排除、第二章验证及规则持久化断言。不能推断为 Host 问题（该断言已修正），也不能据此推断为反爬。
- #167 在 Activity 未启动时读取当前生产 WebView DOM 快照，记录最终 URL、document.title、document.readyState、正文文本长度/前 1200 字符和 HTML 长度；只改 instrumentation 失败诊断与本专属登记，不改变生产行为和验收门槛。
- 下一步根据 DOM 快照判断：页面未完成加载/被替换、正文为空或挑战页、章节正文已加载但识别未触发、解析失败。不得以弱化正文识别/Canvas 门槛来换取通过。
- 当前真实站点通过数 0；API35 未执行；未访问停用服务器或私有 API，未登录/绕过付费/VIP/验证码。
- 下一编号 168。
