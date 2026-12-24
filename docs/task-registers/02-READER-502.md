# 第二类专属编号 502｜双击图片无 click 脚本时恢复上游页面点击回退

- 日期：2026-12-24；基线 main `a746864613f58752c8c5e3b6830c529458e88367`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task501 的双击策略正确消费首击，但第二击在图片没有 click 脚本时也返回 CONSUME。固定上游 `ContentTextView.click()` 只在双击且 click 脚本非空时把 `handled` 置为 true；脚本为空时第二击应返回未处理，让原阅读器页面点击/翻页区域逻辑继续接管。
- 修复：双击模式第二击仅在存在 click 脚本时派发；没有脚本时返回 IGNORE，交还既有页面点击处理。首击仍消费，避免第一次点击提前翻页。
- 回归源码：新增 `doubleTapWithoutClickScriptFallsThroughOnSecondTap`，覆盖首击消费、第二击无脚本回退；原有双击脚本派发测试继续覆盖有脚本分支。测试源码已补，NOT RUN。
- 上游对照：逐段比对 pinned `ContentTextView.click()` 中模式 4 的 `doubleClick` 分支与 `handled` 默认值；该修复只校正 Canvas 的事件消费结果，不改变双击计时、脚本调用或其它模式。
- 验证边界：仅静态源码/回归源码/固定上游语义复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 503。
