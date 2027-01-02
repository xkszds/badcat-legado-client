# 第五类专属编号 193｜修复 JSON 目录回归、RE 分页夹具及 WebView 续页策略引用（2027-01-03，待 CI）

- 第一层 run 53331553697（SHA f41e683e275a41e44fa2e4361ed190dc68d925af）1437 项中 2 项失败。JSON TOC 回归只提供章节列表却未提供 bookName/fallbackBookName，生产解析器按契约拒绝缺少作品身份的目录；修正 fixture 增加 bookName。RE 分页回归把表达式误写入 pageRule，而生产适配器读取 nextPageRule；修正 fixture 使用 nextPageRule，保留实际 RE 提取断言。
- WebView E2E 编译日志发现 BadcatWapChapterUrlPolicy 未定义。将同源且同章续页 URL 校验收敛到 integration-contract 的 BadcatWapDynamicContent.isSameOriginSameChapterPage，并由生产 WebView 调用；继续拒绝跨 origin、跨章节路径和章节身份 query 变化。
- 旧 SHA 0c7b335119ba56b2aee8dfa7f991cdd7ed46593e 的 E2E 编译失败不是最新 SHA 的通过/失败证据；本次修复提交后重新核对同 SHA 第一层与 API28/API35 E2E。未降低断言、未跳过测试。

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
- #183 新增猫扑中文 opaque-slug 章节路由真实五章 WebView 样本，使用《寻宝师》第2–6章；该站存在排行/推荐侧栏，测试明确排除侧栏噪声。样本待 API28/API35 验证，未登记通过。
- #184 API35 真实 WebView 证据显示猫扑首章 URL 的页面标题带“（第1页）”，生产候选最大正文长度仅815字符，故未完成 Canvas handoff；这属于同章分页样本，不能把该页作为完整章节。17K 详情页可见第四卷五个目标章节，但静态目录解析快照未返回目标标题，导致失败发生在正文解析前。
- #184 为多卷目录增加仅当前快照使用的保守候选扩展，必须是同 Host、至少3条、候选数量大于静态结果且所有标题符合章节标题白名单；不直接持久化候选 XPath，跨页验证门槛不变。SPA/AJAX/JSON-only/同章分页完整聚合仍未实现。
- #183 将听雨中文网样本重新分类为同章多页结构：实测第3章标题为(1/2)，导航“下一页”指向同章续页；保留数字章节路由的保守识别，但不再将其作为五个独立章节的正向验收样本。新增回归要求“下一页”不能替代“下一章”，该站当前未达到五章完整验收。
- #183 将17K详情/目录样本改为《在枫吟》第四卷第1–5章，章节链接来自公开目录；原 #182 的《仙尊重生我妈卖鱼供我复读》详情页仅列出两章，不能用于五章验收；最初选择的《在枫吟》第二卷第3章仅864字，也低于每章1,000字符门槛，因此改为第四卷五章（公开标注字数1,883、1,719、4,132、8,588、2,899）。
- #181 新增听雨中文网《经久》第 2–6 章五个连续页面的生产 WebView → PPRule → Canvas 验证，目标 URL 为 /info/51258/1.html 至 /5.html；仅为待验证样本，不能提前登记通过。
- #180 第一层 run 53295935991（SHA aa489a6a9a26664a9babb367ac219305dd9ea129）失败于一条新增回归断言：测试误把作品详情 /novel/example 当作 NovelStella 章节路径；#181 改为实际章节路径 /example/chapter-one，修正测试预期，不改生产逻辑。
- #180 第五类 run 53295936139：API28 的 7 项 instrumentation 全部通过；API35 的 7 项中 6 项通过（知途、逐浪、好心情、契约测试等），17K 第五章因正文片段包含 Canvas 尚不支持的嵌入控件/不安全链接而被生产安全检查以 UNSUPPORTED_RULE 拒绝，故该样本未持久化规则。不能降低安全门槛或登记该轮 17K 双端通过。
- #181 将 17K 样本改为从真实详情目录动态选取《仙尊重生我妈卖鱼供我复读》第 31–35 章（书号 3688893），不再硬编码可能含嵌入控件的旧章节；测试先通过生产 WebView 解析详情/目录，再依目录链接打开连续五章。安全拒绝逻辑保持不变。
## 2027-01-02 | #181 听雨中文网 /info/{bookId}/{chapterIndex}.html 章节路由扩展（待 CI）

- 听雨中文网公开目录《经久》显示连续章节列表；站点采用 /info/{bookId}/{chapterIndex}.html 章节路径。另有该站其他作品的章节分段页 (1/2)、(2/2) 公开索引证据，因此本轮先覆盖其数字章节路由，不把分页章节混为连续多章。
- 新增保守章节识别、按作品 ID 隔离规则键、章节标题/作品名推断，以及两页分析器回归；新增第 2–6 章五页生产 WebView E2E，待 API28/API35 实际结果。
- #180 第一层失败的 NovelStella 断言路径不符合真实章节 URL 形态，#181 改为 /{workSlug}/{chapterSlug}；未改生产 NovelStella 逻辑。
- 不提前登记听雨或好心情通过；不访问停用服务器/私有 API，不绕过登录/VIP/验证码，不启动第二层验收。

## 2027-01-02 | #180 修正好心情 query 章节路由的规则存储作用域（待 CI）

- #179 第一层 run 53295116527 在 integration-contract 1416 项中 1 项失败：好心情章节路由回归期望 Host 级 key，实际得到 www.goodmood.asia#content-work:novel。
- 根因是通用 /novel/{workSlug} 两段式路由分支把 /novel/chapter?id=... 的固定章节端点误当作作品 slug。#180 在通用作品路由前显式归类该 query endpoint 为 Host 级规则作用域，并保留真实作品 slug 路由的按作品隔离；补充回归断言。
- #179 第五类 E2E run 53295116505 instrumentation 编译成功，API28 当时仍在运行、API35 pending；不能据此登记好心情通过。#180 新 SHA 第一层与 API28/API35 E2E 结果待实际验证。
- 不改变真实站点五章正文、标题、排噪、XPath 跨页、规则持久化和 Canvas handoff 门槛；不访问停用服务器/私有 API，不启动第二层验收。

## 2027-01-02 | #179 增加好心情原创文学五章真实 WebView 验证（待 CI）

- #178 第一层 run 53291781479 成功；第五类 run 53291781505 的 API28 与 API35 两个真实 emulator step 均成功，每端 instrumentation 6 项测试、0 失败、0 跳过。
- #178 三个网站的连续五章测试在 API28/API35 均通过：17K、知途、逐浪。API35 17K 第五章有一次生产捕获空 DOM 快照，但新逻辑未删除既有 verified overlay；后续完整 DOM 与五页跨页验证均成功。
- #179 新增好心情原创文学只读历史档案《边陲野村》连续第 1–5 章。目录链接提供五个独立章节 ID：165765、165766、165779、165803、165837；首章公开页面可读并有独立章节标题、正文、上一章/下一章导航。其余四页须由新 SHA 的 Android WebView 运行确认，不用网页搜索文本替代 App 证据。
- 新测试继续要求每章至少 1,000 字符、五章至少 5,000 字符、标题匹配、档案/导航噪声排除、同 Host 五个不同章节 URL、生产 XPath 跨页验证、规则持久化及 Canvas handoff。新增单元回归验证 /novel/chapter?id= 路由及 Host 级存储作用域。
- 当前已通过的真实网站仍为 17K、知途、逐浪三站；好心情尚未通过。新 SHA 第一层与 API28/API35 E2E 待验证。无停用服务器/私有 API访问，无第二层验收，无原版 APK/DEX/原始数据改动。

## 2027-01-02 | #177 逐浪标题兼容与 17K 提取失败诊断（待 CI）

- 第五类 run 53281606434（SHA 64d73bd7100af8cae9173e121978bdd18c6fe417）API28/API35 均实际执行，每端 6 项测试中 2 项失败。逐浪页面 readyState=complete，正文候选约 2,433 字符、44 段、链接比例约 0.25%，但页面没有 H1，只有通用作品 H2；章节名在 document.title 的“第1章 涿县之人”前缀中。生产独立章节识别因 H1 强制条件拒绝 handoff。
- 17K API28 在第 5 章、API35 在第 4 章后已验证 XPath overlay 为空。API35 日志显示原 XPath 对当前 WebView DOM 仍 Success(true)，候选列表仍有同 XPath；stored-rule extraction 失败后 fallback 候选成功提取。仅凭这些信息不能把原因归为 XPath 漂移，#177 增加安全失败原因诊断。
- 知途 API35 连续五章测试通过；API28 尚需独立核实。三站均未满足 API28/API35 双端完整五章验收，不能登记通过。

## 2027-01-02 | #176 知途正式章节入口修正与 17K/逐浪失败诊断（待 CI）

#175 第一轮结果：
- 第一层 CI run 53278868041（SHA 541d3013a64ef463a5241fe18e06ac8fca3e46d7）成功。
- 第五类 E2E run 53278937955 API28/API35 均执行，两个 API 均失败。逐浪页面 /636313/16869.html readyState=complete、title 为“第1章 涿县之人”，但未启动 Canvas；17K 在 API35 第4章、API28 第5章后读取不到 verified XPath；知途旧 stories 子域页面进入 chrome-error://chromewebdata/。
- 这轮不把逐浪“加载完成”记为正文提取成功，也不把 17K 两章/前三章部分运行记为五章通过。

知途当前公开阅读入口核验：
- 当前正式入口为 https://www.knowpaths.com/works/{work}/chapters/{chapter}/。作品《苍山血脉》第 1–5 章公开页面可读，目录标记免费；页面结构为作品 h1、编号章节 h2、独立正文和章节导航。旧 stories.knowpaths.com/read 路由不再用于 E2E。
- #176 增加正式路由的 DOM 后置章节识别、按作品 slug 隔离规则、章节标题/书名提取优先级和单元回归。正式章节识别仍要求正文候选及同作品下一章导航。单元 fixture 为第二章补齐第三章导航目标；该正式 URL 本身包含 chapters 路径标记，因此显式章节 URL 契约预期为 true，DOM 后置识别继续验证正文候选和同作品导航。

诊断：
- 无 Canvas handoff 时输出 heading、章节导航 href、URL/DOM 识别结果及候选摘要；不记录正文或完整 DOM。
- 每个已 handoff 章节输出已存 XPath、上一 verified XPath 对当前页的单页安全检查结果、当前候选 XPath/长度/段落/链接比例，以区分 17K 的容器漂移、噪声门槛拒绝或候选缺失。
- 逐浪不放宽数字路由识别、正文候选质量或章节导航要求；根据新 DOM 诊断决定最小修复。
- 正文量验收门槛调整为每章至少 1,000 字符、连续五章合计至少 5,000 字符，防止短片段被误算为完整章节提取。
- 本轮提交前不宣称任何新增站点通过。新 SHA 的第一层、API28、API35 结果待真实 Actions 验证。

## 2027-01-02 | #175 扩大真实中文小说网站与连续章节覆盖（待 CI）

本轮将原先 17K 单站两章测试扩展为 3 个独立网站、每站连续 5 章，共 15 个真实章节页面/设备：

