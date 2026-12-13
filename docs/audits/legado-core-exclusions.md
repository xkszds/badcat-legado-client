# Legado Core Phase 2 — Audit Exclusions Index

Pinned upstream: LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.

Purpose: record compatibility areas already compared against the pinned source so they are not repeatedly re-audited. “No current delta” means static source comparison found no new mismatch; it does not mean tests passed. Regression sources remain unverified until an authorized first-layer run.

Reopen an entry only when the pinned upstream changes, current-main code changes in its scope, a focused current-HEAD test fails, or a concrete runtime defect is reported.

## Corrected in 1105–1127 — validation pending

The following source changes and focused regression cases are now present, but no Gradle/test run has verified them.

| ID | Scope | Current disposition |
|---|---|---|
| FIX-CSS-1105 | Default SourceRule root leaf and empty intermediate selector result | Corrected in 1105; focused tests added, not run. |
| FIX-CSS-1107 | SourceRule href/src suffix extraction | Default and explicit @CSS: suffixes now read raw href/src attributes; non-SourceRule CSS URL resolution remains unchanged. Focused tests not run. |
| FIX-HEADER-1105 | BaseSource source-header JSON typed parse strictness | Corrected in 1105; focused tests added, not run. |
| FIX-TYPE-1105 | AnalyzeUrl type synthetic StrResponse metadata | Corrected in 1105; 1107 adds redirect/original-URL regression. Tests not run. |
| FIX-URL-1106 | SourceRequestFactory ordinary URL canonicalization and TOC credential URL resolution | Ordinary URLs now store parsed HttpUrl canonical form; legacy %uXXXX text is retained. TOC tests now expect upstream-preserved user-info. Tests not run. |
| FIX-TOC-1107 | TOC chapter URL credential preservation and error wording | Credential-bearing chapter URLs now have regression coverage; stale credential-free error message removed. Tests not run. |
| FIX-URL-1108 | WebUrlResolver non-HTTP scheme URL canonicalization | Removed non-upstream generic URL() shortcut; file URLs now canonicalize through URL(base, relativePath). Regression source updated, not run. |
| FIX-URL-1109 | AnalyzeUrl UrlOption typed Gson fields and duplicate-field semantics | boxed Integer nextInt coercion, StringJsonDeserializer primitive/object/array coercion, Long typed validation, whole-object fallback and invalid earlier retry/Long duplicate handling now match pinned Gson 2.14. Focused tests added; not run. |
| FIX-CSS-1110 | AnalyzeByJSoup ElementsSingle index whitespace and integer parsing | ASCII-only trim/space handling, plus-sign rejection, numeric overflow exceptions, bracket exclusion marker spacing and SourceRule collection raw-whitespace handling now match pinned findIndexSet behavior. Focused tests added; not run. |
| FIX-URL-1111 | AnalyzeUrl UrlOption nullable Long nextLong coercion | serverID/webViewDelayTime now use the pinned Long.parseLong → Double.parseDouble → Long round-trip behavior, including upstream boundary acceptance; fractional values still invalidate the whole options object. Focused tests added; not run. |
| FIX-URL-1124 | AnalyzeUrl Android Base64.DEFAULT explicit padding validation | Rejects two `=` characters after a complete four-character tuple (for example `AAAA==`); Android decoder is in state 0 after a complete tuple and rejects padding there. The valid two-padding case is limited to a two-symbol tail. Added focused `LegadoBase64DataUriTest` regressions for `AAAA==` and `YWJj==`; source/test commits b30f14d/f34f8e0. | Corrected; Gradle/tests not run. |
| FIX-URL-1125 | AnalyzeUrl data URI predicate call-chain parity | The earlier `matches()` change was incorrect: `AnalyzeUrl.getByteArrayIfDataUri()` uses `AppPattern.dataUriRegex.find()` directly; `StringExtensions.isDataUrl().matches()` is a separate helper, not this path. 1127 restored `find(...) != null`; the real-LF regression now expects prefix capture, matching upstream. Commits 1e2ead5/4dec659 supersede 8beca9f/78881d9/d0fa685 for this predicate; test-name clarification 93fb918. | Corrected in source/test; Gradle not run. |
| FIX-URL-1112 | AnalyzeUrl UrlOption Any LONG_OR_DOUBLE finite-number semantics | Direct Any fields recursively reject non-finite numbers and validate every duplicate occurrence in source order as pinned GSON does, invalidating the whole options object; JSON-string headers remain on the separate MapDeserializerDoubleAsIntFix path. Focused tests added; not run. |

