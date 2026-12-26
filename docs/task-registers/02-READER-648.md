# 第二类专属编号 648｜校准选区词典查询与 Markdown 图片功能的历史缺口

- 日期：2026-12-26；基线 main：260c8f1e41bd5a698e43430f5b2cf11b89f70247；承接任务 647；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 审查范围：任务592–600 的词典查询、多词典标签、HTML JS 回调、图片预览、Markwon Markdown/表格/Glide 图片与长按预览；对照当前 SourceChapterActivity 生产代码、Markwon 4.6.2 依赖及 pinned DictDialog/ViewExtensions。
- 发现：项目清单和索引仍保留任务592/593/594/595/598 当时的“尚未迁移”描述：多词典 TabLayout、HTML onclick、Glide 图片、Markwon Markdown/表格、图片长按均已由后续任务接通，依赖未声明的旧说明也已失效。
- 上游差异校准：固定 DictDialog 的 Markdown <md> 分支使用 TextView.setMarkdown 与 AsyncDrawableSpan 图片长按；ViewExtensions.setMarkdown 不创建 TextViewTagHandler。TextViewTagHandler 与 DictRule.buttonClick 只用于非 Markdown HTML。故 Markdown 自定义 button callback 不是 pinned 上游能力，不新增自定义 Markdown 按钮语法。
- 修订：将历史任务描述改为“当时缺口 + 后续任务闭环”，明确任务593多词典水平标签、594/595 HTML JS 按钮/图片回调、598 Markwon Markdown/表格/Glide 图片、600 Markdown 图片长按；校正 Markwon 4.6.2 已声明的依赖状态。
- 保留的真实差异：保留 Badcat 原生水平 TabLayout/AlertDialog，不复制 Legado ViewPager 内部 UI；功能链路对齐，不宣称逐像素相同。
- 修改范围：仅第二类索引、项目完成清单和 quick-start/任务记录；不改生产代码、依赖版本、书源规则、原始 APK/数据、CI workflow 或 WebView fallback。
- 验证：完成 GitHub 当前源码、固定上游和文档静态交叉核对；未运行 Gradle dependency resolution/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类或 APK 构建。提交使用 [skip ci]。
- 下一条第二类专属编号：649。