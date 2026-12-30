# 第二类专属编号 476｜TalkBack 焦点清除事件前先提交焦点状态

- 日期：2026-12-24；基线 main `1c6a2428837a865f0f1ed706fcbedba18dffd371`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：虚拟节点 provider 的 `ACTION_CLEAR_ACCESSIBILITY_FOCUS` 分支先发送 focus-cleared event，再把 `accessibilityFocusedTargetId` 设为 NO_ID；焦点转移分支也直接发送旧节点清除事件。Android 无障碍服务在事件分发期间同步/立即回查节点时，provider 仍可能返回旧节点 `isAccessibilityFocused=true`，与已发出的清除事件矛盾。
- 修复：两个分支统一调用 `clearAccessibilityFocus()`。该 helper 先快照旧 ID/column、先清空内部焦点状态，再使用原角色发送 focus-cleared event；焦点转移随后再设置新目标并发 focused event。章节清理、viewport 消失、detach 继续复用同一 helper。
- 上游边界：固定上游 `TextChapterLayout.kt` 产出 immutable measured chapter/page 与 URLSpan 位置；AccessibilityNodeProvider 的焦点状态及 Android event 顺序属于 Badcat Canvas View host，不改变上游分页、URLSpan 或章节坐标契约。
- 回归源码：新增 reader contract，锁定焦点转移与显式清除均调用统一 helper，并断言内部焦点 ID/column 在发送事件前先清零。
- 边界：修复事件分发时 provider 状态不一致，不宣称真实 TalkBack/OEM 行为验收或完整旧阅读器无障碍等价。WebView fallback 保留。
- 状态：仅源码、provider 生命周期和固定上游模型契约静态审查；未运行 Gradle/JUnit/Instrumentation/API28/35，未构建 APK，未启动/查询/取消 CI。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；未写入总完成清单验证记录。下一条第二类专属编号 477。
