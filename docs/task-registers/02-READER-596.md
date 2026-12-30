# 第二类专属编号 596｜迁移可配置的选中文字操作栏与更多菜单

- 日期：2026-12-26；基线 main：`0d7f20d15fb5f63cc4e81cbdcb4dc190b4236df7`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 595。
- 上游依据：固定 `TextSelectMenuConfig.kt` 定义 bar/more 两区、稳定 key、顺序与 legacy expandTextMenu 迁移；`TextActionMenu.kt` 按配置分区显示；`TextSelectMenuConfigDialog.kt` 支持拖动排序、跨区移动和重置。
- 缺口：Canvas 选区菜单已迁移书签/高亮/替换/复制/搜索/分享/TTS/浏览器/Legado 多词典查询/ProcessText，但仍以固定数组顺序展示，未读取 Legado 的 textSelectMenuConfig，用户无法调整常用操作或把低频操作移入“更多”。
- 实现：新增 ReaderTextSelectMenuConfig，沿用 pinned upstream 的 11 个稳定 key、bar/more normalization、partition、default 和 expandTextMenu 旧偏好迁移；持久化到既有 PreferKey.textSelectMenuConfig。Canvas 选区主菜单按 bar 顺序显示，“更多”按 more 顺序展示；配置面板支持上移/下移、跨区移动和恢复默认，每次变更即时持久化。词典查询继续调用现有多词典标签/HTML 图片与按钮回调，其他应用处理继续复用只读 ProcessText resolver。
- 实际调用链：Canvas selection → showNativeTextSelectionActions → load config/partitionItems → bar action 或 more action → existing feature handler；配置菜单 → SharedPreferences → 下次选区菜单立即按新配置展示。
- 回归源码：新增 ReaderTextSelectMenuConfigTest 覆盖默认/旧配置迁移、去重归一、bar/more 顺序、ProcessText 列表和 JSON round-trip；扩展 SourceChapterReadAloudHostContractTest 锁定 Activity 菜单实际读取配置并接入编辑面板。
- 固定上游差异：保留当前 Badcat AlertDialog 交互，不直接复制依赖 Legado PopupWindow/DataBinding/RecyclerView 资源的 TextActionMenu；功能语义和持久化 key 与 pinned config 对齐。
- 状态：生产源码、模型、回归源码和文档同步；仅静态源码审查。Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类未运行，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：597。
