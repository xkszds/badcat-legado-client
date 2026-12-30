# 第一类专属编号 5｜坏坏猫 UI 页面地图与复刻基准汇总

- 日期：2026-12-25；类别：第一类 Badcat UI；基线：`main@96f120a8de1ddc6da85bf5197763821c661e95f6`。
- 对象：坏坏猫 1.5.0.5（`com.hhm.verticalsearch`）；APK SHA-256：`a62c16d99547854ff313f229649762f2d7898b4e2e0dc66574df4c43fa62480e`；辅助 DEX ZIP SHA-256：`f747fa1c684ef568e3da1d857dbebdcbb7687e2db4c58a4390282948f5681d10`。
- 本任务是只读分析与文档归档：不修改业务代码、资源、APK、原始数据或数据库；不访问服务器；不构建、不启动 CI、不做设备写入。

## 1. 结论与证据等级

目前已经有足够的原版资源、布局、DEX 类/调用线索和当前工程源码差距记录，能够建立可执行的 UI 复刻基准，覆盖主框架、首页、搜索流程、书籍详情、目录、收藏夹、个人中心和若干设置/管理入口。

但这**不是所有 665 个布局 XML 的逐个像素级逆向完成**，也不是完整恢复了原版 Java/Kotlin 源码。当前可确认的内容分三档：

- **已由静态证据闭合**：布局资源存在、根容器/关键子控件、已追到的 Fragment/Activity 关系、分类/导航映射、Lottie 元数据、部分点击路由。
- **已定位但需补细节**：页面资源和类名存在，主要视觉角色明确，但控件的全部尺寸/颜色/状态/点击分支尚未逐一反编译或验证。
- **动态数据/运行时未知**：登录态资料、远端 Logo/推荐/福利配置、服务端列表顺序、接口失效后的空态/错误态，以及运行时实际显示内容。不得根据静态资源或文案猜造。

原始 APK 资源清单已有 3,171 个 ZIP 条目、2,660 个 res 条目、665 个布局 XML、48 个 assets 条目。这个数量意味着仍需按页面优先级逐项追踪，不能把已分析的主页面等同于全部 UI 已经穷尽。

## 2. 主框架与首页

### 主框架
- `res/layout/activity_main.xml`：全屏主壳；主体内容容器与底部 `BottomToolbarView`；另有默认隐藏的编辑/绑定提示控件及右下角下载 Lottie 浮层。
- 原版底部四入口顺序与 Fragment 已通过 DEX 构造链确认：0 搜索/`HomeFragment`，1 收藏夹/`FavoritesFragment`，2 喵星/`BookListHomeRootFragment`，3 我的/`MyFragment`。
- 当前产品目标明确只保留搜索/收藏夹/我的三个入口。原版喵星只作为逆向基线，禁止为了外观复刻而恢复。
- 原版底栏资源基准：图标约 dp_26、文字 textsize_10、底栏 dp_52；未选中 `#C0C0C0`，选中 `#4F91FF`。每项由静态图与 Lottie 选中动画切换；动画单次播放。
- 原版 Lottie：搜索 90×90、30fps、35 帧/1.1667s；收藏夹 50 帧/1.6667s；喵星 60 帧/2s；我的 69 帧/2.3s。当前目标只迁移搜索/收藏夹/我的三套，不显示喵星。
- 首页右下下载浮层 `assets/home_download/data.json`：166×175、30fps、25帧、约0.833s；由下载任务状态触发，不是固定装饰。

### 搜索首页
- `res/layout/fragment_home.xml`：ConstraintLayout；`FixedViewPager`、顶部容器、Logo、搜索框、历史图标、`TabIndicator`、隐藏 RecyclerView/ViewStub。
- `res/layout/fragment_home_search_txt.xml`：热门搜索区，含“大家都在搜”“查看更多”和 1–6 排名条目。
- `res/layout/fragment_home_search_comic.xml`：漫画推荐区，两行三列，共六个封面/标题位。
- 原版默认分类数组为 `[0,2,3,4]`，标题顺序“综合→漫画→影视→小说”；分类标题编号与底层 DataType 映射不同，禁止直接混用。
- 顶部尺寸资源引用：顶部容器 `dp_213`；Logo `dp_244 × dp_111`；搜索框 `dp_324 × dp_48`。图片原始 xxhdpi 像素：顶部背景 1080×639、Logo 657×333、历史图标 60×60；这些像素值不能直接当 dp。
- Logo 初始资源为 `homepage_logo.png`，可能由 `HomeLogoEntity.picUrl` 动态替换。滚动范围按 Logo 实际高度减状态栏高度计算；顶部容器 Y 为负滚动值，Logo alpha 按滚动比例线性降低。
- TabIndicator 已确认属性：可点击滚动、可横向滚动、非圆角指示器、非 wrap-content、滚动长度 0.5、标题加粗；选中文字 `#353538`，未选中 `#999999`，指示器白色。
- 当前工程首页主体为空 View 占位；不得把历史文档中曾出现的“最近阅读”误记为当前已接入。排行榜/抽奖/现金快捷入口已按用户目标删除，不恢复；热门搜索/漫画推荐需先确认可用数据来源再实现。

