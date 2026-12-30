# 第二类专属编号 487｜未布局视口的 TalkBack 查询安全降级

- 日期：2026-12-24；基线 main `45207b4d66698c9f357866330e31fc720d047fff`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器真实功能迁移，再建设多阅读器平台，最后做各阅读器 UI；本任务继续第二类 Canvas 阅读器真实调用链迁移，不建空壳平台、不删除 WebView fallback。
- 根因：章节模型可能先于 View 首次测量到达。此时 `pageCount > 0`，但 `scrollPageHeightPx() == 0`。`LegadoPageScrollGeometry.maxOffset()` 和 `visiblePages()` 明确要求正 viewport 高度；Task485/486 的事件元数据、节点 RangeInfo、可见页范围和虚拟节点 provider 有调用路径未做零高度门禁。TalkBack 在布局完成前查询节点/事件可能触发 `IllegalArgumentException`，使章节加载与无障碍查询互相干扰。
- 修复：连续滚动虚拟目标枚举在 viewport 高度非正时返回空集合；事件的 scrollY/maxScrollY 与节点 RangeInfo 在未布局时安全归零；可见页范围回退到当前逻辑页；正常正高度仍走统一 maxOffset/visiblePages 几何。几何函数继续保留严格参数约束，不用放宽底层契约掩盖调用方生命周期错误。
- 上游依据：固定上游 `TextPage` 独立保存每页测量高度，`TextChapterLayout` 依赖 `ChapterProvider.visibleHeight` 测量页面；页面模型存在并不意味着宿主 View 已完成测量。故视口是否可用必须由宿主当前尺寸判定。
- 回归源码：新增 reader contract，覆盖 targets 空集合、滚动事件归零、RangeInfo 归零与可见页范围回退，防止未布局时调用要求正高度的几何方法。
- 状态：生产代码、reader contract、第二类索引、quick-start 与本任务登记同步；仅静态源码/固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总清单验证结果。WebView fallback 保留。下一条第二类专属编号 488。
