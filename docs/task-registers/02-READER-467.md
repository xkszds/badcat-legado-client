# 第二类专属编号 467｜为 Canvas 阅读器补齐 TalkBack 翻页动作

- 日期：2026-12-24；基线 main `92218670190ad5b2ae592b4612891dd9629bfde9`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务 466 已让 TalkBack 读取正文，但 View 仍未向无障碍服务声明可滚动状态、页范围或标准滚动动作；读屏用户只能听当前页描述，无法通过 TalkBack 的标准“向前/向后滚动”手势翻页。
- 修复：Canvas View 的无障碍节点公开当前页范围（RangeInfo）、可滚动状态和仅在确实存在前/后内容时出现的标准 `ACTION_SCROLL_FORWARD/BACKWARD`。动作复用既有 `nextPage()/previousPage()`，因此普通分页和连续滚动均走原有翻页/滚动逻辑；连续滚动边界按实际 viewport 与总内容高度判断，不误报可滚动方向。
- 事件：当无障碍焦点位于阅读器且当前章节位置发生变化时发送 `TYPE_VIEW_SCROLLED`，让 TalkBack 重新读取更新后的章节/页码/可见正文；首次发布章节不发送伪滚动事件。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定标准节点动作、页范围、连续滚动边界判断和焦点滚动事件。
- 上游边界：固定上游 `PageView.kt` / `TextPage.kt` 仍提供阅读页与 measured page 语义；此处为 Android View/Accessibility host 补充，不修改上游分页或章节 UTF-16 坐标契约。
- 边界：这补齐阅读器级前后翻页的 TalkBack 标准动作，不代表链接、按钮、评论、图片的独立虚拟节点和焦点导航已完成；WebView fallback 保留，不删除旧 renderer。
- 状态：生产代码、源码契约、第二类索引、quick-start 和专属登记簿同步；静态调用链审查。未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 468。
