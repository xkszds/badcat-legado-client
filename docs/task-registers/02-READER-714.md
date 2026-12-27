# 第二类专属编号 714｜验证 MathML mspace 的实际换行语义贯穿 StaticLayout 与 Canvas

- 日期：2026-12-27；基线 main：966d6b5ac198220b8d97a5b4cd792dc5780fe568；承接任务713；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 缺口：任务712/713已验证 nobreak 的 WORD JOINER 控制字符、ReplacementSpan advance、source anchor 和 measured Canvas columns，但现有 producer instrumentation 使用宽行，仅证明 marker 存在及宽度正确；没有真正触发 StaticLayout 换行，因此没有证明 auto 仍可在 mspace 处断行、nobreak 确实阻止断行。
- 上游契约：固定上游 TextChapterLayout 以 Spanned/StaticLayout 负责正文行测量，再把 measured text columns 交给 Canvas；换行语义必须在真实 StaticLayout 输入上验证，而不能仅检查 parser 输出字符串。
- 回归：新增 Android producer instrumentation，按当前 TextPaint 的 a/b 字宽和 0.5em mspace 动态构造临界行宽；分别生产 linebreak="auto" 与 linebreak="nobreak"。断言 auto 在 StaticLayout 中产生至少两行，而 nobreak 将相邻 token 与 mspace 保持在同一行，并检查 WJ/ZWSP 对应 Canvas columns 仍存在。
- 生产范围：本任务未改生产逻辑；以真实测量链补齐任务712/713的关键行为证据。若设备执行结果暴露 Android API 级差异，再按 API28/35 的实际结果修正实现；本轮未执行测试，不宣称语义已通过设备验证。
- 边界：不改变 auto/nobreak 支持范围；newline/goodbreak/badbreak 仍 fail-closed。旧阅读器主体、必要兼容适配器和按需 WebView fallback 保留。
- 状态：固定上游源码、当前 parser、producer、TagHandler 和测试入口已静态审查；只增加 instrumentation 源码。未运行 Gradle/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。
- 下一条第二类专属编号：715。

---

