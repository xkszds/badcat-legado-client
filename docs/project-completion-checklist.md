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

# 第五类专属编号 182｜修复扩展覆盖 CI 回归（2027-01-02，待 CI）

- #181 第一层失败根因：听雨章节标题推断把 document.title 的站点尾缀并入章节名，回归期望“第2章”而实际为“第2章 - 听雨中文网”。修复为：H1 含章节号时保留 H1 中完整章节标题；H1 不含章节号时只提取文档标题中的章节编号，避免域名/站点尾缀污染。
- #181 第五类 E2E 编译失败根因：新增 17K 动态目录测试调用 assertEquals，但测试文件未导入；改用已导入的 assertTrue，保持五个不同章节 URL 断言不变。
- #181 首轮 CI：第一层 run 53297751717（1417 项 1 失败）；第五类 run 53297751667 API28 跳过、API35 未完成真实站点测试。#182 新 SHA 重新运行第一层及 API28/API35。
- 不降低正文长度、连续五章、去噪、跨页 XPath、规则持久化或 Canvas handoff 标准；不访问停用服务器/私有 API，不启动第二层八类验收。

- #181 新增听雨中文网 /info/{bookId}/{chapterIndex}.html 章节路由支持及五章真实 WebView 验证，保留既有长度、标题、排噪、XPath 跨页、规则持久化和 Canvas handoff 门槛，待新 SHA CI。
- #180 第一层 run 53295935991（SHA aa489a6a9a26664a9babb367ac219305dd9ea129）失败于一条新增回归断言：测试误把作品详情 /novel/example 当作 NovelStella 章节路径；#181 改为实际章节路径 /example/chapter-one，修正测试预期，不改生产逻辑。
- #180 第五类 run 53295936139：API28 的 7 项 instrumentation 全部通过；API35 的 7 项中 6 项通过（知途、逐浪、好心情、契约测试等），17K 第五章因正文片段包含 Canvas 尚不支持的嵌入控件/不安全链接而被生产安全检查以 UNSUPPORTED_RULE 拒绝，故该样本未持久化规则。不能降低安全门槛或登记该轮 17K 双端通过。
- #181 将 17K 样本改为从真实详情目录动态选取《仙尊重生我妈卖鱼供我复读》第 31–35 章（书号 3688893），不再硬编码可能含嵌入控件的旧章节；测试先通过生产 WebView 解析详情/目录，再依目录链接打开连续五章。安全拒绝逻辑保持不变。
## 2027-01-02｜第五类 #181 扩展听雨中文网数字章节路由（实现记录，待 CI）

- 新增 /info/{bookId}/{chapterIndex}.html 章节路由保守识别，要求章节编号标题、同作品上一章/下一章链接和正文候选共同成立；规则按 bookId 隔离。新增章节标题/作品名推断及分析器回归。
- 新增听雨中文网《经久》第 2–6 章五个连续页面真实 WebView 测试，保留既有正文长度、标题、排噪、XPath 跨页验证、规则持久化和 Canvas handoff 门槛；新 SHA API28/API35 待 CI。
- 修正 #180 NovelStella 作品隔离测试使用的 URL：从作品详情路径改为实际章节路径；只校准测试样本，不更改生产行为。
- 本记录不表示听雨或好心情已通过；不访问停用服务器/私有 API，不启动第二层八类验收。

## 2027-01-02｜第二类 #825 撤回最低 API 提升，恢复 API28

- 用户撤回将最低支持版本提升至 API29 的决定；minSdk 恢复为 28，compileSdk=36、targetSdk=36 不变。
- 第五类 WebView E2E 与第二类 reader instrumentation 矩阵恢复为 API28/API35；API28作为最低支持系统，API35作为较新系统回归。
- #824/#153 的 TextPaint.wordSpacing 兼容修复保留：API28不访问该属性，API29+才使用原生 getter/setter；API29专项测试仍只在API29+运行，API28完整reader/WebView测试不跳过。
- 本条记录的是用户撤回后的当前策略，不代表新 SHA 的 CI 已通过；第二层八类验收未启动。

## 2027-01-02｜第二类 #824 API28 TextPaint wordSpacing 兼容修复（实现记录，非验收结论）

- API28 不存在 `TextPaint.wordSpacing` getter/setter；先前 API26 guard 会在 API28 引发 `NoSuchMethodError`。已将生产测量、绘制、高亮、CSS span 和 paint-state 比较统一改为 API29 门槛，API28 使用默认字距，API29+ 保留原生 CSS 字距。
- 更新源码契约与 API29-only 属性专项 instrumentation；API28 完整 reader/WebView instrumentation 不跳过。`minSdk` 与 API28/API35 验证矩阵不变。
- 新 SHA 的第一层与 WebView E2E 尚待实际结果；本记录不是测试通过结论。

## 2027-01-02｜第五类 #150 Canvas 命名锚点偏移与归档契约校准（实现记录，非验收结论）

- 第一层 #671 在 1883 项 App JVM 测试中有 2 项失败：Canvas 命名锚点相对块分隔正文偏移 1 UTF-16 unit；本地归档源码契约断言使用了旧变量名 `archiveCopyUri`，生产代码实际传递 `temporaryArchiveUri`。
- 解析器现在暂存独占一行的命名锚点，等下一段文本/图片位置确定并完成块分隔换行后记录；尾部锚点映射到正文最终长度。归档契约断言已按真实调用校准，保留安全/持久化断言。
- WebView E2E #19 instrumentation 编译成功，但 API28 APK 安装超时（UTP 360 秒），未执行测试；API35 skipped。该轮不构成 WebView 功能验收。
- 本条源码修改待新 SHA 第一层及 WebView E2E 实际复测；未修改 workflow、未访问停用服务器、未修改原版 APK/DEX/原始数据。

## 2027-01-02｜第五类 #149 PPRule 首段缩进与本地书籍源码契约校准（实现记录，非验收结论）

- 第一层 #670 在 1883 项 App JVM 测试中有 7 项失败。本轮定位并修复 PPRule formatter 对未知自定义标签首段误缩进：现在基于标签剥除前的原始 HTML 决定是否需要 inline 首段缩进。
- 4 项 SourceChapterLocalBookContractTest 失败源于契约断言未跟随当前生产实现：本地目录朗读更新的代码段、归档类型组合表达式、失败清理变量名以及带命名 archiveUri 参数的事务调用。按实际生产调用更新断言，保留事务顺序和安全行为检查。
- 图片 JSON option 测试改为解析 HTML 后检查 src 属性，避免把 HTML 安全属性编码误当成数据丢失。
- Canvas chapter-end document-anchor UTF-16 偏移仍为独立失败，尚未修复。新 SHA 第一层待自动运行；本轮没有本地运行 Gradle/JUnit。
- WebView E2E #18 的 API28 instrumentation 编译成功，API28 step 仍运行，API35 pending；不代表真实 WebView 测试通过。未访问停用服务器/外部小说站点，未修改原版 APK/DEX/原始数据。

## 2027-01-02｜第三类 #379 HTTP body cancellation 所有权竞态修复（实现记录，非验收结论）

- 第一层日志在 body 读取期间取消时出现 Okio `Unbalanced enter/exit`；根因是 cancellation handler 从另一个线程关闭 active Response，与 `response.use` 的读取/关闭竞争。
- 按固定 Legado `OkHttpUtils.Call.await()` 的取消契约，取消时只调用 `Call.cancel()`；Response 仍由 onResponse callback 通过 `use` 关闭。增加异常处理器回归，要求取消时不产生 CompletionHandlerException，并保持底层 socket 断开断言。
- 新增源码与回归后待第一层按精确 SHA 验证；本记录不是测试通过结论。未访问停用服务器、未修改原版 APK/DEX/原始数据。

## 2027-01-02｜第五类 #170 补齐第二处 archiveKey 字面量转义（实现记录，非验收结论）

- #169 后复核发现 finally 清理断言中的第二处 `$archiveKey` 仍会被 Kotlin 解释为变量，现补转义；已检查该测试文件其余 `$` 用法。
- #169 SHA 的第一层运行保留不取消；本提交产生的最新 SHA 将自动触发第一层，结果必须按 SHA 区分。
- 保留全部测试和断言；不代表编译/测试已通过。未访问停用服务器、未修改原版 APK/DEX/原始数据。

## 2027-01-02｜第五类 #169 修复第一层 app JVM 测试编译错误（实现记录，非验收结论）

- 第一层 #657 的 integration-contract 与 Rhino 固定资产校验成功；app JVM test compile 报 7 处测试源码错误：`$it章` 字符串插值、`assertFalse` import 缺失、源码契约的 `${source.name}` / `$archiveKey` 被测试源码自身插值。
- 已修正章节插值、补 import，并转义需匹配的生产源码字符串；保留全部测试与断言，不跳过/屏蔽测试。
- 新提交触发第一层重跑；OkHttp cancellation handler `Unbalanced enter/exit` 仅作为日志中的潜在独立问题跟踪，不是本次 Kotlin 编译失败原因。
- 本记录不是第一层通过结论。未访问停用服务器、未修改原版 APK/DEX/原始数据。

## 2027-01-02｜第五类 #168 修正 TCG workflow YAML 层级（实现记录，非验收结论）

- #167 后的 run #7 在 job 创建前失败且无 jobs；原因是 `env` 插入在 `with` 后，导致 action inputs 错误嵌套。现 API28/35 step 均修正为 `uses` 后 `env`、再独立 `with`。
- `ANDROID_I_WANT_MY_TCG: "yes"` 已与 emulator action 的 `api-level`、`target`、`script` 等 inputs 分离；不改变 API矩阵、instrumentation 命令或断言。
- 旧 #6 仍运行；第一层 #657 的 integration-contract 成功，app JVM unit test 仍运行中。此次提交只更新第五类 workflow 与文档，不触发第一层或第二类手动验收。
- 新 run #8 的 job 创建、TCG emulator boot、API28/35 instrumentation 均待实际 Actions 证据，不计通过。未访问停用服务器、未修改原版 APK/DEX/原始数据。

## 2027-01-02｜第五类 #167 Android Emulator TCG 软件模拟启动修复（实现记录，非验收结论）

- 第五类 WebView run #5 明确因 runner 以 `-accel off` 启动后未设置 `ANDROID_I_WANT_MY_TCG=yes` 而无法创建 emulator-5554，API35 因 API28 前置失败而跳过；不是 PPRule 断言失败。
- 第五类 workflow 的 API28、API35 两个 emulator-runner step 均新增 `ANDROID_I_WANT_MY_TCG: "yes"`，不移除任何 instrumentation、断言、API矩阵或报告上传。
- 同 SHA `e0e4ce1` 第一层 #657 的 `:integration-contract:test` 已成功，`:app:testDebugUnitTest` 仍运行中；第五类 #6 instrumentation 编译成功，API28 step 尚未结束，API35 pending。此次 workflow-only 提交不触发第一层或第二类手动验收；第五类新 run 的排队/启动状态须按新 SHA 核实。
- 本记录不代表 API28/35 WebView instrumentation 或小说站点 App 净化验收通过。未访问停用服务器、未修改原版 APK/DEX/原始数据。

## 2027-01-02｜第二类 #1918 EPUB CSS 资源声明保留（实现记录，非验收结论）

- `EpubFile.getBody()` 现在同时提取 XHTML head 中的 `base[href]`、`link`、`style`，按原顺序投影到正文资源扫描输入；脚本仍被删除。
- 新增 EPUB 专用 `HtmlFormatter.formatKeepImgAndCssResources()`，保留 base/link/style 标记并沿用安全图片处理，其它 HTML 标签仍按既有规则清理。inline style 可进入现有 Canvas CSS resolver；活动 stylesheet link 不再被静默丢弃，而是进入 #1917 的 fail-closed 边界。
- 新增 formatter JVM 回归与 EPUB runtime instrumentation fixture 断言，均未运行。Kotlin/JUnit、Gradle、Android instrumentation/API28/API35、CI、APK NOT RUN。
- 外链 CSS 归档读取、递归 `@import`、`@font-face` 字体二进制加载仍未实现；不宣称 EPUB CSS/fonts 完整支持。未访问服务器/外部小说网站，未修改 workflow、原版 APK/DEX/原始数据。

## 2027-01-02｜第五类 #159 25个中文小说网站公开页面结构预检（非App验收）

- 人工抽样20个主要中文小说站与5个小型/独立中文站；仅手动打开页面，不运行自动探索器或批量爬虫。历史英文/葡语样本不再计入中文样本。
- 主要站20个中13个首页文本可读、7个未取得可读首页文本；5个小站中4个首页/目录可读，有毒小说作品页不可访问。逐浪、毛豆、听雨、知途、浮光取得不同章节页面结构观察；溪马同篇分页、吾爱字书作者注记、七猫推荐混入、SFACG章节不可访问作为风险样本。
- 外部网页文本视图不是应用 WebView 原始 DOM。未运行 BadcatWapRuleCandidateAnalyzer、未验证自动 PPRule 生成/持久化、阅读时净化或 Canvas 正文。App级站点通过数为0。
- Kotlin/JUnit、Gradle、Android instrumentation/API28/API35、真实 Android WebView、CI、APK NOT RUN；未访问停用服务器、未修改生产代码或 workflow。

# 第五类专属编号158｜本地书籍导入、Canvas 阅读与文件重定位（进行中，2027-01-02）

- 本地目录或章节读取失败时，阅读器提供“重新选择文件”确认入口，并按原 bookUrl 打开 SAF 选择器；书架继续执行原文件名和目录身份校验，不自动将权限或解析错误归类为文件丢失。源码契约已添加，未运行。

- 本地导入现将 Book/BookChapter 写入与持久 URI 映射置于同一 Room 事务失败边界；映射失败时回滚新书及目录或恢复既有书籍目录，并恢复此前持久 URI。新增新书/旧书两条 Android instrumentation 回归与源码契约，均未运行。Room 与 SharedPreferences 不是同一事务存储，不能宣称跨进程崩溃具备分布式原子性。

- 重复导入/归档重导入先验证原目录身份，比较章节数量、URL、标题、卷标及字节范围；归档重导入在临时副本解析并验证后才原子替换持久文件，避免旧目录绑定新内容。新增 instrumentation，未运行。

- 压缩包重导入先从 app-private staging AtomicFile 解压，校验全部既有书籍目录后才替换持久 archive 副本；失败预检保留旧恢复备份，SAF grant 在最终持久副本发布后释放。多条目逐项报告成功数和失败原因。

- 本地导入在 Room 事务内检查全局 name+author 唯一身份，若不同 bookUrl 已存在同名同作者书籍则拒绝导入，防止 DAO REPLACE 级联删除原目录/阅读进度；新增 Android instrumentation，未运行。

- 压缩包导入将 Book origin/type、Book/BookChapter、持久本地 URI 与 archive URI 映射放在同一 Room 事务失败边界；映射失败回滚书籍/目录并恢复原本地 URI 与归档 URI。新增新书/既有书籍 Android instrumentation 与源码契约，均未运行；Room/SharedPreferences 跨介质崩溃原子性仍不保证。

- EPUB 图片资源路径现通过统一解码函数保留字面 +，同时正确解码 %2B 与 %20；新增 JVM 单元回归源码，未运行。UMD getImage() 当前明确返回 null，UMD 数据模型仅暴露封面数据，不能宣称支持章节内嵌图片；MOBI KF6/KF8 有资源 href 读取实现，但仍需 Canvas 实际格式验证。#158 继续保持进行中。

- 第二类专属编号 #1914：本地目录/正文复用现有 Canvas reader pipeline；不恢复正文 WebView fallback。源码调用链已接通，编译与设备验收未运行。详情见 `docs/task-registers/02-READER-1914.md`。
- 第二类专属编号 #1916（承接 #1914）：本地图片锚点与资源读取进入 Canvas；PDF 页码直达原生 PdfRenderer Bitmap resolver；本地 EPUB/MOBI/AZW/AZW3 图片使用 book-scoped resolver；UMD 分派不再落入网络路径，但格式 API 无正文图片读取接口，正文内嵌图仍不支持；预览/刷新/保存统一解析资源 URL，不查询在线书源；图片安全 alt/title/尺寸/style 属性保留，事件和未知 data 属性剥离。inline SVG/MathML 按 #140 fail-closed。新增源码契约，未运行。字体/特殊资源及格式端到端验收仍未闭合，详情见 `docs/task-registers/02-READER-1916.md`.
- 新增 `LocalBookShelfActivity`：通过 SAF `ACTION_OPEN_DOCUMENT` 支持多文件导入，支持 TXT/EPUB/PDF/MOBI/AZW/AZW3/UMD 及 ZIP/RAR/7Z 中的小说文件；请求并持久化 URI 读取授权，使用 content URI 作为稳定 `bookUrl`，解析章节后写入现有 `appDb.bookDao` 与 `bookChapterDao`。
- `MyActivity` 增加“本地书籍”入口；本地书架列出已有 `Book.isLocal` 记录，并进入现有 `SourceBookActivity`。`SourceBookActivity` 增加 localTag 目录加载分支，优先复用已保存目录，缺失时调用 `LocalBook.getChapterList` 并保存。
- 本轮已完成导入/书架/目录入口接线，并将本地目录与正文接入现有 `SourceChapterActivity` Canvas 阅读链，使用 `BookHelp.getContent` 与 `ContentProcessor`；书架支持重新选择同格式文件，严格校验章节身份、标题、序号、卷标及字节范围一致后，才写入 SHA-256(bookUrl) 键控的持久 URI 映射。`bookUrl`、已存目录、进度与书签身份不变；目录不一致时拒绝替换。压缩包导入会将归档和解压书籍复制到应用私有持久目录，按 bookUrl 记录归档 URI，缺失文件时可从归档唯一恢复；重复 basename 拒绝导入。图片/资源端到端仍未闭合。
- 重新选择文件的持久化顺序已调整：先成功更新现有 Book DAO，再提交 SHA-256(bookUrl) 键控的 URI 映射；DAO 更新失败时保留原持久映射，并清除本次临时 runtime URI cache，避免失败提示与实际文件位置切换不一致。
- SAF 授权生命周期已补：失败的导入/重新选择只释放本次新取得的 READ grant，已有授权不释放；ZIP/RAR/7Z 源授权在归档私有副本原子发布后释放。新增 JVM lease 回归源码。
- 重复导入映射已补：`importOne()` 在 Book/BookChapter DAO 提交成功后持久化本次 URI，避免旧 reselect 映射在重启后覆盖本次成功导入；新增源码契约回归源码。
- 新增持久 URI 映射、归档 URI、私有恢复及 SAF 授权 lease 回归源码；未运行 Kotlin/JUnit、Gradle、Android instrumentation、API 28/35 或真实 SAF provider；未触发 CI、未修改 workflow、未构建 APK；未访问服务器，未修改原版 APK/DEX/原始数据。

## 2027-01-02｜第二类 #1917 本地书籍进入共享 Canvas 布局（实现记录）

- 本地书籍没有持久 BookSource；布局模型现根据已校验的 `bookUrl + origin` 构造内存 disabled BookSource envelope，不查询在线书源目录。阅读评论不调用 source JS；本地 CSS 只接受 inline 安全子集，链接样式表、`@import` 和 `@font-face` 暂时 fail-closed，避免错误走网络 AnalyzeUrl。新增 JVM 回归源码，未运行。此项不代表 EPUB 外链 CSS/字体资源已支持。

## 2027-01-02｜第五类 #158 归档恢复解压目录隔离（实现记录）

- 本地归档恢复不再复用按压缩包文件名共享的默认 `ArchiveTemp`。每次恢复使用独立 cache staging 目录，避免不同同名归档或并发恢复共用解压文件；成功、失败和取消路径均清理本次目录。固定上游 `ArchiveUtils` 的通用默认行为保持不变。

## 2027-01-02｜第五类 #158 重复导入的持久 URI 映射提交（实现记录，非验收结论）

- 复核普通重复导入路径发现：`importOne()` 会更新 Book/BookChapter DAO 和 runtime URI cache，但未更新 SHA-256(bookUrl) 持久映射。若同一书籍先经“重新选择文件”将映射指向替代文件，再重新导入原 content URI，当前会话使用原 URI，重启后却仍使用旧替代映射。
- 修复：`importOne()` 仅在 Book/BookChapter DAO 成功提交后调用 `book.persistLocalUri(uri)`，再保留本次 SAF READ grant；DAO 失败时不会切换持久映射，异常路径仍清除 runtime URI cache 并按 lease 释放本轮新授权。
- 新增源码契约回归，锁定 URI 映射提交位于新增/替换 DAO 写入之后、grant retain 之前。测试未运行；不改变测试、构建或设备验收状态。

## 2027-01-02｜第五类 #158 SAF 持久授权失败回滚（实现记录，非验收结论）

- SAF 读取授权由 lease 管理：操作失败只释放本轮新取得的 READ grant，不释放原先已存在的 grant；成功完成书籍 DAO 与 URI 映射提交后保留。
- ZIP/RAR/7Z 原始归档先复制到 app-private AtomicFile staging 并从 staging 解压；所有既有书籍目录预检通过后发布最终持久 archive 副本，再释放原始 SAF Provider grant。后续恢复只依赖持久私有文件。
- 新增 JVM lease 回归源码。Kotlin/JUnit、Gradle、Android instrumentation、API 28/35 与真实 SAF Provider 均未运行；不触发 CI、不修改 workflow、不构建 APK。

# 第五类专属编号158｜本地书籍 URI 失效分类与迟到文件重新发现补充（2027-01-02）

- 继续审查 #158 的实际 URI 探测调用链，并对照固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的 `Book.getLocalUri`、`Uri.inputStream` 与 `LocalBook.getBookInputStream`。发现 fork 的 `getLocalUri` 快速探测直接使用 `.getOrNull()`，会把 SAF `SecurityException`、取消及 Provider 临时 I/O 故障一并当成 URI 不存在，随后按非唯一文件名回退；这可能把另一本同名书误关联。
- 修复为仅在明确文件缺失时进入配置目录唯一匹配；权限撤销、取消和其他 Provider 故障原样传播。content URI 的空 InputStream / 空 PFD 显式转换为 `FileNotFoundException`，不再以 NPE 模糊表示缺失。未找到替代文件时不缓存旧 URI，后续调用仍可重新扫描并发现迟到/移动文件。
- 增加 instrumentation 回归源码覆盖权限/取消/Provider 错误分类及旧 URI 未缓存后的迟到文件重新发现；与此前 #158 的 PFD 重新定位、压缩包歧义和失败正文缓存回归合并追踪。此条为实现记录，不是测试通过或运行时验收结论。

---

# 第五类专属编号132｜XPath 非元素结果 HTML 投影转义（2027-01-01）

- 修复 WAP 正文 XPath 选中 text()/标量时，原始 asString() 被后续 Jsoup fragment parser 当作 HTML 再解析的注入/误呈现风险：非 Element 结果先以 TextNode 序列化转义；Element 仍输出 outerHtml。
- 新增 text() 与 XPath 字符串标量回归源码，覆盖 HTML 外观正文不被转成真实 img/script 元素；不改变纯文本提取、身份标量提取、元素正文图片/链接路径及 Legado JS/raw-response 独立链。
- 仅静态源码审查；Kotlin/JUnit、Gradle、Android/WebView 未运行，不改变运行时验收状态。未触发 CI、未修改 workflow、未访问服务器/外部站点、未修改原版 APK/DEX/原始数据。

---
# 第五类专属编号129｜高危险章节结构误判防护（2027-01-01）

- 多章节标题检测已覆盖 p/h1-h6，h4/h6 混合标题触发拒绝，单个 h6 标题仍可保留。
- 重复正文去重仅在同一父容器中连续直接子段落范围内比较；不跨 section、不同容器、aside 或其他非段落 DOM 节点拼接，降低误删正文风险。
- 新增相应回归源码；未运行 Kotlin/JUnit、Gradle、Android/WebView，不改变运行时验收状态。

---

# 第五类专属编号128｜必读清单与当前净化状态同步核对（2027-01-01）

- 基于 main `f2e861ae3576e3a54b8fbae6963a45da454e83f4`。已按 AGENTS 快速读取要求核对项目指令、五大类边界、第五类任务登记、quick-start、原版净化证据及当前 evaluator/回归源码。
- #127 的跨内联节点水印匹配现已由 HTML 块级边界隔离，包含 section/article/blockquote、h1-h6、列表和表格结构；未取得可靠章节身份/真实 DOM 证据的语义混杂不作猜测性删段。
- 核对 Web/WAP 当前 DOM 与 Legado JS/raw-response 为两条独立净化链；仅用户主动打开页面后处理当前 DOM；不恢复自动探索、不访问停用服务器或外部小说站、不绕过登录/VIP、不修改原版 APK/DEX/原始数据。
- quick-start 的主线基线与验证源码范围此前落后于 #127，已同步；本条只登记源码/文档审查，不改变任何测试、构建或运行时验收状态。

---

# 第五类专属编号123｜三类高风险章节结构 fail-closed 与去重净化（2027-01-01）

- 基于 main `db3cd02b117ea7719d1c407dfe027d94882bef17`。黑岩重复预览/登录截断、笔趣阁同章分页/混杂片段、纵横反复制水印/VIP截断的共性风险已纳入安全提取器。
- 长连续重复段落块按受限阈值去重；后一次块若有额外正文续段，则保留后一次并删除早期预览。登录/VIP/看全文截断和 `(1/n)` 同章分页拒绝交付，防止不完整章节进入 Canvas。已观察到的纵横水印文本在 HTML 投影前移除。
- 同章分页目前 fail-closed，不发明网络请求、不抓下一章冒充续页；需另行恢复真实分页请求上下文后才能支持自动拼页。普通小说中的重复短语不全局删除。
- 增加 evaluator 回归源码覆盖上述三类结构；测试未编译/运行，Gradle/Android/WebView 未验证。未触发 CI、未修改 workflow、未访问服务器/外部网站、未修改原版 APK/DEX/原始数据。提交使用 `[skip ci]`。本记录仅登记实现，不改变验证状态。

---
# 第五类专属编号122｜恢复 JS 原始 HTML 正文的 nextChapterUrl 规则上下文（2027-01-01）

- 基于 main `d3d6ccbdfb33c97edb60118779b641371b0ffb2d`。单章 JS `getContentResponse` 虽收到 `nextChapterUrl`，类型化 raw HTML 分支交由 `BookContent.analyzeJsRawNovelContent` 后却未将该值写入 `AnalyzeRule`，使依赖 `nextChapterUrl` 的 `ContentRule.replaceRegex` / `title` JS 规则缺少普通 Legado HTML 正文路径提供的上下文。
- 对照固定上游 `330e606c4d57e08adc056ff8ab7a4132c784da9`：普通正文路径在参数为空时按章节 index+1、再第0章回退，并调用 `setNextChapterUrl`。类型化 raw HTML 路径现采用相同回退语义；单章显式传递调用参数，批量逐章从 Room 目录回退。
- 新增生产源码契约回归，覆盖参数传递、fallback 顺序和 AnalyzeRule binding。测试源码已更新但尚未编译/运行；Gradle/JUnit、Android/WebView 端到端均 NOT RUN。
- 未触发 CI、未修改 workflow、未访问服务器/外部网站、未修改原版 APK/DEX/原始数据。提交使用 `[skip ci]`。本记录仅登记实现，不修改验证状态。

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

- 基于 main `f931f8a1c278a36df62eb83b10e30d8860024801`。用户主动打开网页后才检查当前 DOM；20+5 网站仅为外部验证样本，不是 App 种子。Web/WAP 与 Legado JS/raw-response 链保持独立。
- 编号107复核发现 ViewModel 缺少候选分析器 import；页面捕获无条件继承 selected.detailUrl，并在 selected 不匹配时阻止显式章节 URL，造成直达章节路径不可达/误绑定。
- 现改为：仅精确匹配 selected target/detail URL 才复用其详情会话；已知目录章节按会话 URL 精确关联；显式章节 URL 可通过捕获门禁，其余情况使用章节 URL 自身作为独立会话 key。只有同 Host 时才使用所选作品名/作者作兜底，跨 Host 不继承旧选书身份。
- 新增生产链源码契约，锁定上述门禁、独立会话及身份兜底。测试/Gradle/Android 构建/真实 WebView→PPRule→Canvas 未运行；不触发 CI、不访问停用服务器/外部网站、不修改原版 APK/DEX/原始数据/workflow。
- 下一编号109：核对直达章节跨页候选学习和单章节 Canvas 生命周期，继续保持真实设备验收与源码检查分开。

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

# 第五类专属编号102｜第二次第一层 CI 编译阻塞修复记录（2027-01-01）

- 第一层运行 #650（commit 8d83505）已通过 integration-contract 主源码编译，但在 compileTestKotlin 阶段失败，app JVM 测试仍未开始。
- 失败点为 BadcatWapRuleCandidateAnalyzerTest.kt 的字符串模板“第$"+"it章”：Kotlin 将其解析为未定义标识符 it章。本次改为显式模板表达式“第${it}章”。
- 上一次修正的候选分析器换行/回车字符字面量已通过主源码编译；本次只修复测试源码中的模板歧义。提交后再运行一次第一层唯一 workflow，仍不启动第二层或网站外部访问。

---

# 第五类专属编号102｜第一层 CI 编译阻塞修复记录（2027-01-01）

- 首次第一层运行 #649（commit d2312a1）在 integration-contract 的 Kotlin 编译阶段失败，尚未运行 app JVM 单元测试。
- 失败点是既有 BadcatWapRuleCandidateAnalyzer.kt 将换行/回车字符写成了双重转义字符字面量，Kotlin 报 Unsupported escape sequence；本次修正为合法的 '
' / '\\r' 字符转义。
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

# 2026-12-31｜第五类专属编号90：WAP 目录与正文 XPath 自动发现、双页验证和本地覆盖

- 修复编号89 XPath 模板插值与导航标记处理；Host 归一化与 PPRule 目录边界一致，支持 IDN，拒绝凭据和非法端口。
- 新增详情页目录链接候选分析和跨两页验证；原有正文候选也限制节点/候选分析预算。
- 新增 app 私有规则覆盖层：正文规则由两个不同章节页验证，目录规则由两个不同详情页验证后才激活；只存规则元数据和样本 URL，不保存原始 DOM。失效规则可清除并重新学习；限制 XPath/样本/DOM/候选分析资源预算。
- WAP 生产链优先静态 PPRule；静态目录无结果时才用已验证目录覆盖，静态正文提取失败时才尝试已验证/新学习正文规则。Legado JS/raw-response 链路保持独立。
- 回归测试源码已新增，全部 NOT RUN；本编号不启动 CI，待功能继续完善后统一验证。未执行 API28/API35/Room API35、构建/APK/设备验收。
- 书名沿用静态规则或 WAP 桥接书名；作者优先静态规则、缺失时使用桥接作者。独立书名/作者 XPath 候选仍未实现；真实 WebView→Canvas 端到端验收仍未完成。不得标记第五类自动规则生成全量闭合。未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据或 workflow。

---

# 2026-12-31｜第五类专属编号64：段落重排算法传播请求取消

- `ContentProcessor.getContent()` 现在把当前请求 Job 传入 `ContentHelp.reSegment()`；请求取消贯穿字典匹配、引号扫描、段落重建、标点索引和对话切分等真实正文格式化路径。
- 段落算法的预处理、二次分段、清理 Regex 与字典 Pattern matcher 使用共享取消感知字符序列；所有内部扫描循环均检查请求 Job。无 Job 的原有调用保留默认行为，未更改 Legado 的段落重排与随机切分算法。
- 新增预取消单元回归源码并扩展生产 contract，锁定 ContentProcessor → ContentHelp 的 Job 传递、取消感知 Regex helper 和扫描 helper。

---

# 2026-12-31｜第五类专属编号63：重复标题第二次匹配传递请求取消

- 修复 `ContentProcessor.getContent()` 的第二次重复标题正则匹配遗漏请求 Job：当首次标题匹配未命中并生成替换标题后，第二次 matcher 现在同样接收 parent Job，使用取消感知字符序列；避免请求在标题生成后取消时仍执行不可中断的长匹配。
- 扩展生产 contract 回归源码，断言两处 `sameTitleLineMatcher(mContent, name, title)` 调用都传递 parent Job，且不存在未传 Job 的调用。测试源码 NOT RUN；固定 Legado 上游 matcher 无 Job 参数，本项仅增强 Badcat 请求生命周期，不改变匹配语义。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/构建/CI/APK/设备验收；未修改 workflow，未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据。

---

# 2026-12-31｜第五类专属编号62：Legado 同步正文格式化全阶段传播请求取消

- 修复同步 `ContentProcessor.getContent()` 在无替换规则、简繁转换异常、特殊 HTML、逐行清理及段落构建等路径中取消检查不完整的问题；简繁转换显式重抛 `CancellationException`，并在处理入口、阶段边界、规则循环、标题追加及返回前检查请求 Job。
- 标题匹配、特殊 HTML 正则、逐行清理和段落处理改用取消感知字符序列；`BookChapter.getDisplayTitle()` 同步检查请求 Job。JS 超时预算计算及标题/正文超时分支在禁用规则前先检查父 Job，确保请求取消优先于超时副作用。
- 新增预取消标题 matcher/段落处理单元测试及生产 contract 回归源码，覆盖取消检查点、取消重抛和段落调用链；测试源码 NOT RUN。固定上游同步格式化不携带请求 Job，本项只增强 Badcat 已有 Job 的生产调用。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/构建/CI/APK/设备验收；未修改 workflow，未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据。

