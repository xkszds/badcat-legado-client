# 2026-12-30｜第五类小说 PPRule 当前状态

- 当前范围：只推进小说净化；漫画和视频暂不接入。两条小说链路保持独立：Badcat 网页搜索/WAP 点击进入后的 Host PPRule 详情、目录、正文处理；Legado 书源链按其自身请求/JS 生命周期处理可验证的原始响应。
- 离线规则资产：原版 `trans.proto` 的 Brotli 资源已入库并由 AssetManager 加载；有界解码、SHA-256 校验和 1,583 个唯一 Host 目录已接入。小说 dataType=0 的详情名/作者、目录 listRule 与正文 contentRule 已接入普通 Legado 原始 HTML 调用点。
- WAP 小说链：已接入 Host 精确匹配、详情/目录静态规则、正文静态 fragment、图片/安全链接/页内锚点到 Canvas 的结构化映射、相邻目录章节原生请求和请求凭据隔离。
- 本次第五类编号18：普通 Legado PPRule 正文保留已验证的安全 HTTP(S) 链接及 id/name 文档锚点；`SourceChapterContentService` 通过 UTF-16 marker 映射穿过 `ContentProcessor` 后恢复 link/document/image anchors，marker 不完整则对应锚点 fail closed。只有 PPRule 命中结果使用 anchor-preserving formatter，普通 Legado formatter 不变；PPRule 片段跳过通用 HTML entity unescape。
- 原版小说语义边界：DEX 证据表明小说 listRule/contentRule 执行当前响应的静态 pageRule；未发现小说 nextPageRule/pageJs/pageJsForSingleHtml 消费者。不要将漫画脚本或未来扩展冒充原版小说兼容。
- JS 书源边界：`JsSourceBook.getContentAwait()` 返回任意字符串，没有可通用依赖的原始 HTML/最终 URL/请求上下文契约；暂不对纯文本做 XPath，也不额外发请求。后续需先设计并验证类型化 raw-response handoff。
- 验证：本次回归源码 NOT RUN；未执行 Gradle/JUnit/Instrumentation/API28/API35/CI/APK/设备验收。未访问停用服务器、未修改原版 APK/DEX/原始数据或 workflow。
- 下一条第五类专属编号：19。