## 3. 搜索与结果流程

已定位的原版布局资源：
- `res/layout/fragment_search.xml`：搜索相关 Fragment 页面线索。
- `res/layout/activity_search.xml`：搜索输入页。
- `res/layout/activity_search_result.xml`：搜索结果页。
- `res/layout/activity_category.xml`：分类页面线索。

可用于复刻的已知视觉基线：搜索入口有类型选择、关键词输入、搜索动作；结果页有返回、类型控件、关键词栏、搜索按钮、来源 Tab 与结果列表。原版四张参考屏幕中，搜索结果页确认为“返回键 + 类型下拉 + 关键词输入 + 搜索按钮 + 多来源标签 + 结果列表”的层级。

当前工程结果页使用已导入 Legado 书源作为数据来源，源 Tab 应反映真实启用来源；不能为了像原版而伪造旧服务端频道、来源名称或无效快捷入口。

仍需进一步闭合：搜索历史弹层/清除动作、类型筛选的每个分支、来源 Tab 的点击/横滑状态、分页/加载/空结果/解析失败状态、结果卡片全部字段与点击回退栈。当前只确认主层级，不宣称这些分支已经全部还原。

## 4. 书籍详情与章节目录

已定位：
- `res/layout/activity_book_detail.xml`：书籍详情。
- `res/layout/activity_chapter_lsit.xml`、`res/layout/frag_chapterlist_catalog.xml`、`res/layout/item_chapter_list.xml`：目录/章节列表。
- `res/layout-v17/frag_chapterlist_catalog.xml`、`item_catalog.xml` 等资源线索。
- DEX 类名线索：`BookDetailActivity`、`ChapterListActivity`。

复刻职责：
- 详情展示书名、封面、作者/简介等书籍元数据，并保留收藏、开始阅读、目录入口。
- 目录展示章节列表、当前/已读状态及章节点击；过滤/排序不能改写章节原始 URL 和索引。
- 新数据应由 Legado adapter 提供，UI 不直接依赖特定书源实现。

已知新工程曾实现封面、简介展开、章节过滤/排序和开始阅读跳转，但这些是新工程功能状态，不等于原版每个控件尺寸/视觉状态已经复刻。详情页更多菜单、换源弹窗、目录加载/错误/空态、章节状态样式仍待逐项核对。

## 5. 收藏夹与文件夹

原版：
- `FavoritesFragment` → `activity_favorites.xml`（API17+ 对应 v17 资源），根 RelativeLayout，核心 ViewPager。
- 两个子页为 `FavoritesNovelFragment` 与 `BookListFavoritesFragment`，原版页签“作品/书贴”。
- 作品页有 SwipeRefreshLayout + RecyclerView；资源包含列表、网格、文件夹以及漫画/视频条目布局。
- 类型筛选名称集合为“综合/小说/漫画/影视/其他”，选择回调经 `FavoritesFragment` 传给 `FavoritesNovelFragment`。
- 收藏卡片涉及封面、标题、来源/更新信息、选择框和状态角标等元素。

当前目标覆盖：
- 页签“作品”改“小说”；移除“书贴”页；不恢复书单收藏入口。
- 右上角不得出现文件夹开关；小说文件夹能力保留，但入口应按用户指定手势重新安排。
- 单本长按目标是直接进入该书“移动”流程，不是先进入批量多选；批量操作可作为独立能力保留。
- 保留文件夹、列表/网格、排序、书籍移动等已实现功能。
- 当前工程已实现三列网格与文件夹，但右上角 `⋮` 仍有文件夹开关，长按仍先进入多选；这些属于已知差距。

## 6. 我的页面、登录与个人资料

原版：
- `MyFragment` 继承 `BaseHideStatusFragment`；基类布局 `fragment_base_hide_status` 通过 ViewStub 加载 `fragment_personal_info`。
- 资料头含头像/资料入口、未登录“点击登录”、阅读时长、收藏数。
- 常用功能静态入口包含消息、历史记录、书贴管理、下载管理、反馈、同步收藏夹、分享；夜间模式和设置也有点击路由。
- 福利区使用 `WelfareAdapter` 动态网格，配置来自 `WelfareCenter.Config.GetConfigResponse.ActivityBar.ModuleList`；字段包括 label/icon/link/loginRequired/newReminder/adSource/pid。具体项目和顺序由远端配置决定，静态 APK 不能证明运行时是否出现“赚取现金”。

