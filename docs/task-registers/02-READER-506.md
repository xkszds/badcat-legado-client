# 第二类专属编号 506｜无障碍忽略图片操作不再伪报点击成功

- 日期：2026-12-24；基线 main `1491df462dbbcad66ef97574822daafd755e9f27`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task505 已让 TalkBack 图片节点复用 `clickImgWay`，但虚拟节点 `ACTION_CLICK` 仍无条件返回 true 并发送 `TYPE_VIEW_CLICKED`。当用户选择禁用图片点击，或双击模式第二击因无 click 脚本应忽略时，无实际动作却被无障碍层报告为点击成功。
- 修复：`dispatchAccessibilityTargetClick` 返回实际分派结果；图片沿用共享策略布尔值，链接/按钮/评论仅在存在对应回调并执行后返回 true。虚拟节点只有分派成功才发送 `TYPE_VIEW_CLICKED` 并返回 true；被配置忽略的图片点击不再产生虚假的成功事件。
- 调用链：TalkBack ACTION_CLICK → 目标分派 → 图片点击策略 → 真实回调/忽略结果 → 成功时发送 TYPE_VIEW_CLICKED。
- 回归源码：新增 `talkBackDoesNotReportAnIgnoredImageActionAsClicked`，检查 ACTION_CLICK 先判定分派结果、忽略路径不发送 clicked event、图片仍经过统一策略。
- 验证边界：仅静态生产调用链/回归源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 507。
