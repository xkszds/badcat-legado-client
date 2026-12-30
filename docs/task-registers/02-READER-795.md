# 第二类专属编号 795｜保留显式空 alt 图片的装饰性无障碍语义

- 日期：2026-12-28；基线 main：`ee3ada5d117936a3e9350174fad882b106dd28b1`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务794。
- 缺口：HTML 图片 alt 元数据已沿 HTML5 tokenizer → ImageColumn → Canvas/TalkBack 传播，但采集时把 `alt=""` 与缺失 alt 都折叠为 null。阅读器随后统一回退成“图片”，使作者明确标记为装饰性、无需朗读的图片仍进入 TalkBack 子节点和宿主朗读描述。
- 生产修复：
  - `collectImageAltTexts` 保留每个同 src occurrence 的三态值：缺失为 null、显式空字符串为装饰性、非空字符串为作者描述；不改变 tokenizer 的活动节点过滤、实体解码或 occurrence 顺序。
  - `LegadoPageReaderView.accessibilityTargets` 仅在显式空 alt 且没有可用 accessibility action 时省略图片虚拟节点；若图片可由 TalkBack 触发预览或书源点击，则保留节点并用“图片”作为动作名称。
  - `LegadoPageAccessibilityLineText` 的宿主页面描述不朗读显式空 alt 图片；缺失 alt 仍以“图片”兜底，非空 alt 原样保留。
- 实际调用链：活动 HTML img → shared HTML resource tokenizer → `collectImageAltTexts` → `Parsed.imageAltTexts` → HTML measured producer / 普通正文 ImageReference → `LegadoPageImageColumn.altText` → `LegadoPageReaderView.accessibilityTargets` 与 `LegadoPageAccessibilityLineText`。不改变图片下载、布局、点击策略、source UTF-16 map 或视觉呈现。
- 回归源码：Android parser instrumentation 扩展重复 src occurrence，区分非空、`alt=""` 与缺失 alt；ReaderView contract 锁定显式空 alt 的非交互节点省略、可操作图片仍可发现，以及宿主描述过滤装饰性图片。
- 边界：仅处理 HTML 标准的显式空 alt 语义；不改变普通缺失 alt 的通用名称，不改变可访问图片动作，也不扩大 SVG/HTML 解析白名单。旧阅读器主体与 WebView fallback 保留。
- 验证：静态源码/调用链审查；Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/CI/APK NOT RUN。未访问服务器、未修改 workflow、未操作原始 APK/原始数据。
- 下一条第二类专属编号：796。