- **17K：** 《监控里多了一个我》第 1–5 章，章节 ID 50802388、50802389、50802392、50802394、50802396。公开目录和章节页均可访问，页面结构含独立章节标题、正文及编辑推荐区。
- **知途：** 《心的力量》第 2–6 章，URL query chapter=85..89&story=75。页面有中英双语导航、阅读布局控件、章节目录和独立正文区；测试必须保留 chapter query。
- **逐浪：** 《穿越之乱世雄风》第 1–5 章，章节 ID 16869、17521、18877、20794、21641，目录将这些章节标记为免费。页面使用 /{bookId}/{chapterId}.html 数字路由及上一章/下一章导航；此前的显式章节 URL 识别未覆盖这种路径，因此增加 DOM 后置独立章节识别和单元回归；数字 URL 本身不会直接触发章节解析。
- 每站分别运行；每章正文不少于 500 字符、标题非空；只在两章跨页验证后保存规则；首章候选 XPath 还必须在整组五章 DOM 上稳定验证。每章都必须走生产 Canvas handoff。
- 本记录不预判网站通过。待 API 28、API 35 的 GitHub Actions 运行和日志/证据包完成后再登记实际结果。

## 2027-01-02｜#174 修复 WAP 正文学习在空 DOM 重试时丢失待验证样本

第五类 E2E #33（run `53274707878`，SHA `135a4b9999e81cf59e8c496324857db71608c9f6`）API28 与 API35 两个真实 WebView step 均执行并失败于真实 17K verified content XPath 持久化断言；编译及其他两项测试通过。API35 artifact 的最终 DOM 诊断显示首章、第二章均存在相同正文 XPath，置信度均为 1.0，生产跨页验证返回 true。静态检查发现 observeChapterSample 会在同 URL 或第二 URL 的空候选快照中删除之前缓存的有效候选，可能导致 WebView 有限重试期间丢失首章样本。#174 保留空快照前的最后有效样本，仍要求不同 URL、同 Host 和生产跨页验证成功后才持久化；增加 Robolectric 回归覆盖瞬时空 DOM 重试。后续 SHA 9fa442e7f5b947119335ccd6a4e9b7fa6b9d55fd 的第五类 E2E #34（run 53276347574）API28/API35 均执行且成功，第一层 #682（run 53276347631）成功；这确认 #174 回归与原 17K 双章测试在 Actions 模拟器上通过，不代表本 #175 新增站点已通过。

## 2027-01-02｜恢复最低支持 Android API 28

用户撤回最低 API 提升至29的决定。app/build.gradle.kts 的 minSdk 恢复为28，compileSdk / targetSdk 仍为36；第五类 WebView E2E 与第二类 reader instrumentation 矩阵恢复为 API28/API35。TextPaint.wordSpacing 仍只在 API29+ 读写，API28使用默认字距，不调用不存在的方法。新 SHA 的第一层与 WebView E2E 结果待实际核验，不提前记为通过。

## 2027-01-02｜API28 TextPaint wordSpacing 兼容边界

API 28 平台的 `TextPaint` 不提供 `getWordSpacing()` / `setWordSpacing()`；API 29 才提供该原生属性。阅读器所有生产调用点统一以 `SDK_INT >= 29` 作为读写/比较门槛。API 28 保留阅读器支持并使用系统默认字距；API 29+ 继续原生 CSS `word-spacing`。这不是提高应用最低 API，也不改变 API28/API35 测试矩阵。API29 专项测试仅在 API29+执行，API28完整 reader instrumentation仍应执行。此记录描述兼容策略与源码修复，不代表CI或真实设备验收已通过。

# Badcat 1.5.0.5 original purification: DEX evidence and integration boundary

## Reference inputs

- Original APK: 坏坏猫_1.5.0.5.apk
- Companion DEX archive: com.hhm.verticalsearch.zip
- The APK and DEX archive are read-only reference inputs. Do not patch, resign, overwrite, or bypass native/signature checks.

## Directly observed DEX symbols and strings

A raw string-table scan of the companion DEX archive found the following symbols.

### Web/ad-blocking path

- ADBlockUtils
- AdBlockPresenter
- AdMarkDao
- AdMarkHttpApi
- AdMarkService
- SettingAdBlockActivity
- handleAdBlock, handleAdMark, handleInjectAdBlock
- getAdBlockJsInject, key_ad_block_js_inject, key_is_ad_block, mIsAdBlock, splashAdBlock
- Endpoint path strings: adMark/issued and adMark/report

These are static symbol/string observations. They suggest a web ad-filtering path involving injected JavaScript and a separate ad-mark reporting/rule service. They do not reveal the full request schema, response semantics, injection timing, or DOM behavior.

### sens.Pp.PPRule rule container

The DEX string table contains protobuf field-name constants for:

- chapterIsReverse
- nextPageRule
- pageJs
- pageJsForSingleHtml
- pageRule
- ruleType
- videoEpisodeRule
- videoPathRule

Related strings include transcode/ppRule and ppRuleVer.

These names indicate page/chapter pagination and video/episode rule data. They must not be treated as ordinary novel-body replacement rules without method-level evidence.

### sens.AdMark protobuf family

The DEX contains generated message names including:

- AdMarkIssuedRequest, AdMarkIssuedResponse
- AdMarkReportRequest, AdMarkReportResponse
- AdMarkItem, AdMarkRuleItem

Field-name strings include markItems, markRules, isFilter, isBlock, host, and urlPattern in the broader generated protobuf pool. The exact owning message for each field still needs to be confirmed from generated descriptors or decompiled methods.

## Integration boundary

Keep these rule domains independent:

| Domain | Input | Required adapter |
|---|---|---|
| Legado text replacement | Chapter title/body text | CatalogLegadoBookTextReplacement |
| Badcat WebView ad filtering | WebView URL/DOM/script | A separately verified JS-injection adapter |
| Badcat ad marks | URL/host/mark metadata | A separately verified AdMark repository and matcher |
| Badcat page/catalog/video rules | Page HTML, chapter lists, video metadata | A separately verified PPRule adapter |

Do not merge PPRule or AdMarkRuleItem into Legado ReplaceRule JSON. Do not silently disable the original ad-block toggle when importing Legado text rules.

## Current implementation status

- Legado rule JSON import/export and local persistence: implemented.
- Legado title/body scope selection: implemented.
- Literal replacement: implemented.
- Bounded Java/Kotlin regex replacement: implemented with timeout detection; timed-out rules are disabled in the local catalog.
- JavaScript @js replacement expressions: bounded Rhino execution is wired with result/book/chapter context and per-rule helper state (log, logType, get, put, MD5, digest and HMAC). This is a limited host, not full upstream RegexJsExtensions/JsEncodeUtils compatibility; Chinese conversion and symmetric/asymmetric crypto helpers are not yet ported.
- Development-only rule manager screen: implemented; it is not the original Badcat settings UI.
- Original Badcat WebView JS injection and AdMark service are not fully ported. PPRule has a packaged offline catalog/Host selector, ordinary-Legado novel detail/TOC/body hooks, and a partial WAP novel click-through → Host PPRule → Canvas path. The WAP path is not full original parity; JS-source raw-response handoff and remaining verified rule semantics are still incomplete.
- Original Badcat UI/resource reconstruction: not yet integrated into the host app.

## Next verification tasks

1. Obtain method-level disassembly/decompilation for ADBlockUtils, AdBlockPresenter, AdMarkService, AdMarkHttpApi, and SettingAdBlockActivity.
2. Trace where getAdBlockJsInject, handleInjectAdBlock, handleAdMark, and transcode/ppRule are called.
3. Decode the protobuf descriptors for PPRule and AdMarkRuleItem to establish field ownership, types, and defaults.
4. Identify whether adMark/issued and adMark/report use public service contracts or app-private authenticated APIs. Do not copy private credentials or bypass access controls.
5. Implement each verified domain behind a separate interface and test against captured, user-authorized fixtures.
6. Rebuild the original purification settings/reader affordances only after the relevant layouts and event handlers are verified.

## Safety and accuracy

This document records string-table evidence only. It does not claim the original purification algorithm has been recovered, nor that the current Legado text replacement engine reproduces Badcat's ad filtering.


## Method-level DEX verification (2026-11-17)

The companion DEX archive was materialized read-only and the standard DEX method tables/code items were inspected for the relevant classes. This adds method-level evidence beyond the earlier string-table inventory; it is still not a complete source decompilation.

### Confirmed WebView ad-block flow

- `SettingAdBlockActivity.initView()` reads the persisted Boolean preference `key_is_ad_block` and applies it to the ad-block toggle.
- The setting screen is titled “广告过滤”. Its empty-state text says “没有已标识的广告 / 可在网页中长按进行标记”, confirming that the list is a user-managed set of marked ads, not a generic text-replacement list.
- `CustomWebChromeClient.onPageFinish()` calls `handleAdBlock()`.
- `CustomWebChromeClient.handleAdBlock()` calls `WebViewInjectHelper.initWebViewGetAdUrlPatternList()`; the callback path ultimately passes the retrieved URL-pattern list into the helper that removes ad elements from the WebView.
- `CustomWebChromeClient.onReceivedTitle()` conditionally calls `handleInjectAdBlock()`. That method reads `key_ad_block_js_inject` and, when non-empty, passes the stored JavaScript to `loadJS()`, which uses WebView JavaScript evaluation / URL loading.
- `WebViewInjectHelper.initWebViewGetAdUrlPatternList()` first checks the local ad-pattern repository. If it has no patterns, it calls the WebView JavaScript bridge handler `getInfoFromJS` and persists the returned pattern list.
- `WebViewInjectHelper.handleAdMark()` deserializes a `JsAdMarkInfo`, asks the user to confirm “确定标记该广告？”, then stores the mark and invokes the WebView callback that removes the selected ad.

### Confirmed AdMark data flow

- The issued response carries a JavaScript injection string (`adBlockJsInject`), a version, and `markItems`.
- Each `AdMarkItem` has a `host` and a list of `AdMarkRuleItem` records.
- Each `AdMarkRuleItem` has a `urlPattern` and repeated `markRules` string values. The host code converts these into local `DbAdMark` records; matching uses the URL pattern and the mark-rule data to identify a URL position/pattern.
- A separate report response path exists. This confirms that original marked-ad handling has local persistence plus service synchronization; it must not be silently replaced by Legado text rules.

### Confirmed PPRule schema boundary

The generated protobuf message `sens.Pp.PPRule` has typed fields for:

- `ruleType` (integer)
- `pageRule`
- `nextPageRule`
- `pageJs`
- `pageJsForSingleHtml`
- `chapterIsReverse` (Boolean)
- `videoPathRule`
- `videoEpisodeRule`

This is a page / pagination / chapter / video rule container. It is a distinct rule domain from AdMark and from Legado chapter-text replacement. Its field names alone do not establish the exact runtime semantics of every rule type.

### Implementation consequences

1. Keep three independent adapters: WebView injected ad filtering, AdMark URL/DOM marking, and PPRule page/catalog/video processing.
2. Keep the original on/off preference separate from Legado replacement-rule enablement.
3. Implement local, user-owned ad-mark CRUD and a safe WebView adapter before attempting any optional service synchronization.
4. Do not hard-code or recreate the original private service endpoints/protocols from symbols alone. Any network integration requires a documented, authorized service contract.
5. The current project still lacks the complete original WebView injection script and AdMark matching/removal implementation. The PPRule decoder, packaged catalog, Host routing, and partial ordinary-Legado detail/body/TOC hooks are present, but the original webpage/WAP click-through path and PPRule JS/pagination/URL semantics are not fully restored.


