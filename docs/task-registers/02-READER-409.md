# 第二类专属编号 409｜显式高亮的纯文本剩余间距与 ReviewColumn 对齐

- 日期：2026-12-23；基于 main `98ed09a59ba37ce88e25c6db7330824580662d05`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `HighlightSpacing.resolve` 为显式 `reserveTextSpace` run 计算 first/last cell 的 before/after Insets，再由 `TextChapterLayout.applyHighlightSpacing` 移动边界列及后续列。Badcat 纯文本 `PaddingGlyphSpan` 已把用户请求的基础 padding 放进初始测量，但 `LegadoPageHighlightSpacing` 将显式 run 当作“全部已保留”而跳过剩余 inset；当 PILL/字体墨迹需要的 clearance 大于请求 padding 时，文字/相邻图片会缺少剩余间距。另一个偏差是显式 run 后面仍有正文时，错误地把 residual 作为段尾 ReviewColumn gap 再加一次。
- 修复：显式纯文本 run 按 `cellPadding` 的完整 ink/cap clearance 减去 `PaddingGlyphSpan` 已保留的 requested padding，只把 residual before/after 分别放到 run 首尾 cell；之后的列自然获得位移，图片宽度和 UTF-16 placeholder 不变。HTML Spanned run 继续使用已有的第二次 HTML layout，把完整 Insets 写入 ReplacementSpan 并从列边界扣除，避免重复应用。显式 run 后仍有文本时不产生额外段尾 ReviewColumn gap；run 到达段尾时，纯文本只补 residual，HTML 则使用完整 gap。非显式 overlay/PILL 的图片避让和 residual gap 路径保持不变。
- 回归：新增 Android instrumentation 覆盖显式纯文本对相邻图片只补 residual、图片宽度不变；覆盖显式 run 后有正文时不重复加 ReviewColumn gap，以及 run 位于段尾时保留 residual gap。
- 上游差异闭环：按 pinned `HighlightSpacing.resolve` 的 before/after Insets 与 `TextChapterLayout.applyHighlightSpacing` 语义，将“已由 Spanned/ReplacementSpan 预留的部分”和“后置 spacing resolver 需要补齐的部分”区分开；HTML 与 plain-text 两条测量管线分别处理，不混用 padding 语义。
- 边界：只修复显式高亮间距在原生纯文本布局中的剩余间距/ReviewColumn 位置，不代表所有 HighlightStyle、CSS、分页绘制或旧阅读器功能已经等价；旧 WebView 仍保留。
- 验证状态：生产算法与 Android instrumentation 回归源码已更新；本轮未运行 Gradle/JUnit/Android instrumentation/API28/35/第一层 CI，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；第二层八大类验收未启动。
