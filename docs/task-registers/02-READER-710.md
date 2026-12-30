# 第二类专属编号 710｜MathML mspace 垂直度量保留字体基准行高

- 日期：2026-12-27；基线 main：190004584e1aae7559d729817bf2cfb6377b978a；承接任务709；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游契约：固定上游 `TextChapterLayout` 通过 AndroidX `parseAsHtml` 生成 Spanned，再由 API28+ `StaticLayout.Builder`（旧 API 使用对应 StaticLayout 构造）测量行高；行高由测量结果驱动页面列布局。MathML 扩展必须服从 Android ReplacementSpan 对运行字体度量的合并契约，不可让空白盒覆盖普通文本的字体度量。
- 缺口与根因：任务709的 `MathMlSpaceSpan.getSize` 将传入的 FontMetricsInt ascent/descent/top/bottom 直接赋值为 mspace 自身尺寸，并把 leading 清零。ReplacementSpan 收到的 fm 可能已包含当前 TextPaint 的基准字体度量；小于字体本身的 mspace（例如 0.25em）因此会缩小行度量，造成同一行普通字形被压扁/裁切或行高异常。
- 修复：ascent 使用 `minOf(existing, -heightPx)`，descent 使用 `maxOf(existing, depthPx)`；top/bottom 仅在需要时向外扩展到 ascent/descent；不覆盖 leading。height/depth 仍按当前 textSize 计算，width advance、TagSoup opening callback、source UTF-16 mapping、StaticLayout/Canvas measured geometry 与非法尺寸 fail-closed 边界不变。
- 回归源码：parser instrumentation 对大尺寸 mspace 验证基准度量被扩展且 leading 保留；对 0.25em 小尺寸验证原 ascent/descent/top/bottom/leading 不被缩小。producer instrumentation 对比普通正文行与小尺寸 mspace 行高，锁定不得压缩。JVM contract 锁定 min/max 合并、top/bottom 扩展和 leading 不清零。
- 变更边界：仅修复 MathML mspace 行度量合并，不改变其他 Span、HTML CSS 或分页策略；旧阅读器主体与按需 WebView fallback 保留。
- 本轮仅完成源码与回归源码静态审查；未运行 Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：711。
