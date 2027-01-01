# Badcat PPRule runtime evidence

## 2027-01-02｜第五类 #148 WebView E2E Android packaging 冲突

- WebView run #11 在 API 28 模拟器启动及 instrumentation 编译后，`:app:mergeDebugJavaResource` 因 Hutool crypto/core 两个 JAR 都包含 `META-INF/INDEX.LIST` 失败；API 35 被前置失败跳过，未执行 PPRule instrumentation。
- app Android packaging 仅排除重复的 `META-INF/INDEX.LIST` 元数据，保留其余 Java resources 与依赖。该修改需由新 SHA 的 API 28/35 WebView E2E 及第一层 Actions 实际验证；旧 run 不追认为通过。


## 2027-01-02｜#147 Kotlin Unicode 空白 API 编译修复

- 第一层 #663 在 `integration-contract:compileKotlin` 阶段报告 `Char.isSpaceChar` unresolved reference；将 `CssChapterContentParser` 的两处调用改为 Java `Character.isSpaceChar(char)`，与 Kotlin `isWhitespace()` 联合判断。
- #663 因编译失败未产生测试报告 artifact；本条只记录编译根因与源码修复，不能记为 PPRule 行为测试通过。新 SHA 的第一层结果待 Actions 实际确认。


This note records read-only observations from the original Badcat 1.5.0.5 companion DEX ZIP. It separates confirmed consumers from assumptions; it is not a claim that the new client has implemented this legacy runtime.

## 2027-01-01｜#129 高危险章节结构边界

- #129 将显式多章节标题检测元素范围从 `p,h1-h3` 扩展到 `p,h1-h6`，避免章节标题使用 h4/h5/h6 时漏检；仍只根据完整“第X章/第X回”独立标题拒绝，不对任意文本做语义判断。
- #129 将重复预览去重从全选中片段扁平化的所有 p 改为同父容器内连续直接子 p run；纯空白文本可跨越，其他 DOM 节点/非空文本即形成边界。原有字符阈值、重复长度和选择保留哪一份的策略不变。
- 新增回归源码覆盖 h4+h6 多标题拒绝、单个 h6 允许、跨 section 重复段不删除、aside 分隔段不跨界去重。原有同容器连续重复预览用例仍保留。
- 仅源码静态审查；Kotlin/JUnit/Gradle/Android/WebView 未运行。此记录不表示 PPRule 真实运行时验收通过。

## Confirmed model

`sens.Pp.PPRule` is a protobuf message with these fields:

- `ruleType` (enum)
- `pageRule` (string)
- `nextPageRule` (string)
- `pageJs` (string)
- `chapterIsReverse` (boolean)
- `videoPathRule` (string)
- `videoEpisodeRule` (string)
- `pageJsForSingleHtml` (string)

The generated enum exposes `RULE_TYPE_RE`, `RULE_TYPE_XPATH` and `UNRECOGNIZED`. The `PPConfigItem` message groups separate rules for author, book name, content and list, and also has a separate `pc2WapRule` string and data type. The enclosing response has version and rule-version fields.

## Confirmed runtime consumers

The original `com.read.translib.TransEngine` is the dispatch layer. DEX method references show:

- It receives a `PPResponse`, checks response status/version, stores a backup, and builds per-host rule maps.
- It branches by `Base.DataType` (novel, comic, video) and checks the corresponding enable flag on `TransManager`.
- `transBookAuthor` and `transBookName` fetch the corresponding `PPRule` from `PPConfigItem` and call the legacy rule evaluator.
- `transList` and `transComicList` use the list rule. `isListReverse` reads `PPRule.chapterIsReverse`.
- `transContent` uses the content rule.
- `transComicContent` checks `pageJsForSingleHtml`; when present it invokes the comic single-HTML JavaScript path, otherwise it enters the comic page parser. The comic parser reads `pageRule`, and the comic utility also reads `pageJs`.
- `transVideoList` dispatches to the video utility, which uses `videoPathRule` and `videoEpisodeRule` to extract path and episode elements. The video utility reads episode links from `href`, episode labels from element text, and resolves relative URLs.

The obfuscated helper `a/b/a/a/f` has an observed `RULE_TYPE_RE` path that compiles `pageRule`, calls `Matcher.find()`, and reads capture group 1. Its non-regex path parses HTML with JSoup and selects the first matching element; a `meta` result reads its `content` attribute, otherwise it reads element text. Other call sites use the same helper for author/title/content/list extraction.

