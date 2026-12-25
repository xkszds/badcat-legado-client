# 第一类专属编号 2｜原版首页、底部导航、Fragment 顺序与动画静态逆向

- 日期：2026-12-25；类别：第一类 Badcat UI；基线：`main@d76b8472c21260153bbf582681eab02053f6de2a`。
- 目标 APK：坏坏猫 1.5.0.5，包名 `com.hhm.verticalsearch`。
- APK SHA-256：`a62c16d99547854ff313f229649762f2d7898b4e2e0dc66574df4c43fa62480e`。
- 辅助 DEX ZIP SHA-256：`f747fa1c684ef568e3da1d857dbebdcbb7687e2db4c58a4390282948f5681d10`。
- 证据范围：APK 的 `AndroidManifest.xml`、`resources.arsc`、布局 AXML、`classes2.dex/classes3.dex/classes5.dex` 和 Lottie JSON/图片资源。全程只读原始 APK，没有修改 APK、安装数据或用户本地数据。

## 一、主页面结构

### Activity 外壳
- `MainActivity` 对应 `res/layout/activity_main.xml`。
- 根布局为全屏 `RelativeLayout`；主体内容位于 `LinearLayout -> FrameLayout`，底部固定 `BottomToolbarView`。
- `BottomEditView`、`PhoneBindTipView` 默认隐藏。
- 右下角下载浮层为 `LottieAnimationView#lottie_download`（资源 ID `0x7f09031f`），默认 GONE。

### 搜索主页
- `HomeFragment` 对应 `res/layout/fragment_home.xml`，根布局为 `ConstraintLayout`。
- `FixedViewPager`（`0x7f0906b3`）占满页面；顶部区域是 `ConstraintLayout`（`0x7f09030b`），背景资源 `bg_homepage_top`。
- Logo 图片视图 ID `0x7f090168`，初始资源 `homepage_logo`；搜索输入区显示“搜索小说、漫画”，右侧历史图标为 `homepage_search_history`。
- 顶部分类使用 `TabIndicator`（`0x7f090447`）；下方有初始隐藏的 RecyclerView 和 ViewStub（`0x7f0906b6`）。
- APK 内图片尺寸：`bg_homepage_top.png` 为 1080×639；`homepage_logo.png` 为 657×333；`homepage_search_history.png` 为 60×60。它们来自 xxhdpi 资源目录，不能直接把像素数当成 dp。
- 布局尺寸使用资源别名：顶部高度 `home_top_layout_height -> dp_213`；Logo `dp_244 × dp_111`；搜索框 `dp_324 × dp_48`。这些是资源引用，不把压缩资源中的 complex 编码误报成最终运行时 dp。

### 搜索主页内容
- `fragment_home_search_txt.xml`：含“大家都在搜”“查看更多”和 1–6 排名的纵向热门搜索条目。
- `fragment_home_search_comic.xml`：含“大家都在搜”“更多”，漫画推荐区域为 2 行 × 3 列，共六个封面/标题位。
- `HomeFragment.p()` 按分类列表创建 `HomeMsgFlowFragment`，交给 `TabFragmentAdapter` 和 `FixedViewPager`；offscreen page limit 设置为 4。

## 二、主页分类的准确数据

- `HomeFragment.o()` 读取配置键 `key_server_home_tab_order`；有效的列表配置会被解析、校验后用于替换默认顺序。
- DEX 中内置默认数组已逐项还原为 **[0, 2, 3, 4]**。
- `common.a.l.j(int)` 的标题资源映射：2 → 漫画；3 → 影视；4 → 小说；其他值走默认“综合”。因此默认显示顺序为 **综合 → 漫画 → 影视 → 小说**。
- `HomeFragment.d(int)` 的底层类型转换是另一套映射：0 → `DATA_TYPE_NOVEL`；2 → `DATA_TYPE_COMIC`；其他值 → `DATA_TYPE_ALL`。显示标题编号与底层 DataType 不是一一对应关系，不能把标题编号直接当成 protobuf DataType 编号。
- `key_hide_tab_type` 也参与分类过滤分支；具体隐藏行为受该配置值影响，不将其误写成所有安装环境都固定隐藏某个分类。
- 当前分类通过 `key_homepage_current_tab` 持久化；`HomeFragment$2.onPageSelected()` 同步 TabIndicator、通知当前子页并写入该键。

## 三、主页 Logo 与滚动联动