---

# 2026-12-31｜第五类专属编号61：Legado 章节标题与正文 ReplaceRule 取消信号向上游传播

- 修复 `ContentProcessor` 正文替换、去重标题异常边界及 `BookChapter.getDisplayTitle()` 标题替换吞掉 `CancellationException` 的问题；现在均原样重抛；原生阅读生产调用链将当前请求 Job 传入同步兼容替换桥接，使 Rhino suspend evaluator 和 deadline-aware regex 匹配均能响应父请求取消，取消不再被降级为旧标题或普通规则结果。
- Regex/JS 超时仍由独立分支处理：禁用超时规则并保留最后一次成功正文；不改变正常 ReplaceRule 顺序、作用域、JS helper 或缓存 token。
- 新增异常对象身份单元测试、同步 JS/regex 桥接父 Job 取消测试和生产 contract 接线断言，覆盖标题与正文路径；测试源码 NOT RUN。固定 Legado 上游同处仍保留旧吞取消行为，本项为应用层结构化取消修复。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/构建/CI/APK/设备验收；未修改 workflow，未访问停用服务器/外部网页，未修改原版 APK/DEX/原始数据。

---

# 2026-12-31｜第五类专属编号60：原版 PC/WAP URL 转换与 Referer 字段调用点审计

- 对用户 Library 中只读 DEX ZIP（SHA-256 `f747fa1c684ef568e3da1d857dbebdcbb7687e2db4c58a4390282948f5681d10`）进行六份业务 DEX 方法/调用点扫描。
- `trans2PcList` 的唯一直接调用点是搜索包 helper；`trans2WapContent` 未发现静态调用点；小说 `transList/transContent` 不调用这些 URL 转换方法。PC2WAP 的已见其他调用位于漫画分支。
- `getIsNotUseReferer` 仅见于原版 reader control 规则加载/Host 集合流程；原版 1,425 条小说规则全部为 false。当前 Badcat 网页小说链与 Legado raw-HTML PPRule 链均不应据字段名臆造 URL 改写或关闭 Referer。
- 本条只读证据审计，无生产代码/测试改动；Gradle/JUnit/Robolectric/Instrumentation/API28/API35/构建/CI/APK/设备验收均 NOT RUN。未访问停用服务器/外部网站，未修改原版 APK/DEX/原始数据或 workflow。

---

# 2026-12-31｜第五类专属编号59：按原版小说静态 pageRule 语义关闭 WAP Canvas 阅读链兼容性阻塞

- 复核 WAP 搜索到 Canvas 的生产链：目标 Host 上下文、详情/目录 PPRule、章节 allowlist/原生请求、最终 Host 选择、静态正文提取、图片请求上下文、Canvas 投影、相邻章节导航、链接和文档锚点。
- 原版 DEX 证据确认小说 `transList/transContent` 只处理当前响应的静态 `pageRule`；没有小说 `nextPageRule/pageJs/pageJsForSingleHtml` 消费者。故多响应分页是未来扩展，不是 Badcat 1.5.0.5 小说兼容门槛；不得臆造分页行为。
- 修正第五类编号17的状态：已恢复的原版静态小说 WAP→Canvas 链不再因未证实的多页语义标为未闭合。漫画/视频仍不在本轮范围；Legado 书源路径仍独立。
- 本条只修正证据与任务范围登记，不新增生产代码；回归源码、构建、CI、API28/API35、APK、设备及真实站点验收均 NOT RUN。

---

# 2026-12-31｜第五类专属编号58：ReplaceRule 正则超时后保留章节正文

- 修复 Legado ContentProcessor 超时分支将规则名/异常堆栈写入章节正文的问题；超时规则仍禁用并持久化，保留当前规则执行前最后一次成功正文，错误仅写日志。
- 新增超时恢复 helper 单元测试及生产 contract 回归源码，覆盖正文不变、禁用回调一次、生产分支确实使用 helper 且不把规则名/堆栈写入正文。测试源码 NOT RUN；未执行 Gradle/JUnit、构建、CI、API28/API35、APK 或设备验收。

---

# 2026-12-31｜第五类专属编号57：拒绝 JS typed 最终 URL 的多重尾随点与空标签

- 缺口：离线 PPRule 目录已在编号57修复为只移除一个可选 DNS 根点，但 JS typed 最终 URL 校验仍用 `trimEnd('.')`，会折叠连续尾随点，导致两条入口的 Host 边界不一致。
- 修复：JS typed 单章/批量共用的最终 URL 校验仅剥离一个根点；若剥离后仍以点结尾则拒绝。单根点继续保留在规范化 URL 中，内部空标签仍由 IDNA STD3 拒绝；IPv6 literal 分支不变。
- 回归源码：保留单章连续尾点/内部空标签拒绝断言；补充批量 typed 对连续尾点/内部空标签 fail closed 断言。测试源码已补，NOT RUN。
- 未运行 Gradle/JUnit/Robolectric/Instrumentation/API28/API35/CI/构建/APK/设备验收；未修改 workflow；未访问停用服务器或外部网页；未修改原版 APK/DEX/原始数据。

---

# 2026-12-31｜第五类专属编号56：JS typed 最终 URL 对 ASCII 与 IDN DNS Host 统一执行目录边界校验

- 修复 ASCII DNS Host 绕过 253 字符/IDNA STD3 门禁的问题；统一 typed 单章/批量入口与离线目录的 DNS Host 规范化边界，保留 IPv6 literal 独立处理。
- 新增 ASCII 253/254 字符、根点、STD3、IPv6/zone id 与批量 envelope 回归源码，NOT RUN。未执行测试、构建、CI、API28/API35、APK或设备验收。

---

# 2026-12-31｜第五类专属编号55：JS 类型化原始响应 IDN Host 长度与离线目录限制一致

- IDN Host 经 IDNA ASCII 转换后，按离线 PPRule 目录的 DNS Host 规则限制为最多253字符（末尾根点不计入）；保留响应 URL 的原始根点表示。
- 超长 IDN Host 在 typed 单章/批量响应共同入口拒绝；新增合法边界与超长域名回归源码，NOT RUN。未执行测试、构建、CI、API28/API35、APK或设备验收。

---

# 2026-12-31｜第五类专属编号54：JS 类型化原始响应支持国际化 Host 最终 URL

- JS typed raw-HTML 单章/批量最终 URL 支持 Unicode IDN Host；使用 IDNA STD3 转为 ASCII 后重新解析完整 URL，保留路径/查询/片段并执行端口范围校验，传播请求取消。
- 新增单章 JSON、批量 JSON、Rhino Scriptable、非法端口和预取消回归源码；NOT RUN。未执行测试、构建、CI、API28/API35、APK或设备验收。

---

# 2026-12-31｜第五类专属编号53：统一 JS 原始 HTML 单章与批量正文替换语义

- JS typed raw-HTML 单章与批量路径统一通过 PPRule 后的 Legado ReplaceRule analyzer；typed saver 不重复替换，legacy `cacheContent(String)` 路径保留原替换语义。
- 新增生产调用链 contract 回归源码；NOT RUN。未执行测试、构建、CI、API28/API35、APK或设备验收。

---

# 2026-12-31｜第五类专属编号52：JS 类型化批量原始响应 JSON 流式限额

- JS 书源显式 JSON 字符串的单章/批量 raw-HTML envelope 改用取消感知 JsonReader 流式读取，按 allowlist 提取字段并跳过未知值，不再构造完整 Gson JsonObject/JsonArray。
- 批量响应逐项解析，在读取第257个章节对象前拒绝；章节唯一性、bookUrl、HTML 单项/累计长度及最终 URL 检查保持在原有边界。旧 getContentBatch/cacheContent(String) ABI、Rhino Scriptable typed 路径、WAP 独立链不变。
- 新增超 256 项批量 JSON 回归源码；第五类登记簿和 quick-start 已同步至编号52、下一编号53。

---

# 2026-12-31｜第五类专属编号51：目录 Host 数量统计避免无用规则深拷贝

- 缺口：应用启动日志通过 `catalog.items.size` 获取 Host 数量；`items` 为保护不可变快照会深拷贝全部目录条目、嵌套规则和未知字段 ByteArray。启动仅需计数，却额外分配整份规则快照。
- 修复：目录增加只读 `itemCount` 元数据属性，直接返回内部不可变目录的条目数；`BadcatApplication` 启动日志改用该属性，不再为计数创建防御性快照。原 `items` getter 的深拷贝/只读契约保持不变。
- 新增 contract 回归源码：使用两条合成 Host 断言 `itemCount` 与公开快照条目数一致。未运行测试、构建或 CI。
- 本项只优化离线目录元数据读取，不改变 Host 匹配、规则内容、缓存生命周期或两条小说净化链路；不访问停用服务器，不接入漫画/视频。未运行 API28/API35、APK 或设备验收；未修改 workflow、原版 APK/DEX/原始数据。

---

# 2026-12-31｜第五类专属编号50：PPRule Host 选择与规则快照复制传播协程取消

- 缺口：编号49使 protobuf 解码、目录快照深拷贝和 Host 索引构建支持请求取消，但生产每次详情/目录/正文调用的 `selectForUrl()` 仍无请求上下文；其 IDN/URI 归一化和嵌套未知字段 ByteArray 防御性复制无法及时响应取消，可能在请求已失效后继续复制规则对象。
- 修复：`selectForUrl` 增加可选 CoroutineContext（默认空上下文，兼容现有同步调用），在 URL 归一化、URI/IDN 处理、歧义结果和规则深拷贝边界检查取消；规则及未知字段复制使用所属请求上下文。Host 查找输入限制为16 Ki字符，超限按 INVALID_SOURCE 拒绝，避免超大字符串进入 URI/IDN 解析。
- 生产接线：普通 Legado 详情、目录、正文和 JS typed raw-HTML 正文，以及 WAP 详情、目录章节和 Canvas 章节加载均传递各自 currentCoroutineContext；两条小说链路仍保持独立。同步更新生产调用链 contract 断言。
- 新增 contract 回归源码：超长 URL 在 URI 解析前拒绝；构造嵌套未知字段并在规则防御性复制期间取消，断言 CancellationException 原样传播。未运行测试、构建或 CI。
- 不改变精确 Host 匹配、重复 Host fail closed、原始规则字段/未知字段语义或小说静态 pageRule 语义；不访问停用服务器，不接入漫画/视频。未运行 API28/API35、APK 或设备验收；未修改 workflow、原版 APK/DEX/原始数据。

---

# 2026-12-31｜第五类专属编号49：PPRule protobuf 解码与目录构建传播协程取消

- 缺口：编号47已让 Brotli 读取/解压响应取消，但 PPRule protobuf 字段扫描、嵌套 group 跳过、UTF-8 字符串解码仍是无上下文同步循环；通用异常捕获会把 CancellationException 转成 PARSE。其后的目录深拷贝和 Host 索引构建也没有取消边界。
- 修复：为 response/rule decoder、嵌套字段读取、group 遍历和字符串解码增加可选 CoroutineContext（默认空上下文，兼容旧调用）；在字段扫描/解析和目录复制、索引构建处检查 Job，显式传播取消。目录 Store 将请求上下文传入 catalog decode；原有 wire 字段、未知字段保留、尺寸/字段预算、Host 匹配与错误分类保持不变。
- 新增 contract 回归源码：在 protobuf 字段遍历期间触发取消，要求 CancellationException 原样传播；未运行测试。
- 本项只补齐离线 PPRule 资产解码后的同步 CPU 遍历取消边界，不改变两条小说净化链路或原版规则语义；不访问停用服务器，不接入漫画/视频。未运行构建、CI、API28/API35、APK 或设备验收；未修改 workflow、原版 APK/DEX/原始数据。

---

# 2026-12-31｜第五类专属编号48：WAP 搜索 bundle 冷加载互斥支持协程取消

- 缺口：PPRule 目录 Store 已在编号46改用可取消 `Mutex.withLock`，但 WAP 搜索 bundle Store 仍以 `synchronized` 等待冷缓存加载。多个请求并发首次加载时，等待者会阻塞 IO worker，且不能及时响应所属协程取消。
- 修复：WAP bundle Store 改用 `Mutex.withLock`；保留 `@Volatile` 缓存快速命中、锁内二次检查、仅成功结果缓存、失败后可重试，以及原有资产校验/错误分类。
- 新增 Robolectric 回归源码：持有冷加载互斥锁后启动加载等待者并取消，要求取消等待在时限内结束；测试通过反射隔离并恢复单例缓存状态。未运行测试、构建或 CI。
- 不改变网页搜索/WAP 与 Legado 书源两条小说净化链路，不访问停用服务器，不接入漫画/视频；未修改 workflow、原版 APK/DEX/原始数据。

---

# 2026-12-31｜第五类专属编号47：离线 PPRule Brotli 解码传播协程取消

- 解码器接受请求 CoroutineContext，在压缩输入/解压分块和摘要边界检查取消，并显式重抛 CancellationException。
- Legado 目录与 WAP bundle Store 传递各自请求上下文；新增预取消、读取中取消及输入流关闭回归源码。未运行测试、构建或 CI。

---

# 2026-12-31｜第五类专属编号46：并发目录加载改用可取消协程互斥

- `BadcatPpRuleCatalogStore.load` 使用 `Mutex.withLock` 代替阻塞 monitor，保留 IO dispatcher、volatile 快速缓存、锁内二次检查和失败可重试语义。
- 新增 12 路 IO 并发加载回归源码，检查所有调用共享同一进程级目录快照。

---

# 2026-12-31｜第五类专属编号45：关闭离线 PPRule 资产输入流

- `BadcatPpRuleAssetDecoder.decodeBrotliAsset` 通过 `input.use` 统一关闭调用方传入的原始资产流，成功与失败路径均受资源释放保护。
- 新增成功解码、无效摘要参数和损坏 Brotli 输入三类流关闭回归源码。

---

# 2026-12-31｜第五类专属编号44：PPRule 目录嵌套未知字段快照隔离

- 目录内部复制条目与规则级未知 protobuf 字段 ByteArray；公开 items 与 Host 选择结果均返回深拷贝，避免调用方修改数组污染缓存快照。
- 补充条目级/嵌套规则级未知字段篡改隔离回归源码；打包资产 Host 覆盖断言改为比较规则数据身份而非对象引用身份。

---

# 2026-12-31｜第五类专属编号39：小说 PPRule XPath/DOM 解析取消传播与遍历边界

- PPRule 取消异常不再被泛型 Exception catch 转成 PARSE 失败；普通 Legado 详情/目录/正文、JS typed 正文、WAP 详情/章节分别传入各自 CoroutineContext。
- XPath/DOM 解析前后、文本递归、节点/属性/链接遍历边界检查取消；Jsoup/JsoupXpath 单次同步调用内部不能硬抢占。
- 新增已取消 Job、安全 fragment 属性遍历中途取消、regex 失败返回路径取消传播与 fragment 序列化后取消检查回归源码；NOT RUN。未运行测试、构建、CI、API28/API35、APK 或设备验收，未访问停用服务器，未修改 workflow/原版 APK/DEX/数据。

---

# 2026-12-31｜第五类专属编号38：修正 Rhino ConsString 分块复制仍触发全量 flatten 的取消漏洞

- 固定 HtmlUnit Rhino fork 的 `ConsString.charAt()/subSequence()` 会同步 flatten 整棵 rope；编号37的索引分块方案仍存在不可取消的首次全量展开。
- 改为遍历固定 fork `left/right` rope 字段，String 叶片按4096字符分块复制并检查取消；rope 节点独立限制1,000,000，R8 keep 字段名。
- 真实 ConsString 单章/批量 envelope、Scriptable html 字段和中途取消回归源码已补；NOT RUN。未运行构建、测试、CI、APK或设备验收，未访问停用服务器，未修改 workflow/原版 APK/DEX/数据。

---

# 2026-12-31｜第五类专属编号37：JS 类型化原始响应 CharSequence 展开期间响应协程取消

- 单章/批量 typed envelope 与 Rhino Scriptable 字段的非 String CharSequence 改为4096字符分块展开，每块检查所属协程；修复 ConsString 在 toString() 中一次性展开、无法及时响应取消的缺口。
- 保留旧 JS 字符串 ABI、响应限额、PPRule/cache owner 和 WAP 独立链；回归源码已补，未运行。

---

# 2026-12-31｜第五类专属编号36：单章与批量 raw-HTML envelope 的可取消解码

- 单章 JSON/Rhino 类型化响应现在接收请求 CoroutineContext；单章与批量 Gson JSON 解码使用取消感知 Reader，空白扫描按块检查取消。
- 保留旧 JS 字符串 ABI、PPRule/cache owner 和 WAP 独立链；回归源码已补，未运行。

---

# 2026-12-31｜第五类专属编号35：批量原始响应解析期间响应协程取消

- 批量 raw-HTML JSON 字符串与 Rhino 对象解析均传递调用方 CoroutineContext，并在解析开始及逐项遍历前检查取消；CancellationException 保持传播。
- 不改变批量协议限额、旧 Legado 字符串 ABI、PPRule/缓存 token owner 或 WAP 独立链；回归源码已补，未运行。

---

# 2026-12-31｜第五类专属编号34：JS 类型化原始响应结构化限额

- JS 书源 `getContentResponse` / `getContentBatchResponse` 的 Rhino 对象返回值改为直接读取协议 allowlist 字段；在字符串 flatten/JSON.stringify 前限制 HTML、最终 URL、bookUrl、批量项目数与累计 HTML。
- 原有显式 JSON 字符串 envelope 仍走既有长度受限解析器；旧 `getContent()` / `getContentBatch()` 的 Legado 字符串 ABI、单次 mainJs、PPRule/缓存 token owner 和 WAP 独立链保持不变。

---

# 2026-12-30｜第五类专属编号 33：批量响应逐项限额并移除 JSON 二次序列化/解析

- JS 类型化批量响应现在在逐项 HTML 复制/序列化之前执行 4 Mi 单项限制，并通过共享入口直接验证 HTML 与最终 URL；移除临时 JSON envelope 构建及二次解析。
- 批量 64 Mi envelope、256 项、16 Mi 累计 HTML 上限保留；累计长度改用 Long，避免溢出。旧 ABI、token/save owner 和 WAP 独立链不变。

---

# 2026-12-30｜第五类专属编号 32：限制 JS 单章原始响应 envelope 的解析前总长度

- 单章 `getContentResponse` 的 raw-HTML JSON envelope 在空白扫描与 Gson 解析前限制为 32 Mi 字符；批量入口也先执行 64 Mi 长度门禁，避免超大输入先触发全量扫描或 JSON 分配。
- 保持 HTML/URL 字段限制、批量 64 Mi envelope 上限、旧 Legado ABI、token/save owner 和 WAP 独立链路不变；新增解析前门禁回归源码。

---

# 2026-12-30｜第五类专属编号 31：限制 JS 原始响应最终 URL 的解析资源边界

- JS 单章与批量 raw-HTML envelope 共用的最终响应 URL 在 URI 解析前限制为 16 KiB，并拒绝 0 或超出 65535 的端口；协议的 HTTP(S)/host/userinfo 检查继续生效。
- 不改变旧 Legado JS 批量 ABI、普通书源请求或独立 WAP 搜索链。

---

# 2026-12-30｜第五类专属编号 30：JS 批量入口缺失时统一关闭、取消检查与安全回退

- JS 书源没有声明 typed/legacy 批量函数时，不再在 try 内提前返回原始 chapters；统一关闭批量上下文并释放请求 token，执行协程取消检查，再通过 missingChapters() 产生稳定回退副本。
- 避免 mainJs 阶段发生取消却继续进入单章回退，也避免将 Rhino 可见的原始章节对象绕过既有身份恢复/脱离回调引用边界直接交给回退流程。

---

# 2026-12-30｜第五类专属编号 29：类型化批量保存取消边界与失败章节回退

- JS 类型化批量小说正文在完成整批 Host PPRule 提取后，统一预检章节身份、请求缓存 token 与 ReplaceRule 结果，再进入无挂起点的同步保存区；取消在保存区开始前生效时不写入，保存区开始后不因协程取消留下已写前缀。
- 单章保存失败仅将该章保留为未回存章节，继续尝试本批其它章节，并通过既有 Legado 批量返回契约交由普通单章流程回退；每章仍由原 ContentSaveToken 与 AtomicFile 独立保护，不宣称多文件事务回滚。

---

# 2026-12-29｜第四类专属编号 3：归档原版 AdBlock / AdMark 净化体系证据

- 只读检查原版 APK/DEX，补充 WAP 搜索净化 bundle 与独立 WebView AdBlock、AdMark issued/report/onDeleteAd 的证据和边界；同步第四类登记簿、快速启动文档及原版净化证据文档。
- 明确第五类 PPRule 与第四类分离；当前 app 的 AdBlock/AdMark adapter 仅保留给非 reader WebView，页面脚本/JSBridge transport/服务契约/DOM 删除闭环仍未完成。
- 本次仅文档归档与静态证据整理；未运行测试/构建/CI/APK，未访问服务器，未修改原始 APK/DEX/原始数据或 workflow。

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

# 2026-12-29｜第二类专属编号 820：解耦非 reader WebView 净化 adapter

- WebViewPurificationInjectionLifecycle 删除无效 hasScript 参数，generation ticket 仅依赖当前 document URL；无脚本页面仍能 supersede 旧回调。
- BadcatWebViewPurificationAdapter 注释不再引用已删除 LegacyReaderWebViewHost、reader DOM restore 或 shared JS lease；保留 host-supplied evaluator、非 reader requiresWebViewForUrl capability query、AdMark/AdBlock coordinator。第四类登记簿追加 cross-category 边界说明。
- Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/APK NOT RUN；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。

---

# 2026-12-29｜第二类专属编号 819：删除孤儿 WebView JS lease 与程序化滚动状态

- 删除无生产 owner 的 ScopedWebViewJavascriptExecutor 及其专属测试；ReadAloudReaderScrollState 移除 WebView programmatic-scroll generation/onScrolled/onIdle，仅保留朗读跟随请求 generation。ReaderCssDocument 删除无调用者的 hasActiveCss/activeCss HTML CSS builder，保留 Canvas nativeCss/renderRules 和 CSS editor preview。非 reader WebView、第四类净化与历史 viewport 数据不动。
- Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/APK NOT RUN；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。

---

# 2026-12-29｜第二类专属编号 818：物理删除旧正文 WebView 阅读器主体

- 删除 SourceBookActivity 中旧正文 WebView host/body/readerScroll、HTML 文档加载、DOM 视口捕获/恢复、旧 touch/scroll/page navigation 与 scrollY 进度分支；删除 LegacyReaderWebViewHost、LegacyReaderDocumentAdapter、LegacyReaderDomViewportAdapter、LegacyReaderDomAnchorScripts 及其专属测试。
- ReaderCssDocument 删除仅供旧正文 HTML renderer 的 build/isSafeDocumentBaseUrl/escape，保留 Canvas native CSS projection 与 CSS 编辑器 preview。LegacyReaderDomAnchorState 改为 ReaderAnchorState，仅保留 Canvas viewport paragraph identity/offset 与朗读高亮定位状态。
- 历史 SharedPreferences/书签/进度数据不清除；仍可解析的旧 paragraph viewport anchor 继续映射到 Canvas；旧 DOM-only bookmark 明确提示不支持。正文/翻页模式不支持时明确提示，不再回到旧阅读器。非阅读器 WebView 未删除。
- 源码与回归契约已同步；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。

---

# 2026-12-28｜删除旧 DOM-only 书签恢复与保存分支（第二类专属编号 816）

- 书签保存改为 Canvas native-only；jump 不再从旧 DOM paragraph identity 推导 source position。旧 DOM-only bookmark 明确提示无法恢复，不创建 WebView restore request。删除 restoreLegacyBookmarkInWebView/pendingBookmark state；数据库/preferences 原值保留。

---

# 2026-12-28｜删除旧 WebView page-finished bookmark/viewport restore 链（第二类专属编号 815）

- 删除 onLegacyReaderPageFinished/restoreLegacyReaderPageFinished 与 LegacyReaderPageFinishedRestoreAdapter；host page-finished callback 暂设 no-op。Canvas fragment 通过 applyPendingReaderFragmentIfReady/native anchor map 保留。旧 DOM bookmark/viewport preferences 不清除。

---

# 2026-12-28｜移除阅读器 AdBlock/AdMark WebView 注入 callback（第二类专属编号 814）

- Reader/detail 删除 BadcatWebViewPurificationAdapter 字段与初始化；page-finished callback 不再注入 AdBlock/AdMark，直接进入暂留的 bookmark/viewport restore。latestReaderSourceUrl 注入专属状态删除；coordinator/URL policy 保留给非 reader WebView。

---

# 2026-12-28｜解除 Badcat DOM 净化策略对 Canvas 阅读的阻断（第二类专属编号 813）

- 删除 scheduleNativePageLayout 中 requiresWebViewForUrl 的 WebView fallback early-return，避免章节被旧 renderer gate 阻断；保留 Badcat coordinator URL policy 供非 reader WebView 使用。

---

# 2026-12-28｜删除 DOM anchor state 中的孤儿迁移 lease 字段（第二类专属编号 812）

- 删除 LegacyReaderDomAnchorState 中无生产消费者的 pendingLegacyScrollMigration chapter/document fields 与 clear method；state test 仅保留 highlight identity fence。其余 bookmark/scrollY/viewport/native fallback state 与 preferences 不变。

---

# 2026-12-28｜删除 PageFinishedRestoreAdapter 中的孤儿像素迁移分支（第二类专属编号 811）

- PageFinishedRestoreAdapter 移除 migration lease matching、额外旧 scrollY 读取与 stale viewport suppression；Activity 不再传 readLegacyScrollY。bookmark/viewport fallback 保留。State 中仅剩无生产消费者的 lease 字段，任务812删除。

---

# 2026-12-28｜切断旧像素进度迁移的 Activity 生产入口（第二类专属编号 810）

- 删除 Activity 的 LegacyReaderPositionMigration producer/lease callback、shouldMigrateLegacyScrollPosition 与 Canvas layout prepare/reload 分支；pause/save 不再等待 WebView viewport callback。保留现有 bookmark viewport callback 与所有历史 preference keys。State/PageFinishedRestoreAdapter 中的迁移字段和分支暂为无 producer 孤儿代码，后续任务继续物理删除。

---

# 2026-12-28｜强制 Canvas-only 并关闭阅读器 WebView fallback（第二类专属编号 806）

- 用户明确确认接受旧 DOM/像素书签迁移、特殊 HTML/CSS/动画资源浏览器兼容、DOM 朗读高亮及阅读页 AdBlock/AdMark 注入暂时丢失。生产入口已改为 native layout gate 不通过即显示明确不可用状态，不再创建/加载阅读器 WebView；旧 DOM 书签无法映射时提示不支持。
- 该提交尚未物理删除 Activity 内历史 DOM/HTML/host/adapter 代码及旧专属测试；下一条任务807继续完成调用点清理与文件删除。验证 NOT RUN。

---

# 2026-12-28｜动画图片元数据探测超限时安全回退（第二类专属编号 804）

- PNG/APNG 的 acTL 可能位于有界 chunk/字节扫描范围之后；动画 WebP 的 chunk 也可能跨越 1MiB 探测前缀。此前探测循环到达上限会直接返回静态，可能把未检查完整的动画资源送入 Glide.asBitmap。现在探测到达字节/chunk 上限且仍有未扫描数据时按“不确定”处理并回 WebView；已识别 IDAT/IEND 或完整 RIFF 结束的静态资源保持原生路径。新增延迟 acTL、超大 PNG 元数据及 WebP 大 chunk 回归源码。NOT RUN。

---

# 2026-12-28｜保留 APNG 与动画 WebP 的浏览器动画语义（第二类专属编号 803）

- Canvas 图片路径补齐 GIF 以外的 APNG 与动画 WebP 格式识别，覆盖 data URI、远程缓存文件、EPUB/MOBI 归档原始字节；静态 PNG/WebP 仍走原生路径，动画格式在 Canvas size map 发布前回 WebView。新增有界 chunk 解析与 JVM 回归源码。

---

# 2026-12-28｜闭合 EPUB/MOBI 无扩展名 GIF 动画兼容（第二类专属编号 802）

- 只读 EPUB/MOBI 图片尺寸解析现在同步保留 GIF 文件签名元数据；普通 EPUB 资源、OPF cover、MOBI/KF8/PDB 无扩展名 GIF 在 Canvas size map 发布前回到 WebView。
- 回归源码覆盖归档格式元数据与 resolver 发布门禁；未运行验证。

---

# 2026-12-28｜保留普通远程/缓存 GIF 动画兼容（第二类专属编号 801）

- 普通远程/缓存 GIF 不再进入 Glide.asBitmap 静态 Bitmap 链；URL 扩展名先行识别，缓存文件 GIF87a/GIF89a 签名在尺寸解析后兜底，命中时保持 WebView 浏览器动画。
- 回归源码覆盖 URL 变体与缓存文件签名；未运行验证。

---

# 2026-12-28｜保留 GIF data:image 动画兼容（第二类专属编号 800）

- GIF data URI 从原生静态 Bitmap 白名单移除；可见 GIF 通过既有 WebView HTML fallback 保留浏览器动画行为，PNG/JPEG/WebP 仍走 Canvas 原生路径。
- 新增 Android 回归源码锁定 GIF fallback；验证状态与运行结果未在本清单中更新。

---

# 2026-12-28｜收紧 raster data:image Base64 解码输入（第二类专属编号 799）

- 修复有界原生 data URI 解码对非法 Base64 字符过于宽松的问题：显式校验字符集、padding、长度并在解码前估算字节上限；ASCII 换行空白仍兼容。非法资源保持 WebView fallback。
- 新增 Android 回归源码覆盖垃圾字符/错误 padding/非法长度拒绝及合法换行空白；验证状态与运行结果未在本清单中更新。

---

# 2026-12-28｜保留 HTML 显式空 alt 图片的装饰性无障碍语义（第二类专属编号 795）

- HTML 图片 alt 采集保留缺失/null、显式空字符串和非空描述三态；显式装饰性图片在无可访问动作时不生成 TalkBack 虚拟子节点，也不进入宿主朗读描述；预览/书源点击动作仍保留可访问节点。
- 同 src occurrence 的 parser instrumentation 与 ReaderView contract 回归源码已补；静态源码审查，NOT RUN。旧阅读器主体与 WebView fallback 保留。

---

# 2026-12-28｜合并 inline SVG title/desc 的 Canvas 无障碍描述（第二类专属编号 794）

- 任务694已把安全 inline SVG 接入 Canvas 图片链，但预处理原先只读取第一个 title 或 desc；同时存在 title 时会丢弃详细 desc。
- 现在按 title→desc 顺序合并首个直接子节点的非空文本，作为 ImageColumn alt；沿用现有属性转义和 ReaderView TalkBack 虚拟节点，不改变布局、图片生命周期、点击或 source map。
- Android parser 回归覆盖 title+desc 与 desc-only；静态源码审查，NOT RUN。旧阅读器主体与 WebView fallback 保留。

# 2026-12-28｜将安全单注音 HTML ruby 迁入 Canvas（第二类专属编号 791）

- 原生 HTML parser 仅接受活动、无属性、单个 rt 注音、纯文本 rb/rt/rp 的简单 ruby；惰性 template/noscript 不触发。
- TagHandler 生成 RubySpan，按 base/annotation 最大宽度和注音上方行高测量；HTML measured producer 将整段 ruby 消费为一个 Canvas column，ReaderView 使用原有高亮绘制 base 并在其上居中绘制半字号注音。
- 复杂/嵌套/多注音、ruby 专属 CSS、通配符/`:not()` 与非文本结构 fail-closed 到 WebView；source UTF-16 文本流保持不变。回归源码已补，NOT RUN。

# 2026-12-28｜收紧 CSS box shorthand 数值上限与 inline fail-closed（第二类专属编号 790）

- ReaderCssDocument projection 与 Spanned parser 统一将绝对 px/pt box inset 限制为有限非负且不超过 4096 CSS 单位，避免 projection 与 parser 接受范围不一致。
- HTML normalizer 的 block gate 覆盖 margin/padding shorthand 与全部四边 longhand；inline span 只要最终存在非零边几何（即使 right side 为零、其他边仍有几何）就 fail-closed；全零 shorthand/right no-op 保留。
- Profile→Canvas instrumentation 使用 margin/padding shorthand 验证真实 projection→parser→StaticLayout→Canvas 路径；新增 4097px/pt 与 inline zero-right shorthand 负例。源码已更新，NOT RUN。详见 docs/task-registers/02-READER-790.md。

# 2026-12-28｜修复盒模型 longhand 零值标记的声明顺序（第二类专属编号 789）

- margin/padding 的 left/top/bottom 六个 longhand 零值生成 no-op marker；后续非零同属性覆盖清除旧 marker 和对应 shorthand marker。parser instrumentation 已补，NOT RUN。详见 docs/task-registers/02-READER-789.md。

# 2026-12-28｜修复 margin/padding shorthand 覆盖残留 longhand no-op 标记（第二类专属编号 788）

