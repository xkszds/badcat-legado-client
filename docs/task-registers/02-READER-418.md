## 2026-12-28 follow-up｜第二类专属任务 760：显式默认断行声明迁入 Canvas

- native CSS gate 与 HTML Spanned parser 接受 `word-break:normal`、`overflow-wrap:normal`，将其视为无额外绘制 span 的有效默认语义；真实断行仍由 StaticLayout 测量后投影到 Canvas columns。
- `break-all`、`keep-all`、`anywhere`、`break-word` 等非默认模式继续 fail-closed；不承诺浏览器与 Android 所有 Unicode 断行算法等价。
- 回归源码覆盖 gate、HTML parser/source map 和 measured HTML producer；未运行构建、测试或 CI。

## 2026-12-28 follow-up｜第二类专属任务 759：CSS white-space: normal 迁入 Canvas

- native CSS gate 仅接受 `white-space:normal`；HTML CSS parser 将其识别为有效 no-op style，而真实空白归一化由 source-map-aware text mapper 完成：ASCII space/tab/CR/LF/form-feed 折叠，NBSP 保留。
- 保留空白/禁止换行模式继续 fail-closed；HTML `<pre>` 元素明确留在 WebView fallback，避免把制表符/连续空格按普通正文折叠。
- 回归源码覆盖 native gate、stylesheet parse、实体 tab、NBSP、UTF-16 source map 和 measured layout complete；未运行构建、测试或 CI。

## 2026-12-28 follow-up｜第二类专属任务 758：CSS hanging text-indent 迁入 Canvas

- 原生 CSS gate、HTML CSS parser 与 measured layout 已增加有界 px/pt/em/% hanging 语法；首行使用零 leading margin，续行使用 indent margin；em/百分比仍在原有实际字体/容器测量阶段解析。
- `each-line`、未知/重复标记继续 fail-closed；本项不涉及 AdMark/净化桥接，不删除 WebView fallback。
- 回归源码覆盖 profile gate、Spanned marker、级联重置、StaticLayout 几何和 UTF-16/source map。未运行构建、测试或 CI。

## 2026-12-27 follow-up｜第二类专属任务 668：@font-face oblique residual shear

- 任务667最近角度匹配后的残余倾斜曾被直接清零；当请求角度与选中 face descriptor 不同时，会把请求20deg错误渲染为10deg等最近 face 角度。任务668现在按目标与face的 shear 系数差补充 TextPaint.textSkewX，精确匹配仍为零。
- JVM 与 Android Spanned/TextPaint 回归覆盖精确角度、正向残余和负向残余。仅静态审查，未运行验证；旧阅读器主体及 WebView fallback 保留。

# 第二类专属编号 418｜旧 WebView 阅读器职责迁移与退役门槛复审

