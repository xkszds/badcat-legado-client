# 第一类专属编号 3｜四个主导航页面结构与子页面调用链静态逆向

- 日期：2026-12-25；类别：第一类 Badcat UI；基线：`main@2068898d628691886f7ee79d1445c9b2242c1dda`。
- 目标 APK：坏坏猫 1.5.0.5，包名 `com.hhm.verticalsearch`。
- APK SHA-256：`a62c16d99547854ff313f229649762f2d7898b4e2e0dc66574df4c43fa62480e`。
- 辅助 DEX ZIP SHA-256：`f747fa1c684ef568e3da1d857dbebdcbb7687e2db4c58a4390282948f5681d10`。
- 本任务承接第一类专属编号 2：底部索引 → Fragment class 已闭合；本轮继续追踪四个 Fragment 的实际布局、子页面、Tab 标题和主要交互承载结构。
- 证据范围：原 APK 的 `resources.arsc`、布局 AXML、`classes2.dex` 及资源字符串。只读分析，没有修改 APK、安装数据或原始本地数据库；未访问服务器。

## 一、底部四入口与页面根类（承接任务 2）

| 索引 | 入口 | Fragment | 页面根布局/承载方式 |
|---:|---|---|---|
| 0 | 搜索 | `HomeFragment` | `fragment_home`，内部 `FixedViewPager` 和主页分类 Tab |
| 1 | 收藏夹 | `FavoritesFragment` | `activity_favorites`，内部 ViewPager 和两页内容 |
| 2 | 喵星 | `BookListHomeRootFragment` | `fragment_book_list_root`，内部 ViewPager 和两页广场 |
| 3 | 我的 | `MyFragment` | `fragment_base_hide_status` 外壳，通过 ViewStub 加载 `fragment_personal_info` |

## 二、收藏夹（索引 1）

### 根容器和页签
- `FavoritesFragment` 继承 `BaseEditToolbarFragment`；其布局资源方法返回 `activity_favorites`（资源 ID `0x7f0c004c`，当前 API 对应 `res/layout-v17/activity_favorites.xml`）。
- 根节点是 `RelativeLayout`，核心内容为 `ViewPager#0x7f09066c`；另有默认隐藏的图片视图和广告浮层。
- Fragment 构造方法创建 `FavoritesNovelFragment` 与 `BookListFavoritesFragment`；`FavoritesFragment.y()` 使用 `TabFragmentAdapter` 建立页签，并读取两个标题字符串：
  - `favorites_title_tab1` → **作品**
  - `favorites_title_tab2` → **书贴**
- 因此原版收藏夹顶部确实有“作品 / 书贴”两页；“书贴”不是从 `MainActivity` 底部导航映射推出来的，而是 `FavoritesFragment` 自身的 ViewPager 页签。

### 作品页
- `FavoritesNovelFragment` 的布局资源方法返回 `fragment_favorites_novel`。
- 页面结构为 `RelativeLayout → SwipeRefreshLayout → RecyclerView`，列表由适配器动态填充。
- Fragment 同时暴露 `DataType` 读取/切换入口；因此类名虽然是 `FavoritesNovelFragment`，不能据此认定内容只包含小说，页面还有类型筛选/多类型收藏处理。
- 相关展示资源包含列表模式 `item_favorites`、网格模式 `item_favorites_grid`、文件夹 `item_favorites_folder`，以及漫画/视频等类型项目布局。收藏项包含封面、标题、来源/更新信息、选择框和状态角标等控件。
- `FavoritesFragment.B()` 创建类型选择弹层并注册 `onTypeChange` 回调；弹层 `favorites/ui/childview/b` 使用 `view_favorites_type.xml` 中的五个 `FavoritesTypeItemView` 和 `ToolBarView`。代码按 `DataType.ordinal()` 更新名称/选中态，筛选项名称集合已从字符串资源闭合为 **综合、小说、漫画、影视、其他**（具体显示顺序仍以运行时配置/代码分支为准）。选中后经 `FavoritesFragment.a(DataType)` 传给 `FavoritesNovelFragment.a(DataType)`，所以这是实际数据筛选回调，不只是装饰菜单。

### 书贴页
- `BookListFavoritesFragment` 的布局资源方法返回 `fragment_favorites_booklist`。
- 页面同样使用 `SwipeRefreshLayout + RecyclerView`；根布局还包含默认隐藏的空状态容器和 Lottie 视图。
- 该子页与喵星广场的首页列表不是同一页面：它由收藏夹 Fragment 持有，用于展示已收藏的书单。

## 三、喵星（索引 2）

