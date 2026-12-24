# 第二类专属编号 449｜Canvas 相对链接与目录跳章

- 日期：2026-12-24；基于 main `34c48befdd74cf7d10115eb5aecc4a6255b05513`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Canvas 链接回调只接受绝对 HTTP(S) scheme；Legado HTML 的相对章节链接没有 scheme，会被拦截；匹配目录的章节链接也没有复用当前阅读器目录导航。
- 修复：新增纯 Kotlin `LegadoPageLinkTargetResolver`，以当前章节 URL 解析相对、协议相对和绝对链接；只允许有效 HTTP(S) host 且拒绝 userInfo。Activity 先将解析后的 document URL 与目录非 volume 章节匹配，命中则 `loadChapterAt`，否则外部 HTTP(S) 交给 ACTION_VIEW。fragment 保留；同文档 fragment 目前给出明确“不支持锚点定位”提示，不伪造滚动实现。
- 回归：新增 resolver JVM tests（relative/protocol-relative/fragment/credential/file/content/javascript/malformed）和 Activity 接线契约。
- 状态：生产链接调用链与测试源码已更新；静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK。下一条第二类专属编号 450。


## 后续闭环更新｜第二类专属编号 453

- 本记录中“同文档 fragment 锚点暂不支持”是 449 完成时的真实限制；该限制已由第二类专属编号 453 关闭。
- 453 在 HTML parser 记录 id / a[name] 与原始正文 UTF-16 offset，经 HTML producer、章节 body sourceLayoutMap 和 assembler 转为绝对 Canvas layout position；Activity 点击同文档 fragment 后调用 showLayoutPosition。未知锚点仍明确提示未找到，不伪称跳转。
- 453 新增 parser/body producer instrumentation、assembler JVM、fragment decode 单测和 Activity 接线契约；均未运行 Gradle/JUnit/Instrumentation/API28/35/CI。
