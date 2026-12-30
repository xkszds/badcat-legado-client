# 第二类专属编号 510｜普通正文图片 alt 文本贯通 Canvas 与 TalkBack

- 日期：2026-12-24；基线 main `a62a8ba94ba467dbfac8fd5ae20115de2cd64ea5`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：HTML `usehtml` 图片已通过 Spanned parser 将 alt 保存到 ImageColumn，TalkBack 节点也会读取 `column.altText`；但普通 TEXT 正文图片由 `LegadoPageChapterContentPlan.ImageReference` 捕获后，`LegadoPageChapterBodyLayoutProducer` 在 inline placeholder 与 standalone image 两条路径都没有保留 alt，导致这类图片无障碍节点仍退化成通用“图片”。
- 修复：ImageReference 从原始 `<img>` 标签复用 `LegadoPageHtmlSpannedParser.collectImageAltTexts()` 捕获已解码 alt；inline placeholder 映射和 standalone image producer 都将该 alt 写入 `LegadoPageImageColumn`。不改图片尺寸/URL option/点击脚本或布局坐标。
- 实际调用链：普通正文块 → ChapterContentPlan ImageReference(tag/alt) → ImageOptionsParser → ChapterBodyLayoutProducer（inline/standalone）→ measured ImageColumn.altText → AccessibilityNodeProvider 节点 label。HTML usehtml 路径保持既有实现。
- 回归源码：planner JVM contract 覆盖普通正文 img alt 捕获；Android producer instrumentation 覆盖 inline alt 实体解码与 standalone alt 传播；reader contract 锁定两条 producer 传播路径接入最终 TalkBack label。NOT RUN。
- 迁移边界：关闭普通正文图片 alt 在原生 Canvas/TalkBack 路径丢失的问题；不代表图片资源、DOM 注入、AdMark/净化、其它无障碍树行为或旧 WebView 全量等价。WebView fallback 保留。
- 验证边界：仅静态生产链与回归源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；不修改 workflow、不访问服务器、不操作原始 APK/数据、不改写验证结果。下一条第二类专属编号 511。
