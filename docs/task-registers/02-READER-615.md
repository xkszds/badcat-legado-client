# 第二类专属编号 615｜确保书签 JSON 导出保留原始精确身份键

- 日期：2026-12-26；基线 main：`07b1a4adcd123e6dec2e6b5c63b57c564e36e950`；承接任务614；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复审发现：Task614 的 JSON 已导出 source/book/chapter identity 与选区摘录，但选区书签 key 本身包含保存时原始摘录 hash。Task613 允许用户编辑展示摘录；若只依赖当前摘录重建 key，导出后无法保证恢复原始 bookmark identity。
- 修复：JSON 每条书签新增 `bookmarkKey`，原样保留 SharedPreferences 主 key；不根据可编辑摘录重新计算，不改现有存储键或位置数据。
- 回归源码：扩展 `BookmarkActivityExportContractTest`，要求 JSON serializer 输出 bookmarkKey。
- 状态：仅静态源码复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。使用 `[skip ci]`；不修改 workflow、不访问服务器、不操作原始 APK/原始数据。下一条第二类专属编号：616。
