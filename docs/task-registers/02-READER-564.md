# 第二类专属编号 564｜修复本书内搜索合成前缀的锚点恢复与 Canvas 坐标

- 日期：2026-12-25；基线 main：`5b84c760c3b0a677604e1b53c74576e92117f84b`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 560/563。
- 根因：pinned `ContentSearchScope.directionalContentSearchText` 在无标题章节前合成首段 `paragraphIndent`，而结果 anchor 是基于合成后的搜索文本创建。Badcat 只保存 `titlePrefix`（长度按 titleLength 截取），定位时用 `hit.titlePrefix + currentChapterText` 重建，遗漏无标题首段缩进；方向搜索的当前章节 anchor 与 Canvas body source offset 也只加/减 titleLength，遗漏合成前缀长度。结果可能在无标题章节首段无法恢复、方向边界偏移或映射到错误正文字符。
- 修复：每个 hit 单独保存实际搜索文本与当前章节正文之间的完整 `searchPrefix`（仅保存合成前缀，不复制章节正文）；由 `searchText.removeSuffix(sourceBody)` 从实际搜索输入提取。结果恢复统一重建 `hit.searchPrefix + currentChapterText`；当前阅读锚点改按 `searchPrefix.length + sourcePosition` 计算；Canvas 正文映射从匹配位置减去完整 searchPrefix，而不是只减 titleLength。标题区判定仍使用 titleLength，保留 Legado 标题/正文边界语义。
- 回归源码：新增 JVM 测试覆盖 pinned 无标题方向搜索合成首段缩进后，hit anchor 可从当前正文与 searchPrefix 精确重建、恢复原匹配位置，并反算到正确 body UTF-16 offset；扩展 Activity contract 锁定 searchPrefix 提取、方向锚点和 Canvas 映射均使用同一前缀。
- 固定上游：pinned `ContentSearchScope.kt` 在 titleLength=0 且内容非空时向搜索文本插入 paragraphIndent，但返回的 titleLength 仍是显示标题 prefix 长度；pinned `ContentSearchText` anchor 基于该完整文本。修复只补齐 Badcat 在结果恢复与 Canvas/source offset 映射时遗漏的前缀元数据，不改上游。
- 边界：只修复本书内搜索合成前缀的锚点/坐标一致性；不改变全书/上下方向、正则、替换净化、缓存章节扫描或 WebView 字面查找；旧阅读器主体、WebView fallback 与历史兼容保留。
- 验证：固定上游源码与生产调用链静态复核、回归源码审查；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK。使用 `[skip ci]`；未修改 workflow、未访问服务器、未操作原始 APK/数据。
- 下一条第二类专属编号：565。
