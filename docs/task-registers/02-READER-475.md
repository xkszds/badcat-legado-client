# 第二类专属编号 475｜清空章节后通知无障碍树移除虚拟子节点

- 日期：2026-12-24；基线 main `bfb2914a89d563b8fcb35848e6ae7d075670b667`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task474 已在 `clearChapter()` 清除旧焦点，但清章路径没有像 `dispatchPageChanged()` 一样发送 `TYPE_WINDOW_CONTENT_CHANGED`。Activity 在切换到 WebView fallback 前会先调用 `pageReaderView.clearChapter()`；若当时没有焦点，TalkBack 仍可能缓存已消失的虚拟链接/图片/按钮节点。
- 修复：清空 chapter、刷新空章节描述后，显式发送 `AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED`，通知服务重新枚举虚拟子节点。保留焦点清除事件在 chapter 清空前发送的顺序。
- 回归源码：新增 reader contract，锁定 chapter 清空、空描述更新和无障碍树变更通知的顺序。
- 边界：只补齐 clearChapter 的虚拟树失效通知；不代表真实 TalkBack/OEM 验收或完整旧阅读器无障碍等价。WebView fallback 保留。
- 状态：仅静态源码与 Activity 调用链审查；未运行 Gradle/JUnit/Instrumentation/API28/35，未构建 APK，未启动/查询/取消 CI。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；未写入总完成清单验证记录。下一条第二类专属编号 476。
