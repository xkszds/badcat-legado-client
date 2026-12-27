# 第二类专属编号 709｜MathML mspace 垂直尺寸接入原生行度量

- 日期：2026-12-27；基线 main：0ec9b375755ae7fcb2bedf86ab4e4773d3dea300；承接任务708；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游契约：固定上游 HTML 正文由 AndroidX Html/TagHandler 形成 Spanned，经 StaticLayout 测量后由 HTML 列 Canvas 绘制；上游没有独立 MathML 布局器。本地扩展继续遵循 ReplacementSpan → StaticLayout → measured line/column → Canvas。
- 缺口：任务707/708只接入 mspace width；合法 height/depth 被拒绝，带垂直留白的公式仍整体回退 WebView。
- 实现：将 mspace 有序 side-channel 扩展为 width/height/depth metrics；仅接受缺省或非负、0..16em 的 em/mu 尺寸，保留命名水平间距。MathMlSpaceSpan 按 textSize 计算水平 advance，并在 height/depth 非零时写入 baseline-relative ascent/descent；StaticLayout 测量真实行高，producer 沿既有 measured line geometry 进入 Canvas。自闭合 opening callback、source UTF-16 映射和 operand 分隔符顺序不变。
- 安全边界：px/pt/%/负值/超16em、非法空白值、未知属性、非空 mspace 内容继续 fail-closed；不扩大二维 MathML 支持，不修改旧阅读器/兼容 fallback。
- 回归源码：parser instrumentation 覆盖 width+height+depth FontMetrics、单独 height、source anchor 与非法尺寸；producer instrumentation 对照普通公式行高和垂直 mspace 的 measured line height；JVM contract 锁定 metrics side-channel、ReplacementSpan 和 producer allowlist。
- 验证：Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 旧阅读器主体与按需 WebView fallback 保留。下一条第二类专属编号：710。
