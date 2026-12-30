# 第二类专属编号 528｜统一原生 HTML 图片资源与 alt 提取的活动文档边界

- 日期：2026-12-24；基线 main `c8460acbd0a86571d658bf66346e7caee2af07b0`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：`AGENTS.md` 第二类旧阅读器迁移顺序与 WebView fallback 退役门槛、五大类边界、第二类索引、quick-start、Task527/526/521/418；固定上游 `WebViewPool.kt` JavaScript-enabled HTML 配置与章节图片显示契约。
- 根因：原生 HTML 图片尺寸预取 `collectImageSources()` 与图片 alt occurrence 收集 `collectImageAltTexts()` 各自使用简化标签扫描，仅跳过注释和 script/style。template、JavaScript-enabled noscript、SVG/MathML foreign content 中的伪 img 会被当作活动正文图片；尤其同 src 的伪 img 会插入 alt occurrence 队列，导致后续真实图片错配无障碍描述。
- 修复：将 stylesheet resolver 已有的有界 HTML tokenizer 暴露为同包共享扫描入口，并将活动 HTML img 纳入其资源记录；图片源预取和 alt occurrence 收集统一消费同一批活动 img。注释、script/style/其它 raw-text、noscript、template、SVG/MathML 外来内容及 plaintext 之后的伪图片均不会进入图片请求/alt 队列。
- 实际调用链：章节 HTML → `collectImageSources` → `LegadoPageLayoutInputResolver.resolve` → `ImageProvider.getImageSize`；同一 HTML → `collectImageAltTexts` → HTML Spanned parser → measured ImageColumn.altText → Canvas/TalkBack。重复 src 的真实图片仍按活动文档出现顺序保留独立 alt 槽位。
- 回归源码：Android parser instrumentation 新增混合注释/script/style/template/noscript/SVG/MathML 与重复 src fixture，断言只有活动 HTML img 触发预取且 alt occurrence 顺序不被惰性/外来节点污染。NOT RUN。
- 上游/迁移边界：固定上游 WebViewPool 的 JavaScript-enabled HTML 上下文确认 noscript 应按 raw-text 处理；此修复复用本地 CSS 资源 scanner 的同一 HTML tokenizer，不改变 Legado ImageProvider 请求/缓存 owner、尺寸测量、HTML parser 输出或 WebView fallback。
- 状态：生产调用链与 instrumentation 回归源码静态复核；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。使用 `[skip ci]`；不修改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 529。
