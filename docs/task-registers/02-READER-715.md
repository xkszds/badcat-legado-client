# 第二类专属编号 715｜按上游字形簇边界生成 HTML Canvas 列

- 日期：2026-12-27；基线 main：c688eb2215658043b76cea64692936e4cc612840；承接任务714；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：HTML producer 逐 Unicode code point 创建 LegadoPageHtmlColumn，而固定上游 TextChapterLayout 在 Spanned → StaticLayout 后先用 TextPaint.getTextWidths 建立 UTF-16 单元 advance，再把后续零 advance 的组合字符并入基字符列；当前逐码点拆分会把组合音标/零宽 shaping mark 从基字符分离，Canvas 单列绘制与 StaticLayout 的原始字形簇不一致。
- 修复：producer 按上游规则计算每个 UTF-16 单元的 advance；初始步长仍按完整 Unicode code point 前进，后续零 advance 且非显式零宽控制字符、非换行、非 ReplacementSpan 的字符并入当前列。U+200B、U+200C、U+2060 保持独立列，ReplacementSpan 图片/按钮/水平线/MathML mspace marker 不跨越，原有 chapter UTF-16 range、StaticLayout 几何、样式/链接/源映射和 Canvas 消费模型保持不变。
- 回归源码：新增 Android producer instrumentation，以组合字符 e + U+0301 验证单一 measured Canvas column、完整 UTF-16 range 与 nextLayoutPosition；新增 JVM contract 锁定 advance grouping、显式零宽控制字符边界及 ReplacementSpan 隔离。
- 上游依据：固定 TextChapterLayout.kt 的 clusterWidths、TextPaint.getTextWidths 和零 advance 合并逻辑；本地使用 measuredSpanned/paint 对应路径，并保留本项目 U+200B/U+200C/U+2060 控制符独立列语义。
- 边界：仅修复 HTML measured-column shaping cluster 投影；不改变 StaticLayout 分行、文本内容、source UTF-16 映射或 CSS 支持范围。旧阅读器主体、必要兼容适配器和按需 WebView fallback 保留。
- 状态：生产代码、Android instrumentation、JVM contract、第二类索引和 quick-start 已同步；仅静态源码/上游差异审查，未运行 Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据、未改总完成清单验证结果。
- 下一条第二类专属编号：716。

---

