# 第二类专属编号 809｜移除高亮定位与正文搜索的 DOM/WebView 导航分支

- 日期：2026-12-28；基于 main `d10a9941cbea0580980db635bc322ba0c4324515`；承接任务808；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 任务806已关闭正文 WebView renderer 创建/加载入口。复核发现 Activity 仍在待定位高亮和正文搜索结果路径保留 DOM viewport restore、WebView `findAllAsync/findNext` 分支；这些路径没有可用 renderer owner，且与 Canvas 已有 source UTF-16 → layout position 映射重复。
- 清理：高亮定位只使用当前 Canvas layout 与 sourceLayoutMap；正文搜索只使用 ReaderContentSearch anchor、LegadoPageReaderProgress.layoutPosition 和 Canvas range selection。原生布局仍在执行时保留 request 并等待完成；布局结束后不可用则明确提示并清除过期请求，不再等待不存在的 WebView，也不静默保留旧 DOM 操作。
- 回归：扩展 SourceChapterActivity contract，锁定两条生产方法不引用 WebView body、DOM viewport adapter、findAllAsync/findNext，并验证 Canvas 映射与选择调用仍存在。保留章节身份、UTF-16/source-map 和搜索锚点校验。
- 边界：本任务不删除仍有其他 Activity 调用点的 DOM 书签/视口迁移、WebView host、page-finished/净化适配器和 HTML builder；不改动持久化的旧 scrollY/viewport key。验证 NOT RUN；未构建 APK、未启动/取消 CI、未修改 workflow、未访问服务器或操作原始 APK/数据。
- 下一条第二类专属编号：810。
