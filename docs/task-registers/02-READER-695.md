# 第二类专属编号 695｜将安全 MathML token/row 子集接入 Canvas HTML 正文链

- 日期：2026-12-27；基线 main：`d1d52b60049095444533dcb63e4b7233704b57fa`；承接任务694；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游对照：固定上游正文 HTML 仍由 Android Spanned/HTML 列布局承接；未发现 MathML 专用原生布局调用链。本任务在 Badcat HTML→Spanned→Canvas 生产管线增加安全线性子集，不声称上游 MathML 等价。
- 根因：任务692为了避免 TagSoup 把 MathML foreign-content 静默压扁后发布不完整章节，统一将活动 MathML 标为 unsupported。任务694已将安全 inline SVG 接入原生图片链，但 MathML 仍全部回退，连简单的变量/数字/运算符线性表达式也无法进入 Canvas。
- 修复：新增 tracked HTML5 MathML preparation。只允许活动 root 下的 `math/mrow/mi/mn/mo/mtext/ms`；math/mrow 改为中性 span，mi 改为 italic。改写的 tag name 以空格补齐原名长度，所有 start/end tag UTF-16 offset 不变；其余 token 标签保留原位，Android Html 将其作为文本容器处理。root 只接受精确 MathML xmlns 与 display=inline；token 节点不得有子元素，所有非 token 节点只接受 allowlist 子节点与文本/注释。
- 调用链：原始 HTML → HTML5 active MathML roots + template/noscript 生命周期识别 → 节点/属性/祖先/尺寸/depth/source-range allowlist → 等长 tag normalization → 既有 Android Html.fromHtml/Spanned（mi italic）→ createSourceLayoutMap(original HTML) → LegadoPageHtmlLayoutProducer measured columns → Canvas。Parsed.unsupportedReason 仍沿既有 coordinator 阻止不完整 native layout 发布。
- 安全/兼容：限制 32 个 root、2048 个节点、32 层深度、单公式 512 KiB、累计文本 256 KiB；拒绝交互祖先、未知元素/属性、子节点属性、token 内嵌元素、无效/隐式源范围、block display、非预期节点。分数、根式、上下标、表格/矩阵、semantics/annotation 与其它二维布局继续 WebView fallback。MathML 有任何 stylesheet/additional CSS 或活动 inline style 时 fail-closed，避免 CSS selector/cascade 因 tag normalization 改变语义。惰性 template/noscript 内容不触发。
- 回归：Android instrumentation 覆盖简单 MathML token/row、mi italic、源坐标映射、template inert、mfrac/事件属性/stylesheet fallback；JVM contract 锁定生产 parser helper、allowlist、source map 与 CSS fallback。测试源码已补，未执行。
- 状态：仅静态源码、调用链及固定上游对照；Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未改 workflow、未访问服务器、未触碰原始 APK/数据；WebView fallback 保留。

