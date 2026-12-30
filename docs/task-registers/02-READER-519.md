# 第二类专属编号 519｜忽略 noscript raw-text 中的伪 CSS 资源

- 日期：2026-12-24；基线 main `59451b30beeafcdcc3d727cdd311d782ad6f0f79`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：AGENTS.md 第二类迁移路线、五大类边界、第二类索引、quick-start、Task518、Task418 退役审计、固定上游 pin，以及 WebView/章节 CSS 资源扫描实际调用链。
- 根因：Task516–518 的 HTML resource scanner 已跳过 script/style/textarea/title/xmp/iframe/noembed/noframes 等 raw-text 元素，但漏掉 noscript。项目 WebView 池启用 JavaScript；在 scripting-enabled HTML tokenizer 模式下，noscript 内容按 raw text 处理。其内部看似真实的 base/link/style 不应被 scanner 当成当前文档资源。
- 修复：将 noscript 纳入与其他 raw-text 元素相同的结束标签扫描与跳过分支；不解析其中的 base/link/style，也不把其中 style 内容注入原生 CSS 顺序。
- 回归源码：新增 JVM 测试覆盖 noscript 内伪 base/link/style 全部忽略，以及其后的真实 base、inline style、stylesheet link 仍被提取并保持顺序。
- 上游/迁移边界：本修复依据 HTML scripting-enabled tokenizer 语义与项目 WebView JavaScript enabled 实际设置；仅收窄错误资源识别，不宣称完整 HTML/CSS 等价，不改变 Legado CSS selector/media/请求契约。
- 验证边界：仅静态源码与回归源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；WebView fallback 保留，不修改 workflow、不访问服务器、不操作原始 APK/数据。
