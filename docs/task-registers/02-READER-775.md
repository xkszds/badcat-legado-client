# 第二类专属编号 775｜迁移 HTML/CSS 布局中性默认声明

- 日期：2026-12-28；基于 main 195468cca29e844b8bb2772c0077449c3ad57b5e；承接任务774；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。

## 生产调用链

- ReaderCssDocument native projection 与 parser 同步接受一组不会改变当前 Canvas 默认盒模型/可见性的声明：visibility:visible、opacity:1、overflow/overflow-x/overflow-y:visible、box-sizing:content-box、text-overflow:clip、border/各边/border-style:none、outline/outline-style:none。
- parser 将这些声明记录为带 CSS nesting depth 的 CssDefaultNoOpSpan；不创建绘制、度量、裁切或替换 span，因此文本、布局宽高、source/layout UTF-16 map 均不变化。
- 非默认值（hidden、opacity<1、hidden/auto/scroll overflow、border-box、ellipsis、实际 border/outline）继续 fail-closed，避免把需要裁切、透明度、边框或文本截断的 CSS 错误显示为普通文本。

## 回归源码

- JVM CSS projection 覆盖中性默认值接受及非默认值拒绝。
- Parser instrumentation 覆盖每个 no-op marker/property 与非默认值 fail-closed。
- Producer instrumentation 覆盖多个默认声明组合后真实 measured columns 仍完整进入 Canvas。

## 边界

- 仅迁移列明的布局中性默认值；其它 display/尺寸/边框/overflow/透明度行为仍需各自实现或 WebView fallback。未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；旧阅读器主体与 WebView fallback 保留。