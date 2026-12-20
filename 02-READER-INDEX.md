# 第二类：原生阅读器与分页任务索引

本索引属于项目五大类中的**第二类：阅读器**。原生分页迁移、Canvas 阅读器、章节排版、阅读器图片/字体/高亮和阅读状态均归此类，不属于第三类 Legado 运行时。

## 职责边界
- 输入：第三类提供的章节正文、章节元数据、图片资源引用及已解析内容。
- 本类负责：章节内容模型到可测量页面的转换、Canvas/Spanned 布局、原生分页、翻页/滚动/仿真/双页、字体与 CSS 呈现、图片显示、高亮、朗读、阅读进度/书签和阅读器设置。
- 不负责：书源请求、AnalyzeRule/AnalyzeUrl、Rhino 脚本、搜索/详情/目录/正文抓取和引擎缓存。
- WebView 作为尚未闭合能力的回退路径保留；只有原生章节完整且阅读器交互/状态均接通后，才能替换对应回退路径。

## 历史记录迁移
以下记录此前错误地放在第三类索引中，现按原编号和原文迁入第二类。迁移不改变源码、提交、测试执行状态或完成状态。

## 1903 — 原生高亮间距补齐前置图片 after-inset 并对溢出安全回退

原生高亮间距补齐前置图片 after-inset 并对溢出安全回退（SOURCE + ANDROID REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-21；基于 main `ee9f1e92fa6314dbcfbf22fe2ef704d866369ace`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `HighlightSpacing.resolve` 会同时向高亮 run 前后搜索最近的 ImageColumn，并分别写入 `Insets.after/before`；本地实现此前只处理高亮 run 后方的图片，前方图片没有 trailing clearance，不能完整复现相邻图片的双向间距。
- 修复：新增前向图片扫描与 after-inset；图片自身宽度和 UTF-16 占位不变，只平移其后的实测列；before-inset 同样平移图片及后续列。将最大行宽作为不可变输入，若额外间距导致列越界或遇到无法平移的列类型，返回明确 unsupportedReason，由真实 coordinator 放弃原生发布并保留 WebView 回退。
- 新增 Android 回归：覆盖前置图片保持原始宽度、后续文字列获得间距、UTF-16 范围不变，以及间距溢出时 fail-closed。测试/编译/API 28/35/真实章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。


## 1901 — 修正 text-indent 原生投影的正则转义

**原始标题：** 修正 text-indent 原生投影的正则转义（SOURCE REVIEW FIX; REGRESSION ALREADY PRESENT; NOT RUN）

- 日期：2026-12-20；基于 main `50921a85d06b0b7258236aee702465d1eebafda2`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复查发现：1900 的 native CSS profile 值校验正则在 Kotlin raw string 中多转义了一层，导致合法的 `12px/9pt` 也会被拒绝，虽然 Spanned parser 已具备对应测量实现。
- 修复：将小数点转义改为正则所需的单层转义；既有 JVM regression 已直接断言 `text-indent: 12px` 通过、`2em` 拒绝。未运行测试/编译/API 28/35/真实章节 E2E；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。


## 待核对边界

- 601–1901 中未在现存来源找到逐条正文的编号保持空白，不推断为历史上绝对不存在。
- 1897–1901 已纳入本次顺序核对，不再作为提前预分类；以上编号依次分配。
- 来源中的重复全局编号以一个全局号归档，重复标题及各自内容均保留并注明，不重复分配类别专属编号。

