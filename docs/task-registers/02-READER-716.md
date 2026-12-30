# 第二类专属编号 716｜将完整 HTML ButtonSpan 映射为单一 Canvas 操作列

- 日期：2026-12-27；基线 main：3b205a800079d4a9cec200fd473e5830b10e476c；承接任务715；固定 Legado 上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：HTML TagHandler 将 button 的完整可见 label 替换为一个跨越整段 label 的 ButtonSpan : ReplacementSpan，但 producer 的逐列循环每次只前进一个 Unicode code point；同一个 ButtonSpan 因而被重复识别，逐字符生成多个 LegadoPageButtonColumn，每个都带完整 label/action，导致一个原生按钮被拆成多个重叠/窄点击目标。原 producer instrumentation 只断言存在任意按钮列，未锁定数量。
- 修复：producer 在 cluster 分组前识别 ButtonSpan，读取真实 span start/end；仅当 span 从当前 index 开始、结束大于当前 index 且不越过当前 StaticLayout 行尾时，才将 next 扩展到完整 span end。无效/跨行 span 进入既有 incomplete/fallback，避免静默丢失或重复分发。随后按完整 ReplacementSpan 几何生成单个按钮列，保持按钮 label/action、章节 UTF-16 位置和既有 Canvas/触摸/无障碍回调不变。
- 真实调用链：HTML button label/action → TagHandler 收集按钮内容并创建单个 ButtonSpan → StaticLayout 测量完整 ReplacementSpan advance → HTML producer 读取 span range 与完整首尾 horizontal → 一个 LegadoPageButtonColumn → ReaderView drawButton / physical tap / accessibility dispatch → Activity button action callback。
- 回归源码：新增 Android producer instrumentation，使用多字中文 label 断言每个 ButtonSpan 只生成一个按钮列、label/action 完整、命中框有实际宽度、章节 UTF-16 next position 不变；新增 JVM contract 锁定 span range 检查、完整 span end 消费和单列分支。
- 边界：仅修复 ButtonSpan 从整段 ReplacementSpan 到 Canvas 操作列的投影；不改变按钮脚本语法、HTML 文本/source map、StaticLayout 测量或按钮回调 owner。旧阅读器主体、必要兼容适配器和按需 WebView fallback 保留。
- 状态：生产代码、Android instrumentation、JVM contract、第二类索引、quick-start 和完成清单代码进度日志已同步；完成静态调用链复查。Gradle/JUnit/Android instrumentation/API28/API35/第一层 CI/第二层八大类/APK 未运行；未修改 workflow、未启动/取消 CI、未访问服务器、未操作原始 APK/原始数据。未将验证结论写入总清单。
- 下一条第二类专属编号：717。

---

