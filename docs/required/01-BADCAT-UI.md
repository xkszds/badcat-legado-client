# 第一类必读清单：Badcat 原版 UI、页面结构与交互

> 开始第一类任务：读总流程 [00-MASTER-WORKFLOW.md](00-MASTER-WORKFLOW.md) + 本文件。通常不读其他四类；跨类时才追加受影响清单。UI map 和旧项目清单为证据/历史资料。

## A. 第一类框架：大类 / 小类 / 完成情况

> 本节只建立与第三类相同的分层导航和完成情况索引。下方原有目标、要求、范围、实施顺序及历史记录均保留，不改写其原文。状态只表示已有记录中的实现进度，不代表分类验收。

### 大类 0：原版基线与交互规范
| 小类 | 工作内容 | 已完成什么 | 当前状态 |
|---|---|---|---|
| 0.1 原版证据基线 | 原版 APK、页面资源、截图和方法级证据 | 已建立原版 APK/页面资源索引，并以原版 APK、用户截图和真实交互作为基线 | 部分完成；逐屏截图与精确控件测量未完成 |
| 0.2 用户交互要求 | 页面布局、入口、菜单、导航和返回行为 | 已将收藏夹、导航、书签管理及移除入口等明确要求写入本清单 | 已登记；全部交互尚未验收 |

### 大类 1：主框架、首页与导航
| 小类 | 工作内容 | 已完成什么 | 当前状态 |
|---|---|---|---|
| 1.1 主壳与底部导航 | MainActivity、底部导航、页面切换 | MainActivity/MainBottomNavigation 已有搜索、收藏夹、我的等导航调整 | 部分实现 |
| 1.2 首页 | 首页布局、入口、状态与跳转 | 已纳入原版首页恢复范围；现有实现记录未提供完整首页 parity 证据 | 待验收 |
| 1.3 我的页面 | 个人中心入口、设置和工具导航 | 已有历史、书签管理、书源目录和替换规则入口基础 | 部分实现 |

### 大类 2：搜索流程
| 小类 | 工作内容 | 已完成什么 | 当前状态 |
|---|---|---|---|
| 2.1 搜索首页 | 搜索入口、搜索类型和页面状态 | 已有小说/漫画/综合选择 | 部分实现 |
| 2.2 搜索来源切换 | 来源 tabs、类型与来源组合筛选 | 已有来源 tabs 基础 | 部分实现；真实筛选行为待验收 |
| 2.3 搜索结果 | 结果列表、加载/空/错误状态 | 已有结果列表及加载、空、错误状态 | 部分实现 |
| 2.4 分页与并发 | 分页边界、请求取消、并发状态 | 已有分页基础记录 | 未验收；并发取消和分页边界待测 |
| 2.5 搜索返回与状态恢复 | 返回栈、筛选状态和页面恢复 | 已列入原版结构恢复范围 | 未验收 |

### 大类 3：书籍/漫画详情与目录入口
| 小类 | 工作内容 | 已完成什么 | 当前状态 |
|---|---|---|---|
| 3.1 书籍详情 | 详情页面结构、信息区和操作入口 | 已列入实施范围和顺序 | 未验收；无完整 parity 证据 |
| 3.2 漫画详情 | 漫画详情与操作流程 | 已列入整体 UI 范围 | 未验收 |
| 3.3 目录入口 | 从详情进入目录及页面状态 | 已有目录入口基础的总体规划 | 未验收 |

### 大类 4：收藏夹与文件夹管理
| 小类 | 工作内容 | 已完成什么 | 当前状态 |
|---|---|---|---|
| 4.1 收藏夹主体 | 小说类别、列表/网格和展示 | 已有文件夹、卡片网格基础 | 部分实现 |
| 4.2 文件夹与筛选排序 | 文件夹、筛选、排序和管理入口 | 已有文件夹、筛选/排序和管理入口基础 | 部分实现 |
| 4.3 长按移动 | 长按书籍、移动操作和目标文件夹选择 | 已登记用户要求和验收条件 | 未验收 |
| 4.4 三点菜单 | 菜单项目、顺序和开关入口 | 已登记按用户截图实现的要求 | 未验收 |
| 4.5 收藏类别与顶部入口 | 小说分类位置、移除顶部书贴入口 | 已登记“小说”类别及移除顶部书贴入口要求 | 未验收；需截图核对 |

