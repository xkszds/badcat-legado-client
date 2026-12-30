# 第二类专属编号 518｜HTML template 惰性内容不参与文档 CSS 资源扫描

- 日期：2026-12-24；基线 main `09da09d723dd1037fc23ccda7765b2c113a025c1`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：`AGENTS.md` 第二类迁移路线、`docs/PROJECT-TASK-CATEGORIES.md`、`02-READER-INDEX.md`、quick-start、Task517、Task418 退役审计、固定上游 pin 与 `LegadoPageExternalStylesheetResolver`。
- 根因：HTML `template` 元素的内容保存在惰性 template contents 中，不作为当前文档树的活动节点；其中的 `base`、stylesheet `link` 和 `style` 不应参与当前文档的 base URL 选择、CSS 请求或样式顺序。Task516/517 scanner 未跟踪 template 边界，会把嵌套模板里的资源标记误认为活动文档资源。
- 修复：scanner 增加 HTML template nesting depth；模板内部不收集 base/link/style，嵌套 template 正确计数；仍沿用 comment/raw-text 跳过逻辑，避免 script/style 等内容里的伪 closing template 提前结束模板范围。模板外资源扫描保持原顺序。
- 回归源码：新增 JVM 测试覆盖外层与嵌套模板的伪 base/link/style 全部忽略，以及模板后的真实 base、inline style、stylesheet link 仍被提取并保持文档顺序。
- 上游/迁移边界：仅修复活动文档资源发现的惰性 DOM 边界；不改变 Legado CSS 语义、selector、media、请求上下文或分页模型，不代表完整 HTML/CSS 等价。
- 验证边界：仅静态源码与回归源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；WebView fallback 保留，不修改 workflow、不访问服务器、不操作原始 APK/数据。
