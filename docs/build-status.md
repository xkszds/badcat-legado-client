# 第二类专属编号 791｜将安全单注音 HTML ruby 迁入 Canvas（源码与回归已补，未运行）

- 活动简单单注音 ruby 经 HTML5 结构门禁、RubySpan/StaticLayout 测量、measured HTML column 接入 ReaderView Canvas；复杂结构与 ruby 专属 CSS 继续 WebView fallback。
- parser instrumentation 与 reader production-chain contract 已补；Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI NOT RUN，未构建 APK。

# 第二类专属编号 790｜收紧 CSS box shorthand 数值上限与 inline fail-closed（源码与回归已补，未运行）

- ReaderCssDocument projection 与 parser 将 box inset px/pt 数值统一限制为 4096；inline 上产生非零几何的 margin/padding shorthand 与四边 longhand fail-closed；全零 no-op 保留。
- profile→Canvas instrumentation 使用 shorthand，新增 4097px/pt 与 inline margin:4px 0 负例；Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/CI NOT RUN，未构建 APK。

# 第二类专属编号 789｜修复盒模型 longhand 零值标记声明顺序（源码与回归已补，未运行）

- margin/padding 的 left/top/bottom 六个 longhand 零值现在生成对应 no-op marker；后续非零同属性覆盖会清除 marker 和对应 shorthand marker。
- 新增 parser instrumentation 验证 marker 存在、覆盖清理和最终左 inset；CSS 几何与 UTF-16/source-layout map 不变。
- Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/CI NOT RUN；未构建 APK；旧阅读器与 WebView fallback 保留。

# 第二类专属编号 788｜修复 margin/padding shorthand 覆盖残留 longhand no-op 标记（源码与回归已补，未运行）

- margin/padding shorthand 分别清除对应四个 longhand no-op 标记，避免前置零值声明的 CssDefaultNoOpSpan 在后续非零 shorthand reset 后残留；几何值与 CSS 声明顺序不变。
- 新增 parser instrumentation，覆盖八个零值 longhand 后应用非零 margin/padding shorthand，断言不残留旧边级或 shorthand no-op marker。
- Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/CI NOT RUN；未构建 APK；旧阅读器与 WebView fallback 保留。

# 第二类专属编号 787｜迁移非零 margin/padding shorthand 到 Canvas（源码与回归已补，未运行）

- CSS projection 与 Spanned parser 接入 1–4 值非负 px/pt/zero shorthand，按 top/right/bottom/left 展开；保持 margin/padding 各自四边 reset 与后续 longhand 覆盖顺序。
- 左/右 inset 分别进入 LeadingMarginSpan 与 StaticLayout rightIndents；上/下 inset 进入现有首末行 LineHeightSpan。无 margin collapsing 等价声明，复杂/非法值继续 fail-closed。
- 新增 JVM projection、Parser instrumentation 与 measured Canvas producer 回归源码。Gradle/JUnit/Instrumentation/API28/API35/CI NOT RUN；旧阅读器与 WebView fallback 保留。

# 第二类专属编号 750｜恢复 Legado 九宫格偏好并修正进度比较空值收窄

- 日期：2026-12-28；基线 main：`b1196c27e1b7ac1cc3b16aca0f8cc2ca41f6afde`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 失败证据：Run 51835787244 的 reader JVM job 在 `:app:compileDebugKotlin` 报告 `LegadoPageReaderView.kt` 对九项 `AppConfig.clickAction*` 的引用未解析；Run 51835787167 同 SHA 报告 `ReaderProgressSyncPolicy.kt` 对 nullable `BookProgress` 的属性访问无法通过编译。
- 修复一：在本地 AppConfig 补齐 pinned 上游 `pageTouchClick` 和九个 `clickActionTL/TC/TR/ML/MC/MR/BL/BC/BR` 的读写属性，全部读写既有 DefaultSharedPreferences/PreferKey；默认值逐项对齐 pinned AppConfig（pageTouchClick=0，九项为 2/2/1/2/0/1/2/1/1）。这使 Canvas 九宫格点击配置真正读写用户原有偏好，而不是新增偏好空间。
- 修复二：将 nullable `BookProgress?` 显式收窄为非空 `progress` 局部变量，再按 pinned 比较顺序判断本地/远端章节索引和 UTF-16 位置；不改变比较语义。
- 上游核对：固定版本 `AppConfig.kt` 的九宫格默认值与 `pageTouchClick` 默认值已逐项对照；`BookProgress.kt` 确认字段为 `durChapterIndex` 与 `durChapterPos`。
- 验证：仅完成 GitHub 源码与历史 CI 日志静态核对；本次未运行 Gradle/JUnit/Android instrumentation/CI，未构建 APK。提交使用 `[skip ci]`，不触发验证；此前两个失败 run 仍是失败证据，不能把本修复记作已通过。
- 安全边界：未修改原始 APK/数据、未访问服务器、未修改 workflow、未触发或取消 CI。WebView fallback 和旧阅读器保留。


# 第二类专属编号 465｜Canvas 朗读高亮迁移为整段跟随

- 日期：2026-12-24；基线 main `a37b2d933d0deead77bb8605e374ea9fd58f3d87`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 旧阅读器功能缺口：WebView 的 `.reader-paragraph.read-aloud-active` 对整段应用背景高亮；固定上游 `TextPage.upPageAloudSpan()` 也按当前朗读 UTF-16 位置标记当前段落及其后续行。Canvas 旧实现只给命中朗读位置的单个 measured column 绘制蓝色矩形，段落其它行没有高亮，且视觉颜色与旧 renderer 的暖黄色段落背景不一致。
- 修复：Canvas 根据 `sourceLayoutMap` 映射后的 chapter layout UTF-16 位置，查找所属的 measured paragraph number；绘制该段落所有可见行的圆角暖黄色背景，跨分页/连续滚动均按同一 paragraph number 命中。双页模式按左右页分别绘制；章节没有有效 paragraph metadata 时保留原精确列回退；切章、提交新布局和停止朗读均清除段落身份。
- 上游对照：固定上游 `app/src/main/java/io/legado/app/ui/book/read/page/entities/TextPage.kt` 的 `upPageAloudSpan()` 以朗读位置定位段落并标记整段；Badcat 旧 WebView 使用 `ReaderCssDocument.kt` 的 `.read-aloud-active` 背景色。本修复只迁移阅读器朗读高亮视觉/段落范围，不改变 TTS 服务、朗读进度、自动跟随和上游分页契约。
- 回归：新增 JVM 测试覆盖朗读位置定位段落、段落跨页时所有行持续高亮、下一段不被误高亮及无效位置不伪造段落；扩展 Canvas reader source contract 锁定 Activity 映射接线、整段背景绘制和旧 CSS 颜色。
- 迁移边界：本项关闭 Canvas 与旧 WebView 在朗读高亮范围/颜色上的一项可复现差异；不代表朗读控制、DOM 注入、AdMark/净化、CSS/HTML 或特殊资源全量等价，不删除 WebView fallback。
- 状态：生产代码与回归源码、第二类索引、quick-start、任务登记及项目清单已同步；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 466。

## 第四类专属编号 2｜AdMark DEX callback contract 恢复

- 已只读核对原版 APK / DEX：adMark handler → 确认对话框 → AdMark report → CustomWebView.callHandler("onDeleteAd", JSON.stringify([markRule]))。
- API path adMark/issued / adMark/report 与 protobuf 字段已确认；新 app 尚未接入 JSBridge transport、report API、确认 UI 和页面 handler。
- 新增 JSON escaping 单测源码；静态审查完成，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。

## 第二类专属编号 452｜净化脚本使用真实章节 URL

- WebView synthetic base 只用于 loadDataWithBaseURL；Badcat purification adapter 使用 documentVersion 对应的真实 currentChapterUrl，和 Canvas fallback gate 的策略一致。
- 新增 source URL 捕获/adapter 调用 contract test；静态审查完成，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。

## 第二类专属编号 451｜清理朗读高亮中的已退役 renderer 注释

- `applyReadAloudHighlight()` 的实际 owner 是原生 Canvas；删除“optional paragraph renderer”陈旧描述，并在 Activity 源码契约中锁定该术语不得复现。
- 仅注释与契约测试变更；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。

## 第二类专属编号 450｜Canvas 段落锚点注释校正

- 将 `NativeReaderParagraphAnchor` 的过时“optional paragraph-list renderer”描述改为 Canvas 视口/书签锚点；核对 `SourceChapterActivity.nativeParagraphViewportSnapshot()` 与现有 JVM 回归，生产行为不变。
- 仅 KDoc 与状态文档变更；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。

## 第二类专属编号 448–449｜净化 fallback 与 Canvas 链接

- 448：活动的 Badcat DOM 注入脚本会使该 HTTP(S) 章节保留 WebView fallback；原 onPageFinished adapter 执行脚本，不让 Canvas 静默跳过净化。
- 449：Canvas 解析相对链接，匹配目录章节时 app 内跳章；外部 HTTP(S) 通过 ACTION_VIEW；非 web/凭据 URL 拒绝；本章 fragment 暂不支持。
- 新增纯 JVM policy/link resolver tests 和 Activity 接线契约；静态审查完成，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。

## 第二类专属编号 447｜按显示开关过滤图片尺寸请求

- title image 仅在 showTitle && showTitleImage 时进入 image-size resolver；正文图仅在 enableImage 时进入，隐藏资源不再触发 pinned ImageProvider cache/download。
- 修正 resolver 对 uncached image cache/download 行为的错误注释；新增可见资源过滤单测与 Activity 接线契约。
- 静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

## 第二类专属编号 446｜生命周期契约测试函数体切片修正

- 修正 loadChapterAt 测试切片：从参数声明结束处提取函数体，再校验入口生命周期 guard 和 worker/completion 回调。
- 仅测试源码与状态文档；静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。

## 第二类专属编号 445｜回归测试 substring API 修正

- 修正章节加载生命周期契约测试的 String substring API 用法，避免将 Int 错传为 substringAfter 的 missingDelimiterValue。
- 仅测试源码与状态文档；静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。

## 第二类专属编号 444｜异步章节加载完成回调销毁门禁

- loadChapterAt 入口、stale worker callback 与最终 mainHandler completion 增加 Activity/host/request generation fence；销毁后不再回调 onLoaded(null)。
- 新增 readAloudChapterLoadCompletionDoesNotCallbackAfterShutdown 源码契约；静态审查完成，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。

## 第二类专属编号 443｜朗读与进度排队回调生命周期门禁

- 朗读 chapter/visible 请求与执行回调、sync/highlight/clear/status UI 回调增加 Activity finishing/destroyed 门禁；SeekBar 的 legacy WebView scroll post 增加章节身份和 WebView URL 校验。
- 新增 readAloudAndSeekCallbacksAreFencedAfterActivityShutdown 源码契约。静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

## 第二类专属编号 442｜HighlightSpacing metric-style 行高/基线一致性

