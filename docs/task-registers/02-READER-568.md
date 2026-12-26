# 第二类专属编号 568｜禁用阅读宿主时阻止触摸与根节点翻页动作

- 日期：2026-12-26；基线 main：`bddb75ff967dfdb2c246d0f764d1cf720d7374bf`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 567。
- 根因：Task567 已封住虚拟子节点 ACTION_CLICK，但阅读 View 自定义 `onTouchEvent` 没有像 Android 默认 View 点击实现那样先检查 `isEnabled`，禁用宿主仍会进入手势状态机，可能翻页、滚动、切换书签或触发九宫格动作；根节点 `performAccessibilityAction` 也会继续接受标准前/后滚动动作，节点仍报告可滚动。
- 修复：禁用时触摸入口立即拒绝事件，并清理长按回调、书签拖拽、文字选择、翻页动画、滚动 pointer/velocity tracker；若 ACTION_DOWN 已暂停自动翻页，则恢复原自动翻页状态。根节点 disabled 时，AccessibilityEvent 与 AccessibilityNodeInfo 均不声明 scrollable/forward/backward action，执行入口再次拒绝两种翻页动作。重新 enabled 后原有触摸和翻页行为保持不变。
- 实际调用链：View.dispatchTouchEvent → 自定义 onTouchEvent(enabled guard) → 取消进行中的手势状态；AccessibilityNodeInfo(root) → enabled 状态控制 scroll actions → performAccessibilityAction 再校验 → 既有 performAccessibilityPageNavigation。
- 固定上游：pinned `ContentTextView` 的交互由 View 触摸入口与 `click(x, y)` 分派；Canvas 是 Badcat 自定义 View 覆盖 `onTouchEvent` 与 root accessibility actions 的宿主实现。本修复只补 Android enabled 状态门禁，不改变 Legado 九宫格/点击策略或翻页语义。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定 disabled touch early-return、手势清理与自动翻页恢复、根节点滚动动作隐藏及执行入口门禁。
- 边界：不改变 enabled 状态下的分页/连续滚动/手势，不修改正文或阅读状态格式，不删除旧阅读器主体/WebView fallback。
- 验证：完成生产触摸/无障碍调用链与固定上游源码静态审查；Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均未运行，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：569。
