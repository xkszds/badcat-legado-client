# 第二类专属编号 770｜为 Canvas 超宽预格式正文接入横向平移与交互坐标

- 日期：2026-12-28；基于 main `58bd70eab3c4ded012438a38f6277aef81f9492d`；承接任务769；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 生产调用链

- 新阅读器在提交测量章节时汇总所有 page/line/column 的最大 endPx，得到 chapter-wide horizontal overflow extent；按当前 viewport 宽度计算可平移范围。
- Canvas drawPage 对整页内容应用统一 horizontalScrollOffsetPx；覆盖普通/连续滚动/翻页动画/模拟翻页缓存，不改变章节 UTF-16 位置和垂直页高。
- 横向拖动只在真实存在水平溢出且手势以横向为主时接管；从左向右/从右向左均按边界 clamp。到达起始边缘可继续沿原翻页逻辑导航，已经接管的拖动不会误触发页面翻转。
- hitTest、图片/正文列命中、选区句柄、最近文本列、链接/图片无障碍 bounds 全部反向加回水平偏移；双页 left/right side 依据加回偏移后的内容坐标判断，确保横移后逻辑分栏与可见内容一致。
- AccessibilityEvent 提供 scrollX/maxScrollX；节点增加 ACTION_SCROLL_LEFT/RIGHT；横向移动触发同一用户导航回调以解除朗读跟随，并刷新虚拟节点 bounds。
- RTL 超宽 no-wrap 不使用扩大 line box 后错误右对齐；producer 在检测到 RTL paragraph direction 时明确保留 WebView fallback。LTR 纯 pre/nowrap block 由任务769扩大测量宽度、由本任务横向平移接管。

## 回归源码

- 新增 horizontal geometry JVM 回归：最大偏移、左右拖动边界、无溢出、无障碍按 viewport 比例滚动。
- 任务769 producer instrumentation 新增 RTL no-wrap overflow fallback 断言。
- 生产代码覆盖绘制、触摸、命中、选区、链接/图片无障碍与横向滚动动作；未执行验证。

## 边界

- 横向平移是章节级共享偏移，和 WebView document horizontal scroll 的整体移动一致；不保存独立横向阅读进度。
- 仅对任务769支持的纯 LTR no-wrap blocks 接管超宽显示；mixed normal/pre、RTL、leading margin、alignment/full-justify、ReplacementSpan（image/button/MathML）等仍走旧 WebView fallback。
- 未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧 renderer/WebView fallback 保留。
