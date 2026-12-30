# 第二类专属编号 727｜统一连续滚动新手势的 Scroller 中止入口

- 日期：2026-12-28；起始 main HEAD：`aab58ff1d730a6703f1f03d114fb2cc407cc3340`；承接任务726；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：任务726在 ACTION_DOWN 新增的 `scrollScroller.forceFinished(true)` 与 `scrollDragging = false` 并非缺失能力；既有 `cancelPageTurn()` 已统一执行 Scroller 中止（运行中时）、dragging/pointer 清理、VelocityTracker 回收和页面拖动状态清理。ACTION_DOWN 本身在任务726之前就先调用该方法。
- 修正：移除 ACTION_DOWN 重复的连续滚动状态重置，保留 `cancelPageTurn()` 作为统一手势取消入口。新手势仍在共享取消完成后初始化新的 pointer、offset baseline 与 VelocityTracker；不改变屏幕位置。
- 回归源码：将任务726的直接代码位置断言改为真实调用链 contract：ACTION_DOWN 先调用共享取消入口；共享入口负责 forceFinished 与 dragging reset；新 VelocityTracker 在取消入口之后创建；ACTION_DOWN 不再重复实现。
- 上游对照：固定 `ScrollPageDelegate.onTouch(ACTION_DOWN)` 调用 `abortAnim()`；Canvas 对应的共享取消入口承担该生命周期清理，避免两个位置分别维护同一状态。
- 边界：纯粹合并重复状态所有权，不改变 fling、MOVE 采样、pointer handoff、slop、UP/CANCEL、滚动 offset、阅读进度或横向翻页；旧阅读器主体与 WebView fallback 保留。
- 验收状态：生产源码、回归源码与项目记录已同步；未运行 Gradle/JUnit/Instrumentation/API28/35/CI/构建/APK。未访问服务器，未修改 workflow、原始 APK 或原始数据。
- 下一条第二类专属编号：728。