### 大类 5：我的页面、设置与工具入口
| 小类 | 工作内容 | 已完成什么 | 当前状态 |
|---|---|---|---|
| 5.1 历史入口 | 阅读历史入口和页面导航 | 个人中心已有历史入口基础 | 部分实现 |
| 5.2 书签管理 | 书签集中管理和入口命名 | 个人中心已有书签管理入口基础 | 部分实现；数据与原版行为待验收 |
| 5.3 书源/规则工具入口 | 书源目录、替换规则等入口 | 已有书源目录和替换规则入口基础 | 部分实现 |
| 5.4 已移除入口 | 猫咪福利社、喵星、排行榜、今日抽奖等 | 已将不得自行恢复的要求写入清单 | 已登记；逐屏核对待完成 |

### 大类 6：视觉一致性、状态与验收
| 小类 | 工作内容 | 已完成什么 | 当前状态 |
|---|---|---|---|
| 6.1 视觉规范 | 图标、颜色、字体、间距、弹窗 | 已明确以原版为准的恢复要求 | 未完成逐项测量 |
| 6.2 页面状态 | 加载、空、错误及弹窗状态 | 搜索页已有加载/空/错误状态基础 | 局部实现 |
| 6.3 截图回归 | 逐屏截图、尺寸/色值/图标对照 | 已确定截图对照作为验收方式 | 未完成 |
| 6.4 自动化与真机 | Espresso、关键操作和人工设备验收 | 已列入实施顺序 | 未完成 |


## 目标与边界

以 Badcat 1.5.0.5 原版 APK、用户截图、真实交互和方法级证据为准，恢复原版页面、图标/颜色、控件位置、菜单、导航和返回栈。可用现代 Kotlin/Android 实现，但不得擅自重设计。原 APK/DEX 只读；新客户端独立包身份，不覆盖原应用数据。Legado 只提供数据，不取代 Badcat UI。

## 必须保持的用户要求

- 首页、主导航、搜索入口、搜索结果、类型/来源切换、历史、详情、目录入口按原版结构和状态还原。
- 收藏夹中小说/作品入口按用户指定位置布局；不保留顶部书贴入口。
- 去掉右上角独立文件夹快捷选项；长按书籍出现移动操作，再选择文件夹。
- 三点菜单按用户提供截图实现；小说文件夹开关等选项放三点菜单，默认书籍展示不被改变。
- 收藏夹类别按用户确认使用“小说”；不恢复书贴分类。
- 我的页面移除“猫咪福利社”；“书贴管理”改为“书签管理”，阅读书签集中显示。
- 已移除的喵星、排行榜、今日抽奖等入口不得自行恢复；以用户最后确认的导航结构为准。
- 后续新截图/明确要求优先于旧描述，必须更新本清单并加验收点。

## 范围

首页/底部导航；搜索首页/结果/来源 tab/类型/分页；书籍与漫画详情；目录入口；收藏夹/文件夹/筛选/排序/长按移动/三点菜单；我的/设置/历史/书签管理；图标、颜色、字体、间距、弹窗、加载/空/错误状态。

## 当前实现记录（非最终验收）

- MainActivity/MainBottomNavigation 有搜索、收藏夹、我的等导航调整。
- 搜索页有小说/漫画/综合选择、来源 tabs、结果、分页、加载/空/错误状态。
- 收藏夹有文件夹、卡片网格、筛选/排序和管理入口基础。
- 个人中心有历史、书签管理、书源目录和替换规则入口。
- 这些记录不代表截图 parity、真实类型筛选或全部交互已完成。

## 未完成验收

- 所有原版页面逐屏截图对照和精确尺寸/色值/图标测量。
- 长按移动、三点菜单、文件夹状态与用户截图一致。
- 搜索类型/来源筛选、并发取消、分页边界和返回栈正确。
- 所有按钮和菜单均有真实行为，无假数据/空入口。
- 关键页面截图对比、Espresso 冒烟和 Android 真机人工验收。

## 实施顺序

1. 固定原版页面/控件/状态/操作矩阵和截图哈希。
2. 主壳、导航、首页、搜索首页。
3. 搜索结果、类型/来源、详情、目录入口。
4. 收藏夹、文件夹、长按移动、三点菜单。
5. 我的、设置、工具入口。
6. 截图回归 + Espresso + 人工真机验收。

## 每次任务登记与回填

改 UI 前登记页面/状态、原版证据、用户要求、Activity/ViewModel/Repository、操作行为、测试/截图、数据风险和排除项。完成后记录文件、截图差异、测试、CI、真机结果和遗留问题。

**当前状态：部分实现，未验收。**


## 统一缺陷修复优先级（所有模块强制）

