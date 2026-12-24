# 第二类专属编号 471｜按原始 URLSpan 身份合并跨行 Canvas TalkBack 链接节点

- 日期：2026-12-24；基线 main `c9d80fa843fa6138b680bf9d95ccf81d4478968a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task469 只按当前测量行内的 linkUrl 与连续 UTF-16 区间合并链接字形。HTML producer 未保留 Android URLSpan 的原始 span 起止位置，因此同一个链接换行、跨连续滚动可见页时会被拆成多个无障碍节点；不同锚点即使目标 URL 相同，也缺少可用于区分的稳定身份。
- 上游对照：固定上游 `app/src/main/java/io/legado/app/ui/book/read/page/provider/TextChapterLayout.kt` 的 HTML 列布局逐字符调用 `extractLinkUrl(spanned, charIndex)`，只读取 URL；Canvas 无障碍需要额外保留原 URLSpan range，不能只按 URL 合并。
- 修复：HTML measured column 新增可空的绝对 chapter-layout UTF-16 `linkSpanStartUtf16/linkSpanEndUtf16`，由同一个 Spanned URLSpan 的 getSpanStart/getSpanEnd 加 chapterStartUtf16 得出。Canvas 无障碍层在当前可见页/viewport 范围内按 URL + 原始 span range 汇总跨行、跨可见页字形，生成一个聚合标签和覆盖所有可见片段的边界；同 URL 的不同 URLSpan 仍保持独立节点。缺少 span metadata 的旧/手工列保留 Task469 同行连续字形兼容分组。链接节点 className 改为 TextView，避免继续把超链接暴露成 Button 角色；点击仍调用原 onLinkClick。
- 回归源码：新增 Android producer 回归覆盖同一 URLSpan 跨多行保留同一 range、相同 URL 的两个独立锚点具有不同 range；扩展 reader contract 锁定 range 生产、跨可见行/页分组及链接文本角色。
- 边界：节点只聚合当前屏幕/连续滚动 viewport 范围内可见的链接片段；非当前页仍不提前暴露，页面翻转动画期间继续隐藏虚拟节点。WebView fallback 保留，未宣称旧阅读器无障碍等价完成。
- 状态：生产代码与回归源码已更新；仅静态源码/调用链审查；未手动运行 Gradle/JUnit/Instrumentation/API28/35，未手动 dispatch、查询或取消 CI，未构建 APK。注意：本次 main 提交包含 app/src/main/** 与 app/src/test/**，命中第一层 workflow 的 push.paths；Actions 是否自动触发及其结果未核对，不得据此声称 CI 未运行或通过。WebView fallback 保留。 未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
