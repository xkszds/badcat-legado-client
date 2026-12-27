# 第二类专属编号 717｜迁移横向翻页拖动中的反向切页手势

- 日期：2026-12-27；基线 main：20088984db989468111401c9b09b7429e3717a26；承接任务716；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 旧阅读器行为依据：固定上游 `ReadView.onTouchEvent()` 将横向拖动交给 `HorizontalPageDelegate.onTouch()`；其 `onScroll()` 在当前 NEXT 拖动越过起点反向移动时切换 PREV，在 PREV 越过起点时切换 NEXT，并重设触点起点。此行为允许用户拖动中途改变翻页方向。
- 缺口：Canvas `LegadoPageReaderView.onTouchEvent()` 仅在首次超过 slop 时设置 `pageTurnDirection/pageTurnTargetIndex`；拖动开始后始终沿初始方向钳制 `pageTurnOffsetPx`，手指反向越过起点不能改为相邻反方向页面。
- 修复：在进行中的 cover/slide/simulation 横向拖动中检测 dx 穿越当前拖动原点；仅当反方向相邻页存在时切换 direction/target，重置拖动原点和偏移，按新目标重新请求图片；simulation 模式同步重建对应翻页角与触点。无反向目标时保持原拖动状态，释放仍按原目标的实际偏移决定取消，不制造越界页。
- 真实调用链：触摸 ACTION_MOVE → Canvas ReaderView 当前 drag direction 与 dx → `switchPageDragDirection` 校验相邻页并替换 target → 新目标图片请求/翻页绘制 → ACTION_UP 既有 commit threshold → `finishPageTurn` → setPage → Activity onPageChanged → UTF-16 进度/持久化。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定 NEXT/PREV 反向检测、相邻页边界、拖动原点/offset 重置、新目标图片请求及 simulation 角点同步。未运行测试。
- 边界：只迁移旧横向翻页手势的中途反向能力；不改变连续滚动手势、tap zones、章节上一章/下一章动作、动画提交阈值、页面身份或进度回调。旧阅读器主体与按需 WebView fallback 保留。
- 状态：生产代码、JVM contract、第二类索引、quick-start 和完成清单代码进度摘要已同步；完成静态调用链复核。Gradle/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK 未运行；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。未写入验证结论。
- 下一条第二类专属编号：718。

---

