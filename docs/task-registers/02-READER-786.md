# 第二类专属编号 786｜迁移 CSS 非零右侧 margin/padding 到 Canvas 行布局

- 日期：2026-12-28；基于 main `f1b8cb5a2cef617b3cd77dd3c961ffaf20fe5b8d`；承接任务785；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游契约复核：固定版本 Legado 的 HTML 阅读路径使用 Spanned/StaticLayout 处理 HTML 块；本任务保留原始 HTML/source UTF-16 映射，不把局部盒模型误作全局宽度。

## 生产调用链

- 实际业务闭环：`SourceBookActivity` 原生阅读路径取得 `ReaderCssDocument.nativeCss()`；该方法调用 `renderNativeRules()`，结果写入 `LegadoPageLayoutInput.additionalCss`，经 `LegadoPageReaderLayoutCoordinator` → `LegadoPageChapterBodyLayoutProducer` → `LegadoPageHtmlLayoutProducer` → `LegadoPageHtmlSpannedParser` 生成右侧 span，再由 `StaticLayout.Builder.setIndents(null, rightIndents)` 测量并输出 Canvas HTML columns。任何超出支持边界的情况沿既有 unsupportedReason/协调器门禁回到 WebView，不发布部分 Canvas 页面。
- 固定上游细节：固定版本 `TextChapterLayout.kt` 使用 `StaticLayout.Builder.setIndents(null, HangingLineWidth.rightIndents(...))`；`HangingLineWidth.kt` 明确指出数组短于最终行数时会重复末项，因此本迁移按 Spanned UTF-16 最大行数预留数组，并用后续未缩进段落回归锁定不串段。
- `ReaderCssDocument.renderNativeRules` 放行有界非负 `margin-right` / `padding-right` px/pt longhand；零百分比仍按无操作值放行。非零 `margin` / `padding` shorthand、非零百分比及不支持单位继续 fail-closed。
- `LegadoPageHtmlSpannedParser` 按 CSS 声明顺序维护 margin-right/padding-right；`margin:0` 只清除 margin 四边，`padding:0` 只清除 padding 四边，后续 longhand 可重新覆盖。两项右侧值相加为 `CssRightInsetSpan`，不插入字符、不改变 source/layout map。
- 只有 p/div/blockquote/pre/list/heading/sectioning 等块级元素的 CSS span 才生成右侧几何；行内 span、伪元素和不能确认块级语义的标签继续 fail-closed，避免把 inline margin 错当成整行缩进。后续任务787扩展可精确展开的 1–4 值 px/pt/zero shorthand；任务790再统一 projection 数值上限与 inline box gate。
- `LegadoPageHtmlLayoutProducer` 从右侧 span 的 UTF-16 范围计算每一行 trailing indent，使用 `StaticLayout.Builder.setIndents(null, rightIndents)` 只设置物理右缩进，保留既有 LeadingMarginSpan 左侧排版链；依据重新排版后的行边界迭代至稳定。缩进数组按 UTF-16 最大行数预留容量，避免 Android StaticLayout 在数组不足时重复最后一项、将上一段缩进错误套到后续新换行。多个段落可各自设置右侧间距。
- 右侧 span 若不能与完整行边界对齐、无换行布局需扩宽、与左侧 LeadingMarginSpan 合计耗尽行宽、实际测量列超出右侧内容边界或重排不收敛，明确 fallback；同一块级范围若同时使用百分比 text-indent，也因其基准宽度随右侧 inset 改变而明确 fallback；justify 与水平线终点同步扣除当前行右缩进。旧阅读器主体与 WebView fallback 保留。

## 回归源码

- JVM projection：非零 px/pt right longhand 接受；非零 shorthand、非零百分比拒绝。
- Parser instrumentation：right margin/padding 相加、margin/padding shorthand 各自 reset、stylesheet cascade、零百分比 no-op 和 inline element fail-closed。
- 端到端 instrumentation：用户 CSS profile native projection → parser additionalCss → measured producer → Canvas HTML columns，确认真实换行收窄且 UTF-16 source map 不变。
- Producer instrumentation：多段独立右缩进参与 StaticLayout 重排、后续未设置右 inset 的段落不继承前段末项缩进、超宽图片不越过右侧内容边界、百分比 text-indent 冲突 fallback、UTF-16 source map 长度不变、行内范围 fallback。

## 边界与验证

- 仅支持可与完整行边界对齐的块级右侧 inset；行内/复杂范围、非零 shorthand 和非零百分比仍走兼容 fallback。
- 本轮未运行 Gradle/JUnit/Instrumentation/API28/API35/CI，未构建 APK；未访问服务器或修改原始 APK/原始数据。
