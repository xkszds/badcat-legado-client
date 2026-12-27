# 第二类专属编号 690｜收口其余 DOM 适配器的导航取消与同步异常路径

- 日期：2026-12-27；基线 main：`95d57e84a7a2e6846be8c200704c6d6aaa1b6d3c`；承接任务689；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 全调用点复核：Scoped WebView executor 的取消回调会同时触达书签视口恢复、Canvas→fallback 历史锚点恢复、朗读 DOM 高亮和 UTF-16 高亮定位。任务686/687已闭合 page-finished DOM retry，但其他 adapter 调用点仍有同 URL 新文档迟到回调、同步 evaluator 抛错、adapter 缺失后先开 scroll generation、以及失败结果仍保存视口等缺口。
- 修复：书签恢复与 native-fallback viewport 恢复在启动 generation 前取得 adapter；每个 callback once guard 先完成自身 generation，再检查 Activity/chapter/document/host-generation fence；同步异常安全释放 generation，书签恢复使用原 pixel fallback，native-fallback 保留待恢复 anchor。朗读高亮先取得 adapter再开 generation，只有 evaluator 返回 true 且 host/document/chapter fence 全部匹配才保存位置；同步异常释放自身 generation。UTF-16 高亮定位增加 host generation fence 与同步异常保护，取消/过期 callback 不清除 pending highlight；清理 DOM 高亮时隔离 evaluator 同步异常。
- 实际调用链：`restoreLegacyBookmarkInWebView`、`restorePendingNativeFallbackViewportIfReady`、`applyReadAloudHighlight`、`applyPendingHighlightPositionIfReady` → 对应 LegacyReader DOM adapters → host scoped evaluator；不改变 Canvas 主路径、上游朗读进度/Bookmark 数据模型或 WebView 按需 fallback 条件。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定各 DOM 调用点的 host generation fence、generation release 顺序、成功结果门禁、adapter 先于 generation 获取及异常处理。
- 验证边界：静态源码/回归契约审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：691。
