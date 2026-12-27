# 第二类专属编号 697｜安全 MathML 分数与根式接入 Canvas 线性排版

- 日期：2026-12-27；基线 main：`6a1718bee2781f06fb254a14bc70e2dbd70b36dc`；承接任务696；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游核对：固定上游 `TextChapterLayout` 通过 Android Spanned/StaticLayout 测量 HTML 文本列，`TextHtmlColumn` 负责列绘制；没有独立 MathML 二维排版器。Badcat 本地同样以 Spanned→StaticLayout→测量列→Canvas 为正文 HTML 主链，本任务扩展其受限 presentation subset，不改变 Legado 正文数据契约。
- 实现：活动 MathML allowlist 增加 `mfrac/msqrt`。`mfrac` 仅接受两个直接 token 或单层 mrow 子元素（`mi/mn/mo/mtext/ms`），在第一项后生成 Unicode fraction slash `⁄`，显示为 `numerator⁄denominator`；`msqrt` 仅接受直接 token 或单层 mrow 子元素，在内容前生成 `√`，显示为 `√content`。生成字符使用专用 `MathMlGeneratedSpan` 标记，并在 source-map 构建时按相邻原始 tag boundary 追加 synthetic mapping，不伪造原始源字符；原有 token 的 source→layout UTF-16 映射保持精确。
- 生产调用链：HTML5 tracked MathML tree/结构 allowlist → 等长 tag normalization → Android TagSoup TagHandler 生成 slash/radical glyph → Spanned/StaticLayout → HTML producer measured columns → ReaderView Canvas；生成符号成为正常 HTML text column，参与测量、换行和分页。
- 明确呈现边界：本任务实现安全的线性分数与根式符号表示（fraction slash / radical prefix），不是二维堆叠分数线或根号上横线；需要二维堆叠的排版、mroot 指数、多层嵌套分数/根式、munder/mover、矩阵/表格、CSS cascade、未知属性/节点仍 fail-closed 到按需 WebView。该范围避免把不完整的二维表达式误报为完整 MathML。
- 安全/数据：继续执行 root 数量、元素数、深度、公式长度、精确源 range、属性和交互祖先限制；不改原始 HTML/source UTF-16 长度，不改章节锚点。生成 glyph 是唯一新增的 synthetic layout unit，按 tag boundary anchor 回原始 source map。
- 回归源码：Android parser instrumentation 覆盖 a⁄b/√x2 与原始 token 坐标；HTML producer instrumentation 覆盖生成符号进入 measured columns；JVM contract 锁定 allowlist 与 synthetic source mapping 生产接线。未执行测试。
- 验证边界：静态源码/diff/调用链审查；Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。没有修改 workflow、启动/取消 CI、访问服务器或操作原始 APK/数据。旧阅读器主体和 WebView fallback 保留。下一条第二类专属编号 698。

---

