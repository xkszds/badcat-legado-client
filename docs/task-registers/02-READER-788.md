# 第二类专属编号 788｜修复 margin/padding shorthand 覆盖残留 longhand no-op 标记

- 日期：2026-12-28；基于 main `d1d9395cdba9391c2f3558b5986055429670caf4`；承接任务787；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 根因与生产修复

- 任务787将非零 margin/padding shorthand 接入真实 CSS parser，但 shorthand 仅清除对应的 right-side no-op 标记。若声明序列先出现 `margin-left:0`、`margin-top:0` 等零值 longhand，后续非零 `margin` shorthand 会正确重置四边几何，却遗留这些旧 `CssDefaultNoOpSpan`；padding 同样存在。
- 修复 `LegadoPageHtmlSpannedParser.parseCssSpanSpec`：每次 margin shorthand 现在清除 margin-left/right/top/bottom 四个 longhand no-op 标记，再根据四边最终值决定是否添加 shorthand 自身的 no-op marker；padding 对应清除自身四个 longhand 标记。margin/padding 两组彼此独立。
- 不改变 CSS 四边展开、声明顺序、实际边距数值、Canvas 测量、StaticLayout right indents 或 UTF-16/source-layout map。

## 回归

- 扩展 `boundedMarginPaddingShorthandExpandsAndPreservesDeclarationOrder`：先声明八个 margin/padding 零值 longhand，再分别应用非零 shorthand，断言旧 longhand no-op span 与 shorthand no-op marker 均不残留。
- 原有 shorthand reset、longhand 覆盖、左右缩进与非法输入 fail-closed 断言保留。

## 验证边界

- 源码与 instrumentation 回归源码已更新；未运行 Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/CI，未构建 APK。
- 不删除旧阅读器主体或 WebView fallback；未访问服务器、未修改原始 APK/原始数据、未修改 workflow。
