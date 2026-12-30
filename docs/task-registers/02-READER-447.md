# 第二类专属编号 447｜按显示开关过滤图片尺寸请求

- 日期：2026-12-24；基于 main `0f8bc2b883bdbdb7135d56b1d1cea0f178dacb45`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Activity 无条件把章节标题图和所有正文 HTML 图片加入 imageSources；LayoutInputResolver 只要 enableImage 或 showTitleImage 就遍历整个列表，调用 pinned ImageProvider.getImageSize（内部先 cacheImage）。关闭正文图片但保留标题图时，正文图片仍会下载/缓存；隐藏标题时也可能下载标题图。
- 修复：visibleImageSources 按 showTitle && showTitleImage 与 enableImage 分别过滤，保持 title-first 顺序和稳定去重；Activity 只传入可见资源，titleImageSource 也按两个标题开关门禁。修正 resolver 文件头关于“不下载/不缓存”的错误注释。
- 回归：新增 visibleImageSources 单测覆盖开关组合、隐藏标题、空源与去重；新增 Activity→resolver 源码接线契约。
- 状态：生产调用链、单测、接线契约和文档已修改；静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。下一条第二类专属编号 448。

