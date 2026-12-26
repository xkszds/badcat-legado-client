# 第二类专属编号 676｜迁出旧 DOM 阅读视口锚点的执行与结果解码

- 日期：2026-12-27；基线 main：`97f2922ba845e4f287c135e8afbdeeec73701ae2`；承接任务675；固定 Legado 上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 生产调用链：Activity 的阅读位置持久化、page-finished 恢复、书签跳转、朗读高亮定位和 Canvas→WebView fallback 视口恢复，统一经 `LegacyReaderDomViewportAdapter` 执行 DOM anchor capture/restore；Activity 继续持有 source/book/chapter/documentVersion、滚动 generation、生命周期 fence、偏好写入与失败 fallback。
- 迁移范围：将 DOM viewport capture 的 JS 调用与 JSON 结果解码、paragraph viewport restore、UTF-16 text-position restore 从 Activity 的直接脚本/host 调用迁入 adapter；不改变脚本语义、offset 坐标、scroll generation、bookmark key、进度保存回调和 WebView JS lease。
- 回归源码：新增 JVM adapter 测试，覆盖可见段落查询与 snapshot 解码、无效结果、viewport/text-position 两种恢复脚本委派及非法 paragraph identity 在执行前拒绝；更新 Activity contract 锁定生产接线并确认 Activity 不再直接创建 capture/text-position script。
- 边界：此任务只拆出 DOM 视口操作 adapter，不迁移 Activity 的章节身份/异步生命周期 owner，不改变净化 page-finished 回调、旧像素进度/书签迁移状态机、DOM 朗读 highlight owner；WebView fallback 保留。旧阅读器主体尚未退役。
- 验证：仅进行 GitHub 源码与回归源码静态审查；Gradle/Kotlin/JUnit/Instrumentation/API28/API35/第一层 CI/第二层八大类/APK NOT RUN。未修改 workflow、未启动 CI、未访问服务器、未操作原始 APK/原始数据；提交使用 `[skip ci]`。
- 下一条第二类专属编号：677。
