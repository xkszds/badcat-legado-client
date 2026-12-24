# 第二类专属编号 505｜TalkBack 图片点击复用原生图片点击模式

- 日期：2026-12-24；基线 main `859b88caec9d9e5b183b2f9f6a064ea3e6182489`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Canvas 触摸点击已通过 `LegadoPageImageClickPolicy` 处理 `clickImgWay`，但虚拟无障碍节点的 `ACTION_CLICK` 直接按“有 click 脚本就执行、没有就预览”分派，绕过用户在阅读设置中选择的预览/兼容/禁用/双击/默认模式。TalkBack 点击与屏幕触摸因此出现行为分叉。
- 修复：新增共享 `dispatchImageClick` 分派入口。触摸路径将既有防抖结果交给共享分派器；TalkBack 图片节点调用同一策略入口，按当前 `AppConfig.clickImgWay` 与同一双击/防抖状态决定预览、脚本分发、消费首击或忽略。非图片触摸仍推进上游全局双击计时窗口，不改变其既有行为。
- 调用链：阅读设置 `clickImgWay` → AppConfig → `LegadoPageImageClickPolicy` → 触摸/TalkBack 共用 `dispatchImageClick` → 图片预览或书源 click 脚本回调。
- 回归源码：新增 `talkBackImageClicksUseTheSameConfiguredImageClickPolicyAsTouch`，锁定无障碍分派调用策略入口、五种 Decision 分支、AppConfig 偏好读取及触摸路径复用相同分派器。测试源码已补，NOT RUN。
- 上游对照：pinned `ContentTextView.click()` 的图片行为由同一 `AppConfig.clickImgWay` 决定；原生 Canvas 的 TalkBack 是同一可访问图片目标，不应另设行为语义。该修复不改点击计时阈值、图片 URL 解析、Activity 回调和书源脚本执行。
- 验证边界：仅静态生产调用链/回归源码/固定上游语义复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 506。