The comic page utility reads image `data-original` first and falls back to `src` when empty. When its JavaScript path is used, the result is parsed as a JSON array of image URLs.

## Important boundaries

- PPRule is a page/source extraction and pagination/comic/video rule family. It is not the same thing as Legado's chapter-body replacement rules and must not be inserted into the existing “正文替换” feature.
- `nextPageRule` is present in the protobuf schema, but the complete recovered business-DEX call-site scan found no runtime consumer of its getter. For Badcat 1.5.0.5 this is not an implemented novel-pagination behavior; do not invent one.
- The exact protobuf field numbers and every branch/edge case of the obfuscated helper methods still need a second pass before implementing a wire-compatible decoder.
- The new client has not yet implemented this legacy PPRule runtime. Keep the original fields opaque until their full wire and execution contracts are established.


## Protobuf wire schema recovered from DEX constants and the bundled sample (2026-11-17)

The original APK's generated sens.Pp classes expose the exact *_FIELD_NUMBER constants. These field numbers were also cross-checked against assets/trans.proto (802,268 bytes) from the same APK; the file decodes as a PPResponse with status/message, version and repeated host configuration records.

| Message | Field number | Field | Wire/value type |
|---|---:|---|---|
| PPResponse | 1 | code | varint |
|  | 2 | message | UTF-8 string |
|  | 3 | version | varint |
|  | 4 | ppItems | repeated PPConfigItem |
|  | 5 | scriptCode | UTF-8 string |
|  | 6 | scriptSignature | UTF-8 string |
|  | 7 | ppRuleVer | varint |
|  | 8 | bookDetailScript | UTF-8 string |
|  | 9 | jsLibScript | UTF-8 string |
| PPConfigItem | 1 | host | UTF-8 string |
|  | 2 | listRule | PPRule |
|  | 3 | contentRule | PPRule |
|  | 4 | wap2PcRule | UTF-8 string |
|  | 5 | pc2WapRule | UTF-8 string |
|  | 6 | dataType | varint enum value |
|  | 7 | bookNameRule | PPRule |
|  | 8 | authorRule | PPRule |
|  | 9 | isNotUseReferer | varint boolean |
| PPRule | 1 | ruleType | varint enum (RE=0, XPATH=1) |
|  | 2 | pageRule | UTF-8 string |
|  | 3 | nextPageRule | UTF-8 string |
|  | 4 | pageJs | UTF-8 string |
|  | 5 | chapterIsReverse | varint boolean |
|  | 6 | videoPathRule | UTF-8 string |
|  | 7 | videoEpisodeRule | UTF-8 string |
|  | 8 | pageJsForSingleHtml | UTF-8 string |

The bundled sample contains 1,583 repeated PPConfigItem records. It uses XPath-valued PPRule records and also contains RE rules where the enum field is omitted (default zero). This confirms that field 1 is the rule-type enum and field 2 is the rule expression; it is not safe to treat every pageRule string as CSS.

## Implemented bounded PPRule slice

- Added BadcatPpRuleProtoDecoder: bounded read-only decoding of PPResponse, PPConfigItem and all eight PPRule fields. It preserves unknown wire fields as raw slices, caps message/string/item/field sizes, rejects malformed varints and invalid UTF-8, and does not execute server-supplied scripts.
- Added BadcatPpRuleEvaluator: RE scalar extraction uses the bounded regex engine and returns capture group 1, matching the recovered helper path. XPath scalar extraction selects the first node; meta reads its content attribute and other elements return text. Collection selection returns regex matches or XPath-selected fragments.
- Contract tests cover all known field numbers, unknown-field preservation, malformed wire data, RE group-1 extraction, XPath meta/text extraction and collection selection.

The bounded evaluator also exposes a chapter-list ordering helper that applies the verified `chapterIsReverse` flag only when the caller explicitly identifies a novel chapter list; it is not applied implicitly to comic pages or video episodes.

The bounded evaluator now also exposes a two-stage video adapter for the separately recovered `videoPathRule` and `videoEpisodeRule` fields: it selects path containers first, applies the episode selector within each container, then resolves/deduplicates HTTP(S) links. This is a selector-based compatibility slice; original player grouping, ordering, pagination, and UI semantics are still not claimed.