### 双页广场
- `BookListHomeRootFragment` 的布局资源方法返回 `fragment_book_list_root`（资源 ID `0x7f0c00f0`，当前 API 对应 `res/layout-v17/fragment_book_list_root.xml`）。
- 根节点为纵向 `ConstraintLayout`，核心是 `ViewPager#0x7f0906b2`，并有一个图片视图；页签指示器由 Fragment 代码配置。
- `BookListHomeRootFragment.x()` 依次读取两个标题字符串并创建 `BookListFragmentPagerAdapter`：
  1. `find_tab_comic` → **喵漫广场**
  2. `find_tab_novel` → **喵书广场**
- `BookListHomeRootFragment.d(I)` 构建两个带不同参数的 `BookListHomeFragment` 页面；`ViewPager`、TabIndicator 和适配器在同一初始化方法中接通。当前页可通过 FragmentManager/tag 与 ViewPager 当前索引定位。
- `BookListHomeFragment` 的布局资源方法返回 `fragment_booklist_home`：`TouchSwipeRefreshLayout`、`FlingStopRecyclerView`、空/加载状态容器和 Lottie 动画；列表数据及卡片由适配器动态填充。
- `BookListHomeRootFragment` 还有搜索入口、排序配置和页切换回调；默认排序从 `LayoutConfigEntity.getBookListDefaultSort()` 读取。
- **边界区分：** `BookListFavoritesFragment` 是收藏夹“书贴”页的子 Fragment；喵星的两个广场页则是 `BookListHomeFragment`。不能将两者合并为同一个页面或同一列表数据源。

## 四、我的（索引 3）

### 根布局装载
- `MyFragment` 继承 `BaseHideStatusFragment`。
- `BaseHideStatusFragment` 的根布局是 `fragment_base_hide_status`：纵向 LinearLayout，包含状态栏占位 View 和 ViewStub。
- `MyFragment.o()` 返回 `fragment_personal_info`（资源 ID `0x7f0c0104`，当前 API 对应 `res/layout-v17/fragment_personal_info.xml`）；该布局通过基类 ViewStub 装入根容器。它不是一个直接铺满 Activity 的独立页面。

### 个人信息与常用功能
- 顶部资料区包含头像/资料图片、修改资料入口、未登录时的“点击登录”提示、阅读时长、获得的收藏数。
- 主体使用 `NestedScrollView`，其下有“常用功能”区和多项入口。静态布局中的标签包括：
  - 我的消息
  - 历史记录
  - 书贴管理
  - 下载管理
  - 意见反馈
  - 同步收藏夹
  - 分享坏坏猫
- 页面下部还有 Banner/广告容器，以及标题为 **猫咪福利社** 的区域和 RecyclerView。
- `MyFragment.b()` 组装动态功能项模型列表；`MyFragment.i()` 创建 `WelfareAdapter` 和 `WrapGridLayoutManager`。继续追踪发现，`WelfareEntity(Config.ActivityBarModule)` 将配置模块的 `label/icon/link/loginRequired/newReminder/adSource/pid` 映射为 UI 数据；公共配置管理器 `common/framework/g/g` 处理 `sens.welfareCenter.Config.GetConfigResponse`，请求服务 `me/a/b/c.d()/e()` 构造 `GetConfigRequest`。MyFragment 通过本地配置缓存取得模块列表后交给 WelfareAdapter。故福利区条目名称/图标/跳转可由远端 ActivityBar 配置动态决定，不会全部出现在 APK 固定字符串表中。
- `MyFragment.onClick(View)` 的静态分支已映射主要常用功能目标：
  - `tv_my_news` → `MyMessageActivity`（我的消息）。
  - `tv_recommend_manager` → `BookListManagerActivity`（原“书贴管理”）。
  - `tv_download_manger` → `CacheManagerActivity`（下载管理）。
  - `tv_feedback` → `BaseApplication.getBusiness().b(context)`（反馈业务入口）。
  - `tv_record` → `ReadRecordActivity`（历史记录）。
  - `tv_sync_shelf` → 收藏夹同步流程；有登录/授权分支，进入 `MyFragment.l()/r()` 和 `favorites/framework/e/e` 回调，不是简单跳到书单页。
  - `img_setting` → `MoreSettingActivity`；`img_night` 切换阅读器 `ReadConfig.isNight` 并通知 `ReaderSuperActivity.nightModeChanged()`。
  - `tv_share` → `MyFragment.k()` 打开分享对话框；资料修改入口 `tv_modify_data` → `ModifyPersonalInfoActivity`。
