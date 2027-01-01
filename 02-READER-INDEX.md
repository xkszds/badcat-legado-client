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

- 旧正文 reader WebView 已删除；第四类通用 WebView adapter 保留给非 reader host。删除生命周期的无效 `hasScript` 参数，清理对已退役 LegacyReader host/DOM restore/shared JS lease 的注释耦合；保留非 reader `requiresWebViewForUrl` capability query 和 AdBlock/AdMark 注入。验证 NOT RUN。详见 `docs/task-registers/02-READER-820.md`。

---

# 第二类最新迁移补记｜819

- 删除无生产 owner 的 ScopedWebViewJavascriptExecutor；ReadAloudReaderScrollState 收敛为 speech-follow generation，移除旧 programmatic WebView scroll lease。ReaderCssDocument 删除孤儿 hasActiveCss/activeCss，保留 Canvas nativeCss 与 CSS editor preview。非 reader WebView/第四类净化/历史 viewport 数据不动；验证 NOT RUN。详见 `docs/task-registers/02-READER-819.md`。

---

# 第二类最新迁移补记｜818

- 正文阅读器旧 WebView renderer/fallback 已从 Activity 生产链物理删除：WebView host、HTML document adapter、DOM viewport/script adapters、DOM page scroll/touch/page navigation、旧像素进度保存/恢复分支均退役。正文只由 Canvas 展示；不支持的内容/翻页模式明确提示，不静默回退。
- 保留旧偏好与书签数据不清除；可解析的历史 paragraph viewport item/offset 仍映射为 Canvas anchor；旧 DOM-only 书签明确提示无法恢复。ReaderCssDocument 仅保留 CSS profile 的 Canvas 投影和独立编辑器预览。
- 验证 NOT RUN。详见 `docs/task-registers/02-READER-818.md`。

---

# 第二类最新迁移补记｜817

- 删除失效的旧 WebView 章节链接拦截/DOM fragment 滚动链；Canvas 继续通过 native fragment anchor map 定位。WebView host 的其他剩余职责尚未退役；验证 NOT RUN。详见 `docs/task-registers/02-READER-817.md`。

---

# 第二类最新迁移补记｜816

- 书签保存仅接受 Canvas native page/source position；jump 只读取 `_position_utf16` / `_native_page`，旧 DOM-only 书签明确提示无法恢复且不排队 WebView restore。删除旧 DOM bookmark helper、pending fallback fields 与 State pendingBookmark group；旧数据库/preferences 不清除。验证 NOT RUN。详见 `docs/task-registers/02-READER-816.md`。

---

# 第二类最新迁移补记｜815

- 删除 `onLegacyReaderPageFinished` / `restoreLegacyReaderPageFinished` 与 `LegacyReaderPageFinishedRestoreAdapter`，reader host page-finished dispatch 暂用 no-op。历史 DOM bookmark/viewport restore 退役；Canvas 跨章节 fragment 仍通过 `applyPendingReaderFragmentIfReady` 和 native anchor layout map 定位。旧持久化数据不清除；验证 NOT RUN。详见 `docs/task-registers/02-READER-815.md`。

---

# 第二类最新迁移补记｜814

- 移除 SourceBookActivity/SourceChapterActivity 的 BadcatWebViewPurificationAdapter 持有与初始化；reader page-finished callback 不再执行 AdBlock/AdMark WebView injection，直接进入暂留的 bookmark/viewport restore。移除 latestReaderSourceUrl 注入专属状态；保留 BadcatPurificationCoordinator/URL policy 给非 reader WebView。验证 NOT RUN。详见 `docs/task-registers/02-READER-814.md`。

---

# 第二类最新迁移补记｜813

- 删除 `scheduleNativePageLayout()` 中 `requiresWebViewForUrl(currentChapterUrl)` 的 WebView fallback early-return，避免 Badcat DOM 净化策略把章节挡在 Canvas layout 之外；保留 coordinator URL policy 供非 reader WebView 使用。reader-side page-finished injection/host 仍待后续任务退役。验证 NOT RUN。详见 `docs/task-registers/02-READER-813.md`。

---

# 第二类最新迁移补记｜812

- 删除 `LegacyReaderDomAnchorState` 中已无生产消费者的 `pendingLegacyScrollMigrationChapterUrl`、`pendingLegacyScrollMigrationDocumentVersion` 和清理方法；对应 state test 改为仅覆盖 highlight identity fence。Bookmark、scrollY、viewport、native fallback 与持久化数据保持不变。验证 NOT RUN。详见 `docs/task-registers/02-READER-812.md`。

---

# 第二类最新迁移补记｜811

- 删除 `LegacyReaderPageFinishedRestoreAdapter` 中的 dormant pixel migration lease matching、额外旧 scrollY 读取与 stale viewport suppression；Activity 不再传入 readLegacyScrollY。adapter 仅保留 bookmark/viewport fallback。State 中两个 migration lease 字段无生产消费者，任务812删除。旧 preferences 保留；验证 NOT RUN。详见 `docs/task-registers/02-READER-811.md`。

---

# 第二类最新迁移补记｜810

- 任务810切断 Activity 对旧像素进度迁移状态机的生产调用：删除 `LegacyReaderPositionMigration`、`shouldMigrateLegacyScrollPosition`、layout prepare/reload 分支和 save completion lease；pause/save 不再等待 WebView viewport callback。保留 `persistReaderViewport` 的 bookmark callback 与所有历史 preference 值。State/PageFinishedRestoreAdapter 中剩余 migration 字段和分支是无 producer 的孤儿代码，任务811继续物理删除。验证 NOT RUN。详见 `docs/task-registers/02-READER-810.md`。

---

# 第二类最新迁移补记｜809

- 任务809移除高亮定位与正文搜索的 DOM/WebView 分支：高亮只走 Canvas source-layout 映射，搜索只走 ReaderContentSearch anchor 与 Canvas range selection；布局尚在执行时等待，失败后明确结束请求。旧 DOM 书签/视口迁移、host/page-finished/净化与 HTML builder 仍待清理；验证 NOT RUN。详见 `docs/task-registers/02-READER-809.md`。

---

# 第二类最新迁移补记｜808

- 任务808移除旧 WebView 阅读进度计算分支和 `ReaderProgressMetrics` 生产类/单测；进度显示只由 Canvas source-layout/page 坐标计算，保留 UTF-16 原生进度与持久化路径。旧 WebView 保存、DOM 书签/视口迁移、host/page-finished/净化仍待清理；验证 NOT RUN。详见 `docs/task-registers/02-READER-808.md`。

---

# 第二类最新迁移补记｜807

- 任务806关闭正文 WebView fallback 后，DOM 朗读高亮适配器已没有可用 renderer owner。任务807从 SourceChapterActivity 移除旧 DOM 朗读 adapter 的字段/创建/调用；朗读高亮只保留 Canvas native source-map 绘制，未就绪时安全跳过。删除 adapter 与其专属测试，新增 Activity contract。其余 WebView host、DOM 书签/视口迁移、page-finished/净化及 HTML builder 仍待继续清理；验证 NOT RUN。详见 `docs/task-registers/02-READER-807.md`。

---

# 第二类最新迁移补记｜806

- 用户确认接受旧阅读器 DOM/像素书签迁移、特殊 HTML/CSS/动画资源浏览器兼容、DOM 朗读高亮及阅读页 AdBlock/AdMark 注入暂时丢失。任务806开始强制 Canvas-only：native layout gate 不通过时不再创建/加载 WebView，而是显示明确不可用状态；旧 DOM 书签无法映射时提示不支持。此提交仅关闭 fallback 的生产入口，旧 Activity 死代码/host/adapter/HTML builder/测试文件尚未物理删除，后续任务807继续清理。验证 NOT RUN。详见 `docs/task-registers/02-READER-806.md`。

---

# 第二类最新迁移补记｜805

- 文件格式探测现在区分“完整数据”与“文件前缀后仍有未读字节”；PNG 扫描恰好在 1MiB chunk 边界结束且尚未到 IDAT/IEND 时保守回退，避免漏掉后续 APNG acTL。WebP 同步接收前缀截断信息。新增精确边界缓存文件回归源码，NOT RUN。详见 `docs/task-registers/02-READER-805.md`。

---

# 第二类最新迁移补记｜804

- 第二类任务804：修复动画格式有界探测的 false-negative。PNG 在 acTL 前遭遇 chunk 数/字节扫描上限、WebP 声明的 chunk 跨越 1MiB 探测前缀时，之前可能把未检查完整的图片误判为静态图；现在区分已确认静态与探测不完整，遇到仍有未扫描数据的情况 fail-closed 回 WebView。新增延迟 acTL、超大 PNG 元数据、超大 WebP chunk 回归源码。NOT RUN。详见 docs/task-registers/02-READER-804.md。

---

# 第二类最新迁移补记｜803

- GIF 之外，APNG 与动画 WebP 也不再被 BitmapFactory/Glide.asBitmap 静态化：data URI、远程缓存、EPUB/MOBI 归档共用有界字节签名识别；静态 PNG/WebP 不误回退。回归源码已补，NOT RUN。详见 docs/task-registers/02-READER-803.md。

---

# 第二类最新迁移补记｜802

- EPUB/MOBI 无扩展名归档 GIF 也通过只读 ImageInfo(size,isGif) 保留格式元数据，Resolver 在 Canvas 发布前 fallback；EPUB cover、MOBI/KF8/PDB 与缓存文件同一字节探测。回归源码已补，NOT RUN。详见 docs/task-registers/02-READER-802.md。

---

# 第二类最新迁移补记｜801

- 普通远程/缓存 GIF 也不再进入 Glide.asBitmap 静态帧 Canvas 链：先按 URL path 扩展识别，尺寸解析后再按缓存文件 GIF87a/GIF89a 签名兜底；命中即回 WebView 保留动画。回归源码已补，NOT RUN。详见 docs/task-registers/02-READER-801.md。

---

# 第二类最新迁移补记｜800

- GIF data:image 不再进入 Glide.asBitmap 的静态帧 Canvas 链；可见 GIF 保留 WebView 浏览器动画兼容。PNG/JPEG/WebP 原生路径不变。回归源码已补，NOT RUN。详见 `docs/task-registers/02-READER-800.md`。

---

# 第二类最新迁移补记｜799

- raster data:image 的 Base64 输入现在先校验字符集、padding 与长度，仅接受 ASCII 空白换行；拒绝 Android Base64 默认解码器原先可能忽略的垃圾字符，并在解码前估算字节上限。非法资源继续 WebView fallback。回归源码已补，NOT RUN。详见 `docs/task-registers/02-READER-799.md`。

---

# 第二类最新迁移补记｜798

- 有界 PNG/JPEG/GIF/WebP raster data URI 已接入 Canvas 尺寸测量与最终 bitmap 解码；同一字节解析器，限制输入/像素规模；SVG、未知 MIME、损坏或超限继续 fallback。回归源码已补，NOT RUN。详见 `docs/task-registers/02-READER-798.md`。

---

# 第二类最新迁移补记｜797

- 可见的 `data:image/*` 正文资源不再进入仅支持书籍文件/书源下载的 ImageProvider 尺寸预取；在 Canvas 发布前切回现有 WebView HTML 兼容路径，隐藏图片仍不触发回退。回归源码已补，NOT RUN。详见 `docs/task-registers/02-READER-797.md`。

---

# 第二类最新迁移补记｜796

- 普通 TEXT 正文图片的显式 `alt=""` 已补齐 planner → inline/standalone measured image → 宿主朗读投影回归；缺失 alt 仍为 null，装饰图片不朗读，混排时保留有描述图片。NOT RUN。详见 `docs/task-registers/02-READER-796.md`。

---

# 第二类最新迁移补记｜795

- HTML `alt=""` 与缺失 alt 现在分开保留；显式装饰性图片不再产生无意义 TalkBack 节点/宿主朗读标签，但存在预览或书源点击动作时仍保留可操作节点。详见 `docs/task-registers/02-READER-795.md`；回归源码已补，NOT RUN。

---

# 第二类最新迁移补记｜794

- 安全 inline SVG 的 `title` 与 `desc` 现在合并进入 Canvas 图片 alt，补齐 TalkBack 图片节点的名称与描述；仅静态审查，验证 NOT RUN。详见 `docs/task-registers/02-READER-794.md`。

---

# 第二类最新迁移补记｜793

- MathML `mfenced` 的 `open`、`close`、`separators` 属性已进入 Canvas Spanned/TagHandler 生产链；有界校验、source-map anchor 与超限 fallback 见 `docs/task-registers/02-READER-793.md`。
- Android 回归源码已补；验证 NOT RUN。旧阅读器与 WebView fallback 保留。

---

# 第二类专属编号 792｜迁移 ruby-position:over 与 ruby-align:center 默认样式到 Canvas

- 简单单注音 ruby 的 inline style / stylesheet 仅接受 `ruby-position:over` 与 `ruby-align:center`，与现有 RubySpan 的注音上置、居中绘制一致；source UTF-16/sourceLayoutMap 不变。
- 非默认位置/对齐、其它 ruby 子树样式、复杂结构与不受支持 selector 继续 fail-closed 到 WebView。JVM projection 与 Android parser 回归源码已补，NOT RUN。详见 `docs/task-registers/02-READER-792.md`。

---

# 第二类专属编号 791｜将安全单注音 HTML ruby 迁入 Canvas

- 活动 HTML ruby 的简单单注音结构进入 Spanned ReplacementSpan → measured HTML column → Canvas；base/rt 同列，注音绘制在上方并参与行高测量，source UTF-16 stream 保持不变。
- 复杂/嵌套 ruby、多注音、ruby 专属 CSS 与非文本节点 fail-closed 到 WebView；回归源码已补，NOT RUN。详见 docs/task-registers/02-READER-791.md。

---
# 第二类专属编号 790｜收紧 CSS box shorthand 数值上限与 inline fail-closed

- projection 与 parser 的 px/pt box inset 数值上限统一为 4096；inline 上产生非零盒模型几何的 margin/padding shorthand 和四边 longhand fail-closed，即使 right side 为零；全零 no-op 不误判为布局几何。
- profile→Canvas 回归改用非零 shorthand，另覆盖 4097px/pt 与 inline margin:4px 0 负例；源码已更新，NOT RUN。详见 docs/task-registers/02-READER-790.md。

---

# 第二类专属编号 789｜修复盒模型 longhand 零值标记的声明顺序

- 日期：2026-12-28；基线 main `06d043f45f0f1e9f32d87175565d608b0c3001a0`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复：margin/padding 的 left/top/bottom 六个 longhand 零值声明记录对应 no-op marker；后续非零同属性声明清除该 marker，并清除对应 shorthand marker，保持最终盒模型几何和声明顺序。
- 回归：parser instrumentation 断言六个零值 marker 确实存在、同属性非零覆盖后 marker 消失且合成左 inset 为最终值；任务788 shorthand reset 回归仍覆盖完整四边清理。
- 状态：源码与回归源码已补；NOT RUN。旧阅读器/WebView fallback 保留。详见 `docs/task-registers/02-READER-789.md`。

---

# 第二类专属编号 788｜修复 margin/padding shorthand 覆盖残留 longhand no-op 标记

- 日期：2026-12-28；基于 main `d1d9395cdba9391c2f3558b5986055429670caf4`；承接任务787；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复：margin/padding shorthand 重置对应四边时，清除该组所有旧 longhand `CssDefaultNoOpSpan` 标记，防止先前的零值声明在后续非零 shorthand 后残留；两组独立处理。
- 回归：扩展 parser instrumentation，覆盖先前八个零值 longhand 后应用非零 shorthand，断言不残留边级或 shorthand no-op 标记。
- 状态：源码与回归源码已补；NOT RUN。旧阅读器/WebView fallback 保留。详见 `docs/task-registers/02-READER-788.md`。

---

# 第二类专属编号 787｜迁移非零 margin/padding shorthand 到 Canvas

- 日期：2026-12-28；基于 main `063cb01dd81f219c4933263393089266cadbca7e`；承接任务786；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- CSS gate/parser 支持 1–4 值非负 px/pt/zero shorthand，按 top/right/bottom/left 展开，保留 shorthand reset 与后续 longhand 覆盖；左右缩进接入 LeadingMarginSpan/StaticLayout rightIndents，上下间距接入现有首末行模型，保持 UTF-16 source map。
- JVM projection、parser instrumentation、measured Canvas producer 回归源码已补；NOT RUN。详见 `docs/task-registers/02-READER-787.md`。

---

# 第二类专属编号 786｜迁移 CSS 非零右侧 margin/padding 到 Canvas 行布局

- 日期：2026-12-28；基于 main `f1b8cb5a2cef617b3cd77dd3c961ffaf20fe5b8d`；承接任务785；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游契约复核：固定版本 Legado 的 HTML 阅读路径使用 Spanned/StaticLayout 处理 HTML 块；本任务保留原始 HTML/source UTF-16 映射，不把局部盒模型误作全局宽度。

## 生产调用链

- 实际业务闭环：`SourceBookActivity` 原生阅读路径取得 `ReaderCssDocument.nativeCss()`；该方法调用 `renderNativeRules()`，结果写入 `LegadoPageLayoutInput.additionalCss`，经 `LegadoPageReaderLayoutCoordinator` → `LegadoPageChapterBodyLayoutProducer` → `LegadoPageHtmlLayoutProducer` → `LegadoPageHtmlSpannedParser` 生成右侧 span，再由 `StaticLayout.Builder.setIndents(null, rightIndents)` 测量并输出 Canvas HTML columns。任何超出支持边界的情况沿既有 unsupportedReason/协调器门禁回到 WebView，不发布部分 Canvas 页面。
- 固定上游细节：固定版本 `TextChapterLayout.kt` 使用 `StaticLayout.Builder.setIndents(null, HangingLineWidth.rightIndents(...))`；`HangingLineWidth.kt` 明确指出数组短于最终行数时会重复末项，因此本迁移按 Spanned UTF-16 最大行数预留数组，并用后续未缩进段落回归锁定不串段。
- `ReaderCssDocument.renderNativeRules` 放行有界非负 `margin-right` / `padding-right` px/pt longhand；零百分比仍按无操作值放行。非零 `margin` / `padding` shorthand、非零百分比及不支持单位继续 fail-closed。
- `LegadoPageHtmlSpannedParser` 按 CSS 声明顺序维护 margin-right/padding-right；`margin:0` 只清除 margin 四边，`padding:0` 只清除 padding 四边，后续 longhand 可重新覆盖。两项右侧值相加为 `CssRightInsetSpan`，不插入字符、不改变 source/layout map。
- 只有 p/div/blockquote/pre/list/heading/sectioning 等块级元素的 CSS span 才生成右侧几何；行内 span、伪元素和不能确认块级语义的标签继续 fail-closed，避免把 inline margin 错当成整行缩进。
- `LegadoPageHtmlLayoutProducer` 从右侧 span 的 UTF-16 范围计算每一行 trailing indent，使用 `StaticLayout.Builder.setIndents(null, rightIndents)` 只设置物理右缩进，保留既有 LeadingMarginSpan 左侧排版链；依据重新排版后的行边界迭代至稳定。缩进数组预留 UTF-16 最大行数，避免 StaticLayout 数组不足时重复末项污染后续段落。多个段落可各自设置右侧间距。
- 右侧 span 若不能与完整行边界对齐、无换行布局需扩宽、与左侧 LeadingMarginSpan 合计耗尽行宽、实际测量列超出右侧内容边界或重排不收敛，明确 fallback；同一块级范围若同时使用百分比 text-indent，也因其基准宽度随右侧 inset 改变而明确 fallback；justify 与水平线终点同步扣除当前行右缩进。旧阅读器主体与 WebView fallback 保留。

## 回归源码

- JVM projection：非零 px/pt right longhand 接受；非零 shorthand、非零百分比拒绝。
- Parser instrumentation：right margin/padding 相加、margin/padding shorthand 各自 reset、stylesheet cascade、零百分比 no-op 和 inline element fail-closed。
- 端到端 instrumentation：用户 CSS profile native projection → parser additionalCss → measured producer → Canvas HTML columns，确认真实换行收窄且 UTF-16 source map 不变。
- Producer instrumentation：多段独立右缩进参与 StaticLayout 重排、后续未设置右 inset 的段落不继承前段末项缩进、超宽图片不越过右侧内容边界、百分比 text-indent 冲突 fallback、UTF-16 source map 长度不变、行内范围 fallback。

## 边界与验证

- 仅支持可与完整行边界对齐的块级右侧 inset；行内/复杂范围、非零 shorthand 和非零百分比仍走兼容 fallback。
- 本轮未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；未访问服务器或修改原始 APK/原始数据。

---

# 第二类专属编号 785｜迁移零 margin/padding shorthand 与右侧零值

- 日期：2026-12-28；基于 main `ab6082e31976524c97792d3d5613c0062d1739cf`；承接任务784；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 生产调用链

- ReaderCssDocument native projection 与 HTML Spanned parser 接入 margin:0/0px/0pt/0%、margin-right 同值，以及 padding:0/0px/0pt/0%、padding-right 同值。
- shorthand 按 CSS 声明顺序重置 parser 已解析的 left/top/bottom inset；随后出现的 longhand 仍可覆盖，先出现的 longhand 会被后续 shorthand 清零。right 方向仅接受零值，不引入未实现的 trailing inset。
- 所有零值记录为 CssDefaultNoOpSpan；不插入空格/字符，不改变盒子宽度、段落测量或 UTF-16/source-layout map。非零 right inset 与非零 shorthand 继续 fail-closed。

## 回归源码

- JVM CSS projection 覆盖零 shorthand/right side 接受与非零值拒绝。
- Parser instrumentation 覆盖 no-op marker、shorthand/longhand 声明顺序和非零值 fail-closed。
- Producer instrumentation 覆盖 margin/padding 零 shorthand 与 right-side 零值组合进入 Canvas。

## 边界

- 仅迁移零值；非零 margin-right/padding-right 与非零 margin/padding shorthand 仍走 WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。

---

# 第二类专属编号 784｜进入脚本必需的 WebView fallback 前保存 Canvas 阅读位置

- 日期：2026-12-28；基于 main `63bc2ff0609d0686ab0118c1bad90e7047f088de`；承接任务783；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 缺口与修复

- `scheduleNativePageLayout()` 的 DOM 注入必需分支早于普通 Canvas rerender 的位置保存分支；当当前章节已经由 Canvas 显示，随后因页面脚本策略变化必须切换到 WebView fallback 时，旧分支直接加载 DOM 文档，可能丢失当前 Canvas viewport/source anchor。
- 在进入脚本必需 fallback 前，复用同一套 `preserveReaderPositionForRerender()`；仅当不是替换预览、当前 Canvas 确实活跃且布局身份仍匹配时保存，随后再创建/恢复兼容 WebView。保存路径同时记录 DOM fallback viewport anchor 与原生进度，不引入第二份位置状态。
- 替换预览期间不持久化临时正文位置；首次加载时 Canvas 未活跃则保持原流程。

## 生产调用链与回归

- `scheduleNativePageLayout → requiresWebViewForUrl → preserveReaderPositionForRerender → nativeParagraphViewportSnapshot/persistNativePagePosition → restorePendingNativeFallbackViewportIfReady → LegacyReaderDocumentAdapter`。
- 新增 Activity contract，锁定脚本 fallback 分支先保存当前 Canvas viewport，再恢复 WebView；并确认保存路径写入 native fallback anchor 与原生进度。

## 边界

- 不改变脚本匹配、注入时序、WebView JS lease、DOM anchor 格式或历史进度 key；不改变 Canvas 不支持内容的 fail-closed 策略，不删除旧阅读器主体或 WebView fallback。
- 仅完成源码与回归源码静态审查；未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK，未访问服务器或操作原始 APK/数据。

---

# 第二类专属编号 783｜迁移 background-clip:border-box 默认值

- 日期：2026-12-28；基于 main 212e9955284e35fc73c9212ff5206a8745e948dc；承接任务782；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。

## 生产调用链

- ReaderCssDocument allowlist/native projection 接入 background-clip，仅放行 CSS 初始值 border-box；HTML Spanned parser 将声明记录为 CssDefaultNoOpSpan，inline/stylesheet 均可进入 Canvas measured producer。
- border-box 不改变当前 Canvas 的矩形默认绘制或文本度量；不创建裁切/替换 span，不修改正文字符及 source/layout UTF-16 map。
- padding-box/content-box/text 等实际改变背景绘制边界的值继续 fail-closed。

## 回归源码

- JVM CSS projection 覆盖 border-box 接受与 padding-box/content-box/text/inherit 拒绝。
- Parser instrumentation 覆盖 inline/stylesheet no-op marker 及其它 clip 值拒绝。
- Producer instrumentation 覆盖 background-image:none + background-clip:border-box 组合进入 measured Canvas columns。

## 边界

- 仅迁移默认 border-box；其它 clip geometry 仍走 WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。

---

# 第二类专属编号 782｜恢复任务779的无阴影与零边框默认值

- 日期：2026-12-28；基于 main `6c55ca46665756e55f43927a175c3a901eb97c5d`；修复任务779能力被后续提交回退的问题；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 缺口与修复

- 任务779曾迁移 `box-shadow:none`、零 `border-radius` 与零 `border-width`，但后续 unicode-bidi 变更将它们从 native supported/value gate 与 Spanned parser 删除，并移除对应 JVM/parser 回归；CSS profile allowlist 和任务779既有 Canvas producer 回归仍保留，造成 CSS profile → parser → measured Canvas 的生产链断裂。
- 恢复 native supported set/value gate 与 parser no-op marker；仅接受 `box-shadow:none`、`border-radius:0|0px|0pt|0%`、`border-width:0|0px|0pt`。可见阴影、非零圆角/宽度和其它语法继续 fail-closed。
- 恢复 JVM projection 与 parser instrumentation 回归，沿用已有 profile-to-Canvas producer 回归。

## 边界

- 不创建绘制/度量 span，不改变正文、布局几何或 UTF-16 source/layout map；不扩大任务779支持范围。
- 未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。

---

# 第二类专属编号 781｜迁移无背景图层时的 background 默认值

- 日期：2026-12-28；基于 main `6c55ca46665756e55f43927a175c3a901eb97c5d`；承接任务780；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 用户 CSS profile/native projection/parser 仅放行 `background-repeat:repeat`、`background-position:0% 0%`、`background-size:auto`、`background-attachment:scroll`、`background-origin:padding-box`；与 `background-image:none` 组合时不创建背景图层或资源请求。
- 非默认 repeat/position/size/attachment/origin 与 URL/gradient 背景图层继续 fail-closed。
- 回归源码覆盖 JVM projection、inline/stylesheet parser 与 measured Canvas columns。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。

---

# 第二类专属编号 780｜迁移 background-image:none 默认声明

- 日期：2026-12-28；基于 main `7d47e651eb02767d818e0d1f7d662b80937c3e64`；承接任务779；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 用户 CSS profile/native projection/parser 仅放行 `background-image:none` no-op；不创建背景图层或资源请求，不改变正文、布局或 UTF-16 source/layout map。
- URL、gradient 与 `inherit` 继续 fail-closed；背景图层解析、加载和绘制尚未迁移。
- 回归源码覆盖 JVM projection、inline/stylesheet parser 与 measured Canvas columns。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。

---

# 第二类专属编号 778｜迁移 unicode-bidi:normal 显式默认声明

- 日期：2026-12-28；基于 main 3d8c563fc5531c692e1c8b00c4489a756656803e；承接任务777；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。

## 生产调用链

- ReaderCssDocument 用户 CSS allowlist/native projection 与 HTML Spanned parser 接入 unicode-bidi:normal，作为不创建 embedding/isolation 状态的 no-op；parser 通过 CssDefaultNoOpSpan 保留属性与 CSS nesting depth，inline/stylesheet 可进入 Canvas measured pipeline。
- embed、bidi-override、isolate、isolate-override、plaintext、inherit 继续 fail-closed；当前 Canvas 没有这些模式的 bidi run 模型。
- 不创建方向或绘制 span，不改变字符、source/layout UTF-16 map、章节位置或 measured columns。

## 回归源码

- JVM CSS projection 覆盖 normal 接受及 embed/override/isolate/plaintext/inherit 拒绝。
- Parser instrumentation 覆盖 inline/stylesheet no-op marker 与其它值 fail-closed。
- Producer instrumentation 覆盖显式 unicode-bidi:normal 的 measured Canvas columns。

## 边界

- 仅迁移 unicode-bidi:normal；需要 embedding/override/isolation/plaintext 的值仍走 WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。

---

# 第二类专属编号 779｜迁移 text-emphasis-style:none 默认声明

- 日期：2026-12-28；基于 main `7d47e651eb02767d818e0d1f7d662b80937c3e64`；承接任务778；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 用户 CSS profile/native projection/parser 仅放行 `text-emphasis-style:none`，通过 `CssDefaultNoOpSpan` 保留范围，不改变 glyph、度量或 UTF-16 source/layout map。
- `filled`、`open`、`dot`、`circle`、`sesame`、`double-circle`、`inherit` 继续 fail-closed；可见强调标记尚未实现。
- 回归源码覆盖 JVM projection、inline/stylesheet parser 与 measured Canvas columns。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。

---

# 第二类专属编号 777｜迁移 text-align-last:auto 默认对齐声明

- 日期：2026-12-28；基于 main `2fc5f61319b795eb61b41277a703dfddaff8f9fd`；承接任务776；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 用户 CSS profile/native projection/parser 仅放行 `text-align-last:auto` no-op；其默认行为跟随 `text-align`，Canvas 保持段落末行不执行 FullJustifySpan，不改变行对齐与 UTF-16 source/layout map。
- `start`、`end`、`left`、`right`、`center`、`justify`、`inherit` 继续 fail-closed；非默认末行对齐策略尚未迁移。
- 回归源码覆盖 JVM projection、inline/stylesheet parser 与 measured Canvas columns。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。

---

# 第二类专属编号 776｜迁移水平排版下 text-orientation:mixed 默认声明

- 日期：2026-12-28；基于 main `fc5135bf51a44f88a7841a6b451cf54de37e228a`；承接任务775；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 用户 CSS profile/native projection/parser 仅接受水平 writing-mode 下的 `text-orientation:mixed` no-op；不改变 glyph、StaticLayout 度量或 UTF-16 source/layout map。
- `upright`、`sideways`、旧式 `use-glyph-orientation` 与 `inherit` 继续 fail-closed；竖排布局仍使用 WebView fallback。
- 回归源码覆盖 JVM projection、inline/stylesheet parser 与 measured Canvas columns。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。

---

# 第二类专属编号 775｜迁移 HTML/CSS 布局中性默认声明

- 日期：2026-12-28；基于 main 195468cca29e844b8bb2772c0077449c3ad57b5e；承接任务774；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。

## 生产调用链

- ReaderCssDocument native projection 与 parser 同步接受一组不会改变当前 Canvas 默认盒模型/可见性的声明：visibility:visible、opacity:1、overflow/overflow-x/overflow-y:visible、box-sizing:content-box、text-overflow:clip、border/各边/border-style:none、outline/outline-style:none。
- parser 将这些声明记录为带 CSS nesting depth 的 CssDefaultNoOpSpan；不创建绘制、度量、裁切或替换 span，因此文本、布局宽高、source/layout UTF-16 map 均不变化。
- 非默认值（hidden、opacity<1、hidden/auto/scroll overflow、border-box、ellipsis、实际 border/outline）继续 fail-closed，避免把需要裁切、透明度、边框或文本截断的 CSS 错误显示为普通文本。

## 回归源码

- JVM CSS projection 覆盖中性默认值接受及非默认值拒绝。
- Parser instrumentation 覆盖每个 no-op marker/property 与非默认值 fail-closed。
- Producer instrumentation 覆盖多个默认声明组合后真实 measured columns 仍完整进入 Canvas。

## 边界

- 仅迁移列明的布局中性默认值；其它 display/尺寸/边框/overflow/透明度行为仍需各自实现或 WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。

---

# 第二类专属编号 774｜迁移 hyphens:manual 的无软连字符安全子集

- 日期：2026-12-28；基于 main 4b9053be7c582c2fcfe7a1df41c59380eb0994d3；承接任务773；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。

## 生产调用链

- ReaderCssDocument native CSS projection 接入 hyphens，仅放行 CSS 初始值 manual；parser 通过带 nesting depth 的 CssHyphensManualSpan 记录声明。none/auto/inherit 不通过 native gate/parser。
- CSS hyphens:manual 在没有软连字符 U+00AD 时与当前 StaticLayout 默认断词行为一致，可直接走 Canvas；一旦实际 Spanned 内容含 U+00AD，producer 明确 fail-closed，避免 Android 与浏览器对 discretionary hyphen 的断行/显示差异造成正文列、进度锚点或 source/layout UTF-16 偏移。
- 不插入或删除字符；source/layout map 与章节坐标保持不变。

## 回归源码

- JVM CSS projection 覆盖 manual 接受及 none/auto/inherit 拒绝。
- Parser instrumentation 覆盖 inline marker/depth 与其它值拒绝。
- Producer instrumentation 覆盖无软连字符进入 Canvas、含软连字符回退。

## 边界

- 仅迁移无 U+00AD 的 hyphens:manual；含软连字符、hyphens:none/auto 仍走 WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。

---

# 第二类专属编号 773｜迁移 direction:ltr 的纯 LTR 安全子集

- 日期：2026-12-28；基于 main 8553fc9027af7c01620ea54c331ab3c4620c7580；承接任务772；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。

## 生产调用链

- ReaderCssDocument 已允许 direction 属性，但 native CSS projection 的 supported/value gate 尚未接入；现在只接受 direction:ltr，并以带 CSS nesting depth 的 CssDirectionLtrSpan 记录有效声明。
- direction:ltr 与原生默认方向一致的前提是 block 不含 RTL strong codepoints 或 bidi embedding/override/isolate controls。measured producer 在 StaticLayout 前扫描实际 Spanned 文本；纯 LTR 内容继续 Canvas，含 RTL/bidi 控制的内容明确 fail-closed，避免 Android first-strong 方向与 CSS 强制 LTR 不一致。
- direction:rtl、auto、inherit 不通过 native CSS gate；不伪造方向 marker、不改正文字符、不改变 source/layout UTF-16 map。

## 回归源码

- JVM CSS projection 覆盖 direction:ltr 接受与 rtl/auto/inherit 拒绝。
- Parser instrumentation 覆盖 inline ltr marker/depth 与 rtl 拒绝。
- Producer instrumentation 覆盖纯 LTR 进入 Canvas、Arabic/RTL 内容使用兼容 fallback。

## 边界

- 仅迁移无 RTL/bidi 控制内容的 direction:ltr；direction:rtl、混合双向文本、bidi 控制符仍走 WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。

---

# 第二类专属编号 772｜迁移 CSS text-transform:none 显式默认声明

- 日期：2026-12-28；基于 main 032de3f196d7a32b3da9b3cc686b20975348174d；承接任务771；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。

## 生产调用链

- ReaderCssDocument 已将 text-transform 纳入 native CSS allowlist，但 Spanned parser 缺少分支；显式 text-transform:none 即使与当前原生字形投影完全一致，也会导致 HTML CSS parse fail-closed。
- parser 现在仅接受 none，将其记为 no-op CSS 声明，使 stylesheet/inline CSS 的显式默认声明通过 native parser，不创建字符转换 span，不改变可见文本、正文 UTF-16、source/layout map 或阅读位置。
- uppercase/lowercase/capitalize/full-width 等实际改变字符映射的值继续 fail-closed，避免 Canvas 文本与源位置错位。

## 回归源码

- JVM CSS projection 覆盖显式 text-transform:none。
- Parser instrumentation 覆盖 inline/stylesheet none、source/layout 长度不变及其它视觉转换值拒绝。
- Producer instrumentation 覆盖 text-transform:none 的真实 HTML measured columns 进入 Canvas。

## 边界

- 仅迁移无视觉变化的 none；实际字符转换仍走 WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。

---

# 第二类专属编号 771｜将显式 writing-mode:horizontal-tb 默认声明迁入 Canvas

- 日期：2026-12-28；基于 main `8fbf5bf716eddad7cea22affb53159193acd7933`；承接任务770；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 缺口与迁移

- `ReaderCssDocument` 已将 `writing-mode` 纳入 native CSS 属性 allowlist，但 HTML Spanned parser 没有对应分支；因此即使声明 `writing-mode:horizontal-tb`（与当前原生水平排版默认模式一致），也会被判为不支持并使整章回退 WebView。
- parser 现在仅接受 `horizontal-tb`，将其记录为有效 no-op CSS 声明，使只有该声明的元素也能通过 CSS span gate；不创建绘制/度量 span，不改变 StaticLayout 的水平行几何、正文字符、source/layout UTF-16 map 或阅读位置。
- `vertical-rl`、`vertical-lr`、`sideways-rl`、`sideways-lr` 与其它未识别值继续 fail-closed；不把竖排内容错误地伪装成水平排版，也不将 `direction`/双向文本语义纳入本任务。

## 生产调用链与回归源码

- native CSS projection → stylesheet/inline CSS declaration cascade → `parseCssSpanSpec` 的水平默认 no-op → Spanned/source-map → measured HTML producer → Canvas。
- JVM CSS projection 回归确认显式 horizontal-tb 保留在 native CSS。
- Android parser 回归覆盖 inline 与 stylesheet 声明、source-map UTF-16 长度不变及 vertical/sideways 拒绝。
- Android producer 回归确认显式 horizontal-tb 的正文仍产生完整 native measured columns。

## 边界

- 仅迁移与现有水平布局完全一致的显式默认声明；真正的 vertical/sideways writing mode 仍走 WebView fallback。
- 未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。
---

# 第二类专属编号 770｜为 Canvas 超宽预格式正文接入横向平移与交互坐标

- 日期：2026-12-28；基于 main `58bd70eab3c4ded012438a38f6277aef81f9492d`；承接任务769；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 生产调用链

- 新阅读器在提交测量章节时汇总所有 page/line/column 的最大 endPx，得到 chapter-wide horizontal overflow extent；按当前 viewport 宽度计算可平移范围。
- Canvas drawPage 对整页内容应用统一 horizontalScrollOffsetPx；覆盖普通/连续滚动/翻页动画/模拟翻页缓存，不改变章节 UTF-16 位置和垂直页高。
- 横向拖动只在真实存在水平溢出且手势以横向为主时接管；从左向右/从右向左均按边界 clamp。到达起始边缘可继续沿原翻页逻辑导航，已经接管的拖动不会误触发页面翻转。
- hitTest、图片/正文列命中、选区句柄、最近文本列、链接/图片无障碍 bounds 全部反向加回水平偏移；双页 left/right side 依据加回偏移后的内容坐标判断，确保横移后逻辑分栏与可见内容一致。
- AccessibilityEvent 提供 scrollX/maxScrollX；节点增加 ACTION_SCROLL_LEFT/RIGHT；横向移动触发同一用户导航回调以解除朗读跟随，并刷新虚拟节点 bounds。
- RTL 超宽 no-wrap 不使用扩大 line box 后错误右对齐；producer 在检测到 RTL paragraph direction 时明确保留 WebView fallback。LTR 纯 pre/nowrap block 由任务769扩大测量宽度、由本任务横向平移接管。

## 回归源码

- 新增 horizontal geometry JVM 回归：最大偏移、左右拖动边界、无溢出、无障碍按 viewport 比例滚动。
- 任务769 producer instrumentation 新增 RTL no-wrap overflow fallback 断言。
- 生产代码覆盖绘制、触摸、命中、选区、链接/图片无障碍与横向滚动动作；未执行验证。

## 边界

- 横向平移是章节级共享偏移，和 WebView document horizontal scroll 的整体移动一致；不保存独立横向阅读进度。
- 仅对任务769支持的纯 LTR no-wrap blocks 接管超宽显示；mixed normal/pre、RTL、leading margin、alignment/full-justify、ReplacementSpan（image/button/MathML）等仍走旧 WebView fallback。
- 未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧 renderer/WebView fallback 保留。
---

# 第二类专属编号 769｜将纯预格式块的超宽长行测量为单行 Canvas 内容

- 日期：2026-12-28；基于 main 379294b45561264bbbba5470c241fb284c186181；承接任务768；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。

## 生产测量链

- 当 HTML block 的所有可见内容都处于最深有效 white-space:pre 或 nowrap marker 下时，measured producer 按整块 Layout.getDesiredWidth 扩展 StaticLayout 的 line box（最大 32,768 px），使显式换行仍分行、超宽长行不被 viewport 强制折行。
- 混合 normal/pre 内容仍使用 viewport 宽度；如果 no-wrap 子段被迫折行则明确返回原有 unsupported reason，不能为了一个 pre 段把同一 HTML block 的普通段落也变成不换行。
- 含水平 leading margin、alignment/full-justify、任何 ReplacementSpan（包括图片/按钮/MathML 替换内容）等块暂不扩宽，继续安全回退；RTL paragraph direction、异常宽度/超过上限也回退。
- 扩宽只改变 StaticLayout 测量宽度，不插入正文字符；source/layout UTF-16 map、章节位置和 measured columns 的文字范围保持不变。

## 回归源码

- Producer instrumentation 将原任务767的超宽 <pre> 预期从错误自动折行/回退更新为 native 单行，断言 measured column 右边界超过 viewport。
- 新增混合 normal + 超宽 pre fixture，确保不能为 pre 扩宽整块后误取消 normal 段落换行；沿用 fitting pre/nowrap 与 UTF-16/TAB 回归。

## 边界

- 本项只解决纯 no-wrap block 的单行测量；章节级 Canvas 水平平移、横向手势、点击/选区/无障碍节点横向坐标已由后续任务770接入。
- 不支持的 mixed blocks/特殊水平布局仍走 WebView fallback；旧 renderer/WebView fallback 保留。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK。

---

# 第二类专属编号 768｜迁移 break-spaces 的安全空白子集到 Canvas

- 日期：2026-12-28；基于 main `744e0343ed47c8961e2a7e9b7dca21d4462cc391`；承接任务767；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 生产调用链

- native CSS projection / HTML parser 接受 `white-space:break-spaces`，source-layout walker 保留普通空格、TAB、显式换行和 form-feed，不执行 normal/nowrap 折叠。
- measured producer 只在 Android StaticLayout 的普通空格断行能等价表达时发布 Canvas：有效 break-spaces run 仅允许不发生自动折行的孤立行内 U+0020 空格；连续/行首/行尾空格、自动折行落在保留空格后、TAB 与 form-feed 均明确回退，避免丢失 CSS 的逐空白断行机会和 trailing-space hanging 宽度语义。
- nested white-space marker 按最深 CSS 深度判定；子元素 normal/pre-wrap 等覆盖不会被父元素 break-spaces 错误扩张。source/layout UTF-16 映射保持原样。

## 回归源码

- JVM native CSS projection 接受 break-spaces。
- Parser instrumentation 验证原始连续空格保留及 break-spaces marker。
- Producer instrumentation 验证无自动折行的孤立内部空格可进入 Canvas；若自动折行落在保留空格后，或出现连续/行首/行尾空格，则明确走 WebView fallback。

## 边界

- 这是保守的原生子集，不宣称完整 CSS break-spaces。连续/边界空格、自动折行落在保留空格后、TAB、form-feed 仍走既有 WebView 兼容路径；旧 renderer/fallback 保留。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK。

---

# 第二类专属编号 767｜迁移 white-space:pre / nowrap 的空白与受限不换行语义

- 日期：2026-12-28；基于 main `2351c648df557a283aa5ae31892a7a47a430ec55`；承接任务766；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 生产调用链修复

- native CSS projection 与 HTML CSS parser 同步接受 `white-space:pre`、`white-space:nowrap`。前者保留空格/TAB/显式换行；后者按 normal/nowrap 规则折叠连续空白和换行。
- HTML5 活动 DOM 中的 `<pre>` 注入最低优先级 user-agent 默认 `white-space:pre` marker；stylesheet/profile 和 inline author declarations 仍按 specificity/order/important 覆盖。template、SVG、MathML 与 noscript 内的伪 pre 不触发默认 marker。
- Spanned white-space marker 传入 source-map-aware walker；原有 UTF-16 映射继续负责实体、CRLF、折叠空白和 TAB 的源坐标，不插入可见字符。
- measured producer 在实际 StaticLayout 建成后按每个字符的最深 CSS marker 找出有效 pre/nowrap run；逐显式换行段检查是否被 viewport 强制拆到多行。没有发生内部折行时直接走现有 StaticLayout → measured columns → Canvas；若 viewport、字体、margin 或嵌套布局导致内部折行，则整块返回明确 `html-white-space-no-wrap-overflows-viewport`，由既有 WebView fallback 保持原语义，不把错误换行显示给用户。

## 回归源码

- JVM CSS projection 覆盖 pre/nowrap 接受及 break-spaces/inherit 拒绝。
- Parser instrumentation 覆盖 CSS pre 保留空白、nowrap 折叠、默认 HTML pre marker、author CSS normal 覆盖默认 pre，以及 marker 存在。
- Producer instrumentation 覆盖 viewport 内 pre/nowrap 进入 Canvas、超宽 HTML pre 明确回退；既有 source/layout UTF-16 与 TAB 回归继续覆盖。

## 边界与后续

- 本项把 viewport 内不发生内部换行的 pre/nowrap 内容接入 Canvas；纯 LTR、纯 no-wrap block 的超宽长行测量与横向平移已由后续任务769/770接管。mixed normal/pre、RTL 与特殊水平布局仍保留 WebView 兼容路径。
- `white-space:break-spaces` 仍 fail-closed；不删除旧 renderer/WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK。

---

# 第二类专属编号 766｜修复超宽预格式段落的 TAB 停靠点覆盖

- 日期：2026-12-28；基于 main `bdcd00c2f770079b25ab7fa9b1044d4a826592bf`；承接任务765；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 根因与生产修复

- 任务764/765 的 TabStopSpan grid 只生成到 viewport 宽度附近。若预格式段落先出现超出 viewport 的不可断词串，再出现 TAB，Android 找不到大于当前水平位置的显式停靠点，会退回平台默认 20px tab increment，导致 CSS 八空格/显式 tab-size 语义失效。
- measured producer 现在使用 `Layout.getDesiredWidth` 估算整个段落的排版宽度，并额外纳入 viewport 与每个 TAB 的间隔余量，生成覆盖超宽前缀的段落级停靠点。
- 保留 512 个 stop 的硬上限；宽度异常、非有限值或需要超过上限时 fail-closed，不让错误停靠结果静默进入 Canvas。
- TabStopSpan 使用段落范围上的 `SPAN_EXCLUSIVE_EXCLUSIVE`，避免在段落边界插入内容时意外扩展 span。正文字符、source/layout UTF-16 长度与坐标不变。

## 实际调用链与回归源码

HTML/CSS parser（CSS 默认 8 或最深 tab-size marker）→ measured producer（当前字体间隔 + 段落宽度上界）→ paragraph TabStopSpan grid → StaticLayout → measured columns → Canvas。
- 新增超宽不可断前缀后接 TAB 的 StaticLayout 回归源码，断言 TAB 后字符仍落在正确的下一个 CSS stop，而非 Android 默认 20px stop；同时锁定原始字符串及 UTF-16 长度不变。
- 沿用既有默认 8-space、显式 tab-size 和混合字体 fail-closed 回归源码。

## 边界与验证

- 此修复只补齐超宽段落的 TAB stop 覆盖，不实现 CSS `white-space:pre` 的全行不换行，也不改变 `pre-wrap`/ `pre-line` 的折叠与换行语义。
- 仅源码静态审查；Gradle/JUnit/Instrumentation/API28/API35/CI NOT RUN，未构建 APK。旧阅读器主体与 WebView fallback 保留。

---

# 第二类专属编号 765｜迁移 CSS tab-size 整数值到 Canvas

- 日期：2026-12-28；基于 main `c1aada95458663a0aed7f1cb482c8b2df3e6107f`；承接任务764；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 生产迁移

- `ReaderCssDocument.renderNativeRules` 与 HTML CSS parser 同步接受 `tab-size` 整数 1–32；0、超界、长度单位、auto、inherit 等值明确拒绝。
- 新增 `CssTabSizeSpan(spaces, depth)`，与 `CssWhiteSpaceSpan` 使用同一 CSS wrapper 嵌套深度。source/layout walker 不插入字符，正文坐标不变。
- `LegadoPageHtmlLayoutProducer.applyPreformattedTabStops` 在每个 TAB 位置查询最深有效 tab-size marker；用 `tab-size × 当前 TAB 字体空格 advance` 计算该段落的 tab stop。没有显式声明时回落 CSS 初始值 8。
- 同段落 TAB 的最终间隔不一致时仍 fail-closed，因为 Android `TabStopSpan` 是段落级停靠表，不能用一个 grid 假装支持同段不同 tab-size。

## 实际调用链

CSS profile / embedded stylesheet / inline style → native CSS gate → CSS cascade wrapper → `CssTabSizeSpan` → measured producer per-TAB style lookup → paragraph TabStopSpan grid → StaticLayout → measured HTML columns → Canvas。

## 回归源码

- JVM CSS projection：1/4/8/32 接受；0/33/4px/auto/inherit 拒绝。
- Parser instrumentation：级联 marker 的 spaces=4、深度选择及 source/layout 长度不变。
- Producer instrumentation：真实 `white-space:pre-wrap;tab-size:4` 的 B 起点等于四个空格 advance，且完整进入 native measured path。

## 边界与验证

- 显式 `tab-size` 仅支持 1–32 整数；CSS 长度值及动态混合字体 tab grids 暂不支持，保持 fail-closed。
- 不改变 CSS 默认八空格行为、pre-line 空白折叠、pre-wrap 自动换行或 HTML `<pre>` 保留字符；不解决 CSS `white-space:pre` 长行不换行。
- 仅源码静态审查；Gradle/JUnit/Instrumentation/API28/API35/CI NOT RUN，未构建 APK。旧阅读器主体与 WebView fallback 保留。
---

# 第二类专属编号 764｜迁移预格式文本的 CSS 八空格 TAB 停靠点

- 日期：2026-12-28；基于 main `465386ac9c5e86e32226c868d6a50010df79dfb7`；承接任务763；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Canvas measured producer 在每个含 TAB 的段落按 TAB 位置的有效 MetricAffectingSpan 计算空格 advance，并建立每 8 个空格宽度一个 TabStopSpan；不插入正文字符，UTF-16/source map 长度不变。
- 同一段落 TAB 的有效字体度量不一致或停靠点数量超出安全上限时明确 fail-closed。
- 回归源码使用 StaticLayout 核对 `A\tB` 中 B 落在八空格停靠点，验证 producer 实际接管 `<pre>`，并覆盖混合字体度量拒绝。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK。
- 下一条第二类专属编号 765。

---

# 第二类专属编号 763｜迁移 CSS white-space:pre-wrap 与 pre-line

- 日期：2026-12-28；基于 main `d686c07e3d0348c95fb4cc18ae125e9a41cd635b`；承接任务762；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Native CSS gate/parser 接受 `normal`、`pre-wrap`、`pre-line`；CSS 声明经继承深度标记写入 Spanned，source-layout walker 在每个正文范围按最深有效声明选择空白策略。
- `pre-wrap` 保留连续空格、TAB 和显式换行，并复用 StaticLayout 自动换行；`pre-line` 折叠水平空白但保留 LF/CR/CRLF 显式换行。HTML `<pre>` 默认保留模式可被 CSS normal 覆盖。
- `pre`（CSS no-wrap）、`nowrap`、`break-spaces` 仍 fail-closed；HTML `<pre>` 的长行仍可能被 StaticLayout 自动换行，不宣称完整 CSS `pre` 等价。
- 回归源码覆盖 native gate、parser 的两种模式/继承覆盖/UTF-16 映射，以及 measured producer 实际 Canvas columns。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK。
- 下一条第二类专属编号 764。

---

# 第二类专属编号 762｜将 HTML <pre> 基础保留空白迁入 Canvas

- 日期：2026-12-28；基于 main `1c06b70176d7579a006b3ca914830a2df772db01`；承接任务761；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 生产迁移：source-layout walker 按活动 `<pre>` 元素作用域切换保留空白模式；空格与 TAB 不折叠，LF/CR/CRLF 映射为保留换行，form-feed 保留原字符；实体 TAB 同样保留。CSS/inline author style 存在时因尚未完成 white-space cascade 计算，继续 fail-closed，不猜测覆盖关系。
- 回归源码：parser instrumentation 锁定重复空格、tab、实体 tab、换行和 source/layout UTF-16 双向坐标；HTML layout producer instrumentation 确认该正文实际进入 StaticLayout/Canvas measured columns。
- 边界：仅迁移无作者 CSS 覆盖的 HTML `<pre>` 基础行为；CSS `pre-wrap`、`pre-line`、`nowrap`、`break-spaces` 与 CSS cascade 继续 fail-closed。未删除旧阅读器主体/WebView fallback。Gradle/JUnit/Instrumentation/API28/API35/CI 未运行，未构建 APK。
- 下一条第二类专属编号 763。

---

# 第二类专属编号 761｜锁定空白折叠后的正文坐标映射

- 日期：2026-12-28；承接任务760；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 扩展 parser instrumentation 回归：精确锁定 `white-space:normal` 连续空格/tab/换行折叠后的 source→layout、layout→source 坐标，以及被折叠空白映射到的布局边界；保护书签、选择、进度和锚点共享 UTF-16 坐标。
- `<pre>`、`pre-wrap`、`pre-line`、`nowrap`、`break-spaces` 仍 fail-closed；未移除 fallback。仅写入测试与任务记录，未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK。详情见 `docs/task-registers/02-READER-761.md`。

---

# 第二类专属编号 760｜将显式默认断行声明迁入 Canvas

- 日期：2026-12-28；基线 main：f342b243a9bca5e78be44cf4e325c32b61e9166a；承接任务759；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 迁移：native gate 与 Spanned parser 仅接受 `word-break:normal`、`overflow-wrap:normal`，作为无绘制语义声明复用 StaticLayout 默认断行与 Canvas/source-map 列投影。
- 边界：非默认断行模式继续 fail-closed；不宣称浏览器与 Android 对所有 Unicode 的断行算法完全等价，不删除 WebView fallback。
- 回归源码覆盖 gate、parser/source map 和 measured HTML producer；仅静态复核，未运行构建/测试/CI。

# 第二类专属编号 759｜将 CSS white-space: normal 显式兼容迁入 Canvas

- 日期：2026-12-28；基线 main：b04f3f4a7702715fec8bb275371727a70d96bef9；承接任务758；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：旧 WebView reader document 默认对 `.reader-paragraph` 声明 `white-space:normal`，CSS profile sanitizer 也允许该属性；native CSS projection/parser 却将它视为 unsupported，导致显式重申默认排版的规则整章回退。
- 迁移：native CSS gate 仅接受 `white-space:normal`；HTML CSS parser 将其识别为无额外绘制 Span 的有效语义声明，复用 Canvas 现有 source-mapped whitespace collapse。文本映射将空格、tab、CR/LF、form-feed 归一为空格并折叠连续空白；NBSP 保留，不改变 UTF-16 source/layout map。
- 安全边界：`pre`、`pre-wrap`、`pre-line`、`nowrap`、`break-spaces` 仍 fail-closed；HTML `<pre>` 元素也保留 WebView fallback，避免折叠其制表符与连续空格。
- 回归源码：JVM native CSS projection 覆盖 normal 接受及其他模式拒绝；Android parser 覆盖 stylesheet、连续空白、实体 tab、NBSP 和 source map；measured HTML producer 覆盖显式 normal 保持 Canvas complete。仅静态复核，未运行构建/测试/CI。

# 第二类专属编号 758｜将 CSS hanging text-indent 从旧 WebView 迁入 Canvas

- 日期：2026-12-28；基线 main：ff586c8efba579656de95da7e1f51fb5dcfcc38a；承接第二类任务 757；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 旧兼容缺口：旧 WebView 支持 CSS `text-indent: <length-percentage> hanging`，当前 native CSS gate/parser 只支持首行缩进；合法 hanging 声明导致整段 HTML 回退旧 renderer。
- 迁移：native gate 与 HTML parser 允许有界 px/pt/em/% 数值及前置/后置单个 `hanging` 标记；px/pt 直接映射为 `LeadingMarginSpan.Standard(first=0, rest=indent)`，em 按元素最终继承字号解析，百分比按 HTML 容器宽度解析。通过现有 Spanned → StaticLayout → measured HTML columns → Canvas 生产链生效，正文 UTF-16/source map 不变。
- 明确边界：`each-line`、未知/重复标记、缺失数值、超界单位继续 fail-closed；不删除 WebView fallback 或旧阅读器主体。
- 回归源码：JVM CSS profile native gate 覆盖语法接受/拒绝；Android parser 覆盖 token 顺序、单位、级联重置与 UTF-16/source map；HTML layout producer 覆盖首行不缩进、续行缩进和源长度不变。按用户当前授权仅静态复核，未运行构建、测试、APK 或 CI。

# 第二类专属编号 757｜View detach 时终止跨挂载的瞬态阅读手势

- `onDetachedFromWindow()` 清理跨 detach 不可能完成的 pending highlight double-tap、双指替换预览 first-touch 时间戳和 pull-bookmark 动画/偏移；保留用户文本选区与可复用 Magnifier 引用。
- 扩展真实 ReaderView host contract；静态审查，未运行验证。详情见 `docs/task-registers/02-READER-757.md`。

---

# 第二类专属编号 756｜宿主销毁时取消待确认高亮双击并清空按下时刻

- `onReaderHostDestroyed()` 在取消长按/释放 Magnifier 后调用 `highlightTapPolicy.cancel()`，丢弃未完成的双击高亮状态；同时将 `downAt` 归零，阻止宿主重建前遗留的按下时间参与双指替换预览资格判断。
- 扩展真实 View host-destroy contract，锁定 pending highlight tap cancellation 与 downAt reset；固定上游 `ReadView.onDestroy → cancelTouchGestures → cancelNonPdfGestures → curPage.cancelHighlightTap` 对照完成。
- 静态审查，未运行验证。详情见 `docs/task-registers/02-READER-756.md`。

---

# 第二类专属编号 755｜永久销毁时回收选区与触摸追踪状态

- `onReaderHostDestroyed()` 在释放 Magnifier 后清空长按/手柄/文本选区/UTF-16 锚点，并终止连续滚动拖动态、重置 active pointer、recycle 并清空 VelocityTracker。
- 仅永久 host destroy 执行彻底回收；普通 `onDetachedFromWindow()` 保持既有可重新挂载语义。
- 扩展 host destroy contract 锁定每项状态清理及 tracker recycle-before-null 顺序；静态审查，未运行验证。详情见 `docs/task-registers/02-READER-755.md`。

---

# 第二类专属编号 754｜释放阅读宿主销毁后的选区放大镜资源

- `LegadoPageReaderView` 在 reader host 永久销毁时先 dismiss 平台 `Magnifier`，再清空缓存引用；普通 View detach 仍只 dismiss，以允许合法重新挂载复用。
- 扩展选区放大镜 contract，覆盖新触摸、多指、禁用、抬起、取消、detach 与 host destroy；确认释放顺序为 dismiss 后置空。
- 静态源码审查，未运行验证。详情见 `docs/task-registers/02-READER-754.md`。

---

# 第二类专属编号 753｜迁移 Canvas 文本选区拖动放大镜

- Canvas 选区 START/END 手柄拖动时调用 API 28 `Magnifier` 放大手指下方正文；不改变 measured column 命中或 UTF-16 selection anchor。
- 新触摸、多指触摸、抬起、取消、View detach、host destroy 和 View disabled 均关闭放大镜；扩展 Activity/View contract，未运行验证。详情见 `docs/task-registers/02-READER-753.md`。

---

# 第二类专属编号 752｜统一自动翻页与阅读锁屏的常亮状态所有权

- 自动翻页运行时优先保持屏幕常亮，取消普通阅读锁屏计时；定时回调二次检查自动翻页状态，防止旧 timer 提前关闭屏幕。
- 自动翻页停止后恢复用户配置的阅读锁屏时长；Activity 销毁时在 ReaderView 停止回调后再次清理 timer 和窗口标志。
- 扩展 Activity contract；仅静态审查，Gradle/JUnit/Instrumentation/API28/API35/CI NOT RUN，未构建 APK。旧阅读器主体与 WebView fallback 保留。详情见 `docs/task-registers/02-READER-752.md`。

---

# 第二类专属编号 751｜迁移双指替换预览与临时正文状态恢复

- 日期：2026-12-28；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 双指替换预览：补齐既有 PreferKey/AppConfig/阅读设置入口；Activity 接管两指长按事件，按相反 replace-rule 状态重新处理原始正文，使用 UTF-16 anchor 映射当前位置，松开/取消/切章时恢复原文和进度快照。图片锚点仅在双侧上下文可验证时重映射；预览位置只存在内存，不写持久化进度键。
- 新增位置与图片锚点映射 JVM 回归、Activity/View/偏好/状态恢复 contract；仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。旧阅读器主体与 WebView fallback 保留。详情见 `docs/task-registers/02-READER-751.md`。

---

# 第二类专属编号 750｜恢复 Legado 九宫格偏好并修正进度比较空值收窄

- 日期：2026-12-28；基线 main：`b1196c27e1b7ac1cc3b16aca0f8cc2ca41f6afde`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 失败证据：Run 51835787244 的 reader JVM job 在 `:app:compileDebugKotlin` 报告 `LegadoPageReaderView.kt` 对九项 `AppConfig.clickAction*` 的引用未解析；Run 51835787167 同 SHA 报告 `ReaderProgressSyncPolicy.kt` 对 nullable `BookProgress` 的属性访问无法通过编译。
- 修复一：在本地 AppConfig 补齐 pinned 上游 `pageTouchClick` 和九个 `clickActionTL/TC/TR/ML/MC/MR/BL/BC/BR` 的读写属性，全部读写既有 DefaultSharedPreferences/PreferKey；默认值逐项对齐 pinned AppConfig（pageTouchClick=0，九项为 2/2/1/2/0/1/2/1/1）。这使 Canvas 九宫格点击配置真正读写用户原有偏好，而不是新增偏好空间。
- 修复二：将 nullable `BookProgress?` 显式收窄为非空 `progress` 局部变量，再按 pinned 比较顺序判断本地/远端章节索引和 UTF-16 位置；不改变比较语义。
- 上游核对：固定版本 `AppConfig.kt` 的九宫格默认值与 `pageTouchClick` 默认值已逐项对照；`BookProgress.kt` 确认字段为 `durChapterIndex` 与 `durChapterPos`。
- 验证：仅完成 GitHub 源码与历史 CI 日志静态核对；本次未运行 Gradle/JUnit/Android instrumentation/CI，未构建 APK。提交使用 `[skip ci]`，不触发验证；此前两个失败 run 仍是失败证据，不能把本修复记作已通过。
- 安全边界：未修改原始 APK/数据、未访问服务器、未修改 workflow、未触发或取消 CI。WebView fallback 和旧阅读器保留。

---

# 第二类专属编号 749｜将多重 CSS text-shadow 从 WebView fallback 迁入原生 Canvas

- 日期：2026-12-28；基于 main 6dae6838c42b2cfc4b15b351ae2d8ae3bbac23f9；承接任务 748。
- 修复：最多 4 层多重阴影进入原生 Canvas；native gate 与 Spanned parser 进行括号/引号安全的顶层逗号拆分和逐层边界校验；HighlightRenderer 在基线变换内按 CSS 层顺序绘制，保留 currentColor、none 继承重置、与 HighlightStyle 阴影共存和 UTF-16 source map。
- 回归源码：覆盖多层 CSS、函数颜色中的逗号、非法层、生产列传递和 Canvas 多 pass。未运行验证。下一条 750。详情见 docs/task-registers/02-READER-749.md。

---

# 第二类专属编号 748｜将高亮规则 JSON 导出限制前移到序列化过程

- 日期：2026-12-28；基于 main 9e29fcb55ca37db68e2d11e5dc9124ea0e54133d；承接任务 747。
- 复核发现：任务747 的导出在 Gson 先生成完整 String/ByteArray 后才检查 8 MiB，虽然阻止了超限文件写出，但没有限制序列化峰值内存。
- 修复：新增受限 ByteArrayOutputStream，Gson 通过 UTF-8 Writer 直接序列化；每次写入前检查剩余容量，达到 8 MiB 即拒绝，避免先构造完整超大 JSON 字符串。导入仍使用任务747的流式字节上限。
- 回归源码：新增 ReaderHighlightRuleFileEncodingBoundsTest，覆盖 UTF-8 精确上限、超限写入中止和非法上限；manager contract 改为锁定 bounded encoder 实际调用。
- 状态：生产导出调用链与回归源码静态复核；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行。
- 下一条第二类专属编号：749。

---
# 第二类专属编号 747｜限制高亮规则 JSON 导入导出的内存边界

- 日期：2026-12-28；基于 main dbacc223bebd9c1b68e742b9e4169d73057ad8a3；承接任务 738/745/746。
- 缺口：全局规则管理页通过 readText() 无界读取用户选择的 JSON，再交给 Gson 建立对象图；超大文件可能造成内存峰值/崩溃。导出同样一次性生成无上限 byte array。
- 修复：新增 UTF-8 bounded reader，在读取期间按字节计数，超过 8 MiB 立即拒绝后再进入 JSON parser；导出在持有 pendingExport 前检查相同字节上限，超限提示缩小选择范围，不截断、不部分导入。
- 回归源码：新增 ReaderHighlightRuleFileBoundsTest，覆盖多字节 UTF-8 精确上限、超限与非正限制；扩展 manager contract 锁定导入/导出都使用同一上限。
- 状态：生产文件读写调用点与回归源码静态复核；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行。
- 下一条第二类专属编号：748。

---
# 第二类专属编号 746｜闭合高亮规则导入导出的 Activity 销毁回调

- 日期：2026-12-28；基于 main a09c4011c495262511a4e490fb3f4b37162701ea；承接任务 738/739/745。
- 缺口：全局规则管理页的 reload/mutate 回调已有 isFinishing/isDestroyed fence，但文件导入和导出完成回调没有；用户在文件操作期间退出 Activity，worker 仍可能把 Toast/刷新操作投递到已销毁 Activity。
- 修复：导入/导出 worker 完成后，main handler 回调先检查 isFinishing/isDestroyed；文件 I/O 与 Room 导入仍完成其已启动操作，但不再访问已销毁 UI。扩展 contract 锁定两个 callback 都有生命周期 fence。
- 状态：对照 reload/mutate 既有生命周期模式做静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK。
- 下一条第二类专属编号：747。

---
# 第二类专属编号 745｜修复高亮规则管理 contract 的编译与实际调用断言

- 日期：2026-12-28；基于 main 1c893b2bf30ee657e6dee975a2aa1a163fb369c5；承接任务 738–739。
- 缺口：SourceChapterHighlightRuleContractTest 使用 assertFalse 却未导入；同时管理页 contract 断言 DAO insert/update(candidate)，但生产实现实际先计算 maxOrder 并调用 insert(candidate.copy(order = nextOrder))，编辑则从 Room 重读 latest 后 update(latest.copy(...))。这会造成测试编译失败及错误的源码契约断言。
- 修复：补齐 JUnit assertFalse import；将 contract 断言改为与真实生产调用一致的候选插入排序和 latest-copy 更新入口，不改业务实现。
- 依赖核对：app/build.gradle.kts 使用 JUnit 4.13.2，assertFalse/assertTrue 均为可用 JUnit API。
- 状态：对照管理 Activity、DAO 方法签名、实体字段及测试断言做静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK。
- 下一条第二类专属编号：746。

---
# 第二类专属编号 744｜修复 MOBI 文本流跨记录 skip 与 EOF 越界

- 日期：2026-12-28；基于 main 96c7c75f670560040abe3f44268a1caea22e2f27；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：MobiBook.getTextRecordInputStream().skip 把 Long 请求强转 Int；负数可能污染 pos/available，超大值可能溢出；恰好跳到文本流末尾时旧代码会把 index 设置为记录总数后仍调用 getTextRecord(index)，越界抛错，违反 InputStream.skip 的非正数/EOF 语义。
- 修复：新增按累计 record end 二分定位的纯函数；skip 对 n<=0 返回 0，按剩余长度限制请求，跨记录直接定位目标记录与记录内偏移；到 EOF 时设置 index=numTextRecords 和空流，不再读取不存在的下一条记录。保持 pos/available 与新流位置同步。
- 上游核对：固定上游 MobiBook 同样使用 n.toInt、二分后无 EOF guard；修复仅改文本流 skip 状态转换，不改压缩记录数据或解码内容。
- 回归源码：新增 MobiBookTextRecordSkipTest，覆盖跨记录边界、当前偏移、Long.MAX_VALUE、负数/零请求、空记录和 EOF；源码 contract 确认生产 skip 使用新 resolver 并设置 EOF。
- 状态：生产调用点与回归源码静态复核；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行。旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：745。

---
# 第二类专属编号 743｜修复 MOBI 文本记录索引越界判断

- 日期：2026-12-28；基于 main 42b6f3d170765f0310d6a991de6efbd5499254bc；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：MobiBook.getTextRecord 的索引保护使用 `index < 0 && index >= numTextRecords`，两个互斥条件以 AND 连接，导致负索引和超出记录数的索引都无法被该保护捕获。
- 修复：新增 validateMobiTextRecordIndex 并在 getTextRecord 访问 PDB 记录前调用，使用 OR 拒绝负索引和 `index >= textRecordCount`，保留 IndexOutOfBoundsException 语义。
- 上游核对：固定上游 MobiBook 同样存在 AND 条件错误；修复不改 PalmDOC 解压算法、记录偏移或合法记录读取。
- 回归源码：新增 MobiBookTextRecordIndexTest，覆盖首/末合法索引、负索引、恰好等于记录数及空记录集。
- 状态：生产调用点与回归源码静态复核；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行。旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：744。

---
# 第二类专属编号 742｜修复 MOBI KF6 同一 section 多章重复正文

- 日期：2026-12-28；基于 main 1ea4e25cc6c615b74d4c65bff2c33554ea3a424b；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：KF6 NCX 的多个目录项可以指向同一个 page-break section 内不同 filepos；旧 getContentKF6 对每个目录项都读取整个 section，且只按 section.href 比较下一章边界，导致同一 section 的章节互相重复正文，或跨到下一章后才停止。
- 修复：新增 KF6 section slice resolver，以当前 TOC filepos 为起点；下一 TOC filepos 位于同一 section 时截断到该位置；下一章位于后续 section 时读取当前 section 剩余部分，并在进入目标 section 前停止。无下一章时保留读取到 section 末尾并继续后续未分章 section 的行为；非法起始位置 fail closed 返回 null。
- 上游核对：固定 KF6Book.getIndexByHref 按 section.end > filepos 定位，KF6Section 保存 start/end/length，原 getSectionText 返回整个 section；原 MobiFile 未按 TOC filepos 切片。本修复只在 MobiFile 章节内容装配层裁切，不改原始 section 解析和编码。
- 回归源码：扩展 MobiFileChapterIdentityTest，覆盖同 section 两章切片、跨 section 边界、无下一章和越界 filepos，并锁定生产路径使用 resolver。
- 状态：生产源码与回归源码静态复核；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行。旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：743。

---
# 第二类专属编号 741｜修复 MOBI KF8 最后一章丢失首个 section

- 日期：2026-12-28；基于 main cc4d7aeec1f0626a7a0adb5b1c547c690708a00d；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：KF8 正文始终先调用 getTextByHref(chapter.url, nextSectionHref)。最后一章没有 nextUrl 时，上游解析器的 next position 为空并返回空字符串；后续 section 循环从 section.next 开始，导致当前章节首个 section 被跳过。
- 修复：生产路径新增 resolveMobiKf8InitialSectionContent；存在可解析的下一位置时保留有界片段读取，最后一章/无效下一位置时读取当前 section 全文；有界读取抛出异常时回退当前 section，避免静默丢失开头正文。
- 上游核对：固定 KF8Book.getTextByHref 在 nextPos 为空时明确返回空串；getSectionText 可读取完整当前 section。修复仅调整 MobiFile KF8 初始 section 选择，不改 KF6、章节拼接顺序或资源解析。
- 回归源码：扩展 MobiFileChapterIdentityTest，覆盖无 next position、正常有界读取、无效范围回退及生产调用链接线。
- 状态：生产源码与回归源码静态复核；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行。旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：742。

---
# 第二类专属编号 740｜修复 MOBI/KF6/KF8 目录章节索引重复

- 日期：2026-12-28；基于 main e07c0b0eeb6459160258c81bf4529f841690515a；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：KF6/KF8 的 TOC append 只把列表位置写进 URL 前缀，却未设置 BookChapter.index；模型默认值为 0，而章节表对 (bookUrl,index) 有唯一约束，多个目录项会发生索引冲突，进度/缓存身份也不唯一。
- 修复：新增生产共用的 appendMobiTocChapter，KF6/KF8 两条路径均通过同一入口追加；以当前列表长度同时设置 index 与 URL 序号，并保留卷节点 skip 标记和前一章节 nextUrl 边界。前置章节已有 index 时继续顺延。
- 上游核对：固定上游 MobiFile 同样遗漏 index 写入；本地修复以 pinned BookChapter 的唯一索引契约和现有 Room 唯一约束为依据，限于 MOBI 目录生成，不改 KF6/KF8 正文段落拼接规则。
- 回归源码：新增 MobiFileChapterIdentityTest，覆盖前置章节后的连续唯一索引、卷节点 skip 语义、nextUrl 以及 KF6/KF8 共用生产追加器。
- 状态：生产源码与回归源码静态复核；Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK 未运行。旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：741。

---
# 第二类专属编号 739｜闭合全局高亮规则管理的数据与生命周期细节

- 日期：2026-12-28；基于 main `486277be5b8a621030f94cb4350e4ba012017a3d`；承接任务738；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对照上游 `HighlightRuleActivity/HighlightRuleViewModel/HighlightRuleAdapter/HighlightRuleEditDialog`，修正管理页操作语义：复制真实创建新 Room 规则（新 UUID、id=0、保留样式/范围/启停/分组并追加排序）；新增规则按 maxOrder+1 排到末尾；编辑时重读最新 Room 实体，只更新表单负责字段，避免用旧列表快照覆盖并发更新的 style/order/UUID。
- 规则超时输入不再静默回退默认值，非法/非正数直接提示；管理页每次 onResume 重读唯一 Room owner。
- 扩展管理页 contract，锁定复制插入、UUID/排序、并发字段保护、超时校验及 onResume reload。
- 静态源码复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK。旧 WebView fallback 保留。下一条第二类专属编号：740。

---

# 第二类专属编号 738｜迁移自动高亮规则全局管理页

- 日期：2026-12-28；承接任务737；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 新增独立 `ReaderHighlightRuleManagementActivity`，接入阅读工具入口与 Manifest；以既有 `HighlightRuleDao` / Room 表为唯一数据源，不另建规则存储。
- 管理能力：按名称/匹配内容/作用范围/分组搜索；全部/未分组/指定分组筛选；新增/编辑规则、完整样式编辑、启停、删除、单条及批量置顶/置底、批量启停/删除、分组创建/重命名/取消分组/移动规则；JSON 导入按 UUID 合并、导出全部或所选。
- 数据一致性：复用 DAO 的 UUID 校验、事务导入和排序；取消分组只清空 group、不删除规则；管理页返回阅读器时 SourceChapterActivity 的 onResume 重新读取 Room 并刷新当前 Canvas。
- 回归 contract 覆盖管理入口、Manifest、Room CRUD/排序/分组/导入导出、样式编辑与返回刷新接线。未运行 Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：739。详情见 `docs/task-registers/02-READER-738.md`。

---

# 第二类专属编号 737｜迁移自动高亮规则完整样式编辑

- 日期：2026-12-28；承接任务736；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 阅读中规则编辑现在可打开完整样式编辑器，覆盖背景颜色/形状、自定义文字色、粗斜体、下划线类型/颜色/宽度/距离、删除线/边框/强调点、阴影、字体路径/大小、字距、水平内边距、PILL padding scale 与 reserveTextSpace。
- 保存时通过 `HighlightRule.applyStyle` 序列化规范化样式，并与匹配规则字段在同一 Room update 中持久化；保留原规则 UUID、scope、group、排序和启停状态，随后刷新当前章节 Canvas。
- 回归 contract 锁定真实 Activity 调用链、全部 HighlightStyle 可编辑字段覆盖与持久化；未运行 Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK。
- 下一条第二类专属编号：738。详情见 `docs/task-registers/02-READER-737.md`。

---



- 日期：2026-12-28；基于 main `367c54e4589ad2252d7fd4caaa277c25df02a237`；承接任务735；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：`HighlightRuleMatcher.RuleMatch` 已返回 `ruleId`，但 `ReaderHighlightMarkup.StyledRange` 和 `LegadoPageHighlightSourceRange/Range` 丢弃该身份；Canvas 只能识别手动高亮，规则高亮虽能绘制，却无法响应旧阅读器的点击/长按/双击触发和规则管理操作。
- 身份迁移：从 matcher 到 native measured range 全链路保留 ruleId（包括 title/body split）；绘制逻辑不变。Canvas 对规则高亮支持与手动高亮相同的 click/longPress/doubleTap/off policy，doubleTap target 同时包含 ruleId；HTML 链接的长按例外保持。
- 操作菜单：SourceBookActivity 通过 Room 的 HighlightRuleDao 查找规则，支持编辑名称/匹配内容/正则/标题正文作用域/超时、启用/禁用、删除和复制；保存/启停/删除后调用既有 refreshHighlightMarkup 重算并刷新当前 Canvas。规则 style、scope、group 等未编辑字段原样保留。
- 范围说明：规则样式本身的编辑和独立全局规则管理页不在本任务；规则管理菜单不假称覆盖完整 HighlightRuleActivity。
- 回归源码：覆盖 ruleId 从 matcher markup 输出、range mapping 到 Canvas hit-test/callback 的链路；覆盖不同 ruleId 不会被误认成同一双击目标；Activity contract 锁定 Room 更新/删除与刷新。
- 验证边界：未运行测试/Gradle/Instrumentation/API28/API35/CI/构建/APK；只做源码静态复核。未访问服务器、未修改原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：737。

---

# 第二类专属编号 735｜迁移已保存高亮的点击/长按/双击触发策略

- 日期：2026-12-28；基于 main `3ff834842b317acb18a192cfaa4862883ff354c1`；承接任务734；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：固定上游 `ContentTextView` 按 `AppConfig.highlightActionTrigger` 区分 click、longPress、doubleTap、off；Canvas 之前对所有已保存文本高亮都在单击时直接弹出操作菜单，未读取触发偏好，长按/双击语义不一致。
- 迁移：AppConfig 接通已有 PreferKey，默认 click。对带 `isSelection` 身份的用户保存高亮，单击立即打开；longPress 模式只在长按打开；doubleTap 模式首击消费、防止误翻页，只有同页/同范围且在系统双击时限与 slop 内的第二击才打开；off 不打开。长按 HTML 链接上的已保存高亮沿用上游例外：trigger 非 off/doubleTap 时先打开高亮菜单；图片长按优先级不变。
- 状态边界：pending double-tap 按 page/range 身份匹配；新章节、章节清理、程序化翻页、长按、滚动/翻页拖动、下拉书签和 ACTION_CANCEL 都清理 pending tap，避免跨章节/跨页或拖动误触发。
- 范围说明：本任务只处理当前 native range model 能识别的用户保存高亮（`isSelection=true`）；规则高亮的 ruleId/管理菜单尚未接入，不宣称规则高亮交互已迁移。
- 回归源码：覆盖 click/longPress/off/doubleTap、目标/时间/slop 不匹配、HTML 链接长按例外；ReaderView contract 锁定实际 hitTest/longPress/配置调用链。
- 验证边界：未运行测试/Gradle/Instrumentation/API28/API35/CI/构建/APK；只做静态源码复核。未访问服务器、未修改原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：736。

---

# 第二类专属编号 734｜迁移旧阅读器长按单词/整段选择偏好

- 日期：2026-12-28；基于 main `68fff91118c925eea6b1c09cb0d45527cab0d344`；承接任务733；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：固定上游 `ReadView.onLongPress` 默认以 `BreakIterator.getWordInstance()` 选中当前段落中的单词；`AppConfig.longPressSelectParagraph` 可切换为选中当前可见段落，`AppConfig.textSelectAble` 可禁用文本选择。Canvas 原实现只选中命中的一个测量列，且未读取这两个既有偏好。
- 迁移：将触摸命中解析为 page/line/typed-column 三元组；新增纯选择策略，按当前 page 的 `isParagraphEnd` 确定段落边界。默认用 BreakIterator 选中命中 UTF-16 位置所在词；整段模式按首/尾有效文本列定位并跳过前导空白缩进。图片长按仍优先处理，即使禁用文本选择也不影响图片操作。
- 配置：在 AppConfig 接通已有 PreferKey；选择能力默认启用，整段长按默认关闭，与固定上游默认值一致。
- 交互收口：每次新长按先清理上一轮文本/搜索选区与拖动锚点；禁用文字选择、空白区长按或图片长按时，抬手不会错误重放上一次选择菜单。
- 回归源码：覆盖跨行单词、整段边界/缩进、相邻段落隔离、无效位置与空白段；ReaderView contract 锁定 Activity 生产触摸调用链、配置读取顺序和旧选区清理。
- 验证边界：未运行测试/Gradle/Instrumentation/API28/API35/CI/构建/APK；仅静态检查提交内容。未访问服务器、未修改原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：735。

---

# 第二类专属编号 733｜将原生阅读器图片长按操作迁入 Canvas

- 日期：2026-12-28；基于 main `d64661e0f40f859bb67ee650cde4f2a21543279e`；承接任务732；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：固定上游 `ContentTextView` 的图片长按会调用 `onImageLongPress(x, y, src)`；`ReadBookActivity` 提供查看、刷新、保存、阅读菜单和选择保存目录。当前 Canvas 的长按统一进入文本选择入口，非文本图片仅被吞掉，Activity 没有图片长按回调，因此新阅读器无法对正文图片执行这些常用操作。
- 迁移：Canvas 在长按命中图片列时触发章节图片回调，并继续消费本次手势，避免抬手再触发图片点击/翻页；普通文本长按仍走原 UTF-16 文本选择流程。Activity 接入同一真实回调，提供查看、刷新、保存、阅读菜单和选择保存目录。
- 数据与生命周期：预览复用章节图片 anchor 与 source-origin；刷新先通过 `ImageProvider.clearImage(book, source)` 清除书籍级图片缓存，再清空 Canvas 图片请求/位图缓存并重载可见图片；保存使用 `ImageProvider.cacheImage(book, sourceExpression, source)` 走书源鉴权/图片解码路径，再写入既有 `HandleFileContract` 选择的目录。书源、书籍、章节 URL 与保存任务 generation 均做核对；Activity 销毁时取消异步任务。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，新增 Activity 图片长按/保存/刷新 contract，锁定 Canvas 命中分流、动作回调、source-aware cache、目录选择、generation 与可见图片刷新闭环。
- 验证边界：只做源码静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI/构建/APK。未修改 workflow、未访问服务器、未操作原始 APK/数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：734。

---

# 第二类专属编号 732｜旧 WebView fallback 仅路由顶层导航

- 日期：2026-12-28；基于 main `3b8a2ceb303bf41b5b01097e8b65fa0103084010`；承接任务731；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：现代 `shouldOverrideUrlLoading(WebResourceRequest)` 对所有请求都调用 Activity 导航路由，没有检查 `isForMainFrame`。嵌入章节中的 iframe/子框架导航会被当成主文档链接拦截，可能破坏旧章节中嵌入内容的加载与交互。
- 修复：WebView 已销毁仍拒绝导航；现代 callback 对明确的子框架请求返回 `false`，交由 WebView 自己加载；仅主框架请求进入既有 Activity 安全路由。请求为空/URL 无效仍 fail-closed；旧字符串 callback 保持原行为。
- 回归源码：扩展 `SourceChapterReadAloudHostContractTest`，锁定子框架 guard 先于 URL 解析和 Activity dispatch，且销毁/无效请求仍被拒绝。
- 上游对照：固定 Legado `ReadBookActivity.kt` 未提供对应的 Badcat 顶层 Activity 路由实现；该边界属于 Android `WebResourceRequest.isForMainFrame` callback 契约，不改 Legado 规则/正文数据语义。
- 验证边界：仅进行源码静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI/构建/APK。未修改 workflow、未访问服务器、未操作原始 APK/数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：733。

---

# 第二类专属编号 731｜将旧书签跳转优先迁入原生 Canvas

- 日期：2026-12-28；承接任务730；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：旧书签跳转在 Canvas 尚未 ready/active 时无条件切到 WebView，即使书签已有可解析的 UTF-16 source position 或原生 page index，也会唤醒旧 renderer；历史 DOM paragraph ID 虽可在 Activity 中映射到源位置，却只在 Canvas 已 active 时使用。
- 迁移：书签点击先建立章节 URL fenced 的 pending navigation；Canvas 正在布局时等待其发布，原生布局成功后优先按 UTF-16 source position 映射到 layout 并定位，其次使用保存的 native page。成功时将旧 paragraph-only bookmark 升级持久化为 `_position_utf16`，以后不再依赖 DOM paragraph ID。
- Fallback：仅当当前章节的原生布局门禁实际回退、或书签缺少可用 source/native page 锚点时，才把同一 pending bookmark 交给既有 WebView bookmark adapter；保留旧像素 scrollY、paragraph ID/offset、书签 key 和原 document fences。章节切换会清理过期 pending request。
- 回归：更新 native bookmark contract，新增 Activity contract 锁定“书签点击→pending→Canvas layout publish→Canvas 定位/持久化”与“原生 fallback 后才调用 WebView restore”，并验证章节 fence。
- 验证边界：源码静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI/构建/APK。未修改 workflow、未访问服务器、未操作原始 APK/数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：732。

---

---

---

# 第二类专属编号 728｜对齐连续滚动 ACTION_CANCEL 的上游惯性收尾

- 日期：2026-12-28；基于 main `f734849a533733ec38de2eae9885f7096fe579eb`；承接任务727；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游 `ScrollPageDelegate.onTouch()` 对 ACTION_CANCEL 无条件调用 `onAnimStart()`，使用 MOVE 阶段已采样的默认 `yVelocity` 启动惯性滚动；Canvas 原先仅在 `scrollDragging` 已成立时启动，丢弃未越过 slop 手势的取消速度历史。
- 修正：连续滚动 ACTION_CANCEL（排除 Canvas 下拉切换书签）现在始终调用既有 `startScrollFling(yVelocity)`，然后再清理 dragging、pointer 和 VelocityTracker。
- 回归源码：contract 锁定 fling 不依赖 `scrollDragging`、先于手势状态回收，并保留书签下拉取消的隔离。
- 边界：不改 ACTION_UP 点击/轻扫、MOVE 采样、pointer/slop、fling bounds 和滚动进度；旧 renderer/WebView fallback 保留。运行验证未执行。
- 下一条第二类专属编号：729。

---

- 日期：2026-12-28；基于 main `aab58ff1d730a6703f1f03d114fb2cc407cc3340`；承接任务726；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核任务726发现 ACTION_DOWN 的直接 Scroller 中止/dragging reset 与既有 `cancelPageTurn()` 重复；后者已负责 Scroller forceFinished、dragging/pointer 清理及 VelocityTracker 回收。
- 修正：移除 ACTION_DOWN 重复状态重置，以 `cancelPageTurn()` 作为共享取消入口；新 VelocityTracker 在共享取消之后创建，当前 offset 不变。
- 回归源码：contract 锁定 ACTION_DOWN → cancelPageTurn → 新 VelocityTracker，以及共享入口内 forceFinished → dragging reset；禁止在 ACTION_DOWN 再复制该逻辑。
- 边界：仅收敛状态所有权，不改变手势行为和任务720–726既有 pointer/velocity/slop/fling 语义；旧 renderer/WebView fallback 保留。未运行验证。
- 下一条第二类专属编号：728。

---

# 第二类专属编号 726｜新触摸开始时中止仍在运行的连续滚动惯性

- 日期：2026-12-28；基于 main `064bd51942039969b113a5b7f7846d5b1d437dee`；承接任务725；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复：连续滚动模式 ACTION_DOWN 先 `scrollScroller.forceFinished(true)` 并清除旧 `scrollDragging`，再初始化新触点/VelocityTracker；新手势从当前 scrollOffset 接管，不再与上一轮 fling 竞争。
- 回归源码：新增 ReaderView contract 锁定中止旧 fling、复位 dragging 早于新 VelocityTracker 初始化；未运行验证。
- 边界：仅补齐 ScrollPageDelegate.abortAnim 的新触摸接管语义；任务720–725的 pointer、采样、速度、slop 和首帧偏移契约保持。旧阅读器主体/WebView fallback 保留。
- 状态：生产代码与回归源码已更新；静态源码复核，运行验证未执行。
- 下一条第二类专属编号：727。

---

# 第二类专属编号 725｜修正连续滚动首次越过 slop 时的首帧偏移语义

- 日期：2026-12-27；基于 main `32af7043cb1e5d9e8c69eb5eeb114c44599ca003`；承接任务724；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复：普通阅读首次 ACTION_MOVE 越过 slop 时只重设 event.x/event.y 起点和当前 offset baseline，不应用该首帧 delta；后续 MOVE 才更新 scrollOffsetPx。对应 pinned isMoved → setTouchPoint → setStartPoint 顺序。
- 回归源码：ReaderView contract 锁定首次起点重置先于 offset 更新，并验证首次重置与后续 offset 更新分支分离。验证未运行。
- 边界：长截图 isLongScreenShot 特例不属于 Canvas 普通阅读；任务720–724的指针交接、采样、速度、slop 和兼容回退保持。旧阅读器主体/WebView fallback 保留。
- 状态：生产代码与回归源码已更新；静态审查，验证未运行。
- 下一条第二类专属编号：726。

---

# 第二类专属编号 724｜将连续滚动速度采样前移至滑动阈值判断之前

- 日期：2026-12-27；基于 main `f61f17cbfc9f0ed1ac2d5099f950381bbffe2416`；承接任务723；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复：每个连续滚动 ACTION_MOVE 进入分支即 addMovement + computeCurrentVelocity(1000)，先于 active pointer lookup 和 Euclidean slop gate；不再只采样 scrollDragging 后的 MOVE。
- 回归源码：更新 ReaderView contract，锁定采样早于 pointer lookup/slop gate，且 scrollDragging 内无重复采样。验证未运行。
- 边界：仅恢复阈值前 MOVE 速度历史；任务720–723指针交接、起点重置、slop、默认 yVelocity pointer ID 0 与滚动几何保持。旧阅读器主体/WebView fallback 保留。
- 状态：生产代码与回归源码已更新；静态审查，验证未运行。
- 下一条第二类专属编号：725。

---

# 第二类专属编号 723｜对齐连续滚动 fling 的上游速度指针与计算时机

- 日期：2026-12-27；基于 main `8f43c520b03de2fcb609e8519b3e571c39ccb03d`；承接任务722；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：ScrollPageDelegate.onScroll 每次有效 MOVE 先 addMovement 再 computeCurrentVelocity(1000)；onAnimStart 使用 mVelocity.yVelocity（默认 pointer ID 0）。ACTION_UP/CANCEL 不追加 movement 或重新计算。
- 修复：Canvas 在有效 scrollDragging MOVE 中追加 movement 后立即计算 velocity；UP/CANCEL 直接使用 VelocityTracker.yVelocity，不再按 activeScrollPointerId 查询，也不在结束事件重新计算。
- 回归源码：扩展 ReaderView contract，锁定 MOVE 的 add→compute 顺序、UP/CANCEL 的默认 yVelocity 使用及无额外采样/计算。未运行验证。
- 边界：仅校准 fling velocity 的指针选择与计算时机；保留任务721/722的 pointer handoff、MOVE-only sampling、Euclidean slop 和滚动起点语义。旧阅读器主体与按需 WebView fallback 保留。
- 状态：生产代码与回归源码已更新；静态审查，验证未运行。
- 下一条第二类专属编号：724。

---

# 第二类专属编号 722｜迁移连续滚动的欧氏滑动阈值与首次起点重置

- 日期：2026-12-27；基于 main `c60bc4b7b042aa685c675557a823da85dd5534f7`；承接任务721；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复：连续滚动与横向分页共用严格 Euclidean touch-slop helper；连续滚动按配置 pageTouchSlop² 判断，不再额外要求纵向位移占优。首次越阈时先应用当前滚动位移，再以 event.x/event.y 重设 pointer 0 起点和 offset baseline。
- 回归源码：新增共享 touch-slop JVM 测试，覆盖严格边界、横/纵/斜向及 Float→Int 语义；扩展 ReaderView contract 锁定生产门禁和首帧重置顺序。未运行验证。
- 边界：仅迁移连续滚动 drag-start 与首次起点重置；保留任务721 pointer/VelocityTracker 生命周期、fling 与 scroll geometry。旧阅读器主体与按需 WebView fallback 保留。
- 状态：生产代码与回归源码已更新；静态审查，验证未运行。
- 下一条第二类专属编号：723。

---

# 第二类专属编号 721｜对齐连续滚动 POINTER_UP 起点与速度采样生命周期

- 日期：2026-12-27；基于 main `9676dc1517b948e0e942917effacbce0311f530d`；承接任务720；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定 ReadView.setStartPoint(event.x,event.y,false) 每次 POINTER_UP 都把 start/last/touch 坐标重设为 pointer 0；ScrollPageDelegate 后续 MOVE 仍取最后活动 pointer。VelocityTracker 在 ACTION_DOWN 清空、只在有效 ACTION_MOVE/onScroll 采样，pointer down/up 与 ACTION_UP 不追加 movement。
- 修复：Canvas 每次连续滚动 POINTER_UP 无条件将 downX/downY 设为 event.x/event.y 并重置 scrollDownOffsetPx；active pointer ID 仅在自身被抬起时按 lastRemainingPointerIndex 交接。移除 ACTION_DOWN/POINTER_DOWN/POINTER_UP/ACTION_UP 的额外采样和 handoff 清空，改为仅在 scrollDragging 的 ACTION_MOVE 采样。
- 回归源码：更新 POINTER_UP contract，覆盖起点重置先于 active ID 判断、非活动指针抬起也重置基准、活动指针独立交接；新增 VelocityTracker 生命周期 contract，锁定 MOVE-only 采样。现有 helper 测试继续覆盖双指/三指和无效索引。
- 状态：生产代码、JVM contract、第二类索引、quick-start、任务登记与代码进度摘要已同步；未运行 Gradle/JUnit/Instrumentation/API28/API35/第一层 CI/第二层验收/APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：722。

---

# 第二类专属编号 720｜修复连续滚动多指抬起后的活动指针交接

- 日期：2026-12-27；基线 main：826c5a5e9a4719642a730e1313a755e7411c57c3；承接任务719；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：固定 ScrollPageDelegate 在 POINTER_UP 后继续使用最后一个剩余触点；Canvas 活动指针抬起时旧逻辑在 index0/index1 间二选一，三指及以上可能接管错误触点。
- 修复：新增 lastRemainingPointerIndex helper，按 POINTER_UP 事件仍包含抬起指针的规则选取最后剩余触点；同步重设 active pointer、downX/downY、滚动 offset 基准和 VelocityTracker。
- 回归源码：新增 JVM helper 测试覆盖双指/三指及无效索引；扩展 ReaderView contract 锁定生产 POINTER_UP 接线。
- 边界：只改连续滚动多指 pointer handoff；横向分页 centroid/阈值、滚动单指、fling、书签和选择手势不变；旧 renderer/fallback 保留。
- 状态：生产代码、JVM 回归源码、第二类索引、quick-start、完成清单代码进度摘要与任务登记同步；静态复核，验证未运行。
- 下一条第二类专属编号：721。

---
# 第二类专属编号 719｜迁移横向翻页的上游滑动阈值与起点重置

- 日期：2026-12-27；基于 main `ae2455bfa5af6604117e65f75ce47d767a5b25f2`；承接任务718；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复：Canvas 横向翻页使用上游 dx²+dy² 严格阈值；接通 pageTouchSlop 偏好，默认回退 Android scaledTouchSlop；首次越阈时以 centroid 重设拖动起点，首帧偏移归零。
- 回归源码：新增 Euclidean gesture helper JVM 测试，扩展 ReaderView contract；未运行验证。
- 边界：仅迁移横向 drag-start gate 与首次起点重置；不改变连续滚动 pointer lifecycle。旧阅读器主体与按需 WebView fallback 保留。
- 状态：生产代码与回归源码已提交；静态审查，验证未运行。此前 quick-start/任务登记有记录，但索引漏列，本次补齐索引。
- 下一条第二类专属编号：720。

---


# 第二类专属编号 718｜迁移横向翻页的多指焦点跟踪

- 日期：2026-12-27；基线 main：c19e225eafdc2974204e2799e05f2acbf930e149；承接任务717；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 旧阅读器依据：固定上游 `HorizontalPageDelegate.onScroll()` 对所有活动触点计算 focusX/focusY；收到 POINTER_UP 时排除即将抬起的 actionIndex，再以剩余触点平均值计算焦点。拖动起点、方向切换和触摸点均使用该焦点。
- 当前缺口：Canvas 横向 cover/slide/simulation 分支使用 `event.x/event.y`，只读取默认 pointer 0；多指时第二触点移动不参与焦点，pointer 0 抬起/主指切换会造成拖动坐标与旧阅读器不一致。连续滚动分支已有独立 active pointer/VelocityTracker 处理，不应被横向修复改写。
- 修复：增加 `horizontalPageFocus(MotionEvent)`，按上游方式累加所有活动触点坐标；若事件为 POINTER_UP，排除 actionIndex，并以剩余触点数求平均。横向页面拖动的 dx/dy、反向切页重设触点、simulation 当前触点/角点更新统一使用 centroid；连续滚动、选择/书签手势和 ACTION_UP 点击语义不变。
- 真实调用链：MotionEvent.ACTION_MOVE → horizontalPageFocus 聚合活动指针 → Canvas 横向拖动方向/偏移与 simulation 几何 → 任务717反向切页 helper → ACTION_UP 既有 commit threshold/动画 → setPage → Activity onPageChanged/进度持久化。
- 回归源码：扩展 ReaderView JVM contract，锁定 ACTION_POINTER_UP 排除 actionIndex、其余指针平均、横向拖动与反向 helper 使用 focusX/focusY、simulation 使用 centroid。未运行测试。
- 边界：只迁移固定上游 HorizontalPageDelegate 的多指焦点算法；不改 continuous-scroll pointer lifecycle、tap zone、pull-bookmark、selection、动画阈值和章节导航。旧阅读器主体与按需 WebView fallback 保留。
- 状态：生产代码、JVM contract、第二类索引、quick-start 和完成清单代码进度摘要已同步；完成固定上游及本地触摸路径静态复核。Gradle/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK 未运行；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。未写入验证结论。
- 下一条第二类专属编号：719。

---
# 第二类专属编号 717｜迁移横向翻页拖动中的反向切页手势

- 日期：2026-12-27；基线 main：20088984db989468111401c9b09b7429e3717a26；承接任务716；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 旧阅读器行为依据：固定上游 `ReadView.onTouchEvent()` 将横向拖动交给 `HorizontalPageDelegate.onTouch()`；其 `onScroll()` 在当前 NEXT 拖动越过起点反向移动时切换 PREV，在 PREV 越过起点时切换 NEXT，并重设触点起点。此行为允许用户拖动中途改变翻页方向。
- 缺口：Canvas `LegadoPageReaderView.onTouchEvent()` 仅在首次超过 slop 时设置 `pageTurnDirection/pageTurnTargetIndex`；拖动开始后始终沿初始方向钳制 `pageTurnOffsetPx`，手指反向越过起点不能改为相邻反方向页面。
- 修复：在进行中的 cover/slide/simulation 横向拖动中检测 dx 穿越当前拖动原点；仅当反方向相邻页存在时切换 direction/target，重置拖动原点和偏移，按新目标重新请求图片；simulation 模式同步重建对应翻页角与触点。无反向目标时保持原拖动状态，释放仍按原目标的实际偏移决定取消，不制造越界页。
- 真实调用链：触摸 ACTION_MOVE → Canvas ReaderView 当前 drag direction 与 dx → `switchPageDragDirection` 校验相邻页并替换 target → 新目标图片请求/翻页绘制 → ACTION_UP 既有 commit threshold → `finishPageTurn` → setPage → Activity onPageChanged → UTF-16 进度/持久化。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定 NEXT/PREV 反向检测、相邻页边界、拖动原点/offset 重置、新目标图片请求及 simulation 角点同步。未运行测试。
- 边界：只迁移旧横向翻页手势的中途反向能力；不改变连续滚动手势、tap zones、章节上一章/下一章动作、动画提交阈值、页面身份或进度回调。旧阅读器主体与按需 WebView fallback 保留。
- 状态：生产代码、JVM contract、第二类索引、quick-start 和完成清单代码进度摘要已同步；完成静态调用链复核。Gradle/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK 未运行；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。未写入验证结论。
- 下一条第二类专属编号：718。

---

# 第二类专属编号 716｜将完整 HTML ButtonSpan 映射为单一 Canvas 操作列

- 日期：2026-12-27；基线 main：3b205a800079d4a9cec200fd473e5830b10e476c；承接任务715；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：HTML TagHandler 将 button 的完整可见 label 替换为一个跨越整段 label 的 ButtonSpan : ReplacementSpan，但 producer 的逐列循环每次只前进一个 Unicode code point；同一个 ButtonSpan 因而被重复识别，逐字符生成多个 LegadoPageButtonColumn，每个都带完整 label/action，导致一个原生按钮被拆成多个重叠/窄点击目标。原 producer instrumentation 只断言存在任意按钮列，未锁定数量。
- 修复：producer 在 cluster 分组前识别 ButtonSpan，读取真实 span start/end；仅当 span 从当前 index 开始、结束大于当前 index 且不越过当前 StaticLayout 行尾时，才将 next 扩展到完整 span end。无效/跨行 span 进入既有 incomplete/fallback，避免静默丢失或重复分发。随后按完整 ReplacementSpan 几何生成单个按钮列，保持按钮 label/action、章节 UTF-16 位置和既有 Canvas/触摸/无障碍回调不变。
- 真实调用链：HTML button label/action → TagHandler 收集按钮内容并创建单个 ButtonSpan → StaticLayout 测量完整 ReplacementSpan advance → HTML producer 读取 span range 与完整首尾 horizontal → 一个 LegadoPageButtonColumn → ReaderView drawButton / physical tap / accessibility dispatch → Activity button action callback。
- 回归源码：新增 Android producer instrumentation，使用多字中文 label 断言每个 ButtonSpan 只生成一个按钮列、label/action 完整、命中框有实际宽度、章节 UTF-16 next position 不变；新增 JVM contract 锁定 span range 检查、完整 span end 消费和单列分支。
- 边界：仅修复 ButtonSpan 从整段 ReplacementSpan 到 Canvas 操作列的投影；不改变按钮脚本语法、HTML 文本/source map、StaticLayout 测量或按钮回调 owner。旧阅读器主体、必要兼容适配器和按需 WebView fallback 保留。
- 状态：生产代码、Android instrumentation、JVM contract、第二类索引、quick-start 和完成清单代码进度日志已同步；完成静态调用链复查。Gradle/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK 未运行；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。未将验证结论写入总清单。
- 下一条第二类专属编号：717。

---

# 第二类专属编号 715｜按上游字形簇边界生成 HTML Canvas 列

- 日期：2026-12-27；基线 main：c688eb2215658043b76cea64692936e4cc612840；承接任务714；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：HTML producer 逐 Unicode code point 创建 LegadoPageHtmlColumn，而固定上游 TextChapterLayout 在 Spanned → StaticLayout 后先用 TextPaint.getTextWidths 建立 UTF-16 单元 advance，再把后续零 advance 的组合字符并入基字符列；当前逐码点拆分会把组合音标/零宽 shaping mark 从基字符分离，Canvas 单列绘制与 StaticLayout 的原始字形簇不一致。
- 修复：producer 按上游规则计算每个 UTF-16 单元的 advance；初始步长仍按完整 Unicode code point 前进，后续零 advance 且非显式零宽控制字符、非换行、非 ReplacementSpan 的字符并入当前列。U+200B、U+200C、U+2060 保持独立列，ReplacementSpan 图片/按钮/水平线/MathML mspace marker 不跨越，原有 chapter UTF-16 range、StaticLayout 几何、样式/链接/源映射和 Canvas 消费模型保持不变。
- 回归源码：新增 Android producer instrumentation，以组合字符 e + U+0301 验证单一 measured Canvas column、完整 UTF-16 range 与 nextLayoutPosition；新增 JVM contract 锁定 advance grouping、显式零宽控制字符边界及 ReplacementSpan 隔离。
- 上游依据：固定 TextChapterLayout.kt 的 clusterWidths、TextPaint.getTextWidths 和零 advance 合并逻辑；本地使用 measuredSpanned/paint 对应路径，并保留本项目 U+200B/U+200C/U+2060 控制符独立列语义。
- 边界：仅修复 HTML measured-column shaping cluster 投影；不改变 StaticLayout 分行、文本内容、source UTF-16 映射或 CSS 支持范围。旧阅读器主体、必要兼容适配器和按需 WebView fallback 保留。
- 状态：生产代码、Android instrumentation、JVM contract、第二类索引和 quick-start 已同步；仅静态源码/上游差异审查，未运行 Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据、未改总完成清单验证结果。
- 下一条第二类专属编号：716。

---

# 第二类专属编号 714｜验证 MathML mspace 的实际换行语义贯穿 StaticLayout 与 Canvas

- 日期：2026-12-27；基线 main：966d6b5ac198220b8d97a5b4cd792dc5780fe568；承接任务713；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：任务712/713已验证 nobreak 的 WORD JOINER 控制字符、ReplacementSpan advance、source anchor 和 measured Canvas columns，但现有 producer instrumentation 使用宽行，仅证明 marker 存在及宽度正确；没有真正触发 StaticLayout 换行，因此没有证明 auto 仍可在 mspace 处断行、nobreak 确实阻止断行。
- 上游契约：固定上游 TextChapterLayout 以 Spanned/StaticLayout 负责正文行测量，再把 measured text columns 交给 Canvas；换行语义必须在真实 StaticLayout 输入上验证，而不能仅检查 parser 输出字符串。
- 回归：新增 Android producer instrumentation，按当前 TextPaint 的 a/b 字宽和 0.5em mspace 动态构造临界行宽；分别生产 linebreak="auto" 与 linebreak="nobreak"。断言 auto 在 StaticLayout 中产生至少两行，而 nobreak 将相邻 token 与 mspace 保持在同一行，并检查 WJ/ZWSP 对应 Canvas columns 仍存在。
- 生产范围：本任务未改生产逻辑；以真实测量链补齐任务712/713的关键行为证据。若设备执行结果暴露 Android API 级差异，再按 API28/35 的实际结果修正实现；本轮未执行测试，不宣称语义已通过设备验证。
- 边界：不改变 auto/nobreak 支持范围；newline/goodbreak/badbreak 仍 fail-closed。旧阅读器主体、必要兼容适配器和按需 WebView fallback 保留。
- 状态：固定上游源码、当前 parser、producer、TagHandler 和测试入口已静态审查；只增加 instrumentation 源码。未运行 Gradle/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：715。

---

# 第二类专属编号 713｜修复嵌套 MathML mspace 的 linebreak 前置校验

- 日期：2026-12-27；基线 main：30778cd40ece03847c82bc32f3b4e3c2f27d02ec；承接任务712；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：任务712已在 mspace 后续遍历中允许 linebreak="auto"/"nobreak"，但递归 validExpression() 的 mspace 分支仍只允许 width/height/depth，且不检查 linebreak 值；导致带 linebreak 的直接或 mrow/结构化嵌套 mspace 在进入后续处理前就被拒绝。
- 修复：递归门禁同步允许 linebreak 属性，并在同一层验证规范化值仅为 auto/nobreak；其他 newline/goodbreak/badbreak/未知值仍 fail-closed。后续提取与 WORD JOINER/ReplacementSpan/StaticLayout/Canvas 路径保持不变。
- 回归源码：扩展 parser instrumentation 覆盖直接 nobreak 与 mrow 内 nobreak 的 marker/控制字符，以及嵌套 newline 拒绝；JVM contract 锁定 validExpression 的属性和值门禁。
- 边界：修复任务712引入的递归校验不一致，不扩展 MathML 支持范围；旧阅读器主体和按需 WebView fallback 保留。验证未运行。
- 下一条第二类专属编号：714。

---

# 第二类专属编号 712｜MathML mspace 保留 nobreak 换行约束

- 日期：2026-12-27；基线 main：fcebbe3c8dd235712201720b90342708d0226420；承接任务711；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游边界：固定上游 `TextChapterLayout` 将 HTML 解析为 Spanned，由 StaticLayout 测量后交给 Canvas；上游没有 MathML 专用排版器。本项只补齐可由 Android 文本布局原生表达的 MathML 空间换行约束。
- 缺口：任务707–711已将 mspace width/height/depth 接入 ReplacementSpan/StaticLayout/Canvas 测量链，但只生成 U+200B 零宽断行标记；MathML `linebreak="nobreak"` 若仍使用该标记，会错误地允许在 mspace 处换行。
- 修复：mspace allowlist 增加 `linebreak` 属性；省略或 `auto` 继续使用 U+200B 自动断行机会，`nobreak` 在 ReplacementSpan 空间 marker 两侧各插入一个 U+2060 WORD JOINER。Android `MeasuredParagraph` 会把 ReplacementSpan 覆盖的字符替换为 U+FFFC 再送入 line breaker，因此 WORD JOINER 必须留在 span 外；中心 U+200B 独立持有 MathMlSpaceSpan。原宽高深测量、源 UTF-16 anchor、TagSoup 自闭合 opening callback 和 Canvas measured columns 不变。拒绝 `newline`、`goodbreak`、`badbreak` 及未知值。
- 回归源码：Android parser 覆盖 nobreak marker、真实 advance、源标签 anchor 和不支持模式 fail-closed；producer 覆盖 WORD JOINER 作为带真实间距的 measured Canvas column；JVM contract 锁定 no-break marker 与受限模式门禁。
- 边界：仅支持 auto/nobreak；不实现 forced newline 或 good/bad break priority。旧阅读器主体和按需 WebView fallback 保留。
- 验证：仅静态源码、固定上游和回归源码审查；未运行 Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：713。

---

# 第二类专属编号 711｜MathML mspace 按字体 x-height 解析 ex 长度

- 日期：2026-12-27；基线 main：3c25ca921b5647b32b0ea4689e3d38e430954dcb；承接任务710；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：MathML 4 的 length-valued 属性包含 em/ex；现有 mspace 解析仅存 em 等效值，ex 被拒绝，公式需整体回退 WebView。不能把 ex 固定近似为 0.5em，因为它依赖当前字体的 x-height。
- 修复：mspace width/height/depth 使用有界 MathMlSpaceDimension(em, ex)；MathMlSpaceSpan.getSize 从本次 TextPaint 的小写 x glyph bounds 获取 x-height，按当前字体和字号解析 ex，再将 width advance 与 height/depth FontMetrics 接入原 StaticLayout/Canvas 测量链。保留旧 mu/命名间距与 em 行为；其他未支持 CSS 长度仍 fail-closed。
- 回归源码：parser instrumentation 覆盖 0.5ex width 与 2ex/0.5ex 垂直度量；producer instrumentation 覆盖 x-height 对应 Canvas advance 与垂直行几何；JVM contract 锁定 ex 模型与真实 TextPaint glyph-bounds 解析。
- 下一条第二类专属编号：712。

---

# 第二类专属编号 710｜MathML mspace 垂直度量保留字体基准行高

- 日期：2026-12-27；基线 main：190004584e1aae7559d729817bf2cfb6377b978a；承接任务709；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：任务709将 mspace height/depth 直接覆盖 ReplacementSpan 收到的 FontMetricsInt；当 mspace 盒子小于周围字体度量时，会把 ascent/descent/top/bottom 缩小，可能压扁同一行的普通文字度量，并丢弃原 leading。
- 修复：mspace 仅扩展基准字体行度量：ascent 取原值与 -height 的较小值，descent 取原值与 depth 的较大值；top/bottom 只向外扩展，leading 保留。水平 advance、baseline-relative height/depth、source map 与 fail-closed 尺寸门禁不变。
- 回归源码：parser instrumentation 覆盖大尺寸扩展与小尺寸不得缩小基准 FontMetricsInt；producer instrumentation 锁定小尺寸 mspace 不得压缩普通正文行高；JVM contract 锁定 min/max 合并和 leading 保留。
- 下一条第二类专属编号：711。

---

# 第二类专属编号 709｜MathML mspace 垂直尺寸接入原生行度量

- 日期：2026-12-27；基线 main：0ec9b375755ae7fcb2bedf86ab4e4773d3dea300；承接任务708；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 实现：mspace side-channel 扩展为 width/height/depth metrics；有界垂直尺寸进入 MathMlSpaceSpan FontMetricsInt，StaticLayout 测量真实行高，HTML producer 将 measured line geometry 交给 Canvas。保留自闭合生命周期、source-map 和 operand separator 顺序；非法单位/负值/超限/额外属性继续 fallback。
- 回归源码：parser FontMetrics/source-map/边界与 producer measured line-height 覆盖；JVM contract 锁定真实 Span→StaticLayout→Canvas 接线。运行验证未执行。
- 下一条第二类专属编号：710。

---

# 第二类专属编号 708｜修复 MathML mspace 自闭合元素的 TagSoup 生命周期

- 日期：2026-12-27；基线 main：87c345bb5c2b016877e4c9d47312cc60e1ad6aa0；承接任务707；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 修复：mspace 是 MathML 空元素，不依赖 Html.fromHtml/TagSoup 为自闭合标签发出 end callback；opening callback 立即生成 U+200B + ReplacementSpan，避免 marker 丢失及 frame 残留。mfrac/mroot/mfenced operand 分隔符顺序保持。
- 回归源码：显式/自闭合、连续不同宽度空元素、source anchor、后随空白，以及 producer 实际测量宽度。
- 下一条第二类专属编号：709。

---

# 第二类专属编号 707｜受限 MathML mspace 水平 advance 接入 Canvas

- 日期：2026-12-27；基线 main：806f62537ce2e8b7eb9b9dafe4295d95040946ba；承接任务706；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 实现：将活动 MathML root 内的空元素 mspace（含自闭合形式）接入受限 MathML allowlist；只接受 width 缺省/0、非负且不超过16em的 em/mu 或 MathML 命名水平间距。以 U+200B generated marker + ReplacementSpan 提供真实 StaticLayout advance，producer ReplacementSpan allowlist 放行后复用测量后的 Canvas 列几何绘制不可见 marker；source map 将显式闭合 marker 锚定到结束标签边界、自闭合 marker 锚定到开始标签范围内。
- 边界：height/depth、负 advance、px/pt/百分比/未知单位、额外属性和非空 mspace 内容继续 fail-closed；不改变原始 HTML/UTF-16 源坐标，不伪造二维 MathML 支持。
- 回归源码：parser instrumentation 覆盖 em advance、source anchor、非法单位/垂直属性；producer instrumentation 覆盖 marker 列实际宽度；JVM contract 锁定 allowlist、ReplacementSpan 与 Canvas producer 接线。未运行。
- 旧阅读器主体和按需 WebView fallback 保留。下一条第二类专属编号：708。

---

# 第二类专属编号 706｜MathML mphantom 透明墨迹接入 Canvas

- 日期：2026-12-27；基线 main：9dfe2a0c9a66dd8a44a3989f6deb8891fe474165；承接任务705；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 实现：mphantom 接入 MathML allowlist；只接受1..32个非空、可见且符合 bounded validExpression 的直接子项。TagHandler 对完整内容应用 MathMlPhantomSpan；HTML producer 以显式 phantom marker 覆盖颜色并关闭装饰/链接绘制，保留字符、UTF-16 source map 和测量宽度；空内容/超限/属性/未知结构继续 fallback。
- 回归源码：parser instrumentation 覆盖透明 Span、source map、兄弟文本颜色和边界；producer instrumentation 验证透明文本仍进入 measured HTML columns；JVM contract 锁定生产接线。验证未运行。
- 旧阅读器主体与按需 WebView fallback 保留。下一条第二类专属编号：707。

---

# 第二类专属编号 705｜默认 mfenced 接入受限复合表达式 operand

- 日期：2026-12-27；基线 main：1bbac2b65e675e7da5829ec960e30834cfebc6eb；承接任务704；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 实现：mfenced 的1至32个直接 operand 复用 bounded validExpression，支持安全 token、mrow、mfrac/msqrt/mroot 和嵌套 mfenced 子表达式；每个 operand 必须可见，默认分隔符仍在前一 operand 结束边界生成，source-map anchor 与标签间空白顺序保持。
- 回归源码：parser instrumentation 覆盖 mrow/mfrac operand 和非法 nested mrow；producer instrumentation 覆盖混合复合 operand 的 Canvas measured columns；JVM contract 锁定 validator 复用。验证未运行。
- 旧阅读器主体和按需 WebView fallback 保留。下一条第二类专属编号：706。

---

# 第二类专属编号 704｜默认 mfenced 多操作数分隔接入 Canvas

- 日期：2026-12-27；基线 main：205f8d56c2616f94fcd6aeda41b35d7dfe7d7c49；承接任务703；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 实现：默认无属性 mfenced 扩展为1至32个非空直接 token；逗号延迟到下一个子项开始时插入前一 token 结束边界，确保 HTML 格式空白保留在逗号之后；所有逗号与括号继续通过 synthetic source-map anchor 映射。空列表、超过32项、非 token 子项和自定义属性继续 fallback。
- 回归源码：parser instrumentation 覆盖1/2/3项、带格式空白的逗号顺序与每个逗号的源坐标、空列表/33项拒绝；producer instrumentation 覆盖三项 fence measured columns；JVM contract 锁定前一 token 结束边界插入与有界 child count。验证未运行。
- 旧阅读器主体与按需 WebView fallback 保留。下一条第二类专属编号：705。

---

# 第二类专属编号 703｜将受限 mrow 复合表达式接入 MathML 上下标 base

- 日期：2026-12-27；基线 main：e70f3223b77859ba23786fbc81298a169de2314e；承接任务702；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 实现：msup/msub/mover/munder 的 base 现在可为直接非空 token 或一层 token-only mrow；TagHandler 为分组 base 生成括号，并仍只对第二个直接 token 应用 SuperscriptSpan/SubscriptSpan。原始 UTF-16 source map 不变；嵌套 mrow、结构化 base、script-side mrow、mo accent 继续 fallback。
- 生产调用链：tracked MathML tree → script-base allowlist → mrow grouping span → script token metric span → StaticLayout → measured baselineShiftPx → ReaderView Canvas。
- 回归源码：parser instrumentation 覆盖映射/Span/拒绝边界；HTML producer instrumentation 覆盖 base/script baseline；JVM contract 同步 allowlist 与接线。Gradle/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。
- 静态 Gradle 依赖审计未发现旧阅读器专属第三方库；WebView 为平台 API，WebKit/Glide/AndroidSVG/Jsoup/RecyclerView 仍有共享调用方，不作删除。
- 旧阅读器主体和按需 WebView fallback 保留。下一条第二类专属编号：704。

---

# 第二类专属编号 702｜默认 mfenced 二元表达式接入 Canvas

- 日期：2026-12-27；基线 main：3f098a77bae065480e701c25bef479f61b7452c9；承接任务701；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游边界：固定上游阅读页没有完整 MathML 二维排版器；Badcat 原生 MathML 路径以 tracked HTML5 tree、TagHandler frame、MathMlGeneratedSpan、source-map 和 Canvas measured columns 为基础。
- 实现：将 mfenced 纳入活动 MathML allowlist，仅接受无属性、恰好两个非空直接 token 子节点的默认 fence 形式；输出默认左括号、逗号分隔和右括号，即 (a,b)。mfenced 可作为受限 mfrac/msqrt/mroot/mrow 表达式的子项；未知属性、自定义 delimiters/separators、单项/多项及嵌套 operand 仍 fail-closed。
- 生命周期与映射：TagHandler 对 mfenced 开始/第一个子项结束/元素结束生成括号、逗号、括号三个 MathMlGeneratedSpan；现有 source-map 连续 synthetic-span 消费器将它们映射到对应原始 UTF-16 tag boundary。作为 mfrac operand 时，mfenced 关闭括号与外层 fraction separator 在同一边界依序消费。
- 生产调用链：HTML5 tracked MathML tree → mfenced default-shape validation → TagHandler frame/direct-child count → generated fence/separator spans → source-map boundary mapping → Spanned/StaticLayout → measured columns → ReaderView Canvas。
- 回归源码：Android parser instrumentation 覆盖默认输出、三个 synthetic anchor、fraction operand、非法 child count 与自定义属性；HTML producer instrumentation 验证 measured columns；JVM contract 锁定 mfenced allowlist、frame separator 与生成标记。
- 验证：只做静态源码/测试/调用链审查；Gradle/Kotlin compile/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK 均未运行。没有修改 workflow、触发/取消 CI、访问服务器或操作原始 APK/数据。
- 旧阅读器主体和按需 WebView fallback 保留；本任务仅实现默认双 token mfenced 线性形式，不宣称完整 MathML mfenced attributes/separator list 等价。
- 下一条第二类专属编号：703。

---

# 第二类专属编号 701｜安全 MathML mover/munder 接入原生上下标度量链

- 日期：2026-12-27；基线 main：d8f0dc165d91753bf0b6f9743e9ad99584edd035；承接任务700；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游与本地链路：上游阅读页以 Spanned/StaticLayout 文本列测量和绘制为主，没有完整 MathML 二维排版器；Badcat 已有 msup/msub 的 SuperscriptSpan/SubscriptSpan → StaticLayout metric baseline → measured column baselineShiftPx → ReaderView Canvas 路径。
- 实现：扩展活动 MathML allowlist 至 mover/munder，严格要求两个非空直接 token 子节点且无属性/额外内容；base 可为 mi/mn/mo/mtext/ms，script 只接受非空 mi/mn/mtext/ms，不接受 mo accent token，避免将 overline/hat/vector 等二维 accent 错当普通上标。TagHandler 将 mover 第二 token 映射为 SuperscriptSpan，将 munder 第二 token 映射为 SubscriptSpan；mi 斜体、原始 HTML 长度、UTF-16 source map 和章节锚点保持不变。
- 生产调用链：HTML5 tracked MathML tree/allowlist → mover/munder token frame → 第二个 token 的 SuperscriptSpan/SubscriptSpan → Android StaticLayout measurement → metric baselineShift → measured HTML text column → ReaderView Canvas。
- 边界：仅支持非 accent 的简单 over/under script；accent 属性、mo accent glyph、嵌套二维表达式、munder/mover 多子节点、矩阵/表格、CSS cascade 与未知 MathML 结构继续 fail-closed 到按需 WebView。
- 回归源码：Android parser instrumentation 验证 mover/munder script span 与 accent fallback、原始 source mapping；HTML producer instrumentation 验证 measured column baselineShift；JVM contract 锁定 allowlist、script token gate 和真实 Span 生产链。
- 验证：只做静态源码/测试/调用链审查；Gradle/Kotlin compile/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK 均未运行。没有修改 workflow、触发/取消 CI、访问服务器或操作原始 APK/数据。
- 旧阅读器主体与按需 WebView fallback 继续保留；本任务是受限线性 script 表示，不宣称完整二维 MathML over/under/accent 等价。
- 下一条第二类专属编号：703。

---

# 第二类专属编号 700｜受限嵌套 MathML 表达式与分组语义接入 Canvas

- 日期：2026-12-27；基线 main：1e30e379dfd93a991a0b9923439683010c6f841a；承接任务699；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游与现状：固定上游阅读页仍以 Spanned/StaticLayout 文本列测量与绘制为基础，没有可直接移植的完整二维 MathML 排版器。Badcat 任务697–699已将受限 MathML token、分数、根式、indexed root 与 synthetic source mapping 接入原生 HTML→Spanned→Canvas 链；此前嵌套结构统一 fallback，且 mrow 分组若不显式标记会让线性输出丢失操作数范围。
- 本任务实现：
  - 将活动 MathML 结构验证收口为递归 allowlist：mfrac/msqrt/mroot 最多两层结构深度；mrow 只允许单层，内部可组合 token、上下标及受限结构；mfrac 恰好两个操作数，msqrt 至少一个操作数，mroot 恰好两个操作数且 index 必须是非空直接 token。msup/msub 仍只接受两个非空直接 token。
  - 为 mfrac/msqrt 的 mrow 操作数生成括号；结构化公式嵌套在 mrow/mfrac/msqrt/mroot 中时也生成括号，保持分组语义。已有 mfrac slash、msqrt radical prefix、mroot root(radicand,index) 语义不变。
  - 扩展 MathMlFrame grouping state；所有生成括号、分隔符、radical/root glyph 继续由 MathMlGeneratedSpan 标记。source-map 构建器现在能在同一原始 tag boundary 连续消费多个 synthetic spans，按源 UTF-16 边界映射，不伪造原始源字符。
  - 修正 mroot index 误接受 mrow 的结构缺口；深度超过两层、嵌套 mrow、空/空白操作数、未知节点/属性、交互祖先及不支持的 CSS 仍 fail-closed 到 WebView。
- 生产调用链：HTML5 tracked MathML tree → 递归结构/深度 allowlist → TagHandler frame stack → generated grouping spans → source-map synthetic boundary mapping → Android Spanned/StaticLayout → HTML producer measured columns → ReaderView Canvas。
- 回归源码：Android parser instrumentation 覆盖分组 mrow、嵌套 fraction/root、深度上限、mroot index 类型与 source-map tag-boundary；HTML producer instrumentation 覆盖 measured columns；JVM contract 锁定递归门禁、深度限制、grouping span 和连续 synthetic mapping。
- 验证：只做静态源码/测试/调用链审查；Gradle、Kotlin compile、JUnit、Android instrumentation、API28/API35、第一层 CI、第二层八大类与 APK 均未运行。没有修改 workflow、触发/取消 CI、访问服务器或操作原始 APK/数据。
- 旧阅读器主体和按需 WebView fallback 继续保留；本任务是受限线性表达式扩展，不宣称完整二维 MathML 等价。
- 下一条第二类专属编号：702。

---

# 第二类专属编号 699｜拒绝空 MathML token 导致的原生内容丢失

- 日期：2026-12-27；基线 main：`c138d3dfb80cdbb62c635eb879356cfb6f7d928d`；承接任务698；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口与修复：空 MathML token 会在 Html/Spanned 转换中消失，旧门禁却允许其进入分数、上下标、根式和 mrow，导致原生公式静默丢失操作数。现要求 token 有文本节点且无子元素，mrow、分数、根式和上下标操作数必须非空；whitespace-only mtext 不能单独构成分数/根式操作数。非法结构继续 fail-closed 到 WebView。
- 回归源码：Android parser instrumentation 覆盖空分子/分母、mrow、根式、上下标与 whitespace-only 操作数；JVM contract 锁定门禁。未运行。
- 边界：合法公式输出、source map、Canvas 生产链不变；不是二维 MathML 排版。旧 WebView fallback 保留。
- 下一条第二类专属编号 701。详情见 `docs/task-registers/02-READER-699.md`。

---

# 第二类专属编号 698｜安全 MathML indexed root（mroot）线性语义接入 Canvas

- 日期：2026-12-27；基线 main：`8af287d19fdee0431b7dec9588b384ff79b3ebb9`；承接任务697；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 实现：活动 MathML allowlist 增加受限 `mroot`；只接受 radicand + index 两个非空直接 token 或单层 mrow 操作数，输出明确的 `root(radicand,index)` 线性语义表示。生成 prefix/separator/suffix 使用现有 synthetic spans/source anchors，两个操作数的原始 UTF-16 source map 不变。
- 边界：不是二维根号横线/指数定位；空/多余/嵌套/带属性操作数和复杂 MathML 继续 fail-closed。parser/producer/JVM contract 回归源码已补，未运行。旧 WebView fallback 保留。
- 下一条第二类专属编号 699。详情见 `docs/task-registers/02-READER-698.md`。

---

# 第二类专属编号 697｜安全 MathML 分数与根式接入 Canvas 线性排版

- 日期：2026-12-27；基线 main：`6a1718bee2781f06fb254a14bc70e2dbd70b36dc`；承接任务696；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游核对：固定上游 `TextChapterLayout` 通过 Android Spanned/StaticLayout 测量 HTML 文本列，`TextHtmlColumn` 负责列绘制；没有独立 MathML 二维排版器。Badcat 本地同样以 Spanned→StaticLayout→测量列→Canvas 为正文 HTML 主链，本任务扩展其受限 presentation subset，不改变 Legado 正文数据契约。
- 实现：活动 MathML allowlist 增加 `mfrac/msqrt`。`mfrac` 仅接受两个直接 token 或单层 mrow 子元素（`mi/mn/mo/mtext/ms`），在第一项后生成 Unicode fraction slash `⁄`，显示为 `numerator⁄denominator`；`msqrt` 仅接受直接 token 或单层 mrow 子元素，在内容前生成 `√`，显示为 `√content`。生成字符使用专用 `MathMlGeneratedSpan` 标记，并在 source-map 构建时按相邻原始 tag boundary 追加 synthetic mapping，不伪造原始源字符；原有 token 的 source→layout UTF-16 映射保持精确。
- 生产调用链：HTML5 tracked MathML tree/结构 allowlist → 等长 tag normalization → Android TagSoup TagHandler 生成 slash/radical glyph → Spanned/StaticLayout → HTML producer measured columns → ReaderView Canvas；生成符号成为正常 HTML text column，参与测量、换行和分页。
- 明确呈现边界：本任务实现安全的线性分数与根式符号表示（fraction slash / radical prefix），不是二维堆叠分数线或根号上横线；需要二维堆叠的排版、mroot 指数、多层嵌套分数/根式、munder/mover、矩阵/表格、CSS cascade、未知属性/节点仍 fail-closed 到按需 WebView。该范围避免把不完整的二维表达式误报为完整 MathML。
- 安全/数据：继续执行 root 数量、元素数、深度、公式长度、精确源 range、属性和交互祖先限制；不改原始 HTML/source UTF-16 长度，不改章节锚点。生成 glyph 是唯一新增的 synthetic layout unit，按 tag boundary anchor 回原始 source map。
- 回归源码：Android parser instrumentation 覆盖 a⁄b/√x2 与原始 token 坐标；HTML producer instrumentation 覆盖生成符号进入 measured columns；JVM contract 锁定 allowlist 与 synthetic source mapping 生产接线。未执行测试。
- 验证边界：静态源码/diff/调用链审查；Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。没有修改 workflow、启动/取消 CI、访问服务器或操作原始 APK/数据。旧阅读器主体和 WebView fallback 保留。下一条第二类专属编号 698。

---

# 第二类专属编号 696｜将安全 MathML 上下标 token 接入 Canvas 度量链

- 日期：2026-12-27；基线 main：`894b4adbace0cc3efa350d96f3e951d13ad538c8`；承接任务695；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游对照：固定上游 `TextHtmlColumn` 仍将 HTML 解析为 Spanned/StaticLayout 的文本列；没有独立 MathML 排版器。本地已有 HTML `sup/sub` 的 MetricAffectingSpan → StaticLayout → `baselineShiftPx` → Canvas 能力，本任务将 MathML 上下标严格映射到这条既有生产链，不改变 Legado 正文分页/坐标契约。
- 根因：任务695只允许线性 token/row，`msup/msub` 因未知标签被拒绝。Canvas 本身已有真实的上/下标度量绘制路径，但 MathML token 没有映射到 Android 的 `SuperscriptSpan/SubscriptSpan`。
- 修复：扩展 MathML allowlist 至 `msup/msub`，仅接受恰好两个直接 token 子节点、子节点只能是 `mi/mn/mo/mtext/ms`，且父节点不得含非空直接文本；不接受嵌套二维表达式、属性、额外节点或 malformed source range。保留 `msup/msub` 与 `mi` 为 TagHandler 可识别的未知标签；TagHandler 用有界元素栈统计两个直接子节点，仅在第二个 token 的真实 Spanned 范围应用 SuperscriptSpan/SubscriptSpan，并对 `mi` 应用 italic StyleSpan。原始 HTML 不插入字符、不改变 UTF-16 长度和 source map。
- 生产调用链：MathML HTML5 tracked tree/allowlist → 等长 math/mrow wrapper normalization → Android TagSoup TagHandler token frame → 第二个 token 的 SuperscriptSpan/SubscriptSpan + mi italic → Android StaticLayout measurement → measured `metricPaint.baselineShift` → `LegadoPageHtmlColumn.baselineShiftPx` → ReaderView Canvas baseline shift。源正文、链接/图片占位与章节 UTF-16 映射保持原位。
- 兼容边界：仅支持两个直接 token 子节点的简单上下标，例如 x²、aᵢ；分数、根式、复杂嵌套上下标、munder/mover、矩阵/表格、semantics/annotation、CSS cascade、未知属性/节点仍 fail-closed 到按需 WebView。MathML 存在 stylesheet/additional CSS 或活动 inline style 时仍整体 fallback。template/noscript 惰性内容不触发；SVG 链不变。
- 回归源码：Android parser instrumentation 覆盖 x²/aᵢ Span 范围与 source-map 坐标；HTML producer instrumentation 覆盖上下标最终 baselineShiftPx；JVM contract 锁定 TagHandler→StaticLayout→column→Canvas 真实生产链。测试源码已补，未执行。
- 状态：静态源码/调用链审查；Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体及 WebView fallback 保留。下一条第二类专属编号 697。

---

# 第二类专属编号 695｜将安全 MathML token/row 子集接入 Canvas HTML 正文链

- 日期：2026-12-27；基线 main：`d1d52b60049095444533dcb63e4b7233704b57fa`；承接任务694；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游对照：固定上游的正文 HTML 仍由 Android Spanned/HTML 列布局承接；未发现 MathML 专用原生布局调用链。本任务只在 Badcat HTML→Spanned→Canvas 生产管线增加安全的线性 token/row 子集，不声称上游 MathML 等价。
- 支持范围：活动 MathML root 仅允许 `math/mrow/mi/mn/mo/mtext/ms`；`math` 与 `mrow` 归一为中性 span，`mi` 归一为 italic，数字/运算符/文本 token 保留为线性文本。tag name 改写按原始 UTF-16 长度补空格，避免改变源坐标；原有 source-layout map 仍从原始 HTML 建立。仅允许 MathML root 的精确 MathML xmlns 和 `display=inline`，子节点不允许属性；token 节点只能含文本。
- 兼容边界：分数、根式、上下标、矩阵/表格、semantics/annotation、未知标签/属性、非 inline display、活动交互祖先、无效/隐式 source range、超限节点/深度/公式长度继续 fail-closed 到按需 WebView。任何 stylesheet/additional CSS 或活动 inline style 存在时，MathML 保持 fallback，避免把原 MathML selector/cascade 错投到 span/i。template/noscript 惰性 MathML 不触发 fallback；不触碰 SVG 子集与外部 SVG ImageProvider 链。
- 实际调用链：HTML → HTML5 tracked tree 识别活动 MathML → allowlist/source-range 校验 → 等长 tag normalization → Android Html/Spanned（`mi` italic）→ 原始 source UTF-16 map → 既有 HTML measured columns → Canvas；超出子集由 `Parsed.unsupportedReason` 阻止 layout 发布并走 LegacyReaderWebViewHost。
- 回归源码：Android parser instrumentation 覆盖 token/row 原生解析、italic、source-layout UTF-16 对齐、template 惰性内容、分数/属性/stylesheet fallback；JVM reader contract 锁定生产 parser 接线、allowlist 与 CSS fail-closed。未运行测试。
- 验证/边界：仅静态源码与调用链审查；Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK 均 NOT RUN。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。下一条第二类专属编号 696。

---

# 第二类专属编号 694｜将安全 inline SVG 子集接入 Canvas 原生图片链

- 日期：2026-12-27；基线 main：`9f76f1c290f22803dad68476d835f0d8e183a81b`；承接任务693；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游对照：固定上游 `TextChapterLayout` 的图片列仍经 `ImageProvider.getImageSize/getImage` 读取书籍资源；上游 `SvgUtils` 负责外部 SVG 文件尺寸和 bitmap 解码。没有可直接复用的 inline SVG → native Canvas 图片列管线。本任务在 Badcat 的 HTML→Spanned→Canvas 管线增加受限原生子集，不改变上游外部图片语义。
- 实际调用链：原始 HTML → `prepareInlineSvgHtml`（HTML5 活动节点/原始 UTF-16 source range）→ XML SVG allowlist → 内存型 `badcat-inline-svg:` source → `collectImageSources` → `LegadoPageLayoutInputResolver` 通过 `SvgUtils.getSizeFromInlineSvgSource` 取 intrinsic size → Android Html `ImageSpan` → `createSourceLayoutMap` 将完整 SVG 原文范围映射到一个图片占位符 → `LegadoPageHtmlLayoutProducer` 生成 `LegadoPageImageColumn` → `LegadoPageReaderView.requestImage` 按 request-generation fence 绕过 Glide/文件/网络，调用 Activity 的 bitmap resolver → `SvgUtils.createBitmapFromInlineSvgSource` → ReaderView 有界 bitmap LRU → Canvas `drawImage`。
- 支持范围：无外部引用的 SVG 基础矢量子集，包括 path、rect、circle、ellipse、line、polyline、polygon、g、defs、渐变、clipPath/mask 等几何节点；title/desc 仅作为 alt 元数据，不渲染 SVG text。保留 viewBox/intrinsic size、原始 source UTF-16 映射及 alt 描述。SVG 以单个图片占位符参与原生 inline/standalone image-style 规则，点击/无障碍仍复用既有 ImageColumn 行为。
- 安全与兼容边界：限制单个 SVG 512 KiB、每 HTML 与整章最多 32 个 SVG/累计编码源 2 MiB、元素 2048、深度 32、每元素属性 32、属性值 8192 字符；布局 intrinsic size 限制为最长边 4096 px、总像素 4,194,304；拒绝脚本、foreignObject、image/use/href、style、SVG text、a/button 交互祖先、未知节点/属性、外部 URL、currentColor/inherit/var、带 inline style 的 HTML 文档、无效 XML/尺寸或 64×64 有界 raster preflight 失败、无法追踪的 source range 和伪造的内部 source scheme。存在 stylesheet/additional CSS 时，因尚未把 CSS cascade 投影进 SVG 矢量树，继续 fail-closed 到 WebView。MathML 继续 fail-closed；DOM-only/JS-driven 与复杂 HTML/CSS 未宣称迁移完成。
- 状态/生命周期：尺寸在布局输入阶段从内存 SVG 解码，不调用 BookHelp/ImageProvider、不写书籍图片缓存、不发起网络请求；在进入页面前先执行有界 64×64 AndroidSVG raster preflight，拒绝不能真正绘制的向量；正式图片位图由 ReaderView 的现有 request generation、取消清理与 LRU 所有权机制管理。SVG 原文整体替换为一个 layout placeholder，source map 将整个原始 UTF-16 区间映射回该占位符；title/desc 作为图片 alt 描述。
- 回归源码：新增安全几何 SVG 的 parser/ImageSpan/source-map/bitmap 解码 instrumentation；新增 SVG text/脚本/交互祖先/伪造内部 source/stylesheet cascade/整章资源上限/尺寸上限 fail-closed 回归；新增 HTML producer → ImageColumn 端到端测量回归与 ReaderView/Activity/LayoutInputResolver 生产调用链 contract。
- 验证：测试源码已补，尚未运行 Gradle/Kotlin 编译/JUnit/Android instrumentation/API28/API35/CI/APK。使用 `[skip ci]`；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：695（继续迁移 MathML 原生子集与剩余 foreign-content 边界）。

---

# 第二类专属编号 693｜修复原生 SVG intrinsic size 的小数截断与 viewBox 回退

- 日期：2026-12-27；基线 main：b815ab1c13415ab3dbb205168080b087bb09c5ae；承接任务692；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 迁移范围：沿任务692确认的外部 SVG 原生资源链继续修复 ImageProvider.getImageSize → SvgUtils.getSize → SvgUtils.createBitmap → LegadoPageReaderView。固定上游 SvgUtils 同样使用 SVG document dimensions / viewBox 作为图片 intrinsic size；Badcat 的额外 Canvas 图片列依赖正整数尺寸完成测量与 bitmap bounds。
- 根因：当前 SvgUtils.getSize(svg) 对 documentWidth/documentHeight 和 viewBox 宽高直接 toInt() 截断。合法的小数尺寸（例如 10.1×5.01）会被缩小为 10×5；小于 1 的有效尺寸会变成 0，随后图片尺寸预取或 bitmap 创建失败。document dimensions 某一轴无效时，viewBox 的另一轴也需要独立回退，不能要求两轴同时回退。
- 修复：新增纯尺寸解析 calculateSvgIntrinsicSize，每轴优先使用有限正数 document dimension，否则独立回退有限正数 viewBox dimension，并向上取整为正整数；若任一轴没有可用尺寸，明确返回 null，由既有异常/图片失败路径处理，不伪造尺寸。SvgUtils.getSize 统一使用该解析器。
- 回归源码：扩展 SvgUtilsSizingTest，覆盖 fractional dimensions 向上取整、小于 1 的有效尺寸、document/viewBox 按轴混合回退，以及缺失/非有限/非正尺寸拒绝。
- 边界：只修复外部 SVG 图片的原生 intrinsic sizing；没有宣称 inline SVG vector-to-Canvas、MathML、DOM-only/JS-driven 语义或复杂 CSS 已迁移。inline SVG/MathML 继续按任务692安全 fallback；旧 WebView 兼容路径保留。
- 验证：新增/更新生产与 JVM 回归源码，尚未运行 Gradle/JUnit/Kotlin 编译/Android instrumentation/API28/API35/CI/APK。使用 [skip ci]；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：694。

---

# 第二类专属编号 692｜将 HTML5 foreign-content 边界显式纳入 Canvas fail-closed 管线

- 日期：2026-12-27；基线 main：98e038c3453b8000e5a2b40da74ae78419c7460f；承接任务691；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 本轮迁移边界：旧阅读器仍承担的 inline SVG 与 MathML foreign-content 不得在 Canvas 中被 TagSoup 当普通 HTML 忽略后发布半截章节。LegadoPageHtmlSpannedParser.normalizeHtmlCss 现在通过 Jsoup HTML5 tree 识别活动 SVG/MathML root，并返回稳定 unsupported reason；template 内的惰性 SVG/MathML、注释/raw-text 中的伪标签不触发 fallback。
- 实际调用链：BookContent HTML → LegadoPageHtmlLayoutProducer.produce → LegadoPageHtmlSpannedParser.parseWithSourceMap → Parsed.unsupportedReason → producer incomplete → LegadoPageReaderLayoutCoordinator 不可发布 → SourceChapterActivity.scheduleNativePageLayout 恢复按需 LegacyReaderWebViewHost。没有静默丢弃 SVG path/MathML token 后仍显示不完整 Canvas。
- 已确认的原生覆盖：外部 SVG 图片资源（如 img src 指向 SVG 文件）沿现有 ImageProvider.cacheImage → ImageProvider.getImage → SvgUtils.createBitmap → Canvas image resolver 路径；此处不把外部 SVG 图片误判为 inline foreign-content。
- 回归源码：Android parser instrumentation 将 template 中 SVG/MathML 作为 inert fixture，新增活动 MathML 拒绝；现有 active inline SVG CSS fixture 改为断言 svg unsupported，同时继续检查普通 HTML CSS cascade 结果。测试源码已更新，未运行。
- 尚未声称完成的迁移：inline SVG 的原生 vector-to-Canvas layout、MathML 原生排版、DOM-only/JS-driven 页面语义、复杂 CSS cascade 仍需后续独立迁移；当前改动是将不支持 foreign-content 明确送入安全兼容路径，避免假成功。
- 验证边界：仅源码/测试契约静态审查；未运行 Gradle/Kotlin/Android instrumentation/API28/API35/CI/APK。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 [skip ci]。
- 下一条第二类专属编号：693。

---

# 第二类专属编号 691｜让历史书签锚点在同章节 WebView 重载时可续接

- 日期：2026-12-27；基线 main：552661fd9e4d2d3b756555ababb82a1e415d5eae；承接任务690；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：全调用点审查发现 restoreLegacyBookmarkInWebView 在直接恢复前清除 pending bookmark state。若 host generation 失效但 chapter/documentVersion 未变，旧 callback 虽被正确 fence，却会丢弃本次用户书签跳转；原状态只在 WebView 尚未就绪分支暂存。persistReaderViewport 的 capture callback 也只校验 documentVersion/chapter/URL，同 URL 重载时仍可能把旧文档 snapshot 写入当前偏好。
- 修复：为 bookmark restore 增加 Activity request generation，旧请求不能覆盖后续书签请求；同章节/同 documentVersion 的 host navigation cancellation 时，将 bookmark key、pixel fallback 与专属 viewport itemId/offset 重新排入 pending state，等待新文档 page-finished 消费。LegacyReaderPageFinishedRestoreAdapter 优先消费匹配当前章节/文档的 bookmark 专属 anchor，不覆盖通用 pending viewport。persistReaderViewport capture 增加 host document-generation fence，迟到快照只回调未持久化，不写入旧锚点。
- 实际调用链：书签跳转 → restoreLegacyBookmarkInWebView → host evaluator → generation stale 时回存 bookmark request → 新文档 onPageFinished → LegacyReaderPageFinishedRestoreAdapter.consume → DOM/pixel restore → 原 bookmark key 的 viewport persistence；Canvas→WebView 与其它 DOM callbacks 保持任务690的异常/取消闭环。
- 回归源码：新增 PageFinishedRestoreAdapter JVM 测试，证明 bookmark 专属 anchor 优先于旧通用 viewport并正确消费；扩展 Activity contract 锁定 request-generation ownership、重排队字段与 capture callback host-generation fence。
- 固定上游：不改变 pinned Legado Bookmark.chapterPos、ReadBook.saveRead() 或 Canvas source-position 契约；新增字段仅是 Badcat 历史 DOM 书签兼容状态。
- 验证边界：静态源码/测试契约审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 [skip ci]。
- 下一条第二类专属编号：692。

---

# 第二类专属编号 690｜收口其余 DOM 适配器的导航取消与同步异常路径

- 日期：2026-12-27；基线 main：`95d57e84a7a2e6846be8c200704c6d6aaa1b6d3c`；承接任务689；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 全调用点复核：Scoped WebView executor 的取消回调会同时触达书签视口恢复、Canvas→fallback 历史锚点恢复、朗读 DOM 高亮和 UTF-16 高亮定位。任务686/687已闭合 page-finished DOM retry，但其他 adapter 调用点仍有同 URL 新文档迟到回调、同步 evaluator 抛错、adapter 缺失后先开 scroll generation、以及失败结果仍保存视口等缺口。
- 修复：书签恢复与 native-fallback viewport 恢复在启动 generation 前取得 adapter；每个 callback once guard 先完成自身 generation，再检查 Activity/chapter/document/host-generation fence；同步异常安全释放 generation，书签恢复使用原 pixel fallback，native-fallback 保留待恢复 anchor。朗读高亮先取得 adapter再开 generation，只有 evaluator 返回 true 且 host/document/chapter fence 全部匹配才保存位置；同步异常释放自身 generation。UTF-16 高亮定位增加 host generation fence 与同步异常保护，取消/过期 callback 不清除 pending highlight；清理 DOM 高亮时隔离 evaluator 同步异常。
- 实际调用链：`restoreLegacyBookmarkInWebView`、`restorePendingNativeFallbackViewportIfReady`、`applyReadAloudHighlight`、`applyPendingHighlightPositionIfReady` → 对应 LegacyReader DOM adapters → host scoped evaluator；不改变 Canvas 主路径、上游朗读进度/Bookmark 数据模型或 WebView 按需 fallback 条件。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定各 DOM 调用点的 host generation fence、generation release 顺序、成功结果门禁、adapter 先于 generation 获取及异常处理。
- 验证边界：静态源码/回归契约审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：691。

---

# 第二类专属编号 689｜同步净化模型测试的 page-finished 四参数调用契约

- 日期：2026-12-27；基线 main：`58bd935b237cd902e3bcc8b0e26931c335efc56b`；承接任务688；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务686将 host document generation 纳入 page-finished → DOM restore fence，Activity 调用由三参数扩展为四参数；全仓调用点搜索发现 `BadcatPurificationModelsTest.webViewPurificationUsesTheActualChapterUrlNotTheSyntheticDocumentBase` 仍断言旧三参数调用，属于与生产实现不一致的过期契约。
- 修复：更新该测试，锁定从 host 获取 generation、传递四参数 restore 调用、校验当前 generation，并明确拒绝旧三参数形式；保留 source URL 与 synthetic document base 分离以及统一 host evaluator 的原有断言。
- 调用链：`onLegacyReaderPageFinished` 捕获 host generation → purification page-ready callback 校验 generation → `restoreLegacyReaderPageFinished(view,url,documentVersion,hostDocumentGeneration)` → DOM retry 的 document/scroll fence。该测试只验证 Activity 生产接线，不更改净化策略或阅读器状态。
- 验证边界：源码与测试契约静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：690。

---

# 第二类专属编号 688｜校正 DOM restore callback 的结构并收紧异常分支契约

- 日期：2026-12-27；基线 main：`7ffdb9f6fc44925dbef1482224d93b5894ef12d1`；承接任务687；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：任务687将 scroll-generation completion 前移到 document fence 之前时，旧嵌套层级的右花括号未同步收敛，导致 `onRestored` lambda 存在多余闭合；此外 page-finished 调用的格式化缩进有残留。
- 修复：将 `onRestored` 完整收口为 callback once guard → 完成本次 generation → 当前文档 fence → fallback/持久化；移除多余闭合并统一缩进。生产行为仍遵守任务687的 generation ownership，不改变回退和持久化语义。
- 回归契约：精确定位 evaluator 同步异常 catch 分支，断言其也先完成自己的 generation，再验证 document fence；避免误把 callback 内部 catch 当作外层 evaluator catch。
- 验证边界：仅静态源码结构审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：689。

---

# 第二类专属编号 687｜过期文档回调也必须释放自己的程序化滚动租约

- 日期：2026-12-27；基线 main：`ef73adcb79b00fb2484247b82907349fafd8ade4`；承接任务686；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务686让 WebView 导航取消时旧 evaluator callback 以 null 完成，并加入 host document-generation fence；继续审查 Activity callback 发现 `restoreLegacyReaderPageFinished` 的 `onRestored` 仍把 `completeProgrammaticScroll(scrollGeneration)` 放在 `restoreIsCurrent()` 内。文档 generation 已过期时，旧 callback 虽已送达，却不会释放它自己持有的 scroll generation，造成 `readerScrollState.isProgrammatic` 悬挂；同步异常 catch 分支也有同样的短路顺序。
- 修复：callback/catch 一旦结算，先调用带 generation 参数的 `completeProgrammaticScroll`；只有该 generation 确实仍为当前值且 document/chapter/host fence 仍有效时，才执行 pixel fallback、持久化或进度更新。若用户滚动或新程序化滚动已取得所有权，旧 generation completion 返回 false，不会清除新状态。
- 实际调用链：`ScopedWebViewJavascriptExecutor.onNavigationStarted` → canceled callback(null) → `LegacyReaderDomViewportAdapter` completion → Activity `onRestored` → release own scroll generation → current-document-only fallback/persistence。新旧文档相同 URL 时仍由 host generation 隔离。
- 回归源码：新增 Activity contract，要求 callback 与同步异常 catch 均先完成本次 generation，再检查 `restoreIsCurrent()`；原有 `ReadAloudReaderScrollStateTest` 已覆盖用户滚动使旧 generation 失效、不能完成新状态的语义。
- 固定上游：不改变 pinned Legado 的可见行采集、`ReadBook.saveRead()`、Bookmark.chapterPos 或 Canvas 进度契约。
- 验证边界：源码/测试/调用链静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：688。

---

# 第二类专属编号 686｜让 WebView 导航取消可靠完成旧文档异步回调

- 日期：2026-12-27；基线 main：`99cbd1fa03860977c0606b481130e0c22c952056`；承接任务685；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`ScopedWebViewJavascriptExecutor.onNavigationStarted()` 只清空 pending evaluation 计数并恢复 JavaScript 设置，却不完成旧 evaluation 的调用方 callback。WebView 在导航/销毁时可以丢弃旧 `evaluateJavascript` callback；DOM 视口重试因此可能永久保留 Activity 的 programmatic-scroll generation，净化 page-ready 也可能永久等待。若简单回调 null，DOM retry 又可能把 null 当作短暂失败并误打到同 URL 的新文档。
- 修复：执行器为每个 pending evaluation 保留 callback 与 generation；导航时在锁内一次性标记并清除旧请求、恢复原 JS 基线，锁外逐一以 null 完成 callback，隔离单个消费者异常；迟到的原始 WebView callback 通过同一 once guard 忽略。WebView host 在 page-start 增加独立 document generation，提供当前文档 fence；已销毁 host 的新 evaluation 立即 callback(null)。Activity 在净化 page-ready、DOM restore 入口和每轮 retry 的 `restoreIsCurrent` 中共同校验 host document generation，避免取消结果触发对新文档的重试。
- 实际调用链：`SourceChapterActivity.onLegacyReaderPageFinished` → `BadcatWebViewPurificationAdapter` → `LegacyReaderWebViewHost.evaluateJavascript` → `ScopedWebViewJavascriptExecutor`；导航/销毁取消 callback 后，由 Activity 的 generation/document/scroll fence 决定是否继续恢复或完成旧任务。Canvas 主路径不依赖该 WebView；历史 DOM/pixel 位置迁移和不支持页面 fallback 继续按需使用。
- 回归源码：扩展 `ScopedWebViewJavascriptExecutorTest` 覆盖导航时多个 pending callback 各自 null 一次、迟到旧结果不重复回调、新文档 lease 正常工作、一个取消消费者抛错不阻止其他 callback；扩展 `LegacyReaderDomViewportAdapterTest` 覆盖导航取消后旧 DOM restore 完成一次且不调度重试；扩展 Activity/host contract 锁定 host navigation generation 贯穿 page-ready 与 DOM restore fence。
- 固定上游：pinned `ReadBookActivity.onPause()` 仍先采集 `ReadView.updateScrollReadPosition()` 再 `ReadBook.saveRead()`；`ReadView.updateScrollReadPosition()` 仍仅在可见、布局可用且当前章节对象匹配时采集。任务不改变 Bookmark.chapterPos、Canvas progress、章节内容或位置持久化 key。
- 验证边界：完成源码、测试源码、固定上游和实际调用链静态审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：687。

---

# 第二类专属编号 685｜修正 DOM 视口重试异常回归中的过期方法签名断言

- 日期：2026-12-27；基线 main：`f9a2c1e05389541b704938afd79ee0efb7e51b8e`；承接任务684；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 根因：任务684已将重试调度封装为无参数的局部函数 `scheduleNextAttempt(): Boolean`，并在内部调用 `scheduleRetry(attempt)`；但 `SourceChapterReadAloudHostContractTest.domViewportRetryAdapterContainsDelayedEvaluatorAndSchedulerFailures` 仍断言源码包含 `scheduleNextAttempt(null)`。该断言与当前生产实现不一致，会把正确的函数签名误判为缺失。
- 修复：只修正回归契约，改为锁定真实的 `fun scheduleNextAttempt(): Boolean =` 声明；保留对 `runCatching { scheduleRetry(attempt) }.getOrDefault(false)`、逐轮 evaluator catch、attempt once guard 和最大重试次数的既有断言。不改生产实现、重试次数、32ms 调度、document/scroll fence 或 pixel fallback。
- 固定上游边界：pinned `ReadBookActivity.onPause()` 仍先采集 `ReadView.updateScrollReadPosition()` 再保存阅读状态；本任务不改变 Legado Bookmark/chapterPos、Canvas progress 或上游阅读位置语义。
- 验证边界：完成当前 main、生产 adapter 与回归源码的静态一致性复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：686。

---

# 第二类专属编号 684｜封闭 DOM 视口延迟重试中的同步异常

- 日期：2026-12-27；基线 main：`bd04a41d15aca747542471bc49d36dc698898cf2`；承接任务683；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务683的 Activity try/catch 只包围 `restoreParagraphViewportWithRetry` 的首次同步调用。首次 false/null 后，后续 attempt 由 `WebView.postDelayed` 在原 try/catch 返回后触发；如果第二/第三次 `evaluateJavascript` 因 WebView 销毁、JS lease 或 evaluator 临时异常同步抛出，异常会逃出 UI runnable，可能造成主线程崩溃，且 completion 不回调，programmatic-scroll generation 无法正常结束。
- 修复：将异常保护下沉到 adapter 的每次 attempt 内。延迟 attempt evaluator 抛错时按一次失败结果处理，在剩余次数内继续有界重试；达到次数上限、document/scroll fence 失效或调度器拒绝/抛错时，以 null 完成一次性 callback，让 Activity 走既有 pixel fallback/anchor retain 分支。若 evaluator 已同步回调后又抛错，attempt once guard 阻止二次完成；不改变成功结果、三次上限或32ms调度。
- 调用链：`SourceChapterActivity.restoreLegacyReaderPageFinished` → `LegacyReaderDomViewportAdapter.restoreParagraphViewportWithRetry` → 每轮 `ScopedWebViewJavascriptExecutor.evaluate`；每轮 evaluator 与 retry scheduler 异常均在 adapter 边界内收口，Activity 原有 documentVersion/chapter/scroll-generation fence 与 fallback owner 不变。
- 回归源码：新增延迟第二轮 evaluator 同步抛错后第三轮成功、所有 evaluator attempt 抛错后只完成一次 null、scheduler 抛错安全完成；Activity contract 锁定每轮 catch、调度异常保护、attempt once guard 与次数上限。
- 固定上游：pinned `ReadBookActivity.onPause()` 仍先 `ReadView.updateScrollReadPosition()` 再 `ReadBook.saveRead()`；本任务只修复 Badcat DOM fallback 的 evaluator retry 异常生命周期，不改变 Legado Bookmark/chapterPos、Canvas progress、章节分页或持久化语义。
- 安全边界：不修改 JS lease owner、AdBlock/AdMark 注入顺序、历史 preference keys、DOM paragraph ID、pixel fallback 语义；不删除旧阅读器主体/WebView fallback。
- 验证边界：完成当前 main、生产 adapter/Activity 调用链、回归源码及固定上游静态审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：685。

---

# 第二类专属编号 683｜同文档内有限重试 DOM 视口锚点恢复

- 日期：2026-12-27；基线 main：`579b9132273ad058c5d24f401f54891c8dcb8604`；承接任务682；固定 Legado 上游：`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：任务682失败时保留 anchor，但恢复入口只由 onPageFinished 触发；当前文档不会因 pending state 被保留而自动再次 page-finished，短暂 DOM/layout timing failure 缺少同文档重试。
- 修复：DOM viewport adapter 增加最多三次有限 evaluate，false/null 后由 Activity 在32ms后调度；成功立即结束，耗尽交给既有 pixel fallback/anchor retain。每次 callback/整体完成均 once guard；chapter/document fence 失效、用户滚动使 programmatic generation 失效或 scheduler 失败时停止。
- 回归：adapter JVM 源码覆盖 false/null→success、最大次数、重复 callback、stale fence 和 scheduler 失败；Activity contract 锁定三次上限、32ms 调度和 scroll/document fence。
- 固定上游：pinned ReadBookActivity.onPause → ReadView.updateScrollReadPosition → ReadBook.saveRead 顺序不变；只改善 Badcat WebView fallback，不改变 Legado Bookmark/chapterPos 或 Canvas 进度契约。
- 验证：源码与固定上游静态审查；Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK 均未运行；WebView fallback 保留。下一条 684。

---

# 第二类专属编号 682｜DOM 视口恢复失败时保留锚点并安全回退

- 日期：2026-12-27；基线 main：`5d1ad67cc4c18634029a07baff54bcd34c13afaa`；承接任务681；固定 Legado 上游：`330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 缺口：任务677将待恢复 viewport anchor 作为 one-shot plan 消费，但异步 DOM restore 返回 false/null、evaluateJavascript 同步抛错或恢复回调处理失败且没有可用 pixel fallback 时，pending paragraph ID/offset 已清空，后续页面无法重试。任务681还在拆分恢复方法时遗留一个多余的类级右花括号，导致后续 Activity 成员方法落在类外。
- 修复：DOM restore 成功时沿用原流程；失败时优先使用已保存的 pixel fallback。没有 pixel fallback 时，仅在 chapter URL + documentVersion 仍匹配且没有更新的 viewport capture 时，把原 paragraph ID/offset 重新登记为待重试状态。同步 evaluator 异常也走同一 fallback/retain 分支；重复 callback 不重复消费。将 native fallback anchor 清理推迟到实际恢复成功后，并移除任务681遗留的多余类级右花括号。
- 回归：扩展 LegacyReaderPageFinishedRestoreAdapterTest，覆盖同文档失败重试、stale chapter/document 拒绝重试及不覆盖更新 viewport；扩展 Activity contract 锁定异常 fallback、retry 接线和 Activity 成员作用域。
- 固定上游：pinned `ReadBookActivity.onPause()` 先调用 `ReadView.updateScrollReadPosition()` 再 `ReadBook.saveRead()`；`ReadView` 只在当前可见、布局有效且章节身份匹配时保存位置。本任务只修复 Badcat WebView fallback 的异步 DOM 位置恢复，不改变 Legado Bookmark/chapterPos 或 Canvas 进度契约。
- 验证：仅完成 GitHub 源码、固定上游与回归源码静态审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；WebView fallback 保留。
- 下一条第二类专属编号：683。

---

# 第二类专属编号 681｜净化注入完成后再恢复 WebView 阅读位置

- 日期：2026-12-27；基线 main：`68b37f28f836c4826fcdfecf3df40d24ebe1cd53`；承接任务680；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：`onLegacyReaderPageFinished` 启动 Badcat WebView AdBlock/AdMark 注入后立即消费 pending bookmark、DOM paragraph anchor 与 legacy pixel scroll 并执行恢复。注入由共享 JS executor 异步完成；当脚本修改正文 DOM/段落结构时，恢复可能针对注入前 DOM 执行，造成位置错乱或旧 DOM 节点定位失败。原有 URL/document fence 保护迟到回调，却没有建立“注入完成 → 阅读位置恢复”的顺序。
- 修复：`BadcatWebViewPurificationAdapter.onPageFinished` 增加 page-ready completion；有效页面无论是否配置注入脚本，都会建立 generation ticket 并完成回调。存在脚本时必须等待 host evaluator callback；无脚本时在当前 URL fence 通过后立即完成；同步 evaluator 异常时完成回调并记录警告，净化故障不阻塞阅读恢复。过期 URL/旧 generation 回调返回 false，不允许消费当前位置状态。
- Activity 接线：`onLegacyReaderPageFinished` 仅负责校验入口、提交净化注入并等待 page-ready；新的 `restoreLegacyReaderPageFinished` 才消费一次性书签/滚动/viewport 状态、执行 DOM anchor restore、刷新进度/搜索命中/高亮。恢复入口再次校验 Activity 生命周期、documentVersion、回调 URL 和当前 WebView URL；异常注入仍按原容错策略继续恢复。
- 生命周期：回调通过局部一次性 delivery guard 防止 evaluator 重复/迟到回调重复消费状态；generation ticket 在无脚本页面也推进，确保前一页面注入 callback 不能越过当前页面恢复；JavaScript 开关/lease owner 仍是 `LegacyReaderWebViewHost.ScopedWebViewJavascriptExecutor`，本任务不改变 JS enablement ownership。
- 回归源码：更新 `BadcatWebViewPurificationAdapterTest`，覆盖无脚本当前页 ticket、无脚本页使旧 ticket 失效、stale page 不得完成；新增 Activity contract 锁定“净化 callback 之后才消费 restore plan”及双重 document fence；更新模型契约以匹配具名参数调用。
- 固定上游对照：pinned `ReadBookActivity.onPause()` 仍先 `ReadView.updateScrollReadPosition()` 再 `ReadBook.saveRead()`；pinned `ReadView` 的页面/滚动状态不依赖 Badcat AdBlock/AdMark DOM 注入。本任务只收口 Badcat WebView fallback 页面完成顺序，不改变 Legado Bookmark/chapterPos、Canvas 分页/进度或净化规则语义。
- 验证边界：已审查当前 main、Activity 生产调用链、净化适配器/JS host 与固定上游 `ReadBookActivity.kt` / `ReadView.kt`；仅新增/调整回归源码和静态检查，未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。提交使用 `[skip ci]`。
- 下一条第二类专属编号：682。

---

# 第二类专属编号 680｜仅在 DOM 锚点成功持久化后完成旧像素进度迁移

- 日期：2026-12-27；基线 main：`df0ca58bbb98230b470ba890c3ecb8a7de5a8c43`；承接任务679；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：任务679的 lease completion 接在 `saveCurrentScrollPosition(onViewportPersisted)` 后，但 `persistReaderViewport` 原先无论 DOM capture 成功、结果为空、文档 fence 失效还是 evaluator 异常，都会调用无结果 callback。迁移状态机因此可能在没有写入有效 paragraph anchor 时清除 lease；后续 Canvas layout 又会因旧 pixel-only preference 重新创建 lease，造成不必要的 WebView document reload/反复迁移，且无法区分“保存流程结束”和“锚点确已持久化”。
- 修复：将 viewport persistence completion 改为显式 Boolean 结果；只有当前 source/book/chapter/document fence 有效且 paragraph snapshot 已写入 viewport preferences 时，才允许 `completeAfterViewportCapture` 清除 migration lease。pause/save 的完成回调仍在无 anchor、失效或异常时被唤醒，避免阻塞既有进度同步。
- 重试闭环：匹配的 pending lease 若对应 WebView document 已加载，不再重复请求 reload，而是进入 `captureLoadedDocument` 路径；capture 失败时保持 WebView 可见并保留 lease。后续滚动/保存或布局重试可直接在已加载 DOM 上再次捕获；成功持久化后清除匹配 lease 并重新调度 Canvas layout。新 lease 在尚无已加载文档时仍按原路径加载；新 lease 遇到旧文档时仍先 invalidate 再 reload。
- 上游契约：固定 `ReadBookActivity.onPause()` 在 `ReadView.updateScrollReadPosition()` 后调用 `ReadBook.saveRead()`；本地 pause callback 仍保证同步流程继续，不把 DOM anchor capture 失败升级为阅读保存阻塞。此任务只修复 Badcat 旧像素进度到 paragraph anchor 的迁移门禁，不改变 Legado Bookmark/chapterPos 或 Canvas source UTF-16 契约。
- 回归源码：扩展 `LegacyReaderPositionMigrationTest`，覆盖已加载文档走 capture 而非 reload、未加载文档继续 load、未成功持久化 anchor 不得完成 lease、成功后只清理匹配 lease；扩展 Activity contract 锁定 capture 结果、重试路径及实际生产接线。
- 验证边界：仅完成当前 main、生产调用链、固定上游 `ReadBookActivity.kt` / `ReadView.kt` 与回归源码静态审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。提交使用 `[skip ci]`。
- 下一条第二类专属编号：681。

---

# 第二类专属编号 679｜收口旧像素进度转 DOM 锚点的迁移状态机

- 日期：2026-12-27；基线 main：`d66b21e43b4564cbb9c9920b8bc101f87905bc8c`；承接任务678；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 扩展 `LegacyReaderPositionMigration`，统一负责历史 pixel-only progress 的 pending chapter/document lease 创建、匹配、stale 清理、WebView reload invalidate 决策与 fenced completion；Activity 保留 preference/source-position 读取、WebView document load 和 Canvas layout 触发。
- 新增 4 项 JVM 状态机回归并更新 page-finished/Activity contract；仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI/APK 未运行。WebView fallback 保留。下一条第二类专属编号：680。

---

# 第二类专属编号 678｜迁出旧 DOM 朗读段落高亮与清理执行

- 日期：2026-12-27；基线 main：`239d7b2feb2bf4f93ec66b7ddf166d33d58e5150`；承接任务677；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 新增 `LegacyReaderDomReadAloudAdapter`，接管旧 WebView 段落 DOM 高亮、UTF-16 文本节点跟随滚动和 class 清理；Activity 保留 Canvas/DOM 分流、speech/document/chapter/scroll generation fence 和进度持久化。
- 新增 3 项 JVM adapter 回归，修复旧 Activity 清理路径向 host 传入 null callback 的问题；更新朗读 Activity contract。静态审查，Gradle/JUnit/Instrumentation/API28/35/CI/APK 未运行；WebView fallback 保留。下一条第二类专属编号：679。

---

# 第二类专属编号 677｜迁出 page-finished 历史进度与书签恢复状态消费

- 日期：2026-12-27；基线 main：`39986b0204e1dcdb389dd4a08715468110c80e8e`；承接任务676；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 新增 `LegacyReaderPageFinishedRestoreAdapter`，负责按当前章节/文档身份规划并一次性消费历史 bookmark、pixel scroll、DOM viewport pending 状态；Activity 保留 page URL/生命周期 fence、WebView 滚动执行、scroll generation、持久化和 UI 更新。
- 新增 3 项 JVM 状态规划回归；修复 Activity contract 中任务675/676后已过期的 builder/load、DOM callback 和 purification 调用断言。仅静态审查，未运行 Gradle/JUnit/Instrumentation/API28/35/CI/APK。WebView fallback 保留。下一条第二类专属编号：678。

---

# 第二类专属编号 676｜迁出旧 DOM 阅读视口锚点的执行与结果解码

- 日期：2026-12-27；基线 main：`97f2922ba845e4f287c135e8afbdeeec73701ae2`；承接任务675；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Activity 的阅读位置持久化、page-finished 恢复、书签跳转、朗读高亮定位和 Canvas→WebView fallback 视口恢复，统一通过 `LegacyReaderDomViewportAdapter` 执行 DOM anchor capture/restore；Activity 继续持有章节/文档身份 fence、滚动 generation、生命周期、偏好写入和失败 fallback。
- 新增 JVM adapter 回归并更新 Activity 接线 contract；静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。WebView fallback 保留，旧阅读器主体未退役。下一条第二类专属编号：677。

---

# 第二类专属编号 675｜迁出旧 HTML 正文文档构建与版本加载职责

- 日期：2026-12-27；基线 main：`62fa621be192c720dadb5fbefadf500bb6164f99`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 将 `ReaderCssDocument.build → WebView.loadDataWithBaseURL` 与按 documentVersion 去重/失效状态迁入 `LegacyReaderDocumentAdapter`；Activity 只准备当前章节输入、切换 renderer 可见性并调用适配器。
- 保留惰性 WebView 创建、synthetic base URL、章节/文档版本 fence、书签恢复与旧 scrollY 迁移触发的显式 invalidate；不改变 HTML escaping、CSS 净化、净化回调、DOM anchor、朗读高亮或 fallback 策略。
- 新增 load-state JVM 回归与 Activity→adapter 源码接线契约。仅静态审查；Gradle/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。
- 本任务只迁出 HTML document builder/load owner，不代表旧 renderer 已退役；DOM anchor restore、净化 page-finished、旧进度/书签迁移及 DOM 朗读仍在 Activity/fallback 路径。下一步继续拆分 DOM 生命周期职责。下一条第二类专属编号：676。

---

# 第二类专属编号 674｜让用户 CSS profile 的 !important 穿过安全净化与原生投影

- 日期：2026-12-27；基线 main：`38801db430109725cb51d740f96126058bad7e4a`；承接任务673；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：任务673已让 HTML stylesheet/inline declaration parser 识别 `!important` 与 `! important`，但真实用户 CSS profile 入口 `ReaderCssDocument.sanitizeDeclarations` 仍将包含 `important` 的值全部丢弃，且其安全字符白名单不接受 `!`；即使绕过 sanitizer，`renderNativeRules` 的 property value gate 也会把尾部优先级标记一起送入颜色、字体等值校验而拒绝。导致用户 CSS 编辑器/导入 profile 无法把 important 带入 Canvas 阅读器，形成 profile sanitizer → native projection → HTML cascade 的断链。
- 修复：在 ReaderCssDocument 统一解析终端 priority marker，允许 `!` 与大小写不敏感的 `important` 之间有 CSS 空白；净化前先剥离 marker 校验原属性值，输出时规范化保留 ` !important`。native gate 对剥离后的属性值执行原有受限校验，最终 CSS 仍保留 priority marker。非终端的 important 字样、URL/脚本表达式、未知属性和不支持取值继续拒绝。
- 真实调用链：profile JSON/private preferences → `activeCss/nativeCss` → `renderRules/renderNativeRules` → `sanitizeDeclarations` → priority extraction + property allowlist/value gate → scoped CSS → `LegadoPageHtmlSpannedParser.normalizeHtmlCss` → `parseCssDeclarations/applyCssRulesToTag` → Spanned foreground/style markers → Legado HTML measured columns/StaticLayout → ReaderView Canvas；preview 同样保留规范化 priority marker。
- 回归源码：JVM 测试覆盖 compact/spaced/case-insensitive marker、非终端关键字与脚本值拒绝、native property gate 对 stripped value 校验和 WebView preview CSS 保留；Android instrumentation 通过真实 `ReaderCssDocument.renderNativeRules` → `additionalCss` → HTML parser，断言 important 压过更高 specificity 普通规则、inline important 压过 stylesheet important，并保持 source UTF-16 round-trip。
- 固定上游边界：pinned `TextChapterLayout.kt` 仍由 Spanned/StaticLayout 测量 HTML，`TextHtmlColumn.kt` 仍按 TextPaint 绘制；本次只补 Badcat profile sanitizer/native projection 与已迁移 CSS cascade 之间的断链，不修改 Legado 正文布局、分页、章节模型或 Canvas 绘制契约。
- 验证：仅完成源码、调用链、测试源码与 pinned upstream 静态审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动 CI、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体和 WebView fallback 保留。提交使用 `[skip ci]`。
- 下一条第二类专属编号：675。

---

# 第二类专属编号 673｜正确解析带空白的 CSS !important 优先级标记

- 日期：2026-12-27；基线 main：`22db36bb763bb742cc52776021146aec69320bcc`；承接任务672；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：`parseCssDeclarations` 只用字符串 `endsWith("!important")` 识别声明优先级。CSS Syntax 的优先级标记允许 `!` 与 `important` 关键字之间存在空白；合法的 `! important` 因此被保留在属性值中，导致高优先级声明不能参与正确级联，部分属性还会被 native parser 拒绝并回退 WebView。
- 修复：统一通过尾部标记解析器识别大小写不敏感的 `important` 关键字，跳过其前的空白并要求紧邻优先级分隔符 `!`；同时保留标记前的属性值与原有声明顺序。普通值中出现相同单词但没有尾部 `!` 时不误判；不改变 specificity、源码顺序、inline style 优先级或 unsupported-value fallback。
- 生产调用链：embedded/external stylesheet 与 inline style → `parseCssDeclarations` → `CssDeclaration(value, important)` → `applyCssRulesToTag` 合并优先级 → `normalizeHtmlCss` → `parseCssSpanSpec` → Spanned → StaticLayout → ReaderView Canvas。
- 回归源码：Android parser instrumentation 覆盖 stylesheet 的 `! important` 压过更高 specificity 的普通声明，以及 inline `! important` 压过 stylesheet 的 `!important`；检查最终 ForegroundColorSpan 和 unsupported 状态。
- 固定上游边界：pinned `TextChapterLayout.kt` 仍以 HTML Spanned/StaticLayout 承担章节测量，`TextHtmlColumn.kt` 仍按测量列与 TextPaint 绘制；本修复位于 Badcat CSS declaration/cascade bridge，不修改 Legado 分页、章节模型或绘制契约。
- 验证：仅完成 GitHub 当前源码、pinned 上游源码与回归源码静态审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；提交使用 `[skip ci]`。旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：674。

---

# 第二类专属编号 672｜子元素覆盖 font-family 时保留继承的 oblique 字体样式

- 日期：2026-12-27；基线 main：`7cc961ea901e9e111a9b2b87e9df2e17a7dcf2f1`；承接任务671；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：HTML/CSS parser 将每个元素的声明转换为嵌套 Spanned。父元素声明 `font-style: oblique <angle>` 后，子元素只声明新的 `font-family` 时，父级 CssTypefaceSpan 虽保留了视觉 skew，但子级 CssTypefaceSpan 仅从 Typeface.ITALIC 读取继承样式；oblique 角度并不编码在 Typeface.ITALIC 中。子级因此按 normal face 选字体，再继承父级的残余 skew。若父级正好使用 exact-angle @font-face，父级残余 skew 为0，子级便丢失 oblique 字体面语义；若子级家族有独立 oblique face，也无法选中。
- 修复：HTML 规范化遍历维护每个元素的 computed inherited font-style。子元素显式覆盖 font-family、但未覆盖 font-style 且继承值为 oblique 时，将继承的 oblique 角度物化到该子元素自己的 native CSS span；子级 resolver 因此按其新 font-family 选择正确的 oblique @font-face，缺少该面时也按同一角度走 synthetic skew。子级显式声明 normal/italic/oblique 时保持自身级联值，不注入父值；不改变普通继承、字体下载、缓存和 fallback owner。
- 生产调用链：CSS selector/inline cascade → `normalizeHtmlCss` 元素栈与 `computedFontStyle` → 子级 native CSS span → `parseCssSpanSpec` → `CssTypefaceSpan` → `resolveTypefaceMatch` → TextPaint → StaticLayout → ReaderView Canvas。
- 回归源码：新增 Android parser instrumentation，构造父级 exact-angle oblique 字体面、子级新 family 同时提供 normal/oblique 两面，检查子级最终 TextPaint 选择新 family 的 oblique face，而非 normal face；并检查 exact match 不重复施加 skew。
- 上游边界：固定 Legado `TextChapterLayout.kt` 继续以 Spanned/StaticLayout 测量，`TextHtmlColumn.kt` 继续按 TextPaint 绘制；继承属性与 @font-face 选择属于 Badcat CSS bridge，本任务不改上游分页/章节模型。
- 验证：仅完成源码、测试源码和真实调用链静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体和 WebView fallback 保留。
- 下一条第二类专属编号：673。

---

# 第二类专属编号 671｜按 CSS Fonts 4 收口 normal/italic/oblique 字体面回退

- 日期：2026-12-27；基线 main：`fa807b24995d74e7b41e80c54f2e932b05897f42`；承接任务670；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务667–670 逐步补齐 oblique 请求的方向匹配，但普通 normal/italic 请求仍使用“先筛同类 face，否则对全部候选只按字重排序”的旧路径；normal 请求因此可能跳过 CSS Fonts 4 要优先检查的非负 oblique face，italic 请求也可能在缺少 italic face 时错误选择 normal 而不是正向 oblique。另一个边界是非零 oblique 请求把 authored `oblique:0deg` 当作 normal synthetic face，令其越过 italic fallback。
- 修复：统一在字重匹配前执行样式阶段排名：normal 请求按非负 oblique（角度升序）→ normal → italic → 负向 oblique（接近0优先）；italic 请求按 authored italic → oblique ≥11deg（升序）→ 正向 oblique <11deg（降序）→ normal → 非正向 oblique；既有 oblique 请求保留方向/11deg 规则，并仅将真正的 normal face 用作 synthetic shear。authored `oblique:0deg` 对非零请求留在非正向 oblique 回退阶段；normal/italic 选中 authored oblique 时保留该字体面，不把它重建成合成 normal/italic。
- 生产调用链：CSS font-style/font-weight → `parseFontFaceRules` 及 `selectFontFaceKey` → `resolveTypefaceMatch` → `CssTypefaceSpan` → TextPaint/StaticLayout → ReaderView Canvas；不改变字体下载、缓存、Typeface owner 或 fallback 生命周期。
- 回归：新增 normal/italic style order、oblique 角度阶段、style-before-weight、零角度 authored face 非零请求回退测试；保留既有 0deg 请求、正负方向、11deg 边界和 residual shear 回归。
- 上游/规范：固定 Legado `ContentTextView.kt`、`TextHtmlColumn.kt`、`TextChapterLayout.kt` 仍负责 Canvas/TextPaint/Spanned/StaticLayout 的布局绘制契约；面选择是 Badcat CSS 扩展。按 W3C CSS Fonts Module Level 4 §5.2（2026-12-03 Working Draft）核对 normal、italic、oblique 的离散静态 face 顺序：https://www.w3.org/TR/css-fonts-4/#font-matching-algorithm。
- 验证：仅完成源码、回归断言和真实调用链静态审查；Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK 均 NOT RUN。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体和 WebView fallback 保留。
- 下一条第二类专属编号：672。

---

# 第二类专属编号 670｜修正 @font-face oblique 0deg 匹配边界

- 日期：2026-12-27；基线 main：`8474a1a79d5804522e6effd23a6b7a8ffac8bbe3`；承接任务669；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务669的方向匹配为 targetAngle==0 单独分支，并将 normal face 排在正向 oblique face 之前。CSS Fonts 4 §5.2 将 0deg 纳入“angle >= 0deg 且 < 11deg”分支；该分支应先检查正向 oblique 候选（从小角度到大角度），再生成 synthetic oblique，随后检查正向 italic、负向 oblique 与负向 italic。旧顺序会在 0deg 请求时错选 normal face，跳过更优的正向 oblique face。
- 修复：0deg 现在先选 exact oblique:0，再按角度升序选正向 oblique face；无正向 face 时才选 normal face 供 TextPaint synthetic skew，之后 italic，最后负向 oblique。CSS weight rank 仍在样式/角度阶段之后。
- 生产调用链：CSS `@font-face font-style:oblique 0deg` → `parseFontFaceRules` → oblique face key → `selectFontFaceKey` → `resolveTypefaceMatch` → `CssTypefaceSpan` → TextPaint/StaticLayout → ReaderView Canvas。未增加辅助空壳，不改变字体请求、缓存和 fallback owner。
- 回归：解析器新增 `oblique 0deg` descriptor；matcher 覆盖正向角度升序、exact zero、正向 face 优先于 synthetic normal、normal 优先 italic、italic 优先负向 oblique，以及负向候选从接近0开始回退。
- 上游对照：固定 Legado `ContentTextView.kt`、`TextHtmlColumn.kt`、`TextChapterLayout.kt`（commit `330e606c4d57e08adc056ff8ab7a4132c784da9`）继续使用 Android Canvas/TextPaint/Spanned/StaticLayout 正文测量与绘制契约；字体匹配属于 Badcat CSS 扩展。规范依据 W3C CSS Fonts Module Level 4 §5.2（2026-12-03 Working Draft）：https://www.w3.org/TR/css-fonts-4/#font-matching-algorithm。仅修复离散单角度 face 的 0deg 边界，不扩展变量字体或范围描述符。
- 验证边界：本轮只更新生产代码、JVM 回归源码与文档；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体和 WebView fallback 保留。
- 下一条第二类专属编号：671。

---

# 第二类专属编号 669｜按 CSS Fonts 4 修正 @font-face oblique 方向匹配

- 日期：2026-12-27；基线 main：`9712bae1f8c2cea6ace1466d3de0357bddb51d9a`；承接任务668；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修正：移除绝对角度最近匹配；按 CSS Fonts 4 §5.2 对正负角度执行镜像方向搜索，11deg 以上优先同方向较大角度，低于11deg优先同方向较小角度；同方向缺失时依次使用 normal synthetic skew、italic、反方向 oblique。角度阶段优先于字重阶段，选中 italic fallback 时保留 Typeface italic 属性。
- 回归：覆盖正负角度、阈值两侧、normal/italic/反方向 fallback 和角度/字重顺序；既有 Spanned/TextPaint residual instrumentation 保留。静态审查，验证未运行。下一条 670。详情见 `docs/task-registers/02-READER-669.md`。

---

# 第二类专属编号 668｜按目标斜角补齐 @font-face oblique 最近字体面的残余倾斜

- 日期：2026-12-27；基线 main：`aff5fcc1be0030935f979251ff56c0f0e48aa13c`；承接任务667；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：任务667已按 oblique 角度最近匹配 @font-face，但当请求角度与选中 face descriptor 不同（例如请求20deg、只有10deg face）时，旧逻辑把 synthetic skew 直接清零，最终只显示10deg face，未达到 CSS 请求角度。仅在角度完全相同时清零才正确。
- 修复：ResolvedTypeface 增加 residual skew；按目标角度与所选 face descriptor 的 shear 系数之差计算剩余 TextPaint.textSkewX。完全匹配时残余为0；最近 face 角度不同时只叠加差值；无 oblique face 时仍走完整 synthetic skew。normal/italic 及字体面选择、下载限制和缓存行为不变。
- 实际调用链：CSS @font-face descriptor → face key/nearest-angle matcher → resolveTypefaceMatch → CssTypefaceSpan.updateMeasureState/updateDrawState → TextPaint.textSkewX → StaticLayout measured columns → ReaderView Canvas。JVM 回归覆盖 exact/positive/negative residual；Android instrumentation 通过内嵌 stylesheet、实际 Spanned spans 与 TextPaint 检查 exact-angle 与 nearest-angle 两条路径。
- 上游边界：固定 Legado 正文布局仍使用 Android Spanned/TextPaint/StaticLayout 契约；本修复只调整 Badcat CSS 字体面与 TextPaint 之间的斜切增量，不改 Book/Chapter/TextChapterLayout 模型。
- 验证：仅静态源码/调用链审查；未运行 Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；旧阅读器主体和 WebView fallback 保留。
- 下一条第二类专属编号：669。

---

# 第二类专属编号 667｜接通 @font-face oblique 字体面匹配与 Canvas 测量

- 日期：2026-12-26；基线 main：`5ddca0d0182b5c33851e480d422c561635b81e09`；承接任务666；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口根因：普通 CSS `font-style:oblique` 已由任务663接入 TextPaint skew，但 `LegadoPageCssFontResolver.FontFace`、字体缓存 key 与 `selectFontFaceKey` 仅建模 normal/italic。解析 `@font-face` 时拒绝 oblique descriptor，导致可按章节 CSS 预加载的字体整章回退 WebView。
- 修复：字体面模型新增独立 oblique angle；支持默认14deg及单一 [-30deg,30deg] 的 deg 角度 descriptor。key 明确区分 normal/italic/oblique，先按 oblique 角度最近匹配，再按 CSS 字重匹配；CSS oblique span 在选中 oblique face 时使用该 Typeface 且不重复施加 synthetic skew，无匹配 oblique face 时仍沿用普通 CSS oblique 的有界 TextPaint skew 路径。既有 normal/italic matcher 保持原有 API/行为。
- 安全边界：仅支持单角度、deg、[-30,30]；角度范围描述符、多角度、rad/grad、超范围及其它未建模 descriptor 继续 fail-closed 到 WebView。字体下载的书源上下文、URL fallback、请求 generation fence、16 faces/单字体4MiB/总计8MiB/15秒限制及缓存所有权不变。用户自定义 CSS profile 不获得外部字体下载权限。
- 实际调用链：Activity 布局输入解析 → `LegadoPageCssFontResolver.resolve/parseFontFaceRules` → Legado `AnalyzeUrl` 下载与章节级 Typeface map → immutable layout input → `LegadoPageHtmlSpannedParser.normalizeHtmlCss` / `CssTypefaceSpan` → MetricAffectingSpan 更新测量 TextPaint → StaticLayout measured columns → ReaderView Canvas。新增 Android instrumentation 锁定 stylesheet @font-face → 实际 Spanned span → TextPaint Typeface/skew；JVM 回归锁定解析、角度匹配和非法语法拒绝。
- 上游对照：固定 Legado 的章节排版仍以 Android Spanned/TextPaint/StaticLayout 为测量契约；CSS @font-face 下载与 face descriptor 匹配是 Badcat 原生 CSS 扩展，不篡改上游 Book/Chapter 模型或 TextChapterLayout 契约。
- 验证：仅完成源码静态复核；未运行 Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；WebView fallback 和旧阅读器主体继续保留。
- 下一条第二类专属编号：668。

---

# 第二类专属编号 666｜修正快速启动文档滞后的阅读器任务状态

- 日期：2026-12-26；基线 main：`2e73307e44d64b9571a55cdb4ab6c82aec1d2934`；承接任务665；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 发现：第二类索引与专属登记簿已将任务665列为最新任务、下一条编号为666，但 `docs/LEGADO-CORE-QUICK-START.md` 仍把任务663列为最新任务，并错误地把下一条编号写成665。快速启动文档因此会把后续执行引向已完成的旧记录，和 main 当前索引/登记簿冲突。
- 修复：将快速启动摘要更新为任务666，并保留任务665的具体 oblique instrumentation 修复说明；同步第二类索引与登记簿的顶部记录，使三处编号、最新状态和下一条编号一致。
- 范围审查：这是必读入口状态同步，不改变生产代码、测试代码、CSS 能力边界或阅读器运行行为。任务665确认的 `@font-face` oblique descriptor 仍走 WebView fallback；旧阅读器主体与 fallback 继续保留。没有把本次文档同步误记为功能迁移或验证通过。
- 验证：静态检查三个必读入口及独立任务记录的编号、链接和下一条编号；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类/APK。文档-only 提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：667。

---

# 第二类专属编号 665｜修复 oblique 原生 CSS 解析的过期回归契约

- 日期：2026-12-26；基线 main：`b15f14bcd6cbe1c800aeb444acaa71bb1782c0df`；承接任务664；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务663已将普通 CSS `font-style:oblique`、默认14deg及有界单一 deg 角度接入 Spanned/Canvas；但 `LegadoPageHtmlSpannedParserTest` 仍保留任务543时期“oblique 必须 fail-closed”的旧断言。该测试与当前生产解析器及任务663/664回归相矛盾，执行对应 Android instrumentation 时会把已支持功能错误判为失败。
- 修复：将旧测试改为覆盖 stylesheet 的 normal/italic/default oblique/10deg oblique，以及 inline -12deg oblique；对每种样式检查实际 `MetricAffectingSpan` 更新后的 TextPaint skew/typeface，而不是只检查解析结果。越界角度、多角度和非 deg 单位仍明确断言 fail-closed。
- 实际调用链：活动 stylesheet/inline CSS → `parseCssSpanSpec()` → `CssTypefaceSpan.updateMeasureState()` → `TextPaint.textSkewX` → measured HTML column → ReaderView Canvas；本任务修复的是这条生产链对应的 instrumentation 契约，不增加辅助空壳或改变生产行为。
- 上游对照：固定 Legado `TextHtmlColumn.kt` 已持有并应用 TextPaint 的斜切属性；Badcat 的 `LegadoPageHtmlColumn`/ReaderView 已在任务663接通对应值。本任务不修改上游模型或字体下载契约。
- 边界：`@font-face` 的 oblique face descriptor 仍不支持并继续 WebView fallback；本任务不把该边界误记为已完成，也不删除 WebView fallback。
- 验证：仅完成源码/测试契约静态复核；未运行 Gradle、Kotlin 编译、JUnit、Android instrumentation、API28/API35、第一层 CI、第二层八大类或 APK 构建。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：666。

---

# 第二类专属编号 664｜收口 oblique 继承回归并复审阅读器当前边界

- 日期：2026-12-26；基线 main：`7968b86ff31da3c766bc104b229848299065471b`；承接任务 663。
- 回归修正：将 `font-style:normal` 测试改为嵌套在 oblique 父元素内部，实际验证子元素清除继承 skew；修正 Kotlin 位运算断言括号，避免断言表达式解析歧义。生产代码不变。
- 必读复核：AGENTS.md、LEGADO-CORE-QUICK-START.md、PROJECT-TASK-CATEGORIES.md、project-completion-checklist.md、02-READER-INDEX.md、任务662/663记录；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的 ContentTextView、TextHtmlColumn、HighlightDraw、TextChapterLayout。确认上游以 Spanned/StaticLayout/Canvas 为正文布局基础；Badcat DOM 注入与 WebView fallback 属兼容层。
- 当前已迁移证据复核：
  - 阅读器手势/键盘滚轮/自动翻页/九宫格动作/进度与本书搜索：任务553–564。
  - 选区、朗读、词典、书签、高亮编辑/备注：任务586–606及后续记录。
  - WebView host 生命周期、AdBlock/AdMark JS lease、URL/document fence、异常和并发回调隔离：任务546–551、631–635；这些能力仍服务于 fallback，不代表 DOM 页面已原生化。
  - HTML 属性/tokenizer、raw-text/template/foreign-content、base URL、图片 alt/资源与预览：任务511–532；未声称完整 HTML5/SVG/MathML 等价。
  - DOM 书签 ID/source UTF-16/旧 scrollY 迁移回退：任务622–625；兼容链继续保留。
  - 原生 CSS 子集：任务578、580–645、656–663；复杂/未知语法 fail-closed 到 WebView。
- 当前未闭合边界：DOM-only/JS 驱动页面仍依赖 WebView fallback；HTML5/SVG/MathML 与特殊资源语义未完成全量等价证明；CSS 仍有多重 text-shadow、@font-face oblique、from-font、现代颜色语法及部分 feature cascade 等 fallback；旧 DOM/像素位置和历史书签兼容虽有 fence/迁移逻辑，仍需完整设备验收。
- 退役规则：不得删除旧阅读器主体、WebView fallback 或新阅读器仍依赖的兼容层；只有正文/CSS/图片资源/进度/书签/朗读/链接交互等等价接管并完成规定验收后才允许退役。
- 验证：本轮仅 GitHub 源码与 pinned upstream 静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类/APK。无验证授权，不触发验证；未访问服务器、未修改 workflow、未操作原始 APK/数据。
- 下一条第二类专属编号：665。

---

# 第二类专属编号 663｜为原生 Canvas CSS font-style 增加 oblique 斜体角度

- 日期：2026-12-26；基线 main：`c0e364d3a02d87556eb7fa9399e86a79aca46534`；承接任务 662。
- 缺口：native CSS gate/parser 只接受 normal/italic，普通 stylesheet/inline 的 `font-style:oblique` 及角度均 fail-closed；但 LegadoPageHtmlColumn 已捕获 `textSkewX`，ReaderView 已将其写入 Canvas TextPaint，实际绘制链已有能力。
- 修复：普通 CSS 声明支持 `oblique` 默认 14deg，以及单一有界 `deg` 角度 [-30deg,30deg]；通过 `-tan(angle)` 写入 TextPaint.textSkewX，不伪装成 Typeface italic。normal/italic 显式清零继承 skew；子元素未声明 font-style 时保留父级 skew。非法单位、超范围和多角度语法 fail-closed。
- 保留边界：`@font-face` 的 oblique face descriptor 仍不支持，因为现有 custom Typeface matcher 只能选择 normal/italic face；该场景继续 WebView fallback。
- 调用链：CSS profile/inline style → ReaderCssDocument font-style gate → parseCssSpanSpec → CssTypefaceSpan.updateMeasureState/updateDrawState → measured metricPaint.textSkewX → LegadoPageHtmlColumn.textSkewX → ReaderView paint.textSkewX → Canvas。
- 回归：ReaderCssDocumentTest 覆盖 normal/italic/default oblique/±30deg 和非法角度；LegadoPageHtmlCssNativeTest 覆盖默认14deg、负角度、italic/normal 清零及超范围拒绝；layout producer test 检查 textSkewX 进入真实 measured column；ReaderView contract 锁定 Canvas 应用。
- 文档：更新 reader-css-customization.md，区分普通 CSS oblique 与 @font-face oblique descriptor 的能力边界。
- 验证：仅源码静态审查；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：664。

---

# 第二类专属编号 662｜将 em 单位 CSS text-shadow 接入原生 Canvas

- 日期：2026-12-26；基线 main：`a59069f457171429d9bcd6e269ed8646b9a30b89`；承接任务 661。
- 缺口：任务656已支持单层 text-shadow 的 px/pt 与 currentColor，但常见的 em 偏移/模糊值仍触发 WebView fallback；模型只有绝对 px 字段，无法在不同字号的继承文本列上解析相对长度。
- 修复：`LegadoPageCssTextShadow` 增加 dxEm/dyEm/blurEm，并提供 `resolve(textSizePx)`；parser 对每个 shadow 长度分别保留 px/pt 或 em，限制 em 比例和 blur 非负；native CSS gate 同步允许 bounded em。Canvas ReaderView 在最终 TextPaint.textSize/color 确定后解析相对长度并设置 shadow；Spanned CharacterStyle 路径也使用相同 resolve 逻辑。
- 继承语义：text-shadow 的 em 保持相对值，继承到不同字号子元素时按该 text run 的字号解析；currentColor 继续按当前元素的 color 解析（任务658已按 CSS Color 4 锁定）。
- 调用链：CSS profile / inline style → ReaderCssDocument native gate → parseCssTextShadow → LegadoPageCssTextShadow(px+em) → measured HTML column → ReaderView TextPaint.resolve(textSize) → setShadowLayer → Canvas。
- 回归：ReaderCssDocumentTest 覆盖 em 接受/rem 拒绝；Spanned parser test 覆盖混合 em/px 与 resolve 数值；layout producer test 覆盖父级 em shadow 继承到 20px/40px 文本列时分别解析；ReaderView contract 锁定实际 resolve 后绘制。
- 文档：更新 reader-css-customization.md，明确单层 shadow 支持单位与多层/复杂语法 fallback 边界。
- 验证：仅源码静态核对；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：663。

---

# 第二类专属编号 661｜修正 em/百分比装饰粗细的声明元素字号解析

- 日期：2026-12-26；基线 main：`c061f9909e85a55520155bf5f328657545fe81fc`；承接任务 660。
- 复核：任务660把 em/% 粗细乘以每个 measured child column 的 textSize，这是错误的。CSS Text Decoration Level 4 规定 text-decoration-thickness 不继承，但父元素产生的 decoration 会延伸到后代；相对值按 decoration originating element 的 font-size 计算，厚度在整段装饰范围内保持一致，不随子元素字号变化。规范：https://www.w3.org/TR/css-text-decor-4/#text-decoration-thickness-property
- 修复：为同一次 `applyCssSpanSpec` 产生的 `CssFontSizeSpan` 与 `CssTextDecorationThicknessSpan` 加入 ownerToken；measured producer 对相对厚度查找覆盖完整 decoration span 的字号 span，按范围从外到内应用。优先同 owner 的字号、较大范围祖先字号；同范围祖先按 Spanned span 顺序识别，排除后关闭合的子元素字号。最终将 fraction × originating fontSize 解析为固定 px，所有后代列复用。
- 调用链：CSS style → applyCssSpanSpec ownerToken → CssFontSizeSpan/CssTextDecorationThicknessSpan → measured producer resolve owner font size → LegadoPageHtmlColumn.decorationThicknessPx → Canvas painter。
- 回归：新增父元素 20px + 0.5em 装饰、子元素 40px/10px 字号的恒定 10px 测试；新增父级字号 span 与子级内容范围相同的嵌套场景，确保不误取子字号；同一元素自身 40px + 0.5em 仍为 20px。
- 文档：更正任务660的“每列字号解析”说明，改为 decoration originating element 字号；列出 CSSWG 规范边界。
- 验证：源码与 CSSWG 规范静态对照；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：662。

---

# 第二类专属编号 660｜将 em 单位的 text-decoration-thickness 接入原生测量

- 日期：2026-12-26；基线 main：`3d0d9d8c97202b53833f7bf8c7e94569d6ca022f`；承接任务 659。
- 缺口：native CSS gate 与 Spanned parser 已支持 text-decoration-thickness 的 px/pt/%/auto/0，但拒绝常用的 em；Canvas measured column 已有 `decorationThicknessFraction × metricPaint.textSize` 的相对尺寸路径，因此无需另造布局模型。
- 修复：native gate 与 parser 接受有界非负 em 值，并将 em 数值写入既有 fraction 字段；producer 按每个 column 的实际 textSize 解析为 px。保留 px/pt/%/auto/0 行为，负值、超范围、rem、calc、var 和 from-font 继续 fail-closed。
- 调用链：CSS profile / inline style → ReaderCssDocument native gate → parseCssSpanSpec → CssTextDecorationThicknessSpan → measured HTML column `decorationThicknessFraction` → `fraction × metricPaint.textSize` → Canvas decoration painter。
- 回归：ReaderCssDocumentTest 将 0.5em 纳入有效值并保留 rem 拒绝；Spanned parser test 检查 em fraction；layout producer test 检查 0.5em 在 20px 字体下解析为 10px，且源偏移不变。
- 文档：更新 reader-css-customization.md，列出原生支持单位和 WebView fallback 边界。
- 验证：仅源码静态核对；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：661。

---

# 第二类专属编号 659｜补齐原生 CSS font-variant-caps OpenType 模式

- 日期：2026-12-26；基线 main：`61ce9ba65cfe50f64d23cfc915daaa6f38d5875e`；承接任务 658。
- 缺口：reader CSS guide 明确记录原生路径只支持 `small-caps`，`all-small-caps`、`petite-caps`、`all-petite-caps`、`unicase`、`titling-caps` 均 fail-closed；但这些值可通过标准 OpenType feature tags 映射到现有 `CssFontFeatureSpan → TextPaint.fontFeatureSettings → measured column → Canvas` 调用链。
- 修复：`font-variant` / `font-variant-caps` 支持 `normal`、`small-caps`、`all-small-caps`、`petite-caps`、`all-petite-caps`、`unicase`、`titling-caps`，分别映射 `normal`、`'smcp' 1`、`'smcp' 1, 'c2sc' 1`、`'pcap' 1`、`'pcap' 1, 'c2pc' 1`、`'unic' 1`、`'titl' 1`。native CSS gate 同步校验值；与低层 `font-feature-settings` 同时出现时 fail-closed，避免当前 native cascade 错误覆盖。
- 调用链：CSS profile / inline style → ReaderCssDocument validation → parseCssSpanSpec → CssFontFeatureSpan → TextPaintMetrics/HTML measured column → ReaderView TextPaint.fontFeatureSettings → Canvas glyph shaping。
- 回归：ReaderCssDocumentTest 覆盖所有标准 caps 值、非法 shorthand 与混用低层 feature 的 fallback；LegadoPageHtmlCssNativeTest 覆盖每种值最终写入 TextPaint 的 feature tag，并覆盖混用属性 fail-closed。
- 文档：更新 reader-css-customization.md，明确支持的值、OpenType 映射和组合属性的安全边界。
- 验证：仅源码静态对照；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：660。

---

# 第二类专属编号 658｜按 CSS Color 4 修正 text-shadow currentColor 继承语义

- 日期：2026-12-26；基线 main：`8f48856f7fe858ce9b46e9e910c2b0d4ba5c6a53`；承接任务 657。
- 复核：任务657把继承的 text-shadow currentColor 固化为声明元素颜色，这是错误的。W3C CSS Color Module Level 4 规定 currentcolor 关键字本身计算值保持为关键字；在非 color 属性中，其 used value 取该元素自身 color，因此继承 text-shadow 的 currentColor 在子元素上应按子元素自己的 color 解析。参考：https://www.w3.org/TR/2026/CRD-css-color-4-20261020/
- 修复：撤销任务657对 producer 的颜色跨度预解析，恢复 measured column 只携带最近的 `CssTextShadowSpan.shadow`；Canvas 绘制阶段仍通过 `shadow.color ?: paint.color` 按每个文字 column 的最终颜色解析 currentColor。显式颜色不变，none 仍由最内层 marker 重置。
- 回归：将 layout producer 测试修正为父元素声明 currentColor 阴影、子元素只改 color 时继承阴影跟随子元素颜色；子元素自声明 currentColor 阴影时仍使用自身颜色。
- 结论：任务657的“按声明元素固化 currentColor”实现已被本任务撤销；任务656的逐列解析实现恢复，并由 CSS Color 4 规范和回归测试锁定。
- 验证：规范对照与源码静态审查；Gradle/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：659。

---

# 第二类专属编号 657｜按声明元素解析继承 text-shadow 的 currentColor

- 日期：2026-12-26；基线 main：`d2b7af9c800ddebae727f072588878e08df84d1c`；承接任务 656。
- 发现：任务656将 `currentColor` 延迟到每个 Canvas column 的最终文字颜色解析。CSS `text-shadow` 是继承属性，currentColor 应按声明元素的 computed color 计算；若父元素声明红色阴影、子元素只覆盖文字颜色为蓝色，不能让继承的阴影随子元素变蓝。
- 修复：measured column 选择最内层 `CssTextShadowSpan`；当 shadow color 为 currentColor 时，沿该 shadow span 的完整范围寻找最近且覆盖整个声明范围的 `ForegroundColorSpan`，优先同元素/最近祖先的 computed color；排除只覆盖子元素的局部颜色 span；无显式颜色时回退阅读器基础文字色。显式颜色保持原值，`none` 仍重置。
- 调用链：Spanned span ranges → measured producer 的 shadow-span/covering-color resolution → immutable `LegadoPageCssTextShadow` → Canvas TextPaint；不改 sourceLayoutMap、章节偏移或命中范围。
- 回归源码：增加父元素 currentColor 阴影继承到子元素时仍保留父色、子元素自行声明 currentColor 阴影时使用子色的 layout producer 测试。
- 验证：仅源码静态核对；Gradle/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：658。

---

# 第二类专属编号 656｜将单层 CSS text-shadow 接入原生 Canvas 阅读器

- 日期：2026-12-26；基线 main：`eca4ac5eeb43881da019c243ab0152b450a4c75d`；承接任务 655。
- 缺口：`ReaderCssDocument.allowedProperties` 已允许用户 CSS 使用 `text-shadow`，WebView 文档可渲染，但 `renderNativeRules` 不接受该属性，因此含单层文字阴影的 CSS profile 会整页转入 WebView fallback；HTML Spanned parser、measured column 和 Canvas painter 也没有 text-shadow 数据通路。
- 修复：native CSS gate 与 Spanned parser 同步支持一个有界阴影：2 个偏移长度、可选非负 blur、可选颜色/currentColor；允许 `none` 清除祖先继承阴影。支持 px/pt 与 unitless zero，限制数值范围；多重阴影、calc/var、非法颜色/长度仍 fail-closed，继续使用原 WebView fallback。
- 实际调用链：CSS profile / inline style / stylesheet → ReaderCssDocument.renderNativeRules → normalizeHtmlCss / parseCssSpanSpec → CssTextShadowSpan → LegadoPageCssTextShadow → LegadoPageHtmlLayoutProducer measured column → LegadoPageReaderView TextPaint.setShadowLayer → Canvas。
- 状态与坐标：shadow marker 是非度量 CharacterStyle；不改变 StaticLayout glyph metrics、章节 UTF-16/sourceLayoutMap、图片/链接坐标或点击范围。Canvas 只在有阴影的 HTML column 使用独立 TextPaint 副本，currentColor 在最终文字颜色确定后解析，避免污染共享 Paint。
- 继承语义：measured column 选择最内层 shadow marker；显式 `text-shadow:none` 保留 reset marker 并覆盖父元素阴影；未声明属性继续继承父元素 marker。
- 回归源码：ReaderCssDocumentTest 覆盖 native gate 有效/非法值；LegadoPageHtmlSpannedParserTest 覆盖 rgba/currentColor、px/pt、none 覆盖继承、多重阴影拒绝和 source map；LegadoPageHtmlLayoutProducerTest 覆盖 measured column 与源偏移；ReaderPageViewContractTest 锁定实际 Canvas setShadowLayer 接线。
- 验证：源码静态审查；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：657。

---

# 第二类专属编号 655｜补齐多个嵌入式 JS 块的顺序格式化回归

- 日期：2026-12-26；基线 main：\`c5a56653225c59eb4557fe914704383913968752\`；承接任务 654；固定 Legado 上游：LegadoTeam/legado@\`330e606c4d57e08adc056ff8ab7a4132c784da9\`。
- 审查：任务654的 formatter scanner 已支持多个 \`<js>...</js>\` 块，并在每块之间保留普通文本；现有新增测试只覆盖单个块、\`@js:\`、\`@webjs:\` 和失败回退，没有直接锁定多块顺序，导致任务说明超出了实际回归覆盖。
- 修复：新增多个 \`<js>\` 块的顺序测试，断言 formatter 收到的 body 顺序、每个 wrapper 的重建结果及块间/前后普通文本均保留。
- 边界：仅补测试，不改生产 formatter；不运行 Gradle/JUnit/CI/APK。
- 下一条第二类专属编号：656。

---

# 第二类专属编号 654｜补齐上游 CodeEditViewModel 的嵌入式 JS 包装格式化

- 日期：2026-12-26；基线 main：\`473134bb21e7ff918467759eb73d1aa477e8d78c\`；承接任务 653；固定 Legado 上游：LegadoTeam/legado@\`330e606c4d57e08adc056ff8ab7a4132c784da9\`。
- 上游差异：固定上游 \`CodeEditViewModel.formatCode\` 在完整 \`{{...}}\` 表达式外，还会识别 \`<js>...</js>\`、\`@js:\` 和 \`@webjs:\`，仅格式化嵌入脚本并保留对应标记与相邻普通文本。任务652的初版 formatter 只处理完整双花括号表达式，其余文本整体格式化，可能破坏带嵌入 JS 的规则。
- 修复：新增 \`formatReplaceRuleScript\` 顺序扫描嵌入标记；逐块调用固定 js-beautify，保留 \`<js>\` / \`@js:\` / \`@webjs:\` 包装和前后普通文本；支持多个 \`<js>\` 块；遇到未闭合 \`</js>\` 或任一块格式化失败时整体返回原文，禁止部分改写。无包装普通 JS 仍走原有 formatter；完整 \`{{...}}\` 仍由既有专用分支优先处理。
- 调用链：替换内容 Sora → 格式化 → ReplaceRuleCodeFormatter → formatReplaceRuleScript → formatRuleExpression / embedded JS marker scan → offline js-beautify → 原始包装重建 → Sora Content → 原替换字段 TextWatcher/Preview/保存链。
- 回归源码：扩展 \`ReplaceRuleCodeFormatterTest\` 覆盖 \`<js>\`、\`@js:\`、\`@webjs:\`、多块、普通 JS、缺失闭合标签和 formatter 失败时不部分写回。
- 验证：源码与固定上游函数静态对照；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：655。

---

# 第二类专属编号 653｜修正 CSS wavy 原生支持后的矛盾回归断言

- 日期：2026-12-26；基线 main：`e8c59f0361407dab733423bd8193bae01548e577`；承接任务 652；固定 Legado 上游：LegadoTeam/legado@`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 发现：当前生产代码 `ReaderCssDocument.renderNativeRules` 与 `LegadoPageHtmlSpannedParser` 已接受 `text-decoration-style:wavy`，Canvas painter 与 measured-column 也有 wavy 路径；任务 637/638/640 已完成迁移。但 `ReaderCssDocumentTest.nativeCssProjectionAcceptsOnlyCanvasDecorationStyles` 仍断言 wavy 必须返回 null，与同文件后续测试及生产能力直接矛盾，会使 JVM 测试失败。
- 修复：将旧断言改为要求 wavy 原生投影成功，并保留 `blink` 未支持时 fail-closed 的断言；不改生产解析器、Canvas 绘制或 WebView fallback。
- 回归范围：对照 ReaderCssDocument native gate、Spanned parser、measured HTML column、Canvas painter 与任务 637/638/640 的实际生产调用链；检查同文件重复 wavy 测试后，确认矛盾只来自该历史断言。
- 验证：源码静态核对；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类/APK 均 NOT RUN。未修改 workflow、未访问服务器、未操作原始 APK/数据。
- 下一条第二类专属编号：654。

---

# 第二类专属编号 652｜将固定上游 JavaScript 格式化接入替换规则编辑器

- 日期：2026-12-26；基线 main：`d8d241503a195789389bb1c81ba2462841e1ac57`；承接任务 651；固定 Legado 上游：LegadoTeam/legado@`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定版本 `ReplaceEditActivity` 的全屏编辑实际调用 `CodeEditActivity`；`CodeEditViewModel.formatCode` 对 JavaScript 使用随 APK 打包的 `scripts/beautify.min.js`，通过 js-beautify 格式化，并对完整 `{{...}}` 规则表达式保留双花括号包装。
- 缺口：任务 650/651 已迁入 Sora TextMate、运行时成员补全、查找/替换、全选、撤销/重做，但替换内容编辑仍缺少上游始终提供的“格式化”操作；匹配表达式是正则而非 JavaScript，不应错误开放脚本格式化。
- 修复：迁入固定上游 js-beautify 资产及 MIT 许可证；新增离线 formatter，将输入以 Base64 传入本地生成文档，CSP 禁止网络、图片、字体、媒体、frame、object、base URL 与 form 请求；仅替换内容的 Sora 编辑器显示格式化动作，匹配正则和 safe textarea/EditText fallback 不显示。完整 `{{...}}` 表达式只格式化内部并保留 wrapper；空表达式不调用 formatter。
- 生命周期与竞态：格式化作为 Activity lifecycleScope 子任务；Dialog dismiss 取消任务，BackstageWebView 收到协程取消后释放 pooled WebView；格式化结果回写前校验 Dialog 仍存活且编辑文本未被用户修改，避免迟到结果覆盖新输入。
- 实际调用链：ReplaceRuleActivity/SourceBookActivity → ReplaceRuleEditorActivity → replacementInput 全屏 Sora → 格式化按钮 → ReplaceRuleCodeFormatter → 本地 js-beautify → Sora Content → 原字段 TextWatcher → ReplaceRulePreview → catalog.upsert。
- 回归源码：新增 `ReplaceRuleCodeFormatterTest` 覆盖规则表达式包装/空表达式/普通文本边界、离线资产与 CSP，并锁定 Activity 真实入口只对替换内容开放格式化、取消和迟到结果门禁。
- 验证：仅完成源码与固定上游静态对照；Gradle/依赖解析/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类/APK 均 NOT RUN。未修改 workflow、未访问服务器、未操作原始 APK/数据；提交使用 [skip ci]。
- 下一条第二类专属编号：653。

---

# 第二类专属编号 651｜补齐替换规则 Sora 编辑器的查找替换与基础编辑操作

- 日期：2026-12-26；基线 main：`dda58e33324e20bff987c7020e996d99fa5cc84d`；承接任务650；固定 Legado 上游：LegadoTeam/legado@`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游对照：固定版本 `CodeEditActivity` 为 Sora 编辑器提供查找/正则查找、上一个/下一个、当前匹配替换、全部替换、全选、撤销/重做；安全 textarea 分支不显示这些 Sora 专属操作。
- 修复：在替换规则匹配表达式/替换脚本的 Sora 全屏编辑器中加入可折叠查找替换面板，支持普通/正则查询、匹配导航、当前替换和全部替换；加入全选、撤销、重做操作。正则语法错误会停止当前搜索并显示提示；关闭 Dialog 时停止搜索后释放 Sora editor。
- 边界：仅 Sora 路径开放编辑工具；超长/组合字符安全 WebView textarea 与普通 EditText fallback 保持最小纯文本编辑，避免在不具备 Sora searcher 的分支暴露无效操作。未迁移 CodeEditActivity 的主题/字体全局设置、自动换行偏好、语法诊断、格式化、键盘工具、curl 转换器；debug/login source action 与替换规则编辑无关，不迁入。
- 回归源码：扩展 `ReplaceRuleEditorActivityContractTest`，锁定 SearchOptions、正则错误处理、匹配导航、替换/全部替换、全选、撤销/重做及 Dialog dismiss 清理。
- 验证：仅完成 GitHub 当前源码与 pinned upstream 静态对照及生产调用链审查；未运行 Gradle、Kotlin 编译、JUnit、Instrumentation、API28/35、第一层 CI、第二层八大类或 APK 构建。未修改 workflow、未访问服务器、未操作原始 APK/数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：652。

---

# 第二类专属编号 650｜将替换脚本全屏编辑接入 Sora TextMate 编辑器

- 日期：2026-12-26；基线 main：`be1e456134a4ac3b794dc2832a9e6c61a4ed2f12`；承接任务649；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 迁移：替换规则匹配/替换内容全屏编辑接入 Sora Editor 0.24.6 + TextMate JavaScript grammar 与 RuntimeObjectCompletionLanguage；覆盖 java/source/config/cookie/cache/book/chapter 成员补全，普通标识符补全委派 TextMate。grammar/theme assets 随 APK 打包，无运行时网络依赖。
- 安全与生命周期：256 KiB 以上或高密度组合字符输入切换到禁网、CSP 限制的本地 WebView textarea；Sora 初始化异常回退 EditText；取消不回写，保存回写原字段；Dialog dismiss 释放/销毁编辑器。
- 实际调用链：规则列表/阅读选区创建 → ReplaceRuleEditorActivity → 全屏 Sora Dialog → 原字段 TextWatcher → 预览 → FileReplaceRuleCatalog.upsert。
- 任务650当时边界：尚未迁移完整 CodeEditActivity 的搜索/替换、格式化、语法诊断和全局编辑器设置；其中 Sora 查找替换/全选/撤销/重做已由任务651后续接入。主题/字体全局设置、格式化、语法诊断与键盘工具仍未迁移。匹配规则和预览样例保留原 EditText。旧 WebView 阅读 fallback 保留。
- 验证：静态审查；Gradle/编译/JUnit/Instrumentation/API28/35/CI/APK 未运行。
- 下一条第二类专属编号：651。

---

# 第二类专属编号 649｜校准 CSS text-decoration overline 与 double/wavy 的历史边界

- 日期：2026-12-26；基线 main：8638463229e00ba5d28e359d52890f707fc8e28c；承接任务 648；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 审查范围：任务535/578/581/636/637/638 的 CSS text-decoration longhand、style 与 shorthand；交叉核对当前第二类索引、项目完成清单和 quick-start。
- 发现：历史任务535仍写 overline 未实现，任务578/636仍写 double/wavy fail-closed；但任务581已迁移 overline，任务637已迁移 double/wavy，并且任务638已将这些 token 接入组合 shorthand。旧边界会误导后续重复开发或错误拒绝 native CSS。
- 修订：将历史状态明确标注为任务完成当时的边界，并追加后续任务581/637闭环；当前仍拒绝的仅为未知/非法 token、重复/冲突组件、无 decoration owner 的独立 style 等明确 fail-closed 范围。
- 生产调用链复核：ReaderCssDocument native CSS projection → HTML declaration cascade/Spanned parser → CssTextDecorationStyleSpan/line markers → LegadoPageHtmlLayoutProducer measured columns → LegadoPageReaderView Canvas painter；任务638 shorthand 与后续 parser gate 已对齐。
- 修改范围：仅第二类索引、项目完成清单和 quick-start；不改 CSS parser/Canvas 生产代码、原始 APK/数据、CI workflow 或 WebView fallback。
- 验证：完成 GitHub 当前源码与任务记录静态交叉核对；未运行 Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类或 APK 构建。提交使用 [skip ci]。
- 下一条第二类专属编号：650。

---

# 第二类专属编号 648｜校准选区词典查询与 Markdown 图片功能的历史缺口

- 日期：2026-12-26；基线 main：260c8f1e41bd5a698e43430f5b2cf11b89f70247；承接任务 647；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 审查范围：任务592–600 的词典查询、多词典标签、HTML JS 回调、图片预览、Markwon Markdown/表格/Glide 图片与长按预览；对照当前 SourceChapterActivity 生产代码、Markwon 4.6.2 依赖及 pinned DictDialog/ViewExtensions。
- 发现：项目清单和索引仍保留任务592/593/594/595/598 当时的“尚未迁移”描述：多词典 TabLayout、HTML onclick、Glide 图片、Markwon Markdown/表格、图片长按均已由后续任务接通，依赖未声明的旧说明也已失效。
- 上游差异校准：固定 DictDialog 的 Markdown <md> 分支使用 TextView.setMarkdown 与 AsyncDrawableSpan 图片长按；ViewExtensions.setMarkdown 不创建 TextViewTagHandler。TextViewTagHandler 与 DictRule.buttonClick 只用于非 Markdown HTML。故 Markdown 自定义 button callback 不是 pinned 上游能力，不新增自定义 Markdown 按钮语法。
- 修订：将历史任务描述改为“当时缺口 + 后续任务闭环”，明确任务593多词典水平标签、594/595 HTML JS 按钮/图片回调、598 Markwon Markdown/表格/Glide 图片、600 Markdown 图片长按；校正 Markwon 4.6.2 已声明的依赖状态。
- 保留的真实差异：保留 Badcat 原生水平 TabLayout/AlertDialog，不复制 Legado ViewPager 内部 UI；功能链路对齐，不宣称逐像素相同。
- 修改范围：仅第二类索引、项目完成清单和 quick-start/任务记录；不改生产代码、依赖版本、书源规则、原始 APK/数据、CI workflow 或 WebView fallback。
- 验证：完成 GitHub 当前源码、固定上游和文档静态交叉核对；未运行 Gradle dependency resolution/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类或 APK 构建。提交使用 [skip ci]。
- 下一条第二类专属编号：649。

---

# 第二类专属编号 647｜校准选区菜单、书签、高亮与替换编辑的历史缺口记录

- 日期：2026-12-26；基线 main：`101ee176f122ee338cfc97dcf7ae50776ef9fdda`；承接任务 646；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 审查范围：第二类索引、项目完成清单、quick-start，以及任务586/587/589/590/603/610/612/613 的后续闭环记录；对照当前 SourceChapterActivity 生产调用链与已存在的任务记录。
- 发现：历史进度段仍把 TextSelectMenuConfig bar/more、选区书签、手动高亮编辑/管理、ReplaceEditActivity 编辑 UI 标为“尚未迁移”，但后续任务已分别完成 596、587/599/613、601–609、610/612。该过期状态会误导后续工程重复实现，或错误判断阅读器能力缺失。
- 修订：将历史任务的缺口表述改为“当时缺口 + 后续任务闭环”，明确每项能力对应的任务号和当前生产入口；区分已迁移的数据/业务能力与有意保留的 UI 差异。
- 保留的真实差异：高亮编辑保留 Badcat AlertDialog，不复制 Legado BottomSheet/DataBinding/ColorPicker 整套 UI；书签沿用 Badcat SharedPreferences 单一 owner，不复制上游 Room entity；替换规则采用原生 Activity，不复制 Sora CodeEditor，语法高亮/代码补全仍未迁移。以上是明确的实现边界，不伪称像素级等价。
- 生产调用链复核：选区菜单实际调用 ReaderTextSelectMenuConfig.partitionItems；选区书签走 saveChapterBookmark/sourceLayoutMap/BookmarkActivity；高亮样式走 toggleSelectionHighlight/ReaderHighlightMarkup/ReaderHighlightActivity；替换规则走 ReplaceRuleEditorActivity/FileReplaceRuleCatalog/ContentProcessor 当前章节刷新。
- 修改范围：仅同步第二类索引、项目完成清单和 quick-start；不改生产代码、持久化格式、原始 APK/数据、CI workflow 或 WebView fallback。
- 验证：完成 GitHub 当前源码/文档静态交叉核对；未运行 Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类或 APK 构建。提交使用 `[skip ci]`。
- 下一条第二类专属编号：648。

---

# 第二类专属编号 646｜随 Bitmap LRU 淘汰释放 Glide 所有权 target

- 日期：2026-12-26；基线 main：`68b50d60f13e57b84bae2cf0238a1bdc54e3be42`；承接任务 645；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务645补齐 `onLoadFailed` 的显式 Glide.clear，但成功回调中若 reader-owned Bitmap 防御性复制失败，会把仍由 Glide 持有的原 Bitmap 放入 ReaderView LRU，并刻意保留 CustomTarget 以维持资源有效。原 LRU `entryRemoved` 只回收 ownedReaderBitmaps，不解除这个 target；条目被淘汰/替换后，`targets[url]` 仍存在，后续可见页请求被去重逻辑永久挡住，Glide target 与资源也一直存活到章节/视图整体清理。
- 修复：为暂存 Glide-owned Bitmap 的 key 建立独立 target 身份映射；LRU entryRemoved 在条目确实被替换/淘汰时先移除映射和 targets 身份，再 Glide.clear 对应 CustomTarget；onLoadCleared 仅允许仍拥有该 key 的 target 删除缓存，防止清理旧 target 时误删同 key 的新值。章节清理/视图 detach 的既有路径继续释放全部剩余 target。
- 生产调用链：Glide CustomTarget.onResourceReady → reader-owned copy 失败 → glideOwnedBitmapTargets[url] + Bitmap LRU → LRU eviction/replacement → targets 身份解除 → Glide.clear → 后续可见页 requestImage 可重新发起。
- 所有权边界：独立复制成功的 Bitmap 仍由 ReaderView ownedReaderBitmaps 管理并在淘汰时 recycle；暂存的 Glide Bitmap 不由 ReaderView recycle，只通过 Glide.clear 释放；ImageProvider 源缓存 owner 不变。
- 回归源码：新增 `glideOwnedBitmapTargetIsReleasedWhenItsLruEntryIsEvictedOrReplaced`，锁定 target 与缓存 key 的关联、淘汰先解除 map 再 clear、资源替换时旧 onLoadCleared 不得删除新缓存。
- 上游对照：固定上游 `ImageColumn.draw()` 每次按 book/src/测量宽高向 ImageProvider 获取资源；Badcat 的 Glide 仅为异步快速路径。本任务确保快速路径在 LRU 淘汰后仍能重新加载，不改变上游图片内容/尺寸语义。
- 验证：完成生产代码、测试源码和文档静态审查；Gradle/Kotlin 编译、JVM JUnit、Android instrumentation、API28/35、第一层 CI、第二层八大类验收及 APK 构建均 NOT RUN。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留；提交使用 `[skip ci]`。
- 下一条第二类专属编号：647。

---

# 第二类专属编号 645｜释放 Glide 图片加载失败后的 CustomTarget

- 日期：2026-12-26；基线 main：`1b22d5c4d7b643b6b70451f28027bf614faab0f7`；承接任务 644；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Canvas 图片请求使用 Glide `CustomTarget`；`onLoadFailed` 仅从本地 targets map 移除 target，随后可能直接 return（无 ImageProvider/SVG fallback），或启动 fallback，但没有调用 Glide.clear。Glide 的 CustomTarget 在失败回调后仍需显式清理，导致失败图片请求留下未受本地生命周期跟踪的 target。
- 修复：失败回调通过当前 ReaderView 的 Glide RequestManager 显式 clear(this)，并确保发生在 fallback 条件判断和启动之前；成功路径、ImageProvider/SVG fallback、generation fence、Bitmap LRU 所有权不变。
- 生产调用链：Canvas 可见页图片 → requestImage → Glide CustomTarget → onLoadFailed → 从 targets map 脱离并 Glide.clear →（可选）pinned ImageProvider/SVG fallback → generation fence → Bitmap LRU/Canvas。
- 上游对照：固定上游 `ImageColumn.draw()` 通过 pinned `ImageProvider.getImage(book, src, width, height)` 获取图片；本地 Glide 是异步快速路径，失败后仍走同一 ImageProvider 请求语义。本修复只补足 Glide target 生命周期，不改变上游图片内容/尺寸语义。
- 回归源码：新增 ReaderLayoutCoordinator contract，锁定失败 target 在无 fallback 早退或 fallback 启动前均已显式 clear。
- 状态：生产代码与回归源码已修改，完成静态调用链审查；Gradle/JUnit/Instrumentation/API28/35/CI/APK 未运行。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留；提交使用 `[skip ci]`。
- 下一条第二类专属编号：646。

---

# 第二类专属编号 644｜恢复原生 Canvas HTML 链接的上游下划线呈现

- 日期：2026-12-26；基线 main：`e55d0f5493317695ef9179eba4a6d7ab440cb1fd`；承接任务 643；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游 `TextHtmlColumn.draw()` 对 URLSpan 设置 `TextPaint.isUnderlineText`；本地 producer 已保留 linkUrl 与 span UTF-16 范围，但 Canvas ReaderView 仅设置 accent 色，遗漏了链接下划线。
- 修复 ReaderView：链接列默认启用 Paint underline；同列存在原生 CSS underline marker 时关闭 Paint underline，改由 CSS measured decoration run 绘制，避免重复；非链接列不继承 underline 状态。
- 回归源码：producer instrumentation 锁定 URL 与原始 span UTF-16 范围；ReaderView contract 锁定 Canvas Paint underline 决策。真实调用链为 URLSpan → measured HTML column → ReaderView TextPaint → Canvas。
- 仅静态源码核对；Gradle/JUnit/Instrumentation/API28/35/CI/APK 未运行；旧阅读器主体/WebView fallback 保留；不修改 workflow、不访问服务器、不操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：645。

---

# 第二类专属编号 643｜零宽装饰列只维持连续性，不生成可见零长度装饰线

- 日期：2026-12-26；基线 main：`992e89a9ae614fac18be59ec709c5e9ff67e787d`；承接任务 642；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务642允许零 advance decorated column 参与 run merge，但 flush 无条件发布 min/max 几何范围；纯零宽 run 的 startPx == endPx，dotted round cap 可能绘制孤立圆点。
- 修复：零宽 Segment 仍参与逻辑连续性和 paint metadata 边界；flush 仅发布 endPx > startPx 的可绘制 Run。零宽同样式列夹在两侧仍可维持 pattern 连续；纯零宽组不产生可见装饰。
- 回归源码：覆盖零宽列连续性、零宽元数据差异只分段不产出零长度 run、纯零宽装饰不生成 run；更新 ReaderView helper 合同。
- 生产调用链：Spanned → measured columns → ReaderView Segment/barrier → CssDecorationRuns.merge/flush → Canvas。
- 验证未运行；旧阅读器主体/WebView fallback 保留；不修改 workflow、不访问服务器、不操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：644。

---

# 第二类专属编号 642｜支持零宽 CSS 装饰列参与连续 run 合并

- 日期：2026-12-26；基线 main：`365807e9cc93ecc3bc69fb8b9212e131741b618f`；承接任务 641；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：LegadoPageHtmlColumn 的共享几何校验允许 endPx == startPx；零 advance 但带 decoration 的 HTML code point 会进入 painter，而 Segment 之前要求 endPx > startPx，可能造成绘制时异常。
- 修复：Segment 与 measured column 一致允许零宽；零宽 decorated segment 保留在同样式 run 中维持 pattern 连续性；样式/颜色/粗细/基线变化仍切断 run。任务641的零宽未装饰列 barrier 保持不变。
- 回归源码：新增零宽同样式 decorated column 连续合并与零宽元数据差异分段测试；ReaderView 契约测试锁定 helper 几何校验。
- 实际调用链：Spanned → measured columns → ReaderView → Segment → CssDecorationRuns.merge → Canvas。
- 验证未运行；旧阅读器主体/WebView fallback 保留；不修改 workflow、不访问服务器、不操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：643。

---

# 第二类专属编号 641｜阻止 CSS 装饰线跨越零宽未装饰列错误合并

- 日期：2026-12-26；基线 main：`eb9e966eb7c26168e515f40a5571745d8660a14d`；承接任务 640；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务640的 run merge 仅依赖几何相邻性；上游 HTML 列序列允许零宽列，故逻辑上被未装饰列隔开的两个装饰段仍可能坐标相接并被错误合并。
- 修复：ReaderView 遍历完整 line.columns 序列，为普通文本、图片、按钮、review、水平线、未装饰 HTML 和无效粗细列设置逻辑 barrier；下一装饰 segment 携带 breakBefore，merge 遇到 barrier 先 flush。
- 实际调用链：Spanned/UTF-16 typed columns → ReaderView 收集 decoration segments/barriers → CssDecorationRuns.merge → Canvas。
- 回归源码：新增零宽未装饰列阻断测试，并更新 ReaderView 生产接线契约。
- 上游对照：固定上游 TextChapterLayout 按 Spanned 字符序列生成 TextHtmlColumn、ImageColumn 与 ReplacementSpan 列；本修复保留该顺序及正文模型契约。
- 验证未运行；旧阅读器主体/WebView fallback 保留；不修改 workflow、不访问服务器、不操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：642。

---

# 第二类专属编号 640｜修复原生 CSS 装饰线逐字绘制导致的线型断裂

- 日期：2026-12-26；基线 main：`9d1ad53c5aed9ac281d3dbd8e896c8ca674abf7c`；承接任务 639；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：HTML parser 将正文拆为逐 code point 的 `LegadoPageHtmlColumn`；Canvas painter 原先在每个字符列内单独绘制装饰线。solid 看似连续，但 dotted/dashed 的 DashPathEffect 和 wavy 的 Path 相位/方向会在每个字符边界重置，导致点线变成逐字短划、波浪断相，不能等价于同一文本 run 的 CSS 装饰。
- 修复：新增 `LegadoPageCssDecorationRuns`，仅合并几何相邻、方向一致且颜色/线型/粗细/各装饰基线完全匹配的列；间隙、RTL/LTR 方向切换、underline/strike/overline 类型或任一 paint 属性变化均切断 run。ReaderView 仍逐列绘制正文文本，但在每行文本绘制完成后按合并 run 绘制装饰线，使 dotted/dashed/wavy phase 在连续文本段内保持连续。
- 实际调用链：Spanned decoration markers → `LegadoPageHtmlLayoutProducer` 每 code point 生成 `LegadoPageHtmlColumn` → `LegadoPageReaderView` 收集带最终 text color/metrics/baseline 的 decoration segments → `LegadoPageCssDecorationRuns.merge` → Canvas `drawCssDecorationLine`。
- 回归源码：新增 JVM `LegadoPageCssDecorationRunsTest` 覆盖 LTR/RTL 连续合并、空隙分段、颜色/线型/基线变化分段及装饰类型隔离；更新 `LegadoPageReaderViewContractTest` 锁定生产 painter 使用合并 run。
- 上游对照：固定上游 `TextChapterLayout.kt@330e606c` 的 HTML 内容先整体转为 Spanned，再由 StaticLayout 按文本行测量；本修复只纠正 Badcat 自定义 Canvas decoration 的绘制粒度，不改 Legado 的 HTML/Spanned、StaticLayout、分页或 UTF-16 source map 契约。
- 边界：仅将相邻且视觉属性一致的列合并；不跨图片、按钮、非装饰文本、几何间隙或 paint 变化；旧阅读器主体与 WebView fallback 保留。
- 验证授权边界：本轮不运行 Gradle/JUnit/Instrumentation/API28/35/CI/APK；不修改 workflow、不访问服务器、不操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：641。

---

# 第二类专属编号 639｜修正 text-decoration shorthand 的 none 组件与颜色范围校验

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

# 第二类专属编号 638｜补齐 CSS text-decoration 组合 shorthand 的原生解析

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

# 第二类专属编号 637｜将 CSS text-decoration-style 的 double 与 wavy 接入原生 Canvas

- 日期：2026-12-26；基线 main：`e270875db54baeb878eb9c0b8c6d0e3eee82fe11`；承接任务 636；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游/现状差异：固定上游 `TextChapterLayout.kt` 将 `<usehtml>` 内容交给 Android HtmlCompat/Spanned 与 StaticLayout 测量；CSS decoration style 的绘制属于 Badcat 原生 HTML/CSS 扩展。任务578先接通 solid/dotted/dashed，后续任务637已补齐 double/wavy 的 native CSS projection、Spanned marker 和 Canvas painter。
- 修复：CSS profile native gate 与 HTML CSS parser 现在接受 double/wavy；非度量 `CssTextDecorationStyleSpan` 和 measured `LegadoPageHtmlColumn` 校验同步扩展；Canvas painter 对 double 绘制双平行线，对 wavy 使用有界半波 Path，underline/line-through/overline 共用同一线型绘制入口。
- 实际调用链：CSS profile / inline style / stylesheet → ReaderCssDocument native projection → HTML declaration cascade / parseCssSpanSpec → CssTextDecorationStyleSpan → LegadoPageHtmlLayoutProducer → LegadoPageHtmlColumn.decorationStyle → LegadoPageReaderView.drawCssDecorationLine → Canvas。
- 状态与边界：保留同元素 decoration owner、shorthand reset 顺序、unknown style fail-closed；绘制只影响装饰线，不改变 StaticLayout、正文 UTF-16/sourceLayoutMap、图片/链接坐标和触摸范围。旧 WebView renderer/fallback 与旧阅读器主体保留，不宣称 CSS/HTML 全量等价。
- 回归源码：ReaderCssDocumentTest 覆盖 native profile 放行 double/wavy、拒绝 blink；LegadoPageHtmlSpannedParserTest 覆盖 double/wavy marker、source map 和未知值拒绝；LegadoPageHtmlLayoutProducerTest 覆盖 marker 到 measured column；LegadoPageReaderViewContractTest 锁定双线与波浪 Path 生产绘制分支。
- 验证：静态源码/差异复核；Gradle/Kotlin 编译/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类与 APK 均 NOT RUN（本轮未获验证授权）。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：638。

---

# 第二类专属编号 636｜统一 WebView JS 设置所有权并修复过期调用契约

- 将 WebView JS 设置恢复的唯一 owner 收敛到 ScopedWebViewJavascriptExecutor；PurificationAdapter 只保留页面 generation/URL fence，强制使用 Host evaluator，不再直接读写 WebSettings 或直接执行 WebView JS。
- 修复 BadcatPurificationModelsTest 仍断言旧两参数调用签名的问题；新增过期 URL/相同 URL generation/无脚本页面 ticket 回归，并锁定 Activity → adapter → host evaluator 调用契约。静态审查，未运行验证；详情见 `docs/task-registers/02-READER-636.md`。下一条 637。
---

# 第二类专属编号 635｜补齐 WebView JavaScript lease 的异常与重复回调回归

- 执行器已处理 setJavaScriptEnabled(true) 同步失败和 callback once；新增回归锁定开启失败后 lease 计数释放/下次调用可恢复，以及重复旧 callback 不会释放另一条并发请求。
- 仅回归源码变更，静态结构审查，未运行验证；详情见 `docs/task-registers/02-READER-635.md`。下一条 636。
---

# 第二类专属编号 634｜锁定临时 JavaScript lease 的无脚本正文输入边界

- 追踪 fallback document 的真实生产链，确认章节正文/标题由 ReaderHighlightMarkup 生成并经 escape；ReaderCssDocument 对普通正文、书名、章节名也转义，CSS 继续走 allowlist。
- 新增恶意 script/img onerror/a javascript URL 输入回归，验证只输出转义文本；Activity contract 锁定 highlight builder → fallback document 的接线。静态审查，未运行验证；详情见 `docs/task-registers/02-READER-634.md`。下一条 635。
---

# 第二类专属编号 633｜原子化 WebView JavaScript lease 获取与恢复

- 任务632之后复审任务631的受控 JS lease，发现最后释放时锁外恢复原始设置，存在新请求把旧请求临时启用状态误记为基线的并发竞态。
- 将基线快照、计数、启用/恢复、导航失效和 callback once 门禁收口到同一锁；新增 latch 并发回归，确保新 lease 只能在旧基线恢复后读取 WebView 设置。
- Activity 与 AdBlock/AdMark 仍共用原执行器；DOM/净化调用链及 WebView fallback 不变。静态源码审查，未运行验证；详情见 `docs/task-registers/02-READER-633.md`。下一条 634。
---

# 第二类专属编号 632｜将词典规则选择条迁移为上游 TabLayout

- 使用 Material TabLayout 取代自制横向按钮条；按启用规则数选择 fixed/fill 或 scrollable/center，tab selected 接入原有 DictRule.search 与 dialog generation fence。
- 修正历史任务边界，确认替换规则原生编辑器、书签摘录/备注、高亮管理和词典 Markdown/图片能力由后续任务迁入。详情见 `docs/task-registers/02-READER-632.md`。
---

# 第二类专属编号 631｜修复 WebView DOM 脚本执行门禁与净化文档身份错配

- 日期：2026-12-26；基线 main：`d6b796e96523c5c0c1adce9199237ea65f8512f2`；承接任务 630；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：`LegacyReaderWebViewHost` 将 JavaScript 关闭，但 Activity 仍直接调用 `evaluateJavascript` 进行 DOM 段落快照/恢复、朗读高亮和选区定位；未配置 AdBlock 注入时没有任何路径开启 JS，普通 fallback 页面因此无法可靠执行内部 DOM 脚本。
- 根因二：purification adapter 用 source URL 同 `webView.url` 做文档身份比较；但 HTML 由 `loadDataWithBaseURL(latestReaderBaseUrl, ...)` 加载，`webView.url` 是 reader base URL，source URL 与 base URL 不同，注入会被错误拒绝。
- 修复：新增 `ScopedWebViewJavascriptExecutor`，所有 Activity DOM 脚本和 AdBlock/AdMark 注入共用同一 lease；并发评估引用计数、最后回调恢复原始 JS 状态、导航时递增 generation 并恢复基线、旧回调不得修改新文档设置、同步异常释放 lease。Activity 不再直接调用 WebView.evaluateJavascript。
- URL fence：adapter 单独接收 source URL（用于 `BadcatPurificationUrlPolicy.injectionForPage`）和 document/base URL（用于同 `webView.url` 的生命周期 ticket），修正两种 URL 身份混用。
- 实际调用链：SourceChapterActivity DOM scripts → LegacyReaderWebViewHost → ScopedWebViewJavascriptExecutor；`onLegacyReaderPageFinished(view, sourceUrl, baseUrl)` → purification adapter（source URL 规则匹配、base URL 文档 fence）→ 同一个 host evaluator。
- 回归源码：新增 `ScopedWebViewJavascriptExecutorTest` 覆盖临时启用/恢复、并发、跨导航迟到回调、同步异常与原本启用状态保留；扩展 `SourceChapterReadAloudHostContractTest` 锁定 DOM evaluator 共用、source/document URL 分离和直接调用清除。
- 安全边界：JS 不长期启用；不增加 JavascriptInterface，file/content access 继续 false。API28/35 WebView 运行时仍需验证。
- 上游依据：Android WebView 官方文档说明 JavaScript 默认关闭，页面执行 JavaScript 需显式启用；`evaluateJavascript` 在当前页面上下文异步执行。固定 Legado Bookmark/ReadView 契约未修改。
- 状态：生产调用链与回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：632。
---

# 第二类专属编号 630｜将书签、视口、迁移和高亮锚点清理收口到状态 owner

- 日期：2026-12-26；基线 main：`d90d4144f3a4bd7554d798e23e210c2f48a9813d`；承接任务 629；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：task626 将 pending DOM anchor 字段迁入 LegacyReaderDomAnchorState，但 Activity 仍逐字段重置 bookmark/viewport/legacy-scroll migration/highlight 状态；清理职责分散，容易遗漏成组字段或误清其他 owner 的状态。
- 修复：状态 owner 新增 `clearPendingBookmarkRequest`、`clearPendingViewport(clearScrollY)`、`clearPendingLegacyScrollMigration`、`clearPendingHighlightPosition`。SourceBookActivity 的 page-finished、书签恢复、章节切换、Canvas hand-off、native page layout 和高亮定位路径改为调用组清理方法。
- 所有权语义：`clearPendingViewport()` 默认只清 viewport item/offset，不清 scrollY；只有原本同时清理 scrollY 的 Activity 路径显式传 `clearScrollY = true`。`clearPendingNativeFallbackViewport(expectedAnchor)` 继续按 expectedAnchor + itemId + offsetPx 精确清理，不得删除较新的同段落视口快照。
- 上游边界：固定上游 ReadBookActivity 在 pause/save 时持久化章节位置；这里管理的是 Badcat WebView/Canvas hand-off 的瞬态 DOM fallback anchors，不替代 Room Book progress，也不修改上游 Bookmark chapterPos 契约。
- 回归源码：LegacyReaderDomAnchorStateTest 覆盖 bookmark/viewport/migration/highlight 各组独立清理、scrollY 默认保留、显式清理 scrollY、旧 fallback 不误删新 viewport；SourceChapterReadAloudHostContractTest 锁定 Activity 真实调用清理方法。
- 状态：生产调用链与回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：631。

---

# 第二类专属编号 629｜修正 fallback 状态回归测试的方法嵌套结构

- 日期：2026-12-26；基线 main：`c0e5d4f446b23ff03cc05fc15ce06b00f074de1a`；承接任务 628；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：任务628新增的 `staleAsyncFallbackCompletionCannotClearAReplacementAnchor` 因文本插入位置落在 `stateStartsWithoutPendingLegacyOrNativeAnchors` 方法体内部，虽然源码文本包含测试函数名，但 Kotlin 不允许在该位置声明带 `@Test` 的局部函数，测试源码会编译失败。
- 修复：重写 `LegacyReaderDomAnchorStateTest` 为三个同级测试方法；保留默认状态、精确 viewport ownership、同段落新 offset、不同段落新 viewport，以及旧 expectedAnchor 不得清理新 fallback identity 的断言。生产逻辑不变。
- 回归源码结构复核：确认三个 `@Test` 均直接位于测试类作用域，不嵌套在其他函数体内；JUnit `assertFalse` 导入存在。
- 状态：测试源码静态结构审查；未运行 Kotlin/JUnit/Gradle 编译、Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：630。
---

# 第二类专属编号 628｜为异步 fallback 完成回调增加锚点所有权门禁

- 日期：2026-12-26；基线 main：`7b6802e2926d9c987820c24a0cc9fd3aa1815f0a`；承接任务 627；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务627保护了同段落新 offset，但异步 WebView `evaluateJavascript` 完成回调仍调用无条件 `clearPendingNativeFallbackViewport()`。若旧脚本回调晚于同一 Activity 的新 rerender/Canvas hand-off，旧回调可能清除新 fallback anchor 的身份/正文快照，即使新 anchor 的 offset 已不同。
- 修复：state owner 的清理操作接受可选 expectedAnchor；异步恢复回调和 page-finished 恢复分支传入其发起时捕获的快照，只有当前 fallback anchor 仍等于该快照才允许清理。无参数调用仍用于明确的同步失效/章节切换/Activity 销毁清理；当前 viewport 继续要求 itemId+offsetPx 精确匹配才删除。
- 实际调用链：旧 WebView JS restore → Activity documentVersion/scrollGeneration fence → `clearPendingNativeFallbackViewport(expectedAnchor)` → `LegacyReaderDomAnchorState` owner equality fence。新 hand-off 替换旧快照后，旧异步回调不能清理新状态。
- 回归源码：新增 `staleAsyncFallbackCompletionCannotClearAReplacementAnchor`，模拟旧 JS 回调等待期间同一段落出现新 offset/正文快照，断言旧 expectedAnchor 被拒绝且新 fallback identity 与 viewport 完整保留；保留 task627 对同段落新 offset 的独立回归。
- 上游边界：pinned Legado `ReadView.kt` 的阅读位置以章节 `chapterPosition` 为基础，`Bookmark.kt` 持久化非负 `chapterPos`；DOM viewport/fallback 是 Badcat 私有兼容层。本修复不改变上游书签模型或持久化数据。
- 状态：生产异步调用链和 state-owner 回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：629。
---

# 第二类专属编号 627｜清理旧 fallback 锚点时保留同段落的新视口位置

- 日期：2026-12-26；基线 main：`0b5c8d75c97d65c9d7928c6ca6e320627af91701`；承接任务 626；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`LegacyReaderDomAnchorState.clearPendingNativeFallbackViewport()` 只比较旧 fallback 快照的 paragraph `itemId`。如果同一段落在 fallback 清理前已产生更新的 viewport offset，旧快照清理会误删新位置；之前测试只覆盖不同段落 ID，漏掉同段落滚动的竞态。
- 修复：清理旧 fallback viewport 时同时比较 `itemId` 与 `offsetPx`，仅当当前 pending viewport 与旧 fallback 快照完全一致时才清除；始终清除旧 fallback 自身的身份/正文快照字段。新位置即使仍在同一段落，也不会被旧状态误删。
- 实际调用链：Canvas/WebView hand-off 保存 `pendingNativeFallbackViewportAnchor` → 用户滚动/`persistReaderViewport` 更新当前 `pendingViewportItemId`/`pendingViewportOffsetPx` → 旧 fallback 无效/被书签覆盖时调用 `clearPendingNativeFallbackViewport`。修复保证清理旧 owner 不会覆盖更新后的滚动快照。
- 上游边界：固定上游 `ReadView.kt` 的可见阅读位置以章节正文 `chapterPosition` 为核心，`Bookmark.kt` 持久化非负 `chapterPos`；WebView paragraph+pixel viewport 是 Badcat 私有兼容元数据。该修复只保护本地瞬态快照所有权，不修改 Legado Bookmark 契约、持久化 key 或阅读位置格式。
- 回归源码：扩展 `LegacyReaderDomAnchorStateTest`，覆盖完全相同快照应清除、同 paragraph 但新 offset 应保留、不同 paragraph 应保留。
- 状态：生产 state owner 与单元回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：628。
---

# 第二类专属编号 626｜将旧 WebView 锚点待处理状态移出 Activity

- 日期：2026-12-26；基线 main：`e3998f62ad7c9d8bbf42a7b7a0e5829981d7edd2`；承接任务 625；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：task619 已抽离 DOM 脚本生成，但 SourceBookActivity 仍直接持有 WebView/native Canvas 交接期间的 pending scrollY、bookmark fallback、bookmark identity/documentVersion、legacy-scroll migration、viewport item/offset、native fallback anchor identity 和 highlight UTF-16 定位字段，DOM 状态生命周期仍与大型 Activity 耦合。
- 修复：新增 `LegacyReaderDomAnchorState`，集中拥有这些待处理锚点字段及 native fallback viewport 的条件清理；SourceBookActivity 的保存/恢复、章节切换、WebView page-finished、Canvas hand-off、书签跳转、高亮定位和 rerender 调用链全部改为读写该 state owner。Activity 仍负责 current source/book/chapter、readerDocumentVersion、latestReaderBaseUrl、isFinishing/isDestroyed、异步 callback 与 programmatic-scroll fence。
- 回归源码：新增 LegacyReaderDomAnchorStateTest，覆盖默认空状态、清理 native fallback anchor 时只删除其拥有的 viewport、不误删不同 paragraph 的新 viewport；更新 SourceChapterReadAloudHostContractTest 锁定 Activity 实际接入 state owner 及关键 fence。
- 兼容边界：仅抽离瞬态 pending state，不改变 Room Book progress、SharedPreferences bookmark key、DOM anchor 格式、WebView fallback 触发门禁或 Canvas sourceLayoutMap；旧 WebView 仍不可删除。
- 状态：生产调用链与回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：627。

---

# 第二类专属编号 625｜损坏的历史 DOM 书签锚点安全回退

- 日期：2026-12-26；基线 main：`4e2c282b9dd6a2163a38b0d883d4d7761a15fd43`；承接任务 624；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务619将旧 WebView DOM 段落身份限制为稳定的 `p:<index>:<offset>` 并在脚本生成器中严格拒绝非法 ID，但章节书签恢复路径直接从 SharedPreferences 读取 `_viewport_item`，没有执行同样的校验。损坏/旧版本残留的字符串会在 `restoreLegacyBookmarkInWebView` 调用严格生成器时抛出异常，打断阅读页恢复；合法格式但属于其他正文版本的旧段落 ID 也不应压过仍可用的 source UTF-16 位置。此外，`_position_utf16` 只排除了缺省哨兵，负值或超出正文长度的损坏值会被 layout mapper clamp 到章节首尾，造成错误跳转。
- 修复：
  1. 在 `LegacyReaderDomAnchorScripts` 提供统一的 `isValidParagraphIdentity`，脚本构造器和恢复入口共用同一格式规则。
  2. 书签恢复只接受格式正确且能在当前章节段落表中解析的 DOM ID；否则优先使用范围内的 source UTF-16 位置，再回退旧像素位置。
  3. source UTF-16 位置仅接受 `0..normalizedChapterText.length`；损坏值不再被 mapper 静默夹到首/尾。
  4. `restoreLegacyBookmarkInWebView` 再做一次防御性校验；无效 ID 清空 viewport offset 并走已有 scrollY 恢复/重新捕获锚点路径。原生 fallback 的待恢复快照也在执行脚本前校验。
- 实际调用链：BookmarkActivity/章节书签 SharedPreferences → `jumpToChapterBookmark` → 当前章节 paragraph/source-position 解析 → `restoreLegacyBookmarkInWebView` → `LegacyReaderDomAnchorScripts` → WebView evaluateJavascript；无效历史数据走既有像素回退并可重新持久化稳定锚点。Canvas source-map、书签 key、进度、章节身份 fence 与旧数据均不重写。
- 上游依据：固定上游 `Bookmark.kt` 以非负 `chapterPos` 保存章节位置，`BookmarkDialog.kt` 编辑摘录/备注并写回同一 Bookmark；旧 WebView paragraph ID 是 Badcat 自有兼容元数据，不属于 Legado Bookmark 契约。未修改 pinned upstream。
- 回归源码：扩展 `ReaderViewportSnapshotTest` 覆盖合法/空值/负字段/注入式/错误格式 ID；扩展 `SourceBookActivityNativeBookmarkContractTest` 锁定当前章节 ID 解析、UTF-16 范围门禁、像素 fallback 与原生 fallback 保护。
- 边界：只修复历史书签/视口元数据的损坏输入处理；不更改正常书签位置、DOM 数据格式、Canvas 布局、WebView fallback 条件或原始用户数据，不删除旧阅读器主体。
- 状态：生产调用链、回归源码及文档完成静态审查；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 任务编号校正：按实际提交先后将并行写入中的重复 task619 分别恢复为唯一的 619（DOM 脚本抽离）、620（备份 I/O worker）、621（批量合并 worker）、622（列表异步加载与分页）、623（空状态换行修正）、624（空状态回归断言修正）；本记录使用 625。历史实现与提交未回滚。
- 下一条第二类专属编号：626。

---

# 第二类专属编号 624｜修正书签空状态测试的断言层级与导入

- 日期：2026-12-26；基线 main：`5b097e5a7c5d258d260653d77e76e878e8d7765b`；承接任务 623；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：任务623新增的空状态断言仍直接比较整个源文件中的转义文本，未提取 Kotlin 字符串本体；并且使用了 assertFalse 却未导入对应 JUnit 静态断言，导致测试源码本身可能编译失败。
- 修复：显式导入 `org.junit.Assert.assertFalse`；从生产源码提取空状态字符串本体，断言其以单层 `\\n` 开始且不以双层 `\\\\n` 开始，避免源文件转义层级与运行时字符串语义混淆。
- 状态：回归源码静态复核，未运行 Gradle/JUnit/Kotlin 编译/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：625。

---

# 第二类专属编号 623｜校正书签空状态换行回归与实际字符串

- 日期：2026-12-26；基线 main：`12085000d69eca23db7f29c03daaba8eaa0997ab`；承接任务 622；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核任务622提交后发现：源文件仍保留双反斜杠+n，原因是补丁文本转义层级不正确；此前新增的测试也检查了错误的 Kotlin 字符串层级，不能证明界面实际显示换行。
- 修复：直接按字符序列将源码的两个反斜杠+n 替换为一个反斜杠+n；回归改为提取空状态字符串本体，断言它以单层 Kotlin newline escape 开始并拒绝双层转义。
- 状态：已复查源文件实际字符序列和回归源码；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：624。

---

# 第二类专属编号 622｜书签管理列表异步加载并分页呈现

- 日期：2026-12-26；基线 main：`4a064286e6773ebe4256b88c01a6f33e4c7ba9bd`；承接任务 621；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务616允许最多10,000条备份导入；虽然任务620/621已将文件 I/O、解析和批量写入移至后台，书签 Activity 的 `refresh()` 仍在主线程遍历/解码全部 SharedPreferences key、排序并为每条记录创建多个 View。导入大备份后刷新会造成 UI 卡顿和瞬时大量 View 分配。
- 修复：书签列表读取、身份 key 解码与排序移至既有单线程 Executor；主线程通过 Handler 与 list-generation fence 接收结果。列表按每页100条呈现，提供上一页/下一页，避免一次创建全部书签卡片；刷新取消旧列表 Future，Activity 销毁时递增 generation 并取消列表任务。
- 实际调用链：onCreate/onResume/导入成功/编辑/删除/清空 → refresh → worker readBookmarks/sort → main Handler generation fence → renderBookmarkList 当前页100条 → 分页导航；导出仍在同一 worker 读取全量书签，不受 UI 当前页限制。
- 回归源码：扩展 `BookmarkActivitySelectionBookmarkContractTest`，锁定异步读取、回调门禁、每页100条与分页导航。
- 状态：生产列表刷新/呈现调用链与 Activity contract 回归源码已同步；静态源码审查，验证未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：623。

---

# 第二类专属编号 621｜书签批量合并写入移出主线程

- 日期：2026-12-26；基线 main：`ff3593bb730a3909e7d9a1097f579734b866f918`；承接任务 619；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务620已把 SAF 文件读取/解析和 JSON/Markdown 导出移至 worker，但复审实际确认回调仍在主线程遍历最多10,000条记录并逐条构造 SharedPreferences Editor；大备份合并仍可能卡顿，形成“文件在后台、数据批量提交在前台”的半闭环。
- 修复：用户确认合并后，将所有书签 key 与附属 metadata 的 Editor 构造、批量 put/remove 和 apply 移入同一串行 worker；写入完成后才通过主线程生命周期/generation fence 刷新列表并显示成功。失败时显示错误，不提前报告成功；原子单 Editor 合并、相同 key 覆盖、无关 key 保留的语义不变。
- 实际调用链：解析完成 → 合并确认 → `runBookmarkIoTask` worker 批量写入 → 主线程回调 → refresh/成功提示；导入数据不再在主线程遍历。
- 回归源码：扩展 `BookmarkActivityImportContractTest`，锁定 merge loop 和 Editor.apply 位于 worker task，刷新只在成功回调执行。
- 状态：生产合并调用链与 Activity contract 回归源码已同步；静态源码复核，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：622。

---

# 第二类专属编号 620｜书签备份导入导出移出主线程并闭合 Activity 生命周期

- 日期：2026-12-26；基线 main：`023d2b19d5d8659c1c3c218a81e0bb3f45b7dd13`；承接任务 618；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：task614–616 的 SAF 书签 JSON/Markdown 导入导出已经形成可用链路，但导入文件读取与 UTF-8/JSON 解析（最多 5 MiB、10,000 条）以及导出时 SharedPreferences 遍历、序列化和 DocumentProvider 写入均直接在 Activity 主线程执行；大备份或慢速云盘/文档提供器会冻结书签管理 UI。
- 修复：统一使用 Activity 私有单线程 Executor 执行导入解析与 JSON/Markdown 导出；通过主线程 Handler 回传结果，只有 Activity 仍有效且 generation 未变化时才显示确认框/Toast。重复文件任务被串行门禁拒绝；Activity 销毁时递增 generation、取消在途 Future 并 shutdownNow，避免后台任务回调访问已销毁 Activity。
- 实际调用链：SAF result → `runBookmarkIoTask` → worker stream/codec 或 prefs/serializer/output stream → main Handler → lifecycle/generation fence → 导入合并确认或成功/失败反馈。导入确认与 SharedPreferences 原子合并仍在主线程执行；书签 key、锚点、数据格式和合并语义不变。
- 回归源码：扩展 `BookmarkActivityImportContractTest` 与 `BookmarkActivityExportContractTest`，锁定 import/export worker、主线程回调、generation/Activity 销毁门禁、Future 取消与 Executor 关闭。
- 固定上游：pinned `AllBookmarkActivity.kt` / `AllBookmarkViewModel.kt` 将文件导出放入 ViewModel 后台 execute；本地保留原生 Activity/SharedPreferences 与版本化 JSON，不复制上游 Room/DAO UI。
- 状态：生产导入/导出调用链及 Activity lifecycle 清理、两份 Activity contract 回归源码、索引/quick-start/任务登记同步；仅静态源码复核，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：621。

---

# 第二类专属编号 619｜抽离旧 WebView 视口与正文锚点脚本并接入真实回退链

- 日期：2026-12-26；基线 main：`121c2cc474e52c1442b3c140e12ee6e22ec918e4`；承接任务 618；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：旧 WebView 兼容路径的 DOM 选择器、视口快照、段落恢复与 UTF-16 文本节点定位脚本仍内嵌在 SourceBookActivity。Activity 同时承担 WebView 生命周期、文档身份 fence、异步回调与 DOM 脚本细节，旧 renderer 兼容职责尚未形成独立边界。
- 修复：新增 `LegacyReaderDomAnchorScripts`，集中生成首个可见段落快照、段落 viewport 恢复和段内 UTF-16 文本位置恢复脚本。通过 `JSONObject.quote` 安全编码段落 ID，并拒绝不符合稳定 `p:<index>:<offset>` 格式的身份及负文本偏移。
- 实际调用链：SourceBookActivity.persistReaderViewport → captureFirstVisibleParagraph；onLegacyReaderPageFinished / restoreLegacyBookmarkInWebView / restorePendingNativeFallbackViewportIfReady → restoreParagraphViewport；applyPendingHighlightPositionIfReady → restoreTextPosition。所有 WebView evaluateJavascript、章节/documentVersion/URL fence、programmatic scroll generation、持久化与失败 fallback 仍由 Activity 原样拥有。
- 回归源码：扩展 ReaderViewportSnapshotTest 覆盖脚本选择器、可见段落条件、JSON 引号、恶意 ID 拒绝、UTF-16 TreeWalker 与负偏移；更新 SourceChapterReadAloudHostContractTest 锁定 Activity 对 adapter 的真实调用。
- 兼容边界：本任务只抽离 DOM 脚本生成，不改变 HTML builder、WebView fallback 触发条件、DOM 进度/书签数据格式、净化回调、Canvas sourceLayoutMap 或上游 Legado 行为。旧 WebView 仍是按需兼容 renderer，不能删除。
- 状态：生产调用链与回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：620。

---
# 第二类专属编号 618｜校准全书高亮管理与词典 Markdown 的上游差异记录

- 日期：2026-12-26；基线 main：`df121be9a74c5a039aff6140733fd5e3c28159a7`；承接任务 617；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 审查一：task589/task603 与 02-READER-INDEX 中仍写“全书高亮管理列表未迁移”，但 task609 已新增生产 `ReaderHighlightActivity`，并在 AndroidManifest 注册；SourceBookActivity 阅读工具 action 15 可实际打开。Activity 读取共享 `ReaderSelectionHighlightStore`，支持跨书/章节搜索、摘录/备注展示、复制、备注编辑、单条删除、清空和按 source/book/chapter/index/UTF-16 位置打开；`ReaderHighlightManagementTest` 覆盖 store/manifest/菜单/Canvas 定位调用链。原边界已过期。
- 审查二：task595/quick-start 仍称 Markwon Markdown、表格与图片长按未迁移，但 task598 已引入 pinned Markwon 4.6.2 core/Glide/HTML/table 渲染，task600 已接入 AsyncDrawableSpan 图片长按 PhotoDialog；该描述已过期。
- 固定上游复核：pinned `DictDialog.kt` 的 `<md>` 分支调用 `TextView.setMarkdown(markwon, markdown, imgOnLongClickListener)`；pinned `ViewExtensions.kt` 的 `setMarkdown` 只登记 AsyncDrawableSpan 图片范围并处理图片长按，未创建 `TextViewTagHandler`。只有非 Markdown HTML 分支创建 `TextViewTagHandler`，并把 button/image onclick 分别交给 `DictRule.buttonClick`。因此“Markdown 自定义按钮回调”不是 pinned 上游支持的能力，不应作为待迁移差异，也不应自行发明 Markdown button 语法。
- 修订：同步修正 task589/603/595/600 的历史边界、第二类索引、quick-start、主登记簿和项目进度摘要；不改生产行为、不删除 WebView fallback，不改变书源规则执行。
- 状态：完成生产 Activity/manifest/菜单/回归源码与 pinned 上游方法调用静态对照；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：619。

---

# 第二类专属编号 617｜删除书签时完整清理作者、摘录与备注元数据

- 日期：2026-12-26；基线 main：`42563e530c9084efbf52aa345498243f73cf6a38`；承接任务 616；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：两条真实删除调用链均只清理部分书签字段。全书书签管理删除遗漏 `chapter_bookmark_author_$raw`；目录章节书签删除除遗漏作者外，还遗漏该书签的 `_selected_text` 摘录和 `_content` 备注。残留 key 会在删除后继续占用 SharedPreferences，并可能在相同稳定 key 再次建立时显示旧作者/摘录/备注。
- 修复：BookmarkActivity 单条删除补齐作者 metadata；SourceBookActivity 章节书签删除补齐作者、选区摘录和备注字段。保留原子 Editor 删除、既有章节索引/原文位置/native page/viewport 清理，不触碰其他书签、阅读进度或正文缓存。全量清空仍按 `chapter_bookmark_` 前缀删除，已覆盖这些 metadata。
- 实际调用链：BookmarkActivity 书签行 → 删除确认 → SharedPreferences Editor；SourceBookActivity 目录章节书签 → 删除确认 → SharedPreferences Editor。两条路径均清理同一 bookmark owner 的全部附属字段。
- 回归源码：扩展 `BookmarkActivitySelectionBookmarkContractTest` 与 `SourceBookActivityNativeBookmarkContractTest`，分别锁定管理页删除与目录删除的作者/摘录/备注及位置锚点清理。
- 状态：生产删除调用链、回归源码、第二类索引、第二类登记簿和 quick-start 已同步；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：618。

---

# 第二类专属编号 616｜书签 JSON 备份导入与导出闭环

- 日期：2026-12-26；基线 main：`68832b93838a5a63dbcdee765d35ca3e822cf52f`；承接任务613–615；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定上游 `AllBookmarkActivity.kt` / `AllBookmarkViewModel.kt` 提供全书书签管理与 JSON/Markdown 导出；本地任务614–615 已形成版本化 JSON 导出，但缺少同格式恢复入口，备份链只有单向导出。
- 缺口：用户可创建 `badcat-bookmarks-v1` JSON 备份，却不能从该备份恢复本地 SharedPreferences 书签；也无法跨设备迁移选区 key、UTF-16/page/viewport 锚点。
- 实现：书签管理新增 SAF JSON 导入。只接受本应用版本化 schema；5 MiB 字节上限、严格 UTF-8 解码、最多10,000条、重复 key 拒绝；校验 bookmarkKey 的 URL-safe Base64 canonical encoding、3/4/7段身份结构、source/book/chapter identity、章节索引与非负位置字段。先完整解析校验整个文件，再展示合并确认；确认后通过单个 SharedPreferences Editor 批量写入，不清空现有书签。相同 bookmarkKey 覆盖为备份版本，其他 key 保留；缺失的可选元数据清除目标 key 上旧值，防止残留状态。
- 实际调用链：BookmarkActivity header → ACTION_OPEN_DOCUMENT → onActivityResult → bounded stream/strict UTF-8/schema+identity validation → merge confirmation → SharedPreferences Editor → refresh → 原书签列表/打开恢复路径。
- 数据闭环：导出 bookmarkKey、source/book/chapter、章节 index、excerpt/note、scrollY、UTF-16 position、native page、viewport item/offset；导入按原 key 恢复相同 owner 的字段，不重算包含历史 excerpt hash 的 identity，不覆盖无关阅读进度或正文缓存。Markdown 仍为只读交换格式，不作为可恢复备份。
- 回归源码：新增 `BookmarkBackupCodecTest` 通过 Robolectric 实际执行备份解析，覆盖稳定选区 key、锚点字段、旧 key、重复键、身份错配、非法 UTF-8/schema 与大小上限；Activity 契约锁定 SAF 与批量写入。
- 状态：生产 Activity、回归源码、第二类索引、第二类登记簿、quick-start 同步；仅静态源码复核，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：617。

---

# 第二类专属编号 615｜确保书签 JSON 导出保留原始精确身份键

- 日期：2026-12-26；基线 main：`07b1a4adcd123e6dec2e6b5c63b57c564e36e950`；承接任务614；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复审发现：Task614 的 JSON 已导出 source/book/chapter identity 与选区摘录，但选区书签 key 本身包含保存时原始摘录 hash。Task613 允许用户编辑展示摘录；若只依赖当前摘录重建 key，导出后无法保证恢复原始 bookmark identity。
- 修复：JSON 每条书签新增 `bookmarkKey`，原样保留 SharedPreferences 主 key；不根据可编辑摘录重新计算，不改现有存储键或位置数据。
- 回归源码：扩展 `BookmarkActivityExportContractTest`，要求 JSON serializer 输出 bookmarkKey。
- 状态：仅静态源码复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。使用 `[skip ci]`；不修改 workflow、不访问服务器、不操作原始 APK/原始数据。下一条第二类专属编号：616。

---

# 第二类专属编号 614｜迁移全书书签 JSON 与 Markdown 导出

- 日期：2026-12-26；基线 main：`97d98a4c83141fa8c2e698a30050d7b8d0a45210`；承接任务613/599；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定上游 `AllBookmarkActivity.kt` 提供 JSON/Markdown 两种导出入口；`AllBookmarkViewModel.exportBookmark` 从唯一 bookmark DAO 导出全部 Bookmark JSON，`exportBookmarkMd` 按书名/章节输出摘录与备注。
- 缺口：本地书签管理已经支持跨小说列表、摘录/备注编辑、精确打开和删除，但没有导出入口，用户无法备份或在外部阅读/整理书签。
- 实现：书签管理页新增“导出”，通过 Storage Access Framework 的 `ACTION_CREATE_DOCUMENT` 让用户选择 JSON 或 Markdown 文件；导出全部当前可见的合法书签记录。JSON 使用明确的 `badcat-bookmarks-v1` schema，保留 source/book/chapter identity、摘录、备注、原文 UTF-16 位置、native page、scrollY 与 viewport anchor；Markdown 按小说/章节分组输出选中文字和备注。导出成功/失败均给出反馈。
- 实际调用链：BookmarkActivity header → format chooser → ACTION_CREATE_DOCUMENT → onActivityResult → readBookmarks → ContentResolver.openOutputStream → JSON/Markdown serializer；不触碰源正文或阅读位置。
- 兼容与边界：只增加导出，不覆盖/删除现有书签；不引入额外文件库依赖、不访问服务器；JSON 为 Badcat 明确版本化格式，包含上游字段名映射但不宣称可直接作为 Legado Room 数据库导入。WebView fallback 保留。
- 回归源码：新增 `BookmarkActivityExportContractTest`，锁定 SAF 入口、两种格式分支、JSON anchor metadata、Markdown 摘录/备注和成功/失败反馈。
- 状态：生产 Activity、回归源码、第二类索引、quick-start 与项目进度摘要同步；仅静态源码复核，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：615。

---

# 第二类专属编号 613｜迁移书签摘录与备注双字段编辑

- 日期：2026-12-26；基线 main：`16f12981b84878613de1fb05aebd76675b94685a`；承接任务612/599；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定上游 `app/src/main/java/io/legado/app/ui/book/bookmark/BookmarkDialog.kt` 在同一编辑对话框中编辑 `Bookmark.bookText` 与 `Bookmark.content`，并通过 `bookmarkDao.insert(bookmark)` 一起保存；`Bookmark.kt` 将摘录与备注作为两个独立字段。
- 缺口：本地 `BookmarkActivity` 已展示 `_selected_text` 摘录和 `_content` 备注，但管理页操作只有“备注”，只能编辑 `_content`，无法修订或清空保存的摘录；与上游双字段书签编辑能力不等价。
- 修复：将单字段备注编辑升级为多行“编辑书签内容”对话框，分别编辑选中文字摘录与备注；保存时在同一个 SharedPreferences Editor 中原子写入两个字段，空白字段分别删除对应 metadata key；取消不写入。
- 实际调用链：`BookmarkActivity.readBookmarks → bookmark row → showEditBookmarkContent → SharedPreferences(_selected_text/_content) → refresh`；书签打开仍使用原 `EXTRA_BOOKMARK_KEY` 和既有章节身份/UTF-16/page/viewport 恢复链。
- 数据与兼容：不修改 bookmark identity、source UTF-16 起点、native page、viewport anchor、旧 3–7 段 key 解析或普通位置书签；只更新摘录/备注展示 metadata，不写入书源正文或 Legado Room 第二数据源。
- 回归源码：扩展 `BookmarkActivitySelectionBookmarkContractTest`，锁定双字段编辑入口、分别读取/写入/清空、取消不写入的对话框结构及原 bookmark key 跳转参数。
- 固定上游差异：继续使用 Badcat SharedPreferences 单一书签 owner 和当前管理页，不复制依赖 Room/DataBinding/RecyclerView 的上游整套 UI；仅迁移用户可见的摘录/备注编辑语义。
- 状态：生产 Activity、回归源码、第二类索引、quick-start 与项目进度摘要同步；仅静态源码复核，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。WebView fallback 保留。
- 下一条第二类专属编号：614。

---

# 第二类专属编号 612｜补齐替换规则长文本编辑与预览样例上限

- 日期：2026-12-26；基线 main：`fd0ad8336786668f21590166efa8d78048980b3e`；承接任务611；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定 `ReplaceEditActivity.kt` 通过 `CodeEditActivity` 支持匹配表达式/替换脚本全屏编辑，并在预览输入时调用 `ReplacePreview.normalizeSample`，立即截断超长样例并提示用户；本仓库未迁入上游 Sora CodeEditor，不能假称其已存在。
- 缺口：任务610的原生表单仅给匹配、替换和预览样例保留两至六行输入框；长正则/JS 替换脚本难以编辑。预览计算虽限制为300字符，但输入框本身不截断，用户看到的样例与实际预览样例可能不同。
- 修复：为匹配内容、替换内容和预览样例增加全屏多行文本编辑 Dialog，取消不修改原字段，保存回填原字段并触发既有 watcher/预览；预览样例在输入、粘贴、全屏保存及载入历史样例时统一规范化到300字符，并避免截断 UTF-16 代理对。
- 实际调用链：ReplaceRuleEditorActivity field → expandedEditorButton/showExpandedEditor → 原字段 TextWatcher → schedulePreview → ReplaceRulePreview.normalizeSample/apply；预览样例持久化仍使用原 previewPrefs sample key。
- 回归源码：扩展 ReplaceRuleEditorActivityContractTest 锁定三个全屏编辑入口、全屏 Dialog、样例输入截断与载入规范化；扩展 ReplaceRulePreviewTest 覆盖300字符边界上的代理对安全。
- 固定上游差异：保留 Badcat 原生 EditText/Activity UI，不复制 Sora CodeEditor、WebView safe editor 或上游键盘工具；全屏 Dialog 是当前实现的轻量替代，不宣称具备语法高亮、代码补全、搜索/替换或超大文件安全编辑能力。
- 状态：生产编辑 UI/预览样例生命周期及 JVM/Activity 契约回归源码、第二类索引、quick-start、项目清单和第二类登记簿同步；仅静态源码审查，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：613。

---

# 第二类专属编号 611｜修正替换规则 @js 预览对上下文标识符的误判

- 日期：2026-12-26；基线 main：`059d9f8429dd3c45972bf08359d9bafc7b2294ef`；承接任务610；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定上游 `ReplacePreview.kt` 在预览上下文缺失时拒绝 book/chapter 访问；其简单词法扫描会把任意同名标识符都当成上下文引用，并跳过模板插值。
- 根因：本地预览沿用相同扫描方式，导致 `result.book`、`result.chapter`、对象字面量键 `book:`/`chapter:`、正则字面量中的单词被误判为上下文引用；反引号模板字符串又整体跳过，模板插值中的真正 `book.title`/`chapter.xxx` 未被识别。
- 修复：以词法扫描区分自由标识符与成员属性/对象键；字符串、注释、正则字面量不参与检测；递归扫描模板字面量插值；真正自由引用 book/chapter 仍 fail closed，预览不会把空上下文伪装成真实书籍/章节对象。
- 实际调用链：ReplaceRuleEditorActivity.schedulePreview → ReplaceRulePreview.apply → evaluateJsReplacement → containsUnavailableContextReference → 受限 Rhino ScriptBindings；仅修正预览安全门禁，不改变生产正文替换执行器、书源上下文或持久化规则。
- 回归源码：扩展 ReplaceRulePreviewTest，覆盖合法成员属性/对象键、字符串/注释/正则字面量、模板插值和真正自由上下文访问。
- 边界：不把真实 Book/BookChapter 注入编辑预览；不更改生产 RhinoLegadoJsReplacementEvaluator 的真实上下文、JS API、规则执行顺序、超时和书源作用范围。
- 状态：生产预览安全扫描与 JVM 回归源码、第二类索引、quick-start、项目清单和第二类登记簿同步；仅静态源码审查，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：612。

---

# 第二类专属编号 610｜迁移 Legado 替换规则完整编辑器与预览

- 日期：2026-12-26；基线 main：bafe86512c09196254ccc5d697ac3ee8eed6c5c0；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游依据：ReplaceEditActivity.kt / ReplaceEditViewModel.kt / ReplacePreview.kt；规则字段包含 name/group/pattern/replacement、scopeTitle/scopeSource/scopeContent、scope/excludeScope、enabled/isRegex/timeout/order；预览对正则与 @js 替换使用超时和受限 Rhino 上下文。
- 缺口：本地 ReplaceRuleActivity 只有导入/导出、启停和删除；阅读器选中文字仅通过简化 AlertDialog 创建规则，无法完整编辑作用范围、分组、超时、预览或后续修改已有规则。
- 实现：新增 ReplaceRuleEditorActivity 原生完整表单、正则/字面开关、标题/书源/正文作用域、排除范围、启用状态、超时、实时安全预览、JSON 复制/粘贴；从选区菜单创建和从规则列表编辑统一进入该屏。编辑时保留 rawJson 未知字段；新增 FileReplaceRuleCatalog.upsert 原子分配 ID/更新；保存后阅读器刷新 ContentProcessor 规则并重载当前章节（即使用户编辑期间切换章节，也刷新返回时的当前章节）。
- 实际调用链：selection action → ReplaceRuleEditorActivity → LegadoReplaceRuleCodec editor fields → FileReplaceRuleCatalog.upsert → CatalogLegadoBookTextReplacement → SourceChapterActivity.onActivityResult → ContentProcessor.upReplaceRules → loadChapterAt(forceReload)。
- 回归源码：扩展 LegadoReplaceRuleCodecTest 覆盖新建 canonical record、稳定 ID、未知 JSON 字段保留和旧字段别名清理；新增 ReplaceRuleEditorActivityContractTest、SourceChapterActivityReplaceRuleEditorContractTest、FileReplaceRuleCatalogUpsertContractTest、ReplaceRulePreviewTest；新增 FileReplaceRuleCatalogUpsertTest Android instrumentation 实测隔离目录下插入/更新/ID 稳定/未知字段保留。
- 固定上游差异：采用 Badcat 原生 Activity/控件，不复制上游 DataBinding/XML；ReplacePreview 的超时/受限 JS 执行逻辑从固定上游移植，样例上限 300 字符。
- 状态：生产编辑/持久化/选区入口/规则列表入口/当前章节刷新调用链及回归源码同步；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 下一条第二类专属编号：611。

---

# 第二类专属编号 609｜迁移全书手动高亮管理与精确章节定位

- 日期：2026-12-26；基线 main：`4a3ae04c19b091f412575da537678a7d70fba28c`；承接任务608；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定上游 `HighlightFragment.kt` 按 `BookHighlightDao.flowByBook/flowSearch` 展示章节高亮，点击条目按 chapter index/position 返回阅读页定位，长按通过 `HighlightNoteDialog` 编辑摘录/备注或删除；`BookHighlight` 保存 book/chapter identity、chapterPos/start/end、bookText、style、note。
- 现状：任务589–607已在新 Canvas 阅读器完成手动高亮的精确 UTF-16 持久化、组合 HighlightStyle、备注、点击编辑及复制/分享/删除；但只在章节内操作，没有全书管理列表。
- 实现：新增 `ReaderHighlightActivity`，扫描同一 `badcat_reading_progress` 中的 per-chapter selection-highlight records，按小说/章节/原文 UTF-16 顺序列出；支持搜索书名/章节/摘录/备注、复制摘录、编辑备注、删除单条/清空全部、打开所在章节。打开条目将 source/book/chapter/index/UTF-16 start 作为一次性 Intent 目标，Canvas 经 `sourceLayoutMap → layoutPosition → showLayoutPosition` 精确定位；WebView 仅在既有 fallback 页面 ready 后按 paragraph/text-node 定位。
- 数据兼容：保留原 SharedPreferences key 和原三/四字段记录；记录扩为第五个 Base64 excerpt 字段，读取同时接受 3–5 字段。新记录持久化书名/章节名；旧记录在对应章节首次加载真实正文时，只有全部记录均有效且摘录可恢复才惰性补写第五字段与 metadata，UTF-16 start/end 不变；无效/不完整记录不重写，管理页显示位置而不伪造摘录。清空管理列表只删除手动 selection highlights，不影响自动 HighlightRule、书签、阅读进度或源正文。
- 实际调用链：Canvas selection → `toggleSelectionHighlight` → `ReaderSelectionHighlightStore` → SharedPreferences → `ReaderHighlightActivity` → edit/copy/delete/open → `EXTRA_HIGHLIGHT_POSITION_UTF16` → Canvas sourceLayoutMap/legacy paragraph restore。
- 回归源码：新增 `ReaderHighlightManagementTest` 覆盖旧三/四字段、第五字段 round-trip、note/excerpt、identity key、manager CRUD/manifest/菜单入口和 Canvas/fallback 定位。
- 边界：只管理用户手动 selection highlights，不把自动关键词 HighlightRule 混入列表；不创建第二套数据库、不做全库批量迁移、不改书源正文/缓存、不删除 WebView fallback。旧记录仅在其章节正文已正常加载且所有范围均可校验时按章惰性补齐摘录字段。上游 Room `BookHighlight` 未复制为第二数据源，继续以 Badcat 现有 per-chapter SharedPreferences 为唯一 owner。
- 状态：生产代码、回归源码与必需索引/quick-start 已同步；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。下一条第二类专属编号：610。

---

# 第二类专属编号 608｜修复高亮迁移任务重复编号与过期缺口文档

- 日期：2026-12-26；基线 main：`f39b6a2514133714c5f3e72b79d466e65d5588aa`；承接任务607。
- 问题：并行提交曾将“补齐高亮高级样式字段”与“点击高亮重新打开编辑器”同时登记为605，导致 02-READER-INDEX 与项目清单出现重复605；task602/601/603 的旧边界又继续声称高级样式、点击备注尚未迁移，与当前生产代码和任务605/607相冲突。
- 修复：把高级样式字段扩展归并回 task602 专属记录，保留 task605 作为 Canvas 点击高亮编辑入口、task606 作为 isSelection mapper 契约、task607 作为快捷操作菜单；移除索引/项目清单中重复的 task605 高级样式记录。更新 task602/601/603/589/585 的过期边界说明，更新 quick-start 的任务顺序和高级样式范围。
- 任务号唯一性：当前序列为 605 点击编辑、606 mapper 契约、607 快捷操作；下一条609。
- 状态：仅文档与任务登记修复，不修改生产代码、数据或 CI workflow；未运行验证/构建/CI。下一条第二类专属编号：609。

---

# 第二类专属编号 607｜补齐 Canvas 高亮快捷操作菜单

- 日期：2026-12-26；基线 main：`762b139be50d4852c895566496c890785df2273f`；承接任务 606；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定 `HighlightNoteDialog.kt` 支持查看摘录、编辑备注和删除；阅读页点击高亮后进入高亮操作流程。
- 现状：任务605已把手动 selection identity 从 ReaderHighlightMarkup 传到 Canvas hitTest，点击高亮可重新打开样式/备注编辑器；任务606补齐 isSelection mapper 契约，但点击仍直接进入编辑器，没有复制、分享和快速删除入口。
- 实现：点击高亮先显示快捷菜单：编辑样式/备注、复制摘录、分享摘录、删除高亮；编辑仍复用现有 toggleSelectionHighlight，复制/分享使用当前 selection.text；删除按 source UTF-16 精确匹配 selection range，并在写入前校验 chapterUrl/chapterIndex/chapterText，防止切章误删。
- 实际调用链：Canvas hitTest → onHighlightClick → LegadoPageTextSelection.fromRange → showNativeHighlightActionMenu → edit/copy/share/delete → SharedPreferences exact range → refreshHighlightMarkup。
- 回归源码：扩展 SourceBookActivityNativeBookmarkContractTest，锁定点击回调、四项菜单、编辑复用、精确删除和章节 identity guard；保留 LegadoPageReaderViewContractTest 对自动规则高亮过滤与 HTML 链接优先的检查。
- 状态：生产调用链、快捷操作与文档同步；仅静态源码审查。Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类未运行，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：608。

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
- 边界：点按手动高亮重新打开编辑器由任务605完成，快捷菜单的复制/分享/精确删除由任务607完成；全书手动高亮管理列表已由任务609的 ReaderHighlightActivity 接入，见任务609。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 下一条第二类专属编号：604。

---

# 第二类专属编号 602｜扩展选区高亮样式编辑为完整可组合 HighlightStyle

- 日期：2026-12-26；基线 main：0c971ff54ce29d7215b29f898b4f569aa77eb7be；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：任务589/601已持久化精确 selection UTF-16 高亮并支持颜色，但原版 HighlightStyle 还支持文字颜色、粗体、斜体、下划线、删除线、边框和强调点；本地 HighlightStyle/Canvas/HTML renderer 已有对应模型与绘制通路，但没有从选区 UI 设置这些字段。
- 实现：将选区高亮弹窗升级为样式编辑器：背景色（无/黄/绿/蓝/粉/橙）、文字色（默认/黑/红/蓝）、粗体、斜体、下划线、删除线、边框、强调点。现有精确 range 若已存在，编辑器预填其 style；保存替换同一 range 的样式，不创建重复 range；删除按钮只移除当前精确 range。
- 兼容：样式仍序列化为现有 HighlightStyle JSON，ReaderHighlightMarkup.build 输出同一 HTML/CSS 与 Canvas source range；不改分页/测量、自动 HighlightRule、旧 WebView fallback。
- 生命周期：保留 chapterUrl/chapterIndex/chapterText identity fence，切章后不允许把旧选区样式写入新章节。
- 回归源码：扩展 SourceBookActivityNativeBookmarkContractTest 与 ReaderHighlightMarkupTest，锁定颜色/文字装饰字段、保存/删除调用和双 renderer 输出。
- 后续扩展：在同一编辑器中补齐 AARRGGBB/RRGGBB 自定义颜色、FillShape、Underline Kind/宽度/距离、Shadow、fontPath/fontSize/letterSpacing/horizontalPadding/pillPaddingScale/reserveTextSpace；不复制上游 DataBinding/ColorPicker UI 资源。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 下一条第二类专属编号：603。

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
- 边界：不更改 Markwon 4.6.2 依赖、不改词典规则执行；固定上游 Markdown setMarkdown 不提供 TextViewTagHandler/DictRule.buttonClick；Markdown 自定义按钮回调不是上游待迁移能力。HTML button/a/img onclick 已由 task594 迁移。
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
- 边界：不改变 DictRule.search/AnalyzeUrl/AnalyzeRule、词典多标签、JS button、普通 HTML 图片及 ProcessText；Markwon 图片长按 PhotoDialog 仍需额外的 Markwon span hit-test，当前 Glide 图片渲染已接通。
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
- 后续闭环：Markwon Markdown/表格/Glide 图片及图片长按预览已由任务598/600迁入；Markwon 依赖已固定为 4.6.2 并声明在 app/build.gradle.kts。普通 HTML 图片/链接/按钮由任务594/595接通。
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
- 边界：本任务未移植原版 Glide 图片下载/图片长按 PhotoDialog、Markdown Markwon 表格与图片插件；普通 HTML/链接、自定义 JS 按钮已接通。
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
- 后续闭环：任务593已接入多词典水平 TabLayout，任务594/595接入 HTML JS 按钮与图片回调，任务598接入 Markwon Markdown/表格/Glide 图片，任务600接入 Markdown 图片长按。保留原生 UI，不复制上游 ViewPager 内部实现；Markdown button callback 不属于 pinned 上游能力。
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
- 边界：任务632已迁入原版 DictDialog 的 TabLayout 多词典并列与固定/可滚动模式；任务598/600已迁入 Markwon Markdown/表格/Glide 图片与图片长按；任务594已迁入非 Markdown HTML button/a/img onclick。固定上游 Markdown setMarkdown 不提供自定义 button callback。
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
- 上游依据：固定 `ReadBookActivity.onMenuItemSelected(R.id.menu_replace)` 将选中文字作为 ReplaceEditActivity 的 pattern，并把当前书名/书源作为 scope；任务610/612已迁入 Badcat 原生替换规则表单与全屏长文本编辑，仍未复制 Sora CodeEditor 的语法高亮/补全等高级编辑体验；持久 owner 仍为 `FileReplaceRuleCatalog`。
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
- 边界：精确选区范围通过 sourceLayoutMap 保存原文坐标；任务601–607补齐样式、备注、点击编辑、复制/分享/删除，任务609新增 ReaderHighlightActivity 全书手动高亮管理列表。该初始记录不再代表全书管理功能缺失。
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
- 固定上游差异：任务613已迁入 BookmarkDialog 的 bookText/content 双字段编辑语义（选中文字摘录与备注可分别编辑/清空）；本地仍使用 Badcat SharedPreferences 书签 owner 和自有管理页，不复制上游 Room/DataBinding/RecyclerView 整套 UI，也不宣称跨版本 Room entity。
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
- 固定上游差异：TextSelectMenuConfig bar/more 排序由任务596迁移；选区书签由任务587/599迁移；高亮编辑/备注/点击快捷操作由任务589/601–607迁移；ReplaceEditActivity 的完整规则编辑 UI 仍未迁移。本任务不改变 UTF-16 selection、Canvas 绘制、进度、旧 WebView fallback 或第三类书源/引擎。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：587。

---

# 第二类专属编号 585｜迁移 Canvas 正文选中文字操作菜单

- 日期：2026-12-26；基线 main：`dd6c673b86dcac52e33a87b0578a4c11e5d58fbf`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 584。
- 功能缺口：Canvas 的长按/拖动选区已能产出原文 selection，但 Activity 仅弹出“已选中文字 + 复制”，未接入阅读时常用的本书内搜索和系统分享；用户不能把选区直接作为全文搜索词，也不能从系统分享面板发送选中文字。
- 固定上游依据：pinned `ReadView.kt` 在选区结束后调用 `showTextActionMenu()`；`ReadBookActivity.onMenuItemSelected` 将 `menu_search_content` 绑定到当前选中文字并打开搜索，将 `menu_share_str` 交给系统分享动作。原版还提供替换、书签、高亮、朗读、词典、浏览器及外部 ProcessText 等选项，本任务只迁移当前新宿主已有稳定能力可安全闭环的复制/本书内搜索/分享，不伪报其余选项已迁移。
- 迁移实现：Canvas `onTextSelection` 接入独立 `showNativeTextSelectionActions`；选区保留原始首尾字符，仅拒绝全空白内容，菜单提供复制、本书内搜索、分享。搜索操作将选中文字作为初始 query 传入现有 `showChapterContentSearchDialog`，保留既有全书/向上/向下范围、替换净化和正则选项；用户仍可编辑 query。分享通过 ACTION_SEND + text/plain + chooser，不直接向外部应用发送或泄露未选择内容。
- 真实调用链：`LegadoPageReaderView` selection callback → `SourceChapterActivity.showNativeTextSelectionActions` → (copy clipboard / `showChapterContentSearchDialog(text)` / Android ACTION_SEND chooser)；搜索继续进入现有 `startReaderContentSearch` 与 Canvas/WebView 双 renderer 定位链。
- 回归源码：扩展 `SourceChapterReadAloudHostContractTest`，锁定 Canvas selection callback、三项菜单、复制 payload、搜索初始 query 可编辑、分享 Intent 与 chooser。
- 边界：不修改 selection UTF-16 范围/拖动手势/Canvas 绘制，不改变旧 WebView fallback；替换、选区书签、高亮创建/样式/笔记、朗读/从此处朗读、词典、浏览器和 ProcessText 仍需逐项迁移。旧阅读器主体与 WebView fallback 保留。
- 状态：生产调用链、固定上游菜单语义和回归源码完成静态文本复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。使用 `[skip ci]`。
- 下一条第二类专属编号：586。

---

# 第二类专属编号 584｜Canvas 高亮装饰跟随压缩字形绘制偏移

- 日期：2026-12-26；基线 main：`9af5c24c28e37e02967d6612ff9027701a39beb6`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 583。
- 根因：生产分页列 `LegadoPageTextColumn.drawOffsetPx` 保存固定上游标点压缩器为单字形提供的实际绘制偏移；`LegadoPageReaderView.onDraw` 将该偏移传给 Canvas 正文绘制，但高亮强调点仍使用未偏移的 measured column 左右边界，underline/strike/box 也直接使用原始列边界。标点压缩发生时，文字已移动而高亮装饰留在旧位置，造成强调点错位、装饰线/边框与字形脱离。
- 修复：正文高亮强调点使用与 glyph 相同的 `drawOffsetPx + API 35 letter-spacing origin offset`；装饰绘制使用相同的实际 origin offset。显式 horizontal-padding 的 bounds 已按各列真实 ink origin 计算，继续沿用且不重复偏移；默认 measured bounds 则加上绘制偏移。相邻列仅在 decoration draw offset 一致时合并为同一装饰 run，避免不同压缩偏移被错误合并成一条横跨空隙的线。
- 真实调用链：固定分页/标点压缩结果 → `LegadoPageParagraphLayoutProducer` 生成 `LegadoPageTextColumn.drawOffsetPx` → `LegadoPageReaderView.onDraw` 将 offset 传入 `LegadoPageHighlightRenderer.drawText` → emphasis 与 `drawDecorations` 的 underline/strike/box 共用 rendered origin。
- 回归：扩展 Android Bitmap/Canvas instrumentation，创建带 6px punctuation-compression offset 的正文列，同时绘制红色 emphasis 和蓝色 underline；分别检查两种装饰位于实际绘制位置，且原始未偏移位置不残留装饰像素。
- 固定上游边界：不修改 pinned Legado、分页/标点压缩算法、measured column 几何、source UTF-16 或分页结果；只修正 Canvas 装饰绘制坐标。
- 状态：生产调用链与现有偏移字段/宿主传参静态复核；生产修复与 Bitmap/Canvas 回归源码已同步。未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：585。

---

# 第二类专属编号 583｜修复 Canvas 高亮同时启用强调点与下划线时丢失强调点

- 日期：2026-12-26；基线 main：`bc060dcb36aba315000a40a01cb8ed7200b52fdb`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 582。
- 根因：生产 `LegadoPageHighlightRenderer.drawText` 仅在 `style.emphasis != null && style.underline == null` 时调用 pinned `HighlightDraw.drawEmphasis`。但上游 `HighlightStyle` 允许 emphasis 与 underline 同时存在，固定版本 `HighlightDraw.drawRun` 也独立绘制 underline/strike/box；本地条件额外把 emphasis 与 underline 错误设成互斥。
- 修复：移除错误的 underline-null 条件。强调点仍在文本绘制后按 measured line 几何绘制；underline 仍由 `drawDecorations → HighlightDraw.drawRun` 绘制，两者各自保留颜色和几何，不改变文本度量、布局或 UTF-16 映射。
- 真实调用链：SourceBookActivity 将 matcher ranges 经 `LegadoPageHighlightRangeMapper` 映射并通过 `LegadoPageHighlightRenderer.supports` fence → `LegadoPageReaderView.onDraw` 对列调用 `drawText` → 同一行调用 `drawDecorations` → pinned `HighlightDraw` 强调点/下划线绘制。
- 固定上游：`HighlightStyle.kt@330e606c` 将 emphasis 与 underline 定义为独立可组合字段；`HighlightDraw.kt@330e606c` 的 `obtainTextPaint` 负责文字效果，`drawEmphasis` 独立绘制强调点，`drawRun` 独立绘制 underline。此修复恢复上游可组合语义，不更改上游源码。
- 回归：扩展 Android `LegadoPageHighlightRendererTest`，用真实 Bitmap/Canvas 同时配置红色 emphasis 和蓝色 underline，分别检查两个绘制区域都出现预期像素，并确认组合 range 仍通过 native supports。
- 状态：生产调用链和固定上游已静态对照；回归源码已补，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。旧阅读器主体与 WebView fallback 保留；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：584。

---

# 第二类专属编号 582｜迁移 CSS text-underline-offset 到原生 Canvas

- 日期：2026-12-26；基线 main：`de5202a4ac213e3fbb86eaf443b249caa90771fd`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 581。
- 功能迁移：将坏坏猫高亮 markup 输出的 `text-underline-offset` 接入 CSS profile sanitizer、native projection、HTML Spanned parser、measured HTML column 和 Canvas underline painter。支持 `auto`、unitless zero、带符号 px/pt、em、百分比；绝对单位按 density 换算，em/百分比在 measured producer 中按实际文本 run 字号换算，正值远离基线、负值靠近字形。
- 生产调用链：ReaderHighlightMarkup `underline.distance` → `text-underline-offset` inline declaration → ReaderCssDocument allowlist/native value gate → parseCssSpanSpec → 无度量影响的 CssTextUnderlineOffsetSpan → LegadoPageHtmlLayoutProducer `decorationOffsetPx` → LegadoPageReaderView underline Canvas drawLine y-coordinate。
- 分离语义：offset marker 不改变 MetricAffectingSpan、StaticLayout、字形 Paint、source UTF-16 或 sourceLayoutMap；只调整 underline y 坐标，不移动 line-through 或 overline。`text-decoration` shorthand 不重置该属性，因为它不是 shorthand longhand 成员。
- 回归源码：ReaderCssDocumentTest 覆盖支持值与边界拒绝；LegadoPageHtmlSpannedParserTest 覆盖 px/pt/负值/em/%/auto、无效值和 source map；LegadoPageHtmlLayoutProducerTest 覆盖绝对与字号相对值到 Canvas column；LegadoPageReaderViewContractTest 锁定仅 underline 使用 offset。
- 固定上游边界：pinned `TextChapterLayout.kt@330e606c` 仍以 HtmlCompat `parseAsHtml` 生成 Spanned 并交给 StaticLayout；本任务仅在 Badcat CSS marker → measured column → Canvas underline y-coordinate 扩展，不改变 Legado 正文分页契约。
- 限制：不支持 `from-font`、`calc()`、非零 unitless length、超出 4096 authored metric 或 16× relative-scale 的值；继续 fail-closed。旧阅读器主体与 WebView fallback 保留。
- 状态：生产代码、回归源码、CSS 文档、第二类索引与 quick-start 已静态核对；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：583。

---

# 第二类专属编号 581｜迁移 CSS text-decoration-line longhand 到原生 Canvas

- 日期：2026-12-26；基线 main：`94d4c71f55293c8eeb9273ee5e501aa2827ea421`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 580。
- 缺口：Badcat 高亮 HTML markup 实际输出 `text-decoration-line`，但本地 CSS sanitizer/native profile allowlist 和 Spanned parser 只识别 `text-decoration` shorthand。含 underline/strike 的章节高亮因此无法沿 native HTML measurement path 表达其装饰线 longhand，可能触发整章 WebView fallback。
- 迁移：将 `text-decoration-line` 纳入 profile sanitizer 与 native CSS projection；解析 `none`、`underline`、`overline`、`line-through` 及其不重复组合，并把结果映射到现有 UnderlineSpan/StrikethroughSpan/CssTextOverlineSpan。longhand 只替换线型选择，不重置 color/style/thickness；`text-decoration` shorthand 仍按 CSS 顺序重置其 longhands，后续 line longhand 可覆盖线型。
- 生产调用链：ReaderHighlightMarkup inline style / source stylesheet / user CSS profile → ReaderCssDocument sanitizer + native projection → HTML declaration cascade / parseCssSpanSpec → applyCssSpanSpec exact-range TagSoup decoration replacement → Spanned line spans → LegadoPageHtmlLayoutProducer measured HTML column flags → LegadoPageReaderView Canvas underline/overline/strike painter。
- 回归源码：ReaderCssDocumentTest 覆盖 profile 放行和重复/冲突/未实现 token 拒绝；LegadoPageHtmlSpannedParserTest 覆盖 stylesheet/inline longhand、与 shorthand 的前后顺序、none 清除 TagSoup 同范围线型、color/style/thickness 保留及 source map；LegadoPageHtmlLayoutProducerTest 覆盖三种线型到 Canvas column 的实际映射和坐标不变。
- 边界：仅迁移 Canvas 已支持的三种线型；`blink`、spelling/grammar 标记、重复 token、复杂祖先装饰传播及其他未建模 CSS 仍 fail-closed。未改 pinned Legado HTML→Spanned→StaticLayout 分页契约；旧阅读器主体与 WebView fallback 保留。
- 状态：生产代码、回归源码、CSS 文档、第二类索引与 quick-start 已静态核对；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：582。

---

# 第二类专属编号 580｜将 CSS text-decoration-thickness 迁移到 Canvas 装饰线

- 日期：2026-12-26；基线 main：`a8cd20e9c3b8aa880dd17f15a260731c708dc8ff`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 579。
- 功能迁移：原生 CSS profile / HTML parser 增加 `text-decoration-thickness`；支持 `px`、`pt`、百分比、`0` 和 `auto`；`from-font` 因缺少可读取的字体专属装饰度量而 fail-closed。绝对单位在解析时按 density 转像素；百分比在 measured producer 中按该文本 run 的实际 `metricPaint.textSize` 换算，确保跟随 CSS font-size/继承字号。
- 生产调用链：ReaderCssDocument allowedProperties/native supported/value gate → HTML stylesheet/inline CSS declaration cascade → `parseCssSpanSpec`（要求同一元素具有 text-decoration owner）→ 无度量影响 `CssTextDecorationThicknessSpan` → `LegadoPageHtmlLayoutProducer` 按最内层 marker 生成 `LegadoPageHtmlColumn.decorationThicknessPx` → `LegadoPageReaderView` Canvas decoration Paint.strokeWidth。
- shorthand 顺序：`text-decoration` 遇到时重置此前的 color/style/thickness longhand；之后的 longhand 仍可覆盖。补充回归锁定 thickness 被 shorthand 清除、shorthand 后 thickness 生效。当前 shorthand 中直接写长度/颜色/样式 token 仍 fail-closed，不宣称完整 shorthand grammar。
- Canvas 行为：缺省/`auto` 继续采用既有 1dp fallback；`from-font` 因缺少字体专属度量而 fail-closed；显式 0 不绘制装饰线；百分比按测量时实际字号计算。CSS thickness marker 不参与 glyph Paint、StaticLayout 度量或 UTF-16/sourceLayoutMap 长度。
- 固定上游核对：pinned `TextChapterLayout.kt@330e606c` 仍以 `parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT, tagHandler)` 产生 Spanned，再交给 `StaticLayout.Builder`；本任务仅在 Badcat CSS marker → measured column → Canvas 装饰线 Paint 边界传递厚度，不改变 Legado 正文分页契约。
- 回归源码：ReaderCssDocumentTest 覆盖 px/pt/%/auto/0、from-font 拒绝及非法/无 owner 值；LegadoPageHtmlSpannedParserTest 覆盖 marker 数值、非度量和 shorthand 重置/后置覆盖；LegadoPageHtmlLayoutProducerTest 覆盖绝对与字号百分比换算；LegadoPageReaderViewContractTest 锁定厚度传入 Canvas strokeWidth 和零厚度不绘制。
- 状态：生产代码、回归源码、第二类索引与 quick-start 已准备并静态核对；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：581。

---

# 第二类专属编号 579｜修复 CSS text-decoration shorthand 对 Canvas 装饰长属性的重置顺序

- 日期：2026-12-26；基线 main：`6aa99d9297b22deaba73d9e872013eeeb4f9a216`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 578。
- 根因：HTML CSS parser 按声明顺序处理同一元素的 `text-decoration`、`text-decoration-style` 与 `text-decoration-color`，但遇到 shorthand `text-decoration` 时只更新线型标记，没有按 CSS shorthand 语义将先前 longhand 设置的 style/color 重置为初始值。于是 `style:dotted; color:red; text-decoration:underline` 会错误保留 dotted/red。
- 修复：解析 `text-decoration` shorthand 时先清除本元素此前解析的 decoration style/color 指定状态与值；之后出现的 `text-decoration-style` / `text-decoration-color` longhand 仍按原顺序生效。缺省样式回到 Canvas solid/currentColor 默认行为。未改变父级 marker 的跨度、TagSoup 语义线型、正文测量或 source map。
- 真实调用链：stylesheet/inline CSS declaration cascade → `parseCssSpanSpec` 顺序处理 → shorthand reset → 后续 longhand marker（若存在）→ `applyCssSpanSpec` → `LegadoPageHtmlLayoutProducer` 最内层装饰 marker → `LegadoPageHtmlColumn` → `LegadoPageReaderView` Canvas Paint。
- 回归源码：新增 Android parser 回归覆盖 longhand 在 shorthand 前被重置、`text-decoration:none` 同样重置、longhand 在 shorthand 后覆盖重置，以及 source UTF-16 长度保持不变。
- 上游/契约边界：固定 Legado `TextChapterLayout.kt@330e606c` 仍将 HTML 转为 Spanned 后交给 StaticLayout；本修复只校正 Badcat CSS parser 对 CSS shorthand/longhand 声明顺序的处理，不改变 pinned 正文分页和测量契约。多重祖先装饰线仍按现有受限 marker 策略处理，不宣称完整 CSS decoration propagation。
- 状态：生产代码、回归源码、第二类索引和快速状态已准备；仅静态源码复核，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：580。

---

# 第二类专属编号 578｜迁移 CSS text-decoration-style 的实线、点线与虚线到 Canvas

- 日期：2026-12-26；基线 main：`e4b679068c4c1e8d1cf5a4d6a1cd87d2bc377f52`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 577。
- 功能迁移：CSS `text-decoration-style` 的 `solid`、`dotted`、`dashed` 进入原生 CSS profile 与 HTML CSS parser；以无度量影响的 `CssTextDecorationStyleSpan` 将元素样式传到 measured HTML column，Canvas 绘制时使用 DashPathEffect。默认/缺省仍为 solid；点线使用圆端短划，虚线使用固定比例短划。
- 生产调用链：ReaderCssDocument allowlist/native value gate → HTML stylesheet/inline declaration cascade → parseCssSpanSpec（要求同一元素存在 text-decoration）→ CssTextDecorationStyleSpan → LegadoPageHtmlLayoutProducer 最内层 marker → LegadoPageHtmlColumn.decorationStyle → LegadoPageReaderView Canvas Paint.pathEffect。
- 安全边界：仅原生实现 solid/dotted/dashed；未知值、没有同元素 decoration owner 的独立 style 声明仍 fail-closed，保留 WebView fallback。该属性不参与正文 glyph Paint 或 StaticLayout 测量，不改变 UTF-16/sourceLayoutMap、链接/图片坐标。
- 固定上游核对：固定 `TextChapterLayout.kt@330e606c` 仍由 `parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT, tagHandler)` 生成 Spanned 并交给 StaticLayout；上游布局/正文分页契约不变，本功能属于 Badcat CSS marker 到 Canvas 装饰线绘制的扩展。
- 回归源码：ReaderCssDocumentTest 覆盖支持值/拒绝值/同元素 owner；LegadoPageHtmlSpannedParserTest 覆盖 stylesheet/inline dotted/dashed/solid marker、未归属 style 与 wavy fail-closed、source map；LegadoPageHtmlLayoutProducerTest 覆盖 marker 到 measured column；LegadoPageReaderViewContractTest 锁定 Canvas DashPathEffect 与列模型接线。
- 状态：生产代码、回归源码和同步文档已准备并完成静态文本/差异复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体及 WebView fallback 保留。
- 下一条第二类专属编号：579。

---

# 第二类专属编号 577｜迁移 CSS text-decoration-color 到原生 Canvas

- 日期：2026-12-26；基线 main：`31e251155b2d912378d1ee23656f1d62eab74e0a`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 576。
- 功能迁移：将 CSS `text-decoration-color` 纳入 Badcat 原生 CSS profile allowlist / native projection；HTML CSS parser 支持 Android 可解析的颜色值与 `currentColor`。为避免错误改变父级装饰线或误把子元素颜色当作装饰线 owner，当前仅接受同一元素同时声明 `text-decoration` 与 `text-decoration-color`；单独声明颜色、未知颜色和未实现的复杂继承继续 fail-closed 回退 WebView。
- 真实生产调用链：`ReaderCssDocument.sanitizeDeclarations/renderNativeRules` → HTML stylesheet/inline-style CSS declaration cascade → `parseCssSpanSpec` → 无度量影响的 `CssTextDecorationColorSpan` → `LegadoPageHtmlLayoutProducer` 选择最内层 marker 并生成 `LegadoPageHtmlColumn.decorationColor` → `LegadoPageReaderView` 仅在装饰线 Paint 上使用显式颜色；`currentColor` 以 null 标记回退当前文字 Paint。正文 glyph Paint、StaticLayout 测量、source UTF-16 和 sourceLayoutMap 均不改变。
- 固定上游核对：`TextChapterLayout.kt@330e606c` 的 `setTypeHtml` 仍以 `parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT, tagHandler)` 生成 Spanned，再交给 `StaticLayout.Builder` 测量；上游不提供 CSS decoration-color 到 Badcat Canvas column 的扩展元数据。本任务只在 Badcat CSS/Spanned/Canvas 扩展边界迁移颜色，不改 Legado HTML 转换、正文和分页契约。
- 回归源码：`ReaderCssDocumentTest` 覆盖 profile 放行；`LegadoPageHtmlSpannedParserTest` 覆盖 stylesheet/inline 显式颜色、currentColor marker 与 source map 原坐标；`LegadoPageHtmlLayoutProducerTest` 覆盖 marker 到测量列；`LegadoPageReaderViewContractTest` 锁定颜色只作用于 Canvas 装饰 Paint。
- 边界：仅支持当前 Android `Color.parseColor` / 已有 rgb(a) parser 可解析的颜色与 currentColor，并要求同一元素声明 decoration 线型；CSS color 4 / var() / color-mix()、独立继承、复杂嵌套多重装饰线仍 fail-closed。旧阅读器主体及 WebView fallback 保留。
- 状态：生产代码、回归源码和文档同步已准备；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：578。

---

# 第二类专属编号 576｜迁移 CSS text-decoration overline 到 Canvas

- 日期：2026-12-26；基线 main：`638037be9952c90f77c5467be20bcb2aab812044`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 575。
- 功能迁移：原生 CSS profile 与 HTML parser 的 `text-decoration` 子集新增 `overline`，支持与 `underline`、`line-through` 组合；`none` 仍按同一元素声明顺序清除本级 overline。新增无度量影响的 `CssTextOverlineSpan`，不改变正文、source UTF-16、图片占位或链接锚点。
- 真实调用链：ReaderCssDocument.renderNativeRules / sanitizeDeclarations → HTML CSS cascade / parseCssSpanSpec → CssTextOverlineSpan → LegadoPageHtmlLayoutProducer → LegadoPageHtmlColumn.isOverline → LegadoPageReaderView Canvas drawLine（字体 metrics.ascent）→ 阅读器实际绘制。overline 颜色沿用当前列的 CSS currentColor/阅读高亮色，与 underline/strike 使用同一绘制 paint。
- 固定上游核对：pinned `TextChapterLayout.setTypeHtml` 以 `parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT, tagHandler)` 生成 Spanned 后交给 StaticLayout；Android HTML 基础解析承接语义标签，但不提供 CSS overline 的原生列元数据。本任务在 Badcat CSS profile/HTML 扩展层保留该 CSS 线型，再接入 Canvas 列绘制；不修改 Legado 上游 HTML、正文解析或页面坐标语义。
- 回归源码：ReaderCssDocumentTest 覆盖 overline profile 放行；LegadoPageHtmlSpannedParserTest 覆盖 stylesheet/inline overline、组合线型、同级后续 none 清除及 source map 长度；LegadoPageHtmlLayoutProducerTest 覆盖 marker 到 HTML column；LegadoPageReaderViewContractTest 锁定列元数据与 Canvas 顶部线绘制。
- 随任务修复：任务 575 的 parser 声明区遗漏 `textIndentEm` 累加变量，虽已有 em 分支、spec 字段与后续 resolver 引用，却未声明本地变量。现恢复本地 accumulator，保留 em/百分比/px/pt 的 last-declaration-wins 语义，避免该 parser 源码无法编译。
- 边界：仅支持 CSS text-decoration 的 overline 线型；text-decoration-color/style/thickness、双线/波浪线和复杂继承仍 fail-closed。旧阅读器主体及 WebView fallback 保留。
- 状态：生产代码、回归源码和索引/快速状态完成静态文本复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：577。

---

# 第二类专属编号 575｜迁移 CSS 容器宽度百分比段落首行缩进

- 日期：2026-12-26；基线 main：`e7e7fdf724316454e6ea44c4d590f7a2fa85bd4c`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 574。
- 迁移内容：CSS `text-indent` 增加百分比单位。Parser 将百分比保存为无文本长度变化的 `CssTextIndentPercentSpan`；HTML measured producer 在 StaticLayout 测量前按当前 HTML 容器宽度 `lineWidthPx × fraction` 解析为首行 `LeadingMarginSpan.Standard(indentPx, 0)`，然后移除 marker。正负百分比均有界；续行不缩进。
- 生产调用链：ReaderCssDocument.renderNativeRules → normalizeHtmlCss / parseCssSpanSpec → CssTextIndentPercentSpan → LegadoPageHtmlLayoutProducer.resolveCssTextIndent → StaticLayout first-line leading margin → Canvas measured columns。UTF-16 正文长度、sourceLayoutMap 和锚点偏移不变；em 仍按实际继承/本级字号解析，px/pt 路径不变。
- 固定上游：固定版本 `TextChapterLayout.kt` 将 HTML 转为 Spanned 后交给 `StaticLayout.Builder` 测量；本任务将 CSS 百分比按传入的 HTML 内容容器宽度解析，并让 LeadingMarginSpan 在同一测量阶段参与排版，不在绘制后移动列。
- 回归源码：ReaderCssDocumentTest 覆盖 profile 百分比投影；LegadoPageHtmlSpannedParserTest 覆盖百分比 marker 与 inline fail-closed；LegadoPageHtmlLayoutProducerTest 覆盖 160px 容器的 10% 首行缩进及续行不缩进。
- 边界：只迁移 CSS text-indent 百分比；calc()、hanging/each-line 旗标及复杂级联冲突仍 fail-closed。未删除旧阅读器主体或 WebView fallback。
- 状态：生产源码、回归源码和文档完成静态文本复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：576。

---

# 第二类专属编号 574｜迁移 CSS 相对字号段落首行缩进

- 日期：2026-12-26；基线 main：`378c987a7efeb08960dc5012b698f8a821f3a643`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 573。
- 功能缺口：原生 CSS profile 投影只接受 `text-indent` 的 px/pt，HTML CSS parser 也只生成绝对像素 `LeadingMarginSpan.Standard`；常见 `text-indent:2em` 被拒绝并触发整段 HTML WebView fallback。相对单位必须按该元素实际计算字号换算，不能固定按 Activity 基础字号。
- 迁移：parser 将 em 缩进保留为 `CssTextIndentEmSpan` 标记；HTML measured producer 在创建 `StaticLayout` 前，读取标记首字符上实际生效的 `MetricAffectingSpan`（包含父元素继承字号和本元素字号），以最终 `TextPaint.textSize × em` 换算为 `LeadingMarginSpan.Standard(firstLine, 0)`，随后移除临时 marker。source UTF-16 长度与映射不变；像素/点单位原路径不变。
- 生产调用链：ReaderCssDocument.renderNativeRules → normalizeHtmlCss / parseCssSpanSpec → CssTextIndentEmSpan → LegadoPageHtmlLayoutProducer.resolveCssTextIndentEm → StaticLayout first-line leading margin → Canvas measured columns。百分比、calc() 等尚未建模的单位继续 fail-closed。
- 固定上游：核对 pinned `TextChapterLayout.kt`（330e606c）HTML 由 `parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT)` 转成 Spanned 后交给 StaticLayout 测量；本实现仍由 Android `LeadingMarginSpan.Standard` 参与同一 StaticLayout 测量阶段，不在测量后手工移动绘制列，保持首行缩进几何语义。
- 回归源码：ReaderCssDocumentTest 覆盖 em 放行与百分比拒绝；LegadoPageHtmlSpannedParserTest 覆盖 marker 与继承样式；LegadoPageHtmlLayoutProducerTest 覆盖父级 1.5em 字号下子段落 2em 首行缩进、后续行不缩进。测试源码已添加，未运行。
- 边界：只补齐 CSS text-indent 的 em 单位；百分比、calc()、hanging/each-line 旗标和复杂级联冲突仍回退 WebView。未删除旧阅读器主体或 WebView fallback。
- 状态：生产源码与回归源码完成静态文本核对；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：575。

---

# 第二类专属编号 573｜迁移 HTML/CSS 段落两端对齐到 Canvas

- 日期：2026-12-26；基线 main：3ba51a710c24db9c2b36b89a1dd81c2d545125c9；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接任务 572。
- 功能缺口：旧 WebView 对 HTML/CSS 的 `text-align: justify` 按段落执行两端对齐；Canvas HTML parser 仅支持 left/right/start/end/center，profile 原生 CSS 投影虽放行 text-align 属性，却未验证取值，最终在 parser 阶段 fail-closed 回退 WebView。新阅读器因此无法原生呈现常见的两端对齐段落。
- 迁移：CSS parser 将 justify 解析为 ALIGN_NORMAL + 独立 FullJustifySpan 标记；HTML measured producer 只对标记覆盖的非段尾行按可用宽度分配空格/字间距，保留图片/按钮槽位几何与末行自然对齐。RTL/混合双向文本 justify 暂不原生支持并明确 fail-closed；inline 元素上的 justify 也继续回退，避免把块级 text-align 错套到行内节点。
- 生产调用链：用户 CSS profile / HTML inline-style / stylesheet → ReaderCssDocument.renderNativeRules / normalizeHtmlCss → FullJustifySpan + AlignmentSpan → LegadoPageHtmlLayoutProducer StaticLayout measured columns → Canvas columns 绘制；正文 UTF-16 source map 不变。
- 固定上游：核对 pinned `TextChapterLayout.kt` 的 HTML 排版路径及 `justifyHtmlLine()`（固定 SHA 330e606c）；复用上游“段落末行不扩展、保留图片 slot、空格优先否则分配字间距”的行为边界，将规则限定为 CSS 明确声明 justify 的段落，不扩大到全书全局对齐设置。
- 回归源码：扩展 ReaderCssDocumentTest、LegadoPageHtmlSpannedParserTest、LegadoPageHtmlLayoutProducerTest，覆盖 CSS profile 取值门禁、块级 marker、inline fail-closed、非末行扩展至版心和段落末行保持自然宽度。
- 边界：仅迁移 CSS text-align:justify 的 LTR 块级 HTML 段落；RTL、inline justify、复杂 HTML/CSS 仍走旧 WebView fallback。未删除旧阅读器主体或 WebView fallback。
- 状态：生产源码与回归源码已更新并完成静态文本复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：574。

---

# 第二类专属编号 572｜迁移按书籍保存的翻页动画选择

- 日期：2026-12-26；基线 main：c4088b70cf7eea11a4984c25ff86f326d85ddaf9；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接任务 571。
- 功能缺口：固定上游阅读菜单提供页面动画选择，选项为默认、覆盖、滑动、仿真、连续滚动和无动画，并通过 Book.setPageAnim() 保存到当前书籍配置。Badcat Canvas 已支持五种动画并从 models.book.getPageAnim() 读取书籍配置，但阅读工具菜单没有相应入口，用户无法在阅读中切换本书动画。
- 迁移：阅读工具菜单新增翻页动画；选择项按上游 -1..4 编码写回当前书籍 Book.config.pageAnim 并持久化 Room；保存成功后调用现有 renderReaderDocument() → scheduleNativePageLayout()，沿用当前 source anchor 保存/恢复和 request generation fence，无需重新请求章节正文。对话框使用独立自动翻页 pause owner。
- 兼容：历史连续滚动阅读模式偏好只在本书未显式设置 pageAnim（null/-1）时作为旧设置迁移覆盖；用户一旦选择本书动画，明确书籍配置优先。布局中的 FULL 图片滚动语义同步使用同一个有效 pageAnimMode，避免正文动画与图片布局依据不同配置。
- 固定上游：核对 ReadBookActivity.kt 的 menu_page_anim → showPageAnimConfig、BaseReadBookActivity.showPageAnimConfig() 和 Book.setPageAnim()/getPageAnim()（均为 330e606c4d57e08adc056ff8ab7a4132c784da9）；保持默认值 -1 及 PageAnim 0..4 编码。
- 回归源码：新增 SourceChapterPageAnimationContractTest，锁定菜单入口、选项顺序/编码、Room 持久化、重新排版调用、历史连续滚动偏好优先级与 FULL 图片布局共用有效动画模式。
- 边界：只迁移阅读器基本控制能力；不改变五种动画实现、不修改原始 Legado 上游、不删除旧阅读器主体或 WebView fallback。
- 状态：完成生产调用链与固定上游源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：573。

---
# 第二类专属编号 571｜补齐 Canvas 阅读器触摸阈值的 Android 类型导入

- 日期：2026-12-26；基线 main：`1065357758b5167ca8a05ae2be1e50202e016c00`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 570。
- 根因：`LegadoPageReaderView` 的真实生产字段 `pullBookmarkTouchSlop` 调用 `ViewConfiguration.get(context).scaledTouchSlop`，但文件 import 区没有导入 Android 的 `android.view.ViewConfiguration`，导致该类型无法解析；同一 import 区还重复导入了 `ReadBookConfig`。
- 修复：为阅读 View 显式导入 `android.view.ViewConfiguration`，删除重复的 `ReadBookConfig` import；在既有 `LegadoPageReaderViewContractTest` 增加源码契约，防止该 Android 类型导入再次遗漏。
- 调用链：Canvas 阅读 View 初始化 pull-to-toggle-bookmark 手势阈值 → `ViewConfiguration.get(context).scaledTouchSlop` → `LegadoPagePullBookmarkGesture.resolveDistance`。修复只恢复 Android framework 类型解析，不改变手势阈值、用户偏好或上游 Legado 手势语义。
- 固定上游：固定版本仍为 `330e606c4d57e08adc056ff8ab7a4132c784da9`；另核对 pinned `AutoPager.kt` 的 pause/resume 调度实现，确认本任务不触碰上游自动翻页语义。该缺口属于 Badcat Canvas 文件自身 Android import，不修改上游。
- 范围：1 个生产文件、1 个既有 contract 测试、第二类索引、快速状态和本任务登记；不删除旧阅读器主体，不改变 WebView fallback。
- 状态：完成源码静态核对与变更后文本复查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：572。

---

# 第二类专属编号 570｜同步自动翻页暂停 owner 重构后的回归契约

- 日期：2026-12-26；基线 main：`31c2cfb64e98186d2a2d8cae54a500a6fcecf8d6`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 569。
- 根因：任务 569 将单一 `pauseAutoPage()/resumeAutoPage()` API 替换为 lifecycle、Dialog instance、touch 三类独立 owner API，但此前两个既有契约测试仍断言已删除的旧方法名：`LegadoPageReaderViewContractTest.disabledReaderHostRejectsTouchAndRootAccessibilityNavigation` 仍要求 disabled-touch cleanup 调用 `resumeAutoPage()`；`SourceChapterReadAloudHostContractTest.nativeCanvasAutoTurnUsesPinnedSpeedAndHasLifecycleControls` 仍要求 View 暴露旧 pause/resume 方法。它们与当前生产实现不一致，会在测试执行时失败，造成 569 的回归套件无法通过。
- 修复：disabled-touch contract 改为断言只释放 `resumeAutoPageForTouch()`；自动翻页宿主 contract 改为断言新的生命周期、Dialog owner 与 touch owner API，删除对旧 API 的过期要求。任务 569 新增的 owner 状态/嵌套 Dialog/生命周期 contract 保持不变。
- 固定上游：重新核对 `LegadoTeam/legado/app/src/main/java/io/legado/app/ui/book/read/page/AutoPager.kt@330e606c4d57e08adc056ff8ab7a4132c784da9`：上游 AutoPager 仍以 isRunning/isPausing 管理 pause/resume；本任务不改上游调度语义，只校准 Badcat 宿主重构后的测试契约。
- 范围：仅两处回归测试断言与本任务登记/快速状态同步；不修改生产逻辑，不改自动翻页行为，不改变旧阅读器主体/WebView fallback。
- 状态：源码与测试文本静态核对；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/数据。
- 下一条第二类专属编号：571。

---

# 第二类专属编号 569｜按暂停来源隔离自动翻页生命周期

- 日期：2026-12-26；基线 main：`4b351ce78c8c7753862d69e82c56037b636a2f20`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 568。
- 根因：Canvas 自动翻页仅有单一 `autoPagePaused` 布尔状态。阅读工具父对话框打开时暂停，再从中打开目录/朗读/速度子对话框，父子对话框 dismiss 回调分别调用 resume；父对话框先关闭会提前恢复仍打开的子对话框。Activity onPause/onResume 与触摸也共用同一状态，可能交叉释放。目录未加载时还会在创建对话框前暂停后直接返回。另有详情页 `SourceBookActivity` 的 onPause/onResume 误引用仅存在于 `SourceChapterActivity` 的 `pageReaderView`，生命周期 owner 应由真正持有阅读 View 的 Activity 管理。
- 修复：新增基于对象身份的 `LegadoPageAutoPauseOwners`；每个 Dialog 实例、触摸和阅读 Activity 生命周期分别持有暂停权，只有最后一个 owner 释放后才恢复。startAutoPage 在已有暂停 owner 时保持暂停；disabled touch cleanup 只释放触摸 owner；宿主销毁清空 owner。目录空状态检查移到暂停 owner 获取之前。删除详情 Activity 中无效的 pageReaderView 生命周期引用，并在 SourceChapterActivity 的 onPause/onResume 安全接入生命周期 owner。
- 实际调用链：SourceChapterActivity onPause/onResume → lifecycle owner；目录/本书搜索/阅读工具/速度/朗读 AlertDialog show/dismiss → 对应 dialog 实例 owner；Canvas ACTION_DOWN/UP/CANCEL 与 disabled cleanup → touch owner；owner 集合变化 → syncAutoPagePauseState → EInk 定时/普通帧调度；SourceChapterActivity onDestroy → onReaderHostDestroyed → 清理所有 owner。
- 固定上游：已直接核对 `LegadoTeam/legado/app/src/main/java/io/legado/app/ui/book/read/page/AutoPager.kt@330e606c4d57e08adc056ff8ab7a4132c784da9`。上游 pause 在 isRunning 时设置 isPausing 并移除 runnable；resume 在 isRunning 时清除 isPausing，EInk 重新 postDelayed，普通模式重置时间并 invalidate。本修复只在 Badcat 宿主增加暂停来源所有权，保留该调度语义。
- 回归源码：新增 `LegadoPageAutoPauseOwnersTest` 覆盖父子 dialog、dialog/touch/lifecycle 并存、对象身份及重复释放；扩展 `LegadoPageReaderViewContractTest` 锁定真正阅读 Activity 生命周期、详情页不再引用阅读 View、五个 dialog 同一实例 acquire/release、start 时继承暂停状态、disabled touch 只释放自身、目录空路径不 acquire。
- 边界：不改变自动翻页速度、EInk/逐帧推进、用户触摸翻页、章节加载或朗读行为；不删除旧阅读器主体/WebView fallback。
- 状态：生产代码、JVM helper 回归和 Activity/View contract 源码已更新并完成静态差异复核；Gradle/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/数据。
- 下一条第二类专属编号：570。

---

# 第二类专属编号 568｜禁用阅读宿主时阻止触摸与根节点翻页动作

- 日期：2026-12-26；基线 main：`bddb75ff967dfdb2c246d0f764d1cf720d7374bf`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 567。
- 根因：Task567 已封住虚拟子节点 ACTION_CLICK，但阅读 View 自定义 `onTouchEvent` 没有像 Android 默认 View 点击实现那样先检查 `isEnabled`，禁用宿主仍会进入手势状态机，可能翻页、滚动、切换书签或触发九宫格动作；根节点 `performAccessibilityAction` 也会继续接受标准前/后滚动动作，节点仍报告可滚动。
- 修复：禁用时触摸入口立即拒绝事件，并清理长按回调、书签拖拽、文字选择、翻页动画、滚动 pointer/velocity tracker；若 ACTION_DOWN 已暂停自动翻页，则恢复原自动翻页状态。根节点 disabled 时不声明 scrollable/forward/backward action，且执行入口再次拒绝两种翻页动作。重新 enabled 后原有触摸和翻页行为保持不变。
- 实际调用链：View.dispatchTouchEvent → 自定义 onTouchEvent(enabled guard) → 取消进行中的手势状态；AccessibilityNodeInfo(root) → enabled 状态控制 scroll actions → performAccessibilityAction 再校验 → 既有 performAccessibilityPageNavigation。
- 固定上游：pinned `ContentTextView` 的交互由 View 触摸入口与 `click(x, y)` 分派；Canvas 是 Badcat 自定义 View 覆盖 `onTouchEvent` 与 root accessibility actions 的宿主实现。本修复只补 Android enabled 状态门禁，不改变 Legado 九宫格/点击策略或翻页语义。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定 disabled touch early-return、手势清理与自动翻页恢复、根节点滚动动作隐藏及执行入口门禁。
- 边界：不改变 enabled 状态下的分页/连续滚动/手势，不修改正文或阅读状态格式，不删除旧阅读器主体/WebView fallback。
- 验证：完成生产触摸/无障碍调用链与固定上游源码静态审查；Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均未运行，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：569。

# 第二类专属编号 567｜禁用阅读宿主时阻止 TalkBack 虚拟子节点点击

- 日期：2026-12-26；基线 main：`6a10424c0ee684ef43db811f60b141a2358665f4`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 566。
- 根因：Task566 已把宿主 `isEnabled` 纳入节点快照和节点 `AccessibilityNodeInfo.isEnabled`，但自定义 `AccessibilityNodeProvider.performAction(ACTION_CLICK)` 只检查子目标 `isClickable` 与 callback，没有检查宿主是否仍 enabled。TalkBack/辅助服务或持有旧节点的客户端直接提交 ACTION_CLICK 时，禁用的阅读 View 仍可能执行链接、按钮、图片或评论 callback；节点虽然报告 disabled，动作入口却没有同等门禁。
- 修复：虚拟节点仅在目标可点击且宿主 enabled 时声明 `isClickable`、暴露 `ACTION_CLICK`；provider 的点击执行入口在任何业务 callback 前再次校验宿主 `isEnabled`，拒绝 disabled host 的陈旧/直接动作请求。焦点、朗读和节点可见性不受影响。
- 实际调用链：AccessibilityNodeProvider.createAccessibilityNodeInfo → host enabled + target clickability 生成节点动作 → TalkBack ACTION_CLICK → performAction 再校验 host enabled → dispatchAccessibilityTargetClick → 原有链接/按钮/图片/评论 callback。
- 固定上游：pinned `ContentTextView.click(x, y)` 通过既有触摸分派处理正文交互；Badcat Canvas 的虚拟子节点 provider 是宿主新增层。本修复不改上游触摸模式、图片 clickImgWay、URL/按钮/评论语义，仅让辅助动作尊重 Android View enabled 状态。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定节点 clickable/action 暴露受 host enabled 限制，并验证 ACTION_CLICK 在业务 callback 前拒绝 disabled host。
- 边界：不改变普通 enabled 状态下的点击行为、TalkBack focus、图片 alt、阅读正文/分页、旧 WebView fallback 或旧数据迁移；不删除旧阅读器实现。
- 验证：完成固定上游源码核对、生产 provider 调用链和测试源码静态审查；Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均未运行，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：568。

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

# 第二类专属编号 565｜修复禁用图片点击模式下的 TalkBack 节点语义

- 日期：2026-12-26；基线 main：`54d00e6ca3143b65a52390d2f1e70e8053014624`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 564。
- 根因：Canvas 图片虚拟节点固定声明可点击，未把 clickImgWay 的禁用/无脚本分支映射到 AccessibilityNodeInfo。
- 修复：图片 alt 节点仍可聚焦朗读，但仅当 pinned 图片点击策略与对应预览/脚本 callback 均允许时才声明 isClickable 并添加 ACTION_CLICK；provider 执行入口再次校验。按钮/链接/评论行为不变。
- 回归：扩展 LegadoPageReaderViewContractTest，锁定只读图片节点、策略与 callback 判定、条件 ACTION_CLICK 和拒绝 IGNORE 动作。
- 状态：生产代码与回归源码已更新；仅静态源码/固定上游审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。WebView fallback 保留。下一条第二类专属编号 566。

# 第二类专属编号 564｜修复本书内搜索合成前缀的锚点恢复与 Canvas 坐标

- 日期：2026-12-25；基线 main：`5b84c760c3b0a677604e1b53c74576e92117f84b`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 560/563。
- 根因：pinned `ContentSearchScope.directionalContentSearchText` 在无标题章节前合成首段 `paragraphIndent`，而结果 anchor 是基于合成后的搜索文本创建。Badcat 只保存 `titlePrefix`（长度按 titleLength 截取），定位时用 `hit.titlePrefix + currentChapterText` 重建，遗漏无标题首段缩进；方向搜索的当前章节 anchor 与 Canvas body source offset 也只加/减 titleLength，遗漏合成前缀长度。结果可能在无标题章节首段无法恢复、方向边界偏移或映射到错误正文字符。
- 修复：每个 hit 单独保存实际搜索文本与当前章节正文之间的完整 `searchPrefix`（仅保存合成前缀，不复制章节正文）；由 `searchText.removeSuffix(sourceBody)` 从实际搜索输入提取。结果恢复统一重建 `hit.searchPrefix + currentChapterText`；当前阅读锚点改按 `searchPrefix.length + sourcePosition` 计算；Canvas 正文映射从匹配位置减去完整 searchPrefix，而不是只减 titleLength。标题区判定仍使用 titleLength，保留 Legado 标题/正文边界语义。
- 回归源码：新增 JVM 测试覆盖 pinned 无标题方向搜索合成首段缩进后，hit anchor 可从当前正文与 searchPrefix 精确重建、恢复原匹配位置，并反算到正确 body UTF-16 offset；扩展 Activity contract 锁定 searchPrefix 提取、方向锚点和 Canvas 映射均使用同一前缀。
- 固定上游：pinned `ContentSearchScope.kt` 在 titleLength=0 且内容非空时向搜索文本插入 paragraphIndent，但返回的 titleLength 仍是显示标题 prefix 长度；pinned `ContentSearchText` anchor 基于该完整文本。修复只补齐 Badcat 在结果恢复与 Canvas/source offset 映射时遗漏的前缀元数据，不改上游。
- 边界：只修复本书内搜索合成前缀的锚点/坐标一致性；不改变全书/上下方向、正则、替换净化、缓存章节扫描或 WebView 字面查找；旧阅读器主体、WebView fallback 与历史兼容保留。
- 验证：固定上游源码与生产调用链静态复核、回归源码审查；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据。
- 下一条第二类专属编号：565。

# 第二类专属编号 563｜修复本书内向上搜索的跨章结果顺序

- 日期：2026-12-25；基线 main：`ae5c6b647b5b7485bbbec83c3d634e622802e595`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 560/562。
- 根因：旧阅读器在 UP 范围中先将章节列表逆序，再由 `selectContentSearchResults` 对每章命中列表逆序。新阅读器只对当前章节使用 UP scope；前序章节被改为 ALL，导致跨章结果虽然章节顺序正确，但每章内部仍按正序排列，与固定上游行为不一致。
- 修复：将“是否按向上搜索逆序输出”从命中范围过滤 scope 中独立为 `reverseResults`。当前章节继续按 anchorPosition 过滤并逆序；向上搜索中的其他章节仍扫描全部命中，但同样逆序；向下与全书顺序不变。原始 matchOrdinal 保持不变，WebView fallback 可继续用它定位原文匹配。
- 回归源码：新增 ReaderContentSearchTest 覆盖无方向锚点的前序章节命中逆序及 ordinal 稳定；扩展 SourceChapterContentSearchContractTest 锁定 Activity 按整个搜索范围传入 reverseResults。
- 固定上游：pinned `SearchContentViewModel.searchChapter` 对每章统一调用 `selectContentSearchResults(..., options.scope, anchorPosition)`；pinned `selectContentSearchResults` 在 UP 时无条件反转每章结果。未修改上游。
- 边界：仅校准本书内搜索结果顺序；不接入全局书源搜索，不改变搜索范围、正则、替换净化、缓存扫描或 Canvas 定位；WebView fallback、旧阅读器主体及历史兼容保留。
- 验证：完成固定上游源码对照、生产调用链与回归源码静态审查；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据。
- 下一条第二类专属编号：564。

# 第二类专属编号 562｜修复 onPause 阅读进度同步重复触发与视口回调竞态

- 日期：2026-12-25；基线 main：`0b0d0bd2630d703905cf52661498e12e53a465bf`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 561。
- 根因：WebView fallback 的 onPause 分支把同步动作同时传给异步 DOM 视口采集，又在分支结束后无条件立即调用。一次 pause 会先用旧 paragraph anchor 发起同步，随后 DOM 回调再排入第二次同步；`pendingReaderProgressSync` 虽避免并发丢请求，却不能消除重复 WebDAV 比较/上传，也不能保证首次使用最新视口。
- 修复：引入线程安全的一次性 `ReaderProgressSyncCompletion`。WebView 分支优先等待 DOM anchor 回调，并设置 500ms 兜底；回调、兜底或异常/不可采集路径无论谁先完成都只触发一次。native/debug/release 路径保持原有保存/同步策略，移除 WebView 分支的无条件第二次调用。
- 生命周期：`persistReaderViewport` 在不可采集、过期文档 fence、无可见段落、evaluateJavascript 同步异常等路径均完成回调；异步回调中的位置写入仍严格校验 documentVersion、chapter URL 与 WebView URL。
- 回归源码：新增 `ReaderProgressSyncCompletionTest` 覆盖多次完成只执行一次；扩展 `SourceChapterReadAloudHostContractTest` 锁定 DOM callback、500ms fallback、一次性 completion 和视口回调 finally。
- 固定上游：pinned `ReadView.kt` / `ReadBook.kt` 仅规定保存当前阅读位置后执行同步；本缺陷来自 Badcat 新宿主将异步 DOM 采集与立即同步同时触发，不修改 Legado 上游模型或同步协议。
- 边界：不改变 WebDAV 比较/上传/恢复策略、BookProgress 格式、阅读位置坐标、原始 APK/数据或书源正文；不访问服务器。旧阅读器主体、WebView fallback 与历史位置兼容保留。
- 验证：仅完成静态源码与固定上游契约审查；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK。未修改 workflow，使用 `[skip ci]`。下一条第二类专属编号 563。

- 最新任务 562：修复 WebView fallback 的 onPause 进度保存/同步重复触发：DOM 视口回调、500ms 兜底共用一次性 completion；native/debug/release 分支均只执行一次本地保存或云同步，避免重复 WebDAV 请求及旧锚点竞态。新增 completion JVM 回归与 Activity contract；验证未运行。下一条 563。

- 最新任务 561：九宫格 action 12 接入 Legado 阅读进度保存/云同步：Canvas sourceLayoutMap 与 WebView 段落锚点统一为原文 UTF-16；Room Book durChapterIndex/Pos/Title/Time 持久化并触发 SAVE_READ；按 pinned ReadBook.syncProgress 比较本地/云端进度，支持上传、用户确认恢复、release build 的 WebDAV 网络恢复监听及 onPause 同步（debug 仅本地持久化；手动 action 12 可显式同步）。新增同步决策 JVM 测试与 Activity contract；验证未运行。下一条 562。

# 第二类专属编号 561｜迁移九宫格 action 12 阅读进度同步

- 日期：2026-12-25；基线 main：`7492dfdf0385faa8a90538975e2e29fd78e0e65c`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 560。
- 固定上游语义：`ReadView.click(12)` 调用 `ReadBook.syncProgress`；比较 `BookProgress.durChapterIndex/durChapterPos`，本地较新或云端无记录则上传，本地较旧则把云端进度交给用户确认，完全相同则报告同步完成。后台/网络恢复行为受 `AppConfig.syncBookProgressPlus`、`AppWebDav` 与 `NetworkChangedListener` 控制。
- 本地位置来源：Canvas 使用当前 measured chapter UTF-16 经 `LegadoPageReaderProgress.sourcePosition` 和 `sourceLayoutMap` 映射为原文坐标；WebView fallback 使用 `ReadAloudTextMap` 将稳定 paragraph ID 映射为原文 UTF-16，不把 DOM scrollY 像素误写成正文字符位置。
- 持久化：从 Room 按 bookUrl + source origin 读取 Legado Book；按章节 index + URL 校验 Room BookChapter；更新 `durChapterIndex`、`durChapterPos`、`durChapterTitle`、`durChapterTime`，调用 BookDao.update 与 `SourceCallBack.SAVE_READ`。Canvas 页变化/滚动锚点完成后节流保存，切章和 Activity pause 保存最后位置。
- action 12：接入 `AppWebDav.getBookProgress` / `uploadBookProgress` 与 pinned 比较顺序。云端较新时显示确认框；确认后校验目录/Room 章节身份，更新本地 Book，并将远端 UTF-16 位置写入原生位置 key；WebView fallback 可由相同 source position 反查 paragraph ID 恢复。待恢复期间禁止旧章节快照覆盖云端进度，切换到其他章节会清理 pending identity。
- 自动同步：仅在 WebDAV 已配置、同步开关开启且网络可用时执行；`syncBookProgressPlus` 启用时监听网络恢复并在 pause 比较云端，否则 pause 上传本地。自动同步仅对书架书籍运行；手动 action 12 按上游允许当前书籍执行。网络/授权/功能开关关闭时不误报成功。
- 回归源码：新增 `ReaderProgressSyncPolicyTest` 覆盖云端缺失/本地较新、云端较新和完全一致；扩展 `SourceChapterReadAloudHostContractTest` 锁定 action12、Room/SAVE_READ、WebDAV 比较与上传、source UTF-16/DOM paragraph 恢复、网络监听及 pause 路径。同步修正旧 contract 对 action11 仍断言“未迁移”的过期断言。
- 边界：不修改上游 BookProgress/WebDAV 模型、原始 APK/数据或书源正文；不启动网络同步请求作为开发验证，不访问服务器。旧阅读器主体、WebView fallback 与历史位置 key 兼容仍保留，不代表旧阅读器可删除。
- 验证：完成固定上游源码对照、生产调用链静态审查与回归源码审查；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK。未修改 workflow，使用 `[skip ci]`。
- 状态：PRODUCTION CALL-CHAIN PATCH + REGRESSION SOURCE ADDED; NOT RUN。下一条第二类专属编号 562。

# 第二类专属编号 560｜迁移本书内搜索

- 固定上游 action11：ReadView → ReadBookActivity.openSearchActivity → SearchContentActivity.startContentSearch → SearchContentViewModel.searchChapter；复用 BookHelp 缓存正文与 ContentProcessor，支持全书/向上/向下、替换净化/正则/范围偏好持久化及结果定位；方向搜索复用 Legado 的标题拆分、隐藏标题和段首缩进坐标。
- 新阅读器 action11 不再显示待迁移提示，也不接全局书源搜索；按 (chapterIndex, chapterUrl) 校验当前目录身份，只扫描已缓存远程章节/本地可读章节，避免搜索时额外请求网络。
- 新增 ReaderContentSearch 有界结果模型与 SHA-256/上下文锚点；跳章后通过 sourceLayoutMap 将原文 UTF-16 匹配范围映射到 Canvas，并由 LegadoPageReaderView.selectLayoutRange 高亮。WebView fallback 使用 findAllAsync/findNext 处理字面搜索；fallback 正则与无法精确映射的方向搜索明确提示。
- 新增 ReaderContentSearchTest 与 SourceChapterContentSearchContractTest；仅静态源码/固定上游契约审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。WebView fallback 保留，旧阅读器主体不得提前删除。下一条 561（action12 进度同步）。

- 最新任务 559：九宫格 action 8 接入本机章节正文编辑 override：按 source/book/chapter/index 稳定键持久化，加载时覆盖 processed ChapterContent，清空图片锚点/分页 URL 以避免旧偏移错配；可一键恢复源正文并强制重载。action 9 替换规则开关已接入；11/12 仍待迁移。新增 Activity contract；验证未运行。下一条 560。
- 最新任务 558：补齐九宫格 action 9 替换规则开关：读取持久化 Legado Book，切换 ReadConfig.useReplaceRule，更新 Room，刷新 ContentProcessor.upReplaceRules，并强制重新处理当前章节；失败回滚开关状态。action 8/11/12 仍待迁移。新增 Activity contract；验证未运行。下一条 559。
- 边界复核：ACTION_POINTER_DOWN 取消 pull-bookmark 候选；书签关联键删除改用显式 lambda；Task555 action11 保持“本书内搜索待迁移”而不误跳全局书源搜索，action13 使用 BaseReadAloudService.isPlay 切换朗读。
- 迁移收尾复核：每次新触摸 down 都先取消上一次回弹 animator 并归零位移；取消手势的 ACTION_CANCEL 单独清理状态。toggle 删除同时考虑精确 chapter-index key 与只有在 storedIndex/唯一 URL 身份可确认时的 legacy URL key，避免同 URL 多章节时误删其他书签。
- 最新任务 557：迁移 Legado pull-to-toggle-bookmark 手势，保留 AppConfig 开关、触摸阈值、仅章节顶部连续滚动候选、拖动偏移/回弹和 ACTION_UP toggle；Activity 按稳定章节身份删除当前书签全部关联元数据或复用现有保存链。新增 gesture JVM 回归与 Activity/View contract；验证未运行，WebView fallback 保留。下一条 558。
- Task555 语义复核修正：动作 11 不再错误跳转全局书源搜索，明确标记本书内搜索待迁移；动作 13 改为按 BaseReadAloudService.isPlay 精确 pause/resume。Task556 补齐 Activity onPause/onResume 自动翻页暂停/恢复。
- 生命周期补齐：submitChapter/clearChapter 和 Activity 的 chapter-load 入口都会停止自动翻页；启动朗读前停止；阅读工具、速度、朗读、目录对话框打开时暂停，dismiss 后恢复（若已被动作停止则不重启）。
- 最新任务 556：迁移 Canvas 自动翻页：EInk 定时翻页、普通分页渐进揭页、连续滚动按 viewport/速度推进；新增开始/暂停/恢复/停止与速度控制，阅读菜单接线，章节切换/销毁清理及屏幕常亮生命周期。新增时钟 helper JVM 回归和 Activity/View contract；验证未运行，WebView fallback 保留。下一条 557。
- 最新任务 555：Canvas tap 区从固定边缘/中心扩展为 Legado 九宫格，读取九个 clickAction 与 pageTouchClick，保留链接/图片/按钮 hit-test 优先级；接入章节导航、TTS 段落、书签、目录、搜索和朗读控制。正文编辑/替换规则开关/进度同步三个动作仍未迁移，明确提示而不伪报。新增 zone JVM 回归与 Activity/View contract；验证未运行，WebView fallback 保留。下一条 556。

- 最终补充静态复核：key mapping 的 prev/next 重叠按 pinned `isPrevKey` 先于 `isNextKey` 处理；Activity contract 对 default SharedPreferences 字段作类级断言；fallback key post 在身份门禁失败时清理 user-scroll state；Canvas wheel 在发出可能同步 page callback 的滚动前先解除朗读跟随。
- 提交后静态复核修正：Activity contract 将 default SharedPreferences 初始化断言放回类级字段范围；自定义 prev/next 键重叠时按上游 prev-first 优先级断言 PREVIOUS；WebView key post 的身份 fence 失败也结束 scroll state；Canvas wheel 在滚动前先解绑 TTS follow，避免 no-animation 同步页回调先提交旧 follow 状态。
- 最新任务 554：将固定 Legado 阅读器的自定义上一页/下一页键、PageUp/PageDown/Space、长按重复键策略和鼠标/旋钮滚动接入 Canvas/按需 WebView fallback；Canvas 连续滚动新增受边界/动画状态保护的像素滚动入口。新增纯 JVM key mapping 回归和 Activity/View 接线契约源码；验证未运行，WebView fallback 保留。下一条 555。
# 第二类专属编号 553｜Canvas 进度条按原文坐标精确定位

- 根因：旧进度条虽已接入 Canvas，但仍按测量页起点定位；HTML/source 替换造成源 UTF-16 与布局 UTF-16 不同后，百分比分母和拖动目标会错位，连续滚动只能回到目标页首。
- 修复：进度百分比改用 sourceLayoutMap 的原文长度；拖动时按原文百分比计算 source UTF-16，再经 LegadoPageReaderProgress.layoutPosition 映射到 Canvas 布局坐标并调用 showLayoutPosition。映射不可用时保留 page-offset/page-index fallback。
- 调用链：SeekBar → source length/UTF-16 → sourceLayoutMap → Canvas showLayoutPosition；不改固定上游 TextChapterLayout 的测量页坐标契约。
- 回归：新增 SourceChapterReadAloudHostContractTest 锁定真实 Activity 接线；既有 LegadoPageReaderProgressTest 覆盖 HTML 替换前后坐标映射。
- 状态：仅静态源码复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。WebView fallback 与历史进度迁移保留。

# 第二类专属编号 552｜过期页面回调不得使当前净化注入 ticket 失效

- 日期：2026-12-25；基线 main：b02c1daa63bf3e5aee365234b0d2c30d0d3c5e90；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接任务 551。
- 根因：`WebViewPurificationInjectionLifecycle.begin()` 原先先递增 generation，再判断 `currentUrl != pageUrl`。当旧页面的迟到 onPageFinished 回调到达时，即使它因 URL 不匹配而不应注入，也会先使当前页面尚未完成的 ticket 过期；旧回调随后返回，当前注入完成回调再因 generation 不匹配而被拒绝，临时开启的 JavaScript 可能一直保持开启。
- 修复：先验证 callback page URL 与 WebView 当前 URL 一致，再递增 generation。URL 不匹配的迟到回调现在完全不改变当前 ticket 或 pending JavaScript baseline；有效当前页面（无论是否有注入脚本）仍会推进 generation，旧页面完成回调不能覆盖新页面设置。
- 实际调用链：LegacyReaderWebViewHost WebViewClient → SourceChapterActivity.onLegacyReaderPageFinished → BadcatWebViewPurificationAdapter.onPageFinished → WebViewPurificationInjectionLifecycle.begin/complete → evaluateJavascript completion → 恢复原始 JavaScript 设置。
- 回归源码：新增 JVM 用例，先创建当前页面 ticket，再送入 callback URL 与 current WebView URL 不匹配的旧页面回调，最后断言当前 ticket 仍可完成并恢复最初的 JavaScript=false；既有 stale URL pending baseline 测试保留。
- 固定上游：pinned `TextChapterLayout.kt` 负责 Legado 正文章节/Spanned/页面布局，不拥有 Badcat WebView 页面完成回调或净化 ticket 生命周期；无需修改上游。
- 边界：仅修复净化注入生命周期 generation 的过期回调隔离，不改变广告规则、脚本内容、阅读正文与章节数据；WebView fallback、DOM 进度/书签迁移继续保留，不代表旧阅读器主体已退役。
- 状态：生产生命周期与 JVM 回归、第二类索引、quick-start、418 退役审计同步；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。下一条第二类专属编号 553。

# 第二类专属编号 551｜隔离净化注入异常与阅读位置恢复

- 日期：2026-12-25；基线 main：81bfdf096425a02b1be7afe446dd814a3bfc4311；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接任务 550。
- 根因：旧 WebView 的 onPageFinished 先调用可选的 Badcat AdBlock/AdMark 注入适配器，再处理旧书签、scrollY、DOM paragraph anchor 和 Canvas fallback viewport。适配器在临时开启 JavaScript 后同步调用 evaluateJavascript；若设置或注入同步抛出异常，异常会直接退出 Activity 页面完成回调，后续阅读位置恢复全部被跳过，且临时 JavaScript 状态可能残留。
- 修复：注入适配器为当前 ticket 建立统一 JavaScript 恢复闭包；evaluateJavascript/settings 同步失败时完成当前 ticket、尽力恢复原始 JavaScript 状态并记录警告，不让可选注入异常外溢。Activity 再对整个净化回调增加 Exception 隔离和诊断，确保净化协调器自身异常也不会阻断阅读恢复。
- 实际调用链：LegacyReaderWebViewHost WebViewClient → SourceBookActivity.onLegacyReaderPageFinished → BadcatWebViewPurificationAdapter → WebViewPurificationInjectionLifecycle → JS 注入/恢复；失败后仍继续 pending bookmark/scroll/DOM anchor/Canvas viewport 恢复。
- 固定上游：pinned TextChapterLayout.kt 只消费章节模型并发布 TextPage/TextLine 布局，不包含 Badcat WebView/AdBlock 注入职责；本项是 Badcat 阅读 fallback 与第四类可选净化适配器之间的故障隔离，不修改上游。
- 回归源码：新增 lifecycle ticket 在同步注入失败后恢复原始 JavaScript 状态的 JVM 回归；扩展 Activity contract，锁定净化异常 catch 必须先于 pending bookmark/scroll 状态消费，并验证 adapter catch 路径执行 ticket completion 与设置恢复。
- 边界：不改变 AdBlock/AdMark 规则或注入内容；注入失败只降级净化，不再让正文空白、丢失旧进度/书签恢复。WebView fallback 与 DOM 迁移仍保留。
- 状态：生产 adapter、Activity 调用链、JVM/Activity 回归源码、第二类索引、quick-start 与 418 退役审计同步；仅静态源码/上游契约审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。下一条第二类专属编号 552。

# 第二类专属编号 550｜校准过期页面完成回调的 fence 顺序断言

- 日期：2026-12-25；基线 main：22f34a3813cf0613903c038ade25485e3d67697b；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接任务 549。
- 根因：Task549 将页面完成测试定位切换到真实 Activity.onLegacyReaderPageFinished 后，最终静态核对发现其中一条旧断言仍要求简化条件 `if (documentVersion == readerDocumentVersion && completed)`。生产回调实际还检查 callback URL 与当前 WebView URL，采用更严格的三重身份 fence；旧断言虽属于迁移前条件，但并不匹配当前生产实现。
- 修复：将该断言改为分别定位 documentVersion、callback URL、当前 WebView URL 和 completed 条件，并锁定其顺序；保留“先 complete generation，再判断是否允许恢复”的现有回归。
- 真实调用链：LegacyReaderWebViewHost WebViewClient → Activity.onLegacyReaderPageFinished → view.post / evaluateJavascript → generation + documentVersion + callback URL + current view URL fence → DOM restore/scroll/persist。
- 上游：固定 Legado TextChapterLayout.kt 负责章节 Spanned/布局语义，不定义 Badcat 的 WebView callback fence；不需改动上游或生产代码。
- 边界：仅修正契约测试与当前生产 fence 一致性，不改变业务行为；WebView fallback 与 DOM 迁移保留。
- 状态：回归源码、第二类索引、quick-start、418 退役审计同步；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。下一条第二类专属编号 551。

# 第二类专属编号 549｜修正 WebView host 迁移后的过期阅读器契约

- 日期：2026-12-25；基线 main：126872c45bec9e270ac1355dceb51162b33e410f；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接任务 548。
- 根因：Task546 将旧 WebView 的创建、安全设置、WebViewClient 与销毁迁入 LegacyReaderWebViewHost，页面完成业务逻辑留在 Activity 的 onLegacyReaderPageFinished；但旧 SourceChapterReadAloudHostContractTest 仍有多处断言 Activity 直接 new WebView、在 Activity onDestroy 直接 stopLoading/destroy、并从 createLegacyReaderWebView 中提取 onPageFinished。多个 substringAfter/subtringBefore 锚点已失效或定位到错误源码区段，导致契约测试与真实生产调用链不一致，可能在下一次执行时错误失败或漏测。
- 修复：创建/挂载契约改为验证 LegacyReaderWebViewHost 构造、dispatchPageFinished 接线、body=host.webView 与 readerContent.addView；销毁契约改为验证 Activity 只调用 host.destroy 且不直接销毁 body；页面完成/书签/视口/旧像素进度回归统一提取 Activity 的 onLegacyReaderPageFinished，并以 applyReaderUiSettings 作为方法边界。同步修正净化回调参数断言为 latestReaderSourceUrl。
- 实际调用链锁定：ensureLegacyReaderDocumentLoaded → createLegacyReaderWebView → LegacyReaderWebViewHost → WebViewClient.dispatchPageFinished → SourceChapterActivity.onLegacyReaderPageFinished → 净化适配器与 chapter/document fence → DOM 恢复/锚点持久化；Activity onDestroy → host.destroy。
- 上游：固定 TextChapterLayout.kt 仍负责 Legado Spanned/章节布局语义，不定义 Badcat WebView host 所有权；本次是 Badcat 内部迁移后的测试契约同步，不需改动固定上游。
- 边界：仅修复回归契约与源码定位，不改生产行为；WebView fallback、DOM 进度/书签迁移和第四类净化回调继续保留，不宣称旧阅读器主体已退役。
- 状态：回归源码、第二类索引、quick-start、418 退役审计同步；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 550。

# 第二类专属编号 548｜销毁前从 View 层级移除兼容 WebView

- 日期：2026-12-25；基线 main：e4b430df7c4a0ab99d0d62c64219d6e012e4ee31；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接任务 547。
- 根因：Task546 将旧 WebView 的创建与销毁交给独立 host，Task547 已关闭销毁后的回调，但 destroy() 仍直接 stopLoading/destroy，未先从 readerContent 父 ViewGroup 移除。Android WebView 官方生命周期契约要求先从 view system 移除再 destroy；未 detach 会留下不正确的 View 层级/Activity 引用清理顺序。
- 修复：host 销毁先关闭回调入口，再容错从当前父 ViewGroup removeView，随后 stopLoading、clearHistory、destroy；每个步骤独立 runCatching，单步失败不阻断后续 native teardown。Activity 仍只调用 host.destroy()，不重复管理 WebView。
- 回归源码：扩展 legacyWebViewHostDropsCallbacksAfterDestroyAndDestroysOnlyOnce，锁定 destroyed → detach → stopLoading → clearHistory → destroy 顺序及幂等门禁。
- 上游/平台契约：此处差异来自 Android WebView 生命周期，而非 Legado 阅读引擎 API；依据 Android Developers WebView.destroy() 与 Manage WebView memory 文档。固定 Legado 上游版本不需改动。
- 边界：仅修复兼容 WebView 的 View/资源销毁顺序；不删除按需 fallback、DOM 进度/书签迁移或第四类净化回调，不宣称旧阅读器主体已退役。
- 状态：生产 host 与现有 Activity 生命周期回归源码、第二类索引、quick-start、418 退役审计同步；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 [skip ci]，未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 549。

# 第二类专属编号 547｜隔离旧 WebView 销毁后的迟到回调

- 日期：2026-12-25；基线 main：c182ed9e4ad05b5cab79f9624db532991dda8592；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接任务 546。
- 根因：任务 546 已把 WebView 所有权和销毁抽离到 host，但 host 在 destroy 后仍会无条件转发触摸、滚动和 WebViewClient 页面完成回调；Activity 对页面完成回调有 finishing/destroyed guard，触摸/滚动处理器没有统一的 host 级终止门禁。销毁后迟到的回调可能继续触碰 Activity 状态、进度持久化或净化适配器。
- 修复：host 增加 volatile destroyed 状态；销毁先幂等地关闭回调入口，再分别容错 stopLoading/destroy；触摸事件在销毁后返回 false，滚动与 page-finished 不再向 Activity 分发。正常运行时的事件与页面完成路径保持不变。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定触摸/滚动/page-finished 回调的销毁门禁、销毁状态先于 WebView 清理，以及重复 destroy 的幂等顺序。
- 边界：仅关闭 host 生命周期结束后的迟到回调，不删除 WebView fallback、DOM 进度/书签迁移或第四类净化回调；不宣称旧阅读器主体已退役。
- 状态：生产代码与源码契约、第二类索引、quick-start、418 退役审计同步；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 [skip ci]，未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 548。

# 第二类专属编号 546｜隔离旧 WebView 兼容宿主生命周期

- 日期：2026-12-25；基线 main：764d8cbf34c9818b0076864e57a9141002fb57db；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接任务 545。
- 目标：在旧阅读器基本能力已接入 Canvas 主路径后，为后续删除旧 WebView renderer 主体建立明确的兼容边界；不能因抽离宿主而删除仍承担旧内容 fallback、DOM 锚点迁移和第四类净化回调的职责。
- 修复：新增 `LegacyReaderWebViewHost`，实际拥有 WebView 实例、触摸/滚动事件转发、WebViewClient page-finished 分发、安全设置（禁用 JS/DOM storage/file/content access/多窗口）及 destroy 生命周期。`SourceChapterActivity.createLegacyReaderWebView()` 仅创建 host、接入业务回调并挂载 view；旧 DOM 页面完成逻辑移为 Activity 的 `onLegacyReaderPageFinished()`，继续使用原有 chapter/document fence、净化和进度/书签迁移链。Activity `onDestroy()` 统一调用 host.destroy()。
- 实际调用链：native CSS/内容不支持或旧位置迁移 → `ensureLegacyReaderDocumentLoaded()` → `createLegacyReaderWebView()` → `LegacyReaderWebViewHost` → WebViewClient → `onLegacyReaderPageFinished()` → 原净化/DOM 恢复/锚点持久化；触摸/滚动事件由 host 转发至 Activity 的阅读状态与进度处理。
- 边界：仅隔离 WebView host 的创建、安全配置、事件和销毁；Activity 仍通过现有 `body` 引用执行受 fence 保护的 DOM 兼容操作，`ReaderCssDocument` HTML fallback 与 WebView fallback 保留。此项不声称旧 WebView renderer 已删除，也不代表高级 CSS/HTML/特殊资源已原生接管。
- 回归源码：扩展 `SourceChapterReadAloudHostContractTest` 锁定 Activity 真实创建/挂载、host 安全设置、事件分发与销毁路径。
- 状态：生产代码、Activity 接线契约、第二类索引、quick-start、418 退役审计同步；仅静态源码审查，测试 NOT RUN。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 `[skip ci]`，未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 547。


# 第二类专属编号 545｜旧版像素进度与书签迁移到 Canvas 源锚点

- 日期：2026-12-25；基线 main：418195203d9885be2bf23b2e1a3e5b157d84ddae；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接任务 544。
- 根因：旧 WebView 版本可能只持久化章节 `scrollY`，没有 `_viewport_item`；Canvas 只消费 native source UTF-16、native page 或可解析段落 ID，因此首次切换到 Canvas 时会从第 0 页开始，丢失旧阅读位置。旧像素书签在 `jumpToChapterBookmark()` 的无段落 ID 分支还直接 `scrollTo`，没有走原书签 key 的锚点回写。
- 修复：新增 `LegacyReaderPositionMigration.requiresDomAnchorMigration()`，仅当旧 scrollY 大于 0 且缺少 source position、native page、可解析段落锚点时触发一次性迁移；先按需加载旧 WebView，按旧 scrollY 恢复视口（pending state 未就绪时再从原章节位置 key 读取），再通过共享 `persistReaderViewport()` 将段落 ID/offset 写入章节位置 key。成功回写后以 chapter URL + documentVersion fence 清除迁移状态并重试 Canvas；若没有可用段落锚点则继续留在 WebView，不把页面错误归零。旧像素书签无论是否已有段落 ID，统一经过 `restoreLegacyBookmarkInWebView()`，异步恢复后把锚点回写原书签 key。
- 实际调用链：`renderChapter()` → `restoreCurrentScrollPosition()` → `scheduleNativePageLayout()` → `shouldMigrateLegacyScrollPosition()` → `ensureLegacyReaderDocumentLoaded()` → `onPageFinished()` → `saveCurrentScrollPosition(onViewportPersisted)` → `persistReaderViewport()` → retry `scheduleNativePageLayout()` → Canvas sourceLayoutMap；书签链 `jumpToChapterBookmark()` → `restoreLegacyBookmarkInWebView()` → DOM paragraph restore/scrollY fallback → 原 bookmark key 的 `persistReaderViewport()`。
- 数据与生命周期：不改旧 key 的意义或用户数据；迁移判断同时尊重已有 native source position、native page 和仍可解析的 paragraph ID。旧文档 callback 必须匹配 chapter URL/documentVersion；切章或重排版的旧回调不能把锚点写进新章节。只有成功捕获段落锚点才重新尝试 Canvas；失败保持旧 WebView 可读。
- 回归源码：新增 `LegacyReaderPositionMigrationTest` 覆盖 pixel-only、已有 source/native-page/paragraph anchor 与零 scrollY；扩展 `SourceChapterReadAloudHostContractTest` 锁定真实 Activity 调用链、DOM 锚点写回后重试 Canvas、以及像素书签统一走原 key 迁移。
- 边界：此修复仅补齐旧 scrollY-only 阅读进度/书签的渐进迁移，不宣称 DOM 依赖已全部移除；WebView 仍作为旧数据迁移和不支持内容的独立按需兼容路径保留。测试 NOT RUN。
- 状态：生产代码、纯 JVM 回归、Activity 接线契约、quick-start、418 退役审计同步；仅静态源码/固定上游审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 `[skip ci]`，未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 546。


- 日期：2026-12-25；基线 main：6bcc8ecfde5dfdb2c0a2612f14c7e1e960481e0a；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接任务 543。
- 根因：SourceChapterActivity.loadInitial() 在网络目录刷新失败时回退到 Room 持久化目录，但始终按 chapter.index 升序构建 persistedCatalog；正常 engine.chapters(sourceId, bookUrl, reverseBookToc) 则遵守书籍 reverseToc 配置。开启倒序目录的书籍离线打开时，章节顺序因此与在线目录相反，上一章/下一章及朗读章节导航会走错方向。
- 修复：新增生产使用的 ReaderChapterCatalogOrder.inReadingOrder()：先按稳定 chapter.index 升序排序、排除 isVolume 卷标题，再按 reverseBookToc 反转；loadInitial() 的持久化目录 fallback 直接使用该结果，确保目录展示、currentIndex、ReadAloudReaderSession 和章节预取共享同一阅读顺序。
- 实际调用链：loadInitial() → persistedBook.getReverseToc() → persistedCatalog → ReaderChapterCatalogOrder.inReadingOrder() → engine.chapters() 失败时包装为 EngineResult.Success(persistedCatalog) → chapters/currentIndex/readAloudSession → 上一章/下一章及朗读导航。
- 固定上游：ReadingEngine.chapters(sourceId, bookUrl, reverseBookToc) 的契约明确要求使用书籍级 TOC 顺序偏好；本地 loadInitial() 已将同一 reverseBookToc 传给在线引擎请求，离线 fallback 必须保持同一顺序。未修改上游。
- 回归源码：新增 ReaderChapterCatalogOrderTest，覆盖升序、reverseToc 倒序及卷标题排除；扩展 SourceChapterReadAloudHostContractTest，锁定 loadInitial() 的持久化 fallback 使用 reverseBookToc 并继续进入失败回退分支。
- 边界：仅修复离线持久化目录顺序与书籍 reverseToc 配置不一致；不改变章节 URL/index 身份、持久化数据、进度/书签 key 或在线目录解析。
- 复审更正：曾沿目录行推测阅读器可能把卷标题作为章节导航项；完整追踪后确认 loadInitial() 在赋值 chapters 前已 filterNot { it.isVolume }，且书籍详情页卷标题不可点击，因此该推测不是实际生产缺陷。已移除该防御性导航改动，改为修复上述可复现的离线 reverseToc 不一致。
- 状态：生产回退调用链、纯 JVM 排序回归、Activity 接线契约、第二类索引、quick-start 与 418 退役审计同步；仅静态源码/固定上游审查，测试 NOT RUN。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 [skip ci]，未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 545。

# 第二类专属编号 543｜普通 CSS oblique 字体样式安全回退

- 日期：2026-12-25；基线 main：de35c4c018e908a3ef2cf388ec9057db3a2bed8c；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接任务 542。
- 根因：任务 542 只修复 @font-face 描述符解析；继续追踪正文 CSS 入口发现 `LegadoPageHtmlSpannedParser.parseCssSpanSpec()` 仍将普通样式表/inline CSS 的 `font-style: oblique` 映射为 Boolean italic。CSS oblique 与 italic 是不同的字体匹配样式，oblique angle 也无法由当前 Typeface 桥表达。
- 修复：普通 CSS 的 `font-style` 仅接受 `normal` 和 `italic`；plain oblique 与任意角度 oblique 均拒绝该原生 CSS 投影，触发现有整章 WebView fallback。未改变 normal/italic 和其它 CSS 字体属性。
- 实际调用链：活动 HTML 的 inline style / embedded stylesheet → `normalizeHtmlCss()` → `applyCssRulesToTag()` → `parseCssSpanSpec()` → Spanned StyleSpan → HTML measured columns → Canvas。失败沿既有 `unsupportedReason` 门禁阻止错误 Typeface 进入 Canvas。
- 固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9/app/src/main/java/io/legado/app/ui/book/read/page/provider/TextChapterLayout.kt` 消费 Android Spanned/Typeface 进行正文测量；当前 Typeface italic Boolean 不表达 CSS oblique 的独立匹配/角度语义。未修改上游。
- 回归源码：新增 Android instrumentation 覆盖样式表 normal、inline italic、样式表 plain oblique、样式表 oblique 10deg、inline oblique -12deg；断言 normal/italic 保持原行为，所有 oblique 均 fail-closed。
- 状态：生产代码、Android instrumentation、阅读器索引、quick-start、418 退役审计和 CSS 支持说明同步；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。使用 [skip ci]；WebView fallback 保留；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 544。

# 第二类专属编号 542｜CSS oblique 字体样式不得误映射为 italic

- 日期：2026-12-25；基线 main：6943ff61ec5e306c1663d5ffa23b3ece52b37f81；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：Task541 已限制 @font-face 描述符，但字体样式值解析仍把 `font-style: oblique` 当成 `italic`。CSS oblique 与 italic 是不同的字体匹配样式；原生 Typeface 桥只保存 Boolean italic，无法表达 oblique 斜体角度或区分 oblique face。静默映射会选错字体并改变字形度量。
- 修复：`font-style` 仅接受 normal/italic；plain oblique 以及带角度的 oblique 值均 fail-closed，布局保留旧 WebView fallback。未改变标准 italic、normal、字重匹配或 URL fallback。
- 上游契约：固定 Legado `TextChapterLayout.kt`（`330e606c4d57e08adc056ff8ab7a4132c784da9`）通过 Android Spanned/Typeface 字体样式进入正文测量；Badcat 的 @font-face 预加载是原生额外适配。Android Typeface Boolean italic 无法保留 CSS oblique angle，因此不能将其当作等价 italic。
- 回归源码：新增 JVM 用例覆盖 oblique、oblique 10deg、oblique -12deg 均被拒绝；既有 normal/italic 及字体权重选择用例保留。
- 状态：生产代码、JVM 回归、阅读器索引、quick-start、418 退役审计和 CSS 支持说明已同步；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。使用 `[skip ci]`；WebView fallback 保留；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。

# 第二类专属编号 541｜未实现的 @font-face 描述符必须安全回退

- 日期：2026-12-25；基线 main：bad5d3f12de057f3f98e2e6485b61de3335e6eaa；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：原生 `LegadoPageCssFontResolver.parseFontFaceRules()` 只消费 `font-family/src/font-weight/font-style`，但会静默忽略其它 `@font-face` 描述符。诸如 `unicode-range`、`font-stretch`、`font-feature-settings`、`font-variation-settings`、`size-adjust` 与 ascent/descent override 会改变字体适用字符、字宽或度量；忽略它们会将字体错误应用到整段正文，导致 Canvas 测量/绘制偏离 CSS 语义。
- 修复：建立明确的原生描述符白名单，仅接受 `font-family`、`src`、`font-weight`、`font-style` 和当前预加载模型可忽略时序差异的标准 `font-display` 值；未知或未实现描述符、非法 font-display 值一律返回 unsupported，使布局输入解析失败并沿现有 fail-closed 路径保留 WebView fallback。没有静默丢弃字体匹配条件。
- 实际调用链：`LegadoPageLayoutInputResolver.resolve()` → `LegadoPageCssFontResolver.resolve()` → `parseFontFaceRules()` → 下载/构造 Typeface → `LegadoPageHtmlSpannedParser.normalizeHtmlCss()` 剥离 font-face 并注入 CSS span → HTML measured columns → Canvas。失败返回 null 会阻止错误 Typeface 进入分页，不改变上游 `TextChapterLayout.setTypeHtml()` 的 Spanned 契约。
- 回归源码：保留标准 `font-display: swap` 现有解析用例；新增对 unicode-range、font-stretch、font-feature-settings、font-variation-settings、size-adjust、ascent-override 和非法 font-display 的 fail-closed JVM 回归。
- 状态：生产代码、JVM 回归、阅读器索引、quick-start、418 退役审计和 CSS 支持说明已同步；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。使用 `[skip ci]`；WebView fallback 保留；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。

# 第二类专属编号 540｜防止不匹配的外来结束标签提前退出 SVG/MathML 状态

- 日期：2026-12-25；基线 main：5d16918227519a21d850751ab98ffcd512860a4d；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接 Task539/538/521/418。
- 根因：共享 HTML 资源扫描器以单个 foreignContentDepth 计数追踪 SVG/MathML。遇到 SVG 内不匹配的 `</math>`，或 MathML 内不匹配的 `</svg>`，都会无条件减小计数；随后外来子树中的伪 `base/link/style` 会被误判为活动 HTML 文档资源，污染文档 base、触发 CSS 请求或改变 native stylesheet 顺序。
- 修复：用有序 foreign root 名称栈替代无类型深度计数；只有存在匹配的 `svg/math` 根结束标签时才从该根及其嵌套根退出，未匹配的外来结束标签不改变状态。HTML template 深度、raw-text 跳过和既有资源收集入口保持原有语义。
- 实际调用链：`scanHtmlResourceTags()` → `extractDocumentBaseHref()` / `extractStylesheetHrefs()` / `resolve()` inline stylesheet 收集 / `orderedStylesheets()` → `LegadoPageHtmlSpannedParser.normalizeHtmlCss()` → HTML Spanned → measured columns → Canvas。修复位于共享扫描器状态源，所有消费者一致受益。
- 回归源码：新增 JVM 回归同时覆盖 SVG 内伪 `</math>` 与 MathML 内伪 `</svg>`；断言两种伪 base/link/style 均不进入文档资源，真实 base、inline stylesheet、外部 stylesheet 与原有顺序保持不变。
- 固定上游边界：固定 Legado `TextChapterLayout.setTypeHtml()` 仍通过 `parseAsHtml(HtmlCompat.FROM_HTML_MODE_COMPACT)` 进入 Android Spanned；本修复只收紧 Badcat CSS/资源预处理的 HTML 文档边界，不宣称 SVG/MathML 图形内容原生渲染等价。
- 状态：生产扫描器与 JVM 回归源码已修改；静态审查共享调用链及固定上游入口。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 `[skip ci]`，未改 workflow、不访问服务器、不操作原始 APK/原始数据；WebView fallback 保留。后续由任务 541 承接。

# 第二类专属编号 539｜CSS 结构事实排除 noscript 惰性子树

- 日期：2026-12-25；基线 main：bd20a43ea4943ac9147d3d4dfda2d8e5b19db21c；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接 Task538/537/536/521/418。
- 根因：Task538 的 Jsoup HTML5 结构事实筛选排除了 template 与 SVG/MathML 外来内容，但遗漏了共享资源 tokenizer 已按 scripting-enabled 文档语义排除的 noscript 子树。Jsoup 树中的 noscript 后代若携带 class/id/结构选择器，可能被 CSS native prepass 当作活动 HTML 元素并应用样式，而同一文档资源/图片扫描已将它们视为惰性文本。
- 修复：HTML5 结构事实的活动元素判定统一排除 noscript 子树；noscript 元素自身仍保留在父级结构中，只有其后代不参与 CSS selector 匹配、兄弟计数和 rewrite。
- 实际调用链：normalizeHtmlCss() → shared HTML resource scan → buildCssElementFacts() → active start/end offsets + structural selector facts → CSS matching/rewrite → Html.fromHtml → measured HTML columns → Canvas。修复直接收紧生产 prepass 的 active-tree gate，不增加旁路路径。
- 回归源码：扩展 cssStructuralFactsIgnoreCommentRawTextTemplateAndForeignMarkup，加入 noscript 内带 .target 的伪段落，验证其文本不获得 native CSS span；既有活动元素与其它惰性/外来区域 fixture 保留。
- 上游/语义边界：固定 Legado TextChapterLayout.setTypeHtml() 仍将 HTML 交给 Android HtmlCompat/Spanned；Badcat 的结构预处理采用共享扫描器已确认的 scripting-enabled 活动文档边界。此修复不宣称 TagSoup 与浏览器 DOM 全量等价。
- 状态：生产代码、Android instrumentation 回归源码、第二类索引与 quick-start 已同步；仅静态源码/调用链审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；WebView fallback 保留，不修改 workflow、不访问服务器、不操作原始 APK/原始数据。下一条第二类专属编号 540。

# 第二类专属编号 538｜CSS 结构事实使用 HTML5 活动文档树

- 日期：2026-12-25；基线 main：f025cff04fcff97247d27108bf5f3acd545e2a9c；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接 Task537/536/535/521/418。
- 根因：Task537 将 CSS 属性预检改为共享 tokenizer，但 buildCssElementFacts() 仍用独立的 indexOf('<')/findTagEnd 扫描。注释、raw-text 字符串、template 和 SVG/MathML 中的标签形文本会被计入兄弟数量、同类兄弟数量和 :empty 子节点事实，进而改变 :nth-child、:nth-of-type、:empty 的匹配结果。CSS rewrite pass 也会逐个遇到这些非活动区域中的伪标签。
- 追加闭环：按直接父元素 source offset 重整，并对隐式 html/body 包装导致的结构断层 fail-closed rewrite 的 frame/ancestor/sibling-counter 栈，正确处理省略结束标签造成的隐式闭合（如相邻 li）；回归 fixture 覆盖缺失 </li>。
- 额外闭环：在原始 HTML 上构建 HTML5 结构事实，并按 style/script 剥离区间映射 source offsets，避免 raw-text 删除后将非空 script/style 误判为 :empty。
- 修复：结构事实改由固定依赖 Jsoup 1.23.2 HTML5 parser 在开启 source position tracking 后构建；只为活动 HTML 文档树元素生成 source-offset facts，使用真实元素兄弟集合与子节点语义。同步把 start/end source offsets 接入现有 CSS rewrite pass；不属于活动 HTML 元素的标签形文本按原字符复制，不再进入 CSS 规则匹配、结构计数或 wrapper 改写。
- 实际调用链：normalizeHtmlCss() → Jsoup HTML5 parse/source ranges → CssPrepassFacts（facts + active start/end offsets）→ CSS selector match / sibling counters / wrapper rewrite → Html.fromHtml → measured HTML columns → Canvas reader。没有新增旁路 helper；现有 native CSS prepass 直接消费新的结构事实与活动标签边界。
- 回归源码：新增 Android instrumentation，构造注释、script raw-text、template、SVG 伪 p 元素，再验证真实活动 p 的 :nth-child(2) 仍命中，且 :empty 不被注释中的伪子元素污染。
- 上游对照：固定上游 TextChapterLayout.setTypeHtml() 仍将 HTML 直接交给 parseAsHtml(FROM_HTML_MODE_COMPACT)；Badcat 额外 CSS prepass 必须避免自行将非 DOM 文本计入结构选择器。本次只对齐 HTML5 文档树/源位置边界，不宣称 Android Spanned 与浏览器 DOM 完全等价。
- 边界：template/foreign 子树不进入 native CSS rewrite；原生不支持区域仍由既有 fail-closed 条件与 WebView fallback 兜底。未扩大 CSS selector/property 子集，未删除 WebView fallback。
- 状态：生产 CSS 结构事实与 rewrite token gate、Android instrumentation 回归源码已更新；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；不修改 workflow，不访问服务器，不操作原始 APK/原始数据。下一条第二类专属编号 539。

# 第二类专属编号 537｜CSS 属性存在性预检统一活动 HTML tokenizer

- 日期：2026-12-25；基线 main：`bc864333ef3f0be4b26d08d59005293d95973be7`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 Task536/535/521/418。
- 根因：Task536 已统一 style/script 内容与 CSS 收集边界，但 normalizeHtmlCss 随后仍以全局正则搜索 `style=`、`class=`、`id=`。注释、script 字符串、template、SVG/MathML 中的伪属性仍可误触发 native CSS 预处理，或令本来可原生显示的章节被错误判定为 class-without-embedded-css 并回退 WebView。
- 修复：共享 HTML 扫描器现在为活动 HTML 元素记录 CSS 相关属性；style/script raw-text 元素也保留属性与活动命名空间标记。normalizeHtmlCss 的 inline-style/class/id 检测改为只消费 tokenizer 确认的活动元素属性，不再对整段源文本做全局正则判断。资源标签仍只按既有 name 分派，新增的普通元素 metadata 不会成为 stylesheet/image/base 请求。
- 回归源码：新增 Android instrumentation，注释、script 字符串、template、SVG、MathML 内的 class/id/style 伪属性不得触发 CSS fallback；同时锁定真实活动元素 class 且无内嵌 CSS 时仍返回 `html-class-without-embedded-css`，保留原有 fail-closed 行为。
- 上游对照：固定上游 `TextChapterLayout.setTypeHtml()` 将章节 HTML 直接交给 `parseAsHtml(FROM_HTML_MODE_COMPACT)`；Badcat 的 CSS 预检属于额外 native prepass，必须基于 tokenizer 确认的活动 HTML 元素，而不能把注释或惰性/外来 DOM 中的标签形文本当作实际属性。
- 边界：只修复 CSS 预检的属性存在性判断，不扩大 CSS selector/property 子集，不改变 DOM 渲染语义；WebView fallback 保留。
- 状态：生产扫描器/预检调用链与 instrumentation 回归源码已更新；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；不修改 workflow，不访问服务器，不操作原始 APK/原始数据。下一条第二类专属编号 538。

# 第二类专属编号 536｜统一内嵌 CSS 提取与活动 HTML 文档边界

- 日期：2026-12-25；基线 main：`a25d5922df92f6affb016e967a5a9170318f71bd`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 Task535/521/418。
- 根因：`LegadoPageHtmlSpannedParser.normalizeHtmlCss()` 仍用全局正则扫描/移除 `<style>` 与 `<script>`，与已按 HTML tokenizer 区分注释、raw-text、template、SVG/MathML 外来内容的共享资源扫描器不一致。伪 style 可进入 CSS cascade；全局替换还可能改写脚本字符串或惰性/外来子树。
- 修复：共享 `HtmlResourceTag` 增加原文 raw-text 内容边界及活动文档标记；CSS 仅消费活动 HTML 命名空间、非 template 的 style 与有效 stylesheet link；所有 style/script raw-text 正文按原文 offset 从后向前剥离，避免伪样式文本泄漏且不改写注释/属性中的标签形文本。扫描语法无法确认时 fail-closed，保留 WebView fallback。
- 回归源码：新增 Android instrumentation，先声明有效蓝色样式，再在注释、script 字符串、template、SVG 中放置冲突红色伪 style；断言活动正文只应用蓝色、脚本文本不泄漏。
- 上游对照：固定上游 `TextChapterLayout.setTypeHtml()` 将 HTML 交给 `parseAsHtml(FROM_HTML_MODE_COMPACT)` 后测量；Badcat 额外做 CSS 提取、资源预取与 source-map 处理，因此前置扫描必须共享同一活动 HTML 边界，不能用正则扩大上游文档资源集合。
- 边界：只修复内嵌 CSS 资源识别/剥离边界，不代表 template/foreign DOM 的全部渲染等价，也不代表 CSS/HTML 全量兼容；WebView fallback 保留。
- 状态：生产代码与 instrumentation 回归源码已更新；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；不修改 workflow，不访问服务器，不操作原始 APK/原始数据。下一条第二类专属编号 537。

# 第二类专属编号 535｜修复原生 CSS text-decoration:none 覆盖与不支持值回退

- 日期：2026-12-24；基线 main：`22ec7b17b6f5258658007b377576e8254a2a5856`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 Task534/418。
- 根因：native CSS projection 的属性白名单接受任意 `text-decoration` 值，但 Spanned parser 仅识别 underline/line-through；合法 `none` 会被静默忽略，而原生未实现的 `overline` 也可能通过 projection。另当 CSS 为同一 HTML 元素设置 underline/line-through 时，原 TagSoup 的 `<u>/<s>/<strike>` span 未被覆盖，可能叠加成错误样式。
- 修复：`ReaderCssDocument.renderNativeRules()` 只接受原生实际可绘制的唯一 token：`none`、`underline`、`line-through` 及后两者组合；当时 `overline`、重复 token、`none` 混合组合 fail-closed；后续任务581已将 overline longhand 接入 Canvas，非法重复/none 混用仍保留 WebView fallback。Spanned parser 将 `none` 作为显式装饰覆盖；CSS 装饰覆盖时只移除同一精确文本范围内 TagSoup 产生的装饰 span，再添加最终 underline/strike span，祖先范围更大的装饰 span 不被删除。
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
- 状态：只新增 Android instrumentation 回归源码并静态检查变更；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 535。

# 第二类专属编号 533｜全屏图片预览保留 alt 原文与 NBSP URL

- 日期：2026-12-24；基线 main：`93a34f98940784185f4fd3cf86099e7d580f6985`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 Task532/511/510。
- 根因：Task511 已把 ImageColumn.altText 接入兼容预览与直接预览的 PhotoView.contentDescription，但 ReaderImagePreview 仍用 `imageDescription.trim()`，会在最后一跳破坏 Task532 已统一保留的 alt 原文（含首尾空格/纯空格）。同一入口的 `url.isBlank()` 也把合法输入数据中的 NBSP 当成空 URL，与 Task532 的 HTML URL 边界相冲突。
- 修复：PhotoView 描述只对真正空字符串/缺失 alt 使用旧回退，非空 alt 原文逐字进入 contentDescription；图片 URL 入口只拒绝空字符串，不把 NBSP 当作 Unicode 空白过滤。没有改写 URL、Glide source owner、sourceId、预览生命周期或评论图片调用。
- 实际调用链：活动 HTML/普通正文 img → canonical src 与原始 alt → measured ImageColumn → SourceChapterActivity 两条章节图片预览回调 → ReaderImagePreview.show(url, sourceId, imageDescription) → URL empty guard / PhotoView.contentDescription / Glide.load(url)。固定上游 TextChapterLayout.setTypeHtml() 以 ImageSpan.source 作为图片来源并沿 ImageProvider 加载；本修复只闭合 Badcat 预览入口的字符串边界，不改变上游图片请求 owner。
- 回归源码：扩展 ReaderImagePreviewContractTest，锁定 imageDescription 不再 trim、URL 只检查 isEmpty、拒绝 url.isBlank 回退；原有两条章节图片回调都传入 column.altText 的数量断言保留。
- 边界：仅修复第二类全屏图片预览的 alt/URL 字符串边界；不宣称 HTML/DOM/CSS 或旧阅读器完整等价，不删除 WebView fallback。
- 状态：生产代码、contract 与项目索引已同步并静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 534。

# 第二类专属编号 532｜统一 HTML 图片 URL 预处理与 alt 原文保留

- 日期：2026-12-24；基线 main：`fbb378c69b3bf798e419cdf6713cf30afeea3826`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 Task531/530/529/528/515/418。
- 根因：Task531 为 HTML5 属性解码统一 ImageSpan source 后，仍沿用 Kotlin `trim()/isBlank()` 处理图片 URL 与 alt。Unicode trim 会把 NBSP 等 URL 数据误删；同时 alt 是描述文本，不应去掉用户写入的首尾空格。残留点分布在图片预取、alt occurrence key、ImageSpan 规范化、source-layout map、普通文本图片计划、HTML measured column 与 TalkBack 描述，可能导致图片尺寸 key/source-map/Canvas identity 分叉或 alt 被改写。
- 修复：在共享 HTML 属性 resolver 增加 URL 输入规范化，只剥除首尾 U+0000–U+0020，保留 NBSP；图片预取、alt source key、ImageSpan source 与 source-layout map 共用该规范值。普通文本中的 img 计划也从共享 HTML 属性解析器取首个 src 并应用同一 URL 规则。URL 有效性改用非空判断，不再把 NBSP-only 值当作空白。alt 完全保留已解码原文（包括空格）；仅真正空字符串/缺失 alt 使用“图片”回退，TalkBack inline/standalone 路径一致。
- 实际调用链：HTML attribute tokenizer/Jsoup attribute-context decode → `normalizeHtmlUrlAttribute` → `collectImageSources`/ImageProvider prefetch、`collectImageAltTexts` → TagSoup ImageSpan occurrence normalization/Drawable bounds → `createSourceLayoutMap` → `LegadoPageHtmlLayoutProducer`/Canvas ImageColumn → ReaderView/TalkBack labels。普通 TEXT img 的 planner 与预取/alt 也复用相同 src 语义。
- 回归源码：新增 Android parser instrumentation 覆盖首尾 TAB/CR/LF/SPACE 被剥除、NBSP 保留、ImageSpan source/Drawable 尺寸/source map 与 alt 空格一致；新增 HTML layout producer instrumentation 覆盖规范 src、NBSP key、尺寸与原始 alt 进入 Canvas；新增 accessibility JVM 回归覆盖带空格及纯空格 alt 不被裁剪/替换。ReaderView source contract 同步。
- 边界：只统一图片 URL 输入边界与 alt 原文保留；不代表完整 HTML tokenizer/DOM/CSS 等价，不改变 Legado 图片请求 owner/URL-option 语义，不删除 WebView fallback。
- 状态：生产调用链与回归源码已修改并静态审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 533。

# 第二类专属编号 531｜统一 Android ImageGetter/ImageSpan 与 HTML5 图片资源身份

- 日期：2026-12-24；基线 main：a0bf99bcd381eee39f8ef47814bece125100c0bf；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；承接 Task530/529/528/515/418。
- 根因：Task530 统一了 Badcat 自有属性消费者，但 Android Html.fromHtml 仍由平台 TagSoup/HTMLSchema 解析；其 ImageGetter 回调参数同时被 ImageSpan.source 保存，平台实体表不保证覆盖 Jsoup 已支持的全部 HTML5 命名引用。于是资源预取 key、ImageGetter 尺寸查找、ImageSpan source、source-layout map 与 alt occurrence key 仍可能分叉。固定上游 TextChapterLayout.setTypeHtml() 同样直接使用 Android HTML-to-Spanned 路径，因此这是 Badcat 额外预扫描/Canvas source-map 层必须闭合的边界。
- 修复：Html.ImageGetter 只创建有界占位 Drawable；TagSoup 生成 Spanned 后，按活动文档共享 tokenizer 的 img occurrence 顺序核对 ImageSpan 数量，并将每个 ImageSpan 重建为共享属性 tokenizer 解码后的规范 src。随后按同一规范 src 从已预取 imageSizes 重新设置 Drawable bounds。createSourceLayoutMap 的 img src 比较同步 trim，与预取/alt key 保持一致。若 TagSoup ImageSpan occurrence 与活动 HTML img occurrence 数量不一致、或存在空/缺失 src，则不猜测映射，返回明确 html-image-source-mismatch 并保留 WebView fallback。
- 实际闭环：活动章节 HTML → shared HTML scanner/Jsoup attribute-context decode → collectImageSources/ImageProvider 尺寸预取及 collectImageAltTexts → Android Html.fromHtml/TagSoup → canonical ImageSpan source + Drawable bounds → source-layout map → HTML layout producer occurrence alt → Canvas ImageColumn。没有对已解码值做第二次实体解码；&amp;sol; 保留为字面 &sol;，不会被错误变成 /。
- 回归源码：Android parser instrumentation 覆盖 &sol; 与 &amp;sol; 的 ImageSpan source、预取尺寸 Drawable bounds、source map 和 alt key；HTML layout producer instrumentation 断言规范 source、尺寸和 alt 最终进入 Canvas ImageColumn。NOT RUN。
- 边界：只闭合 HTML 图片属性解码在 Android Spanned/Canvas 管线中的身份一致性；TagSoup 与浏览器 DOM 对 template/noscript/foreign content 的整体差异、SVG/字体/其它特殊资源、完整 HTML/CSS 等价仍未宣称完成。发生 occurrence 不一致时继续 fail-closed。旧 WebView fallback 保留。
- 状态：生产代码与 Android instrumentation 回归源码静态审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。使用 [skip ci]；未改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 532。

# 第二类专属编号 530｜统一原生 HTML 属性语义与 CSS/锚点读取

- 日期：2026-12-24；基线 main `b21539d2e9417fa025f463ca594f80f5a6e17da7`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读：AGENTS 第二类迁移路线、五大类边界、第二类索引与 Task529/528/525/524/418；第三类索引/CI 摘要及第三类任务 507；固定上游 `TextChapterLayout.setTypeHtml` 与 Badcat HTML Spanned/Canvas source-map 生产路径。
- 根因：Task529 只统一图片尺寸预取与 alt 队列；HTML Spanned parser 仍保留独立正则属性读取和局部 Android 实体 decoder。CSS 选择器元素属性、style 合并、图片 source→ImageSpan 映射、id/name 锚点仍可能与资源 tokenizer 的 ASCII whitespace、完整命名/数字引用解码、首个重复属性语义不一致；CSS class 和 `~=` token matching 也未严格遵循 HTML ASCII whitespace。
- 修复：资源 resolver 暴露同一份 `parseHtmlAttributes` 与 ASCII 空白 token splitter；Spanned parser 的 CSS 属性、inline style、图片 source map、fragment id/name 全部改用共享解析器，移除局部 regex/二次实体解码；CSS class 与 `~=` 匹配复用 HTML ASCII whitespace tokenization。
- 真实链路：HTML tag → shared parseAttributes/Jsoup attribute-context decoder → CSS prepass/cascade + style declarations + img ImageSpan source mapping + anchorSourceOffsets → LegadoPageHtmlLayoutProducer source map → Canvas measured columns / fragment navigation。没有新增旁路 helper；现有生产消费者全部接入。
- 回归源码：Android parser instrumentation 新增 HTML5 `&sol;`、重复属性 first-wins、CSS 属性选择器与 fragment id 解码，以及 NBSP 不拆分 class/word token 的回归；原 Task529 src/alt regression 保留。
- 上游差异：固定上游 `TextChapterLayout.setTypeHtml` 直接经 Android HTML-to-Spanned 路径生成 ImageSpan；Badcat 为 CSS/source anchor/图片预取增加了预扫描和 source map。此次使这些额外解析路径遵守同一 HTML 属性契约，不改上游正文分块或资源请求 owner。
- 边界：未声称 Android Html.fromHtml 对全部 HTML5 character references 与 Jsoup tokenizer 完全一致；本任务统一 Badcat 自有属性消费者。SVG/字体/特殊资源、HTML tokenizer 全量规范、DOM injection/AdMark 和全阅读器等价仍未闭合。WebView fallback 保留。
- 状态：生产调用链静态复核并新增 instrumentation 源码；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。使用 `[skip ci]`，不修改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 531。

# 第二类专属编号 529｜图片资源与 alt 复用同一份 HTML 属性解码结果

- 日期：2026-12-24；基线 main `7b2426380603ab36866e50749e096f62bd9ea432`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：第二类旧阅读器迁移顺序与 WebView fallback 退役门槛、Task528/525/524/515/418；原生图片尺寸预取、ImageGetter 与 ImageColumn/TalkBack 的生产调用链。
- 根因：Task528 已让图片扫描复用活动文档 tokenizer，但提取 src/alt 时又对 openingTag 使用另一套正则属性读取和 Android 局部实体 decoder。该路径与共享 HTML tokenizer 的完整 attribute-context 字符引用解码、首个重复属性语义不一致；例如 `&sol;` 等完整命名引用可能令预取 key、alt side-channel key 与实际 HTML 属性值发生偏差。
- 修复：`HtmlResourceTag` 现在同时携带 tokenizer 已解析的属性 Map；图片尺寸预取和 alt occurrence 收集直接消费这份首个重复属性优先、Jsoup attribute-context 完整解码的结果，不再二次正则读取/局部解码。CSS/base/link 原有消费者不变。
- 实际调用链：活动 HTML img → 共享 tokenizer + parseAttributes → decoded src → `collectImageSources` → `LegadoPageLayoutInputResolver.resolve` → `ImageProvider.getImageSize`；同一 attributes Map 的 decoded src/alt → `collectImageAltTexts` → HTML Spanned parser → ImageColumn.altText → Canvas/TalkBack。重复 src 仍按文档出现顺序保留 occurrence。
- 回归源码：Android parser instrumentation 覆盖 `&sol;`、数字实体、`&amp;`、相同解码 src 的 occurrence 合并及重复 src 属性 first-wins；原 Task528 活动文档边界 fixture 保留。
- 迁移边界：只统一图片属性解码/重复属性语义；不代表 SVG/字体/特殊资源、DOM injection/AdMark 或完整 CSS/HTML 等价。WebView fallback 保留。
- 状态：生产调用链与回归源码静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。使用 `[skip ci]`；不修改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 530。

# 第二类专属编号 528｜统一原生 HTML 图片资源与 alt 提取的活动文档边界

- 日期：2026-12-24；基线 main `c8460acbd0a86571d658bf66346e7caee2af07b0`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：原生 HTML 图片尺寸预取 `collectImageSources()` 与图片 alt occurrence 收集 `collectImageAltTexts()` 各自使用简化标签扫描，仅跳过注释和 script/style。template、JavaScript-enabled noscript、SVG/MathML foreign content 中的伪 img 会被当作活动正文图片；尤其同 src 的伪 img 会插入 alt occurrence 队列，导致后续真实图片错配无障碍描述。
- 修复：将 stylesheet resolver 已有的有界 HTML tokenizer 暴露为同包共享扫描入口，并将活动 HTML img 纳入其资源记录；图片源预取和 alt occurrence 收集统一消费同一批活动 img。注释、script/style/其它 raw-text、noscript、template、SVG/MathML 外来内容及 plaintext 之后的伪图片均不会进入图片请求/alt 队列。
- 实际调用链：章节 HTML → `collectImageSources` → `LegadoPageLayoutInputResolver.resolve` → `ImageProvider.getImageSize`；同一 HTML → `collectImageAltTexts` → HTML Spanned parser → measured ImageColumn.altText → Canvas/TalkBack。重复 src 的真实图片仍按活动文档出现顺序保留独立 alt 槽位。
- 回归源码：Android parser instrumentation 新增混合注释/script/style/template/noscript/SVG/MathML 与重复 src fixture，断言只有活动 HTML img 触发预取且 alt occurrence 顺序不被惰性/外来节点污染。NOT RUN。
- 上游/迁移边界：固定上游 WebViewPool 的 JavaScript-enabled HTML 上下文确认 noscript 应按 raw-text 处理；此修复复用本地 CSS 资源 scanner 的同一 HTML tokenizer，不改变 Legado ImageProvider 请求/缓存 owner、尺寸测量、HTML parser 输出或 WebView fallback。
- 状态：生产调用链与 instrumentation 回归源码静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。使用 `[skip ci]`；不修改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 529。

# 第二类专属编号 527｜按 HTML 首个 base[href] 语义处理空 href

- 日期：2026-12-24；基线 main `f29117d96c840cc39410a4348f8a46d9e0d3b51a`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：`AGENTS.md` 第二类旧阅读器迁移路线、五大类边界、Task526/525/524/418、外部 stylesheet resolver 生产调用链，以及固定上游 WebView 配置与章节 HTML 呈现上下文。
- 根因：`extractDocumentBaseHref()` 以前跳过空白 `href`，寻找“第一个非空 base URL”。HTML 语义是第一个带 `href` 属性的 `<base>` 生效；空字符串/仅 C0 空白的 URL reference 解析回当前文档 URL，后续 `<base href>` 不能接管。旧实现因此可能把后续 CDN base 错当成当前文档 base，导致 CSS/字体等相对资源请求到错误主机。
- 修复：扫描到第一个具有 `href` 属性的 base 元素即停止；按 HTML URL 输入边界仅去除首尾 C0 控制字符/空格，保留空字符串作为有效 reference。没有 `href` 属性的 base 元素仍跳过。空 reference 沿现有生产链传入 `AnalyzeUrl(mUrl, baseUrl = chapterBaseUrl)`，由既有 URL resolver 解析回章节文档 URL。
- 实际调用链：`LegadoPageLayoutInputResolver.resolve()` 调用 `LegadoPageExternalStylesheetResolver.resolve()`；后者从章节 HTML 取 base href，将其与 `chapterBaseUrl` 交给 `AnalyzeUrl`，再用解析后的 base URL 请求相对 stylesheet。此次修复不新增旁路，不改变请求 owner、认证头或 CSS 顺序。
- 回归源码：原 first-nonblank 用例更名为 first-href 属性用例；新增空字符串 href、boolean href、实体解码后仅含 C0 空白的 href 均阻止后续 base 接管。原“无 href 属性的 base 不阻断后续有效 base”覆盖保留。
- 迁移边界：只修复 HTML base URL 选择语义；不代表 CSS/HTML 全量等价，不迁移 AdMark/DOM injection，不删除 WebView fallback。
- 状态：生产代码与 JVM 回归源码已修改；静态调用链复核完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 `[skip ci]`，不改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 528。

# 第二类专属编号 526｜CSS media 查询仅按 CSS ASCII 空白修剪

- 日期：2026-12-24；基线 main `793e47de266e91d11bd365c9ce4b3ed44df49058`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：第二类迁移路线、Task525/524/418、`LegadoPageExternalStylesheetResolver.classifyScreenMedia()` 及 WebView/CSS media 解析语义。
- 根因：media classifier 在进入 tokenizer 前用 Kotlin `trim()` / `isBlank()` 处理字符串；这些 API 会把 NBSP 等 Unicode 空白当作空白，但 CSS whitespace token 仅包含 TAB/LF/FF/CR/SPACE。属性值 `media=" screen"` 因此被错误修剪成 `screen` 并直接进入原生 CSS，而浏览器 CSS media tokenizer 不会把 NBSP 当作空格。
- 修复：新增按既有 ASCII whitespace predicate 实现的 `trimCssWhitespace()`；classifier 外层输入和逗号分支只移除 CSS ASCII whitespace，空查询检测改为 trim 后是否为空。复杂/非法条件仍 fail-closed。
- 实际调用链：link `media`、inline `style media`、CSS `@import` 和 `@media` 均复用 `classifyScreenMedia()`；修复统一覆盖外部资源过滤、inline style 与 CSS parser。
- 回归源码：新增 JVM 回归覆盖前导/尾随 NBSP 必须保持 UNSUPPORTED、ASCII TAB/SPACE/LF 仍正常识别，以及 NBSP media link 在资源提取时 fail-closed。
- 迁移边界：只修正 CSS media token 的空白边界，不代表 CSS/HTML 全量等价；WebView fallback 保留。
- 状态：生产代码与 JVM 回归源码已修改并静态审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 `[skip ci]`，不改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 527。

# 第二类专属编号 525｜HTML 属性值完整解码字符引用

- 日期：2026-12-24；基线 main `2fb2524242619ea01915628f2f6024a36e5f5347`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：第二类迁移路线、五大类边界、Task524/523/418、外部 stylesheet resolver 生产调用链，以及项目现有 Jsoup 1.23.2 依赖。已核对 Jsoup 1.23.2 的 `Parser.unescapeEntities(String, boolean)` API。
- 根因：旧 `decodeHtmlAttribute()` 只手工替换 amp/quot/apos/lt/gt 五种写法，漏掉十进制/十六进制数字引用及其它命名引用；且它只用于 href/base，rel/media 属性未解码。浏览器会在 HTML 属性解析阶段解码字符引用，因此实体编码的 rel token、media 条件、base URL 和 stylesheet href 可能与旧 WebView 实际文档语义不一致。
- 修复：统一 HTML 属性 tokenizer 在读取首个属性值时调用现有 Jsoup `Parser.unescapeEntities(value, true)`，按 attribute context 解码完整 HTML 命名/数字字符引用；href/base 不再进行第二次局部替换，删除不完整的五实体 decoder。未新增依赖，复用 app 已固定的 Jsoup 1.23.2。
- 实际调用链：`parseAttributes()` 是 base href、stylesheet href、rel token、link/style media 和 disabled 判断的唯一属性入口；所有下游消费者现在拿到同一份已解码属性值，CSS 请求与 ordered stylesheet 顺序一致。
- 回归源码：新增 JVM 回归覆盖十六进制数字 href、命名 `&sol;`、数字编码 rel token、编码空格形成 alternate token，以及数字编码 base URL。
- 迁移边界：只补齐 HTML 资源属性字符引用解码，不代表 CSS/HTML 全量等价；AdMark/DOM injection、特殊资源与真实书源/API28/35 验收仍未闭合，WebView fallback 保留。
- 状态：生产代码与 JVM 回归源码已修改；Jsoup API 在 1.23.2 上游源码已核对；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 `[skip ci]`，不改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 526。

# 第二类专属编号 524｜HTML 属性解析遵循 ASCII token 与首个重复属性

- 日期：2026-12-24；基线 main `dd583a7705458c9ce20471a25d35e86c66302f20`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：`AGENTS.md` 第二类旧阅读器迁移路线与 WebView fallback 门槛、五大类边界、`02-READER-INDEX.md`、quick-start、Task523/522/418，以及固定上游 `WebViewPool.kt` 的 JS-enabled WebView 配置。
- 根因：Task523 只修正了 disabled 专用扫描器；通用 `parseAttributes()` 仍用 Unicode 正则 `\s` 切分属性和值，并用 `associate` 让后出现的重复属性覆盖首个属性。这会把 NBSP 错当成 HTML 属性分隔符、错误拆分 `rel` token/伪造 `media` 属性，并违背 HTML duplicate-attribute first-wins 语义。旧 `hasHtmlAttribute()` 还把属性名中的斜杠误作属性边界，可能把 `data/disabled` 错判为独立 `disabled`。
- 修复：以统一的有界属性 tokenizer 解析所有资源标签属性：仅 TAB/LF/FF/CR/SPACE 是 HTML 空白；未加引号值保留 NBSP 与斜杠；属性名允许斜杠；重复属性保留第一次出现；boolean 属性与有值属性统一进入同一 Map。disabled 检查复用该解析结果；`rel` token 列表同样只按 HTML ASCII whitespace 分隔。
- 实际调用链：`extractDocumentBaseHref()`、`extractStylesheetHrefs()`、`isStylesheetLink()`、`resolve()` inline-style media 读取和 `orderedStylesheets()` 全部复用同一 `parseAttributes()`；CSS 请求过滤与最终样式顺序不再有独立属性语义。
- 回归源码：新增 JVM 回归覆盖 NBSP 未加引号值、NBSP 不分隔 rel token、首个重复 rel/href 生效，以及属性名中的斜杠不产生伪 disabled；原 Task522/523 的 disabled 边界继续由原测试覆盖。
- 迁移边界：只闭合 HTML 资源标签属性解析的一组 tokenizer 差异；不代表 HTML/CSS 全量等价，不迁移 DOM injection/AdMark，不删除 WebView fallback。
- 状态：生产代码与 JVM 回归源码已修改并静态审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 `[skip ci]`，不改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 525。

# 第二类专属编号 523｜按 HTML ASCII 空白识别 disabled 属性边界

- 日期：2026-12-24；基线 main：`3056620c5cfaa71619d2f8328ef4a416a4bea543`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task522 的属性名扫描仍以 Unicode `isWhitespace()` 判断 HTML token 边界；NBSP 等非 ASCII 空格在未加引号的属性值中是普通字符，可能被错误拆成 `disabled` 属性并屏蔽真实 CSS。
- 修复：共享属性扫描改用 HTML ASCII whitespace（TAB/LF/FF/CR/SPACE）；保留 ASCII 空白分隔的真实 boolean disabled 语义。
- 回归：JVM 测试覆盖 NBSP 位于未加引号 title 值内部时保留 stylesheet，以及 TAB 分隔真实 disabled 时排除 stylesheet；同时锁定 link predicate 与 CSS href extraction 一致。
- 状态：静态源码与回归源码审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；`[skip ci]`，WebView fallback 保留。下一条第二类专属编号 524。

# 第二类专属编号 522｜按 HTML 属性名精确识别 disabled

- 日期：2026-12-24；基线 main `99b6b3889c00a92212b0e7d09918ced25bff5866`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：stylesheet link 的 disabled 检查在完整 opening tag 上做子串正则，误把 data-disabled/aria-disabled 或其它属性文本当作真正 disabled boolean attribute，漏掉合法 CSS。
- 修复：新增按 HTML 属性 token 边界扫描的 hasHtmlAttribute；boolean disabled 与 disabled="false"（属性存在即禁用）均正确识别，近似属性名和值文本不影响 link。
- 实际接线：extractStylesheetHrefs 的 CSS 请求过滤与 isStylesheetLink 的 ordered stylesheet 过滤共用精确属性检测；新增 JVM 回归覆盖两条路径。
- 状态：静态源码/回归源码审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；`[skip ci]`，WebView fallback 保留。下一条第二类专属编号 523。

# 第二类专属编号 521｜隔离 SVG/MathML 外来内容中的伪文档 CSS 资源

- 日期：2026-12-24；基线 main `bd342c7bf8348b37b786e0501269d93b1e0b1ba1`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：HTML scanner 虽跟踪 SVG/MathML foreignContentDepth，但 base/link/style 收集只检查 templateDepth，外来命名空间同名元素被误认成 HTML 文档资源，可能污染 base URL、CSS 请求和样式顺序。
- 修复：style 仍跳过 raw-text 内容，但只从非 foreign/non-template 活动 HTML 树收集；base/link 同样要求 foreignContentDepth 与 templateDepth 均为零。
- 实际接线：共享 scanner 同时服务 document base、stylesheet href、inline style resolve 和 ordered stylesheet；新增 JVM 回归覆盖 SVG/MathML 伪资源及外层真实资源顺序。
- 状态：静态源码/固定上游与回归源码复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；`[skip ci]`，WebView fallback 保留。下一条第二类专属编号 522。

# 第二类专属编号 520｜修正 HTML raw-text 结束标签与属性引号边界

- 日期：2026-12-24；基线 main `8366cfbc7759b03c62da5cf557c1ec186893603f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：raw-text 结束标签正则不识别带属性/solidus 的 appropriate end tag；HTML 属性引号扫描错误把反斜杠视为转义，可能吞并后续资源标签。
- 修复：按完整元素名及 HTML ASCII whitespace/solidus/`>` 边界识别 raw-text 结束标签，quoted `>` 留在属性值内；HTML 属性引号不再受反斜杠转义影响。
- 回归源码：新增 JVM 测试覆盖相似前缀/非法空格/非 ASCII 空白伪结束标签、带 quoted-`>` 属性的结束标签，以及反斜杠属性值后的真实 stylesheet。
- 状态：仅静态实现/回归源码复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；`[skip ci]`，WebView fallback 保留。下一条第二类专属编号 521。

# 第二类专属编号 519｜忽略 noscript raw-text 中的伪 CSS 资源

- 日期：2026-12-24；基线 main `59451b30beeafcdcc3d727cdd311d782ad6f0f79`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：AGENTS.md 第二类迁移路线、五大类边界、第二类索引、quick-start、Task518、Task418 退役审计、固定上游 pin，以及 WebView/章节 CSS 资源扫描实际调用链。
- 根因：Task516–518 的 HTML resource scanner 已跳过 script/style/textarea/title/xmp/iframe/noembed/noframes 等 raw-text 元素，但漏掉 noscript。项目 WebView 池启用 JavaScript；在 scripting-enabled HTML tokenizer 模式下，noscript 内容按 raw text 处理。其内部看似真实的 base/link/style 不应被 scanner 当成当前文档资源。
- 修复：将 noscript 纳入与其他 raw-text 元素相同的结束标签扫描与跳过分支；不解析其中的 base/link/style，也不把其中 style 内容注入原生 CSS 顺序。
- 回归源码：新增 JVM 测试覆盖 noscript 内伪 base/link/style 全部忽略，以及其后的真实 base、inline style、stylesheet link 仍被提取并保持顺序。
- 上游/迁移边界：本修复依据 HTML scripting-enabled tokenizer 语义与项目 WebView JavaScript enabled 实际设置；仅收窄错误资源识别，不宣称完整 HTML/CSS 等价，不改变 Legado CSS selector/media/请求契约。
- 验证边界：仅静态源码与回归源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；WebView fallback 保留，不修改 workflow、不访问服务器、不操作原始 APK/数据。

# 第二类专属编号 518｜HTML template 惰性内容不参与文档 CSS 资源扫描

- 日期：2026-12-24；基线 main `09da09d723dd1037fc23ccda7765b2c113a025c1`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：AGENTS.md 第二类迁移路线、五大类边界、第二类索引、quick-start、Task517、Task418 退役审计、固定上游 pin 与当前 resolver。
- 根因：HTML `template` 元素的内容保存在惰性 template contents 中，不作为当前文档树的活动节点；其中的 `base`、stylesheet `link` 和 `style` 不应参与当前文档的 base URL 选择、CSS 请求或样式顺序。Task516/517 scanner 未跟踪 template 边界，会把嵌套模板里的资源标记误认为活动文档资源。
- 修复：scanner 增加 HTML template nesting depth；模板内部不收集 base/link/style，嵌套 template 正确计数；仍沿用 comment/raw-text 跳过逻辑，避免 script/style 等内容里的伪 closing template 提前结束模板范围。模板外资源扫描保持原顺序。
- 回归源码：新增 JVM 测试覆盖外层与嵌套 template 的伪 base/link/style 全部忽略，以及模板后的真实 base、inline style、stylesheet link 仍被提取并保持文档顺序。
- 上游/迁移边界：仅修复活动文档资源发现的惰性 DOM 边界；不改变 Legado CSS 语义、selector、media、请求上下文或分页模型，不代表完整 HTML/CSS 等价。
- 验证边界：仅静态源码与回归源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；WebView fallback 保留，不修改 workflow、不访问服务器、不操作原始 APK/数据。

# 第二类专属编号 517｜HTML plaintext 元素终止后续资源扫描

- 日期：2026-12-24；基线 main `babb71c6c73f70daa282ad1b461eeaddce221c1a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：复核 AGENTS.md 第二类迁移路线、五大类边界、第二类索引、quick-start、Task516、Task418 退役审计、固定上游 pin 与当前外部 CSS resolver。
- 根因：Task516 的 scanner 已跳过 script/style/textarea/title 等有结束标签的 raw-text 元素，但 HTML 的 `plaintext` 元素会让 tokenizer 从其起点直到文档 EOF 都按文本处理，不存在匹配的结束标签。旧 scanner 仍会继续搜索其后的 `<base>`、`<link>`、`<style>` 字符串，将正文文本误认成真实资源。
- 修复：确认处于 HTML 内容时，遇到真实 `<plaintext>` opening tag 即终止当前文档资源扫描；对 SVG/MathML 外来内容中的同名标签不擅自套用 HTML EOF 语义，而是 fail-closed。注释、属性、script/raw-text 中的伪标签仍由既有边界逻辑忽略。
- 回归源码：新增 JVM 测试覆盖 plaintext 前真实 base/link/style 保留、plaintext 后伪资源忽略、最终 orderedStylesheets 顺序，以及 SVG 外来内容中的 plaintext 形标签触发 fail-closed。
- 上游/迁移边界：只修复外部 CSS 资源发现的 HTML tokenizer EOF 边界；不改变 Legado CSS 声明、selector、media、请求上下文或分页模型，不代表 HTML/CSS 全量等价。
- 验证边界：仅静态源码与回归源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；WebView fallback 保留，不修改 workflow、不访问服务器、不操作原始 APK/数据。

# 第二类专属编号 516｜HTML CSS 资源提取忽略注释与脚本文本

- 日期：2026-12-24；基线 main 29c83b4770db5eacc6d981e3623a8ba53ae6b181；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 必读依据：复核 AGENTS.md 第二类迁移路线、五大类边界、第二类索引、quick-start、Task515、Task418 退役审计，以及固定上游 HTML/章节呈现契约。
- 根因：LegadoPageExternalStylesheetResolver 用全局正则提取 <base>、<link>、<style>。HTML 注释、script 字符串及 raw-text 元素中的标签形文本会被误认成真实资源，可能选择伪 base URL、请求不存在/非正文 CSS，或让无关样式参与 native CSS 判定；orderedStylesheets 也会重复消费这些伪标签。
- 修复：新增有界 HTML resource tag scanner，按引号边界读取 opening tag，跳过 HTML comments、script/style 及 textarea/title 等 raw-text 内容，只收集真实 base/link/style；缺失注释结束符、未闭合资源 raw-text 或不完整 tag 继续 fail-closed。base href、stylesheet href、inline style 解析及最终文档顺序统一复用该扫描结果。
- 回归源码：新增 JVM 测试覆盖注释内 base/link/style、script 字符串内标签文本、真实资源保留及 ordered stylesheet 仅返回真实文档资源。
- 上游/迁移边界：不改变 Legado CSS 声明、selector、media、请求上下文或分页模型；只修正 Badcat 外部 CSS 资源发现时的 HTML token 边界。减少伪资源导致的错误请求/fallback，不代表 CSS/HTML 全量等价。
- 验证边界：仅静态复核实现与回归源码；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 [skip ci]；WebView fallback 保留，不修改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 517。

# 第二类专属编号 515｜HTML 同 URL 图片保留各自 alt 文本

- 日期：2026-12-24；基线 main `00d3b101ff07d454dcd568adbbdc1e1b9d14860e`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：复核第二类必读路线、Task514、Task418 退役审计、HTML parser/producer 与固定上游 `TextChapterLayout.setTypeHtml()` 的 ImageSpan 逐个遍历语义。上游按每个 ImageSpan 的 source/章节位置生成独立 ImageColumn；Badcat 的 alt side-channel 必须保留 HTML 图片出现次数，不能只按 URL 合并语义。
- 根因：`LegadoPageHtmlSpannedParser.collectImageAltTexts()` 以 decoded img[src] 为 Map key，`putIfAbsent` 只保存同一 URL 的第一个 alt；`LegadoPageHtmlLayoutProducer` 再用 `parsed.imageAltTexts[source]` 给每个 ImageColumn 赋值。同一 HTML 中重复使用同一图片 URL、但 alt 不同的图片会全部读出第一张图片的描述；缺失 alt 的重复项也会因未占用序号而错位。
- 修复：将 side-channel 改为 `Map<String, List<String?>>`，按每个 source 的 HTML 出现顺序保存 alt（缺失/空白 alt 也保留 null 槽位）；producer 对每个 ImageSpan 按 source 维护 occurrence index，inline 与 standalone ImageColumn 都消费对应 occurrence 的 alt。图片尺寸、source URL、缓存和布局不变。
- 回归源码：Android parser test 覆盖相同 src 的多次出现、不同 alt、entity decode 与缺失 alt slot；HTML layout instrumentation 覆盖三张相同 src 的图片最终各自得到 First/Second/null；reader contract 锁定 parser 的 occurrence list 与 producer 消费索引。NOT RUN。
- 上游边界：pinned `TextChapterLayout.setTypeHtml()` 对每个 ImageSpan 按其 span position/source 单独建列；本任务只修复 Badcat HTML alt 元数据 side-channel 的 occurrence identity，不改 Legado HTML/分页模型。
- 迁移边界：关闭同 URL 重复 HTML 图片 alt 被合并的问题；不代表 HTML/CSS 全量等价、真实 TalkBack/OEM 或 WebView 全量退役。WebView fallback 保留。
- 验证边界：仅静态生产调用链、固定上游源码和回归源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；不改 workflow、不访问服务器、不操作原始 APK/数据、不改写验证结果。下一条第二类专属编号 516。

# 第二类专属编号 514｜修复正文图片朗读占位符及多图片 UTF-16 偏移

- 日期：2026-12-24；基线 main `f7096c7274a2045a1ef51533c1b39c2ac8ffbcd2`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读与上游依据：复核 AGENTS.md、第二类必读路线、五大类边界、第二类索引、quick-start、Task513、Task418 退役审计及固定上游 `TextChapterLayout.kt` / `ChapterProvider.kt`。上游 ChapterProvider 明确将图片占位符 `袮` 替换为 `祢`，评论按钮使用 `꧁`；HTML ImageSpan 使用 object-replacement placeholder。
- 根因一：Task512 的 `LegadoPageAccessibilityLineText.IMAGE_PLACEHOLDERS` 只包含 `袮`、`꧁` 和 U+FFFC；普通 TEXT 正文在实际生产布局前已按 pinned upstream 语义把 `袮` 规范化为 `祢`，因此 Canvas 主 View 仍可能把内部 `祢` 字符朗读出来。Task512 原测试使用未规范化的 `袮`，没有覆盖生产中的实际字符。
- 根因二：图片 alt 替换按 chapter offset 升序直接修改 String；较早图片 alt 展开为多个 UTF-16 单元后，会移动后续 placeholder 的字符串下标，导致同一行后续图片无法命中或替换错误。
- 修复：识别原始 `袮`、上游规范化后的 `祢`、评论 `꧁` 和 HTML U+FFFC；保留图片列表的章节顺序用于空文本 fallback，实际字符串替换按反向 offset 执行，避免较早 alt 扩展改变后续原始坐标。Activity/ReaderView 的生产调用链不变。
- 回归源码：更新 JVM helper tests，覆盖 emoji 前缀下 UTF-16 offset、多张 inline 图片、alt trim、替换长度扩展、评论占位符、HTML object replacement、原始/规范化字符和缺失 alt fallback；扩展 reader contract 锁定 reverse-offset 生产实现及 ReaderView 实际调用。
- 上游边界：只适配 pinned ChapterProvider 的既有占位符规范化语义，不改变 Legado 正文/分页/图片列模型或图片请求行为。
- 迁移边界：关闭 Canvas 主 View 正文可访问描述中普通 TEXT 图片规范化占位符遗漏及多图片坐标替换问题；不代表真实 TalkBack/OEM、CSS/HTML、DOM injection/AdMark 或旧 WebView 全量等价。WebView fallback 保留。
- 验证边界：仅静态生产调用链、固定上游源码和回归源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；不改 workflow、不访问服务器、不操作原始 APK/数据、不改写验证结果。下一条第二类专属编号 515。

# 第二类专属编号 513｜修正图片预览 contract 字符串插值并锁定双回调

- 日期：2026-12-24；基线 main `ad09a78509ae5acc9a0b65c72ef11024aec3b989`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task511 新增的 `ReaderImagePreviewContractTest` 用普通 Kotlin 字符串匹配生产源码中的字面 `$it`，但测试自身未转义美元符号，Kotlin 会将其解析为模板变量并产生 unresolved reference，导致该回归源码不能编译。另一个断言只检查调用字符串存在，未锁定两个章节预览回调都传入 alt。
- 修复：将匹配字符串中的美元符号转义为字面量 `\$it`；用计数断言确认 `onImageClick` 与 `onImagePreview` 两个章节图片预览调用都传递 `column.altText`，而评论图片预览仍使用原三参数调用。
- 回归源码：修正 `ReaderImagePreviewContractTest` 的 Kotlin 字符串模板错误，并新增两处调用数量断言。NOT RUN。
- 验证边界：这是静态发现并修复的测试源码编译缺陷；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；WebView fallback 保留。
- 下一条第二类专属编号 514。

# 第二类专属编号 512｜阅读器整体无障碍描述朗读图片 alt

- 日期：2026-12-24；基线 main `169ed445287e5ceb846780d7a5ac05a47871f86b`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task510/511 已将图片 alt 传入虚拟节点与全屏预览，但 Canvas 主 View 的 `updateAccessibilityDescription()` 仍只读取 `line.text`，图片 placeholder 被作为内部占位字符朗读；独立图片行则统一降级为“图片”。因此 TalkBack 聚焦阅读器主体时，仍听不到图片替代文本。
- 修复：新增生产实际调用的 `LegadoPageAccessibilityLineText`，按 measured image column 的 chapter UTF-16 offset，将 inline `袮` / review `꧁` / HTML object-replacement placeholder 替换为 alt；standalone image line 直接输出 alt；缺少 alt 时保留“图片”回退。ReaderView 的页面描述生成改用该 helper，按钮标签合并逻辑保持不变。
- 调用链：measured TextLine.text + ImageColumn(chapterStart, altText) → AccessibilityLineText → spokenLines → LegadoPageAccessibilityDescription → View.contentDescription。
- 回归源码：新增 JVM helper 测试覆盖 inline UTF-16 位置替换、standalone alt、缺失 alt fallback 和普通文本不变；扩展 reader contract 锁定 ReaderView 的实际调用。NOT RUN。
- 上游边界：固定上游 TextChapterLayout 以 UTF-16 chapterPosition 发布 measured line/column；该任务只把已有 ImageColumn metadata 转成 Android accessibility spoken text，不改上游排版/分页坐标。
- 边界：补齐 Canvas 主 View 描述中的图片 alt，不改变独立虚拟图片节点及预览弹窗路径；不代表真实 TalkBack/OEM、CSS/HTML、DOM injection/AdMark 或旧 WebView 全量等价。WebView fallback 保留。
- 验证边界：仅静态生产调用链/回归源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；不修改 workflow、不访问服务器、不操作原始 APK/数据、不改写验证结果。下一条第二类专属编号 513。

# 第二类专属编号 511｜图片预览弹窗保留正文 alt 无障碍描述

- 日期：2026-12-24；基线 main `4e27ecac7e72d73f63d7df950532c42cce8fb4be`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task510 已把普通正文图片 alt 贯通到 Canvas ImageColumn 和 TalkBack 虚拟节点，但用户点击图片打开全屏 PhotoView 时，`ReaderImagePreview` 仍固定设置“章节图片预览，点击关闭”，丢失了刚刚恢复的图片语义。
- 修复：为 `ReaderImagePreview.show` 增加可选 `imageDescription` 参数；章节图片的兼容预览和直接预览回调均传入 `column.altText`，PhotoView 在有非空 alt 时播报“章节图片预览：{alt}，点击关闭”，无 alt 时保留原默认描述。评论图片调用不传参数，行为不变。
- 实际调用链：正文 img alt → ImageReference → measured ImageColumn.altText → SourceChapterActivity onImageClick/onImagePreview → ReaderImagePreview.show(imageDescription) → PhotoView.contentDescription。
- 回归源码：新增 `ReaderImagePreviewContractTest`，锁定可选参数、空白 alt fallback、描述拼接和两条章节图片预览回调传参；NOT RUN。
- 边界：只补全屏图片预览中的可访问描述，不改变图片 URL、来源请求上下文、Glide 生命周期或点击模式；不代表旧 WebView 无障碍/CSS/资源全量等价。WebView fallback 保留。
- 验证边界：仅静态生产调用链与 contract 源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；不改 workflow、不访问服务器、不操作原始 APK/数据、不改写验证结果。下一条第二类专属编号 512。

# 第二类专属编号 510｜普通正文图片 alt 文本贯通 Canvas 与 TalkBack

- 日期：2026-12-24；基线 main `a62a8ba94ba467dbfac8fd5ae20115de2cd64ea5`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：HTML `usehtml` 图片已通过 Spanned parser 将 alt 保存到 ImageColumn，TalkBack 节点也会读取 `column.altText`；但普通 TEXT 正文图片由 `LegadoPageChapterContentPlan.ImageReference` 捕获后，`LegadoPageChapterBodyLayoutProducer` 在 inline placeholder 与 standalone image 两条路径都没有保留 alt，导致这类图片无障碍节点仍退化成通用“图片”。
- 修复：ImageReference 从原始 `<img>` 标签复用 `LegadoPageHtmlSpannedParser.collectImageAltTexts()` 捕获已解码 alt；inline placeholder 映射和 standalone image producer 都将该 alt 写入 `LegadoPageImageColumn`。不改图片尺寸/URL option/点击脚本或布局坐标。
- 实际调用链：普通正文块 → ChapterContentPlan ImageReference(tag/alt) → ImageOptionsParser → ChapterBodyLayoutProducer（inline/standalone）→ measured ImageColumn.altText → AccessibilityNodeProvider 节点 label。HTML usehtml 路径保持既有实现。
- 回归源码：planner JVM contract 覆盖普通正文 img alt 捕获；Android producer instrumentation 覆盖 inline alt 实体解码与 standalone alt 传播；reader contract 锁定两条 producer 传播路径接入最终 TalkBack label。NOT RUN。
- 迁移边界：关闭普通正文图片 alt 在原生 Canvas/TalkBack 路径丢失的问题；不代表图片资源、DOM 注入、AdMark/净化、其它无障碍树行为或旧 WebView 全量等价。WebView fallback 保留。
- 验证边界：仅静态生产链与回归源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；不修改 workflow、不访问服务器、不操作原始 APK/数据、不改写验证结果。下一条第二类专属编号 511。

# 第二类专属编号 509｜TalkBack 语义点击不再等待第二次物理点击

- 日期：2026-12-24；基线 main `b614410a8c915632fb2520fef725d6fd74d93f1c`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task508 为避免伪报成功，让双击模式首个 ACTION_CLICK 返回 false；但 TalkBack 已通过自己的双击手势产生一次语义 ACTION_CLICK，不会像物理触摸一样必然再发送第二个 ACTION_CLICK。因此 mode 4 在无障碍操作下可能永远无法执行脚本。并且把无障碍动作送进物理 tap debounce 状态，会让随后触摸误被识别为同一双击。
- 修复：在同一 `LegadoPageImageClickPolicy` 增加 `decideAccessibility`：继续遵守用户选定的模式与脚本可用性，但把 ACTION_CLICK 视为已完成的语义激活；mode 4 有脚本即 DISPATCH，无脚本 IGNORE。该入口不读写物理触摸的 lastClickTime/doubleClick；物理触摸仍使用原有 300ms 防抖和双击首击消费逻辑。Task508 的真实 callback 判定继续生效。
- 调用链：TalkBack ACTION_CLICK → `decideAccessibility(clickImgWay)` → 真实预览/脚本 callback → 成功时 TYPE_VIEW_CLICKED；物理 MotionEvent → `decide(clickImgWay, nowMs)` → 原始双击/防抖状态 → 触摸消费与回调。
- 回归源码：扩展 `LegadoPageImageClickPolicyTest` 覆盖五种模式、mode 4 单次语义激活、缺失脚本忽略及无障碍操作不污染物理双击窗口；扩展 reader contract 锁定 TalkBack 使用 semantic policy、触摸仍使用计时 policy。
- 上游/平台语义：固定上游 `ContentTextView.click()` 的 mode 4 处理的是物理触摸序列；Android `AccessibilityNodeProvider.ACTION_CLICK` 是辅助技术发出的语义动作，TalkBack 的双击手势在进入 Provider 前已转换为单次 click。两者共用偏好模式，但不应共用物理手势计时状态。
- 验证边界：仅静态生产调用链/回归源码/固定上游及 Android accessibility action 语义复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 510。

# 第二类专属编号 508｜图片无障碍点击只在真实回调执行后报告成功

- 日期：2026-12-24；基线 main `1f825570997f37c1f80c5375986b6d2a0da6fe10`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task506 已让 ACTION_CLICK 检查图片分派结果，但共享分派器在 PREVIEW/DISPATCH 分支对 nullable `onImagePreview` / `onImageClick` 安全调用后仍无条件返回 true；此外双击模式首击的 CONSUME 被 TalkBack 当成已完成点击，尽管尚未触发预览或脚本。触摸与无障碍复用同一布尔值，未区分“物理触摸被消费”与“无障碍动作已执行”。
- 修复：抽取生产实际调用的 `LegadoPageImageClickDispatch`，PREVIEW/DISPATCH 仅在对应 callback 存在并实际执行后返回 true；缺失 callback 和 IGNORE 均返回 false。物理触摸仍将双击首击 CONSUME 视为已处理，防止落入页面翻页；TalkBack 对同一 CONSUME 返回 false，不发送伪造的 `TYPE_VIEW_CLICKED`。
- 调用链：触摸/TalkBack → 同一 `LegadoPageImageClickPolicy` → `LegadoPageImageClickDispatch` → 对应预览/脚本 callback → ACTION_CLICK 仅在实际动作完成时发送 clicked event；物理触摸单独保留 first-tap consume。
- 回归源码：新增 `LegadoPageImageClickDispatchTest`，覆盖 preview/script handler 缺失、handler 实际调用、物理触摸与无障碍 first-tap consume 区分、IGNORE 不执行回调；扩展 `LegadoPageReaderViewContractTest` 锁定触摸/无障碍接线与 nullable callback 结果。
- 上游对照：固定上游 `ContentTextView.click()` 用 `handled` 区分真实图片处理与双击首击的物理消费；Canvas 保留物理触摸的消费语义，同时遵循 Android ACTION_CLICK 的语义动作结果，避免向 TalkBack 报告尚未发生的预览/脚本动作。未改变 `clickImgWay` 规则、300ms 防抖或 callback 内容。
- 验证边界：仅静态生产调用链/回归源码/固定上游语义复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 509。

# 第二类专属编号 507｜同步阅读器交互迁移审计与项目清单

- 日期：2026-12-24；基线 main `74ad8ce3c14dfedeeae0eb3bc846d1b8b730a721`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 同步范围：将 Task504 外部链接确认、Task505 TalkBack 图片点击策略复用、Task506 无障碍点击结果语义补入旧阅读器退役审计 `02-READER-418.md`，并在 `project-completion-checklist.md` 增加实现范围记录。
- 边界：只同步实现事实，不修改验证结果段落，不把源码审查或测试源码存在描述成验证通过；具体未运行项仍以各任务登记为准。WebView fallback 保留。
- 下一条第二类专属编号 508。

# 第二类专属编号 506｜无障碍忽略图片操作不再伪报点击成功

- 日期：2026-12-24；基线 main `1491df462dbbcad66ef97574822daafd755e9f27`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task505 已让 TalkBack 图片节点复用 `clickImgWay`，但虚拟节点 `ACTION_CLICK` 仍无条件返回 true 并发送 `TYPE_VIEW_CLICKED`。当用户选择禁用图片点击，或双击模式第二击因无 click 脚本应忽略时，无实际动作却被无障碍层报告为点击成功。
- 修复：`dispatchAccessibilityTargetClick` 返回实际分派结果；图片沿用共享策略布尔值，链接/按钮/评论仅在存在对应回调并执行后返回 true。虚拟节点只有分派成功才发送 `TYPE_VIEW_CLICKED` 并返回 true；被配置忽略的图片点击不再产生虚假的成功事件。
- 调用链：TalkBack ACTION_CLICK → 目标分派 → 图片点击策略 → 真实回调/忽略结果 → 成功时发送 TYPE_VIEW_CLICKED。
- 回归源码：新增 `talkBackDoesNotReportAnIgnoredImageActionAsClicked`，检查 ACTION_CLICK 先判定分派结果、忽略路径不发送 clicked event、图片仍经过统一策略。
- 验证边界：仅静态生产调用链/回归源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 507。

# 第二类专属编号 505｜TalkBack 图片点击复用原生图片点击模式

- 日期：2026-12-24；基线 main `859b88caec9d9e5b183b2f9f6a064ea3e6182489`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Canvas 触摸点击已通过 `LegadoPageImageClickPolicy` 处理 `clickImgWay`，但虚拟无障碍节点的 `ACTION_CLICK` 直接按“有 click 脚本就执行、没有就预览”分派，绕过用户在阅读设置中选择的预览/兼容/禁用/双击/默认模式。TalkBack 点击与屏幕触摸因此出现行为分叉。
- 修复：新增共享 `dispatchImageClick` 分派入口。触摸路径将既有防抖结果交给共享分派器；TalkBack 图片节点调用同一策略入口，按当前 `AppConfig.clickImgWay` 与同一双击/防抖状态决定预览、脚本分发、消费首击或忽略。非图片触摸仍推进上游全局双击计时窗口，不改变其既有行为。
- 调用链：阅读设置 `clickImgWay` → AppConfig → `LegadoPageImageClickPolicy` → 触摸/TalkBack 共用 `dispatchImageClick` → 图片预览或书源 click 脚本回调。
- 回归源码：新增 `talkBackImageClicksUseTheSameConfiguredImageClickPolicyAsTouch`，锁定无障碍分派调用策略入口、五种 Decision 分支、AppConfig 偏好读取及触摸路径复用相同分派器。测试源码已补，NOT RUN。
- 上游对照：pinned `ContentTextView.click()` 的图片行为由同一 `AppConfig.clickImgWay` 决定；原生 Canvas 的 TalkBack 是同一可访问图片目标，不应另设行为语义。该修复不改点击计时阈值、图片 URL 解析、Activity 回调和书源脚本执行。
- 验证边界：仅静态生产调用链/回归源码/固定上游语义复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 506。

# 第二类专属编号 504｜外部正文链接复用上游打开确认流程

- 日期：2026-12-24；基线 main `19657a96800eccef6798d500c8eabfc0ca681ee5`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Canvas 已将相对链接解析为安全的 HTTP(S) 目标，并优先处理同文档锚点/目录章节跳转；但剩余外部链接直接启动 `ACTION_VIEW`，绕过固定上游 `ContentTextView.click()` 使用的 `OpenUrlConfirmActivity`。用户无法在打开外部站点前确认目标，行为与旧阅读器不同，也削弱了书源正文链接的安全提示。
- 修复：外部链接分支改为启动仓库现有 `SourceOpenUrlConfirmActivity`，通过上游兼容 extra `uri` 传入已解析的 HTTP(S) URL。该 Activity 已负责 URL scheme/host 校验、展示目标地址和用户确认；用户确认后才执行 ACTION_VIEW。目录内章节跳转与同文档 fragment 定位保持原样。
- 调用链：Canvas link hit-test/TalkBack click → `onLinkClick` → `LegadoPageLinkTargetResolver` → 同文档锚点/目录章节优先；外部目标 → `SourceOpenUrlConfirmActivity(uri)` → `SourceExternalUrlPolicy` → 用户确认 → `ACTION_VIEW`。
- 回归源码：更新 `LegadoPageReaderLayoutCoordinatorContractTest.canvasExternalLinksUseThePinnedUserConfirmationGate`，检查内部导航仍优先、外部链接必须走确认 Activity，且回调不再直接构造 ACTION_VIEW；同时锁定确认 Activity 消费 `uri` 并在正向按钮后打开。
- 上游对照：固定上游 `ContentTextView.click()` 对 HTML link 使用 `OpenUrlConfirmActivity(uri)`；此修复在 Badcat 适配层复用现有兼容确认 Activity，不改变链接 URL 解析或 fragment 语义。
- 验证边界：仅静态生产调用链/回归源码/固定上游语义复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 505。

# 第二类专属编号 503｜将图片点击模式接入阅读设置持久化入口

- 日期：2026-12-24；基线 main `c3e803f4c89a66c4c50e544d18db1cba368bdca7`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task501 已恢复 Canvas 对 `clickImgWay` 的读取和行为分支，但仓库当前的 `ReaderSettingsActivity` 没有该偏好入口；用户无法从现有阅读设置页面选择原版图片点击模式，形成“运行时读取已接线、设置闭环未接通”的缺口。
- 修复：在现有阅读设置卡片增加“图片点击方式”选择项，提供默认脚本、点击预览、兼容、禁用、双击脚本五种模式；使用 AndroidX 默认 SharedPreferences 写入既有 `clickImgWay` key，与 AppConfig/Canvas 使用同一存储，不新增平行配置。
- 调用链：ReaderSettingsActivity 选项 → PreferenceManager default SharedPreferences[`clickImgWay`] → AppConfig.clickImgWay → LegadoPageImageClickPolicy → Canvas 图片预览/书源脚本分发。
- 回归源码：新增 `ReaderSettingsActivityContractTest`，检查设置项存在、五种选项完整、持久化 key 与 AppConfig/Canvas 消费 key 一致。测试源码已补，NOT RUN。
- 边界：本任务只补阅读设置入口与持久化闭环，不更改阅读器主界面布局、原始 APK/数据或其它阅读设置。仅静态源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；WebView fallback 保留。下一条第二类专属编号 504。

# 第二类专属编号 502｜双击图片无 click 脚本时恢复上游页面点击回退

- 日期：2026-12-24；基线 main `a746864613f58752c8c5e3b6830c529458e88367`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task501 的双击策略正确消费首击，但第二击在图片没有 click 脚本时也返回 CONSUME。固定上游 `ContentTextView.click()` 只在双击且 click 脚本非空时把 `handled` 置为 true；脚本为空时第二击应返回未处理，让原阅读器页面点击/翻页区域逻辑继续接管。
- 修复：双击模式第二击仅在存在 click 脚本时派发；没有脚本时返回 IGNORE，交还既有页面点击处理。首击仍消费，避免第一次点击提前翻页。
- 回归源码：新增 `doubleTapWithoutClickScriptFallsThroughOnSecondTap`，覆盖首击消费、第二击无脚本回退；原有双击脚本派发测试继续覆盖有脚本分支。测试源码已补，NOT RUN。
- 上游对照：逐段比对 pinned `ContentTextView.click()` 中模式 4 的 `doubleClick` 分支与 `handled` 默认值；该修复只校正 Canvas 的事件消费结果，不改变双击计时、脚本调用或其它模式。
- 验证边界：仅静态源码/回归源码/固定上游语义复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 503。

# 第二类专属编号 501｜迁移固定上游图片点击模式与双击/防抖语义

- 日期：2026-12-24；基线 main `ed7217e1ed706839d098f519bac4c6e1617b85d2`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：第二类先迁移旧 Badcat 阅读器真实能力，再建设可扩展多阅读器平台，最后开发各阅读器 UI。本任务只迁移原生 Canvas 图片点击行为，不提前建设平台，不删除 WebView fallback。
- 根因：Canvas 的 `hitTest()` 对每次图片点击都直接调用 Activity 的 `onImageClick`，Activity 又总是执行图片 click 脚本或打开预览。固定上游 `ContentTextView.click()` 实际按 `AppConfig.clickImgWay` 分支：模式 1 预览；模式 2 兼容回调且 300ms 防抖；模式 3 禁用；模式 4 首击消费、双击才执行 click 脚本；默认模式只执行 click 脚本并防抖。原生 Canvas 丢失这些用户偏好语义，导致禁用/双击模式失效、普通点击重复执行脚本及默认模式错误弹预览。
- 修复：AppConfig 从既有 `PreferKey.clickImgWay` 默认偏好读取模式；新增独立的 `LegadoPageImageClickPolicy` 状态机，保留上游 300ms 窗口与双击交替状态，并在所有内容点击时更新窗口；Canvas 图片 hit-test 按决策分别预览、派发 click callback、消费或交还页面点击。Activity 将图片预览和 click 脚本分成两个真实回调：预览模式不会误执行书源脚本；兼容模式没有脚本时仍可走预览 fallback；默认/双击模式仅按上游条件执行脚本。
- 调用链：Canvas ACTION_UP → measured column hitTest → AppConfig.clickImgWay → image click policy → `onImagePreview` 或 `onImageClick` → Activity 图片预览 / Rhino click script。TalkBack 虚拟图片节点继续提供直接可访问操作，不要求双击手势。
- 上游对照：逐段核对 pinned `ContentTextView.click()` 的 `clickImgWay` 分支和 `lastClickTime/doubleClick` 计算；不改上游、不改图片加载/缓存所有权、不改书源资源请求。
- 回归源码：新增纯 JVM `LegadoPageImageClickPolicyTest` 覆盖四种显式模式、默认脚本模式、300ms 边界、防抖、非图片点击对双击窗口的影响；扩展 Canvas contract 锁定 preference → policy → 分离回调的生产接线。测试源码已补，NOT RUN。
- 验证边界：仅完成静态源码/调用链/固定上游对照；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留；本任务不代表原生阅读器等价或退役门槛完成。下一条第二类专属编号 502。

# 第二类专属编号 500｜无障碍连续滚动预检复用真实翻页目标计算

- 日期：2026-12-24；基线 main `ca7bd2db7c077279ef3a7af26e7f42b687755aa7`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task499 连续滚动预检只用 maxOffset 判断可移动性，但实际翻页还按可见行/图片样式、clamp 与 fallback page offset 算目标；预检可能通过而真实翻页无位移，提前解绑 TTS follow。
- 修复：抽取 `scrollPageTargetOffset(next)`，真实连续滚动翻页与无障碍预检共用同一目标计算；若 clamp 与 fallback 都不能产生至少 0.5px 位移则返回 null，不会提前解绑跟随。离散翻页继续使用真实页列表边界。
- 回归源码：更新连续滚动预检 contract，覆盖共用目标算法、clamp 和 fallback；同步修正单页超高连续滚动 contract，避免用离散 pageCount 条件误判。静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；`[skip ci]`，WebView fallback 保留。下一条 501。

# 第二类专属编号 499｜无障碍翻页先解绑朗读跟随再触发同步进度回调

- 日期：2026-12-24；基线 main `e1a60df2dbe7648cfeb5137aed7b44e739058504`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task498 在 `nextPage()/previousPage()` 返回后才调用用户导航回调；但 Activity 的 `onPageChanged` 会同步更新进度并刷新朗读会话快照，无动画翻页可在翻页方法返回前派发该回调，导致 TTS follow 解绑晚于新进度提交。
- 修复：无障碍翻页先按实际章节/页数据、翻页动画/滚动忙碌状态、viewport 与可见页条件预检；仅预检通过后先解绑 TTS follow/清理旧高亮，再执行 next/previous。忙碌或边界状态不解绑，忙碌期间也不暴露可执行无障碍动作。
- 回归源码：更新 reader contract，锁定 preflight → Activity detach → page change 的顺序及关键 readiness guards；静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；`[skip ci]`，WebView fallback 保留。下一条 500。

# 第二类专属编号 498｜TalkBack 翻页同步执行用户导航与朗读跟随解绑

- 日期：2026-12-24；基线 main `57db8b9e04e2d9ba90733d9e71c7c34c3ef9ebd3`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：第二类先完成旧 Badcat 阅读器真实功能迁移，再建设多阅读器平台，最后开发各阅读器 UI。本任务修复 Canvas 无障碍翻页与既有用户导航状态链不一致，不提前建设多阅读器平台，不删除 WebView fallback。
- 根因：Canvas 的触摸翻页在识别为用户手动导航时调用 `onUserPageNavigation`；Activity 对该回调的实际处理包括 `readerScrollState.beginUserScroll()`、`ReadAloud.detachReadAloudFollow()`、清理 Canvas 朗读高亮和滚动状态。TalkBack/其它 Android 无障碍服务通过根节点 `ACTION_SCROLL_FORWARD/BACKWARD` 直接调用 `nextPage()/previousPage()`，绕过该回调。于是无障碍用户翻页后，TTS 仍可能保持跟随并在下一次进度回调时把阅读器拉回朗读位置；同时旧高亮未按触摸导航路径清理。
- 修复：新增 `performAccessibilityPageNavigation(forward)`，统一执行 next/previous page，并且仅当 reader 确认导航成功时调用既有 `onUserPageNavigation`。根节点两个 ACTION_SCROLL 分支都走该 helper；边界页、动画/滚动进行中导致的失败不会错误解除 TTS follow。按钮/链接等虚拟子节点点击路径不变。
- 调用链：TalkBack root ACTION_SCROLL → `performAccessibilityAction()` → `performAccessibilityPageNavigation()` → `nextPage()/previousPage()` → 成功后 `onUserPageNavigation` → Activity 开始 user-scroll 状态、detach read-aloud follow、清除 Canvas 朗读位置；失败时保持原状态。
- 回归源码：新增 `accessibilityPageNavigationDetachesReadAloudFollowOnlyWhenNavigationSucceeds`，锁定 forward/backward 两条动作均走 helper、回调发生在导航成功后、失败不触发解绑。未运行测试。
- 上游/服务对照：固定上游 `PageView.kt` 提供原有页面渲染/翻页实现；Android `AccessibilityNodeProvider` 的 root scroll action 是 Badcat Canvas 适配层新增的入口。修复只在该入口补齐与触摸导航相同的 Activity 生命周期回调，不改上游页码、滚动几何或翻页动画。
- 验证边界：完成 Activity 回调接线、Canvas accessibility action 与 next/previous 调用链静态复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未改 workflow、未访问服务器、未操作原 APK/原始数据、未改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 499。

# 第二类专属编号 497｜朗读进度回调携带章节身份并拒绝跨章节迟到更新

- 日期：2026-12-24；基线 main `a95c870c1d412242aa4843c4509d46d673b9224d`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器真实功能迁移，再建设多阅读器平台，最后开发各模块 UI。本任务继续迁移 TTS 进度到可见阅读器的状态一致性，不提前建设多阅读器平台，不删除 WebView fallback。
- 根因：Task496 已将 host progress callback 切回主线程，但接口只传 UTF-16 位置。服务端的 `ReadAloudReaderSession` 实际持有当前章节快照，`ReadAloudReaderHostRegistry.updateProgress()` 在更新进度后仍只向 Activity 传位置。若旧章节进度已进入主线程队列、而阅读器先切到下一章，执行时会读取新章节的 page table/layout map，却把旧章节坐标写入新章节的 Canvas/WebView 高亮与进度状态。
- 修复：扩展 host progress 契约，将 session 当前快照中的 `chapterUrl` 和 `chapterIndex` 与 UTF-16 位置一起传递；registry 只在快照存在时派发。Activity 在主线程执行时同时校验章节 URL 与索引，任一身份不匹配即丢弃迟到回调。该身份来自同一 session snapshot，而不是在回调排队后重新读取可变 Activity 字段。
- 调用链：TTS service → `ReadAloudReaderSession.updateProgress()` → session current snapshot → `ReadAloudReaderHostRegistry.updateProgress()` → `syncReadAloudProgress(position, chapterUrl, chapterIndex)` → mainHandler → lifecycle/chapter/follow fence → Canvas 或 WebView。
- 回归源码：扩展 Activity contract，锁定主线程 post 内的双重章节身份门禁；扩展 `ReadAloudReaderHostTest`，锁定 registry 从 session snapshot 转发精确 chapter URL/index，而非只转发位置。测试源码已更新，未执行。
- 上游/服务对照：固定上游 TTS service 的章节播放进度以 UTF-16 章节位置推进；Badcat host bridge 的 session 层已有章节 URL/index 快照。修复在桥接边界保留身份，不改变上游朗读坐标、TTS 分段或章节加载行为。
- 验证边界：完成 host → registry → session → Activity 的静态调用链复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 498。

# 第二类专属编号 496｜朗读进度回调统一切回阅读器主线程

- 日期：2026-12-24；基线 main `07bd54a663ac6554985f9580bf278ba97137bc57`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器真实功能迁移，再建设多阅读器平台，最后开发各模块 UI。本任务修复既有 TTS 服务到 Canvas/WebView 阅读器的进度同步边界，不提前建设多阅读器平台，不删除 WebView fallback。
- 根因：`ReadAloudReaderHost` 只明确约束章节加载回调在 reader main thread 交付，没有为 `syncReadAloudProgress()` 声明线程保证；但 Activity 实现直接调用 Canvas View 的 `setReadAloudPosition()`，并更新进度 UI。TTS 服务通过 host registry 同步派发该方法，host 本身却没有线程封送，调用线程一旦不是主线程就会跨线程访问 View；同时，用户已手动翻页/滚动并关闭跟随后，已排队的进度回调也缺少最后一道 follow 状态门禁。
- 修复：`syncReadAloudProgress()` 先将工作投递到 `mainHandler`，在主线程再次检查 Activity 生命周期和 `ReadAloud.followReadAloudPosition`。Canvas 分支在主线程读取同一时刻的 page table/layout map 后更新朗读位置；若 native layout 资料缺失，则清除旧朗读高亮及 pending restore，避免旧状态复活。WebView 分支也从该主线程入口创建 speech generation，再进入既有 DOM 更新路径。
- 调用链：TTS service progress → `ReadAloudReaderHostRegistry.updateProgress()` → host `syncReadAloudProgress()` → `mainHandler.post` → lifecycle/follow fence → Canvas position/highlight 或 WebView DOM highlight。用户手动导航关闭 follow 后，已排队回调在执行前被丢弃。
- 回归源码：新增 `readAloudProgressMarshalsReaderViewUpdatesAndDropsDetachedFollowCallbacks`，锁定 Canvas View 更新和进度 UI 更新均位于主线程 post 内，并要求 follow/lifecycle 门禁及缺失 native map 时清理旧状态。
- 上游/服务对照：核对 `ReadAloudReaderHostRegistry.updateProgress()` 的同步 host dispatch，以及 `ReadAloudPlaybackService` 的 TTS progress 路径；host 接口没有对 progress dispatch 提供主线程契约，因此 UI host 必须自行封送。章节加载回调的既有主线程保证保持不变。
- 验证边界：完成服务→registry→Activity→Canvas/DOM 的静态调用链复核与回归源码审查；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 497。

# 第二类专属编号 495｜延迟布局锚点失效时回退视口尺寸锚点保留

- 日期：2026-12-24；基线 main `90ca3c5399330bb09b3b8e45ed988a5e4bb24f14`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器真实功能迁移，再建设多阅读器平台，最后开发各模块 UI。本任务修复 Canvas 连续滚动恢复的生命周期调用链，不提前建设平台，不删除 WebView fallback。
- 根因：首次有效视口到达时，`onSizeChanged()` 调用 `applyPendingScrollTarget()`，其 LayoutPosition 分支调用 `scrollToLayoutPosition()`。若等待期间 measured chapter 的行/页几何已变化，目标可能不再存在，`scrollToLayoutPosition()` 会正确返回 false；但旧实现丢弃该返回值并无条件返回 true。调用方因此误以为恢复成功，跳过 `preserveOffsetForViewportResize()`，旧滚动 offset 也未被替换，导致无效锚点被消费后视口位置漂移/丢失。
- 修复：LayoutPosition 分支直接返回 `scrollToLayoutPosition()` 的实际结果。锚点仍有效时照常恢复并抑制 resize 覆盖；锚点失效时返回 false，让 `onSizeChanged()` 执行既有 viewport resize offset preservation。Page index 分支保持原有有效性校验与行为。
- 调用链：首次正高度 `onSizeChanged()` → `applyPendingScrollTarget()` → LayoutPosition → measured line lookup → `scrollToLayoutPosition()` 返回实际成功状态 → 成功则保持恢复目标，失败则回退 `preserveOffsetForViewportResize()`。章节替换/清空仍由既有生命周期逻辑清理 pending。
- 上游对照：固定上游 `TextPage.containPos()` 以页首 `chapterPosition` 和 `charSize` 判断锚点是否落在当前页的章节坐标范围；`TextChapterLayout.onPageCompleted()` 在更新行位置/渲染高度后才发布已测量页。由此可知 pending anchor 在稍后消费时必须重新按当前 measured line 图验证，不能仅凭曾经排队就视为成功。
- 回归源码：新增 `stalePendingLayoutAnchorFallsBackToViewportResizePreservation`，锁定 pending layout 分支传播真实恢复结果，并确认首次布局仅在恢复失败时走 viewport resize offset preservation。
- 验证边界：完成生产调用链、回归源码与固定上游契约静态复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 496。

# 第二类专属编号 494｜修复朗读 latest-wins 回归契约中的过期断言

- 日期：2026-12-24；基线 main `3fb04fcd94ee196f8965fd7592c4fcab16cb6af4`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器功能迁移，再建设多阅读器平台，最后开发各模块 UI；本任务只修复第二类朗读位置回归契约，不提前建设平台，不删除 WebView fallback。
- 根因：Task493 将页表查询改为使用 `boundedSourcePositionUtf16`，Task492 又将 source-map miss 从简写 Elvis return 改为 `?: run { clearReadAloudPosition(); return }`。但 Task491 的旧 contract 仍硬编码检查 `pageIndexForPosition(sourcePositionUtf16)` 和 `) ?: return`。该测试已与当前正确生产实现脱节：第一项要求恢复 Task493 刚修复的坐标不一致，第二项因控制流改写而找不到 guard，静态源码断言会失败/阻断真实回归验证。
- 修复：重写 `newerUnmappableReadAloudPositionCancelsAnOlderDeferredRestore`，检查 pending 清理先于 source-map 映射；显式检查 `) ?: run {` 分支在映射之后；确认该分支先清除朗读高亮再 return；并确认页表在清理门禁之后使用归一化坐标查询。保留 `targetPage >= 0` 的有效页分支断言。
- 生产代码：未改。此任务属于第二类回归契约维护，修复的是历史测试与当前生产代码的断言漂移，不改变朗读运行行为。
- 固定上游对照：`TextPage.containPos()` 以页首 `chapterPosition` 和 `charSize` 计算同一章节坐标区间；当前 contract 继续约束 Badcat source-map miss 清理和同一归一化坐标查页，不将旧参数名当作行为契约。
- 验证边界：完成源码/断言静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。提交使用 `[skip ci]`；未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 495。

# 第二类专属编号 493｜朗读坐标归一化后统一驱动布局映射与页跟随

- 日期：2026-12-24；基线 main `6d5ca2ed9aaa2e553c5681913f3224ca05510767`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器功能迁移，再建设多阅读器平台，最后开发各模块 UI；本任务继续迁移 TTS 位置/高亮/跟随语义，不提前建设平台，不删除 WebView fallback。
- 根因：`setReadAloudPosition()` 将传入 source UTF-16 位置 clamp 到 source map 合法范围后用于 source→layout 映射，但页索引查询仍使用原始未归一化位置。负数或超过 sourceLength 的迟到/异常 TTS 坐标因此可能映射到正文首尾并更新高亮，却因页表收到越界原值而返回 -1，导致阅读位置与高亮位置分离、Canvas 不跟随。
- 修复：先计算唯一的 `boundedSourcePositionUtf16`，source→layout 映射和 `ReadAloudPageOffsetTable.pageIndexForPosition()` 均使用同一归一化坐标；合法范围内的回调行为不变，越界坐标不会再让两条路径采用不同位置。
- 上游对照：固定上游 `TextPage.containPos()` 按页实际章节坐标判断是否命中；页归属和页内位置必须针对同一章节坐标。此处保持 Badcat source-map 的边界兼容策略，但确保布局与页表共用同一坐标。
- 回归源码：新增 `readAloudClampsOneSourcePositionForBothLayoutAndPageLookup`，锁定单一归一化值同时传入映射和页表，并拒绝页表继续使用原始参数；未运行测试。
- 状态：生产代码、reader contract、第二类索引、quick-start 与本任务登记同步；仅静态源码及固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 494。

# 第二类专属编号 492｜无效朗读坐标清除旧段落高亮与待恢复目标

- 日期：2026-12-24；基线 main `998b36028f90645374314827204bf675607fba1d`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器功能迁移，再建设多阅读器平台，最后开发各模块 UI。本任务继续迁移朗读位置/高亮的真实语义，不提前建设平台，不删除 WebView fallback。
- 根因：Task491 已让新 TTS 坐标先取消 pending restore，但 `sourceLayoutMap.sourceToLayout()` 返回 null 时仍直接提前返回，保留上一次 `activeLayoutPosition` / `activeReadAloudParagraphNumber`。朗读坐标进入不可映射区间时，Canvas 会继续绘制旧段落的暖黄色高亮，表现为朗读位置已经变化但旧段落仍被标记。另一个生命周期缺口是 `clearReadAloudPosition()` 仅在 activeLayoutPosition 非空时清理；它不会在没有活动高亮时取消尚未消费的 pending restore。
- 上游对照：固定上游 `TextPage.upPageAloudSpan()` 每次更新朗读位置都会先将 `hasReadAloudSpan` 清零，再按新坐标重新标记段落；新坐标没有命中段落时不会保留上一轮的标记。该函数按页内行位置和段落结束标记更新整段状态，说明无效/未命中坐标不能沿用旧高亮。
- 修复一：`setReadAloudPosition()` 的 source→layout 映射失败时调用统一 `clearReadAloudPosition()` 后返回，清除旧段落身份和绘制状态；新回调不会留下过期朗读高亮。
- 修复二：`clearReadAloudPosition()` 不再以 `activeLayoutPosition == null` 提前返回；无条件清除 pending scroll target、活动 UTF-16 位置和段落号，仅在确有状态变化时 invalidate。这样 TTS 停止/解绑等清理调用也能取消尚未应用的旧恢复目标，且不制造多余重绘。
- 调用链：TTS 位置回调 → Task491 latest-wins 取消 pending → sourceLayoutMap 映射；映射成功则按新位置更新段落/滚动，高亮；映射失败则统一清理旧位置/段落/待恢复目标并返回。TTS 清理事件 → clearReadAloudPosition → 清除全部朗读与 pending 状态。
- 回归源码：新增 reader contract 覆盖 source-map miss 调用统一清理，以及 clear 方法在无 active position 时仍取消 pending、重置段落身份；未运行测试。
- 状态：生产代码、reader contract、第二类索引、quick-start 与本任务登记同步；静态源码审查并对照固定上游 `TextPage.upPageAloudSpan()`。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 493。

# 第二类专属编号 491｜朗读位置更新也必须取消过期的待恢复滚动目标

- 日期：2026-12-24；基线 main `aaa5265553beb4cacdeee1b7ec38db9903eab03d`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：第二类先完成旧 Badcat 阅读器功能迁移，再建设多阅读器平台，最后开发各模块 UI；本任务继续 Canvas 阅读位置与朗读跟随的真实调用链迁移，不提前建设平台，不删除 WebView fallback。
- 根因：Task490 修复了进入 `scrollToLayoutPosition()` 的新请求取消旧 pending，但朗读跟随有一条更早的调用方门禁：`setReadAloudPosition()` 先通过 `sourceLayoutMap.sourceToLayout()` 映射源文本坐标，再查 `ReadAloudPageOffsetTable.pageIndexForPosition()`；映射失败或页表暂时没有对应页时会提前返回/跳过滚动调用。因此，先前有效的朗读/书签目标已排队时，后到的朗读位置即使不能映射，也不会进入 Task490 的清理点，旧目标仍可能在首次 View 布局时恢复，造成朗读高亮与实际滚动位置倒退。
- 上游对照：固定上游 `TextPage.charSize` / `chapterPosition` 以 UTF-16 坐标表达已测量页范围；`TextChapterLayout.onPageCompleted()` 在更新行位置与渲染高度后才发布页。朗读位置的源坐标到测量页坐标存在独立映射阶段，不能假设每个回调都一定得到有效页索引。
- 修复：`setReadAloudPosition()` 一进入即清除旧 `pendingScrollTarget`，再执行 source→layout 映射和 page-offset lookup。有效新朗读位置继续走原有滚动/离散翻页逻辑；映射失败或页表未覆盖时 fail-closed，绝不让旧的待恢复位置在稍后复活。没有改变有效朗读位置、高亮段落或页面回调行为。
- 调用链：朗读服务位置回调 → `setReadAloudPosition()` 先 supersede 旧 pending → sourceLayoutMap 映射 → pageOffsetTable 查找 → 有效位置才滚动/翻页；任一映射失败都不会保留先前请求。
- 回归源码：新增 reader contract，锁定 pending 清理位于 source-map 失败返回及 page-index 查询之前，防止上层早退绕过 Task490 的统一滚动恢复门禁。
- 状态：生产代码、reader contract、第二类索引、quick-start 与本任务登记同步；完成静态源码和固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总清单验证结果。WebView fallback 保留。下一条第二类专属编号 492。

# 第二类专属编号 490｜新无效滚动锚点取消旧的待恢复位置

- 日期：2026-12-24；基线 main `ca8ce3f79b4df54e4263075e5f23c4c47bc9bb68`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：第二类先完成旧 Badcat 阅读器功能迁移，再建设多阅读器平台，最后开发各模块 UI；本任务仍处于 Canvas 阅读位置/生命周期迁移，不提前搭平台、不删除 WebView fallback。
- 根因：Task488 将零 viewport 时的阅读位置恢复改为 pending target，Task489 又增加了 measured chapter anchor 校验。但 `scrollToLayoutPosition()` 只在成功定位且 viewport 已有效后才清除旧 pending。若先收到一个有效请求并排队，随后收到一个更新但无效的 UTF-16 锚点（例如旧朗读位置、已失效书签或不同调用方的过期目标），第二次调用会在空页/无匹配行处提前返回，旧 pending 却仍留存；首次布局时会意外应用更早的目标，违背 latest-wins 和调用方请求顺序。
- 上游对照：固定上游 `TextPage.charSize` 及 `TextLine.chapterPosition` 定义测量页/行的 UTF-16 范围；`TextChapterLayout` 在完成行位置更新后才发布页。当前 Canvas 的 anchor 查找以该不可变 measured page/line 图为准；新请求是否有效与旧 pending 是否仍应保留是两个独立问题。
- 修复：每次进入 `scrollToLayoutPosition()` 时先清除旧 pending，再验证当前章节、测量页和目标 UTF-16 行。新请求若可定位且 viewport 为零，才建立新的 pending；若空页/无匹配行则 fail-closed，旧请求不会在稍后的首次布局中复活。正常已布局路径保持原几何偏移、通知和图片刷新行为。
- 调用链：书签/朗读/其它位置请求 → `showLayoutPosition()` 或 `setReadAloudPosition()` → `scrollToLayoutPosition()` 先 supersede 旧 pending → measured anchor 校验 → 有效新目标入队或立即恢复；无效新目标清空旧目标并返回 false → 首次 `onSizeChanged()` 不会应用过期请求。
- 回归源码：新增 reader contract，锁定清除旧 pending 必须早于章节存在、空 measured pages、无匹配目标等所有提前返回分支，并保留有效目标可正常排队。
- 状态：生产调用链、reader contract、第二类索引及 quick-start 已同步；完成静态源码和固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总清单验证结果。WebView fallback 保留。下一条第二类专属编号 491。

# 第二类专属编号 489｜布局前恢复请求先验证章节锚点有效性

- 日期：2026-12-24；基线 main `e752724962f08c82bd80a17e94be6f795be44914`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task488 引入首次布局前 pending layout anchor 后，`scrollToLayoutPosition()` 在 viewport 零高度时先排队并返回 true，未先检查 UTF-16 位置是否实际落在任何 measured line 内。无效/越界书签因此会被误报为已接收，首次布局时再被静默消费。
- 修复：先根据不可变章节页/行和 `scrollPageHeights()` 解析目标行；空页或无匹配 measured line 时立即返回 false，不创建 pending target。只有真实可定位的锚点才在 viewport 尚未测量时排队；viewport 已就绪时继续使用同一行偏移与 `offsetForViewportAnchor` 恢复。
- 调用链：书签/阅读位置 → `showLayoutPosition()` → `scrollToLayoutPosition()` 先校验 measured chapter UTF-16 range → 有效目标在零高度阶段进入 pending → 首次布局消费；无效目标 fail-closed，不伪报成功。
- 回归源码：新增 reader contract，锁定 measured target lookup 必须早于 viewport 零高度排队分支，并保留空页/无匹配行拒绝。
- 状态：生产调用链、reader contract、第二类索引、quick-start 与任务登记同步；仅静态源码及固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总清单验证结果。WebView fallback 保留。后续任务 490 已接续。

# 第二类专属编号 488｜首次布局前的连续滚动阅读位置恢复

- 日期：2026-12-24；基线 main `41f49b49d0222ae5aa30e4eb7794c265153af0de`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器真实功能迁移，再建设多阅读器平台，最后做各阅读器 UI；本任务继续第二类 Canvas 正文/阅读状态真实调用链迁移，不建空壳平台，不删除 WebView fallback。
- 根因：连续滚动模式的章节测量与宿主 View 首次测量是两个独立生命周期。Activity 可以在 Canvas 首次布局前提交已测量章节并恢复书签/阅读位置；旧 `scrollToLayoutPosition()` 在 viewport 高度为零时直接返回，`showPage()` 则只改逻辑 pageIndex、不设置滚动 offset。首次 `onSizeChanged()` 随后按旧 offset（通常为 0）执行 viewport resize 保持逻辑，覆盖目标页，导致恢复位置丢失。
- 上游对照：固定上游 `TextPage.height` 独立保存页面测量高度（初始值为 0，布局后由 `TextChapterLayout` 填充）；`ScrollPageDelegate` 的翻页距离还依赖真实 `ChapterProvider.visibleHeight` 与当前可见行。上游 measured page 并不能证明宿主 View 已有可用 viewport，恢复必须等待宿主尺寸有效后执行。
- 修复：新增 View 生命周期内的 latest-wins pending target，分别保存 page index 或 layout UTF-16 位置 + viewport offset + top inset。首次正高度 `onSizeChanged()` 优先消费待恢复目标，再回退普通 resize anchor；章节提交/清空时废弃旧目标。页面索引恢复按统一 `maxOffset` 几何钳制，避免短末页恢复时滚出正文尾部；连续滚动 `showLayoutPosition()` 在目标已排队时明确返回已接收。待恢复目标落地后，按实际可见 UTF-16 锚点补发阅读位置回调，避免 Activity 在布局前先发布的临时位置成为最终进度。
- 调用链：`SourceChapterActivity` 书签/阅读状态恢复调用 `showPage()` 或 `showLayoutPosition()` → `LegadoPageReaderView` 保存 pending target → 首次测量 `onSizeChanged()` → `applyPendingScrollTarget()` → 原有 page geometry / UTF-16 anchor → 更新页索引、阅读进度回调、可见图片和绘制。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定 page/layout 两种 pending target、首次正高度布局消费、目标偏移 clamp、页索引重算、恢复后进度回调及章节生命周期清理。测试源码已添加，未执行。
- 状态：生产调用链与回归源码、第二类索引、quick-start 和本任务登记同步；完成静态源码及固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总清单验证结果。WebView fallback 保留。后续任务 489 已接续。

# 第二类专属编号 487｜未布局视口的 TalkBack 查询安全降级

- 日期：2026-12-24；基线 main `45207b4d66698c9f357866330e31fc720d047fff`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器真实功能迁移，再建设多阅读器平台，最后做各阅读器 UI；本任务继续第二类 Canvas 阅读器真实调用链迁移，不建空壳平台、不删除 WebView fallback。
- 根因：章节模型可能先于 View 首次测量到达。此时 `pageCount > 0`，但 `scrollPageHeightPx() == 0`。`LegadoPageScrollGeometry.maxOffset()` 和 `visiblePages()` 明确要求正 viewport 高度；Task485/486 的事件元数据、节点 RangeInfo、可见页范围和虚拟节点 provider 有调用路径未做零高度门禁。TalkBack 在布局完成前查询节点/事件可能触发 `IllegalArgumentException`，使章节加载与无障碍查询互相干扰。
- 修复：连续滚动虚拟目标枚举在 viewport 高度非正时返回空集合；事件的 scrollY/maxScrollY 与节点 RangeInfo 在未布局时安全归零；可见页范围回退到当前逻辑页；正常正高度仍走统一 maxOffset/visiblePages 几何。几何函数继续保留严格参数约束，不用放宽底层契约掩盖调用方生命周期错误。
- 上游依据：固定上游 `TextPage` 独立保存每页测量高度，`TextChapterLayout` 依赖 `ChapterProvider.visibleHeight` 测量页面；页面模型存在并不意味着宿主 View 已完成测量。故视口是否可用必须由宿主当前尺寸判定。
- 回归源码：新增 reader contract，覆盖 targets 空集合、滚动事件归零、RangeInfo 归零与可见页范围回退，防止未布局时调用要求正高度的几何方法。
- 状态：生产代码、reader contract、第二类索引、quick-start 与本任务登记同步；仅静态源码/固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总清单验证结果。WebView fallback 保留。下一条第二类专属编号 488。

# 第二类专属编号 486｜单个超高连续滚动页仍可通过 TalkBack 导航

- 日期：2026-12-24；基线 main `3990661a70bfe8db2eff98c1f955c9630a99580f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：继续先迁移旧 Badcat 阅读器，再建设多阅读器平台，最后开发 UI；本任务是第二类原生连续滚动无障碍迁移，不建平台空壳，不删除 WebView fallback。
- 根因：Task485 将 TalkBack 的 `isScrollable` 与动作可用性统一到 `canNavigateAccessibility()`，但该函数最前面仍有 `pageCount <= 1` 的全模式短路。连续滚动允许一个 measured page 本身高于 viewport（例如单张长图/超高图片页），此时 `pageCount == 1` 但 `maxOffset > 0`，触摸/惯性滚动和 `nextPage()/previousPage()` 已能在同一页内移动；TalkBack 却被报告为不可滚动，也没有前后滚动 action。
- 修复：只在离散翻页模式下要求 `pageCount > 1`；连续滚动先检查是否有章节，再依据统一 `LegadoPageScrollGeometry.maxOffset()` 判断实际 offset 是否还能前后移动。这样单页超高内容的事件 `isScrollable`、节点状态和标准 scroll action 与真实滚动能力一致。
- 上游依据：固定上游 `TextChapterLayout.kt` 的图片布局可形成超出 viewport 的 measured page height；`TextPage.height` 保存实际页面高度，不能以 page 数量推断连续滚动能力。上游分页/UTF-16 位置语义不变。
- 回归源码：新增 reader contract，锁定 pageCount 空值门禁、离散模式才执行单页限制、连续模式可按实际 maxOffset 判断，并核对 nextPage 的连续滚动分支。
- 状态：生产代码、reader contract、第二类索引、quick-start 与本任务登记同步；仅静态源码/固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总清单验证结果。WebView fallback 保留。下一条第二类专属编号 487。

# 第二类专属编号 485｜统一连续滚动边界与 TalkBack 可见页范围

- 日期：2026-12-24；基线 main `06b6f7606f15861e727b659d50c5dec965cb65e8`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器真实功能迁移，再建设多阅读器平台，最后做各阅读器 UI；本任务继续第二类 Canvas 正文滚动/无障碍迁移，不建平台空壳，不删除 WebView fallback。
- 根因一（滚动边界）：`LegadoPageScrollGeometry.maxOffset()` 在最后一页短于 viewport 时返回“最后一页起点”，而不是“章节总内容高度 - viewport”。这会允许滚动到正文结束后仍留下空白 viewport；与阅读内容真实底边不符。旧 `canNavigateAccessibility()` 与 Task484 事件元数据又自行用 `sum(pageHeights) - viewport` 计算另一套最大值，导致 fling/clamp、滚动动作、事件范围互相不一致。
- 根因二（可见页范围）：Task484 把连续滚动事件的 `fromIndex/toIndex` 都设置成锚点 `pageIndex`。固定上游页面模型允许不同高度的 TextPage；一个 viewport 可同时与多个 TextPage 相交，AccessibilityEvent 的 from/to 应表达当前可见项目范围，而不是仅报告起始锚点。
- 修复：统一 `maxOffset` 为 `max(contentHeight - viewportHeight, 0)`，短末页不再制造尾部空白；`canNavigateAccessibility`、fling/clamp（经既有 geometry）与滚动事件/节点 RangeInfo 全部消费同一 geometry 最大 offset。新增 `accessibilityVisiblePageRange()`：连续滚动通过 pinned measured page stack 的 `visiblePages()` 给出首/末可见页，离散模式报告当前页。根节点 `isScrollable` 改为实际可否前后导航；连续滚动 RangeInfo 改用像素 offset/max offset，离散模式保留页码范围。
- 上游依据：固定上游 `TextChapterLayout.kt` 为图片/文本测量设置不同的 `TextPage.height`，图片可触发分页、文本行按实际高度增长；固定 `TextPage.height` 是每页实际内容高度，不能假定末页必定填满 viewport。页面坐标/UTF-16 chapterPosition 契约未改变。
- 回归源码：geometry test 新增短末页边界（内容高 1500、viewport 800，最大 offset 必须为 700）；reader contract 锁定可见页 from/to、RangeInfo 与事件/导航统一使用同一 geometry，且无实际滚动能力时不误报 scrollable。
- 状态：生产 geometry/reader、两组回归源码、第二类索引、quick-start 与本任务登记同步；仅静态源码/固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总清单验证结果。WebView fallback 保留。下一条第二类专属编号 486。

# 第二类专属编号 484｜TalkBack 滚动事件提供真实视口范围元数据

- 日期：2026-12-24；基线 main `ba609fa77609481530ccf69f2b5495f0d8faa641`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：滚动/resize 后虽已发送 `TYPE_VIEW_SCROLLED`，但 View 未覆盖 `onInitializeAccessibilityEvent()`，事件缺少当前页范围、itemCount、scrollY/maxScrollY 等位置元数据。
- 修复：连续滚动事件提供真实 offset 与最大 offset；离散翻页事件提供当前 pageIndex 和总页数范围；统一填充 className、scrollable、itemCount、from/to index 及 X/Y 范围，空章节安全归零。
- 回归：reader contract 锁定事件类型门禁、连续/离散两种滚动模式元数据。
- 状态：仅静态源码/固定上游契约审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；`[skip ci]`；WebView fallback 保留。下一条 485。

# 第二类专属编号 483｜视口尺寸变化时刷新 TalkBack 虚拟节点边界

- 日期：2026-12-24；基线 main `32460b8313d943b3c7285ec575f3e95f716cfadf`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：连续滚动节点已在 Task482 刷新，但 `onSizeChanged()` 仍以 `notifyHost = false` 重算布局后不发无障碍事件；屏幕旋转/分屏/容器 resize 即使 anchor、offset、目标 ID/label 不变，也会改变虚拟子节点屏幕 bounds，TalkBack 会保留旧边界。
- 修复：抽出 `dispatchAccessibilityViewportChanged()` 供滚动和尺寸变化共用；resize 后强制发 `TYPE_WINDOW_CONTENT_CHANGED`，存在无障碍焦点时发 `TYPE_VIEW_SCROLLED`，同时不触发阅读进度回调。
- 回归：reader contract 锁定 resize→强制无障碍刷新、保留 `notifyHost = false` 且不调用 `dispatchPageChanged()`。
- 状态：仅静态源码/固定上游契约审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；`[skip ci]`；WebView fallback 保留。下一条 484。

# 第二类专属编号 482｜连续滚动同一阅读锚点时仍刷新 TalkBack 虚拟节点

- 日期：2026-12-24；基线 main `1671e413ca2aa4b0e1301a5190898ae55f5d1492`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完整迁移旧 Badcat 阅读器，再建设多阅读器平台，最后开发 UI；本任务仍属于 Canvas/TalkBack 无障碍迁移，不建设平台空壳，不删除 WebView fallback。
- 根因：`dispatchPageChanged()` 以 `pageIndex + currentChapterPositionUtf16` 去重并在相同锚点时直接 return。连续滚动时，视口可以在首个可见 measured line 未变化的情况下继续移动；后续链接/图片/按钮离开或进入 viewport、链接可见标签变化时，旧逻辑既不重新检查焦点目标，也不发送虚拟树变更/滚动事件。TalkBack 因而可能保留已不可见的虚拟焦点或过期节点文本/边界。
- 修复：将阅读进度回调与无障碍维护拆开。只有章节页码/UTF-16 锚点变化时才调用 `onPageChanged`；每次滚动通知仍重新枚举当前虚拟目标、清除已离开 viewport 的焦点，并比较稳定的 `(virtualId, label)` 快照，目标集合/标签变化时发送 `TYPE_WINDOW_CONTENT_CHANGED`。连续滚动 offset 发生实际变化时发送 `TYPE_VIEW_SCROLLED`，让 provider 在 TalkBack 查询时返回最新节点边界。换章/清章重置快照和 offset 基线，避免跨章节比较。
- 上游依据：固定上游 `TextChapterLayout.kt` 在 `onPageCompleted()` 中先执行 `upLinesPosition()` / `upRenderHeight()`，再将完成页加入章节页集合并通知消费者；`TextPage.chapterPosition` 是页首 UTF-16 位置。连续滚动 viewport 几何独立于该章节阅读锚点，因此不能用锚点去重来跳过可见节点维护。本任务不改变上游分页/UTF-16 契约。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定无障碍目标枚举不受阅读锚点去重短路、离屏焦点清除、目标/标签快照、滚动 offset 事件和章节生命周期重置。静态核对目标状态流及 provider 读取路径。
- 状态：生产代码与 reader contract、第二类索引、quick-start 和任务登记同步；仅静态源码/上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未修改 workflow、未访问服务器、未操作原始 APK/原始数据、未改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 483。

# 第二类专属编号 481｜清除 TalkBack 排序 contract 中残留的旧实现断言

- 日期：2026-12-24；基线 main `797495628febc365ba8d6bd82131ff2ebed5b30a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读与路线：复核 `AGENTS.md`、五大类边界、第二类必读路线、第二类索引、quick-start、总完成清单状态摘要、Task480 和 pinned `TextChapterLayout.kt`。仍处于旧 Badcat 阅读器功能迁移；不建设多阅读器平台空壳或新 UI，不删除 WebView fallback。
- 根因：Task480 已将生产目标排序改为 `LegadoPageAccessibilityOrder.Key(sortPositionUtf16, identity)`，并修正了旧的 `identityFor` contract，但同一个 `talkBackVirtualChildrenUseSemanticChapterScopedIdsAndKeepChapterOrder` 测试方法还残留 `assertTrue(source.contains("return result.sortedBy { it.sortPositionUtf16 }"))`。该字符串在生产源码中已不存在，因此该 reader contract 一旦运行必然失败；Task480 的新增排序断言没有删除这条旧断言，静态核对只验证新断言存在而漏检旧断言。
- 上游/模型依据：固定上游 `TextChapterLayout.kt` 逐页发布 `TextPage`，完成行位置更新后再发布 page；本地 `LegadoPageTextChapter` 冻结 page/line/column 图。Task480 的排序 key 与 immutable occurrence 生产实现仍符合该章节坐标契约。本任务不改上游分页或生产行为。
- 修复：移除过期的单字段 `sortedBy` 断言，改为精确断言生产使用 `LegadoPageAccessibilityOrder.Key(it.sortPositionUtf16, it.identity)`，并增加反向断言，禁止旧排序表达式重新出现。
- 回归：更新现有 `LegadoPageReaderViewContractTest.talkBackVirtualChildrenUseSemanticChapterScopedIdsAndKeepChapterOrder`，锁定新排序生产接线并明确拒绝旧实现；不新增与生产无关的 helper/空壳测试。
- 状态：修正 reader contract；同步第二类索引、quick-start 和本任务登记。仅静态源码核对，未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；提交使用 `[skip ci]`，未修改 workflow、未访问服务器、未修改原始 APK/原始数据、未改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 482。

# 第二类专属编号 480｜同 UTF-16 位置的 TalkBack 节点确定性排序

- 日期：2026-12-24；基线 main `5cc0422a655d40abee7e3ea413b79384cdb7f4c6`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读与路线：复核 `AGENTS.md`、第二类总路线、第二类索引、quick-start、总完成清单当前状态摘要及 Task479；仍处于旧 Badcat 阅读器迁移，不建设多阅读器平台空壳或新 UI，不删除 WebView fallback。
- 上游契约：pinned `TextChapterLayout.kt` 以 `TextPage` / `TextLine` / columns 保存章节排版图，正文位置为 UTF-16；本地发布的 `LegadoPageTextChapter` 将页/行/列快照化，chapter 生命周期内 occurrence 地址稳定。URLSpan 的原始 range 与 URL 是链接合并身份，不应使用当前 viewport 的首个可见 glyph 作为排序身份。
- 根因：Canvas 目前只按 `sortPositionUtf16` 排序。不同交互目标可合法地具有相同起始位置；此外 URLSpan 分组节点在遍历完页面后才追加，稳定排序在同位置时会保留“普通节点先追加、链接后追加”的偶然插入顺序。TalkBack 线性遍历顺序因此可能不符合稳定的章节/语义顺序。若以虚拟 ID 作为次排序键，又会把首次 viewport 枚举/分配顺序带入排序。
- 修复：目标携带其精确 `LegadoPageAccessibilityVirtualId.Identity`；新增纯 helper `LegadoPageAccessibilityOrder.Key`，先按 UTF-16 位置，再按目标类型、完整章节 range、immutable occurrence（非 URLSpan）和语义字段作字典序比较。URLSpan 不把可见 glyph occurrence 纳入 identity，改以原始 range + URL 稳定打破同位置平局；非链接目标以 page/line/column occurrence 稳定区分。生产目标列表使用该 key 排序，不依赖 collection 插入次序或 virtual ID 分配次序。
- 顺带发现并修正 Task479 遗留的回归契约断言：旧 contract 仍查找已被 Task478/479 改造的两参数 `identityFor(column, sortPositionUtf16)`，与真实生产三参数 occurrence 接线不符；改为断言实际生产接线和新排序调用，避免测试运行时因过期字符串断言误报。
- 回归源码：新增 JVM helper 测试，覆盖相同 UTF-16 起点的不同 URLSpan 按 URL 稳定排序、不同目标输入枚举顺序得到相同结果，以及同类非链接节点按 immutable occurrence 排序；reader contract 锁定目标携带 identity、occurrence 接线及生产排序。
- 状态：生产代码、helper JVM 回归源码、reader contract、第二类索引、quick-start 与本任务登记同步；仅静态审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 481。

# 第二类最新任务：479｜相同语义列的稳定 occurrence 身份

- 日期：2026-12-24；基线 main `c96d512ce649f89a3e9e89522e48f2868c4bd95d`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：第二类继续按“先完整迁移旧 Badcat 阅读器、再建设多阅读器平台、最后做 UI”的顺序；本任务仍属于旧阅读器 TalkBack/Canvas 无障碍迁移，不启动平台空壳或新 UI。固定上游 `TextChapterLayout.kt` 使用不可变的 TextPage/TextLine/columns 图和 UTF-16 chapterPosition；本地发布的 `LegadoPageTextChapter` 冻结 page/line/column 列表，chapter 生命周期内这些索引稳定。
- 根因：Task478 的 identity 已按类型、range 和语义字段精确区分，但如果同一测量章节内两个不同列恰好具有完全相同的类型、chapter range 和全部语义字段（例如同位置重复资源/按钮实例），data-class key 仍会把它们合并为同一虚拟节点。仅凭 URLSpan 的 range/URL 对同一链接应继续合并，不能给每个可见 glyph 追加 viewport 相关身份。
- 修复：增加不可变章节图中的 `Occurrence(pageIndex,lineIndex,columnIndex)` 作为非 URLSpan 目标的 identity 组成部分；生产 `appendTarget` 以已存在的 page/line/column 索引构造 occurrence。图片、按钮、评论以及无原始 URLSpan 的 HTML fallback 即使语义字段完全相同，也会按实际列实例分配不同 ID。具有原始 URLSpan start/end/URL 的链接继续只按 span 语义身份合并，不将当前可见 glyph/first visible line 纳入 key，避免滚动时 ID 改变。
- 稳定性：chapter page/line/column 是 immutable published graph 的地址，不是屏幕 x/y 或当前 viewport 序号；滚出/重入时同一列拿回相同 ID。换章/清章清空映射但 ID 计数器不回收，旧 ID 不会被新章节立即复用。
- 回归源码：helper JVM tests 覆盖同语义同坐标不同 occurrence 的唯一性与重复查询稳定性，并锁定 URLSpan identity 不受 glyph occurrence 影响；reader contract 检查生产 occurrence 接线及 URLSpan/图片/按钮/评论身份策略。
- 边界：Occurrence 对同一个 immutable chapter graph 唯一；若未来某个 producer 在同一 page/line/column slot 生成多个需要独立暴露的交互对象，必须在该 producer 提供更细的 stable child ordinal，而不是引入屏幕坐标。此轮未改变分页、正文 UTF-16 坐标或 TalkBack 焦点策略。
- 状态：生产代码、helper JVM 回归源码、reader contract、第二类索引、quick-start 和任务登记同步；仅静态源码/上游契约复核。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据、未改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 480。

# 第二类最新任务：478｜同坐标 TalkBack 目标使用稳定语义身份

- 日期：2026-12-24；基线 main `9c9ec60e98f9914afb8e270f6fec7a389fa9b345`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task477 的坐标 + 1 解决了不同 UTF-16 位置的 24-bit 别名，但同一位置上的链接、图片、按钮或评论仍可能拿到相同 ID；仅用当前可见目标集合临时探测又会让 ID 随 viewport 变化。
- 上游对照：pinned `TextChapterLayout.kt` 的页面/列与 URLSpan 仍以 Int UTF-16 位置表达正文坐标；URLSpan 具有原始 start/end，图片/按钮/评论则分别带 source/click/alt、action/label、reviewKey/reviewId/count 等语义字段。上游没有可直接复用的 Android virtual-ID 字段，因此不改上游分页和正文坐标。
- 修复：以精确结构化 identity（目标类型、完整章节范围、目标语义字段）为 key，使用章节生命周期内持久的 registry 分配正整数 virtual ID；Map 按完整 data-class equality 判断，不使用 hash 值当 ID，不存在 hash 碰撞覆盖。相同坐标但不同类型、URLSpan range/URL、图片 source/click/alt、按钮 action/label 或评论 key/id/count 会得到不同 ID。目标滚出 viewport 后 registry 不清除，重新出现时复用原 ID；仅 submitChapter/clearChapter 清空 registry，且焦点清除仍先于章节身份切换。
- 额外调用链修正：appendTarget 不再从通用 MeasuredColumn 接口读取不存在的 chapterStart；调用方按 typed column 的真实 UTF-16 起点传入，ReviewColumn 使用所属 measured line 的尾端位置。
- 回归源码：新增 helper JVM 测试覆盖同坐标跨类型唯一性、同类型不同 action 唯一性、viewport 离开/重入稳定性和章节替换重置；更新 reader contract 检查生产 identity registry 接线、章节顺序和生命周期 reset。
- 边界：身份字段完全相同且坐标相同的重复列被视为同一语义目标；若未来某个 producer 能在相同范围产生语义字段完全相同但必须独立操作的两个节点，需要为该 producer 增加稳定源端 occurrence identity。registry 清空章节映射时不重置递增计数器，因此不同章节间也不会立即复用旧 ID；ID 空间耗尽会 fail-fast，不回绕或复用 ID。
- 状态：生产代码、helper JVM 回归源码、reader contract、第二类索引、quick-start 与任务登记已同步；仅静态源码与调用链复核。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据、未改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 479。

# 第二类最新任务：477｜TalkBack 虚拟节点 ID 保留完整章节坐标
- 根因：旧 ID 将 chapter UTF-16 位置截为低 24 位，超过 16,777,215 后不同位置会别名；基于当前可见集合的线性探测还会让碰撞节点在视口变化时换 ID。
- 修复：改为完整非负 UTF-16 位置 + 1 的正整数 ID，覆盖至 Int.MAX_VALUE；不同章节坐标不再因 24-bit 截断冲突。只保留同一坐标的重复目标冲突边界。
- 回归源码：新增完整坐标映射边界测试及非法坐标测试；reader contract 锁定生产调用 helper 且不再截断/探测 ID；映射边界/非法输入测试集中在独立 helper JVM 测试，避免重复并确保 contract 只检查真实接线。
- 固定上游：pinned TextChapterLayout 的 chapterPosition/URLSpan 仍是 Int UTF-16 坐标；本修复只调整 Badcat Android 虚拟节点 ID 编码，不改变分页或正文坐标。
- 状态：静态源码审查；Gradle/JUnit/Instrumentation/API28/35 未运行，未构建 APK；[skip ci]，WebView fallback 保留。下一条第二类专属编号 478。
# 第二类最新任务：476｜TalkBack 焦点清除事件前先提交焦点状态
- 根因：provider 的显式清除与焦点转移分支先发 focus-cleared event、后重置 ID/column；事件回调若立即回查 provider，可能仍读到旧节点 isAccessibilityFocused=true。
- 修复：统一调用 `clearAccessibilityFocus()`，先清内部焦点 ID/column，再发送保留原角色的清除事件；焦点转移再设置新目标并发 focused event。
- 回归源码：reader contract 锁定两个 provider 分支复用 helper，并锁定状态清零早于事件发送；固定上游分页/URLSpan 契约不变。仅静态审查，Gradle/JUnit/Instrumentation/API28/35 未运行，未构建 APK；使用 [skip ci]，WebView fallback 保留。
- 下一条第二类专属编号 477。
# 第二类最新任务：475｜清空章节后通知无障碍树移除虚拟子节点
- 根因：Activity 在切换 WebView fallback 前调用 `pageReaderView.clearChapter()`；该路径清理焦点但未发送窗口内容变更事件，无焦点时 TalkBack 可能缓存已移除的虚拟节点。
- 修复：chapter 清空、空章节描述更新后发送 `TYPE_WINDOW_CONTENT_CHANGED`，触发虚拟子节点重新枚举；旧焦点清除仍先于 chapter 清空。
- 回归源码：reader contract 锁定清章、描述更新和树变更通知顺序；仅静态审查，Gradle/JUnit/Instrumentation/API28/35 未运行，未构建 APK；使用 [skip ci]，WebView fallback 保留。
- 下一条第二类专属编号 476。
# 第二类最新任务：474｜章节替换与视图销毁前清理 TalkBack 虚拟焦点
- 根因：Task473 保存焦点节点角色，但章节替换/清空时直接重置虚拟焦点，View detach 也未清理，TalkBack 可能保留已失效节点。
- 修复：统一 `clearAccessibilityFocus()`，快照原 virtual ID/column 后发送原语义 focus-cleared event；章节提交、清章、viewport 节点消失和 View detach 共用该路径。
- 回归源码：reader contract 覆盖快照、事件类型与各生命周期清理顺序；仅静态审查，Gradle/JUnit/Instrumentation/API28/35 未运行，未构建 APK；使用 [skip ci]，WebView fallback 保留。
- 下一条第二类专属编号 475。
# 第二类最新任务：473｜焦点节点离开 viewport 后保留无障碍事件角色
- 根因：Task472 的事件发送器按 virtual ID 重新查询当前可见 accessibilityTargets；节点滚出 viewport 后查询不到原列，focus-cleared event 的 className 会退化成 ReaderView 类型。
- 修复：保存当前焦点节点的 measured column 类型；切换/清除焦点及节点离开可见范围时，使用原列类型发送 TextView/ImageView/Button 语义事件；换章/清章时清空快照。点击和当前焦点事件也显式传入目标列。
- 回归源码：新增 reader contract 覆盖焦点角色快照、viewport 失焦清理顺序和事件发送器优先使用快照。仅静态审查，Gradle/JUnit/Instrumentation/API28/35 未运行，未构建 APK；使用 [skip ci]，WebView fallback 保留。
- 下一条第二类专属编号 474。
# 第二类最新任务：472｜稳定 TalkBack 虚拟节点身份与章节阅读顺序
- 根因：Task471 将链接组在扫描结束后追加，导致 TalkBack 子节点顺序与章节顺序不一致；虚拟 ID 依赖可见 page/line/column，滚动时同一链接 ID 会变化；虚拟事件对所有节点错误报告 Button className。
- 修复：目标携带 chapter UTF-16 排序位置；链接以原始 URLSpan 起点为稳定身份，按钮/图片/评论以自身 chapterStart 为身份；ID 由稳定章节坐标生成，不再依赖当前可见几何；返回前按章节位置排序；事件角色按链接 TextView、图片 ImageView、按钮/评论 Button 发送。
- 回归源码：reader contract 锁定稳定 ID、章节顺序与事件角色；仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 [skip ci] 避免未授权验证触发。WebView fallback 保留。
- 下一条第二类专属编号 473。
# 第二类最新任务：471｜按原始 URLSpan 身份合并跨行 Canvas TalkBack 链接节点
- 根因：Task469 仅按当前测量行内 linkUrl/连续 UTF-16 范围合并；HTML measured columns 未保留原始 URLSpan 起止位置，同一链接跨行/跨可见滚动页仍会拆成多个节点，同 URL 的不同锚点也无法可靠区分。
- 修复：producer 把 URLSpan 的原始 start/end 转为绝对 chapter-layout UTF-16 range；Canvas 无障碍层按 URL + range 合并当前可见范围内的字形、标签和边界，不同 span 即使 URL 相同仍分开；链接节点以 TextView 语义呈现，点击继续复用 onLinkClick。
- 回归源码：producer instrumentation 覆盖跨行 range 稳定与相同 URL 的不同锚点身份；reader contract 锁定 metadata 和跨可见行/页聚合。仅静态源码/调用链审查；未手动运行 Gradle/JUnit/Instrumentation/API28/35，未手动 dispatch、查询或取消 CI，未构建 APK。注意：本次 main 提交包含 app/src/main/** 与 app/src/test/**，命中第一层 workflow 的 push.paths；Actions 是否自动触发及其结果未核对，不得据此声称 CI 未运行或通过。WebView fallback 保留。
- 下一条第二类专属编号 472。
## 第二类必读路线｜先迁移基本功能，再退役旧主体，再补高级能力

这是用户明确指定的第二类长期主路线。每次第二类任务开始前必须先读本节、`AGENTS.md` 中的旧阅读器退役顺序，并以本索引和当前专属任务记录追踪执行。

### 总目标
先让新 Canvas 阅读器完整接管日常阅读必需能力，再退役旧阅读器主体；仍需支持的高级 CSS/HTML、特殊资源、DOM 注入和净化职责必须拆成独立、按需的兼容适配器。随后补齐新阅读器高级能力，再建设可扩展的多阅读器平台，最后开发各阅读器 UI。番茄、起点仅是风格示例，不构成数量或类型上限。

### 严格执行顺序

1. **第一步：迁移旧阅读器基本功能。**
   - 以旧 Badcat 阅读器真实行为、代码调用链、APK/界面证据和固定上游 Legado 契约为基准。
   - 先闭合日常阅读必需的正文/章节显示、目录和上一章/下一章、分页/连续滚动/手势、进度保存恢复、书签与历史数据兼容、基础字体/字号/行距/主题、常用图片资源、阅读菜单和基本交互。
   - 每项必须接入 Activity → Canvas 的生产调用链，处理数据身份、状态、生命周期、失败和回归；不允许只增加接口、辅助类或测试空壳。
   - 本步骤只迁移基本阅读功能，不以高级 CSS/HTML 或特殊资源尚未完成为由阻止已闭合基本功能的退役准备。

2. **第二步：基本功能闭环后，删除旧阅读器主体。**
   - 先检查旧 WebView、HTML builder、DOM 状态/书签、净化适配器和跨类调用；将仍需支持的高级/兼容职责迁移或拆分为独立、按需的兼容适配器，明确输入、输出、生命周期和 owner。
   - 删除旧阅读器主体及仅供旧主路径使用的入口/状态/代码；不允许仅重命名旧 renderer 后继续保留旧主路径。
   - 不得删除仍被新阅读器或第四类 AdBlock/AdMark 依赖的必要兼容职责、历史数据迁移路径或安全 fallback。保留项必须是独立的兼容能力，不得伪装成新阅读器已完全原生支持。
   - 删除前做调用点、依赖图、持久化 key、书签/进度迁移和资源生命周期审查；源码改动与回归源码同步提交。验证仍遵守独立授权边界。

3. **第三步：删除旧阅读器主体后，补齐新阅读器剩余能力。**
   - 继续迁移高级 CSS/HTML、字体/SVG/EPUB/MOBI/PDF 等特殊资源、DOM 注入/净化、朗读跟随/高亮、无障碍、选择/复杂手势、特殊书源和异常恢复。
   - 对无法立即原生等价的能力，保留独立、按需、可观测的兼容适配器；逐项减少 fallback，不能空白失败或静默吞掉内容。
   - 真实书源/章节 fixture、完整状态与交互回归、API 28/35 等适用验证用于证明高级能力闭环；未授权时不得启动验证。

4. **第四步：旧阅读器主体退役且新阅读器能力边界稳定后，再建设多阅读器平台地基。**
   - 第一款正式阅读器模块必须是迁移完成的原版 Badcat 阅读器；公共引擎/数据能力与阅读器表现层分离，避免把 Badcat 专属逻辑写死在公共层。
   - 建立统一章节/正文/资源/分页/阅读位置/进度/书签/朗读/缓存等公共能力，以及稳定的 Reader API、适配器和扩展点；各阅读器模块可独立定义页面结构、布局、工具栏、菜单、手势、翻页方式/动画、主题和交互策略。
   - 支持任意数量阅读器方案，以及创建、编辑、复制、组合、导入导出、版本升级和回滚。

5. **第五步：平台地基稳定后，才开始各阅读器 UI/交互实现。**
   - 先保持原版 Badcat 的视觉与操作体验，再逐个开发其它官方/自定义阅读器方案。
   - 每个方案的布局、页面、按钮、菜单、手势、翻页动画、主题与功能均由其自身模块定义；用户可独立调整，不要求修改公共阅读内核。
   - UI 工作不得倒置前述迁移/退役/平台顺序，也不得以某个示例风格限制未来阅读器数量和定制范围。

### 阶段退出条件与禁止事项
- 基本功能迁移未闭环前，不得删除旧阅读器主体。
- 删除旧主体时不得破坏仍有调用方的兼容适配器、第四类净化依赖或历史进度/书签迁移；保留的 WebView fallback 必须是独立按需兼容能力，不得继续充当旧主 renderer。
- 平台地基阶段未完成前，不得把单一阅读器的专属 UI 直接固化为公共架构。
- 不得跳过旧功能盘点、真实调用链、回归覆盖和兼容数据处理；不得只新增接口/空类/架构文档就称为迁移或平台完成。
- 每个阶段均须有可追溯的任务记录、代码与回归证据；验证、构建、APK、CI 和完整验收仍遵守各自独立授权边界。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；唯一开发主线为 `main`。不访问服务器，不修改原始 APK/原始数据。

---

# 第二类最新任务：470｜将 HTML 图片替代文本迁移到 Canvas 无障碍节点

- 日期：2026-12-24；基线 main `5030b3dd6224c5aa0b516698d8a3824db3e2c71e`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务 468 的图片虚拟节点只有通用“图片”标签；Android `Html.fromHtml` 转成 `ImageSpan` 后不再保留原始 `<img alt>` 属性。
- 修复：在 HTML 解析前扫描原始 img 标签，按 decoded src 收集 alt；metadata 经 Parsed → HTML inline/standalone measured image column 传递，Canvas 虚拟节点优先播报 alt，缺失时回退“图片”。不改变正文字符、UTF-16 坐标、资源 URL 或点击回调。
- 边界：同一 decoded src 多次出现且 alt 不同采用首次非空描述；非 HTML 图片仍回退通用标签。WebView fallback 保留。静态审查，未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。
- 下一条第二类专属编号 471。

---

# 第二类最新任务：469｜合并 Canvas 链接字形的 TalkBack 虚拟节点

- 日期：2026-12-24；基线 main `16e7a7742dff530e60303f43f6531ab24db4e92a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务 468 为交互列建立虚拟节点，但 HTML producer 将一个 URLSpan 拆成逐字的 `LegadoPageHtmlColumn`；按单列逐个发布会令同一链接的每个字形都成为独立 TalkBack 停靠点。
- 修复：在当前测量行内按相同非空 linkUrl 与连续 chapter UTF-16 范围合并相邻链接字形；以整段链接文字生成单一标签，并用所有字形的最小/最大 X 坐标形成统一点击区域。节点点击仍复用原有 `onLinkClick`。
- 边界：同一行链接合并；跨行链接仍分行，图片 alt 文本仍未接入；WebView fallback 保留。静态审查，未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。
- 下一条第二类专属编号 470。

---

# 第二类最新任务：468｜Canvas 为交互元素补齐独立 TalkBack 虚拟节点

- 日期：2026-12-24；基线 main `82b563b48edfde290dfd98af0f8c3ceffc429d6e`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务 466/467 已让 Canvas 主 View 暴露可见正文描述和阅读器级翻页动作，但链接、按钮、图片、书评仍只是 Canvas 命中测试回调，没有各自独立的无障碍节点；TalkBack 无法逐个聚焦、朗读或触发这些交互。
- 修复：为 `LegadoPageReaderView` 接入 `AccessibilityNodeProvider`，按当前显示页/连续滚动可见页枚举实际交互列，使用 measured line/column 几何生成裁剪后的节点边界；分别为链接、按钮、图片和书评提供语义标签、可访问性焦点/清除焦点和点击动作。点击复用原有 `onLinkClick/onButtonClick/onImageClick/onReviewClick`，不另造交互路径；页/章节位置变化时通知无障碍树更新，节点离开可见范围时清除陈旧焦点。
- 坐标与边界：双页使用已组合的列坐标；连续滚动只公开当前 viewport 内的页面；页面翻转动画期间不发布可能错位的虚拟节点。图片当前提供通用“图片”标签，因为现有 ImageColumn 模型没有保留可供此处使用的 alt 文本；图片替代文本仍需后续从解析模型补齐。WebView fallback 保留，不删除旧 renderer。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定 provider、独立子节点、焦点/点击动作、四类回调、可见页和 measured bounds 接线。完成源码调用链静态复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。
- 边界：本任务补齐 Canvas 交互元素的独立无障碍节点，不代表 TalkBack 真机验收或完整旧阅读器等价已经完成。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 469。

---

# 第二类专属编号 467｜为 Canvas 阅读器补齐 TalkBack 翻页动作


- 日期：2026-12-24；基线 main `92218670190ad5b2ae592b4612891dd9629bfde9`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务 466 已让 TalkBack 读取正文，但 View 仍未向无障碍服务声明可滚动状态、页范围或标准滚动动作；读屏用户只能听当前页描述，无法通过 TalkBack 的标准“向前/向后滚动”手势翻页。
- 修复：Canvas View 的无障碍节点公开当前页范围（RangeInfo）、可滚动状态和仅在确实存在前/后内容时出现的标准 `ACTION_SCROLL_FORWARD/BACKWARD`。动作复用既有 `nextPage()/previousPage()`，因此普通分页和连续滚动均走原有翻页/滚动逻辑；连续滚动边界按实际 viewport 与总内容高度判断，不误报可滚动方向。
- 事件：当无障碍焦点位于阅读器且当前章节位置发生变化时发送 `TYPE_VIEW_SCROLLED`，让 TalkBack 重新读取更新后的章节/页码/可见正文；首次发布章节不发送伪滚动事件。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定标准节点动作、页范围、连续滚动边界判断和焦点滚动事件。
- 上游边界：固定上游 `PageView.kt` / `TextPage.kt` 仍提供阅读页与 measured page 语义；此处为 Android View/Accessibility host 补充，不修改上游分页或章节 UTF-16 坐标契约。
- 边界：这补齐阅读器级前后翻页的 TalkBack 标准动作，不代表链接、按钮、评论、图片的独立虚拟节点和焦点导航已完成；WebView fallback 保留，不删除旧 renderer。
- 状态：生产代码、源码契约、第二类索引、quick-start 和专属登记簿同步；静态调用链审查。未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 468。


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

# 第二类专属编号 464｜延迟书签段落失效时回退到该书签自身的 scrollY

- 日期：2026-12-24；基线 main `7518db5a82777ed81687aba577aec765eb547f67`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：书签已有 paragraph ID、WebView 尚未就绪时，延迟 onPageFinished 恢复若找不到该 ID，会回退到 `pendingScrollY`（章节级阅读位置）；原书签自己的 `fallbackScrollY` 未保留，因此可能把另一个位置写回原书签。
- 修复：为带 bookmark key 且带 paragraph ID 的待恢复请求单独保留 `pendingBookmarkFallbackY`；onPageFinished 仅在 bookmark key/chapter URL/documentVersion fence 匹配时优先使用该书签专属 Y，段落 ID 存在时仍优先按 paragraph ID + viewport offset 恢复。成功或真实 fallback 后继续回写原书签 anchor；同章节 rerender 不覆盖待恢复请求。
- 回归：扩展 `SourceChapterReadAloudHostContractTest.webViewBookmarksPersistStableAnchorsAndLegacyScrollIsNotTreatedAsNativePage`，锁定书签专属 fallback 的保存、身份 fence、消费/清理顺序及 rerender 保留。
- 上游边界：固定上游 `TextChapterLayout.kt` 消费 TextChapter 并按 UTF-16 位置测量/分页；旧 DOM 书签与 scrollY fallback 属于 Badcat Activity 兼容层，不改变上游分页契约。
- 状态：生产调用链、源码契约和第二类文档静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；WebView fallback 保留。下一条第二类专属编号 465。



# 第二类 cross-category update｜2026-12-29：第五类 WAP 章节 Canvas consumer

第五类任务15新增独立 BadcatWapReaderActivity，作为第二类既有 LegadoPageReaderView / measured Canvas pipeline 的 consumer host。它只消费 WAP 解析完成的 ChapterContent 和临时内存 Legado models，不改变 Canvas renderer、分页/source-map 核心契约或书架书籍 Room owner；不恢复已退役的正文 WebView renderer。WAP PPRule/parser/HTML projection 仍归第五类，Canvas layout/绘制仍归第二类。WAP links、跨章请求与多页抓取不因本次接入而视为完成。


# 第二类专属编号 466｜修复阅读器图片缓存竞态与 PPRule Canvas 投影边界（2027-01-02）

- BookHelp.cacheLocalImage 在等待同一图片的下载锁之后才捕获 ImageCacheFence snapshot，清理/目录迁移发生在排队期间时，旧请求可能在获锁后重新捕获新版本并把已失效图片写回缓存。现在在等待锁前捕获版本，获锁后先复核版本和文件存在状态，再执行加载；迟到写入仍再次复核 fence。
- PPRule formatter 的首段缩进只应用于已知 inline fragment；未知自定义标签（如 sectional）不再仅因标签被剥除就被当作 inline 段落缩进。Canvas parser 将 pre 纳入块边界投影，避免 pre 末尾与后续段落/文档锚点合并造成 UTF-16 offset 少 1。
- 同步修正回归契约与现行生产路径的差异：图片预览已使用 book-scoped cached file 并传递 altText；本地书籍导入/替换通过 catalog identity helper 和事务 helper 提交；批量缓存的 parser 调用为多行格式。没有删除断言或放宽功能门禁。
- 第一层 #667 暴露的其余失败（WAP host/context、Rhino transport/shared-scope、JS raw-response、页面布局等）仍需继续逐项修复；本编号不代表全部 23 项已解决。
- 本次改动需由新 SHA 的第一层 CI 复核；API28/API35 WebView E2E 仍独立跟踪。未触发第二层八类验收、未构建 APK、未访问停用服务器或修改原版 APK/原始数据。下一条第二类专属编号 467。

- #466 后续回归契约校准：本地初始目录断言定位到 loadLocalInitial；重新选择/导入断言锁定 hasSameLocalBookCatalog 与 commitLocalBookImport 事务边界；归档预检必须早于最终 archiveCopyUri 发布，但允许先写私有 staging copy。图片缓存并发测试保持两个不同书籍 key 同时持锁，避免第二个协程在计数前结束而误测为共享锁。

- #466 后续根因修正：PPRule formatter 已移除全部 HTML 标签时，Canvas parser 会进入 plain-text 分支；该分支此前只替换 NBSP，未剥除 formatter 加入的 U+3000 段首缩进和空白行。现 plain-text projection 与 HTML projection 共用等价的 Unicode 行边界规范化，折叠连续空白行并保留实际文本；现有 PPRule projection 回归覆盖该路径。