The bounded evaluator now also exposes two evidence-backed helpers: video link extraction resolves HTTP(S) hrefs and uses title/aria-label/text label fallbacks; comic image extraction prefers data-original, falls back to src when empty, resolves relative URLs, rejects unsafe schemes/credential URLs, and de-duplicates normalized URLs. Contract tests cover those helpers. These helpers do not yet recreate the original utility's full grouping, ordering, pagination, or UI behavior.

Still not implemented: pageJs, pageJsForSingleHtml execution, nextPageRule pagination behavior, full comic page ordering/loading pipeline, video path/episode joining, and the complete TransEngine novel/comic/video dispatch. dataType remains a raw numeric value until every enum mapping and dispatch edge is confirmed. The new decoder and extraction helpers are a compatibility foundation, not a claim that the complete legacy PPRule runtime is finished.

## Novel versus comic rule execution: full business-DEX call-site pass (2026-12-30)

The companion `com.hhm.verticalsearch.zip` was materialized read-only and all six non-empty DEX files (`classes.dex`, `classes2.dex`, `classes3.dex`, `classes4.dex`, `classes5.dex`, `classes6.dex`) were scanned at method/code-item level. The additional `classes3.dex` scan found no additional TransEngine/PPRule runtime call sites. `classes7.dex` contains only the compatibility `LEmpty` class.

### Novel TOC

- `TransEngine.transList(String, String)` selects the host rule, obtains `PPConfigItem.getListRule()`, reads the rule type and dispatches to `a/b/a/a/f.a(String, ArrayList, String, PPRule, ...)`.
- That helper reads `PPRule.getPageRule()` and applies the recovered static JSoup/XPath or regex selector to the current response. It does not call `getPageJs`, `getPageJsForSingleHtml`, or `getNextPageRule`.
- The novel caller `com/reader/reader/control/a$3.run()` invokes `TransEngine.transList()` and then converts the returned chapter list. It does not call `isListReverse()`; that extra caller is in the comic `a$4.run()` path.

### Novel body

- `TransEngine.transContent(String, String)` obtains `PPConfigItem.getContentRule()`, reads `ruleType`, then dispatches to `a/b/a/a/f.a(String, String, PPRule)`.
- The scalar/content helper reads `pageRule` and performs static RE/XPath extraction. No page-JS or next-page getter is called on this novel content path.

### Comic JavaScript

- `TransEngine.transComicContent()` reads `pageJsForSingleHtml` and dispatches to the comic utility. The comic utility reads `pageRule` and `pageJs`; its script helper configures a WebView JavaScript bridge (`HTMLOUT.processHTML`), evaluates/loads the script, and parses the returned JSON array of image URLs.
- These are comic-image/page extraction behaviors. They are not evidence that novel TOC or novel body rules execute JavaScript.

### Pagination field conclusion

- Across the recovered business DEX code items, `getNextPageRule()` has no non-generated runtime call site; remaining getter references are protobuf generated access/serialization code. Therefore the original 1.5.0.5 novel webpage chain does not establish `nextPageRule` pagination semantics.
- Compatibility decision: novel `listRule` and `contentRule` use the current response's static `pageRule` exactly as the original `transList`/`transContent` paths do. `pageJs`, `pageJsForSingleHtml`, and `nextPageRule` remain preserved metadata but are ignored by the original novel path. The adapter must not execute them, fetch a guessed next URL, or claim multi-page parity.
- The existing blanket `UNSUPPORTED_RULE` gate for these three fields was too broad: it incorrectly rejected novel rules merely because comic-only or unused metadata was populated. The WAP novel parser now follows the observed original dispatch while keeping comic/video types fail-closed.
- This resolves the original-novel semantic blocker for Task 17. Any future multi-page novel retrieval would be a separately designed extension, not a recovered Badcat 1.5.0.5 compatibility behavior.



## High-risk Chinese novel chapter structures (2027-01-01)

- The three observed risks are handled at the shared safe-fragment boundary: duplicate contiguous preview/body blocks are deduplicated conservatively; explicit login/VIP truncation and `(1/n)` same-chapter pagination are rejected rather than projected as complete content; known Zongheng anti-copy watermark strings are removed from text nodes.
- Pagination remains fail-closed until a bounded same-origin request implementation can preserve the actual URL, referer, cookies and navigation identity. The app does not bypass VIP/login or fetch adjacent chapters as a substitute.
- Regression source covers these boundaries; runtime test execution and real Android WebView verification remain outstanding.


