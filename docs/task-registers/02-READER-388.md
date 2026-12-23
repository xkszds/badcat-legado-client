# 第二类专属编号 388｜校准第二类专属登记簿并复核 ZhLayout/PDF 资源链

- 日期：2026-12-23；基线 main：`f6b5b0f190cad1901340e657803bffe7e35834a8`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 清单缺口：快速启动清单与 `02-READER-INDEX.md` 已到 387，但 `docs/task-registers/02-READER.md` 的登记说明和记录内容停在 383/下一条 384。该冲突会导致第二类专属编号重复或错类。
- 修复：将专属登记簿编号状态校准为 1–388、下一条 389；把当前索引已登记的 384–387 详细记录补入主登记簿，并同步快速启动、第二类索引和项目完成清单的当前状态。历史全局编号不替代第二类专属编号。
- 技术复查：固定上游 `ZhLayout.kt` 与 `TextMeasure.kt` 在当前 main 中逐字一致；复核 `ParagraphTextMetrics` 的 UTF-16 行边界/标点压缩适配、ZhLayout producer 的行高/字体指标和列绘制偏移；复核 `SourceBookActivity → LegadoPageReaderView.requestImage → PdfFile.renderPageBitmap/renderRegion` 的 PDF 本地资源链及 request generation、Bitmap 所有权交接、PdfRenderer 同步锁。未确认新的可复现生产缺陷，因此不做无依据的生产代码改动。
- 验证：本轮仅静态源码与固定上游对照；Gradle/JUnit/Android instrumentation/API 28/35/CI NOT RUN，未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
