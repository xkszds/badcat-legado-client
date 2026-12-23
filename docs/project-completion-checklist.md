# 2026-12-23｜第二类原生阅读器回归补齐（专属编号 403）

- 专属编号 403：补齐双页 ReviewColumn 的拆分标题 `reviewTitleOffset=2` 覆盖；真实 `LegadoPageDoublePageComposer.compose()` 回归同时断言左右列 count/key/callback ID。测试源码已补，待本次验证；未改变生产代码。
- 第二类专属编号：已登记 1–403，下一条 404。未将源码添加视为验证通过。
# 2026-12-23｜第二类原生阅读器最新补齐（专属编号 402）

- 专属编号 402：修复 ReviewColumn 几何 count 查找遗漏章节动态 `reviewTitleOffset` 的缺口；单页/双页默认统一读取 style snapshot，新增 offset=0/2 的 count/key/callback 回归源码。源码与测试已同步，NOT RUN。
- 第二类专属编号：已登记 1–402，下一条 403。未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK、未修改 workflow、未访问服务器。

# 2026-12-23｜第二类原生阅读器最新补齐（专属编号 398）

- 专属编号 398：将 HTML wordSpacing 状态传递、测量/绘制一致性检查、HighlightSpacing metric-run、ReaderView Canvas、HighlightRenderer fill/decorations/explicit bounds 的平台门槛统一修正为 API 26+，与固定上游 TextLine 的 `atLeastApi26` 契约一致；修正396/397中错误的 API29 门槛，API28 现在进入真实捕获/恢复路径。新增/扩展 API26+ instrumentation 与 reader source-contract 回归源码。
- 第二类专属编号：已登记 1–398，下一条 399。

# 2026-12-23｜第二类原生阅读器最新补齐（专属编号 397）

- 专属编号 397：修复显式高亮 ink/fill 边界测量漏恢复 HTML wordSpacing 的缺口；API 26+ paint 重建恢复列捕获值，新增空格 HTML 文本 fill 边界 instrumentation 回归源码。
- 第二类专属编号：已登记 1–397，下一条 398。

# 2026-12-23｜第二类原生阅读器最新补齐（专属编号 396）

- 专属编号 396：补齐 HTML wordSpacing（API 26+）从 MetricAffectingSpan 测量到 HTML 列模型、HighlightSpacing metric-run、原生 Canvas 绘制及高亮 run 合并的完整状态传递；新增 capture、measure/draw fail-closed、高亮空格 advance/padding 和 ReaderView 源码契约回归。
- 第二类专属编号：已登记 1–396，下一条 397。

# 2026-12-23｜第二类原生阅读器最新补齐（专属编号 395）

- 专属编号 395：MetricAffecting 高亮 run 在合并前比较每列真实基础 shaping paint；HTML/CSS typeface、scale、skew、letterSpacing、font features/variation、locale、fake-bold 等状态不同时拆分 run，避免 HTML 字形按相邻普通文本字体错误测量；同 paint 的 HTML/普通文本仍可连续 shaping。新增混合 serif/HTML condensed 字体回归源码。
- 第二类专属编号：已登记 1–395，下一条 396。

# 2026-12-23｜第二类原生阅读器最新补齐（专属编号 394）

- 专属编号 394：HighlightSpacing 的 MetricAffecting 高亮按连续同样式、同 baseTextSize、UTF-16 连续 run 测量；应用一次完整 styled paint 后再按列切分 advance，避免 Android 15 letterSpacing 首尾补偿在人工列边界重复计算。新增拆列 serif/letter-spacing padding 回归源码。
- 第二类专属编号：已登记 1–394，下一条 395。

# 2026-12-23｜第二类原生阅读器最新补齐（专属编号 391–393）

- 专属编号 393：将 HighlightSpacing native advance 改为固定上游的完整段落字符串测量（含非文本列 U+FFFC 占位），再按 UTF-16 范围分配各列宽度；新增标题跨列及 API 35 letter-spacing 回归源码。
- 专属编号 392：标题高亮邻接间距改为逐 UTF-16 字符宽度累计，避免整串 `measureText` 的 kerning 差异。
- 专属编号 391：WebView fallback 的 PILL 自动视觉留白按上游胶囊半径投影，并用等量负 margin 保持 inline advance。
- 编号体系：第二类专属登记簿连续编号为 1–393，下一编号为 394；全局登记号不得替代类别编号。

# 2026-12-23｜第二类原生阅读器最新补齐

- 专属编号 388：修复第二类主登记簿停留在 383、与索引/快速启动 387 不一致的问题；同步 384–387 明细和当前编号状态。静态复核 ZhLayout/TextMeasure 与固定上游一致，并复核 PDF 本地资源链；未发现新的确定性生产缺陷。
- 专属编号 387：强化双页 ReviewColumn 的 UTF-16 完整覆盖回归；同一 ParagraphEdge 完整覆盖左行、仅部分重叠右行，防止 residual reviewGap 跨行泄漏。回归源码已补，NOT RUN。
- 专属编号 386：双页合成器应用 HighlightSpacing reviewGap 时，同时校验 paragraphNumber 与 UTF-16 段落范围。
- 专属编号 385：原生连续滚动书签保存/恢复精确正文 UTF-16 位置，旧书签保留页码回退。
- 专属编号 384：统一限制 Glide/provider/SVG/PDF 阅读器图片解码尺寸与 LRU 单图预算。
- 编号体系：第二类专属登记簿连续编号为 1–388，下一编号为 389；全局登记号不得替代类别编号。
- 验证边界：本次仅静态复查与文档同步；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN，未构建 APK、未访问服务器。WebView fallback 保留，未闭合能力不得宣称原生替代完成。