- `HomeFragment.a(HomeLogoEntity)` 将服务返回的 `HomeLogoEntity.picUrl` 加载到 Logo ImageView；若 `link` 有效，会为 Logo 设置点击监听并打开对应网页。因此 XML 中的 `homepage_logo` 是初始图，运行时可能被服务端 Logo 替换。
- `HomeFragment.getMaxScrollY()`：读取 Logo ImageView 的实际高度，再减去系统资源 `status_bar_height`（通过 `Resources.getIdentifier("status_bar_height","dimen","android")` 获取）；结果转为整数。不是简单用屏幕高度计算。
- `HomeFragment.setScrollY(int,boolean,int)`：使用第一个整数滚动坐标，将其限制在 0 到 maxScrollY 范围内；顶部容器 Y 设置为负的限制后坐标，即 `topY = -clamp(scrollY, 0, maxScrollY)`。随后更新子页面滚动状态并刷新 Logo alpha。
- `HomeFragment.u()`：`logoAlpha = 1 - abs(topY) / maxScrollY`，按滚动比例线性淡出。
- `HomeFragment$1.onGlobalLayout()` 会触发 alpha 更新；`HomeFragment$2.onPageScrolled()` 将滚动进度转发给 TabIndicator。
- `MainActivity.setScrollY()` / `getMaxScrollY()` 通过当前 Fragment 的 `booklist.listener.a` 接口转发滚动事件；这是页面滚动与顶部容器联动的宿主桥接点。

## 四、底部四个导航入口与动画

### 布局和顺序
四个入口等权排列，图标在上、文字在下；每项含静态 ImageView 与默认隐藏的 LottieAnimationView：
| 索引 | 入口文字 | 容器 ID | 静态图标资源 | 选中动画 |
|---:|---|---|---|---|
| 0 | 搜索 | `ll_home` | `homepage_search_normal` | `search_select.json` |
| 1 | 收藏夹 | `ll_favorites` | `favorite_normal` | `favorite_select.json` |
| 2 | 喵星 | `ll_find` | `find_normal` | `find_select.json` |
| 3 | 我的 | `ll_more` | `mine_normal` | `mine_select.json` |

- 四个容器实际点击 ID：`0x7f0903c9`、`0x7f0903c5`、`0x7f0903c6`、`0x7f0903d0`；DEX sparse-switch 明确映射为 0、1、2、3。
- 静态图标和 Lottie 画布资源尺寸均为 90×90 像素；布局引用 `dp_26` 图标、`textsize_10` 文字、`dp_52` 底栏高度和 `dp_6` 顶部阴影。保留原始资源别名，不将资源编码当作未经验证的 dp 值。
- 未选中文字色 `text_gray2_FF` = **#C0C0C0**；选中文字色 `text_theme_FF` = **#4F91FF**。
- 点击新入口时走监听器 `a(index)`；重复点击当前入口走 `b(index)`，两条回调语义不同。
- 选中态切换静态图与 Lottie View；动画 helper 调用 `setAnimation`、关闭重复播放（repeat count 0）再播放，故为单次播放，不循环。

### Lottie 动画文件实测元数据
| 动画 | 画布 | FPS | 合成帧数 | 合成时长 |
|---|---:|---:|---:|---:|
| `search_select.json` | 90×90 | 30 | 35 | 1.1667 秒 |
| `favorite_select.json` | 90×90 | 30 | 50 | 1.6667 秒 |
| `find_select.json` | 90×90 | 30 | 60 | 2.0000 秒 |
| `mine_select.json` | 90×90 | 30 | 69 | 2.3000 秒 |

- 四份 JSON 均为 3 个矢量形状图层，不依赖外部图片。
- 关键帧时间覆盖 0–20 帧（约 0.667 秒）；合成总时长更长，后段包含静止保持帧，不能把总时长误说成持续运动时长。
- 主要矢量颜色为主题蓝 **#4F91FF** 和黄色约 **#FFCD3B**。

## 五、下载动画

- 主 Activity 的右下角 `lottie_download` 默认 GONE；对应 `assets/home_download/data.json` 画布 166×175、30 FPS、25 帧，总时长约 0.833 秒，含 3 层（1 个图片层 + 2 个矢量层）。
- `MainActivity.checkDownload(ZZ)` 检查多个下载任务管理器状态，再调用动画 helper 显示/更新或停止动画；不是固定常驻装饰。
- `MainActivity.onResume()` 会重新检查；`onCacheUpdate()` 收到 `KEY_BOOK_CACHE_DONE` 时也会重新检查。
- APK 另有 `tool_download`、`download`、`web_download` 动画资源；它们不是此处主主页右下角浮层的 `home_download`。

## 六、底部导航与 Fragment 的准确对应关系（静态映射已闭合）

