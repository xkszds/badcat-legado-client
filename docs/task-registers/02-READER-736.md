# 第二类专属编号 736｜迁移规则高亮身份与阅读中操作菜单

- 日期：2026-12-28；基于 main `367c54e4589ad2252d7fd4caaa277c25df02a237`；承接任务735；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：`HighlightRuleMatcher.RuleMatch` 已返回 `ruleId`，但 `ReaderHighlightMarkup.StyledRange` 和 `LegadoPageHighlightSourceRange/Range` 丢弃该身份；Canvas 只能识别手动高亮，规则高亮虽能绘制，却无法响应旧阅读器的点击/长按/双击触发和规则管理操作。
- 身份迁移：从 matcher 到 native measured range 全链路保留 ruleId（包括 title/body split）；绘制逻辑不变。Canvas 对规则高亮支持与手动高亮相同的 click/longPress/doubleTap/off policy，doubleTap target 同时包含 ruleId；HTML 链接的长按例外保持。
- 操作菜单：SourceBookActivity 通过 Room 的 HighlightRuleDao 查找规则，支持编辑名称/匹配内容/正则/标题正文作用域/超时、启用/禁用、删除和复制；保存/启停/删除后调用既有 refreshHighlightMarkup 重算并刷新当前 Canvas。规则 style、scope、group 等未编辑字段原样保留。
- 范围说明：规则样式本身的编辑和独立全局规则管理页不在本任务；规则管理菜单不假称覆盖完整 HighlightRuleActivity。
- 回归源码：覆盖 ruleId 从 matcher markup 输出、range mapping 到 Canvas hit-test/callback 的链路；覆盖不同 ruleId 不会被误认成同一双击目标；Activity contract 锁定 Room 更新/删除与刷新。
- 验证边界：未运行测试/Gradle/Instrumentation/API28/API35/CI/构建/APK；只做源码静态复核。未访问服务器、未修改原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：737。

---