## Novel mixed-fragment and split-watermark guard (2027-01-01)

- The safe HTML projection strips the observed Zongheng watermark when repeated characters are separated by whitespace or common punctuation. Matching requires the complete distinctive character sequence; ordinary text such as “下载小说” is preserved.
- A selected fragment with two or more standalone paragraph/heading nodes matching explicit Chinese chapter-heading forms (第X章 / 第X回) is rejected as potentially multi-chapter content. One standalone chapter heading is allowed.
- This does not identify arbitrary semantically unrelated paragraphs without chapter identity evidence. The suspicious Biquge mixed-snippet case remains unresolved until a reproducible real DOM fixture or reliable chapter/source identity signal is available. No semantic deletion is claimed.
- Regression source added; Kotlin/JUnit/Gradle and Android WebView runtime execution remain outstanding.


## Cross-inline-node watermark handling (2027-01-01)

- Watermark detection now concatenates text nodes only within the smallest paragraph/heading/list/div block, matches the distinctive repeated-character sequence, and maps the removal range back to the original text nodes. It can therefore recognize a watermark split across inline span/em/b/i elements.
- Matching does not cross paragraph, heading, or list-item boundaries. Ordinary text before/after the watermark is preserved.
- Added regression source for inline-node splitting and paragraph-boundary non-matching. Tests remain unexecuted.
- Arbitrary semantically unrelated Biquge paragraphs remain unresolved without a reliable chapter/content identity signal or reproducible DOM fixture.


## #125 implementation review correction (2027-01-01)

- The smallest-block selector now uses explicit descendant traversal and excludes nested block containers, avoiding ambiguity about whether Jsoup Element.select() includes its receiver. This keeps paragraph/heading/list boundaries deterministic and avoids concatenating sibling paragraphs at the root.


## Watermark overlap and text-run boundaries (#126, 2027-01-01)

- Full watermark and legacy-suffix regex ranges are merged before any TextNode mutation, then removed from right to left to prevent overlapping-match stale offsets.
- Inline text nodes are grouped only within a continuous text run; `<br>` and block elements split runs. Direct inline text outside paragraph nodes is also handled.
- Regression source covers overlapping ranges, line/block boundaries, and root-level inline text. Tests remain unexecuted.


## #127 HTML block-boundary protection (2027-01-01)

- Expanded watermark text-run boundaries to common HTML block elements, including sections, articles, blockquotes, headings h1-h6, list/table structures, figure/header/footer/nav/main, pre/form/details/dialog, and horizontal rules.
- Added regression source ensuring watermark fragments in separate sections, blockquotes, or table cells are never concatenated. Tests remain unexecuted.


## #129–#130 repeated paragraph structural boundaries (2027-01-01)

- #129 restricts repeated-block matching to consecutive direct-child paragraphs under one parent. Nested section/div elements terminate the outer parent's run and are visited independently; non-paragraph nodes such as aside terminate a run.
- #130 reviewed the production path from XPath selection through safe-fragment parsing and deduplication. No additional production defect was found in nested-parent traversal or descending-index removal. Regression source now covers independently deduplicated repeated blocks inside two nested sections, preserved aside boundaries, and preserved trailing continuation paragraphs.
- Kotlin/JUnit, Gradle, Android, and real WebView runtime remain NOT RUN. This is source review and test-source coverage only.


## #131 contentRule XPath multi-node semantics (2027-01-01)

- The current WAP DOM path evaluates the contentRule XPath to a node list and consumes only the first selected node before safe-fragment validation and Canvas parsing. Existing regression source locks this behavior for duplicate matching containers and ensures later matches are not concatenated.
- Recovered original DEX evidence establishes that novel `TransEngine.transContent` uses a separate XPath evaluator, but the currently recorded instruction-level evidence does not establish how that evaluator consumes multiple matches. Do not claim first-match parity from the current evidence, and do not change behavior to merge or reject multiple nodes without a reproducible original-method fixture or further DEX proof.
- WAP auto-learned content rules separately require a unique exact body container on the current DOM; that does not prove static Host PPRule cardinality semantics. Legado JS/raw-response remains a separate chain.
- Static review only. Kotlin/JUnit, Gradle, Android, and real WebView runtime remain NOT RUN.

