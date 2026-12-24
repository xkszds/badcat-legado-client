# 第二类专属编号 511｜图片预览弹窗保留正文 alt 无障碍描述

- 日期：2026-12-24；基线 main `4e27ecac7e72d73f63d7df950532c42cce8fb4be`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task510 已把普通正文图片 alt 贯通到 Canvas ImageColumn 和 TalkBack 虚拟节点，但用户点击图片打开全屏 PhotoView 时，`ReaderImagePreview` 仍固定设置“章节图片预览，点击关闭”，丢失了刚刚恢复的图片语义。
- 修复：为 `ReaderImagePreview.show` 增加可选 `imageDescription` 参数；章节图片的兼容预览和直接预览回调均传入 `column.altText`，PhotoView 在有非空 alt 时播报“章节图片预览：{alt}，点击关闭”，无 alt 时保留原默认描述。评论图片调用不传参数，行为不变。
- 实际调用链：正文 img alt → ImageReference → measured ImageColumn.altText → SourceChapterActivity onImageClick/onImagePreview → ReaderImagePreview.show(imageDescription) → PhotoView.contentDescription。
- 回归源码：新增 `ReaderImagePreviewContractTest`，锁定可选参数、空白 alt fallback、描述拼接和两条章节图片预览回调传参；NOT RUN。
- 边界：只补全屏图片预览中的可访问描述，不改变图片 URL、来源请求上下文、Glide 生命周期或点击模式；不代表旧 WebView 无障碍/CSS/资源全量等价。WebView fallback 保留。
- 验证边界：仅静态生产调用链与 contract 源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；不改 workflow、不访问服务器、不操作原始 APK/数据、不改写验证结果。下一条第二类专属编号 512。
