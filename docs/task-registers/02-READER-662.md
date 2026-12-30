# 第二类专属编号 662｜将 em 单位 CSS text-shadow 接入原生 Canvas

- 日期：2026-12-26；基线 main：`a59069f457171429d9bcd6e269ed8646b9a30b89`；承接任务 661。
- 缺口：任务656已支持单层 text-shadow 的 px/pt 与 currentColor，但常见的 em 偏移/模糊值仍触发 WebView fallback；模型只有绝对 px 字段，无法在不同字号的继承文本列上解析相对长度。
- 修复：`LegadoPageCssTextShadow` 增加 dxEm/dyEm/blurEm，并提供 `resolve(textSizePx)`；parser 对每个 shadow 长度分别保留 px/pt 或 em，限制 em 比例和 blur 非负；native CSS gate 同步允许 bounded em。Canvas ReaderView 在最终 TextPaint.textSize/color 确定后解析相对长度并设置 shadow；Spanned CharacterStyle 路径也使用相同 resolve 逻辑。
- 继承语义：text-shadow 的 em 保持相对值，继承到不同字号子元素时按该 text run 的字号解析；currentColor 继续按当前元素的 color 解析（任务658已按 CSS Color 4 锁定）。
- 调用链：CSS profile / inline style → ReaderCssDocument native gate → parseCssTextShadow → LegadoPageCssTextShadow(px+em) → measured HTML column → ReaderView TextPaint.resolve(textSize) → setShadowLayer → Canvas。
- 回归：ReaderCssDocumentTest 覆盖 em 接受/rem 拒绝；Spanned parser test 覆盖混合 em/px 与 resolve 数值；layout producer test 覆盖父级 em shadow 继承到 20px/40px 文本列时分别解析；ReaderView contract 锁定实际 resolve 后绘制。
- 文档：更新 reader-css-customization.md，明确单层 shadow 支持单位与多层/复杂语法 fallback 边界。
- 验证：仅源码静态核对；Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/CI/APK NOT RUN。未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号：663。
