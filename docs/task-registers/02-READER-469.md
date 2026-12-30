# 第二类专属编号 469｜合并 Canvas 链接字形的 TalkBack 虚拟节点

- 日期：2026-12-24；基线 main `16e7a7742dff530e60303f43f6531ab24db4e92a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务 468 为交互列建立虚拟节点，但 HTML producer 将一个 URLSpan 拆成逐字的 `LegadoPageHtmlColumn`；按单列逐个发布会令同一链接的每个字形都成为独立 TalkBack 停靠点，读屏导航冗余且语义错误。
- 修复：在当前测量行内按相同非空 linkUrl 与连续 chapter UTF-16 范围合并相邻链接字形；以整段链接文字生成单一标签，并用所有字形的最小/最大 X 坐标形成统一点击区域。节点点击仍复用该链接原有 `onLinkClick` 回调，不改变普通触摸命中测试或正文坐标。
- 边界：本任务合并同一行的连续链接片段；跨行链接仍按可见行分别呈现，后续如需跨行单节点须保留 URLSpan 原始范围身份。图片 alt 文本仍未接入，WebView fallback 保留。
- 回归源码：扩展 `LegadoPageReaderViewContractTest`，锁定相同 URL/连续 UTF-16 范围分组、合并标签和聚合几何。仅静态源码/调用链审查；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。
- 未修改 workflow，未访问服务器，未触碰原始 APK/原始数据。下一条第二类专属编号 470。
