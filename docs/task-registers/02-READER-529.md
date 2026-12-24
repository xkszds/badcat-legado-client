# 第二类专属编号 529｜图片资源与 alt 复用同一份 HTML 属性解码结果

- 日期：2026-12-24；基线 main `7b2426380603ab36866e50749e096f62bd9ea432`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：第二类旧阅读器迁移顺序与 WebView fallback 退役门槛、Task528/525/524/515/418；原生图片尺寸预取、ImageGetter 与 ImageColumn/TalkBack 的生产调用链。
- 根因：Task528 已让图片扫描复用活动文档 tokenizer，但提取 src/alt 时又对 openingTag 使用另一套正则属性读取和 Android 局部实体 decoder。该路径与共享 HTML tokenizer 的完整 attribute-context 字符引用解码、首个重复属性语义不一致；例如 `&sol;` 等完整命名引用可能令预取 key、alt side-channel key 与实际 HTML 属性值发生偏差。
- 修复：`HtmlResourceTag` 现在同时携带 tokenizer 已解析的属性 Map；图片尺寸预取和 alt occurrence 收集直接消费这份首个重复属性优先、Jsoup attribute-context 完整解码的结果，不再二次正则读取/局部解码。CSS/base/link 原有消费者不变。
- 实际调用链：活动 HTML img → 共享 tokenizer + parseAttributes → decoded src → `collectImageSources` → `LegadoPageLayoutInputResolver.resolve` → `ImageProvider.getImageSize`；同一 attributes Map 的 decoded src/alt → `collectImageAltTexts` → HTML Spanned parser → ImageColumn.altText → Canvas/TalkBack。重复 src 仍按文档出现顺序保留 occurrence。
- 回归源码：Android parser instrumentation 覆盖 `&sol;`、数字实体、`&amp;`、相同解码 src 的 occurrence 合并及重复 src 属性 first-wins；原 Task528 活动文档边界 fixture 保留。
- 迁移边界：只统一图片属性解码/重复属性语义；不代表 SVG/字体/特殊资源、DOM injection/AdMark 或完整 CSS/HTML 等价。WebView fallback 保留。
- 状态：生产调用链与回归源码静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。使用 `[skip ci]`；不修改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 530。