## Shared Legado + Badcat integration progress

The Android host now exposes a shared purification coordinator from the same
factory that builds the Legado reading engine. The two domains remain separate
inside that shared lifecycle:

- Legado source requests continue through the shared bounded HTTP gateway,
  per-source Rhino runtime, and source-isolated persistent CookieJar.
- Legado chapter title/body replacement continues through
  CatalogLegadoBookTextReplacement and the Legado replacement-rule catalog.
- Badcat WebView ad filtering has its own persisted original-style toggle
  (key_is_ad_block) and bounded injection-script setting
  (key_ad_block_js_inject). The reader WebView lifecycle calls the adapter
  after the current document finishes loading; JavaScript stays disabled unless
  the toggle is on and a non-empty bounded script is present.
- Badcat AdMark records have a separate app-private catalog with local
  upsert/remove/import/export. host, urlPattern and markRules are preserved
  as distinct fields. The current safe lookup uses exact host matching plus the verified numeric URL-pattern matcher.

This is integration plumbing, not a completed port of the original purifier.
The original injected script has not been recovered; markRules-to-DOM selector
application and deletion callback semantics remain incomplete; no original
issue/report service is called; the current reader only has a verified injection hook and
local AdMark storage. The local coordinator can select AdMark records by exact host and the verified
urlPattern algorithm, but markRules are not yet applied to remove DOM nodes.
The app must not claim full original Badcat ad filtering until the original
matcher and callback contract are recovered and validated against authorized
fixtures.

Regression coverage added for toggle-gated injection selection, exact-host
AdMark lookup, invalid record rejection and preservation of opaque rule data.


### Additional AdMark matcher verification

Inspection of the original DbAdMark and AdMarkPresenter methods established:

- DbAdMark stores host, id, isServer, markRule, updateTime, urlPattern and version.
- A DbAdMark created from JsAdMarkInfo derives host from the supplied URL using URI.getHost(), and preserves markRule and urlPattern.
- Each server AdMarkRuleItem's markRules strings are expanded into individual DbAdMark records sharing that item's host and urlPattern.
- The original URL matcher parses urlPattern as a JSON array of integers, joins the values with "/" and uses Pattern.matcher(url).find().

The app-side BadcatAdMarkItem keeps the grouped protobuf shape for import/export,
and its safe matcher now applies the verified JSON-integer-array pattern against
the URL after exact host matching. markRules remain opaque and are not executed
as CSS or JavaScript until their precise DOM contract is recovered.


### WebView bridge callback contract (2026-11-17, read-only DEX recheck)

The original APK and companion DEX ZIP were re-opened read-only from the user's Library. SHA-256 values observed in the analysis container:

- Original APK `坏坏猫_1.5.0.5.apk`: `fb35e9e4c876e5cb99e00f7010a40c2f060d20b2aa392500983862ab7e91ff33`
- Companion `com.hhm.verticalsearch.zip`: `f747fa1c684ef568e3da1d857dbebdcbb7687e2db4c58a4390282948f5681d10`

Additional method-level observations from the business DEX:

- `WebViewInjectHelper.registerWebViewHandler()` registers a JavaScript bridge handler named `adMark`.
- `WebViewInjectHelper.handleAdMark()` deserializes the incoming payload as `JsAdMarkInfo`, rejects an empty `markRule`, asks the user to confirm “确定标记该广告？”, and then calls the AdMark presenter to persist the mark.
- On successful save, the callback wraps that one `markRule` string in a one-element JSON array, serializes it, and calls `callWebViewOnDeleteAd()`.
- `callWebViewOnDeleteAd()` invokes the WebView bridge handler named `onDeleteAd` with that serialized JSON string. The app-side code confirms the callback name and payload shape; it does not reveal the page-side DOM-removal implementation.
- `initWebViewGetAdUrlPatternList()` first reads the local URL-pattern list. If empty, it calls the WebView bridge handler `getInfoFromJS` with an empty argument, parses the returned JSON string as a list of strings, persists the list, and passes it to the callback.
- The existing client model now exposes a helper that builds the verified one-item JSON payload for each stored mark rule. This helper does not call JavaScript or remove DOM nodes.

Implementation boundary remains unchanged: the client still lacks the original page-side `onDeleteAd` implementation and the full `getInfoFromJS` page script. Do not substitute guessed CSS selectors, `querySelector` deletion, or a fabricated JavaScript snippet. A faithful deletion adapter requires an authorized page-script fixture or further verified source evidence.


## AdBlock / AdMark additional reverse-engineering evidence (2026-12-29)

The original APK and companion DEX were inspected read-only. This section separates the browser-search purification bundle from the independent WebView ad-blocking and ad-marking paths.

### WAP search-result purification bundle

- `assets/js.proto` is a protobuf `JsScriptResponse` containing version, a roughly 405 KB `scriptCode` webpack bundle, a signature, and a small `bookDetailScript`.
- The bundle contains Baidu, 360/so.com, Sogou, and Shenma injectors. It observes dynamic search results (including MutationObserver/XHR paths), extracts host/title/author/latest-chapter fields, filters against supported WAP novel/comic/video host lists, and returns selected book information through the WebViewJavascriptBridge `onBookInfo` handler.
- This bundle is for browser search-result purification/aggregation. It is not the chapter-body PPRule XPath engine and is not the AdBlock JS delivered in AdMark issued responses.

### Independent WebView AdBlock path

- `CustomWebChromeClient.onPageFinish()` invokes `handleAdBlock()`, which delegates to `WebViewInjectHelper.initWebViewGetAdUrlPatternList()`.
- The helper first consults local persisted URL patterns. When no local list exists, it asks the page bridge handler `getInfoFromJS`, parses the returned JSON string list, persists it, and passes the patterns to the page-side removal helper.
- `CustomWebChromeClient.onReceivedTitle()` may invoke `handleInjectAdBlock()`. That path reads `key_ad_block_js_inject` and injects the stored script through `loadJS()`.
- The injected script preference and the WAP search bundle are separate inputs with separate responsibilities.

### AdMark issued/report and page callback

- `AdMarkIssuedResponse` carries status/message/version, grouped `markItems`, and `adBlockJsInject`. Each item groups by host; each rule item carries `urlPattern` and repeated `markRules`.
- The original URL-pattern matcher parses the JSON integer array, joins values with `/`, and searches the URL. This does not establish that `markRules` are CSS selectors.
- The page bridge registers `adMark`. The native handler validates the `JsAdMarkInfo`, asks for confirmation, persists a local `DbAdMark`, and reports it through the AdMark presenter/service path. After a successful save, it serializes the single mark rule as a one-element JSON array and invokes page handler `onDeleteAd`.
- The native DEX confirms the bridge names and payload shape, but the complete page-side `onDeleteAd` DOM deletion implementation and `getInfoFromJS` script are not recovered. Do not invent selectors or JavaScript behavior.

### Current integration boundary

The app has separate toggle/script preferences, a Badcat WebView purification adapter, local AdMark records, and a verified URL-pattern matcher. After reader WebView retirement (second-category tasks 818–820), this adapter remains for non-reader WebView consumers only; it is not part of the Canvas chapter rendering path. JSBridge queue transport, issued/report API contract and authentication, page-side scripts, confirmation UI, DOM deletion callback, and real host-level end-to-end acceptance remain incomplete.

Keep three domains separate: WAP search-result purification; WebView AdBlock URL-pattern/script filtering; and AdMark user marking/reporting/deletion. Legado ReplaceRule and fifth-category PPRule are not substitutes for these mechanisms.

This was a read-only reverse-engineering pass. No APK/DEX/original data was modified; no server was accessed; no build, test, CI, or APK validation was run.

## Method-level TOC integration evidence (2026-12-29)

- Original APK/DEX remain read-only reference inputs. The APK SHA-256 is `a62c16d99547854ff313f229649762f2d7898b4e2e0dc66574df4c43fa62480e`; companion DEX ZIP SHA-256 is `f747fa1c684ef568e3da1d857dbebdcbb7687e2db4c58a4390282948f5681d10`.
- Method-level static DEX inspection confirms `TransEngine.transList` resolves the host's PPConfigItem, reads `listRule`, then calls the `TransUtils` helper. The helper parses the raw page with Jsoup, evaluates the rule's XPath to Elements, iterates the Elements in returned order, reads direct `href` and `text()`, normalizes the URL, creates protobuf Chapter records, and de-duplicates. Two exceptional host fragments (`57mh.com`, `wuqimh`) enter a separate comparator sort path; do not generalize that special-case ordering to all hosts.
- `TransEngine.isListReverse(host)` reads `listRule.chapterIsReverse`. The recovered call sites are `com.reader.reader.control.a$4.run` (comic list) and `com.search.player.b.b$1.subscribe` (video list); the recovered novel `transList` caller does not call `isListReverse`. The seven novel catalog flags therefore do not prove that the original novel TOC pipeline reverses its list.
- In the Legado-source mode, the integration deliberately uses Badcat `listRule` only to select raw-HTML Elements, then passes those Elements to pinned Legado `AnalyzeRule` for the source's own chapter name/URL and VIP/pay/update-time/volume fields. Legado pagination, deduplication, source-order and book reverse settings remain authoritative. This is distinct from the original webpage-search path, which still needs its own Host-driven detail/TOC/body adapter.

## PPRule offline asset recovery (2026-12-29, read-only)

- Original APK copy `坏坏猫_1.5.0.5(2).apk`: SHA-256 `a62c16d99547854ff313f229649762f2d7898b4e2e0dc66574df4c43fa62480e`, 24,608,277 bytes. ZIP integrity check passed (3,177 entries, no CRC failure). Companion DEX ZIP SHA-256: `f747fa1c684ef568e3da1d857dbebdcbb7687e2db4c58a4390282948f5681d10`.
- Extracted original `assets/trans.proto`: 802,268 bytes, SHA-256 `670345711e927030cdad0d98082f73d17778fc6e40a708e74159abc5ca79ed3e`.
- Independent wire decode: 1,583 PPConfigItem records; dataType values 0/1/2 occur 1,425/83/75 times; all 1,583 hosts are non-empty and unique. Novel dataType 0 has 1,425 XPath list rules and 1,425 XPath content rules; bookName has 1,378 entries (1,372 XPath + 6 default-RE); author has 1,332 entries (917 XPath + 415 default-RE); seven novel list rules set chapterIsReverse; PC2WAP and WAP2PC strings occur 1,346 and 1,382 times respectively; no novel record enables isNotUseReferer.
- The DEX generated constants establish PPConfigItem field 4 = PC2WAP_RULE and field 5 = WAP2PC_RULE. RuleType constants are RE=0 and XPATH=1. The local decoder's field 4/5 mapping was corrected accordingly. Missing ruleType uses the protobuf default 0 (RE), which matters when counting author/book-name regex rules.
- The original Brotli asset `app/src/main/assets/pprule/trans.proto.br` is now packaged in the project (69,736 bytes; SHA-256 `501121cc2ef0b2c927b7f18da803ac3e62c21cd01abe7f23d08fb2056b4adffd`). `BadcatPpRuleCatalogStore` loads and verifies it through AssetManager and bounded Brotli/SHA-256 decoding; the immutable catalog contains 1,583 unique hosts.
- Production integration is partial: ordinary Legado `BookInfo` applies novel name/author rules to raw detail HTML; `BookContent` applies a supported XPath content rule to raw chapter HTML; `BookChapterList` applies a supported XPath listRule to raw TOC HTML nodes before existing Legado chapter-field rules. Unsupported/empty/failed rules fall back to Legado selectors. JS sources remain on their own JsSourceBook lifecycle.
- DEX call-chain recovery: `TransEngine.transList` resolves the Host rule then calls the obfuscated `TransUtils` list helper; that helper uses Jsoup XPath, reads each selected Element's `href` and `text()`, builds `sens.Base.Chapter`, and normalizes/deduplicates URLs. `isListReverse()` reads `listRule.chapterIsReverse`; its recovered call sites are comic/video paths, not the novel `transList` caller. Do not infer novel reverse semantics from the seven static catalog flags.
- Remaining gaps: original webpage/WAP click-through detail/TOC/body route; full host-specific TransUtils URL normalization and exceptional host sort parity; PPRule `pageJs`/`pageJsForSingleHtml`/`nextPageRule`; JS-source typed raw-HTML contract; exact URL conversion/Referer triggers; Canvas link anchors and UTF-16 source-map mapping. No claim of full PPRule parity.

