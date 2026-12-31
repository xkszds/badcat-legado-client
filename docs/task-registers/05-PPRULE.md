# 第五类专属编号 108｜修复章节分页、文学正文分类与纵横受控阅读域（2027-01-01）

- 听雨分页：正文页只有在页面明确提供 `rel=next` 或“下一页/下页/Next”等明确分页标记时，才建立同源、同章节映射；目标页若属于目录中的另一章、跨 Host、含凭据或带片段则拒绝关联。分页页以目录中的原章节 URL 作为稳定身份，实际分页 URL 仅用于当前页 PPRule XPath 解析。
- 分页正文：同章节最多合并8页、合并文本最多4MiB；正文文本、图片锚点、链接锚点和文档锚点统一按 UTF-16 偏移调整。只保存解析后的章节内容，不保留 DOM/HTML；Legado JS/raw-response 书源链不变。
- 新长城文学站：分类器不再仅因页面有站内搜索框就提前判为列表；先检查明确列表标记，再识别有足够正文证据的长篇文章，避免单篇文学作品被搜索表单误导。列表标记仍优先于正文判断。
- 纵横跨域：只对精确入口 `https://www.zongheng.com` 显式关联 `https://read.zongheng.com:443`，不使用通配子域规则；WebView 主框架导航/重定向、爬虫链接发现和最终 URL 均受 allowlist 约束，robots 按实际目标 origin 独立检查。其他子域和端口仍拒绝。
- 增加回归测试源码，覆盖听雨分页显式链接/跨域拒绝/下一章拒绝、正文锚点偏移、新长城“搜索框+长文”分类，以及纵横精确 host allowlist。
- 本次为源码变更及测试源码新增；尚未运行 Gradle/JUnit/Robolectric、Android WebView 或真实站点自动抓取，不能标记这些测试通过，也不能声称规则已跨页激活或 Canvas 已实测。未触发 CI；未访问停用服务器；未修改原版 APK/DEX/原始数据。WAP DOM 链与 Legado JS/raw-response 链保持独立。下一编号109。

---

# 第五类专属编号 107｜隔离页面学习失败并补充自动探索回归契约（2027-01-01）

- 修复 `BadcatWapSiteCrawler` 中页面分类后的学习回调故障传播：此前 `PageObserver.onPage()` 抛出异常会直接退出当前站点 BFS，导致后续已可发现的同源页面不再探索。现在普通解析/学习异常计入该站 failures，并继续当前页面链接发现及后续队列；协程取消仍原样传播，不会被吞掉。
- 保留并复核上一轮两项安全修复：最终重定向 URL 必须再次通过 robots 检查；robots 检查异常 fail closed；robots 拒绝的 URL 不进入 visited。恢复 robots `$` 结束锚点与 `*` 通配匹配的有效 Kotlin 源码。
- 在 `BadcatWapProductionChainContractTest` 增加源码契约回归，覆盖 Observer 普通异常隔离、取消传播、重定向后 robots 门禁和 robots matcher 存在性。测试源码已写入，但本轮没有运行 Gradle/JUnit/Robolectric，也没有声称测试通过。
- 仅修改 WAP DOM 自动探索链；Legado JS/raw-response 书源链保持独立。不访问任何服务器、不抓取外部网站、不改原版 APK/DEX/原始数据，不触发 CI。Android WebView 真实抓取、20站结构识别、双页规则激活及 Canvas 阅读生效仍未验证。下一编号108。

---
# 第五类专属编号 106｜补齐新增5个小站的规范入口域名（2027-01-01）

- 根据网站可检索到的官方页面/站点页面，将 BiQuGe456 入口修正为 `https://www.biquge456.com/`，听雨中文网入口修正为 `https://www.tingyuzw.com/`；避免使用可能发生跨 Host 重定向的猜测入口。毛豆文学、新长城文学网、好心情原创文学入口保留现有已核实域名。
- BiQuGe456 是第三方作品信息/目录索引入口，正文会跳转至原始来源；好心情原创文学当前为历史作品查阅档案，不是恢复运营的投稿社区。后续抓取报告应按实际页面类型判定，不把索引站/档案站错误计为常规连载站验证成功。
- 本项仅校正入口配置和站点性质说明；不代表 Android WebView 已访问这些站点。仍无在线 Desktop Commander 设备，未执行真实应用抓取；测试、构建、CI 均未运行。下一编号107。