## #132 XPath non-element values before safe HTML projection (2027-01-01)

- `XPathRuleEvaluator.evaluateNodes` intentionally preserves native JXNode values, including Element, text/String, Number and Boolean. The WAP HTML projection previously serialized Elements with outerHtml but passed every non-Element value through asString without escaping.
- The subsequent safe-fragment stage parses the returned value as HTML. A text node or XPath string whose literal novel text resembles `<img...>` or `<script...>` could therefore be reinterpreted as an actual element instead of remaining text.
- Non-Element results are now serialized through Jsoup TextNode before entering the fragment parser. Element results retain outerHtml so existing element-based images/anchors are unchanged. The plain-text extraction API remains separate and unchanged.
- Regression source covers a text() node containing escaped image-looking prose and a scalar XPath string containing script-looking text. Tests are not compiled or run; this is not runtime acceptance evidence.
## #133 XPath special node types and HTML projection boundary (2027-01-01)

- Jsoup `Document` is an `Element` subtype, so a Document-backed JXNode follows the Element `outerHtml()` branch. It is then parsed as a fragment and still passes the existing safety gates. No recovered original Badcat novel-content evidence proves Document-node selection is a supported ordinary chapter-body contract; preserve this as an evidence gap rather than asserting parity.
- Attribute, text/String, numeric and Boolean scalar values are non-Element data and now pass through Jsoup TextNode serialization before HTML fragment parsing. `extractNovelListElements` explicitly rejects non-Element results; `extractContentText` returns non-Element values as plain text and does not enter HTML projection.
- Added regression source for an XPath attribute value containing HTML-looking text; the safe projection must not create an img element and must retain the literal text. Tests remain uncompiled and unrun.
- The recovered original `TransEngine.transContent` call site does not establish exact helper behavior for Document/attribute/scalar nodes. No compatibility claim is made.
## #134 Canvas document-anchor projection (2027-01-01)

- Static call-chain review found the safe PPRule fragment retained element `id` attributes until `HtmlFormatter.formatKeepImgAndSafeAnchors`, but that formatter strips most element tags before `CssChapterContentParser` extracts `[id]` / `a[name]` document anchors.
- The PPRule-preserving formatter now emits a retained named-anchor marker immediately before each non-empty id-bearing element. Existing matching `a[name]` is not duplicated; ordinary formatter behavior and image/link normalization remain unchanged.
- Regression source covers IDs on section, paragraph, and linked-anchor elements. Kotlin/JUnit, Gradle, Android, and real WebView/Canvas remain NOT RUN.
## #135 PPRule safe-fragment block separators (2027-01-01)

- Pinned upstream `HtmlFormatter` uses a narrow wrap-tag set (div/p/br/hr/hN/article/dd/dl). The ordinary formatter retains that exact behavior.
- The Badcat PPRule-safe fragment path now uses a separate block-boundary set for list items, definition lists, table rows/cells, and common semantic block elements before stripping those tags. This prevents adjacent list/cell/blockquote/section text from collapsing together before Canvas text parsing.
- Regression source covers list items, table cells, semantic blocks, and unchanged ordinary formatter list behavior. Kotlin/JUnit, Gradle, Android, and real WebView/Canvas remain NOT RUN.
### #135 follow-up correction

- The initial #135 implementation added the safe block-regex parameter but left the replacement expression bound to the legacy global regex. Follow-up correction switches the expression to the passed `blockWrapRegex`, making the PPRule-specific set effective. Regression source remains unexecuted.

## #136 safe-fragment whitespace and Canvas offset audit (2027-01-01)

- The PPRule-only block-wrap regex is passed only through `formatKeepImgAndSafeAnchors`; ordinary formatter entry points retain the pinned upstream wrap set.
- `pre` is recognized as a block boundary, not as a promise to preserve code formatting. The existing `formatText` newline normalization and Canvas line projection trim indentation and discard whitespace-only lines; repeated explicit breaks collapse. This behavior predates #135's added boundary and is now covered as an explicit projection contract.
- Image, link, and named-document-anchor offsets are emitted while building the final Canvas text, after line separators are present. Kotlin string lengths provide the model's UTF-16 offsets. Added an app-level formatter-to-parser regression combining a supplementary Unicode character, link range, image anchor, named anchors, `pre`, and whitespace-only paragraphs. Source only; Kotlin/JUnit, Gradle, Android and real WebView/Canvas remain NOT RUN.