## 1900 — 原生分页接通绝对单位 text-indent（SOURCE + ANDROID/JVM REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `a2aab4eb97694034fa8a18d746302facf41fa051`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：用户 CSS 保存层已允许 `text-indent`，但原生 CSS 投影的属性白名单漏掉它，HTML Span parser 也未实现；因此带段首缩进的 CSS profile 会整条回退 WebView，源 CSS 也无法生成原生布局。
- 修复：原生 CSS 投影现在允许绝对 `px/pt/0` `text-indent`；HTML Spanned parser 将其转换为 density-aware `LeadingMarginSpan.Standard(firstLine, 0)`，只影响段落首行并保持源文本 UTF-16/source-map offsets 不变。仅对块级元素应用；相对 `em/%` 和行内元素仍 fail-closed，避免猜测继承字体度量或错误缩进整段。其它布局盒属性仍留在 WebView。
- 新增 Android regression 覆盖 px/pt、首行与后续行缩进、相对单位和行内元素 fail-closed；JVM contract regression 覆盖 profile 投影。测试/编译/API 28/35/真实章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1899 — 原生分页支持伪元素计数器声明（SOURCE + ANDROID REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `ac8f6b6dea890427d8aa5ac762820eed98469f62`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：1898 已支持元素级 `counter-reset/increment` 与伪元素 `counter()/counters()` 内容，但 `::before/::after` 自身的 `counter-increment`、`counter-reset`、`counter-set`、`quotes` 仍被当作视觉 CSS 声明送入 Span parser，导致常见 `li::before { counter-increment: list-item; content: counter(list-item) }` 无法进入原生分页。
- 修复：伪元素生成时建立独立 counter/quote scope；按 reset → increment → set 顺序执行声明，increment/set 更新最近可见的已有计数器，reset 留在伪元素局部 scope；`::before` 在子节点前执行，延迟的 `::after` 在子树结束后执行。上述结构声明不再进入视觉 Span parser；元素本身也复用同一 counter 执行逻辑，并补齐 `counter-set`。
- 新增 Android 回归覆盖伪元素 before 兄弟递增、after 子树结束时递增、counter-set 最近作用域更新及伪元素局部 reset。测试/编译/API 28/35/真实书源章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1898 — 原生分页支持 CSS 计数器与引号伪元素内容（SOURCE + ANDROID REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `1126baca0cbdde8689cf60479bb50681fab82f90`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：原生 HTML CSS 规范化器只接受伪元素字符串与 `attr()`，对电子书常见的 `counter()`、`counters()`、`open-quote/close-quote` 直接回退 WebView；计数声明也会被错误送入文本样式解析。
- 修复：按元素维护嵌套 counter/quote scope；支持 counter-reset/increment、counter()/counters()、decimal/leading-zero、alpha/latin、Roman 样式，以及可配置嵌套 quotes、open/close/no-open/no-close-quote；延迟生成 `::after` 内容，确保读取子树结束后的计数和引号深度，并固定伪元素选择器的祖先快照。非法声明、未知计数样式和不支持语法仍 fail-closed。
- 新增 Android 回归覆盖项目递增、嵌套 counter scope、可配置及嵌套引号顺序。测试/编译/API 28/35/真实书源章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1897 — 统一标题 TEXT 图片与正文的占位列宽（SOURCE + ANDROID REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `2318cdf63f55d07eeb9c8a847a63b25ebd7f1908`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：正文行内图片统一使用 `measureText("袮") * 1.5556` 作为 pinned `reviewCharWidth`；标题行内图片却按实际 placeholder glyph 测量再乘 1.5556。对 `TEXT` 标题图片占位符 `꧁`，这会产生与正文及上游 `getTextWidthsCompat(..., reviewCharWidth)` 不一致的列宽，影响标题换行、对齐和图片绘制/点击命中几何。
- 修复：将占位宽度比例提取为共享常量；标题和正文统一基于 `袮` 的字宽计算 reviewCharWidth，保留 UTF-16 一格占位、图片源和 click 行为。
- 新增 Android instrumentation assertion，锁定 `TEXT` 标题图片列宽与共享 pinned reviewCharWidth 一致。未运行测试/编译/API 28/35；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1897 — 统一标题 TEXT 图片与正文的占位列宽（SOURCE + ANDROID REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `2318cdf63f55d07eeb9c8a847a63b25ebd7f1908`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 正文与标题 TEXT 图片此前分别按 `袮` 与 `꧁` 的字形宽度乘 1.5556，导致标题图片列宽与 pinned `reviewCharWidth` 不一致。现在共用常量并统一按 `袮` 计算；新增标题 Android 回归断言，NOT RUN。

