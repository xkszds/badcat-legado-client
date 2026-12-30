# 第二类专属编号 734｜迁移旧阅读器长按单词/整段选择偏好

- 日期：2026-12-28；基于 main `68fff91118c925eea6b1c09cb0d45527cab0d344`；承接任务733；固定 Legado 上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：固定上游 `ReadView.onLongPress` 默认以 `BreakIterator.getWordInstance()` 选中当前段落中的单词；`AppConfig.longPressSelectParagraph` 可切换为选中当前可见段落，`AppConfig.textSelectAble` 可禁用文本选择。Canvas 原实现只选中命中的一个测量列，且未读取这两个既有偏好。
- 迁移：将触摸命中解析为 page/line/typed-column 三元组；新增纯选择策略，按当前 page 的 `isParagraphEnd` 确定段落边界。默认用 BreakIterator 选中命中 UTF-16 位置所在词；整段模式按首/尾有效文本列定位并跳过前导空白缩进。图片长按仍优先处理，即使禁用文本选择也不影响图片操作。
- 配置：在 AppConfig 接通已有 PreferKey；选择能力默认启用，整段长按默认关闭，与固定上游默认值一致。
- 交互收口：每次新长按先清理旧选区、句柄与 UTF-16 锚点；禁用文字选择、空白区和图片长按均不会在抬手时重放上一轮选区菜单。
- 回归源码：覆盖跨行单词、整段边界/缩进、相邻段落隔离、无效位置与空白段；ReaderView contract 锁定 Activity 生产触摸调用链及配置读取顺序。
- 验证边界：未运行测试/Gradle/Instrumentation/API28/API35/CI/构建/APK；仅静态检查提交内容。未访问服务器、未修改原始 APK/原始数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：735。

---

