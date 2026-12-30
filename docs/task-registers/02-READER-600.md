# 第二类专属编号 600｜补齐词典 Markdown 图片长按预览

- 日期：2026-12-26；基线 main：f27b77c756ac7ced3952aff6fa141d4652ac0407；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 上游依据：固定 DictDialog 在 Markwon Markdown 结果上设置 imgOnLongClickListener，并以 PhotoDialog(source) 打开大图；Markwon 4.6.2 的图片 span 为 AsyncDrawableSpan，其 drawable.destination 保存原始图片 URL。
- 实现：增加 AsyncDrawableSpan 命中测试，将 Markdown 图片长按坐标转换为 TextView layout offset，读取 span.drawable.destination 后交给现有 PhotoDialog；普通 HTML ImageSpan 仍单击预览；无图片时不吞掉 TextView 的默认文本选择/链接手势。Markdown 结果关闭 TextClassifier 自动分类，贴近上游。
- 真实调用链：Markwon GlideImagesPlugin → AsyncDrawableSpan → MotionEvent long-press hit-test → PhotoDialog；HTML ImageGetter → ImageSpan click → PhotoDialog。
- 回归源码：扩展 SourceChapterReadAloudHostContractTest，锁定 AsyncDrawableSpan、destination、GestureDetector、PhotoDialog 和 TextClassifier.NO_OP。
- 边界：不更改 Markwon 4.6.2 依赖、不改词典规则执行。固定上游 Markdown 分支的 setMarkdown 只处理 AsyncDrawableSpan 图片长按，没有安装 TextViewTagHandler 或调用 DictRule.buttonClick；自定义 button/image onclick 回调仅存在于非 Markdown HTML 分支。因此 Markdown 自定义按钮回调不是上游待迁移能力，不新增本地私有语法。HTML button/a/img onclick 已由 task594 迁移。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle dependency resolution/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 下一条第二类专属编号：601。