- 对齐 pinned HighlightSpacing：所有 changesTextMetrics run（含 letterSpacing-only）均捕获 per-UTF16 ascent/descent，供 ZhLayout/StaticLayout 逐行计算 lineHeight 与 baseline。
- 更新 coordinator contract 与 Android instrumentation 回归源码；静态审查完成，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。

## 第二类专属编号 441｜Activity finishing 阶段保留最后一次 DOM 视口持久化

- 收窄任务 440 的 viewport evaluateJavascript callback 生命周期门禁：Activity finishing 但未 destroyed 时仍完成 onPause 发起的最后一次 anchor/offset SharedPreferences 持久化；destroyed/未初始化时退出。
- 更新源码契约；静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

## 第二类专属编号 440｜延迟 WebView 回调的销毁生命周期门禁

- 为 WebViewClient 页面完成回调、DOM 视口/书签/朗读/fallback evaluateJavascript 回调及滚动/音量 post 任务增加 Activity finishing/destroyed 门禁，阻止销毁后继续访问 WebView 或更新 UI/进度。
- 新增源码契约回归；静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

## 第二类专属编号 439｜WebView fallback 延迟实例化

- 常规 Canvas 初始化不再构造 WebView；仅 fallback/旧 DOM 书签恢复需要时创建并加载 HTML。保留原 WebViewClient、净化回调和 DOM anchor 恢复。
- 补齐 lazy WebView 生命周期、主题/进度/seek/书签访问保护及 Canvas 音量翻页；新增源码契约测试。
- 静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

## 第二类专属编号 438｜退役实验 RecyclerView 段落 renderer

- SourceChapterActivity 删除独立段落 RecyclerView、adapter 状态及不可达的进度/书签/朗读/视口分支；历史偏好仍映射 Canvas scrollPageAnim。
- 删除仅供该 renderer 使用的 adapter、row/position/compatibility helpers 与测试；更新 Activity 契约测试。WebView 按需 fallback、旧 DOM 书签兼容和净化回调保留。
- 静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

## 第二类专属编号 437｜CSS profile → HTML column 端到端 instrumentation

- 增加真实 profile selector 经 ReaderCssDocument native projection、parser additionalCss、HTML StaticLayout 到最终 LegadoPageHtmlColumn 的回归，验证 wordSpacingPx/fontFeatureSettings 与 source map。
- 仅测试变更；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

## 第二类专属编号 436｜HTML parser Kotlin 正则转义修正

- 修正 HTML closing-tag/attribute 三处普通 Kotlin 字符串正则，恢复双反斜杠；保留新 OpenType raw regex 单反斜杠。新增源码契约。
- 静态逐行审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

## 第二类专属编号 435｜原生 CSS font-feature-settings

- profile/native CSS allowlist 与现有 CssFontFeatureSpan 接通安全子集 OpenType tags；measure/draw 统一 apply，normal reset 一致；非法/重复/超界值 fail-closed。
- 新增 projection 单测与 parser instrumentation；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

## 第二类专属编号 434｜原生 CSS word-spacing

- CSS profile 的 word-spacing 现在进入 native allowlist，并由 MetricAffectingSpan 在测量/绘制阶段写入 TextPaint；支持 bounded px/pt/em/normal，非法值仍 fail-closed。
- 新增 ReaderCssDocument 单测和 HTML parser instrumentation；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

## 第二类专属编号 433｜旧书签恢复后立即缓存 Canvas 视口锚点

- DOM viewport snapshot callback 先写入 Activity pending anchor，再持久化；WebView onPageFinished/旧 scrollY 书签恢复后立即保存当前位置，防止重排抢在异步 preferences 写入前丢锚点。
- 扩展 Activity 契约；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

## 第二类专属编号 432｜书签锚点迁移与旧 scrollY 兼容

- WebView 书签保存时按当前文档 URL/version 持久化 paragraph ID 与 viewport offset；Canvas 跳转优先映射 source UTF-16，缺少锚点的历史 scrollY 书签按需回退 WebView，避免误当页码。
- 扩展书签保存/跳转 Activity 契约；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

## 第二类专属编号 431｜Canvas 恢复旧 WebView 视口锚点

- Canvas 首次接管章节时，若无原生 UTF-16 位置，按当前章节将旧 WebView paragraph ID 映射为 source UTF-16；连续滚动恢复同时传入旧 viewport pixel offset。
- Activity 接线契约与 paragraph ID 起点断言已补；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView fallback 保留。

## 第二类专属编号 430｜实验段落模式迁入 Canvas 连续滚动

- 历史 paragraph preference 现在覆盖有效 PageAnim 为原生 Canvas `scrollPageAnim`；不再激活独立 RecyclerView renderer。原生不支持章节仍走按需 WebView fallback。
- 更新设置文案并保留旧 preference key；扩展 Activity 源码契约。仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。

## 第二类专属编号 429｜Canvas 布局与 fallback 章节身份精确快照

- Canvas 布局请求 current predicate、已发布布局身份和待恢复 fallback viewport 使用正文/标题 String、正文块 List 精确比较，移除 chapter identity hash 检查。
- 扩展 Activity 源码契约；GitHub 源码静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。旧 WebView fallback 保留。

## 第二类专属编号 428｜段落 renderer 章节身份精确快照

- DOM 锚点回调、段落进度 post、视口恢复 post 与布局提交身份统一比较正文 String 和图片锚点 List 的不可变快照，移除 hashCode 身份判定。
- 扩展两条 Activity 源码契约；GitHub 源码静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。旧 WebView fallback 保留。

## 第二类专属编号 427｜段落 renderer 排队回调绑定完整章节与布局身份

- DOM 锚点异步回调、段落进度 post 与视口恢复 post 校验 source/book/chapter/stable index/text/image-anchor 身份及当前段落布局元数据，阻止旧章节任务跨布局执行。
- 新增两条 Activity 源码契约；GitHub 源码静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。旧 WebView fallback 保留。

## 第二类专属编号 426｜WebView fallback 异步视口恢复当前 URL 门禁

- 书签/滚动 post 与段落 viewport JS 完成回调增加回调 URL + 当前 WebView URL 双重身份校验；旧文档不得向新文档恢复滚动、清理 pending anchor 或更新进度。
- 新增两条 Activity 源码契约；GitHub 源码静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。旧 WebView fallback 保留。

## 第四类专属编号 1｜WebView 净化注入异步回调不得覆盖后续文档设置

- 净化注入适配器按 WebView 跟踪 generation、page URL 与首次注入前 JavaScript 状态；仅最新且 URL 匹配的回调可恢复设置，连续注入和无注入页面均纳入状态接管。
- 新增纯 JVM 生命周期回归；仅 GitHub 源码静态复核，Gradle/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK。旧 WebView fallback 保留。

## 第二类专属编号 425｜WebView 页面完成回调的延迟段落模式应用增加文档身份门禁

- `onPageFinished()` 入口捕获 document version；延迟 post 执行进度更新/段落模式切换前，重新校验版本、回调 URL 和 WebView 当前 URL，防止旧文档回调污染新章节。
- 新增 Activity 源码契约；源码静态审查，Gradle/JUnit/Android instrumentation/API28/35/CI 未运行，未构建 APK。旧 WebView fallback 保留。

## 第二类专属编号 419｜朗读高亮状态与 Canvas/段落 renderer 解耦

- Canvas/段落 renderer 的朗读高亮设置与清理不再依赖隐藏 WebView 初始化和旧 DOM document version；公共入口保留会话、章节、正文和 speech-generation 校验，WebView-only gate 仅留在 DOM fallback。
- 新增 Activity 源码契约回归；未运行 Gradle/JUnit/Android instrumentation/API28/35/CI，未构建 APK。旧 WebView fallback 继续保留。

## 第二类专属编号 1921｜unsupportedReason 纳入原生页面发布门禁

- 修复 1919 的最后一段调用链：Coordinator.Result.isPublishable 现在要求 unsupportedReason == null；否则 SourceBookActivity 的现有 publishability guard 拒绝 Canvas 发布，保留 WebView 正文。
- 新增 coordinator-to-Activity JVM 契约，锁定 unsupportedReason 门禁和实际调用点。未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI。

## 第二类原生阅读器增量（记录 1919）｜用户 CSS 与混合/纯文本章节的 fail-closed 边界

- 原生 HTML Spanned CSS 只覆盖 <usehtml> block；如果同一章节还含普通 TEXT block，ZhLayout 分支不消费 additionalCss。现在在 body producer 入口检测并返回 unsupported block，整个章节保留 WebView，而不是悄悄发布部分应用了 CSS 的 Canvas 页面。
- 同时将块级 inset 的首/末行 LineHeightSpan 判定改为行区间与 span 区间相交，避免 span 起止点位于换行行内时漏掉首/末行间距。
- 新增混合 TEXT + <usehtml> profile 回退 Android 回归；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI。

## 第二类原生阅读器增量（2026-12-23，记录 1918）

- 用户 CSS 原生 HTML 分支新增六种块级 inset：margin-left/padding-left 与 margin-top/padding-top/margin-bottom/padding-bottom，分别测量为逐行左缩进和首末行垂直空间；有界 px/pt/0，非块元素和未建模属性 fail-closed。
- 新增 profile/parser/layout 回归源码；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI。mixed/plain text user CSS 仍未支持。

## 第二类原生阅读器增量（2026-12-23，记录 1915）

- 修复本地 EPUB/MOBI 图片“只读尺寸测量成功但实际图片未缓存”的链路断点：reader suspend bitmap resolver 在 IO 回退时先走 pinned ImageProvider.cacheImage，再解码 ImageProvider.getImage；缓存异常保留错误位图回退、取消异常继续传播；PDF 保持有界 PdfRenderer 直接渲染。
- 新增 JVM 源码契约；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI。未构建 APK、未访问服务器、未改 workflow。

## 第二类原生阅读器增量（2026-12-23，记录 1914）

- PDF 页码图片在原生 Canvas 阅读器中改为 PdfRenderer 直接渲染至按测量列尺寸创建的有界 Bitmap，不再经 BookHelp 持久图片缓存和整页 JPEG 中转；Bitmap 所有权转交阅读器 LRU，取消/过期请求释放未交付结果；非 PDF 图片流程不变。
- 新增 JVM 源码契约；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI。未构建 APK、未访问服务器、未改 workflow。

## 第二类原生阅读器增量（2026-12-23，记录 1913）

- 阅读器工具菜单新增朗读控制入口，复用现有前台 TTS 播放服务与同一 reader session；支持从当前 UTF-16 progress 启动、暂停/继续、段落/章节跳转、停止和朗读跟随开关。
- 新增 Activity-to-facade JVM 源码契约；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI。未构建 APK、未访问服务器、未改 workflow。

## 第二类原生阅读器增量（2026-12-23，记录 1912）

- 原生 Canvas 选区增加可见起止端点柄；拖动端点时映射到最近的实测文本列，精确收缩/扩展起止范围，边界不能交叉或切断补充平面字符，继续沿用章节 UTF-16 layout offset。
- 新增 JVM 端点范围回归源码；尚未运行 Gradle/JUnit/Android instrumentation/API 28/35 或 CI。未改 workflow、未构建 APK、未访问服务器。

