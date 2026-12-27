# 第二类专属编号 704｜默认 mfenced 多操作数分隔接入 Canvas

- 日期：2026-12-27；基线 main：205f8d56c2616f94fcd6aeda41b35d7dfe7d7c49；承接任务703；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游边界：固定上游 TextChapterLayout/HTML Spanned 测量与 TextHtmlColumn 绘制链没有独立 MathML mfenced 二维布局器；本地继续复用 TagHandler 生成字符、source-map synthetic anchors 与 Canvas measured columns。
- 缺口：任务702仅允许恰好两个 mfenced token；合法默认 fence 的单项和三项以上表达式仍整块回退 WebView，虽然其默认括号与逗号分隔可无损映射到现有线性文本链。
- 修复：无属性 mfenced 现在接受1至32个非空直接 token；TagHandler 在下一子项开始时将逗号插入前一 token 的结束边界，确保标签间格式空白保留在逗号之后，并保留默认左右括号。空列表、超过32项、mrow/结构化子项、自定义 delimiters/separators 与其他属性仍 fail-closed。
- 生产调用链：tracked MathML tree → mfenced child-count/token allowlist → TagHandler direct-child counter → generated separators/fences → synthetic source-map boundaries → Spanned/StaticLayout → measured columns → ReaderView Canvas。
- 回归源码：parser instrumentation 覆盖1/2/3项输出、带空白分隔的输出顺序、每个逗号的 UTF-16 anchor、空列表与33项上限；producer instrumentation 覆盖三项 fence 的 measured columns；JVM contract 锁定前一 token 结束边界插入、source anchor 与1..32上限。
- 验证：仅静态源码/调用链/回归源码审查；Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未触发/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 旧阅读器主体和按需 WebView fallback 保留。下一条第二类专属编号：705。