- shorthand 重置对应四边时清除该组四个 longhand no-op marker，避免旧零值 marker 覆盖新几何。parser instrumentation 已补，NOT RUN。详见 docs/task-registers/02-READER-788.md。

# 2026-12-28｜迁移非零 margin/padding shorthand 到 Canvas（第二类专属编号 787）

- CSS 1–4 值非负 px/pt/zero shorthand 按 top/right/bottom/left 展开；左右缩进与上下首末行间距接入 Canvas measured layout，保留声明顺序 reset/longhand 覆盖。回归源码已补，NOT RUN。详见 docs/task-registers/02-READER-787.md。

# 2026-12-28｜迁移 CSS 非零右侧 margin/padding 到 Canvas 行布局（第二类专属编号 786）

- SourceBookActivity → ReaderCssDocument.nativeCss/renderNativeRules → LayoutInput.additionalCss → Coordinator → ChapterBodyLayoutProducer → HTML parser/StaticLayout → Canvas columns 的实际调用链已接通。native CSS gate 与 Spanned parser 接入非零 margin-right/padding-right px/pt longhand；CSS shorthand reset 分别清除对应 margin/padding 右侧值，仅块级标签允许生成右侧行几何。
- Layout producer 使用 StaticLayout 行级 trailing indents 参与真实换行且保留 LeadingMarginSpan 左缩进，并迭代处理多段各自的右侧间距；缩进数组预留 UTF-16 最大行数，避免数组长度不足时末项缩进重复到后续段落；回归源码比较后续无 inset 段落的实际行数，锁定不发生跨段污染；行内/复杂范围、左右缩进合计耗尽行宽、超宽资源溢出及同块百分比 text-indent 冲突 fail-closed。新增 JVM projection、Parser、producer 与 profile→Canvas 端到端 instrumentation 回归源码。
- 仅静态源码审查，未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK。详情见 `docs/task-registers/02-READER-786.md`。

# 2026-12-28｜迁移零 margin/padding shorthand 与右侧零值（第二类专属编号 785）

- native CSS projection 与 Spanned parser 仅接受 margin/padding 零 shorthand 与 right-side 零值；shorthand 按声明顺序重置已建模的 left/top/bottom inset，非零 right inset 与非零 shorthand 继续 fallback。
- 新增 JVM projection、Parser instrumentation 与 measured Canvas producer 回归源码；未运行验证。详情见 `docs/task-registers/02-READER-785.md`。

# 2026-12-28｜脚本必需 fallback 切换前保存 Canvas 视口（第二类专属编号 784）

- 修复 `scheduleNativePageLayout()` 的早退分支：DOM 注入脚本要求 WebView fallback 时，先保存仍活跃的 Canvas 原生 viewport/source anchor 和进度，再加载/恢复兼容文档；替换预览期间不保存临时位置。
- 新增 Activity contract 锁定 preserve → fallback 的真实调用顺序。仅静态源码审查，未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK。详情见 `docs/task-registers/02-READER-784.md`。

# 2026-12-28｜恢复无阴影与零边框默认值生产链（第二类专属编号 782）

- 修复任务779能力被后续 unicode-bidi 提交回退的问题：恢复 `box-shadow:none`、零 `border-radius`、零 `border-width` 的 native CSS supported/value gate 与 parser no-op marker。
- 恢复 JVM projection 与 parser fail-closed 回归；既有 producer 回归保留。可见阴影和非零几何继续 fallback。
- 仅静态核对源码与调用链，未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK。详情见 `docs/task-registers/02-READER-782.md`。

# 2026-12-28｜迁移无背景图层时的 background 默认值（第二类专属编号 781）

- 用户 CSS profile/native projection/parser 仅接受 `background-repeat:repeat`、`background-position:0% 0%`、`background-size:auto`、`background-attachment:scroll`、`background-origin:padding-box` no-op；与 `background-image:none` 组合时不创建背景图层或资源请求。
- 非默认 repeat/position/size/attachment/origin 与 URL/gradient 背景图层继续 fail-closed。
- 新增 JVM projection、inline/stylesheet parser 与 measured Canvas producer 回归源码；未运行构建、测试、APK 或 CI。详情见 `docs/task-registers/02-READER-781.md`。

# 2026-12-28｜迁移 background-image:none 默认声明（第二类专属编号 780）

- 用户 CSS profile/native projection/parser 仅接受 `background-image:none` no-op；不创建背景图层或资源请求，不改变正文、StaticLayout 或 UTF-16 source/layout map。
- URL、gradient 与 `inherit` 继续 fail-closed，实际背景图层仍走 WebView fallback。
- 新增 JVM projection、inline/stylesheet parser 与 measured Canvas producer 回归源码；未运行构建、测试、APK 或 CI。详情见 `docs/task-registers/02-READER-780.md`。

# 2026-12-28｜迁移 text-emphasis-style:none 默认声明（第二类专属编号 779）

- 用户 CSS profile/native projection/parser 仅接受 `text-emphasis-style:none` no-op；不生成 emphasis glyph，不改变正文、StaticLayout 度量或 UTF-16 source/layout map。
- `filled`、`open`、`dot`、`circle`、`sesame`、`double-circle`、`inherit` 继续 fail-closed，可见强调标记仍走 WebView fallback。
- 新增 JVM projection、inline/stylesheet parser 与 measured Canvas producer 回归源码；未运行构建、测试、APK 或 CI。详情见 `docs/task-registers/02-READER-779.md`。

# 2026-12-28｜迁移 unicode-bidi:normal 显式默认声明（第二类专属编号 778）

- 用户 CSS profile/native projection/parser 仅接受 `unicode-bidi:normal` no-op；不引入 embedding/isolation 状态，不改变正文、StaticLayout 度量或 UTF-16 source/layout map。
- `embed`、`bidi-override`、`isolate`、`isolate-override`、`plaintext`、`inherit` 继续 fail-closed，复杂 bidi 语义保留 WebView fallback。
- 新增 JVM projection、inline/stylesheet parser 与 measured Canvas producer 回归源码；未运行构建、测试、APK 或 CI。详情见 `docs/task-registers/02-READER-778.md`。

# 2026-12-28｜迁移 text-align-last:auto 默认对齐声明（第二类专属编号 777）

- 用户 CSS profile/native projection/parser 仅接受 `text-align-last:auto` no-op；默认跟随 `text-align`，Canvas 保持段落末行不执行 FullJustifySpan，不改变行对齐或 UTF-16 source/layout map。
- `start`、`end`、`left`、`right`、`center`、`justify`、`inherit` 继续 fail-closed，显式末行对齐策略尚未迁移。
- 新增 JVM projection、inline/stylesheet parser 与 measured Canvas producer 回归源码；未运行构建、测试、APK 或 CI。详情见 `docs/task-registers/02-READER-777.md`。

# 2026-12-28｜迁移水平排版下 text-orientation:mixed 默认声明（第二类专属编号 776）

- 用户 CSS profile/native projection/parser 仅接受水平 writing-mode 下的 `text-orientation:mixed` no-op；不改变字形方向、StaticLayout 度量或 UTF-16 source/layout map。
- `upright`、`sideways`、旧式 glyph-orientation 与 `inherit` 继续 fail-closed，竖排布局保留 WebView fallback。
- 新增 JVM projection、inline/stylesheet parser 与 measured Canvas producer 回归源码；未运行构建、测试、APK 或 CI。详情见 `docs/task-registers/02-READER-776.md`。

# 2026-12-28｜迁移 HTML/CSS 布局中性默认声明（第二类专属编号 775）

- native CSS projection/parser 接受 visibility:visible、opacity:1、overflow:visible、box-sizing:content-box、text-overflow:clip、border/outline:none 等不改变 Canvas 当前默认盒模型与可见性的值；非默认隐藏/裁切/透明/边框/ellipsis 值继续 fail-closed。
- parser 通过带 CSS nesting depth 的 no-op marker 保留声明范围，不创建绘制/度量/裁切 span，不改变正文、布局或 UTF-16 source/layout map。新增 JVM projection、parser 和 producer 回归源码；未运行构建、测试、APK 或 CI。详情见 `docs/task-registers/02-READER-775.md`。


# 2026-12-28｜迁移 hyphens:manual 的无软连字符安全子集（第二类专属编号 774）

- native CSS projection/parser 仅接受 `hyphens:manual`；无 U+00AD 软连字符时走 Canvas，含软连字符或 `none`/`auto`/`inherit` 继续 fallback，保持 source/layout UTF-16 不变。
- 新增 CSS gate、parser marker 与 producer fail-closed 回归源码；未运行构建、测试、APK 或 CI。详情见 `docs/task-registers/02-READER-774.md`。

# 2026-12-28｜将显式 writing-mode:horizontal-tb 默认声明迁入 Canvas（第二类专属编号 771）

- native CSS/HTML parser 仅接受显式 `writing-mode:horizontal-tb` 并作为水平布局 no-op；不创建新的文字方向/布局状态，保持现有 StaticLayout、Canvas 列坐标和 source UTF-16 map。
- vertical/sideways writing modes 仍 fail-closed，避免将竖排内容错误显示为横排。
- 新增 CSS projection、inline/stylesheet parser、source-map 长度与真实 measured producer 回归源码；未运行构建、测试、APK 或 CI。详情见 `docs/task-registers/02-READER-771.md`。

# 2026-12-28｜将 CSS hanging text-indent 从旧 WebView 迁入 Canvas（第二类专属编号 758）

- native CSS profile gate、HTML CSS parser 与 StaticLayout 测量统一支持有界 px/pt/em/% hanging 缩进；首行保持版心起点，后续行应用缩进，source UTF-16/source map 不变。each-line 等未实现旗标继续 fail-closed。
- 新增 CSS gate、Spanned parser 与 measured layout 回归源码；未运行构建、测试、APK 或 CI。

# 2026-12-28｜View detach 时终止跨挂载的瞬态阅读手势（第二类专属编号 757）

- View 普通 detach 不再保留无法跨挂载完成的 pending highlight double-tap、双指替换预览 first-touch 时间戳及 pull-bookmark 动画/偏移；保留用户文本选区与可复用 Magnifier。

# 2026-12-28｜宿主销毁时清理待确认高亮双击与按下时刻（第二类专属编号 756）

- 固定上游 ReadView.onDestroy 经 cancelTouchGestures/cancelNonPdfGestures 取消当前高亮点击状态；本地 Canvas 在永久 host destroy 时新增 highlightTapPolicy.cancel()，丢弃未完成双击。
- downAt 同时作为双指替换预览的第一触点资格标记；host destroy 归零，避免 View/Activity 重建后使用旧按下时间。
- 扩展 SourceChapterReadAloudHostContractTest；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/API35/CI 未运行，未构建 APK。旧阅读器主体与 WebView fallback 保留。

# 2026-12-28｜永久销毁时回收选区与触摸追踪状态（第二类专属编号 755）

- 永久销毁时释放 Magnifier，并清空长按/手柄/文本选区/UTF-16 anchors、连续滚动拖动态与 active pointer；VelocityTracker recycle 后置空；普通 detach 保持复用。
- 扩展 host destroy contract；仅静态审查，未运行验证。

# 2026-12-28｜释放阅读宿主销毁后的选区放大镜资源（第二类专属编号 754）

- 永久销毁时 dismiss Magnifier 后清空缓存引用；普通 detach 只 dismiss，保留合法重新挂载复用。
- 扩展选区放大镜 contract；仅静态审查，未运行验证。

# 2026-12-28｜迁移 Canvas 文本选区拖动放大镜（第二类专属编号 753）

- 选区 START/END 手柄拖动时通过 API 28 `Magnifier` 显示手指下方放大正文；放大镜仅负责视觉辅助，不修改命中列、选区 anchor 或 UTF-16 range。
- 新触摸、多指触摸、抬起、取消、View detach/disabled 和 reader host destroy 均 dismiss；扩展 View/Activity contract。
- 仅静态审查；Gradle/JUnit/Instrumentation/API28/API35/CI 未运行，未构建 APK。旧阅读器主体与 WebView fallback 保留。

# 2026-12-28｜统一自动翻页与阅读锁屏的常亮状态所有权（第二类专属编号 752）

- 自动翻页期间由自动翻页状态优先持有 `FLAG_KEEP_SCREEN_ON`，普通阅读锁屏 timer 被取消；timer 回调再次检查自动翻页状态，避免过期回调关闭屏幕。
- 自动翻页停止后重新应用用户配置的锁屏时长；Activity 销毁时在 ReaderView 停止回调后再次移除 timer 并清除窗口标志。
- 扩展 Activity contract 覆盖自动翻页优先级、timer 二次检查、停止后恢复及销毁清理。仅静态审查；Gradle/JUnit/Instrumentation/API28/API35/CI 未运行，未构建 APK。旧阅读器主体与 WebView fallback 保留。

# 2026-12-28｜迁移旧阅读器双指替换预览与临时正文状态恢复（第二类专属编号 751）

- 补齐既有 `twoFingerReplacePreview` 偏好读取与阅读设置开关；Canvas Activity 接管双指稳定长按、移动取消和释放恢复。
- 预览从原始章节缓存经固定 Legado `CssChapterContentParser` / `ContentProcessor` 按相反替换状态重新处理；UTF-16 anchor 映射当前位置，图片锚点双侧上下文验证后重映射。
- 原文、标题、BookContent、图片锚点、高亮与位置快照仅用于临时预览；预览位置不写持久化进度，预览期间抑制进度/朗读快照更新，切章/暂停/销毁时取消过期任务并恢复。
- 新增位置/图片锚点 JVM 回归与 Activity/View/偏好/状态恢复 contract。仅静态源码审查；Gradle/JUnit/Instrumentation/API28/API35/CI 未运行，未构建 APK。旧阅读器主体与 WebView fallback 保留。
# 2026-12-28｜多重 CSS text-shadow 迁入原生 Canvas（第二类专属编号 749）

- 多重阴影最多 4 层；native CSS gate、Spanned parser、measured HTML column 与 HighlightRenderer 逆序多 pass 绘制真实接通；与 HighlightStyle 阴影共存，非法列表仍回退 WebView。
- 回归源码覆盖函数颜色逗号、合法/非法多层列表、列数据与 Canvas 接线；静态复核，未运行 Gradle/JUnit/Instrumentation/API28/35/CI/APK。

# 2026-12-28｜将高亮规则 JSON 导出限制前移到序列化过程（第二类专属编号 748）

- 导出由 Gson 直接写入受限 UTF-8 ByteArrayOutputStream，每次写入前检查 8 MiB 剩余容量；超限在序列化过程中停止，避免先构造完整超大 JSON String/ByteArray。
- 新增 JVM 回归源码覆盖 UTF-8 精确上限、超限中止和非法上限。未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK。

# 2026-12-28｜限制高亮规则 JSON 导入导出的内存边界（第二类专属编号 747）

- 规则文件导入按 UTF-8 字节流限制 8 MiB，超限在 JSON 解析前拒绝；导出生成数据后同样检查 8 MiB，超限提示缩小选择范围，不截断。
- 新增 JVM 回归源码覆盖多字节 UTF-8、精确边界、超限与非法上限。未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK。

# 2026-12-28｜闭合高亮规则导入导出的 Activity 销毁回调（第二类专属编号 746）

- 导入/导出 worker 的主线程完成回调增加 isFinishing/isDestroyed fence，避免文件操作完成后更新已销毁 Activity；补充 contract 检查两个回调入口。
- 未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK。

# 2026-12-28｜修复高亮规则管理 contract 的编译与调用断言（第二类专属编号 745）

- 补齐 assertFalse 的 JUnit import；contract 的新增/编辑断言改为匹配生产代码真实使用的 insert(candidate.copy(order = nextOrder)) 与 update(latest.copy(...))，避免测试源码本身编译失败或错误地锁定不存在的调用。
- 静态对照 JUnit 4.13.2、DAO 签名和 Activity 实现；未运行 Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK。

# 2026-12-28｜修复 MOBI 文本流跨记录 skip 与 EOF 越界（第二类专属编号 744）

- skip 现在拒绝非正数请求、避免 Long→Int 溢出，跨记录按累计偏移定位；恰好到 EOF 时切换到终止状态，不再尝试读取记录总数索引。
- 新增 JVM 回归源码覆盖跨记录、Long.MAX_VALUE、负数/零、空记录和 EOF。未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK。

# 2026-12-28｜修复 MOBI 文本记录索引越界判断（第二类专属编号 743）

- MOBI 文本记录索引校验由互斥条件 AND 改为 OR，在读取 PDB 记录前拒绝负索引和越界索引；新增 JVM 回归源码覆盖合法边界、负数、末端越界和空记录集。
- 未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK。

# 2026-12-28｜修复 MOBI KF6 同一 section 多章重复正文（第二类专属编号 742）

- KF6 正文按 TOC filepos 从当前 section 精确切片；同 section 下一章作为结束位置，跨 section 时在目标 section 前停止，避免多个目录项重复展示整段正文。
- 新增 JVM 回归源码覆盖同 section 切片、跨 section 边界、无下一章及越界位置。未运行 Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK。

# 2026-12-28｜修复 MOBI KF8 最后一章丢失首个 section（第二类专属编号 741）

- KF8 最后一章 nextUrl/next position 为空时，改为读取当前 section 全文；正常有效下一位置继续使用有界片段读取，异常范围回退当前 section，避免首个 section 静默丢失。
- 新增 JVM 回归源码，覆盖无 next position、有界读取及异常回退。未运行 Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK。

# 2026-12-28｜修复 MOBI/KF6/KF8 目录章节索引重复（第二类专属编号 740）

- KF6/KF8 目录节点追加统一设置 BookChapter.index 与 URL 序号，确保与章节表 (bookUrl,index) 唯一约束一致；保留卷节点 skip 及 nextUrl 边界。
- 新增 JVM 回归源码，覆盖前置章节、连续索引、卷节点与 KF6/KF8 共用入口。未运行 Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK。

# 2026-12-28｜闭合全局高亮规则管理的数据与生命周期细节（第二类专属编号 739）

- 参照固定 Legado HighlightRuleActivity/ViewModel/Adapter/EditDialog：修复复制操作真实新增 Room 规则（全新 UUID、id=0、保留规则样式/作用范围/启停/分组、排序追加）；新增规则 maxOrder+1，避免默认 Int.MIN_VALUE 导致新规则错误置顶。
- 编辑时从 Room 重读最新实体，仅更新表单管理字段，避免陈旧 UI 快照覆盖样式/排序/UUID 等并发字段；超时必须为正数，否则提示；管理页 onResume 重新读取 Room。
- 扩展 Activity contract；未运行 Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK。

# 2026-12-28｜迁移自动高亮规则全局管理页（第二类专属编号 738）

- 新增独立自动高亮规则管理 Activity，并注册 Manifest、接入阅读工具入口；所有读写仍由现有 HighlightRuleDao/Room 唯一持有。
- 支持规则搜索、全部/未分组/分组筛选、新增编辑、完整样式编辑、启用禁用、删除、单条/批量排序、批量启停/删除、分组创建/重命名/取消分组/移动规则、JSON 导入 UUID 合并与导出全部/所选。
- 取消分组只将规则 group 置空，不删除规则；导入复用现有 parser/UUID 校验/DAO 事务合并；阅读页 onResume 重读 Room 并刷新当前 Canvas。
- 新增管理页 contract，覆盖 Activity/Manifest/工具入口、DAO 操作、样式入口、导入导出及返回刷新路径。未运行 Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK。

# 2026-12-28｜迁移自动高亮规则完整样式编辑（第二类专属编号 737）

- 阅读中规则编辑菜单接入完整 HighlightStyle 编辑器，支持背景颜色/形状、自定义文字色、粗斜体、下划线种类/颜色/宽度/距离、删除线/边框/强调点、阴影、字体路径/大小、字距、水平内边距、PILL padding scale 与 reserveTextSpace。
- 保存通过 HighlightRule.applyStyle 规范化并序列化，与规则匹配字段同一次 Room update 持久化；保留 UUID、scope、group、排序和启停状态，刷新当前 Canvas。
- 新增 Activity/style-field contract；未运行 Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK。独立全局规则管理页仍待迁移。

# 2026-12-28｜迁移规则高亮身份与阅读中操作菜单（第二类专属编号 736）

- HighlightRuleMatcher 返回的 ruleId 已从 ReaderHighlightMarkup 保留到原生 measured highlight range；Canvas 能区分用户手动高亮与规则高亮，并将规则点击/长按/双击路由到独立规则菜单。
- 阅读中规则菜单接入 Room：编辑匹配字段、启用/禁用、删除、复制；变更后重算当前章节高亮。
- 规则样式编辑与独立全局规则管理页仍未迁移。

# 2026-12-28｜迁移已保存高亮点击/长按/双击触发策略（第二类专属编号 735）

- Canvas 已保存文本高亮操作接通既有 Legado 触发偏好：click、longPress、doubleTap、off；双击首击消费并按页/范围/时间/移动距离识别第二击。
- 长按 HTML 链接上的已保存高亮按上游例外处理；章节切换、程序化翻页、拖动、下拉书签、取消和长按会清理待确认双击状态。
- 当前只覆盖用户保存高亮，不把规则高亮管理误记为已迁移。

# 2026-12-28｜迁移旧阅读器长按单词/整段选择偏好（第二类专属编号 734）

- Canvas 文本长按已按既有 Legado 偏好区分单词选择与整段选择，并接通“允许选择文字”；图片长按继续优先于文本选择。
- 单词按段落内 BreakIterator 边界选取；整段按当前测量页的段落终止标记和首尾有效列定位，保留 UTF-16 源坐标。
- 每次新长按先清理上一轮文本选区和拖动锚点，避免禁用文字选择、空白区或图片长按时在 ACTION_UP 重放旧选择菜单。

# 2026-12-28｜将原生阅读器图片长按操作迁入 Canvas（第二类专属编号 733）

- Canvas 长按命中图片列时触发 Activity 图片操作回调；普通文本仍进入文本选择，长按手势不会在 ACTION_UP 再触发点击/翻页。
- Activity 图片菜单接通预览、书籍级缓存清除+Canvas 可见图重载、书源上下文图片缓存+用户目录保存、阅读菜单和目录选择；保存/刷新异步任务有书源/书籍/章节与 generation 核对。
- 新增 ReaderView 与 Activity contract 源码；未运行 Gradle/JUnit/Instrumentation/API28/API35/CI/构建/APK。

# 2026-12-28｜旧 WebView fallback 仅路由顶层导航（第二类专属编号 732）

- 现代 WebResourceRequest 导航 callback 仅对主框架调用 Activity 安全路由；子框架返回 false 交给 WebView 自行加载；销毁状态与无效请求继续 fail-closed。
- 新增 SourceChapterReadAloudHostContractTest 源码契约，锁定 child-frame guard 先于 URL 解析和导航分发。

# 2026-12-28｜旧书签跳转优先迁入原生 Canvas（第二类专属编号 731）

- 专属编号731：书签跳转改为章节 URL fenced pending navigation；原生 Canvas 布局 ready 后按 UTF-16 source position 映射定位，兼容历史 paragraph ID 映射后升级持久化 `_position_utf16`，或使用已有 native page。Canvas 布局未 ready 时不提前切换 WebView。
- WebView bookmark adapter 只在原生布局 fail-closed 或无原生锚点时接管；旧像素位置、DOM paragraph ID、offset、bookmark key 与 document fence 保留。切章清除过期请求。
- 回归源码：更新 native bookmark contract，新增 Activity contract。Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行；旧阅读器主体及 WebView fallback 保留。
- 下一条第二类专属编号：732。

---

# 2026-12-28｜将旧阅读器跨章节锚点导航迁入原生 Canvas（第二类专属编号 730）

- 专属编号730：补齐旧阅读器目录内跨章节链接的 fragment 语义。Canvas 原先只加载目标章节而丢弃 fragment；现在先记录目标章节 URL + fragment，目标章节原生布局发布后从 anchorLayoutPositions 定位并由 Canvas 接管。显式链接定位优先于目标章节保存进度、待处理搜索命中和高亮定位。
- 共享待处理状态保留 WebView fallback：目标章节若因 CSS/HTML/布局门禁不能进入 Canvas，既有 page-finished DOM 适配器仍消费同一 fragment；正常 Canvas 成功路径不创建/访问 WebView。
- 回归源码：新增 native cross-chapter fragment Activity contract，并更新 fallback fragment contract。Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：731。

---

# 2026-12-28｜迁移旧阅读器 fallback 的链接与锚点兼容（第二类专属编号 729）

- 专属编号729：修复旧 WebView fallback 相对链接/资源错误解析到 reader.invalid、顶层链接可默认导航离开兼容文档的问题。保留 synthetic document URL 作身份 fence，HTML 增加安全真实章节 base；host 拦截现代/旧 WebView 导航回调，Activity 复用 Canvas 的 resolver 路由本章 fragment、目录章节、跨章节 fragment 和外链确认。
- 回归源码：Activity contract 覆盖真实 base/synthetic identity 分离、导航拦截和跨章节 fragment document fence；DOM adapter 覆盖 JSON quoting、id/name 查找及 fragment 滚动回调。
- 状态：生产代码与回归源码已同步；静态检查待提交后复核；Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行。旧 WebView fallback 保留。
- 下一条第二类专属编号：730。

---

# 2026-12-28｜对齐连续滚动 ACTION_CANCEL 的上游惯性收尾（第二类专属编号 728）

- 专属编号728：固定 ScrollPageDelegate 在 ACTION_CANCEL 无条件启动惯性收尾；Canvas 现对非下拉书签手势统一使用 MOVE 阶段采样的 yVelocity 启动既有 fling，再清理 dragging/pointer/tracker。
- 回归源码：新增 ReaderView contract，锁定取消 fling 不依赖 scrollDragging，且在手势状态回收前执行；书签下拉取消仍隔离。

## 第二类阅读器迁移进度（任务 728）

- 连续滚动取消事件现在保留 slop 前 MOVE 的速度历史；不改变 ACTION_UP 点击/轻扫分派、pointer/slop 和 fling 边界。

---

# 2026-12-28｜统一连续滚动新手势的 Scroller 中止入口（第二类专属编号 727）

- 专属编号727：复核发现任务726新增的 ACTION_DOWN Scroller 中止/dragging reset 已由既有 cancelPageTurn() 完整承担；移除重复实现，以共享取消入口统一管理 Scroller、pointer、VelocityTracker 与拖动状态。新手势在取消后初始化。
- 回归源码：contract 锁定 ACTION_DOWN 先调用 cancelPageTurn，取消入口内部 forceFinished 与 dragging reset 的顺序，以及新 VelocityTracker 后置创建。

## 第二类阅读器迁移进度（任务 727）

- 连续滚动中止逻辑只有一个生产状态所有者；不改变当前 offset、fling 或触摸行为，旧 renderer/WebView fallback 保留。

---

# 2026-12-28｜新触摸开始时中止仍在运行的连续滚动惯性（第二类专属编号 726）

- 专属编号726：对齐固定 ScrollPageDelegate 的 ACTION_DOWN → abortAnim 生命周期；连续滚动收到新触摸时先终止未结束的 Scroller fling 并复位 dragging，再建立新触点与速度追踪，防止旧 computeScroll 覆盖新手势位置。
- 回归源码：新增 ReaderView contract，锁定 fling abort 与 dragging reset 早于新 VelocityTracker 初始化。

## 第二类阅读器迁移进度（任务 726）

- 连续滚动新触摸可从当前显示位置接管，不再与上一轮惯性滚动并行写入 offset；旧 renderer/WebView fallback 保留。

---

# 2026-12-27｜修正连续滚动首次越过 slop 时的首帧偏移语义（第二类专属编号 725）

- 专属编号725：固定 ScrollPageDelegate 普通阅读首次 slop-crossing MOVE 不调用 setTouchPoint，只标记 moved 并重设 event.x/event.y 起点；Canvas 已改为首帧只重设 downX/downY 与 offset baseline，不把首帧 delta 计入 scrollOffsetPx，后续 MOVE 才更新 offset。
- 回归源码：ReaderView contract 锁定起点重置先于 offset 更新，offset 更新仅位于后续 MOVE 的 else 分支；任务724速度采样仍早于 slop gate。

## 第二类阅读器迁移进度（任务 725）

- 连续滚动首次越阈不再额外跳动，后续 MOVE 才产生滚动增量；任务720–724 pointer handoff、速度采样、Euclidean slop 与默认 yVelocity 指针保持不变，旧 renderer/fallback 保留。

---

# 2026-12-27｜迁移横向翻页上游滑动阈值与起点重置（第二类专属编号 719）

- 专属编号719：Canvas 横向翻页改用上游 dx²+dy² 严格阈值；AppConfig 接通既有 pageTouchSlop 偏好，默认使用 Android scaledTouchSlop。首次越阈时以 centroid 重设拖动起点，首帧偏移归零。
- 回归源码：新增 Euclidean gesture helper JVM 测试；扩展 ReaderView contract，并修正任务717中已过期的单指坐标断言。未运行验证。

## 第二类阅读器迁移进度（任务 719）

- 横向 cover/slide/simulation 的 drag-start gate 与起点重置已按固定上游接入 Canvas 生产触摸路径；连续滚动 pointer lifecycle 未改，旧 renderer/fallback 保留。

---

# 2026-12-27｜迁移旧阅读器横向翻页多指焦点（第二类专属编号 718）

- 专属编号718：固定 Legado HorizontalPageDelegate 使用所有活动指针的平均焦点，POINTER_UP 时排除即将抬起的 pointer；Canvas 横向拖动、反向切页和仿真触点现统一使用同一焦点。
- 回归源码：扩展 ReaderView JVM contract，锁定指针平均、POINTER_UP 排除规则与横向拖动接线；未运行验证。

## 第二类阅读器迁移进度（任务 718）

- 已将旧横向翻页多指焦点算法接入 Canvas 触摸生产路径；连续滚动独立指针生命周期未改，旧 renderer/fallback 保留。

---

# 2026-12-27｜迁移旧阅读器横向拖动反向切页手势（第二类专属编号 717）

- 专属编号717：固定 Legado 旧 HorizontalPageDelegate 支持拖动越过起点后反向切换相邻页；Canvas ReaderView 现于 ACTION_MOVE 中同步切换 target、拖动原点、偏移与仿真角点，并为新目标请求图片。
- 回归源码：扩展 ReaderView JVM contract，锁定 NEXT/PREV 反向检测、目标边界、触点/偏移重置和新目标图片请求；未运行验证。

## 第二类阅读器迁移进度（任务 717）

- 已将旧横向翻页的中途反向拖动行为接入 Canvas 实际触摸生产路径；旧 renderer/fallback 保留。

---

# 2026-12-27｜HTML ButtonSpan 完整映射为单一 Canvas 操作列（第二类专属编号 716）

- 专属编号716：修复完整 label ButtonSpan 被 HTML producer 按 code point 多次消费的问题；按 ReplacementSpan 的真实 start/end 一次消费完整按钮范围，输出一个覆盖完整测量宽度的按钮操作列。无效或跨 StaticLayout 行边界的 span 安全回退。
- 回归源码：新增多字中文按钮 instrumentation，锁定单列数量、完整 label/action、实际点击宽度和 UTF-16 章节位置；新增 JVM contract 锁定完整 span range 消费与单列分支。

## 第二类阅读器迁移进度（任务 716）

- HTML ButtonSpan 的完整 ReplacementSpan → StaticLayout → 单一 Canvas ButtonColumn → ReaderView 绘制/触摸/无障碍回调链已补齐源码。

---

# 2026-12-27｜MathML mspace 保留 nobreak 换行约束（第二类专属编号 712）

- 专属编号712：mspace 增加受限 linebreak 属性；auto 保留 U+200B 断行机会，nobreak 在 ReplacementSpan 两侧插入 U+2060 WORD JOINER，继续经 ReplacementSpan/StaticLayout/Canvas 测量。newline/goodbreak/badbreak 不伪装为原生支持，保持 fallback。
- 回归源码：parser 覆盖 marker/advance/source anchor/不支持模式；producer 覆盖 WORD JOINER measured Canvas column；JVM contract 锁定 break-mode gate。验证未运行。

## 第二类阅读器迁移进度（任务 712）

- MathML mspace 的 nobreak 语义已接入 native text-layout marker；其他需要强制换行或断行优先级的模式继续安全回退。

---

# 2026-12-27｜MathML mspace 按字体 x-height 解析 ex 长度（第二类专属编号 711）

- 专属编号711：mspace width/height/depth 引入 em/ex 有界长度模型；ex 由本次 TextPaint 的小写 x glyph bounds 解析，不固定近似为0.5em。原有 em、mu 与命名间距保持。
- 回归源码：parser 覆盖 ex 宽度/高度/深度；producer 覆盖实际 Canvas advance 与行几何；JVM contract 锁定 ex 模型和 glyph-bounds 生产路径。

## 第二类阅读器迁移进度（任务 711）

- 合法 ex 尺寸进入 native ReplacementSpan → StaticLayout → Canvas 测量链；其他未支持长度单位仍安全回退。

---

# 2026-12-27｜MathML mspace 垂直度量保留字体基准行高（第二类专属编号 710）

- 专属编号710：MathMlSpaceSpan 不再覆盖 ReplacementSpan 收到的字体基准 FontMetricsInt；ascent/descent 按 baseline-relative height/depth 向外合并，top/bottom 保持外包范围，leading 保留。
- 回归源码：parser 覆盖大尺寸扩展、小尺寸保留基准度量；producer 覆盖小尺寸 mspace 不压缩正文行高；JVM contract 锁定合并规则。

