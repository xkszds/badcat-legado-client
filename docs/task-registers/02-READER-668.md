# 第二类专属编号 668｜按目标斜角补齐 @font-face oblique 最近字体面的残余倾斜

- 日期：2026-12-27；基线 main：`aff5fcc1be0030935f979251ff56c0f0e48aa13c`；承接任务667；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：任务667已按 oblique 角度最近匹配 @font-face，但当请求角度与选中 face descriptor 不同（例如请求20deg、只有10deg face）时，旧逻辑把 synthetic skew 直接清零，最终只显示10deg face，未达到 CSS 请求角度。仅在角度完全相同时清零才正确。
- 修复：ResolvedTypeface 增加 residual skew；按目标角度与所选 face descriptor 的 shear 系数之差计算剩余 TextPaint.textSkewX。完全匹配时残余为0；最近 face 角度不同时只叠加差值；无 oblique face 时仍走完整 synthetic skew。normal/italic 及字体面选择、下载限制和缓存行为不变。
- 实际调用链：CSS @font-face descriptor → face key/nearest-angle matcher → resolveTypefaceMatch → CssTypefaceSpan.updateMeasureState/updateDrawState → TextPaint.textSkewX → StaticLayout measured columns → ReaderView Canvas。JVM 回归覆盖 exact/positive/negative residual；Android instrumentation 通过内嵌 stylesheet、实际 Spanned spans 与 TextPaint 检查 exact-angle 与 nearest-angle 两条路径。
- 上游边界：固定 Legado 正文布局仍使用 Android Spanned/TextPaint/StaticLayout 契约；本修复只调整 Badcat CSS 字体面与 TextPaint 之间的斜切增量，不改 Book/Chapter/TextChapterLayout 模型。
- 验证：仅静态源码/调用链审查；未运行 Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；旧阅读器主体和 WebView fallback 保留。
- 下一条第二类专属编号：669。

---

