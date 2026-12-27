# 第二类专属编号 735｜迁移已保存高亮的点击/长按/双击触发策略

- 日期：2026-12-28；基于 main `3ff834842b317acb18a192cfaa4862883ff354c1`；承接任务734；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：固定上游 `ContentTextView` 按 `AppConfig.highlightActionTrigger` 区分 click、longPress、doubleTap、off；Canvas 之前对所有已保存文本高亮都在单击时直接弹出操作菜单，未读取触发偏好，长按/双击语义不一致。
- 迁移：AppConfig 接通已有 PreferKey，默认 click。对带 `isSelection` 身份的用户保存高亮，单击立即打开；longPress 模式只在长按打开；doubleTap 模式首击消费、防止误翻页，只有同页/同范围且在系统双击时限与 slop 内的第二击才打开；off 不打开。长按 HTML 链接上的已保存高亮沿用上游例外：trigger 非 off/doubleTap 时先打开高亮菜单；图片长按优先级不变。
- 状态边界：pending double-tap 按 page/range 身份匹配；新章节、章节清理、程序化翻页、长按、滚动/翻页拖动、下拉书签和 ACTION_CANCEL 都清理 pending tap，避免跨章节或拖动误触发。
- 范围说明：本任务只处理当前 native range model 能识别的用户保存高亮（`isSelection=true`）；规则高亮的 ruleId/管理菜单尚未接入，不宣称规则高亮交互已迁移。
- 回归源码：覆盖 click/longPress/off/doubleTap、目标/时间/slop 不匹配、显式取消、HTML 链接长按例外；ReaderView contract 锁定实际 hitTest/longPress/配置调用链。
- 验证边界：未运行测试/Gradle/Instrumentation/API28/API35/CI/构建/APK；只做静态源码复核。未访问服务器、未修改原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：736。

---

