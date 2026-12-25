# 第二类专属编号 566｜刷新阅读设置变更后的 TalkBack 虚拟节点语义

- 日期：2026-12-26；基线 main：`047571590a090a1cf520db94af9465c9057ab7e5`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 565。
- 根因：任务 565 已按 `clickImgWay` 与真实 callback 计算图片节点的 `isClickable`，但可访问性树变更快照只保存虚拟 ID 和 label。阅读设置页修改图片点击模式后返回阅读器，图片节点身份/alt 文本保持不变，`dispatchAccessibilityViewportChanged()` 因而不会发送 `TYPE_WINDOW_CONTENT_CHANGED`；TalkBack 可能继续缓存旧的可点击状态，导致节点语义与当前设置不一致。
- 修复：快照扩展为虚拟 ID、label、`isClickable`、`isEnabled`；这些属性任一变化都会进入既有 content-changed 通知路径。新增 `refreshAccessibilityState()`，并在阅读 Activity 从设置页恢复、重新渲染当前文档后调用，确保偏好和 callback 状态被重新读取；没有变化时不强制制造重复内容事件。
- 实际调用链：`ReaderSettingsActivity` 持久化 `clickImgWay` → pinned `AppConfig.clickImgWay` 动态读取 → `accessibilityTargets()` 结合策略/callback 生成节点 → semantic snapshot diff → `TYPE_WINDOW_CONTENT_CHANGED` → AccessibilityNodeProvider 重新提供节点属性。
- 固定上游：再次核对 pinned `ContentTextView.click()` 的模式 1/2/3/4/default 触摸语义。上游定义点击行为，不负责 Badcat Canvas 虚拟节点缓存失效；本修复只补宿主无障碍树刷新，不改变上游点击策略、物理触摸、防抖或图片回调。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定 snapshot 包含 clickability/enabled、设置页写入与 AppConfig 读取同一偏好、reader `onResume` 在文档刷新后调用无障碍刷新，以及 snapshot 差异触发既有 content-changed 通知。
- 边界：只刷新 Canvas 虚拟节点语义；不改变图片 alt、预览/脚本动作、图片资源请求、正文布局、旧阅读器主体或 WebView fallback。
- 验证：生产代码与回归源码已更新；等待本提交精确 SHA 的第一层验证结果。API 28/35 模拟器与第二层八大类验收未在本任务内启动；不访问服务器、不操作原始 APK/数据。
- 下一条第二类专属编号：567。