- **只修复影响正常使用的 Bug。** 优先处理正常使用时会导致闪退、白屏、页面打不开、书源搜索或解析失败、登录失败、正文无法加载、数据丢失，或导致主要功能无法操作的问题。
- **暂缓不影响使用的低频 Bug。** 对触发条件苛刻、正常使用基本遇不到、且不影响主要功能的问题，不投入当前修复主线；可简要登记，等主线完成或出现真实影响证据后再评估。
- **不扩大修复范围。** 不为难触发、无实际使用影响的小 Bug 引入大改动或重构。优先局部修复，保护原有功能、用户数据和兼容性。
- **例外。** 即使触发频率低，只要可能造成数据丢失、隐私/安全风险或不可恢复损害，仍按高优先级处理。
- **验收原则。** 以正常用户流程是否恢复为准；低优先级暂缓项不得阻塞主要功能交付，也不得将暂缓项写成已修复。


## BUG 登记：BADCAT-SEARCH-DETAIL-BACKSTACK-20261208-001

- **状态：** REGISTERED / INVESTIGATION PENDING / NOT VERIFIED。
- **起始 exact HEAD：** `0ad9f17cca02e26aab723419db8a5faccae1e4e8`；分支 `integration/legado-upstream-runtime`。
- **用户可复现现象：** 搜索书籍 → 进入书籍简介/详情 → 点击左上角返回，页面直接回到搜索栏（搜索首页），而不是原搜索结果；在该搜索栏再次搜索后，页面又直接返回主页，搜索结果页未按预期显示。
- **目标行为：** 详情页返回必须恢复原搜索结果页及其查询/筛选/分页状态；从恢复后的搜索页再次发起搜索，结果仍留在搜索结果页，不应跳转主页。保留现有页面样式和控件，不做 UI 重设计。
- **初始范围：** 仅排查并修复 Badcat 搜索页、搜索结果页、书籍详情页之间的导航栈/返回处理/搜索提交目标。先追踪真实入口和返回链，再将允许路径收窄到实际 Activity/Fragment/NavHost/ViewModel 与对应测试文件。
- **允许修改：** 实际涉及的 `app/src/main/java/**` 搜索/详情/导航文件；对应 `app/src/test/**` 或 `app/src/androidTest/**` 回归测试；本分类清单；本任务审计文件。不得修改 Legado runtime、书源规则、数据库 schema、工作流、分支配置或其他 UI 模块。
- **必须审查：** 搜索入口从首页进入的首次导航；搜索结果打开详情时的导航方式（startActivity/finish/launchMode/NavController/自定义返回）；详情左上角返回与系统返回是否一致；详情完成/异常路径；从搜索页第二次搜索时是否复用旧 Activity、清空 task、错误 finish 或导航到 MainActivity；查询文本、来源/类型筛选、分页和滚动状态的 owner。
- **风险：** 避免通过启动新的搜索 Activity 造成重复栈；避免详情页错误地 finish 原搜索页或把 MainActivity 设为返回目标；避免重建搜索页导致查询/筛选/分页状态丢失；避免系统返回与左上角返回行为分叉；不得影响首页其他入口进入搜索的行为。
- **回归验收：** (1) 首页→搜索→搜索结果→详情→左上角返回，仍在原搜索结果；(2) 同一路径使用系统返回，结果一致；(3) 返回后再次搜索，仍显示新搜索结果，不回主页；(4) 连续打开不同书籍详情并返回，栈不累积/不跳页；(5) 从首页首次打开搜索、从其他入口打开搜索的既有流程不回归；(6) 查询文本及已选类型/来源状态按原实现恢复。
- **验证边界：** 只运行与本修复直接相关且已授权的定向检查；不启动八大类完整验收、不运行第二层、不修改或取消任何工作流/CI。若需额外 Android instrumentation/真机验收，先按当前两层门禁记录为待验收，不得擅自启动第二层。
- **退出条件：** 根因由实际导航调用链和回归测试明确证明；修复不改变 UI 视觉；上述关键回归覆盖完成；完整 diff 和 exact HEAD 经复核。若发现根因跨越登记范围，先暂停并补充登记。


### Investigation checkpoint — exact source call chain (9e93d2cf920be69271b1ea873525d7459c12fa69)

