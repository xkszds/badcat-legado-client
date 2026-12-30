# 第二类专属编号 739｜闭合全局高亮规则管理的数据与生命周期细节

- 日期：2026-12-28；基线 main `486277be5b8a621030f94cb4350e4ba012017a3d`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游对照：`HighlightRuleActivity` 以 Room `flowAll()` 观察规则变化；`HighlightRuleViewModel` 对批量启停/删除/排序直接复用 DAO；`HighlightRuleAdapter` 按 UUID 维护选择并支持拖动排序；`HighlightRuleEditDialog` 新建规则时以 `maxOrder + 1` 追加。
- 任务738入口复审缺陷：复制按钮只把 JSON 放进剪贴板，并没有复制到规则库；新规则默认 `order=Int.MIN_VALUE` 会错误置顶；编辑使用首次列表对象整体 update，可能覆盖用户在样式编辑或其它页面并发修改的字段；非法超时被静默替换成默认值；返回管理页不保证重读最新数据库状态。
- 修复：复制从 Room 重读原规则，生成全新 UUID/id=0，保留 style/scope/group/启停/正则/匹配范围，命名为副本并追加 maxOrder；新建规则同样追加 maxOrder；编辑时重读最新实体，只写入表单负责字段，保留样式、排序、UUID 和其它并发字段；超时必须为正数，否则提示；onResume 重读唯一 Room owner。
- 回归源码：扩展 `SourceChapterHighlightRuleManagementContractTest`，锁定 Room 真正复制插入、新 UUID、追加排序、并发字段保护、超时校验和生命周期刷新。
- 边界：不改变 pinned HighlightRule schema、DAO UUID merge、样式序列化或 Canvas matcher；Room 仍为唯一规则 owner，阅读 Activity onResume 仍刷新当前 Canvas。静态源码审查；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/35/CI/构建/APK；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：740。
