# 第二类专属编号 644｜恢复原生 Canvas HTML 链接的上游下划线呈现

- 日期：2026-12-26
- 基线 main：`e55d0f5493317695ef9179eba4a6d7ab440cb1fd`
- 固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`
- 承接任务：643
- 归属：第二类（原生阅读器 HTML 文本绘制）

## 根因与上游差异

固定上游 `TextHtmlColumn.draw()` 在 URLSpan 链接列上将文字颜色切换为 accent，并设置 `textPaint.isUnderlineText = linkUrl != null` 后绘制。Badcat 的 HTML producer 已把 URLSpan 的 URL 与原始 UTF-16 span 范围写入 `LegadoPageHtmlColumn`，但 Canvas ReaderView 只切换了链接文字颜色，没有设置 Paint underline，导致原生阅读器链接视觉上缺少上游始终存在的下划线。

## 修复

- ReaderView 绘制每个 HTML 列时，根据链接身份显式设置 `paint.isUnderlineText`。
- 若同一列已有原生 CSS underline marker，则关闭 Paint 自带 underline，交由 measured CSS decoration run 按 CSS 颜色、线型、粗细和 offset 绘制，避免重复双线。
- 仅有 line-through/overline 的链接仍保留上游默认链接下划线；没有链接的列明确关闭 Paint underline，避免继承基础 Paint 的意外状态。
- 不改变 URLSpan 点击路由、链接 accent 色、HTML 测量、UTF-16 source map、触摸范围、分页或 WebView fallback。

## 生产调用链

HTML/URLSpan → `LegadoPageHtmlLayoutProducer` 捕获 URL 与 span UTF-16 范围 → `LegadoPageHtmlColumn.linkUrl` → `LegadoPageReaderView` 配置 TextPaint underline → Canvas `drawText`；显式 CSS underline 继续经 measured decoration column → decoration run → Canvas line painter。

## 回归源码

- 扩展 HTML layout producer instrumentation：确认链接列不仅保留 URL，还保留原始 URLSpan start/end UTF-16 范围。
- 扩展 ReaderView production contract：锁定 Canvas 绘制前链接 underline 状态由 linkUrl 与原生 underline marker 共同决定。

## 验证边界

本轮只进行代码与文档静态核对；未运行 Gradle/Kotlin 编译、JVM JUnit、Android instrumentation、API 28/35、第一层 CI、第二层八大类验收或 APK 构建。未修改 workflow、不访问服务器、不操作原始 APK/原始数据；提交使用 `[skip ci]`。

- 下一条第二类专属编号：645。