## Deferred / authorized current-HEAD validation pending execution

| ID | Scope | Current disposition |
|---|---|---|
| DEFER-DNS-01 | IPv4-mapped IPv6 dnsIp acceptance | Deliberately deferred by user; do not reopen without direction. |
| VERIFY-HTTP-01 | Redirect Cookie header, authenticated HTTP proxy CONNECT, cancellation during decompression | Reopened by Run #459: the historical proxy CONNECT and gzip-cancellation tests failed on the old Run #459 HEAD. Registration 1116 adds explicit active-Response closure during cancellation in addition to `Call.cancel()`; Gzip remains source-only and unverified. Proxy fixture history: 1118 still expected reactive unauthenticated-then-authenticated CONNECT; 1119 corrects this because OkHttp invokes `proxyAuthenticator` with synthetic `OkHttp-Preemptive` 407 before HTTPS CONNECT, so Basic credentials should appear on the first CONNECT. The current regression asserts that first CONNECT header and returns 200 before the deliberately closed fixture fails TLS; 1120 corrects the response literal to actual CRLF bytes. No current-main Stage 1 rerun; neither proxy nor gzip may be marked passed. | Current-main focused validation pending. |


## Audited — no new delta found in current Phase 2 source review

| ID | Scope | Existing implementation / evidence | Status |
|---|---|---|---|
| EX-HTTP-01 | HTTP status, redirect handling, duplicate response headers and final response URL | AnalyzeUrl/OkHttp response path; registrations 0939, 0943 and current transport regression sources. | Static parity review; tests not run. |
| EX-HTTP-02 | Retryable status codes, retry count, no retry for transport IO exceptions, closing discarded responses | awaitResponseWithRetry() and shouldRetryHttpResponse(); registrations 0920, 0989, 1054. | Static parity review; tests not run. |
| EX-HTTP-03 | XML declaration insertion, bodyJs order and StrResponse metadata for ordinary text responses | SourceHttpGateway text path; registration 1002 and XML/bodyJs regression sources. Binary type metadata is separately reopened/fixed in 1105. | Static parity review; tests not run. |
| EX-HTTP-04 | XML Content-Type recognition expression | Shared fixed-upstream regex and response handling; registration 1002. | Static parity review; tests not run. |
| EX-URL-01 | Request method normalization and binary HEAD-to-GET mapping | SourceRequestFactory / OkHttpSourceRequestClient; registrations 0923 and 1054. Binary response metadata is separately handled by 1105. | Static parity review; tests not run. |
| EX-URL-02 | POST Content-Type exact-key lookup, blank-body handling, form-vs-JSON/XML shape checks | LegadoUrlParameterEncoder and request-body creation; registrations 1037 and 1056. | Static parity review; tests not run. |
| EX-URL-03 | UrlOption field parsing, JSON-string headers strictness, WebView delay metadata and call-parameter gate | LegadoUrlResolver / SourceRequestFactory; registrations 1088, 1094, 1099, 1102. Source BaseSource.header is distinct and fixed in 1105. | Static parity review; tests not run. |
| EX-RULE-01 | SourceRule dynamic expansion, capture groups, @get / @put order and replacement timing | Parser/preparer and scalar/list pipeline; registrations 0960–0973 and 1053. | Static parity review; tests not run. |
| EX-RULE-02 | NativeObject / LinkedTreeMap shortcut identity and scalar/list result shapes | LegadoInitialPayload fast paths and typed JSONPath callbacks; registrations 0958–0973 and 1095–1096. | Static parity review; tests not run. |
| EX-RULE-03 | Dynamic XPath collection pipeline vs static convenience entry point | LegadoCollectionPipelineEvaluator and XPathRuleEvaluator; static entry point intentionally does not replace full collection path. Run #459 failed four XPath native-collection tests. Three used `boolean()` / `string()`, which are not registered by the pinned JsoupXpath 2.5.3 `Scanner`; current main now uses supported native Boolean (`1=1`) and String (`'Alpha'`) expressions. The fourth repeated `@xpath:` on the second `||` branch even though upstream selects the mode only on the outer SourceRule; current main now uses a raw XPath branch. These are test-contract corrections, not confirmed production XPath defects. Current-main Stage 1 evidence is still pending. | Historical failures explained; corrected test inputs await current-main validation. |

