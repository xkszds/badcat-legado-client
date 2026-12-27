# 第二类专属编号 711｜MathML mspace 按字体 x-height 解析 ex 长度

- 日期：2026-12-27；基线 main：3c25ca921b5647b32b0ea4689e3d38e430954dcb；承接任务710；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游契约：固定上游 \`TextChapterLayout\` 将 HTML 转为 Spanned，使用当前正文 TextPaint 交给 StaticLayout 测量，再按 measured line/column geometry 创建 Canvas 文本列。MathML 4 length-valued attributes 包含 em/ex；ex 是依赖当前字体的 x-height，不可用固定 0.5em 代替。
- 缺口：任务707–710的 MathMlSpaceMetrics 只保留 em 浮点值，合法 \`0.5ex\` / \`2ex\` 无法进入 native MathML subset，导致整段公式回退 WebView。若将 ex 简化为常数比例，会在不同字体、字重/字形设计及字号下产生错误间距。
- 修复：引入 \`MathMlSpaceDimension(em, ex)\`，mspace width/height/depth 共用有界长度解析，保留原有命名 mathspace、em 与 legacy mu；新增 ex 单位。MathMlSpaceSpan 按当前传入的 Paint/TextPaint 对小写 \`x\` 执行 \`getTextBounds\`，以 glyph bounds 高度作为该字体本次 run 的 x-height；若字体没有可测 x 墨迹则按 CSS ex fallback 取 0.5em。尺寸仍限制在0..16个对应单位，非法/未知单位继续 fail-closed。ex 计算后的 width advance 和 baseline height/depth 仍经既有 ReplacementSpan → StaticLayout → measured Canvas column 路径。
- 回归源码：parser instrumentation 验证 0.5ex width、2ex height、0.5ex depth 均按当前 TextPaint x-height 解析；producer instrumentation 验证实际 Canvas 列宽与 x-height 对应并使行几何扩展；JVM contract 锁定维度模型、glyph-bounds 解析和 MathMlSpaceSpan 生产接线。
- 变更边界：仅扩展受限 mspace 的 ex 长度单位，不增加其他 MathML 元素/二维布局能力，不改变源 UTF-16 映射、TagSoup opening callback、mspace baseline metric merge、CSS 与分页策略。旧阅读器主体及按需 WebView fallback 保留。
- 本轮仅完成源码和回归源码静态审查；未运行 Gradle/Kotlin/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：712。