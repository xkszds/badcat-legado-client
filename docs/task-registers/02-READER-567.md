# 第二类专属编号 567｜禁用阅读宿主时阻止 TalkBack 虚拟子节点点击

- 日期：2026-12-26；基线 main：`6a10424c0ee684ef43db811f60b141a2358665f4`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 566。
- 根因：Task566 已把宿主 `isEnabled` 纳入节点快照和节点 `AccessibilityNodeInfo.isEnabled`，但自定义 `AccessibilityNodeProvider.performAction(ACTION_CLICK)` 只检查子目标 `isClickable` 与 callback，没有检查宿主是否仍 enabled。TalkBack/辅助服务或持有旧节点的客户端直接提交 ACTION_CLICK 时，禁用的阅读 View 仍可能执行链接、按钮、图片或评论 callback；节点虽然报告 disabled，动作入口却没有同等门禁。
- 修复：虚拟节点仅在目标可点击且宿主 enabled 时声明 `isClickable`、暴露 `ACTION_CLICK`；provider 的点击执行入口在任何业务 callback 前再次校验宿主 `isEnabled`，拒绝 disabled host 的陈旧/直接动作请求。焦点、朗读和节点可见性不受影响。
- 实际调用链：AccessibilityNodeProvider.createAccessibilityNodeInfo → host enabled + target clickability 生成节点动作 → TalkBack ACTION_CLICK → performAction 再校验 host enabled → dispatchAccessibilityTargetClick → 原有链接/按钮/图片/评论 callback。
- 固定上游：pinned `ContentTextView.click(x, y)` 通过既有触摸分派处理正文交互；Badcat Canvas 的虚拟子节点 provider 是宿主新增层。本修复不改上游触摸模式、图片 clickImgWay、URL/按钮/评论语义，仅让辅助动作尊重 Android View enabled 状态。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定节点 clickable/action 暴露受 host enabled 限制，并验证 ACTION_CLICK 在业务 callback 前拒绝 disabled host。
- 边界：不改变普通 enabled 状态下的点击行为、TalkBack focus、图片 alt、阅读正文/分页、旧 WebView fallback 或旧数据迁移；不删除旧阅读器实现。
- 验证：完成固定上游源码核对、生产 provider 调用链和测试源码静态审查；Gradle/JUnit/Android instrumentation/API28/35/第一层 CI/第二层八大类均未运行，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：568。