### #136 regression fixture correction

- Review of the three #135 separator assertions found they compared the literal characters `\\n` rather than an actual line feed. #136 corrects the Kotlin string escapes so the assertions exercise real newlines; production formatter behavior is unchanged.


### #137 safe HTML tag-regex quote-boundary audit (2027-01-01)

- PPRule safe-fragment block wrapping and non-img/a tag stripping now recognize quoted attribute values before accepting a tag-closing `>`. Attribute values containing `>` no longer leak suffix fragments into visible text; tag names require a whitespace, slash, or closing-angle boundary.
- Regression source covers mixed-case names, multiline attributes, single/double quoted greater-than characters, non-block tag stripping, and tag-name prefix collisions. Ordinary Legado formatter regexes remain unchanged.
- Source only; Kotlin/JUnit, Gradle, Android and real WebView/Canvas remain NOT RUN.


## 2027-01-01｜#138 WAP 可执行节点与安全片段注释边界

- 两条生产路径边界已核实：Web/WAP `BadcatWapPageParser.extractSafeNovelContentHtml` 直接返回供 Canvas 解析；Legado JS/raw-response 单独调用 `BadcatPpRuleEvaluator.extractSafeNovelContentHtml`，后者原本已拒绝 script/style。WAP parser 的拒绝名单此前缺少 script/style，现已补齐，防止其被直接送入 Canvas。
- WAP 回归源码覆盖完整与未闭合 script/style 均 fail-closed；普通未闭合段落由 Jsoup 修复后仍能保留正文，避免把安全的容错 HTML 与 raw-text 可执行节点混为一谈。
- PPRule formatter 原注释正则无法跨行且会在注释内 `>` 提前终止。现仅对 PPRule 安全片段使用 DOT_MATCHES_ALL 注释规则，删除完整多行注释和未闭合注释的剩余片段；普通 Legado formatter 仍使用既有注释正则，兼容行为不变。
- 新增 HtmlFormatter 回归源码覆盖多行注释、`>`、未闭合注释及正文保留。未修改图片、链接、文档锚点投影或 JS/raw-response 的安全门禁。
- 本轮为源码静态审查与回归源码更新；Kotlin/JUnit、Gradle、Android、真实 WebView/Canvas、JS 书源端到端均 NOT RUN。没有访问停用服务器/外部网站、没有触发 CI 或修改 workflow，没有修改原版 APK/DEX/原始数据。

## #139 Jsoup special-text containers and comment projection (2027-01-01)

- Static call-chain review reached CssChapterContentParser.htmlToReadableContent. Canvas explicitly removes noscript while the Web/WAP and Legado JS/raw-response safe PPRule gates did not previously reject it. The gates now independently fail closed for noscript/xmp/noembed/noframes/plaintext/template rather than allowing content to be silently discarded or interpreted outside the supported Canvas model.
- Both separate paths now have regression source for the unsupported containers and nested script/style-looking content. Comment fixtures containing literal <script> markup remain inert and retain ordinary novel text.
- The PPRule-only formatter now strips comments before recognizing block tags. This prevents comment-contained fake <p>/<div> tags from injecting paragraph separators. Ordinary Legado formatter defaults remain unchanged.
- Source review and regression-source changes only. Kotlin/JUnit, Gradle, Android, real WebView/Canvas, and JS-source end-to-end remain NOT RUN.

## #140 SVG/MathML and image-resource projection boundary (2027-01-01)

- The current Canvas chapter model does not represent SVG/MathML vector or formula trees. Web/WAP and Legado JS/raw-response PPRule gates independently reject svg/math; the generic Canvas HTML entry also returns UNSUPPORTED_RULE rather than flattening these nodes into plain text.
- Picture/source responsive candidate selection is not represented; the PPRule gate rejects source nodes while ordinary img continues through the native image-anchor path.
- WAP DOM image URLs previously bypassed the strict image-source policy applied to JS/raw-response PPRule. WAP now calls the same bounded resolver to canonicalize safe relative HTTP(S) URLs and reject javascript/file/credential-bearing and unsupported SVG data URLs before handing the fragment to Canvas.
- Regression source added for both PPRule paths, direct Canvas HTML parsing, and WAP image URL validation/canonicalization. Kotlin/JUnit, Gradle, Android, real WebView/Canvas, and real-source end-to-end remain NOT RUN.