## 第二类阅读器迁移进度（任务 710）

- 修复任务709垂直留白接入后的行度量回归风险；小尺寸 mspace 不再压扁同一行普通文字的字体度量。

---

# 2026-12-27｜MathML mspace 垂直尺寸接入原生行度量（第二类专属编号 709）

- 专属编号709：将 mspace width/height/depth 转为有界尺寸 metrics；ReplacementSpan 将 height/depth 写入 baseline-relative FontMetricsInt，StaticLayout 测量真实行高，HTML producer 沿原 measured line geometry 发布到 Canvas。
- 回归源码：parser 覆盖 FontMetrics、source map 与非法尺寸边界；producer 覆盖行高增量；JVM contract 锁定生产接线。

## 第二类阅读器迁移进度（任务 709）

- mspace 不再只支持水平 advance；合法 height/depth 已进入原生 Span/StaticLayout 行度量。自闭合 TagSoup 生命周期与原始 UTF-16 映射保持，未知尺寸继续安全回退。

---

# 2026-12-27｜修复 MathML mspace 自闭合元素的 TagSoup 生命周期（第二类专属编号 708）

- 专属编号708：mspace 空元素不再依赖 TagSoup closing callback；opening callback 立即生成 U+200B + ReplacementSpan，防止自闭合元素 advance 丢失和 MathMlFrame 残留。mfrac/mroot/mfenced 中 mspace operand 的分隔符顺序保持。
- 回归源码：显式/自闭合、连续不同宽度空元素、source anchor、后随格式空白及 producer 实际测量宽度。

## 第二类阅读器迁移进度（任务 708）

- 修复任务707的真实生命周期缺口：Android Html.fromHtml/TagSoup 对 MathML 自闭合空元素不保证 end callback；将 marker/ReplacementSpan 生成移动到 opening callback，避免未闭合 frame 干扰后续节点。保持 HTML5 prepass 宽度校验、有序 queue、StaticLayout 与 Canvas 测量链。

---

# 2026-12-27｜受限 MathML mspace 水平 advance 接入 Canvas（第二类专属编号 707）

- 专属编号707：活动 MathML allowlist 增加空元素 mspace（忽略 root 外及 template 惰性内容）；仅接受 width 缺省/0、非负且不超过16em的 em/mu 或命名水平间距。TagHandler 生成 U+200B marker 并附加 MathMlSpaceSpan(ReplacementSpan)，StaticLayout 按 textSize 计算真实 advance，HTML producer ReplacementSpan allowlist 放行后读取 measured column 几何进入 Canvas；source-map 按显式闭合/自闭合标签边界映射 marker。
- 安全边界：不接受 height/depth、负 advance、px/pt/%/未知单位、额外属性或非空内容；不改变原始 HTML 和源 UTF-16 坐标，旧 WebView fallback 保留。
- 回归源码：parser instrumentation 覆盖实际 span advance、source anchor、root 外/惰性 MathML 隔离及拒绝边界；producer instrumentation 覆盖 Canvas measured column 宽度；JVM contract 锁定真实生产接线。

## 第二类阅读器迁移进度（任务 707）

- 任务707：受限 MathML mspace 水平 advance 接入 Canvas；空元素（含自闭合形式）通过 U+200B generated marker + ReplacementSpan 进入 StaticLayout，支持缺省/0、非负且不超过16em的 em/mu 与命名间距，producer 按真实测量几何发布不可见空白列；source map 锚定结束标签。垂直尺寸/负 advance/未知单位/额外属性继续 fallback。
- 任务706：MathML mphantom 的1..32个非空受限表达式内容接入 MathMlPhantomSpan marker；producer 显式透明绘制色并抑制装饰/背景/链接，保留字符、UTF-16 source map、测量宽度和 Canvas 行布局，普通兄弟文本保持可见。
- 任务705：mfenced 的1..32个直接 operand 复用 bounded validExpression，支持 token、mrow、mfrac/msqrt/mroot 和嵌套 mfenced。
- 任务704：默认无属性 mfenced 支持1..32个直接 token，逗号插入前一 operand 结束边界并保留标签间空白。
- 任务703：msup/msub/mover/munder 的 base 支持直接 token 或一层 token-only mrow，script Span 仅作用于第二个直接 token。
- 任务702/701/700/699：默认 mfenced 双 token、非 accent mover/munder、受限嵌套表达式及空操作数门禁已迁移。
- 任务698/697/696/695/694：受限 mroot、mfrac/msqrt、简单上下标、MathML token/row 与安全 inline SVG 几何子集已接入原生 Canvas。
- 历史边界快照（2026-12-27）：当时 Canvas 是正常阅读主路径，DOM-only/JS 页面、完整 HTML5/SVG/MathML/特殊资源及部分高级 CSS 尚有兼容依赖；当时的“保留旧 reader fallback”判断已被用户2026-12-28明确授权覆盖，并由任务818/819执行退役。



# 2026-12-27｜MathML mphantom 透明墨迹迁移（第二类专属编号 706）

- 专属编号706：受限 mphantom 接入 Canvas；对1..32个非空可见表达式内容应用 MathMlPhantomSpan marker，producer 显式透明 textColor 并抑制装饰/背景/链接，保留 Spanned 文本、source map、StaticLayout 测量宽度与行布局。
- parser instrumentation 覆盖透明 Span、源坐标、普通兄弟颜色、空内容和33项拒绝；producer instrumentation 覆盖透明列仍参与测量、后续普通文本保持可见；JVM contract 锁定实际 allowlist/TagHandler/producer 路径。
- 仅静态审查；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。旧阅读器主体与 WebView fallback 保留。下一条第二类专属编号707。

# 第二类阅读器历史总边界复审（2026-12-27，任务674；已被后续用户授权覆盖）

- 已有生产调用链记录：阅读器键盘/滚轮/手势/自动翻页/九宫格/进度/本书搜索（553–564）；选区、朗读、词典、书签、高亮编辑与备注（586–606及后续）；WebView host 与 AdBlock/AdMark JS lease、URL/document fence、异常/并发隔离（546–551、631–635）；HTML 属性/tokenizer/raw-text/template/foreign-content/base URL/图片资源（511–532）；DOM 书签 ID/source UTF-16/旧 scrollY 兼容（622–625）。
- 原生 Canvas CSS 已接入受限子集，近期覆盖 text-shadow/currentColor/em、text-decoration thickness/owner font-size、font-variant-caps、普通 font-style oblique、@font-face oblique face descriptor、CSS Fonts 4 方向性角度匹配（含 0deg 分支）与请求角度残余倾斜；复杂语法继续 fail-closed 到 WebView。
- 尚未完成：DOM-only/JS 驱动页面的原生替代；完整 HTML5/SVG/MathML/特殊资源等价证明；多重 text-shadow、from-font、现代颜色语法和部分 CSS feature cascade；旧 DOM/像素位置及历史书签兼容的完整设备验收。
- 历史判断（2026-12-27）：当时认为 WebView fallback、DOM 净化注入和历史位置迁移链仍必要。当前正文 reader WebView fallback/host/DOM renderer 已由任务818/819删除；第四类非 reader WebView adapter 仍独立保留。
- 当前退役状态（2026-12-29）：用户已授权先退役正文 reader WebView renderer/fallback；任务818/819已完成物理删除。不支持的正文/翻页模式在 Canvas 中明确提示，不恢复旧 renderer。继续迁移高级 CSS/HTML/资源/朗读/交互；非 reader WebView 与第四类 adapter 保留。
- 验证状态：本任务仅完成静态源码/测试/调用链审查，未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类/APK。源码静态审查不等同运行验收。

## 第二类阅读器迁移进展（任务 674）

- 补齐用户 CSS profile 的 important priority 闭环：ReaderCssDocument sanitizer 先剥离终端 marker 校验受限属性值，规范化后保留 `!important`；native projection 对剥离后的值执行 gate；新增 JVM 与 Android 真实 profile → additionalCss → HTML cascade 回归源码。验证未运行。

## 第二类阅读器迁移进展（任务 673）

- 修正 CSS declaration priority 标记解析：支持标准允许的 `! important` 空白形式，与 `!important` 一致进入重要声明级联；补充 stylesheet specificity 与 inline important 优先级 instrumentation 回归源码。验证未运行。

## 第二类阅读器迁移进展（任务 672）

- 修复 CSS 继承链缺口：子元素只覆盖 font-family、未覆盖 font-style 时，若继承 oblique，则将继承角度传入子级 native CSS span，使新字体族能选择自己的 oblique @font-face 或同角度 synthetic skew。
- 新增 Android parser instrumentation 源码，覆盖父级 exact-angle oblique face 与子级 family override；同步第二类索引、quick-start、字体 CSS 说明及任务登记簿。

## 第二类阅读器迁移进展（任务 671）

- 按 CSS Fonts 4 §5.2 收口离散静态 @font-face 的 normal/italic/oblique 样式阶段：normal 请求优先非负 oblique，italic 请求在缺少 italic face 时按正向 oblique 阶段回退，之后再进入 CSS 字重匹配；非零 oblique 请求将 authored oblique:0deg 留在非正向 oblique 回退阶段。
- normal/italic 样式请求若选中 authored oblique face，保留该字体面本身，不将其重新构造成合成 normal/italic Typeface。同步 resolver、matcher 回归源码、第二类索引、quick-start、字体 CSS 说明与专属登记簿。

## 第二类阅读器迁移进展（任务 670）

- 修正 @font-face oblique 0deg 边界：按 CSS Fonts 4 §5.2 的 0deg 至小于11deg分支，正向 oblique faces 按角度升序先于 normal synthetic fallback；之后依次 italic、负向 oblique。补充 0deg descriptor 与 matcher 回归源码。

## 第二类阅读器迁移进展（任务 669）

- 按 W3C CSS Fonts 4 §5.2 修正 @font-face oblique 面匹配：正负角度镜像方向搜索，11deg 阈值决定同方向候选顺序；同方向缺失时优先 normal face 并由现有 TextPaint synthetic skew 达成请求角度，其次 italic，反方向 oblique 最后回退。角度阶段优先于字重阶段；选中 italic fallback 时保留 Typeface italic 属性。
- 更新 JVM matcher 回归，覆盖正负角度、阈值、fallback 与角度/字重顺序；原有 Android Spanned/TextPaint/residual shear instrumentation 保留。验证未运行。
## 第二类阅读器迁移进展（任务 668）

- 修正 @font-face oblique 最近字体面与请求角度不一致时残余 shear 被清零的问题；现在按目标角度与选中 face descriptor 的 skew 系数差补偿，exact match 不增加 synthetic skew。新增 JVM 与 Android Spanned/TextPaint 回归源码；验证未运行。

## 第二类阅读器迁移进展（任务 667）

- @font-face oblique descriptor 已进入原生字体面模型与真实 Spanned/Canvas 测量链；支持默认14deg及单一有界deg角度，按字重/角度选择，选中 oblique face 不重复 synthetic skew。角度范围/非deg/超范围等仍 fail-closed。源码与回归已补，Gradle/JUnit/Instrumentation/API28/35/CI/APK 未运行。

## 第二类阅读器迁移进展（任务 666）

- 修正第二类索引、登记簿与 quick-start 的最新任务编号滞后；仅同步文档，不改变生产行为。验证未运行。

## 第二类阅读器迁移进展（任务 665）

- 修正普通 CSS oblique 已在生产 Spanned/Canvas 链支持、但 Android instrumentation 仍按旧契约要求 fallback 的矛盾；回归现在检查 stylesheet/inline 的实际 TextPaint skew，并保留非法角度 fail-closed。生产代码未改。

## 第二类阅读器迁移进展（任务 663）

- 普通 CSS font-style 支持 synthetic oblique：默认14deg或单一 bounded deg 角度，最终进入 TextPaint.textSkewX/Canvas；@font-face oblique descriptor 仍安全 fallback。

## 第二类阅读器迁移进展（任务 662）

- 原生单层 text-shadow 支持 bounded px/pt/em；em 在每个 measured text run 的字号上解析，currentColor 在该列最终文字色上解析；多层/复杂 CSS 继续 WebView fallback。

## 第二类阅读器迁移进展（任务 661）

- text-decoration-thickness 的 em/百分比按产生装饰线的 originating element 字号解析；父级装饰跨越不同字号子元素时保持同一固定粗细，owner font-size 由完整装饰 span 的字号跨度解析。

## 第二类阅读器迁移进展（任务 660）

- 原生 text-decoration-thickness 增加 em 单位；任务661已纠正解析基准，em/% 按 decoration originating element 字号换算，父级装饰跨不同字号子元素保持固定粗细；px/pt/%/auto/0 保持既有路径。

## 第二类阅读器迁移进展（任务 659）

- 原生 CSS font-variant-caps 已覆盖 normal/small-caps/all-small-caps/petite-caps/all-petite-caps/unicase/titling-caps，并映射到对应 OpenType features；与 font-feature-settings 混用保持 fail-closed，避免当前原生级联误覆盖。

## 第二类阅读器迁移进展（任务 658）

- CSS text-shadow 的 currentColor 依照 CSS Color 4 保持关键字语义：继承到子元素后按子元素自身 color 解析；Canvas 在每个 measured text column 的最终 paint color 确定后设置 shadow。
- 任务657曾固化声明元素颜色，已由658撤销；显式阴影颜色与 none 重置语义不变。复杂/多重阴影继续保留 WebView fallback。

## 第二类阅读器迁移进展（任务 657）

- CSS text-shadow 的 currentColor 已按声明元素的 computed color 解析并随继承阴影保持；子元素只改变 color 不会改写父级阴影，子元素自行声明阴影时按自身颜色解析。
- 仍只对单层受限语法走 native Canvas；多层/复杂 CSS 保持 WebView fallback。

## 第二类阅读器迁移进展（任务 656）

- 单层 CSS text-shadow 已进入 native CSS profile gate、Spanned 非度量 marker、measured HTML column 与 Canvas TextPaint；显式 none 可覆盖父级阴影，currentColor 在绘制时按最终文字颜色解析。
- 多重阴影及不支持的 CSS 语法继续 fail-closed 到独立 WebView fallback；该迁移不改变正文测量、UTF-16/sourceLayoutMap、链接/图片命中区域。

# 第二类专属编号 651｜补齐替换规则 Sora 编辑器的查找替换与基础编辑操作

- 日期：2026-12-26；基线 main：`dda58e33324e20bff987c7020e996d99fa5cc84d`；承接任务650；固定 Legado 上游：LegadoTeam/legado@`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游对照：固定版本 `CodeEditActivity` 为 Sora 编辑器提供查找/正则查找、上一个/下一个、当前匹配替换、全部替换、全选、撤销/重做；安全 textarea 分支不显示这些 Sora 专属操作。
- 修复：在替换规则匹配表达式/替换脚本的 Sora 全屏编辑器中加入可折叠查找替换面板，支持普通/正则查询、匹配导航、当前替换和全部替换；加入全选、撤销、重做操作。正则语法错误会停止当前搜索并显示提示；关闭 Dialog 时停止搜索后释放 Sora editor。
- 边界：仅 Sora 路径开放编辑工具；超长/组合字符安全 WebView textarea 与普通 EditText fallback 保持最小纯文本编辑，避免在不具备 Sora searcher 的分支暴露无效操作。未迁移 CodeEditActivity 的主题/字体全局设置、自动换行偏好、语法诊断、格式化、键盘工具、curl 转换器；debug/login source action 与替换规则编辑无关，不迁入。
- 回归源码：扩展 `ReplaceRuleEditorActivityContractTest`，锁定 SearchOptions、正则错误处理、匹配导航、替换/全部替换、全选、撤销/重做及 Dialog dismiss 清理。
- 验证：仅完成 GitHub 当前源码与 pinned upstream 静态对照及生产调用链审查；未运行 Gradle、Kotlin 编译、JUnit、Instrumentation、API28/35、第一层 CI、第二层八大类或 APK 构建。未修改 workflow、未访问服务器、未操作原始 APK/数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：652。

---

## 第二类阅读器迁移进展（任务 650）

- 替换规则匹配/替换内容全屏编辑接入 Sora Editor 0.24.6 + TextMate JavaScript grammar；迁入 RuntimeObjectCompletionLanguage 的 java/source/config/cookie/cache/book/chapter 成员补全；超长/组合字符改走禁网本地 WebView textarea，Sora 初始化失败回退 EditText。
- Dialog 生命周期显式 release；保存回写原字段，复用现有预览与 catalog 保存调用链。
- 静态审查；验证未运行。

---

## 第二类阅读器迁移进展（任务 649）

- 修正 CSS 历史边界：overline longhand 已由任务581接入；double/wavy text-decoration-style 已由任务637接入，组合 shorthand 已由任务638接入。
- 保留未知/非法 token、重复/冲突组件及无 decoration owner 的独立 style fail-closed；旧 WebView fallback 不变。
- 仅文档同步；未运行验证。

---

## 第二类阅读器迁移进展（任务 648）

- 校准词典查询与 Markdown 图片功能的历史缺口：多词典标签（593）、HTML onclick/图片回调（594/595）、Markwon Markdown/表格/Glide 图片（598）、Markdown 图片长按（600）均已接通。
- 明确 pinned Markdown setMarkdown 不支持自定义 button callback；只在普通 HTML 分支执行 TextViewTagHandler/DictRule.buttonClick，不增加无上游依据的语法。
- 修正历史“未迁移”与 Markwon 依赖未声明的过期描述；仅文档同步，未运行验证。

---

## 第二类阅读器迁移进展（任务 647）

- 对第二类历史进度做交叉核对：选区菜单配置（596）、选区书签与摘录/备注（587/599/613）、高亮样式/备注/快捷操作/全书管理（601–609）、替换规则编辑器与长文本编辑（610/612）均已有生产调用链和任务记录。
- 修正历史记录中仍称上述功能“尚未迁移”的过期表述；明确 Badcat 原生 UI、SharedPreferences 单一 owner 与不复制 Sora CodeEditor 的真实边界。
- 仅文档同步；未运行验证，旧 WebView fallback 保留。

---

## 第二类阅读器迁移进展（任务 646）

- 日期：2026-12-26；基线 main：`68b50d60f13e57b84bae2cf0238a1bdc54e3be42`；承接任务 645；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复 Glide-owned Bitmap 暂存于 ReaderView LRU 时，entryRemoved 未释放对应 CustomTarget 的生命周期缺口。现在按 cache key 追踪 Glide-owned target，淘汰/替换时先解除旧 target 再 Glide.clear；onLoadCleared 只允许当前 key owner 删除缓存，防止旧回调误删新 Bitmap；章节清理显式清空关联表，防止 generation fence 让旧回调跳过清理。
- 新增 LRU 淘汰/替换 target 生命周期 contract。验证未运行；旧 WebView fallback 保留。

---

## 第二类阅读器迁移进展（任务 645）

- 修复 Glide CustomTarget 在 onLoadFailed 后未显式 clear 的生命周期泄漏；失败 target 在无 fallback 早退或启动 ImageProvider/SVG fallback 前均被释放。
- 新增失败回调顺序 contract。静态审查，Gradle/JUnit/Instrumentation/API28/35/CI/APK 未运行；旧 WebView fallback 保留。

---

## 第二类阅读器迁移进展（任务 644）

- 日期：2026-12-26；基线 main：`e55d0f5493317695ef9179eba4a6d7ab440cb1fd`；承接任务 643；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对齐 pinned `TextHtmlColumn.draw()` 的链接呈现：URLSpan 的 linkUrl 与 UTF-16 span 范围已由 producer 保留，但原生 Canvas 漏掉默认 underline。ReaderView 现在对链接列设置 Paint underline；若同列已有原生 CSS underline marker，则由 CSS decoration run 绘制，避免重复。
- 新增 producer instrumentation 对链接 URL/span UTF-16 元数据的断言，并扩展 ReaderView contract 锁定真实绘制决策。
- 验证未运行；未修改总必读清单（验证结果写入需单独授权）；旧 WebView fallback 保留。

---


---

## 第二类阅读器迁移进展（任务 642）

- 日期：2026-12-26；基线 main：`365807e9cc93ecc3bc69fb8b9212e131741b618f`；承接任务 641；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对齐上游 measured HTML column 的非负宽度契约：零 advance 且有 decoration 的 code point 现在允许进入 Segment/run，避免 Segment 严格正宽校验引发绘制异常；同样式零宽列可维持连续 dash/wave phase，paint 元数据变化仍分段。
- 保持任务641对零宽未装饰列的显式 barrier；新增零宽 decorated column 连续合并/元数据隔离回归源码。
- 验证未运行；未修改总必读清单（验证记录写入需单独授权）；旧 WebView fallback 保留。

---

## 第二类阅读器迁移进展（任务 641）

- 日期：2026-12-26；基线 main：`eb9e966eb7c26168e515f40a5571745d8660a14d`；承接任务 640；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复 CSS decoration run merge 只看几何相邻的问题：上游 Spanned 列表可能含零宽未装饰列，几何坐标连续不代表逻辑文本连续。ReaderView 按完整 typed-column 序列生成 breakBefore barrier，run builder 在 barrier 处 flush。
- 新增零宽未装饰列阻断回归源码，并更新 ReaderView 生产调用链契约；旧 WebView fallback 保留。
- 验证未运行，未修改总必读清单（其明确要求验证结果写入需单独授权）。

---

## 第二类阅读器迁移进展（任务 640）

- 日期：2026-12-26；基线 main：`9d1ad53c5aed9ac281d3dbd8e896c8ca674abf7c`；承接任务 639；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复 Canvas 原生 CSS dotted/dashed/wavy 装饰线按逐 code point 列绘制时反复重置 path/dash phase 的缺陷；按几何相邻、方向一致和装饰 paint 元数据一致性合并连续 run，再由真实 ReaderView Canvas painter 绘制。
- 新增 run builder JVM 回归源码，覆盖 LTR/RTL 连续合并及 gap、颜色、线型、基线、装饰类型边界；同步生产 ReaderView 接线契约。
- 本条只登记实现范围；验证状态按独立授权边界处理。旧 WebView fallback 保留。

---

## 第二类阅读器迁移进展（任务 639）

- 日期：2026-12-26；基线 main：`9b55478e00970291c8ccab484fd047ed5ed96498`；承接任务 638；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：任务638将 `none` 作为只能独立出现的 shorthand 值，因而拒绝 `text-decoration:none wavy #123456 2px`。CSS shorthand 的 line 组件可取 `none`，并与 style/color/thickness 组件组合；但 `none` 不可与 underline/overline/line-through 等其他 line 值并列。
- 根因二：HTML parser 的 RGB(A) 解析将 RGB 通道越界值静默 clamp 到 0..255、alpha 越界 clamp 到 0..1；alpha 畸形（例如 `0..5`）还可能因浮点解析失败而退化为不透明色。native CSS profile gate 仅做宽松正则检查，存在 gate/parser 语义偏差。
- 修复：CSS native gate 与 Spanned parser 均把 `none` 作为可与非 line 组件组合的 line 组件；重复 none、none+其他 line 值继续拒绝。RGB 通道严格限制 0..255，alpha 严格限制 0..1，alpha 数字语法收紧；非法颜色返回 unsupported 并走既有 WebView fallback，不再 clamp/静默替换。同步校正 native gate 的颜色 token 语义。
- 实际调用链：ReaderCssDocument.renderNativeRules → isNativeTextDecorationShorthandValue / isNativeDecorationColorToken → stylesheet/inline CSS cascade → parseCssSpanSpec / parseCssColor → decoration spans → LegadoPageHtmlLayoutProducer measured columns → LegadoPageReaderView Canvas。
- 回归源码：JVM ReaderCssDocumentTest 覆盖 none+style/color/thickness 放行、none+line/重复 none 拒绝、越界 RGB 与非法 alpha 拒绝；Android LegadoPageHtmlSpannedParserTest 覆盖 none shorthand marker 不生成线、style/thickness/color marker 正常传递、有效 alpha 0.5/1.0 与非法 RGB(A) fail-closed。 Android LegadoPageHtmlLayoutProducerTest 另锁定 none 组合经 measured column 保留样式/颜色/厚度但不产生装饰线。
- 上游对照：固定上游 `TextChapterLayout.kt@330e606c` 继续将 HTML 解析为 Spanned 并交给 StaticLayout；本次修复位于 Badcat CSS profile/parser 扩展，不改变 Legado 分页、StaticLayout、UTF-16 source map 或正文模型契约。
- 边界：不扩大 CSS 功能范围；保留现有受限 RGB(A) 逗号语法、颜色名称/hex/currentColor 支持；现代 slash-alpha、百分比 RGB 通道和颜色空间语法仍 fail-closed。旧阅读器主体与 WebView fallback 保留。
- 验证：生产源码、native gate/parser 规则和回归源码静态复核；Gradle/Kotlin 编译、JVM JUnit、Android instrumentation、API28/35、第一层 CI、第二层八大类与 APK 均 NOT RUN；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：640。

---

## 第二类阅读器迁移进展（任务 638）

- 日期：2026-12-26；基线 main：`e935e96bfcdd929f332ae750c5529d04aa2edb6d`；承接任务 637；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：任务 580 已迁移 `text-decoration-color/style/thickness` 独立 longhand，任务 581 已迁移 `text-decoration-line`；但 `text-decoration` shorthand 仍只接受 line token。合法组合值（例如 `underline wavy #123456 2px`）会被 native profile gate / HTML parser 拒绝，无法进入 Canvas 原生排版。
- 上游对照：固定上游 `TextChapterLayout.kt` 仍以 `htmlContent.parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT, tagHandler)` 生成 Spanned 并交给 StaticLayout；组合 shorthand 的 CSS 扩展属于 Badcat ReaderCssDocument/Spanned/Canvas 层，不修改 Legado 分页、测量或正文模型契约。
- 修复：解析器按括号/引号边界切分 shorthand token，允许 line（underline/overline/line-through）、style（solid/double/dotted/dashed/wavy）、color（currentColor、Android 可解析颜色、受限 rgb/rgba）和 thickness（auto、0、px、pt、%）以任意顺序组合；line 分量允许省略并按 CSS 初始 none 处理，shorthand 自身建立装饰属性 owner；同一分量重复、冲突、none 混用和未知 token 继续 fail-closed。shorthand 先重置前置 longhand，再将显式组件传入既有无度量影响的 marker；同一声明块后续 longhand 仍可覆盖。
- Native CSS profile：同步校验相同 shorthand token 集合与厚度上限（绝对值 4096、百分比 1600），避免 profile gate 接受而 HTML parser 随后拒绝。
- 实际调用链：CSS profile / source stylesheet / inline style → ReaderCssDocument.sanitizeDeclarations/renderNativeRules → HTML cascade → parseCssSpanSpec → CssTextDecoration{Style,Color,Thickness}Span → LegadoPageHtmlLayoutProducer → LegadoPageHtmlColumn → LegadoPageReaderView Canvas painter。
- 回归源码：ReaderCssDocumentTest 覆盖组合 shorthand 放行、非法重复组件/未知 token 拒绝；LegadoPageHtmlSpannedParserTest 覆盖任意顺序、rgba/currentColor、px/pt/%/auto、冲突拒绝和 source map；LegadoPageHtmlLayoutProducerTest 覆盖 shorthand marker 到 measured column 的样式/颜色/厚度与 UTF-16 source offset。
- 边界：不支持 from-font、calc()、现代 slash-alpha/颜色空间语法；这些继续 fail-closed 并保留 WebView fallback。未改变 StaticLayout、正文 UTF-16、图片/链接坐标和阅读器状态。旧阅读器主体与 WebView fallback 保留。
- 验证：源码/差异静态复核；Gradle/Kotlin 编译、JUnit、Android instrumentation、API28/35、CI、APK 均 NOT RUN；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：639。

---

## 第二类阅读器迁移进展（任务 637）

- 日期：2026-12-26；基线 main：`e270875db54baeb878eb9c0b8c6d0e3eee82fe11`；承接任务 636；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游/现状差异：固定上游 `TextChapterLayout.kt` 将 `<usehtml>` 内容交给 Android HtmlCompat/Spanned 与 StaticLayout 测量；CSS decoration style 的绘制属于 Badcat 原生 HTML/CSS 扩展。任务578先接通 solid/dotted/dashed，后续任务637已补齐 double/wavy 的 native CSS projection、Spanned marker 和 Canvas painter。
- 修复：CSS profile native gate 与 HTML CSS parser 现在接受 double/wavy；非度量 `CssTextDecorationStyleSpan` 和 measured `LegadoPageHtmlColumn` 校验同步扩展；Canvas painter 对 double 绘制双平行线，对 wavy 使用有界半波 Path，underline/line-through/overline 共用同一线型绘制入口。
- 实际调用链：CSS profile / inline style / stylesheet → ReaderCssDocument native projection → HTML declaration cascade / parseCssSpanSpec → CssTextDecorationStyleSpan → LegadoPageHtmlLayoutProducer → LegadoPageHtmlColumn.decorationStyle → LegadoPageReaderView.drawCssDecorationLine → Canvas。
- 状态与边界：保留同元素 decoration owner、shorthand reset 顺序、unknown style fail-closed；绘制只影响装饰线，不改变 StaticLayout、正文 UTF-16/sourceLayoutMap、图片/链接坐标和触摸范围。旧 WebView renderer/fallback 与旧阅读器主体保留，不宣称 CSS/HTML 全量等价。
- 回归源码：ReaderCssDocumentTest 覆盖 native profile 放行 double/wavy、拒绝 blink；LegadoPageHtmlSpannedParserTest 覆盖 double/wavy marker、source map 和未知值拒绝；LegadoPageHtmlLayoutProducerTest 覆盖 marker 到 measured column；LegadoPageReaderViewContractTest 锁定双线与波浪 Path 生产绘制分支。
未修改 workflow、未访问服务器、未操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：638。
 
## 第二类阅读器迁移进展（任务 635）

- 补齐 ScopedWebViewJavascriptExecutor 的异常与 callback once 回归：JS 开启同步失败后可释放 lease 并允许下一请求；重复旧 callback 不会提前释放另一条并发 lease。
- 仅回归源码变更，静态审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。详情见 `docs/task-registers/02-READER-635.md`。

---

## 第二类阅读器迁移进展（任务 634）

- WebView 临时 JS lease 开启窗口的内容边界已追踪：章节文本/书名/章节名经 escape，ReaderHighlightMarkup 生成的正文/标题 markup 对文本片段转义，用户 CSS 继续走 allowlist；未发现原始书源 HTML 直接透传到 fallback document。
- 新增恶意 script/img onerror/a javascript URL 生产 builder 回归与 Activity 接线契约源码；仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。详情见 `docs/task-registers/02-READER-634.md`。

---

## 第二类阅读器迁移进展（任务 633）

- 修复 task631 的 JS lease 并发恢复竞态：最后一个请求恢复原始设置期间，新请求不能提前读取旧的临时启用状态；导航失效与 callback once 门禁继续保留。
- 新增 latch 并发回归源码；仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。详情见 `docs/task-registers/02-READER-633.md`。

---

## 第二类阅读器迁移进展（任务 632）

- 将多词典规则选择条替换为 pinned DictDialog 风格 Material TabLayout；<=4 个规则 fixed/fill，更多规则 scrollable/center；tab selected 继续走既有 DictRule.search 和 dialog generation fence。
- 校准 task586/587/589/592 过期边界：替换规则原生编辑器、书签双字段、全书高亮管理和词典 Markdown/图片能力已由后续任务迁入；Markdown 自定义 button callback 不属于 pinned 上游能力。

---

## 第二类阅读器迁移进展（任务 631）

- 旧 WebView 的 DOM 锚点/朗读高亮/选区定位脚本与 AdBlock/AdMark 注入共用受控 JavaScript lease；只在内部脚本执行期间启用，支持并发、导航失效和迟到回调隔离。
- purification 匹配仍使用原始 source URL，文档身份 fence 改用 `loadDataWithBaseURL` 对应的 reader base URL，避免错把两个 URL 当成同一身份。
- 新增 lease 单元回归与 Activity/adapter 调用契约；API28/35 WebView 运行时尚未验证。详情见 `docs/task-registers/02-READER-631.md`。

---

## 第二类阅读器迁移进展（任务 630）

- 将 bookmark、viewport、legacy-scroll migration、highlight 等 pending anchor 的成组清理迁入 LegacyReaderDomAnchorState，并接入真实 Activity 调用链。
- clearPendingViewport 默认保留 scrollY；旧 fallback 清理继续使用 expectedAnchor + itemId + offsetPx，避免误删更新后的同段落视口。

---

## 第二类阅读器迁移进展（任务 629）

- 修正 task628 新增 state-owner 回归被错误嵌入另一个测试函数体的问题；三个 JUnit 测试现为类级同级方法，避免测试源码编译失败。
- 生产代码不变；测试源码结构静态复核，未运行编译或测试。
- 详情见 `docs/task-registers/02-READER-629.md`。

---

## 第二类阅读器迁移进展（任务 628）

- WebView 异步恢复完成回调现在携带其发起时的 expectedAnchor；如果新 rerender/Canvas hand-off 已替换 fallback anchor，旧回调不得清除新状态。
- state owner 仅在 expectedAnchor 仍匹配时清理身份快照；当前 viewport 仍要求 itemId+offsetPx 精确匹配。
- 回归覆盖同段落新 offset/新正文快照被旧回调保留；详情见 `docs/task-registers/02-READER-628.md`。

