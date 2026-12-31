# 第五类当前执行摘要（2027-01-01）

- 唯一开发主线：`main`；本轮基于 main `30f8affaf1e0f0daba6ef47b6fe65481b6b3be7a`，第五类专属任务推进至115。
- 用户主动打开普通 HTTP(S) 页面后才自动检查当前 DOM；不自动搜站/遍历网站/预置20站入口。原20站+5小站只作外部跨站兼容测试样本。
- 编号103移除自动网站探索器；104/105补齐短目录、表格目录和章节查询参数；106修复 jsoup XPath 根路径；107/108补齐直达章节入口并修复旧选书上下文阻断；109收紧章节 URL 信号及身份关联，防止同 Host 不同作品串用身份。
- #110 清理未接入生产链的同章续页发现/合并辅助代码；当前 WAP 章节按单响应进入 Canvas，只保留同源 URL 门禁。单章节导航禁用，缺失/不支持内容明确提示，不恢复旧 WebView 回退。
- #111 将 WAP 目录候选发现/双页验证的去重键统一为解析后的绝对章节 URL，与原版小说 TransList 及当前目录解析器的首次出现去重语义对齐；回归源码已补，尚未运行。
- #112 对20个常见站点+5个小站进行手动外部结构预检；17站有可读页面文本、8站未取得可读正文。发现 NovelStella 与 Katalepsis 的直达章节路由不满足 URL-only 识别条件。
- #115 收紧正文双页验证门槛，并按 NovelStella 作品 slug / 日期型 WordPress 系列 slug 隔离独立章节的验证样本与持久化规则，阻止同 Host 不同作品串用 XPath；新增分析器、存储和生产链契约回归源码，尚未运行。
- #114 修复 #113 独立章节 DOM 识别回调线程：DOM 分析留在 Dispatchers.IO，结果通过 execute 的 onSuccess/onError（默认 Dispatchers.Main）回调 Activity，避免后台线程触碰 WebView/Activity UI；修正生产链契约中的旧作品名回退断言，并增加线程边界源码断言。源码已复核，测试未运行。
- #113 增加有界 DOM 语义识别：NovelStella 两段 slug + 同 Host 作品 breadcrumb + 长正文；Katalepsis 日期路径 + 编号标题 + Next Chapter + 长正文。旧选书上下文不匹配时先在 ViewModel IO 上下文识别当前 DOM，只有识别成功才进入独立章节链；不识别时不串用旧身份。新增正负向回归源码，未运行。
- Web/WAP 搜索净化链与 Legado JS/raw-response 书源净化链保持独立。小说范围内不接入漫画/视频。
- 验证边界：新增回归源码未运行；Gradle/Android 构建及真实 WebView→PPRule→Canvas 端到端未运行。未触发 CI，提交使用 `[skip ci]`；不访问停用服务器，不修改原版 APK/DEX/原始数据。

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
