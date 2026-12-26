# 第二类专属编号 616｜书签 JSON 备份导入与导出闭环

- 日期：2026-12-26；基线 main：`68832b93838a5a63dbcdee765d35ca3e822cf52f`；承接任务613–615；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定上游 `AllBookmarkActivity.kt` / `AllBookmarkViewModel.kt` 提供全书书签管理与 JSON/Markdown 导出；本地任务614–615 已形成版本化 JSON 导出，但缺少同格式恢复入口，备份链只有单向导出。
- 缺口：用户可创建 `badcat-bookmarks-v1` JSON 备份，却不能从该备份恢复本地 SharedPreferences 书签；也无法跨设备迁移选区 key、UTF-16/page/viewport 锚点。
- 实现：书签管理新增 SAF JSON 导入。只接受本应用版本化 schema；5 MiB 字节上限、严格 UTF-8 解码、最多10,000条、重复 key 拒绝；校验 bookmarkKey 的 URL-safe Base64 canonical encoding、3/4/7段身份结构、source/book/chapter identity、非负章节索引、选区 key 内 UTF-16 起点与导出位置一致性。先完整解析校验整个文件，再展示合并确认；确认后通过单个 SharedPreferences Editor 批量写入，不清空现有书签。相同 bookmarkKey 覆盖为备份版本，其他 key 保留；缺失的可选元数据清除目标 key 上旧值，防止残留状态。
- 实际调用链：BookmarkActivity header → ACTION_OPEN_DOCUMENT → onActivityResult → bounded stream/strict UTF-8/schema+identity validation → merge confirmation → SharedPreferences Editor → refresh → 原书签列表/打开恢复路径。
- 数据闭环：导出 bookmarkKey、source/book/chapter、章节 index、excerpt/note、scrollY、UTF-16 position、native page、viewport item/offset；导入按原 key 恢复相同 owner 的字段，不重算包含历史 excerpt hash 的 identity，不覆盖无关阅读进度或正文缓存。Markdown 仍为只读交换格式，不作为可恢复备份。
- 回归源码：新增 `BookmarkBackupCodecTest`，通过 Robolectric 实际执行 codec，覆盖 7 段选区身份及全部锚点字段、旧 3/4 段 key、重复键/身份错配、非法 UTF-8/schema 与 5 MiB 上限；`BookmarkActivityImportContractTest` 锁定 SAF 与实际写入调用链。
- 状态：生产 Activity、回归源码、第二类索引、第二类登记簿、quick-start 同步；仅静态源码复核，未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：617。