---

## 第二类阅读器迁移进展（任务 627）

- 修复旧 WebView fallback 锚点清理竞态：只清除与旧快照 itemId、offsetPx 均相同的视口；同一段落但已更新 offset 的新滚动位置保留。
- 扩展 state-owner 回归，覆盖精确匹配清理、同段落新 offset 保留和不同段落保留。
- 具体调用链与验证边界见 `docs/task-registers/02-READER-627.md`。

---

## 第二类阅读器迁移进展（任务 626）

- 将 WebView/native Canvas 交接期间的 pending scroll、bookmark、viewport、legacy-scroll migration、native fallback 与高亮定位状态迁入独立 LegacyReaderDomAnchorState，并接入 Activity 实际读写调用链。
- Activity 仍拥有章节/documentVersion/URL/lifecycle fence；不改变进度/书签持久化格式，不提前删除 WebView fallback。

---

## 第二类阅读器迁移进展（任务 625）

- 历史 WebView 书签锚点在读取时校验格式与当前章节归属；非法/过期 DOM ID 不再进入严格脚本生成器，恢复时回退 source UTF-16 或原像素位置。
- 损坏的 source UTF-16 位置不再被 layout mapper 静默夹到章节首尾；原生 fallback 待恢复锚点执行前也有格式门禁。
- 具体生产调用链、回归源码与验证边界见 `docs/task-registers/02-READER-625.md`。

---

## 第二类阅读器迁移进展（任务 624）

- 校准空书签提示回归：提取生产 Kotlin 字符串本体后检查 newline escape，并补齐 JUnit assertFalse 导入。

---

## 第二类阅读器迁移进展（任务 623）

- 校正书签空状态提示的实际换行转义，并让回归直接检查字符串本体，避免转义层级误判。

---

## 第二类阅读器迁移进展（任务 622）

- 书签管理列表读取、稳定身份 key 解码和排序改为后台加载；主线程使用代次门禁接收结果。
- 大书签列表分页呈现，每页100条并提供上一页/下一页，避免一次性创建数千书签卡片。

---

## 第二类阅读器迁移进展（任务 621）

- 书签备份导入确认后的批量 SharedPreferences 写入移至后台 worker，主线程仅在完成回调中刷新书签列表并提示。
- 保留单 Editor 合并、稳定 bookmarkKey 和生命周期/代次门禁，避免大备份导入仍阻塞界面。

---

## 第二类阅读器迁移进展（任务 620）

- 书签 JSON/Markdown SAF 导入解析、导出序列化与 DocumentProvider I/O 统一移至后台单线程 worker；结果通过主线程 Handler 和 Activity generation fence 返回。
- Activity 销毁时取消在途任务并关闭 Executor，防止慢速文件提供器/大备份操作冻结界面或触发过期 UI 回调。

---

## 第二类阅读器迁移进展（任务 619）

- 将旧 WebView 兼容路径的 DOM 视口快照、段落 viewport 恢复和 UTF-16 文本锚点脚本抽离到独立 adapter，并接入真实 Activity 调用链。
- Activity 继续拥有 WebView lifecycle、章节/documentVersion/URL fence、异步回调和进度持久化；不提前删除兼容 renderer。

---
## 第二类阅读器迁移进展（任务 618）

- 核对并修正历史任务记录中的过期缺口：全书手动高亮管理已由 task609 接入；Markwon Markdown/表格/Glide 图片及图片长按已由 task598/600 接入。
- 固定上游 DictDialog/ViewExtensions 对照确认 Markdown setMarkdown 不提供自定义按钮回调；仅普通 HTML 分支使用 TextViewTagHandler 与 DictRule.buttonClick，不新增无上游依据的 Markdown 私有语法。

---

## 第二类阅读器迁移进展（任务 617）

- 修复书签管理页与目录页两条单条删除路径的元数据清理缺口，覆盖作者、选区摘录和备注；保留原有位置/分页/viewport 锚点清理与全量清空行为。
- 新增两处 Activity contract 回归源码，确保删除后不会留下可被相同 bookmarkKey 重用的旧展示字段。

---

## 第二类阅读器迁移进展（任务 616）

- 书签管理新增版本化 JSON 备份导入，与既有 JSON/Markdown 导出组成可恢复备份链。
- 导入先执行大小、数量、UTF-8、schema、bookmarkKey 和 source/book/chapter identity 全量校验，再由用户确认合并；原样恢复 UTF-16/page/viewport 元数据，不清空未匹配的本地书签。
- 独立的 BookmarkBackupCodec 已接入 Activity；Robolectric 回归源码直接调用解析器覆盖旧 key、选区 key、数据锚点和异常输入。

---

## 第二类阅读器迁移进展（任务 611）

- 修正替换规则 @js 编辑预览的上下文识别：区分自由 book/chapter 标识符与 result.book/result.chapter 成员属性、对象字面量键和正则字面量。
- 字符串、注释不参与检测；递归扫描模板字符串插值，真正访问缺失的 book/chapter 上下文时仍 fail closed。
- 新增词法回归源码；未运行 Gradle/JUnit/Instrumentation/API28/35/CI/APK。

---

## 第二类阅读器迁移进展（任务 610）

- 替换规则列表增加编辑入口；选中文字创建规则进入同一完整编辑器。
- 编辑器支持名称/分组/匹配/替换、正则开关、标题/书源/正文范围、排除范围、启用、超时、实时预览与 JSON 复制/粘贴。
- 保存通过原子 catalog upsert 保留未知 JSON 字段，并在阅读器返回后刷新 ContentProcessor 与当前章节；新增隔离目录 catalog instrumentation 测试源码。

---

## 第二类阅读器迁移进展（任务 609）

- 新增全书手动高亮管理入口，复用章节级 selection-highlight 数据；支持跨小说检索、摘录复制、备注编辑、单条精确删除与清空。
- 手动高亮记录扩展摘录字段，旧三/四字段记录继续兼容；旧记录在对应章节正文首次加载时安全惰性补齐摘录和书名/章节 metadata。
- 管理条目可打开对应章节；Canvas 使用 sourceLayoutMap 定位，WebView 仅在既有 fallback 下按正文段落定位。
- 自动关键词高亮、书签、阅读进度和正文缓存与手动高亮隔离；旧 WebView fallback 保留。

---

## 第二类阅读器迁移进展（任务 608）

- 统一高亮迁移任务编号：task602 收纳完整 HighlightStyle 字段范围；task605/606/607 分别记录点击编辑、mapper 契约和快捷操作。
- 清理重复 task605 条目，更新过期的“高亮仍固定默认样式/点击不可编辑”边界说明。

---

## 第二类阅读器迁移进展（任务 607）

- Canvas 手动高亮点击已从直接进入编辑器扩展为快捷菜单：编辑样式/备注、复制摘录、分享摘录、删除高亮。
- 删除按 source UTF-16 range 精确匹配，并校验 chapterUrl/chapterIndex/chapterText，避免切章后误删。
- 继续复用既有 SelectionRange 持久化与 refreshHighlightMarkup，不改变自动关键词高亮和 WebView fallback。

---

# 第二类专属编号 606｜补齐手动高亮标记映射契约并同步任务状态

- 日期：2026-12-26；基线 main：ae718366793ee863dbab659e252d5ac45a01f6f7；承接任务605。
- 修正文档：快速启动文件此前把 602 的高亮样式编辑误标为最新任务605；统一以 605“点击手动高亮重新打开样式/备注编辑器”为当前最新记录，602 保留为前序。
- 回归补齐：LegadoPageReaderViewContractTest 进一步锁定 ReaderHighlightMarkup 仅为手动 selection range 设置 isSelection=true，LegadoPageHighlightRangeMapper 在标题/正文分段时保留该标记；自动规则默认 false。避免 Canvas 点击误把自动关键词高亮当作可编辑用户注释。
- 生产代码不变；未运行 Gradle/JUnit/Instrumentation/API28/35/CI/APK。使用 [skip ci]。下一条第二类专属编号607。


---

# 第二类专属编号 605｜点击 Canvas 手动高亮重新打开样式与备注编辑器

- 日期：2026-12-26；基线 main：3d31aad356ff74626e13fc22de2a0ef6cf2dfe5e；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：任务602/603已支持精确 selection UTF-16 高亮样式与备注编辑，但只能再次长按选择完全相同文本进入编辑器；直接点击已高亮文字不会触发编辑，备注不易发现。
- 数据标记：LegadoPageHighlightSourceRange/LegadoPageHighlightRange 增加 isSelection（默认 false，兼容自动 HighlightRule）；ReaderHighlightMarkup 只把用户手动 selection range 标记 true，mapper 保留标记，Canvas 绘制与 HTML/CSS 输出不变。
- 点击调用链：LegadoPageReaderView.hitTest 在 TextColumn 或非链接 HtmlColumn 中查找覆盖当前列的 isSelection range；仅当 onHighlightClick 已接线才消费点击。SourceChapterActivity 用当前 layout chapter content + range UTF-16 重建 LegadoPageTextSelection，再打开同一 toggleSelectionHighlight 样式/备注编辑器。自动关键词高亮不被误识别；HTML 链接优先保持原链接行为。
- 回归源码：扩展 LegadoPageReaderViewContractTest、ReaderHighlightMarkupTest，锁定 isSelection 标记/mapper 传递、hitTest 过滤、链接优先和 Activity 重新打开编辑器。
- 边界：点击检测以 touched text/html column 与 selection range 相交为命中；不改变手势、分页、自动高亮规则、WebView fallback。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 下一条第二类专属编号：606。


# 第二类专属编号 604｜修复高亮备注回归测试的 Kotlin 插值与类型断言

- 日期：2026-12-26；基线 main：3c7049d87f2fce09f4ed864a324f3c883278d796；承接任务603。
- 修复：将源码 token "$note" 在测试字符串中显式转义，避免测试自身引用未定义变量；备注字段断言改为检查 SelectionRange.note，而不是误认为绘制用 LegadoPageHighlightSourceRange 也携带备注字段。
- 不改变生产序列化格式、旧三字段兼容、UI、HTML/Canvas renderer 或数据。
- 状态：静态源码审查；Gradle/JUnit/Instrumentation/API28/35/CI/APK 未运行；使用 [skip ci]。下一条第二类专属编号605。


---

# 第二类专属编号 603｜为精确选区高亮增加可编辑备注

- 日期：2026-12-26；基线 main：17737f5fee567ced2e8de88ccc727947569a211a；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游依据：固定 Legado HighlightNoteDialog 将 note/content 作为高亮条目的独立字段保存；高亮样式与备注互不覆盖。
- 实现：在选区高亮样式编辑器增加多行备注输入，编辑已有精确范围时预填当前 note；保存时把 note 与 start/end/style 一起写入同一 selection highlight record。备注为空时规范化为 null；删除高亮仍删除整条精确范围记录。
- 数据兼容：记录行从三字段 start:end:styleBase64 扩展为四字段 start:end:styleBase64:noteBase64；读取器同时接受旧三字段记录，旧记录 note=null，不丢失既有高亮样式与范围。
- 双渲染：note 作为 annotation metadata 保留在 ReaderHighlightMarkup.SelectionRange，但不改变 HTML/CSS、Canvas 绘制范围或正文测量；当前从同一选中文字再次打开编辑器可查看/修改备注。
- 回归源码：扩展 SourceBookActivityNativeBookmarkContractTest 与 ReaderHighlightMarkupTest，锁定旧三字段兼容、note Base64 编解码、预填/保存和 note 不改变渲染坐标。
- 后续闭环：点按手动高亮重新打开编辑器由任务605完成，快捷菜单的复制/分享/精确删除由任务607完成；独立全书手动高亮管理已由任务609的 ReaderHighlightActivity 完成，沿用同一 SharedPreferences store，不创建第二数据源。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 下一条第二类专属编号：604。


# 第二类专属编号 602｜扩展选区高亮样式编辑为完整可组合 HighlightStyle

- 日期：2026-12-26；原始基线 main：0c971ff54ce29d7215b29f898b4f569aa77eb7be；后续高级字段扩展基线 main：8c985db3deab2f063abc6f304265d72807bc57ee；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：任务589/601已持久化精确 selection UTF-16 高亮并支持颜色，但原版 HighlightStyle 还支持文字颜色、粗体、斜体、下划线、删除线、边框和强调点；随后确认还缺自定义颜色、填充形状、下划线种类/宽度/距离、阴影、字体路径/大小/字距、水平内边距、PILL padding scale 和 reserveTextSpace。
- 实现：将选区高亮弹窗升级为样式编辑器，支持背景色/文字色、粗斜体、下划线/删除线、边框、强调点；后续扩展同一编辑器，支持 AARRGGBB/RRGGBB 自定义颜色、FillShape、Underline Kind/width/distance、Shadow radius/dx/dy/color、fontPath/fontSize/letterSpacing/horizontalPadding/pillPaddingScale/reserveTextSpace。最近样式持久化到 PreferKey.highlightLastStyle。
- 数据与生命周期：现有精确 range 预填其 style/note，保存替换同一 range，不创建重复记录；删除只移除当前精确 range；保留 chapterUrl/chapterIndex/chapterText identity fence。样式与 note 一起存入 SelectionRange，不改变 source UTF-16 坐标、分页、自动 HighlightRule 或双 renderer 绘制路径。
- 实际调用链：Canvas selection → toggleSelectionHighlight/style editor → HighlightStyle.normalized → SelectionRange(style + note) → SharedPreferences → ReaderHighlightMarkup → Canvas/HTML renderer。
- 回归源码：SourceBookActivityNativeBookmarkContractTest 与 ReaderHighlightMarkupTest 覆盖旧三字段兼容、note Base64、颜色/装饰/高级字段、自定义色值、保存/删除和双 renderer range 契约。
- 固定上游差异：保留 Badcat AlertDialog 交互，不复制依赖上游 DataBinding/RecyclerView/ColorPicker 的 HighlightStyleDialog UI；样式字段与 pinned HighlightStyle 可编辑模型对齐。
- 状态：生产调用链与回归源码静态复核；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类未运行，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。后续任务603补充备注，605/607补充点击/快捷操作。


---

# 第二类专属编号 601｜迁移选区高亮颜色编辑与精确取消

- 日期：2026-12-26；基线 main：d091e069762ca2317ce8a2f87a2190a313a38bc7；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：任务589已持久化精确 selection UTF-16 高亮，但只能使用默认黄色，不能修改颜色；重新选中相同范围时也只能直接切换删除，缺少颜色/删除选择。
- 实现：选区菜单“高亮/取消高亮”打开样式选择器，提供黄/绿/蓝/粉/橙五种半透明 marker 和“取消这段高亮”。同一精确范围再次选择颜色时更新原记录而不是重复叠加；取消只删除该 start/end，不影响相邻或重叠的其他注释。
- 状态/竞态：弹出对话框前捕获 chapterUrl/chapterIndex/chapterText；用户选择颜色前若已切章或正文变化，拒绝把旧选区写入新章节。保存继续使用唯一 SharedPreferences key 与原文 UTF-16 range，调用现有 refreshHighlightMarkup 让 WebView/Canvas 双渲染同步更新。
- 回归源码：扩展 SourceBookActivityNativeBookmarkContractTest，锁定调色板、marker style、同范围更新/取消和章节身份门禁。
- 后续完成：任务602补齐组合文字装饰及高级样式字段，任务603补齐备注，任务605/607补齐点击编辑与快捷操作。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 下一条第二类专属编号：602。


---

# 第二类专属编号 600｜补齐词典 Markdown 图片长按预览

- 日期：2026-12-26；基线 main：f27b77c756ac7ced3952aff6fa141d4652ac0407；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游依据：固定 DictDialog 在 Markwon Markdown 结果上设置 imgOnLongClickListener，并以 PhotoDialog(source) 打开大图；Markwon 4.6.2 的图片 span 为 AsyncDrawableSpan，其 drawable.destination 保存原始图片 URL。
- 实现：增加 AsyncDrawableSpan 命中测试，将 Markdown 图片长按坐标转换为 TextView layout offset，读取 span.drawable.destination 后交给现有 PhotoDialog；普通 HTML ImageSpan 仍单击预览；无图片时不吞掉 TextView 的默认文本选择/链接手势。Markdown 结果关闭 TextClassifier 自动分类，贴近上游。
- 真实调用链：Markwon GlideImagesPlugin → AsyncDrawableSpan → MotionEvent long-press hit-test → PhotoDialog；HTML ImageGetter → ImageSpan click → PhotoDialog。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定 AsyncDrawableSpan、destination、GestureDetector、PhotoDialog 和 TextClassifier.NO_OP。
- 边界：不更改 Markwon 4.6.2 依赖、不改词典规则执行；Markdown setMarkdown 没有自定义按钮回调入口（pinned ViewExtensions 不创建 TextViewTagHandler），因此不属于待迁移功能；HTML button/a/img onclick 已由 task594/595 接入。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle dependency resolution/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 下一条第二类专属编号：601。


---

# 第二类专属编号 599｜支持多条选中文字书签、精确恢复与备注

- 日期：2026-12-26；基线 main：`92e2aee55f71ea9d70496d908360cb1a8ab05db0`；承接任务 598；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定 Legado `BookmarkDialog` 保存选中文本 `bookText` 与用户备注 `content`；`AllBookmarkActivity` 从每条书签恢复指定章节和 chapterPos。
- 缺口：Badcat 书签 key 仅按 source/book/chapter 生成，同一章节保存第二个选区会覆盖第一个；管理页只接受 3–4 段 identity，也未支持备注编辑；打开时仅按当前章节 key 找书签，不能明确恢复某一条选区书签。
- 实现：选区书签使用 source UTF-16 position + SHA-256(selectedText) 生成独立 key，普通“当前位置”书签仍沿用原 chapter key；BookmarkActivity 接受旧 3/4 段及新 7 段 identity，逐条显示 excerpt 和备注，支持添加/编辑/清空备注、单条删除和清空。打开时显式传递 EXTRA_BOOKMARK_KEY，SourceChapterActivity 校验 key 的 source/book/chapter identity 后按该 key 读取原 source UTF-16/page/viewport 元数据。
- 数据兼容：不迁移或删除既有 SharedPreferences key；旧 3/4 段书签解析和打开路径保留；新增选区 key 仍使用 chapter_bookmark_ 前缀，现有清空功能可识别；备注存储于同一 key 的 _content 字段。
- 实际调用链：Canvas selection → saveChapterBookmark → selectionChapterBookmarkKey → SharedPreferences → BookmarkActivity readBookmarks/edit note → explicit EXTRA_BOOKMARK_KEY → jumpToChapterBookmark → sourceLayoutMap/layoutPosition → Canvas restore。
- 回归源码：扩展 SourceBookActivityNativeBookmarkContractTest，验证稳定唯一 key 与显式恢复 key；新增 BookmarkActivitySelectionBookmarkContractTest 验证多段 key、excerpt、备注 CRUD 和 manager 跳转参数。
- 状态：生产源码、管理 UI、回归源码和文档同步；仅静态源码审查。Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类未运行，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：600。

---

# 第二类专属编号 598｜补齐 Legado 词典 Markdown、表格与 Glide 图片渲染

- 日期：2026-12-26；基线 main：a7a3cf3ee85455a9970a5b6481f95845e6c44b7c；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游依据：固定 DictDialog 对 <md>...</md> 结果使用 Markwon，并安装 GlideImagesPlugin、HtmlPlugin、TablePlugin；版本目录固定 Markwon 4.6.2。
- 缺口：任务595已补普通 HTML ImageGetter/PhotoDialog，但词典返回的 Markdown 包装内容仍被 Android Html parser 当普通标签显示；Markwon 依赖在本地 app/build.gradle.kts 缺失。
- 实现：添加与 pinned Legado 一致的 Markwon 4.6.2 core/image-glide/ext-tables/html 四项依赖；词典结果以 <md> 开始时按上游截取 Markdown body，使用 GlideImagesPlugin、HtmlPlugin、TablePlugin 渲染；非 Markdown 继续走 Jsoup HTML/DictRule button/ImageGetter 路径。
- 边界：不改变 DictRule.search/AnalyzeUrl/AnalyzeRule、词典多标签、JS button、普通 HTML 图片及 ProcessText；Markwon AsyncDrawableSpan 图片长按 PhotoDialog 已由任务600接通。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定 <md> 分支、三个插件、setMarkdown 和四项精确依赖版本。
- 状态：生产调用链、依赖声明和回归源码静态复核；未运行 Gradle dependency resolution/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 下一条第二类专属编号：599。


---

# 第二类专属编号 597｜修复词典图片预览空值与选区契约断言

- 日期：2026-12-26；基线 main：`3321214e376557ecd4606d6eed7da07b9d65d075`；承接任务 596；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复：ImageSpan source 先经过 nullable/blank 过滤，再传给 PhotoDialog；避免对 Java platform nullable source 使用 !!。不改变图片加载、触摸坐标和旧阅读器 fallback。
- 回归修复：SourceChapterReadAloudHostContractTest 中替换规则 JSON 的 `$useRegex` 源码 token 使用 Kotlin 转义；词典测试按实际函数边界检查 chooser/query/button handler，更新多词典方法签名、imageGetter/PhotoDialog/dismiss cleanup 断言；不再把 DictRule.buttonClick 错误断言在 query 函数体。
- 相关任务596：可配置选区操作栏/更多菜单已经写入 main，配置 key 与 pinned TextSelectMenuConfig 对齐；保留 Badcat AlertDialog 交互。
- 状态：仅静态源码复核，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK；使用 `[skip ci]`。下一条第二类专属编号：598。


---

# 第二类专属编号 596｜迁移可配置的选中文字操作栏与更多菜单

- 日期：2026-12-26；基线 main：`0d7f20d15fb5f63cc4e81cbdcb4dc190b4236df7`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 595。
- 上游依据：固定 `TextSelectMenuConfig.kt` 定义 bar/more 两区、稳定 key、顺序与 legacy expandTextMenu 迁移；`TextActionMenu.kt` 按配置分区显示；`TextSelectMenuConfigDialog.kt` 支持拖动排序、跨区移动和重置。
- 缺口：Canvas 选区菜单已迁移书签/高亮/替换/复制/搜索/分享/TTS/浏览器/Legado 多词典查询/ProcessText，但仍以固定数组顺序展示，未读取 Legado 的 textSelectMenuConfig，用户无法调整常用操作或把低频操作移入“更多”。
- 实现：新增 ReaderTextSelectMenuConfig，沿用 pinned upstream 的 11 个稳定 key、bar/more normalization、partition、default 和 expandTextMenu 旧偏好迁移；持久化到既有 PreferKey.textSelectMenuConfig。Canvas 选区主菜单按 bar 顺序显示，“更多”按 more 顺序展示；配置面板支持上移/下移、跨区移动和恢复默认，每次变更即时持久化。词典查询继续调用现有多词典标签/HTML 图片与按钮回调，其他应用处理继续复用只读 ProcessText resolver。
- 实际调用链：Canvas selection → showNativeTextSelectionActions → load config/partitionItems → bar action 或 more action → existing feature handler；配置菜单 → SharedPreferences → 下次选区菜单立即按新配置展示。
- 回归源码：新增 ReaderTextSelectMenuConfigTest 覆盖默认/旧配置迁移、去重归一、bar/more 顺序、ProcessText 列表和 JSON round-trip；扩展 SourceChapterReadAloudHostContractTest 锁定 Activity 菜单实际读取配置并接入编辑面板。
- 固定上游差异：保留当前 Badcat AlertDialog 交互，不直接复制依赖 Legado PopupWindow/DataBinding/RecyclerView 资源的 TextActionMenu；功能语义和持久化 key 与 pinned config 对齐。
- 状态：生产源码、模型、回归源码和文档同步；仅静态源码审查。Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类未运行，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：597。

---

# 第二类专属编号 595｜补齐 Legado 词典 HTML 图片资源与点击预览

- 日期：2026-12-26；基线 main：`93c460af7e550c57427b811d3a8b9b8e7b1af74a`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 594。
- 上游依据：固定 `DictDialog` 使用 `GlideImageGetter` 加载词典 HTML 图片，并通过 PhotoDialog 提供图片预览；图片 onclick 以 `DictRule.buttonClick("image", click)` 回调。
- 实现：复用仓库既有 `GlideImageGetter`（同一 Lifecycle、TextView、可用宽度和 sourceId），将它作为 `Html.fromHtml` ImageGetter；保留 img 节点加载图片，同时将 onclick 映射为原生“image”动作按钮，执行 `DictRule.buttonClick("image", click)`。通过 ImageSpan hit-test 将图片点击交给既有 `PhotoDialog`，普通 HTML 链接仍由 LinkMovementMethod 处理。
- 生命周期：词典 dialog dismiss 时使 generation 失效并调用 `GlideImageGetter.clear()`，清理 Glide drawable/cache 与弱引用；查询/按钮回调继续受 dialog、Activity 和 generation 三重门禁。
- 真实调用链：DictRule.search HTML → GlideImageGetter/Html.fromHtml → ImageSpan → PhotoDialog；img onclick → native button → DictRule.buttonClick("image", click) → requery。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定 ImageGetter、ImageSpan 触摸命中、PhotoDialog、img 节点保留、image JS callback 与 dismiss clear。
- 后续闭环：Markwon Markdown、表格和 Glide 图片渲染由任务598迁入，AsyncDrawableSpan 图片长按 PhotoDialog 由任务600迁入；普通 HTML 图片/链接/按钮由任务594/595接通。此处保留为任务595完成时的历史边界，不再代表当前缺口。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：596。


---

# 第二类专属编号 594｜迁移 Legado 词典 HTML 自定义按钮回调

- 日期：2026-12-26；基线 main：`9f76f3b0ca5f96c755d786b5cd581fecbc458cf2`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 593。
- 上游依据：pinned `DictDialog` 使用 `TextViewTagHandler.OnButtonClickListener`，对词典 HTML 的 button onclick 调用 `DictViewModel.onButtonClick(dictRule, "button $name", click)`；`DictRule.buttonClick` 在同一规则的 AnalyzeRule JS scope 执行回调。
- 缺口：任务593已支持多词典标签、AnalyzeUrl/AnalyzeRule 查询与 HTML/link 展示，但 HTML 中自定义 button/a/img onclick 仍只显示文本，没有执行规则作者提供的 JS。
- 实现：查询结果使用 Jsoup 解析 `button[onclick],a[onclick],img[onclick]`；把可执行动作渲染为原生按钮并从 HTML body 移除原占位，避免重复显示；点击后在 IO 调用同一 `DictRule.buttonClick("button $name", click)`，成功后重查当前词典以刷新共享 JS 状态结果。图片 onclick 标记为 image；无 onclick 的普通链接继续由 LinkMovementMethod 处理。
- 并发/生命周期：按钮执行和查询共用 selectionDictionaryGeneration；切换词典、重复点击、dialog 关闭或 Activity 销毁都会使旧结果失效，避免旧词典响应覆盖新标签。
- 真实调用链：DictRule.search → Jsoup action extraction → native Button → DictRule.buttonClick → DictRule.search refresh → current dialog result。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定 HTML action selector、native button dispatch、DictRule.buttonClick、成功后重新查询和 generation fence。
- 后续闭环：Glide 图片资源加载与 PhotoDialog 由任务595接入，Markwon Markdown/表格/Glide 图片渲染由任务598接入，Markdown 图片长按由任务600接入。普通 HTML/链接、自定义 JS 按钮仍由本任务接通。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：595。


---

# 第二类专属编号 593｜迁移 Legado 多词典选区查询标签与异步结果隔离

- 日期：2026-12-26；基线 main：`3e0c936d93121a5447f1fe90c96baf7a1aa14750`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 592。
- 上游依据：固定 `DictDialog` 使用多个已启用 DictRule 的 TabLayout/分页内容；切换词典后各自调用 `DictViewModel.dict`，词典查询任务可取消，结果回到当前 dialog。
- 实现：把任务592的单次词典选择器升级为水平滚动多词典标签；每个启用 DictRule 对应一个标签，首次打开默认查询第一条，切换标签立即对相同选中文字执行该 DictRule.search；结果区支持 HTML 文本与链接。
- 并发/生命周期：每次标签查询递增 selectionDictionaryGeneration；旧规则较慢返回时不得覆盖当前选中词典的结果；Activity 销毁或 dialog 关闭后不更新已失效 View。数据库读取和 DictRule.search 均在 IO dispatcher 执行。
- 真实调用链：Canvas selection → appDb.dictRuleDao.enabled → tab click → DictRule.search(word) → pinned AnalyzeUrl/AnalyzeRule → current-generation result view。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定 enabled DAO、水平词典标签、每标签调用、IO dispatcher、dialog/lifecycle generation fence 和 HTML 链接渲染。
- 后续闭环：已接入多词典水平 TabLayout（任务593）、普通 HTML button/a/img JS 回调（任务594/595）、Markwon Markdown/表格/Glide 图片（任务598）及 Markdown 图片长按（任务600）。不复制上游 ViewPager 的内部 UI 实现；Markdown 分支没有 TextViewTagHandler/button callback，故不另造私有 Markdown 按钮语法。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：594。


---

# 第二类专属编号 592｜将选中文字接入 Legado 已启用词典规则

- 日期：2026-12-26；基线 main：`02c4dbfa60f8f2058a010a820fb768bc0b4076d3`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 591。
- 上游依据：pinned `DictDialog` 读取 `DictViewModel.initData()` 返回的启用词典列表；点击词典 tab 后调用 `DictViewModel.dict` → `DictRule.search(word)`，结果渲染到对话框。固定 `DictRule.kt` 负责 AnalyzeUrl 请求和 AnalyzeRule showRule 解析。
- 缺口：此前选区菜单把词典与 Android ACTION_PROCESS_TEXT 合并为外部处理，未真正使用本地已配置的 Legado DictRule。
- 实现：选区菜单拆分“词典查询”和“其他应用处理”；词典查询从唯一 appDb.dictRuleDao.enabled 读取已启用规则，用户选择规则后在 IO 执行同一 `DictRule.search(word)`，保留 pinned AnalyzeUrl/AnalyzeRule 执行链；结果以可滚动对话框呈现，HTML 结果通过 Android Html parser 渲染，链接使用 LinkMovementMethod。无启用规则、DB 错误、网络/解析失败均给出明确状态或对话框反馈。
- 生命周期：查询由 Activity lifecycleScope 管理；Activity 销毁或结果 dialog 已关闭时丢弃回调，不触碰旧阅读器 WebView fallback。
- 真实调用链：Canvas selection → menu → appDb.dictRuleDao.enabled → selected DictRule.search(word) → pinned AnalyzeUrl/AnalyzeRule → result dialog；外部处理仍保留独立 ACTION_PROCESS_TEXT chooser。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定菜单拆分、唯一 DAO 启用规则来源、IO 查询、DictRule.search、dialog lifecycle guard 与 HTML/link rendering；同时将书签契约测试中的 Kotlin 插值文本显式转义，避免测试源码自身未解析变量。
- 后续闭环：多词典水平 TabLayout 由任务593接入，HTML button/a/img 回调由任务594/595接入，Markwon Markdown/表格/Glide 图片由任务598接入，Markdown 图片长按由任务600接入。保留 Badcat 原生结果 UI；不复制上游 ViewPager 的内部实现。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：593。


---

# 第二类专属编号 591｜修复选区书签锚点与阅读进度编译回归

- 日期：2026-12-26；基线 main：`e37a98d4e60ada7872be33cfb9a3ab7e24fee25f`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 590。
- 根因一：选区 layout offset 变量误进入 `updateReaderProgress()`，该函数没有 selection 参数，造成 Kotlin 未解析引用，破坏阅读器编译。
- 根因二：选区书签虽使用 `sourcePositionForSelectionLayout`，但映射失败时 Elvis 回退到当前阅读位置；同时仍保存当前视口 paragraph/offset 与当前页索引，打开书签可能跳离选区。
- 修复：普通阅读进度恢复为只使用 Canvas 当前可见位置。选区书签要求有效 sourceLayoutMap；按 selection layout 坐标确定所属 measured page；映射不可用时仅在选区页索引有效时保存页回退，否则拒绝保存，不借用当前页/当前视口。选区书签不保存当前 viewport anchor/offset；普通当前位置书签保持原有视口恢复。空 excerpt 清理旧值，状态提示区分两种书签。
- 回归源码：修正 `SourceBookActivityNativeBookmarkContractTest` 的 Kotlin 字符串插值问题，增加 selection mapping/page/viewport 分流与进度更新不引用 selection 变量断言；更新 `SourceChapterReadAloudHostContractTest`，同步完整 selection callback 与扩展菜单，防止旧测试断言继续引用旧接口。
- 固定上游边界：沿用 pinned `ReadView` UTF-16 selection、`TextPage.chapterPosition` 与 `LegadoPageReaderProgress` source-map 契约；不改 TTS service、分页/绘制、书签 key 格式、精确高亮数据或旧 WebView fallback。
- 状态：生产源码、回归源码和文档同步；仅静态源码审查。Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类未运行，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：592。

---

# 第二类专属编号 590｜将选中文字直接创建为当前小说正文替换规则

