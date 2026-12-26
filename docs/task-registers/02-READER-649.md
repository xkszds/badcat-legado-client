# 第二类专属编号 649｜校准 CSS text-decoration overline 与 double/wavy 的历史边界

- 日期：2026-12-26；基线 main：8638463229e00ba5d28e359d52890f707fc8e28c；承接任务 648；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 审查范围：任务535/578/581/636/637/638 的 CSS text-decoration longhand、style 与 shorthand；交叉核对当前第二类索引、项目完成清单和 quick-start。
- 发现：历史任务535仍写 overline 未实现，任务578/636仍写 double/wavy fail-closed；但任务581已迁移 overline，任务637已迁移 double/wavy，并且任务638已将这些 token 接入组合 shorthand。旧边界会误导后续重复开发或错误拒绝 native CSS。
- 修订：将历史状态明确标注为任务完成当时的边界，并追加后续任务581/637闭环；当前仍拒绝的仅为未知/非法 token、重复/冲突组件、无 decoration owner 的独立 style 等明确 fail-closed 范围。
- 生产调用链复核：ReaderCssDocument native CSS projection → HTML declaration cascade/Spanned parser → CssTextDecorationStyleSpan/line markers → LegadoPageHtmlLayoutProducer measured columns → LegadoPageReaderView Canvas painter；任务638 shorthand 与后续 parser gate 已对齐。
- 修改范围：仅第二类索引、项目完成清单和 quick-start；不改 CSS parser/Canvas 生产代码、原始 APK/数据、CI workflow 或 WebView fallback。
- 验证：完成 GitHub 当前源码与任务记录静态交叉核对；未运行 Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类或 APK 构建。提交使用 [skip ci]。
- 下一条第二类专属编号：650。