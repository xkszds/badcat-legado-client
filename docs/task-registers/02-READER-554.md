# 第二类专属编号 554｜迁移 Legado 自定义按键与滚轮翻页

- 日期：2026-12-25；基线 main：`a26a7d237fc5019a8116c9214a9dc524463fde1f`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 553。
- 旧阅读器实际能力：固定上游 BaseReadBookActivity.isPrevKey/isNextKey 从默认 SharedPreferences 读取 PreferKey.prevKeys/nextKeys，ReadBookActivity.onKeyDown 优先处理自定义键，再处理 PageUp/PageDown/Space 和音量键；keyPageOnLongPress 控制 repeat。鼠标/旋钮滚轮由 onGenericMotionEvent 处理，使用 mouseWheelPage 与 mouseWheelScrollSpeed，连续滚动走像素滚动，离散分页采用 200ms trailing debounce。
- 缺口：Badcat Activity 仅处理音量键；自定义键、PageUp/PageDown/Space、长按 repeat 语义、鼠标/旋钮滚轮均未进入 Canvas/fallback 的真实调用链。
- 修复：新增 ReaderKeyNavigation，按 pinned Legado 优先级解析自定义键和标准键，音量键仍受现有阅读设置开关控制；repeat 仅在 keyPageOnLongPress 开启时重复翻页。Activity 统一处理 keyDown/keyUp，将动作路由到 Canvas next/previous 或 WebView fallback 的 0.88 viewport scroll，并在 fallback post 中校验 Activity、documentVersion、chapter URL 与 WebView base URL。
- 鼠标/旋钮：按 API 26+ rotary encoder AXIS_SCROLL 或 pointer AXIS_VSCROLL 读取滚轮值。Canvas 连续滚动通过新增 LegadoPageReaderView.scrollByPixels() 复用既有 scrollOffset/Scroller/边界 clamp；离散分页按 200ms trailing runnable 翻页；WebView fallback 通过 document-fenced post 滚动。TTS follow 仅在实际接受的用户滚动时解绑。
- 生命周期：onDestroy 移除两个 wheel runnable 并清空 pending direction；不增加新的滚动状态 owner。
- 上游：核对 pinned ReadBookActivity.kt、BaseReadBookActivity.kt、ReadView.kt、ScrollPageDelegate.kt、PreferKey.kt 与 AppConfig.kt；消费既有 preference keys/方向规则，不改固定上游。
- 回归源码：新增 ReaderKeyNavigationTest 覆盖自定义 key first-match precedence、逗号分隔代码、标准键、volume gate、unknown key 和 repeat 策略；扩展 SourceChapterReadAloudHostContractTest.nativeReaderRetainsLegadoCustomKeysAndMouseWheelNavigation 锁定 Activity → Canvas/fallback 与 Canvas pixel wheel 真实接线。
- 提交后静态复核修正：Activity contract 将 default SharedPreferences 初始化断言放回类级字段范围；自定义 prev/next 键重叠时按上游 prev-first 优先级断言 PREVIOUS；WebView key post 的身份 fence 失败也结束 scroll state；Canvas wheel 在滚动前先解绑 TTS follow，避免 no-animation 同步页回调先提交旧 follow 状态。

- 最终补充静态复核：key mapping 的 prev/next 重叠按 pinned `isPrevKey` 先于 `isNextKey` 处理；Activity contract 对 default SharedPreferences 字段作类级断言；fallback key post 在身份门禁失败时清理 user-scroll state；Canvas wheel 在发出可能同步 page callback 的滚动前先解除朗读跟随。
- 验证：仅完成静态源码与固定上游调用链复核；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 边界：本任务迁移键盘/鼠标/旋钮输入控制，不代表旧阅读器全部保留能力已迁移；WebView fallback、历史 DOM/像素进度与书签迁移、净化兼容仍保留，旧阅读器主体不得删除。下一条第二类专属编号 555。