- 日期：2026-12-26；基线 main：`a2a8e93cde49f0c0baf529678b8154b229934755`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 589。
- 上游依据：固定 `ReadBookActivity.onMenuItemSelected(R.id.menu_replace)` 将选中文字作为 ReplaceEditActivity 的 pattern，并把当前书名/书源作为 scope；本地无完整 ReplaceEditActivity UI，但已有单一持久 owner `FileReplaceRuleCatalog.importJson`、Legado codec/scope selector 和 ContentProcessor.upReplaceRules()。
- 实现：选区菜单新增“创建替换规则”简化编辑对话框，默认将选中文字作为 literal pattern（不误把普通文本当正则），输入替换文本，支持用户显式勾选正则并在保存前校验语法；规则作用于正文，不作用于标题/书源，scope 使用当前 bookName（遵循 Legado scope selector 的书名匹配语义；同名书的匹配范围与上游一致）。通过现有 FileReplaceRuleCatalog.importJson 进入同一 AtomicFile catalog/LegadoReplaceRuleCodec，id=0 由 catalog 按既有规则分配唯一 ID。
- 生效闭环：导入成功后在 IO 上重新读取当前 Room Book，调用同一 ContentProcessor.upReplaceRules()，再对原章节 URL/index 执行 loadChapterAt(forceReload=true)，让规则立即影响当前章节；不创建第二规则库、不直接修改正文缓存、不吞掉规则保存/刷新错误。
- 关联修复：任务589 的 refreshHighlightMarkup 现在在 worker 启动前捕获 chapterIndex，避免快速切章后把旧 chapterUrl/text 与新 currentIndex 混用；更新书签回归测试以匹配精确 selection source offset helper 与 excerpt 元数据的新写法。
- 回归源码：SourceChapterReadAloudHostContractTest 锁定 menu→dialog→FileReplaceRuleCatalog→ContentProcessor→force reload，及高亮 refresh identity 在 worker 前捕获；修复 SourceBookActivityNativeBookmarkContractTest 过期的 bookmark method anchor。
- 后续闭环：任务610已迁移规则名称/分组/正则与字面模式/作用范围/排除范围/启用状态/超时/安全预览/编辑保存，任务612补齐匹配与替换长文本全屏编辑及预览样例规范化。当前保留 Badcat 原生 Activity/控件，不复制上游 Sora CodeEditor；语法高亮、代码补全等高级编辑体验仍未迁移。固定 WebView fallback 与原版 APK/数据不变。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：591。


---

# 第二类专属编号 589｜迁移精确选区高亮并持久化到 Canvas/HTML 双渲染

- 日期：2026-12-26；基线 main：`ac164ac24f8b6264790634663830093e4cbca041`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 588。
- 功能：选区菜单新增“高亮/取消高亮”，以 selection UTF-16 范围而不是关键词规则保存单次精确注释；再次选择完全相同范围可取消该高亮。默认使用半透明黄色 marker 样式。
- 持久化：使用现有阅读偏好文件与稳定 source/book/chapter/index identity key，存储 start/end 原文 UTF-16 与完整 HighlightStyle JSON（Base64 URL-safe）；不创建第二数据库、不修改 Legado HighlightRule 规则表、不把一次选区扩散成书内所有同词命中。
- 双渲染闭环：`loadHighlightMarkup(title,text,chapterUrl,chapterIndex)` 同时读取书级自动 HighlightRule 与本章精确选区注释；`ReaderHighlightMarkup.build` 将 manual body range 转为 title+newline+body 坐标，输出 HTML span markup 和 `LegadoPageHighlightSourceRange`；既有 `LegadoPageHighlightRangeMapper` 与 Canvas `LegadoPageHighlightRenderer` 继续消费同一 UTF-16 范围。刷新沿用 `refreshHighlightMarkup` 的 generation/chapter/text fence。
- 边界与后续闭环：精确选区范围通过 sourceLayoutMap 保存原文坐标，不改变文字测量、分页、书源数据、自动 HighlightRule 或旧 WebView fallback。任务602已补齐可组合 HighlightStyle 全部数据字段和高级样式编辑，任务603补齐备注，任务605/607补齐点击编辑与快捷操作，任务609补齐全书手动高亮管理。保留 Badcat AlertDialog UI，不复制上游 BottomSheet/DataBinding/ColorPicker 逐像素界面；UI 形式差异是有意选择，不代表样式数据能力缺失。
- 回归源码：ReaderHighlightMarkupTest 锁定选区范围转 body absolute UTF-16 和 WebView markup；SourceBookActivityNativeBookmarkContractTest 锁定稳定 key/持久化/重载与 Canvas range 接线。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：590。


---

# 第二类专属编号 588｜选区起点统一映射并接入 Legado 前台朗读会话

- 日期：2026-12-26；基线 main：`60cf40b0e65f9b216e89f6d77500011712169834`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 587。
- 上游依据：pinned `ReadView.aloudStartSelect()` 从当前选择起点进入朗读服务；本地 `ReadAloudPlaybackService.startParagraph(context, sessionId, positionUtf16)` 已有 foreground service/paragraph queue/host session 完整通路，不能另建 TTS service 或从当前页开头播放。
- 根因：任务587 的选区书签已取得 Canvas layout UTF-16 选区起点，但书签保存分支仍以当前页位置为优先，未把 selection offset 映射为原文；同时选区菜单缺少原版“从此处开始朗读”动作，无法按 Legado 当前章节/后续章节 speech queue 播放。
- 修复：抽取 `sourcePositionForSelectionLayout`，统一通过 `LegadoPageReaderProgress.sourcePosition` + `sourceLayoutMap` 映射 selection layout UTF-16 → 原始章节 UTF-16；选区书签优先使用该映射位置，普通书签继续使用当前阅读位置。新增“从此处开始朗读”，将当前章节目录和 snapshot 更新到已有 `ReadAloudReaderSession`，调用 pinned `ReadAloudPlaybackService.startParagraph`，保持 service 的 TTS/HTTP-TTS、章节队列、进度同步与生命周期所有权。
- 真实调用链：Canvas selection → source UTF-16 mapping → (bookmark preferences/BookmarkActivity restore) 或 (ReadAloudReaderSession.updateSnapshot → ReadAloudPlaybackService.startParagraph → existing paragraph speech queue)。
- 回归源码：扩展 `SourceChapterReadAloudHostContractTest` 和 `SourceBookActivityNativeBookmarkContractTest`，锁定 source map 转换、session snapshot 起点、foreground paragraph service 调用和书签同源 offset。
- 边界：不更改 ReadAloudPlaybackService 的 engine/HTTP TTS/media lifecycle，不更改 UTF-16 selection、章节内容、分页/绘制、旧 WebView fallback；“朗读选中文字”继续由 pinned TTS helper 完成，“从此处开始朗读”使用 Legado 阅读朗读会话。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：589。


---

# 第二类专属编号 587｜将 Canvas 选中文字保存为可恢复的阅读书签

- 日期：2026-12-26；基线 main：`317e5c82c0f7190bc1d6be2a96fa6d1626d3623c`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 586。
- 上游依据：固定 `ReadView.kt` 在选区完成后进入文本操作菜单；`ReadBookActivity.onMenuItemSelected(R.id.menu_bookmark)` 通过当前选区所在页面创建 Bookmark 并交给书签编辑/管理 UI。本地 Canvas 已有不可变 UTF-16 `LegadoPageTextSelection`，Activity 之前只收到 text，导致选区起点丢失。
- 实现：Canvas callback 将完整 `LegadoPageTextSelection` 传给 Activity；选区菜单新增“保存选中文字书签”。沿用现有 `saveChapterBookmark` 与「我的-书签管理」持久化/展示体系，不引入第二套 bookmark DB。Native source position 以选区 layout UTF-16 起点为优先输入，经现有 `LegadoPageReaderProgress.sourcePosition` + sourceLayoutMap 转回原始章节 UTF-16；兼容非选区保存仍使用当前阅读位置。选区原文以 `_selected_text` 元数据存储，并在现有 BookmarkActivity 显示、删除时清理。
- 生命周期/数据：书签身份仍由 sourceId + bookUrl + chapterUrl + chapterIndex 精确构造；位置沿用既有 `_position_utf16`、native page/viewport 字段和恢复路径；selected text 是附加展示元数据，不改变旧书签 key 或旧版数据格式。
- 真实调用链：Canvas `onTextSelection(selection)` → Activity 操作菜单 → `saveChapterBookmark(text, selection.startLayoutUtf16)` → sourceLayoutMap UTF-16 反向映射 → SharedPreferences exact chapter bookmark → BookmarkActivity 读取/显示/删除 → 现有阅读 Activity bookmark restore。
- 回归源码：扩展 `SourceBookActivityNativeBookmarkContractTest`，锁定完整 selection 传递、选区起点优先映射、excerpt 持久化、现有书签管理读取/展示/删除。
- 固定上游差异：后续闭环：任务613已补齐选区书签摘录（selected text）与备注（content）的独立编辑/保存/清空；仍沿用 Badcat SharedPreferences 单一 owner 和自有管理 UI，不复制上游 Room entity/DataBinding/RecyclerView 整套实现，也不宣称跨版本 Room 数据兼容。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：588。


---

# 第二类专属编号 586｜迁移 Canvas 选中文字朗读、浏览器搜索与外部文本处理

- 日期：2026-12-26；基线 main：`95c4a460c3e5d51a0e9c98b18adde62515d263cf`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 585。
- 必读范围：已核对 `AGENTS.md`、五大类权威边界、quick-start、第二类索引/585、第三类索引/511 与 CI 摘要；上游固定 `ReadView.kt` 的选区释放后 `showTextActionMenu()`，`TextSelectMenuConfig.kt` / `TextSelectMenuItem.kt` 的选项语义，以及 `ReadBookActivity.onMenuItemSelected` 的 aloud/search/share 等动作。第三类仅作为引擎/数据依赖边界，不在本任务改第三类代码。
- 缺口：任务585已将复制/本书内搜索/分享接入 Canvas 选区；Legado 上游还提供选中文字朗读、浏览器搜索和外部 ProcessText/词典工具入口，本地 Activity 尚未接线。
- 实现：菜单新增“朗读选中文字”“浏览器搜索”“词典/其他应用处理”。朗读复用仓库既有 pinned `io.legado.app.help.TTS`，不另建第二套 TTS engine；浏览器先发 `ACTION_WEB_SEARCH`，无处理器时回退到编码后的 HTTPS 搜索 URL；词典/外部工具使用标准 `ACTION_PROCESS_TEXT`、只读文本 payload 与系统 chooser，未安装处理器时给出明确状态提示。
- 生命周期：选区朗读 TTS 由 SourceChapterActivity 持有，Activity 销毁时 stop + clearTts 并清空引用；外部 intent 均先检查 resolver/handler，异常回传阅读状态栏，不吞掉失败。
- 实际调用链：Canvas selection callback → `showNativeTextSelectionActions` → `speakSelectedText` → pinned `TTS.speak`；或 `searchSelectedTextInBrowser` → Android web-search/browser resolver；或 `processSelectedText` → ACTION_PROCESS_TEXT handler chooser。原有 copy/search/share 路径保持。
- 回归源码：扩展 `SourceChapterReadAloudHostContractTest`，锁定新菜单动作、TTS 复用、Activity teardown、浏览器搜索 resolver/fallback 和 ProcessText read-only payload/handler 查询。
- 固定上游差异：后续闭环：任务596迁移 TextSelectMenuConfig bar/more 排序；任务587/599/613迁移选区书签及摘录/备注编辑；任务601–609迁移高亮样式、备注、点击快捷操作与全书管理；任务610/612迁移替换规则原生编辑表单、预览与全屏长文本编辑。保留 Badcat 原生 AlertDialog/Activity UI，不复制上游 PopupWindow/DataBinding/Sora CodeEditor 逐像素界面；Sora 语法高亮/补全仍未迁移。本任务不改变 UTF-16 selection、Canvas 绘制、进度、旧 WebView fallback 或第三类书源/引擎。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：587。


---

# 第二类专属编号 578｜迁移 CSS text-decoration-style 的实线、点线与虚线到 Canvas

- 日期：2026-12-26；基线 main：`e4b679068c4c1e8d1cf5a4d6a1cd87d2bc377f52`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 577。
- 功能迁移：CSS `text-decoration-style` 的 `solid`、`dotted`、`dashed` 进入原生 CSS profile 与 HTML CSS parser；以无度量影响的 `CssTextDecorationStyleSpan` 将元素样式传到 measured HTML column，Canvas 绘制时使用 DashPathEffect。默认/缺省仍为 solid；点线使用圆端短划，虚线使用固定比例短划。
- 生产调用链：ReaderCssDocument allowlist/native value gate → HTML stylesheet/inline declaration cascade → parseCssSpanSpec（要求同一元素存在 text-decoration）→ CssTextDecorationStyleSpan → LegadoPageHtmlLayoutProducer 最内层 marker → LegadoPageHtmlColumn.decorationStyle → LegadoPageReaderView Canvas Paint.pathEffect。
- 安全边界与后续闭环：任务578先迁移 solid/dotted/dashed；任务637已将 double/wavy 接入 native CSS gate、Spanned marker、measured column 和 Canvas painter。未知值及没有同元素 decoration owner 的独立 style 声明仍 fail-closed，保留 WebView fallback。该属性不参与正文 glyph Paint 或 StaticLayout 测量，不改变 UTF-16/sourceLayoutMap、链接/图片坐标。
- 固定上游核对：固定 `TextChapterLayout.kt@330e606c` 仍由 `parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT, tagHandler)` 生成 Spanned 并交给 StaticLayout；上游布局/正文分页契约不变，本功能属于 Badcat CSS marker 到 Canvas 装饰线绘制的扩展。
- 回归源码：ReaderCssDocumentTest 覆盖支持值/拒绝值/同元素 owner；LegadoPageHtmlSpannedParserTest 覆盖 stylesheet/inline dotted/dashed/solid marker、未归属 style 与 wavy fail-closed、source map；LegadoPageHtmlLayoutProducerTest 覆盖 marker 到 measured column；LegadoPageReaderViewContractTest 锁定 Canvas DashPathEffect 与列模型接线。
- 状态：生产代码、回归源码和同步文档已准备并完成静态文本/差异复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体及 WebView fallback 保留。
- 下一条第二类专属编号：579。

---

# 第二类专属编号 573｜迁移 HTML/CSS 段落两端对齐到 Canvas

- 日期：2026-12-26；基线 main：`3ba51a710c24db9c2b36b89a1dd81c2d545125c9`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复：原生 CSS profile 投影和 HTML parser 增加块级 `text-align:justify`；通过 FullJustifySpan 将 CSS 对齐意图传到 HTML measured producer，只扩展非段尾行，末行保持自然宽度；空格优先分配，不足时按列间距分配，图片/按钮保持自身槽位宽度。RTL/混合双向文本与 inline justify 明确 fail-closed，继续由 WebView fallback 显示。
- 调用链：CSS profile / inline style / stylesheet → ReaderCssDocument / normalizeHtmlCss → Spanned FullJustifySpan → LegadoPageHtmlLayoutProducer → Canvas HTML columns；source UTF-16 坐标不变。
- 固定上游对照：pinned `TextChapterLayout.kt` 的 `justifyHtmlLine()`（330e606c）；仅将上游段尾自然对齐/空格优先/图片槽位保护语义用于 CSS 显式声明的块级段落，不改全局 `textFullJustify` 设置。
- 回归源码：ReaderCssDocumentTest、LegadoPageHtmlSpannedParserTest、LegadoPageHtmlLayoutProducerTest 新增 profile 取值、块级 marker、inline/RTL fail-closed 和 measured columns 几何断言；均未运行。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。WebView fallback 保留；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：574。

---

# 第二类专属编号 568｜禁用阅读宿主时阻止触摸与根节点翻页动作

- 日期：2026-12-26；基线 main：`bddb75ff967dfdb2c246d0f764d1cf720d7374bf`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 567。
- 根因：Task567 已封住虚拟子节点 ACTION_CLICK，但阅读 View 自定义 `onTouchEvent` 没有像 Android 默认 View 点击实现那样先检查 `isEnabled`，禁用宿主仍会进入手势状态机，可能翻页、滚动、切换书签或触发九宫格动作；根节点 `performAccessibilityAction` 也会继续接受标准前/后滚动动作，节点仍报告可滚动。
- 修复：禁用时触摸入口立即拒绝事件，并清理长按回调、书签拖拽、文字选择、翻页动画、滚动 pointer/velocity tracker；若 ACTION_DOWN 已暂停自动翻页，则恢复原自动翻页状态。根节点 disabled 时不声明 scrollable/forward/backward action，且执行入口再次拒绝两种翻页动作。重新 enabled 后原有触摸和翻页行为保持不变。
- 实际调用链：View.dispatchTouchEvent → 自定义 onTouchEvent(enabled guard) → 取消进行中的手势状态；AccessibilityNodeInfo(root) → enabled 状态控制 scroll actions → performAccessibilityAction 再校验 → 既有 performAccessibilityPageNavigation。
- 固定上游：pinned `ContentTextView` 的交互由 View 触摸入口与 `click(x, y)` 分派；Canvas 是 Badcat 自定义 View 覆盖 `onTouchEvent` 与 root accessibility actions 的宿主实现。本修复只补 Android enabled 状态门禁，不改变 Legado 九宫格/点击策略或翻页语义。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定 disabled touch early-return、手势清理与自动翻页恢复、根节点滚动动作隐藏及执行入口门禁。
- 边界：不改变 enabled 状态下的分页/连续滚动/手势，不修改正文或阅读状态格式，不删除旧阅读器主体/WebView fallback。
- 下一条第二类专属编号：569。

# 第二类专属编号 567｜禁用阅读宿主时阻止 TalkBack 虚拟子节点点击

- 日期：2026-12-26；基线 main：`6a10424c0ee684ef43db811f60b141a2358665f4`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 566。
- 根因：Task566 已把宿主 `isEnabled` 纳入节点快照和节点 `AccessibilityNodeInfo.isEnabled`，但自定义 `AccessibilityNodeProvider.performAction(ACTION_CLICK)` 只检查子目标 `isClickable` 与 callback，没有检查宿主是否仍 enabled。TalkBack/辅助服务或持有旧节点的客户端直接提交 ACTION_CLICK 时，禁用的阅读 View 仍可能执行链接、按钮、图片或评论 callback；节点虽然报告 disabled，动作入口却没有同等门禁。
- 修复：虚拟节点仅在目标可点击且宿主 enabled 时声明 `isClickable`、暴露 `ACTION_CLICK`；provider 的点击执行入口在任何业务 callback 前再次校验宿主 `isEnabled`，拒绝 disabled host 的陈旧/直接动作请求。焦点、朗读和节点可见性不受影响。
- 实际调用链：AccessibilityNodeProvider.createAccessibilityNodeInfo → host enabled + target clickability 生成节点动作 → TalkBack ACTION_CLICK → performAction 再校验 host enabled → dispatchAccessibilityTargetClick → 原有链接/按钮/图片/评论 callback。
- 固定上游：pinned `ContentTextView.click(x, y)` 通过既有触摸分派处理正文交互；Badcat Canvas 的虚拟子节点 provider 是宿主新增层。本修复不改上游触摸模式、图片 clickImgWay、URL/按钮/评论语义，仅让辅助动作尊重 Android View enabled 状态。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定节点 clickable/action 暴露受 host enabled 限制，并验证 ACTION_CLICK 在业务 callback 前拒绝 disabled host。
- 边界：不改变普通 enabled 状态下的点击行为、TalkBack focus、图片 alt、阅读正文/分页、旧 WebView fallback 或旧数据迁移；不删除旧阅读器实现。
- 下一条第二类专属编号：568。

# 第三类专属编号 511｜第六项：隔离 CookieStore 测试持久数据与会话缓存

- 日期：2026-12-26；基线 main：`901386106cf8eec387330d4be1273429ee3412bd`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 510。
- 根因：Cookie jar instrumentation 虽已恢复进程级 CookieStore backend，但部分测试仍用 target application context 直接操作生产偏好文件 `legado_cookie_store`，并使用 `example.com` 等通用注册域名。尤其 clearPersistent 测试先对共享偏好执行 `clear()`，可能删除目标应用原有 Cookie；session 测试若断言中途失败，也可能遗留 CacheManager 的全局 session key。
- 修复：临时 jar 测试改用 instrumentation APK context，使持久 Cookie 偏好写入测试包独立空间；唯一保留 targetContext 的测试只检查真实应用级 owner singleton。将共享/通用 host 改为测试专属 `.invalid` 域名；session-cache 与 clearPersistent 测试均在 finally 删除其精确 session key。CookieManager/Backstage 测试的 jar 也改用 instrumentation context，避免清理测试域名时触碰应用持久 Cookie 桶。
- 实际调用链：Android instrumentation test context → `SharedPreferencesSourceCookieJar(context)` → test-package preferences；CookieStore facade 仍由 Task510 rule 在 finally 恢复应用 owner；CacheManager session key 使用唯一测试域名并在 finally 清理。
- 固定上游：不改 pinned CookieStore 的 registrable-domain sharing、`clear()` 仅清持久 Cookie、session memory 或 WebView cookie 语义；只隔离测试数据命名空间和清理范围。
- 验证：静态检查三个 instrumentation 类的 Context、测试域名、session key cleanup 与 Task510 rule；Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均未运行，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第三类专属编号：512。


# 第三类专属编号 510｜第六项：隔离所有临时 CookieStore instrumentation backend

- 日期：2026-12-26；基线 main：`58223ae5ca08f4faa75c3f03b48d699407be6468`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 509。
- 根因：除宿主重绑测试外，三个 Android instrumentation 类也直接构造 `SharedPreferencesSourceCookieJar`。构造函数会在 init 中调用 `CookieStore.install(this)`，但这些测试只清理 cookie 数据/WebView cookie，没有恢复之前的进程级 backend；因此单个测试结束后，CookieStore 可能仍指向临时 jar，覆盖应用 Bootstrap 的唯一 owner，后续测试或后台任务会受执行顺序影响。
- 修复：新增共享 `CookieStoreBackendIsolationRule`，在每个测试前先 await `BadcatRuntimeBootstrap.ensure(context)`，确认真实应用 owner 已安装并快照非空 backend；测试结束无论成功或失败均在 finally 恢复该 backend。将规则接入 `SharedPreferencesSourceCookieJarAndroidTest`、`CookieManagerFacadeAndroidTest`、`BackstageWebViewCookieSyncAndroidTest`，覆盖所有 Android instrumentation 中直接构造临时 jar 的类。
- 实际调用链：`Application.onCreate → BadcatRuntimeBootstrap.ensure → owner.get → CookieStore.install`（建立基线）→ instrumentation 临时 jar 构造/安装 → test body → rule finally 恢复原 app-owned backend。
- 全量调用点复查：当前 Android instrumentation tree 中所有直接构造 `SharedPreferencesSourceCookieJar` 的文件均已纳入该规则；`BadcatRuntimeHostAndroidTest` 自身已有显式 previous-backend snapshot/finally 恢复，不重复套规则；生产代码无直接第二 jar 构造调用点。
- 固定上游：pinned `CookieStore` 是进程级 facade；本修复只隔离测试控制面，不更改 Cookie domain bucket、persistent/session merge、WebView CookieManager 或生产 owner 生命周期。
- 验证：完成所有直接构造点检索与测试生命周期静态审查；Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均未运行，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第三类专属编号：511。


# 第三类专属编号 509｜第六项：等待应用宿主初始化后再隔离 CookieStore facade

- 日期：2026-12-26；基线 main：`41f4dd0c9b9989f2230ab6d8ddf8f4c99d17c5f8`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 508。
- 根因：`BadcatApplication.onCreate()` 在 `startupScope.launch(Dispatchers.IO)` 中异步执行 `BadcatRuntimeBootstrap.ensure()`。Task508 的 instrumentation 在测试开始时立即快照 `CookieStore.currentBackend()`；若快照时启动协程尚未完成，值可能为 null。测试随后调用 `factory()` 初始化宿主，finally 却恢复 null，从而把真实应用启动协程刚安装的进程级 CookieStore backend 清空。该测试虽恢复了“测试方法开始瞬间”的值，却可能破坏测试进程的应用宿主状态。
- 修复：将回归改为 `runBlocking`，先调用真实 `BadcatRuntimeBootstrap.ensure(context)` 等待应用宿主完成初始化，再快照非空 CookieStore backend；随后通过缓存 `factory()` 路径执行 facade reset/rebind，并断言重绑对象就是测试前的应用 owner。finally 恢复已初始化的 owner，不再可能把启动中的 null 快照写回全局 facade。
- 实际调用链：`BadcatApplication.onCreate → startupScope.launch → BadcatRuntimeBootstrap.ensure → factory/create → SharedPreferencesSourceCookieJarOwner.get → CookieStore.install`；测试等待同一 `ensure` 完成后再验证 `factory → create → owner.get → install` 的缓存恢复路径。
- 固定上游：pinned `CookieStore` 为进程级 facade；本地适配层以 `CookieStore.install` 绑定唯一 app-owned backend。本修复只校正 Android instrumentation 与异步应用启动的先后关系，不改变 Cookie 域名共享、持久/会话 Cookie 或 WebView 语义。
- 回归边界：复用现有 `cachedApplicationFactoryRebindsTheSameCookieStoreBackend`，不新建空壳测试；明确要求初始化后的 previous backend 非空，且测试中的 expected backend 与其为同一对象。保留 finally 与 finally 后状态断言。
- 验证：已完成生产/测试调用链静态审查；Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均未运行，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第三类专属编号：510。


# 第二类专属编号 566｜刷新阅读设置变更后的 TalkBack 虚拟节点语义

- 日期：2026-12-26；基线 main：`047571590a090a1cf520db94af9465c9057ab7e5`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 565。
- 根因：任务 565 已按 `clickImgWay` 与真实 callback 计算图片节点的 `isClickable`，但可访问性树变更快照只保存虚拟 ID 和 label。阅读设置页修改图片点击模式后返回阅读器，图片节点身份/alt 文本保持不变，`dispatchAccessibilityViewportChanged()` 因而不会发送 `TYPE_WINDOW_CONTENT_CHANGED`；TalkBack 可能继续缓存旧的可点击状态，导致节点语义与当前设置不一致。
- 修复：快照扩展为虚拟 ID、label、`isClickable`、`isEnabled`；这些属性任一变化都会进入既有 content-changed 通知路径。新增 `refreshAccessibilityState()`，并在阅读 Activity 从设置页恢复、重新渲染当前文档后调用，确保偏好和 callback 状态被重新读取；没有变化时不强制制造重复内容事件。
- 实际调用链：`ReaderSettingsActivity` 持久化 `clickImgWay` → pinned `AppConfig.clickImgWay` 动态读取 → `accessibilityTargets()` 结合策略/callback 生成节点 → semantic snapshot diff → `TYPE_WINDOW_CONTENT_CHANGED` → AccessibilityNodeProvider 重新提供节点属性。
- 固定上游：再次核对 pinned `ContentTextView.click()` 的模式 1/2/3/4/default 触摸语义。上游定义点击行为，不负责 Badcat Canvas 虚拟节点缓存失效；本修复只补宿主无障碍树刷新，不改变上游点击策略、物理触摸、防抖或图片回调。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定 snapshot 包含 clickability/enabled、设置页写入与 AppConfig 读取同一偏好、reader `onResume` 在文档刷新后调用无障碍刷新，以及 snapshot 差异触发既有 content-changed 通知。
- 边界：只刷新 Canvas 虚拟节点语义；不改变图片 alt、预览/脚本动作、图片资源请求、正文布局、旧阅读器主体或 WebView fallback。
- 验证：生产代码与回归源码已更新；等待本提交精确 SHA 的第一层验证结果。API 28/35 模拟器与第二层八大类验收未在本任务内启动；不访问服务器、不操作原始 APK/数据。
- 下一条第二类专属编号：567。


# 2026-12-25｜坏坏猫 UI 全页面地图与复刻基准归档（第一类专属任务 5）

## 本轮结论
- 已将原版主框架/首页/底部导航、搜索/结果、详情/目录、收藏夹/文件夹、我的/登录/设置等已知资源和调用链整理为统一 UI 复刻地图。
- 目前已确认原版 APK 含 665 个布局 XML；本轮不声称 665 个布局已逐个分析，主流程之外的登录、账户、缓存、本地导入、更多设置、弹窗和边缘状态仍有待映射。
- 已把静态证据、用户目标差异、跨类别交接和逐页验收基准写入 `docs/task-registers/01-BADCAT-UI-005.md`。
- **仅文档上传**：没有修改任何业务代码、资源、APK、数据库、原始数据、Gradle 或 workflow；未访问服务器、未构建、未启动 CI、未做设备写入。
- 下一条第一类专属编号 6。

---

# 2026-12-25｜当前工程 UI 与原版证据/用户目标差距审计（第一类专属任务 4）

## 本轮结论
- 当前首页 `MainActivity.buildHome()` 的主体是空 View 占位，缺原版热门搜索和漫画推荐内容区；历史文档曾提到“最近阅读”，但当前源代码未接入该面板。
- 当前底部导航是搜索/收藏夹/我的三入口，符合当前用户目标；原 APK 四入口仅作为原版基线，不得擅自恢复喵星。当前图标尺寸/颜色/旋转缩放动画与原版单次 Lottie 不同。
- 收藏夹已隐藏“书贴”页、标题为“小说”、保留三列网格和文件夹/批量移动；但右上角更多菜单仍有“开启/关闭小说文件夹”，与“不要右上角文件夹选项”冲突；单本长按进入多选而非直接移动。
- 我的页面已移除猫咪福利社，保留真实阅读时长、下载管理、书签管理，书源入口版本号五次点击后显示；当前资料头外观仍是简化版。
- 详情见 `docs/task-registers/01-BADCAT-UI-004.md`。仅源码静态审查，无业务代码修改、无构建/CI/设备验收。下一条第一类专属编号 5。

---

# 2026-12-25｜第一类四个主导航页面结构静态逆向（专属任务 3）

## 本轮确认
- 承接任务 2 已闭合的底部 Fragment 顺序，继续确认收藏夹、喵星、我的三个页面的布局根节点、子 Fragment、Tab 标题和动态列表结构。
- 进一步闭合福利区数据链：服务层构造 WelfareCenter Config.GetConfigRequest；公共配置管理器消费 GetConfigResponse.ActivityBar.ModuleList；WelfareEntity 从 ActivityBarModule 映射 label/icon/link/loginRequired/newReminder/adSource/pid；MyFragment 读取缓存列表交给 WelfareAdapter。具体“赚取现金”等条目仍需运行时配置响应，不猜造。
- 追加追踪收藏夹筛选弹层：五类名称集合为“综合、小说、漫画、影视、其他”；选择事件经 FavoritesFragment 传入 FavoritesNovelFragment 的 DataType 筛选接口。
- 追加追踪 MyFragment.onClick：消息→MyMessageActivity；原书贴管理→BookListManagerActivity；下载→CacheManagerActivity；反馈→业务反馈入口；历史→ReadRecordActivity；收藏同步→带登录分支的同步流程；设置→MoreSettingActivity；夜间模式→ReadConfig/ReaderSuperActivity；分享→分享对话框；资料修改→ModifyPersonalInfoActivity。动态福利条目内容仍待运行时数据确认。
- 收藏夹：`FavoritesFragment` 的 ViewPager 两页为“作品 / 书贴”，子页分别是 `FavoritesNovelFragment` 与 `BookListFavoritesFragment`；作品页包含 DataType 筛选和列表/网格/文件夹展示资源。
- 喵星：`BookListHomeRootFragment` 内部两页依次为“喵漫广场 / 喵书广场”，均由 `BookListHomeFragment` 承载。
- 我的：`MyFragment` 通过 `BaseHideStatusFragment` 的 ViewStub 装载 `fragment_personal_info`；确认资料头、阅读时长、常用功能、下载管理和猫咪福利社动态网格区域。
- 对照用户目标 UI，明确“作品→小说”“移除书贴页签”“书贴管理→书签管理”“移除猫咪福利社”的原版资源/类位置；未改业务代码。底部喵星与我的福利区不是同一个入口。
- 证据和未闭合项见 `docs/task-registers/01-BADCAT-UI-003.md`。仅静态逆向，未做动态页面验收、构建或 CI。下一条第一类专属编号 4。

---

# 2026-12-25｜第一类原版主页、导航与动画静态逆向（专属任务 2）

