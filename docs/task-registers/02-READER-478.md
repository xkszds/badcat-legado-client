# 第二类专属编号 478｜同坐标 TalkBack 目标使用稳定语义身份

- 日期：2026-12-24；基线 main `9c9ec60e98f9914afb8e270f6fec7a389fa9b345`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task477 的坐标 + 1 解决了不同 UTF-16 位置的 24-bit 别名，但同一位置上的链接、图片、按钮或评论仍可能拿到相同 ID；仅用当前可见目标集合临时探测又会让 ID 随 viewport 变化。
- 上游对照：pinned `TextChapterLayout.kt` 的页面/列与 URLSpan 仍以 Int UTF-16 位置表达正文坐标；URLSpan 具有原始 start/end，图片/按钮/评论则分别带 source/click/alt、action/label、reviewKey/reviewId/count 等语义字段。上游没有可直接复用的 Android virtual-ID 字段，因此不改上游分页和正文坐标。
- 修复：以精确结构化 identity（目标类型、完整章节范围、目标语义字段）为 key，使用章节生命周期内持久的 registry 分配正整数 virtual ID；Map 按完整 data-class equality 判断，不使用 hash 值当 ID，不存在 hash 碰撞覆盖。相同坐标但不同类型、URLSpan range/URL、图片 source/click/alt、按钮 action/label 或评论 key/id/count 会得到不同 ID。目标滚出 viewport 后 registry 不清除，重新出现时复用原 ID；仅 submitChapter/clearChapter 清空 registry，且焦点清除仍先于章节身份切换。
- 额外调用链修正：appendTarget 不再从通用 MeasuredColumn 接口读取不存在的 chapterStart；调用方按 typed column 的真实 UTF-16 起点传入，ReviewColumn 使用所属 measured line 的尾端位置。
- 回归源码：新增 helper JVM 测试覆盖同坐标跨类型唯一性、同类型不同 action 唯一性、viewport 离开/重入稳定性和章节替换重置；更新 reader contract 检查生产 identity registry 接线、章节顺序和生命周期 reset。
- 边界：身份字段完全相同且坐标相同的重复列被视为同一语义目标；若未来某个 producer 能在相同范围产生语义字段完全相同但必须独立操作的两个节点，需要为该 producer 增加稳定源端 occurrence identity。registry 清空章节映射时不重置递增计数器，因此不同章节间也不会立即复用旧 ID；ID 空间耗尽会 fail-fast，不回绕或复用 ID。
- 状态：生产代码、helper JVM 回归源码、reader contract、第二类索引、quick-start 与任务登记已同步；仅静态源码与调用链复核。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据、未改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 479。
