# 第二类专属编号 492｜无效朗读坐标清除旧段落高亮与待恢复目标

- 日期：2026-12-24；基线 main `998b36028f90645374314827204bf675607fba1d`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：先完成旧 Badcat 阅读器功能迁移，再建设多阅读器平台，最后开发各模块 UI。本任务继续迁移朗读位置/高亮的真实语义，不提前建设平台，不删除 WebView fallback。
- 根因：Task491 已让新 TTS 坐标先取消 pending restore，但 `sourceLayoutMap.sourceToLayout()` 返回 null 时仍直接提前返回，保留上一次 `activeLayoutPosition` / `activeReadAloudParagraphNumber`。朗读坐标进入不可映射区间时，Canvas 会继续绘制旧段落的暖黄色高亮，表现为朗读位置已经变化但旧段落仍被标记。另一个生命周期缺口是 `clearReadAloudPosition()` 仅在 activeLayoutPosition 非空时清理；它不会在没有活动高亮时取消尚未消费的 pending restore。
- 上游对照：固定上游 `TextPage.upPageAloudSpan()` 每次更新朗读位置都会先将 `hasReadAloudSpan` 清零，再按新坐标重新标记段落；新坐标没有命中段落时不会保留上一轮的标记。该函数按页内行位置和段落结束标记更新整段状态，说明无效/未命中坐标不能沿用旧高亮。
- 修复一：`setReadAloudPosition()` 的 source→layout 映射失败时调用统一 `clearReadAloudPosition()` 后返回，清除旧段落身份和绘制状态；新回调不会留下过期朗读高亮。
- 修复二：`clearReadAloudPosition()` 不再以 `activeLayoutPosition == null` 提前返回；无条件清除 pending scroll target、活动 UTF-16 位置和段落号，仅在确有状态变化时 invalidate。这样 TTS 停止/解绑等清理调用也能取消尚未应用的旧恢复目标，且不制造多余重绘。
- 调用链：TTS 位置回调 → Task491 latest-wins 取消 pending → sourceLayoutMap 映射；映射成功则按新位置更新段落/滚动，高亮；映射失败则统一清理旧位置/段落/待恢复目标并返回。TTS 清理事件 → clearReadAloudPosition → 清除全部朗读与 pending 状态。
- 回归源码：新增 reader contract 覆盖 source-map miss 调用统一清理，以及 clear 方法在无 active position 时仍取消 pending、重置段落身份；未运行测试。
- 状态：生产代码、reader contract、第二类索引、quick-start 与本任务登记同步；静态源码审查并对照固定上游 `TextPage.upPageAloudSpan()`。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；提交使用 `[skip ci]`，未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 493。