当前目标：
- 移除猫咪福利社/喵星推广内容；“书贴管理”改“书签管理”并路由书签页。
- 保留阅读时长、下载管理及用户明确保留的消息/历史/反馈/同步/分享等功能。
- 书源入口隐藏，版本号连续点击五次后才显示。
- 不因原版福利区数据未知而调用已失效服务，也不伪造动态资料。当前工程头像/昵称仍是简化本地态，个人资料头、收藏数和原版布局仍有视觉差距。

另已定位的独立页面资源：
- `res/layout/activity_login.xml`：登录。
- `res/layout/activity_personal_info.xml`：个人资料。
- `res/layout/activity_account_setting.xml`：账户设置。
- `res/layout/activity_more_setting.xml`：更多设置。
- `res/layout/activity_cache_manager.xml`：缓存/下载管理。
- `res/layout/activity_local_book_import.xml`：本地书导入。
- `res/layout/activity_favorites_folder.xml`：收藏夹文件夹。

上述资源存在不代表本轮已经闭合其全部字段、点击分支、尺寸和状态；逐页核对仍是待办。

## 7. 跨类别 UI 交接与边界

- 阅读器主界面、目录抽屉、阅读设置、分页/翻页与阅读交互由第二类“阅读器”专属任务维护；本第一类只记录从主 UI 到阅读流程的入口关系，不重复认领阅读器内部迁移。
- AdBlock/AdMark 设置与净化页面归第四类；PPRule/漫画规则页面归第五类；书源管理、搜索解析数据流归第三类。第一类只维护其入口外观/导航关系，不能把其他类别的业务逻辑重复计数。
- 视频/漫画详情、换源、登录弹窗、分享弹窗、错误提示等仍有资源线索，必须逐个关联实际 Activity/Fragment 与点击回调后才能标记完成。

## 8. 可执行的 UI 复刻验收基准

每个页面至少建立以下基准项：
1. 页面身份：Activity/Fragment、父容器、导航入口、返回栈。
2. 结构：控件树、层级、滚动容器、列表/网格、弹窗/抽屉。
3. 视觉：尺寸资源引用、运行时 dp/sp、颜色、字体、背景、圆角、阴影、图标及资源密度。
4. 状态：默认、选中、未选中、加载、空、错误、登录/未登录、展开/收起。
5. 交互：点击、长按、滑动、分页、返回、重复点击、二次进入。
6. 数据：本地/书源/远端数据来源；服务不可用时的降级显示；不伪造远端内容。
7. 对照：同设备尺寸/密度/字体缩放/系统栏条件下截图比对；关键点击录制或测试。
8. 结果：逐项 PASS/FAIL/NOT RUN；静态证据不能冒充动态验收。

## 9. 未闭合清单

- 665 个原版布局 XML 尚未全部逐个分类并映射到 Activity/Fragment；当前记录只覆盖主流程与已定位的重要页面。
- 搜索历史、搜索结果各状态、详情弹窗、目录筛选/排序/加载态、登录/账户设置、缓存管理、本地导入、更多设置等页面仍需补全控件树和事件调用链。
- 所有页面的运行时尺寸（将资源别名解析成 dp/sp）、完整颜色表、字体文件/字重、圆角/阴影、图标清单尚未形成统一机器可读表。
- 远端 Logo/热门搜索/漫画推荐/个人资料/福利配置不能在没有运行时数据或合法替代数据源时伪造。
- 尚未做同设备真机截图对照、动画播放验收、点击/滑动/返回栈动态验收；本任务仅静态证据归档。
- 阅读器内部 UI 由第二类继续核对，不代表已在第一类完成。

## 10. 安全与验证边界

- 原始 APK 与原始本地数据保持只读；本轮不接触用户原版安装数据和 `hhmss.db`。
- 本轮只整理已存在的 APK/DEX/当前工程审计证据；不调用失效服务器、不读取私有服务端数据。
- 没有修改业务代码、资源文件、Manifest、Gradle、workflow 或测试；没有构建 APK、运行 CI、安装应用或做设备写入。
- 本任务输出是 UI 复刻地图和静态基准，不是已实现或已通过视觉验收。

## 11. 证据定位

- 原版主页/导航/动画：`docs/task-registers/01-BADCAT-UI-002.md`。
- 原版收藏夹/喵星/我的：`docs/task-registers/01-BADCAT-UI-003.md`。
- 当前实现差距：`docs/task-registers/01-BADCAT-UI-004.md`。
- 原版页面资源清单：`docs/badcat-ui-reconstruction-map.md` 与历史《坏坏猫原版结构勘查记录》。
- 当前 UI 约束与用户目标：`docs/project-completion-checklist.md`。
