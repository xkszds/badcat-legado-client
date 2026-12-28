# 第二类专属编号 796｜闭合普通正文装饰性图片 alt 的 Canvas 传播与朗读

- 日期：2026-12-28；基线 main：`467346089438f4228aece72103516fe8d2b6be18`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务795。
- 复审发现：任务795已修复共享 HTML alt collector 与最终无障碍投影，但普通 TEXT 正文图片还经过独立的 `ImageReference → ChapterBodyLayoutProducer` 路径。此前回归覆盖了普通正文非空 alt，却没有锁定显式空 alt 穿过 inline placeholder 与 standalone image 两种布局后仍保持空字符串；这会使将来的空值归一化回归无法被对应路径及时发现。
- 闭环：补充 planner JVM 回归，证明普通正文图片将显式空 alt 保留为 `""`，而缺失属性仍为 null；补充 Android producer instrumentation，分别覆盖 inline 与 standalone image 的 measured `LegadoPageImageColumn.altText`；补充宿主朗读投影 JVM 回归，覆盖行内装饰图片、独立装饰图片以及装饰图片与有描述图片混排。
- 实际调用链：普通 TEXT block → `LegadoPageChapterContentPlan.ImageReference` → `collectImageAltTexts` → inline placeholder / `LegadoPageStandaloneImageLayoutProducer` → `LegadoPageImageColumn.altText` → `LegadoPageAccessibilityLineText`。任务795的 ReaderView TalkBack action-aware 节点门禁保持不变。
- 不改生产布局、图片点击/预览、图片资源请求、章节 UTF-16/source map 或 TalkBack 可操作图片策略；本任务只把任务795已实现的三态语义在普通正文的两条独立 producer 路径上锁定为可回归契约。
- 验证：静态源码与调用链审查；Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/CI/APK NOT RUN。未访问服务器、未修改 workflow、未操作原始 APK/原始数据。旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：797。