## 第二类原生阅读器增量（2026-12-23，记录 1911）

- 原生 Canvas 阅读页现支持长按选中测量文本/HTML 列，并可拖动扩展跨词/跨行选区，选区使用既有 UTF-16 layout offset，绘制选区背景并提供复制操作；滑动超过 touch slop 取消长按，保持翻页/滚动手势优先。
- 新增 selection model JVM 回归源码；尚未运行测试、编译、API 28/35 或 CI。该项仅补齐文本选取/复制，不代表完整选择句段、拖拽手柄或高亮编辑能力全部完成。

## 第二类原生阅读器增量（2026-12-23，记录 1910）

- 最终章节发布边界现会冻结所有页面行与测量列，防止外部保留的行引用在 Canvas 发布后改变页面几何；测量/高亮/双页组合阶段仍保留 builder 可变性。
- 已新增 JVM 回归源码；当前提交未运行 Gradle/JUnit/Android instrumentation/CI。API 28/35 reader 专项验收仍 NOT VERIFIED。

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

## 2026-12-21 — Pure-JS JsSourceEngine root BookSource identity correction (record 335)

- Pinned upstream binds the pure-JS root `source/sourceApi` to the actual BookSource. The local adapter had incorrectly reused its separate navigation-bound BaseSource for those root variables.
- Restored the BookSource root identity while retaining the navigation view for `java.getSource()` and Jsoup helpers. Added a regression with distinct source/navigation objects and explicit BookSource identity/mainJs assertions.
- Source and regression authored; NOT RUN. No Gradle/JUnit/compile/CI/APK/device validation. Production nested AJAX/WebView remains gated; PoC-3 remains NOT APPROVED.

## 2026-12-21 — Retire per-evaluation Rhino source callbacks and navigation state (record 333)

- `RhinoSourceLoginExtensions` is retained per source, while its source-bound BaseSource wrappers may also be retained by persistent JS globals. The previous implementation captured each invocation's Job, HTTP bridge, Jsoup/nested-AJAX callbacks and evaluator closures in those long-lived objects; closing the HTTP bridge alone did not retire those references.
- Added shared `SourceNavigationRuntimeState`; runtime-created wrappers dynamically resolve navigation context and host callbacks through that state. The Rhino evaluation `finally` path closes the bridge and clears the callbacks/context, so an older JS-retained wrapper no longer retains the completed invocation's Job/transport closures; its nested-host entrypoints become unavailable/fail-closed while pinned source identity remains intact. Also removed the unused per-source `javaExtensions` map, which had no read sites and unnecessarily kept each evaluation's `RhinoSafeSourceJavaExtensions`/`javaBridge` and closed-transport closures strongly reachable.
- Added `SourceLoginSessionTest.retainedSourceWrapperRetiresInvocationCallbacksAndNavigationContext`. Authored, NOT RUN. Static/non-runtime WebView wrappers retain their existing fixed-context behavior. PoC-3 remains NOT APPROVED and production nested AJAX/WebView remains disabled.

## 2026-12-21 — Atomic verification cancellation/UI callback handoff (record 332)

- Cancellation now publishes its terminal result and detaches the registered UI close callback while holding the same attempt lock used by late attachment and cleanup. Only after callback capture does it unpark the waiting thread and invoke UI closure. This prevents a woken waiter from clearing the attempt/callback before the Activity or WebView UI is closed.
- Added a 64-iteration waiter-cleanup race regression. Authored, NOT RUN. Together with record 331 this covers source-level cancellation/late-attachment ordering, not full Android Activity/WebView lifecycle. PoC-3 remains NOT APPROVED.

## 2026-12-21 — Verification UI late-attachment cancellation race (record 331)

- `SourceVerificationHelp.attachVerificationUi` now checks, under the attempt lock, both that the attempt is still the current map entry and that no result/terminal cancellation has been recorded. A late Activity attachment is rejected, allowing the existing Activity owner to finish instead of binding UI to an already-ended request.
- Added a regression for cancellation-before-attach. The test is authored but NOT RUN. This closes only the late-attachment race; Activity/WebView end-to-end lifecycle and PoC-3 remain unverified/unapproved.

## 2026-12-21 — Complete source-sensitive BaseSource receiver scan (record 328; regression authored, not run)

- Added wrapper receiver overrides for deprecated content-to-file download, ZIP/RAR/7z string and byte extraction, `queryBase64TTF` and both `queryTTF` overloads. These were found by scanning every `JsExtensions` source/context/batch-context call site after record 327.
- Added reflection contract coverage for the source-sensitive wrapper override set. NOT RUN.
## 2026-12-21 — Source-bound BaseSource receiver dispatch correction (record 327; regression authored, not run)

- Fixed Kotlin interface-delegation receiver loss in `SourceNavigationBoundBaseSource`: source-sensitive pinned defaults now execute on the wrapper, not the original BookSource, preserving `getSource()`, navigation context and nested host discovery. This includes AJAX/batch/connect, WebView/browser/verification, login/header JS, download/cache, `cacheContent`, and source navigation; Jsoup fallback uses the wrapper's pinned default methods.
- Retained original BookSource identity for source-type classification, shared-global state keys and CryptoScope ownership. Added regression coverage through the public `bound.ajax(url, timeout)` API and `evalJS` source identity. Production nested host remains gated.
- NOT RUN: no Gradle/JUnit/compile/CI/APK/device validation.
## 2026-12-21 — Real BaseSource / BookSource / JsExtensions closure review (record 326; regression authored, not run)

- Compared local `BaseSource.kt` byte-for-byte with pinned upstream: identical. `BookSource.kt` matches pinned runtime fields/behavior; only the upstream's unused `AudioPlay` import is absent locally.
- Local `JsExtensions.kt` retains the full pinned interface/default-method ABI, with only the source-aware nested AJAX/call-timeout host seam added. The actual source object path is `BookSource : BaseSource : JsExtensions`; `RhinoSafeSourceJavaExtensions : JsEncodeUtils` is a separate restricted helper facade, not a substitute for the source object.
- `SourceLoginSession` decodes the validated source raw JSON into the actual app-runtime BookSource and exposes the navigation-bound BaseSource view separately. `BatchContentContext?` is typed end-to-end at the host/session seam.
- Added a regression test for those runtime model identities. NOT RUN. This does not pass PoC-3: service-behavior discrepancies and gate evidence remain open. No Gradle/JUnit/compile/CI/APK/device validation.
## 2026-12-21 — Pure-JS root BookSource identity correction (record 325; source/regression authored, not run)

- Pinned `JsSourceEngine.buildScope` binds `java=this`, `source=source` and `sourceApi=source`, where `source` is the retained upstream `BookSource`; its separate `sourceBinding: BaseSource` is used by `getSource()` and delegated Jsoup/navigation helpers.
- The Badcat runtime now keeps the navigation-bound BaseSource for helper dispatch and nested AnalyzeUrl/login scopes, but binds the actual retained pinned BookSource to root `source/sourceApi` for pure-JS sources. Ordinary source root bindings remain the active BaseSource view.
- Added regression source for shared source/sourceApi identity and the pinned BookSource mainJs property. Tests/compile/CI/APK/device validation NOT RUN. This does not close the full BaseSource/JsExtensions ABI or authorize production nested AJAX/WebView.

## 2026-12-21 — Third-category runtime update (record 295; source/tests authored, not run)

- Production BadcatSourceHttpGatewayFactory now wires the nested java.ajax host callback. AnalyzeUrl-mode embedded URL templates and URL-option js/bodyJs execute in the active Rhino source scope; the HTTP transport alone crosses the suspend bridge and acquires the source rate limiter once.
- A real factory regression covers nested java.ajax + embedded URL + URL-js + bodyJs ordering. Direct adapter use without the host callback remains fail-closed. HTTP non-2xx returns the pinned StrResponse body.
- NOT VERIFIED: no Gradle/JUnit/compile/CI/emulator/APK run. PoC-3 remains NOT APPROVED pending authorized first-layer validation.

## 原生 Canvas 阅读器当前状态（2026-12-21；源码已接通，验证未完成）

- 第二类阅读器的真实调用链已从章节正文与固定阅读会话进入 `LegadoPageReaderLayoutCoordinator`，生成带章节页索引、UTF-16/source-layout 映射的测量页，并由 `LegadoPageReaderView` 负责 Canvas 绘制、翻页、连续滚动、仿真卷页及阅读进度/朗读位置同步；双页组合器已接入页面模型。
- 图片请求使用书籍/书源上下文、请求代次和 View 生命周期管理；HTML Spanned 路径已接入外部样式表、字体资源、伪元素内容/计数器及绝对单位 `text-indent`。第二类记录 1892–1901 已补齐图片回退、HTML 图片输入、CSS 计数器和 text-indent 投影等具体差异。
- 这不等于完整 Legado 阅读器逐项等价：不支持的 HTML/CSS/布局盒语义仍必须 fail-closed 到既有 WebView；完整 HighlightSpacing/HTML span/ZhLayout 上游边界及真实 EPUB/PDF/MOBI 文件覆盖仍需继续逐项核对。
- 记录 1892–1901 对应的测试源码并不代表验证通过。当前未确认本轮 Gradle/JUnit、Android 编译、API 28/35、真实章节 E2E、CI 或 APK 结果；不得据此宣称已验收或可发布。

- Record 1903 ports the missing pinned `HighlightSpacing.Insets.after` behavior for an image before a highlighted run: the following measured columns move without resizing the image, and overflow/unknown column variants fail closed to WebView. Android regressions added; NOT RUN.

## Chapter redirect destination cycle guard (2026-11-17)

- Integrated the redirect-destination regression into the active implementation without replacing its current cache, script-runtime, or existing chapter tests.
- The service records the post-redirect URL identity before parsing the next-page URL; a next link back to that destination must return a typed parse failure after one HTTP request.
- The standalone branch was based on an older file snapshot; its complete source/test/docs blobs must not overwrite newer active-branch implementations.

## Pagination URL identity hardening (2026-11-16)