---

# 第五类专属编号 105｜多站探索单页超时隔离与 robots 匹配修复（2027-01-01）

- 单页 WebView 加载有60秒超时。此前该超时以协程取消异常向上传播，会把单页超时误当成整批用户取消，导致后续网站可能不再执行；现将单页自身超时转换为普通页面失败，由站点爬虫计入失败并继续后续页面/网站。调用方主动取消仍保持取消传播。
- 修复 robots.txt 规则末尾 `$` 的匹配：此前被转义为字面美元符号，未实现路径结束锚点；现按 robots 通配规则生成正则结束锚点，避免对带 `$` 规则的站点误放行/误拒绝。
- 多站结果对每个入口显示 COMPLETED / PAGE_LIMIT_REACHED / TIME_LIMIT_REACHED 对应状态、访问页数、发现链接数、页面失败数及分类计数，不再只显示访问/分类摘要。
- 以上为源码修正；未运行测试、Gradle、构建或 CI，未在 Android WebView 上实测，也未实际抓取20个站点。真实规则双页激活和 Canvas 阅读生效仍未验证。WAP DOM 链与 Legado JS/raw-response 链保持独立。下一编号106。

---

# 第五类专属编号 104｜Activity 多站自动探索入口接入（2027-01-01）

- WebViewActivity 菜单新增“小说网站自动探索/停止网站探索”：用户一次输入多个网站入口 URL（最多50个），应用从入口自动跟随同源链接，识别搜索/列表、详情、目录、正文页面；不要求用户逐站提供详情/目录/章节样本，也不预写各站 XPath。
- 默认填入20个入口：原15站，以及毛豆文学（maodouwenxue.com）、BiQuGe456（www.biquge456.com）、新长城文学网（xccwx.com）、好心情原创文学（goodmood.asia/novels）、听雨中文网（www.tingyuzw.com）；入口可编辑、删减和追加。注意 BiQuGe456 是导航/索引站，好心情原创文学当前为历史作品档案，不应把它们的页面形态误判成常规原创连载站。
- 生产组合使用独立附着式全尺寸 WebView 容器（置于前台浏览器 UI 后方），不复用前台浏览器/阅读 WebView；每站隔离 WebView/Cookie/robots 缓存/发现队列，按序执行，站点结束立即在主线程释放 WebView；停止后等当前会话完成清理再允许新批次启动。Activity 销毁或用户停止会取消任务。
- 自动发现的详情/目录/正文仍通过 BadcatWapLearningPageObserver 调用现有 WebViewModel PPRule 解析/学习入口；跨不同页面验证仍由原有生成规则存储控制。页面被分类或解析回调被调用不等于规则已验证、已激活或阅读时生效。
- 修复 BadcatWapSiteCrawlController 的 LAZY Job 注册/完成清理竞态；保留每站页数、深度、时长、访问间隔、robots.txt、同源边界等限制。
- 目前只完成代码接线和文档登记；未运行 Gradle/JUnit/Robolectric/构建/CI，未在 Android 设备启动 WebView，未实际抓取网站，未验证15站或20站，也未证明生成规则在 Canvas 阅读时生效。Legado JS/raw-response 书源链保持独立。下一步是在可运行的 Android 环境中执行多站实际抓取，再依据每站结果修正自动发现/分类问题。

---

# 第五类专属编号 103｜自动探索页面接入现有 PPRule 学习器（2027-01-01）

