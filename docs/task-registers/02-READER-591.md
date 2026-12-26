# 第二类专属编号 591｜修复选区书签锚点与阅读进度编译回归

- 日期：2026-12-26；基线 main：`e37a98d4e60ada7872be33cfb9a3ab7e24fee25f`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 590。
- 根因一：选区 layout offset 变量误进入 `updateReaderProgress()`，该函数没有 selection 参数，造成 Kotlin 未解析引用，破坏阅读器编译。
- 根因二：选区书签虽使用 `sourcePositionForSelectionLayout`，但映射失败时 Elvis 回退到当前阅读位置；同时仍保存当前视口 paragraph/offset 与当前页索引，打开书签可能跳离选区。
- 修复：普通阅读进度恢复为只使用 Canvas 当前可见位置。选区书签要求有效 sourceLayoutMap；按 selection layout 坐标确定所属 measured page；映射不可用时仅在选区页索引有效时保存页回退，否则拒绝保存，不借用当前页/当前视口。选区书签不保存当前 viewport anchor/offset；普通当前位置书签保持原有视口恢复。空 excerpt 清理旧值，状态提示区分两种书签。
- 回归源码：修正 `SourceBookActivityNativeBookmarkContractTest` 的 Kotlin 字符串插值问题，增加 selection mapping/page/viewport 分流与进度更新不引用 selection 变量断言；更新 `SourceChapterReadAloudHostContractTest`，同步完整 selection callback 与扩展菜单，防止旧测试断言继续引用旧接口。
- 固定上游边界：沿用 pinned `ReadView` UTF-16 selection、`TextPage.chapterPosition` 与 `LegadoPageReaderProgress` source-map 契约；不改 TTS service、分页/绘制、书签 key 格式、精确高亮数据或旧 WebView fallback。
- 状态：生产源码、回归源码和文档同步；仅静态源码审查。Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类未运行，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：592。
