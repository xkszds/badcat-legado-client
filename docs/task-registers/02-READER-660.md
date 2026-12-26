# 第二类专属编号 660｜将 em 单位的 text-decoration-thickness 接入原生测量

- 日期：2026-12-26；基线 main：`3d0d9d8c97202b53833f7bf8c7e94569d6ca022f`；承接任务 659。
- 缺口：native CSS gate 与 Spanned parser 已支持 text-decoration-thickness 的 px/pt/%/auto/0，但拒绝常用的 em；Canvas measured column 已有 `decorationThicknessFraction × metricPaint.textSize` 的相对尺寸路径，因此无需另造布局模型。
- 修复：native gate 与 parser 接受有界非负 em 值，并将 em 数值写入既有 fraction 字段；producer 按每个 column 的实际 textSize 解析为 px。保留 px/pt/%/auto/0 行为，负值、超范围、rem、calc、var 和 from-font 继续 fail-closed。
- 调用链：CSS profile / inline style → ReaderCssDocument native gate → parseCssSpanSpec → CssTextDecorationThicknessSpan → measured HTML column `decorationThicknessFraction` → `fraction × metricPaint.textSize` → Canvas decoration painter。
- 回归：ReaderCssDocumentTest 将 0.5em 纳入有效值并保留 rem 拒绝；Spanned parser test 检查 em fraction；layout producer test 检查 0.5em 在 20px 字体下解析为 10px，且源偏移不变。
- 文档：更新 reader-css-customization.md，列出原生支持单位和 WebView fallback 边界。
- 验证：仅源码静态核对；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：661。
