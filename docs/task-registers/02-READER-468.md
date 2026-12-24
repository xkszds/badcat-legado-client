# 第二类专属编号 468｜Canvas 为交互元素补齐独立 TalkBack 虚拟节点

- 日期：2026-12-24；基线 main `82b563b48edfde290dfd98af0f8c3ceffc429d6e`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务 466/467 已让 Canvas 主 View 暴露可见正文描述和阅读器级翻页动作，但链接、按钮、图片、书评仍只是 Canvas 命中测试回调，没有各自独立的无障碍节点；TalkBack 无法逐个聚焦、朗读或触发这些交互。
- 修复：为 `LegadoPageReaderView` 接入 `AccessibilityNodeProvider`，按当前显示页/连续滚动可见页枚举实际交互列，使用 measured line/column 几何生成裁剪后的节点边界；分别为链接、按钮、图片和书评提供语义标签、可访问性焦点/清除焦点和点击动作。点击复用原有 `onLinkClick/onButtonClick/onImageClick/onReviewClick`，不另造交互路径；页/章节位置变化时通知无障碍树更新，节点离开可见范围时清除陈旧焦点。
- 坐标与边界：双页使用已组合的列坐标；连续滚动只公开当前 viewport 内的页面；页面翻转动画期间不发布可能错位的虚拟节点。图片当前提供通用“图片”标签，因为现有 ImageColumn 模型没有保留可供此处使用的 alt 文本；图片替代文本仍需后续从解析模型补齐。WebView fallback 保留，不删除旧 renderer。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定 provider、独立子节点、焦点/点击动作、四类回调、可见页和 measured bounds 接线。完成源码调用链静态复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。
- 边界：本任务补齐 Canvas 交互元素的独立无障碍节点，不代表 TalkBack 真机验收或完整旧阅读器等价已经完成。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 469。
