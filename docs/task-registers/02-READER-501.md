# 第二类专属编号 501｜迁移固定上游图片点击模式与双击/防抖语义

- 日期：2026-12-24；基线 main `ed7217e1ed706839d098f519bac4c6e1617b85d2`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：第二类先迁移旧 Badcat 阅读器真实能力，再建设可扩展多阅读器平台，最后开发各阅读器 UI。本任务只迁移原生 Canvas 图片点击行为，不提前建设平台，不删除 WebView fallback。
- 根因：Canvas 的 `hitTest()` 对每次图片点击都直接调用 Activity 的 `onImageClick`，Activity 又总是执行图片 click 脚本或打开预览。固定上游 `ContentTextView.click()` 实际按 `AppConfig.clickImgWay` 分支：模式 1 预览；模式 2 兼容回调且 300ms 防抖；模式 3 禁用；模式 4 首击消费、双击才执行 click 脚本；默认模式只执行 click 脚本并防抖。原生 Canvas 丢失这些用户偏好语义，导致禁用/双击模式失效、普通点击重复执行脚本及默认模式错误弹预览。
- 修复：AppConfig 从既有 `PreferKey.clickImgWay` 默认偏好读取模式；新增独立的 `LegadoPageImageClickPolicy` 状态机，保留上游 300ms 窗口与双击交替状态，并在所有内容点击时更新窗口；Canvas 图片 hit-test 按决策分别预览、派发 click callback、消费或交还页面点击。Activity 将图片预览和 click 脚本分成两个真实回调：预览模式不会误执行书源脚本；兼容模式没有脚本时仍可走预览 fallback；默认/双击模式仅按上游条件执行脚本。
- 调用链：Canvas ACTION_UP → measured column hitTest → AppConfig.clickImgWay → image click policy → `onImagePreview` 或 `onImageClick` → Activity 图片预览 / Rhino click script。TalkBack 虚拟图片节点继续提供直接可访问操作，不要求双击手势。
- 上游对照：逐段核对 pinned `ContentTextView.click()` 的 `clickImgWay` 分支和 `lastClickTime/doubleClick` 计算；不改上游、不改图片加载/缓存所有权、不改书源资源请求。
- 回归源码：新增纯 JVM `LegadoPageImageClickPolicyTest` 覆盖四种显式模式、默认脚本模式、300ms 边界、防抖、非图片点击对双击窗口的影响；扩展 Canvas contract 锁定 preference → policy → 分离回调的生产接线。测试源码已补，NOT RUN。
- 验证边界：仅完成静态源码/调用链/固定上游对照；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留；本任务不代表原生阅读器等价或退役门槛完成。下一条第二类专属编号 502。
