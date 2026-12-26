# 第二类专属编号 643｜零宽装饰列只维持连续性，不生成可见零长度装饰线

- 日期：2026-12-26
- 基线 main：`992e89a9ae614fac18be59ec709c5e9ff67e787d`
- 固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`
- 承接任务：642
- 归属：第二类（原生阅读器 Canvas / HTML CSS 绘制）

## 根因

任务642正确允许 measured HTML model 合法的零 advance decorated column 进入 Segment，以便它位于前后同样式字符之间时不重置 dotted/dashed/wavy pattern。但 run builder 的 flush 无条件把当前 Segment 的 min(startPx)/max(endPx) 发布为 Run。若一段只有一个或多个零宽装饰列（例如零宽组合字符/格式字符），最终会生成 `startPx == endPx` 的可绘制 Run。Canvas dotted painter 使用 round stroke cap，零长度线可能形成孤立圆点；其他线型也不应把没有水平覆盖范围的字符画成独立 CSS 装饰。

## 修复

- 保留 Segment 对零宽列的接受能力，以及零宽列对逻辑连续性、方向和 paint metadata 边界的参与。
- `flush()` 先计算 run 的几何包围范围，仅当 `endPx > startPx` 时才发布可绘制 Run。
- 零宽列夹在正宽、同样式 decorated segments 中时仍与两侧合并，保持 pattern 连续。
- 零宽列自身具有不同颜色/线型/粗细/基线时仍切断前后 run；但纯零宽组不会生成独立可见 run。
- 不改变 ReaderView 的列顺序、breakBefore barrier、文本绘制、StaticLayout、分页、UTF-16 source map 或旧 WebView fallback。

## 生产调用链

Spanned parser → measured HTML columns（允许零宽）→ ReaderView 生成 Segment/barrier → `LegadoPageCssDecorationRuns.merge` → `flush()` 过滤零水平跨度 → Canvas painter。

## 回归源码

- `zeroAdvanceDecoratedColumnPreservesContinuousRun`：零宽同样式列夹在两侧时仍保持一个连续正宽 run。
- `zeroAdvanceDecoratedColumnStillSeparatesDifferentDecorationMetadata`：零宽元数据差异仍切断两侧 run，但不产生零长度第三 run。
- `zeroAdvanceOnlyDecoratedColumnDoesNotCreateVisibleRun`：纯零宽装饰列不返回可绘制 run。
- `LegadoPageReaderViewContractTest` 锁定生产 helper 在 flush 时只发布正水平跨度。

## 验证边界

本轮只进行代码与文档修改及静态源码核对；不运行 Gradle/Kotlin 编译、JVM JUnit、Android instrumentation、API 28/35、第一层 CI、第二层八大类验收或 APK 构建。不修改 workflow、不访问服务器、不操作原始 APK/原始数据；提交使用 `[skip ci]`。

- 下一条第二类专属编号：644。
