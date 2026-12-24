# 第二类专属编号 525｜HTML 属性值完整解码字符引用

- 日期：2026-12-24；基线 main `2fb2524242619ea01915628f2f6024a36e5f5347`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读依据：第二类迁移路线、五大类边界、Task524/523/418、外部 stylesheet resolver 生产调用链，以及项目现有 Jsoup 1.23.2 依赖。已核对 Jsoup 1.23.2 的 `Parser.unescapeEntities(String, boolean)` API。
- 根因：旧 `decodeHtmlAttribute()` 只手工替换 amp/quot/apos/lt/gt 五种写法，漏掉十进制/十六进制数字引用及其它命名引用；且它只用于 href/base，rel/media 属性未解码。浏览器会在 HTML 属性解析阶段解码字符引用，因此实体编码的 rel token、media 条件、base URL 和 stylesheet href 可能与旧 WebView 实际文档语义不一致。
- 修复：统一 HTML 属性 tokenizer 在读取首个属性值时调用现有 Jsoup `Parser.unescapeEntities(value, true)`，按 attribute context 解码完整 HTML 命名/数字字符引用；href/base 不再进行第二次局部替换，删除不完整的五实体 decoder。未新增依赖，复用 app 已固定的 Jsoup 1.23.2。
- 实际调用链：`parseAttributes()` 是 base href、stylesheet href、rel token、link/style media 和 disabled 判断的唯一属性入口；所有下游消费者现在拿到同一份已解码属性值，CSS 请求与 ordered stylesheet 顺序一致。
- 回归源码：新增 JVM 回归覆盖十六进制数字 href、命名 `&sol;`、数字编码 rel token、编码空格形成 alternate token，以及数字编码 base URL。
- 迁移边界：只补齐 HTML 资源属性字符引用解码，不代表 CSS/HTML 全量等价；AdMark/DOM injection、特殊资源与真实书源/API28/35 验收仍未闭合，WebView fallback 保留。
- 状态：生产代码与 JVM 回归源码已修改；Jsoup API 在 1.23.2 上游源码已核对；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；使用 `[skip ci]`，不改 workflow、不访问服务器、不操作原始 APK/数据。下一条第二类专属编号 526。