- 日期：2026-12-24；审查基线 main `154282f0d857c16f17cd0825185c69e7adf6006a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 用户目标：先将旧阅读器承担的全部实际用途迁移到新原生阅读器，再删除旧阅读器；不得先删后补，也不得把 Canvas 已有部分功能误判为整体替代。
- 本记录是源码/调用链复审，不代表迁移完成或验证通过。下一条第二类专属编号为 419。

## 2026-12-26 follow-up｜第二类专属任务 565：禁用图片点击模式的 TalkBack 语义

- 复核 Canvas 无障碍节点发现，图片节点创建只检查 Activity 的通用 onImageClick callback，provider 则对所有虚拟节点固定设置 isClickable=true 并添加 ACTION_CLICK。用户将 clickImgWay 设为模式 3（关闭）或模式 4/default 且图片无 click script 时，策略会返回 IGNORE，但 TalkBack 仍被告知该图片可点击。
- 565 保留图片 alt/通用标签节点供 TalkBack 聚焦朗读，将可读性与可点击性拆开；按 pinned ContentTextView clickImgWay 语义和对应 preview/script callback 计算 isClickable，只有可执行动作时才添加 ACTION_CLICK；provider 对伪造/过期点击再次做门禁。
- 按钮、链接、评论点击行为不变；不改变物理触摸、图片预览/脚本、资源加载或第四类净化职责。WebView fallback 和旧阅读器主体继续保留。
- 扩展 ReaderView contract；仅静态源码与固定上游审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。下一条第二类专属编号 566。


## 2026-12-25 follow-up｜第二类专属任务 563：本书内向上搜索跨章节结果顺序

- 任务 560 的固定上游对照复审发现：Legado 的 `SearchContentViewModel.searchChapter` 将 UP scope 传入每一个章节，并由 `selectContentSearchResults` 对每章命中列表逆序；Badcat Activity 只对当前章节传 UP，其他前序章节传 ALL，造成章节列表逆序但每章内部命中仍正序。
- 563 将结果逆序策略独立为 `reverseResults`，UP 全范围统一传入；只有当前章节继续应用 anchorPosition 过滤。原始 matchOrdinal 保留，保证 WebView fallback 的 findNext 结果定位不被顺序修复破坏。
- 新增纯 JVM 命中顺序回归，并扩展 Activity contract 锁定全范围 UP 传递。
- 仅静态源码/固定上游契约审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 `[skip ci]`。旧阅读器主体、WebView fallback 与历史数据迁移继续保留。

## 2026-12-26 follow-up｜第二类专属任务 667：@font-face oblique face matching

- 原生字体解析原先把 CSS oblique descriptor 全部拒绝；任务667已扩展字体面身份、角度选择和 Spanned 测量桥，支持默认14deg及单一有界deg角度，并在选中 oblique face 时避免二次 synthetic skew。
- 该闭合只覆盖 @font-face oblique 的受限 descriptor 子集，不代表字体轴/可变字体、unicode-range、font-stretch、font-feature-settings、font-variation-settings 或度量覆盖 descriptor 已支持；这些仍按既有白名单 fail-closed。
- 已补 JVM descriptor/matcher 回归与 Android stylesheet→Spanned→TextPaint 回归源码；未运行 Gradle/JUnit/Instrumentation/API28/35/CI/APK。旧阅读器主体与 WebView fallback 保留。

## 一、当前真实架构（复审结论）

当前 `SourceChapterActivity` 不是“旧阅读器已被新阅读器替换”，而是两种正文呈现路径并存：

1. **Canvas 原生分页阅读器**：`LegadoPageReaderView`，在原生布局请求通过全部门禁后成为主要可见阅读器。
2. **旧 WebView 正文 renderer / fallback**：`body`，由 `ReaderCssDocument.build()` 生成 HTML；任务 439/545 已将它改为按需创建，仅在 Canvas 布局门禁失败或旧像素进度/书签需要 DOM 锚点迁移时加载。普通 Canvas 章节不再创建/加载 WebView；fallback 仍承担不支持内容显示、DOM 锚点、DOM 朗读高亮及净化适配回调。
历史实验段落列表 renderer 已于任务 438 从 `SourceChapterActivity` 删除 `ReaderParagraphAdapter + RecyclerView` 与独立 rows/position 状态；历史段落模式偏好继续映射为 Canvas 连续滚动，不再存在第二套正文 renderer。

`readerScroll` 只是指向 `body` 的别名，不是第四个 WebView。

## 二、旧 WebView 当前仍承担的用途

| 旧实现职责 | 当前调用链/证据 | 新原生接管状态 |
|---|---|---|
| HTML 正文文档生成与渲染 | Canvas 主路径先执行 native layout；`ensureLegacyReaderDocumentLoaded → ReaderCssDocument.build → body.loadDataWithBaseURL` 仅在 fallback/旧位置迁移时触发 | 普通 Canvas 路径已不创建 WebView；不支持 CSS/HTML/特殊资源与 DOM-only 净化仍需 fallback |
| 不支持场景的正文显示 | `scheduleNativePageLayout` 中 CSS、正文/高亮、BookContent、布局、source map、highlight map、动画模式和异常等多个 fail-closed 分支恢复 `body` | 未完全接管；WebView fallback 仍是实际可用路径 |
| CSS / HTML 兼容 | `ReaderCssDocument.nativeCss()` 对用户 CSS 使用属性白名单、选择器范围与值约束；不支持规则返回 null；源 CSS/HTML 也可能在 native resolver/producer 阶段拒绝 | 部分支持；不能把“普通文本与混合章节可原生排版”解释为完整 CSS/HTML 等价 |
| 阅读位置和进度 | Canvas 使用 source UTF-16/sourceLayoutMap/page index/viewport offset；WebView fallback 使用 DOM paragraph ID/offset；Book Room 保存 durChapterIndex/Pos/Title/Time，action12 经 AppWebDav 比较并同步 BookProgress | Canvas 原文位置、Room 进度保存与 WebDAV 同步已接通；旧 scrollY/DOM anchor 兼容及 fallback 仍保留 |
| 书签 | Canvas 保存 source UTF-16/page/viewport anchor；旧 scrollY 书签首次 WebView 恢复后回写原 bookmark key 的 paragraph ID/offset，后续可由 Canvas 映射恢复 | 旧书签仍需首次 DOM 采集；WebView fallback 与历史数据兼容分支保留 |
| 朗读及跟随高亮 | 共享 `ReadAloudReaderHost`；Canvas 有 `setReadAloudPosition`，WebView 仍由 `body.evaluateJavascript` 更新/清理 DOM 高亮 | 朗读进度已接通 Canvas；DOM 高亮/清理仍保留 fallback 分支 |
| 图片与本地资源 | Canvas 有 PDF bitmap、EPUB/MOBI ImageProvider、图片预览和点击脚本；WebView fallback 保留浏览器文档资源显示 | 主流原生资源路径已有；所有 HTML/SVG/特殊资源、加载失败与生命周期等价尚未证明 |
| 链接、按钮、评论/书评、文本选择 | Canvas 已接 `onLinkClick/onButtonClick/onReviewClick/onTextSelection`，图片 click 经 Rhino 执行 | 主要交互已迁移；尚缺完整 fixture/E2E 与可访问性等价证据 |
| 阅读手势/控制 | Canvas 支持封面、滑动、仿真卷页、连续滚动、无动画；Activity 进度条/音量键按当前 renderer 分流 | 已接通五种模式；未支持模式仍回退 WebView |
| 段落阅读模式 | 历史段落模式偏好映射到 Canvas `scrollPageAnim` 连续滚动；ReaderParagraphAdapter/RecyclerView 已于任务 438 删除 | 已统一到 Canvas；历史偏好兼容保留，不再有独立 renderer |
| 页面净化回调 | WebView `onPageFinished → webViewPurificationAdapter.onPageFinished` | 属于 WebView 与 AdBlock/AdMark 的跨类依赖；不能随阅读器删除而静默丢失，须先明确迁移到数据/原生节点管线或证明阅读器不再需要 |

## 三、原生阅读器当前回退门禁（必须逐项关闭或保留明确兼容边界）

`scheduleNativePageLayout()` 当前在以下情况下不发布 Canvas，恢复 WebView：
- `ReaderCssDocument.nativeCss()` 返回 null（含超出原生 CSS 属性/选择器/值白名单的用户配置）；
- 正文/章节 URL 为空、当前章节高亮不兼容，或 `currentChapterBookContent` 缺失；
- viewport 尺寸无效，布局输入解析失败，布局结果不可发布；
- page offset table 缺失、章节长度不匹配、sourceLayoutMap 缺失或原文长度不匹配；
- 高亮 source range 无法映射，或 Canvas 高亮 renderer 不支持映射结果；
- 当前 PageAnim 不属于 Canvas 已支持的 cover/slide/simulation/scroll/noAnim；
- 原生布局抛出异常。

这些门禁是当前真实的旧阅读器使用入口。迁移时必须记录每一类实际命中原因、对应原生能力和回归证据；不能简单删除 guard 或让不支持章节显示空白。

## 四、迁移顺序与旧实现删除门槛

1. **建立 renderer-neutral 正文输入与状态源**：正文、标题、原始 HTML/分块、源 CSS、用户 CSS、图片/字体资源、章节身份、source UTF-16 map、高亮与阅读状态只保留一份权威数据；Canvas 不得通过隐藏 WebView DOM 获取状态。
2. **关闭 WebView-only 功能依赖**：逐项迁移 DOM 位置采集/恢复、书签兼容、朗读高亮、章节进度、seek/volume controls、图片/链接/按钮交互、特殊 HTML/CSS 与资源错误处理。每项必须有实际 Activity → Canvas 调用链和回归。
3. **补齐原生内容兼容**：对 CSS selector/property/value、源 HTML、特殊标签、SVG/PDF/EPUB/MOBI 资源、高亮类型及特殊书源建立支持矩阵；支持的进入 Canvas，不支持的继续安全 fallback，直到矩阵闭合。
4. **段落列表 renderer 已退役**：任务 438 已将连续滚动、段落定位与阅读状态统一到 Canvas；历史偏好只保留为 Canvas scrollPageAnim 兼容映射，不再维护独立 RecyclerView renderer。
5. **解耦 WebView 净化集成**：先检查 `BadcatWebViewPurificationAdapter` 与 AdBlock/AdMark 的职责归属，迁移或证明其对正文 renderer 不再必要；不可因删除第二类 WebView 而破坏第四类功能。
6. **按需创建 fallback 已完成**：任务 439 将 WebView 从每章无条件构建/加载改为 Canvas 失败时创建；任务 545 补齐 pixel-only 历史进度/书签的按需 DOM 锚点迁移。仍须保留 fallback，直到完整兼容矩阵与退役验收通过。
7. **退役验收**：用真实书源/章节 fixture 覆盖 CSS、HTML、图片、字体、链接、按钮、书评、高亮、朗读、书签、进度、跨模式切换、旋转/分屏、进程重建、API 28/35；确认 Canvas 路径无未解释回退、无状态丢失、无空白页。再做旧 renderer 删除审查与回归。
8. **最后才删除**：删除 WebView View、HTML document builder/DOM scripts、旧 scroll/restore 分支及仅供旧 renderer 使用的依赖；先迁移/兼容历史阅读进度与书签数据，不得丢失用户数据。未经上述验收，不得删除旧实现。

## 五、当前复审判断

- 新 Canvas 已接管多种翻页、部分 CSS/HTML、图片/字体、高亮、进度/书签、朗读、链接/按钮/书评和文本选择路径。
- WebView 已不再每章无条件创建/加载；普通 Canvas 章节不创建它，布局/CSS/高亮/动画失败和旧像素位置迁移时才按需创建。DOM 仍承担 fallback 状态采集/恢复、朗读高亮及净化适配；它目前不能删除。
- 段落 RecyclerView 已退役；当前仍需单独处置的是 AdBlock/AdMark WebView 净化及 DOM-only 兼容依赖。
- 本次仅完成代码调用链复审与迁移门槛登记；没有修改生产代码，没有运行 Gradle/JUnit/Instrumentation/API 28/35/CI，没有构建 APK，也没有访问服务器或触碰原始 APK/数据。


## 2026-12-25 follow-up｜第二类专属任务 562：onPause 进度同步只执行一次

- 561 的真实调用链复核发现：WebView fallback 的 onPause 同时把同步动作绑定到异步 DOM paragraph viewport callback，并在 callback 尚未返回时立即再执行一次。第二次请求会进入 pendingReaderProgressSync，造成重复远端比较/上传，且首次同步可能读取旧 paragraph anchor。
- 562 以线程安全 one-shot completion 统一 DOM callback 与 500ms fallback；persistReaderViewport 的早退、stale document/chapter/url、无可见段落和同步 evaluateJavascript 异常均完成 callback。WebView pause 优先使用新锚点；native 与 debug/release 原有分支只执行一次。
- 新增 JVM completion 回归与 Activity contract。固定上游 ReadView/ReadBook 的“先保存位置再同步”语义不变，不修改 Legado 上游。
- 仅静态源码审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。旧阅读器主体、WebView fallback、DOM 进度/书签兼容保留。

## 2026-12-24 follow-up｜后续专属任务 438–449

- 438：旧 RecyclerView 段落 renderer 已从正常路径退役；Canvas 连续滚动接管。历史段落偏好保留为兼容设置，不再启动旧列表。
- 439：WebView 改为仅在 native layout fallback/旧 DOM 书签恢复时懒创建；普通 Canvas 章节不创建 WebView。
- 440–446：补强 WebView 注入回调 generation/URL fence、销毁后的回调隔离与 Activity 生命周期契约。
- 442：HighlightSpacing metric-style（含 letterSpacing）逐行 ascent/descent 与 ZhLayout/StaticLayout line metrics 对齐。
- 447：标题图和正文图按 showTitle/showTitleImage/enableImage 过滤后再进入 ImageProvider 尺寸解析，隐藏图片不触发 cache/download。
- 448：启用 Badcat DOM 注入脚本的 HTTP(S) 章节强制走 WebView fallback，避免 Canvas 静默跳过自定义净化脚本。
- 449：Canvas 相对链接解析并匹配目录章节后在 app 内跳章；当时同文档 fragment 锚点尚未实现，后由 453 闭环。
- 450：修正 Canvas 稳定段落锚点 KDoc；451：删除已退役 paragraph renderer 的过时朗读注释；452：净化 adapter 使用 documentVersion 对应的真实章节 URL，不再误用 reader.invalid synthetic base；453：HTML parser 记录 id/a[name] 原始 UTF-16 offset，经 sourceLayoutMap/标题偏移映射到 Canvas layout position，实现同文档 fragment 定位（未知锚点明确提示）。
- 仍未达到旧 WebView 退役条件：AdMark JSBridge/report/确认 UI/页面 DOM handler 尚未迁移；全部 CSS/特殊资源及真实 EPUB/MOBI/PDF/SVG fixture E2E 尚未完成；Gradle/JUnit/Instrumentation/API28/35/CI 未运行。不得删除 WebView fallback。

## 2026-12-24 follow-up｜第二类专属任务 455

- 原生 CSS parser 现对可确定的 `@media all`、`screen`、`only screen` 及其逗号组合进行有界展开；`print` 子树忽略；未知 viewport feature query 保持 fail-closed。
- 该项减少一类不必要的 WebView fallback，但不代表 CSS/HTML 完整等价；DOM injection、AdMark bridge/report/confirm、特殊资源 fixture 与 API28/35 验收仍是退役阻断项。WebView 保留。
- 任务 455 仅静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。


## 2026-12-24 follow-up｜第二类专属任务 456

- HTML 样式资源入口此前与 455 的 parser media 支持不一致：link/style/import media 仅识别单独的 all/screen/print，合法 only-screen 与 screen/print 逗号列表导致不必要 fallback。
- 456 统一采用 screen media-list 分类器：逗号列表按 OR 判定，确定 active 分支进入原生资源链，纯 print-only 忽略，未知 viewport feature query 继续 fail-closed；覆盖 link、style、@import 与缓存 key。
- 这只闭合媒体类型/列表解析的一致性，不等于 CSS/HTML 等价；DOM injection、AdMark bridge/report/confirm、特殊资源 fixture 与 API28/35 验收仍未闭合。WebView fallback 保留。
- 回归源码已添加，静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。


## 2026-12-24 follow-up｜第二类专属任务 457

- 456 的共享 media classifier 对否定型 media type 仍会不必要 fallback：`not print` 在 screen 应用，`not screen` / `not all` 在 screen 忽略。
- 457 补齐三种确定型否定媒体类型，并按 media query list 的 OR 语义归并；复杂 feature query / `not (color)` 继续 fail-closed。
- link/style/@import 继续共用同一分类器；不改 Legado 测量契约，不表示 CSS/HTML 等价。DOM/AdMark 与特殊资源验收仍未闭合，WebView fallback 保留。
- 回归源码已添加，静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。


## 2026-12-24 follow-up｜第二类专属任务 458

- 旧 renderer CSS 迁移复核发现 457 只统一了 link/style/import 的媒体条件，CSS parser 的 `@media` 展开仍硬编码正向 media types；`@media not print` 会使本可原生呈现的章节继续 fallback。
- 458 让 `expandSupportedMediaRules()` 直接复用同一 screen media-list 分类器；ACTIVE 展开、INACTIVE 忽略、UNSUPPORTED fail-closed，嵌套查询也使用同一语义。覆盖否定型、逗号 OR、嵌套规则和 source map。
- 该项是旧 WebView CSS 呈现职责的一项实际迁移，不表示 CSS/HTML 全量等价；DOM injection/AdMark、特殊资源和真实 EPUB/MOBI/PDF/SVG E2E 仍未闭合。WebView fallback 保留。
- 回归源码已添加并静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。


## 2026-12-24 follow-up｜第二类专属任务 459

- 458 统一 @media parser 与 stylesheet media-type 分类器后，复审发现分类器仍把 speech/projection 等简单但非屏幕媒体类型当成 UNSUPPORTED，造成合法非屏幕规则触发 WebView fallback。
- 459 扩展共享分类器：简单 media type 在 screen 环境只有 all/screen 正向命中；其余类型不命中，not 前缀按确定结果取反。link/style/@import/@media 继续共用；复杂 viewport feature query 仍 fail-closed。
- 新增 JVM resolver 与 Android parser instrumentation 回归源码；CSS/HTML 全量等价、DOM injection/AdMark、特殊资源 E2E 仍未闭合。WebView fallback 保留。
- 静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。


## 2026-12-24 follow-up｜第二类专属任务 460

- 459 后复审发现 CSS media query 注释未在分类前移除，导致合法注释包围的 screen/not print 查询错误触发 WebView fallback。
- 460 在共享 classifier 前增加 CSS 注释剥离，保护引号和转义；未闭合注释/引号继续 fail-closed。link/style/@import/@media 共用实现。
- 新增 JVM 与 parser instrumentation 回归源码；不代表 CSS/HTML 全量等价，AdMark/DOM 迁移和特殊资源验收仍未闭合，WebView fallback 保留。
- 静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。

## 2026-12-24 follow-up｜第二类专属任务 461

- 复审 432/433 后确认一个数据写回缺口：旧书签缺少 viewport anchor 时，恢复 scrollY 后调用 `saveCurrentScrollPosition()` 只更新章节级 position key，没有更新当前书签自己的 key；因此历史书签无法通过首次恢复完成锚点迁移。
- 461 将 bookmark key 传入兼容恢复链；旧 scrollY 恢复后通过同一 DOM viewport snapshot 采集器将 paragraph ID/offset 写回原书签，覆盖 WebView 已就绪和 onPageFinished 延迟恢复两条路径。
- 延迟回写绑定 bookmark key、chapter URL、documentVersion；新章节或新文档不会接收旧书签回调。Canvas 后续按 UTF-16/sourceLayoutMap 使用该锚点；首次迁移仍保留 WebView DOM 采集。
- 该修复只补齐旧书签渐进迁移，不代表 WebView DOM 依赖完全退役；CSS/HTML、AdMark/净化跨类依赖、特殊资源与真实书源/API28/35验收仍未闭合。WebView fallback 保留。
- 回归源码已扩展并静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。


## 2026-12-24 follow-up｜第二类专属任务 462

- 461 的 pending bookmark fence 在同章节重新生成 HTML document 时存在生命周期缺口：`renderReaderDocument()` 会递增 `readerDocumentVersion`，但 pending bookmark 仍持有旧版本；新 `onPageFinished` 因版本不匹配而丢弃有效旧 scrollY 位置并清空 bookmark key。
- 462 在新 synthetic URL/version 创建后，仅当 pending scrollY、原 bookmark key 与 pending chapter URL 均有效且仍等于当前章节时，更新 pendingBookmarkDocumentVersion；同章节主题/字体/onResume 重排版可继续恢复，跨章节不续接。
- 新增 Activity 源码契约锁定条件和更新顺序。该项仅补齐旧书签渐进迁移生命周期；首次 DOM 锚点采集仍需 WebView，fallback 保留。
- 未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。


## 2026-12-24 follow-up｜第二类专属任务 463

- 复审 461/462 后发现已有 paragraph ID 的历史书签在 WebView 未就绪时走 onPageFinished 异步 paragraph restore；旧代码只更新章节级位置，没有回写原 bookmark key。立即恢复分支已回写，形成时序不一致。
- 463 对所有带 bookmark key 的恢复保留 pending key/chapter URL/documentVersion；异步 paragraph restore 成功，或找不到 ID 且实际执行 fallback scrollY 后，调用共享 viewport snapshot 写回原书签 key。ID 失败且没有 fallback target 时不把任意当前位置写成书签。
- 同章节重排版仅在 bookmark key + chapter URL 仍匹配时续接 documentVersion；跨章节/旧文档仍 fail-closed。WebView 首次 DOM 采集与 fallback 仍保留。
- 源码契约已扩展；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。



## 2026-12-24 follow-up｜第二类专属任务 464

- 复审 463 的异步 paragraph-ID 恢复分支发现：ID 在当前章节 HTML 中失效时，onPageFinished 使用的是章节级 `pendingScrollY`，而不是 `jumpToChapterBookmark()` 传入的该书签 scrollY；这可能把错误视口写回原书签。
- 464 增加独立 `pendingBookmarkFallbackY`，与 bookmark key、chapter URL、documentVersion 同步存续；延迟恢复先尝试段落 ID，只有 ID 不存在时才用该书签专属 Y，并在实际 fallback 后更新原书签锚点。同章节 rerender 保留该 pending fallback。
- 该修复只补齐旧书签段落锚点失效时的兼容回退，不代表 DOM 依赖退役；WebView fallback 保留。AdMark/DOM bridge、特殊资源和真实书源/API28/35验收仍未闭合；本轮未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。


## 2026-12-24 follow-up｜第二类专属任务 504–506

- 504：Canvas 外部 HTTP(S) 正文链接改为复用 `SourceOpenUrlConfirmActivity(uri)`，用户确认后才调用系统 ACTION_VIEW；同文档 fragment 与目录章节跳转优先在阅读器内部处理。
- 505：发现 TalkBack 图片虚拟节点 ACTION_CLICK 绕过 `clickImgWay`，已让触摸与无障碍点击共用 `LegadoPageImageClickPolicy`，覆盖预览/兼容/禁用/双击/默认模式。
- 506：进一步让虚拟节点分派器返回实际动作结果；被策略忽略的图片动作不再发送 TYPE_VIEW_CLICKED 或返回成功。
- 这三项补齐外部链接确认与图片无障碍交互行为的一部分迁移差异，不构成 CSS/HTML、DOM 注入、AdMark/净化、特殊资源或旧 WebView 全量等价证明；旧 WebView fallback 继续保留。


## 2026-12-24 follow-up｜第二类专属任务 508

- 图片预览/脚本分派的 nullable callback 缺失时，Canvas 无障碍 ACTION_CLICK 不再返回成功或发送 TYPE_VIEW_CLICKED；双击首击仅在物理触摸路径消费，TalkBack 不把尚未触发脚本的首击报告为完成动作。
- 该修复细化 Task506 的“真实回调执行后才报告成功”语义；不改变 clickImgWay 计时/模式，也不关闭 WebView fallback。新增 dispatch JVM 回归和 reader contract，NOT RUN。


## 2026-12-24 follow-up｜第二类专属任务 509

- TalkBack 的一次 ACTION_CLICK 是语义激活，不能套用物理双击计时；图片点击策略现按 clickImgWay 选择对应语义动作，mode 4 有脚本时单次 ACTION_CLICK 即执行，且不改变物理触摸双击状态。
- 物理触摸仍沿用 pinned ContentTextView 的 300ms 防抖与首击消费；无障碍回调仍只有实际执行才发送 TYPE_VIEW_CLICKED。回归源码已补，NOT RUN；WebView fallback 保留。


## 2026-12-24 follow-up｜第二类专属任务 510

- 复审图片无障碍替代文本链时发现，HTML `usehtml` 已通过 Spanned parser 将 alt 传入 ImageColumn，但普通正文 TEXT 图片由 chapter content planner 生成 ImageReference 后，inline 与 standalone 两条路径均丢失 alt，TalkBack 最终只能播报通用“图片”。
- 510 让 ImageReference 从原始 img tag 复用 HTML parser 的 entity-aware alt collector；ChapterBodyLayoutProducer 两条图片路径都将 alt 传入 measured ImageColumn，AccessibilityNodeProvider 沿用既有 label 生成逻辑。
- planner JVM、Android producer instrumentation 与 reader contract 已补，NOT RUN；仅静态源码复核。此项只关闭普通正文图片 alt 传播缺口，WebView fallback 保留；CSS/HTML 全量等价、DOM injection、AdMark/净化及特殊资源验收仍未闭合。


## 2026-12-24 follow-up｜第二类专属任务 511

- Task510 将普通正文图片 alt 接入 Canvas/TalkBack 虚拟节点后，继续追踪用户点击图片打开全屏 PhotoView 的 Activity 回调，发现预览 View 仍使用固定通用 contentDescription，图片本身的替代文本在弹窗中丢失。
- 511 为 ReaderImagePreview 增加可选 imageDescription；章节图片的兼容预览与直接预览回调均传入 column.altText，PhotoView 优先播报实际 alt，无 alt 时保持既有默认描述。评论图片调用不变。
- 新增 ReaderImagePreview contract 源码，NOT RUN；仅静态调用链复核。WebView fallback 保留。


## 2026-12-24 follow-up｜第二类专属任务 512

- 复审 Canvas 主 View 的正文可访问描述时发现，Task510/511 已恢复图片 alt 到虚拟节点与全屏预览，但 `updateAccessibilityDescription()` 仍只拼接 `line.text`；inline 图片会播报内部 placeholder，standalone image 只播报通用“图片”。
- 512 新增实际接入的 `LegadoPageAccessibilityLineText`，按 ImageColumn.chapterStart 的 UTF-16 位置替换 inline/HTML 图片占位符，独立图片行输出 alt；无 alt 继续回退“图片”。
- 新增 JVM helper 回归并扩展 reader contract，NOT RUN；仅静态源码复核。该项补齐主 View 文本描述，不代表真实 TalkBack/OEM 或 WebView 全量无障碍等价；WebView fallback 保留。


## 2026-12-24 follow-up｜第二类专属任务 513

- 整体静态审查发现 Task511 的 `ReaderImagePreviewContractTest` 在普通 Kotlin 字符串中直接写字面 `$it`，被解析成模板变量，测试源将无法编译；且原断言未确保两个章节预览回调都传递 alt。
- 513 将美元符号转义为字面量，并增加精确计数断言锁定 onImageClick/onImagePreview 两条路径；评论图片调用不传 alt 的兼容行为保持。
- 仅静态测试源码复核，未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；WebView fallback 保留。


## 2026-12-24 follow-up｜第二类专属任务 514

- 固定上游 `ChapterProvider.kt` 定义 `srcReplaceChar='袮'`、`srcReplacementChar='祢'`、`reviewChar='꧁'`；`TextChapterLayout.kt` 在普通正文测量前会先执行 `content.replace(srcReplaceChar, srcReplacementChar)`。Task512 朗读投影遗漏规范化后的 `祢`，因此实际普通 TEXT 图片仍可能泄漏内部占位符。
- 同时发现升序逐个扩展 alt 字符串会改变后续图片在当前 String 中的 index，违反 chapter UTF-16 原始坐标。514 保持图片列表 chapter 顺序，但对字符串替换按逆序 offset 执行；并覆盖 HTML U+FFFC 与评论占位符。
- 更新 JVM helper tests 和 ReaderView contract，NOT RUN；仅静态生产链/上游源码复核。此修复不代表 TalkBack/OEM 或旧 WebView 全量等价，WebView fallback 保留。


## 2026-12-24 follow-up｜第二类专属任务 515

- 复审 HTML `usehtml` 图片 alt side-channel 时发现，parser 以 decoded img[src] 作为单值 Map key，重复 URL 只保留首个 alt；HTML producer 又按 source 读取，因此同一图片资源在文档中用于不同语义时，所有 ImageColumn 都会错误复用第一张的描述。
- 515 将 alt metadata 改为 source 对应的 occurrence list，并为缺失 alt 保留 null slot；HTML producer 按同 source ImageSpan 的实际遍历次序消费 occurrence，inline/standalone ImageColumn 共用该分配。
- 新增 parser 与 HTML producer 回归源码及 reader contract，NOT RUN；仅静态生产调用链/固定上游 ImageSpan 逐个列生成语义复核。WebView fallback 保留。


## 2026-12-24 follow-up｜第二类专属任务 516

- 外部 CSS resolver 原先通过全局正则扫描 HTML，可能把注释和 script/raw-text 中的标签形文本当成真实 base/link/style；会错误改变资源基准、发起伪 CSS 请求或污染样式顺序。
- 516 统一用有界 HTML resource scanner 提取 base/link/style，跳过注释与 script/style/textarea/title 等 raw-text 内容；提取 href、inline style 与 ordered stylesheet 共用同一资源序列。畸形边界 fail-closed。
- 新增 JVM 回归源码；仅静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。只减少伪资源误判，不代表 CSS/HTML 等价；WebView fallback 保留。


## 2026-12-24 follow-up｜第二类专属任务 517

- Task516 的有界 HTML scanner 仍有一个真实 tokenizer 边界未覆盖：HTML `plaintext` 没有 closing tag，浏览器会将其起点到文档 EOF 全部作为文本；继续扫描会把后续标签形正文误判为资源。
- Task517 让资源 scanner 在可确认的 HTML `plaintext` opening tag 处终止当前文档扫描；SVG/MathML 外来内容中的同名标签不套用 HTML EOF 语义，而是 fail-closed。新增 base/link/style、ordered stylesheet 与外来内容边界回归。该项仅减少伪资源识别，不改变 CSS/HTML 全量兼容结论；WebView fallback 保留。
- 仅静态源码与回归源码复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。旧 WebView 仍每章承担兼容与状态路径，未达到退役条件。


## 2026-12-24 follow-up｜第二类专属任务 518

- Task516/517 的资源 scanner 未跟踪 HTML template contents。template 内容属于惰性 DOM，不参与当前文档 base URL、活动 stylesheet 请求和顺序；嵌套 template 内的 base/link/style 被误认会导致错误资源基准与 CSS 污染。
- Task518 增加 template nesting depth，仅从活动文档树收集 base/link/style；模板内容中的 script/raw-text/comment 仍由 scanner 的既有分支按 token 边界跳过，嵌套模板退出后恢复外层文档扫描。新增外层/嵌套 template 与模板后真实资源顺序回归。
- 仅静态源码与回归源码复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。此项不代表 HTML/CSS 全量等价，旧 WebView fallback 保留。


## 2026-12-24 follow-up｜第二类专属任务 519

- 复审 Task516–518 scanner raw-text 集合并对照项目 WebView 配置，发现遗漏 `noscript`。项目 WebView 池显式启用 JavaScript；在 scripting-enabled HTML tokenizer 状态下，noscript 内容按 raw text 处理，内部 base/link/style 不能影响当前文档资源基准、CSS 请求或 stylesheet 顺序。
- Task519 将 noscript 纳入既有 raw-text 跳过逻辑，保留元素后真实资源；新增 JVM 回归覆盖伪资源忽略与真实资源顺序。此修复不代表完整 HTML/CSS 等价，WebView fallback 保留。
- 仅静态源码与回归源码复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。


## 2026-12-24 follow-up｜第二类专属任务 520

- 复审 Task516–519 的 HTML resource scanner 时发现 raw-text end-tag 正则只接受无属性的 `</name>`，未按 HTML tokenizer 的 appropriate end-tag boundary 识别带属性/solidus 的结束标签；同时通用 tag-end 扫描错误地把反斜杠当作 HTML 属性引号转义符。
- Task520 改为完整元素名 + HTML ASCII whitespace/solidus/`>` 边界扫描 raw-text 结束标签，带属性时继续按引号找到真正的 tag end；属性引号按 HTML 规则遇到匹配引号即结束，不将反斜杠当转义。新增 JVM 回归锁定相似前缀、非法空格、非 ASCII 空白、quoted-`>` 和反斜杠属性值边界。
- 该修复只收敛 HTML 资源扫描边界，不代表 HTML/CSS 全量等价；AdMark/DOM injection、特殊资源 fixture 与真实书源/API28/35验收仍未闭合，WebView fallback 保留。
- 仅静态生产源码与回归源码复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。


## 2026-12-24 follow-up｜第二类专属任务 521

- 复审 Task516–520 的共享 HTML resource scanner 发现：虽然维护 `foreignContentDepth` 并对 foreign `plaintext` fail-closed，但 base/link 收集仅检查 templateDepth，style 收集也仅检查 templateDepth；SVG/MathML 命名空间中的同名元素会被误当成 HTML document base/stylesheet。
- Task521 将 foreign-content 状态接入资源收集门禁：foreign style 仍按 raw-text 结束标签跳过其内部文本，但不进入 HTML 文档 stylesheet；foreign base/link 同样不参与文档 base、请求或样式顺序。共享 scanner 同时服务 base href、stylesheet href、inline style 与 ordered stylesheet，故修复贯穿真实消费链。
- 新增 JVM 回归覆盖 SVG/MathML 内伪 base/link/style、SVG style 内伪 link，以及外层真实资源与 ordered stylesheet 顺序。
- 此项不证明 SVG 内部 CSS 图形呈现等价，也不解除 AdMark/DOM injection、特殊资源 fixture、真实书源/API28/35 验收阻断；WebView fallback 保留。仅静态源码/固定上游配置与回归源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。


## 2026-12-24 follow-up｜第二类专属任务 522

- 复审 CSS link 过滤链发现，`isStylesheetLink()` 与 `extractStylesheetHrefs()` 均通过整段 tag 子串正则搜索 disabled；`data-disabled`、`aria-disabled` 或 title 等属性文本含 disabled 时会错误忽略合法 link，造成 CSS 请求与 ordered stylesheet 缺失。
- Task522 新增按 HTML attribute token 边界判断属性存在的 scanner，准确识别 boolean `disabled` 与带值 disabled；属性值按 HTML quote 边界跳过，不把近似属性名/文本当作 disabled。CSS 请求和最终文档顺序两个真实入口共用此判断。
- 新增 JVM 回归覆盖 boolean disabled、disabled="false"、data-disabled/aria-disabled/title 文本和实际 extraction 过滤。WebView fallback 保留；该项不构成 HTML/CSS 全量等价或退役验收。
- 仅静态生产调用链/回归源码审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

- Task522 静态审查时补齐新增测试的 JUnit `assertFalse/assertTrue` imports；测试仍未执行，不改变 NOT RUN 状态。


## 2026-12-24 follow-up｜第二类专属任务 524

- 复审 Task522/523 后发现专用 disabled 扫描虽已使用 HTML ASCII whitespace，但通用 `parseAttributes()` 仍使用 Unicode 正则 `\s`，并以 `associate` 让后出现的重复属性覆盖首个属性；`rel` token 列表也按 Unicode 空白切分。此外，专用扫描器把属性名中的 `/` 当作边界，可能把 `data/disabled` 拆成伪 `disabled`。
- Task524 将资源属性读取与 disabled 存在判断统一到 HTML ASCII token parser：未加引号值保留 NBSP/斜杠，属性名可含斜杠，重复属性 first-wins，rel token 仅按 HTML ASCII whitespace 分隔。base、link、inline style media、href、CSS 请求过滤和 ordered stylesheet 均使用同一解析结果。
- 新增 JVM 回归覆盖 NBSP 属性值与 rel token、重复 rel/href、斜杠属性名。该项只闭合资源属性 token 语义，不证明 HTML/CSS 全量等价；AdMark/DOM injection、特殊资源与真实书源/API28/35 验收仍未闭合，WebView fallback 保留。
- 生产代码与回归源码静态审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。


## 2026-12-24 follow-up｜第二类专属任务 525

- Task524 统一属性 tokenizer 后继续核查实体语义，发现旧 `decodeHtmlAttribute()` 仅替换 amp/quot/apos/lt/gt，漏掉数字引用和其它命名引用；且只在 href/base 使用，rel/media 未解码。HTML parser 会在所有属性值中执行字符引用解码，导致 CSS link 识别与 base/media 语义偏离旧 WebView。
- Task525 在统一 `parseAttributes()` 中使用 app 已有 Jsoup 1.23.2 `Parser.unescapeEntities(value, true)` 对每个首个属性值做 attribute-context 解码；移除 href/base 的局部二次 decoder。Jsoup 1.23.2 源码确认该 API 为 public static，`inAttribute=true`。
- 新增 JVM 回归覆盖数字/命名 href、数字编码 rel token/空格与 base URL。该项只闭合资源属性字符引用差异，不证明 HTML/CSS 全量等价；WebView fallback 保留。
- 生产代码与回归源码静态审查，Jsoup API 源码核对；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。


## 2026-12-24 follow-up｜第二类专属任务 526

- 复审统一属性 tokenizer 的 media 下游时发现，`classifyScreenMedia()` 在 CSS tokenization 前使用 Kotlin `trim()` / `isBlank()`；这些方法把 NBSP 等 Unicode 空白当作空白，但 CSS whitespace 仅为 TAB/LF/FF/CR/SPACE。前导 NBSP 会被剥掉，使本应 unsupported 的 `media=" screen"` 错误进入 native screen CSS 路径。
- Task526 增加 `trimCssWhitespace()`，复用 ASCII whitespace predicate 修剪 classifier 输入与 media-list 分支；空条件仅在移除 CSS ASCII whitespace 后为空时视为空。未知/复杂条件继续 fail-closed。
- link/style/@import/@media 均共用该 classifier；新增 JVM 回归覆盖 NBSP 前后缀、ASCII 空白及资源提取 fail-closed。CSS/HTML 全量等价仍未完成，WebView fallback 保留。
- 生产代码与回归源码静态审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。


## 2026-12-24 follow-up｜第二类专属任务 527–528

- 527：外部 stylesheet resolver 按 HTML first-href 语义选择首个带 href 属性的 base；空字符串/boolean/C0 空白 href 仍然生效并回落章节文档 URL，不再错误采用后续 base。仅闭合 base URL 选择语义，CSS/HTML 全量等价未完成。
- 528：原生图片尺寸预取与 HTML 图片 alt occurrence 收集统一复用活动文档 HTML tokenizer；仅活动 HTML img 进入 ImageProvider 尺寸请求与 alt 队列，注释、script/style/其它 raw-text、noscript、template、SVG/MathML foreign content、plaintext 后的伪 img 被排除。真实重复 src 图片仍按文档顺序保留各自 alt。
- 这两项关闭了 CSS base 选择与 HTML 图片预取/alt 收集中的具体 tokenizer 缺口；不证明图片/字体/SVG/特殊资源及 DOM injection/AdMark 全量等价，也不解除真实书源、API28/35 验收门槛。旧 WebView fallback 保留。
- Task527/528 的回归源码均已补；Gradle/JUnit/Instrumentation/API28/35/CI 均 NOT RUN，未构建 APK。


## 2026-12-24 follow-up｜第二类专属任务 529

- Task529 复审 Task528 的图片 side-channel 后发现，活动 img 虽已共用 HTML tag scanner，但 src/alt 再次由另一套正则和局部 Android entity decoder 读取，与 CSS resolver 的完整 HTML attribute-context decoder / duplicate-attribute first-wins 语义不一致。
- 共享 HtmlResourceTag 现携带 tokenizer 解析后的 decoded attributes Map；图片尺寸预取和 alt occurrence 直接消费同一份属性结果，避免同一 HTML 属性在图片请求 key、ImageGetter 与 TalkBack 描述之间出现解码差异。
- 新增 Android parser instrumentation 覆盖完整命名/数字引用、同 decoded src occurrence 与重复 src 属性 first-wins；仅静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，WebView fallback 保留。


## 2026-12-24 follow-up｜第二类专属任务 530

- Task530 继续沿实际 Spanned/Canvas 链检查 Task529 的属性语义边界：CSS selector/prepass、inline style 合并、img ImageSpan source 对齐、fragment id/name 原先仍使用另一套正则与局部 decoder；CSS class 与 `~=` 也未统一 HTML ASCII whitespace。
- 以上消费者已统一复用外部资源 resolver 的 HTML attribute tokenizer、完整字符引用解码、重复属性 first-wins 与 ASCII token splitter。新增 Android instrumentation 覆盖命名实体、重复属性、CSS selector、fragment anchor 与 NBSP token。
- 本次仅源码静态复核，验证 NOT RUN；SVG/字体/特殊资源、DOM injection/AdMark 及 WebView 退役门槛仍开放，fallback 保留。


## 2026-12-24 follow-up｜第二类专属任务 531

- Task531 对照固定上游 TextChapterLayout.setTypeHtml() 与 Android HtmlToSpannedConverter 的 ImageGetter/ImageSpan 构造链，确认平台 TagSoup 的 src 字符引用解码可能与 Badcat 共享 Jsoup HTML5 attribute tokenizer 不一致。
- 原生 parser 现按活动 HTML img occurrence 规范化 ImageSpan.source，并用同一 src 回填预取 Drawable bounds、source-layout map 与 alt occurrence；ImageSpan 数量与活动 img 不一致或 src 缺失时 fail-closed 到既有 WebView fallback。
- 该项关闭 HTML 图片属性在 Spanned/Canvas 中的 source/尺寸/alt 身份分叉，不代表 template/noscript/foreign DOM、SVG/字体/其它特殊资源或完整 HTML/CSS 等价。WebView fallback 仍保留；instrumentation 源码 NOT RUN。


## 2026-12-25 follow-up｜第二类专属任务 541

- 复审原生字体链发现，`parseFontFaceRules()` 仅消费 family/src/weight/style，却对 unicode-range、font-stretch、font-feature/variation settings、size-adjust 和 ascent/descent overrides 等有效描述符静默忽略。它们会改变字体覆盖范围或字形度量；将字体套用于全部字符会造成错误分页。
- 541 对 @font-face 描述符实施显式白名单；仅允许原生 Typeface 路径已建模的 family/src/weight/style，以及预加载布局中不改变最终字体选择的标准 font-display 值。其它描述符或非法 font-display fail-closed 到 WebView，不再以错误字体发布 Canvas 页。
- 新增 JVM 回归覆盖 unicode-range、font-stretch、font-feature-settings、font-variation-settings、size-adjust、ascent-override 和非法 font-display；原有 font-display: swap 用例保留。
- 此项只关闭字体描述符被静默忽略的兼容缺陷，不表示所有字体格式/描述符等价，也不解除真实 EPUB/MOBI/PDF/SVG、AdMark/DOM injection、真实书源及 API28/35 验收门槛。WebView fallback 保留。
- 仅静态源码审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。


## 2026-12-25 follow-up｜第二类专属任务 542

- Task541 收紧 @font-face descriptor 白名单后，继续复核 descriptor value 语义发现 plain `font-style: oblique` 仍被映射为 Boolean italic。CSS oblique 与 italic 是不同字体匹配样式；带角度 oblique 更无法由当前 Android Typeface Boolean italic 表示。
- 542 将 native @font-face font-style 支持范围限制为 normal/italic；plain oblique 与 oblique angle 均 fail-closed 到旧 WebView fallback，不再以错误 Typeface 发布 Canvas 页。
- 新增 JVM 回归覆盖 oblique、oblique 10deg、oblique -12deg；既有 normal/italic 与字重选择回归保留。
- 该项只关闭 oblique→italic 的错误映射，不代表所有 CSS 字体样式/变量字体/字体描述符已等价；WebView fallback 保留。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

## 2026-12-25 follow-up｜第二类专属任务 543

- 542 只收紧 @font-face 的 font-style；进一步沿普通正文 CSS 实际调用链检查发现，`LegadoPageHtmlSpannedParser.parseCssSpanSpec()` 仍将普通样式表与 inline CSS 的 plain `oblique` 映射为 italic，形成字体匹配和字形度量偏差。
- 543 将普通 CSS font-style 的原生支持范围限制为 normal/italic；plain oblique 与带角度 oblique 在样式表和 inline style 中均 fail-closed，保留 WebView fallback。既有 normal/italic 行为不变。
- 新增 Android instrumentation 覆盖样式表 normal、inline italic、stylesheet oblique/oblique 10deg、inline oblique -12deg。该项仅关闭普通 CSS 的错误映射，不代表所有 CSS 字体语义等价；WebView fallback 保留。
- 仅静态源码审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

## 2026-12-25 follow-up｜第二类专属任务 544 与旧阅读器退役顺序更新

- 用户最新明确顺序调整为：先迁移旧阅读器基本功能；基本功能闭环后删除旧阅读器主体；再补齐新阅读器高级能力。此顺序替代本登记簿原先“全部高级能力完全等价后才开始删除旧主体”的总顺序。
- 删除旧阅读器主体前，必须把仍被依赖的高级 CSS/HTML、特殊资源、DOM 注入、历史进度/书签迁移和第四类净化职责拆分为独立、按需的兼容适配器；不能把旧主 renderer 原样保留并改名，也不能删除仍被调用的必要兼容能力。
- Task544 修复离线目录 fallback 的 reverseToc 顺序：loadInitial() 在目录刷新失败时，持久化章节原先始终按 index 升序，未遵守 persistedBook.getReverseToc()。现在先稳定排序、排除卷标题，再按 reverseBookToc 反转，并将同一目录顺序传给阅读器与朗读 session。
- 复审更正：先前一轮曾推测卷标题会进入阅读器章节导航；实际 loadInitial() 已在赋值 chapters 前过滤 isVolume，详情页卷标题也不可点击，因此该推测不是生产缺陷。相关防御性改动已移除，task544 改为修复已确认的离线目录顺序差异。
- Task544 仅静态源码/固定上游审查；测试、Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView fallback 保留；此项不代表基本迁移整体完成或旧阅读器已可删除。


- Task544 提交后静态复核补齐同一解析结果的两个接线点：SourceBookActivity 显式导入 runtime helper；批量正文预取使用 resolvedTarget，而不是原始 TOC 请求索引，避免点选卷标题时从卷标题后重复预取当前正文。Activity 接线契约同步锁定该预取游标。此为同一任务的提交后审查修正；测试仍 NOT RUN。

## 2026-12-25 follow-up｜第二类专属任务 545：旧 scrollY 进度与书签渐进迁移

- 基本阅读数据兼容复审发现，Canvas 只消费 native source UTF-16/native page/可解析 paragraph ID；旧 WebView 版本若只存章节 scrollY 且无 paragraph metadata，Canvas 首次接管会从第 0 页开始。像素书签在 `jumpToChapterBookmark()` 无段落 ID分支也曾直接滚动而不回写原书签 key。
- 545 在 native CSS/章节门禁通过后检测 pixel-only legacy progress；只有无 source position、native page、有效 paragraph anchor 且 scrollY > 0 才按需加载 WebView，恢复旧视口并通过共享 `persistReaderViewport()` 写入稳定段落 ID/offset。成功后以 chapter URL/documentVersion fence 重试 Canvas；无可用锚点时保留 WebView，不丢失阅读位置。
- 像素书签无论是否存在段落 ID统一走 `restoreLegacyBookmarkInWebView()`；原 bookmark key 在真实 DOM restore/fallback scroll 完成后回写锚点。新增 JVM migration predicate 与 Activity 接线契约源码。
- 该项补齐基本阅读进度/书签历史数据迁移的一条路径；不代表所有旧数据格式、DOM/净化、CSS/HTML/特殊资源已退役。WebView 仍为独立按需兼容路径。测试与所有验证 NOT RUN。

- Task545 提交后静态复核补齐 `LegacyReaderPositionMigration` 的 Activity 显式 runtime import，确保新迁移决策器从实际阅读器调用链解析；未运行测试/构建。

- Task545 提交后复审补齐 onPageFinished 迁移分支的原章节位置 key 兜底读取，避免异步 WebView 初始化时 pendingScrollY 尚未写入就把旧进度视为 0；Activity 契约同步锁定该 fallback。测试仍 NOT RUN。

## 2026-12-25 follow-up｜第二类专属任务 546：隔离旧 WebView 兼容宿主生命周期

- 在基本阅读能力迁移后，为旧 WebView 主体退役准备兼容边界：新增 `LegacyReaderWebViewHost`，接管 WebView 实例创建、安全配置、触摸/滚动事件转发、WebViewClient page-finished 分发和销毁；Activity 仅接入宿主并处理阅读状态/DOM 兼容业务回调。
- 旧 WebView 仍只按需用于不支持内容 fallback、历史 DOM/像素位置锚点迁移及净化回调；HTML builder、DOM 恢复逻辑和业务 fence 暂留 Activity，未宣称旧 renderer 已删除。
- 新增 Activity 接线契约锁定真实创建/挂载、安全设置、事件转发和生命周期销毁；验证 NOT RUN。
- Task546 提交后静态复核统一 `onLegacyReaderPageFinished()` 的 Activity 类内缩进，并让 host 的 stopLoading/destroy 各自独立容错，避免前者异常阻断销毁；契约同步检查两项独立清理。


## 2026-12-25 follow-up｜第二类专属任务 547：关闭 WebView host 销毁后的迟到回调

- 复审任务546的 host 所有权后发现，Activity 的 page-finished 业务处理虽有 finishing/destroyed guard，但 host 本身仍会在 destroy 后继续转发触摸、滚动和页面完成回调；触摸/滚动 Activity handler 没有统一的销毁门禁。
- 547 在 host 内增加 volatile destroyed 状态；触摸、滚动、page-finished 回调均在销毁后停止分发；destroy 先设置终止状态并保持幂等，再分别容错 stopLoading/destroy。
- 新增 SourceChapterReadAloudHostContractTest，锁定三类回调门禁、销毁顺序和重复销毁行为。正常 fallback、DOM 锚点迁移及净化回调仍保留。
- 仅静态源码复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。下一条第二类专属编号 548。


## 2026-12-25 follow-up｜第二类专属任务 548：WebView destroy 前先 detach View 层级

- Task547 已将 WebView 的创建/销毁收口到 LegacyReaderWebViewHost，但沿 Android WebView 生命周期契约复核发现，host.destroy() 仍未将已挂载在 readerContent 的 WebView 从父 ViewGroup 移除。Android 官方要求 remove from view system before destroy；内存管理指南也明确要求显式 detach、stop loading、清理 history 后 destroy。
- 548 在 host 内完成幂等销毁：先设置 destroyed 关闭所有事件回调，再独立容错执行 parent.removeView、stopLoading、clearHistory、destroy。Activity 仍通过唯一 host owner 触发，不再直接触碰 WebView 生命周期。
- 扩展 SourceChapterReadAloudHostContractTest，锁定销毁顺序与已有 callback fence/idempotence。
- 固定 Legado 上游 330e606c4d57e08adc056ff8ab7a4132c784da9 无需修改；该问题属于 Android 平台 WebView 生命周期契约，不是 Legado engine API 差异。
- 仅静态源码复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView fallback、历史 DOM 进度/书签迁移与净化适配器保留；未达到旧阅读器主体删除条件。


## 2026-12-25 follow-up｜第二类专属任务 549：同步 WebView host 迁移后的过期契约测试

- 复核 Task546–548 的测试调用链发现，SourceChapterReadAloudHostContractTest 仍残留迁移前断言：Activity 直接 new WebView、Activity onDestroy 直接 stopLoading/destroy，以及从 createLegacyReaderWebView 提取 WebViewClient.onPageFinished。Task546 已将这些职责迁入 LegacyReaderWebViewHost，页面完成业务处理位于 Activity.onLegacyReaderPageFinished；旧测试锚点因此失效，部分 substring 区间不再代表目标方法。
- 549 将创建/挂载契约改为检查 host 构造、dispatchPageFinished 接线、host.webView 赋给 Activity 兼容引用及 readerContent 挂载；销毁契约改为检查 Activity 调用 host.destroy 且不直接销毁 WebView。页面完成、书签、视口和旧像素进度测试统一定位 onLegacyReaderPageFinished；净化回调断言使用 latestReaderSourceUrl。
- 真实链路保持：ensureLegacyReaderDocumentLoaded → createLegacyReaderWebView → LegacyReaderWebViewHost → WebViewClient → onLegacyReaderPageFinished → purification/DOM restore/anchor persistence；onDestroy → host.destroy。
- 固定 Legado 上游 TextChapterLayout.kt 的 Spanned/布局契约不受影响，无需改动；本次修复归第二类测试契约同步。
- 仅静态源码复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView fallback、DOM 迁移与净化适配器保留；未达到旧阅读器主体删除条件。


## 2026-12-25 follow-up｜第二类专属任务 550：校准页面完成回调 fence 断言

- Task549 最终静态核对更新后的 Activity 回调契约时，发现一条原有断言仍要求简化条件 documentVersion == readerDocumentVersion && completed；当前 onLegacyReaderPageFinished 实际还校验 callback URL 与当前 WebView URL，旧断言已不代表生产 fence。
- 550 将断言改为检查 documentVersion → callback URL → 当前 WebView URL → completed 的真实顺序，保留 programmatic scroll generation 必须先完成再判断是否执行恢复的约束。
- 仅调整回归源码和同步文档；生产调用链不变。固定 Legado 上游无需修改。
- 仅静态源码复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView fallback、DOM 进度/书签迁移和净化适配器保留。

## 2026-12-25 follow-up｜第二类专属任务 551：隔离净化注入异常与阅读位置恢复

- 旧 WebView 页面完成回调先执行可选 Badcat AdBlock/AdMark 注入，再消费 pending bookmark、scrollY、DOM paragraph anchor 和 Canvas fallback viewport。适配器同步开启 JavaScript 或调用 evaluateJavascript 失败时，异常原先会直接中断 Activity 回调；阅读位置恢复被跳过，且临时 JS 状态可能残留。
- 551 为注入 ticket 增加统一恢复闭包；注入同步失败时完成当前 lifecycle ticket、尽力恢复原始 JavaScript 设置并记录警告。Activity 对净化适配器调用增加 Exception 隔离，净化故障不再阻断后续阅读状态恢复。
- 新增 lifecycle JVM 回归与 Activity contract，锁定恢复原始 JS 设置和净化异常 catch 位于 pending restore 状态消费之前。
- 固定 Legado TextChapterLayout.kt 不定义 Badcat WebView/AdBlock 注入职责，无需修改上游。该项只做第二类 fallback 与第四类可选净化集成的故障隔离，不改变广告规则。
- 仅静态源码与上游契约复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView fallback、DOM 进度/书签迁移与净化适配器继续保留。

## 2026-12-25 follow-up｜第二类专属任务 552：过期页面回调不得使当前净化注入 ticket 失效

- 551 修复同步注入失败后 ticket 完成与 JavaScript 设置恢复；继续审查 `WebViewPurificationInjectionLifecycle` 的跨文档身份门禁时发现 `begin()` 先递增 generation、后判断 callback page URL 与当前 WebView URL 是否一致。一个 URL 不匹配的迟到回调虽然不会启动注入，却已经使当前页面尚未完成的 ticket 失效；当前页面随后完成时无法恢复最初的 JavaScript 设置。
- 552 将 stale URL 检查移动到 generation 递增之前。URL 不匹配时不消费 pending baseline，也不改变当前 generation/ticket；有效当前页面仍递增 generation，保留新页面覆盖旧页面的保护。
- 新增 JVM 回归：创建当前页面注入 ticket，再发送 URL 不匹配的迟到旧页面回调，断言当前 ticket 仍成功完成并返回原始 JavaScript=false。原 stale callback pending baseline 回归保留。
- 固定 Legado `TextChapterLayout.kt` 不负责 Badcat WebView callback/ticket 生命周期，无需修改上游。此项归第二类阅读器 fallback 生命周期故障隔离，不改变第四类净化规则。
- 仅静态源码复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView fallback、DOM 进度/书签迁移和净化适配器保留；未达到旧阅读器主体删除条件。


## 2026-12-25 follow-up｜第二类专属任务 553：Canvas 进度条原文坐标迁移

- 复核旧阅读器进度条迁移链发现，Canvas 分支虽已替代 WebView 处理普通进度拖动，但仍以测量页表 chapterLength/pageStarts 作为百分比坐标，并只调用 showPage()。HTML 替换会使 source UTF-16 与布局 UTF-16 长度不同；连续滚动也无法定位到目标页内部的正文行。
- 553 让进度显示优先使用 sourceLayoutMap.sourceLengthUtf16；拖动按 source 长度计算原文 UTF-16 目标，再通过既有 LegadoPageReaderProgress.layoutPosition() 映射至 Canvas 布局坐标并调用 showLayoutPosition()。连续滚动可恢复目标行，离散分页由 Canvas 自行选择所属页。
- source map 不可用时保留原 page-offset/page-index/showPage 回退；旧 WebView fallback 的像素滚动与历史数据迁移不变。
- 固定上游 TextChapterLayout.kt 的 TextPage.chapterPosition 仍是测量布局坐标；Badcat sourceLayoutMap 承担原文与布局坐标映射，不需改动上游。
- 新增 Activity contract 锁定 SeekBar 的 source-length、映射、Canvas 调用与 fallback；既有 JVM helper regression 覆盖 HTML 替换后的双向映射。
- 仅静态源码审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。旧 WebView fallback 与历史进度迁移保留，未达到旧阅读器主体删除条件。


## 2026-12-25 follow-up｜第二类专属任务 554：自定义按键与鼠标/旋钮滚轮迁移

- 复核 pinned Legado ReadBookActivity 的真实输入路径发现，旧阅读器不只有音量键：BaseReadBookActivity.isPrevKey/isNextKey 先读取默认偏好 prevKeyCodes / nextKeyCodes，随后处理 PageUp/PageDown/Space 与 volume keys；keyPageOnLongPress 控制 repeat。mouseWheelPage 则区分普通指针垂直滚轮与 API 26+ rotary encoder；连续滚动模式按 mouseWheelScrollSpeed 直接滚动，离散模式采用 200ms trailing page debounce。
- 554 新增 ReaderKeyNavigation，按 pinned Legado 优先级消费自定义键，保留标准键与 volume 开关；Activity 将按键统一路由到 Canvas 或章节/document-fenced WebView fallback，并在 keyUp 消费已启用的音量键。
- Canvas 新增 scrollByPixels()，只接受有效连续滚动章节/viewport、空闲 Scroller/手势状态和有限非零 delta；复用 LegadoPageScrollGeometry.clampOffset 与 animateScrollToOffset，不引入第二份滚动状态。鼠标/旋钮 wheel 按 mouseWheelScrollSpeed 转换 delta；连续模式滚动像素，离散模式 200ms trailing 翻页，fallback WebView post 再校验 documentVersion/chapter URL/base URL。
- 销毁时取消待执行 wheel runnable；实际接受的用户输入才解绑朗读跟随并清理 Canvas 朗读位置。固定上游 ReadBookActivity/BaseReadBookActivity/ScrollPageDelegate 的输入方向与 preference key 不变，不修改上游。
- 新增纯 JVM key resolver 回归源码与 Activity/View 接线 contract；仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView fallback、历史位置迁移和净化兼容保留；未达到旧阅读器主体退役条件。
- 提交后静态复核修正：Activity contract 将 default SharedPreferences 初始化断言放回类级字段范围；自定义 prev/next 键重叠时按上游 prev-first 优先级断言 PREVIOUS；WebView key post 的身份 fence 失败也结束 scroll state；Canvas wheel 在滚动前先解绑 TTS follow，避免 no-animation 同步页回调先提交旧 follow 状态。

- 最终补充静态复核：key mapping 的 prev/next 重叠按 pinned `isPrevKey` 先于 `isNextKey` 处理；Activity contract 对 default SharedPreferences 字段作类级断言；fallback key post 在身份门禁失败时清理 user-scroll state；Canvas wheel 在发出可能同步 page callback 的滚动前先解除朗读跟随。


## 2026-12-25 follow-up｜第二类专属任务 555：九宫格点击区域与快捷动作迁移

- pinned Legado ReadView 的 tap semantics 为九宫格，九个区域分别读取 clickActionTL/TC/TR/ML/MC/MR/BL/BC/BR，pageTouchClick 为左右边缘系统手势 inset；动作 ID 包括菜单、页翻转、章节切换、TTS 段落、书签、正文编辑、替换规则、目录、搜索、同步和朗读控制。
- 新 Canvas 原先只固定 22% 左右边缘翻页及中心菜单，未消费用户已有九宫格 preferences。555 新增纯 JVM zone resolver，以 View 实际宽高和 AppConfig.pageTouchClick 映射 3×3 区域；interactive column hit-test 仍优先，只有普通正文 tap 才触发 zone action。
- Canvas 直接处理 action 0/1/2；Activity 将 3/4 接到章节加载、5/6 接到 TTS 段落、7 接到书签持久化、10 接目录、11 接 SourceSearchActivity 预填书名、13 接朗读控制面板。8/9/12 对应正文编辑、替换规则开关、进度同步，目前新宿主无等价业务入口，提示未迁移，不伪装成功。
- WebView fallback 保持其原有页面点击/JS 行为，不套用 Canvas zone dispatch。新增九区/edge inset/invalid bounds JVM 回归与 Activity/View contract。
- 仅静态源码与 pinned 上游语义审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。旧主体和 fallback 仍保留。


## 2026-12-25 follow-up｜第二类专属任务 556：Canvas 自动翻页迁移

- pinned Legado AutoPager 的行为包括 start/stop/pause/resume、ReadBookConfig.autoReadSpeed 秒/页、EInk 定时翻页、普通模式逐帧揭页进度线、连续滚动按 viewport/速度移动；ReadView 在触摸/滚动动画期间暂停并恢复自动翻页。
- 新 Canvas View 新增 auto page lifecycle：EInk 使用定时 nextPage；普通分页用逐帧 reveal overlay 绘制下一页和进度线，到页末提交；连续滚动按 viewport/speed 增加现有 scrollOffset，复用 clamp/pageIndex/progress/图片可见性通知。速度消费 ReadBookConfig.autoReadSpeed。
- Activity 阅读工具菜单新增自动翻页开关和速度调节；开始时停止朗读并设置 FLAG_KEEP_SCREEN_ON；手动章节切换和 Activity 销毁停止自动翻页、清理回调和屏幕常亮标志；触摸期间 pause，抬起 resume。
- 新增时钟计算 helper 回归与 Activity/View 调用链 contract；仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。未删除旧阅读器主体和 WebView fallback。
- 生命周期补齐：submitChapter/clearChapter 和 Activity 的 chapter-load 入口都会停止自动翻页；启动朗读前停止；阅读工具、速度、朗读、目录对话框打开时暂停，dismiss 后恢复（若已被动作停止则不重启）。

- Task555 后续语义修正：动作 11 不再误路由到全局书源搜索，明确本书内搜索仍待迁移；动作 13 改按 pinned BaseReadAloudService.isPlay() 切换 ReadAloud.pause/resume。Task556 增加 Activity onPause/onResume 自动翻页 pause/resume，避免后台 EInk runnable 继续推进。


## 2026-12-25 follow-up｜第二类专属任务 557：pull-to-toggle-bookmark 迁移

- pinned ReadView 的候选条件为 AppConfig.pullToToggleBookmark、无选区、非 autoPage，且连续滚动模式必须在 chapter top；下拉方向必须主导于水平移动，阈值为配置 pullBookmarkDistance 或 6×touchSlop，页面偏移为 drag×0.5 且上限 35% view height；ACTION_UP 达阈值调用 toggleBookmark，取消/不足阈值回弹。
- Canvas 新增相同 helper 与手势状态，绘制时平移正文画布；手势期间取消长按选择，达到阈值才触发 Activity toggle callback。章节提交/清空/host destroy 会清理手势状态。
- Activity toggle 以当前 source/book/chapter/index 精确 bookmark key 定位；存在时删除主位置、native source position/page、viewport anchor 和标题/书名/时间元数据；不存在时复用当前书签保存流程。
- 新增 JVM gesture helper 回归和 Activity/View contract；仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。旧 WebView fallback 保留。
- 迁移收尾复核：每次新触摸 down 都先取消上一次回弹 animator 并归零位移；取消手势的 ACTION_CANCEL 单独清理状态。toggle 删除同时考虑精确 chapter-index key 与只有在 storedIndex/唯一 URL 身份可确认时的 legacy URL key，避免同 URL 多章节时误删其他书签。
- 边界复核：ACTION_POINTER_DOWN 取消 pull-bookmark 候选；书签关联键删除改用显式 lambda；Task555 action11 保持“本书内搜索待迁移”而不误跳全局书源搜索，action13 使用 BaseReadAloudService.isPlay 切换朗读。


## 2026-12-25 follow-up｜第二类专属任务 558：九宫格替换规则开关

- 旧 ReadView action 9 调用 changeReplaceRuleState；新 Activity 之前将该动作标记为未迁移。已沿实际内容链确认 Legado Book.ReadConfig.useReplaceRule 与 ContentProcessor 缓存可直接复用。
- 558 新增 toggleReplaceRuleState：从 appDb.bookDao.getBook(bookUrl) 读取真实 Book，切换 getUseReplaceRule/setUseReplaceRule，持久化 bookDao.update，并调用 ContentProcessor.get(book).upReplaceRules() 刷新规则。异常时恢复原值并回写。
- 扩展 loadChapterAt(forceReload=true)，允许同一章节重新走 engine.chapterContent → LegadoBookContentProcessor → Canvas layout，避免原来 target==currentIndex 的短路导致切换只改了数据库、不改当前正文。
- action 9 接入真实 Activity callback。正文编辑 action8、本书内搜索 action11、同步进度 action12 仍明确未迁移。
- 新增 Activity contract 锁定持久化、processor refresh、force reload 调用链；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。


## 2026-12-25 follow-up｜第二类专属任务 559：本机章节正文编辑

- pinned ReadView action 8 打开 ContentEditDialog；新 Activity 无 ReadBook global session，不能直接复用原 dialog。为保留可用编辑能力，559 提供明确的本机章节 override，而不写回书源原始章节/缓存。
- override key 使用 sourceId/bookUrl/chapterUrl/chapterIndex 稳定身份；loadChapterAt 在 worker result 后、highlightMarkup 生成前应用 override，复制 ChapterContent 并同步 BookContent.textList，清空 imageAnchors/nextPageUrls 防止旧原文位置映射误用。
- 编辑 dialog 支持保存本章自定义正文和恢复源正文；保存后立即 renderChapter 到 Canvas，恢复后 forceReload 当前章节重新走 engine → content processor → layout。
- action 8 已接入；action 11 本书内搜索、action 12 进度同步仍待迁移。新增 Activity contract；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

## 2026-12-25 follow-up｜第二类专属任务 560

- 九宫格 action 11 已从“待迁移”提示改为真实本书内搜索：固定上游 SearchContentActivity 的缓存正文/ContentProcessor/全书与方向范围/替换净化与正则选项迁入新 Activity；选项通过 PreferKey 持久化，方向搜索复用标题拆分、隐藏标题和段首缩进坐标，不接全局书源检索。
- 搜索结果用稳定章节身份与有界内容锚点定位；Canvas 通过 sourceLayoutMap 将原文 UTF-16 匹配范围映射为布局范围并选择高亮；WebView fallback 保留字面查找，正则 fallback 仍明确降级。
- 远程未缓存章节不发起搜索网络请求；方向搜索在无法取得当前原生 source anchor 时提示使用全书范围。此任务不改变 WebView fallback 的退役门槛，也不删除旧阅读器主体。
- 新增 ReaderContentSearch JVM 回归和 Activity/View contract；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。下一条 561：action12 进度同步。


## 2026-12-25 follow-up｜第二类专属任务 558–561：九宫格核心动作与进度状态接管

- 558：action 9 替换规则开关复用持久化 Legado Book/ReadConfig 与 ContentProcessor.upReplaceRules，并强制重处理当前章节。
- 559：action 8 本机正文编辑 override 使用 source/book/chapter/index 稳定身份持久化；不修改源正文或 Room 原始缓存。
- 560：action 11 本书内搜索扫描 Legado 可读取正文，使用 ContentProcessor、方向/正则/净化选项和 Canvas source-map 高亮定位；WebView fallback 保留字面查找。
- 561：action 12 将 Canvas source UTF-16 与 WebView paragraph anchor 映射写回 Room Book 进度；通过 pinned AppWebDav/BookProgress 比较上传/恢复，支持用户确认、pause 与网络恢复同步。
- 上述四项均为生产调用链和回归源码接入；Gradle/JUnit/Instrumentation/API28/35/CI 均未运行。它们不关闭 CSS/HTML/特殊资源、AdMark JSBridge/DOM-only 等退役门槛，不允许删除旧 WebView fallback 或旧阅读器主体。


## 2026-12-26 follow-up｜第二类专属任务 619：隔离旧 WebView DOM 锚点脚本

- SourceBookActivity 原先内嵌可见段落快照、viewport 段落恢复和高亮 UTF-16 text-node 定位三类 JavaScript。
- 新增 LegacyReaderDomAnchorScripts 统一生成脚本；Activity 的 persistReaderViewport、onLegacyReaderPageFinished、restoreLegacyBookmarkInWebView、restorePendingNativeFallbackViewportIfReady 和 applyPendingHighlightPositionIfReady 均改为调用该 adapter。
- 文档身份、URL、章节、生命周期与 programmatic scroll generation fence 仍留在 Activity；evaluateJavascript 回调及失败 fallback 顺序不变。
- 该拆分为旧 WebView DOM 兼容职责建立独立模块边界，但 HTML builder、净化适配器、DOM 状态 owner 和旧 renderer 主体仍未全部拆分；不代表旧 WebView 可删除。测试/构建/CI NOT RUN。


## 2026-12-26 follow-up｜第二类专属任务 626：隔离 DOM pending anchor 状态 owner

- 将 SourceBookActivity 中 pendingScrollY、bookmark fallback/identity、legacy scroll migration、viewport item/offset、native fallback anchor 及 highlight UTF-16 定位字段统一迁入 LegacyReaderDomAnchorState。
- Activity 的 progress save/restore、page-finished、bookmark jump、chapter transition、Canvas hand-off 和 rerender 入口均改为使用 state owner；文档身份/URL/lifecycle fence 与异步 callback 仍由 Activity 管理。
- 新增 state contract，验证 native fallback 清理只移除自己拥有的 viewport，避免误删不同 paragraph 的新状态。测试/构建/CI NOT RUN。


## 2026-12-26 follow-up｜第二类专属任务 630：收口 DOM anchor 状态清理生命周期

- SourceBookActivity 原先逐字段重置 pending bookmark/viewport/legacy scroll migration/highlight 状态；现在改为调用 LegacyReaderDomAnchorState 的组清理方法。
- clearPendingViewport 默认只清 itemId/offset；仅需要同时清理 scrollY 的既有路径显式传 clearScrollY=true。fallback owner 清理继续按 expectedAnchor 与 viewport snapshot 精确匹配。
- 增加 state lifecycle 回归，覆盖不同锚点组隔离与 scrollY 保留；测试/构建/CI NOT RUN。

## 2026-12-28 follow-up｜第二类专属任务 751：双指替换预览迁入 Canvas

- 固定上游 `ReadView.startReplacePreviewGesture/handleReplacePreviewGesture` 与 `ReadBook.resolveReplacePreviewPosition` 显示：两指稳定长按后以相反的 replace-rule 状态重新处理当前章节，按正文 anchor 映射预览位置，松开后恢复源章节和原位置。
- 本地此前只有 PreferKey 常量；751 补齐 AppConfig 读取、ReaderSettingsActivity 默认偏好开关、View 手势准入/取消入口和 Activity 两指事件状态机。预览使用 BookHelp 原始正文、CssChapterContentParser 与 ContentProcessor，不改写 Book 的 useReplaceRule 持久配置。
- 临时快照包含标题、正文、BookContent、图片锚点完整性、高亮 markup 与 source UTF-16 位置；预览位置只通过内存 override 交给 Canvas 布局，不覆盖持久化进度键。预览期间跳过位置持久化、朗读快照更新和阅读进度刷新；图片节点 offset 以双侧上下文重映射，无法证明时 fail-closed。切章、暂停、销毁和手势取消均终止过期构建并恢复原状态。
- 新增位置/图片锚点映射 JVM 回归与 Activity/View/设置/恢复链 contract。静态审查；Gradle/JUnit/Instrumentation/API28/API35/CI NOT RUN，未构建 APK。旧阅读器主体与 WebView fallback 保留。


## 2026-12-28 follow-up｜第二类专属任务 752：统一自动翻页与阅读锁屏的常亮状态所有权

- Canvas 自动翻页与阅读锁屏时长此前分别直接控制 `FLAG_KEEP_SCREEN_ON`：旧锁屏 timer 可能在自动翻页期间清除常亮标志；自动翻页停止回调又会无条件清除用户配置的锁屏时长。
- 752 将两种状态收口到 `scheduleReadingLock()`：自动翻页优先保持常亮并取消普通 timer；timer 到期时二次检查自动翻页状态；停止自动翻页后恢复用户配置的锁屏时长。
- Activity 销毁时在 ReaderView 停止回调之后再次清理 timer 与窗口标志，避免 teardown 回调重新排定任务。
- 扩展 Activity contract；仅静态审查，Gradle/JUnit/Instrumentation/API28/API35/CI NOT RUN，未构建 APK。旧阅读器主体和 WebView fallback 保留。


## 2026-12-28 follow-up｜第二类专属任务 753：迁移 Canvas 文本选区拖动放大镜

- pinned `ReadView.selectMoveAtRaw()` 在拖动选区起点/终点手柄后调用 API 28 `SelectionMagnifierApi28.show(x,y)`；当前 Canvas 选区手柄虽已更新 measured column 与 UTF-16 anchor，但缺少触点放大反馈。
- 753 在 `LegadoPageReaderView` 接入惰性 `android.widget.Magnifier`，只用于 active selection handle 的 MOVE；不改变选区命中与 source/layout 坐标。
- ACTION_UP/CANCEL、新触摸、多指、View detach/disabled 和 host destroy 统一 dismiss，避免放大镜跨手势或生命周期残留。
- 扩展 Activity/View contract；静态审查，Gradle/JUnit/Instrumentation/API28/API35/CI NOT RUN，未构建 APK。旧阅读器主体与 WebView fallback 保留。
