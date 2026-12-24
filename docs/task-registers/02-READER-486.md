# 第二类专属编号 486｜单个超高连续滚动页仍可通过 TalkBack 导航

- 日期：2026-12-24；基线 main `3990661a70bfe8db2eff98c1f955c9630a99580f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：继续先迁移旧 Badcat 阅读器，再建设多阅读器平台，最后开发 UI；本任务是第二类原生连续滚动无障碍迁移，不建平台空壳，不删除 WebView fallback。
- 根因：Task485 将 TalkBack 的 `isScrollable` 与动作可用性统一到 `canNavigateAccessibility()`，但该函数最前面仍有 `pageCount <= 1` 的全模式短路。连续滚动允许一个 measured page 本身高于 viewport（例如单张长图/超高图片页），此时 `pageCount == 1` 但 `maxOffset > 0`，触摸/惯性滚动和 `nextPage()/previousPage()` 已能在同一页内移动；TalkBack 却被报告为不可滚动，也没有前后滚动 action。
- 修复：只在离散翻页模式下要求 `pageCount > 1`；连续滚动先检查是否有章节，再依据统一 `LegadoPageScrollGeometry.maxOffset()` 判断实际 offset 是否还能前后移动。这样单页超高内容的事件 `isScrollable`、节点状态和标准 scroll action 与真实滚动能力一致。
- 上游依据：固定上游 `TextChapterLayout.kt` 的图片布局可形成超出 viewport 的 measured page height；`TextPage.height` 保存实际页面高度，不能以 page 数量推断连续滚动能力。上游分页/UTF-16 位置语义不变。
- 回归源码：新增 reader contract，锁定 pageCount 空值门禁、离散模式才执行单页限制、连续模式可按实际 maxOffset 判断，并核对 nextPage 的连续滚动分支。
- 状态：生产代码、reader contract、第二类索引、quick-start 与本任务登记同步；仅静态源码/固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总清单验证结果。WebView fallback 保留。下一条第二类专属编号 487。
