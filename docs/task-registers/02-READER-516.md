# 第二类专属编号 516｜HTML CSS 资源提取忽略注释与脚本文本

- 日期：2026-12-24；基线 main 29c83b4770db5eacc6d981e3623a8ba53ae6b181；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 必读依据：复核 AGENTS.md 第二类迁移路线、五大类边界、第二类索引、quick-start、Task515、Task418 退役审计，以及固定上游 HTML/章节呈现契约。
- 根因：LegadoPageExternalStylesheetResolver 用全局正则提取 <base>、<link>、<style>。HTML 注释、script 字符串及 raw-text 元素中的标签形文本会被误认成真实资源，可能选择伪 base URL、请求不存在/非正文 CSS，或让无关样式参与 native CSS 判定；orderedStylesheets 也会重复消费这些伪标签。
- 修复：新增有界 HTML resource tag scanner，按引号边界读取 opening tag，跳过 HTML comments、script/style 及 textarea/title 等 raw-text 内容，只收集真实 base/link/style；缺失注释结束符、未闭合资源 raw-text 或不完整 tag 继续 fail-closed。base href、stylesheet href、inline style 解析及最终文档顺序统一复用该扫描结果。
- 回归源码：新增 JVM 测试覆盖注释内 base/link/style、script 字符串内标签文本、真实资源保留及 ordered stylesheet 仅返回真实文档资源。
- 上游/迁移边界：不改变 Legado CSS 声明、selector、media、请求上下文或分页模型；只修正 Badcat 外部 CSS 资源发现时的 HTML token 边界。减少伪资源导致的错误请求/fallback，不代表 CSS/HTML 全量等价。
- 验证边界：仅静态复核实现与回归源码；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 [skip ci]；WebView fallback 保留，不修改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 517。
