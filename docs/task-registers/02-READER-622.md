# 第二类专属编号 622｜修正分页书签列表空状态换行并避免清空数量竞态

- 日期：2026-12-26；基线 main：`cd89dbfceb91e059927e154a76a5fbbb986d9201`；承接任务 621；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复审发现：任务621重构空书签提示时把 Kotlin 字符串换行转义多写了一层，UI 会显示字面量“\\n”而不是换行；同时清空确认对话框读取异步列表缓存数量，可能在列表首次加载尚未完成或正在刷新时显示过期数量。
- 修复：恢复单层 Kotlin newline escape；清空确认改为不显示可能过期的缓存数量，仍明确只清除书签、不删除小说或阅读进度。
- 回归源码：扩展 BookmarkActivitySelectionBookmarkContractTest，锁定空状态使用单层 newline escape 并拒绝双层转义。
- 状态：生产显示文案与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：623。
