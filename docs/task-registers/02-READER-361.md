# 第二类专属编号 361（全局登记 1920）｜连续滚动阅读进度按当前可见正文位置计算

- 日期：2026-12-23；基于 main `1fd5ca50b9493eef8b16dc1807ec373ac21b94cb`；固定上游 Legado `330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：连续滚动时 `LegadoPageReaderView.currentChapterPositionUtf16` 已随首条可见测量行变化，Activity 的朗读进度同步也映射到原正文 UTF-16 位置；但进度条百分比仍只读取 `ReadAloudPageOffsetTable.pageStarts[pageIndex]`，因此同一屏幕页内滚动不会更新百分比。
- 修复：新增 `LegadoPageReaderProgress`，统一把当前测量布局位置扣除标题布局长度后经 `LegadoPageSourceLayoutMap` 映射回原正文 UTF-16 位置，并以章节正文长度安全计算百分比；仅在映射缺失时回退到页起点。Activity 的朗读进度发布和进度条使用同一位置映射，避免两套位置语义分叉。
- 回归：新增纯 JVM 测试，覆盖同一测量页内位置变化、HTML 替换片段映射、映射缺失回退及百分比边界。
- 边界：仅修复第二类原生阅读器连续滚动进度显示；不改变分页、正文 source map、朗读位置、WebView/段落模式、阅读进度持久化或第三类正文抓取。
- 验证：仅完成源码静态审查与提交前差异复核；未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK、未访问服务器、未修改 workflow 或原始 APK/数据。