## 静态分析完成项
- 读取坏坏猫 1.5.0.5 原 APK 的主页/Activity/底栏布局、资源表、DEX 与 Lottie JSON；记录 APK SHA-256：`a62c16d99547854ff313f229649762f2d7898b4e2e0dc66574df4c43fa62480e`。
- 确认主页默认分类顺序 [0,2,3,4]（综合、漫画、影视、小说）、分类配置键、选中分类持久化键、顶部 Logo 动态加载和滚动位移/透明度公式。
- 确认底部搜索/收藏夹/喵星/我的四入口索引 0–3、点击/重复点击不同回调、单次 Lottie 播放及四动画元数据；确认右下角下载动画由下载状态驱动。
- **已闭合底部索引 → Fragment class 静态映射**：`MainActivity.<init>()` 将 `new MainActivity$1(this)` 写入列表 `n`；`MainActivity$1` 继承 `ArrayList`，构造时依次添加 `HomeFragment`、`FavoritesFragment`、`BookListHomeRootFragment`、`MyFragment`。`MainActivity.a(int)` 通过 `n[index]` 选择目标；`MainActivity$2` 实现 `BottomToolbarView$a` 并转发 `a(index)`。因此索引 0–3 分别对应搜索/HomeFragment、收藏夹/FavoritesFragment、喵星/BookListHomeRootFragment、我的/MyFragment。`onCreate(Bundle)` 虽为 native，但不阻断此映射，因为列表在 Java 构造方法中已建立；不得再把 `MainActivity.g()` 服务管理列表当作 Fragment 列表。
- 范围：第一类 Badcat UI；本轮仅原始 APK 静态分析和文档同步，没有修改业务代码、原始 APK/原始数据或访问服务器。
- 验证边界：未运行真机/模拟器动画和滚动观察、Gradle/JUnit/Instrumentation、API 28/35、第一层 CI 或第二层八大类；未构建 APK。不能把静态逆向描述为动态验收。
- 详情：`docs/task-registers/01-BADCAT-UI-002.md`。下一条第一类专属编号 3。

---

# 2026-12-25｜第二类原生阅读器保留能力连续迁移（任务 553–564）

本轮目标：先将旧阅读器仍承担的可迁移能力接入新 Canvas 阅读器；不提前删除旧阅读器主体、WebView fallback 或仍被新阅读器依赖的兼容层。

## 已接入真实调用链
- **553 原文进度定位**：进度百分比按 source UTF-16 长度计算；拖动时 source → layout 映射后调用 Canvas `showLayoutPosition`，映射缺失保留页索引回退。
- **554 键盘与滚轮**：迁移 Legado `prevKeys/nextKeys` 自定义键、PageUp/PageDown/Space、长按 repeat、音量键和 pointer/rotary wheel；连续滚动复用 Canvas scrollOffset/Scroller，fallback post 具有 document/chapter fence。
- **555 九宫格点击**：迁移九个 `clickAction*` 区域与 `pageTouchClick` 边缘 inset；章节导航、TTS 段落、书签、目录、朗读控制接入 Activity；当时动作 8/9/11/12 尚未迁移并明确提示，后续分别由任务 558–561 接入。
- **556 自动翻页**：迁移 EInk 定时翻页、普通分页渐进揭页、连续滚动速度推进；增加速度菜单和 start/pause/resume/stop；章节提交/清空、切章、朗读启动、后台/前台、对话框和销毁生命周期已接入。
- **557 下拉切换书签**：迁移 `pullToToggleBookmark` 开关、touchSlop/阈值、章节顶部连续滚动条件、拖动偏移/回弹和 ACTION_UP toggle；精确章节 key 与身份可确认的 legacy URL key 删除，避免误删重复 URL 章节；多指触摸取消候选。
- **558–561 九宫格核心动作**：action 9 替换规则开关、action 8 本机正文编辑 override、action 11 本书内搜索、action 12 阅读进度 Room 持久化与 WebDAV 同步均已接入真实 Activity/Legado 调用链；云端恢复带用户确认并保留 WebView/历史位置兼容。
- **562 onPause 同步收口**：WebView fallback 等待 DOM 视口采集后执行一次同步，500ms 兜底与异步回调通过原子一次性 completion 去重；不可采集/stale callback/同步异常均不会导致 pause 同步永久丢失。
- **563 本书内向上搜索顺序**：UP 范围跨章节时，前序章节的命中结果也按 pinned `selectContentSearchResults` 逆序；原始 matchOrdinal 保持稳定，WebView fallback 可正确定位。
- **564 本书内搜索前缀坐标**：无标题章节首段 paragraphIndent 合成前缀保存在 hit.searchPrefix；anchor 重建、当前方向锚点与 Canvas source UTF-16 映射统一使用完整前缀，避免遗漏缩进导致结果无法恢复或偏移。

## 当前边界与未完成项
- 本轮连续迁移任务 553–564，九宫格动作 8/9/11/12 已接入生产调用链；尚未运行回归/设备验收，不能仅凭源码接线宣布旧阅读器全部功能已经迁移或完全等价。
> 本段为 2026-12-25 任务553–564完成时的历史快照；AdBlock/AdMark JS lease、HTML tokenizer/资源、DOM 书签 fence 等后续已由任务511–532、546–551、622–635继续迁移。其旧退役门槛又被用户2026-12-28授权及任务818/819覆盖；当前状态以本文件顶部任务818–821记录为准。
- 历史退役门槛（2026-12-25）：当时要求正文、CSS/图片/资源、进度、书签、朗读、链接/交互等完成等价并通过验收后才删除旧阅读器主体。该门槛已被用户2026-12-28明确授权覆盖，任务818/819已执行；不得再将本条作为当前保留 reader WebView fallback 的依据。
- 验证状态：本轮未运行 Gradle/JUnit/Instrumentation、API 28/35、第一层 CI 或第二层八大类验收；未构建 APK。不能将源码静态审查记作运行验证。
- 下一条第二类专属编号：**565**。

---

# 第三类专属编号 508｜缓存 Bootstrap CookieStore 回归的全局状态隔离

- 日期：2026-12-25；基线 main：1e738903c89f302da8131f589374128eb6b4a2ce；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接第三类 507/506/505/504。
- 分类与范围：第三类第六项，宿主全局 owner 生命周期测试隔离；不属于第二类阅读器，不改变第三类前五项，也不改变 PoC-3/nested AJAX 门禁。
- 根因：Task507 的 Android instrumentation 在测试开始时先调用 BadcatRuntimeBootstrap.factory().create()，然后才捕获 CookieStore.currentBackend()；finally 恢复的是刚由本测试取得的 owner，而不是测试前进程级 facade 状态。如果此前 facade 为 null 或由另一个合法测试宿主 backend 占用，测试会泄漏/覆盖该状态，导致同进程后续测试受执行顺序影响。
- 修复：在任何 factory/bootstrap 获取动作之前快照 previousBackend；所有 factory 获取、engine 创建、facade reset/reacquire 断言均放入 try；finally 恢复真正的前置 backend（包括 null），并在 finally 后显式断言状态完全恢复。验证目标仍是 reset 后缓存 Bootstrap 能重绑同一个 owner、保持 factory/engine/registry identity。
- 实际调用链：BadcatRuntimeBootstrap.factory() → cached BadcatReadingEngineFactory.create() → SharedPreferencesSourceCookieJarOwner.get() → pinned CookieStore.install()；仅修正测试生命周期，不改生产 CookieStore backend 或数据语义。
- 固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9/app/src/main/java/io/legado/app/help/http/CookieStore.kt 的 CookieStore 是进程级 object facade；本地 adapter 对 facade 的 install/reset 属于测试控制面，必须恢复测试前状态。未改上游。
- 验证边界：只静态审查测试源码与调用顺序；Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK。使用 [skip ci]，未改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第三类专属编号 509。

# 第二类专属编号 535｜修复原生 CSS text-decoration:none 覆盖与不支持值回退

- 日期：2026-12-24；基线 main：`22ec7b17b6f5258658007b377576e8254a2a5856`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 Task534/418。
- 根因（任务535当时状态）：native CSS projection 的属性白名单接受任意 `text-decoration` 值，但 Spanned parser 仅识别 underline/line-through；合法 `none` 会被静默忽略，而当时原生未实现的 `overline` 也可能通过 projection。另当 CSS 为同一 HTML 元素设置 underline/line-through 时，原 TagSoup 的 `<u>/<s>/<strike>` span 未被覆盖，可能叠加成错误样式。后续任务581已将 overline longhand 接入 Canvas。
- 修复（任务535当时状态）：`ReaderCssDocument.renderNativeRules()` 只接受原生实际可绘制的唯一 token：`none`、`underline`、`line-through` 及后两者组合；当时 `overline`、重复 token、`none` 混合组合 fail-closed。后续任务581已扩展 overline longhand，任务637已扩展 double/wavy style；重复 token、非法 none 混用和未知值仍按当前 gate 规则 fail-closed。Spanned parser 将 `none` 作为显式装饰覆盖；CSS 装饰覆盖只移除同一精确文本范围内 TagSoup 产生的装饰 span，祖先范围更大的装饰 span 不被删除。
- 实际调用链：CSS profile → `ReaderCssDocument.renderNativeRules()` value gate → `LegadoPageHtmlSpannedParser.normalizeHtmlCss()` CSS wrapper → `parseCssSpanSpec()` → `applyCssSpanSpec()` exact-range decoration replacement → measured HTML columns → Canvas underline/strike rendering。
- 回归源码：JVM `ReaderCssDocumentTest` 覆盖 none 可进入 native、overline 和 none+underline 拒绝；Android instrumentation 覆盖 `<u>` + CSS none 移除同元素默认下划线、`<s>` + CSS underline 移除删除线并绘制下划线，同时保留 source UTF-16 map。
- 边界：只支持原生 renderer 已具备绘制能力的 text-decoration 子集；不支持的合法 CSS 值明确回退，不将其静默忽略。未宣称完整 CSS/HTML 等价；WebView fallback 保留。
- 状态：生产代码、JVM/Android instrumentation 回归源码与索引文档已更新；仅静态源码检查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。提交使用 `[skip ci]`，未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 536。

# 第二类专属编号 534｜补齐用户 CSS text-decoration 到 Canvas 的端到端回归

- 日期：2026-12-24；基线 main：`422b7499b0b334ec820144f0434c186a2e02ed3d`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核结论：`ReaderCssDocument.renderNativeRules()` 已允许 `text-decoration`；`LegadoPageHtmlSpannedParser.parseCssSpanSpec()` 已将 `underline` / `line-through` 转为 Android `UnderlineSpan` / `StrikethroughSpan`；HTML producer 将其映射为 `LegadoPageHtmlColumn.isUnderline/isStrikeThrough`，Canvas View 负责绘制对应装饰线。因此这不是生产代码缺失，不改 CSS 白名单或 parser。
- 实际调用链：CSS profile rule list → `ReaderCssDocument.renderNativeRules()` → parser `additionalCss` → Spanned CSS span → `LegadoPageHtmlLayoutProducer` measured HTML column → `LegadoPageReaderView` underline/strike drawing。
- 原回归缺口：既有 inline-style instrumentation 覆盖装饰 span，既有 profile→native→Canvas instrumentation 覆盖 word-spacing/font-feature-settings，但两者没有在同一条用户 CSS profile 路径上验证最终装饰列。
- 回归补齐：扩展 `readerCssProfileFlowsThroughNativeProjectionParserAndHtmlColumnMetrics`，在 profile CSS 中加入 `text-decoration: underline line-through`，并断言最终测量列同时保留 `isUnderline` 与 `isStrikeThrough`；原 source UTF-16 round-trip 断言保留。
- 边界：仅补齐既有原生能力的端到端回归证据，不宣称增加 CSS 属性支持或完成 CSS/HTML 等价；不改生产行为，不删除 WebView fallback。
- 本任务仅新增 Android instrumentation 回归源码，不修改生产实现；WebView fallback 保留。下一条第二类专属编号 535。

# 第二类专属编号 533｜全屏图片预览保留 alt 原文与 NBSP URL

- 日期：2026-12-24；基线 main：`93a34f98940784185f4fd3cf86099e7d580f6985`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 Task532/511/510。
- 根因：Task511 已把 ImageColumn.altText 接入兼容预览与直接预览的 PhotoView.contentDescription，但 ReaderImagePreview 仍用 `imageDescription.trim()`，会在最后一跳破坏 Task532 已统一保留的 alt 原文（含首尾空格/纯空格）。同一入口的 `url.isBlank()` 也把合法输入数据中的 NBSP 当成空 URL，与 Task532 的 HTML URL 边界相冲突。
- 修复：PhotoView 描述只对真正空字符串/缺失 alt 使用旧回退，非空 alt 原文逐字进入 contentDescription；图片 URL 入口只拒绝空字符串，不把 NBSP 当作 Unicode 空白过滤。没有改写 URL、Glide source owner、sourceId、预览生命周期或评论图片调用。
- 实际调用链：活动 HTML/普通正文 img → canonical src 与原始 alt → measured ImageColumn → SourceChapterActivity 两条章节图片预览回调 → ReaderImagePreview.show(url, sourceId, imageDescription) → URL empty guard / PhotoView.contentDescription / Glide.load(url)。固定上游 TextChapterLayout.setTypeHtml() 以 ImageSpan.source 作为图片来源并沿 ImageProvider 加载；本修复只闭合 Badcat 预览入口的字符串边界，不改变上游图片请求 owner。
- 回归源码：扩展 ReaderImagePreviewContractTest，锁定 imageDescription 不再 trim、URL 只检查 isEmpty、拒绝 url.isBlank 回退；原有两条章节图片回调都传入 column.altText 的数量断言保留。
- 边界：仅修复第二类全屏图片预览的 alt/URL 字符串边界；不宣称 HTML/DOM/CSS 或旧阅读器完整等价，不删除 WebView fallback。
- 状态：生产代码、contract 与项目索引已同步并静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 535。

# 第二类专属编号 532｜统一 HTML 图片 URL 预处理与 alt 原文保留

- 日期：2026-12-24；基线 main：`fbb378c69b3bf798e419cdf6713cf30afeea3826`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 Task531/530/529/528/515/418。
- 根因：Task531 为 HTML5 属性解码统一 ImageSpan source 后，仍沿用 Kotlin `trim()/isBlank()` 处理图片 URL 与 alt。Unicode trim 会把 NBSP 等 URL 数据误删；同时 alt 是描述文本，不应去掉用户写入的首尾空格。残留点分布在图片预取、alt occurrence key、ImageSpan 规范化、source-layout map、普通文本图片计划、HTML measured column 与 TalkBack 描述，可能导致图片尺寸 key/source-map/Canvas identity 分叉或 alt 被改写。
- 修复：在共享 HTML 属性 resolver 增加 URL 输入规范化，只剥除首尾 U+0000–U+0020，保留 NBSP；图片预取、alt source key、ImageSpan source 与 source-layout map 共用该规范值。普通文本中的 img 计划也从共享 HTML 属性解析器取首个 src 并应用同一 URL 规则。URL 有效性改用非空判断，不再把 NBSP-only 值当作空白。alt 完全保留已解码原文（包括空格）；仅真正空字符串/缺失 alt 使用“图片”回退，TalkBack inline/standalone 路径一致。
- 实际调用链：HTML attribute tokenizer/Jsoup attribute-context decode → `normalizeHtmlUrlAttribute` → `collectImageSources`/ImageProvider prefetch、`collectImageAltTexts` → TagSoup ImageSpan occurrence normalization/Drawable bounds → `createSourceLayoutMap` → `LegadoPageHtmlLayoutProducer`/Canvas ImageColumn → ReaderView/TalkBack labels。普通 TEXT img 的 planner 与预取/alt 也复用相同 src 语义。
- 回归源码：新增 Android parser instrumentation 覆盖首尾 TAB/CR/LF/SPACE 被剥除、NBSP 保留、ImageSpan source/Drawable 尺寸/source map 与 alt 空格一致；新增 HTML layout producer instrumentation 覆盖规范 src、NBSP key、尺寸与原始 alt 进入 Canvas；新增 accessibility JVM 回归覆盖带空格及纯空格 alt 不被裁剪/替换。ReaderView source contract 同步。
- 边界：只统一图片 URL 输入边界与 alt 原文保留；不代表完整 HTML tokenizer/DOM/CSS 等价，不改变 Legado 图片请求 owner/URL-option 语义，不删除 WebView fallback。
- 状态：生产调用链与回归源码已修改并静态审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 533。

# 2026-12-24｜第二类专属任务 531：统一 ImageGetter/ImageSpan HTML5 图片资源身份

- 将 Android TagSoup 产生的 ImageSpan source 按共享 HTML 属性 tokenizer 的活动 img occurrence 规范化；尺寸 Drawable、source-layout map、alt occurrence 和最终 Canvas ImageColumn 使用同一 src。
- 对 ImageSpan occurrence 与活动 img 不一致或 src 缺失的输入 fail-closed，保留 WebView fallback。

# 2026-12-24｜第二类专属任务 530：统一 Spanned parser HTML 属性语义

- HTML Spanned parser 的 CSS selector 属性、inline style、img ImageSpan source 映射和 fragment id/name 锚点统一复用资源 resolver 的 HTML tokenizer 属性解析；移除独立正则属性读取及二次局部实体解码。
- CSS class 与 `~=` word matching 改按 HTML ASCII whitespace 切分；新增 instrumentation 覆盖 HTML5 命名实体、重复属性 first-wins、CSS selector、fragment anchor 和 NBSP token。
- 仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未改写任何验证通过结论，WebView fallback 保留。

# 2026-12-24｜第二类专属任务 528：原生 HTML 图片提取遵守活动文档边界

- 图片源预取与 alt occurrence 队列改为共享 CSS resolver 的 HTML tokenizer；注释、script/style/raw-text、noscript、template、SVG/MathML foreign content、plaintext 后的伪 img 不再触发尺寸请求或污染重复 src alt 映射。
- 新增 Android parser instrumentation，覆盖惰性/外来 img 与活动文档重复 src 顺序；沿用既有 ImageProvider 与 Canvas ImageColumn/TalkBack 链路。仅静态复核，NOT RUN；不修改验证结果，WebView fallback 保留。

# 2026-12-24｜第二类专属任务 527：按 HTML 首个 base[href] 语义处理空 href

- 修正外部 stylesheet resolver 跳过空/空白 `base[href]`、错误采用后续 base 的问题；第一个具有 href 属性的 base 生效，空 URL reference 回落章节文档 URL；无 href 属性的 base 不阻断后续候选。
- 更新生产 resolver 与 JVM 回归，覆盖空字符串、boolean href 和实体解码后仅含 C0 空白；沿用现有 AnalyzeUrl/baseUrl 请求链，不改变 CSS 请求 owner 或 WebView fallback。

# 2026-12-24｜第二类专属任务 526：CSS media 仅按 ASCII whitespace 修剪

- 修复 CSS media classifier 使用 Kotlin `trim()/isBlank()` 将 NBSP 等 Unicode 空白误当 CSS whitespace 的问题；`trimCssWhitespace()` 仅识别 TAB/LF/FF/CR/SPACE，非法/未知 media 继续 fail-closed。
- link/style/@import/@media 共用 `classifyScreenMedia()`；新增 JVM 回归覆盖 NBSP 前后缀、正常 ASCII 空白与资源提取 fail-closed。仅静态审查，测试 NOT RUN；不修改验证结果，WebView fallback 保留。

# 2026-12-24｜第二类专属任务 525：统一 HTML 属性字符引用解码

- 修复资源属性 decoder 仅处理五种常见实体、漏掉数字/其它命名引用，且 rel/media 未解码的问题；属性 tokenizer 统一使用现有 Jsoup 1.23.2 `Parser.unescapeEntities(value, true)`，href/base 不再二次局部替换。
- base/link/style media/rel/href 共用已解码属性值；新增 JVM 回归覆盖数字/命名 href、编码 rel token/空格与 base URL。Jsoup API 源码已核对；Gradle/JUnit 等测试 NOT RUN，不修改验证结果，WebView fallback 保留。

# 2026-12-24｜第二类专属任务 524：统一 HTML 资源属性 tokenizer

- 修复外部 CSS 资源解析器通用属性读取仍使用 Unicode `\s` 正则、重复属性 last-wins 及属性名斜杠误拆分的问题；改为 HTML ASCII whitespace tokenizer，保留 NBSP/斜杠值，按 HTML first-duplicate-wins 语义解析，rel token 同样按 ASCII 空白切分。
- base/link/style media/rel/href 与 disabled 过滤、CSS 请求提取和最终 stylesheet 顺序共用解析结果；新增 JVM 回归覆盖 NBSP、重复属性和斜杠属性名。仅静态审查，测试 NOT RUN；不修改验证结果，WebView fallback 保留。

# 2026-12-24｜第二类专属任务 523：按 HTML ASCII 空白识别 disabled 属性边界

- Task522 的属性 token 扫描仍使用 Unicode `isWhitespace()`，可能把 NBSP 等未加引号属性值字符误判为真实属性分隔符；改用 HTML ASCII whitespace（TAB/LF/FF/CR/SPACE）。
- 新增 JVM 回归覆盖 NBSP 值内字符保留 stylesheet、TAB 分隔真实 disabled 时排除 stylesheet，并锁定 CSS href extraction 与 ordered link predicate 一致。仅静态审查，测试 NOT RUN；不修改验证结果，WebView fallback 保留。

# 2026-12-24｜第三类专属任务 507：动态验证缓存 Bootstrap 重绑 CookieStore owner

- 扩展真实 Android 宿主 instrumentation：通过缓存 `BadcatRuntimeBootstrap.factory()` 在全局 CookieStore facade reset 后重新取用 factory，断言同一 factory、ReadingEngine、owner backend 与全局 registry identity；finally 恢复 backend。
- 此项补齐 Task506 静态调用顺序之后的动态宿主回归源码；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK；不改变 PoC-3 门禁，WebView/其它兼容边界不受影响。

# 2026-12-24｜第二类专属任务 522：按 HTML 属性名精确识别 disabled

- stylesheet link 的 disabled 子串正则误把 data-disabled/aria-disabled/属性值文本当作真实 boolean disabled，导致合法 CSS 被跳过。改用按 HTML 属性 token 名扫描，并同时接入 CSS 请求筛选和最终 stylesheet 顺序筛选。
- 新增 JVM 回归覆盖 disabled 存在、disabled="false"、近似属性名和两条真实资源入口；静态审查补齐 assertFalse/assertTrue 导入；NOT RUN。只记录实现范围，不修改验证结果；WebView fallback 保留。
# 2026-12-24｜第二类专属任务 521：隔离 SVG/MathML 外来内容中的伪文档 CSS 资源

- 共享 HTML resource scanner 仍将 SVG/MathML 内同名 base/link/style 当作 HTML 文档资源；foreignContentDepth 已跟踪但未参与收集门禁，可能改写 base URL、触发伪 CSS 请求并污染 stylesheet 顺序。
- 仅从活动 HTML、非 template/foreign 内容收集 base/link/style；foreign style 继续按 raw-text 边界跳过。新增 JVM 回归覆盖 SVG/MathML 伪资源与外层真实资源顺序；NOT RUN。只记录实现范围，不修改验证结果；WebView fallback 保留。
# 2026-12-24｜第二类专属任务 520：修正 HTML raw-text 结束标签与属性引号边界

- raw-text scanner 按 HTML ASCII whitespace/solidus/`>` 边界识别 appropriate end tag，接受带属性结束标签并正确保留 quoted `>`；HTML 属性引号不把反斜杠视为转义符。
- 新增 JVM 回归覆盖相似前缀/非法空格/非 ASCII 空白伪结束标签、真实带属性结束标签及反斜杠属性值后的真实 stylesheet；NOT RUN。仅记录实现范围，不修改验证结果；WebView fallback 保留。
# 2026-12-24｜第二类专属任务 519：忽略 noscript raw-text 中的伪 CSS 资源

- 外部 CSS resource scanner 漏掉 scripting-enabled HTML 的 `noscript` raw-text 边界；项目 WebView 池启用 JavaScript，noscript 内标签形文本不能作为当前文档 base/link/style 资源。
- 将 `noscript` 纳入现有 raw-text 跳过集合；新增 JVM 回归覆盖伪资源忽略及 noscript 后真实 base/inline style/stylesheet 顺序；NOT RUN。仅记录实现范围，不修改验证结果；WebView fallback 保留。
# 2026-12-24｜第二类专属任务 518：HTML template 惰性内容不参与文档 CSS 资源扫描

- 外部 CSS resource scanner 增加 template nesting depth；template contents 不属于当前活动文档树，内部 base/link/style 不得改变文档 base URL、触发 CSS 请求或参与 stylesheet 顺序；嵌套 template 按深度跳过，模板外资源维持原顺序。
- 新增 JVM 回归覆盖外层/嵌套 template 伪资源忽略，以及模板后真实 base、inline style、stylesheet link 正常提取；NOT RUN。仅记录实现范围，不修改验证结果；WebView fallback 保留。
# 2026-12-24｜第二类专属任务 517：HTML plaintext 终止后续资源扫描

- Task516 的资源 scanner 补齐 HTML `plaintext` tokenizer EOF 语义：确认 HTML 内容后，真实 plaintext 起始标签之后直到文档结束均视为文本，不再提取伪 base/link/style；SVG/MathML 外来内容中的同名标签无法确认 HTML EOF 语义时 fail-closed。
- 新增 JVM 回归覆盖 plaintext 前资源保留、后续伪资源忽略、ordered stylesheet 顺序及外来内容 fail-closed；NOT RUN。只记录实现范围，不修改验证结果；WebView fallback 保留。
# 2026-12-24｜第二类专属任务 516：CSS 资源扫描遵守 HTML 注释与 raw-text 边界

- 外部 CSS resolver 不再用全局正则从完整 HTML 文本提取 base/link/style；改用带引号边界的 HTML tag scanner，跳过注释、script/style、textarea/title 等 raw-text 内容。
- base URL、外部 stylesheet href、inline style 内容和最终 stylesheet document order 共用同一真实资源扫描结果；不完整注释/tag/raw-text fail-closed。
- 新增 JVM 回归源码覆盖注释与 script 字符串中的伪标签、真实资源及顺序；NOT RUN。只记录实现范围，不修改验证结果；WebView fallback 保留。
# 2026-12-24｜第二类专属任务 515：HTML 重复 src 图片保留独立 alt

- HTML alt side-channel 从 source→单一描述改为 source→按出现顺序的 alt 列表，缺失 alt 也保留 null 槽位；producer 按 ImageSpan occurrence 将各自描述传入 measured ImageColumn。
- 新增 parser 重复 URL/实体解码/缺失 alt 测试、HTML producer instrumentation 与 reader contract，NOT RUN。此处只同步实现范围，不修改验证结果；WebView fallback 保留。

# 2026-12-24｜第二类专属任务 514：修复图片无障碍占位符与多图片坐标替换

- Canvas 正文描述补识别固定上游普通 TEXT 图片规范化字符 `祢`；保留原始 `袮`、评论 `꧁`、HTML U+FFFC。多个图片按逆序 UTF-16 offset 替换，避免前一张 alt 扩展后移动后续图片位置。
- 更新 JVM helper 回归与 reader contract，覆盖 emoji UTF-16、多图片扩展、HTML/评论占位符和缺失 alt fallback，NOT RUN。此处只同步实现范围，不修改验证结果；WebView fallback 保留。

# 2026-12-24｜第二类专属任务 513：修复图片预览 contract 的 Kotlin 字符串模板错误

- Task511 的 contract 使用字面 `$it` 匹配生产字符串时未转义，修复为 `\$it`；并锁定两个章节图片预览 callback 都传入 alt，评论图片调用不变。
- 仅静态测试源码复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。此处只同步实现范围，不修改验证结果。

# 2026-12-24｜第二类专属任务 512：阅读器整体描述使用图片 alt

- Canvas 主 View 的可访问描述按 measured image column 的 UTF-16 chapter offset 将 inline/HTML 图片占位符替换为 alt；独立图片行播报 alt，缺少 alt 仍回退“图片”。
- 新增 JVM helper 回归与 reader contract 源码，NOT RUN。此处只同步实现范围，不修改验证结果；WebView fallback 保留。

# 2026-12-24｜第二类专属任务 511：图片预览弹窗沿用正文 alt 描述

- 正文图片打开全屏 PhotoView 时将 measured ImageColumn.altText 传入预览；PhotoView.contentDescription 使用真实替代文本，空 alt 保持原有通用描述。评论图片旧调用不变。
- 新增 ReaderImagePreview contract 源码，NOT RUN。此处仅同步实现范围，不修改验证结果；WebView fallback 保留。

# 2026-12-24｜第二类专属任务 510：普通正文图片 alt 文本接入 Canvas 无障碍

- 普通正文 `<img alt>` 在 ChapterContentPlan 中保留已解码 alt，并经 inline placeholder/standalone image 两条 ChapterBody producer 路径写入 measured ImageColumn；TalkBack 节点复用该字段作为可访问名称。
- 新增 planner JVM、Android producer instrumentation 与 reader contract 源码，NOT RUN。此处只同步实现范围，不修改验证结果；WebView fallback 保留。

# 2026-12-24｜第二类专属任务 509：TalkBack 图片点击采用语义激活

- TalkBack ACTION_CLICK 直接代表辅助技术完成的语义激活；按 clickImgWay 选择预览/脚本/忽略，不再等待第二次 ACTION_CLICK，也不污染物理触摸双击计时。物理触摸仍保留原双击/防抖逻辑。
- 新增 policy JVM 回归并扩展 reader contract，NOT RUN。此处只记录实现范围，不更新验证结果；WebView fallback 保留。

- 图片预览/脚本回调缺失时不再伪报 ACTION_CLICK 成功；双击首击只对物理触摸消费，TalkBack 不发送虚假的 TYPE_VIEW_CLICKED。
- 生产调用链使用共享 dispatch helper；新增 JVM dispatch 回归并扩展 reader contract，NOT RUN。此处只记录实现范围，不更新验证结果；WebView fallback 保留。

- 504：Canvas 外部正文链接复用固定上游打开确认流程；目录章节跳转与同文档锚点继续在阅读器内处理。
- 505：Canvas 触摸与 TalkBack 图片点击共用 `clickImgWay` 策略，避免无障碍路径绕过用户选择的预览、兼容、禁用、双击和默认模式。
- 506：无障碍节点仅在真实回调执行后发送 `TYPE_VIEW_CLICKED`；被策略忽略的图片动作不再伪报成功。
- 本条仅同步实现范围和迁移审计索引；不在此处改写或推断任何验证通过结论。WebView fallback 仍保留。

# 第二类专属编号 466｜Canvas 阅读正文接入 TalkBack 无障碍描述