## Original WAP WebViewJavascriptBridge transport and onBookInfo callback (2026-12-29)

The original APK and DEX were inspected read-only. This adds method-level transport evidence to the earlier WAP bundle analysis.

- `assets/WebViewJavascriptBridge.js` (5,530 bytes) uses a hidden iframe and the custom scheme `yy`. `_doSend()` appends a message to the JS queue and sets the iframe URL to `yy://__QUEUE_MESSAGE__/`. `_fetchQueue()` serializes and clears that queue, then sets the iframe URL to `yy://return/_fetchQueue/<encodeURIComponent(queueJson)>`.
- In the original DEX, `com.github.lzyzsd.jsbridge.BridgeWebView.flushMessageQueue()` calls `javascript:WebViewJavascriptBridge._fetchQueue();`. The bridge URL handler `com.github.lzyzsd.jsbridge.b.b(String)` checks the `yy://return/_fetchQueue/` prefix and extracts the queued payload. This confirms that the native side must intercept both the queue signal and the return URL; opening either as an external app is incorrect.
- `WebViewInjectHelper.registerWebViewHandler()` registers the exact handler name `onBookInfo`. The handler object forwards a String to `handleOnBookInfo(String)`; that method parses a `JsBookInfo` instance and stores it through `com.search.verticalsearch.search.b.a.b.a(JsBookInfo)`. The recovered model fields are `bookName` and `author`.
- The WAP bundle's click callback sends `JSON.stringify({bookName, author})` through `onBookInfo`, then independently assigns `location.href = data-hostUrl`. Native metadata capture therefore precedes target-page navigation; PPRule host selection must use the target page's final redirect URL, not the search page URL.
- The current repository's `WebViewActivity.CustomWebViewClient.shouldOverrideUrlLoading` handles HTTP(S), `legado`, and `yuedu`; all other schemes go through the external-app prompt. There is no `yy` queue handler or `onBookInfo` registration in the current app browser path. The repository tree also has no packaged copy of the original `js.proto` or `WebViewJavascriptBridge.js`.
- Integration boundary: the queue transport is shared WebView infrastructure, but handler domains remain independent. `onBookInfo` belongs to the WAP search→webpage context; AdBlock/AdMark handlers remain fourth-category functionality; PPRule remains the fifth-category Host-based page/catalog/content engine. None should be merged into Legado ReplaceRule.
- Status: evidence recovered; production bridge and WAP resource packaging are not implemented by this record. No tests/build/APK/CI were run; no workflow/server/original APK/DEX/data was modified.

## Native WAP JSBridge queue transport integration (2026-12-29)

- The non-reader `WebViewActivity` now has an opt-in bridge path gated by the internal `badcat_wap_search` intent extra. The packaged `WebViewJavascriptBridge.js` is a protocol-compatible copy reconstructed from the read-only APK asset; it is not injected into Legado source WebViews, CSS preview, or ordinary browser sessions.
- The WebView client consumes `yy://__QUEUE_MESSAGE__/`, invokes `WebViewJavascriptBridge._fetchQueue()`, then consumes `yy://return/_fetchQueue/<payload>`. Unknown/malformed `yy://` URLs are blocked in this opt-in mode instead of being externalized.
- The pure JVM `BadcatWapBridgeProtocol` accepts only the original `onBookInfo` message, with JSON-string data containing bounded `bookName` and optional `author`. It does not dispatch arbitrary page-supplied handler names or execute page code. Payload and message count are bounded.
- `WebViewModel` delegates to `BadcatWapNavigationContextTracker`, which binds selected metadata to the subsequent HTTP(S) page, tracks redirect URL/Host, and preserves the selected target context when the user navigates back to search results.
- The original APK WAP search `js.proto` bundle is still not packaged or injected. No web-search entry point or page-stage PPRule/Canvas handoff is claimed.
- Regression test source added; tests/build/API28/API35/CI/APK were not run. No workflow/server/original data changes.



### WAP target context regression correction

The initial tracker implementation would have allowed a back navigation to the search-results URL to overwrite the selected novel Host. The production ViewModel now delegates to a pure JVM tracker that remembers the search page URL separately, updates the selected target Host across redirects, and leaves the selected context intact when returning to search results. Regression sources cover target binding, redirects, search-page redirects before selection, and back navigation. Not executed.


## 2026-12-29 regression recovery｜PPRule production path and original WAP bridge

- Mainline commit `24ff3b28cf247b1543f840cb055841bc1bc7755e` removed the packaged `trans.proto.br`, its Android catalog store/startup preload, and the ordinary-source BookInfo/BookContent hooks while leaving the TOC hook in place. A task-13 follow-up restored the verified 69,736-byte asset and these production call paths from the verified historical source baseline.
- The original APK `assets/WebViewJavascriptBridge.js` is restored as the packaged bridge script (5,530 bytes; source APK SHA-256 `9eedbf1938ccb7956d1cf11596046248f14a7cc99fec894c32d2fef61f50f69c`). This is separate from the still-unpackaged `assets/js.proto` WAP search bundle (407,556 bytes); no claim is made that WAP result purification or webpage-to-Canvas reading is complete.


## WAP bundle recovery status｜2026-12-29

- Original `assets/js.proto` is 407,556 bytes (SHA-256 `014a07c9e007385649f224541237594c6488523513d749f641ef6cfe77be0622`); protobuf field 4 is the 405,134-byte four-engine webpack bundle, field 5 is its MD5 signature `1e7d142a1aec84b48932c50c9e73111b`. The top-level PPResponse schema is field 7 = varint `ppRuleVer`, field 8 = `bookDetailScript`, and field 9 = `jsLibScript` (confirmed by the pinned wire decoder and its field-level test). The 2,379-byte packaged `secondary-script.js` contains base64/UTF-8/globalmatch helper functions and is catalogued as field 9 `jsLibScript`, not field 7. Field 8 `bookDetailScript` is not currently packaged as a separate asset. The field-4 bundle is packaged as `app/src/main/assets/badcat/wap/search-bundle.js.br` and its store verifies the decompressed SHA-256, protobuf MD5, byte count and injector markers.
- Historical checkpoint only (2026-12-29, before subsequent WAP integration): at that point the WebView bridge transport/navigation context existed, while the search bundle, visible WAP entry and detail/TOC/body-to-Canvas route were not yet connected. This statement is superseded by the later dated production-chain records below and must not be read as current mainline status.


## WAP search bundle and document-navigation fence｜2026-12-29

- The original protobuf field-4 bundle is now packaged as `app/src/main/assets/badcat/wap/search-bundle.js.br` (195,487 bytes). Local round-trip inspection confirms 405,134 decompressed bytes, MD5 `1e7d142a1aec84b48932c50c9e73111b`, and SHA-256 `7dd26672e47a29c260d6b7cc5ca0aab8fac424824c298ea4a56e0eb93b411926`; the store independently checks all three, UTF-8 validity and four injector markers. The 2,379-byte `secondary-script.js` is the separately packaged field-9 `jsLibScript`; field 7 is `ppRuleVer`, while field 8 is `bookDetailScript`.
- `SourceSearchActivity` exposes a dedicated webpage-search entry and `WebViewModel` loads the field-4 bundle only for the explicit WAP mode. The field-9 helper library is preserved as an asset but has no verified runtime consumer; it is not injected. The field-8 book-detail script is not packaged separately. `WebViewActivity` injects only on the four recognized search-page URL families. The bridge queue is now accepted only while the current document URL still equals the injected search document; bridge and bundle scripts carry an in-document URL guard and page-generation callback fence.
- Navigation context now follows only explicit main-frame HTTP redirects. Ordinary user navigation no longer rewrites the selected book's Host, and a same-host non-search book detail page is not mistaken for the search-results page. Detail/TOC/body PPRule page session and native Canvas handoff remain incomplete.


## WAP iframe queue return race｜2026-12-29

- The original click handler enqueues `onBookInfo` and changes `location.href` in the same JavaScript task. The hidden iframe's encoded queue return may reach native after the main-frame navigation has started. A current-document-only gate would drop that legitimate return; accepting all `yy://` payloads throughout the session would let later pages forge bridge callbacks.
- A one-shot five-second lease is now created only by a queue signal from the currently injected search document. It accepts one bounded queue return on that same document or the immediately following target main-frame navigation/redirect chain, and rejects expired, unrelated, or replayed returns. Anonymous `getUserInfo` responses are still delivered only while the original search document is active.


## WAP target-page static PPRule parsing｜2026-12-29

- After the `onBookInfo` target navigation is bound, the non-reader WebView captures only the complete target document HTML (bounded to 4 MiB) and passes it through the ViewModel. The ViewModel selects the exact offline Host config and invokes `BadcatWapPageParser`; a bounded process-local session registry stores book identity, direct chapter links, and any TOC unsupported reason, but not raw HTML, cookies, or account data.
- The parser reproduces the recovered static TransUtils subset: novel book-name/author rules; XPath-selected TOC Elements; direct `href` and `text`; safe HTTP(S) resolution; first-occurrence URL de-duplication; XPath order. Chapter content extraction returns a static HTML fragment only when no links/forms/media/embedded controls/onclick remain; otherwise it fails closed. Unrecovered `nextPageRule`, pageJs, URL conversion and Referer behavior are not guessed.
- This connects actual target-page HTML to Host PPRule extraction and stores a usable TOC snapshot. It does not yet provide a WAP ReadingEngine, chapter fetch lifecycle, or native Canvas handoff.


## WAP chapter navigation and body parsing｜2026-12-29

- Chapter navigation is promoted only when the exact main-frame URL is present in the parsed TOC allowlist. Canonical detail URL is retained separately from active chapter URL, including redirects.
- Completed chapter DOM is selected by final Host PPRule contentRule, unsafe interactive fragments fail closed, and safe static fragments are parsed by pinned `CssChapterContentParser` into UTF-16 text and image anchors. Only parsed content is retained in a bounded detail+chapter session.
- Canvas handoff, link anchors and multi-page semantics remain incomplete; do not claim full native webpage reading.


