# 第二类专属编号 652｜将固定上游 JavaScript 格式化接入替换规则编辑器

- 日期：2026-12-26；基线 main：`d8d241503a195789389bb1c81ba2462841e1ac57`；承接任务 651；固定 Legado 上游：LegadoTeam/legado@`330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游依据：固定版本 `ReplaceEditActivity` 的全屏编辑实际调用 `CodeEditActivity`；`CodeEditViewModel.formatCode` 对 JavaScript 使用随 APK 打包的 `scripts/beautify.min.js`，通过 js-beautify 格式化，并对完整 `{{...}}` 规则表达式保留双花括号包装。
- 缺口：任务 650/651 已迁入 Sora TextMate、运行时成员补全、查找/替换、全选、撤销/重做，但替换内容编辑仍缺少上游始终提供的“格式化”操作；匹配表达式是正则而非 JavaScript，不应错误开放脚本格式化。
- 修复：迁入固定上游 js-beautify 资产及 MIT 许可证；新增离线 formatter，将输入以 Base64 传入本地生成文档，CSP 禁止网络、图片、字体、媒体、frame、object、base URL 与 form 请求；仅替换内容的 Sora 编辑器显示格式化动作，匹配正则和 safe textarea/EditText fallback 不显示。完整 `{{...}}` 表达式只格式化内部并保留 wrapper；空表达式不调用 formatter。
- 生命周期与竞态：格式化作为 Activity lifecycleScope 子任务；Dialog dismiss 取消任务，BackstageWebView 收到协程取消后释放 pooled WebView；格式化结果回写前校验 Dialog 仍存活且编辑文本未被用户修改，避免迟到结果覆盖新输入。
- 实际调用链：ReplaceRuleActivity/SourceBookActivity → ReplaceRuleEditorActivity → replacementInput 全屏 Sora → 格式化按钮 → ReplaceRuleCodeFormatter → 本地 js-beautify → Sora Content → 原字段 TextWatcher → ReplaceRulePreview → catalog.upsert。
- 回归源码：新增 `ReplaceRuleCodeFormatterTest` 覆盖规则表达式包装/空表达式/普通文本边界、离线资产与 CSP，并锁定 Activity 真实入口只对替换内容开放格式化、取消和迟到结果门禁。
- 验证：仅完成源码与固定上游静态对照；Gradle/依赖解析/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类/APK 均 NOT RUN。未修改 workflow、未访问服务器、未操作原始 APK/数据；提交使用 [skip ci]。
- 下一条第二类专属编号：653。
