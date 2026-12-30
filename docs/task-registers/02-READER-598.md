# 第二类专属编号 598｜补齐 Legado 词典 Markdown、表格与 Glide 图片渲染

- 日期：2026-12-26；基线 main：a7a3cf3ee85455a9970a5b6481f95845e6c44b7c；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游依据：固定 DictDialog 对 <md>...</md> 结果使用 Markwon，并安装 GlideImagesPlugin、HtmlPlugin、TablePlugin；版本目录固定 Markwon 4.6.2。
- 缺口：任务595已补普通 HTML ImageGetter/PhotoDialog，但词典返回的 Markdown 包装内容仍被 Android Html parser 当普通标签显示；Markwon 依赖在本地 app/build.gradle.kts 缺失。
- 实现：添加与 pinned Legado 一致的 Markwon 4.6.2 core/image-glide/ext-tables/html 四项依赖；词典结果以 <md> 开始时按上游截取 Markdown body，使用 GlideImagesPlugin、HtmlPlugin、TablePlugin 渲染；非 Markdown 继续走 Jsoup HTML/DictRule button/ImageGetter 路径。
- 边界：不改变 DictRule.search/AnalyzeUrl/AnalyzeRule、词典多标签、JS button、普通 HTML 图片及 ProcessText；Markwon 图片长按 PhotoDialog 已由任务600补齐 AsyncDrawableSpan destination hit-test。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定 <md> 分支、三个插件、setMarkdown 和四项精确依赖版本。
- 状态：生产调用链、依赖声明和回归源码静态复核；未运行 Gradle dependency resolution/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 下一条第二类专属编号：599。
