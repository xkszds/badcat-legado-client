# 第二类专属编号 465｜Canvas 朗读高亮迁移为整段跟随

- 日期：2026-12-24；基线 main `a37b2d933d0deead77bb8605e374ea9fd58f3d87`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 旧阅读器功能缺口：WebView 的 `.reader-paragraph.read-aloud-active` 对整段应用背景高亮；固定上游 `TextPage.upPageAloudSpan()` 也按当前朗读 UTF-16 位置标记当前段落及其后续行。Canvas 旧实现只给命中朗读位置的单个 measured column 绘制蓝色矩形，段落其它行没有高亮，且视觉颜色与旧 renderer 的暖黄色段落背景不一致。
- 修复：Canvas 根据 `sourceLayoutMap` 映射后的 chapter layout UTF-16 位置，查找所属的 measured paragraph number；绘制该段落所有可见行的圆角暖黄色背景，跨分页/连续滚动均按同一 paragraph number 命中。双页模式按左右页分别绘制；章节没有有效 paragraph metadata 时保留原精确列回退；切章、提交新布局和停止朗读均清除段落身份。
- 上游对照：固定上游 `app/src/main/java/io/legado/app/ui/book/read/page/entities/TextPage.kt` 的 `upPageAloudSpan()` 以朗读位置定位段落并标记整段；Badcat 旧 WebView 使用 `ReaderCssDocument.kt` 的 `.read-aloud-active` 背景色。本修复只迁移阅读器朗读高亮视觉/段落范围，不改变 TTS 服务、朗读进度、自动跟随和上游分页契约。
- 回归：新增 JVM 测试覆盖朗读位置定位段落、段落跨页时所有行持续高亮、下一段不被误高亮及无效位置不伪造段落；扩展 Canvas reader source contract 锁定 Activity 映射接线、整段背景绘制和旧 CSS 颜色。
- 迁移边界：本项关闭 Canvas 与旧 WebView 在朗读高亮范围/颜色上的一项可复现差异；不代表朗读控制、DOM 注入、AdMark/净化、CSS/HTML 或特殊资源全量等价，不删除 WebView fallback。
- 状态：生产代码与回归源码、第二类索引、quick-start、任务登记及项目清单已同步；仅静态源码审查，Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 466。