### #140 post-commit resource-attribute correction

- A final consumer-path review confirmed Canvas also reads `img[data-url]`; the shared PPRule image normalizer now validates and removes `data-url` alongside the other lazy-load attributes. WAP regression source covers both safe canonicalization and a javascript-valued data-url rejection.
- This is a same-task correction; tests remain source-only and unexecuted.

## #141 lazy image candidates and Canvas resource identity (2027-01-01)

- Canvas image anchors store a single sourceUrl. PPRule image normalization now selects in the fixed order data-original → data-src → data-url → src, writes the validated canonical value to src, and removes lazy attributes so the downstream Canvas parser consumes the exact same URL.
- Non-empty srcset/data-srcset now fail closed because the current Canvas model cannot select responsive candidates based on viewport/media conditions; candidate strings and descriptors are not treated as one URL.
- Regression source covers priority, normalized src to Canvas imageAnchor identity, and responsive-candidate rejection in the shared helper and WAP path. A post-commit source review added the required `assertTrue` test import; tests remain unexecuted.


## #142 Legado image URL options in PPRule projection (2027-01-01)

- Pinned upstream `AnalyzeUrl.paramPattern` separates the URL from a comma + JSON-object suffix. The native reader keeps the full source expression for `LegadoPageImageOptionsParser` and `ImageProvider`/AnalyzeUrl; the chapter parser additionally extracts a string `click` value as metadata.
- The shared PPRule image normalizer previously validated the entire attribute value as a URI. It now validates only the URL portion, requires a JSON object, checks the click value shape, and preserves the complete option suffix after URL canonicalization. No option script is evaluated during purification.
- WAP Canvas projection only carries the canonical URL and cannot preserve the original request option context. It therefore rejects any option-bearing image anchor rather than silently dropping options; click-bearing anchors remain unsupported there. The independent Legado JS/raw-response path retains the complete expression for its downstream reader/request owner.
- Regression source added for multi-field option retention, URL/click separation, WAP fail-closed projection, and malformed/non-object/invalid-click rejection. Kotlin/JUnit, Gradle, Android, real WebView/Canvas and JS-source end-to-end remain NOT RUN.


## 2027-01-01｜#143 RawNovelHtml image options / cache / preview

