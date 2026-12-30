# 第二类专属编号 658｜按 CSS Color 4 修正 text-shadow currentColor 继承语义

- 日期：2026-12-26；基线 main：`8f48856f7fe858ce9b46e9e910c2b0d4ba5c6a53`；承接任务 657。
- 复核：任务657把继承的 text-shadow currentColor 固化为声明元素颜色，这是错误的。W3C CSS Color Module Level 4 规定 currentcolor 关键字本身计算值保持为关键字；在非 color 属性中，其 used value 取该元素自身 color，因此继承 text-shadow 的 currentColor 在子元素上应按子元素自己的 color 解析。参考：https://www.w3.org/TR/2026/CRD-css-color-4-20261020/
- 修复：撤销任务657对 producer 的颜色跨度预解析，恢复 measured column 只携带最近的 `CssTextShadowSpan.shadow`；Canvas 绘制阶段仍通过 `shadow.color ?: paint.color` 按每个文字 column 的最终颜色解析 currentColor。显式颜色不变，none 仍由最内层 marker 重置。
- 回归：将 layout producer 测试修正为父元素声明 currentColor 阴影、子元素只改 color 时继承阴影跟随子元素颜色；子元素自声明 currentColor 阴影时仍使用自身颜色。
- 结论：任务657的“按声明元素固化 currentColor”实现已被本任务撤销；任务656的逐列解析实现恢复，并由 CSS Color 4 规范和回归测试锁定。
- 验证：规范对照与源码静态审查；Gradle/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：659。
