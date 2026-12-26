# 第二类专属编号 632｜将词典规则选择条迁移为上游 TabLayout

- 日期：2026-12-26；基线 main：`4dc5d4d1baf74f7a22d4d85d0bd36dd289134aef`；承接任务 631；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：pinned `DictDialog.kt` 使用 Material `TabLayout`，每个启用的 DictRule 作为 tab.tag；tab selected 时调用 `DictViewModel.dict`，并按规则数量在 `MODE_FIXED/GRAVITY_FILL` 与 `MODE_SCROLLABLE/GRAVITY_CENTER` 间切换。
- 缺口：本地已支持多词典并列查询，但使用两层 HorizontalScrollView + LinearLayout 自制按钮条，没有 Material tab selected indicator/selected state，也没有上游按规则数自适应的 fixed/scrollable 行为。
- 修复：使用仓库已有 Material 依赖，替换为 `TabLayout`；规则数 <=4 使用 fixed/fill，否则 scrollable/center；tab.tag 保存 DictRule，OnTabSelectedListener 调用现有 `querySelectionDictionary`；dialog show 后选中首 tab 自动查询。保留下方 HTML 规则按钮容器、Markdown/HTML 渲染、Glide 图片、图片长按、buttonClick 和 generation fence。
- 真实调用链：启用规则 DAO → TabLayout tabs → selected DictRule → IO `DictRule.search(word)` → 原结果 view；切换 tab 递增 selectionDictionaryGeneration，迟到结果仍被丢弃；dismiss 仍清理 GlideImageGetter。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定 TabLayout、fixed/scrollable 阈值、tab tag、selected callback、首 tab 选择及旧 HorizontalScrollView 选择条移除。
- 文档差异校准：同时修正 task586/587/589/592 历史边界，反映 task610/612 替换规则原生编辑器、task613 书签摘录/备注双字段、task609 全书高亮管理、task598/600 Markdown/图片与 task594 HTML 回调已完成。
- 状态：生产词典 UI 调用链与回归源码静态审查；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；旧 WebView fallback 保留。
- 下一条第二类专属编号：633。
