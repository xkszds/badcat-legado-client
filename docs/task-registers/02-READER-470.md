# 第二类专属编号 470｜将 HTML 图片替代文本迁移到 Canvas 无障碍节点

- 日期：2026-12-24；基线 main `5030b3dd6224c5aa0b516698d8a3824db3e2c71e`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：任务 468 的图片虚拟节点只有通用“图片”标签。Android `Html.fromHtml` 转成 `ImageSpan` 后不再保留原始 `<img alt>` 属性。
- 修复：在 HTML 解析前扫描原始 img 标签，按 ImageSpan 使用的 decoded src 收集非空 alt；metadata 经 Parsed → HTML inline/standalone measured image column 传递，Canvas 虚拟节点优先播报 alt，缺失/空白时回退“图片”。不改变正文可见字符、UTF-16 坐标、资源 URL 或点击回调。
- 边界：同一 decoded src 多次出现且 alt 不同采用首次非空描述；非 HTML/特殊资源图片没有 HTML alt 元数据时回退通用标签。WebView fallback 保留。
- 回归源码：新增 parser entity/source decode 与 HTML measured column metadata 传递测试。仅静态源码审查；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。
- 未修改 workflow，未访问服务器，未触碰原始 APK/原始数据。下一条第二类专属编号 471。
