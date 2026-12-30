# 第二类专属编号 452｜净化脚本使用真实章节 URL

- 日期：2026-12-24；基于 main `45df1d65a2c9d112bf34b3d3dc7d9fafcdfa1c93`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：懒 WebView 以 `https://reader.invalid/<documentVersion>/` 作为 `loadDataWithBaseURL` base；onPageFinished 原先把回调的 synthetic URL 传给 BadcatPurificationUrlPolicy，导致 file/relative chapter 也可能被误判为 HTTP(S)，与 native fallback gate 使用的 currentChapterUrl 不一致。
- 修复：新增 `latestReaderSourceUrl` 并在每次创建 document 时捕获真实 currentChapterUrl；通过现有 URL/documentVersion fence 的 onPageFinished 将该真实 URL 传给 purification adapter。synthetic base 保留给 WebView origin，不再用于来源策略。
- 回归：新增 contract test 断言真实 URL 捕获和 adapter 参数，禁止传入 synthetic `url.orEmpty()`。
- 状态：生产回调链与源码契约已更新；静态审查完成；Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN。下一条第二类专属编号 453。
