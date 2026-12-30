# 第二类专属编号 738｜迁移自动高亮规则全局管理页

- 日期：2026-12-28；基线 main `84e1d48b545192555791293f82e9154e42ade3b5`；承接任务737；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游行为：固定版 `HighlightRuleActivity` 使用同一 Room DAO 管理规则，包含搜索/分组过滤、批量选择启停/排序/删除/导出、单条编辑/排序/删除、分组管理和 JSON 导入导出；`HighlightRuleViewModel` 的批量排序按 UUID 事务调用 DAO.move，分组操作使用 moveGroup。
- 原仓库已有能力：`HighlightRuleDao` 已实现 flowAll/flowGroups、UUID 事务导入、move、moveGroup、deleteGroup 与 replaceAll；导入解析器 `parseHighlightRuleFile` 已实现严格字段/UUID/正则校验。之前仅阅读中单条操作菜单可用，缺独立全局管理入口。
- 实现：新增 `ReaderHighlightRuleManagementActivity`，接入阅读工具和 Manifest。列表支持按名称/匹配内容/作用范围/分组搜索、全部/未分组/指定分组过滤；规则新增/编辑、完整样式编辑、启停、删除、复制 JSON、单条置顶/置底；批量选择、启停、删除、置顶/置底、移动分组、导出所选；分组新建/重命名/取消分组；JSON 导入复用严格 parser 与 DAO UUID 合并事务，导出全部/所选复用 `HighlightRuleFile` 格式。
- 数据与生命周期：Room 仍为规则唯一 owner；所有 DAO 操作放在单线程后台 executor；取消分组只将 group 设为 null，明确保留规则数据，不误调用会删除组内规则的 deleteGroup。管理页返回后 SourceChapterActivity.onResume 重新加载正文高亮并刷新当前 Canvas；规则 UUID/style/scope/启停/排序不被无关字段编辑覆盖。
- 回归源码：新增 `SourceChapterHighlightRuleManagementContractTest`，锁定 Activity/Manifest/阅读工具入口、Room CRUD/排序/分组/导入导出、完整样式编辑入口和阅读器返回刷新链。
- 验证边界：仅做 GitHub 源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/构建/APK。未访问服务器、未修改原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：739。
