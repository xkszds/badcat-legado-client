> 分类边界：本图中的章节内容提取/网络数据分页属于第三类；Canvas 测量、原生分页和绘制属于第二类。详见 `docs/PROJECT-TASK-CATEGORIES.md`。

# 当前客户端结构图（实现状态）

> 本图按仓库当前实现整理。虚线表示尚未完成的原版能力追踪，不代表已迁移。

```mermaid
flowchart TB
    UI[Android 客户端 UI]
    MAIN[MainActivity]
    RULEUI[Legado 替换规则页]
    BOOKUI[书籍 / 目录 / 阅读页面]
    MAIN --> RULEUI
    MAIN --> BOOKUI

    subgraph ENGINE[书源与阅读引擎]
      SOURCE[书源模型与 JSON Codec]
      SEARCH[搜索解析]
      INFO[书籍详情解析]
      TOC[目录解析与翻页]
      CONTENT[章节内容提取与数据服务]
      CSS[书源规则解析器]
      COMBINE[规则组合处理]
      SOURCE --> SEARCH
      SOURCE --> INFO
      SOURCE --> TOC
      SOURCE --> CONTENT
      SEARCH --> CSS
      INFO --> CSS
      TOC --> CSS
      CONTENT --> CSS
      CSS --> COMBINE
    end

    subgraph READER[第二类：原生阅读器]
      CHAPTER[章节内容模型]
      LAYOUT[Canvas 测量与排版]
      PAGING[原生分页 / 翻页 / 绘制]
      CHAPTER --> LAYOUT --> PAGING
    end

    subgraph RULES[Legado 替换规则子系统]
      CATALOG[本地规则目录 / JSON Codec]
      SELECT[范围与启用状态筛选]
      REPLACE[正文 / 标题替换]
      RHINO[受限 Rhino @js 执行器]
      CATALOG --> SELECT --> REPLACE --> RHINO
    end

    HTTP[HTTP 网关 / URL 模板解析 / 安全 URL 校验]
    BOOKUI --> ENGINE
    CONTENT --> CHAPTER
    RULEUI --> CATALOG
    CONTENT --> REPLACE
    SEARCH --> HTTP
    INFO --> HTTP
    TOC --> HTTP
    CONTENT --> HTTP

    EVIDENCE[原版 APK 静态证据]
    PENDING[原版广告净化 / AdMark / PPRule 方法级语义待确认]
    EVIDENCE -.-> PENDING
```

## 已实现的主要路径

- 第一类 Android 页面负责导航并调用第三类 Legado 运行时；第二类原生阅读器消费章节模型并负责排版、分页与绘制。
- 书源 JSON 编解码、受限 CSS 搜索/目录/章节解析及 HTTP 请求路径已建立。
- 替换规则包含本地 JSON 导入导出、范围筛选、字面量替换与受限 Rhino 执行入口。
- 搜索结果、书籍详情请求地址、封面/目录链接、目录章节链接和目录翻页链接统一限制为非空、无凭据的 HTTP(S) URL；相对链接按响应 URL 解析。
- 列表字段已加入受限版 Legado `ElementsSingle` 索引/排除处理：支持传统 `.index` / `!index` / 区间、方括号多索引与区间、负索引、反向区间、越界裁剪和去重；显式 `@CSS:` 规则按上游行为绕过该索引处理，标量 CSS 取值也不套用列表索引。该实现仍需 CI 与更多上游差异测试验证，不代表完整 AnalyzeRule 兼容。
- CSS 规则取值支持 `@CSS:` 前缀、`@textNodes`（仅直接文本节点，去除空白节点并以实际换行连接）、`@all`（按 Legado 行为返回匹配元素集合合并后的 outerHTML）、`@html`（移除 script/style 后返回匹配元素集合合并后的 outerHTML），并支持 Legado 风格的直接属性后缀（如 `@data-id`，跳过空值并去重）。搜索 `bookList` 与目录 `chapterList` 另走元素集合提取入口，逐项保留 HTML 节点边界，避免把多本书或多个章节合并为单个项目；仍属于受限 CSS 子集，不代表完整 Legado AnalyzeRule 兼容。
- 书源 HTTP 重定向逐跳校验：拒绝带凭据的目标、显式非 HTTP(S) 协议与 HTTPS 降级到 HTTP，允许安全的跨域 HTTPS 跳转。
- 第三类目录与章节数据抓取分页均设置页数上限；章节分页遇到请求 URL 或 HTTP 重定向后的最终 URL 循环、或页数超限时返回明确错误，不把部分正文伪装成完整成功结果。
- 目录与章节数据抓取分页的安全页数计数独立于 URL 循环别名集合：HTTP 重定向前后的 URL 都用于循环识别，但每次成功响应只计为一页，避免重定向被误算成额外分页。
- 目录与章节数据抓取分页循环检测会忽略 URL 的 `#fragment`：片段不参与 HTTP 资源请求，不能让同一资源通过变换片段逃过循环检测；目录待处理队列也按去片段后的身份去重。
- 章节正文的下一页选择器遇到 CSS 语法错误时会返回 `UNSUPPORTED_RULE`，不让第三方书源的坏选择器直接抛出解析异常。
- 目录下一页选择器遇到 CSS 语法错误时同样返回 `UNSUPPORTED_RULE`，避免错误书源配置造成未处理异常。
- 新增书籍详情 → 目录 → 章节正文的集成测试，验证服务之间传递的 URL 与书籍信息。

## 当前明确未完成

- 完整 Legado AnalyzeRule 语法、XPath/JSONPath 全覆盖、完整书源 JS/网络请求运行时。
- 原版坏坏猫净化逻辑的真实方法级迁移（WebView 注入、AdMark 服务、PPRule 执行语义尚未验证）。
- 原版 APK 的 UI 逐页还原、真机全流程验收与最终发布 APK。
