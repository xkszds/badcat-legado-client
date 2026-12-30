# 第二类专属编号 444｜异步章节加载完成回调的销毁门禁

- 日期：2026-12-24；基于 main `ce937048c5c75ba68e5d22b0d4ae59a1c31c308a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 443。
- 根因：任务 443 已保护朗读请求排队入口与执行回调，但请求进入 `loadChapterAt` 后仍有 worker → mainHandler 完成路径：Activity destroyed 时原逻辑会主动调用 `onLoaded(null)`；章节请求被更新代替时，stale worker callback 也只检查 request generation，可能在 Activity teardown 后触发外部朗读回调。
- 修复：loadChapterAt 入口拒绝 finishing/destroyed 请求；stale worker 回调仅在 Activity 仍 active 且朗读请求仍有效时回调；最终 mainHandler 完成回调在 finishing/destroyed 时直接退出，不再调用外部回调；章节被新请求取代时只向仍有效的 host 请求返回 null。
- 数据/状态：保留正常运行中的章节切换、失败/越界回调和 request-generation 取消语义；Activity teardown 不再向已 detach 的 ReadAloudSession 派发迟到回调。
- 回归：新增 `readAloudChapterLoadCompletionDoesNotCallbackAfterShutdown`，覆盖入口门禁、stale worker callback 和最终 completion callback。
- 状态：生产调用链、源码契约与第二类文档同步；静态审查完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。旧 WebView fallback 保留。下一条第二类专属编号 445。

