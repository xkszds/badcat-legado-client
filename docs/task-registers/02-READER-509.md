# 第二类专属编号 509｜TalkBack 语义点击不再等待第二次物理点击

- 日期：2026-12-24；基线 main `b614410a8c915632fb2520fef725d6fd74d93f1c`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task508 为避免伪报成功，让双击模式首个 ACTION_CLICK 返回 false；但 TalkBack 已通过自己的双击手势产生一次语义 ACTION_CLICK，不会像物理触摸一样必然再发送第二个 ACTION_CLICK。因此 mode 4 在无障碍操作下可能永远无法执行脚本。并且把无障碍动作送进物理 tap debounce 状态，会让随后触摸误被识别为同一双击。
- 修复：在同一 `LegadoPageImageClickPolicy` 增加 `decideAccessibility`：继续遵守用户选定的模式与脚本可用性，但把 ACTION_CLICK 视为已完成的语义激活；mode 4 有脚本即 DISPATCH，无脚本 IGNORE。该入口不读写物理触摸的 lastClickTime/doubleClick；物理触摸仍使用原有 300ms 防抖和双击首击消费逻辑。Task508 的真实 callback 判定继续生效。
- 调用链：TalkBack ACTION_CLICK → `decideAccessibility(clickImgWay)` → 真实预览/脚本 callback → 成功时 TYPE_VIEW_CLICKED；物理 MotionEvent → `decide(clickImgWay, nowMs)` → 原始双击/防抖状态 → 触摸消费与回调。
- 回归源码：扩展 `LegadoPageImageClickPolicyTest` 覆盖五种模式、mode 4 单次语义激活、缺失脚本忽略及无障碍操作不污染物理双击窗口；扩展 reader contract 锁定 TalkBack 使用 semantic policy、触摸仍使用计时 policy。
- 上游/平台语义：固定上游 `ContentTextView.click()` 的 mode 4 处理的是物理触摸序列；Android `AccessibilityNodeProvider.ACTION_CLICK` 是辅助技术发出的语义动作，TalkBack 的双击手势在进入 Provider 前已转换为单次 click。两者共用偏好模式，但不应共用物理手势计时状态。
- 验证边界：仅静态生产调用链/回归源码/固定上游及 Android accessibility action 语义复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 510。