- 日期：2026-12-24；基线 main `a20847c9d8500aeb4777900ecc24b63fa5d62b3a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：旧 WebView 的 DOM 文本天然进入 Android 无障碍树；Canvas `LegadoPageReaderView` 虽可聚焦，但 `contentDescription` 仅播报“第几页/共几页”，屏幕阅读器无法读取页面正文。旧阅读器与 Canvas 的正文交互迁移尚未达到无障碍等价。
- 修复：新增有界 `LegadoPageAccessibilityDescription`，组合章节标题、页码和实际可见行文本；连续滚动按 viewport 与测量行几何只提取当前可见行，双页按 chapter UTF-16 顺序排序；空白/图片行和按钮标签提供可读回退。描述长度限制 4000 UTF-16 单元且不会截断代理对。
- 更新时机：章节提交/清空、离散页切换，以及连续滚动的拖动/惯性滚动都刷新描述；连续滚动即使页索引不变、可见行变化也会更新，且仅在描述变化时写入 View。
- 回归源码：新增 JVM helper 测试覆盖章节/页码/正文、空章节、空白行、页码钳制和代理对安全截断；扩展 Canvas reader contract 锁定可见行几何、按钮标签与实时描述接线。
- 边界：这补齐 Canvas 主 View 的正文可朗读文本，不等于完整 WebView 无障碍树等价；链接、图片替代文本、评论/书评及按钮的独立虚拟节点/焦点操作仍需后续迁移。WebView fallback 保留，不删除旧 renderer。
- 状态：生产代码与回归源码、第二类索引、quick-start、任务登记簿和项目清单已同步；仅静态源码/调用链审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 467。


# 第二类专属编号 465｜Canvas 朗读高亮迁移为整段跟随

- 日期：2026-12-24；基线 main `a37b2d933d0deead77bb8605e374ea9fd58f3d87`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 旧阅读器功能缺口：WebView 的 `.reader-paragraph.read-aloud-active` 对整段应用背景高亮；固定上游 `TextPage.upPageAloudSpan()` 也按当前朗读 UTF-16 位置标记当前段落及其后续行。Canvas 旧实现只给命中朗读位置的单个 measured column 绘制蓝色矩形，段落其它行没有高亮，且视觉颜色与旧 renderer 的暖黄色段落背景不一致。
- 修复：Canvas 根据 `sourceLayoutMap` 映射后的 chapter layout UTF-16 位置，查找所属的 measured paragraph number；绘制该段落所有可见行的圆角暖黄色背景，跨分页/连续滚动均按同一 paragraph number 命中。双页模式按左右页分别绘制；章节没有有效 paragraph metadata 时保留原精确列回退；切章、提交新布局和停止朗读均清除段落身份。
- 上游对照：固定上游 `app/src/main/java/io/legado/app/ui/book/read/page/entities/TextPage.kt` 的 `upPageAloudSpan()` 以朗读位置定位段落并标记整段；Badcat 旧 WebView 使用 `ReaderCssDocument.kt` 的 `.read-aloud-active` 背景色。本修复只迁移阅读器朗读高亮视觉/段落范围，不改变 TTS 服务、朗读进度、自动跟随和上游分页契约。
- 回归：新增 JVM 测试覆盖朗读位置定位段落、段落跨页时所有行持续高亮、下一段不被误高亮及无效位置不伪造段落；扩展 Canvas reader source contract 锁定 Activity 映射接线、整段背景绘制和旧 CSS 颜色。
- 迁移边界：本项关闭 Canvas 与旧 WebView 在朗读高亮范围/颜色上的一项可复现差异；不代表朗读控制、DOM 注入、AdMark/净化、CSS/HTML 或特殊资源全量等价，不删除 WebView fallback。
- 状态：生产代码与回归源码、第二类索引、quick-start、任务登记及项目清单已同步；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 466。

# 2026-12-24｜第二类专属编号 464：延迟书签段落失效时回退到该书签自身的 scrollY

- 修复 WebView 延迟加载时，已有 paragraph ID 的书签若在当前 HTML 文档中找不到该段落，错误使用章节级 pendingScrollY 的问题；单独保留书签自己的 fallbackScrollY，并在书签身份 fence 匹配后仅于段落恢复失败时应用。
- 保持段落 ID + viewport offset 优先；回写原书签 key；同章节 rerender 保留待恢复身份。扩展 Activity 源码契约，WebView fallback 保留；本轮未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。

# 2026-12-24｜第二类专属编号 463：延迟恢复段落书签后同步原书签视口锚点

- 修复已有 paragraph ID 的书签在 WebView 延迟加载时只恢复位置、不回写原书签 viewport key 的缺口；所有带 bookmark key 的恢复保留 key/chapter/documentVersion，恢复成功或确实执行 fallback 后更新原书签 anchor。无 ID 且无 fallback 不写入任意位置。
- 同步 SourceChapterReadAloudHostContractTest、第二类索引、quick-start 与 418 退役审计；WebView fallback 保留。仅静态复核，未运行验证/构建/CI。

# 2026-12-24｜第二类专属编号 462：同章节重排版保留待恢复旧书签身份

- 修复旧书签等待 WebView 加载期间，同章节 onResume/主题/字体重排版递增 documentVersion 后丢失 pending bookmark 的问题；新文档身份只在 bookmark key、scrollY 和 chapter URL 仍匹配时续接，跨章节仍由身份门禁隔离。
- 同步 SourceChapterReadAloudHostContractTest 源码契约、第二类索引、quick-start 与 418 退役审计。

# 2026-12-24｜第二类专属编号 461：旧 scrollY 书签恢复后回写稳定 Canvas 锚点

- 修复旧书签首次恢复后只更新章节级 scroll key、没有更新原书签 key 的缺口。旧书签首次恢复 scrollY 后，将可见 paragraph ID/viewport offset 回写原书签；WebView 已就绪和等待 onPageFinished 两条路径均覆盖。
- 延迟回写绑定 bookmark key、chapter URL 与 documentVersion；切章或文档重载后旧回调不再污染新章节。保留原章节进度保存、DOM 兼容恢复和 WebView fallback。
- 扩展 SourceChapterReadAloudHostContractTest 源码契约；仅静态审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。
- 第二类专属编号：已登记 1–461，下一条 462。

# 2026-12-24｜第二类专属编号 459：按 CSS media-type 语义忽略非屏幕媒体类型

- 共享 screen media-type 分类器此前只认识 all/screen/print 及少量否定组合；speech/projection 等简单合法非屏幕媒体类型会不必要地触发旧 WebView fallback。
- 分类器现对简单 media-type identifier 统一处理可选 only/not 前缀；screen/all 正向命中，其他简单媒体类型在 screen 下不命中，not 取反。link/style/@import/@media 共用同一实现；复合 viewport feature query 继续 fail-closed。
- 新增 JVM resolver 回归和 Android parser instrumentation 源码，覆盖非屏幕媒体忽略、not speech 生效、逗号列表、资源提取、缓存身份与 source UTF-16 map。
- 仅静态审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView fallback 保留。
- 第二类专属编号：已登记 1–459，下一条 460。

# 2026-12-24｜第四类专属编号 2：AdMark DEX callback contract

- 原版 DEX 已确认 adMark handler、确认流程、report API 路径、onDeleteAd callHandler payload 形状与 JSBridge transport 入口；markRules 仍为 opaque values。
- 新 app 尚未实现 JSBridge queue transport、issued/report API 认证、确认 UI 和页面侧 DOM 删除 handler；不能宣称 AdMark 闭环。
- 新增 payload JSON escaping 测试源码；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 第四类专属编号：已登记 1–2，下一条 3。

# 第二类专属编号 453｜Canvas HTML fragment 锚点真实定位

- 日期：2026-12-24；基于 main `9491e55afb0a6dd44c4e047381b1d7e6c9e9e87f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务449虽保留 URI fragment，但 HTML parser 未记录 `id` / `a[name]` 与原始章节正文的 UTF-16 对应关系，Activity 点击回调因此只能提示暂不支持；仅按可见文本搜索会在重复文本、实体、图片占位和 HTML 标签删除后跳错位置。
- 修复：Spanned parser 扫描原始 HTML 标签，记录首个同名锚点的原始 source UTF-16 offset（跳过 script/style，支持实体解码、`id` 和旧式 `a[name]`）；HTML producer 将元数据向上返回，章节 body producer 经完整 sourceLayoutMap 转成含标题偏移的绝对 Canvas layout UTF-16 位置，assembler 随布局结果发布。Activity 对同文档 fragment 解码后调用现有 `showLayoutPosition`；未知锚点明确提示，不再伪称已跳转。末尾锚点定位钳制到最后一条可见测量行。
- 回归源码：parser instrumentation 覆盖实体 ID、旧式 name、空锚点、重复 ID 首个优先、script 内伪锚点排除及 source-map 对应；body producer instrumentation 验证锚点经章节 source map 和标题偏移映射为绝对布局位置；assembler JVM 回归锁定元数据发布；fragment percent decoding/加号保留单测和 Activity→body map→assembler→Canvas 接线契约。
- 状态：生产代码、回归源码、第二类索引、quick-start 与任务登记已同步；完成静态差异/调用链复核。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。WebView fallback 保留。下一条第二类专属编号 454。

# 第二类专属编号 453｜Canvas HTML fragment 锚点真实定位

- 日期：2026-12-24；基于 main `9491e55afb0a6dd44c4e047381b1d7e6c9e9e87f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务449虽保留 URI fragment，但 HTML parser 未记录 `id` / `a[name]` 与原始章节正文的 UTF-16 对应关系，Activity 点击回调因此只能提示暂不支持；仅按可见文本搜索会在重复文本、实体、图片占位和 HTML 标签删除后跳错位置。
- 修复：Spanned parser 扫描原始 HTML 标签，记录首个同名锚点的原始 source UTF-16 offset（跳过 script/style，支持实体解码、`id` 和旧式 `a[name]`）；HTML producer 将元数据向上返回，章节 body producer 经完整 sourceLayoutMap 转成含标题偏移的绝对 Canvas layout UTF-16 位置，assembler 随布局结果发布。Activity 对同文档 fragment 解码后调用现有 `showLayoutPosition`；未知锚点明确提示，不再伪称已跳转。末尾锚点定位钳制到最后一条可见测量行。
- 回归源码：新增 parser instrumentation 覆盖实体 ID、旧式 name、空锚点、重复 ID 首个优先、script 内伪锚点排除及 source-map 对应；新增 fragment percent decoding/加号保留单测和 Activity→body map→assembler→Canvas 接线契约。
- 状态：生产代码、回归源码、第二类索引、quick-start 与任务登记已同步；完成静态差异/调用链复核。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。WebView fallback 保留。下一条第二类专属编号 454。

# 2026-12-24｜净化脚本真实章节 URL（第二类专属编号 452）

- onPageFinished 仅在现有 synthetic document URL fence 通过后，将同一 documentVersion 捕获的真实 currentChapterUrl 交给 Badcat purification adapter；不再把 reader.invalid synthetic base 当成来源 URL。
- 新增 source URL 捕获与 adapter 参数源码契约；静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 第二类专属编号：已登记 1–452，下一条 453。

# 2026-12-24｜第二类任务 448–449 同步

- 448：Badcat DOM 注入脚本需要真实 DOM 时，Canvas 路径强制走 WebView fallback；AdMark markRules 仍未实现，不能推断。
- 449：相对链接按当前章节 URL 解析，同书目录链接在 app 内跳章；外部 HTTP(S) 才打开浏览器；本章 fragment anchor 明确未支持。
- 静态审查和源码契约已完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 第二类专属编号：已登记 1–449，下一条 450。

# 2026-12-24｜按显示开关过滤图片尺寸请求（第二类专属编号 447）

- title image 仅在 showTitle && showTitleImage 时参与尺寸解析；body images 仅在 enableImage 时参与。隐藏图片不再触发 ImageProvider.getImageSize/cacheImage 下载与缓存。
- 修正 resolver 文件头错误的“永不下载/缓存”描述；新增资源过滤单测与 Activity 接线契约。
- 静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 第二类专属编号：已登记 1–447，下一条 448。

# 2026-12-24｜HighlightSpacing metric-style 行高/基线一致性（第二类专属编号 442）

- pinned `HighlightSpacing.resolve` 的 metric-run predicate 为 `changesTextMetrics`；本地原先只捕获 fontSize 的逐行 ascent/descent，现扩展到 letterSpacing-only metric spans。
- 更新 ZhLayout/StaticLayout per-line metrics 的源码契约和 Android instrumentation 回归源码；source UTF-16、标点压缩、WebView fallback 未改。
- 静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 第二类专属编号：已登记 1–442，下一条 443。

# 2026-12-24｜WebView fallback 延迟实例化（第二类专属编号 439）

- 常规 Canvas 初始化不再构造 WebView；readerContent 初始仅挂载 Canvas。native layout 失败/不支持或旧 DOM 书签恢复时才幂等创建 WebView 并加载原 HTML。
- 保留 WebView 原安全设置、净化回调、DOM anchor/scroll 恢复；补齐 lazy body 访问保护、Canvas 音量翻页与 onDestroy 销毁。
- 新增 legacyWebViewIsCreatedOnlyForNativeFallback 源码契约测试；静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 第二类专属编号：已登记 1–439，下一条 440。

# 2026-12-24｜退役实验 RecyclerView 段落 renderer（第二类专属编号 438）

- 专属编号 438：Canvas 连续滚动已接管历史段落模式偏好；删除隐藏 RecyclerView/ReaderParagraphAdapter、专属 rows/position/compatibility helper 及不可达的 Activity 切换、视口、进度、书签和朗读分支。保留旧 preference key → `PageAnim.scrollPageAnim` 映射。
- 更新 SourceChapterReadAloudHostContractTest；保留 Canvas UTF-16 anchor、旧 WebView DOM 书签兼容、按需 fallback 与净化回调。旧 WebView 未删除。
- 静态源码审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。
- 第二类专属编号：已登记 1–438，下一条 439。

# 2026-12-24｜CSS profile 到原生 HTML 列模型端到端回归（第二类专属编号 437）

- 专属编号 437：新增真实调用链 instrumentation，profile selector 经 native CSS projection → parser additionalCss → StaticLayout → LegadoPageHtmlColumn；断言 wordSpacingPx/fontFeatureSettings 与 source UTF-16 mapping。
- 仅测试变更，静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。
- 第二类专属编号：已登记 1–437，下一条 438。

# 2026-12-24｜HTML parser Kotlin 正则转义修正（第二类专属编号 436）

- 专属编号 436：修复三处普通 Kotlin 字符串中的非法单反斜杠正则转义，恢复 `\\s`；不改动 raw triple-quoted regex；新增源码契约锁定两种转义形态。
- 静态逐行审查完成，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。未触发 CI。
- 第二类专属编号：已登记 1–436，下一条 437。

# 2026-12-24｜原生 CSS font-feature-settings 映射到 TextPaint（第二类专属编号 435）

- 专属编号 435：安全子集 font-feature-settings 接入 native CSS allowlist 与 CssFontFeatureSpan；normal、on/off、整数 feature value 规范化，measure/draw 一致，非法/重复/超界值继续 fail-closed。
- 新增 CSS projection 单测和 parser instrumentation；静态审查完成，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView fallback 未删除。
- 第二类专属编号：已登记 1–435，下一条 436。

# 2026-12-24｜原生 CSS word-spacing 迁移到 TextPaint（第二类专属编号 434）

- 专属编号 434：将合法 word-spacing CSS profile 从 WebView-only 降级项迁入 native，支持 bounded px/pt/em/normal；CSS span 同时覆盖 TextPaint measurement/draw，复用现有 HTML layout metrics；calc/超限值继续 fail-closed。
- 新增 native CSS projection 单测和 HTML parser instrumentation，source offset 保持断言；静态审查完成，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView fallback 未删除。
- 第二类专属编号：已登记 1–434，下一条 435。

# 2026-12-24｜旧书签恢复后立即缓存 Canvas 视口锚点（第二类专属编号 433）

- 专属编号 433：当前章节 DOM viewport snapshot 解析成功后立即更新内存 pending anchor，再异步写 SharedPreferences；onPageFinished 与旧 scrollY bookmark 恢复后主动保存当前 viewport，确保 Canvas 重排可立即接管。
- 扩展 Activity 源码契约；静态审查完成，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView fallback 未删除。
- 第二类专属编号：已登记 1–433，下一条 434。

# 2026-12-24｜书签锚点迁移与旧 scrollY 兼容回退（第二类专属编号 432）

- 专属编号 432：WebView fallback 保存新书签时记录稳定 paragraph ID 和 viewport offset；Canvas 跳转优先用 UTF-16/sourceLayoutMap 恢复。旧书签缺少锚点时，按需加载/显示 WebView 并恢复原 scrollY；修正缺失 native page 时误把 scrollY 当页码的问题。
- 扩展 Activity 源码契约；静态审查完成，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView fallback 仍保留。
- 第二类专属编号：已登记 1–432，下一条 433。

# 2026-12-24｜Canvas 接管旧 WebView 视口锚点与像素偏移（第二类专属编号 431）

- 专属编号 431：Canvas 布局恢复优先读取原生 source UTF-16 位置；缺失时从当前章节旧 WebView paragraph ID 解析 UTF-16 起点，并将 viewport pixel offset 一并恢复到 Canvas 连续滚动位置，防止 fallback→Canvas 切换回到章节开头。
- 扩展 Activity 接线契约和 ReadAloudTextMap paragraph ID 单元断言；静态审查完成，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView fallback 未删除。
- 第二类专属编号：已登记 1–431，下一条 432。

# 2026-12-24｜实验段落模式迁入原生 Canvas 连续滚动（第二类专属编号 430）

- 专属编号 430：保留历史段落模式 preference key，将其映射为 Canvas `PageAnim.scrollPageAnim`；Canvas 成功路径统一使用原生 renderer，不再切换独立 RecyclerView；WebView 仅保留原生不支持章节的按需 fallback。
- 更新设置文案与 Activity 源码契约；静态审查完成，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView fallback、ReaderParagraphAdapter 旧代码和第四类净化依赖均未删除。
- 第二类专属编号：已登记 1–430，下一条 431。

# 2026-12-24｜Canvas 布局与 fallback 章节身份精确快照（第二类专属编号 429）

- 专属编号 429：Canvas 异步布局请求、已发布布局持久化身份及待恢复 fallback viewport 改用正文/标题 String 与正文块 List 精确快照；移除 chapter identity hash 比较，避免碰撞让旧布局或旧视口通过身份校验。
- 扩展 Activity 源码契约；仅 GitHub 源码静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。旧 WebView fallback 保留。
- 第二类专属编号：已登记 1–429，下一条 430。

# 2026-12-24｜段落 renderer 章节身份精确快照（第二类专属编号 428）

- 专属编号 428：将任务 427 中正文/图片锚点的 hashCode 身份判断替换为不可变 String/List 精确快照；DOM 回调、段落进度 post、视口恢复 post 和已提交布局元数据使用一致的精确相等检查，避免哈希碰撞导致旧章节回调误通过。
- 扩展两条 Activity 源码契约；仅 GitHub 源码静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。旧 WebView fallback 保留。
- 第二类专属编号：已登记 1–428，下一条 429。

# 2026-12-24｜段落模式退出的旧 DOM 视口恢复文档身份门禁（第二类专属编号 424）

- 专属编号 424：修复 `exitParagraphMode()` 在 Canvas 未完成时仍直接对休眠 WebView 执行 DOM 视口恢复的问题。仅当前 fallback 文档 URL 匹配且加载完成时允许 DOM 恢复；UI post 回调再次校验文档版本、章节 URL、当前文档 URL/加载状态。fallback 未就绪时保留 item/offset，由后续按需加载及 onPageFinished 恢复链处理。
- 新增 Activity 源码契约 `paragraphModeExitRestoresDomAnchorOnlyIntoCurrentCompletedFallbackDocument`。本轮只做源码静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；旧 WebView fallback 保留。
- 第二类专属编号：已登记 1–424，下一条 425。

# 2026-12-24｜旧 WebView 阅读器职责迁移与退役门槛复审（第二类专属编号 418）

- 专属编号 418：复审 SourceChapterActivity 的 Canvas、旧 body WebView 与实验段落 RecyclerView 三条正文呈现路径；确认 WebView 仍每章无条件生成/加载 HTML，并承担 native CSS/布局/高亮/动画失败 fallback、DOM 视口采集/恢复、旧书签/滚动分支及朗读 DOM 高亮。Canvas 已接管多项能力，但 CSS/HTML、高亮、特殊资源、DOM 依赖、段落 renderer 与 WebView purification 仍未完成迁移。
- 明确退役顺序：先建立 renderer-neutral 正文/状态源，迁移 DOM-only 状态与功能，补齐 CSS/HTML/资源/高亮兼容，统一段落 renderer，解耦第四类净化依赖；再把 WebView 改为按需 fallback；完成真实书源及 API28/35 验收后才允许删除。详细证据与门槛见 `docs/task-registers/02-READER-418.md`。
- 本条仅为源码调用链复审和迁移门槛登记，不代表任何能力迁移完成；未修改生产代码，Gradle/JUnit/Instrumentation/API28/35/CI 均 NOT RUN，未构建 APK。旧 WebView 必须保留。
- 第二类专属编号：已登记 1–418，下一条 419。

# 2026-12-24｜原生 Canvas 真实视口偏移采集（第二类专属编号 415）

- 专属编号 415：修复原生视口 snapshot 恒定返回 offset=0 的缺口。ReaderView 从与当前 UTF-16 阅读位置共用的首个可见测量行计算外层 viewport Y（top padding + page stack start + line top − scroll offset），Activity 将真实偏移传入 Anchor snapshot，供书签、生命周期持久化、重排版 fallback 与 Canvas→段落模式切换恢复。
- 第二类专属编号：已登记 1–415，下一条 416。具体实现、回归源码与验证边界见 `docs/task-registers/02-READER-415.md`。

# 2026-12-23｜第二类原生阅读器章节位置与生命周期闭环（专属编号 412）

- 专属编号 412：原生分页与段落列表增加 source/book/chapter/stable index/content 身份校验；所有翻页模式保存 UTF-16 source anchor 并按新分页恢复；段落 rows 与 WebView fallback 使用完整章节身份和当前文档 URL 门禁；原生 sourceLayoutMap 不完整时继续走 WebView fallback；过期 WebView 回调仍会完成程序化滚动 generation，避免状态卡死。
- 第二类专属编号：已登记 1–412，下一条 413。此处只记录实现与回归源码同步，不记录验证通过结论；旧 WebView fallback 继续保留。

# 2026-12-23｜第二类原生阅读器段首标点悬挂接线（专属编号 411）

- 专属编号 411：将 Legado 段首标点悬挂开关与实际缩进文本从 Activity 请求快照接入原生正文布局；ZhLayout/StaticLayout 首行扩宽与 Canvas 悬挂列坐标统一。
- 第二类专属编号：已登记 1–411，下一条 412。此处只记录实现与回归源码同步，不记录验证通过结论；旧 WebView fallback 继续保留。

# 第二类专属编号 408｜原生 CSS 接管普通文本与混合章节

- 日期：2026-12-23；基于 main `98ed09a59ba37ce88e25c6db7330824580662d05`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：ReaderCssDocument 将普通章节文本包装为 `.reader-root > .reader-content > .reader-paragraph`；原生布局却把 TEXT block 送入 ZhLayout，不消费 HTML Spanned CSS，因此 Activity 与 BodyProducer 对任何混合/纯文本 CSS 章节直接回退 WebView。
- 修复：普通 TEXT block 在用户 CSS 生效时，按相同 DOM ancestry 包装为 reader-paragraph，并复用 pinned HTML Spanned parser / HTML layout producer；普通文本先 HTML-escape，仅保留 ChapterContentPlan 已识别的图片标签。构造 TEXT 原文到 Spanned UTF-16 的显式 source map：普通字符一对一、图片标签映射到 ImageSpan 占位符、段尾合成换行。若 HTML parser 改写非预期字符、图片映射不完整或 CSS 声明不受支持，整章仍 fail-closed 保留 WebView。
- Activity 移除“只要存在普通文本就拒绝 native CSS”的早期 guard，真正把混合/纯文本章节交给 native CSS 布局管线；不支持的 CSS 仍由 `ReaderCssDocument.nativeCss()` / parser 拒绝。
- 新增 Android instrumentation 回归：混合 TEXT + <usehtml> 的普通段落应用颜色/块级 margin 且 source map 完整；含 inline image 的 TEXT block 保留图片列和原文坐标。
- 上游对照：pinned `TextChapterLayout` 对普通文本走 `setTypeText`，对 `<usehtml>` 走 `setTypeHtml`；Badcat 的 ReaderCssDocument 额外给普通正文建立 `.reader-paragraph` CSS scope。本任务补的是 Badcat CSS profile 与原生 Spanned producer 的接合，不改变 Legado 原始正文分块/图片请求契约。
- 边界：本记录仅关闭“CSS profile 导致普通文本/混合章节必然回退”的一条缺口；不代表所有 CSS 属性/选择器、分页/绘制差异、图片/链接/按钮/朗读/进度/书签等整体等价，也不允许删除旧 WebView。
- 验证状态：生产调用链、回归源码和文档已更新；本轮未运行 Gradle/JUnit/Android instrumentation/API 28/35/第一层 CI，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；第二层八大类验收未启动。

# 2026-12-27｜MathML 简单上下标接入原生度量链（第二类专属编号 696）

- 专属编号 696：将安全 MathML `msup/msub` 接入现有 Android Spanned/StaticLayout/Canvas 上下标路径。只接受两个直接 token 子节点，第二个 token 应用 SuperscriptSpan/SubscriptSpan，`mi` 由 TagHandler 保留斜体；不插入源字符，保持 UTF-16 source map。
- 同步增加 parser Span/source-map、HTML producer baselineShift 与 JVM 生产链 contract 回归源码；复杂嵌套、分数/根式、未知节点/属性及 CSS cascade 仍走按需 WebView。旧阅读器主体与 WebView fallback 保留。
- 第二类专属编号：已登记至 696，下一条 697。

# 2026-12-27｜MathML 分数与根式安全线性表示接入 Canvas（第二类专属编号 697）

- 专属编号697：活动 MathML allowlist 增加 mfrac/msqrt。mfrac 仅接受两个直接 token 或单层 mrow 子元素，输出 numerator⁄denominator；msqrt 仅接受直接 token 或单层 mrow 子元素，输出 √content。生成 glyph 使用专用 MathMlGeneratedSpan，并在 source-layout map 构建时按相邻原始 tag boundary 追加 synthetic mapping，保留源 token UTF-16 精确坐标。
- 生产调用链：HTML5 tracked tree/结构 allowlist → 等长 tag normalization → TagHandler synthetic glyph → Spanned/StaticLayout → measured HTML columns → ReaderView Canvas。回归源码覆盖 parser/source map、producer columns 和 JVM contract。
- 呈现边界：当前为线性 fraction slash/radical prefix，不是二维堆叠分数线/根号上横线；mroot、嵌套结构、矩阵/表格、CSS cascade 继续 fallback。测试未运行；未启动 CI、未构建 APK、未访问服务器；旧阅读器与 WebView fallback 保留。
- 第二类专属编号：已登记至697，下一条698。

# 2026-12-27｜收紧原生 MathML 空 token 门禁（第二类专属编号 699）

- 专属编号699：修复空 MathML token 在 Html/Spanned 转换中消失、却被原生分数/根式/上下标接受的问题。token 必须有文本节点且不得有子元素；mrow、mfrac、msqrt、msup/msub 操作数必须含有效内容；whitespace-only mtext 不能单独充当分数/根式操作数。
- 增加 Android parser instrumentation 与 JVM reader contract 回归源码，覆盖空分子/分母、分组 token、根式、上下标和仅含空白的操作数；非法结构继续按需回退 WebView。
- 不改变合法公式线性输出、原始 UTF-16 source map、Canvas 测量链和旧阅读器兼容边界。第二类专属编号：已登记至699，下一条700。


## 阅读器迁移状态补记（2026-12-28）
- 第二类任务 793：MathML `mfenced` 自定义开闭符号及分隔符已接入新 Canvas 生产链，Android 回归源码已补；Gradle/测试/设备/CI/APK 验证 NOT RUN。旧阅读器主体与 WebView fallback 继续保留，不能据此认定旧阅读器已完成等价迁移。


## 2027-01-01｜第五类 #119 实现记录（非验收结论）

- Legado JS 类型化原始 HTML 正文经 Host 小说 PPRule 提取后，补齐普通 Legado HTML 正文路径的 `ContentRule.title` 处理；标题、标题图片 URL 与 titleMD5 按既有语义更新。
- 单章类型化 raw-response 保存与批量类型化 raw-response 默认保存器启用章节元数据持久化。
- 回归源码已增加，但 Kotlin/JUnit、Gradle、Android 和真实书源→PPRule→Canvas 均未运行；此记录不改变任何验证状态或项目完成状态。
- 本次未触发 CI、未修改 workflow、未访问服务器/外部小说网站、未修改原版 APK/DEX/原始数据。


## 2027-01-01｜第五类 #120 实现记录（非验收结论）

- 批量类型化 JS raw-response 保存时，保留每章净化解析得到的 title/imgUrl 元数据，同时继续以 canonical 目录章节的 bookUrl/index 作为身份来源；不把 detached chapter 的可变身份字段带入持久化。
- 新增批量上下文回归源码，尚未编译或运行。Kotlin/JUnit、Gradle、Android 和真实 JS 批量书源→PPRule→缓存→Canvas 均未运行；本记录不改变验证状态或项目完成状态。
- 未触发 CI、未修改 workflow、未访问服务器/外部小说网站、未修改原版 APK/DEX/原始数据。


## 2027-01-01｜第五类 #121 实现审查记录（非验收结论）

- 静态复核批量 JS raw-response 与单章回退链：共同使用 `analyzeJsRawNovelContent`，批量与单章缓存最终均由 BookHelp 及其 request-version fence 管理；批量上下文关闭释放令牌，未保存章节单章重试重新取得令牌。
- 部分未保存章节执行立即单章回退；全量未保存时当前阅读会话停止批量预取，前台章节导航仍使用单章路径。该分支与现有回归契约一致。
- 未发现生产代码缺陷，未改生产代码/测试代码；本记录仅说明静态审查范围和策略边界，不改变验证状态或项目完成状态。Kotlin/JUnit、Gradle、Android、真实 WebView/JS 书源→PPRule→Canvas 均未运行；未触发 CI、未修改 workflow、未访问服务器、未修改原版 APK/DEX/原始数据。


## 2027-01-01｜第五类 #124 实现记录（非验收结论）

- 扩展安全正文片段检查：剔除纵横重复字符/分隔符水印变体，同时保留普通“下载小说”短语；对两个及以上独立章节标题段落 fail-closed，单个章节标题正常保留。
- 任意语义不连贯但没有显式章节标题的混杂段落仍不能可靠自动识别，需真实 DOM fixture/章节身份信号；不通过词汇猜测删除正文。
- 新增回归源码未编译/运行；Kotlin/JUnit、Gradle、Android/WebView NOT RUN。此记录不改变验证状态或项目完成状态。
- 未触发 CI、未修改 workflow、未访问服务器、未修改原版 APK/DEX/原始数据。


## 2027-01-01｜第五类 #125 实现记录（非验收结论）

- 纵横水印可跨单个正文块内的内联 HTML 文本节点识别与清理，匹配不跨段落/标题/列表边界；新增回归源码覆盖内联拆分及跨段落保护。
- Biquge 任意语义混杂仍无可靠判断基准，未宣称解决。
- Kotlin/JUnit、Gradle、Android/WebView 未运行；此记录不改变验证状态。未触发 CI、未修改 workflow、未访问服务器、未修改原版 APK/DEX/原始数据。


## 2027-01-01｜第五类 #126 实现记录（非验收结论）

- 修复跨节点纵横水印识别中完整水印与 legacy 后缀命中重叠导致的重复删除/偏移风险：命中区间先合并，再倒序映射回 TextNode。
- 文本 run 在 br 和块级元素边界处切分，仍支持 span/em/b/i 内联节点拆分；补充根容器段落外 inline 文本与边界回归源码。
- Biquge 任意语义混杂仍未取得可靠判定基准，未宣称解决。
- Kotlin/JUnit、Gradle、Android/WebView 未运行；不触发 CI、未修改 workflow、未访问服务器、未修改原版 APK/DEX/原始数据。本记录不改变验证状态。


## 2027-01-01｜第五类 #127 实现记录（非验收结论）

- 扩展水印匹配文本 run 的 HTML 块级边界，覆盖 section/article/blockquote、h1-h6、列表、表格单元格、figure/header/footer/nav/main、pre/form/details/dialog/hr 等，防止跨独立结构拼接误删。
- 新增 section/blockquote/table cell 边界回归源码。Kotlin/JUnit、Gradle、Android/WebView 未运行；本记录不改变验证状态。
- 不触发 CI、不修改 workflow、不访问服务器、不修改原版 APK/DEX/原始数据。


# 第五类专属编号130｜嵌套正文容器去重交互审查（2027-01-01）

- 静态追踪安全正文提取与段落去重：嵌套 section/div 在父级遍历时切断父级 run，再由各自父节点处理直接子 p；没有跨容器合并或同一 p 重复处理的生产缺陷。
- 新增回归源码覆盖两个独立 section 各自去重、aside 边界隔离及重复块后续正文保留；不改生产算法。
- Kotlin/JUnit、Gradle、Android/WebView 未运行；不改变运行时验收状态。


# 第五类专属编号131｜正文 XPath 多节点命中语义审查（2027-01-01）

- 静态追踪 WAP DOM 正文选择链：contentRule XPath 由 XPathRuleEvaluator 返回节点集合，BadcatPpRuleEvaluator 当前只消费首个节点；既有回归覆盖重复选择器时不拼接后续节点。
- 原版 DEX 证据目前只确认 novel transContent 走独立 XPath evaluator，尚未证明多节点结果消费策略。保留现状，不将未证实的 first-match 解释为原版兼容，也不贸然合并/拒绝多节点。
- quick-start 审查基线同步到 #130 SHA。仅静态审查和文档登记；Kotlin/JUnit、Gradle、Android/WebView 未运行；不改变运行时验收状态。


## 2027-01-02｜第五类 #158 归档恢复写入原子性（实现记录，非验收结论）

- 复核 `LocalBook.restoreArchiveBookFile → saveBookFile`，发现恢复写入原有私有/文件系统目标时直接使用 `FileOutputStream`，对 SAF content tree 则直接打开现有 DocumentFile 输出流；若复制中断，可能截断书架正在引用的唯一完整文件。
- 本地文件系统目标改用 `AtomicFile` 完整发布；SAF 目标先写入同目录唯一临时文档，再将旧目标重命名为备份、将临时文档发布为正式文件，发布失败时尝试恢复旧目标。若 Provider 不支持安全重命名，失败关闭，不直接覆盖旧文件。
- 新增 Android instrumentation 回归：模拟源流中途 IOException，断言旧文件内容完整保留；再验证完整恢复成功替换。此测试尚未运行；SAF Provider 重命名行为仍需真实设备/Provider 验收。
- 本轮不改变 archive 唯一匹配、bookUrl、URI 映射、阅读进度/书签身份或恢复来源优先级。


## 2027-01-02｜第五类 #149：修复 PPRule formatter Kotlin 调用语法

- 第一层 #664 与 WebView E2E #13 均在 `HtmlFormatter.kt:68` 因 `ensureLeadingParagraphIndent` 被放在 `formatKeepMedia(...)` 右括号外而 Kotlin 语法失败；两条任务均未进入测试执行。
- 已将命名参数移入 `formatKeepMedia(...)` 参数列表，保留 PPRule 专用首段缩进逻辑；现有 `HtmlFormatterTest` 覆盖首段缩进、注释边界、块分隔和锚点偏移。
- 新 SHA 的第一层及 WebView E2E 结果必须以 Actions 实际报告为准；源码修复不代表测试通过。未访问停用服务器/外站，未修改原版 APK/DEX/原始数据或 workflow。


## 2027-01-02｜CI 最新 SHA 优先执行策略

- 第一层 `legado-stage1-tests.yml` 与第五类 WebView E2E `05-pprule-webview-e2e.yml` 均使用各自独立的 concurrency group，并将 `cancel-in-progress` 设为 `true`。
- 同一 workflow/ref 的较新 push run 启动时，GitHub Actions 自动取消仍在运行的旧 SHA run；两条 workflow 互不取消，避免第一层与 WebView E2E 相互抢占或误取消。
- 该设置只对新 run 启动后生效，不能追溯取消修改前已启动的 run；不启动第二层八类手动验收。
