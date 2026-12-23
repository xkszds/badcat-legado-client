# 第二类专属编号 433｜旧书签回退后即时保留 Canvas 可接管视口锚点

- 日期：2026-12-24；基于 main `36a4fb57894aa657d1ea39ca43330c1c15ca8aeb`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 432。
- 根因：任务 432 已将 WebView DOM paragraph ID/offset 持久化并让 Canvas 优先映射，但 DOM 查询是异步回调；旧 scrollY 书签恢复后若用户立即触发字体/主题/尺寸重排，Canvas 可能在 preferences 写入完成前开始布局，导致本次进程内仍没有可用 pending anchor。onPageFinished 的 scrollY 恢复分支此前也未主动保存恢复后的 DOM viewport。
- 修复：当前章节的 `persistReaderViewport` 回调解析到稳定快照后，先同步更新 Activity 的 `pendingViewportItemId/pendingViewportOffsetPx`，再写 SharedPreferences；onPageFinished 完成 bookmark/scrollY 恢复后调用 `saveCurrentScrollPosition()`，旧书签直接回退滚动后同样立即保存当前位置。这样后续 Canvas rerender 无需等待磁盘异步写入即可消费当前章节锚点。
- 回归：扩展书签契约，锁定 viewport snapshot callback 同时更新 pending 内存状态；锁定 fallback scroll restore 后触发保存，确保异步持久化前 Canvas 仍能接管。
- 边界：不改变书签数据格式、不把 scrollY 转成伪 UTF-16、不删除 WebView fallback；历史旧书签仍由 WebView 首次恢复，之后才迁入 Canvas 锚点。
- 状态：生产状态/异步回调与回归契约已补；静态源码审查完成。Gradle/JUnit/Instrumentation/API28/35/CI NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未触碰原始 APK/数据。
- 下一条第二类专属编号为 434。

