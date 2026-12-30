# 第二类专属编号 688｜校正 DOM restore callback 的结构并收紧异常分支契约

- 日期：2026-12-27；基线 main：`7ffdb9f6fc44925dbef1482224d93b5894ef12d1`；承接任务687；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：任务687将 scroll-generation completion 前移到 document fence 之前时，旧嵌套层级的右花括号未同步收敛，导致 `onRestored` lambda 存在多余闭合；此外 page-finished 调用的格式化缩进有残留。
- 修复：将 `onRestored` 完整收口为 callback once guard → 完成本次 generation → 当前文档 fence → fallback/持久化；移除多余闭合并统一缩进。生产行为仍遵守任务687的 generation ownership，不改变回退和持久化语义。
- 回归契约：精确定位 evaluator 同步异常 catch 分支，断言其也先完成自己的 generation，再验证 document fence；避免误把 callback 内部 catch 当作外层 evaluator catch。
- 验证边界：仅静态源码结构审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI/APK。未修改 workflow、未启动或取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 `[skip ci]`。
- 下一条第二类专属编号：689。
