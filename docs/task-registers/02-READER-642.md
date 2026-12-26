# 第二类专属编号 642｜支持零宽 CSS 装饰列参与连续 run 合并

- 日期：2026-12-26
- 基线 main：`365807e9cc93ecc3bc69fb8b9212e131741b618f`
- 固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`
- 承接任务：641
- 归属：第二类（原生阅读器 Canvas / HTML CSS 绘制）

## 根因

任务641将逻辑未装饰列作为 run barrier 后，继续核对模型发现 `LegadoPageHtmlColumn` 采用共享 `requireValidColumnRange`，该校验允许 `endPx == startPx`。零 advance 的 HTML code point 若本身带有 CSS decoration，ReaderView 会把它作为 decorated segment 传入；任务640/641的 Segment 构造器却要求严格正宽度，可能在真实绘制时抛出 IllegalArgumentException。零宽装饰列属于逻辑装饰文本的一部分，不能当作未装饰 barrier，也不应触发崩溃。

## 修复

- Segment 几何范围校验改为允许有限、非负宽度（`endPx >= startPx`），与 measured HTML column 的有效范围契约一致。
- 零宽 decorated segment 保留在线型 run 的逻辑序列中；当其前后装饰元数据一致时可作为连续 run 的零 advance 中间列，不单独重置 dotted/dashed/wavy phase。
- 零宽 decorated segment 若颜色、线型、粗细或 underline/strike/overline 基线不同，仍按既有元数据边界切断 run。
- 任务641的 `breakBefore` 语义不变：零宽**未装饰**列仍明确切断 run；零宽**有装饰**列则保留在 run 中。
- 不改变 Canvas 正文绘制、StaticLayout 测量、分页、UTF-16 source map、触摸范围和旧 WebView fallback。

## 生产调用链

Spanned parser → measured HTML columns（允许零宽）→ ReaderView 识别有效 decoration marker → Segment（允许零宽）→ CssDecorationRuns.merge → Canvas painter。

## 回归源码

- `zeroAdvanceDecoratedColumnPreservesContinuousRun`：零宽同样式 decorated column 可连接前后同样式段。
- `zeroAdvanceDecoratedColumnStillSeparatesDifferentDecorationMetadata`：零宽 decorated column 的不同线型仍形成独立边界。
- `LegadoPageReaderViewContractTest` 锁定生产 helper 接受零宽 segment 的范围契约。

## 验证边界

本轮不运行 Gradle/Kotlin 编译、JVM JUnit、Android instrumentation、API 28/35、第一层 CI、第二层八大类验收或 APK 构建；不修改 workflow、不访问服务器、不操作原始 APK/原始数据。仅源码/文档静态核查，提交使用 `[skip ci]`。

- 下一条第二类专属编号：643。
