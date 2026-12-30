# 第二类专属编号 606｜补齐手动高亮标记映射契约并同步任务状态

- 日期：2026-12-26；基线 main：ae718366793ee863dbab659e252d5ac45a01f6f7；承接任务605。
- 修正文档：快速启动文件此前把 602 的高亮样式编辑误标为最新任务605；统一以 605“点击手动高亮重新打开样式/备注编辑器”为当前最新记录，602 保留为前序。
- 回归补齐：LegadoPageReaderViewContractTest 进一步锁定 ReaderHighlightMarkup 仅为手动 selection range 设置 isSelection=true，LegadoPageHighlightRangeMapper 在标题/正文分段时保留该标记；自动规则默认 false。避免 Canvas 点击误把自动关键词高亮当作可编辑用户注释。
- 生产代码不变；未运行 Gradle/JUnit/Instrumentation/API28/35/CI/APK。使用 [skip ci]。下一条第二类专属编号607。
