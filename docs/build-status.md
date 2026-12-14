## Chapter redirect destination cycle guard (2026-11-17)

- Integrated the redirect-destination regression into the active implementation without replacing its current cache, script-runtime, or existing chapter tests.
- The service records the post-redirect URL identity before parsing the next-page URL; a next link back to that destination must return a typed parse failure after one HTTP request.
- The standalone branch was based on an older file snapshot; its complete source/test/docs blobs must not overwrite newer active-branch implementations.

## Pagination URL identity hardening (2026-11-16)

- Added a shared pagination identity helper that strips URL fragments before loop detection. TOC pending-page deduplication also compares fragment-free identities.
- Added chapter and TOC regressions where only the fragment changes between the redirect's final URL and the next-page link; both must fail with a typed parse error after exactly one request.
- Implementation commits: `47f8cd3f4ee2` (identity helper), `df60dbfe3ef8` (chapter service), `1888f0d52d2b` (TOC service). Regression test commits: `35de54fad493` (chapter) and `bbd49679b375` (TOC).
- Run [#43828525378](https://github.com/xkszds/badcat-legado-client/actions/runs/43828525378) for `bbd49679b375` passed contract tests, bounded Rhino host tests, and Android Debug APK assembly; artifact upload completed. Artifact: 4,723,309 bytes, SHA-256 `42c7da1a07078276f7e045a756e44e825e6a1875d28a3aea6b4db35fdb1de42e`. GitHub Actions was still in post-job cleanup at last poll.
- Run [#43828479790](https://github.com/xkszds/badcat-legado-client/actions/runs/43828479790) for the TOC implementation also completed successfully; artifact 4,723,305 bytes, SHA-256 `60bfe6db723d95774ce428db9121d23bdfc2f36bf84fb907a14022a5178fbc0b`.
- This validates the automated contract suite and APK assembly, not real-device installation/runtime, full Legado compatibility, original Badcat UI parity or original purification parity.

## Latest implementation update (2026-11-16)

- Corrected chapter-content pagination page accounting: redirect request aliases and final URLs are tracked for cycle detection, while the safety limit counts only successfully parsed content pages. The implementation already uses a separate `pageCount`; this update adds a regression fixture proving two pages that each redirect still fit a two-page limit.
- Regression test commit: `825c2d5aae8b`; GitHub Actions run [#43827758043](https://github.com/xkszds/badcat-legado-client/actions/runs/43827758043) completed successfully, including contract tests, bounded Rhino host tests, Android Debug APK assembly and artifact upload.
- Artifact: `badcat-legado-debug`, 4,722,660 bytes, SHA-256 `111d6605081ad2e472438b0f092ea6da258417c3cb8e528464f754bdc96c56e9`.
- The initial test commit `01b5e2c74597` failed because the expected test string encoded newline characters incorrectly; the assertion was corrected in `825c2d5aae8b`. A follow-up diagnostic assertion commit `86b152506bdc` also passed CI (run [#43827995701](https://github.com/xkszds/badcat-legado-client/actions/runs/43827995701)); its artifact is 4,722,658 bytes, SHA-256 `ecf62f2e3c7f90727cd317ee4da0b8bd02670ac346b1ea11e2e6a23b1864bea6`.
- The documentation commits were also built successfully: run [#43828065748](https://github.com/xkszds/badcat-legado-client/actions/runs/43828065748) for `0f4e49fe74e1` (4,722,655 bytes; SHA-256 `81fad054258b16727d840fc96e325b0d7963eb191840bb1e9cdf57df40968499`) and run [#43828086379](https://github.com/xkszds/badcat-legado-client/actions/runs/43828086379) for `46369d43a5c5` (4,722,657 bytes; SHA-256 `9b5000591af0e3ba19275029282849f5d75f9d14e6f4a02f496bd46de5f1d137`). Both completed successfully.
- This validates automated contract tests and APK assembly only. Physical-device installation/runtime, complete Legado compatibility, original Badcat UI parity and original purification parity remain unverified.

## Latest implementation update (2026-11-16)

- Chapter-content pagination now records each successful HTTP response's final redirect URL as a visited pagination identity. A subsequent next-page link targeting that canonical URL is rejected as a cycle before issuing a duplicate request.
- Added a regression fixture where the chapter request redirects to `/canonical-chapter` and the parsed next-page link points back to that final URL; the expected behavior is a typed `PARSE` failure after exactly one HTTP request.
- Implementation commit: `6fd9cae85d8f`; regression test commit: `8f8d51e9b823`.
- GitHub Actions runs #43826998580 and #43827018055 both completed contract tests and Android Debug APK assembly and uploaded `badcat-legado-debug` artifacts. At the last poll, both jobs were still in post-job cleanup, with no failed steps reported.
- Run #43827018055 artifact: 4,722,555 bytes, SHA-256 `a7cef2a8ccb206dd9fe7f80773c8843058103b86c9d8461404bf01354e06c6ca`.
- This confirms CI contract tests and APK assembly only. It does not confirm installation, runtime behavior on a physical device, full Legado rule compatibility, original Badcat UI parity, or original Badcat purification parity.


## Latest implementation update (2026-11-15)

- Hardened Legado book-source JSON import and local persistence: strict UTF-8 decoding, a 5 MiB limit measured in encoded bytes, chunked document reads, and matching bounds on local catalog reads/writes. Added regression coverage for malformed UTF-8, multibyte Chinese input and oversize documents.
- CI passed with Debug APK artifacts for commits `818047a7`, `1e4a660a` and `32604f47`. Runs for `c17501f6`, `cf85c715` and `cd227524` have also produced Debug APK artifacts; their GitHub Actions cleanup steps were still running at last inspection.
- Extended the CSS extraction subset with `@ownText` and `@tag`, with regression tests authored in commits `c41b6d55` and `b15c95a4`. Those newest selector changes still require CI confirmation.
- These are source-level and CI build checks only. No real device install/acceptance, full Legado AnalyzeRule runtime, original Badcat UI restoration, or original Badcat purification parity is claimed.

## Latest CI diagnosis (2026-11-15)

- Inspected the failed GitHub Actions job logs for run `43705149699`. The job failed during `android-actions/setup-android@v3`: that action invoked `sdkmanager tools`, and the current Android SDK repository reports `Failed to find package 'tools'`. The Gradle setup, contract tests, Rhino artifact preflight and APK assembly were all skipped; this run says nothing yet about whether the Rhino JAR is present.
- Replaced the deprecated Android SDK setup action with explicit configuration of the Android SDK preinstalled on the GitHub-hosted runner, locating its command-line tools and adding platform-tools to `PATH`; SDK platform/build-tools installation now uses `sdkmanager --sdk_root` directly.
- This is a CI setup correction only. The new workflow commit must run before the next failure point can be diagnosed. No APK has been built or uploaded.
## Latest implementation update (2026-11-15)

- Hardened the existing GitHub Actions Android build workflow with an explicit preflight for the pinned Legado HtmlUnit/Rhino fork JAR. It checks the expected path and 1,900,654-byte size, then verifies the Git blob SHA-1 (`d240cdd66f5269ed33da53cde7e4e690cee6e162`) with `git hash-object`. This is deliberately identified as a Git blob SHA-1, not a SHA-256.
- The workflow file exists and is configured for pushes/PRs to `main` plus manual dispatch. The latest queried commit still has no associated workflow run or status checks; adding the preflight does not itself run CI.
- The expected JAR remains absent from the repository. No successful Gradle build, device validation or APK is confirmed.
## Latest implementation update (2026-11-15)

- Extended the development reader's book-level bookmark picker with a per-book management action: select a bookmarked chapter, then open its saved position or delete that chapter's bookmark. Deletion removes only the selected source/book/chapter key; the automatic last-read position and other chapter bookmarks remain intact.
- The manager is derived from the currently loaded TOC and existing single-bookmark-per-chapter storage. It is not a full multi-anchor bookmark database and does not reproduce the original Badcat bookmark screen.
- Verified the edit paths by source inspection only. No Gradle compilation, automated tests, device validation, CI result or APK generation is confirmed.
## Latest implementation update (2026-11-15)

- Added a book-level bookmark picker to the development reader's TOC screen. It lists chapters that have saved per-chapter bookmarks; selecting one opens that chapter and restores its explicit bookmark offset after content is laid out.
- The feature reuses the existing source/book/chapter-isolated bookmark keys. It remains a single bookmark per chapter and does not provide text anchors, bookmark editing, or the original Badcat bookmark UI.
- This change is code-reviewed by source inspection only. No Gradle compilation, automated test run, device validation, CI result, or APK generation is confirmed.
## Latest implementation update (2026-11-15)

- Added per-chapter bookmarks to the development reader. A user can save the current vertical reading offset and jump back to that bookmark; bookmark keys are isolated by source ID, book URL and chapter URL, so different books and chapters do not overwrite one another. The existing automatic last-read scroll position remains separate from the explicit bookmark.
- This is a single saved bookmark per chapter in the prototype ScrollView, not a multi-bookmark manager, text-anchor bookmark or original Badcat bookmark UI. No Gradle compilation, automated tests, device validation or APK generation is confirmed.

## Latest implementation update (2026-11-15)

- Added persistent reader display settings to the development reader: line spacing can be adjusted from 1.0× to 2.0×, and the background can cycle between white/day, warm sepia and dark themes. Text size, line spacing and theme are stored in the existing reader preferences and reapplied when the reader opens.
- These controls style only the prototype TextView/ScrollView reader. They do not reproduce Badcat's original reader settings panel, system brightness control, page-turn gestures, or per-book profiles. No Gradle compilation, tests, device validation or APK generation is confirmed.

## Latest implementation update (2026-11-15)

- Added per-chapter reading-position persistence to the development reader. The current ScrollView offset is saved when leaving the reader and before chapter navigation; each position is keyed by source ID, book URL and chapter URL using URL-safe Base64, then restored after the newly loaded chapter has been laid out. Switching chapters therefore restores that chapter's own last position rather than reusing the previous chapter's offset.
- This is scroll-position restoration for the current TextView/ScrollView prototype only. It does not provide paragraph anchors, pagination/page-turn gestures, background/line-spacing/brightness controls, or the original Badcat reading UI. No compilation, tests, device validation or APK generation is confirmed.

## Latest implementation update (2026-11-15)

- Extended the development reader with TOC-based previous/next chapter navigation, persistent last-read chapter URL, a book-detail `继续上次阅读` entry, and adjustable 14–32sp text size persisted across sessions. Progress keys use URL-safe Base64 of the source ID and book URL to avoid ordinary hash collisions. Chapter navigation is only available when the current chapter URL matches an entry in the fetched TOC.
- The reader still uses a plain selectable `TextView` in a `ScrollView`; it does not yet preserve intra-chapter scroll position, implement swipe/page-turn gestures, or match Badcat's original reading UI. Reading progress is chapter-level only.
- Changes are source edits only. No Gradle compilation, automated test run, device validation, or APK generation is confirmed.

- Extended the development search flow: search result rows now open `SourceBookActivity`, which requests book detail and TOC through `ReadingEngine`; selecting a chapter opens `SourceChapterActivity`, which fetches and displays chapter text. Both activities are registered as non-exported. This is an end-to-end UI path for the currently supported engine subset, not the original Badcat UI or a complete Legado reader.
- The reader currently displays extracted text only; paging/next-chapter navigation, typography controls, bookmarks, offline caching and the original reading gestures are not implemented. `chapterContent()` currently passes a URL-only chapter descriptor, so source-specific title fallback is handled in the UI.
- No live source fixture, Gradle build/test, CI/device validation or APK is confirmed.

- Added `SourceSearchActivity`, a minimal development search workflow: it loads enabled imported sources with a configured `searchUrl`, lets the user select a source and enter a keyword, invokes `ReadingEngine.search()` on a worker thread, and displays candidate metadata or typed errors. Registered it in the manifest and added a launcher-shell entry. This is not the original Badcat search UI.
- Declared `kotlinx-coroutines-android` directly in the app module because the Android host screens use coroutine APIs; the engine search call itself is run off the UI thread.
- Scope remains deliberately bounded: CSS parser subset and limited URL template evaluation only. Sources depending on unsupported `@js`, advanced Legado rules, or missing selector definitions may fail. No live source fixture, Gradle build, test execution, CI/device validation or APK is confirmed.

- Added a minimal `SourceSearchActivity` that loads enabled imported sources with a nonblank `searchUrl`, lets the user choose a source and enter a keyword, calls `ReadingEngine.search()` off the UI thread, and displays parsed candidate metadata/errors. Added a launcher-shell entry and manifest registration. This is a development validation screen, not the original Badcat search UI.
- Search remains limited to the implemented CSS parser and bounded URL-template path. Sources requiring unsupported `@js`, advanced Legado rules, or missing rule definitions will not work as in full Legado. No live source fixture, network test, Gradle build, device validation or APK is confirmed.

- Added `BadcatReadingEngineFactory` as the Android composition root: it creates one durable `FileBookSourceCatalog`, `BookSourceSearchUrlResolver`, a shared per-source-aware gateway, and the search/detail/TOC/chapter-content services behind `SourceReadingEngine`. Chapter-text purification remains an explicit injection and defaults to identity until Badcat's real rules are ported.
- `MainActivity` now constructs this engine graph at launch without changing the temporary screen layout or claiming the original Badcat UI has been restored. The factory exposes its catalog instance for import/export and source-management UI to share.
- This is dependency composition, not yet a user-facing search workflow. No Gradle build, tests, CI/device validation or APK generation is confirmed; the pinned HtmlUnit Rhino fork JAR remains a build blocker.

- Fixed the multi-source evaluator isolation hazard in the shared HTTP gateway: it now supports a per-request evaluator provider receiving the exact `BookSource` passed to `execute()`. The Android factory exposes `create()` for shared service graphs and retains `forSource()` for intentionally single-source graphs.
- Added a gateway regression test that sends requests for two distinct source IDs through one gateway and asserts the evaluator sees the matching source each time. This guards against capturing source A's runtime context for source B.
- This addresses source-context selection only; it does not add full Legado source bindings or wire the engine into the launcher/search UI. Tests are authored but not executed. No Gradle build, CI/device validation or APK generation is confirmed.

- Added `BookSourceSearchUrlResolver`, the concrete `SearchUrlResolver` for imported source metadata. It returns the configured `searchUrl` without prematurely substituting or encoding `{{key}}`; the HTTP gateway remains responsible for bounded template expansion before URI parsing/encoding.
- The resolver rejects disabled sources, blank keywords, missing search URLs and unsupported `@js` syntax. Added four contract tests for those cases and preservation of the raw template.
- This fills the missing search-URL resolution contract, but does not yet constitute an end-to-end Android search screen: the app still needs a source-aware engine composition path and UI wiring. The current gateway factory is source-scoped, so a single shared service graph must not reuse one source's evaluator for other sources.
- Tests are authored but not executed. No Gradle build, CI run, device validation or APK generation is confirmed. The pinned HtmlUnit Rhino fork JAR remains missing.

## Latest implementation update (2026-11-15)

- Added `BadcatSourceHttpGatewayFactory` as the Android-side composition entry point. It constructs a source-scoped gateway with the bounded Rhino embedded-template adapter and the OkHttp transport, while allowing the transport and script runtime to be injected for tests/host configuration.
- The factory opts into only the `{{...}}` URL-template subset and the string `key` binding. It does not enable `@js`, `bodyJs`, WebView, Java host objects, login/session services or full Legado AnalyzeUrl bindings. Directly constructed gateways remain fail-closed by default.
- This is a composition entry point, not evidence that the app's launcher/search UI calls it. `MainActivity` remains a temporary validation shell; no end-user search flow is wired.
- No Gradle build/test, CI run, device validation or APK generation has been performed. The pinned HtmlUnit Rhino fork JAR remains missing and blocks a verified build.

## Latest implementation update (2026-11-15)

- Connected the bounded `{{...}}` evaluator to `SourceHttpGateway` as an explicit opt-in dependency. The gateway expands expressions before URL resolution and query/form encoding, passes the search keyword as `key`, and aborts before transport on evaluator failure. The default gateway still rejects unresolved templates.
- Added an Android adapter that bridges the pinned bounded Rhino runtime to the template contract with only the string `key` binding. No Java host objects, HTTP, cookies, cache, login, proxy, or WebView bindings are exposed. The search service now forwards its keyword to the gateway so the template path can be used end to end when the host explicitly injects the adapter.
- Added gateway regression cases for fail-closed default behavior, Unicode/space key expansion before percent-encoding, and no network request after script failure. Corrected the template result conversion fallback for other primitive values.
- This is a narrow embedded-template path, not full Legado AnalyzeUrl: `@js`, `<js>`, `@result`, `page`/ `baseUrl` and shared host bindings, `js`/`bodyJs`, WebView, login/session and other host services remain unsupported. The Android adapter is available but is not yet wired into the app's active search construction path.
- No Gradle tests/build, CI run, device validation or APK generation has been performed. The pinned HtmlUnit Rhino fork JAR remains missing from the repository and is still a hard build blocker.

## Latest implementation update (2026-11-15)

- Repaired the URL encoder character-set definitions and aligned the query allowlist with the pinned Legado `NetworkUtils` bitset and `AnalyzeUrl` `RFC3986` codec. The query path preserves valid already-encoded strings; otherwise it percent-encodes with the configured charset. The form path retains the upstream `&` / first-`=` splitting and `URLEncoder`/`escape` branches.
- Integrated request preparation into `SourceRequestFactory` after source headers and URL-option headers are merged. GET/HEAD and other non-POST methods encode query parameters; POST text bodies become form fields only when no effective `Content-Type` is present and the body is neither JSON nor XML. Raw Unicode/space query values are encoded before `URI` resolution.
- Added resolver and request-factory regression cases for Unicode query values, GET encoding, POST form encoding, JSON bodies and explicit content types. Existing script-bearing URL rules remain rejected; embedded `{{...}}` evaluation is not yet connected to this pipeline.
- A standalone Kotlin compiler smoke harness passed eight checks covering UTF-8/GBK query encoding, form splitting, existing/malformed escapes, `escape`, GET/POST preparation, and explicit content type. The repository's Gradle/Kotlin test suite, full Android build, CI, device validation and installable APK remain unverified.

## Latest implementation update (2026-11-15)

- Added isolated `LegadoUrlParameterEncoder` matching the pinned upstream `AnalyzeUrl.encodeParams` and `NetworkUtils` behavior: RFC3986 query encoding, upstream already-encoded detection, form splitting at `&` and the first `=`, charset-specific encoding, and legacy `escape` handling.
- Added nine regression tests for safe query characters, UTF-8 and GBK encoding, literal/malformed percent sequences, form delimiters and empty segments, explicit charset re-encoding, escape mode, and invalid charsets. Tests are authored but not executed.
- Kept this encoder separate from `LegadoUrlResolver` and the template evaluator. URL preparation still does not orchestrate template expansion followed by GET-query/POST-form encoding, so JavaScript-bearing URLs remain fail-closed.
- Ran a standalone `kotlinc` smoke harness against a local copy of the isolated encoder: UTF-8/GBK query encoding, form splitting, existing/malformed percent escapes, escape mode, empty segments, and the query-safe set passed. This does not execute the repository's Kotlin test suite or compile the Android/Gradle project. No Gradle build, project test execution, CI success, device validation, or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Added isolated `LegadoEmbeddedUrlTemplate` and injected `LegadoEmbeddedScriptEvaluator` contracts. The helper processes complete `{{...}}` segments in order, passes only the search key, mirrors upstream null/string/integral-Double conversion and preserves surrounding literal text when an expression returns empty, leaves unmatched opening markers literal, and propagates evaluation failures without returning a partial URL.
- Added regression tests for multiple expressions, Unicode key input, null and integral numeric conversion, unmatched markers, and script failure. Tests are authored but not executed.
- Deliberately did not wire this helper into `LegadoUrlResolver` or search: upstream query/form encoding and already-encoded detection are not implemented yet. Existing script-bearing URLs continue to fail closed. No Gradle build, test run, CI, device validation, or APK is confirmed.

## Latest implementation update (2026-11-15)

- Added `docs/analyze-url-js-compatibility-gate.md` after re-reading the pinned upstream `AnalyzeUrl.kt`, `ScriptBindings.kt`, and `RhinoScriptEngine.kt`. It records the exact order of `@js`, embedded `{{...}}`, page tokens, URL-option parsing, and query/form encoding; it also records the upstream primitive conversion rules and why the current string-only sandbox is not yet safe to wire into search.
- Confirmed that upstream embedded JavaScript receives `key` plus additional host bindings, and that query/form encoding happens after expression evaluation. The current adapter exposes neither the complete binding model nor the exact encoding pipeline, so script-bearing URL rules remain fail-closed.
- This is a source-level compatibility audit only. No runtime behavior was enabled, and no Gradle build, tests, CI run, device validation, or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Added `LegadoRhinoSandbox` inside `:legado-rhino`: string-only host bindings, bounded script/binding sizes, primitive-only return values, and a coroutine timeout enforced through the upstream Rhino instruction observer.
- Added Android `RhinoSourceScriptRuntime` implementing the platform-neutral `SourceScriptRuntime` contract. It maps parse/unsupported/timeout outcomes and propagates caller cancellation. It deliberately does not expose Java/Android services, HTTP, cookies, cache, or WebView objects.
- Important build dependency correction: the pinned `org.htmlunit:htmlunit-core-js:5.3.0-legado.4` fork is **not** a Maven Central release. Upstream stores it in `third_party/maven`; the local Maven repository and POM metadata are now configured. The required JAR (1,900,654 bytes; upstream Git blob SHA `d240cdd66f5269ed33da53cde7e4e690cee6e162`) is not yet in this repository because the available GitHub integration cannot transfer binary blobs. The project must not substitute stock HtmlUnit 5.3.0, which lacks the pinned Legado fork changes. This missing JAR is a hard build blocker.
- Script execution is not yet wired into `LegadoUrlResolver`/search URL expansion. Full `AnalyzeUrl` compatibility still requires the source model, headers/login/cookies/proxy, URL options, HTTP semantics and reviewed host bindings. Existing JS-bearing URL rules remain rejected.
- No Gradle build or tests were run. No CI success, device validation, or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Added the pinned Legado Rhino runtime as a separate Android library module `:legado-rhino` and wired it into the app build. All 18 upstream Kotlin source files were copied from `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`, including the class-shutter, wrap-factory, context and execution-gate code.
- Added the upstream Legado GPL-3.0 license and attribution. Also preserved the HtmlUnit Rhino dependency's MPL-2.0, Apache-2.0, source provenance, NOTICE and diff records under `third_party/htmlunit-core-js-5.3.0-legado.4/`. Original Oracle/Rhino source headers remain unchanged.
- Added the module's direct dependencies at upstream-pinned versions and included it in the app. This is a build integration step only: no Legado host bindings, AnalyzeUrl compatibility layer, or source-JS execution path is active. Existing fail-closed behavior must remain until security and compatibility tests are implemented.
- No Gradle build or test was run here. GitHub currently reports no commit status or workflow run for this revision. No device validation or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Vendored all 18 Kotlin source files from LegadoTeam/legado `modules/rhino` at pinned revision `330e606c4d57e08adc056ff8ab7a4132c784da9`, including `RhinoClassShutter`, `RhinoWrapFactory`, context handling and script engine implementation.
- Added an Android library module `:legado-rhino` with upstream-pinned dependencies (HtmlUnit Rhino 5.3.0-legado.4, coroutines 1.11.0, OkHttp 5.4.0, AndroidX Collection 1.6.0), included it in settings, and added it as an app dependency.
- Added the upstream GPL-3.0 license and third-party attribution. The upstream Kotlin sources are vendored; this is not yet a complete Legado source-rule integration. No host bindings or JS source-rule execution have been enabled. The app must continue to fail closed for JS until that work and security tests are complete.
- No Gradle build or test was run in this environment; no CI success, device validation, or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Expanded the pinned Rhino integration audit with the exact upstream Android-library configuration, four direct dependencies and versions, and the complete 18-file Kotlin runtime inventory. This confirms the class-shutter/wrap-factory protections are part of the module and must not be omitted.
- No runtime source has been copied into the app yet; no JavaScript capability has been enabled. This update is source inventory and integration planning only.

## Latest implementation update (2026-11-15)

- Added `docs/legado-rhino-integration-audit.md` after inspecting the pinned upstream `AnalyzeUrl`, `RhinoScriptEngine`, `ScriptBindings`, `RhinoContext`, `RhinoClassShutter` and `RhinoWrapFactory` sources. It records why the Maven Rhino artifact alone is insufficient and the exact security, binding, encoding, licensing and regression-test gates required before enabling source JavaScript.
- This is an upstream source audit and integration specification, not a Rhino implementation. JavaScript rules remain fail-closed; no build, CI, device test or APK is confirmed.

## Latest implementation update (2026-11-15)

- Corrected error classification for unsupported static URL-option HTTP methods: a syntactically valid but unimplemented method (for example DELETE) now returns `UNSUPPORTED_RULE`, while malformed option data continues to return `INVALID_SOURCE`. Updated the regression expectation accordingly.
- Earlier charset-validation note is superseded by the 2026-12-02 parameter-charset correction: Legado URL-option `charset` is used only for query/form parameter encoding (while keeping the nonstandard `escape` mode fail-closed at the URL boundary), while response text is decoded from the HTTP Content-Type charset. It is not a response-decoding override.
- Tests are authored but not executed. No compile, CI run, device test or installable APK is confirmed.

## Source audit correction (2026-11-15)

- A follow-up source review found a compile-blocking stale reference in `LegadoUrlResolver`: the resolver's result constructor still referenced local `dnsIp` and `type` values after those options had been changed to fail closed. Removed the stale constructor arguments and removed the unused fields from `LegadoResolvedUrl`, so the contract no longer implies those unsupported transport features are available.
- This is a static source correction only. The project has not been compiled and the regression suite has not been executed; additional compile issues may remain.

## Latest implementation update (2026-11-15)

- Removed a misleading charset compatibility path: the transport previously accepted Legado's `escape` response mode but decoded the bytes as UTF-8. The URL resolver and shared request factory now reject this mode explicitly until the actual Legado escape decoder is implemented.
- Added resolver- and factory-level regression tests for this unsupported mode. Ordinary JVM-supported charsets remain validated and passed to the transport.
- Tests are authored but not executed. No compile, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Tightened the static URL resolver so the base and final resolved address must be absolute HTTP(S) URLs with a host and no embedded credentials; this catches unsafe addresses before they reach the request factory.
- Closed a silent-compatibility gap: `dnsIp`, `resolveIp` and `type` were previously parsed into metadata but never applied by the HTTP transport. They now return explicit `UNSUPPORTED_RULE` instead of appearing to work. Retry values above the transport's 0–5 limit are rejected during URL resolution.
- Added regression tests for unsafe base/final URLs, unsupported transport options and excessive retry values. Tests are authored but not executed; no compile, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Added validation at the shared request-factory boundary for transport options: retry count is limited to 0–5, timeout must be positive and fit the transport's supported millisecond range, and response charset names must be recognized (with Legado's explicit `escape` mode retained).
- Added regression tests for excessive retries, zero/oversized timeouts and invalid charset names. This prevents malformed imported source options from reaching OkHttp as late runtime failures.
- Tests are authored but not executed. No compile, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Hardened the shared HTTP request factory: only absolute HTTP/HTTPS URLs with a host and without embedded URL credentials are accepted. Header names are restricted to HTTP token characters, and header values containing CR/LF or disallowed control characters are rejected before transport creation.
- Added regression tests for non-HTTP schemes, relative URLs, credential-bearing URLs, CRLF header injection and invalid header names. Corrected Kotlin character escape literals during source review.
- Tests are authored but not executed. No compile, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Added method validation at the shared `SourceRequestFactory` boundary, so callers cannot bypass the URL resolver's transport-method allowlist by constructing requests directly. Supported methods are GET, HEAD, POST, PUT, PATCH, PROPPATCH and REPORT; unsupported methods return `UNSUPPORTED_RULE` before transport creation.
- Added a regression test for direct factory rejection of DELETE.
- Tests are authored but not executed. No compile, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Added `UnsupportedSourceScriptRuntime` as an explicit fail-closed default for hosts that have not integrated the pinned Legado Rhino runtime. It returns `UNSUPPORTED_RULE` and never echoes script text as if it were an evaluated result.
- Added a coroutine-based contract test for the fail-closed behavior. This is a safety boundary, not a Rhino implementation; JavaScript-bearing book sources remain unsupported.
- Tests are authored but not executed. No compile, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Aligned the static Legado URL-option method allowlist with the methods already implemented by the shared HTTP transport: GET, HEAD, POST, PUT, PATCH, PROPPATCH and REPORT. This removes an avoidable mismatch where the URL resolver rejected body methods the transport could already execute.
- Added regression tests for PUT/PATCH/PROPPATCH/REPORT forwarding and explicit rejection of DELETE, which is not implemented by the transport.
- Tests are authored but not executed. No compile, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Added disabled-source regression tests for the TOC and chapter-content entry points. Together with the existing search and book-detail cases, the tests now exercise the shared source-enabled gate across all four reading operations; the fake transport fails immediately if any disabled operation reaches HTTP.
- Tests are authored but remain unexecuted. No compile, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Expanded `LegadoUrlResolverTest` with regression cases for the `@js` URL form and the `js`, `bodyJs` and `webView` request options. Each case asserts an explicit `UNSUPPORTED_RULE` result, guarding against accidentally forwarding script-bearing source rules as ordinary URLs.
- These are authored regression tests only; no local Gradle installation/wrapper is available in this environment, so they have not been executed. No build, CI run, device test or APK is confirmed.

## Latest implementation update (2026-11-15)

- Centralized the enabled-source gate in `SourceReadingEngine.findSource`, so disabled sources are rejected consistently for search, book-detail, TOC and chapter-content operations rather than relying only on the HTTP gateway. Search still rejects blank keywords and blank resolved URLs before requesting.
- Added a regression test that verifies a disabled source cannot enter the book-detail request path; the existing search test verifies the URL resolver is not called for a disabled source. Tests are authored, not executed.
- Reviewed the pinned Legado Rhino artifact metadata: upstream uses an HtmlUnit Rhino fork (`org.htmlunit:htmlunit-core-js:5.3.0-legado.4`) plus Legado-specific context, bindings, class shutter and execution guards. Adding only the Maven artifact would not reproduce those safety/runtime semantics, so JavaScript URL evaluation remains disabled instead of introducing an unreviewed permissive script engine.
- No Android search UI or executable full Legado runtime is wired. No compilation, CI run, device test or installable APK is confirmed.

## Latest implementation update (2026-11-15)

- Hardened `SourceReadingEngine.search`: blank/whitespace-only keywords are rejected before source lookup; disabled sources are rejected before the URL resolver or HTTP service can run; blank resolved URLs are rejected before network access.
- Added unit-test cases proving disabled sources do not invoke the resolver and blank keywords are rejected before resolution. Tests are authored but have not been executed.
- Verified the pinned upstream Legado `AnalyzeUrl.kt` at commit `330e606c4d57e08adc056ff8ab7a4132c784da9`: `{{...}}` expressions are evaluated as JavaScript with `key` in the runtime bindings, before URL query/form encoding. Therefore a generic text substitution is not a faithful or safe implementation. Dynamic URL expressions remain unsupported until the pinned Rhino behavior and encoding pipeline are integrated.
- No search UI is wired to `SourceReadingEngine`; no compile, CI run, device test, or installable APK is confirmed.
## Latest implementation update (2026-11-15)

- Added per-source enable/disable controls to the temporary source catalog screen. Changes are persisted by `FileBookSourceCatalog.setEnabled`; the codec updates only the upstream `enabled` property and retains other JSON fields.
- Added a codec regression test for toggling the enabled flag while preserving unknown fields and nested search rules. The test is authored but has not been executed.
- The switch currently controls the catalog's enabled flag only. Search UI, source editing/deletion, and live source execution are not implemented. The temporary screen remains separate from the original Badcat UI.
- No compile, device test, CI result, or installable APK is confirmed.
## Latest implementation update (2026-11-15)

- Added a temporary Android `SourceCatalogActivity` with system document-picker import/export for Legado JSON, a local source list, and import/export result messages.
- Added a launcher entry into that screen and registered it in the manifest. The UI is explicitly a development utility screen, not a recreation of Badcat's original source-management UI.
- Import/export uses the durable `FileBookSourceCatalog`; the screen displays source names/IDs and now provides per-source enable/disable switches. The flag is persisted back into each source JSON while retaining unknown fields and nested rules. Source execution and search are not yet wired to this screen.
- These Android changes have not been compiled or exercised on a device. No CI run or APK is confirmed.
## Latest implementation update (2026-11-15)

- Added Android-host `FileBookSourceCatalog`: imports one Legado book-source JSON object or an array, merges by `bookSourceUrl`, persists the catalog in app-private storage through Android `AtomicFile`, exposes catalog entries through the existing `BookSourceCatalog` contract, and exports the stored entries as a Legado JSON array.
- Import validation is delegated to `LegadoBookSourceCodec`; full raw JSON is retained so unknown upstream fields survive round trips. The catalog stores source definitions only: it does not execute JavaScript, and it is not yet connected to the launcher or a source-management screen.
- The catalog implementation has not been compiled or tested. No CI run or APK is confirmed for this change.

# Build status

Last updated: 2026-11-15

## Latest implementation update

- Added `SourceReadingEngine`, a concrete orchestration adapter for the existing `ReadingEngine` contract. It connects source catalog lookup, injected search-URL resolution, search, book detail, TOC and chapter-content services; catalog failures are preserved and unknown source IDs return `NOT_FOUND`. Adapter tests cover catalog exposure and missing-source behavior.
- The adapter still requires a real persistent source catalog and a Legado-compatible search URL resolver to be supplied by the Android host. It is not yet wired into the placeholder `MainActivity` or the original Badcat UI.
- Corrected the `nextContentUrl` interpretation: it is same-chapter content pagination, not the next chapter. `ChapterContent.nextPageUrl` now reflects that distinction; chapter navigation remains the responsibility of the TOC.
- The chapter fetch service now accepts an injected `BookTextReplacement` and applies it only after chapter HTML has been parsed into novel text; replacement failures are returned as typed parse failures. Page HTML, catalog and video purification remain separate domains.
- Added `CssChapterContentParser` for the bounded CSS subset of Legado `ContentRule`: chapter body, optional title, and same-chapter next-page URL. HTML output is converted to readable text with script/style/iframe/noscript elements removed and paragraph/line breaks preserved.
- Added `SourceChapterContentService` to fetch all pages of one chapter through the shared HTTP gateway, follow `nextContentUrl` with cycle and 20-page guards, aggregate text, and apply the text-only replacement hook. Added tests for multi-page aggregation, next-link resolution, fallback title, and script-rule rejection.
- Explicit unsupported content features remain: `webJs`, `callBackJs`, JavaScript/interpolation, `sourceRegex`, `replaceRegex`, `payAction`, image decoding/style, content batching, and full upstream AnalyzeRule semantics. This is not yet full Legado content compatibility; ad purification remains a separate pipeline.
- Tests remain authored but unexecuted. No successful CI run or installable APK is confirmed.
- Added `CssTocParser` for the official Legado `TocRule` CSS subset: `chapterList`, `chapterName`, `chapterUrl`, and `nextTocUrl`. Chapter and next-page URLs are resolved against the response URL.
- Added `SourceTocService` to fetch TOC pages sequentially, follow extracted next-page links, prevent URL loops, cap pagination at 20 pages, deduplicate chapters by URL, and assign stable indices. Added tests for chapter extraction, relative URLs, pagination URL extraction, and script-rule rejection.
- TOC limitations remain explicit: no full AnalyzeRule, JavaScript/formatJs, volume/VIP/pay metadata, reverse-TOC preferences, or advanced pagination expressions. Tests are authored but not executed; no CI/APK result is available.
- Added `CssBookInfoParser` for the official Legado `BookInfoRule` field names (`name`, `author`, `intro`, `coverUrl`, `lastChapter`, `tocUrl`) using the current CSS selector subset. It resolves relative cover/catalog URLs, requires a parsed book name, and rejects unsupported script/template/replace expressions.
- Added `SourceBookDetailService` to fetch detail pages through the shared HTTP gateway, check HTTP status, and parse the result. `BookDetail` now exposes the parsed optional `tocUrl` for the subsequent TOC request.
- Added book-detail parser tests for field extraction, relative URLs, missing title, and script rejection. These tests are authored but not executed; the detail flow is CSS-only and does not yet implement full Legado `AnalyzeRule` or init/redirect behavior.
- Added a bounded CSS-only search result parser using the official Legado `SearchRule` field names (`bookList`, `name`, `author`, `intro`, `lastChapter`, `bookUrl`, `coverUrl`). It extracts each book card independently, resolves relative book/cover links, skips incomplete cards, and deduplicates by book URL.
- Added `SourceSearchService` to execute a caller-resolved search URL through the HTTP gateway, reject unresolved JavaScript/interpolation, check HTTP status, and pass successful responses to the CSS parser.
- Added parser tests for multiple cards, relative links, missing fields, duplicate URLs, and unsupported script rules. Tests are authored but not executed; URL keyword/script resolution and full Legado `AnalyzeRule` semantics remain unimplemented.
- Added `SourceHttpGateway` to connect the supported static URL resolver, source-header/request factory, and injectable HTTP transport into one executable request path. Disabled sources are rejected before network access; resolver/factory failures are returned without reaching the transport.
- Added gateway tests for page token resolution, static POST options/header merging, disabled-source rejection, and script-rule rejection. These tests are authored but have not been run.
- Wired resolved static Legado URL options through `SourceRequestFactory` into `SourceHttpRequest`, and through `OkHttpSourceRequestClient` into per-request read/call timeouts, redirect policy, bounded retry-on-I/O-failure (0–5), and explicit response charset decoding.
- POST bodies now honor an explicit `Content-Type`; otherwise JSON/XML-looking bodies get matching media types and ordinary form bodies default to URL-encoded form content.
- Added a factory test asserting that resolved method, headers, body, timeout, redirect, retry and charset fields reach the transport request.
- Still not implemented: Legado query/form percent-encoding rules, DNS IP override, binary/data URI `type`, URL-option JavaScript/bodyJs, WebView, and retry semantics beyond bounded transport I/O retries. The parsed DNS/type metadata is not executed by the transport.

- Added a deterministic Legado URL resolver based on the pinned upstream `AnalyzeUrl.kt`: relative URL resolution, numbered page-list tokens such as `<1,2,3>`, and static JSON URL options for method, headers, body, timeout, redirect policy, retry count, charset and DNS IP fields.
- Added resolver tests for relative/page URL handling, static POST options, malformed option JSON and explicit rejection of script-bearing URL rules.
- Important boundary: parsed timeout/redirect/retry/charset/DNS metadata is currently returned as a typed result but is not yet wired into the OkHttp transport. JavaScript URL templates (`{{...}}`, `@js`), `js`, `bodyJs` and WebView options are explicitly rejected until the pinned Rhino/WebView runtime exists; they are not sent as literal URL text.

- Added `OkHttpSourceRequestClient` using the pinned Legado baseline OkHttp 5.4.0.
- HTTP requests now support static source/request headers, GET/HEAD and body-bearing methods, redirect following, final URL/status/headers/content type/body capture, configurable connect/read/write timeouts, and an 8 MiB default response limit.
- Added an in-memory cookie jar isolated by source ID. It respects cookie domain/path/secure/expiry matching; the existing per-source `enabledCookieJar` flag disables cookie storage and sending for that request.
- Added cookie-jar unit tests for domain/path/secure scoping and isolation between sources.
- Added `SourceRuleResolver.evaluateStage` and `SelectorLegadoRuleRuntime` to connect nested stage JSON to selector primitives when each field's selector mode is explicitly configured.
- These changes are committed to the connected GitHub repository. No successful test/build run has been observed; the latest commit has no reported workflow runs or status checks.

## Added

- Android application module and manifest; launcher remains a temporary build-validation shell.
- Kotlin/JVM integration contract module and JDK 21 toolchain.
- Kotlin 2.4.20 and Android Gradle Plugin 8.13.2 aligned with the pinned Legado upstream baseline.
- Legado book-source JSON import/export codec retaining full raw source JSON and mapping core metadata, URLs, headers, cookie flag, JS fields and nested explore/search/book-info/TOC/content rule JSON.
- Purification-domain interfaces that keep novel text replacement, page-ad filtering, catalog cleanup and video rules separate.
- Request-settings factory for static source headers and case-insensitive request overrides.
- Bounded rule-expression tokenizer and combination evaluator for `&&`, `||` and `%%`.
- CSS, JSONPath and XPath selector primitives, plus an explicit selector dispatcher.
- Nested source-stage rule object resolution and selector-only runtime adapter.
- GitHub Actions workflow intended to run contract tests and assemble a debug APK.
- Pinned upstream Legado commit and GPL-3.0 license/notice documentation.

## Important limitations

- The selector runtime is deliberately partial. It does not yet implement the full upstream `RuleAnalyzer`, embedded `{$...}` interpolation, regex suffixes, all Legado parser modes, chained rule grammar or replacement semantics.
- The HTTP adapter handles static headers and HTTP only. It does not yet evaluate Legado URL templates, request JS, source login scripts, custom encodings, or all upstream request options.
- Cookie persistence is currently in-memory only; it is lost when the process exits. It is source-isolated but not yet integrated with a persistent Android cookie store.
- There is no Rhino/JavaScript runtime, complete search/detail/TOC/content orchestration, or end-to-end source fixture against a live book source.
- Original Badcat UI/navigation has not yet been migrated into the new Android app. The current launcher is not a replica of the original UI.
- Badcat's actual purification rules/behavior have not yet been ported; only separated contracts exist.
- The original APK remains a read-only reference. No shell/signature/native protection bypass or patching has been performed.
- Only the upstream GPL-3.0 license text has been copied so far; upstream runtime source is not yet vendored. Any later distribution of incorporated Legado code must meet GPL-3.0 source and notice obligations.

## Verification status

- Unit tests have been authored for codecs, request settings, selectors, rule combination, source-stage dispatch and cookie matching, but have not been executed in this environment.
- Latest implementation commit before this status update: `91b2a1cd23921e77240cb572412322879823d554`.
- GitHub Actions query for that commit returned no workflow runs; combined commit status returned no checks. This is not a passing build.
- No installable APK has been produced, downloaded or installed.
- No Gradle wrapper is committed; the workflow provisions Gradle 8.14.4 when it runs.

## Next engineering steps

1. Add exact Legado query/form encoding semantics and decide/implement supported DNS/data-URI options; then integrate the pinned Rhino runtime before enabling JavaScript URL templates.
2. Implement the actual Legado rule mode parser, replacement pipeline and safe Rhino initialization/bindings.
3. Build the end-to-end search, book-detail, TOC and chapter-content flow on top of the transport and rule runtime.
4. Port original Badcat UI/navigation and purification behavior without changing its established interaction structure.
5. Run CI, fix compiler/test failures, then produce and install a candidate APK for device validation.


## Latest verified build (2026-11-15)

- Workflow run: [#43719899764](https://github.com/xkszds/badcat-legado-client/actions/runs/43719899764)
- Commit: `a89b7d494f16b7b7d587f95e649dc711a9f3aa96`
- Contract unit tests: passed (including the large-timeout regex regression).
- Bounded Rhino replacement host tests: passed.
- Android debug APK assembly: passed.
- Artifact upload: passed; `badcat-legado-debug`, 4,714,869 bytes (artifact expires 2026-11-29).
- Physical-device installation, live source compatibility, original Badcat UI parity, original purification parity and release signing: not verified/completed.


## 2026-11-30 API 28 emulator acceptance gate added

- Added a GitHub Actions step after Debug APK upload using an Android API 28 x86_64 emulator. It installs `app/build/outputs/apk/debug/app-debug.apk`, launches the exported launcher activity, and checks that the app process starts.
- This is a reproducible emulator install/launch smoke test, not a substitute for physical-device acceptance, UI screenshot parity, or full search-to-reading regression.
- The first run on the new workflow revision is pending; do not mark API 28 runtime acceptance complete until the emulator step itself passes.


## 2026-11-30 API 28 emulator boot diagnosis and retry

- The first emulator-gate run was [#46386179700](https://github.com/xkszds/badcat-legado-client/actions/runs/46386179700), on commit `59e7b3f7acdbc74c2c6f7476a09bd938461f4102`.
- Contract tests, pinned Rhino artifact verification, bounded Rhino host tests, Debug APK assembly and APK artifact upload all passed. The API 28 emulator step failed before the APK install command ran.
- Root cause is explicit in the emulator log: the hosted Linux runner had no hardware CPU accelerator; the action launched the emulator with `-accel off`, and the emulator exited with `Software CPU emulation (-accel off) is not supported`. ADB consequently never saw `emulator-5554`; this is an emulator infrastructure/launch configuration failure, not an app crash.
- Corrected the workflow to opt into the emulator's TCG software CPU backend via `ANDROID_I_WANT_MY_TCG=yes`, explicitly disable unavailable Linux hardware acceleration, and allow up to 900 seconds for boot (18-minute step timeout).
- The retry must pass its emulator step before API 28 emulator install/launch acceptance is marked complete. Even a passing emulator smoke remains separate from physical-device, UI parity and full reading-flow acceptance.
- Debug artifact from the failed run remains available: 5,398,514 bytes, SHA-256 `0faeba49573acb20578eccc1311a0ffaf0f4cea5a405dae84d93ed2fd4a0f262`. It is a Debug APK, not a release build.


## 2026-11-30 API 28 emulator retry: boot passed, launch script shell failure

- Retry run [#46388854143](https://github.com/xkszds/badcat-legado-client/actions/runs/46388854143) successfully booted the API 28 x86_64 emulator using TCG software emulation; the log reports `sys.boot_completed=1` and `Emulator booted`.
- The Debug APK install command ran. The step then failed in the launch-check loop with `/usr/bin/sh: Syntax error: end of file unexpected (expecting "done")`. This is a shell-script compatibility issue in the action's script runner, not an emulator boot failure or demonstrated app crash.
- Replaced the multi-line shell loop with a simple POSIX-compatible delay, `pidof | grep` process assertion and package-version check. The next run must confirm install and launch before the API 28 gate is closed.


## 2026-11-30 API 28 emulator and live-source batch — run #46390203541

- Current tested commit: `df4b284a217ee0bf7a9b0bbe797c6ea7f2af5c3d`; workflow run [#46390203541](https://github.com/xkszds/badcat-legado-client/actions/runs/46390203541) completed with overall conclusion `success`.
- Contract unit tests, pinned Rhino artifact restore/integrity verification, bounded Rhino host tests, Debug APK assembly and artifact upload all passed.
- **API 28 x86_64 emulator install/launch smoke passed.** The TCG-backed emulator reached `sys.boot_completed=1`; `adb install -r` returned `Success`; launcher intent was sent; after 3 seconds `pidof app.badcat.client` returned PID `3149`; package reported `versionName=0.1.0-integration`. This confirms process startup in the emulator only. It does not verify UI parity, sustained stability, reading flow or a physical device.
- Live source regression: Feisuzhong/Bixiange passed a GBK POST search → detail → paginated TOC → chapter-content flow. Pinshuzhai passed search → detail → TOC (1,650 chapters) → chapter content (3,116 chars).
- Imported Nyasama endpoint smoke: 3/5 named checks returned usable search results. This is partial compatibility, not blanket source support.
- Public source probe: 14 GET attempts produced 8 non-empty HTTP 200 responses. Several responses still yielded zero parsed result rows or no matching title; 0 static POST candidates were exercised in that sweep. A non-empty HTTP response is not counted as a working source.
- Uploaded 235-source corpus sample: 1/4 selected source candidates completed search → detail → TOC → chapter content (精华书阁). The other three failed: 唐三中文 and 零零小说 timed out; 笔趣阁fun returned HTTP 404. The best-effort CI step is configured not to fail the whole workflow for these live-source failures, so the overall green workflow must not be read as a 4/4 corpus pass.
- Branch comparison at this check: `main` remains at `26bb1ce0a5f9ff23289271994913d5c13fc06675` (see branch comparison below); working branch is 40 commits ahead and 0 behind. Main remains untouched.
- Remaining gates: physical-device installation/regression, original Badcat page-by-page UI parity, full Legado AnalyzeRule/AnalyzeUrl and JS-host compatibility, complete Badcat purification migration, broader source corpus coverage, GPL corresponding-source delivery, release signing and reproducible Release build.


## 2026-11-30 final verification — run #46393352622

- Tested HEAD: `6a01bc8a75ef4c98006066dc5bf8facefeca941a`; GitHub Actions run [#46393352622](https://github.com/xkszds/badcat-legado-client/actions/runs/46393352622) completed with conclusion `success`.
- Contract tests, pinned Rhino artifact restore/integrity checks, bounded Rhino host tests, Debug APK assembly/upload, API 28 emulator install/launcher-process smoke, and the live-source probe steps all completed successfully at the workflow-step level.
- Downloaded and inspected the uploaded 235-source corpus report (artifact `badcat-uploaded-corpus-live-reading-report`, 951 bytes). Result: **1/4** candidates completed the four-stage flow. 精华书阁 passed search → detail → 20 TOC entries → chapter content (1,459 chars). 唐三中文 and 零零小说 each timed out on search after three attempts; 笔趣阁fun returned HTTP 404 on search.
- Critical test-scope limitation: the 235-source script `.github/scripts/live-uploaded-source-reading-smoke.py` uses Python `urllib` + BeautifulSoup with copied selector snippets. It does **not** invoke the Android/Kotlin `SourceReadingEngine`, the in-app OkHttp transport, or the Rhino host. It is a live website/rule-shape probe only, not an Android Legado engine end-to-end test. The two named live-source smoke scripts must likewise not be presented as client-engine acceptance without verifying their implementation path.
- Branch comparison against `main`: 42 commits ahead, 0 behind. `main` remains at `26bb1ce0a5f9ff23289271994913d5c13fc06675`; no merge was performed.
- Remaining gates: actual Kotlin/Android engine fixture-driven search → detail → TOC → content tests; broader imported-source compatibility; physical-device acceptance; original Badcat UI parity; complete upstream AnalyzeRule/AnalyzeUrl and JS host; complete original purification behavior; GPL corresponding-source delivery; reproducible Release build and signing.


## 2026-11-30 Kotlin reading-engine fixture verification — run #46397701274

- Tested HEAD: `7e4021a9a3b22f85a20702a22966efebc29e912a`; Actions run [#46397701274](https://github.com/xkszds/badcat-legado-client/actions/runs/46397701274) completed with conclusion `success`.
- Contract tests passed with the new `SourceReadingEngineHttpFixtureTest`. It drives the actual platform-neutral reading orchestration through `SourceHttpGateway`, `SourceRequestFactory` and production `OkHttpSourceRequestClient` into a JDK loopback HTTP server. Verified stages: search, detail, two-page TOC, paginated chapter content, static source header and session cookie propagation.
- Pinned Rhino artifact restore/integrity, bounded Rhino host tests, Debug APK assembly/upload, and API 28 emulator install/launcher-process smoke also passed for this same commit. The live-source workflow steps completed, but remain best-effort external probes rather than client engine acceptance; see the 235-source 1/4 result above.
- Fixture boundary: CSS selector fixtures only; no full Android UI, no physical-device test, and no redirect/static URL-option/Rhino-binding end-to-end coverage in this fixture. Overall CI success is not Release approval.
- Next test increment: cover redirects and credential stripping, static method/body/charset/timeout URL options, and actual bounded Rhino bindings in the same deterministic local fixture.
- Branch compare: 46 ahead / 0 behind; `main` remains `26bb1ce0a5f9ff23289271994913d5c13fc06675` and was not modified.


## 2026-11-30 Rhino real-OkHttp regression and API 28 retry — run #46402672181

- Tested HEAD: `1c18858e82f5f09d75fffbdb4bb725b8e654845a`; Actions run [#46402672181](https://github.com/xkszds/badcat-legado-client/actions/runs/46402672181) completed with conclusion `success`.
- Contract tests, pinned Rhino JAR restore/integrity, Rhino extension-source restore, bounded Rhino host tests, Debug APK assembly/upload, and API 28 emulator install/launch all passed.
- Inspected uploaded JUnit XML rather than relying only on the workflow conclusion: `BadcatSourceHttpGatewayFactoryAjaxTest` passed all 4 tests (0 failures/errors), including `staticUrlOptionsReachRealOkHttpPostCharsetAndRedirectPolicy` and `boundedRhinoJavaAjaxUsesRealLoopbackOkHttpTransport`. `RhinoSourceScriptRuntimeTest` passed all 68 tests (0 failures/errors).
- API 28 emulator log confirms APK installation returned `Success`, the launcher-process assertion passed, and package metadata reported `versionName=0.1.0-integration`. This remains an emulator startup smoke, not physical-device or UI/reading-flow acceptance.
- Debug artifact `badcat-legado-debug`: 5,398,509 bytes; artifact ZIP SHA-256 `80965508c13467c8e01783c116f48a0c5cbb7d293752eb6f50ecfe688fbaa2d9`. Unit-test report artifact ID: `15371845787`.
- Best-effort external source probes are not an app-engine acceptance gate. The uploaded 235-source corpus again completed only 1/4 selected candidates; the other three failed at search (two timeouts, one HTTP 404). The probe uses Python `urllib` + BeautifulSoup and copied rule snippets, not the Android/Kotlin engine, OkHttp host or Rhino runtime.
- Branch compare after this tested HEAD: 53 commits ahead / 0 behind. `main` remains `26bb1ce0a5f9ff23289271994913d5c13fc06675`; no merge was performed.
- Remaining gates: extend deterministic Kotlin engine coverage for redirect/credential-boundary behavior and actual runtime binding integration; broader imported-source compatibility; physical-device acceptance; original Badcat UI and purification parity; GPL corresponding-source delivery; reproducible Release build and signing.


## 2026-11-30 complete reading-flow redirect fixture — run #46405687670

- Tested code HEAD: `40b40abc13befe78e2e1e42390d30aa6fe2bc872`; [Actions run #46405687670](https://github.com/xkszds/badcat-legado-client/actions/runs/46405687670) completed with workflow conclusion `success`.
- The deterministic `SourceReadingEngineHttpFixtureTest` now routes the search result to `/book/redirect`; the fixture returns HTTP 302 to `/book/1`. The complete search → detail → paginated TOC → paginated chapter flow passed through production `OkHttpSourceRequestClient`. The recorded request sequence includes both redirect hops at search/detail resolution, then both TOC pages and both chapter pages; source header and per-source CookieJar assertions passed.
- Contract unit-test Gradle task, pinned Rhino artifact restore/integrity, Rhino extension-source restore, bounded Rhino host tests, Debug APK assembly/upload, and API 28 emulator install/launcher startup all passed.
- Downloaded JUnit XML: `BadcatSourceHttpGatewayFactoryAjaxTest` 4 tests, 0 failures/errors; `RhinoSourceScriptRuntimeTest` 68 tests, 0 failures/errors. The integration-contract Gradle task also completed successfully; its report is not included in the uploaded app-unit-test report ZIP.
- API 28 emulator: APK install returned `Success`; `pidof app.badcat.client` returned a process; package reported `versionName=0.1.0-integration`. Emulator smoke only, not physical-device/UI acceptance.
- Debug artifact `badcat-legado-debug`: 5,398,513 bytes; artifact ID `15371399794`; ZIP SHA-256 `d9f46df7101d61cf1bca57423b7e118109e615431f07394d59c0bbd9f760f8d4`.
- Best-effort live probes did not establish broad compatibility: uploaded 235-source corpus completed 1/4; the other three failed at search (two timeouts, one HTTP 404). Other public probes also encountered 403, 404, 444, timeout and redirect-loop responses. These scripts use Python `urllib`/BeautifulSoup and copied rule snippets, not the Android/Kotlin app engine. Their step wrappers are best-effort, so workflow green does not mean the probes all passed.
- Branch remains isolated from `main`; no merge or main update. Remaining gates include full Legado AnalyzeRule/AnalyzeUrl semantics and source compatibility, original Badcat UI/purification parity, physical-device regression, GPL corresponding-source delivery, reproducible Release build and signing.

## 2026-11-30 imported Kotlin live-source trace — run #46426593731

- Tested HEAD: `07229fc1511b9cf602a780d192670318f45ea5ba`; [Actions run #46426593731](https://github.com/xkszds/badcat-legado-client/actions/runs/46426593731) completed with overall workflow conclusion `success`.
- Contract tests, pinned Rhino artifact restore/integrity, Rhino extension-source restore, bounded Rhino host tests, Debug APK assembly/upload, and API 28 emulator install/launcher-process smoke passed.
- The opt-in Kotlin production-engine live-source suite actually executed all 3 tests and **all 3 failed**. Its workflow step is best-effort/continue-on-error, so the overall green workflow must not be interpreted as live-source success. JUnit XML: 3 tests, 0 skipped, 3 failures, 0 errors.
- 唐三中文 failed at the search transport stage before parsing: `GET http://www.xtangsanshu.com/s.php?ie=utf-8&s=&q=%E5%89%91%E6%9D%A5`, configured retry count 1, default connect timeout 20 s, aggregate elapsed 40,475 ms, root cause `SocketTimeoutException: Connect timed out`.
- 零零小说 failed at the search transport stage before parsing: `GET https://www.00shu.la/modules/article/search.php?q=%E5%89%91%E6%9D%A5`, configured retry count 1, default connect timeout 20 s, aggregate elapsed 41,699 ms, root cause `SocketTimeoutException: Connect timed out`.
- 笔趣阁fun endpoint probe returned HTTP 404 for `GET https://www.bqg.fun/search.php?searchkey=%E5%89%91%E6%9D%A5`; response body begins `404 - Not Found`. This is an endpoint/source-configuration failure, not a parser exception. A later public source snapshot marks 笔趣阁fun as “搜索失效” and says the site is down pending recovery; its newer saved search rule uses POST `/ss/`, but that snapshot also records the source as broken. Do not silently substitute this rule or claim the site is fixed.
- These are still counted as source-compatibility failures. The two timeout cases did not receive HTTP response bodies, so they cannot validate selector or JavaScript parsing. Current evidence does not justify a parser code change for those failures. Keep investigating transport reachability and verified alternate source endpoints; do not relabel them as passing or simply waive them.
- The new request trace records request method, URL, User-Agent, configured retry count, aggregate elapsed time, HTTP status/failure and exception cause chain. A follow-up increment adds a production `OkHttpSourceRequestClient` per-attempt observer and a deterministic 503 → 200 retry test; see the run #46429456686 verification section below.
- Debug artifact: `badcat-legado-debug`, artifact ID `15381911873`, 5,402,669 bytes (artifact ZIP SHA-256 `e5fdfc89a5d7a8fe890cab8b1219e8ecd3187599504138cdd382d683c1a16464`). API 28 emulator success is startup smoke only, not physical-device/UI/reading-flow acceptance.
- Branch remains isolated; no merge to `main`. Full Legado AnalyzeRule/AnalyzeUrl compatibility, broad source-corpus pass, original Badcat UI/purification parity, physical-device acceptance, GPL corresponding-source delivery and signed reproducible Release remain open.


## 2026-11-30 per-attempt HTTP retry diagnostics — run #46429456686

- Tested HEAD: `3eb2e8068ade638769402c21aed926f44ef37507`; [Actions run #46429456686](https://github.com/xkszds/badcat-legado-client/actions/runs/46429456686) completed with workflow conclusion `success`.
- The contract unit-test Gradle task passed, including the new loopback retry regression: first response HTTP 503, second response HTTP 200; the observer reports both actual attempts with attempt numbers, elapsed milliseconds and status codes. The test verifies attempts `[1, 2]`, statuses `[503, 200]` and nonnegative per-attempt duration.
- Pinned Rhino artifact integrity/source restore, bounded Rhino host tests, Android Debug APK assembly/upload and API 28 emulator install/launcher-process smoke all passed.
- Downloaded the Kotlin live-source report artifact (ID `15383279007`) and inspected both its log and JUnit XML. All 3 live-source tests still failed; this step is best-effort and does not fail the overall workflow:
  - 零零小说: two actual connection attempts, `22,211 ms` and `20,034 ms`; both `SocketTimeoutException: Connect timed out`; total HTTP time `42,679 ms`.
  - 唐三中文: two actual connection attempts, `20,421 ms` and `20,021 ms`; both `SocketTimeoutException: Connect timed out`; total HTTP time `40,695 ms`.
  - 笔趣阁fun: one actual attempt, HTTP `404` after `19,698 ms`; response body is the server's `404 - Not Found` page.
- The observer confirms the configured retry count of 1 means **two wire attempts**. Both timeout sources fail before receiving an HTTP response and before parser execution; their parser compatibility is therefore still unverified. The BQG endpoint is a confirmed HTTP endpoint failure, not a parser failure. All three remain open source-compatibility failures; no parser change or alternate domain is justified by this evidence.
- Debug APK artifact ID `15384692283`, 5,404,609 bytes; artifact ZIP SHA-256 `1f729440b63cd602321038753420a46c9041c873b86eb1d227b42df46480d971`. This is a Debug artifact, not a release or physical-device acceptance.
- Branch remains isolated; no merge to `main`. Next work should prioritize verified source endpoint/transport diagnosis and expanding deterministic tests for parser/runtime behavior rather than increasing timeouts or guessing replacement domains.


## 2026-11-30 imported public-source Kotlin engine corpus — run #46436484740

- Tested branch: `fix/runtime-3.2f.40-login-origin-guard-20261130`; tested HEAD `9bf3071c12dbcc091369d6c502108d438d9f1964`. GitHub Actions [run #46436484740](https://github.com/xkszds/badcat-legado-client/actions/runs/46436484740) completed with overall workflow conclusion `success`.
- The corrected absolute `BADCAT_LIVE_SOURCE_CORPUS_PATH` was verified: the Kotlin test loaded the selected JSON at `/home/runner/work/badcat-legado-client/badcat-legado-client/app/build/live-source-corpus/selected-static-novel-sources.json`. The selector read 1,735 public records and selected 12 static-rule sources from 12 unique hosts (39,845 bytes). The live Kotlin test was **not skipped**.
- The actual production Kotlin `SourceReadingEngine`, production OkHttp source client and bounded Rhino runtime executed search → detail → TOC → chapter-content for the selected sources. Result: **1/12 full-reading pass, 11/12 failures**. The only complete pass was 一起看看 (`http://m.17kankan.org`): search HTTP 200, detail HTTP 200, six TOC requests including pagination, three chapter-content requests including pagination; 94 chapters and 3,247 content characters.
- Failure classification for the other 11 selected sources:
  - Transport/connectivity or HTTP response failures before parser acceptance: 笔趣阁5 HTTP 301; 武侠小说1 HTTP 522; 三三言情 OkHttp `StreamResetException: PROTOCOL_ERROR` on POST; 一七小说 HTTP 502; 笔趣阁6 connect timeout (~40.6 s); 玄幻阁书 connect timeout (~41.0 s); 免费言情 HTTP 520; 笔趣阁12 connect timeout (~41.9 s); 玄幻阁吧1 connect timeout (~41.2 s); 呗言情网 HTTP 403.
  - Source configuration/validation failure before any HTTP request: 七色小说2 rejected because its imported source header was not a JSON object with string values.
- The test class also ran the two prior named live sources and the 笔趣阁fun endpoint probe: 唐三中文 and 零零小说 each failed at search with `SocketTimeoutException: Connect timed out` (~40.7 s and ~42.0 s respectively); 笔趣阁fun returned HTTP 404. These are additional live-source failures, not part of the 12-source corpus denominator.
- JUnit XML confirms the targeted live test class executed 4 tests, 0 skipped, 4 failed. The Gradle `:app:testDebugUnitTest` invocation for this opt-in live suite therefore failed. Its workflow step is explicitly best-effort/`continue-on-error`, so the **overall workflow green status does not mean live-source tests passed**.
- The independent contract-test task, pinned Rhino artifact restore/integrity, bounded Rhino host tests, Debug APK assembly/upload and Android API 28 emulator install/launcher-process smoke all passed. Debug APK artifact ID `15387143317`, 5,404,611 bytes, ZIP digest `sha256:e78c62ed5d2a3b8676a21cb4bf7c34cdb03048a48d5c71ba9a124f41ca122851`. This remains a Debug APK/emulator startup check, not physical-device acceptance or Release approval.
- Interpretation: the 1/12 result is the first confirmed live-corpus result through this project's production Kotlin engine. Most failures occurred at transport/HTTP stage before rule parsing; they do not establish parser incompatibility or prove the websites are permanently offline. 七色小说2 is an imported-source header validation issue. The HTTP 301 result needs redirect/location diagnosis before changing redirect behavior; do not silently rewrite source URLs. Keep all 11 as unaccepted compatibility cases.
- Follow-up: inspect the exact redirect response handling and malformed-header validation; continue with a fresh, screened corpus after correcting selector eligibility, and separate source transport status from parser-stage results. Do not increase timeouts or invent replacement domains without evidence. Main remains untouched; no merge was performed.


## 2026-12-01 network diagnostic wiring and API 28 build — run #46591993009

- Tested HEAD: `5b680eea24c0f767068b90323898b4828899167f`; GitHub Actions [run #46591993009](https://github.com/xkszds/badcat-legado-client/actions/runs/46591993009) completed with workflow conclusion `success`.
- The contract test correction now asserts `EngineResult.Success<ChapterContent>` and compares `result.value.text`, matching the actual service return type. The complete contract unit-test step passed.
- Pinned Legado Rhino artifact restore/integrity, Rhino extension-source restore, bounded Rhino host tests, Android Debug APK assembly/upload, and Android API 28 emulator install/launcher-process smoke all passed.
- Debug artifact: `badcat-legado-debug`, artifact ID `15459852215`, ZIP size 5,428,104 bytes. Download through the run's Artifacts section; this is a Debug APK, not a signed Release package or physical-device acceptance.
- Important: the best-effort imported Kotlin live-source Gradle test step executed but its Gradle test task failed; the workflow marks that step continue-on-error, so the overall run remains green. Pinshuzhai's complete production-engine search → detail → TOC → chapter flow passed. 唐三中文 failed before HTTP response: DNS resolved `www.xtangsanshu.com` to `178.107.204.147`, then both direct TCP attempts to port 80 timed out at about 20 seconds each. This is a TCP/connectivity failure on the GitHub runner, not a parser failure.
- 零零小说 initially resolved `www.00shu.la` to `172.247.240.96`, completed TCP and TLS 1.2, and received HTTP 301 redirect to `https://www.00shuge.com/modules/article/search.php?... `. The redirected host `www.00shuge.com` resolved to `178.107.155.53`, but its TCP connection to port 443 timed out on both attempts. This narrows the observed failure to the redirect destination's connectivity from the GitHub runner; the original host's DNS/TCP/TLS path did work. It does not prove that the redirect target is unreachable from the user's phone or from the original Badcat app.
- 笔趣阁fun still returned HTTP 404 at its configured search endpoint. These live-source failures remain open compatibility cases and must not be counted as parser failures or passes.
- The run's live-test logs use the test observer's `LIVE_NETWORK_EVENT` output. The Android production diagnostic logger (`BadcatSourceNet`) is compiled into this APK, but no physical-device log has yet been collected; do not treat runner events as phone evidence.
- Main remains untouched; this isolated branch was not merged. Physical-device install/log capture, source-specific compatibility and remaining full Legado/UI/purification/release gates remain open.


## 2026-12-01 book-source editor CI verification — run #4160

- Tested branch: `fix/runtime-3.2f.40-login-origin-guard-20261130`; tested HEAD `9718ef995a1ed4b1905c7e46c47c8e9ea6ede177`. GitHub Actions [run #4160](https://github.com/xkszds/badcat-legado-client/actions/runs/46644250113) completed with overall workflow conclusion `success`.
- The normal `:app:testDebugUnitTest` task passed. Uploaded JUnit reports contain 176 test cases: 172 executed, 4 opt-in live-source cases skipped in this normal unit-test invocation, 0 failures and 0 errors. The separate bounded Rhino host test step also passed.
- Pinned Legado Rhino artifact restore/integrity verification and extension-source restore passed. Android Debug APK assembly and upload passed.
- Android API 28 x86_64 TCG emulator smoke passed: APK install succeeded; launcher process PID `2981` was observed; package reported `versionName=0.1.0-integration`. This verifies emulator install/startup only, not physical-device/UI acceptance.
- Debug artifact `badcat-legado-debug`: artifact ID `15484569570`, ZIP size 5,446,958 bytes, SHA-256 `84208e7d73e113f90bb9ded4b79923d61f86651232a55a51630d27babe35d647`. Debug only; not a signed Release.
- Important separation: the workflow's best-effort live Kotlin source step executed and its Gradle test task failed, but is configured `continue-on-error`; this does not invalidate the independent contract/unit test and APK build result, and it must not be hidden by the overall green workflow. JUnit: 4 tests, 0 skipped, 4 failed. The curated 16-source production Kotlin engine corpus completed 4/16 full-reading flows and failed 12/16. Failures include HTTP 522/502/520/403, HTTP/2 stream reset, TCP connect timeouts, and two sources returning zero search candidates. Named checks also found: 零零小说 TCP connect timeout (~43.5 s), 唐三中文 TCP connect timeout (~40.6 s), and 笔趣阁fun HTTP 404. These cases remain open; timeout failures occur before a response reaches rule parsing, while zero-candidate results require parser/rule investigation. Do not mark source compatibility complete.
- The independent GBK POST Bixiange search → detail → paginated TOC → chapter-content live smoke passed (2 search rows; 114 TOC pages reported; 2,884 content characters). This single-source smoke does not establish broad source compatibility.
- Book-source editor code and its committed contract coverage are therefore **CI/build verified** on this HEAD, but editor behavior still requires physical-device acceptance. Overall project gates remain open: full Legado AnalyzeRule/AnalyzeUrl compatibility, broad source corpus, original Badcat UI/purification parity, physical-device acceptance, GPL corresponding-source delivery, and reproducible signed Release. Main remains untouched.


## 2026-12-01 reader catalog compile failure — run #4174

- Tested HEAD: `e1a8ff407360a9905aeb151254729f79f255aa38`; GitHub Actions [run #4174](https://github.com/xkszds/badcat-legado-client/actions/runs/46662437655) completed with conclusion `failure`.
- The integration-contract unit-test step passed. Pinned Legado Rhino artifact restore/integrity verification and Rhino extension-source restore also passed.
- The build then failed during Kotlin compilation of the Android app, before APK assembly. Exact compiler errors: unresolved reference `reverseCatalog` in `SourceBookActivity.kt` at lines 1093 and 1094, inside the reader chapter-catalog dialog.
- The workflow step labelled “Run bounded Rhino replacement host tests” surfaced the failure because its Gradle invocation compiled the app first; the log does **not** establish a Rhino test failure. APK assembly, upload and API 28 emulator steps were skipped.
- Corrective change: declare reader-local `reverseCatalog` state in `SourceChapterActivity`, commit `3b59aa5a2043d3b77bbb4a1c0e8a3081775939b2`. The latest reader failure-state and bookmark-callback fixes are also on the isolated branch.
- **Current validation status:** the corrected latest branch head still requires a fresh GitHub Actions run. Do not treat #4174 as validation of the fixes, and do not mark the reader/build gate passed.


## 2026-12-01 reader re-selection fix — CI #4176

- Tested HEAD: `8bd192638359a3a0b9e8812b2f16267f0f0480ed`; GitHub Actions [run #4176](https://github.com/xkszds/badcat-legado-client/actions/runs/46667336544) concluded `failure`.
- Contract unit tests passed. Pinned Rhino artifact restore/integrity, extension-source restore, bounded Rhino host tests, Debug APK assembly and APK artifact upload all passed. Thus the new `ReaderChapterRequestGateTest` suite compiled and passed as part of the contract test task.
- API 28 emulator boot completed (reported 136,832 ms), but the subsequent `adb install -r app/build/outputs/apk/debug/app-debug.apk` command produced no completion before the workflow step hit its 18-minute timeout. This is an emulator/ADB installation-stage timeout, not a Kotlin compile/test failure; no successful API 28 install/launch is claimed for this HEAD.
- The live-source steps were skipped because the required emulator gate failed. Do not interpret this run as a live source compatibility result.
- Workflow hardening: reduce the emulator boot wait to 6 minutes, bound each ADB operation (including APK install) with explicit timeouts and collect device/logcat diagnostics on failure; cap the complete emulator step at 10 minutes. Re-run CI on the hardened workflow before accepting the reader fix as fully CI/device-smoke verified.
- Debug APK artifact was uploaded before emulator timeout; it remains a Debug build, not a Release package. Physical-device acceptance and all full Legado/UI/purification/release gates remain open.


## 2026-12-01 Android CI #4190 — reader fixes, API 28 and live Kotlin source corpus

- Tested branch: `fix/runtime-3.2f.40-login-origin-guard-20261130`; tested HEAD `76b49513ca2b67471af4a82fb3efa06a795a8e67`. GitHub Actions [run #4190](https://github.com/xkszds/badcat-legado-client/actions/runs/46678068410) completed with overall workflow conclusion `success`.
- The workflow YAML/lint guard passed separately in Actions run [#7](https://github.com/xkszds/badcat-legado-client/actions/runs/46678068404), same tested HEAD.
- The Android job passed the contract unit-test task, pinned Legado Rhino artifact restore and integrity verification, pinned Rhino extension-source restore, bounded Rhino replacement-host tests, Debug APK assembly and artifact upload.
- API 28 x86_64 TCG emulator smoke passed: APK install completed, the `app.badcat.client` launcher process was observed, and package metadata reported `versionName=0.1.0-integration`. This is emulator install/startup validation only; it is not physical-device acceptance.
- Debug artifact: `badcat-legado-debug`, artifact ID `15504007397`, ZIP size 5,459,148 bytes, SHA-256 `4b38aa8deb06175dd93c8ec6753fadd8e2033069c30b0373431d36bb88c480dd`. Debug only; not a signed Release.
- **Do not interpret the overall green workflow as live-source success.** The best-effort production Kotlin live-source suite executed and its Gradle test task failed: 4 tests, 0 skipped, 4 failed. Its 16-source production `SourceReadingEngine` + OkHttp + bounded Rhino corpus completed **4/16** full search → detail → TOC → chapter-content flows:
  - Full passes: 笔趣阁5 (31 chapters), 一起看看 (94 chapters), 笔趣阁14 (688 chapters), 万象书城1 (687 chapters).
  - Twelve corpus failures: 武侠小说1 HTTP 522; 三三言情 HTTP/2 `PROTOCOL_ERROR` stream reset; 一七小说 HTTP 502; 笔趣阁6 TCP connect timeout; 玄幻阁书 TCP connect timeout; 免费言情 HTTP 520; 笔趣阁12 TCP connect timeout; 玄幻阁吧1 TCP connect timeout; 呗言情网 HTTP 403; 万层中文 returned HTTP 200 but produced no accepted search candidates; 玄幻阁吧2 received HTTP 301 then timed out connecting to the redirect destination; 晋江书斋 returned HTTP 200 but produced no accepted search candidates.
- Additional named Kotlin probes also failed: 零零小说 followed HTTP 301 to `www.00shuge.com` and then timed out connecting; 笔趣阁fun search endpoint returned HTTP 404; 唐三中文 resolved DNS but timed out on TCP connect. These are not parser failures. The two HTTP-200/no-candidate cases (万层中文、晋江书斋) are parser/rule investigation candidates; the 522/502/520/403/404 and protocol reset are server/HTTP outcomes; TCP timeouts occur before parser execution. The 301 case needs redirect-target reachability diagnosis. Do not increase timeouts, silently rewrite domains or classify all source failures as parser defects.
- Separate imported Feisuzhong GBK POST live smoke passed search → detail → paginated TOC → chapter content. The separate Pinshuzhai live probe did not establish a pass in this run; its observed TLS/read timeouts are recorded in the uploaded report.
- Live report artifact ID `15504574589` (7-day retention); Debug artifact and report are attached to the run's Artifacts section.
- Interpretation: the reader request-gate/selection and workflow-repair changes on this HEAD are covered by the passing contract/build stages. The full imported source corpus, parser/rule compatibility, original Badcat UI/purification parity, physical-device acceptance, GPL corresponding-source delivery and signed Release remain open. Main and the original APK/data remain untouched.


## 2026-12-02 pre-batch reader brightness CI #4195

- Tested HEAD 9d8923805506cd50e3c4c7528b05cdbbb8952e13; Actions [run #4195](https://github.com/xkszds/badcat-legado-client/actions/runs/46708047140) concluded failure.
- Contract unit tests, pinned Rhino artifact restore/integrity, extension-source restore, bounded Rhino host tests, Debug APK assembly and artifact upload all passed.
- API 28 emulator action failed before emulator boot or APK install while attempting to install/update the Android Emulator SDK package: sdkmanager reported "Error reading Zip content from a SeekableByteChannel". The emulator action's pre-launch setup exited with code 1. This is an SDK download/package integrity failure, not an app crash or reader compile/test failure.
- The brightness helper/dialog compiled and its unit tests were included in the passing contract-test task. This run does not verify actual brightness behavior on a physical display.
- Debug artifact uploaded; no Release or physical-device acceptance is claimed. The consolidated reader batch will receive its own single CI after all planned code/tests are staged.


## 2026-12-02 Android VPN/default-network compatibility increment — CI pending

- Added `ACCESS_NETWORK_STATE` and a redacted active-network snapshot to Android source-request diagnostics (`vpn`, Internet capability, validation, metered state). Existing DNS/TCP/TLS/HTTP event logging remains free of request URLs, query strings, headers, cookies, bodies and credentials.
- Added one process-wide `ConnectivityManager.registerDefaultNetworkCallback` monitor. On default-network availability/loss/capability changes, it evicts idle connections from registered OkHttp source clients so future calls create fresh sockets and perform DNS resolution on the current Android default network, including after VPN connect/disconnect.
- This does not bypass VPN routing, override per-app VPN policy, or migrate in-flight sockets. `Dns.SYSTEM` and Android's normal socket routing remain authoritative. Explicit HTTP/SOCKS proxy support remains distinct from device VPN.
- CI and VPN-on/VPN-off device validation are pending. API 28 emulator smoke without a VPN tunnel is not VPN acceptance.


## 2026-12-02 network compatibility consolidated batch — implementation staged, CI not yet submitted

- The active isolated branch at the start of this batch was `a9fc5e8ec52e889e1b8e7ca35b66f51da2b4f519`; no changes were made to `main`, the original APK or original app data.
- Previous network increment already included Android default-network/VPN diagnostics, per-network DNS resolution, idle connection-pool eviction, per-source HTTP/SOCKS proxy parsing and an in-editor `header.proxy` field.
- This batch closes a routing gap in unauthenticated SOCKS5: it now uses the same explicit socket tunnel as authenticated SOCKS5, resolving the proxy host through the current Android default-network DNS instead of relying on the platform SOCKS proxy's implicit resolver. Origin hostnames remain remote-DNS names inside the SOCKS5 CONNECT request.
- Added a deterministic unauthenticated SOCKS5 handshake test proving current-network proxy DNS and remote origin DNS. Added a cache-identity regression proving different proxy credentials cannot reuse the same OkHttp client. Existing fixtures cover HTTP proxy forwarding/407 authentication boundaries, authenticated SOCKS5 success and rejection, SOCKS4a remote DNS, active-network DNS failure policy and pool rotation.
- Tightened retry classification: malformed `ProtocolException` responses are no longer retried. Bounded retry remains for idempotent GET/HEAD transient DNS/socket/timeout/EOF failures and selected transient HTTP statuses; POST/PUT and TLS validation failures remain excluded.
- Consolidated contract/Android CI is intentionally deferred until the complete network batch and its documentation are staged together, per user instruction. The prior CI #4213 validated the preceding commit only; it does not include this uncommitted batch.
- Remaining acceptance boundary: real vivo-device VPN on/off transition and actual proxy-provider interoperability. GitHub Actions runners do not inherit the user's phone VPN, and an emulator without a configured VPN tunnel is not a substitute. Live third-party source failures remain classified by DNS/TCP/TLS/HTTP/redirect/parser stage and must not be relabeled wholesale as parser or VPN defects.


## 2026-12-02 network compatibility batch — CI #4214 compile correction

- Consolidated network batch commit `afe033a254b476875e30d315b69af42013ccdd33` triggered Android Actions run [#4214](https://github.com/xkszds/badcat-legado-client/actions/runs/46727022161). Workflow lint passed; Android SDK/JDK/Gradle setup passed.
- Contract test task stopped at `:integration-contract:compileKotlin` before executing tests. The two compiler diagnostics were: `OkHttpSourceRequestClient.kt` still referenced `ProtocolException` after the import was removed, and `Socks5Socket` passed nullable credentials to a protocol function whose parameter was still non-nullable.
- These are compile-time integration mistakes in the just-added batch, not runtime VPN/proxy failures. The source signatures and retry predicate are corrected in the follow-up commit; the full CI must rerun before the network batch can be called green.


## 2026-12-02 network compatibility batch — CI #4215 retry-policy assertion correction

- After the compile corrections, Android Actions run [#4215](https://github.com/xkszds/badcat-legado-client/actions/runs/46727349279) successfully compiled production and test Kotlin and executed 482 contract tests; one existing retry-policy test failed because it still expected `ProtocolException` to be retried.
- The implementation intentionally excludes `ProtocolException` to avoid replaying malformed/deterministic protocol responses. Updated that stale assertion to require no retry. No SOCKS5 handshake or proxy-routing test failed in this run; the next CI must confirm the complete suite.


## 2026-12-02 unauthenticated SOCKS5 DNS routing correction — CI pending

- Follow-up inspection found that the unauthenticated SOCKS5 branch still selected Java's built-in SOCKS proxy, while the authenticated branch used the explicit socket tunnel. That contradicted the earlier network-compatibility note: proxy-host DNS for the unauthenticated path was not guaranteed to use Android's active default Network resolver.
- Unified both SOCKS5 authentication modes on the explicit socket tunnel. The proxy hostname is now resolved through the injected network-aware DNS resolver; the destination hostname remains unresolved locally and is carried in the SOCKS5 CONNECT request for proxy-side DNS.
- Strengthened the no-auth SOCKS5 integration fixture to use `proxy.invalid`, inject a resolver mapping it to the local fixture, and assert that the injected resolver was actually invoked while the target remains `reader.invalid` in the SOCKS5 handshake.
- This is a focused transport correction. It does not bypass VPN routing, change per-app VPN policy, or claim physical-device VPN acceptance. Contract/Android CI is pending.


## 2026-12-02 CI #4217 — update stale SOCKS5 routing assertion

- CI [#4217](https://github.com/xkszds/badcat-legado-client/actions/runs/46848869900), tested commit `b6d3b5fc6dccedb8d83204f63813299758ae647f`, failed in the contract-test task because `clientRoutesRequestsThroughConfiguredProxyWithoutChangingDestinationHeaders` still expected the unauthenticated SOCKS5 client to expose Java's `Proxy.Type.SOCKS`.
- The production change intentionally uses `Proxy.NO_PROXY` plus `Socks5SocketFactory` for both authenticated and unauthenticated modes. The independent no-auth end-to-end fixture exercises the actual SOCKS5 handshake and proxy-host DNS resolver.
- Updated the stale structural assertion to require the explicit tunnel. This is a test expectation correction; the #4217 run did not establish a production transport regression. A fresh CI is required to validate the correction.


## 2026-12-02 SOCKS5 no-auth routing CI #4218 — green build, live-source failures retained

- Tested branch: `fix/runtime-3.2f.40-login-origin-guard-20261130`; tested HEAD `f1e616ef1cfde251787441fccafd6c7d1f92edd3`. Android Actions [#4218](https://github.com/xkszds/badcat-legado-client/actions/runs/46849280473) completed with workflow conclusion `success`.
- The contract unit-test step passed (482 tests); pinned Rhino artifact restore/integrity and extension-source restore passed; bounded Rhino host tests passed; Android Debug APK assembly/upload passed; Android API 28 x86_64 emulator install and launcher-process smoke passed.
- Debug artifact `badcat-legado-debug`: artifact ID `15589025251`, uploaded ZIP SHA-256 `b5c8be4396acfb99ad59a9025aa71f98e4d5d144f1af6ba23f35374e85b8c74f`. Debug only, not a signed Release.
- The workflow's best-effort live Kotlin source task did **not** pass: its Gradle test task completed with 4 tests and 4 failures, but the workflow step is configured `continue-on-error`, so the overall workflow remains green. The curated 16-source production Kotlin engine corpus again completed 4/16 full search → detail → TOC → chapter-content flows and failed 12/16. Failure classes include HTTP 522/502/520/403, TCP connect timeouts, HTTP 301 redirect-target timeout, two HTTP 200 responses with zero accepted search candidates, and one HTTP/2 stream reset.
- 三三言情's HTTP/2 `PROTOCOL_ERROR` occurred during a **POST** search request (`POST https://m.x33yq.org/search.html`); OkHttp reported `StreamResetException: stream was reset: PROTOCOL_ERROR`. The request had `retryCount=1`, but the current policy correctly does not replay POST/PUT. Do not interpret the configured retry count as proof that this POST was retried. Do not add blanket POST retry: the request may have reached the server and replay could duplicate side effects. Any protocol fallback for POST must be explicitly safe and source-scoped or otherwise proven not to replay a potentially processed request.
- Current IOException retry policy remains restricted to GET/HEAD transient DNS/socket/timeout/EOF causes, excludes TLS validation and `ProtocolException`; transient HTTP response retries are separately bounded to the configured retry count. The observed HTTP/2 POST reset is therefore recorded as an unresolved transport-compatibility case, not a parser failure and not a reason to widen retries indiscriminately.
- The SOCKS5 no-auth fix is CI/build/emulator verified. This run does not prove real vivo VPN on/off transitions, third-party proxy-provider interoperability, or broad live-source compatibility. Main and the original APK/data remain untouched.


## 2026-12-02 VPN handover DNS fail-closed correction

- User requirement: source search, detail, TOC and chapter reading must work while the device VPN is enabled; VPN must not need to be disabled for reading. VPN on/off and tunnel handover are explicit acceptance scenarios.
- Audit confirmed the app uses Android's default-network socket routing and resolves hostnames through `ConnectivityManager.activeNetwork.getAllByName()`; it does not bind sockets to an underlying network or bypass per-app VPN routing.
- Found a handover edge: if `activeNetwork` was temporarily null, the DNS adapter treated it like a host without Android network services and fell back to the unbound system resolver. Changed the Android DNS supplier to fail closed with `UnknownHostException` while no default network is available. This avoids accidentally resolving outside the VPN DNS policy during tunnel transitions; once Android publishes the new default network, the next lookup resolves through that network.
- Added a regression test for the no-default-network case. This is a safety/route-consistency correction, not proof of live VPN connectivity. The resulting commit still needs the full Android CI; physical vivo VPN on/off, node-switch and reconnect tests remain required.
- If a third-party VPN app explicitly excludes this app from its per-app routing, Android routes it outside that VPN by design; this client will not override that policy. Users must include the client in the VPN app's allowed-app list for full-tunnel behavior.


## 2026-12-02 VPN DNS handover correction — CI #4223

- Tested branch: `fix/runtime-3.2f.40-login-origin-guard-20261130`; tested HEAD `571e7c5c7431b2720c378b8ef2872bf6ee774460`. Android Actions [run #4223](https://github.com/xkszds/badcat-legado-client/actions/runs/46852912737) completed with workflow/job conclusion `success`.
- The contract-test task, pinned Rhino artifact/source restore and integrity checks, bounded Rhino host tests, Android Debug APK assembly/upload, and Android API 28 x86_64 emulator install/launcher-process smoke all completed successfully.
- Debug artifact `badcat-legado-debug`: artifact ID `15590173230`, ZIP size 5,475,930 bytes, SHA-256 `b330e84a7b0c46bc2ca6751d68e3f994ffbd0596103acc9cf37b10174f1aa7a9`. Debug only; not a signed Release.
- The live imported Kotlin source test is best-effort/continue-on-error and **did not pass**: Gradle reported 4 tests, 4 failures. The 16-source production Kotlin engine corpus completed 4/16 full search → detail → TOC → chapter-content flows. The four passes were 笔趣阁5, 一起看看, 笔趣阁14 and 万象书城1; 12/16 failed.
- Failure evidence remains separated by stage: HTTP 522/502/520/403 responses; HTTP/2 `PROTOCOL_ERROR` reset on 三三言情 POST search; TCP connect timeouts on multiple sources before HTTP response/parsing; HTTP 301 redirect-target connect timeout; and two HTTP 200 responses with zero accepted search candidates (万层中文、晋江书斋), which are parser/rule investigation candidates. Additional probes: 零零小说 redirect-target TCP timeout, 笔趣阁fun HTTP 404, 唐三中文 TCP connect timeout. Do not relabel TCP connect timeouts as parser failures: the trace shows the failure occurred before response-body parsing. Investigate the two HTTP-200/no-candidate sources at the parser/rule stage separately.
- The VPN DNS handover regression test is included in the passing contract suite: when Android has no active default Network, the Android DNS adapter fails closed rather than falling back to an unbound resolver. The process still uses Android default socket routing; no VPN bypass or in-flight socket migration is implemented.
- **VPN acceptance remains open:** CI's API 28 emulator had no user's live VPN tunnel. Real vivo-device VPN-on/off, node switch, disconnect/reconnect and full search → detail → TOC → chapter reading have not been tested. The third-party VPN's per-app allow-list must include this app.
- Overall green CI means the required build/test/emulator steps passed; it does not mean the best-effort live-source suite or VPN acceptance passed. Main, original APK and original app data remain untouched.


## 2026-12-02 empty-result parser investigation — response-shape diagnostics staged

- Re-read the imported-source Kotlin smoke test and the #4223 live report artifact. The two zero-candidate cases are distinct: 万层中文 is an HTML search endpoint configured as GBK POST with root `div.c_row`; 晋江书斋 is an HTTP JSON endpoint whose root rule is `$..items.*` and whose item fields expect lower-case JSON keys such as `novelname`, `novelid`, and `authorname`.
- The #4223 traces confirm HTTP 200, successful DNS/TCP/HTTP exchange and sub-second response time for both. They do not include the decoded response structure, so they cannot yet prove whether the live response changed format/field names, the charset/body is wrong, or the parser fails to select the configured collection.
- Added test-only structural diagnostics to `ImportedLiveSourceReadingSmokeTest` for these two hosts. For 万层中文, the next live run will record response content type, decoded character count, HTML title, counts for `div.c_row` and `.c_subject a`, and a short visible-text preview. For 晋江书斋, it will record content type, JSON root keys, `items` type/count and first-item key names.
- Diagnostics intentionally do not print response bodies, cookies, headers, query strings, tokens or credentials. No parser behavior or source rules have been changed yet; changing either before seeing the response shape would be guesswork.
- Test instrumentation commit: `7592d641476b8bc6069ddc0f2a41b94704d1d281` (CI skipped while staging). The next consolidated Android Actions run should validate compilation and emit the diagnostics; inspect its report before implementing the targeted parser/rule correction.
- Acceptance remains: reproduce the response shape in deterministic fixtures, add regression tests for the confirmed mismatch, then verify each affected source through production search → detail → TOC → chapter content. A 200 response alone is not a source compatibility pass.

## 2026-12-02 CI #4224 — response diagnostic test compile correction

- Run [#4224](https://github.com/xkszds/badcat-legado-client/actions/runs/46858223908), tested HEAD `6016a726e61d0925d38cfa0eefc31549225e9c59`, failed in the bounded Rhino replacement host test step while compiling Android unit tests. The production Kotlin app sources compiled and the contract test step passed; APK assembly, emulator smoke and live-source diagnostics were skipped.
- Exact compile errors in `ImportedLiveSourceReadingSmokeTest.kt`: the nested `TracingRequestClient` could not invoke an outer-class instance method because it is not an inner class; the test source also referenced JSoup without JSoup being on the test compile classpath.
- Corrected the diagnostic helper to a top-level private function and replaced the optional HTML JSoup dependency with bounded, privacy-safe structural regex diagnostics. The JSON shape probe remains Gson-based. This changes test instrumentation only; no production parser, source rule, VPN routing or proxy behavior was changed.
- Correction commit: `c258f462db02efb4eda008acfb8c48548f2b38b0` (CI skipped while staging). A consolidated CI is required before trusting the diagnostic output or proceeding to parser/rule fixes.

- Follow-up source review caught an escaping issue in the first correction commit: Kotlin interpolation markers had been escaped as literal text in the generated diagnostic strings. Corrected them in `c74c9ee2618a471876076c749dc3f91b4f10ba50` before the consolidated validation. The diagnostic helper is now top-level and uses no JSoup dependency; the next CI must verify compilation and actual emitted fields.


## 2026-12-02 CI #4226 — response diagnostics compile and APK build verified

- Tested branch HEAD: `282caac43b1868a3f62c7db0a0e63dcbd784429e`. Android Actions [#4226](https://github.com/xkszds/badcat-legado-client/actions/runs/46859932280) completed successfully.
- Contract tests (482), pinned Rhino artifact/source restore and integrity, bounded Rhino host tests, Debug APK assembly/upload, and Android API 28 x86_64 emulator install/launcher smoke all passed. Debug artifact ID `15593318172`, ZIP size 5,475,930 bytes. This is a Debug artifact, not a signed Release.
- The best-effort live Kotlin source tests did not pass: 4 tests / 4 failures, including the curated 16-source corpus with 12/16 full-flow failures. These steps are continue-on-error, so the overall workflow success must not be interpreted as live-source compatibility.
- New response-shape evidence:
  - 万层中文 returned HTTP 200 HTML (8,116 decoded characters), title `搜索关键词“斗罗大陆”-万层中文网`, and visible text explicitly says there are zero results; `div.c_row` and `.c_subject a` counts are both zero. This run does not demonstrate a CSS selector/parser defect; the server returned no result rows for the probe keyword.
  - 晋江书斋 returned HTTP 200 JSON object (51 characters), content type `text/plain;charset=utf-8`, with root keys `code,data,message`; the expected root `items` field is absent. The nested `data` type/keys and response code were not yet captured, so do not change its rule or parser based on the root keys alone.
- Follow-up test-only instrumentation commit `e555c414b7a58f35ed6911ba33f10074f2ceb4c7` adds privacy-safe logging of the JJWXC response code, data type and data-object keys; it does not print the response body, message, tokens, cookies, headers or request query. A new Android CI is required to validate this added diagnostic.
- No production parser/source rule change was made. Continue by inspecting the nested JJWXC response shape and separately testing whether 万层中文 returns rows for a known existing title. Network timeouts remain pre-response transport failures; they must not be called parser defects. Physical vivo VPN acceptance remains open.


## [历史/已撤销] 2026-12-02 — one-search source diagnosis and safe auto-adaptation

> This project-invented diagnosis/auto-adaptation feature was removed; retained as historical context only.

- User explicitly asked to proceed with a new feature without waiting for the previous live-source verification. Work continued on `fix/runtime-3.2f.40-login-origin-guard-20261130`; no changes were made to `main`, the original APK or original app data.
- Added a user setting page, `书源网络自动适配`, with three modes: `智能自动适配` (default), `只诊断不修改`, and `手动配置` (keeps the existing imported source network settings and does not apply learned transport profiles).
- Search parsing now reports a coarse outcome per source (results / empty / engine error category). Android transport events record coarse DNS/TCP/TLS/HTTP lifecycle diagnosis, including non-2xx response status codes. The persisted data is source-scoped and excludes search terms, URLs, request/response bodies, headers, cookies, tokens and credentials. The settings page lists each enabled source's latest diagnosis, search outcome and last automatic adjustment.
- In Smart mode, only two bounded adaptations are currently automatic:
  - A TCP connect timeout observed at `connectFailed` increases that source's connect timeout from 20s to 30s for subsequent requests.
  - An HTTP/2 `PROTOCOL_ERROR` stores an HTTP/1.1-only profile for that source's subsequent requests. It does not replay the failed request; this remains safe for POST/PUT because the fallback applies only to a future user action.
- The profile is included in the OkHttp client cache key, so a changed profile obtains a client with the new protocol/timeout policy. Switching to Diagnose-only or Manual disables application of saved adaptive profiles without deleting them.
- Deliberately diagnosis-only cases: DNS failures, TLS/certificate failures, HTTP server errors, empty parse results, VPN provider routing or server-side blocks. The client does not weaken TLS, bypass Android VPN routing, invent public proxies, rewrite source rules, or blindly replay POST/PUT.
- Added a contract test for source-isolated HTTP/1.1 and bounded timeout profile selection. Follow-up corrections ensure TLS success maps to OkHttp's actual `tlsEnd` event and terminal call events do not overwrite recorded TCP/HTTP failures. Latest feature code commit: `bb010251b73c0fd32a25b701dce5fa09fd6f7f64`. Per the user's instruction, no new CI or device verification was requested for this batch; compilation/runtime status is therefore **not yet verified**.
- Next feature increment: expose a clearer per-source diagnosis history and add safe, source-scoped manual override controls; then continue expanding adapters only where the observed failure stage supports a deterministic remedy.


## [历史/已撤销] 2026-12-02 per-source manual network controls

> These custom transport profiles were removed and are not current behavior.

- Extended the existing source compatibility store with a separate manual transport profile for each source. Manual mode now applies only the explicitly saved profile; Smart mode continues to apply learned profiles; Diagnose-only applies neither.
- The per-source settings screen now lists enabled sources and lets the user configure HTTP/1.1-only, connect timeout (20–30 seconds), and read timeout (45–60 seconds). Saving affects subsequent requests for that source only.
- Added a per-source reset action that clears learned and manual transport overrides while retaining diagnostic/search history. No proxy, DNS override, TLS relaxation, VPN bypass, or request replay is introduced.
- Changes are committed on `fix/runtime-3.2f.40-login-origin-guard-20261130`; no CI, build, emulator, or device verification was run, in accordance with the user's instruction. Compilation/runtime status remains unverified.


## 2026-12-02 source WebView execution — initial implementation (later updates below)

- Added AndroidSourceWebViewClient as the production implementation of the SourceWebViewClient contract. BadcatReadingEngineFactory installs it by default while still allowing an explicitly supplied adapter.
- Registered SourceWebViewService in a separate :source_webview process. Messenger IPC carries request metadata through app-private cache files; response HTML is also staged to a cache file so large pages do not exceed Binder's transaction limit.
- The service serializes jobs, bounds its queue, supports cancellation and source-specific timeouts, imports the source's current OkHttp CookieJar snapshot, executes the page's webJs, waits the configured delay and extracts the final document HTML.
- On source switch it clears process CookieManager state, WebStorage, WebView cache/history and form data. Cookies created by the page remain available inside that service process for subsequent requests by the same source. They are not exported to the OkHttp CookieJar because CookieManager.getCookie() does not expose the attributes required for safe reconstruction.
- Fail-closed constraints: HTTP(S) only; SSL errors cancel; no file/content access, mixed content or JavaScript bridge; only GET and form POST; only redirect-safe ordinary headers; reject saved login headers, custom proxy/DNS, and redirect-disable settings. These unsupported cases return an explicit UNSUPPORTED_RULE rather than silently falling back to OkHttp.
- VPN routing is left to Android's default network/per-app VPN policy; no network binding or VPN bypass was added.
- Code commits on this branch include the IPC client, service, manifest registration, default factory wiring, cookie/session safety guards and bounded file IPC. No Gradle build, tests, CI, emulator or device run was performed, per the user's current instruction. Compilation and runtime status remain unverified.


## 2026-12-02 — removal of project-invented VPN/network adaptation

- Cleanup commit `b1d1a4be696da9dd1ebfb15678476a49b75ea784` removed the settings entry, diagnostic Activity/store, VPN/default-network snapshot, active-network monitor and custom active-network DNS adapter, plus their dedicated tests and factory wiring.
- Follow-up `b1f5aee9688fa56ebb2ed6650af1fd1244944a63` removed the now-unused OkHttp network-event observer/listener, network-generation pool rotation and source transport-profile hooks, plus corresponding tests.
- Normal HTTP DNS is `Dns.SYSTEM`; Android controls default network and per-app VPN routing. Legado-native request `dnsIp`/resolveIp and `header.proxy` remain in place. No custom VPN bypass or network diagnosis remains in the intended design.
- The prior VPN/default-network compatibility and per-source manual adaptation entries above are superseded historical records, not current requirements.
- WebView source runtime compatibility work continues; it is not paused. Existing adapter limitations remain open and must be fixed against the pinned upstream revision.
- **Validation:** no Gradle build, unit tests, CI, emulator or device run was performed. The commits are code-only and compilation/runtime status is unverified.

## 2026-12-02 WebView POST/JS compatibility increment — code only

- Commits: `d0ee3abe4de93721759856339022a496dd1907da` (actual webJs result/default HTML/retry semantics), `94a55a855fb564e1f6cef13a8de636d08278a29b` (preloaded response contract), `137eb83a9790115073f2b119f5e9ff6686c12275` (AnalyzeUrl POST HTTP-first handoff), `cf0868c9c9113baa63d6e63e41711e9527cfea73` (Android adapter metadata and cookie snapshot URL), and `ff1f919e9c551e58cf5444fde67fc244055f7dc4` (loadDataWithBaseURL rendering).
- WebView POST now runs once through the source HTTP client, then renders the returned HTML at the final URL. This keeps proxy/dnsIp/login-header/redirect handling on the HTTP transport and avoids replaying the POST in WebView. A 3xx is returned directly when followRedirects is false.
- WebView now returns the webJs result rather than discarding it and always extracting outerHTML. The pinned default outerHTML script and bounded empty-result retry delays are implemented.
- No browser-cookie export/synchronization is implemented yet. GET navigation credential/header scoping and complete response metadata remain open.
- Validation was intentionally skipped: no Gradle build, unit tests, GitHub Actions, emulator or physical-device run. Compilation and runtime status remain unverified. This is not full Legado WebView compatibility.

## 2026-12-02 WebView CookieStore synchronization — code only

- The WebView service now returns CookieManager's cookie header for the final page URL on successful completion. AndroidSourceWebViewClient merges it into the source-scoped CookieJar.
- Existing cookies retain their known attributes when values update. Cookies absent from the browser-visible header are removed only when applicable to that final URL. New cookies use host-only/current-path scope and are Secure when observed over HTTPS; no wider domain or root-path scope is inferred.
- Session cookies are now held in a process-memory map and excluded from SharedPreferences persistence. This also corrects the jar's prior behavior of serializing session cookies as if persistent. Same-name ambiguous cookie cases are preserved rather than guessed.
- Added pure contract tests for updating while preserving attributes, scoped removal and conservative new-cookie scope. No tests or build were run; compilation/runtime status remains unverified.

## 2026-12-02 WebView GET headers/login scope — code only

- AndroidSourceWebViewClient now passes arbitrary validated source request headers to WebView GET navigation and obtains saved login headers from the per-source login-session store.
- SourceWebViewService keeps explicit credential-like headers on the exact initial origin and saved automatic login headers within the source base URL's registrable domain. Cross-origin main-frame navigation is re-issued with filtered headers. User-Agent is set through WebSettings.
- HTTPS-to-HTTP top-level downgrade and non-HTTP(S) navigation are blocked; TLS errors remain rejected.
- The pinned upstream GET WebView path itself bypasses the HTTP transport and therefore does not apply the HTTP client's proxy, dnsIp or followRedirects options; the adapter now follows that upstream boundary. POST options remain handled by the HTTP-first handoff.
- No build, tests, CI, emulator or device validation was run. The new header and cookie paths remain code-only/unverified.

## 2026-12-02 WebView lifecycle isolation — code only

- CookieManager is flushed before cookie read-back; the source jar keeps newly observed browser cookies as in-memory session entries and preserves existing persistent cookie attributes.
- A WebView instance is stopped/destroyed at request completion. All navigation callbacks check that they belong to the currently owned WebView instance, preventing stale callbacks from a completed request from being attributed to the next queued request.
- This remains uncompiled and untested by user instruction. No build, tests, CI, emulator or device run.

## 2026-12-02 WebView process-restart session reset — code only

- Each app-process lifetime has a random WebView client-session identifier carried over IPC.
- If the dedicated WebView process outlives and detects a restarted main app process, it clears its old browser cookies, destroys the previous WebView, then imports the current source jar snapshot. Persistent source cookies are reloaded; process-only session cookies are not resurrected. WebStorage is retained for this app-process restart case, while source switches still clear it.
- No build/tests/CI/emulator/device validation was run.

## 2026-12-02 WebView redirect response metadata — code only

- WebResourceRequest.isRedirect is tracked for main-frame navigation. A redirected final document now carries the pinned BackstageWebView synthetic prior response (302/Found at the original URL) and a final 200/OK response shape.
- POST HTTP-first status code, reason phrase, response headers and content type are preserved through the WebView IPC request/response payload.
- Android's main-frame HTTP error callback contributes the status and available headers, but not a reason phrase. Successful GET main-frame response headers/status are not exposed by WebViewClient; the GET path follows upstream's synthetic 200/OK contract instead of fabricating metadata.
- GET charset is handled by browser HTML decoding. AnalyzeUrl invokes BackstageWebView without a custom encode argument for POST, so the UTF-8 loadDataWithBaseURL default matches upstream.
- Added a contract test for synthetic redirect metadata. No tests/build/CI/emulator/device validation was run; current code remains uncompiled/unverified.

## 2026-12-02 Legado URL-option charset semantics — code only

- Renamed SourceHttpRequest.responseCharset to parameterCharset. AnalyzeUrl's charset option is used for query/form encoding only; it no longer controls HTTP response text decoding.
- Enabled Legado escape encoding for POST form bodies, where percent-u output remains in the request body. Non-POST query URLs containing percent-u output remain fail-closed because the current HTTP URL model cannot safely preserve that nonstandard form.
- OkHttp response text now follows the HTTP Content-Type charset, falling back to UTF-8, independently of the request parameter charset.
- POST URL queries are left untouched by AnalyzeUrl charset processing; only the form body is encoded. Added regression tests for POST form escape encoding, non-POST query rejection, POST query non-encoding at both resolver and request-factory boundaries, and an ISO-8859-1 response with UTF-16 request parameterCharset. No build/tests/CI/emulator/device validation was run.

## 2026-12-02 CSS/XPath parser DOM cache — code only

- SourceDocument lazily parses HTML once and provides isolated cloned DOM roots to CSS and XPath rule evaluation. CSS keeps table/list/select fragment contexts; XPath caches its separate Legado-normalized HTML/XML document.
- CSS collection, scalar and chained selector paths plus XPath scalar/collection paths now reuse cached parse trees instead of repeatedly parsing the same search-card fragment for each field.
- Each rule receives a clone, so @html script/style removal cannot mutate the cached tree or affect subsequent fields.
- Added regression tests for CSS DOM clone isolation, top-level collection selection and XPath clone isolation. This is a parser-work reduction, not a claim that all source timeouts are fixed. Regex and JSONPath behavior is unchanged. No tests/build/CI/emulator/device validation was run.


## 2026-12-02 JSONPath response parse reuse — code only

- Added a lazy response-scoped Jayway JsonPath document context to `SourceDocument`; scalar and collection evaluators now reuse it across fields and combination branches. Shared reads are synchronized and no evaluator mutation is performed.
- This targets repeated JSON parsing in search/TOC result extraction. It does not change regex deadlines or complete AnalyzeRule semantics, and is not evidence that all source timeouts are fixed.
- No tests, build, CI, emulator or device run was performed. Code remains uncompiled/unverified.

## 2026-12-02 regex collection capture propagation — code only

- Added a capture-aware collection result that preserves group 0 and every capture group for each matched row, matching the pinned AnalyzeByRegex.getElements() result shape.
- Kept the prior string-list API as a compatibility wrapper for existing consumers.
- The dispatcher now retains row metadata through || fallback, %% interleaving and regex && stage chaining. CSS/XPath/JSONPath rows remain non-regex values with no fabricated groups.
- Synchronous and script-enabled search/explore parsing now use the capture-aware dispatcher and expand row-specific $1 / $2 field references. Captured book/cover URLs continue through the credential-free HTTP(S) resolver.
- Ordinary search field rules now use their own selector/regex mode rather than inheriting regex mode from the collection root.
- Added regression cases for chained/multiple regex matches, fallback/interleaving metadata, capture expansion and selector fields on regex-selected cards.
- This does not complete all SourceRule.makeUpRule() behavior: mixed parameter expansion, @get, interpolation, full JS/WebJS context and all AnalyzeRule stages remain open.
- No tests, Gradle build, CI, emulator or device validation was run. Compilation/runtime status remains unverified.
- Follow-up: direct `$n` fields now preserve and apply their `##regex##replacement###` suffix after capture expansion, matching upstream SourceRule ordering; the suffix itself is not capture-expanded. Added a regression test for first-only URL replacement.
- Script-enabled search capture expansion now occurs after `@put` extraction and before `@get` substitution, so `$1` text introduced by a stored value is preserved literally. Added a regression case for this ordering.

## 2026-12-02 WebView rule-mode source/cache bridge

- Added source/cache JavaScript interfaces for the POST HTML handoff, backed by shared source-scoped app-private stores; added source-isolation and login-session contract tests.
- `java` bridge and asynchronous callback/RPC remain open. No tests/build/CI/emulator/device validation was run, per current instruction.

## 2026-12-02 WebView `java` utility bridge increment — code only

- Registered a restricted JavaScript `java` interface backed by the existing Rhino safe helper for deterministic utility functions and source-scoped key/value storage.
- The upstream async dispatcher (`request`/`JSBridgeResult`), `run`, HTTP await methods, selector context, WebView helpers and download/import paths remain open. No tests/build/CI/emulator/device validation was run.


## 2026-12-02 WebView JavaScript asynchronous RPC — code only

- Added request-correlated Promise callbacks for `ajaxAwait`, `getAwait`, `headAwait` and `postAwait`. JavaScript-interface calls are forwarded over Messenger to the foreground process; the result is delivered to the owning WebView on its UI thread.
- The original `BookSource` context stays in-process on `SourceWebViewRequest`; it is not serialized into the isolated WebView service. Supported HTTP-await methods use `SourceRequestFactory` and the same durable per-source HTTP client as normal source requests, preserving source headers, cookies and saved-login handling.
- `run`, `connectAwait`, WebView-await helpers, crypto await helpers, download/import APIs and the full AnalyzeRule selector context remain unsupported. Unknown RPC names fail explicitly. This is an incremental bridge, not full `WebJsExtensions` parity.
- Added contract coverage for RPC parameter forwarding and malformed/oversized request rejection, plus Promise helper injection coverage.
- No build, tests, CI, emulator or device validation was run, per current instruction.


## 2026-12-02 WebView RPC source-context contract correction

- The WebView request model now explicitly carries the original `BookSource` as an in-process-only field. The gateway populates it, and the Android IPC client uses it to dispatch supported asynchronous HTTP-await calls through the existing source-aware request factory. The source model is not serialized into the isolated WebView process.
- Added a gateway contract assertion that the exact source context is propagated with the WebView request.
- Supported asynchronous methods remain limited to `ajaxAwait`, `getAwait`, `headAwait` and `postAwait`; `connectAwait`, `run`, WebView helpers, crypto, file/download/import and AnalyzeRule-bound selector methods remain unsupported.
- Code only. No build, tests, CI, emulator or device validation was run.


## 2026-12-02 WebView RPC request-option parity — code only

- ajaxAwait now uses the same pinned Legado URL-option resolver and request factory as AnalyzeUrl, rather than a plain GET-only URL path.
- getAwait, headAwait and postAwait now match the pinned helper's no-auto-redirect behavior while retaining the shared source-scoped HTTP client, cookies and credential policy.
- Added SourceWebViewRpcRequestFactory and regression tests covering AnalyzeUrl option method/body/headers/timeout/redirect/retry behavior, explicit timeout precedence, and get/post redirect behavior.
- No tests, Gradle build, CI, emulator or device validation was run. Code is uncompiled/unverified.


## 2026-12-02 WebView connectAwait increment — unverified

- Added connectAwait URL/header/timeout argument handling, 9000 ms default, source-scoped transport, normal redirect-following default and Response.toString()-compatible response metadata.
- SourceHttpResponse now preserves the actual OkHttp protocol token and status reason phrase.
- Added two request-factory regression cases.
- No tests, Gradle build, CI, emulator or device validation was run. Code remains uncompiled/unverified.


## 2026-12-02 WebView run/getStringAwait — code only, unverified

- The in-process HTML handoff response is now forwarded to the foreground RPC executor without crossing the isolated WebView IPC boundary.
- run evaluates in the existing source-scoped Rhino runtime with baseUrl and result bound to the active handoff document.
- getStringAwait evaluates the active/explicit document using the shared selector dispatcher.
- Added a Rhino handoff-binding regression test.
- No tests, Gradle build, CI, emulator or device validation was run. The code is uncompiled/unverified.


## 2026-12-02 WebView Promise helper exposure — code only, unverified

- Fixed a wiring gap: run, connectAwait and getStringAwait now have injected Promise wrappers that reach their existing foreground RPC handlers.
- Extended the script-injection contract test for all currently wired helper names.
- No tests, Gradle build, CI, emulator or device validation was run.


## 2026-12-02 WebView symmetric crypto await — code only, unverified

- Added RPC dispatch and Promise injection for decryptStrAwait, encryptBase64Await and encryptHexAwait.
- Expanded the bounded symmetric crypto adapter to AES, DES and DESede/3DES CBC and ECB modes; CBC requires IV, ECB allows the upstream optional-IV form. Added AES-ECB and DESede-CBC round-trip coverage alongside AES-CBC.
- Arbitrary Hutool transformations and createSignHexAwait remain unsupported.
- No tests, Gradle build, CI, emulator or device validation was run.


## 2026-12-02 parser timeout diagnostic fix — code only

- Preserved `RULE_TIMEOUT` when the collection parser falls back from a failed selector to an unprefixed regex and that regex exceeds its deadline; previously the selector error masked the timeout.
- Added an injectable regex deadline to the collection dispatcher and a 1 ms regression test for the fallback path.
- No tests, Gradle build, CI, emulator or device validation was run.


## 2026-12-02 nested WebView-await — unverified code increment

- Added service-local child WebView execution for `webViewAwait` and `webViewGetSourceAwait`; the nested navigation does not re-enter the foreground serial queue, avoiding parent-await-child deadlock.
- Added Promise helper injection and contract assertions.
- Supports HTML/base URL or URL navigation, optional JS extraction/retry, cache-first mode, sourceRegex resource matching and delay; child view concurrency is capped and children are cleaned up with the parent request.
- No Gradle build, tests, CI, emulator or device validation was run. Treat as uncompiled/unverified.


## 2026-12-02 nested WebView cookie return path — unverified

- Nested child views now return URL-scoped cookie headers through a dedicated IPC message; the foreground merges them into the owning source CookieJar after checking the parent request ID.
- Cookie sync is one-way/asynchronous without persistence acknowledgement. No Gradle build, tests, CI, emulator or device validation was run.


## 2026-12-02 nested WebView cookie persistence acknowledgement — unverified code

- The nested child WebView cookie handoff now carries both parent request ID and RPC callback ID. The foreground merges the cookie header into the owning source CookieJar on IO, then returns an acknowledgement to the service.
- The service resolves the waiting nested-WebView Promise only after a positive acknowledgement; failed merge, IPC send failure or a 5-second acknowledgement timeout returns an RPC error. Parent completion/cancellation clears pending acknowledgements and timeout callbacks.
- This only confirms completion of the host-side merge call; CookieManager's incomplete cookie attributes remain an approximation. It does not claim full cookie-spec parity or device durability.
- No Gradle build, tests, CI, emulator or device validation was run.


## 2026-12-02 CI #4559 failure and test-only DNS cleanup

- Android Debug Build [#4559](https://github.com/xkszds/badcat-legado-client/actions/runs/46912345054), commit `b3a0bd6572c6b1231109ba62271c67055ae49f84`, failed at `:integration-contract:compileTestKotlin`.
- Exact errors: `OkHttpSourceRequestClientTest.kt:315` passed a removed constructor parameter `dns`; `ProxyTransportIntegrationTest.kt` at lines 68, 183, 256, 353 and 516 passed the removed `dns` parameter and referenced deleted `NetworkAwareSourceDns`. The production source transport has already been changed to use `Dns.SYSTEM` for normal proxy-host resolution. This was stale test scaffolding from the removed client-owned network/DNS adapter, not a reason to restore VPN/network detection or injected resolver hooks.
- Updated proxy integration fixtures to use a loopback literal for the local proxy endpoint and retained the SOCKS remote-target hostname assertions. Updated the `dnsIp` regression fixture to exercise the still-supported Legado request-level `dnsIp` option without injecting a client-wide DNS resolver; redirect target now uses a loopback literal.
- These changes only align tests with the current system-DNS architecture. `SourceHttpRequest.dnsIp` / Legado `resolveIp` support remains in production and was not removed.
- No build/test/CI validation of the cleanup commit has completed yet. Wait for the newest current-head workflow; do not count cancelled superseded runs as failures.


## 2026-12-02 post-cleanup CI trigger

The stale test-only client DNS injection has been removed from `OkHttpSourceRequestClientTest` and `ProxyTransportIntegrationTest`; the tests retain request-level Legado `dnsIp` coverage and proxy/SOCKS protocol assertions while using the system resolver model. A fresh Android Debug workflow is required on this updated tree; earlier runs #4560–#4563 were superseded/cancelled during sequential commits and do not validate the final tree. Current source commit containing the test cleanup is `97dd971f7f4a0570ff6b22846b12d2bcc9f9455c`; documentation-only commits follow it. No successful validation is claimed until the new run completes.


## 2026-12-02 CI #4565 regression triage

Current branch HEAD `8c5c4447f44ef51fbe992c2fb56d634f327be640` failed Android Debug Build #4565 (run `46913216197`). The runner, JDK 21, Android SDK provisioning and Gradle setup succeeded. `:integration-contract:test` completed 464 tests with 6 failures; all later Rhino, APK assembly, API 28 emulator and live-source steps were skipped.

Failure classification and corrections prepared:
- CSS `@html` assertion assumed a compact Jsoup serialization; Jsoup returned equivalent multiline HTML. Relax the assertion to verify script removal and preserved content rather than formatting whitespace.
- Legacy all-in-one regex search fields used unprefixed HTML regexes after a regex collection root. The scalar parser now retries the bounded regex evaluator only when the originating collection row has regex capture metadata and selector evaluation fails; it prefers capture group 1.
- The `@put` regression fixture incorrectly used a quoted phrase as though quotes made a literal assignment, while the implementation follows Legado's rule-evaluation semantics. The fixture now obtains the literal dollar-token text from the matched element via `book@text`, then verifies that subsequent `@get` insertion is not capture-expanded.
- Regex `&&` is a sequential upstream regex pipeline, not a row-wise union. The test expectation now reflects concatenated intermediate matches; `%%` remains the row-interleaving operator and its capture assertions remain.
- `OkHttpSourceRequestClientTest` had a JUnit4 method whose inferred return type was nullable Unit; declare Unit explicitly.
- The WebView POST fixture expected no HTTP call, but pinned Legado performs POST over HTTP first and then loads the response in WebView. The test now asserts the required POST preflight.

These changes are a targeted regression patch, not a validation result. Re-run the latest current-head workflow; do not claim success until contract tests, Rhino tests, APK assembly and API 28 smoke complete.


## 2026-12-02 CI #4566 follow-up

Android Debug Build #4566 (run `46914318368`, commit `b170972f28b6744aa4819e018ffae14b86bc88e3`) compiled production and test Kotlin successfully, then ran 492 contract tests with 2 failures:
- `CssRuleEvaluatorTest.cachesParsedHtmlButIsolatesMutatingHtmlExtractionRules`: `#content@html` mutated the selected DOM before a later `script@text` query. The production HTML extraction now clones each selected element before stripping script/style, isolating the extraction mutation.
- `CssSearchResultsParserTest.captureExpansionDoesNotRewriteDollarTokensInsertedByGetVariables`: the fixture's `book@text` returned the entire regex match including the URL separator. The fixture now uses a nested `name` element and `name@text` so the stored value is exactly `literal $1`; this tests capture expansion isolation without confusing it with full-fragment text extraction.

Environment setup succeeded. The contract test task failed, so Rhino tests, APK assembly, API 28 emulator and live-source tests were skipped. These corrections require a fresh current-head run; no APK or compatibility acceptance is claimed.


## 2026-12-02 CI #4567 failure and follow-up

- Current-head run #4567 (run ID 46914881557, commit `4c1aedd17ac7ca86eaa426d8906a98635557c921`) failed in `:integration-contract:test`: 492 tests completed, 1 failed.
- Failure: `CssRuleEvaluatorTest.cachesParsedHtmlButIsolatesMutatingHtmlExtractionRules`; expected `script@text` to return `window.keep=1`, but received an empty list.
- Root cause: the earlier fix isolated the scalar `ValueMode.HTML` path, but default-mode chained CSS rules (`evaluateChained`) still removed `script, style` directly from selected elements. That mutates the per-document working DOM and makes later rule evaluation lose script content.
- Follow-up commit `f47eea93c97103d74be39e4a390d7d8d90e41208` changes chained `ValueMode.HTML` to clone each selected element before removing script/style nodes. This is a production-code fix, not a test expectation change.
- #4567 did not reach Rhino tests, APK assembly, API 28 emulator launch, or live-source checks because the contract-test task failed first. Await the CI for the follow-up commit; do not mark the build green until all workflow gates report success.


## 2026-12-02 CI #4570 test-fixture correction

- Current-head run #4570 (run ID 46915589723, commit `cf838c599557a3d9e9475a2d8524c070da72a4bc`) failed the same named CSS isolation test: 492 tests completed, 1 failed.
- The production chained HTML path was already cloning the selected element before removing script/style. Inspection of the fixture exposed the actual remaining issue: the follow-up assertion queried `script@text`. Jsoup stores inline script contents as DataNodes, and `Element.text()` returns an empty string for script elements even when the script is present. Thus the assertion did not distinguish DOM mutation from Jsoup's script-text semantics.
- Corrected the regression assertion to query `script@html`, which reads the script element's inner markup/data and still detects whether the earlier `#content@html` extraction removed the original script from the cached document. Added an explanatory comment; did not weaken the assertion or alter production behavior.
- Follow-up test-fixture commit: `07a2c83216dbac66eb98df85f2629b805bfa1228`. Await its current-head CI. #4570 did not run Rhino tests, APK assembly, API 28 emulator install/launch, or live-source checks.


## 2026-12-02 CI #4574 Kotlin compile failure

- Android Debug workflow [#4574](https://github.com/xkszds/badcat-legado-client/actions/runs/46916947859), commit `67ec36297bb70b1ae286467c1bd0ee5c965d202b`, passed the contract unit-test step, then failed compiling app Kotlin before bounded Rhino tests.
- Exact compiler error: `SharedPreferencesSourceCookieJar.kt:43` had unsupported escape sequences in character literals `'\\\\r'` and `'\\\\n'`. The intended checks are carriage return and line feed characters, represented by Kotlin character literals `'\\r'` and `'\\n'` (one escape backslash each).
- Fixed the literals in production cookie-header validation. No cookie matching, scope, persistence, or network behavior was otherwise changed.
- The replacement commit is pending a fresh full CI run. Rhino, Debug APK assembly, API 28 emulator, and live-source checks were skipped in #4574 and remain unverified.


## 2026-12-02 CI #4575 Kotlin test dependency failure

- Android Debug workflow run [#4575](https://github.com/xkszds/badcat-legado-client/actions/runs/46917966391), retry attempt 2, failed in `:app:compileDebugUnitTestKotlin` after the earlier production Kotlin character-literal fix was accepted by compilation.
- Root cause: app unit tests import `kotlin.test.Test` and assertion helpers, but `app/build.gradle.kts` declared only JUnit 4 and omitted the Kotlin Test JUnit adapter. Compiler reported unresolved `kotlin.test`, `Test`, `assertEquals`, `assertNull`, `assertTrue`, and related symbols across the WebView bridge/injection tests.
- Fix: add `testImplementation("org.jetbrains.kotlin:kotlin-test-junit:2.4.20")`, matching the project's Kotlin plugin version; retain the existing JUnit 4 dependency.
- Validation: the dependency fix has been committed; a new current-head Android workflow is required. Do not mark Android build, unit tests, APK assembly, or device compatibility as passed until that workflow completes.


## 2026-12-02 CI #4578 stale network diagnostic fixture

- Android Debug workflow [#4578](https://github.com/xkszds/badcat-legado-client/actions/runs/46918917897), current branch HEAD `9798caefe399d101ffebea71b0067b0b05919376`, passed all contract tests and restored/verified the pinned Rhino artifacts, then failed compiling `ImportedLiveSourceReadingSmokeTest.kt` in `:app:compileDebugUnitTestKotlin`.
- The test still passed the removed `networkEventObserver` constructor argument to `OkHttpSourceRequestClient` and attempted to read the deleted diagnostic event fields (`phase`, `host`, `addresses`, `socketAddress`, `proxyType`, `protocol`, `tlsVersion`, `cipherSuite`, `elapsedMillis`, `error`). This was stale test instrumentation, not a production transport failure.
- Removed the obsolete network-event logging block. Kept request-attempt and redirect tracing used by the live-source smoke test. No VPN/network detection, network diagnostics, resolver injection, or automatic network adaptation was restored.
- This is a test-source compile fix only. A fresh current-head Android workflow must still verify Kotlin test compilation, bounded Rhino tests, Debug APK assembly/upload, and API 28 emulator install/launch before any build-success claim.


## 2026-12-02 CI #4579 WebView script-injection test expectation failure

- Android Debug workflow [#4579](https://github.com/xkszds/badcat-legado-client/actions/runs/46919958495), commit `03c0792b62494120006684cff90de31507997ecd`, compiled the app/test sources and passed the contract suite, then failed `:app:testDebugUnitTest`: 215 tests completed, 2 failed, 4 skipped.
- Both failures were stale assertions in `SourceWebViewScriptInjectionTest`, not runtime failures. The wrapper serializes original JavaScript with Gson before passing it to `eval`; Gson HTML-safe serialization escapes apostrophes, so checking for the raw script substring is incorrect. The test now checks for `Gson().toJson(script)`, the exact encoded source consumed by the wrapper.
- The retry test asserted that the callback-registry initializer must be absent, but production intentionally stores callbacks in the shared `window.__badcatBridgeCallbacks` registry so callbacks can survive/reuse the wrapper. Corrected the assertion to require that shared registry, while retaining checks that each wrapper is an IIFE and exposes the result callback.
- These are test expectation corrections aligned to the current wrapper contract; no production JavaScript bridge behavior was changed. Fresh CI must still pass app tests, Rhino tests, APK assembly/upload and API 28 emulator launch before acceptance.


## 2026-12-03 WebView cross-origin navigation reissue guard

A review of the primary WebViewClient found that every cross-origin main-frame callback re-issued the same URL with filtered headers. If WebView reports the app-issued navigation through `shouldOverrideUrlLoading`, that path could repeatedly reload the same target and prevent login redirects from completing. Each request now re-issues a given cross-origin target only once; a subsequent callback for that same target is allowed to proceed. Distinct cross-origin redirect targets can each receive one sanitized re-issue. A deterministic unit test covers both cases. This preserves the existing credential filtering and HTTPS downgrade rejection. Android WebView integration behavior still requires the current-head API 28 emulator CI and live login-source validation.


## 2026-12-03 WebView createSignHexAwait implementation

- The pinned `WebJsExtensions.request` dispatches `createSignHexAwait` through `createSign(algorithm).setPublicKey(publicKey).setPrivateKey(privateKey).signHex(data)`.
- Added the missing Promise wrapper exposure and foreground RPC handler using that exact four-argument order. The bounded implementation uses JCA Signature and accepts standard PKCS#8 private / X.509 public DER keys represented as Base64 or PEM text.
- Supported signature algorithms are explicitly allow-listed (standard RSA, ECDSA, DSA digest variants and Ed25519/Ed448). Unsupported algorithms, malformed keys and oversized inputs fail as typed RPC errors. Output is lowercase hexadecimal.
- Added tests using a generated RSA key pair and independent JCA verification, PEM wrapping, malformed key and unsupported-algorithm cases. Also extended the injected-wrapper contract test.
- This is not full Hutool KeyUtil/Sign parity: alternate key containers, provider-specific algorithms and key formats are not implemented. No compilation, unit test, Android CI or API 28 WebView integration result is claimed yet.


## 2026-12-03 CI #4582 signature helper validation

- Android Debug workflow [#4582](https://github.com/xkszds/badcat-legado-client/actions/runs/46952301337), commit `caf0413214ef2c3aa00df72016c39a1d17eb9250`, passed contract unit tests (including app unit tests), pinned Rhino artifact restore/integrity, bounded Rhino host tests, Debug APK assembly and APK artifact upload.
- At the latest inspection, the API 28 emulator install/launch and best-effort live-source probe steps were still running. Do not mark emulator or live-source acceptance complete until the workflow finishes and their reports are inspected.
- The `createSignHexAwait` implementation and RSA/PEM regression tests are therefore covered by the passed unit-test step for this commit, but the helper still has the documented bounded JCA-vs-Hutool compatibility limits.

## 2026-12-03 WebView file/download/import helper implementation

- Added opt-in raw response bytes to the source transport. The default is off; only a WebView download request sets `preserveBodyBytes=true`, so ordinary source responses do not retain a second copy of their body in memory.
- Added the URL option `type` to the resolved URL model with a short alphanumeric extension allow-list.
- Added `downloadFileAwait`, `readTxtFileAwait` and `importScriptAwait` RPC handlers and Promise wrapper names. Binary downloads use the established source request client, then write atomically to an app-private source-hashed cache. Returned paths are opaque and scoped to the same source; traversal and cross-source reads are rejected.
- Remote imported scripts are fetched through the source client and cached per source. Local imports/read operations accept only paths emitted by this adapter. Explicit charset and UTF BOM detection are supported with UTF-8 fallback.
- URL `js`/`bodyJs` transforms and WebView-rendered downloads are rejected explicitly rather than silently bypassed; exact upstream EncodingDetect and legacy external-cache path interoperability are not claimed.
- This code increment is committed after #4582 and needs its own fresh current-head CI; no build/test result is claimed yet.


## 2026-12-03 WebView AnalyzeRule request context — bounded increment

- [x] Carry the active request key/page from search and explore into WebView RPC; carry available book identity for detail/TOC/content and chapter identity/title/page for content parsing.
- [x] Preserve request-scoped mutable variables across successive WebView RPC calls. `getStringAwait` now applies Legado @put/@get expansion to the active document and reads/writes this request-local state before falling back to the existing source variable store.
- [x] `run` receives key/page/title/src/fromBookInfo scalar bindings and object-shaped `book`, `chapter`, `chapters` and `infoMap` values built from metadata currently available (empty objects/arrays when the host has no corresponding data).
- [ ] Full upstream AnalyzeRule parity remains open: concrete BaseBook/BookChapter instances and their methods, durable book/chapter variable scopes, `java.get/put` AnalyzeRule delegation, local paraIndex/paraData bindings, complete SourceRule.makeUpRule() interpolation/capture/replace sequencing, JS/WebJS selectors and full inherited RssJsExtensions surface.
- [ ] Add/complete regression tests and validate this increment with current-head contract/app tests, Rhino tests, Debug APK assembly and Android API 28 emulator. No validation result is claimed for this code-only increment.


## 2026-12-03 AnalyzeRule variable scope and TOC context — implementation pending validation

- [x] Persist `@put/@get` values in chapter scope first, then book scope, then source scope, following the pinned AnalyzeRule lookup order. Scope keys are URL-safe encoded and stored in the existing source-private durable key-value store.
- [x] Carry accumulated TOC chapter rows into subsequent paginated WebView requests; provide only fields known to the current engine models.
- [x] Pass stable book/chapter identities into the WebView RPC rule-expansion path; content requests expose current chapter URL and known chapter flags.
- [ ] Full upstream `BaseBook` / `BookChapter` object parity and methods remain unimplemented. `nextChapterUrl` is intentionally not fabricated because the current content-service contract does not receive the next chapter in the book catalog.
- [ ] `java.get/put` inside source JavaScript still uses the source-level bridge and is not delegated to active AnalyzeRule book/chapter objects. Full JS/WebJS selectors, paraIndex/paraData, and SourceRule.makeUpRule() sequencing remain open.
- [ ] Current-head contract/app tests, Rhino tests, Debug APK assembly and API 28 emulator validation are required; no pass is claimed until reports complete.


## 2026-12-03 AnalyzeRule live JS object and variable bridge — code pending CI

- [x] Add a dedicated `evaluateAnalyzeRule` runtime entry point so normal source JavaScript stays isolated from per-book/per-chapter state.
- [x] WebView `run` and JavaScript-valued `@put` assignments now execute with request-scoped `book`, `chapter`, `chapters`, and `infoMap` objects plus a contextual `java` facade.
- [x] Implement `java.put/get` semantics with chapter → book → source write/read precedence; expose `book.putVariable/getVariable`, `putCustomVariable/getCustomVariable`, `getKindList`, and chapter variable methods. Durable keys are source-isolated and URL-scope encoded.
- [x] Bind `paraIndex` and `paraData` when supplied by the active context; `java.get('bookName')` and `java.get('title')` resolve from known book/chapter metadata.
- [x] Expand TOC chapter JS objects with the known upstream fields `baseUrl`, `bookUrl`, `isVolume`, `isVip`, and `isPay`; preserve source origin metadata on book context.
- [ ] These are compatibility adapters, not actual upstream `BaseBook` / `BookChapter` JVM instances. Remaining methods, `BatchContentContext` production of `paraIndex/paraData`, `nextChapterUrl` propagation, full inherited `RssJsExtensions`, and complete `SourceRule.makeUpRule()` sequencing remain open.
- [ ] New Rhino regression coverage exercises variable scopes, metadata access and batch bindings. Current-head contract/app tests, bounded Rhino tests, Debug APK assembly and Android API 28 emulator validation are still required; no pass is claimed until CI completes.


## 2026-12-03 CI #4587 AnalyzeRule test placement failure and correction

Android Debug CI #4587 for f66dbeeb34126d0d24303fcd8cfe8a852748b87e reached :app:testDebugUnitTest: Kotlin main and unit-test compilation succeeded, then 221 tests ran with one failure. The only reported failure was LoopbackHttpFixture > initializationError, caused by a new @Test method accidentally being placed inside the private HTTP fixture class. The AnalyzeRule regression itself was therefore not correctly registered in its intended runtime test class. The test has been moved into RhinoSourceScriptRuntimeTest; the fixture remains a non-test helper. A fresh current-head run is required before treating the AnalyzeRule coverage as passed. No APK assembly or API 28 emulator result is available from #4587.


## 2026-12-03 AnalyzeRule Java bridge runtime correction

CI #4588 moved the regression into the correct test class and reached it, but the test found a genuine Rhino interoperability problem: Java method properties are not writable on an object inheriting from a Java bridge via Object.create. The implementation now routes AnalyzeRule variable reads/writes through optional callbacks on the existing RhinoSafeSourceJavaExtensions object, leaving the native Java bridge intact and preserving HTTP URL overloads. The script wrapper no longer shadows Java methods. nextChapterUrl is also exposed/cleaned up when the request context provides it. This is a code correction pending a fresh current-head test/build.


## 2026-12-03 AnalyzeRule nextChapterUrl propagation — implementation pending CI

- The reading-engine contract now has an additive overload accepting the actual TOC `BookChapter` plus an optional next chapter URL; legacy engine implementations remain source-compatible through the URL-based default method.
- The production source adapter passes the chapter title/index and known next URL into `SourceChapterContentService`, which exposes the value as `SourceAnalyzeRuleContext.nextChapterUrl` for AnalyzeRule/WebView JS evaluation.
- The reader supplies the successor URL for chapter turns and retries when the TOC is already available. Initial chapter rendering remains independent of the asynchronous TOC load and therefore does not wait or invent a successor URL.
- A contract regression test checks that the actual request context receives the known next URL. Full TOC object fidelity and actual upstream `BookChapter` JVM model parity remain open. Current-head CI has not yet validated this change.


## 2026-12-03 nextChapterUrl test fixture correction

Android Debug CI #4590 compiled the production contract module but failed at `:integration-contract:compileTestKotlin`: the new test attempted to read `ruleContext` from `SourceHttpRequest`, while the pinned architecture carries AnalyzeRule context on `SourceWebViewRequest`. The fixture now explicitly exercises the WebView URL-option path and captures the context from that adapter boundary. This was a test-fixture compile error; no APK assembly or emulator step ran. The corrected test is pending a fresh CI run.


## 2026-12-03 nextChapterUrl-aware chapter cache identity

Chapter content parsing can depend on AnalyzeRule's `nextChapterUrl`. The parsed-content cache identity now includes that context when present, preventing a prior chapter parse with no successor (or a different successor) from masking the current rule context. A regression test verifies distinct cache lookups for two successor URLs. This change is pending the current-head CI run.


## 2026-12-03 AnalyzeRule model primitive and kind-list parity — code pending CI

- The request adapter serializes known `BookChapter.index` as a JavaScript number and `isVolume/isVip/isPay` as booleans, avoiding truthy string values such as `"false"`. Unknown metadata is preserved unchanged.
- `BaseBook.getKindList()` trims comma/newline-separated categories and removes blank entries while retaining nonblank `wordCount` first, matching the pinned upstream implementation.
- Rhino regression coverage checks primitive types and kind-list normalization. This remains a JS object adapter, not an upstream Room `BaseBook`/`BookChapter` instance; persistence and model side effects are not claimed. Await current-head CI.


## 2026-12-03 BookChapter helper-method compatibility increment — code pending CI

Compared against pinned Legado `BookChapter.kt` at `330e606c4d57e08adc056ff8ab7a4132c784da9a`. The JS chapter adapter now exposes `primaryStr()`, `getAbsoluteURL()`, `getFileName(suffix = "nb")`, and `getFontName()`. Absolute URL resolution preserves the comma + JSON AnalyzeUrl option suffix and the volume-heading special case, using the app's credential-free HTTP(S) URL resolver. Filename generation matches upstream's MD5-16 slice (hex digest chars 8..23) and five-digit index format.

This is method-level JS adapter parity only. `getDisplayTitle()`, `putImgUrl()`, persisted variable-map behavior, Room entity lifecycle and other model side effects are not emulated. The test currently checks these helper outputs and is awaiting current-head CI.


## 2026-12-03 BaseBook custom-variable regression coverage — code pending CI

The existing AnalyzeRule adapter already implements the pinned `BaseBook.putCustomVariable/getCustomVariable` methods through the book-scoped durable variable store. Added a direct Rhino regression assertion that writes and reads the custom value from the `book` object. This closes a test-coverage gap only; it does not add Room entity persistence or imply full BaseBook model parity. Await current-head CI.


## 2026-12-03 Android Debug #4597 compile failure and correction

Android Debug run #4597 for `fef412eafa8ffb0c95ea8f297063464ff37478fe` failed at `:app:compileDebugKotlin`: `analyzeRuleObjectJson` and `analyzeRuleObject` were referenced by the AnalyzeRule wrapper but their helper declarations were absent. This is a genuine production Kotlin compile defect, not an emulator or source-network failure. The current correction adds the missing serializer helpers and maps only upstream-known `BookChapter` primitive fields: `index` to Int, `start/end` to Long, and `isVolume/isVip/isPay` to Boolean; invalid or unknown values remain unchanged. The new head requires fresh contract/Rhino tests and Debug APK CI before validation can be claimed.


## 2026-12-03 AnalyzeUrl option delimiter normalization

A pinned-upstream comparison found a small URL-options mismatch: `BookChapter.getAbsoluteURL()` strips whitespace matched around the comma delimiter and re-emits exactly one comma before the JSON options. The adapter now follows that delimiter normalization while preserving the JSON payload verbatim. The Rhino fixture now supplies whitespace on both sides of the delimiter. Current-head CI is pending.


## 2026-12-03 AnalyzeRule chapter-variable scope regression (#4600)

Android Debug run #4600 for `57af3fcb274ccee44cee5e1e7b18c203307d6b97` passed contract tests and pinned Rhino artifact verification, then failed in the bounded Rhino app tests. The failing assertion showed that the chapter adapter passed `chapter.url` including the AnalyzeUrl comma+JSON options suffix into the chapter-variable scope lookup, while the actual chapter identity is the URL before that suffix. This caused `putChapterVariable` to reject a valid chapter as an unknown scope. The correction at `904d7af9bbe3a9b4167d463f018c87f0fc439c27` normalizes the URL by removing only the comma-delimited JSON options suffix before checking chapter identity and constructing the durable variable key; the options remain intact on the JS chapter object for `getAbsoluteURL()`. A fresh current-head CI run is required; no APK assembly or API 28 emulator validation was reached in #4600.

## 2026-12-03 Android Debug #4601 test expectation correction

Android Debug run #4601 (46968162368) for code commit 904d7af9bbe3a9b4167d463f018c87f0fc439c27 passed the integration contract tests, pinned Rhino artifact restore/integrity checks and Kotlin compilation, then failed one app unit test: RhinoSourceScriptRuntimeTest.analyzeRuleRunBindsBookChapterVariablesAndBatchFields (221 tests, 1 failed, 4 skipped). The XML/HTML test report showed a test expectation mismatch, not a runtime exception: the expected value incorrectly used commas instead of the script's join('|') separators, and expected BookChapter.primaryStr() to strip AnalyzeUrl option whitespace even though upstream semantics concatenate the raw chapter URL. The implementation's getAbsoluteURL() output correctly normalizes the delimiter to one comma while preserving the JSON options. The fixture expectation was corrected in commit 41e3e42315e95cb5551ee9bd31525f4c2df3ac31; a fresh current-head CI run is required. APK assembly, API 28 emulator, and live source steps were skipped in #4601.

## 2026-12-03 correction to #4601 diagnosis and #4605 regression result

Review of the retained XML test reports clarifies the exact fixture issue. In #4601, the test expected comma-separated values for every field appended by the AnalyzeRule script, while the script uses join('|'); it also expected primaryStr() to remove whitespace around the raw AnalyzeUrl options suffix, which upstream primaryStr() does not do. getAbsoluteURL() is the separate method that normalizes whitespace around the comma and preserves the JSON options. The earlier note's claim that the whole failure was already corrected by commit 41e3e423 was premature.

Android Debug #4605 (run 46969274802, head 891fae3107b496eaa6ee005cbc4e4347dc62cf09) passed contract tests, pinned Rhino artifact restore/integrity checks, and Kotlin compilation, then failed one app unit test. Its XML report shows the same test still expected commas between the final filename fields, while the script output uses vertical bars. The fixture has now been corrected in 10eae835e1f9fbe7f02936f9e4e6d3a92c0f10b9: the raw primaryStr() input retains its original whitespace, and all appended AnalyzeRule result fields are pipe-separated. No runtime code was changed for this assertion mismatch. APK assembly, API 28 emulator launch, and live source tests were skipped in #4605; a fresh CI run on the corrected head is required.


## 2026-12-03 Android Debug #4607 API 28 install timeout

Android Debug run #4607 (`46970202553`, head `6a053e04671c54e87d254d9edb8dd22c5c7eac34`) passed contract tests, pinned Rhino artifact and extension-source restoration/integrity checks, bounded Rhino host tests, Kotlin compilation, Debug APK assembly and APK artifact upload. The API 28 emulator booted successfully (`sys.boot_completed=1`, reported boot duration about 104 seconds). The subsequent `adb install -r app/build/outputs/apk/debug/app-debug.apk` command then remained unresolved until its 120-second timeout; no `INSTALL_FAILED_*` or package-manager install error was captured. The job stopped before force-stop, launcher invocation, process check, version check, or live-source probes. This is an emulator install-stage timeout, not evidence of an app launch crash, and API 28 install/launch acceptance remains unverified. Workflow lint #424 passed. Runs #4603/#4604/#4606 cancelled after replacement commits are not failures.

## 2026-12-03 chapter display-title runtime increment — pending validation

Commit 61dbf2025309b994b12742b58936211b8bdfca36 adds the default Legado BookChapter.getDisplayTitle() adapter for the active WebView AnalyzeRule chapter snapshot. The catalog-backed title executor filters title-scope rules, applies sort order, removes CR/LF only, retains nonblank intermediate results, disables a timed-out rule and continues. The Android factory injects the same replacement service into chapter loading and WebView RPC; Rhino binds chapter.getDisplayTitle() to the precomputed snapshot.

Added contract tests cover title order/scope, line breaks, timeout disable-and-continue and @js: book/chapter context; an app Rhino test covers the JS method binding. The implementation is uncompiled and unverified until a fresh current-head CI run completes. Chinese-converter preference and explicit upstream override arguments remain unsupported.

## 2026-12-03 Android Debug #4610 title-display test fixture failures

Android Debug #4610 (run 46978370888, head a5d0827da3f0957f88f34628b68195fef7eaec6a) stopped in `:integration-contract:test`: 499 tests ran and two newly added display-title tests failed. The line-break fixture used the literal characters `\\r\\n` instead of actual CR/LF, so it did not exercise the upstream `[\\r\\n]` removal behavior. The timeout fixture's regex was anchored to `a` at the beginning while the test title began with `Chapter `, so it completed immediately and never entered the timeout-disable path. No Kotlin compile, APK assembly, API 28 emulator or live-source step ran. The fixtures are corrected to use actual CR/LF and a catastrophic regex anchored after `Chapter `. These are test-fixture corrections; the next current-head CI must demonstrate both tests passing before this increment is accepted.


## 2026-12-03 WebView Cookie utility regression fixture (#4612)

Android Debug #4612 (run 46982596978, commit `186db8442c538519a2bb5ae4e4e43ee8cec97f24`) passed integration contract tests, pinned Rhino artifact restore/integrity and extension-source restore, and compiled the Android app and unit tests. It then failed one app unit test: `SourceWebViewJavaBridgeContractTest.utilityDelegateSupportsUriEncodingAndSourceScopedStorage`. The fixture asserted CookieManager output but had omitted the injected `cookieReader`, so the bridge correctly returned its default empty cookie string. This is a test-fixture wiring error, not evidence of a CookieManager runtime failure. The fixture now supplies the same deterministic cookie string as the other bridge test. APK assembly, API 28 emulator install/launch and live-source probes were skipped. A fresh current-head CI is required.


## 2026-12-03 WebView synchronous AnalyzeRule selector slice

A request-local adapter now supplies the supported synchronous document selector methods to rule-mode WebView JavaScript. It reuses the shared selector dispatcher and keeps mutable content/base/redirect URL state isolated per WebView job. Regression tests cover scalar/list extraction, explicit content, state updates and fail-closed unsupported cases. This is a bounded selector slice only; JS/WebJS, @put/@get, URL-fetch overloads, element object semantics and full upstream AnalyzeRule sequencing remain incomplete. Current-head CI validation is pending.


## 2026-12-03 Android Debug #4614 Kotlin visibility compile failure

Android Debug #4614 (run 46986800890, head 802f0bb9531110251c650ee2d758b921318679cb) passed integration contract tests and restored/verified the pinned Rhino artifact and extension sources. It then failed during `:app:compileDebugKotlin` before the bounded Rhino host tests could start: public `SourceWebViewJavaBridge` exposed the internal constructor parameter type `SourceWebViewAnalyzeRuleContext`. The workflow step label therefore says Rhino host tests failed, but the actual failure is Kotlin compilation, not a Rhino assertion. APK assembly, API 28 emulator install/launch and live-source checks were skipped. The bridge class is now internal because all current construction/use sites are within the app module; a fresh CI run must verify compilation and the downstream stages.


## 2026-12-03 Android Debug #4615 AnalyzeRule selector regression and correction

Android Debug #4615 (run 46987558314, head `5dced82f45f714a5835476482ad3fa8b392712ff`) passed integration contract tests and pinned Rhino artifact/extension-source restore and integrity checks, then failed one app unit test: `SourceWebViewJavaBridgeContractTest.analyzeRuleSynchronousSelectorsUseRequestScopedContentAndPreserveListResults`. The retained XML report identifies the exact assertion: explicit fragment content `<li>X</li><li>Y</li>` returned only `[X]` instead of `[X, Y]`. This was a parser fragment-context bug: the context normalizer retained only the first list item, and the collection path reparsed the raw orphan fragment. The correction retains the full `ul`/table/select/dl wrapper and builds the collection document from that normalized wrapper. The same commit removes the service's incorrect initialization of `redirectUrl` to the initial `baseUrl`; now `setBaseUrl()` controls relative URL resolution until an explicit `setRedirectUrl()` override is supplied. Regression tests cover both sibling list items and the base/redirect URL precedence. APK assembly, API 28 emulator, Rhino host tests and live source probes were skipped in #4615. All new changes require a fresh current-head CI run.


## 2026-12-03 WebView AnalyzeRule SourceRule pipeline — code pending CI

The current batch extends the previous selector-only adapter with pinned-upstream SourceRule preparation: source-scoped `@put:{...}` and `@get:{key}`, recursive nested selector interpolation, `##regex##replacement` and replace-first semantics, and the `getString/getStringList(..., isUrl)` overloads. Regex replacement uses the existing deadline-bounded evaluator. The dedicated WebView process uses the source-scoped private key-value store with an AnalyzeRule-specific key prefix. Host-side getElement/getElements preserve CSS element wrappers and regex capture arrays; arbitrary objects are not exposed through the Android bridge.

New regressions cover variable write/read order, nested selectors, replacement modes, URL fallback/resolution, CSS element wrappers and regex capture arrays. JS and WebJS execution, XPath/JSONPath element object parity, NativeObject/LinkedTreeMap behavior and full upstream model context remain unsupported. This batch has not yet been committed or CI-tested. Older #4616 is running against the prior selector-only head and is not validation of this batch.

## 2026-12-03 Android Debug #4617 — AnalyzeRule SourceRule batch and live corpus result

Run [#4617](https://github.com/xkszds/badcat-legado-client/actions/runs/46991017490) completed successfully for commit `9c9c61004f44342dfb8e1ff9514bac5ea75c53dd`. Contract tests, pinned Rhino artifact verification, Rhino extension restoration, bounded Rhino host tests, Debug APK assembly/upload, and API 28 emulator install/launcher smoke all passed.

The best-effort production Kotlin live-source test executed but did not pass: 4 JUnit tests, 0 skipped, 4 failed. The curated static-rule corpus completed 4/16 full search → detail → TOC → chapter-content flows (笔趣阁5、一起看看、笔趣阁14、万象书城1); 12/16 failed. Ten failures were transport/HTTP outcomes before rule parsing: HTTP 522, 502, 520, 403, HTTP/2 PROTOCOL_ERROR, or TCP connect timeouts. Two responses were HTTP 200 but yielded zero search candidates:
- 万层中文 returned 8,346 HTML characters with a visibly mojibaked Chinese title/body preview. The response Content-Type was `text/html` without a charset; the production client decoded it as UTF-8 without consulting the page's meta charset. This is a confirmed response-decoding defect and is being fixed in the next batch.
- 晋江书斋 returned JSON `code=1055` with a data object and no items. This is not yet attributable to selector parsing; the API's rejection semantics and source token/configuration need separate investigation.

Independent live checks passed: Feisuzhong/Bixiange GBK POST search → detail → paginated TOC → chapter content, and Pinshuzhai search → detail → 1,650-chapter TOC → chapter content. These successes do not imply broad source compatibility. The workflow's best-effort live step uses `continue-on-error`; therefore overall CI success must not be read as a 16/16 corpus pass.

## 2026-12-03 Android Debug #4618 charset decoder compile failure

Run [#4618](https://github.com/xkszds/badcat-legado-client/actions/runs/46994137819) for commit `5d4a05a5c47489f722d0ae1aab0327441ba994bc` stopped at `:integration-contract:compileKotlin`. The exact compiler errors were three unresolved `ByteArray.startsWith` references in the new BOM detector. No contract tests executed; Rhino checks, APK assembly, API 28 emulator and live-source probes were skipped. This is a Kotlin compile error in the new charset patch, not a source/network result. The correction replaces those calls with an explicit byte-prefix comparison and also normalizes the meta-charset regex and local HTTP fixture line endings before the next CI run.


## 2026-12-03 Android Debug #4619 — charset decoder and API 28 validation

Run [#4619](https://github.com/xkszds/badcat-legado-client/actions/runs/46994491682) for commit `e7ecd2db3e0ad6f6b9de2875e040066cb4ea4fb9` completed with workflow conclusion `success`. Contract unit tests, pinned Rhino artifact/source verification, bounded Rhino host tests, Debug APK assembly/upload, and Android API 28 emulator install/launcher smoke all passed.

The best-effort imported Kotlin live-source corpus completed only 4/16 full search → detail → TOC → chapter-content reads: 笔趣阁5、一起看看、笔趣阁14、万象书城1. Ten sources failed before selector parsing due HTTP 522/502/520/403, HTTP/2 PROTOCOL_ERROR, or TCP connect timeouts. Two HTTP 200 responses produced zero candidates:
- 万层中文 now decodes to readable Chinese; the response title/body are no longer mojibake. The live search page itself explicitly reports 0 results for the probe keyword, so this run does not establish a charset-related parser failure.
- 晋江书斋 returned JSON `code=1055` with no items; this remains an API rejection/source configuration investigation, not a confirmed selector defect.

The live corpus step is configured as best-effort, so its failures do not change the workflow's overall success. This run validates build/API 28 launch and the charset fixture, not broad live-source compatibility or release readiness.

## 2026-12-03 Android Debug #4623 — AnalyzeRule baseline and live corpus

Run [#4623](https://github.com/xkszds/badcat-legado-client/actions/runs/46997419861) completed with workflow conclusion `success` for commit `4dedf1fe263f1f18d7026e314c5ff6ffda5dbc67`. Contract tests, pinned Rhino artifact/extension verification, Rhino host tests, Debug APK assembly/upload and Android API 28 emulator install/launcher smoke passed.

The best-effort production Kotlin imported-source corpus still completed only 4/16 full search → detail → TOC → chapter-content flows. Twelve failed: most were HTTP/transport failures before selector parsing (including 522/502/520/403, HTTP/2 PROTOCOL_ERROR and TCP connect timeouts); one endpoint returned HTTP 404. The CI's four live JUnit tests consequently failed, but that step is configured `continue-on-error`, so it does not change the workflow conclusion. This is not evidence that those selector rules are defective and is not a 16-source compatibility pass. The complete report is retained as the run's `badcat-imported-kotlin-engine-live-reading-report` artifact.

The next capture-reference correction is committed separately and awaits its own CI; #4623 does not validate that new code.


## 2026-12-03 WebView AnalyzeRule scoped-variable IPC — code pending CI

The current batch extends the isolated WebView request payload with the active `SourceAnalyzeRuleContext`. The service now initializes synchronous AnalyzeRule state with the request's local variables and a scoped store that reads chapter → book → source, writes to the nearest chapter/book scope, and resolves `bookName`/`title` from the supplied metadata. The client rejects oversized context maps, chapter lists, URLs and aggregate string payloads before writing the IPC file.

Regression tests cover chapter/book/source precedence, nearest-scope writes and request-local values. Current-head contract/app tests, Rhino tests, Debug APK assembly and API 28 emulator validation are pending.


## 2026-12-03 Android Debug #4626 — scoped AnalyzeRule handoff validation

Run [#4626](https://github.com/xkszds/badcat-legado-client/actions/runs/47001355355) completed with workflow conclusion success for commit 44a8427f40d7cd24352df44790fb993980a4d8ba. Contract tests, pinned Rhino artifact/extension verification, Rhino host tests, Debug APK assembly/upload and Android API 28 emulator install/launcher smoke passed. The imported-source live-reading report was uploaded as a best-effort artifact; its step does not gate the overall workflow conclusion. The separate build workflow #443 for the same commit also completed successfully.

The next change adds an ordered SourceRule stage parser and is not covered by #4626; validate it in a new current-head CI.


## 2026-12-03 CI #4627 — stage parser test failure and correction

Run [#4627](https://github.com/xkszds/badcat-legado-client/actions/runs/47004080339) failed in :integration-contract:test: the new parser's raw Kotlin regexes had an extra backslash layer, so <js>, @js: and @webjs: markers were not recognized. All four new parser tests failed for that shared cause; compilation itself succeeded. The correction replaces the escaped character classes with scoped DOTALL patterns and orders independent JS/WebJS markers by source position. A fresh CI is required; this failed run is recorded as a genuine test failure, not a pass.


## 2026-12-03 CI #4628 — WebJS fixture mismatch

Run [#4628](https://github.com/xkszds/badcat-legado-client/actions/runs/47004702308) failed one of 509 contract tests. The corrected <js>, @js: and @webjs: marker patterns were recognized; the sole failure expected a later <js> stage to split out of an earlier @webjs: payload. That expectation contradicts pinned upstream WebJS_PATTERN, whose greedy capture consumes the remainder. The test now covers inline JS followed by a terminal WebJS stage. The failure is recorded; new CI required.



## 2026-12-03 WebView AnalyzeRule HTML4 scalar decoding — code pending CI

Added the pinned Legado Commons Text 1.13.1 dependency to the Android app and mirrored upstream HTML4 unescaping for scalar `getString`, `@put` assignment values and nested `{{rule}}` calls. Regression tests cover scalar JSONPath, variable reads, assignment storage, nested selector interpolation and unchanged list values. This increment is not yet validated: current-head contract/Rhino tests, Debug APK assembly and API 28 emulator install/launch must pass before marking it green.

## 2026-12-03 Rhino java.getString HTML4 scalar decoding

The Rhino `java.getString()` callbacks now apply the pinned Legado scalar HTML4 entity decoding after rule evaluation, both for the current AnalyzeRule document and the overload receiving explicit content. `java.getStringList()` remains unchanged and does not decode list items. Regression coverage checks current-content scalar decoding, explicit-content scalar decoding and raw list values. This is a bounded bridge-parity correction; it does not imply full AnalyzeRule object or JS/WebJS selector parity.


## 2026-12-03 Android Debug #4632 — Rhino 测试源码转义失败

Run [#4632](https://github.com/xkszds/badcat-legado-client/actions/runs/47012037370) for commit `9d90cfdbf840fb4ad22a9db6611197f5e1081c41` failed at `:app:compileDebugUnitTestKotlin`. Production Kotlin compilation completed, but `RhinoSourceScriptRuntimeTest.kt:652` used an incorrectly escaped JSON string inside a Kotlin ordinary string. The compiler parsed `title` and `Y` as Kotlin tokens and reported unresolved references/syntax errors. The bounded Rhino test step therefore did not run; Debug APK assembly, API 28 emulator install/launch and live-source checks were skipped. Separate build workflow #449 for the same head completed successfully, but does not replace the failed unit-test gate. The test fixture is corrected by using a Kotlin triple-quoted string for the embedded JSON; a fresh full CI must pass before this batch is accepted.


## 2026-12-03 typed AnalyzeRule element pipeline — pending validation

After #4633 completed successfully on `0f24779`, this increment added typed JSONPath/XPath/CSS/regex collection values, retained the legacy string adapter, and connected typed values to Rhino `java.getElement/getElements`. Focused JSON/XPath contract tests and Rhino object/node-kind tests were added. No test or APK result is claimed until the new current-head CI completes.


## 2026-12-03 Android Debug #4634 — typed dispatcher compile failure

Run [#4634](https://github.com/xkszds/badcat-legado-client/actions/runs/47015468598) for commit `270bcb34a9adb1f3e0c5cd65ac3f92359c7c1697` failed at `:integration-contract:compileKotlin`. The typed collection dispatcher was partially applied: regex conversion passed a third typed-value argument to `CollectionElement`, but the data class and selector dispatch still had the legacy two-field/string-only shape. No contract tests ran; APK assembly, Rhino tests and emulator/live-source checks were skipped. The correction must complete the typed field, typed CSS/XPath/JSON dispatch, typed regex fallback and compatibility string mapping before a fresh CI run.


## 2026-12-03 Android Debug #4635 — XPath test fixture compile failure

Run [#4635](https://github.com/xkszds/badcat-legado-client/actions/runs/47015877972) for commit `bcd8cb9f13551c14261f967c08b828c41f820f8d` passed production `:integration-contract:compileKotlin`, then failed at `:integration-contract:compileTestKotlin`. The new XPath typed-node test used a markup expectation with an extra backslash before the quote, terminating the Kotlin string early and producing parser errors at line 102. No contract test execution, app/Rhino tests, APK assembly, emulator or live-source validation occurred. The fixture is corrected with a Kotlin triple-quoted string. The next cohesive patch also preserves CSS sibling selection context and adds JSON array/null regression coverage.


## 2026-12-03 Android Debug #4636 — JSON collection and XPath node-kind regressions

Run [#4636](https://github.com/xkszds/badcat-legado-client/actions/runs/47016125308) for commit `11035e1bc55202c469427a8f55525e52dbe1ea63` compiled production and test sources, then executed 512 contract tests with 5 failures. Four imported JSON search fixtures returned zero books because the typed adapter treated a collection-root JSON array (for example `$.data`) as one array-valued row instead of expanding it into bookList rows. One XPath regression showed JsoupXpath represents `text()` results as a synthetic `JX_TEXT` Element, so `JXNode.isElement` alone incorrectly classified it as a real element. The correction restores array expansion at collection roots while retaining nested arrays inside each row, preserves typed JSON null, and classifies the synthetic `JX_TEXT` pseudo-node as text.


## 2026-12-03 Android Debug #4637 — stale JSON array assertion

Run [#4637](https://github.com/xkszds/badcat-legado-client/actions/runs/47016660908) for commit `5b0bad762d9a13e7f1a447647d9ff67d2746c77e` compiled and executed 513 contract tests; 512 passed and one newly added JSON typed-selection test failed with `List has more than one element`. The stale assertion called `single()` for `$.books`, although collection-root arrays intentionally expand into multiple book rows. The four previously failing imported JSON source tests and the XPath JX_TEXT test passed in this run. The test now asserts two rows and verifies the row object type. App/Rhino tests, APK assembly, emulator and live-source checks were skipped after the contract test failure.


## 2026-12-03 Android Debug #4638 — Rhino list adapter compile failure

Run [#4638](https://github.com/xkszds/badcat-legado-client/actions/runs/47017119346) passed all contract tests, then failed at `:app:compileDebugKotlin`. The new generic Rhino list adapter had three integration errors: its declarations were placed before imports, its internal class type leaked through the public `RhinoSafeSourceJavaExtensions` constructor/method signatures, and two `ruleElementsReader` fallback branches still returned ordinary `List<Any?>` instead of the wrapper type. The fix moves declarations after imports, makes the wrapper public, and aligns both fallback branches. The bounded Rhino tests, Debug APK, API 28 emulator and live-source checks did not run.


## 2026-12-03 Android Debug #4639 — one XPath Rhino assertion failure

Run [#4639](https://github.com/xkszds/badcat-legado-client/actions/runs/47017591593) passed the contract suite, compiled the Android app and executed 245 app unit tests; 244 passed and one failed. The only failure was the new XPath Rhino assertion reading `node.isElement` and `node.isText` as properties. Rhino exposes the Java boolean getters as callable methods, so the script must call `node.isElement()` and `node.isText()`. The report confirms JSON object property access, explicit JSON null, CSS sibling context and collection wrapper tests passed. APK assembly, API 28 emulator and live-source steps were skipped after the one unit-test failure.


## 2026-12-03 Android Debug #4640 — XPath scalar test fixture correction

Run #4640 passed Kotlin compilation and 513/514 contract tests. The sole failure was the test fixture's use of XPath `boolean()`, which is not registered by the pinned JsoupXpath function set. The boolean case was subsequently changed to use the registered `not()` function. This was a fixture incompatibility, not a numeric accessor failure.

## 2026-12-03 Android Debug #4641 — XPath boolean fixture correction

Run #4641 passed Kotlin compilation and 513/514 contract tests. The only failure was the boolean scalar fixture using a nested location path as the argument to the pinned JsoupXpath `not()` function; that expression shape is not supported by this parser version. The regression now isolates boolean scalar conversion with the supported numeric-literal expression `not(0)`, whose result is Boolean false. The next run also includes the Rhino JXNode facade extension; no current-head result is claimed yet.


## 2026-12-03 Android Debug #4642 — XPath numeric accessor correction

Run #4642 again reached 513/514 contract tests, but the count() regression now failed because the attempted workaround called `JXNode.asDouble()` on a Long-backed numeric node. The pinned JXNode implementation uses strict casts in `asDouble()` and `asLong()`; however, `JXDocument.selN()` normalizes integer results to Long and decimal results to Double, so its `JXNode.value()` dispatches correctly for normal parser-produced nodes. The typed evaluator now retains that value, and the Rhino facade converts the captured Number safely for `asDouble()`/`asLong()`. This corrects the over-broad Integer-cast diagnosis recorded above; fresh CI is required.


## 2026-12-03 Android Debug #4643 — Rhino XPath facade test failures

Run [#4643](https://github.com/xkszds/badcat-legado-client/actions/runs/47019792820) passed all contract tests and app Kotlin compilation, then failed two Rhino tests. One old fixture still called the unregistered XPath `boolean()` function. The new JXNode test expected numeric values to stringify as `2.0` and element `asString()` to return text, but Rhino correctly stringified the numeric values as `2` and pinned JXNode.asString() returns element outer HTML. The tests are corrected to use `not(0)`, access list results with `.get(0)`, and assert the upstream string form. This run did not reach APK assembly or API 28 emulator validation.

The same review found a production compatibility gap beyond those assertions: pinned AnalyzeRule.getElement() returns a mode-specific object (CSS Elements collection, XPath JXNode list, JSON object/array/scalar, or regex capture list), while getElements() returns a collection. The adapter had been taking only the first item for getElement(). The next batch corrects those result shapes, preserves JSON root arrays, and keeps getElements() replacement-free as in upstream.


## 2026-12-03 Android Debug #4644 — primary gates passed; best-effort live-source batch recorded

Run [#4644](https://github.com/xkszds/badcat-legado-client/actions/runs/47020738669), commit `b6cc8144da6166f9add3690d5652bc6ed5b87020`, completed with workflow conclusion `success`. The primary unit-test task ran 247 tests (4 skipped, 0 failures); bounded Rhino host tests passed; Debug APK assembly and API 28 emulator install/launch passed.

The separate best-effort production Kotlin imported-source smoke task did run, but its test report contains 4 tests with 4 failures and was allowed to continue by workflow policy. Its curated corpus completed full search → detail → TOC → content for 4/16 sources: 笔趣阁5, 一起看看, 笔趣阁14 and 万象书城1. The other 12 failures were: 10 transport/server responses (522, HTTP/2 PROTOCOL_ERROR, 502, 520, 403, and connect timeouts) and 2 successful HTTP responses with no usable search candidates (万层中文 returned an explicit 0-results HTML page; 晋江书斋 returned JSON code 1055 with no items). Separate smoke tests also observed connect timeouts for 零零小说 and 唐三中文, and HTTP 404 for 笔趣阁fun.

The request traces show these connect-timeout cases spent about 40–44 seconds in HTTP and only 4–10 ms in rule/orchestration; they timed out before a response body reached the parser. Those specific failures are transport/server availability, not parser execution. The two empty-result cases are not yet evidence of a parser defect: one page explicitly reports zero results for the test keyword, and the other API response is an error object without an items array. Bixiange's GBK POST → detail → AJAX TOC → content and Pinshuzhai's search → detail → 1,650-chapter TOC → content smoke reports passed. The best-effort failures remain visible and are not counted as successful source compatibility.


## 2026-12-03 Android Debug #4645 — Rhino test assertion compile failure

Run [#4645](https://github.com/xkszds/badcat-legado-client/actions/runs/47023258930) for commit `383ad2eb509fb96dc03aefd20552884058c2d31e` passed the integration-contract tests and pinned Rhino artifact/source restoration and verification, then failed at `:app:compileDebugUnitTestKotlin`. The two new typed-element failure assertions called `assertIs`, which is not imported or available in this JUnit test source. This is a test-source compilation defect; it does not indicate a production parser failure. Debug APK assembly, API 28 emulator install/launch and best-effort live-source checks were skipped. The assertions are rewritten using the already imported JUnit `assertTrue` with explicit `EngineResult.Failure` type checks; a fresh full CI is required before accepting the batch.


## 2026-12-03 Android Debug #4646 — corrected test suite and API 28 gate passed

Run [#4646](https://github.com/xkszds/badcat-legado-client/actions/runs/47023882801) for commit `bfce22f4cc9fc8f5bd0c4c4319fbed2ed91b6562` completed successfully. Contract tests, pinned Rhino artifact restore and integrity verification, bounded Rhino host tests, Debug APK assembly/upload, and Android API 28 emulator install/launcher-process checks all passed. Best-effort live-source steps and report uploads also completed; their individual source outcomes must be read from the uploaded reports and are not implied by workflow success. The previous #4645 failure was limited to two test-source `assertIs` calls unavailable in that test file; replacing them with explicit JUnit `assertTrue` type checks resolved the compilation failure.

## 2026-12-03 AnalyzeRule stage parser increment

The next compatibility batch adds stage-local regex replacement metadata and upstream-compatible capture interpolation parsing/tests. This does not yet connect the parser to a complete production ordered-stage executor; CSS/XPath/JSONPath → Rhino JS → WebJS execution and native result handoff remain open.


## 2026-12-03 Android Debug #4647 / #4648 — capture interpolation regex escaping

- Run [#4647](https://github.com/xkszds/badcat-legado-client/actions/runs/47027928771) for commit `05bf22576423b604e974888a0722c1c729af254e` was cancelled when a newer commit was pushed before the run finished. This was an avoidable overlap; future batches must wait for the current full CI to finish before pushing another commit.
- Run [#4648](https://github.com/xkszds/badcat-legado-client/actions/runs/47027978793) for commit `115304effd32cd2b274e819e8a46f37b25d7c9b0` failed in the contract test task: 518 tests ran, 2 failed. The raw Kotlin regex strings for capture references contained an extra escaping layer, so `$1` was not matched and the stage remained DEFAULT instead of REGEX. The replacement-regex fixture also supplied two literal backslashes instead of one.
- No Rhino host tests, Debug APK assembly, API 28 emulator checks or live-source checks ran in #4648 because the contract test task failed. Workflow lint #465 passed.
- The next fix removes the extra escaping in both capture patterns and corrects the fixture input. Re-run the full CI before accepting this parser increment. The production ordered AnalyzeRule executor remains incomplete.


## CI scope reset before core WebView completion (2026-12-03)

- User-directed CI scope: **only contract tests and bounded Rhino host tests** run before the production WebView execution chain is complete.
- Removed from the recurring workflow: Debug APK assembly/upload, Android API 28 emulator install/launch, live imported-source probes, public source-repository probes, and curated/large source-corpus preparation and reading. These are not current CI acceptance gates and must not be reintroduced before the user requests a new scope after core WebView completion.
- Source-corpus validation is explicitly removed as well; no bulk/large-source validation is part of the current CI.
- Last pre-scope-change run #4649 (`568ca5b7be9529d87da89fcce5a0ca3a918c6303`) completed successfully. It included contract tests, bounded Rhino tests, APK/emulator checks and best-effort online/corpus probes. Its historical success is recorded only; it does not change the new two-check CI policy.
- New CI policy is deliberately narrow: `:integration-contract:test` and `:app:testDebugUnitTest` (bounded Rhino host tests). Passing these means only the contract and Rhino test suites passed; it does not establish WebView compatibility, full source compatibility, APK readiness or device acceptance.


## 2026-12-03 ordered AnalyzeRule pipeline executor (pending CI)

- Added a contract-level ordered executor and focused tests for typed value handoff, regex capture interpolation, stage-local replacement and failure short-circuiting.
- CI policy remains contract + Rhino only before core WebView completion; no large-source corpus, online source probes, emulator/device acceptance or APK assembly was reintroduced.
- This commit does not yet wire the executor into Android Rhino/WebView or the four production parser paths. No full AnalyzeRule compatibility or APK readiness is claimed before CI and subsequent host integration.

## 2026-12-03 WebView native element bridge — CI #47099969710

- Commit: `ac28fabb15c07c1052a45f32fd4ccb684a43187c`
- Core compatibility workflow: [#47099969710](https://github.com/xkszds/badcat-legado-client/actions/runs/47099969710) — success.
- Workflow lint: [#47099969700](https://github.com/xkszds/badcat-legado-client/actions/runs/47099969700) — success.
- Contract tests passed. Pinned Rhino artifact restoration, integrity verification and extension source restoration passed. Bounded Rhino host tests passed.
- Uploaded app unit test reports: 269 tests, 4 skipped, 0 failures. The WebView context/bridge/injection tests include native CSS handles, original parent/ancestor context, XPath nested selection and stale-handle invalidation.
- CI policy remains contract + bounded Rhino only. No APK assembly, emulator/device acceptance, live source probes or source corpus work was run. Do not infer those gates from this workflow.
- WebView core remains in progress; the run validates this increment only.


## 2026-12-03 WebView CSS collection traversal

Corrected LegadoSourceElementList.parents() to include immediate parents as well as higher ancestors for every selected element. This fixes a concrete WebView CSS facade compatibility gap in collection-level .parents(); the focused regression test checks nested section/main containers. Await current-head Core CI.


## 2026-12-03 Core CI #47102388801 — fixture failure

- Commit: `821acfb1664ec18666233ca649007824433b349e`.
- Core compatibility tests: failed at `LegadoSourceElementTest.collectionParentsIncludeImmediateParentsForEverySelectedElement` (529 tests completed, 1 failed). The raw triple-quoted HTML fixture incorrectly escaped quotes in the `class` attribute, leaving literal backslashes; `.chapter` matched no elements and the first assertion failed.
- Workflow lint #47102388762 passed.
- Since contract tests failed, pinned Rhino artifact verification, extension source restoration and bounded Rhino host tests were skipped. No APK build or device tests ran.
- Failure isolated to the new test fixture; corrected it to use unescaped quotes in the Kotlin raw string and re-run Core CI. Do not record CSS implementation as validated until rerun passes.

## 2026-12-03 WebView getElement capture handoff — Core CI #47103102662

- Commit: `1f1cd85a572f5ffbd0dc79e8bbbc53d4cfd08e14`
- Core compatibility workflow: [#47103102662](https://github.com/xkszds/badcat-legado-client/actions/runs/47103102662) — success.
- Workflow lint: [#47103102725](https://github.com/xkszds/badcat-legado-client/actions/runs/47103102725) — success.
- Contract suite: 529 tests passed.
- App unit report: 271 tests, 4 skipped, 0 failures.
- Pinned Rhino artifact restore/integrity verification, extension source restore and bounded Rhino host tests passed.
- This run validates the capture-list handoff and preceding native CSS/XPath bridge increments only. It did not build an APK or run emulator/device acceptance, live source probes or source-corpus checks.
- Remaining WebView work includes `{{JavaScript}}` interpolation, complete capture semantics across all synchronous bridge methods and end-to-end ordered AnalyzeRule execution.


## 2026-12-03 WebView interpolation host correction

A temporary WebView-side `eval()` expansion for `{{JavaScript}}` was removed. It executed expressions in the Android WebView JavaScript engine, not the pinned Legado Rhino AnalyzeRule host, so it did not satisfy upstream semantics and could produce different globals/results. `SourceWebViewAnalyzeRuleContext.prepareRule()` remains fail-closed with an explicit unsupported-host error for JavaScript interpolation. Do not count `{{JavaScript}}` compatibility as implemented until an isolated, bounded callback reaches the pinned Rhino host with the correct source scope and request bindings. The nested regex capture-list handoff and `$1`–`$99` behavior remain separate and are not reverted by this correction.

## 2026-12-03 WebView {{JavaScript}} Rhino callback — Core CI #47140279804

- Commit: `7116fe1d6628d9354626569abd31ba56299a53ad`.
- Core compatibility workflow: [#47140279804](https://github.com/xkszds/badcat-legado-client/actions/runs/47140279804) — success.
- Workflow lint: [#47140279844](https://github.com/xkszds/badcat-legado-client/actions/runs/47140279844) — success.
- Contract test task passed. App unit reports: 277 tests, 4 skipped, 0 failures. Pinned Rhino artifact restoration, integrity verification, extension source restoration and bounded Rhino host tests passed.
- `SourceWebViewAnalyzeRuleContext` now delegates non-rule `{{...}}` interpolation to an injected Rhino evaluator. The isolated WebView service sends a dedicated `analyzeRuleExpression` IPC request to the foreground source runtime and waits on the JavaScript-interface worker thread with a 16-second timeout, bounded arguments/results and request-cancellation cleanup. The WebView main looper is explicitly forbidden from blocking.
- The foreground handler evaluates the expression through `SourceScriptRuntime.evaluateAnalyzeRule`, preserving the existing source-scoped Rhino globals and request AnalyzeRule context. Nested rule interpolation remains on the parser path; WebView-side JavaScript `eval()` is not used.
- This CI validates compilation, contract/app unit tests and the bounded Rhino host. It does **not** exercise an actual Android WebView JavaScript-interface worker/IPC round trip, build an APK, run an emulator/device, or test real imported sources. Therefore `{{JavaScript}}` is wired but not yet accepted as fully compatible.
- Remaining WebView core gates: verify the actual isolated-process synchronous IPC round trip and cancellation under device/runtime conditions; confirm exact upstream result formatting and all request bindings; complete typed capture handoff across all synchronous APIs; execute mixed CSS/XPath/JSONPath → Rhino JS → terminal WebJS stages in upstream order with end-to-end fixtures.

## 2026-12-03 ordered Rhino stage typed-value handoff — Core CI #47142741010

- Commit: `23e9d74ce01fbe2ea32e7e2085f0074c748c32c4`.
- Core compatibility workflow [#47142741010](https://github.com/xkszds/badcat-legado-client/actions/runs/47142741010) — success; workflow lint [#47142740904](https://github.com/xkszds/badcat-legado-client/actions/runs/47142740904) — success.
- App unit reports: 279 tests, 4 skipped, 0 failures. New stage-host regressions verify that JSON objects/arrays are JSON-hydrated in Rhino, primitive number/boolean/null values retain their JS types, and ordinary string results remain strings. Contract tests and bounded Rhino host tests passed.
- The Android ordered-stage Rhino host no longer rejects all non-string inputs: bounded JSON values and regex capture groups are serialized into the binding and restored with `JSON.parse` before the Rhino expression runs. CSS/XPath native wrappers still fail closed when they cannot cross the current Rhino boundary without losing object semantics.
- This is a typed JSON/primitive handoff increment, not complete native model parity. No Android WebView runtime round trip, APK build, emulator/device acceptance or live-source test was run.
- Remaining: make selector stages consume prior typed JSON content rather than silently reverting to the original response body; implement safe CSS/XPath object handoff to Rhino or a compatible native wrapper; validate complete ordered CSS/XPath/JSONPath → Rhino JS → terminal WebJS on production parser paths.

## 2026-12-04 ordered JSONPath handoff CI failure — fixture correction pending

- Current branch HEAD `cc8500e74fe74b65c4a49710c47c6b131399bb25` Core CI [#47145399608](https://github.com/xkszds/badcat-legado-client/actions/runs/47145399608) failed after contract tests passed. App unit tests: 281 completed, 1 failed, 4 skipped.
- Failure: `AndroidLegadoAnalyzeRuleStageHostTest.jsonPathStageConsumesPreviousStructuredJsonStageResult` threw `NoSuchElementException`; the new JSONPath chaining fixture selected an array root without an explicit row selector. The production host compiled; no claim is made that this fixture or the chaining behavior passed.
- Updated the fixture to use explicit `$.data.items[*]` row selection, consistent with the collection-stage `getElements()` contract. A fresh Core CI is required to validate this correction.


## 2026-12-04 WebView CSS typed initial-result handoff

- Implementation commit: `dc11317effb82ed349324c0a3d702192f6aa55e3`; test commit: `21a341856f6ff5c81e842c3ad6e4d7f389768170`.
- The executor now encodes CSS values with the typed WebView element codec; the service reconstructs CSS collections from bounded descriptors against the preloaded HTML and registers request-local Jsoup handles before injection. XPath node descriptors fail closed rather than being flattened.
- Added tests for CSS collection hydration/native handles/parent-next context and unsupported XPath descriptor rejection.
- Workflow lint [#47216800902](https://github.com/xkszds/badcat-legado-client/actions/runs/47216800902) passed for implementation commit `dc11317`. Core CI [#47216800670](https://github.com/xkszds/badcat-legado-client/actions/runs/47216800670) was still in progress at last check and targets `dc11317`, so it does not include test commit `21a3418`. A fresh CI against the latest branch HEAD is still required.
- No APK assemble step or device acceptance has been performed by these Core CI runs.


- Follow-up note: branch HEAD `32af446dcce277883d2af78023abfe91e780f488` includes the test commit `21a3418`. The earlier Core CI on `dc11317` was cancelled while `:integration-contract:test` was running, before app tests/Rhino tests; this is an interrupted run, not a test failure or pass. A clean run against the latest HEAD is required.


- Follow-up CSS handoff correction at commit pending: the first rehydration implementation inferred selected-element order from siblingsHtml, which is ambiguous for detached/nested collections. The corrected codec carries explicit ordered selection items, index, and parent/ancestor chains and reconstructs every collection member from its own snapshot. A detached-selection regression is included; run Core CI on the resulting HEAD before accepting it.


## 2026-12-04 WebView XPath IPC handoff — code pending CI

- Foreground XPathNode and LegadoXPathNodeValue values now pass through AndroidWebJsAnalyzeRuleStageExecutor as typed descriptors instead of failing closed.
- Service-side restoration uses pinned JsoupXpath 2.5.3 JXNode.create(Object) for element, JX_TEXT, String, Long, Double, Boolean and Date kinds. Long values include exact decimal text plus a kind marker; node HTML and scalar strings are bounded. Fresh service-local handles are registered before JS hydration.
- Added element chained-selection, text-pseudo-node, scalar-kind and >2^53 Long precision regressions. Current HEAD still requires the contract/Rhino CI run. No APK assembly, emulator, live-source probe or device acceptance is part of the current pre-WebView-core CI scope.

## 2026-12-04 XPath IPC handoff CI result and correction

- Core CI [#47293016685](https://github.com/xkszds/badcat-legado-client/actions/runs/47293016685) for `9d3ff2b` failed at the app unit-test stage: `SourceWebViewAnalyzeRuleContextTest.xpathElementAndTextNodesSurviveTypedWebViewHandoffAndKeepNativeSelection` threw `NoSuchElementException` at line 330. The test used `//item/text()` on a fixture whose `item` elements had no direct text children; only nested `<child>` elements existed. The XPath selection was correctly empty, making this a fixture defect.
- Contract tests passed; app tests compiled and ran 286 tests (1 failed, 4 skipped). The bounded Rhino host test step was not reached. Workflow lint [#47293016708](https://github.com/xkszds/badcat-legado-client/actions/runs/47293016708) passed. Despite the job label `assemble-debug`, this workflow did not run an APK assembly step.
- Fixture correction commit `ed25bddc64267106431d1340e1a39a5dfbdcbc90` adds direct text nodes to the XPath test data. No workflow run was returned for that commit at the time of this update; fresh Core CI is pending. No APK/device validation is claimed.

## 2026-12-04 Core CI #4796 and WebJS return-value restoration

- Run [#4796](https://github.com/xkszds/badcat-legado-client/actions/runs/47300397644), commit `853ad623f6800833d7c6e72b8143137febc9e875`: contract tests passed; the app test task completed 290 tests with 1 failure and 4 skipped. The single failure was the XPath side of `javascriptStageReceivesNativeCssAndXPathResultsFromPreviousStages`. Its expected value was wrong: JsoupXpath `JXNode.asString()` for an element is serialized element HTML, not descendant text. CSS-to-Rhino `.text()` passed. The fixture now uses `.asElement().text()`; the corrected test has not yet been validated.
- The WebJS executor's previous Gson-only result decoding discarded typed CSS/XPath descriptors. The follow-up change adds a bounded recursive decoder that restores CSS selection snapshots, CSS collections, XPath element/text/scalar nodes, dates, and exact Long values using the active response URL/document. Unrecognized typed descriptors fail closed instead of becoming plain maps. Focused WebJS return-value tests accompany the change.
- All results for this increment remain pending the next Core CI. No APK assembly, emulator, real source network probe or device acceptance is performed while the WebView-core checklist gate remains closed.

## 2026-12-04 Core CI #4797 — typed WebJS result restoration

- Core CI [#4797](https://github.com/xkszds/badcat-legado-client/actions/runs/47301217772) passed for `93baa92417e93f897538a3b9a3f5ae268cb9e67e`. The contract test step, pinned Rhino artifact restore/verification, extension-source restore and bounded Rhino host test step all succeeded. JUnit artifact reports 292 tests, 0 failures, 0 errors, 4 skipped.
- The run verifies the corrected XPath-to-Rhino fixture and initial WebJS CSS collection/XPath descriptor restoration tests. It is not an APK build: workflow steps contain no assemble task. It does not prove a real Android WebView process/IPC round trip or device-level behavior.
- Review of the JS wrapper's serialized CSS element contract found optional snapshot arrays can be explicit JSON null. A follow-up change treats those fields as absent, bounds sibling/parent snapshots and tests URL resolution against the active document URL. That follow-up awaits Core CI.

## 2026-12-04 Core CI #4798 — WebJS typed result decoder

- Run [#4798](https://github.com/xkszds/badcat-legado-client/actions/runs/47301601487) on `3cb592900805ee5725f71da9d296a643975d2e45` completed successfully. The contract test, pinned Rhino restore/integrity checks, extension-source restore and bounded Rhino host test steps all passed.
- Downloaded JUnit artifact `badcat-unit-test-reports` (artifact ID `15825550511`) and inspected all XML suites: 293 tests, 0 failures, 0 errors, 4 skipped. This is not an APK build; the workflow did not assemble an APK or perform emulator/device/live-source validation.
- The next focused regression exercises the production ordered pipeline CSS → Rhino native node → terminal WebJS. It is queued for the next Core CI. Continue to enforce the restricted pre-WebView-core test scope.


## 2026-12-04 Core CI #4801 — structured WebView RPC headers

- Run [#4801](https://github.com/xkszds/badcat-legado-client/actions/runs/47303933283) for 0822ec27cf0015617b56257a825d673f02346d62 completed successfully. Downloaded and inspected JUnit artifact badcat-unit-test-reports (artifact ID 15824967885): 300 tests, 0 failures, 0 errors, 4 ignored. The new structured-header tests passed (3/3).
- Contract tests, pinned Rhino artifact restore/integrity checks, extension-source restore and bounded Rhino host tests all passed. The workflow did not assemble an APK and did not run emulator/device, Android WebView IPC or live-source validation.
- Next: test the JavaScript interpolation callback contract ({{JavaScript}}) including exact expression, typed previous-result JSON and fail-closed behavior, then continue auditing RPC callback/error semantics.


## 2026-12-04 Core CI #4802 — JavaScript interpolation test compile failure

Run [#4802](https://github.com/xkszds/badcat-legado-client/actions/runs/47304720853) for c64b024ffd93638d50949289ac90ab06c437f915 failed at :app:compileDebugUnitTestKotlin, line 444 of SourceWebViewAnalyzeRuleContextTest.kt. Kotlin could not infer a common assertion type between List<String> and MutableList<String?>. Contract tests passed; pinned Rhino artifact restore, verification and extension-source restore passed; the bounded Rhino host tests did not run. No JUnit report was produced. The failure is confined to the test assertion's generic type; the expected list is now explicitly List<String?> and callback exception propagation is additionally covered. Fresh CI is required.


## 2026-12-04 Core CI #4803 — interpolation fixture expectation correction

- Core CI [#4803](https://github.com/xkszds/badcat-legado-client/actions/runs/47305178927) for `b5f2b2fdab861140eeba3ec80b7910502c828ba8` completed with failure in the bounded Rhino host test step. Contract tests, pinned Rhino artifact restore/integrity verification and extension-source restore all passed.
- Inspected JUnit artifact `badcat-unit-test-reports` (artifact ID `15825897787`): 304 tests, 1 failure, 0 errors, 4 skipped. The only failure was `javascriptInterpolationReceivesExpressionAndTypedPreviousCaptureJson`: expected `Title`, actual `TitleNovel`.
- The fixture's suffix `##Book: ##Title` replaces only the matched `Book: ` prefix; it correctly retains the following `Novel` text. This is a test expectation defect, not an RPC callback or parser failure. Corrected expectation is `TitleNovel`.
- No APK assembly, emulator, Android WebView Messenger/worker roundtrip, live-source probe or device acceptance was performed. Fresh Core CI is required for the corrected assertion.


## 2026-12-04 Core CI #4804 — interpolation callback fixture corrected

- Core CI [#4804](https://github.com/xkszds/badcat-legado-client/actions/runs/47305934755) for `6f4654fd8312e2a74c480cde210db5a59c4e451f` completed the contract tests, pinned Rhino artifact restore/integrity verification, extension-source restore and bounded Rhino host tests successfully.
- Inspected JUnit artifact `badcat-unit-test-reports` (artifact ID `15827215051`): 304 tests, 0 failures, 0 errors, 4 skipped. The four skipped cases are live-source smoke tests, intentionally outside this stage's allowed validation scope.
- No APK assembly, emulator, Android WebView Messenger/worker roundtrip, live-source probe or device acceptance was performed. The next increment extracts request-scoped synchronous RPC callback lifecycle into a host-testable registry.


## 2026-12-04 Core CI #4805 — synchronous RPC lifecycle

- Core CI [#4805](https://github.com/xkszds/badcat-legado-client/actions/runs/47306674430) passed for `6b03edd037bbb25cef19e2308247d3fad27e5699`: contract tests, pinned Rhino artifact restore/integrity verification, extension-source restore and bounded Rhino host tests all succeeded.
- Inspected JUnit artifact `badcat-unit-test-reports` (artifact ID `15826833615`): 312 tests, 0 failures, 0 errors, 4 skipped across 41 suites. All 8 `SourceWebViewSyncRpcRegistryTest` cases passed.
- The workflow did not assemble an APK or perform emulator/device, Android WebView Messenger/worker roundtrip, or live-source validation.
- Next compatibility increment checks the exact upstream `SourceRule.makeUpRule()` result conversion: null is omitted, while JavaScript Undefined is stringified as `undefined`.


## 2026-12-04 WebView collection contract batch

Pinned upstream `AnalyzeRule.getElements()` normalizes its result to a non-null list and removes top-level null/`Scriptable.NOT_FOUND` entries. The WebView adapter now removes top-level null entries while preserving null values nested inside JSON objects/lists; `getElement()` continues to preserve an explicitly selected JSON null. The JavaScript collection facade and native CSS collection bridge now expose `.isEmpty()`, matching the Java/Kotlin collection surface used by source scripts. Regression tests cover JSON null filtering, nested-null preservation, scalar null selection, and empty/non-empty CSS collections. These are host/contract tests only; they do not close ordered JS/WebJS stage execution or real Android WebView IPC/device validation.


## 2026-12-04 WebView synchronous network helper batch

The pinned `WebJsExtensions` exposes synchronous `java.ajax`, `java.connect`, `java.get`, `java.head` and `java.post` in addition to Promise helpers. The isolated WebView Java bridge now routes these calls through the request-correlated foreground RPC path; waits occur only on the JavaScript-interface worker thread, are cancelled with their owning WebView request, and use bounded arguments/results plus a network-specific deadline. The request factory parses `connectAwait` with the pinned AnalyzeUrl URL-option resolver (method/body/headers/timeout/redirect/retry) and honors explicit `headerMapF` replacement semantics. Jsoup-style get/head/post requests now use only their explicit header map, do not follow redirects, and fail on HTTP 4xx/5xx rather than silently returning an error body. Regression tests cover argument forwarding, URL-option parsing and header isolation. Await Core CI; no real Android WebView worker/Messenger roundtrip is claimed.


## 2026-12-04 AnalyzeUrl network parity correction after Core CI #47310523970

Core CI #47310523970 failed during Kotlin compilation because the previous edit inserted a duplicate request-factory block at the wrong anchor; no unit-test report was produced. Replaced the request factory as a complete, structured implementation. AnalyzeUrl-backed `ajaxAwait`/`connectAwait` now use the pinned zero-retry default while preserving explicit URL-option retry values. Explicit `connectAwait` headerMapF replaces source headers and automatic-login headers; when omitted, source and automatic-login headers remain. Jsoup-style get/head/post use only explicit headers plus CookieJar behavior and no automatic-login headers. Added regression coverage for these defaults and argument forwarding. A new Core CI run is required before this correction can be considered passing; real Android WebView IPC/device behavior remains unverified.


## 2026-12-04 Core CI #47311237748 test-compile correction

Core CI #47311237748 compiled production code and passed contract tests, then failed compiling the new bridge regression test because Kotlin could not infer the nullable list element type in the expected argument list. The assertion now declares `List<Pair<String, List<String?>>>` explicitly. The same upstream audit corrected the default timeout for WebJsExtensions get/head/post helpers from 30 seconds to their pinned 9000 ms; regression tests cover all three defaults and confirm no automatic-login headers are injected into Jsoup-style calls. A new Core CI run is required to validate this correction. No APK, emulator or real WebView IPC/device test was run.


## 2026-12-04 Core CI #47311754243 assertion overload correction

Core CI #47311754243 passed production compilation, contract tests and pinned Rhino dependency/source verification. The bounded host-test step then failed at test compilation because two JUnit `assertEquals` calls supplied a third message parameter in an unsupported overload. Removed the two message arguments; no production source change was required. The report artifact was not emitted because test compilation stopped before test execution. New Core CI is required to validate the correction; no APK or real WebView IPC/device validation was run.


## 2026-12-04 Core CI #47312233206 stale Jsoup login-header assertion

Core CI #47312233206 completed production compilation, contract tests, pinned Rhino artifact verification and bounded Rhino host test compilation/execution, but the app unit suite had one failure: 322 tests ran, 1 failed and 4 were skipped. The failing test `SourceWebViewRpcStructuredHeadersTest.getAwaitCarriesJavascriptHeaderObjectThroughCodecIntoHttpRequest` still expected automatic-login headers on `getAwait`. The pinned WebJsExtensions implementation parses only the explicitly supplied Jsoup header map and calls the Jsoup helper; it does not inject the source's automatic-login header map. Updated the regression to assert explicit headers are retained, source headers are absent and automatic-login headers are empty. Workflow lint for the same commit passed. This test-only correction needs a fresh Core CI; no APK assembly, emulator or actual Android WebView IPC/device test was run.


## 2026-12-04 WebView RPC helper timeout/header parity follow-up

Pinned WebJsExtensions at revision 330e606c4d57e08adc056ff8ab7a4132c784da9 uses a 9000 ms default for ajax, connect, get, head, and post. Its nullable numeric conversions fall back to that default when supplied timeout text is malformed. Its Jsoup get/head/post helpers require a non-null header argument, but malformed header JSON falls back to an empty map. The request factory now follows those distinctions while retaining the host 1–120000 ms safety bound. Added regressions for defaults, malformed timeout/header input and missing required header arguments. Core CI #47313868018 passed before this follow-up; the new change requires its own Core CI. No actual Android WebView IPC/device validation is claimed.


## 2026-12-04 WebView structured-header Gson coercion

Core CI #47315597526 retry attempt 2 completed: production Kotlin compilation and contract tests passed, pinned Rhino artifact/source verification passed, and bounded Rhino host tests ran. The app unit suite executed 327 tests (1 failed, 4 skipped). The only failure was SourceWebViewRpcStructuredHeadersTest.structuredHeaderValuesMustRemainStrings: pinned Legado decodes headers through Gson Map<String, String>, whose adapter coerces JSON number/boolean primitives to strings; the local parser had incorrectly rejected non-string primitives. The parser and regression now follow Gson coercion while still rejecting JSON null and structured values. No APK assembly or real WebView IPC/device validation was performed.


## 2026-12-04 Core CI #47316617222 — stale malformed-header expectation

Core CI [#47316617222](https://github.com/xkszds/badcat-legado-client/actions/runs/47316617222) ran against `529bdc26616d07c7a9aba3cceb51d5636ef407fa`. Contract tests and pinned Rhino artifact/source verification passed; the app unit suite ran 327 tests with 1 failure and 4 skipped. The sole failure was `SourceWebViewRpcRequestFactoryTest.jsoupHelpersTreatMalformedHeaderJsonAsAnEmptyMapLikeUpstream`: its assertion expected no request headers, but `SourceRequestFactory` correctly injects Legado's default User-Agent after the malformed explicit header JSON falls back to an empty map. This is a stale test expectation, not a runtime defect. The regression now asserts that only the pinned default User-Agent remains and that automatic-login headers stay empty. A fresh Core CI is required; no APK assembly or Android WebView IPC/device validation occurred.


## 2026-12-04 WebView inherited UI helper CI compile correction

Core CI #47318619658 passed contract tests, pinned Rhino artifact verification and extension-source restoration, then failed during app unit-test Kotlin compilation at `SourceWebViewJavaBridgeContractTest.kt:129`. The test's expected `listOf(Pair)` did not provide enough type information for Kotlin to infer the nullable String pair type; production code compiled. The assertion now declares `List<Pair<String?, Boolean>>` explicitly. No app test suite executed in this run. A fresh Core CI is required. This was a test-source compile issue, not a runtime failure.


## 2026-12-04 WebView getString unescape overload parity

The pinned `RssJsExtensions` exposes both `getString(rule, content, isUrl)` and the distinct `getString(rule, unescape)` overload. The WebView bridge previously treated a Boolean second argument as content text, which could return a misparsed result. The native AnalyzeRule adapter now honors the Boolean as the final HTML4-unescape switch, and the JS facade routes Boolean arguments separately while preserving the current request's capture-reference context. Contract tests cover enabled and disabled entity decoding. Await Core CI; this remains host-level validation, not Android WebView IPC/device acceptance.


## 2026-12-04 Core CI #47320034544 test-source correction

Core CI #47320034544 passed production compilation, contract tests, pinned Rhino artifact restore/checksum, and extension-source restore. It then failed compiling `SourceWebViewScriptInjectionTest.kt`: a JavaScript snippet assertion used a Kotlin single-quoted character literal containing multiple characters. Changed it to a Kotlin string literal; this is a test-source syntax correction, not a production-code failure. A fresh Core CI is required. No APK assembly or Android WebView IPC/device validation was run.


## 2026-12-04 Core CI #47320417259 getString unescape fixture correction

Core CI [#47320417259](https://github.com/xkszds/badcat-legado-client/actions/runs/47320417259) passed production compilation, contract tests, pinned Rhino artifact verification and extension-source restoration. The app unit suite ran 330 tests (1 failed, 4 skipped): `SourceWebViewJavaBridgeContractTest.analyzeRuleGetStringSupportsPinnedUnescapeBooleanOverload` incorrectly used a Jsoup text selector as the raw entity fixture. Jsoup text extraction decodes HTML entities before AnalyzeRule's final `unescape` switch, so the test could not distinguish the overload. Replaced the fixture with a JSONPath-selected string containing literal HTML4 entities; this isolates the final unescape behavior and does not require a production change. No APK assembly or real Android WebView IPC/device validation was run. A fresh Core CI is required.
## 2026-12-04 WebView RssJsExtensions host-action transport — pending Core CI

The JavaScript bridge now mirrors the pinned UI-facing signatures searchBook(key, searchScope?), addBook(bookUrl), showPhoto(src), and open(name, url?, title?, origin?). The isolated WebView sends these as request-scoped Messenger host events with bounded string/null payloads. The foreground receiver validates event/request identity, payload shape and size, and allowlists open routes (login, sort, rss, search, explore). Missing consumers and listener exceptions are surfaced through a Toast.

No app Activity currently registers these callbacks. Thus this change closes the bridge-method and event-transport gap, not the UI navigation/dialog implementation. upConfig likewise remains without a page consumer. Core CI #47322030012 on parent de0fba8 passed only the existing contract/Rhino host-test workflow; the new changes require their own run. No APK assembly or real WebView IPC/device acceptance is claimed.

## 2026-12-04 Core CI #4826 — WebView host-action Kotlin interpolation compile failure

Core CI [#4826](https://github.com/xkszds/badcat-legado-client/actions/runs/47323588925) for e918482bd4ec0880d016e075725daec1ff426cd4 passed contract tests and pinned Rhino artifact/source restoration, then failed at production Kotlin compilation in SourceWebViewHostEvent.kt:117. The failure was a Kotlin string-template parse issue: "$subject处理失败" was parsed as an unresolved identifier rather than variable subject plus a Chinese suffix. Corrected it to "\${subject}处理失败". No unit tests ran and no APK was assembled. A fresh Core CI is required.


## 2026-12-04 SourceBookActivity addBook consumer — awaiting Core CI

Registered the existing book-detail Activity as a scoped consumer for addBook(bookUrl). The callback must match both the active source ID and exact current book URL before writing to FavoriteBooks; the visible favorite button and toast are updated on the foreground main looper. Added host-policy regression tests for exact match and source/URL mismatch. This intentionally does not resolve arbitrary URLs or silently cross source boundaries. searchBook, showPhoto, open routes and upConfig still have no consumer. Await a fresh Core CI; no APK assembly or real Messenger/WebView IPC/device validation is claimed.


## 2026-12-04 Core CI #4828 — WebView addBook baseline

Core CI run [#4828](https://github.com/xkszds/badcat-legado-client/actions/runs/47326155733) passed for commit `0980175d1308acc4d21af77e3fbb2e15b2dcda4f`. The run compiled production and unit-test Kotlin, passed the contract tests, restored and verified the pinned Rhino artifact and extension sources, ran the bounded Rhino host tests, and uploaded the unit-test report artifact. Despite the job name `assemble-debug`, this workflow did not assemble an APK. It did not run emulator/device tests or validate actual Android WebView/Messenger IPC.


## 2026-12-04 WebView showPhoto detail-page consumer

Added a source-scoped `showPhoto(src)` foreground consumer to SourceBookActivity. It rejects source-ID mismatches and anything except an absolute credential-free HTTP(S) URL, then opens a full-screen black ImageView preview dismissed by tapping the image. Reused BookCoverLoader for both the preview and book covers; the loader now optionally reads cookies from the active source's SharedPreferencesSourceCookieJar for each redirect target, relying on the jar's domain/path/secure matching to prevent cross-host cookie leakage. Existing 2 MiB byte cap, 8,000-pixel dimension cap, five-redirect limit and HTTPS-downgrade rejection remain in force. Added URL-policy regression coverage. Await Core CI for this commit. This is not evidence of actual Android WebView/Messenger IPC or device acceptance.


## 2026-12-04 WebView open(login) bounded Login UI v2 route

Added a detail-page `open("login")` consumer. Blank `origin` selects the active source; a nonblank origin is trimmed and resolved as an exact catalog source ID. Only sources with a declared Login UI v2 descriptor and a nonblank login script launch the existing SourceLoginUiV2Activity. Legacy loginUrl WebView pages, RSS login sources and missing-source cases fail explicitly rather than being routed to an incompatible screen. Added pure origin-resolution regressions. Also moved the image loader's application-context capture outside its worker closure so the asynchronous task no longer strongly retains the ImageView through its Context. Await Core CI; no real WebView/Messenger IPC or device validation is claimed.


## 2026-12-04 Core CI #4834 — Login UI v2 route import correction

Core CI #4834 for `c66a624e622864bf70b05f5139afbd3860abebdb` passed contract tests, pinned Rhino artifact verification and extension-source restoration, then failed app Kotlin compilation at `SourceBookActivity.kt:435`: `resolveSourceLoginTargetId` was declared in the runtime package but its top-level function import was missing. No app unit tests ran and no APK was assembled. Added the missing import; this is a compile wiring correction, and a fresh Core CI is required before the Login UI v2 route is considered validated.


## 2026-12-04 Core CI #4835 — stale base-tree regression correction

Core CI #4835 for `25103ed132ca1e423cbb94e3428977dd97aa83cb` passed contract tests and pinned Rhino artifact/source restoration, then failed app Kotlin compilation because `resolveSourceLoginTargetId` was absent from the compiled source tree. The prior corrective commit was accidentally created from the older `bc97e319` tree rather than the immediate `c66a624e` tree, so it unintentionally dropped the helper, its new regression test and adjacent Login UI v2 documentation. The apparent unresolved import and unresolved call were both consequences of that stale-tree omission; the import itself was present. Rebuilt the correction on top of the complete `c66a624e` tree while retaining the import fix and CI history. No app unit tests ran and no APK was assembled in #4835; a fresh Core CI is required.


## 2026-12-04 Core CI #4836 and WebView open(explore)

Core CI #4836 passed for `0fc21ba31e8bf4413168f31ad12dbe403725ca36`: contract unit tests, pinned Rhino artifact verification, pinned extension-source restoration, bounded Rhino replacement host tests and report upload all succeeded. This workflow does not assemble an APK or validate Android WebView/Messenger IPC.

Implemented the pinned upstream `RssJsExtensions.open("explore", url, title, origin)` route. The custom URL is now an optional first-class parameter through `ReadingEngine.explore` and `SourceReadingEngine`, and reaches `SourceExploreService` unchanged as the EXPLORE rule URL. The direct custom route may run when `enabledExplore` is false, matching the pinned ExploreShowActivity path; a disabled source remains rejected. SourceExploreActivity resolves known origin IDs and falls back to the current source for blank/unknown origins, displays results and loads later pages. Added service, engine-forwarding and origin-resolution regression tests. Await Core CI for this commit; no actual WebView IPC or device test is claimed.


## 2026-12-04 Core CI #4840 — explore policy test placed in production source set

Core CI #4840 for `5f4ac0d0496bd01b9af1fbe474611731953e5539` passed contract tests and pinned Rhino artifact/source verification, then failed at `:app:compileDebugKotlin`. The new `SourceWebViewExploreRoutePolicyTest.kt` had mistakenly been added under `app/src/main/java`, so production compilation could not resolve `kotlin.test` imports. The app unit tests and bounded Rhino host tests did not run, and no APK was assembled. Move the file into `app/src/test/kotlin/app/badcat/client/runtime`, remove it from the production source set, and rerun Core CI. This is a test-source placement error, not an explore parser or URL failure.


## 2026-12-04 Core CI #4841 — WebView explore route restored and validated

Core CI #4841 passed for `c4308d20b3871960b05f447b9d64f8e3d931a4cb`: contract unit tests, pinned Rhino artifact restore/checksum verification, pinned extension source restoration, bounded Rhino host tests and report upload all succeeded. Workflow lint #658 also passed. The workflow job name `assemble-debug` is historical/misleading for this branch gate: this run did not assemble an APK, run an emulator, or validate real Android WebView/Messenger IPC.

The explore route implementation is present in the validated tree: custom URL is forwarded through ReadingEngine to SourceExploreService; SourceExploreActivity displays paginated results and routes candidates to the existing detail page. The earlier #4840 failure was only a test-source-set placement error, corrected by moving the policy test to `app/src/test/kotlin`.

The next increment connects the same bounded WebView host-action listener to SourceSearchActivity. It supports searchBook/open(search), open(explore), Login UI v2 only, showPhoto using the source-scoped bounded cover loader, and addBook only for an exact candidate in the current visible result snapshot. RSS/sort routes and upConfig remain unsupported; no compatibility is claimed for them.


## 2026-12-04 WebView host actions on SourceSearchActivity — pending CI

Commit `020d5bf7ca8d92cd6f00fef830e5069f01795996` attaches a request-scoped host event listener to the search screen's ReadingEngine. It now handles:
- `searchBook(key, searchScope)`: validates that the emitting source belongs to the current enabled-source snapshot and preserves the supplied scope.
- `open("search", ...)`: uses title as keyword and maps a nonblank origin to the upstream single-source scope.
- `open("explore", url, title, origin)`: forwards the exact custom URL to the existing paginated explore Activity.
- `open("login")`: resolves the target BookSource and supports Login UI v2 only; legacy login UI is rejected with an explicit message.
- `showPhoto(src)`: uses the existing absolute HTTP(S) URL policy, full-screen preview and source-scoped bounded cover loader.
- `addBook(bookUrl)`: only accepts an exact source ID/book URL pair found in the current visible search-result snapshot.

Added pure policy tests for enabled-source validation, open-search origin mapping and exact visible-result matching. Workflow validation is pending; do not claim these new search-screen consumers passed until the next Core CI completes. `open(sort)`, `open(rss)`, and `upConfig` remain unsupported because their upstream RSS models/screens or configuration consumer are not present.


## 2026-12-04 Core CI #4842 — search-screen WebView host actions

Core CI #4842 passed for `fa2cb56d63035c0861e20bd63c6bee906e3505f9`; Workflow lint #659 passed. The Core workflow ran `:integration-contract:test` and `:app:testDebugUnitTest`, restored and verified the pinned Rhino artifact, restored the pinned Rhino extension sources, ran bounded Rhino host tests and uploaded `badcat-unit-test-reports` (122,127 bytes; SHA-256 `9ed81f28bbf3da3608c5a0bea75f1e24065396f2a5f9816b2070f211f8769fd5`). It did not assemble an APK or test a real WebView/Messenger round-trip.

The validated search-screen increment attaches the host listener to SourceSearchActivity: scoped searchBook/open(search), custom URL open(explore), Login UI v2 open(login), source-cookie showPhoto, and addBook restricted to an exact visible search result. Unknown source IDs and non-visible source/book pairs fail closed.

## 2026-12-04 Core CI #4843 — explore-screen WebView host actions

Core CI #4843 passed for `d886ce6b06fa243d5f8a5dc729cf4c85171f2083`; Workflow lint #660 passed. The Core workflow ran `:integration-contract:test` and `:app:testDebugUnitTest`, restored and verified the pinned Rhino artifact, restored the pinned Rhino extension sources, ran bounded Rhino host tests and uploaded `badcat-unit-test-reports` (122,029 bytes; SHA-256 `e8b087994578703dc85527a5fc268c56642d59f02aace6751db922ab5c05f277`). It did not assemble an APK or test a real WebView/Messenger round-trip.

SourceExploreActivity now receives the request-scoped host listener. It supports showPhoto with exact current-source validation and source-cookie image loading; addBook only for exact source/book pairs in the loaded exploration results; searchBook/open(search); custom-URL open(explore); and Login UI v2 only. Photo dialogs are dismissed with the Activity. The current source ID is established before the engine evaluates the explore rule so host callbacks are checked against the right source.


## 2026-12-04 Source-catalog manual Explore host callbacks — pending Core CI

The source-catalog utility's manual promptExplore path now passes a request-scoped SourceWebViewHostEventListener into its ReadingEngine. It validates the emitting source ID and supports searchBook, open(search), custom-URL open(explore), and Login UI v2 open(login). The raw searchBook scope is retained; open(search) trims the origin before encoding the upstream ::sourceId scope; custom explore URL text is forwarded unchanged. Legacy login, RSS/sort, upConfig, photo preview and addBook remain explicitly unsupported on this utility screen. Added pure policy tests for source matching, origin normalization and custom URL presence. Await a fresh Core CI. This is host-side routing only; no APK assembly or real WebView/Messenger IPC/device acceptance is claimed.


## 2026-12-04 legacy login WebView host — pending Core CI

Pinned upstream audit confirmed that `SourceLoginActivity` selects `WebViewLoginFragment` only when `BaseSource.hasLoginForm()` is false; configured login forms are handled separately by `SourceLoginDialog` (including Login UI v2). The new route follows that split, evaluates static or inline-JS source headers, merges saved login headers, imports/exports source-scoped cookies, strips source credentials on cross-origin top-level navigation, and rejects unsafe schemes and TLS errors. No JavaScript bridge is injected into the login page. Legacy dynamic RowUi and full `SourceLoginJsExtensions` parity remain open. Await Core CI; no real WebView/Messenger/device acceptance is claimed.


## 2026-12-04 Core CI #4846 legacy WebView compile failure and correction

- Core CI #4846 (run `47357759121`, commit `1571f44ff77d7470a7d0125271a85d5f9124867f`) passed contract tests and pinned Rhino artifact/source verification, then failed during `:app:compileDebugKotlin`: `SourceLoginRoutePolicy.kt:51:33` passed an OkHttp `HttpUrl` to a predicate accepting `String`. Bounded Rhino host tests did not run; no unit-test report or APK was produced.
- Corrected the predicate conversion, accepted underscore in valid HTTP header token names, fixed cookie-name CR/LF validation so ordinary letters `r` and `n` remain legal, and removed the off-main-thread default User-Agent lookup (the WebView User-Agent is set on the main thread before loading).
- Added regression coverage for underscore header names and cookie names containing ordinary letters. Await one fresh Core CI on the correction commit. No actual Android WebView/Messenger IPC/device acceptance is claimed.


## 2026-12-04 legacy login WebView session serialization

Core CI #4847 passed for commit `b5474d9308c7f7a926643cf2e76768c8f3874b3b`: production Kotlin compilation, contract tests, pinned Rhino artifact/source verification, bounded Rhino host tests and report upload all succeeded. The workflow does not assemble an APK or exercise actual Android WebView/Messenger IPC.

A follow-up review identified that Android CookieManager is process-global: multiple legacy login Activity instances could clear or reseed each other's browser cookies when switching sources. The legacy login Activity is now singleTask and handles a new source intent by stopping the previous page, cancelling its in-flight source load, resetting per-session navigation state, and loading only the newly selected source. This serializes the shared CookieManager lifecycle instead of allowing concurrent legacy login sessions to interfere. Await the next Core CI; this is not device acceptance.


## 2026-12-04 legacy login WebView Cookie ownership and stale callback isolation

Core CI #4848 passed for `d4104cb37c75b94d436c4c2f131c341ccfa5c099`: production Kotlin compilation, contract tests, pinned Rhino artifact/source verification, bounded Rhino host tests and report upload. This workflow did not assemble an APK or exercise Android WebView/device behavior.

The next source-switch hardening binds CookieJar writes to an explicit active-source owner instead of the mutable Activity `sourceId`. Before switching, the outgoing page is synchronized while its source still owns the CookieManager; ownership is then cleared. The old WebView is destroyed and replaced, and callbacks from the detached instance are ignored by identity checks. The new source becomes owner only immediately before its first page load. Focused tests cover owner activation/deactivation and source replacement. Await the next Core CI; actual WebView lifecycle ordering, API 28+ behavior and phone acceptance remain unverified.


## 2026-12-04 Core CI #4849 — Cookie-owner test expectation correction

Core CI #4849 for `7a6915ba7b929c332114d4cf43740cbd6fe7630d` passed production Kotlin compilation, contract tests and pinned Rhino artifact/source restoration. The app unit suite ran 364 tests (4 skipped) and had one failure in `SourceLoginRoutePolicyTest.cookieSessionOwnerBindsAndReleasesTheActiveSource`: after activating `source-b`, the test incorrectly expected `deactivate()` to return null. The owner correctly returned the active source ID; the test expectation was wrong. Corrected the assertion to expect `source-b` and then assert that the owner is null. This was a test assertion defect, not a WebView implementation or CookieJar failure. Workflow lint #666 passed. A fresh Core CI is required; no APK assembly, Android WebView lifecycle test or device acceptance is claimed.


## 2026-12-05 Core CI #4850 — Cookie-owner correction validated

Core CI #4850 (run `47372372207`) passed on commit `42caf0caf16f6d1b5ef33ed87f2c7d061da1dbac`. Contract tests, production Kotlin compilation, pinned Legado Rhino artifact restoration/checksum verification, pinned Rhino extension-source restoration, bounded Rhino host tests and unit-test report upload all completed successfully. The workflow job retains the historical name `assemble-debug`; it did not assemble an APK, run an emulator, or validate real Android WebView/Messenger IPC or a physical device.

The next WebView login hardening batch addresses main-frame HTTP/TLS/network failure state, duplicate check requests, and Cookie synchronization immediately before the check reload. It must receive its own Core CI before being treated as host-test validated.


## 2026-12-05 Core CI #4851 — legacy login check-flow validation

Core CI #4851 (run `47391404310`) passed for commit `a5d9de2cb65b818e067f0d1b6f02c3b745035a8f`: contract tests, production Kotlin compilation, pinned Rhino artifact restore/checksum verification, extension-source restoration, bounded Rhino host tests and report upload all succeeded. Workflow lint #668 passed. The workflow's historical `assemble-debug` job name is not evidence of APK assembly; this run did not assemble an APK or exercise Android WebView callbacks, Messenger IPC, an emulator or a physical device.

A follow-up read-only audit found that `WebChromeClient.onReceivedTitle()` could overwrite a main-frame network/HTTP/TLS failure already displayed by `WebViewClient`. The next small correction gates title updates while a failure is active and adds a state regression test. This preserves the actionable failure message; it does not alter the navigation/check success decision.


## 2026-12-05 WebView AnalyzeRule interpolation context parity increment

Pinned AnalyzeRule.evalJS() at Legado revision 330e606c4d57e08adc056ff8ab7a4132c784da9 binds book, chapter, chapters, title, nextChapterUrl and fromBookInfo alongside the previous result. The WebView {{JavaScript}} RPC already evaluates the expression in the pinned Rhino host, but the previous adapter restored only result and omitted the request's book/chapter objects.

The interpolation script now reconstructs bounded JSON property objects for book, chapter and chapters, and derives title from chapter.title as upstream does. The additional context is capped at 64 KiB. A Rhino host regression test covers book fields, chapter fields, chapter-list indexing, title, nextChapterUrl and fromBookInfo. This is property-level context compatibility only; it does not recreate every upstream model method or prove Android WebView/Messenger IPC/device behavior. Await Core CI for this increment.


## 2026-12-05 WebView java encoding helper parity correction

Pinned `JsExtensions.kt` confirms `java.encodeURI` uses `URLEncoder` form encoding, not ECMAScript `encodeURI`; the prior app helper had the wrong semantics. Pinned `base64Encode` defaults to Android `NO_WRAP` and exposes explicit Android flag overloads; `base64Decode` exposes both charset and flag overloads. The WebView Java bridge now mirrors these public overloads with a bounded JVM implementation, including URL-safe/no-padding/wrapping flags and explicit charset decoding. Regression tests cover form encoding and the overloads. This closes only these utility overloads; filesystem/archive APIs, app UI/config helpers and the complete upstream JS extension surface remain separately gated or intentionally unsupported for security/host-model reasons. Await Core CI; no real Android WebView IPC/device acceptance is claimed.


## 2026-12-05 Core CI #4854 — Kotlin import-order failure

Core CI #4854 (run `47394697791`, commit `949174ea76776f9abc50bc72904350b957ec8d57`) passed contract tests and pinned Rhino artifact/checksum/source restoration. It failed at `:app:compileDebugKotlin` with `imports are only allowed in the beginning of file` because Base64 constants preceded imports in `RhinoSafeSourceJavaExtensions.kt`. App unit tests and bounded Rhino host tests did not run; no APK was assembled. The constants are moved below imports in the follow-up correction. Do not treat #4854 as a passing validation.


## 2026-12-05 Core CI #4855 — stale encodeURI test expectation

Core CI #4855 (`47395601864`, commit `92a90c8f26e03169d75abe1c7eb57607439b81b6`) passed contract tests, pinned Rhino artifact/checksum/source restoration, and app Kotlin compilation. It failed one app unit test: `RhinoSourceScriptRuntimeTest.exposesOnlyAllowListedSourceJavaHelpers` expected the old ECMAScript `encodeURI` output, conflicting with pinned Legado's `URLEncoder` form-encoding semantics. The assertion is updated to the correct form-encoded output. Remaining bounded Rhino host validation did not complete; no APK was assembled and no Android WebView/Messenger IPC/device acceptance is claimed.


## 2026-12-05 WebView java.toNumChapter compatibility increment

- Core CI #4856 (run 47396287405) passed on `dd4bb9dbc9bbcb5eccdfb1c4bdd5e7933a8408f0`: integration contract tests, production Kotlin compilation, pinned Rhino artifact checksum verification, extension-source restoration, bounded Rhino host tests and report upload. Despite the historical `assemble-debug` job name, this workflow did not assemble an APK or validate Android WebView/Messenger IPC or a physical device.
- Added the pinned `JsExtensions.toNumChapter(String?)` helper to the allow-listed source Java helper and exposed it through the Android `@JavascriptInterface` bridge. The implementation follows pinned `AppPattern.titleNumPattern` and `StringUtils.stringToInt/chineseNumToInt` behavior, including full-width normalization and the upstream `-1` fallback for unsupported numerals.
- Added regression coverage for Arabic/Chinese/financial numerals, full-width digits, whitespace, unmatched text, embedded chapter matches, null and bridge delegation. Await fresh Core CI; no APK, real WebView IPC or device acceptance is claimed.


## 2026-12-05 WebView Java time-format overload parity

Pinned Legado `JsExtensions` exposes `timeFormat(Long)` and `timeFormatUTC(Long, String, Int)`. The safe helper already had numeric timestamp formatting, but the Android `@JavascriptInterface` bridge exposed only String timestamp overloads. Added the upstream Long overloads while retaining the existing String overloads for compatibility, with regression coverage for epoch-zero formatting and equivalence between overloads. This is a focused Java bridge signature correction; await Core CI and do not infer real Android WebView JavaScript overload dispatch or device acceptance from host tests.


## 2026-12-05 WebView ajax Java bridge signature correction

Read-only comparison against pinned `WebJsExtensions.kt` found that upstream `ajax(url, callTimeout)` uses Kotlin `Int`, while the local `@JavascriptInterface` overload used `Long`. Changed the bridge signature to `Int` and updated the contract test to verify both the JVM-visible parameter type and RPC forwarding. The timeout remains bounded by the existing RPC request factory. A fresh Core CI is required; this change does not imply APK assembly, Android WebView/Messenger IPC or physical-device acceptance.


## 2026-12-05 WebView RPC timeout integer-width parity

At pinned Legado revision `330e606c4d57e08adc056ff8ab7a4132c784da9`, `ajaxAwait` parses its explicit timeout with `toLongOrNull()`; `connectAwait`, `getAwait`, `headAwait`, and `postAwait` parse with `toIntOrNull()`. The RPC request factory now preserves that per-method distinction. Malformed text and values outside the respective numeric type fall back to the pinned 9000 ms helper default; values that parse successfully still pass through the client's existing 1–120000 ms safety bound. Regression tests cover the Long-versus-Int overflow boundary and valid Int timeout forwarding. This is host-level request-factory validation only; Android WebView/Messenger IPC and device behavior remain unverified.


## 2026-12-05 WebView downloaded-text charset detection — pending Core CI

SourceWebViewDownloadStore.read() now uses SourceWebViewTextDecoder: explicit charset first; otherwise UTF-8/16/32 BOM recognition, Android ICU charset detection, then UTF-8 fallback. This corrects the prior unconditional UTF-8 fallback for no-BOM text and preserves BOM characters as pinned Legado does. Added deterministic unit coverage for GBK via injected detector, BOMs, explicit charset precedence and fallback. No third-party dependency was added. Await Core CI for this commit; no Android runtime/device WebView validation is claimed. General upstream file-path mapping remains unimplemented and source isolation remains enforced.


## 2026-12-05 Core CI #4861 — Android ICU API compile failure

Core CI #4861 (run 47403874222, commit a7b59605ee32854815bb02f45dd37c51e6c84bcc) passed integration-contract tests and pinned Rhino artifact/source restoration, then failed during :app:compileDebugKotlin because android.icu.text.CharsetDetector is not present in the configured Android SDK. The new app decoder tests and bounded Rhino host tests did not run; no test report or APK was produced. Workflow lint #678 passed. The platform ICU call is being replaced with the pinned Legado ICU-derived Java detector subset; the same correction also routes online importScriptAwait through raw response bytes and the shared decoder. A fresh Core CI is required.


## 2026-12-05 Core CI #4862 — explicit-charset fixture expectation correction

Core CI #4862 (run 47404856803, commit 317ee604ee6a7f9f0b8357b236d790d4226848eb) passed integration-contract tests, production Kotlin compilation, pinned Rhino artifact verification and extension-source restoration. The app unit suite ran 384 tests: 1 failed and 4 were skipped. The sole failure was SourceWebViewTextDecoderTest.explicitCharsetOverridesBom. The fixture prepended a UTF-8 BOM to GBK text but incorrectly expected a Unicode BOM character after decoding as GBK. Pinned Legado's explicit readTxtFile(path, charsetName) is exactly String(file.readBytes(), charset(charsetName)); the explicit charset overrides BOM detection and the BOM bytes are decoded as ordinary bytes in that charset. Corrected the assertion to compare with String(bytes, GBK), preserving production behavior. The bounded Rhino host suite did not complete; no APK was assembled and no Android WebView/Messenger IPC or device test was run. A fresh Core CI is required.

 
## 2026-12-05 Core CI #4863 — explicit charset fixture correction verified

Core CI #4863 (run 47405824118, commit 53bae7a422c6511db23dd7926a47ccd6c645f77b) passed. Integration-contract tests, production Kotlin compilation, the app unit-test task, pinned Rhino artifact checksum/source restoration, bounded Rhino replacement host tests and report upload all completed successfully. Workflow lint #680 (run 47405824154) also passed. The previous #4862 failure was confined to the explicit-charset test expectation and is corrected; production decoding did not need a change. This workflow still does not assemble an APK or validate real Android WebView/Messenger IPC, emulator behavior or a physical device.

## 2026-12-05 WebView download/import retry and file-suffix parity increment — pending Core CI

Pinned `JsExtensions.downloadFile()` creates `AnalyzeUrl` with zero default retries, and online `importScript()` reaches the same download path through `cacheFile()`. The WebView download/import policy now defaults to zero retries while preserving explicit URL-option retry values. File suffix selection now mirrors `UrlUtil.getSuffix()` for custom URL options, query/fragment removal, 1–5 alphanumeric suffix validation and the `ext` fallback. Added focused policy tests. The current synchronous inherited file API surface and base64 data-URI download behavior remain incomplete; source-private storage bounds are unchanged. Await fresh Core CI.


## 2026-12-05 WebView synchronous file helpers — pending Core CI

Added synchronous Java bridge entry points for downloadFile, downloadFile(hex,url), cacheFile(url,saveTime), importScript, readTxtFile(path,charset), and deleteFile. Network operations are dispatched through the existing request-correlated foreground RPC; source-private file reads/deletes stay in the hashed app-private download namespace. Source script cache now supports saveTime expiry and backward-compatible reading of older plain-text entries. Regression coverage checks Java overload exposure, exact RPC arguments, local file callbacks, bounded hex decoding and TTL behavior. Await Core CI and Workflow lint. Archive helpers, data-URI downloads, Android WebView/Messenger IPC and device acceptance remain open; no APK build is claimed.


## 2026-12-05 Core CI #4866 — synchronous WebView file bridge validation

Core CI #4866 (run 47408065512, commit `e7bdf7c58161880cacc7569ce4d14c46f4ab40b0`) passed integration-contract tests, production Kotlin compilation, app unit tests, pinned Rhino artifact checksum/source verification, bounded Rhino host tests and report upload. Workflow lint #682 (run 47408065634) passed. The workflow job retains the historical `assemble-debug` name but did not assemble an APK, start an emulator, exercise Android WebView/Messenger IPC or validate a physical device. The previous Core CI #4865 failure was limited to a Kotlin nullable-generic inference error in a new test assertion; that test was corrected in commit `e7bdf7c`.

## 2026-12-05 Core CI #4865 — test compilation failure and correction

Core CI #4865 (run 47407573553, commit 8e311a704245ba8bb1875225f329f2774aa1728e) passed integration-contract tests and production Kotlin compilation, then failed at `:app:compileDebugUnitTestKotlin` because Kotlin could not infer the nullable generic type in the new synchronous file bridge test's expected RPC call list. The assertion now explicitly declares `List<Pair<String, List<String?>>>`. This is a test-only correction; no production code was changed. Fresh Core CI and Workflow lint are required. The job did not complete the bounded Rhino host test step and did not assemble an APK.


## 2026-12-05 WebView ZIP extraction increment — pending CI

Added source-private ZIP extraction and getTxtInFolder callbacks with path traversal rejection and 8 MiB per-entry / 32 MiB total expanded-data caps. RAR/7z remain disabled pending native dependency provenance and ABI verification. No native dependency or APK assembly was added. Fresh Core CI and lint are required.

## 2026-12-05 Core CI #4868 — ZIP archive test compilation failure and correction

Core CI #4868 (run 47412288729, commit 3245b6cb523daa05942f3ab4e0f9c17f6dcbe513) passed integration-contract tests, production Kotlin compilation, pinned Rhino artifact verification and extension-source restoration. It failed at app unit-test compilation: ZIP policy tests passed ByteArray where extractZip requires InputStream and used deprecated createTempDir, treated as a compiler error. No app unit tests or bounded Rhino host tests completed. The correction wraps test archives in ByteArrayInputStream and uses kotlin.io.path.createTempDirectory. A follow-up audit found skipped ZIP entries and directory payloads were not included in expansion accounting; extraction and selected-entry reading now count every consumed byte and add an oversized-skipped-entry regression test. Fresh Core CI and lint are required.

## 2026-12-05 Core CI #4869 — ZIP bridge and accounting validation

Core CI #4869 (run 47413325215, commit `6609c61f7f3f7360b273b7b4fbbc76b98c54ac3b`) completed successfully: integration-contract tests, production Kotlin compilation, app unit tests, pinned Rhino artifact/source verification, bounded Rhino host tests and report upload all passed. Workflow lint #686 also passed. The workflow's `assemble-debug` job name is historical: it did not assemble an APK, launch an emulator, exercise Android WebView JavaScript dispatch or Messenger IPC, or validate a physical device.

A follow-up source audit found `getZipStringContent()` classified only HTTP(S) as URL input, while pinned Legado's `isAbsUrl()` path also treats Base64 `data:` URI input as absolute and sends it through `AnalyzeUrl`. The bridge now forwards `data:` ZIP inputs through the existing bounded source-aware `downloadFile` RPC and the same-source private byte store; a regression test covers the routing. This follow-up requires a fresh Core CI and lint run.


## 2026-12-05 Core CI #4874 ZIP data-URI bridge verification

- Core compatibility run #4874 (run ID 47414874188) passed on commit 7cfed8b5e222f9f0b522922e51392dbc7fe2d83e.
- The successful job ran integration contract tests, production Kotlin compilation, pinned Rhino artifact checksum verification, extension-source restoration, bounded Rhino host tests and report upload.
- Workflow lint #691 (run ID 47414874157) also passed on the same commit.
- The historical job name assemble-debug is misleading for this workflow: it did not assemble an APK. No Android WebView JavaScript-interface dispatch, Messenger IPC, emulator or physical-device validation was performed.


## 2026-12-05 WebView importScript Base64 data-URI correction

The synchronous Java bridge now handles Base64 `data:` URLs in `importScript(path)` as absolute AnalyzeUrl inputs: it invokes the existing bounded `downloadFile` RPC and reads the resulting source-private file. This fixes the prior misclassification as a local path. A contract regression verifies dispatch and read. Core CI and workflow lint for this follow-up are pending; no APK assembly or real Android WebView/Messenger IPC/device validation is claimed.


## 2026-12-05 Core CI #4885 — unit-test generic inference failure

Core CI #4885 (run 47417273543, HEAD `9ff1770afd3b571d0d0529a8778263f9eb9dbb43`) completed integration-contract tests, production Kotlin compilation, Rhino artifact checksum verification and extension-source restoration. It failed at `:app:compileDebugUnitTestKotlin` because `SourceWebViewJavaBridgeContractTest.kt:782` used a non-null nested list where the recorded RPC arguments are nullable, preventing Kotlin from inferring the assertion generic. Corrected the assertion with an explicit `List<Pair<String, List<String?>>>` type in commit `6475dd8210e32dfdf5e68d54525af7aff56c109c`. No app unit tests or bounded Rhino host tests completed in #4885; no APK was assembled. Await a fresh Core CI and lint run.


## 2026-12-05 Core CI #4897 — WebView override-URL host validation

- Core compatibility run #4897 (run ID 47420456453) passed on HEAD `88bda40874093d05ef9b602600f8ee9fd26f2f15`.
- The job completed integration contract tests, production Kotlin compilation, app unit tests, pinned Rhino artifact checksum verification, extension-source restoration, bounded Rhino host tests and report upload.
- Workflow lint #714 (run ID 47420456344) passed on the same HEAD.
- This validates the new bounded override-URL regex policy and host-side nested-WebView routing contracts. It does not assemble an APK, launch an emulator, exercise Android WebView JavaScript-interface dispatch or Messenger IPC, or validate a physical device.
- The new public surface is `webViewGetOverrideUrlAwait(...)`, a Promise-based adapter. Exact synchronous upstream ABI parity remains open. `ajaxAll`, `ajaxTestAll` and verification-code UI integration are still pending.


## 2026-12-05 WebView batch ajaxAll / ajaxTestAll and timeout validation

- Core CI #4915 (run 47424192337, commit \`1f8aa485\`) passed contract tests and production compilation but failed app test compilation because a new nested expected-call list lacked the nullable element type. #4916/#4917 then exposed JUnit 4 \`runBlocking\` test methods returning an assertion result instead of \`Unit\`; the test methods were corrected.
- Core CI #4918 exposed one incorrect test expectation: the test expected \`connection refused\`, while the upstream error response uses the exception message \`refused\`. #4919 (run 47426287690, commit \`5dbce346\`) passed.
- Core CI #4920 (run 47427195901, commit \`c78cc28\`) passed production compilation and contract tests but app test compilation failed due missing test imports for \`SourceAnalyzeRuleContext\` and \`SourceScriptRuntime\`. #4921 (run 47427597672, commit \`3dc22aa9\`) passed all workflow steps.
- Core CI #4922 (run 47428540433, commit \`c31c4ed5\`) was automatically cancelled when a newer commit superseded it. #4923 (run 47428635697, commit \`19984bc6\`) passed contract tests and production compilation but had one app test failure because the new URL-option JSON fixture omitted its closing string quote. Corrected in \`71cfaf25\`.
- [x] Core CI #4924 (run 47429127468, commit \`71cfaf25\`) passed contract tests, app unit tests, pinned Rhino verification/source restoration, bounded Rhino host tests and report upload. Workflow lint #741 (run 47429127478) passed.
- The workflow job retains the historical \`assemble-debug\` name; it did not run \`assembleDebug\`, produce an APK, launch an emulator, exercise real Android WebView JavaScript-interface dispatch or Messenger IPC, or validate a physical device.

## 2026-12-05 nested WebView batch IPC implementation — validation pending

- Added a dedicated batch-child IPC route from the foreground `ajaxAll` / `ajaxTestAll` RPC session to the active `:source_webview` service. Batch children bypass the ordinary serialized request queue, preventing the parent-JavaScript/foreground-RPC deadlock.
- Each child carries its own source request ID, URL, method, headers, source base URL, login-header set, timeout, JavaScript, delay, AnalyzeRule context, POST preloaded response and URL-filtered CookieJar snapshot. Explicit credential headers remain origin-scoped; child cookies are sent only to the child's initial/preloaded origin.
- Nested WebView results use a child-ID-correlated result channel and app-private HTML cache files rather than Binder-sized HTML payloads. CookieJar synchronization is acknowledged before the child result is delivered. Child cancellation, parent request cancellation and the two-WebView service capacity are connected to the batch path.
- The batch executor now injects this dedicated adapter into `SourceHttpGateway`; it does not enqueue a second top-level request. Added a host regression proving URL-option `webView:true` in `ajaxAll` reaches the nested batch adapter while ordinary HTTP transport is not called.
- This code is not yet validated. Run Core CI and Workflow lint on the consolidated commit; inspect Kotlin compilation and app unit-test results. Core CI alone does not prove Android Messenger/WebView runtime behavior. API 28 emulator and physical-device validation remain separate acceptance gates.

## 2026-12-05 Core CI #4932 — nested batch IPC continuation type correction

- Core CI #4932 (run [#47438945230](https://github.com/xkszds/badcat-legado-client/actions/runs/47438945230), commit `6e856ef168094124fc65d366facee4e20f33ba0d`) passed integration-contract tests and pinned Rhino artifact/source restoration, then failed during `:app:compileDebugKotlin`.
- The compiler inferred the nested batch `suspendCancellableCoroutine` continuation as `CancellableContinuation<EngineResult.Failure>` from the failure-only resume branch, conflicting with the stored `EngineResult<SourceHttpResponse>` continuation map. Added the explicit generic type `EngineResult<SourceHttpResponse>`; no test or runtime result was produced by the failed run.
- Workflow lint #749 (run [#47438945219](https://github.com/xkszds/badcat-legado-client/actions/runs/47438945219)) passed for the prior commit. The explicit generic correction and subsequent lifecycle-cleanup adjustments require a fresh Core CI and lint.


## 2026-12-05 Core CI #4933 — nested batch WebView IPC validation

- Core compatibility run #4933 (run ID 47439350454) passed on HEAD `c45fa19f49759f0d08a3a9d76b3cb63e70c4560a`: integration-contract tests, production Kotlin compilation, app unit tests, pinned Rhino artifact checksum verification, extension-source restoration, bounded Rhino host tests and report upload all completed successfully.
- Workflow lint #750 (run ID 47439350396) passed on the same HEAD.
- The workflow's historical `assemble-debug` job name is not an APK build: no APK was assembled, no emulator was launched, and no Android WebView JavaScript-interface dispatch or Messenger IPC was exercised.

## 2026-12-05 synchronous WebView override-URL ABI — pending validation

- Added the pinned synchronous `webViewGetOverrideUrl` overload family and connected it to the dedicated nested child IPC route, including regex interception, cache-first and delay arguments.
- Added bridge-level argument/default regression coverage. Fresh Core CI and Workflow lint are required for this change; real WebView/Messenger/API 28+ runtime validation remains a separate gate.

## 2026-12-05 Core CI #4934 — external Maven Central rate limit

- Core CI #4934 (run ID 47440702918, commit `cea376b26a544cc0041ca06457f78752aa48e4f7`) passed integration contract tests and pinned Rhino artifact/source restoration and checksum verification.
- It then failed during `:app:testDebugUnitTest` task setup at `:app:processDebugNavigationResources`: Gradle could not resolve `org.jetbrains.kotlin.android:org.jetbrains.kotlin.android.gradle.plugin:2.4.20` because Maven Central returned HTTP 429 Too Many Requests to a HEAD request. The app test suite and bounded Rhino host tests did not execute. This is an external dependency repository rate-limit failure, not a Kotlin compile or source test failure.
- Workflow lint #751 (run ID 47440702973) passed on the same HEAD. The Core workflow did not assemble an APK.

## 2026-12-05 WebView StrResponse.raw() response-chain metadata increment — pending CI

- Added a bounded immutable response metadata model and capture from OkHttp before closing the response, including the actual final-hop Request, response headers/status/protocol, body metadata, timestamps, and nested network/cache/prior responses.
- The batch `StrResponse` JS facade now reconstructs nested `networkResponse()`, `cacheResponse()`, and `priorResponse()` views instead of returning hard-coded null; request URL/method/headers/body metadata and timestamps are preserved. The Kotlin read-only raw facade also exposes the same metadata.
- Added redirect-chain transport coverage and batch serialization assertions. Await fresh Core CI and lint; this remains host/contract validation, not Android WebView/Messenger/device verification.

## 2026-12-05 Core CI #4935 — local fixture failure

- Run ID 47441968023 compiled `:integration-contract:compileKotlin` and `:integration-contract:compileTestKotlin`, then executed 536 tests; one newly added redirect-metadata fixture failed.
- The test server's HTTP response strings contained double-escaped `\\r\\n`, sending literal backslash characters rather than CRLF. The transport correctly rejected the malformed response. This is an isolated regression-test fixture error; the production Kotlin sources compiled. The test now emits valid CRLF and must be rerun.
- Workflow lint #752 (run ID 47441967897) passed. App unit tests and later CI steps were skipped.

## 2026-12-05 Core CI #4936 — stale JavaScript facade assertion

- Core CI #4936 (run ID 47442311487, commit `85cc308c29b3fd940ea1aff66db0ca86d49fdf62`) passed all 536 integration-contract tests, restored and verified the pinned Rhino artifact, restored the pinned Rhino extension sources, and compiled the app production Kotlin/Java sources.
- App unit tests ran 418 tests with 1 failure and 4 skipped. The failure was a stale source-string assertion in `SourceWebViewScriptInjectionTest.ruleModeExposesPromiseBasedHttpAwaitMethodsAndCorrelatedCallbacks`: it still expected the pre-refactor `raw.code = () => item.code`, `Number(item.requestBodyLength)`, and `urlFacade` identifiers. The runtime implementation compiled; the assertions now target the new `makeRawResponse` facade identifiers.
- The bounded Rhino host tests were skipped because the app unit-test task failed. Workflow lint #753 (run ID 47442311531) passed. No APK was assembled.

## 2026-12-05 Core CI #4937 — response metadata and facade correction validated

- Core CI #4937 (run [#47442754718](https://github.com/xkszds/badcat-legado-client/actions/runs/47442754718), HEAD `fccfcd4d0bf5e76f9451b4b571db9d806078d382`) passed integration-contract tests, production Kotlin compilation, app unit tests, pinned Rhino artifact checksum/source restoration, bounded Rhino host tests and report upload.
- Workflow lint #754 (run [#47442754712](https://github.com/xkszds/badcat-legado-client/actions/runs/47442754712)) passed on the same HEAD.
- This validates the bounded host/unit-test path only. The historical `assemble-debug` job name does not mean APK assembly; no APK, emulator, Android WebView JavaScript-interface/Messenger IPC or API 28+ device acceptance was produced.


## 2026-12-05 Core CI #4939 — synchronous WebView helper RPC gate correction

- Core CI #4939 passed on commit d52d83cd77e9535582fa8154dee6c18a4fa34834; Workflow lint #756 also passed. The RPC allowlist correction is validated by the host/contract workflow only; this workflow did not assemble an APK or launch an emulator.
- Follow-up batch-path review confirms ajaxAll / ajaxTestAll already route URL-option webView=true through the active parent's dedicated nested-WebView channel. A regression fixture is being strengthened to assert webJs and webViewDelayTime forwarding; this follow-up requires a fresh CI run.


## 2026-12-05 interactive WebView verification-code bridge — pending CI

- Added the pinned synchronous `getVerificationCode(imageUrl)` Java bridge method and routed it over the existing request-correlated synchronous RPC channel. The foreground host listener suspends on a user-entered result instead of treating the existing one-way `showPhoto` event as a callback.
- Added a shared dialog for detail/search/explore screens. It validates the source and credential-free HTTP(S) image URL, loads through the bounded source-cookie-aware cover loader, returns nonblank user input, and fails on cancel/dismiss. Parent RPC cancellation dismisses the dialog and resumes no result.
- Added a bridge ABI/RPC argument contract test. Await Core CI and workflow lint; no Android WebView/Messenger/device behavior is claimed until those are separately verified.


## 2026-12-05 verification-code RPC timeout and service-gate correction

- Follow-up runtime review found the generic synchronous RPC gate still rejected `getVerificationCode` before it could reach the foreground listener. Added an explicit one-argument, 64 KiB-bounded allowlist entry.
- The pinned helper permits up to five minutes for user input. The service now extends the active parent navigation deadline only after this helper is invoked, and its synchronous callback wait uses the same five-minute ceiling. The foreground client timeout accommodates that wait; ordinary navigation still uses its existing service timeout.
- This is a runtime gate correction layered on the verification UI commit. Await fresh Core CI; Android WebView JavaScript-interface dispatch and Messenger timing remain unverified.


## 2026-12-05 Core CI #4943 — verification dialog Kotlin property typo

- Run [#47446718232](https://github.com/xkszds/badcat-legado-client/actions/runs/47446718232) passed integration contract tests and pinned Rhino artifact/source restore/checksum steps.
- App production compilation then failed on one source diagnostic: `EditText.singleLine` is unresolved in `SourceVerificationDialog.kt`; Android exposes `isSingleLine`. The failure occurred before app unit tests and before any APK assembly/device validation.
- Corrected the property to `isSingleLine` in the next commit. A new Core CI is required; this correction is not yet verified.


## 2026-12-05 AnalyzeRule nested interpolation prefix correction — pending CI

Removed an unsupported local rule classification: pinned upstream treats `@`, `$.`, `$[`, and `//` as nested-rule prefixes, but not a single `/`. Added a regression ensuring a JavaScript regex-literal interpolation is sent to the JS evaluator. Await Core CI; this is one narrow AnalyzeRule parity fix, not full rule-engine completion.


## 2026-12-05 WebView startBrowser foreground UI increment — pending CI

- Added the pinned `JsExtensions.startBrowser(url, title[, html])` bridge overloads as a request-scoped foreground action. The detail, search and explore hosts now open the existing source-isolated WebView login surface in a generic browser mode, preserving the source CookieJar and source request headers.
- The host action accepts only credential-free HTTP(S) URLs, caps URL/title/preloaded HTML sizes, and rejects script/data schemes. Preloaded HTML is loaded with the requested URL as its base; normal requests load the URL. The browser mode provides back navigation and a completion action, and saves source cookies on exit.
- Added bridge ABI and host-action policy tests. This is only the non-blocking `startBrowser` overload family; `startBrowserAwait` result/refetch semantics remain open. Await fresh Core CI; no Android WebView/Messenger/device acceptance is claimed.


## 2026-12-05 Core CI #4946 — verification-code bridge test generic inference failure

- Core CI #4946 (run #47448117447, HEAD ffdd14afa68d75b50717285500aa09902baad07c) passed contract tests, production Kotlin compilation, pinned Rhino artifact verification and extension-source restoration. It failed while compiling app unit tests at SourceWebViewJavaBridgeContractTest.kt:68: Kotlin could not infer the generic type for the expected nullable RPC argument list. The bounded Rhino host tests consequently did not run. This is a test-source typing failure, not a production Kotlin compile failure; no APK or device test was produced.
- The expected RPC calls now declare List<Pair<String, List<String?>>> explicitly. Await a fresh Core CI and lint before treating the verification-code/startBrowser increment as validated.


## 2026-12-05 Core CI #4947 — AnalyzeRule interpolation regression expectation

- Core CI #4947 (run #47449021372, HEAD ba08d41cdbb5b2109c3eea7d33dd5702e80a7bdd) passed integration-contract tests, production Kotlin compilation, app test compilation and pinned Rhino artifact/source restoration. The app unit suite ran 424 tests: 1 failed and 4 skipped. The failing test was SourceWebViewAnalyzeRuleContextTest.javascriptRegexLiteralInterpolationIsNotMisclassifiedAsNestedXPathRule.
- The production classifier already dispatches /foo/.test(...) to the JavaScript evaluator. The test evaluator returned the literal string true, which is subsequently interpreted as the selector expression by AnalyzeRule; expecting that string as final extracted content was incorrect. The fixture now returns p@text and asserts the resulting page text while still asserting the exact JavaScript expression received.
- Bounded Rhino host tests did not run because the app unit suite failed. Workflow lint run #47449020446 passed. No APK was assembled and no Android WebView/Messenger/device validation occurred. A fresh Core CI is required.

## 2026-12-05 WebView startBrowserAwait batch — Core CI #4949 and lint #766 passed

A cohesive implementation batch now wires the pinned startBrowserAwait overloads through the Java bridge, JS StrResponse hydration, request-correlated foreground RPC, source-scoped browser Activity, CookieJar synchronization, ordinary-HTTP refetch with WebView explicitly disabled, cancellation cleanup, serialized UI and same-origin flight coalescing. Browser HTML and serialized StrResponse payloads are bounded to protect Messenger/Binder transactions. Regression tests were added for bridge defaults/arguments, facade exposure, flight behavior and HTTP-only refetch. Core CI #4949 (run 47453563110) and Workflow lint #766 (run 47453563061) both passed on commit 9b4d8abc. Core CI completed integration-contract tests, production Kotlin compilation, app unit tests, pinned Rhino artifact/source verification, bounded Rhino host tests and Debug APK assembly. These results do not validate Android WebView JavaScript-interface dispatch, Messenger IPC or physical-device behavior. Android WebView JavaScript-interface dispatch, Messenger IPC and API 28+ device behavior remain open.

## 2026-12-05 WebView startBrowserAwait verification-flight parity follow-up — pending validation

Pinned upstream `SourceVerificationHelp.kt` uses a per-source-type, per-source-key, canonical HTTP-origin flight key after removing the `AnalyzeUrl.paramPattern` URL-option suffix. Concurrent followers wait up to five minutes. A completed browser flow makes followers skip the UI and refetch; ordinary failures are shared; cancellation/interruption abandons the flight so followers may retry. All browser UI flows are serialized by one lock.

The next local increment now passes `BookSource.sourceType` through the foreground callback, canonicalizes the URL with OkHttp after stripping URL options using the shared `LegadoUrlResolver` separator, and models the three upstream outcomes (completed, retry-after-abandonment, shared failure). Regression tests cover source type separation, URL-option stripping, successful coalescing, shared failures, cancellation retry and UI serialization. This follow-up batch is not yet committed or tested by CI.

## 2026-12-05 Core CI #4950 — verification-flight test harness failure

- Run [#47454988997](https://github.com/xkszds/badcat-legado-client/actions/runs/47454988997) passed integration-contract tests, production Kotlin compilation, Rhino artifact/source restoration and test compilation. App unit tests ran 430 tests: 1 failed, 4 skipped.
- The only failing test was SourceBrowserAwaitCoordinatorTest.sameOriginFollowerReceivesOrdinaryOwnerFailureWithoutOpeningAnotherBrowser. The owner coroutine intentionally threw IllegalStateException inside runBlocking; structured concurrency cancelled the test parent before the test could assert the owner/follower failures. The implementation behavior was not the failure source; the test is being corrected to run under supervisorScope.
- Workflow lint run [#47454989044](https://github.com/xkszds/badcat-legado-client/actions/runs/47454989044) passed. Because unit tests failed, no Debug APK was assembled and no device validation occurred.

## 2026-12-05 WebView terminal cancellation and browser Activity race follow-up — pending CI

- Synchronous WebView RPC cancellation now sends a terminal failed `RPC_RESULT` from a non-cancellable delivery section before the foreground coroutine exits. This covers both `getVerificationCode()` and `startBrowserAwait()`: dismissing the foreground UI no longer leaves the JavaScript-interface worker waiting for the five-minute RPC timeout. If the parent request itself was already cancelled, the service safely ignores the late terminal message.
- The `singleTask` browser Activity now registers itself only while its request-correlated continuation remains pending, with a second state check to close the cancellation race between `startActivity()` and Activity creation / `onNewIntent()`. Host tests cover cancellation-before-registration, cancellation-during-registration and duplicate callback IDs.
- Browser completion validation now follows pinned Legado: an absent final URL falls back to the requested URL; only an empty HTML body is rejected, while whitespace-only HTML is accepted. URL scheme/credential and 128 KiB body limits remain enforced.
- Regression tests cover terminal cancellation delivery, Activity registration races and browser result parity. These changes are not yet committed or CI-validated; Android WebView JavaScript-interface dispatch, Messenger IPC timing and API 28+ device behavior remain open.


## 2026-12-05 WebView bridge getTag() source-name parity — pending CI

- Added the pinned Legado `BaseSource.getTag()` JavaScript bridge method. It returns the current request's source display name (the existing request payload already carries `sourceTag`), not the source URL/key. The value is passed into the isolated WebView bridge and exposed as a zero-argument `@JavascriptInterface` method.
- Added a contract test for the returned display name and JavaScript-interface annotation. This is a narrow ABI compatibility increment; it does not expose the underlying source object or widen the bridge's Android object surface. Await fresh Core CI and Workflow lint; Android WebView dispatch/device validation remains separate.


## 2026-12-05 WebView openUrl external-navigation host action

Pinned Legado `JsExtensions.openUrl(url[, mimeType])` now has both JavaScript bridge overloads. The action is request-correlated and source-name tagged; the foreground host rechecks the active source and displays an explicit confirmation dialog before launching Android `ACTION_VIEW`. The first safe compatibility slice accepts only credential-free HTTP(S) URLs and a bounded MIME type; app/deep-link schemes such as `legado://` and `yuedu://` remain unsupported pending a dedicated import route. Search, explore, book detail, catalog and chapter-reader hosts consume the event. Contract tests cover overload dispatch, confirmation payload, URL scheme/credential rejection and MIME validation. Await fresh Core CI and lint; Android external-intent behavior still requires device validation.


## 2026-12-07 Core CI #5263 — compile regression found and corrected

- Branch HEAD `b73b78d87e52b7422efdf526bc815716c14de477`, run [#47733979609](https://github.com/xkszds/badcat-legado-client/actions/runs/47733979609), failed in app Kotlin compilation after `:integration-contract:test` and pinned Rhino artifact restore/checksum passed.
- Root cause was a malformed MIME type Regex declaration in `SourceWebViewHostEvent.kt`; duplicated function text had been spliced into the string. Parser errors also caused cascading unresolved `SourceWebViewHostEventDelivery` references.
- OPEN_URL policy test methods were outside their test class due to an early closing brace. Both defects are corrected in the follow-up commit; fresh CI is required before treating them as resolved.
- No APK was assembled by #5263. No emulator/device test was run.


## 2026-12-14 Core CI #5264 log correction and test syntax fix

- Run [#47734383019](https://github.com/xkszds/badcat-legado-client/actions/runs/47734383019) on commit `d13391488c9218c18cb7410600d5c23b7ece80aa` completed with failure. The precise terminal diagnostic was `SourceWebViewHostEventPolicyTest.kt:97:6 Syntax error: Missing '}'` during `:app:compileDebugUnitTestKotlin`.
- Production Kotlin compilation, integration contract tests, pinned Rhino artifact checksum verification, and extension-source restoration passed. App unit tests did not execute; bounded Rhino host tests and APK assembly were not reached.
- Added the missing test-class closing brace. Fresh Core CI is required; no new APK is claimed.
- Rechecked upstream Legado master `settings.gradle` and `LICENSE`: GPL-3.0; local third-party Maven repository is scoped to `org.htmlunit:htmlunit-core-js`; JitPack is scoped to `com.github.*`; Android/Google/AndroidX artifacts are routed through Google; Maven Central remains enabled. No dependency upgrade was made.
