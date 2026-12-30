# 第二类专属编号 794｜合并 inline SVG 的 title 与 desc 无障碍描述

- 日期：2026-12-28；基线 main：`722aacf73f81582df01c7d907e973e66ef241c3a`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务793。
- 旧阅读器能力：SVG 的 `title` 提供可访问名称，`desc` 提供更完整的描述；旧浏览器 SVG accessibility tree 可同时暴露两者。任务694已把安全 inline SVG 作为 Canvas 图片列呈现，但预处理只取第一个 `title, desc`，有 title 时会丢弃 desc，导致 TalkBack 图片节点信息不完整。
- 生产修复：inline SVG 预处理分别读取根 SVG 的首个直接 `title` 与 `desc`，按名称优先、描述随后合并为图片 alt；仅非空文本参与，重复文本去重。现有 HTML attribute escaping、ImageColumn.altText、ReaderView 虚拟无障碍节点保持原链路，不改变 SVG raster、图片点击、source UTF-16 映射或布局。
- 回归源码：Android parser instrumentation 覆盖 title+desc 合并顺序及仅 desc 时的描述保留。
- 边界：不把 SVG 文本绘制引入 Canvas；不扩展 SVG 元素/属性白名单；不改变 WebView fallback。旧阅读器主体与 fallback 保留。
- 验证：Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/CI/APK NOT RUN；未访问服务器、未修改 workflow、未触碰原始 APK/数据。
- 下一条第二类专属编号：795。
