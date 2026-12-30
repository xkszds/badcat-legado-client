# 第二类专属编号 821｜同步旧阅读器退役门槛与当前 Canvas-only 状态

- 日期：2026-12-29；基于 main `35ba03d5eae0b23a28ecfb072ab4ad6929bca0be`；承接第二类任务818–820；核对 `AGENTS.md`、`02-READER-INDEX.md`、总完成清单与历史任务674/553–564。
- 发现：当前 main 已按用户2026-12-28明确授权完成正文 WebView renderer/fallback 物理退役（818/819），但 `AGENTS.md` 重复的旧 User requirements block、总完成清单任务674历史边界与任务553–564旧退役门槛仍写着“必须保留 WebView fallback/全部等价后才能删除”。这会误导后续任务恢复已删除 renderer。
- 修正：
  1. `AGENTS.md` 将 reader-specific WebView fallback 状态统一为：任务818/819已退役，不得恢复；unsupported 内容显式提示；继续补 Canvas 原生高级能力；非 reader WebView 与第四类 adapter 保留。
  2. 删除 `AGENTS.md` 中重复的旧 User requirements/第二类路线块，避免第二份旧门槛覆盖首份最新授权。
  3. 总完成清单把2026-12-27任务674边界明确标为历史快照，并把任务553–564旧退役门槛标记为历史规则；当前状态以任务818–820为准。
  4. `02-READER-INDEX.md` 与 quick-start 顶部增加当前 Canvas-only 退役状态，说明历史记录中“fallback 保留”只描述当时状态，不作为当前执行门禁。
  5. 不改写历史任务的当时实现/验证记录；不删除历史 preference、书签、进度或非 reader WebView。
- 验证：文档/指令一致性静态复核；未运行 Gradle/JUnit/Instrumentation/API28/API35/CI/APK，未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：822。