## 1896 — 允许无原始尺寸的 HTML TEXT 行内图片进入原生分页（SOURCE + ANDROID REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `f0edd4dcaee4bae64df6571d7339a6f2bdd0bde6`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：HTML Spanned parser 在尺寸缺失时给 ImageSpan 1px 透明 Drawable；布局生产器又在判断 inline/TEXT 之前强制要求原始尺寸，导致本应由行内文本占位宽度承载的 TEXT 图片直接退出原生分页。固定上游 TextChapterLayout 将 HTML ImageSpan 作为行内 ImageColumn，列宽来自 StaticLayout 字符测量；ImageColumn 绘制时再按列宽/行高调用 ImageProvider，不要求 ImageColumn 持有图片原始尺寸。
- 修复：解析 HTML 时为无尺寸 ImageSpan 提供基于当前 TextPaint 的占位字形宽度和字体行高；TEXT 图片在缺少 intrinsic size 时仍生成 nullable-imageSize 的行内 ImageColumn，沿用现有 source map、点击命中、阅读进度/朗读位置和 reader 图片请求链。非行内/独立图片仍要求真实尺寸，缺失时继续 fail-closed 到 WebView，不伪造尺寸。
- 新增 Android instrumentation regression：覆盖无尺寸 HTML TEXT 图片仍发布原生行内图片列、列宽等于测量占位字形、click/source-map 保留；并覆盖无尺寸 standalone 图片仍拒绝原生分页。测试/编译/API 28/35/真实章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1895 — 固定漫画图片请求上下文并合并重复的 Reader detach 清理（SOURCE + REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `55b327f7e7cc51e8f19b0bb6323e0dd443c77216`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：漫画 Glide 请求在 fetcher 执行时才读取全局 `MangaImageContext`。如果阅读器在请求排队期间切换漫画书籍，旧 URL 可能使用新书的 Book/BookSource 进行 AnalyzeUrl 和 ImageUtils.decode，缓存身份也无法区分同源不同书的书籍级解密结果。
- 修复一：在 `buildLoadData` 时原子捕获 Book/BookSource snapshot，将 bookUrl、source key 纳入 Glide source/disk cache key，并将同一 snapshot 传给 fetcher；请求解析、限速、cookie 和解密始终使用该请求所属上下文，不再在异步执行时读取可变全局状态。
- 根因二：`LegadoPageReaderView` 存在两个同签名 `onDetachedFromWindow` override，属于 Kotlin 编译级重复声明；较早的 override 还会遗漏模拟页 bitmap 与 review icon bitmap 清理。
- 修复二：删除不完整重复 override，保留统一 detach 清理路径；新增 contract regression 锁定唯一 override 及图片请求、模拟页和 review bitmap 的生命周期清理。新增 Android regression：锁定同 URL 不同漫画 Book 的 cache key 隔离，并直接构造 fetcher、在异步请求启动前切换全局 MangaImageContext，验证实际 HTTP source/header 仍来自创建请求时捕获的 Book/BookSource。
- 源码与回归测试已写入 main；Gradle/JUnit/Android 编译、API 28/35 和真实跨书漫画图片 E2E 均 NOT RUN。未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1894 — 将书源身份与图片解码模式纳入 Glide 磁盘缓存键（SOURCE + ANDROID REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `62a0c280ead2723d513e3539b8d63be03db6e375`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：SharedGlideUrlModelLoader 的 `sourceOriginOption` 和 `mangaOption` 使用 Glide memory-only Option，但 fetcher 的 source key 仅为 `ObjectKey(model)`。同 URL 在不同书源下可能走不同 ReadingEngine 请求/图片解密路径，磁盘数据缓存却仍共享同一键。
- 修复：新增稳定的 `SharedGlideUrlCacheKey`，保留 GlideUrl 自身 URL/headers 摘要，并把 sourceOrigin 的 null/非 null、UTF-8 长度和值，以及 manga 解码模式纳入磁盘 key；请求 fetcher 继续使用同一份已解析 options，避免缓存身份与实际 transport 分叉。
- 新增 Android regression，验证同 URL 不同 sourceOrigin、同 source 不同 manga mode 得到不同 source key。测试、编译、API 28/35 和真实跨书源图片 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1893 — 高亮邻接间距不再压缩图片列宽（SOURCE + ANDROID REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `813d90d6b8e20e3d74e1725033be33f1407f8676`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：本地 `LegadoPageHighlightSpacing.reserveAdjacentImage` 通过缩短 ImageColumn 的 start/end 来腾出高亮间距；固定上游 `HighlightSpacing` 将相邻图片 Insets 合并为最大 before/after，随后以原 contentWidth 保留完整图片列宽，不能把图片横向压扁。多段高亮邻接同一图片时，逐次修改还会累积缩窄。
- 修复：改为按 (line,column) 聚合最大 before inset，在所有高亮 run 计算完成后整体平移图片列的 start/end，保持原宽度和纵横比；图片位于高亮文字之前时不再错误缩窄图片。UTF-16 位置、点击范围和图片源不变。
- 新增 Android regression 覆盖图片宽度保留、多个高亮 run 取最大间距而非累加、图片前后两种邻接方向。测试、编译、API 28/35 和真实图片章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1891 — 使用 HTML 解析器同源规则收集正文图片尺寸输入（SOURCE + ANDROID REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `4c9f00375303e42380deeedc04c46487717ce376`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 根因：Activity 在布局输入解析前仅用双引号正则提取 `<img src="...">`；实际 HTML Spanned parser 支持单引号、无引号、大小写不敏感及实体解码。格式合法但非双引号的图片因此未进入 ImageProvider 尺寸解析，随后 HTML ImageGetter 只能得到 1px 透明占位尺寸，破坏真实图片排版。
- 修复：在实际 parser 内新增同源 `collectImageSources`，沿用相同的 tag-end、attribute、entity-decoding 规则，忽略注释/script/style 内容；SourceBookActivity 的真实图片尺寸输入链改用该收集器，标题图仍单独纳入。
- 新增 Android regression 覆盖单双引号、无引号、实体解码、注释/script/style 排除和去重。测试、编译、API 28/35 和真实 HTML 图片章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1889 — 保留普通翻页间的图片缓存并限定完整清理生命周期（SOURCE + JVM CONTRACT REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `9897dacad923ef7f8d690b78eaa2c074af023a73`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 根因：普通分页调用 `setPage()` 时默认执行 `clearImageRequests()`，同时递增请求代次、取消所有未完成图片请求并清空 8 MiB LRU；因此已解码图片在翻页后无法复用，跨页图片和预取请求也会被无谓取消。
- 修复：移除普通页面导航对整组图片资源的清理；当前章节内的请求继续受同一 request generation 管理，LRU 继续跨页复用。完整清理仍保留在 `clearChapter()` 和 `onDetachedFromWindow()`，章节身份/生命周期边界不变。
- 新增 contract regression，约束普通 `setPage` 不清空缓存/请求，同时章节清理和 View detach 仍执行完整清理。测试、编译、API 28/35 和真实图片章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1888 — 闭合 Glide 成功图片的资源所有权与 View 生命周期（SOURCE + JVM CONTRACT REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `291fbdb6bd7b1c4ac40a80cd3dfed55bfa5bf590`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Glide `CustomTarget` 在 `onResourceReady` 后仍持有解码资源，旧实现立即从 `targets` 移除 target，导致后续翻页/切章/Activity detach 时 `clearImageRequests()` 无法清理已成功的请求，资源所有权脱离 View 生命周期。
- 修复：成功回调先复制为阅读器 LRU 独立持有的 ARGB_8888 bitmap，再从 target 集合移除并显式 Glide.clear；clear 回调发生在 LRU put 前，避免误删新缓存。复制失败时保留 target 在受管集合中，使既有清理路径仍可释放原资源。失败/SVG 回退及请求代次逻辑保持不变。
- 增加成功资源复制、clear 顺序和失败复制保留受管 target 的 contract regression。测试/编译/API 28/35/真实章节 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1887 — 修复无测量尺寸 SVG 图片回退的空值调用链（SOURCE + JVM CONTRACT REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `930439c8815082c299567d4070cd1eecbe2538b1`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`LegadoPageImageColumn.imageSize` 按模型契约允许为 null（例如 HTML/本地图片尺寸无法预先解析）；1886 的 SVG 失败回退却直接读取 `imageSize.widthPx/heightPx`，仍有 Kotlin 可空类型编译错误，并会阻断这类图片的回退。
- 修复：SVG 回退在同一书籍缓存文件上读取 SVG intrinsic size；测量尺寸存在时按测量宽高约束栅格化，缺失时使用 intrinsic 宽度并保持原始纵横比；无效/不可读尺寸安全返回 null，不伪造尺寸。Glide 正常解码、sourceId/request-generation fencing 和 detach 清理不变。
- 回归契约覆盖 nullable imageSize、intrinsic-size fallback 与 fail-closed；测试/编译/API 28/35/真实书籍 E2E 均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1886 — 修复原生阅读器图片请求作用域并闭合 SVG 回退调用链（SOURCE + JVM CONTRACT REGRESSION ADDED; NOT RUN）

