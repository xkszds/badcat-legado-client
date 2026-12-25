# 第一类专属登记簿：Badcat UI

专属编号从 1 开始。归类依据是任务主要交付目标为坏坏猫原版 UI、导航、书架、个人中心或界面交互。

## 已分类记录

- 第一类专属记录 1：BottomWebViewDialog edge-to-edge BottomSheet 主题。
- 第一类专属记录 2：原版主页、底部导航、Fragment 顺序与动画静态逆向；四个底部索引与 Fragment class 已由 DEX 静态指令闭合（详见 [01-BADCAT-UI-002.md](01-BADCAT-UI-002.md)）。
- 第一类专属记录 3：四个主导航页面结构与子页面调用链静态逆向；收藏夹、喵星、我的页面根布局、子 Fragment、页签标题及福利区数据适配器已追踪（详见 [01-BADCAT-UI-003.md](01-BADCAT-UI-003.md)）。
- 第一类专属记录 4：当前工程首页/底部导航/收藏夹/我的页面与原版证据及用户目标差距审计；确认首页主体空占位、导航动效近似、收藏夹右上角文件夹菜单冲突，以及我的页面核心目标功能已接入（详见 [01-BADCAT-UI-004.md](01-BADCAT-UI-004.md)）。

## 待恢复/核对

其余全局登记记录尚待恢复原始正文；不以六阶段开发标签或编号区间推断归属。


## 1 — BottomWebViewDialog edge-to-edge BottomSheet 主题

- 日期：2026-12-23；来源：原第三类记录 489 第 7 项；归属第一类 Badcat UI（浏览器/验证弹窗外观主题），不是第三类运行时，也不是第二类阅读器排版。
- 修正：BottomWebViewDialog 的 BottomSheet theme 显式设置 `android:windowIsFloating=false`，使弹窗符合 edge-to-edge bottom sheet 预期。
- 原始提交：`7155f8b7`（该提交还包含第二类阅读器契约路径修正，分类分别登记）。静态源码审查；未执行 Android UI 验收。


## 2 — 原版主页、底部导航、Fragment 顺序与动画静态逆向

- 日期：2026-12-25；目标：坏坏猫 1.5.0.5 首页布局、主页分类顺序、顶部滚动、底部导航、Lottie 选中动画与下载浮层。
- 结果：静态逆向已归档，明确记录默认分类 [0,2,3,4]、滚动/alpha 公式、底部四入口索引及动画参数；新增追踪 `MainActivity.<init>()` → `MainActivity$1(ArrayList)` → `n` → `MainActivity.a(int)`，已闭合 0 搜索/HomeFragment、1 收藏夹/FavoritesFragment、2 喵星/BookListHomeRootFragment、3 我的/MyFragment。`onCreate` 为 native 不再构成该静态映射的阻塞。
- 验证：只做 APK/AXML/DEX/JSON 静态分析；未做真机/模拟器动态验证，未改业务代码、原 APK/数据、workflow，未启动 CI 或构建 APK。
- 详情：[第一类专属记录 2](01-BADCAT-UI-002.md)。下一条第一类专属编号：**3**。


## 3 — 四个主导航页面结构与子页面调用链静态逆向

- 日期：2026-12-25；目标：从四个底部 Fragment 继续追踪根布局、ViewPager 子页、Tab 标题、列表/网格组件及“我的”动态功能区。
- 结果：收藏夹两页为“作品/书贴”，五类筛选名称集合为“综合/小说/漫画/影视/其他”，且筛选回调传入 FavoritesNovelFragment；喵星两页为“喵漫广场/喵书广场”；我的页面由状态栏外壳 + ViewStub + 个人资料布局组成，常用功能点击目标已追到消息、书单管理、下载、反馈、历史、收藏同步、设置、夜间模式和分享，福利区为 WelfareAdapter 动态网格，数据来自 WelfareCenter Config.ActivityBarModule（label/icon/link/loginRequired 等字段），名称可远端动态下发；本地 APK 未固定包含“赚取现金”文案，需运行时配置才能确认。
- 验证：APK/AXML/resources.arsc/DEX 静态分析；未做真机/模拟器页面动态验收，未改业务代码、原 APK/数据、workflow，未启动 CI 或构建 APK。
- 详情：[第一类专属记录 3](01-BADCAT-UI-003.md)。下一条第一类专属编号：**4**。


## 4 — 当前工程 UI 与原版证据/用户目标差距审计

- 日期：2026-12-25；目标：对照当前 MainActivity、MainBottomNavigation、FavoritesActivity、MyActivity 与原版静态证据/用户目标。
- 结果：首页主体仍为空占位，缺原版热门搜索/漫画推荐；三入口底栏符合当前目标但尺寸/颜色/Lottie 动效不一致；收藏夹已隐藏书贴页并使用“小说”，但右上角菜单仍含文件夹开关、长按仍为多选；我的页已移除福利区、保留阅读时长/下载管理/书签管理和五次版本点击隐藏书源入口。
- 验证：只读当前源码和 APK 任务记录；未改业务代码、未构建、未启动 CI、未做设备截图/交互验收。
- 详情：[第一类专属记录 4](01-BADCAT-UI-004.md)。下一条第一类专属编号：**5**。
