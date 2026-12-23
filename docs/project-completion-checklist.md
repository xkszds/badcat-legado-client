# 2026-12-23｜第二类原生阅读器最新补齐

- 专属编号 388：修复第二类主登记簿停留在 383、与索引/快速启动 387 不一致的问题；同步 384–387 明细和当前编号状态。静态复核 ZhLayout/TextMeasure 与固定上游一致，并复核 PDF 本地资源链；未发现新的确定性生产缺陷。
- 专属编号 387：强化双页 ReviewColumn 的 UTF-16 完整覆盖回归；同一 ParagraphEdge 完整覆盖左行、仅部分重叠右行，防止 residual reviewGap 跨行泄漏。回归源码已补，NOT RUN。
- 专属编号 386：双页合成器应用 HighlightSpacing reviewGap 时，同时校验 paragraphNumber 与 UTF-16 段落范围。
- 专属编号 385：原生连续滚动书签保存/恢复精确正文 UTF-16 位置，旧书签保留页码回退。
- 专属编号 384：统一限制 Glide/provider/SVG/PDF 阅读器图片解码尺寸与 LRU 单图预算。
- 编号体系：第二类专属登记簿连续编号为 1–388，下一编号为 389；全局登记号不得替代类别编号。
- 验证边界：本次仅静态复查与文档同步；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN，未构建 APK、未访问服务器。WebView fallback 保留，未闭合能力不得宣称原生替代完成。