### 列表初始化证据
- `MainActivity.<init>()` 的 DEX 指令创建 `MainActivity$1(this)`，并将返回对象写入字段 `MainActivity.n`。
- `MainActivity$1` 的 class definition 明确显示其父类为 `java.util.ArrayList`；其构造方法按以下顺序执行四次 `add()`：
  1. `HomeFragment.e()` → 通过 `MainActivity.a(MainActivity, HomeFragment)` 写入字段 `l` → 加入列表。
  2. `FavoritesFragment.e()` → 通过对应静态赋值方法写入字段 `k` → 加入列表。
  3. `BookListHomeRootFragment.e()` → 通过对应静态赋值方法写入字段 `j` → 加入列表。
  4. `MyFragment.e()` → 通过对应静态赋值方法写入字段 `i` → 加入列表。
- 四个静态赋值方法的字段写入类型与目标 Fragment 完全一致；列表构造顺序因此可直接复核，不依赖字段声明顺序或运行时猜测。
- `MainActivity.a(int)` 从 `n` 读取 `n[index]`，隐藏其它已添加 Fragment，再按数字字符串 tag 查找/添加目标 Fragment，最后 show 并 `commitAllowingStateLoss()`。
- `MainActivity$2` 的 class definition 声明实现 `BottomToolbarView$a`；其 `a(int)` 将 index 转交给 `MainActivity.a(int)`。底部点击监听器已由 `BottomToolbarView.onClick()` 将四个入口的 sparse-switch 索引 0–3 分发到回调。

### 最终索引映射
| 底部索引 | 底部入口 | 列表元素 | MainActivity 字段 |
|---:|---|---|---|
| 0 | 搜索 | `HomeFragment` | `l` |
| 1 | 收藏夹 | `FavoritesFragment` | `k` |
| 2 | 喵星 | `BookListHomeRootFragment` | `j` |
| 3 | 我的 | `MyFragment` | `i` |

### native 边界澄清
- `MainActivity.onCreate(Bundle)` 确实在 DEX 中标记为 native，不能从该方法体还原初始化流程；但这不妨碍本映射：Fragment 列表 `n` 已在可分析的 Java 构造方法 `MainActivity.<init>()` 中通过 `MainActivity$1` 建立。
- `MainActivity.g()` 返回的三项列表是 Favorites/My/Search 相关服务管理对象，不是底部四个 Fragment 的顺序表；不得用它推断导航顺序。
- **结论：底部索引 0–3 与 Fragment class 的一一对应关系已由 APK 内 DEX 静态指令闭合；不需要为了确认该静态顺序再依赖 native-loader 或动态 FragmentManager 观察。** 这不代表已完成真机点击/页面切换动态验收。

## 七、主页分类 TabIndicator 样式

- XML：`clickTabScroll=true`、`hasTabScroll=true`、`isRoundScroll=false`、`isWrapContent=false`、`tabScrollLength=0.5`、`tabTitleTextBold=true`。
- XML 默认标题/滚动指示颜色为白色；`HomeFragment.q()` 再设置 `state_text_tab_home_color`。
- 主页分类文字状态色：选中 **#353538**，未选中 **#999999**；滚动指示器白色。它与底部导航的蓝/灰色方案不是同一套。

## 八、验证与结论边界

- 本记录是对 APK 资源、AXML、DEX 和 Lottie JSON 的静态逆向结果；可由文件、资源 ID、方法签名和指令证据复核。
- 未在 Android 运行时播放动画，未在真机/模拟器观察滚动曲线或实际点击四个底部入口；Fragment 列表顺序由 Java 构造方法和 DEX 指令静态确认，未进行运行时 FragmentManager 观测。
- 未修改原始 APK、原始应用安装数据或本地数据库；未访问服务器；未改工程业务代码；未运行 Gradle/JUnit/Instrumentation、API 28/35、GitHub Actions；未构建 APK。
- 后续若要验证导航实际表现，应在允许的测试环境中观察四个入口点击后的页面切换；这属于动态 UI 验收，不再是 Fragment 静态映射的阻塞项。

## 九、证据定位

- 布局：`res/layout/activity_main.xml`、`res/layout/layout_bottom_toolbar_view.xml`、`res/layout/fragment_home.xml`、`res/layout/fragment_home_search_txt.xml`、`res/layout/fragment_home_search_comic.xml`。
- DEX：`classes2.dex`（MainActivity、HomeFragment、BottomToolbarView、HomeMsgFlowFragment）；`classes3.dex`（TabIndicator、尺寸工具）；`classes5.dex`（`sens.Base.DataType`）。
- 动画：`assets/search_select.json`、`assets/favorite_select.json`、`assets/find_select.json`、`assets/mine_select.json`、`assets/home_download/data.json`。
- 图片：`res/mipmap-xxhdpi/bg_homepage_top.png`、`homepage_logo.png`、`homepage_search_history.png` 及四个底部静态图标。
