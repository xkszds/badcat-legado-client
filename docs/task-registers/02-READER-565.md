# 第二类专属编号 565｜修复禁用图片点击模式下的 TalkBack 节点语义

- 日期：2026-12-26；基线 main：`54d00e6ca3143b65a52390d2f1e70e8053014624`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 564。
- 根因：Canvas 的无障碍图片节点始终设置 `isClickable=true` 并暴露 `ACTION_CLICK`。节点创建只检查 Activity 是否提供通用 `onImageClick` 回调，没有检查用户的 `clickImgWay`。因此设置为“关闭图片点击”（模式 3），或双击/默认模式下图片没有 click script 时，TalkBack 仍会把图片播报为可点击；执行后虽然策略返回 IGNORE、不发送点击事件，但节点语义仍然错误。
- 固定上游依据：pinned `ContentTextView.kt` 对 `clickImgWay` 的行为为：模式 1 预览；模式 2 兼容点击/旧预览回退；模式 3 关闭；模式 4 仅双击且存在 click script 时派发；默认模式仅在存在 click script 时派发。Badcat 现有 `LegadoPageImageClickPolicy.decideAccessibility()` 已表达对应的无障碍语义，本任务让虚拟节点与该策略保持一致，不改上游。
- 修复：`ReaderAccessibilityTarget` 增加独立 `isClickable`。图片节点仍保留 alt/“图片”标签并可被 TalkBack 聚焦朗读；其点击能力根据 `decideAccessibility()` 的 PREVIEW/DISPATCH/IGNORE 结果以及对应 Activity callback 是否存在计算。模式 3、无脚本的模式 4/默认模式不再声明可点击、不再添加 `ACTION_CLICK`，并在 provider 执行入口再次拒绝伪造的点击动作。按钮、链接、评论节点仍按各自真实 callback 暴露点击能力。
- 实际调用链：measured ImageColumn.altText → `accessibilityTargets()` → ReaderAccessibilityTarget(label, isClickable) → AccessibilityNodeProvider node/action → `dispatchAccessibilityTargetClick()` → `LegadoPageImageClickPolicy.decideAccessibility()` / image preview or script callback。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定图片节点即使不可点击仍保留可读目标、clickability 由 pinned 策略与 callback 决定、provider 仅对可点击节点添加 ACTION_CLICK，且执行入口不会为 IGNORE 节点发送 clicked 事件。既有 `LegadoPageImageClickPolicyTest` 已覆盖模式 1/2/3/4/default 的策略决策。
- 边界：仅修正 Canvas 图片虚拟节点的 TalkBack 点击语义；不改变物理触摸、图片预览、点击脚本、图片 URL/资源加载、alt 文本、正文布局或第四类净化行为。旧阅读器主体与 WebView fallback 保留。
- 状态：生产调用链与回归源码已更新并完成静态审查；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。未修改 workflow、未触发 CI、未访问服务器、未操作原始 APK/数据。下一条第二类专属编号：566。
