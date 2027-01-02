# 第二类专属编号 824｜API28 TextPaint wordSpacing 兼容边界修复

- 日期：2027-01-02；基于 main `7ca2f545830c6492efe94739ab9723eae7478d90`；承接任务823及 WebView E2E #22 / 第一层 #674 暴露的问题。
- 根因：Android API28 的 `TextPaint` 没有 `getWordSpacing()` / `setWordSpacing()`；生产 reader 多处和测试契约仍错误地使用 API26 作为调用门槛，导致 API28 运行时 `NoSuchMethodError`。API29 才提供该属性。
- 修复：正文 HTML paint 指标捕获、HTML layout 测量状态比较、CSS span 应用、Canvas reader 绘制、高亮 spacing 与 highlight renderer 的 wordSpacing 读写/比较统一改为 API29 门槛。API28 使用默认字距、不调用不存在的方法；API29+ 保留原生 CSS word-spacing。CSS 声明解析/模型不删除。
- 回归：更新 JVM source contract，明确要求 API29 guards；将需要直接访问 `TextPaint.wordSpacing` 的 instrumentation 专项用例限定 API29+，包括 CSS parser、layout mismatch、highlight spacing 与 renderer。API28 的完整 reader/WebView instrumentation不跳过。`minSdk` 和 API28/API35 验证矩阵不变。
- 文档：同步 quick-start、第五类任务记录、原版净化证据与项目完成清单。
- 验证：源码改动待新 SHA 第一层及 WebView E2E 实际验证；未宣称 Gradle/JUnit/Instrumentation/API28/API35/CI通过。未修改 workflow、未启动第二层验收、未访问停用服务器/外部站点、未修改原版 APK/DEX/原始数据。
- 后续第二类 #825 曾短暂提出将 `minSdk` 提升至 API29；用户随后撤回该决定，已恢复 `minSdk=28` 与 API28/API35 验收矩阵。#824 的 API29 wordSpacing 方法门槛修复继续有效：API28 不调用该属性，完整 reader/WebView instrumentation仍在 API28 执行。
- 下一条第二类专属编号：825。
