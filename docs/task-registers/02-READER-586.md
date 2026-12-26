# 第二类专属编号 586｜迁移 Canvas 选中文字朗读、浏览器搜索与外部文本处理

- 日期：2026-12-26；基线 main：`95c4a460c3e5d51a0e9c98b18adde62515d263cf`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 585。
- 必读范围：已核对 `AGENTS.md`、五大类权威边界、quick-start、第二类索引/585、第三类索引/511 与 CI 摘要；上游固定 `ReadView.kt` 的选区释放后 `showTextActionMenu()`，`TextSelectMenuConfig.kt` / `TextSelectMenuItem.kt` 的选项语义，以及 `ReadBookActivity.onMenuItemSelected` 的 aloud/search/share 等动作。第三类仅作为引擎/数据依赖边界，不在本任务改第三类代码。
- 缺口：任务585已将复制/本书内搜索/分享接入 Canvas 选区；Legado 上游还提供选中文字朗读、浏览器搜索和外部 ProcessText/词典工具入口，本地 Activity 尚未接线。
- 实现：菜单新增“朗读选中文字”“浏览器搜索”“词典/其他应用处理”。朗读复用仓库既有 pinned `io.legado.app.help.TTS`，不另建第二套 TTS engine；浏览器先发 `ACTION_WEB_SEARCH`，无处理器时回退到编码后的 HTTPS 搜索 URL；词典/外部工具使用标准 `ACTION_PROCESS_TEXT`、只读文本 payload 与系统 chooser，未安装处理器时给出明确状态提示。
- 生命周期：选区朗读 TTS 由 SourceChapterActivity 持有，Activity 销毁时 stop + clearTts 并清空引用；外部 intent 均先检查 resolver/handler，异常回传阅读状态栏，不吞掉失败。
- 实际调用链：Canvas selection callback → `showNativeTextSelectionActions` → `speakSelectedText` → pinned `TTS.speak`；或 `searchSelectedTextInBrowser` → Android web-search/browser resolver；或 `processSelectedText` → ACTION_PROCESS_TEXT handler chooser。原有 copy/search/share 路径保持。
- 回归源码：扩展 `SourceChapterReadAloudHostContractTest`，锁定新菜单动作、TTS 复用、Activity teardown、浏览器搜索 resolver/fallback 和 ProcessText read-only payload/handler 查询。
- 后续闭环：TextSelectMenuConfig bar/more 排序与菜单配置已接入；选区书签由任务587接入，摘录/备注双字段编辑由任务613补齐，高亮编辑/全书管理由任务601–609补齐。ReplaceEditActivity 的原生表单与全屏长文本编辑由任务610/612迁入；尚未复制 Sora CodeEditor 的语法高亮、补全等高级编辑体验。保留 Badcat 原生 UI，不宣称上游整套编辑器逐像素等价。
- 状态：生产调用链与回归源码静态复核；未运行 Gradle/Kotlin 编译/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类，未构建 APK。未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 下一条第二类专属编号：587。