- `SourceSearchActivity.createResultCard()` opens `SourceBookActivity` with a plain explicit `startActivity(Intent(...))`; no clear-task/new-task flags are attached.
- `SourceBookActivity` top-left back control calls `finish()`. There is no detail-side code path that intentionally launches `MainActivity` for this action. Under a normal Android task stack, this should reveal the existing `SourceSearchActivity` instance.
- Confirmed state-restoration defect in `SourceSearchActivity`: `onSaveInstanceState()` stores the query, page, source index and result JSON, but `restoreSearchState()` immediately returns unless `saved_search_has_snapshot == true`. A search still in progress (including partial results, because the flag is set only when the final snapshot completes) therefore loses its saved query/results after Activity recreation. Content type and ScrollView position are not saved either.
- The normal `SourceSearchActivity.search()` path does not call `finish()` or launch `MainActivity`; the only inspected search-to-home clear-top route is `MainBottomNavigation.navigate("search")`, which is not used by the Search/Book detail screens. Therefore the second reported jump to Home is not yet source-attributed; do not paper over it with speculative task flags.
- **Narrow implementation scope:** `app/src/main/java/app/badcat/client/SourceSearchActivity.kt`; new pure state codec `app/src/main/java/app/badcat/client/SearchScreenState.kt`; new regression tests `app/src/test/kotlin/app/badcat/client/SearchScreenStateTest.kt`; this audit and this category checklist only. Preserve the standard Activity back stack. Add complete/incomplete search-state restoration, including query/type/page/source/results/failures/scroll; an incomplete saved search must be eligible for a retry after sources reload.
- **Remaining investigation:** verify all actual navigation entry points and whether any result path invokes `MainBottomNavigation`; after the state fix, retain the second symptom as blocked until a source-backed or runtime reproduction identifies its route.


### Implementation checkpoint — BADCAT-SEARCH-DETAIL-BACKSTACK-20261208-001

- Implemented resilient search-screen saved state for query/type/page/source selection/results/failures/scroll; incomplete search state now survives Activity recreation and is retryable after sources reload.
- Added SearchScreenStateTest for completed and incomplete round-trip plus malformed state handling.
- Changed paths: SourceSearchActivity.kt, new SearchScreenState.kt, new SearchScreenStateTest.kt, task audit.
- Status: IMPLEMENTED / FOCUSED TESTS PENDING / SECOND HOME-JUMP CAUSE STILL UNATTRIBUTED.


## BUG 登记：BADCAT-SEARCH-BAR-LAYOUT-20261208-020

- **关联任务：** `R3-LAYER1-APP-AND-SEARCH-BAR-REPAIR-20261208-020`；起始 HEAD `455a62b90ad3872d338beb9487c6cf15be0f6e0a`。
- **目标：** 恢复首页搜索栏位置选项为靠上/居中/靠下 `8/24/40dp`，默认 `24dp`；保留高度选项 `34/38/42/46dp`，首页与结果页一致；从布局设置返回时即时应用高度和位置；结果页返回控件与搜索栏放在同一 `48dp` 高行中垂直对齐。
- **关联旧修复：** 保留 `BADCAT-SEARCH-DETAIL-BACKSTACK-20261208-001` 已实现的查询/类型/页码/来源/结果/失败/滚动状态恢复和可重试行为；其现有 `SearchScreenStateTest` 必须随本轮 App 单元测试执行。
- **允许文件：** `MainActivity.kt`、`LayoutSettingsActivity.kt`、`SourceSearchActivity.kt`、`BadcatSearchBarView.kt`、新建纯逻辑 `HomeSearchBarLayout.kt` 与测试 `HomeSearchBarLayoutTest.kt`，以及本清单和关联任务审计。
- **风险/禁止：** 不改首页/搜索页原有层级、搜索类型、来源筛选、导航栈和书源搜索行为；不以猜测方式修复尚未归因的“再次搜索跳主页”现象；不修改工作流/分支/数据库或 Legado Runtime。
- **验收：** 位置配置只接受 `8/24/40`，旧值迁移到默认 `24`；高度只接受 `34/38/42/46` 且首页/结果页一致；返回设置页后无需重启即可应用；结果页控件处于同一 48dp 行；状态恢复测试通过。自动化测试不替代真机截图/触控验收。
- **状态：** REGISTERED / IMPLEMENTATION NOT STARTED / NOT VERIFIED。


### BADCAT-SEARCH-DETAIL-BACKSTACK-20261208-001 — follow-up

- Preserve the existing search-state restoration implementation and tests; the empty in-flight search snapshot regression is now covered as well.
- The detail toolbar still finishes only the detail Activity, preserving the existing search Activity beneath it. No source-backed cause has been found for the separate second-search-to-Home report, so that symptom remains open rather than receiving speculative navigation changes.
- Focused tests / exact-HEAD validation: pending.