## WAP parsed chapter session bounds｜2026-12-29

- Chapter-content snapshots are keyed by the detail/chapter URL pair, limited to 16 entries, 4 MiB UTF-16 text per chapter, and 8,192 image anchors. Replacing or evicting a detail session clears its associated chapter snapshots. Defensive copies prevent mutable anchor lists from escaping the registry.


## 2026-12-29｜第五类编号 15：WAP 单章原生 Canvas handoff

WAP 章节页面完成 PPRule contentRule 与 pinned ChapterContent parser 后，已自动启动独立 Canvas-only BadcatWapReaderActivity。它使用 detail+chapter session 中的结构化 ChapterContent，创建内存态 Legado 模型 bundle 并复用既有 measured Canvas pipeline；不写 Room、不调用伪造 source DAO、不恢复 reader WebView。新增 UTF-16 image-anchor → generated HTML offset 投影、属性转义、surrogate boundary 和资源大小安全限制。链接/交互仍 fail closed；多页 TOC/正文与下一章抓取、跨 Host 图片请求上下文仍未闭合。所有回归源码未运行。


## 2026-12-30｜原版 AdBlock / AdMark 页面脚本资产交叉核验

- 对用户 Library 中只读原版 APK 坏坏猫_1.5.0.5(2).apk 做 ZIP 资产清单检查：3,177 个 entries。相关 JavaScript 资产包括通用 assets/WebViewJavascriptBridge.js（5,530 bytes）与 assets/js.proto（407,556 bytes）；另有 assets/AdDex.4.0.1.dex，它不是页面脚本。
- 在 WebViewJavascriptBridge.js 与 js.proto 原始字节中均未找到 getInfoFromJS、onDeleteAd、adMark、handleAdBlock 或 AD_BLOCK 字符串。js.proto 是独立 WAP 搜索结果 bundle，不能冒充 AdBlock 注入脚本。
- 因此原版 DEX 中已确认的 getInfoFromJS / onDeleteAd 只证明 Native bridge 调用契约，不足以还原网站页面侧注册函数或 DOM 删除逻辑。adBlockJsInject 来自 issued response 的服务数据；在服务器停用且禁止访问的约束下，不从网络取回、不伪造替代。
- 本次只读检查未修改原始 APK/DEX/原始数据，未访问服务器、未执行 APK。


## Novel-only continuation (2026-12-30)

- Ordinary Legado novel chapter responses now pass the selected PPRule fragment through a shared safety validator before the existing Legado formatter. Safe HTTP(S) links are resolved against the actual response URL; id/name document anchors remain available to the native Canvas parser.
- The PPRule-specific formatter preserves validated `a` and `img` elements for downstream UTF-16 link/image/document-anchor extraction. The ordinary Legado ContentRule formatter remains unchanged. Unsafe schemes, credential-bearing links, event-handler attributes and embedded controls fail closed to the existing Legado selector path.
- JS-source content remains intentionally outside this XPath hook: pinned `JsSourceBook.getContentAwait()` returns an arbitrary JS string without a universal raw-HTML/final-URL/request-context contract. No synthetic HTML wrapping or duplicate network request is introduced.
- Regression sources were added/updated; NOT RUN. No Gradle/JUnit/Instrumentation/API28/API35/CI/APK validation was executed. No server, original APK/DEX, original data or workflow was touched.


## Current mainline status｜WAP 小说搜索至 Canvas 生产链（2026-12-30；supersedes earlier incomplete-status notes）

The older dated entries above are historical checkpoints. Their statements that the WAP bundle, visible entry, detail/TOC/body parsing, or Canvas handoff were not implemented are superseded by the current mainline production path and must not be used as current status.

- Entry: `SourceSearchActivity.openBadcatWapSearch()` opens the Baidu mobile search URL only for a non-empty novel query and sets the explicit `EXTRA_BADCAT_WAP_SEARCH` flag. Comic/combined search is rejected from this novel-only path.
- Search bundle: `BadcatWapSearchBundleStore` loads the packaged original field-4 bundle and verifies decompressed byte count, original protobuf MD5, SHA-256, UTF-8 and four injector markers. `WebViewModel` loads it only for the explicit WAP mode. `WebViewActivity` injects the bridge and bundle only on the four recognized search-engine result URL families, with document URL and generation fences.
- Selection: the bounded bridge queue accepts only allowlisted callbacks; `onBookInfo` metadata is bound to the subsequent target HTTP(S) navigation and its explicit redirect chain. Search-page Host is never used for target PPRule selection.
- Detail/TOC: after the selected target document completes, its bounded DOM HTML is captured. The actual page URL selects the exact offline novel Host config; `BadcatWapPageParser` extracts book identity and the current response's static TOC links. A bounded process-local session retains parsed metadata and chapter URLs, not raw HTML or credentials.
- Chapter/body: only a main-frame URL exactly present in that session's TOC is promoted. The chapter page's actual URL selects its Host contentRule; safe static fragment extraction and `CssChapterContentParser` produce structured `ChapterContent`.
- Canvas: successful chapter parsing stores structured content and starts `BadcatWapReaderActivity`, which consumes the session and uses the existing Canvas layout/projection, image request context, links and document anchors. Adjacent chapter requests are restricted to exact TOC URLs and use the shared AnalyzeUrl transport with WAP-specific credential isolation.
- This remains separate from the Legado book-source path. The WAP chain starts from browser search and captured webpage DOM; the Legado chain starts from ReadingEngine/BookSource and its own request/JS lifecycle. No WAP bundle is injected into Legado source WebViews.
- Remaining evidence gap: no real-site fixture/device end-to-end acceptance has been run for all Host variants or dynamic page timing. The recovered original novel rule semantics are static single-response pageRule; unverified URL conversion/Referer and multi-response pagination behavior must not be inferred. No external website or disabled server was accessed for this audit.


## WAP PPResponse helper-field correction｜2026-12-30

- The pinned decoder's wire mapping is authoritative: PPResponse field 7 is varint `ppRuleVer`; field 8 is `bookDetailScript`; field 9 is `jsLibScript`. `BadcatPpRuleProtoDecoderTest` constructs and asserts all three fields independently.
- The packaged 2,379-byte `secondary-script.js` contains `btoa`/`atob`, base64/UTF-8 conversion and `globalmatch` helpers. Its corrected metadata classification is field 9 `jsLibScript`; the previous `secondary_script_field=7` label was incorrect and is superseded. The asset filename is retained to avoid needless path churn.
- Field 8 `bookDetailScript` is a distinct PPResponse field and is not currently packaged as a separate asset. Do not conflate it with the field-9 helper library.
- At the time of this initial checkpoint, the original field-9 consumer had not yet been recovered. This preliminary status is superseded by the dated DEX callsite audit below: field 9 is consumed by the original TransEngine/Rhino script path, not injected into WAP WebView.
- This is a schema/asset metadata correction, not a feature-completion claim. The asset checksum regression source is added but NOT RUN; no live website, disabled server, APK/DEX or device was accessed or modified.


## PPResponse field8/9 DEX consumer audit｜2026-12-30

- Read-only artifact: Library `com.hhm.verticalsearch.zip`, 19,708,863 bytes, SHA-256 `f747fa1c684ef568e3da1d857dbebdcbb7687e2db4c58a4390282948f5681d10`. The archive was extracted only into the analysis workspace; no original APK/DEX bytes were changed.
- Field 9 `jsLibScript` is consumed by the original runtime. In classes4.dex, `TransEngine.a(PPResponse)` (method index 9227, code offset `0x25ca84`) calls `PPResponse.getJsLibScript()` at code-unit offset 514 and stores it in TransEngine field `h`. `TransEngine.getJsLibScript()` (method index 9230, code offset `0x25cfd0`) returns that value under the read lock.
- In classes5.dex, `La/b/a/b/a.<clinit>` (method index 60, code offset `0x2e30d4`) reads that getter and caches the result in static field `a`. `La/b/a/b/a.a(Context, Scriptable, String)` (method index 61, code offset `0x2e30f8`) passes the cached string to Rhino `Context.evaluateString`, then defines `getSensUrlJs` and `getSensHtml`. This is a Rhino-context prelude, not WebView JavaScript injection.
- `La/b/a/a/a.a(String, String)` (classes5.dex, method index 10, code offset `0x2e13f4`) enters Rhino, creates the standard scope and invokes the prelude; `TransEngine.transComicContent()` (classes4.dex, method index 9247, code offset `0x25d77c`) invokes this runner on the comic `pageJsForSingleHtml` path.
- The novel branch in `TransEngine.a(PPResponse)` selects `DATA_TYPE_NOVEL` and reads the novel `contentRule.pageRule`; `TransEngine.transContent()` uses the separate XPath evaluator path and does not call the Rhino runner. No field-9 execution callsite was found in the recovered novel path. Therefore preserve the helper asset but do not wire it into the current novel-only implementation.
- No non-generated business callsite was found for `PPResponse.getBookDetailScript()` or `JsScriptResponse.getBookDetailScript()` across the six recovered business DEX files. Visible references are confined to generated protobuf accessors/builders/serialization. Field 8 is not treated as an executable detail rule without further evidence.
- Keep the domains distinct: field 4 is the WAP search injector bundle; field 9 is an original TransEngine/Rhino helper; field 8 currently has no recovered consumer. None of these findings authorizes injecting field 9 into the WAP browser or the new Legado JS-source scope.
- This is static DEX callsite evidence only. It does not prove runtime initialization order on every original app path or complete field-8 semantics. No live server, external site, original APK/DEX mutation, build, test, CI or device execution was performed.



## JS typed raw-response URL bounds｜2026-12-30

- Both `getContentResponse` and `getContentBatchResponse` are parsed by the same final-response URL validator. The validator rejects URL strings longer than 16 KiB before constructing `java.net.URI`, and accepts only absent ports or numeric ports 1–65535.
- This is an input/resource bound for the Badcat opt-in typed envelope. It does not alter pinned Legado's legacy string response/cache ABI, ordinary AnalyzeUrl redirect semantics, or the independent WAP request path.
- Regression source covers single and batch envelopes for oversized URLs, port 0, port 65536, and the accepted port-65535 boundary. NOT RUN.

## JS typed raw-response CharSequence cancellation｜2026-12-31

- Non-String `CharSequence` values returned by typed single/batch JS response functions, including Rhino `ConsString`, are now copied in 4,096-character chunks with the owning coroutine checked between chunks. The same bounded copier is used for Scriptable protocol/html/url/bookUrl fields.
- Existing envelope/field limits and the legacy Legado string response/cache ABI remain unchanged. Regression sources cover cancellation during both envelope and Scriptable-field flattening; NOT RUN.

## JS typed IDN Host length parity｜2026-12-31

- The typed raw-HTML final-URL parser now applies the same 253-character normalized DNS-host ceiling as the offline PPRule catalog after IDNA STD3 conversion. A terminal root dot is excluded from the length check but retained in the returned URL.
- The shared parser rejects overlong internationalized hosts before the response reaches Host selection. Regression source covers an accepted IDN hostname within the limit and an overlong hostname; NOT RUN.
- This does not change ASCII URL handling, port/path/query/fragment behavior, the legacy JS string ABI, or the independent WAP chain.

