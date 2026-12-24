# 第二类专属编号 453｜Canvas HTML fragment 锚点真实定位

- 日期：2026-12-24；基于 main `9491e55afb0a6dd44c4e047381b1d7e6c9e9e87f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务449虽保留 URI fragment，但 HTML parser 未记录 `id` / `a[name]` 与原始章节正文的 UTF-16 对应关系，Activity 点击回调因此只能提示暂不支持；仅按可见文本搜索会在重复文本、实体、图片占位和 HTML 标签删除后跳错位置。
- 修复：Spanned parser 扫描原始 HTML 标签，记录首个同名锚点的原始 source UTF-16 offset（跳过 script/style，支持实体解码、`id` 和旧式 `a[name]`）；HTML producer 将元数据向上返回，章节 body producer 经完整 sourceLayoutMap 转成含标题偏移的绝对 Canvas layout UTF-16 位置，assembler 随布局结果发布。Activity 对同文档 fragment 解码后调用现有 `showLayoutPosition`；未知锚点明确提示，不再伪称已跳转。末尾锚点定位钳制到最后一条可见测量行。
- 回归源码：新增 parser instrumentation 覆盖实体 ID、旧式 name、空锚点、重复 ID 首个优先、script 内伪锚点排除及 source-map 对应；新增 body producer instrumentation 验证 HTML 锚点经章节 source map 和标题偏移变为绝对布局位置；assembler JVM 回归锁定元数据发布；另有 fragment percent decoding/加号保留单测和 Activity→body map→assembler→Canvas 接线契约。
- 状态：生产代码、回归源码、第二类索引、quick-start 与任务登记已同步；完成静态差异/调用链复核。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。WebView fallback 保留。下一条第二类专属编号 454。
