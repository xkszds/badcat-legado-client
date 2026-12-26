# 第二类专属编号 651｜补齐替换规则 Sora 编辑器的查找替换与基础编辑操作

- 日期：2026-12-26；基线 main：`dda58e33324e20bff987c7020e996d99fa5cc84d`；承接任务650；固定 Legado 上游：LegadoTeam/legado@`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游对照：固定版本 `CodeEditActivity` 为 Sora 编辑器提供查找/正则查找、上一个/下一个、当前匹配替换、全部替换、全选、撤销/重做；安全 textarea 分支不显示这些 Sora 专属操作。
- 修复：在替换规则匹配表达式/替换脚本的 Sora 全屏编辑器中加入可折叠查找替换面板，支持普通/正则查询、匹配导航、当前替换和全部替换；加入全选、撤销、重做操作。正则语法错误会停止当前搜索并显示提示；关闭 Dialog 时停止搜索后释放 Sora editor。
- 边界：仅 Sora 路径开放编辑工具；超长/组合字符安全 WebView textarea 与普通 EditText fallback 保持最小纯文本编辑，避免在不具备 Sora searcher 的分支暴露无效操作。未迁移 CodeEditActivity 的主题/字体全局设置、自动换行偏好、语法诊断、格式化、键盘工具、curl 转换器；debug/login source action 与替换规则编辑无关，不迁入。
- 回归源码：扩展 `ReplaceRuleEditorActivityContractTest`，锁定 SearchOptions、正则错误处理、匹配导航、替换/全部替换、全选、撤销/重做及 Dialog dismiss 清理。
- 验证：仅完成 GitHub 当前源码与 pinned upstream 静态对照及生产调用链审查；未运行 Gradle、Kotlin 编译、JUnit、Instrumentation、API28/35、第一层 CI、第二层八大类或 APK 构建。未修改 workflow、未访问服务器、未操作原始 APK/数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：652。

---