- 日期：2026-12-20；基于 main `fb2338f876ec6a7774139c3b1237a82b8ed41ff0`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 根因：`requestImage(url)` 的异步 Glide 回调引用了方法作用域之外的 `cachedFile` 与 `column`，但两者原先在目标对象之后/其他方法上下文中定义，SVG 解码尺寸和缓存文件并未与请求绑定；该实现存在编译级错误。
- 修复：页面请求保留去重后的不可变 `LegadoPageImageColumn`；请求开始时捕获该列的尺寸与书籍作用域缓存文件，再创建 Glide target；SVG 失败回退只使用同一列尺寸和同一缓存文件；保留 sourceId、request generation、View detach 清理与 Glide source-origin 选项。真实 `SourceBookActivity → BookHelp.getImage → setImageFileResolver → ReaderView` 调用链无需旁路。
- 更新 reader contract regression，锁定列上下文传递、缓存文件先于异步 target 捕获、尺寸绑定及按 source 去重。
- 测试、编译、API 28/35 和真实 EPUB/PDF/MOBI/SVG 章节验收均 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改原始 APK/数据。

## 1846 — Resolve user-selected TTF/OTF and content-URI fonts in the native Canvas reader (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3c77601302cbe6658fec62fd3ec23e0f9743a380`。
- Pinned `ChapterProvider.getTypeface/loadTypeface/getPaints` was compared with the live native Activity. The native path used `Typeface.create(fontPath, style)`, which treats a selected file path or `content://` URI as a family name and silently falls back instead of loading the user's chosen TTF/OTF.
- Added a shared native typeface resolver matching upstream file-path and content-URI loading (FileDescriptor/Typeface.Builder on API 26+, RealPathUtil below API 26), system fallback selection, invalid-path reset/save, and upstream body/title weight rules including API 28 light/900 weights. Wired it before TextPaint snapshots are captured.
- Added a source-contract regression. Tests NOT EXECUTED; API 28 content-URI permission/path behavior, custom-font raster parity and Android compilation remain unverified. No CI/workflow/APK/server/original-app/data action; UI unchanged.

