# 第二类专属编号 489｜布局前恢复请求先验证章节锚点有效性

- 日期：2026-12-24；基线 main `e752724962f08c82bd80a17e94be6f795be44914`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task488 引入首次布局前 pending layout anchor 后，`scrollToLayoutPosition()` 在 viewport 零高度时先排队并返回 true，未先检查 UTF-16 位置是否实际落在任何 measured line 内。无效/越界书签因此会被误报为已接收，首次布局时再被静默消费。
- 修复：先根据不可变章节页/行和 `scrollPageHeights()` 解析目标行；空页或无匹配 measured line 时立即返回 false，不创建 pending target。只有真实可定位的锚点才在 viewport 尚未测量时排队；viewport 已就绪时继续使用同一行偏移与 `offsetForViewportAnchor` 恢复。
- 调用链：书签/阅读位置 → `showLayoutPosition()` → `scrollToLayoutPosition()` 先校验 measured chapter UTF-16 range → 有效目标在零高度阶段进入 pending → 首次布局消费；无效目标 fail-closed，不伪报成功。
- 回归源码：新增 reader contract，锁定 measured target lookup 必须早于 viewport 零高度排队分支，并保留空页/无匹配行拒绝。
- 状态：生产调用链、reader contract、第二类索引、quick-start 与任务登记同步；仅静态源码及固定上游契约审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总清单验证结果。WebView fallback 保留。下一条第二类专属编号 490。
