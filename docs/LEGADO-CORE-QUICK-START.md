# 2026-12-30｜第五类编号18：WAP 漫画静态 PPRule → Canvas 图片章节

- 现已为 dataType=1 接入静态漫画目录和图片页：目录 XPath + chapterIsReverse；图片 contentRule.pageRule；data-original 优先、src 回退；安全 HTTP(S) 图片进入既有 Canvas 图片锚点与图片请求管线。
- 临时 Legado Book 使用 BookType.image；WAP session 保留 dataType。
- 原版资产 83 个漫画 Host 中只有 10 个 contentRule 同时不含 pageJs/pageJsForSingleHtml；其余脚本路径明确 fail closed，不执行未经验证的脚本。视频 dataType=2 尚未接入。
- 回归源码已增加但 NOT RUN；未启动 CI/Gradle/APK/设备验收，未访问服务器或修改原版 APK/DEX/数据。
- 下一条第五类专属编号：19。

---