## 1821 — Port the pinned horizontal double-page setting into the live Canvas chapter pipeline (SOURCE + COMPOSER + REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fc010b1af0e1f36ab69d01172138358eb06b6184`。
- Read pinned `ChapterProvider.upLayout`, `TextChapterLayout.prepareNextPageIfNeed`, `TextLine.isLeftLine`, `TextPage.leftLineSize/doublePage`, `ContentTextView.touch` and `ChapterProvider.getReviewWidth`. Captured mode semantics: off/always/landscape/landscape-or-tablet, with double-page disabled for scroll-page animation.
- The live Activity captures double-page mode in the immutable viewport; the real title/body producers measure at half-page content width. The coordinator joins consecutive measured pages into left/right spread pages, translates typed-column and paragraph-decoration X geometry, preserves UTF-16 positions and leftLineSize, recomputes review-column placement against the correct half-page edge, and rebuilds the read-aloud page-offset table from spread starts. Touch dispatch explicitly respects left/right ownership.
- Added composer regressions for spread pairing, odd final pages, translated right-column bounds, left/right ownership and review-column edges, plus Activity/coordinator/view contract coverage. NOT EXECUTED. Android compilation, instrumentation, API 28/35 and real-chapter gesture/hit-test verification remain pending.
- No CI/workflow/APK/server/original APK/data action. Remaining third-category parity: exact upstream SimulationPageDelegate fold geometry/drag edges; remaining HTML/CSS/font-provider and image/title-image/ZhLayout metric/padding differences; complete image-placeholder highlight drawing/spacing; final API 28/35 and real-chapter acceptance.

