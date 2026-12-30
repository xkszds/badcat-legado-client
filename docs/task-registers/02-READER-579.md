# 第二类专属编号 579｜修复 CSS text-decoration shorthand 对 Canvas 装饰长属性的重置顺序

- 日期：2026-12-26；基线 main：`6aa99d9297b22deaba73d9e872013eeeb4f9a216`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 578。
- 根因：HTML CSS parser 按声明顺序处理同一元素的 `text-decoration`、`text-decoration-style` 与 `text-decoration-color`，但遇到 shorthand `text-decoration` 时只更新线型标记，没有按 CSS shorthand 语义将先前 longhand 设置的 style/color 重置为初始值。于是 `style:dotted; color:red; text-decoration:underline` 会错误保留 dotted/red。
- 修复：解析 `text-decoration` shorthand 时先清除本元素此前解析的 decoration style/color 指定状态与值；之后出现的 `text-decoration-style` / `text-decoration-color` longhand 仍按原顺序生效。缺省样式回到 Canvas solid/currentColor 默认行为。未改变父级 marker 的跨度、TagSoup 语义线型、正文测量或 source map。
- 真实调用链：stylesheet/inline CSS declaration cascade → `parseCssSpanSpec` 顺序处理 → shorthand reset → 后续 longhand marker（若存在）→ `applyCssSpanSpec` → `LegadoPageHtmlLayoutProducer` 最内层装饰 marker → `LegadoPageHtmlColumn` → `LegadoPageReaderView` Canvas Paint。
- 回归源码：新增 Android parser 回归覆盖 longhand 在 shorthand 前被重置、`text-decoration:none` 同样重置、longhand 在 shorthand 后覆盖重置，以及 source UTF-16 长度保持不变。
- 上游/契约边界：固定 Legado `TextChapterLayout.kt@330e606c` 仍将 HTML 转为 Spanned 后交给 StaticLayout；本修复只校正 Badcat CSS parser 对 CSS shorthand/longhand 声明顺序的处理，不改变 pinned 正文分页和测量契约。多重祖先装饰线仍按现有受限 marker 策略处理，不宣称完整 CSS decoration propagation。
- 状态：生产代码、回归源码、第二类索引和快速状态已准备；仅静态源码复核，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：580。