## JS typed IDN final response URL｜2026-12-31

- The opt-in JS raw-HTML single/batch response parser accepts valid Unicode IDN authorities by converting only the authority host to IDNA ASCII and re-parsing the complete HTTP(S) URL. Path/query/fragment and port validation remain in place; cancellation propagates through the conversion boundary.
- Regression source covers single JSON, batch JSON, Rhino Scriptable, invalid ports and pre-cancelled parsing; NOT RUN.



## JS typed DNS Host parity for ASCII and IDN｜2026-12-31

- The typed raw-HTML final-URL parser now applies the offline PPRule catalog's IDNA STD3 and 253-character normalized DNS-host checks to both ASCII and Unicode DNS names, not only the Unicode fallback branch. A trailing root dot is excluded from the length check and retained in the URL.
- IPv6 literals remain outside the DNS length limit; zone identifiers are rejected consistently with the offline catalog. Single and batch typed envelopes share the same validator.
- Regression sources cover the exact 253/254 ASCII boundary, root-dot handling, STD3-invalid ASCII host, IPv6 literal/zone ID, and batch rejection. NOT RUN.


## PC/WAP URL conversion and Referer call-site audit (2026-12-31, read-only DEX)

The companion DEX ZIP was re-opened read-only and its SHA-256 was verified as `f747fa1c684ef568e3da1d857dbebdcbb7687e2db4c58a4390282948f5681d10`. Static method/code-item scanning covered the six non-empty business DEX files (`classes.dex` through `classes6.dex`); `classes7.dex` contains only the empty compatibility class.

- `TransEngine.trans2PcList(String)` reads the host's `WAP2PC` rule and uses Java regex Pattern/Matcher operations, including find/group/replaceFirst. Its only direct invoke call-site found across the six business DEX files is `com.search.verticalsearch.search.b.d.f.f(String)`; that wrapper is referenced by a synthetic lambda in the same helper class. This is not a call from the novel `TransEngine.transList/transContent` page-rule extraction methods.
- `TransEngine.trans2WapContent(String)` reads the `PC2WAP` rule and delegates to a separate helper, but no direct invoke call-site was found in the six business DEX files. Other observed `getPc2WapRule()` call-sites include `transComicList/transComicContent`; these do not establish novel URL-conversion behavior.
- The only non-generated call-site for `PPConfigItem.getIsNotUseReferer()` is `com.reader.reader.control.j$1.getRules()`, while it loads the rule asset and builds a Host collection. It is not called from the novel `transList/transContent` methods. Independent original-asset statistics show all 1,425 novel dataType=0 records have `isNotUseReferer=false`.
- Scope conclusion: preserve and decode the wire fields, but do not apply PC/WAP URL rewriting or suppress Referer in either current novel PPRule path based only on field names. The browser-search and Legado source paths retain their own verified final-URL/request-context behavior. No manga/video behavior is enabled by this audit.
- This is static DEX evidence only; no production source/test change, Gradle/test/build/CI/APK/device acceptance, server access, or modification of the original APK/DEX/data.





## Direct WAP chapter identity and route-signal refinement｜2027-01-01

- A same-Host match alone is not sufficient to inherit a selected novel's name or author: multiple works can share one site. Standalone chapter pages reuse selected identity only when the current URL exactly matches the selected target/detail URL; otherwise they do not inherit stale selection metadata.
- The bare `/content/` path segment is not treated as an explicit chapter signal because generic site content/help pages may use it. Chapter/read/reader/episode routes, chapter-specific query keys, and chapter-prefixed numbered filenames remain supported.
- These are conservative source-level routing rules. They do not claim real-site compatibility or Android runtime acceptance; tests/build/device checks remain NOT RUN.


## Direct WAP chapter entry and selected-book context fence｜2027-01-01

- A standalone chapter page may be opened by the user without a preceding parsed TOC session. It is eligible only when the current HTTP(S) URL has an explicit chapter route marker; text length alone is not a chapter signal.
- The WebView capture gate permits such explicit chapter URLs even when an earlier WAP search selection remains in memory. The selected detail URL is reused only when the current URL exactly matches that selected target/detail URL; a TOC-associated chapter still resolves through the exact bounded session allowlist.
- A standalone page without an exact TOC association gets a one-chapter process-local session keyed by its own URL. Selected book identity is reused only when its normalized Host matches the current chapter Host; unrelated selection context is not inherited. The content still passes the exact offline Host novel PPRule/generated-rule path, safe fragment validator, and native Canvas parser.
- This is source-level integration evidence, not runtime acceptance. Kotlin/JUnit, Gradle/Android build, and real WebView-to-Canvas tests remain NOT RUN. It does not authorize arbitrary page crawling, default website seeds, external website access, or the Legado JS/raw-response chain.


## Bounded automatic WAP website exploration (task 102, 2027-01-01)

The current mainline now contains an entry-driven, bounded website exploration path for novel WAP pages. Twenty default site-root URLs are seeds only: the app discovers detail, TOC, and chapter links automatically; callers do not enumerate page samples or supply site-specific XPath rules.

Each site uses a fresh crawler session and a dedicated attached WebView. The coordinator applies exact-origin allowlists (with only explicitly associated origins such as the verified Zongheng reading host), main-frame redirect/request gates, a robots.txt policy that fails closed on network/parse/oversize errors, TLS rejection, a minimum request interval, and per-site page/depth/time/DOM/link limits. HTML is held only for the synchronous observer callback and is not persisted.

Discovered detail/TOC/chapter pages enter the existing WAP PPRule parser and generated-rule learner. Candidate rules still require the existing cross-page verification before persistence/activation. The Legado JS/raw-response source path remains independent. Only explicit same-origin chapter next-page labels are assembled; this does not infer novel TOC multi-response pagination from unrelated PPRule fields.

The Android runtime and source integration are implemented but have not yet been exercised against live websites in the app. Unit/source-contract tests were added; local Gradle execution and real Android WebView-to-Canvas acceptance remain pending. This implementation must not be reported as a successful multi-site validation until those runs produce evidence.


## WAP same-chapter pagination and single-chapter Canvas boundary｜2027-01-01

- Production call-chain review confirms that each captured chapter response is parsed once into one `ChapterContent` and handed to the Canvas-only reader. Adjacent chapters are fetched separately by exact TOC URL; there is no production fetch/merge loop for continuation pages within the same chapter.
- The former `BadcatWapChapterPagination` helper was not wired into production. Its comment claimed support for `rel=next`, but its implementation only inspected visible next-page labels and did not read the `rel` attribute. Its URL discovery and content merger had no production callers and are removed rather than represented as a working feature.
- The active same-origin check is retained as `BadcatWapChapterUrlPolicy`; it enforces HTTP(S), no URL credentials, same scheme/Host/effective port, and rejects target fragments. It does not discover or fetch continuation pages.
- A standalone chapter uses a one-chapter in-memory session. Previous/next chapter controls remain disabled; expired/missing session, TOC mismatch, missing parsed content, unsupported projection/CSS/layout, and Canvas failure use visible unavailable states. No reader WebView fallback is restored.
- No original novel `nextPageRule` / `pageJs` behavior or continuation request context is inferred. This is source-level review only; regression sources, Gradle/JUnit, Android build and real WebView-to-Canvas acceptance remain NOT RUN. No external site/server, original APK/DEX/data, workflow or CI was accessed/modified/triggered.


## WAP TOC candidate URL de-duplication parity｜2027-01-01

- The recovered novel `TransEngine.transList` path and current `BadcatWapPageParser.parseNovelToc` resolve hrefs against the current detail URL before first-occurrence de-duplication. Candidate discovery and verification previously de-duplicated by raw href spelling.
- Repeated chapter anchors and relative/absolute href variants could therefore inflate a candidate's chapter count; exact repeated href nodes could also make the XPath selected-node count disagree with the raw-href unique count and reject an otherwise usable TOC container.
- Candidate discovery, short-list checks, XPath hit counting and two-detail-page verification now share a bounded safe resolved-URL identity: HTTP(S), no credentials, same normalized Host, and existing self/fragment exclusions. This changes only the auto-generated TOC candidate analysis; static PPRule parsing semantics remain unchanged.
- Regression source covers duplicate hrefs and relative/absolute URL variants while preserving first-occurrence title behavior in the production TOC parser. Source-only review; Kotlin/JUnit and Android/WebView acceptance NOT RUN. No external site/server, original APK/DEX/data, workflow or CI was accessed or modified.


## External novel-site structure preflight｜25 samples｜2027-01-01

- Twenty common-site samples and five small-site samples were opened manually; no site crawling or automatic discovery was performed. Seventeen returned readable page text; eight had no readable page text or could not be opened through the inspection channel.
- Deeper detail/chapter samples included Qimao (chapter body text embedded on a work page), SFACG (work page with a VIP chapter preview), Maodou Literature (five-chapter detail page and a reader route), GoodMood (17-entry TOC and a separate chapter query route), Aluna (single-chapter work and reader route), SweetNovel (browse filters and separate chapter route), LitArchive (22-chapter work page and separate reader route), NovelStella (28-chapter table/list and slug-based chapter route), and Katalepsis (TOC and WordPress-style dated article chapter with Next Chapter navigation).
- Two direct-route gaps are visible in the current URL-only classifier: NovelStella's chapter route is a two-slug path with a book breadcrumb, while Katalepsis uses a date-based post path and chapter-number title/navigation. Neither route carries the currently required chapter/read/reader/episode segment, recognized query key, or chapter-prefixed filename. Exact TOC session association still supports navigation from a previously parsed detail/TOC page; direct opening without that session is not covered.
- These observations are based on publicly readable page text, not raw Android WebView DOM, runtime-generated PPRule activation, persisted-rule reuse, or Canvas rendering. Inaccessible pages and wrong-type targets remain unverified. No Android build, Kotlin/JUnit, external server, original APK/DEX/data, workflow or CI was used.


## 2027-01-01｜第五类 #113：特殊直达章节页 DOM 语义识别

- NovelStella 类型：两段 slug 路径 + 带 breadcrumb 语义的同 Host `/novel/{bookSlug}` 面包屑 + 有效 h1 + 通过现有正文候选质量门槛的正文容器。
- Katalepsis 类型：年月日路径 + h1 末尾章节编号（如 `1.1`）+ 同 Host “Next Chapter/下一章”链接 + 合格正文。
- 文档长度、元素数、链接数均有限制；只分析当前已打开页面的 DOM，不跟随链接、不访问其他页面、不按 Host 扫描。普通日期博客、无作品 breadcrumb 的 slug 页及无实质正文的目录页由负向回归样本覆盖。
- WebView 在旧 selected 上下文不匹配时不再提前丢弃 DOM；由 ViewModel IO 上下文识别当前 HTML。只有语义识别成功才允许独立章节解析，旧作品身份不继承；无 selected 上下文时，未识别页面仍可进入原详情页解析。
- NovelStella 作品名只从与当前 slug 精确匹配的 breadcrumb 提取；无法确认时使用当前章节标题。
- 本项只增加源码和回归源码；Kotlin/JUnit、Gradle/Android 构建、真实 WebView 与 Canvas 端到端均未运行。未访问外部网站/停用服务器，未修改原版 APK/DEX/原始数据/workflow，未触发 CI。


## 2027-01-01｜第五类 #114：独立章节 DOM 识别回调线程修复

