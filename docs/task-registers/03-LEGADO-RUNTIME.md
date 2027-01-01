### 跨类别依赖索引｜第五类 PPRule #158（2027-01-02，进行中）

- 本地文件导入、SAF 权限、稳定 `bookUrl`、同格式重新选择、SHA-256 键控 URI 映射及 ZIP/RAR/7Z 归档导入/恢复由第五类 #158 负责；Book/URI/BookHelp 是第三类运行时依赖 owner。
- 本地书籍目录与正文进入现有 Canvas 的呈现接线单独登记为第二类 #1914：复用 `bookDao/bookChapterDao`、`LocalBook.getChapterList`、`BookHelp.getContent` 与 `ContentProcessor`；不另建数据库，不恢复已退役的正文 WebView fallback。
- SAF 重选要求原文件名/扩展名一致，且章节 URL/标题/序号/卷标/字节范围全部一致时才保存新 URI 映射；权限/Provider 错误仍不误判为文件缺失。回归源码已补，均 NOT RUN；Canvas 图片/特殊资源和设备级端到端验收仍未闭环。
---

### 跨类别依赖索引｜第五类 PPRule #157（2027-01-02）

- #157 保护 `Book.getLocalUri()` 的本地源文件恢复：失效持久 URI 后，默认保存目录与导入目录的 basename 搜索改为有界唯一匹配；同根多匹配或搜索预算耗尽时 fail-closed，避免跨书籍误读。
- 保留 default root 优先、import root 后备、深度5/最多100目录预算及运行时 URI 缓存；不修改固定上游 `FileDoc.find` 的其他调用。新增 Android instrumentation 源码，NOT RUN。
- 此为第五类 EPUB 本地源链与第三类本地文件/Legado Book 模型服务的跨类别依赖保护。

---
### 跨类别依赖索引｜第五类 PPRule #156（2027-01-02）

- #156 将 content-URI EPUB 归档缓存键从非唯一 `originName` 改为 `SHA-256(bookUrl)`；同名但不同本地书籍身份不再共享缓存文件，失效清理也按相同身份键保留。
- 不迁移旧 basename 缓存，因为无法证明同名文件缓存的来源归属；启动清理后按当前书籍源文件重建。新增 Android instrumentation 缓存键回归源码，未运行。
- #157 另行审查 `getLocalUri()` 按 `originName` 的文件恢复搜索歧义；不属于本次缓存键变更范围。

---
### 跨类别依赖索引｜第五类 PPRule #155（2027-01-02）

- #155 将 content-URI EPUB 归档物化缓存从直接覆盖写入改为 `AtomicFile`，并用独立 `EpubArchiveCache` owner 锁串行化替换、`ZipFile` 打开与失效清理。
- 新增 `BookHelp.clearInvalidEpubCache`，按当前书架 EPUB `originName` 保留归档并删除孤儿文件；`BadcatApplication` 在运行时 bootstrap 后调用。固定上游也有 `clearInvalidCache` 清理该目录，当前 fork 原先没有等效入口。
- Android instrumentation 回归源码覆盖失败回滚、孤儿清理和锁互斥；未运行。此为第三类 BookHelp 存储生命周期与第五类 EPUB 读取链的跨类别依赖修复。

---
### 跨类别依赖索引｜第五类 PPRule #154（2027-01-02）

- #154 盘点 BookHelp per-book `book_cache` 文件写入：章节正文由 ContentSaveFence + AtomicFile 管理；图片由 ImageCacheFence、按路径锁及 AtomicFile 管理；重复标题 marker 已在 #153 纳入 fence；`.reversed` 仅有删除点、无生产写入者。目录合并对所有子项递归处理，未发现其他 per-book 辅助文件生产写入路径。
- `getEpubFile` 的归档缓存位于同级 `downloadDir/epub`，不属于 `book_cache`；其独立清理/并发发布契约转第五类 #155 审查。#154 无生产代码改动，测试未运行。

---

### 跨类别依赖索引｜第五类 PPRule #153（2027-01-01）

- #153 将章节重复标题 marker 的文件读写、目录列表和 ContentProcessor 内存快照纳入 `contentSaveFence → BookHelp owner monitor` 顺序；clear/migration 不再与 marker 写入/扫描交错。
- ContentProcessor marker 集合改为并发 key set；单书/global clear 更新内存状态，目录迁移成功或部分失败后按源/目标实际 marker 文件刷新处理器缓存。
- 新增 Android instrumentation 与 JVM 源码契约回归源码，均未运行；这是第三类 BookHelp cache owner 与第五类正文处理器之间的跨类别依赖修复。

---

### 跨类别依赖索引｜第五类 PPRule #152（2027-01-01）

- #152 静态审查 BookHelp 缓存目录迁移、cacheLocalImage/网络图片发布与 ImageProvider bitmap 解码的锁顺序：迁移在 BookHelp owner monitor 内推进源/目标 generation 并执行目录合并；本地/网络图片按最终绝对路径持锁，并在 owner monitor 内复核 snapshot 后发布；ImageProvider 的 bitmap identity 读取也经过 BookHelp monitor。
- 已在迁移开始前取得旧 generation 的图片解码，最多影响该次正在进行的调用；其缓存 key 绑定旧 generation，迁移后后续读取不会命中。最终文件通过同目录临时文件复制后 rename，消费者不会看到 fallback copy 的半成品目标路径。未发现额外生产缺陷。
- 新增 JVM 回归断言 fallback copy 期间 final target 不可见、完整发布后才出现；源码静态审查与回归源码更新，测试未运行。

---

### 跨类别依赖索引｜第五类 PPRule #151（2027-01-01）

- #151 复核递归缓存目录合并的部分失败恢复与文件/目录类型冲突。递归子项现按文件名稳定排序，部分子项成功、后续子项失败时，重试顺序保持确定；已完整迁移的目标文件按既有目标优先规则保留。
- 新增 JVM 回归覆盖部分合并中断后源/目标状态、重试完成，以及 source-file→target-directory 和 source-directory→target-file 两类类型冲突均抛 IOException 并保留两侧数据。
- 仅源码静态审查与回归源码更新；测试未运行，不代表文件系统运行时验收通过。

---

### 跨类别依赖索引｜第五类 PPRule #150（2027-01-01）

- #150 复核 #148 的递归目录合并失败恢复：rename 失败后的直接 copyTo 若中途异常，可能留下部分目标文件；重试时目标文件被视为冲突胜出，导致完整源文件被删除。
- `BookCacheDirectoryMerger` 现在将文件复制到目标同目录临时文件，复制完整后再 rename 发布；失败时清理临时文件并保留源文件。递归子目录共用同一发布策略，目标已有有效文件仍按目标优先。
- 新增 JVM 回归模拟复制中途异常、断言源文件完整保留/最终目标不存在/临时文件清理，并验证后续重试成功。测试未运行，不代表运行时验收通过。

---

### 跨类别依赖索引｜第五类 PPRule #149（2027-01-01）

- #149 将 EPUB/PDF/MOBI 归档图片缓存从 ImageProvider 的直接 FileOutputStream 写入改为 BookHelp.cacheLocalImage；与网络图片共享按绝对路径引用计数锁，捕获 book-folder/image generation，并在 BookHelp owner monitor 内通过 AtomicFile 发布。
- 本地归档 InputStream 提取期间若发生整书缓存清理或缓存目录迁移，generation 变化会使迟到写入被丢弃；详细实现与 Android instrumentation 回归源码见 `docs/task-registers/05-PPRULE.md` #149。
- 这是第五类图片资源缓存与第三类 BookHelp 文件 owner 的跨类别依赖记录；测试源码未运行，不计运行时验收通过。

---

### 跨类别依赖索引｜第五类 PPRule #148（2027-01-01）

- #148 修复 BookHelp.updateCacheFolder 目标目录已存在时仅移动顶层条目、忽略嵌套目录 rename 失败并删除旧目录的问题；现在递归合并目录，目标同名文件优先，类型冲突/文件系统失败会抛错保留源数据。
- 迁移前同时推进旧、新 book-folder image generation，避免目标目录已有 ImageProvider bitmap 在合并后继续命中；实现与回归详见 `docs/task-registers/05-PPRULE.md` #148。
- 新增 JVM 递归合并/冲突/双侧 generation 回归及 Android 彩色 PNG 迁移回归源码；均未运行，不计运行时验收通过。

---

### 跨类别依赖索引｜第五类 PPRule #147（2027-01-01）

- #147 将 BookHelp 的全局/书籍/图片 generation fence 暴露为受 owner monitor 保护的 bitmap cache identity；ImageProvider 位图 LRU key 不再仅按磁盘路径复用，单图删除、整书清理或文件重写后会切换 generation，并在读取时清除同路径旧代 bitmap。
- 这是第五类图片净化资源缓存任务；BookHelp 文件缓存 owner 属第三类，Canvas 消费的 reader-owned Bitmap 生命周期属第二类。详细实现和回归见 `docs/task-registers/05-PPRULE.md` #147。
- 新增 JVM generation identity 与 Android instrumentation 彩色 PNG 重写回归源码；未运行 Kotlin/JUnit、Gradle 或 Android instrumentation，不计运行时验收通过。

---

### 跨类别依赖索引｜第五类 PPRule #145（2027-01-01）

- 第五类 #145 修复 BookHelp 图片缓存的请求锁与清理 generation：按书籍图片缓存绝对路径（路径由完整 sourceExpression 派生）使用引用计数 Mutex registry；全局/单书/单图片版本 fence 在请求排队前捕获 snapshot，并在获得锁及发布前复核，阻止等待中的旧请求和迟到下载覆盖清理或目录迁移。
- 第三类共享请求 owner 只记录跨类别依赖；完整实现与回归见 `docs/task-registers/05-PPRULE.md` #145。保留 `imageSaveVersion(book, src): Long` 兼容契约。
- 新增 ImageCacheFence / ImageDownloadLockRegistry JVM 回归源码和 reader 生产链源码契约；测试未运行，不代表运行时验收通过。

---

### 跨类别依赖索引｜第五类 PPRule #144（2027-01-01）

- 第五类 #144 在本地 fake SourceRequestClient 下经 `AnalyzeUrl.getByteArrayAwait` 捕获二进制请求，核对 URL-option js 前置执行、POST/GET、headers/body/charset、timeout/callTimeout、redirect/retry、dnsIp、type 与 origin/serverID 元数据透传。
- 第三类既有 `SourceRequestFactory`、`SharedHttpHelperAdapter`、`OkHttpSourceRequestClient` 的真实实现负责请求构造、owned-response消费、Host-scoped DNS 与 transport policy；本条新增 App 层回归源码，不新增第三类独立任务编号。
- 仅源码静态审查与回归源码更新；Kotlin/JUnit、Gradle、Android 和真实网络/书源均 NOT RUN。详见 `docs/task-registers/05-PPRULE.md` #144。

---

### 跨类别依赖索引｜第五类 PPRule #143（2027-01-01）

- 第五类 #143 沿 raw-response、BookHelp 正文文件、FileChapterContentCache 与 SourceChapterContentService 缓存回读核对图片 \`sourceExpression/imageClickScript\`；文件缓存显式保存并恢复两字段，批量缓存保留安全 HTML 并在读取时重新解析锚点。
- 第三类请求边界复核固定上游 AnalyzeUrl：图片资源由 \`ImageProvider.cacheImage → AnalyzeUrl.getByteArrayAwait → SourceRequestFactory/OkHttpSourceRequestClient\` 处理；请求选项与文本/WebView 选项分开，不能把 WebView 专属字段假定为图片字节请求能力。完整字段与 fail-closed 边界见 \`docs/task-registers/05-PPRULE.md\` #143。
- 这是第五类任务的第三类依赖索引，不新增第三类独立任务编号，也不代表第三类整体或 AnalyzeUrl 全量验收；所有测试仍 NOT RUN。

---

### 跨类别依赖索引｜第五类 PPRule #77（2026-12-31）

- Run #636 的 ContentProcessor 预取消测试仅因未显式传入 paragraphIndent 而触发 ReadBookConfig/appCtx 默认初始化；本次显式传入空缩进，仅调整测试夹具，不改固定 Legado 正文段落算法。
- 本次对第三类共享数据契约 `ProcessedBookContent.immutableCopy()` 的 textList/effectiveReplaceRules 增加真正不可变列表包装，配合第五类 WAP session handoff 防止调用方通过 MutableList cast 修改正文快照。
- 详见 `docs/task-registers/05-PPRULE.md` 编号77。此项为跨边界防御性快照与测试修复，不代表第三类全量验收；新 SHA 第一层验证待执行。

---

### 跨类别依赖索引｜第五类 PPRule #76（2026-12-31）

- 第一层 Run #635 在 App JVM 测试编译阶段发现 Rhino 测试 helper 将 `TopLevel/VarScope` 错误标注为 `Scriptable`，并传入错误的数组元素类型；修复仅影响第五类 raw-HTML 协议测试夹具，不改第三类生产 Rhino runtime。
- 详见 `docs/task-registers/05-PPRULE.md` 编号76；Run #635 未执行 JUnit 测试用例，不作为第三类验收通过证据。

---

### 跨类别依赖索引｜第五类 PPRule #75（2026-12-31）

- 第一层 Run #634 的 App JVM 测试涉及第三类 Legado ContentProcessor、Rhino Scriptable/批量上下文及 AnalyzeUrl owned-response 测试适配器；其中仅修复 BadcatCancellationCheckingReader 的读后取消检查，其余为测试夹具/源码契约同步。
- 详细修复范围与精确 SHA 见 docs/task-registers/05-PPRULE.md 编号75；不将本次第一层测试修正扩大为第三类全量验收，也不代表全部 App JVM 测试已通过。
- 第二层 API28/35 与 Room API35 继续仅手动触发；本次未启动。

---

### 跨类别依赖索引｜第五类 PPRule #72（2026-12-31）

- 第一层 App JVM 阶段发现本地单元测试依赖未声明及多处测试源码编译错误；修复 `kotlin.test`/AndroidX Test core 依赖与测试契约源码。
- 详细修复范围与精确 SHA 见 `docs/task-registers/05-PPRULE.md` 编号72；本记录不将其扩大为第二类阅读器功能验收。
- 当前修复待第一层重新验证，不代表 App JVM 测试已执行或通过。

---

### 跨类别依赖索引｜第五类 PPRule #71（2026-12-31）

- 第一层 App JVM 编译审查发现并修复若干此前未被主源码编译覆盖的 Kotlin API/类型错误；涉及 Canvas HTML parser、JS 原始 HTML 响应桥接、Legado JS source 可见性、WebDAV 文件名编码及 PPRule formatter URL 参数。
- 详细修复范围与精确 SHA 见 docs/task-registers/05-PPRULE.md 编号71；本记录不将其扩大为第三类功能验收。
- 当前仅为生产源码修复待第一层重新验证，不代表 App JVM 测试通过。

---

### 跨类别依赖索引｜第五类 PPRule #66（2026-12-31）

- 主归属为第五类小说 PPRule；第三类 Legado `ContentHelp.findNewLines()` 的两处换行位置去重/排序现使用请求 Job 感知 helper，在集合遍历、复制和比较器排序期间传播取消。
- 保留唯一位置升序结果；详细实现与回归见 `docs/task-registers/05-PPRULE.md` 编号66。
- 回归源码已补，NOT RUN；未手动启动验证。

---

### 跨类别依赖索引｜第五类 PPRule #65（2026-12-31）

- 主归属为第五类小说 PPRule；本项对第三类 Legado `ContentHelp` 正文格式化做窄范围兼容增强：段落对话识别 Regex 接收取消感知字符序列，重复引号词典构建/查询改用 Set，减少长正文请求取消延迟。
- 生产调用仍由 Legado `ContentProcessor.getContent()` → `ContentHelp.reSegment()` 传递请求 Job；未改变固定上游正常正文输出语义。详细原因与回归源码见 `docs/task-registers/05-PPRULE.md` 的编号65。
- 回归源码已补，NOT RUN；提交意外自动触发第一层及两条第二层相关工作流，均待处理；未手动启动验证。

---

### 第三类专属编号 489｜闭合第一层日志中确认的阅读器/宿主契约夹具偏差

- 日期：2026-12-23；承接记录 488；本轮静态修复基线 main：6936f3ead1ee0e67f3edff528d10fbfd723b0e58；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：第一层 Run 51113476535（workflow 448736911，event=push，SHA e22fd19d7aae326b41acb23e18d0833d2f6fc760）在 App JVM 阶段失败；integration-contract、固定 Rhino artifact 与扩展源码校验通过。日志中有 155 条失败记录，跨 Rhino/宿主、Room/模型、阅读器、媒体及其他类别；不是 45 分钟超时。
- 重新核对 Run 511134 之后 main 上的既有修复并保留：4253454 将 Room schema acceptance 移到第二层 Android suite；56f9dae 将 native libarchive acceptance 移到 Android instrumentation；2be3cbd 隐藏 Rhino host-only 方法；6936f3e 同步冻结 Java helper ABI。上述提交均为 [skip ci]，尚未重新验证。
- 本轮确认并修正的夹具/契约问题：
  1. LegadoPageSourceLayoutMapTest 原始章节末尾换行被合成布局换行替代时，必须先 skipSource(1) 消耗原始 UTF-16 换行，再追加 synthetic segment。
  2. ReviewColumn 双页左栏位置按固定上游 ReviewColumnGeometry.start 计算：viewport 1000、左页边界 500、列宽 54、1px edge inset，正确范围为 445–499；段落编号 3 的 review ID 按 paragraphNum - titleOffset 为 2。
  3. CSS 字体匹配先选请求的 italic/normal 样式，再按 CSS weight 顺序选择；只有 400 italic 候选时，700 italic 请求应选 400 italic。
  4. 固定上游 AppPattern.imgPattern 的正则会匹配 data-src 子串；空 src 才是此处验证“不解析空图片地址”的有效夹具。RIGHT 对齐测试改用宽度小于 viewport 的图片，避免被正常缩放到满宽后无法观察右对齐。
  5. 大小写混合的 per-image Text 不是精确 text/TEXT inline 分支，测试需提供图片尺寸才能验证其 reviewCount 不被接受；阅读器静态契约路径统一相对 app module 根目录；批量正文身份守卫检查限定在 getContentBatchAwait 方法内。
  6. SourceVerification 的 WebView URL 回传调用按真实多行参数格式验证；RSS JS contract 测试类补齐闭合边界。
  7. 生产主题修正：BottomWebViewDialog 的 BottomSheet theme 明确设置 android:windowIsFloating=false，与 edge-to-edge bottom sheet 预期一致。
- 提交：c986cf35da1e1856f6bbb22cd394190e81598230（reader fixtures）；e5fce5696326c20c3c52e8a6064fd6adf39a0868（reader/host contracts）；7c9a086de0d44d67e1a667a8111d2c2e1f950e92（任务记录）；1c361e8655cf87034ac714929746b354f1b9f0b6（空 src 图片夹具）；7155f8b760ad89bc9bc285e67eb080cdeb0fcd8b（剩余 reader 源码路径）。所有提交均带 [skip ci]，没有启动验证。
- 验证边界：只完成 GitHub 源码静态审查和提交；未运行 Gradle/JUnit、未启动第一层/第二层、未修改 workflow、未构建 APK、未访问服务器、未触碰原始 APK/原始数据。Run 511134 仍是旧 SHA 的失败证据，不能用本轮源码修正宣称通过；第一层仍 NOT VERIFIED。
- 未闭合项：旧日志中的其余失败类别仍须以当前 main 重新执行第一层后逐项归因；本记录不宣称 155 条失败已全部解决。
- 状态：CONFIRMED READER/HOST FIXTURE MISMATCHES CORRECTED; BOTTOM SHEET THEME FIXED; SOURCE REVIEWED; NO VALIDATION RUN; FIRST LAYER NOT VERIFIED。

### 第三类专属编号 477｜第一层失败追根：Rhino 批量取消与 BaseSource 宿主回调闭环

- 日期：2026-12-22；承接记录 476；源码审查基线 main：75a5cc375f020cef25fbd76df0e335b0b4fa53d9；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- Run 565（50971912925，workflow 448736911，event=push，SHA 75a5cc375f020cef25fbd76df0e335b0b4fa53d9）已通过 integration-contract、固定 Rhino artifact 和 12 个扩展源码校验，进入 App JVM 执行。App JVM 暴露朗读服务常量契约、在线导入 Manifest FQCN 契约、ajaxTestAll 重载歧义、remote jsLib fixture/初始化异常、BaseSource header/login callback、refreshExplore 静态全局调用、Java String length 属性断言等失败；最后 javaAjaxAllLocalTimeoutCancelsEveryInFlightHttpRequest 保持 STARTED，run 到 45 分钟上限后 cancelled。
- 真实宿主缺口：SourceNavigationBoundBaseSource 的 header、登录头/登录信息读写与 refresh 方法通过 Kotlin delegation 落到 pinned BaseSource 静态全局，而不是当前 RhinoSourceLoginExtensions/SourceLoginSession。将这些方法绑定到共享 SourceNavigationRuntimeState 的当前回调，并在 evaluation teardown 时清空，避免持久化 Rhino global 保留旧请求 Job/宿主。
- ABI 缺口：非上游 ajaxTestAll(Object,long) 与 pinned ajaxTestAll(String[],int) 对 Rhino JS array/number 产生反射歧义。移除非上游 public overload，array/int 方法直接调用私有 executeAjaxTestAll；同步更新冻结 ABI manifest。
- 初始化异常遮蔽：scope 在 jsLib/shared scope 初始化前尚未赋值时 finally 无条件执行 scope::delete，覆盖原始异常。改为 nullable invocation scope，只有成功创建后才清理绑定。
- 批量取消：同步批量 helper 改为短间隔 poll，并在 Rhino owner thread 检查 RhinoContext.coroutineContext 的父 Job；取消后沿用现有 in-flight Future 清理。未延长工作流时限或弱化超时断言。
- 测试/契约对齐：remote jsLib 测试注入专用 remoteJsLibFetcher；Java String 包装显式 String(value).length；朗读服务常量改为实际 PhoneStateListener.LISTEN_CALL_STATE；Manifest 测试按实际完全限定 Activity 名称定位。
- 审查边界：未更改固定上游、工作流、45 分钟时限、PoC-3 六项门禁或第二层；生产 nested AJAX/WebView 仍 fail-closed。当前为源码变更，尚未重新运行 Gradle/JUnit/第一层，不能宣称通过。
- 状态：SOURCE FIX COMMITTED; FIRST-LAYER REVALIDATION REQUIRED; NOT VERIFIED.

### 第三类专属编号 476｜修正 CookieStore 成员调用与 Jsoup nullable Element 测试断言

- 日期：2026-12-22；承接记录 475；失败运行：Run 562（50961765870），提交 7dbba229fe4f03aef11f90b03bd3202a4535f51d。
- 失败证据：Run 562 的 integration-contract、固定 Rhino artifact 校验、12 份 Rhino 扩展源码校验全部通过；App JVM 编译错误已从 132 条收敛到 4 条，全部位于两份测试源码：CookieStoreFacadeTest 后两处仍把 CookieStore object 成员当作顶层函数调用；RhinoJsoupConnectionResponseTest 的 Jsoup Elements.first() 返回可空 Element，另两处未判空。
- 修复：统一将三处 base URL helper 调用限定到 CookieStore object；对 Jsoup first() 结果使用 requireNotNull，保留原本应有的元素存在断言，不改变解析器行为。
- 状态：源码修复已提交；Run 562 保持 FAILURE，不重跑、不取消。Run 563（commit 1029661f49ec6564796c210aeaa4d815d4bac524）已由前一真实测试改动触发且继续运行；本次修复提交会按 push fallback 触发新的第一层。第二层不启动。

### 第三类专属编号 475｜按真实 OkHttp Builder 前置 URL 完善测试 fixture

- 日期：2026-12-22；承接记录 474；基线提交：7dbba229fe4f03aef11f90b03bd3202a4535f51d。
- 静态复审发现：将 Request.Builder 扩展恢复为 pinned upstream 的 Unit 返回契约后，OkHttp helper 回归仍有两处 fixture 语义未闭合：FormBody 的 encodedName() 返回编码值，不是解码后的字段名；postForm/postJson/postMultipart 只设置请求体，build() 仍要求先设置 URL。
- 修复：普通表单字段断言改用 FormBody.name()；所有仅测试 body 构造的 Request.Builder 先设置测试 URL，encoded 表单仍用 encodedName/encodedValue 验证编码字面量。没有更改扩展实现或生产 API。
- 验证边界：Run 562 的 integration-contract、固定 Rhino artifact/source 校验已通过，App JVM 测试仍在执行；本记录是针对测试 fixture 的源码复审修正，不宣称 Run 562 或第一层通过。修复提交会由 push fallback 触发新的第一层；不取消已启动的 Run 562，不启动第二层。

### 第三类专属编号 474｜闭合 Run 561 暴露的 App JVM 测试编译缺口

- 日期：2026-12-22；承接记录 473；失败运行：Run 561（50959543155），提交 f107f83956b06163f27c196c02f55235c567ad7e；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：第一层的 :integration-contract:test、固定 Rhino artifact/source 校验均通过；失败发生在 :app:compileDebugUnitTestKotlin，因此 App JVM 测试用例尚未执行。编译日志显示 132 条 Kotlin 诊断，覆盖 18 份测试源码；另有 1 份测试的弃用临时目录 API 警告被当前严格编译策略提升为错误。
- 根因分类：测试仍链式调用固定上游返回 Unit 的 OkHttp Request.Builder 扩展；测试 fixture 假定 inputs 为 data class；过期请求 DTO 字段/nullable 标志、BaseSource 扩展导入、CookieStore object 成员归属和 BookSource 新必填 baseUrl 未同步；JUnit/Kotlin 测试断言导入、项目文件 helper、Jsoup nullable parse、重复 import、awaitCancellation 泛型及 deprecated createTempDir；Rhino host callback 仍返回 String 而生产 ABI 要求 SourceHttpResponse，构造器已不再接受 timeoutMillis，且一处 Kotlin/JS 字符串转义与文件末尾类闭合不完整。
- 修复：仅修正受影响的 App JVM 测试源码，使断言和 fixtures 对齐当前生产 API/固定上游；没有更改生产 API 来迎合旧测试，没有删减测试或放宽行为断言。OkHttp 测试现在按 upstream Unit-returning helper 先构造 builder 再 build；Rhino host 测试按 SourceAjaxHostCall 的 SourceHttpResponse 契约返回响应；移除无效 constructor 参数并保留请求 timeout 语义测试；修正项目测试工具与类边界。
- 审查边界：生产源码未改；第一层 workflow 未改；没有构建 APK、访问服务器、触碰原始 APK/数据或启动第二层。当前修复待第一层复验；不把静态源码修复宣称为编译/测试通过。

### 第三类专属编号 473｜验证取消时先完成 UI 关闭再允许等待线程清理

- 日期：2026-12-22；承接记录 472；起始 main HEAD：9a57bebd55c51f29fcf845d4f423a7cd17ed13d9；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 真实缺口：`cancelVerificationAttempt()` 先发布空结果并唤醒等待线程，再执行 Activity/UI 关闭回调。等待线程轮询 `getResult()`，并不依赖 `unpark` 才能继续，因此可能在 UI 关闭完成前进入 `clearResult()`，提前移除 attempt。
- 修复：为每次验证 attempt 增加 UI teardown 完成门闩；取消路径先标记 closing、发布取消结果并执行 UI close callback，finally 中释放门闩并 unpark。等待线程的 `clearResult()` 在取消关闭期间等待门闩，再移除 attempt；保留中断状态，不因中断泄漏 attempt。若正常清理先取得 attempt 锁，取消路径会识别映射已变化并退出。
- 回归：将原来依赖重复调度的竞态测试改为确定性双线程门闩测试：人为阻塞 UI close callback，同时让等待线程观察取消结果并尝试清理；断言 callback 返回前 attempt 仍存在，释放 callback 后等待线程才完成清理。
- 变更边界：仅修改 SourceVerificationHelp 生命周期与其 JVM 回归；不改变验证结果格式、UI 路由、书源请求、PoC-3 门禁或第二层范围。源码静态复核完成；Gradle/JUnit 尚未执行。
- 第一层触发：本次生产源码与 App JVM 回归均命中 `legado-stage1-tests.yml` 的 `app/src/main/**`、`app/src/test/**` push 路径；按清单 fallback，以无 skip 标记的单次原子 main 提交触发第一层。第二层不启动。

### 第三类专属编号 472｜记录 471 测试源码修复后的残留尾段清理

- 日期：2026-12-22；承接记录 471；起始 main HEAD：60e4e2640c01317e61cee6cdd1bf91c10cd51c1f；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核发现：记录 471 修正 WebJsExtensionsContractTest 的 Kotlin 字符串字面量时，文件末尾仍残留一份重复测试片段；它位于测试类闭合大括号之后，仍会造成 Kotlin 顶层语法错误，因此记录 471 的“测试源码已修复”结论不完整。
- 修复：删除类闭合之后的重复尾段，保留类内全部 5 个契约测试与 window.$JSBridgeResult 字面量断言；未删减测试用例、未放宽断言、未改生产代码。
- 静态复核：确认文件只保留一个完整测试类，末尾以类闭合大括号结束；SourceNavigationBridgeTest 与 SourceVerificationHelpTest 的记录 471 修复继续保留。
- 验证边界：仅做 GitHub 源码静态检查；未运行 Kotlin/Gradle/JUnit、第一层验证或 CI，未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。第一层仍 NOT VERIFIED；第二层未启动。
- 状态：DUPLICATE TOP-LEVEL TEST TAIL REMOVED; SOURCE REVIEWED; NOT COMPILED OR TESTED.

### 第三类专属编号 471｜第一层 App JVM 测试源码编译失败闭环

- 日期：2026-12-22；承接记录 470；失败运行：Run 558（50957154391），head `fce1f938e2040af37156ce385cd3ff3e79dd636b`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：Run 558 的 integration-contract、固定 Rhino artifact、12 个扩展源码完整性检查及 App 主源码编译全部通过；失败发生在 `:app:compileDebugUnitTestKotlin`，因此 App JVM 测试用例尚未执行。
- 根因与修复：
  1. `SourceNavigationBridgeTest.kt` 在完整测试类结束后残留重复代码片段，导致第 150 行起出现顶层语法错误；删除类外重复尾段，保留完整有效测试类和全部导航/嵌套 AJAX/HTTP 状态回归。
  2. `SourceVerificationHelpTest.kt` 仍引用已不存在的 `getVerificationResultForTest`。生产 API 的 `getResult(key)` 在 `clearResult(key)` 后应返回 null；两处断言改为验证这一实际边界，不增加仅供测试的生产访问器。
  3. `WebJsExtensionsContractTest.kt` 的 Kotlin 字符串将反斜杠转义与模板插值混用，触发未解析符号；改为拼接字符 `'$'` 构造字面量，继续验证 JS bridge 全局回调名称，不改变生产代码。
- 审查边界：仅修正三份 App JVM 测试源码；未删减测试用例、未放宽断言、未改生产行为或工作流。Run 558 的第一层仍 FAILURE，新的测试源码尚待完整第一层复验；第二层未启动。

### 第三类专属编号 470｜第一层编译失败闭环 — 移除 nullable URL helper 的 JVM 签名冲突

- 日期：2026-12-22；承接记录 469；失败运行：Run 557（50956421290），head `a792dc2dd6d93834bdd32a70aea83beea1d42329`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：Run 557 的 integration-contract、固定 Rhino artifact 和 12 个扩展源码完整性检查通过；App Kotlin 编译失败于 `RhinoSharedJsScopeManager.kt` 中两个扩展函数的 JVM 平台签名冲突：`String.isAbsoluteHttpUrl()` 与 `String?.isAbsoluteHttpUrl()` 都映射为 `isAbsoluteHttpUrl(Ljava/lang/String;)Z`。
- 根因：Kotlin nullability 不参与 JVM 方法签名；同文件的 nullable wrapper 与非 nullable helper 无法以同名扩展共存。复核全部调用点后，现存调用均在 `value?.takeIf { it.isAbsoluteHttpUrl() }` 的非空 lambda 内，nullable overload 没有调用者。
- 修复：仅删除未使用的 `String?.isAbsoluteHttpUrl()` overload；保留非空 String 的绝对 HTTP(S) URL 判定和全部调用路径，不改变 JS URL 语义或请求处理行为。
- 状态：单一生产 helper 修复随记录 470 一并提交到 main；Run 557 保持 FAILURE（失败于 App 编译），App JVM 测试尚未启动；第二层未启动。
### 第三类专属编号 469｜第一层编译失败闭环 — 补齐可见性 API 与应用标签读取

- 日期：2026-12-22；承接记录 468；失败运行：Run 556（50955836949），head `bd21ddf186140233c5ae116aeed1cdf9afc61eab`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：Run 556 的 integration-contract、固定 Rhino artifact 和 12 个扩展源码完整性检查通过；App 编译仍未通过，诊断已收敛到 6 个缺失符号/调用点：通知渠道 app_name 资源不存在；ImportThemeDialog 两处未导入 gone；WebViewActivity 与 BottomWebViewDialog 三处依赖 invisible，但当前本地唯一 ViewVisibilityExtensions 未提供该 API。App JVM 测试尚未启动。
- 修复：
  1. 通知渠道名称改从 `PackageManager.getApplicationLabel(applicationInfo)` 读取实际应用标签，不再引用不存在的 `R.string.app_name`。
  2. ImportThemeDialog 显式导入本地既有 `gone` 扩展。
  3. 在唯一的 `ViewVisibilityExtensions` owner 中补充 `View.invisible()`，沿用 Android `View.INVISIBLE` 语义，不再恢复重复的整份上游 ViewExtensions。
  4. 同步更新 `BottomWebViewDialogLifecycleContractTest`：验证旧浏览器 source lookup 已由 `SourceHelp.getSource(sourceKey, SourceType.book)` 接管，并明确禁止回退到不存在的 `appDb.bookSourceDao`。
- 审查边界：不新增第二个 View 扩展 owner；不改 WebView/底部弹窗生命周期；不改书源目录存储实现，只锁定已存在的 SourceHelp 权威读取路径。
- 当前状态：代码与回归断言已随记录 469 一并提交到 main；Run 556 保持 FAILURE（失败于 App 编译），本次修复尚无新验证结论；第二层未启动。
### 第三类专属编号 463｜同步 TOC 兼容入口回归补强

- 日期：2026-12-22；承接记录 462；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核：同步 `CssTocParser.parse()` 与脚本型 `parseWithScripts()` 继续保持各自执行边界；同步入口在解析前拒绝 JS/插值规则，普通 XPath/regex/collection 分页走同步 evaluator，脚本分页走 suspend evaluator。
- 清理：移除同步 evaluator 中未使用的 `BookSource` 参数，避免留下误导性的宿主依赖。
- 回归：新增 `synchronousParserRejectsJavaScriptNextTocRuleWithoutRuntime`，锁定同步 API 不会静默吞掉或尝试执行 JS nextTocUrl；既有 XPath、regex、collection 和 async script pagination fixtures 继续覆盖各自路径。
- 静态复查：确认同步 parse 的所有调用点均不再引用 suspend evaluator；唯一 suspend evaluator 调用点仍在 `parseWithScripts()`。未运行编译、JUnit 或 CI。
- 状态：SYNC/SUSPEND CALL BOUNDARY REVIEWED; FAIL-CLOSED REGRESSION ADDED; NOT EXECUTED.

### 第三类专属编号 462｜第一层失败闭环 — 保留同步 TOC parser 与异步脚本分页执行边界

- 日期：2026-12-22；承接记录 461；失败验证：Run 548（50943565983），head `50767bf0d4e3a8bfd7fbd87d18a65ca2480cb581`；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 失败证据：第一层 `:integration-contract:test` 在 `CssTocParser.kt:414` 的 Kotlin 编译阶段失败：同步 `parse()` 调用了 suspend `evaluateNextTocUrls()`。该调用来自 50767bf 将 nextTocUrl evaluator 改为 suspend 以支持脚本运行时，但遗漏了仍保持同步的兼容 parser。后续 Rhino artifact/source checks 和 App JVM tests 因 job fail-fast 被跳过。
- 根因闭合：`CssTocParser.parse()` 是既有非挂起 API，且在其入口明确拒绝 JS/插值规则；`parseWithScripts()` 才是持有 SourceScriptRuntime 并允许 suspend JS 求值的路径。不能简单把同步 API 改成 suspend，否则会破坏现有同步调用契约。
- 修复：新增仅供同步 `parse()` 使用的 `evaluateNextTocUrlsWithoutScripts()`，保留 direct-get、正则和普通规则提取，并对 JS 明确 fail-closed；将 URL 解析、去重与错误映射提取为共享 `resolveNextTocUrls()`。异步 `evaluateNextTocUrls()` 继续由 `parseWithScripts()` 调用并保留 JS runtime 行为。同步 parse 的调用点改用同步 evaluator。
- 回归覆盖：现有 `CssTocParserTest` 已有同步 parse 的 XPath next-page 与 regex next-page 用例，以及脚本分页的独立 suspend 用例；本修复保持这两条路径分离。源码静态检查已完成；未运行测试/编译。
- 验证边界：Run 548 是本次唯一第一层聚合运行，结果 FAILURE；未重跑、未启动新 CI、未启动第二层、未构建 APK、未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。修复提交后仍需获准执行后续验证。
- 状态：SYNC/SUSPEND CALL-BOUNDARY FIXED IN SOURCE; REGRESSION COVERAGE PRESENT; NOT COMPILED OR TESTED.

### 第三类专属编号 461｜六项整体源码审查与第一/二层验证拆分

- 日期：2026-12-22；审查基线 main：143a91cf413de89e2d8b5bd10406e9a203b836b8；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 用户确认的整体边界：第三类第 1–6 项必须作为一个整体完成源码审查、跨项缺口修复和合并；随后只执行一次第一层验证。Room KSP/schema 导出、API 35 Room instrumentation 等额外验证全部归第二层，不得作为第一层阻塞条件。
- 六项审查结论：
  1. 官方模型/无损序列化：复核 pinned 模型投影、原始 JSON 保留、导入/导出与 Room raw companion 路径；本轮未发现新增模型/序列化实现缺口。
  2. AnalyzeRule/AnalyzeUrl：按固定上游与 Phase 2 exclusions index 复核；未触发既有排除项的重开条件。现有选择器/规则能力仍有兼容矩阵明确列出的部分边界，不宣称完整书源语义已全部验收。
  3. Rhino/BaseSource/JS 生命周期：BaseSource 与 pinned 上游 blob 完全一致；复核完整 JsExtensions ABI、真实 BookSource 绑定、导航 wrapper 和 source scope 生命周期。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed。
  4. 搜索/详情/目录/正文链：复核统一 SourceReadingEngine、共享 gateway/runtime、直达详情与初始目录响应复用、目录分页/URL 去重及阶段错误路径；记录 459 的 URL 身份语义修正仍与 pinned BookChapter/Room 主键一致。规则覆盖范围仍以兼容矩阵为准。
  5. 批量正文/token/持久化：复核 WebBook 批量分派、BatchContentContext、请求开始 token、BookHelp 单一缓存 owner、未回存章节单章回退与失效/释放路径；批量章节对象按上游 index 语义解析，重复 URL 仅作为异常/瞬态输入防御，不代表合法持久化目录允许同书重复 URL。
  6. Android 宿主接入：复核进程级唯一 factory/engine、导入/登录/SourceHelp/SourceConfig 复用宿主、WebBook 单章/批量正文接线、错误分类、章节 index 传递和续读/书签恢复；记录 460 的空标题上游默认值修复保留。
- 跨项结果：未发现需要新增生产代码改写的缺口；纠正兼容矩阵中“拒绝重复书源 URL”的过期描述，固定上游导入允许重复 URL 并按 DAO REPLACE 处理。批量上下文说明同步澄清重复 URL 只作防御性输入，不改变执行语义。
- 第一层唯一范围：`:integration-contract:test`、固定版本 Rhino artifact 与扩展源码校验、`:app:testDebugUnitTest`（包含受限 Rhino host 与第三类 app 单元回归）。六项一次性纳入同一个第一层工作流。
- 第二层范围：Room KSP/schema export、API 35 Room instrumentation，以及其余八大类完整验收；本轮不启动第二层。
- 工作流调整：原混合 workflow 已拆为第一层专用 workflow 与仅手动触发的第二层 Room workflow；第一层不再包含 Room KSP/schema/API 35 instrumentation。
- 验证状态：代码审查完成；回归源码仍未执行。当前 GitHub 连接没有 workflow_dispatch 启动动作，因此本轮不能声称第一层已运行或通过；第一层专用 workflow 已提供手动运行入口。未启动/取消 CI，未构建 APK，未访问服务器，未触碰原始 APK/原始数据。
- 状态：SIX-ITEM SOURCE REVIEW COMPLETE; FIRST-LAYER WORKFLOW SCOPED; FIRST-LAYER EXECUTION PENDING MANUAL DISPATCH; SECOND-LAYER CHECKS SEPARATED.

### 第三类专属编号 460｜第六项推进中的前置契约修复 — 空标题章节不得被宿主入口拒绝

- 日期：2026-12-22；起始 main HEAD：288564141a08fe78f9e375cae3ffd6d32c6ed28a；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 发现来源：执行第三类第六项 Android 宿主接入审查时，回看统一引擎入口与 pinned BookChapter 模型，发现单章和批量 SourceReadingEngine 入口额外要求章节标题非空。
- 上游契约：固定 BookChapter.title 是非空类型 String，但默认值为 ""；上游模型没有把标题非空作为真实章节身份/正文请求前置条件。章节归属由 bookUrl、章节 url、卷标记及批量 index 约束。
- 修复：单章入口移除 chapter.title.isBlank() 拒绝条件；批量入口移除对应标题检查。保留书籍归属、章节 URL、非卷章节和批量 index 唯一性校验。SourceChapterContentService 原有单章/批量处理链可接收空标题，未增加第二套处理分支。
- 回归源码：SourceReadingEngineTest 新增空标题单章通过原生 loader 并返回正文的测试；SourceReadingEngineBatchContentTest 新增空标题章节进入批量 processor 的测试，同时保留现有错书、卷标题、重复 index 拒绝测试。
- 审查边界：复核两个引擎入口、正文 service 的标题回退/processor 路径和 pinned BookChapter 字段默认值；未改 UI、缓存 owner、持久化、Room schema、WebBook 或 PoC-3 fail-closed 门禁。源码审查完成，测试尚未执行。
- 第一层验证边界：用户已授权第一层验证，但现有 .github/workflows/legado-stage1-tests.yml 除第一层目标外还执行 Room KSP/schema export 与 API 35 Room instrumentation；按 AGENTS.md 边界，未获这两项额外检查授权前不得触发该整套 workflow。没有修改 workflow 或启动 CI。
- 状态：EMPTY-TITLE UPSTREAM CONTRACT FIX + SINGLE/BATCH REGRESSION SOURCES ADDED; CODE REVIEWED; FIRST-LAYER EXECUTION BLOCKED BY WORKFLOW SCOPE.

### 第三类专属编号 459｜第四项依赖复核 — 恢复与固定上游一致的 TOC URL 身份去重

- 日期：2026-12-22；承接记录 458；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核发现：记录 458 对上游 `LinkedHashSet<BookChapter>` 的解释有误。固定 `BookChapter.kt` 明确覆盖 `equals/hashCode`，仅以 `url` 判断相等；Room 主键是 `(url, bookUrl)`，并对 `(bookUrl, index)` 设唯一索引。因此同一本书的 URL 本来就是章节身份的一部分，重复 URL 不是有效目录状态；`SourceTocService.distinctBy { it.url }` 与上游语义一致。
- 修正：撤销记录 458 引入的三处 `distinct()` 改动，恢复增量、分支及最终 TOC 合并按 URL 去重；恢复原跨页重复 URL 回归测试。下一页请求 URL 的 cycle/dedup 规则保持不变。
- 同步纠正记录 456/457 的问题描述：index + URL 传递和书签索引化仍作为跨 Activity 的稳定身份强化保留；但“合法目录可含同 URL 不同章节并因此发生书签覆盖”的前提不成立。记录 456 的重复 URL resolver 测试仅用于损坏/异常输入的 fail-closed 防御，不代表正常上游数据模型允许重复 URL。
- 结果：TOC URL 去重已回到 pinned upstream 行为；记录 458 的错误实现和测试预期已被纠正。没有修改 BookChapter 模型、Room 主键/索引、目录持久化或书签 UI。
- 验证边界：固定上游 `BookChapter.kt`、`BookChapterList.kt` 与 Room DAO 静态对照；源码和回归测试已复核，未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：PINNED URL-IDENTITY DEDUPE CONFIRMED; INCORRECT RECORD-458 CHANGE REVERTED; SOURCE REGRESSION RESTORED, NOT RUN.
### 第三类专属编号 458｜第四项依赖复核 — TOC URL 去重与上游身份语义核对（已由 459 更正）

- 日期：2026-12-22；承接记录 457；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 历史判断：曾把上游 `LinkedHashSet<BookChapter>` 误读为按全部字段相等，因而暂时把本地 `distinctBy { it.url }` 改为 `distinct()` 并改写测试。
- 更正：固定上游 `BookChapter.kt` 覆盖 `equals/hashCode`，比较键实际就是 URL；Room 也以 `(url, bookUrl)` 为主键。因此本地 URL 去重本来与上游一致，记录 458 的实现变更不正确。
- 该错误变更已由记录 459 完整撤销；本条保留为审计轨迹，不作为实现成果或待办。
- 状态：SUPERSEDED BY RECORD 459; NO ACTIVE CODE CHANGE.
### 第三类专属编号 457｜第六项 — 修正续读索引回退条件并强化书签稳定身份

- 日期：2026-12-22；承接记录 456；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因一（续读）：`SourceChapterActivity.loadInitial()` 的索引回退分支误写为 `takeIf(String::isBlank)`。正常章节 URL 非空，因此分支永远不执行；缺少显式 index 的入口无法使用已保存的稳定章节序号。回退若不校验 URL，也可能把其他章节的旧 index 套用到当前章节。
- 修复一：仅当当前 `currentChapterUrl` 非空且与该书持久化阅读进度 URL 完全一致时，才读取保存的 index；显式 Intent index 始终优先。
- 书签身份强化：新书签键编码 chapterIndex + URL；管理页兼容旧三段键和新四段键，旧键仅在存储 index 匹配，或无 index 且完整目录确认 URL 唯一时接受。上游 BookChapter 本身以 URL（同书范围）作为身份，因此索引化是额外一致性/陈旧状态防护，不是修复“正常目录重复 URL”碰撞。
- 回归源码：覆盖续读 URL/index 回退门槛、复合书签身份、旧键唯一性兼容、完整目录门槛和管理页新旧键解码。源码已补，未运行。
- 验证边界：源码静态复核和回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：RESUME INDEX FALLBACK FIXED + INDEX-QUALIFIED BOOKMARK STATE; REGRESSION SOURCES ADDED, NOT RUN.
### 第三类专属编号 456｜第六项 — 阅读器宿主传递稳定章节身份，消除 URL-only 恢复歧义

- 日期：2026-12-22；承接记录 455；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：SourceBookActivity → SourceChapterActivity 的部分入口只传 chapter URL，没有显式传递持久化章节 index；续读、书签和历史记录也只保存 URL，跨 Activity 恢复时无法验证索引与请求章节是否一致。
- 上游身份约束：固定 BookChapter 的 Room 主键是 `(url, bookUrl)`，并对 `(bookUrl, index)` 设唯一索引；BookChapter.equals/hashCode 以 URL 为身份。因此正常上游目录不会在同一本书内产生重复 URL。resolver 对重复 URL 的 fail-closed 行为是防御损坏/异常输入，不是声称合法目录允许重复 URL。
- 修复：新增平台无关 `resolveChapterIdentity()`；有 index 时必须同时匹配 index + URL，URL-only 旧记录仅在唯一匹配时恢复。目录打开、续读、书签、阅读历史和目录恢复均传递可用 index；阅读进度、书签和新历史记录持久化 index。目录刷新后的当前章节定位按 index + URL 配对。
- 兼容：旧进度/历史/书签仍可按唯一 URL 恢复；异常或无法唯一定位的记录不再静默选择第一项。未改变 Legado 上游规则、Room schema、缓存 owner、阅读器布局或分页行为。
- 回归源码：ChapterIdentityResolutionTest 覆盖精确 index+URL、URL-only 唯一匹配、过期 index 和异常重复 URL 防御、卷标题排除；Activity 契约测试锁定 index 传递。源码已补，未运行。
- 验证边界：静态调用链复核与回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：STABLE CHAPTER IDENTITY PROPAGATION + DEFENSIVE AMBIGUOUS-URL FAIL-CLOSED; REGRESSION SOURCES ADDED, NOT RUN.
### 第三类专属编号 455｜第六项 — 原生正文路径统一由 Legado BookHelp 持有缓存

- 日期：2026-12-22；承接记录 454；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：记录 453 接入 WebBook.getContentAwait 后，SourceChapterContentService 仍先读取并在成功后写入独立 ChapterContentCache。该 12 小时辅助缓存没有 BookHelp 的 save token/version fence，会在有效期内遮蔽 WebBook/BookHelp 的缓存版本与刷新结果，形成两个正文缓存 owner。
- 修复：当 BookContentProcessor 声明 supportsNativeSingleChapter 时，跳过辅助 ChapterContentCache 的 get/put；生产正文缓存、token、版本隔离与持久化继续完全由 pinned WebBook/BookHelp 管理。非 native/contract fallback 路径保留原辅助缓存行为。
- 回归源码：新增 native loader 与辅助缓存隔离契约，注入伪造的陈旧缓存，锁定 native loader 必须执行且辅助缓存 get/put 均不得调用。源码已补，未运行。
- 范围边界：只消除 native 单章路径的双缓存 owner，不改变 WebBook/BookHelp、批量 token、Room schema、图片锚点转换或 fallback cache 行为；PoC-3 nested AJAX/WebView 仍 fail-closed。
- 验证边界：静态源码复核与回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器。
- 状态：NATIVE SINGLE-CHAPTER CACHE OWNER UNIFIED + STALE AUXILIARY CACHE REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 454｜第六项 — 原生正文异常保留引擎错误分类

- 日期：2026-12-22；承接记录 453；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：生产 LegadoBookContentProcessor 的单章、批量与最终 ContentProcessor 边界均把所有非取消 Exception 映射为 PARSE；pinned WebBook/AnalyzeUrl 通过包装异常传出的 RhinoHostFailure、网络 IO、规则超时、正文空结果和不支持能力因此丢失原始语义。
- 修复：增加统一异常链解包器，先保留 CancellationException 控制流，再恢复 RhinoHostFailure 原始 EngineErrorCode；规则超时映射 RULE_TIMEOUT、ContentEmptyException 映射 NOT_FOUND、UnsupportedOperationException 映射 UNSUPPORTED_RULE、IOException 映射 NETWORK，其余未知异常仍为 PARSE。单章、批量和 ContentProcessor 三个生产边界共用同一映射函数。
- 回归源码：覆盖 AnalyzeUrlInitializationException 包裹的 RhinoHostFailure、网络异常、空正文、规则超时、不支持能力、普通解析错误和嵌套协程取消身份。源码已补，未运行。
- 范围边界：只修复第三类第六项宿主错误分类，不开放 nested AJAX/WebView 门禁，不修改第二类阅读器、不修改请求/缓存 owner、Room schema、workflow 或原始 APK/数据。
- 验证边界：静态源码复查与回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器。
- 状态：TYPED LEGADO CONTENT ERROR PROPAGATION + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 453｜第六项 — 单章正文接入 pinned Legado WebBook 原生执行链

- 日期：2026-12-22；承接记录 452；起始 main HEAD：c5c38d74fc39fc00b2daa1bc1cb7a11123582fd7；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因闭合：阅读器单章正文此前由 SourceChapterContentService 自行请求并运行受限 CSS parser，随后才把已提取文本交给 ContentProcessor；生产服务没有调用 pinned WebBook.getContentAwait(BookSource, Book, BookChapter)，因此普通源 AnalyzeUrl/webJs/sourceRegex、JS 源 JsSourceBook 分派及原生 BookHelp token/cache/save 生命周期没有进入阅读器正文路径。
- 实现：BookContentProcessor 增加可选原生单章 loader 契约；生产 LegadoBookContentProcessor 从 Room 解析真实 Book、完整 BookSource JSON，并按章节 index + URL 唯一解析 BookChapter，再调用 WebBook.getContentAwait(..., needSave=true)。pinned WebBook 继续拥有请求/规则/登录/JS 源分派与 BookHelp 持久化 token，不复制第二套请求或缓存 owner。
- 正文适配：将 WebBook 返回的已格式化 HTML/文本通过共享 HTML 清理器转换为章节纯文本与 UTF-16 图片锚点，再交给现有 Legado ContentProcessor 执行标题、替换规则与段落处理；缓存中的原生 HTML 与既有纯文本缓存均经过同一转换/图片锚点恢复路径。单章处理也改为按 index + URL 唯一匹配持久化章节，避免同 URL 多章节误绑。
- 回归源码：新增 SourceChapterContentService 原生单章路径回归（断言不再调用 CSS HTTP gateway、图片 URL/偏移保留）；新增生产组合契约回归，锁定 WebBook 委托、needSave=true、精确章节身份与 service 路由。
- 范围边界：第三类第六项仅关闭引擎宿主到 pinned Legado 单章正文执行链的断点；不改第二类阅读器分页/布局，不开放 PoC-3 未批准的 nested AJAX/WebView 宿主能力，不改批量正文入口或 Room schema，不触碰原始 APK/原始数据。
- 验证边界：仅完成源码/上游静态对照与回归源码编写；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器。
- 状态：NATIVE SINGLE-CHAPTER WEBBOOK PATH + HTML/IMAGE-ANCHOR ADAPTER + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 452｜第六项 — 阅读器正文服务尚未接入 pinned Legado 原生单章执行链

- 日期：2026-12-22；承接记录 451；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链证据：SourceChapterActivity.loadChapterAt()/loadInitial() 调用 ReadingEngine.chapterContent；SourceReadingEngine 将请求交给 SourceChapterContentService.load；该服务自行通过 SourceHttpGateway 拉取分页响应，再由 CssChapterContentParser.parseWithScripts 解析，最后才调用 LegadoBookContentProcessor.process。LegadoBookContentProcessor.process 只对已取得的 rawContent 调用 pinned ContentProcessor 做标题/正文替换，不负责原生请求与规则执行。
- 与上游差异：固定上游 WebBook.getContentAwait(BookSource, Book, BookChapter, ...) 自己执行 AnalyzeUrl、contentRule.webJs/sourceRegex、登录检查、普通源 BookContent.analyzeContent 与 JS 源 JsSourceBook.getContentAwait，并管理 BookHelp 正文缓存/token。当前服务没有调用该入口。当前 CssChapterContentParser.parseWithScripts 明确拒绝 webJs、sourceRegex、subContent、imageDecode、payAction、callBackJs、contentBatch 等字段；MainJsSourceGuard 又在单章正文服务入口拒绝 mainJs 纯 JS 书源。因此当前链路只是受限规则子集，不等同完整 Legado 单章正文执行。
- 影响：普通 CSS/JSON/脚本规则中已支持的子集仍可经当前引擎工作；依赖上述原生字段、WebView/图片解码/支付回调或 mainJs 的书源会返回 UNSUPPORTED_RULE/解析失败，不能宣称完整书源兼容或真正接通 Legado 原生正文引擎。
- 处理决策：本轮未做表面绕过，也未将 rawContent processor 直接替换成 WebBook 调用。要安全接入，必须先设计 Android 侧 source-aware native content loader/执行接口，让持久化 Book、BookSource、BookChapter、AnalyzeUrl transport、登录/Cookie/脚本 runtime、BookHelp cache token 与阅读器图片锚点/分页返回形成同一调用链；并保证批量正文与单章回退语义一致。仅在 parser 中删掉拒绝字段或放开 MainJsSourceGuard 会造成能力虚报，禁止这样处理。
- 下一步：第六项继续以“原生正文调用链接合”为阻塞主线，先完成 loader 接口与生命周期/缓存/图片锚点契约设计，再追到实际生产代码实现并补回归；不启动验证。
- 验证边界：仅完成 GitHub 当前 main 与固定上游源码静态调用链审查及文档登记；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：CONFIRMED NATIVE SINGLE-CHAPTER EXECUTION GAP; DOCUMENTED AS OPEN BLOCKER; NO PRODUCTION FIX CLAIMED; NOT RUN.

### 第三类专属编号 451｜第六项 — Legado SourceHelp/SourceConfig 仍持有旁路目录实例

- 日期：2026-12-22；承接记录 450；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：在统一在线导入与 Login UI 后，继续检索生产目录实例构造点，发现 pinned Legado 的 SourceHelp 与 SourceConfig 两个进程级 helper 仍各自 lazy 创建 FileBookSourceCatalog(appCtx)。它们最终访问同一 Room BookSource DAO，因此没有第二份持久化数据；但来源查找、删除/启停、评分清理等仍绕过 BadcatRuntimeBootstrap 持有的目录对象，单例目录契约尚未覆盖全部 Legado helper。
- 修复：SourceHelp 与 SourceConfig 均改为延迟获取 BadcatRuntimeBootstrap.factory(appCtx).sourceCatalog()；保留原有 runBlocking/IO、Room DAO、错误 fail-closed、删除后状态清理及 RSS DAO 行为，不改写入 owner 或数据格式。调用发生在宿主尚未初始化时，bootstrap.factory 会同步完成同一进程唯一宿主初始化；正常宿主路径则直接复用已安装实例。
- 回归源码：新增 BadcatReadingEngineFactoryNestedAjaxHostContractTest.legadoSourceHelpersBorrowTheApplicationHostCatalog，分别锁定两个 helper 从组合根取 catalog，且不再自行构造 FileBookSourceCatalog。
- 边界：仅统一 BookSource catalog 对象身份；不改 SourceHelp 的 RSS 独立 DAO、Cookie/JS 状态清理、规则执行、WebView/nested AJAX 能力或阅读器 UI。PoC-3 未批准能力继续 fail-closed。
- 验证边界：完成源码及文档静态审查；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未访问服务器、未修改 workflow、未触碰原始 APK/原始数据。
- 状态：SOURCEHELP + SOURCECONFIG REUSE APPLICATION CATALOG + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 450｜第六项 — 在线书源导入必须复用应用宿主目录实例

- 日期：2026-12-22；承接记录 449；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：记录 449 已让在线导入 ViewModel 初始化并借用应用级引擎，但 OnLineImportActivity.importCatalog("bookSource") 仍自行创建新的 FileBookSourceCatalog(applicationContext) 执行 importJson。该 facade 最终写入同一 Room 数据库，因此没有第二份持久化数据；但它绕过组合根持有的 catalog 实例，令在线导入与目录/搜索共用宿主目录对象的契约不完整。
- 修复：书源在线导入改为 BadcatRuntimeBootstrap.factory(applicationContext).sourceCatalog().importJson(json)；保持导入确认交互、Room 写入 owner、错误映射和成功后跳转不变。替换规则导入仍使用独立的 FileReplaceRuleCatalog，不属于 BookSource catalog。
- 回归源码：扩展 BadcatReadingEngineFactoryNestedAjaxHostContractTest.onlineBookSourceImportReusesApplicationHostCatalog，锁定在线书源导入必须借用组合根 catalog，禁止重新构造 FileBookSourceCatalog。
- 范围边界：仅统一第三类书源导入的 catalog 实例；不改变第一类页面外观、第二类阅读器、不改变 Legado 规则语义、Room schema 或持久化 owner；PoC-3 nested AJAX/WebView 仍 fail-closed。
- 验证边界：只完成源码/回归契约与文档静态审查；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：ONLINE BOOKSOURCE IMPORT REUSES APPLICATION CATALOG + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 449｜第六项 — Login UI v2 Activity 仍绕过唯一宿主运行时

- 日期：2026-12-22；承接记录 448；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：记录 448 已把 SourceCatalogActivity 的登录状态检查接到组合根的 SourceScriptRuntime，但独立的 SourceLoginUiV2Activity 仍自行创建 RhinoSourceScriptRuntime、CookieJar、脚本 KV/cache/local-file bridges，并另建 FileBookSourceCatalog。登录表单 render/action 因此仍与搜索/详情/目录/正文的真实宿主隔离；登录 UI 的 source.putLoginHeader、Cookie、JS cache/local files 与后续书源请求并非同一生命周期/运行时。
- 修复：Activity 改为从 BadcatRuntimeBootstrap.factory(applicationContext) 获取唯一 factory，再调用 factory.loginUiService() 和 factory.sourceCatalog().all()；删除页面私自组装 Rhino runtime 与 Cookie/脚本存储桥接。登录 UI state/form/login JSON 仍按原有 app-private preferences 保存，LoginSession store 继续使用同一持久化偏好后端。
- 真实调用链：SourceCatalogActivity → SourceLoginUiV2Activity → BadcatRuntimeBootstrap → 单一 BadcatReadingEngineFactory → 当前已安装 SourceScriptRuntime → LegadoSourceLoginUiV2Service.render/dispatchAction/checkLogin；同一 source catalog 用于 source lookup，登录脚本写入的 login headers/Cookie 与后续 Search/Detail/TOC/Content 共享生产 host。
- 回归源码：扩展 BadcatReadingEngineFactoryNestedAjaxHostContractTest.loginUiV2ActivityBorrowsTheApplicationHostRuntimeAndCatalog，断言 Activity 使用组合根 factory/service/catalog，且不再构造 RhinoSourceScriptRuntime 或独立 FileBookSourceCatalog。源码已补，NOT RUN。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：LOGIN UI V2 ACTIVITY REUSES PRODUCTION HOST + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 448｜第六项 — Android 宿主必须复用唯一 Legado 引擎运行时

- 日期：2026-12-22；承接记录 447；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：`BadcatRuntimeBootstrap.ensure()` 虽在应用启动时创建引擎，但搜索、详情、目录、收藏、封面缓存、在线导入和加书架等生产入口又各自 `BadcatReadingEngineFactory(...).create()`。每次 create 都重新安装进程级 `AnalyzeUrlHttpRuntime`、替换 `BadcatReadingEngineRegistry` 与 Rhino task runtime；各页面和后台任务因此可能在同一进程中使用不同请求/脚本/Cookie 组合根。SourceCatalogActivity 还单独构造 Login UI Rhino runtime 与 BookSourceCatalog，未复用引擎当前的源上下文。
- 修复：`BadcatRuntimeBootstrap` 改为进程级同步初始化并持有唯一 factory/engine；`BadcatReadingEngineFactory.create()` 幂等缓存唯一 `SourceReadingEngine`。搜索、详情、目录、收藏、封面加载、净化、在线导入和外部加书架入口统一借用 bootstrap；目录页复用同一 FileBookSourceCatalog。Login UI v2/checkLogin 改用组合根实际安装的同一个 SourceScriptRuntime。Search 与 TOC 服务共用同一个 InitialTocResponseStore。引擎仍由应用进程持有，Activity 销毁不再隐式替换或退休共享运行时。
- 真实调用链：应用启动/冷启动任务 → BadcatRuntimeBootstrap → BadcatReadingEngineFactory → 单一 SourceReadingEngine → 共享 SourceHttpGateway/SourceScriptRuntime → Search/Detail/TOC/Content services；在线导入、封面与登录检查借用同一宿主运行时。引擎内部 search→detail→TOC→chapter 的既有 SourceReadingEngineTest 继续作为数据链回归。
- 回归源码：扩展 BadcatReadingEngineFactoryNestedAjaxHostContractTest，锁定工厂幂等、宿主单例、全部生产入口不再直接构造 factory、Login UI 共用脚本 runtime 及四阶段服务共享 gateway/runtime；新增 BadcatRuntimeHostAndroidTest，使用真实 Application Context 验证 factory、engine 与全局 Registry 的对象身份一致。源码已补，NOT RUN。
- 范围边界：只关闭 Android 宿主组合根与引擎生命周期断裂；不改第一类 UI 外观、不改第二类阅读器分页/排版、不改变 pinned Legado 规则语义。PoC-3 中仍受门禁约束的 nested WebView/相关能力继续 fail-closed，不因宿主单例化而开放。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。第 1–5 项此前回归源码的 NOT RUN 状态不变。
- 状态：PROCESS-SCOPED HOST COMPOSITION + IDEMPOTENT ENGINE + SHARED LOGIN SCRIPT RUNTIME + HOST REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 447｜第五项 — needSave=false 单章入口仍须校验章节归属

- 日期：2026-12-22；承接记录 446；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：记录 445 已在公开单章入口校验 Book/BookSource 归属，但 BookChapter.bookUrl 的归属检查此前依赖 BookHelp.contentSaveToken()；调用方传 needSave=false 时不会获取 token，因此可能把其他书籍的章节交给当前书源执行正文规则。
- 修复：WebBook.getContentAwait() 无条件先校验 book.bookUrl 非空且 bookChapter.bookUrl == book.bookUrl，再校验 Book/BookSource 归属；两个门禁均先于 token 获取、needSave 分支和 JS/普通规则分派。needSave=false 的不保存语义保持不变。
- 回归源码：LegadoBookContentProcessorContractTest 新增 publicSingleChapterEntryRejectsForeignChapterEvenWhenPersistenceIsDisabled，锁定章节归属门禁先于 token 获取、保存开关和规则执行。源码已补，NOT RUN。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：UNCONDITIONAL SINGLE-CHAPTER OWNERSHIP GATE + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 446｜第五项 — 正文缓存身份必须绑定目录章节序号

- 日期：2026-12-22；承接记录 445；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：`ChapterContentCache` 只接收 sourceId/bookUrl/chapterUrl，文件缓存也只按 URL 生成 SHA-256 键；Legado 正文 read-through 同样仅按 URL 查找 BookChapter。目录章节的稳定身份还包含书内 index，目录更新、同 URL 多章节或 Room 冲突替换后，URL-only 键可能把其他 index 的缓存正文交给当前章节。原有 URL 歧义检查只观察当前 DAO 行数，无法表达请求本身的 index。
- 修复：将 chapterIndex 贯穿 ChapterContentCache get/put、SourceChapterContentService 与 FileChapterContentCache；新文件键包含 sourceId/bookUrl/chapterIndex/chapterUrl；Legado 批量正文只接受 DAO 中 index 与 URL 同时精确匹配的非卷章节。移除全局 URL 歧义拒绝，使不同 index 的普通缓存互不覆盖。旧 URL-only 文件仅在 DAO 能唯一证明 index/URL/书籍/书源归属时迁移，迁移成功后删除旧键；新写入成功后同样清理旧键，保留 JSON 缓存格式、TTL、AtomicFile 和容量上限。
- 回归源码：SourceChapterContentServiceTest 锁定 cache get/put 透传 chapterIndex；LegadoBatchContentReaderCacheContractTest 锁定相同 URL 不同 index 生成不同文件键、批量正文精确 index 匹配和安全 legacy 迁移。源码已补，NOT RUN。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：CHAPTER-INDEX CACHE IDENTITY + EXACT LEGADO READ-THROUGH + SAFE LEGACY MIGRATION + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 445｜第五项 — 单章正文入口与最终保存边界校验书源归属

- 日期：2026-12-22；承接记录 444；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：批量正文入口 WebBook.getContentBatchAwait() 和 BatchContentContext.createWithTokens() 已要求 Book.origin == BookSource.bookSourceUrl，但公开单章 WebBook.getContentAwait() 在获取请求 token/执行书源规则前未做同等校验；带 BookSource 的 BookHelp.saveContent() 最终持久化重载也只校验章节所属 Book。错误书源组合可执行另一来源的正文规则，并尝试写入当前 Book 的缓存。
- 修复：单章 WebBook 入口在 token 获取和规则执行前拒绝空书源 ID 或 Book.origin 不匹配；BookHelp source-aware 保存重载在创建/使用 token、写正文及发布 SAVE_CONTENT 前再次执行同一身份校验。保留无 BookSource 的本地/内部缓存重载语义，不改变有效书源规则、缓存文件格式、token owner 或事件载荷。
- 回归源码：扩展 LegadoBookContentProcessorContractTest，分别锁定 WebBook 单章入口与 BookHelp 最终保存边界均先于 token 获取执行 source identity guard；扩展 BookHelpInstrumentedTest，断言错源保存返回 false、不产生缓存正文、不发布 SAVE_CONTENT。同步修正有效 source-aware 测试夹具的 Book.origin，使原有测试继续验证其目标分支。
- 验证边界：回归源码已补，未运行；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：SINGLE-CHAPTER SOURCE OWNERSHIP GATE + FINAL PERSISTENCE SOURCE GATE + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 444｜第五项 — 校正批量正文任务登记与 SAVE_CONTENT 消费边界

- 日期：2026-12-22；承接记录 443；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 清单审计：当前 main 的总完成清单、第三类索引、quick-start 与 CI 摘要均已记录 442/443，但第三类任务登记文件停留在 441；任务登记因此遗漏最新两项生产修复。CI 摘要还重复列出 438–440 状态，并保留“419 没有专门 DAO 失败测试”的过期描述，与记录 430 已添加的故障注入回归及当前测试源码冲突。
- 核对：已确认 BookHelpInstrumentedTest.committedBodyRemainsReadableWhenChapterMetadataUpdateThrows 已注入 chapterMetadataUpdater 异常，断言正文保存成功、token 仍有效且正文可读；不重复添加该测试。SAVE_CONTENT 在当前仓库只有测试注册者，没有生产订阅者；固定上游的 CacheActivity、ChapterListFragment、SearchContentActivity 消费者不在当前坏坏猫 UI 树中。阅读器批量正文通过 BookHelp 持久化和 FileChapterContentCache read-through 直接消费，不依赖 UI 事件刷新。
- 处理：将记录 442/443 补入第三类任务登记；清理 CI 摘要重复段落并把 record 420 历史状态标题校正为 Previous status；将记录 419 的测试状态改为“记录 430 已补专门故障注入回归，源码 NOT RUN”。明确当前无生产 SAVE_CONTENT 订阅者是缺少对应缓存状态 UI 的范围边界，不为第五项虚构无效观察者；未来如实现目录/缓存管理 UI，再由对应 UI 类接入。
- 验证边界：仅做 GitHub 源码/文档静态审计与文档同步；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：TASK REGISTER + CI SUMMARY RECONCILED; NO NEW PRODUCTION CODE; REGRESSION SOURCES NOT RUN.

### 第三类专属编号 443｜第五项 — 批量缺章身份校验必须先于熔断与预留保留

- 日期：2026-12-22；承接记录 442；起始 main HEAD：882ab5472444f849fd549dbd5df42e8f589afa00；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：阅读器预取先用原始 `missing.size >= candidates.size` 判断书源不支持批量，随后才校验返回缺章是否属于本次候选。重复、外书或伪造缺章条目可能放大原始数量，误触发会话熔断；全部条目身份无效时，`batchCompleted=true` 又会阻止 finally 回收所有候选预留，导致合法后续请求被永久跳过。
- 修复：删除未经校验的原始数量熔断；先按本批 index、URL、bookUrl 过滤并按 index 去重，再仅以有效缺章数量判断全量缺章熔断。有效缺章为空时不熔断，主动释放全部候选预留，允许后续批次重试。有效全量缺章仍维持当前会话熔断；部分缺章继续走记录 442 的单章兜底及失败释放逻辑。
- 回归源码：扩展 `SourceBookActivityBatchPrefetchContractTest`，断言原始 missing 数量不再决定熔断、有效缺章数量才决定熔断、空有效缺章释放候选预留。
- 验证边界：回归源码已补，未运行；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：VALIDATED-MISSING-IDENTITY BEFORE CIRCUIT BREAKER + INVALID-RESPONSE RESERVATION RELEASE + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 442｜第五项 — 部分批量缺章的单章兜底失败必须释放预留

- 日期：2026-12-22；承接记录 441；起始 main HEAD：9d065f1407f9852c6c82823910f0433f009cb2a8；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：阅读器批量预取成功后，`batchCompleted` 会阻止外层统一回收候选预留；但部分缺章随后走 `engine.chapterContent()` 单章兜底，原实现忽略其 `EngineResult`。兜底返回 Failure 时，缺章 index 仍留在 `batchPrefetchScheduledChapterIndexes`，同一阅读会话后续滚动预取会永久跳过这些章节，无法重试瞬时失败。
- 修复：先按请求章节 index、URL、bookUrl 校验批量返回的缺章并按 index 去重；逐章执行普通兜底，仅 `EngineResult.Success` 才保留预留。Failure、异常或协程取消时，在 finally 中释放尚未成功兜底的 index；完整批量缺章的会话级 circuit breaker 保持不变。
- 回归源码：扩展 `SourceBookActivityBatchPrefetchContractTest`，锁定缺章身份校验/去重、成功兜底保留预留及未成功兜底释放预留。回归源码已补，未运行。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PARTIAL-BATCH FALLBACK RESERVATION LIFECYCLE FIX + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 441｜第五项 — 无可用批量规则时停止重复预取探测

- 日期：2026-12-22；承接记录 440；起始 main HEAD：d96dd0ab2ec1fce3df12ba87c1efe7b3ee4c4bfc；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核：记录 440 将成功但全量缺章的响应视为当前书源没有可用批量结果，并保留本批次预留，避免同一批重复请求；但阅读器后续翻章会产生新的 index，仍会对每个新窗口再次调用同一无效批量入口，形成逐章重复探测。
- 修复：当批量调用成功但返回全部候选章节均未保存时，设置当前阅读会话级的 `batchPrefetchUnsupported`；后续不再调批量接口，仍保留正常单章前台加载。部分缺章和全部保存的成功结果不触发该禁用标记；批量请求失败仍按记录 440 释放预留，允许后续重试。
- 回归源码：扩展 `SourceBookActivityBatchPrefetchContractTest`，锁定全量缺章时设置会话禁用标记、后续预取入口受该标记阻止，以及 executor 拒绝路径存在预留回收。
- 验证边界：回归源码未运行；未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：UNSUPPORTED-BATCH SESSION CIRCUIT BREAKER + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 440｜第五项 — 修复阅读器滚动批量预取的候选预留丢失

- 日期：2026-12-22；承接记录 439；起始 main HEAD：0e8f896618f09dcdbb262577819d3b73e4dcd7d3；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：阅读器每次成功加载章节后，会继续预取后续最多 8 章。原实现先把候选 index 写入 scheduled 集合，再判断候选是否达到 2 章；当上一批 8 章已经预留，向前翻一章时通常只剩一个新尾章，该尾章被提前标记后又因不足 2 章退出，下一次翻章便永久跳过它。批量调用失败或 executor 拒绝时，已预留 index 也不会释放，导致后续无法重试。
- 修复：在同一集合锁内先排除已预留章节，再选取最多 8 个新候选；不足 2 章时不登记任何 index，使尾章可与下一章组成后续批次。只有成功预留后才入队；批量返回失败/任务异常或 executor 拒绝时释放预留，成功批量结果（包括书源不支持批量时的全量缺章结果）保留完成标记，避免重复请求。
- 回归源码：扩展 `SourceBookActivityBatchPrefetchContractTest`，锁定先过滤已预留章节、最小批量阈值不污染集合、失败/拒绝释放预留及既有缺章兜底。源码已补，未运行。
- 边界：不改变每批最多 8 章、批量返回缺章语义、单章兜底身份校验、书源规则执行顺序、阅读器 UI 或缓存 owner。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：ROLLING BATCH PREFETCH RESERVATION FIX + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 439｜第五项 — Legado 批量正文接入阅读器缓存读取链

- 日期：2026-12-22；承接记录 438；起始 main HEAD：948b4de81a4b57c2b35c0c5211d157a469b0aad1；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 已确认断链：`WebBook/BookContent → BatchContentContext → BookHelp.saveContent` 将批量正文持久化到 Legado 书籍目录；坏坏猫阅读器通过 `SourceChapterContentService → ChapterContentCache → FileChapterContentCache` 读取另一套缓存。此前两者没有消费桥接。
- 修复：`BookHelp.contentLastModified(book, chapter)` 在当前缓存 fence 下读取正文文件的实际修改时间；`FileChapterContentCache.get` 同时检查 Legado 持久化 Book/BookChapter 身份，按 sourceId、bookUrl、chapterUrl 匹配并读取 BookHelp 正文。由于当前缓存接口只传 chapterUrl，而 Legado 目录允许多个章节共用 URL，重复 URL 时整个 URL 缓存读取 fail-closed（包括普通文件缓存），唯一匹配的非卷章节才允许接入批量正文（`singleOrNull`），避免把任一章节缓存误认成另一章。仅当 Legado 正文文件比阅读器文件缓存的提交时间更新时，才把它作为 rawContent 返回，让既有 `SourceChapterContentService.cachedResult()` 继续走原有 `BookContentProcessor`，保留当前规则处理与图片锚点重建路径。旧的 Legado 缓存不会覆盖较新的阅读器缓存；没有唯一 Legado 正文时保留原文件缓存与网络兜底。
- 阅读器生产调用：`SourceChapterActivity` 在目录就绪及成功翻章后异步预取后续最多 8 个非卷章节，调用 `engine.batchChapterContent`；只对部分成功后返回的缺章执行单章兜底。全量缺章视为无可用批量结果，不额外触发多章普通网络请求。已接通真实 reader → engine → Legado batch processor → BookHelp persistence → FileChapterContentCache read-through → ContentProcessor 展示链。
- 回归源码：新增 `LegadoBatchContentReaderCacheContractTest` 与 `SourceBookActivityBatchPrefetchContractTest`，覆盖缓存桥接、身份/歧义保护、时间比较、批量预取调用及部分缺章兜底。未运行。
- 边界：没有改变批量书源规则、token 生命周期、持久化写入所有权、阅读器 UI、单章请求行为、缓存格式或 TTL；未引入第二份 DAO/缓存目录。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH-TO-READER CACHE READ BRIDGE IMPLEMENTED; REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 438｜第五项 — 兜底章节与 Rhino 可变对象引用隔离

- 日期：2026-12-22；承接记录 437；起始 main HEAD：502a15c381e17f0a71d2d49c62ac364374688d8b；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：普通源 `BookContent.analyzeContentBatch()` 与 JS 源 `JsSourceBook.getContentBatchAwait()` 都在 `finally` 中关闭批次上下文，随后调用 `missingChapters()` 返回单章兜底列表。批次章节对象同时暴露给 Rhino/JS；关闭上下文只阻止迟到的缓存回调，不会冻结已暴露的 `BookChapter` 引用。原实现虽然先恢复 `bookUrl/index`，但仍把原对象引用交给调用方；迟到异步回调仍可能在返回后修改身份字段或标题，进而污染 `LegadoBookContentProcessor` 的缺章索引映射及后续单章重试参数。
- 修复：继续恢复 DAO-backed 原对象的稳定 `bookUrl/index`，但 `missingChapters()` 现在按身份快照生成浅拷贝，并在拷贝时强制写入稳定身份字段。返回给单章兜底的对象不再与 Rhino 可见的原对象共享引用；其他章节元数据按收集时的值保留。
- 回归源码：新增 `missing chapter fallback is detached from late Rhino mutations`，覆盖关闭上下文、原对象身份字段已被污染、收集兜底后迟到回调再次修改原对象的场景；断言兜底对象引用独立且 bookUrl/index/title 不受后续修改影响。回归源码已补，未运行。
- 边界：仅浅拷贝兜底章节，不深拷贝章节内部数据；不改变批量书源函数签名、token 版本/所有权、缓存 owner、普通单章处理规则或 pinned 上游语义。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：DETACHED FALLBACK CHAPTER SNAPSHOT + LATE-MUTATION REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 437｜第五项 — 固定书源可变章节对象的身份字段

- 日期：2026-12-22；承接记录 436；起始 main HEAD：58cf8f042b19e92546a5ad05683d5a329ba0c60b；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：第 435 项只将 Rhino 可见 List 与内部 List 分离，但 List 元素仍是同一批 BookChapter 对象；该 pinned 数据类的 bookUrl/index 均为 var。AnalyzeRule.evalJS 将章节对象直接暴露给书源 JS。脚本修改某章 index 为另一章 index 后，原 resolveChapter 依据实时字段查找，可能把回调重绑定到错误章节；修改 bookUrl/index 也会污染 missingChapters，生产 processor 随后按返回 index 计算兜底集合，可能漏掉章节。
- 修复：在 BatchContentContext 创建时用 IdentityHashMap 按对象引用记录不可变 (bookUrl,index) 快照，并建立按快照 index 的 canonical 映射。原批次对象若身份字段被改动，对象回调和 URL 回调均 fail-closed；外部副本仅在字段与稳定身份匹配时接受。saved 状态和 token 查找使用快照 index。missingChapters 返回兜底前恢复原始 bookUrl/index，仅恢复身份字段，不改 title/url/tag 等可变元数据。 正文替换与 BookHelp 持久化使用带稳定身份字段的请求局部副本，避免身份校验后并发脚本再次修改原对象而改变缓存键。
- 回归源码：新增 mutable chapter identity fields cannot rebind batch membership，分别修改脚本可见对象的 index 和 bookUrl，断言不会解析到同批另一章或外书，且兜底列表恢复原始身份字段。源码已补，未运行。
- 边界：不深拷贝 BookChapter，不改变其非身份元数据可变语义、URL 唯一性规则、token 版本算法、缓存 owner、普通/JS 源函数签名或 pinned 上游分派。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：IMMUTABLE BATCH CHAPTER IDENTITY SNAPSHOT + RHINO MUTABLE-FIELD REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 436｜第五项 — 所有正文缓存入口校验章节所属书籍

- 日期：2026-12-22；承接记录 435；起始 main HEAD：2e30f4c794bce173e54d6a5aa172b00623dd49f5；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：BookHelp.contentSaveKey() 以传入 Book.bookUrl + BookChapter.index 生成缓存键，但 hasContent/getContent/saveContent/saveText/delContent/contentSaveToken 与 removeSameTitle/setRemoveSameTitle 均未一致校验 BookChapter.bookUrl。外书同 index 的章节对象可被绑定到当前 Book 的缓存键，进而误读、覆盖或删除当前书籍正文/去重标记；批量入口已有身份校验，但单章 WebBook/BookHelp 公共入口仍有缺口。
- 修复：新增统一 belongsToBook(book, chapter)；读操作对错配返回 null/false，写入与删除/去重操作 fail-closed，token 创建对错配抛出 IllegalArgumentException；两个 saveContent overload 在签发 token 前拒绝错配，避免产生无效租约。保留 BookChapter 的可变标题、URL 等模型语义，不改变缓存键格式与唯一 BookHelp 写入 owner。
- 回归源码：新增 Android 回归，以同 index/URL/title 的外书章节验证 token 创建、两种 saveContent、两种 getContent、hasContent、saveText、delContent 与去重标记均不能触碰当前书缓存；原书正文及 token 仍保持有效。源码已补，未运行。
- 边界：不改变目录批量分派、token version 算法、AtomicFile 提交、DAO 更新、EventBus、UI 或本地原始数据。
- 验证边界：未运行 Gradle/JUnit/Android instrumentation/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BOOK-CHAPTER CACHE IDENTITY GUARD + CROSS-BOOK COLLISION REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 435｜第五项 — 隔离 Rhino 暴露的章节集合与内部批次快照

- 日期：2026-12-22；承接记录 434；起始 main HEAD：4f057d4f8005fb7b101061a5735b60d875adefa8；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：AnalyzeRule.evalJS() 将 batchContext.chapters 直接绑定为 Rhino 脚本的 chapters。记录 434 虽复制了构造入参，但内部成员集合仍与该公开属性共用同一个 List；脚本通过 Java List 的 clear/remove 等方法可改变上下文成员，而 chaptersByUrl 与 request token Map 已在构造时建立，造成成员、URL 解析、missing fallback 与 token 身份集合分离。
- 修复：新增私有 batchChapters 作为内部成员快照；公开 chapters 改为独立浅拷贝，继续保留 Rhino 可见的 List 形态和同一批 BookChapter 对象引用。URL 索引、对象解析、成员判断、missingChapters 全部只读取内部快照；不深拷贝 BookChapter，不改变其标题/图片等可变元数据语义。
- 回归源码：新增 rhino exposed chapter list mutation cannot alter batch membership，模拟 AnalyzeRule 绑定值被脚本调用 clear()，断言内部 missingChapters 与 resolveChapter 仍保持原批次。源码已补，未运行。
- 边界：不改变 saveTokens、ContentSaveFence、BookHelp 唯一缓存 owner、书源批量函数签名、重复 URL/index 语义或 UI；JS 源函数收到的原始 chapters 参数不变。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：RHINO-VISIBLE LIST DETACHED FROM INTERNAL BATCH MEMBERSHIP + REGRESSION SOURCE ADDED; NOT RUN。

### 第三类专属编号 434｜第五项 — 批量上下文固定章节与令牌集合快照

- 日期：2026-12-22；承接记录 433；起始 main HEAD b7e32370b000576e34c6c402665b1a3907f65530；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：BatchContentContext 构造时 chaptersByUrl 已按传入章节列表建立快照，但公开 chapters 属性仍引用调用方原始 List；savedIndexes/missingChapters/belongsToBatch 后续继续读取该可变列表。调用方若传入 MutableList 并在请求期间清空/替换元素，目录映射、章节成员校验和缺失章节结果会彼此不一致。saveTokens 同样直接保留调用方 Map，外部清空可导致 close 漏释放已取得的 request lease。
- 修复：构造时分别复制 chapters 与 saveTokens；上下文从创建到 close 始终使用同一批章节成员快照和令牌所有权快照。对外保留只读 List/Map 使用形态，不改变构造参数名或批量行为。
- 回归源码：新增可变章节列表和可变令牌 Map 的外部清空回归，断言 missingChapters/resolveChapter 仍使用原批次，close 仍释放原 token。源码已补，未运行。
- 边界：仅固定 BatchContentContext 对调用方集合的所有权；不深拷贝 Book/BookSource/BookChapter 模型，不改变章节 index 身份、重复 URL 语义或缓存 owner。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH CHAPTER/TOKEN COLLECTION SNAPSHOTS + MUTABLE INPUT REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 433｜第五项 — 关闭后的有效章节回调必须被拒绝

- 日期：2026-12-22；承接记录 432；起始 main HEAD：ef1107fa79ce574284be3e3e4c8561c221e9dc6d；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 任务类型：局部回归覆盖补齐，不预设生产代码缺陷。
- 复核发现：记录 432 的关闭后回调断言使用了不属于批次的章节；即使移除 markSaved() 的 closed guard，也会因 belongsToBatch() 拒绝而通过，未独立证明有效批次成员的迟到回调被关闭状态拒绝。
- 目标：新增独立回归，使用 close 前后完全相同且属于本批次的章节；close 后调用 markSaved，断言 isSaved=false、savedCount=0、missingChapters 仍包含该章节。
- 允许修改：仅 app/src/test/java/io/legado/app/model/BatchContentContextTest.kt；本任务注册文件；03-LEGADO-RUNTIME-INDEX.md；docs/LEGADO-CORE-QUICK-START.md；03-LEGADO-CI-SUMMARY.md；docs/project-completion-checklist.md。
- 禁止：不改生产 BatchContentContext/BookHelp/ContentSaveFence；不改 Gradle、依赖、workflow、CI；不运行测试/编译/构建/APK/设备/真实书源；不访问服务器；不触碰原始 APK/原始数据。
- 风险：测试必须使用 close 前后完全相同且属于本批次的 BookChapter，避免身份 guard 掩盖 closed guard；不得把测试源码添加误报为已验证。
- 实现：新增独立回归 `closed batch rejects late markSaved for a valid member chapter`；close 后对有效成员调用 markSaved，断言 isSaved=false、savedCount=0、missingChapters 仍保留该章节。
- 状态：IMPLEMENTED / SOURCE REGRESSION ADDED / NOT RUN；生产源码未改，未运行任何验证。

### 第三类专属编号 432｜第五项 — 批次 saved 状态必须绑定本批章节身份

- 日期：2026-12-22；承接记录 431；起始 main HEAD f9918803e6a85b27ae53300afb36c0c5ec6e84c6；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：BatchContentContext.resolveChapter/saveContent 已按 bookUrl + 本书内 index 解析章节；但公开 markSaved() 和 isSaved() 仅按 index 读写 savedIndexes。外书同序号或本批次不存在的章节对象可被标记为已保存，导致本批次真实章节从 missingChapters 中消失，或外来对象被误报已保存。
- 修复：新增 belongsToBatch()，要求章节 bookUrl 属于当前 Book 且 index 确实存在于本批次；markSaved 对外书/未知章节及已关闭上下文的迟到标记 fail-closed，isSaved 对非本批章节始终返回 false。保留同书 URL 刷新按 index 识别的既有语义。
- 回归源码：覆盖外书同 index、同书但不在本批次的 index、正常本批章节，以及 close 后迟到 markSaved 不得改变状态。源码已补，未运行。
- 边界：仅收紧本地 BatchContentContext 状态账本；不改变 cacheContent 回存、token 生命周期、重复 URL 判定或 pinned WebBook 规则。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH SAVED-STATE BOOK/CHAPTER IDENTITY GATE + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 431｜第五项 — 缓存租约入口再次绑定书籍与书源身份

- 日期：2026-12-22；承接记录 430；起始 main HEAD c0af7ec920548b7738702b64fe82ae18b9040177；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：记录 428 已在公开 WebBook.getContentBatchAwait 校验 Book.origin == BookSource.bookSourceUrl；但 BatchContentContext.withRequestTokens/createWithTokens 是实际取得 request-start token 的独立入口，允许直接调用。其原有 guard 只校验 Book/BookChapter 归属，未校验 BookSource，故绕过 WebBook 时仍可为跨书源组合取得缓存租约。
- 修复：在 createWithTokens 获取任何 token 前，对非空批次要求 BookSource.bookSourceUrl 非空且与 Book.origin 精确相等；空批次仍不获取 token，既有空批次 no-op 行为保留。与 WebBook 公共入口及生产 LegadoBookContentProcessor 的身份契约保持一致。
- 回归源码：新增三种拒绝场景：BookSource URL 不匹配、BookSource URL 为空、Book.origin 不匹配；逐项断言 tokenFactory 调用次数为 0。源码已补，未运行。
- 上游边界：pinned WebBook 仍按原普通源/JS 源分派；此处闭合的是 Badcat 生产 processor 与 WebBook 已采用的持久化 Book/source 身份边界，不改变 pinned 正文规则或批量分派语义。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PRE-LEASE BOOK/BOOKSOURCE IDENTITY GATE + THREE CASES REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 430｜第五项 — 元数据 DAO 失败不得反转正文缓存提交

- 日期：2026-12-22；承接记录 429；起始 main HEAD 75e91ed30905efe181730391e666a72216c6d49f；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 已知缺口：记录 419 将正文 AtomicFile/fence 提交与附属 Room 章节元数据更新分离，并在元数据异常时记录日志；但此前没有专门注入 DAO 异常的回归，无法锁定“正文已提交、DAO 失败仍返回成功且正文可读”的契约。
- 修复：将章节元数据写入委托给 BookHelp 内部可替换的 chapterMetadataUpdater；生产默认仍调用原 Room DAO，异常仍只记录，不改变正文文件提交结果。该注入点仅用于精准回归，不改变生产数据 owner。
- 回归源码：新增 Android instrumentation 回归，注入抛错的元数据 updater，断言 saveContent 返回成功、token 仍有效且正文可读；测试源码已补，未运行。
- 边界：不改变 DAO schema、正文 AtomicFile、缓存 token/fence、SAVE_CONTENT 事件或 pinned 上游正文格式。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：METADATA DAO FAILURE INJECTION + COMMITTED BODY READBACK REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 429｜第五项 — 缓存文件名快照与读取/删除操作原子化

- 日期：2026-12-22；承接记录 428；起始 main HEAD fe48ffac50e76dda8c0cc3d61a05c1dc8e929dd8；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链：BookHelp.hasContent/getContent/delContent 原先先在 fence 锁外读取 contentSaveFileName，再分别检查、读取或删除文件。并发 saveText/章节标题变更可先提交新文件名映射，旧文件仍存在时，getContent 可能读回旧正文；delContent 也可能删除旧文件而遗漏新映射指向的文件。
- 修复：ContentSaveFence.withCurrentFileName 在同一同步临界区解析映射/回退文件名并执行操作回调；hasContent、无 token getContent、delContent 均使用该入口。delContent 内部 replace 在同一 monitor 上可重入，文件删除与映射失效保持原子；移除已无调用者的裸文件名快照 helper。
- 回归源码：新增并发回归，锁定文件名选择与操作回调期间 replace 必须等待，回调结束后才发布新映射。源码已补，未运行。
- 风险与边界：避免缓存文件名更新与非 token 读/删之间出现过期快照；token-backed getContent 原有临界区不变，不改变缓存文件名、格式或唯一 owner。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：FILENAME SNAPSHOT + READ/DELETE OPERATION ATOMICITY + CONCURRENCY REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 428｜第五项 — WebBook 批量入口绑定书源与书籍归属

- 日期：2026-12-22；承接记录 427；起始 main HEAD 242a08c8b1ea996a05e09485c477ca384d2416cb；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：LegadoBookContentProcessor 已要求持久化 Book.origin == 请求 source.id；但公开 WebBook.getContentBatchAwait 只验证章节 bookUrl 属于 Book，没有验证 Book 本身是否属于传入 BookSource。直接调用该入口可将另一书源的 Book/章节交给当前 BookSource 的正文规则执行。
- 修复：WebBook 在普通源/JS 源分派前同时要求 bookSource.bookSourceUrl 非空且 book.origin 与之完全相等；空批次仍先返回 emptyList，不改变既有 no-op 语义。错误输入 fail-closed，不获取缓存 token、不执行书源脚本。
- 回归源码：扩展 LegadoBookContentProcessorContractTest，验证 source identity guard 位于普通/JS 分派之前。源码已补，未运行。
- 上游边界：复用当前项目 LegadoBookContentProcessor 已有的 Book.origin/source.id 精确身份契约；不改变有效书源的规则、批量分派或缓存 owner。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BOOK-TO-SOURCE IDENTITY GUARD + CONTRACT REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 427｜第五项 — 缓存租约工厂独立校验章节归属

- 日期：2026-12-22；承接记录 426；起始 main HEAD efe0d63ab8d38d16ccd641db674cfcc19e60bf66；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：记录 426 在公开 WebBook 入口增加了章节校验，但 BatchContentContext.withRequestTokens/createWithTokens 仍是实际 request-start cache lease 获取边界；普通/JS 批量内部入口或未来调用方可绕过 WebBook，直接为外书章节取得当前 Book 的 token。
- 修复：createWithTokens 在 tokenFactory 首次调用前验证 book.bookUrl 非空，并验证每个章节均属于该书、URL 非空且不是卷标题。保留现有重复 index 的去重 lease 语义（记录 413），不在该层擅自改变上下文测试/调用契约。
- 回归源码：新增跨书章节在 tokenFactory 调用次数为 0 时被拒绝的测试；NOT RUN。
- 约束：WebBook 仍负责公开入口拒绝重复 index；BatchContentContext token factory 负责最后一道书籍归属/正文行校验，避免缓存租约被错误书籍持有。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PRE-LEASE BOOK/CHAPTER OWNERSHIP GATE + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 426｜第五项 — WebBook 公共批量入口校验书籍归属与章节身份

- 日期：2026-12-22；承接记录 425；起始 main HEAD a9ff396f22c99426d9f5c23ad44f365e85850883；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链复核：SourceChapterContentService.loadBatch 已拒绝跨书、空 URL、卷标题和重复 index；LegadoBookContentProcessor 也核对数据库章节归属。但 pinned WebBook.getContentBatchAwait 是公开的普通/JS 共用入口，空批次 guard 之后直接按源类型分派，未独立保护调用方。直接调用该入口可将跨书章节送入 BatchContentContext 并取得当前书籍的缓存 token。
- 修复：WebBook 在源类型分派前统一拒绝空 bookUrl、bookUrl 不匹配、空章节 URL、卷标题和重复 index；空列表仍保持无操作返回。两种书源类型共用同一入口约束，异常 fail-closed，不触碰缓存 token 或脚本执行。
- 回归源码：扩展 LegadoBookContentProcessorContractTest，锁定空批次和身份/唯一性 guard 均先于普通/JS 分派。测试源码已补，NOT RUN。
- 上游边界：保留 pinned WebBook 普通源/JS 源分派、规则执行、批次切片和 java.cacheContent 缓存 owner；不改 SourceChapterContentService 既有校验。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PUBLIC BATCH ENTRY BOOK/CHAPTER IDENTITY GUARD + CONTRACT REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 425｜第五项 — 批量回存拒绝跨书籍同序号章节对象

- 日期：2026-12-22；承接记录 424；起始分支 main；起始 HEAD 87ae8caa3edeaf43e6a287802cc155540acfc012；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 调用链：JsExtensions.cacheContent() 解包 Rhino Wrapper 后，将章节对象传入 BatchContentContext.saveContent()；resolveChapter() 原先只按 index 查找当前批次章节。不同书籍都可能有相同 index，外来/过期章节对象因此可能被误绑定到当前书籍的章节并写入错误正文。
- 修复：章节对象必须先满足 identifier.bookUrl == book.bookUrl，候选章节也必须属于当前书籍，再按本书内 index 匹配。仍不比较 URL，以保留同一本书目录刷新后 URL 变化但章节 index 身份不变的既有语义。
- 回归源码：新增跨书籍同 index 对象必须拒绝的测试；新增同书籍同 index、URL 已变化的旧快照仍解析到当前批次章节的测试。未运行。
- 允许文件：app/src/main/java/io/legado/app/model/BatchContentContext.kt、app/src/test/java/io/legado/app/model/BatchContentContextTest.kt、第三类索引/任务登记/quick-start/完成清单/CI 摘要及 docs/audits/legado-model-runtime-boundary.md。
- 风险与边界：防止批量回调跨书籍串章；不改变 URL 字符串的唯一匹配规则、同书 index 身份、批量执行、token owner 或缓存文件格式。
- 退出条件：跨书对象拒绝；同书 URL 变化仍按 index 匹配；普通 URL 歧义/重复 URL 行为不变；生产 token owner 不变。
- 验证边界：只更新源码与回归源码；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BOOK-OWNED CHAPTER OBJECT IDENTITY GUARD + TWO REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 424｜第五项 — 批量上下文令牌释放器与 Fence 所有权一致

- 日期：2026-12-22；承接记录 423；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 423 将 `BookHelp.releaseContentSaveToken()` 收紧为只接受 BookHelp 自己的 Fence 签发令牌；但 `BatchContentContext.createWithTokens()` 的测试注入点允许测试用 tokenFactory 构造假令牌，close 与构造失败回滚却仍硬编码调用 BookHelp 全局释放器。该全局 Fence 正确拒绝外来令牌，导致测试假令牌无法按测试预期释放。
- 修复：将 token releaser 与 token factory 一并注入批量上下文；生产默认仍绑定 `BookHelp::releaseContentSaveToken`，close 和 token 获取失败回滚共用同一个释放器。测试假令牌显式提供对应的测试释放器，不再借用生产 Fence 释放外来令牌。
- 回归源码：更新重复 index 单租约关闭与部分 token 获取失败回滚两项测试，显式验证测试释放器接收已创建令牌；生产默认释放路径保持不变。测试源码已补，未运行。
- 边界：仅修正批量上下文的令牌所有权注入一致性；不改变生产缓存 owner、请求 lease 语义、批量规则或 pinned 上游正文行为。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：TOKEN FACTORY/RELEASER OWNERSHIP ALIGNED; TEST FIXTURES USE THEIR OWN RELEASE OWNER; NOT RUN.

### 第三类专属编号 423｜第五项 — 跨 Fence 释放与读缓存回写权限收口

- 日期：2026-12-22；承接记录 422；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因一：记录 420 的 `release(token)` 先把 token 的 released 标志置位，再检查当前 fence 是否拥有该 token。若错误地由另一个 fence 收到该 token，会在未移除原 owner lease 的情况下永久撤销其有效性，造成活动租约泄漏。
- 根因二：`BookHelp.readContent()` 为 EPUB 修复/本地 EPUB 物化构造未登记的同 key/version token，再调用 key/version 写入重载；这条路径绕过了记录 420 的身份门禁。该路径是读缓存维护，不是请求 lease，必须与请求写入明确分开。
- 修复：释放前先验证 token 对象身份确属当前 fence，再执行 released CAS；token-backed 读取把原始 request token 传入 readContent 并通过 token 写门禁回写；无 token 的 read-through 维护写入改走专用方法，仅在该章节没有活动请求 lease 时允许。底层 key/version 写入函数收为 private，生产调用不再存在裸 key/version token 绕过路径。
- 回归源码：新增跨 fence 释放不得撤销 owner token、重建 token 释放不得改变其自身状态、活动请求期间维护写拒绝、无活动 lease 时维护写成功四项断言；保留同 key 并发 lease 与失效回归。测试源码已补，未运行。
- 上游边界：pinned BookHelp 的 readContent 对 EPUB 修复和本地 EPUB 缓存物化使用当前缓存版本写入；本次将其映射到本地 request-token/maintenance 两种所有权入口，不改变正文内容、文件名、缓存格式或唯一缓存 owner。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：CROSS-FENCE RELEASE OWNERSHIP + EXPLICIT READ-THROUGH WRITE AUTHORITY CLOSED; REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 422｜第五项 — SAVE_CONTENT 安全派发不得被单个监听器中断

- 日期：2026-12-22；承接记录 421；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 416 已防止监听器异常反转正文保存结果，但原 `EventBus.post()` 在第一个监听器抛异常时立即中止遍历；后续监听器（包括阅读界面刷新订阅者）收不到 SAVE_CONTENT。
- 修复：保留原 `post()` 的既有抛错语义，新增 `postSafely()` 对每个监听器独立派发并收集异常；BookHelp 的 SAVE_CONTENT 改用安全派发，逐个记录失败且不阻断后续订阅者。
- 回归源码：新增 EventBusTest，注册一个抛异常监听器和一个成功监听器，断言失败被收集且后者仍收到事件。源码已补齐，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：OBSERVER-ISOLATED SAVE_CONTENT FAN-OUT + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 421｜第五项 — 批量上下文引用对跨线程 Java 回调安全发布

- 日期：2026-12-22；承接记录 420；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`BatchContentContext` 本身对可变状态使用锁，但两个实际 owner（`AnalyzeRule.batchContext`、`JsSourceEngine.batchContext`）的引用字段不是 volatile。JS 书源/规则允许异步或并发 Java 回调；仅锁住 context 内部状态不能保证其他线程及时看见 owner 发布的 context，也不能保证关闭时 null/closed 引用的可见性。
- 修复：两个 owner 的 batchContext 引用均改为 `@Volatile`；上下文内部状态仍由原有锁保护，不改变执行 owner 或生命周期。
- 回归源码：新增反射契约测试，锁定两个 owner 的 JVM 字段均具备 volatile 修饰。源码已补齐，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：CROSS-THREAD BATCH CONTEXT REFERENCE VISIBILITY FIXED + CONTRACT SOURCE ADDED; NOT RUN.

### 第三类专属编号 420｜第五项 — 缓存令牌释放必须绑定原始租约身份

- 日期：2026-12-22；承接记录 419；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码审计发现：`ContentSaveFence` 只按 key 维护活动请求计数；`release(token)` 仅检查 token 自身的 AtomicBoolean，未验证 token 是否由该 fence 实际签发。若调用链误重建出相同 key/version 的 token，它可能错误扣减另一个并发请求的 lease，并让未持久化状态提前回收；token-aware 的 `isCurrent/writeIfCurrent` 也只校验版本，未校验租约归属。
- 修复：由 fence 在同一同步临界区签发并登记完整 `ContentSaveToken`；按对象身份保存活动 lease。释放、当前性判断和 token 写入都必须匹配原始 token 实例。伪造/重建 token 既不能写入，也不能释放其他请求的租约；同 key 并发请求仍各自独立释放。
- 回归源码：更新 `ContentSaveFenceInstrumentedTest` 使用 fence 签发的 token；新增重建 token 不得写入/释放真实请求 lease 的回归，并保留并发 lease、失效、幂等释放与持久化映射测试。测试源码已添加，未运行。
- 阶段边界：这是第三类第 5 项的本地 token 生命周期归属修复；不改变 pinned 正文规则、批量分发、缓存文件格式或 BookHelp 唯一缓存 owner。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：IDENTITY-BOUND TOKEN ISSUANCE/RELEASE/WRITE GATES + FORGED-TOKEN REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 419｜第五项 — 正文文件提交不再被章节元数据更新异常反转

- 日期：2026-12-22；承接记录 418；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`BookHelp.saveContent()` 在同一个 cache-fence 写入闭包中先完成 AtomicFile 正文写入，再执行 Room `updateContentMetadata()`。若后者抛异常，`writeIfCurrent` 不会提交 filename 状态，外层把整次保存返回 false；磁盘正文可能已经落盘，批量流程却把章节认定为未保存并再次兜底。
- 修复：正文文件写入仍是 cache-fence 的提交条件；章节元数据更新改为独立的 best-effort 操作，异常单独记录，不反转已提交的正文保存结果。正文写入本身失败仍按原路径返回失败。
- 回归边界：现有 BookHelp 保存/缓存 instrumented regressions继续覆盖 token、写入与事件；本次元数据异常分支没有可注入 DAO 故障的专用测试，未将其记为已测试。源码静态检查已完成，Gradle/JUnit 未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BODY FILE COMMIT DECOUPLED FROM ANCILLARY ROOM METADATA FAILURE; NO DEDICATED DAO-FAILURE TEST; NOT RUN.

### 第三类专属编号 418｜第五项 — WebBook 批量入口对空章节统一无操作返回

- 日期：2026-12-22；承接记录 417；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 调用链复核：生产 `LegadoBookContentProcessor.processBatch()` 已在入口短路空章节；但公开的 pinned `WebBook.getContentBatchAwait()` 仍先按源类型分派。JS 实现自行短路，普通源却先调用 `getContentRule()` 并检查批量规则，导致同一空输入在普通源/JS 源表现不同，空请求可能被误报为缺少批量规则。
- 修复：WebBook 统一在源类型分派前对空章节返回 `emptyList()`，保证空批次是无网络、无令牌、无规则求值的 no-op。
- 回归源码：扩展 `LegadoBookContentProcessorContractTest`，锁定空章节 guard 存在且先于 JS/普通源分派。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：EMPTY BATCH NO-OP NORMALIZED AT PINNED DISPATCH BOUNDARY + CONTRACT SOURCE ADDED; NOT RUN.

### 第三类专属编号 417｜第五项 — 空正文不得创建缓存映射或发布保存事件

- 日期：2026-12-22；承接记录 416；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对照 pinned `BookHelp.saveContent()` 发现上游在正文为空时立即返回；当前 bool 化实现虽跳过了文件写入，却仍让 `writeIfCurrent` 提交 filename 状态并返回 true，source-aware 重载还会发布 SAVE_CONTENT。批量上下文会过滤空白正文，但单章/其他调用路径仍可能因此形成“保存成功但没有正文文件”的假映射。
- 修复：两个 saveContent 重载均在 token 获取前拒绝空字符串；不登记请求 token、不写缓存、不发布事件，保持上游空正文语义。
- 回归源码：新增空正文保存回归，断言返回 false、缓存文件/读取均为空且 SAVE_CONTENT 事件未发布。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：EMPTY BODY SAVE REJECTED BEFORE TOKEN ACQUISITION + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 416｜第五项 — SAVE_CONTENT 监听器异常不得反转已提交的正文保存结果

- 日期：2026-12-22；承接记录 415；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：当前 `EventBus.post()` 通过 CopyOnWriteArrayList 同步调用监听器且不隔离异常；source-aware `BookHelp.saveContent()` 在正文 AtomicFile 写入和缓存 fence 状态提交成功后发布 SAVE_CONTENT。若任一监听器抛出 RuntimeException，外层 catch 会把已持久化正文误报为 false，批量上下文因此不标记 savedIndexes，随后把已保存章节再次交给单章兜底。
- 修复：SAVE_CONTENT 事件发布单独捕获并记录监听器异常；返回值继续反映正文持久化是否成功，不再把观察者失败伪装成缓存写入失败。没有改变事件载荷、发布时机或缓存唯一 owner。
- 回归源码：新增批量上下文场景，故意注册抛异常的 SAVE_CONTENT 监听器，断言 saveContent 仍成功、章节被标记已保存且缓存正文可读取。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PERSISTED SAVE RESULT DECOUPLED FROM OBSERVER FAILURE + BATCH REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 415｜第五项 — JS 批量运行配置源身份二次校验

- 日期：2026-12-22；承接记录 414；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：生产批量处理器先验证持久化 BookSource JSON 的 source id，再对 JS 源执行 JsSourceConfig.extract(mainJs) 重建批量运行配置；该提取器返回的是另一份 BookSource 对象。若 mainJs 内 config.bookSourceUrl 与已持久化 source id 不一致，处理器此前仍会把这份身份不同的配置交给 WebBook/JS runtime，造成跨源请求上下文与限流身份偏移。
- 修复：在 JS 配置提取后、批量能力判断和 WebBook 分发前，再校验 executionSource.getKey() 与当前 source.id 一致；不一致时以 INVALID_SOURCE fail-closed，不启动批量规则。
- 回归源码：扩展 LegadoBookContentProcessorContractTest，锁定 JS 运行配置重建后必须进行 source identity 二次校验。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：REBUILT JS CONFIG SOURCE IDENTITY REVALIDATION + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 414｜第五项 — 释放后的缓存令牌失权与旧版本读取隔离

- 日期：2026-12-22；承接记录 413；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：412 虽然释放活动请求计数，但已释放的 ContentSaveToken 仍可通过原版本号调用 BookHelp.saveContent；此外 token 读取路径只检查 key/folder，没有在缓存读取临界区验证 token 版本，旧请求可能读到缓存清理/失效后由新请求写入的正文。
- 修复：ContentSaveFence 增加 token-aware write gate 与 isCurrent 检查；released token 无法再写入或被认定为当前请求。BookHelp 的 token 读取在同一 exclusive 临界区验证租约状态与版本，再读取对应缓存，避免失效后旧 token 读到新版本正文。普通无 token 缓存读取保持原语义。
- 回归源码：新增已释放 token 不可读/不可写，以及旧 token 不可读取新租约写入内容的 Android 集成回归。测试源码已补齐，尚未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：RELEASED TOKEN AUTHORITY REVOKED + STALE TOKEN READ ISOLATION + REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 413｜第五项 — 批次请求令牌创建去重与异常回滚

- 日期：2026-12-22；承接记录 412；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：普通源与 JS 源批量入口均通过章节 index 映射创建令牌。若批次章节含重复 index，后创建的 token 会覆盖先创建的 token，但两个都已登记为活动请求，覆盖的 token 永远不会进入 BatchContentContext.close()；若映射构建或上下文初始化中途抛异常，已创建 token 也会因 finally 尚未建立而泄漏。
- 修复：BatchContentContext.withRequestTokens() 按上下文既有章节身份规则（BookChapter.index）每个 index 只创建一个令牌；工厂将令牌获取与上下文构造放入同一异常回滚范围，任一步失败均释放此前创建的所有令牌。普通源与 JS 源统一改走该工厂，保持唯一缓存写入 owner 与原有批量规则语义。
- 回归源码：新增重复 index 只创建/释放一个令牌、令牌获取中途失败释放已创建令牌的单元测试；新增同一 ContentSaveKey 两个并发请求分别释放、首个释放不得回收另一个活动请求状态的门禁测试。测试源码已添加，未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH TOKEN ACQUISITION DEDUP + EXCEPTION ROLLBACK + SHARED-KEY LEASE REGRESSION SOURCES ADDED; NOT RUN.

### 第三类专属编号 412｜第五项 — 请求令牌租约释放与未持久化状态回收

- 日期：2026-12-22；承接记录 411；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：411 将每个章节的请求开始 token 登记进进程级 `ContentSaveFence.states`，但请求结束后没有释放登记；单章缓存命中/空规则/卷标题提前返回、批量初始化或限流/脚本异常都会留下未持久化状态。JS 批量入口的日志也位于 finally 保护范围之外。
- 修复：`ContentSaveToken` 增加原子幂等释放标记，`ContentSaveFence` 以 key 计数活动请求；单章 `WebBook.getContentAwait` 在完整 try/finally 释放，普通与 JS 批次由 `BatchContentContext.close` 释放。普通/JS 批次将日志、规则初始化和限流等待纳入 close 保护。自动创建 token 的 `BookHelp.saveContent` 重载也在 finally 释放；显式传入的 token 仍由调用方所有。
- 回收规则：无活动请求且无持久化文件名的状态立即移除；成功写入的文件名映射保留以兼容章节改名/缓存读取；清空缓存时清除失效文件名，删除单章时不保留已删除文件名。目录迁移继续保留有效映射。
- 回归源码：新增幂等释放、未写入状态回收、成功持久化映射保留测试；更新 BookHelp 集成测试的 token 所有权清理。测试源码已补齐，尚未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：REQUEST TOKEN LEASE RELEASE + UNPERSISTED STATE PRUNING + SINGLE/ORDINARY-BATCH/JS-BATCH FINALLY CLEANUP; REGRESSION SOURCES ADDED, NOT RUN.

### 第三类专属编号 411｜第五项 — 请求开始缓存令牌登记与失效/目录变更原子化

- 日期：2026-12-22；承接记录 410；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码复核发现：记录 1432 的 first-write 状态物化只覆盖已经成功写入的章节；批次/单章请求开始时取得的 token 仅读取默认 state，没有登记 key。若请求取得 token 后、首次写入前执行删章或清缓存，失效表看不到该 key，旧回调仍可能写入。另有清缓存/迁移时先失效、再在锁外删除/移动目录的窗口；只读缓存查询也不应登记请求 key。带 `BookSource` 的保存重载还忽略了 source 并漏发 pinned `SAVE_CONTENT` 事件。
- 修复：新增 `ContentSaveFence.register()`，`contentSaveToken()` 在请求开始登记 key；只读 `readContent()` 通过非登记的 state 快照取版本。全局/单书 `clearCache` 与 `updateCacheFolder` 将失效和文件系统删除/移动包在同一 `exclusive` 临界区，阻止新 token 在中间窗口注册。source-aware `saveContent(bookSource,...)` 仅在写入被 fence 接受后发布 `EventBus.SAVE_CONTENT`，并保留上游异常记录/失败返回语义。
- 回归源码：扩展 `ContentSaveFenceInstrumentedTest` 覆盖首次写入前的单书/全局失效与 exclusive 并发登记；扩展 `BookHelpInstrumentedTest` 覆盖首次写入前清缓存拒写、只读 miss 不注册、成功保存才发布事件，以及旧 token 不重复发布。测试源码已补齐，尚未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：REQUEST-START TOKEN REGISTRATION + ATOMIC CACHE INVALIDATION/MOVE + PINNED SAVE_CONTENT EVENT; REGRESSION SOURCES ADDED, NOT RUN.

### 第三类专属编号 410｜第五项 — 接通批量正文执行入口与缓存 token 持久化

- 日期：2026-12-22；承接第三类第四项记录 409；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `WebBook.getContentBatchAwait()`、普通源 `BookContent.analyzeContentBatch()`、JS 源 `JsSourceBook.getContentBatchAwait()` 与 `BatchContentContext` 已有实现，但当前引擎没有批量正文调用入口，生产 `LegadoBookContentProcessor` 也没有把持久化 Book/BookChapter 接入该调用链；批量规则和 token 持久化因此无法从统一引擎服务被调用。
- 修复：增加向后兼容的 `ReadingEngine.batchChapterContent()`，经 `SourceReadingEngine → SourceChapterContentService → BookContentProcessor.processBatch()` 到达生产处理器；处理器核对真实 Room Book/BookChapter 与原始 BookSource JSON，按 pinned `supportContentBatch()/contentBatchSize()` 分批调用 `WebBook.getContentBatchAwait()`，并仅返回未回存章节供普通单章流程兜底。JS 源先通过 pinned `JsSourceConfig` 解析 `config.maxBatchSize`，避免从原始导出 JSON 漏判 JS 批量配置。
- 持久化与生命周期：继续使用 pinned `BatchContentContext` 在批次开始时快照每章 `ContentSaveToken`，由既有 `BookHelp` 唯一写入正文缓存；删除/替换后的旧批次回调不能覆盖新内容。普通源与 JS 源的批次取消检查、限流预约均移入 `try/finally`，确保限流等待期间取消也会关闭批次上下文。
- 回归源码：新增 `SourceReadingEngineBatchContentTest`；扩展 `BatchContentContextTest`、`BookHelpInstrumentedTest` 与 `LegadoBookContentProcessorContractTest`。源码已补齐，尚未运行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：BATCH ENGINE ENTRY + PINNED WEBBOOK DISPATCH + REQUEST-START CACHE TOKEN/PERSISTENCE + CANCELLATION-SAFE CONTEXT CLEANUP; REGRESSION SOURCES ADDED, NOT RUN.

### 第三类专属编号 409｜第四项 — 恢复指定章节时清除并发排队的默认首章请求

- 日期：2026-12-22；承接记录 408；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：恢复目标章节的详情页目录加载期间，用户仍可点击“开始阅读”并设置 `pendingStartReading`；目录完成后指定章节优先打开，但若不清理该标志，后续目录重绘可能再触发一次默认首章打开。
- 修复：消费恢复目标 URL 时同步清除 `pendingStartReading`，确保指定历史/书签章节与排队的默认首章请求互斥。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定恢复目标分支清除默认首章排队状态。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：RECOVERY TARGET/QUEUED START MUTUAL EXCLUSION + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 408｜第四项 — 将目录恢复提示放回 Android 主线程

- 日期：2026-12-22；承接记录 407；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：记录 406 的目录缺失恢复分支在 worker/coroutine 线程直接写入 Activity 状态栏，再通过 Handler 启动详情页；这是 Android View 线程违规。
- 修复：恢复提示与跳转统一放入主线程 Handler 回调，并保留 Activity generation/生命周期检查；DAO 与网络任务仍在后台执行。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定恢复分支先进入 mainHandler，再更新状态栏。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：ANDROID MAIN-THREAD RECOVERY UI PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 407｜第四项 — 保留章节恢复目标直到目录快照提交并消费

- 日期：2026-12-22；承接记录 406；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：记录 406 新增的恢复目标 URL 在详情页 onCreate 时就从 Intent 移除；若目录加载期间发生 Activity 重建或进程恢复，尚未消费的目标章节会丢失，恢复后只能打开默认首章。
- 修复：目标 URL 保留在 Intent 与 Activity 状态中，直到 `showChapters()` 收到已持久化目录并尝试打开目标章节时才移除；目录失败/Activity 重建前不会提前丢弃恢复目标。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定 Intent extra 的移除发生在目录结果消费之后。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：RECOVERY TARGET LIFETIME FIX + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 406｜第四项 — 章节记录缺失时重新走详情与目录持久化流程

- 日期：2026-12-22；承接记录 405；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：书架删除、历史/书签仍保留时，或旧目录记录不完整时，阅读器会尝试从实时 TOC 临时构造 BookChapter 并直接调用正文处理器；生产 BookContentProcessor 依赖 Room 中真实 Book 与 BookChapter，临时对象无法满足持久化上下文，导致历史/书签入口失效。
- 修复：阅读器先确认同源 Book 与目标非卷 BookChapter 都存在；任一缺失时转回 SourceBookActivity，复用详情→完整目录→原子持久化链。通过新的目标章节 Intent extra，在目录成功提交后自动打开原目标章节；若该章节已从新目录移除，则回退到首个真实章节并提示。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定缺失记录时必须先回到详情/目录持久化流程，禁止在记录缺失时直接请求正文；并锁定恢复后自动打开目标章节。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：MISSING CHAPTER CATALOG REHYDRATION VIA DETAIL-TOC PERSISTENCE + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 405｜第四项 — 修正目录回退结果解包与失败原因传递

- 日期：2026-12-22；承接记录 404；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核发现：记录 400 将阅读器目录任务结果扩展为“有效目录结果 + 刷新失败原因”二元组后，正文目标章节缺失分支仍按旧的单一 EngineResult 读取；这会丢失网络刷新失败的真实原因，并使回退结果类型处理不一致。
- 修复：目标章节缺失分支与正常导航合并分支统一解包目录结果及刷新失败原因；优先显示目录解析错误，其次显示刷新错误，最后才使用章节未找到提示。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定二元组解包并禁止旧单结果读取。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：TOC FALLBACK RESULT/ERROR PROPAGATION PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 404｜第四项 — 将目录卷标题排除在正文阅读与前后章导航之外

- 日期：2026-12-22；承接记录 403；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：TOC 按 Legado 模型保留 `isVolume` 卷标题，但详情页把所有目录行都做成可点击章节、开始阅读也直接取首项；正文服务又明确拒绝卷标题作为真实章节，导致卷标题可能成为首章/导航目标并触发正文加载失败。
- 修复：目录仍保留卷标题作为不可点击分组行；开始阅读与继续阅读只选择非卷章节；阅读器加载持久化/刷新目录时过滤卷标题，前后章与朗读章节列表只接收真实章节；`openChapter` 对卷标题 fail-closed。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定卷标题保留展示但不进入点击、首章选择和阅读器导航。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：VOLUME-HEADING READER-NAVIGATION GUARD + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 403｜第四项 — 避免恢复已从新目录移除的上次阅读章节

- 日期：2026-12-22；承接记录 402；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：书源刷新目录后可能删除旧章节；详情页仍会无条件展示“继续上次阅读”，开始阅读入口也只判断进度 URL 是否非空。旧 URL 已不在新 BookChapter 快照中时，阅读器无法从当前目录恢复真实章节，正文处理还可能因章节记录已删除而失败。
- 修复：仅当保存的章节 URL 仍存在于当前完整目录时展示/恢复继续阅读；若进度指向已移除章节，清理该书的失效章节进度并从当前目录首章打开，同时提示用户。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定继续阅读按钮和进度恢复都必须匹配当前目录，失效进度被清理。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：STALE SAVED-CHAPTER PROGRESS GUARD + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 402｜第四项 — 修复目录加载期间“开始阅读”排队入口被禁用

- 日期：2026-12-22；承接记录 401；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`beginReadingOrQueue()` 已实现目录未完成时记录 `pendingStartReading`、目录持久化展示后自动打开首章，但 `loadBook()` 同时将开始阅读按钮设为 disabled，用户无法触发排队分支。
- 修复：目录加载期间保持按钮可点击；点击时继续由既有队列等待完整目录和 Book/BookChapter 持久化完成，再打开首章。失败/重试状态仍由原有结果分支管理。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定加载期间按钮保持 enabled 且目录成功后消费 pendingStartReading。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：QUEUED START-READING ENTRY RESTORED + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 401｜第四项 — 已持久化章节不再等待目录刷新后才加载正文

- 日期：2026-12-22；承接记录 400；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceChapterActivity.loadInitial()` 虽已从 Room 读取真实 BookChapter，但随后无条件等待并发目录刷新任务，再调用 `chapterContent()`；这使“先显示已保存章节正文、目录导航稍后补齐”的设计无法成立，慢书源/离线时会让可用缓存正文一起等待目录请求。
- 修复：仅当本地没有目标 BookChapter 时才等待 TOC 结果来解析章节；已有持久化章节时立即加载正文，目录刷新仍并发进行，并在正文首次渲染后补齐导航列表。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定 persisted-chapter 分支先于 TOC await，并保留正文加载路径。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PERSISTED CHAPTER EARLY-CONTENT LOAD PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 400｜第四项 — 阅读器目录刷新失败时回退到已持久化目录

- 日期：2026-12-22；承接记录 399；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceChapterActivity.loadInitial()` 原先只从 Room 读取当前章节，随后必须重新请求书源目录才能构建前后章导航；当当前正文可从已保存章节加载、但目录刷新遇到网络失败时，导航列表退化为单章，上一章/下一章功能不可用。
- 修复：读取同源 Book 下完整持久化 BookChapter 快照，按 index 恢复顺序；目录刷新失败且本地快照非空时，以快照恢复导航，并在阅读状态提示已回退本地目录。刷新成功仍优先使用新目录；没有有效快照时保持原失败语义。
- 回归源码：扩展 `SourceBookActivityCatalogPersistenceContractTest`，锁定 Room 全目录读取、刷新失败回退及状态提示。测试源码已提交，未运行。
- 验证边界：生产源码与回归源码已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 状态：PERSISTED TOC NAVIGATION FALLBACK PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 395｜第四项 — 多链接目录分支按上游并发调度

- 日期：2026-12-22；承接记录 394；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游调用链：固定版 `BookChapterList` 对多个 nextTocUrl 使用 `mapAsync(AppConfig.threadCount)` 并发请求；每个分支解析时传入 `getNextUrl=false`，并按原 URL 列表顺序合并章节。
- 修复：`SourceTocService` 以有界 semaphore 并发抓取多链接目录分支，保留输入顺序合并；请求 URL 预先登记防止分支互相重定向成环，所有分支响应完成后统一检查最终重定向身份；单链接仍按顺序递归分页。
- 回归源码：更新服务测试，断言所有分支均被请求、分支页 nextTocUrl 不递归；源码未运行。
- 状态：BOUNDED CONCURRENT TOC BRANCH FETCH + ORDERED MERGE + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 394｜第四项 — 对齐 nextTocUrl 多链接目录分页与分支页语义

- 日期：2026-12-22；承接记录 393；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游差异：固定版 `BookChapterList.analyzeChapterList()` 通过 `AnalyzeRule.getStringList(nextTocUrl, isUrl = true)` 保留所有下一页 URL；返回多个 URL 时将它们作为独立分支解析，并以 `getNextUrl=false` 禁止分支页继续递归提取下一页。
- 修复：同步与脚本目录解析统一保留多 URL 列表，按最终响应 URL 解析、去空去重；`SourceTocService` 将多 URL 识别为独立分支，分支页关闭 nextTocUrl 提取，单 URL 链式分页行为保持不变。
- 回归源码：新增解析器多链接提取测试及服务级分支页不递归测试；源码已登记，未运行。
- 状态：PRODUCTION MULTI-URL TOC BRANCH SEMANTICS + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 393｜第四项 — 多链接正文分页的网络失败缓存回退一致性

- 日期：2026-12-22；承接记录 392；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：单链接正文分页在任一后续 HTTP 请求失败时会回退到已有章节缓存；记录 392 新增的多链接并发分支对 HTTP 非 2xx/NETWORK 失败却直接返回错误，导致相同章节在单链接与多链接分页模式下缓存降级行为不一致。
- 修复：多链接分支收集并发结果后，对 NETWORK 失败复用同一 `cachedResult()` 回退路径；规则解析、URL 循环等非网络失败仍保持 fail-fast，不以旧缓存掩盖规则错误。
- 回归源码：新增过期缓存、首页面成功、并发分支中一个返回 HTTP 503 的回退测试，并增加重定向循环不回退的 fail-fast 回归。未运行测试/编译。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow，未访问服务器，未触碰原始 APK/原始数据。验证记录未写入总清单。
- 状态：PRODUCTION CACHE-FALLBACK PARITY PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 392｜第四项 — 保留 nextContentUrl 多链接正文页

- 日期：2026-12-22；承接记录 391；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游差异：固定版 `BookContent.analyzeContent()` 对 `nextContentUrl` 使用 `AnalyzeRule.getStringList(..., isUrl = true)`。返回一个 URL 时顺序翻页；返回多个 URL 时并发请求每个页面，并在这些分支页禁用再次提取下一页链接。当前解析器只保留单个标量 URL，导致多链接正文规则丢页。
- 修复：`ChapterContent` 增加向后兼容的 `nextPageUrls`；同步与脚本解析路径保留完整 URL 列表，并让旧 `nextPageUrl` 继续指向首个链接。正文服务对单链接保持原有递归分页；多链接按原列表顺序并发抓取、逐页解析且不递归跟随分支页链接。统一应用 20 页上限、请求/重定向 URL 循环检查，并按最终合并顺序累计正文与图片 UTF-16 偏移。
- 回归源码：新增解析器多链接列表测试及服务端到端多页抓取/顺序合并测试。测试源码已添加，未执行。
- 验证边界：未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow，未访问服务器，未触碰原始 APK 或原始数据。不得将源码回归标记为已验证。
- 状态：PRODUCTION MULTI-URL CONTENT PAGINATION PATCH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 391｜第四项 — 对齐 BookInfo 可选元数据字段异常容错

- 日期：2026-12-21；承接记录 390；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 `main@41a6e04d8a5e49a0bba9612057812e2ff0c194d2`。
- 上游差异：固定版 `BookInfo.analyzeBookInfo()` 对 kind、wordCount、lastChapter、intro、coverUrl 的字段解析分别 try/catch，单个可选字段失败后继续提取其余元数据；name、author 与 tocUrl 不在这些容错分支内。当前 `CssBookInfoParser` 却在任意字段失败时终止整次详情解析。
- 修复：`parseWithScripts` 与同步 CSS 解析路径均按上游边界容忍可选元数据字段失败；除 `EngineResult.Failure` 外，也捕获可选字段抛出的普通异常；`CancellationException` 仍原样传播，name/author/tocUrl 的普通失败不被吞掉。封面 URL 解析失败按上游可选封面行为忽略，目录 URL 解析失败仍返回错误。
- 追加上游差异：固定版 `BookInfo` 在 tocUrl 规则缺失/空值时将 tocUrl 回退为 `baseUrl`；同步与脚本解析路径现均回退到 `response.finalUrl`。
- 回归源码：覆盖可选 kind 返回失败与抛异常后继续解析、取消异常传播、缺失 tocUrl 在同步/脚本路径回退最终响应 URL。
- 第一层验证（历史 run #535，commit `c1a7afd4aa5a5ead269ca855f9f3d204451a9b45`；最新结果见 run #539）：integration-contract 测试通过；固定 Rhino artifact 恢复与哈希校验通过；Room KSP/schema 导出通过（数据库版本 11）。app JVM 单元测试在 `compileDebugKotlin` 阶段失败，Android Room instrumentation 编译/运行因此跳过；第一层尚未闭合，未进入 8 大类完整验收、APK、设备或真实书源验收。
- 第一层构建依赖闭环：清理 Android values 资源重复定义，恢复 pinned `RefreshProgressBar` styleable；补回 `BaseRssArticle` RSS 规则变量桥接及 Android instrumentation 回归；将 app namespace 对齐上游 `io.legado.app`、启用 DataBinding、恢复 `EmptyFileException`/`Throwable.asIOException`。CI 的 schema 检查路径从过期 `1.json` 校正为当前数据库版本 `11.json`，未增加验证步骤。
- 状态：PRODUCTION PARITY PATCH + CONTRACT TESTS PASS; FIRST-LAYER APP COMPILE BLOCKED BY BROADER APP SOURCE/DEPENDENCY GAPS.

### 第三类专属编号 390｜第四项 — 复用 direct-detail 响应作为首个目录页

- 日期：2026-12-21；承接记录 389；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；实现提交 `92199939cee433e797c055ec4baaec025cdd028f`，回调签名兼容性复核提交 `dfa2e97ab377b9ec43aa8e358d70c86599f33c36`。
- 上游差异：固定版 `BookList.getInfoItem()` 将详情响应写入临时 `SearchBook.infoHtml`；`BookInfo.analyzeBookInfo()` 在 `tocUrl == baseUrl` 时将同一 body 写入 `Book.tocHtml`。此前 direct-detail 已复用元数据，但没有把原响应交给目录服务，导致详情页和目录页相同的来源重复请求。
- 修复：增加平台中立的一次性 `InitialTocResponseStore` 契约；搜索解析 direct-detail 时，仅当有效 `tocUrl` 与最终响应 URL 相同时缓存响应并把不透明令牌放入候选。详情 Activity 只传令牌；app-private 文件缓存限制正文 512 KiB、URL 64 KiB、Content-Type 4 KiB、TTL 5 分钟、最多 32 项，原子临时文件写入并校验 URL/长度；保留原 Content-Type，不伪造已经无法还原的原始 bodyBytes。TOC 首页面优先消费缓存；缓存缺失、过期、超限或 URL 不匹配时正常 HTTP 回退，后续目录分页仍走原请求链。
- 回归源码：增加搜索服务测试锁定同 URL direct-detail 响应的缓存令牌生成与原始 body 保留；增加 TOC 首页面零重复请求测试；扩展 Android handoff contract，锁定令牌经搜索结果、Activity 状态保存/恢复、Intent 到详情页及 TOC 调用链。
- 验证边界：源码与回归测试已提交；未运行 Gradle/JUnit/编译/第一层验证/CI/APK/设备/真实书源；未修改 workflow、未访问服务器、未触碰原始 APK/原始数据。
- 兼容性复核：令牌参数置于 suspend 回调参数之前，保留 Kotlin trailing-lambda 调用形式；实现覆盖方法继承接口默认值，不重复声明默认参数。
- 状态：PRODUCTION RESPONSE-REUSE PATH + REGRESSION SOURCE ADDED; NOT RUN.

### 第三类专属编号 387｜第四项 — 校正第四项统一数据链与第六项 WebBook 宿主接入边界

- 日期：2026-12-21；承接记录 386；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 清单审计：第 4 项负责搜索→详情→目录→正文的数据执行链与 Book/SearchBook/BookChapter 持久化；第 6 项负责固定上游 WebBook/AnalyzeRule 的 Android 宿主接线及真正端到端验收。此前 task-register 第 620 行把 WebBook 完整宿主编排继续挂在第 4 项，和六项固定顺序冲突。
- 修正：第 4 项当前实现与回归状态按记录 383–386 登记；WebBook/AnalyzeRule 宿主接入明确归第 6 项，不作为第 4 项的未闭合前置。第 4 项回归源码仍 NOT RUN，不据此宣称验证通过。
- 状态：CHECKLIST SCOPE CORRECTED; NO PRODUCTION CODE CHANGE; NO TEST/BUILD/CI/APK/DEVICE VALIDATION.

### 第三类专属编号 386｜第四项 — 增加 direct-detail 搜索到正文的统一链路回归

- 日期：2026-12-21；承接记录 385；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 回归缺口：既有完整链路测试覆盖普通 bookList 搜索→详情→目录→正文，记录 383 的 direct-detail 分支则仅由 SourceSearchService 单测覆盖；两者尚未在同一个 ReadingEngine 流程中组合锁定。
- 补齐：新增 SourceReadingEngine 集成契约测试：搜索请求重定向到匹配 bookUrlPattern 的详情 URL，同一响应体解析 SearchBook 候选，随后继续执行详情、TOC 与章节正文；锁定最终请求顺序和跨阶段 bookUrl/tocUrl。
- 清单纠偏：将 quick-start 中第三类第 3 项“按当前任务继续”的过期文字改为历史状态，明确当前唯一活动范围为第 4 项，避免误把 Rhino 遗留门禁当成第 4 项前置或切回第 3 项。
- 状态：END-TO-END REGRESSION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 385｜第四项 — 关闭目录分页提前开放阅读导致的 DAO 竞态

- 日期：2026-12-21；承接记录 384；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`SourceTocService` 的增量回调会在每个目录页后立即调用 `showChapters(partial)`，该 UI 会开放章节点击；但 `SourceBookActivity` 原先等完整目录成功后才写入 Book/BookChapter DAO。用户在分页仍进行时打开章节，正文 `LegadoBookContentProcessor` 查不到父 Book/章节记录，形成可复现的时序失败窗口。
- 修复：不再把未持久化的分页片段发布为可点击目录；完整 TOC 成功后先原子提交 Book+BookChapter，再显示章节列表。目录成功但详情请求失败时，使用 SearchBook/候选元数据构造合法 fallback BookDetail，仍可持久化 Book+TOC；只有目录快照持久化成功才开放阅读。将目录保存失败与 SearchBook 元数据保存失败分开处理，后者不阻断已持久化章节的阅读。
- 回归源码：新增 SourceBookActivity contract test，锁定章节展示晚于 Book/BookChapter 提交，并覆盖详情失败时的 fallback Book 路径。
- 状态：PRODUCTION DAO RACE FIX + REGRESSION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；第一层验证及 PoC-3 六项门禁仍未获本次授权；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 384｜第四项 — 接通 SearchBook 搜索结果与详情持久化

- 日期：2026-12-21；承接记录 383；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 生产缺口：Room 已有 SearchBook typed/raw 双表与 `saveSearchBooks/searchBook` lossless API，但搜索页只持有临时 `BookCandidate`，不写 SearchBook；详情页也不从 SearchBook 取回 fallback 元数据，详情刷新后不回写 SearchBook。第三类第 4 项清单中“Book/BookChapter/SearchBook DAO 未接入生产链”因此尚未闭合。
- 修复：SearchRule 补齐 kind/wordCount/tocUrl 候选字段；BookSource engine model/codec 补齐 customOrder；新增候选→SearchBook 映射。搜索完成后按 pinned SearchBook 的 bookUrl 主键去重并写入 Room；详情加载从 SearchBook 读取 fallback 名称，详情与目录保存成功后合并已知详情字段并回写，保留 rawJson 未知字段。
- 回归源码：新增映射测试覆盖书源顺序、SearchBook 字段、详情更新及未知 JSON 保留；扩展 codec 与详情直解析测试。
- 状态：PRODUCTION SEARCH/DETAIL DAO WIRING + REGRESSION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六项门禁与第一层验证仍未获本次授权；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 383｜第四项 — 对齐 BookList 详情页识别与空列表回退

- 日期：2026-12-21；承接记录 382；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游差异：pinned `BookList.analyzeBookList()` 在解析 `bookList` 前先用最终 `baseUrl` 匹配 `BookSource.bookUrlPattern`；匹配时直接以同一响应体执行 BookInfoRule。未配置 `bookUrlPattern` 且列表为空（包括列表规则缺失）时，再回退详情解析。此前 engine contract 丢失该字段，`SourceSearchService` 只调用列表解析器，详情页搜索结果因此无法进入统一后续链。
- 修复：将 `bookUrlPattern` 纳入平台中立 BookSource 并由 lossless source codec 传入；搜索服务在最终响应 URL 上执行正则匹配，匹配后复用同一响应体和当前 script runtime 解析详情；未配置 pattern 且列表为空/规则缺失时按上游回退。保留已配置 pattern 但未匹配时的空列表语义；非法正则返回 PARSE，不吞掉真实规则解析错误。
- 回归源码：覆盖最终重定向 URL 命中详情、空列表回退、缺失 bookList 回退、pattern 未命中不回退、非法正则 typed failure。
- 状态：PRODUCTION SOURCE PATCH + REGRESSION SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；第三类第一层验证仍未获本次授权；未访问服务器、未修改 workflow、未触碰原始 APK/数据。

### 第三类专属编号 382｜第三阶段 — 锁定引擎替换时 Rhino task runtime 的无条件退休契约

- 日期：2026-12-21；承接记录 381；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核：当前 main 已包含记录 381 的生产修复：registry setter 接受 nullable runtime；factory 每次创建引擎后无条件安装 Rhino runtime 或 null；CacheManager backend 安装先于 Rhino runtime 注册。任务执行入口只读取 registry 当前值，不自行创建备用 runtime。
- 补齐：在 `BadcatReadingEngineFactoryNestedAjaxHostContractTest` 增加回归契约，锁定 nullable registry API、factory 无条件清理/替换、非 Rhino runtime 可写入 null，以及 Rhino backend 安装顺序；避免未来将 setter 调用重新包回 Rhino-only 条件分支。
- 状态：现有生产修复复核通过；新增回归源码；测试/编译未运行。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、URL-option JS/bodyJs/WebView 仍 fail-closed。未启动/取消 CI，未修改 workflow，未构建 APK，未访问服务器，未触碰原始 APK/数据。

### 第三类专属编号 381｜第三阶段 — 清理被替换引擎遗留的全局 Rhino 任务运行时

- 日期：2026-12-21；承接记录 380；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：工厂每次创建新引擎，但原先只在 runtime 为 Rhino 时更新全局 task runtime；切换到非 Rhino runtime 时旧 Rhino 实例未退休，任务脚本入口仍可能调用旧实例。
- 修复：registry setter 接受 nullable Rhino runtime；工厂每次创建引擎都写入当前 Rhino runtime 或 null，非 Rhino 时清除旧引用。
- 状态：生产源码已修复；仅静态调用链复核；测试/编译未运行。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，nested AJAX/URL-option JS/bodyJs/WebView 仍 fail-closed。

### 第三类专属编号 380｜第三阶段 — 核对 BaseSource/JsExtensions 固定上游 ABI 并纠正第二类索引归属

- 日期：2026-12-21；承接记录 379；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 上游差异核对：当前 `BaseSource.kt` 与固定上游文件逐行一致；`JsExtensions.kt` 抽取的 122 条函数签名全部匹配，函数体差异仅为 `ajax`、`ajaxAll`、`ajaxTestAll` 增加 nested-host caller 标记/宿主分派，没有发现缺失的 helper ABI。纯 JS `JsSourceEngine` 的 `source/sourceApi` 继续绑定上游原始 `BookSource`，独立 `sourceBinding` 只承担导航上下文与请求 helper；`NativeBaseSource` 保留仅允许写入 `variable` 的上游属性语义。以上均未发现需要新增生产补丁的上游差异。
- 文档纠正：更新 `docs/legado-compatibility-matrix.md` 中过期的 Search URL、HTTP transport、JavaScript 状态；明确批次预约与 `ajaxAll(skipRateLimit)` 已接线，`mainJs/jsLib` 与 BaseSource/JsExtensions 当前已有实现，同时明确 nested URL-option JS/bodyJs/WebView 仍受 PoC-3 生产门禁限制。
- 分类索引纠正：将 291 条第二类阅读器/朗读/分页记录按原编号和原文迁入 `02-READER-INDEX.md`，从本索引移出；原编号 1901 已在第二类索引存在，未重复添加。保留第三类 1662–1671 的 Rhino/BaseSource 生命周期记录、第三类 1715 AnalyzeRule/AnalyzeUrl 审计及 1902 BookSource 模型记录；删除混合两类待办的过期“历史下一步”段落。
- 未改变生产代码或测试。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、URL-option JS/bodyJs 与 WebView 继续 fail-closed。

### 第三类专属编号 379｜第三阶段 — 校正上游 concurrentRate 批量预约与阻塞限流状态

- 日期：2026-12-21；承接记录 378；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 核对范围：上游 `ConcurrentRateLimiter` 的挂起/阻塞等待、`BookContent.getContentBatch` 与 `JsSourceBook` 批量正文入口的批次预约，以及批次内部 `AnalyzeUrl`/JS HTTP 请求再次独立限流。
- 当前实现确认：Badcat 的 `LegadoConcurrentRateLimiter` 已实现可取消挂起等待与真实 `Thread.sleep` 阻塞等待；`SourceRequestRateLimiter.reserveBatch/reserveBatchBlocking` 与 `ConcurrentRateLimiter.getConcurrentRecord/getConcurrentRecordBlocking` 共用同一 source-key 记录；普通正文与 JS 书源批量入口均已调用批次预约；`SourceHttpGateway` 与 nested adapter 的每请求准入仍独立执行。故旧 §17.1 中“blocking path、batch-level reservation 尚未实现”的描述不成立。
- 回归补齐：现有 `LegadoConcurrentRateLimiterBlockingTest` 已覆盖阻塞准入、批次预约与 nested request 分别消费同一 source record；现有 `ConcurrentRateLimiterTest` 覆盖 BaseSource-facing suspend/blocking adapter。新增入口契约回归，锁定 `BookContent` 与 `JsSourceBook` 两个真实批量入口都调用批次预约，防止后续移除。
- 边界：本记录只关闭“批次预约/阻塞限流是否存在”的源码审计缺口，不代表相关测试已运行，也不代表 PoC-3 六项门禁通过；nested AJAX 生产组合根仍保持 fail-closed。没有改变生产限流算法，没有运行 Gradle/JUnit/编译/CI/APK/设备验证，没有修改 workflow、访问服务器或触碰原始 APK/数据。
- 状态：SOURCE CALL-CHAIN CONFIRMED + REGRESSION SOURCE ADDED; NOT RUN。

# 第三类专属登记簿：Legado 运行时

专属编号从 1 开始，按全局登记号升序连续分配。归类依据为 Legado 模型/序列化、规则解析、AnalyzeRule/AnalyzeUrl、Rhino/JS 生命周期、HTTP/Cookie、书源搜索/详情/目录/正文执行、缓存、持久化及其必要运行时宿主依赖。

## 601–1003 范围级归类（不占单条专属编号）

| 原始全局登记范围 | 主类别 | 现存登记主题 | 证据/限制 |
|---|---|---|---|
| 0601–0800 | 第三类 | 上游模型、字段默认值、未知字段/raw JSON 无损保留、Room mapper/DAO、事务、导入导出和迁移 | 阶段核查范围摘要；逐条原文未恢复 |
| 0801–0802 | 第三类 | OkHttp 重试循环编译修复、503→200 本地 HTTP 重试 | 明确标注为提前插入的 AnalyzeUrl/HTTP 任务 |
| 0805–0842 | 第三类 | 模型投影、Room 持久化/完整性、导入导出、迁移及 ReplaceRule codec | 阶段核查范围摘要；逐条原文未恢复 |
| 0850–0945 | 第三类 | SourceRule parser/dispatcher、CSS/XPath/JSONPath/Regex、AnalyzeUrl URL/HTTP/headers/cookies/proxy/TLS/charset | 阶段核查范围摘要；逐条原文未恢复 |
| 0946–0999 | 第三类 | AnalyzeUrl 限流、SourceRule 语义、HTTP 响应/解压/data URI/编码；BaseSource host 接线按边界说明处理 | 主体属于第二阶段引擎运行时；逐条原文未恢复 |
| 1000–1001 | 第三类 | 输入流和响应体生命周期边界；真实 host 接线属于第三阶段 | 阶段核查明确区分审计与宿主接线；逐条原文未恢复 |
| 1002–1003 | 第三类 | XML/bodyJs/StrResponse metadata 与 callTime | 阶段核查范围摘要；逐条原文未恢复 |

**空号处理：** 当前明确提及的 0843、0844、0846 为独立审计/验证/修复记录，已列入单条登记；0845、0847–0849 等未找到具体登记的编号保持空白。范围级归类不代表该范围内每个编号都已逐条验证存在。


## 独立登记（按全局编号升序）

### 第三类专属编号 1｜全局登记 0698

**原始标题：** Fail-closed nested AnalyzeUrl script fields（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：LegadoJavaAjaxRequestAdapter 对 URL-option js/bodyJs 在嵌套 evaluator 未获批准并接线前返回 typed UNSUPPORTED_RULE；回归断言零 transport requests。
- 源码/测试/CI/验收状态：安全边界实现；相关回归未执行；PoC-3 未批准。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 2｜全局登记 0701

**原始标题：** java.ajax adapter stage-boundary contract（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：Adapter 拆分 prepare（同步 URL/options/js 与 request 构造）、executeTransport（suspend transport）和 complete（同步 bodyJs）三个阶段；production 对 js/bodyJs 仍 fail-closed。
- 源码/测试/CI/验收状态：adapter-level regression source 有记录但未执行；无 Gradle/CI/APK；Gate #2 未通过。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 3｜全局登记 0706

**原始标题：** Pinned Legado HTTP method fallback parity（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：URL option method 与上游一致：POST/HEAD 特殊处理，其余（含未知值）回退 GET；增加 resolver/request-policy 与双 adapter request 对比回归。
- 源码/测试/CI/验收状态：源码/测试/文档；未 Gradle compile/test 或 CI；Gate #4 未验证。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 4｜全局登记 0707

**原始标题：** AnalyzeUrl retry and timeout policy parity correction（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：恢复 connect/read/write/call 默认超时 15s/60s/15s/60s；URL timeout 仅改变 read timeout，call timeout=max(60s,2×read)；retry=0 默认，仅对非 2xx/3xx 完成响应重试并关闭旧响应。
- 源码/测试/CI/验收状态：源码/测试更新；未 Gradle compile/test 或 Actions；Gate #4 未验证。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 5｜全局登记 0801

**原始标题：** OkHttp retry-loop compile fix（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查将 0801–0802 记为提前插入模型/Room 序列的 AnalyzeUrl/HTTP 重试任务。
- 源码/测试/CI/验收状态：仅有阶段范围摘要；未恢复单条原始标题、提交、测试/CI/验收证据。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 6｜全局登记 0802

**原始标题：** 503→200 local HTTP retry（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查将 0801–0802 合并描述为 OkHttp 重试循环编译修复及 503→200 本地 HTTP 重试。
- 源码/测试/CI/验收状态：仅有阶段范围摘要；未恢复单条原始标题、提交、测试/CI/验收证据。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 7｜全局登记 922

**原始标题：** AnalyzeUrl type byte-response and base64 data URI (implemented; source-only)

## 0922 — AnalyzeUrl type byte-response and base64 data URI (implemented; source-only)

- Starting main HEAD: `1e3c6610b7a92b742fb4f9df3b4db36c37279e3d`; pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Scope: implement the bounded `AnalyzeUrl` `type != null` string-response path. Pinned upstream `getStrResponseAwait` bypasses the normal string/WebView/bodyJs path, obtains raw bytes through `getByteArrayAwait`, then returns lowercase hex; base64 `data:` URLs are decoded inline before any HTTP request. Preserve raw HTTP response bytes alongside the existing decoded text and expose the hex body only for the type path.
- Allowed source paths: `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlResolver.kt`, `SourceRuntime.kt`, `SourceRequestFactory.kt`, `SourceHttpGateway.kt`, and `OkHttpSourceRequestClient.kt`. Allowed tests: `LegadoUrlResolverTest.kt`, `SourceHttpGatewayTest.kt`, and `OkHttpSourceRequestClientTest.kt`. Documentation: this index, `docs/LEGADO-CORE-QUICK-START.md`, `03-LEGADO-CI-SUMMARY.md`, and `docs/project-completion-checklist.md`.
- Compatibility boundaries: blank `type` is null; any nonblank value selects byte-to-hex behavior. The type path ignores `bodyJs`, WebView and `webJs` as the upstream branch does, while URL-option `js` still runs before byte retrieval. Binary transport must retain original bytes without changing the existing charset-decoded body path. Base64 data URI handling must not invoke HTTP transport; the former local 8 MiB cap was removed in 0997 to match pinned upstream full-read behavior.
- Explicit exclusions: DNS overrides (`dnsIp`/`resolveIp`), raw OkHttp `Response`/InputStream public APIs, multipart `upload`, production Rhino/WebView/BaseSource integration, workflow edits, CI start/re-run/cancel, APK builds, server builds, and original APK/data access. Tests remain source-only unless separately authorized and actually run.
- Implemented within the registered paths: `LegadoUrlResolver` retains nonblank `type` and permits base64 data URIs only on that path; `SourceRequestFactory` carries type, preserves charset for request encoding, and short-circuits data URIs before HTTP preparation; `SourceHttpGateway` runs URL js but skips bodyJs for type responses; `OkHttpSourceRequestClient` retains raw response bytes, emits lowercase hex for type responses, and decodes base64 data URIs inline under `maxResponseBytes` (8 MiB default). `SourceHttpRequest.type` and `SourceHttpResponse.bodyBytes` were appended to preserve positional constructor compatibility. Added 7 test methods across the 3 allowed test files; not executed.

- 当前 main 源码复核（HEAD `fac1f9b0c68c8e9e07dd2aa9e6f378fed3899757`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt`、`integration-contract/src/main/kotlin/app/badcat/engine/SourceRequestFactory.kt`、`integration-contract/src/main/kotlin/app/badcat/engine/SourceHttpGateway.kt`、`integration-contract/src/main/kotlin/app/badcat/engine/OkHttpSourceRequestClient.kt`。
- 当前状态：历史索引标记为已实现/source-only；本次仅静态核对源码存在，未运行测试、Gradle、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 8｜全局登记 923

**原始标题：** AnalyzeUrl type request-method parity (implemented; source-only)

## 0923 — AnalyzeUrl type request-method parity (implemented; source-only)

- Starting main HEAD: `4b271ca2ea235539461bac9dd89769a1dbfc7f2a`; pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Audit: upstream `getStrResponseAwait(type != null)` calls `getByteArrayAwait()`, whose HTTP branch calls `getResponseAwait()`. `getResponseAwait()` sends POST only when method is POST; HEAD and other non-POST enum values use GET. The local factory previously passed HEAD through to the binary transport.
- Implemented: `SourceRequestFactory` maps only `type != null && method == HEAD` to GET. Ordinary text HEAD remains HEAD. Added one regression test; `SourceRequestFactoryTest` now contains 22 test methods.
- Static source review only. Gradle/tests/CI not run. No workflow changes, CI actions, APK/server builds, production Rhino/WebView/BaseSource integration, or original APK/data access.

- 当前 main 源码复核（HEAD `fac1f9b0c68c8e9e07dd2aa9e6f378fed3899757`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt`、`integration-contract/src/main/kotlin/app/badcat/engine/SourceRequestFactory.kt`。
- 当前状态：历史索引标记为已实现/source-only；本次仅静态核对源码存在，未运行测试、Gradle、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 9｜全局登记 924

**原始标题：** AnalyzeUrl dnsIp/resolveIp scoped DNS (implemented; source-only)

## 0924 — AnalyzeUrl dnsIp/resolveIp scoped DNS (implemented; source-only)

- Starting main HEAD: `fee0815db84e751427da126afadbaad51813417e`; pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Upstream contract: `UrlOption.dnsIp` accepts the `resolveIp` JSON alias; the value is split on commas, trimmed, empty entries removed, and each remaining token must be an IPv4 or IPv6 literal. The override applies only to the original request URL host; other hosts use the base DNS resolver.
- Implemented: resolver preserves the trimmed option; the resolved URL, request factory and request model carry it to OkHttp. Each request with an override receives a scoped `Dns` instance; only the matching hostname returns the configured address list. Numeric literal parsing does not resolve hostnames.
- Regression source: 4 DNS helper tests, 1 resolver test, a factory propagation assertion, and 1 OkHttp client integration test. Current test-source counts: DNS helper 4, resolver 37, factory 22, transport 20.
- Static source review only. Gradle/tests/CI not run. No workflow changes, CI actions, APK/server builds, production Rhino/WebView/BaseSource integration, or original APK/data access.
- Next: 0925 continues the remaining Phase 2 AnalyzeRule/AnalyzeUrl upstream gaps; do not cross into production Rhino/WebView/BaseSource.

- 当前 main 源码复核（HEAD `fac1f9b0c68c8e9e07dd2aa9e6f378fed3899757`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrlNetworkOptions.kt`、`integration-contract/src/main/kotlin/app/badcat/engine/SourceRequestFactory.kt`、`integration-contract/src/main/kotlin/app/badcat/engine/OkHttpSourceRequestClient.kt`。
- 当前状态：历史索引标记为已实现/source-only；本次仅静态核对源码存在，未运行测试、Gradle、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 10｜全局登记 0933

**原始标题：** AnalyzeUrl redirect policy correction（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：审计明确记载 0933–0934 更正 redirect policy；当前 main 跟随上游，同时开启 followRedirects 与 followSslRedirects，per-request option 同时切换两者。
- 源码/测试/CI/验收状态：现存审计只提供合并摘要；无独立标题/提交/测试执行状态。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 11｜全局登记 0934

**原始标题：** AnalyzeUrl SSL redirect policy correction（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：同 0933–0934；此前禁用 SSL redirect 的说法已过时。
- 源码/测试/CI/验收状态：现存审计只提供合并摘要；无独立标题/提交/测试执行状态。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 12｜全局登记 0937

**原始标题：** AnalyzeUrl default request headers and UA sentinel（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查将 0937–0938 归为 HTTP 默认请求头、UA sentinel、AppConfig User-Agent 持久化与 Android 设置提供器。
- 源码/测试/CI/验收状态：仅有范围摘要；无单条测试/CI/验收证据。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 13｜全局登记 0938

**原始标题：** Persisted AppConfig User-Agent setting provider（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：同 0937–0938 的 HTTP/User-Agent 配置任务摘要。
- 源码/测试/CI/验收状态：仅有范围摘要；无单条测试/CI/验收证据。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 14｜全局登记 0946

**原始标题：** AnalyzeUrl per-source concurrency rate limiting（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查说明 per-source concurrentRate 已接入 AnalyzeUrl gateway；BaseSource host/Java ABI 另有边界。
- 源码/测试/CI/验收状态：阶段摘要；逐条原始标题/测试/CI/验收证据未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 15｜全局登记 1002

**原始标题：** XML/bodyJs/StrResponse metadata（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：阶段核查明确 1002–1003 为 XML/bodyJs/StrResponse metadata 与 callTime。
- 源码/测试/CI/验收状态：范围摘要；单条原始标题与提交/测试/CI/验收状态未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 16｜全局登记 1003

**原始标题：** StrResponse callTime metadata（原始登记标题未完全恢复时已明确标注为审计摘要/描述）

- 来源：`docs/LEGADO-TASK-PHASE-RECONCILIATION-0601-1003.md` 与/或 `docs/audits/legado-runtime-poc3-service-contract-map.md`；仅保留可核实的现存摘要。
- 内容：同 1002–1003 的响应 metadata/callTime 任务摘要。
- 源码/测试/CI/验收状态：范围摘要；单条原始标题与提交/测试/CI/验收状态未恢复。
- 类别判断：第三类 Legado 运行时；无证据显示其主要交付目标为 Badcat 原版 UI、阅读器体验、AdBlock/AdMark 或 PPRule。

### 第三类专属编号 17｜全局登记 1041

**原始标题：** BaseSource 请求头/登录头语义（审计摘要；原始标题未恢复）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：审计表说明 headerMapF bypass、默认 UA 时机、同站登录头 gate 与 URL-option precedence 已由 1041/1042 覆盖。
- 源码/测试/CI/验收状态：审计文档仅说明相关回归尚未验证；未找到独立提交/CI/验收记录。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 18｜全局登记 1042

**原始标题：** BaseSource 请求头/登录头语义（审计摘要；原始标题未恢复）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：同 1041；作为独立全局编号保留，不合并其原始编号。
- 源码/测试/CI/验收状态：审计文档仅说明相关回归尚未验证；未找到独立提交/CI/验收记录。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 19｜全局登记 1087

**原始标题：** AnalyzeUrl URL preprocessing and context parity

## 1087 — AnalyzeUrl URL preprocessing and context parity

- Fixed upstream order: URL @js / <js> → {{...}} innerRule (only when both delimiters are present; first closing delimiter) → page-token replacement → URL-option JS. The embedded template result is not rescanned, and incomplete markers remain literal.
- `baseUrl` is updated while resolving `urlNoOption` before URL-option JS. URL-option JS replaces only `url`; it does not update `baseUrl`. The constructor-time login-header check runs before `initUrl()` and uses original `mUrl` plus the normalized source base for relative/protocol-relative URLs.
- Empty URL rules resolve against baseUrl. Page values are not globally rejected when no page token is present; page-token indexing retains upstream behavior.
- 1089 corrects the initial base/login-header timing interpretation; regression fixtures cover the final behavior. No test/CI run performed.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt`、`integration-contract/src/main/kotlin/app/badcat/engine/LegadoAnalyzeRuleUrl.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 20｜全局登记 1105

**原始标题：** Phase 2 CSS root leaf / header JSON strictness / binary response metadata

## 1105 — Phase 2 CSS root leaf / header JSON strictness / binary response metadata

- CSS root leaf: pinned AnalyzeByJSoup.getResultList() starts with the current root Element and only executes selector stages before the final @ token. With no selector stage, getResultLast() runs on the root: exact text, textNodes, ownText, html, all special tokens; all other tokens including href/src are literal root attributes (not tag selectors and not absolute-URL extraction). Empty intermediate Elements returns empty before getResultLast(). Default div.missing@all is empty; explicit @CSS: .missing@all retains its existing [""] behavior. This corrects the earlier 1086 @href selector conclusion; 1090's exact special-token recognition remains valid but its test context was wrong.
- Source headers: reuse LegadoGsonCompatibility default LEGACY_STRICT Gson and StringJsonDeserializer for BaseSource.getHeaderMap() typed Map parsing. Malformed/fully-lenient-only syntax falls back to default headers; valid null/primitive/object/array values retain upstream stringification.
- AnalyzeUrl type: HTTP type != null reads bytes and returns synthetic StrResponse(url, hex) metadata (200/OK, original AnalyzeUrl URL, no headers/contentType), while preserving raw bytes internally. Data URI synthetic response also exposes no MIME contentType.
- Added/updated focused regression source. No Gradle/tests/CI/APK run. DNS IPv4-mapped IPv6 remains deferred. Historical Run #456 is from 7cd507d and is 330 commits behind current main 88eccda0; its 45 failures are not current-main test evidence. Proxy/redirect/cancellation failure cases are not declared passed and await first-layer revalidation.


- **1104（AnalyzeUrl dnsIp/resolveIp 重复字段顺序）：** 保留 STRICT → LEGACY_STRICT 完整校验，增加顶层 JsonReader 流式读取，按原始 token 顺序取最后出现的 dnsIp/resolveIp；覆盖交错重复、反向交错、末尾 null、嵌套同名字段。未运行 Gradle/测试/CI。

- **1103（WebJS JSON 解码上游 Gson 语义）：** 对齐 getElements null-entry 整体失败、LEGACY_STRICT 语法、getElement Map 数值转换/LinkedTreeMap identity 与 getStringList StringJsonDeserializer；修正相关回归源码与 getElements/getElement 注释。未运行测试/CI。

- **1102（AnalyzeUrl headers JSON-string strictness）：** 固定上游字符串 headers 由默认 GSON（LEGACY_STRICT）解析；本地此前 JsonParser.parseString() fully LENIENT 接受单引号、注释和未加引号 key。现改用 LEGACY_STRICT Gson tree parse，保留 MapDeserializerDoubleAsIntFix 等价数值转换；新增回归源码，未运行测试/CI。
- **1101（纠正 AnalyzeRule / AnalyzeUrl 变量 owner 混淆）：** AnalyzeRule.get() 使用 localBindings → bookName/title 特殊值 → chapter → book → ruleData → source；put() 按 chapter → book → ruleData → source。1098 将 AnalyzeUrl.extraParams 错套到 AnalyzeRule，现已纠正 KDoc 与登记；未实现 Android host，未运行测试/CI。
- **1100（纠正 1097 的 LEGACY_STRICT 回归预期）：** Gson 2.14 LEGACY_STRICT 不等同 fully LENIENT，单引号与未加引号 key 被拒绝；将 1097 回归改为 STRICT 失败后 LEGACY_STRICT 接受大写 TRUE，并增加拒绝 fully-lenient-only 语法测试。生产实现不变，未运行测试/CI。
- **1099（AnalyzeUrl URL-option Gson strictness）：** 固定上游先用 GSONStrict 解析 UrlOption，失败后用默认 GSON（LEGACY_STRICT）重试；本地 JsonParser.parseString() 是 LENIENT，额外接受注释、未加引号 key、单引号等上游拒绝的语法。现改为 STRICT → LEGACY_STRICT 两阶段 Gson，移除单引号预处理；新增 fallback 与拒绝非上游语法回归源码。未运行测试/CI。
- **1098（旧变量 owner 契约记录，已由 1101 纠正）：** 原记录把 AnalyzeUrl.extraParams 错套到 AnalyzeRule.get()，并遗漏 book/source owner；以 1101 的固定上游复核结果为准，不按 1098 旧描述实现。
- **1097（SourceRule @put 非规范 JSON 回退）：** 固定上游先以 GSONStrict 解析 Map<String, String>，失败后以默认 GSON（LEGACY_STRICT）重试；该模式不等同 fully LENIENT，单引号和未加引号 key 会被拒绝。生产实现为 strict + LEGACY_STRICT 两阶段解析及 StringJsonDeserializer 等价转换；1097 回归预期已由 1100 纠正。提交 2a210b07d8a6cb1e4cde47670550c3652237aae1；未运行 Gradle/测试/CI。
- **1096（NativeObject JSONPath 空规则返回值）：** 固定上游 getString("") 返回 null、getStringList("") 返回空列表，均不执行 reader；本地 NativeObject JSON mode 现按 STRING / STRING_LIST 返回相应空值并跳过 callback。新增 scalar/list 空规则回归源码；未运行 Gradle/测试/CI。
- **1095（NativeObject JSONPath getString / getStringList 分离契约）：** 固定上游 AnalyzeByJSonPath.getString() 与 getStringList() 使用不同入口：scalar 仅组合 &&/||，List 结果换行连接，其他值（含 null）调用 toString()；list 组合 &&/||/%%，List 元素逐项字符串化，标量（含 null）成为单元素列表；两者读取异常分别回退空文本/空列表。当前 NativeObjectPayload 增加分离的 typed host callbacks；旧 raw callback 仅保留单一路径转换，遇到组合/内嵌规则且无 typed callback 时 fail-closed，避免伪装成完整上游行为。scalar/list 分别调用对应 callback，replacement 仍由既有 SourceRule 层执行。修正 JSONPath null/List/标量及异常回归预期，新增 typed callback 分流与错误回退测试。JS、属性访问、LinkedTreeMap 与 collection raw/final pipeline 未改。尚无 Android 生产 Rhino host 调用点接入这两个 typed callbacks；新增测试源码未执行。未运行 Gradle/测试/CI，未构建 APK；所有提交带 [skip ci]。

- **1094（AnalyzeUrl useWebView 调用参数语义）：** 固定上游 getStrResponseAwait() 以 this.useWebView && useWebView 决定普通文本请求是否进入 WebView；调用参数 false 时，即使 URL-option webView=true 也走普通 HTTP。现 resolved request factory 增加默认 true 的 useWebView 参数，普通 gateway 透传；有效门禁为 resolved.webView && useWebView。默认行为仍 fail-closed；type != null 二进制旁路不变；普通 HTTP 保留 bodyJs，不执行 webJs；嵌套 java.ajax 保持默认 true。新增 GET/POST、body/headers、bodyJs 与默认拒绝回归源码。未运行 Gradle/测试/CI，不能视为通过。
- **1093（AnalyzeUrl WebView 请求未接入时 fail-closed）：** 固定上游 `AnalyzeUrl.getStrResponseAwait()` 对 `type != null` 的二进制响应先走 `getByteArrayAwait()`，不会进入 WebView；普通文本请求若 `webView=true` 则进入 WebView 分支。当前 Badcat 仅保留 `webView` / `webJs` / `webViewDelayTimeMillis` 元数据，尚无 WebView 宿主执行能力，而 `SourceRequestFactory.create(source, resolved)` 此前丢弃 `webView` 并继续生成普通 OkHttp 请求，造成静默降级。现将 `webView` 传入共享 request factory：仅在 `type == null && webView` 时返回 `UNSUPPORTED_RULE`，在任何 transport 前 fail-closed；`type != null` 保留上游二进制快速路径。新增 factory 回归覆盖普通文本拒绝与 binary bypass，并新增普通 gateway 与嵌套 `java.ajax` 零请求回归。WebView 真正执行仍归第三阶段；测试源码未运行，不代表通过。
- **1092（CSS SourceRule 单层组合分派与 mode-specific analyzer 直达）：** 固定上游 `AnalyzeByJSoup.getStringList()` / `getElements()` 仅调用一次 `RuleAnalyzer.splitRule("&&", "||", "%%")`；各 CSS 分支内部的混合操作符必须保留给 CSS selector 解析，不能递归当成新组合规则。此前本地底层 CSS evaluator 已改为单层 split，但 SourceRule dispatcher 仍先递归 `evaluateCombined()` 再调用 CSS evaluator，形成二次拆分，真实 scalar、URL-list、collection 和配置 selector 路径仍有差异。现将完整表达式直接交给对应 analyzer：CSS 由 `CssRuleEvaluator` 单层拆分；XPath / JSONPath 由各自 evaluator 按上游递归；Regex 保留独立 `&&` stage 运行；generic dispatcher 与 `SelectorLegadoRuleRuntime` 同样按外层 mode 直达，避免 double-split。保留 CSS/XPath selector Failure 立即传播、JSONPath 普通 path-read error 转空结果后 fallback 的既有边界。新增 tokenizer、CSS scalar/collection、SourceRule static/context、generic dispatcher、configured CSS runtime 回归源码。生产提交 `d131ddfa27bf523c45faadfe43f7e6654d4f57b1`、`ccad7e7969d231f5cd256da6760a74e7f980ac66`、`6aa5ce0b690f4b5a2dca57840ffe7b50b8bd41bc`、`16c9a3949de237e694fe81d255b69650ee521a7f`、`0a959543c5ee78c8e9cf725549d4c20ef6b4961a`、`dfae66240e5dfe70bbaf4aa4432c72c0c68d5b7e`、`c949081d6d5ad2c214cad24d2f6df33a3a85d5fd`、`f5fc999bdc2bbff9213725e0d9c11a53ac4ad78d`；测试提交 `77fcb80e2e2a71c25370abbe9f3ff5cc8e72ef51`、`fa7029645aa73e097b7f99438f2954626a03a180`、`1bdd8be707fe8053ffb0130ac90b9ee3dab3be88`、`a5a0c32b19cd0d9a8158b9e422f10e75150bde2d`、`2dae5e2caea4f2eb262c1c6354e9fbf8b61697cd`、`542ebe7233957379556ee035d970b1ae4fde7dd9`。未运行 Gradle/测试/CI。

- **1085（CSS RuleAnalyzer 链式拆分与 raw branch 空白）：** 固定上游 `RuleAnalyzer.splitRule("@")` 先找下一个 `@`，再平衡它之前第一个 `[` / `(`；普通规则只追踪当前括号类型，组外反斜杠不转义 `@`，无后续 `@` 时不提前验证尾部未闭合组。现本地 `splitRuleChain()` 按此算法执行；组合 tokenizer 保留普通分支原始空白，CSS default mode 仅执行上游 `RuleAnalyzer.trim()` 前缀清理，suffix 尾部空白不 trim；显式 `@CSS:` 标量路径使用 `lastIndexOf('@')`。1086 已纠正 leading-@：普通规则开头的 `@` 会被 `RuleAnalyzer.trim()` 移除，不能作为根属性后缀；元素属性通过 `li@data-volume` 读取。生产 `8bef02284ba26bf4776b3361605861d874abfd0b`、`5cbb04fb8692cd07408a03b193d5cff6819d201b`、`84ab8986809d`、`c6c8e58f2a98`、`42efffcb82e4`、`403640bda346`、`f1d53a6f982c`、`23080414b771`、`a0a13c663065`；未运行 Gradle/测试/CI。
- **1086（撤销非上游 root-attribute shortcut）：** 固定上游 `RuleAnalyzer.trim()` 会跳过普通规则开头全部 `@` 与 ASCII 空白；因此 `@href` 规范化为选择器 `href`，不读取当前 root 的 `href` 属性。此前 root-attribute 保留 shortcut 与上游不符，现从 `CssRuleEvaluator.normalizeLegacyRootMarker()` / `resolveStaticSourceRuleLeaf()` 移除；保留元素属性规则 `li@data-volume`。更新 CSS 与 dispatcher 回归验证 `@href` 命中 `<href>` 元素并读取其属性。生产 `b2b0eb40455ab79fbc623f1bf2e8ea47c8c219e7`；测试 `208a69be1bb8e5f05162b6900fd8e68353aac192`、`ab54008998a97a4d04867ae213d8f8e6e86dbabf`。未运行 Gradle/测试/CI。
- **1088（AnalyzeUrl UrlOption WebView delay metadata）：** 固定上游 `UrlOption.webViewDelayTime: Long?` 通过 `max(0, value ?: 0)` 提供非负毫秒值。此前 resolver 只校验 Long 类型但丢弃值；现 `LegadoResolvedUrl.webViewDelayTimeMillis` 保留正值、数字字符串和负值钳制（默认 0）。新增 resolver regression 源码；实际 WebView 延时执行仍归第三阶段。生产 `4aa0d2890d0cf5ce770adf69bcfdeea6fc8673b7`；测试 `a765a00bc7d23e546198568a57251be3c773a2a9`。未运行 Gradle/测试/CI。
- **1089（AnalyzeUrl baseUrl 与 login-header 决策时序纠正）：** 上游构造器 `init` 先以原始 `mUrl` 和 source baseUrl 判定 login headers；`initUrl()/analyzeUrl()` 随后解析 `urlNoOption` 并更新运行时 baseUrl；URL-option JS 仅改写 url，不再更新 baseUrl。现 resolver 保存运行时 `baseUrl = resolvedBaseUrl ?: normalizedBaseUrl`，而 `loginHeaderBaseUrl = normalizedBaseUrl`；gateway 执行 URL-option JS 后只更新 url 与清除 urlForScript。修正 relative/protocol-relative login-header 及 URL-option JS 后 bodyJs baseUrl 回归源码。生产 `ee10be443292e863d8a71d29fb436adfae37f627`、`cd9861d3c21077103e2ac68ed0ecc98f8d050def`；测试 `42d32a67388abf7e5be384177b3c66f79eedad85`、`2d9c53fdcde34649e6627691e83b383192af3a19`、`be5d360d396ec308b8416f86d31b59b3b54b7e86`。未运行 Gradle/测试/CI。
- **1090（CSS default SourceRule leading-@ special mode）：** `RuleAnalyzer.trim()` 去除普通规则开头 `@` 后，`AnalyzeByJSoup.getResultLast()` 仍按最后 token 识别 `text` / `textNodes` / `ownText` / `html` / `all` 等模式；其他 token 按属性名读取。本地此前无 suffix 分支一律读 `element.attr(branchExpression)`，现改为先调用 `parseValueMode()` 再使用统一提取路径，保留末尾空白的精确匹配。新增 `@text` / `@all` regression 源码。生产 `e5be9c12293e0142c8e5341606753ae6ed302323`；测试 `dcb3271ee835991d44e084bdf4f7bc8d97f7d4a2`。未运行 Gradle/测试/CI。
- **1091（CSS getResultLast 模式大小写与 raw branch 尾空白）：** 上游特殊 token `text` / `textNodes` / `ownText` / `html` / `all` 大小写精确匹配；本地 parseValueMode/parseExpression 改为 exact compare。SourceRule default CSS dispatcher 不再经 `resolve()` 整体 trim 分支，而是只做 leading `@`/ASCII whitespace trim，保留 trailing whitespace。新增 XML 大小写属性与 OR fallback raw branch regression。生产 `5afd099e965f6436fe888f920eec01b648759a15`、`c405b9cd1453099447affab8044c70c8824c1032`；测试 `4c2495158feda937047d877f6f3ec025b00a72fe`、`9d007fefdbe3ad6fa2de35c23bff51ff5636fda2`。未运行 Gradle/测试/CI。

- **1084（Dispatcher 显式 `@CSS:` 空规则的数据回退）：** 固定上游 `AnalyzeRule.SourceRule` 对 `@CSS:` 保留 Default mode，并由 `AnalyzeByJSoup.SourceRule` 将空 `elementsRule` 解释为当前 Element 的 `data()`；因此 `getStringList("@CSS:")` 返回元素数据。此前 dispatcher 在 `splitOuterExplicitCss()` 后遇到空表达式直接返回空列表，绕过了已对齐的 `CssRuleEvaluator` 数据回退。现将该分支交给 `CssRuleEvaluator.evaluateFromPayload()`，保留原生 Element data 语义；新增 dispatcher 级 script data 回归。生产提交 `c45163a552297c7e836edb509e4de21c1986d9c5`；测试提交 `e45a4e19432fa05d11c8e08b3a12d68167a505aa`。未运行 Gradle/测试/CI。
- **1083（JSONPath SourceRule 空 getStringList 结果）：** 固定上游 `AnalyzeByJSonPath.getStringList("")` 在构造 RuleAnalyzer 前直接返回空列表。本地 `evaluateSourceRuleFromPayload()` 走 `evaluateInternal(..., allowRulePrefix=false)`，此前把空规则错误映射为 `UNSUPPORTED_RULE` Failure；现仅 SourceRule 路径映射为空列表，通用 selector API 的 blank-rule Failure 保留。新增 SourceRule 空规则回归。生产提交 `932ede8a2f4da6d4f8bea4c5a6b41af3eddb1ed6`；测试提交 `c552e6e015e7fc8db26866f4d947aed977bad0e4`。未运行 Gradle/测试/CI。
- **1082（CSS SourceRule 空 elementsRule 的元素数据回退）：** 固定上游 `AnalyzeByJSoup.getStringList()` 对非空 `ruleStr` 先解析 `SourceRule`；若 `elementsRule` 为空（如 `@CSS:`），返回当前 Element 的 `data()`；只有整个 `ruleStr` 为空才返回空列表。本地 `CssRuleEvaluator.evaluateFromPayload()` 此前把两种情况都当成空集合/错误。现按 `sourceRuleSemantics` 区分：空输入返回空列表，非空 SourceRule 但空 elementsRule 返回 `root.data()`。新增 `@CSS:`、`@@` 与空输入回归。生产提交 `cdcd3e50486b6fedb99df9c63a42addc93605a0a`；测试提交 `4af9527ef88a722f8ad359c78e9f8ace58e025dd`。未运行 Gradle/测试/CI。
- **1081（JSONPath getStringList / getList 内嵌规则语义回归）：** 固定上游 `AnalyzeByJSonPath.getStringList()` 在单一路径时先执行 `innerRule("{$.")`；若有成功替换，直接将替换后的规则文本作为单个字符串项返回，不再二次读取该路径。`getList()` 则直接 `ctx.read<List<Any>>(rule)`，不做 innerRule 插值，读取异常按上游返回空集合。当前 main 的 `evaluateSourceRuleFromPayload()` 与 `evaluateSourceRuleValuesFromPayload()` 已分别实现这两种语义，无需生产代码修改；新增回归锁定两者差异，防止未来把 getStringList 的插值误套到 getList。测试提交 `bed9ad43fd4eff042440bb77ae89a868c4cf1db0`。未运行 Gradle/测试/CI。
- **1080（通用 collection dispatcher `||` 错误传播）：** 固定上游 CSS/XPath collection selector 在已执行分支发生解析异常时直接传播；只有正常空结果才继续 `||`。此前 `LegadoRuleExpressionDispatcher.evaluateCollectionBranches()` 使用 `evaluateNestedResult` 默认设置，可能吞掉 CSS/XPath Failure 并继续 fallback。现启用 `failOnOrBranchError=true`；selector-first Regex fallback 仍保留在单分支 callback 内，只有 callback 最终 Failure 才中断。新增 CSS invalid-first-branch 回归。生产提交 `82a2bb0f072f35eb3ef8c14df45ba73ffce2608c`；测试提交 `aa38751fa0f288174cf66214ebfb6707f087cd87`。未运行 Gradle/测试/CI。
- **1079（SelectorLegadoRuleRuntime CSS/XPath fallback 错误传播）：** 固定上游 `AnalyzeByJSoup` / `AnalyzeByXPath` 对已执行 selector branch 的 parse exception 不做 fallback catch；`||` 只在前一 branch 正常返回空结果时继续。configured selector path 启用 `failOnOrBranchError=true`；JSONPath path-read errors 仍由 adapter 转为 `Success(emptyList())`，空结果 fallback 保留。生产提交 `6421267136f0e0465d90edade4c54473c386ff5b`；测试提交 `1e6bea32b82f6ff4a499a994b21c9b033ee0e418`。未运行测试/CI。
- **1079（SelectorLegadoRuleRuntime CSS/XPath fallback 错误传播）：** 固定上游 `AnalyzeByJSoup` / `AnalyzeByXPath` 对已执行 selector branch 的 parse exception 不做 fallback catch；`||` 只在前一 branch 正常返回空结果时继续。此前 selector-only runtime 使用 `RuleCombinationEvaluator` 默认设置，可能把 CSS/XPath `Failure` 落入后续 branch。现 configured selector path 设置 `failOnOrBranchError=true`；JSONPath path-read errors 由 adapter 转成 `Success(emptyList())`，空结果 fallback 仍保留。测试修正：无效 CSS selector 的 fallback 应 Failure；普通空匹配的 fallback 仍 Success；union error 仍 Failure。生产提交 `6421267136f0e0465d90edade4c54473c386ff5b`；测试提交 `1e6bea32b82f6ff4a499a994b21c9b033ee0e418`。未运行测试/CI。

- **1078（CSS scalar `||` 解析失败立即中断）：** 固定上游 AnalyzeByJSoup 的 CSS selector exception 不会被 fallback 吞掉；失败分支抛错后不会执行后续 `||` 分支。本地 Task 1075 虽最终返回首个 Failure，却先把失败转成空列表交给 `evaluateNested()`，因此仍会继续运行后续分支。现将 scalar CSS 路径改用 `evaluateNestedResult(failOnOrBranchError = true)`，让已执行分支失败立即传播并停止后续分支；collection CSS 路径此前已使用该 fail-fast 入口，无需重复修改。新增组合 evaluator 回归，记录分支访问序列只包含失败的首分支。生产提交 `05f9d0b709245e8534b7e320947b440a96782a39`；测试提交 `8795593670fd0c999789fd0003f4935ceaaa7531`。未运行 Gradle/测试/CI。
- **1077（Dispatcher 跨 SourceRule 分支错误传播）：** 进一步核对固定上游 `AnalyzeRule`：外层 SourceRule 选择 selector mode 后，CSS/XPath selector exception 不会被 `||` 后续分支吞掉；JSONPath 的普通 path-read error 则已在其自身 adapter 转成空结果，仍可按上游 fallback。此前 dispatcher 通用 `evaluateCombined()` 默认允许任何 `EngineResult.Failure` 落入后续 fallback，导致 CSS/XPath 首分支异常可能返回后续成功值。现 dispatcher 所有 SourceRule combined paths 设置 `failOnOrBranchError=true`；JSONPath read errors 仍以 `Success(emptyList())` 进入 fallback，结构/解析异常继续传播。另补齐 XPath scalar `getString` 的 ordered `&&`,`||` splitter，避免提前校验未执行 fallback 分支。新增 dispatcher CSS invalid-first-branch 与 XPath scalar lazy-fallback 回归源码。生产提交 `64dfb9e86704f46eb20f8c0c4c2996f0182598cb`、`bb67d3f451e9a77404e1fe4a61912fe7494cdb73`；测试 `20fa3fa7a45846768b18d213b942f044a3d489a9`、`1a3d8442088c90d762394b5dd0164b589d25f8f2`。未运行测试/CI。

- **1075（CSS scalar `||` selector 异常传播）：** 固定上游 `AnalyzeByJSoup.getStringList/getString/getElements` 不捕获 selector parse exception；错误 fallback branch 不会被后续分支掩盖。此前本地 scalar CSS 在 `||` 中记录首个 Failure 后仍接受后续非空 branch，错误地返回 Success。现只要已执行分支出现 selector Failure 就传播该 Failure；后续 branch 仍遵循上游 `||` 惰性，不会在前一 branch 成功时执行。新增 CSS scalar fallback 无效伪类回归。生产提交 `8cb6930ece9c99a043747a8177ce5646f76a395e`、清理 `5ce6fcfa96b7b466eefe19f70182f055a65fe32d`；测试 `b2a2c8bcde33dd6ceb4f6aae9d9b1222456cbd26`。未运行测试/CI。
- **1076（CSS XML parser 失败回退 HTML）：** 固定上游 `AnalyzeByJSoup.parse(Any)` 对 XML 声明文本尝试 XML parser，只有成功才返回；失败继续 `parseSourceHtml()`。本地此前 XML parser 异常直接向外传播。现改为 `runCatching`，成功返回 XML Document，失败继续原 HTML parser；新增 XML 声明内容仍走 XML parser 的回归源码。生产提交 `49c3824875643b2269d6f5bda80b24d0a0f00f45`；测试 `24a36cef8b422623efd38cced60c879504c73207`。未运行测试/CI。

- **1072（RuleAnalyzer 首个组合符优先与分支惰性解析）：** 固定上游 `splitRule(vararg)` 先在整条表达式中选最早出现的组合符，再只按该组合符拆分；后续分支中的其他组合符仅在递归执行该分支时才解析。本地此前分别扫描 `&&/||/%%` 后再选最早项，可能提前验证后续未执行分支并错误失败。现新增按显式 delimiter 列表执行的上游顺序扫描，并将 JSONPath `getString` /独立 adapter 改为 `&&`,`||` 顺序入口；补充“首个 fallback 成功，后续分支含不完整 selector”回归源码。生产提交 `7e8fba6afcdceb88dd0c11c9aa7ce27b625beb4f`、`157457e98f6c66f8fdd764711f2c11c47e3d79a8`、`455317dfa918f53056fb80f5c0f4cf7fb00119d2`；测试提交 `8d489915e6c7e03818ddd8f01557099368de9082`、`a2d66c88fb`、`a6f559889e`。未运行测试/CI。
- **1073（XPath `||` 分支错误传播）：** 固定上游 `AnalyzeByXPath.getElements/getStringList/getString` 不在分支层吞掉 XPath selector 异常；前一 fallback branch 抛错时，不应继续尝试后续分支。本地 `RuleCombinationEvaluator` 此前允许 `||` 错误落入下一分支。现 XPath 路径启用 `failOnOrBranchError=true`，保留 JSONPath 自身 catch-and-empty 的独立语义；新增无效 XPath fallback 分支回归源码。生产提交 `8ca43abf5a7ba1a41592250ddcc0f8073b4752ab`；测试 `e1a04ed84dac2b0c31cac14e32462fbb3b32b2e9`、fixture 修正 `59d33b699255aa2af80c11dfbdcfcfa007c8e5fc`。未运行测试/CI。
- **1074（XPath XML parser 失败回退 HTML）：** 固定上游 `AnalyzeByXPath.strToJXDocument()` 仅在 XML 声明输入的 Jsoup XML parse 成功时直接返回；若 XML parse 抛错，继续使用 `parseSourceHtml()` HTML parser。本地此前只要以 `<?xml` 开头就直接返回 XML parse，错误时不再回退。现使用 `runCatching` 成功才 return，失败继续 HTML fallback；XML 声明检测也改为 `trim()` 而非仅 `trimStart()`。生产提交 `754a0af1455093afdc1d900cda9fc943774f7a98`。未运行测试/CI。

- **1072（RuleAnalyzer 最早组合符与 OR 延迟分支验证）：** 上游先找最早的 && / || / %%，然后按该操作符切分；后续 || 分支在前序分支已有结果时不会执行。本地多操作符候选扫描此前会分别完整扫描所有分隔符，导致后续未执行分支里的未闭合 selector 抢先报错。现新增带允许分隔符集合的 splitByFirstTopLevelOperator：非 Regex 路径先确定最早操作符，再仅对其之前的 selector 组做上游平衡验证；JSONPath scalar nested getString 和独立合同 adapter 改用此入口。新增 tokenizer、scalar/list evaluator、adapter 回归。生产提交 7e8fba6afcdceb88dd0c11c9aa7ce27b625beb4f、157457e98f6c66f8fdd764711f2c11c47e3d79a8、455317dfa918f53056fb80f5c0f4cf7fb00119d2；测试提交 8d489915e6c7e03818ddd8f01557099368de9082、a2d66c88fbfffe00794c54a9de7a221d53034e2b、a6f559889ed5ed8cc44d22bc28dbdf8d000b3cc8。未运行测试/CI。
- **1071（SourceRule capture mode 按 literal segment 推断）：** 固定上游 `SourceRule.splitRegex()` 对每个非 JS/@get literal segment 单独扫描 `$\d{1,2}`，且只扫描该 segment 第一个 `##` 之前；动态 `{{...}}` / `@get:{...}` token 本身不会因内部 `$1` 改变 mode。此前本地仅扫描整条原始 rule 第一个 `##` 前的文本，会漏掉更早的 `##` / JS token 之后、后续 literal segment 中的 capture group。现按 parsed literal parts 检查，保留 `$0` 的 mode 推断和参数形状，排除动态 token 内的 `$1`。新增两项回归源码覆盖 suffix 后的 literal capture 与 JS token 内 capture 不应触发 Regex。生产提交 `726364bfbabaf876ed45738094a4a4419e9b58b9`；测试提交 `4319a63597b62d15ec8ccdaea97573cd0088efd8`；fixture 修正 `cffbb23ab399369a93d450322e5c24d80a4b4c2f`。未运行测试/CI。

- **1070（RuleAnalyzer selector-specific + lazy balancing）：** 继续对照 `RuleAnalyzer.splitRule()` 与 `chompCodeBalanced/chompRuleBalanced`：上游只在发现分隔符后、且 selector `[` / `(` 位于该分隔符之前时才平衡该组；没有后续分隔符的残缺 selector 会原样交给选择器引擎。上游平衡也不是通用跨类型栈：普通模式只计当前 selector 的开/闭字符；codeMode 另计方括号深度，并只在方括号深度为零时计当前 selector 的括号。本地现采用 selector-specific balance helper，并先比较 separator 与 selector 的位置，避免提前拒绝尾部残缺规则。测试源码覆盖无分隔符的未闭合组、分隔符前/后的未闭合组，以及 codeMode 与普通模式对交叉括号的不同处理。生产提交 `c19e519b`、lazy 修正 `ddb10bb2`；测试提交 `3a062f32`。未运行测试/CI。

- **1069（RuleAnalyzer 顶层分隔符扫描）：** 顶层 `consumeToAny()` / `findToAny()` 不识别反斜杠转义；`splitRule()` 只对 `[` / `(` selector group 执行平衡跳过，不保护普通 `{...}`。本地 tokenizer 此前在顶层跳过转义字符、codeMode 额外保护花括号。现限定反斜杠跳过到 selector group 内，并移除花括号对顶层 operator 的屏蔽。生产提交 `1e7b6ffec90db3e873c62882765eeeda62836087`；测试 `a7bdea552ea934b888c0bf78a4481b3deaf466bc`；注释修正 `6259b84085b4cd85ac561c13e480943dd8c3d8f5`。未运行测试/CI。
- **1068（JSONPath 未解析内嵌规则游标推进）：** 上游 `innerRule()` 在平衡 token 的回调为空时，仍从闭合位置再跳过 `inner.length`；本地此前只跳到 `close + 1`，可能重扫 token 内部 marker。现空结果分支使用 `cursor = close + 1 + marker.length`，成功替换路径不变。生产提交 `67570b30`；测试 `b72928cf`。未运行测试/CI。
- **1067（JSONPath 内嵌规则未闭合恢复）：** 固定上游 `RuleAnalyzer.innerRule("{$.")` 遇未闭合规则时跳过当前 marker 后继续扫描。本地 `JsonPathRuleEvaluator.interpolateEmbeddedRules()` 此前 `close < 0` 直接结束；现改为 `cursor = open + marker.length` 后继续。生产提交 `12f43be3`；测试 `ac834760`。未运行测试/CI。

- **1067（JSONPath 内嵌规则未闭合恢复）：** 固定上游 `RuleAnalyzer.innerRule("{$.")` 遇未闭合规则时跳过当前 marker 后继续扫描。本地 `JsonPathRuleEvaluator.interpolateEmbeddedRules()` 此前 `close < 0` 直接结束；现改为 `cursor = open + marker.length` 后继续，保留 `startX` 和输出拼接。新增首个未闭合、成功替换后未闭合、后续多个有效 marker 三组回归源码。生产提交 `12f43be3`；测试提交 `ac834760`。未运行测试/CI，不代表通过。
- **1066（JSONPath 内嵌规则平衡扫描）：** 固定上游 `RuleAnalyzer.chompCodeBalanced('{', '}')` 同时追踪方括号与外层花括号；只在方括号深度为零时计数外层花括号，并在引号内外都跳过反斜杠后的字符。本地扫描器此前只追踪花括号，遇到 JSONPath filter 中转义的 `]` 或花括号时可能提前结束/错误配平。现按上游扫描顺序实现 `squareDepth` / `braceDepth`、双引号/单引号状态和 ESC 跳过；新增 regex 转义方括号、引号内 `}`、连续内嵌规则回归源码。生产提交 `e6799a69`；测试提交 `c16b6344`、fixture 修正 `8d6ec4f2`。未运行 Gradle/测试/CI，不代表验证通过。
- **1065（CSS record-root Element 类型修复）：** 第一层 Run #452 在 CssRuleEvaluator.kt 报 `Element.body()` 不存在，导致 `:integration-contract:compileKotlin` 失败。该路径的 root 静态类型为 Jsoup `Element`，但此前错误调用 `Document.body()`；现仅当 payload 实际是 `Document` 时取 body 的首个 record child，否则直接使用当前 Element，保持 native Element payload 语义。新增 CSS root-attribute 回归覆盖文本 fragment 与原生 Element。生产提交 `532caa57`；测试提交 `c7097378`。Run #452（Actions ID `49056642912`）失败，测试未执行；本修复尚未验证。
- **1064（RuleAnalyzer 顶层引号与组合分隔符范围）：** 固定上游 `RuleAnalyzer` 仅在平衡 `[]` / `()`（JSONPath code mode 还包括内嵌代码块）时追踪引号；顶层引号不会屏蔽 `&&/||/%%`。本地 tokenizer 此前全局保护顶层引号，现按上游限定 quote scope，新增顶层 `'left && right'` 分隔回归源码。生产提交 `90b10da8`；测试提交 `1dc47d6a`。未运行测试。
- **1063（AnalyzeUrl 内嵌模板分隔、evalJS 参数与本地上限）：** 固定上游 `RuleAnalyzer.innerRule("{{", "}}")` 使用下一个 `}}`，不解析 JavaScript 字符串/正则/注释中的括号；`AnalyzeUrl.replaceKeyPageJs()` 调用 `evalJS(it)`，不传当前 URL 作为 `result`。本地此前使用 JavaScript-aware end scanner 并向 `{{...}}` 注入当前 URL，还额外限制模板/表达式/表达式数/输出大小。现仅 AnalyzeUrl mode 改为 first-`}}`、调用 evaluator 无 result 参数，并跳过 16 KiB/256 KiB/64 KiB/512 项/512 KiB 本地模板限制；Parser-owned 模板仍保留既有限制。生产提交 `770a09c9`、`b40f2254`；测试提交 `3516cf9d`、`cb198e35`。未运行测试；Android Rhino adapter 的 result-null 绑定仍属于第三阶段宿主 ABI，不冒充已完成。
- **1062（AnalyzeUrl page token ASCII trim）：** 固定上游对选中的页码片段使用 `trim { it <= ' ' }`，不会删除 NBSP 等 Unicode 空白。本地此前使用 Kotlin `trim()`，会额外剥除 Unicode whitespace。现改为 ASCII `<= ' '` 清理，新增 NBSP 页码回归源码。生产提交 `35be0c2f`；测试提交 `1a5161bf`。未运行测试。
- **1061（RuleAnalyzer 表达式长度）：** 固定上游 `RuleAnalyzer.splitRule()` 不限制表达式长度；本地共享 `RuleExpressionTokenizer` 曾拒绝超过 16 KiB 的规则，在组合选择器进入 CSS/XPath/JSONPath 前就截断上游可执行范围。现移除该人为长度上限，新增 16 KiB 以上组合表达式回归源码。生产提交 `618fd054`；测试提交 `58160480`。未运行测试。

- **1060（AnalyzeUrl page token 惰性尖括号匹配）：** 固定上游 `pagePattern = Pattern.compile("<(.*?)>")` 的惰性匹配允许 token 内容包含额外 `<`；本地 `Regex("<([^<>]*)>")` 额外排除内部尖括号。现对齐 matcher，并新增 page=1 嵌套尖括号回归源码。生产提交 `7063c591`；测试提交 `9b3add10`。未运行 Gradle/测试/CI，不代表验证通过。

- **1059（AnalyzeUrl URI 预编码与最终 query suffix 一致性）：** 1058 修正最终请求 first-`?` 编码后，发现 URL resolver 预编码仍先按 `#` 截断，raw query 恢复也遗漏 fragment 后缀，导致 `?q=中文#chapter` 在最终阶段可能把 `%` 双重编码，且 URL-option JS 输入不完整。现统一按第一个 `?` 编码/恢复整个后缀并保留空 query marker；新增 resolver 三项与 gateway JS→transport 端到端回归源码。生产提交 `9d182fb0`；resolver 测试 `a1838885`；gateway 测试 `11a9bbe6`。未运行 Gradle/测试/CI，不能视为验证通过。

- **1058（AnalyzeUrl GET/HEAD query 与 fragment 分割顺序）：** 固定上游先取第一个 `?`，把其后全部文本（包括其后的 `#fragment`）交给 `analyzeQuery()`；OkHttp `encodedQuery()` 再将 query 安装在 fragment 前。`...?q=x#chapter` 会把 `#chapter` 编为 query 的 `%23chapter`；`...#chapter?q=x` 会把 query 移到 fragment 前；空 `?` 保留。本地此前先按 `#` 截断 query，现已按 first-`?` 语义修正，并新增三项回归源码。生产提交 `bd736576`；测试提交 `491928b6`，HEAD 覆盖扩展 `eb9870c3`。未运行 Gradle/测试/CI，不能视为验证通过。

- **1057（AnalyzeUrl URL-option headers 数值反序列化分支）：** 固定上游 `UrlOption.headers` 为 `Any?`；直接 JSON object 经 Gson `ObjectTypeAdapter` 使用 `LONG_OR_DOUBLE`（如 `3.0` 保留为 Double，header 文本为 `3.0`），JSON-string headers 经 `getHeaderMap()` 重新解析为 `Map<String, Any>` 并命中 `MapDeserializerDoubleAsIntFix`（如 `3.0` 转 Long，header 文本为 `3`）。本地此前统一使用 Map adapter 数值投影，导致直接对象格式被改写。现按输入形态分流并新增回归源码。生产提交 `eab9e6af`；测试提交 `e2b98955`，fixture 修正 `cb1ab243`。未运行 Gradle/测试/CI，不能视为验证通过。

- **1056（AnalyzeUrl POST body JSON/XML 识别边界）：** 固定上游 `String.isJson()` 仅检查 trim 后 `{...}` / `[...]` 首尾字符，不解析 JSON；`String.isXml()` 要求 trim 后同时以 `<` 开头、`>` 结尾。本地此前用 Gson 真解析 JSON，且 XML 只检查 startsWith(`<`)，会对 malformed-but-bracketed JSON 误做表单编码，并把未闭合 XML 误判为 XML。现按上游边界检查，新增 malformed JSON object/array、incomplete XML 与完整 XML 回归源码。生产提交 `83eb6f60`；测试提交 `a5bd660c`。未运行 Gradle/测试/CI，不能视为验证通过。

- **1055（AnalyzeUrl 内嵌模板与 AnalyzeRule 变量语义分离）：** 固定上游 `AnalyzeUrl.replaceKeyPageJs()` 对每个 `{{...}}` 直接调用 `evalJS()`；URL 阶段不把 leading-@ 表达式改派 AnalyzeRule，也不执行 AnalyzeRule `@get/@put`。本地 gateway 此前复用 parser 模板路径，导致两种语义串线。现增加 `analyzeUrlMode`：URL 模板始终走 JavaScript、跳过持久变量展开；gateway 仅对 `{{` 调用该阶段；parser-owned 模板保持原语义。新增 helper/gateway 回归源码。生产提交 `448e65c8`、`4aef75a7`、`7885908b`、`5b3192cc`、`2c9cc153`；测试提交 `1bb706f5`、`0a3046a3`。固定上游与 GitHub 回读完成；未运行 Gradle/测试/CI，不代表验证通过。

- **1054（AnalyzeUrl method/retry 默认值与旧合同记录复核）：** 对照当前 `main` 的 `LegadoUrlResolver`、`SourceRequestFactory`、`SourceHttpRequest` 与 `OkHttpSourceRequestClient`，确认普通请求仅 POST→POST、HEAD→HEAD、其余方法→GET；binary `type` 请求的 HEAD→GET；`retryCount` 默认 0，显式次数原样传递，transport 仅对可重试的已完成 HTTP 响应（非成功且非 3xx）按次数重试并关闭响应，不额外增加应用层 I/O retry，OkHttp 自带 `retryOnConnectionFailure` 仍启用。**未发现当前源码缺口**；修正 PoC-3 合同映射中仍声称支持额外 method、retry 默认 1，以及误称 `js/bodyJs`、`dnsIp/type` 被静默丢弃的过期条目。仅文档修正；未运行 Gradle/测试/CI，不能视为验证通过。

- **1053（AnalyzeRule Regex 资源限制上游一致性）：** 固定上游 `AnalyzeByRegex.getElement/getElements` 与 `AnalyzeRule.replaceRegex` 不限制输入长度、正则长度、`&&` 阶段数、匹配数、捕获组数、替换输出长度或执行时间。本地 SourceRule 专用入口此前套用 8 MiB、2,000 字符、8 阶段、10,000 匹配、64 捕获组和 250 ms 上限，会拒绝上游可执行的书源。现 `evaluateSourceRuleRows`、`evaluateSourceRuleElementRow` 与 `replaceSourceRule` 按上游直接执行；通用非 SourceRule helper 与净化 URL matcher 仍保留独立限制。新增超限输入/表达式/阶段/匹配/捕获组/替换输出回归源码。**风险：** 恢复上游行为会重新暴露灾难性回溯、长时间占用 CPU 与大结果集内存耗尽风险；这是明确的兼容性取舍。生产提交 `142a56093883f8fae8d771e9417f595dea5f1534`、`17b8301c32ec2bc1748ec86f78b952c13e2fee0a`；测试提交 `20e9aae3b46f3cd038fdd427fccf7d3ac7908705`、`323b7daecac487d425de989cb40e4b18220d51d1`。固定上游源码与 GitHub diff 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

- **1052（AnalyzeRule Regex 多段无匹配短路）：** 固定上游 `AnalyzeByRegex.getElement/getElements` 在每一段 `&&` 执行前先检查 `matcher.find()`；中间阶段没有匹配时立即返回 null/空集合，不会把空字符串传给下一段继续匹配。本地 `evaluate`、`evaluateScalar`、`evaluateRowsWithStages` 和 `evaluateSourceRuleElementRow` 此前在中间阶段无匹配时仍继续下一段；当第一段无匹配而下一段能匹配空输入时，会凭空生成结果。现四条执行路径均在中间阶段匹配数为 0 时按各自上游结果形状短路；新增回归源码覆盖普通 collection、scalar、capture rows、SourceRule rows 和 SourceRule element row。生产提交 `1f0e6a30bca2087786a812a0a22134582da96f31`；测试提交 `360455a4b6363699f259d1809f3e77b39fb08c75`。固定上游源码对照与 GitHub diff 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

- **1051（AnalyzeUrl enabledCookieJar nullable 语义）：** 固定上游 `AnalyzeUrl` 初始化 `enabledCookieJar = source?.enabledCookieJar == true`；只有严格为 `true` 才启用 CookieStore，`false`、显式 `null` 或无 source 都禁用。本地 `SourceRequestFactory` 原先使用 `source.enabledCookieJar != false`，会把显式 `null` 错误当作启用。现改为 `== true`，新增 `null` 回归测试；已有 true 默认和 false 测试共同覆盖三态。生产提交 `51f8847d5f1a4871a61aebee511dba2c1b7279ca`；测试提交 `5a09c34c0fc3e438515f9990f28a136029cac8dd`。固定上游源码对照和 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

- **1050（AnalyzeRule 默认 CSS HTML 解析器上游语义）：** 固定上游 `AnalyzeByJSoup.parse(doc: Any)` 对非 Element/JXNode 的文本输入使用共享 `parseSourceHtml()`；该解析器将 HTML namespace 的标签设为 self-closing，尤其让书源常见的 `<a/>` 立即闭合。本地 CSS payload parser 此前使用默认 Jsoup HTML parser，会忽略非 void 标签的 self-closing 标记，导致 `<a/>tail<a>two</a>` 等旧书源 HTML 的 DOM 结构与上游不同。现 CSS HTML 文本解析改为 pinned `TagSet.Html + Parser.htmlParser().tagSet(tags)`，XML 仍走 XML parser，并保留本地 baseUri；新增 JS 返回 HTML 字符串后进入 CSS scalar/list SourceRule 的回归源码。生产提交 `5e56ccd6eadb0afaa7d9890d8a2f205f9e472f10`、`48b941f8ea10ec543da75fb57f07b7756c25bf60`；测试提交 `ca0522b7f4168bfe471fe45ff6be419c40980a0e`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

- **1049（AnalyzeRule 默认 CSS 原生 DOM payload 传递）：** 固定上游 `AnalyzeByJSoup.parse(doc: Any)` 对 `Element` 直接复用、对元素型 `JXNode` 使用其 `asElement()`，其他类型才按 `toString()` 解析。本地 context-enabled scalar/list SourceRule 默认 CSS 分支此前统一从 `SourceDocument.body` 重建 DOM，JS 返回的 Element/JXNode 会丢失原节点上下文。现将 `CssRuleEvaluator` 的 scalar 选择路径重构为基于既有 root Element 执行，并新增 `evaluateFromPayload()`；dispatcher scalar/list 两条默认 CSS 分支均直接传递原生 payload，普通文本输入仍保留原 URL baseUri。新增 JS→JXNode→CSS scalar/list 回归源码。生产提交 `4ab737882f39747388b5507eef203f3009effc1a`、`551eaad8a2eb5115cf25cbe4206a731223e174c3`；测试提交 `d80f753cedd36e3f005aaa4cfd264c80dfd9fe4f`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

- **1048（AnalyzeRule JS→XPath 原生 payload 传递）：** 固定上游 `AnalyzeByXPath.parse(doc: Any)` 对 `JXNode`（元素节点保持原节点）、Jsoup `Document`、`Element`、`Elements` 有专门分派，其他类型才按 `toString()` 解析。本地完整 scalar/list SourceRule dispatcher 此前将中间值写入 `SourceDocument.body` 后调用仅接受文本的 XPath 入口，导致 JS 返回的原生 `JXNode` 丢失节点上下文。现新增 payload-aware XPath scalar/list 入口：scalar 复用 `AnalyzeByXPath.getString` 的 `&&/||` 语义，list 复用原生节点选择并映射 `asString()`；两条完整 SourceRule 链均直接传递当前 payload。新增 JS→JXNode→XPath scalar/list 回归源码。生产提交 `6631e36ab37f6021e92f55fa16ad79f798ea6e14`、`3a76d2da772670b75f65ed840d0ddb8c7bb49b37`；测试提交 `d6dc628ece6f85264b5ebc7cd79aa1ed38c6f7cf`、`ecefb5a3687b169e763c039966062867c52e3ef8`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

- **1047（AnalyzeRule JS→JSONPath 原生 payload 传递）：** 固定上游 `AnalyzeByJSonPath.parse(json: Any)` 对非 String 输入直接 `JsonPath.parse(json)`；JS SourceRule 返回的 Map/List 会原样作为下一 JSON SourceRule 的输入。本地 scalar/list 链此前把中间 `Any` 转成 `current.toString()` 塞进 `SourceDocument.body`，Kotlin Map/List 文本不是 JSON，导致 `@Json:` 后续阶段解析失败或取空。现新增 payload-aware JSON scalar/list 入口，并让两条完整 SourceRule 链将当前原生值直接交给 JSONPath；新增 JS→Map→JSON scalar、JS→List<Map>→JSON list 回归源码。生产提交 `2ce9210a026bc8b9162f2200456e53126e9c617d`、`b1c71e3454e88d3835be8b5e55583371c88d72bd`、`f13d9e1681a3111e91139dbba21ba77ba93e45ff`；测试提交 `ba0e608c04411df190504f3a62f93269c21285e9`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

- **1043（AnalyzeRule `@put` 非 primitive JSON 值投影）：** 对齐固定上游 `StringJsonDeserializer`；本地 parser 现保留数组/对象的紧凑 JSON 文本，新增数组、primitive、null 回归源码。仅源码回读，未运行测试/CI。

- **1042（BaseSource 登录头同站门禁与 URL-option 覆盖顺序）：** 已实现原始 mUrl 同站判断、relative/baseUrl fallback、registrable-domain fail-open、source/default → login → URL-option 精确键名合并；跨站不自动带 saved login headers，显式 URL-option headers 保留；保留 1041 headerMapF bypass。新增模型/解析器/factory/session 桥接与回归源码；未运行测试，未验收。

- 第三类登记范围：0601–1113，共 513 条。
- 历史记录混合包含 Actions 运行、代码提交、测试和审计任务；纳入序号不是 Actions 次数，也不是通过数量。已取消的 Actions 运行不列入必读摘要。
- 原四册逐条历史文件已删除，当前只保留简表；Git 历史仍保留删除前版本。

## 历史索引锚点（1043–1056；最新登记见文件顶部 1113）

- **1056（AnalyzeUrl POST body JSON/XML 识别边界）：** 固定上游 `String.isJson()` 仅检查 trim 后 `{...}` / `[...]` 首尾字符，不解析 JSON；`String.isXml()` 要求 trim 后同时以 `<` 开头、`>` 结尾。本地此前用 Gson 真解析 JSON，且 XML 只检查 startsWith(`<`)，会对 malformed-but-bracketed JSON 误做表单编码，并把未闭合 XML 误判为 XML。现按上游边界检查，新增 malformed JSON object/array、incomplete XML 与完整 XML 回归源码。生产提交 `83eb6f60`；测试提交 `a5bd660c`。未运行 Gradle/测试/CI，不能视为验证通过。

- **1053（AnalyzeRule Regex 资源限制上游一致性）：** 固定上游 `AnalyzeByRegex.getElement/getElements` 与 `AnalyzeRule.replaceRegex` 不限制输入长度、正则长度、`&&` 阶段数、匹配数、捕获组数、替换输出长度或执行时间。本地 SourceRule 专用入口此前套用 8 MiB、2,000 字符、8 阶段、10,000 匹配、64 捕获组和 250 ms 上限，会拒绝上游可执行的书源。现 `evaluateSourceRuleRows`、`evaluateSourceRuleElementRow` 与 `replaceSourceRule` 按上游直接执行；通用非 SourceRule helper 与净化 URL matcher 仍保留独立限制。新增超限输入/表达式/阶段/匹配/捕获组/替换输出回归源码。**风险：** 恢复上游行为会重新暴露灾难性回溯、长时间占用 CPU 与大结果集内存耗尽风险；这是明确的兼容性取舍。生产提交 `142a56093883f8fae8d771e9417f595dea5f1534`、`17b8301c32ec2bc1748ec86f78b952c13e2fee0a`；测试提交 `20e9aae3b46f3cd038fdd427fccf7d3ac7908705`、`323b7daecac487d425de989cb40e4b18220d51d1`。固定上游源码与 GitHub diff 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

## 上一项登记：1049

- **1049（AnalyzeRule 默认 CSS 原生 DOM payload 传递）：** 固定上游 `AnalyzeByJSoup.parse(doc: Any)` 对 `Element` 直接复用、对元素型 `JXNode` 使用其 `asElement()`，其他类型才按 `toString()` 解析。本地 context-enabled scalar/list SourceRule 默认 CSS 分支此前统一从 `SourceDocument.body` 重建 DOM，JS 返回的 Element/JXNode 会丢失原节点上下文。现将 `CssRuleEvaluator` 的 scalar 选择路径重构为基于既有 root Element 执行，并新增 `evaluateFromPayload()`；dispatcher scalar/list 两条默认 CSS 分支均直接传递原生 payload，普通文本输入仍保留原 URL baseUri。新增 JS→JXNode→CSS scalar/list 回归源码。生产提交 `4ab737882f39747388b5507eef203f3009effc1a`、`551eaad8a2eb5115cf25cbe4206a731223e174c3`；测试提交 `d80f753cedd36e3f005aaa4cfd264c80dfd9fe4f`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

## 上一项登记：1048

- **1048（AnalyzeRule JS→XPath 原生 payload 传递）：** 固定上游 `AnalyzeByXPath.parse(doc: Any)` 对 `JXNode`（元素节点保持原节点）、Jsoup `Document`、`Element`、`Elements` 有专门分派，其他类型才按 `toString()` 解析。本地完整 scalar/list SourceRule dispatcher 此前将中间值写入 `SourceDocument.body` 后调用仅接受文本的 XPath 入口，导致 JS 返回的原生 `JXNode` 丢失节点上下文。现新增 payload-aware XPath scalar/list 入口：scalar 复用 `AnalyzeByXPath.getString` 的 `&&/||` 语义，list 复用原生节点选择并映射 `asString()`；两条完整 SourceRule 链均直接传递当前 payload。新增 JS→JXNode→XPath scalar/list 回归源码。生产提交 `6631e36ab37f6021e92f55fa16ad79f798ea6e14`、`3a76d2da772670b75f65ed840d0ddb8c7bb49b37`；测试提交 `d6dc628ece6f85264b5ebc7cd79aa1ed38c6f7cf`、`ecefb5a3687b169e763c039966062867c52e3ef8`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

## 上一项登记：1047

- **1047（AnalyzeRule JS→JSONPath 原生 payload 传递）：** 固定上游 `AnalyzeByJSonPath.parse(json: Any)` 对非 String 输入直接 `JsonPath.parse(json)`；JS SourceRule 返回的 Map/List 会原样作为下一 JSON SourceRule 的输入。本地 scalar/list 链此前把中间 `Any` 转成 `current.toString()` 塞进 `SourceDocument.body`，Kotlin Map/List 文本不是 JSON，导致 `@Json:` 后续阶段解析失败或取空。现新增 payload-aware JSON scalar/list 入口，并让两条完整 SourceRule 链将当前原生值直接交给 JSONPath；新增 JS→Map→JSON scalar、JS→List<Map>→JSON list 回归源码。生产提交 `2ce9210a026bc8b9162f2200456e53126e9c617d`、`b1c71e3454e88d3835be8b5e55583371c88d72bd`、`f13d9e1681a3111e91139dbba21ba77ba93e45ff`；测试提交 `ba0e608c04411df190504f3a62f93269c21285e9`。固定上游源码对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不能视为验证通过。

## 上一项登记：1046

- **1046（AnalyzeRule 捕获组非字符串 List 元素类型语义）：** 固定上游 SourceRule.makeUpRule() 将结果按 List<String?> 读取捕获组；List 元素按 String 类型访问，null 不插入文本，非字符串元素不会被主动 toString() 转换；非 List 输入仍回退原始 $n token。本地此前使用 List<*> 并调用 toString()，额外接受并字符串化任意对象。现改为 List<String?> typed access；新增 null 捕获与非字符串元素类型转换失败的回归源码。生产提交 167045d796dd4f56c61b7662f808b7de112f834e；测试提交 8f6bd0a79a3d8de799c061c251a66887e9dd3785。固定上游静态对照与 GitHub 回读完成；未运行测试/Gradle/CI。

## 上一项登记：1045

- **1045（AnalyzeRule `$01` 前导零捕获编号回退）：** 固定上游 `splitRegex()` 将 `$01` 的数字部分解析为索引 1，但仍把原始 token `$01` 存入 `ruleParam`；`makeUpRule()` 在输入不是 List 时回退插入原 token，因此结果保留 `$01`。本地 parser 此前只保存规范化索引 `1`，preparer 回退时会错误输出 `$1`。现改为保留原始捕获 token，执行列表捕获时再解析索引；新增 parser/preparer 回归覆盖 `$01` 对 List 与 scalar 的不同结果。仅固定上游静态对照与 GitHub 回读；测试未执行。

## 上一项登记：1044

- **1044（AnalyzeRule `$0` 参数计数与 NativeObject 快捷分支）：** 固定上游 `SourceRule.splitRegex()` 会把每个 `$n`（包括 `$0`）记录为独立 ruleParam；仅索引大于 0 的项作为 capture 引用替换，`$0` 仍按普通字面文本保留，但计入 `getParamSize()`。本地 parser 此前将 `$0` 与相邻字面量合并，导致 `NativeObject` 的 `getString/getStringList` 可能误走 property lookup，而非在参数数大于 1 时返回展开规则。现保留独立 literal part，新增 parser 与 NativeObject list 回归源码。仅固定上游静态对照和 GitHub 回读；未运行 Gradle/测试/CI。

## 上一项登记：1043

- **1043（AnalyzeRule `@put` 非 primitive JSON 值投影）：** 固定上游 `StringJsonDeserializer` 对 JSON primitive 使用 `asString`、null 映射为空值（随后 `getString(null)` 写入空字符串）、对象/数组映射为紧凑 JSON 文本。本地 `LegadoSourceRuleParser` 此前忽略数组值，导致 `@put:{"items":[1,"two",null]}` 丢失变量；现按上游投影保留 object/array JSON 文本（当前 `@put` 正则语法可直接覆盖数组；嵌套对象值仍受上游相同捕获语法限制）。新增 parser 回归覆盖数组、primitive、null。仅源码静态对照与 GitHub 回读；未运行 Gradle/测试/CI。

- **1041（AnalyzeUrl 显式 `headerMapF` / `proxy` 兼容修复，含获准跨阶段桥接）：** 已将非 null override（含空 map）与 null/解析失败区分；override 整体替代 source headers、默认 UA 和 saved login headers。精确小写 `proxy` 只从选中的 headerMapF/source map 提取，URL-option `proxy` 保留普通 header。新增 factory、login-session、Rhino connect 回归源码并接入生产桥接；GitHub 回读完成，未运行测试/CI，不能报通过。

- **1040（AnalyzeUrl 显式 `headerMapF` 覆盖语义审计；审计完成，桥接修复延后第三阶段）：** 固定上游 `AnalyzeUrl` 构造器先执行 `(headerMapF ?: source?.getHeaderMap(hasLoginHeader && isLoginHeaderSite(mUrl)))`，因此任何非 null `headerMapF`（包括空 Map）整体替代 BaseSource source headers、默认 User-Agent 与 login headers；null 才回退 BaseSource headers。选中的 map 中精确小写 `proxy` 在初始化时提取为代理配置并从普通 header 移除；之后 URL-option `headers` 仍按精确键名写入/覆盖该 map。固定上游 `JsExtensions.ajax(url)`、`connect(url)` 不传 `headerMapF`，应继承 source headers；`connect(url, header, timeout)` 将可解析 JSON header map 作为非 null override 传入，`{}` 也会清空 BaseSource headers，null/解析失败则回退 source headers。当前本地 `RhinoSafeSourceJavaExtensions.connect(url, headers)` 将 `null` 与 `{}` 都解析成空 Map，再经 `RhinoSourceScriptRuntime.sourceHttpRequest` → `BadcatReadingEngineFactory` → `SourceRequestFactory.create`；factory 始终合并 source headers 与显式 headers，故非空 override 仍错误保留 source headers，空 override 也无法表达“清空”。`java.ajax(url)` 无显式 header-map 参数，继承 source headers 属正确方向，不应误改为 override。该缺口位于 Rhino Java bridge 与 login-session policy 的联动：若仅修改 request factory 而不同时抑制 `SourceLoginSessionRequestClient` 注入的 login headers，仍无法复现上游完整 override 语义。因此本轮只完成静态审计，不改产品代码/测试，不提前进入第三阶段。无 Gradle、测试、CI、APK、服务器操作；原版 APK/数据保持只读。

- **1039（AnalyzeUrl 默认 User-Agent 与 URL-option header 顺序）：** 固定上游 BaseSource.getHeaderMap() 先解析 source headers；若不存在任何大小写变体的 User-Agent，先插入 AppConfig.userAgent；再按 hasLoginHeader 与初始 URL 同站判断合并 login header；AnalyzeUrl.analyzeUrl() 最后按精确键名应用 URL-option headers。此前本地 transport 在所有 headers 合并后才尝试补默认 UA，导致仅提供小写 user-agent 的 URL-option header 错误抑制默认 UA。现为 SourceHttpRequest 增加显式默认 UA 插入时序标记：默认 UA 在 URL-option headers 之前加入；精确 User-Agent option 替换默认值，大小写不同的 option key 与默认 UA 并存；直接 transport 调用保留原 fallback。新增 factory 与真实 socket transport 回归源码。生产提交 ba3ad8d5e98d1a7d3db0161bcf7fd67b99b80dd5、6542b08f7bf4a90a1b5ab9a7e988ea7db58326ab、3bea0e1da8d22929de2b5d24fe6cb6415aa14623；测试提交 a8ef49ac00402aabe305d92ea8d73064942f7139、bfae02067e7cba02f99946ed29e24d527a5e45c5。固定上游对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不视为验证通过。**阶段边界：** 当前 SourceLoginSessionRequestClient 仍把 login headers 以大小写不敏感方式在 URL-option headers 之后覆盖，并未实现上游 isLoginHeaderSite() 同站门禁；动态 source header JS 与 putLoginHeader() 的 CookieStore side-effect 也尚未接入。这些属于第三阶段 BaseSource/Rhino host adapter，不在本次第二阶段改动范围，必须在第三阶段按固定上游一并修正。
- **1038（AnalyzeUrl source header JSON null 值）：** 固定上游 `BaseSource.getHeaderMap()` 使用 `StringJsonDeserializer`，JSON null 先成为 nullable String；`AnalyzeUrl.init()` 再对 header entry 的 value 调用 `toString()`，因此最终请求头值为字面字符串 `"null"`，并非拒绝整份书源。此前本地 `SourceRequestFactory.parseHeaders()` 主动拒绝 null header value，导致上游可运行的书源被判为 `INVALID_SOURCE`。现改为将 JSON null 映射为 `"null"`，保留 primitive `asString`、object/array 紧凑 JSON 字符串行为；新增回归覆盖 null `User-Agent` 与普通 header。另核对 `HttpHelper` 的 User-Agent sentinel：值为 `"null"` 时移除该头，不添加默认 UA，本地 transport 已有相同分支，无需重复改造。生产提交 `5389a073130e6c78b6037deb8b7c142b15b8a709`；测试提交 `ddf8489868df3d9daa1f91b556ce81f880726b0a`。固定上游对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不视为验证通过。
- **1037（AnalyzeUrl POST Content-Type 精确键名与空白分支）：** 固定上游 `AnalyzeUrl` 用 `headerMap["Content-Type"]` 精确键名决定是否 `analyzeFields`（`isNullOrEmpty`），请求阶段则按 `encodedForm 非空 || body.isNullOrBlank()` 选择 `postForm`，否则仅对精确且非空白的 Content-Type 使用自定义媒体类型，剩余情况走 `postJson`。此前本地 encoder 用 `isNullOrBlank`，把空白 Content-Type 当作缺省并错误 form 编码；transport 又忽略大小写查找 Content-Type、对空白值也当作显式媒体类型，并以 `toMediaTypeOrNull` 静默吞掉非法媒体类型。现统一精确键名、区分 empty 与 blank，空 body 固定 form，whitespace-only exact Content-Type 保留原 body 并走 JSON media；form media 使用上游无 charset 的 `application/x-www-form-urlencoded`，JSON 使用 `application/json; charset=UTF-8`，非法媒体类型按上游抛错。新增 factory 与真实 socket transport 回归源码。另复核 retry：0988 已覆盖 Int 字段数字/default coercion，0989 已覆盖 status retry 在 body 消费前、IO failure 不重试；当前实现已覆盖，本轮不重复改造。生产提交 `607f708994a51b56bb9254463d535ef4c2dc0200`、`5286bf7670e2c84b6fc39a13b34632d0401218b2`；测试提交 `b6a9f760b0722077f1c71186e112217beed00d4a`、`232e795f923eb9a79443764469b563517ee65612`。固定上游对照与 GitHub 回读完成；未运行 Gradle/测试/CI，不视为验证通过。
- **1036（AnalyzeUrl charset 惰性校验与 dnsIp alternate 顺序）：** 固定上游 `UrlOption.charset` 只在实际 query/form 编码时被 `encodeParams` 使用；AnalyzeUrl 先运行 URL-option `js`，之后才对最终 URL/body 编码。本地此前在 resolver 与 request factory 无条件校验 charset，并在 URL-option `js` 前用指定 charset预编码中间 URL，导致无参数请求、JSON/XML/显式 Content-Type body、或由 URL js 删除 query 的请求也错误失败。现将中间 URL 编码降为 URI-safe 预处理，遇非法 charset仅用 UTF-8 暂存；真正的 post-js query/form 编码仍按指定 charset校验，且编码异常保留为 AnalyzeUrl 初始化阶段失败，不被 `isTest` 转成合成 HTTP 响应。另对齐 `@SerializedName(value="dnsIp", alternate=["resolveIp"])`：两别名同时出现时按 JSON 出现顺序由最后一个值生效，不再固定优先 `dnsIp`。新增 resolver、factory、gateway 回归源码。生产提交 `a420125a8dd6317f48d995577e4e2d32d2bd8747`、`f59349d83490fec4b3097cf3aa12578507bf8730`、`12779fcf7fa4e9e0fbc23e2d2ef0ce8bd0d75cad`、`a0e858e23e0f824e24e915bf839f80a4431c9508`、`b3e3292326d5d1814904095a4de505aa494f8503`、`a6fc865ce8a283958e48c54c24855c703f59f7d8`；测试提交 `3cbc2b1c1098ac3d29ccc9b6b875f25990df8a1e`、`1c3f17d74b4c0970712d7fcf5b5c5323582627f8`、`1ea900c5f74a38bbc439d4c0b938cb25a5aecbb4`、`12779fcf7fa4e9e0fbc23e2d2ef0ce8bd0d75cad`、`5415fe1049be66e34d4b38e5e055c15d844bc483`、`a9b6056e0c8d42c844516b20bb3a8710a10e2ca5`。固定上游对照及 GitHub 回读完成；未运行 Gradle/测试/CI，不视为验证通过。
- **1035（AnalyzeUrl JSON body Gson Any 往返序列化）：** 固定上游 `UrlOption.body` 在 JSON object/array 输入时由 Gson `Object` adapter 读成 `LinkedTreeMap/List` 与 `LONG_OR_DOUBLE` 数值，再由 `getBody()` 通过项目 `GSON.toJson()` 重新序列化（pretty printing、禁用 HTML escaping、保留插入顺序、默认省略对象 null 字段）。本地此前直接返回 `JsonElement.toString()`，会保留 `1.00`/`1e3` 原始数字字面量并输出紧凑 JSON，和上游请求体不同。现按 `LONG_OR_DOUBLE` 转换为 Long/Double、使用插入顺序 Map，并按上游 GSON 配置重新序列化；普通 String body 仍原样保留。新增 JSON object body 与 String body 回归源码。生产提交 `4565f341ead189538dcad487fc7c3e57f9295cd3`；测试提交 `19b5d7ec8b31154284322975d8ca2c560bc87e06`、`781e074190cf4b411f331d2af59c6eb1efd7c3f6`。静态对照与源码回读已完成；未运行 Gradle/测试/CI，不视为验证通过。
- **1034（AnalyzeUrl UrlOption Long 字段精确整数转换）：** 固定上游 `UrlOption.serverID/webViewDelayTime` 为 `Long?`，由 Gson 的 Long adapter 解析；本地此前使用 `JsonPrimitive.asLong`，对 `42.5` 等数值可能截断为 `42`，未能按上游拒绝整个 URL-option 对象。现改为 `toBigDecimal().longValueExact()`，只接受范围内精确整数，保留 `42.0 → 42L`，拒绝小数与 Long 溢出；增加 serverID/webViewDelayTime 的回归源码。生产提交 `6b928230c7a10cce5f9f23ce16e6995e6b75ec13`；测试提交 `59dd4541ef874a564d9bb3609afba3cef8810032`。静态对照与源码回读已完成；未运行 Gradle/测试/CI，不视为验证通过。
- **1033（AnalyzeUrl UrlOption Gson 字段直读与空白值）：** 固定上游先用 `GSONStrict/GSON` 反射反序列化 `UrlOption`，JSON 字段不会调用类中的 setter；`StringJsonDeserializer` 保留空字符串和空白字符串。此前本地解析器用 `isNotBlank` 把 `type/charset/origin/js/bodyJs` 等值清空、trim `dnsIp/resolveIp`，并把空白 body 转成 null；请求工厂还用 `type.isNullOrBlank()` 拒绝空白 `type` 的 data URI。现按上游保留 Gson 直读值，只有 `type == null` 才关闭 type 模式，data URI 同样只检查 null；新增/修正 resolver 与 factory 回归，覆盖空白 type、data URI、charset、origin、JS、bodyJs、dnsIp 与 body。生产提交 `2b70703b7564e9521b124488bba42c479fcfc55e`、`a9de0db35a7578460488dfc2569f4816a11e2cf6`；测试提交 `db0476c54e1cb48599dfab331b9342da0d980d15`、`20f6b085cd0c37f14461a50bc7132f698825abef`、`f23494a39f558087663baee9223f488f07206c9b`。静态对照与源码回读已完成；未运行 Gradle/测试/CI，不视为验证通过。
- **1032（AnalyzeUrl URL-option 嵌套 header Map 顺序）：** 固定上游 `GSON` 的 `MapDeserializerDoubleAsIntFix` 使用 `LinkedTreeMap`，其遍历顺序保留 JSON 属性插入顺序；本地 `LegadoUrlResolver` 此前用 `TreeMap` 对嵌套 header 对象按键名排序，改变 `AnalyzeUrl.init()` 最终写入 header 的字符串值。现改为 `LinkedHashMap`，并将回归期望从排序结果 `{enabled=true, token=abc}` 修正为上游插入顺序 `{token=abc, enabled=true}`。生产提交 `3df3b057a405bba2d17a95612c5a77527202d81b`；测试提交 `d928bc544940ba8c737866cf9d8f3b2598c7e1ea`。静态对照并回读已完成；未运行 Gradle/测试/CI，不视为验证通过。
- **1031（AnalyzeByJSoup scalar 后缀按字面属性名提取）：** 固定上游 `AnalyzeByJSoup.getResultLast` 仅对 `text`、`textNodes`、`ownText`、`html`、`all` 使用专门分支；其余所有后缀均直接调用 `element.attr(lastRule)`。本地此前把 `@tag` 当标签名提取、把 `@attr(name)` 解包成属性名，均偏离上游。现统一为未知后缀按完整字面属性名读取；`@href/@src` 在 AnalyzeRule 路径保持原始属性值（`resolveUrls=false`），集合选择器链中的 `tag.name` 语法不变。同步移除 TOC/书籍详情/搜索/正文适配器对 `@href/@src` 的 `@attr(...)` 重写，并将默认属性后缀改为 `@name`。回归覆盖 `@tag`、`@attr(data-id)`、根元素属性、搜索字段与 TOC URL。生产提交 `2c74ac6`、`8eb1808`、`f296d48`、`b9d5714`、`fc0604d`、`b72e709`、`43d5f5a`、`417baef`、`2a576df`、`05882e0`、`38a780f`、`5a79816`；测试提交 `a81d789`、`ff50a87`、`48f9749`、`998fca7`、`4bf2d88`、`8c8ecd5`。未执行 Gradle/测试/CI；本条纠正并取代旧记录中将 `@tag`/`@attr(...)` 视作特殊标量提取器的本地扩展说明。
- **1030（AnalyzeByJSoup ElementsSingle 多点号索引语义复核）：** 对照固定上游 `ElementsSingle.findIndexSet` 逐行确认：扫描从规则尾部开始，遇到第一个 `.`/`!` 分隔符即设置 `beforeRule` 并返回；因此 `tag.div.1.0` 只把末尾 `.0` 作为索引，`tag.div.1` 保留给 special-head 解析（`rules[0]`/`rules[1]`），并不会把 `.1.0` 合并为多个索引。本地 `LegadoElementIndex.parse` 的最后分隔符解析与该行为一致，**没有兼容缺口**。本轮曾尝试的多点号索引扩展及两项回归测试已撤回，净变更为零；撤回提交：生产 `5696490`、索引测试 `a4d244b`、CSS 测试 `8b15a32`。未执行 Gradle/测试/CI。
- **1029（AnalyzeByJSoup collection `@` 链与 ElementsSingle 特殊头交互）：** 对照固定上游 `AnalyzeByJSoup.getElements` 的递归 `@` 链和 `ElementsSingle.getElementsSingle/findIndexSet`，发现本地 `selectLegadoStep` 对裸 `text`/`class`/`tag`/`id` 特殊头使用 `getOrNull(1).orEmpty()`，将上游直接访问缺失 `rules[1]` 的失败行为静默改成空集合。现改为按上游直接访问第二段参数；`div.book@text` 返回 typed Failure，`a.title@href` 仍是合法标签选择且结果为空。另新增 `div.book.9@a.title || div.book.1@a.title` 回归，覆盖组合分支内索引先于下一 `@` 选择阶段执行。生产提交 d3c2128，测试提交 e9ffa54；未执行 Gradle/测试/CI。
- **1028（AnalyzeByJSoup.getElements `||` selector failure 边界）：** 固定上游 CSS collection `getElements` 对 `||` 仅在前一分支成功但结果为空时继续 fallback；`temp.select`/ElementsSingle 抛出的 selector 解析错误会直接中止，不会被后续分支吞掉。发现共享 RuleCombinationEvaluator 的 result-aware `||` 默认把 Failure 当作可 fallback 分支，导致 CSS collection 错误地允许 malformed/unsupported selector 后继续。现新增 `failOnOrBranchError` 策略参数，CSS typed collection 路径启用 fail-fast；空结果分支仍允许 fallback，其他调用默认行为不变。回归测试覆盖 `div:unsupported-pseudo || div.book` 失败，以及 `div.missing || div.book` 成功 fallback。源码提交 b47eea5、724fb0c，测试提交 8be60a5；未执行 Gradle/测试/CI。
- **1027（AnalyzeByJSoup.getElements @ 链与标量提取后缀边界）：** 固定上游 AnalyzeByJSoup.getElements 对非显式 @CSS: 规则按 @ 拆分，并对每一段递归执行元素选择；@text、@textNodes、@ownText、@html、@all、@href、@src、@tag、@attr(...) 是 scalar getStringList 的结果提取后缀，不会在 collection-root getElements 中被剥除。发现本地 CssRuleEvaluator.evaluateElementNodesFromRoot 错误把这些终段当成标量后缀并删除，导致集合结果错误保留父节点。已移除 isCollectionValueSuffix 特判，所有 @ 段均进入 collection selector chain；新增回归 collectionRootsTreatScalarExtractionSuffixesAsFurtherElementStages，覆盖 div.book@text 与 a.title@href 的上游空集合行为。scalar getStringList 提取行为不变。源码提交 1c9eaea，测试提交 813be76；未执行 Gradle/测试/CI。
- **1026（AnalyzeRule getElement/getElementsRaw/getElements mode result shape 与 raw/final unwrap 分界）：固定上游矩阵：getElement 的 CSS→Jsoup Elements、XPath→List<JXNode>、JSON→getObject 原始值、JS→原始 Any、WebJS→Map/null、Regex→首个 capture row；getElementsRaw 的 CSS→Elements、XPath→JXNode 列表、JSON→getList 列表（非 List/读取失败为空）、JS→原始 Any、WebJS→Map 数组/null、Regex→capture rows。getElements 仅在最终阶段展开 List/Array/NativeArray，过滤 null 与 Scriptable.NOT_FOUND；标量/普通对象/null 返回空列表。当前 getElement typed dispatcher 已保留上述各模式原生形状；新增 LegadoCollectionPipelineEvaluator.evaluateRaw 作为多段 getElementsRaw 对应入口，返回最终 mode-native stage envelope，evaluate 统一调用 unwrapFinalValues 对应 getElements。发现旧 evaluateSourceRuleElements(context) 是有损 List<String> 投影而非 getElements 等价入口，且无法表达 initialPayload；现对 typed initialPayload fail-closed，要求使用 typed collection pipeline。新增3项 pipeline raw/final 边界测试、1项 getElement 六模式结果形状测试、1项 legacy projection 门禁测试；LegadoCollectionPipelineEvaluatorTest 40项、LegadoRuleExpressionTypedCollectionTest 11项，均未执行。未接第三阶段宿主 ABI。**
- **1024（AnalyzeByRegex SourceRule scalar/collection parity）：** 固定上游 getElement/getElements 对 && 使用 splitNotBlank，逐段将前一阶段 full match 无分隔拼接后再匹配；scalar 最终阶段只取首个 match 并返回 group0+captures（null optional capture 触发 NPE），collection 返回全部 rows 且 null capture 转空字符串；空白 stage 丢弃。当前 evaluateSourceRuleElementRow/evaluateSourceRuleRows 与固定上游一致，已有27项 regex 测试覆盖，无生产代码缺口。timeout、输入/模式/输出上限属于本地执行资源保护，明确保留为宿主安全边界，不宣称为上游行为。
- **1023（initial-payload getStringList result shape / URL finalization）：** 固定上游先保留 null 为 null；String 在最终阶段按换行拆分；非 List 非 String 在普通模式返回 null、URL 模式返回 emptyList；URL List 对每项 toString()、按 redirectUrl 绝对化、过滤空 URL 并按首次出现顺序去重。NativeObject 与 LinkedTreeMap shortcut 的当前 adapter 均一致，无生产代码缺口。新增1项 initial-payload 回归，覆盖两种 payload 的 String newline、List null item→字面 null URL、relative URL 与 dedup。LegadoInitialPayloadTest 42项，未执行。
- **1022（initial-payload getStringList blank rule / replacement / first-rule-only）：** 固定上游 NativeObject shortcut 只处理首个 SourceRule，先 put/makeUp，再按 JS/JSON/多参数/属性访问分派，非 null 结果仍应用 replacement；其中空 JS/JSON 仍进入对应 callback，Default/XPath/Regex/WebJS 等走 property lookup。LinkedTreeMap shortcut 只用首个 SourceRule 构造后的 rule 直接取 key，不执行 put/makeUp、mode dispatch 或 replacement，后续规则忽略。当前 LegadoInitialPayloadEvaluator 与固定上游一致，无生产代码缺口。新增2项 initial-payload 回归，覆盖六类空规则路径、replacement 开/关、NativeObject 空 key replacement、LinkedTreeMap empty/suffix key 与 first-rule-only。LegadoInitialPayloadTest 41项，未执行。
- **1021（getStringList blank SourceRule mode dispatch 与 replacement）：** 固定上游 AnalyzeRule.getStringList 对普通 content 逐段先 putRule/makeUpRule，result ?: continue 后，仅在 rule.isNotEmpty() 时执行 mode dispatch；空规则不执行 CSS/XPath/JSON/JS/WebJS/Regex evaluator，原值保持不变，但 suffix replacement 仍在该段应用。无 replacement 则原值直接进入后续段；replacement 则先按上游字符串化/逐项替换，再进入后续段。当前 evaluateSourceRuleStringList 已符合，无生产代码缺口。新增1项 dispatcher 回归 getStringListBlankSourceRuleSkipsEveryModeButStillAppliesReplacement，覆盖 @@ Default/CSS、XPath、JSON、JS、Regex 的 pipeline 无 suffix/有 suffix及后续 JS 输入；WebJS 空表达式及 suffix 开/关另覆盖 preparer 边界。LegadoRuleExpressionDispatcherTest 99项，未执行。
- **1020（getStringList JS native List pipeline）：** no suffix preserves native List identity across SourceRule segments; suffix stringifies/replaces each item into a new String List; String newline split occurs only after the full chain. Added1 dispatcher test; 98项，未执行。
- **1019（JS native List vs WebJS JSON array）：** JS native List keeps null/primitive items and URL mode stringifies each item; WebJS JSON array null item rejects the entire Gson String-list decode and falls back to raw text. Added1 dispatcher regression; 97项，未执行。
- **1018（WebJS getStringList Gson decode）：** `GSON.fromJsonArray<String>` coerces number/boolean primitives, rejects null items and complex items; non-array/malformed/decode failure falls back to raw string. Local null item now triggers raw fallback instead of emitting a `"null"` URL. Final URL list keeps toString→redirect-relative absolute→empty filter→first-seen dedup. Added1 dispatcher test; 96项，未执行。
- **1017（scalar URL replacement/unescape order）：** Nested `getString` defaults `isUrl=false, unescape=true`; outer SourceRule replacement runs after mode evaluation, then outer final HTML4 unescape, then blank→baseUrl fallback or redirect-relative URL resolution. Current preparer/dispatcher/URL adapter match; added1 ordering regression; dispatcher95 tests,未执行。

## 下一步（第一层专用验证）
1105–1108 的 CSS root/suffix、Source header strictness、type synthetic response metadata、TOC credential URL 与 WebUrlResolver scheme canonicalization 差异已修复并完成静态复核；其余已排除区域按 `docs/audits/legado-core-exclusions.md` 记录保持，不重复审计。DNS IPv4-mapped IPv6 继续按用户此前决定暂缓。

用户已授权第一层专用 Stage 1 test-only 验证，但当前 GitHub connector 没有 workflow_dispatch 操作，且当前会话无本地 Gradle checkout，因此尚未启动/执行。该 workflow 覆盖 integration-contract、固定 Rhino artifact、Room JVM contract 与 Room instrumentation，但不覆盖完整 app unit suite 和独立完整 Rhino host tests；android-build workflow 会构建 APK 并执行 live-source probes，超出当前授权，不得启动。当前 HEAD 未有第一层验证证据；不得宣称第一层通过，也不得进入八大类完整验收。

## 第三类范围与作用

第三类用于补齐 Legado 核心运行时，并确保坏坏猫接入时不丢失上游行为。范围包括：

1. 官方模型、BookSource/Book/BookChapter/ReadConfig 与无损导入导出。
2. AnalyzeRule / AnalyzeUrl、CSS、XPath、JSONPath、正则、变量、替换和集合/标量规则。
3. Rhino、java.*、BaseSource、jsLib/mainJs、JS bridge、隔离、取消和执行限制。
4. HTTP/URL、headers、Cookie、登录会话、TLS、重试和超时。
5. 搜索、分页、详情、目录、章节 URL、正文、换源和上下章。
6. WebView/Android 宿主、API 兼容、缓存、持久化和 Badcat 集成。
7. 契约/单元/集成/Instrumentation 测试、固定上游校验和真实书源分阶段验证。

**作用：** 以固定 Legado 上游为基准，识别缺失语义、建立可复现测试、区分应用缺陷与站点/网络故障，并避免重复实现或误报通过。

## 历史记录

- 第三类登记范围：0001–1007。
- 历史记录混合包含 Actions 运行、代码提交、测试和审计任务；纳入序号不是 Actions 次数，也不是通过数量。已取消的 Actions 运行不列入必读摘要。
- 原四册逐条历史文件已删除，当前只保留简表；Git 历史仍保留删除前版本。

## 历史登记快照（截至1007）

 branch 误切 XPath/JSONPath，以及 XPath inner `@XPath:` 被剥前缀；新增 scalar/collection/getElement 回归源码，dispatcher 测试80项，未执行。0987 fail-closed 复核：输入/配置校验、便捷 API 限制、第三阶段 JS/WebJS/mainJs/变量 host、后续 service 边界仍分类有效；本次确认一个真实第二阶段 branch-mode gap 并修正。下一步继续核对 AnalyzeRule / AnalyzeUrl 的剩余确定性上游差异；1073–1077 的 XPath/CSS 分支错误传播与 XML parser fallback 已登记，均未运行验证。
- **1004（AnalyzeUrl isTest 异常与负 callTime）：** 对照 pinned AnalyzeUrl.executeStrRequest / StrResponse，普通文本请求与 bodyJs 异常在 isTest=true 时转为合成 HTTP 200/OK StrResponse，callTime 按 SocketTimeout -2、UnknownHost -3、Connect -4、Socket -5、SSL -6、InterruptedIOException timeout -1/其他 -7 映射；type/hex 与 URL 初始化/URL js 阶段不在 catch 内；OkHttp URL/header/proxy 请求构造位于 try 内。当前 gateway 新增默认关闭的 isTest 适配，普通文本请求构造/transport/bodyJs 异常生成 SourceHttpResponse 错误投影；默认模式仍保留 EngineResult.Failure，type 路径不转换；SourceRequestFactory 为 in-try request setup failure 保留 cause 供 test-mode 映射；type-null data URI 仍按普通文本请求限流后映射 -7；错误响应以 AnalyzeUrl.url 原始值构造，url 由 OkHttp Request.Builder canonicalize，不取编码后的 request URL/redirect final URL。新增3项 gateway 测试源码，29项总数，未执行。
- **1003（AnalyzeUrl StrResponse.callTime）：** SourceHttpResponse 新增 callTime；普通文本在限流后开始计时，覆盖 transport/body 消费和 bodyJs，type/hex response 固定0。确定性测试验证7ms transport+13ms bodyJs=20ms及type 99→0；SourceHttpGatewayTest 26项，未执行。raw OkHttp Response 完整对象仍留后续宿主 ABI 接线，不暴露已关闭 body。
- **1002（AnalyzeUrl XML prolog / bodyJs / StrResponse metadata）：** 固定上游 XML prolog 缺失时前置 declaration 并跳过 bodyJs；已有 declaration/非 XML 才执行 bodyJs，null 按 toString() 变为字符串 null；type response 提前返回。当前 gateway 分支顺序一致，response.copy 仅替换 body 并保留 HTTP metadata/bodyBytes。新增 gateway 回归源码，SourceHttpGatewayTest 25项，未执行；无生产差异。
- **1001（AnalyzeUrl response body lifecycle / streaming boundary，1230 更正调用点）：** 固定上游 `AnalyzeUrl.getInputStreamAwait()` 命中 data URI 时返回 `ByteArrayInputStream`，HTTP 返回 `getResponseAwait().body.byteStream()`。`LocalBook.saveBookFile` 直接使用该 await 路径；`JsExtensions.downloadFile(url)` 通过同步 `AnalyzeUrl.getInputStream()` 包装调用同一流路径，两个消费者均以 `use` 关闭。图片另走独立的 `OkHttpStreamFetcher`：sourceOrigin 选中 BaseSource，`AnalyzeUrl.getGlideUrl()` 应用来源 URL/headers/Cookie，再将响应流交给 Glide/ImageUtils，并在 cleanup/cancel 关闭 stream、ResponseBody 和 Call。当前 main 的 `SourceHttpGateway` 仍返回完整物化的 `SourceHttpResponse`；本地 `downloadFile(url)` 读取 bodyBytes 后写文件，不等价于上游流式复制；本地 `BookCoverLoader` / `SourceBookActivity.loadCover` 直接 HttpURLConnection，不携带来源上下文或 AnalyzeUrl/image-decode 生命周期。transport 读取取消与资源关闭回归源码仍未执行。此能力不要求第二阶段新增伪 streaming API；真实 InputStream/image host 接线留第三阶段。
- **0974（initial-payload URL-list shortcut 边界与重复执行路径收敛）：** 对照固定上游 `AnalyzeRule.getStringList` / `SourceRule`，确认 NativeObject 与 LinkedTreeMap 仅消费首个 SourceRule；NativeObject 按 put→makeUpRule→JS/JSON/多参数/属性顺序分派，LinkedTreeMap 只按首规则构造后 key 直接取值。当前 main 已具备各分支语义，本轮只消除 scalar/list 两处重复的首规则 cache 读取与 NativeObject prepare/dispatch 代码，抽取共享 helper。新增4项测试源码覆盖 first-rule-only、contentIsJson/session cache 和多参数展开；`LegadoInitialPayloadTest` 37项，未执行 Gradle/单测/CI。collection-root getElements 仍不调用 makeUpRule/replacement；未进入 Rhino/BaseSource。
- **1000（getInputStreamAwait boundary）：** 上游输入流路径为 data URI→ByteArrayInputStream，否则 HTTP response.body.byteStream；与 type/hex StrResponse 分开。本地 SourceHttpGateway 无 InputStream API，bodyBytes 完整物化；type-null string request 仍不放宽 data URI gate。InputStream/image host contract 属 Phase 3 BaseSource 接线，无生产改动。
- **0999（data URI query/type response）：** method-aware `urlNoQuery`（POST保留、其他首个?截断）、fragment不移除；type response对齐 StrResponse 200/OK、hex、localhost fallback、空 headers/null Content-Type。新增 query/fragment/method/metadata测试；Base64 URI8项、factory35项、transport61项，未执行。
- **0998（Base64.DEFAULT parity）：** Android 9/API28 Base64.DEFAULT 与 Java MIME decoder 在 non-alphabet SKIP、optional padding、invalid/excess padding 上一致；保留 pinned dataUriRegex 换行截断与 marker-only `isBase64`。新增5项 data URI 测试源码，未执行；无生产行为改动。
- **0997（test-source compile / response error / cancellation）：** 修复Run #207报告的8个测试源 overload/generic/import/escape问题及OkHttp fixtures；解压/response stream非取消异常归类NETWORK，取消传播并关闭资源。移除HTTP与Base64 data URI本地8 MiB限制，按上游完整读取；新增 malformed Brotli NETWORK、gzip取消和>8MiB回归源码。transport60项，未执行；Run #207未重跑。
- **0996（decompression integration audit）：** 对齐 `promisesBody()`/`ResponseBody.EMPTY`、gzip/raw-deflate/Brotli、Content-Type 保留、解压后 Content-Encoding/Length 移除、显式 Accept-Encoding/Range 不接管、完整解压后 HTTP body 与 data URI 读取（0997移除本地8 MiB上限）；新增3项测试，transport60项，未执行。0944 deflate 旧结论已由0995/0996 supersede。
- **0995（AnalyzeUrl transparent decompression）：** 固定上游在无显式 Accept-Encoding 且无 Range 时协商 gzip/deflate/br；解压后移除 Content-Encoding/Length。当前 main 已接入 GZIP、raw Deflate、Brotli 0.1.2，并按上游完整读取解压后 HTTP body 与 base64 data URI，不设本地 8 MiB cap。新增 gzip、deflate、Range 测试源码，未执行；Brotli 现有静态压缩 fixture，由0996覆盖。纠正旧 0944 对 pinned upstream 不做 deflate 解压的错误结论。
- **0994（AnalyzeUrl text response charset fallback）：** 固定上游 `ResponseBody.text()` 顺序为 UTF-8 BOM→HTTP Content-Type charset→精确小写 `<head>`/`</head>` byte pair→大小写不敏感 head regex→ICU4J→UTF-8；`http-equiv` meta charset 原样交给 `Charset.forName`，不 trim/截断。Android 默认 Gateway 注入固定版本 ICU4J `CharsetDetector`；`LegadoResponseTextDecoderTest` 11项，未执行。`bodyBytes` 保留 OkHttp 解压后的 entity bytes；透明压缩门禁由0995/0996单独审计。
- **0993（final HTTP response status/metadata）：** HTTP 4xx/5xx 在 retry 额度耗尽后仍返回 Response data，不转换为 transport failure；保留最终 status/message/URL、重复 headers、body 与 bytes。新增404回归测试，transport 47项，未执行；无生产差异。
- **0992（redirect response metadata / multi Set-Cookie）：** 每个带 marker 的 exchange 保存全部 `Cookie.parseAll` 结果；两个 Set-Cookie 字段在同域 redirect follow-up 均被携带。最终响应保留 status/final URL/repeated headers/body bytes。新增测试扩展，transport 46项，未执行；无生产差异。上游 registrable-domain name/value CookieStore 会忽略 path/Secure 隔离。
- **0991（redirect follow-up；由 1140 更正）：** POST 301/302/303→GET/drop body，307/308 保留 method/body，HTTPS→HTTP 允许；跨 host 会剥离 Authorization 与显式 Cookie。旧记录中“显式 Cookie 继续合并”的判断错误，现按 OkHttp 5.4.0 与固定上游 AnalyzeUrl 的一次性 setCookie 调用修正测试预期。
- **0990（CookieStore redirect lifecycle）：** 对齐 source-key/explicit/URL-domain Cookie merge 顺序、redirect 每 exchange 加载与保存、CookieJar marker、persistent/session 和4096限制；新增同域302 Set-Cookie follow-up 测试，OkHttp transport 45项，未执行；无生产差异。
- **0989（AnalyzeUrl status retry）：** retry status 检查提前到 ResponseBody 消费之前；retryable 4xx/5xx 先 close unread response 再重发，IO failure 不进入 status retry。新增截断 503 body 回归测试，OkHttp transport 44项，未执行。type/hex、XML prolog/bodyJs 优先级由现有测试覆盖。
- **0988（AnalyzeUrl/BaseSource header 与 URL-option coercion）：** URL-option headers 的 nested object/array 按 Gson `LinkedTreeMap`/`List` `toString()` 字符串化；malformed options/header root 按上游忽略，retry 非 numeric 回退0，invalid Long-typed option 使整个 UrlOption 失效，string typed fields 接受 primitive/object/array 的 Gson StringJsonDeserializer 文本。BaseSource headers 按 `StringJsonDeserializer` 对 scalar/object/array 转换，malformed JSON 忽略、null value 失败。`LegadoUrlResolverTest` 41项、`SourceRequestFactoryTest` 34项，未执行。
- **0987（method fallback / regex null capture）：** AnalyzeUrl 未知 method 统一回退 GET；AnalyzeByRegex scalar null optional capture 按上游 NPE 传播，collection 仍为空字符串。Fail-closed 按输入校验、便捷适配器、第三阶段 host、后续 service 分层。测试源码计数：request factory 33、regex 27、dispatcher 79；未执行。
- **0986（getElement replacement）：** 对齐 mode dispatch 后 `result.toString()` replacement；null→`"null"` 也参与 replacement；第三个 `##` first-match 只返回被替换的首个匹配子串。实现顺序已覆盖，无生产改动；新增1项 dispatcher test，78项，未执行。
- **0985（getElement WebJS）：** 对齐上游 `fromJsonObject<Map>(...).getOrNull()`：malformed JSON、非 object root、JSON null 均为 null 中间值，不再返回 PARSE/UNSUPPORTED。Host callback Failure/Cancellation 边界保留。新增1项测试源码，dispatcher test 78项，未执行。
- **0985（scalar getElement WebJS decode）：** 对齐固定上游 GSON.fromJsonObject(...).getOrNull()；malformed JSON、array/scalar root、JSON null 返回 null 中间值，后续段仍执行 @put 后跳过 selector。WebJS host callback Failure/cancellation 不变。新增1项 dispatcher 测试覆盖 malformed/array/null，77项测试源码，未执行。
- **0984（collection-root Array/NOT_FOUND）：** 对齐 Java Array copy/filter 与顶层 Scriptable.NOT_FOUND→empty collection；NativeArray 精确类型 wrapper/延迟最终读取已覆盖。新增2项测试源码，pipeline test 35项，未执行；本轮无生产代码改动。
- **0984（collection-root Array/NativeArray/NOT_FOUND final unwrap）：** 对照固定上游 getElements 最终分支，当前 main 已覆盖 clean List identity、List null/NOT_FOUND 过滤、Array copy、精确 Rhino NativeArray adapter 与延迟读取、scalar/object empty result，以及 CSS/XPath/JSON/Regex/WebJS typed outputs。StageValue 11 项、pipeline 35 项测试源码覆盖；无新增代码，未执行。
- **0983（collection-root List identity）：** 对齐上游 `getElements`：干净 List 原样返回；含 null/NOT_FOUND 才过滤复制；Java Array/NativeArray 始终新建列表。CSS Elements 与 JS List 保留原对象 identity；NativeArray 仍延迟最终读取。新增1项 identity 测试，pipeline test 33项，未执行。
- **0982（collection-root WebJS JSON）：** 对齐上游 `fromJsonArray<Map>(...).getOrNull()`：无效 JSON/非数组/不兼容项为 null stage，null array item 延至最终 unwrap 过滤。typed payload 改为 nullable list；host Failure 传播、CancellationException 原样传播。新增3项测试源码，pipeline test 32项，未执行。
- **0981（AnalyzeRule collection-root `@put`）：** 对齐固定上游 `SourceRule.putMap` 的 HashMap iteration；JSON null/空白 valueRule 经 `getString` 得到空字符串，空白规则不调用 nested evaluator。collection-root 每段先 @put 再 null-check；不调用 makeUpRule，不展开 `@get`/`{{...}}`/capture，不执行 replacement，继续保留 raw mode input 与 typed stage payload。另修复 raw JS/WebJS host callback 普通异常逃逸为 UNKNOWN Failure，CancellationException 原样传播。新增 HashMap/null-put 与 callback exception/cancellation 测试源码，pipeline 当前29项，未执行。
- **0980（AnalyzeUrl URL `{{...}}` JavaScript dispatch）：** 对照固定上游 `AnalyzeUrl.replaceKeyPageJs()`，确认 URL 内所有双花括号表达式均进入 JS evaluator。Gateway 移除可误配的 JSONPath 开关并固定关闭 URL 级 JSONPath 扩展；JSONPath/SourceRule 模板仍在非 URL 字段解析阶段执行。Search/Explore/Detail/TOC/ChapterContent URL 请求统一。Gateway 回归测试改为默认调用，未执行。
- **0980（AnalyzeUrl URL-template entry semantics）：** gateway 入口默认将 {{...}} 按 AnalyzeUrl JavaScript 处理，不在 URL 字符串上做 JSONPath expansion；search/explore/detail/TOC/content 全部显式关闭 gateway JSONPath；parser source+runtime overload 继续负责 AnalyzeRule 字段的 JSONPath 模板。新增1项 gateway 回归测试源码，未执行。
- **0979（AnalyzeUrl URL reference resolution parity）：** 新增 LegadoAnalyzeUrlAddressResolver，按固定上游 NetworkUtils.getAbsoluteURL/getBaseUrl 的 java.net.URL 语义解析 URL reference；LegadoUrlResolver 将解析与 HTTP(S) transport gate 分离；SourceRequestFactory 在脚本/编码后才限制 HTTP(S)，并按上游允许 userinfo。明确记录 URL userinfo 凭据发送风险，WebUrlResolver 外部链接 gate 保持严格。新增 address resolver 5 项测试，resolver/factory 分别 38/33 项测试源码，未执行。
- **0978（AnalyzeUrl resolved baseUrl script lifecycle）：** resolver 记录 URL 解析后的 origin baseUrl；新增 evaluateWithContext，URL-option js/bodyJs 及 Android bounded Rhino adapter 使用该更新值，前置 @js/嵌入模板继续使用 source baseUrl；URL-option js 返回值不再 trim。新增2项回归测试源码，未执行。
- **0977（AnalyzeUrl escape charset 与 query 单次编码）：** `charset=escape` 是请求 query/form 编码模式，不覆盖响应解码；resolver 允许该精确 sentinel，request factory 使用 raw-query absolute URL 并在脚本执行后只编码一次。修正过时的 DNS/type unsupported 测试；新增 resolver 与 factory 回归源码，均未执行。
- **0976（SourceRule JSON 字段投影去重）：** 将 `SourceRuleResolver` 与 `SelectorLegadoRuleRuntime` 重复的 JSON string-field 筛选抽取到 `SourceRuleObject.parseStringFields`；调用方保留各自错误上下文。URL 审计确认 `LegadoAnalyzeRuleUrl` 的上游宽松解析与 `WebUrlResolver` 的安全目的地校验不同，保留分离。新增1项测试源码，未执行 Gradle/单测/CI。
- **0975（dispatcher 组合表达式递归 reducer 去重）：** 将 dispatcher 内 `evaluateCombined` 与 `evaluateCollectionBranches` 的重复 operator 递归、fallback、flatten/interleave 和 Failure 传播委托给 `RuleCombinationEvaluator.evaluateNestedResult`；新增并递归透传 `allowLeadingColonRegex`。集合 leaf 的 selector-first regex fallback 保留在调用方。新增2项测试源码（dispatcher 76 项、组合 reducer 14 项）；未运行 Gradle/单测/CI。全仓库重复逻辑审查仍在继续。
- 历史结论不能替代当前代码和当前验证结果。需要追查某次具体运行时，直接查 GitHub Actions 原始记录或仓库提交历史。

## 当前总状态

- **0973（getStringList URL 完整 SourceRule 链）：** context-enabled `evaluateSourceRuleUrls` 接入完整多段 pipeline，按上游顺序执行 `@put`、`makeUpRule`（`@get`/nested/inline JS）、selector/JS/WebJS；每段后对 List 每项或标量 String 应用 replacement。最终 String 按换行拆分，之后逐项按 redirectUrl 绝对化、过滤空结果并按首次出现顺序去重；不做 HTML4 unescape、不回退 baseUrl。无 context static selector path 与 NativeObject/LinkedTreeMap initial-payload 快捷分支独立保留；collection-root `getElements` 不调用 `makeUpRule`/replacement。新增5项 dispatcher 测试源码（累计75项）；未运行 Gradle/单测/CI，不能视为通过。
- **0967（nested @get/@put 回调与共享 SourceRule cache 接线）：** 在 `LegadoSourceRulePreparer.prepare` 中，遇到 nested rule reference 时先调用 `Session.getOrCreateSingleSourceRule(rule, contentIsJson)` 再进入 host callback；`applyPutValues` 则先调用 `splitSourceRuleCacheString(valueRule, contentIsJson)`，对应上游 `putRule -> getString`，不能误用 nested single-rule cache。`contentIsJson` 已从 scalar/element/collection/initial-payload 调用链传递到 prepare/applyPutValues，确保首次 cache miss 按当前 JSON mode 解析，后续 cache hit 仍遵循 raw-rule key。更新 `LegadoSourceRuleContext` 契约，要求 host 从同一 session 读取预热后的缓存项。新增2项 preparer 测试：nested helper 只缓存单个 JSON SourceRule；@put 普通 getString 缓存保留 JSON+JS 两段。`LegadoSourceRulePreparerTest` 21 项；未运行 Gradle/单测/CI，不能视为通过。
- **0966（缓存 SourceRule 的 mutable replacement execution state）：** 为每个 `ParsedLegadoSourceRule` 增加独立 `LegadoSourceRuleExecutionState`，由缓存中的 parsed 对象持有；`LegadoSourceRulePreparer.prepare` 每次重新展开动态片段，但仅在本次展开结果包含相应 `##` 段时更新 `replaceRegex`、`replacement`、`replaceFirst`，缺失段沿用此前值，匹配上游 `SourceRule.makeUpRule` 的 sticky 字段赋值。缓存 scalar/string-list 同一 parsed 对象跨调用保留状态；allInOne getElement/getElements 每次重新 parse，获得新状态，不会串到其他规则。新增2项 preparer 测试覆盖首次带 suffix 后续不带、首次无 suffix 后续再带。`LegadoSourceRulePreparerTest` 17 项；未运行 Gradle/单测/CI，不能视为通过。
- **0965（AnalyzeRule nested SourceRule cache sharing 与 replacement state gap audit）：** 对照固定上游 `getOrCreateSingleSourceRule`：它与 `splitSourceRuleCacheString` 共用同一个 `stringRuleCache` 和原始规则文本 key，但缓存值不同——普通 getString 解析可产生多段 SourceRule，nested helper 只构造一个 SourceRule。先后调用顺序会影响同 key 返回单段还是多段；`getOrPutLimit(key,16)` 只在 map 当前 size<16 时插入，不淘汰、不限制普通 `getOrPut` 增长。新增 `Session.getOrCreateSingleSourceRule` 复现共享 key/值与16项插入门槛，并在 `LegadoSourceRuleContext` 约定 nested host callback 通过该 API 取缓存；新增2项 parser 测试。另审计发现缓存 `SourceRule.makeUpRule` 的 `replaceRegex/replacement/replaceFirst` 在后续 expanded rule 缺少对应 `##` 段时不会清空，旧 replacement 会跨调用保留；该差异在0966实现。
- **0964（AnalyzeRule `stringRuleCache` 缓存键、生命周期与 sticky Regex 交互）：** 固定上游 `stringRuleCache` 是 `AnalyzeRule` 实例级 `HashMap<String, List<SourceRule>>`，键仅为原始规则文本；`getString/getStringList` 走 `splitSourceRuleCacheString`，`getElement/getElements/getElementsRaw` 走不缓存的 `splitSourceRule(allInOne=true)`。缓存 miss 使用当时的 `isRegex/isJSON` 状态解析；cache hit 直接复用首次解析结果，不会因后续 `isRegex` sticky 变更或 content JSON 标志变化而重解析。`setContent` 会更新 `isJSON` 但不清空该缓存。当前本地 `Session` 采用相同 raw-text-only key；scalar/string-list/URL/initial-payload 入口走缓存，allInOne element/collection 入口绕过缓存。新增 parser 2 项、dispatcher 1 项测试，覆盖精确键、content flag 不入键、sticky mode hit/miss 与 getElement uncached 分派。测试源码计数：parser 21、dispatcher 63、collection pipeline 24。未运行 Gradle/单测/CI。
- **0963（AnalyzeRule JS/WebJS 双阶段扫描、重叠与空脚本边界）：** 对照固定上游 `AppPattern.JS_PATTERN` / `WebJS_PATTERN` 与 `AnalyzeRule.splitSourceRule`：先完整扫描 JS pattern，再独立扫描 WebJS pattern；不是按字符位置统一排序。`@js:` 分支贪婪捕获至规则末尾，因此第二轮 WebJS 仍可能从已被 JS 捕获的文本中再次命中，产生重叠/非时间顺序的段；WebJS 至少需要 5 个字符；空 `<js></js>` 和尾部 `@js:` 都会产生空 JS 段。当前 parser 已保留上游双 matcher 顺序和正则，未改生产解析代码；新增 3 项 parser 测试覆盖 greedy overlap、WebJS 第二轮晚于后续 JS 的顺序、空脚本与 4/5 字符门槛；新增 scalar dispatcher 与 collection pipeline 各 1 项集成测试，确认重叠分段的回调顺序及输入传递。测试源码计数：parser 19、dispatcher 62、collection pipeline 24。未运行 Gradle/单测/CI，不能视为通过。

- **0972（outer scalar URL 完整 SourceRule 链）：** context-enabled evaluateSourceRuleUrl 接入完整 scalar pipeline；Default mode 采用 getString0 首项语义，XPath/JSON 保持 getString 多结果合并；无 context static URL 路径同样按 mode 区分首项/合并；nested getString 保持 isUrl=false/unescape=true，outer pipeline 最后才执行 HTML4 unescape 与 URL fallback/resolution。新增4项 dispatcher 测试源码，累计70项；未运行 Gradle/单测/CI。
- **0971（nested getString HTML unescape 与 outer URL/string 时序）：** nested getString(ruleList) 固定使用 isUrl=false、unescape=true，先完成自身 replacement 和一次 HTML4 unescape，不做 URL 绝对化；outer scalar string 再执行一次自身 unescape，outer URL 则在自身 unescape 后才做 baseUrl fallback/redirectUrl resolution。修正 LegadoSourceRuleContext KDoc，并新增 dispatcher 与 URL adapter 两项回归测试源码。LegadoRuleExpressionDispatcherTest 66 项、LegadoAnalyzeRuleUrlTest 11 项。动态 nested outer-URL 端到端链仍未接入，保持 fail-closed；未运行 Gradle/单测/CI。
- **0970（nested `{{rule}}` content scope、@put 顺序与 replacement 时机）：** 对照固定上游 `getString(ruleList)`：`@put` 先于 `makeUpRule` 执行并使用 AnalyzeRule 原始 content；随后 `makeUpRule` 的 `@get`/inline JS 使用当前 stage result，但 nested `getString(ruleList)` 不传 `mContent`，仍使用原始 content。修正 Preparer nested callback 从 current content 改用 `putContent`，并修正 scalar dispatcher 的 `putContent` 从 `document.body` 改为 `document.initialPayload?.raw ?: document.body`，保留 typed initial payload。nested callback contract 明确必须返回 nested getString 已完成自身 replacement 的结果；outer `##` suffix 在 nested 文本插入后解析，并在 outer selector 输出后应用。已有异常转 typed Failure 与 CancellationException 原样传播边界；新增 preparer 2 项（current-stage/original-content 分离、nested/outer replacement 时机）及 dispatcher 1 项（typed initial payload 传给 @put）测试源码。当前 `LegadoSourceRulePreparerTest` 25 项、`LegadoRuleExpressionDispatcherTest` 65 项；未运行 Gradle/单测/CI。
- **0969（scalar getString 传递 contentIsJson 到 makeUpRule/@put nested cache）：** 修正 `evaluateSourceRuleString` 调用 `LegadoSourceRulePreparer.prepare` 时遗漏 `contentIsJson` 的差异；此前 outer SourceRule 在 JSON 内容下执行 `@put` 时，valueRule 的 `splitSourceRuleCacheString` 可能按 DEFAULT 而非 JSON mode 缓存，导致 nested host callback 看到错误模式。现将同一 JSON 标志传入 prepare，使 `@put` ordinary string cache 与 `{{rule}}` single-rule cache 都继承上游 `AnalyzeRule.isJSON`。新增 dispatcher 回归测试：JSON 文档中的 `@put` valueRule `items` 在 host callback 读取缓存时必须为 JSON mode，并确认变量写入与后续 scalar 结果。测试源码计数：parser 24、dispatcher 64、preparer 21、collection pipeline 24。未运行 Gradle/单测/CI。
- **0968（nested `{{rule}}` callback 与 cached SourceRule 对象复用）：** 新增4项 `LegadoSourceRulePreparerTest`：同一 Session 中重复执行嵌套 XPath rule 时，host callback 通过 `getOrCreateSingleSourceRule` 两次取得同一个 ParsedSourceRule 及同一 `executionState`；当原始规则已由 `splitSourceRuleCacheString` 缓存为多段时，nested callback 也返回并复用该既有多段列表，而不会改成单段；另覆盖 `makeUpRule` 的 nested token 与 `putRule` 的 `@put` 在 host callback 前分别预填 single-rule cache / ordinary split cache 的时机。`LegadoSourceRulePreparerTest` 21 项。未运行 Gradle/单测/CI。










- **0962（AnalyzeRule `isRegex` 跨 dispatcher 调用状态回归）：** 在 0960 的 `Session` 基础上，确认 `LegadoRuleExpressionDispatcher` 与 `LegadoCollectionPipelineEvaluator` 通过同一 `LegadoSourceRuleContext.sourceRuleParserSession` 读取状态。新增跨入口测试：同一 context 先执行 allInOne `:Book` 后，后续 `@XPath:` 按上游 sticky Regex mode 作为字面规则；新 context 则正常识别 XPath。该行为要求宿主 override `sourceRuleParserSession` 并返回稳定实例；默认 getter 每次新建 Session，不会自动跨调用持久化。`LegadoRuleExpressionDispatcherTest` 增至 61 项。未运行 Gradle/单测/CI。
- **0961（AnalyzeRule collection-root raw SourceRule semantics correction）：** 对照固定上游 `AnalyzeRule.getElement/getElements` 与 `SourceRule` 构造器，collection-root 只执行 `putRule`，不调用 `makeUpRule`；`@get`、`{{ }}`、`$n`、`##replacement` 保留在构造后的 `SourceRule.rule` 中并原样交给对应 mode。修正 `LegadoCollectionPipelineEvaluator`、`evaluateSourceRuleCollectionStage`、带 context 的 `evaluateSourceRuleElements` 和 `evaluateSourceRuleRegexRows`：移除错误的 parts/suffix fail-closed 门禁，各 mode 改用 `rawRule`；`@put` 仍在 null 检查前执行。新增4项回归测试覆盖 Regex `$1` 字面保留、`##...` 后缀保留及 pipeline/typed-stage/dispatcher 三个入口。测试源码计数：collection pipeline 23、typed collection 7、dispatcher 61；均未运行 Gradle/单测/CI，不能视为通过。
- **0960（AnalyzeRule `isRegex` parser session）：** 对照固定上游确认 `isRegex` 是 `AnalyzeRule` 实例字段：allInOne 规则以 `:` 开头时置 true，后续同实例解析继续继承，新实例重置。新增 `LegadoSourceRuleParser.Session` 保存该状态；`LegadoSourceRuleContext.sourceRuleParserSession` 为宿主提供 session，dispatcher、initial-payload 和 collection pipeline 从 context 取用。默认 getter 每次返回新 Session；复用同一 AnalyzeRule 生命周期的宿主必须 override 为稳定实例。新增 parser session/脚本分段测试；`LegadoSourceRuleParserTest` 16 项。未运行 Gradle/单测/CI。
- **0959（AnalyzeByRegex SourceRule `&&` stage split semantics correction）：** 重新逐行核对固定上游 `AnalyzeRule.getElement/getElementsRaw/getElements`：Regex 分支明确调用 `rule.splitNotBlank("&&")`，再将 stages 交给 `AnalyzeByRegex.getElement/getElements`；因此前导、尾随和纯空白 stage 均会被丢弃，全部为空时本地返回 typed `UNSUPPORTED_RULE`，避免上游空数组索引异常。此前 0954 将其误记为字面 `split("&&")` 且保留空 pattern，结论错误；本次以 0959 更正并覆盖旧结论。本地 `evaluateSourceRuleRows` 与 `evaluateSourceRuleElementRow` 已按 trim + filter-not-blank 对齐，generic convenience API 保持独立限制；新增前导/尾随/重复空 stage、scalar 和全空规则回归测试源码。未运行 Gradle/单测/CI，不能视为通过。


- **0958（RuleAnalyzer trim/splitRule 空阶段与 codeMode 语义补齐）：** 对照固定上游 `RuleAnalyzer.trim()/splitRule()`，补齐组合 branch 的重复前置 `@`/ASCII 控制空白清理；连续或尾随 `@` 的空 selector stage 与空 final suffix 返回空结果，不再错误映射为 `children()`；空组合 branch 不执行 selector callback。`RuleExpressionTokenizer` 增加 `codeMode`，普通规则模式遵循上游引号内反斜杠不转义引号，JSONPath code mode 遵循反斜杠转义；codeMode 由 `RuleCombinationEvaluator` 递归保留并接入 JSONPath scalar/list/collection；不匹配 closing delimiter 按上游保留为字面字符。新增 CSS 2 项、tokenizer 2 项、组合 evaluator 2 项测试源码；当前 `CssRuleEvaluatorTest` 33 项、`RuleExpressionTokenizerTest` 11 项、`RuleCombinationEvaluatorTest` 13 项。未运行 Gradle/单测/CI。
- **0957（AnalyzeRule replacement suffix 在 scalar/getElement/collection-root 的时机审计；collection-root 细节已由 0961 更正）：** 固定上游 `getString/getStringList` 在每个 SourceRule stage 后对 scalar 字符串或 list item 应用 replacement；`getElement` 对单个原生结果 `toString()` 后整体替换。`getElements/getElementsRaw` 不调用 `makeUpRule`，所以不执行 replacement 处理，但 `##...` 后缀不会被剥离，而是仍留在原始 `SourceRule.rule` 并作为 mode 输入。0961 已修正本地 collection pipeline：传递 `rawRule`，不把 suffix 或动态 token 误判为需执行的 makeUpRule 阶段。0956 已修正 `###` first-match 返回仅匹配子串的语义。静态审计与后续源码修正，未执行测试。

- **0956（AnalyzeRule `##` / `###` SourceRule replacement 输出语义）：** 固定上游 `AnalyzeRule.replaceRegex`：普通 `##regex##replacement` 全局替换；第三个 `##` 使 `replaceFirst=true`，只对第一条匹配子串执行替换并返回该子串（不保留原输入前后缀）；无匹配返回空串；正则编译失败时 first 模式返回 replacement，普通模式退回 literal replace。本地 `ParsedLegadoRule.apply` 此前调用通用 `replace(replaceFirst=true)`，会保留未匹配前后缀；现改为调用专用 `replaceSourceRule`，并新增首匹配子串/无匹配两项测试。`LegadoRuleReplacementTest` 增至 5 项；未执行 Gradle/单测/CI。

- **0955（AnalyzeByRegex scalar/collection capture group 差异审计）：** 固定上游 `getElement` 只取 final stage 第一条 match，输出 group 0 与所有 capture；可选 group 未参与匹配时通过 `!!` 抛异常。`getElements` 则输出所有 match rows，未匹配的可选 group 转为空串。当前本地 `evaluateSourceRuleElementRow` 取首行、对 null capture 返回 typed `PARSE` failure（不复现上游 NPE crash）；`evaluateSourceRuleRows` 输出所有 rows 并用 `orEmpty()`，两条分支未混用。此处只保留更可诊断的 typed error，不改变成功结果语义。静态审计，无代码修改、未执行测试。

- **0954（AnalyzeByRegex SourceRule `&&` stage split 初次审计；结论已由 0959 更正）：** 初次误将上游视为字面 `split("&&")` 并保留空 pattern。0959 重新核对 `AnalyzeRule.getElement/getElementsRaw/getElements` 调用点后确认，实际上游传入 `rule.splitNotBlank("&&")`；空白 stage 会被过滤。请以 0959 为准，不再沿用本条原结论。

- **0953（@CSS: 显式 CSS 与 @@ default-mode parser 分派）：** 对照固定上游 `AnalyzeByJSoup.SourceRule/getStringList/getElements`：`@CSS:` 进入直接 Jsoup selector 路径，collection 直接 `Element.select`；scalar 仅把最后一个 `@suffix` 当 extraction，不应用 ElementsSingle index/chained selector。普通/default 模式经 `RuleAnalyzer.trim` 后走 ElementsSingle 与 `@` 链；`@@` 作为多余根标记清理后仍走 default mode。当前 `CssRuleEvaluator` 的 `explicitCss` 禁用 chained/index parser，保留末尾 extraction；`@@` 进入 default chain；既有回归测试覆盖两种路径。静态审计，无代码修改、未执行测试。

- **0952（RuleAnalyzer top-level operator 分割与递归组合语义）：** 固定上游 `RuleAnalyzer.splitRule("&&", "||", "%%")` 在最早的 top-level 分隔符处确定当前 operator，只继续切分同类 operator；`AnalyzeByJSoup.getStringList/getElements` 随后递归处理各 branch。组合语义为 `&&` 合并所有非空结果、`||` 首个非空结果短路、`%%` 按位置交错且行数由第一个非空结果限定。本地 `RuleExpressionTokenizer.splitByFirstTopLevelOperator` 与 `RuleCombinationEvaluator.evaluateNested/evaluateNestedResult` 的递归、优先级和交错边界一致；嵌套括号/方括号/引号/转义保护覆盖现有测试。静态对照，无代码修改、未执行测试。

- **0951（RuleAnalyzer.trim 前缀清理语义）：** 对照固定上游 `RuleAnalyzer.trim()`，普通 legacy 根标记会连续消耗所有前导 `@` 与 ASCII 控制/空白字符，而非只去掉一个标记。本地 `normalizeLegacyRootMarker` 和 `@@` forced-default CSS 路径现统一使用相同 `dropWhile` 规则；保留显式 `@css/@xpath/@json/@regex/@js` 分派和根元素字面属性后缀；`@attr(...)` 按完整属性名读取，不作包装器解包（1031）。新增重复 `@@@` 与 `@ + tab + space` 两项输入的等价回归测试；`CssRuleEvaluatorTest` 累计 30 项。未执行 Gradle/单测/CI。

- **0950（AnalyzeByJSoup scalar 输出与 URL 属性原始值审计）：** 对照固定上游 `getResultLast`：`@html` 会移除 script/style 后输出所选 Elements 的 outerHtml；`@all` 保留完整 outerHtml；`@text/@ownText` 直接用 Jsoup 提取；普通属性（包括 href/src）先返回原始 attr 值并去重。当前 `CssRuleEvaluator` 的 `@html/@all/text/ownText` 行为一致；主 `LegadoRuleExpressionDispatcher` 明确传 `resolveUrls=false`，所以 AnalyzeRule 的 href/src 保留原始相对值；可选 `resolveUrls=true` 仅用于 convenience selector API，不提前改变主规则链语义。0949 已对齐 textNodes ASCII trim。静态审计，无代码修改、未执行测试。

- **0949（AnalyzeByJSoup scalar textNodes trim 语义）：** 固定上游 `AnalyzeByJSoup.getResultLast("textNodes")` 对每个 direct TextNode 使用 `trim { it <= ' ' }`，只裁剪 ASCII 控制字符/空格；本地此前使用 Kotlin `trim()`，会额外裁剪 NBSP 等 Unicode whitespace。现改为与上游相同的 predicate，并新增 `&nbsp;alpha&nbsp;` 回归测试，确保 U+00A0 保留。`CssRuleEvaluatorTest` 增至 29 项；未执行 Gradle/单测/CI。

- **0948（AnalyzeByJSoup ElementsSingle 根索引与 special selector head 对齐）：** 固定上游 `ElementsSingle.getElementsSingle/findIndexSet` 对照本地 `LegadoElementIndex/CssRuleEvaluator`，补齐 `.0`、`!0`、`[0]` 等空 selector 根索引（空 head 取 `parent.children()`）；允许 `step=0` 并按上游归一化为窗口长度，因此只选 start；`class/tag/id/text` special head 按 `beforeRule.split('.')` 只取 `rules[0]/rules[1]`，分别调用 Jsoup `getElementsByClass/getElementsByTag/Collector(Evaluator.Id)/getElementsContainingOwnText`，移除此前非上游的多 class 交集扩展。新增 index root/zero-step 2 项、CSS special head/root index 1 项测试源码；未执行 Gradle/单测/CI。

- **0947（BaseSource.putConcurrent / source key 更新契约审计）：** 固定上游 `BaseSource.putConcurrent(value)` 只调用 `updateConcurrentRate(getKey(), value)` 更新进程级记录，不直接改写 `concurrentRate` 属性；`BookSource.getKey()` 对应 `bookSourceUrl`，本地 engine `BookSource.id` 从 `LegadoBookSource.sourceId` 原样投影，非 URL/TTS key 也不做归一化。当前 `LegadoConcurrentRateLimiter.updateConcurrentRate` 已对齐 N/M、正整数、无效输入保留旧记录、保留既有窗口时间/频次的行为；`LegadoBookSourceCodec.toEngineSource()` 已透传 concurrentRate。**未完成边界：** Rhino/BaseSource 的 `java.putConcurrent` ABI 和来源管理更新时的调用仍在第三阶段；本阶段只提供 limiter 与更新入口，不伪造 BaseSource。静态对照，无代码修改、未执行测试。

- **0946（AnalyzeUrl per-source concurrentRate limiter）：** 按固定上游 `ConcurrentRateLimiter.kt` 移植进程级 source-keyed request-frequency window：`N/M` 表示 M 毫秒窗口内最多 N 次；正整数表示 1 次/M 毫秒；空值/`0` 关闭；首请求占用一次，后续按频率计数、窗口到期重置，超额时 suspend `delay` 后循环重试，支持取消；新增 `updateConcurrentRate` 静态入口，保留既有窗口时间/频次。`SourceHttpGateway` 默认接入 `SourceRequestRateLimiter`，普通文本请求可通过 `skipRateLimit` 绕过；HTTP `type` 二进制请求仍限流，Base64 data URI 快速路径不占用限流记录。新增 gateway 1 项、limiter 5 项及 BookSource codec projection 1 项测试源码；`SourceHttpGatewayTest` 累计 22 项，`LegadoConcurrentRateLimiterTest` 5 项，`LegadoBookSourceCodecTest` 22 项；`BookSource.concurrentRate` 由 `LegadoBookSource.toEngineSource()` 无损透传；未执行 Gradle/单测/CI。**阶段边界：** `batch` 级预占位、blocking API、`java.ajaxAll` 的 skipRateLimit ABI 和 BaseSource.putConcurrent host wiring 仍留在第三阶段，不宣称已完成。

- **0945（AnalyzeUrl URL-option 执行门禁审计）：** 对照固定上游 `AnalyzeUrl.init/analyzeUrl/getStrResponseAwait/getByteArrayIfDataUri`，URL option `js` 在 type/data URI 分支前执行；`type` 响应跳过 `bodyJs`、WebView 与 `webJs`，但 HTTP type 仍经过 `getResponseAwait`；Base64 data URI 需要 `type`，在 HTTP/CookieStore/并发限流之前直接返回；普通文本的 `webView/webJs` 在本地保持 fail-closed，避免伪装成已实现。以上执行顺序与当前 resolver/gateway 门禁一致。发现 per-source `concurrentRate` limiter 尚未接入，作为独立 AnalyzeUrl gap 登记到 0946 处理；不提前接生产 WebView/Rhino/BaseSource。

- **0944（OkHttp 自动解压与 bounded response 上限审计；部分结论已被0995 supersede）：** 固定上游与本地均使用 OkHttp 5.4.0；旧结论“deflate 不做额外自定义解压”与 pinned `DecompressInterceptor` 不符，已由0995/0996纠正；旧 8 MiB HTTP/data URI cap 已由0997按用户上游兼容要求移除；大 payload 内存风险明确记录。当前 main 已按固定上游移除 HTTP response 与 base64 data URI 的本地 8 MiB 限制；大 payload 内存风险明确记录。未改源码、未运行测试/CI。

- **0943（AnalyzeUrl HTTP status/retry/redirect response 元数据审计）：** 固定上游 `OkHttpUtils.newCallResponse` 与 `StrResponse` 对照本地 transport：2xx 直接返回；300–399 作为 redirect 结果不重试；其他已完成 HTTP status 在 retry 额度内重试；中间响应体消费并关闭后再重试；IOException 不由该 wrapper 重试。最终 `SourceHttpResponse` 保留 status code/message、最终 request URL、全部 response header values（含重复字段/Location）、解码 body 与原始 bytes；0939 已新增最终 redirect URL、Location 和重复 header 值回归测试。当前 `shouldRetryHttpResponse` 条件与上游一致，未发现需修改的代码差异。静态审计；未执行 Gradle/单测/CI。

- **0942（固定上游 ICU charset detector 与 encodedQuery/encodedForm 静态审计）：** 复核固定上游 `NetworkUtils.encodedQuery/encodedForm` 的 256 字符 allowlist、合法 `%HH` 跳过规则及 `AnalyzeUrl.queryEncoder` RFC3986 safe set，与本地 encoder 完全一致，无需改动。为避免 0940 使用 Android ICU 与上游 fork 检测结果不一致，改为 vendoring 固定 commit 的 8 个 `io.legado.app.lib.icu4j` Java 源文件（保留 Unicode/IBM copyright/license 头），Android factory 改用该上游同包 `CharsetDetector`；新增 GB18030 HTML 检测 Android Instrumentation 测试源码 1 项。`LegadoResponseTextDecoder` 的注入式检测顺序不变；新增的 ICU 实现为固定上游源代码，不代表已编译或运行。未运行 Gradle/单测/Instrumentation/CI。

- **0941（AnalyzeUrl charset 特殊值 escape 与空值语义）：** 固定上游 `AnalyzeUrl.encodeParams` 明确：charset 为 null/空串时按 UTF-8 并启用 already-encoded 检查；精确小写 `escape` 时不创建 Charset，按 UTF-16 code unit 使用 `EncoderUtils.escape` 输出 `%XX/%uXXXX`，且不跳过已有百分号编码。本地 encoder 已实现该规则，但 factory 之前错误地用 `Charset.forName()` 拒绝 `escape` 和空串。现仅对非空且非 `escape` 值调用 `Charset.forName()` 校验，保留 exact-case 上游行为；factory 回归测试覆盖 query、POST form、空 charset。修改现有 1 项测试源码，`SourceRequestFactoryTest` 仍为 30 项；未执行 Gradle/单测/CI。

- **0940（AnalyzeUrl response charset 与 BOM/HTML 编码检测）：** 固定上游 `OkHttpUtils.ResponseBody.text()` 证明 `UrlOption.charset` 只用于 query/form 参数编码，不覆盖响应正文解码；响应顺序为移除 UTF-8 BOM → HTTP Content-Type charset → `<head>` 内 meta charset/http-equiv → `EncodingDetect` fallback → UTF-8。此前本地把 request charset 直接用于响应解码，且未移除 BOM/做 meta 检测。现将 `SourceHttpRequest.responseCharset` 明确改为 `requestCharset`（只表示请求参数编码），transport 响应解码不再读取该值；新增 `LegadoResponseTextDecoder`，按上游顺序解析，并由 Android factory 注入固定上游 `io.legado.app.lib.icu4j.CharsetDetector` fallback；source factory 对 text/type 两条路径都验证 request charset，type 仍走 hex 原始字节分支。新增 decoder 6 项、transport 1 项测试源码，factory 原有 charset 测试扩展为 text/type 双路径；当前 factory 30、transport 43、decoder 6，均未执行 Gradle/单测/CI。

- **0938（AppConfig.userAgent 持久化与默认值接入）：** 对照固定上游 `PreferKey.userAgent`、`AppConfig.getPrefUserAgent()` 和 pinned `CronetMainVersion=152.0.0.0`，新增 Android `SharedPreferencesSourceHttpSettings`，持久化键名 `userAgent`，空白值回退到上游默认 Windows/Chrome UA；`BadcatReadingEngineFactory` 将该设置作为 live `defaultUserAgentProvider` 接入默认 OkHttp transport，并暴露 `sourceHttpSettings()` 供后续设置 UI 调用。新增 1 项 Android Instrumentation 测试源码，覆盖默认值、自定义持久化和空白回退，未执行。自定义注入的 `requestClient` 由调用者自行负责 UA 策略。

- **0937（AnalyzeUrl HTTP 默认请求头与 User-Agent sentinel）：** 对照固定上游 `HttpHelper`，OkHttp application interceptor 现在按上游追加 `Keep-Alive: 300`、`Connection: Keep-Alive`、`Cache-Control: no-cache`；`User-Agent: null` 精确 sentinel 会移除显式 UA，允许 OkHttp 后续 fallback；新增可选 `defaultUserAgentProvider`，仅在请求未提供 UA 时调用，显式 source UA 优先。新增 transport 2 项测试源码，`OkHttpSourceRequestClientTest` 累计 41 项，未执行。**未完成项：** 上游 `AppConfig.userAgent` 的持久化设置和默认值尚未接入本地 Android 设置；当前未配置 provider 时仍使用 OkHttp 自身 UA fallback，不能宣称全局 UA 已完全兼容。

- **0936（AnalyzeUrl XML response 与 bodyJs 分支顺序）：** 对照固定上游 `AnalyzeUrl.executeStrRequest` 与 `AppPattern.xmlContentTypeRegex`，补齐 XML Content-Type 匹配 `(application|text)/\\w*\\+?xml.*`；普通文本响应若为 XML 且 body 去空白后不以 `<?xml` 开头，则在原始 body 前加 `<?xml version="1.0"?>` 并直接返回，不执行 `bodyJs`；已有 XML declaration 时才继续执行 `bodyJs`。`type` 二进制响应不进入该分支。新增 `SourceHttpGatewayTest` 2 项测试源码，累计 21 项；未执行 Gradle/单测/CI。

- **0935（AnalyzeUrl 非 URL 书源 CookieStore 命名空间）：** 固定上游 `AnalyzeUrl.init/setCookie` 在 source key 不是 URL 时以 `source.getKey()` 作为 CookieStore domain fallback；先合并该 source-key Cookie 与显式请求 Cookie（显式值覆盖 source-key 值），再由网络层合并请求 URL registrable-domain Cookie（URL-domain 值最终覆盖同名项）。本地此前只读取 URL 域名 Cookie，漏掉 TTS/非 URL source key。现为 `SourceHttpRequest` 增加可选 `cookieStoreKey`，factory 对非 HTTP(S) source id 透传；transport 通过内部 request tag 注入一次 source-key Cookie，并在发出首个 network request 前清除 tag，避免跨 redirect 重复注入；URL-domain Cookie 仍逐 network exchange 加载。Android CookieStore 的 get/set/replace/remove 与 memory fallback 支持非 URL namespace。新增 SourceRequestFactory 1 项、OkHttp transport 1 项、Android CookieStore helper 1 项测试源码；测试源码累计分别为 factory 30、transport 39、Android CookieStore 7，均未执行。固定上游静态对照 `AnalyzeUrl.kt`、`CookieManager.kt`、`CookieStore.kt`、`HttpHelper.kt`；未运行 Gradle/单测/CI。

- **0934（AnalyzeUrl 代理与 CookieStore 残留上游对齐）：** `followRedirects` 与 `followSslRedirects` 按上游同步开关；proxy cache 仅按 ProxyConfig 复用跨 source/client cookie policy；CookieStore 无论保存开关都加载，只有 CookieJar marker 存在才保存响应；自动 CookieJar 回调 no-op；对齐 Cookie map 空名称/空值及 clear persistent-only。OkHttp transport 测试源码 38 项、Cookie adapter 5 项、proxy parser 8 项、SOCKS5 3 项、unsafe TLS 2 项、Android CookieStore 6 项；均未执行 Gradle/单测/CI。
- **0933（AnalyzeUrl 代理/TLS/redirect/Cookie 上游兼容收尾）：** 已对齐 HTTPS downgrade/followSslRedirects、trust-all TLS/hostname verifier、registrable-domain 全局 CookieStore、persistent/session 分层、显式 Cookie 合并、CookieJar marker、每跳 response cookie 保存、4096 字符裁剪、set/replace/remove 语义、旧 source cookie 一次性迁移及 proxy client 跨 source cache。新增 transport/Cookie/TLS/app 测试源码；静态检查，未执行 Gradle/单测/CI。明确风险：证书/hostname 不验证、HTTPS 可降级、同域 Cookie 跨 source 共享。0934 又修正 redirect 开关耦合与 Cookie 保存/读取门禁。
- **0932（AnalyzeUrl 代理/DNS/timeout/redirect/Cookie 组合审计）：** 固定上游静态对照确认 proxy+dnsIp 互斥、dnsIp 仅覆盖原始 host、redirect 其他 host 回退基础 DNS、proxy 路由跨 redirect 保持、timeout 派生一致，CONNECT/SOCKS5 取消与超时分别已有 0931/0927 测试源码。0933 已按用户要求修正上述两项差异并补齐 TLS/CookieStore 上游行为。未改源码、未新增测试、未执行 Gradle/单测/CI。
- **0931（HTTP CONNECT 握手取消与超时）：** 新增 2 项 transport 测试源码，覆盖取消挂起 CONNECT 后关闭 proxy socket，以及 CONNECT 响应等待受 read timeout 限制；`OkHttpSourceRequestClientTest` 36 项。静态审查，未执行 Gradle/单测/CI。
- **0930（HTTP proxy HTTPS CONNECT 与连接复用）：** 对照 OkHttp proxyAuthenticator/ConnectionPool 语义，新增 HTTPS CONNECT 407→Basic 认证与同一 source/proxy keep-alive 复用测试源码；`OkHttpSourceRequestClientTest` 34 项。静态审查，未执行 Gradle/单测/CI。
- **0929（HTTP proxy 认证与跨 host 请求头）：** 对照固定上游 CookieManager 与 OkHttp redirect/authenticator 行为，跨 host redirect 移除 Authorization、保留显式 Cookie；HTTP proxy 首个 407 后发送 Basic，第二次 407 停止重试。新增 2 项 transport 测试源码，`OkHttpSourceRequestClientTest` 32 项。静态审查，未执行 Gradle/单测/CI。
- **0928（代理重定向与 Cookie 域隔离）：** 审计上游与本地 OkHttp proxy client 的 redirect 路由；source-scoped proxy 在跨 host redirect 后保持生效，CookieJar 对每个 redirect URL 按域匹配，source cookie store 隔离。新增 1 项跨 host proxy redirect/Cookie domain 测试源码；`OkHttpSourceRequestClientTest` 30 项。静态审查，未执行 Gradle/单测/CI。
- **0927（SOCKS5 代理连接生命周期）：** 对照固定上游 `Socks5Proxy.kt` 核对 connect timeout、握手 `SO_TIMEOUT`、delegate socket close、OkHttp `Call.cancel()` 与 SOCKS5 远端 DNS；本地实现保持上游语义，未发现生产 transport 修复缺口。新增 3 项 SOCKS5 tunnel 测试源码，`OkHttpSourceRequestClientTest` 29 项；factory 29 项、proxy parser 8 项、SOCKS5 protocol 3 项。均未执行 Gradle/单测/CI。
- **0926（AnalyzeUrl HTTP/SOCKS 代理客户端）：** 对照固定上游 `HttpProxyConfig.kt`、`HttpHelper.getProxyClient/parseProxyConfig` 与 `Socks5Proxy.kt`，实现 HTTP/SOCKS4/SOCKS5 配置解析、HTTP 407 首次 Basic 认证、SOCKS5 RFC 1929 认证与远端 DNS。SourceHttpRequest 携带 proxy config；factory 消费精确小写 source-header `proxy` 并拒绝与 dnsIp 并用；OkHttp client 按 sourceId/cookie policy/proxy config 隔离。新增 parser 8 项、SOCKS5 protocol 3 项测试源码；factory 29 项、transport 26 项，均未执行 Gradle/单测/CI。
- **0925（AnalyzeUrl source proxy header 边界）：** 消费精确小写 source-header `proxy`，空白值移除，非空值在代理 transport 未实现时 fail-closed；与 dnsIp 并用返回 INVALID_SOURCE，大小写行为与上游一致。新增 4 项 factory 测试源码，SourceRequestFactoryTest 26 项，未执行。
- **0924（AnalyzeUrl dnsIp/resolveIp 主机限定 DNS）：** 对照固定上游 `AnalyzeUrlNetworkOptions.kt`，补齐逗号分隔 IPv4/IPv6 literal 解析、`resolveIp` 别名、仅对请求 URL 原始 host 覆盖 DNS、其他 host 回退基础 DNS；`dnsIp` 从 resolver 透传到 OkHttp request，并按请求创建 scoped `Dns`。新增 DNS helper 4 项、resolver 1 项、factory 透传断言和 OkHttp client 集成测试源码；LegadoUrlResolverTest 37 项、SourceRequestFactoryTest 22 项、OkHttpSourceRequestClientTest 20 项。仅静态检查，未运行 Gradle/单测/CI。
- **0923（AnalyzeUrl type 请求方法语义）：** 对照固定上游 `getStrResponseAwait(type != null) → getByteArrayAwait() → getResponseAwait()`，确认二进制响应不走普通字符串请求分支；上游 `getResponseAwait()` 仅 POST 发 POST，其余方法（包括 HEAD）均发 GET。本地 `SourceRequestFactory` 原先把 type+HEAD 透传成 HEAD，已修正为 GET；普通文本 HEAD 仍保持 HEAD。新增 1 项 factory 回归测试，`SourceRequestFactoryTest` 累计 22 项。仅静态核对和源码检查，未运行 Gradle/单测/CI。
- **0922（AnalyzeUrl type 二进制响应与 base64 data URI）：** 对照固定上游 `getStrResponseAwait/getByteArrayAwait`：非空 type 走原始字节路径并输出小写 hex，绕过 WebView/webJs/bodyJs，但保留 URL-option js 在取字节前执行；空白 type 归一为 null。`SourceHttpResponse` 新增可选 `bodyBytes`，普通文本响应仍按 charset 解码并同时保留原始 bytes；type HTTP 响应不做文本解码。base64 `data:` URI 在 transport 内联解码，不创建 HTTP 请求，按固定上游完整解码，不设本地 8 MiB 限制。data URI 工厂分支提前返回，跳过 headers/cookies/HTTP 参数构造；HTTP type 分支仍按 charset 编码 query/form，但不使用 charset 解码响应。新增 resolver 3 项、gateway 1 项、OkHttp transport 3 项测试源码；分别累计 36/19/19，均未执行 Gradle/单测/CI。
- **0921（AnalyzeRule scalar HTML4 unescape 时序）：** 普通 scalar/string 链在最终字符串化后执行 HTML4 unescape；scalar URL 在 baseUrl/redirectUrl 处理前解码一次。initial payload URL 路径统一传原始值，避免双重解码；getStringList URL 列表不受 scalar 解码影响。新增 3 项回归测试源码，未执行 Gradle/单测/CI。
- **0920（AnalyzeUrl 重试执行边界审计）：** resolver 默认 retry=0、负数归零且无 0–5 上限；transport 仅对非 2xx/非 3xx 的已完成 HTTP 响应重试，不在 wrapper 层重试 IOException；每次重试前响应已被消费并关闭。与固定上游 retry 合同一致。静态审计，未改代码、未运行测试/CI。
- **0919（AnalyzeRule.getElements 初始 payload 保真）：** collection-root pipeline 原先以 `document.body` 初始化并将 body 字符串传给每段 @put；现以显式 `initialPayload.raw` 作为初始 Any?，并统一传入 CSS/XPath/JSONPath typed payload consumers 与 @put。新增 1 项 LinkedTreeMap JSONPath/原始对象 identity 回归测试源码；未运行 Gradle/单测/CI。
- **0918（AnalyzeRule.getElement 初始 payload 与 CSS/XPath 组合结果审计）：** CSS typed combination 保留原生 Jsoup Elements，XPath typed combination 保留 JXNode 列表；replacement 对整个 stage result 的 toString() 统一执行。发现并修复 getElement adapter 未使用 initialPayload.raw 且 @put 引用未定义 originalContent 的缺口；current 与每段 @put 现共用显式原始 payload。仅静态审计/修复，未运行 Gradle、单测或 CI；不代表验证通过。
- **0917（AnalyzeRule.getElement 初始 Any payload 与 Regex 首匹配）：** 起始 current 使用显式 initialPayload.raw；@put 使用原始对象；新增 Regex first-match API，未匹配返回 null、null capture 转 typed PARSE failure；新增两项回归测试源码，未执行。
- **0916（AnalyzeRule.getElement 多段原生对象链）：** 实现多段 SourceRule 顺序循环，按上游执行 @put/makeUpRule/null 检查/mode dispatch/replacement；CSS Elements、XPath JXNode list、JSON raw object、Regex 首条 capture row、JS raw callback、WebJS object/null decode 均保留类型，replacement 才转 String。新增两项多段链回归测试源码；dispatcher 测试源码更新为 53 项，未执行。
- **0914（AnalyzeUrl retry）：** 对齐固定上游 nullable Int 默认 0、负数 clamp 到 0、无 5 次上限；resolver/factory/transport 0–5 校验已移除，新增回归测试源码；未执行 Gradle/单测/CI。
- **0913（AnalyzeUrl 空白 body/headers）：** 对齐固定上游 `UrlOption.setBody/setHeaders` 的空白归一化；空白 body→null、空白 headers→空配置，新增 1 项 resolver 回归测试源码；未运行 Gradle/单测/CI。
- **最新 Stage 1 CI：** Run #85（Actions ID `48827754610`）失败于 `integration-contract:compileKotlin`；dispatcher 空规则分支结果类型与 XPathRuleEvaluator 的 Jsoup `Tag` 导入错误已在当前 main 修复，修复后未重新编译/验证。测试步骤和后续 Rhino/KSP/Room/Instrumentation 步骤均未执行。

- 唯一开发分支：`main`；exact HEAD 每次开始任务时从 GitHub 实时读取。用户已明确停止重复代码审查/去重，当前唯一目标为完成第二阶段。
- Run #5795（Actions ID `48879557006`）已结束，Android debug build 失败；由文档 push 自动触发，不是 Legado Stage 1/兼容性验证证据。
- 固定 Legado 上游：`330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- 最新第三类登记：0931（0601–0931 共 331 条）。
- **第 1 阶段已正式验收通过：** Run #32 attempt 2（Actions ID `48662230003`，SHA `20d20e29`）完整成功；集成契约 524/524、Room JVM 15/15、Android Room Instrumentation 65/65，全部 0 failures/errors/skipped；Rhino 固定依赖/扩展源码校验、KSP/schema export、Instrumentation 编译成功，artifact 含真实生成的 `LegadoCoreDatabase/1.json`。
- **当前开发阶段：六阶段第 2 阶段——完整 AnalyzeRule / AnalyzeUrl。0902 已增加显式初始 payload typed contract，并实现 NativeObject / LinkedTreeMap scalar 与 list 快捷分支及 dispatcher 路由；0903 已核对 NativeObject 参数数量/分派顺序并保护 host callback 异常和取消边界；0904 已修正 getStringList nullable 输出与 LinkedTreeMap pre-makeUpRule raw key 语义；0905 已补 scalar HTML entity unescape、NativeObject JS/JSONPath list 保真、逐项 replacement 和 URL list 测试；initial payload adapter 测试源码累计 32 项，未执行；0906 已修正 NativeArray/NOT_FOUND adapter 与 getStringList 返回类型契约。** 0850–0851 新增 syntax-only parser 与边界 fixtures；0852 接入静态 selector 子集。parser 13 项、dispatcher 58 项、preparer 15 项、Regex evaluator 25 项、CSS evaluator 27 项、XPath evaluator 14 项、JSONPath evaluator 20 项、JSONPath result adapter 7 项、JSONPath scalar/list rule adapter 6 项、组合 evaluator 11 项、collection pipeline 21 项、collection stage value 11 项测试源码；AnalyzeRule URL adapter 10 项、LegadoUrlResolver 37 项、SourceHttpGateway 19 项、SourceRequestFactory 26 项、LegadoUrlParameterEncoder 13 项、OkHttpSourceRequestClient 20 项；均未执行。当前 selector-only bounded adapter 仍不是完整上游实现；0857 已新增 callback-driven SourceRule preparer，0858 补齐混合运算符/捕获组边界，0859 已接入受控 scalar/string 与 collection-root dispatcher；0860 新增独立 Regex collection 二维捕获行 API。0861 修正 @CSS direct mode 与 SourceRule href/src raw/dedup；0862 补 JSONPath innerRule 插值与空字符串保序；0867 修复 CSS collection `&&`/`%%` 分支失败传播并保留 `||` fallback；0868 对齐 JSONPath collection 列表/null 语义；0869 对齐 XPath XML/HTML 解析上下文与表格片段包装；0870 新增原始 JXNode typed collection API 和 XPath-only SourceRule 分派入口。0892 已新增多段 collection pipeline；JS raw Any?/WebJS object-list callback contract 已定义，但默认 fail-closed，生产 Rhino/WebView host 尚未接入。collection 的 makeUp token 与 replacement suffix 仍不执行。XPath evaluator 已新增返回 List<JXNode> 的 typed collection API，保留 Element/String/Number/Boolean/Date 等节点值类型；旧 List<String> API 作为兼容层保留。XPath-only SourceRule 分派入口已新增，但尚未接入生产 AnalyzeRule.getElements 全链路。0871 已对齐 AnalyzeRule scalar URL 结果首项选择、空值回退 baseUrl、redirectUrl 绝对化和 javascript/data URL 边界；新增 6 项测试源码未执行，尚未接入生产 dispatcher/gateway。0872 修复 SourceRequestFactory 对 origin/serverId 的 named-argument 签名不匹配，并将元数据写入 SourceHttpRequest；既有测试包含对应断言但未执行。0873 对齐 AnalyzeUrl 可选网络 options 的 timeout/followRedirects/webView truthiness、dnsIp/resolveIp/type/webJs 空值边界及 charset/origin/js/bodyJs 空白归一化；新增 5 项 resolver 测试源码，LegadoUrlResolverTest 累计 28 项，未执行。0874 对齐 AnalyzeUrl.init 对 source baseUrl 的首个逗号+对象 options 后缀剥离；新增 2 项 resolver 测试源码，LegadoUrlResolverTest 累计 30 项，未执行。0875 对齐 URL option headers 的 null/字符串/数字/布尔标量字符串化；新增 1 项测试源码，LegadoUrlResolverTest 累计 31 项，未执行，复杂对象/数组仍 fail-closed。0876 对齐 URL option js null 时保留已解析 URL、bodyJs null 时转换为字符串 null；新增 2 项 SourceHttpGateway 测试源码，累计 13 项，未执行。0877 对齐 URL option js/query 编码时序；0878 对齐 header 大小写敏感覆盖与 addHeader 追加；0879 对齐 GET/HEAD query、POST form/body、Content-Type 和空 body；0880 补齐 URL js/bodyJs Failure 与 CancellationException 传播。新增测试源码分别为：SourceRequestFactory 21 项、encoder 13 项、OkHttp transport 15 项、gateway 18 项；均未执行。0881 新增 evaluateSourceRuleUrl 静态 SourceRule URL-mode 入口，将 selector dispatcher 输出接入 scalar URL 首项/baseUrl/redirectUrl 适配；新增 3 项 dispatcher 测试源码，累计 44 项，未执行。0882 新增 resolveListResults/evaluateSourceRuleUrls，对齐 getStringList(isUrl=true) 的逐项绝对化、空绝对结果过滤与绝对化后去重；空列表不回退 baseUrl。新增 3 项 URL adapter + 2 项 dispatcher 测试源码，adapter 9 项、dispatcher 46 项，未执行。0883 固定上游审计确认 collection-root 只执行逐段 @put，不调用 makeUpRule 或 replacement suffix。0884 新增 LegadoCollectionStageValue、原生 CSS Elements/JSON Any? 结果适配和单段 typed dispatcher；新增 12 项测试源码未执行。JS/WebJS raw host values 与组合 typed branches fail-closed。0885 固定上游消费者审计确认 CSS/XPath/JSON/Regex 的 typed 输入规则；0886 纠正清单中“先做多段 dispatcher”的旧指令。0888–0890 已分别补齐 CSS/XPath/Regex typed payload consumers；0891 复核四种模式输入矩阵；0892 新增多段 collection pipeline 与 raw JS/WebJS typed callback contract，并补 JSONPath typed payload 组合规则。生产 Rhino/WebView host 尚未实现 raw callback；所有新增测试源码均未执行。
- Book/BookChapter 的详情与目录写入路径由 SourceBookActivity 接入；SearchBook 搜索结果与详情元数据读写见记录 384；目录先持久化再开放章节见记录 385；direct-detail→detail→TOC→正文的 ReadingEngine 链路回归见记录 386（NOT RUN）。这些是第三类第 4 项的统一数据执行链。固定上游 WebBook/AnalyzeRule 的 Android 宿主接线与真正端到端验收归第 6 项，不得将其重新划为第 4 项的未闭合前置。
- Rhino 扩展 API、BaseSource 与 JS lifecycle 属第 3 阶段；PoC-3 仍 NOT APPROVED，生产 nested `java.ajax` 保持 fail-closed。
- 不进入第二层八大类完整验收；仍受单独授权约束。
- **最新实现 0922：** type 非空时执行 raw-byte lowercase-hex 响应，忽略 WebView/webJs/bodyJs 和响应 charset 解码，但保留 URL-option js；普通文本响应保持解码并额外保留原始 bytes。base64 data URI 在 transport 内联解码，按固定上游完整解码，不设本地 8 MiB 限制，不发起 HTTP 请求。新增 resolver/gateway/OkHttp 测试源码 3/1/3 项，累计 36/19/19，未执行 Gradle/单测/CI。
- **最新审计 0921：** 对照固定上游 AnalyzeRule.getString 的最终返回路径，补齐普通 scalar 链末尾 HTML4 unescape 与 scalar URL 在 URL 解析前单次 unescape；initial payload URL 分支避免重复解码。新增 3 项回归测试源码，未执行 Gradle/单测/CI。

当前测试源码尚未运行。AnalyzeUrl 的 getInputStreamAwait、getErrResponse/getErrStrResponse、upload、Glide/Media 与 getSource/getTag/put/get/isPost 等未接 API 依赖 BaseSource/Rhino/Android host ABI，留第三阶段；第二阶段下一步核对 `@CSS:` 显式前缀在 scalar 与 object/collection 路径的语义差异。

## 最新任务简记

- **0911（AnalyzeRule collection-root 最终解包审计）：** 固定上游 List/Array/NativeArray 解包与 null/NOT_FOUND 过滤时序已静态对照；中间阶段保留原始对象身份，NativeArray 延迟读取。发现生产 Rhino runtime 未接入 `fromRhinoResult`/真实 NOT_FOUND reader，真实 NativeArray 可能在最终解包被丢弃。未改代码、未运行测试/CI。下一步 0914 继续盘点第二阶段剩余静态缺口；生产 host adapter 延后至第三阶段。
- **0910（AnalyzeByJSonPath getObject/getList 与 collection 入口）：** 固定上游 `getObject` 原样返回 `ctx.read(rule)`，不转换类型；`getList` 严格接受 List 并复制 ArrayList，非 List/数组/标量/null/读取异常回退空列表。`getList` 组合 `&&/||/%%` 跳过空分支、`||` 首个非空短路、`%%` 按首个非空列表长度交错并跳过 null；`getElement` JSON mode 用 getObject，`getElementsRaw/getElements` 用 getList。collection pipeline 已统一复用 `LegadoJsonPathResultAdapter.parse/getList`，ReadContext复用、String/原生对象解析遵循上游，不再接受 Java Array。补充 getObject raw typed API；在现有测试中扩展异常/空值/Array边界，无新增测试方法。未运行 Gradle/测试/CI，生产 Rhino host 未接线。
- **0909（AnalyzeByJSonPath innerRule 与 scalar/list 组合）：** 固定上游 splitRule 先选最早顶层运算符，再按同一运算符切分并递归；scalar getString 只识别 &&/||，list getStringList 识别 &&/||/%%。scalar && 顺序拼接非空分支并换行，|| 首个非空短路；list && 顺序拼接、|| 首个非空短路、%% 按位置交错且受首个非空列表长度限制。innerRule 仅替换返回非空值的平衡 {$...} token，未解析 token 按上游 innerRule 游标推进规则保留，无成功替换时回退完整原规则。读取异常按 API 回退空字符串/空列表。新增隔离 LegadoJsonPathRuleAdapter 和 6 项测试源码，未执行 Gradle/测试/CI；生产 Rhino host 未接线。
- **0908（AnalyzeByJSonPath raw result 与 scalar/list 解包）：** 固定上游 parse 对 ReadContext/String/其他对象的处理；新增 raw JSONPath read 保留 Any?，并分别对齐 getString（List 换行拼接、scalar/null toString）、getStringList（List 逐项 stringify、scalar/null 单项列表）与 getList（仅 List，复制 ArrayList；非 List 返回空列表）的结果形状。raw read 保留 typed Failure，便于诊断；各转换 API 对读取错误回退上游默认空结果。确认 NOT_FOUND 过滤只属于 AnalyzeRule.getElements 的 JS collection 最终解包，不属于 JSONPath analyzer。新增 7 项测试源码，未执行 Gradle/测试/CI。
- **0907（第二阶段 NativeObject raw result 与 preparer callback 边界）：** 固定上游 `getString/getStringList` 与 `SourceRule.makeUpRule`：NativeObject scalar JS/JSONPath 结果按对象 `toString()`、null 为空串；list 路径 String 拆行、List 仅执行擦除后的 `as? List<String>`，非 List/null/Undefined/NOT_FOUND/数组普通模式返回 null、URL 模式返回空列表。修正 preparer 的 @put、@get、nested-rule 与 JS 插值回调异常为 typed Failure，CancellationException 原样传播。新增 initial payload 3 项（累计32）和 preparer 3 项（累计15）测试源码，未执行 Gradle/测试/CI。
- **0906（第二阶段 Rhino typed result adapter 与 getStringList 类型契约）：** 固定上游 `getStringList` 最终分支：null→null；String→按换行拆分；URL 模式只对 List 逐项绝对化、非 List→空列表；非 URL 模式为擦除后的 `as? List<String>`，不 stringify 列表项。NativeArray/Array/Scriptable.NOT_FOUND 等非 List 值不会被当作 Java List。initial payload evaluator/URL dispatcher 已对齐 nullable List<String> 返回。新增显式 Rhino collection adapter：固定 NativeArray 精确类名、host 注入 NOT_FOUND identity 与元素读取 callback；原生 NativeArray 保持跨段 identity，元素读取 callback 延迟到最终解包以观察后续 JS 修改，再过滤 null/NOT_FOUND；异常 typed Failure、取消原样传播。pipeline 支持 adapter wrapper。新增测试源码：initial payload 29、collection stage 11、pipeline 20；未执行 Gradle/测试/CI。

- **0905（第二阶段初始 payload 标量解包与列表结果矩阵）：** 对照固定上游 `AnalyzeRule.getString/getStringList`，补齐 NativeObject/LinkedTreeMap scalar stringification 后 HTML entity unescape；固定 jsoup Parser entity decoder，覆盖 named/numeric entities。补齐 NativeObject JS/JSONPath List 原样保留、list replacement per-item、URL list absolute/dedup tests。测试源码累计 29 项；未运行 Gradle/测试/CI。

- **0904（第二阶段 getStringList nullable 与 LinkedTreeMap 原始键语义）：** 对齐固定上游 null/非 List/String/List/URL list 输出契约；String 先按换行拆分，非 URL 非 List 返回 null，URL 非 List 返回空列表，URL List 绝对化/过滤空项/去重。新增 `ParsedLegadoSourceRule.rawRule` 保存 SourceRule 构造后、makeUpRule 前的原始 key（剥离 mode prefix/@put，但保留 suffix 和动态 token）；LinkedTreeMap scalar/list shortcut 改按 rawRule 直接取值。新增 4 项测试，initial payload adapter 测试累计 20 项；未执行 Gradle/测试/CI。 

- **0903（第二阶段 NativeObject 参数数量与 host callback 边界）：** 对照固定上游 `330e606c` 的 `getParamSize() == ruleParam.size` 与 NativeObject 首段顺序，确认 put→makeUpRule→JS/JSON→paramCount>1 返回展开规则→property lookup；补参数数量矩阵测试。为 makeUpRule、JS、JSONPath、property callbacks 增加 typed exception boundary，CancellationException 原样传播。新增 6 项测试源码，initial payload adapter 测试累计 16 项；未运行 Gradle/测试/CI，生产 Rhino host 未接线。

- **0902（第二阶段 NativeObject / LinkedTreeMap 初始 payload 快捷分支）：** `SourceDocument.initialPayload` 增加显式分类类型；仅接受固定 Rhino NativeObject / Gson LinkedTreeMap 精确运行时类型。LinkedTreeMap 按首条 SourceRule key 直接访问，跳过 @put/makeUpRule/selector/replacement；NativeObject 通过 host callbacks 执行属性/JSONPath/JS，并保留 raw 对象身份。scalar getString 与 list getStringList 均实现，URL scalar/list 语义分别沿用已有 URL adapter。dispatcher 已接 scalar string、scalar URL、URL-list 入口。新增 10 项测试源码；未运行 Gradle/单元测试/CI，生产 Rhino host 尚未接线。


- **0901（第二阶段 scalar JS 原始结果保真）：** 新增 raw `Any?` scalar JS callback；JS mode 保留 null 与原始对象，null 跳过 replacement，未替换对象可原样传递至下一 JS segment；新增 2 项 dispatcher 测试源码，累计 49 项，未执行。0902 已完成 SourceDocument 初始 payload typed contract、NativeObject/LinkedTreeMap scalar 与 list 快捷分支及 dispatcher 路由。

- **0900（第二阶段 @get 变量作用域与初始 payload 分支审计）：** 固定上游变量读取优先级 localBindings（含显式空值）→ bookName/title → chapter/book/ruleData/source 首个非空值；写入优先级 chapter→book→ruleData→source。当前只有 context callbacks，无生产变量 owner；补接口契约和 1 项 @get 委托/空值测试源码，未执行。NativeObject 与 LinkedTreeMap 的初始内容快捷分支要求保留 Any?，当前 SourceDocument String body 无法表达；scalar JS callback 也无法表达 null/原始对象。replacement 顺序确认 put→makeUpRule→null 检查→selector→suffix（suffix-only 跳过 selector）；LinkedTreeMap 例外直接取首 key。未运行 Gradle/测试/CI。

- **0899（第二阶段标量 @put 原始内容作用域）：** scalar preparer 分离 @put 的原始 content 与 makeUpRule 当前阶段 content；dispatcher 每段以 document.body 作为 putContent。新增 1 项 dispatcher 测试源码，累计 47 项，未执行。
- **0898（第二阶段标量 JS 插值原始值语义）：** 新增原始标量插值回调 contract，按上游规则省略 null、保留 String、格式化整数 Double、对其他对象调用 toString()；新增 1 项 preparer 测试源码，累计 11 项，未执行。
- **0897（第二阶段标量 makeUpRule 动态片段顺序）：** 对齐上游逆序求值、正序拼接；修正嵌套规则前缀识别，单斜杠路径不再误判为嵌套规则。新增 2 项 preparer 测试源码，未执行。
- **0896（第二阶段 NativeArray collection 中间态身份与最终解包）：** 对照固定上游 `AnalyzeRule.getElements` 的 List/Array/NativeArray/null/`Scriptable.NOT_FOUND` 最终分支；新增跨段测试验证 host-confirmed NativeArray 原始对象身份传给下一 JS stage，并由显式 wrapper 在最终阶段解包。新增 1 项 pipeline 测试源码，累计 18 项，未执行；生产 Rhino adapter 尚未接线。
- **0895（第二阶段各 selector mode collection 组合语义）：** 完整 pipeline 入口新增 CSS/XPath/JSONPath 的 `||` fallback 与 `%%` interleave 回归，以及 Regex `&&` 多段抽取语义回归。新增 4 项 pipeline 测试源码，累计 17 项，未执行；生产 Rhino/WebView callbacks 仍 fail-closed。
- **0894（第二阶段跨模式 typed collection pipeline 输入矩阵）：** 新增 CSS Elements → raw JS identity → XPath JXNode，以及 JSONPath Map 列表 → raw JS HTML 转换 → CSS Element 两条跨段测试链路。新增 2 项 pipeline 测试源码，累计 13 项，未执行；生产 Rhino/WebView raw callbacks 仍未接入。
- **0893（第二阶段 SourceRule collection 多段切分与 @put 时序核对）：** 固定上游 `splitSourceRule` 先扫 JS_PATTERN、再扫 WebJS_PATTERN；`getElements` 对每段先执行 putRule，再判断当前 result 是否为 null；putRule 的 value 由 `getString(valueRule)` 求值，使用 AnalyzeRule 原始 content。当前 pipeline 已在每段 null-check 前以原始 `document.body` 执行 @put。新增 2 项测试源码，覆盖跨段 @put 原始 content 作用域与 null 中间结果后仍执行 @put；pipeline 测试源码累计 11 项，未执行。
- **0892（第二阶段 typed collection pipeline）：** 新增 `LegadoCollectionPipelineEvaluator` 与 dispatcher 入口，按 SourceRule 段逐段执行 `@put`，分派 DEFAULT/XPATH/JSON/REGEX/JS/WEB_JS 并传递原生 typed payload；collection-root 不执行 makeUpRule/replacement suffix。增加 raw JS `Any?` 与 WebJS object-list callback contract，默认 fail-closed，生产 Rhino/WebView 尚未接入。JSONPath typed payload 增加 `&&`/`||`/`%%` 组合支持。新增 pipeline 9 项、stage value 7 项、JSONPath 2 项测试源码，未执行；补齐 null 中间值跳过后续阶段及 host-confirmed NativeArray 对象身份保留/最终解包。
- **0891（第二阶段 typed consumer 输入矩阵审查）：** 核对 CSS/XPath/JSONPath/Regex 各自 typed payload consumers；没有名为 `evaluateCollectionPayloadStage` 的通用方法，统一执行入口由 0892 pipeline 提供。
- **0890（第二阶段 Regex typed payload consumer）：** 新增 `evaluateSourceRuleRowsFromPayload`，按上游 `res.toString()` 处理输入并保留二维捕获行；新增 1 项测试源码，未执行。
- **0889（第二阶段 XPath typed payload consumer）：** 新增 `evaluateNodesFromPayload`，原生接受 JXNode、Document、Element、Elements；新增 3 项测试源码，未执行。
- **0888（第二阶段 CSS typed payload consumer）：** 新增 `evaluateElementNodesFromPayload`，原生复用 Element/Element-backed JXNode，其他输入按上游 `toString()` 解析；新增 3 项测试源码，未执行。
- **0887（第二阶段 JSONPath typed payload consumer）：** 新增 Any 原生 payload 输入入口，ReadContext 复用、String 解析、其他对象直接 JsonPath.parse(Any)，新增 3 项测试源码未执行；CSS/XPath/Regex 的后续 typed consumer 已分别登记于 0888–0890。
- **0886（第二阶段 collection typed consumer 实施门槛）：** 统一 Quick Start/CI Summary 的顺序，先实现 typed consumer adapters 与输入矩阵测试，后实现多段 dispatcher；禁止把 typed payload 通用字符串化。仅文档纠偏与源码边界复核，无代码/测试执行。
- **0885（第二阶段 collection typed consumer audit）：** 对照固定上游确认 CSS、XPath、JSONPath、Regex 消费前一阶段 Any typed payload 的构造器行为；本地仍需 mode-specific adapters，未改代码/未运行测试。
- **0884（第二阶段 AnalyzeRule typed collection stage）：** 新增类型化中间值 contract，保留 Jsoup Elements、JXNode、JSON Any?、Regex capture rows、WebJS object list、JS raw value/NativeArray adapter；CSS 增加原生 Elements API，JSONPath 增加 raw values API，dispatcher 新增单段 typed stage 入口。支持静态 CSS/XPath/JSONPath 与 Regex，逐段 @put；不执行 makeUpRule/replacement。JS/WebJS 和 mixed-type combination fail-closed。新增 12 项测试源码，未执行。
- **0883（第二阶段 AnalyzeRule collection-root 上游语义审计）：** 固定上游 getElements 逐段 putRule 后按 Mode 生成 Any typed 中间结果；不调用 makeUpRule、不执行 replacement suffix；最终解包 List/Array/NativeArray 并过滤 null/NOT_FOUND。仅静态对照，未改代码/未运行测试。
- **0882（第二阶段 AnalyzeRule URL 列表结果）：** 新增 URL 列表适配与 SourceRule dispatcher 入口，对齐逐项绝对化、空结果过滤、绝对化后去重；新增 3 项 adapter + 2 项 dispatcher 测试源码，未执行。
- **0881（第二阶段 AnalyzeRule scalar URL 结果接入）：** 新增静态 SourceRule URL-mode dispatcher 入口，连接 selector 输出与首项/baseUrl/redirectUrl 适配；新增 3 项 dispatcher 测试源码，未执行。
- **0880（第二阶段 AnalyzeUrl 脚本失败/取消传播）：** 新增 4 项 gateway 测试源码，覆盖 URL js/bodyJs Failure 和 CancellationException 原样传播，未执行。
- **0879（第二阶段 AnalyzeUrl GET/HEAD/POST 编码）：** 对齐 query/form 编码、精确 Content-Type、null/空白 body 与 JSON/XML 默认媒体类型；新增 3 项 encoder + 2 项 factory 测试源码，未执行。
- **0878（第二阶段 AnalyzeUrl header 大小写语义）：** 精确键名覆盖、大小写不同的 header 并存，transport 使用 addHeader；新增 transport 测试并更新 factory 断言，未执行。
- **0877（第二阶段 AnalyzeUrl URL js/query 编码时序）：** 新增 urlForScript 原始 query 通道，URL js 在 query 编码前读取原值，脚本返回后再由请求工厂按 charset 编码；新增 1 项 resolver + 1 项 gateway 测试源码，未执行。
- **0876（第二阶段 AnalyzeUrl URL js/bodyJs null 语义）：** URL js null 保留原 URL，bodyJs null 转字符串 null；新增 2 项 SourceHttpGateway 测试源码，累计 13 项，未执行。
- **0875（第二阶段 AnalyzeUrl URL option headers 值转换）：** headers null/字符串/数字/布尔标量值按上游 toString 语义转成文本，复杂对象/数组 fail-closed；新增 1 项测试源码，resolver 测试累计 31 项，未执行。
- **0874（第二阶段 AnalyzeUrl baseUrl options 边界）：** 对齐 source baseUrl 首个逗号+JSON 对象 options 后缀剥离，不把 baseUrl options 当作当前请求 options；新增 2 项测试源码，resolver 测试累计 30 项，未执行。
- **0873（第二阶段 AnalyzeUrl 可选网络 options 语义）：** 对齐 timeout/followRedirects/webView 与可选 dnsIp/resolveIp/type/webJs、charset/origin/js/bodyJs 的空值边界；新增 5 项 resolver 测试源码，LegadoUrlResolverTest 共 28 项，未执行。
- **0872（第二阶段 AnalyzeUrl 元数据请求透传修复）：** 修复 SourceRequestFactory 私有 createRequest 缺少 origin/serverId 参数及 SourceHttpRequest 构造漏传的问题；既有 factory 测试包含对应断言，未执行。
- **0871（第二阶段 AnalyzeRule scalar URL 结果语义）：** 新增独立 URL 结果适配器，复现 JSoup getString0 首项/空串与 AnalyzeRule isUrl 空值回退 baseUrl、非空值按 redirectUrl 绝对化；HTTP(S)/base64 data URL 保留，redirectUrl 存在时 javascript 前缀返回空串；新增 6 项测试源码，未执行，尚未接生产 dispatcher/gateway。
- **0870（第二阶段 XPath typed collection 节点保真）：** 新增 evaluateNodes 原始 JXNode 列表 API、旧字符串兼容层与 XPath-only SourceRule 分派；新增 4 项测试源码，XPath evaluator 共 11 项，均未执行；生产 AnalyzeRule.getElements 链尚未连接。
- **0869（第二阶段 XPath 解析上下文与 collection 回归）：** 对照固定上游 `AnalyzeByXPath.strToJXDocument` 与 `SourceHtmlParser`，XML 声明使用 XML parser，HTML 使用 Legado TagSet，补齐 `</td>`/`</tr>`/`</tbody>` 表格片段外壳；新增 3 项 XPath 测试源码，XPath evaluator 测试源码累计 7 项。JXNode collection 仍字符串化，未实现上游原始节点列表语义；未执行测试。

- **0868（第二阶段 JSONPath collection 列表语义）：** 按固定上游 `getList()` 只接受列表/数组结果，拒绝将标量/对象包装为单元素列表；保留 null 槽位和重复项，`%%` 合并时跳过 null。新增 2 项 JSONPath evaluator 测试源码，未执行。

- **0867（第二阶段 CSS collection 组合错误传播）：** collection 选择器改用结果感知组合执行；`&&`/`%%` 分支失败向上传播，`||` 继续允许有效 fallback。新增 1 项 CSS evaluator 测试源码，未执行 Gradle/测试/CI。

- **0866（第二阶段 AnalyzeUrl 元数据贯通）：** 将 origin/serverID 从 LegadoResolvedUrl 传递到 SourceHttpRequest，保留为上层来源/WebDAV 元数据，不映射 HTTP header/body。新增 factory 传播测试源码，未执行 Gradle/测试/CI。

- **0865（第二阶段 AnalyzeUrl 元数据保真）：** 按固定上游保留 URL option origin 与 serverID 到 LegadoResolvedUrl，作为上层元数据而非 HTTP 请求字段；非整数 serverID fail-closed。新增 2 项测试源码，未执行 Gradle/测试/CI。

- **0864（第二阶段 CSS SourceRule 值后缀边界）：** 对齐上游 `AnalyzeByJSoup.getResultLast`：scalar SourceRule 的默认 CSS 规则若无最终 `@value` 后缀返回空结果，不再擅自把裸 selector 当作 text；显式 `@CSS:` direct selector 必须带最终 value suffix，否则 fail-closed。通用 `CssRuleEvaluator` 继续保留旧版 bare-selector-to-text 便捷行为，避免破坏既有非 SourceRule 调用。新增 dispatcher 1 项测试源码；未执行测试。
- **0863（第二阶段 JSONPath collection 值类型）：** 对照上游 `AnalyzeByJSonPath.getList` 的对象返回语义，collection adapter 对 String/Number/Boolean primitive 输出不再添加 JSON 引号，Map/List/Array 等复合值仍序列化为独立 JSON fragment，保持原始顺序和重复项；避免把字符串章节/书名误传成带引号的 JSON 文本。新增 JSONPath evaluator 1 项测试源码；未执行测试。
- **0862（第二阶段 JSONPath 内嵌规则与空项保序）：** 对照固定上游 `AnalyzeByJSonPath.innerRule("{$.")`，补齐平衡 `{...}` 内嵌 JSONPath 求值、多 token 顺序替换、组合分支内插值和无成功替换时回退原 JSONPath；scalar JSONPath 列表保留空字符串项与原顺序，不再提前过滤；tokenizer 结构错误转换为受控 Failure，空 SourceRule scalar/collection 入口返回空结果。新增 JSONPath 5 项、dispatcher 2 项测试源码；未执行测试。
- **0861（第二阶段 CSS selector 上游模式与属性值）：** 在解析结果中保留 `@CSS:` direct-CSS 标记，避免被误当成默认模式的 `@` 链式 selector；SourceRule scalar 提取 `href/src` 返回原始属性值，URL 绝对化留给 `AnalyzeRule.getString(isUrl)` / AnalyzeUrl；`href/src` 与普通属性一样过滤空值并去重。通用 CSS evaluator 保留默认 URL 归一化行为以兼容既有调用。新增 CSS 1 项、dispatcher 3 项测试源码；未执行测试。
- **0860（第二阶段 Regex collection 捕获行）：** 对照固定上游 `AnalyzeByRegex.getElements`，新增二维捕获组行 API（group 0 + 全部捕获组），中间 `&&` 阶段拼接 full matches；加入 deadline/数量/输出上限。SourceRule 入口仅接受 all-in-one 冒号 Regex 单段规则并先执行 @put；动态 makeUp token/替换后缀/非 Regex 模式 fail-closed。Regex evaluator 新增 4 项、dispatcher 新增 2 项测试源码；未运行 Gradle/测试/CI。
- **0858（第二阶段混合规则与 SourceRule 边界）：** 对照固定上游 `RuleAnalyzer.splitRule`，补充首个顶层分隔符驱动的混合 `&&`/`||`/`%%` 递归顺序夹具；修正 `$0` 必须保留字面量、`$1–$99` 才是捕获引用，并对齐捕获列表缺项/非列表回退；修正 `###` 首次替换无匹配返回空、无效正则返回 replacement。新增组合规则 2 项、parser 1 项、preparer 3 项测试源码；未运行 Gradle/测试/CI。
- **0857（第二阶段 SourceRule 动态预处理登记，未验证）：** 新增回调驱动的 SourceRule preparer，按上游顺序执行 @put、@get、捕获组、{{ }} JS/规则引用，并在展开后解析替换后缀；新增 5 项测试源码。新增 ### 首次替换语义适配。未运行 Gradle/测试/CI，未接生产链。
- **0856（第二阶段组合行数对齐登记，未验证）：** 对照固定上游修正 `RuleCombinationEvaluator` 三条 `%%` 路径，统一以首个非空分支长度限定交错行数；新增空首分支结果感知回归测试，修正 SourceRule 组合预期。未运行 Gradle/测试/CI。
- **0855（第二阶段组合 SourceRule 执行登记，未验证）：** 静态 SourceRule scalar/collection-root 入口逐分支执行 `||` fallback、`&&` 拼接、`%%` 交错（行数受首个非空分支限制），并支持分支模式继承/覆盖；补充 CSS、XPath、JSON 组合测试。dispatcher 第二阶段新增测试源码累计 6 项，parser 11 项；未运行 Gradle/测试/CI。动态/脚本/正则/替换仍 fail-closed。
- **0854（第二阶段组合规则边界登记，未验证）：** 静态 SourceRule 适配器检测顶层组合运算符，未接上游分支语义前拒绝误入单 selector evaluator；新增 1 项拒绝边界测试，dispatcher 测试源码累计 5 项。未运行 Gradle/测试/CI。
- **0853（第二阶段集合根适配登记，未验证）：** 新增 evaluateSourceRuleElements，将静态 SourceRule 的 collection-root 结果分别交给 CSS/XPath/JSONPath 集合 evaluator；与 scalar 入口分离。新增 1 项集合根测试，dispatcher 测试源码累计 4 项；未运行 Gradle/测试/CI。
- **0852（第二阶段静态适配登记，未验证）：** 将单段静态 SourceRule 映射到 CSS/XPath/JSONPath selector evaluator；动态变量、JS/WebJS、Regex、替换后缀和多段规则 fail-closed。补充 JSON 上下文跨片段传递、1 项 parser 和 3 项 dispatcher 测试源码。未运行 Gradle/测试/CI；完整 AnalyzeRule 仍未完成。
- **0851（第二阶段测试源码登记，未验证）：** 新增 4 项固定上游 SourceRule 边界 fixture：malformed @put 清理、多段 @put 后值覆盖、capture-group 与 replacement suffix 隔离、额外 ## 尾段保留。parser fixture 总数 10 项；未运行 Gradle/测试/CI，未接 dispatcher。AnalyzeRule 仍未完成。
- **0850（第二阶段源码登记，未验证）：** 对照固定上游 AnalyzeRule.splitSourceRule / SourceRule 与 AppPattern，新增 syntax-only parser，识别 Mode、JS/WebJS 片段、put/get/内嵌 JS、capture-group 和 replacement suffix；新增 6 项测试源码。未运行 Gradle/测试/CI，未接入生产 dispatcher；AnalyzeRule 仍未完成。

- **0842：** 修复 ReplaceRule codec 缺省 `order` 错用 0 的问题，改为固定上游模型默认 `Int.MIN_VALUE`；新增缺省/显式 0 回归测试。ReplaceRule codec 测试源码 9 项，未执行，无 CI 通过证据。
- **0843（验证证据）：** 专用 Stage 1 Run #24 的 539 项集成/JVM 测试全部通过，KSP/schema export 与 Android Instrumentation Kotlin 编译成功；Android Instrumentation 因模拟器安装完整性验证超时而 0 项运行。专用测试 workflow 已加入临时模拟器关闭包验证设置，Run #25 进行中；不能据此宣布第一阶段完成。
- **0844（验证与修复）：** 专用 Stage 1 Run #25 实际运行 Android Instrumentation 64 项，35 通过、29 失败；539 项集成/JVM、KSP/schema export、Instrumentation Kotlin 编译成功。定位 Book/SearchBook 动态时间默认值重复解码导致 typed/raw 假阳性，以及测试夹具的 REPLACE 外键级联、缺失来源父行和断言错误。已补齐稳定 projection snapshot、动态字段校验、DAO UPDATE 与回归夹具；Android Instrumentation 源码 65 项，Run #26 正在验证。

- **0840：** 对照固定上游六类 Rule 默认值/deserializer 语义，新增缺省属性、空对象、显式 null、legacy JSON-string 的完整契约矩阵；覆盖 ReviewRule.enabled=false 与 BookSource 规则属性整体 null。模型契约测试源码 63 项，未执行，无 CI 通过证据。
- **0841（整轮静态审查，不是 CI 运行）：** 复核模型/规则/无损序列化/Room mapper 与 DAO/导入导出/迁移边界；未发现可由 pinned upstream 与当前源码直接证实的新缺陷。模型契约 63 项、Room JVM 15 项、Android Instrumentation 64 项均未执行；KSP/schema export 无产物；第一阶段仍 PARTIAL / NOT VERIFIED。


- **0828：** 扩展 BookChapter/SearchBook 身份相等边界测试，补充不同章节 URL、不同搜索结果 bookUrl 不相等断言；测试源码未执行。
- **0829：** 新增 `LegadoCoreModelStore.books()` 完整集合读取入口，单一事务验证全量 Book typed/raw 身份及字段投影后按 DAO 顺序返回；新增 future 字段与缺失 raw 拒绝测试源码，未执行。
- **0830：** 新增 `LegadoCoreModelStore.bookSnapshot(bookUrl)`，同一事务读取 Book 与有序 TOC，校验全量 Book 与目标章节 typed/raw 完整性，避免分开读取造成跨刷新快照混合；新增无损/顺序/null 回归源码，未执行。
- **0831：** 新增 `LegadoCoreModelStore.searchBook(bookUrl)` 单条 SearchBook 原子读取，校验全量 typed/raw 身份、来源父项及已知字段投影；新增 future 字段保留与 null 边界测试源码，未执行。
- **0832：** 复核当前 Room 与迁移 owner：书源 facade 已委托 Room；Book/Chapter/SearchBook 仓储读取 API 已存在但尚未接入统一生产链；Badcat 收藏/文件夹/进度/书签/历史仍未迁移。`hhmss.db` 无仓库 schema 证据，原版数据只读。仅静态审计，无测试/CI 结果。
- **0835：** 静态重新计数 Android Room Instrumentation 源码：核心持久化类 58 项、独立书源迁移类 5 项，合计 63 项；模型契约 59 项、Room JVM 契约 15 项不变。仅计数审计，未执行测试/Gradle/KSP/schema export，无 CI 通过证据。
- **0836：** 修复显式 previousBookUrl 换源替换在目标 Book 已存在时漏校验旧 Book raw JSON 已知字段投影的问题；新增拒绝损坏旧快照并保留两侧 Book/TOC 的 Android Instrumentation 测试源码。核心 Room 测试源码 59 项、迁移 5 项，合计 64 项；未执行，无 CI 通过证据。
- **0837：** 对照固定上游 `BookSource.kt` 修复本地 `LegadoUpstreamBookSource` 的身份相等/hashCode，改为仅按 `bookSourceUrl` 判断；新增相同 URL 元数据变化、hashCode、Set 去重及不同 URL 边界契约测试源码。模型契约测试源码 60 项，未执行，无 CI 通过证据。
- **0838：** 对照固定上游 `ContentRule.toString()`，修复本地 `LegadoContentRule` 自动字符串表示泄漏 `rawJson` 且无条件输出批量字段的问题；按上游格式实现，并新增普通/批量规则回归契约测试源码。模型契约测试源码 61 项，未执行，无 CI 通过证据。
- **0839：** 修复六类规则模型的 `equals/hashCode` 将内部 `rawJson` 纳入身份的问题；按 pinned upstream 持久字段计算相等和 hashCode，并新增六类规则回归契约测试源码。模型契约测试源码 62 项，未执行，无 CI 通过证据。

- **0726：** 六类 BookSource Room rule converter typed round-trip、legacy JSON-string 和跨列错配测试。
- **0727：** 六类规则编辑后无损导出与未知字段保留测试。
- **0728：** Room 单一数据所有者、身份键、事务和迁移边界审计。
- **0729：** 独立四实体 LegadoCoreDatabase、DAO、BookSource 单一 repository 和旧 AtomicFile 幂等迁移；源码已提交，未验证。
- **0730：** 修复同 URL Book 普通更新误用 REPLACE 导致章节级联删除；Room 回归源码覆盖 TOC/future field 保留、raw 扩展级联与搜索结果过期清理，未执行。
- **0731：** app 层四实体 Room 注解、主键/索引/外键/defaultValue 与 pinned manifest 对照测试，未执行。
- **0732：** Book+TOC 替换触发唯一索引冲突时的事务回滚及 future raw 保留测试，未执行。
- **0733：** 文件数据库 close/reopen 后四类模型记录及 future JSON 持久化测试，未执行。
- **0734：** 对照上游 AppDatabase schema 113，修正 Book 五个字符串 SQL 默认值的 pinned manifest 与测试期望；未执行。
- **0735：** 修正 Book.origin 的 SQL 默认值 manifest/测试期望为 `'loc_book'`；生产实体已匹配上游；未执行。
- **0736：** 静态对照 pinned manifest 与上游 schema 113，四表列/类型/nullability/主键/索引/default/FK 全匹配；Room 实际 schema export 尚未执行。
- **0737：** 增加 Room 数据库九表注册、版本/schema export 标志及四类 raw JSON 扩展精确父子键/CASCADE 契约测试；未执行。
- **0738：** 新增四实体富字段 mapper 往返契约测试，覆盖 BookSource 规则、Book/ReadConfig、Chapter、SearchBook 非默认字段和嵌套值；未执行。
- **0739：** 修复新 Book/BookSource 快照替换旧快照时旧未知字段丢失；增加递归顶层/嵌套字段合并，覆盖 JSON 字符串规则与对象规则切换，并新增模型及 Room 回归测试；未执行。
- **0740：** 修复书源启用状态更新误用 REPLACE、级联删除 SearchBook 的问题；对已有书源改用与上游一致的 UPDATE，并新增搜索结果/raw 扩展保留测试；未执行。
- **0741：** 修复 BookChapter 与 SearchBook 新快照替换时旧未知字段丢失；目录替换前捕获旧章节 raw 扩展，搜索结果更新按 bookUrl 合并未知字段；新增 Android Room 回归测试，未执行。
- **0742：** 修复 previousBookUrl 换源/身份变更时旧章节 raw 扩展未迁移；替换前捕获目标与旧身份的章节扩展，按 URL+bookUrl 精确匹配、按 URL 回退；新增 Android Room 回归测试，未执行。
- **0743：** 修复新 bookUrl 因 `(name, author)` 唯一索引隐式替换旧 Book 时，旧章节未知字段未被捕获的问题；将实际旧 Book URL 加入 raw 扩展候选并定义稳定回退优先级；新增 Android Room 回归测试，未执行。
- **0744：** 修复父 Book 快照把 `readConfig` 显式置 null、但存储层保留旧本地 ReadConfig 时，嵌套 future 字段可能丢失的问题；在父对象替换嵌套模型时回退使用嵌套模型自己的 raw JSON，并新增模型层及 Room 回归测试，未执行。
- **0745：** 对齐固定上游 `INITIAL_GSON` 的无类型 Map 转换，补充递归对象/数组适配及 Long/Double 数值策略；新增嵌套 Map 数值语义测试源码，未执行。
- **0746：** 修复无修改模型往返仍重新格式化 JSON 的问题；当 typed baseline 与当前已知字段一致时直接返回原始 rawJson 文本，并新增精确文本往返测试，未执行。
- **0747：** 修复 ReadConfig Room 列 converter 在校验后重新序列化 JSON、提前丢失原始文本格式的问题；改为直接从原始列文本解码并新增精确往返测试，未执行。
- **0748：** 修复 Book/BookChapter/SearchBook 数组元素经 JsonElement.toString() 规范化的问题，新增原始对象切片扫描与测试，未执行。
- **0749：** 修复 BookSource 数组导入丢失元素原始 JSON 文本的问题，新增原始对象切片与边界测试，未执行。
- **0750：** 修复快照合并无字段补入时仍重写 incoming JSON；递归合并返回变更标记，no-op 保留原文，新增顶层/嵌套精确文本测试，未执行。
- **0751：** 主 BookSource codec 复用共享受限导入器，保留单对象/数组元素原始文本；导出只重建外层数组分隔符，withEnabled no-op 与 engine projection 保留原文，新增 codec 回归测试，未执行。
- **0752：** 修复无类型 Map 数字转换在 Long 边界的 Double 精度越界误判；改用 BigDecimal 精确判断整数与 Long 范围，新增上下界、越界和指数值测试，未执行。
- **0753：** 六类 BookSource Room 规则 converter 增加 transient rawJson；解码保留原文/legacy JSON-string 内文，编码走 lossless，编辑已知规则字段时保留 future 字段；反射过滤 transient rawJson，避免与同名 future wire 字段冲突；新增回归测试，未执行。
- **0754：** 修复同批次重复 bookUrl 的 SearchBook 快照只与数据库旧 raw JSON 合并、未与批次前项合并而丢失 future 字段的问题；按输入顺序合并、最后快照覆盖已知字段并保留前项未知字段，新增 Android Room 回归测试源码，未执行。
- **0755：** 修复 SearchBook typed row 存在但 raw JSON 扩展缺失时仍继续覆盖、可能静默丢失 future 字段的问题；新增身份查询与 fail-closed 保护，并新增 Android Room 回归测试源码，未执行。
- **0756：** 将 raw extension 缺失保护扩展到 Book/Chapter/SearchBook 读取、Book/TOC 更新和 BookSource catalog 读写；缺失扩展时显式失败而非返回不完整对象或静默隐藏 typed row，新增四组 Android Room 回归测试源码，未执行。
- **0757：** 校验四类 raw JSON 扩展内容解码后的身份字段与 Room 行主键一致；空/非法 JSON 或身份错配时 fail-closed，新增 Android Room 回归测试源码，未执行。
- **0758：** BookSource 启用/删除/catalog 读写前校验 typed/raw 全字段投影一致；raw 缺失、身份或已知列分歧时拒绝破坏性操作；旧 AtomicFile 迁移恢复仅剩 .bak 的最后提交版本，新增 Android Room 回归测试源码，未执行。
- **0759：** Book、BookChapter、SearchBook 读写扩展 typed/raw 全部已知列投影一致性校验；BookSource 写入事务内二次校验；新增三类模型已知字段错配及 AtomicFile 损坏输入重试 Android Room 测试源码，未执行。
- **0760：** BookSource setEnabled 的 typed/raw 读取、校验、状态变更和保存并入同一 Room transaction；catalog 双表集合/投影校验读取固定在同一只读事务快照；新增状态切换保留元数据/future 字段、AtomicFile 迁移幂等/重复 sourceId 处理 Android Room 测试源码，未执行。
- **0761：** 修复 INITIAL_GSON 无类型数字转换 Double 回退路径引用未定义局部变量；扩展 `9007199254740993` 整数/整值小数精度测试，未执行。
- **0762：** 修复 SearchBook 同批重复快照前项 rawJson 为空时跳过 Room 旧 raw extension 读取/完整性校验的问题；增加 future 字段保留与重复批次 fail-closed Android Room 测试，未执行。
- **0763：** 对照固定上游 BookType.text=8，补齐 Book、BookChapter、SearchBook、ReadConfig 省略字段默认值契约测试；明确 Kotlin 模型默认值与 SQL 列 default 的区别，未执行。
- **0764：** 新增 Book 安全删除入口；单一 Room transaction 内校验 Book 与全部 Chapter typed/raw 完整性后才允许 FK cascade，新增缺失/错配拒删及正常级联测试源码，未执行。
- **0765：** SearchBook 过期清理前在单一事务内预校验所有待删 typed/raw 快照，缺失/错配时整批 fail-closed；新增 Android Room 测试源码，未执行。
- **0766：** BookSource 删除前校验该来源全部 SearchBook typed/raw 完整性，避免不完整子记录随 FK cascade 静默丢失；新增 Android Room 测试源码，未执行。
- **0767：** 旧书源 pre-Room 备份延后到 JSON/模型验证后，损坏输入不再占用唯一备份槽；新增修复重试测试源码，未执行。
- **0768：** 新增 SQLite 故障注入覆盖迁移 Room 事务回滚、marker 未提交和恢复重试，并校验 SHA-256；未执行。
- **0769：** legacy 迁移已有书源改用 UPDATE 而非 REPLACE，避免 FK 级联删除 SearchBook，并合并两侧 future 字段；新增 Android Room 回归测试源码，未执行。
- **0770：** migration marker 写入前逐条读回校验 BookSource typed/raw 身份与已知字段投影；不一致时事务整体回滚；新增 SQLite trigger 故障注入测试源码，未执行。
- **0771：** Book 不同 bookUrl 命中相同 (name, author) 唯一索引时，REPLACE 前验证旧 TOC typed/raw 身份集合与已知字段投影；缺失/错配 fail-closed，新增 Android Room 测试源码，未执行。
- **0772：** BookSource importJson 对重复 sourceId 按输入顺序合并 future 字段、最后快照覆盖已知字段；新增重复导入 Android Room 测试源码，未执行。
- **0773：** 对照固定上游 INITIAL_GSON，新增 primitive→String、对象→JSON 文本、数值 Int 截断与非数值 Int→null 契约测试源码，未执行。
- **0774：** 新增 omitted/explicit null 差异测试，覆盖 BookSource.enabledCookieJar 缺省 true 与显式 null，以及 Book nullable 字段的原始 wire 文本保留，未执行。
- **0775：** 六类 BookSource rule adapter primitive→String/Int/null 契约测试源码，未执行。
- **0776：** ReadConfig.startDate ISO/旧对象/非法值与导出契约测试源码，未执行。
- **0777：** BookSource 全字段 constructor default matrix 测试源码，未执行。
- **0778：** 增加 pinned BookType bit flags/union mask 与 BookSourceType 常量及回归测试源码，未执行。
- **0779：** 新增 Book/Chapter/SearchBook/ReadConfig 默认值矩阵与 Book runtime ReadConfig fallback 测试，并补齐 pinned `loc_book` / `webDav::` 标识常量；未执行。
- **0780：** 新增四类上游模型/Room entity 持久字段集合反射守卫测试，防止模型字段新增时 mapper/Room 列漏映射；未执行。
- **0781：** 新增六类 BookSource rule 空对象默认值矩阵测试，覆盖 Review.enabled=false 与 Content.maxBatchSize=null；未执行。
- **0782：** 修复 Room typed/raw 比较误把 BookSource 规则/Book ReadConfig 的 transient rawJson 当成业务字段；新增 Android 回归，未执行。
- **0783：** mapper 字段守卫升级为四类模型/Room Entity 双向逐字段值映射断言，未执行。
- **0784：** 新增文件数据库重开后嵌套 ReadConfig/ParagraphAnchor/BookSource rule future 字段持久化测试，未执行。
- **0785–0786：** 六类 Room rule converter legacy JSON-string 原文/编辑保留矩阵与 malformed/wrong-root fail-closed 矩阵；未执行。
- **0787–0788：** ReadConfig Room converter 原始 JSON/嵌套 future 字段编辑保留与 null/wrong-root 输入矩阵；未执行。
- **0789：** Android Room 书源 legacy JSON-string 读取、覆盖更新和导出闭环回归；未执行。
- **0790：** 修正 Book/BookSource typed/raw 比较两侧的嵌套 transient rawJson 归一化；避免模型侧原始文本仍造成误判，未执行回归。
- **0791–0792：** SearchBook 批量写入与 BookSource 批量导入的 SQLite 中途失败故障注入，验证 typed/raw 双表事务回滚；未执行。
- **0793：** BookSource `setEnabled` typed UPDATE 后 raw 扩展写入故障注入，验证双表事务整体回滚；未执行。
- **0794–0795：** 修复六类 Room rule legacy JSON-string 解析错误；新增固定模型契约测试覆盖内层 JSON 解包、原文保留及错误输入 fail-closed；未执行。
- **0796–0797：** 新增 Book 保存和 Book+TOC 替换在 raw 扩展写入失败时的 SQLite 事务回滚测试；未执行。
- **0798：** Map untyped number conversion 恢复固定上游 ceil(Double)/Long 比较语义，增加近整数与指数下溢边界测试；未执行。
- **0799：** 六类 Rule adapter primitive 分派对齐上游：所有 primitive 都经 asString 重解析；增加数值/布尔 primitive 的 source-boundary 失败测试；未执行。
- **0800：** 新父模型无 rawJson 时，递归保留嵌套规则/ReadConfig 的原始快照与 future 字段；新增模型测试；未执行。
- **0801–0802：** 修复 OkHttp 重试循环的 Kotlin 返回类型编译错误；新增 503→200 的真实本地 HTTP 重试回归，未执行。Run #5790 已证实旧代码编译失败，修复后尚未重编译。

详细的当前实现状态和唯一下一步以 `docs/LEGADO-CORE-QUICK-START.md` 为准。测试授权、CI/APK 边界和六阶段顺序以 `AGENTS.md` 为准。

- **0805：** 新增固定上游 BookSource、Book、BookChapter、SearchBook、ReadConfig、ParagraphAnchor 核心投影的 Java 持久字段类型守卫，并核对 ReadConfig.manualReplaceRuleIds 的 List<Long> 泛型元素类型；固定上游源码静态对照完成，测试尚未执行。

- **0806：** 新增新建模型 wire JSON 边界测试：BookSource/Book/Rule/ReadConfig 的 transient rawJson 不得泄漏；ParagraphAnchor 仅输出固定三字段；已知业务字段仍需正常输出。测试源码未执行。


- **0807：** Room 持久化 Book、BookChapter、SearchBook 新增事务快照无损 JSON 导出入口；导出前校验 typed/raw 身份和已知字段投影一致性，异常时 fail-closed。新增 future 字段保留与 raw 扩展缺失拒绝导出的 Android Instrumentation 测试源码，尚未执行。

- **0808：** Book/BookChapter/SearchBook JSON 导入入口补齐；Book 数组批量导入使用单一 Room 事务，Book+TOC 快照沿用原子替换，SearchBook 导入复用批量未知字段合并；新增 future 字段往返、TOC 归属校验和批量失败回滚测试源码，未执行。

- **0809：** 新增 Book+TOC 同事务快照 JSON 导出接口；同一 Room transaction 内校验 Book 与所有 Chapter typed/raw，再输出原生 Book 对象和 Chapter 数组 wire JSON，防止分开导出时跨事务混合快照；补充 future 字段/缺失 Book 回归源码，未执行。
- **0810：** 新增 BookSource/Book/BookChapter/SearchBook 四类完整模型统一事务快照导出；逐表核对 typed/raw 身份集合与已知字段投影，保留 future 字段，任一 raw extension 缺失时 fail-closed；新增 Instrumentation 回归源码，覆盖四类 future 字段和四类缺失扩展拒绝，未执行。
- **0811：** 修复 BookSource raw DAO INNER JOIN 隐藏孤立扩展行；补齐 Book/Chapter/SearchBook 读、导出和目标身份写入的 raw-only orphan 检查；新增 JVM DAO 查询契约与 Android SQLite 故障注入回归源码，未执行。

- **0812：** 修复 BookSource 删除仅遍历 `SearchBook.bySource()` typed 子行、可能漏掉 raw-only orphan 的缺口；删除前全量检查 SearchBook typed/raw 身份集合及已知字段投影，并扩展 Android SQLite 故障注入回归验证拒删与原数据保留；测试尚未执行。

- **0813：** Book `deleteBook` 与 BookSource `remove` 在 typed 父行缺失时不再无条件返回 false；检查 raw-only 扩展/关联章节，损坏记录触发 fail-closed。扩展 Android 故障注入测试源码，未执行。

- **0814：** 书源覆盖导入执行 Room REPLACE 前，增加 SearchBook typed/raw 全量身份集合与已知字段投影校验，阻止损坏快照在父行级联时被静默丢弃；扩展 Android Instrumentation 回归源码，未执行。

- **0815：** BookSource 删除改为按当前来源精确校验 SearchBook typed/raw cascade 子集，同时识别当前来源 raw-only orphan；新增跨来源隔离与删除保留回归源码，未执行。

- **0816：** BookSource 缺失 typed/raw 父记录时，额外检查仍指向该来源的 SearchBook typed/raw 子记录；存在孤儿子记录时拒绝把删除视为幂等 no-op。新增回归源码，未执行。

- **0817：** BookSource 覆盖导入/REPLACE 的 SearchBook 完整性门禁按实际覆盖 sourceId 范围执行，避免无关来源 orphan 阻断；新增回归源码，未执行。

- **0818：** BookSource typed/raw 孤立身份双向 fail-closed，覆盖正常导入与 AtomicFile migration；新增 raw-only migration 故障注入测试，并强化真实 FK cascade 的来源隔离回归源码，未执行。

- **0819：** 新增 BookSource 父记录前，按新来源批次一次性检查是否存在孤儿 SearchBook typed/raw 子记录；普通导入与 legacy migration 均拒绝隐式重新挂接。新增两项 Android FK bypass 回归源码，未执行。

- **0820：** 换源替换前核对显式 previousBookUrl 的 Book typed/raw identity 双向一致；raw-only/typed-only 旧身份 fail-closed，新增 FK bypass 测试源码，未执行。
- **0821：** 新建 Book 父行前拒绝隐式接管 orphan Chapter typed/raw rows，覆盖 metadata-only save 和完整快照替换；新增 Android 故障注入源码，未执行。
- **0822：** SearchBook 过期清理前改为校验全量 typed/raw 身份集合与已知字段投影，避免 raw-only orphan 因缺少 typed `time` 字段而逃过 `olderThan()` 筛选；新增 FK bypass Android Instrumentation 回归源码，未执行。
- **0823：** AtomicFile legacy migration 重复 sourceId 改为按输入顺序递归合并 unknown fields，最后快照覆盖已知字段；扩展迁移回归断言，未执行。


- **0824：** 完整快照导出新增 Chapter→Book 与 SearchBook→BookSource 父项存在性校验；FK 关闭注入孤儿子记录的 Android Instrumentation 回归源码已补，未执行。

- **0825：** 将父子引用 fail-closed 扩展到单书目录/单来源搜索结果的读取与导出；回归断言合并进 0824 的 Instrumentation 方法，未执行。

- **0826：** `replaceBookAndChapters(previousBookUrl)` 在旧父 Book 缺失时新增孤儿 Chapter typed/raw 阻断，防止换源接管损坏 TOC；复用既有 Instrumentation 方法扩展断言，未执行。

- **0827：** 对照固定上游实体行为，修复 Book/BookChapter/SearchBook 的 equals/hashCode 身份键（`bookUrl` / `url` / `bookUrl`），并补齐 SearchBook `Comparable` 的 `originOrder` 降序语义；新增契约测试源码，未执行。


- **0833：** 对照 pinned 上游四个实体构造器与本地投影，BookSource/Book/BookChapter/SearchBook 的 33/34/17/18 个持久字段名集合一致；KSP schemaLocation 与 Room exportSchema 已配置，但没有 `app/schemas` 实际生成文件。仅静态核对，未运行测试/CI。

- **0834：** 重新审查第一阶段模型/Room 源码与现有测试覆盖，确认当前主要阻塞是尚未执行的模型/Room 测试和缺失的实际 KSP schema export 产物；校正 Quick Start 中过时的下一步。Badcat 旧 preferences owner 仍未迁移，原版 hhmss.db 继续只读。仅静态审查/文档修正，未执行测试或 CI。


- **0846（Run #30 失败分析与修复）：** 专用 Stage 1 Run #30 实际运行 Android Room Instrumentation 65 项，64 通过、1 失败、0 跳过；失败测试 nestedTransientRawJsonDoesNotBreakRoomValidationAndParentSnapshotsStayLossless，断言位于 LegadoCoreRoomPersistenceTest.kt:2068。根因是 incomingWire 缺失时无条件保留 Room 旧 ReadConfig，覆盖了非 null 的类型化编辑。提交 8b4d32b 修正：无 wire 快照时仅当输入 ReadConfig 为 null 才保留旧值；有 wire 快照时仍对缺省/null 字段保留本地状态。集成/JVM、Rhino 校验、KSP/schema export、Instrumentation 编译均成功；修复后的专用验证待检查。第一阶段仍 PARTIAL / NOT VERIFIED。

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlResolver.kt`、`integration-contract/src/main/kotlin/app/badcat/engine/SourceRequestFactory.kt`、`integration-contract/src/main/kotlin/app/badcat/engine/SourceHttpGateway.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 21｜全局登记 1106

**原始标题：** SourceRequestFactory URL canonicalization / TOC URL parity

## 1106 — SourceRequestFactory URL canonicalization / TOC URL parity

- Normalize ordinary prepared URLs with the already-validated OkHttp HttpUrl.toString(), matching upstream Request.Builder for uppercase schemes and extra authority slashes. Preserve raw URL text when it contains legacy %uXXXX escapes so the later OkHttp request builder retains the pinned escape-charset path.
- Fixed upstream NetworkUtils.getAbsoluteURL uses java.net.URL(base, relativePath), preserving absolute credential-bearing URLs, returning empty for javascript:, retaining data:, and resolving relative/protocol-relative links. Correct the TOC next-page credential test to preserve user-info and remove stale credential-free error wording.
- Added/updated focused regression source. No Gradle/tests/CI/APK run.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`integration-contract/src/main/kotlin/app/badcat/engine/SourceRequestFactory.kt`、`integration-contract/src/main/kotlin/app/badcat/engine/WebUrlResolver.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 22｜全局登记 1107

**原始标题：** SourceRule href/src raw attribute / TOC URL wording / binary redirect metadata

## 1107 — SourceRule href/src raw attribute / TOC URL wording / binary redirect metadata

- Fixed a remaining 1105 edge: upstream getResultLast() reads href/src suffixes as raw attributes for default SourceRule and explicit @CSS:; it does not resolve them with JSoup absUrl. SourceRule semantics now normalize HREF/SRC suffixes to ATTRIBUTE while non-SourceRule CSS URL resolution remains unchanged.
- Removed stale TOC error wording that incorrectly required credential-free HTTP(S); added a credential-bearing chapter URL regression alongside the existing next-page case.
- Added a type-response redirect regression: bytes are hex-encoded, but synthetic StrResponse metadata retains the original AnalyzeUrl URL rather than the redirect target, with 200/OK and no response headers/contentType.
- Focused regression source added; no Gradle/tests/CI/APK run. DNS mapped IPv6 remains deferred; HTTP redirect Cookie header/proxy CONNECT/decompression cancellation remain unverified.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`integration-contract/src/main/kotlin/app/badcat/engine/LegadoSourceRuleParser.kt`、`integration-contract/src/main/kotlin/app/badcat/engine/SourceRequestFactory.kt`、`integration-contract/src/main/kotlin/app/badcat/engine/SourceTocService.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 23｜全局登记 1108

**原始标题：** WebUrlResolver non-HTTP scheme canonicalization

## 1108 — WebUrlResolver non-HTTP scheme canonicalization

- Fixed upstream NetworkUtils.getAbsoluteURL(URL, relativePath) returns HTTP(S) absolute URLs and Base64 data URLs early, but resolves other schemes through java.net.URL(baseURL, relativePath). Local WebUrlResolver had an extra URL(relativePath) success shortcut, preserving file:///etc/passwd instead of upstream file:/etc/passwd.
- Removed the generic absolute-URL shortcut; retain the upstream HTTP(S), Base64 data URL and javascript branches, and resolve all other schemes against the base URL. Updated the file URL regression.
- No Gradle/tests/CI/APK run.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`integration-contract/src/main/kotlin/app/badcat/engine/WebUrlResolver.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 24｜全局登记 1109

**原始标题：** AnalyzeUrl UrlOption Gson typed-field and duplicate-field parity

## 1109 — AnalyzeUrl UrlOption Gson typed-field and duplicate-field parity

- Pinned Gson 2.14 reads nullable `retry:Int?` through the boxed Integer adapter and `JsonReader.nextInt()`: numeric strings and exact integral decimal/exponent values are accepted; fractions, overflow and incompatible types reject the entire UrlOption object. String fields use the app's `StringJsonDeserializer`: primitives use `asString`, null remains null, and objects/arrays become compact JSON text. Long fields retain the default typed Long adapter.
- Local resolver validates boxed retry/Long fields, preserves StringJsonDeserializer coercion (primitive asString; object/array compact JSON), and streams typed numeric fields in original JSON order so an invalid earlier retry/Long duplicate cannot be hidden by a later value. The dnsIp/resolveIp alias still takes the last occurrence.
- Added regression sources for numeric-string retry, integral decimals, invalid fractional/overflow values, StringJsonDeserializer primitive/object/array coercion and invalid earlier retry duplicate fields. No Gradle/tests/CI/APK run.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 25｜全局登记 1110

**原始标题：** AnalyzeByJSoup ElementsSingle index whitespace and integer parsing

## 1110 — AnalyzeByJSoup ElementsSingle index whitespace and integer parsing

- Pinned `ElementsSingle.findIndexSet()` trims only ASCII characters `<= ' '` at the rule edges and skips only literal spaces during index scanning. NBSP/internal tabs are not whitespace here; `+1` is not an index token; numeric overflow throws through `String.toInt()`.
- Local `LegadoElementIndex` now uses ASCII-only trimming/space handling, rejects plus-sign and Unicode-whitespace pseudo-indexes, preserves overflow exceptions, and accepts ASCII spaces before bracket exclusion markers. SourceRule collection no longer Unicode-trims the whole rule before `ElementsSingle`; `CssRuleEvaluator.selectLegadoStep` also uses ASCII-only trimming.
- Added regression sources for NBSP, tabs, plus sign, overflow, ordinary spaces and bracket exclusion marker spacing. No Gradle/tests/CI/APK run.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeByJSoup.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 26｜全局登记 1111

**原始标题：** AnalyzeUrl UrlOption Long Gson nextLong boundary parity

## 1111 — AnalyzeUrl UrlOption Long Gson nextLong boundary parity

- Pinned nullable `serverID:Long?` / `webViewDelayTime:Long?` use Gson's default Long adapter: try `Long.parseLong`, then `Double.parseDouble`, cast to Long and require the Double round-trip to compare equal. This accepts some boundary values that `BigDecimal.longValueExact()` rejects; non-integral fractions still fail the whole UrlOption object.
- Local `longValue` now mirrors `JsonReader.nextLong()` conversion and retains strict typed-field/duplicate validation.
- Added regression source for numeric strings, integral decimals, overflow-boundary behavior and fractional rejection. No Gradle/tests/CI/APK run.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 27｜全局登记 1112

**原始标题：** AnalyzeUrl UrlOption Any LONG_OR_DOUBLE finite-number parity

## 1112 — AnalyzeUrl UrlOption Any LONG_OR_DOUBLE finite-number parity

- Pinned `INITIAL_GSON` configures `ToNumberPolicy.LONG_OR_DOUBLE` for `Any?` values. Direct object-adapter numbers beyond Long become Double; non-finite Double values are rejected by the non-lenient reader, invalidating the whole UrlOption object.
- Local resolver recursively validates finite numbers in direct `headers`, `body`, `webView`, `timeout` and `followRedirects` Any fields, and replays every duplicate Any occurrence so an invalid earlier value cannot be hidden by a later one. JSON-string headers remain on the separate `MapDeserializerDoubleAsIntFix` path and retain its coercion behavior.
- Added regression source for `1e309` in each Any field. No Gradle/tests/CI/APK run.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 28｜全局登记 1116

**原始标题：** Close active response during cancellable decompression read (validation pending)

## 1116 — Close active response during cancellable decompression read (validation pending)

- `awaitResponseWithRetry` now retains the active `Response` while consuming its body. Cancellation cancels the OkHttp `Call` and explicitly closes the active response, with a second active-state check covering the race where cancellation occurs as `onResponse` begins.
- Reuses the existing `cancellationDuringTransparentGzipReadClosesDecompressorAndResponseBody` regression. This is a source-only repair; no Gradle/test/CI run has verified it. The authenticated HTTP proxy CONNECT failure remains open. The four historical XPath failures are explained as test-contract mismatches; current-main tests remain unverified.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`integration-contract/src/main/kotlin/app/badcat/engine/OkHttpSourceRequestClient.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 29｜全局登记 1123

**原始标题：** CSS SourceDocument collection entrypoint uses upstream XML/HTML parser (validation pending)

## 1123 — CSS SourceDocument collection entrypoint uses upstream XML/HTML parser (validation pending)

- `CssRuleEvaluator.evaluateElementNodes(SourceDocument)` now routes through `parsePayloadRoot(document.body)` rather than default `Jsoup.parse(body, url)`. This matches pinned `AnalyzeByJSoup.parse(Any)` for XML prolog detection and ordinary HTML's pinned self-closing TagSet; it also avoids injecting a base URI absent in the upstream parser.
- Extended the XML regression to assert case-sensitive `<Catalog><Book>` tag names through both scalar and collection entrypoints. Source/test change only; no Gradle/tests/CI/APK run.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/analyzeRule/SourceHtmlParser.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 30｜全局登记 1124

**原始标题：** AnalyzeUrl Android Base64.DEFAULT explicit padding parity correction (validation pending)

## 1124 — AnalyzeUrl Android Base64.DEFAULT explicit padding parity correction (validation pending)

- `LegadoBase64DataUri.decode()` previously accepted two explicit `=` characters after a complete four-symbol tuple (for example `AAAA==`) because the local remainder check allowed remainder 0 with paddingCount 2. Pinned Android `Base64.DEFAULT` decoder rejects `=` in state 0 after a complete tuple; two padding characters are valid only after a two-symbol tail.
- Restricted the accepted two-padding case to remainder 2 and added `AAAA==` / `YWJj==` regressions. Source/test commits `b30f14d` / `f34f8e0`. No Gradle/tests/CI/APK run.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/EncoderUtils.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 31｜全局登记 1125

**原始标题：** AnalyzeUrl data URI regex whole-string matching (validation pending)

## 1125 — AnalyzeUrl data URI regex whole-string matching (validation pending)

- Pinned `StringExtensions.isBase64()` uses `AppPattern.dataUriRegex.matches()`; local `LegadoBase64DataUri.isBase64()` used `find()`, which could accept a matching prefix before a newline and trailing content. Changed to whole-input `matches()` and added a newline-suffix regression. Payload bytes are still not prevalidated, matching upstream. Source/test commits `8beca9f` / `78881d9`. No Gradle/tests/CI/APK run.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlResolver.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 32｜全局登记 1127

**原始标题：** Correct AnalyzeUrl data URI predicate to the actual upstream call chain (validation pending)

## 1127 — Correct AnalyzeUrl data URI predicate to the actual upstream call chain (validation pending)

- Pinned `AnalyzeUrl.getByteArrayIfDataUri()` checks `urlNoQuery.startsWith("data:")` then uses `AppPattern.dataUriRegex.find()`. `StringExtensions.isDataUrl().matches()` is a separate helper and is not this execution path. Reverted the 1125 whole-input `matches()` change; `isBase64()` again checks `find(...) != null`. The real-LF regression now asserts upstream prefix capture. Source/test commits `1e2ead5` / `4dec659`, test-name clarification `93fb918`; no Gradle/tests/CI/APK run.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlResolver.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 33｜全局登记 1128

**原始标题：** Preserve Android Base64.DEFAULT padding positions (validation pending)

## 1128 — Preserve Android Base64.DEFAULT padding positions (validation pending)

- Rechecked the Android Open Source Project Base64 decoder state machine. It processes the original input stream: '=' is valid only after two or three alphabet symbols in the current tuple; after padding, only non-alphabet bytes may be skipped. The previous local implementation filtered first and then counted '=' characters, losing their original positions and accepting malformed forms such as `Y=Q=` and `=YQ=`.
- Replaced filter-then-count with a stateful scan that preserves the Android DEFAULT decoder's padding-position rules, then delegates decoded output to the JVM Base64 decoder. Added regressions for misplaced padding, data after terminal padding, incomplete padding, and ignored non-alphabet bytes after terminal padding.
- Source commit `517ddec`; test commit `6c2946a`. No Gradle/tests/CI/APK run; current-main first-layer validation remains pending.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/EncoderUtils.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 34｜全局登记 1132

**原始标题：** Preserve nullable AnalyzeUrl page and result bindings

## 1132 — Preserve nullable AnalyzeUrl page and result bindings

- Pinned `AnalyzeUrl.page` is nullable and defaults to null; `evalJS(jsStr, result = null)` preserves null page/result values. The `{{...}}` path does not pass a result argument; other URL JS forms pass the current URL or response body. Local code previously defaulted page to 1, stringified it, and used an empty result for `{{...}}`.
- Added typed runtime bindings; Rhino now retains Int/null page and null/string result, gateway phases pass nullable page, and unsupported hosts fail closed when they cannot represent null. Regression sources cover all URL script entry points and actual Rhino null/numeric values. Key commits `e1d99967`, `5b5351cb`, `dad98125`, `f9e8ad63`, `03efba39`; no Gradle/tests/CI/APK run; first-layer validation remains pending.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 35｜全局登记 1133

**原始标题：** Preserve nullable AnalyzeUrl key

## 1133 — Preserve nullable AnalyzeUrl key

- Pinned `AnalyzeUrl.key` and `page` default to null. Book-detail, TOC pagination, and chapter-content call sites do not pass either value; the local gateway previously substituted empty key, book name, and pagination counters.
- Gateway, URL script/template interfaces, and Rhino typed bindings now preserve null. TOC/chapter HTTP requests no longer inject book name or page count into AnalyzeUrl; parser-owned page/book-name context remains unchanged. Non-Rhino hosts that cannot represent null fail closed. Added detail, TOC, chapter URL and Rhino null-binding regressions. Key commits `9e56cb80`, `9f9a631a`, `eeadc570`, `29e6fee9`, `62ab4389`, `ed9e26cd`, `f71edfb1`, `76d8c969`, `0caf715e`; no Gradle/tests/CI/APK run; first-layer validation remains pending.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 36｜全局登记 1134

**原始标题：** AnalyzeUrl source-keyed concurrency rate limiter（审计摘要；原始标题未恢复）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：实现 SourceRequestRateLimiter/LegadoConcurrentRateLimiter，覆盖源级配额、窗口更新、取消、普通文本与二进制请求限流差异；batch reservation、nested AnalyzeUrl admission、blocking path、java.ajaxAll/BaseSource ABI 仍未闭合。
- 源码/测试/CI/验收状态：回归源码已添加但未执行；未见 Gradle/CI/验收记录。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 37｜全局登记 1135

**原始标题：** Match AnalyzeUrl limiter admission for request-setup failures

## 1135 — Match AnalyzeUrl limiter admission for request-setup failures

- Pinned ordinary text requests enter the limiter before request construction; type HTTP requests enter `getResponseAwait()`'s limiter regardless of `skipRateLimit`. AnalyzeUrl parameter-encoding errors occur during initialization and fail before the limiter.
- Gateway setup failures now consume a source slot according to the type/skip rules; only matching type Base64 Data URIs bypass. Non-matching type Data URIs and type-null Data URIs follow the limiter path. Focused regressions cover invalid headers, Data URI match/fallthrough, skip behavior and unsupported charset. Source/test commits `12051636`, `17bd8daa`, `92631470`; no Gradle/tests/CI/APK run; first-layer validation remains pending.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`integration-contract/src/main/kotlin/app/badcat/engine/SourceHttpGateway.kt`、`integration-contract/src/main/kotlin/app/badcat/engine/LegadoConcurrentRateLimiter.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 38｜全局登记 1136

**原始标题：** Preserve null for empty XPath SourceRule stages

## 1136 — Preserve null for empty XPath SourceRule stages

- Pinned `AnalyzeByXPath.getElements("")` returns null. The local `getElement` dispatcher now returns null for an empty XPath SourceRule; collection execution preserves a null intermediate and skips subsequent selector/JS stages while still preparing each later stage and applying `@put` first. Lower-level XPath node queries and `getStringList` empty-list semantics remain unchanged.
- Added focused `getElement` and collection regressions. Both 1136 regressions passed in Stage 1 Run #461; the full 1153-test suite still had 36 failures. Run #462 repeated the suite after the compile fix and had 25 failures; 1137–1139 follow-up validation is pending.

> 本文件只负责第三类范围、当前状态和任务入口。历史 CI 的用途与简要范围见 [03-LEGADO-CI-SUMMARY.md](03-LEGADO-CI-SUMMARY.md)；不再维护逐条 CI 历史分册。

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`integration-contract/src/main/kotlin/app/badcat/engine/XPathRuleEvaluator.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 39｜全局登记 1137

**原始标题：** Restore SourceRule.putMap HashMap iteration semantics

## 1137 — Restore SourceRule.putMap HashMap iteration semantics

- Pinned `AnalyzeRule.SourceRule.putMap` is `HashMap<String, String>`. Local `parsePutValues()` used `mapValues()`, which materializes insertion-ordered `LinkedHashMap` and changes observable `@put` evaluation order. Convert the parsed entries to `HashMap` before storing.
- Repaired 0981's earlier audit claim: the intended behavior was documented, but the current parser still retained JSON insertion order. Convert parsed entries to HashMap. The original test fixture placed `@js:` inside the `@put` JSON value, causing SourceRule segmentation before map evaluation; it is now rewritten to record nested-rule visitation order directly. Run #462 still had 25/1153 failures; validation pending. Also corrected tests whose expected values contradicted pinned upstream null key/page defaults, search page=1, Java URL query-only resolution, user-info preservation and Android Base64 decoder padding.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`integration-contract/src/main/kotlin/app/badcat/engine/LegadoPutRule.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 40｜全局登记 1138

**原始标题：** Preserve native JSON object for BookInfo init

## 1138 — Preserve native JSON object for BookInfo init

- Pinned `BookInfo` initialization calls `AnalyzeRule.getElement(init)`, which returns the selected JSON object. The local `CssBookInfoParser` called the string-list evaluator instead, losing object semantics before subsequent field rules and `@put`. Use the JSON object adapter and serialize the selected object as valid JSON for the string-backed document.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/webBook/BookInfo.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 41｜全局登记 1139

**原始标题：** Reject dynamic SourceRule in static resolver

## 1139 — Reject dynamic SourceRule in static resolver

- `resolveSourceRule()` previously passed only the already-stripped rule expression to the static leaf resolver, losing `putValues`, dynamic parts and replacement-suffix metadata. It could therefore accept `@put`, `@get`, embedded JS and replacement rules while silently misrouting them as static selectors. Check `isStaticSourceRule(parsed)` before resolving. The full context-aware AnalyzeRule path remains responsible for dynamic execution.

- 当前 main 源码复核（HEAD `f0c92d954180e561b828eb44710f66bb97cb7312`）：仍存在并承载本条实现的文件：`integration-contract/src/main/kotlin/app/badcat/engine/LegadoSourceRulePreparer.kt`。
- 当前状态：历史记录为已实现/源代码已写入；本次仅静态核对文件存在，未执行测试、编译、CI 或 APK 验证。固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 42｜全局登记 1144

**原始标题：** BaseSource login-header CookieStore side effects（审计章节标题；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：putLoginHeader/removeLoginHeader 的 CookieStore replace/remove side effects 接线。
- 源码/测试/CI/验收状态：实现已添加但未验证；审计明确 1144–1146 未运行 Gradle compile/test/CI。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 43｜全局登记 1145

**原始标题：** Evaluate dynamic BaseSource.header on ordinary gateway requests（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：普通 gateway 请求在 Rhino owning thread 评估动态 BaseSource.header。
- 源码/测试/CI/验收状态：审计说明相关回归未验证；未见独立 CI/验收。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 44｜全局登记 1146

**原始标题：** Wire login-header CookieStore callbacks into all runtime call sites（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：为 source-catalog 与 Login UI v2 Activity runtimes 接入 CookieJar read/remove/set/replace callbacks；无 CookieStore host 时 fail closed。
- 源码/测试/CI/验收状态：实现已添加；审计明确 1144–1146 未运行 Gradle compile/test/CI。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 45｜全局登记 1147

**原始标题：** Add upstream result/book/chapter default evalJS bindings（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：恢复 upstream result/book/chapter 默认 evalJS bindings。
- 源码/测试/CI/验收状态：相关回归未验证；未见独立 CI/验收。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 46｜全局登记 1148

**原始标题：** Use NativeJSON.stringify for Scriptable normalization（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：Rhino Scriptable normalization 使用 NativeJSON.stringify。
- 源码/测试/CI/验收状态：相关回归未验证；未见独立 CI/验收。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 47｜全局登记 1149

**原始标题：** Restore login-header JSON persistence and Unit return semantics（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：恢复登录头原始 JSON 持久化及 Unit 返回语义。
- 源码/测试/CI/验收状态：相关回归未验证；未见独立 CI/验收。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 48｜全局登记 1150

**原始标题：** Restore nullable login-header getters and StringJsonDeserializer semantics（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：恢复 nullable getters 与 StringJsonDeserializer value semantics。
- 源码/测试/CI/验收状态：相关回归未验证；未见独立 CI/验收。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 49｜全局登记 1151

**原始标题：** Fail closed for missing public cookie-removal host（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：公共 extension 缺少 CookieStore host 时默认 cookie remover fail closed。
- 源码/测试/CI/验收状态：相关回归未验证；未见独立 CI/验收。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 50｜全局登记 1161

**原始标题：** Migrate legacy BaseSource login metadata/defaults/login（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：包含 Android-ID AES/ECB/PKCS5 兼容持久化、明文迁移、legacy RowUi defaults、button exclusion、Login UI v2 空 map 与 per-source re-entry guard。
- 源码/测试/CI/验收状态：cipher vector/runtime fixtures 已编写但未执行；完整 typed UI callback lifecycle 未证明。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 51｜全局登记 1162

**原始标题：** Migrate Login UI v2 state/action and active-context evalJS（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：增加 evalLoginUiV2/evalLoginActionV2 与 active-context evalJS。
- 源码/测试/CI/验收状态：Book/BookChapter 仍为 opaque host values；完整 UI callback lifecycle 未证明；未见执行证据。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 52｜全局登记 1163

**原始标题：** Wire source refresh/concurrency lifecycle methods（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：putConcurrent 接入共享 Legado limiter；refreshExplore 经 per-source host capability；刷新 jsLib scope 保留 source data。
- 源码/测试/CI/验收状态：未见独立测试执行/CI/验收证据。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 53｜全局登记 1164

**原始标题：** Load and cache remote jsLib maps through sourceGet（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：按 map 顺序通过 sourceGet 拉取绝对 URL 值，按 URL-MD5 缓存；refreshJSLib 删除远程缓存。
- 源码/测试/CI/验收状态：未见独立测试执行/CI/验收证据。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 54｜全局登记 1165

**原始标题：** Port pinned SourceLock singleFlight/lock/tick semantics（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：移植 per-source single-flight、可重入 lock、bounded counter，最大等待 300 秒、引用计数锁项与 4096-entry LRU counters。
- 源码/测试/CI/验收状态：runtime/ABI 回归已编写但未执行。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 55｜全局登记 1166

**原始标题：** Port pinned Chinese chapter-number converter（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：移植 toNumChapter，覆盖全角归一化与中文数字转换。
- 源码/测试/CI/验收状态：runtime/ABI 回归已编写但未执行。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 56｜全局登记 1301

**原始标题：** Match non-null JsExtensions helper parameters

固定上游 JsExtensions.ajax(url: Any) 与 htmlFormat(String[, String]) 使用非空 Kotlin 参数；本地 bridge 此前接受 null，并把 null ajax URL 转成字符串或把 null HTML 当空串处理。现收窄为固定上游非空参数合同，保留有效输入的既有行为；新增反射回归确认 null 调用触发 Kotlin 参数检查。未运行 Gradle/App tests、CI 或 APK。

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/JsExtensions.kt`、`app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 57｜全局登记 1302

**原始标题：** Extract the pinned model-only foundation into a no-app-dependency module

创建 Android library :legado-model-runtime，按原包名迁入 AppPattern、BookSourceType、BookType、PageAnim、六类 BookSource rule models、RowUi/FlexChildStyle、LoginUiV2、NoStackTraceException/RegexTimeoutException 与 GsonExtensions；:app 改为依赖该模块。模块只依赖 AndroidX annotation/Room、Flexbox 与 Gson，不反向依赖 :app；保留现有 Room projection entities 为唯一 table owners。此项只建立模型模块边界，不宣称 BaseSource/BookSource/Book/BookChapter、BatchContentContext 或 JsSourceEngine 已迁入/实现。未运行 Gradle/KSP/App tests、CI 或 APK。

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/constant/BookType.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 58｜全局登记 1303

**原始标题：** Move BaseBook and rule-variable contract behind a model host interface

将 RuleDataInterface、BaseBook 与 splitNotBlank 按原包名迁入 :legado-model-runtime；新增无 app 依赖的 RuleBigDataStore/Provider host contract。app 的 RuleBigDataHelp 实现该接口，并在 install(context) 时注册；BaseBook 不再直接 import app 帮助类。保留原 10,000 字符阈值、变量 map/JSON 同步与文件路径实现。现有 Android 回归源码继续覆盖 BaseBook 大变量读写/删除，但未运行。BaseSource、Book/BookChapter/BookSource 与 BatchContentContext 仍未迁入；未运行 Gradle/KSP/App tests、CI 或 APK。

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/data/entities/BaseBook.kt`、`legado-model-runtime/src/main/java/io/legado/app/modelruntime/host/RuleBigDataStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 59｜全局登记 1304

**原始标题：** Move pinned StrResponse into the model/runtime module

将固定上游 io.legado.app.help.http.StrResponse 按原包名迁入 :legado-model-runtime；新增 OkHttp 5.4.0 API 依赖以保留 raw Response、Headers、ResponseBody 与 constructors 的真实类型。app 的 RhinoStrResponseAdapter 继续通过原包名使用该类，JVM 可见类型不变，模块不依赖 :app。此项为后续 JsExtensions 接口和真实 BaseSource 模型闭合 StrResponse 类型依赖；未运行 Gradle/App tests、CI 或 APK。

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/help/http/StrResponse.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 60｜全局登记 1305

**原始标题：** Move pinned QueryTTF font model into model/runtime

将固定上游 Java QueryTTF 字体解析模型按原包名迁入 :legado-model-runtime。该类仅依赖 AndroidX Keep 与 Java 标准库，无 app service 依赖；app 侧 JsExtensions bridge 继续通过原包名访问，JVM 类型保持一致。未运行 Gradle/Java compile/App tests、CI 或 APK。

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/model/analyzeRule/QueryTTF.java`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 61｜全局登记 1306

**原始标题：** Move JsEncodeUtils and crypto helper types into model/runtime

将固定上游 JsEncodeUtils 接口、MD5Utils、AsymmetricCrypto、Sign 与 SymmetricCryptoAndroid 迁入 :legado-model-runtime；新增 Hutool Crypto 5.8.22 API 依赖。RhinoSafeSourceJavaExtensions 现直接实现 JsEncodeUtils，27 个方法名/30 个 overload 均按上游接口声明 override；bridge 的有效实现保留在 app composition layer，接口和返回 crypto types 不依赖 :app。未运行 Gradle/compile/App tests、CI 或 APK。

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/help/JsEncodeUtils.kt`、`legado-model-runtime/src/main/java/io/legado/app/help/crypto/SymmetricCryptoAndroid.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 62｜全局登记 1307

**原始标题：** Move pinned JsURL wrapper into model/runtime

将固定上游 io.legado.app.utils.JsURL 按原包名迁入 :legado-model-runtime。该类型只依赖 AndroidX Keep 与 Java URL/URLDecoder；app 的 Rhino Java helper 继续使用原 JVM 类型，模块无 app 依赖。未运行 Gradle/compile/App tests、CI 或 APK。

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/utils/JsURL.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 63｜全局登记 1314

**原始标题：** Expose the existing domain CookieStore through the pinned app-runtime package

- Added the upstream-package `io.legado.app.help.http.CookieStore` service facade and a narrow backend contract. It delegates persistence/session behavior to the existing `SharedPreferencesSourceCookieJar`; the jar installs itself as the active backend when constructed by the reading, catalog, or login runtime.
- The facade exposes the upstream-used set/replace/get/getKey/remove, cookie string↔map conversion, WebView cookie setter, and persistent clear operations. Nullable setCookie input becomes an empty replacement, matching the pinned upstream implementation. The backend remains the existing domain-scoped preference store; no Room entity/table or second cookie owner is introduced.
- Added JVM regression source for facade delegation, merge/overwrite behavior, malformed pairs, values containing '=' and nullable replacement. This is source-only until executed.
- Scope is deliberately limited to the CookieStore dependency family. It does not complete JsExtensions/BaseSource, WebView login lifecycle, CacheManager facade, CookieStore's complete session/WebView lifecycle parity, or the full service closure.
- No Gradle compile/test, CI, APK, server, or original APK/data access was performed. Do not treat this record as a validation pass.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/http/CookieStore.kt`、`app/src/main/java/app/badcat/client/runtime/SharedPreferencesSourceCookieJar.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 64｜全局登记 1315

**原始标题：** Close CookieStore facade visibility and domain-key fixture defects

- Post-change review found the backend interface was internal while implemented by a public app cookie-jar class, which would violate Kotlin public-supertype visibility. Promoted the narrow backend contract to public visibility; its installer remains internal.
- Corrected the facade JVM fixture to key fake persistent/session data by the same URL→registrable-domain mapping used by the real jar, so URLs on the same site share one cookie bucket in the test.
- Source-level correction only. Gradle compilation and tests remain unexecuted; no CI/workflow/APK/server action.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/http/CookieStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 65｜全局登记 1316

**原始标题：** Add the pinned CacheManager app-runtime service facade

- Added `io.legado.app.help.CacheManager` and a narrow backend contract for upstream public cache operations: memory operations, typed reads, persistent reads/writes, byte arrays, file cache and deletion.
- The existing `RhinoSourceCacheExtensions` now implements this contract and is installed as the active facade backend when the runtime prepares the cache binding. It remains backed by existing app-global key/value and ACache stores; no duplicate cache database/storage owner is introduced.
- Added JVM regression source for typed/memory/file facade delegation and TTL argument propagation. This source is not yet executed.
- This does not port upstream CacheManager's appDb/ACache implementation, QueryTTF side cache, or all app lifecycle/clear-source semantics; those remain separate dependencies.
- Static source wiring only; no Gradle compilation/tests, CI, APK, server, or original APK/data access.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/CacheManager.kt`、`app/src/main/java/app/badcat/client/runtime/RhinoSourceCacheExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 66｜全局登记 1317

**原始标题：** Preserve Kotlin/JVM overloads on the CacheManager adapter

- Static post-change review found that implementing an interface cannot redeclare default parameter values in override methods, and the two-argument disk-read overload also needed an explicit override.
- Removed inherited defaults from the override declarations, added explicit two-argument convenience overloads for `put` and `putFile`, and marked `get(key, onlyDisk)` as the interface override. This preserves the Kotlin call shape while avoiding illegal override defaults.
- Static source correction only; no Gradle compile/test or CI.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/CacheManager.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 67｜全局登记 1318

**原始标题：** Correct CacheManager adapter override signatures

- Final static signature review corrected the implementation declarations: interface overrides now omit inherited default argument values, `get(key, onlyDisk)` is explicitly overridden, and two-argument `put`/`putFile` convenience methods preserve the existing Kotlin/JVM call shape.
- This is a source correction to 1316/1317. No Gradle compile or tests have run; treat the facade as unverified.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/CacheManager.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 68｜全局登记 1319

**原始标题：** Complete the small CookieManager/AppCacheManager dependencies

- Added the exact upstream `CookieManager.cookieJarHeader` marker constant used by `JsExtensions` request-header construction.
- Added `io.legado.app.help.AppCacheManager` with the pinned four-entry QueryTTF cache and source-variable memory cleanup. `RhinoSourceFontExtensions` now uses that one process-global QueryTTF cache instead of maintaining a parallel private cache.
- Extended the existing CacheManager facade/backend with source-variable memory cleanup; the existing access-ordered LRU remains the sole memory-cache owner.
- Added no second Room owner or persistent cache. JVM regression source is updated but unexecuted; no Gradle/test/CI/APK/server validation.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/AppCacheManager.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 69｜全局登记 1321

**原始标题：** Restore CookieStore keep and WebView error-handling contracts

- Static comparison with pinned upstream `CookieStore` found the fixed-package facade lacked the upstream `@Keep` retention annotation, and `setWebCookie()` did not contain the upstream exception boundary.
- Added `@Keep`/unused suppression to the fixed-package CookieStore object and wrapped WebView CookieManager setup in the same catch-and-log behavior as upstream. Cookie domain/session storage remains backed by the existing app-owned SharedPreferences jar; no duplicate Room owner is introduced.
- Source-only parity correction. No Gradle compilation, JVM/instrumentation tests, CI, APK, server, or original APK/data access was performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/http/CookieStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 70｜全局登记 1322

**原始标题：** Correct duplicate cache overload and WebCacheManager JVM parity

- Static review of the newly added CacheManager adapter found an identical duplicate Kotlin `put(key, value)` convenience declaration in `RhinoSourceCacheExtensions`; removed the duplicate to avoid a redeclaration compile failure.
- Compared `WebCacheManager` directly with the pinned upstream `CacheManager.kt`: upstream applies `@JvmOverloads` to `put`, but not to `putFile`. Removed the extra generated two-argument `putFile` JVM overload and extended the ABI regression source to assert CacheManager's two-argument Kotlin/JVM `put` overload, WebCacheManager's generated two-argument `put` annotation, and the absence of an upstream-incompatible two-argument `putFile` JVM overload.
- Static source review only. No Gradle compilation or test execution; do not mark the cache facade validated. The larger upstream appDb/ACache cache persistence implementation and complete runtime lifecycle remain open.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/CacheManager.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 71｜全局登记 1323

**原始标题：** Add AppConst/AppConfig/AppLog/EventBus runtime dependencies

- Added the fixed-package AppConst surface used by JsExtensions/BaseSource: User-Agent header name, Android ID from the installed app context, and date formatting.
- Added the narrow AppConfig properties actually consumed by JsExtensions/BaseSource: threadCount, userAgent, blockSourceNavigation, themeMode and recordLog. The production Rhino host-capability adapter initializes AppConst/AppConfig from the app context; settings read from existing Badcat HTTP/appearance preferences or a dedicated app-config preference namespace.
- Added the fixed EventBus event names and an in-process listener registry, plus the upstream `postEvent(event, data)` utility entry point. Added AppLog buffering/export/debug-gating and event notification.
- Added JVM regression source for event delivery/unsubscription and log retention/export. Not compiled or executed. This does not migrate the full upstream AppConfig or implement reader UI subscribers; events with no subscribers remain fire-and-forget.
- No CI/workflow/APK/server/original APK-data access.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/constant/AppConst.kt`、`app/src/main/java/io/legado/app/help/config/AppConfig.kt`、`app/src/main/java/io/legado/app/constant/AppLog.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 72｜全局登记 1324

**原始标题：** Use the Java deque implementation for AppLog retention

- Minimal Kotlin compilation of the AppLog collection operations found that the default Kotlin `ArrayDeque` in the configured compiler does not expose the Java-style `addFirst` method used by the upstream-compatible newest-first log buffer.
- Explicitly imported `java.util.ArrayDeque`, whose `addFirst`/ `removeLast` operations match the intended retention behavior.
- Local syntax check only; no Android Gradle compile or test run.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/constant/AppLog.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 73｜全局登记 1325

**原始标题：** Add pure utility dependencies used by JsExtensions

- Added fixed-package `Debug` and the `VideoPlay.defaultFloatWindow` preference surface consumed by JsExtensions; actual video playback remains a host capability and is not faked.
- Added fixed-package `StringUtils.stringToInt` with upstream full-width normalization and Chinese numeral conversion, `UrlUtil.getSuffix`, Android Base64 `EncoderUtils`, QuickTransfer-backed `ChineseUtils`, and ICU/Jsoup-backed `EncodingDetect`.
- Added JVM regression source for numeric conversion and URL suffix parsing. It has not been compiled or executed.
- These are the helper methods actually used by JsExtensions, not a claim that every unrelated method from the larger upstream utility classes has been migrated.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/StringUtils.kt`、`app/src/main/java/io/legado/app/utils/UrlUtil.kt`、`app/src/main/java/io/legado/app/utils/EncoderUtils.kt`、`app/src/main/java/io/legado/app/utils/ChineseUtils.kt`、`app/src/main/java/io/legado/app/utils/EncodingDetect.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 74｜全局登记 1326

**原始标题：** Wire production reader refresh helpers to pinned EventBus events

- Compared pinned `JsExtensions.refreshBookInfo/refreshBookToc/refreshContent`: each publishes its distinct `EventBus` event with payload `true`.
- The three Rhino helper methods already delegated through `RhinoSourceHostCapabilities`, but the production SharedPreferences host inherited fail-closed defaults. Added production overrides that publish the exact upstream event names/payloads through the app EventBus.
- Added Android instrumentation regression source that subscribes to all three events and asserts distinct names, order and `true` payloads. Not compiled or executed; event delivery is wired, but reader UI subscribers/observable end-to-end refresh remain separate integration work.
- No CI/workflow/APK/server/original APK-data access.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/constant/EventBus.kt`、`app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 75｜全局登记 1328

**原始标题：** Restore source-navigation suppression and default video-window behavior

- Ported the pinned `SuppressSourceNavigation` coroutine-context marker and `shouldSuppressSourceNavigation(enabled, context)` policy into the fixed package.
- `RhinoSafeSourceJavaExtensions` now checks the active source-navigation context plus `AppConfig.blockSourceNavigation` before `openUrl`, video playback, browser launch and browser display. Suppressed fire-and-forget operations are no-ops; `startBrowserAwait` throws the pinned `NoStackTraceException` message. The two-argument video helper now forwards `VideoPlay.defaultFloatWindow` to the three-argument host method.
- Added Android instrumentation regression source for operation-scoped suppression and default floating-window forwarding. Not compiled or executed; production WebView/browser/video UI providers remain fail-closed/unconnected.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/source/SourceNavigationPolicy.kt`、`app/src/main/java/io/legado/app/help/source/SourceNavigationBridge.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 76｜全局登记 1329

**原始标题：** Add HtmlFormatter, SSLHelper and open-URL activity dependencies

- Added fixed-package HtmlFormatter formatting and image-preservation behavior, including relative image URL resolution and preservation of AnalyzeUrl-style option suffixes without introducing a fake AnalyzeUrl model.
- Added the fixed-package unsafe TLS socket factory/hostname verifier required by upstream JsExtensions' legacy Jsoup helpers. This remains limited to those helper paths; the main source HTTP transport continues using its existing host policy.
- Added a Kotlin typealias from the upstream OpenUrlConfirmActivity symbol to Badcat's existing confirmation Activity, preserving the actual host screen rather than adding a duplicate Activity.
- Corrected escaped-line-break normalization and tab-character trimming in the formatter after source review.
- Added JVM regression source for HTML formatting/image URL resolution. Not compiled or executed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/HtmlFormatter.kt`、`app/src/main/java/io/legado/app/help/http/SSLHelper.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 77｜全局登记 1330

**原始标题：** Declare Jsoup as a direct app runtime dependency

- The fixed-package `EncodingDetect` and Rhino helper use `org.jsoup`; app source compilation must not depend on `:integration-contract`'s implementation-only transitive dependency.
- Added the pinned repository version `org.jsoup:jsoup:1.23.2` directly to `app/build.gradle.kts`.
- Dependency/source review only; no Gradle resolution, compile, tests, CI or APK build was run.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/build.gradle.kts`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 78｜全局登记 1331

**原始标题：** Match HtmlFormatter image URL resolution to pinned NetworkUtils semantics

- Static comparison found the initial HtmlFormatter port used a local `URL(base, value)` shortcut and preserved every `data:` URI, while pinned upstream delegates to `NetworkUtils.getAbsoluteURL` (including its base-null, data-base64 and javascript handling).
- Reused the existing `LegadoAnalyzeRuleUrl.getAbsoluteUrl` implementation, which already mirrors the pinned URL resolver, rather than adding a second URL policy.
- Extended the formatter regression source to cover AnalyzeUrl option suffix preservation and javascript URL rejection. Tests not executed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/HtmlFormatter.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 79｜全局登记 1332

**原始标题：** Accept pinned URL confirmation activity extras in the Badcat host screen

- The upstream JsExtensions call site supplies `uri` and `mimeType` extras, while the existing Badcat confirmation activity originally read only `source_open_url` and `source_open_mime_type`.
- Added fallback reads for the pinned Legado extra keys so the fixed-package `OpenUrlConfirmActivity` typealias reaches the existing confirmation UI without silently dropping the requested URL or MIME type.
- Source-only compatibility correction; no Activity instrumentation, Gradle, CI or APK validation was run.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/SourceOpenUrlConfirmActivity.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 80｜全局登记 1333

**原始标题：** Shared-global namespace identity follow-up（审计章节标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：审计章节明确记为第三类 1333，source added。
- 源码/测试/CI/验收状态：unverified；未见测试/CI/验收。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 81｜全局登记 1334

**原始标题：** Restore native Rhino Packages/JavaImporter and pinned ClassShutter behavior

- The local `LEGADO_CRYPTO_COMPAT_JS` previously replaced Rhino's native `Packages` and `JavaImporter` with a narrow JavaScript shim exposing only selected Base64/Arrays/AES operations. This blocked other Java classes that the pinned `RhinoClassShutter` explicitly allows.
- Removed those two overrides and retained only the `String.prototype.getBytes` compatibility helper, now backed by native `Packages.java.lang.String.getBytes()` rather than a source `java` binding captured from the shared scope. Verified the local `RhinoClassShutter.kt` is byte-for-byte source-equivalent to the pinned upstream file; native package access is therefore filtered by the same upstream protected-class/package rules.
- Updated AES fixtures to use native Java `Cipher`/byte-array/String behavior. Added regression source for `JavaImporter.importClass`, `importPackage`, allowed `ArrayList`/`ByteArrayInputStream`, and blocked `Runtime`/`File`.
- This intentionally restores the broader Java access allowed by pinned upstream; it does not remove upstream's protected-class boundary. No Gradle or tests were run.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-rhino/src/main/java/com/script/rhino/RhinoClassShutter.kt`、`legado-rhino/src/main/java/com/script/rhino/RhinoContext.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 82｜全局登记 1335

**原始标题：** Add the small Context/File/Flow/UI utility dependencies used by JsExtensions

- Added fixed-package FileExtensions (`createFileReplace`, canonical descendant check), ContextExtensions (`externalCache`, generic Activity launch), HandlerUtils (`isMainThread`/main-thread dispatch), ToastUtils, FlowExtensions.mapAsync, ThrowableExtensions.stackTraceStr, StringExtensions.toStringArray, and ActivityExtensions.showDialogFragment.
- Kept these adapters narrow to the exact JsExtensions import/use surface; did not import unrelated upstream app UI/resources or file-browser behavior.
- Added JVM regression source for Unicode code-point splitting, file replacement/containment and concurrent Flow mapping. Not compiled or executed.
- No CI/workflow/APK/server/original APK-data access.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/FileExtensions.kt`、`app/src/main/java/io/legado/app/utils/ContextExtensions.kt`、`app/src/main/java/io/legado/app/utils/HandlerUtils.kt`、`app/src/main/java/io/legado/app/utils/ToastUtils.kt`、`app/src/main/java/io/legado/app/utils/FlowExtensions.kt`、`app/src/main/java/io/legado/app/utils/ThrowableExtensions.kt`、`app/src/main/java/io/legado/app/utils/ActivityExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 83｜全局登记 1336

**原始标题：** Match BaseSource shared-global-state key identity

- Pinned `BaseSourceExtensions.getSharedGlobalStateKey()` builds `md5(jsLib):javaClass.name:md5(getKey())`. The current source runtime's transport descriptor class name was `app.badcat.engine.BookSource`, not the pinned runtime class name.
- Added a single pinned `io.legado.app.data.entities.BookSource` runtime-class identity constant and reused it for both shared-global handles and source cleanup namespace matching. The key still uses the pinned MD5 of the exact jsLib text and source key.
- Added JVM regression sources for the exact key layout and for `clearSourceState()` invalidating the same pinned source-class namespace. Not compiled or executed; this fixes the current BookSource-only runtime identity, not the still-missing real upstream BaseSource/BookSource objects.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/source/BaseSourceExtensions.kt`、`app/src/main/java/io/legado/app/data/entities/BookSource.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 84｜全局登记 1337

**原始标题：** Correct Context/File/Flow/UI utility edge semantics against pinned upstream

- Static comparison found several observable differences in the new helper dependency surface. Restored unconditional `FLAG_ACTIVITY_NEW_TASK` in generic `Context.startActivity`, pinned internal visibility for the canonical descendant helper, asynchronous main-Looper Handler creation (API 28+ with the upstream reflective fallback), and `mapAsync`'s exact `concurrency == 1` sequential branch.
- Restored `toStringArray`'s upstream exception fallback, removed extra lifecycle guards from `showDialogFragment`, and added reusable/legacy Toast overloads while retaining the existing standard Toast presentation because the upstream themed toast resources are not present in this app.
- Added JVM regression source asserting negative mapAsync concurrency follows the pinned Semaphore failure path. No Gradle/App tests were run. The Activity task flag, dialog-state and Toast presentation differences carry UI behavior trade-offs; custom upstream Toast styling remains open.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/StringExtensions.kt`、`app/src/main/java/io/legado/app/utils/ContextExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 85｜全局登记 1338

**原始标题：** Extract the pinned ReplaceBook runtime model

- Added the exact pinned `io.legado.app.data.entities.ReplaceBook` data model to `:legado-model-runtime`; it is a pure model dependency of the upstream `Book.toReplaceBook()` contract and has no app-service or Room-owner behavior.
- Added an app JVM regression source covering pinned defaults and Gson round-trip of every field.
- This is one leaf dependency only. It does not claim that the service-bearing `Book`/`BookChapter`, `ReplaceRule`, `BookHelp`, or the real `BaseSource` closure has migrated. No Gradle or tests were run.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/data/entities/ReplaceBook.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 86｜全局登记 1340

**原始标题：** Process-global Rhino shared jsLib/CryptoJS scope cache（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：将弱 LRU jsLib scopes、CryptoJS compile cache、owner/thread Crypto scopes、secure random 与创建锁放入 companion object，使 runtime manager 共用进程级 scope cache。
- 源码/测试/CI/验收状态：审计记录为已实现；未提供该记录独立测试执行/CI/验收。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 87｜全局登记 1341

**原始标题：** Extend the large rule-data host contract to chapter variables

- Extended the existing model-runtime `RuleBigDataStore` host contract with the pinned `BookChapter` chapter-scoped put/get operations; the existing app-owned `RuleBigDataHelp` remains the sole file-storage owner and now implements those methods explicitly.
- Updated the Android regression source to exercise chapter-variable put/get/delete through the installed host provider as well as the existing facade, confirming the model-facing service path is wired to the same store.
- This closes only the large-variable service seam needed by the real `BookChapter` runtime model. It does not migrate `BookChapter`, change persistence format, or claim the Book/Chapter service closure is complete. No Gradle or Android tests were run.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/modelruntime/host/RuleBigDataStore.kt`、`app/src/main/java/io/legado/app/help/RuleBigDataHelp.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 88｜全局登记 1342

**原始标题：** Align source concurrency identity and test the production lock owner

- Pinned JsExtensions.sourceConcurrencyKey() reads the active source object's getKey(). The bridge previously used its constructor-captured sourceKey, which could diverge from the active BaseSource key after source-model rebinding; it now resolves through effectiveSourceKey().
- The runtime bridge calls the fixed-package io.legado.app.help.SourceLock, but an older duplicate LegadoSourceLock implementation and its tests remained. Removed that unused second lock owner and replaced its tests with pinned SourceLock concurrency, retry, serialization, timeout, counter-sequence and wait-bound coverage.
- Added a bridge regression proving two bridges with stale/different fallback keys share the counter namespace of the active source model's baseUrl.
- Regression sources only; no Gradle/JVM tests were run. This does not complete the real BaseSource migration or the broader third-stage lifecycle closure.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/SourceLock.kt`、`app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 89｜全局登记 1343

**原始标题：** Add atomic single-chapter typed/raw update to the Room store

- Pinned BookChapter.update() updates one existing chapter row. The app Room store previously exposed full-TOC replacement and snapshot reads, but no single-chapter write that kept the typed projection and raw JSON extension synchronized.
- Added chapter-key lookups for both tables and a transactional updateChapter() path. It preserves existing unknown JSON fields, validates incoming and persisted identity/projection consistency, updates both rows atomically, and retains @Update's no-op behavior when the chapter key does not exist.
- Added Android instrumentation regression source for typed edits, unknown-field retention, mismatched raw identity rejection, and missing-row no-op behavior.
- This is a suspend repository capability only; it does not bridge the upstream synchronous BookChapter.update() contract or introduce runBlocking. Android tests and Gradle were not run.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 90｜全局登记 1344

**原始标题：** Preserve the synchronous BookChapter update contract at the Room host seam

- Pinned upstream AppDatabase enables allowMainThreadQueries(), and BookChapter.update() performs a synchronous DAO update. The local persistence layer previously exposed only suspend chapter writes, which could not directly satisfy that host contract without runBlocking or deferred-write semantics.
- Added synchronous chapter/raw DAO accessors and a shared transactional update implementation used by both the suspend repository method and updateChapterBlocking(). The blocking path updates the typed chapter projection and lossless raw extension atomically, preserving unknown fields and identity validation.
- Matched the pinned database builder's allowMainThreadQueries() behavior for the dedicated LegadoCoreDatabase. This intentionally preserves upstream blocking semantics and carries the same UI-thread blocking/ANR trade-off; it does not affect the original app database or data.
- Added Android instrumentation regression source for the synchronous host path and unknown-field preservation. No Gradle or Android tests were run. The actual BookChapter class and host-provider wiring remain open.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/BookChapter.kt`、`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 91｜全局登记 1345

**原始标题：** Restore fixed-package SharedJsScope facade（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：恢复固定包名 io.legado.app.model.SharedJsScope facade，并注册首个 active runtime manager 为进程级 backend；真实 BaseSource.getShareScope/BookSource identity 仍未迁移。
- 源码/测试/CI/验收状态：仅 facade/cache lifecycle parity；完整 ABI 未闭合，未见独立执行证据。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 92｜全局登记 1348

**原始标题：** Restore pinned Gson request-header coercion

- Compared the production java.get / java.head / java.post header parser with JsExtensions.parseJsRequestHeaders at the pinned upstream SHA. The local JSON-string path accepted only JSON primitives and rejected nested object/array values, while upstream deserializes Map<String, Any?> through the shared Legado Gson mapper and stringifies each non-null value with toString().
- Restored the pinned Gson map conversion, null-key/value validation and malformed-JSON exception contract. Retained the existing Rhino Scriptable adapter as a host-side input adaptation; Map and JSON string inputs now share the same pinned coercion path.
- Added app JVM regression sources for nested object, array and integer header value coercion plus null-value rejection, exercising the production get bridge and captured HTTP transport arguments.
- Source and regression test were committed together with this index, quick-start, completion checklist and CI-summary update on main. No Gradle/JVM tests, CI, APK build or server access were performed; this is an implementation plus unexecuted regression source, not a validation pass.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/JsRequestHeaders.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 93｜全局登记 1349

**原始标题：** Preserve pinned unknown theme-mode fallback

- Compared the production theme-mode host callback with pinned JsExtensions.getThemeMode(), which returns AppConfig.themeMode ?: "0". The host previously mapped every non-dark appearance value to "1", incorrectly converting unknown/system values to light mode.
- Delegated directly to the already-installed AppConfig.themeMode so light, dark and fallback values use the same persisted mapping as the upstream helper.
- Extended the Android instrumentation regression source to assert light="1", dark="2", and an unrecognized "system" value="0". No Gradle/Android test, CI, APK build or server access was performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/config/AppConfig.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 94｜全局登记 1350

**原始标题：** Match CookieStore duplicate-key lookup semantics

- Pinned JsExtensions.getCookie(tag, key) delegates to CookieStore.getKey(), which converts the merged cookie header to a map; repeated cookie names therefore resolve to the last occurrence.
- The local bridge scanned the header and returned the first matching occurrence. It now uses the fixed-package CookieStore.cookieToMap() implementation, retaining the injected merged-cookie reader while matching the upstream map overwrite behavior.
- Added a JVM regression covering duplicate names, ordinary lookup, and unchanged raw-header lookup. No Gradle/JVM tests, CI, APK build or server access were performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/http/CookieStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 95｜全局登记 1351

**原始标题：** Restore pinned concurrency-key exception contract

- Pinned JsExtensions.sourceConcurrencyKey() throws NoStackTraceException for blank/overlong counter names and for a missing source key. The local implementation used require(), exposing IllegalArgumentException instead.
- Restored the exact exception class and messages while retaining the already-correct active-source getKey() identity from record 1342.
- Added JVM regressions for blank names, names over 256 characters and absent source keys. No Gradle/JVM tests, CI, APK build or server access were performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/SourceLock.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 96｜全局登记 1353

**原始标题：** Restore local/remote importScript dispatch

- Pinned JsExtensions.importScript(path) calls cacheFile(path) for HTTP paths and readTxtFile(path) for local cache paths. The bridge previously sent every path through ajaxRequest(), so a local helper script was incorrectly treated as a network URL and remote helpers bypassed the upstream file-cache path.
- Restored the exact HTTP-prefix dispatch and local file read behavior; remote scripts now use the existing cacheFile/downloadFile implementation.
- Added a JVM regression proving a local helper path is read from the app-private file store without issuing an HTTP request. No Gradle/JVM tests, CI, APK build or server access were performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 97｜全局登记 1354

**原始标题：** Wire explicit AnalyzeUrl callTimeout through production Java helpers

- Pinned JsExtensions.ajax(url, callTimeout) and connect(url, header, callTimeout) construct AnalyzeUrl with an explicit OkHttp callTimeout, separate from the URL-option read timeout. The production host capability methods were fail-closed, and SourceHttpRequest/SourceRequestFactory/SourceHttpGateway had no explicit callTimeout field.
- Added a distinct callTimeoutMillis request property, validation, factory/gateway propagation and per-request OkHttp override. The read-timeout-derived call timeout remains unchanged when no explicit constructor timeout is supplied.
- Bound the runtime ajax/connect timeout overloads to the same full AnalyzeUrl gateway used by normal connect, preserving source headers, URL options, headerMapF override and synthetic StrResponse failure behavior. Both production gateway factories now pass the explicit timeout through.
- Added contract regressions for OkHttp override precedence and Rhino ajax/connect dispatch. No Gradle/JVM tests, CI, APK build or server access were performed.
- Corrected the quick-start latest-record pointer to 1354; record 1353's implementation and index/checklist/CI-summary entries remain in place.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrlNetworkOptions.kt`、`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 98｜全局登记 1356

**原始标题：** Fail closed when the fallback runtime cannot apply callTimeout

- The production factories now pass explicit callTimeout through the full SourceHttpGateway, but RhinoSourceScriptRuntime's lightweight default sourceConnectAnalyzeUrl callback has no request-client timeout control. It previously ignored a non-null callTimeout and issued a normal request, falsely appearing to honor the API.
- The fallback callback now returns UNSUPPORTED_RULE for explicit callTimeout rather than silently dropping it. Production factories remain fully connected through record 1354.
- Added a Rhino regression asserting the fallback reports the missing timeout-capable gateway instead of silently running the request. No Gradle/JVM tests, CI, APK build or server access were performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrlNetworkOptions.kt`、`app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 99｜全局登记 1357

**原始标题：** Restore pinned source log lifecycle and debug sinks

- Pinned JsExtensions.log() first checks the active Rhino coroutine context, writes the source-key-tagged message through Debug.log(), and writes the source-name-prefixed debug entry through AppLog.putDebug(). The bridge previously wrote only to the host's Android log buffer and skipped cancellation propagation and the pinned debug sinks.
- Restored active source-navigation Job cancellation checking, Debug.log(sourceKey, message), and AppLog.putDebug(sourceName + 调试输出). Retained the existing host log callback as an additional local diagnostic sink.
- Added a JVM regression proving a cancelled source-navigation context aborts log() before any host logging. No Gradle/JVM tests, CI, APK build or server access were performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/constant/AppLog.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 100｜全局登记 1358

**原始标题：** Match pinned CookieStore.replaceCookie empty-input no-op

- Pinned upstream `CookieStore.replaceCookie(url, cookie)` returns immediately when either argument is empty. The app facade previously forwarded empty input to the backend; an empty cookie could be treated as an empty merge and a blank key could throw, rather than following the upstream no-op contract.
- Added the same empty-string guard before backend dispatch and a JVM regression proving empty URL/value do not mutate existing cookie state or throw.
- Scope: CookieStore app-runtime compatibility only. Whitespace-only strings remain non-empty, matching Android `TextUtils.isEmpty`; no cookie storage owner or session lifecycle was changed.
- Regression source added; Gradle/JVM tests, CI, APK build and server access were not performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/http/CookieStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 101｜全局登记 1359

**原始标题：** Use the shared Legado Gson for login defaults

- Pinned BaseSource.getLoginInfoMap() serializes initialized login-form defaults with the shared Legado GSON instance. The local session bridge used a fresh Gson(), which compacted JSON and HTML-escaped values instead of honoring the shared pretty-printing and disableHtmlEscaping configuration.
- Switched default login-info persistence to the shared GSON serializer; stored user-supplied login JSON remains unchanged and encrypted by the existing store.
- Added a JVM regression for the pinned pretty JSON and literal HTML-character output. No Gradle/JVM tests, CI, APK build or server access were performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/runtime/SourceLoginSession.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 102｜全局登记 1360

**原始标题：** Preserve CookieStore migration state when clearing persistent cookies

- `CookieStore.clear()` now deletes only persisted domain-cookie buckets instead of clearing the entire SharedPreferences file. This preserves the one-time legacy migration marker, preventing deleted legacy cookies from being imported again after runtime recreation.
- Session cookies and unrelated preference values remain untouched; storage-key prefix is shared by writes and clearing.
- Added Android instrumentation regression for persistent removal, session retention, unrelated preference retention and migration-marker retention. Not executed; no Gradle/App tests, CI, APK build or server access.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/http/CookieStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 103｜全局登记 1361

**原始标题：** Restore CookieStore restore/merge API contracts

- Pinned CookieStore exposes internal restoreCookie(url, cookie) and mergeCookieValues(oldCookie, cookie) helpers. The app facade lacked both, leaving the upstream restore path unavailable despite already having persistent/session cookie backend operations.
- Added restoreCookie using the single app-owned persistent cookie backend, with the pinned empty-input no-op and last-write-wins map merge; added mergeCookieValues with the upstream empty-old-header fast path.
- Added JVM regressions for persistent restore merging, empty-input no-op, duplicate-key overwrite and empty-old-header behavior. No Gradle/JVM tests, CI, APK build or server access were performed.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/http/CookieStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 104｜全局登记 1363

**原始标题：** Source identity key alignment（审计章节标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：将 RhinoSourceLoginExtensions 与 runtime bridge fallback source keys 从 baseUrl 改为 source.id，匹配 BookSource identity。
- 源码/测试/CI/验收状态：源码修改；未编译/执行，回归未执行。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 105｜全局登记 1364

**原始标题：** Shared jsLib global-state identity（审计章节标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：shared-global handle 与 cleanup hash 使用 source.id，避免不同 source 共享 baseUrl 时污染/互相清理。
- 源码/测试/CI/验收状态：runtime regression 已编写但未执行。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 106｜全局登记 1365

**原始标题：** Shared jsLib global-state cleanup identity correction（审计章节标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：完成 1364：SharedGlobalStateHandle 与 clearSourceState hash 均使用 BookSource.id。
- 源码/测试/CI/验收状态：runtime regression 已编写但未执行。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 107｜全局登记 1367

**原始标题：** Keep the process-global CookieStore backend stable

- The production factory previously constructed a new `SharedPreferencesSourceCookieJar` in the OkHttp cookie-jar provider and again in each JavaScript cookie read/write/remove callback. Every constructor replaces the process-global `CookieStore` backend via `CookieStore.install(this)`, so backend identity and WebView-cookie callback ownership depended on whichever request callback ran most recently.
- `BadcatReadingEngineFactory` now lazily owns one application-context jar for its lifetime and shares that exact instance with OkHttp and all source-cookie callbacks. Persistent and session cookie operations therefore use one stable app-owned backend rather than repeatedly swapping facade owners.
- Scope is the factory's CookieStore backend lifecycle only. It does not claim the complete upstream WebView CookieManager/BackstageWebView lifecycle or real BaseSource migration is closed.
- Regression/test execution not performed. No CI, APK build or server access was intentionally initiated.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/http/CookieStore.kt`、`app/src/main/java/app/badcat/client/runtime/SharedPreferencesSourceCookieJar.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 108｜全局登记 1368

**原始标题：** Share one CookieStore owner across every production runtime

- Follow-up to 1367: a factory-local singleton was insufficient because the source-catalog and Login UI v2 Activities construct independent production Rhino runtimes. Each could still instantiate a new jar and replace the process-global `CookieStore` backend.
- Added `SharedPreferencesSourceCookieJarOwner`, a process-wide lazy owner keyed only by the application context. The reading-engine factory, source-catalog login-check runtime, and Login UI v2 runtime now all reuse that exact backend for OkHttp and JavaScript cookie read/write/remove callbacks.
- Added an Android instrumentation regression asserting repeated lookups through an Activity context and its application context return the identical owner instance.
- Test not executed. No CI, APK build or server access.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/runtime/SharedPreferencesSourceCookieJar.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 109｜全局登记 1371

**原始标题：** Put session cookies in the shared upstream CacheManager memory LRU

- The cookie jar previously kept session cookies in a separate process-global `ConcurrentHashMap`. Pinned upstream `CookieManager` stores `<domain>_session_cookie` through `CacheManager.putMemory`, sharing the same 50 MiB access-ordered LRU and eviction lifecycle as other memory cache values.
- Replaced the separate map with the existing `LegadoCacheMemoryStore` owner used by `RhinoSourceCacheExtensions`. Session-cookie merge, lookup, per-key removal, whole-domain removal, and legacy migration now use the exact upstream cache key and shared memory owner. The pinned empty-map removal no-op is preserved.
- Added an Android instrumentation regression asserting the session-cookie value is visible through the shared CacheManager memory store. Test source not executed; no CI, APK build or server access.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/CacheManager.kt`、`app/src/main/java/app/badcat/client/runtime/SharedPreferencesSourceCookieJar.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 110｜全局登记 1373

**原始标题：** Migrate the pure ExploreKind model dependency

- Added the pinned upstream `ExploreKind` model to `:legado-model-runtime`; it depends only on the already-migrated `FlexChildStyle` and introduces no app dependency or Room owner.
- Preserved the upstream equality/hash contract (title/type/url/action/default only), type constants, optional chars/viewName/style fields, and default-style behavior.
- Added JVM regression source for identity and default-style behavior. Test not executed. The service-bearing `BookSourceExtensions` and its `BookSourcePart`/Room dependencies remain open.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/data/entities/rule/ExploreKind.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 111｜全局登记 1374

**原始标题：** Add the real source-check metadata persistence dependency

- Located the pinned upstream BookSourcePart dependency closure: BookSourceCheckState is a separate device-local Room table with a foreign key to book_sources; its view projection also joins this table. The prior 1372 inventory did not identify this concrete table dependency.
- Added the pure BookSourceCheckState runtime model, an app-owned LegadoBookSourceCheckStateEntity projection table (FK targets the existing LegadoBookSourceEntity, which remains the sole book_sources owner), typed model/entity mappers and store, DAO access, and an explicit Room 1→2 migration. No upstream BookSource entity was registered and no existing table owner/schema was replaced.
- Added the upstream InfoMap helper, a UI-independent shared 99-entry ExploreInfoMapStore owner, and ConcurrentException required by the source-aware limiter dependency chain.
- Added an Android instrumentation regression for metadata persistence and source-delete cascade. Test source not executed; migration/Room schema not runtime-validated. BookSourcePart, real BookSource/BaseSource, JsExtensions, and source-to-projection mapper remain open; this record closes only these prerequisite dependencies.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/data/entities/BookSourceCheckState.kt`、`app/src/main/java/app/badcat/client/storage/LegadoBookCatalogPersistence.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 112｜全局登记 1375

**原始标题：** Add the real BookSourcePart Room view dependency

- Ported the pinned BookSourcePart view model and its exact projection fields/equality/group operations into the app runtime. Added the matching book_sources_part Room view, including login/explore/JS flags and the check-state join introduced in 1374.
- Added a typed DAO for the view and a Room 2→3 migration that creates the view without adding another owner for book_sources. The original source projection entity remains the sole table owner.
- Added the pinned 900-key chunking helper used by BookSourcePart list resolution. The getBookSource()/toBookSource() operations remain open until the real BookSource runtime type and lossless raw-JSON projection mapper exist; no DTO return type or null-success placeholder was introduced.
- Extended the Android instrumentation regression to verify view status/revision projection. Test source not executed; Room migration and view validation remain unverified.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/BookSourcePart.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 113｜全局登记 1376

**原始标题：** Verify BookSourcePart pure model behavior and bind its Room view query

- Bound the BookSourcePart DatabaseView annotation to the shared SQL constant used by the app-owned Room migration and added focused JVM contract tests for source-URL identity, display naming, ordered group mutation, and 900-key chunking.
- This closes the pure BookSourcePart view-model surface only. getBookSource()/toBookSource() still require the real BookSource runtime class and a lossless raw-JSON mapper; no placeholder resolver was added.
- Test source added but not executed; Room KSP/schema and migrations remain unverified.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/BookSourcePart.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 114｜全局登记 1377

**原始标题：** Add the pinned NetworkUtils URL and host-network dependency

- Ported the pinned NetworkUtils URL/domain/encoding/IP helpers. Replaced its Splitties global connectivity accessor with the existing AppConfig application-context owner; this preserves Android connectivity checks without introducing an uninstalled dependency.
- Added the pinned isAbsUrl/isDataUrl string predicates and debug-only Throwable.printOnDebug helper required by NetworkUtils. These are prerequisite services for Book, BookChapter and AnalyzeUrl runtime types.
- Added JVM contract source for relative URL resolution, js-wrapped source base URL extraction, URL classification and query/form encoding. Test source not executed.
- This does not close AnalyzeUrl transport, Book/BookChapter persistence or the remaining BaseSource/JsExtensions dependency chain.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/NetworkUtils.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 115｜全局登记 1379

**原始标题：** Add the pinned ACache dependency used by BookSourceExtensions

- Ported the pinned ACache implementation used by BookSourceExtensions to persist explore-rule results. Replaced the unavailable Splitties appCtx singleton with the existing AppConfig application-context owner and routed its sole DebugLog call through AppLog; cache layout, keying, expiration and value APIs remain upstream.
- Added an Android instrumentation regression for string cache round-trip and removal. Test source not executed.
- This closes the ACache helper dependency only. BookSourceExtensions still awaits real BookSource resolution, BaseSource/JsExtensions, and production JS execution wiring.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/ACache.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 116｜全局登记 1380

**原始标题：** Add pinned JSON-shape and source-type leaf dependencies

- Added the pinned nullable String JSON/object/array/XML shape predicates used by BookSourceExtensions and AnalyzeUrl, with focused JVM contract source.
- Added the pinned SourceType.book/rss constants and @IntDef model to legado-model-runtime for BaseSourceExtensions source-type dispatch.
- Test source added but not executed. This closes utility/model leaves only; RssSource, BaseSource, BookSource, JsExtensions and source resolution remain open.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/constant/SourceType.kt`、`app/src/main/java/io/legado/app/utils/StringExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 117｜全局登记 1381

**原始标题：** Add the real ReplaceRule model dependency

- Ported the pinned ReplaceRule Parcelable/Room-metadata model into the app runtime without registering it as a Room entity, so it cannot become a second owner or alter the current database schema. Preserved ID equality, lazy regex, group mutation, validity checks and timeout fallback.
- Replaced only the unavailable Android string-resource lookup in checkValid() with the exact simplified-Chinese resource text; the rule validation/error contract remains explicit.
- Added JVM regression source for identity, grouping, timeout fallback and invalid-regex rejection. Test source not executed.
- This supplies the ReplaceRule type required by BookChapter/ContentProcessor, but those service-bearing runtime classes and their appDb/replace-rule storage closure remain open.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/ReplaceRule.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 118｜全局登记 1382

**原始标题：** Complete pinned StringExtensions utility dependencies

- Replaced the partial app StringExtensions file with the pinned upstream helper set, retaining the already-existing splitNotBlank implementation in legado-model-runtime to avoid duplicate JVM owners. This adds safeTrim, URI parsing, JSON/XML shape predicates, isTrue/isHex, Unicode-aware toStringArray, Chinese comparison, escapeRegex, file-name normalization and IP parsing.
- Expanded JVM contract source for JSON/XML, truthiness, hex validation, trim and regex escaping. Test source not executed.
- These utilities close source/AnalyzeUrl helper leaves; the Book/BookChapter/AnalyzeUrl service-bearing runtime types remain open.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/StringExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 119｜全局登记 1383

**原始标题：** Add pinned upstream AndroidX runtime dependencies

- Added explicit versions from the pinned Legado version catalog for AppCompat, Core KTX, Collection, Fragment, Activity, Lifecycle Runtime, DocumentFile, Preference, WebKit, RecyclerView and Material. This avoids relying on accidental transitive dependencies for the migrated source/runtime helpers and upcoming JsExtensions/UI host closure.
- Gradle dependency resolution and compilation were not run; no CI was triggered.

- 当前 main 源码复核（HEAD `8ce23efcda0f46e6b62296753b38acc5c5c7d046`）：仍存在并承载本条实现的文件：`app/build.gradle.kts`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 120｜全局登记 1385

**原始标题：** Migrate pinned FileUtils/ConvertUtils utilities（审计摘要；非确认原始标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：加入文件列表/IO、MIME lookup、size formatting；与 Rhino Java helper SourceScriptLocalFileStore 分离。
- 源码/测试/CI/验收状态：审计确认实现存在；未见该登记独立测试/CI/验收记录。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 121｜全局登记 1392

**原始标题：** Add preference, color and file-context utility dependencies

- Ported pinned PreferencesExtensions and ColorUtils. Extended the existing ContextExtensions/FileExtensions owners with the pinned preference accessors, color-resource helpers, externalFiles root, File.getFile/exists, directory creation/replacement and write-check behavior; existing local externalCache/startActivity and canonical containment helpers are preserved.
- Added Android instrumentation regression source for legacy string-boolean migration, nested file path operations and color/alpha semantics. Test source not executed.
- The full UI-heavy ContextExtensions and FileDoc/SAF surface remain separate; this batch only closes the concrete utility functions required by ReadBookConfig and later Book service work. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/utils/ContextExtensions.kt`、`app/src/main/java/io/legado/app/utils/FileExtensions.kt`、`app/src/main/java/io/legado/app/utils/ColorUtils.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 122｜全局登记 1393

**原始标题：** Add pinned coroutine lifecycle runtime

- Ported pinned Coroutine, CoroutineContainer, CompositeCoroutine and ActivelyCancelException into app runtime. The implementation uses the existing kotlinx-coroutines-android dependency and existing printOnDebug helper; no substitute executor or marker type was added.
- Added JVM regression source for success/error callback delivery and composite cancellation/removal. Test source not executed.
- This closes the Coroutine.async lifecycle dependency used by ReadBookConfig/DefaultData; AppConfig, DefaultData/readConfig assets and the remaining reader runtime services remain open. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/coroutine/Coroutine.kt`、`app/src/main/java/io/legado/app/help/coroutine/CoroutineContainer.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 123｜全局登记 1395

**原始标题：** Add the file-backed replacement-rule DAO host adapter

- Added a synchronous DAO-shaped adapter over the existing AtomicFile-backed FileReplaceRuleCatalog and LegadoReplaceRuleSelector. It maps stored records to the existing ReplaceRule model, preserves title/content scope filtering and order, and mirrors Room UPDATE no-op behavior for missing IDs.
- Added Android instrumentation regression source for title/content selection, enabled-state persistence and missing-ID updates. Not executed.
- This is a reusable production adapter, not yet wired into the appDb facade; no second Room replace_rules table was added. Book/BookChapter runtime services and the complete AnalyzeUrl/BaseSource/JsExtensions cycle remain open. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/FileBackedReplaceRuleDao.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 124｜全局登记 1396

**原始标题：** Restore the pinned JS request-header parser helper

- Added the exact pinned parseJsRequestHeaders contract in io.legado.app.help for null, Map and JSON-string inputs, including strict rejection of invalid JSON and null keys/values.
- Refactored the existing Rhino host bridge to share that helper while preserving its Scriptable-to-Map adaptation; no behavior was removed from the Rhino-specific input path.
- Added JVM regression sources for JSON/map coercion, empty input, invalid JSON, null entries and unsupported types. Not executed.
- This closes one internal helper dependency for AnalyzeUrl/JsExtensions, not the public JavaScript API or runtime cycle. Book/BookChapter, appDb wiring, AnalyzeUrl, BaseSource/BookSource and JsExtensions remain open. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/JsRequestHeaders.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 125｜全局登记 1401

**原始标题：** Wire the production appDb replacement-rule DAO facade

- Added the pinned-package `io.legado.app.data.appDb` process singleton facade and wired its `replaceRuleDao` to the existing `FileBackedReplaceRuleDao` / AtomicFile catalog owner.
- This provides the exact `findEnabledByTitleScope`, `findEnabledByContentScope`, and `enable` calls used by pinned `ContentProcessor` and `BookChapter`; it does not add a duplicate Room `replace_rules` table.
- Added Android instrumentation regression source for singleton identity and missing-ID update no-op behavior. Not executed.
- The facade intentionally exposes no fake Book/BookChapter DAO yet. Those will be added only with the real pinned types and existing lossless Room projection/store bridge. No Gradle/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/FileBackedReplaceRuleDao.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 126｜全局登记 1405

**原始标题：** Restore the pinned Book model's AppConfig preference leaves

- Added the exact replaceEnableDefault, audioSkipOpenCredits, and audioSkipCloseCredits AppConfig properties used by pinned Book; all read/write through the app's existing default SharedPreferences and pinned PreferKey names. Audio skip setters retain the upstream non-negative clamp.
- Kept the Badcat-specific badcat_app_config and appearance stores unchanged; no preference migration or replacement of existing owners.
- Added Android instrumentation regression source for upstream defaults, key-backed round trips, and negative-value clamping. Test source is not executed.
- This closes only the three AppConfig leaves directly used by Book; broader BookHelp/ContentProcessor settings, the real ReadBook state owner, Book/BookChapter runtime classes and their store/DAO bridge remain open. No Gradle/build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/config/AppConfig.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 127｜全局登记 1406

**原始标题：** Close BookHelp/ContentProcessor AppConfig preference leaves

- Added pinned AppConfig settings used by BookHelp/ContentProcessor: imageRetainNum (default 0), preDownloadNum (default 2), tocCountWords (default true), chineseConverterType (default 0), and adaptSpecialStyle (default true). They use the existing default SharedPreferences and exact PreferKey identifiers; setter behavior matches upstream without added clamping.
- Extended the Android instrumentation regression source to cover defaults, persistence, and boolean/int round trips. Test source remains unexecuted.
- This closes these five preference leaves only. The real ReadBook state owner, remaining BookHelp/ContentProcessor dependencies, Book/BookChapter runtime classes and lossless store/DAO bridge remain open. No Gradle/build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/config/AppConfig.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 128｜全局登记 1410

**原始标题：** Connect the existing lossless Book/Chapter store to appDb

- Extended the fixed-package process singleton `io.legado.app.data.appDb` composition root to own the existing `LegadoCoreDatabase` and a single `LegadoCoreModelStore` instance.
- This is production wiring to the already-existing Room projection/raw-JSON store; it does not add a database, entity, table, DAO owner, duplicate model or placeholder API. `LegadoBookEntity`/`LegadoBookChapterEntity` and their raw-extension rows remain the only persisted owners.
- Extended `LegadoAppDatabaseFacadeTest` to assert the facade, database and model-store identities remain process singletons. Test source added but not executed.
- This exposes the lossless persistence service to the pinned-package host composition root; it does not yet provide pinned `Book`/`BookChapter` runtime types, their explicit domain↔projection mapper, or the upstream synchronous typed DAO methods. Those remain open alongside their service dependency closure. No Gradle/build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 129｜全局登记 1411

**原始标题：** Migrate pinned Book/BookChapter runtime data models and the chapter update seam

- Added pinned-package io.legado.app.data.entities.Book and BookChapter runtime data classes with their persisted constructor fields/defaults, Parcelable contracts, identity equality, variable maps, and Book read-configuration/audio-skip semantics. Retained upstream Entity metadata without registering either class in Room; the existing projection entities remain the only table owners.
- Added explicit Book ↔ LegadoBook and BookChapter ↔ LegadoBookChapter field-by-field mappers, including every nested ReadConfig/paragraph-anchor field. Raw JSON remains separately owned by the existing companion rows and is passed into the mapper/store boundary rather than added as a competing entity field.
- Connected the pinned BookChapter.update() path through appDb.bookChapterDao to LegadoCoreModelStore.updateChapterBlocking(). The existing transaction validates typed/raw identity, merges unknown JSON fields, and writes the projection plus raw extension atomically.
- Added JVM mapper round-trip regression source and Android instrumentation source for the real BookChapter.update() → appDb → existing Room/raw-JSON store path. Neither test has been executed.
- This is an initial real runtime-model slice, not full Book/BookChapter API closure. Still open: Book save/delete/migrate/read-history methods and typed BookDao; BookChapter display-title/replacement and absolute-URL methods; SearchBook runtime type; BookHelp/ContentProcessor and remaining reader/source services. No Gradle/build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/Book.kt`、`app/src/main/java/io/legado/app/data/entities/BookChapter.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 130｜全局登记 1413

**原始标题：** Add SearchBook runtime mapping and BookChapter absolute-URL behavior

- Migrated the pinned SearchBook runtime model with all 18 persisted fields, Parcelable/BaseBook variable behavior, origin aggregation, equality/order semantics, intro/title helpers and SearchBook.toBook(). Added Book.toSearchBook() using the pinned field selection and HTML cache transfer.
- Added explicit SearchBook ↔ LegadoSearchBook projection mapping. The existing SearchBook projection/raw JSON tables remain the sole persistence owner; the runtime SearchBook class is not registered as a Room entity.
- Restored BookChapter.getAbsoluteURL() with the exact pinned option delimiter pattern (whitespace/comma followed by an object) and NetworkUtils relative URL resolution. The pattern is exposed from one shared leaf so the later full AnalyzeUrl implementation can delegate to the same Pattern instead of duplicating parsing.
- Added JVM mapper round-trip and absolute URL regression source. Tests have not been executed. BookChapter.getDisplayTitle() and its timed JS/regex replacement dependency remain open, as do Book save/delete/migrate/read-history, typed BookDao, BookHelp/ContentProcessor and reader/source services. No CI/build/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/SearchBook.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 131｜全局登记 1416

**原始标题：** Restore BookChapter display-title replacement on the existing bounded Rhino host

- Implemented pinned BookChapter.getDisplayTitle(): newline normalization, AppConfig-selected Chinese conversion, caller-ordered title rules, blank-result retention, per-rule timeout disable, cancellation return, logging and toast behavior.
- Reused the existing LegadoLiteralReplacement deadline-aware matcher and RhinoLegadoJsReplacementEvaluator instead of adding a second regex/JS engine. Added a nullable JS-book binding flag so the pinned optional ReplaceBook=null call still binds JavaScript book as null.
- Restored the pinned quoteReplacementJs rule (escape backslashes only, leaving dollar capture references active) and added focused regressions for null-book JS, backslash/dollar handling, and title replacement.
- Also corrected the prior malformed URL-option fixture with full-line replacement. Tests remain unexecuted; no Gradle/build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/BookChapter.kt`、`app/src/main/java/app/badcat/client/runtime/RhinoLegadoJsReplacementEvaluator.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 132｜全局登记 1417

**原始标题：** Complete pinned JS replacement quoting and nullable-context test compile fixes

- Replaced the remaining Matcher.quoteReplacement call with the pinned quoteReplacementJs helper so JavaScript replacement output escapes backslashes only and keeps dollar capture expansion active.
- Updated the integration regression to safely read the now-nullable JS book context and clarified the BookChapter dependency comment. These are source-level corrections to the 1416 implementation.
- No tests executed; no CI/build/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/BookChapter.kt`、`app/src/main/java/app/badcat/client/runtime/RhinoLegadoJsReplacementEvaluator.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 133｜全局登记 1418

**原始标题：** Add synchronous Book persistence and the pinned Book DAO host

- Added blocking Room DAO queries/inserts/updates for Book and raw Book snapshots, plus blocking chapter/raw reads required to validate cascade safety. Added synchronous store operations for Book lookup/list/save/delete and chapter snapshots; all use Room runInTransaction with blocking DAO methods, never runBlocking.
- The synchronous save path mirrors the lossless suspend path: validates typed/raw identity sets, retains local ReadConfig/custom cover state, merges unknown raw fields, checks child TOC raw rows before a name/author REPLACE cascade, and updates same-URL rows without deleting their chapters.
- Added the pinned appDb.bookDao host for has/get/insert/update/delete and Book.save(). Update preserves Room @Update no-op behavior for missing primary keys; delete validates all parent/child raw snapshots before allowing FK cascade.
- Added Android instrumentation source for insert/update and unknown-field preservation. Tests are not executed. Book.delete() still waits for the real ReadBook/read-history snapshot owner; Book.migrateTo() still waits for BookHelp/ContentProcessor and TOC migration dependencies. No CI/build/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 134｜全局登记 1419

**原始标题：** Correct Kotlin interpolation in the synchronous Book store and host

- Removed unintended escape backslashes from Kotlin string templates in the new synchronous Book/Chapter store validation paths and BookChapter.getDisplayTitle() error messages; these messages now interpolate actual identities/rule names instead of printing literal template text.
- Fixed the nullable JS-book integration test's final assertion and synchronized the appDb facade comment and singleton assertion for the Book DAO adapter.
- Updated the CI summary latest-record pointer and current quick-start open-item summary to 1419. No behavior changes beyond correcting the string templates; tests remain unexecuted and no CI/build/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 135｜全局登记 1427

**原始标题：** Add synchronous atomic Book/TOC replacement and TOC DAO host

- Added blocking Room chapter insert/delete/search-index methods and a single-transaction replaceBookAndChaptersBlocking() owner. It validates target/previous Book and every affected Chapter typed/raw snapshot before FK cascades, retains old Book local read settings and unknown Book JSON, merges unknown chapter JSON by exact identity then chapter URL, and commits the replacement Book plus complete TOC/raw rows together.
- Restored BookChapter TOC DAO query/search/count/insert/update/metadata/delete host methods on the existing LegadoCoreRoomStore. Vararg chapter updates run in one transaction; insert uses index/URL replacement semantics and routes through the validated atomic Book/TOC owner.
- Added BookDaoAdapter.replace(oldBook,newBook,chapters) to connect Book.migrateTo() output to the atomic store operation.
- Added Android instrumentation source for old/new Book replacement, complete TOC transfer and future Book/Chapter JSON preservation. Tests remain unexecuted; no build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/app/badcat/client/storage/LegadoCoreRoomStore.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 136｜全局登记 1429

**原始标题：** Restore ContentProcessor and durable same-title rule state

- Migrated the pinned ContentProcessor lifecycle: weak per-book processor reuse, replace-rule cache refresh, same-title cache reload, optional heading removal, optional paragraph re-segmentation, Chinese conversion, special-HTML preservation, scoped content replacement, effective-rule reporting, timed-rule disable, title reinsertion and Android 8 NBSP handling.
- Regex/JS content rules reuse the existing deadline-bounded LegadoLiteralReplacement and the app's RhinoLegadoJsReplacementEvaluator; no second regex engine or JS host was introduced. Timed-out rules are disabled through the existing ReplaceRuleDao.
- Added BookContentProcessorFiles for durable per-book .nr marker state. It is deliberately separate from FileChapterContentCache, which stores parsed/offline chapter payloads; the two cache purposes no longer get conflated.
- Added JVM regression source for paragraph/title metrics, title-prefix matching, literal replacement/effective-rule reporting and persistent same-title markers. Tests remain unexecuted; no build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/ContentProcessor.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 137｜全局登记 1430

**原始标题：** Align same-title markers with the pinned BookHelp cache directory

- Corrected the 1429 marker owner to use the pinned appCtx.externalFiles/book_cache/<book-folder> location. The previous filesDir/legado_book_content directory was not visible to upstream BookHelp.getChapterFiles() and therefore did not preserve the upstream same-title toggle contract.
- getChapterFiles() now mirrors pinned behavior for local TXT books (empty set) and lists the shared per-book chapter-cache directory for other books.
- Removed the broad per-book recursive clear helper: deleting the marker owner must never erase parsed/offline chapter content. Added a regression source that places a sentinel chapter-cache file beside the marker and asserts it survives marker removal.
- Static source review against pinned BookHelp.kt lines 614–625 and 768–804. JVM test source added but not executed; no Gradle/build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/BookHelp.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 138｜全局登记 1431

**原始标题：** Restore BookHelp content cache, save fencing and same-title controls

- Added BookHelp's per-book chapter content-cache owner in the pinned externalFiles/book_cache/<book-folder> location: read/has/save/delete, AtomicFile writes, cache-folder migration, chapter file listing, same-title markers and per-chapter save tokens.
- Added ContentSaveFence versioning keyed by (bookUrl, chapterIndex). Save writes publish only when the token is current; delete/cache-folder migration invalidates outstanding tokens so late chapter responses cannot repopulate stale content.
- Unified ContentProcessor's .nr markers with BookHelp's book_cache folder through a compatibility facade; there is one marker/cache directory and no separate filesDir cache.
- Moved Android-dependent ContentProcessor tests out of local JVM tests into Android instrumentation. Added instrumentation source for literal content replacement, marker state, late-write rejection and cache-folder migration. Tests remain unexecuted; no build/CI/APK/server action.
- Local TXT/EPUB readers, image/resource fetch/commit and broader invalid-cache cleanup remain open.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/BookHelp.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 139｜全局登记 1432

**原始标题：** Ensure first content writes materialize save-fence state

- Fixed ContentSaveFence.writeIfCurrent(): the first successful write now creates a state record with the expected version and published filename instead of leaving the map entry absent. This is required so later cache-folder migration and book invalidation can see and invalidate tokens created before the first write.
- Added invalidateAll() and wired global cache clear to invalidate outstanding tokens before deleting files.
- Added Android instrumentation regression source for first-write token state followed by cache-folder migration invalidation. Tests remain unexecuted; no build/CI/APK/server action.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/book/BookHelp.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 140｜全局登记 1447

**原始标题：** Migrate pinned Server, CustomUrl and per-server WebDAV authorization

- Migrated the pinned Server Parcelable/Room model and WebDavConfig contract, added the servers table with a non-destructive 4-to-5 Room migration, and exposed the synchronous Server DAO through the existing appDb singleton.
- Migrated CustomUrl URL/attribute parsing and connected WebDAV-origin serverID metadata to the Basic Authorization construction path. The existing global WebDAV preference fallback remains for origins without serverID.
- Added JVM CustomUrl attribute round-trip and Android Room Server DAO regression sources; neither test has been executed. Static source review only. No Gradle compile, Room migration execution, CI, APK build or server access. Remote WebDAV per-server runtime behavior remains unverified.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/Server.kt`、`app/src/main/java/io/legado/app/model/analyzeRule/CustomUrl.kt`、`app/src/main/java/io/legado/app/lib/webdav/Authorization.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 141｜全局登记 1450

**原始标题：** Close the pinned BookListRule model dependency

- Migrated the pinned BookListRule interface into legado-model-runtime. This closes the direct supertype referenced by the already-migrated ExploreRule and SearchRule models; the shared property names and mutability match the fixed upstream contract.
- Static source/reference check only. No Gradle compile/test, CI, APK build or server access. Real app BookSource/BaseSource/JsExtensions/AnalyzeUrl runtime remains open and is the next dependency chain.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/data/entities/rule/BookListRule.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 142｜全局登记 1451

**原始标题：** Migrate pinned BookSource/BaseSource/JsExtensions runtime model types

- Migrated the pinned JsExtensions default JavaScript API surface, BaseSource contract, BookSource entity/model and RssArticle model from fixed upstream commit 330e606c4d57e08adc056ff8ab7a4132c784da9. Removed only the unused AudioPlay import from BookSource; BookSource is not registered as a second Room owner because the existing raw-JSON source catalog remains the persistence owner.
- This closes the actual type definitions consumed by the already-present JsSourceEngine and rule models. The cluster is not yet compile-closed: SourceHelp/SourceVerificationHelp, BackstageWebView, ConcurrentRateLimiter, BaseSource/BookSource extensions, BatchContentContext, AnalyzeRule/AnalyzeUrl, RssSource/WebBook and UI host dependencies remain to be migrated. No Gradle compile/test, CI, APK build or server access.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/data/entities/BaseSource.kt`、`app/src/main/java/io/legado/app/data/entities/BookSource.kt`、`app/src/main/java/io/legado/app/help/JsExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 143｜全局登记 1452

**原始标题：** Connect real BookSource model resolution and source extensions

- Migrated the pinned RssSource model and BaseSourceExtensions/BookSourceExtensions. The UI-owned explore-info map was replaced with the already-extracted ExploreInfoMapStore; no duplicate UI cache owner was introduced.
- Added a lossless BookSource raw-JSON lookup on LegadoCoreModelStore. It validates the typed/raw Room identity pair before returning JSON, and BookSourcePart.getBookSource() now deserializes the actual pinned BookSource model rather than the app.badcat.engine DTO. Explore-kind parsing and cache invalidation use that real model.
- Static source/reference review only. No Gradle compile/test, CI, APK build or server access. ConcurrentRateLimiter, SourceHelp/SourceVerificationHelp, BackstageWebView, BatchContentContext, AnalyzeRule/AnalyzeUrl, WebBook and UI host dependencies remain open.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/source/BookSourceExtensions.kt`、`app/src/main/java/io/legado/app/help/source/BaseSourceExtensions.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 144｜全局登记 1453

**原始标题：** Connect the pinned BaseSource rate-limit API to the shared request limiter

- Added the app-facing ConcurrentRateLimiter wrapper with pinned `withLimit`, `withLimitBlocking` and `updateConcurrentRate` entry points. It delegates to the existing process-wide LegadoConcurrentRateLimiter, preserving source-keyed frequency windows without a second counter map or a premature AnalyzeUrl.ConcurrentRecord placeholder.
- This closes the direct ConcurrentRateLimiter dependency imported by BaseSource/AnalyzeUrl. Existing integration-contract limiter tests cover the shared algorithm; this wrapper has not been compiled or independently tested. No CI, APK build or server access.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`app/src/main/java/io/legado/app/help/ConcurrentRateLimiter.kt`、`integration-contract/src/main/kotlin/app/badcat/engine/LegadoConcurrentRateLimiter.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 145｜全局登记 1454

**原始标题：** Migrate the pinned AnalyzeUrl RequestMethod leaf model

- Migrated the exact upstream `io.legado.app.help.http.RequestMethod` enum (GET, POST, HEAD) into `:legado-model-runtime`, preserving the pinned public package, names and order required by AnalyzeUrl.
- Added an app JVM regression for the exposed enum values/order. Test source is authored but not executed. This closes one leaf model only; it does not claim HttpHelper, Cronet, BackstageWebView or AnalyzeUrl runtime completion. No Gradle compile/test, CI, APK build or server access.

- 当前 main 源码复核（HEAD `11fe0cf4220adac09c9181df560931ad29333512`）：仍存在并承载本条实现的文件：`legado-model-runtime/src/main/java/io/legado/app/help/http/RequestMethod.kt`。
- 当前状态：源码效果仍保留；测试、Gradle 编译、CI、APK 验证均未在本次执行。固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`。

### 第三类专属编号 146｜全局登记 1457

**原始标题：** Shared HTTP callback-scoped stream consumption（审计章节标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：SharedHttpHelperAdapter.consumeResponseStream 通过 executeStreaming 消费 callback-scoped InputStream，仅返回 metadata，不伪造 OkHttp Response。
- 源码/测试/CI/验收状态：JVM regression source 已添加未执行；无 Gradle/CI/APK。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 147｜全局登记 1458

**原始标题：** Request.Builder helpers migrated from pinned OkHttpUtils（审计章节标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：迁移纯 request-construction helpers；执行仍由共享 SourceRequestClient 负责。
- 源码/测试/CI/验收状态：JVM regression source 已添加未执行；无 Gradle/CI/APK。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 148｜全局登记 1459

**原始标题：** ResponseBody text/BOM and ZIP decompression（审计章节标题）

- 来源：`docs/audits/legado-runtime-poc3-service-contract-map.md`（可用审计摘要；未恢复原始任务登记全文）。
- 内容：迁移 Utf8BomUtils、ResponseBody.text(encode) 与 ZIP first-entry streaming wrapper。
- 源码/测试/CI/验收状态：JVM regression source 已添加未执行；HTML charset fallback 未独立执行；无 Gradle/CI/APK。
- 固定上游基线：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`（审计文档声明的 pinned upstream；并非每条任务独立提交基线）。



### 第三类专属编号 149｜全局登记 1462

**原始标题：** Add raw byte and caller-owned InputStream APIs

- Added `newCallByteArray()` over the live response owner; it consumes raw entity bytes and closes the response in all cases.
- Added `newCallInputStream()` and `OwnedResponseInputStream`; the stream remains backed by the live OkHttp body, `close()` releases its response owner, and `cancel()` aborts the underlying Call.
- Added adapter regression source for byte and streaming consumption through `executeOwned()`, proving these paths do not fall back to decoded snapshots. Test source is not executed; no Gradle/CI/APK/server action.
- Remaining: compare and complete the full pinned byte/stream/ResponseBody helper ABI and AnalyzeUrl call sites; migrate Cronet runtime artifacts/loader/init. Stage 3 remains open.



### 第三类专属编号 150｜全局登记 1463

**原始标题：** Close an owned response if coroutine cancellation wins handoff dispatch

- Hardened the caller-owned response handoff with the cancellable-continuation `onCancellation` callback. If the coroutine is cancelled after the response is resumed but before the caller receives it, the transferred handle is closed instead of leaking the live response body/socket.
- Removed an unused response reference from the handoff path; cancellation while waiting for headers still cancels the active Call, and the callback closes a response that arrives after cancellation.
- Static source review only. No Gradle/test/CI/APK/server action; the existing lifecycle regression sources remain unexecuted.



### 第三类专属编号 151｜全局登记 1464

**原始标题：** Pin Cronet 152 artifact acquisition and reconcile HTTP helper coverage

- Audited pinned `OkHttpUtils.kt` against current main. Request.Builder query/form/multipart/JSON/header helpers and ResponseBody text/BOM/charset/ZIP helpers are already present with regression sources. `SharedHttpHelperAdapter` already exposes live caller-owned Response/ResponseBody, StrResponse, raw bytes and live InputStream over the single shared transport; added regression coverage for `newCallResponse()` and `newCallResponseBody()`. No duplicate helper implementation or second OkHttpClient was added.
- Pinned `CronetVersion=152.0.7977.54` and `CronetMainVersion=152.0.0.0`; added explicit artifact acquisition for seven Java JARs and five ABIs, plus the pinned upstream ABI MD5 manifest. The task verifies required artifacts and regenerates the manifest; it is not attached to `preBuild`.
- Static source review only. No artifact downloads, Gradle tests/build, CI, APK or server action. Cronet runtime classes, dynamic loader adaptation, interceptor/callback chain, shared-client integration and AnalyzeUrl call-site closure remain open. Stage 3 remains open.



### 第三类专属编号 152｜全局登记 1465

**原始标题：** Restore pinned AppConfig Cronet switch and custom-host map

- Added the pinned `AppConfig.isCronet` preference lookup and the `customHosts/hostMap` JSON facade over the existing default SharedPreferences keys. Values are read on demand, so switching Cronet or editing host mappings does not leave a stale process cache.
- Added Android regression source for default-preference persistence, String/List host-map values and immediate preference changes. This supplies the real host configuration contract required by the upcoming Cronet interceptor/helper migration.
- Static source review only. No Gradle/instrumentation execution, CI, APK, artifact download or server action. Cronet runtime/loader/interceptor/callback integration remains open; Stage 3 remains open.



### 第三类专属编号 153｜全局登记 1466

**原始标题：** Migrate the pinned Cronet 152 dynamic native-loader adaptation

- Added the exact pinned Cronet 152 bytecode adaptation task. It checks the official `cronet_impl_native_java.jar` SHA-256 before patching only the two Cronet native library load call sites; it leaves the original downloaded JAR untouched and delays the loaded flag until successful completion.
- Added the pinned Cronet Loader implementation and host lifecycle facade, using the app module's generated BuildConfig version fields and the already-installed AppConfig context. The app dependency graph now includes the six unmodified Cronet Java JARs plus the adapted native implementation JAR, and release shrinker rules preserve Cronet reflective/JNI entry points.
- The adaptation task depends on the explicit artifact bootstrap task; it is not attached directly to preBuild or CI. The first normal compile that resolves Cronet runtime dependencies will provision the pinned artifacts.
- Static source review only. No artifact download, Gradle execution, test, CI, APK or server action. CronetHelper/engine initialization, callback and upload providers, CronetInterceptor, shared per-proxy client/CookieStore integration and AnalyzeUrl call sites remain open. Stage 3 remains open.



### 第三类专属编号 154｜全局登记 1467

**原始标题：** Correct Cronet version BuildConfig string literals

- Corrected the Kotlin DSL escaping for the two Cronet BuildConfig string fields. The generated Java constants now receive quoted string literals, rather than embedded backslash characters.
- Static source review only. No Gradle/configuration execution, artifact download, tests, CI or APK. The Cronet loader and runtime remain unverified.



### 第三类专属编号 155｜全局登记 1468

**原始标题：** Migrate Cronet engine, callbacks and shared transport integration

- Migrated pinned CronetHelper engine initialization/custom-host mapping, AbsCallBack/NewCallBack/OldCallback response and redirect handling, CallbackResult/CallbackStep, both upload providers, CronetUnavailableException and CronetInterceptor.
- Cronet now enters through an app-layer interceptor provider injected into the existing OkHttpSourceRequestClient. It reuses that per-proxy client's Dispatcher executor and CookieStore jar; it does not create another OkHttpClient. Proxy-scoped clients omit Cronet, and explicit dnsIp/connectTimeout requests stay on the OkHttp path because Cronet cannot honor those request-specific overrides.
- Made the source-cookie request tag and cookie-merge contract public across the app/integration-contract module boundary. Cronet request/redirect cookies use the same LegadoCookieStoreJar; response cookies are saved only when the existing CookieJar marker requests persistence.
- Added integration-contract regression source proving the Cronet provider receives the exact shared dispatcher executor/jar, is ordered before decompression, and is omitted from proxy clients. Test source has not been executed.
- Static source review only. No Cronet artifact download, Gradle compile/test, CI, APK or server action. AnalyzeUrl call-site closure and runtime execution/acceptance remain open; Stage 3 remains open.



### 第三类专属编号 156｜全局登记 1469

**原始标题：** Restore the AnalyzeUrl app call-site adapter over shared transport

- Added the fixed-package `io.legado.app.model.analyzeRule.AnalyzeUrl` app runtime entry used by existing `JsExtensions.kt` call sites (`ajax`, `ajaxAll`, `ajaxTestAll`, `connect`, downloads, archive fetches and font fetches). It binds the real `BaseSource`, `Book`, `BookChapter`, Rhino script scope, source variables and request context.
- URL initialization now runs pinned `@js` / `<js>`, AnalyzeUrl-mode `{{...}}`, URL-option parsing/page tokens and URL-option `js` before query/form encoding. Normal text, binary `type`, raw Response and InputStream calls use the installed `SourceRequestClient` via `SharedHttpHelperAdapter`; the same app factory-owned transport, CookieStore and source limiter are reused.
- `BadcatReadingEngineFactory.create()` installs its existing `SourceLoginSessionRequestClient` and shared limiter into `AnalyzeUrlHttpRuntime`; no second OkHttp client is created.
- Added regression source for static option parsing, shared transport dispatch, query encoding and skipRateLimit. Tests have not been executed.
- Explicit remaining boundaries: upstream `UrlOption` nested public ABI, mutable header-map semantics, `getGlideUrl`/media-item helper parity, multipart upload, WebView/webJs and full exception/call-time parity require further closure. The new adapter is not a claim of complete AnalyzeUrl parity.
- Static source review only. No Gradle compile/test, Cronet artifact download, CI, APK or server action. Stage 3 remains open.



### 第三类专属编号 157｜全局登记 1470

**原始标题：** Migrate AnalyzeUrl UrlOption and network-option helpers

- Added the pinned nested `AnalyzeUrl.UrlOption` class and public `AnalyzeUrl.paramPattern` ABI, including headers/body coercion, retry/type/webView/webJs, timeout, redirect, dnsIp/resolveIp, js/bodyJs, serverID and WebView delay accessors.
- Migrated the pinned `AnalyzeUrlNetworkOptions.kt` helper implementation for timeout/boolean parsing, IPv4/IPv6 dnsIp parsing, scoped DNS, proxy incompatibility, redirect-before-WebView decision and derived timeout policy. Actual source requests continue to use the existing SourceRequestFactory/SourceRequestClient policy path; these helpers do not instantiate a new client owner.
- Added regression source for UrlOption getters/setters and coercion boundaries. Tests have not been executed.
- Static source review only; no Gradle compile/test, Cronet artifact download, CI, APK or server action. Mutable headerMap, multipart, Glide/media, WebView/webJs and complete AnalyzeUrl response/error timing remain open.



### 第三类专属编号 158｜全局登记 1471

**原始标题：** Preserve mutable AnalyzeUrl headerMap and CookieStore semantics

- Request creation now replays JS-visible `headerMap` additions, edits and removals into the shared SourceRequestFactory while keeping the source-level `proxy` field separate from URL-option/script-added ordinary headers.
- Restored AnalyzeUrl's per-request CookieStore merge and CookieJar marker behavior through the existing app CookieStore facade, which is backed by the same persistent/session store used by the shared source transport. No second cookie database or HTTP client is introduced.
- Added regression source for mutable header-map changes and updated shared-transport tests to install/reset a fake CookieStore backend. Tests have not been executed.
- Static source review only. Glide request headers/media integration, multipart, WebView/webJs and full response/error timing remain open; no Gradle/test/CI/APK or server action.



### 第三类专属编号 159｜全局登记 1472

**原始标题：** Migrate AnalyzeUrl multipart upload through the shared transport

- Added a typed multipart-part contract to SourceHttpRequest at the end of the data class to preserve existing positional constructor compatibility. File-backed parts are reopened for each write; ByteArray and String payloads are replayable across retries; ordinary fields, names, filenames, MIME types and multipart subtype are retained.
- The existing OkHttpSourceRequestClient builds MultipartBody and executes it through its existing per-proxy client, CookieStore/CookieJar, redirect, timeout and retry path. Ambiguous simultaneous string-body and multipart requests are rejected.
- AnalyzeUrl.upload() parses the pinned JSON form map, replaces the exact fileRequest marker with supplied file metadata, preserves other file/map and scalar fields, forces POST, enters the shared source limiter and returns the actual StrResponse through SharedHttpHelperAdapter. No second client or one-shot stream is introduced.
- Added transport-body and app-dispatch regression sources. Static source review only; tests have not been executed. No Gradle, CI, APK, artifact download or server action. Glide/media, WebView/webJs and remaining response/error timing parity remain open.



### 第三类专属编号 160｜全局登记 1473

**原始标题：** Restore AnalyzeUrl GlideUrl headers over the shared image request path

- Migrated the pinned public `AnalyzeUrl.getGlideUrl(): GlideUrl` behavior and `GlideHeaders` adapter. It calls the same AnalyzeUrl cookie merge and exposes the resolved URL plus source/URL-option headers to Glide without copying away the live header map.
- Added a focused regression source covering the resolved image URL, source Referer/User-Agent headers and URL-option headers. The app's existing `SourceCoverModel → ReadingEngine.fetchCoverImage → SourceHttpGateway` image path remains the production shared-transport route; no parallel OkHttp client or CookieStore was added.
- Media3 playback is still not closed: the current local `getMediaItem()` returns a URI-only MediaItem and the pinned ExoPlayer header transport/cache stack has not been migrated. Full pinned Glide fetcher/decoder option parity also remains open.
- Static source review only; tests have not been executed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 161｜全局登记 1474

**原始标题：** Preserve source login headers for caller-owned live responses

- Extended `SourceLoginSessionRequestClient` to apply the same pinned source/login/URL-option header merge before delegating `executeOwned()`. This keeps authentication semantics intact for streaming consumers that take ownership of the live OkHttp Call/ResponseBody, including the upcoming Media3 DataSource host.
- Added regression source asserting saved login headers reach the owned request and the exact live response owner is returned unchanged. No additional client is created by the production adapter.
- Static source review only; tests have not been executed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 162｜全局登记 1485

**原始标题：** Restore pooled BackstageWebView and source-aware host dispatch

- 日期：2026-12-17。
- Migrated the pinned non-rule WebView service stack: `WebViewRequestConfig`, `VisibleWebView`, `PooledWebView`, `WebViewPool`, `WebSettingsExtensions` and `BackstageWebView`. Request configuration moves User-Agent into WebSettings and strips the CookieStore internal marker and proxy header from additional request headers. The pool removes stale pinned JavaScript interface names before reuse.
- `RhinoSafeSourceJavaExtensions` now carries the current source's retained `rawJson` and navigation context to `RhinoSourceHostCapabilities`. The SharedPreferences host materializes the actual app `BookSource`, verifies `getKey() == sourceId`, obtains `getHeaderMap(true)`, and routes `webView`, `webViewGetSource` and `webViewGetOverrideUrl` through `BackstageWebView`. The source ID remains the CookieStore synchronization tag; no second OkHttp client or CookieStore was introduced.
- `BackstageWebView(isRule=true)` deliberately remains fail-closed. The pinned `WebJsExtensions`/`RssJsExtensions` JavaScript rule bridge has not been migrated; no reduced same-name bridge or silent-success placeholder was added.
- Added unit regression sources for WebView header filtering/preload eligibility and Android instrumentation sources for source-aware HTML/JavaScript evaluation and pooled interface-name cleanup. Tests have not been executed.
- Remaining `JsExtensions` service dependencies absent from the current tree include `SourceHelp`, `SourceVerificationHelp`, `VerificationResult`, `BatchContentContext`, `ThemeConfig`, `OnLineImportActivity` and `BottomWebViewDialog`. Their real call contracts and UI/service ownership remain open; do not replace them with empty classes or `Any?`.
- Static source review only; no Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 163｜全局登记 1486

**原始标题：** Restore SourceConfig with live catalog ownership

- 日期：2026-12-17。
- Migrated pinned `SourceConfig` score APIs (`setBookScore`, `getBookScore`, `getSourceScore`) and source-owned preference cleanup. The cleanup derives protected source identities from the existing Room-backed `FileBookSourceCatalog`, then applies the pinned longest-known-source-prefix ownership rule so overlapping source names do not delete another source's score keys.
- Catalog read failure now aborts preference cleanup; it never treats an unreadable catalog as empty. No new database/table or second source writer was introduced.
- Added pure unit regression sources for overlapping source prefixes, protected owners and empty removal. Tests have not been executed.
- `SourceHelp` itself remains open: it also owns source lookup/CRUD, 18+ import filtering, sorting, cache/shared-global invalidation and active reader source selection. Current tree lacks the pinned `ReadBook`/`AudioPlay`/`ReadManga` context owners and an RSS catalog writer; those gaps must be handled explicitly rather than hidden behind a partial same-name facade.
- Static source review only; no Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 164｜全局登记 1487

**原始标题：** Migrate BookSource SourceHelp onto the existing Room catalog

- 日期：2026-12-17。
- Added atomic `LegadoRoomBookSourceCatalog.removeAll()`: it validates every requested typed BookSource row, raw JSON extension and SearchBook child snapshot before the first cascade delete. If any later target is inconsistent, the transaction rolls back and earlier sources remain intact.
- Added `adjustSortNumber()` through the catalog's lossless persist path. It repairs duplicate/out-of-range customOrder values while retaining unknown BookSource JSON fields. `FileBookSourceCatalog` exposes both operations.
- Migrated the supported BookSource portion of `SourceHelp`: key lookup materializes the actual app `BookSource` from retained rawJson and checks identity; insert applies the pinned 18+ host list; enable, single/bulk delete, BookSourcePart delete and order repair use the existing Room writer. Successful deletion then clears SourceConfig-owned keys, shared JS globals and AppCacheManager source variables.
- RSS CRUD remains fail-closed because no RSS catalog/article writer exists. Video playback remains fail-closed because its UI/service owner is absent. The pinned active-reader fallback through ReadBook/AudioPlay/ReadManga is not claimed; current lookup requires an explicit source key.
- Added Room instrumentation regression sources for atomic multi-source deletion and order repair preserving unknown JSON. Tests have not been executed. The 18+ domain asset was migrated from the pinned commit.
- Static source review only; no Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 165｜全局登记 1488

**原始标题：** Restore the pinned JavaScript ThemeConfig projection

- 日期：2026-12-17。
- Migrated the exact `ThemeConfig.getDurConfig(context)` day/night projection used by `JsExtensions`, including the pinned `Config` field set, equality/hash behavior and `toMap()` keys. Restored the eight pinned Material Design fallback color resources used when preferences are absent.
- This closes the JavaScript theme-config read projection only; the broader theme editor/apply lifecycle (custom theme import/export, background image download/cache, activity recreation) is not claimed as migrated.
- Removed unused `SourceVerificationHelp` and `VerificationResult` imports from the current `JsExtensions` interface; its active browser/verification path is through `RhinoSourceHostCapabilities`, whose interactive UI methods remain fail-closed. The pinned verification attempt/result lifecycle is still open and must not be considered complete.
- Added a unit regression source for the exact `Config.toMap()` field names and nullable background path. Tests have not been executed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 166｜全局登记 1489

**原始标题：** Restore verification attempt/result coordination

- 日期：2026-12-17。
- Migrated the pinned `VerificationResult` variants, `VerificationFlightRegistry`, source/host-scoped flight key normalization, owner/waiter coalescing, retry-on-abandon, failure propagation, timeout, cancellation and lease cleanup.
- Restored `SourceVerificationHelp` attempt lifecycle: unique result keys, waiter thread wakeup, UI close callback attachment, cancellation cleanup, `checkResult`/`setResult`/`getResult`/`clearResult`, and the pinned Response/Refetch behavior.
- Replaced direct Activity launches with an explicit lifecycle-bound `SourceVerificationUiHost` registry. No host is installed yet; browser/captcha requests therefore fail closed with a clear error instead of fabricating an empty response or successful verification. The real WebJsExtensions/BottomWebViewDialog/VerificationCodeActivity UI owner remains open.
- Restored the `JsExtensions` imports and call-site types for `SourceVerificationHelp` and `VerificationResult`.
- Added unit regression sources for coalescing, abandonment/retry, failure propagation, host-key normalization and flight eligibility. Tests have not been executed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 167｜全局登记 1490

**原始标题：** Migrate pinned RssJsExtensions host bridge

- 日期：2026-12-17。
- Migrated the pinned `RssJsExtensions` implementation into its original package, preserving weak Activity/source ownership, source `put/get` helpers, search/add-book/photo actions, login routing, RSS/search/explore navigation, active reader Book/Chapter selection and AnalyzeRule content/URL APIs.
- This is the RSS/reader host superclass only. `WebJsExtensions` request callback bridge, BottomWebViewDialog, VerificationCodeActivity host installation and browser/captcha end-to-end lifecycle remain open. No UI host is installed by this change; verification remains fail-closed.
- Added source-contract regression coverage for the migrated host API and routing anchors. Tests have not been executed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 168｜全局登记 1491

**原始标题：** Migrate pinned WebJsExtensions asynchronous WebView bridge

- 日期：2026-12-17。
- Migrated the pinned WebJsExtensions implementation from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a into its original package, retaining its RssJsExtensions inheritance, weak WebView/callback references, navigation coroutine context, config forwarding, asynchronous request dispatch, CacheManager in-memory result handoff, JavaScript success/error callbacks, synchronous JavaScript API wrappers and both complete injection scripts.
- Unified nameJava, nameCache, nameSource and nameBasic with WebViewJavascriptInterfaceNames, the exact registry already used by WebViewPool.release() for interface cleanup. This prevents per-class random bridge names from escaping pooled-WebView cleanup. Added a registry-owned result callback name while retaining the pinned random URL and JS injection structure.
- Added source-contract regression coverage for request dispatch, all async bridge operations, cache callback handoff, injection scripts and pool-name consistency. Tests have not been executed.
- This migrates the bridge implementation only. BackstageWebView still fails closed for rule mode; BottomWebViewDialog installation, VerificationCodeActivity and SourceVerificationUiHost lifecycle remain open. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 169｜全局登记 1492

**原始标题：** Close BottomWebViewDialog dependency inventory before host migration

- 日期：2026-12-17。
- Rechecked the pinned BottomWebViewDialog (1363 lines) and VerificationCodeDialog against the current main tree. Confirmed WebViewPool, PooledWebView, WebJsExtensions and WebCacheManager already exist; WebCacheManager delegates to the existing CacheManager facade, so these are not missing migrations.
- BottomWebViewDialog remains blocked by absent DialogWebViewBinding/layout, OnLineImportActivity, HandleFileContract, NoStackTraceException, HTTP response helpers, selector types, Download, ACache/GSON/serialization helpers and UI extensions. VerificationCodeDialog separately requires BaseDialogFragment, its binding/layout, VerificationCodeViewModel, ImageProvider, PhotoDialog, alert/theme/viewbinding helpers. VerificationCodeActivity requires BaseActivity and ActivityTranslucenceBinding.
- No placeholder or duplicate HTTP/Cookie/WebView owner was introduced. SourceVerificationUiHost remains uninstalled; verification stays fail-closed. No source migration is claimed in this inventory record. Tests, Gradle, CI and APK were not run.



### 第三类专属编号 170｜全局登记 1493

**原始标题：** Migrate pinned generic SelectItem dialog contract

- 日期：2026-12-17。
- Migrated the exact pinned upstream `io.legado.app.lib.dialogs.SelectItem<T>` data class (blob `71a8f613a45a6b57673cbe09d5352637d4cf2ef4`) into the app module. It preserves generic typed values, nullable values, title and title-based toString() behavior; no selector implementation or UI behavior is fabricated.
- Added JVM contract regression source for generic, nullable and structured values. Tests have not been executed.
- This closes only the leaf SelectItem type required by HandleFileContract and BottomWebViewDialog. HandleFileContract still requires HandleFileActivity, IntentData, RealPathUtil, externalFiles and URI/file helpers; BottomWebViewDialog still has additional missing bindings, online-import flow, HTTP/download/UI dependencies. SourceVerificationUiHost remains uninstalled and fail-closed. No Gradle, CI or APK action.



### 第三类专属编号 171｜全局登记 1494

**原始标题：** Migrate pinned IntentData handoff store

- 日期：2026-12-17。
- Migrated the exact pinned `io.legado.app.help.IntentData` implementation from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9 (upstream blob `9e6bcb360aa0f2cf90a939d4313c9df5649a7df0`). Preserves synchronized keyed/generated-key put, nullable input behavior, typed one-shot get/removal and UUID keys without changing its in-memory ownership semantics.
- Added JVM contract regression source for keyed and generated-key values, one-shot consumption, null handling and replacement. Tests have not been executed.
- Dependency inventory correction: current main already contains `RealPathUtil`, `Context.externalFiles`, URI read/write/stream/PFD helpers and `SelectItem<T>`; these must be reused. `HandleFileContract` remains open because `HandleFileActivity` and its real UI dependencies are not yet migrated. BottomWebViewDialog remains blocked by its remaining UI/layout/import/download dependencies. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 172｜全局登记 1495

**原始标题：** Migrate pinned activity-result contracts

- 日期：2026-12-17。
- Migrated the exact pinned `io.legado.app.utils.ActivityResultContracts.kt` source from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9. Includes the nullable-launch convenience extension, image selection contract with ACTION_GET_CONTENT/PickVisualMedia fallback and request-code/result preservation, plus the generic StartActivityContract.
- This closes the missing image-picker contract dependency used by HandleFileActivity; it does not claim HandleFileActivity or file-picker flow is migrated. The source depends on AndroidX Activity Result APIs already referenced by the pinned Android app; no duplicate picker implementation was added. No dedicated runtime test was executed or added in this source-only migration.
- Next: migrate and close HandleFileActivity's true dependencies in order (permission API, Base/VM activity host, file picker UI/viewmodel, layouts/resources, and upload flow); do not introduce placeholder host classes. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 173｜全局登记 1496

**原始标题：** Migrate pinned permission contracts and registry

- 日期：2026-12-17。
- Migrated the pinned permission API leaf contracts: OnErrorCallback, OnPermissionsDeniedCallback, OnPermissionsGrantedCallback, OnPermissionsResultCallback, OnRequestPermissionsResultCallback, RequestPlugins and Permissions (including exact permission strings, group membership/order and Android R storage-permission selection) from LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- Added JVM contract regression source for exact permission names and stable group membership/order. Not executed. This is only the permission API/registry layer; Request, RequestManager, PermissionActivity and PermissionsCompat remain unmigrated, so HandleFileActivity is not yet closed.
- No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 174｜全局登记 1497

**原始标题：** Migrate pinned DirectLinkUpload and default rules

- 日期：2026-12-17。
- Migrated the exact pinned `io.legado.app.help.DirectLinkUpload` implementation (upstream blob `43f488b224f56dfb77d8796e8258997caf90062d`) and `defaultData/directLinkUpload.json` (blob `e18238118b17d9098c44d25b193c6cd1927f17e3`). Reuses existing ACache, GSON, FileUtils, ZipUtils, externalCache, NoStackTraceException, AnalyzeRule and the existing AnalyzeUrl.upload multipart transport; no parallel HTTP owner introduced.
- Added JVM contract source for Rule defaults, compression/expiry fields and summary projection. Not executed. This closes the upload service dependency used by HandleFileViewModel at source level, but does not close file picker/activity host or claim runtime validation.
- No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 175｜全局登记 1498

**原始标题：** Migrate pinned coroutine Activity Result launcher adapter

- 日期：2026-12-17。
- Migrated the exact pinned upstream `io.legado.app.utils.ActivityResult.kt` (blob `06d6dc47a058f1df274c78cb7432f25333e9ad76`). This supplies `AppCompatActivity.registerForActivityResult(contract)` as a suspendable launcher, preserving the upstream continuation/resume, launch-options, unregister and contract access behavior.
- This closes the missing Activity Result await-adapter dependency referenced by `PermissionActivity`; it does not close `PermissionActivity` or the permission runtime. The remaining known blocker is `AlertDialog.applyTint()` and its pinned theme/selector dependencies, which are absent from this main tree. No substitute tint implementation or placeholder was introduced.
- Source-only migration. No runtime test, Gradle, CI, APK, artifact download or server action was performed.



### 第三类专属编号 176｜全局登记 1499

**原始标题：** Migrate pinned theme selector and preference substrate

- 日期：2026-12-17。
- Migrated exact pinned upstream `Selector.kt` (`f9985528f73a4eeceba8606e40e0ec54f1ac709a`), `ThemeStore.kt` (`31024a1992b6ba4956cf4f8dca8fb06fe79702b7`), `ThemeUtils.kt` (`4599942f142380a8dbd44aaf803dae7b87e2f4a1`) and `ThemeStorePrefKeys.kt` (`47161032675db591e4c161efb9f6f826720c435f`).
- These are real prerequisites for upstream `DialogExtensions.applyTint()`: selector state-list construction, persisted theme color access and theme-attribute resolution. Existing `ColorUtils` is reused. This dependency-layer migration does not claim `AlertDialog.applyTint()`, `TintHelper`, context theme extensions, theme resources or PermissionActivity complete.
- Source-only migration. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 177｜全局登记 1500

**原始标题：** Close pinned AlertDialog tint dependency substrate

- 日期：2026-12-17。
- Migrated the exact pinned upstream `TintHelper.kt` (blob `055b048210c3e2684dc06802324b7fa7167cc9f9`) and `DialogExtensions.kt` (blob `7bf4e91ec91febe1607b2dc64107dba75646d91a`), including `AlertDialog.applyTint()`, input-method/layout helpers and dialog system-bar/screen-on helpers.
- Added the exact 20 tint color resource names/values consumed by `TintHelper` in a dedicated resource file, avoiding wholesale import of the upstream colors.xml and duplicate existing app color definitions.
- Added the three required Context theme extensions (`accentColor`, `backgroundColor`, `filletBackground`) reusing pinned `ThemeStore` and existing `dpToPx`. Added the two narrow View tint extensions consumed by DialogExtensions. Since current Badcat `AppConfig` has no upstream `isNightTheme` property, their default uses Android's resolved `uiMode`; this is an explicit host adaptation, not a second theme-state owner.
- This closes the tint/theme source dependency required by PermissionActivity's `AlertDialog.applyTint()`. It does not migrate PermissionActivity, Request/RequestManager/PermissionsCompat, Manifest registration, or claim runtime/build validation. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 178｜全局登记 1501

**原始标题：** Migrate pinned permission runtime and activity host

- 日期：2026-12-17。
- Migrated the exact pinned upstream `Request.kt` (`64795f721b7da8a87ab9282b5223cda85990e6d4`), `RequestManager.kt` (`734805556f107f810b81b26a4531f8efaddaa5b2`), `PermissionsCompat.kt` (`c29eb31d778f21d9856f53c080dc2900ff53c3e5`) and `PermissionActivity.kt` (`7b783173beff091adfad7cf2216af0648655b973`). This restores queued permission requests, callback delivery, Android runtime permission requests and the special settings routes for storage management, notifications, battery optimization and overlay access.
- Reused existing `RequestPlugins`, `Permissions`, callback interfaces, `ActivityResult.kt`, `DialogExtensions.applyTint()`, `AppLog`, `toastOnUi`, `Context.startActivity` and `NoStackTraceException`; no duplicate helper/owner was introduced.
- Registered the non-exported `PermissionActivity` in the manifest with the pinned translucent AppCompat DayNight theme. Added the six permission declarations used by the migrated runtime and the four required Chinese UI strings. The theme resource reproduces the pinned upstream Activity.Permission window behavior.
- Source-only migration. No tests, Gradle, CI, APK, artifact download or server action. This closes the permission runtime/host dependency layer, not the remaining HandleFileActivity/file-picker UI chain; no runtime behavior or build success is claimed.



### 第三类专属编号 179｜全局登记 1502

**原始标题：** Migrate pinned file-flow ViewModel substrate

- 日期：2026-12-17。
- Migrated the pinned `BaseViewModel` (`92edd1bc0209e14db179f8c769f8c93f70906c03`), `HandleFileViewModel` (`6eb110db1c37255299e38b62b3a560e129d82494`) and `FilePickerViewModel` (`d444f49d1a52fa39d2488aad895ff265fe89d1a8`). The two feature ViewModels retain the upstream upload, local DocumentFile/file save, directory listing/filtering, folder creation and LiveData update/error paths.
- The current Badcat tree has no `io.legado.app.App` Application subclass. The BaseViewModel context accessor therefore uses its existing AndroidViewModel Application instance directly (`getApplication<Application>()`), preserving the context owner without inventing/registering a second Application class. It reuses the existing Coroutine wrapper, DirectLinkUpload, DocumentFile, FileUtils, URI/file helpers, NoStackTraceException and toast helper.
- This closes only the ViewModel layer. HandleFileContract/HandleFileActivity/FilePickerDialog remain blocked by the absent BaseActivity/VMBaseActivity, BaseDialogFragment, view-binding layouts, adapter/widget dependencies and their resources; no placeholder host was added. Source-only migration; no tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 180｜全局登记 1503

**原始标题：** Migrate pinned RecyclerView adapter substrate

- 日期：2026-12-17。
- Migrated pinned `RecyclerAdapter` (`f0741c88b330bbb1932124d9389453c69c472250`), `ItemViewHolder` (`da57d462752e79d11a31beda5ca0674f2661a53b`), `ItemAnimation` (`2285c824245787c55e788c61da7f99efe578c644`), `CoroutineExtensions` (`2f6c1400b89d6659891b599775eaa7290ee27d4e`) and the original `FilePickerIcon.java` image-byte asset (`138b2be3e6474b821e01db636dafbaa0e97bf3d5`).
- The adapter retains header/footer handling, typed ViewBinding holders, item click/long-click callbacks, DiffUtil update/version fencing, drag/update pause state, GridLayoutManager span sizing and item animations. Reused the current app Coroutine wrapper and added the missing pinned timeout/cancellation helpers.
- The only source adaptation replaces the absent Splitties Views `onLongClick` extension with Android's equivalent `setOnLongClickListener`, preserving the callback's Boolean consumed result and returning false when the item no longer exists. No extra dependency or parallel adapter was introduced.
- These files close reusable adapter/animation/icon prerequisites for FilePickerDialog; BaseDialogFragment, BaseActivity/VMBaseActivity, FilePickerDialog's generated bindings/layouts, custom widget dependencies and remaining resources are still open. Source-only migration; no tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 181｜全局登记 1504

**原始标题：** Migrate pinned dialog fragment base lifecycle

- 日期：2026-12-17。
- Migrated pinned `BaseDialogFragment` (`59ea92f26028fa1b17e53f3a338e7fac6875796e`) and the exact narrow `View.disableAutoFill()` behavior extracted from pinned `ViewExtensions.kt` (`c2f7169ba4348959925b8725e1a04479e9003eb7`). This restores DialogFragment layout construction, duplicate-show fencing, lifecycle callback ordering, dismiss handling/configuration recreation behavior, coroutine execution helper, live-bus hook and TextInputLayout parent lookup.
- The current Badcat host does not implement Legado's `AppConfig.isEInkMode` or the three E-Ink dialog border resources. That optional branch is explicitly deferred; normal dialog background, soft-keyboard adaptation, autofill exclusion and lifecycle behavior remain. The background lookup passes the actual Fragment context to ThemeStore instead of relying on an uninstalled global app-context owner.
- This closes BaseDialogFragment's normal-use dependency for FilePickerDialog. BaseActivity/VMBaseActivity and FilePickerDialog's generated binding/layout, custom widgets, alert/theme/viewbinding helpers and remaining resources are still open. Source-only migration; no tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 182｜全局登记 1505

**原始标题：** Close BaseDialogFragment view ID resource contract

- 日期：2026-12-17。
- Restored the `io.legado.app.R` import required by the pinned BaseDialogFragment's `R.id.vw_bg` lookup and added the shared `vw_bg` ID resource declaration. The ID is a resource contract only; it does not invent a layout or alter the dialog's normal path.
- Source/resource-only correction. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 183｜全局登记 1506

**原始标题：** Migrate pinned alert DSL and lifecycle-safe ViewBinding delegates

- 日期：2026-12-17。
- Migrated pinned `AlertBuilder` (`e791566303d6328eb5c06358ba4a7af6ae58ed70`), `AndroidAlertBuilder` (`0998ce5d5cc3a8945e0d532748b97bbbafb4caca`), `AndroidDialogs` (`7690a47c32184cb4ae2520397d11b8ab53f3c787`) and the three pinned ViewBinding delegate files (`321181022265ddcdbbd34700f9b82f78c1b52791`, `fb713cd6689625b35636961d3810a7aec9c79404`, `10a23ce3c67da6e0e55a7cf466755fc67d64eb99`).
- This restores the upstream Context/Fragment alert DSL used by FilePickerDialog and the Fragment/Activity binding delegates with lifecycle cleanup. The builder retains standard AlertDialog button/list/callback behavior and uses the already migrated AlertDialog.applyTint path.
- The optional upstream E-Ink alert border branch was omitted because this host has no E-Ink mode setting or matching border resources; normal dialog creation/show/tint behavior remains. Added the missing `yes`/`no` string resource keys required by AlertBuilder. Existing AndroidX AppCompat/Fragment/Core, lifecycle and Material dependencies are reused.
- FilePickerDialog itself is not yet migrated: it still needs the file-picker layouts/bindings, VerticalDivider drawable/color, custom AccentBgTextView/TextInputLayout/AutoCompleteTextView and remaining file chooser menu/icon resources. BaseActivity/VMBaseActivity and HandleFileActivity remain open. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 184｜全局登记 1507

**原始标题：** Migrate pinned file-picker divider and accent action widget

- 日期：2026-12-17。
- Migrated pinned `VerticalDivider` (`2ea450d4c59f639a34e246babd22cf3db040a3a8`), its exact `ic_divider` drawable (`21a88f21ad4b351cec4385fa17d0dabf7fcd9e54`) and `AccentBgTextView` (`4cdc562dc71b3aa453a4ebf6780a15272d5040bb`).
- Added the exact upstream `bg_divider_line` and edit-preview accent color values; `accent` resolves to the pinned Material Design `md_pink_800` value (#AD1457). Added the `AccentBgTextView.radius` styleable contract in a dedicated resource file to avoid replacing unrelated host attributes.
- Reuses existing `Selector`, `ThemeStore`, `ColorUtils`, `dpToPx` and `Context.getCompatColor`; no duplicate conversion/theme implementation added. This closes two concrete FilePickerDialog widget dependencies. The file-picker layouts/bindings, remaining custom text widgets, menu/icon, BaseActivity/VMBaseActivity and HandleFileActivity remain open. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 185｜全局登记 1508

**原始标题：** Migrate pinned file-picker text widgets and theme accessors

- 日期：2026-12-17。
- Migrated pinned `TextInputLayout` (`015e848c35948ebe18848415a99fafaa545a7571`) and `AutoCompleteTextView` (`78fd8884be96b4b4d9f5f918ade714d53b860421`), its dropdown row layout (`2cc6daa2cca855e01e13559085e305dc2789ae92`) and clear icon (`dfa860c0034cc432b72722840a3c11914e6e42db`).
- Added the narrow pinned MaterialValueHelper accessors needed by the already migrated AlertDialog and file-picker widgets: Context accent/primary/dark-theme colors, primary and disabled text colors, rounded dialog background and popup background. The required four Material palette values are pinned upstream values. Existing ThemeStore, ColorUtils, dpToPx, ContextCompat and getCompatColor are reused.
- Added the small View.gone/visible helpers used by AutoCompleteTextView. This closes the custom text-widget dependencies in FilePickerDialog and resolves Context.accentColor/filletBackground references from DialogExtensions. FilePickerDialog itself still has a host mismatch: current AppConfig exposes themeMode but no isNightTheme property; resolve the equivalent pinned theme-state contract before migrating its code. BaseActivity/VMBaseActivity, file-picker layouts/bindings/menu/icon and HandleFileActivity remain open. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 186｜全局登记 1509

**原始标题：** Deduplicate shared dialog theme extensions

- 日期：2026-12-17。
- Reconciled the file-picker theme helper with the already migrated `DialogThemeExtensions.kt`: removed duplicate `Context.accentColor` and `Context.filletBackground` declarations. Those remain owned once by DialogThemeExtensions; FilePickerThemeExtensions now contains only its additional primary/dark/text/popup helpers.
- This is a compile-closure correction to 1508, not a second theme implementation. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 187｜全局登记 1510

**原始标题：** Migrate pinned FilePickerDialog and its resource closure

- 日期：2026-12-17。
- Migrated pinned `FilePickerDialog` (`8364ecf25fea1f3226497dba0f3e87acddc783f7`) and its layouts, file chooser menu, folder icon and selection drawable:
  - `app/src/main/res/layout/dialog_file_chooser.xml` (`6c5f87ae3ac4d5b3f2c627775e51112cd130b47f`)
  - `app/src/main/res/layout/item_file_picker.xml` (`3c491c31982c008e9f4cadb793c7f0d9a73fd7cf`)
  - `app/src/main/res/layout/item_path_picker.xml` (`c6c47c49eb3cd418674baefe7a8ba56c87b6ca6c`)
  - `app/src/main/res/layout/dialog_edit_text.xml` (`a857a3da74d0a248fb0b6e04c8122d636a9c5df2`)
  - `app/src/main/res/menu/file_chooser.xml` (`572fc3e2df232e34ed5c4cdb77e66dd224f4691e`)
  - `app/src/main/res/drawable/shape_radius_1dp.xml` (`d8e0c3f872b8e4c6f069c305b08f90f75c4142f3`)
  - `app/src/main/res/drawable/ic_create_folder_outline.xml` (`8428fd381458c04daddc68c785bcc2c173f74368`)
- Reuses BaseDialogFragment, RecyclerAdapter/ItemViewHolder, FilePickerViewModel, FilePickerIcon, VerticalDivider, TextInputLayout/AutoCompleteTextView, AlertBuilder DSL, ViewBinding delegate, DialogExtensions, ConvertUtils and FileUtils. Added a narrow default-theme Menu.applyTint adapter for the file chooser action icon.
- Replaced missing `AppConfig.isNightTheme` with a Context extension derived from existing `themeMode` and system UI mode for Auto; no fake AppConfig field. Added required strings, palette and toolbar styles.
- This closes FilePickerDialog only. BaseActivity/VMBaseActivity, HandleFileActivity, HandleFileContract and Activity/Manifest host wiring remain open. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 188｜全局登记 1511

**原始标题：** Close FilePickerDialog theme-extension imports

- 日期：2026-12-18。
- Corrected two source-level import omissions in the newly migrated file-picker UI: explicitly import the Context.isNightTheme extension used by FilePickerDialog, and android.graphics.drawable.GradientDrawable used by FilePickerThemeExtensions.
- This is a narrow source-closure repair to 1510; it does not claim HandleFileActivity/HandleFileContract or BaseActivity host closure. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 189｜全局登记 1512

**原始标题：** Migrate BaseActivity locale/theme prerequisites

- 日期：2026-12-18。
- Migrated pinned `AppContextWrapper` (locale selection, system-locale fallback, persisted font scale and configuration-context wrapping), `ConfigurationExtensions` (`sysConfiguration` and night-mode projection), and the pinned `Theme` enum required by BaseActivity.
- Restored the exact upstream popup-menu view class names on the existing AppConst owner; retained its current app-context/Android-ID implementation without replacing it.
- These are leaf prerequisites only. BaseActivity still needs its real theme/background, TitleBar, system-bar, toolbar-menu and window utility dependencies; VMBaseActivity, HandleFileContract/HandleFileActivity, binding/layout and Manifest host remain open. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 190｜全局登记 1513

**原始标题：** Migrate pinned Activity window and system-bar helpers

- 日期：2026-12-18。
- Expanded the existing ActivityExtensions owner with pinned window-size calculation (API 30+ insets-aware, legacy display fallback), fullscreen flags, automatic status/navigation bar colors and icon contrast, keep-screen-on, system-bar toggling and navigation-bar inspection helpers. Retained the existing dialog-fragment helper.
- Added the pinned status-bar scrim color in a dedicated resource file and the View.hideSoftInput() helper used by BaseActivity.finish(); reused existing ColorUtils, getCompatColor and Splitties input-method service.
- The upstream help-document convenience was not copied because this host has no TextDialog implementation; it is not needed by BaseActivity. BaseActivity still awaits TitleBar, ThemeConfig background image, toolbar/menu helpers and theme/system-bar integration. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 191｜全局登记 1514

**原始标题：** Restore pinned menu tint and toolbar contrast helpers

- 日期：2026-12-18。
- Replaced the file-picker-only Menu.applyTint helper with the shared pinned menu tint owner: Theme-aware action/overflow icon tinting, SearchView tinting, open-menu icon visibility/tint, menu transaction fencing and long-click action-view helper. Existing FilePickerDialog call sites retain the default one-argument API.
- Added the missing toolbar foreground contrast calculation and transparent-navigation-bar projection to the existing theme extension owner, reusing ThemeStore and the already migrated primary/background color accessors. Used platform white/black constants for the pinned MD white/black values to avoid importing an unrelated palette resource bundle.
- BaseActivity still awaits TitleBar, its popup action host, background-image loading and final host integration. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 192｜全局登记 1515

**原始标题：** Migrate pinned Intent JSON handoff extensions

- 日期：2026-12-18。
- Migrated the pinned IntentExtensions owner: JSON extra writing plus typed object/array reads. Reuses the existing `legado-model-runtime` GSON instance and its strict project deserialization helpers; no second serializer or Intent payload store is introduced.
- This is the standalone leaf prerequisite used by HandleFileContract/HandleFileActivity for `otherActions` handoff. The contract/activity pair is still not migrated or claimed closed; HandleFileActivity remains blocked on BaseActivity/VMBaseActivity, ActivityTranslucenceBinding/layout, and the actual host registration. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 193｜全局登记 1516

**原始标题：** Migrate pinned Drawable tint utilities

- 日期：2026-12-18。
- Migrated the pinned DrawableUtils implementation and its state-list/single-color tint mutation extensions. This supplies the actual drawable tint primitive consumed by TitleBar and shared menu UI; it does not create a second tint owner.
- TitleBar/PopupAction still require their remaining popup, binding/layout, Context/WindowInsets and theme dependencies. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 194｜全局登记 1517

**原始标题：** Close shared popup and toolbar menu dependency chain

- 日期：2026-12-18。
- Migrated pinned PopupAction and ToolbarOverflowMenuExtensions plus the shared MenuExtensions contract (theme-aware icon tint, SearchView tint, open-menu tint, menu transaction and long-click action view). The shared MenuExtensions replaces the file-picker-only tint extension; FilePickerDialog retains its one-argument call against the new defaulted API.
- Added the actual popup/action view-binding layouts, shape/check drawables, toolbar overflow state ID, popup style/drop-down placement helpers and the missing secondary-disabled text/error color resources. Reuses the existing RecyclerAdapter, SelectItem, Flexbox dependency, ThemeStore, popupBackground and DrawableUtils.
- Corrected the earlier 1514 summary gap: shared MenuExtensions source is now present on main. Added DropDownPosition JVM regression source (not executed). No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 195｜全局登记 1518

**原始标题：** Correct toolbar overflow menu source placement

- 日期：2026-12-18。
- Corrected the 1517 tree assembly path collision: `ToolbarOverflowMenuExtensions.kt` now contains its own pinned toolbar overflow implementation (custom PopupAction rendering, supported-item fallback, action dispatch and overflow-anchor discovery), rather than a duplicate copy of MenuExtensions.
- `MenuExtensions.kt` remains the shared tint/transaction/long-click API; the file-picker-only tint extension remains removed. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 196｜全局登记 1519

**原始标题：** Migrate pinned TitleBar and its host-facing prerequisites

- 日期：2026-12-18。
- Migrated pinned TitleBar and its light/dark toolbar layouts, full TitleBar styleable contract, toolbar title/overlay styles, navigation/back string and secondary text colors.
- Added the owning AppCompatActivity lookup and WindowInsetsCompat listener helper used by TitleBar. Reused the migrated shared MenuExtensions, ToolbarOverflowMenuExtensions, DrawableUtils, ThemeStore and existing theme color accessors.
- Host adaptations are explicit: the current app has no E-Ink mode, so TitleBar omits the unavailable E-Ink border branch; it has no user elevation preference, so the Material app-bar default is used. No Splitties Views dependency was added; inset padding is applied directly while preserving unaffected edges.
- BaseActivity itself still awaits its background-image provider contract and host lifecycle/VM wiring. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 197｜全局登记 1520

**原始标题：** Migrate BaseActivity and VMBaseActivity runtime host

- 日期：2026-12-18。
- Migrated pinned BaseActivity/VMBaseActivity now that TitleBar, shared toolbar menus, system-bar helpers, theme extensions and ViewBinding infrastructure are available.
- Closed the actual host settings consumed by BaseActivity: theme mode projection, transparent status bar, immersive navigation bar and predictive-back preference. Added the pinned ThemeConfig background-image loader with day/night preference, online-cache path, nine-patch, bounded bitmap decode and optional stack blur; migrated the pinned MD5 helper it uses.
- Enabled Android ViewBinding generation and added the pinned RenderScript replacement toolkit dependency required by the existing BitmapUtils stackBlur implementation. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 198｜全局登记 1521

**原始标题：** Migrate HandleFileContract and activity host

- 日期：2026-12-18。
- Migrated pinned HandleFileContract and HandleFileActivity with the actual file/image/document selection, persistable URI grants, permission fallback, app file-picker fallback, manual path/image input and upload/export handoff flows. Reuses existing IntentData, Intent JSON extensions, SelectItem, RealPathUtil, FilePickerDialog/ViewModel, permission runtime, SelectImageContract, alert DSL and URI/file helpers.
- Added ActivityTranslucenceBinding layout and the pinned RotateLoading widget/attrs. The layout uses a FrameLayout equivalent rather than adding an otherwise-unused ConstraintLayout dependency; the translucent overlay and centered loading indicator remain. Added required strings/color and registered the activity as non-exported with the transparent AppCompat theme.
- Added JVM regression source for persistable URI grant filtering/security exceptions; not executed. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 199｜全局登记 1522

<text>**同号多标题保留：** 当前历史清单对该全局编号存在 2 个不同标题。以下原始片段均保留，暂按同一主类别、同一全局号归档，不重复计入全局登记数。</text>

**源登记片段 1｜原始标题：** Migrate pinned Android selector extensions

- 日期：2026-12-18。
- Migrated the pinned Context.selector overloads for untitled/titled lists and both CharSequence/generic item callbacks. They delegate to the already migrated AndroidAlertBuilder, preserving the shared alert selection behavior without adding a second dialog implementation.
- This closes the Android selector leaf imported by BottomWebViewDialog; the online-import activity/dialog graph and Download service remain separate open dependencies. No tests, Gradle, CI, APK, artifact download or server action.

**源登记片段 2｜原始标题：** Migrate pinned BottomWebViewDialog layout prerequisite

- 日期：2026-12-18。
- Added the exact pinned dialog_web_view.xml two-layer FrameLayout structure and view IDs consumed by DialogWebViewBinding: web_view_container and custom_web_view. This is a resource prerequisite only; it does not claim the BottomWebViewDialog class or browser lifecycle is migrated.
- Android ViewBinding generation is already enabled by record 1520. The layout uses only platform FrameLayout and adds no new dependency. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 200｜全局登记 1523

**原始标题：** Migrate pinned JsonPath context and typed readers

- 日期：2026-12-18。
- Migrated the pinned JsonExtensions owner: shared SUPPRESS_EXCEPTIONS JsonPath ParseContext and typed String/Boolean/Int/Long readers.
- Added the exact upstream JsonPath 3.0.0 runtime dependency used by import and parsing flows, plus JVM contract regression source for scalar typing and missing-path suppression (not executed). This is a prerequisite for BaseAssociationViewModel/online-import classification, not a claim that online import is closed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 201｜全局登记 1524

<text>**同号多标题保留：** 当前历史清单对该全局编号存在 2 个不同标题。以下原始片段均保留，暂按同一主类别、同一全局号归档，不重复计入全局登记数。</text>

**源登记片段 1｜原始标题：** Migrate BottomWebViewDialog UI utility leaves

- 日期：2026-12-18。
- Migrated the pinned Snackbar overloads, main-thread Handler/runOnUI utilities and DialogWebViewBinding layout required by BottomWebViewDialog.
- Added the narrow Context.openUrl string/Uri overload used by the dialog. The host lacks upstream IntentHelp, so this adapter launches ACTION_VIEW directly with NEW_TASK and preserves user-visible error feedback instead of introducing an unimplemented browser-selection abstraction.
- BottomWebViewDialog remains blocked on its OnLineImportActivity/import-dialog graph and DownloadService; no claim that the dialog is complete. No tests, Gradle, CI, APK, artifact download or server action.

**源登记片段 2｜原始标题：** Migrate pinned Snackbar view extensions

- 日期：2026-12-18。
- Migrated the exact pinned `io.legado.app.utils.Snackbars` extension overloads for resource/CharSequence messages, short/long/indefinite durations and action callbacks. Preserved the upstream `@JvmName` ABI and Snackbar return values; uses the already-installed Material Components dependency.
- This closes the `View.longSnackbar(message, actionText, action)` leaf imported by `BottomWebViewDialog`; it does not close the dialog, download service or online-import graph. Source-only; no Gradle, tests, CI, APK, artifact download or server action.



### 第三类专属编号 202｜全局登记 1525

<text>**同号多标题保留：** 当前历史清单对该全局编号存在 2 个不同标题。以下原始片段均保留，暂按同一主类别、同一全局号归档，不重复计入全局登记数。</text>

**源登记片段 1｜原始标题：** Migrate download notification and intent-type leaf contracts

- 日期：2026-12-18。
- Migrated pinned IntentType MIME mapping, IntentAction/NotificationId constants and Android 16 promoted-progress notification helpers. Added AppConfig.liveUpdateNotifications using the existing PreferKey default (false), so the helper reads the same persisted toggle expected upstream.
- Added JVM IntentType contract source for representative image/text/APK/unknown extensions (not executed). DownloadService/BaseService and their notification channel/Manifest dependencies remain open; this record does not claim downloading is wired. No tests, Gradle, CI, APK, artifact download or server action.

**源登记片段 2｜原始标题：** Reconcile quick-start after UI utility migration

- 日期：2026-12-18。
- Removed literal escaped-newline artifacts and stale duplicated next-step text from the quick-start file. Its active baseline now reflects the latest 1524 utility migration without changing implementation scope.
- Documentation synchronization only; no code, tests, Gradle, CI or APK changes.



### 第三类专属编号 203｜全局登记 1526

**原始标题：** Migrate permission request runtime and activity

- 日期：2026-12-18。
- Migrated Request, RequestManager, PermissionsCompat.Builder and PermissionActivity, completing the request queue, rationale, grant/deny/error callback dispatch and Android settings routes for runtime, notifications, all-files, battery-optimization and overlay permissions.
- Registered PermissionActivity as non-exported with the pinned translucent AppCompat theme and added the rationale/settings strings used by BaseService and permission callers.
- Host safety correction: PermissionActivity now treats an absent permissions extra as an empty array, required by the TYPE_REQUEST_SETTING path on pre-Marshmallow devices; this avoids the upstream force-unwrapped null crash without changing populated request behavior. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 204｜全局登记 1527

**原始标题：** Migrate BaseService permission-aware lifecycle host

- 日期：2026-12-18。
- Migrated pinned BaseService foreground-service lifecycle, permission preflight (notifications and battery-optimization exemption), coroutine execution helper, foreground-start denial handling and timeout/task-removal shutdown behavior.
- Added the lifecycle-service artifact required by LifecycleService and a JVM PermissionRationaleGate regression source (not executed).
- Host adaptation: this app has no io.legado.app.App Application subclass and does not register upstream LifecycleHelp callbacks. BaseService therefore uses the existing AppLog sink for lifecycle diagnostics and omits the unavailable global activity/service registry hooks; permission and foreground-service behavior remains active. No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 205｜全局登记 1528

**原始标题：** Migrate DownloadService and DownloadManager notification flow

- 日期：2026-12-18。
- Migrated pinned DownloadService and Download.start with DownloadManager queueing, progress polling, cancellation, terminal/result notifications, Android 16 promoted-progress support, stable notification IDs and app-update handling.
- Added service start/PendingIntent helpers, FileProvider-backed openFileUri, download icons/strings, file_paths provider metadata, AppConst channel/authority constants, and the non-exported dataSync foreground service Manifest entry/permissions.
- The download notification channel is created lazily by DownloadService before its foreground notification because this host has no io.legado.app.App Application subclass to run the upstream global channel initializer. Added JVM helper regression source (not executed). No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 206｜全局登记 1529

<text>**同号多标题保留：** 当前历史清单对该全局编号存在 2 个不同标题。以下原始片段均保留，暂按同一主类别、同一全局号归档，不重复计入全局登记数。</text>

**源登记片段 1｜原始标题：** Migrate BaseDialogFragment host

- 日期：2026-12-18。
- Migrated pinned BaseDialogFragment lifecycle, show/dismiss re-entry guard, configuration-safe finish-on-dismiss behavior, soft-keyboard adaptation, coroutine execution and TextInputLayout parent lookup.
- Added the shared setBackgroundKeepPadding view helper used by dialog/window UI.
- Host adaptation: no E-Ink mode or E-Ink dialog border assets exist in this app, so the unavailable E-Ink dim/border branch is omitted; standard theme background and keyboard behavior remain. No tests, Gradle, CI, APK, artifact download or server action.

**源登记片段 2｜原始标题：** Migrate read-config import transaction

- 日期：2026-12-18。
- Migrated the pinned ReadConfigImport transaction helper unchanged. It serializes imports on the supplied lock, restores defaults when fewer than five reader presets exist, replaces the first same-name preset or appends a new one, persists before reporting success, and rolls the in-memory list back if default loading or persistence fails.
- Added the pinned JVM regression suite covering empty/default lists, append/replace behavior, existing duplicates, persistence/default-loader rollback, and concurrent failed/successful imports. Test source only; not executed. This is an online-import prerequisite, not a completed import flow. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 207｜全局登记 1530

**原始标题：** Repair BaseDialogFragment lifecycle declaration

- 日期：2026-12-18。
- Corrected the onStart/onCreate boundary in the 1529 source adaptation. The E-Ink branch removal had left the onCreate signature malformed; the method declaration and braces are now restored and rechecked. No runtime validation was run.



### 第三类专属编号 208｜全局登记 1531

**原始标题：** Migrate verification-code/photo UI chain

- 日期：2026-12-18。
- Migrated VerificationCodeDialog/ViewModel/Activity, PhotoDialog, the pinned zoom/rotate PhotoView widget and its Info/RotateGestureDetector helpers, view-binding layouts and verification menu. Registered VerificationCodeActivity as a non-exported transparent host.
- Host adaptation: the full upstream ImageProvider depends on absent reader-global ReadBook/BookCover owners. For this captcha path only, introduced a bounded VerificationImageCache for bitmap handoff between VerificationCodeDialog and PhotoDialog; PhotoDialog handles remote/source-origin images and zoom, but does not claim the full book-image provider contract. PhotoDialog uses AppCompatEditText with theme accent tint because the host does not carry upstream ThemeEditText.
- SourceVerificationUiHostRegistry remains intentionally fail-closed and is not installed until BottomWebViewDialog supplies the real browser/verification host. Added pinned PhotoViewScale regression source (not executed). No tests, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 209｜全局登记 1532

**原始标题：** Add PhotoView interaction/scale regression source

- 日期：2026-12-18。
- Added the pinned PhotoViewScaleTest regression source covering fit-center upscaling bounds, invalid dimensions and single-tap/double-tap dispatch to the dialog click handler. Source is added but not executed.



### 第三类专属编号 210｜全局登记 1533

**原始标题：** Migrate association import classifier and highlight interchange models

- 分类复核：主要交付为跨类型关联文件 JSON 导入分类与交换模型；高亮模型是其中一种数据类型，不改变第三类主分类。
- 日期：2026-12-18。
- Migrated BaseAssociationViewModel JSON file intake/classification, HighlightStyle and the HighlightRule/HighlightRuleFile interchange model. JSON parsing reuses the migrated JsonPath context and existing URI stream helper; the import classifier preserves the pinned branch ordering and rejects ambiguous pattern/style/replacement objects.
- Added JVM contract source for all recognized import types and ambiguous-shape rejection (not executed). HighlightRule's Room entity is present as an interchange model only; it is not added to the current app database/DAO in this record. OnLineImportActivity and its Import*Dialog graph remain open. No tests, Gradle, CI, APK, artifact download or server action.

### 第三类专属编号 211｜全局登记 1534

**原始标题：** Migrate online import ViewModel onto the shared HTTP response owner

- 日期：2026-12-18。
- Migrated pinned OnLineImportViewModel text, read-config and auto-type-detection flows. Requests use SharedHttpHelperAdapter.newCallResponseHandle() over the existing AnalyzeUrlHttpRuntime SourceRequestClient; the live call/response owner is retained and closed after body consumption. Non-2xx responses surface their HTTP status. The #requestWithoutUA marker is stripped and maps to User-Agent="null" while keeping the shared CookieJar enabled.
- Added a cold-start runtime check: when no AnalyzeUrl client is installed, initialize the normal BadcatReadingEngineFactory runtime; otherwise reuse the already installed client. Added request-marker regression source (not executed). No second OkHttpClient/CookieStore, Gradle, CI, APK, artifact download or server action.
- OnLineImportActivity and the real import-dialog/data-owner graph remain open; this record does not claim the online-import UI is complete.



### 第三类专属编号 212｜全局登记 1535

**原始标题：** Close supported online-import dialog and host dependencies

- 日期：2026-12-18。
- Migrated the real ImportHighlightRuleDialog/ViewModel and ImportThemeDialog/ViewModel. Highlight rules persist through the single HighlightRuleDao; theme presets use ThemeConfig's app-private AtomicFile store with validated color fields and same-name upsert. Both remote flows reuse fetchOnlineImportText over the installed shared HTTP owner.
- Migrated AddToBookshelfDialog against the existing ReadingEngine/source catalog and detail service; it saves the resolved Book through the existing Book DAO and opens the existing SourceBookActivity. No parallel BookSource or bookshelf database was added.
- Added the transparent OnLineImportActivity host and legado/yuedu VIEW registration. It routes book-source and replace-rule imports through the existing FileBookSourceCatalog/FileReplaceRuleCatalog owners, and routes highlight/theme/bookshelf/readConfig imports to the real dialogs/transactions. The dialog layouts use standard AndroidX widgets and retain the app's theme colors; the main Badcat home/search/reader layouts were not changed.
- Unsupported RSS source, HTTP TTS, TXT TOC, dictionary and auto-task import types fail visibly without writing data because their real storage/engine owners are not yet migrated. Highlight-rule persistence is complete, but live reader highlighting/refresh remains unconnected. Theme presets are persisted; this import dialog does not automatically apply a theme.
- Added ThemeConfig import merge regression source; not executed. Existing online-import request regression source remains unexecuted. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 213｜全局登记 1536

**原始标题：** Route single-book shelf JSON through the real source resolver

- 日期：2026-12-18。
- Hardened OnLineImportActivity's `bookshelf` classifier route: it reads the supplied local/remote JSON through the shared import path, extracts one `bookUrl`, and hands it to AddToBookshelfDialog for source resolution and Book DAO persistence. Multi-book JSON is rejected visibly before any write because batch-book import has no complete host yet.
- No UI layout change, independent HTTP client, Gradle, CI or APK.



### 第三类专属编号 214｜全局登记 1537

**原始标题：** Align import dialog adapters with the migrated AndroidX layouts

- 日期：2026-12-18。
- Updated ImportHighlightRuleDialog and ImportThemeDialog to use the standard CheckBox listener and View click listeners that match the migrated `item_source_import.xml`; removed the upstream-only ThemeCheckBox/Splitties click extension dependency.
- Static binding review confirms the dialog fields map to the migrated `dialog_recycler_view.xml` and `item_source_import.xml` IDs. No Gradle, CI or APK was run.



### 第三类专属编号 215｜全局登记 1538

**原始标题：** Require explicit confirmation before source/rule catalog writes

- 日期：2026-12-18。
- Online book-source and replace-rule import now read/validate the remote or local payload first, then require an explicit user tap on the confirmation dialog before writing to FileBookSourceCatalog or FileReplaceRuleCatalog. Cancel/back performs no catalog write.
- Existing storage owners and shared HTTP transport remain unchanged. No Gradle, CI or APK was run.



### 第三类专属编号 216｜全局登记 1541

**原始标题：** Migrate RSS source persistence and import host

- 日期：2026-12-18。
- Added the pinned `RssSourceDao` query/group/enable/delete API and registered the already-present, byte-for-byte pinned `RssSource` and `RssArticle` entities plus migrated `RssStar` and `RssReadRecord` in the sole `LegadoCoreDatabase` (schema v7, migration 6→7 with all four pinned RSS tables and source/read-record indexes); exposed the four DAO owners through `appDb`.
- Migrated RSS source JSON/array/`sourceUrls` parsing and existing/newer comparison. `OnLineImportActivity` now resolves nested source URLs through the shared HTTP owner, previews sources in a multi-select confirmation, and writes selected sources transactionally through the RSS DAO. Existing `customOrder` is retained on replacement.
- Boundary: source replacement-rule preview/manual rule selection and import preference controls are not yet migrated; RSS source management/article reading UI and feed-fetch orchestration remain open. Regression source added for parsing, selection and Room/DAO wiring; not executed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 217｜全局登记 1542

**原始标题：** Complete RSS source import preferences and bounded replacement

- 日期：2026-12-18。
- Added the pinned import preference facade over the existing `PreferKey` entries: preserve name/group/enabled state, show comments, automatic source replacement, remember group and append/replace group behavior. Added `FileBackedReplaceRuleDao.findEnabledBySourceScope()` using the existing `LegadoReplaceRuleSelector` and sole AtomicFile replacement-rule owner.
- Migrated RSS source-scope matching and sequential source JSON replacement through the existing bounded `LegadoLiteralReplacement` engine. The import options UI now exposes these preferences, retains the user's current multi-selection when options are opened, and keeps existing custom order. Invalid, timed-out or unsupported replacement candidates fail closed; `@js:` source replacement is rejected because the pinned source-import JS context is not present (no fake context added).
- Added regression source for source-scope replacement and fail-closed behavior; not executed. Manual per-rule selection remains open. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 218｜全局登记 1543

**原始标题：** Migrate RSS source rule selection and source-import Rhino context

- 日期：2026-12-18。
- Added selectable source-scope replacement rules to RSS import options. The selected rule set is applied in pinned order through `LegadoLiteralReplacement`, while the selected source list is retained when opening/closing the options dialog. The current selection scope is global to the import batch; upstream per-source manual rule selection is not claimed.
- Added a restricted RSS source-import Rhino evaluator using the existing `RhinoScriptEngine` and `LegadoRegexJsExtensions`; bindings match the pinned source-import contract (`result` and `java` only, no book/chapter/Android/network context). Regex and JS evaluation share the rule deadline; cancellation propagates, failed/timed-out candidates cannot be imported.
- Added source-level regression for the JS replacement contract; not executed. RSS management/article reading UI and feed-fetch orchestration remain open. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 219｜全局登记 1544

**原始标题：** Migrate HTTP TTS model, DAO and import persistence

- 日期：2026-12-18。
- Migrated the pinned `HttpTTS` entity and full `HttpTTSDao`; registered the table in the sole `LegadoCoreDatabase` (schema v8, migration 7→8) and exposed `appDb.httpTTSDao`.
- Added object/array parsing, nested URL/URI resolution through the shared HTTP/Cookie request owner (including the existing `#requestWithoutUA` contract), new/update comparison, multi-select confirmation and transactional persistence in `OnLineImportActivity`.
- Added import/parser/selection and Room/DAO contract tests; not executed. Boundary: this migrates HTTP TTS configuration import/storage only; reader read-aloud playback/service/settings UI is not connected. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 220｜全局登记 1545

**原始标题：** Migrate TXT TOC rule storage and import

- 日期：2026-12-18。
- Migrated the pinned `TxtTocRule` entity, complete `TxtTocRuleDao` and content-aware `hasSameImportContent` comparison; registered `txtTocRules` in the sole `LegadoCoreDatabase` (schema v9, migration 8→9) and exposed `appDb.txtTocRuleDao`.
- Routed the existing `txtRule` import classifier through `OnLineImportActivity`; JSON object/array and nested URL/URI inputs use the shared HTTP owner, compare existing rules by full import content, present a multi-select confirmation, and write selected rules transactionally.
- Added parser/comparison and Room/DAO contract test sources; not executed. Boundary: this migrates TXT TOC rule configuration import/storage only; the local text-file TOC parser has not yet been connected to the rule DAO. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 221｜全局登记 1546

**原始标题：** Migrate dictionary rule storage and import

- 日期：2026-12-18。
- Migrated the pinned `DictRule` model (including its AnalyzeUrl/AnalyzeRule search and button-click behavior) and complete `DictRuleDao`; registered `dictRules` in the sole `LegadoCoreDatabase` (schema v10, migration 9→10) and exposed `appDb.dictRuleDao`.
- Routed the existing `dictRule` classifier through `OnLineImportActivity`; JSON object/array and nested URL/URI inputs reuse the shared HTTP owner, existing names are compared using the upstream default (not selected automatically), and selected rules are transactionally persisted.
- Added parser/comparison and Room/DAO contract test sources; not executed. Boundary: dictionary configuration can be imported and the model's search methods exist, but the dictionary query UI/flow is not connected. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 222｜全局登记 1547

**原始标题：** Migrate AutoTaskRule persistence, cron validation and import

- 日期：2026-12-18。
- Migrated the pinned `AutoTaskRule` entity and complete `AutoTaskRuleDao`; added the pinned five-field `CronSchedule` parser; registered `auto_task_rules` and its `enable/customOrder` index in the sole `LegadoCoreDatabase` (schema v11, migration 10→11), exposed through `appDb.autoTaskRuleDao`.
- Routed the existing `autoTask` import classifier through `OnLineImportActivity`; JSON object/array and nested URL/URI inputs use the shared HTTP owner, cron/name/script validation is applied, imports compare by id/configuration, and transactional upsert preserves local order and run-state fields.
- Added parser/validation/comparison and Room/DAO contract test sources; not executed. Boundary: this migrates task configuration persistence/import only; `AutoTask` execution, scheduler/job service and task-management UI are not connected, so imported tasks are stored but not scheduled or run. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 223｜全局登记 1548

**原始标题：** Migrate pinned AutoTask schedule policy

- 日期：2026-12-18。
- Migrated `AutoTaskSchedulePolicy` and its focused regression tests from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. Preserves the five-field CronSchedule next-occurrence semantics, first-run five-minute grace window, disabled/invalid-rule filtering, next-batch scheduling and alternating persisted JobScheduler slots.
- Reuses the existing `CronSchedule` implementation and `AutoTaskRule` Room DAO; no new scheduler, storage or clock owner was introduced. Tests are source-only and have not been executed.
- Boundary: this is the pure scheduling policy only. `AutoTaskRunner`, action protocol, JobService/Scheduler, persisted-job Manifest wiring, service preference control and management UI remain unconnected; imported tasks still do not execute. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 224｜全局登记 1549

**原始标题：** Establish the pinned AutoTask BaseSource Rhino execution bridge

- 日期：2026-12-18。
- Added a runtime entry point for the real pinned `BookSource` and `BaseSource.evalJS()`, backed by the same factory-created `RhinoSourceScriptRuntime` used for ordinary source rules. Task execution uses the existing source-keyed `RhinoSourceCacheExtensions`, and the previous process CacheManager backend is restored in `finally`.
- Added a shared process-wide coroutine Mutex around ordinary Rhino evaluation and BaseSource task execution to serialize process-global CacheManager backend switching. Both paths acquire the global gate before the per-source lock. Factory cold-start initialization installs a default backend only when no backend owner exists.
- Added the exact runtime registry seam and focused regression test source for task cache access, backend restoration and cold-start initialization. Tests are source-only and have not been executed.
- Boundary: this is only the execution/cache foundation. AutoTaskRunner, action protocol, complete refreshToc detail/TOC/content dependencies, JobService/Scheduler, persisted-job Manifest wiring, service preference control and management UI remain unconnected; imported tasks still do not execute. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 225｜全局登记 1550

**原始标题：** Connect AutoTask rule configuration to the factory-owned Rhino BaseSource runtime

- 日期：2026-12-18。
- Added AutoTaskScriptExecutor, matching pinned AutoTask.buildSource() source identity (auto_task:{id}) and forwarding login URL/UI/check script, header, jsLib, concurrency and cookie-jar settings into the real pinned BookSource.
- Added pinned script wrapper normalization (@js: and complete <js>…</js>) and an execution method that resolves the already factory-registered RhinoSourceScriptRuntime and calls its real BaseSource.evalJS() bridge. No parallel runtime, CookieStore or cache owner is created.
- Added regression sources for source construction and script normalization; not executed.
- Boundary: this is the concrete script-execution seam for the Runner, not the Runner itself. Action protocol, full refreshToc detail/TOC/content execution, JobService/Scheduler/Manifest and preference/UI wiring remain open; imported tasks still do not run end-to-end. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 226｜全局登记 1551

**原始标题：** Restore pinned BookHelp metadata formatting needed by BookInfo

- 日期：2026-12-18。
- Added the exact pinned `BookHelp.formatBookName` and `formatBookAuthor` transformations: `AppPattern.nameRegex` / `authorRegex`, followed by the upstream `trim { it <= ' ' }` behavior. These are shared metadata helpers required by the real `BookInfo.analyzeBookInfo` path, not a CSS-service substitute.
- Added focused metadata-format regression test source; not executed.
- Boundary: this closes only two BookInfo leaf helpers. `BookInfo`, `BookChapterList`, `BookContent`, `WebBook`, `JsSourceBook` and the full AutoTask `refreshToc` path remain unconnected. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 227｜全局登记 1552

**原始标题：** Restore pinned StringUtils word-count formatting required by BookInfo

- 日期：2026-12-18。
- Migrated both pinned `StringUtils.wordCountFormat(Int)` and `wordCountFormat(String?)` overloads, including the strict `> 10000` threshold, one-decimal `DecimalFormat("#.#")`, non-numeric passthrough, null/zero/negative handling and upstream numeric parsing behavior.
- Added focused regression test source for integer/string inputs and threshold boundaries; not executed.
- Boundary: this closes a shared BookInfo metadata leaf dependency only. It does not claim BookInfo/WebBook/BookChapterList/BookContent or AutoTask refreshToc execution is connected. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 228｜全局登记 1553

**原始标题：** Migrate pinned BookInfo metadata extraction

- 日期：2026-12-18。
- Migrated the pinned `BookInfo.analyzeBookInfo` implementation from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`, retaining rule initialization, cancellation checkpoints, rename policy, author/name normalization, category/word-count/latest-chapter/intro/cover extraction, TOC URL fallback and web-file download URL validation.
- Closed the host-side dependencies required by this file: added the exact web-file bit predicate, a Debug.log state overload that safely falls back to AppLog while explicitly not claiming the absent source-debug panel, and the missing website-content error resource in default and Chinese resource sets.
- Added focused web-file type regression test source; not executed. The detail extraction itself remains unexecuted because no authorized Gradle/Robolectric validation has been run.
- Boundary: this migrates BookInfo detail parsing only. WebBook request orchestration, BookChapterList, BookContent, JsSourceBook/Engine/Marshaller, and the complete refreshToc chain remain open. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 229｜全局登记 1554

**原始标题：** Migrate pinned BookChapterList TOC parsing and ordering

- 日期：2026-12-18。
- Migrated pinned `BookChapterList.analyzeChapterList` and `updateBookTocInfo` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`: source TOC rules, paginated next-TOC requests, concurrent page fetches, reverse markers, volume/VIP/pay/update-time/word-count metadata, title-format JS, cancellation checkpoints, title replacement and preserved chapter metadata.
- Added pinned `TocEmptyException` and exact default/Chinese `chapter_list_empty` resources. Added `Debug.log(sourceUrl, msg, print)` compatibility so upstream's print gate is honored; the absent source-debug callback/state UI remains explicitly out of scope.
- Extracted the pinned source-order/dedup/index operation into a pure helper and added focused regression test source. Test source is not executed.
- Boundary: BookChapterList parser is now present but WebBook request orchestration and its JS-source branch remain open; BookContent, BookList, JsSourceBook/Engine/Marshaller and AutoTask refreshToc are not closed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 230｜全局登记 1555

**原始标题：** Migrate pinned BookContent single/batch chapter execution

- 日期：2026-12-18。
- Migrated pinned `BookContent.analyzeContent`, its paginated-content helper and `analyzeContentBatch` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This includes HTML sanitization/image preservation, next-page traversal and concurrent pages, subtitle/lyric/danmaku extraction, whole-content replacement, title/image metadata extraction, empty-content errors, cancellation checkpoints and batch JS execution with per-chapter save tokens.
- Closed required host dependencies: pinned audio/video/online-text type-bit predicates, `ContentEmptyException`, one-slot batch concurrency admission, and BookHelp's source-aware save overload with version-fenced chapter metadata persistence. BookHelp remains the sole content-cache owner; batch token identity and stale-write protection are retained.
- Added media-type predicate regression test source; not executed.
- Boundary: BookContent parser now exists, but WebBook still does not connect network request orchestration/search/detail/TOC/content into one public flow; BookList and JsSourceBook/Engine/Marshaller remain open. AutoTask refreshToc and its actions/service/scheduler remain unconnected. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 231｜全局登记 1556

**原始标题：** Migrate pinned BookList search/explore result parsing

- 日期：2026-12-18。
- Migrated pinned `BookList.analyzeBookList`, detail-page fallback, search/explore field extraction, filter/early-break behavior, URL normalization, field-level failure isolation and URL-based result de-duplication from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`.
- Preserved the existing BookInfo detail parser and BookHelp metadata formatters as shared owners. Extracted the exact LinkedHashSet URL de-duplication plus optional reverse ordering into a pure helper and added focused regression test source; not executed.
- Explicit host limitation: the pinned Explore JSON warning is emitted only when a source-debug callback is attached. This host has no Debug callback/UI, so that debug-only warning path is omitted; normal search/explore parsing is retained. No substitute callback is fabricated.
- Boundary: BookList parser is present, but WebBook network orchestration and its JS-source dispatch still need migration; JsSourceBook/Engine/Marshaller and AutoTask refreshToc remain open. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 232｜全局登记 1557

**原始标题：** Migrate pinned JS-source result marshalling and debug formatting

- 日期：2026-12-18。
- Migrated pinned `JsSourceMarshaller` and `JsSourceDebugFormatter` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. Search/explore results retain source identity/order and validated type bits; detail merges preserve rename policy, variables and download URL filtering; chapter results resolve relative URLs and receive stable indices. Debug summaries use the existing URL/log sanitizer and remain gated by the existing source-debug state.
- Added focused regression source for malformed/partial result entries, source metadata, type fallback, detail merge/URL normalization, and chapter URL/index behavior. Test source is not executed.
- Boundary: this closes only JS-source result marshalling/summary formatting. `JsSourceEngine`, `JsSourceBook` and `WebBook` orchestration remain open; no end-to-end JS-source execution is claimed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 233｜全局登记 1558

**原始标题：** Correct JS-source marshaller regression expectations

- 日期：2026-12-18。
- Static review caught two fixture expectation errors before validation: pinned search marshalling preserves the supplied `bookUrl` (it does not resolve relative search-result URLs at this layer), and the volume chapter fixture must assert its explicit `isVolume=true` flag. Corrected those assertions; production migration unchanged.
- Regression source remains unexecuted. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 234｜全局登记 1559

**原始标题：** Identify blocking upstream runtime dependencies before WebBook integration

- 日期：2026-12-18。
- Dependency-closure review found that pinned `AnalyzeRule.kt` and `BatchContentContext.kt` are absent from current `main`, although migrated `BookInfo`, `BookList`, `BookChapterList` and `BookContent` import/use `AnalyzeRule`; `BookContent` and `JsExtensions` also import/use `BatchContentContext` and `setBatchContext`. The pinned `AnalyzeRule.kt` is a 38 KB service-bearing runtime class, not a small helper.
- This means the recent parser migrations are present as source but their dependency closure is not yet compile-verified. Do not claim those migrations build or pass tests. Do not add marker stubs or `Any?` substitutes.
- WebBook/JS-source integration is gated on migrating the real pinned AnalyzeRule/typed host ABI and its required dependencies, plus the real BatchContentContext contract. This is a prerequisite repair to complete the current third-category chain, not a UI change or a CI authorization.
- Next: close the real missing runtime dependency chain against the pinned SHA, then resume `JsSourceEngine` → `JsSourceBook` → `WebBook`. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 235｜全局登记 1560

**原始标题：** Migrate pinned rule tokenizer and selector parser dependencies

- 日期：2026-12-18。
- Migrated pinned `RuleAnalyzer`, `SourceHtmlParser`, `AnalyzeByXPath`, `AnalyzeByJSoup`, `AnalyzeByJSonPath` and `AnalyzeByRegex` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. These are the real selector/tokenization implementations required by the upcoming full `AnalyzeRule`; no CSS-only or marker substitute was introduced.
- Migrated the pinned `AnalyzeByJSoupDomTest` regression source covering legacy self-closing-link text nodes, nested text-node semantics, DOM identity/non-mutation, chained selection and exclusion-index behavior. Test source is not executed.
- `RuleDataInterface` was compared against the pinned source and is already present in `legado-model-runtime` with matching method/threshold semantics; it was not duplicated.
- Boundary: this closes selector/tokenizer leaf dependencies only. The 38 KB service-bearing `AnalyzeRule`, typed `BatchContentContext`, Rhino/HTTP/WebView host wiring, `JsSourceEngine`, `JsSourceBook` and `WebBook` remain open. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 236｜全局登记 1561

**原始标题：** Migrate typed batch chapter-content context

- 日期：2026-12-18。
- Migrated pinned `BatchContentContext` and its focused regression test source from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. The context resolves chapter object identity and unambiguous URL aliases, rejects ambiguous duplicate-URL callbacks, applies the source's content replacement rules, saves only with the request-start `ContentSaveToken`, tracks saved indexes under a lock, and exposes the missing-chapter fallback set.
- This is a real typed batch contract; no `Any?` placeholder or marker class was introduced. It reuses the existing `BookHelp` cache owner and token API.
- Dependency boundary: the migrated source references the still-pending full `AnalyzeRule` and its `setChapter` / `setCoroutineContext` host extensions. This closes the batch-context source slice, not compilation or end-to-end batch execution. Tests remain unexecuted.
- Next: integrate the full pinned `AnalyzeRule` against the existing shared Rhino runtime rather than constructing a competing script engine; then connect `JsSourceEngine` / `JsSourceBook` / `WebBook`. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 237｜全局登记 1562

**原始标题：** Migrate bounded map helpers required by AnalyzeRule

- 日期：2026-12-18。
- Migrated pinned `MapExtensions.kt` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This supplies the exact bounded `getOrPutLimit` cache behavior imported by the pending full `AnalyzeRule`, plus pinned case-insensitive `HashMap.has/get` helpers. The helper computes but does not retain new entries once the configured map size is reached; existing entries remain reusable.
- Added focused regression source for case-insensitive lookup and cache-cap behavior. Test source is not executed.
- This closes a concrete AnalyzeRule leaf dependency only; AnalyzeRule itself, WebBook and JS-source execution remain open. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 238｜全局登记 1563

**原始标题：** Migrate the pinned AnalyzeRule execution class

- 日期：2026-12-18。
- Migrated the complete 37,489-byte `AnalyzeRule.kt` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`, including SourceRule parsing/evaluation, XPath/Jsoup/JSONPath/regex dispatch, JS bindings, source shared-scope lookup, bounded per-instance compiled-script cache, AJAX, `reGetBook`, `refreshTocUrl`, and the `setCoroutineContext` / `setChapter` / `setBatchContext` extensions required by the migrated content and batch paths.
- The class retains pinned host ownership: it uses the existing `CookieStore`, `CacheManager`, `SharedJsScope`, `JsExtensions`, `BackstageWebView`, and `AnalyzeUrl`; it does not instantiate another Rhino engine/runtime manager. Pinned `RhinoScriptEngine` compile/eval and fresh per-evaluation scope behavior are preserved.
- Added the pinned `AnalyzeRuleElementsNormalizationTest` source covering JavaScript array normalization. Test source is not executed.
- Remaining compile boundary: `AnalyzeRule` imports `WebBook`, which is still absent; the real `WebBook` / JS-source orchestration chain remains the next closure task. This source migration alone is not a compile or end-to-end pass. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 239｜全局登记 1564

**原始标题：** Connect JS-source execution and unified WebBook flow

- 日期：2026-12-18。
- Migrated pinned `JsSourceEngine`, `JsSourceBook`, `WebBook` and `RuleData` from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`. This connects ordinary-source search/explore, detail, TOC, single/batch content and precise-search orchestration, and dispatches JS sources through their real script functions and result marshaller.
- `WebBook` now reads explore-filter state from the existing `ExploreInfoMapStore` instead of importing the ExploreAdapter UI class; no reader/home/shelf UI was changed.
- JS execution preserves pinned shared `RhinoScriptEngine` APIs and the existing `SharedJsScope`, `CookieStore`, and `CacheManager` owners; it does not construct a second runtime manager or parallel HTTP/cookie/cache store.
- Added the pinned `Book` type-bit mutation helpers required by WebBook/JsSourceBook and extended the media-type regression source to cover add/remove/reset semantics. Existing `Book.isWebFile`, source-type and navigation-policy helpers are reused.
- Added pinned `RuleData` implementation needed by WebBook's discovery rules. Tests are source-only and unexecuted.
- This closes source-level wiring for the search→detail→TOC→content path, but compile/runtime/E2E status remains unverified; no Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 240｜全局登记 1565

**原始标题：** Restore source-aware WebView rule JavaScript bridge

- 日期：2026-12-18。
- Removed the fail-closed placeholder in `BackstageWebView.getStrResponse()` and restored the pinned rule-mode JavaScript interface lifecycle: `WebCacheManager`, active source, `WebJsExtensions`, shared interface names and the pinned injection prelude.
- The active `BaseSource` is now passed directly from `AnalyzeRule`; the WebView host no longer attempts to look it up through the removed legacy `bookSourceDao`. It applies the pinned `withSourceNavigationContext` wrapper so source navigation restrictions remain scoped to the active rule context.
- Added the pinned `SourceNavigationBridge` adapter and a source-contract regression covering source injection, interface registration, and the JavaScript prelude. Test source is not executed.
- This closes the source-aware `AnalyzeRule.getWebJsResult` host wiring at source level; Android WebView execution/lifecycle remains unverified. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 241｜全局登记 1566

**原始标题：** Route AnalyzeUrl WebView options through the shared WebView host

- 日期：2026-12-18。
- Restored the public pinned \`AnalyzeUrl.initUrl()\` entry point while keeping the existing resolver-based initialization pipeline.
- Removed the explicit unsupported-WebView failure. URL options with \`webView=true\` now dispatch to the existing pooled \`BackstageWebView\`, passing \`webJs ?: jsStr\`, \`sourceRegex\`, source headers/tag, delay and source context. POST requests first use the already installed shared \`SourceRequestClient\`; pinned redirect-before-WebView behavior is retained.
- Ordinary HTTP requests continue through the same installed transport and source limiter; XML declaration and \`bodyJs\` response transformation remain in the non-WebView branch. No second OkHttp client, CookieStore or WebView pool is created.
- Added source-contract coverage for the public init API and WebView dispatch; test source is not executed. Android WebView execution remains unverified. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 242｜全局登记 1567

**原始标题：** Strengthen AnalyzeUrl initialization and WebView contract regressions

- 日期：2026-12-18。
- Added a direct JVM regression source that constructs AnalyzeUrl, calls the restored public `initUrl()` method again, and checks the normalized URL remains stable without issuing a request.
- Corrected Kotlin escaping in the WebView bridge source-contract assertion so the expected literal matches the injected JavaScript prelude without accidentally interpolating test-scope variables.
- Test sources only; not executed. No production behavior, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 243｜全局登记 1568

**原始标题：** Keep nested java.ajax JS/WebView behind the PoC-3 gate

- 日期：2026-12-18。
- After migrating pinned `AnalyzeRule`, found that its upstream `ajax` and the shared `JsExtensions.ajax/ajaxAll/ajaxTestAll` helpers could call `AnalyzeUrl` and accidentally enable nested URL-js/bodyJs/WebView execution before the PoC-3 gates were approved.
- Added an explicit nested-AJAX call marker. Static URL options continue through the existing shared HTTP transport; URL-js/embedded scripts fail before any request, bodyJs fails after exactly one request, and webView=true fails before transport. No production `sourceAjaxHostCall` callback or nested Rhino evaluator is wired.
- Added request-count regression sources for URL-js, bodyJs and WebView rejection; also corrected missing byte-array/null assertion imports in the shared-transport test and set the static-option case to prove it remains allowed. Tests are not executed.
- Updated the PoC-3 service-contract audit: nested AJAX remains NOT APPROVED until all six deterministic gates are executed and pass. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 244｜全局登记 1569

**原始标题：** Complete nested-AJAX regression test imports

- 日期：2026-12-18。
- Corrected the shared AnalyzeUrl transport test's missing OkHttp `toRequestBody` import used by its multipart fixture. This keeps the newly added static/dynamic nested-AJAX request-count cases alongside the existing upload contract in one compilable test source.
- Test source only; not executed. No production behavior, Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 245｜全局登记 1570

**原始标题：** Reconcile the six PoC-3 gate labels with existing tests

- 日期：2026-12-18。
- Mapped all six deterministic gates to the existing Rhino runtime, AJAX adapter, shared transport, HTTP bridge, request-policy and helper-ABI test sources. The three prose-only test labels are not separate classes; equivalent coverage already exists under the mapped names, so no duplicate test suites were added.
- All mapped tests remain unexecuted. Gate status remains NOT VERIFIED and PoC-3 remains NOT APPROVED; the 1568 static-only nested-AJAX guard does not count as a passed gate.
- Documentation only. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 246｜全局登记 1571

**原始标题：** Add pinned AnalyzeUrl network-option and login-header regressions

- 日期：2026-12-18。
- Migrated the pinned `AnalyzeUrlNetworkOptionsTest` coverage for cookie-domain selection, synthetic source namespaces, timeout/redirect parsing, DNS IP validation/scoping, proxy incompatibility, redirect-before-WebView, bounded client timeouts and interceptor removal. Adapted the private-field assertion to the current `cookieDomain` property name.
- Migrated the pinned `AnalyzeUrlLoginHeaderContractTest` source-site restriction contract. These tests complement the existing URL-option, mutable-header and shared-transport regressions.
- Test sources only; not executed. No Gradle, CI, APK, artifact download or server action.



### 第三类专属编号 247｜全局登记 1572

**原始标题：** Migrate AutoTask runner and action protocol onto the shared Rhino/reading owners

- 日期：2026-12-18。
- Migrated the pinned `AutoTaskRunner`, `AutoTaskProtocol` and bounded log formatter. Task execution now calls the existing factory-installed `AutoTaskScriptExecutor`/Rhino runtime; it does not create a second Rhino engine, CacheManager backend owner, CookieStore or source runtime.
- Restored pinned action parsing and dispatch for `notify` and `refreshToc`, including Rhino result normalization, cancellation propagation, unknown-action rejection, notification ID/text bounds, chapter-delta detection, cache retry policy, and refreshToc detail/TOC/cache behavior. Replaced the removed legacy `appDb.bookSourceDao` lookup with `SourceHelp.getSource(book.origin)`, which materializes the real BookSource from the existing lossless raw-JSON source catalog. Book/Chapter persistence and content caching continue to use the single existing DAO facade and `BookHelp`.
- Added the pinned `AutoTaskCoreTest` regression source and the required notification vector plus default/Chinese notification strings. No reader/home/shelf UI was changed.
- Static source review only; test source is not executed. No Gradle, CI, APK, artifact download or server action.
- Known remaining refreshToc edge: current `LocalBook.getChapterList()` has no TXT parser dispatch, so local TXT refresh is not closed by this record; do not claim all local formats work. AutoTask JobService/Scheduler/Manifest lifecycle and task-management UI remain unconnected.



### 第三类专属编号 248｜全局登记 1573

**原始标题：** Connect the pinned TXT chapter parser and TOC-rule defaults

- 日期：2026-12-18。
- Migrated the pinned `TextFile` parser and `defaultData/txtTocRule.json`. TXT TOC detection, encoding detection, byte-offset chapter ranges, long-chapter splitting, title replacement JS, per-chapter word counts and content reads now use the real parser rather than the previous content-only byte-range reader.
- Connected `LocalBook.getChapterList/getContent/clear` to the parser and its cache. The parser reads/writes the existing `appDb.txtTocRuleDao`; when the table is empty it imports the pinned default rules asset into that same DAO. Added the local-file modified-time check through the existing `FileDoc` API.
- Added an empty-TOC guard that throws the existing `TocEmptyException` before refreshToc can replace persisted chapters with an empty list. Added a focused source-contract regression.
- Static source review only; tests are not executed. No Gradle, CI, APK, server or UI change.



### 第三类专属编号 249｜全局登记 1574

**原始标题：** Close AutoTask model, dual-slot scheduler and JobService lifecycle

- 日期：2026-12-18。
- Migrated the pinned `AutoTask` persistence/execution facade, dual-slot `AutoTaskScheduler` and `AutoTaskJobService`. The facade retains legacy CacheManager rule migration, stable task configuration export, generated book-update tasks, order merge, run-state updates and scheduler refresh after mutations. The missing `mergeFilteredOrder` dependency was inlined with the same stable filtered-order semantics rather than importing an unrelated collection surface.
- Registered the persisted JobService with `BIND_JOB_SERVICE` and `RECEIVE_BOOT_COMPLETED`; restored the `channel_web` ID and created its notification channel. Added `BadcatApplication` startup bootstrap. A shared mutex ensures the factory-installed Rhino runtime/CacheManager backend exists before legacy task migration or a cold JobService dispatch; the task executor now delegates BaseSource construction to the single `AutoTask.buildSource` implementation.
- Reuses the current ReadingEngineFactory, RhinoSourceScriptRuntime, CookieStore/cache stores, AutoTaskRule DAO and notification resources. No task-management or settings UI was added in this record.
- Added a focused scheduler/Manifest/bootstrap contract test source; existing AutoTask core, schedule-policy and executor regression sources remain present. None have been executed. No Gradle, CI, APK, server or UI action.
- Remaining: task management/edit/debug UI and the `autoTaskService` preference control are not connected; do not claim tasks can yet be enabled/configured through the app UI.



### 第三类专属编号 250｜全局登记 1575

**原始标题：** Route AutoTask imports through the model owner and remove a duplicate resource

- 日期：2026-12-18。
- Changed the existing online AutoTask import flow to call AutoTask.importRules instead of writing auto_task_rules directly. The model owner now performs the merge/upsert transaction and refreshes the scheduler only after the transaction completes; import validation and visible dialog layout are unchanged.
- Removed the duplicate web_service string resource from auto_task_strings.xml. Added a regression assertion that the AutoTask import flow uses the model owner and that resource names in this file are unique. The duplicate existed before 1574; this record closes the resource-build risk rather than attributing it to the scheduler commit.
- Source review only; tests are not executed. No Gradle, CI, APK, server or visual UI change. Automatic execution still depends on the persisted autoTaskService preference, whose visible control and task management/edit/debug screens remain deferred to final UI integration.



### 第三类专属编号 251｜全局登记 1576

**原始标题：** Migrate RSS feed fetching, rule parsing and paginated article content

- 日期：2026-12-18。
- Migrated pinned `Rss`, `RssParserDefault` and `RssParserByRule`. Feed retrieval and article-content requests now use the existing `AnalyzeUrl`/shared request runtime, source-scoped `RssSource`, `RuleData`, `AnalyzeRule` and `StrResponse`; login-check JS, error-response fallback and redirect diagnostics retain pinned behavior.
- Restored default XML item parsing and rule-based article field extraction (title/date/description/image/link), next-feed-page URL resolution, article type metadata, reverse ordering, sequential content-page traversal with visited-URL loop protection, and bounded concurrent multi-page content fetching through the already-present `FlowExtensions.mapAsync`. No new HTTP client, cookie store, parser engine or RSS persistence owner was created.
- Migrated the pinned RSS content-pagination regression source, removing only the upstream debug-UI test rule and editor/help-file assertions that do not exist in this host; added a focused default XML parser fixture. Tests are present but unexecuted.
- RSS source/article management and reading UI remain deferred to Phase 6; no existing Badcat UI was changed. No Gradle, CI, APK, server or workflow action.



### 第三类专属编号 252｜全局登记 1662

**原始标题：** Preserve the real BatchContentContext type across the Rhino host bridge (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1b504f243ebf5f2380e650dd54efd8d17c0221ad`。
- Replaced the Phase-3 Rhino host bridge's erased `Any?` batch-context contract with the existing real `io.legado.app.model.BatchContentContext?` type across `RhinoSourceHostCapabilities`, `RhinoSourceLoginExtensions` and `RhinoSafeSourceJavaExtensions`. The typed value now crosses the complete context-provider chain without casts or marker objects.
- Updated source-contract regressions to construct and return a real BatchContentContext instance. `cacheContent(chapter: Any?, content)` remains intentionally unchanged because the pinned public JS ABI accepts a wrapped chapter object or URL-like identifier; batch cache/save semantics remain Phase 5.
- This closes only the erased batch-context type seam. It does not migrate the complete `BaseSource`/`JsExtensions` ABI, change the current `java`/`source` object identity, or wire a new production batch-context owner into the Rhino host. The existing WebView reader UI and search/detail/TOC/content operation order are unchanged.
- Regression sources are present but NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.



### 第三类专属编号 253｜全局登记 1663

**原始标题：** Apply pinned NativeBaseSource property semantics to the Rhino source bridge (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ea309713fb6afa5c6347f0f52c93fbf5c32b05a3`。
- Ported the pinned `io.legado.app.help.rhino.NativeBaseSource` wrapper and registered its factory for the active `RhinoSafeSourceJavaExtensions` bridge in `RhinoWrapFactory`. Source properties remain readable, ordinary `setX` methods are hidden, arbitrary property writes are ignored, and the special `variable` property still routes through `setVariable`.
- Added a Rhino regression source proving that assigning `java.loginUrl` does not mutate the source context, `java.setLoginUrl` is hidden, and `java.variable` remains writable.
- This closes the BaseSource JavaScript property-access wrapper seam only. It does not claim the custom bridge is now the concrete upstream `BaseSource`/BookSource object, does not close the complete `JsExtensions` ABI or source object identity, and does not change search/detail/TOC/content execution order or the default WebView reader UI.
- Regression source NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.



### 第三类专属编号 254｜全局登记 1664

**原始标题：** Bind one retained pinned BaseSource object to source/sourceApi (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `15625614d39f5d9a4fb5545e48bcc8cdb9f78992`。
- `RhinoSourceLoginExtensions` now materializes the actual `io.legado.app.data.entities.BookSource` from the current engine descriptor's retained `rawJson`, validates `getKey() == source.id`, and retains that concrete model while the raw-JSON snapshot is unchanged. A changed snapshot replaces the model; `clearSourceState` already evicts the per-source bridge and therefore releases this retained identity.
- Root, nested AnalyzeUrl and BaseSource-login scopes now bind `source` and `sourceApi` to the same context-bound upstream `BaseSource` object. `java.getSource()` returns that same object instead of the custom helper bridge. Missing raw JSON does not fabricate a reduced model: source/sourceApi and getSource remain null, while the existing java helper bridge remains available.
- Replaced the anonymous navigation delegate with named `SourceNavigationBoundBaseSource`; its `getSource()` returns itself and it retains the active navigation context while preserving the pinned navigation suppression callbacks. Registered `NativeBaseSource` wrapping for both concrete BookSource and the navigation-bound proxy, preserving hidden `setX` methods and writable `variable`.
- This closes the retained BaseSource identity seam for `source`/`sourceApi` and `java.getSource()`; it does **not** claim the custom `java` object is already the complete upstream `JsExtensions` implementation or the pure-JS `JsSourceEngine`. Those ABI/lifecycle differences remain open. Search/detail/TOC/content order and the default WebView reader UI are unchanged.
- Added regression sources for snapshot identity reuse/invalidation, navigation-proxy self identity, and runtime source/sourceApi/getSource handoff. Tests NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.



### 第三类专属编号 255｜全局登记 1665

**原始标题：** Preserve typed BatchContentContext on the retained BaseSource view (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `88bac8cd47fcb43e70c1f574d25e3bba31e3810c`。
- `SourceNavigationBoundBaseSource` now carries an optional typed `BatchContentContext` provider and overrides `getBatchContext()`; `RhinoSourceLoginExtensions` passes its existing provider into the retained BaseSource view. This preserves the 1662 typed boundary on the real object returned by `source`, `sourceApi`, and `java.getSource()`.
- `withSourceNavigationContext` still returns the original source unchanged for ordinary WebView calls with no suppression marker and no batch provider. The Rhino source session supplies its provider, so its BaseSource view is context-bound even when the current provider returns null.
- Unchanged raw JSON keeps the concrete BookSource model and current binding stable until the navigation context is refreshed; a changed raw snapshot replaces the concrete model. `clearSourceState` remains the eviction boundary.
- This does **not** create a production batch owner or claim Phase 5 cache/save semantics are complete; the provider remains the existing host capability callback and may return null. The next step is to bind `java` to the pinned BaseSource/JsSourceEngine implementation without dropping this typed context or source navigation behavior. Reader UI and feature order are unchanged.
- Added a regression source proving the retained BaseSource view exposes the same typed batch context. Tests NOT EXECUTED; no Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.



### 第三类专属编号 256｜全局登记 1666

**原始标题：** Bind java to pinned BaseSource/JsSourceEngine with shared source identity (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1bdecf335db504435d6f3f13d8356963147998de`。
- Ordinary BookSource rules now bind `java`, `source`, and `sourceApi` to the same retained, context-bound upstream BaseSource view. Pure-JS sources bind `java` to the pinned `JsSourceEngine` and bind `source`/`sourceApi` to that same BaseSource view; `JsSourceEngine.getSource()` returns the view.
- `JsSourceEngine` now accepts an optional BaseSource binding and typed batch-context provider. Its function scope uses the shared source binding, propagates its navigation context, and returns its active per-call batch context before falling back to the host provider. Existing two-argument constructors retain their previous defaults.
- The custom `RhinoSafeSourceJavaExtensions` remains an internal host/fallback bridge only when no retained raw-JSON source model is available; it is no longer the normal JS `java` object. The current cookie/cache global variables remain separate host bridges and are the next lifecycle gap.
- Typed `BatchContentContext`, navigation suppression, NativeBaseSource property restrictions, and source snapshot invalidation are preserved. No production batch owner or Phase 5 cache/save semantics are claimed. UI, search/detail/catalog/content order, and the default WebView reader are unchanged.
- Added regression sources for pure-JS engine binding and typed batch-context propagation. Tests NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data untouched.



### 第三类专属编号 257｜全局登记 1667

**原始标题：** Bind upstream CookieStore and CacheManager globals in Rhino scopes (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-18；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `620d579e07a83ead9c6af7f42dff0d5fa5f8260c`。
- Root, nested AnalyzeUrl and BaseSource-login scopes now bind `cache` to the process-global pinned `CacheManager` object after installing the app-owned `RhinoSourceCacheExtensions` backend. The global object identity and overload surface now match BaseSource.evalJS/JsSourceEngine; the backend remains serialized by the existing CacheManager execution lock and backed by the shared app-global stores.
- When the app factory has installed the stable `SharedPreferencesSourceCookieJar` backend, Rhino scopes bind `cookie` to the pinned process-global `CookieStore` object. Direct runtime/test construction without an installed global backend retains the explicit `RhinoSourceCookieExtensions` fallback. The new `isInstalled/currentBackend` accessors are internal lifecycle probes; they do not expand the JS API.
- This restores the full CookieStore helper surface and cross-source registrable-domain cookie semantics without creating a second cookie owner. The cookie jar remains installed by the single factory-owned backend; CacheManager continues to use the app-global key/value and file stores.
- Added a regression source proving the installed CookieStore and CacheManager globals are the objects exposed to JS. Tests NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action; original APK/data and reader UI untouched.
- Next: close `jsLib/mainJs/shared scope` lifecycle and source isolation without changing the established source execution order.



### 第三类专属编号 258｜全局登记 1668

**原始标题：** Invalidate source globals across runtime instances (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7971a3a8cbd812f6404b93a856c0abfc1d40de05`。
- Removed the per-`RhinoSourceScriptRuntime` source-identity registry from shared-global cleanup. `clearSourceState(sourceId)` now derives the pinned `BookSource` class identity and MD5 source-key hash directly, then calls `ScriptBindings.removeSharedGlobalStatesBySource`. This matches the process-global `SharedJsScope`/shared-generation ownership and does not depend on which runtime instance originally evaluated the source.
- Added a regression source where runtime A creates and reads a source global, runtime B clears that source, and runtime A must then observe `undefined`. Existing process-wide per-source mutex fencing remains unchanged.
- This closes cross-runtime cleanup visibility only; it does not claim the full jsLib/mainJs lifecycle or source-isolation workstream complete. Tests NOT EXECUTED; no Gradle/test/build/CI/APK/workflow/server action. UI and original APK/data untouched.
- Next: audit mainJs execution and nested scope reuse against the pinned `JsSourceEngine`/BaseSource paths, preserving one source identity and the pinned execution order.



### 第三类专属编号 259｜全局登记 1669

**原始标题：** Key CryptoJS shared scope by the retained upstream BookSource identity (PHASE 3; SOURCE UPDATED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `950c0df2833f185db687ab687dcd9eea8809540f`。
- The source runtime previously selected its no-jsLib CryptoJS scope before resolving the retained upstream `BookSource`, using the app transport DTO as the identity owner. Pinned `SharedJsScope.getCryptoScope` keys by object identity plus thread, and upstream `BaseSource.evalJS`/`JsSourceEngine` pass the retained upstream source object.
- Scope selection now occurs after `RhinoSourceLoginExtensions` resolves the retained concrete `BookSource`; the shared-scope selector uses that model as the CryptoScope owner, falling back to the transport model only when no pinned model can be materialized. Each invocation still receives a fresh child scope; jsLib and per-source global-state chaining are unchanged.
- Added a focused manager/selector regression source proving two distinct transport snapshots for one retained source reuse the same identity-keyed CryptoJS scope. Tests NOT EXECUTED; no Gradle/test/build/CI/APK/workflow/server action. Reader UI and original APK/data untouched.
- Next: verify mainJs runs once per pure-JS invocation and remains absent from AnalyzeUrl/BaseSource helper scopes, including nested login UI calls, then close remaining source scope invalidation boundaries.



### 第三类专属编号 260｜全局登记 1670

**原始标题：** Verify pinned mainJs lifecycle across pure-JS and BaseSource entry points (PHASE 3; REGRESSION SOURCES ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；基于 main 6df134ea1d37bbf105f732d0ac0a085aa7214bc2。
- Compared pinned JsSourceEngine, BaseSource.evalJS, AnalyzeUrl and login paths against current main. Pure-JS function calls create a fresh scope and execute mainJs once; ordinary BaseSource helper/header and AnalyzeUrl scopes do not auto-run mainJs; Login UI v2 composes the raw mainJs prefix with its render/action call; legacy dynamic login defaults evaluate getLoginJs() and the inline UI script in one scope.
- Added focused regression sources for direct pinned JsSourceEngine fresh-scope behavior, BaseSource evalJS/header isolation, legacy dynamic login defaults using pure-JS mainJs, and Login UI v2 action single execution. Existing coverage already exercises root invocation count, AnalyzeUrl isolation, Login UI v2 render, source-global cleanup, jsLib refresh and remote-library cache invalidation.
- No confirmed production execution-order defect was found, so production runtime code was not changed. The startsWith(mainJs) guard is retained because the Login UI v2 service composes the exact raw mainJs string at the start of its script; changing the execution order would risk duplicate top-level lexical declarations.
- Regression sources NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action. Existing reader UI and original APK/data remain untouched.
- Next: continue the remaining Phase-3 source snapshot, scope invalidation and concurrency/cancellation boundaries, then resume the real pinned pagination producer. Phase 3 is not complete and no validation gate is claimed.



### 第三类专属编号 261｜全局登记 1671

**原始标题：** Refresh retained Rhino source-bridge callbacks on every invocation (PHASE 3; SOURCE UPDATED, REGRESSION ADDED, TEST NOT RUN)

- 日期：2026-12-19；固定上游：`gedoor/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `69e23bdaaa182af3dc17b800a075c36917e17584`。
- Confirmed `sourceExtensions.computeIfAbsent(source.id)` intentionally retains the source bridge so the concrete pinned BookSource identity and source session survive repeated evaluations. However, the bridge's header, login-default, login-runner, evalJS, Login UI v2/action, refresh and batch-context callbacks were closures created inside the first `evaluateInternal` call. Later calls refreshed the source model and navigation context but left those invocation-local callbacks attached, so a repeated source ID could reuse stale scope/host capabilities.
- Added one immutable, volatile evaluation-callback bundle and replace it on every source invocation while retaining the same source bridge and unchanged raw-JSON BookSource identity. The retained BaseSource view now uses a stable batch-context provider that resolves through the latest callback bundle. Added a regression source that reuses one source ID across calls while changing host capabilities and the dynamic header rule; it asserts the second invocation uses its own host and header callback.
- Regression source NOT EXECUTED. No Gradle/test/build/CI/APK/workflow/server action. Default reader UI and original APK/data remain untouched. This closes callback freshness only; Phase 3 remains open.
- Next: continue the real pinned pagination producer. Keep ChapterProvider review count/key inputs bound to the exact book/source/chapter and request version; thread a complete immutable layout context through the pinned TextChapterLayout/entity/column closure; inject bounded read-only image dimensions; derive offsets only from generated TextPage.chapterPosition. Do not revive the removed unconsumed review-summary shortcut or use empty/DTO columns. Preserve the default WebView UI.



### 第三类专属编号 262｜全局登记 1902

**原始标题：** Add bidirectional lossless mapping for runtime BookSource

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `caef5ef567aaed8cc3a0bd42bda6531911ecb100`。
- 内容：对照上游 BookSource、Book、BookChapter、SearchBook 与六种书源规则模型的构造字段；补齐实际 app-runtime BookSource 与 LegadoUpstreamBookSource 的双向映射，覆盖全部 33 个书源字段及六种嵌套规则。
- 无损边界：运行时 BookSource 不拥有 raw JSON；调用方必须提供原始 companion-row 快照，统一无损 codec 负责合并已知字段修改并保留未知顶层/嵌套字段。
- 源码/回归：`LegadoRuntimeModelMapper.kt` 新增映射；`LegadoRuntimeModelMapperTest.kt` 新增全字段、未来字段保留、编辑回读和原始文本精确保留回归。测试与编译 NOT RUN。
- 类别判断：第三类 Legado 运行时；属于统一六阶段第 1 阶段，不改变第二类阅读器产品任务。
- 生产接线补齐（本次）：`SourceHelp.getSource()` 与 `BookSourcePart.getBookSource()` 均改为 `LegadoUpstreamBookSource.decode(rawJson).toRuntimeBookSource()`；保留各自原始 raw JSON 来源，并在两个入口验证 `bookSourceUrl` 身份。新增 source-contract regression 锁定两条真实入口不再绕过共享 mapper 直接 Gson 解码。
- 状态：双向映射、两个真实运行时入口接线及回归源码已提交；测试/编译未运行，不得标记第一阶段完成。


### 第三类专属编号 263｜全局登记暂缓（按用户要求）

**原始标题：** Resolve one runtime BookSource from its validated raw snapshot without scanning the entire catalog

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `8cca7b3fea0fe4709144ee62e92e868d6f5a7f6e`。
- 根因：`SourceHelp.getSource(key)` 为读取一个书源调用 `catalog.all()`，导致整个书源表及所有 typed/raw 配对都被扫描、解码和校验；一个无关书源的损坏快照也会阻断当前有效书源的读取，并使每次脚本/规则入口产生 O(N) 读取成本。
- 修复：在 Room catalog 增加按 sourceId 的单行 raw JSON 查询，复用迁移入口、catalog mutex，并在同一 Room transaction 内读取和执行 `checkedBookSourceEntity` typed/raw 一致性检查；经 `FileBookSourceCatalog` facade 暴露给 `SourceHelp.getSource`。只校验请求书源，不绕过该行完整性检查，不创建第二个数据所有者。
- 回归源码：新增 source-contract 检查，锁定 SourceHelp 不再调用 `catalog.all()`；新增 Room instrumentation 回归，证明目标书源快照可读且同表无关损坏书源不会阻断它，而目标书源 typed/raw 不一致仍返回失败。测试未运行。
- 阶段：第三类统一六阶段第 1 阶段（官方模型、无损快照与持久化入口）；本条仅关闭单书源运行时读取路径的扫描/隔离缺口，不代表第一阶段完成。
- 登记边界：只新增第三类专属编号 263；全局编号暂缓，未修改总登记簿/总必读清单。
- 状态：源码、回归源码和第三类专属登记已提交；未执行 Gradle/JUnit/Android instrumentation、CI、APK 或服务器操作。


### 第三类专属编号 264｜全局登记暂缓（按用户要求）

**任务：** Preserve dynamic-default projection snapshots when mapping runtime Book and SearchBook into lossless upstream models

- 日期：2026-12-20；阶段：第三类统一六阶段第 1 阶段（官方模型与无损序列化）；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 起始 main HEAD：`40cf9d826cfa071ed31a491cb706158968d3fc8d`。
- 发现：`Book.toLegadoBook(rawJson)` 与 `SearchBook.toLegadoSearchBook(rawJson)` 直接构造 projection，没有调用已有的 `withBookProjectionSnapshot` / `withSearchBookProjectionSnapshot`。当原始 JSON 未包含上游动态默认字段（Book 的 `latestChapterTime`、`lastCheckTime`、`durChapterTime`，SearchBook 的 `time`）时，`encodeLossless` 会重新解码 raw JSON 并以新的当前时间作为基线，可能把无修改的旧运行时值误判为编辑，改写原始 wire 文档。
- 允许文件：`app/src/main/java/app/badcat/client/storage/LegadoRuntimeModelMapper.kt`、`app/src/test/kotlin/app/badcat/client/storage/LegadoRuntimeModelMapperTest.kt`、本专属登记簿、`03-LEGADO-RUNTIME-INDEX.md`、`docs/LEGADO-CORE-QUICK-START.md`。
- 实施：`Book.toLegadoBook(rawJson)` 现在调用 `withBookProjectionSnapshot`；`SearchBook.toLegadoSearchBook(rawJson)` 现在调用 `withSearchBookProjectionSnapshot`。两个 helper 记录当前 typed projection，避免将动态默认值误判为编辑。新增回归覆盖原始文本 no-op 精确保留、编辑已知字段后保留未来字段，以及缺失的动态默认字段不被无意写入。
- 风险与边界：不改变上游模型字段、默认值、Book/Chapter/SearchBook 身份语义或 Room 单一数据所有者；不改变 BookChapter、schema/migration、Reader/UI、Phase 2 AnalyzeRule/AnalyzeUrl。
- 验收：源码与回归测试完成并静态复核；Gradle/JUnit、CI、APK、服务器和设备验证均不在本次授权内。未获验证授权前保持 NOT RUN / NOT VERIFIED，不得据此宣布第一阶段完成。
- 登记边界：只新增第三类专属编号 264；全局登记暂缓，不修改总登记簿、总必读清单或全局编号计数。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。静态复核通过；测试/编译仍未执行。


### 第三类专属编号 265｜全局登记暂缓（按用户要求）

**任务：** Match pinned Legado ReplaceRule import aliases, constructor defaults and duplicate-ID replacement semantics

- 日期：2026-12-20；阶段：第三类统一六阶段第 1 阶段（官方模型、无损序列化与导入导出）；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 起始 main HEAD：`847249094601a9309011b98c1e1ce4de34421a19`。
- 发现：上游 `ReplaceAnalyzer.jsonToReplaceRule` 除现代 `pattern/name/scope/isEnabled/order` 字段外，还兼容旧版 `regex/replaceSummary/useTo/enable/serialNumber`，缺失 ID 时使用 `ReplaceRule()` 的当前时间默认值；Room DAO 使用 `OnConflictStrategy.REPLACE`，同 ID 后项覆盖前项。当前 codec 只接受现代字段、拒绝缺失 ID 和重复 ID；`withEnabled` 对旧格式写入 `isEnabled`，而上游旧格式读取的是 `enable`，导致开关更新无效。另：上游数组导入会过滤正则无效项，而单对象导入保留非空但正则无效的规则；本地 catalog 当前对两种形态都整体拒绝。
- 允许文件：`integration-contract/src/main/kotlin/app/badcat/engine/LegadoReplaceRuleCodec.kt`、`integration-contract/src/test/kotlin/app/badcat/engine/LegadoReplaceRuleCodecTest.kt`、`app/src/main/java/app/badcat/client/FileReplaceRuleCatalog.kt`、`app/src/androidTest/java/app/badcat/client/FileBackedReplaceRuleDaoTest.kt`、本专属登记簿、`03-LEGADO-RUNTIME-INDEX.md`、`docs/LEGADO-CORE-QUICK-START.md`。
- 实施：按上游现代/旧版分支恢复字段别名及各自默认值；缺失 ID 使用上游动态默认并写回快照，ID=0 在文件持久化入口分配稳定唯一 ID、负 ID 保留；对齐 pinned Gson 的 String/Boolean/Long/Int 转换。导入解码接受重复 ID，由现有 LinkedHashMap 按输入顺序实现后项覆盖；持久化文件读取仍强制唯一 ID；旧格式 enable 更新写回 `enable`，现代格式写回 `isEnabled`。新增区分单对象/数组的导入解码：数组过滤正则无效项，单对象保留非空无效规则，空 pattern 仍拒绝。增加 codec 与 app catalog 回归。
- 风险与边界：保留未知 JSON 字段、规则 ID、现有 FileReplaceRuleCatalog 单一 AtomicFile 所有者和选择/执行语义；不迁移 Room schema，不改 ReplaceRule 作用域算法或正文处理器，不触碰阅读器 UI。
- 验收：源码和回归测试完成并静态复核；Gradle/JUnit/Android instrumentation、CI、APK、服务器和设备验证不在本次授权内。未获验证授权前保持 NOT RUN / NOT VERIFIED。
- 登记边界：只新增第三类专属编号 265；全局登记暂缓，不修改总登记簿、总必读清单或全局编号计数。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。静态复核通过；测试/编译仍未执行。

## 待核对边界

- 601–1003：范围级摘要与审计明确提及的单条登记分开统计；未找到具体登记的编号留空。
- 1004–1461：仅收录审计文档明确引用的独立编号；没有逐条证据的编号保持空白，不推断其历史上绝对不存在。
- 1462–1901：任务正文来自 `docs/project-completion-checklist.md`、`03-LEGADO-RUNTIME-INDEX.md`；保留原始标题、任务说明、日期、固定上游/提交基线及源码、测试、CI、验收状态。
- 同号多标题的原始片段完整保留并归入同一主类别，不重复计算全局登记数。






### 第三类专属编号 266｜全局登记暂缓（按用户要求）

**任务：** Restore pinned AnalyzeUrl per-source admission for java.ajax transport

- 日期：2026-12-21；阶段：第三类统一六项第 3 项（Rhino 扩展 API、BaseSource 与 JS 生命周期）；固定上游：LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9；起始 main HEAD：f1e06242b7a3fc629789e00a7c7110e7f777b02b。
- 根因：固定上游 AnalyzeRule.ajax() 进入 AnalyzeUrl.getStrResponse()；普通文本请求由 getStrResponseAwait() 获取每书源 ConcurrentRateLimiter，非 Base64 二进制 type 请求由 getResponseAwait() 获取限额，只有匹配的 Base64 type Data URI 在进入该请求边界前返回。坏坏猫的 LegadoJavaAjaxRequestAdapter.executeTransport() 此前直接调用 HTTP client，两个生产组合根均因此绕过已有的 per-source admission。
- 修复：将已有 SourceRequestRateLimiter 注入 LegadoJavaAjaxRequestAdapter，两个生产组合根传入各自共享的同一 limiter；prepare 阶段保留当前书源 concurrentRate，transport 阶段在请求构造完成后、HTTP client 调用前仅 acquire 一次。匹配的 Base64 type Data URI 保留上游绕过行为，其他 binary type 请求仍限流。
- 回归源码：新增 exactly-once 且先于 transport 的 admission 测试、Base64 type Data URI bypass 测试、非 Base64 binary type admission 测试。请求构造失败发生在限流前；transport/status/bodyJs 失败发生在一次 admission 后。
- 边界：本条只补齐每次 java.ajax 请求的上游限流语义；batch reservation、ajaxAll skipRateLimit、blocking path 仍是独立缺口。生产 sourceAjaxHostCall 仍保持未接线，六项 PoC-3 门禁仍须全部实际通过后才能启用 nested URL-js/bodyJs/WebView。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/CI，未构建 APK，未访问服务器，未修改 workflow、原始 APK 或原始数据。
- 登记边界：仅新增第三类专属编号 266；全局登记暂缓，不修改全局编号与总必读清单。

## 第三类专属编号 277｜第三阶段 — 补齐源限流器阻塞等待与批次预留契约

- 日期：2026-12-21；基于 main `bee14405a96cf926f46717a4dd3739b30a9c6463`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对照上游 `ConcurrentRateLimiter`：除可取消的 suspend 等待外，还公开同步阻塞等待；批量正文流程先为整批预留一个书源频率名额，批内由书源发出的每个 AnalyzeUrl 请求仍独立限流。
- 修复：`SourceRequestRateLimiter` 增加 `reserveBatch` / `reserveBatchBlocking` 契约，默认复用同一 source-key 记录；增加 `acquireBlocking`，具体 Legado limiter 使用 Thread.sleep 等待并与 suspend 路径共享同一原子记录，不另建计数器。
- 新增回归源码：阻塞等待直到窗口滚动；批次预留与批内请求分别消耗名额；阻塞批次预留与阻塞请求共享同一 source 记录。
- 边界：只补齐限流器契约与行为，不接入 `BatchContentContext` 或提前实现第五项批量正文生命周期；`ajaxAll(skipRateLimit)` 仍只允许在对应重载显式绕过。测试/编译 NOT RUN；未启动 CI、未构建 APK、未访问服务器、未修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 278｜第三阶段 — 将批次预留与同步阻塞限流接入 BaseSource 入口

- 日期：2026-12-21；基于 main `5d9df2aaa14456b4c14c93c4d1669e20b4efcf1b`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核 277 后发现：接口层虽已增加 `reserveBatch`、`reserveBatchBlocking` 和 `acquireBlocking`，但生产包装器 `io.legado.app.help.ConcurrentRateLimiter` 仍将批次入口映射到普通 `acquire`，同步 `withLimitBlocking` 仍通过 `runBlocking` 调用 suspend 等待；新增契约没有进入真实 BaseSource 调用链。
- 修复：`getConcurrentRecord()` 现在调用共享 limiter 的 `reserveBatch`；补齐 pinned `getConcurrentRecordBlocking()` 并映射到 `reserveBatchBlocking`；`withLimitBlocking` 改为同步调用阻塞入口，不再包装 `runBlocking`。默认 `reserveBatchBlocking` 继续复用同一 `acquireBlocking`/source-key 记录。
- 真实调用链：`BookContent.analyzeContentBatch()` 与 `JsSourceBook.getContentBatchAwait()` 已调用 `getConcurrentRecord()`，现在进入批次预留契约；pinned `JsExtensions.get/head/post` 通过 `withLimitBlocking` 进入阻塞限流；批内 AnalyzeUrl/HTTP 请求仍各自调用同一个 limiter 的 `acquire`，不把批次预留误当成请求许可。
- 新增 app adapter regression，通过注入的记录型 limiter 锁定 batch/request/blocking 三条调用边界、source key/rate 透传和阻塞等待先于 block 执行。
- 边界：只接通既有限流契约，不提前实现第五项 `BatchContentContext` 生命周期，不更改 `ajaxAll(skipRateLimit)` 的显式绕过语义；不触碰 nested Rhino 生产 gate。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未执行 Gradle/JUnit/编译/CI，未构建 APK、未访问服务器、未修改 workflow 或原始 APK/数据；全局任务编号保持不变。

## 第三类专属编号 279｜第三阶段 — 将 pinned BaseSource 的 Jsoup 网络 helper 接入共享 transport

- 日期：2026-12-21；基于 main `9b532df43beb1367b81bf0e178f029de621e3a13`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 调用链审查发现：正常源的 `java` 绑定是 pinned BaseSource；其继承的 `JsExtensions.get/head/post` 仍会直接调用 `Jsoup.connect`。runtime 虽已有 `sourceHttpRequestForJsoup` 和 `RhinoJsoupConnectionResponse` 共享 transport 适配器，但仅 `RhinoSafeSourceJavaExtensions` 使用它，实际 BaseSource binding 未接入。纯 JS 的 `JsSourceEngine` 也继承相同接口默认实现。
- 修复：request-context-bound `SourceNavigationBoundBaseSource` 增加同步 Jsoup callback，普通源 `get/head/post` 通过现有 `RhinoSyncHttpBridge` 调用 `sourceHttpRequestForJsoup`；保留显式 headers、enabledCookieJar marker、默认/显式 timeout 与 Jsoup `Connection.Response` 形状。无 runtime callback 的非运行时包装仍委托原始实现。runtime 的纯 JS `JsSourceEngine` 三个方法转发到同一绑定的 BaseSource。
- 回归源码：新增 runtime 集成测试覆盖普通源与纯 JS 源 GET/HEAD/POST、方法/body/headers、cookie marker、默认/显式 timeout，并断言 HTTP worker 不持有 Rhino Context。
- 边界：不创建第二 HTTP client；不启用 nested java.ajax URL-js/bodyJs/WebView；不据此宣称完整 BaseSource ABI 或 PoC-3 门禁通过。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未执行 Gradle/JUnit/编译/CI，未构建 APK、未访问服务器、未修改 workflow 或原始 APK/数据；全局编号保持不变。

## 第三类专属编号 280｜第三阶段 — 对齐 pinned Jsoup 默认请求头

- 日期：2026-12-21；基于 main `d2ac4867049078b91599efef0d0bc414957c1b82`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`，Jsoup `1.23.2`。
- 对照 `HttpConnection.Request` 构造器：每次 `Jsoup.connect()` 默认带 `Accept-Encoding: gzip` 与 `HttpConnection.DEFAULT_UA`；随后 `headers(Map)` 以大小写不敏感方式替换同名默认头。此前共享 transport 接线只转发书源传入的 headers，导致无自定义 UA 时落到 OkHttp 默认 UA，且缺少 Jsoup 默认头。
- 修复：BaseSource 的共享 Jsoup callback 先注入 Jsoup 默认请求头，再按大小写不敏感规则覆盖用户传入值，最后保留 CookieStore marker；普通源与纯 JS 源继续走同一 RhinoSyncHttpBridge/SourceRequestClient。
- 回归源码：扩展普通源 GET/HEAD/POST 与纯 JS GET 测试，检查默认 UA/gzip 以及小写自定义 `user-agent`/`accept-encoding` 对默认值的覆盖。
- 边界：不改变普通 AnalyzeUrl 请求头策略，不引入第二 HTTP client。测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 281｜第三阶段 — 补齐 pinned Jsoup HTTP 状态、压缩与响应上限语义

- 日期：2026-12-21；基于 main `8be429d12167ee5e9596ff45d8c056210f041f8f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`，Jsoup `1.23.2`。
- 继续对照 `HttpConnection.execute()` 发现：默认 `ignoreHttpErrors=false`，状态码小于 200 或大于等于 400 会抛 `HttpStatusException`；Jsoup 默认对显式 gzip/deflate 响应解压但保留原始响应头；默认响应体上限为解压后的 2 MiB；`timeout(0)` 表示无限等待。此前共享 transport 接线没有完整承接这些默认语义，且新增的显式 gzip 默认头会绕过普通透明解压分支。
- 修复：BaseSource helper 对非 200–399 响应抛出同类型 `HttpStatusException`；请求标记区分 Jsoup 解压策略，显式 gzip/deflate 解压且保留 Content-Encoding/Content-Length，Brotli 不擅自解压；请求响应体按解压后 2 MiB 截断；允许 Jsoup timeout=0 映射到 OkHttp 无限 connect/read timeout。
- 回归源码：新增 BaseSource 404/302 行为测试；新增显式 gzip 头解压且保留响应头、2 MiB 响应上限和零超时测试。
- 边界：普通 AnalyzeUrl 显式 Accept-Encoding 仍保持原有压缩字节语义；普通透明 gzip/deflate/br 路径不变。测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 282｜第三阶段 — 补齐 Jsoup 响应解析器与字符集行为

- 日期：2026-12-21；基于 main `fe883a108deba7389a993bdcda770fafbd71067a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`，Jsoup `1.23.2`。
- 对照 `HttpConnection.Response`：响应 Content-Type 命中 XML MIME 类型时，默认解析器切换为 XML；`parse()` 从响应字节按 Content-Type charset 解码，并在 charset 未指定时保留 HTML/XML 自身的编码探测；`charset(String)` 会影响后续 `body()/readBody()`。
- 修复：响应适配器改为基于保留的解压后字节创建 Document，按 XML MIME 类型选择 Parser；body/readBody 根据可变 responseCharset 解码，不再固定返回 transport 预解码文本；StreamParser 同步选择 HTML/XML parser。
- 同时修正 281 的回归测试 HTTP 行结束符，并将新增请求标记字段移到 SourceHttpRequest 构造器尾部，避免改变既有位置参数含义。
- 回归源码：新增 Atom/XML 解析、StreamParser XML 解析、charset setter 解码测试；保留 gzip、2 MiB 上限与零超时回归。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 283｜第三阶段 — 隔离 Jsoup 与 AnalyzeUrl 的请求头策略

- 日期：2026-12-21；基于 main `db3ab156f71322aa67b4daddcde5a60bb0920365`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`，Jsoup `1.23.2`。
- 追踪共享 OkHttp client 的 application interceptor，发现其无条件追加 AnalyzeUrl/HttpHelper 专用的 `Keep-Alive: 300`、`Connection: Keep-Alive`、`Cache-Control: no-cache`；pinned `JsExtensions.get/head/post` 直接使用 `Jsoup.connect()`，不经过该 HttpHelper 默认头层。
- 修复：通过 Jsoup 专用 request tag 跳过这组应用默认头；OkHttp 仍保留协议层必要的默认连接行为，书源显式请求头不受影响，AnalyzeUrl 原有头策略保持不变。
- 回归源码：扩展 Jsoup gzip transport 测试捕获实际网络请求头，确认不再注入 Keep-Alive/Cache-Control，同时保持 gzip 解压与原响应头。
- 另将 responseCharset 的静态 Charset 解码调用改为显式 lambda，避免 Java 静态方法引用的 Kotlin 编译歧义。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 284｜第三阶段 — 对齐 Jsoup CookieStore 与请求代理边界

- 日期：2026-12-21；基于 main `6950240ef948e993ae14f313c82af188d7a8388d`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 追踪 `SourceRequestFactory.create()` 发现它按 AnalyzeUrl 语义提取精确小写 `proxy` 头作为代理配置，并为非 URL source id 附加 AnalyzeUrl 专用 CookieStore namespace；但 pinned `JsExtensions.get/head/post` 直接把用户 headers 交给 Jsoup，使用域名 CookieStore，不使用 AnalyzeUrl source-key cookie namespace，也不读取 `proxy` 头作为 transport proxy。
- 修复：请求工厂增加可选 `extractProxyHeader` 策略，Jsoup 路径关闭该提取并保留普通 proxy header；Jsoup 请求选项清空 proxy 与 synthetic source-key cookie tag，仍保留域名 CookieStore 读取及 CookieJar marker 控制的响应保存。
- 同时保留网络失败的原始 IOException/CancellationException/IllegalArgumentException cause，不再统一丢失 cause 包成无 cause 的 IllegalStateException。
- 回归源码：新增请求工厂 proxy-header/source-key 清理测试；新增真实本地 HTTP 请求测试，确认 Jsoup 仍加载域名 cookie、但不混入 AnalyzeUrl source-key cookie；既有 AnalyzeUrl source-key 合并测试保持不变。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 285 补记 — host preference 接线校正

- `SharedPreferencesRhinoSourceHostCapabilities.threadCount()` 直接读取已安装的 `AppConfig.threadCount`；移除旧的 `SharedPreferencesSourceHttpSettings` 运行时字段，避免保留错误的独立偏好源。
- 同步更新服务契约矩阵中 worker-count 偏好源的描述：现在使用 `PreferKey.threadCount`，旧值仅在目标键不存在时迁移。

## 第三类专属编号 285｜第三阶段 — 将线程数与 User-Agent 设置接回 Legado 偏好源

- 日期：2026-12-21；基于 main `4e6eccbecbd85009a686d230916b456f3b938ded`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对照 pinned `AppConfig`：`threadCount` 读写 `PreferenceManager.getDefaultSharedPreferences` 的 `PreferKey.threadCount`（默认 32）；`userAgent` 读写 `PreferKey.userAgent`，空值回退到由 `BuildConfig.Cronet_Main_Version` 组成的默认 UA。此前 Badcat AppConfig 与 Rhino batch host 使用独立 `legado_http_settings`，导致 Legado 设置页与 JS `ajaxAll` worker count 不一致。
- 修复：AppConfig threadCount/userAgent 改为 pinned default preference；Rhino host worker count 直接读取 AppConfig；旧 `legado_http_settings` 中已保存的 threadCount/userAgent 仅在新偏好键不存在时迁移一次，不清除旧值。
- 回归源码：更新 Android preference tests，覆盖默认 32、旧值迁移、default-preference 写回、host 读取一致性和自定义 UA 迁移。
- 不新增设置 UI，不改源书源独立 header precedence。测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 286｜第三阶段 — 对齐 StrResponse 与 ajaxTestAll 错误语义

- 日期：2026-12-21；基于 main `25237df55cbd86ac9fac0ff7cb464af32f54eaf3`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 对照 pinned `AnalyzeUrl.executeStrRequest(isTest=true)`：正常 HTTP 500/503 仍返回带真实 code/message/body 的 StrResponse；仅传输异常转为 `StrResponse(url, exception.message)`，并把 legacy 错误码写入 callTime：SocketTimeout -2、UnknownHost -3、Connect -4、Socket -5、SSL -6、timeout InterruptedIOException -1、其他 -7。非 test 模式应继续抛出原始传输异常。
- 修复：`ajaxTestAll` 对每个 URL 单独捕获传输异常并生成上述 StrResponse，不再因单个失败取消整个测试批次；CancellationException 仍向外传播；普通 `ajaxAll` 保持异常传播。ReadingEngineFactory 的共享 HTTP 回调现在重抛底层 IOException/CancellationException/IllegalArgumentException，不再无差别包成 IllegalStateException。
- 回归源码：新增完整错误码矩阵、HTTP 503 状态保留、批次 URL 顺序，以及普通 ajaxAll 仍传播 SocketTimeoutException 的测试。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 287｜第三阶段 — 补齐 Rhino 超时与中间 CancellationException 优先级回归

- 日期：2026-12-21；基于 main `4d104e084dbf9a990427417d1ca88f9ac4cab501`。
- 运行时先用 `currentCoroutineContext().ensureActive()` 判定真实 parent Job cancellation，再扫描 Rhino wrapper 全链路寻找 `TimeoutCancellationException`。这避免中间普通 `CancellationException` 抢先遮蔽真正的嵌套超时，也避免 parent cancellation 被误报为 RULE_TIMEOUT。
- 新增 `nestedTimeoutBehindGenericCancellationWrapperBecomesRuleTimeout`：在 parent Job 仍 active 时，构造 Rhino IllegalStateException → 普通 CancellationException → TimeoutCancellationException 的链路，要求返回 RULE_TIMEOUT。同步更新六项 PoC-3 gate 对应测试名与审计说明。
- 现有 parent Job cancellation + nested timeout 测试保持，确保外部取消优先。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 288｜第三阶段 — 修复规则 WebView 异步 JS bridge 的 Activity-null 生命周期断链

- 日期：2026-12-21；基于 main `6c913fe06a4a8395d535809daffa3ddb7cc1d684`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 调用链核对：`AnalyzeRule` 以 `isRule=true` 创建 `BackstageWebView`；该宿主明确以 `activity=null` 创建 `WebJsExtensions`，但其 `request(funName,...)` 原先第一行要求 `activityRef.get()` 非空，否则直接 return。注入脚本的 `run/ajaxAwait/connectAwait/getAwait/headAwait/postAwait/webViewAwait/...` 都通过该 request 回调 Promise，因而规则 WebView 内异步桥接永远不回调，最终表现为规则 JS 超时。
- 修复：request 执行上下文优先使用 BackstageWebView 传入的活动 navigation Job；有 Activity 的常规宿主才回退到 lifecycleScope。请求在 IO dispatcher 执行，保留 CancellationException，完成/失败后通过 WebView.post 回到 UI 线程执行 JS bridge callback；宿主导航 Job 取消或 WebView 被替换后不再向旧页面回调。
- 回归源码：更新 WebJsExtensionsContractTest，覆盖 Activity-null 路径、navigation Job 绑定、取消保留、UI-thread post 回调，以及 BackstageWebView 实际传递 navigationContext。
- 边界：修复只闭合已存在的 isRule WebJsExtensions 异步请求生命周期；不启用 nested java.ajax 的 URL-option js/bodyJs，不更改六个 PoC-3 gate 状态，不扩展浏览器/验证码交互 UI。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI；未构建 APK、未访问服务器、未修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 289｜第三阶段 — 将嵌套 Rhino 上下文测试接入真实 source mutex 路径

- 日期：2026-12-21；基于 main `257dbd2415c158e43fd05dd942b01e0be5a81023`。
- 现有 `RhinoNestedEvaluationContextTest` 覆盖 Rhino 内核同线程/同 Context/lexical gate，但没有经过 `RhinoSourceScriptRuntime.evaluate()` 持有的 per-source Mutex。新增 runtime 集成测试，通过 `sourceAjaxHostCall` 的实际 nested-evaluator seam 执行 URL/body 阶段。
- 测试断言：嵌套执行保持同一 Rhino Context 与线程；child scope 可读取 response/baseUrl/source/java，但 caller lexical 与 child var 不泄漏；`onSourceEvaluationLockRequested` 仅触发一次；2 秒边界内完成，证明没有再次获取同一 source Mutex。
- 同步六项 PoC-3 gate 的 Gate 1 源码映射和证明条件。测试/编译未执行；不触发 CI、不构建 APK、不访问服务器。

## 第三类专属编号 290｜第三阶段 — 接通验证码 UI 宿主与 Activity 生命周期注册

- 日期：2026-12-21；基于 main `87dc9064a1b339a28602baf3807d706c49e391c8`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 调用链核对：`SourceVerificationHelp.waitForVerification(useBrowser=false)` 已有按 attempt key 关联的等待/清理状态，`VerificationCodeActivity` 与 `VerificationCodeDialog` 也已迁移并会回写该 key；缺口是 `SourceVerificationUiHostRegistry` 从未安装 host，导致 `getVerificationCode()` 即使有完整 Activity/Dialog 也无法启动。
- 修复：BaseActivity 在 onResume 注册 Activity-owned host，在 onPause 按实例清理；host 将 imageUrl、source key/name/type 与 attempt key 传给现有 VerificationCodeActivity，并同步等待主线程 dispatch 结果以保留启动异常。openBrowser 仍显式 fail-closed，不伪装成验证码 UI 或外部浏览器。
- 回归源码：新增 BaseActivity host 生命周期与 Intent 参数契约测试；覆盖 Activity active/inactive 注册边界、验证码 attempt key 透传和 browser 未连接时的明确失败。
- 边界：只闭合 getVerificationCode 图片验证码 UI 路径；不宣称 startBrowser/startBrowserAwait、BottomWebViewDialog 或交互式浏览器已完成。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI；未构建 APK、未访问服务器、未修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 291｜第三阶段 — 对齐 AnalyzeUrl 的非 2xx 响应语义

- 日期：2026-12-21；基于 main `83837cac3b368981f698eb373daafaef494e7ceb`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- pinned `AnalyzeUrl.getStrResponseAwait()` 对 HTTP 4xx/5xx 仍返回真实 Response/StrResponse；只有 DNS、连接、TLS、超时等 transport 异常才抛出。此前 `LegadoJavaAjaxRequestAdapter.executeTransport()` 把所有非 2xx 都错误转成 `RhinoHostFailure(NETWORK)`，会丢失错误页正文并阻断 bodyJs。
- 修复：移除非 2xx 状态到 NETWORK host failure 的错误映射；保留 response status/message/body，bodyJs 在 503 响应后仍按一次 transport 正常执行。
- 回归源码：新增 HTTP 503 + bodyJs 测试，断言真实状态、状态文本、原始正文和处理后的正文；传输异常测试保持原样。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 292｜第三阶段 — 接通书源验证的真实浏览器 Activity

- 日期：2026-12-21；基于 main `ea2aab291a8805740880bfdd64d9d9ad20dc92ed`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 现状差异：验证码 Activity 已接入 attempt-key 生命周期，但 `SourceVerificationUiHost.openBrowser()` 仍 fail-closed；pinned 上游使用 `WebViewActivity + WebViewModel`，负责加载 URL/HTML、源请求头、WebJsExtensions、CookieStore、保存验证结果及 refetch/DOM 两种回传方式。
- 修复：迁移 pinned `WebViewActivity`、`WebViewModel`、Activity 布局、菜单和刷新图标；注册 Manifest；BaseActivity host 在 UI 线程启动 WebViewActivity，并传递 URL/title/source key/name/type/saveResult/refetchAfterSuccess/html/verificationResultKey。Activity attach/finish 与 Model.setResult 继续使用 SourceVerificationHelp 现有 attempt-key 状态机。
- 回归源码：更新 host intent 契约测试，新增 Activity attach/checkResult、Model 双回传路径及 Manifest 注册检查。
- 边界：此项接通书源验证浏览器 Activity；独立 `BottomWebViewDialog` / 通用 rule `webView()` UI 不在本次声称范围内。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 293｜第三阶段 — 恢复通用 BottomWebViewDialog 实际 UI 调用链

- 日期：2026-12-21；基于 main `3604d8fd3ecc80c894242caa2e49abda7d48afe7`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 差异根因：`JsExtensions.showBrowser()` 与 `SourceLoginJsExtensions` 已调用 `BottomWebViewDialog`，但本地缺失该类，导致通用规则浏览器/登录弹窗调用链没有真实 UI owner；原有 `dialog_web_view.xml` 已存在。
- 修复：迁移 pinned `BottomWebViewDialog`，恢复 BottomSheet、PooledWebView acquire/release、WebJsExtensions bridge、preload JS、动态 HTML、文件选择/下载/图片保存、登录自定义按钮与 dialog 去重/生命周期；补齐 `ThemeOverlay.Legado.BottomWebViewDialog` 样式。
- 回归源码：迁移 `BottomWebViewDialogLifecycleContractTest` 与 `BrowserDialogRequestTest`，覆盖 dialog show/lifecycle、池化 WebView 释放、重复请求身份与行为。
- 这与编号 292 的 source-verification `WebViewActivity` 是两个独立 UI owner：前者用于通用浏览器/登录弹窗，后者用于书源验证流程。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 294｜第三阶段 — 接通 Rhino Java 浏览器/验证码宿主能力

- 日期：2026-12-21；基于 main `9841c315ee9b8f6c17b9c5013edf970b667c0d8e`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 差异根因：`RhinoSafeSourceJavaExtensions` 的 `startBrowser/startBrowserAwait/getVerificationCode/showBrowser` 虽已暴露 API，但生产 `RhinoSourceHostCapabilities` 仍 fail-closed；且旧宿主调用没有把 source identity、source JSON 与导航 CoroutineContext 传入。
- 修复：新增 source-aware host overload 并从 Java bridge 透传 sourceKey/sourceRawJson/navigationContext；生产宿主接入 `SourceVerificationHelp`，分别走 WebViewActivity、验证码 Activity、Refetch AnalyzeUrl；`showBrowser` 走 BaseActivity 的 BottomWebViewDialog。同步恢复 `getReadBookConfig/getReadBookConfigMap/getThemeConfig/getThemeConfigMap` 的真实配置投影。
- 回归源码：新增 source-aware Java UI 参数透传测试；更新 Activity host 契约，确保 BottomWebViewDialog 由 UI 线程启动。
- 未迁移项：`java.openVideoPlayer` 仍缺真实视频播放器 UI owner，不能把当前 fail-closed 误报成可用；下一项差异为上游视频播放页面/播放器服务及其 source context 调用链。
- 测试/编译未执行；不触发 CI、不构建 APK、不访问服务器，不修改 workflow、原始 APK 或原始数据。

## 第三类专属编号 295｜第三阶段 — 生产 java.ajax 嵌套 URL 模板与 js/bodyJs 接通

- 日期：2026-12-21；基于 main f935aa118a7c441829f787f715557000ea6570d3；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 真实缺口：RhinoSourceScriptRuntime 已预留 sourceAjaxHostCall，并有同一活动 Rhino scope 的 nested evaluator 与 suspend transport bridge；但 BadcatSourceHttpGatewayFactory 未注入该回调，导致生产 java.ajax 对 URL-option js/bodyJs 仍走 fail-closed adapter。
- 修复：新增 createLegadoJavaAjaxHostCall 并由生产 factory 注入；先用 LegadoEmbeddedUrlTemplate(analyzeUrlMode=true) 在当前 Rhino scope 展开嵌套 {{...}}，再执行 URL-option js（请求前）、一次受限/限速 HTTP transport、bodyJs（响应后）。嵌套脚本通过当前 evaluation 的 evaluateNested，不重新获取 source Mutex；仅网络段经 RhinoSyncHttpBridge 跨 suspend transport。
- 回归源码：新增真实 factory 端到端用例，覆盖 java.ajax 内嵌套模板 + URL js + bodyJs 的顺序和最终 URL；更新直接 adapter 的 HTTP 非 2xx 语义测试，遵循 pinned AnalyzeUrl 的 StrResponse body 返回行为。
- 安全边界：直接构造、未提供 nested host evaluator 的 adapter 仍对 js/bodyJs fail-closed；java.ajax 的 webView、dnsIp、resolveIp、binary type 等未支持选项仍不伪装完成。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI；未构建 APK、未访问服务器、未修改 workflow、原始 APK 或原始数据。

### 第三类专属编号 296｜第三阶段 — 接通 source-aware Media3 视频播放 UI owner（SOURCE + REGRESSIONS ADDED; NOT RUN）

- 日期：2026-12-21；基于 main `e917a9248ce173a930be8e895432e203f5d85136`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `JsExtensions.openVideoPlayer()` → `SourceHelp.openVideoPlayer()` 在本地仍抛出 UI host 未安装；自定义 `RhinoSourceHostCapabilities` 也未实现 source-aware 播放宿主。已有 Media3 ExoPlayerHelper 和 SharedTransportHttpDataSource，但没有 PlayerView/UI owner。
- 修复：新增 `SourceVideoPlayerActivity` + `SourceVideoPlayerRequest`，使用已有 `ExoPlayerHelper.createHttpExoPlayer()` 和 `createMediaItem()`，所有视频请求继续走已安装的共享 SourceRequestClient；源动态 headers/login headers 与 CookieStore cookie 在启动前合并并传入媒体请求。Activity 生命周期释放播放器；`isFloat` 使用 Android PiP（API 26+）作为浮动播放适配。
- 调用链：`SourceHelp.openVideoPlayer` 实际启动 Activity；`SourceNavigationBoundBaseSource.openVideoPlayer` 在原导航 CoroutineContext 下调用 SourceHelp；`RhinoSafeSourceJavaExtensions` 的 fallback host 通过 source key/raw JSON/navigation context 还原真实 BaseSource 后复用同一 SourceHelp 播放入口。Manifest 与 `media3-ui:1.10.1` 已接入。
- 回归：新增 `SourceVideoPlayerRequestTest` 覆盖 source identity、headers、CookieStore 合并、PiP 标志和输入 map 不变性。此实现闭合单 URL 播放 UI/共享传输入口；完整 pinned `VideoPlayService` overlay、播放列表/选集、进度持久化、媒体通知/MediaSession 与 GSY 特效尚未迁移，不得宣称与上游视频系统完全等价。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/模拟器/CI；未构建 APK、未访问服务器、未修改 workflow、原始 APK 或原始数据。

### 第三类专属编号 297｜第三阶段 — 闭合 BaseSource.ajax 实际入口、双 composition root 与 callTimeout

**状态更正（记录 300）：** 本记录实现的是可选 nested host seam；由于 PoC-3 六项门禁尚未获得实际通过证据，生产 composition roots 不安装 sourceAjaxHostCall。只有显式 opt-in 测试 runtime 会经过该 seam；生产默认路径继续 fail-closed。


- 日期：2026-12-21；基于 main `e15994317b816a0c4e1c479ad9dfb6c272c234d0`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 纠正 295 的剩余接线缺口：`BadcatSourceHttpGatewayFactory` 默认 runtime 已注入 `createLegadoJavaAjaxHostCall`，但 App 实际使用的 `BadcatReadingEngineFactory` 会预先注入 runtime，导致 gateway factory 跳过默认 runtime 构造；App composition root 此前仍未安装 nested callback。
- 统一 `SourceAjaxHostCall` 六参数契约，新增 `callTimeoutMillis`，由 `createLegadoJavaAjaxHostCall` 透传到 `LegadoJavaAjaxRequestAdapter.prepare` 和 `SourceRequestFactory`。两套生产 composition root 现在都注入同一 callback；`SourceNavigationBoundBaseSource` 把 callback 接到真实 `BaseSource.ajax()` / `JsExtensions.ajax()`，无 callback 时仍 fail-closed。
- 回归：真实 factory nested URL/js/bodyJs 测试改为显式 `java.ajax(..., 1234)` 并断言 `SourceHttpRequest.callTimeoutMillis == 1234`；新增双 composition root 注入契约测试。SourceHelp 视频 header 解析也统一在保留的 source navigation CoroutineContext 下执行。
- 状态：SOURCE + REGRESSIONS ADDED; NOT RUN。Gradle/JUnit/编译/模拟器/CI 未运行；未构建 APK、未访问服务器、未修改 workflow、原始 APK 或原始数据。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED。

### 第三类专属编号 298｜第三阶段 — 补齐视频播放列表、进度恢复与系统媒体控制

- 日期：2026-12-21；基于 main `9fc72d2471246c3d86bce096283537dd78e0710b`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 在 296 的共享 Media3 播放入口上继续闭环：JSON URL 列表通过 `ExoPlayerHelper.getMediaSource` 生成 concatenated MediaSource，并将同一 source headers 应用于每个 playlist item；单 URL 仍使用带 headers 的 MediaItem。
- 新增按 sourceKey+URL SHA-256 隔离的播放位置保存/恢复（window index + position），播放结束清理进度；Activity stop/destroy 持久化并释放 player。
- 接入 `MediaSessionCompat`，同步 playback state/metadata，支持系统播放、暂停、seek、上一项/下一项控制；PiP 浮动模式保持。
- 仍未迁移 pinned `VideoPlayService` 的系统 overlay/前台通知、完整选集/播放规则/进度模型与 GSY 手势/特效；当前是 Media3 playlist + PiP + MediaSessionCompat 适配，不声称完整上游 UI 等价。测试/编译/设备/CI 未运行。

### 第三类专属编号 299｜第三阶段 — 修复视频播放列表绕过媒体 URL/header resolver 的调用链

- 日期：2026-12-21；基于 main `eacd6abceaeecd64c05496670deb3d11081d609d`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：新接入的 JSON playlist 通过 `ExoPlayerHelper.getMediaSource` 创建 `MediaItem` 时，虽然编码了 source headers，但原方法仍使用裸 `DefaultDataSource.Factory(sharedNetworkDataSourceFactory())`，没有经过 `resolveDataSpec`，导致 playlist URL 的 header payload 不会被解包，source Referer/User-Agent/Cookie 等会丢失或变成错误 URI。
- 修复：playlist 现在与单 URL 使用同一 `resolvingDataSourceFactory(context.applicationContext)`，统一经过 cache、`ResolvingDataSource`、header JSON 解包及共享 `SourceRequestClient`；每个 playlist item 使用 `createMediaItem(uri, headers)`。
- 回归：新增 `ExoPlayerHelperTest.playlistMediaSourceUsesTheSameHeaderResolvingTransportAsSingleItems`，锁定 playlist data source resolver 与 per-item header payload 两个真实调用点；既有 `resolveDataSpec` 测试覆盖 URL/header 解包与 DataSpec 元数据保留。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/模拟器/CI；未构建 APK、未访问服务器、未修改 workflow、原始 APK 或原始数据。

### 第三类专属编号 300｜第三阶段 — 恢复 nested AJAX 的 PoC-3 生产启用门禁并统一双根 request adapter

- 日期：2026-12-21；基于 main 67d565785c5aa171c96bc9efd45019fd11392f49。
- 撤回未经六项 PoC-3 验证的生产 callback 注入；BadcatSourceHttpGatewayFactory 与 BadcatReadingEngineFactory 默认保持 sourceAjaxHostCall=null，实际 BaseSource callback 仅在显式 opt-in runtime 下可用。
- nested URL-js/bodyJs 集成回归显式 opt-in；另加默认生产 runtime fail-closed/no-network 回归。两生产根统一通过 createLegadoJavaAjaxRequestAdapter 创建同一 adapter；新增双根 fail-closed contract test。
- PoC-3 六项门禁未执行/未通过，生产能力不得启用。未运行 Gradle/JUnit/编译/CI、未构建 APK、未访问服务器。

### 第三类专属编号 301｜第三阶段 — 固定双 composition root request adapter parity

- 日期：2026-12-21；基于 main 30a874d645dc6af9e414654aa48123b43e355c64；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 将 BadcatSourceHttpGatewayFactory 与 BadcatReadingEngineFactory 的 java.ajax adapter 创建统一到 createLegadoJavaAjaxRequestAdapter；两者分别使用原始 SourceRequestClient 与 SourceLoginSessionRequestClient 包装客户端，但 request preparation 共用同一实现和 limiter policy。
- 新增 SourceRequestPolicyCompositionParityTest，以两个不同 transport client wrapper 对同一 BookSource/URL option/显式 callTimeout 构造请求，断言完整 SourceHttpRequest 相等，并逐项锁定 callTimeout、read timeout、redirect、retry、body 与 header。
- 本记录不启用 production nested URL-js/bodyJs host callback；两根默认 sourceAjaxHostCall 仍为 null，待 PoC-3 六项门禁验证通过后另行授权启用。测试未运行。

### 第三类专属编号 302｜第三阶段 — 接通生命周期验证浏览器与验证码 UI host

- 日期：2026-12-21；基于 main 8a0ed58330bd9d7cd2f0fe2d4b49b114c109b13f；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 根因：SourceVerificationHelp 已有 verification-flight、attempt、cancel 与 browser/captcha 抽象，但 SourceVerificationUiHostRegistry 没有任何 Application Activity lifecycle installer，真实 BaseSource.startBrowser/startBrowserAwait/getVerificationCode/showBrowser 因无 host 而失败。
- 修复：新增 Application.ActivityLifecycleCallbacks，在任一 Activity resumed 时安装 ActivitySourceVerificationUiHost，paused/destroyed 时按实例安全清除；新增 SourceVerificationActivity 承载 WebView、动态 source headers、CookieStore→WebView cookie、WebView→CookieStore cookie 同步、preload JS/config、验证码图片与用户提交/取消。
- 生命周期修复：cancelVerificationAttempt 现在写入空结果并 unpark waiter，再关闭 UI；waitForVerification 能及时退出并在 finally 清理 attempt，不再等待五分钟超时。
- 回归：新增 registry replacement/clear 与 cancellation-unpark 测试；既有 VerificationFlightRegistry concurrency/abandon/failure tests 保留。测试/编译/API28/35/真实验证码源 E2E 未运行。
- 状态：SOURCE + REGRESSIONS ADDED; NOT RUN。未运行 Gradle/JUnit/模拟器/CI；未构建 APK、未访问服务器或真实书源。

### 第三类专属编号 303｜第三阶段 — 闭合 java.ajax webJs fail-closed 与 dnsIp/type 真实请求投影

**状态更正（记录 304）：** webJs 现在仅在 webView=true 且存在 source-bound BackstageWebView host 时支持；webJs 单独使用仍 fail-closed。生产 roots 仍不启用 callback。


- 日期：2026-12-21；基于 main e7de68ad77a6ca03d1a7f8b3cf901109f6b8ef01；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 发现 adapter 虽然把 LegadoResolvedUrl 交给 SourceRequestFactory，但没有显式拒绝 webJs，存在静默忽略 WebView JS 的兼容性风险。现在 nonblank webJs 在请求构造/网络前返回 UNSUPPORTED_RULE；webView 仍由 SourceRequestFactory 的真实 WebView-host guard fail-closed。
- 确认 dnsIp/resolveIp alias 与 binary type 已通过 LegadoUrlResolver→SourceRequestFactory→SourceHttpRequest/共享 transport 实际投影，不再错误登记为 unsupported。IPv4-mapped IPv6 dnsIp 仍按 exclusions register 保持用户明确延期，不扩展支持。
- 新增 webJs no-network、dnsIp/resolveIp 透传、binary type HEAD→GET 规范化回归。测试/编译/CI/设备未运行。

### 第三类专属编号 304｜第三阶段 — 防止 Application lifecycle host 覆盖 BaseActivity 的 pinned verification host

- 日期：2026-12-21；基于 main `c7fc99868071f7011c1bc05fb408843ac34099f3`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：BaseActivity 在自身 onResume/onPause 已安装并清理完整的 ActivitySourceVerificationUiHost；Application.ActivityLifecycleCallbacks 的 onActivityResumed 随后又安装了另一套 host，覆盖 pinned browser/captcha/dialog owner。302 的 SourceVerificationActivity 也不应保留为第二套手工输入 UI。
- 修复：Application lifecycle callback 对 BaseActivity 明确跳过；仅为非 BaseActivity 的 AppCompatActivity 安装同一 ActivitySourceVerificationUiHost。BaseActivity 继续独占自己的注册/清理；registry 的实例身份清理保持不变。删除重复 SourceVerificationActivity 及 Manifest 声明。
- 回归：新增 lifecycle contract，锁定 BaseActivity skip、非 BaseActivity AppCompatActivity 使用 pinned host，以及重复 Activity 不再注册；原有 BaseActivity host 参数透传与 WebViewModel refetch/DOM result 测试保留。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/模拟器/CI；未构建 APK、未访问服务器或真实书源，未修改 workflow、原始 APK 或原始数据。

### 第三类专属编号 305｜第三阶段 — 接通 SourceHelp 的 RSS BaseSource 服务回调与 Room 生命周期

- 日期：2026-12-21；基于 main `c8cce57604471c1c554e3e9fcfc24297c3f4fb41`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：当前 SourceHelp 的 getSource(key,type)、deleteSource、enableSource、insertRssSource、deleteRssSource(s) 对 RSS 全部抛 UnsupportedOperationException；但应用已有唯一 Room owner 的 RssSourceDao/RssArticleDao 和 appDb facade，RSS 源及文章数据已存在。
- 修复：getSource(key) 在 BookSource 查找后回退现有 RSS DAO；类型化 lookup 直接按 SourceType 分流。RSS 插入复用 18+ 过滤并写入现有 DAO；启用/删除走 DAO；删除源与其文章在同一 Room transaction 中级联，并按 RssSource identity 清理 shared JS scope、清除 source variables。所有同步 DAO 访问统一切到 Dispatchers.IO；不创建第二套 RSS catalog/store。
- 回归：新增真实 SourceHelp DAO call-site contract；对删除事务的去重、源/文章原子删除、异常后状态失效和空输入 no-op 增加可执行单元测试源码。
- 状态：SOURCE + REGRESSIONS ADDED; NOT RUN。未运行 Gradle/JUnit/编译/模拟器/CI；未构建 APK、未访问服务器或真实书源，未修改 workflow、原始 APK 或原始数据。

### 第三类专属编号 306｜第三阶段 — 修正 RSS 删除回归调用作用域并清理验证宿主生命周期陈旧引用

- 日期：2026-12-21；基于 main `fbbe6ba9585ad0203c9f5e228f04da53fbb97220`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 修复：RSS 删除事务 helper 保持为 SourceHelp 的 internal 成员，单元测试显式通过 SourceHelp 调用；CacheManager 清理回调改用显式 lambda，避免对象 callable-reference 解析差异。验证 UI lifecycle 移除已删除 SourceVerificationActivity 的陈旧注释和无用 Intent import，并增加无残留引用断言。
- 状态：SOURCE + REGRESSION CORRECTION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/模拟器/CI；不宣称通过。

### 第三类专属编号 307｜第三阶段 — 接通 java.ajaxAll/ajaxTestAll 的 source-bound nested batch host 并保留 pinned host 生命周期

- 日期：2026-12-21；起始 main HEAD：`4c25e7d32fcda254da4a62f3d147a9279284cacc`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：Rhino runtime 已创建 `SourceNestedAjaxBatchRequest` 并挂到 `SourceNavigationBoundBaseSource`，但实际 Java helper `RhinoSafeSourceJavaExtensions.ajaxAll/ajaxTestAll` 仍直接走简化 HTTP 回调，绕过 AnalyzeUrl URL option、nested js/bodyJs、skipRateLimit、test-mode 和 timeout 语义；同时 `getPinnedSourceForRuntime()` 返回的带 host wrapper 未写回 `activePinnedSourceBinding`，后续 navigation context / BookSource raw snapshot 更新又会重建无 host 的 wrapper，导致 Java helper 无法取得已安装的 batch host。
- 修复：扩展 `SourceNestedAjaxHost` 的 batch capability 与显式 dispatch；`RhinoSafeSourceJavaExtensions` 在 source-bound batch host 存在时，将 `ajaxAll` / `ajaxTestAll` 的 URL、skipRateLimit、timeout、isTest 交给同一 nested host，未安装 opt-in host 时保留既有 fallback，不绕过生产 gate。 `RhinoSourceLoginExtensions` 现在持有 runtime Jsoup/single-AJAX/batch-AJAX callbacks，并在 source model 或 navigation context 更新时重建完整绑定；`getPinnedSourceForRuntime` 同步更新 active pinned binding，确保 `java.getSource()` 与 Rhino `source` 指向同一 source-bound host。
- 并发/线程边界：批次 worker 只负责请求准备与 HTTP transport；URL-option js/bodyJs 通过 pending-script queue 回送到发起 Java helper 的 Rhino caller thread，并保留同一个 active Context。批次仍按 pinned threadCount 并发 transport；runBlocking 显式移除 source navigation context 的 ContinuationInterceptor，避免把 Rhino owner loop 派发到另一个 IO 线程。
- 回归源码：新增端到端桥接测试，验证 Java helper 的 ajaxAll/ajaxTestAll 使用真实 pinned batch host、保留结果顺序与 source identity、传递 skipRateLimit 和 test timeout，并在 navigation context 与 raw-JSON model 更新后仍保留 host callback；SourceNavigationBridge 测试显式锁定 batch-host capability。
- 边界：仅接通已有 opt-in host 的真实 Java batch 调用链；production `sourceAjaxHostCall` 默认仍关闭，PoC-3 六项门禁没有因此被标记通过，也没有启用 nested URL-js/bodyJs/WebView。未执行本地 Gradle/JUnit/编译/模拟器或 PoC-3 验收，未构建 APK，未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。
- CI 事故说明：早期分文件 Contents 提交意外触发了 13 个 push workflow runs（9 个 Legado Stage 1、4 个 Android debug）；其中 3 个 completed failure（`50687480269`、`50687628395`、`50687749383`），10 个 completed cancelled。未手动取消这些 runs；未检查失败日志，也不将它们视为授权验证或通过证据。后续带 `[skip ci]` 的原子提交未触发 workflow。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。

### 第三类专属编号 308｜第三阶段 — 恢复 java.openUrl 的 pinned legado/yuedu 在线导入分发

- 日期：2026-12-21；基于 main `63b6ee9696cfcc1aaacf2c5b432cfcc07c7a1142`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `JsExtensions.openUrl` 对 `legado://` / `yuedu://` URI 直接启动 `OnLineImportActivity` 并传递 data URI；当前 host 却把所有链接统一送入外部 URL 确认页，导致书源脚本通过 openUrl 触发 RSS、主题、书架、朗读配置等其他在线导入类型时无法进入既有导入分发器。
- 修复：`SourceExternalUrlPolicy.isPinnedOnlineImportUri` 精确复现上游大小写敏感的 startsWith 规则；真实 `SharedPreferencesRhinoSourceHostCapabilities.openUrl` 对这两类 URI 直接启动现有 `OnLineImportActivity` 并设置原始 Uri data；其他 URI 仍走 `SourceOpenUrlConfirmActivity`，保留外部链接确认边界及 MIME type。
- 调用链回归：新增策略测试覆盖 legado/yuedu、大小写和外部 URL；新增 host→OnLineImportActivity→intent.data/src/path 的 source contract，确保不是仅增加未接线 helper。既有 importer 已处理 bookSource、replaceRule、rssSource、theme、bookshelf、readConfig 等真实路径。
- 范围边界：第三类第 3 项仅负责 Rhino Java helper 的 openUrl ABI/路由；视频 overlay/GSY/选集等播放器规则属于第五类 PPRule，不得作为第三类第 3 项阻塞或重复计数。当前 source-aware Media3/PiP host 已保留。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/模拟器；未构建 APK、未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。


### 第三类专属编号 309｜第三阶段 — 补齐 java.openUrl 来源上下文与书源管理生命周期

- 日期：2026-12-21；基于 main `f53d4bccd3f13ef693cace0eb383e5ef5d2cc278`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `JsExtensions.openUrl` 不仅传递 URL/MIME，还将 sourceOrigin、sourceName、sourceType 交给 OpenUrlConfirmActivity，使确认页可显示来源并执行禁用/删除来源；本地 Java host 原先丢失了 source context，确认页也没有接入 SourceHelp 的来源管理动作。
- 修复：`RhinoSafeSourceJavaExtensions.openUrl` 现在把 source ID、raw JSON、navigation context、URL/MIME 一起传给 source-aware host overload；真实 host 从同一 pinned BookSource 恢复 name/type 并传入确认 Activity。确认页兼容本地与 pinned extra key，显示来源名称，并通过既有 `SourceHelp.enableSource/deleteSource` 执行禁用/删除；数据库操作放到后台线程，结果回到 UI 线程反馈。
- URI 边界修正：只有精确小写 `legado://` / `yuedu://` 前缀走在线导入入口；大小写不同的 scheme 按 pinned startsWith 语义进入普通外部链接确认，不再错误拒绝或误识别为在线导入。外部链接继续透传 MIME type。
- 回归：新增 Rhino bridge source identity/context forwarding 测试；扩展 host→confirm Activity→SourceHelp 管理动作契约；策略测试锁定大小写与导入/外链分支。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/模拟器；未构建 APK、未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。


### 第三类专属编号 310｜第三阶段 — 修正 java.cacheContent 对活动 BatchContentContext 的真实委派

- 日期：2026-12-21；基于 main `88f0c4fe22056f49ac66737fb5b06a2bf8863d1f`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `JsExtensions.cacheContent` 在取到当前 BatchContentContext 后直接调用 `saveContent`；本地 bridge 虽然已取得同一个 typed context，却丢弃它并转调 `RhinoSourceHostCapabilities.cacheContent`。生产 host 没有该 override，因此即使未来正确提供 batch context，调用仍会落入默认 UnsupportedOperationException。
- 修复：`RhinoSafeSourceJavaExtensions.cacheContent` 现在解包 Rhino Wrapper 后直接调用活动 `BatchContentContext.saveContent`；移除无上游依据且无生产 owner 的 host capability 假接口。非批量流程仍在缺少 context 时 fail-closed。
- 回归：更新 Rhino runtime 测试，不再用 fake host 的 cacheContent 假成功；测试现在提供真实 typed BatchContentContext 并断言调用进入章节身份解析/保存逻辑，同时保留 refreshExplore 回调断言。
- 阶段边界：实际批量 owner 将 BatchContentContext 注入当前 Rhino runtime 的完整调用链仍属于第三类第 5 项；本记录只修正第 3 项 Java helper 在 context 已存在时的委派语义，不宣称批量正文持久化端到端完成。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/模拟器；未构建 APK、未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。


### 第三类专属编号 311｜第三阶段 — 收紧 URL 确认页导出边界，防止伪造书源管理操作

- 日期：2026-12-21；基于 main `a646748146215bd87b0f2aab82e4ce7f4792893a`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 风险：`SourceOpenUrlConfirmActivity` 原本 exported=true 且注册 legado/yuedu VIEW filter；加入 sourceOrigin/sourceType 后，外部应用可显式构造 Intent extras，伪造来源身份并触发禁用/删除来源动作。该 filter 又与正确的 `OnLineImportActivity` 重复。
- 修复：确认页改为 exported=false 并移除重复 VIEW filter；书源脚本由 app 内部 source host 显式启动确认页。公开 legado/yuedu deep link 统一由已有 `OnLineImportActivity` 处理，与 pinned 在线导入分发一致。外部应用不能再伪造 source management extras 进入确认页。
- 回归：扩展 URL host contract，断言确认页不可导出且无重复 filter，同时在线导入 Activity 仍保留 deep-link 声明。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/Manifest merge/编译/CI/模拟器；未构建 APK、未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。


### 第三类专属编号 312｜第三阶段 — 将书源删除接入所有活动 Rhino runtime 的状态清理

- 日期：2026-12-21；基于 main `f7fd1b9e26eacde68bbae12fe97784c603a05563`；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`RhinoSourceScriptRuntime.clearSourceState(sourceId)` 已清理 source-scoped Java/source/cache bridges、键值、文件缓存和登录会话，但全仓没有生产调用点；`SourceHelp.deleteBookSourceKeys` 只清理 SharedJsScope 与 AppCacheManager，长生命周期 runtime 仍可能保留已删除书源的内存桥接及持久状态。
- 修复：新增弱引用 `RhinoSourceRuntimeRegistry`，每个 runtime 初始化时登记；书源删除路径在删除后遍历所有存活 runtime，逐个执行既有 `clearSourceState`。清理错误聚合后回报，同时保证继续清理其他 source key 和 AppCacheManager 变量，不因单个清理失败跳过剩余项。
- 调用链回归：新增跨 runtime 实例的持久变量写入/读取/删除测试，以及 SourceHelp.deleteBookSourceKeys 到 registry 的真实调用点契约。弱引用避免 registry 延长 runtime 生命周期；RSS 删除仍使用其独立 RssSource 清理路径。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/模拟器；未构建 APK、未访问服务器/真实书源，未修改 workflow、原始 APK 或原始数据。

## 313–363｜第三阶段后续源码闭环登记同步

以下条目从总项目完成清单逐条同步，保持原编号与状态，不代表测试已执行或 PoC-3 已批准。

### 第三类专属编号 313｜第三阶段 — 修正 Java Helper ABI 冻结清单中的 BaseSource 与批量上下文返回类型

### 第三类专属编号 314｜第三阶段 — 将书源目录删除入口接入统一 Rhino 状态失效链

### 第三类专属编号 315｜第三阶段 — 确保无活动 Rhino runtime 时也清除持久登录会话

### 第三类专属编号 316｜第三阶段 — 无活动 runtime 时清除持久化 JS 键值状态

### 第三类专属编号 317｜第三阶段 — 校正 Rhino 浏览器/验证/字体宿主的过期阻塞说明

### 第三类专属编号 318｜第三阶段 — 嵌套 AnalyzeUrl 脚本绑定完整 Java helper

### 第三类专属编号 319｜第三阶段 — 嵌套 AnalyzeUrl 默认绑定与递归 helper scope parity

### 第三类专属编号 320｜第三阶段 — 嵌套 AnalyzeUrl URL-option JS 与 bodyJs 的解析后 baseUrl 传递

### 第三类专属编号 321｜第三阶段 — 嵌套 AnalyzeUrl 递归 java.ajax 继承当前请求 baseUrl

### 第三类专属编号 322｜第三阶段 — 带 callTimeout 的递归 java.ajax 保留嵌套请求上下文

### 第三类专属编号 323｜第三阶段 — 按 pinned AnalyzeUrl 契约校正递归 java.ajax 的 baseUrl 归属

### 第三类专属编号 324｜第三阶段 — 修复 java.ajax 超时请求与 source-bound BaseSource 上下文丢失

### 第三类专属编号 325｜第三阶段 — 修正纯 JS 书源根作用域的 source/sourceApi 身份

### 第三类专属编号 326｜第三阶段 — 真实 BaseSource / BookSource / JsExtensions 依赖闭合复核与身份回归

### 第三类专属编号 327｜第三阶段 — 修复导航绑定 BaseSource 的 Kotlin 委托接收者丢失

### 第三类专属编号 328｜第三阶段 — 补齐 BaseSource 委托 receiver 审计发现的归档/字体请求入口

### 第三类专属编号 329｜第三阶段 — 校正文件/归档能力清单并补强 CookieStore 生命周期回归

### 第三类专属编号 330｜第三阶段 — 为 Legado 归档读取与解压补齐宿主资源配额

### 第三类专属编号 331｜第三阶段 — 修复验证取消与 Activity UI 迟到绑定竞态

### 第三类专属编号 332｜第三阶段 — 原子化验证取消与 UI 关闭回调交接

### 第三类专属编号 333｜第三阶段 — 退役 Rhino 求值结束后残留的 BaseSource 导航与扩展回调

### 第三类专属编号 334｜第三阶段 — 归档首次失败后的部分输出清理

### 第三类专属编号 335｜第三阶段 — 修复纯 JS JsSourceEngine 根作用域 source 身份被导航代理覆盖

### 第三类专属编号 336｜第三阶段 — CookieStore WebView cookie origin 遵循固定上游 URL 解析

### 第三类专属编号 337｜第三阶段 — CookieStore 域名键遵循固定上游 @js: URL 解析

### 第三类专属编号 338｜第三阶段 — 修复单书源登录清理误操作全局 CookieStore

### 第三类专属编号 339｜第三阶段 — 按固定上游 removeLoginHeader 清理共享域名 Cookie

### 第三类专属编号 340｜第三阶段 — 保留 Rhino 包装链中的宿主能力不支持错误类型

### 第三类专属编号 341｜第三阶段 — 规则解析失败与请求错误码不再被静默降级

### 第三类专属编号 342｜第三阶段 — Cookie 与 BaseSource 宿主缺失 fail-closed、connect 头部解析遵循上游

### 第三类专属编号 343｜第三阶段 — AnalyzeRule/AnalyzeUrl 内容、列表、URL 与链式 API 对齐

### 第三类专属编号 344｜第三阶段 — HTTP Response 双门面与工具兼容向量回归补齐

### 第三类专属编号 345｜第三阶段 — JsExtensions.getTag nullable 语义对齐

### 第三类专属编号 346｜第三阶段 — Response 回归保留与测试构造器静态修正

### 第三类专属编号 347｜第三阶段 — ajaxAll 批量调度改为有界 in-flight 窗口

### 第三类专属编号 348｜第三阶段 — Rhino Jsoup HTTP 错误状态与上游默认行为对齐

### 第三类专属编号 349｜第三阶段 — 对齐 AnalyzeRule.getStringList(isUrl) URL 解析语义

### 第三类专属编号 350｜第三阶段 — Jsoup 请求默认头与显式覆盖语义统一

### 第三类专属编号 351｜第三阶段 — setRedirectUrl 解析失败时保留上一次有效地址

### 第三类专属编号 352｜第三阶段 — SharedPreferences 登录会话持久化与源隔离回归补齐

### 第三类专属编号 353｜第三阶段 — 保留普通 WebView 导航 Job 的 BaseSource 上下文

### 第三类专属编号 354｜第三阶段 — CookieStore 到 Android CookieManager 的 WebView 导出回归

### 第三类专属编号 355｜第三阶段 — 更新 HTTP/JS 与 WebView Cookie 验收边界说明

### 第三类专属编号 356｜第三阶段 — 全局 HttpHelper 调用点接入共享 transport

### 第三类专属编号 357｜第三阶段 — 全局 OkHttp 请求体 Content-Type 大小写兼容

### 第三类专属编号 358｜第三阶段 — 全局 OkHttp RequestBody 默认 Content-Type 保留

### 第三类专属编号 359｜第三阶段 — WebView 请求局部取消回传失败，导航取消才静默终止

### 第三类专属编号 360｜第三阶段 — BackstageWebView page-completion CookieStore 写回回归

### 第三类专属编号 361｜第三阶段 — SourceScriptArchiveSupport Android 原生解压路径回归

### 第三类专属编号 362｜第三阶段 — JS 本地文件路径越界访问收口

### 第三类专属编号 363｜第三阶段 — AnalyzeRule Scriptable content 使用 Rhino 顶层 scope 序列化


### 第三类专属编号 364｜第三阶段 — 移除 SharedJsScope 非上游 String 原型全局注入

源码修复与回归源码已更新；验证状态见第三类索引与 quick-start。

### 第三类专属编号 365｜第三阶段 — 清理 SharedJsScope 测试中的已退役构造参数

- 日期：2026-12-21；承接记录 364；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：记录 364 已从 `RhinoSharedJsScopeManager` 移除非上游 `compatibilityScript` 构造参数和注入逻辑，但 `RhinoSourceScriptRuntimeTest.cryptoScopeUsesRetainedPinnedBookSourceOwnerAcrossRuntimeModelSnapshots` 仍传入旧参数。当前生产构造器不再声明该参数，因此测试源码与构造器签名不一致。
- 修复：删除该测试调用中的过期命名参数，保留 CryptoScope owner 身份/跨 runtime snapshot 复用断言；不恢复兼容脚本或任何共享 scope 注入。
- 状态：TEST SOURCE FIXED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证。PoC-3 六门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX/WebView 仍 fail-closed。


### 第三类专属编号 366｜第三阶段 — 回收已结束书源的 Rhino source lock

- 日期：2026-12-21；承接记录 365；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：`RhinoSourceScriptRuntime` 的 companion-object `sourceLocks` 是进程级 `ConcurrentHashMap<String, Mutex>`。evaluate、BaseSource 脚本、get/put 和 clear 都通过 `computeIfAbsent` 创建锁，但 source 删除/清理后从不移除键；书源反复导入、删除或更换时，已无调用者的 sourceId/Mutex 会永久留在进程内存中。
- 修复：改为进程级引用计数 `SourceMutexRegistry`。每个持锁或等待锁的调用在挂起前取得 lease，并在成功、异常或取消（包括等待锁时取消）时释放；只有最后一个持有者/等待者退出才移除该 sourceId。不同 source 仍使用独立 Mutex，所有 runtime 实例仍共享同一 registry，不改变原有 source 锁顺序。
- 回归：新增 `SourceMutexRegistryTest`，覆盖同源串行、等待者取消后引用回收、不同 source 并发、成功/异常退出后的条目清理。
- 状态：SOURCE + REGRESSION ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 仍 fail-closed；未修改 workflow、未访问服务器、未触碰原始 APK/数据。

### 第三类专属编号 367｜第三阶段 — 验证 source lock 持有者取消后的锁交接

- 日期：2026-12-21；承接记录 366；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核缺口：记录 366 的回归只覆盖等待者取消；未直接证明当前持锁动作被取消时，Mutex 会释放、排队调用能够接管，以及最后一个调用退出后 registry entry 会被回收。
- 回归补齐：新增 `cancellingLockOwnerReleasesMutexForWaiterAndReclaimsEntry`。先让 owner 持锁、waiter 排队，再取消 owner；断言 waiter 随后进入临界区、引用数降为 1，waiter 完成后 retained key 数归零。
- 边界：仅补充生命周期回归源码；未改变生产锁实现。测试、编译、CI、APK、设备验证均 NOT RUN；PoC-3 六门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed。

### 第三类专属编号 368｜第三阶段 — 验证持久 JS wrapper 跨 evaluation 重新绑定当前调用状态

- 日期：2026-12-21；承接记录 367；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 源码生命周期复核确认：每个 source 的 `RhinoSourceLoginExtensions` 与 `SourceNavigationRuntimeState` 会跨 Rhino evaluation 复用；持久 JS global 可能继续持有前一次 evaluation 创建的 BaseSource wrapper。清理时 wrapper 必须变为 inert；下一次 evaluation 激活同一 source 状态后，旧 wrapper 应动态读取新 Job/transport callback，而不能重新调用已退休闭包。
- 新增 `retainedSourceWrapperRebindsToTheNextEvaluationWithoutCallingRetiredCallbacks`，覆盖首次调用、evaluation cleanup、旧 wrapper inert、第二次 evaluation 重新绑定、旧 wrapper 使用新 callback、旧 callback 不再触发，以及再次 cleanup 后重新 inert。
- 本次仅补充跨 evaluation 生命周期回归源码，未改变生产实现。测试/编译/CI/APK/设备验证 NOT RUN；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed；未访问服务器或操作原始 APK/数据。

### 第三类专属编号 369｜第三阶段 — 用真实持久 JS global 验证 BaseSource wrapper 跨 evaluation 重绑定

- 日期：2026-12-21；承接记录 368；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核记录 368 的 Java wrapper 测试后，补齐其未覆盖的 Rhino JS 包装层：单纯持有 Kotlin BaseSource 对象不能证明 persistent JS global 中的 NativeBaseSource wrapper 跨 evaluation 仍能正确路由。
- 新增 `persistentJsGlobalRetainsBaseSourceWrapperButUsesNextEvaluationHostCallbacks`，通过真实 `RhinoSourceScriptRuntime.evaluate`、pinned `JsSourceEngine.getSource()`、`NativeBaseSource` 和共享 `globalThis`：第一次 evaluation 把 JS wrapper 存入 globalThis；第二次保留同一 JS wrapper 发起 AJAX，并断言其使用第二次 evaluation 的 baseUrl、timeout、Job 与 host callback，而不是第一轮已退休闭包。
- 本次仅新增真实 Rhino/runtime 集成回归源码；未改生产实现。测试/编译/CI/APK/设备验证 NOT RUN；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed；未访问服务器或操作原始 APK/数据。

### 第三类专属编号 370｜第三阶段 — 锁定 persistent JS global 中同一 BaseSource wrapper 的真实复用

- 日期：2026-12-21；承接记录 369；固定上游 LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9。
- 复核 369 的 Rhino 集成测试时发现：第一次请求仍通过 java.ajax() 发起，虽然 mainJs 已把 java.getSource() 保存进 globalThis，但首次调用没有经过被保存的 wrapper；因此测试尚未证明两次请求确实使用同一个持久 JS wrapper。
- 修正测试：第一次和第二次请求均通过 globalThis.__retainedSourceWrapper.ajax(...)；host callback 同时记录底层 BaseSource 引用，并断言两次调用收到的是同一个对象，而两个 evaluation 的 Job、baseUrl、timeout 与 host callback 状态按各自调用动态更新。
- 本次只收紧 Rhino/runtime 回归证明，不改生产实现。测试/编译/CI/APK/设备验证 NOT RUN；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX/WebView 继续 fail-closed；未访问服务器或操作原始 APK/数据。


### 第三类专属编号 371｜第三阶段 — 校正 PoC-3 Gate 4 请求策略覆盖映射

- 日期：2026-12-21；承接记录 370；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 将 app 层 `SourceRequestPolicyCompositionParityTest` 与 `BadcatReadingEngineFactoryNestedAjaxHostContractTest` 纳入 §21.6 Gate 4 现有证据映射；前者比较 raw client 与 login-session-wrapped client 的准备请求，后者静态检查两个生产组合根使用相同 adapter 与 timeout callback，并保持 nested host 关闭。
- 证据边界：尚未在真实 Android factory 实例中观察完整请求流；Gate 4 仍 NOT VERIFIED。相关测试未运行。

### 第三类专属编号 372｜第三阶段 — 校正 BaseSource/JsExtensions 依赖审计中的过期状态

- 日期：2026-12-21；承接记录 371；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核并标注模型边界审计中 1485–1488、1346–1366 时期的过期快照，避免将已迁移的 SourceHelp、SourceVerificationHelp、ThemeConfig、在线导入/浏览器 host、真实 BaseSource/BookSource/JsExtensions 与 BatchContentContext 类型误报为缺失。
- 同步当前依赖边界：真实 BatchContentContext 类型属于第三类第 3 项 ABI，批量持久化/cache token 仍归第 5 项；nested AJAX/URL-option JS/bodyJs/WebView 仍由 PoC-3 六门禁控制。
- 仅文档审计修正，无生产代码/测试变更；未运行 Gradle/JUnit/编译/CI/APK/设备验证。

### 第三类专属编号 373｜第三阶段 — 嵌套 AnalyzeUrl 请求头遵循上游同站登录头边界

- 日期：2026-12-21；承接记录 372；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：opt-in nested `java.ajax` host callback 原先无条件调用 source-bound `BaseSource.getHeaderMap(true)`。固定上游 `AnalyzeUrl` 在构造时按原始 `mUrl` 调用 `isLoginHeaderSite(mUrl)` 决定是否包含登录头；跨域请求不应携带来源站点登录凭据。仅依赖后续 transport 的 `loginHeaderEligible=false` 不够，因为凭据可能已经被提前放进显式 `sourceHeaders`。
- 修复：新增同站判定，复用 `NetworkUtils.getSubDomainOrNull`，以原始 `urlAndOptions` 为初始 URL、相对地址回退到传入 `baseUrl`，并保留上游未知域名 fail-open 语义；仅在判定允许时调用 `getHeaderMap(true)`，否则使用 `getHeaderMap(false)`。不以 URL-option JS 改写后的目标替代初始 URL，保持 pinned 构造时序。
- 回归：新增同站、相对地址、跨域、`@js:` 包装 URL 与未知域名策略测试。该修复只收紧 opt-in host 的凭据边界，不接通生产 `sourceAjaxHostCall`。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。


### 第三类专属编号 374｜第三阶段 — 嵌套 AnalyzeUrl WebView 标签与 callTime 起点遵循上游

- 日期：2026-12-21；承接记录 373；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：opt-in nested `java.ajax` WebView host 将 `BackstageWebView.tag` 传为 `BaseSource.getTag()`（书源名称），而 pinned `AnalyzeUrl` 传入 `source.getKey()`（书源 URL）；同时 host 在 source rate-limit admission 前记录 `callTime` 起点，导致限流等待被错误计入请求耗时。固定上游在限流准入和 Cookie 准备后才开始计时。
- 修复：GET WebView 与 POST/WebView 两条分支统一使用 `activeSource.getKey()`；为 adapter transport 增加 admission 后的 start callback，普通 HTTP、POST WebView 与二进制请求在限流通过后开始计时，GET WebView 在 admission 后、启动页面前开始计时。
- 回归：新增 callback 顺序测试（rate admission → timing start → HTTP execution）和静态 WebView source-key tag 契约测试。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。


### 第三类专属编号 375｜第三阶段 — 嵌套 AnalyzeUrl WebView 保留上游默认页面超时

- 日期：2026-12-21；承接记录 374；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：固定上游 `AnalyzeUrl` 构造 `BackstageWebView` 时只传 URL、source key、headers、webJs 和 delay，不把 URL-option 的 HTTP read timeout 传给 WebView；`BackstageWebView` 因而使用自身 60 秒默认页面超时。本地 nested host 曾将 `prepared.request.timeoutMillis` 传入 WebView，导致短 HTTP read timeout 意外截断页面加载。
- 修复：GET 与 POST 两条 nested WebView 分支均移除该额外 timeout 参数，恢复 pinned 页面加载超时默认值；HTTP transport 的 URL-option timeout 仍只作用于对应 HTTP 请求。
- 回归：新增静态契约，确保 nested WebView 不把 AnalyzeUrl read timeout 透传为页面超时。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。


### 第三类专属编号 376｜第三阶段 — 对齐 AnalyzeUrl XML、binary type 与 webJs 忽略语义

- 日期：2026-12-21；承接记录 375；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：nested adapter 与 pinned `AnalyzeUrl` 的普通文本完成阶段存在三处差异：XML Content-Type 且正文缺少 XML 声明时，上游先补 XML 声明并跳过 bodyJs；`type != null` 的二进制分支在进入 WebView/bodyJs 处理前就返回；未启用 WebView 或二进制路径上的 webJs 是被忽略而非报错。本地 adapter 曾无条件执行/拒绝这些选项。
- 修复：复用 pinned `AppPattern.xmlContentTypeRegex`，在 bodyJs 前插入 XML 声明；binary type 不要求 bodyJs evaluator 且跳过 bodyJs/webJs；webJs 仅在实际启用的非 binary WebView 请求中保留，其他情况按上游忽略。真正需要执行的 URL-option js、bodyJs 与 WebView 仍受现有 evaluator/host 门禁约束。
- 回归：更新 webJs 无 WebView 时的普通 HTTP 结果测试；新增 binary type 忽略 bodyJs/webJs 与 XML 声明优先于 bodyJs 的回归。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未访问服务器、未修改 workflow、未触碰原始 APK/数据。


### 第三类专属编号 377｜第三阶段 — 补齐 XML 已有声明时 bodyJs 的上游分支回归

- 日期：2026-12-21；承接记录 376；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 复核：pinned `AnalyzeUrl.executeStrRequest()` 的 XML 分支不是“所有 XML 都跳过 bodyJs”，而是仅当 Content-Type 匹配 XML 且正文缺少 XML 声明时先补声明并返回；正文已经含 XML 声明时继续进入 `bodyJs` 分支。
- 补齐：新增回归，使用带 XML 声明的 XML 响应，断言 bodyJs evaluator 收到原始 XML 并执行；与记录 376 的“缺少声明则补声明并跳过 bodyJs”用例形成双向分支覆盖。
- 状态：TEST SOURCE ADDED; NOT RUN。未运行 Gradle/JUnit/编译/CI/APK/设备验证；PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED，生产 nested AJAX、URL-option JS/bodyJs 与 WebView 继续 fail-closed。未修改 workflow、未访问服务器、未触碰原始 APK/数据。


### 第三类专属编号 378｜第三阶段 — 保留 AnalyzeUrl 构造时原始 URL 的登录头判定

- 日期：2026-12-21；承接记录 377；固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- 根因：pinned `AnalyzeUrl` 构造器在 `initUrl()` 运行前，直接用原始 `mUrl` 执行 `isLoginHeaderSite(mUrl)`。nested host 先把 `{{...}}` 模板展开，再调用 adapter；虽然 source-bound headers 已按原始 URL 选择，但 `SourceRequestFactory` 仍从展开后的 URL 重新计算 `loginHeaderEligible`，login-session wrapper 因而可能按最终 URL 改写构造时的凭据资格。
- 修复：`LegadoJavaAjaxRequestAdapter.prepare` 增加独立 `loginHeaderCheckUrl`，传入 `LegadoUrlResolver.resolve`；nested host 将未展开的原始 `urlAndOptions` 一路传到 request factory。实际请求 URL 仍由模板和 URL-option js 正常解析，只有登录头资格固定使用上游构造时输入。
- 回归：新增双向测试：原始跨站 URL 经模板变为同站目标仍不得获得登录头；原始同站 URL 经 URL-option js 改写为跨站目标仍保留上游构造时的登录头资格。该语义与 pinned 上游一致，不做事后目的地址重判。
- 状态：SOURCE FIX + REGRESSION ADDED; NOT RUN。PoC-3 六项门禁仍 NOT VERIFIED / NOT APPROVED；生产 nested AJAX、nested URL-option JS/bodyJs 与 WebView 继续 fail-closed。未运行 Gradle/JUnit/编译/CI/APK/设备验证；未修改 workflow、未访问服务器、未触碰原始 APK/数据。


---

### 第三类专属编号 379｜HTTP response body 读取期间取消只关闭 Call，避免跨线程重复关闭 Response

- 第一层 #657 日志在 `OkHttpSourceRequestClientTest.cancellationDuringResponseBodyReadCancelsUnderlyingCall` 中出现 `CompletionHandlerException`，根因堆栈落在 Okio `AsyncTimeout.enter` 的 `Unbalanced enter/exit`：协程取消 handler 在 body 正由 `response.use { readResponse(...) }` 消费时，从取消线程额外调用 `activeResponse.close()`；OkHttp/Okio 关闭流程与读取线程的 ResponseBody close 发生竞争。
- 对照固定上游 `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` 的 `OkHttpUtils.kt`：`Call.await()` 的 `invokeOnCancellation` 只调用 `cancel()`；Response 由成功回调交给消费者，消费完成后由 `use` 关闭。当前实现现恢复相同所有权边界：取消 handler 只调用 `activeCall.cancel()`，`onResponse` 回调独占 Response，并在读取正常结束/异常退出时通过 `response.use` 关闭；若回调在取消后才到达，则仍由回调线程关闭未交付的 Response。
- 增强本地 ServerSocket 回归：body 已开始读取后取消请求，使用 CoroutineExceptionHandler 收集取消回调异常，断言没有 CompletionHandlerException，同时仍要求底层服务端在时限内观察到 socket 断开。没有放宽断言或缩短取消覆盖范围。
- 本修复只改变本地 transport 的资源所有权/取消关闭顺序，不改变 pinned HTTP 方法、状态重试、响应体消费、超时或 Cookie 行为。待第一层按新 SHA 运行；不能因 integration-contract 步骤成功就宣称 app JVM suite 全通过。
- 不访问停用服务器/小说站点私有 API，不修改原版 APK/DEX/原始数据，不修改 workflow。
