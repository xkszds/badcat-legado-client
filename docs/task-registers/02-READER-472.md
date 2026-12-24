# 第二类专属编号 472｜稳定 TalkBack 虚拟节点身份与章节阅读顺序

- 日期：2026-12-24；基线 main `79089e3c6b29c8008aa0e4febee1c8decaa015c7`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task471 的链接组在整页扫描结束后才追加，导致 TalkBack 子节点顺序可能偏离章节阅读顺序；虚拟 ID 依赖可见 page/line/column，同一链接在连续滚动中改变首个可见字形时 ID 会变化；虚拟事件对所有节点错误报告 Button className。
- 修复：每个目标携带 chapter UTF-16 排序位置；链接使用 URLSpan 起始位置，按钮/图片/评论使用各自 chapterStart。虚拟 ID 改为由稳定章节位置派生，不再依赖可见页/行/列。所有节点返回前按章节 UTF-16 顺序排序，根节点 child insertion order 因此与 TalkBack 线性遍历一致。虚拟事件 className 按目标类型分别报告 TextView、ImageView 或 Button。
- 回归源码：新增 reader contract 锁定稳定章节坐标 ID、链接 span 起点排序、返回前排序及节点/事件角色一致性。
- 边界：修复虚拟子节点身份、线性顺序和事件角色；尚未声称 TalkBack 焦点导航与所有 Android/OEM 服务行为等价。WebView fallback 保留。
- 状态：生产代码、回归源码、第二类索引、quick-start 与本登记同步；仅静态源码/调用链审查，未运行 Gradle/JUnit/Instrumentation/API28/35，未构建 APK，未启动/查询/取消 CI。提交采用 `[skip ci]`，避免未授权验证时自动触发。未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。下一条第二类专属编号 473。