- 对照 `BaseViewModel.execute` 与 `Coroutine.executeInternal`：工作块经 `withContext(context)` 执行（ViewModel 默认 `Dispatchers.IO`），`onSuccess/onError` 默认在 `executeContext=Dispatchers.Main` 分发。
- #113 初版在 IO 工作块内直接调用 `onResult`，但 Activity 消费者会访问生命周期/WebView、更新标题栏并启动 Activity。现将纯 DOM 分析保留在 IO，将识别结果与失败兜底通过 Main completion callback 交回 Activity。
- 生产链源码契约更新：验证书名优先级包含精确 breadcrumb 推断；验证成功/失败通知通过 Main completion callback，IO 工作块内没有 UI 回调。
- 本轮只做源码与契约修复、文档同步和静态回读；Kotlin/JUnit、Gradle/Android 构建、真实 WebView→PPRule→Canvas 未运行。未触发 CI；未访问外部网站/停用服务器，未修改原版 APK/DEX/原始数据/workflow。未写入总项目完成清单验证记录。


## 2027-01-01｜第五类 #115：直达章节正文质量门槛与作品级规则隔离

- 正文跨页验证与候选发现统一为至少160字符；单段且文本不足双倍门槛的薄容器拒绝验证，保留链接密度和排除区域检查。
- NovelStella 两段 slug 路由和日期型 WordPress 系列路由采用作品/系列级规则 key。standalone 样本必须两页都被识别且 key 相同，跨作品或混合普通/standalone 样本拒绝互验。
- 增加分析器、Robolectric 存储和生产链契约回归源码；源码静态审查完成，Kotlin/JUnit、Robolectric、Gradle/Android 构建、真实 WebView→PPRule→Canvas 均未运行。
- 未访问外部站点/停用服务器；未触发 CI；未修改原版 APK/DEX/原始数据/workflow；未写总项目完成清单验证状态。


## 2027-01-01｜第五类 #116：中文小说网站25站公开页面结构预检

- 样本统一为中文小说网站：20个主要平台（起点、纵横、晋江、17K、潇湘、黑岩、番茄、刺猬猫、创世、塔读、七猫中文、磨铁、69书吧、四月天、QQ阅读、七猫免费小说、网文欣阅、来看中文、逸云书院、锦文小说网）及5个小站（biquuge、biquche、jiubiquge、biquge1000、txt808）。
- 逐站手动打开公开首页/详情/目录/章节页面。观察到PC/WAP双页面、独立章节路由、详情/正文混合、章节页内目录、目录独立分页、(1/n)正文分页、VIP截断、JS页面壳、连续加载说明和TXT下载元数据等结构。
- 15个样本页面可见正文或正文片段；其余样本属于列表/详情、JS或页面读取受限、VIP提示、正文占位、下载元数据等，不计为正文提取通过。
- 该轮只完成公开网页结构预检；没有获得App当前WebView实时DOM，没有验证BadcatWapRuleCandidateAnalyzer在App中识别当前页面，没有验证PPRule自动生成/持久化/阅读时生效。搜索摘要/网页文本视图不等同于原始HTML/实时DOM。
- 未修改生产代码/测试代码；未运行Kotlin/JUnit、Gradle/Android、真实WebView→PPRule→Canvas；未访问停用服务器；未触发CI；未修改原版APK/DEX/原始数据/workflow；未改总项目完成清单验证状态。


## 2027-01-01｜第五类 #117：正文候选与双页验证排除嵌套中文噪声区域

- 旧正文候选分析器仅排除候选自身/祖先的广告、推荐、评论标记；较大的 main/article/div 若包含这些嵌套子区域，仍可能因文字/段落更多而成为候选。双页验证也没有复查候选容器内部的噪声后代。
- 候选发现和双页验证现都拒绝包含排除标签/标记后代的容器。共享标记判断覆盖中文广告/广告位/广告区、推荐/猜你喜欢/相关推荐、评论/评论区/书友圈/热评/打赏/排行榜，以及常见拼音和英文 class 标记。
- 新增三项 DOM 回归源码：外层容器的正文与推荐/评论/广告同级时只选择正文子容器；广告嵌套于唯一正文包装器时拒绝候选；双页验证的第二页混入噪声时拒绝规则。
- 当前容器有 Java/Kotlin 编译器，但没有 Gradle、jsoup/coroutines 依赖缓存或本地仓库工作目录；Kotlin/JUnit 未编译/运行。Android 构建和真实 WebView→PPRule→Canvas 未运行，故不将源码回归计为通过。
- 未访问外部小说网站/停用服务器；未触发 CI；未修改原版 APK/DEX/原始数据/workflow；未修改总项目完成清单验证状态。

## 2027-01-01｜第五类 #118：生成正文 XPath 的当前页面复核与 VIP/简介噪声隔离

- 生成规则双页验证后，生产链仍会在后续页面直接执行保存的 XPath；新增当前 DOM 复核，要求单一正文容器、文本/段落/链接比例门槛及祖先/后代噪声排除均成立。
- 结构排除扩展至书籍简介/作品信息、VIP/付费/解锁容器及明确 CTA/data 属性。已保存规则当前页失效即删除并重新学习；新学习规则也要通过同一门槛再进入安全 HTML 与 Canvas。
- 新增分析器和生产链回归源码，覆盖规则漂移、XPath 多节点、详情简介混合及 VIP 截断提示。测试未运行。
- 同章多页请求语义仍未获足够原版证据，不抓取续页、不绕过 VIP；页面完成后最多5次有界 DOM 重采样仍是现有限制。未触发 CI、未访问服务器/外部网站、未改原版 APK/DEX/数据/workflow；未改总完成清单验证状态。



## 2027-01-01｜第五类 #119：Legado JS 原始 HTML 正文保留章节标题与元数据

- 对照普通 Legado 正文解析路径发现：JS `getContentResponse` 类型化 HTML 分支完成 Host PPRule 正文提取与 replaceRegex 后直接返回，没有执行 `ContentRule.title`；单章保存和批量 typed raw-response saver 也未启用章节元数据更新。
- 修复：使用原始 HTML/最终 URL 的 AnalyzeRule 上下文执行 titleRule；复用上游标题图片解析，更新 chapter.title、chapter.imgUrl、chapter.titleMD5。单章 typed raw-response 保存及批量 typed raw-response 默认 saver 均启用 saveChapterMetadata。
- 新增生产链源码契约回归，覆盖 titleRule、标题图片、MD5 清理及单章/批量元数据保存。测试未运行。
- Web/WAP DOM 净化链、legacy JS getContent 字符串链均未改动；未访问服务器/外部网站、未触发 CI、未修改原版 APK/DEX/原始数据/workflow；未修改总完成清单验证状态。


## 2027-01-01｜第五类 #120：批量 JS 原始 HTML 保存保留章节元数据

- 追踪 #119 批量链：JS batch response → resolveChapter(index, bookUrl) detached copy → analyzeJsRawNovelContent 更新 title/imgUrl → saveTypedRawResponseContents。最后一步重建 canonical chapter snapshot 时只复制 bookUrl/index，丢弃了解析后的 title/imgUrl；因此批量 raw-response 仍会持久化旧目录标题/封面。
- 修复为从 canonical 章节保留稳定身份和目录字段，只合并 detached 解析结果的 title/imgUrl；不把 detached bookUrl/index 当作可信身份，不改变 token/version fence 和同步批量提交。
- 新增 BatchContentContext 回归源码，覆盖元数据保留、身份字段来自 canonical、原 canonical 对象不变及 saved 状态。测试未运行。
- 未触发 CI、未修改 workflow、未访问服务器/外部网站、未修改原版 APK/DEX/原始数据。


## 2027-01-01｜第五类 #121：批量 JS 原始 HTML 与单章回退一致性审查

- 静态追踪批量预取、生产 BookContent processor、Legado JS typed raw-response、Host PPRule、安全正文提取、ContentRule.title、BookHelp 缓存版本 fence，以及 missing chapter 单章回退。
- 单章与批量 raw-response 共用 `analyzeJsRawNovelContent`；批量路径保留 canonical 章节身份，只携带解析后的 title/imgUrl，持久化仍统一经过 BookHelp。批量上下文 close 后释放 token；回退单章重新申请 token，不复用已释放租约。
- 部分未保存章节立即逐章回退；整批全部未保存时，阅读器停止当前会话的后续批量预取，保留前台单章加载。该策略由现有 SourceBookActivity 回归源码锁定，避免将“全部未保存”误解为“所有章节永久失败”。
- 未发现需要修改生产代码的身份/元数据/缓存 fence 缺陷；本轮为静态源码审查与文档记录。Kotlin/JUnit、Gradle、Android、真实 JS 书源→PPRule→Canvas 未运行。未触发 CI、未访问外部网站/服务器、未修改原版 APK/DEX/原始数据/workflow。


## Typed JS raw HTML next-chapter context (2027-01-01)

- The optional JS `getContentResponse` entry receives the caller's `nextChapterUrl`, but that value must also reach the downstream Legado `AnalyzeRule` used for `ContentRule.replaceRegex` and `ContentRule.title` JavaScript bindings.
- The typed raw-HTML analyzer now mirrors pinned upstream `BookContent.analyzeContent`: use the explicit next-chapter URL when present; otherwise resolve `chapter.index + 1` from the persisted TOC, then fall back to TOC index 0; set the result through `AnalyzeRule.setNextChapterUrl` before evaluating replacement/title rules.
- Single-chapter dispatch passes its explicit argument. Typed batch responses use the same analyzer and therefore derive the next-chapter binding from the persisted TOC for each chapter. The legacy `getContent` string ABI and Web/WAP DOM purification path remain unchanged.
- A source-contract regression was added for the fallback order and both dispatch modes. It is not yet compiled or executed; no Android/WebView end-to-end claim is made.


## High-risk chapter structures (2027-01-01)

- The safe novel-fragment boundary now collapses only long contiguous repeated paragraph blocks (minimum three substantial paragraphs and bounded share of body text), preferring the later occurrence when it continues into additional full-body paragraphs. This targets duplicated preview/full-body layouts without globally removing repeated sentences.
- Explicit login/VIP truncation markers and numbered same-chapter pagination markers such as `第(1/3)页` fail closed; the incomplete chapter is not handed to Canvas. No paywall/login bypass and no speculative page fetch are performed because the captured DOM path has no verified same-chapter request context.
- The observed Zongheng anti-copy watermark strings are stripped from text nodes before native projection. Explicit `看全文`/login/VIP continuation markers still fail closed.
- Added regression source for duplicate blocks, watermark removal, login truncation and pagination rejection. Tests are not yet compiled or executed; no real WebView/site runtime pass is claimed.


## 2027-01-01｜第五类 #126 水印区间与文本边界保护

- 完整纵横水印与 legacy 后缀的正则命中区间先合并，再按倒序映射回 TextNode 删除，避免重叠范围造成重复删除和偏移失效。
- 连续 inline 文本允许跨 span/em/b 等节点识别；br 与块级元素强制断开；同时覆盖容器中段落外的 inline 文本。
- 新增回归源码覆盖重叠匹配、br/段落边界和根容器 inline 文本。测试未编译/运行。
- Biquge 任意语义混杂仍未解决，缺少真实 DOM fixture/章节身份信号时不做推测性删段。

