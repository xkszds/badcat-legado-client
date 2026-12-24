# 第二类专属编号 457｜补齐否定型 screen media type 判定

- 日期：2026-12-24；基于 main `754c88fffb084a5cac5c9e34e1cb811912130735`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接 456。
- 真实缺口：456 的统一分类器只识别肯定型 media type。CSS Media Queries 的传统 media-type 语法还允许 `not <media-type>`；因此 `media="not print"`（当前 screen 环境应应用）会被错误判为 unsupported 并触发 WebView fallback，`not screen` / `not all`（当前 screen 环境不匹配）也未能安全忽略。该缺口同时影响 link、style 与 @import 的同一共享解析链。
- 修复：将逗号分支逐一分类并按 OR 语义归并：`not print` 为 active；`not screen`、`not all` 为 inactive；肯定型 all/screen/print 与 only 规则保持原语义；只要存在 active 分支整个列表即 active，全部 inactive 才 inactive，其余未知/复杂条件继续 unsupported/fail-closed。没有放宽 viewport feature query。
- 回归源码：扩展 `LegadoPageExternalStylesheetResolverTest`，覆盖否定型媒体类型、逗号混合列表、inline style cache identity 与复杂 `not (color)` 继续 fail-closed。
- 上游边界：固定上游 `TextChapterLayout.kt` 定义章节内容到原生测量页的排版职责，不提供本地 HTML stylesheet media 查询解析；此修复仅完善 Badcat HTML/CSS 资源适配，不改 Legado 分页/测量契约。
- 退役边界：仅减少一类标准 media-type 误回退；不代表 CSS/HTML 等价，不迁移 DOM injection/AdMark，不删除 WebView fallback。
- 状态：生产分类器、JVM 回归源码、第二类索引、quick-start、418 退役审计已同步并静态复核。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。下一条第二类专属编号 458。

