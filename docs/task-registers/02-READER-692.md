# 第二类专属编号 692｜将 HTML5 foreign-content 边界显式纳入 Canvas fail-closed 管线

- 日期：2026-12-27；基线 main：98e038c3453b8000e5a2b40da74ae78419c7460f；承接任务691；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 本轮迁移边界：旧阅读器仍承担的 inline SVG 与 MathML foreign-content 不得在 Canvas 中被 TagSoup 当普通 HTML 忽略后发布半截章节。LegadoPageHtmlSpannedParser.normalizeHtmlCss 现在通过 Jsoup HTML5 tree 识别活动 SVG/MathML root，并返回稳定 unsupported reason；template 内的惰性 SVG/MathML、注释/raw-text 中的伪标签不触发 fallback。
- 实际调用链：BookContent HTML → LegadoPageHtmlLayoutProducer.produce → LegadoPageHtmlSpannedParser.parseWithSourceMap → Parsed.unsupportedReason → producer incomplete → LegadoPageReaderLayoutCoordinator 不可发布 → SourceChapterActivity.scheduleNativePageLayout 恢复按需 LegacyReaderWebViewHost。没有静默丢弃 SVG path/MathML token 后仍显示不完整 Canvas。
- 已确认的原生覆盖：外部 SVG 图片资源（如 img src 指向 SVG 文件）沿现有 ImageProvider.cacheImage → ImageProvider.getImage → SvgUtils.createBitmap → Canvas image resolver 路径；此处不把外部 SVG 图片误判为 inline foreign-content。
- 回归源码：Android parser instrumentation 将 template 中 SVG/MathML 作为 inert fixture，新增活动 MathML 拒绝；现有 active inline SVG CSS fixture 改为断言 svg unsupported，同时继续检查普通 HTML CSS cascade 结果；新增外部 SVG `<img>` 仍保持 native image-column eligibility。测试源码已更新，未运行。
- 尚未声称完成的迁移：inline SVG 的原生 vector-to-Canvas layout、MathML 原生排版、DOM-only/JS-driven 页面语义、复杂 CSS cascade 仍需后续独立迁移；当前改动是将不支持 foreign-content 明确送入安全兼容路径，避免假成功。
- 验证边界：仅源码/测试契约静态审查；未运行 Gradle/Kotlin/Android instrumentation/API28/API35/CI/APK。未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。提交使用 [skip ci]。
- 下一条第二类专属编号：693。
