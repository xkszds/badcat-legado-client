# 第二类专属编号 737｜迁移自动高亮规则完整样式编辑

- 日期：2026-12-28；基于 main `a8baf966d54701df4e1d3abb10d3c099a12c0783`；承接任务736；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：任务736已让 Canvas 规则高亮进入 Room 编辑菜单，但只能改匹配字段；`HighlightRule` 自带 JSON `style` 与 `styleObj/applyStyle`，旧阅读器样式模型包含完整组合字段，新规则菜单没有可编辑入口。
- 实现：新增 `ReaderHighlightRuleStyleDialog`，从当前规则 `styleObj()` 预填，编辑背景颜色/形状、自定义文字色、粗斜体、下划线种类/颜色/宽度/距离、删除线/边框/强调点（各自独立颜色）、阴影参数、字体路径/大小、字距、水平内边距、PILL padding scale 与 reserveTextSpace；颜色接受 AARRGGBB/RRGGBB，保存经 `HighlightStyle.normalized()`。
- 真实调用链：Canvas 规则命中 → `showNativeHighlightRuleActions` → `editNativeHighlightRule` → 样式 Dialog → `HighlightRule.applyStyle` → 同一次 `highlightRuleDao.update` → `refreshHighlightMarkup` → matcher/Canvas 重算。规则 UUID、scope、group、排序、启停等未编辑字段由 `copy` 保留。
- 回归源码：扩展 `SourceChapterHighlightRuleContractTest`，锁定样式编辑真实接线、规则持久化和全部 HighlightStyle 可编辑字段。
- 验证边界：仅源码静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK。未访问服务器、未修改原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：738（独立全局规则管理页与批量/分组操作仍待迁移）。
