# 第二类专属编号 498｜TalkBack 翻页同步执行用户导航与朗读跟随解绑

- 日期：2026-12-24；基线 main `57db8b9e04e2d9ba90733d9e71c7c34c3ef9ebd3`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：第二类先完成旧 Badcat 阅读器真实功能迁移，再建设多阅读器平台，最后开发各阅读器 UI。本任务修复 Canvas 无障碍翻页与既有用户导航状态链不一致，不提前建设多阅读器平台，不删除 WebView fallback。
- 根因：Canvas 的触摸翻页在识别为用户手动导航时调用 `onUserPageNavigation`；Activity 对该回调的实际处理包括 `readerScrollState.beginUserScroll()`、`ReadAloud.detachReadAloudFollow()`、清理 Canvas 朗读高亮和滚动状态。TalkBack/其它 Android 无障碍服务通过根节点 `ACTION_SCROLL_FORWARD/BACKWARD` 直接调用 `nextPage()/previousPage()`，绕过该回调。于是无障碍用户翻页后，TTS 仍可能保持跟随并在下一次进度回调时把阅读器拉回朗读位置；同时旧高亮未按触摸导航路径清理。
- 修复：新增 `performAccessibilityPageNavigation(forward)`，统一执行 next/previous page，并且仅当 reader 确认导航成功时调用既有 `onUserPageNavigation`。根节点两个 ACTION_SCROLL 分支都走该 helper；边界页、动画/滚动进行中导致的失败不会错误解除 TTS follow。按钮/链接等虚拟子节点点击路径不变。
- 调用链：TalkBack root ACTION_SCROLL → `performAccessibilityAction()` → `performAccessibilityPageNavigation()` → `nextPage()/previousPage()` → 成功后 `onUserPageNavigation` → Activity 开始 user-scroll 状态、detach read-aloud follow、清除 Canvas 朗读位置；失败时保持原状态。
- 回归源码：新增 `accessibilityPageNavigationDetachesReadAloudFollowOnlyWhenNavigationSucceeds`，锁定 forward/backward 两条动作均走 helper、回调发生在导航成功后、失败不触发解绑。未运行测试。
- 上游/服务对照：固定上游 `PageView.kt` 提供原有页面渲染/翻页实现；Android `AccessibilityNodeProvider` 的 root scroll action 是 Badcat Canvas 适配层新增的入口。修复只在该入口补齐与触摸导航相同的 Activity 生命周期回调，不改上游页码、滚动几何或翻页动画。
- 验证边界：完成 Activity 回调接线、Canvas accessibility action 与 next/previous 调用链静态复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未改 workflow、未访问服务器、未操作原 APK/原始数据、未改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 499。
