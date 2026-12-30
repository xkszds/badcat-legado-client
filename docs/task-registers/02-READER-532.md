# 第二类专属编号 532｜统一 HTML 图片 URL 预处理与 alt 原文保留

- 日期：2026-12-24；基线 main：`fbb378c69b3bf798e419cdf6713cf30afeea3826`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 Task531/530/529/528/515/418。
- 根因：Task531 为 HTML5 属性解码统一 ImageSpan source 后，仍沿用 Kotlin `trim()/isBlank()` 处理图片 URL 与 alt。Unicode trim 会把 NBSP 等 URL 数据误删；同时 alt 是描述文本，不应去掉用户写入的首尾空格。残留点分布在图片预取、alt occurrence key、ImageSpan 规范化、source-layout map、普通文本图片计划、HTML measured column 与 TalkBack 描述，可能导致图片尺寸 key/source-map/Canvas identity 分叉或 alt 被改写。
- 修复：在共享 HTML 属性 resolver 增加 URL 输入规范化，只剥除首尾 U+0000–U+0020，保留 NBSP；图片预取、alt source key、ImageSpan source 与 source-layout map 共用该规范值。普通文本中的 img 计划也从共享 HTML 属性解析器取首个 src 并应用同一 URL 规则。URL 有效性改用非空判断，不再把 NBSP-only 值当作空白。alt 完全保留已解码原文（包括空格）；仅真正空字符串/缺失 alt 使用“图片”回退，TalkBack inline/standalone 路径一致。
- 实际调用链：HTML attribute tokenizer/Jsoup attribute-context decode → `normalizeHtmlUrlAttribute` → `collectImageSources`/ImageProvider prefetch、`collectImageAltTexts` → TagSoup ImageSpan occurrence normalization/Drawable bounds → `createSourceLayoutMap` → `LegadoPageHtmlLayoutProducer`/Canvas ImageColumn → ReaderView/TalkBack labels。普通 TEXT img 的 planner 与预取/alt 也复用相同 src 语义。
- 回归源码：新增 Android parser instrumentation 覆盖首尾 TAB/CR/LF/SPACE 被剥除、NBSP 保留、ImageSpan source/Drawable 尺寸/source map 与 alt 空格一致；新增 HTML layout producer instrumentation 覆盖规范 src、NBSP key、尺寸与原始 alt 进入 Canvas；新增 accessibility JVM 回归覆盖带空格及纯空格 alt 不被裁剪/替换。ReaderView source contract 同步。
- 边界：只统一图片 URL 输入边界与 alt 原文保留；不代表完整 HTML tokenizer/DOM/CSS 等价，不改变 Legado 图片请求 owner/URL-option 语义，不删除 WebView fallback。
- 状态：生产调用链与回归源码已修改并静态审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。下一条第二类专属编号 533。