- Added a shared pagination identity helper that strips URL fragments before loop detection. TOC pending-page deduplication also compares fragment-free identities.
- Added chapter and TOC regressions where only the fragment changes between the redirect's final URL and the next-page link; both must fail with a typed parse error after exactly one request.
- Implementation commits: `47f8cd3f4ee2` (identity helper), `df60dbfe3ef8` (chapter service), `1888f0d52d2b` (TOC service). Regression test commits: `35de54fad493` (chapter) and `bbd49679b375` (TOC).
- Run [#43828525378](https://github.com/xkszds/badcat-legado-client/actions/runs/43828525378) for `bbd49679b375` passed contract tests, bounded Rhino host tests, and Android Debug APK assembly; artifact upload completed. Artifact: 4,723,309 bytes, SHA-256 `42c7da1a07078276f7e045a756e44e825e6a1875d28a3aea6b4db35fdb1de42e`. GitHub Actions was still in post-job cleanup at last poll.
- Run [#43828479790](https://github.com/xkszds/badcat-legado-client/actions/runs/43828479790) for the TOC implementation also completed successfully; artifact 4,723,305 bytes, SHA-256 `60bfe6db723d95774ce428db9121d23bdfc2f36bf84fb907a14022a5178fbc0b`.
- This validates the automated contract suite and APK assembly, not real-device installation/runtime, full Legado compatibility, original Badcat UI parity or original purification parity.

## Latest implementation update (2026-11-16)

- Corrected chapter-content pagination page accounting: redirect request aliases and final URLs are tracked for cycle detection, while the safety limit counts only successfully parsed content pages. The implementation already uses a separate `pageCount`; this update adds a regression fixture proving two pages that each redirect still fit a two-page limit.
- Regression test commit: `825c2d5aae8b`; GitHub Actions run [#43827758043](https://github.com/xkszds/badcat-legado-client/actions/runs/43827758043) completed successfully, including contract tests, bounded Rhino host tests, Android Debug APK assembly and artifact upload.
- Artifact: `badcat-legado-debug`, 4,722,660 bytes, SHA-256 `111d6605081ad2e472438b0f092ea6da258417c3cb8e528464f754bdc96c56e9`.
- The initial test commit `01b5e2c74597` failed because the expected test string encoded newline characters incorrectly; the assertion was corrected in `825c2d5aae8b`. A follow-up diagnostic assertion commit `86b152506bdc` also passed CI (run [#43827995701](https://github.com/xkszds/badcat-legado-client/actions/runs/43827995701)); its artifact is 4,722,658 bytes, SHA-256 `ecf62f2e3c7f90727cd317ee4da0b8bd02670ac346b1ea11e2e6a23b1864bea6`.
- The documentation commits were also built successfully: run [#43828065748](https://github.com/xkszds/badcat-legado-client/actions/runs/43828065748) for `0f4e49fe74e1` (4,722,655 bytes; SHA-256 `81fad054258b16727d840fc96e325b0d7963eb191840bb1e9cdf57df40968499`) and run [#43828086379](https://github.com/xkszds/badcat-legado-client/actions/runs/43828086379) for `46369d43a5c5` (4,722,657 bytes; SHA-256 `9b5000591af0e3ba19275029282849f5d75f9d14e6f4a02f496bd46de5f1d137`). Both completed successfully.
- This validates automated contract tests and APK assembly only. Physical-device installation/runtime, complete Legado compatibility, original Badcat UI parity and original purification parity remain unverified.

## Latest implementation update (2026-11-16)

- Chapter-content pagination now records each successful HTTP response's final redirect URL as a visited pagination identity. A subsequent next-page link targeting that canonical URL is rejected as a cycle before issuing a duplicate request.
- Added a regression fixture where the chapter request redirects to `/canonical-chapter` and the parsed next-page link points back to that final URL; the expected behavior is a typed `PARSE` failure after exactly one HTTP request.
- Implementation commit: `6fd9cae85d8f`; regression test commit: `8f8d51e9b823`.
- GitHub Actions runs #43826998580 and #43827018055 both completed contract tests and Android Debug APK assembly and uploaded `badcat-legado-debug` artifacts. At the last poll, both jobs were still in post-job cleanup, with no failed steps reported.
- Run #43827018055 artifact: 4,722,555 bytes, SHA-256 `a7cef2a8ccb206dd9fe7f80773c8843058103b86c9d8461404bf01354e06c6ca`.
- This confirms CI contract tests and APK assembly only. It does not confirm installation, runtime behavior on a physical device, full Legado rule compatibility, original Badcat UI parity, or original Badcat purification parity.


## Latest implementation update (2026-11-15)

- Hardened Legado book-source JSON import and local persistence: strict UTF-8 decoding, a 5 MiB limit measured in encoded bytes, chunked document reads, and matching bounds on local catalog reads/writes. Added regression coverage for malformed UTF-8, multibyte Chinese input and oversize documents.
- CI passed with Debug APK artifacts for commits `818047a7`, `1e4a660a` and `32604f47`. Runs for `c17501f6`, `cf85c715` and `cd227524` have also produced Debug APK artifacts; their GitHub Actions cleanup steps were still running at last inspection.
- Extended the CSS extraction subset with `@ownText` and `@tag`, with regression tests authored in commits `c41b6d55` and `b15c95a4`. Those newest selector changes still require CI confirmation.
- These are source-level and CI build checks only. No real device install/acceptance, full Legado AnalyzeRule runtime, original Badcat UI restoration, or original Badcat purification parity is claimed.

## Latest CI diagnosis (2026-11-15)

- Inspected the failed GitHub Actions job logs for run `43705149699`. The job failed during `android-actions/setup-android@v3`: that action invoked `sdkmanager tools`, and the current Android SDK repository reports `Failed to find package 'tools'`. The Gradle setup, contract tests, Rhino artifact preflight and APK assembly were all skipped; this run says nothing yet about whether the Rhino JAR is present.
- Replaced the deprecated Android SDK setup action with explicit configuration of the Android SDK preinstalled on the GitHub-hosted runner, locating its command-line tools and adding platform-tools to `PATH`; SDK platform/build-tools installation now uses `sdkmanager --sdk_root` directly.
- This is a CI setup correction only. The new workflow commit must run before the next failure point can be diagnosed. No APK has been built or uploaded.
## Latest implementation update (2026-11-15)

- Hardened the existing GitHub Actions Android build workflow with an explicit preflight for the pinned Legado HtmlUnit/Rhino fork JAR. It checks the expected path and 1,900,654-byte size, then verifies the Git blob SHA-1 (`d240cdd66f5269ed33da53cde7e4e690cee6e162`) with `git hash-object`. This is deliberately identified as a Git blob SHA-1, not a SHA-256.
- The workflow file exists and is configured for pushes/PRs to `main` plus manual dispatch. The latest queried commit still has no associated workflow run or status checks; adding the preflight does not itself run CI.
- The expected JAR remains absent from the repository. No successful Gradle build, device validation or APK is confirmed.
## Latest implementation update (2026-11-15)

- Extended the development reader's book-level bookmark picker with a per-book management action: select a bookmarked chapter, then open its saved position or delete that chapter's bookmark. Deletion removes only the selected source/book/chapter key; the automatic last-read position and other chapter bookmarks remain intact.
- The manager is derived from the currently loaded TOC and existing single-bookmark-per-chapter storage. It is not a full multi-anchor bookmark database and does not reproduce the original Badcat bookmark screen.
- Verified the edit paths by source inspection only. No Gradle compilation, automated tests, device validation, CI result or APK generation is confirmed.
## Latest implementation update (2026-11-15)

- Added a book-level bookmark picker to the development reader's TOC screen. It lists chapters that have saved per-chapter bookmarks; selecting one opens that chapter and restores its explicit bookmark offset after content is laid out.
- The feature reuses the existing source/book/chapter-isolated bookmark keys. It remains a single bookmark per chapter and does not provide text anchors, bookmark editing, or the original Badcat bookmark UI.
- This change is code-reviewed by source inspection only. No Gradle compilation, automated test run, device validation, CI result, or APK generation is confirmed.
## Latest implementation update (2026-11-15)

- Added per-chapter bookmarks to the development reader. A user can save the current vertical reading offset and jump back to that bookmark; bookmark keys are isolated by source ID, book URL and chapter URL, so different books and chapters do not overwrite one another. The existing automatic last-read scroll position remains separate from the explicit bookmark.
- This is a single saved bookmark per chapter in the prototype ScrollView, not a multi-bookmark manager, text-anchor bookmark or original Badcat bookmark UI. No Gradle compilation, automated tests, device validation or APK generation is confirmed.

## Latest implementation update (2026-11-15)

- Added persistent reader display settings to the development reader: line spacing can be adjusted from 1.0× to 2.0×, and the background can cycle between white/day, warm sepia and dark themes. Text size, line spacing and theme are stored in the existing reader preferences and reapplied when the reader opens.
- These controls style only the prototype TextView/ScrollView reader. They do not reproduce Badcat's original reader settings panel, system brightness control, page-turn gestures, or per-book profiles. No Gradle compilation, tests, device validation or APK generation is confirmed.

## Latest implementation update (2026-11-15)

- Added per-chapter reading-position persistence to the development reader. The current ScrollView offset is saved when leaving the reader and before chapter navigation; each position is keyed by source ID, book URL and chapter URL using URL-safe Base64, then restored after the newly loaded chapter has been laid out. Switching chapters therefore restores that chapter's own last position rather than reusing the previous chapter's offset.
- This is scroll-position restoration for the current TextView/ScrollView prototype only. It does not provide paragraph anchors, pagination/page-turn gestures, background/line-spacing/brightness controls, or the original Badcat reading UI. No compilation, tests, device validation or APK generation is confirmed.

## Latest implementation update (2026-11-15)

- Extended the development reader with TOC-based previous/next chapter navigation, persistent last-read chapter URL, a book-detail `继续上次阅读` entry, and adjustable 14–32sp text size persisted across sessions. Progress keys use URL-safe Base64 of the source ID and book URL to avoid ordinary hash collisions. Chapter navigation is only available when the current chapter URL matches an entry in the fetched TOC.
- The reader still uses a plain selectable `TextView` in a `ScrollView`; it does not yet preserve intra-chapter scroll position, implement swipe/page-turn gestures, or match Badcat's original reading UI. Reading progress is chapter-level only.
- Changes are source edits only. No Gradle compilation, automated test run, device validation, or APK generation is confirmed.

- Extended the development search flow: search result rows now open `SourceBookActivity`, which requests book detail and TOC through `ReadingEngine`; selecting a chapter opens `SourceChapterActivity`, which fetches and displays chapter text. Both activities are registered as non-exported. This is an end-to-end UI path for the currently supported engine subset, not the original Badcat UI or a complete Legado reader.
- The reader currently displays extracted text only; paging/next-chapter navigation, typography controls, bookmarks, offline caching and the original reading gestures are not implemented. `chapterContent()` currently passes a URL-only chapter descriptor, so source-specific title fallback is handled in the UI.
- No live source fixture, Gradle build/test, CI/device validation or APK is confirmed.

- Added `SourceSearchActivity`, a minimal development search workflow: it loads enabled imported sources with a configured `searchUrl`, lets the user select a source and enter a keyword, invokes `ReadingEngine.search()` on a worker thread, and displays candidate metadata or typed errors. Registered it in the manifest and added a launcher-shell entry. This is not the original Badcat search UI.
- Declared `kotlinx-coroutines-android` directly in the app module because the Android host screens use coroutine APIs; the engine search call itself is run off the UI thread.
- Scope remains deliberately bounded: CSS parser subset and limited URL template evaluation only. Sources depending on unsupported `@js`, advanced Legado rules, or missing selector definitions may fail. No live source fixture, Gradle build, test execution, CI/device validation or APK is confirmed.

- Added a minimal `SourceSearchActivity` that loads enabled imported sources with a nonblank `searchUrl`, lets the user choose a source and enter a keyword, calls `ReadingEngine.search()` off the UI thread, and displays parsed candidate metadata/errors. Added a launcher-shell entry and manifest registration. This is a development validation screen, not the original Badcat search UI.
- Search remains limited to the implemented CSS parser and bounded URL-template path. Sources requiring unsupported `@js`, advanced Legado rules, or missing rule definitions will not work as in full Legado. No live source fixture, network test, Gradle build, device validation or APK is confirmed.

- Added `BadcatReadingEngineFactory` as the Android composition root: it creates one durable `FileBookSourceCatalog`, `BookSourceSearchUrlResolver`, a shared per-source-aware gateway, and the search/detail/TOC/chapter-content services behind `SourceReadingEngine`. Chapter-text purification remains an explicit injection and defaults to identity until Badcat's real rules are ported.
- `MainActivity` now constructs this engine graph at launch without changing the temporary screen layout or claiming the original Badcat UI has been restored. The factory exposes its catalog instance for import/export and source-management UI to share.
- This is dependency composition, not yet a user-facing search workflow. No Gradle build, tests, CI/device validation or APK generation is confirmed; the pinned HtmlUnit Rhino fork JAR remains a build blocker.

- Fixed the multi-source evaluator isolation hazard in the shared HTTP gateway: it now supports a per-request evaluator provider receiving the exact `BookSource` passed to `execute()`. The Android factory exposes `create()` for shared service graphs and retains `forSource()` for intentionally single-source graphs.
- Added a gateway regression test that sends requests for two distinct source IDs through one gateway and asserts the evaluator sees the matching source each time. This guards against capturing source A's runtime context for source B.
- This addresses source-context selection only; it does not add full Legado source bindings or wire the engine into the launcher/search UI. Tests are authored but not executed. No Gradle build, CI/device validation or APK generation is confirmed.

- Added `BookSourceSearchUrlResolver`, the concrete `SearchUrlResolver` for imported source metadata. It returns the configured `searchUrl` without prematurely substituting or encoding `{{key}}`; the HTTP gateway remains responsible for bounded template expansion before URI parsing/encoding.
- The resolver rejects disabled sources, blank keywords, missing search URLs and unsupported `@js` syntax. Added four contract tests for those cases and preservation of the raw template.
- This fills the missing search-URL resolution contract, but does not yet constitute an end-to-end Android search screen: the app still needs a source-aware engine composition path and UI wiring. The current gateway factory is source-scoped, so a single shared service graph must not reuse one source's evaluator for other sources.
- Tests are authored but not executed. No Gradle build, CI run, device validation or APK generation is confirmed. The pinned HtmlUnit Rhino fork JAR remains missing.

## Latest implementation update (2026-11-15)

- Added `BadcatSourceHttpGatewayFactory` as the Android-side composition entry point. It constructs a source-scoped gateway with the bounded Rhino embedded-template adapter and the OkHttp transport, while allowing the transport and script runtime to be injected for tests/host configuration.
- The factory opts into only the `{{...}}` URL-template subset and the string `key` binding. It does not enable `@js`, `bodyJs`, WebView, Java host objects, login/session services or full Legado AnalyzeUrl bindings. Directly constructed gateways remain fail-closed by default.
- This is a composition entry point, not evidence that the app's launcher/search UI calls it. `MainActivity` remains a temporary validation shell; no end-user search flow is wired.
- No Gradle build/test, CI run, device validation or APK generation has been performed. The pinned HtmlUnit Rhino fork JAR remains missing and blocks a verified build.

## Latest implementation update (2026-11-15)

- Connected the bounded `{{...}}` evaluator to `SourceHttpGateway` as an explicit opt-in dependency. The gateway expands expressions before URL resolution and query/form encoding, passes the search keyword as `key`, and aborts before transport on evaluator failure. The default gateway still rejects unresolved templates.
- Added an Android adapter that bridges the pinned bounded Rhino runtime to the template contract with only the string `key` binding. No Java host objects, HTTP, cookies, cache, login, proxy, or WebView bindings are exposed. The search service now forwards its keyword to the gateway so the template path can be used end to end when the host explicitly injects the adapter.
- Added gateway regression cases for fail-closed default behavior, Unicode/space key expansion before percent-encoding, and no network request after script failure. Corrected the template result conversion fallback for other primitive values.
- This is a narrow embedded-template path, not full Legado AnalyzeUrl: `@js`, `<js>`, `@result`, `page`/ `baseUrl` and shared host bindings, `js`/`bodyJs`, WebView, login/session and other host services remain unsupported. The Android adapter is available but is not yet wired into the app's active search construction path.
- No Gradle tests/build, CI run, device validation or APK generation has been performed. The pinned HtmlUnit Rhino fork JAR remains missing from the repository and is still a hard build blocker.

## Latest implementation update (2026-11-15)

- Repaired the URL encoder character-set definitions and aligned the query allowlist with the pinned Legado `NetworkUtils` bitset and `AnalyzeUrl` `RFC3986` codec. The query path preserves valid already-encoded strings; otherwise it percent-encodes with the configured charset. The form path retains the upstream `&` / first-`=` splitting and `URLEncoder`/`escape` branches.
- Integrated request preparation into `SourceRequestFactory` after source headers and URL-option headers are merged. GET/HEAD and other non-POST methods encode query parameters; POST text bodies become form fields only when no effective `Content-Type` is present and the body is neither JSON nor XML. Raw Unicode/space query values are encoded before `URI` resolution.
- Added resolver and request-factory regression cases for Unicode query values, GET encoding, POST form encoding, JSON bodies and explicit content types. Existing script-bearing URL rules remain rejected; embedded `{{...}}` evaluation is not yet connected to this pipeline.
- A standalone Kotlin compiler smoke harness passed eight checks covering UTF-8/GBK query encoding, form splitting, existing/malformed escapes, `escape`, GET/POST preparation, and explicit content type. The repository's Gradle/Kotlin test suite, full Android build, CI, device validation and installable APK remain unverified.

## Latest implementation update (2026-11-15)

- Added isolated `LegadoUrlParameterEncoder` matching the pinned upstream `AnalyzeUrl.encodeParams` and `NetworkUtils` behavior: RFC3986 query encoding, upstream already-encoded detection, form splitting at `&` and the first `=`, charset-specific encoding, and legacy `escape` handling.
- Added nine regression tests for safe query characters, UTF-8 and GBK encoding, literal/malformed percent sequences, form delimiters and empty segments, explicit charset re-encoding, escape mode, and invalid charsets. Tests are authored but not executed.
- Kept this encoder separate from `LegadoUrlResolver` and the template evaluator. URL preparation still does not orchestrate template expansion followed by GET-query/POST-form encoding, so JavaScript-bearing URLs remain fail-closed.
- Ran a standalone `kotlinc` smoke harness against a local copy of the isolated encoder: UTF-8/GBK query encoding, form splitting, existing/malformed percent escapes, escape mode, empty segments, and the query-safe set passed. This does not execute the repository's Kotlin test suite or compile the Android/Gradle project. No Gradle build, project test execution, CI success, device validation, or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Added isolated `LegadoEmbeddedUrlTemplate` and injected `LegadoEmbeddedScriptEvaluator` contracts. The helper processes complete `{{...}}` segments in order, passes only the search key, mirrors upstream null/string/integral-Double conversion and preserves surrounding literal text when an expression returns empty, leaves unmatched opening markers literal, and propagates evaluation failures without returning a partial URL.
- Added regression tests for multiple expressions, Unicode key input, null and integral numeric conversion, unmatched markers, and script failure. Tests are authored but not executed.
- Deliberately did not wire this helper into `LegadoUrlResolver` or search: upstream query/form encoding and already-encoded detection are not implemented yet. Existing script-bearing URLs continue to fail closed. No Gradle build, test run, CI, device validation, or APK is confirmed.

## Latest implementation update (2026-11-15)

- Added `docs/analyze-url-js-compatibility-gate.md` after re-reading the pinned upstream `AnalyzeUrl.kt`, `ScriptBindings.kt`, and `RhinoScriptEngine.kt`. It records the exact order of `@js`, embedded `{{...}}`, page tokens, URL-option parsing, and query/form encoding; it also records the upstream primitive conversion rules and why the current string-only sandbox is not yet safe to wire into search.
- Confirmed that upstream embedded JavaScript receives `key` plus additional host bindings, and that query/form encoding happens after expression evaluation. The current adapter exposes neither the complete binding model nor the exact encoding pipeline, so script-bearing URL rules remain fail-closed.
- This is a source-level compatibility audit only. No runtime behavior was enabled, and no Gradle build, tests, CI run, device validation, or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Added `LegadoRhinoSandbox` inside `:legado-rhino`: string-only host bindings, bounded script/binding sizes, primitive-only return values, and a coroutine timeout enforced through the upstream Rhino instruction observer.
- Added Android `RhinoSourceScriptRuntime` implementing the platform-neutral `SourceScriptRuntime` contract. It maps parse/unsupported/timeout outcomes and propagates caller cancellation. It deliberately does not expose Java/Android services, HTTP, cookies, cache, or WebView objects.
- Important build dependency correction: the pinned `org.htmlunit:htmlunit-core-js:5.3.0-legado.4` fork is **not** a Maven Central release. Upstream stores it in `third_party/maven`; the local Maven repository and POM metadata are now configured. The required JAR (1,900,654 bytes; upstream Git blob SHA `d240cdd66f5269ed33da53cde7e4e690cee6e162`) is not yet in this repository because the available GitHub integration cannot transfer binary blobs. The project must not substitute stock HtmlUnit 5.3.0, which lacks the pinned Legado fork changes. This missing JAR is a hard build blocker.
- Script execution is not yet wired into `LegadoUrlResolver`/search URL expansion. Full `AnalyzeUrl` compatibility still requires the source model, headers/login/cookies/proxy, URL options, HTTP semantics and reviewed host bindings. Existing JS-bearing URL rules remain rejected.
- No Gradle build or tests were run. No CI success, device validation, or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Added the pinned Legado Rhino runtime as a separate Android library module `:legado-rhino` and wired it into the app build. All 18 upstream Kotlin source files were copied from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`, including the class-shutter, wrap-factory, context and execution-gate code.
- Added the upstream Legado GPL-3.0 license and attribution. Also preserved the HtmlUnit Rhino dependency's MPL-2.0, Apache-2.0, source provenance, NOTICE and diff records under `third_party/htmlunit-core-js-5.3.0-legado.4/`. Original Oracle/Rhino source headers remain unchanged.
- Added the module's direct dependencies at upstream-pinned versions and included it in the app. This is a build integration step only: no Legado host bindings, AnalyzeUrl compatibility layer, or source-JS execution path is active. Existing fail-closed behavior must remain until security and compatibility tests are implemented.
- No Gradle build or test was run here. GitHub currently reports no commit status or workflow run for this revision. No device validation or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Vendored all 18 Kotlin source files from LegadoTeam/legado `modules/rhino` at pinned revision `330e606c4d57e08adc056ff8ab7a4132c784da9`, including `RhinoClassShutter`, `RhinoWrapFactory`, context handling and script engine implementation.
- Added an Android library module `:legado-rhino` with upstream-pinned dependencies (HtmlUnit Rhino 5.3.0-legado.4, coroutines 1.11.0, OkHttp 5.4.0, AndroidX Collection 1.6.0), included it in settings, and added it as an app dependency.
- Added the upstream GPL-3.0 license and third-party attribution. The upstream Kotlin sources are vendored; this is not yet a complete Legado source-rule integration. No host bindings or JS source-rule execution have been enabled. The app must continue to fail closed for JS until that work and security tests are complete.
- No Gradle build or test was run in this environment; no CI success, device validation, or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Expanded the pinned Rhino integration audit with the exact upstream Android-library configuration, four direct dependencies and versions, and the complete 18-file Kotlin runtime inventory. This confirms the class-shutter/wrap-factory protections are part of the module and must not be omitted.
- No runtime source has been copied into the app yet; no JavaScript capability has been enabled. This update is source inventory and integration planning only.

## Latest implementation update (2026-11-15)

- Added `docs/legado-rhino-integration-audit.md` after inspecting the pinned upstream `AnalyzeUrl`, `RhinoScriptEngine`, `ScriptBindings`, `RhinoContext`, `RhinoClassShutter` and `RhinoWrapFactory` sources. It records why the Maven Rhino artifact alone is insufficient and the exact security, binding, encoding, licensing and regression-test gates required before enabling source JavaScript.
- This is an upstream source audit and integration specification, not a Rhino implementation. JavaScript rules remain fail-closed; no build, CI, device test or APK is confirmed.

## Latest implementation update (2026-11-15)

- Corrected error classification for unsupported static URL-option HTTP methods: a syntactically valid but unimplemented method (for example DELETE) now returns `UNSUPPORTED_RULE`, while malformed option data continues to return `INVALID_SOURCE`. Updated the regression expectation accordingly.
- Clarified the older charset-validation note: the current resolver and request factory reject Legado's `escape` mode; only ordinary JVM-supported charsets are accepted. The older note saying `escape` was retained is historical and no longer describes current behavior.
- Tests are authored but not executed. No compile, CI run, device test or installable APK is confirmed.

## Source audit correction (2026-11-15)

- A follow-up source review found a compile-blocking stale reference in `LegadoUrlResolver`: the resolver's result constructor still referenced local `dnsIp` and `type` values after those options had been changed to fail closed. Removed the stale constructor arguments and removed the unused fields from `LegadoResolvedUrl`, so the contract no longer implies those unsupported transport features are available.
- This is a static source correction only. The project has not been compiled and the regression suite has not been executed; additional compile issues may remain.

## Latest implementation update (2026-11-15)

- Removed a misleading charset compatibility path: the transport previously accepted Legado's `escape` response mode but decoded the bytes as UTF-8. The URL resolver and shared request factory now reject this mode explicitly until the actual Legado escape decoder is implemented.
- Added resolver- and factory-level regression tests for this unsupported mode. Ordinary JVM-supported charsets remain validated and passed to the transport.
- Tests are authored but not executed. No compile, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Tightened the static URL resolver so the base and final resolved address must be absolute HTTP(S) URLs with a host and no embedded credentials; this catches unsafe addresses before they reach the request factory.
- Closed a silent-compatibility gap: `dnsIp`, `resolveIp` and `type` were previously parsed into metadata but never applied by the HTTP transport. They now return explicit `UNSUPPORTED_RULE` instead of appearing to work. Retry values above the transport's 0–5 limit are rejected during URL resolution.
- Added regression tests for unsafe base/final URLs, unsupported transport options and excessive retry values. Tests are authored but not executed; no compile, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Added validation at the shared request-factory boundary for transport options: retry count is limited to 0–5, timeout must be positive and fit the transport's supported millisecond range, and response charset names must be recognized (with Legado's explicit `escape` mode retained).
- Added regression tests for excessive retries, zero/oversized timeouts and invalid charset names. This prevents malformed imported source options from reaching OkHttp as late runtime failures.
- Tests are authored but not executed. No compile, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Hardened the shared HTTP request factory: only absolute HTTP/HTTPS URLs with a host and without embedded URL credentials are accepted. Header names are restricted to HTTP token characters, and header values containing CR/LF or disallowed control characters are rejected before transport creation.
- Added regression tests for non-HTTP schemes, relative URLs, credential-bearing URLs, CRLF header injection and invalid header names. Corrected Kotlin character escape literals during source review.
- Tests are authored but not executed. No compile, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Added method validation at the shared `SourceRequestFactory` boundary, so callers cannot bypass the URL resolver's transport-method allowlist by constructing requests directly. Supported methods are GET, HEAD, POST, PUT, PATCH, PROPPATCH and REPORT; unsupported methods return `UNSUPPORTED_RULE` before transport creation.
- Added a regression test for direct factory rejection of DELETE.
- Tests are authored but not executed. No compile, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Added `UnsupportedSourceScriptRuntime` as an explicit fail-closed default for hosts that have not integrated the pinned Legado Rhino runtime. It returns `UNSUPPORTED_RULE` and never echoes script text as if it were an evaluated result.
- Added a coroutine-based contract test for the fail-closed behavior. This is a safety boundary, not a Rhino implementation; JavaScript-bearing book sources remain unsupported.
- Tests are authored but not executed. No compile, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Aligned the static Legado URL-option method allowlist with the methods already implemented by the shared HTTP transport: GET, HEAD, POST, PUT, PATCH, PROPPATCH and REPORT. This removes an avoidable mismatch where the URL resolver rejected body methods the transport could already execute.
- Added regression tests for PUT/PATCH/PROPPATCH/REPORT forwarding and explicit rejection of DELETE, which is not implemented by the transport.
- Tests are authored but not executed. No compile, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Added disabled-source regression tests for the TOC and chapter-content entry points. Together with the existing search and book-detail cases, the tests now exercise the shared source-enabled gate across all four reading operations; the fake transport fails immediately if any disabled operation reaches HTTP.
- Tests are authored but remain unexecuted. No compile, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Expanded `LegadoUrlResolverTest` with regression cases for the `@js` URL form and the `js`, `bodyJs` and `webView` request options. Each case asserts an explicit `UNSUPPORTED_RULE` result, guarding against accidentally forwarding script-bearing source rules as ordinary URLs.
- These are authored regression tests only; no local Gradle installation/wrapper is available in this environment, so they have not been executed. No build, CI run, device test or APK is confirmed.

## Latest implementation update (2026-11-15)

- Centralized the enabled-source gate in `SourceReadingEngine.findSource`, so disabled sources are rejected consistently for search, book-detail, TOC and chapter-content operations rather than relying only on the HTTP gateway. Search still rejects blank keywords and blank resolved URLs before requesting.
- Added a regression test that verifies a disabled source cannot enter the book-detail request path; the existing search test verifies the URL resolver is not called for a disabled source. Tests are authored, not executed.
- Reviewed the pinned Legado Rhino artifact metadata: upstream uses an HtmlUnit Rhino fork (`org.htmlunit:htmlunit-core-js:5.3.0-legado.4`) plus Legado-specific context, bindings, class shutter and execution guards. Adding only the Maven artifact would not reproduce those safety/runtime semantics, so JavaScript URL evaluation remains disabled instead of introducing an unreviewed permissive script engine.
- No Android search UI or executable full Legado runtime is wired. No compilation, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Hardened `SourceReadingEngine.search`: blank/whitespace-only keywords are rejected before source lookup; disabled sources are rejected before the URL resolver or HTTP service can run; blank resolved URLs are rejected before network access.
- Added unit-test cases proving disabled sources do not invoke the resolver and blank keywords are rejected before resolution. Tests are authored but have not been executed.
- Verified the pinned upstream Legado `AnalyzeUrl.kt` at commit `330e606c4d57e08adc056ff8ab7a4132c784da9`: `{{...}}` expressions are evaluated as JavaScript with `key` in the runtime bindings, before URL query/form encoding. Therefore a generic text substitution is not a faithful or safe implementation. Dynamic URL expressions remain unsupported until the pinned Rhino behavior and encoding pipeline are integrated.
- No search UI is wired to `SourceReadingEngine`; no compile, CI run, device test, or installable APK is confirmed.
## Latest implementation update (2026-11-15)

- Added per-source enable/disable controls to the temporary source catalog screen. Changes are persisted by `FileBookSourceCatalog.setEnabled`; the codec updates only the upstream `enabled` property and retains other JSON fields.
- Added a codec regression test for toggling the enabled flag while preserving unknown fields and nested search rules. The test is authored but has not been executed.
- The switch currently controls the catalog's enabled flag only. Search UI, source editing/deletion, and live source execution are not implemented. The temporary screen remains separate from the original Badcat UI.
- No compile, device test, CI result, or installable APK is confirmed.
## Latest implementation update (2026-11-15)

- Added a temporary Android `SourceCatalogActivity` with system document-picker import/export for Legado JSON, a local source list, and import/export result messages.
- Added a launcher entry into that screen and registered it in the manifest. The UI is explicitly a development utility screen, not a recreation of Badcat's original source-management UI.
- Import/export uses the durable `FileBookSourceCatalog`; the screen displays source names/IDs and now provides per-source enable/disable switches. The flag is persisted back into each source JSON while retaining unknown fields and nested rules. Source execution and search are not yet wired to this screen.
- These Android changes have not been compiled or exercised on a device. No CI run or APK is confirmed.
## Latest implementation update (2026-11-15)

- Added Android-host `FileBookSourceCatalog`: imports one Legado book-source JSON object or an array, merges by `bookSourceUrl`, persists the catalog in app-private storage through Android `AtomicFile`, exposes catalog entries through the existing `BookSourceCatalog` contract, and exports the stored entries as a Legado JSON array.
- Import validation is delegated to `LegadoBookSourceCodec`; full raw JSON is retained so unknown upstream fields survive round trips. The catalog stores source definitions only: it does not execute JavaScript, and it is not yet connected to the launcher or a source-management screen.
- The catalog implementation has not been compiled or tested. No CI run or APK is confirmed for this change.

# Build status

Last updated: 2026-11-15

## Latest implementation update

- Added `SourceReadingEngine`, a concrete orchestration adapter for the existing `ReadingEngine` contract. It connects source catalog lookup, injected search-URL resolution, search, book detail, TOC and chapter-content services; catalog failures are preserved and unknown source IDs return `NOT_FOUND`. Adapter tests cover catalog exposure and missing-source behavior.
- The adapter still requires a real persistent source catalog and a Legado-compatible search URL resolver to be supplied by the Android host. It is not yet wired into the placeholder `MainActivity` or the original Badcat UI.
- Corrected the `nextContentUrl` interpretation: it is same-chapter content pagination, not the next chapter. `ChapterContent.nextPageUrl` now reflects that distinction; chapter navigation remains the responsibility of the TOC.
- The chapter fetch service now accepts an injected `BookTextReplacement` and applies it only after chapter HTML has been parsed into novel text; replacement failures are returned as typed parse failures. Page HTML, catalog and video purification remain separate domains.
- Added `CssChapterContentParser` for the bounded CSS subset of Legado `ContentRule`: chapter body, optional title, and same-chapter next-page URL. HTML output is converted to readable text with script/style/iframe/noscript elements removed and paragraph/line breaks preserved.
- Added `SourceChapterContentService` to fetch all pages of one chapter through the shared HTTP gateway, follow `nextContentUrl` with cycle and 20-page guards, aggregate text, and apply the text-only replacement hook. Added tests for multi-page aggregation, next-link resolution, fallback title, and script-rule rejection.
- Explicit unsupported content features remain: `webJs`, `callBackJs`, JavaScript/interpolation, `sourceRegex`, `replaceRegex`, `payAction`, image decoding/style, content batching, and full upstream AnalyzeRule semantics. This is not yet full Legado content compatibility; ad purification remains a separate pipeline.
- Tests remain authored but unexecuted. No successful CI run or installable APK is confirmed.
- Added `CssTocParser` for the official Legado `TocRule` CSS subset: `chapterList`, `chapterName`, `chapterUrl`, and `nextTocUrl`. Chapter and next-page URLs are resolved against the response URL.
- Added `SourceTocService` to fetch TOC pages sequentially, follow extracted next-page links, prevent URL loops, cap pagination at 20 pages, deduplicate chapters by URL, and assign stable indices. Added tests for chapter extraction, relative URLs, pagination URL extraction, and script-rule rejection.
- TOC limitations remain explicit: no full AnalyzeRule, JavaScript/formatJs, volume/VIP/pay metadata, reverse-TOC preferences, or advanced pagination expressions. Tests are authored but not executed; no CI/APK result is available.
- Added `CssBookInfoParser` for the official Legado `BookInfoRule` field names (`name`, `author`, `intro`, `coverUrl`, `lastChapter`, `tocUrl`) using the current CSS selector subset. It resolves relative cover/catalog URLs, requires a parsed book name, and rejects unsupported script/template/replace expressions.
- Added `SourceBookDetailService` to fetch detail pages through the shared HTTP gateway, check HTTP status, and parse the result. `BookDetail` now exposes the parsed optional `tocUrl` for the subsequent TOC request.
- Added book-detail parser tests for field extraction, relative URLs, missing title, and script rejection. These tests are authored but not executed; the detail flow is CSS-only and does not yet implement full Legado `AnalyzeRule` or init/redirect behavior.
- Added a bounded CSS-only search result parser using the official Legado `SearchRule` field names (`bookList`, `name`, `author`, `intro`, `lastChapter`, `bookUrl`, `coverUrl`). It extracts each book card independently, resolves relative book/cover links, skips incomplete cards, and deduplicates by book URL.
- Added `SourceSearchService` to execute a caller-resolved search URL through the HTTP gateway, reject unresolved JavaScript/interpolation, check HTTP status, and pass successful responses to the CSS parser.
- Added parser tests for multiple cards, relative links, missing fields, duplicate URLs, and unsupported script rules. Tests are authored but not executed; URL keyword/script resolution and full Legado `AnalyzeRule` semantics remain unimplemented.
- Added `SourceHttpGateway` to connect the supported static URL resolver, source-header/request factory, and injectable HTTP transport into one executable request path. Disabled sources are rejected before network access; resolver/factory failures are returned without reaching the transport.
- Added gateway tests for page token resolution, static POST options/header merging, disabled-source rejection, and script-rule rejection. These tests are authored but have not been run.
- Wired resolved static Legado URL options through `SourceRequestFactory` into `SourceHttpRequest`, and through `OkHttpSourceRequestClient` into per-request read/call timeouts, redirect policy, bounded retry-on-I/O-failure (0–5), and explicit response charset decoding.
- POST bodies now honor an explicit `Content-Type`; otherwise JSON/XML-looking bodies get matching media types and ordinary form bodies default to URL-encoded form content.
- Added a factory test asserting that resolved method, headers, body, timeout, redirect, retry and charset fields reach the transport request.
- Still not implemented: Legado query/form percent-encoding rules, DNS IP override, binary/data URI `type`, URL-option JavaScript/bodyJs, WebView, and retry semantics beyond bounded transport I/O retries. The parsed DNS/type metadata is not executed by the transport.

- Added a deterministic Legado URL resolver based on the pinned upstream `AnalyzeUrl.kt`: relative URL resolution, numbered page-list tokens such as `<1,2,3>`, and static JSON URL options for method, headers, body, timeout, redirect policy, retry count, charset and DNS IP fields.
- Added resolver tests for relative/page URL handling, static POST options, malformed option JSON and explicit rejection of script-bearing URL rules.
- Important boundary: parsed timeout/redirect/retry/charset/DNS metadata is currently returned as a typed result but is not yet wired into the OkHttp transport. JavaScript URL templates (`{{...}}`, `@js`), `js`, `bodyJs` and WebView options are explicitly rejected until the pinned Rhino/WebView runtime exists; they are not sent as literal URL text.

- Added `OkHttpSourceRequestClient` using the pinned Legado baseline OkHttp 5.4.0.
- HTTP requests now support static source/request headers, GET/HEAD and body-bearing methods, redirect following, final URL/status/headers/content type/body capture, configurable connect/read/write timeouts, and an 8 MiB default response limit.
- Added an in-memory cookie jar isolated by source ID. It respects cookie domain/path/secure/expiry matching; the existing per-source `enabledCookieJar` flag disables cookie storage and sending for that request.
- Added cookie-jar unit tests for domain/path/secure scoping and isolation between sources.
- Added `SourceRuleResolver.evaluateStage` and `SelectorLegadoRuleRuntime` to connect nested stage JSON to selector primitives when each field's selector mode is explicitly configured.
- These changes are committed to the connected GitHub repository. No successful test/build run has been observed; the latest commit has no reported workflow runs or status checks.

## Added

- Android application module and manifest; launcher remains a temporary build-validation shell.
- Kotlin/JVM integration contract module and JDK 21 toolchain.
- Kotlin 2.4.20 and Android Gradle Plugin 8.13.2 aligned with the pinned Legado upstream baseline.
- Legado book-source JSON import/export codec retaining full raw source JSON and mapping core metadata, URLs, headers, cookie flag, JS fields and nested explore/search/book-info/TOC/content rule JSON.
- Purification-domain interfaces that keep novel text replacement, page-ad filtering, catalog cleanup and video rules separate.
- Request-settings factory for static source headers and case-insensitive request overrides.
- Bounded rule-expression tokenizer and combination evaluator for `&&`, `||` and `%%`.
- CSS, JSONPath and XPath selector primitives, plus an explicit selector dispatcher.
- Nested source-stage rule object resolution and selector-only runtime adapter.
- GitHub Actions workflow intended to run contract tests and assemble a debug APK.
- Pinned upstream Legado commit and GPL-3.0 license/notice documentation.

## Important limitations

- The selector runtime is deliberately partial. It does not yet implement the full upstream `RuleAnalyzer`, embedded `{$...}` interpolation, regex suffixes, all Legado parser modes, chained rule grammar or replacement semantics.
- The HTTP adapter handles static headers and HTTP only. It does not yet evaluate Legado URL templates, request JS, source login scripts, custom encodings, or all upstream request options.
- Cookie persistence is currently in-memory only; it is lost when the process exits. It is source-isolated but not yet integrated with a persistent Android cookie store.
- There is no Rhino/JavaScript runtime, complete search/detail/TOC/content orchestration, or end-to-end source fixture against a live book source.
- Original Badcat UI/navigation has not yet been migrated into the new Android app. The current launcher is not a replica of the original UI.
- Badcat's actual purification rules/behavior have not yet been ported; only separated contracts exist.
- The original APK remains a read-only reference. No shell/signature/native protection bypass or patching has been performed.
- Only the upstream GPL-3.0 license text has been copied so far; upstream runtime source is not yet vendored. Any later distribution of incorporated Legado code must meet GPL-3.0 source and notice obligations.

## Verification status

- Unit tests have been authored for codecs, request settings, selectors, rule combination, source-stage dispatch and cookie matching, but have not been executed in this environment.
- Latest implementation commit before this status update: `91b2a1cd23921e77240cb572412322879823d554`.
- GitHub Actions query for that commit returned no workflow runs; combined commit status returned no checks. This is not a passing build.
- No installable APK has been produced, downloaded or installed.
- No Gradle wrapper is committed; the workflow provisions Gradle 8.14.4 when it runs.

## Next engineering steps

1. Add exact Legado query/form encoding semantics and decide/implement supported DNS/data-URI options; then integrate the pinned Rhino runtime before enabling JavaScript URL templates.
2. Implement the actual Legado rule mode parser, replacement pipeline and safe Rhino initialization/bindings.
3. Build the end-to-end search, book-detail, TOC and chapter-content flow on top of the transport and rule runtime.
4. Port original Badcat UI/navigation and purification behavior without changing its established interaction structure.
5. Run CI, fix compiler/test failures, then produce and install a candidate APK for device validation.


## Latest verified build (2026-11-15)

- Workflow run: [#43719899764](https://github.com/xkszds/badcat-legado-client/actions/runs/43719899764)
- Commit: `a89b7d494f16b7b7d587f95e649dc711a9f3aa96`
- Contract unit tests: passed (including the large-timeout regex regression).
- Bounded Rhino replacement host tests: passed.
- Android debug APK assembly: passed.
- Artifact upload: passed; `badcat-legado-debug`, 4,714,869 bytes (artifact expires 2026-11-29).
- Physical-device installation, live source compatibility, original Badcat UI parity, original purification parity and release signing: not verified/completed.


## Source video playback (record 296; partial UI host, unverified)

- `JsExtensions.openVideoPlayer()` now reaches a Media3 `PlayerView` Activity using the existing shared `SourceRequestClient` transport, source headers and CookieStore cookies. PiP is used for float mode.
- This is single-URL playback only. Pinned `VideoPlayService` floating overlay, playlist/episode management, progress persistence, media notification/MediaSession and GSY effects remain incomplete. No test/build/CI/device validation has run.


## Third-category record 297 — BaseSource.ajax dual-root closure (unverified)

- Both `BadcatSourceHttpGatewayFactory` and the actual app `BadcatReadingEngineFactory` now inject the same nested `java.ajax` host callback. Explicit callTimeout is forwarded through `SourceAjaxHostCall` and `SourceRequestFactory`.
- The real BaseSource `JsExtensions.ajax()` entry uses the callback only when installed; absent callback remains fail-closed. Factory regression and composition-root contract test authored, not run.


## Third-category record 298 — video playlist/progress/media controls (unverified)

- Media3 playback now supports JSON URL playlists with per-item source headers, source+URL-scoped progress restore/save, and MediaSessionCompat transport controls. PiP remains the float adaptation.
- The upstream foreground overlay/notification service, full video rule/episode resolution and GSY gesture/effect layer are still not migrated. Tests/build/CI/device validation has not run.


## Third-category record 299 — video playlist headers (unverified)

- JSON playlist items now use the same ResolvingDataSource/cache/shared SourceRequestClient path as single URLs, ensuring encoded source headers are decoded and applied per item. Source contract regression added; tests/build/CI/device validation not run.

## Third-category record 300 — nested AJAX production gate (unverified)

- Both production composition roots deliberately leave sourceAjaxHostCall unset until all six PoC-3 gates pass. The nested BaseSource callback remains available only to explicit opt-in test runtimes. Default factory regression asserts fail-closed/no network request.
- Both roots use the same Java AJAX adapter factory. No validation/CI/build has run.

## Third-category record 301 — dual-root adapter parity (unverified)

- Both production roots use the same Java AJAX adapter factory. A parity regression compares complete prepared requests across raw and login-session-wrapped clients. Nested host callback remains production-disabled pending PoC-3 gate execution.

## Third-category record 302 — verification UI lifecycle host (unverified)

- Application Activity lifecycle now installs/clears a real SourceVerificationUiHost. SourceVerificationActivity hosts WebView/image verification, source headers, CookieStore synchronization and manual result submission/cancel.
- Cancellation now unparks the waiting thread and lets existing cleanup remove the attempt. Registry/cancel regressions authored, not run.

## Third-category record 303 — java.ajax option parity (unverified)

- Historical correction: record 376 restores pinned behavior for webJs when WebView is not active (ignored), binary type (bypasses bodyJs/webJs), and XML declaration precedence. dnsIp/resolveIp and binary type flow through the shared resolver/factory/transport; IPv4-mapped IPv6 dnsIp remains explicitly deferred.
- Adapter regressions added for webJs no-network, dnsIp/resolveIp propagation and binary type method normalization. Tests/build/CI/device validation not run.

## Third-category record 304 — opt-in BackstageWebView host (unverified)

- java.ajax webView/webJs now routes through pinned BackstageWebView only in an explicit opt-in runtime with a real source-bound BaseSource; source headers, CookieStore tag, delay, timeout and source rate limit are preserved. Binary type remains on the shared HTTP transport.
- Production roots still keep sourceAjaxHostCall unset until PoC-3 gates pass. Tests/build/CI/device validation not run.


## Third-category record 324 — correct the java.ajax timeout fallback and source-bound host handoff (source + regression added; not run)

- Correction to the older record 297 summary: production `BadcatSourceHttpGatewayFactory` and `BadcatReadingEngineFactory` do **not** install `sourceAjaxHostCall`; nested URL-option JS/bodyJs and WebView remain gated by the six PoC-3 checks. The ordinary no-nested-host path still supports plain `java.ajax(url)` through the shared `LegadoJavaAjaxRequestAdapter`, while nested script options fail closed until the approved nested host is installed.
- The explicit `java.ajax(url, callTimeout)` overload previously reached a timeout-aware helper callback but, with `sourceAjaxHostCall` absent, fell through to the default unsupported `RhinoSourceHostCapabilities.ajax`. Both production composition roots now inject `sourceAjaxWithTimeout` to call the same adapter's `execute(source, baseUrl, raw, timeout)`, preserving the exact timeout and shared request policy. The runtime's default timeout seam itself now fails closed with typed `UNSUPPORTED_RULE` when no timeout-capable transport is supplied, so custom/login-only runtimes cannot silently ignore the requested timeout.
- When the optional nested host is installed by an approved test/runtime, it now receives the active source-bound pinned `BaseSource` instead of null, preserving navigation context, source headers and WebView ownership.
- Runtime and composition-root regression sources were added. Gradle/JUnit/compile, CI, APK and device validation were not run; this does not approve production nested AJAX or pass any PoC-3 gate.


## 2026-12-21 — Integration contract test compile failure follow-up

- Inspected failed run #50700853377 logs at commit 1f8bc43a93f1cc85fdaf9c6684e949bf1049c6f8. `:integration-contract:compileTestKotlin` failed before APK assembly.
- Corrected test-only issues: duplicate StandardCharsets import; malformed multipart assertion escaping; assertTrue argument order; suspend binary request invocation now runs inside runBlocking; nullable replacement context uses safe access.
- Source edits are awaiting a fresh first-layer CI run. No APK/build success is claimed.


## 原生阅读器跨模式视口恢复补齐（2026-12-23；第二类 413）

- 段落模式退出不再只按 page index 恢复：使用持久化 source UTF-16 anchor，经 source/layout map 转为 Canvas layout position，并把 RecyclerView 保存的 viewport-relative pixel offset 传入原生阅读器。
- 连续滚动模式按测量行位置恢复并执行章节边界 clamp；离散翻页模式保持所属页选择。新增纯几何回归和 Activity 调用链契约回归。
- 源码/测试已修改，NOT RUN；未执行 Gradle/JUnit/Android instrumentation/API28/35/CI 或 APK 构建。旧 WebView fallback 保留。


## 原生 Canvas 书签视口精度补齐（2026-12-23；第二类 414）

- 原生书签现在同时保存 source UTF-16 anchor、可见段落 item ID 与 viewport-relative pixel offset；跳转时通过当前 source/layout map 与 Canvas inset 恢复视口位置。缺失旧 offset 时按 0 兼容，缺失 source map 时保留旧页码回退。
- Activity 书签保存/跳转契约回归源码已补；NOT RUN，未执行 Gradle/JUnit/Android instrumentation/API28/35/CI 或 APK 构建。旧 WebView fallback 保留。


## 原生 Canvas 真实视口偏移采集（2026-12-24；第二类 415）

- 修复 414 保存的 viewport offset 实际恒为 0：ReaderView 现在从当前首个可见测量行计算外层 viewport Y（top padding + page stack start + line top − scroll offset），Activity 将其传入 Anchor snapshot。书签、生命周期持久化、重排版 fallback 与 Canvas→段落模式切换共用同一真实坐标。
- 新增几何、Anchor 和 ReaderView/Activity 调用链回归源码。**NOT RUN**：未运行 Gradle/JUnit/Android instrumentation/API28/35/CI，未构建 APK。旧 WebView fallback 保留。


## 第二类专属编号 416｜视口锚点不跳过边缘裁切的首行

- `firstVisibleScrollLine()` 不再复用 `LegadoPageTextLine.isVisible()` 的 >60% 部分裁切阈值；新增严格行区间/viewport 相交几何判断，阅读位置和 viewport offset 共用首个相交行。绘制/触摸的既有可见性语义不变。
- 新增 2/20 px 可见、完全贴边不相交、视口底部相交回归；ReaderView 接线契约锁定不再使用 isVisible 阈值。源码静态审查，**NOT RUN**：未运行 Gradle/JUnit/Android instrumentation/API28/35/CI，未构建 APK。提交使用 [skip ci]，旧 WebView fallback 保留。


## 第二类专属编号 417｜滚动视口 resize 保留阅读锚点

- `LegadoPageReaderView.onSizeChanged()` 不再将连续滚动偏移吸附到当前页首；使用旧绝对 scroll offset，并仅按新 viewport 的章节末端合法边界 clamp，随后重算页索引。修复 Activity 延迟保存快照前因子 View 尺寸回调先重置偏移而保存错误 UTF-16/viewport 锚点的问题。
- 新增 resize 几何测试（偏移保留、末端 clamp、viewport 缩小不跳位）和 ReaderView 接线契约。**NOT RUN**：未运行 Gradle/JUnit/Android instrumentation/API28/35/CI，未构建 APK。使用 [skip ci]；旧 WebView fallback 保留。

## 第二类专属编号 420 — Canvas 主路径按需加载 WebView fallback（2026-12-24）

- `renderReaderDocument()` 不再为每章无条件生成 HTML 并加载隐藏 WebView；Canvas 直接从章节模型进入原生布局，实验段落模式也不物化旧 DOM。
- 原生布局 fail-closed 时通过按 `readerDocumentVersion` 幂等的 `ensureLegacyReaderDocumentLoaded()` 加载 HTML，保留 DOM 位置/书签恢复及 `webViewPurificationAdapter.onPageFinished()` 净化回调。
- 新增 Activity 源码契约回归。源码静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView 仅降为按需 fallback，尚不可删除。

## 第二类专属编号 421 — 延迟初始化路径安全访问 Canvas View（2026-12-24）

- `renderReaderDocument()` 在访问 `pageReaderView.visibility` 前检查 `::pageReaderView.isInitialized`，修复任务420延迟初始化 fallback 分支被 `lateinit` 异常提前截断的问题。
- 新增 Activity 源码契约，锁定初始化 guard 和无裸顶层属性写入。静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。旧 WebView fallback 保留。

## 第二类专属编号 422｜原生进度与位置持久化脱离旧视图（2026-12-24）

- `updateReaderProgress()` 现在先处理 Canvas/段落 renderer，只有 legacy DOM 进度计算才要求 WebView 初始化；`saveCurrentScrollPosition()` 也先处理 Canvas/段落位置，再要求旧 ScrollView 处理 DOM scrollY。
- 新增 Activity 源码契约，静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView/ScrollView 与旧 DOM fallback 均保留。


## 第二类专属编号 423 — 段落模式 DOM 锚点文档身份门禁（2026-12-24）

- 段落模式仅在 WebView URL 与当前 readerDocumentVersion 对应的 latestReaderBaseUrl 匹配且页面加载完成时读取 DOM 锚点；异步回调再次校验文档版本、章节 URL、当前文档 URL/加载状态和模式开关。
- Canvas 原生锚点仍优先；当前 fallback 文档未就绪时不读取休眠 WebView 的上一章 DOM，使用空锚点进入段落列表。
- 新增 Activity 源码契约；静态审查完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。旧 WebView fallback 保留。


## 第二类专属编号 424 — 段落模式退出 DOM 恢复文档身份门禁（2026-12-24）

- 段落模式退出仅在 WebView URL 匹配当前 latestReaderBaseUrl、页面加载完成且正文有效时执行 DOM 视口恢复；UI post 回调再次校验 readerDocumentVersion、章节 URL、WebView URL/加载状态。
- fallback 未就绪时不触碰休眠旧 DOM，保留 item/offset 交由按需 fallback 文档 onPageFinished 恢复链处理。
- 新增 Activity 源码契约；静态审查完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。旧 WebView fallback 保留。


## 第二类专属编号 817 — 删除失效 WebView 章节链接导航链（2026-12-29）

- 移除 SourceChapterActivity 的 legacy WebView navigation handler / DOM fragment scroll；WebView host 不再覆盖 shouldOverrideUrlLoading；DOM viewport adapter 删除 scrollToFragment。
- Canvas 的跨章节 fragment request 与 anchorLayoutPositions 保留。静态审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。


## 第二类专属编号 818｜物理删除旧正文 WebView 阅读器主体（2026-12-29）

- 删除 Activity 内旧 WebView body/host/document/DOM viewport/touch/scroll/page navigation 与 scrollY 位置链；删除旧 host、document adapter、DOM viewport adapter、DOM scripts 与专属测试。正文阅读只保留 Canvas；不支持内容/翻页模式明确提示。
- 保留历史 preference/bookmark/progress 数据不清除；旧 paragraph viewport item/offset 可映射到 Canvas；旧 DOM-only bookmark 明确提示无法恢复。ReaderCssDocument 保留 native CSS projection 和 CSS editor preview。
- 源码静态复核；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。
