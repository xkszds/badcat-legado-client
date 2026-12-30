# 第二类专属编号 474｜章节替换与视图销毁前清理 TalkBack 虚拟焦点

- 日期：2026-12-24；基线 main `d1ddec3a3d2d65f5746f19597dae2504aeacc6fe`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task473 已保存虚拟焦点节点类型，但 `submitChapter()` / `clearChapter()` 直接清空焦点 ID 与类型，未向无障碍服务发送 focus-cleared event；View detach 也未清理焦点。章节替换后旧虚拟节点已不存在，TalkBack 可能保留陈旧焦点。
- 修复：新增统一 `clearAccessibilityFocus()`，先快照原 virtual ID 与 measured column 类型，再清理内部焦点状态，并以原 TextView/ImageView/Button 语义发送 focus-cleared event。章节提交、清章、viewport 节点离开可见范围及 View detach 共用该路径；事件在 chapter/host 被替换前发送。
- 上游边界：固定上游 `TextChapterLayout.kt` 的 URLSpan/Spanned 坐标语义不变；焦点生命周期与 Android AccessibilityEvent 属于 Badcat Canvas View host，不修改上游分页和正文模型。
- 回归源码：reader contract 锁定焦点快照、事件类型、章节替换/清空/视图 detach 的调用顺序，以及 viewport 失焦复用统一清理路径。
- 边界：修复虚拟焦点生命周期清理，不代表真实 TalkBack/OEM 行为验收或完整旧阅读器无障碍等价。WebView fallback 保留。
- 状态：仅静态源码与调用链审查；未运行 Gradle/JUnit/Instrumentation/API28/35，未构建 APK，未启动/查询/取消 CI。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；未写入总完成清单验证记录。下一条第二类专属编号 475。