- 新增 `BadcatWapLearningPageObserver`，把自动发现的详情页/目录页交给现有 `WebViewModel.parseBadcatWapPage`，把正文页交给 `parseBadcatWapChapter`；不另造第二套 XPath 学习逻辑。
- Observer 仅保留最多8个当前爬取会话内的详情快照，用于确认正文 URL 确实属于已发现目录；HTML 只在回调期间传递，不缓存、不持久化。详情页/目录页使用页面标题作为受限 fallback，拒绝通用标题。
- 新增 `BadcatWapAndroidSiteSessionFactory`，把独立 WebView loader、每站独立 robots policy、生产学习 Observer 组装成多站调度器可用的 SiteSession。每站关闭时释放专属 WebView。
- 新增 `BadcatWapSiteCrawlController`，提供基于调用方生命周期 CoroutineScope 的 start/stop、重复启动保护和取消传播；Activity/UI 尚未调用该控制器。
- WAP 页面仍使用原有静态 PPRule 优先、已验证规则复用、跨页候选验证和本地规则存储；Legado JS/raw-response 书源链完全不调用该 Observer。
- 仍未完成 Activity/UI 的开始停止入口，也未在 Android 设备执行真实抓取；当前无法声称20站验证或阅读时自动规则生效已通过。测试、构建、CI 均 NOT RUN。下一编号104。

---

# 第五类专属编号 102｜多网站入口隔离调度器（2027-01-01）

- 新增 `BadcatWapMultiSiteCrawler`，批量接收网站入口 URL（每批最多50个），按顺序逐站运行，不要求人工提供详情页、目录页或正文页地址；每站内部仍由编号101的 BFS 自动发现同源页面并分类。
- 每个入口由 `SiteSessionFactory` 创建独立会话，确保 WebView、Cookie、robots 缓存、发现队列和访问统计不跨站共享；站点会话结束后释放资源。
- 单站失败会记录受限错误摘要并继续后续站点；调用方取消会立即向上传播，不会吞掉取消信号。批次汇总访问数、发现数、拒绝链接数、页面分类数和失败数。
- 这是多站调度核心，不代表已抓取用户此前列出的20个站点；目前尚未接入 Activity 入口、WebViewModel 页面解析/规则学习回调，也没有可用 Android 设备运行真实批次。不能把入口清单当作实际验证结果。
- 只属于 WAP DOM 自动探索链；Legado JS/raw-response 书源链保持独立。没有手工补详情/目录/正文样本，没有访问停用服务器，没有改原版 APK/DEX/原始数据或 CI workflow。测试、构建、CI 均 NOT RUN。下一编号103。

---

# 第五类专属编号 101｜本地 WAP 站点自动探索器核心骨架（2027-01-01）

- 新增 `app/src/main/java/app/badcat/client/runtime/BadcatWapSiteCrawler.kt`，作为应用内有界 BFS 协调器：从用户提供的网站入口开始，读取调用方提供的已渲染 DOM，自动发现同源链接并探索页面，不要求人工预先填写详情页/目录页/正文页 URL。
- 增加搜索/列表、书籍详情、目录、正文、拦截页、未知页面的初步分类；按页面类型对站内链接排序，排除登录、注册、用户、购物车、评论及 API 等明显非内容路径。
- 加入默认单站最多120页、深度3、15分钟、至少2秒请求间隔、单页HTML 4MiB、每页最多300条链接等限制；限制入口与最终重定向必须保持同一 origin，支持协程取消。
- RobotsPolicy 必须由调用方注入，且契约明确要求 robots 状态未知或读取失败时拒绝访问。页面 HTML 只在内存中交给 PageObserver；探索器不保存 DOM/正文、不激活规则。现有两页验证和静态 PPRule 优先级保持不变。
- 随后新增 `BadcatWapCrawlerRuntime.kt`：提供独立附着式 Android WebView PageLoader（JavaScript/DOM storage、DOM 延迟重试、TLS 错误拒绝）和 robots.txt 策略读取/缓存（网络异常、重定向及认证失败均拒绝；404/410 视为无规则）。协调器仍会校验最终重定向 origin。\n- 尚未完成 PageObserver 到 `WebViewModel.parseBadcatWapPage` / `parseBadcatWapChapter` 与现有规则存储的生产接线、Activity 开始/停止入口及真实 Android 运行验收。当前仍不能宣称真实网站抓取已通过。
- 只覆盖 WAP DOM 探索链；Legado JS/raw-response 书源链继续独立；目录仅沿 DOM 中实际发现的同源链接探索，不根据字段名推断小说目录分页。未访问停用服务器、未改原版 APK/DEX/原始数据、未触发 CI。
- 当前分支：`work/wap-site-crawler-phase1`。未运行 Gradle/JVM 测试、Android 构建或 CI。下一编号102。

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
