# 第二类专属编号 657｜按声明元素解析继承 text-shadow 的 currentColor

- 日期：2026-12-26；基线 main：`d2b7af9c800ddebae727f072588878e08df84d1c`；承接任务 656。
- 发现：任务656将 `currentColor` 延迟到每个 Canvas column 的最终文字颜色解析。CSS `text-shadow` 是继承属性，currentColor 应按声明元素的 computed color 计算；若父元素声明红色阴影、子元素只覆盖文字颜色为蓝色，不能让继承的阴影随子元素变蓝。
- 修复：measured column 选择最内层 `CssTextShadowSpan`；当 shadow color 为 currentColor 时，沿该 shadow span 的完整范围寻找最近且覆盖整个声明范围的 `ForegroundColorSpan`，优先同元素/最近祖先的 computed color；排除只覆盖子元素的局部颜色 span；无显式颜色时回退阅读器基础文字色。显式颜色保持原值，`none` 仍重置。
- 调用链：Spanned span ranges → measured producer 的 shadow-span/covering-color resolution → immutable `LegadoPageCssTextShadow` → Canvas TextPaint；不改 sourceLayoutMap、章节偏移或命中范围。
- 回归源码：增加父元素 currentColor 阴影继承到子元素时仍保留父色、子元素自行声明 currentColor 阴影时使用子色的 layout producer 测试。
- 验证：仅源码静态核对；Gradle/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：658。