## 1820 — Connect native Canvas simulation page curl to the live reader (SOURCE + ACTIVITY + GEOMETRY REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a142d4eb07882896c19280f45e32c134a9804a73`。
- Added a native Canvas simulation-curl path to the measured-page reader: it snapshots only the current/adjacent immutable measured pages, clips the visible leaf and mirrored folded face along a quadratic fold, renders a moving soft fold shadow, tracks horizontal finger drag, settles through the existing guarded page-turn animator, and prefetches target-page images. Snapshot bitmaps are invalidated on page publication/turn, image arrival, size changes, cancellation and detach.
- Enabled `PageAnim.simulationPageAnim` in the request-fenced live Activity pipeline. Simulation no longer falls back to the WebView solely because of the animation mode; chapter/source-map/progress/read-aloud/image/link callbacks continue through the existing native reader host.
- Added pure JVM fold-progress/fold-edge geometry regressions and Activity/Canvas contract assertions. Tests NOT EXECUTED; Android compilation, API 28/35 rendering and real-chapter gesture/device verification remain pending. No CI/workflow/APK/server/original APK/data action.
- This is a native simulation-curl implementation, not a claim of pixel-identical parity with every upstream shadow/drag edge. Double-page layout, full HTML/CSS/font-provider, remaining image/title-image/ZhLayout metric/padding and complete HighlightSpacing parity remain open.

## 1819 — Wire pinned continuous-scroll delegate into the native Canvas reader (SOURCE + ACTIVITY + GEOMETRY/CONTRACT REGRESSION ADDED; PURE GEOMETRY ASSERTIONS RUN; ANDROID/JUNIT NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `307bba316fe7df27edac4f8d6b32b2a66c89999c`。
- Compared pinned `ScrollPageDelegate` and `ContentTextView.scroll`: the native view now stacks measured TextPages by their actual variable heights (not fixed full-screen strides), draws every page intersecting the viewport, supports vertical drag and bounded velocity fling, maps hit tests back to the visible measured page/line, and prefetches adjacent visible-page images. Next/previous taps advance from the last/first visible line to preserve upstream line overlap; image-book pages and non-TEXT visible pages containing image/empty content use a viewport-sized step.
- The live Activity now admits `PageAnim.scrollPageAnim` into the native Canvas reader and captures the pinned `AppConfig.noAnimScrollPage` plus image-book/TEXT-image-style settings as an immutable view snapshot. Visible layout UTF-16 positions map through the request-fenced source map for progress/read-aloud updates. Scroll source position is persisted per source/book/chapter only in scroll mode and restored through the inverse source map; changing to another animation mode no longer overwrites that saved scroll position.
- Added variable-height/oversized-last-page scroll geometry and reader/Activity contract regressions. Pure geometry assertions were executed with `kotlinc` and passed. JUnit/Gradle, Android compilation, API 28/35 emulator and device rendering were NOT run; no CI/workflow/APK/server/original APK/data action.
- Native simulation page-curl and double-page layout remain open. HTML/CSS/font-provider, remaining image/title-image/ZhLayout metric/padding and complete HighlightSpacing parity also remain open. Do not treat this narrow scroll closure as completion of the third category.

## 1808 — Render the captured Legado review SVG in the native Canvas reader (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c91b2d2023d537cf06ed64dfbd533ac4217b917a`。
- Completed the review-icon rendering path that had remained a fallback-only port: the immutable layout input already captured the review SVG template and aspect ratio, but the native view passed `null` to every ReviewColumn draw. The Activity now publishes those captured values with the measured chapter.
- Added a bounded 1 MiB bitmap LRU keyed by count and requested dimensions, uses the pinned `{{count}}` replacement and rejects unsupported aspect ratios / invalid SVG just as upstream does. Both ordinary chapter ReviewColumns and image-option reviewCount badges use the cache; the existing vector/text fallback remains when SVG is absent or invalid. No global ReadBookConfig or ChapterProvider reads were introduced.
- Added Android SVG cache/render regressions and updated reader/Activity contract tests for the live snapshot-to-Canvas call chain. Tests NOT EXECUTED; compilation and device rendering unverified. No CI/workflow/APK/server/original APK/data action.

