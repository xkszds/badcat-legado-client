# 2026-12-30｜第四类编号4：明确 AdBlock 设置仅作用于非阅读器 WebView

- 设置页不再把注入脚本描述成正文“网页阅读”能力；开关明确控制用户配置的非 reader WebView 页面脚本，不参与 Canvas 正文阅读。
- 只读检查原版 APK 资产：通用 WebViewJavascriptBridge 与 WAP 搜索 bundle 不是 AdBlock 页面脚本；没有从 APK 资产中恢复出 getInfoFromJS/onDeleteAd 的页面侧实现。未访问停用服务器。
- 新增 UI 范围回归源码；NOT RUN。使用 [skip ci]，未启动 CI/Gradle/APK/设备验收。第四类编号4不代表 AdBlock/AdMark 端到端闭环完成。
- 仍待恢复页面侧 AdBlock JS、AdMark issued/report 合法服务契约、adMark 确认链与 onDeleteAd DOM 删除实现。
- 下一条第四类专属编号：5。

---
# 2026-12-30｜第五类编号17续：处理 run #604 的剩余源码级级联诊断

- 复核 run #604 的完整 Kotlin 诊断清单：`LegadoPageHtmlSpannedParser` 在 `TagHandler.handleTag` 结束后缺少类闭合，导致后续 CSS span、selector、normalize helpers 被错误嵌套，并连锁产生 `LegadoPageHtmlLayoutProducer`、`LegadoPageCssFontResolver` 的大量未解析引用。前一提交已补齐 TagHandler 闭合，使 CssElement/后续 helpers 回到 parser object 作用域；CSS joinToString 的换行字面量也已修正。旧 run 的 450 条诊断是修复前的历史日志，不代表当前源码仍有 450 个独立问题。
- 清理 `SourceBookActivity` 中无实际分支行为的空 `else`；Markdown 结果渲染改用 Markwon 的 `toMarkdown()` 返回 Spanned 后直接设置 TextView，避免旧编译器对 `setMarkdown` 调用解析为属性 setter 的错误。
- `LegadoPageHtmlLayoutProducer` 的 span 类型/`getSpans` 泛型错误、CSS resolver 的 `stripCssComments` 未解析错误属于 parser 作用域级联；已从源码结构上修复其根因，但尚无新的 Kotlin 编译证据。
- 仍保持源码审查状态：没有运行 Gradle、JUnit、Instrumentation 或 CI；没有构建 APK、访问服务器或触碰原始 APK/DEX/数据。第五类编号17不标记完成，等待获准的第一层验证给出当前 HEAD 的真实结果。

---
# 2026-12-30｜第五类编号17续：补齐阅读器宿主缺失依赖与真实 WebDAV 进度传输

- 修复 run #604 剩余的宿主依赖断点：恢复 pinned `SourceCallBack`（330e606c4d57e08adc056ff8ab7a4132c784da9）；`SourceBookActivity` 的书源回调通过 `SourceHelp.getSource(sourceId)` 从现有无损书源目录取回真实 `BookSource`，不再引用不存在的 `appDb.bookSourceDao`。
- 不恢复已迁移/不存在的 `BaseReadAloudService`。播放状态由现有 `ReadAloudPlaybackService` 单一 owner 暴露 `isPlaying`，`ReadAloud` facade 和 action 13 使用该状态，暂停时不会误判为正在播放。
- 不恢复缺失的旧 `AppWebDav` / `WebDav` wrapper。阅读进度同步扩展现有 `LocalBookWebDavRecovery` OkHttp/WebDAV transport，复用其 URL/Authorization host 限制；增加本地凭据检查、MKCOL collection 创建、PUT 上传、GET 下载、404 缺失语义及 JSON 校验。凭据检查不发网络请求；只有用户主动触发同步时才发出 WebDAV 请求。本轮没有访问任何服务器。
- 新增 `ReaderProgressWebDavContractTest`，并扩展 `ReadAloudFacadeContractTest` 锁定新宿主状态 owner 与实际传输接线。测试源码未运行；未执行 Gradle、CI、APK 或设备验收。
- 分类边界：主归属第五类编号17的 WAP→Canvas 宿主编译闭合；进度同步/朗读是其依赖的第二类既有能力，仅修复共享 facade 接口，不重复登记为第二类功能成果。总完成清单未修改。

---
# 2026-12-30｜第五类编号 17 续：修复 run #604 暴露的 App/WAP 编译断点（源码未验证）

- 第一层 run #604 的 `:integration-contract:test` 已执行并通过 1,316 项；完整 App JVM 测试未开始，失败位于 `:app:compileDebugKotlin`。本轮没有重跑 CI/Gradle。
- 修复 HTML Spanned parser 的 TagHandler 缺失闭合括号与 CSS joinToString 裸换行；修正 WAP WebView bridge/session/navigation tracker imports；补齐 SourceChapterActivity 的 Canvas link/replace-preview resolver imports，并修复重复 else、章节预取索引、Activity receiver label、换行字符转义、单行输入 API 与 nullable lastPage。
- 补齐 Canvas reader 依赖的 pinned AppConfig 偏好读取/写入（沿用既有 PreferKey 与 DefaultSharedPreferences，不新建偏好键），修正 shared touch-slop helper、AccessibilityAction id、nullable IntRange、章节图片 altText List→String、CSS scale 常量；修正 ReplaceRulePreview 使用本地 `LegadoRegexJsExtensions`，以及替换规则编辑器/高亮管理器的 Kotlin API/type errors。
- 恢复 pinned `BookProgress` 数据模型和 `NetworkChangedListener`，并补齐 BookChapterList 的 `isWebFile` extension import。所有修改均按固定上游 `330e606c4d57e08adc056ff8ab7a4132c784da9` 核对。
- 仍有 App 编译依赖未闭合：`AppWebDav`、`SourceCallBack`、`BaseReadAloudService` 与 `LegadoAppDatabaseFacade.bookSourceDao` 等引用仍需按 pinned 实际依赖迁移；本次不以空壳或 no-op 替代。ReplaceRulePreview、reader parser、WAP Activity 等本次源码修复尚未运行编译/测试，不宣称通过。
- 本次仅提交源码与本类别专属登记/quick-start，提交标记 `[skip ci]`；不触发第一层 workflow，不启动第二层八类验收，不修改 workflow/总完成清单。未访问停用服务器，未操作原始 APK/DEX/原始数据。

---
# 2026-12-30｜第五类编号 17 续：修正 bridge 测试中空格与字面加号的 URL 编码混淆

- 第一层 run #603 已执行 1,316 tests，前两项过期断言已通过；剩余唯一失败是“纯空格 bookName”测试把空格交给 URLEncoder 编码为 `+`，而 Badcat bridge queue 按原协议保留字面加号（解码前将 `+` 保护为 `%2B`）。因此该 fixture 实际测试的是书名 `++`，不是空白书名。
- 修正仅限测试输入：对 URLEncoder 产生的空格加号替换为 `%20`，保留字面加号语义测试不变；生产 URLDecoder/bridge 行为不修改。
- 本次只改 integration-contract test path 与同步文档，不改 production source；继续只触发第一层 workflow，不匹配 Room workflow 的 production-source filter。等待 run #604 验证。未修改 workflow/总完成清单，不启动第二层，不构建 APK，不访问停用服务器或操作原始 APK/DEX/数据。

---

# 2026-12-30｜第五类编号 17 续：第一层 run #602 的三项失败断言校正与复跑

- 第一层 run #602（workflow 448736911）成功编译 integration-contract 主/测试源码并执行 1,316 tests；3 项失败均为测试预期与既有生产契约不一致：
  1. PPRule 提取按原版 TransUtils 保留 DOM TextNode 的全部空白；原 fixture 在 p 元素间插入格式化换行/缩进，却断言空白被丢弃。改为紧凑 HTML，继续验证嵌套文本与段落换行。
  2. WAP bridge 的 author 是可选字段；超长/无效 author 按 bounded-field 约定降级为空字符串，bookName 仍严格拒绝。更新测试以锁定空 author 行为。
  3. Canvas 交接模型不把图片 U+FFFC placeholder 保留在 ChapterContent.text；图片以独立 UTF-16 imageAnchor 记录，再由 Canvas projection 在同一 offset 生成 img。更新测试断言纯文本为“前后”，id/image anchor offset 均为 1，并验证最终 HTML 在两字之间输出 id 与图片。
- 新增 CookieStore opt-out、登录态隔离及重定向作用域回归在该轮 1,316 项测试中未出现在失败清单；本次复跑将进一步确认。
- 额外 workflow：同一次 main push 因 Room workflow 的 integration-contract production-source path filter 重叠，自动启动 Room run #16（workflow ID 463241372），非本次授权目标。KSP/schema export 成功；app Android test Kotlin compile 在既有 app 源码处失败（ACTION_SCROLL_LEFT/RIGHT、BookProgress、BadcatWapBridgeQueueLease、BadcatWapPageSessionRegistry、BadcatWapNavigationContextTracker 等 unresolved references），connected tests skipped，未启动 emulator。按仓库规则未取消，不计入第二层八大类验收。
- 本轮只修正 integration-contract test source，不改 production source；因此只命中第一层 workflow push paths，不再命中 Room workflow 的 production-source path。未修改 workflow/总完成清单；未构建 APK、未访问停用服务器或操作原始 APK/DEX/数据。

---

# 2026-12-30｜第五类编号 17 续：章节请求发布后再刷新导航状态

- 修复 `loadChapter()` 在新 `chapterLoadJob` 赋值前刷新按钮状态的问题。现在先创建并发布请求 Job，再刷新上一章/下一章按钮；finally 仍仅由当前 generation 清空 Job 并恢复按钮。
- 新增 Activity contract 回归锁定刷新顺序，源码 NOT RUN。该修复防止请求开始后导航按钮短暂保持可点击，不改变请求 URL 白名单、取消/generation fence、Host 校验或 Canvas 内容管线。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/APK/CI；未访问服务器、未修改原始 APK/DEX/原始数据、未修改 workflow 或总完成清单。

---

# 2026-12-30｜第五类编号 17 续：依据完整 DEX 调用链纠正小说分页/脚本边界

- 只读扫描原版业务 DEX：小说目录 `TransEngine.transList()` 读取 listRule.pageRule 并调用静态 TransUtils/JSoup 选择器；小说正文 `TransEngine.transContent()` 读取 contentRule.pageRule 并调用静态 RE/XPath 提取器。
- `pageJs` / `pageJsForSingleHtml` 的实际执行调用位于漫画内容/图片提取分支，包含 WebView JS bridge 与 JSON 图片 URL 结果；不能据此要求小说路径执行 JS。
- 完整业务 DEX 扫描未发现 `getNextPageRule()` 的非生成代码调用者。原版 1.5.0.5 没有可确认的小说 nextPageRule 分页实现。
- 修正先前过宽的 fail-closed：小说 TOC/正文仅按当前响应的静态 pageRule 提取；其他三个字段保留为规则元数据但按原版小说路径忽略。漫画/视频 dataType 仍拒绝进入小说解析器；不执行脚本、不猜 URL、不宣称多页兼容。
- 新增回归源码覆盖小说 listRule/contentRule 同时带有这些元数据时仍按静态 pageRule 提取。NOT RUN。

---

# 2026-12-30｜第五类编号 17 续：空锚点列表的不完整快照必须 fail closed

- 复核 Canvas projection 发现：图片/链接完整性标记仅在对应锚点列表非空时检查。若解析器丢失了全部锚点、列表为空但 `*AnchorsComplete=false`，projection 会把不完整正文误判为完整内容。
- 修正为无条件检查 image/link completeness 标记；新增空列表 + incomplete 标记的回归源码，确保即使没有剩余 anchor 也拒绝发布不完整文档。NOT RUN。

---

# 2026-12-30｜第五类编号 17 续：补齐 ProcessedBookContent session 快照回归

- 在既有 session 防御性复制回归中补上 `ProcessedBookContent.textList` 与 `effectiveReplaceRules`：验证写入后调用方清空原始列表不影响快照，读取后修改返回列表也不会污染下一次读取。
- 该项锁定前一修复中 `immutableCopy()` 的真实数据交接契约；回归源码已补，NOT RUN。

---

# 2026-12-30｜第五类编号 17 续：WAP session 完整保留 Canvas 锚点

- 生产审查发现 `BadcatWapPageSessionRegistry` 在存取 `ChapterContent` 时只复制图片锚点与分页 URL；后来加入的链接锚点和文档锚点没有进入快照副本，导致 WAP 章节虽解析出链接/fragment anchor，交给 Canvas 前却会丢失。
- 统一 `toSessionSnapshot()` 对 image/link/document anchors、next-page URL 列表做独立副本，并对 `ProcessedBookContent` 使用 `immutableCopy()`；补齐 link/document/next-page 数量边界，避免新字段绕过既有 session 限制。
- 扩展 registry 回归源码，验证写入后原始 mutable lists 清空不影响 session，读取副本被修改也不会污染后续读取。NOT RUN。

---

# 2026-12-30｜第五类编号 17 续：未恢复分页/脚本字段 fail closed

- 复核发现 WAP 静态 TOC parser 虽已拒绝非空 `nextPageRule`，但仍可能只执行 `pageRule` 而忽略同一 PPRule 中非空的 `pageJs` / `pageJsForSingleHtml`；正文 contentRule 也可能忽略这些字段或 `nextPageRule`。这会把部分规则静默当成静态单页规则。
- 现在 TOC 与正文入口统一检查三个未恢复字段：任一非空即返回 typed `UNSUPPORTED_RULE`，不执行 JS、不静默截断分页，也不把静态 selector 结果冒充完整结果。
- 新增 TOC 与正文回归源码，覆盖 `pageJs`、`pageJsForSingleHtml`、`nextPageRule`。NOT RUN。

---

# 2026-12-30｜第五类编号 17 续：空 fragment 归一化

- 链接目标以单独的 `#` 结束时，URI 的 raw fragment 是空字符串，不代表存在一个名称为空的锚点。Resolver 现在将空 fragment 归一化为 null，避免 WAP Canvas 把“当前文档”误报成“找不到本章锚点”；非空 fragment 与百分号解码/字面加号语义不变。
- 新增 resolver 回归源码，NOT RUN。TOC/正文多页仍保持 fail closed，未推断原版分页字段语义。

---

# 2026-12-30｜第五类编号 17 续：WAP 正文页内锚点原生定位

- ChapterContent 新增有界 ChapterDocumentAnchor（UTF-16 offset）；CssChapterContentParser 从正文 HTML 的 id 与传统 a[name] 收集目标位置，named-only anchors 不会误当成可点击链接。
- PPRule 静态 fragment 允许无 href 的 id/name 锚点，但仍拒绝空 href、非法 scheme 与事件属性。
- BadcatWapCanvasDocumentProjection 在对应 UTF-16 位置输出静态 id anchor；复用 LegadoPageHtmlSpannedParser 的 HTML id/name→source offset→Canvas anchorLayoutPositions 生产链。
- WAP Activity 对同章节 fragment 使用 anchorLayoutPositions + showLayoutPosition；跨目录章节 fragment 保存目标章节 URL/fragment，目标章节 Canvas layout 发布后一次性定位。未找到锚点显示明确状态，不回退 WebView。
- 新增 parser、PPRule、projection 与 Activity contract 回归源码，NOT RUN。TOC/正文多页抓取仍未闭合；没有足够原版 novel nextPageRule 执行证据，不猜测 URL 转换或脚本语义。

---

# 2026-12-30｜第五类编号 17 进展：WAP Canvas 链接锚点解析与点击

- PPRule 正文 fragment 现在仅放行有合法 HTTP(S) href 的普通 a 标签；javascript/data/file/无效 Host、事件属性、表单/媒体/嵌入控件仍 fail closed。
- pinned ChapterContent 新增 UTF-16 半开区间 ChapterLinkAnchor；CssChapterContentParser 在保留图片锚点的同时提取链接文字范围与解析后的绝对 URL，非法链接标记不完整，不能进入 Canvas。
- BadcatWapCanvasDocumentProjection 校验链接数量、范围、surrogate pair、重叠关系与目标 URL，再生成静态 a[href]；不执行网页 JS。现有 Legado HTML/Spanned/Canvas producer 已有 URLSpan→linkUrl→onLinkClick 链。
- WAP Activity 复用 LegadoPageLinkTargetResolver：目录中匹配的链接使用原生章节请求管线，外部 HTTP(S) 链接走 SourceOpenUrlConfirmActivity 确认；非网页 scheme 被拦截。本章 fragment 锚点仍明确提示暂未接入。
- 新增 PPRule、ChapterContent UTF-16、Canvas projection 和 Activity 回调源码回归，NOT RUN。任务17仍未整体闭合：TOC/正文多页规则语义尚未恢复，原版 novel nextPageRule 证据不足，不能推断分页 URL。

---

# 2026-12-30｜第五类编号 17 进展：TOC 白名单相邻章节原生获取

- 新增 WAP Canvas 阅读页上一章/下一章导航；目标只能来自当前 PPRule 目录快照的相邻章节 URL，不拼接 URL、不推断章节路径。
- 相邻章节通过 pinned Legado AnalyzeUrl 共享请求链原生获取。临时 BookSource identity 使用目标章节 URL，关闭 CookieJar；Referer 使用当前章节 URL，Cookie 仅从 WebView CookieManager 按目标章节 URL 查询，UA 使用 WebView 默认 UA。最终响应 Host 必须与目标 Host 相同，否则停止解析。
- 按最终响应 URL Host 选择离线 PPRule，静态 contentRule 提取后经 pinned CssChapterContentParser 形成 ChapterContent，写入有界 session 并更新内存 Legado models，复用现有 Canvas measured layout。请求 generation fence 与 Job cancellation 防止过期结果覆盖当前章节；不写 Room。
- 新增 Activity→AnalyzeUrl→PPRule→ChapterContent→Canvas 源码契约回归及目标章节请求上下文回归；均 NOT RUN。只覆盖目录已有的相邻章节直链；JS 渲染、跨 Host redirect、缺失 Host 规则明确失败。
- 任务17仍未整体闭合：TOC/正文多页规则语义与 Canvas 链接锚点/点击仍未完成；不猜测 nextPageRule/pageJs/URL 转换。

---

# 2026-12-29｜第五类编号 17 进展：WAP 图片请求按目标 Host 传递上下文

- Canvas 图片尺寸预取与实际图片缓存下载统一使用逐图片请求上下文：以图片自身 HTTP(S) URL 为临时 Legado source identity，Referer 使用当前章节 URL，Cookie 仅从 Android WebView CookieManager 按该图片 URL 查询；不把书籍 Host Cookie 复制到 CDN/跨 Host 图片请求。
- 临时 BookSource 的 CookieJar 关闭，避免再合并 Legado 的另一份 CookieJar；请求头仅短暂存在于内存，不写入 WAP session、Room 或日志。拒绝非 HTTP(S)、带 userinfo URL、换行注入及超长请求头；无目标 Host Cookie 时不借用书籍 Host Cookie。
- 已接入 LegadoPageLayoutInputResolver 的尺寸下载路径和 LegadoPageReaderView 图片缓存下载路径；新增纯 JVM 请求上下文回归源码及 Activity→Canvas 调用契约。NOT RUN。
- 任务17仍未整体闭合：TOC/正文多页抓取、下一章原生获取、Canvas 链接锚点/点击仍待追踪真实页面/上游契约；不猜测原版未恢复的 nextPageRule/pageJs 语义。

---

# 2026-12-29｜第五类编号 16：WAP Canvas 阅读样式接入共享阅读偏好

- 修正独立 WAP Canvas host 将正文字号固定为 18sp、行距固定为 1.15 的问题；启动时读取与主原生阅读器相同的 `badcat_reading_progress` SharedPreferences，复用 `reader_text_size`（14–32sp）与 `reader_line_spacing`（1.0–2.0）设置。
- 标题字号与章节编号字号继续基于实际正文字号和 pinned ReadBookConfig 规则计算；分页测量使用相同的行距偏好。没有引入第二套偏好键或改写用户已有设置。
- 新增 Activity→Canvas contract 回归断言，覆盖共享偏好读取、边界限制及实际 layout request 消费。回归源码 NOT RUN；未运行测试/构建/API28/API35/APK/CI。

---

# 2026-12-29｜第五类编号 15：WAP 单章接入原生 Canvas 阅读器

- WAP 章节解析成功后自动交给独立 BadcatWapReaderActivity；Activity 使用有界 detail+chapter session 中的 ChapterContent，创建仅在内存中的 pinned Legado Book/BookChapter/BookSource 与 ProcessedBookContent，复用现有 LegadoPageLayoutInputResolver、LegadoPageReaderLayoutCoordinator 和 LegadoPageReaderView.submitChapter。不写 Room，不改全局 ReadBook/ChapterProvider，不恢复正文 WebView。
- 新增 BadcatWapCanvasDocumentProjection，把结构化正文与 UTF-16 image anchors 投影为静态 HTML image nodes，并提供原文 UTF-16 boundary → generated HTML UTF-16 offset 映射；正文/属性转义、图片 URL、alt、offset、surrogate pair、click script 与输出大小均有边界校验。链接/交互控件、图片点击脚本、不完整图片锚点 fail closed。
- 已闭合：已解析单章的原生 Canvas 显示与图片锚点坐标映射。未闭合：WAP TOC/正文 nextPageRule 多页抓取、下一章原生获取、链接锚点交互与完整跨 Host 图片请求上下文。回归源码 NOT RUN；未运行测试/构建/API28/API35/APK/CI。

---

# 2026-12-29｜第五类编号 14 进展：TOC 章节导航与正文 PPRule 原始页面解析

- 目录 URL 作为主框章节导航 allowlist；canonical detail URL 与 active chapter URL 分离，章节 redirect 不覆盖 detail identity，非目录链接不会被误认成章节。
- 章节 DOM 完成后按最终 Host 选择离线 PPRule contentRule；静态 XPath fragment 安全检查后由 pinned `CssChapterContentParser.parseRenderedContent` 转为 UTF-16 文本与图片锚点，按 detail+chapter 双键写入有界进程 session，不保存 raw HTML/Cookie/账号。
- 已形成搜索→onBookInfo→详情 PPRule→目录 allowlist→章节→正文 PPRule→ChapterContent 图片锚点 session 的生产调用链；Legado model-backed Canvas handoff、链接锚点、多页 nextPageRule 未完成。回归源码 NOT RUN。

# 2026-12-29｜第五类编号 14 进展：网页目标页首次接入 Host PPRule 静态解析

- WAP `onBookInfo` 目标导航到达后，`WebViewActivity` 只对目标 URL 对应的完整页面采集有界 `documentElement.outerHTML`，经 ViewModel 读取离线 Catalog exact Host，再调用纯 JVM `BadcatWapPageParser`；解析结果进入有界进程内 `BadcatWapPageSessionRegistry`，不保存原始 HTML、Cookie 或账号信息。
- Parser 按原版 TransUtils 已恢复子集处理小说详情名/作者、XPath 目录 Element 的直接 href/text、URL 解析/去重/原 XPath 顺序；章节页 contentRule 只返回安全静态 HTML fragment，含链接/表单/媒体/onclick 时 fail closed。未猜测 URL 转换、Referer 例外、pageJs 或 nextPageRule；nextPageRule 明确返回 unsupported。
- 该接入目前可在 WebView 目标页识别并展示解析出的章节数/目录缺口；WAP session 到 SourceBookActivity/Canvas 的独立 engine/章节内容加载尚未接通，不能称为网页小说已可原生阅读。Parser/registry 回归源码 NOT RUN。

# 2026-12-29｜第五类编号 14 进展：WAP queue 回包跨导航竞态闭合

- 原版点击回调在同一 JS 任务中先 `callHandler('onBookInfo')` 再 `location.href`；隐藏 iframe 的 queue return 可能在主页面已开始导航后才到达。仅按当前 URL 校验会丢失书名/作者，直接放宽为整个 WAP 会话又会允许后续任意页面伪造 bridge 回包。
- 新增一次性、5 秒、按搜索文档 generation 绑定的 queue lease：仅由当前已注入搜索页的 queue signal 创建；允许回包在同一搜索页或紧随其后的目标主框导航/重定向链到达；拒绝无 lease、过期、其他页面与重放；`getUserInfo` 回包仍只在原搜索文档活跃时发送。
- 对照固定上游 WebViewClient 主框导航回调，仅用 `WebResourceRequest.isForMainFrame/isRedirect` 区分目标主框与资源/普通导航；Legado 普通 WebView 生命周期不改变。新增 lease 纯 JVM 回归源码，NOT RUN。

# 2026-12-29｜第五类编号 14 进展：WAP 资产、入口与导航隔离加固

- 原版 field-4 WAP 搜索 bundle 已入库为 `search-bundle.js.br`（195,487 bytes）；解压后 405,134 bytes，MD5 `1e7d142a1aec84b48932c50c9e73111b`、SHA-256 `7dd26672e47a29c260d6b7cc5ca0aab8fac424824c298ea4a56e0eb93b411926`；另保留 field-7 2,379-byte secondary script。Asset Store 在 IO 线程校验压缩解码 SHA-256、原 protobuf MD5、字节数和四个 injector 入口。
- 搜索页顶部“网页”入口已接到 `WebViewActivity` 的显式 opt-in；仅四个受支持搜索页注入原版 bridge 与 WAP bundle，Legado 书源 WebView/普通网页/CSS 预览不注入。
- 本轮加固：脚本执行前按当前 document URL 做 JS 内部 fence，并以 page-generation + URL 二次校验，防止延迟回调把 bridge/search bundle 注入到后续小说详情页；queue transport 仅在当前仍是受支持搜索页且 bridge document URL 一致时生效。导航 tracker 只把显式 HTTP redirect 视为同一目标链，普通用户链接不再改写所选书籍 Host；同搜索 Host 的书籍详情 URL 不再被误判为搜索结果页。
- 原版 WAP 网页详情/目录/正文 Host PPRule 会话、结构化章节/图片/链接锚点与 Canvas handoff 仍未闭合；不得把“搜索净化脚本能注入”说成“网页小说可原生阅读”。验证仍 NOT RUN。

# 2026-12-29｜第五类编号 14 当前进展：原版 WAP bridge 匿名回包

- 根据 APK 原版 WAP bundle 的真实调用，补齐 `getUserInfo` bridge 请求：只接受空对象 data 和严格 callbackId；Native 回传空 `us`/`distinc_id` 匿名资料，不读取或暴露真实账号标识。`onBookInfo` 仍单独做字段边界校验。
- 该改动只闭合 bridge 协议，不代表原版 `js.proto` 已入库、WAP 搜索脚本已注入或网页阅读链已完成；二进制资源阻塞与剩余任务以第五类编号14记录为准。未运行测试/构建/CI。

# 2026-12-29｜第五类编号 13：主线回归修复补记（恢复离线 PPRule 生产调用链）

- 对照 task 11 的已接入状态与 main tree，发现提交 `24ff3b28cf247b1543f840cb055841bc1bc7755e` 在保留 `BookChapterList` PPRule 调用的同时，删除了 `trans.proto.br`、`BadcatPpRuleCatalogStore`、应用启动预加载以及 `BookInfo`/`BookContent` 两条生产接入；导致目录链引用缺失类、真实 Host 规则无法加载，详情/正文静默退回 Legado。
- 从已验证历史 Git blob 恢复原版 `trans.proto.br`（69,736 bytes；SHA-256 `501121cc2ef0b2c927b7f18da803ac3e62c21cd01abe7f23d08fb2056b4adffd`），恢复 AssetManager 有界解码/缓存、启动预加载、普通源详情书名/作者与正文 raw HTML PPRule hook；保留 Legado selector fallback、JS 源隔离和交互链接 fail-closed。
- 将 `WebViewJavascriptBridge.js` 从重建兼容副本替换为原版 APK 中提取的 5,530-byte 脚本；queue transport 仍只允许 `onBookInfo`，不开放任意 handler。
- 静态调用链和文件/资产摘要核对完成；Gradle/JUnit/Robolectric/Instrumentation/API28/API35/APK/CI 均未运行。未修改 workflow、未访问服务器、未操作原始 APK/DEX/数据。总完成清单的验证栏未改写。

# 2026-12-29｜第五类专属编号 13：接入原版 WAP JSBridge queue transport 与 onBookInfo 上下文

- 非 reader WebView 仅在显式 `badcat_wap_search` 模式下加载原版协议兼容的 `WebViewJavascriptBridge.js` 副本；拦截 `yy://__QUEUE_MESSAGE__/` 后调用 `_fetchQueue()`，再拦截 `yy://return/_fetchQueue/<payload>`。未知或畸形 `yy://` 不交给外部应用。
- 新增纯 JVM queue 解码契约：只分派 `onBookInfo`，只接受 JSON 字符串中的书名/作者，限制队列/字段大小和消息数；不暴露任意 JS handler，不执行网页提供代码。
- `WebViewModel` 将回调元数据绑定到其后的真实 HTTP(S) 导航 URL，并随重定向更新最终 Host；返回搜索结果页不会覆盖已选小说的 Host。
- 本条只闭合 native bridge transport 与目标页面身份上下文。原版 WAP `js.proto` 搜索 bundle 尚未入库/注入；网页详情/目录/正文 PPRule 和 Canvas 交接仍未闭合。不得宣称网页搜索净化链已经可用。
- 测试源码已补但未运行；未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK，未修改 workflow，未访问服务器或修改原始 APK/DEX/数据。
- 下一条第五类专属编号：14。

# 2026-12-29｜第五类专属编号 12：恢复原版 WAP JSBridge queue 与 onBookInfo 原生回调契约

- 原版 APK 的 `WebViewJavascriptBridge.js` 通过隐藏 iframe 发出 `yy://__QUEUE_MESSAGE__/`，随后由 `_fetchQueue()` 将 JSON 消息队列编码到 `yy://return/_fetchQueue/<payload>`；这不是普通外部 Scheme，也不能交给系统浏览器。
- DEX 方法级证据：`com.github.lzyzsd.jsbridge.BridgeWebView.flushMessageQueue()` 调用 `javascript:WebViewJavascriptBridge._fetchQueue();`；`com.github.lzyzsd.jsbridge.b.b(String)` 识别 `yy://return/_fetchQueue/` 并解析返回队列。原生 `WebViewInjectHelper.registerWebViewHandler()` 注册 `onBookInfo`，处理链为 `handleOnBookInfo(String)` → 解析 `JsBookInfo` → 写入 `search.b.a.b` 持有的对象；模型字段只有 `bookName`、`author`。
- WAP bundle 的点击处理先调用 `onBookInfo`（JSON 字符串仅含书名/作者），再执行 `location.href = data-hostUrl`。因此元数据消息与目标网页导航是两个相邻但独立事件；后续 PPRule 必须以真正导航后的最终 Host 选规则，不能把搜索页 Host 当成目标 Host。
- 当前 app 的 `WebViewActivity.CustomWebViewClient.shouldOverrideUrlLoading` 仅放行 HTTP(S)、处理 legado/yuedu 导入，其余 Scheme 提示跳转外部应用；没有 `yy` queue transport、`_fetchQueue` 取队列或 `onBookInfo` handler。仓库也没有原版 `js.proto` / `WebViewJavascriptBridge.js` 资源。单纯注入 WAP bundle 会把 bridge 消息误送外部应用，无法形成点击链。
- 本条闭合的是原版协议和原生回调的 DEX 证据恢复，不代表 app 已接入。下一步先在非 reader WebView 建立受限 queue transport 与 WAP 页面上下文，再可靠打包原版资源；之后才接目标页面详情/目录/正文 Host PPRule 和 Canvas 结构化交付。AdBlock/AdMark 与 PPRule 继续使用独立 handler/规则域，不因共用 transport 而合并。
- 仅只读原版 APK/DEX 与 GitHub 源码；未运行测试、构建、APK、CI，未修改 workflow、未访问服务器、未修改原始 APK/DEX/原始数据。
- 下一条第五类专属编号：13。

# 2026-12-29｜第五类专属编号 11：普通 Legado 目录原始 HTML 接入 Badcat listRule

- 普通源 BookChapterList 每个目录响应页都按最终 redirectUrl Host 读取离线 Catalog；仅小说 dataType=0 且 listRule 是已验证 XPath 时，先在原始 HTML 选择目录节点，再交给 pinned Legado TocRule 的 chapterName/chapterUrl/VIP/pay/updateTime/volume/wordCount 字段规则解析。
- PPRule 无匹配、无节点、非 XPath、节点类型不支持或字段解析为空时，回退原 Legado chapterList 选择器；多页 nextTocUrl、请求、并发、书籍/章节绑定、source `-` 顺序和 book.getReverseToc() 保持 Legado 现有实现。JS 书源仍在 WebBook 分派到 JsSourceBook，不进入此普通源 hook。
- 原版 DEX 的 TransEngine.transList 通过 TransUtils XPath 选择 Element，读取节点 href/text 生成 Chapter；isListReverse 的已恢复调用者位于漫画/视频链，不能据此把 chapterIsReverse 套用到小说目录。本实现不猜测小说反转语义，也不改变 Legado 的目录排序。
- 新增 XPath 目录节点类型/顺序/无命中/RE fail-closed 回归源码，以及普通源生产接线和 JS 分流 contract 源码；同步修正上一条详情 contract 测试对 suspend helper 签名的断言。测试未运行；Gradle/JUnit/Instrumentation/API28/API35/APK/CI 未运行。
- 提交基线：3c6ee0bb9469bb29f324bbbf8d37c0d798d8975e；代码提交使用 [skip ci]，未启动 CI；未访问服务器、未修改 workflow、未修改原版 APK/DEX/原始数据。

---

# 2026-12-29｜第五类专属编号 10：目录加载强制切换 IO，避免正文/详情冷启动阻塞

- 将 BadcatPpRuleCatalogStore.load 改为 suspend，并在内部统一 withContext(Dispatchers.IO) 执行 AssetManager 读取、Brotli 解压和 protobuf 目录解码；进程缓存命中仍直接返回，不重复解码。
- 普通源 BookContent 正文 helper 与 BookInfo 详情 helper 同步改为 suspend 调用，确保即使启动预加载尚未完成，首次正文/详情触发的冷加载也不会在主线程执行。应用启动预加载仍沿用同一入口。
- Robolectric 资源测试改为 runBlocking 调用 suspend loader。未运行测试/构建/设备/CI。
- 提交基线：bbf215e2132cd2a7b7230b3465ff43b6f98e0f23；使用 [skip ci]，不触发 CI。

---

# 2026-12-29｜第五类专属编号 9：接入普通 Legado 详情页书名/作者 PPRule

- 普通源 BookInfo.analyzeBookInfo 在完成既有 Legado 详情字段解析后，使用同一原始详情 HTML、最终响应 URL Host 查找离线 Catalog；仅小说 dataType=0 时分别执行 bookNameRule/authorRule，沿用 BookHelp.formatBookName/formatBookAuthor，并尊重 canReName 与已有字段。
- 书源请求、重定向、登录检查、Legado 详情其他字段、目录 URL/tocHtml、JS 书源分派均不变；无规则、Host 不匹配、规则失败或不适用媒体类型时保留 Legado 解析结果。
- 同步修正任务 8 的 @Throws 注解归属，确保仍标注原私有 suspend 正文解析方法。
- 新增详情 raw-response→PPRule identity fields 调用顺序 contract 回归源码。测试未运行；Gradle/JUnit/Instrumentation/API28/API35/APK/CI 未运行。
- 详情/正文普通源路径已有局部 PPRule 接入；TOC listRule、网页搜索/WAP 双路径、JS typed raw-response、PPRule URL/Referer/pageJs/nextPageRule、Canvas link-anchor/source-map 仍未闭合。
- 提交基线：53fc7bb1760a17a6c1830e446dc3aacf57d408ae；提交使用 [skip ci]，未启动 CI；未访问服务器、未修改 workflow 或原版 APK/DEX/数据。

---

# 2026-12-29｜第五类专属编号 8：普通 Legado 正文原始 HTML 阶段接入 Host PPRule

- 在 pinned Legado 普通源 BookContent 每页原始响应处理阶段，使用最终响应 URL 的 Host 查找离线 Catalog；仅小说 dataType=0、已恢复 XPath contentRule、实际命中且产生非空内容时，选取首个匹配 HTML 节点，再交给既有 HtmlFormatter/图片锚点解析链。
- 接入位置位于 Legado ContentRule.content 选择之前；无规则、Host 不匹配、解析失败、空命中或不支持规则均回到原有 Legado ContentRule 路径。书源请求、重定向、登录检查、分页请求、WebBook/BookHelp token 与缓存所有权不变；JS 书源没有被改动。
- 当前 Canvas 正文模型尚无链接锚点，因此若 PPRule 选中的片段含 a/area、表单控件、媒体/嵌入元素或 onclick，拒绝应用 PPRule 并走既有 Legado 解析路径；不声称链接已保留。音视频、在线文本、卷目录和 bookUrl/tocHtml 特殊入口不应用该小说正文规则。
- 新增 PPRule HTML fragment 提取回归与普通源 raw-response→PPRule→Legado selector 顺序 contract 回归源码。测试未运行；Gradle/JUnit/Instrumentation/API28/API35/APK/CI 未运行。
- 本次仅完成普通 Legado 源正文页的保守 Host PPRule 入口；网页搜索/WAP 路径、详情/目录字段规则、PPRule URL 转换/Referer、pageJs/nextPageRule、JS 源 typed raw-response、Canvas 链接锚点和 source-map 映射仍待闭合。
- 提交基线：5704d20cf32b9a0f6e1d98df485d8de1e8e1aab4；提交使用 [skip ci]，未启动 CI；未访问服务器、未修改 workflow 或原版 APK/DEX/数据。

---

# 2026-12-29｜第五类专属编号 7：纳入原版离线规则资产并接入 Android AssetManager

- 用户上传的 Base64 传输文件已读取；92,984 个 Base64 字符解码为 69,736-byte Brotli 资源，SHA-256 为 501121cc2ef0b2c927b7f18da803ac3e62c21cd01abe7f23d08fb2056b4adffd，与此前工作容器核验值一致。
- 将真实二进制资产加入 app/src/main/assets/pprule/trans.proto.br；新增 BadcatPpRuleCatalogStore，通过 Android AssetManager 加载并调用有界 Brotli/SHA-256 decoder；应用启动 IO 路径加载并记录 typed failure。Catalog 成功后缓存为进程级只读快照。
- 新增 Robolectric 生产资产加载回归源码，断言版本 1、1,583 个 Host 和进程缓存身份。测试未运行；Gradle/JUnit/Instrumentation/API28/API35/APK/CI 未运行。
- 当前闭合的是离线资产入库与 Android AssetManager 目录加载，不代表 PPRule 已接入网页详情/目录/正文或 Legado 原始 HTML 请求阶段；Host 生产路由、结构化链接/图片锚点与 UTF-16 source-map 仍待继续。JS 书源仍保持 fail-closed；不恢复正文 WebView。
- 提交基线：f6df2ce9d04853074f2ac0306ac6260803f8a435；本次提交使用 [skip ci]，未启动 CI；未修改 workflow、未访问服务器或修改原版 APK/DEX/数据。

---
# 2026-12-29｜第五类专属编号 6：修正离线 Brotli 解码边界细节

- SHA-256 十六进制输出显式按无符号字节格式化；解码器负责关闭传入的压缩资源流。
- 修正扩张测试注释：测试数据实际为 ASCII '0'，不是零值字节。
- 用户上传的 trans.proto.br 已在本轮工作环境读取并核对，69,736 bytes，SHA-256 501121cc2ef0b2c927b7f18da803ac3e62c21cd01abe7f23d08fb2056b4adffd；但尚未进入仓库，AssetManager 和生产页面链路仍未接入。
- 回归源码已同步；Gradle/JUnit/Instrumentation/API28/API35/APK/CI 未运行；未修改 workflow、未访问服务器或操作原版 APK/DEX/数据。

---

# 2026-12-29｜第五类专属编号 5：加入有界 Brotli 规则资产解码入口

- 新增 BadcatPpRuleAssetDecoder：压缩输入上限 256 KiB、解压输出上限 8 MiB，并对解压后的 Protobuf 字节执行固定 SHA-256 校验；通过校验后才交给现有 Catalog。
- 增加压缩流损坏、摘要不符、输入超限和解压炸弹回归源码；未执行 Gradle/JUnit 验证。
- 资产仍未进入仓库：当前 GitHub 文件写入接口不能从本地容器路径直接上传二进制；本轮不伪造资源路径、不把压缩数据转成不完整文本。应用仍不能加载 1,583 条真实规则，下一步须先可靠入库，再接 Android AssetManager。
- 未接生产页面链路；未运行构建/CI/API28/35/APK；未修改 workflow、未访问服务器或原版 APK/DEX/数据。

---

# 2026-12-29｜第五类专属编号 4：恢复原版 PPRule 规则资产并纠正 wire 字段映射

- 从 Library 全量分页找回原版 APK；核对 SHA-256 `a62c16d99547854ff313f229649762f2d7898b4e2e0dc66574df4c43fa62480e`，只读提取 `assets/trans.proto`（802,268 bytes，SHA-256 `670345711e927030cdad0d98082f73d17778fc6e40a708e74159abc5ca79ed3e`）。
- 规则统计：1,583 Host；小说/漫画/视频 dataType 0/1/2 分别 1,425/83/75。修正 decoder：wire field 4 是 PC2WAP，field 5 是 WAP2PC。
- 已有离线 catalog/Host exact-match 与小说 XPath TextNode 提取子集；原始资产尚未提交到项目 assets，PPRule 尚无真实生产调用点。详情见 `docs/task-registers/05-PPRULE.md` 和 `docs/badcat-original-purification-evidence.md`。
- 测试源码已同步，Gradle/JUnit/CI/API28/35/APK 未运行；未修改 workflow、未访问服务器或改动原始 APK/DEX。
---

# 第二类最新迁移补记｜823

- Canvas HTML whitespace 补齐 `white-space: break-spaces` 安全子集：只接受孤立内部 U+0020 空格，复杂连续/首尾空格、TAB/form-feed 与自动换行边界仍 fail closed；source-map 双向映射契约补强。文档同步准确列出 pre/pre-wrap/pre-line/nowrap/break-spaces 支持边界。详见 `docs/task-registers/02-READER-823.md`。

---

# 第二类最新迁移补记｜822

- 旧正文 WebView 已退役后，native HTML/CSS/image pipeline 中的旧 fallback 方法名、注释和测试描述同步改为“unsupported native content / fail closed”；不改变实际支持范围和 unsupported reason。CSS 编辑器 WebView preview、非 reader WebView、图片解码内部 fallback 与历史 DOM anchor 迁移保留。详见 `docs/task-registers/02-READER-822.md`。

---

# 第二类最新迁移补记｜821

- 统一必读规则：正文 reader WebView renderer/fallback 已在818/819退役，不得恢复；未迁移的高级 HTML/CSS/资源在 Canvas 中明确提示并继续原生迁移；非 reader WebView/第四类 adapter 与历史数据保留。AGENTS 删除重复旧门槛，总完成清单中的旧退役门槛标为历史快照；历史任务正文不改写。详见 `docs/task-registers/02-READER-821.md`。

---

# 第二类最新迁移补记｜820

- 正文 WebView renderer 已退役；第四类通用 WebView 注入 adapter 仍供非 reader host 使用。移除 adapter lifecycle 中无效的 `hasScript` 参数，并清除对已删除 `LegacyReaderWebViewHost`、reader DOM restore/shared JS lease 的注释耦合；保留 `requiresWebViewForUrl` 非 reader capability query、AdMark/AdBlock coordinator 和 CSS preview。验证 NOT RUN。详见 `docs/task-registers/02-READER-820.md`。

---

# 第二类最新迁移补记｜819

- 删除任务818后无生产 owner 的 ScopedWebViewJavascriptExecutor 及专属测试；ReadAloudReaderScrollState 去除旧 WebView programmatic-scroll generation/onScrolled/onIdle，只保留 speech-follow invalidation。ReaderCssDocument 删除无调用者的 hasActiveCss/activeCss HTML CSS builder，保留 nativeCss/renderRules 与 CSS editor preview。非 reader WebView、第四类净化、历史 viewport anchor 保留；验证 NOT RUN。详见 `docs/task-registers/02-READER-819.md`。

---

# 第二类最新迁移补记｜818

- 删除正文阅读器旧 WebView renderer/fallback、HTML document builder、DOM viewport/link/touch/scroll/page navigation 及旧像素进度链；正文仅由 Canvas 显示，不支持的内容明确提示。保留非阅读器 WebView（书源规则、应用内浏览器、CSS 编辑器预览）和 ReaderCssDocument 的 Canvas CSS 投影。
- 不清除历史偏好/书签/进度；仍可解析的历史 paragraph viewport item/offset 映射为 Canvas anchor，旧 DOM-only 书签明确提示无法恢复。详见 `docs/task-registers/02-READER-818.md`。源码静态复核；验证 NOT RUN。

---
# 第二类最新迁移补记｜817

- 旧 WebView 不再拦截章节链接或执行 DOM fragment scroll；Canvas fragment navigation 与 native anchor map 保留。详见 `docs/task-registers/02-READER-817.md`。

---
# 第二类专属编号 816｜删除旧 DOM-only 书签恢复与保存分支

- 新书签仅保存 Canvas native page/source UTF-16/viewport anchor；旧 DOM-only 书签提示无法恢复、不创建 WebView pending request。删除 DOM bookmark helper 与 pendingBookmark state group；旧持久化记录不清除。验证 NOT RUN。详见 `docs/task-registers/02-READER-816.md`。

---

# 第二类专属编号 815｜删除旧 WebView page-finished bookmark/viewport restore 链

- 删除旧 page-finished bookmark/viewport restore 和 adapter；reader host callback 暂设 no-op。Canvas 跨章节 fragment 继续通过 native anchor layout map 定位；旧 DOM bookmark/viewport preferences 保留但不再恢复。验证 NOT RUN。详见 `docs/task-registers/02-READER-815.md`。

---

# 第二类专属编号 814｜移除阅读器 AdBlock/AdMark WebView 注入 callback

- Reader/detail 不再持有 BadcatWebViewPurificationAdapter；page-finished callback 直接执行仍暂留的 bookmark/viewport restore，不再注入或等待 AdBlock/AdMark 脚本。保留 coordinator/URL policy 供非 reader WebView。验证 NOT RUN。详见 `docs/task-registers/02-READER-814.md`。

---

# 第二类专属编号 813｜解除 Badcat DOM 净化策略对 Canvas 阅读的阻断

- Canvas layout 不再因 `requiresWebViewForUrl` 判定而 return/等待旧 fallback；章节继续进入 native CSS 与 page layout。保留 URL policy 供非 reader WebView。后续任务继续移除 reader-side page-finished injection/host。验证 NOT RUN。详见 `docs/task-registers/02-READER-813.md`。

---

# 第二类专属编号 812｜删除 DOM anchor state 中的孤儿迁移 lease 字段

- 删除 DOM anchor state 中无消费者的 pendingLegacyScrollMigration chapter/document fields 和 clear method；state test 保留 highlight identity fence。其余 bookmark/viewport/native fallback state 与持久化 keys 不变。验证 NOT RUN。详见 `docs/task-registers/02-READER-812.md`。

---

# 第二类专属编号 811｜删除 PageFinishedRestoreAdapter 中的孤儿像素迁移分支

- 删除 planner 的 migration lease matching、readLegacyScrollY 与 stale viewport suppression；Activity 不再传旧 scrollY reader，bookmark/viewport fallback 继续保留。State 中仅剩两个无消费者 lease 字段，下一任务删除。验证 NOT RUN。详见 `docs/task-registers/02-READER-811.md`。

---

# 第二类专属编号 810｜切断旧像素进度迁移的 Activity 生产入口

- 删除 Activity 的 `LegacyReaderPositionMigration` producer/lease callback、`shouldMigrateLegacyScrollPosition` 与 Canvas layout prepare/reload 分支；pause/save 不再等待 WebView viewport callback。保留现有 bookmark viewport callback 与持久化 keys。State/PageFinishedRestoreAdapter 的迁移字段与分支已无 producer，下一任务继续物理删除。验证 NOT RUN。详见 `docs/task-registers/02-READER-810.md`。

---

# 第二类专属编号 809｜移除高亮定位与正文搜索的 DOM/WebView 导航分支

- 日期：2026-12-28；基于 main `d10a9941cbea0580980db635bc322ba0c4324515`；承接任务808；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 任务806已关闭正文 WebView renderer 创建/加载入口。复核发现 Activity 仍在待定位高亮和正文搜索结果路径保留 DOM viewport restore、WebView `findAllAsync/findNext` 分支；这些路径没有可用 renderer owner，且与 Canvas 已有 source UTF-16 → layout position 映射重复。
- 清理：高亮定位只使用当前 Canvas layout 与 sourceLayoutMap；正文搜索只使用 ReaderContentSearch anchor、LegadoPageReaderProgress.layoutPosition 和 Canvas range selection。原生布局仍在执行时保留 request 并等待完成；布局结束后不可用则明确提示并清除过期请求，不再等待不存在的 WebView，也不静默保留旧 DOM 操作。
- 回归：扩展 SourceChapterActivity contract，锁定两条生产方法不引用 WebView body、DOM viewport adapter、findAllAsync/findNext，并验证 Canvas 映射与选择调用仍存在。保留章节身份、UTF-16/source-map 和搜索锚点校验。
- 边界：本任务不删除仍有其他 Activity 调用点的 DOM 书签/视口迁移、WebView host、page-finished/净化适配器和 HTML builder；不改动持久化的旧 scrollY/viewport key。验证 NOT RUN；未构建 APK、未启动/取消 CI、未修改 workflow、未访问服务器或操作原始 APK/数据。
- 下一条第二类专属编号：810。

---

# 第二类专属编号 808｜移除旧 WebView 阅读进度计算器

- 任务806/807已切断正文 WebView 主入口并移除 DOM 朗读适配器。任务808继续移除 Activity 中仅供旧 WebView 使用的滚动进度计算分支，以及独立的 `ReaderProgressMetrics` 生产类和单测；阅读进度显示现在只从 Canvas 的 page/source-layout 坐标计算，不再读取 WebView 的 scrollY/contentHeight/scale。
- 保留原生进度百分比、页数、章节位置和持久化 UTF-16 位置路径；未改写旧 SharedPreferences 数据。旧 WebView 位置保存、书签/视口迁移、host/page-finished/净化链仍待后续按依赖清理。验证 NOT RUN。详见 `docs/task-registers/02-READER-808.md`。

---

# 第二类专属编号 807｜删除旧 DOM 朗读高亮适配器

- 任务806关闭正文 WebView fallback 后，旧 DOM 朗读高亮分支已无可用 renderer owner。任务807移除 Activity 对 `LegacyReaderDomReadAloudAdapter` 的字段、创建、调用和清理依赖；朗读高亮仅保留 Canvas 原生位置映射与绘制，未就绪/不可用时不再尝试 DOM。
- 删除旧 DOM adapter 与仅测试该 adapter 的专属测试；增加 Activity contract 锁定朗读高亮只调用 Canvas。旧 WebView host、DOM 书签/视口迁移、page-finished/净化和 HTML builder 尚未删除，不能视为旧阅读器全部物理清理完成。验证 NOT RUN。详见 `docs/task-registers/02-READER-807.md`。

---

# 第二类专属编号 806｜强制 Canvas-only 并关闭阅读器 WebView fallback

- 用户确认接受旧 DOM/像素书签迁移、特殊 HTML/CSS/动画资源浏览器兼容、DOM 朗读高亮及阅读页 AdBlock/AdMark 注入暂时丢失。任务806关闭 native layout 失败后的 WebView 创建/加载，改为明确不可用状态；旧 DOM 书签无法映射时明确提示。
- 这是生产入口切断，不是旧代码物理删除完成：Activity 历史方法/字段/调用、HTML builder、DOM adapters、host 和专属测试尚待任务807继续清理。NOT RUN。详见 `docs/task-registers/02-READER-806.md`。

---

# 第二类专属编号 805｜文件前缀恰好在 PNG chunk 边界截断时保守回退

- 第二类任务805：修复动画图片文件探测在 1MiB 前缀恰好落在 PNG chunk 边界时仍会漏检的问题。文件探测现在把“文件还有未读取字节”显式传入有界格式扫描；PNG 尚未到 IDAT/IEND/acTL 时按不确定处理，WebP 同样考虑截断前缀且未见 VP8X 的情况。新增精确 1MiB 边界 APNG 缓存文件回归源码。NOT RUN。详见 `docs/task-registers/02-READER-805.md`。

---

# 第二类专属编号 804｜动画图片元数据探测超限时安全回退

- 第二类任务804：修复动画格式有界探测的 false-negative。PNG 在 acTL 前遭遇 chunk 数/字节扫描上限、WebP 声明的 chunk 跨越 1MiB 探测前缀时，之前可能把未检查完整的图片误判为静态图；现在区分已确认静态与探测不完整，遇到仍有未扫描数据的情况 fail-closed 回 WebView。新增延迟 acTL、超大 PNG 元数据、超大 WebP chunk 回归源码。NOT RUN。详见 docs/task-registers/02-READER-804.md。

---

# 第二类专属编号 803｜保留 APNG 与动画 WebP 的浏览器动画语义

- Canvas 图片链现在在 data URI、远程缓存文件及 EPUB/MOBI 归档资源中识别 GIF/APNG/动画 WebP；静态 PNG/WebP 仍可进入 Canvas，动画资源在尺寸发布前走 WebView。新增有界 chunk sniff 与 JVM 回归源码。验证 NOT RUN，详见 docs/task-registers/02-READER-803.md。

---

# 第二类专属编号 802｜保留 EPUB/MOBI 无扩展名 GIF 的动画兼容

- EPUB 普通资源/OPF cover 与 MOBI/KF8/PDB 无扩展名 GIF 现在由只读图片元数据同时返回尺寸与 GIF signature；Resolver 在发布 Canvas layout 前回 WebView。兼容 Size API 保留，回归源码已补，NOT RUN。详见 docs/task-registers/02-READER-802.md。

---

# 第二类专属编号 801｜保留缓存与远程 GIF 图片的浏览器动画语义

- GIF data URI、常见 .gif URL，以及尺寸解析后识别出的 extensionless/伪装扩展缓存 GIF 均回到 WebView，避免 Glide.asBitmap 丢失帧时序；回归源码已补，NOT RUN。归档内部无扩展名 EPUB/MOBI 资源已由任务802闭合。详见 docs/task-registers/02-READER-801.md。

---

# 第二类专属编号 800｜保留 GIF data:image 的动画兼容

- GIF data URI 不再进入 `Glide.asBitmap()` 静态 Canvas 路径，避免丢失动画帧；可见 GIF 继续走旧 HTML/WebView 浏览器动画兼容。PNG/JPEG/WebP 原生路径不变。回归源码已补，NOT RUN。详见 `docs/task-registers/02-READER-800.md`。

---

# 第二类专属编号 799｜收紧 raster data:image Base64 解码的输入校验

- Base64 raster data URI 解码前校验字符集、padding 与长度，接受 ASCII 换行空白但拒绝其它非法字符；预估解码上限后再分配缓冲区。非法资源继续 WebView fallback；回归源码已补，NOT RUN。详见 `docs/task-registers/02-READER-799.md`。

---

# 第二类专属编号 798｜将有界 raster data:image 资源接入 Canvas 图片链

- PNG/JPEG/GIF/WebP raster data URI 通过同一有界解码器提供布局固有尺寸和 Canvas bitmap；支持 Base64/百分号字节编码，限制 URI/字节/尺寸/像素，SVG/未知 MIME/损坏资源仍 WebView fallback。回归源码已补，NOT RUN。详见 `docs/task-registers/02-READER-798.md`。

---

# 第二类专属编号 797｜保留 data:image 正文资源的旧 HTML 渲染兼容

- 活动且可见的 `data:image/*` 资源在 Canvas 尺寸预取前切回现有 WebView HTML renderer，避免 ImageProvider 返回错误占位尺寸后误发布 Canvas 图片列；隐藏资源不触发 fallback。原生 data URI 解码尚未迁移。静态审查，NOT RUN。详见 `docs/task-registers/02-READER-797.md`。

---

# 第二类专属编号 796｜闭合普通正文装饰性图片 alt 的 Canvas 传播与朗读

- 普通 TEXT 正文图片的显式 `alt=""` 与缺失 alt 已补充 planner、inline/standalone producer 及宿主朗读投影回归；缺失仍为 null，装饰图片不朗读，混排保留有描述图片。静态审查，NOT RUN。详见 `docs/task-registers/02-READER-796.md`。

---

# 第二类专属编号 795｜保留显式空 alt 图片的装饰性无障碍语义

- HTML 图片 alt 元数据区分缺失、显式空字符串与非空描述；无可访问动作的装饰性图片不进入 TalkBack 子节点/宿主描述，可操作图片仍保留通用动作名称。回归源码已补，NOT RUN。详见 `docs/task-registers/02-READER-795.md`。

---

# 第二类专属编号 794｜合并 inline SVG 的 title 与 desc 无障碍描述

- inline SVG 的首个 title 与 desc 按名称优先、描述随后合并为 Canvas 图片 alt，继续复用 ImageColumn/TalkBack 虚拟节点；只修无障碍文本，不扩展 SVG 绘制白名单。回归源码已补，NOT RUN。详见 `docs/task-registers/02-READER-794.md`。

---

# 第二类专属编号 792｜迁移 ruby-position:over 与 ruby-align:center 默认样式到 Canvas

- 简单单注音 ruby 的 inline style / stylesheet 仅接受 `ruby-position:over` 与 `ruby-align:center`，与现有 RubySpan 的注音上置、居中绘制一致；source UTF-16/sourceLayoutMap 不变。
- 非默认位置/对齐、其它 ruby 子树样式、复杂结构与不受支持 selector 继续 fail-closed 到 WebView。JVM projection 与 Android parser 回归源码已补，NOT RUN。详见 `docs/task-registers/02-READER-792.md`。

---

- 第二类任务791：将安全单注音 HTML ruby 接入原生 Spanned/Canvas；HTML5 活动节点验证 → RubySpan 行高/宽度测量 → measured HTML column → Canvas base + 上方注音绘制；复杂结构和 ruby 专属 CSS 继续 WebView fallback。回归源码已补，NOT RUN。详见 docs/task-registers/02-READER-791.md。

- 第二类任务790：统一 CSS box inset projection/parser 数值上限（4096 CSS 单位），inline 上所有产生非零几何的 margin/padding box inset（含右侧为零但其他边非零的 shorthand）fail-closed，全零 no-op 保留；profile→Canvas shorthand 回归源码已补，NOT RUN。详见 docs/task-registers/02-READER-790.md。

- 第二类任务789：修复 margin/padding left/top/bottom longhand 零值 no-op marker 与同属性非零覆盖的声明顺序；六个 side longhand 零值现在有明确 marker，非零覆盖清除旧 marker 和对应 shorthand marker；补 parser instrumentation 回归，NOT RUN。详见 `docs/task-registers/02-READER-789.md`。

- 第二类任务788：修复非零 margin/padding shorthand 覆盖时残留的 longhand no-op span；shorthand 重置对应四边时清除该组四个旧 longhand marker，补 parser instrumentation 回归源码，NOT RUN。详见 `docs/task-registers/02-READER-788.md`。

- 第二类任务787：迁移非零 margin/padding shorthand 到 Canvas；支持 CSS 1–4 值 px/pt/zero 展开，保留声明顺序 reset/longhand 覆盖，左右逐行缩进、上下首末行间距及 UTF-16 source map 回归源码已补，NOT RUN。详见 `docs/task-registers/02-READER-787.md`。

- 第二类任务786：SourceBookActivity nativeCss → ReaderCssDocument.renderNativeRules → LayoutInput.additionalCss → Coordinator/ChapterBodyLayoutProducer → HTML parser/StaticLayout → Canvas columns 的生产调用链已接通；CSS 非零 margin-right/padding-right px/pt longhand 接入 Canvas 行级 StaticLayout trailing indent（仅设置 rightIndents，不覆盖 LeadingMarginSpan 左缩进）；仅块级标签支持，多段独立重排并覆盖后续无 inset 段落不继承前段末项缩进；百分比 text-indent 与右侧 inset 同块时 fallback；缩进数组按 UTF-16 最大行数预留；行内/复杂范围、左右缩进合计耗尽行宽、超宽资源溢出与非零 shorthand/百分比继续 fallback。新增 projection/parser/producer 与 profile→Canvas 端到端回归源码，未运行验证。详见 `docs/task-registers/02-READER-786.md`。
# 项目快速启动与当前状态

- 第二类任务785：native CSS/parser 接入 margin/padding 零 shorthand 与 margin-right/padding-right 零值；按 CSS 声明顺序处理 shorthand reset，非零 right inset 和非零 shorthand 继续 fallback。新增 gate/parser/producer 回归源码，未运行验证。详见 `docs/task-registers/02-READER-785.md`。

- 第二类任务784：修复 Canvas 正文切换到必须执行 DOM 注入脚本的 WebView fallback 前未保存原生视口的问题；复用既有 native anchor/进度保存链，替换预览期间不持久化临时位置。新增 Activity contract，未运行验证。详见 `docs/task-registers/02-READER-784.md`。

- 第二类任务783：native CSS/parser 接入 background-clip:border-box 默认值；padding-box/content-box/text 等真实裁切模式继续 fallback。新增 CSS projection、inline/stylesheet parser 与 measured Canvas producer 回归源码，未运行验证。详见 docs/task-registers/02-READER-783.md。

- 第二类任务781：native CSS 接入无背景图层时的 background 初始值 repeat/0% 0%/auto/scroll/padding-box；非默认图层属性与 URL/gradient 继续 fail-closed。新增 CSS projection、inline/stylesheet parser 与 measured Canvas producer 回归源码，未运行验证。详见 `docs/task-registers/02-READER-781.md`。

- 第二类任务780：native CSS 接入 `background-image:none` no-op；URL/gradient/inherit 背景图层继续 fail-closed。新增 CSS projection、inline/stylesheet parser 与 measured Canvas producer 回归源码，未运行验证。详见 `docs/task-registers/02-READER-780.md`。

- 第二类任务778：native CSS projection/parser 接入 unicode-bidi:normal no-op；embed/override/isolate/plaintext 等需要 bidi run 模型的值继续 fail-closed。新增 CSS projection、inline/stylesheet parser 与 measured Canvas producer 回归源码，未运行验证。详见 docs/task-registers/02-READER-778.md。

- 第二类任务777：native CSS 接入 `text-align-last:auto` 默认行为；start/end/left/right/center/justify 等显式末行对齐继续 fail-closed。新增 CSS projection、inline/stylesheet parser 与 measured Canvas producer 回归源码，未运行验证。详见 `docs/task-registers/02-READER-777.md`。

- 第二类任务776：native CSS 接入水平排版下 `text-orientation:mixed` no-op；upright/sideways/旧式 glyph orientation 继续 fail-closed。新增 CSS projection、inline/stylesheet parser 与 measured Canvas producer 回归源码，未运行验证。详见 `docs/task-registers/02-READER-776.md`。

- 第二类任务775：native CSS/parser 接入 visibility:visible、opacity:1、overflow:visible、content-box、text-overflow:clip、border/outline:none 等布局中性默认声明；非默认隐藏/裁切/透明/边框/ellipsis 值仍 fallback。新增 gate/parser/producer 回归源码，未运行验证。详见 docs/task-registers/02-READER-775.md。

- 第二类任务774：native CSS projection/parser 接入 hyphens:manual；无 U+00AD 软连字符时走 Canvas，含软连字符或 none/auto/inherit 明确 fallback，source/layout UTF-16 不变。新增 gate/parser/producer 回归源码，未运行验证。详见 docs/task-registers/02-READER-774.md。

- 第二类任务773：接入 direction:ltr 纯 LTR 安全子集；native CSS projection 仅放行 ltr，producer 检查 RTL/bidi 强字符及控制符，含双向内容继续 WebView fallback，direction:rtl 不支持。新增 CSS/parser/producer 回归源码，未运行验证。详见 docs/task-registers/02-READER-773.md。

- 第二类任务772：native CSS parser 接入显式 text-transform:none no-op；不改变字形或 UTF-16/source map，uppercase/lowercase/capitalize/full-width 等实际字符变换继续 fail-closed。新增 CSS projection/parser/producer 回归源码，未运行验证。详见 docs/task-registers/02-READER-772.md。

- 第二类任务771：将显式 `writing-mode:horizontal-tb` 作为原生水平排版的 CSS 默认 no-op 接入 Canvas；vertical/sideways writing modes 继续 fail-closed。覆盖 inline/stylesheet parser、source-map 长度、measured producer 与 native CSS projection 回归。未运行验证。详见 `docs/task-registers/02-READER-771.md`。

- 第二类任务770：为纯 LTR pre/nowrap 超宽内容接入章节级 Canvas 横向平移；统一修正绘制、点击/图片/链接命中、选区句柄、无障碍节点 bounds 和 ACTION_SCROLL_LEFT/RIGHT。RTL 超宽 no-wrap 明确 WebView fallback；新增横向几何回归源码，未运行验证。详见 docs/task-registers/02-READER-770.md。

- 第二类任务769：纯 LTR pre/nowrap HTML block 在无水平 margin/alignment/image/HR 的安全条件下按 Layout.getDesiredWidth 扩大 StaticLayout line box（上限 32,768 px），使超宽长行保持单行；任务770接入横向平移及交互坐标。mixed normal/no-wrap blocks、RTL 与特殊水平布局继续安全回退。详见 docs/task-registers/02-READER-769.md。

- 第二类任务768：接入 `white-space:break-spaces` 安全子集；保留空白并仅对孤立内部普通空格走 Canvas，连续/边界空格、自动折行落在保留空格后、TAB、form-feed 因 StaticLayout 断行/悬挂宽度差异明确回退。CSS gate/parser/producer 已接入，source map UTF-16 不变；未运行验证。详见 `docs/task-registers/02-READER-768.md`。

- 第二类任务767：native CSS/HTML parser 接入 `white-space:pre` 与 `nowrap`，HTML `<pre>` 增加最低优先级默认 pre marker；任务769/770 已接管纯 LTR no-wrap block 的超宽单行测量与横向平移，mixed/RTL/特殊水平布局仍 WebView fallback。`break-spaces` 安全子集由任务768接入。source-map UTF-16 不变。详见 `docs/task-registers/02-READER-767.md`。

- 第二类任务766：修复超宽预格式段落中 TAB 停靠点只覆盖 viewport、导致 Android 回退默认 20px tab 的问题。producer 按段落 desired width 扩展 stop grid，并保留 512 上限与 fail-closed；TabStopSpan 改用段落排他边界，正文与 UTF-16/source map 不变。新增超宽不可断前缀回归源码，未运行验证。详见 `docs/task-registers/02-READER-766.md`。

- 第二类任务765：CSS `tab-size` 接入 native gate/parser/Canvas measured producer，支持有界整数 1–32；每个 TAB 按级联后的 tab-size × 当前字体空格 advance 建立停靠点，未声明默认 8；非整数/长度单位/越界值 fail-closed。新增 gate/parser/StaticLayout/producer 回归源码，未运行验证。详见 `docs/task-registers/02-READER-765.md`。

- 第二类任务764：预格式文本含 TAB 时，Canvas measured producer 按 TAB 位置有效字体度量建立 CSS 默认 8-space tab stops；不插入正文字符，UTF-16/source map 不变；混合字体度量安全回退。新增 StaticLayout 与 producer 回归源码，未运行验证。详见 `docs/task-registers/02-READER-764.md`。

- 第二类任务763：CSS `white-space:pre-wrap` 与 `pre-line` 接入 native CSS gate → CSS span inheritance → source/layout mode projection → StaticLayout/Canvas；保留空格/显式换行或折叠水平空白并保留换行。后续任务767接入 pre/nowrap 的受限不换行模式，任务768接入 break-spaces 安全子集；各自不等价范围继续 WebView fallback。详见 `docs/task-registers/02-READER-763.md`。

- 第二类任务762：HTML `<pre>` 基础保留空白语义接入 Canvas；空格/tab 保留，CR/LF/CRLF 归一为换行、form-feed 保留原字符，source/layout UTF-16 坐标同步；CSS `pre-wrap`/`pre-line` 覆盖由任务763接入；任务767/769/770 补齐受限 no-wrap、纯 LTR 超宽单行测量和横向平移，复杂范围继续 fallback。详见 `docs/task-registers/02-READER-762.md`。

- 第二类任务760：显式 `word-break:normal` 与 `overflow-wrap:normal` 已接入 Canvas native gate/parser，复用 StaticLayout 默认断行与 source-map 列投影；非默认模式仍 fail-closed。仅静态复核，未运行构建/测试/CI。详见 `docs/task-registers/02-READER-760.md`。
- 第二类任务759：CSS `white-space:normal` 已接入 native CSS gate 与 HTML CSS parser；空格、tab、CR/LF、form-feed 使用 source-mapped collapse，NBSP 保留；`pre-wrap`/`pre-line` 由任务763迁移，`pre`/`nowrap` 受限模式由767迁移，`break-spaces` 安全子集由768迁移。复杂/溢出语义仍按各任务边界 fallback。详见 `docs/task-registers/02-READER-759.md`。
- 第二类任务758：CSS `text-indent: hanging` 已接入 native CSS gate → Spanned marker → StaticLayout LeadingMarginSpan → Canvas measured columns；px/pt/em/% 有界支持，首行保持 flush、续行缩进，UTF-16/source map 不变；`each-line` 仍 fail-closed。回归源码已同步，未运行构建/测试/CI。详见 `docs/task-registers/02-READER-758.md`。

## 必读与执行边界
- 每次任务先读 `AGENTS.md`、本文件、对应类别索引/专属登记簿及固定上游源码。
- 唯一开发主线为 `main`；所有写入基于任务开始和提交前核对的精确 HEAD。
- 固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 不访问服务器，不修改原始 APK/原始数据；CI、构建/APK 和第二层八大类验收按独立授权边界执行。

## 第一类：Badcat UI
- 最新任务 4：对照当前 MainActivity、MainBottomNavigation、FavoritesActivity、MyActivity 与原版证据/用户目标。首页主体仍为空占位，缺原版热门搜索/漫画推荐；三入口底栏符合当前目标但尺寸/颜色/Lottie 动效不一致；收藏夹已隐藏书贴页并使用“小说”，但右上角菜单仍含文件夹开关、长按仍为多选；我的页已移除福利区、保留阅读时长/下载管理/书签管理和五次版本点击隐藏书源入口。仅源码静态审查，无业务代码修改、无构建/CI/设备验收。下一条第一类专属编号 5。详情见 `docs/task-registers/01-BADCAT-UI-004.md`。
- 任务 3：追踪四个主导航页面内部结构。收藏夹 ViewPager 两页为“作品/书贴”，五类筛选名称为“综合/小说/漫画/影视/其他”，筛选经 FavoritesFragment 传到 FavoritesNovelFragment；喵星两页为“喵漫广场/喵书广场”；我的页面通过状态栏外壳 ViewStub 加载个人资料布局，常用功能路由已追到消息、书单管理、下载、反馈、历史、收藏同步、设置、夜间模式和分享，猫咪福利社由 WelfareAdapter 动态渲染，数据来自 WelfareCenter Config.ActivityBarModule。详情见 `docs/task-registers/01-BADCAT-UI-003.md`。
- 任务 2：完成坏坏猫 1.5.0.5 首页、分类、滚动、底部四入口与 Lottie 动画的静态逆向；确认 Fragment index → class 顺序：0 搜索/HomeFragment、1 收藏夹/FavoritesFragment、2 喵星/BookListHomeRootFragment、3 我的/MyFragment。详情见 `docs/task-registers/01-BADCAT-UI-002.md`。

## 第二类：原生阅读器
- 最新任务 770：纯 LTR pre/nowrap 超宽正文已接入章节级 Canvas 横向平移及绘制/命中/选区/无障碍坐标联动；RTL 和复杂混合布局仍走 WebView fallback。前序769扩大纯 no-wrap block 的 StaticLayout line box，768迁移 break-spaces 安全子集，767接入 pre/nowrap，766补齐超宽 TAB stop，765迁移整数 tab-size。源码回归已同步，未运行构建/测试/CI。详情见 `docs/task-registers/02-READER-770.md`。
- 前序任务 764：预格式 TAB 采用 CSS 默认八空格停靠点；StaticLayout 前按每段有效字体度量添加 TabStopSpan，不改变正文字符与 source/layout UTF-16 坐标；混合字体度量 fail-closed。回归源码已同步，未运行构建/测试/CI。详情见 `docs/task-registers/02-READER-764.md`。
- 前序任务 758：将 CSS `text-indent: hanging` 从旧 WebView 迁入 Canvas；native gate、Spanned parser、StaticLayout 和 measured columns 已接通，有界 px/pt/em/% 支持，首行保持 flush、续行缩进；`each-line` 继续 fail-closed。回归源码已同步，未运行构建/测试/CI。详情见 `docs/task-registers/02-READER-758.md`。
- 最新任务 756：宿主永久销毁时取消待确认的高亮双击状态，并将 downAt 归零，避免旧触摸时间影响重新挂载后的双指替换预览资格；扩展 host destroy contract，静态审查，NOT RUN。详情见 `docs/task-registers/02-READER-756.md`。
- 前序任务 755：永久销毁时除释放 Magnifier 外，清空长按/手柄/选区/UTF-16 锚点、连续滚动拖动态与 active pointer，并 recycle/清空 VelocityTracker；普通 detach 保持复用。扩展 host destroy contract，静态审查，NOT RUN。详情见 `docs/task-registers/02-READER-755.md`。
- 前序任务 754：阅读宿主永久销毁时 dismiss 并清空缓存的 Canvas 选区 Magnifier 引用；普通 detach 仍保留可复用实例。扩展 contract 覆盖新触摸/多指/禁用/抬起/取消/detach/host destroy；静态审查，NOT RUN。详情见 `docs/task-registers/02-READER-754.md`。
- 前序任务 753：迁移 Canvas 文本选区拖动放大镜；拖动 START/END 手柄时使用平台 Magnifier 显示手指下方正文，所有触摸终止、取消与销毁路径关闭放大镜；不改变 UTF-16 选区范围。静态审查，NOT RUN。详情见 `docs/task-registers/02-READER-753.md`。
- 前序任务 752：统一自动翻页与阅读锁屏的常亮状态所有权；自动翻页运行时取消普通锁屏 timer 并保持常亮，停止后恢复用户配置时长，销毁时在 View 停止回调后再次清理。扩展 Activity contract；仅静态审查，NOT RUN。详情见 `docs/task-registers/02-READER-752.md`。
- 前序任务 751：迁移旧阅读器双指替换预览；使用原始章节 + pinned ContentProcessor 重新处理相反替换状态，UTF-16 anchor 定位并恢复临时正文/标题/图片锚点/高亮/进度快照；图片锚点双侧上下文可验证后重映射，预览位置仅用内存 override。仅静态审查，NOT RUN。详情见 `docs/task-registers/02-READER-751.md`。
- 前序任务 750：补齐 AppConfig 九宫格动作与 pageTouchClick 的 pinned 偏好读写属性，并显式收窄 nullable BookProgress 比较；静态核对历史编译错误及固定上游默认值，NOT RUN。详情见 `docs/task-registers/02-READER-750.md`。
- 前序任务 749：多重 CSS text-shadow（最多 4 层）贯通 native CSS gate、Spanned marker、measured HTML column 与 Canvas 逆序多 pass 绘制；保留 currentColor/none 语义和 source map。新增/更新 CSS、parser、layout 与 View contract，静态复核，未运行验证。下一条 750。详情见 docs/task-registers/02-READER-749.md。
- 前序任务 748：导出 JSON 改为 Gson→UTF-8 Writer→受限 ByteArrayOutputStream，序列化过程中即执行 8 MiB 上限，不再先生成超大 String/ByteArray 再检查。新增 JVM 回归源码，未运行验证；已由任务749承接。下一条 750。详情见 docs/task-registers/02-READER-748.md。
- 前序任务 747：高亮规则 JSON 导入/导出统一限制 8 MiB；导入在读取过程中按 UTF-8 字节数拒绝超限文件，导出在生成文件后、保存待写入数据前拒绝超限，不截断数据。新增边界回归源码，未运行验证。详情见 docs/task-registers/02-READER-747.md。
- 前序任务 746：高亮规则管理页导入/导出 worker 回调增加 Activity 销毁 fence；Activity 已退出时只完成已启动的文件/Room 操作，不再向已销毁 UI 投递 Toast/刷新。扩展 contract，未运行验证。详情见 docs/task-registers/02-READER-746.md。
- 前序任务 745：修复自动高亮规则管理 contract 的 assertFalse 缺失导入及 DAO insert/update 断言与真实生产调用不一致；按实际 maxOrder 插入和 latest.copy 更新路径校准。静态复核，未运行验证。详情见 docs/task-registers/02-READER-745.md。
- 前序任务 744：修复 MOBI 文本流 skip 的 Long→Int 溢出、负数状态污染和恰好到 EOF 时越界读取；跨记录按累计偏移定位，EOF 不再读取不存在的记录。新增 JVM 回归源码，未运行验证。详情见 docs/task-registers/02-READER-744.md。
- 前序任务 743：修复 MOBI 文本记录索引校验的 AND 条件错误；现在在访问 PDB 记录前拒绝负索引、越界索引及空记录集，新增 JVM 回归源码，未运行验证。详情见 docs/task-registers/02-READER-743.md。
- 前序任务 742：修复 MOBI KF6 多个目录项落在同一 page-break section 时重复读取整段正文；现在按 TOC filepos 切片，并在同/后续 section 的下一章边界停止。新增 JVM 回归源码，未运行验证。详情见 docs/task-registers/02-READER-742.md。
- 前序任务 741：修复 MOBI KF8 最后一章 next position 为空时 getTextByHref 返回空串、导致首个 section 丢失；无有效下一位置读取完整当前 section，异常范围回退，正常章节仍走有界读取。新增 JVM 回归源码，未运行验证。详情见 docs/task-registers/02-READER-741.md。
- 前序任务 740：修复 MOBI KF6/KF8 目录追加时只写 URL 序号、不写 BookChapter.index 的问题；共用追加器按列表位置分配唯一 index，并保留卷节点 skip 与 nextUrl。新增 JVM 回归源码，未运行验证。详情见 docs/task-registers/02-READER-740.md。
- 前序任务 739：修正全局高亮规则管理的复制/排序/编辑并发/超时校验与 onResume Room 重读；复制会真实插入新 UUID 规则并保留样式、分组和启停字段。扩展 contract，未运行验证。详情见 `docs/task-registers/02-READER-739.md`。
- 前序任务 738：新增自动高亮规则全局管理页，复用唯一 Room DAO；支持搜索/分组筛选、规则新增编辑与完整样式、启停删除、批量操作、排序、分组管理、JSON 导入导出。详情见 `docs/task-registers/02-READER-738.md`。
- 前序任务 737：阅读中规则编辑接入完整 HighlightStyle，样式与匹配字段同一 Room update 持久化并刷新当前 Canvas。详情见 `docs/task-registers/02-READER-737.md`。
- 前序任务 734：Canvas 长按文本按固定 Legado 偏好选中单词或整段，并遵守“允许选择文字”；默认 BreakIterator 单词、整段模式按当前页段落边界/首尾有效列，图片长按仍优先；新长按会先清除旧选区，避免禁用/空白/图片场景重放旧菜单。新增选择策略与 ReaderView contract，未运行验证。详情见 `docs/task-registers/02-READER-734.md`。
- 前序任务 733：原生 Canvas 长按命中图片后接入图片操作菜单，支持预览、清除书籍级图片缓存并重载可见图片、按书源上下文缓存并保存到用户目录，以及阅读菜单/目录选择；新增 ReaderView 与 Activity contract，未运行验证。详情见 docs/task-registers/02-READER-733.md。
- 前序任务 732：旧 WebView fallback 仅将顶层导航交给 Activity 安全路由，子框架导航继续由 WebView 自行处理，避免 iframe 被误拦截；新增 host navigation contract，未运行验证。详情见 docs/task-registers/02-READER-732.md。
- 前序任务 731：旧书签跳转优先迁入原生 Canvas；点击书签先保留章节 fenced 的 pending request，等待原生布局发布后按 UTF-16 source position 定位，并把旧 paragraph-only bookmark 升级为 `_position_utf16`。仅原生布局门禁失败或无可用原生锚点时才交给 WebView bookmark adapter。新增 native bookmark/Activity contract，未运行验证。下一条732。详情见 docs/task-registers/02-READER-731.md。
- 前序任务 730：将旧阅读器跨章节锚点导航迁入原生 Canvas；目录章节链接携带 fragment 跳转后，优先由目标章节 Canvas 布局的 anchorLayoutPositions 恢复位置，不再强制依赖 WebView；若目标章节仍需兼容 fallback，共享待处理状态继续由 page-finished DOM 适配器接管。新增 Activity contract，未运行验证。下一条731。详情见 docs/task-registers/02-READER-730.md。
- 前序任务 729：修复旧 WebView fallback 相对链接/资源 base 与顶层导航；保留 synthetic document identity，复用安全链接 resolver 处理本章锚点、目录章节和外链确认。跨章节 fragment 在 fallback 文档加载后恢复。未运行验证。详情见 docs/task-registers/02-READER-729.md。
- 前序任务 726：连续滚动新触摸中止仍在运行的 Scroller fling 并复位 dragging；任务727将其收敛到既有共享取消入口，避免重复状态所有权。新增 ReaderView contract；未运行验证。详情见 docs/task-registers/02-READER-726.md。
- 前序任务 725：修正连续滚动首次越过 slop 的首帧偏移；普通阅读首次越阈只重设 pointer 0 起点和 offset baseline，不应用该首帧 delta，后续 MOVE 才滚动。新增 ReaderView contract；未运行验证。详情见 docs/task-registers/02-READER-725.md。
- 前序任务 724：将连续滚动速度采样前移至 slop 判断之前；每个 ACTION_MOVE 先 addMovement + computeCurrentVelocity(1000)，保留越阈前速度轨迹。新增 ReaderView contract；未运行验证。详情见 docs/task-registers/02-READER-724.md。
- 前序任务 723：对齐 fling 速度指针与结束时机；MOVE 采样后计算，UP/CANCEL 使用 VelocityTracker.yVelocity 默认 pointer ID 0，不在结束事件重新采样/计算。新增 ReaderView contract；未运行验证。详情见 docs/task-registers/02-READER-723.md。
- 前序任务 722：迁移连续滚动欧氏滑动阈值与首次起点重置；横向/纵向/斜向均按配置 pageTouchSlop 的平方距离严格比较，首次越阈先应用滚动位移再重设 pointer 0 起点。新增共享 touch-slop JVM 测试与 ReaderView contract；未运行验证。详情见 docs/task-registers/02-READER-722.md。
- 前序任务 721：对齐连续滚动 POINTER_UP 起点与速度采样生命周期；每次抬起均按上游 event.x/event.y（pointer 0）重设滚动基准，活动 pointer ID 仍独立交接；VelocityTracker 仅在有效 ACTION_MOVE 采样；ACTION_UP/CANCEL 不追加采样。新增 ReaderView contract；未运行验证。详情见 docs/task-registers/02-READER-721.md。
- 前序任务 720：修复连续滚动多指抬起后的活动指针交接；按固定 ScrollPageDelegate 的最后剩余触点语义选择后续 active pointer。其起点与速度采样细节由任务721进一步校准。新增 JVM helper 测试与 ReaderView contract；未运行验证。详情见 docs/task-registers/02-READER-720.md。
- 前序任务 719：将固定 Legado HorizontalPageDelegate 的平方距离滑动阈值和首次拖动起点重置迁入 Canvas；接通既有 pageTouchSlop 偏好，默认回退 Android scaledTouchSlop，斜向位移按 Euclidean 距离判定。新增 JVM helper 测试并修正旧 centroid contract 断言；未运行验证。已由任务720承接。详情见 docs/task-registers/02-READER-719.md。
- 前序任务 718：将固定 Legado HorizontalPageDelegate 的多指焦点计算迁入 Canvas 横向翻页；所有活动触点求平均，POINTER_UP 排除即将抬起的触点，并将焦点用于拖动/反向切页/仿真触点。新增 ReaderView JVM contract；未运行验证。下一条719。详情见 docs/task-registers/02-READER-718.md。
- 前序任务 717：将旧阅读器横向翻页拖动中途反向切页行为迁入 Canvas；拖动方向越过当前起点时切换到相邻反方向页面，重置触点原点/偏移并重新请求目标页图片，仿真翻页同步更新角点。新增 ReaderView JVM contract；未运行验证。已由任务718承接。详情见 docs/task-registers/02-READER-717.md。
- 前序任务 716：修复 HTML TagHandler 的整段 ButtonSpan 被 producer 按 code point 重复消费、生成多个重复按钮点击列的问题；producer 现在验证 span start/end 并一次消费完整 ReplacementSpan，输出一个具有完整测量宽度的 Canvas 按钮列。新增多字中文按钮 Android instrumentation 与 JVM contract；未运行验证。详情见 docs/task-registers/02-READER-716.md。
- 前序任务 715：修复 HTML producer 按单个 Unicode 码点拆分 Canvas 列、未沿用固定 Legado 上游零 advance shaping cluster 合并规则的问题；组合音标等零宽后续字符现在并入基字符列，U+200B/U+200C/U+2060 控制符与 ReplacementSpan 仍保持独立边界。新增 Android producer instrumentation 与 JVM contract；仅静态审查，未运行验证。下一条716。详情见 docs/task-registers/02-READER-715.md。
- 前序任务 714：补齐 mspace 的真实换行行为回归；以动态临界行宽对比 StaticLayout 的 linebreak="auto" 可换行与 "nobreak" 不拆分相邻 token，并核对 WORD JOINER/ZWSP Canvas columns。仅增加 Android producer instrumentation，未改生产逻辑、未运行验证。详情见 docs/task-registers/02-READER-714.md。
- 前序任务 713：修复 MathML mspace 递归 validExpression() 未允许 linebreak 属性和值的缺口；直接及 mrow 内 linebreak="nobreak" 现在可进入既有 WORD JOINER/ReplacementSpan/StaticLayout/Canvas 路径，newline/goodbreak/badbreak 仍 fail-closed。parser instrumentation 与 JVM contract 回归源码已补；未运行验证。详情见 docs/task-registers/02-READER-713.md。
- 前序任务 712：MathML mspace 支持受限 linebreak="nobreak"；在 ReplacementSpan marker 两侧放置 U+2060 WORD JOINER（留在 span 外，避免 Android line breaker 将其替换为 U+FFFC），保留 ReplacementSpan advance、源锚点和 Canvas measured column。仅 auto/nobreak 原生支持；newline/goodbreak/badbreak 等继续 fail-closed。parser/producer/JVM contract 回归源码已补；未运行验证。详情见 docs/task-registers/02-READER-712.md。
- 最新任务 711：MathML mspace width/height/depth 增加有界 ex 长度；ex 从当前 TextPaint 的小写 x glyph bounds 解析真实 x-height，接入 ReplacementSpan advance 与 FontMetrics，继续由 StaticLayout/Canvas 测量。parser/producer/JVM contract 回归源码已补。下一条712。详情见 docs/task-registers/02-READER-711.md。
- 任务710：修复 MathML mspace 垂直尺寸覆盖基准 FontMetrics 的缺口；height/depth 现在只向外扩展原字体 ascent/descent/top/bottom，保留 leading，避免小 mspace 压缩普通正文行高。parser/producer/JVM contract 回归源码已补。详情见 docs/task-registers/02-READER-710.md。
- 任务709：MathML mspace 的 width/height/depth metrics 接入 ReplacementSpan FontMetricsInt；有界垂直尺寸进入 StaticLayout 真实行高与 Canvas measured line geometry，非法单位/负值/超限/额外属性继续 fallback。parser/producer/JVM contract 回归源码已补，运行验证未执行。详情见 docs/task-registers/02-READER-709.md。
- 任务708：修复 MathML mspace 自闭合空元素在 Android Html.fromHtml/TagSoup 下依赖 end callback 导致 marker 丢失的问题；改为 opening callback 立即生成 U+200B + ReplacementSpan，并保留 mfrac/mroot/mfenced operand 分隔符顺序。parser 覆盖显式/自闭合、连续不同宽度、源锚点和后随空白；producer 覆盖两种形式的真实测量宽度。静态审查，运行验证未授权/未执行。详情见 docs/task-registers/02-READER-708.md。
- 任务 706：MathML mphantom 的受限非空表达式接入 Canvas 透明墨迹链，保留字符、UTF-16 source map、测量宽度和普通兄弟内容；空内容/超限/未知结构继续 fallback。回归源码已补，未运行。详情见 docs/task-registers/02-READER-706.md。
- 任务 705：mfenced 的1至32个直接 operand 复用 bounded validExpression，支持安全 mrow/mfrac/msqrt/mroot/嵌套 mfenced 子表达式；逗号仍插入前一 operand 结束边界并保持 source-map anchor。非法/超深结构继续 fallback。parser/producer/JVM contract 回归源码已补，未运行。下一条706。详情见 docs/task-registers/02-READER-705.md。
- 任务 704：将默认 mfenced 扩展为1至32个非空直接 token；逗号在前一 token 结束边界插入，保留标签间格式空白，所有分隔符通过 synthetic source-map anchor 映射。空列表、超限和自定义属性继续 fallback。parser/producer/JVM contract 回归源码已补，未运行。下一条705。详情见 docs/task-registers/02-READER-704.md。
- 任务 703：将一层 token-only mrow 复合表达式接入 msup/msub/mover/munder 的 base；原生输出显式分组括号，script Span 只作用于第二个直接 token，原始 UTF-16 source map 不变；嵌套/结构化 base 与 script-side mrow 继续 fallback。parser/producer/JVM contract 回归源码已补，未运行。下一条 704。详情见 docs/task-registers/02-READER-703.md。
- 任务 702：将默认 mfenced 二元表达式接入 Canvas；仅接受无属性的两个非空直接 token，输出默认 (a,b)，生成的左右括号和逗号使用 MathMlGeneratedSpan 与原始 UTF-16 tag boundary 映射；自定义 delimiters/separators 和其他 child count 继续 fallback。parser/producer/JVM contract 回归源码已补，未运行。下一条 703。详情见 docs/task-registers/02-READER-702.md。
- 任务 701：将受限 MathML mover/munder 非 accent script 接入既有原生上下标度量链；mover 第二 token 使用 SuperscriptSpan，munder 使用 SubscriptSpan，mo accent/二维结构继续 fallback；原始 HTML UTF-16 source map 不变。parser/producer/JVM contract 回归源码已补，未运行。详情见 docs/task-registers/02-READER-701.md。
- 任务 700：将受限嵌套 MathML 表达式接入原生线性 Canvas 链；mfrac/msqrt/mroot 最多两层结构深度，mrow 分组和嵌套表达式使用显式括号，mroot index 严格要求非空直接 token；source-map 支持同一 tag boundary 连续 synthetic spans。parser/producer/JVM contract 回归源码已补，未运行。详情见 docs/task-registers/02-READER-700.md。
- 任务 699：拒绝会在 Html/Spanned 转换中静默消失的空 MathML token。token 必须有文本节点且无子元素；mrow、分数、根式和上下标的实际操作数必须非空，whitespace-only mtext 不能单独构成分数/根式操作数；非法结构继续 fail-closed 到 WebView。Android parser 与 JVM contract 回归源码已补，未运行。详情见 docs/task-registers/02-READER-699.md。
- 任务 698：安全 MathML `mroot` 接入原生 Canvas 线性语义表示；只接受两个非空直接 token 或单层 mrow 操作数，按 MathML radicand/index 顺序输出 `root(radicand,index)`。生成 prefix/分隔符/suffix 通过 synthetic spans 与 source-map anchors 映射，原始操作数 UTF-16 source map 保持精确；这不是二维根号指数排版。parser/producer/JVM contract 回归源码已补，未运行。详情见 `docs/task-registers/02-READER-698.md`。
- 任务 697：安全 MathML `mfrac/msqrt` 接入原生 Canvas 线性排版；mfrac 显示 `numerator⁄denominator`，msqrt 显示 `√content`；两者支持单层 mrow 分组。生成符号通过专用 synthetic span 按原始 tag boundary 映射，不伪造源字符；原有 token UTF-16 source map 保持精确。二维堆叠分数/根号横线、多层嵌套结构和 CSS cascade 仍 fallback。parser/producer/JVM contract 回归源码已补，未运行。详情见 `docs/task-registers/02-READER-697.md`。
- 任务 696：安全 MathML `msup/msub` 上下标接入既有 SuperscriptSpan/SubscriptSpan 度量链；仅允许恰好两个直接 token 子节点，第二个子节点分别应用上/下标，`mi` 由 TagHandler 保留斜体。原始 HTML 不插入字符，source UTF-16 map 不变；分数/根式/复杂嵌套、CSS cascade 与未知结构继续 fallback。详情见 `docs/task-registers/02-READER-696.md`。
- 任务 695：安全 MathML token/row 子集接入 HTML→Spanned→原始 UTF-16 source map→Canvas；只支持 math/mrow/mi/mn/mo/mtext/ms 线性文本结构，mi 原生斜体，等长 tag normalization 不移动源坐标。分数/根式/上下标/表格/语义注释/未知属性、交互祖先及任何 CSS cascade 继续 fail-closed 到按需 WebView；template 惰性 MathML 不触发。回归源码已补，未运行。详情见 `docs/task-registers/02-READER-695.md`。
- 任务 694：安全 inline SVG 几何子集已接入 HTML→ImageSpan→source map→ImageColumn→request-fenced bitmap resolver→Canvas；内存尺寸/解码不走书籍文件缓存或网络，页面发布前执行 64×64 raster preflight，布局尺寸限制为 4096 px/4,194,304 pixels，整章超限通过 sentinel 整章回退。保留 UTF-16 映射和 title/desc alt；SVG text、交互祖先、脚本/外部引用、inline CSS/stylesheet cascade 继续 fail-closed。回归源码已补，未运行。详情见 `docs/task-registers/02-READER-694.md`。
- 任务 693：修复外部 SVG 原生图片 intrinsic size 的小数截断；document dimensions 与 viewBox 按轴回退并向上取整，避免合法 fractional SVG 被缩小或变成零尺寸。回归源码已补，未运行。详情见 `docs/task-registers/02-READER-693.md`。
- 任务 692：建立活动 inline SVG/MathML foreign-content fail-closed 边界，避免 TagSoup 静默丢失内容；任务694已将通过 allowlist 的 SVG 基础矢量子集迁入 Canvas，MathML、unsafe/复杂 SVG 仍 fallback。详情见 `docs/task-registers/02-READER-692.md`。
- 最新任务 691：修复同章节 WebView 重载时历史书签跳转因旧 callback 被正确 fence 后丢失的问题；新增 bookmark 专属 pending DOM anchor 与 request generation，导航取消后可由新 page-finished 续接；viewport capture 增加 host-generation fence，旧文档快照不再写入偏好。静态审查，验证未运行。下一条 692。详情见 `docs/task-registers/02-READER-691.md`。
- 任务 690：收口剩余 DOM 适配器调用点的取消、generation release 与同步异常路径；书签/历史 fallback/朗读/UTF-16 高亮恢复统一增加 host-generation fence、once guard 和异常保护，只有真实 DOM restore/highlight 成功后才持久化位置。静态审查，验证未运行。详情见 `docs/task-registers/02-READER-690.md`。
- 任务 689：修正 BadcatPurificationModelsTest 仍断言旧三参数 page-finished restore 调用的问题；测试现锁定 host document generation 捕获、四参数 restore 调用与 generation fence，并拒绝旧签名。静态审查，验证未运行。详情见 `docs/task-registers/02-READER-689.md`。
- 任务 688：修正任务687的 DOM restore callback 多余闭合并统一 page-finished 缩进；同时将回归契约精确定位到 evaluator 同步异常 catch，锁定 callback/catch 均先完成自身 scroll generation 再检查 document fence。静态结构审查，验证未运行。详情见 `docs/task-registers/02-READER-688.md`。
- 任务 687：修复过期文档取消回调的程序化滚动租约泄漏；Activity 的 DOM restore callback 和同步异常 catch 现在无论 document fence 是否有效，都会先尝试完成自己持有的 scroll generation，再仅在 generation 与文档均当前时执行 fallback/持久化，旧 generation 不会清除用户或新恢复任务状态。静态审查，验证未运行。详情见 `docs/task-registers/02-READER-687.md`。
- 任务 686：修复 WebView 导航/销毁时旧 evaluateJavascript callback 被丢弃导致 DOM 视口恢复或净化 page-ready 永久悬挂的问题。Scoped executor 导航时对全部 pending callback 一次性返回 null，迟到结果忽略；host navigation generation 贯穿净化 page-ready 与 DOM restore/retry fence，防止取消结果重试到同 URL 新文档；已销毁 host 的新 evaluation 立即完成 null。Canvas 主路径不变，WebView 仅按需兼容。静态审查，Gradle/JUnit/Instrumentation/API28/35/CI/APK 未运行。详情见 `docs/task-registers/02-READER-686.md`.
- 任务 685：修正 DOM 视口重试异常回归中的过期方法签名断言；生产 adapter 使用无参数 `scheduleNextAttempt(): Boolean`，测试此前误断言 `scheduleNextAttempt(null)`。只修正源码契约，保留 evaluator 异常、scheduler 异常、once guard 和最大次数断言；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI/APK 未运行。详情见 `docs/task-registers/02-READER-685.md`.
- 最新任务 684：封闭 DOM 视口延迟重试中的同步异常。每轮 evaluator 抛错均在 adapter 内按失败收口，剩余次数内继续有限重试；次数耗尽、document/scroll fence 失效或 scheduler 拒绝/抛错时只完成一次 null，交回既有 pixel fallback/anchor retain。新增延迟 evaluator 异常、全轮异常和 scheduler 异常回归及 Activity contract。静态审查，Gradle/JUnit/Instrumentation/API28/35/CI/APK 未运行；WebView fallback 保留。下一条 685。详情见 `docs/task-registers/02-READER-684.md`。
- 任务 683：DOM viewport adapter 对 false/null 结果最多执行三次 evaluate，Activity 通过32ms UI调度重试，并以 chapter/document fence + programmatic scroll generation 阻止过期文档或用户滚动后的重试；耗尽后仍走原 pixel fallback/anchor retain。详情见 `docs/task-registers/02-READER-683.md`。
- 任务 681：WebView page-finished 先等待当前页面 Badcat 净化脚本的 host evaluator callback，再消费书签/滚动/DOM viewport restore plan；无脚本页面立即完成当前 generation ticket，stale URL/generation 不得触发恢复；同步异常仍继续恢复。Activity 再次校验 documentVersion/URL；新增生命周期与接线回归源码。静态审查，未运行 Gradle/JUnit/Instrumentation/API28/35/CI/APK；WebView fallback 保留。下一条 682。详情见 `docs/task-registers/02-READER-681.md`。
- 任务 680：旧像素进度迁移只有在 DOM paragraph viewport anchor 确实写入偏好后才完成；失败/空结果/过期文档保留 lease，已加载文档改为原位重试而非重复 reload。详情见 `docs/task-registers/02-READER-680.md`。
- 任务 679：将旧像素进度转 DOM anchor 的 pending chapter/document 状态机迁入 `LegacyReaderPositionMigration`，统一 lease 匹配、stale 清理、首次迁移、已加载文档 invalidate 决策和 fenced completion；Activity 保留 preference/source-position 读取、WebView load 与 Canvas layout 触发。详情见 `docs/task-registers/02-READER-679.md`。
- CSS 任务 674：补齐用户 CSS profile 的 important 闭环。`ReaderCssDocument.sanitizeDeclarations` 先提取 compact/spaced/case-insensitive priority marker，再校验属性值并规范化保留 `!important`；`renderNativeRules` 对去标记后的值执行原有 native gate。JVM 与 Android instrumentation 回归源码覆盖 profile → native projection → HTML cascade、specificity 与 inline priority。验证未运行。下一条 675。详情见 `docs/task-registers/02-READER-674.md`。
- 任务 673：修正 HTML stylesheet/inline CSS declaration priority 标记解析，兼容标准允许的 `! important` 空白形式；通过 `parseCssDeclarations` 与 `applyCssRulesToTag` 保留重要声明在 specificity/order/inline merge 中的优先级。任务674继续接通用户 CSS profile sanitizer/native projection。详情见 `docs/task-registers/02-READER-673.md`。
- 任务 672：修复子元素只覆盖 font-family 时丢失继承 oblique 字体样式。HTML normalization 维护 computed inherited font-style；子元素未声明 font-style 且继承 oblique 时，将该样式传入子级 native CSS span，使新字体族正确选择自己的 oblique @font-face 或同角度 synthetic skew。验证未运行。详情见 `docs/task-registers/02-READER-672.md`。
- 任务 671：按 CSS Fonts 4 §5.2 收口 normal/italic/oblique 字体面回退。normal 请求先查非负 oblique，italic 请求在缺少 italic face 时按正向 oblique 顺序回退；非零 oblique 请求不再把 authored oblique:0deg 当作 normal synthetic face。字重匹配仍在样式阶段之后；normal/italic 选中 authored oblique 时保留原字体面。详情见 `docs/task-registers/02-READER-671.md`.
- 任务 670：修正 @font-face oblique 0deg 匹配边界。0deg 属于 CSS Fonts 4 §5.2 的非负且低于11deg分支，先按角度升序选择正向 oblique face，再使用 normal synthetic skew、italic、负向 oblique 回退；补齐 0deg descriptor 解析和 matcher 顺序回归。详情见 `docs/task-registers/02-READER-670.md`。
- 任务 667：接通 @font-face oblique 字体面匹配与 Canvas 测量；normal/italic/oblique 分开建模，支持默认14deg及单一有界deg角度，按 oblique 角度最近匹配再按 CSS 字重选择；任务668进一步修复最近角度与请求角度不一致时残余 skew 被清零的问题。验证未运行。详情见 `docs/task-registers/02-READER-667.md`。
- 任务 666：修正快速启动文档滞后的阅读器任务状态；将 quick-start、第二类索引、专属登记簿统一到任务665已完成、下一条编号666，避免继续按过期任务663推进。仅文档同步，未改生产/测试代码，未运行验证。详情见 `docs/task-registers/02-READER-666.md`。
- 任务 665：修复任务663后遗留的过期 Android instrumentation 契约；stylesheet normal/italic/default oblique/10deg 与 inline -12deg 均核对实际 TextPaint skew/typeface，越界/多角度/非deg仍 fail-closed。生产代码不变；@font-face oblique descriptor 继续 WebView fallback。验证未运行。详情见 `docs/task-registers/02-READER-665.md`。
- 任务 664：收口 oblique 继承回归并复审当前阅读器边界；确认 DOM-only/JS 驱动页面、HTML5/SVG/MathML 和部分高级 CSS 仍需兼容 fallback，旧阅读器主体不得提前删除。
- 当前整体边界（任务681）：WebView fallback 的 page-finished 恢复等待当前净化注入完成，并通过 document/generation fence；JS 设置 lease 仍由 ScopedWebViewJavascriptExecutor 独占。Canvas 是正常阅读主路径，旧 WebView 仅按需 fallback。
- 当前整体边界（任务679）：Canvas 是正常主阅读路径；旧 WebView 仅在原生门禁失败或历史 DOM/像素位置迁移需要时按需创建。HTML document builder/load/version fence、DOM viewport capture/restore、page-finished 历史 bookmark/scroll/viewport 状态消费、DOM 朗读高亮与历史像素进度迁移状态机已迁入独立 adapter；Activity 仍拥有页面/章节生命周期 fence、Canvas/DOM 分流、speech/document/chapter/scroll generation、WebView load/scroll 调用、进度持久化与净化 page-finished 协调。DOM-only/JS 驱动页面、HTML5/SVG/MathML 与 CSS 全量等价未证明；旧 WebView fallback 和必要兼容组件不得删除。完整设备验收未运行。
- 前序任务 662：原生 text-shadow 支持 bounded em 偏移/模糊，模型保留 px+em，Canvas 按每个 measured text run 的最终字号解析；currentColor 按当前元素颜色解析。补齐 CSS gate/parser/layout/Canvas 回归与 guide，验证未运行。
- 前序任务 661：修正 text-decoration-thickness em/% 的解析基准，按 decoration originating element 字号固定粗细；通过 ownerToken 与覆盖完整装饰范围的字号 span 解析，补充嵌套同范围回归，验证未运行。
- 前序任务 660（解析语义已由661纠正）：新增 em 单位；原先按每个 child column 字号换算的实现已修正为 originating element 字号。
- 前序任务 659：原生 CSS `font-variant` / `font-variant-caps` 增加 all-small-caps、petite-caps、all-petite-caps、unicase、titling-caps 等 OpenType tag 映射；normal 清空 caps；与 font-feature-settings 混用 fail-closed，防止错误覆盖。更新 guide 和 gate/parser 回归源码，验证未运行。
- 前序任务 658：按 CSS Color 4 撤销任务657错误的 currentColor 固化；恢复每个 measured text column 在 Canvas 绘制时按自身 color 解析继承的 currentColor 阴影，补充父级 shadow/子级 color 变更回归。规范对照，验证未运行。
- 前序任务 657（已由658纠正）：曾尝试将 currentColor 固化到声明元素，后经 CSS Color 4 核对发现错误，相关 producer 逻辑已撤销。
- 前序任务 656：将单层 CSS text-shadow 从 WebView-only 接入 native CSS gate、Spanned 非度量 marker、measured HTML column 与 Canvas TextPaint.setShadowLayer；支持有界 px/pt、currentColor、none 继承重置；多重阴影和不支持语法 fail-closed 保留 WebView fallback。补齐 profile/parser/layout/Canvas 接线回归源码，验证未运行。
- 前序任务 655：为任务654的 formatter 增加多个 `<js>...</js>` 块的顺序回归，锁定各块格式化调用顺序以及块间/前后普通文本保留；仅补测试源码，验证未运行。
- 前序任务 654：将固定上游 CodeEditViewModel.formatCode 的 `<js>...</js>`、`@js:`、`@webjs:` 嵌入式 JS 格式化迁入替换内容 Sora 编辑器；保留包装和前后文本，多块顺序处理，遇到缺失闭合标签或任一格式化失败时整体回退原文，避免部分破坏。回归源码已补，验证未运行。
- 前序任务 653：修正 ReaderCssDocumentTest 中仍将 wavy 样式断言为拒绝的过期测试；生产 gate、Spanned parser、measured column 与 Canvas 已由任务637/638/640接通 wavy。现在断言 wavy 允许、blink 仍 fail-closed；仅修正矛盾回归，不改生产代码。静态审查，验证未运行。
- 前序任务 652：替换规则内容的 Sora 编辑器接入固定上游 js-beautify 格式化；格式化资产和 MIT 许可证随 APK 打包，使用本地 CSP 限制文档，无 CDN/外部资源；只对替换脚本编辑器开放，规则正则与安全 textarea fallback 不开放；Dialog dismiss 取消任务并释放 WebView，迟到结果不覆盖新输入。源码/回归已补，静态审查，验证未运行。
- 前序任务 651：在任务650的 Sora TextMate 替换规则编辑器中补齐查找/普通与正则搜索、上一个/下一个、当前替换/全部替换、全选、撤销/重做；正则错误安全停止搜索，Dialog dismiss 停止 searcher 并释放 editor。安全 WebView textarea/EditText fallback 不暴露 Sora 专属工具。静态审查，验证未运行。下一条 652。
- 前序任务 650：替换规则匹配/替换内容全屏编辑接入 Sora Editor 0.24.6 + TextMate JavaScript grammar/语法着色/自动补全、深浅主题及 java/source/config/cookie/cache/book/chapter 成员补全；256 KiB/组合字符走禁网本地 WebView textarea 安全编辑，Dialog dismiss 释放/销毁 editor。静态审查，验证未运行。
- 前序任务 649：校准 CSS text-decoration 历史边界；overline longhand（581）、double/wavy style（637）与组合 shorthand（638）均已迁移，未知/非法 token 继续 fail-closed。仅文档同步，未运行验证。
- 前序任务 648：校准词典查询与 Markdown 图片功能的历史缺口文档；确认多词典标签（593）、HTML onclick/图片回调（594/595）、Markwon Markdown/表格/Glide 图片（598）、Markdown 图片长按（600）已接通；Markdown button callback 不属于 pinned 上游能力。仅文档同步，未运行验证。
- 前序任务 647：校准选区菜单配置、选区书签、高亮编辑/管理、替换规则编辑器的历史缺口文档；确认后续任务596、587/599/613、601–609、610/612已接通生产调用链。当时未迁入 Sora CodeEditor，后续任务650/651已接入 TextMate 编辑器及查找替换/基础编辑操作。仅文档同步，未运行验证。
- 前序任务 646：修复 reader-owned Bitmap 复制失败时保留的 Glide-owned Bitmap 在 LRU 淘汰/替换后未释放 CustomTarget、阻断同 URL 重载的问题；新增 key → target 所有权映射，entryRemoved 先解除旧 target 再 clear，onLoadCleared 按身份保护新缓存，章节清理显式清空 target 关联表。新增 LRU 淘汰/替换 contract；静态审查，验证未运行。
- 前序任务 645：修复 Canvas 图片 Glide `CustomTarget` 在 `onLoadFailed` 后未显式 clear 的生命周期泄漏；失败 target 在无 fallback 早退或启动 ImageProvider/SVG fallback 前释放。新增失败回调顺序 contract；验证未运行。
- 前序任务 644：恢复 pinned Legado `TextHtmlColumn.draw()` 的 URLSpan 链接下划线；Canvas ReaderView 根据 linkUrl 设置 Paint underline，显式 CSS underline 仍由 measured decoration run 绘制以避免重复。producer instrumentation 锁定 URL/span UTF-16 元数据，ReaderView contract 锁定 Paint 决策；验证未运行。
- 前序任务 643：保留零宽 decorated segment 对 run 连续性和元数据边界的贡献，但 flush 仅发布 endPx > startPx 的可绘制 run，避免纯零宽 dotted 列形成孤立圆点。新增纯零宽不绘制、零宽元数据差异分段回归源码；验证未运行。
- 前序任务 642：修复零 advance 但带 CSS decoration 的 HTML 列因 Segment 严格要求 endPx > startPx 而可能在 Canvas 绘制时异常的问题；允许零宽 decorated segment 参与连续 run，元数据变化仍切断，零宽未装饰列继续由任务641 barrier 隔离。新增零宽 decorated 列回归源码；验证未运行。
- 前序任务 641：修复 task640 run merge 仅看几何相邻、可能跨越零宽未装饰列错误合并的问题；ReaderView 按完整 typed-column 序列传递逻辑 breakBefore，merge 在非装饰列边界 flush。新增零宽未装饰列回归源码；验证未运行。
- 前序任务 640：修复 Canvas 按逐字 HTML 列绘制 dotted/dashed/wavy 装饰线导致的相位重置和断裂；按连续几何 run 合并同色、同线型、同粗细、同基线的相邻列，保留间隙、方向和样式边界。新增 LTR/RTL 合并与边界回归源码；验证未运行。
- 前序任务 639：修正 CSS text-decoration shorthand 的 none 组件语义，允许 none 与 style/color/thickness 组合但拒绝 none 与其他 line 值并列；RGB(A) 通道/alpha 改为严格范围校验，native gate 与 Spanned parser 同步拒绝非法颜色。补充 JVM、Spanned parser 与 measured column 回归源码；Gradle/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。
- 前序任务 638：CSS text-decoration shorthand 已支持 line/style/color/thickness 四类组件任意顺序组合，覆盖 currentColor/颜色函数及 auto/0/px/pt/%；native CSS gate 与 Spanned parser 同步校验，重复组件/未知值继续 fail-closed。已补解析器、测量列和 native profile 回归源码；未运行 Gradle/JUnit/Instrumentation/API28/35/CI/APK。已由任务639继续修正 shorthand 边界。
- 前序任务 637：CSS text-decoration-style 的 double/wavy 已接入原生 CSS profile、HTML Spanned marker、measured column 与 Canvas 双线/波浪绘制；保留同元素 decoration owner、未知值 fail-closed 和 WebView fallback。静态审查，Gradle/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。
- 前序任务 636：统一 WebView JS 设置所有权；PurificationAdapter 只保留页面 generation/URL fence，强制使用 LegacyReaderWebViewHost evaluator，不再独立读写 WebSettings；修复过期两参数 Activity 调用契约并补充 ticket/接线回归。
- 前序任务 635：补齐 WebView JavaScript lease 的开启失败恢复和重复 callback 不提前释放其他 lease 回归。
- 前序任务 634：锁定 script-free fallback 正文边界；章节文本/标题转义后才进入 WebView 文档，CSS 继续走 allowlist；新增恶意 HTML 回归与 Activity 接线契约。
- 前序任务 633：修复受控 WebView JavaScript lease 并发恢复竞态；获取、计数、临时启用、最后恢复和导航失效共用同一锁，新增 latch 并发回归。
- 前序任务 632：将词典查询的自制横向按钮条替换为 pinned DictDialog 风格 TabLayout；按规则数量切换 fixed/fill 与 scrollable/center，切换 tab 走既有 DictRule.search 和 dialog generation fence。
- 前序任务 631：修复 WebView DOM 锚点/高亮脚本在 JS 默认关闭时无法可靠执行；所有内部 DOM 脚本与 AdBlock 注入共用有并发/导航门禁的临时 JS lease；source URL 与 reader base/document URL 分开用于净化匹配和生命周期 fence。
- 前序任务 630：将 bookmark/viewport/legacy-scroll migration/highlight 锚点组清理收口到 LegacyReaderDomAnchorState。
- 前序任务 629：修正 task628 state-owner 回归测试的嵌套错误。
- 前序任务 628：为旧 WebView fallback 异步恢复回调增加 expectedAnchor 所有权门禁。
- 前序任务 627：清理旧 fallback 视口时同时比较 itemId+offsetPx。
- 前序任务 626：将旧 WebView DOM/书签/高亮/进度待处理锚点状态抽离到 LegacyReaderDomAnchorState。

## 第三类：Legado 运行时
- 最新任务 511：隔离 CookieStore instrumentation 的持久偏好与 session key；临时 jar 改用 instrumentation context，改用专属 .invalid 域名，所有 session key 在 finally 清理，避免触碰 target app Cookie。静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN；[skip ci]。下一条 512。
- 最新任务 510：为所有直接构造临时 CookieStore jar 的 Android instrumentation 类加入共享隔离规则；每项测试前 await 应用 Bootstrap 并快照真实 owner，finally 恢复，避免测试 jar 覆盖进程级 facade。静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN；[skip ci]。下一条 511。
- 最新任务 509：修复 CookieStore facade 回归与 Application 异步启动竞态；先 await BadcatRuntimeBootstrap.ensure(context)，再快照非空应用 owner，避免 finally 把启动协程安装的 backend 覆盖为 null。生产/测试调用链静态复核；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层验收 NOT RUN，未构建 APK；[skip ci]。下一条 510。
- 前序任务 508：修复缓存 Bootstrap CookieStore 回归的全局状态隔离；在任何 factory 获取前快照 previousBackend，finally 恢复前置 facade。静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN；[skip ci]。下一条 509。
### 第三类专属编号 508｜缓存 Bootstrap CookieStore 回归的全局状态隔离

- 修复 Task507 instrumentation 在 factory 初始化后才快照 backend、finally 可能覆盖测试前进程状态的问题；现在在 factory 获取前快照，finally 恢复原 backend（含 null），并断言无状态泄漏。仅静态源码复核；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类 NOT RUN，未构建 APK；[skip ci]。下一条 509。

### 第三类专属编号 507｜第六项：动态验证缓存 Bootstrap 重绑 CookieStore owner

- 新增真实 Android instrumentation：通过已缓存 `BadcatRuntimeBootstrap.factory()` 在 CookieStore facade reset 后重新获取 host，断言原 factory、ReadingEngine、CookieStore backend 与 registry identity 均保持不变；finally 恢复 facade。静态审查，NOT RUN；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均未运行，未构建 APK；[skip ci]。下一条 508。

### 第三类专属编号 506｜第六项：Bootstrap 复用 Factory 时重新执行宿主 owner 绑定

- 进一步补齐 505 的外层入口：Bootstrap.factory() 两条缓存 Factory 路径均调用幂等 create()，避免直接使用 loginUiService/catalog 等 factory 服务时绕过 CookieStore owner 重绑定。
- 新增 Bootstrap 调用路径契约回归；源码/测试已补，静态复核，NOT RUN。提交使用 [skip ci]，未启动第一层或第二层验证。

### 第三类专属编号 505｜第六项：缓存 Engine 复用时重新绑定 CookieStore facade

- 修复 BadcatReadingEngineFactory 的 lazy CookieStore 引用在进程级 facade 被替换后无法恢复的问题；每次 create() 均重新经 owner 获取同一 jar，再判断是否返回 cached Engine。
- 新增 factory 调用顺序契约回归；源码/测试已补，静态复核，NOT RUN。提交使用 [skip ci]，未启动第一层或第二层验证。

### 第三类专属编号 504｜第六项：恢复进程级 CookieStore owner 的 facade 绑定

- 修复 SharedPreferencesSourceCookieJarOwner.get() 复用 singleton 时未重装 pinned CookieStore backend 的生命周期缺口；增加 facade reset → owner reacquire 的 Robolectric 回归。
- 真实 Android 宿主 E2E 测试现在保存/恢复先前 CookieStore backend，隔离进程级全局状态。源码与测试已补，NOT RUN；第二层八大类验收未启动。

### 第三类专属编号 503｜第六项：真实 Android 宿主端到端验收测试接线

- 日期：2026-12-23；审查基线 main：`d85956850391e2b67014520dd3e95689a95b1de9`；固定上游：LegadoTeam/legado@`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 承接记录 499/502：生产宿主已有 `BadcatReadingEngineFactory → SourceReadingEngine → Search/Detail/TOC/SourceChapterContentService → LegadoBookContentProcessor → WebBook.getContentAwait(needSave=true) → BookHelp` 接线；旧 `BadcatRuntimeHostAndroidTest` 只断言 factory/engine/registry 对象身份，没有执行真实数据流。
- 新增 Android instrumentation 回归：`BadcatRuntimeHostAndroidTest.androidHostRunsSearchDetailTocAndNativeContentThroughBookHelpPersistence`。通过真实 `BadcatReadingEngineFactory`、内存 BookSourceCatalog fixture 和受控 `SourceRequestClient`，依次执行搜索、详情、目录、正文；将详情 Book 和 TOC BookChapter 按真实宿主持久化边界写入目标应用 Room，再调用生产 chapterContent/native WebBook 路径，断言正文返回、BookHelp 缓存存在且可读，并确认四阶段请求均到达受控 transport。
- 隔离/清理：每次使用唯一书籍 URL、书名、作者和章节 URL；测试只写入 instrumentation 目标应用自己的 Room，不替换进程级 `appDb`，不触碰原始 APK/原始用户数据。finally 先清理该书 BookHelp 缓存，再删除该唯一 Book（Room cascade 删除章节）；同时恢复测试前的 `AnalyzeUrlHttpRuntime` client/limiter 与 `BadcatReadingEngineRegistry` engine/task-runtime 引用，避免污染同进程其他测试。
- 生产变更边界：仅增加 Registry 的内部测试后恢复入口；不改变默认 Factory/Room/BookHelp 生产行为，不启用 nested AJAX、URL-option JS/bodyJs 或 WebView。
- 静态审查：核对 Factory 的 catalog/request-client 注入 seam、SourceReadingEngine 的 detail-to-TOC 入口、native loader 对 Room Book/BookChapter/source identity 的校验、pinned WebBook 的保存入口及 BookHelp cache/token owner。测试响应全部由本地 fixture 映射，未知 URL fail closed。
- 验证状态：测试源码已添加并完成静态结构审查；**NOT RUN**。未运行 Gradle/JUnit/Android instrumentation/CI，未构建 APK。该回归属于第二层 Android instrumentation 证据，不能把源码存在写成 E2E 已通过；第二层八大类仍未启动。

## 2026-12-23 — PoC-3 六项确定性门禁第一层执行证据（Run #585）

- 精确 SHA：`3394aa3341ed550cc87090e85d6fc70fc8ddbaf4`；workflow `448736911`，event `push`，Run ID `51226671160`，run #585。全部 job/step success。Integration contract 1,252/1,252；App JVM 1,313/1,313；failures/errors/skipped 均为 0。报告 artifact：`17616694774`。
- 按 §21.6.1 的真实测试映射核对 XML：
  1. Gate 1：`RhinoNestedEvaluationContextTest` 7/7，及 `RhinoSourceScriptRuntimeTest.nestedAjaxEvaluationUsesCurrentRhinoContextWithoutReacquiringSourceMutex`，均通过。
  2. Gate 2：`LegadoJavaAjaxRequestAdapterTest` 31/31、`AnalyzeUrlSharedTransportTest` 11/11；同一 runtime suite 中 URL-js/transport/bodyJs 顺序、当前 scope 与失败请求数回归均执行通过。
  3. Gate 3：`RhinoSourceScriptRuntimeTest` 中 typed host failure、parent cancellation/active transport cancellation 回归，以及 `RhinoSyncHttpBridgeTest` 2/2，均通过。
  4. Gate 4：`SourceRequestPolicyCompositionParityTest` 1/1 与新增 `BadcatFactoryCompositionRequestParityTest` 1/1；后者从两个实际 factory 根经 Rhino `java.ajax` 到 recording transport，比较实际收到的请求策略，均通过。
  5. Gate 5：`LegadoJavaHelperAbiInventoryTest` 1/1，通过。
  6. Gate 6：`RhinoSourceScriptRuntimeTest` 中 `nestedHostTimeoutWrappedByRhinoBecomesRuleTimeout`、`nestedTimeoutBehindGenericCancellationWrapperBecomesRuleTimeout`、`parentJobCancellationWinsOverNestedTimeoutInRhinoCauseChain` 均通过。
- 证据边界：上述六项确定性测试映射已在同一精确 SHA 的第一层 App JVM 套件中执行通过。它们证明当前门禁回归，不等同于生产 nested AJAX 已启用，也不自动批准 PoC-3。§16 服务契约审计的剩余审查项仍需逐项确认；生产 composition roots 的 `sourceAjaxHostCall` 继续 unset，nested AJAX URL-option JS/bodyJs/WebView 保持 fail-closed，直至明确完成 PoC-3 审批。
- 第二层八大类及 Android instrumentation 的真实 Room → Search → Detail → TOC → WebBook Content → BookHelp persistence E2E 未启动；未构建 APK、未访问服务器、未修改原始 APK/数据。

## 2026-12-23 当前闭环状态 — 第三类 501 / 第一层 Run #585（PASSED）

- 精确提交 SHA：`3394aa3341ed550cc87090e85d6fc70fc8ddbaf4`；workflow `448736911`，event=`push`，Run ID `51226671160`，run #585。
- 所有 job/step 均 success；integration-contract：1,252 tests，failures/errors/skipped 均 0；App JVM：1,313 tests，failures/errors/skipped 均 0。固定 Rhino artifact 与扩展源码恢复/校验、完整 App JVM 测试、报告上传均成功。
- 报告 artifact：`17616694774`（`badcat-legado-stage1-test-evidence`）。XML 已逐项核验 `BadcatFactoryCompositionRequestParityTest`：1/1 通过、0 failures、0 errors、0 skipped；测试方法 `bothProductionFactoriesDispatchTheSameAnalyzeUrlAjaxPolicyToTheirTransports` 确实执行，耗时约 6.47 秒。该测试从两个生产 factory 根经真实 Rhino `java.ajax` 到 recording transport 比较请求策略。
- 结论：第三类 501 的 Gate 4 双组合根 transport-dispatch parity 证据通过；不代表 PoC-3 其余门禁通过，也不批准 PoC-3。生产 nested AJAX / URL-option JS / bodyJs / WebView 继续 fail-closed。
- 第一层通过不替代第二层八大类验收。真实 Android instrumentation Room → Search → Detail → TOC → WebBook Content → BookHelp persistence E2E 仍未执行；第二层未启动，未构建 APK。
- 本轮没有取消或重复触发 CI，没有修改 workflow、固定上游、原始 APK/数据，也没有访问服务器。

### 第三类专属编号 501｜PoC-3 Gate 4：从两个完整生产组合根验证实际 transport dispatch

- 日期：2026-12-23；承接记录 500；基线 main：a1e9cb9e16246941ea64bda79c2af353127275fa；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 追查 500 的剩余证据缺口：adapter 层测试仍无法证明 BadcatSourceHttpGatewayFactory 与 BadcatReadingEngineFactory 各自创建的 Rhino runtime/adapter 真正接到 transport。
- 修正：给 BadcatReadingEngineFactory 增加可选 BookSourceCatalog 注入点；生产默认仍使用 Room-backed FileBookSourceCatalog。新增 Robolectric BadcatFactoryCompositionRequestParityTest：一个路径实例化 BadcatSourceHttpGatewayFactory.create()，另一路径实例化完整 BadcatReadingEngineFactory.create()，通过各自真实 Rhino @js:java.ajax(...) 调用执行带 POST/body/header/read-timeout/retry/followRedirects 的请求，并捕获 transport 实际接收的请求；第二条路径仅将持久化 catalog 替换为内存 fixture，真实 runtime、gateway、adapter 和 login-session wrapper 均保持生产接线。
- 固定上游契约：Legado 330e606c 的 JsExtensions.ajax(url, callTimeout) 构造 AnalyzeUrl 并调用 getStrResponse()；本回归从源规则 JS 进入该调用路径，不直接 new adapter 或仅比较 prepare 结果。
- 状态边界：源码/测试已添加，待第一层精确 SHA 验证；即使通过，也只关闭 Gate 4 的双组合根请求 parity 证据，不代表 Gate 1–3/5–6 通过，不开放生产 nested AJAX URL-option js/bodyJs/WebView，不批准 PoC-3。第二层 Room/WebBook 正文持久化 E2E 仍未执行。
### 第三类专属编号 500｜PoC-3 Gate 4 从请求准备 parity 补到实际 transport dispatch

- 日期：2026-12-23；承接记录 499；审查基线 main：`d3b09b14303affe4a97434c90d714d215d0ffcf9`；固定上游：LegadoTeam/legado@ `330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核 §21.6 Gate 4 发现：原 `SourceRequestPolicyCompositionParityTest` 只比较 `prepare()` 生成的请求对象，两个 fake client 的 `execute()` 都故意抛错；因此不能证明请求真的从 adapter dispatch 到 transport。
- 修正：将 fake client 改为 recording transport；在相同源/URL options 下，分别通过 raw gateway client 与 login-session-wrapped app client 执行 `executeTransport()`，捕获 transport 实际收到的 `SourceHttpRequest`，并比较请求、响应及显式 callTimeout、read timeout、method/body/header/retry/followRedirects。
- 生产边界：没有改生产请求逻辑；两生产组合根仍由现有静态接线契约证明使用同一 adapter，nested `sourceAjaxHostCall` 仍未接线，生产 nested AJAX/URL-option JS/bodyJs/WebView 继续 fail-closed。
- 证据边界：这补上 adapter 到 recording transport 的真实执行回归，但仍未实例化两个 Android factory 并从完整组合根观察 live request；Gate 4 仍 NOT VERIFIED，PoC-3 仍 NOT APPROVED，不能把本次测试源修改算作门禁通过。
- 验证：新增/修改的 App JVM 回归命中第一层 `app/src/test/**`；按既有第一层授权随本次真实测试改动一次性推送后，必须只跟踪该精确 SHA 的 workflow 448736911。不得手动重复 dispatch、取消 CI、启动第二层、修改 workflow、访问服务器或构建 APK。
- 第一层结果：Run 51224635954（workflow 448736911，event=push，精确 SHA `5bf0acb98179833ab09ccc7088b15aec147aee2d`）全部成功。Integration contract 1,252/1,252、App JVM 1,312/1,312，failures/errors/skipped 均为 0；固定 Rhino artifact 与扩展源码恢复/校验成功。
- 报告证据：artifact `17616973299`（`badcat-legado-stage1-test-evidence`）；XML 中 `SourceRequestPolicyCompositionParityTest` 为 1/1、零失败/错误/跳过。
- 状态：TRANSPORT-DISPATCH REGRESSION FIRST-LAYER VERIFIED; GATE 4 NOT VERIFIED; PoC-3 NOT APPROVED.

## 2026-12-23 当前闭环状态 — Run 51224635954 第一层通过

- 精确 SHA：`5bf0acb98179833ab09ccc7088b15aec147aee2d`；workflow 448736911，event=push，run #584。
- 所有 job/step 成功；integration-contract 1,252/1,252，App JVM 1,312/1,312，failures/errors/skipped 均为 0。固定 Rhino artifact 与 extension source 恢复/校验、报告上传均成功。
- `SourceRequestPolicyCompositionParityTest` XML 证据为 1/1、零失败/错误/跳过；artifact ID `17616973299`。
- 本结果只验证第一层。Gate 4 仍未从两个完整 Android composition roots 观察 live request；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/URL-option JS/bodyJs/WebView 保持 fail-closed。第二层八大类未启动。

### 第三类专属编号 499｜第六项 — 复核 Android 宿主到 pinned WebBook 的真实正文调用链

- 日期：2026-12-23；审查基线 main：`8587ef869a6eea5ad0e68ce96f846cdc6e663c9e`；固定上游：LegadoTeam/legado@ `330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 实际调用链复核：`BadcatRuntimeBootstrap.factory()` 持有进程级唯一 factory；`BadcatReadingEngineFactory.create()` 幂等返回同一 engine。阅读器 Activity 从该 bootstrap 取 engine；`SourceChapterActivity.loadInitial()/loadChapterAt()` 将持久化章节身份传入 `ReadingEngine.chapterContent()`，再经 `SourceReadingEngine → SourceChapterContentService.load()` 到生产 `LegadoBookContentProcessor.loadNativeSingleChapter()`。
- 单章宿主边界：生产 loader 从 Room 读取真实 Book、从完整 rawJson 还原 pinned BookSource，并核对 source identity；按 chapter index + URL 唯一解析 Room BookChapter，拒绝外书/卷章节，再调用 `WebBook.getContentAwait(..., needSave = true)`。固定上游 `330e606c` 确认该入口先取得 BookHelp save token、读缓存，再分派普通源 AnalyzeUrl/登录检查/BookContent 或 JS 源 JsSourceBook，最终仍由 BookHelp 保存；没有第二套请求或缓存 owner。
- 返回链复核：WebBook 返回已格式化正文后，SourceChapterContentService 通过共享 rendered-content parser 提取正文与 UTF-16 图片锚点，再由 pinned ContentProcessor 应用书籍替换/标题规则；native 单章路径不读写辅助 ChapterContentCache。生产异常映射保留 Rhino、网络、超时、空正文和不支持规则等错误类别。
- 批量/回退复核：Activity 通过同一 engine 调用 batchChapterContent；成功返回的未保存章节按 index + URL 校验后回退单章，瞬时失败释放预取预约；全量未保存时不伪造批量成功，保留前台单章加载。
- 结论：当前 main 已具备单章/批量的生产宿主接线；本次静态复核未发现新的生产代码缺陷，因此没有为制造改动而修改生产代码。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/URL-option JS/bodyJs/WebView 保持 fail-closed。
- 未闭合验收：现有 `BadcatRuntimeHostAndroidTest` 只验证 factory/engine/registry 对象身份，尚未用隔离 Room 数据和受控 transport 在 Android instrumentation 中跑通真实 Search → Detail → TOC → WebBook Content → BookHelp persistence 全链。该端到端验收仍未执行；本记录不把静态源码接线等同于验收通过。
- 本轮边界：仅静态读取当前 main 与固定上游源码；未运行 Gradle/JUnit/instrumentation、未启动 CI、未构建 APK、未访问服务器、未触碰原始 APK/原始数据。第一层既有通过证据仍以精确 SHA `ce08dcdbc227f3ff79302969c905d60cc9f2d17b` 为准；当前 HEAD `8587ef869a6eea5ad0e68ce96f846cdc6e663c9e` 是其仅含文档变更的后续提交。
- 状态：PRODUCTION HOST CALL CHAIN SOURCE-REVIEWED; NO NEW PRODUCTION PATCH REQUIRED; TRUE ANDROID END-TO-END ACCEPTANCE NOT RUN.

## 2026-12-23 当前闭环状态 — Run 51220326325 第一层通过

- Run 51220326325（workflow 448736911，event=push，SHA `ce08dcdbc227f3ff79302969c905d60cc9f2d17b`）全部步骤成功：integration-contract 1,252/1,252；App JVM 1,312/1,312；failures/errors/skipped 全部为 0。
- 固定 Rhino artifact 与扩展源码恢复/校验通过；完整 App JVM 单元测试与报告上传通过。报告 artifact：17614448738。
- 第三类 498 两项失败已按真实调用链修正：BaseSource fixture 补 rawJson；AnalyzeUrl 回归明确测试 fallback Java bridge，避免把 pinned BaseSource transport 与 fallback callback 混用。
- 第一层通过不代表 PoC-3 六项门禁通过，也不代表生产 nested AJAX/WebView 已开放；这些仍保持 NOT VERIFIED / NOT APPROVED / fail-closed。第二层八大类验收未启动。

## 2026-12-23 当前闭环状态 — Run 51218452660 两项失败归因与修正

- Run 51218452660（workflow 448736911，event=push，SHA `e04c0d4a90872b724e2069cabab03a84b3cc211c`）通过 integration-contract、固定 Rhino artifact 与扩展源码恢复；App JVM 1,312 项中 2 项失败，非超时。
- BaseSource property 测试的 BookSource fixture 缺少 rawJson，SourceLoginSession 因此按设计无法 materialize pinned BookSource；补充 sourceId 一致的 raw JSON 快照。
- AnalyzeUrl 测试此前同时提供 rawJson 和 fallback callback，实际绑定 pinned BaseSource，单参数 connect 走 pinned AnalyzeUrlHttpRuntime 而不调用 fallback callback；改为明确测试无 rawJson 时的 fallback Java bridge 路径，保留 Context/thread 与完整 URL-option/bodyJs 断言。
- 两项修正均只涉及测试夹具/测试路径，不修改生产行为。详情见第三类 498。后续 Run 51220326325 已按精确 SHA 通过第一层，详见最新状态；不手动 dispatch、不取消、不启动第二层、不访问服务器。

## 2026-12-23 当前闭环状态 — Run 51216991290 后的第三类三项测试契约校准

- Run 51216991290（workflow 448736911，event=push，SHA `23e22c49dbbc1d0002ea5d2cd75f67edb3c3b7ef`）通过 integration-contract、固定 Rhino artifact 与扩展源码恢复；App JVM 1,312 项中 3 项失败，较前轮 13 项减少 10 项。
- clearSourceState/source-global 清理与 nested AJAX 调用方绑定回归已通过；第二类 reader SVG 静态契约 1908 也通过本轮复验。
- 剩余三项是测试契约错误：BaseSource property wrapper 测试原先拿 helper facade 代替真实 BaseSource；Jsoup GET 测试漏掉默认 Accept-Encoding/User-Agent；AnalyzeUrl option 测试错误期待 java===source（固定上游 java=this 为 AnalyzeUrl 实例）。
- 本轮仅修正测试 fixture/assertion，保留真实 BaseSource wrapper、Jsoup 默认请求头与 pinned AnalyzeUrl 身份语义。详情见第三类 497。
- 提交后按精确 SHA 跟踪唯一自动第一层验证；不手动 dispatch、不取消运行、不启动第二层、不访问服务器。

## 2026-12-23 当前闭环状态 — Run 51213260502 后的第一层修复

- 最新失败证据：第一层 Run 51213260502（workflow 448736911，event=push，SHA `36b618703596f9e6feb5b31f977787473cd59aea`）已通过 integration-contract、固定 Rhino artifact 与扩展源码恢复检查，进入 App JVM 后 1,312 项中 13 项失败；不是 45 分钟超时。
- 类别拆分：第三类 12 项（Rhino/host 11 项 + SourceContext 1 项）登记为第三类 496；第二类阅读器 SVG 静态契约 1 项独立登记为第二类 1908。不得把第二类问题计入第三类成果。
- 真实生产缺口：RhinoSafeSourceJavaExtensions 错误套用了只应包裹 BaseSource 的 NativeBaseSource factory，隐藏 setRedirectUrl；本次修复移除该错误注册，保留真实 BookSource/SourceNavigationBoundBaseSource wrapper。
- 固定上游校准：SourceLoginSession model refresh 不清空 source key-value；CacheManager memory LRU 为进程级共享；JsExtensions.get 不解析相对 URL；connect 的 header 参数为 JSON 字符串；AnalyzeUrl raw helper 要求真实 raw OkHttp Response；ajaxAll 会先绝对化相对 URL；Rhino Java String 比较需显式 String 转换。
- nested AJAX 回归改为验证同一 evaluation 内调用方局部绑定不被 bodyJs 失败破坏；不代表生产 nested AJAX 开启，PoC-3 仍 NOT APPROVED。clearSourceState 的旧失败此前被 ClassCastException 遮蔽，本轮只补充可见诊断并保持为待闭合项。
- 本次同步提交同时包含第三类 496、第二类 1908、两类索引、CI summary 与本 quick-start。真实 App 源码/测试路径命中第一层 push filter，提交后只跟踪该精确 SHA 的唯一自动第一层 run；不手动 dispatch、不取消运行、不启动第二层、不访问服务器。

## 2026-12-23 follow-up — Run 51211850389 test-source visibility repair

- Exact-SHA first-layer Run 51211850389 (workflow 448736911, push SHA `bf23826a69df5b57645b8618652c3a8d2c0de98b`) passed integration contracts, pinned Rhino artifact verification and extension-source restoration, then failed before JUnit execution at `:app:compileDebugUnitTestKotlin`.
- Compiler reported four inaccessible calls in `RhinoEmbeddedUrlScriptEvaluatorTest.kt`: the shared `BookSource.withPinnedRawJson()` top-level fixture helper was declared `private` in `RhinoSourceScriptRuntimeTest.kt`. Kotlin file-private visibility prevents reuse from another test file; this was a test-source visibility defect, not a production runtime failure.
- Minimal correction: change only that helper's visibility from `private` to `internal`, preserving its implementation and all four fixture assertions. No production source, pinned upstream, reader implementation, workflow, timeout, or second-layer scope changed.
- Classification: third-category Rhino test fixture. The separate second-category reader contract tests compiled as far as this compiler stage; no reader issue is reclassified into this record.
- Status: TEST-SOURCE VISIBILITY FIX APPLIED; exact-SHA first-layer revalidation pending. Do not manually dispatch, cancel runs, edit workflow, or start second-layer eight-category acceptance.

# 【醒目必读｜自动验证入口】

## 2026-12-23 当前闭环状态

- Run 51161680958（workflow 448736911，SHA `f04f23388db6be65149ccd9f6303f7550502974e`）已进入 App JVM 测试阶段，1,312 项测试中 23 项失败；其中 4 项属于第二类原生阅读器静态契约，19 项属于第三类 Rhino/宿主/请求链。失败日志已逐项映射到具体测试、断言和调用链，不把第二类问题混记为第三类。
- 第二类 4 项静态契约归入第二类专属编号 1907；第三类 19 项归入第三类专属编号 494。修复后只推送一次真实代码/回归变更，按新 SHA 跟踪唯一第一层自动运行。
- 不手动 dispatch、不取消 CI、不制造空提交、不访问服务器；第二层八大类验收未启动。

- Run 51160031065（workflow 448736911，SHA `97d11dfdafda2bae6d52d5cf0b1e04fc973a0704`）通过集成契约与 pinned Rhino 校验，但在 App JVM 测试源码编译阶段失败；JUnit 未执行。
- 第二类重复局部变量已归入 1906 并修正；第三类未解析 source 引用及 getString/callTimeout 测试契约已归入 494 并修正。
- 本轮后续提交只跟踪新 SHA 自动触发的唯一第一层 run；不手动重复 dispatch、不取消 CI、不访问服务器；第二层八大类验收未启动。

- Run 51153556097（workflow 448736911，SHA `fe474bf517096c377d2c937b3a8e45e9ddf7abbb`）第一层失败；第二类问题归 1906，第三类 runtime/host 问题归 494。
- 本轮修复 push 后只跟踪新 SHA 自动触发的唯一第一层 run；不手动重复 dispatch、不取消 CI、不访问服务器；第二层八大类验收未启动。


### 第二类专属编号 1906｜修复正文 HTML 源偏移并校准原生阅读器契约回归

- 日期：2026-12-23；基线 main：`d388e1f9db7b9aee955bb32b3f9a7ee81ef60606`；依据第二类索引与记录 1905。
- 第一层证据：Run 51150511957（workflow 448736911，SHA `d388e1f9db7b9aee955bb32b3f9a7ee81ef60606`）进入 1,312 项 App JVM tests 后失败。第二类命中包括 ChapterContentPlan、ReaderLayoutCoordinator、ReaderView、ReviewLayoutMetrics 契约。
- 生产缺陷：`LegadoPageChapterContentPlan.create` 对 `<usehtml>` 内容计算的 `sourceTextStartUtf16` 仅保留块内偏移，未加当前块的 `sourceOffset`。HTML 块位于章节中段时，绝对 source offset 小于 block start，触发模型 invariant 并中断整章阅读布局。修复为 `sourceOffset + html.sourceStartUtf16`，使用 `Math.addExact` 防溢出；现有测试预期的绝对偏移 25 得以成立。
- 回归契约复核：ReaderLayoutCoordinator/ReaderView 的部分静态测试仍锁定旧变量名和旧实现形态（旧的 prefix/suffix helper、title highlight offset、distinctBy、旧 detach 顺序等），而当前实现已采用 segmentText/flushTextSegment、逐行 title highlight mapping、requested-set 去重、独立 simulation geometry。将断言改为检查当前真实代码路径，不改生产阅读行为。
- ReviewColumn 测试原先错误断言左栏无几何；该 fixture 的有效边界是 445–499，修正为明确验证 start/end，避免把正确边界误报为失败。
- 分类：第二类阅读器；不得登记到第三类 Rhino runtime。没有改动原版 APK/数据、CI workflow 或第二层八大类验收。
- 状态：HTML 绝对 source offset 生产缺陷已修复；第二类静态契约与几何测试已校准；等待当前 SHA 第一层重验。


### 第三类专属编号 494｜闭合 Run 511616 的 Rhino/宿主回归与相对请求差异

- 日期：2026-12-23；承接记录 493；基线 main：f04f23388db6be65149ccd9f6303f7550502974e；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层证据：Run 51161680958（workflow 448736911，event=push）执行 1,312 项 App JVM tests 后失败；本类命中 19 项。第二类另有 4 项阅读器静态契约，已独立登记为第二类 1907，不计入本记录。
- 生产差异：RhinoSafeSourceJavaExtensions.connect(url, headers: Any?) 与 pinned connect(url, header: String?) 在 JS 传入 null 时形成反射重载歧义；删除非上游 Any? 便捷重载，保留 pinned 单/双/三参数入口。批量 AJAX 的直接 transport fallback 原样传递相对 URL，未按当前 source/rule baseUrl 解析；ajaxAll 与 ajaxTestAll 现在先使用活动 baseUrl 解析，再进入共享请求回调。
- 其余第三类失败逐项复核并修正测试/fixture 契约：动态 header fixture 补齐真实 pinned BookSource raw JSON；connect 完整链测试安装 app-owned CookieStore backend；source-global 清理与 nested AJAX 生命周期 fixture 提供 jsLib 以启用 pinned shared-global handle；shared jsLib 回归改为验证共享作用域不捕获 source-specific java/source；纯 JS mainJs 比较按字符串值而非对象身份；响应重复 header 期望按实际保留的第二个值；getString(rule, content, isUrl) 按 pinned 语义测试内容提取和 URL 解析，不误当成网络抓取；单参/双参 Java helper 与标准 JS encodeURIComponent 区分；importScript 不再错误地用 sourceAjax 模拟本地文件读取；timeout 错误文本与当前 fail-closed transport 一致；AnalyzeRule helper fixture 使用 RhinoSafeSourceJavaExtensions 路径而非真实 BaseSource。
- 登录头同站测试改用 IPv4 locator，避免 Robolectric 中 PublicSuffixDatabase 未加载导致域名未知而按 pinned 规则 fail-open；生产未知域名策略未放宽。
- 没有删除测试或放宽生产断言。未改 pinned upstream、工作流、超时阈值、服务器、原版 APK/原始数据；未启动第二层八大类验收。
- 状态：19 项逐条修复/夹具校正，待新 main SHA 第一层自动复验；不宣称通过。

### 第三类专属编号 493｜修复 BaseSource ABI 清理后暴露的 App JVM 测试源码缺口

- 日期：2026-12-23；承接记录 492；审查基线 main：`839823247a793845800067861ded7635f84a365b`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层证据：Run 51149272187（workflow 448736911，event=push，SHA `839823247a793845800067861ded7635f84a365b`）中 `:app:compileDebugKotlin` 已通过，说明记录 492 清除了第二处 BaseSource.get(String) 生产编译冲突；但 `:app:compileDebugUnitTestKotlin` 随后失败，JUnit 尚未执行。
- 编译器确认的测试源码问题均属第三类 runtime/host：
  1. `RhinoSafeSourceJavaExtensionsContentTest` 仍把一参数 `get(url)` 当作 Jsoup Response 使用；按 pinned API，网络 GET 必须传 headers，因此改为 `get(url, emptyMap())`，继续验证共享 Jsoup 请求路径与响应。
  2. `RhinoSourceScriptRuntimeTest.pureJsEngineBindsBookSourceToRootAndKeepsNavigationBaseSourceOnJava` 调用 suspend 的 `clearSourceState`，但测试函数不是 coroutine；改用现有 `runBlocking` 测试模式。
  3. 同文件的 BatchContentContext fixture 把 upstream `io.legado.app.data.entities.BookSource` 错误转换成 app engine `BookSource`；移除不适用的 `withPinnedRawJson()`，保持构造参数与 pinned 上游类型一致。
  4. `SourceScriptLocalFileStoreTest` 文件末尾存在孤立的 `.toByteArray()`，造成 Kotlin 语法错误；删除无归属表达式。
- 本次只修正上述三份第三类 App JVM 测试源码，不改变生产行为、上游 API、第二类阅读器代码、CI workflow、超时配置或第二层验收范围。
- 状态：PRODUCTION KOTLIN COMPILE PASSED IN RUN 51149272187; FOUR TEST-SOURCE COMPILE DEFECTS ROOT-CAUSED AND CORRECTED; NEXT EXACT-SHA FIRST-LAYER RUN PENDING。


### 第三类专属编号 492｜清除 Rhino Java 扩展中的第二处 BaseSource.get(String) ABI 冲突

- 日期：2026-12-23；承接记录 491；审查基线 main：`5e883db45a77578714354bb541ba3cf497647e52`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层证据：Run 51139072224（workflow 448736911，event=push，SHA `5e883db45a77578714354bb541ba3cf497647e52`）已完成，结论 failure。integration-contract、固定 Rhino artifact 和扩展源码完整性检查均通过；App JVM 在 `:app:compileDebugKotlin` 失败，尚未进入 JUnit。
- 编译器精确报告：`RhinoSafeSourceJavaExtensions.kt:917` 的 `get(url: String): Connection.Response` 与 `RhinoSafeSourceJavaExtensions.kt:949` 的 `get(key: String): String` 为 conflicting overloads。
- 上游契约复核：固定 `JsExtensions.kt` 仅有 `get(urlStr, headers)` 与 `get(urlStr, headers, timeout)` 两个网络 GET 入口；`BaseSource.get(key: String): String` 是单参数源作用域缓存 API。当前类同时实现两类 API，单参数网络 GET 是第二处非上游扩展。
- 修复：删除单参数网络 GET 便捷重载；保留 BaseSource 单参数缓存读取，以及 JsExtensions 双参数/三参数网络 GET。网络调用仍通过既有共享 source transport，不更改请求行为或超时策略。
- 回归：在 `RhinoBaseSourceGetCompatibilityTest` 增加反射 ABI 检查，锁定 `get(String)` 返回 String、`get(String, Any)` 返回 Jsoup `Connection.Response`；已有两参数 GET transport 测试继续覆盖真实网络 helper 路径。
- 分类：第三类第 3 项 Rhino 扩展 API / BaseSource ABI。与记录 491 是同一上游契约在两个不同本地宿主类中的重复偏差；不得将其误记为第二类阅读器问题。
- 状态：ROOT CAUSE CONFIRMED; SECOND CONFLICTING OVERLOAD REMOVED; REGRESSION ADDED; CURRENT-SHA FIRST-LAYER REVALIDATION PENDING。


### 第三类专属编号 491｜修复 BaseSource.get(String) 与非上游 Jsoup 单参重载冲突

- 日期：2026-12-23；承接记录 490；审查基线 main：`b2cfc66972d1cbdb636057f2a091028a3a02c71d`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层证据：Run 51131986713（workflow 448736911，event=push，SHA `b2cfc66972d1cbdb636057f2a091028a3a02c71d`）的 integration-contract、固定 Rhino artifact 和 12 个扩展源码校验全部通过；App JVM 阶段尚未运行测试，在 `:app:compileDebugKotlin` 失败。编译器精确指出 `SourceNavigationBridge.kt:410` 的 `get(key: String)` 隐藏 BaseSource 成员且缺少 override。
- 上游对照：固定 `BaseSource` 定义 `get(key: String): String`，用于源作用域缓存值；固定 `JsExtensions` 的网络 GET 只提供 `get(urlStr, headers)` 与 `get(urlStr, headers, timeout)`，不存在单参数网络 GET。
- 根因：`SourceNavigationBoundBaseSource` 通过接口委托承接 BaseSource 与 JsExtensions，却额外声明非上游 `get(urlStr: String): Connection.Response`。它与 BaseSource 的单 String 参数缓存 API 在 Kotlin/JVM 签名上冲突，且返回类型不同，不能通过简单增加 override 修复。
- 修复：删除非上游单参数 Jsoup GET 便捷重载；保留 pinned 的两参数/三参数网络 GET 与真实 BaseSource 单参数缓存 GET 委托，不改变 HTTP 请求路径。
- 回归：新增反射契约测试，断言单 String 参数 `get` 返回 String，而 `get(String, Any)` 返回 `Connection.Response`；现有真实 Jsoup 404 与 redirect 测试继续覆盖网络 GET。
- 边界：仅第三类 BaseSource/Jsoup helper ABI 与 App JVM 回归；不改变固定上游、请求语义、workflow、45 分钟限制或第二层范围。Run 511319 的失败是编译失败，不是单元测试失败；本次修复后需由唯一第一层工作流重新验证。
- 状态：ROOT CAUSE CONFIRMED; SOURCE + REGRESSION UPDATED; CURRENT-SHA FIRST-LAYER REVALIDATION PENDING.


**不需要用户手动启动 CI。** 在本轮验证授权已明确的前提下，完成真实且必要的代码/回归测试修复后，将代码、测试和同步文档一次性原子提交并推送到 `main`；只要改动命中 `.github/workflows/legado-stage1-tests.yml` 的 `push.paths` 且提交信息没有 `[skip ci]` / `[ci skip]`，GitHub Actions 就会自动启动第一层验证。推送后按精确 SHA 查询 workflow 448736911 并跟踪结果。不要让用户再手动点击、重复说“开始验证”或重复授权同一轮。

**禁止伪触发：** 文档-only、空提交、dummy/无关改动不能触发；没有真实必要代码/测试变更且无 dispatch 能力时，才如实报告阻塞。不得取消或重复触发 CI。第一层可包含用户明确授权的第二类 App JVM 测试，但第二层八大类验收仍独立。

---

### 第三类专属编号 490｜恢复验证 UI host 的前台 Activity 栈

- 日期：2026-12-23；承接记录 489；审查基线 main：`c5cd74530f231123e94b924ef88be6a9eec8c24e`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链：`BadcatApplication.onCreate()` 注册 `SourceVerificationUiHostLifecycle`；非 BaseActivity 的 AppCompatActivity 在 `onActivityResumed` 安装 host，`onActivityPaused/onActivityDestroyed` 清理；BaseActivity 自身在 `onResume/onPause` 安装/清理 host。
- 确认缺口：注册表只保存单个 `current`。当 BaseActivity A 仍处于可见/恢复状态，非 BaseActivity B 覆盖 host 后暂停，`clear(B)` 会把 current 置空，未恢复 A 的 host；之后书源验证码/浏览器验证请求会错误报 “host is not installed”。
- 修复：注册表改为按最近恢复顺序维护 host 集合；重复 install 同一 host 会移至栈顶，clear 只移除对应 host，移除顶层后自动恢复最近仍注册的 host。所有读写在同一锁内完成。
- 回归：新增覆盖 overlay 暂停后恢复底层 host、重复恢复不产生重复栈项的 JVM 测试；保留非 owner 清理与 host 不存在断言。
- 边界：只修改第三类宿主注册表及对应 App JVM 回归；未改 Legado 固定上游、书源请求/规则语义、工作流、超时限制或第二层范围。源码静态复核完成，Gradle/JUnit 尚未执行；本轮既有第一层授权可通过该真实 App 源码/测试改动触发唯一第一层 workflow 448736911，随后按精确 SHA 跟踪。不得把当前旧 SHA 的历史运行当作验证。
- 状态：SOURCE + REGRESSION UPDATED; CURRENT-SHA FIRST-LAYER VALIDATION PENDING.

### 第三类专属编号 489｜SourceVerification / RSS JS 宿主契约夹具修正（分类已拆分）

- 日期：2026-12-23；承接记录 488；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 旧第一层 Run 51113476535（SHA e22fd19d7aae326b41ac23e18d0833d2f6fc760）App JVM 阶段失败；日志实际报告 1,311 tests completed、154 failed，不是 155 项。
- 第三类仅保留两项：SourceVerification WebView URL 回传源码契约按真实多行参数格式检查；RSS JS contract 测试类补齐闭合边界。
- 原记录中的五项阅读器测试夹具已迁至第二类记录 1905；BottomWebViewDialog BottomSheet 主题已迁至第一类记录 1。混合提交的类别成果不再互相计数。
- 原始提交：c986cf35、e5fce569、7c9a086d、1c361e86、7155f8b7；均未触发验证。
- 状态：SOURCE REVIEWED; CURRENT-MAIN FIRST-LAYER VALIDATION NOT VERIFIED。

### 第三类专属编号 488｜修复第一层失败中确认的 BaseSource ABI 与 Raw AnalyzeUrl 测试宿主缺口

- 日期：2026-12-23；承接记录 487；审查基线 main：095e499aeeba62ba49544ad837a106224072bc7a；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层 Run 51089538998（workflow 448736911，event=push，SHA 095e499aeeba62ba49544ad837a106224072bc7a）的 integration-contract、固定 Rhino artifact 与 12 份扩展源码检查通过；`:app:testDebugUnitTest` 执行约 2 分 11 秒后失败，1,311 项中 157 项失败。它不是 45 分钟超时；失败分布跨 Rhino/宿主、Room/模型、阅读器、媒体及其他测试类别。
- 逐条日志确认本次闭合的三项第三类缺口：
  1. 固定 BaseSource 的 `evalJS(String, ScriptBindings.() -> Unit = {})` 仅有 Kotlin 默认参数，不会生成 Java/Rhino 可反射的一参数 JVM overload。导航 wrapper 只覆写双参数形式，书源脚本调用 `source.evalJS('...')` 报 `Can't find method ...evalJS(string)`。在 `SourceNavigationBoundBaseSource` 显式增加一参数 overload，并委托双参数导航上下文实现。
  2. `supportsSourceScopedLegadoTextDownloadReadAndDelete` 与 `downloadFileUsesSharedExternalCacheRelativeFileStore` 的 direct-runtime fixture 只注入文本 `sourceConnectRequest`。固定上游 `BaseSource.downloadFile` 使用 Raw AnalyzeUrl streaming host，因此实际落入 fail-closed 默认 callback。两项测试改为注入 `sourceConnectAnalyzeUrlBytesStream`，通过真实 InputStream 消费字节并返回无 body response snapshot；生产传输路径不变。
  3. 大字节数组回归直接读取 Rhino Java String 的 `.length`，实际得到反射方法对象而非 JS 字符数。显式 `String(...)` 转换后再读 `.length`，不添加非上游 helper ABI。
- 本次只修改导航 BaseSource wrapper 与三个对应测试点；未改 pinned 上游、生产 HTTP transport、规则语义、工作流、45 分钟限制、PoC-3 门禁或第二层范围。
- 其他失败未被错误归类为本次已修复：AppConfig 未初始化的 JVM fixture、其余 Rhino host/ABI 差异、静态源码测试路径、Room/模型测试、阅读器/媒体测试等仍须按唯一责任类别追踪。尤其不得把 157 项失败概括为一个超时问题。
- 执行边界：源码与回归已静态复核；本次未在本地运行 Gradle/JUnit。真实 app 源码/测试改动命中第一层 `app/src/main/**` 与 `app/src/test/**` push filter，按既有第一层授权通过一次原子 main 提交触发 workflow 448736911；只跟踪该精确 SHA，不启动第二层、不改 workflow、不构建 APK、不访问服务器、不触碰原始 APK/数据。验证状态仍以该 SHA 的 Actions 结果为准。
- 任务归属说明：用户最新活动仍是第三类第 6 项宿主接入；本记录是第一层失败证据揭示的第 3 项 BaseSource/JS ABI 跨项依赖修复，不改变六项顺序，也不宣称第 3 项整体完成。
- 状态：THREE CONFIRMED RHINO ABI/FIXTURE GAPS CORRECTED; SOURCE REVIEWED; FIRST-LAYER REVALIDATION TRIGGERED BY REAL CODE CHANGE; NOT VERIFIED UNTIL EXACT-SHA RUN COMPLETES.

### 第三类专属编号 487｜补齐真实 OkHttp readTimeout 与 callTimeout 的独立端到端验证

- 日期：2026-12-22；承接记录 486；基线 main：d3a627f131c913dfe010fab8c37d79d6a38c2df9；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核第一层启动规则：当前 GitHub 工具连接未提供 workflow_dispatch 写操作；必读清单明确要求无 dispatch 时，只能由命中 push.paths 的真实且必要代码/测试改动触发，禁止空提交/无关改动/改 workflow。
- 记录 486 已覆盖显式 callTimeout 的全程请求截止。继续核对发现 transport 还需独立证明 `timeoutMillis` 对应的 readTimeout 先于更长的 whole-call timeout 生效；配置 getter 测试只证明 OkHttpClient 参数，不能证明网络读取实际被中断。
- 新增本地 ServerSocket 回归：服务端读完请求头后不响应；客户端设置 `timeoutMillis=200ms`、显式 `callTimeoutMillis=2000ms`。断言请求到达、失败类型为 NETWORK、cause chain 含 timeout InterruptedIOException，且耗时低于 1500ms。该测试与 486 的 200ms callTimeout / 10s readTimeout 形成互补，分别验证读取超时与整次调用超时。
- 只增加 integration-contract 真实 transport regression 与第三类记录/索引/CI 摘要；不改生产实现、默认超时、workflow、依赖或 45 分钟限制。经此必要测试改动命中第一层 workflow 的 `integration-contract/src/test/**` push filter；单次原子提交后按精确 SHA 检查只启动 workflow 448736911。若出现任何额外 workflow，立即记录并核对，不取消运行。
- 状态：READ-TIMEOUT AND WHOLE-CALL-TIMEOUT HAVE DISTINCT LOCAL END-TO-END REGRESSIONS; SOURCE REVIEWED; FIRST-LAYER RUN PENDING.

### 第三类专属编号 486｜增加真实 OkHttp callTimeout 端到端回归

- 日期：2026-12-22；承接记录 485；基线 main：294adeffe138cdab1d9ff5a8cbc46b7e86933d64；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 生产超时链路静态闭合：`java.ajax(url, callTimeout)` → `RhinoSafeSourceJavaExtensions.ajax(..., callTimeout)` → production `sourceAjaxWithTimeout` → `LegadoJavaAjaxRequestAdapter.prepare()` → `SourceRequestFactory.create(callTimeoutMillis)` → `SourceHttpRequest.callTimeoutMillis` → `OkHttpSourceRequestClient.clientFor().callTimeout(...)`。现有 adapter、gateway、OkHttpClient builder 测试分别锁定中间契约。
- 现有 runtime `RULE_TIMEOUT` 回归模拟的是协程级 host timeout；真实 OkHttp `callTimeout` 属 HTTP transport timeout，按当前 transport contract 返回 `EngineErrorCode.NETWORK` 并携带 `InterruptedIOException`，不能错误要求它映射成 JS 规则执行超时。
- 新增 integration-contract 本地 ServerSocket 回归：服务端接收请求后不响应，客户端设置 10s read timeout + 200ms explicit callTimeout；断言请求确实到达本地服务、最终返回 NETWORK、cause chain 含 timeout `InterruptedIOException`，且总耗时小于 2s。无外网依赖，不改生产代码或默认 60s 上限。
- 本次只新增确定性 transport regression 和第三类文档；未运行 Gradle/JUnit/CI。第一层仍 NOT VERIFIED；不访问服务器、不构建 APK、不触碰原始 APK/数据、不启动第二层。
- 状态：REAL OKHTTP CALL-TIMEOUT REGRESSION ADDED; SOURCE REVIEWED; NOT EXECUTED; FIRST LAYER NOT VERIFIED.

### 第三类专属编号 485｜让纯 JS 源刷新回归通过导航绑定 BaseSource

- 日期：2026-12-22；承接记录 484；基线 main：c96a7802e1aa2e0ad47e6cd7d8a1a2561b0fea83；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 历史 App JVM 日志中的 `refreshJSLibInvalidatesOnlyScriptScopesAndPreservesSourceData` 触发 Android `Looper.getMainLooper()` 未 mock 的 JVM 错误。追踪发现该 fixture 是纯 JS 源（有 mainJs）；按固定上游 `JsSourceEngine.buildScope`，`source/sourceApi` 绑定真实 BookSource，而导航绑定 BaseSource 位于 `java.getSource()`。直接 `source.refreshJSLib()` 调用了原始 BaseSource 的 Android CacheManager 路径，绕过了 runtime lifecycle callback。
- 修复：该生命周期回归通过 `java.getSource().refreshJSLib()` 调用本 runtime 注入的 `SourceNavigationBoundBaseSource`，由 `refreshJSLibAction` 失效当前源的 JS scopes，同时保留 source/sourceApi 对真实 BookSource 的绑定和源数据状态断言。没有修改上游 BookSource 身份或生产 CacheManager。
- 本次只修改测试调用路径和第三类任务记录/索引/CI 摘要；不改生产代码、workflow、依赖或 45 分钟限制。未运行 Gradle/JUnit/CI；第一层仍 NOT VERIFIED。
- 状态：PURE-JS REFRESH TEST USES THE RUNTIME NAVIGATION HOST; SOURCE REVIEWED; NOT EXECUTED.

### 第三类专属编号 484｜收紧大字节数组回归与原始书源快照

- 日期：2026-12-22；承接记录 483；基线 main：873ce839df9b438bcc98f8c5fb185a555d02d663；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 静态复核记录 483 的字节数组断言时发现 `RhinoSafeSourceJavaExtensions.base64Encode` 只有 String overload，不接受 ByteArray；不能把不存在的 overload 当作测试 API。改为对 AES 结果执行 `copyByteRange(0, 2_097_168)` 并确认 `copyByteRange(0, 2_097_169)` 必然失败，精确验证 AES/CBC/PKCS5 输出长度；原始和复制的 2MiB+1 UTF-8 数据仍以解码后字符数验证。
- 清理 header API rawJson fixture 中重复的 bookSourceUrl key，确保原始快照单义。
- 本次仅修正 App JVM 测试表达式/fixture；不添加 Java ABI、不修改生产实现或 workflow。未运行 Gradle/JUnit/CI；第一层仍 NOT VERIFIED。
- 状态：BYTE ARRAY TEST USES ONLY EXISTING UPSTREAM-COMPATIBLE ABI; SOURCE REVIEWED; NOT EXECUTED.

### 第三类专属编号 483｜修正 App JVM 中暴露的 BaseSource/字节 ABI 测试夹具

- 日期：2026-12-22；承接记录 482；基线 main：6388819297f02bf68ddf2503486bba0857a95b85；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 历史 App JVM 失败清单中，三个 BaseSource 测试 fixture 未提供 `BookSource.rawJson`。当前 runtime 按设计从同一 sourceId 的原始 JSON materialize 固定上游 BookSource；rawJson 缺失时 `getPinnedBookSource()/getPinnedSource()` 为 null，不能用没有原始模型的测试对象假装生产 source。为 header、loginUi defaults、dynamic header fixtures 增加与 sourceId 一致的原始 JSON 快照。
- `toNumChapter` 的混合输入 `０三` 按 pinned `StringUtils.stringToInt` 先 full-to-half 后转整数/中文数；混合阿拉伯数字与中文数无法解析，正确结果是 -1。将测试输入改为纯全角数字 `０３`，仍验证 full-width normalization，而不是改变生产算法去迎合错误预期。
- Hutool `Sign.verify` 的上游方法签名接收 byte[] data 与 byte[] signature；测试传入 String 导致 Rhino 无匹配重载。改为 `java.utf8Encode(...)`，不增加非上游 overload。
- ByteArray 从 Java/Rhino 暴露的 `length` 是可调用方法而非测试中假设的 JS 数值属性。回归改用 `utf8Decode(...).length` 检查原始/复制数据长度，并用 Base64 字符串长度验证加密输出大小；copyByteRange 使用已知确切边界，仍验证大于 2MiB 输入不被裁切。
- 本次只修改 App JVM 测试 fixture/assertions 与第三类文档；不修改生产 ABI、上游行为、workflow、依赖或 45 分钟限制。未运行 Gradle/JUnit/CI；第一层仍 NOT VERIFIED。未访问服务器、未构建 APK、未触碰原始 APK/数据、未启动第二层。
- 状态：SOURCE FIXTURES ALIGNED WITH PINNED MODEL/ABI; TEST EXPECTATIONS ALIGNED WITH PINNED UPSTREAM; NOT EXECUTED; FIRST LAYER NOT VERIFIED.

### 第三类专属编号 482｜补齐所有直接 Runtime 的 downloadFile streaming 测试宿主

- 日期：2026-12-22；承接记录 481；基线 main：be88f4d4e6ee58d83f9e42648a849ff553f5189e；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 继续检查历史 App JVM 日志，发现同一缺失 seam 还影响 `downloadFileUsesUpstreamExtFallbackWhenUrlHasNoLegalSuffix`。它与 source-file/cache manager 测试一样直接 new `RhinoSourceScriptRuntime`，只注入了 text `sourceConnectRequest`，没有注入 raw streaming callback；Pinned `java.downloadFile` 明确走 `httpConnectBytesStreamRequest`，因此该测试也必然命中 fail-closed 默认 callback。
- 修复：为该测试注入 `sourceConnectAnalyzeUrlBytesStream`，通过 ByteArrayInputStream 将 payload 交给消费者，返回无 body snapshot。与记录 481 的 source-file/cache fixture 一致；生产 factory 的 streaming host 已在 `BadcatReadingEngineFactory` 和 `BadcatSourceHttpGatewayFactory` 中接通，不添加新生产路径。
- 本次只修改 App JVM 测试 fixture 和第三类文档索引/状态；未修改生产 transport/runtime、workflow、依赖或 45 分钟限制。未运行 Gradle/JUnit/CI；第一层仍 NOT VERIFIED。未访问服务器、未构建 APK、未触碰原始 APK/数据、未启动第二层。
- 状态：ALL IDENTIFIED DIRECT-RUNTIME DOWNLOADFILE FIXTURES HAVE STREAM HOST; SOURCE REVIEWED; NOT EXECUTED; FIRST LAYER NOT VERIFIED.

### 第三类专属编号 481｜修正 Source file helpers 测试缺失的 AnalyzeUrl streaming host fixture

- 日期：2026-12-22；承接记录 480；基线 main：69ac078a579fbc2d67af53c3b5bc4c804a4d750e；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层 App JVM 日志中的 sourceFileHelpersUseAnalyzeUrlAndGlobalCacheManagerPathMapping 失败并非生产 factory 没接 streaming host。直接创建 RhinoSourceScriptRuntime 的测试 fixture 只注入了 sourceConnectRequest，却没有注入 sourceConnectAnalyzeUrlBytesStream；Pinned upstream downloadFile 会通过 httpConnectBytesStreamRequest 走 raw AnalyzeUrl streaming 分支，故落到 runtime 的 fail-closed 默认实现。
- 生产接线核对：BadcatReadingEngineFactory 在 main 中为 sourceConnectAnalyzeUrlBytesStream 注入 SourceHttpGateway.execute(... useWebView=false, rawBytes=true, streamBody=streamConsumer)；BadcatSourceHttpGatewayFactory 也有同样接线。生产 callback 已存在，不添加第二条 transport 路径。
- 修复：在 sourceFileHelpersUseAnalyzeUrlAndGlobalCacheManagerPathMapping 的测试 runtime fixture 中注入 streaming callback；使用 ByteArrayInputStream 向消费端提供响应字节，并返回与 streaming contract 一致的无 body snapshot。保留原有 request 计数及跨 runtime CacheManager 映射断言。
- 本次只修改 App JVM 测试 fixture 与第三类任务记录/索引/CI 摘要；不修改生产 runtime、transport、workflow、依赖或 45 分钟限制。未运行 Gradle/JUnit/CI；第一层仍 NOT VERIFIED。未访问服务器、未构建 APK、未触碰原始 APK/数据、未启动第二层。
- 状态：STREAMING HOST TEST FIXTURE CORRECTED; PRODUCTION FACTORY WIRING SOURCE-REVIEWED; NOT EXECUTED; FIRST LAYER NOT VERIFIED.

### 第三类专属编号 480｜修正 Rhino 单请求超时回归的错误 fixture

- 日期：2026-12-22；承接记录 479；基线 main：58940a4b4d71752f6516b3a4c7e6ee4adda259eb；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 第一层运行日志定位到 App JVM 的 localRhinoTimeoutCancelsItsInFlightHttpRequest。原测试只注入 sourceAjax 并永久 awaitCancellation()，脚本却调用无显式超时的 java.ajax('/slow')；该测试 seam 不会自行模拟 OkHttp 的 callTimeout，因此没有任何超时事件，测试必然一直等待。这不是生产 HTTP transport 的超时证据，而是回归测试没有真正配置 timeout。
- 修复：改为调用 java.ajax('/slow', 1_000)，强制进入 sourceAjaxWithTimeout；fixture 在 timeout-aware transport 回调中以 withTimeout(callTimeoutMillis) 模拟真实 transport call timeout，并在 finally 记录请求取消。另以普通 sourceAjax 回调主动报错，确保显式超时不能静默走无超时路径。
- 批量 timeout 回归已能推进到后续测试；当前剩余 timeout 卡点是单请求 fixture 未提供 timeout 事件。日志还暴露 sourceFileHelpersUseAnalyzeUrlAndGlobalCacheManagerPathMapping 的独立失败：Raw AnalyzeUrl streaming host 未连接，不能混同为 timeout 问题。
- 变更范围：仅修改 App JVM 回归 fixture；未修改生产 timeout 语义、Rhino bridge、workflow、45 分钟上限或第二层。静态复核已完成；本次未运行 Gradle/JUnit/CI。因验证仍需单独授权，提交使用 [skip ci]，不触发验证。
- 状态：SINGLE-REQUEST TIMEOUT FIXTURE CORRECTED; SOURCE REVIEWED; NOT EXECUTED; FIRST LAYER NOT VERIFIED.

### 第三类专属编号 479｜补齐 BaseSource 便捷重载、登录信息 null 语义与真实本地超时回归

- 日期：2026-12-22；承接记录 478；起始 main HEAD：05cdf6aeeb80fe5e418b10afdc50ce863b97fd34；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上一轮第一层的 App JVM 在批量 timeout 回归处未完成；记录 480 随后修正了单请求 timeout fixture。历史取消运行不作为验证证据。
- 重新追踪批量 AJAX timeout 回归：测试的 `sourceGet` 永远 `awaitCancellation()`，却没有任何 `withTimeout` 或外层 timeout；运行时只有在请求实际抛出 `TimeoutCancellationException` 时才映射 `RULE_TIMEOUT`，所以测试本身不会产生预期的本地超时。回归改为在请求回调中用 `withTimeout(1_000)` 模拟真实 transport timeout，并新增父 evaluation Job 取消用例，分别覆盖请求超时和外层取消时的 in-flight 清理。
- 登录 UI/action 的失败也不是测试参数写错：`SourceLoginSession` 暴露一参数 `evalLoginUiV2` 与三参数 `evalLoginActionV2` 便捷重载，但 `SourceNavigationBoundBaseSource` 只覆盖完整 3/5 参数方法。补齐 wrapper 的公开便捷重载，回归恢复真实书源 JS 调用形式。
- 继续闭合 BaseSource Map 语义：`getLoginInfoMap()` 原先把已存 JSON null 转成空字符串；固定上游 Gson map 保留 null。改为保留底层 Map 值，并在同一 Rhino 回归中断言 login header、合并 header、login info 三条路径的 null key/value。
- 本次仅修改 app runtime/测试与第三类文档；不改 workflow、依赖、45 分钟时限、PoC-3 fail-closed 门禁或第二层。第一层仍 NOT VERIFIED，第二层 NOT STARTED；不访问服务器、不构建 APK、不触碰原始 APK/数据。

### 第三类专属编号 478｜闭合批量取消、BaseSource Map 空值与测试契约问题

- 日期：2026-12-22；承接记录 477；起始 main HEAD：a4b3dfa90bf613874737eec87de1b1e108cf6600；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 前一轮 App JVM 通过 integration-contract、固定 Rhino artifact 和 12 个扩展源码校验；App JVM 有两项失败，随后批量 timeout 回归一直未结束，作业最终被取消。
- 批量取消根因：`RhinoSafeSourceJavaExtensions.executeBatchRequests()` 只轮询 `RhinoContext.coroutineContext`，但固定上游 `RhinoScriptEngine.evalSuspend()` 并不设置该字段，故轮询线程看不到实际求值 Job。修复为从 `RhinoSourceScriptRuntime` 显式注入本次 evaluation Job，并在每次 completion poll 时检查；取消后沿用原有 Future cancel / executor shutdown 路径。未改固定上游 Rhino、未延长 45 分钟时限。
- BaseSource Map 根因：导航 wrapper 的 `getLoginHeaderMap()` 用 `mapNotNull` 丢弃 JSON null 项，`getHeaderMap()` 也过滤 null；固定上游 Gson Map + `putAll` 保留这些键。修复为保留 Map 中的 null 值，并在回归中检查 login/header 两条路径。
- 两项失败中的测试契约修正：Login UI/action 测试改用固定方法真实的 3/5 参数签名；纯 JS 源的 jsLib 刷新测试移除无关的 `source.refreshExplore()`（它调用 Android Handler/Looper，不属于该测试目标；当前 invocation refresh callback 已由独立回归覆盖）。
- 回归：扩展批量 AJAX 超时取消测试继续验证两个 in-flight 请求均启动且均被取消；Map 测试增加 null key 保留断言。源码和测试已静态复核；新的第一层由本次真实 app 源码/测试改动触发，具体 Actions run 以精确 SHA 查询为准。
- 边界：不改 workflow、45 分钟时限、PoC-3 fail-closed 门禁或第二层；不访问服务器、不构建 APK、不触碰原始 APK/原始数据。第一层仍 NOT VERIFIED，第二层 NOT STARTED。

### 第三类专属编号 476｜修正 CookieStore 成员调用与 Jsoup nullable Element 测试断言

- 日期：2026-12-22；承接记录 475；失败运行：Run 562（50961765870），提交 7dbba229fe4f03aef11f90b03bd3202a4535f51d。
- 失败证据：Run 562 的 integration-contract、固定 Rhino artifact 校验、12 份 Rhino 扩展源码校验全部通过；App JVM 编译错误已从 132 条收敛到 4 条，全部位于两份测试源码：CookieStoreFacadeTest 后两处仍把 CookieStore object 成员当作顶层函数调用；RhinoJsoupConnectionResponseTest 的 Jsoup Elements.first() 返回可空 Element，另两处未判空。
- 修复：统一将三处 base URL helper 调用限定到 CookieStore object；对 Jsoup first() 结果使用 requireNotNull，保留原本应有的元素存在断言，不改变解析器行为。
- 状态：源码修复已提交；Run 562 保持 FAILURE，不重跑、不取消。Run 563（commit 1029661f49ec6564796c210aeaa4d815d4bac524）已由前一真实测试改动触发且继续运行；本次修复提交会按 push fallback 触发新的第一层。第二层不启动。

### 第三类专属编号 475｜按真实 OkHttp Builder 前置 URL 完善测试 fixture

- 日期：2026-12-22；承接记录 474；基线提交：7dbba229fe4f03aef11f90b03bd3202a4535f51d。
- 静态复审发现：将 Request.Builder 扩展恢复为 pinned upstream 的 Unit 返回契约后，OkHttp helper 回归仍有两处 fixture 语义未闭合：FormBody 的 encodedName() 返回编码值，不是解码后的字段名；postForm/postJson/postMultipart 只设置请求体，build() 仍要求先设置 URL。
- 修复：普通表单字段断言改用 FormBody.name()；所有仅测试 body 构造的 Request.Builder 先设置测试 URL，encoded 表单仍用 encodedName/encodedValue 验证编码字面量。没有更改扩展实现或生产 API。
- 验证边界：Run 562 的 integration-contract、固定 Rhino artifact/source 校验已通过，App JVM 测试仍在执行；本记录是针对测试 fixture 的源码复审修正，不宣称 Run 562 或第一层通过。修复提交会由 push fallback 触发新的第一层；不取消已启动的 Run 562，不启动第二层。

### 第三类专属编号 474｜闭合 Run 561 暴露的 App JVM 测试编译缺口

- 日期：2026-12-22；承接记录 473；失败运行：Run 561（50959543155），提交 f107f83956b06163f27c196c02f55235c567ad7e；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：第一层的 :integration-contract:test、固定 Rhino artifact/source 校验均通过；失败发生在 :app:compileDebugUnitTestKotlin，因此 App JVM 测试用例尚未执行。编译日志显示 132 条 Kotlin 诊断，覆盖 18 份测试源码；另有 1 份测试的弃用临时目录 API 警告被当前严格编译策略提升为错误。
- 根因分类：测试仍链式调用固定上游返回 Unit 的 OkHttp Request.Builder 扩展；测试 fixture 假定 inputs 为 data class；过期请求 DTO 字段/nullable 标志、BaseSource 扩展导入、CookieStore object 成员归属和 BookSource 新必填 baseUrl 未同步；JUnit/Kotlin 测试断言导入、项目文件 helper、Jsoup nullable parse、重复 import、awaitCancellation 泛型及 deprecated createTempDir；Rhino host callback 仍返回 String 而生产 ABI 要求 SourceHttpResponse，构造器已不再接受 timeoutMillis，且一处 Kotlin/JS 字符串转义与文件末尾类闭合不完整。
- 修复：仅修正受影响的 App JVM 测试源码，使断言和 fixtures 对齐当前生产 API/固定上游；没有更改生产 API 来迎合旧测试，没有删减测试或放宽行为断言。OkHttp 测试现在按 upstream Unit-returning helper 先构造 builder 再 build；Rhino host 测试按 SourceAjaxHostCall 的 SourceHttpResponse 契约返回响应；移除无效 constructor 参数并保留请求 timeout 语义测试；修正项目测试工具与类边界。
- 审查边界：生产源码未改；第一层 workflow 未改；没有构建 APK、访问服务器、触碰原始 APK/数据或启动第二层。当前修复待第一层复验；不把静态源码修复宣称为编译/测试通过。

### 第三类专属编号 473｜验证取消时先完成 UI 关闭再允许等待线程清理

- 日期：2026-12-22；承接记录 472；起始 main HEAD：9a57bebd55c51f29fcf845d4f423a7cd17ed13d9；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 真实缺口：`cancelVerificationAttempt()` 先发布空结果并唤醒等待线程，再执行 Activity/UI 关闭回调。等待线程轮询 `getResult()`，并不依赖 `unpark` 才能继续，因此可能在 UI 关闭完成前进入 `clearResult()`，提前移除 attempt。
- 修复：为每次验证 attempt 增加 UI teardown 完成门闩；取消路径先标记 closing、发布取消结果并执行 UI close callback，finally 中释放门闩并 unpark。等待线程的 `clearResult()` 在取消关闭期间等待门闩，再移除 attempt；保留中断状态，不因中断泄漏 attempt。若正常清理先取得 attempt 锁，取消路径会识别映射已变化并退出。
- 回归：将原来依赖重复调度的竞态测试改为确定性双线程门闩测试：人为阻塞 UI close callback，同时让等待线程观察取消结果并尝试清理；断言 callback 返回前 attempt 仍存在，释放 callback 后等待线程才完成清理。
- 变更边界：仅修改 SourceVerificationHelp 生命周期与其 JVM 回归；不改变验证结果格式、UI 路由、书源请求、PoC-3 门禁或第二层范围。源码静态复核完成；Gradle/JUnit 尚未执行。
- 第一层触发：本次生产源码与 App JVM 回归均命中 `legado-stage1-tests.yml` 的 `app/src/main/**`、`app/src/test/**` push 路径；按清单 fallback，以无 skip 标记的单次原子 main 提交触发第一层。第二层不启动。

## 当前第一层状态（2026-12-22，记录 480）

- 批量 timeout fixture 已在后续运行日志中推进到后续测试；单请求 timeout fixture 原先未提供 timeout 事件，记录 480 已改为显式 callTimeout-aware transport。
- 第一层仍 NOT VERIFIED：记录 480 仅完成源码静态复核，尚未运行编译或 JUnit；不得以历史运行替代本次 SHA 的结果。
- 第一层 45 分钟上限与工作流保持不变。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed；第二层未启动。

### 第三类专属编号 472｜记录 471 测试源码修复后的残留尾段清理

- 日期：2026-12-22；承接记录 471；起始 main HEAD：60e4e2640c01317e61cee6cdd1bf91c10cd51c1f；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核发现：记录 471 修正 WebJsExtensionsContractTest 的 Kotlin 字符串字面量时，文件末尾仍残留一份重复测试片段；它位于测试类闭合大括号之后，仍会造成 Kotlin 顶层语法错误，因此记录 471 的“测试源码已修复”结论不完整。
- 修复：删除类闭合之后的重复尾段，保留类内全部 5 个契约测试与 window.$JSBridgeResult 字面量断言；未删减测试用例、未放宽断言、未改生产代码。
- 静态复核：确认文件只保留一个完整测试类，末尾以类闭合大括号结束；SourceNavigationBridgeTest 与 SourceVerificationHelpTest 的记录 471 修复继续保留。
- 验证边界：仅做 GitHub 源码静态检查；未运行 Kotlin/Gradle/JUnit、第一层验证或 CI，未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。第一层仍 NOT VERIFIED；第二层未启动。
- 状态：DUPLICATE TOP-LEVEL TEST TAIL REMOVED; SOURCE REVIEWED; NOT COMPILED OR TESTED.

## 第一层验证启动办法（当前有效）

- 专用工作流：`.github/workflows/legado-stage1-tests.yml`（workflow ID `448736911`）；仅覆盖 `:integration-contract:test`、固定 Rhino artifact/12 个扩展源码完整性校验、`:app:testDebugUnitTest`。
- 触发优先级：有可用的 workflow-dispatch 操作时，对已审查的当前 `main` HEAD 直接 dispatch；否则复用历史上已成功的 GitHub Push 触发办法：必须有真实且必要的代码/回归测试改动命中该 workflow 的 `on.push.paths`，一次性原子提交并推送到 `main`。用于触发的提交信息不得包含 `[skip ci]` 或 `[ci skip]`。
- 禁止空提交、虚构测试、无关文件改动或仅为触发 CI 而修改 workflow。仅改文档不命中当前 paths filter；若没有真实代码改动且没有 dispatch 接口，必须如实报告未启动，不得伪报。
- 启动确认：按本次提交 SHA 查询 event=push 的 Actions runs，并核对 workflow ID/path；再跟踪 jobs、结论和上传的测试报告。旧 SHA 的历史 run 不算当前验证。
- 第二层 Room KSP/schema/API 35 instrumentation 与八大类完整验收完全分离，不得随第一层启动。

---

### 第三类专属编号 464｜同步 TOC 入口明确拒绝需要 Legado 状态运行时的 @put/@get 规则

- 日期：2026-12-22；承接记录 463；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游契约：固定上游 `AnalyzeRule.getStringList()` 会在规则求值前调用 `putRule(sourceRule.putMap)`，并在 JSON、XPath、CSS、JS 等规则分派期间读取/写入 RuleData 状态；`BookChapterList` 的 `nextTocUrl` 直接经此入口按 `isUrl=true` 求值。因而 `@put:{...}` / `@get:{...}` 不是普通 CSS/XPath 文本。
- 真实缺口：同步兼容入口 `CssTocParser.parse()` 没有 RuleData/SourceScriptRuntime，原先只拦截 JS 与插值标记；带状态指令的规则会落入普通 selector dispatcher，错误分类不稳定，且可能被误当作 selector。
- 修复：同步入口统一扫描 TOC 全部规则字段，凡包含 JS、插值、`@put:` 或 `@get:` 均返回 `UNSUPPORTED_RULE`，要求走具备 Legado runtime 的 `parseWithScripts()`；不伪造空状态，也不改变异步路径行为。
- 回归：新增 `synchronousParserRejectsStatefulPutAndGetRulesWithoutRuntime`，分别锁定 `@put` 和 `@get` 不会进入同步 selector evaluator；原有异步 `@put/@get` 目录行规则测试继续覆盖具备 runtime 的路径。
- 范围：只明确同步 API 的能力边界；未修改固定上游语义、异步求值、宿主接线、UI、缓存或持久化。源码静态复核完成；Gradle/JUnit/CI 尚未执行。
- 状态：STATEFUL TOC RULES FAIL-CLOSED IN SYNC API; ASYNC RUNTIME PATH PRESERVED; FIRST-LAYER TRIGGER COMMIT PREPARED, RUN CONFIRMATION PENDING.

### 第三类专属编号 463｜同步 TOC 兼容入口回归补强

- 日期：2026-12-22；承接记录 462；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核：同步 `CssTocParser.parse()` 与脚本型 `parseWithScripts()` 继续保持各自执行边界；同步入口在解析前拒绝 JS/插值规则，普通 XPath/regex/collection 分页走同步 evaluator，脚本分页走 suspend evaluator。
- 清理：移除同步 evaluator 中未使用的 `BookSource` 参数，避免留下误导性的宿主依赖。
- 回归：新增 `synchronousParserRejectsJavaScriptNextTocRuleWithoutRuntime`，锁定同步 API 不会静默吞掉或尝试执行 JS nextTocUrl；既有 XPath、regex、collection 和 async script pagination fixtures 继续覆盖各自路径。
- 静态复查：确认同步 parse 的所有调用点均不再引用 suspend evaluator；唯一 suspend evaluator 调用点仍在 `parseWithScripts()`。未运行编译、JUnit 或 CI。
- 状态：SYNC/SUSPEND CALL BOUNDARY REVIEWED; FAIL-CLOSED REGRESSION ADDED; NOT EXECUTED.

### 第三类专属编号 462｜第一层失败闭环 — 保留同步 TOC parser 与异步脚本分页执行边界

- 日期：2026-12-22；承接记录 461；失败验证：Run 548（50943565983），head `50767bf0d4e3a8bfd7fbd87d18a65ca2480cb581`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：第一层 `:integration-contract:test` 在 `CssTocParser.kt:414` 的 Kotlin 编译阶段失败：同步 `parse()` 调用了 suspend `evaluateNextTocUrls()`。该调用来自 50767bf 将 nextTocUrl evaluator 改为 suspend 以支持脚本运行时，但遗漏了仍保持同步的兼容 parser。后续 Rhino artifact/source checks 和 App JVM tests 因 job fail-fast 被跳过。
- 根因闭合：`CssTocParser.parse()` 是既有非挂起 API，且在其入口明确拒绝 JS/插值规则；`parseWithScripts()` 才是持有 SourceScriptRuntime 并允许 suspend JS 求值的路径。不能简单把同步 API 改成 suspend，否则会破坏现有同步调用契约。
- 修复：新增仅供同步 `parse()` 使用的 `evaluateNextTocUrlsWithoutScripts()`，保留 direct-get、正则和普通规则提取，并对 JS 明确 fail-closed；将 URL 解析、去重与错误映射提取为共享 `resolveNextTocUrls()`。异步 `evaluateNextTocUrls()` 继续由 `parseWithScripts()` 调用并保留 JS runtime 行为。同步 parse 的调用点改用同步 evaluator。
- 回归覆盖：现有 `CssTocParserTest` 已有同步 parse 的 XPath next-page 与 regex next-page 用例，以及脚本分页的独立 suspend 用例；本修复保持这两条路径分离。源码静态检查已完成；未运行测试/编译。
- 验证边界：Run 548 是本次唯一第一层聚合运行，结果 FAILURE；未重跑、未启动新 CI、未启动第二层、未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。修复提交后仍需获准执行后续验证。
- 状态：SYNC/SUSPEND CALL-BOUNDARY FIXED IN SOURCE; REGRESSION COVERAGE PRESENT; NOT COMPILED OR TESTED.

### 第三类专属编号 461｜六项整体源码审查与第一/二层验证拆分

- 日期：2026-12-22；审查基线 main：143a91cf413de89e2d8b5bd10406e9a203b836b8；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 用户确认的整体边界：第三类第 1–6 项必须作为一个整体完成源码审查、跨项缺口修复和合并；随后只执行一次第一层验证。Room KSP/schema 导出、API 35 Room instrumentation 等额外验证全部归第二层，不得作为第一层阻塞条件。
- 六项审查结论：
  1. 官方模型/无损序列化：复核 pinned 模型投影、原始 JSON 保留、导入/导出与 Room raw companion 路径；本轮未发现新增模型/序列化实现缺口。
  2. AnalyzeRule/AnalyzeUrl：按固定上游与 Phase 2 exclusions index 复核；未触发既有排除项的重开条件。现有选择器/规则能力仍有兼容矩阵明确列出的部分边界，不宣称完整书源语义已全部验收。
  3. Rhino/BaseSource/JS 生命周期：BaseSource 与 pinned 上游 blob 完全一致；复核完整 JsExtensions ABI、真实 BookSource 绑定、导航 wrapper 和 source scope 生命周期。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed。
  4. 搜索/详情/目录/正文链：复核统一 SourceReadingEngine、共享 gateway/runtime、直达详情与初始目录响应复用、目录分页/URL 去重及阶段错误路径；记录 459 的 URL 身份语义修正仍与 pinned BookChapter/Room 主键一致。规则覆盖范围仍以兼容矩阵为准。
  5. 批量正文/token/持久化：复核 WebBook 批量分派、BatchContentContext、请求开始 token、BookHelp 单一缓存 owner、未回存章节单章回退与失效/释放路径；批量章节对象按上游 index 语义解析，重复 URL 仅作为异常/瞬态输入防御，不代表合法持久化目录允许同书重复 URL。
  6. Android 宿主接入：复核进程级唯一 factory/engine、导入/登录/SourceHelp/SourceConfig 复用宿主、WebBook 单章/批量正文接线、错误分类、章节 index 传递和续读/书签恢复；记录 460 的空标题上游默认值修复保留。
- 跨项结果：未发现需要新增生产代码改写的缺口；纠正兼容矩阵中“拒绝重复书源 URL”的过期描述，固定上游导入允许重复 URL 并按 DAO REPLACE 处理。批量上下文说明同步澄清重复 URL 只作防御性输入，不改变执行语义。
- 第一层唯一范围：`:integration-contract:test`、固定版本 Rhino artifact 与扩展源码校验、`:app:testDebugUnitTest`（包含受限 Rhino host 与第三类 app 单元回归）。六项一次性纳入同一个第一层工作流。
- 第二层范围：Room KSP/schema export、API 35 Room instrumentation，以及其余八大类完整验收；本轮不启动第二层。
- 工作流调整：原混合 workflow 已拆为第一层专用 workflow 与仅手动触发的第二层 Room workflow；第一层不再包含 Room KSP/schema/API 35 instrumentation。
- 验证状态：后续精确 SHA 的第一层 Run 51220326325 已通过；本次 499 仅做静态源码复核，未重复运行测试。第二层八大类未启动；PoC-3 六项门禁仍未批准。未构建 APK、未访问服务器、未触碰原始 APK/原始数据。
- 状态：SIX-ITEM SOURCE REVIEW COMPLETE; FIRST-LAYER PASSED ON EXACT SHA ce08dcdbc227f3ff79302969c905d60cc9f2d17b; SECOND-LAYER NOT STARTED.

### 第三类专属编号 460｜第六项推进中的前置契约修复 — 空标题章节不得被宿主入口拒绝

- 日期：2026-12-22；起始 main HEAD：288564141a08fe78f9e375cae3ffd6d32c6ed28a；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 发现来源：执行第三类第六项 Android 宿主接入审查时，回看统一引擎入口与 pinned BookChapter 模型，发现单章和批量 SourceReadingEngine 入口额外要求章节标题非空。
- 上游契约：固定 BookChapter.title 是非空类型 String，但默认值为 ""；上游模型没有把标题非空作为真实章节身份/正文请求前置条件。章节归属由 bookUrl、章节 url、卷标记及批量 index 约束。
- 修复：单章入口移除 chapter.title.isBlank() 拒绝条件；批量入口移除对应标题检查。保留书籍归属、章节 URL、非卷章节和批量 index 唯一性校验。SourceChapterContentService 原有单章/批量处理链可接收空标题，未增加第二套处理分支。
- 回归源码：SourceReadingEngineTest 新增空标题单章通过原生 loader 并返回正文的测试；SourceReadingEngineBatchContentTest 新增空标题章节进入批量 processor 的测试，同时保留现有错书、卷标题、重复 index 拒绝测试。
- 审查边界：复核两个引擎入口、正文 service 的标题回退/processor 路径和 pinned BookChapter 字段默认值；未改 UI、缓存 owner、持久化、Room schema、WebBook 或 PoC-3 fail-closed 门禁。源码审查完成，测试尚未执行。
- 第一层验证边界：用户已授权第一层验证，但现有 .github/workflows/legado-stage1-tests.yml 除第一层目标外还执行 Room KSP/schema export 与 API 35 Room instrumentation；按 AGENTS.md 边界，未获这两项额外检查授权前不得触发该整套 workflow。没有修改 workflow 或启动 CI。
- 状态：EMPTY-TITLE UPSTREAM CONTRACT FIX + SINGLE/BATCH REGRESSION SOURCES ADDED; CODE REVIEWED; FIRST-LAYER EXECUTION BLOCKED BY WORKFLOW SCOPE.

### 第三类专属编号 459｜第四项依赖复核 — 恢复与固定上游一致的 TOC URL 身份去重

- 日期：2026-12-22；承接记录 458；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核发现：记录 458 对上游 `LinkedHashSet<BookChapter>` 的解释有误。固定 `BookChapter.kt` 明确覆盖 `equals/hashCode`，仅以 `url` 判断相等；Room 主键是 `(url, bookUrl)`，并对 `(bookUrl, index)` 设唯一索引。因此同一本书的 URL 本来就是章节身份的一部分，重复 URL 不是有效目录状态；`SourceTocService.distinctBy { it.url }` 与上游语义一致。
- 修正：撤销记录 458 引入的三处 `distinct()` 改动，恢复增量、分支及最终 TOC 合并按 URL 去重；恢复原跨页重复 URL 回归测试。下一页请求 URL 的 cycle/dedup 规则保持不变。
- 同步纠正记录 456/457 的问题描述：index + URL 传递和书签索引化仍作为跨 Activity 的稳定身份强化保留；但“合法目录可含同 URL 不同章节并因此发生书签覆盖”的前提不成立。记录 456 的重复 URL resolver 测试仅用于损坏/异常输入的 fail-closed 防御，不代表正常上游数据模型允许重复 URL。
- 结果：TOC URL 去重已回到 pinned upstream 行为；记录 458 的错误实现和测试预期已被纠正。没有修改 BookChapter 模型、Room 主键/索引、目录持久化或书签 UI。
- 验证边界：固定上游 `BookChapter.kt`、`BookChapterList.kt` 与 Room DAO 静态对照；源码和回归测试已复核，未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：PINNED URL-IDENTITY DEDUPE CONFIRMED; INCORRECT RECORD-458 CHANGE REVERTED; SOURCE REGRESSION RESTORED, NOT RUN.
### 第三类专属编号 458｜第四项依赖复核 — TOC URL 去重与上游身份语义核对（已由 459 更正）

- 日期：2026-12-22；承接记录 457；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 历史判断：曾把上游 `LinkedHashSet<BookChapter>` 误读为按全部字段相等，因而暂时把本地 `distinctBy { it.url }` 改为 `distinct()` 并改写测试。
- 更正：固定上游 `BookChapter.kt` 覆盖 `equals/hashCode`，比较键实际就是 URL；Room 也以 `(url, bookUrl)` 为主键。因此本地 URL 去重本来与上游一致，记录 458 的实现变更不正确。
- 该错误变更已由记录 459 完整撤销；本条保留为审计轨迹，不作为实现成果或待办。
- 状态：SUPERSEDED BY RECORD 459; NO ACTIVE CODE CHANGE.
### 第三类专属编号 457｜第六项 — 修正续读索引回退条件并强化书签稳定身份

- 日期：2026-12-22；承接记录 456；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因一（续读）：`SourceChapterActivity.loadInitial()` 的索引回退分支误写为 `takeIf(String::isBlank)`。正常章节 URL 非空，因此分支永远不执行；缺少显式 index 的入口无法使用已保存的稳定章节序号。回退若不校验 URL，也可能把其他章节的旧 index 套用到当前章节。
- 修复一：仅当当前 `currentChapterUrl` 非空且与该书持久化阅读进度 URL 完全一致时，才读取保存的 index；显式 Intent index 始终优先。
- 书签身份强化：新书签键编码 chapterIndex + URL；管理页兼容旧三段键和新四段键，旧键仅在存储 index 匹配，或无 index 且完整目录确认 URL 唯一时接受。上游 BookChapter 本身以 URL（同书范围）作为身份，因此索引化是额外一致性/陈旧状态防护，不是修复“正常目录重复 URL”碰撞。
- 回归源码：覆盖续读 URL/index 回退门槛、复合书签身份、旧键唯一性兼容、完整目录门槛和管理页新旧键解码。源码已补，未运行。
- 验证边界：源码静态复核和回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：RESUME INDEX FALLBACK FIXED + INDEX-QUALIFIED BOOKMARK STATE; REGRESSION SOURCES ADDED, NOT RUN.
### 第三类专属编号 456｜第六项 — 阅读器宿主传递稳定章节身份，消除 URL-only 恢复歧义

- 日期：2026-12-22；承接记录 455；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：SourceBookActivity → SourceChapterActivity 的部分入口只传 chapter URL，没有显式传递持久化章节 index；续读、书签和历史记录也只保存 URL，跨 Activity 恢复时无法验证索引与请求章节是否一致。
- 上游身份约束：固定 BookChapter 的 Room 主键是 `(url, bookUrl)`，并对 `(bookUrl, index)` 设唯一索引；BookChapter.equals/hashCode 以 URL 为身份。因此正常上游目录不会在同一本书内产生重复 URL。resolver 对重复 URL 的 fail-closed 行为是防御损坏/异常输入，不是声称合法目录允许重复 URL。
- 修复：新增平台无关 `resolveChapterIdentity()`；有 index 时必须同时匹配 index + URL，URL-only 旧记录仅在唯一匹配时恢复。目录打开、续读、书签、阅读历史和目录恢复均传递可用 index；阅读进度、书签和新历史记录持久化 index。目录刷新后的当前章节定位按 index + URL 配对。
- 兼容：旧进度/历史/书签仍可按唯一 URL 恢复；异常或无法唯一定位的记录不再静默选择第一项。未改变 Legado 上游规则、Room schema、缓存 owner、阅读器布局或分页行为。
- 回归源码：ChapterIdentityResolutionTest 覆盖精确 index+URL、URL-only 唯一匹配、过期 index 和异常重复 URL 防御、卷标题排除；Activity 契约测试锁定 index 传递。源码已补，未运行。
- 验证边界：静态调用链复核与回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：STABLE CHAPTER IDENTITY PROPAGATION + DEFENSIVE AMBIGUOUS-URL FAIL-CLOSED; REGRESSION SOURCES ADDED, NOT RUN.
### 第三类专属编号 455｜第六项 — 原生正文路径统一由 Legado BookHelp 持有缓存

- 日期：2026-12-22；承接记录 454；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：记录 453 接入 WebBook.getContentAwait 后，SourceChapterContentService 仍先读取并在成功后写入独立 ChapterContentCache。该 12 小时辅助缓存没有 BookHelp 的 save token/version fence，会在有效期内遮蔽 WebBook/BookHelp 的缓存版本与刷新结果，形成两个正文缓存 owner。
- 修复：当 BookContentProcessor 声明 supportsNativeSingleChapter 时，跳过辅助 ChapterContentCache 的 get/put；生产正文缓存、token、版本隔离与持久化继续完全由 pinned WebBook/BookHelp 管理。非 native/contract fallback 路径保留原辅助缓存行为。
- 回归源码：新增 native loader 与辅助缓存隔离契约，注入伪造的陈旧缓存，锁定 native loader 必须执行且辅助缓存 get/put 均不得调用。源码已补，未运行。
- 范围边界：只消除 native 单章路径的双缓存 owner，不改变 WebBook/BookHelp、批量 token、Room schema、图片锚点转换或 fallback cache 行为；PoC-3 nested AJAX/WebView 仍 fail-closed。
- 验证边界：静态源码复核与回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器。
- 状态：NATIVE SINGLE-CHAPTER CACHE OWNER UNIFIED + STALE AUXILIARY CACHE REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 454｜第六项 — 原生正文异常保留引擎错误分类

- 日期：2026-12-22；承接记录 453；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：生产 LegadoBookContentProcessor 的单章、批量与最终 ContentProcessor 边界均把所有非取消 Exception 映射为 PARSE；pinned WebBook/AnalyzeUrl 通过包装异常传出的 RhinoHostFailure、网络 IO、规则超时、正文空结果和不支持能力因此丢失原始语义。
- 修复：增加统一异常链解包器，先保留 CancellationException 控制流，再恢复 RhinoHostFailure 原始 EngineErrorCode；规则超时映射 RULE_TIMEOUT、ContentEmptyException 映射 NOT_FOUND、UnsupportedOperationException 映射 UNSUPPORTED_RULE、IOException 映射 NETWORK，其余未知异常仍为 PARSE。单章、批量和 ContentProcessor 三个生产边界共用同一映射函数。
- 回归源码：覆盖 AnalyzeUrlInitializationException 包裹的 RhinoHostFailure、网络异常、空正文、规则超时、不支持能力、普通解析错误和嵌套协程取消身份。源码已补，未运行。
- 范围边界：只修复第三类第六项宿主错误分类，不开放 nested AJAX/WebView 门禁，不修改第二类阅读器、不修改请求/缓存 owner、Room schema、workflow 或原始 APK/数据。
- 验证边界：静态源码复查与回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器。
- 状态：TYPED LEGADO CONTENT ERROR PROPAGATION + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 453｜第六项 — 单章正文接入 pinned Legado WebBook 原生执行链

- 日期：2026-12-22；承接记录 452；起始 main HEAD：c5c38d74fc39fc00b2daa1bc1cb7a11123582fd7；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因闭合：阅读器单章正文此前由 SourceChapterContentService 自行请求并运行受限 CSS parser，随后才把已提取文本交给 ContentProcessor；生产服务没有调用 pinned WebBook.getContentAwait(BookSource, Book, BookChapter)，因此普通源 AnalyzeUrl/webJs/sourceRegex、JS 源 JsSourceBook 分派及原生 BookHelp token/cache/save 生命周期没有进入阅读器正文路径。
- 实现：BookContentProcessor 增加可选原生单章 loader 契约；生产 LegadoBookContentProcessor 从 Room 解析真实 Book、完整 BookSource JSON，并按章节 index + URL 唯一解析 BookChapter，再调用 WebBook.getContentAwait(..., needSave=true)。pinned WebBook 继续拥有请求/规则/登录/JS 源分派与 BookHelp 持久化 token，不复制第二套请求或缓存 owner。
- 正文适配：将 WebBook 返回的已格式化 HTML/文本通过共享 HTML 清理器转换为章节纯文本与 UTF-16 图片锚点，再交给现有 Legado ContentProcessor 执行标题、替换规则与段落处理；缓存中的原生 HTML 与既有纯文本缓存均经过同一转换/图片锚点恢复路径。单章处理也改为按 index + URL 唯一匹配持久化章节，避免同 URL 多章节误绑。
- 回归源码：新增 SourceChapterContentService 原生单章路径回归（断言不再调用 CSS HTTP gateway、图片 URL/偏移保留）；新增生产组合契约回归，锁定 WebBook 委托、needSave=true、精确章节身份与 service 路由。
- 范围边界：第三类第六项仅关闭引擎宿主到 pinned Legado 单章正文执行链的断点；不改第二类阅读器分页/布局，不开放 PoC-3 未批准的 nested AJAX/WebView 宿主能力，不改批量正文入口或 Room schema，不触碰原始 APK/原始数据。
- 验证边界：仅完成源码/上游静态对照与回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器。
- 状态：NATIVE SINGLE-CHAPTER WEBBOOK PATH + HTML/IMAGE-ANCHOR ADAPTER + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 452｜第六项 — 阅读器正文服务尚未接入 pinned Legado 原生单章执行链

- 日期：2026-12-22；承接记录 451；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链证据：SourceChapterActivity.loadChapterAt()/loadInitial() 调用 ReadingEngine.chapterContent；SourceReadingEngine 将请求交给 SourceChapterContentService.load；该服务自行通过 SourceHttpGateway 拉取分页响应，再由 CssChapterContentParser.parseWithScripts 解析，最后才调用 LegadoBookContentProcessor.process。LegadoBookContentProcessor.process 只对已取得的 rawContent 调用 pinned ContentProcessor 做标题/正文替换，不负责原生请求与规则执行。
- 与上游差异：固定上游 WebBook.getContentAwait(BookSource, Book, BookChapter, ...) 自己执行 AnalyzeUrl、contentRule.webJs/sourceRegex、登录检查、普通源 BookContent.analyzeContent 与 JS 源 JsSourceBook.getContentAwait，并管理 BookHelp 正文缓存/token。当前服务没有调用该入口。当前 CssChapterContentParser.parseWithScripts 明确拒绝 webJs、sourceRegex、subContent、imageDecode、payAction、callBackJs、contentBatch 等字段；MainJsSourceGuard 又在单章正文服务入口拒绝 mainJs 纯 JS 书源。因此当前链路只是受限规则子集，不等同完整 Legado 单章正文执行。
- 影响：普通 CSS/JSON/脚本规则中已支持的子集仍可经当前引擎工作；依赖上述原生字段、WebView/图片解码/支付回调或 mainJs 的书源会返回 UNSUPPORTED_RULE/解析失败，不能宣称完整书源兼容或真正接通 Legado 原生正文引擎。
- 处理决策：本轮未做表面绕过，也未将 rawContent processor 直接替换成 WebBook 调用。要安全接入，必须先设计 Android 侧 source-aware native content loader/执行接口，让持久化 Book、BookSource、BookChapter、AnalyzeUrl transport、登录/Cookie/脚本 runtime、BookHelp cache token 与阅读器图片锚点/分页返回形成同一调用链；并保证批量正文与单章回退语义一致。仅在 parser 中删掉拒绝字段或放开 MainJsSourceGuard 会造成能力虚报，禁止这样处理。
- 下一步：第六项继续以“原生正文调用链接合”为阻塞主线，先完成 loader 接口与生命周期/缓存/图片锚点契约设计，再追到实际生产代码实现并补回归；不启动验证。
- 验证边界：仅完成 GitHub 当前 main 与固定上游源码静态调用链审查及文档登记；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：CONFIRMED NATIVE SINGLE-CHAPTER EXECUTION GAP; DOCUMENTED AS OPEN BLOCKER; NO PRODUCTION FIX CLAIMED; NOT RUN.

### 第三类专属编号 451｜第六项 — Legado SourceHelp/SourceConfig 仍持有旁路目录实例

- 日期：2026-12-22；承接记录 450；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：在统一在线导入与 Login UI 后，继续检索生产目录实例构造点，发现 pinned Legado 的 SourceHelp 与 SourceConfig 两个进程级 helper 仍各自 lazy 创建 FileBookSourceCatalog(appCtx)。它们最终访问同一 Room BookSource DAO，因此没有第二份持久化数据；但来源查找、删除/启停、评分清理等仍绕过 BadcatRuntimeBootstrap 持有的目录对象，单例目录契约尚未覆盖全部 Legado helper。
- 修复：SourceHelp 与 SourceConfig 均改为延迟获取 BadcatRuntimeBootstrap.factory(appCtx).sourceCatalog()；保留原有 runBlocking/IO、Room DAO、错误 fail-closed、删除后状态清理及 RSS DAO 行为，不改写入 owner 或数据格式。调用发生在宿主尚未初始化时，bootstrap.factory 会同步完成同一进程唯一宿主初始化；正常宿主路径则直接复用已安装实例。
- 回归源码：新增 BadcatReadingEngineFactoryNestedAjaxHostContractTest.legadoSourceHelpersBorrowTheApplicationHostCatalog，分别锁定两个 helper 从组合根取 catalog，且不再自行构造 FileBookSourceCatalog。
- 边界：仅统一 BookSource catalog 对象身份；不改 SourceHelp 的 RSS 独立 DAO、Cookie/JS 状态清理、规则执行、WebView/nested AJAX 能力或阅读器 UI。PoC-3 未批准能力继续 fail-closed。
- 验证边界：完成源码及文档静态审查；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：SOURCEHELP + SOURCECONFIG REUSE APPLICATION CATALOG + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 450｜第六项 — 在线书源导入必须复用应用宿主目录实例

- 日期：2026-12-22；承接记录 449；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：记录 449 已让在线导入 ViewModel 初始化并借用应用级引擎，但 OnLineImportActivity.importCatalog("bookSource") 仍自行创建新的 FileBookSourceCatalog(applicationContext) 执行 importJson。该 facade 最终写入同一 Room 数据库，因此没有第二份持久化数据；但它绕过组合根持有的 catalog 实例，令在线导入与目录/搜索共用宿主目录对象的契约不完整。
- 修复：书源在线导入改为 BadcatRuntimeBootstrap.factory(applicationContext).sourceCatalog().importJson(json)；保持导入确认交互、Room 写入 owner、错误映射和成功后跳转不变。替换规则导入仍使用独立的 FileReplaceRuleCatalog，不属于 BookSource catalog。
- 回归源码：扩展 BadcatReadingEngineFactoryNestedAjaxHostContractTest.onlineBookSourceImportReusesApplicationHostCatalog，锁定在线书源导入必须借用组合根 catalog，禁止重新构造 FileBookSourceCatalog。
- 范围边界：仅统一第三类书源导入的 catalog 实例；不改变第一类页面外观、第二类阅读器、不改变 Legado 规则语义、Room schema 或持久化 owner；PoC-3 nested AJAX/WebView 仍 fail-closed。
- 验证边界：只完成源码/回归契约与文档静态审查；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：ONLINE BOOKSOURCE IMPORT REUSES APPLICATION CATALOG + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 449｜第六项 — Login UI v2 Activity 仍绕过唯一宿主运行时

- 日期：2026-12-22；承接记录 448；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：记录 448 已把 SourceCatalogActivity 的登录状态检查接到组合根的 SourceScriptRuntime，但独立的 SourceLoginUiV2Activity 仍自行创建 RhinoSourceScriptRuntime、CookieJar、脚本 KV/cache/local-file bridges，并另建 FileBookSourceCatalog。登录表单 render/action 因此仍与搜索/详情/目录/正文的真实宿主隔离；登录 UI 的 source.putLoginHeader、Cookie、JS cache/local files 与后续书源请求并非同一生命周期/运行时。
- 修复：Activity 改为从 BadcatRuntimeBootstrap.factory(applicationContext) 获取唯一 factory，再调用 factory.loginUiService() 和 factory.sourceCatalog().all()；删除页面私自组装 Rhino runtime 与 Cookie/脚本存储桥接。登录 UI state/form/login JSON 仍按原有 app-private preferences 保存，LoginSession store 继续使用同一持久化偏好后端。
- 真实调用链：SourceCatalogActivity → SourceLoginUiV2Activity → BadcatRuntimeBootstrap → 单一 BadcatReadingEngineFactory → 当前已安装 SourceScriptRuntime → LegadoSourceLoginUiV2Service.render/dispatchAction/checkLogin；同一 source catalog 用于 source lookup，登录脚本写入的 login headers/Cookie 与后续 Search/Detail/TOC/Content 共享生产 host。
- 回归源码：扩展 BadcatReadingEngineFactoryNestedAjaxHostContractTest.loginUiV2ActivityBorrowsTheApplicationHostRuntimeAndCatalog，断言 Activity 使用组合根 factory/service/catalog，且不再构造 RhinoSourceScriptRuntime 或独立 FileBookSourceCatalog。源码已补，NOT RUN。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：LOGIN UI V2 ACTIVITY REUSES PRODUCTION HOST + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 448｜第六项 — Android 宿主必须复用唯一 Legado 引擎运行时

- 日期：2026-12-22；承接记录 447；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：`BadcatRuntimeBootstrap.ensure()` 虽在应用启动时创建引擎，但搜索、详情、目录、收藏、封面缓存、在线导入和加书架等生产入口又各自 `BadcatReadingEngineFactory(...).create()`。每次 create 都重新安装进程级 `AnalyzeUrlHttpRuntime`、替换 `BadcatReadingEngineRegistry` 与 Rhino task runtime；各页面和后台任务因此可能在同一进程中使用不同请求/脚本/Cookie 组合根。SourceCatalogActivity 还单独构造 Login UI Rhino runtime 与 BookSourceCatalog，未复用引擎当前的源上下文。
- 修复：`BadcatRuntimeBootstrap` 改为进程级同步初始化并持有唯一 factory/engine；`BadcatReadingEngineFactory.create()` 幂等缓存唯一 `SourceReadingEngine`。搜索、详情、目录、收藏、封面加载、净化、在线导入和外部加书架入口统一借用 bootstrap；目录页复用同一 FileBookSourceCatalog。Login UI v2/checkLogin 改用组合根实际安装的同一个 SourceScriptRuntime。Search 与 TOC 服务共用同一个 InitialTocResponseStore。引擎仍由应用进程持有，Activity 销毁不再隐式替换或退休共享运行时。
- 真实调用链：应用启动/冷启动任务 → BadcatRuntimeBootstrap → BadcatReadingEngineFactory → 单一 SourceReadingEngine → 共享 SourceHttpGateway/SourceScriptRuntime → Search/Detail/TOC/Content services；在线导入、封面与登录检查借用同一宿主运行时。引擎内部 search→detail→TOC→chapter 的既有 SourceReadingEngineTest 继续作为数据链回归。
- 回归源码：扩展 BadcatReadingEngineFactoryNestedAjaxHostContractTest，锁定工厂幂等、宿主单例、全部生产入口不再直接构造 factory、Login UI 共用脚本 runtime 及四阶段服务共享 gateway/runtime；新增 BadcatRuntimeHostAndroidTest，使用真实 Application Context 验证 factory、engine 与全局 Registry 的对象身份一致。源码已补，NOT RUN。
- 范围边界：只关闭 Android 宿主组合根与引擎生命周期断裂；不改第一类 UI 外观、不改第二类阅读器分页/排版、不改变 pinned Legado 规则语义。PoC-3 中仍受门禁约束的 nested WebView/相关能力继续 fail-closed，不因宿主单例化而开放。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。第 1–5 项此前回归源码的 NOT RUN 状态不变。
- 状态：PROCESS-SCOPED HOST COMPOSITION + IDEMPOTENT ENGINE + SHARED LOGIN SCRIPT RUNTIME + HOST REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 447｜第五项 — needSave=false 单章入口仍须校验章节归属

- 日期：2026-12-22；承接记录 446；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：记录 445 已在公开单章入口校验 Book/BookSource 归属，但 BookChapter.bookUrl 的归属检查此前依赖 BookHelp.contentSaveToken()；调用方传 needSave=false 时不会获取 token，因此可能把其他书籍的章节交给当前书源执行正文规则。
- 修复：WebBook.getContentAwait() 无条件先校验 book.bookUrl 非空且 bookChapter.bookUrl == book.bookUrl，再校验 Book/BookSource 归属；两个门禁均先于 token 获取、needSave 分支和 JS/普通规则分派。needSave=false 的不保存语义保持不变。
- 回归源码：LegadoBookContentProcessorContractTest 新增 publicSingleChapterEntryRejectsForeignChapterEvenWhenPersistenceIsDisabled，锁定章节归属门禁先于 token 获取、保存开关和规则执行。源码已补，NOT RUN。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：UNCONDITIONAL SINGLE-CHAPTER OWNERSHIP GATE + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 446｜第五项 — 正文缓存身份必须绑定目录章节序号

- 日期：2026-12-22；承接记录 445；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：`ChapterContentCache` 只接收 sourceId/bookUrl/chapterUrl，文件缓存也只按 URL 生成 SHA-256 键；Legado 正文 read-through 同样仅按 URL 查找 BookChapter。目录章节的稳定身份还包含书内 index，目录更新、同 URL 多章节或 Room 冲突替换后，URL-only 键可能把其他 index 的缓存正文交给当前章节。原有 URL 歧义检查只观察当前 DAO 行数，无法表达请求本身的 index。
- 修复：将 chapterIndex 贯穿 ChapterContentCache get/put、SourceChapterContentService 与 FileChapterContentCache；新文件键包含 sourceId/bookUrl/chapterIndex/chapterUrl；Legado 批量正文只接受 DAO 中 index 与 URL 同时精确匹配的非卷章节。移除全局 URL 歧义拒绝，使不同 index 的普通缓存互不覆盖。旧 URL-only 文件仅在 DAO 能唯一证明 index/URL/书籍/书源归属时迁移，迁移成功后删除旧键；新写入成功后同样清理旧键，保留 JSON 缓存格式、TTL、AtomicFile 和容量上限。
- 回归源码：SourceChapterContentServiceTest 锁定 cache get/put 透传 chapterIndex；LegadoBatchContentReaderCacheContractTest 锁定相同 URL 不同 index 生成不同文件键、批量正文精确 index 匹配和安全 legacy 迁移。源码已补，NOT RUN。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：CHAPTER-INDEX CACHE IDENTITY + EXACT LEGADO READ-THROUGH + SAFE LEGACY MIGRATION + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 445｜第五项 — 单章正文入口与最终保存边界校验书源归属

- 日期：2026-12-22；承接记录 444；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：批量正文入口 WebBook.getContentBatchAwait() 和 BatchContentContext.createWithTokens() 已要求 Book.origin == BookSource.bookSourceUrl，但公开单章 WebBook.getContentAwait() 在获取请求 token/执行书源规则前未做同等校验；带 BookSource 的 BookHelp.saveContent() 最终持久化重载也只校验章节所属 Book。错误书源组合可执行另一来源的正文规则，并尝试写入当前 Book 的缓存。
- 修复：单章 WebBook 入口在 token 获取和规则执行前拒绝空书源 ID 或 Book.origin 不匹配；BookHelp source-aware 保存重载在创建/使用 token、写正文及发布 SAVE_CONTENT 前再次执行同一身份校验。保留无 BookSource 的本地/内部缓存重载语义，不改变有效书源规则、缓存文件格式、token owner 或事件载荷。
- 回归源码：扩展 LegadoBookContentProcessorContractTest，分别锁定 WebBook 单章入口与 BookHelp 最终保存边界均先于 token 获取执行 source identity guard；扩展 BookHelpInstrumentedTest，断言错源保存返回 false、不产生缓存正文、不发布 SAVE_CONTENT。同步修正有效 source-aware 测试夹具的 Book.origin，使原有测试继续验证其目标分支。
- 验证边界：回归源码已补，未运行；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：SINGLE-CHAPTER SOURCE OWNERSHIP GATE + FINAL PERSISTENCE SOURCE GATE + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 444｜第五项 — 校正批量正文任务登记与 SAVE_CONTENT 消费边界

- 日期：2026-12-22；承接记录 443；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 清单审计：当前 main 的总完成清单、第三类索引、quick-start 与 CI 摘要均已记录 442/443，但第三类任务登记文件停留在 441；任务登记因此遗漏最新两项生产修复。CI 摘要还重复列出 438–440 状态，并保留“419 没有专门 DAO 失败测试”的过期描述，与记录 430 已添加的故障注入回归及当前测试源码冲突。
- 核对：已确认 BookHelpInstrumentedTest.committedBodyRemainsReadableWhenChapterMetadataUpdateThrows 已注入 chapterMetadataUpdater 异常，断言正文保存成功、token 仍有效且正文可读；不重复添加该测试。SAVE_CONTENT 在当前仓库只有测试注册者，没有生产订阅者；固定上游的 CacheActivity、ChapterListFragment、SearchContentActivity 消费者不在当前坏坏猫 UI 树中。阅读器批量正文通过 BookHelp 持久化和 FileChapterContentCache read-through 直接消费，不依赖 UI 事件刷新。
- 处理：将记录 442/443 补入第三类任务登记；清理 CI 摘要重复段落并把 record 420 历史状态标题校正为 Previous status；将记录 419 的测试状态改为“记录 430 已补专门故障注入回归，源码 NOT RUN”。明确当前无生产 SAVE_CONTENT 订阅者是缺少对应缓存状态 UI 的范围边界，不为第五项虚构无效观察者；未来如实现目录/缓存管理 UI，再由对应 UI 类接入。
- 验证边界：仅做 GitHub 源码/文档静态审计与文档同步；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：TASK REGISTER + CI SUMMARY RECONCILED; NO NEW PRODUCTION CODE; REGRESSION SOURCES NOT RUN.

### 第三类专属编号 443｜第五项 — 批量缺章身份校验必须先于熔断与预留保留

- 日期：2026-12-22；承接记录 442；起始 main HEAD：882ab5472444f849fd549dbd5df42e8f589afa00；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：阅读器预取先用原始 `missing.size >= candidates.size` 判断书源不支持批量，随后才校验返回缺章是否属于本次候选。重复、外书或伪造缺章条目可能放大原始数量，误触发会话熔断；全部条目身份无效时，`batchCompleted=true` 又会阻止 finally 回收所有候选预留，导致合法后续请求被永久跳过。
- 修复：删除未经校验的原始数量熔断；先按本批 index、URL、bookUrl 过滤并按 index 去重，再仅以有效缺章数量判断全量缺章熔断。有效缺章为空时不熔断，主动释放全部候选预留，允许后续批次重试。有效全量缺章仍维持当前会话熔断；部分缺章继续走记录 442 的单章兜底及失败释放逻辑。
- 回归源码：扩展 `SourceBookActivityBatchPrefetchContractTest`，断言原始 missing 数量不再决定熔断、有效缺章数量才决定熔断、空有效缺章释放候选预留。
- 验证边界：回归源码已补，未运行；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：VALIDATED-MISSING-IDENTITY BEFORE CIRCUIT BREAKER + INVALID-RESPONSE RESERVATION RELEASE + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 442｜第五项 — 部分批量缺章的单章兜底失败必须释放预留

- 日期：2026-12-22；承接记录 441；起始 main HEAD：9d065f1407f9852c6c82823910f0433f009cb2a8；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：阅读器批量预取成功后，`batchCompleted` 会阻止外层统一回收候选预留；但部分缺章随后走 `engine.chapterContent()` 单章兜底，原实现忽略其 `EngineResult`。兜底返回 Failure 时，缺章 index 仍留在 `batchPrefetchScheduledChapterIndexes`，同一阅读会话后续滚动预取会永久跳过这些章节，无法重试瞬时失败。
- 修复：先按请求章节 index、URL、bookUrl 校验批量返回的缺章并按 index 去重；逐章执行普通兜底，仅 `EngineResult.Success` 才保留预留。Failure、异常或协程取消时，在 finally 中释放尚未成功兜底的 index；完整批量缺章的会话级 circuit breaker 保持不变。
- 回归源码：扩展 `SourceBookActivityBatchPrefetchContractTest`，锁定缺章身份校验/去重、成功兜底保留预留及未成功兜底释放预留。回归源码已补，未运行。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PARTIAL-BATCH FALLBACK RESERVATION LIFECYCLE FIX + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 441｜第五项 — 无可用批量规则时停止重复预取探测

- 日期：2026-12-22；承接记录 440；起始 main HEAD：d96dd0ab2ec1fce3df12ba87c1efe7b3ee4c4bfc；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核：记录 440 将成功但全量缺章的响应视为当前书源没有可用批量结果，并保留本批次预留，避免同一批重复请求；但阅读器后续翻章会产生新的 index，仍会对每个新窗口再次调用同一无效批量入口，形成逐章重复探测。
- 修复：当批量调用成功但返回全部候选章节均未保存时，设置当前阅读会话级的 `batchPrefetchUnsupported`；后续不再调批量接口，仍保留正常单章前台加载。部分缺章和全部保存的成功结果不触发该禁用标记；批量请求失败仍按记录 440 释放预留，允许后续重试。
- 回归源码：扩展 `SourceBookActivityBatchPrefetchContractTest`，锁定全量缺章时设置会话禁用标记、后续预取入口受该标记阻止，以及 executor 拒绝路径存在预留回收。
- 验证边界：回归源码未运行；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：UNSUPPORTED-BATCH SESSION CIRCUIT BREAKER + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 440｜第五项 — 修复阅读器滚动批量预取的候选预留丢失

- 日期：2026-12-22；承接记录 439；起始 main HEAD：0e8f896618f09dcdbb262577819d3b73e4dcd7d3；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：阅读器每次成功加载章节后，会继续预取后续最多 8 章。原实现先把候选 index 写入 scheduled 集合，再判断候选是否达到 2 章；当上一批 8 章已经预留，向前翻一章时通常只剩一个新尾章，该尾章被提前标记后又因不足 2 章退出，下一次翻章便永久跳过它。批量调用失败或 executor 拒绝时，已预留 index 也不会释放，导致后续无法重试。
- 修复：在同一集合锁内先排除已预留章节，再选取最多 8 个新候选；不足 2 章时不登记任何 index，使尾章可与下一章组成后续批次。只有成功预留后才入队；批量返回失败/任务异常或 executor 拒绝时释放预留，成功批量结果（包括书源不支持批量时的全量缺章结果）保留完成标记，避免重复请求。
- 回归源码：扩展 `SourceBookActivityBatchPrefetchContractTest`，锁定先过滤已预留章节、最小批量阈值不污染集合、失败/拒绝释放预留及既有缺章兜底。源码已补，未运行。
- 边界：不改变每批最多 8 章、批量返回缺章语义、单章兜底身份校验、书源规则执行顺序、阅读器 UI 或缓存 owner。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：ROLLING BATCH PREFETCH RESERVATION FIX + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 439｜第五项 — Legado 批量正文接入阅读器缓存读取链

- 日期：2026-12-22；承接记录 438；起始 main HEAD：948b4de81a4b57c2b35c0c5211d157a469b0aad1；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 已确认断链：`WebBook/BookContent → BatchContentContext → BookHelp.saveContent` 将批量正文持久化到 Legado 书籍目录；坏坏猫阅读器通过 `SourceChapterContentService → ChapterContentCache → FileChapterContentCache` 读取另一套缓存。此前两者没有消费桥接。
- 修复：`BookHelp.contentLastModified(book, chapter)` 在当前缓存 fence 下读取正文文件的实际修改时间；`FileChapterContentCache.get` 同时检查 Legado 持久化 Book/BookChapter 身份，按 sourceId、bookUrl、chapterUrl 匹配并读取 BookHelp 正文。由于当前缓存接口只传 chapterUrl，而 Legado 目录允许多个章节共用 URL，重复 URL 时整个 URL 缓存读取 fail-closed（包括普通文件缓存），唯一匹配的非卷章节才允许接入批量正文（`singleOrNull`），避免把任一章节缓存误认成另一章。仅当 Legado 正文文件比阅读器文件缓存的提交时间更新时，才把它作为 rawContent 返回，让既有 `SourceChapterContentService.cachedResult()` 继续走原有 `BookContentProcessor`，保留当前规则处理与图片锚点重建路径。旧的 Legado 缓存不会覆盖较新的阅读器缓存；没有唯一 Legado 正文时保留原文件缓存与网络兜底。
- 阅读器生产调用：`SourceChapterActivity` 在目录就绪及成功翻章后异步预取后续最多 8 个非卷章节，调用 `engine.batchChapterContent`；只对部分成功后返回的缺章执行单章兜底。全量缺章视为无可用批量结果，不额外触发多章普通网络请求。已接通真实 reader → engine → Legado batch processor → BookHelp persistence → FileChapterContentCache read-through → ContentProcessor 展示链。
- 回归源码：新增 `LegadoBatchContentReaderCacheContractTest` 与 `SourceBookActivityBatchPrefetchContractTest`，覆盖缓存桥接、身份/歧义保护、时间比较、批量预取调用及部分缺章兜底。未运行。
- 边界：没有改变批量书源规则、token 生命周期、持久化写入所有权、阅读器 UI、单章请求行为、缓存格式或 TTL；未引入第二份 DAO/缓存目录。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH-TO-READER CACHE READ BRIDGE IMPLEMENTED; REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 438｜第五项 — 兜底章节与 Rhino 可变对象引用隔离

- 日期：2026-12-22；承接记录 437；起始 main HEAD：502a15c381e17f0a71d2d49c62ac364374688d8b；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：普通源 `BookContent.analyzeContentBatch()` 与 JS 源 `JsSourceBook.getContentBatchAwait()` 都在 `finally` 中关闭批次上下文，随后调用 `missingChapters()` 返回单章兜底列表。批次章节对象同时暴露给 Rhino/JS；关闭上下文只阻止迟到的缓存回调，不会冻结已暴露的 `BookChapter` 引用。原实现虽然先恢复 `bookUrl/index`，但仍把原对象引用交给调用方；迟到异步回调仍可能在返回后修改身份字段或标题，进而污染 `LegadoBookContentProcessor` 的缺章索引映射及后续单章重试参数。
- 修复：继续恢复 DAO-backed 原对象的稳定 `bookUrl/index`，但 `missingChapters()` 现在按身份快照生成浅拷贝，并在拷贝时强制写入稳定身份字段。返回给单章兜底的对象不再与 Rhino 可见的原对象共享引用；其他章节元数据按收集时的值保留。
- 回归源码：新增 `missing chapter fallback is detached from late Rhino mutations`，覆盖关闭上下文、原对象身份字段已被污染、收集兜底后迟到回调再次修改原对象的场景；断言兜底对象引用独立且 bookUrl/index/title 不受后续修改影响。回归源码已补，未运行。
- 边界：仅浅拷贝兜底章节，不深拷贝章节内部数据；不改变批量书源函数签名、token 版本/所有权、缓存 owner、普通单章处理规则或 pinned 上游语义。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：DETACHED FALLBACK CHAPTER SNAPSHOT + LATE-MUTATION REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 437｜第五项 — 固定书源可变章节对象的身份字段

- 日期：2026-12-22；承接记录 436；起始 main HEAD：58cf8f042b19e92546a5ad05683d5a329ba0c60b；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：第 435 项只将 Rhino 可见 List 与内部 List 分离，但 List 元素仍是同一批 BookChapter 对象；该 pinned 数据类的 bookUrl/index 均为 var。AnalyzeRule.evalJS 将章节对象直接暴露给书源 JS。脚本修改某章 index 为另一章 index 后，原 resolveChapter 依据实时字段查找，可能把回调重绑定到错误章节；修改 bookUrl/index 也会污染 missingChapters，生产 processor 随后按返回 index 计算兜底集合，可能漏掉章节。
- 修复：在 BatchContentContext 创建时用 IdentityHashMap 按对象引用记录不可变 (bookUrl,index) 快照，并建立按快照 index 的 canonical 映射。原批次对象若身份字段被改动，对象回调和 URL 回调均 fail-closed；外部副本仅在字段与稳定身份匹配时接受。saved 状态和 token 查找使用快照 index。missingChapters 返回兜底前恢复原始 bookUrl/index，仅恢复身份字段，不改 title/url/tag 等可变元数据。
- 回归源码：新增 mutable chapter identity fields cannot rebind batch membership，分别修改脚本可见对象的 index 和 bookUrl，断言不会解析到同批另一章或外书，且兜底列表恢复原始身份字段。源码已补，未运行。
- 边界：不深拷贝 BookChapter，不改变其非身份元数据可变语义、URL 唯一性规则、token 版本算法、缓存 owner、普通/JS 源函数签名或 pinned 上游分派。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：IMMUTABLE BATCH CHAPTER IDENTITY SNAPSHOT + RHINO MUTABLE-FIELD REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 436｜第五项 — 所有正文缓存入口校验章节所属书籍

- 日期：2026-12-22；承接记录 435；起始 main HEAD：2e30f4c794bce173e54d6a5aa172b00623dd49f5；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：BookHelp.contentSaveKey() 以传入 Book.bookUrl + BookChapter.index 生成缓存键，但 hasContent/getContent/saveContent/saveText/delContent/contentSaveToken 与 removeSameTitle/setRemoveSameTitle 均未一致校验 BookChapter.bookUrl。外书同 index 的章节对象可被绑定到当前 Book 的缓存键，进而误读、覆盖或删除当前书籍正文/去重标记；批量入口已有身份校验，但单章 WebBook/BookHelp 公共入口仍有缺口。
- 修复：新增统一 belongsToBook(book, chapter)；读操作对错配返回 null/false，写入与删除/去重操作 fail-closed，token 创建对错配抛出 IllegalArgumentException；两个 saveContent overload 在签发 token 前拒绝错配，避免产生无效租约。保留 BookChapter 的可变标题、URL 等模型语义，不改变缓存键格式与唯一 BookHelp 写入 owner。
- 回归源码：新增 Android 回归，以同 index/URL/title 的外书章节验证 token 创建、两种 saveContent、两种 getContent、hasContent、saveText、delContent 与去重标记均不能触碰当前书缓存；原书正文及 token 仍保持有效。源码已补，未运行。
- 边界：不改变目录批量分派、token version 算法、AtomicFile 提交、DAO 更新、EventBus、UI 或本地原始数据。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BOOK-CHAPTER CACHE IDENTITY GUARD + CROSS-BOOK COLLISION REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 435｜第五项 — 隔离 Rhino 暴露的章节集合与内部批次快照

- 日期：2026-12-22；承接记录 434；起始 main HEAD：4f057d4f8005fb7b101061a5735b60d875adefa8；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：AnalyzeRule.evalJS() 将 batchContext.chapters 直接绑定为 Rhino 脚本的 chapters。记录 434 虽复制了构造入参，但内部成员集合仍与该公开属性共用同一个 List；脚本通过 Java List 的 clear/remove 等方法可改变上下文成员，而 chaptersByUrl 与 request token Map 已在构造时建立，造成成员、URL 解析、missing fallback 与 token 身份集合分离。
- 修复：新增私有 batchChapters 作为内部成员快照；公开 chapters 改为独立浅拷贝，继续保留 Rhino 可见的 List 形态和同一批 BookChapter 对象引用。URL 索引、对象解析、成员判断、missingChapters 全部只读取内部快照；不深拷贝 BookChapter，不改变其标题/图片等可变元数据语义。
- 回归源码：新增 rhino exposed chapter list mutation cannot alter batch membership，模拟 AnalyzeRule 绑定值被脚本调用 clear()，断言内部 missingChapters 与 resolveChapter 仍保持原批次。源码已补，未运行。
- 边界：不改变 saveTokens、ContentSaveFence、BookHelp 唯一缓存 owner、书源批量函数签名、重复 URL/index 语义或 UI；JS 源函数收到的原始 chapters 参数不变。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：RHINO-VISIBLE LIST DETACHED FROM INTERNAL BATCH MEMBERSHIP + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 433｜第五项 — 关闭后的有效章节回调必须被拒绝

- 日期：2026-12-22；承接记录 432；起始 main HEAD：ef1107fa79ce574284be3e3e4c8561c221e9dc6d；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：记录 432 的关闭后回调测试使用了批次外章节；即使删除 `markSaved()` 的 `closed` guard，仍会被章节身份校验拒绝，无法独立证明关闭状态门禁。
- 补齐：新增独立回归，close 后对同一个有效批次章节调用 `markSaved()`，断言 `isSaved=false`、`savedCount=0`、`missingChapters` 仍包含该章节。
- 范围：仅测试源码；生产实现未改。回归源码已补，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：CLOSED-GUARD REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 422｜第五项 — SAVE_CONTENT 安全派发不得被单个监听器中断

- 日期：2026-12-22；承接记录 421；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 416 已防止监听器异常反转正文保存结果，但原 `EventBus.post()` 在第一个监听器抛异常时立即中止遍历；后续监听器（包括阅读界面刷新订阅者）收不到 SAVE_CONTENT。
- 修复：保留原 `post()` 的既有抛错语义，新增 `postSafely()` 对每个监听器独立派发并收集异常；BookHelp 的 SAVE_CONTENT 改用安全派发，逐个记录失败且不阻断后续订阅者。
- 回归源码：新增 EventBusTest，注册一个抛异常监听器和一个成功监听器，断言失败被收集且后者仍收到事件。源码已补齐，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：OBSERVER-ISOLATED SAVE_CONTENT FAN-OUT + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 421｜第五项 — 批量上下文引用对跨线程 Java 回调安全发布

- 日期：2026-12-22；承接记录 420；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`BatchContentContext` 本身对可变状态使用锁，但两个实际 owner（`AnalyzeRule.batchContext`、`JsSourceEngine.batchContext`）的引用字段不是 volatile。JS 书源/规则允许异步或并发 Java 回调；仅锁住 context 内部状态不能保证其他线程及时看见 owner 发布的 context，也不能保证关闭时 null/closed 引用的可见性。
- 修复：两个 owner 的 batchContext 引用均改为 `@Volatile`；上下文内部状态仍由原有锁保护，不改变执行 owner 或生命周期。
- 回归源码：新增反射契约测试，锁定两个 owner 的 JVM 字段均具备 volatile 修饰。源码已补齐，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：CROSS-THREAD BATCH CONTEXT REFERENCE VISIBILITY FIXED + CONTRACT SOURCE ADDED; NOT RUN.

### 第三类专属编号 420｜第五项 — 缓存令牌释放必须绑定原始租约身份

- 日期：2026-12-22；承接记录 419；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码审计发现：`ContentSaveFence` 只按 key 维护活动请求计数；`release(token)` 仅检查 token 自身的 AtomicBoolean，未验证 token 是否由该 fence 实际签发。若调用链误重建出相同 key/version 的 token，它可能错误扣减另一个并发请求的 lease，并让未持久化状态提前回收；token-aware 的 `isCurrent/writeIfCurrent` 也只校验版本，未校验租约归属。
- 修复：由 fence 在同一同步临界区签发并登记完整 `ContentSaveToken`；按对象身份保存活动 lease。释放、当前性判断和 token 写入都必须匹配原始 token 实例。伪造/重建 token 既不能写入，也不能释放其他请求的租约；同 key 并发请求仍各自独立释放。
- 回归源码：更新 `ContentSaveFenceInstrumentedTest` 使用 fence 签发的 token；新增重建 token 不得写入/释放真实请求 lease 的回归，并保留并发 lease、失效、幂等释放与持久化映射测试。测试源码已添加，未运行。
- 阶段边界：这是第三类第 5 项的本地 token 生命周期归属修复；不改变 pinned 正文规则、批量分发、缓存文件格式或 BookHelp 唯一缓存 owner。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：IDENTITY-BOUND TOKEN ISSUANCE/RELEASE/WRITE GATES + FORGED-TOKEN REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 419｜第五项 — 正文文件提交不再被章节元数据更新异常反转

- 日期：2026-12-22；承接记录 418；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`BookHelp.saveContent()` 在同一个 cache-fence 写入闭包中先完成 AtomicFile 正文写入，再执行 Room `updateContentMetadata()`。若后者抛异常，`writeIfCurrent` 不会提交 filename 状态，外层把整次保存返回 false；磁盘正文可能已经落盘，批量流程却把章节认定为未保存并再次兜底。
- 修复：正文文件写入仍是 cache-fence 的提交条件；章节元数据更新改为独立的 best-effort 操作，异常单独记录，不反转已提交的正文保存结果。正文写入本身失败仍按原路径返回失败。
- 回归边界：现有 BookHelp 保存/缓存 instrumented regressions继续覆盖 token、写入与事件；本次元数据异常分支没有可注入 DAO 故障的专用测试，未将其记为已测试。源码静态检查已完成，Gradle/JUnit 未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BODY FILE COMMIT DECOUPLED FROM ANCILLARY ROOM METADATA FAILURE; NO DEDICATED DAO-FAILURE TEST; NOT RUN.

### 第三类专属编号 418｜第五项 — WebBook 批量入口对空章节统一无操作返回

- 日期：2026-12-22；承接记录 417；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 调用链复核：生产 `LegadoBookContentProcessor.processBatch()` 已在入口短路空章节；但公开的 pinned `WebBook.getContentBatchAwait()` 仍先按源类型分派。JS 实现自行短路，普通源却先调用 `getContentRule()` 并检查批量规则，导致同一空输入在普通源/JS 源表现不同，空请求可能被误报为缺少批量规则。
- 修复：WebBook 统一在源类型分派前对空章节返回 `emptyList()`，保证空批次是无网络、无令牌、无规则求值的 no-op。
- 回归源码：扩展 `LegadoBookContentProcessorContractTest`，锁定空章节 guard 存在且先于 JS/普通源分派。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：EMPTY BATCH NO-OP NORMALIZED AT PINNED DISPATCH BOUNDARY + CONTRACT SOURCE ADDED; NOT RUN.

### 第三类专属编号 417｜第五项 — 空正文不得创建缓存映射或发布保存事件

- 日期：2026-12-22；承接记录 416；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对照 pinned `BookHelp.saveContent()` 发现上游在正文为空时立即返回；当前 bool 化实现虽跳过了文件写入，却仍让 `writeIfCurrent` 提交 filename 状态并返回 true，source-aware 重载还会发布 SAVE_CONTENT。批量上下文会过滤空白正文，但单章/其他调用路径仍可能因此形成“保存成功但没有正文文件”的假映射。
- 修复：两个 saveContent 重载均在 token 获取前拒绝空字符串；不登记请求 token、不写缓存、不发布事件，保持上游空正文语义。
- 回归源码：新增空正文保存回归，断言返回 false、缓存文件/读取均为空且 SAVE_CONTENT 事件未发布。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：EMPTY BODY SAVE REJECTED BEFORE TOKEN ACQUISITION + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 416｜第五项 — SAVE_CONTENT 监听器异常不得反转已提交的正文保存结果

- 日期：2026-12-22；承接记录 415；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：当前 `EventBus.post()` 通过 CopyOnWriteArrayList 同步调用监听器且不隔离异常；source-aware `BookHelp.saveContent()` 在正文 AtomicFile 写入和缓存 fence 状态提交成功后发布 SAVE_CONTENT。若任一监听器抛出 RuntimeException，外层 catch 会把已持久化正文误报为 false，批量上下文因此不标记 savedIndexes，随后把已保存章节再次交给单章兜底。
- 修复：SAVE_CONTENT 事件发布单独捕获并记录监听器异常；返回值继续反映正文持久化是否成功，不再把观察者失败伪装成缓存写入失败。没有改变事件载荷、发布时机或缓存唯一 owner。
- 回归源码：新增批量上下文场景，故意注册抛异常的 SAVE_CONTENT 监听器，断言 saveContent 仍成功、章节被标记已保存且缓存正文可读取。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PERSISTED SAVE RESULT DECOUPLED FROM OBSERVER FAILURE + BATCH REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 415｜第五项 — JS 批量运行配置源身份二次校验

- 日期：2026-12-22；承接记录 414；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：生产批量处理器先验证持久化 BookSource JSON 的 source id，再对 JS 源执行 JsSourceConfig.extract(mainJs) 重建批量运行配置；该提取器返回的是另一份 BookSource 对象。若 mainJs 内 config.bookSourceUrl 与已持久化 source id 不一致，处理器此前仍会把这份身份不同的配置交给 WebBook/JS runtime，造成跨源请求上下文与限流身份偏移。
- 修复：在 JS 配置提取后、批量能力判断和 WebBook 分发前，再校验 executionSource.getKey() 与当前 source.id 一致；不一致时以 INVALID_SOURCE fail-closed，不启动批量规则。
- 回归源码：扩展 LegadoBookContentProcessorContractTest，锁定 JS 运行配置重建后必须进行 source identity 二次校验。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：REBUILT JS CONFIG SOURCE IDENTITY REVALIDATION + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 414｜第五项 — 释放后的缓存令牌失权与旧版本读取隔离

- 日期：2026-12-22；承接记录 413；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：412 虽然释放活动请求计数，但已释放的 ContentSaveToken 仍可通过原版本号调用 BookHelp.saveContent；此外 token 读取路径只检查 key/folder，没有在缓存读取临界区验证 token 版本，旧请求可能读到缓存清理/失效后由新请求写入的正文。
- 修复：ContentSaveFence 增加 token-aware write gate 与 isCurrent 检查；released token 无法再写入或被认定为当前请求。BookHelp 的 token 读取在同一 exclusive 临界区验证租约状态与版本，再读取对应缓存，避免失效后旧 token 读到新版本正文。普通无 token 缓存读取保持原语义。
- 回归源码：新增已释放 token 不可读/不可写，以及旧 token 不可读取新租约写入内容的 Android 集成回归。测试源码已补齐，尚未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：RELEASED TOKEN AUTHORITY REVOKED + STALE TOKEN READ ISOLATION + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 413｜第五项 — 批次请求令牌创建去重与异常回滚

- 日期：2026-12-22；承接记录 412；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：普通源与 JS 源批量入口均通过章节 index 映射创建令牌。若批次章节含重复 index，后创建的 token 会覆盖先创建的 token，但两个都已登记为活动请求，覆盖的 token 永远不会进入 BatchContentContext.close()；若映射构建或上下文初始化中途抛异常，已创建 token 也会因 finally 尚未建立而泄漏。
- 修复：BatchContentContext.withRequestTokens() 按上下文既有章节身份规则（BookChapter.index）每个 index 只创建一个令牌；工厂将令牌获取与上下文构造放入同一异常回滚范围，任一步失败均释放此前创建的所有令牌。普通源与 JS 源统一改走该工厂，保持唯一缓存写入 owner 与原有批量规则语义。
- 回归源码：新增重复 index 只创建/释放一个令牌、令牌获取中途失败释放已创建令牌的单元测试；新增同一 ContentSaveKey 两个并发请求分别释放、首个释放不得回收另一个活动请求状态的门禁测试。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH TOKEN ACQUISITION DEDUP + EXCEPTION ROLLBACK + SHARED-KEY LEASE REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 412｜第五项 — 请求令牌租约释放与未持久化状态回收

- 日期：2026-12-22；承接记录 411；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：411 将每个章节的请求开始 token 登记进进程级 `ContentSaveFence.states`，但请求结束后没有释放登记；单章缓存命中/空规则/卷标题提前返回、批量初始化或限流/脚本异常都会留下未持久化状态。JS 批量入口的日志也位于 finally 保护范围之外。
- 修复：`ContentSaveToken` 增加原子幂等释放标记，`ContentSaveFence` 以 key 计数活动请求；单章 `WebBook.getContentAwait` 在完整 try/finally 释放，普通与 JS 批次由 `BatchContentContext.close` 释放。普通/JS 批次将日志、规则初始化和限流等待纳入 close 保护。自动创建 token 的 `BookHelp.saveContent` 重载也在 finally 释放；显式传入的 token 仍由调用方所有。
- 回收规则：无活动请求且无持久化文件名的状态立即移除；成功写入的文件名映射保留以兼容章节改名/缓存读取；清空缓存时清除失效文件名，删除单章时不保留已删除文件名。目录迁移继续保留有效映射。
- 回归源码：新增幂等释放、未写入状态回收、成功持久化映射保留测试；更新 BookHelp 集成测试的 token 所有权清理。测试源码已补齐，尚未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：REQUEST TOKEN LEASE RELEASE + UNPERSISTED STATE PRUNING + SINGLE/ORDINARY-BATCH/JS-BATCH FINALLY CLEANUP; REGRESSION SOURCES ADDED, NOT RUN.

### 第三类专属编号 411｜第五项 — 请求开始缓存令牌登记与失效/目录变更原子化

- 日期：2026-12-22；承接记录 410；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：记录 1432 的 first-write 状态物化只覆盖已经成功写入的章节；批次/单章请求开始时取得的 token 仅读取默认 state，没有登记 key。若请求取得 token 后、首次写入前执行删章或清缓存，失效表看不到该 key，旧回调仍可能写入。另有清缓存/迁移时先失效、再在锁外删除/移动目录的窗口；只读缓存查询也不应登记请求 key。带 `BookSource` 的保存重载还忽略了 source 并漏发 pinned `SAVE_CONTENT` 事件。
- 修复：新增 `ContentSaveFence.register()`，`contentSaveToken()` 在请求开始登记 key；只读 `readContent()` 通过非登记的 state 快照取版本。全局/单书 `clearCache` 与 `updateCacheFolder` 将失效和文件系统删除/移动包在同一 `exclusive` 临界区，阻止新 token 在中间窗口注册。source-aware `saveContent(bookSource,...)` 仅在写入被 fence 接受后发布 `EventBus.SAVE_CONTENT`，并保留上游异常记录/失败返回语义。
- 回归源码：扩展 `ContentSaveFenceInstrumentedTest` 覆盖首次写入前的单书/全局失效与 exclusive 并发登记；扩展 `BookHelpInstrumentedTest` 覆盖首次写入前清缓存拒写、只读 miss 不注册、成功保存才发布事件，以及旧 token 不重复发布。测试源码已补齐，尚未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：REQUEST-START TOKEN REGISTRATION + ATOMIC CACHE INVALIDATION/MOVE + PINNED SAVE_CONTENT EVENT; REGRESSION SOURCES ADDED, NOT RUN.

### 第三类专属编号 410｜第五项 — 接通批量正文执行入口与缓存 token 持久化

- 日期：2026-12-22；承接第三类第四项记录 409；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `WebBook.getContentBatchAwait()`、普通源 `BookContent.analyzeContentBatch()`、JS 源 `JsSourceBook.getContentBatchAwait()` 与 `BatchContentContext` 已有实现，但当前引擎没有批量正文调用入口，生产 `LegadoBookContentProcessor` 也没有把持久化 Book/BookChapter 接入该调用链；批量规则和 token 持久化因此无法从统一引擎服务被调用。
- 修复：增加向后兼容的 `ReadingEngine.batchChapterContent()`，经 `SourceReadingEngine → SourceChapterContentService → BookContentProcessor.processBatch()` 到达生产处理器；处理器核对真实 Room Book/BookChapter 与原始 BookSource JSON，按 pinned `supportContentBatch()/contentBatchSize()` 分批调用 `WebBook.getContentBatchAwait()`，并仅返回未回存章节供普通单章流程兜底。JS 源先通过 pinned `JsSourceConfig` 解析 `config.maxBatchSize`，避免从原始导出 JSON 漏判 JS 批量配置。
- 持久化与生命周期：继续使用 pinned `BatchContentContext` 在批次开始时快照每章 `ContentSaveToken`，由既有 `BookHelp` 唯一写入正文缓存；删除/替换后的旧批次回调不能覆盖新内容。普通源与 JS 源的批次取消检查、限流预约均移入 `try/finally`，确保限流等待期间取消也会关闭批次上下文。
- 回归源码：新增 `SourceReadingEngineBatchContentTest`；扩展 `BatchContentContextTest`、`BookHelpInstrumentedTest` 与 `LegadoBookContentProcessorContractTest`。源码已补齐，尚未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH ENGINE ENTRY + PINNED WEBBOOK DISPATCH + REQUEST-START CACHE TOKEN/PERSISTENCE + CANCELLATION-SAFE CONTEXT CLEANUP; REGRESSION SOURCES ADDED, NOT RUN.

### 第三类专属编号 409｜第四项 — 恢复指定章节时清除并发排队的默认首章请求

- 日期：2026-12-22；承接记录 408；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：恢复目标章节的详情页目录加载期间，用户仍可点击“开始阅读”并设置 `pendingStartReading`；目录完成后指定章节优先打开，但若不清理该标志，后续目录重绘可能再触发一次默认首章打开。
- 修复：消费恢复目标 URL 时同步清除 `pendingStartReading`，确保指定历史/书签章节与排队的默认首章请求互斥。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定恢复目标分支清除默认首章排队状态。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：RECOVERY TARGET/QUEUED START MUTUAL EXCLUSION + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 408｜第四项 — 将目录恢复提示放回 Android 主线程

- 日期：2026-12-22；承接记录 407；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：记录 406 的目录缺失恢复分支在 worker/coroutine 线程直接写入 Activity 状态栏，再通过 Handler 启动详情页；这是 Android View 线程违规。
- 修复：恢复提示与跳转统一放入主线程 Handler 回调，并保留 Activity generation/生命周期检查；DAO 与网络任务仍在后台执行。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定恢复分支先进入 mainHandler，再更新状态栏。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：ANDROID MAIN-THREAD RECOVERY UI PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 407｜第四项 — 保留章节恢复目标直到目录快照提交并消费

- 日期：2026-12-22；承接记录 406；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：记录 406 新增的恢复目标 URL 在详情页 onCreate 时就从 Intent 移除；若目录加载期间发生 Activity 重建或进程恢复，尚未消费的目标章节会丢失，恢复后只能打开默认首章。
- 修复：目标 URL 保留在 Intent 与 Activity 状态中，直到 `showChapters()` 收到已持久化目录并尝试打开目标章节时才移除；目录失败/Activity 重建前不会提前丢弃恢复目标。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定 Intent extra 的移除发生在目录结果消费之后。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：RECOVERY TARGET LIFETIME FIX + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 406｜第四项 — 章节记录缺失时重新走详情与目录持久化流程

- 日期：2026-12-22；承接记录 405；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：书架删除、历史/书签仍保留时，或旧目录记录不完整时，阅读器会尝试从实时 TOC 临时构造 BookChapter 并直接调用正文处理器；生产 BookContentProcessor 依赖 Room 中真实 Book 与 BookChapter，临时对象无法满足持久化上下文，导致历史/书签入口失效。
- 修复：阅读器先确认同源 Book 与目标非卷 BookChapter 都存在；任一缺失时转回 SourceBookActivity，复用详情→完整目录→原子持久化链。通过新的目标章节 Intent extra，在目录成功提交后自动打开原目标章节；若该章节已从新目录移除，则回退到首个真实章节并提示。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定缺失记录时必须先回到详情/目录持久化流程，禁止在记录缺失时直接请求正文；并锁定恢复后自动打开目标章节。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：MISSING CHAPTER CATALOG REHYDRATION VIA DETAIL-TOC PERSISTENCE + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 405｜第四项 — 修正目录回退结果解包与失败原因传递

- 日期：2026-12-22；承接记录 404；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：记录 400 将阅读器目录任务结果扩展为“有效目录结果 + 刷新失败原因”二元组后，正文目标章节缺失分支仍按旧的单一 EngineResult 读取；这会丢失网络刷新失败的真实原因，并使回退结果类型处理不一致。
- 修复：目标章节缺失分支与正常导航合并分支统一解包目录结果及刷新失败原因；优先显示目录解析错误，其次显示刷新错误，最后才使用章节未找到提示。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定二元组解包并禁止旧单结果读取。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：TOC FALLBACK RESULT/ERROR PROPAGATION PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 404｜第四项 — 将目录卷标题排除在正文阅读与前后章导航之外

- 日期：2026-12-22；承接记录 403；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：TOC 按 Legado 模型保留 `isVolume` 卷标题，但详情页把所有目录行都做成可点击章节、开始阅读也直接取首项；正文服务又明确拒绝卷标题作为真实章节，导致卷标题可能成为首章/导航目标并触发正文加载失败。
- 修复：目录仍保留卷标题作为不可点击分组行；开始阅读与继续阅读只选择非卷章节；阅读器加载持久化/刷新目录时过滤卷标题，前后章与朗读章节列表只接收真实章节；`openChapter` 对卷标题 fail-closed。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定卷标题保留展示但不进入点击、首章选择和阅读器导航。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：VOLUME-HEADING READER-NAVIGATION GUARD + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 403｜第四项 — 避免恢复已从新目录移除的上次阅读章节

- 日期：2026-12-22；承接记录 402；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：书源刷新目录后可能删除旧章节；详情页仍会无条件展示“继续上次阅读”，开始阅读入口也只判断进度 URL 是否非空。旧 URL 已不在新 BookChapter 快照中时，阅读器无法从当前目录恢复真实章节，正文处理还可能因章节记录已删除而失败。
- 修复：仅当保存的章节 URL 仍存在于当前完整目录时展示/恢复继续阅读；若进度指向已移除章节，清理该书的失效章节进度并从当前目录首章打开，同时提示用户。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定继续阅读按钮和进度恢复都必须匹配当前目录，失效进度被清理。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：STALE SAVED-CHAPTER PROGRESS GUARD + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 402｜第四项 — 修复目录加载期间“开始阅读”排队入口被禁用

- 日期：2026-12-22；承接记录 401；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`beginReadingOrQueue()` 已实现目录未完成时记录 `pendingStartReading`、目录持久化展示后自动打开首章，但 `loadBook()` 同时将开始阅读按钮设为 disabled，用户无法触发排队分支。
- 修复：目录加载期间保持按钮可点击；点击时继续由既有队列等待完整目录和 Book/BookChapter 持久化完成，再打开首章。失败/重试状态仍由原有结果分支管理。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定加载期间按钮保持 enabled 且目录成功后消费 pendingStartReading。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：QUEUED START-READING ENTRY RESTORED + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 401｜第四项 — 已持久化章节不再等待目录刷新后才加载正文

- 日期：2026-12-22；承接记录 400；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceChapterActivity.loadInitial()` 虽已从 Room 读取真实 BookChapter，但随后无条件等待并发目录刷新任务，再调用 `chapterContent()`；这使“先显示已保存章节正文、目录导航稍后补齐”的设计无法成立，慢书源/离线时会让可用缓存正文一起等待目录请求。
- 修复：仅当本地没有目标 BookChapter 时才等待 TOC 结果来解析章节；已有持久化章节时立即加载正文，目录刷新仍并发进行，并在正文首次渲染后补齐导航列表。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定 persisted-chapter 分支先于 TOC await，并保留正文加载路径。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PERSISTED CHAPTER EARLY-CONTENT LOAD PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 400｜第四项 — 阅读器目录刷新失败时回退到已持久化目录

- 日期：2026-12-22；承接记录 399；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceChapterActivity.loadInitial()` 原先只从 Room 读取当前章节，随后必须重新请求书源目录才能构建前后章导航；当当前正文可从已保存章节加载、但目录刷新遇到网络失败时，导航列表退化为单章，上一章/下一章功能不可用。
- 修复：读取同源 Book 下完整持久化 BookChapter 快照，按 index 恢复顺序；目录刷新失败且本地快照非空时，以快照恢复导航，并在阅读状态提示已回退本地目录。刷新成功仍优先使用新目录；没有有效快照时保持原失败语义。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定 Room 全目录读取、刷新失败回退及状态提示。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PERSISTED TOC NAVIGATION FALLBACK PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 399｜第四项 — 倒序目录偏好保留增量加载契约

- 日期：2026-12-22；承接记录 398；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：记录 398 的三参数 `chapters()` 实现直接组合 detailService 与 tocService，绕开 `chaptersIncrementalWithFallback` 的既有生产入口；调用该重载时会丢失增量目录回调，且产生第二条详情到目录实现路径。
- 修复：将倒序偏好版本的 `chaptersIncrementalWithFallback` 加入接口兼容重载；SourceReadingEngine 的 `chapters(reverseBookToc)` 委托该增量入口，并由统一实现执行详情加载、目录加载、排序和 `onChapters` 回调。旧签名继续保留。
- 回归源码：新增两页/两章夹具，断言倒序结果、增量回调和 detail→TOC 请求顺序。
- 验证边界：源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 状态：REVERSE-TOC PREFERENCE REUSES INCREMENTAL DETAIL-TOC PATH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 398｜第四项 — 阅读器目录入口沿用 Book.reverseToc

- 日期：2026-12-22；承接记录 397；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：记录 397 已把详情页目录入口接入已持久化 Book 的 `ReadConfig.reverseToc`，但 `SourceChapterActivity.loadInitial()` 仍调用两参数 `engine.chapters(sourceId, bookUrl)`，默认目录方向可能与详情页/用户偏好不一致，影响阅读器目录导航及前后章顺序。
- 修复：ReadingEngine 增加三参数兼容重载，旧两参数 API 保留；SourceReadingEngine 将旧入口委托为默认正序，将新入口的偏好传入同一个 SourceTocService；SourceChapterActivity 在读取同源持久化 Book 后快照 `getReverseToc()`，并把值传给目录加载，复用该 Book 快照读取章节记录，避免重复 DAO 查询。
- 回归源码：新增 SourceReadingEngine 集成测试，使用两章 TOC 断言 reverseBookToc=true 后顺序反转；新增 Android Activity 契约测试，锁定同源 Book 偏好先读取、后传给 engine。
- 分类：主归属第三类第 4 项（引擎目录排序契约）；第二类仅消费该契约，不新增阅读器分页/排版行为。
- 验证边界：源码及回归已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：READER TOC ENTRY WIRED TO ENGINE BOOK PREFERENCE + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 397｜第四项 — 对齐 Legado 双重目录排序与 Book.reverseToc

- 日期：2026-12-22；承接记录 396；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游契约：固定版 `BookChapterList.normalizeChapterOrder(chapters, reverseSourceOrder, reverseBookToc)` 先按 `chapterList` 的 `-` 前缀决定是否反转书源原始顺序，再按 `Book.readConfig.reverseToc` 决定最终目录方向；两者是独立开关，默认 `reverseToc=false`。
- 缺口：引擎目录服务只保留书源前缀标志，未把已持久化 Book 的 `ReadConfig.reverseToc` 传入；当用户启用倒序目录时，搜索→详情→目录链仍返回错误顺序，且可能提前发布尚未按最终偏好排序的分页片段。
- 修复：ReadingEngine 增加向后兼容的 `reverseBookToc=false` 参数；SourceBookActivity 在目录请求前读取同书源已持久化 Book 配置并传递；SourceReadingEngine 转发给 SourceTocService。服务按固定上游两步排序、URL 去重后重编号；任一排序开关要求反转时不发布错误顺序的中间目录，最终排序完成后统一回调。
- 回归源码：服务测试覆盖书源前缀有/无与 `reverseBookToc` 开/关的四种组合；Activity 契约测试锁定读取既有 Book 配置并在目录请求前传入。
- 验证边界：新增/更新生产源码和回归源码；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PRODUCTION ORDERING PARITY PATCH + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 396｜第四项 — 目录分页并发数接入 Legado 全局配置

- 日期：2026-12-22；承接记录 395；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游调用链：固定版 `BookChapterList.analyzeChapterList()` 的多链接目录分支通过 `mapAsync(AppConfig.threadCount)` 调度；`FlowExtensions.mapAsync` 有界并发且按输入发射顺序收集结果。
- 缺口：`SourceTocService` 已有有界 semaphore 和稳定顺序合并，但 Android 生产组合根没有传入 `AppConfig.threadCount`，导致目录服务使用默认 4，与固定上游配置及正文服务不一致。
- 修复：`BadcatReadingEngineFactory` 显式注入 `AppConfig.threadCount.coerceAtLeast(1)`；保留服务构造器默认值以兼容平台中立调用方。新增生产组合根契约回归，锁定目录并发配置来源。
- 验证边界：只增加生产源码与回归源码；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PRODUCTION CONCURRENCY CONFIGURATION WIRED + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 395｜第四项 — 多链接目录分支按上游并发调度

- 日期：2026-12-22；承接记录 394；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游调用链：固定版 `BookChapterList` 对多个 nextTocUrl 使用 `mapAsync(AppConfig.threadCount)` 并发请求；每个分支解析时传入 `getNextUrl=false`，并按原 URL 列表顺序合并章节。
- 修复：`SourceTocService` 以有界 semaphore 并发抓取多链接目录分支，保留输入顺序合并；请求 URL 预先登记防止分支互相重定向成环，所有分支响应完成后统一检查最终重定向身份；单链接仍按顺序递归分页。
- 回归源码：更新服务测试，断言所有分支均被请求、分支页 nextTocUrl 不递归；源码未运行。
- 状态：BOUNDED CONCURRENT TOC BRANCH FETCH + ORDERED MERGE + REGRESSION SOURCE ADDED; NOT RUN.

第三类当前状态补充：记录 394 已闭合 nextTocUrl 多链接目录分页的 URL 列表提取及分支页不递归语义；当前活动范围仍为第三类第 4 项。回归源码已添加，未运行验证。

### 第三类专属编号 393｜第四项 — 多链接正文分页的网络失败缓存回退一致性

- 日期：2026-12-22；承接记录 392；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：单链接正文分页在任一后续 HTTP 请求失败时会回退到已有章节缓存；记录 392 新增的多链接并发分支对 HTTP 非 2xx/NETWORK 失败却直接返回错误，导致相同章节在单链接与多链接分页模式下缓存降级行为不一致。
- 修复：多链接分支收集并发结果后，对 NETWORK 失败复用同一 `cachedResult()` 回退路径；规则解析、URL 循环等非网络失败仍保持 fail-fast，不以旧缓存掩盖规则错误。
- 回归源码：新增过期缓存、首页面成功、并发分支中一个返回 HTTP 503 的回退测试，并增加重定向循环不回退的 fail-fast 回归。未运行测试/编译。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow，未访问服务器，未触碰原始 APK/原始数据。验证记录未写入总清单。
- 状态：PRODUCTION CACHE-FALLBACK PARITY PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 392｜第四项 — 保留 nextContentUrl 多链接正文页

- 日期：2026-12-22；承接记录 391；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游差异：固定版 `BookContent.analyzeContent()` 对 `nextContentUrl` 使用 `AnalyzeRule.getStringList(..., isUrl = true)`。返回一个 URL 时顺序翻页；返回多个 URL 时并发请求每个页面，并在这些分支页禁用再次提取下一页链接。当前解析器只保留单个标量 URL，导致多链接正文规则丢页。
- 修复：`ChapterContent` 增加向后兼容的 `nextPageUrls`；同步与脚本解析路径保留完整 URL 列表，并让旧 `nextPageUrl` 继续指向首个链接。正文服务对单链接保持原有递归分页；多链接按原列表顺序并发抓取、逐页解析且不递归跟随分支页链接。统一应用 20 页上限、请求/重定向 URL 循环检查，并按最终合并顺序累计正文与图片 UTF-16 偏移。
- 回归源码：新增解析器多链接列表测试及服务端到端多页抓取/顺序合并测试。测试源码已添加，未执行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow，未访问服务器，未触碰原始 APK 或原始数据。不得将源码回归标记为已验证。
- 状态：PRODUCTION MULTI-URL CONTENT PAGINATION PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 391｜第四项 — 对齐 BookInfo 可选元数据字段异常容错

- 日期：2026-12-21；承接记录 390；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 `main@41a6e04d8a5e49a0bba9612057812e2ff0c194d2`。
- 上游差异：固定版 `BookInfo.analyzeBookInfo()` 对 kind、wordCount、lastChapter、intro、coverUrl 的字段解析分别 try/catch，单个可选字段失败后继续提取其余元数据；name、author 与 tocUrl 不在这些容错分支内。当前 `CssBookInfoParser` 却在任意字段失败时终止整次详情解析。
- 修复：`parseWithScripts` 与同步 CSS 解析路径均按上游边界容忍可选元数据字段失败；除 `EngineResult.Failure` 外，也捕获可选字段抛出的普通异常；`CancellationException` 仍原样传播，name/author/tocUrl 的普通失败不被吞掉。封面 URL 解析失败按上游可选封面行为忽略，目录 URL 解析失败仍返回错误。
- 追加上游差异：固定版 `BookInfo` 在 tocUrl 规则缺失/空值时将 tocUrl 回退为 `baseUrl`；同步与脚本解析路径现均回退到 `response.finalUrl`。
- 回归源码：覆盖可选 kind 返回失败与抛异常后继续解析、取消异常传播、缺失 tocUrl 在同步/脚本路径回退最终响应 URL。
- 第一层验证（历史 run #535，commit `c1a7afd4aa5a5ead269ca855f9f3d204451a9b45`；最新结果见 run #539）：integration-contract 测试通过；固定 Rhino artifact 恢复与哈希校验通过；Room KSP/schema 导出通过（数据库版本 11）。app JVM 单元测试在 `compileDebugKotlin` 阶段失败，Android Room instrumentation 编译/运行因此跳过；第一层尚未闭合，未进入 8 大类完整验收、APK、设备或真实书源验收。
- 第一层构建依赖闭环：清理 Android values 资源重复定义，恢复 pinned `RefreshProgressBar` styleable；补回 `BaseRssArticle` RSS 规则变量桥接及 Android instrumentation 回归；将 app namespace 对齐上游 `io.legado.app`、启用 DataBinding、恢复 `EmptyFileException`/`Throwable.asIOException`。CI 的 schema 检查路径从过期 `1.json` 校正为当前数据库版本 `11.json`，未增加验证步骤。
- 状态：PRODUCTION PARITY PATCH + CONTRACT TESTS PASS; FIRST-LAYER APP COMPILE BLOCKED BY BROADER APP SOURCE/DEPENDENCY GAPS.

### 第三类专属编号 390｜第四项 — 复用 direct-detail 响应作为首个目录页

- 日期：2026-12-21；承接记录 389；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；实现提交 `92199939cee433e797c055ec4baaec025cdd028f`，回调签名兼容性复核提交 `dfa2e97ab377b9ec43aa8e358d70c86599f33c36`。
- 上游差异：固定版 `BookList.getInfoItem()` 将详情响应写入临时 `SearchBook.infoHtml`；`BookInfo.analyzeBookInfo()` 在 `tocUrl == baseUrl` 时将同一 body 写入 `Book.tocHtml`。此前 direct-detail 已复用元数据，但没有把原响应交给目录服务，导致详情页和目录页相同的来源重复请求。
- 修复：增加平台中立的一次性 `InitialTocResponseStore` 契约；搜索解析 direct-detail 时，仅当有效 `tocUrl` 与最终响应 URL 相同时缓存响应并把不透明令牌放入候选。详情 Activity 只传令牌；app-private 文件缓存限制正文 512 KiB、URL 64 KiB、Content-Type 4 KiB、TTL 5 分钟、最多 32 项，原子临时文件写入并校验 URL/长度；保留原 Content-Type，不伪造已经无法还原的原始 bodyBytes。TOC 首页面优先消费缓存；缓存缺失、过期、超限或 URL 不匹配时正常 HTTP 回退，后续目录分页仍走原请求链。
- 回归源码：增加搜索服务测试锁定同 URL direct-detail 响应的缓存令牌生成与原始 body 保留；增加 TOC 首页面零重复请求测试；扩展 Android handoff contract，锁定令牌经搜索结果、Activity 状态保存/恢复、Intent 到详情页及 TOC 调用链。
- 验证边界：源码与回归测试已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 兼容性复核：令牌参数置于 suspend 回调参数之前，保留 Kotlin trailing-lambda 调用形式；实现覆盖方法继承接口默认值，不重复声明默认参数。
- 状态：PRODUCTION RESPONSE-REUSE PATH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 389｜第四项 — 详情失败时保留搜索候选目录地址与元数据

- 日期：2026-12-21；承接记录 388；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 `main@24cf17b7a3fe4b5d438af08c5c388595e493fe8a`。
- 根因：详情请求失败时，`SourceBookActivity` 的目录请求只回退到持久化 SearchBook 的 `tocUrl`，忽略当前 Intent 已携带的搜索候选 `tocUrl`；若 SearchBook 写入失败或旧记录字段为空，目录会错误回退到 `bookUrl`。同一 fallback BookDetail 也优先读取可能陈旧的 SearchBook 字段，未完整保留当前搜索响应的作者、封面、简介、最新章节、状态、分类和字数。
- 修复：搜索候选字段先按非空值优先、SearchBook 作兜底合并；详情返回缺少目录地址时直接使用合并候选的 `tocUrl`。抽出纯数据映射 `BookCandidate.toCatalogFallbackBookDetail()`，详情失败时用当前候选构造完整 fallback BookDetail，并仅在候选没有目录地址时才回退到书籍 URL。
- 回归源码：新增映射测试覆盖搜索元数据全量保留及目录地址回退；扩展 Activity contract test 锁定 TOC 调用使用合并候选地址、fallback detail 使用同一候选。
- 验证边界：仅源码与回归测试变更；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PRODUCTION FALLBACK DATA-PATH FIX + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 388｜第四项 — 复用 direct-detail 搜索响应并闭合详情到目录调用链

- 日期：2026-12-21；承接记录 387；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 `main@44d34013f874c4ca490688294291483aeb8a2b71`。
- 根因：记录 383 已在最终搜索响应 URL 命中 `bookUrlPattern` 时解析 BookInfo，但 `BookCandidate` 未标记该结果来自详情页；`SourceBookActivity` 随后仍调用 `bookDetailWithFallback`，对同一 `bookUrl` 再发一次 HTTP 请求。记录 386 的统一链路测试也把这次重复请求固化成预期。它偏离 pinned `BookList` 将同一响应详情数据保留并供后续详情流程复用的语义，并制造无必要的第二次网络失败窗口。
- 修复：`BookCandidate.isDirectDetail` 标记直接详情响应；新增 `ReadingEngine.bookDetailFromSearchResult`，生产 `SourceReadingEngine` 对直接详情候选复用搜索阶段已解析的完整 BookDetail 字段，不再请求详情 URL；普通列表候选仍走标准详情请求。搜索页通过 Intent 传递直接详情标记及 kind/wordCount/tocUrl，并在 Activity 状态恢复中保留这些字段；详情页将当前候选与持久化 SearchBook 的缺失字段合并后调用统一入口，其他收藏/目录入口默认仍走普通详情请求。
- 回归源码：更新 `SourceReadingEngineTest`，direct-detail 端到端请求顺序改为 search→TOC→chapter，且断言直接详情标记；更新 `SourceSearchServiceTest`；新增 Android host contract test 锁定搜索页、状态恢复、Intent 与详情页的实际传递调用链。
- 验证边界：仅增加/更新回归源码，未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。源码及测试结果均不得标记为已验证。
- 状态：PRODUCTION CALL-CHAIN PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 387｜第四项 — 校正第四项统一数据链与第六项 WebBook 宿主接入边界

- 日期：2026-12-21；承接记录 386；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 清单审计：第 4 项负责搜索→详情→目录→正文的数据执行链与 Book/SearchBook/BookChapter 持久化；第 6 项负责固定上游 WebBook/AnalyzeRule 的 Android 宿主接线及真正端到端验收。此前 task-register 第 620 行把 WebBook 完整宿主编排继续挂在第 4 项，和六项固定顺序冲突。
- 修正：第 4 项当前实现与回归状态按记录 383–386 登记；WebBook/AnalyzeRule 宿主接入明确归第 6 项，不作为第 4 项的未闭合前置。第 4 项回归源码仍 NOT RUN，不据此宣称验证通过。
- 状态：CHECKLIST SCOPE CORRECTED; NO PRODUCTION CODE CHANGE; NO TEST/BUILD/CI/APK/DEVICE VALIDATION.

### 第三类专属编号 386｜第四项 — 增加 direct-detail 搜索到正文的统一链路回归

- 日期：2026-12-21；承接记录 385；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 回归缺口：既有完整链路测试覆盖普通 bookList 搜索→详情→目录→正文，记录 383 的 direct-detail 分支则仅由 SourceSearchService 单测覆盖；两者尚未在同一个 ReadingEngine 流程中组合锁定。
- 补齐：新增 SourceReadingEngine 集成契约测试：搜索请求重定向到匹配 bookUrlPattern 的详情 URL，同一响应体解析 SearchBook 候选，随后继续执行详情、TOC 与章节正文；锁定最终请求顺序和跨阶段 bookUrl/tocUrl。
- 清单纠偏：将 quick-start 中第三类第 3 项“按当前任务继续”的过期文字改为历史状态，明确当前唯一活动范围为第 4 项，避免误把 Rhino 遗留门禁当成第 4 项前置或切回第 3 项。
- 状态：END-TO-END REGRESSION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 385｜第四项 — 关闭目录分页提前开放阅读导致的 DAO 竞态

- 日期：2026-12-21；承接记录 384；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceTocService` 的增量回调会在每个目录页后立即调用 `showChapters(partial)`，该 UI 会开放章节点击；但 `SourceBookActivity` 原先等完整目录成功后才写入 Book/BookChapter DAO。用户在分页仍进行时打开章节，正文 `LegadoBookContentProcessor` 查不到父 Book/章节记录，形成可复现的时序失败窗口。
- 修复：不再把未持久化的分页片段发布为可点击目录；完整 TOC 成功后先原子提交 Book+BookChapter，再显示章节列表。目录成功但详情请求失败时，使用 SearchBook/候选元数据构造合法 fallback BookDetail，仍可持久化 Book+TOC；只有目录快照持久化成功才开放阅读。将目录保存失败与 SearchBook 元数据保存失败分开处理，后者不阻断已持久化章节的阅读。
- 回归源码：新增 SourceBookActivity contract test，锁定章节展示晚于 Book/BookChapter 提交，并覆盖详情失败时的 fallback Book 路径。
- 状态：PRODUCTION DAO RACE FIX + REGRESSION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；第一层验证及 PoC-3 六项门禁仍未获本次授权；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 384｜第四项 — 接通 SearchBook 搜索结果与详情持久化

- 日期：2026-12-21；承接记录 383；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 生产缺口：Room 已有 SearchBook typed/raw 双表与 `saveSearchBooks/searchBook` lossless API，但搜索页只持有临时 `BookCandidate`，不写 SearchBook；详情页也不从 SearchBook 取回 fallback 元数据，详情刷新后不回写 SearchBook。第三类第 4 项清单中“Book/BookChapter/SearchBook DAO 未接入生产链”因此尚未闭合。
- 修复：SearchRule 补齐 kind/wordCount/tocUrl 候选字段；BookSource engine model/codec 补齐 customOrder；新增候选→SearchBook 映射。搜索完成后按 pinned SearchBook 的 bookUrl 主键去重并写入 Room；详情加载从 SearchBook 读取 fallback 名称，详情与目录保存成功后合并已知详情字段并回写，保留 rawJson 未知字段。
- 回归源码：新增映射测试覆盖书源顺序、SearchBook 字段、详情更新及未知 JSON 保留；扩展 codec 与详情直解析测试。
- 状态：PRODUCTION SEARCH/DETAIL DAO WIRING + REGRESSION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六项门禁与第一层验证仍未获本次授权；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 383｜第四项 — 对齐 BookList 详情页识别与空列表回退

- 日期：2026-12-21；承接记录 382；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游差异：pinned `BookList.analyzeBookList()` 在解析 `bookList` 前先用最终 `baseUrl` 匹配 `BookSource.bookUrlPattern`；匹配时直接以同一响应体执行 BookInfoRule。未配置 `bookUrlPattern` 且列表为空（包括列表规则缺失）时，再回退详情解析。此前 engine contract 丢失该字段，`SourceSearchService` 只调用列表解析器，详情页搜索结果因此无法进入统一后续链。
- 修复：将 `bookUrlPattern` 纳入平台中立 BookSource 并由 lossless source codec 传入；搜索服务在最终响应 URL 上执行正则匹配，匹配后复用同一响应体和当前 script runtime 解析详情；未配置 pattern 且列表为空/规则缺失时按上游回退。保留已配置 pattern 但未匹配时的空列表语义；非法正则返回 PARSE，不吞掉真实规则解析错误。
- 回归源码：覆盖最终重定向 URL 命中详情、空列表回退、缺失 bookList 回退、pattern 未命中不回退、非法正则 typed failure。
- 状态：PRODUCTION SOURCE PATCH + REGRESSION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；第三类第一层验证仍未获本次授权；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 382｜第三阶段 — 锁定引擎替换时 Rhino task runtime 的无条件退休契约

- 日期：2026-12-21；承接记录 381；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核：当前 main 已包含记录 381 的生产修复：registry setter 接受 nullable runtime；factory 每次创建引擎后无条件安装 Rhino runtime 或 null；CacheManager backend 安装先于 Rhino runtime 注册。任务执行入口只读取 registry 当前值，不自行创建备用 runtime。
- 补齐：在 `BadcatReadingEngineFactoryNestedAjaxHostContractTest` 增加回归契约，锁定 nullable registry API、factory 无条件清理/替换、非 Rhino runtime 可写入 null，以及 Rhino backend 安装顺序；避免未来将 setter 调用重新包回 Rhino-only 条件分支。
- 状态：现有生产修复复核通过；新增回归源码；测试/编译未运行。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、URL-option JS/bodyJs/WebView 仍 fail-closed。未启动/取消 CI，未修改 workflow，未构建 APK，未访问服务器，未触碰原始 APK/数据。

### 第三类专属编号 381｜第三阶段 — 清理被替换引擎遗留的全局 Rhino 任务运行时

- 日期：2026-12-21；承接记录 380；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：工厂每次创建新引擎，但原先只在 runtime 为 Rhino 时更新全局 task runtime；切换到非 Rhino runtime 时旧 Rhino 实例未退休，任务脚本入口仍可能调用旧实例。
- 修复：registry setter 接受 nullable Rhino runtime；工厂每次创建引擎都写入当前 Rhino runtime 或 null，非 Rhino 时清除旧引用。
- 状态：生产源码已修复；仅静态调用链复核；测试/编译未运行。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，nested AJAX/URL-option JS/bodyJs/WebView 仍 fail-closed。

### 第三类专属编号 380｜第三阶段 — 核对 BaseSource/JsExtensions 固定上游 ABI 并纠正第二类索引归属

- 日期：2026-12-21；承接记录 379；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游差异核对：当前 `BaseSource.kt` 与固定上游文件逐行一致；`JsExtensions.kt` 抽取的 122 条函数签名全部匹配，函数体差异仅为 `ajax`、`ajaxAll`、`ajaxTestAll` 增加 nested-host caller 标记/宿主分派，没有发现缺失的 helper ABI。纯 JS `JsSourceEngine` 的 `source/sourceApi` 继续绑定上游原始 `BookSource`，独立 `sourceBinding` 只承担导航上下文与请求 helper；`NativeBaseSource` 保留仅允许写入 `variable` 的上游属性语义。以上均未发现需要新增生产补丁的上游差异。
- 文档纠正：更新 `docs/legado-compatibility-matrix.md` 中过期的 Search URL、HTTP transport、JavaScript 状态；明确批次预约与 `ajaxAll(skipRateLimit)` 已接线，`mainJs/jsLib` 与 BaseSource/JsExtensions 当前已有实现，同时明确 nested URL-option JS/bodyJs/WebView 仍受 PoC-3 生产门禁限制。
- 分类索引纠正：将 291 条第二类阅读器/朗读/分页记录按原编号和原文迁入 `02-READER-INDEX.md`，从本索引移出；原编号 1901 已在第二类索引存在，未重复添加。保留第三类 1662–1671 的 Rhino/BaseSource 生命周期记录、第三类 1715 AnalyzeRule/AnalyzeUrl 审计及 1902 BookSource 模型记录；删除混合两类待办的过期“历史下一步”段落。
- 未改变生产代码或测试。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、URL-option JS/bodyJs 与 WebView 继续 fail-closed。

### 第三类专属编号 379｜第三阶段 — 校正上游 concurrentRate 批量预约与阻塞限流状态

- 日期：2026-12-21；承接记录 378；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 核对范围：上游 `ConcurrentRateLimiter` 的挂起/阻塞等待、`BookContent.getContentBatch` 与 `JsSourceBook` 批量正文入口的批次预约，以及批次内部 `AnalyzeUrl`/JS HTTP 请求再次独立限流。
- 当前实现确认：Badcat 的 `LegadoConcurrentRateLimiter` 已实现可取消挂起等待与真实 `Thread.sleep` 阻塞等待；`SourceRequestRateLimiter.reserveBatch/reserveBatchBlocking` 与 `ConcurrentRateLimiter.getConcurrentRecord/getConcurrentRecordBlocking` 共用同一 source-key 记录；普通正文与 JS 书源批量入口均已调用批次预约；`SourceHttpGateway` 与 nested adapter 的每请求准入仍独立执行。故旧 §17.1 中“blocking path、batch-level reservation 尚未实现”的描述不成立。
- 回归补齐：现有 `LegadoConcurrentRateLimiterBlockingTest` 已覆盖阻塞准入、批次预约与 nested request 分别消费同一 source record；现有 `ConcurrentRateLimiterTest` 覆盖 BaseSource-facing suspend/blocking adapter。新增入口契约回归，锁定 `BookContent` 与 `JsSourceBook` 两个真实批量入口都调用批次预约，防止后续移除。
- 边界：本记录只关闭“批次预约/阻塞限流是否存在”的源码审计缺口，不代表相关测试已运行，也不代表 PoC-3 六项门禁通过；nested AJAX 生产组合根仍保持 fail-closed。没有改变生产限流算法，没有运行 Gradle/JUnit/编译/CI/APK/设备验证，没有修改 workflow、访问服务器或触碰原始 APK/数据。
- 状态：SOURCE CALL-CHAIN CONFIRMED + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 378｜第三阶段 — 保留 AnalyzeUrl 构造时原始 URL 的登录头判定

- 日期：2026-12-21；承接记录 377；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `AnalyzeUrl` 构造器在 `initUrl()` 运行前，直接用原始 `mUrl` 执行 `isLoginHeaderSite(mUrl)`。nested host 先把 `{{...}}` 模板展开，再调用 adapter；虽然 source-bound headers 已按原始 URL 选择，但 `SourceRequestFactory` 仍从展开后的 URL 重新计算 `loginHeaderEligible`，login-session wrapper 因而可能按最终 URL 改写构造时的凭据资格。
- 修复：`LegadoJavaAjaxRequestAdapter.prepare` 增加独立 `loginHeaderCheckUrl`，传入 `LegadoUrlResolver.resolve`；nested host 将未展开的原始 `urlAndOptions` 一路传到 request factory。实际请求 URL 仍由模板和 URL-option js 正常解析，只有登录头资格固定使用上游构造时输入。
- 回归：新增双向测试：原始跨站 URL 经模板变为同站目标仍不得获得登录头；原始同站 URL 经 URL-option js 改写为跨站目标仍保留上游构造时的登录头资格。该语义与 pinned 上游一致，不做事后目的地址重判。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未修改 workflow、未访问服务器、未触碰原始 APK/数据。

### 第三类专属编号 377｜第三阶段 — 补齐 XML 已有声明时 bodyJs 的上游分支回归

- 日期：2026-12-21；承接记录 376；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核：pinned `AnalyzeUrl.executeStrRequest()` 的 XML 分支不是“所有 XML 都跳过 bodyJs”，而是仅当 Content-Type 匹配 XML 且正文缺少 XML 声明时先补声明并返回；正文已经含 XML 声明时继续进入 `bodyJs` 分支。
- 补齐：新增回归，使用带 XML 声明的 XML 响应，断言 bodyJs evaluator 收到原始 XML 并执行；与记录 376 的“缺少声明则补声明并跳过 bodyJs”用例形成双向分支覆盖。
- 状态：TEST SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX、URL-option JS/bodyJs 与 WebView 继续 fail-closed。未修改 workflow、未访问服务器、未触碰原始 APK/数据。

### 第三类专属编号 376｜第三阶段 — 对齐 AnalyzeUrl XML、binary type 与 webJs 忽略语义

- 日期：2026-12-21；承接记录 375；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：nested adapter 与 pinned `AnalyzeUrl` 的普通文本完成阶段存在三处差异：XML Content-Type 且正文缺少 XML 声明时，上游先补 XML 声明并跳过 bodyJs；`type != null` 的二进制分支在进入 WebView/bodyJs 处理前就返回；未启用 WebView 或二进制路径上的 webJs 是被忽略而非报错。本地 adapter 曾无条件执行/拒绝这些选项。
- 修复：复用 pinned `AppPattern.xmlContentTypeRegex`，在 bodyJs 前插入 XML 声明；binary type 不要求 bodyJs evaluator 且跳过 bodyJs/webJs；webJs 仅在实际启用的非 binary WebView 请求中保留，其他情况按上游忽略。真正需要执行的 URL-option js、bodyJs 与 WebView 仍受现有 evaluator/host 门禁约束。
- 回归：更新 webJs 无 WebView 时的普通 HTTP 结果测试；新增 binary type 忽略 bodyJs/webJs 与 XML 声明优先于 bodyJs 的回归。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 375｜第三阶段 — 嵌套 AnalyzeUrl WebView 保留上游默认页面超时

- 日期：2026-12-21；承接记录 374；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `AnalyzeUrl` 构造 `BackstageWebView` 时只传 URL、source key、headers、webJs 和 delay，不把 URL-option 的 HTTP read timeout 传给 WebView；`BackstageWebView` 因而使用自身 60 秒默认页面超时。本地 nested host 曾将 `prepared.request.timeoutMillis` 传入 WebView，导致短 HTTP read timeout 意外截断页面加载。
- 修复：GET 与 POST 两条 nested WebView 分支均移除该额外 timeout 参数，恢复 pinned 页面加载超时默认值；HTTP transport 的 URL-option timeout 仍只作用于对应 HTTP 请求。
- 回归：新增静态契约，确保 nested WebView 不把 AnalyzeUrl read timeout 透传为页面超时。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 374｜第三阶段 — 嵌套 AnalyzeUrl WebView 标签与 callTime 起点遵循上游

- 日期：2026-12-21；承接记录 373；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：opt-in nested `java.ajax` WebView host 将 `BackstageWebView.tag` 传为 `BaseSource.getTag()`（书源名称），而 pinned `AnalyzeUrl` 传入 `source.getKey()`（书源 URL）；同时 host 在 source rate-limit admission 前记录 `callTime` 起点，导致限流等待被错误计入请求耗时。固定上游在限流准入和 Cookie 准备后才开始计时。
- 修复：GET WebView 与 POST/WebView 两条分支统一使用 `activeSource.getKey()`；为 adapter transport 增加 admission 后的 start callback，普通 HTTP、POST WebView 与二进制请求在限流通过后开始计时，GET WebView 在 admission 后、启动页面前开始计时。
- 回归：新增 callback 顺序测试（rate admission → timing start → HTTP execution）和静态 WebView source-key tag 契约测试。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 373｜第三阶段 — 嵌套 AnalyzeUrl 请求头遵循上游同站登录头边界

- 日期：2026-12-21；承接记录 372；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：opt-in nested `java.ajax` host callback 原先无条件调用 source-bound `BaseSource.getHeaderMap(true)`。固定上游 `AnalyzeUrl` 在构造时按原始 `mUrl` 调用 `isLoginHeaderSite(mUrl)` 决定是否包含登录头；跨域请求不应携带来源站点登录凭据。仅依赖后续 transport 的 `loginHeaderEligible=false` 不够，因为凭据可能已经被提前放进显式 `sourceHeaders`。
- 修复：新增同站判定，复用 `NetworkUtils.getSubDomainOrNull`，以原始 `urlAndOptions` 为初始 URL、相对地址回退到传入 `baseUrl`，并保留上游未知域名 fail-open 语义；仅在判定允许时调用 `getHeaderMap(true)`，否则使用 `getHeaderMap(false)`。不以 URL-option JS 改写后的目标替代初始 URL，保持 pinned 构造时序。
- 回归：新增同站、相对地址、跨域、`@js:` 包装 URL 与未知域名策略测试。该修复只收紧 opt-in host 的凭据边界，不接通生产 `sourceAjaxHostCall`。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 372｜第三阶段 — 校正 BaseSource/JsExtensions 依赖审计中的过期状态

- 日期：2026-12-21；承接记录 371；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：`docs/audits/legado-model-runtime-boundary.md` 仍保留 1485–1488、1346–1366 时期的历史快照，文字称 SourceHelp、SourceVerificationHelp、ThemeConfig、OnLineImportActivity、BottomWebViewDialog、真实 BaseSource/BookSource、完整 JsExtensions ABI、BatchContentContext 类型以及 source/sourceApi 身份尚未迁移；这些描述已被 main 后续源码和记录覆盖，继续原样呈现会误导后续执行者重复迁移或错误回退。
- 当前源码复核：固定上游 BaseSource/BookSource/JsExtensions 已在 app 运行时层落地；SourceHelp 的 BookSource/RSS 目录与删除路径、SourceVerificationHelp 尝试状态及 Activity UI host、ThemeConfig JS 读取、legado/yuedu 在线导入分发和 BottomWebViewDialog host 均有当前实现。SourceLoginSession 保留真实 pinned BookSource；普通书源与纯 JS 书源遵循各自 pinned root identity；BatchContentContext 为真实类型，批量内容持久化/缓存 token 的阶段职责仍属于第三类第 5 项。
- 纠正：在模型边界审计中增加当前状态覆盖说明，并逐处标明旧段落是历史快照及其被后续记录取代的范围；同步 quick-start、第三类索引、总完成清单、第三类专属登记簿和 CI 摘要，防止再次按过期依赖清单重复开发。
- 未改变生产代码或测试。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX 与 nested URL-option JS/bodyJs/WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。
### 第三类专属编号 371｜第三阶段 — 校正 PoC-3 Gate 4 请求策略覆盖映射

- 日期：2026-12-21；承接记录 370；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 静态复核发现：Gate 4 的审计映射只列出了 integration-contract 层的 `SourceRequestPolicyParityTest`，遗漏了 app 层已经存在的 `SourceRequestPolicyCompositionParityTest` 与 `BadcatReadingEngineFactoryNestedAjaxHostContractTest`；前者比较共享 `LegadoJavaAjaxRequestAdapter.prepare()` 在 raw client 与 login-session-wrapped client 下生成的请求，后者检查两个生产组合根都注入同一 adapter、普通/timeout-aware callback，并保持 `sourceAjaxHostCall` 未接线。
- 纠正：将两项现有测试加入 PoC-3 §21.6 Gate 4 覆盖映射，并修正 `SourceRequestPolicyParityTest` 中“组合根 parity 仍完全没有 app 层覆盖”的过时注释。
- 证据边界：现有组合根测试是静态接线契约，adapter parity 测试比较准备阶段请求对象；两者尚未在真实 Android factory 实例中观察完整请求流。因此这只是覆盖映射纠正和部分源码证据补齐，不代表 Gate 4 通过。
- 状态：SOURCE/AUDIT REVIEW + DOCUMENTATION CORRECTION; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed；未访问服务器、未修改 workflow、未触碰原始 APK/数据。
### 第三类专属编号 370｜第三阶段 — 锁定 persistent JS global 中同一 BaseSource wrapper 的真实复用

- 日期：2026-12-21；承接记录 369；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核 369 的 Rhino 集成测试时发现：第一次请求仍通过 java.ajax() 发起，虽然 mainJs 已把 java.getSource() 保存进 globalThis，但首次调用没有经过被保存的 wrapper；因此测试尚未证明两次请求确实使用同一个持久 JS wrapper。
- 修正测试：第一次和第二次请求均通过 globalThis.__retainedSourceWrapper.ajax(...)；host callback 同时记录底层 BaseSource 引用，并断言两次调用收到的是同一个对象，而两个 evaluation 的 Job、baseUrl、timeout 与 host callback 状态按各自调用动态更新。
- 本次只收紧 Rhino/runtime 回归证明，不改生产实现。测试/编译/CI/APK/设备验证 NOT RUN；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed；未访问服务器或操作原始 APK/数据。
### 第三类专属编号 369｜第三阶段 — 用真实持久 JS global 验证 BaseSource wrapper 跨 evaluation 重绑定

- 日期：2026-12-21；承接记录 368；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核记录 368 的 Java wrapper 测试后，补齐其未覆盖的 Rhino JS 包装层：单纯持有 Kotlin BaseSource 对象不能证明 persistent JS global 中的 NativeBaseSource wrapper 跨 evaluation 仍能正确路由。
- 新增 `persistentJsGlobalRetainsBaseSourceWrapperButUsesNextEvaluationHostCallbacks`，通过真实 `RhinoSourceScriptRuntime.evaluate`、pinned `JsSourceEngine.getSource()`、`NativeBaseSource` 和共享 `globalThis`：第一次 evaluation 把 JS wrapper 存入 globalThis；第二次保留同一 JS wrapper 发起 AJAX，并断言其使用第二次 evaluation 的 baseUrl、timeout、Job 与 host callback，而不是第一轮已退休闭包。
- 本次仅新增真实 Rhino/runtime 集成回归源码；未改生产实现。测试/编译/CI/APK/设备验证 NOT RUN；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed；未访问服务器或操作原始 APK/数据。

### 第三类专属编号 368｜第三阶段 — 验证持久 JS wrapper 跨 evaluation 重新绑定当前调用状态

- 日期：2026-12-21；承接记录 367；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码生命周期复核确认：每个 source 的 `RhinoSourceLoginExtensions` 与 `SourceNavigationRuntimeState` 会跨 Rhino evaluation 复用；持久 JS global 可能继续持有前一次 evaluation 创建的 BaseSource wrapper。清理时 wrapper 必须变为 inert；下一次 evaluation 激活同一 source 状态后，旧 wrapper 应动态读取新 Job/transport callback，而不能重新调用已退休闭包。
- 新增 `retainedSourceWrapperRebindsToTheNextEvaluationWithoutCallingRetiredCallbacks`，覆盖首次调用、evaluation cleanup、旧 wrapper inert、第二次 evaluation 重新绑定、旧 wrapper 使用新 callback、旧 callback 不再触发，以及再次 cleanup 后重新 inert。
- 本次仅补充跨 evaluation 生命周期回归源码，未改变生产实现。测试/编译/CI/APK/设备验证 NOT RUN；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed；未访问服务器或操作原始 APK/数据。

### 第三类专属编号 367｜第三阶段 — 验证 source lock 持有者取消后的锁交接

- 日期：2026-12-21；承接记录 366；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核缺口：记录 366 的回归只覆盖等待者取消；未直接证明当前持锁动作被取消时，Mutex 会释放、排队调用能够接管，以及最后一个调用退出后 registry entry 会被回收。
- 回归补齐：新增 `cancellingLockOwnerReleasesMutexForWaiterAndReclaimsEntry`。先让 owner 持锁、waiter 排队，再取消 owner；断言 waiter 随后进入临界区、引用数降为 1，waiter 完成后 retained key 数归零。
- 边界：仅补充生命周期回归源码；未改变生产锁实现。测试、编译、CI、APK、设备验证均 NOT RUN；PoC-3 六门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed。

### 第三类专属编号 366｜第三阶段 — 回收已结束书源的 Rhino source lock

- 日期：2026-12-21；承接记录 365；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`RhinoSourceScriptRuntime` 的 companion-object `sourceLocks` 是进程级 `ConcurrentHashMap<String, Mutex>`。evaluate、BaseSource 脚本、get/put 和 clear 都通过 `computeIfAbsent` 创建锁，但 source 删除/清理后从不移除键；书源反复导入、删除或更换时，已无调用者的 sourceId/Mutex 会永久留在进程内存中。
- 修复：改为进程级引用计数 `SourceMutexRegistry`。每个持锁或等待锁的调用在挂起前取得 lease，并在成功、异常或取消（包括等待锁时取消）时释放；只有最后一个持有者/等待者退出才移除该 sourceId。不同 source 仍使用独立 Mutex，所有 runtime 实例仍共享同一 registry，不改变原有 source 锁顺序。
- 回归：新增 `SourceMutexRegistryTest`，覆盖同源串行、等待者取消后引用回收、不同 source 并发、成功/异常退出后的条目清理。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 仍 fail-closed；未修改 workflow、未访问服务器、未触碰原始 APK/数据。

### 第三类专属编号 365｜第三阶段 — 清理 SharedJsScope 测试中的已退役构造参数

- 日期：2026-12-21；承接记录 364；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 364 已从 `RhinoSharedJsScopeManager` 移除非上游 `compatibilityScript` 构造参数和注入逻辑，但 `RhinoSourceScriptRuntimeTest.cryptoScopeUsesRetainedPinnedBookSourceOwnerAcrossRuntimeModelSnapshots` 仍传入旧参数。当前生产构造器不再声明该参数，因此测试源码与构造器签名不一致。
- 修复：删除该测试调用中的过期命名参数，保留 CryptoScope owner 身份/跨 runtime snapshot 复用断言；不恢复兼容脚本或任何共享 scope 注入。
- 状态：TEST SOURCE FIXED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。PoC-3 六门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX/WebView 仍 fail-closed。

### 第三类专属编号 364｜第三阶段 — 移除 SharedJsScope 非上游 String 原型全局注入

- 日期：2026-12-21；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接记录 363。
- 根因：本地 `RhinoSharedJsScopeManager` 将 `String.prototype.getBytes` 兼容脚本注入共享 jsLib、CryptoJS 及 fallback scope；固定上游 `SharedJsScope` 只初始化 CryptoJS/jsLib 并冻结扩展，不修改 String 原型。该注入会把非上游全局行为传播给同一进程的不同书源。
- 修复：移除共享作用域管理器的兼容脚本参数和注入点，恢复 pinned SharedJsScope 的作用域初始化边界。AES 回归改为显式使用 `java.lang.String.getBytes()`，运行时契约断言锁定 JS `String.prototype.getBytes` 不被宿主额外注入。
- 状态：SOURCE FIX + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 保持 fail-closed。

### 第三类专属编号 363｜第三阶段 — AnalyzeRule Scriptable content 使用 Rhino 顶层 scope 序列化

- 日期：2026-12-21；承接记录 362。
- 根因：`java.setContent(scriptableObject)` 的 JSON 序列化把当前对象自身误作 Rhino scope；遇到依赖全局内建对象/原型链的嵌套 JS 值时，可能与 pinned Rhino `AnalyzeRule` 的顶层 scope 行为不同。
- 修复：通过 `ScriptableObject.getTopLevelScope(value)` 取得真实顶层 scope，再调用 `NativeJSON.stringify`；保留 String、Map/Iterable/Array 和 null/error 分支。
- 回归：将现有 object-content 用例扩展为嵌套对象 JSONPath 读取，确保序列化结果进入真实 AnalyzeRule selector 链。
- 状态：SOURCE FIX + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 362｜第三阶段 — JS 本地文件路径越界访问收口

- 日期：2026-12-21；承接记录 361；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`InMemorySourceScriptLocalFileStore` 与生产 `FileSourceScriptLocalFileStore` 的通用路径解析把安全边界设为文件根目录的父目录，允许脚本通过 `../` 从 cache 根跨入同一应用私有目录下的兄弟目录（例如 shared_prefs）；这超出了 Legado cache-relative 文件 API 的文件根权限范围。
- 修复：新增统一 canonical-root 路径解析器，保留前导 `/` 表示相对文件根的既有行为，但要求规范化目标必须位于配置根目录自身或其子目录；内存实现与生产实现共用该检查。
- 回归：新增对 `../outside` 读写路径和生产路径解析器访问兄弟 `shared_prefs` 的拒绝用例，并锁定根目录与普通根内路径仍可解析。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；原始 APK/数据未访问，PoC-3 仍 NOT APPROVED。
### 第三类专属编号 361｜第三阶段 — SourceScriptArchiveSupport Android 原生解压路径回归

- 日期：2026-12-21；承接记录 360；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：现有原生归档 instrumentation 夹具覆盖 RAR/7z/ZIP 的 `readEntry` 与损坏归档错误，但没有通过生产 `FileSourceScriptLocalFileStore` 执行 `SourceScriptArchiveSupport.extract` 的 Android 解压回归；仅凭读条目不能证明应用私有文件写入路径闭合。
- 回归：扩展既有 `SourceScriptArchiveSupportFixtureTest`，在 Android instrumentation 环境生成 ZIP 输入，调用真实 `FileSourceScriptLocalFileStore` 与 `SourceScriptArchiveSupport.extract`，检查嵌套目录和解压文件内容，并在 finally 清理输入/输出。覆盖 native libarchive + Android 文件存储的实际解压调用链。
- 边界：这补齐 ZIP 的 Android 解压路径测试源码，不代表 RAR/7z 解压、API28/API35 ABI 矩阵或完整 PoC-3 已通过。
- 状态：ANDROID INSTRUMENTATION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED。
### 第三类专属编号 360｜第三阶段 — BackstageWebView page-completion CookieStore 写回回归

- 日期：2026-12-21；承接记录 359。
- 根因：`BackstageWebView.HtmlWebViewClient/SnifferWebClient.onPageFinished` 已读取 Android platform CookieManager 并调用 `CookieStore.setCookie(tag, cookie)`，但这一真实页面生命周期写回链路此前只有静态代码审查，没有 Android E2E 回归。
- 回归：新增 `BackstageWebViewCookieSyncAndroidTest`，通过真实后台 WebView 加载带 HTTPS base URL 的 HTML，执行 `document.cookie` 写入，等待 page-completion 异步回调，再断言同一共享 CookieStore 可读到该 cookie；finally 清理平台 CookieManager 与持久/session jar。
- 剩余验证：测试源码已添加但未运行；跨多次导航、重定向和真实源登录流程的完整 roundtrip 仍需 API28/API35 设备验证。
- 状态：ANDROID E2E TEST SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/CI/APK/设备验证。

### 第三类专属编号 359｜第三阶段 — WebView 请求局部取消回传失败，导航取消才静默终止

- 日期：2026-12-21；承接记录 358；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：rule WebView 的 `WebJsExtensions.request()` 已将请求挂到导航/Activity owner Job，但 catch 分支把所有 `CancellationException` 无条件重新抛出。单次请求的超时或局部取消会因此跳过 `CacheManager` 错误结果与 JS bridge failure callback，Promise 永久 pending；只有 owner Job 已取消才表示页面/导航生命周期结束，应抑制回调。
- 修复：新增 owner 状态判定。owner 已取消时仍原样传播取消并不触碰失效 WebView；owner 仍活动（或不存在）时，将局部取消消息写入结果缓存并通过既有 UI-thread `deliverResult(success=false)` 拒绝 Promise。
- 回归：新增父导航 Job/子请求 Job 分离用例，验证局部子 Job 取消不会被误判为导航取消、owner 取消会被识别；新增源码契约断言锁定局部取消错误回传分支。
- 上游边界：pinned `WebJsExtensions` 使用 Activity lifecycleScope 的 `Coroutine.async().onError` 回传错误；本地 rule-WebView 无 Activity 适配仍保留导航 owner 取消时不回调已回收 WebView 的生命周期保护。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 开关未改变。

### 第三类专属编号 358｜第三阶段 — 全局 OkHttp RequestBody 默认 Content-Type 保留

- 日期：2026-12-21；承接记录 357。
- 根因：OkHttp 的 BridgeInterceptor 会在网络层把 `RequestBody.contentType()` 补成 `Content-Type` 请求头；共享 facade 在构造 SourceHttpRequest 时绕过 BridgeInterceptor，若调用者没有显式 header，只复制 Request.headers 会丢失 RequestBody 自带的 media type。
- 修复：global facade 优先使用显式 `Request.header("Content-Type")`，否则回退到 `Request.body.contentType()`，统一写入 DTO 的规范键。
- 回归：新增无显式 Content-Type 的 POST 用例，验证 body media type 和原始 body bytes 一并进入共享 transport。
- 状态：SOURCE + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 357｜第三阶段 — 全局 OkHttp 请求体 Content-Type 大小写兼容

- 日期：2026-12-21；承接记录 356。
- 根因：OkHttp `Headers` 查询对 header 名称大小写不敏感，但 `SourceHttpRequest.headers` 是大小写敏感 Map；共享 transport 的 raw body 分支按精确 `Content-Type` 键读取 media type。直接复制请求头会让调用者使用小写 `content-type` 时丢失请求体 media type。
- 修复：在 global HttpHelper facade 边界按 OkHttp 语义读取最终 Content-Type，并规范化为 DTO 约定的精确 `Content-Type` 键；其余 header 的原始键与顺序仍保留。
- 回归：将代理 POST 测试改为小写 `content-type` 输入，仍断言 transport 收到正确 media type 与原始 body bytes。
- 状态：SOURCE + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 356｜第三阶段 — 全局 HttpHelper 调用点接入共享 transport

- 日期：2026-12-21；承接记录 355；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：WebViewModel 与 BottomWebViewDialog 仍导入 pinned `okHttpClient/newCallResponse/newCallResponseBody`，但 Badcat 源码没有这些全局 helper 的定义；同时不能通过再建一个 OkHttpClient 来补符号，否则会产生第二套 CookieStore/TLS/代理/超时/Cronet owner。
- 修复：新增 `SharedOkHttpClientFacade`，通过 `AnalyzeUrlHttpRuntime.requestClient()` 与 `SharedHttpHelperAdapter` 提供当前真实调用点需要的 live Response/ResponseBody API；请求由 `SourceRequestFactory` 构造，支持代理配置、原始 body bytes、显式 CookieJar marker、默认 UA、全局请求跳过 source login header。新增 `getProxyClient` 兼容入口，空代理复用同一 facade，非空代理交由共享 SourceRequestClient 的 per-proxy client 缓存处理。
- 回归：新增 facade 单元测试，验证 Response/ResponseBody 所有权、header 合并、CookieJar marker、login header bypass、代理路由及原始 body。
- 边界：不新增 OkHttpClient、不创建第二个 CookieStore；当前只暴露仓库现有 WebView 调用点需要的 response/body API。manga 专用进度 client 仍单独登记，不伪称已实现。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED。

### 第三类专属编号 355｜第三阶段 — 更新 HTTP/JS 与 WebView Cookie 验收边界说明

- 日期：2026-12-21；承接记录 354。
- 审计纠偏：`BadcatSourceHttpGatewayFactory` 当前类注释已准确区分普通 SourceHttpGateway/静态 `java.ajax` 的 URL-option js/bodyJs 与另一个仍受 PoC-3 门禁控制的 nested `java.ajax` host bridge；不再把两条路径混为“全部不支持”。
- WebView 边界：`CookieManagerFacadeAndroidTest` 现覆盖 `CookieManager.applyToWebView` 向 Android platform CookieManager 导出 persistent/session cookies；它不等于 BackstageWebView page-completion 写回或真实页面 `document.cookie`/跨导航 roundtrip，后者仍待 Android E2E。
- 状态：AUDIT/DOCUMENTATION CORRECTED; NOT RUN。未运行 Gradle/JUnit/CI/APK/设备验证。

### 第三类专属编号 354｜第三阶段 — CookieStore 到 Android CookieManager 的 WebView 导出回归

- 日期：2026-12-21；承接记录 353。
- 根因：共享 CookieStore 已有持久/session 合并、源间同域共享、请求合并和 BackstageWebView page-completion 写回，但 pinned `CookieManager.applyToWebView(url)` 将 jar 内容导出到 Android platform CookieManager 的桥接缺少真实 instrumentation。
- 回归：扩展 `CookieManagerFacadeAndroidTest`，在 Android 主线程清理平台 CookieManager，向共享 jar 写入 persistent 与 session cookie，调用 pinned `applyToWebView`，flush 后验证平台 CookieManager 同时收到两类 cookie；finally 清理平台与 jar 状态。
- 剩余验证：这覆盖 platform CookieManager 导出，不等同于完整 WebView 页面加载/JS `document.cookie`/跨导航回写 E2E；该端到端链路仍未运行验证。
- 状态：ANDROID TEST SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 353｜第三阶段 — 保留普通 WebView 导航 Job 的 BaseSource 上下文

- 日期：2026-12-21；承接记录 352；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`BackstageWebView` 将挂起请求的 continuation `CoroutineContext` 传给 `withSourceNavigationContext`；该上下文通常包含普通 `Job`，但未必包含 `SuppressSourceNavigation`。旧条件只在存在抑制标记或额外 host callback 时创建 wrapper，普通上下文因此被丢弃，后续 BaseSource/JsExtensions helper 无法继承调用方取消与调度上下文。
- 修复：仅当上下文确为 `EmptyCoroutineContext` 且没有额外 host provider 时才返回原对象；任何非空导航上下文均使用 source-bound BaseSource wrapper，保留原 source identity 与既有导航策略。
- 回归：新增无抑制标记的 `Dispatchers.IO + Job` 用例，验证 wrapper identity、完整 context/Job 保留及 Job 取消状态可见。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 开关未改变。

### 第三类专属编号 352｜第三阶段 — SharedPreferences 登录会话持久化与源隔离回归补齐

- 日期：2026-12-21；承接记录 351。
- 根因：现有 `SourceLoginSessionTest` 已覆盖内存 store 的跨源隔离、登录头优先级、跨站排除、流式响应、AES 固定向量和 clearSource；但 SharedPreferences 持久 store 在重新创建 store/进程边界后的读回与源隔离缺少 Android instrumentation 回归。
- 修复/回归：新增 `SharedPreferencesSourceLoginSessionStoreTest`，验证 header JSON 持久化、loginInfo AES 密文与 encrypted 标志、重新创建 store 后读回、clearSource 只清理目标 source、不影响另一 source；无效 Android ID 环境以 Assume 跳过。
- 剩余验证：Cookie jar 过期/合并策略和 WebView cookie import/export 仍需真实 Android WebView E2E；本次未运行 instrumentation。
- 状态：ANDROID TEST SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 351｜第三阶段 — setRedirectUrl 解析失败时保留上一次有效地址

- 日期：2026-12-21；承接记录 350；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `AnalyzeRule.setRedirectUrl` 仅在 `URL(url)` 成功时更新字段；解析异常会记录错误并返回之前的 `redirectUrl`。本地 helper 将异常分支赋值为 null，导致一次无效 URL 覆盖清空了此前有效的重定向基准，后续 `getString/getStringList(isUrl=true)` 的相对地址解析结果随之改变。
- 修复：先解析到局部变量；解析失败直接返回当前 `redirectUrl`，只有成功后才更新字段。保留 data: URL 不改变当前 redirect URL 的既有语义。
- 回归：新增连续调用用例，验证有效 URL → 无效 URL → data URL 均保留同一个最后有效 URL。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 350｜第三阶段 — Jsoup 请求默认头与显式覆盖语义统一

- 日期：2026-12-21；承接记录 349；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `JsExtensions.get/head/post` 通过 Jsoup 建立连接，自动附带 Jsoup 默认 `User-Agent` 与 `Accept-Encoding: gzip`，调用者显式 headers 再覆盖默认值。source-bound BaseSource 路径已补默认头，但 Rhino helper facade 直接把用户 headers 送入 transport，造成同一 API 两条调用链请求头不同。
- 修复：新增共享 `jsoupRequestHeaders`，统一注入 Jsoup 默认头，并按大小写不敏感规则用调用者 headers 覆盖；Rhino helper 与 source-bound BaseSource 共用同一逻辑。CookieJar 仍由 SourceRequestFactory 的 source-enabledCookieJar 标志接入，不泄漏内部标记为普通请求头。
- 回归：更新真实 Rhino GET helper 测试检查默认 UA/Accept-Encoding；新增大小写不同的显式 header 覆盖测试。
- 状态：SOURCE + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED。

### 第三类专属编号 349｜第三阶段 — 对齐 AnalyzeRule.getStringList(isUrl) URL 解析语义

- 日期：2026-12-21；承接记录 348；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 343 已补齐 `getStringList` 的 Java List/null 形状，但三参数重载仍忽略 `isUrl`。固定上游 `AnalyzeRule.getStringList(..., isUrl = true)` 会逐项按 `redirectUrl` 解析绝对地址、丢弃空结果并按首次出现顺序去重；本地此前原样返回相对 URL 和重复项，影响多页目录/正文 nextUrl 链。
- 修复：保留 `isUrl=false` 原始列表语义；`isUrl=true` 使用固定上游 `NetworkUtils.getAbsoluteURL(redirectUrl, value)` 逐项解析、过滤空结果并稳定去重，不发起额外网络请求。
- 回归：新增 helper 级测试覆盖相对路径、根路径、绝对 URL、重复项、非 URL 模式原样返回及空规则 null。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 348｜第三阶段 — Rhino Jsoup HTTP 错误状态与上游默认行为对齐

- 日期：2026-12-21；承接记录 347；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `JsExtensions.get/head/post` 使用 Jsoup 默认 `ignoreHttpErrors=false`，HTTP 状态不在 200–399 时抛出 `HttpStatusException`。source-bound BaseSource 路径原本已有该检查，但 Rhino `java.get/head/post` helper facade 把 4xx/5xx 直接包装成正常 `Connection.Response`，两条实际调用链行为分裂。
- 修复：把状态检查收敛到 `SourceHttpResponse.toJsoupConnectionResponse(requestUrl)`，source-bound BaseSource 与 Rhino helper 共用；404/5xx 抛出带原始请求 URL 的 `HttpStatusException`，3xx 仍返回响应，保留 Jsoup 不自动跟随重定向的行为。
- 回归：新增适配器级 404/503 拒绝与 302 接受测试，以及 runtime 级 `java.get/head/post` 错误传播测试。
- 状态：SOURCE + REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 347｜第三阶段 — ajaxAll 批量调度改为有界 in-flight 窗口

- 日期：2026-12-21；承接记录 346。
- 根因：`executeBatchRequests` 虽使用固定线程池限制并发，但一次性为全部 URL 创建 Future 并提交到 executor 队列；大批次会保留 O(N) Future/排队任务，线程数限制并未限制待执行任务数量。
- 修复：按 `hostCapabilities.threadCount()` 建立 worker 窗口，只保持最多 workerCount 个 Future in-flight；每完成一个请求再提交下一个；仍按原输入索引组装结果，不添加上游没有的总 URL 数上限；失败/取消/中断时仅取消当前 in-flight 集合并保留中断标志。
- 回归：沿用既有 ajaxAll 并发/顺序、超过 20 URL、首错取消和本地超时取消测试覆盖；未运行。
- 状态：SOURCE FIX; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 346｜第三阶段 — Response 回归保留与测试构造器静态修正

- 日期：2026-12-21；承接记录 345。
- 复核：Response facade 测试文件原本已有完整 HTML/XML/charset/Cookie/Jsoup stream 覆盖；在扩展时保留原有测试，只增加重复头合并值、bodyStream 实际字节和 bodyAsBytes 副本隔离断言。
- 修正：补齐新增 runtime helper 测试的必需 sourceId/store 构造参数，并将 InMemorySourceScriptKeyValueStore 按项目 singleton 用法传入，避免测试源码编译错误。
- 状态：TEST SOURCE CORRECTED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 345｜第三阶段 — JsExtensions.getTag nullable 语义对齐

- 日期：2026-12-21；承接记录 344；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：本地 `java.getTag()` 在 source context/tag 缺失时回退到 `sourceId`，而 pinned `JsExtensions.getTag()` 返回 nullable source tag；脚本无法区分“无 tag”和“source id”。
- 修复：`getTag()` 改为直接返回 `sourceContextProvider()?.getTag()`，保留 null，不再伪造 sourceId。
- 回归：新增缺失 context/tag 时保持 null 的测试；与 upstream JsExtensions 的其余方法名/参数重载静态对照无缺失，RegexJsExtensions 与 JsEncodeUtils 30 个方法重载静态对照一致。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED。

### 第三类专属编号 344｜第三阶段 — HTTP Response 双门面与工具兼容向量回归补齐

- 日期：2026-12-21；承接记录 343；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 纠正响应门面模型：`java.connect` 返回 pinned `StrResponse`（body/raw/code/message/headers/callTime/url/errorBody）；`java.get/head/post` 返回 Jsoup `Connection.Response` 安全适配器（状态、方法、重复头、Cookie、charset、HTML/XML parse、内存 body bytes/stream）。此前审计把两类响应包装器及 raw/socket 能力混写。
- 测试：扩展既有 `RhinoJsoupConnectionResponseTest`，真实覆盖重复响应头、Set-Cookie、ISO-8859-1 解码、HTML/XML parser、bodyStream/bodyAsBytes 副本隔离和 header 增删；保留既有 StrResponse compatibility test。
- 工具向量：新增 `RhinoSourceUtilityCompatibilityVectorTest`，用固定 golden vectors 覆盖 URI/URIComponent 编码解码、UTF-8 Base64、SHA-256、HmacSHA256、正负时区偏移；既有 runtime tests 继续覆盖 AES/DES 和中简繁转换。
- 资源边界：核实 `SourceScriptArchiveLimits` 已执行 maxEntries 与 maxUncompressedBytes/ArchiveOutputBudget，审计不再把扩展输出/条目数配额标为未实现。
- 状态：TEST SOURCE ADDED + AUDIT CORRECTED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 343｜第三阶段 — AnalyzeRule/AnalyzeUrl 内容、列表、URL 与链式 API 对齐

- 日期：2026-12-21；承接记录 342；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：本地 `RhinoSafeSourceJavaExtensions` 与上游 `AnalyzeRule/AnalyzeUrl` 的可见语义不一致：`getStringList` 返回 JS Array 而非 Java List；`getString(rule,content,isUrl)` 错把 isUrl 当作“先 GET content”；空规则、空匹配、getElement 无匹配的 null/list 语义不一致；缺少 unescape、setBaseUrl、setRedirectUrl，且 setContent 返回字符串而非可链式 helper。
- 修复：对齐 nullable/empty 规则结果和 List/element wrapper 语义；isUrl 改为按 redirectUrl 解析最终提取值，不额外发起网络请求；补齐 getString(unescape)、setBaseUrl、setRedirectUrl；setContent 支持 String/Map/Scriptable/数组内容序列化并返回自身以支持链式调用；未连接的 selector/content/baseUrl/cookie 回调默认 fail-closed。
- ABI：更新冻结 JVM manifest 中 getString/getStringList/getElement/getElements/setContent 的参数与返回签名，并登记新增 setBaseUrl/setRedirectUrl。
- 回归：更新 List 调用方式；新增空规则/null/empty、URL 不触发 GET、HTML unescape、Scriptable 对象内容、setContent 链式调用和未接入 helper 默认拒绝测试。
- 状态：SOURCE FIX + ABI/REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 342｜第三阶段 — Cookie 与 BaseSource 宿主缺失 fail-closed、connect 头部解析遵循上游

- 日期：2026-12-21；承接记录 341；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：独立 Cookie helper 的默认读取返回空字符串、删除为空操作，运行时默认 sourceCookieReader 也返回空字符串；宿主未接入时会伪装成“没有 Cookie”或“删除成功”，违反 C 能力必须显式拒绝的边界。
- 根因二：缺失 BaseSource 登录上下文抛出普通 IllegalStateException，最终被 Rhino 误归类为 PARSE。
- 根因三：固定上游 AnalyzeUrl.connect(url, header, callTimeout) 对可选 header JSON 使用 GSON.fromJsonObject(...).getOrNull()；本地 String 重载却直接抛解析异常，与上游不一致。
- 修复：未接入 Cookie 读/删默认抛 UnsupportedOperationException（经记录 340 的统一边界映射为 UNSUPPORTED_RULE）；缺失 BaseSource 上下文直接抛 typed RhinoHostFailure(UNSUPPORTED_RULE)；connect 可选 header JSON 解析失败时回退到无 override 请求，与固定上游一致，不发送空 header 覆盖。
- 回归：新增默认 Cookie helper fail-closed 测试、缺失 BaseSource context typed-error 测试和 connect malformed-header fallback 测试。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 341｜第三阶段 — 规则解析失败与请求错误码不再被静默降级

- 日期：2026-12-21；承接记录 340；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：`RhinoSourceScriptRuntime` 的 `java.getString/getStringList/getElement/getElements` 回调把 `LegadoRuleExpressionDispatcher` 的 `EngineResult.Failure` 统一折叠成空字符串、空列表或 null；无效/不支持规则因此与合法规则无匹配混为一谈。固定上游 `AnalyzeRule` 不会把解析异常伪装成无结果。
- 根因二：`BadcatReadingEngineFactory.rethrowRequestFailure()` 根据 cause 类型重抛 `IOException/IllegalArgumentException`，丢失原始 `EngineErrorCode`；NETWORK 可能最终变成 PARSE，CANCELLED 也可能因 cause 缺失被误报为普通输入错误。
- 修复：所有 selector 回调对 dispatcher Failure 转换为 `RhinoHostFailure`，保留原始 code/message/cause；合法无匹配仍返回上游空结果。新增统一 `EngineResult.Failure.rethrowAsRhinoHostFailure()`，生产请求 helper 使用该入口保留 INVALID_SOURCE/UNSUPPORTED_RULE/NETWORK/RULE_TIMEOUT，并优先原样传播取消链。
- 回归：新增 selector 错误与 no-match 区分测试，以及请求错误 envelope 对四种错误码和 CANCELLED 的传播测试。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 340｜第三阶段 — 保留 Rhino 包装链中的宿主能力不支持错误类型

- 日期：2026-12-21；承接记录 339；固定上游仍为 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：部分 Rhino 宿主能力在未接入时按契约抛出 `UnsupportedOperationException`。异常经过 Rhino Java 调用包装后，`findRhinoHostFailure()` 只识别既有 `RhinoHostFailure`，导致外层运行时把该能力缺失误报为 `PARSE`。
- 修复：统一异常 cause-chain 扫描识别 `UnsupportedOperationException`，将其转换为带原始 cause/message 的 `RhinoHostFailure(UNSUPPORTED_RULE)`；已有显式 RhinoHostFailure 优先级不变，取消与超时检测顺序不变。所有 source host、HTTP helper 和 UI capability 的 fail-closed 入口共用该映射，不逐个添加表面包装。
- 回归：新增 `RhinoSourceScriptRuntimeTest.unsupportedHostCapabilityRemainsUnsupportedRuleThroughRhinoCauseWrappers`，从真实 Rhino Java helper 调用未连接的 ThemeConfig host，检查包装后的错误码、消息和原始异常 cause。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 仍 NOT APPROVED，生产 nested AJAX/WebView 仍关闭。

### 第三类专属编号 339｜第三阶段 — 按固定上游 removeLoginHeader 清理共享域名 Cookie

- 日期：2026-12-21；修正记录 338 对清理语义的过度保守处理；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游证据：固定版本 `BaseSource.removeLoginHeader()` 在删除登录请求头后调用 `CookieStore.removeCookie(getKey())`。CookieStore 的键是注册域名，故清理一个 source 的登录头会删除该 source URL 对应的整个共享域名 Cookie 桶，影响同域名其他书源；这是明确的上游语义，不可改成静默保留 Cookie。
- 修复：仍只使用 `SharedPreferencesSourceCookieJarOwner` 的进程级唯一实例，不再构造第二个 jar；清理时通过 `removeForUrl(source.baseUrl)` 删除 URL 对应的持久 Cookie、会话 Cookie 和 WebView Cookie。确认文案明确提示同域名其他书源也会受影响。
- 回归：更新 `SourceCatalogDeletionLifecycleContractTest`，锁定 singleton owner、URL 域名桶删除、无第二 jar 构造及共享影响提示。
- 状态：SOURCE FIX + CONTRACT REGRESSION UPDATED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。记录 338 中“保留共享 Cookie”的实现决策由本记录纠正；记录 338 对第二 jar/无效 clear 调用的缺陷判断仍成立。

### 第三类专属编号 338｜第三阶段 — 修复单书源登录清理误操作全局 CookieStore

- 日期：2026-12-21；承接记录 337；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceCatalogActivity` 的“清除该书源登录信息”操作调用了未导入且无 `clear()` 成员的 `SharedPreferencesSourceCookieJar` 构造实例；该构造函数还会在 init 中 `CookieStore.install(this)`，会覆盖进程级 CookieStore backend。即使补齐导入/方法，也不能用 sourceId 清除 Cookie，因为固定上游 CookieStore 以注册域名全局共享，并非按 sourceId 隔离。
- 修复：清理动作只清除该 sourceId 的持久登录请求头/登录信息，不再构造第二个 CookieStore jar、不替换全局 backend、不清空其他书源共享 Cookie；确认文案与完成提示明确说明共享域名 Cookie 保留。
- 回归：扩展 `SourceCatalogDeletionLifecycleContractTest`，锁定单书源登录清理不构造新 CookieStore、不调用全局 CookieStore.clear，并明确保留共享域名 Cookie。
- 状态：SOURCE FIX + CONTRACT REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；不把本记录视为验证通过。

### 第三类专属编号 337｜第三阶段 — CookieStore 域名键遵循固定上游 @js: URL 解析

- 日期：2026-12-21；承接记录 336；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 336 只修正 `setWebCookie()` 的 transport origin。其余 CookieStore 读写、删除和请求合并仍经 `cookieStoreKeyForUrl()` 直接调用 OkHttp `HttpUrl` 解析；固定上游 `NetworkUtils.getSubDomain()` 会先调用 `getBaseUrl()` 剥离 `@js:` 载荷。对 `https://host@js:'data:...'`，本地普通 Cookie 路径仍可能把包装地址作为错误键，导致同一 transport host 的 cookie 读写/删除/请求合并不一致。
- 修复：`cookieStoreKeyForUrl()` 统一委托固定上游 `NetworkUtils.getSubDomain(value)`。普通 HTTP(S)、IP、无效/非 URL 合成键及 `@js:` 包装地址均沿用同一上游解析规则；响应 Set-Cookie 仍按实际 HTTP 响应 `HttpUrl` 归桶，不新增第二个持久化 owner。
- 回归：新增 `@js:` 包装地址与普通 transport URL 得到相同 registrable-domain 键的契约用例，并保留非 URL 合成键用例。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；SharedPreferences 单一持久层与上游 Room 的实现差异、真实进程死亡/重启及 WebView Cookie 全生命周期仍未验证；PoC-3 仍 NOT APPROVED。

### 第三类专属编号 336｜第三阶段 — CookieStore WebView cookie origin 遵循固定上游 URL 解析

- 日期：2026-12-21；承接记录 335；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `CookieStore.setWebCookie` 使用 `NetworkUtils.getBaseUrl(url)`，该方法会先剥离 `@js:` 规则载荷，再提取 HTTP(S) transport origin。本地 CookieStore 曾用 `Uri.parse` 直接取 scheme/host/port；对 `https://host@js:'data:...'` 等合法书源地址，WebView cookie 写入 origin 会解析错误或被拒绝。
- 修复：统一改用与固定上游相同的 `NetworkUtils.getBaseUrl`，并使用上游 `splitNotBlank(";")` 分割 cookie 项；保留先清除 WebView session cookies、再逐项 setCookie 的既有行为。
- 回归：新增 WebView cookie origin 解析契约用例，覆盖 @js 包裹 URL、普通带路径/查询 URL 和非 HTTP(S) 输入。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；CookieStore 持久后端仍为 SharedPreferences，与上游 Room 的存储实现差异及真实进程重启/WebView 端到端生命周期仍未验证，PoC-3 仍 NOT APPROVED。

### 第三类专属编号 335｜第三阶段 — 修复纯 JS JsSourceEngine 根作用域 source 身份被导航代理覆盖

- 日期：2026-12-21；承接记录 334；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：本地 `JsSourceEngine` 为保留请求导航上下文新增独立 `sourceBinding: BaseSource`，但 `buildScope()` 将根作用域的 `source/sourceApi` 也绑定到该导航代理。固定上游明确绑定真实 `BookSource`；导航代理只应由 `java.getSource()` 和 Jsoup helper 使用。两种身份被折叠会使纯 JS 书源根作用域拿不到真实 BookSource 对象身份。
- 修复：根作用域 `source/sourceApi` 恢复绑定真实 `BookSource`；`java` 仍为当前 `JsSourceEngine`，`java.getSource()`、get/head/post helper 继续使用独立导航 `BaseSource`。
- 回归：新增差异身份测试，传入独立导航 BaseSource，并断言 source/sourceApi 与原始 BookSource 同一、getMainJs 可调用，java.getSource() 仍指向导航对象。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 与生产 nested AJAX/WebView 门禁状态不变。

### 第三类专属编号 334｜第三阶段 — 归档首次失败后的部分输出清理

- 日期：2026-12-21；承接记录 333；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：归档配额触发异常时，首次解压可能已写入部分 entry；旧逻辑直接抛错但留下稳定临时目录，同名后续调用可能误读部分文件。
- 修复：SourceScriptArchiveSupport.extract 记录目标目录是否预先存在；失败时只删除本次新建目录，保留原先已成功且可能被源脚本引用的稳定目录。新增累计预算超限后的部分目录清理回归。
- 同步修正 CookieStore Android 测试缺失的 toHttpUrl 扩展导入。未运行任何测试/编译/CI；生产 nested callback 仍关闭，PoC-3 NOT APPROVED。

### 第三类专属编号 328｜第三阶段 — 补齐 BaseSource 委托 receiver 审计发现的归档/字体请求入口

- 日期：2026-12-21；承接记录 327。
- 对 `JsExtensions.kt` 中全部 `getSource()`、`context`、`getBatchContext()` 调用点逐一回扫后，发现记录 327 的 wrapper 覆盖清单还漏了 deprecated `downloadFile(content,url)`、ZIP/RAR/7z 字符串/字节入口、`queryBase64TTF` 和两个 `queryTTF` overload。它们内部会创建 AnalyzeUrl 或继续调用其他 helper，若仍委托给 original receiver，同样丢失导航绑定。
- 已为这些 overload 增加 `super<BaseSource>` wrapper override，保证 AnalyzeUrl 使用当前 bound source/context，字符串 archive helper 的后续字节读取也继续动态分派到 wrapper。新增反射契约测试，锁定 source-sensitive 上游方法的 wrapper override 清单。
- 状态：SOURCE + CONTRACT REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；生产 nested host 仍不默认启用，PoC-3 整体门禁未通过。

### 第三类专属编号 327｜第三阶段 — 修复导航绑定 BaseSource 的 Kotlin 委托接收者丢失

- 日期：2026-12-21；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceNavigationBoundBaseSource : BaseSource by originalSource` 只覆盖了少量方法；未覆盖的 `JsExtensions` 默认方法由 Kotlin 委托转发到原始 BookSource 实例执行，默认方法内部的 `getSource()` 因而返回原始 BookSource，而不是导航绑定 wrapper。结果是普通真实书源的 `java.ajax/connect/webView/browser/login/header/download/cacheContent` 等路径可能丢失导航上下文，`java.ajax` 也可能看不到 wrapper 上的 `SourceNestedAjaxHost`，此前仅直接调用 `executeNestedAjax` 的测试无法发现该问题。
- 修复：对所有依赖 source receiver/navigation context 的上游默认方法显式通过 `super<BaseSource>` 在 wrapper 自身执行，包括 `evalJS`、请求头/登录脚本、ajax/批量 ajax/connect、WebView/verification/browser、文件下载缓存、`cacheContent` 和 UI 导航；未注入 Jsoup transport 时的 get/head/post fallback 也改为 wrapper 的上游默认实现。保留原始 BookSource 作为 identity owner，用于 `getSourceType`、`getSharedGlobalStateKey` 和 CryptoScope，避免 wrapper 类名改变书源类型/共享全局隔离键。
- 回归测试从真实公开 `bound.ajax(url, timeout)` 入口进入，断言 nested host 收到同一个 source-bound BaseSource；同时断言 wrapper 上 `java.getSource().getKey()` 与真实 source key 一致，且 `getSourceType()` 仍为 book。生产 nested host 仍受 PoC-3 门禁控制，没有因此默认启用。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；不宣称 PoC-3 通过。

### 第三类专属编号 326｜第三阶段 — 真实 BaseSource / BookSource / JsExtensions 依赖闭合复核与身份回归

- 日期：2026-12-21；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对固定上游逐文件比对：本地 `io.legado.app.data.entities.BaseSource.kt` 与 pinned 上游逐字节一致；本地 `BookSource.kt` 与 pinned 版本的行为/字段一致（上游多一条未使用的 `AudioPlay` import）；本地 `JsExtensions.kt` 保留完整上游接口及默认方法，仅增加 source-aware nested AJAX host dispatch 和对应 call-timeout/nested-host 参数传递。不得把 `RhinoSafeSourceJavaExtensions : JsEncodeUtils` 误当作完整 source ABI：真实书源对象由 `BookSource : BaseSource : JsExtensions` 承载。
- 运行时身份链核对：`SourceLoginSession.materializePinnedSource` 从同一 sourceId 的原始 JSON 反序列化真实 `io.legado.app.data.entities.BookSource`；`getPinnedBookSource()` 返回真实 BookSource；`getPinnedSource()` 返回 source-navigation-bound `BaseSource`，其 `getSource()` 返回自身，保留导航上下文。普通书源根作用域绑定该 BaseSource；纯 JS 根作用域的 `source/sourceApi` 绑定真实 BookSource，`JsSourceEngine.getSource()` 仍返回导航绑定 BaseSource。
- 当前 `RhinoSourceHostCapabilities.currentBatchContext()` 与 `SourceLoginSession` batch provider 均为真实 `BatchContentContext?`，不是 `Any?`。此前审计关于当前 main 仍用 DTO source/sourceApi、batch context 暴露 Any? 的表述属于旧快照，现由本记录 supersede。
- 新增 `SourceLoginSessionTest.retainedPinnedSourceIsTheRealBookSourceAndNavigationViewIsTheRealBaseSource`，锁定真实类型、BookSource key/mainJs 和 BaseSource wrapper identity。该测试源码尚未执行。
- 状态：SOURCE PARITY CONFIRMED BY STATIC FILE COMPARISON + REGRESSION ADDED; NOT RUN。此记录关闭的是三个类型/身份闭合项，不代表 PoC-3 整体门禁通过。URL-option/HTTP/缓存/文件能力的剩余 A/B/C 差异、全部服务方法的生命周期映射和门禁测试执行仍须继续。未运行 Gradle/JUnit/编译/CI/APK/设备验证；无 workflow/服务器/原始 APK/原始数据改动。
### 第三类专属编号 325｜第三阶段 — 修正纯 JS 书源根作用域的 source/sourceApi 身份

- 日期：2026-12-21；基于前序记录 324；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对照 pinned `JsSourceEngine.buildScope`，纯 JS 书源的根作用域应绑定 `java=JsSourceEngine`、`source=BookSource`、`sourceApi=BookSource`；该引擎内部的 `sourceBinding` 才是带 navigation context 的 `BaseSource`，由 `java.getSource()` 和 Jsoup helper 使用。
- 本地运行时此前把 `activeBaseSourceBinding` 同时用作根作用域的 `source/sourceApi`，将纯 JS 源的 BookSource 身份折叠成 BaseSource wrapper。现在仅在纯 JS 根作用域绑定保留的 pinned `BookSource`；普通书源仍绑定活动 BaseSource，嵌套 AnalyzeUrl/login scope 仍使用 source-bound BaseSource，不改变网络导航 owner。
- 扩展纯 JS runtime 回归源码，检查根作用域 source/sourceApi 同一对象且可读取 pinned BookSource 的 `mainJs`，同时保留 java.getSource() 的导航绑定 key 检查。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备/真实书源验证；不宣称完整 BookSource/BaseSource/JsExtensions 类型迁移完成，也不通过 PoC-3 gate。无 workflow、服务器、原始 APK/数据改动。

### 第三类专属编号 324｜第三阶段 — 修复 java.ajax 超时请求与 source-bound BaseSource 上下文丢失

- 日期：2026-12-21；基于 main `223676723c6b0eeef06da2c2897235e0d7896cfe`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：普通生产组合根只注入 `sourceAjax = javaAjaxAdapter::execute`。`java.ajax(url, callTimeout)` 虽已进入 timeout-aware helper callback，但 nested host 未启用时却转向默认不可用的 `hostCapabilities.ajax`，绕过同一共享 AnalyzeUrl adapter；因此显式超时请求在正常生产路径中失败。
- 根因二：`executeJavaAjax` 调用可选 `SourceAjaxHostCall` 时把第二个参数固定传为 null，尽管当前 source runtime 已创建并持有 source-bound pinned `BaseSource`。这使 nested WebView 请求无法取得 source navigation context/header owner，并在 adapter 的 WebView 分支 fail-closed。
- 修复：新增 timeout-aware `sourceAjaxWithTimeout` runtime transport seam；两个生产 composition roots 均将其接到同一个 `LegadoJavaAjaxRequestAdapter.execute(..., callTimeoutMillis)`，未安装 nested host 时显式超时请求仍走共享请求策略和 transport。nested host callback 现在传递当前活动的 `activeBaseSourceBinding`，使 WebView/header/navigation 消费同一个 source owner。生产 `sourceAjaxHostCall` 默认仍关闭，nested URL-js/bodyJs/WebView 不会因此提前启用。
- 回归源码：新增无 nested host 时 `java.ajax(url, timeout)` 实际调用共享 timeout transport 的 runtime 测试；扩展 nested host runtime 测试断言收到正确 source-bound BaseSource；生产组合根契约测试锁定两处 timeout adapter 注入并继续断言默认 nested host 未接线。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/模拟器/设备/真实书源验证；不宣称通过 PoC-3 任一 gate。未修改 workflow、服务器、原始 APK 或原始数据。

### 第三类专属编号 323｜第三阶段 — 按 pinned AnalyzeUrl 契约校正递归 java.ajax 的 baseUrl 归属

- 日期：2026-12-21；基于 main `e3dec211d78d3b0d3cf82a1d26280bc21e906e34`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游复核：pinned `AnalyzeUrl.evalJS` 把 `java` 绑定为当前 AnalyzeUrl，但 `JsExtensions.ajax(url, callTimeout)` 创建新的 `AnalyzeUrl(url, source = getSource(), callTimeout = ...)`，没有传递当前 AnalyzeUrl 实例的 `baseUrl`；新实例的构造参数 `baseUrl` 因而使用默认空值。当前脚本的 `baseUrl` 绑定只服务当前 URL-option/bodyJs 脚本，不应被误认为递归 `java.ajax` 的继承参数。
- 纠正：撤销记录 321 对递归 `java.ajax` 强行继承 nested script baseUrl 的实现；递归 helper host dispatch 恢复使用当前外层 rule/source request baseUrl。记录 320 的 URL-option JS/bodyJs 仍接收解析后的 baseUrl，不受影响。
- 保留：记录 322 的 timeout-aware callback 统一有/无超时的 helper dispatch，并在 nested host 存在时传递精确 callTimeout；未安装 nested host 时仍走既有 source-host timeout fallback。
- 回归源码：调整递归 fixture，显式让 nested evaluator 内的 `baseUrl` 变为跨域 URL，但断言递归 `java.ajax('/inner', 4321)` 仍按 pinned source-owned helper 请求上下文使用 source rule baseUrl，同时保留 timeout 断言。未运行测试/编译。
- 边界：这是按固定上游源码纠正记录 321 的过度推断，不代表生产 nested AJAX 已启用；生产 composition roots 的 `sourceAjaxHostCall` 仍关闭，PoC-3 六项门禁仍未通过。未运行 Gradle/JUnit/CI/APK/设备/真实书源验证。

### 第三类专属编号 322｜第三阶段 — 带 callTimeout 的递归 java.ajax 保留嵌套请求上下文

- 日期：2026-12-21；基于 main `c6400fabfdeb7837eadf882e6f0ab9b6d2ad3c31`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 321 已让无超时的递归 `java.ajax(url)` 使用活动嵌套 AnalyzeUrl baseUrl；但 `java.ajax(url, callTimeout)` 仍直接绕过 helper 的 nested host callback，调用 `hostCapabilities.ajax`，导致嵌套请求的 URL-option、解析 baseUrl 和超时参数不能沿同一请求路径传递。
- 修复：增加可选的 timeout-aware AJAX host callback；运行时把有/无超时的 `java.ajax` 统一送入同一 request dispatch，nested host 存在时传递活动 baseUrl 与原始 callTimeout，未安装 nested host 时保留原有 source host timeout fallback。没有更改生产 nested AJAX 的启用状态。
- 回归源码：扩展跨域递归 AJAX runtime fixture，使内部脚本调用 `java.ajax('/inner', 4321)`，断言递归 host 收到跨域 baseUrl 和 4321ms timeout，外层请求仍无 timeout。未运行测试/编译。
- 边界：仅补齐 timeout overload 的 helper dispatch；生产 composition roots 的 `sourceAjaxHostCall` 仍关闭，PoC-3 六项门禁仍未通过。未运行 Gradle/JUnit/CI/APK/设备/真实书源验证。

### 第三类专属编号 321｜第三阶段 — 嵌套 AnalyzeUrl 递归 java.ajax 继承当前请求 baseUrl

- 日期：2026-12-21；基于 main `250fdc3a7492bcc5f73e66205221abe0fe7aac92`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `AnalyzeUrl.evalJS` 将当前 AnalyzeUrl 实例作为 `java`，其 `baseUrl` 在 URL-option JS 中已由解析后的请求 URL 更新。嵌套脚本再次调用 `java.ajax(relativeUrl)` 时，运行时 helper callback 却捕获外层 `currentRuleBaseUrl`，使递归请求重新相对外层书源地址解析，丢失当前 AnalyzeUrl 请求上下文。
- 修复：在 source-aware Java helper 上下文中以可重入 ThreadLocal 保存嵌套 AnalyzeUrl 的活动 baseUrl；嵌套 JS 求值进入/退出时精确设置并恢复；递归 `java.ajax` 的 host 与 fallback transport 均使用活动 baseUrl。普通根规则的 `java.ajax` 仍回退原始 `currentRuleBaseUrl`，不改变 source 级别请求语义。
- 回归源码：扩展递归 nested AJAX runtime fixture：外层请求的 nested evaluator 切换到跨域 baseUrl 后，内部 `java.ajax('/inner')` 必须把该 baseUrl 传给下一层 host；同时验证递归 evaluator 的 scope 继承与退出恢复。未运行测试/编译。
- 边界：仅修复嵌套 helper 的请求上下文传递；生产 composition roots 的 `sourceAjaxHostCall` 仍关闭，PoC-3 六项门禁仍未通过。未运行 Gradle/JUnit/CI/APK/设备/真实书源验证。

## 当前执行状态（2026-12-22）

- 当前活动记录：第三类第 6 项，记录 455；记录 453 已将生产单章 loader 接入 pinned WebBook.getContentAwait，记录 454 保留原生正文异常分类，记录 455 关闭 native 单章路径绕过 BookHelp token/version fence 的辅助双缓存问题。native 单章只由 WebBook/BookHelp 管理正文缓存；非 native fallback 保留 ChapterContentCache。回归源码已补，NOT RUN。

- 记录 421：AnalyzeRule 与 JsSourceEngine 的 batchContext owner 引用改为 volatile，新增跨线程可见性契约回归；源码已补，NOT RUN。
- 记录 422：SAVE_CONTENT 改为逐监听器安全派发，单个监听器异常不再阻断后续订阅者；EventBus 回归源码已补，NOT RUN。
- 记录 423：跨 Fence 释放先验证令牌身份；readContent 将请求 token 写入与无请求 lease 的维护写入分流，底层 key/version writer 收为 private；回归源码已补，NOT RUN。
- 记录 424：BatchContentContext 的 tokenFactory/tokenReleaser 由同一 owner 管理，生产默认仍使用 BookHelp Fence；回归源码已补，NOT RUN。
- 记录 425：批量章节对象解析同时核对 bookUrl 与本书内 index；跨书同序号对象拒绝，同书 URL 刷新仍按 index 解析；回归源码已补，NOT RUN。
- 记录 426：WebBook 公共批量入口在普通/JS 分派前拒绝跨书、空 URL、卷标题、重复 index 及空书籍身份；回归源码已补，NOT RUN。
- 记录 427：BatchContentContext token factory 在取得任何 request-start lease 前再次校验书籍归属、非空 URL 和非卷正文项；保留重复 index 去重 lease 语义；回归源码已补，NOT RUN。
- 记录 428：WebBook 公共批量入口要求 Book.origin 与 BookSource.bookSourceUrl 精确匹配；回归源码已补，NOT RUN。
- 记录 429：hasContent/getContent/delContent 的文件名快照与文件操作由 withCurrentFileName 同步保护；并发 replace 不得插入其间；回归源码已补，NOT RUN。
- 记录 430：注入章节元数据 DAO 异常，验证正文缓存仍成功提交且可读；Android 回归源码已补，NOT RUN。
- 记录 431：BatchContentContext token factory 在非空批次取得租约前校验 Book/BookSource 身份；覆盖空 source URL、source URL 错配、Book.origin 错配，回归源码已补，NOT RUN。
- 记录 432：BatchContentContext markSaved/isSaved 校验本批次章节身份，外书/未知 index/closed 后迟到标记不再污染 savedIndexes；回归源码已补，NOT RUN。
- 记录 433：补充有效批次成员在 close 后迟到 markSaved 的独立回归，单独锁定 closed guard；源码已补，NOT RUN。
- 记录 434：BatchContentContext 固化 chapters 与 saveTokens 集合快照；外部修改原 MutableList/MutableMap 不再影响批次成员和 token 释放；回归源码已补，NOT RUN。
- 记录 448：进程级唯一 factory/engine，所有生产入口借用；SourceCatalogActivity 登录检查使用已安装 runtime；Search/Detail/TOC/Content 共享 gateway/runtime。宿主 Android instrumentation 与组合根契约源码已添加，NOT RUN。
- 记录 449：SourceLoginUiV2Activity 改为复用应用级登录服务、脚本 runtime 与 source catalog；回归源码已补，NOT RUN。
- 记录 450：在线书源导入改为复用应用级 source catalog；回归源码已补，NOT RUN。
- 记录 451：SourceHelp/SourceConfig 改为复用应用级 source catalog；回归源码已补，NOT RUN。
- 记录 452：确认阅读器单章正文链尚未接入 pinned WebBook.getContentAwait；该开放缺口由记录 453 的生产原生 loader 接线处理，相关源码回归仍 NOT RUN。
- 记录 453：SourceChapterContentService 对生产 native loader 走 WebBook 单章入口；Room 章节按 index + URL 精确匹配，HTML 图片锚点回传并继续走 ContentProcessor；回归源码已补，NOT RUN。
- 当前唯一活动范围：第三类第 6 项——Android 宿主接入与原生 Legado 正文调用链接合；第三类六项固定顺序不变。第 1–5 项已有源码与任务记录，但其回归/验证仍 NOT RUN，不得因未验证而倒退任务顺序。
- 记录 410 已接通批量正文引擎入口：ReadingEngine.batchChapterContent() → SourceReadingEngine → SourceChapterContentService.loadBatch() → BookContentProcessor.processBatch() → 生产 LegadoBookContentProcessor → pinned WebBook.getContentBatchAwait()。普通源与 JS 源分别走 pinned BookContent / JsSourceBook；JS 源批次上限从 JsSourceConfig 的 config.maxBatchSize 解析。
- 记录 411 补齐请求开始 token 登记、缓存清理/目录迁移原子化和成功保存后的 SAVE_CONTENT 事件；记录 412 补齐单章及普通/JS 批量令牌释放、幂等清理和未持久化状态回收。
- 记录 413 统一批次 token 获取、按章节 index 去重并在异常时回滚；记录 414 使释放后的 token 失去读写权限并隔离旧版本缓存读取；记录 415 在 JS mainJs 配置重建后再次校验 source identity。
- 记录 416 隔离正文持久化成功与同步 SAVE_CONTENT 监听器异常，避免监听器故障把已保存章节误报为失败；记录 417 对齐上游空正文语义，在获取 token 前拒绝空字符串，防止创建无文件的缓存映射或发布保存事件。
- 批量仅返回未回存章节，交给既有普通单章正文链兜底；BookHelp 仍是正文缓存唯一 owner。批次限流预约/取消检查位于上下文 try/finally 生命周期内。
- 新增/扩展的回归源码覆盖批量引擎委派、非法章节/重复索引、无批量规则回退、共享 key 并发 lease、异常回滚、请求开始 token、删除后的旧回调拒写、释放后的 token 失权、旧版本读取隔离、SAVE_CONTENT 监听器异常及空正文拒写；全部尚未运行。
- Rhino nested evaluation、source-bound BaseSource 与 host callback 的 PoC-3 六项门禁仍独立维持 NOT VERIFIED / NOT APPROVED；本次批量上下文由普通 AnalyzeRule / JsSourceEngine 的每次调用 owner 直接建立，不把 nullable host capability provider 当作批量 owner。
- 未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；不得把源码/回归存在标记为验证通过。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。

## 第三类第 3 项历史状态（当前活动已进入第 6 项）

- 第三类第 3 项唯一指 Rhino 扩展 API、BaseSource 与 JS 生命周期；绝不指分页迁移。本段仅保留第 3 项实现与遗留门禁的历史状态；当前活动已进入第 6 项，第一/二项验证仍标记 NOT RUN，不得仅因验证未执行而倒退任务顺序。
- 当前实现覆盖真实 BaseSource/source/sourceApi 对象身份、普通源与纯 JS 源的 java 绑定、jsLib/mainJs scope 边界、CookieStore/CacheManager 全局对象、source snapshot/callback 刷新、嵌套 URL/body JS、typed errors、helper ABI、source concurrentRate/putConcurrent/skipRateLimit、文件/归档和资源配额。
- 第 3 项仍未闭合的历史边界包括 PoC-3 六项测试执行与失败修复、生产 nested host 门禁决策、CookieStore Room/SharedPreferences 持久层差异和 WebView 同步、native archive Android read/extract instrumentation fixture（源码已补齐，NOT RUN），以及 deferred/out-of-scope host APIs。记录 373–378 只闭合 nested AnalyzeUrl 的局部上游差异，不等于第三类第 3 项完成。未执行验证的测试继续标记 NOT RUN。

## 第三类六项固定顺序

1. 官方模型与无损序列化。
2. AnalyzeRule / AnalyzeUrl 真实执行。
3. Rhino 扩展 API、BaseSource 与 JS 生命周期。
4. 搜索、详情、目录、正文统一执行链。
5. 批量正文、缓存 token 与持久化。
6. Legado 运行时宿主接入与引擎端到端验收；不包含第一类 Badcat UI 重建，也不包含第二类原生阅读器/分页。

## 第二类：原生阅读器与分页迁移状态（不属于第三类）

原生分页、Canvas、章节排版、字体/CSS、阅读器图片、高亮和阅读状态全部归项目第二类，详见 `02-READER-INDEX.md`。第三类只负责产出章节数据、书源资源引用和引擎缓存；第三类第 4 项的“分页”仅指多页搜索/目录/正文数据抓取。

- 当前阅读器工作仍需按第二类索引逐项闭环：图片/标题图片请求与显示生命周期、ZhLayout 测量/绘制一致性、HighlightSpacing 组合、原生 CSS 支持边界、EPUB/MOBI/PDF/SVG 等本地资源 E2E、阅读器交互与状态接线。
- WebView fallback 保留，不能仅因部分 CSS 或图片功能接入就宣称原生阅读器完成。
- 记录 1684、1757、1760、1771、1805、1808、1819–1821、1846、1886–1900 等已迁入第二类索引，原编号与 NOT RUN 状态保持不变。
- 这些工作不改变第三类六项顺序，不得用于解释“第三类第三阶段”，也不得计入第三类阶段完成状态。

## 执行边界

- 用户说“第三类第三阶段”时，唯一含义是第三类六项中的第 3 项 Rhino/BaseSource/JS 生命周期。
- 用户说“原生分页/阅读器分页”时，进入第二类并查阅 `02-READER-INDEX.md`。
- 原始 APK 和原始本地数据只读；不访问服务器；CI、workflow、APK 构建和验证仍遵守单独授权边界。


## 1709 — Map standalone and inline image tags to one measured UTF-16 placeholder (PHASE 3; SOURCE + ANDROID REGRESSION UPDATED, NOT RUN)

- 日期：2026-12-19；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 4146ff74705fbf393368820f18300adf019a7aff.
- Fixed a concrete coordinate-space defect in LegadoPageChapterBodyLayoutProducer: image matches are located in the original source string, but the pinned layout replaces each complete <img> tag with exactly one UTF-16 placeholder. The producer previously reused raw-source cursors as measured chapter offsets and advanced the layout cursor by the full HTML tag length. This made text/image positions after an image incorrect and caused the producer cursor to disagree with the source/layout map for image-bearing blocks.
- Added a separate transformed layoutCursor: ordinary text advances by its measured UTF-16 length, every inline or standalone image advances by one, and the synthetic block newline advances by one. Source matching still uses the original sourceCursor; image click/source metadata remains unchanged.
- Replaced the standalone-image regression with a two-image case asserting both measured chapter positions, click metadata, source-to-layout conversion, total layout length and producer cursor. Test source UPDATED, NOT EXECUTED; compilation unverified. No Gradle/build/CI/APK/workflow/server/original-app/data action. Existing UI is unchanged.
- Remaining independent-image work is not declared complete: HTML Spanned image spans, title-image orchestration and request-fenced live reader publication remain open.


- **AnalyzeRule/AnalyzeUrl Phase 2 parity audit (2026-12-20, record 1715):** Full function-body comparison against pinned `330e606c` found no new standalone production mismatch beyond recorded transport adaptations. Nested `java.ajax` URL-option scripts/WebView remain an explicit open compatibility gap carried to core Phase 3; removing the gate before same-thread nested Rhino evaluation and re-entrancy/cancellation tests would deadlock or violate scope ownership. No validation was run.

## 第四类：AdBlock / AdMark
- 第四类专属编号 3 已归档原版 AdBlock/AdMark 逆向证据：区分 WAP 搜索结果净化 bundle、WebView URL-pattern/JS 广告过滤、AdMark 标记→report→onDeleteAd 三条链路；当前 app 的 adapter 仅供非 reader WebView 使用，JSBridge transport、issued/report 服务契约与页面 DOM 删除仍未闭合。详见 `docs/task-registers/04-ADBLOCK-ADMARK.md` 与 `docs/badcat-original-purification-evidence.md`。
- PPRule（trans.proto、TransEngine、小说/漫画/视频规则）归第五类，不能合并到第四类。

## 2026-12-28 follow-up｜第二类专属任务 754：释放选区放大镜宿主资源

- 753 已在手柄拖动中按需创建并在手势结束时 dismiss Magnifier；进一步核对永久 host destroy 与普通 View detach 的资源语义，前者需要释放 View 对缓存 Magnifier 的强引用，后者则可能重新挂载，不应清空可复用实例。
- 新增 releaseTextMagnifier：先 dismiss，再将 selectionMagnifier 置 null；onReaderHostDestroyed 使用释放入口，onDetachedFromWindow 继续只 dismiss。
- 扩展 contract 覆盖 ACTION_DOWN、ACTION_POINTER_DOWN、disabled cleanup、ACTION_UP/CANCEL、detach、host destroy 与 dismiss-before-null 顺序。仅静态审查，未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK。旧阅读器主体与 WebView fallback 保留。


## 2026-12-28 follow-up｜第二类专属任务 755：永久销毁时回收选区与触摸追踪状态

- 固定上游 ReadView.onDestroy() 除 dismiss Magnifier 外，还执行 cancelTouchGestures() 与 curPage.cancelSelect()。对照本地 Canvas 的生命周期状态后发现，任务754只释放 Magnifier；host destroy 未清空 selectedTextSelection、START/END handle、UTF-16 anchors、selectionLongPressTriggered、连续滚动拖动态/pointer，也未 recycle VelocityTracker。
- onReaderHostDestroyed 在停止自动翻页、清理 owner/动画、释放 Magnifier 后，显式清空上述选区/手势状态，active pointer 设为 INVALID_POINTER_ID，并按 recycle → null 回收 VelocityTracker。普通 onDetachedFromWindow 不清空这些可复用状态，避免 detach/reattach 破坏正常 View 生命周期。
- 扩展 SourceChapterReadAloudHostContractTest，锁定永久销毁所有状态清理和 VelocityTracker recycle-before-null 顺序。仅静态审查，未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。


## 2026-12-28 follow-up｜第二类专属任务 756：清理待确认高亮双击与按下时刻

- 固定上游 ReadView.onDestroy → cancelTouchGestures → cancelNonPdfGestures → curPage.cancelHighlightTap；本地原生 Canvas 的 highlightTapPolicy 保存第一次双击的目标/坐标/时间，任务755的 host destroy 清理遗漏了该状态。downAt 也被 canStartReplacePreviewGesture 用作活动第一触点资格标记，永久销毁后应清零，避免 Activity/View 重建前残留值被误判为有效触摸。
- onReaderHostDestroyed 新增 highlightTapPolicy.cancel() 与 downAt = 0L；普通 detach/reattach 不清除这两项以外的额外状态，不改变手势正常过程。
- 扩展 SourceChapterReadAloudHostContractTest，锁定 host destroy 的 pending highlight tap cancellation 和 downAt reset。仅静态审查；Gradle/JUnit/Instrumentation/API28/API35/CI 未运行，未构建 APK。旧阅读器主体与 WebView fallback 保留。


## 第二类阅读器迁移补记（793）
- MathML `mfenced` 的自定义括号/分隔符已接入新阅读器 Canvas HTML→Spanned→measured layout 链；超出有界属性范围仍回退 WebView。详见 `docs/task-registers/02-READER-793.md`。源码回归已补，验证 NOT RUN。
