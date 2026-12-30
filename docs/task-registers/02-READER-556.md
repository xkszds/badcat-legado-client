# 第二类专属编号 556｜迁移自动翻页与速度控制

- 日期：2026-12-25；基线 main：`4c69b1c5fed234503e9cc5cae73c06331f554cd7`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 555。
- 旧阅读器能力：pinned AutoPager 支持 start/stop/pause/resume、ReadBookConfig.autoReadSpeed 秒/页速度、EInk 定时翻页和普通屏幕渐进揭页；连续滚动模式按 viewport/速度推进 scroll offset。阅读设置菜单可启动/停止和调整速度；翻页动画期间暂停/恢复自动翻页。
- 缺口：新 Canvas 无自动翻页控制器，阅读菜单也没有开始/停止/速度设置，旧的自动翻页偏好无法生效。
- 修复：Canvas View 增加 auto-page running/paused/EInk 生命周期；普通分页模式按配置速度逐帧揭示下一页并绘制进度线，到页末提交下一页，章节末停止；连续滚动模式按 viewport / seconds 推进现有 scrollOffset 并复用 clamp、page-index、progress、visible-image 回调；EInk 模式按 autoReadSpeed 定时调用 nextPage。提供 start/pause/resume/stop API，并在触摸交互期间暂停、抬起后恢复，页面切换时重置揭页进度。
- Activity 接线：阅读工具菜单增加自动翻页切换和速度配置；启动时停止朗读并保持屏幕常亮；手动章节切换、章节提交/清空、朗读启动和 Activity 销毁时停止自动翻页并清理屏幕常亮标志；Activity 进入后台暂停、返回前台恢复；速度变更后重新调度当前自动翻页。
- 回归源码：新增 LegadoPageAutoTurnClockTest 覆盖逐页 reveal、连续滚动速度、速度下限和 viewport 边界；扩展 Activity/View contract 锁定真实菜单入口、生命周期、EInk、速度和画面更新接线。
- 生命周期补齐：submitChapter/clearChapter 和 Activity 的 chapter-load 入口都会停止自动翻页；启动朗读前停止；阅读工具、速度、朗读、目录对话框打开时暂停，dismiss 后恢复（若已被动作停止则不重启）。
- 验证：仅静态源码和 pinned AutoPager/ReadView 语义复核；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 [skip ci]。
- 边界：自动翻页的 Canvas 控制链已接入，但尚未实机验证帧率/电墨屏行为；旧阅读器主体/WebView fallback 仍不得删除。下一条第二类专属编号 557。
