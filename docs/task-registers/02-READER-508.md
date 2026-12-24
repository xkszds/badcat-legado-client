# 第二类专属编号 508｜图片无障碍点击只在真实回调执行后报告成功

- 日期：2026-12-24；基线 main `1f825570997f37c1f80c5375986b6d2a0da6fe10`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task506 已让 ACTION_CLICK 检查图片分派结果，但共享分派器在 PREVIEW/DISPATCH 分支对 nullable `onImagePreview` / `onImageClick` 安全调用后仍无条件返回 true；此外双击模式首击的 CONSUME 被 TalkBack 当成已完成点击，尽管尚未触发预览或脚本。触摸与无障碍复用同一布尔值，未区分“物理触摸被消费”与“无障碍动作已执行”。
- 修复：抽取生产实际调用的 `LegadoPageImageClickDispatch`，PREVIEW/DISPATCH 仅在对应 callback 存在并实际执行后返回 true；缺失 callback 和 IGNORE 均返回 false。物理触摸仍将双击首击 CONSUME 视为已处理，防止落入页面翻页；TalkBack 对同一 CONSUME 返回 false，不发送伪造的 `TYPE_VIEW_CLICKED`。
- 调用链：触摸/TalkBack → 同一 `LegadoPageImageClickPolicy` → `LegadoPageImageClickDispatch` → 对应预览/脚本 callback → ACTION_CLICK 仅在实际动作完成时发送 clicked event；物理触摸单独保留 first-tap consume。
- 回归源码：新增 `LegadoPageImageClickDispatchTest`，覆盖 preview/script handler 缺失、handler 实际调用、物理触摸与无障碍 first-tap consume 区分、IGNORE 不执行回调；扩展 `LegadoPageReaderViewContractTest` 锁定触摸/无障碍接线与 nullable callback 结果。
- 上游对照：固定上游 `ContentTextView.click()` 用 `handled` 区分真实图片处理与双击首击的物理消费；Canvas 保留物理触摸的消费语义，同时遵循 Android ACTION_CLICK 的语义动作结果，避免向 TalkBack 报告尚未发生的预览/脚本动作。未改变 `clickImgWay` 规则、300ms 防抖或 callback 内容。
- 验证边界：仅静态生产调用链/回归源码/固定上游语义复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 509。
