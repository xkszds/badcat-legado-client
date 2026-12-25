# 第二类专属编号 555｜迁移 Legado 九宫格点击区域与快捷操作

- 日期：2026-12-25；基线 main：`04cfcd8dd3f8bdbcfb180bc7537b2c8a7a3b7b37`；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；承接任务 554。
- 旧阅读器能力：固定上游 `ReadView.setRect9x()/onSingleTapUp()/click()` 将阅读页面分为九个触摸区，分别读取 `AppConfig.clickActionTL/TC/TR/ML/MC/MR/BL/BC/BR`，并按 `AppConfig.pageTouchClick` 保留左右系统手势边界；动作包含菜单、翻/上一页、章节导航、上一段/下一段朗读、书签、正文编辑、替换规则状态、目录、搜索、同步进度和朗读暂停/继续。
- 缺口：新 Canvas 只用固定 22% 左右边缘翻页、中心打开菜单，未读取九宫格旧偏好；用户已配置的各区域动作无法保留。
- 修复：新增纯 JVM `LegadoPageTapZoneResolver`，按当前 View 实际尺寸与 `pageTouchClick` 将 tap 坐标映射到 3×3 zone；Canvas 在 interactive HTML/image/button/review hit-test 未命中后，按 pinned 九项 AppConfig action dispatch。动作 0/1/2 由 Canvas 自身处理菜单、next/previous，并在翻页前先触发 user-navigation/TTS detach；其余动作通过 Activity callback 走实际业务。
- Activity 接线：动作 3/4 使用现有章节加载链；5/6 调用现有 ReadAloud paragraph dispatch；7 保存现有 source/book/chapter 书签；10 打开目录；11 打开现有 SourceSearchActivity 并预填当前书名；13 进入朗读控制面板。动作 8/9/12 当前宿主尚无等价正文编辑/替换规则开关/同步进度业务入口，明确显示未迁移提示，不伪装成功；需后续沿真实上游数据链补齐。
- 兼容：保留正文链接/图片/按钮/书评优先 hit-test；只在非交互正文区域分派区域动作。WebView fallback 当前仍使用旧页面自身 JS/touch 处理，不被 Canvas zone resolver 覆盖。
- 回归源码：新增 `LegadoPageTapZoneResolverTest` 覆盖九区、左右系统边界 inset、非法尺寸/越界坐标 fail-closed；扩展 Activity/View contract 锁定九个真实 AppConfig 输入与 Activity action 路由。
- 验证：仅静态源码与 pinned 上游语义复核；Gradle/JUnit/Instrumentation/API28/35/第一层 CI/第二层八大类均 NOT RUN，未构建 APK；未修改 workflow、未访问服务器、未操作原始 APK/原始数据；使用 `[skip ci]`。
- 边界：此任务恢复可迁移的九宫格快捷操作与真实 UI 接线，但动作 8/9/12 仍明确未迁移；旧阅读器主体/WebView fallback 不得删除。下一条第二类专属编号 556。
