# 第二类专属编号 406｜段落阅读模式从原生 Canvas 位置恢复视口锚点

- 日期：2026-12-23；起始 main HEAD：`ded73188e6990559d8b2fe7691b669b7fcc12684`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。

## 根因与修复

- 实验段落阅读模式开启时，Activity 先将 Canvas reader 隐藏，再通过 `body.evaluateJavascript()` 查询 WebView 中第一个可见 `.reader-paragraph`。当 Canvas 已接管可见阅读位置时，WebView 是隐藏/过期的兼容页面，查询到的 paragraph ID 可能指向旧位置。
- 新增 `NativeReaderParagraphAnchor`，将 `LegadoPageReaderView.currentChapterPositionUtf16` 扣除标题布局长度，经当前章节 `LegadoPageSourceLayoutMap.layoutToSource()` 映射回原始正文 UTF-16，再匹配 `ReadAloudTextMap.paragraphs()` 的稳定 paragraph ID。
- `applyParagraphModePreference()` 在隐藏 Canvas 之前捕获原生锚点；有锚点时直接进入段落列表，不再读取隐藏 WebView DOM。仅当原生映射不可用时保留原有兼容查询路径。
- 新增纯 JVM 功能测试覆盖标题 offset/source-map 映射、空白行到后续段落的锚点选择、空章节不伪造位置；Activity source-contract 锁定 Canvas 优先于 WebView DOM 的实际调用顺序。

## 边界

- 本次继续消除段落模式对旧 WebView 当前视口的依赖，但不删除 WebView 本身。WebView 仍承载 CSS/混合正文/不支持高亮等未迁移能力。
- 固定上游 TextChapterLayout 的正文位置与本地 source-map UTF-16 坐标契约一致；不改书源正文数据、朗读文本规则、书签格式或段落 ID 格式。

## 验证状态

- 生产调用链与回归源码已补，静态审查完成；Gradle/JUnit/第一层 CI/API28/35/Android instrumentation NOT RUN。未构建 APK、未修改 workflow、未访问服务器。第二层八大类验收未启动。
- 状态：NATIVE-TO-PARAGRAPH VIEWPORT HANDOFF IMPLEMENTED IN SOURCE; TESTS ADDED; NOT EXECUTED; LEGACY READER RETIREMENT NOT COMPLETE.