- RawNovelHtml single/batch envelopes preserve the HTML payload string. BookContent applies the safe PPRule projection before persisting chapter HTML; FileChapterContentCache stores/restores image anchor \`sourceExpression\` and \`imageClickScript\`; the batch-cache path re-parses the saved HTML in SourceChapterContentService before exposing chapter anchors.
- The native image option parser now reads known scalar layout fields independently from nested JSON request fields, so \`headers\`/\`body\` objects no longer invalidate \`style/width/click/reviewCount\`. This is a compatibility extension over the pinned TextChapterLayout Map<String,String> behavior; the upstream AnalyzeUrl request contract itself remains unchanged.
- Image preview now calls ImageProvider with the complete source expression and loads the book-scoped cached file, rather than issuing a plain-URL Glide request that loses URL-option request context. Click script resolution falls back to the chapter anchor metadata when the layout column has no click field.
- Image option owners: layout fields are consumed by LegadoPageImageOptionsParser; HTTP request fields are routed by AnalyzeUrl/SourceRequestFactory/OkHttpSourceRequestClient; origin/serverID remain in request metadata; text/WebView-only fields do not have a binary image consumer and are rejected when active. Unknown future fields, non-POST body, unsupported method and active WebView/bodyJs/webJs options fail closed. WAP Canvas still rejects option-bearing anchors because it cannot carry the full request context.
- Regression sources cover raw envelope identity, file/batch cache anchor restoration contract, nested option parsing, preview cache route and unsupported option rejection. Kotlin/JUnit, Gradle, Android, WebView, Canvas and real JS-source end-to-end remain NOT RUN.

## 2027-01-01｜#145 图片缓存请求身份与生命周期

- `BookHelp.getImage(book, src)` 的路径包含书籍缓存目录及完整 `src` 表达式摘要；UrlOption 后缀不同（method/headers/body 等）会形成不同缓存文件身份。
- 原下载锁注册表按 src 建键并在 owner 完成时无条件删除，等待者可能仍持有旧 Mutex，导致第三个请求创建第二把锁。现在 `ImageDownloadLockRegistry` 在锁获取前登记引用，最后一个 owner/waiter（包括取消的等待者）退出后才回收，并按书籍缓存绝对路径隔离。
- `ImageCacheFence` 以全局、book-folder、image-path 三层版本在等待锁前捕获并在获锁后复核，拒绝清缓存、单书清理、单图删除或目录迁移之后的排队旧请求及迟到写入；写入仍使用 AtomicFile。更新目录、清理目录与版本推进在 BookHelp owner 锁内串行。
- 新增 JVM 回归源码覆盖锁共享/回收、跨书籍并行、全局/单书/单图失效与旧 snapshot 拒绝；测试未运行。未新增原版 DEX 证据，未访问外站或服务器。

## 2027-01-02｜第五类 #146 PPRule 首段缩进与 Unicode 空白投影

- 第一层 #662 的失败报告显示 PPRule inline-only 片段在剥除标签后没有 leading block separator，第一段缺少全角缩进；Canvas readable-content projection 仅按 `isWhitespace()` 修剪行首/行尾，U+3000 未被识别，导致全角缩进与空白段落进入正文。
- PPRule 专用 formatter 现在确保首行具有既定段落缩进；通用 `formatKeepImg`/Legado 普通格式路径不改变。Canvas HTML text projection 同时识别 `isWhitespace()` 与 `isSpaceChar()`，将 Unicode 空格视为行边界空白。
- 现有测试保留原断言。chapter-end document-anchor offset 的 1 UTF-16 unit 差异仍未修复，需下一轮单独分析；其余第一层失败仍按各自调用链处理。
- 源码修改待第一层重新运行；未据此宣称 PPRule 或真实 WebView 已通过。


## 2027-01-02｜第五类 #149：修复 PPRule formatter Kotlin 调用语法

- 第一层 #664 与 WebView E2E #13 均在 `HtmlFormatter.kt:68` 因 `ensureLeadingParagraphIndent` 被放在 `formatKeepMedia(...)` 右括号外而 Kotlin 语法失败；两条任务均未进入测试执行。
- 已将命名参数移入 `formatKeepMedia(...)` 参数列表，保留 PPRule 专用首段缩进逻辑；现有 `HtmlFormatterTest` 覆盖首段缩进、注释边界、块分隔和锚点偏移。
- 新 SHA 的第一层及 WebView E2E 结果必须以 Actions 实际报告为准；源码修复不代表测试通过。未访问停用服务器/外站，未修改原版 APK/DEX/原始数据或 workflow。


## 2027-01-02｜#147 PPRule 首段缩进与 Canvas 块锚点偏移修正

- 第一层 #667 中 ppruleBlockTagMatchingDoesNotConsumeTagNamePrefixes 证实首段缩进逻辑将未知自定义标签也当作 inline fragment；现在只对已知 inline 元素应用 PPRule 首段缩进，sectional 等未知标签不再被误缩进，真正的 span 等 inline-only 内容仍保留缩进。
- ppruleBlockSeparatorsKeepCanvasAnchorAndMediaOffsetsAligned 暴露 pre 末尾与后续段落锚点间少一个 UTF-16 separator；Canvas parser 的块边界列表现已包含 pre。
- Unicode 空白投影仍由既有 isWhitespace + Character.isSpaceChar 处理；需在新 SHA 的单测结果中确认连续 br/空白段落是否仍失败。当前未宣称通过。

- #147 回归断言校准：HtmlFormatter 图片 UrlOption 属性按 Jsoup 解码后的 src 值验证，避免把合法 HTML 属性转义（&quot;）误判为请求表达式丢失；原始请求表达式内容仍须完整保留。

- #147 继续修复：当 PPRule formatter 已将 HTML 投影为纯文本时，Canvas parser 之前走仅替换 NBSP 的 fallback，绕过 HTML 分支的 Unicode 空白修剪。新增 plainTextToReadableContent，对纯文本投影按 Unicode 空白修剪并折叠空白行；目标是让 inline/块级段落都不把全角缩进写入正文。
- WAP production-chain 的两个源码契约已按当前实现校准：身份规则失效后由 generatedRule=null/非空门禁阻止旧规则重新注入；章节目录门禁通过 snapshot?.chapters?.singleOrNull 精确确认 TOC 归属。没有放宽 Host/URL/TOC 安全条件。
