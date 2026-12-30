# 第二类专属编号 480｜同 UTF-16 位置的 TalkBack 节点确定性排序

- 日期：2026-12-24；基线 main `5cc0422a655d40abee7e3ea413b79384cdb7f4c6`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 必读与路线：复核 `AGENTS.md`、第二类总路线、第二类索引、quick-start、总完成清单当前状态摘要及 Task479；仍处于旧 Badcat 阅读器迁移，不建设多阅读器平台空壳或新 UI，不删除 WebView fallback。
- 上游契约：pinned `TextChapterLayout.kt` 以 `TextPage` / `TextLine` / columns 保存章节排版图，正文位置为 UTF-16；本地发布的 `LegadoPageTextChapter` 将页/行/列快照化，chapter 生命周期内 occurrence 地址稳定。URLSpan 的原始 range 与 URL 是链接合并身份，不应使用当前 viewport 的首个可见 glyph 作为排序身份。
- 根因：Canvas 目前只按 `sortPositionUtf16` 排序。不同交互目标可合法地具有相同起始位置；此外 URLSpan 分组节点在遍历完页面后才追加，稳定排序在同位置时会保留“普通节点先追加、链接后追加”的偶然插入顺序。TalkBack 线性遍历顺序因此可能不符合稳定的章节/语义顺序。若以虚拟 ID 作为次排序键，又会把首次 viewport 枚举/分配顺序带入排序。
- 修复：目标携带其精确 `LegadoPageAccessibilityVirtualId.Identity`；新增纯 helper `LegadoPageAccessibilityOrder.Key`，先按 UTF-16 位置，再按目标类型、完整章节 range、immutable occurrence（非 URLSpan）和语义字段作字典序比较。URLSpan 不把可见 glyph occurrence 纳入 identity，改以原始 range + URL 稳定打破同位置平局；非链接目标以 page/line/column occurrence 稳定区分。生产目标列表使用该 key 排序，不依赖 collection 插入次序或 virtual ID 分配次序。
- 顺带发现并修正 Task479 遗留的回归契约断言：旧 contract 仍查找已被 Task478/479 改造的两参数 `identityFor(column, sortPositionUtf16)`，与真实生产三参数 occurrence 接线不符；改为断言实际生产接线和新排序调用，避免测试运行时因过期字符串断言误报。
- 回归源码：新增 JVM helper 测试，覆盖相同 UTF-16 起点的不同 URLSpan 按 URL 稳定排序、不同目标输入枚举顺序得到相同结果，以及同类非链接节点按 immutable occurrence 排序；reader contract 锁定目标携带 identity、occurrence 接线及生产排序。
- 状态：生产代码、helper JVM 回归源码、reader contract、第二类索引、quick-start 与本任务登记同步；仅静态审查。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据、未修改总完成清单验证结果。WebView fallback 保留。下一条第二类专属编号 481。
