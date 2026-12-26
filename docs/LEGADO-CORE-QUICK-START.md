# 项目快速启动与当前状态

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
- 最新任务 619：抽离旧 WebView 视口快照、段落 viewport 恢复和 UTF-16 文本锚点脚本到 LegacyReaderDomAnchorScripts，并接入 Activity 的真实 fallback/书签/高亮定位链；生命周期与 document fence 保留在 Activity。未运行验证。下一条 620。
- 前序任务 618：校准全书高亮管理与词典 Markdown 上游差异记录；修正 task589/603/595/600 过期边界，确认 Markdown setMarkdown 无自定义 button callback。未运行验证。
- 最新任务 624：修正空状态回归断言，从生产源码提取字符串本体并补齐 assertFalse 导入。
- 前序任务 623：纠正任务622的转义补丁层级，实际将空书签提示修正为单层 Kotlin newline escape。
- 前序任务 622：清空确认不再显示可能过期的异步列表缓存数量；空状态换行修复由任务623最终校正。
- 前序任务 621：书签列表读取、key 解码与排序移至后台 Executor；每页只渲染100条，上一页/下一页导航；列表刷新与 Activity 销毁均有 generation/Future 取消门禁。
- 前序任务 620：书签 JSON 导入确认后的批量 SharedPreferences put/remove/apply 移到 worker；主线程仅在写入成功后刷新和提示，保留原子合并与生命周期 fence。
- 前序任务 619：书签 JSON/Markdown SAF 导入解析、导出序列化与 DocumentProvider I/O 移到单线程 worker；主线程 Handler + generation/Activity 生命周期门禁回传结果，销毁时取消任务并关闭 Executor。
- 前序任务 618：校准全书高亮管理、Markwon Markdown/表格/图片长按等过期差异记录；固定上游确认 Markdown setMarkdown 不提供自定义按钮回调。
- 前序任务 617：修复两条书签删除路径的元数据残留；全书管理删除补齐作者，目录章节删除补齐作者、选区摘录与备注清理。
- 最新任务 616：书签管理新增版本化 JSON 备份导入；SAF 选文件、5 MiB/10,000条上限、严格 UTF-8 与 key/章节身份校验；新增 Robolectric codec 行为回归源码，整文件校验后确认合并，原样恢复 bookmarkKey 和 UTF-16/page/viewport 元数据。仅静态源码复核，未运行验证。下一条 617。
- 前序任务 615：JSON 导出保留精确 bookmarkKey，避免编辑摘录后丢失包含历史 hash 的身份。未运行验证。
- 前序任务 614：书签管理新增 JSON/Markdown 全书导出，通过 SAF 选择文件，JSON 保留 source/chapter identity、UTF-16 位置与 viewport 锚点，Markdown 导出摘录/备注。未运行验证。
- 前序任务 613：书签管理支持摘录与备注双字段多行编辑，原子更新既有 metadata，不改变书签身份或恢复锚点。未运行验证。
- 前序任务 612：替换规则匹配/替换/预览样例支持全屏多行编辑；预览样例输入/载入限制300字符并避免截断代理对。未运行验证。
- 最新任务 611：修正替换规则 @js 预览上下文检测；成员属性/对象键/字符串/注释/正则字面量不再误判，模板插值中的自由 book/chapter 引用仍 fail closed；新增词法回归源码，未运行验证。下一条 612。
- 最新任务 610：迁移完整替换规则编辑器与安全预览；选区创建和规则列表编辑共用表单，保存经原子 catalog upsert 并刷新当前章节；新增 codec/preview 单元与 catalog instrumentation 回归源码，未运行验证。下一条 611。
- 最新任务 609：迁移全书手动高亮管理；新增高亮列表搜索/备注/复制/单条删除/清空/打开章节，选区记录扩展第五字段摘录并兼容旧三/四字段，旧记录在章节正文首次加载时安全惰性补齐；Canvas 与 WebView fallback 均接入章节位置定位。静态源码审查，未运行 Gradle/JUnit/Instrumentation/API28/35/CI/APK。WebView fallback 保留。下一条 610。
- 最新任务 608：修复并行提交造成的重复605编号；将高级 HighlightStyle 字段扩展归并到602，更新601/603/589/585过期边界和 quick-start。生产代码不变。下一条609。
- 最新任务 607：点击 Canvas 手动高亮先显示快捷菜单，支持编辑样式/备注、复制、分享和精确删除；删除前校验章节身份。静态源码审查，未运行编译/测试/CI/APK。WebView fallback 保留。下一条 608。
- 最新任务 606：锁定 ReaderHighlightMarkup 只把手动 selection range 标记 isSelection=true，mapper 在标题/正文分段时保留标记，自动规则默认 false；生产代码不变。静态源码审查，未运行编译/测试/CI/APK。下一条 607。
- 最新任务 605：Canvas 手动高亮点击可重新打开同范围的样式/备注编辑器；isSelection 标记区分手动高亮与自动关键词规则，HTML 链接仍优先。静态源码复核，未运行 Gradle/JUnit/Instrumentation/API28/35/CI/APK。下一条 606。
- 最新任务 604：修正高亮备注契约测试的 Kotlin 字符串插值转义和类型断言范围；生产数据格式不变。静态源码审查，未运行 Gradle/JUnit/Instrumentation/API28/35/CI/APK。下一条 605。
- 最新任务 603：选区高亮增加可编辑备注，采用第四字段 Base64 保存；读取兼容旧三字段，编辑器预填/保存备注，备注不改变 Canvas/HTML 绘制范围。静态源码复核，未运行 Gradle/JUnit/Instrumentation/API28/35/CI/APK。下一条 604。
- 最新任务 602（后续扩展）：高亮编辑器覆盖背景/文字色、粗斜体、填充形状、下划线类型/宽度/距离、删除线、边框、强调点、阴影、自定义 ARGB、字体路径/大小/字距、水平/胶囊内边距和 reserveTextSpace；保留精确 range、备注及章节身份门禁。静态源码复核，未运行 Gradle/JUnit/Instrumentation/API28/35/CI/APK。
- 最新任务 601：选区高亮增加黄/绿/蓝/粉/橙五色 marker 样式选择与精确范围取消；重复选择同范围更新样式，切章后拒绝旧选区写入。静态源码复核，未运行 Gradle/JUnit/Instrumentation/API28/35/CI/APK。下一条 602。
- 最新任务 600：补齐 Markwon AsyncDrawableSpan 图片长按预览，命中原始 destination 后打开 PhotoDialog；HTML ImageSpan 单击预览保留，空白区域不吞默认选择/链接手势。静态源码复核，未运行 Gradle dependency resolution/编译/JUnit/Instrumentation/API28/35/CI/APK。下一条 601。
- 最新任务 599：选中文字书签按 source UTF-16 + 摘录 hash 独立存储，支持同章多条；书签管理支持备注编辑并通过显式 key 精确恢复，旧书签 key 兼容。静态源码审查，未运行编译/测试/CI/APK。WebView fallback 保留。下一条 600。
- 最新任务 598：按 pinned Legado Markwon 4.6.2 补齐词典 <md> Markdown、HTML、表格和 Glide 图片渲染；非 Markdown 保留 Jsoup/HTML ImageGetter/JS 按钮路径。静态源码复核，未运行 Gradle dependency resolution/编译/JUnit/Instrumentation/API28/35/CI/APK。下一条 599。
- 最新任务 597：修复词典图片 ImageSpan source 空值边界；修正词典/替换/书签契约测试的 Kotlin 插值转义与函数范围断言，覆盖真实多词典/图片回调调用链。静态源码复核，未运行 Gradle/JUnit/Instrumentation/API28/35/CI/APK。下一条 598。
- 最新任务 596：迁移 Legado TextSelectMenuConfig 的 bar/more 分区、排序、旧 expandTextMenu 偏好迁移及配置编辑面板；选区菜单按持久化顺序显示。静态源码审查，未运行编译/测试/CI/APK。WebView fallback 保留。下一条 597。
- 前序任务 595：词典 HTML 图片通过 GlideImageGetter/PhotoDialog 呈现，img onclick 调用 DictRule.buttonClick；后续任务598/600已补齐 Markwon 4.6.2 Markdown/表格/Glide 图片和图片长按预览。固定上游 Markdown 分支没有自定义 button callback；不作为待迁移能力。
- 最新任务 594：迁移词典 HTML 自定义 button/a/img onclick，原生按钮调用 DictRule.buttonClick，成功后重查当前词典；共用 generation fence 防止过期回调。静态源码复核，未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。下一条 595。
- 最新任务 593：Legado 词典查询升级为水平多词典标签；每个启用 DictRule 可独立查询，异步结果使用 generation + dialog/Activity 生命周期门禁，HTML/链接继续由原生对话框显示。静态源码复核，未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。下一条 594。
- 最新任务 592：选区菜单独立接入 Legado 词典，读取 appDb.dictRuleDao.enabled 并在 IO 调用 DictRule.search，HTML/链接结果进入生命周期安全的结果对话框；ACTION_PROCESS_TEXT 独立保留。修正书签测试字符串插值；静态源码复核，未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。下一条 593。
- 最新任务 591：修复选区书签误用当前 viewport、错误页索引及 selection 变量误入阅读进度的编译回归；选区按 source UTF-16 和所属页恢复，普通书签保留当前视口锚点。静态源码审查，未运行编译/测试/CI/APK。WebView fallback 保留。下一条 592。
- 最新任务 590：选区新增创建正文替换规则，默认 literal、可选正则，写入现有 FileReplaceRuleCatalog，刷新 ContentProcessor 并重载当前章节；同时修复高亮异步 refresh 的 chapter identity race 与书签回归契约。静态源码复核，未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；WebView fallback 保留。下一条 591。
- 最新任务 589：新增精确选区高亮/取消高亮，按原文 UTF-16 范围持久化，合并到 ReaderHighlightMarkup 并同时供 WebView HTML 与 Canvas HighlightRange 消费；静态源码复核，未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；WebView fallback 保留。下一条 590。
- 最新任务 588：抽取 Canvas 选区 layout UTF-16→source UTF-16 映射；选区书签使用精确原文起点；新增“从此处开始朗读”，更新现有 ReadAloudReaderSession 并调用前台 ReadAloudPlaybackService paragraph queue。静态源码复核，未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；WebView fallback 保留。下一条 589。
- 最新任务 587：Canvas 选区可保存为现有章节书签，按 selection UTF-16 起点映射到原文位置，并在书签管理显示/删除选中文字摘录；静态源码复核，未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。WebView fallback 保留。下一条 588。
- 最新任务 586：Canvas 选中文字菜单新增 Legado TTS 朗读、浏览器搜索与 ACTION_PROCESS_TEXT 词典/外部工具处理；Activity 销毁时释放 TTS。静态源码复核，未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；WebView fallback 保留。下一条 587。
- 最新任务 585：Canvas 正文选中文字菜单迁移复制、本书内搜索和系统分享；搜索对话框接收可编辑的选区初始词；仅静态源码复核，未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK，WebView fallback 保留。下一条 586。
- 最新任务 584（前序）：修复 Canvas 高亮强调点与 underline/strike/box 不跟随标点压缩字形 drawOffset 的错位；强调点与装饰线/边框统一采用实际 Canvas glyph origin，并防止不同偏移列错误合并装饰 run。新增 Bitmap/Canvas 回归源码，未运行编译/测试，WebView fallback 保留。下一条 585。
- 最新任务 583：修复 Canvas 高亮同时启用 emphasis 与 underline 时强调点被错误抑制；恢复 pinned HighlightStyle/HighlightDraw 的可组合语义，Canvas 强调点和下划线分别绘制，新增真实 Bitmap/Canvas 组合回归源码，未运行编译/测试，WebView fallback 保留。下一条 584。
- 前序任务 582：将高亮 markup 的 `text-underline-offset` 接入 native CSS parser、measured HTML column 和 Canvas underline y-coordinate；支持 auto/0/px/pt/em/%、正负偏移，em/百分比按实际 run 字号换算，不改变 glyph metrics、分页和 source map。回归源码已补，未运行编译/测试，WebView fallback 保留。
- 前序任务 581：将 CSS `text-decoration-line` longhand 接入原生 CSS profile、HTML Spanned parser、measured HTML column 和 Canvas 既有 underline/overline/strike 绘制；支持 none 与不重复的三种已实现线型组合，保留 color/style/thickness longhand，`text-decoration` shorthand 仍重置其 longhands。回归源码已补，未运行编译/测试，WebView fallback 保留。
- 前序任务 580：迁移 CSS `text-decoration-thickness` 到 Canvas，支持 px/pt/%/0/auto，`from-font` 暂时 fail-closed（缺少字体专属装饰度量）；百分比按测量 run 实际字号换算，shorthand 重置此前 thickness，后续 longhand 可覆盖。回归源码已补，未运行编译/测试，WebView fallback 保留。
- 前序任务 579：修复 HTML CSS parser 中 text-decoration shorthand 对先前 text-decoration-style/color longhand 的重置语义；shorthand 后的 longhand 仍可覆盖。新增 Android parser 回归源码，未运行编译/测试，WebView fallback 保留。
- 前序任务 578：迁移 CSS text-decoration-style 的 solid/dotted/dashed 到 Canvas；CSS profile 与 HTML parser 通过无度量 marker 将样式传到 measured column，Canvas 使用 DashPathEffect 绘制点线/虚线；double/wavy 与未归属 style 声明 fail-closed。回归源码已补，未运行编译/测试，WebView fallback 保留。
- 前序任务 577：迁移 CSS text-decoration-color 到原生 Canvas，支持可解析颜色与 currentColor；要求同一元素声明 decoration 线型，未支持继承/复杂嵌套继续 fail-closed。回归源码已补，未运行编译/测试，WebView fallback 保留。
- 前序任务 576：迁移 CSS text-decoration overline 到 Canvas，支持与 underline/line-through 组合及同级 none 清除；同步修复 textIndentEm 累加变量遗漏。回归源码已补，未运行编译/测试，WebView fallback 保留。
- 前序任务 575：迁移 CSS text-indent 百分比，按 HTML 容器宽度换算首行缩进；续行不缩进，UTF-16 source map 不变。修复 parser 遗漏的 em accumulator 见任务576。回归源码已补，未运行编译/测试，WebView fallback 保留。
- 前序任务 574：迁移 CSS text-indent 的 em 单位，按元素实际继承/本级字号换算首行缩进；续行不缩进，UTF-16 source map 不变。回归源码已补，未运行编译/测试，WebView fallback 保留。
- 前序任务 573：迁移 HTML/CSS 段落 text-align:justify 到 Canvas：块级段落的非末行按可用宽度分配空格/字间距，末行保持自然对齐；RTL/混合双向文本与 inline justify fail-closed 回退 WebView。生产与 Android/JVM 回归源码已补，未运行编译/测试，WebView fallback 保留。
- 前序任务 572：迁移固定上游按书籍保存的翻页动画选择：阅读工具新增默认/覆盖/滑动/仿真/连续滚动/无动画选项，写回 Book.config.pageAnim 并重排当前 Canvas；旧连续滚动偏好仅在书籍未显式设置动画时兼容生效。仅静态源码复核，未运行编译/测试，WebView fallback 保留。
- 最新任务 571：修复 Canvas 阅读 View 的 Android 类型导入缺口：补入 `android.view.ViewConfiguration`，删除重复 `ReadBookConfig` import，并在既有 ReaderView contract 锁定该导入；仅静态源码复核，未运行编译/测试，WebView fallback 保留。下一条 572。
- 最新任务 570：修正 569 自动翻页暂停 owner API 重构后两处过期回归断言：disabled touch contract 改断言只释放 touch owner；自动翻页宿主 contract 改断言 lifecycle/Dialog/touch 三类新 API。仅静态源码核对，测试未运行，WebView fallback 保留。下一条 571。
- 最新任务 569：自动翻页暂停改为按 Dialog 实例、触摸和 SourceChapterActivity 生命周期分别持有 owner；嵌套菜单关闭只释放自身，目录未加载不再遗留暂停；移除详情 Activity 中误引用阅读 View 的生命周期代码。固定上游 AutoPager 与实际调用链已核对，生产和回归源码已更新；静态复核，测试未运行，WebView fallback 保留。下一条 570。
- 最新任务 568：禁用阅读 View 时拒绝物理触摸和根节点 TalkBack 前/后翻页；清理进行中的选择/书签/翻页/滚动手势并恢复被触摸暂停的自动翻页；root 的 AccessibilityEvent/NodeInfo 均隐藏 scroll actions，执行入口二次校验。静态源码审查，验证 NOT RUN；WebView fallback 保留。下一条 569。
- 前序任务 567：禁用阅读 View 时，Canvas TalkBack 虚拟子节点不再暴露 ACTION_CLICK，provider 执行入口再次检查宿主 isEnabled，防止陈旧节点绕过 disabled 状态调用业务 callback；扩展 ReaderView contract。仅静态源码审查，验证 NOT RUN；WebView fallback 保留。
- 前序任务 566：修复阅读设置返回后 TalkBack 虚拟节点缓存旧 clickability 的问题；可访问性快照包含 ID/label/isClickable/isEnabled，阅读 Activity onResume 在文档刷新后重读节点语义并按差异发送 content-changed；扩展 ReaderView contract。生产代码/回归源码已更新，精确 SHA 第一层验证待执行；WebView fallback 保留。下一条 567。
- 前序任务 565：修复禁用图片点击模式下的 TalkBack 节点语义；图片 alt 节点仍可聚焦朗读，但只有 pinned clickImgWay 策略与对应 callback 允许时才声明可点击/暴露 ACTION_CLICK；扩展 ReaderView contract。仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；WebView fallback 保留。
- 前序任务 564：修复本书内搜索在无标题章节合成 paragraphIndent 后的 anchor 重建与 Canvas UTF-16 映射偏移；每条 hit 保存有界 searchPrefix，不复制章节正文；方向锚点和结果恢复/Canvas 映射统一使用完整前缀，新增 JVM/Activity contract 回归；验证未运行。
- 最新任务 563：修复本书内向上搜索跨章节时每章内部结果未逆序的问题；按 pinned UP 语义保留章节逆序、每章命中逆序与原 matchOrdinal，新增 JVM/Activity contract 回归；仅静态审查，验证未运行。下一条 564。
- 最新任务 562：修复 WebView fallback onPause 同步重复触发与 DOM 锚点竞态：DOM 视口回调和 500ms 兜底共用一次性 completion，确保只执行一次本地保存/云同步；回调异常、无可见段落或 stale fence 也会完成。新增 JVM completion 回归与 Activity contract；验证未运行。下一条 563。
- 最新任务 561：九宫格 action 12 接入 Legado 阅读进度保存/云同步：Canvas sourceLayoutMap 与 WebView 段落锚点统一为原文 UTF-16；Room Book 进度持久化并触发 SAVE_READ；按 pinned ReadBook.syncProgress 比较本地/云端进度，支持上传、用户确认恢复、release build 的 WebDAV 网络恢复监听及 onPause 同步（debug 仅本地持久化；手动 action 12 可显式同步）。新增同步决策 JVM 测试与 Activity contract；验证未运行。下一条 562。
- 最新任务 559：九宫格 action 8 接入本机章节正文编辑 override：按 source/book/chapter/index 稳定键持久化，加载时覆盖 processed ChapterContent，清空图片锚点/分页 URL 以避免旧偏移错配；可一键恢复源正文并强制重载。action 9 替换规则开关已接入；11/12 仍待迁移。新增 Activity contract；验证未运行。下一条 560。
- 最新任务 558：补齐九宫格 action 9 替换规则开关：读取持久化 Legado Book，切换 ReadConfig.useReplaceRule，更新 Room，刷新 ContentProcessor.upReplaceRules，并强制重新处理当前章节；失败回滚开关状态。action 8/11/12 仍待迁移。新增 Activity contract；验证未运行。下一条 559。
- 最新任务 557：迁移 Legado pull-to-toggle-bookmark 手势，保留 AppConfig 开关、touchSlop/阈值、章节顶部连续滚动候选、拖动偏移/回弹；toggle 同时清理精确 index key 与身份可确认的 legacy URL key；多指触摸取消候选，不误删重复 URL 章节。新增 gesture JVM 回归与 Activity/View contract；验证未运行，WebView fallback 保留。下一条 558。
- 最新任务 556：迁移 Canvas 自动翻页（EInk 定时、分页渐进揭页、连续滚动速度推进），新增速度菜单和生命周期；submit/clear/chapter-load/TTS 会停止，Activity 后台暂停/前台恢复，阅读工具/速度/朗读/目录对话框暂停并在关闭后恢复。Task555 动作11/13语义已纠正。新增时钟 helper JVM 回归与 Activity/View contract；验证未运行，WebView fallback 保留。下一条 557。
- 最新任务 555：Canvas tap 区从固定边缘/中心扩展为 Legado 九宫格，读取九个 clickAction 与 pageTouchClick，保留链接/图片/按钮 hit-test 优先级；接入章节导航、TTS 段落、书签、目录、搜索和朗读控制。正文编辑/替换规则开关/进度同步三个动作仍未迁移，明确提示而不伪报。新增 zone JVM 回归与 Activity/View contract；验证未运行，WebView fallback 保留。下一条 556。
- 最新任务 554：迁移固定 Legado 自定义上一页/下一页键、PageUp/PageDown/Space、长按 repeat 与鼠标/旋钮滚轮至 Canvas/按需 WebView fallback；连续滚动复用 Canvas scrollOffset/Scroller。静态复核覆盖 prev-first 冲突、Activity contract 字段定位、stale post 清理与 no-animation wheel 的 TTS detach 顺序。新增 JVM key mapping 与 Activity/View contract；验证未运行，WebView fallback 保留。下一条 555。
- 最新任务 553：Canvas 进度条按 source UTF-16 长度计算百分比，并将拖动目标经 sourceLayoutMap 映射到布局坐标后调用 showLayoutPosition；映射缺失时保留 page-index fallback。新增 Activity 接线契约；仅静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。下一条 554。
- 最新任务 552：过期 WebView 页面回调在 URL 不匹配时不再递增净化注入 generation，避免旧回调使当前页面 ticket 失效、遗留临时 JavaScript=true；新增 JVM 回归证明当前 ticket 仍可恢复原始设置。仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。下一条 553。
- 前序任务 551：隔离 WebView 净化注入同步异常；adapter 在注入失败时完成 lifecycle ticket 并恢复原始 JavaScript 设置，Activity 捕获可选净化异常后继续书签/进度/DOM 锚点恢复。新增 lifecycle JVM 回归与 Activity 接线契约；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。
- 前序任务 550：校准 `onLegacyReaderPageFinished` 契约中的身份 fence 断言，检查 documentVersion → callback URL → 当前 WebView URL → completed 的实际顺序，不再要求过期的简化条件。仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。
- 前序任务 549：修正 WebView host 迁移后过期的阅读器契约测试；创建/挂载、页面完成回调、DOM/书签/进度恢复和销毁断言均指向 LegacyReaderWebViewHost 与 Activity 的真实 onLegacyReaderPageFinished 调用链。仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。承接任务 550。
- 前序任务 548：`LegacyReaderWebViewHost.destroy()` 先关闭回调入口，再从父 ViewGroup 移除 WebView，随后 stopLoading、clearHistory、destroy；各清理步骤独立容错。扩展销毁顺序契约；仅静态源码复核，NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。承接任务 549。
- 前序任务 547：`LegacyReaderWebViewHost` 增加销毁状态门禁；销毁后不再转发触摸、滚动或 page-finished 回调，destroy 幂等且先关闭回调入口再分别清理 WebView。补充 Activity host 生命周期契约；静态源码复核，NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。承接任务 548。
- 前序任务 546：把仅供旧内容 fallback/历史锚点迁移使用的 WebView 创建、滚动/触摸回调、WebViewClient 与安全配置抽离到 `LegacyReaderWebViewHost`；阅读 Activity 只接入 host 并处理业务回调，销毁统一交给 host。WebView 未删除，仍作为隔离的按需兼容宿主；新增 Activity 接线契约。静态审查，NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。承接任务 547。
- 前序任务 545：补齐旧版阅读进度/书签仅保存 scrollY 时的 Canvas 迁移。缺少可解析 source UTF-16/段落锚点时，先按需恢复一次旧 WebView DOM 视口并写回稳定段落锚点，再重试 Canvas；像素书签统一经过带 chapter/document fence 的旧书签恢复与原 key 锚点回写。新增迁移决策 JVM 回归及 Activity 接线契约；静态审查，NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。
- 前序任务 544：修复离线目录回退忽略 reverseBookToc 的问题。在线目录刷新失败时，持久化目录现先按章节 index 排序，再按书籍 reverseToc 配置反转，并排除卷标题；离线上一章/下一章顺序与正常在线目录保持一致。生产 loadInitial 回退链、纯 JVM 排序回归与 Activity 接线契约已补；仅静态审查，测试 NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。
- 前序任务 543：普通正文 CSS 的 font-style 仅接受 normal/italic；样式表及 inline CSS 中 plain/带角度 oblique 不再错误映射成 italic，改为 fail-closed 保留 WebView。新增 Android instrumentation，NOT RUN；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。
- 前序任务 542：原生 @font-face 的 font-style 仅接受 normal/italic；oblique 及带角度 oblique 不再错误映射成 italic，改为 fail-closed 保留 WebView。新增 JVM 回归，NOT RUN；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。承接任务 543。
- 最新任务 541：原生 @font-face 仅接受已实现的 family/src/weight/style 与标准 font-display 描述符；unicode-range、font-stretch、font-feature/variation、size-adjust、ascent/descent override 等未实现字体匹配/度量条件不再被静默忽略，改为 fail-closed 保留 WebView。新增 JVM 回归，NOT RUN；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]。下一条 542。
- 最新任务 540：外来内容状态改为按名称匹配的 SVG/MathML 根栈；不匹配的 `</math>`/`</svg>` 不再提前退出 foreign content，避免伪 base/link/style 混入 HTML 文档资源和 CSS 顺序。新增 JVM 回归覆盖两种反向错配及真实资源顺序；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留；后续由任务 541 承接。
- 最新任务 539：CSS HTML5 结构事实与共享 HTML 活动文档扫描边界对齐，排除 scripting-enabled noscript 惰性子树；noscript 元素自身仍保留父级结构，子树伪标签不参与 native CSS selector/兄弟计数/rewrite。新增 Android instrumentation 回归，NOT RUN；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 540。
- 最新任务 538：CSS 结构事实改用 Jsoup 1.23.2 HTML5 parser + source ranges，只计算活动 HTML 树真实元素兄弟/子节点，并以原始 DOM 状态保留 script/style 的非空语义；rewrite pass 仅处理活动 HTML 标签，并按 HTML5 父节点 source offset 重整元素栈以处理隐式闭合；隐式 html/body 包装无法无损映射时 fail-closed，注释、raw-text、template、SVG/MathML 伪标签不再污染结构选择器。新增 Android instrumentation，NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 539。
- 最新任务 537：CSS 属性存在性预检（style/class/id）改用共享 HTML tokenizer 确认的活动元素属性；注释、script 字符串、template、SVG/MathML 伪属性不再误触发 CSS 预处理或 WebView fallback；真实 class 无内嵌 CSS 仍 fail-closed。新增 Android instrumentation，NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 538。
- 前序任务 536：内嵌 CSS 收集统一使用共享 HTML 活动资源扫描器；注释、script、template、SVG/MathML 中的伪 style 不再污染 native CSS cascade；所有 style/script raw-text 正文按原文 offset 剥离，扫描不确定时回退 WebView。新增 Android instrumentation，NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 537。
- 最新任务 536：内嵌 CSS 收集统一使用共享 HTML 活动资源扫描器；注释、script、template、SVG/MathML 中的伪 style 不再污染 native CSS cascade；所有 style/script raw-text 正文按原文 offset 剥离，扫描不确定时回退 WebView。新增 Android instrumentation，NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 537。
- 最新任务 535：修复原生 CSS `text-decoration:none` 对同一元素 TagSoup 下划线/删除线的覆盖；仅允许 native 支持的 none/underline/line-through token，overline 与非法组合 fail-closed 回退 WebView。新增 JVM projection 与 Android Spanned exact-range regression；NOT RUN，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 536。
- 前序任务 534：补齐用户 CSS `text-decoration: underline line-through` 经 native CSS projection、Spanned、HTML measured column 到 Canvas 的端到端 instrumentation 回归；断言 underline/strike 标记与 source UTF-16 round-trip。生产代码未改；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 535。
- 前序任务 533：全屏图片预览保留 alt 原文，PhotoView contentDescription 不再 trim；URL 入口只拒绝空字符串，保留 NBSP 与 Task532 HTML URL 边界一致。扩展 ReaderImagePreviewContractTest；NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 534。
- 最新任务 532：统一图片 URL 输入规范化，只剥除首尾 C0 控制字符/U+0020，保留 NBSP；图片预取、alt key、ImageSpan、source map、普通文本 img 与 Canvas 使用同一 src。alt 保留已解码原文空格，只有空字符串/缺失时回退；新增 parser/Canvas/accessibility 回归源码，NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 533。
- 最新任务 531：Android Html.fromHtml/TagSoup 的 ImageGetter 与 ImageSpan source 不再直接信任平台实体解码；按共享 HTML tokenizer 的活动 img occurrence 规范化 ImageSpan source，并用同一 canonical src 回填 Drawable 尺寸、source-layout map 与 alt occurrence。&sol;、&amp;sol;、尺寸与 Canvas ImageColumn instrumentation 已补，NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，不匹配时 fail-closed，WebView fallback 保留。下一条 532。
- 前序任务 530：HTML Spanned parser 的 CSS 属性、inline style、图片 source→ImageSpan 映射与 fragment id/name 锚点统一复用资源 tokenizer 的属性解析和完整实体解码；CSS class/~= token 按 HTML ASCII whitespace 切分。新增 Android parser instrumentation，NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 531.
- 前序任务 529：图片尺寸预取与 alt occurrence 改为直接消费共享 HTML tokenizer 的 decoded attributes Map，统一完整命名/数字字符引用解码与重复属性 first-wins，避免 src/alt side-channel 和图片请求 key 分歧。新增 Android parser instrumentation，NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 530。
- 前序任务 528：原生 HTML 图片源预取与 alt occurrence 收集改为复用共享 HTML tokenizer；注释、script/style/raw-text、noscript、template、SVG/MathML foreign content 和 plaintext 后的伪 img 不再触发图片尺寸请求或污染重复 src 的 alt 队列。新增 Android parser instrumentation，NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 529。
- 前序任务 527：修正 HTML `<base>` 的 first-href 选择语义；第一个带 `href` 属性的 base 即使值为空/boolean/解码后仅含 C0 空白也生效，空 URL reference 回落当前章节文档 URL，不再错误采用后续 base。无 href 属性的 base 仍跳过；新增 JVM 回归，NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 528。
- 前序任务 526：CSS media classifier 不再使用 Unicode `trim()/isBlank()`；只按 CSS ASCII whitespace（TAB/LF/FF/CR/SPACE）修剪输入与逗号分支，NBSP 不再被误当空格而把非法 media 伪装成 screen。link/style/@import/@media 共用分类器，新增 JVM 回归，NOT RUN；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 527。
- 最新任务 525：统一 HTML 资源属性字符引用解码；所有属性值在 tokenizer 中经现有 Jsoup 1.23.2 `Parser.unescapeEntities(value, true)` 解码完整命名/数字实体，覆盖 rel/media/href/base，移除仅处理五种实体且只用于 href/base 的局部 decoder。新增 JVM 回归，NOT RUN；Jsoup API 源码已核对，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 526。
- 最新任务 524：将资源标签属性解析从 Unicode `\s` 正则/last-wins Map 改为 HTML ASCII token scanner；NBSP 保留在未加引号属性值中，rel token 仅按 ASCII 空白分隔，重复属性 first-wins，属性名中的斜杠不制造伪 disabled。base/link/style media/rel/href 与 disabled 请求过滤及最终 stylesheet 顺序共用解析器；新增 JVM 回归，NOT RUN；静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 525。
- 最新任务 523：修正 Task522 属性扫描器把 Unicode isWhitespace 当作 HTML 空白的偏差；仅 TAB/LF/FF/CR/SPACE 可分隔 HTML 属性，NBSP 在未加引号属性值内不得伪造 disabled。共享检测同时约束 CSS 请求和 ordered stylesheet；新增 JVM 回归，NOT RUN；静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 524。
- 前序任务 521：隔离 SVG/MathML 外来内容中的伪 HTML 文档 base/link/style；共享 scanner 仅从活动 HTML、非 template/foreign 命名空间收集资源，仍跳过 foreign style raw-text；覆盖 base 选择、CSS href 与最终样式顺序的 JVM 回归，NOT RUN；仅静态源码/固定上游复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。
- 前序任务 520：修复 HTML raw-text 结束标签识别与属性引号扫描边界；按 HTML ASCII whitespace/solidus/`>` 边界识别带属性 appropriate end tag，quoted `>` 不提前结束，属性反斜杠不转义引号；新增 JVM 回归，NOT RUN；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。
- 前序任务 519：修复 scripting-enabled HTML `noscript` raw-text 内容中的伪 base/link/style 被误识别为文档资源；将 noscript 纳入 raw-text 跳过分支，新增 JVM 回归并保留元素后的真实资源顺序；NOT RUN；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 520。
- 前序任务 518：修复嵌套 HTML `template` 惰性内容中的 base/link/style 被误认成活动文档资源；跟踪模板嵌套深度，忽略模板内资源，保留模板外资源顺序；新增 JVM 回归，NOT RUN；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。
- 前序任务 517：修复 HTML `plaintext` 元素后的文档尾部被继续扫描、导致伪 base/link/style 被误认成真实资源；确认 HTML 命名空间后终止扫描，外来内容不确定时 fail-closed；新增 JVM 回归，NOT RUN；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。
- 前序任务 516：修复外部 CSS 资源提取将 HTML 注释和 script/raw-text 中的标签形文本误认作真实资源；统一 base/link/style 提取与文档顺序扫描，新增 JVM 回归，NOT RUN；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 517。
- 前序任务 515：修复 HTML 同一 src 重复图片共享第一条 alt 的缺陷；parser side-channel 改为按 source 保存 occurrence alt 列表并保留缺失 alt 槽位，HTML producer 按 ImageSpan 出现次数分配给对应 inline/standalone ImageColumn。新增 parser Android 回归、HTML producer instrumentation 与 reader contract，NOT RUN；仅静态源码/固定上游契约复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 516。
- 前序任务 514：修复 Canvas 主 View 图片 alt 朗读遗漏上游规范化字符 `祢`，并修正多张图片按升序扩展 alt 时导致后续 UTF-16 placeholder offset 漂移的问题；识别 `袮/祢/꧁/U+FFFC`，按反向坐标替换。新增多图片/emoji UTF-16/HTML 与评论占位符 JVM 回归并扩展 reader contract，NOT RUN；仅静态源码/固定上游契约复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 515。
- 前序任务 513：修复 Task511 ReaderImagePreviewContractTest 中未转义字面 `$it` 导致 Kotlin 模板解析失败的问题，并用数量断言锁定 onImageClick/onImagePreview 两处都传入 column.altText；评论图片旧调用保持不变。仅静态测试源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 514。
- 前序任务 512：修复 Canvas 主 View 的 TalkBack 正文描述仍朗读图片占位符/通用“图片”的问题；按 measured ImageColumn.chapterStart UTF-16 位置将 inline/HTML 占位替换为 alt，standalone image 输出 alt，无 alt 保留通用回退。新增 JVM helper 回归并扩展 reader contract，NOT RUN；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 513。
- 前序任务 511：修复正文图片全屏预览弹窗丢失 alt 无障碍描述的问题；ReaderImagePreview.show 增加可选 imageDescription，章节兼容预览与直接预览都传入 column.altText，PhotoView 用真实 alt 构造 contentDescription，无 alt 时保留旧默认标签。新增 preview contract，NOT RUN；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 512。
- 前序任务 510：修复普通 TEXT 正文图片 alt 在 ImageReference 到 measured ImageColumn 的 inline/standalone 两条生产路径中丢失；复用 HTML parser 已解码 alt 收集器，并接入 TalkBack 虚拟节点 label。新增 planner JVM、producer instrumentation 与 reader contract，NOT RUN；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 511。
- 前序任务 509：修复 TalkBack mode 4 等待第二次 ACTION_CLICK 导致脚本无法触发的问题；在同一图片点击策略中增加 semantic activation 入口，遵守 clickImgWay 但不读取/污染物理触摸双击计时；触摸仍保留 300ms 防抖。新增 policy JVM 回归并扩展 reader contract，NOT RUN；仅静态源码/平台语义复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 510。
- 前序任务 508：修正图片预览/脚本 callback 缺失时仍伪报 ACTION_CLICK 成功，以及双击首击仅被物理触摸消费却被 TalkBack 报为已点击的问题；抽取生产实际调用的 `LegadoPageImageClickDispatch`，区分物理触摸消费与无障碍语义动作。新增 JVM dispatch 回归并扩展 reader contract，NOT RUN；仅静态源码/上游语义复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 509。
- 前序任务 507：同步 Task504–506 的外部链接确认与图片无障碍点击迁移事实到 `02-READER-418.md` 退役审计和项目完成清单实现记录；不修改验证结果段落，不宣称测试通过。文档同步，未运行验证/构建/CI；[skip ci]，WebView fallback 保留。下一条 508。
- 前序任务 506：修正无障碍 ACTION_CLICK 对被策略忽略的图片仍无条件返回成功并发送 TYPE_VIEW_CLICKED 的问题；分派器返回实际执行结果，仅成功执行回调才发送点击事件，禁用/无脚本双击忽略不再伪报成功。新增 reader contract，NOT RUN；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 507。
- 前序任务 505：修复 TalkBack 图片节点 ACTION_CLICK 绕过 `clickImgWay` 的问题；触摸与无障碍点击共用 `LegadoPageImageClickPolicy`，尊重预览/兼容/禁用/双击/默认模式与统一防抖状态。新增 reader contract，NOT RUN；仅静态源码/上游语义复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 506。
- 前序任务 504：修复 Canvas 外部正文链接直接 ACTION_VIEW、绕过旧阅读器确认页的问题；外部 HTTP(S) 目标改走 `SourceOpenUrlConfirmActivity(uri)`，经 URL policy 与用户确认后才打开；同文档锚点/目录内跳章不变。更新 link contract，NOT RUN；仅静态源码/上游语义复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 505。
- 前序任务 503：在 ReaderSettingsActivity 增加图片点击方式选择，提供默认脚本、点击预览、兼容、禁用、双击脚本五种模式，并写入既有 default SharedPreferences `clickImgWay`，与 AppConfig/Canvas 运行时读取同一 key。新增设置持久化 contract，NOT RUN；仅静态源码复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 504。
- 前序任务 502：修正 Task501 双击模式在无 click 脚本时错误消费第二击的问题；按 pinned `ContentTextView.click()` 语义，仅首击消费，第二击无脚本时交回页面点击/翻页处理。新增纯 JVM 回归，NOT RUN；仅静态源码/上游语义复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 503。
- 前序任务 501：按固定上游 `ContentTextView.click()` 迁移 Canvas 图片点击模式：模式 1 预览、模式 2 兼容回调及 300ms 防抖、模式 3 禁用、模式 4 双击脚本、默认模式脚本点击；AppConfig 读取既有 `clickImgWay` 偏好，Canvas 与 Activity 分离预览/脚本回调。新增纯 JVM policy 测试与生产接线 contract，源码已补，NOT RUN；仅静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 502。
- 前序任务 499：修复无障碍翻页在同步 `onPageChanged` 之前解绑 TTS follow 的时序问题；先预检章节/页数据、动画与滚动忙碌状态、viewport 和可见页，再解绑跟随/清理高亮并执行 next/previous，避免同步进度与朗读会话快照先于解绑提交。Task500 进一步确保连续滚动预检与真实翻页共享精确目标算法。更新 reader contract；仅静态源码/Activity 调用链复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 500。
- 前序任务 498：修复 TalkBack/无障碍 ACTION_SCROLL 翻页绕过触摸导航回调的问题；曾在成功翻页后复用 `onUserPageNavigation`，解除 TTS 跟随并清理旧高亮；Task499 进一步将解绑时序提前到可能同步派发的进度回调之前。新增 reader contract；仅静态源码/Activity 接线复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 499。
- 前序任务 497：修复 TTS 进度回调缺少章节身份的问题；registry 将 session 快照的 chapter URL/index 与 UTF-16 位置一并传给 Activity，主线程执行时校验章节身份，丢弃切章前排队的迟到回调。扩展 registry 单测与 Activity contract；仅静态源码/上游契约复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 498。
- 前序任务 496：修复 TTS progress host 回调直接触碰 Canvas View/UI 的线程边界缺口；所有进度同步先切回 `mainHandler`，在执行时再次检查 Activity 生命周期与 follow 状态，用户手动导航后已排队的旧回调会被丢弃；native layout 缺失时清理旧高亮/pending restore。新增 SourceChapterReadAloudHost contract；仅静态调用链复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。其线程封送修复由 Task497 补齐章节身份门禁。
- 最新任务 495：修复首次布局消费 pending UTF-16 锚点时误报恢复成功的问题；LayoutPosition 分支现在传播 `scrollToLayoutPosition()` 的实际结果，锚点因 measured geometry 变化而失效时，`onSizeChanged()` 会执行既有 viewport resize offset preservation，而不再跳过回退。新增 reader contract；仅静态源码/固定上游契约复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。前序任务 495。
- 最新任务 494：修复 Task491 遗留的朗读 latest-wins contract 过期断言；断言现匹配 Task492 的 `?: run { clearReadAloudPosition(); return }` 清理分支，以及 Task493 的 `boundedSourcePositionUtf16` 页表查询，不再要求已废弃的 `sourcePositionUtf16` 调用。生产代码未改；仅静态源码/固定上游契约复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。前序任务 494。
- 前序任务 493：修复 TTS 越界坐标被 source-map clamp、却仍以原始值查询页表导致高亮位置与自动跟随分离的问题；统一使用 `boundedSourcePositionUtf16` 驱动 source→layout 映射和 page-offset lookup。新增 reader contract；仅静态源码及固定上游 `TextPage.containPos()` 坐标契约审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。
- 前序任务 491：修复朗读跟随调用方早于 `scrollToLayoutPosition()` 的 source-map/page-table 早退绕过 latest-wins 清理的问题；`setReadAloudPosition()` 入口先取消旧 pending，映射失败或页表无对应页时旧目标不会在首次布局时复活。新增 reader contract；仅静态源码/固定上游契约审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 492。
- 前序任务 490：修复连续滚动恢复请求的 latest-wins 缺口。新 `scrollToLayoutPosition()` 请求在任何章节/测量页/UTF-16 锚点校验及提前返回前，先取消旧 pending target；因此后到的无效书签/朗读锚点不会让更早的有效目标在首次布局时意外复活。新增 reader contract；仅静态源码/固定上游契约审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 491。
- 最新任务 489：收紧 Task488 的 pending layout anchor：先在 measured chapter pages/lines 中验证 UTF-16 位置确实可定位，再允许零 viewport 排队；空页或越界/无匹配锚点立即返回 false，避免首次布局后静默丢弃却提前报告成功。新增 reader contract；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。后续任务 490 已接续。
- 最新任务 488：修复连续滚动阅读器在首次布局前恢复书签/阅读位置会被首次 resize 覆盖的问题；page index 与 UTF-16 layout anchor/viewport offset 统一暂存为 latest-wins pending target，首次正高度 onSizeChanged 优先消费，章节替换/清空清理旧目标，页面恢复按 maxOffset clamp，并在恢复落地后回调实际阅读位置。扩展 reader contract；仅静态源码/固定上游契约审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。后续任务 489 已接续。
- 最新任务 487：修复章节先到、View 尚未测量时 TalkBack 查询导致零高度传入 maxOffset/visiblePages 的崩溃路径；未布局时虚拟目标为空、事件/RangeInfo 安全归零、可见页范围回退当前页。reader contract 已补。仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。后续任务 488 已接续。
- 最新任务 486：修复连续滚动单页超高内容被 `pageCount <= 1` 误判为不可滚动的问题；单页限制仅用于离散翻页，连续滚动按真实 maxOffset 暴露 TalkBack 滚动状态/动作。reader contract 已补。仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 487。
- 最新任务 485：统一短末页最大滚动边界为内容总高减 viewport，避免章节尾部空白；滚动动作、fling/clamp、AccessibilityEvent 与节点 RangeInfo 使用同一 maxOffset；连续滚动 from/to index 报告首末可见测量页，isScrollable 按真实可导航状态判断。新增 geometry 与 reader contract 回归源码。仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 486。
- 最新任务 484：补齐 `TYPE_VIEW_SCROLLED` 事件元数据：连续滚动提供真实 offset/max offset，离散翻页提供 pageIndex/总页数范围，并填充 itemCount、from/to index、scrollable 与 X/Y 范围；reader contract 已补。仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 485。
- 最新任务 483：修复 viewport resize 后 TalkBack 虚拟子节点仍持有旧屏幕 bounds 的缺口。`onSizeChanged()` 保留原阅读进度回调隔离，重算连续滚动视口后强制发送窗口内容变更，并在存在无障碍焦点时发送滚动事件；抽出的 viewport 无障碍维护 helper 同时服务普通滚动，不重复触发进度回调。reader contract 已补；仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 484。
- 最新任务 482：修复连续滚动时阅读锚点未变化便提前跳过 TalkBack 虚拟节点维护的问题。每次滚动通知都重新检查当前虚拟目标/焦点；目标集合或标签变化时发送窗口内容变更，连续滚动 offset 变化时发送滚动事件；阅读进度回调仍仅在页码/UTF-16 锚点变化时触发。换章/清章重置快照。扩展 reader contract；仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。
- 最新任务 481：修复 Task480 遗漏的 reader contract 旧排序断言。生产已按 `LegadoPageAccessibilityOrder.Key(position, identity)` 排序，但 contract 仍要求已不存在的 `sortedBy { it.sortPositionUtf16 }`，该测试运行必失败；现改为锁定新排序接线并拒绝旧表达式。仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 483。
- 最新任务 480：TalkBack 节点按 UTF-16 位置、语义类型/range、immutable occurrence 与语义字段确定性排序，避免同起点目标受链接分组追加顺序或首次 viewport ID 分配顺序影响；并修正 Task479 遗留的过期 contract 字符串断言。新增 helper JVM 回归与生产接线 contract。仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 481。
- 最新任务 479：同坐标且语义字段完全相同的不同 measured column 增加 immutable chapter occurrence 身份（page/line/column）；图片/按钮/评论/无 URLSpan HTML fallback 不再合并；原始 URLSpan 仍按 URL + span range 合并，避免 viewport glyph 改变链接 ID。新增 helper JVM 与 reader contract 回归源码。仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 480。
- 前序任务 478：同坐标无障碍目标改用章节生命周期语义 ID registry；按类型、完整 UTF-16 范围及 URLSpan/图片/按钮/评论语义字段区分，viewport 离开/重入复用同一 ID，仅换章/清章清空映射但不回收旧 ID。新增 helper JVM 回归覆盖同坐标唯一性、重入稳定性和换章重置；reader contract 锁定生产接线。仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；[skip ci]，WebView fallback 保留。下一条 479。
- 前序任务 477：TalkBack 虚拟节点 ID 改为完整章节 UTF-16 坐标 + 1，移除低 24 位截断和可见集合线性探测；不同章节坐标不再别名，新增独立 helper 边界/非法坐标 JVM 测试，reader contract 单独锁定生产接线且无重复映射断言。仅静态审查，Gradle/JUnit/Instrumentation/API28/35 未运行、未构建 APK；[skip ci]，WebView fallback 保留。下一条 478。
- **强制路线：旧 Badcat 阅读器功能完整迁移 → 多阅读器平台地基 → 各阅读器 UI/交互。** 迁移未闭环前不建多阅读器空壳、不先做新风格 UI、不删除 WebView fallback；第一款正式模块为原版 Badcat。完整目标、能力清单、阶段退出条件和定制模块要求见根目录 `02-READER-INDEX.md` 的“第二类必读路线”。
- 最新任务 476：provider 的显式焦点清除与焦点转移统一先调用 `clearAccessibilityFocus()` 清空内部焦点 ID/column，再发送原角色 focus-cleared event，避免事件分发时 provider 仍报告旧节点已聚焦。新增 reader contract；仅静态审查，Gradle/JUnit/Instrumentation/API28/35 未运行、未构建 APK；使用 [skip ci]，WebView fallback 保留。下一条 477。
- 最新任务 475：`clearChapter()` 清空章节并刷新空描述后，发送 `TYPE_WINDOW_CONTENT_CHANGED`，通知 TalkBack 丢弃旧虚拟链接/图片/按钮节点；Activity 的 WebView fallback 切换调用链已核对。新增 reader contract；仅静态审查，Gradle/JUnit/Instrumentation/API28/35 未运行、未构建 APK；使用 [skip ci]，WebView fallback 保留。下一条 476。
- 最新任务 474：章节替换、清章、viewport 节点消失和 View detach 前统一清理 TalkBack 虚拟焦点；先保存原 virtual ID/column，再发送正确角色的 focus-cleared event。新增 reader contract；仅静态审查，Gradle/JUnit/Instrumentation/API28/35 未运行、未构建 APK；使用 [skip ci]，WebView fallback 保留。下一条 475。
- 最新任务 473：修复 TalkBack 焦点节点滚出 viewport 后 focus-cleared event 丢失原语义角色的问题。保存获得焦点时的 measured column 类型，焦点切换/清除及页面滚动导致节点不可见时继续用原 TextView/ImageView/Button 类型发事件；换章/清章清空快照。新增 reader contract；仅静态审查，Gradle/JUnit/Instrumentation/API28/35 未运行、未构建 APK；使用 [skip ci]，WebView fallback 保留。下一条 474。
- 最新任务 472：修复 TalkBack 虚拟节点遍历顺序与 ID 不稳定：链接节点按原始 URLSpan chapter UTF-16 起点排序，按钮/图片/评论按自身 chapterStart 排序；ID 由稳定章节坐标生成，不再依赖当前可见 page/line/column；链接/图片/按钮评论的无障碍事件 className 分别匹配 TextView/ImageView/Button。新增 reader contract；仅静态源码审查，未运行验证/构建/CI，提交使用 [skip ci]；WebView fallback 保留。下一条 473。
- 最新任务 471：保留每个 HTML URLSpan 的原始 start/end，并映射为绝对 chapter-layout UTF-16 range；Canvas TalkBack 按 URL + span range 合并跨行及当前连续滚动 viewport 内的可见链接片段，同 URL 的不同锚点仍是不同节点；链接节点使用 TextView 语义，点击继续复用 onLinkClick。新增 producer instrumentation 与 reader contract；仅静态源码/调用链审查；未手动运行 Gradle/JUnit/Instrumentation/API28/35，未手动 dispatch、查询或取消 CI，未构建 APK。注意：本次 main 提交包含 app/src/main/** 与 app/src/test/**，命中第一层 workflow 的 push.paths；Actions 是否自动触发及其结果未核对，不得据此声称 CI 未运行或通过。WebView fallback 保留。下一条 472。
- 最新任务 470：从原始 HTML img 标签保留解码后的 alt 文本，经 Parsed、HTML inline/standalone measured image column 传到 Canvas TalkBack 节点；无 alt 时回退“图片”，不改正文字符或 UTF-16 坐标。新增 parser 与 HTML producer 回归源码；仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。相同 src 不同 alt 采用首次非空值；非 HTML 图片仍回退通用标签。WebView fallback 保留。下一条 471。
- 最新任务 469：修复任务 468 将 URLSpan 的逐字 HTML measured columns 分别暴露为 TalkBack 节点的问题；按相同链接 URL 与连续 UTF-16 范围合并为单一链接标签和聚合命中区域，点击仍复用原 onLinkClick。新增 reader contract；仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。跨行链接仍分行，图片 alt 文本仍待接入；WebView fallback 保留。下一条 470。
- 前序任务 467：Canvas 阅读器已暴露 TalkBack 标准前后滚动动作、页范围与可滚动状态，并在焦点位于阅读器时发送滚动事件；仅静态审查，验证/构建/CI NOT RUN，WebView fallback 保留。
- 最新任务 466：Canvas 阅读器的 TalkBack 描述从单纯页码升级为章节标题 + 页码 + 当前实际可见正文；连续滚动按 viewport/测量行几何更新，即使页索引不变也跟随可见行变化；按钮标签提供文本回退，描述限长并保护 UTF-16 代理对。新增 helper JVM 回归与 reader contract；仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。仅补齐正文朗读描述，交互虚拟节点/图片替代文本仍未等价；WebView fallback 保留。下一条 467。
- 最新任务 465：Canvas 朗读高亮从单个 measured column 升级为整段跟随；按朗读 UTF-16 位置映射所属 paragraph number，对跨页/连续滚动的该段所有可见行绘制与旧 WebView `.read-aloud-active` 一致的暖黄色背景，双页按左右页分别绘制，无段落 metadata 时保留精确列回退。新增 JVM 段落范围回归与 reader contract；仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，WebView fallback 保留。下一条 466。
- 最新任务 464：修复已有 paragraph ID 的书签在 WebView 延迟加载后若段落 ID 已失效，会错误回退到章节级 scrollY 而非该书签自身位置的问题；新增 bookmark-key/chapter/documentVersion 绑定的 `pendingBookmarkFallbackY`，仅在段落恢复失败时使用，成功恢复仍优先段落锚点；同章节 rerender 保留待恢复状态。扩展 Activity 源码契约；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，WebView fallback 保留。下一条 465。
- 最新任务 463：修复已有 paragraph ID 的书签在 WebView 延迟加载时只恢复位置、不回写原书签 viewport key 的缺口；所有带 bookmark key 的恢复均保留 key/chapter/documentVersion，成功恢复或实际 fallback 后更新原书签 anchor；rerender 仅同章节续接，跨章节 fail-closed。扩展 Activity 源码契约；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，WebView fallback 保留。下一条 464。
- 最新任务 462：修复 461 旧 scrollY 书签等待 WebView 时被同章节 onResume/主题/字体重排版递增 documentVersion 误丢弃的问题；新文档 URL 建立后，仅在待恢复 bookmark key、scrollY、chapter URL 仍一致时续接版本身份。跨章节回调仍 fail-closed；扩展 Activity 源码契约；WebView fallback 保留。未运行验证/构建/CI。下一条 463。
- 最新任务 461：旧 scrollY 书签首次恢复后，将 DOM 段落 ID/viewport offset 回写到原书签 key；同步恢复和延迟 onPageFinished 恢复均覆盖，并以 bookmark key + chapter URL + documentVersion 防止跨章节回调污染。扩展 Activity 源码契约；仅静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，WebView fallback 保留。
- 最新任务 460：共享 CSS media query 分类器增加带引号/转义保护的注释预处理；link/style/@import/@media 对注释包围的 screen/not print 条件统一判定，未闭合注释仍 fail-closed。新增 JVM 与 Android instrumentation 回归源码；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 最新任务 459：共享 CSS media-type 分类器按 screen 环境语义识别简单媒体类型；speech/projection 等非屏幕类型安全忽略，not speech 反向匹配；link/style/import/@media 共用同一判定，复合 viewport feature query 继续 fail-closed。新增 JVM 与 Android instrumentation 回归源码；静态审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 最新任务 458：CSS `@media` parser 与 HTML link/style/import 共用 screen media-list 分类器；补齐 `not print` 生效、`not screen`/`not all` 忽略、逗号 OR 与嵌套否定媒体查询，未知 viewport feature query 仍 fail-closed。新增 Android instrumentation 回归源码；静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 最新任务 457：screen media-type 分类器补齐 `not print`（screen 下应用）及 `not screen`/`not all`（screen 下忽略），逗号列表按 OR 归并；复杂否定条件继续 fail-closed。新增 JVM 回归源码；静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 最新任务 456：统一 HTML `<link media>`、`<style media>` 与 CSS `@import media` 的 screen media-list 判定，支持 `only screen`/`screen, print` 等确定组合，print-only 不请求/不应用，未知 viewport 条件继续 fail-closed。新增 JVM 回归源码；静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 前序任务 455：原生 CSS parser 安全支持 `@media all/screen/only screen`（含有界嵌套和逗号列表），print-only 规则不进入屏幕布局；未知 viewport feature query 继续 fail-closed。新增 parser instrumentation；静态复核，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 最新任务 454：修复 `LegadoPageHtmlSpannedParser.attribute()` 普通 Kotlin 字符串中的非法 `\s` 转义，恢复属性空白及无引号值正则编译；新增 instrumentation 覆盖带空白的 `id`/`name` 属性与 source offset。静态复核完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 最新任务 453：HTML parser 提取 `id` / `a[name]` 原始 UTF-16 锚点位置，经 HTML producer、章节 body sourceLayoutMap 与 assembler 发布为绝对 Canvas layout 位置；同文档 fragment 点击按该位置跳转，未知锚点提示未找到。新增 parser/body producer instrumentation、assembler JVM、fragment decode 单测和 Activity 接线契约；NOT RUN。
- 最新任务 452：WebView `loadDataWithBaseURL` 使用 synthetic `reader.invalid` base 时，净化 adapter 改用与该 documentVersion 一起捕获的真实 `currentChapterUrl`；避免把 synthetic HTTPS host 当作实际源 URL，导致 file/relative chapters 被错误注入，并与 Canvas fallback gate 使用同一 URL policy；NOT RUN。
- 最新任务 451：清理 `SourceChapterActivity.applyReadAloudHighlight()` 中把 Canvas 与已退役 paragraph renderer 并列的过时注释；增加源码契约防止回归。仅注释/契约测试，NOT RUN.
- 最新任务 450：修正 `NativeReaderParagraphAnchor` 过时 KDoc；其真实职责是 Canvas 稳定段落锚点与 viewport/bookmark restoration，非已退役的 RecyclerView paragraph-list renderer。仅注释变更，NOT RUN。
- 最新任务 449：Canvas 链接点击先按当前章节 URL 解析相对/协议相对链接；匹配目录章节时在阅读器内跳章，外部 HTTP(S) 才交给 ACTION_VIEW；拒绝 javascript/file/content/带凭据 URL，并明确报告本章 fragment 锚点暂不支持。新增纯 JVM resolver 与 Activity 接线契约；NOT RUN。
- 最新任务 448：Canvas native layout 在 `BadcatWebViewPurificationAdapter` 存在可执行页面注入脚本时强制走 WebView fallback，防止原版 DOM 净化脚本被原生路径静默跳过；脚本启用/URL scheme 由同一 `BadcatPurificationUrlPolicy` 判定。AdMark `markRules` 仍是 opaque data，未宣称执行；NOT RUN。
- 最新任务 447：按 `showTitle/showTitleImage/enableImage` 过滤标题图与正文图后再调用 pinned `ImageProvider.getImageSize`，避免隐藏标题图或关闭正文图片仍触发 archive/network cache 与解码；修正 image resolver 顶部对下载/缓存行为的错误注释。新增可见资源过滤单测和 Activity→resolver 接线契约；NOT RUN。
- 最新任务 446：修正 loadChapterAt 生命周期回归的源码切片边界；先提取函数体再断言首个生命周期 guard，避免参数声明导致断言恒失败。生产代码不变；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 最新任务 445：修正任务444新增契约测试误用 String.substringAfter(delimiter, Int) 的 Kotlin 编译错误，改为 substring(index).substringAfter(...)；保留 completion callback 断言。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 最新任务 444：补齐 ReadAloudReaderHost 进入 loadChapterAt 后的 worker→mainHandler 完成回调门禁；Activity finishing/destroyed 时不再回调 onLoaded(null)，stale 请求只向仍有效 host 回调。新增源码契约；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 最新任务 443：朗读 chapter/visible 请求、同步进度、高亮/清理/状态 Handler 回调增加 finishing/destroyed 门禁；SeekBar WebView 滚动 post 增加生命周期、documentVersion、章节 URL 和 WebView URL fence。新增源码契约回归；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 最新任务 442：对齐 pinned HighlightSpacing 的 metric-style line metrics：paragraph producer 对所有 `HighlightStyle.changesTextMetrics`（含 letterSpacing-only）捕获 per-UTF16 ascent/descent；ZhLayout/StaticLayout 逐行高度与基线统一。补充契约与 Android 回归源码；NOT RUN。
- 最新任务 441：修正任务 440 对 viewport 持久化回调的过度门禁：Activity finishing 阶段仍允许 onPause 发起的最后一次 DOM 锚点快照写入，只在真正 destroyed 或 WebView 未初始化时退出，避免丢失最后阅读位置。新增回归断言；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 最新任务 440：补齐延迟 WebView 生命周期回调的销毁门禁；onPageFinished、DOM viewport/书签/朗读/原生 fallback 的 evaluateJavascript 回调、post 滚动与音量翻页回调在 Activity finishing/destroyed 后退出，避免访问已销毁 WebView。新增源码契约回归；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 最新任务 439：将兼容 WebView 从 onCreate 无条件创建改为仅在 Canvas 原生布局失败/不支持时创建；readerContent 默认只挂载 Canvas，fallback 创建后仍复用原 HTML builder、DOM 书签/视口恢复和净化回调。补齐生命周期销毁与 Canvas 音量翻页；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 最新任务 438：移除已被 Canvas 连续滚动取代的实验 RecyclerView 段落 renderer、Activity 状态/滚动/进度/书签/朗读分支及专用 helper；历史 preference key 继续映射 `PageAnim.scrollPageAnim`。更新 Activity 调用链契约，WebView 仍保留为不支持章节的按需 fallback；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。
- 最新任务 437：新增 profile → native CSS projection → parser additionalCss → HTML StaticLayout → 最终 HTML column 的端到端 instrumentation，验证 wordSpacing/fontFeatureSettings 实际进入列模型且 source UTF-16 map 不变；测试源码已补，NOT RUN。
- 最新任务 436：修正 HTML parser 三处普通 Kotlin 字符串正则的双反斜杠，保留 raw regex 转义；增加源码契约，防止编译级回归。静态审查已完成，NOT RUN。
- 最新任务 435：font-feature-settings 安全子集接入 native CSS profile，复用 CssFontFeatureSpan 与 TextPaint metrics/Canvas 链；normal/on/off/整数规范化，非法/重复/超界值 fail-closed。新增 projection 单测与 parser instrumentation，NOT RUN。
- 最新任务 434：原生 CSS profile 接通 word-spacing → bounded CSS span → TextPaint measurement/draw，支持 px/pt/em/normal，非法值继续 fail-closed；新增 projection 单测和 parser instrumentation，NOT RUN。
- 最新任务 433：WebView viewport snapshot 解析后立即更新 Activity pending anchor，再异步写 preferences；onPageFinished/旧 scrollY bookmark 恢复后立即保存当前位置，避免 Canvas 重排先于磁盘写入而丢失视口锚点。源码契约已补，NOT RUN。
- 最新任务 432：WebView 新书签保存稳定 paragraph ID/viewport offset；Canvas 按 source UTF-16 映射恢复，缺少锚点的旧 scrollY 书签按需使用 WebView fallback，不再将 scrollY 当 native page index。源码契约已补，NOT RUN。
- 最新任务 431：Canvas 布局成功时，原生 UTF-16 位置优先；缺失时读取旧 WebView paragraph ID，按当前章节映射 source UTF-16，并恢复原 viewport pixel offset，避免 fallback→Canvas 切换跳回章节开头。接线契约与 ID 回归已补，NOT RUN。
- 最新任务 430：历史实验段落偏好保留原 key，改由 Canvas 的 PageAnim.scrollPageAnim 提供连续滚动；Canvas 正常章节不再切换独立 RecyclerView renderer，原生 fail-closed 时 WebView fallback 仍保留。源码契约已补，NOT RUN，未删除 WebView。
- 最新任务 429：Canvas 异步布局请求、已发布布局持久化身份及待恢复 fallback viewport 改用正文/标题 String 与正文块 List 精确快照；移除 chapter identity hash 比较，防止旧布局/旧视口误通过身份校验。扩展 Activity 源码契约，NOT RUN，旧 WebView fallback 保留。
- 最新任务 428：段落 renderer 的章节身份从正文/图片锚点 hash 改为不可变 String/List 精确快照；DOM 回调、进度/视口 post 与已提交布局元数据统一精确比较，消除哈希碰撞放过旧回调的可能；新增两条 Activity 源码契约，NOT RUN，旧 WebView fallback 保留。
- 最新任务 427：段落 renderer 的 DOM 锚点回调、进度 post 与视口恢复 post 增加 source/book/chapter/stable index/text/image-anchor 完整身份门禁，旧章节排队任务不得影响新布局；新增两条 Activity 源码契约，NOT RUN，旧 WebView fallback 保留。
- 最新任务 426：书签/滚动 post 与段落 viewport JS 完成回调，除 readerDocumentVersion 外再校验回调 URL 和 WebView 当前 URL，阻止旧 fallback 文档跨 URL 恢复位置、清理 pending 状态或更新进度；新增两条 Activity 源码契约，NOT RUN，旧 WebView fallback 保留。
- 最新任务 425：WebView 页面完成后的延迟进度/段落模式回调增加文档版本及 URL 门禁，阻止旧章节回调作用于新章节。
- 最新任务 424：段落模式退出时仅对当前已完成的 WebView fallback 文档执行 DOM 视口恢复；延迟回调重新校验文档版本、章节 URL 与加载状态，避免旧 DOM 滚动。
- 最新任务 423：段落模式进入时只从当前已完成的 fallback 文档读取 DOM 锚点；Canvas 锚点优先，旧 WebView 文档未就绪时不读取旧 DOM。
- 最新任务 422：原生进度与位置持久化先走 Canvas/段落分支，只有 legacy DOM 路径才要求 WebView/ScrollView 初始化。
- 历史任务 421：修复任务420延迟初始化路径的 `lateinit pageReaderView` 裸访问；Canvas View 隐藏前检查初始化状态，确保未初始化时可进入按需 WebView fallback。
- 最新任务 420：Canvas/段落主路径不再无条件构建/加载隐藏 WebView HTML；只有原生 fail-closed 分支才按文档版本幂等加载旧 HTML fallback，并保留 DOM 恢复及净化回调。新增 Activity 源码契约，NOT RUN；WebView 未删除。
- 最新任务 419：朗读高亮 renderer 解耦。Canvas/段落 renderer 的朗读高亮设置/清理先按会话/章节/speech generation 更新；只有旧 DOM fallback 才检查 WebView 初始化和 document version。新增 Activity 接线契约，NOT RUN；旧 WebView 及 DOM fallback 仍保留。
- 最新任务 418：重新审核旧 WebView 阅读器职责并建立退役门槛。Canvas 已接管多项正文/阅读状态能力；任务420已把 WebView 从每章无条件加载改为原生失败时按需 fallback，但旧 HTML/CSS/资源兼容、DOM 位置恢复、部分朗读高亮、段落 renderer 与 AdBlock/AdMark 净化依赖仍未全部迁移。复审全文见 `docs/task-registers/02-READER-418.md`；只完成审计登记，旧 WebView 仍不可删除。下一条专属编号 421。
- 最新任务 417：修复原生滚动阅读器在 onSizeChanged 时把 scrollOffsetPx 重置到当前页首的问题；尺寸变化后保留绝对滚动偏移，仅在新 viewport 使其越过章节末端时 clamp，并重算 pageIndex。几何 resize 边界回归与 ReaderView 调用链契约已补，NOT RUN。
- 最新任务 416：修复视口锚点沿用 TextLine.isVisible() 的 60% 部分裁切阈值，改为严格 viewport 相交判断；确保首行仅少量像素可见时仍保留正确 UTF-16 行与 viewport offset。新增几何边界回归及 ReaderView 接线契约，NOT RUN。
- 最新任务 415：原生 Canvas 视口 snapshot 不再恒定 offset=0；从与 currentChapterPositionUtf16 共用的 first-visible measured line 计算真实外层 viewport Y，供书签、生命周期/重排版保存和段落模式切换恢复。几何、Anchor 与 Activity 接线回归源码已补，NOT RUN。
- 最新任务 414：原生 Canvas 书签除 source UTF-16/page index 外，额外保存 request-fenced 段落 item ID 与 viewport pixel offset；跳转时经 source/layout map 恢复同一屏幕位置，旧书签缺少 offset 时兼容回退。Activity 书签保存/跳转契约回归源码已补，NOT RUN。
- 最新任务 413：段落模式退出按持久化 source UTF-16 位置经 sourceLayoutMap 转为 Canvas layout position，并保留 RecyclerView viewport-relative pixel offset；连续滚动精确恢复到对应行，离散翻页按布局位置选页，映射缺失保留旧页码回退。新增几何与 Activity 接线回归源码，NOT RUN；旧 WebView 保留。
- 最新任务 412：native page layout 增加独立章节身份 fence（稳定目录 index、source/book/chapter、正文/标题与 BookContent 身份），所有翻页模式持久化 UTF-16 source anchor 并在重排后反查页码；段落 rows 与 WebView fallback 增加完整章节身份和当前文档 URL 门禁；过期 WebView 回调先完成 programmatic scroll generation，避免滚动状态卡死。
- 最新任务 411：将 pinned Legado 段首标点悬挂设置从 Activity 配置快照接入 Coordinator/Body/Paragraph；按实际缩进与 RTL 门禁计算悬挂宽度，同时接通 ZhLayout 首行扩宽、StaticLayout right indents 和统一 Canvas 列坐标。新增调用链契约与 ZhLayout/StaticLayout Android 回归源码，NOT RUN；旧 WebView 保留。
- 最新任务 410：修复原生布局失效/提前 return 时隐藏 WebView fallback 导致空白页，以及 unsupported animation 把 readerContent 父容器设为 GONE 的问题；失效前保存 Canvas UTF-16 位置、取消旧布局任务并先恢复 WebView 父子视图可见性，再执行 CSS/章节门禁。新增 Activity 调用顺序回归源码，NOT RUN；旧 WebView 保留。
- 最新任务 409：显式 reserveTextSpace 纯文本高亮只补齐 PaddingGlyphSpan 已预留后的剩余 before/after clearance；相邻图片保持原宽，显式 run 后仍有正文时不重复加 ReviewColumn gap，段尾只补 residual。Android instrumentation 回归源码已补，NOT RUN。
- 最新任务 408：用户 CSS 的 reader-paragraph 样式已接入普通 TEXT 与混合章节原生布局；普通文本 HTML-escape、图片标签保留、原始 UTF-16 source map 精确校验，映射/CSS 不支持仍 fail-closed。新增 Android instrumentation 回归源码，NOT RUN；旧 WebView 不可删除。
- 最新任务 407：原生/段落模式下朗读清理和段落模式退出不再无条件调用隐藏 WebView DOM；原生章节完成时按 UTF-16 anchor 直接恢复 Canvas 页，未完成时才保留 WebView fallback。Activity 回归契约已补，NOT RUN。
- 最新任务 406：实验段落阅读模式从 Canvas 当前章节 UTF-16 位置经 source-map 映射到稳定 paragraph ID，切换段落模式不再优先读取隐藏 WebView DOM；新增映射 JVM 回归与 Activity 接线契约，NOT RUN。
- 最新任务 405：修复原生阅读器重排版时读取隐藏 WebView.scrollY 的视口错位：统一按当前 viewport owner 保存 Canvas 页码/连续滚动 UTF-16 位置、段落列表视口或 WebView fallback 滚动值；onResume/高亮刷新不再覆盖原生位置。回归源码已补，静态审查完成，NOT RUN；新旧阅读器整体替换仍未完成。
- 最新任务 404：修复双页 ReviewColumn 回归 fixture 漏传 `ParagraphEdge.explicit` 导致 App JVM 测试编译失败的问题；显式标记按生产语义设为 `false`，不改生产代码。源码已补，Gradle/JUnit/第一层 CI NOT RUN（为避免 push 同时触发第二层 reader workflow，本次提交不触发 CI）。
- 最新任务 403：补齐双页 ReviewColumn 在拆分标题 `reviewTitleOffset=2` 下的生产 composer 回归，直接断言左右列 count/key/callback ID 同源；测试源码已补，NOT RUN。
- 任务402：修复 `columnBounds()` 默认仍硬编码 offset=1，导致任务401捕获的章节动态 `reviewTitleOffset`（0/1/2）未进入单页/双页 ReviewColumn count 几何查询；现统一使用 style snapshot，补齐 offset=0/2 的 count/key/callback 回归源码，NOT RUN。
- 任务401：按 pinned `TextChapterLayout` 捕获动态 reviewTitleOffset（0/1/2），统一用于 ReviewSnapshot count/key、单页/双页 ReviewColumn 与点击 paraIndex；恢复 pinned ReviewDetailDialog 对 detailListRule + detailContentRule 的双重要求。offset 边界及单/双页回归源码已补，NOT RUN。
- 第二类专属登记簿连续编号为 1–515；下一条使用 516。全局登记号只作括号内追溯，不得替代类别编号。
- 最新任务 399：原生 ReviewColumn 点击已从状态栏占位接通详情：保留标题/正文 reviewId，使用 request-fenced Book/BookChapter/BookSource 引用调用 JS 与普通书源详情解析，支持评论分页、已内嵌回复及媒体入口；回归源码已补，NOT RUN。
- 最新任务 398：将 HTML wordSpacing 全链路平台门槛从 API29 校准为上游 API26，覆盖 paint snapshot、HTML producer、HighlightSpacing、ReaderView Canvas、HighlightRenderer fill/decorations/explicit bounds；API28 现在进入真实路径。扩展 API26+回归，NOT RUN。
- 最新任务 397：显式高亮 ink/fill 边界测量重建 HTML paint 时恢复 API 26+ wordSpacing（平台门槛由398校准）；新增空格 HTML 文本的 fill 边界 instrumentation 回归，NOT RUN。
- 最新任务 396：补齐 HTML wordSpacing（API 26+）从 MetricAffectingSpan 测量到列模型、HighlightSpacing、Canvas 和高亮 run 合并的完整传递；新增捕获、measure/draw fail-closed、metric-run padding 回归，NOT RUN。
- 最新任务 395：MetricAffecting run 按真实基础 shaping paint 分组；HTML/CSS 字体、缩放或字距不同处拆分，兼容相同 paint 的跨列 letterSpacing；新增混合 serif/HTML condensed 字体回归，NOT RUN。
- 最新任务 394：将 HighlightSpacing 的 MetricAffecting 高亮按连续同样式 run 测量，再按 UTF-16 范围切分各列 advance；新增拆列 serif/letter-spacing padding 回归，NOT RUN。
- 最新任务 393：将 HighlightSpacing native advance 改为 pinned 上游完整段落字符串测量（含 U+FFFC 图片占位），再按 UTF-16 范围分配各列宽度；新增标题跨列/API 35 letter-spacing 回归，NOT RUN。
- 最新任务 392：修正标题高亮邻接间距：标题 native advance 按 pinned 上游 `getTextWidthsCompat` 逐 UTF-16 单元累加，不再用整串 `measureText`；新增 kerning/reviewGap 回归，NOT RUN。
- 最新任务 391：修正 WebView fallback 的 PILL 自动视觉留白：按 pinned 上游胶囊半径增加正 padding，并以等量负 margin 保持 inline advance 不变；新增三分支回归，NOT RUN。
- 任务 390：修正 389 的过窄投影：所有有效水平 padding 都保留视觉边界；overlay-only 使用等量负 margin 抵消排版 advance；新增四组合回归，NOT RUN。
- 任务 389：修复 WebView 高亮 fallback 的水平间距投影：padding 独立于 fill，且仅 reserveTextSpace=true 时进入 CSS 布局；新增 ReaderHighlightMarkup 回归源码，NOT RUN。
- 任务 388：校准第二类主登记簿与索引/快速启动状态，补齐 384–387 的主登记簿明细；复核 ZhLayout/TextMeasure 与固定上游逐字一致，并静态复核 PDF 本地资源渲染链。未确认新的生产缺陷；NOT RUN。
- 任务 387：强化双页 ReviewColumn 的 UTF-16 完整覆盖回归；同一 ParagraphEdge 完整覆盖左行、仅部分重叠右行，验证 residual reviewGap 不跨行泄漏。回归源码已补，NOT RUN。
- 任务 386：双页合成器按 paragraphNumber 与 UTF-16 完整范围共同匹配 HighlightSpacing reviewGap；生产修复已在源码，回归进一步由 387 加强，NOT RUN。
- 任务 385：修复原生连续滚动书签精度；保存时记录 source-map 映射后的原正文 UTF-16 位置，跳转时反向映射到测量布局并恢复准确行位置，旧书签保留页码回退。新增纯 JVM 映射回归与 Activity source contract，NOT RUN。
- 全局登记 1904–1923 的 20 条第二类记录已按原顺序映射为专属编号 360–379；独立记录汇总见 `docs/task-registers/02-READER-360-379.md`。
- 任务 383：修复 EPUB/MOBI provider Bitmap 防御性复制品与 SVG fallback Bitmap 未纳入阅读器所有权集合的缺口；取消/过期结果清理及 LRU 回收已闭合。任务 382 修复 PILL-only 邻接文字 advance，381 修复 PILL-only 标点压缩门禁，380 修复 HTML native advance。回归源码已补，NOT RUN。
- 当前仍需闭环：ZhLayout 测量/绘制一致性、HighlightSpacing 全量上游 parity、原生 CSS 支持边界、EPUB/MOBI/PDF/SVG 本地资源 E2E、其余阅读器交互/状态接线及 API 28/35 验收。书签精确位置恢复与双页 ReviewColumn 段落范围匹配已补源码，仍待执行回归验证。WebView fallback 必须保留，未闭合能力不得宣称原生替代完成。
- 第二类独立验收 workflow：`.github/workflows/legado-stage2-reader-tests.yml`；当前不能把源码/测试存在当作验收通过。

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
- 第四类 AdBlock/AdMark：第四类专属编号 2 已恢复原版 DEX adMark → report → onDeleteAd 的调用契约；新 app 的 JSBridge transport、report API 和 DOM handler 仍未实现，禁止将 markRules 视为 CSS selector。
- 专属编号 1：WebView 净化注入的异步完成回调增加逐 WebView generation/URL 门禁，连续页面共享首次注入前的 JavaScript 原始状态；旧页面回调不得修改新页面设置。新增纯 JVM 回归，NOT RUN。

### 工具调用效率要求
任务开始先规划所需读取与操作，避免重复读取；独立文件尽量批量读取，相关文件尽量集中修改并原子提交；预留调用完成基线检查、写入审查和提交后复核。不得为节省调用次数跳过必读清单或核验。若工具中断，核实实际写入与分支状态后如实报告，不猜测上限数值或重置时间。
