# 第二类专属编号 654｜补齐上游 CodeEditViewModel 的嵌入式 JS 包装格式化

- 日期：2026-12-26；基线 main：\`473134bb21e7ff918467759eb73d1aa477e8d78c\`；承接任务 653；固定 Legado 上游：LegadoTeam/legado@\`330e606c4d57e08adc056ff8ab7a4132c784da9\`。
- 上游差异：固定上游 \`CodeEditViewModel.formatCode\` 在完整 \`{{...}}\` 表达式外，还会识别 \`<js>...</js>\`、\`@js:\` 和 \`@webjs:\`，仅格式化嵌入脚本并保留对应标记与相邻普通文本。任务652的初版 formatter 只处理完整双花括号表达式，其余文本整体格式化，可能破坏带嵌入 JS 的规则。
- 修复：新增 \`formatReplaceRuleScript\` 顺序扫描嵌入标记；逐块调用固定 js-beautify，保留 \`<js>\` / \`@js:\` / \`@webjs:\` 包装和前后普通文本；支持多个 \`<js>\` 块；遇到未闭合 \`</js>\` 或任一块格式化失败时整体返回原文，禁止部分改写。无包装普通 JS 仍走原有 formatter；完整 \`{{...}}\` 仍由既有专用分支优先处理。
- 调用链：替换内容 Sora → 格式化 → ReplaceRuleCodeFormatter → formatReplaceRuleScript → formatRuleExpression / embedded JS marker scan → offline js-beautify → 原始包装重建 → Sora Content → 原替换字段 TextWatcher/Preview/保存链。
- 回归源码：扩展 \`ReplaceRuleCodeFormatterTest\` 覆盖 \`<js>\`、\`@js:\`、\`@webjs:\`、多块、普通 JS、缺失闭合标签和 formatter 失败时不部分写回。
- 验证：源码与固定上游函数静态对照；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：655。
