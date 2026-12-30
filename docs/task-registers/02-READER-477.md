# 第二类专属编号 477｜TalkBack 虚拟节点 ID 保留完整章节坐标

- 日期：2026-12-24；基线 main `1307a81980b769e8ace6569f0c2ed0653ce3e03b`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task472 的 virtual ID 使用 `sortPositionUtf16.and(0x00ffffff)`，只保留低 24 位。章节坐标达到 16,777,216 后会与较早坐标别名；`usedIds` 的线性探测只针对当前可见节点，碰撞双方进出 viewport 时，分配给同一节点的 ID 可能变化。
- 修复：新增 `LegadoPageAccessibilityVirtualId`，将有效非负 UTF-16 章节坐标映射为 `position + 1`。由于源坐标为 Int 且最大有效索引小于 Int.MAX_VALUE，该映射在整个有效范围内一一对应，正数 ID 不会与 View.NO_ID 冲突。移除可见集合 `usedIds` 探测；不同坐标的虚拟节点身份不再依赖可见集合。
- 重复坐标边界：多个不同交互目标若确实共用完全相同的 chapterStart，仍需另行引入稳定语义身份；本任务不伪称该同坐标情况已消除。当前映射已彻底关闭不同坐标的 24-bit 别名。
- 上游对照：固定上游 `TextChapterLayout.kt` 产出的 measured chapter/page 与 URLSpan 使用 Int UTF-16 章节坐标；本修复只编码 Android AccessibilityNodeProvider 的虚拟 ID，不改变上游分页、正文内容或 URLSpan range。
- 回归源码：独立 helper JVM 测试覆盖 0、24-bit 边界两侧、多个高位坐标和 Int.MAX_VALUE - 1，并断言唯一性；新增负数和溢出边界拒绝测试。reader contract 单独检查真实生产方法调用完整坐标 helper，且不再含旧 24-bit mask / viewport `usedIds` 探测，避免重复映射测试。
- 复核修正：提交后检查 contract 测试发现映射测试重复放置在 contract 文件，已收敛为生产接线断言；映射与非法输入仅由独立 helper JVM 测试负责，避免重复覆盖与错误 import 风险。
- 边界：静态源码审查；未运行 Gradle/JUnit/Instrumentation/API28/35，未构建 APK，未启动/查询/取消 CI。提交使用 `[skip ci]`；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据；未写入总完成清单验证记录。WebView fallback 保留。下一条第二类专属编号 478。
