# 第二类专属编号 503｜将图片点击模式接入阅读设置持久化入口

- 日期：2026-12-24；基线 main `c3e803f4c89a66c4c50e544d18db1cba368bdca7`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Task501 已恢复 Canvas 对 `clickImgWay` 的读取和行为分支，但仓库当前的 `ReaderSettingsActivity` 没有该偏好入口；用户无法从现有阅读设置页面选择原版图片点击模式，形成“运行时读取已接线、设置闭环未接通”的缺口。
- 修复：在现有阅读设置卡片增加“图片点击方式”选择项，提供默认脚本、点击预览、兼容、禁用、双击脚本五种模式；使用 AndroidX 默认 SharedPreferences 写入既有 `clickImgWay` key，与 AppConfig/Canvas 使用同一存储，不新增平行配置。
- 调用链：ReaderSettingsActivity 选项 → PreferenceManager default SharedPreferences[`clickImgWay`] → AppConfig.clickImgWay → LegadoPageImageClickPolicy → Canvas 图片预览/书源脚本分发。
- 回归源码：新增 `ReaderSettingsActivityContractTest`，检查设置项存在、五种选项完整、持久化 key 与 AppConfig/Canvas 消费 key 一致。测试源码已补，NOT RUN。
- 边界：本任务只补阅读设置入口与持久化闭环，不更改阅读器主界面布局、原始 APK/数据或其它阅读设置。仅静态源码复核；未运行 Gradle/JUnit/Instrumentation/API28/35/CI，未构建 APK。提交使用 `[skip ci]`；WebView fallback 保留。下一条第二类专属编号 504。