- `WelfareAdapter` 按 `WelfareEntity` 的登录要求、链接、广告来源和广告 PID 处理点击；部分条目可能触发登录、广告或链接跳转。当前本地 APK 字符串表未包含“赚取现金”，不能据此判断运行时配置中没有该项目；更准确的结论是该名称可能作为远端 `ActivityBarModule.label` 下发，需真实运行时配置才能确认具体条目和顺序。
- 头像/资料区还有登录态分支；动态功能列表模型和福利区数据仍由异步回调/适配器填充，不能仅凭静态布局补造运行时项目。

## 五、与已确认的目标 UI 调整对照

以下是原版静态资源中已找到的明确对应项，可用于后续 UI 实现，不代表本轮已经改动应用代码：

| 用户要求 | 原版证据位置 | 重建时的处理方向 |
|---|---|---|
| “作品”改为“小说” | 收藏夹 `favorites_title_tab1` | 页签文案改为“小说”；还需保留或明确多类型筛选语义，不能因类名直接删掉其他类型 |
| 移除“书贴”页 | 收藏夹 `favorites_title_tab2` + `BookListFavoritesFragment` | 从收藏夹 Tab/适配器移除入口前，先确认是否还有其他页面依赖书单收藏数据；不要删除数据模型或用户数据 |
| “书贴管理”改为“书签管理” | 我的 → 常用功能 | 替换 UI 文案并将入口路由到书签管理；不应继续路由到书单管理 |
| 移除“猫咪福利社” | 我的 → 下部福利区标题及 WelfareAdapter/RecyclerView | 移除该展示区和专属适配器接线，不触碰收藏夹、阅读时长、下载管理等其它功能 |
| 保留阅读时长、下载管理 | 我的资料区与常用功能 | 继续保留原入口和对应数据/页面调用链 |

- 底部导航中的“喵星”是独立的 `BookListHomeRootFragment`（喵漫广场/喵书广场）。它与“我的”页面下可能由福利数据动态提供的现金/福利项目不是同一个入口；不得因删除福利区而误删底部喵星导航。
- 本 APK 的静态布局字符串中未发现“赚取现金”这一固定标题；福利区已确认由 `Config.ActivityBarModule` 动态供数，因此该名称若在原版运行时出现，最可能作为远端模块 label 下发。未取得运行时配置响应，不能确认该模块是否存在、排列位置或最终跳转。

## 六、验证边界与待继续追踪

- 本轮仅 APK/AXML/resources.arsc/DEX 静态分析；没有 Android 运行时页面截图、点击、滚动、登录态或网络数据验证。
- 收藏夹五个类型筛选项名称集合已确认（综合、小说、漫画、影视、其他），但运行时排列顺序尚未完全证明；MyFragment 常用功能主要点击目标已静态闭合，福利区的配置协议和数据模型已追到，但未取得真实运行时配置响应，故具体模块清单/顺序/点击目的仍未还原。
- 未运行 Gradle/JUnit/Instrumentation、API 28/35 或 GitHub Actions；未构建 APK。
- 未修改原始 APK、原始应用安装数据、原始本地数据库或用户书架数据；未访问服务器；未修改工程业务代码。
- 后续第一类任务应继续确认收藏夹筛选项的 DataType 精确顺序，并在可用且获准的运行时配置证据中核实 WelfareCenter ActivityBar 模块列表，尤其是用户提到的“赚取现金”入口是否下发及其跳转；不得猜造远端条目。

## 七、证据定位

- Fragment/基类：`MainActivity`、`FavoritesFragment`、`FavoritesNovelFragment`、`BookListFavoritesFragment`、`BookListHomeRootFragment`、`BookListHomeFragment`、`MyFragment`、`BaseEditToolbarFragment`、`BaseHideStatusFragment`。
- DEX：`classes2.dex`；资源表：`resources.arsc`。
- 布局：`res/layout-v17/activity_favorites.xml`、`res/layout/fragment_favorites_novel.xml`、`res/layout/fragment_favorites_booklist.xml`、`res/layout-v17/fragment_book_list_root.xml`、`res/layout/fragment_booklist_home.xml`、`res/layout/fragment_base_hide_status.xml`、`res/layout-v17/fragment_personal_info.xml`、`res/layout/view_favorites_type.xml`、`res/layout/view_favorites_type_item.xml`。
- 关键方法：`FavoritesFragment.y()`、`BookListHomeRootFragment.x()`、`BookListHomeRootFragment.d(I)`、`MyFragment.b()`、`MyFragment.i()`、`MyFragment.o()`。