## 2027-01-01｜第五类 #134：PPRule HTML id 锚点进入 Canvas 的投影边界

- `BadcatWapPageParser.extractSafeNovelContentHtml` 保留选中正文元素的 id；`BookContent` 对 Badcat 安全片段调用 `HtmlFormatter.formatKeepImgAndSafeAnchors`，再由 `CssChapterContentParser.parseRenderedContent` 将 HTML id/name 变成 Canvas 文档锚点。
- 原 formatter 会剥除 p/section/div 等普通元素标签，因此这些元素上的 id 在 Canvas 锚点提取前丢失。现只在保留安全锚点的 formatter 路径中，把非空 id 投影成紧邻元素之前的 `<a name="..."></a>`；已有 `a[name]` 不重复生成，href 与 img 处理保持不变。
- 新增 formatter 回归源码覆盖 section、p、带 href 的 a 元素 id。未执行 Kotlin/JUnit、Gradle、Android 或真实 WebView/Canvas 运行；本记录仅为静态实现与源码覆盖，不是设备验收。
## 2027-01-01｜第五类 #135：PPRule 安全 HTML 块级分隔符投影

- 固定上游 Legado `HtmlFormatter` 的 wrap 集合只有 div/p/br/hr/hN/article/dd/dl；普通 formatter 保持这一兼容行为。PPRule 安全片段随后交给 Canvas HTML→文本解析，若 li/td/th/blockquote/section 等标签先被剥除且不插入分隔符，列表项、表格单元格或语义块内容可能直接粘连。
- 仅对 `formatKeepImgAndSafeAnchors` 增加独立安全块标签集合，在移除标签前转换为换行；覆盖列表/定义列表/表格结构与常见语义块。普通 `format`、`formatIntro`、`formatKeepImg` 仍使用原上游 wrap 集合。
- 回归源码覆盖列表项、表格单元格、blockquote/section 边界，并保护普通 formatter 的旧列表标签行为。未执行 Kotlin/JUnit、Gradle、Android 或真实 WebView/Canvas。
### #135 follow-up correction

- Post-commit diff review caught that `formatText` still referenced the legacy `wrapHtmlRegex` instead of its new `blockWrapRegex` parameter, so the new safe-only boundary set was not yet active despite the added tests. The follow-up correction changes the replacement to use the supplied parameter; the regression tests now exercise the effective path. This was corrected in source before reporting completion; runtime tests remain unrun.

## 2027-01-01｜第五类 #136：安全块分隔与 Canvas 偏移审查

- #135 的安全块标签集合只作用于 PPRule 安全片段 formatter；普通 Legado formatter 仍走固定上游块标签集合。
- `pre` 被视为块边界，但其缩进与空白行仍由现有换行归一和 Canvas 行解析折叠；连续显式换行/空白段落同样不会保留为空行。此处不声称支持代码块原样排版。
- 图片/链接/文档锚点 offset 在 Canvas 最终文本 StringBuilder 中生成，按 UTF-16 长度计数；新增回归覆盖 emoji、图片、链接及命名锚点与块分隔组合。未发现偏移映射生产缺陷；测试尚未运行。


### #136 回归断言校正补记

- 复查 #135 新增的三个换行断言时发现，原测试字符串中的双反斜杠使其比较的是字面字符 `\\n`，而不是实际换行。#136 已改为 Kotlin 单反斜杠换行转义，并保留普通 formatter 不新增列表换行的边界断言。该修正只纠正测试预期，不改变生产格式化行为。


## 2027-01-01｜第五类 #137：安全 HTML 标签正则引号边界

- PPRule 安全块标签识别与安全片段非 img/a 标签剥离现采用引号感知的结束匹配；属性值内部的 `>` 不再提前终止标签，标签名必须以空白、`/` 或 `>` 为边界。
- 覆盖混合大小写、跨行属性、单双引号内 `>`、普通非块标签及标签名前缀冲突的回归源码。普通 Legado formatter 的上游正则与行为未改变。
- 源码/回归覆盖已添加，测试未执行；不代表运行时通过。

## 2027-01-01｜#141 懒加载图片候选与 Canvas 资源一致性

- Canvas 图片锚点仅保存单一 sourceUrl；PPRule 图片规范化器固定选择 data-original → data-src → data-url → src，并将安全规范化地址写入 src，移除懒加载属性，确保后续 Canvas parser 读取到同一资源。
- 非空 srcset/data-srcset 被 fail-closed：当前 Canvas 没有按 viewport/media 选择响应式候选的模型，不能把候选串和尺寸描述当作一个 URL。
- Added regression source for source priority, normalized-src to Canvas imageAnchor identity, and responsive candidate rejection in shared helper and WAP path. Tests remain unexecuted.


## #142 Legado image URL option suffix boundary (2027-01-01)

- Pinned upstream `AnalyzeUrl.paramPattern` splits an image URL at the first comma followed by a JSON object. The reader path uses the full source expression: native image layout consumes style/width/click/reviewCount, and ImageProvider passes the expression to `AnalyzeUrl` for the shared image request.
- The PPRule safe-image normalizer now validates the URL portion independently, requires a JSON-object suffix, validates click's value shape, and preserves the entire option suffix verbatim after canonicalizing the URL. It does not evaluate any option script. This retains known layout and request fields instead of dropping them.
- The downstream chapter parser separates canonical `sourceUrl`, complete `sourceExpression`, and `imageClickScript`. WAP Canvas projection carries only the canonical URL and no request-option context, so it now rejects option-bearing anchors rather than silently losing style/headers/body or click metadata. WAP click interaction remains unsupported.
- Source review and regression-source changes only; Kotlin/JUnit, Gradle, Android, WebView, Canvas and real JS-source end-to-end remain NOT RUN.


## 2027-01-01｜#143 PPRule 图片 UrlOption 与 Legado 缓存/预览边界

- 本条不增加新的原版 Badcat DEX 结论；只记录固定上游 Legado 与新客户端调用链的交叉边界，不能把它误称为原版 DEX 证明。
- #143 确认 raw HTML envelope、正文安全 HTML 与章节缓存之间保留图片完整表达式；文件缓存显式存储 \`sourceExpression\`/\`imageClickScript\`，批量缓存通过原始安全 HTML 回读并重新解析锚点。
- 真实图片预览必须保留完整 Legado source expression 并通过书籍级 ImageProvider/AnalyzeUrl 请求缓存，不能把 URL 参数剥掉后用裸 URL 请求。
- 该结论仅为当前 main 源码调用链和固定上游源码审查；未读取/修改原版 APK/DEX/数据，未运行测试或真实设备验证。

## 2027-01-01｜第五类 #145：图片请求缓存并发与清理生命周期（无新增原版 DEX 证据）

- 本编号不读取或推导新的原版 Badcat DEX 行为；仅核对新客户端固定 Legado 上游请求、书籍图片缓存 owner 与 Canvas 图片预览调用链。
- 图片缓存文件身份继续由每本书缓存目录与完整 sourceExpression 派生；下载互斥锁现在也按该书籍图片绝对路径区分，避免不同书籍/不同请求表达式误共享锁。
- 全量清理、单书清理、单图片删除、写入和缓存目录迁移均推进对应 generation；请求在等待锁前捕获 snapshot、获锁后复核、网络/解码完成后再次确认，旧请求不能在清理后重新开始或回写。
- 以上是当前源码与回归源码审查，不是原版 DEX 证据，不代表 Kotlin/JUnit、Android 或真实图片请求已经运行通过。


## 2027-01-02｜第五类 #137 PPRule formatter 与 WAP URL 边界回归

- 第一层 #171 的 app JVM 报告确认 PPRule formatter 首段重复缩进、尾部全角空格残留，以及 id-bearing anchor 保留重复 id 导致输出不符合 Canvas 命名锚点契约。修复格式化顺序、尾空白字符集，并在生成 named-anchor marker 后移除原元素 id。
- WAP chapter URL policy 的现有 fragment 拒绝测试失败；原因是安全 URI 解析只检查了 target fragment，页面 URL（base）fragment 未拒绝。现在两个 URI 都在 safeUri 阶段拒绝 fragment。
- WebView E2E #8 API28 emulator boot 成功；随后 Gradle 把 script 末尾反斜杠解析为 task 名 `\\`，instrumentation 未执行。API28/35 改为单行 Gradle 命令，待重新运行验证。
- 源码/测试契约修改本身不构成运行时验收；最新 SHA 的第一层和第五类 E2E 结果待查。


## 2027-01-02｜第五类 #150 Canvas 命名锚点投影修复（当前客户端实现证据，非原版 DEX 证据）

- 第一层 #671 报告 Canvas 命名锚点相对块分隔正文偏移 1 UTF-16 unit。当前解析器在独占一行的 anchor marker 处提前记录 offset，而下一段文本加入时才追加块分隔换行。
- 修复在当前解析器暂存该行的命名锚点，等下一段文本/图片与必要换行完成后记录 offset；连续锚点保序，尾部锚点映射到正文最终长度。现有回归断言保持不变。
- 该结论来自当前客户端源码和 CI 回归，不构成原版 Badcat DEX 行为证据。WebView #19 只完成 instrumentation 编译，API28 APK 安装超时且 tests=0，API35 skipped；尚无真实 WebView PPRule 执行证据。


## 2027-01-02｜第五类 #151：API 28/35 WebView E2E 启用 KVM 硬件加速

- 追查 E2E #19 原始日志，确认 /dev/kvm 存在但 runner 用户没有读写权限（ProbeKVM 明确报错，kvm 组没有 runner 成员）；emulator action 因此自动关闭 Linux 硬件加速并以 -accel off 启动。workflow 又显式设置 ANDROID_I_WANT_MY_TCG=yes，允许 TCG 软件 CPU 模拟。API28 冷启动耗时 327143ms，后续 ddmlib 出现 ShellCommandUnresponsiveException，最终 adb install-multiple 超过 UTP 360 秒；这是 CI 模拟器运行方式配置错误，不是 APK/PPRule 断言失败。
- 最优修复：在 emulator action 前通过 udev 规则开放现有 /dev/kvm 给 runner 用户读写，并在 API28/API35 两个 emulator action 中强制启用硬件加速；通过 emulator 的 -accel-check 预启动检查确认 hypervisor 可用。移除 ANDROID_I_WANT_MY_TCG=yes，不再允许静默退回极慢的 TCG 软件 CPU 模拟。
- 新 SHA 自动触发的 E2E 必须在日志中确认 KVM 检测成功、硬件加速启用、API28/API35 instrumentation 实际启动并产生非零测试结果后，才可判定验收。此配置修复本身不代表 E2E 已通过；未启动第二层八类验收，未访问停用服务器/外部站点，未修改原版 APK/DEX/原始数据。

---



## 2027-01-02｜第五类 #153：API 28 TextPaint 方法门槛

WebView E2E #21 在 API 28 真正安装并启动 app 后，唯一测试在 `LegadoPageTextPaintMetrics.capture` 因 `TextPaint.getWordSpacing()` 不存在而崩溃。KVM 及 APK 安装链路已不再是此次失败原因。`wordSpacing` getter 和 setter 的兼容门槛从 API 26 修正为 API 29；API 28 不访问这两个方法。待新 SHA 的 API 28/API 35 E2E 复验后再记录最终结果。
