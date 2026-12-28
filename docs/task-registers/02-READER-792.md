# 第二类专属编号 792｜迁移 ruby-position:over 与 ruby-align:center 默认样式到 Canvas

- 日期：2026-12-28；基线 main：`e18ba92f41fe89602d17fa0d851d9c21bcf0c217`；承接任务 791；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：任务 791 已让简单单注音 ruby 进入原生 Canvas，但只要 ruby/rb/rt/rp 节点带有 style 属性，或 stylesheet selector 命中 ruby 相关节点，就统一回退 WebView；其中明确声明的 `ruby-position:over` 与 `ruby-align:center` 与现有 RubySpan 的“注音置顶、居中”绘制完全一致，不需要新增布局几何。
- 实现：CSS profile/native projection、inline style 与 stylesheet parser 仅放行这两个精确值；简单 ruby 子树仅允许这些声明作为 style 属性；ruby 相关/通配/位置伪类 selector 只有在声明全部属于这两个默认样式时才允许通过。RubySpan 保持原有注音上置、居中绘制和行高测量；source UTF-16 与 sourceLayoutMap 不变。
- fail-closed：`ruby-position:under/inter-character`、`ruby-align:start/space-around/space-between`、继承值、其它 ruby 子树属性/样式、复杂 ruby 结构与不受支持的 selector 继续走 WebView。
- 回归源码：JVM CSS projection 覆盖允许值和拒绝值；Android parser instrumentation 覆盖 inline style、stylesheet、RubySpan/no-op marker、source map 和非默认值 fallback。
- 验证：仅静态源码审查；Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类 NOT RUN，未构建 APK。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：793。
