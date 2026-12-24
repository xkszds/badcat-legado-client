# 第二类专属编号 500｜无障碍连续滚动预检复用真实翻页目标计算

- 日期：2026-12-24；基线 main `ca7bd2db7c077279ef3a7af26e7f42b687755aa7`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读路线：第二类先完成旧 Badcat 阅读器真实能力迁移，再建设可扩展多阅读器平台，最后开发各阅读器 UI。本任务只完善 Canvas 连续滚动无障碍翻页与朗读跟随的成功判定，不提前建设平台、不删除 WebView fallback。
- 根因：Task499 在解绑 TTS follow 前增加 readiness preflight，但连续滚动分支只按可见页和 `maxOffset` 判断是否还能移动。实际 `scrollByPageDirection()` 还会依据当前可见文本行、图片书/图文样式、目标 offset clamp 和 fallback page offset 决定是否真正移动。某些内容/视口组合下，粗略 maxOffset 预检可能返回 true，而实际翻页计算会因 clamp 与 fallback 均无有效位移返回 false，导致 Activity 已经解绑朗读跟随却没有发生翻页。
- 修复：抽取纯目标计算 `scrollPageTargetOffset(next)`，由实际 `scrollByPageDirection()` 和无障碍 `canNavigateAccessibility()` 共用。计算包含相同的可见页/可见行选择、图片/图文步长、offset clamp 与 fallback page offset；目标无法产生至少 0.5px 实际位移时返回 null。这样预检 true 即代表实际连续滚动分支具备可执行目标，解绑与执行之间不再存在算法分歧。
- 离散翻页继续按章节页列表边界判断；通用忙碌状态、viewport/页数据有效性仍在预检入口检查。TalkBack 的 root scroll action 仍遵循 Task499 的 readiness → detach → page turn 顺序。
- 回归源码：更新连续滚动无障碍 contract，锁定真实目标 helper 同时供 preflight/实际翻页使用，覆盖 clamp 与 fallback；同步修正 Task486 遗留的单页连续滚动 contract，验证按实际可滚动 offset 判断，而不是误用离散 `pageCount <= 1`。
- 上游对照：固定上游 `PageView.kt` 的页面/滚动行为不变；这是 Badcat Canvas 对无障碍动作与自身连续滚动目标算法的一致性修复，不改变 Legado 上游分页或章节模型。
- 验证边界：完成生产源码、Activity 回调、Task499/Task486 相邻 contract 的静态核查；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证记录。WebView fallback 保留。下一条第二类专属编号 501。
