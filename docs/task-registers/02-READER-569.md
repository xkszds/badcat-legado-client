# 第二类专属编号 569｜按暂停来源隔离自动翻页生命周期

- 日期：2026-12-26；基线 main：`4b351ce78c8c7753862d69e82c56037b636a2f20`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 568。
- 根因：Canvas 自动翻页仅有单一 `autoPagePaused` 布尔状态。阅读工具父对话框打开时暂停，再从中打开目录/朗读/速度子对话框，父子对话框 dismiss 回调分别调用 resume；父对话框先关闭会提前恢复仍打开的子对话框。Activity onPause/onResume 与触摸也共用同一状态，可能交叉释放。目录未加载时还会在创建对话框前暂停后直接返回。另有详情页 `SourceBookActivity` 的 onPause/onResume 误引用仅存在于 `SourceChapterActivity` 的 `pageReaderView`，生命周期 owner 应由真正持有阅读 View 的 Activity 管理。
- 修复：新增基于对象身份的 `LegadoPageAutoPauseOwners`；每个 Dialog 实例、触摸和阅读 Activity 生命周期分别持有暂停权，只有最后一个 owner 释放后才恢复。startAutoPage 在已有暂停 owner 时保持暂停；disabled touch cleanup 只释放触摸 owner；宿主销毁清空 owner。目录空状态检查移到暂停 owner 获取之前。删除详情 Activity 中无效的 pageReaderView 生命周期引用，并在 SourceChapterActivity 的 onPause/onResume 安全接入生命周期 owner。
- 实际调用链：SourceChapterActivity onPause/onResume → lifecycle owner；目录/本书搜索/阅读工具/速度/朗读 AlertDialog show/dismiss → 对应 dialog 实例 owner；Canvas ACTION_DOWN/UP/CANCEL 与 disabled cleanup → touch owner；owner 集合变化 → syncAutoPagePauseState → EInk 定时/普通帧调度；SourceChapterActivity onDestroy → onReaderHostDestroyed → 清理所有 owner。
- 固定上游：已直接核对 `LegadoTeam/legado/app/src/main/java/io/legado/app/ui/book/read/page/AutoPager.kt@330e606c4d57e08adc056ff8ab7a4132c784da9`。上游 pause 在 isRunning 时设置 isPausing 并移除 runnable；resume 在 isRunning 时清除 isPausing，EInk 重新 postDelayed，普通模式重置时间并 invalidate。本修复只在 Badcat 宿主增加暂停来源所有权，保留该调度语义。
- 回归源码：新增 `LegadoPageAutoPauseOwnersTest` 覆盖父子 dialog、dialog/touch/lifecycle 并存、对象身份及重复释放；扩展 `LegadoPageReaderViewContractTest` 锁定真正阅读 Activity 生命周期、详情页不再引用阅读 View、五个 dialog 同一实例 acquire/release、start 时继承暂停状态、disabled touch 只释放自身、目录空路径不 acquire。
- 边界：不改变自动翻页速度、EInk/逐帧推进、用户触摸翻页、章节加载或朗读行为；不删除旧阅读器主体/WebView fallback。
- 状态：生产代码、JVM helper 回归和 Activity/View contract 源码已更新并完成静态差异复核；Gradle/JUnit/Instrumentation/API28/35/CI 未运行，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/数据。
- 下一条第二类专属编号：570。
