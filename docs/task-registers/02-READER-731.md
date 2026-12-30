# 第二类专属编号 731｜将旧书签跳转优先迁入原生 Canvas

- 日期：2026-12-28；承接任务730；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 缺口：旧书签跳转在 Canvas 尚未 ready/active 时无条件切到 WebView，即使书签已有可解析的 UTF-16 source position 或原生 page index，也会唤醒旧 renderer；历史 DOM paragraph ID 虽可在 Activity 中映射到源位置，却只在 Canvas 已 active 时使用。
- 迁移：书签点击先建立章节 URL fenced 的 pending navigation；Canvas 正在布局时等待其发布，原生布局成功后优先按 UTF-16 source position 映射到 layout 并定位，其次使用保存的 native page。成功时将旧 paragraph-only bookmark 升级持久化为 `_position_utf16`，以后不再依赖 DOM paragraph ID。
- Fallback：仅当当前章节的原生布局门禁实际回退、或书签缺少可用 source/native page 锚点时，才把同一 pending bookmark 交给既有 WebView bookmark adapter；保留旧像素 scrollY、paragraph ID/offset、书签 key 和原 document fences。章节切换会清理过期 pending request。
- 回归：更新 native bookmark contract，新增 Activity contract 锁定“书签点击→pending→Canvas layout publish→Canvas 定位/持久化”与“原生 fallback 后才调用 WebView restore”，并验证章节 fence。
- 验证边界：源码静态复核；未运行 Gradle/Kotlin/JUnit/Instrumentation/API28/API35/CI/构建/APK。未修改 workflow、未访问服务器、未操作原始 APK/数据；旧阅读器主体与 WebView fallback 保留。
- 下一条第二类专属编号：732。

---
