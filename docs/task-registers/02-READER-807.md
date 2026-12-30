# 第二类专属编号 807｜删除旧 DOM 朗读高亮适配器

- 日期：2026-12-28；基于 main `e97c1385695030e7eaf3c0f903104b8066f29c1c`；承接任务806；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 清理范围

- 任务806已经关闭阅读正文 WebView 的创建/加载入口。旧 DOM 朗读高亮分支仍留在 Activity，并依赖 `LegacyReaderDomReadAloudAdapter`、WebView host 的 JavaScript evaluator；该分支已没有可用的正文 renderer owner。
- 删除 Activity 中旧 adapter 的 import、字段、host 初始化赋值与 DOM highlight/clear 分支。朗读位置只在 Canvas 原生阅读器活跃且布局/source map 可用时投影到 `LegadoPageReaderView.setReadAloudPosition`；Canvas 未就绪或章节不可用时不再执行 DOM 脚本。
- 删除 `LegacyReaderDomReadAloudAdapter.kt` 及仅覆盖该 adapter 脚本生成/调用的 `LegacyReaderDomReadAloudAdapterTest.kt`。新增 Activity contract，锁定 native Canvas 是唯一朗读高亮 owner，并禁止重新引入 DOM evaluator 分支。
- 清除 `ensureLegacyReaderDocumentLoaded` 上方与当前拒绝逻辑相矛盾的旧兼容文档物化注释。

## 边界与剩余清理

- 未删除共享的 Legado TTS 会话、段落/章节朗读服务、Canvas 朗读位置映射、原生高亮绘制及用户朗读控制。
- 本任务不删除 `LegacyReaderWebViewHost`、`LegacyReaderDocumentAdapter`、`LegacyReaderDomViewportAdapter`、`LegacyReaderPageFinishedRestoreAdapter`、`LegacyReaderPositionMigration`、`LegacyReaderDomAnchorState`、`LegacyReaderDomAnchorScripts` 或 `ReaderCssDocument`。它们仍与 SourceChapterActivity 的 DOM 书签/视口状态、旧进度迁移、链接/查找/滚动处理及其它未拆除的代码存在引用；需按真实调用链继续拆除，不能在本任务中孤立删文件造成编译断链。ReaderCssDocument 还承载原生 CSS profile/parser 投影，不能整体删除。
- 旧 Activity 内仍有旧 WebView 字段/方法和若干不可达 fallback 状态分支；任务807只完成 DOM 朗读适配器这一独立清理切片，不宣称旧阅读器主体全部物理删除。

## 静态复核与验证边界

- 静态检查确认 Activity 不再引用 `LegacyReaderDomReadAloudAdapter`；旧 adapter 与专属测试从树中删除；新增 contract 对 Canvas-only 朗读高亮路径建立源码约束。
- Gradle/Kotlin compile/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK 均 NOT RUN。未修改 workflow，未启动/取消 CI，未访问服务器，未修改原始 APK/原始本地数据。
- 下一条第二类专属编号：808。