## 1805 — Preserve upstream inline-image aspect ratio in the native Canvas reader (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `39d6c0713c84aac90799990f0cb0e9ee01f7e29b`。
- Compared the pinned `ImageColumn.draw`: standalone image lines fill their measured line bounds, but inline images use the measured column width to preserve the decoded bitmap's aspect ratio and center vertically; tall inline images may extend above/below the text line. The native reader previously stretched every bitmap to the full line rectangle.
- Added `LegadoPageImageGeometry` and routed Canvas image drawing through it. The image paint now follows the upstream `AppConfig.useAntiAlias` setting. Added Android regressions for wide/tall inline images, standalone image bounds and invalid dimensions.
- Tests NOT EXECUTED; compilation and device rendering unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1771 — Fail closed for HTML paragraph spans not drawn by the native Canvas host (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b1abd7ebfa226b5b726efc462d8bd754e7fb3e21`。
- Call-chain audit found StaticLayout honored HTML BulletSpan/QuoteSpan and other paragraph drawing spans, but the native column model retained only glyph columns; publishing those chapters silently omitted bullets, quote stripes and line backgrounds. The HTML producer now rejects unsupported non-standard LeadingMarginSpan, LineBackgroundSpan and unknown ReplacementSpan before creating a publishable native layout. Standard leading-margin geometry remains measured by StaticLayout; known image/button/horizontal-rule replacement spans retain their dedicated producers. The live coordinator therefore keeps these unsupported chapters on the established WebView fallback.
- Added Android regressions for unordered-list and blockquote HTML. Tests NOT EXECUTED; compilation and API 28/35 rendering remain unverified. This is a correctness guard, not a claim that native list/quote drawing is implemented. HighlightSpacing second-pass reflow, PILL/horizontal-padding geometry, metric-changing highlight styles, custom CSS, remaining HTML span drawing, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1760 — Render supported persistent Legado highlights in the native Canvas reader (SOURCE + REGRESSION SOURCES ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0443c22cca64aae2b93600c6ac490e630f40fa7b`。
- Extended the shared highlight markup snapshot to retain exact matcher-produced UTF-16 ranges. The native Activity maps title/body matches through the assembled chapter source/layout map before publishing the immutable page model.
- Added Canvas rendering for compatible highlight fills, text color/weight/italic/shadow, underline, strike, box and emphasis. Continuous fill/decor runs are grouped across adjacent measured columns; paragraph-indent columns remain excluded.
- Styles that change measured text metrics, reserve horizontal padding, or require custom font loading still use WebView fallback; custom CSS remains WebView-only. Added matcher-offset, source/layout mapping, unsupported-style gating and Activity/renderer contract regressions.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action. Remaining: full HighlightSpacing metrics/padding, custom font-provider parity, complete HTML span styles, double-page layout, remaining page animations and authorized end-to-end validation.

## 1757 — Keep the Canvas column renderer exhaustive for future typed column variants (SOURCE REVIEW UPDATED)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5a45cc53af1276729d4d17a40cd977189cd07d27`。
- Added an explicit no-op fallback for unrecognized measured column types so future typed column additions cannot make the native Canvas renderer fail Kotlin exhaustiveness checks or accidentally draw with an unrelated branch.
- Tests NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1684 — Migrate ReviewColumn Canvas renderer with immutable inputs (PHASE 3; SOURCE + REGRESSION UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fd64d648c1a7eaad81fd2c303f563bf87088f44c`。
- Added a concrete chapter-scoped ReviewColumn renderer using the immutable review metrics and measured column bounds. It ports upstream SVG bitmap destination sizing/placement, image-vs-text effective height, vector/path fallback and count text rendering, plus image-specific two-axis hit testing.
- SVG bitmap generation remains an explicit caller-supplied input from the captured style template; the renderer does not read ChapterProvider/ReadBook, global config, image caches, network, or database. Fallback drawing restores the caller's Paint style.
- Added regression coverage for immutable column count/text and text/image touch behavior. Static review corrected the image hit-test sample to the pinned baseline-relative touch band; tests remain NOT EXECUTED and compilation unverified. The renderer is not yet attached to upstream TextLine/TextPage construction; full page production remains open.
- WebView UI, original APK/data, workflows and CI unchanged. No Gradle/test/build/CI/APK/server action. Phase 3 remains open.
- Next: migrate TextLine's measured geometry/column ownership and connect this renderer without restoring global reader cursor dependencies.
