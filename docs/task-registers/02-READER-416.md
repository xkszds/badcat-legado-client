# 第二类专属编号 416｜视口锚点保留被边缘裁切的首个可见行

- 日期：2026-12-24；基于 main `2e1c1918b7edaebed2fee062cb24137d0572e775`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 415。
- 根因：415 的 `firstVisibleScrollLine()` 使用 `LegadoPageTextLine.isVisible()` 选择锚点。该方法是绘制/触摸可见性语义：普通文本行被视口边缘裁切后，只有可见比例超过 60% 才算 visible。用户滚动停在一行末尾/开头、首行仅剩少量像素时，该首个实际相交行会被跳过，`currentChapterPositionUtf16` 和 `currentViewportOffsetPx` 组合成下一行锚点，保存/书签/模式切换仍发生跳行。
- 修复：新增纯几何 `LegadoPageScrollGeometry.intersectsViewport()`，按行区间与 viewport 的严格相交关系选择锚点（top < viewportBottom 且 bottom > viewportTop），不复用绘制/触摸的 60% 阈值。ReaderView 的位置与偏移共用该首个相交行；完全位于视口外的行仍被排除。保留 `isVisible()` 原语义，不影响页面显示、命中测试或绘制。
- 回归：新增几何用例覆盖首行仅 2/20 px 可见、恰好贴边但不相交、以及视口底部部分相交；扩展 ReaderView 契约，确保位置锚点走 intersectsViewport 而不再走 isVisible 阈值。
- 验证边界：源码与调用链静态复查；**NOT RUN**：未运行 Gradle/JUnit/Android instrumentation/API 28/35/CI，未构建 APK。未修改 workflow；提交使用 `[skip ci]`，不触发自动验证。旧 WebView fallback 保留，第二层八大类验收未启动。
