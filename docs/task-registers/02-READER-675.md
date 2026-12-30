# 第二类专属编号 675｜迁出旧 HTML 正文文档构建与版本加载职责

- 日期：2026-12-27；基线 main：`62fa621be192c720dadb5fbefadf500bb6164f99`；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 将 `ReaderCssDocument.build → WebView.loadDataWithBaseURL` 与按 documentVersion 去重/失效状态迁入 `LegacyReaderDocumentAdapter`；Activity 只准备当前章节输入、切换 renderer 可见性并调用适配器。
- 保留惰性 WebView 创建、synthetic base URL、章节/文档版本 fence、书签恢复与旧 scrollY 迁移触发的显式 invalidate；不改变 HTML escaping、CSS 净化、净化回调、DOM anchor、朗读高亮或 fallback 策略。
- 新增 load-state JVM 回归与 Activity→adapter 源码接线契约。仅静态审查；Gradle/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。
- 本任务只迁出 HTML document builder/load owner，不代表旧 renderer 已退役；DOM anchor restore、净化 page-finished、旧进度/书签迁移及 DOM 朗读仍在 Activity/fallback 路径。下一步继续拆分 DOM 生命周期职责。下一条第二类专属编号：676。