| EX-URL-04 | AnalyzeUrl query/form parameter encoding, charset and escape mode | Compared pinned `AnalyzeUrl.encodeParams`, `NetworkUtils.encodedQuery/encodedForm`, and `EncoderUtils.escape` with `LegadoUrlParameterEncoder`. Safe-character sets, valid-percent recognition, first-`=`/ampersand splitting, UTF-8/explicit charset handling, legacy UTF-16-code-unit escape mode, empty segments, query/fragment ordering, and POST body shape checks match the pinned contract. Focused `LegadoUrlParameterEncoderTest` cases cover these boundaries. | Static parity review; tests not run. |
| EX-REGEX-01 | AnalyzeByRegex getElement/getElements stages and SourceRule replacement | Compared pinned `AnalyzeByRegex.getElement/getElements` and `AnalyzeRule.replaceRegex` with `LegadoRegexElementEvaluator`. Intermediate stages concatenate full matches; final scalar returns first match plus capture groups (nullable optional capture preserves upstream NPE), collection returns every row and maps null captures to empty strings; SourceRule paths do not apply local resource caps; replacement fallback/replaceFirst behavior matches upstream. Focused `LegadoRegexElementEvaluatorTest` cases cover stage chaining, no-match, captures, optional-null captures, uncapped SourceRule execution, and replacement fallback. | Static parity review; tests not run. |

| EX-RULE-04 | AnalyzeByJSoup typed payload parsing and XML/HTML root construction | Compared pinned `AnalyzeByJSoup.parse(Any)` and `SourceHtmlParser.parseSourceHtml` with the typed-payload overloads `CssRuleEvaluator.evaluateFromPayload/evaluateElementNodesFromPayload` (not the distinct `evaluateElementNodes(SourceDocument)` entrypoint, separately fixed in 1123): native Jsoup Element and element-backed JXNode identity are retained; non-element JXNode/other payloads stringify then parse; XML declarations use the XML parser; ordinary HTML uses the pinned self-closing-tag TagSet. Existing `CssRuleEvaluatorTest` covers XML parsing, native Element/JXNode identity, and other-object string parsing. | Static parity review; tests not run. |
## Historical failure-report handling

Stage 1 Run #456 (Actions ID 49059591829) ran against 7cd507d51a844c8ba639468e355a0155e42e0b81; current main at the 1105 audit start was 88eccda0bc318307b3df6f98efaefc4e62e5d50f, 330 commits ahead. Its 45 failed tests are historical evidence, not a current-main test result. Several named cases have since been removed or had their expected semantics corrected; the concrete 1105 CSS/header/type differences and 1106 URL canonicalization/TOC user-info differences above were reopened from current source plus pinned-upstream comparison. Proxy/redirect/cancellation cases remain unverified rather than being marked passed. Do not use this index to claim Phase 2 completion.
