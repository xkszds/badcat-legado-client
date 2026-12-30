# 第二类专属编号 432｜书签锚点迁移与旧 scrollY 兼容回退

- 日期：2026-12-24；基于 main `d051699f3331efffc6be4801b023c9b811484e7f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 431。
- 根因：旧 WebView 书签只保存 scrollY，并把 `_native_page` 写成 -1；Canvas 跳转却把缺失的 `_native_page` 默认成 scrollY，导致旧像素偏移被误当页码并 clamp 到错误页面。WebView 保存书签时也未把 DOM paragraph ID/viewport offset 写入 bookmark key，无法在新 Canvas 可映射时接管。
- 修复：WebView fallback 保存书签后，按当前 documentVersion/URL/加载完成门禁异步持久化稳定 paragraph ID 与 viewport offset；跳转时优先用 bookmark UTF-16 或 paragraph ID 映射 Canvas source/layout position。明确区分缺失 native page（-1）与真实页码；没有可映射锚点的旧 scrollY 书签，按需切换到 WebView fallback 并使用原 scrollY/DOM 锚点恢复，不再将 scrollY 解释为页码。恢复 fallback 时显式恢复 WebView 可见性，保留文档 URL 与 generation 回调门禁。
- 上游/兼容边界：Legado 正常阅读状态以章节 source/layout position 表示；Badcat 历史书签采用 WebView scrollY。迁移优先使用 DOM paragraph ID 转 source UTF-16；只有旧记录确实没有锚点时才保留 WebView scrollY 兼容路径。
- 回归：扩展 Activity 契约，锁定 WebView bookmark anchor 持久化、native page 缺失值为 -1、paragraph ID 到 source 位置映射、旧 scrollY 走 fallback、fallback 文档可见性及 URL 门禁。
- 边界：不删除 WebView、旧 HTML/CSS、DOM 朗读高亮或第四类 purification 依赖；旧 scrollY 书签仍需 WebView fallback，不能宣称历史书签已全部原生化。
- 状态：书签保存/跳转/按需 fallback 调用链、Activity 源码契约、第二类索引/登记簿/快速启动/构建状态/项目清单已同步；静态审查完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号为 433。

