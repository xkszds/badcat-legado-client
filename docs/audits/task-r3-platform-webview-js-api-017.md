# R3-PLATFORM-WEBVIEW-JS-API-017 — pinned WebView JavaScript API and login-browser parity

- **Status:** REGISTERED / IN PROGRESS / NOT ACCEPTED.
- **Branch:** integration/legado-upstream-runtime; upstream baseline: LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a.
- **Registration HEAD:** 9b5e624d8604ee3e93e0f196b452cb3515631205.

## Pinned behavior to reproduce

### openUrl

- Both overloads are public JS methods: openUrl(String) delegates to openUrl(String, String?).
- Enforces URL length below 64 KiB, checks active Rhino context, and applies source-navigation suppression.
- legado:// and yuedu:// route to the pinned online-import handoff.
- Other URLs open a confirmation UI carrying uri, nullable mimeType, source origin/key, source display name/tag, and source type. Do not auto-launch arbitrary external URLs.

### showBrowser

- Four overloads map exactly to showBrowser(url, html, preloadJs, config): URL only; URL+HTML; URL+HTML+preload JS; full four-argument method.
- Checks active Rhino context and source-navigation suppression. Missing activity/source or saved fragment state is a no-op in upstream; Badcat should preserve safe dismissal/no fabricated result.
- Opens a bottom-sheet browser dialog, not a full-screen Activity. It accepts source identity, bookType, URL, optional HTML, optional preload JS and optional JSON config.
- Preload JS is injected as a dedicated resource at the upstream document/resource lifecycle, not appended as an untrusted inline script blindly. Preserve main-frame/request/method/content-type behavior, cookies and headers.
- Config is a nullable JSON object with nullable fields. Upstream categories include bottom-sheet state/peek/drag/height/full-screen behavior, visual sizing/dimming, accessibility, WebView initial scale/cache mode and outside-touch dismissal. Validate numeric ranges and supported enum values; do not permit unbounded dimensions or invalid ratios.

### Login extension

- Pinned SourceLoginJsExtensions.showBrowser(url, html, preloadJs, config) uses its activity/source weak refs and forwards bookType, customButtonKey, plus the four browser arguments to the same bottom-sheet dialog.
- Badcat currently has a declarative Login UI v2 Activity and a separate RhinoSourceLoginExtensions; neither is the pinned imperative SourceLoginJsExtensions. Preserve the current Login UI v2 product flow while introducing a typed, source-scoped browser callback for login scripts. Do not expose Activity, WebView or Android objects into Rhino.

## Current Badcat implementation evidence

- SourceWebViewHostPort currently exposes extraction, openBrowser, awaitBrowser and CAPTCHA only.
- AndroidSourceWebViewHost.openBrowser/awaitBrowser route to SourceBrowserActivity, a full-screen Activity. It does not provide pinned bottom-sheet Config or preload-JS semantics.
- RhinoSafeSourceJavaExtensions currently has startBrowser and startBrowserAwait, but no openUrl or showBrowser overloads.
- RhinoSourceScriptRuntime injects the narrow java bridge and the source session bridge. It does not wire the pinned login browser extension or its bookType/customButtonKey context.

## Allowlist

- app/src/main/java/app/badcat/client/runtime/SourceWebViewHostPort.kt
- app/src/main/java/app/badcat/client/runtime/AndroidSourceWebViewHost.kt
- app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt
- app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt
- app/src/main/java/app/badcat/client/runtime/SourceLoginSession.kt
- app/src/main/java/app/badcat/client/SourceBrowserActivity.kt
- app/src/main/java/app/badcat/client/SourceCatalogActivity.kt (verified book-source online-import receiver; no Legado UI is reused)
- .github/workflows/android-build.yml
- .github/workflows/pinned-htmlunit-slotmap-api28-compatibility-poc.yml
- .github/workflows/pinned-upstream-room-model-persistence-contract.yml
- New Badcat-owned browser dialog/window and URL-confirmation host classes under app/src/main/java/app/badcat/client/
- app/src/main/AndroidManifest.xml only if required
- Focused unit and Android instrumentation tests under corresponding runtime test directories
- This audit and docs/required/03-LEGADO-RUNTIME-OVERVIEW.md

## Required tests and acceptance

- Every overload: exact argument mapping, null/default handling, source attribution and JS reflection/ABI inventory.
- Navigation suppression: both allow and block paths; ensure no UI launch when blocked.
- URL confirmation: import schemes only hand off to verified Badcat import entry; arbitrary external URLs require user confirmation and retain nullable MIME/source metadata.
- Config parser: missing/null fields, supported fields, invalid JSON, invalid state, bounds for heights/ratios/scale/cache mode/dim amount; preserve defaults.
- Preload JS: HTML and network documents, missing/late head, redirects, main-frame only, GET/POST and non-HTML content; injection exactly once at correct lifecycle.
- Login extension: source isolation, bookType, customButtonKey, stale Activity handling, cancellation/dismissal, no Android objects in Rhino.
- API 28 and 35 instrumentation: bottom-sheet layout/presentation, resize/expand/collapse/dismiss, WebView navigation and preload callback, cookie/header continuity, destruction/release on dismissal.
- Run unit suite and exact-host instrumented suite on both API levels; upload JUnit/XML, device/provider, and APK artifacts.

## Exclusions and stop conditions

- Do not reuse Legado UI, Fragment, Activity or dialog implementation. Do not replace Badcat UI/Reader.
- Do not treat the current full-screen Activity as equivalent to the bottom-sheet dialog.
- Do not expose raw Android Activity/WebView/Context or unrestricted JS bridge methods.
- Do not auto-launch arbitrary external URI schemes. Do not bypass source-navigation suppression.
- Do not add placeholder overloads/no-op methods or mark task complete because the class compiles.
- If any pinned behavior is intentionally not supported, document the exact divergence and keep task NOT ACCEPTED.

## Exact-HEAD validation snapshot

- Android Debug Build #5035 / run 47509658159 on 9b5e624d8604ee3e93e0f196b452cb3515631205: SUCCESS.
- API 28 and API 35 explicit AndroidSourceWebViewHostInstrumentedTest: 5/5 each, Gradle BUILD SUCCESSFUL.
- Third-category unit suite and Debug APK build completed successfully. Debug APK artifact 15928802209; artifact ZIP SHA-256 e172d6fb57bd7e3f7ff83a1029e7e6e5598aa521612cd092da45ab9bfc8d1dc9.
- Same-SHA Room/model run 47509658175 and HtmlUnit SlotMap run 47509658210: SUCCESS.
- This snapshot validates the existing WebView Host baseline only. It does not validate the missing API/dialog/login parity described above.


## Implementation slice 1 — typed nullable browser Config

- Added SourceBrowserDialogConfig as a Badcat-owned projection of the pinned Config fields (state/behavior, sizing, accessibility, background, WebView, lifecycle, responsive and reading options).
- Parser preserves absent/null values as null, ignores unknown keys like upstream Gson decoding, rejects wrong primitive types, non-object roots, payloads above 64 KiB, invalid sheet states, unsupported WebView cache modes and unsafe numeric ranges.
- Added 8 unit tests covering null/defaults, unknown keys, field mapping, invalid JSON/root, state/dimension/percentage bounds, WebView/visual bounds, wrong primitive types and oversized payloads.
- This is not yet wired to the browser UI and intentionally does not pretend to deliver bottom-sheet behavior. Remaining implementation: typed request port, Badcat-owned bottom-sheet host, resource-based preload injection, exact JS overloads, login context and openUrl confirmation/import handoff.


## 2026-12-05 — Config contract parity correction

- Rechecked the pinned `BottomWebViewDialog.Config` and its `setConfig` application at `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Corrected the Badcat parser to preserve `peekHeight = -1` (`PEEK_HEIGHT_AUTO`), `maxWidth/maxHeight = -1` (unconstrained), zero width/height percentages, zero expanded-height percentage, and the full strict-interior Material half-expanded ratio range. Positive pixel dimensions remain bounded by the host safety cap.
- Added regression coverage for sentinels, zero percentages, a valid small ratio and invalid ratio boundaries.
- This corrects a host-side over-restriction; it does not implement/apply the dialog, preload JS, JS entry points, login browser context or URL confirmation. Task remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-05 — implementation slice 2 registration: typed dialog request boundary

- **Registration base:** `330ee1e8e6091d6829701322c49d74709041b0fe`; branch `integration/legado-upstream-runtime`; fixed upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Files:** `app/src/main/java/app/badcat/client/runtime/SourceWebViewHostPort.kt`, `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserDialogRequestTest.kt`, this audit and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Goal:** separate pinned showBrowser/login-browser dialog arguments from the legacy interactive verification/refetch request. Carry sourceId/sourceKey/sourceName/sourceType/bookType, URL, nullable MIME/HTML/preload JS/config/customButtonKey, headers, cookies and user agent in a validated typed contract. Add an Android-object-free dialog HostPort.
- **Callers/dependencies:** next slice wires `RhinoSafeSourceJavaExtensions` and `RhinoSourceLoginExtensions` through `RhinoSourceScriptRuntime` to the dialog host. This slice intentionally does not alter the existing full-screen verification browser path.
- **Risks/tests:** URL scheme and length, HTML/preload/header/cookie/user-agent bounds, nullable argument preservation, login source context. Focused unit tests are added. No production UI or JS entry point is claimed in this slice.
- **Acceptance:** request contract compiles and focused tests pass; later host implementation must consume this port before JS overloads are exposed.
- **Exclusions:** no full-screen Activity fallback, no arbitrary URI launch, no Android UI objects in Rhino, no CI trigger until the full WebView implementation is ready.


## 2026-12-05 — implementation slice 3: Activity lifecycle and bottom-sheet host

- Added `BadcatApplication` weak foreground-Activity tracking. It records only resumed Activity instances and clears references on pause/destroy; applicationContext is not used as a window token.
- Added a Badcat-owned Material `BottomSheetDialog` host with WebView, HTTP(S)-only navigation, source cookies, request headers, nullable HTML/MIME, selected Config application, dismissal/cancellation cleanup and a dedicated virtual preload-JS resource for HTML and page lifecycle injection.
- Added Material Components dependency and registered the Application in the manifest. Injected the typed dialog host into `RhinoSourceScriptRuntime` and the default factory graph. The Rhino public methods are not yet wired in this slice.
- **Validation:** no Gradle build or device test was run in this GitHub-only edit. Do not treat this slice as compiled or accepted.
- **Known remaining parity gaps:** `openUrl` confirmation/import handoff; four public `showBrowser` overloads; login extension callback carrying bookType/customButtonKey; network-document preload timing/POST and non-HTML preservation; remaining Config fields (responsive sizing, expanded-height semantics, accessibility and long-click image save); API 28/35 instrumentation. Task remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-05 — implementation slice 4: Java bridge

- Added `openUrl(String)` / `openUrl(String, String?)` with size/scheme checks, navigation suppression and source-attributed explicit confirmation for HTTP(S). `legado://` and `yuedu://` remain blocked until a verified Badcat import receiver exists; no unsafe implicit handoff.
- Added the four `showBrowser` overloads and wired them through the typed bottom-sheet host with source headers, cookies and user agent.
- **Not accepted:** login bridge context/overloads, exact ABI tests, compile/instrumentation, import receiver, network preload timing and remaining Config behavior still need implementation/verification.


## 2026-12-05 — implementation slice 5: login browser bridge

- Added `source.showBrowser` overloads (URL; URL+HTML; URL+HTML+preload JS; full config) to the login/session Rhino bridge. They enforce URL bounds/HTTP(S), source-navigation suppression and invoke the same typed dialog host.
- Runtime now supplies source headers, source-scoped cookies and user agent to login browser requests. The request contract carries `bookType` and `customButtonKey`; current Login UI v2 call site does not yet provide imperative login metadata, so values remain 0/null and exact pinned login parity remains incomplete.
- No build or API 28/35 instrumentation has been run for these changes. Task remains NOT ACCEPTED.


## 2026-12-05 — implementation slice 6: public ABI guard

- Added reflection-based JVM tests asserting the exact public Java-visible String overload arities for `java.openUrl`, `java.showBrowser` and login `source.showBrowser`.
- Changed the source login extension object to be recreated for each Rhino evaluation while retaining its source-scoped storage. This avoids retaining an old evaluation's coroutine context/navigation gate in a cached extension instance.
- Tests are authored but have not yet run. Task remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-05 — implementation slice 7: dialog lifecycle/config hardening

- Scoped preload source data to the individual WebView request instead of a process-global mutable slot, preventing two concurrent source dialogs from receiving each other's preload script.
- Flushes source cookies before navigation; ensures early Activity teardown resumes the waiting caller; fixes MIME-aware external intent construction; applies additional nested-scroll, gesture-inset and accessibility Config options and height caps.
- These are code changes only; no Gradle/device validation has been run yet.


## 2026-12-05 — source review correction

- Source review found and corrected the missing import for the typed URL-confirmation request in the new dialog host. The earlier pushed snapshot may fail compilation; its CI result must not be applied to the corrected HEAD.


## 2026-12-05 — source review correction 2

- Fixed a shadowed WebResourceRequest variable in preload interception so the intercepted virtual resource reads the active dialog's preload JavaScript.
- Applied `shouldDimBackground=false` and enforce maxWidth/maxHeight as actual caps, including MATCH_PARENT dimensions.
- Exact-HEAD compile is still pending; earlier pushed snapshots with this issue must not be used as validation evidence.


## 2026-12-05 — implementation slice 8: login source metadata

- Login browser requests now carry the actual Badcat source display name and source type. The bridge consumes optional `bookType` and `customButtonKey` evaluation bindings instead of hardcoding both fields; absent bookType retains the ordinary text-book default 0.
- This preserves the typed request context when the login caller supplies it. The Login UI v2 caller still needs a traced end-to-end proof that it supplies pinned imperative login metadata.


## 2026-12-05 — implementation slice 9: document-start preload

- Added AndroidX WebKit document-start script support. When the installed WebView provider supports `DOCUMENT_START_SCRIPT`, the host registers a document-start bootstrap that loads the isolated virtual preload resource before page scripts. The page-start injection remains a compatibility fallback for older providers.
- The virtual preload resource is still scoped to the individual dialog and served with JavaScript MIME type and no-store caching.
- This narrows the timing gap for GET and POST navigations without proxying or rewriting the page response. Provider-dependent behavior still requires API 28/35 instrumentation and a fallback test.


## 2026-12-05 — implementation slice 10: WebView navigation hardening

- Disabled file/content access and file-origin universal access, blocked mixed content, enabled platform Safe Browsing, and corrected navigation handling so safe HTTP(S) subframes are not all rejected while unsafe schemes remain blocked.
- No instrumentation has yet verified these defaults against real source login pages; compatibility and security tests remain pending.


## 2026-12-05 — implementation slice 11: browser callback contract tests

- Added callback-level JVM tests for source.showBrowser request mapping, nullable MIME and HTML/preload/config preservation, openUrl's explicit-confirmation callback, source-navigation suppression and login bookType/customButtonKey propagation.
- Removed an unused host import. Tests are authored but not executed; exact-HEAD compilation remains a required gate.


## 2026-12-05 — current implementation snapshot

- **Latest implementation HEAD:** `d95c90ecb4881f171d0bc70a2a57aade03e1b38a` (the following test-only commit adds callback contract tests; latest branch HEAD after that commit is recorded below).
- **Latest branch HEAD at audit update:** `58b301d4de32f818c2973e975b240cd7cc90b1cc`.
- **Implemented in code:** weak resumed-Activity host; Material BottomSheetDialog with WebView; source cookie/header/UA forwarding; HTTP(S)-only browser navigation; Java `openUrl` overloads with explicit source-attributed confirmation; four Java `showBrowser` overloads; login `source.showBrowser` overloads and optional bookType/customButtonKey context; AndroidX document-start preload bootstrap with provider fallback; selected BottomSheet Config application; cancellation/dismissal WebView cleanup; URL/request validation; JVM ABI and callback contract tests authored.
- **Current exact-HEAD validation:** no workflow run was found for `58b301d4de32f818c2973e975b240cd7cc90b1cc`; no Gradle build, JVM test or API 28/35 instrumentation result is claimed. Earlier run #5044 / 47516518912 was cancelled during SDK installation and was for an older snapshot; it is not validation for this HEAD.
- **Remaining blockers:** `legado://`/`yuedu://` import handoff is fail-closed pending a verified Badcat receiver; actual login action propagation of bookType/customButtonKey needs end-to-end proof; network document preload ordering/fallback requires provider instrumentation; POST/non-HTML response semantics; several Config fields (responsive sizing, expanded corners, image long-press and remaining scroll behavior) are not yet fully applied; openUrl exact external URL/MIME behavior needs upstream differential tests; compile/test/API 28/35 acceptance.
- **Status:** IN PROGRESS / NOT ACCEPTED. Do not publish as complete WebView core or complete Legado compatibility.


## 2026-12-05 — implementation slice 12: remaining WebView Config host behavior

- **Code commits:** `6cad6e3b4fd3ec0ef63a61f27a04f408fe838d90`, `f90441ede516f76fb9f7036c62a9fef1f7b489b1`, `6b5a08f8787ad3d29bfd40393c72b894466ba804`, `e565c880ae2900b250d5c86116a1f270cd387e7d`.
- **Config now applied in the Badcat host:** `responsiveBreakpoint` mobile/tablet peek-height and width behavior; Material max-width; `expandedCornersRadius` top-corner clipping; `scrollNoDraggable` scroll-position-driven sheet dragging (default enabled); `longClickSaveImg` image long-press and WebView download handling. When `isNestedScrollingEnabled` is supplied, host follows pinned upstream behavior and disables WebView nested scrolling.
- **Image save boundary:** HTTP(S) images are queued through Android DownloadManager into Pictures/Badcat and include the WebView CookieManager cookie for the image URL. `data:image/*` payloads are saved through MediaStore on API 29+ with a 12 MiB cap. This is not exact upstream folder-picker parity: custom folder selection is not implemented, and embedded data-image saving on API 28 remains unsupported. Keep this as a known divergence.
- **Login invocation correction:** `LegadoSourceLoginUiV2Service.render/dispatchAction` now also forwards `InvocationContext.bookType` as the runtime's `bookType` binding, and its unit test asserts both paths. The current `SourceLoginUiV2Activity` starts with the default context (no book context), so it still produces the text-book default 0. The pinned custom-button key belongs to the separate imperative SourceCallBack custom-button lifecycle; no Badcat caller has yet been proven to supply that key. Do not claim end-to-end login callback parity.
- **Tests added:** Config parser assertions for responsive breakpoint, corner radius and reading interaction flags; Login UI v2 invocation tests assert bookType binding. These tests are authored, not executed.
- **Validation:** no Gradle build, JVM test execution, API 28/35 instrumentation, or current-HEAD CI is claimed for these commits. The branch was updated through GitHub sequentially; exact branch HEAD must be re-read after this audit/doc update.
- **Remaining blockers:** verified `legado://`/`yuedu://` import receiver; true imperative login/custom-button caller and customButtonKey propagation; upstream-equivalent network preload interception including GET/POST/non-HTML/redirect/cookie semantics; exact image folder picker and API 28 embedded image behavior; responsive/height/expanded-offset differential tests; external URL/MIME differential tests; API 28/35 device instrumentation and exact-HEAD build/JVM test.
- **Status:** IN PROGRESS / NOT ACCEPTED.


## 2026-12-05 — implementation slice 13: verified online book-source import handoff

- **Code commit:** `d89cf1b15b32276e141fb2a57aab70d9e0d7fcbc`; strict query parsing and tests are recorded in the follow-up commit.
- Compared the fixed upstream `JsExtensions.openUrl` and `OnLineImportActivity` at `330e606c4d57e08adc056ff8ab7a4132c784da9a`. The pinned book-source route is `legado://import/bookSource?src={url}` / `yuedu://import/bookSource?src={url}`; `legado://booksource/importonline?src={url}` is also supported. Non-book-source and auto-detect routes are intentionally rejected until their import handlers exist.
- Added a strict Android-free parser that accepts only those routes, requires exactly one `src` parameter, rejects fragments/user-info/unsupported schemes and validates the decoded source URL as credential-free HTTP(S).
- `java.openUrl` now sends only verified book-source import links through the existing source-attributed confirmation callback. On confirmation the Badcat-owned SourceCatalogActivity receives the URI and reuses the bounded network importer (redirect cap, HTTPS downgrade rejection and 5 MiB response cap). Arbitrary external URLs still use the explicit external-open confirmation path.
- **Not yet validated:** unit tests for the URI parser, compile, exact-HEAD CI, API 28/35 WebView dialog instrumentation, and live source import. Do not mark accepted.


## 2026-12-05 — implementation slice 14: WebView config differential corrections

- **Code commit:** `62297d4f1a62f2e87556e479480bfda3cbf35354`.
- Corrected `webViewInitialScale` to match pinned upstream semantics: enable overview/wide viewport and assign `WebSettings.textZoom`; it is not `WebView.setInitialScale()`.
- Corrected config application so `backgroundDimAmount` is applied only when explicitly supplied, `shouldDimBackground=false` clears `FLAG_DIM_BEHIND`, and nullable `maxWidth/maxHeight` sentinels are passed to Material behavior rather than silently discarded.
- Added `SourceBookImportUriTest` with three test cases covering the pinned Legado/Yuedu book-source routes, unsupported routes, missing/duplicate src and unsafe URLs. These tests are authored but have not been executed.
- **Exact-HEAD CI:** Android debug build #5066 / run `47517804171`, HtmlUnit SlotMap API 28 PoC #384 / run `47517804176`, and pinned Room/model persistence #398 / run `47517804181` were queued for this code snapshot. They are not pass evidence. API 28/35 bottom-sheet dialog instrumentation has not been demonstrated.
- **Status remains IN PROGRESS / NOT ACCEPTED.**


## 2026-12-05 — superseded CI cancellation policy

- The master workflow requires queued/in-progress runs for an older branch snapshot to be cancelled only after a newer commit for the same validation purpose exists. The three WebView-adjacent workflows were using commit-specific concurrency groups with `cancel-in-progress: false`, so superseded queued runs could accumulate.
- Changed each workflow to a branch-scoped, workflow-specific concurrency group with `cancel-in-progress: true`. This cancels only older runs of the same workflow on this branch when a newer push arrives; independent workflows remain separate. The Android workflow's explicit duplicate-cancellation job remains as an additional cleanup check.
- This change does not cancel historical completed runs and does not treat cancellation as pass/fail. The latest HEAD's newly triggered runs remain the only current validation candidates.


## 2026-12-05 — stale-run cancellation automation

- Expanded the cancellation workflow from a historical SHA matrix to a guarded latest-HEAD cleanup. It first waits until Android debug build, HtmlUnit SlotMap API 28 PoC and pinned Room/model persistence runs for the current branch HEAD are all registered.
- It then considers only queued/in-progress runs on the same branch with the same workflow names, verifies each old SHA is an ancestor of the current HEAD through GitHub compare, requests cancellation, and polls until GitHub reports `completed/cancelled`. It never cancels completed runs, other branches, other workflows or the latest SHA.
- If current-HEAD workflows do not appear or cancellation cannot be confirmed, the cleanup job fails visibly and records the run IDs rather than claiming success.


## 2026-12-05 — implementation slice 15 registration: upstream network preload response parity

- **Registration base:** `c83e30ecfda02aa6f209eea2d69f0d218a762d65`; branch `integration/legado-upstream-runtime`; pinned Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Task ID:** `WEBVIEW-PRELOAD-015`.
- **Goal:** replace document-start/page-start injection for network documents with the pinned `BottomWebViewDialog.CustomWebViewClient` main-frame interception contract: intercept eligible non-data main-frame requests except POST, fetch with WebView cookies/request headers, persist Set-Cookie, inject the per-dialog virtual JS URL only for HTML/XHTML or unknown content type and non-attachment responses, and serve the virtual resource once per main-document navigation. Preserve POST and `data:text/html;` bypass and allow redirects to resolve through the HTTP client.
- **Files allowed:** `SourceBrowserDialogHost.kt`, new Android-free preload policy in `runtime`, focused JVM tests, this audit and the Runtime overview. No Login UI, custom-button, image picker, unrelated Config or data-owner changes in this slice.
- **Tests:** pure policy tests for main-frame/POST/data URL/subresource decisions, HTML/XHTML/unknown MIME, attachment bypass and head-tag insertion; then focused JVM tests and Android debug build.
- **CI scope:** only the first three relevant workflows for the exact resulting commit: Android debug build, pinned Room/model persistence contracts, and HtmlUnit SlotMap API 28 PoC. The latter two are independent baseline checks, not WebView acceptance. Do not trigger historical 200-CI batches or full device matrix in this slice.
- **Acceptance:** code compiles; focused tests pass; all three exact-HEAD workflows finish and logs/artifacts are inspected. This slice does not close the JS_INJECTION bridge or mark WebView accepted.


## 2026-12-05 — implementation slice 15: network preload interception

- Replaced document-start and page-start bootstrap injection with the pinned response-interception flow for network pages. A per-dialog unpredictable virtual JS URL is inserted after the opening `<head>` tag only after an eligible main-frame response is fetched.
- Main-frame POST and `data:text/html;` bypass the interception. Other main-frame requests are fetched through OkHttp with WebView CookieManager cookies and the original WebResourceRequest headers; redirects are followed; Set-Cookie response headers are written back to CookieManager.
- The upstream MIME policy is represented by pure helpers: unknown content type, `text/html`, and `application/xhtml+xml` are eligible; attachment and other MIME types bypass injection. The virtual script is served once per main-document navigation. Supplied inline HTML retains upstream head insertion/fallback behavior.
- Added JVM tests for method/frame/data URL decisions, MIME and attachment handling, and script insertion.
- **Not yet proven:** this first slice does not yet include upstream `JS_INJECTION` bridge functions or the randomized `java/source/cache` JavascriptInterface objects; WebView response interception must still be exercised on API 28/35. Exact-HEAD CI is pending. Task remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-05 — CI runner deadlock correction

- The Android build workflow had branch-scoped concurrency while its first job was responsible for cancelling superseded runs. This serialized the new cleanup run behind the old Android build, preventing the cleanup job from starting.
- Changed Android build concurrency to a unique run ID so every new push can start its cleanup job. The cleanup now checks that each old run's SHA is an ancestor of the current SHA, requests cancellation only for same-branch/same-workflow queued or running runs, and polls until the cancellation is confirmed.
- This workflow change is a CI orchestration fix, not WebView feature validation. It deliberately keeps the three-scope CI plan limited to Android debug build, Room/model contract, and HtmlUnit API 28 PoC.


## 2026-12-05 — pending-run deduplication correction

- The previous cleanup candidate filter omitted GitHub's `pending` status. A queued newer Android run could therefore be missed while the older snapshot continued to hold the workflow slot.
- Added `pending` to both the Android build's guarded cancellation job and the standalone stale-run cleanup workflow. The Android cleanup still requires the older SHA to be an ancestor of the current SHA before cancellation and waits for terminal confirmation.
- The exact-HEAD run `47519142587` for `96b58e63d0d300fea78410e47786ad182d693cb0` ended with its `assemble-debug` job cancelled before the new code was validated; do not treat it as a pass. The older `47518998557` run for `190a6d7edaed4714fd4ad450a4f9d950a4e13561` was still running at last check. A fresh current-HEAD run is required after this workflow correction.


## 2026-12-05 — exact-HEAD compile failure and corrective patch

- Android debug build `47519293725`, commit `160e2ad5696f610d73b4e130643126c10e3cce56`: the Third-category unit-test task failed at Kotlin compilation, before test execution. Diagnostic artifact `15932193302` classified it as a non-retryable Gradle failure, not Maven 429.
- Compiler errors were concrete: nullable height/maxHeight handling and Regex.replaceFirst lambda misuse in SourceBrowserDialogHost; Rhino VarScope access used bracket syntax without the required scope argument; SourceLoginSession called its suspend browser launcher outside a coroutine.
- Corrective patch: make height/maxHeight non-null at the layout boundary; replace the script insertion via Regex match range; use `scope.get("source", scope)`; run the login dialog launcher inside the evaluation coroutine context. This is a compile correction, not a feature acceptance result.
- The 160e exact-HEAD CI was not accepted; rerun the same first three workflows on the corrective HEAD.


## 2026-12-05 — force-cancel fallback for unresponsive superseded CI

- Android build run `47519773496` on `632add9190847c2df258abd174005f4ee695e3eb` requested cancellation of superseded Android run `47519293725` on `160e2ad5696f610d73b4e130643126c10e3cce56`, but GitHub did not report terminal cancellation within the 60-second normal-cancel window. The cleanup job failed closed, so the current build was skipped.
- Added GitHub's force-cancel endpoint as a second-stage fallback after the normal cancel/poll window in both cleanup workflows. The workflow still verifies same-branch ancestry first and polls for a terminal state; if neither normal nor force cancellation is confirmed, it fails visibly and does not launch the build.
- The 632 Android run is a cleanup failure, not a compile/test result. A fresh exact-HEAD CI is required after the fallback change.


## 2026-12-05 — exact HEAD recovery and JS bridge source differential

- **Branch HEAD inspected:** `5255418a6565224ab9bfb44e625a58744d4d1c2c`; pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Re-read the master checklist, Runtime overview and this task audit before continuing. The WebView task remains IN PROGRESS / NOT ACCEPTED.
- **Upstream source evidence:** pinned `WebJsExtensions.kt` defines randomized per-process bridge names and the `JS_INJECTION` Promise callback layer. Pinned `BottomWebViewDialog.kt` installs four actual JavascriptInterface objects: `JSInterface` (orientation/close), `WebJsExtensions` (`java` request/utility API), the source entity (`source`) and `WebCacheManager` (`cache`). The injected script resolves/rejects async calls through `cache.getFromMemory/deleteMemory`.
- **Badcat gap confirmed:** the current `SourceBrowserDialogHost` creates a WebView and injects only the user preload body. It does not install those four bridge objects or prepend pinned `JS_INJECTION` / `basicJs`. The runtime's `RhinoSafeSourceJavaExtensions`, `RhinoSourceLoginExtensions` and `RhinoSourceCacheExtensions` are available to the source-script scope, but are not automatically the same objects as the WebView's JavascriptInterface surface. Therefore merely copying the upstream JavaScript would leave unresolved native bridge calls; do not add a script-only shim or no-op interfaces.
- **Next registered slice:** `WEBVIEW-JSBRIDGE-016`. Goal: introduce a typed, per-dialog bridge adapter that binds the WebView to the same source-scoped safe Java/source/cache operations and preserves the pinned async request/result/error contract; include randomized names, basic orientation/close handling, memory-cache result handoff, lifecycle teardown, and exact public method/overload inventory. First trace all source-side implementations/callers and identify which pinned APIs cannot yet be backed by a real Badcat implementation; unsupported methods must fail explicitly, not return fabricated success. Allowed files: `SourceBrowserDialogHost.kt`, WebView request/bridge types in runtime, safe Java/source/cache extension adapters, focused JVM and Android instrumentation tests, this audit and Runtime overview. Do not alter Login UI, image-folder selection, or unrelated data persistence in this slice.
- **CI exact SHA `5255418a6565224ab9bfb44e625a58744d4d1c2c`:**
  - Android debug run `47520081977` (#5075): still in progress when inspected. API 28 CookieManager and WebView provider instrumentation steps completed successfully; API 35 provider instrumentation was in progress. However the step “Run app unit suite for Third-category Runtime” has **failure**. APK assembly and final workflow result are not yet complete. This is not a passing Android build.
  - Room/model persistence run `47520082029`: completed success, including API 35 instrumentation probe and evidence upload. This is an independent persistence baseline, not WebView acceptance.
  - HtmlUnit SlotMap API 28 PoC run `47520082003`: in progress; exact API 28 patched runtime proof completed, API 35 proof still in progress, root Rhino tests and final cleanup/evidence steps pending.
  - Duplicate cleanup run `47520081979`: completed success. This confirms cleanup job success only, not feature validation.
- The Android job log endpoint was not yet available for the active job, so the precise failing test names remain unknown. Its uploaded retry-diagnostic artifact must be inspected before deciding whether the failure is source regression, test flake, or infrastructure.
- **Scope rule:** while WebView core is incomplete, continue only these first three workflows on the next implementation HEAD: Android debug build, Room/model persistence contracts, and HtmlUnit SlotMap API 28 PoC. Do not trigger historical 200-CI batches or broader CI.


## 2026-12-05 — Android unit-test failure artifact inspected

- Exact tested SHA: `5255418a6565224ab9bfb44e625a58744d4d1c2c`; Android run `47520081977`, job `145674704074`.
- Inspected uploaded diagnostic artifact `15932728675` (`third-category-unit-test-retry-diagnostics`). The configured retry policy only retries exact dependency HTTP 429 signatures; this failure was correctly classified as `non_retryable_gradle_failure`, so automatic retries did not run.
- `:app:testDebugUnitTest` executed 416 tests and reported **96 failures**. Kotlin main and test compilation completed; failures include broad Rhino runtime contract failures (many `ClassCastException` plus assertion failures), HTTP/ajax request contract failures, login UI v2 scope/dispatch expectations, crypto compatibility, source metadata/cache/selector behavior, and imported Nyasama source parsing. This is a broad runtime regression signal, not a single WebView test failure and not a transient Maven 429.
- The Android job's API 28 CookieManager and WebView-provider instrumentation steps completed successfully on provider `com.android.chrome 69.0.3497.100`; API 35 provider instrumentation was still in progress at inspection time. These device steps do not override the unit-test failures.
- Room/model persistence run `47520082029` remains completed success. HtmlUnit SlotMap PoC `47520082003` remained in progress. The Android run was not yet terminal, so no APK/final workflow result is claimed.
- **Required next diagnostic:** obtain the JUnit XML/HTML report or full failing test stack traces from the same run, cluster root causes, then fix the shared Rhino/runtime regression before interpreting downstream WebView tests. Do not rerun only the failing tests without first classifying the common cause. Keep next CI scope restricted to Android debug, Room/model, and HtmlUnit API 28 on the resulting exact HEAD.


## 2026-12-05 — follow-up status of the first three CI workflows

- Android debug run `47520081977` remains in progress on code SHA `5255418a6565224ab9bfb44e625a58744d4d1c2c`. The Third-category unit suite is terminal failure (416 tests / 96 failures); API 35 WebView provider instrumentation is still in progress; APK assembly/upload have not started. Do not treat this run as a build pass.
- HtmlUnit SlotMap API 28 PoC run `47520082003` ended `completed/cancelled` on the same SHA. It is not a pass. A subsequent docs-only commit changed branch HEAD and superseded this run; a fresh PoC is required for the next implementation SHA.
- Room/model run `47520082029` remains completed success on code SHA `5255418a6565224ab9bfb44e625a58744d4d1c2c`; it is independent baseline evidence only.
- Documentation commits now make the branch HEAD `27f8a55bf26552a603cacaafd3d7214532dac3d8`. The workflow push filters did not create new validation runs for this docs-only HEAD. No validation from SHA `5255418...` transfers to the new docs SHA.


## 2026-12-05 — severity-filtered WebView core review (HEAD 8a4ff5e4ca5f316e618ae106a5b9e73bb90cf740)

- **Fix priority rule supplied by the product owner:** fix defects that affect ordinary use (crash, blank page, page cannot open, source search/parse failure, login failure, chapter body unavailable, data loss, or an unusable function). Defer rare-trigger and non-blocking minor defects. Do not introduce broad refactors to repair cosmetic/edge-case issues; preserve existing behavior and compatibility.
- **Pinned upstream API inventory:** WebJsExtensions.JS_INJECTION creates Promise wrappers for run, ajaxAwait, connectAwait, getAwait, headAwait, postAwait, webViewAwait, webViewGetSourceAwait, decryptStrAwait, encryptBase64Await, encryptHexAwait, createSignHexAwait, downloadFileAwait, readTxtFileAwait, importScriptAwait, and getStringAwait. It consumes cache.getFromMemory(id) / cache.deleteMemory(id) and resolves/rejects the matching Promise. It also injects randomized bridge names for java, source, cache, and basic; the basic bridge supports orientation lock/unlock and window.close.
- **Host gap reconfirmed at this HEAD:** SourceBrowserDialogHost still has no addJavascriptInterface registration and does not prepend pinned JS_INJECTION or basicJs. Therefore normal source login/browser pages that invoke these JS helpers cannot complete their native calls. Do not copy the JS shim without real native adapters and result handoff.
- **Preload false-positive removed:** SourceWebViewPreloadPolicy.kt already passes main-frame POST and data:text/html through without OkHttp interception; SourceWebViewPreloadPolicyTest.interceptsMainFrameGetButPassesPostAndDataHtml covers it. This matches the pinned BottomWebViewDialog POST/data-HTML bypass. interceptMainDocument's null request body is not reached for POST under the current policy and is not a current blocker.
- **Non-HTML fallback:** both pinned upstream and host decline to return an injected response for ineligible MIME/attachment responses, allowing WebView's normal request path to continue. Keep this as a behavior-differential observation, not a priority defect absent evidence of user-visible breakage.
- **Next code slice remains WEBVIEW-JSBRIDGE-016:** implement per-dialog randomized bridge registration and async dispatch only for operations backed by real source-scoped host implementations; preserve Promise success/error and memory-cache handoff; expose only a bounded source descriptor/allow-listed methods and cache methods; handle basic close/orientation; unregister/tear down on dismissal. Any pinned method without a genuine implementation must remain an explicit blocker, never a no-op or fabricated result.
- **Validation scope:** only contract tests, production compilation, Rhino file validation, and fixed-upstream source verification. No additional device matrix, broad source sweep, PoC, or unrelated bug cleanup. Status remains IN PROGRESS / NOT ACCEPTED; no code or test pass is claimed by this review.

## 2026-12-05 — 用户确认的缺陷优先级与 WebView 核心续做

- **修复优先级（与总必读清单 0.3 一致）：** 正常使用会导致闪退、白屏、页面打不开、书源搜索/解析失败、登录失败、正文无法加载、数据丢失或主要功能不可操作的问题必须优先修复。
- **暂缓范围：** 触发条件苛刻、普通使用很难遇到且不影响主要功能的小 Bug 仅记录，不阻塞 WebView 核心主线。
- **改动原则：** 不为修复小 Bug 引入大改动；优先局部修复和针对性契约测试，保护原有功能、数据及兼容性。
- **当前主线：** 继续 WEBVIEW-JSBRIDGE-016。先完成真实 source-scoped java/source/cache/basic WebView bridge 与 Promise 回调；只实现有真实宿主能力支撑的 API，未支持 API 明确报错，禁止 no-op/假成功。
- **本轮验证边界：** 仅契约测试、生产编译、Rhino 文件校验、固定上游源码验证。不得额外启动设备矩阵、PoC、批量真实书源扫描或与正常使用无关的小 Bug 清理。
- **状态：** 本次仅更新修复优先级与任务边界，不代表 WebView Bridge 已实现或验证通过；任务仍 IN PROGRESS / NOT ACCEPTED。


## 统一缺陷修复优先级（所有模块强制）

- **只修复影响正常使用的 Bug。** 优先处理正常使用时会导致闪退、白屏、页面打不开、书源搜索或解析失败、登录失败、正文无法加载、数据丢失，或导致主要功能无法操作的问题。
- **暂缓不影响使用的低频 Bug。** 对触发条件苛刻、正常使用基本遇不到、且不影响主要功能的问题，不投入当前修复主线；可简要登记，等主线完成或出现真实影响证据后再评估。
- **不扩大修复范围。** 不为难触发、无实际使用影响的小 Bug 引入大改动或重构。优先局部修复，保护原有功能、用户数据和兼容性。
- **例外。** 即使触发频率低，只要可能造成数据丢失、隐私/安全风险或不可恢复损害，仍按高优先级处理。
- **验收原则。** 以正常用户流程是否恢复为准；低优先级暂缓项不得阻塞主要功能交付，也不得将暂缓项写成已修复。


## 2026-12-05 — 用户最新指令：只执行三类 WebView 验证

- **验证范围已收紧，取代本审计此前登记的“契约测试、生产编译、Rhino 文件校验、固定上游源码验证”四项范围。** 现在唯一允许：
  1. 契约测试：`:integration-contract:verifyPinnedLegadoRuntimeJar`、`:integration-contract:test` 与定向 WebView bridge/Promise 契约测试。
  2. 固定版本 Rhino 依赖校验：固定 Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`、`htmlunit-core-js:5.3.0-legado.4` JAR 大小/blob SHA-1、Gradle 实际解析版本。
  3. 受限 Rhino 宿主测试：只运行 Rhino host surface、overload resolution、JS ABI、source/cache/WebView bridge 相关定向 JVM 测试。
- **明确暂停**：独立生产编译、完整 Android Debug Build、API 28/35 设备矩阵、Room/model、HtmlUnit PoC、G2d 编译探针、全量第三类测试、真实书源扫描和无关验证。测试 task 自身必须进行的源码/测试编译仅是执行测试的前置步骤，不作为独立生产编译结论。
- 已登记专用 workflow：`.github/workflows/webview-rhino-focused-validation.yml`；原 `android-build.yml` 不再对本分支 push 自动触发，避免重新启动超出范围的整套工作流。
- 旧范围活动 run（SHA `e725f98509cffa677ae4222c0d47ed39405dd35a`，最后检查仍 in_progress）：Android Debug Build `47529601201`；HtmlUnit PoC `47529601186`；Room/model `47529601193`。新专用工作流负责请求取消并复核这些旧范围活动 run。当前不能把请求视为已取消；必须查询 API 终态。
- 状态：本次仅调整验证计划和 CI 范围；三项新范围验证尚未取得 exact-HEAD 结果。WebView 核心仍 IN PROGRESS / NOT ACCEPTED。


## 2026-12-05 — WEBVIEW-JSBRIDGE-016 lifecycle gate correction

- Evidence: the exact pinned WebView installs Java/source/cache/basic JavascriptInterface objects and dispatches Promise callbacks asynchronously. Badcat already had per-dialog randomized names, four bridge registrations, Promise result cache handoff and teardown, but synchronous Java/source/cache interface methods did not all consult the dialog active flag. A call already queued by WebView could therefore mutate source login state or cache after dismissal; request could also enter its coroutine after deactivation.
- Correction: share the per-dialog AtomicBoolean with Java/source/cache/basic interfaces; reject synchronous Java/source/cache operations once the dialog is closed; ignore orientation/close after deactivation; and stop async dispatch before executing if the dialog has already closed. The existing post-dispatch active check remains the final guard before cache/result delivery.
- Regression coverage: added a focused JVM test proving late source writes, login-info writes and cache mutations are rejected and basic orientation/close callbacks are ignored after deactivation.
- Scope: only WEBVIEW-JSBRIDGE-016 source/cache/basic bridge lifecycle. No unrelated runtime, UI, persistence or API surface changes.
- Validation: run only the three user-authorized checks on the resulting exact HEAD: contract tests, fixed-version Rhino dependency verification, and restricted Rhino host/bridge tests. No production build, full Android build, device matrix, Room/model, HtmlUnit PoC, broad suite or real-source scan.
- Status: implementation slice recorded; exact-HEAD focused CI pending. Overall WebView core remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-05 — WEBVIEW-JSBRIDGE-016 inherited JsExtensions API expansion

- Pinned-source differential: WebJsExtensions inherits JsExtensions. Its WebView JavascriptInterface surface therefore includes annotated inherited methods for cacheContent, openVideoPlayer, importScript/cacheFile/downloadFile, Base64/hex, time/URI/HTML formatting, Chinese conversion, WebView UA, local/archive file operations, chapter-title conversion, UUID/Android ID and reader/theme config, in addition to explicit network methods. The prior Badcat adapter exposed only the smaller WebJsExtensions-local subset, leaving ordinary source-page calls such as Base64 helpers, importScript and file helpers absent.
- Added source-scoped delegation for inherited methods already backed by RhinoSafeSourceJavaExtensions, including importScript/cacheFile/downloadFile, Base64/hex, time/URI/HTML, Chinese conversion, WebView UA, file/archive reads, chapter conversion, UUID and Android ID. Existing source isolation and active-dialog gate apply to each method.
- Pinned methods without a real Badcat host provider remain explicit blockers: openVideoPlayer and the read-book/theme config getters throw UnsupportedOperationException instead of being absent or returning fabricated values. cacheContent retains the runtime's explicit batch-content-only failure when no batch context exists.
- Added ABI inventory coverage for inherited JavascriptInterface method names/overload arities and runtime delegation checks. Added WebView ABI and browser API contract tests to the restricted focused CI job.
- Validation boundary unchanged: contract tests, fixed-version Rhino dependency verification and restricted Rhino host/WebView tests only. Exact-HEAD CI pending; WebView core remains IN PROGRESS / NOT ACCEPTED.

## 2026-12-05 — WEBVIEW-JSBRIDGE-016 Rhino run-scope isolation and ABI alignment

- Validation checkpoint: exact HEAD a843c40dd8644a4c003a5655dadb3380c1586412 completed the three authorized checks successfully. Contract tests passed; fixed Rhino artifact/dependency verification passed; restricted Rhino host and WebView bridge tests passed. Focused report artifact: webview-rhino-focused-validation. This checkpoint validates only that SHA.
- Security correction: the prior run(code) callback evaluated page-provided code in the persistent source-rule scope, exposing source request bindings such as book/chapter/result and source script globals. WebView run now receives a new per-dialog ScriptBindings scope with only java/source/cache/cookie/baseUrl; source-rule globals are not inherited. Callback invocation uses the function's own ScriptBindings scope when present.
- ABI correction: align the pinned getStringList return shape with List and cacheContent chapter argument with Any; expose cacheFile as two explicit annotated overloads rather than relying on generated default overloads. The ABI test now inventories the complete pinned WebView Java method names/arity and checks key parameter/return types.
- Added a regression test proving the isolated run scope cannot see book, chapter, result or sourceApi while retaining the five explicitly supplied bridge bindings.
- Validation boundary remains exactly the three authorized categories. New exact-HEAD focused CI pending. Overall WebView core remains IN PROGRESS / NOT ACCEPTED.

## 2026-12-05 — follow-up ABI and regression-test placement

- The a843c40 focused CI completed successfully across all three permitted validation types. A subsequent source-scope isolation change is now being checked on its own exact HEAD.
- Follow-up aligns the exposed cacheContent first parameter to the pinned Any? ABI and keeps the run-scope isolation regression inside its test class. The previous intermediate commit 855c7bf3 is superseded; its validation result is not used as acceptance evidence.
- New exact-HEAD focused CI is pending. No additional validation category is enabled.

## 2026-12-05 — focused CI supersession handling

- The focused workflow now uses one concurrency group per branch, so a new focused validation run automatically supersedes the previous run on that branch. Its cleanup step also retires older WebView Rhino focused validation runs whose commit is an ancestor of the current SHA, in addition to the three paused out-of-scope workflows.
- This addresses the intermediate runs 47532328784 (855c7bf3) and 47532387193 (690a6fe8): they are superseded by this workflow correction and must not be counted as validation results. The new run is the only exact-HEAD validation candidate.
- Validation scope remains limited to contract tests, fixed-version Rhino dependency verification and restricted Rhino host/WebView bridge tests.

## 2026-12-05 — WEBVIEW-JSBRIDGE-016 preload navigation state correction

- Exact HEAD bd35729c7e6514f74c62b5b1242f67dd60408f89 passed all three permitted validation categories. Contract tests, fixed-version Rhino dependency verification and restricted Rhino host/WebView bridge tests all succeeded; focused report artifact uploaded.
- Pinned-source comparison found a lifecycle divergence in CustomWebViewClient: upstream resets jsInjected for every main-frame request before deciding whether POST/data:text/html must pass through. Badcat reset it only when intercepting GET. After a POST or data-HTML navigation, a later preload URL request could therefore be incorrectly passed through without injecting the bridge.
- Added a dedicated reset predicate and apply it before routing every main-frame request. Added a regression test and included the policy test in the restricted focused WebView host test selection.
- New exact-HEAD focused CI pending. No validation category beyond the three user-authorized checks is enabled.

## 2026-12-05 — focused workflow command correction

- Run 47533112057 reached the restricted host/WebView test step but Gradle rejected a literal backslash task argument. The new test command had two trailing backslashes instead of one shell line-continuation character; no restricted host tests executed on af055898.
- Contract tests and fixed-version Rhino dependency verification passed on that SHA. The failure is a workflow command-formatting error, not a test assertion or source compile failure.
- Corrected the line continuation and strengthened the preload regression to assert GET interception, POST/data HTML pass-through, and reset on all three main-frame paths. New exact-HEAD focused run pending; do not count the restricted host test as passed until it runs.

## 2026-12-05 — WEBVIEW-JSBRIDGE-016 navigation handoff

- Run 47533325837 passed contract tests and fixed-version Rhino dependency verification but the restricted host step failed at app Kotlin compilation because SourceBrowserDialogHost omitted the import for shouldResetSourcePreloadInjection. The preload reset test did not execute on 5e81fed7; this is a compile/import issue, not a failed assertion.
- Corrected the missing import and extended the navigation policy: HTTP(S), about/data/blob remain in WebView; javascript/file/content/chrome schemes are blocked; other schemes require explicit confirmation. Top-level external clicks now reuse confirmOpenUrl, while subframe external navigation is blocked without prompting.
- Confirmed SourceCatalogActivity handles ACTION_VIEW intent data and calls sourceBookImportUrl before importing. Confirmed import routes remain limited to the two validated Legado/Yuedu book-source JSON forms. intent:// links now use Intent.parseUri only after confirmation and have explicit component/selector removed.
- Added scheme-classification regression tests. New exact-HEAD focused CI pending; restricted host validation for the preload reset fix has not passed yet.

## 2026-12-05 — navigation policy control-flow correction

- The external-navigation change in ae4cd17f introduced an invalid Kotlin return label in an expression-bodied when branch. It is corrected by treating an invalid SourceOpenUrlRequest as a blocked navigation without launching the confirmation coroutine.
- ae4cd17f is superseded and must not be counted as a validation result. The corrected exact-HEAD run will cover the preload reset import, navigation classification and confirmation handoff together.

## 2026-12-05 — navigation test placement correction

- The intermediate 98873ea7 commit placed the new scheme-classification test after the test class closing brace. The test is moved inside SourceWebViewPreloadPolicyTest; the intent:// MIME override also now preserves the parsed intent data instead of clearing it.
- 98873ea7 is superseded and is not acceptance evidence. The next exact-HEAD run is the first candidate for validating the navigation policy and preload reset changes together.

## 2026-12-05 — navigation coroutine import correction

- The intermediate 7b0a1d8b commit moved the scheme-classification test into its class and fixed intent MIME handling, but the new host confirmation callback also requires the kotlinx.coroutines.launch import. Added before accepting the navigation change.
- 7b0a1d8b is superseded and is not acceptance evidence. The next exact-HEAD focused run validates the corrected import, scheme policy and preload reset together.

## 2026-12-06 — WEBVIEW-JSBRIDGE-016 partial upConfig interaction-state correction

- Source comparison confirmed initial longClickSaveImg and scrollNoDraggable settings were applied, but later partial upConfig calls did not consistently use the merged state. An unrelated update could restore the default scroll-drag listener after the source had disabled it; setting longClickSaveImg=false did not remove an already-installed long-click/download listener.
- Corrected the host to use the merged scrollNoDraggable and isDraggable values on each partial update, and to apply merged longClickSaveImg true/false state so handlers are enabled or removed consistently.
- Added SourceBrowserDialogConfigTest coverage proving unrelated updates retain both false values and explicit true updates re-enable them; registered that test in the restricted focused workflow.
- Validation: only the three authorized categories are to run on the resulting exact HEAD: contract tests, fixed-version Rhino dependency verification and restricted Rhino host/bridge tests. No other build, device matrix, broad suite or source scan.
- Status: source/test change committed for exact-HEAD focused validation; WebView core remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-JSBRIDGE-017 inherited RssJsExtensions API gap registration

- Starting HEAD: aac56ab20dd1d399c1b5e83b5c629953f3969aa1. Exact-HEAD focused validation run 47559463975 passed all three authorized validation categories.
- Pinned upstream review of WebJsExtensions inheritance found additional @JavascriptInterface methods inherited from RssJsExtensions that are not exposed by SourceBrowserJavaJavascriptInterface: setContent, setBaseUrl, setRedirectUrl and getString(ruleStr, unescape); inherited UI methods searchBook, addBook, showPhoto and open are also absent. This is a real ABI coverage gap; do not claim full WebView API compatibility.
- Registered implementation slice: expose only rule-context mutations that have real backing state in the current runtime (setContent and setBaseUrl) through the per-dialog Java bridge; add focused behavior/ABI regression tests. Do not fabricate setRedirectUrl or inherited UI actions without their real host providers; record those as explicit remaining blockers until proper typed host ports exist.
- Allowed files: app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt, app/src/main/java/app/badcat/client/runtime/SourceBrowserJavascriptBridge.kt, app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserJavascriptBridgeTest.kt, app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserApiAbiTest.kt, this audit file and the third-category overview.
- Validation remains limited to contract tests, fixed-version Rhino dependency verification, and restricted Rhino host/bridge tests. No independent production build, full Android build, device matrix, broad suite, source scan or unrelated cleanup.
- Acceptance: focused tests prove content/base URL mutations reach the live source-rule context and annotated WebView ABI exposes the expected overloads; unsupported inherited APIs remain explicit blockers. Overall WebView status remains IN PROGRESS / NOT ACCEPTED.


### WEBVIEW-JSBRIDGE-017 — inherited rule-context mutators implemented (validation pending)

- Implementation commits: d2b208c97fd21659a0da0296ba8338dc273a31ae (live runtime base-URL setter), 53cf986a1cd64720c75bb63bb0f02cd8dac70815 (bridge exposure), 9d81ff0d32748f86b393f140cdef1d2eb4833eb0 (behavior regression test), 1591b34ab003f612813c2f61728d5b945de4f0af (annotated ABI regression).
- RhinoSafeSourceJavaExtensions.setContent(content, baseUrl) now delegates base URL updates through the same validated setBaseUrl path; setBaseUrl updates the live source-rule base URL writer. The per-dialog SourceBrowserDialogBridge and @JavascriptInterface Java bridge expose setContent(content[, baseUrl]) and setBaseUrl(baseUrl).
- Added a behavior test proving WebView-side setContent and setBaseUrl update the exact state consumed by subsequent source selector evaluation; added ABI arity assertions for the exposed methods.
- Both focused tests were already selected by .github/workflows/webview-rhino-focused-validation.yml. New branch HEAD is 1591b34ab003f612813c2f61728d5b945de4f0af before documentation finalization; exact-HEAD focused CI must pass all three authorized categories before accepting this slice.
- Still blocked/not implemented: setRedirectUrl (no equivalent redirect state in the current source parser host), and inherited RssJsExtensions UI operations searchBook, addBook, showPhoto and open (require real typed Badcat host providers). Do not claim WebView core complete.


## 2026-12-06 — WEBVIEW-CORE-018 全部阻断缺口整批收口（已登记，尚未实施）

- **起始 HEAD：** 02bbdabb68fc67cac3bbfa4fab3b34545b1d613c；固定 Legado 行为基准：`330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- **任务目标：** 在不降级上游行为、不使用 no-op/空壳/假成功的前提下，一次性核销 WebView 核心现存阻断缺口；所有实现和定向回归完成后，才对最终 exact HEAD 手动提交一次专用验证。
- **已并入基线：** WEBVIEW-JSBRIDGE-017 的 setContent/setBaseUrl 真实规则上下文更新及 ABI/行为测试已存在于起始 HEAD；本任务不重复实现。
- **本批必须处理的阻断项：**
  1. 固定上游 `WebJsExtensions -> JsExtensions/RssJsExtensions` 全继承 API/重载/返回 ABI：补齐 `getString(rule, unescape)`；为 `setRedirectUrl` 建立真实规则上下文状态；`searchBook/addBook/showPhoto/open` 必须接入真实类型化 Badcat 宿主能力，否则保留明确失败并列为阻断，禁止假成功。
  2. WebChromeClient：视频全屏/退出全屏、方向恢复、屏幕常亮状态、窗口关闭、默认视频海报及控制台行为，按固定上游语义实现；不得与独立播放器 API 混为一谈。
  3. Cookie 闭环：打开时书源 Cookie -> Android CookieManager；页面会话产生/更新的 Cookie 在 Dialog 正常关闭、取消及异常释放路径回写同一 source Cookie jar；按域/路径/过期语义处理，不得把其他源或其他域 Cookie 混写。
  4. 主文档 preload 响应保真：状态码、原因短语、响应头、最终 URL/重定向、MIME/charset、Set-Cookie、非 HTML/附件回退、请求取消和有界响应体；保持 POST/data:text/html 绕过及导航状态重置。
  5. Dialog 生命周期/宿主错误：宿主不可用或 Activity 销毁时显式失败；Dialog 关闭时取消协程、撤销接口、恢复方向/屏幕常亮并释放 WebView。
  6. 规则上下文和配置：run 保持隔离，同时补齐安全允许的上游语义上下文；方向锁定仅在上游要求的全屏态生效且恢复策略一致；partial upConfig 使用合并状态，不丢失响应式宽度/高度等既有设置。
  7. ABI/契约覆盖：从固定上游注解方法和继承层级生成/核对方法名、参数类型/顺序、重载、返回类型及关键行为；覆盖成功/失败 Promise、关闭后拒绝调用、Cookie/导航/预加载/配置合并。
- **允许文件（本任务独占；若实现确需新增文件，先在本登记中补充后再写）：**
  - `app/src/main/java/app/badcat/client/SourceBrowserDialogHost.kt`
  - `app/src/main/java/app/badcat/client/SourceBrowserActivity.kt`
  - `app/src/main/java/app/badcat/client/runtime/SourceBrowserJavascriptBridge.kt`
  - `app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt`
  - `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt`
  - `app/src/main/java/app/badcat/client/runtime/SourceLoginSession.kt`
  - `app/src/main/java/app/badcat/client/runtime/SourceBrowserDialogConfig.kt`
  - `app/src/main/java/app/badcat/client/runtime/SourceWebViewHostPort.kt`
  - `app/src/main/java/app/badcat/client/runtime/AndroidSourceWebViewHost.kt`
  - `app/src/main/java/app/badcat/client/runtime/AndroidSourceWebViewCookieSync.kt`
  - `app/src/main/java/app/badcat/client/runtime/SourceWebViewPreloadPolicy.kt`
  - `app/src/main/java/app/badcat/client/runtime/SourceWebViewInteractionCoordinator.kt`
  - `app/src/main/java/app/badcat/client/runtime/RhinoSourceCookieExtensions.kt`
  - `app/src/main/java/app/badcat/client/runtime/SharedPreferencesSourceCookieJar.kt`
  - `app/src/main/java/app/badcat/client/runtime/SourceWebViewCookieHeader.kt`
  - `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserApiAbiTest.kt`
  - `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserApiContractTest.kt`
  - `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserJavascriptBridgeTest.kt`
  - `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserDialogConfigTest.kt`
  - `app/src/test/kotlin/app/badcat/client/runtime/SourceWebViewPreloadPolicyTest.kt`
  - `app/src/test/kotlin/app/badcat/client/runtime/SourceLoginSessionTest.kt`
  - `app/src/test/kotlin/app/badcat/client/runtime/SourceWebViewCookieHeaderTest.kt`
  - `app/src/test/kotlin/app/badcat/client/runtime/SourceWebViewInteractionCoordinatorTest.kt`
  - `.github/workflows/webview-rhino-focused-validation.yml`
  - `app/src/main/java/app/badcat/client/SourceSearchActivity.kt`（为 WebView 的 searchBook/explore 宿主路由提供受限 source scope 与 explore-only 入口）。
  - 本审计与 `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`。
- **排除项：** 不做独立生产编译、完整 Android Debug Build、设备矩阵、HtmlUnit/Room/G2d PoC、全量第三类测试、真实书源扫描、其他产品类别或与正常使用无关的小 Bug。
- **唯一验证授权：** (1) integration-contract 契约测试；(2) 固定 Legado SHA/Rhino JAR 版本、大小、Git blob SHA-1 与 Gradle 实际解析版本校验；(3) 受限 Rhino 宿主/JS ABI/source-cache/WebView 定向 JVM 测试。测试任务自身所需编译仅作测试前置，不另作生产编译结论。
- **CI 防提前触发：** 本登记提交起，专用 workflow 暂时仅保留 `workflow_dispatch`；全部代码与测试批次完成并复核后，再手动 dispatch 一次最终 exact-HEAD 验证。期间不因中间提交自动启动 CI。
- **验收门槛：** 所有阻断项逐项有真实实现或明确不可实现的宿主依赖证据；不得将“显式报错”写成兼容通过。三类验证须在同一个最终 exact HEAD 全部通过，之后回写审计并复核；否则仍为 IN PROGRESS / NOT ACCEPTED。
- **当前状态：** REGISTERED；尚未修改生产代码；未启动 CI。


## 2026-12-06 — WEBVIEW-CORE-018 实施记录（等待整批验证）

- **当前代码 HEAD（文档提交前）：** `c5f842cc498370e55529b4c7ed0864111e37b522`；固定 Legado 基准仍为 `330e606c4d57e08adc056ff8ab7a4132c784da9a`。
- **已实现：**
  1. JavaScript API/ABI：加入 `getString(rule, unescape)`、`setRedirectUrl` 与实时 redirect/base URL 状态；修正 `isUrl` 提取的绝对 URL 解析与空值回退；加入 `java.put/get`。`java.get(url)` 的响应在 JS 侧包装为 StrResponse 兼容 facade（body/code/header/raw/parse/select 等）；`setContent/setBaseUrl/setRedirectUrl` 通过 JS facade 保持链式调用。
  2. RSS/页面宿主能力：`searchBook/addBook/showPhoto/open` 接入真实 Activity/Fragment 路由；`open` 支持 search/login/sort/rss/explore，并把数据库查询移到 IO；视频播放、阅读配置、主题模式/主题配置接入 Legado/Badcat 实际 provider。未知 route 与缺少宿主时明确失败。
  3. WebChromeClient：实现默认视频海报、custom view 全屏容器、窗口尺寸/BottomSheet 状态、方向、屏幕常亮恢复、`window.close`；ConsoleMessage 遵循 `AppConfig.recordLog` 并写入 AppLog。
  4. Cookie：打开时导入 source Cookie；GET 主框架导航前按 source jar seed；记录本 Dialog 的 Cookie baseline，关闭/取消时只回写变化的键并删除本次会话中确实消失的原有键；preload 主文档请求用 source jar + 当前 WebView session delta 组装 Cookie，避免直接带入未变化的进程级 Cookie。
  5. Preload：保留 HTTP status/reason/headers、最终 redirect URL（通过 base href）、MIME/charset 与 Set-Cookie 目标 URL；非 HTML/附件返回原始响应；过滤被转换 body 失效的头；响应体上限 8 MiB；Dialog 关闭时取消活动 OkHttp preload call；POST/data:text/html 绕过保持；HTML load history URL 使用原 URL。
  6. Dialog/规则上下文/config：Activity 不可用时显式失败；关闭时撤销 JS bridge、取消协程/预加载并释放 WebView；run scope 仍隔离，只提供 result/key/page/rule 与可用时的 book/chapter JSON plain-object 快照；响应式 partial upConfig 使用合并后的 breakpoint/width/peekHeight。
  7. 回归测试：补充 API ABI、链式调用 facade、getString 解码/redirect URL、java.put/get、run scope 安全快照、typed host provider、Cookie delta、preload headers/base URL/体积上限、responsive merge 测试。
- **验证状态：** 上述测试均已编写并加入专用 workflow，但本记录时点尚未运行；没有任何 CI 通过结论。workflow 只允许 `workflow_dispatch`，并只执行登记的三类验证。
- **兼容边界/风险记录：**
  - Android `CookieManager` 仍是进程级共享存储，WebView 子资源继续由系统 CookieManager 发送；这是固定上游 WebView 的共享 CookieManager 模型。主文档 preload 已改用 source jar + 本会话 delta；同域 Cookie 的共享语义仍遵循上游域级 CookieStore，不宣称新增 per-source WebView Cookie partition。
  - `book/chapter` 只有调用方实际提供 JSON binding 时才会注入为只含数据属性的 Rhino plain object；没有 binding 时保持 undefined，不伪造对象。
  - `java.get(url)` 的 parse/select facade 使用浏览器 DOMParser，覆盖常用 text/html/attr/selection 链，但不是 Jsoup 的全部边界行为；需要通过固定契约测试确认现有覆盖范围。
  - Android WebChromeClient/窗口旋转/系统 CookieManager 生命周期没有真机验证；本任务明确禁止设备矩阵，不能把 JVM 定向测试描述为设备运行验证。
  - WebView dialog 没有 batch cache-content 上下文；`cacheContent` 在非 batch 情况明确失败，符合上游对无 batch context 的失败语义，不伪造成功。
- **当前状态：** IMPLEMENTED_PENDING_VALIDATION / IN PROGRESS / NOT ACCEPTED。仍须完成整批代码复核、三类授权验证在同一个最终 exact HEAD 全部通过、再回写结果；在此之前不得宣称 WebView 核心已补齐。


## 2026-12-06 — WEBVIEW-CORE-018 兼容性补充复核

- **本次复核 HEAD：** `cf8ddfeb5b99b24ed11b1661af020016726660ae`。
- RSS 的 `open("rss")` 路由进一步按固定上游补齐：singleUrl/外部 URL 确认、startHtml 静态页与 `@js:`/`<js>` 受限求值、文章/收藏阅读记录查找与写入；所有 Room 查询/写入均放到 IO，Activity/Fragment 跳转回到 Main。
- `open("login")` 避免重复打开当前登录页；`open("search")` 在缺少 query 时保持上游无操作行为；sort JSON object 检测与上游保持一致。
- `getString(rule, unescape)` 使用固定上游相同的 Apache Commons HTML4 unescape 行为。
- Cookie 导航异步 seed 回调在 Dialog teardown 后检查 bridge active 状态，不再向已销毁 WebView 调用 `loadUrl`。
- 仍未运行验证；本节只记录代码复核，不构成 CI/真机通过结论。
- 状态继续保持 IMPLEMENTED_PENDING_VALIDATION / IN PROGRESS / NOT ACCEPTED。


## 2026-12-06 — 最终代码复核准备进入唯一授权验证

- **代码复核起点 HEAD：** `eb324f4e94dccb864bd2413d05803e35004bbafe`。
- RSS 的 startHtml/阅读历史补齐后，已将 RSS source 查询、文章/收藏查找、阅读记录写入、登录源解析、视频源查找统一移至 IO；Activity 启动回 Main。
- JavaScript response facade 补齐 StrResponse 常用别名（getBody/getCode/getUrl/getCallTime/getRaw）、raw/parse/select/DOM element 常用选择操作；其解析器为 WebView DOMParser，不宣称完全等价于 Jsoup。
- 专用 workflow 的任务集合已核对：仅 integration-contract 契约测试、固定 Rhino 版本/工件验证、受限 Rhino host + WebView bridge 定向 JVM 测试；不含生产 APK 构建、完整 Debug Build、设备矩阵或全量测试。
- 代码审查阶段未发现重复 import；尚未执行验证。后续只有在最终代码复核通过后才触发上述唯一工作流。
- 状态：IMPLEMENTED_PENDING_VALIDATION / IN PROGRESS / NOT ACCEPTED。


## 2026-12-06 — Cookie baseline 并发一致性修复

- **实现 HEAD：** `bb5b763876f1684db49747d0ef3aa7c298c5ec7c`。
- WebView 主文档/导航与 OkHttp preload 可能并发回调；此前 source Cookie 与 WebView Cookie baseline 使用 contains-then-write，多个回调可能重复采样并覆盖彼此，造成同一 URL 的会话差分基准不稳定。
- 新增 `recordSourceWebViewCookieBaseline`：以共享 baseline map 为锁，对每个 URL 原子地只采集并保存第一次 source/WebView Cookie 快照；后续并发回调复用同一快照。
- Dialog host 的主导航 baseline 改用该原子 helper；新增并发回归测试，断言两个并发回调取得同一 baseline，source/WebView 各只读取一次。
- 未启动 CI；只增加已授权的 Cookie 定向 JVM 测试。状态仍为 IMPLEMENTED_PENDING_VALIDATION / IN PROGRESS / NOT ACCEPTED。


## 2026-12-06 — 登录 WebView 受限规则上下文补齐

- **实现 HEAD：** `afeef5b98ca265bdd03112d4fd5bab09f95fc3c8`。
- 最终差分复核发现，普通书源 WebView Dialog 的受限 Rhino scope 已注入 rule/book/chapter JSON 快照，但登录 WebView Dialog 的同一构造路径仍只注入 result/key/page，导致登录页脚本调用继承 `open(...)` 进入 HTML/JS 页面时，可能丢失上游规则上下文。
- 登录 Dialog scope 现在也注入 `rule`、`book`、`chapter`，并复用相同的 JSON -> 无原型 Rhino NativeObject 安全转换；不开放 Android/Java package 反射。
- 新增定向 JVM 测试覆盖嵌套对象、数组、chapter 属性及 rule/page/key 读取。
- 尚未执行授权 CI；该补充仅是代码和测试已提交，不代表测试通过。状态仍为 IMPLEMENTED_PENDING_VALIDATION / IN PROGRESS / NOT ACCEPTED。


## 2026-12-06 — 历史 WebView 验证失败原因归档（非当前 HEAD 证据）

- 历史 run：`47565744661`，验证 SHA：`1d037a777ee8e14f05a5418dbf4cf88a8cbfba78`，结论 `failure`。
- 失败发生在定向 JVM 测试任务的 Kotlin 编译前置阶段；错误为 `SourceBrowserJavascriptBridge.kt` 的 `setBaseUrl` JavaScript facade 声明返回 `String?`，却直接返回 `RhinoSourceAnalyzeRuleFacade`。
- 后续代码已调整 facade：调用桥接更新上下文后，返回传入的 `baseUrl` 字符串；`setContent` 同样返回输入内容字符串，JS Proxy 继续提供 fluent AnalyzeRule 链式语义。
- 该历史 run 不是当前 HEAD 的验收结果；本次新增登录 run-scope 上下文也尚未验证。不得把旧 SHA 的失败/通过移植为当前 SHA 的结论。


## 2026-12-06 — 继承搜索 API bookType 参数链修复

- **实现提交：** `51c59fa69e768b01974fbced221bb7b8cd6d20f1`、`9b2b48dd6b62136d5773df17844cb2e37c754768`、`c0ec62379d75ff42ea9aef00c04607297e588524`、`597fbdaa1c399d3f1202d53af948955fef929ca4`。
- 最终接口交叉核对发现 `SourceBrowserDialogHostPort.searchBook` 已要求 `bookType`，但 Rhino bridge 调用及 Android host override 仍是旧三参数签名，造成接口编译不一致，并会丢失漫画/综合搜索类型。
- 现在 bridge 将构造时的 `bookType` 原样传递到 host；host 映射为小说/漫画/综合搜索类别；定向测试使用非默认 `bookType=1` 断言完整传递。
- 这是源码修复和测试补充，尚未运行授权 CI；不得视为编译或契约测试已通过。状态仍为 IMPLEMENTED_PENDING_VALIDATION / IN PROGRESS / NOT ACCEPTED。


## 2026-12-06 — 本轮接口差分确认的真实宿主阻断项

- 固定上游 `RssJsExtensions.open` 明确支持 `sort` 和 `rss` 两条路由；当前 Badcat host 对这两项仍显式抛出 `UnsupportedOperationException`。仓库当前没有可复用的原生 `RssSortActivity` / `ReadRssActivity`，因此不能用搜索页或普通 WebView 冒充 RSS 阅读/分类页面。此项仍是继承 API 的真实功能缺口，需先实现并登记相应 RSS UI/provider 后才能称为兼容。
- `openVideoPlayer(..., isFloat=true)` 当前显式拒绝浮动播放；非浮动模式只交给系统外部播放器。浮动播放 provider 未实现，仍不具备完整上游兼容性。
- 上述能力不得用 no-op 或假成功补齐；当前仍为 NOT ACCEPTED。此记录是差分结果，不扩展本轮验证范围，也不启动 CI。


## 2026-12-06 — WEBVIEW-CORE-018 focused validation selection correction

- Added the already-registered `SourceLoginSessionTest` and `SourceWebViewInteractionCoordinatorTest` suites to `.github/workflows/webview-rhino-focused-validation.yml`; these cover source login header/Cookie/domain behavior and browser await single-flight, cancellation/retry and interactive UI serialization.
- No production code changed in this correction. The workflow remains `workflow_dispatch` only; no CI was triggered. These suites and the three authorized validation categories remain pending on one final exact HEAD.
- Code re-audit also confirms unresolved host parity blockers remain: `SourceBrowserDialogHost.open("rss"/"sort")` still throws `UnsupportedOperationException`, and `openVideoPlayer(isFloat=true)` still throws. These are not accepted compatibility behaviors and must remain explicitly open until real Badcat host providers are implemented and tested.


## 2026-12-06 — WEBVIEW-CORE-018 scope extension preregistration: browser verification cookie handoff

- **Task slice:** WEBVIEW-CORE-018-BROWSER-COOKIE-FLIGHT-001; status `registered`.
- **Reason:** source review found the verification-flight owner can return a successful WebView result with updated cookies while a same-source/origin follower receives `Refetch` before the owner's host-level cookie writer runs. The follower's current `Refetch` outcome carries an empty cookie header, so its immediate retry may run with stale source cookies. This affects the normal concurrent verification/refetch path.
- **Allowed production file added:** `app/src/main/java/app/badcat/client/runtime/SourceWebViewInteractionCoordinator.kt`.
- **Existing allowed files used:** `app/src/main/java/app/badcat/client/runtime/AndroidSourceWebViewHost.kt` (only if needed), `app/src/test/kotlin/app/badcat/client/runtime/SourceWebViewInteractionCoordinatorTest.kt`, this audit, and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** the shared-flight completion carries the owner's returned cookie header to followers; follower returns `SourceBrowserResult.Refetch(cookieHeader)`; a regression test proves the exact cookie handoff and existing single-flight/retry behavior remains intact. No CI is started until the whole WebView batch is complete.
- **Validation:** only the already-authorized restricted Rhino/WebView focused JVM test suite; no production build/device matrix/real-source scan.


## 2026-12-06 — WEBVIEW-CORE-018-BROWSER-COOKIE-FLIGHT-001 implementation result

- **Implementation commit:** `76227a3a71ea8bf1ab0f8b4f395dca4561dd78fc`.
- **Regression-test commit:** `23326ab0d20895dd90b9b4c5dc2cafb36d1e7e9b`.
- `BrowserFlightOutcome.Completed` now carries the owner's result Cookie header. A same-source/origin follower returns `SourceBrowserResult.Refetch(cookieHeader)` instead of an empty-cookie Refetch, so the waiting caller can persist the successful WebView session cookies before its retry.
- Extended `sameSourceAndOriginBrowserVerificationSharesOneUiFlight` to assert the exact `session=verified; Path=/; HttpOnly` header reaches the follower; existing assertions still check that only one UI flight is launched.
- **Validation:** not run. The test is included in the authorized focused workflow, but no CI was started; this is source/test implementation evidence only.
- **Status:** implementation present; exact-HEAD validation pending; WebView remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 BookSource RSS-route fallback correction preregistration

- **Task slice:** `WEBVIEW-CORE-018-BOOKSOURCE-RSS-ROUTE-FALLBACK-001`; status `REGISTERED`.
- **Start HEAD:** `015ccc5bcd9cfdd5b78b06e8a4bf4964a8050f7d`; fixed Legado pin remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Pinned contract evidence:** `RssJsExtensions.open("rss"/"sort")` first resolves an `RssSource` from the optional origin, otherwise casts the current source to `RssSource`; when neither exists it returns without launching UI. The Badcat WebView host currently represents BookSource contexts and has no RssSource model/DAO. Its unconditional `UnsupportedOperationException` therefore diverges from the pinned missing-RssSource behavior.
- **Goal:** make the BookSource host return before Activity lookup for the RSS-only `rss` and `sort` routes, matching the upstream missing-RssSource branch. This is not an RSS implementation and must not be reported as one.
- **Allowed files:** `app/src/main/java/app/badcat/client/SourceBrowserDialogHost.kt`; `app/src/main/java/app/badcat/client/runtime/SourceWebViewHostPort.kt`; `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserApiContractTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Excluded:** adding RSS entities/DAO/import/reader/sort UI, RSS parsing/storage, or any Legado product UI; adding video/audio/TTS UI; changing other navigation routes or expanding test/CI scope.
- **Acceptance:** a pure route predicate used by the production host recognizes only `rss` and `sort` case-insensitively; host returns for those routes before requiring a resumed Activity; tests prove these routes are classified separately from supported BookSource routes. All other registered WebView work remains subject to the original WEBVIEW-CORE-018 validation gates.
- **Validation:** only the previously authorized restricted Rhino/WebView focused JVM workflow; no CI until the complete registered WebView batch has been reviewed.


## 2026-12-06 — WEBVIEW-CORE-018-BOOKSOURCE-RSS-ROUTE-FALLBACK-001 implementation result

- **Implementation HEAD:** `5da634559957a3036152b5941da0745eff215774`.
- **Commits:** preregistration audit `5462930800f8976efdf090ab6440228e9cdea50c`; overview preregistration `467bf707f5bf94be7fae3b5d907cbab63ffa9f73`; route predicate `16edc78093f6af50f1b274f30dc7a1a873d65b47`; host early-return `12185f61369400c796dd194812d7cb9393933161`; removal of the stale unconditional exception `a75043a085c026155b4e64f5d85c93beaf408a73`; regression test `5da634559957a3036152b5941da0745eff215774`.
- Added `isBookSourceRssOnlyRoute` to the typed WebView host contract layer. The production host now returns for `rss`/`sort` before requiring a resumed Activity, matching the pinned `RssJsExtensions.open` branch when no `RssSource` resolves in a BookSource context.
- Added a focused contract test for the exact two routes, case normalization, and non-RSS routes. The test is authored but has not run.
- **No RSS feature was added:** no RSS model/DAO/parser/import/reader/sort UI was introduced. This is only the upstream missing-RssSource fallback for the existing BookSource host.
- **Media boundary:** native/floating video playback remains outside the Badcat book-source product scope under the master checklist's prohibition on adding unrelated media product UI. The current `openVideoPlayer` path is not claimed as upstream video-player parity; do not represent the overall Legado runtime as fully compatible on that basis.
- **Validation:** no test/build/CI was run. The only permitted validation remains the previously registered focused workflow; it must run once on the final exact HEAD after the full WebView code review.
- **Status:** this route correction is IMPLEMENTED_PENDING_VALIDATION. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED until the authorized exact-HEAD validation passes; full pinned Legado compatibility remains NOT ESTABLISHED.


## 2026-12-06 — WEBVIEW-CORE-018 final source review checkpoint

- **Review base HEAD:** `51971acf09a2258759377545407c05f14e6d244e`; overview checkpoint commit: `f405cc6a3437a827f8799cf4e65d305c552dde0c`; BookSource route implementation/test snapshot: `5da634559957a3036152b5941da0745eff215774`.
- Reviewed the current production host and bridge surfaces plus the exact focused workflow test selection. No additional in-scope production edits were identified after the BookSource RSS fallback correction. The code-level Cookie handoff and regression test from the prior registered slice remain present.
- **Intentional product exclusions:** RSS routes require an upstream `RssSource`; Badcat's current source runtime is BookSource-scoped. The missing-RssSource behavior is now the pinned early return. RSS data/UI are not introduced. The upstream native/floating video player depends on the separate VideoPlay/media product stack and is excluded by the master product boundary; floating video remains explicitly unsupported, and the external-player fallback is not claimed as equivalent.
- **Workflow audit:** current workflow remains manual-only and retains exactly the three registered validation categories. No current exact-HEAD run exists; no active duplicate run was found. Historical successful run `47560006827` passed on SHA `02bbdabb68fc67cac3bbfa4fab3b34545b1d613c`, which is 120 commits behind the current code/test snapshot and cannot validate it. Historical failure `47565744661` is on SHA `1d037a777ee8e14f05a5418dbf4cf88a8cbfba78` and is likewise not current evidence.
- **Tests/CI:** not run in this review. The connected GitHub tools available here are read/write for repository contents and read-only for Actions; they do not provide the `workflow_dispatch` operation. No attempt was made to change the manual-only workflow trigger or to substitute a production build/device test.
- **Current state:** implementation and regression test are committed; exact-HEAD validation is still pending. WEBVIEW-CORE-018 remains IMPLEMENTED_PENDING_VALIDATION / IN PROGRESS / NOT ACCEPTED. Do not claim WebView validation, APK readiness, native video parity, or full pinned Legado compatibility.


## 2026-12-06 — WEBVIEW-CORE-018 WebView Cookie root-scope correction preregistration

- **Task slice:** `WEBVIEW-CORE-018-WEBVIEW-COOKIE-ROOT-SCOPE-001`; status `REGISTERED`.
- **Start HEAD:** `e6f510ec31b402de9742d7b46ce300a390bab5fe`; fixed Legado pin remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Finding:** pinned `NetworkUtils.getBaseUrl` returns scheme + authority only, and pinned `CookieManager.applyToWebView` calls `CookieManager.setCookie(baseUrl, pair)`. Badcat currently calls `setCookie(fullPageUrl, pair)` in `setSourceWebViewCookies`. Android applies the RFC default-path when `Path` is absent, so a cookie imported while visiting `/login/page` may be scoped to `/login` and then omitted from later `/api` or `/reader` requests. This breaks normal login/session continuity.
- **Goal:** normalize the CookieManager target to the HTTP(S) origin root (scheme, host and non-default port; no page path/query/fragment) before setting each source cookie, matching the pinned root/base URL behavior without globally clearing unrelated process cookies.
- **Allowed files:** existing `app/src/main/java/app/badcat/client/runtime/AndroidSourceWebViewCookieSync.kt`; existing `app/src/test/kotlin/app/badcat/client/runtime/SourceWebViewCookieHeaderTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** a pure origin-normalization helper strips path/query/fragment, preserves scheme/host/non-default port and rejects invalid/non-HTTP URLs; `setSourceWebViewCookies` uses that origin for every pair; JVM tests cover deep paths, query, ports and invalid URL. Do not add cookie partitioning or change global CookieManager cleanup semantics in this slice.
- **Validation:** only the previously authorized three-category focused WebView workflow after the entire WebView batch is complete. No CI is started for this intermediate fix.


## 2026-12-06 — WEBVIEW-CORE-018-WEBVIEW-COOKIE-ROOT-SCOPE-001 implementation result

- **Implementation/test HEAD:** `71ddd07388fa02d24475e0ae301b05439e3942ac`.
- **Commits:** audit preregistration `df324f424301f36b0d3b14c9b5d585a575610a8b`; overview preregistration `6a1b5c99eea0b637e2f0d86090ad1e4b409419ad`; origin-root helper and CookieManager wiring `b46bb4718e782e31e54d05bf38dd374f64ad452e`; case-insensitive pinned `@js:` URL parsing `d0d0ed949e185bc49cdc5c9384377ffee0fe53a2`; regression tests `a1b6f51cd85f04385ccd68cace1153ae6cce159a` and `71ddd07388fa02d24475e0ae301b05439e3942ac`.
- **Code change:** `sourceWebViewCookieBaseUrl` now strips the optional case-insensitive `@js:` wrapper, normalizes HTTP(S) to origin root, preserves host and non-default port, and removes page path/query/fragment. `setSourceWebViewCookies` now calls Android CookieManager with this normalized base URL instead of the full page URL. It does not clear process-wide cookies or introduce source partitioning.
- **Regression coverage:** deep nested login path/query/fragment; non-default port; lowercase and uppercase `@js:`; invalid, javascript and file URLs.
- **Validation:** tests are authored but not run. No CI/build/device validation started. The regression test is in the already-authorized `SourceWebViewCookieHeaderTest` suite.
- **Status:** IMPLEMENTED_PENDING_VALIDATION. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED pending final exact-HEAD authorized validation and remaining source review.


## 2026-12-06 — WEBVIEW-CORE-018 explicit explore URL route correction preregistration

- **Task slice:** `WEBVIEW-CORE-018-EXPLORE-ROUTE-URL-001`; status `REGISTERED`.
- **Start HEAD:** `30373e673e0bb06de1388e03768c902b485b3ec8`; fixed Legado pin remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Finding:** pinned `RssJsExtensions.open("explore", url, title, origin)` resolves the target BookSource (origin or current source) and launches the discovery list using the exact supplied `url` and title. Badcat's current `SourceBrowserDialogHost.open("explore")` ignores `url`, routes to generic aggregate discovery, and the current `ReadingEngine.explore` only uses the source's configured `exploreUrl`. A source script opening a category/custom explore URL therefore shows the wrong results.
- **Goal:** preserve the supplied URL and title through the Badcat search/discovery screen and execute that URL with the selected BookSource's `ruleExplore`, requested page, and existing bounded source transport. Keep the existing Badcat screen; do not import Legado Explore UI.
- **Allowed files:** `app/src/main/java/app/badcat/client/SourceBrowserDialogHost.kt`; `app/src/main/java/app/badcat/client/SourceSearchActivity.kt`; `integration-contract/src/main/kotlin/app/badcat/engine/ReadingEngine.kt`; `integration-contract/src/main/kotlin/app/badcat/engine/SourceReadingEngine.kt`; `integration-contract/src/main/kotlin/app/badcat/engine/SourceExploreService.kt`; `integration-contract/src/test/kotlin/app/badcat/engine/SourceExploreServiceTest.kt`; `integration-contract/src/test/kotlin/app/badcat/engine/SourceReadingEngineTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** explicit URL and origin/current-source identity reach the Badcat screen; the engine uses the supplied URL rather than the configured default `exploreUrl`; page and `ruleExplore` are preserved; explicit `open("explore")` does not get rejected solely because `enabledExplore` is false (the pinned explicit route does not gate on that flag); blank URL preserves upstream no-op; ordinary aggregate discovery behavior remains unchanged.
- **Exclusions:** no Legado UI, no RSS/video/TTS features, no changes to general search/planner behavior, no broad reading-engine redesign.
- **Validation:** only the previously authorized integration-contract tests and restricted Rhino/WebView focused JVM workflow; no CI until the entire WebView batch has been reviewed.


### Scope clarification — explicit explore source fallback

- The route must match upstream source resolution exactly: if `origin` resolves to a BookSource, use it; otherwise fall back to the current BookSource (`sourceKey`). The UI therefore receives both requested origin and current-source fallback identity. It must not silently show an empty result solely because an optional origin key was stale.
- The supplied `url` is mandatory for this explicit route; blank remains a no-op. The explicit route may bypass only the `enabledExplore` gate, not source enabled state or URL/request safety.


- **Test-scope amendment:** add existing `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserApiContractTest.kt` to the allowlist to exercise the pure explicit-explore source-resolution/operation-selection helpers. This suite is already included in the authorized focused workflow; no workflow expansion is required.


## 2026-12-06 — WEBVIEW-CORE-018-EXPLORE-ROUTE-URL-001 implementation result

- **Implementation/test HEAD:** `0808f2eb2d3efcfd09156dfd5725734c8150f56d`.
- **Commits:** audit preregistration `d2087d2e9bde402fbc448a72dc35f66a80cb0335`; overview preregistration `b3976b1181ee60cbc25e85e64bd3d813cf69731d`; source fallback clarification `dd71ae4e4977112a3bf18c5c33a1bb9d3709c705`; overview clarification `eedde1a28698af50206ee7cf77b46956e5cff08a`; explicit explore service gate `c5dfd71fc24fbaa91b0e3ce0524a58b093dc48e7`; ReadingEngine contract `4a034f01e8454fd183b18b06aa621daf07a2ac61`; SourceReadingEngine adapter `b1cdc1572e8cdc82e66dd8334ed7ed920d3590c5`; service test `c1c7a2068e6983ba835d6bd0f9344bc2bdfd8850`; engine test `732f638c9f503f3bd13082749588f3b3c27a86f2`; Badcat discovery screen wiring `fba50344399f254e2ef3b73f4c32c318ca3688e3`; host route `1a642c9443fdae42fff5f1d440745eb7fcb59933`; exact source-key resolution `ade2b15c7bdf7984470764643b1a7576e211d9a6`; contract-test scope amendment `aa0097aa971ea842d94c13ce0b471bcf34011f47`; overview amendment `3c126382329ad2687a9da095579562509f2ecf27`; pure route helpers `d95fb6df97d94841637061db1e1fa1035aba5d27`; route contract tests `0808f2eb2d3efcfd09156dfd5725734c8150f56d`.
- **Behavior implemented:** `open("explore", url, title, origin)` now no-ops for blank URL; otherwise it opens the existing Badcat `SourceSearchActivity`, passes the exact explicit URL/title and current source fallback identity, and resolves an enabled origin BookSource by exact source ID before falling back to the current source. It no longer substitutes the configured aggregate `exploreUrl`.
- **Engine path:** added `ReadingEngine.exploreAtUrl`; `SourceReadingEngine` executes the supplied URL via `SourceExploreService` and the source's `ruleExplore`, preserving requested pagination and bounded transport. The explicit route bypasses only `enabledExplore`, matching pinned `WebBook.exploreBook`; the source must still be enabled. Existing aggregate `explore` behavior is unchanged.
- **Regression coverage:** service-level explicit URL with disabled explore toggle; engine-level explicit URL, page template and ruleExplore parsing; app contract tests for origin-first/current-source fallback and enabled novel-only explicit operations. The existing `SourceBrowserApiContractTest` is already selected by the authorized focused workflow.
- **Validation:** tests are authored but not run. No CI/build/device validation started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED pending the final exact-HEAD focused validation and remaining source review.


## 2026-12-06 — Historical WebView/RSS status reconciliation

- Earlier audit/overview notes claiming a completed RSS UI provider or complete `open("rss")` implementation are superseded and must not be used as current acceptance evidence. The exact current source tree has no RSS model/DAO/reader/sort Activity/provider.
- The current BookSource-only host returns for `rss`/`sort` when no `RssSource` resolves, matching the pinned upstream no-RssSource branch only. It does not provide RSS UI or data compatibility.
- Current `setRedirectUrl`, `searchBook`, `addBook`, `showPhoto`, and BookSource `search/login/explore` implementations are present. WebChromeClient fullscreen custom-view handling is not native/floating `openVideoPlayer` parity.
- This reconciliation does not authorize RSS/media product expansion; WEBVIEW-CORE-018 remains bounded to the existing BookSource runtime and is still IN PROGRESS / NOT ACCEPTED pending validation.


## 2026-12-06 — WEBVIEW-CORE-018 legacy WebView login route correction preregistration

- **Task slice:** `WEBVIEW-CORE-018-LOGIN-ROUTE-LEGACY-WEBVIEW-001`; status `REGISTERED`.
- **Start HEAD:** `fbb98655b5c52c80f85a695cb98c33ec356971ee`; fixed Legado pin remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Finding:** pinned `RssJsExtensions.open("login")` resolves the target BookSource, checks `BaseSource.hasLogin()`, and routes it to `SourceLoginActivity`. Pinned `SourceLoginActivity` selects the Login UI form when one exists, otherwise it opens `WebViewLoginFragment` at the source's `loginUrl`. Badcat currently sends every login route to `SourceLoginUiV2Activity`, which rejects non-v2 sources; ordinary legacy WebView login pages therefore fail to open.
- **Goal:** keep the existing Login UI v2 route for v2 sources; for legacy sources with no legacy form and a valid HTTP(S) `loginUrl`, reuse the existing `SourceBrowserActivity` and typed `AndroidSourceWebViewHost.openBrowser` path with source headers, stored login headers, source Cookie jar and user agent. Resolve `origin` exactly as pinned: blank origin means current source; a nonblank origin must resolve to that BookSource ID or show not-found.
- **Allowed files:** `app/src/main/java/app/badcat/client/SourceBrowserDialogHost.kt`; existing `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserApiContractTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** pure source-resolution and login-route classification tests; v2 sources still open `SourceLoginUiV2Activity`; legacy WebView sources open `SourceBrowserActivity` with source headers/cookies/UA and safe absolute login URL; no-login sources show the expected message; old non-v2 declarative login-form sources are not misrouted to WebView or V2 and remain an explicit separate limitation.
- **Exclusions:** no new login product screen, no legacy login-form UI implementation, no RSS/video/TTS UI, no changes to login session storage format.
- **Validation:** only the previously authorized restricted Rhino/WebView focused JVM workflow and registered contract tests; no CI until the complete WebView batch is reviewed.


## 2026-12-06 — WEBVIEW-CORE-018-LOGIN-ROUTE-LEGACY-WEBVIEW-001 implementation result

- **Implementation/test HEAD:** `91eaa596630df58ae0d7ce59dc3ba41bec3bd8ae`.
- **Commits:** audit preregistration `aa41c01251334923d087f0a04e82600e95be1268`; overview preregistration `14857ef53d7f0fe71602953da4072d9ceee2e073`; login route selection and legacy WebView host `2cdec504611e794f585b603a2184e2a417ddfb2a`; same-login reentry behavior `84d50a011cdfdb5f37d01512d189b906e7b98ebe`; route resolution/classification tests `1602e0993c95582277ab1e23bbbeb36e9b8af362`; bounded login header parsing `91eaa596630df58ae0d7ce59dc3ba41bec3bd8ae`.
- **Behavior implemented:** `open("login")` now resolves blank origin to the current BookSource and nonblank origin by exact source ID. Login UI v2 still opens the existing `SourceLoginUiV2Activity`. Legacy URL login with no legacy form resolves `loginUrl` safely against `baseUrl` and opens the existing `SourceBrowserActivity` through typed `AndroidSourceWebViewHost.openBrowser`, carrying source headers, stored login headers, source Cookie jar and User-Agent. The existing WebView browser writes cookies back to the source jar.
- **Explicit boundary:** old non-v2 declarative login forms are classified separately and show a clear unsupported message; they are not misrouted to V2 or treated as WebView URLs. Full legacy form-dialog UI remains a separate login UI compatibility gap, not a WebView implementation claim.
- **Regression coverage:** current-source/explicit-origin/stale-origin resolution; V2, legacy WebView, legacy form and no-login classification. Header input is bounded to 128 safe names/values and 8 KiB per value.
- **Validation:** tests are authored but not run. No CI/build/device validation started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED pending final exact-HEAD focused validation and remaining source review.


## 2026-12-06 — WEBVIEW-CORE-018 showPhoto source-session propagation preregistration

- **Task slice:** `WEBVIEW-CORE-018-SHOW-PHOTO-SOURCE-SESSION-001`; status `REGISTERED`.
- **Start HEAD:** `b484fbeea6e687e052b1bbc57b515caf6203f3a9`; fixed Legado pin remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Finding:** pinned `PhotoDialog(src, sourceOrigin)` passes `sourceOrigin` into the image loader so source-specific headers/Cookies can be applied. Badcat's `SourceBrowserDialogHost.showPhoto` currently loads the image URL in a WebView with no source headers, login headers, Cookie jar or source User-Agent; authenticated source images can fail to display.
- **Goal:** preserve the existing Badcat photo dialog, but load the source's bounded header/login-header and Cookie context, seed WebView cookies at origin root before navigation, and apply source User-Agent. Keep WebView calls on Main and source lookup on IO; destroy the WebView on dismiss.
- **Allowed files:** `app/src/main/java/app/badcat/client/SourceBrowserDialogHost.kt`; existing `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserApiContractTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** a pure request-context helper is tested for source header + login header precedence, Cookie merging and User-Agent selection; production `showPhoto` loads only after cookie seed completes, uses filtered request headers, and retains the existing dialog lifecycle.
- **Exclusions:** no image viewer redesign, no new image downloader/cache, no RSS/video/TTS product UI, no change to source Cookie persistence semantics.
- **Validation:** only the already authorized restricted Rhino/WebView focused JVM workflow; no CI until the full WebView batch is reviewed.


### Login cookie-header merge correction before validation

- Static post-edit review caught that the initial legacy-login implementation called the three-argument WebView cookie-delta helper with two arguments. Before any test/CI run, this was replaced with a dedicated source request Cookie-header merge using the existing bounded cookie-pair parser; login-header values override same-name Cookie-jar values without mutating persistent storage.
- Added a regression assertion for same-name override and preservation of unrelated cookie pairs.
- Correction commits: helper `9f782bddd080e0f86abcdb5d478ac0cd2347dc06`; test `9733080a37f6de3dd880b2cf53df81bfe8d6309a`; test import `910298ae96ab748e9bec536fcad6a5a06f016477`.
- **Current implementation/test snapshot:** `910298ae96ab748e9bec536fcad6a5a06f016477`. Tests remain unrun; no CI/build/device validation started.


## 2026-12-06 — WEBVIEW-CORE-018-SHOW-PHOTO-SOURCE-SESSION-001 implementation result

- **Implementation/test HEAD:** `c72ba695d3396b4c587700a0d924eb2385954a18`.
- **Commits:** audit preregistration `3224caf02420f3e0e5eed80d62561c1d7bc06a4e`; overview preregistration `7f44fc7a34ba9757085ffa6ea05e015f10d83eb2`; pure source photo context helper `ee73c78c46126686235f758388d317be2e4784ff`; production `showPhoto` source-session wiring `e62b69fad354a0c59f8224323eed10b78315d5fa`; request-context tests `9fa835590df6df925611a65a26e57ea3b5baaefc`; User-Agent bound `3daf6aaf88407038b4a8cafbe1f234718a814ebe`; oversized-UA regression `c72ba695d3396b4c587700a0d924eb2385954a18`.
- **Behavior implemented:** existing photo dialog now resolves the active BookSource on IO, merges source headers with stored login headers (login header wins), merges Cookie-jar pairs with the effective Cookie header without persisting the temporary merge, applies a bounded source User-Agent, seeds CookieManager at origin root before loading the image with filtered request headers, and tears down WebView on dismiss. If source metadata cannot be resolved, the public-image fallback has no source Cookie/header context.
- **Regression coverage:** source/login header precedence; Cookie pair merge by name; User-Agent selection/default and oversized-value fallback. The test is in the existing authorized `SourceBrowserApiContractTest`.
- **Validation:** tests are authored but not run. No CI/build/device validation started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED pending final exact-HEAD focused validation and remaining source review.


### Metadata lookup lifecycle correction before validation

- Static review found that the new login/photo metadata lookup used `BadcatReadingEngineFactory.create().sources()`, which unnecessarily constructed and registered a complete Rhino runtime only to read the source catalog. Replaced both lookups with `FileBookSourceCatalog.all()` on IO, preventing a runtime-registration/resource leak on repeated login/photo opens.
- Correction commit: `1c5cc4b503e005caab0ccffc7cdda5323c46dec7`.
- **Current source snapshot:** `1c5cc4b503e005caab0ccffc7cdda5323c46dec7`. Tests remain unrun; no CI/build/device validation started.


## 2026-12-06 — WEBVIEW-CORE-018 connectAwait timeout ABI correction preregistration

- **Task slice:** `WEBVIEW-CORE-018-CONNECT-AWAIT-TIMEOUT-INT-001`; status `REGISTERED`.
- **Start HEAD:** `c2d13701d578c2eadfdea98ef470ae0dcefeab37`; fixed Legado pin remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Finding:** pinned `WebJsExtensions.request("connectAwait")` parses the timeout with `toIntOrNull()` before calling `connect`. Badcat currently parses this argument with `toLongOrNull()`, allowing values outside the pinned Int range and changing fallback/default behavior.
- **Goal:** parse the timeout using the pinned Int range, then widen to Long only at the internal transport boundary.
- **Allowed files:** existing `app/src/main/java/app/badcat/client/runtime/SourceBrowserJavascriptBridge.kt`; existing `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserJavascriptBridgeTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** valid Int timeout reaches the transport unchanged; a value outside Int range is treated as absent exactly as upstream; no other async dispatch behavior changes.
- **Validation:** only the previously authorized restricted Rhino/WebView focused JVM workflow. No CI until the full WebView batch review is complete.


## 2026-12-06 — WEBVIEW-CORE-018-CONNECT-AWAIT-TIMEOUT-INT-001 implementation result

- **Implementation/test HEAD:** `12085d5ba03bd4c79db4d19936d4f6b5420bf50e`.
- **Commits:** audit preregistration `bbfa4418faa4115a34cb468c6cc4f6314acec66b`; overview preregistration `1be673a5523b389380c0aaa07b1a96c7c92742b9`; Int-range parser correction `3784477624bad6b975481052afd7ed0f4aa8edc2`; regression test `12085d5ba03bd4c79db4d19936d4f6b5420bf50e`.
- **Behavior implemented:** `connectAwait` now uses `toIntOrNull()` to match pinned Legado before widening the value to the internal Long timeout representation. Values outside Int range now become absent/default instead of being accepted as larger timeouts.
- **Regression coverage:** a valid 1234 ms timeout reaches transport as 1234L; 2147483648 is passed as null.
- **Validation:** test authored but not run. No CI/build/device validation started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED pending final exact-HEAD focused validation.


## 2026-12-06 — WEBVIEW-CORE-018 setRedirectUrl return-value compatibility preregistration

- **Task slice:** `WEBVIEW-CORE-018-SET-REDIRECT-URL-RETURN-001`; status `REGISTERED`.
- **Start HEAD:** `5eb750b4456dcd7ca3d370b7a4135efb2437ec1e`; fixed Legado pin remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Finding:** pinned `RssJsExtensions.setRedirectUrl(url)` returns the resolved `URL?`; Badcat's injected JavaScript Proxy currently groups `setRedirectUrl` with chainable `setContent`/`setBaseUrl` and always returns the `javaApi` proxy, discarding the URL result.
- **Goal:** retain chainable `javaApi` results for `setContent` and `setBaseUrl`, but return the actual serialized URL result for `setRedirectUrl`.
- **Allowed files:** existing `app/src/main/java/app/badcat/client/runtime/SourceBrowserJavascriptBridge.kt`; existing `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserJavascriptBridgeTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** injected Proxy keeps setContent/setBaseUrl chaining and no longer overrides setRedirectUrl's host return value; contract test asserts the separate branches.
- **Validation:** only the previously authorized restricted Rhino/WebView focused JVM workflow. No CI until the full WebView batch review is complete.


## 2026-12-06 — WEBVIEW-CORE-018-SET-REDIRECT-URL-RETURN-001 implementation result

- **Implementation/test HEAD:** `17a9635d4d8442f24b6c5dedadf0c92fd4a648db`.
- **Commits:** audit preregistration `c209dc29f108733af94fcd29594dbcf715ca14b0`; overview preregistration `57dd8312a709a161fca92207eb90f993eeed4d3d`; Proxy correction `c37d2157c55e74014303991a729ff865dc8b9e2c`; contract test `17a9635d4d8442f24b6c5dedadf0c92fd4a648db`.
- **Behavior implemented:** only `setContent` and `setBaseUrl` remain chainable through the injected `javaApi` Proxy. `setRedirectUrl` now falls through to the native Java bridge method and returns the serialized resolved URL value instead of the proxy object.
- **Regression coverage:** injected script assertions verify the chainable pair and that `setRedirectUrl` is no longer in that branch.
- **Validation:** test authored but not run. No CI/build/device validation started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED pending final exact-HEAD focused validation.


## 2026-12-06 — WEBVIEW-CORE-018 basic JS page-start lifecycle preregistration

- **Task slice:** `WEBVIEW-CORE-018-BASIC-JS-PAGE-START-001`; status `REGISTERED`.
- **Start HEAD:** `b1029a1e99b53b7e2391becc2fafb15275516f84`; fixed Legado pin remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Finding:** pinned `BottomWebViewDialog.CustomWebViewClient.onPageStarted` evaluates `basicJs` on every page navigation. Badcat currently injects the full Java/source/cache/basic proxy only through the intercepted GET main-document preload and has no `onPageStarted` basic-script injection. POST/data navigations therefore miss the upstream `window.close` and `screen.orientation.lock/unlock` helpers.
- **Goal:** add an idempotent basic-only script that captures the randomized native basic interface and evaluate it on each page start while the bridge is active. Keep the existing full preload injection unchanged.
- **Allowed files:** existing `app/src/main/java/app/badcat/client/runtime/SourceBrowserJavascriptBridge.kt`; existing `app/src/main/java/app/badcat/client/SourceBrowserDialogHost.kt`; existing `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserJavascriptBridgeTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** page-start callback injects the basic script for GET/POST/data navigation; script exposes orientation lock/unlock and window.close using the randomized native basic interface; full GET preload remains unchanged and can safely reinitialize the same helpers.
- **Validation:** only the previously authorized restricted Rhino/WebView focused JVM workflow. No CI until the full WebView batch review is complete.


## 2026-12-06 — WEBVIEW-CORE-018-BASIC-JS-PAGE-START-001 implementation result

- **Implementation/test HEAD:** `c44d9e46ec7e8e25c678fb032a9ec3234f96e8d7`.
- **Commits:** audit preregistration `f9ca54f8ffe7f1ada7fe78552c5a7d5e69c0bdfb`; overview preregistration `5c7a5136a1822fd257b68f7bda33da4f75239eef`; basic script helper `713fcf34effe77292500f3140e7bcd78e70f8133`; WebView `onPageStarted` injection `8397b96bf526dee5e6b04500e019debfee192836`; regression test `c44d9e46ec7e8e25c678fb032a9ec3234f96e8d7`.
- **Behavior implemented:** a basic-only script captures the randomized native basic interface and exposes `screen.orientation.lock/unlock` and `window.close`. The browser host evaluates it on every page start while the bridge remains active, matching pinned `basicJs` lifecycle for GET, POST and data navigations. The existing full GET preload and Promise bridge remain unchanged.
- **Regression coverage:** generated script references the randomized basic name and both orientation and close callbacks.
- **Validation:** test authored but not run. No CI/build/device validation started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED pending final exact-HEAD focused validation.


## 2026-12-06 — WEBVIEW-CORE-018 source WebView session-cookie reset preregistration

- **Task slice:** `WEBVIEW-CORE-018-SESSION-COOKIE-RESET-001`; status `REGISTERED`.
- **Start HEAD:** `8babdaefedf59bea460c80ef6468b4add5592a86`; fixed Legado pin remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Finding:** pinned `CookieStore.setWebCookie` and `CookieManager.setWebCookie` call `CookieManager.removeSessionCookies(null)` before seeding the source's stored Cookie header at origin root. Badcat currently seeds only when the header is nonblank and does not clear old WebView session cookies. The WebView CookieJar also reads the current process CookieManager, so stale session cookies can be sent into a new source WebView session when the new source has no matching stored cookie.
- **Goal:** add an ordered clear-session-then-seed helper and use it only at new source WebView session boundaries: background extraction WebView, interactive browser dialog initial navigation, and standalone SourceBrowserActivity initial navigation. Clearing must happen even when the new source Cookie header is empty.
- **Preserve active photo behavior:** do not clear the process CookieManager when `showPhoto` opens inside an existing source session; it must retain that active session's cookies. This task does not introduce per-source CookieManager partitioning.
- **Allowed files:** `app/src/main/java/app/badcat/client/runtime/SourceWebViewCookieHeader.kt`; `app/src/main/java/app/badcat/client/runtime/AndroidSourceWebViewHost.kt`; `app/src/main/java/app/badcat/client/SourceBrowserDialogHost.kt`; `app/src/main/java/app/badcat/client/SourceBrowserActivity.kt`; existing `app/src/test/kotlin/app/badcat/client/runtime/SourceWebViewCookieHeaderTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** clear completes before any cookie seed or WebView navigation; blank Cookie header still clears old session cookies; nonblank header seeds after clear; failures preserve existing fail-closed/fallback policy; photo preview does not clear; fake-port tests prove operation order.
- **Validation:** only the previously authorized restricted Rhino/WebView focused JVM workflow. No CI until the full WebView batch review is complete.


## 2026-12-06 — WEBVIEW-CORE-018-SESSION-COOKIE-RESET-001 implementation result

- **Implementation/test HEAD:** `b3348229a440e0c976fd12d2154d49f8adf6b5f6`.
- **Commits:** ordered cookie-session helper `18b3aeeb4cbbc753a0d10afa41be5d16cdd384bf`; background extraction integration `753239cb96f9e7eb413992960ba5de7047fcdac5`; interactive dialog initial-load integration `355da65a58692edf90bff1f9ab2aa9cd8b94de18`; standalone browser Activity integration `34f0763d8ee2f5ecf56e26b25574dad8588bfd5f`; fake-port order/failure tests `b3348229a440e0c976fd12d2154d49f8adf6b5f6`.
- **Behavior implemented:** new extraction, bottom-sheet browser, and standalone browser sessions now await `CookieManager.removeSessionCookies` before seeding the current source Cookie header. Clearing also occurs when the source Cookie header is empty. The helper flushes CookieManager before navigation; cookie seeding failures retain each host's existing fail-closed/fallback behavior.
- **Photo preview intentionally excluded:** `showPhoto` does not clear cookies because it opens within the active source WebView session and must preserve that session.
- **Regression coverage:** fake cookie-session port verifies clear → seed → navigate ordering, clear → navigate for blank Cookie, and no navigation after seed failure.
- **Validation:** tests authored but not run. No CI/build/device validation started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED pending final exact-HEAD focused validation.


### Cookie-session ordering coverage extension

- Extended the fake-port tests to prove that an asynchronous clear callback must complete before seeding/navigation, and that a synchronous clear failure prevents both seeding and navigation.
- Test commit/current code-test snapshot: `6d27bf497c4a0975985d9b1e4be4398070a92bb6`. Tests remain unrun; no CI started.


## 2026-12-06 — WEBVIEW-CORE-018 AnalyzeRule facade return compatibility preregistration

- **Task slice:** `WEBVIEW-CORE-018-ANALYZERULE-FACADE-RETURN-001`; status `REGISTERED`.
- **Start HEAD:** `7b7043d25f0715d9cdc9d530601cb35b8111d1b9`; fixed Legado pin remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Finding:** pinned `RssJsExtensions.setContent` and `setBaseUrl` return the live `AnalyzeRule` facade, which exposes `getString`, `getStringList`, `getElement`, `getElements`, and further URL/content mutators. Badcat's typed `SourceBrowserDialogBridge` already returns `RhinoSourceAnalyzeRuleFacade`, but `SourceBrowserJavaJavascriptInterface` currently discards that object and returns a String; the injected Proxy substitutes `javaApi`, which does not expose the full AnalyzeRule facade methods.
- **Goal:** return the typed `RhinoSourceAnalyzeRuleFacade` from the native JavaScript interface for `setContent` and `setBaseUrl`, and let the Proxy return the native facade object. Preserve `setRedirectUrl` as a URL-string result.
- **Allowed files:** existing `app/src/main/java/app/badcat/client/runtime/SourceBrowserJavascriptBridge.kt`; existing `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserJavascriptBridgeTest.kt`; existing `app/src/test/kotlin/app/badcat/client/runtime/RhinoSafeSourceJavaExtensionsCompatTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** native setContent/setBaseUrl return the facade object; injected Proxy returns that object rather than javaApi; facade exposes content, selector string/list, element/list, and chaining methods; tests cover the facade methods and generated Proxy behavior; setRedirectUrl still returns its resolved URL value.
- **Validation:** only the previously authorized restricted Rhino/WebView focused JVM workflow. No CI until the full WebView batch review is complete.


## 2026-12-06 — WEBVIEW-CORE-018-ANALYZERULE-FACADE-RETURN-001 implementation result

- **Implementation/test snapshot:** `0d8e742d674fb821a4b22cda7bcd4deaf75f3f2e`.
- **Commits:** overview preregistration `d387284e82d063fbf496861f03b7dfa2c1aec610`; native bridge and injected Proxy correction `421edc1273f09bedc9ce2a2fe3fc296c4130e4f2`; generated-script/bridge contract test `6353534468e7fc8c1c1d7e0a8733bef44a3b1eee`; facade selector/list/element/chaining regression `0d8e742d674fb821a4b22cda7bcd4deaf75f3f2e`.
- **Behavior implemented:** native `setContent` and `setBaseUrl` now return the source-scoped `RhinoSourceAnalyzeRuleFacade` instead of discarding it and returning the input string/base URL. The injected `javaApi` Proxy returns that facade object directly; `setRedirectUrl` remains a URL-string result. The facade exposes content, selector string/list, element/list and chaining mutators.
- **Regression coverage authored:** Proxy return behavior; facade content and selector methods; URL extraction; element/list methods; identity-preserving `setBaseUrl` and `setContent` chaining.
- **Validation:** tests authored but not run. No CI/build/device validation started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED pending the full WebView batch review and exact-HEAD restricted validation.


### WEBVIEW-CORE-018-ANALYZERULE-FACADE-RETURN-001 scope amendment

- The existing `SourceBrowserApiAbiTest.kt` contains a historical assertion/comment that the WebView Java bridge returns only primitives/Strings and therefore encodes the previous workaround (return input String + Proxy returns `javaApi`). Chromium's Java Bridge contract explicitly supports Java objects returned from Java methods as JavaScript proxy objects, so the upstream live AnalyzeRule facade can be returned safely when its exposed methods are explicitly annotated.
- **Additional allowed file:** `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserApiAbiTest.kt`.
- **Additional acceptance:** update the ABI contract to assert that `setContent` and `setBaseUrl` return the annotated `RhinoSourceAnalyzeRuleFacade`, while `setRedirectUrl` remains `String`; retain exact method arity and all other Java bridge return contracts.
- No production scope expansion; no new interface methods or unrestricted object exposure.


### AnalyzeRule facade ABI guard correction

- Updated the existing `SourceBrowserApiAbiTest` to assert Java Bridge object returns for `setContent` and `setBaseUrl`, and that the returned facade exposes only its explicitly annotated selector/content methods. `setRedirectUrl` remains a String return. The injected Proxy assertion now verifies direct facade return instead of the obsolete `javaApi` substitution.
- Test commit/current code-test snapshot: `014a02f7559cd2f6fef19b50b94980d27e9c8609`.
- Tests remain unrun; no CI/build/device validation started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


- Extended the ABI regression to assert both generated `setContent(String)` and `setContent(String, String)` overloads return `RhinoSourceAnalyzeRuleFacade`. Latest ABI test snapshot: `b5abbf06127e23abaedacabdb4e3fc1e0e4fe60a`; tests remain unrun.


### WEBVIEW-CORE-018-ANALYZERULE-FACADE-RETURN-001 returned-object safety amendment

- **Finding:** the returned `RhinoSourceAnalyzeRuleFacade` methods are annotated, but its current `getElement/getElements` results are raw `LegadoSourceElement/LegadoSourceElementList` objects whose methods are not annotated for Android's Java Bridge. Those returned objects therefore do not expose the upstream selector API to page JavaScript. In addition, a retained facade reference currently has no dialog-active guard after the WebView closes.
- **Goal:** return only Badcat-owned, explicitly annotated, source-scoped JavaScript facade objects for element/list results; preserve the upstream selector method surface and chain operations. Carry the dialog's active guard into the returned AnalyzeRule facade and nested element/list wrappers so every call fails after teardown.
- **Additional allowed production file:** `app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt`.
- **Existing allowed files used:** `SourceBrowserJavascriptBridge.kt`, `SourceBrowserApiAbiTest.kt`, `RhinoSafeSourceJavaExtensionsCompatTest.kt`, `SourceBrowserJavascriptBridgeTest.kt`, this audit and the Runtime overview.
- **Acceptance:** returned facade exposes annotated content/string/list/element/list/chain methods; element and list wrappers expose only annotated safe methods and return wrapped objects for selection/navigation; retained facade/element/list references reject calls after bridge deactivation; no raw Android/Activity/WebView/JS scope is exposed.
- No new UI, external dependencies, or broader validation categories. Tests remain within the existing authorized focused workflow.


### AnalyzeRule nested JavaScript facade implementation result

- **Implementation/test snapshot:** `b9d6dbb192bbeb18f9ac87d93ac99dd58223b091`.
- **Commits:** annotated source-scoped element/list wrappers and active guard on the AnalyzeRule facade `58590242aceb67d033a13b73912fe7f7beb675f5`; attach the dialog active guard at the native WebView return boundary `2f412fd526116f95b5a37846cc1b5a4e46f1d7c4`; nested wrapper and teardown regression tests `29e330e6fce34358678acb2aee23038b631b6664`; ABI reflection coverage for returned wrapper classes `b9d6dbb192bbeb18f9ac87d93ac99dd58223b091`.
- **Behavior implemented:** `getElement/getElements` now return Badcat-owned wrapper objects whose safe text/HTML/attribute/selection/navigation/list methods are explicitly annotated for the Android Java Bridge. Nested selections and arrays remain wrapped. The AnalyzeRule facade and all nested element/list objects carry the dialog's active guard, so retained references reject calls after teardown.
- **Regression coverage authored:** wrapper selection/list navigation and arrays; annotation-only exposed surface; closed-session rejection for facade, element and list references.
- **Validation:** tests authored but not run. No CI/build/device validation started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


### WEBVIEW-CORE-018 JavaScript string-list return adaptation

- **Finding:** both the native `java.getStringList` bridge and the returned AnalyzeRule facade currently return `List<String>` directly. Chromium's Java Bridge exposes custom Java return objects as wrappers whose callable methods must be annotated; Java `List` methods are not annotated, so the WebView page does not receive a normal JavaScript array.
- **Goal:** serialize string lists as JSON strings at the native boundary and have the injected JavaScript Proxy decode them into native JavaScript arrays for both `java.getStringList` and `AnalyzeRule.getStringList`. Preserve null/empty semantics and avoid returning raw Java collection objects.
- **Allowed files:** existing `SourceBrowserJavascriptBridge.kt`, `RhinoSafeSourceJavaExtensions.kt`, `SourceBrowserApiAbiTest.kt`, `SourceBrowserJavascriptBridgeTest.kt`, `RhinoSafeSourceJavaExtensionsCompatTest.kt`, this audit and the Runtime overview.
- **Acceptance:** Java-visible getStringList methods return JSON String; Proxy exposes native arrays for direct and AnalyzeRule-facade calls; null remains null and empty remains an empty array; exact ABI and generated-script tests cover both paths.
- No external dependencies or validation-category expansion. Existing Gson dependency is used.


### JavaScript string-list array adaptation implementation result

- **Implementation/test snapshot:** `87e1187e6cc3128a5937045b15d70508bad34c0e`.
- **Commits:** native `java.getStringList` JSON boundary and JS Proxy decoding `0a31a9424c576a57222afa03fbfb086abdb3a607`; AnalyzeRule facade JSON boundary `52f01c7cdf45bd80a80dc3c40f21d9d1bd22697f`; ABI return-type assertions `5edb99e1168f69e20ca85faf23d2dabda1b44584`; facade JSON regression `c49be2f5d10bd7cd09f8705832515e5d3d75305c`; Proxy decoding regression `90407414751afabab5739acbd2dd278efcfebfb3`; duplicate assertion cleanup `87e1187e6cc3128a5937045b15d70508bad34c0e`.
- **Behavior implemented:** both direct `java.getStringList` and the returned AnalyzeRule facade serialize their list result as JSON at the Java boundary. The injected JavaScript Proxy decodes it into a native JS array; JSON `null` remains null and empty lists decode to `[]`. Internal typed host contracts continue to use Kotlin lists.
- **Validation:** tests authored but not run. No CI/build/device validation started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


- **Returned-array ABI correction:** Chromium Android Java Bridge does not invoke Java methods returning Java arrays (the JS result is `undefined`). The wrapper `toArray()` methods therefore must not return Java arrays directly. They will return bounded JSON index lists as Strings; the injected element/list Proxy maps those indices through the annotated `get(index)` method and exposes a real native JavaScript array of wrapped elements.
- **Acceptance amendment:** no annotated bridge method returns a Java array; JavaScript `.toArray()` remains a native JS array and nested objects stay wrapped/guarded. Existing allowlist unchanged.


### Element/list JavaScript array adapter implementation

- **Implementation/test HEAD:** `4c3e4f7aa5f89154b83404e18e0b491de34f9c86`.
- **Commits:** native element/list index serialization `11bf662cd5db3434b79d092d6980dd57f1e63ae9`; injected JavaScript adapters `88d1df072aca1fa1f7f77bdafc1d25ca81ade7f3`; generated-script contract coverage `4c3e4f7aa5f89154b83404e18e0b491de34f9c86`.
- **Behavior implemented:** AnalyzeRule facade calls now wrap returned element and element-list objects in JavaScript Proxies. Their `toArray()` methods parse the native JSON index list and retrieve each item through the explicitly annotated, lifecycle-guarded `get(index)` method. Nested element/list results are recursively wrapped; list iteration yields wrapped elements. No Java arrays or raw parser objects cross the Android Java Bridge.
- **Regression coverage authored:** generated-script assertions cover index decoding, array reconstruction, nested facade element/list wrapping and iterator adaptation.
- **Validation:** tests authored but not run. No CI/build/device validation started. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018 pinned source-object API parity review

- **Reviewed implementation HEAD:** `64018a1941ec6d6779491e5074116147ed20bdb7`; fixed upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Compared the pinned `BaseSource` annotated JavaScript methods with `SourceBrowserSourceJavascriptInterface`: login, login-header/info reads, login-info write/removal, source variable read/write, source key-value put/get, cookie reads and confirmed URL opening are present. `putLoginHeader` and `removeLoginHeader` are deliberately not added to the WebView JS surface because the pinned BaseSource declarations do not annotate them with `@JavascriptInterface`; the runtime's internal source session still supports these operations.
- Compared pinned `RssJsExtensions` annotated methods with `SourceBrowserJavaJavascriptInterface`: `put/get`, `searchBook`, `addBook`, `showPhoto`, `open`, AnalyzeRule `setContent/setBaseUrl/setRedirectUrl`, and the annotated `getString(rule, unescape)` overload are represented. Non-annotated RssJsExtensions selector overloads are supplied by the returned typed AnalyzeRule facade instead of being exposed as raw Java collections.
- **Result:** no missing annotated BaseSource/RssJsExtensions method was found in this focused source-object parity pass. This is source inspection only, not runtime verification; no test/CI run was started. Do not infer that unannotated upstream methods are WebView JS APIs.
- **Remaining WebView review:** continue auditing WebJsExtensions inherited synchronous helper ABI, request argument/return semantics, navigation injection and teardown. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — WEBVIEW-CORE-018-SYNC-JAVA-ABI-002 implementation result

- **Code/test HEAD:** `1395e6b2de7d8669e21af62602c18b6f82f45d69`; fixed upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Confirmed inherited annotated surface:** `WebJsExtensions` extends `RssJsExtensions`, which extends `JsExtensions`. The pinned Rss class annotates `put/get`, `searchBook`, `addBook`, `showPhoto`, `open`, `setContent`, `setBaseUrl`, `setRedirectUrl`, and `getString(rule, unescape)`. Although the three-argument `getStringList(rule, content, isUrl)` and `getString(rule, content, isUrl)` helpers in RssJsExtensions are not annotated there, WebJsExtensions explicitly overrides the JavaScript surface by declaring both methods with `@JavascriptInterface`. The pinned JsExtensions annotations supply the inherited HTTP, file/archive, encoding, Cookie, UI-config, URL and utility methods.
- **Initial correction superseded:** the earlier removal of `@JavascriptInterface` from the three-argument selector overloads was based on reading RssJsExtensions without its WebJsExtensions override. The fixed upstream WebJsExtensions does annotate both overloads; Badcat must expose them alongside the two-argument `getString(rule, unescape)` method.
- **Regression coverage correction:** the exact ABI map must include `getStringList(3)` and both `getString(2)` / `getString(3)` overloads. The subsequent correction restores the missing annotations and tests null/empty list rule semantics.
- **Commits:** preregistration `88b2ed2cad42f362655755715c1c87b32027d2a9`; production annotation correction `cccfd615f25613d50ad98a59bdc55382cba61a62`; ABI test correction `036d06e544ca751c1e4da5089577b1d109a1b8ea`; test import fix `1395e6b2de7d8669e21af62602c18b6f82f45d69`.
- **Validation:** source comparison and code/test re-read only. Tests/build/CI not run. The exact annotated API test remains pending. This correction narrows the WebView JS surface to the pinned upstream contract; it does not remove the typed AnalyzeRule facade's selector/list capabilities.
- **Remaining ABI questions:** nullable return metadata/values for `ajax` and `timeFormatUTC`, and null-rule coercion in helper adapters require a full caller/transport comparison before changes. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### WEBVIEW-CORE-018-SYNC-JAVA-ABI-002 nullable-value and rule-input correction amendment

- **Finding:** the pinned WebJsExtensions.ajax returns String?; inherited JsExtensions.ajax returns the nullable StrResponse.body on success and a stack-trace String on failure. Badcat's bridge and transport callback types currently force non-null String, so a successful response with a null body cannot retain upstream semantics. The pinned timeFormatUTC declaration is also String? (its current formatter implementation normally produces a value).
- **Finding:** pinned AnalyzeRule.getStringList(rule: String?, ...) returns null for null or empty rules. The returned Badcat AnalyzeRule facade currently converts null to an empty String, then serializes the result, potentially changing null into an empty JSON array.
- **Goal:** preserve nullable ajax return values end-to-end through the synchronous WebView bridge and Rhino host callback; mirror nullable timeFormatUTC Kotlin contracts; return JSON null from the AnalyzeRule facade for null/empty list rules while preserving [] for a valid rule with no matches.
- **Additional allowed files:** existing app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt; existing app/src/main/java/app/badcat/client/runtime/SourceBrowserJavascriptBridge.kt; existing app/src/test/kotlin/app/badcat/client/runtime/RhinoSafeSourceJavaExtensionsCompatTest.kt; existing app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserJavascriptBridgeTest.kt; existing app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserApiAbiTest.kt; this audit; docs/required/03-LEGADO-RUNTIME-OVERVIEW.md.
- **Acceptance:** a nullable HTTP response body can reach JavaScript as null; request failures still resolve to upstream stack-trace text rather than being converted to null; timeFormatUTC Kotlin signatures are nullable; null/empty selector rule serializes as JSON null and a valid no-match selector serializes as []; no raw Java collection crosses the bridge.
- **Validation:** source and caller review first; no CI/build/device run until the full WebView batch review is complete.

### WEBVIEW-CORE-018-SYNC-JAVA-ABI-002 nullable-value correction implementation result

- **Implementation/test snapshot:** b596585987294228712a33fb20f4e0ade98522b2; code commits: 8fe920ebc8f93f1ddd615fdc6fd5bd32ef5619d9 (nullable bridge contracts), a2f05024f11b72b05f28f9f6b79f592c6ddd707c (nullable Rhino ajax callbacks and AnalyzeRule list semantics), f2d16d457a7a843b2bbc2100be41bd89a1901fa4 (nullable async result cache), and test commits e1bf6c330845ef6fdb01b2d3fddc416731d5043e / b596585987294228712a33fb20f4e0ade98522b2.
- **Implemented:** ajax is nullable from RhinoSafeSourceJavaExtensions through SourceBrowserDialogBridge and the annotated synchronous JavaScript interface. The synchronous java.ajax bridge preserves nullable String? results. The async ajaxAwait dispatcher applies the pinned .toString() conversion, so a null body becomes the literal string "null" before it is placed in the non-null result cache. Request exceptions remain stack-trace text. timeFormatUTC Kotlin declarations now mirror the pinned nullable return type. AnalyzeRule facade getStringList returns JSON null for null/empty rules and [] for a valid no-match rule.
- **Regression coverage authored:** nullable ajax success body and error-text behavior; nullable synchronous ajax bridge results; ajaxAwait null-to-"null" coercion; null/empty selector rule versus valid no-match list.
- **Important remaining transport limitation:** current production SourceHttpResponse.body is non-nullable, and BadcatReadingEngineFactory's sourceAjax adapter returns that non-null body. The ABI/host path can preserve null supplied by a transport, but the production HTTP response model currently normalizes absent bodies before this bridge. Do not claim complete upstream null-body parity until that response-model boundary is reviewed and addressed or proven behaviorally equivalent.
- **Validation:** source and caller review plus code/test re-read only. Tests/build/CI/device validation not run. Overall WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### WebJsExtensions selector overload audit correction

- **Pinned source verified at exact SHA:** WebJsExtensions.kt lines 209–215 explicitly annotate both getStringList(rule, mContent, isUrl) and getString(ruleStr, mContent, isUrl). The prior ABI review incorrectly stopped at RssJsExtensions and missed these subclass declarations.
- **Code correction:** restored @JavascriptInterface to both three-argument methods. The bridge now preserves upstream null for null/empty getStringList rule inputs instead of coercing them to an empty selector/list. Valid selectors with no matches remain an empty list.
- **Tests authored:** ABI expectations now include getStringList arity 3 and getString arities 2 and 3; selector-list tests distinguish null rules from valid no-match rules.
- **Current implementation/test snapshot:** 9417e95895371325448c70438c43e2715ac6cf79. Tests/build/CI not run. This correction supersedes the earlier removal recorded above; overall WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### WEBVIEW-CORE-018 — nullable ABI and page-to-Rhino execution boundary correction

- **Implementation:** propagated nullable ajax bodies through the synchronous Java bridge and asynchronous dispatch/cache path. The in-memory cache already treats a null value as removal; the Promise callback therefore receives JavaScript null without stringifying it. The transport failure path remains stack-trace text, matching pinned upstream behavior.
- **Implementation:** aligned timeFormatUTC Kotlin return contracts with pinned nullable String?; preserved the existing JS string projection for timestamp-string inputs.
- **Implementation:** corrected AnalyzeRule facade getStringList so null/empty rule inputs serialize as JSON null, while valid no-match rules serialize as []. getString retains upstream empty-string behavior for null/empty rules.
- **Security correction:** removed the non-upstream window.run(code) Promise entry point and its dispatch("run") handler. Previously it passed page-controlled code to RhinoScriptEngine.evalSuspend(code, runScope), exposing the persistent source Rhino scope to WebView page code. Removed the unused evaluator callback from the browser-host open contract and deleted the now-unreferenced createWebViewRunScope factory. Normal source-script evaluation remains inside the source runtime's controlled evaluation path.
- **ABI correction reaffirmed:** removed @JavascriptInterface from the unannotated three-argument getStringList and getString overloads; only the pinned two-argument getString(rule, unescape) stays on the native WebView interface. The typed AnalyzeRule facade retains its selector methods.
- **Regression tests authored:** nullable ajax success/failure semantics, nullable sync and async bridge dispatch, null/empty/no-match AnalyzeRule list behavior, absence of window.run, rejection of the removed run dispatch route, and exact annotated selector arities.
- **Commits in this review batch:** nullable bridge 8fe920ebc8f93f1ddd615fdc6fd5bd32ef5619d9; nullable helper/facade a2f05024f11b72b05f28f9f6b79f592c6ddd707c; nullable tests e1bf6c330845ef6fdb01b2d3fddc416731d5043e, 0d956a644c57c3ae97eda79b96d48c1ecdff49c2; WebView execution removal b596585987294228712a33fb20f4e0ade98522b2; selector annotation and host-boundary corrections e152370fc7cece1f1ab0b82c26b30179d37ce457, 24c9b89e1d2c795b93c6b7082aecd467871da2b8, c8c1700acef9aafd37b397cb1149f6c01b805a6d, 6c1916467692882679ef15e757c0d9e07bb3305b; obsolete scope cleanup and regression assertion 951e48b37eacf7ac75dc8b780c8347ef927eccaa, 3667b618c0bb494cc41a62b03ad82de3b852006a.
- **Validation:** source/call-chain review and post-edit file re-read only. No tests, CI, build or device validation run. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.
- **Next review:** finish complete inherited JsExtensions annotated API comparison, request/HTTP header/default/timeout/error semantics, WebView injection timing/navigation and teardown review. Only after the entire review batch is complete may the three verification categories in 00-MASTER-WORKFLOW.md run: contract tests, fixed Rhino dependency identity check, and restricted Rhino host tests.

## WEBVIEW-CORE-018-REQUEST-DISPATCH-001 preregistration

- **Status:** REGISTERED. **Start HEAD:** aac5a5843b2a0de22df101449d2f6825a5275a85. Fixed upstream remains LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- **Goal:** compare pinned WebJsExtensions.request and JS_INJECTION dispatch semantics against RhinoSourceBrowserDialogBridge.dispatch and the native request/result cache path. Cover every supported operation name, positional argument coercion, missing/null handling, return stringification, header JSON parsing/fallback, error propagation, cancellation and source-scope isolation.
- **Confirmed initial differences:** pinned request includes the run operation (AnalyzeRule.evalJS in its current source scope); ajaxAwait applies nullable result .toString(); invalid timeout text is coerced to null by toLongOrNull rather than rejected; getStringAwait accepts null/empty rule and returns the AnalyzeRule empty-string result. Header parsing in upstream WebJsExtensions uses Gson parse-or-empty-map behavior; local dispatch currently rejects malformed/non-object/non-string JSON.
- **Allowed files:** app/src/main/java/app/badcat/client/runtime/SourceBrowserJavascriptBridge.kt; app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt; app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt only if required for exact header/selector semantics; app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserJavascriptBridgeTest.kt; app/src/test/kotlin/app/badcat/client/runtime/RhinoSourceScriptRuntimeTest.kt; app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserApiAbiTest.kt; this audit; docs/required/03-LEGADO-RUNTIME-OVERVIEW.md.
- **Acceptance:** all pinned request operation names are either implemented with the same scoped semantics or explicitly blocked by a documented host dependency; run executes only inside the active source's restricted Rhino scope and never exposes a Rhino engine/scope object; ajaxAwait preserves upstream null-to-"null" coercion; invalid optional timeout strings fall back to null; getStringAwait null rule returns ""; HTTP headers use upstream parse-or-empty behavior; failures reject with equivalent messages/causes; dialog teardown/cancellation prevents later evaluation.
- **Validation:** source/caller review and focused tests first. No CI/build/device validation until the complete WebView batch review is finished. Overall WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### Selector ABI source correction — supersedes the removal claim above

- The exact pinned WebJsExtensions.kt at SHA 330e606c4d57e08adc056ff8ab7a4132c784da9 explicitly annotates getStringList(rule, mContent, isUrl) at lines 209–212 and getString(ruleStr, mContent, isUrl) at lines 213–216. These are subclass declarations and therefore part of the WebView Java API, even though the similarly named helpers in RssJsExtensions are not annotated.
- The prior statement in this audit that the three-argument selector methods were unannotated was incorrect because it did not account for the overriding subclass declarations. The temporary removal was reversed.
- Current code restores @JavascriptInterface on both three-argument methods; the exact ABI map includes getStringList arity 3 and getString arities 2 and 3. The typed facade remains separately available.
- This correction supersedes the selector-removal claims in the previous review entry. Tests are authored but remain unrun.

### WEBVIEW-CORE-018-REQUEST-DISPATCH-001 implementation review result — supersedes prior run/async-null statements

- **Pinned request parity:** restored the page-level window.run(code) wrapper while keeping nativeJava.request hidden behind the injected closure. The run operation is executed through RhinoScriptEngine.compile(code).eval(runScope, requestCoroutineContext), not evalSuspend(code, rawScope).
- **Source-scope boundary:** run receives a fresh ScriptBindings child chained to the active source scope and its shared-global handle. It exposes only the existing source-safe java/source/cache/cookie facades. Book/chapter JSON snapshots, when provided, are parsed into Rhino-native objects after size, depth and node-count checks; raw Android/Java context and the Rhino scope itself are never returned to page JavaScript.
- **Argument/result semantics:** ajaxAwait now parses optional timeout with toLongOrNull and stringifies its nullable result exactly as pinned upstream (.toString(), including null -> "null"). getStringAwait preserves null/empty rule -> empty string. The request bridge consumes only the first six positional values, matching upstream's six-slot projection while retaining host size/ID guards.
- **HTTP header semantics:** malformed header JSON falls back to an empty map as pinned Gson parse-or-empty behavior does; required missing header still rejects. Existing header size/count limits remain.
- **Error/lifecycle semantics:** missing argument messages now match the pinned request messages; unknown function and empty error fallback match upstream; dialog scope cancellation still cancels in-flight work and closed bridges reject new requests.
- **Regression coverage authored:** actual source-scope run callback, JSON book/chapter context conversion, window.run injection, ajaxAwait invalid-timeout fallback and null stringification, getStringAwait null rule, malformed-header fallback, and exact annotated API equality.
- **Remaining compatibility boundary:** the current SourceScriptRuntime caller supplies only its existing string bindings; no real Book/BookChapter objects are passed into the run context. JSON snapshots are supported only when explicit bookJson/chapterJson bindings are present. The production SourceHttpResponse.body is also still non-nullable, so absent-body null parity remains unproven at the transport boundary.
- **Validation:** source and call-chain review; code/tests re-read. No tests/build/CI/device validation run. Current implementation snapshot: d36050caf1c75beaccedcbd6e1ec88fcdb88f271. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

## WEBVIEW-CORE-018-PRELOAD-COMPAT-001 preregistration

- **Status:** REGISTERED. **Start HEAD:** bdcee77344fe9555a4ca4fc7e8f76f80a51d40df. Fixed upstream remains LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- **Goal:** audit the source-browser preload/injection lifecycle against pinned BottomWebViewDialog, including headless/malformed HTML insertion, CSP response headers, main-frame navigation schemes, POST/data/blob bypass, redirect/base URL handling, MIME/attachment filtering, injection reset and teardown.
- **Confirmed initial discrepancies:** local insertSourcePreloadTag leaves headless HTML unchanged, while pinned upstream prefixes the preload script when no opening head exists; local transformed responses retain Content-Security-Policy headers that can block the injected virtual script URL, while upstream's transformed WebResourceResponse drops response headers; local navigation policy allows top-level about:/data:/blob: documents to load without the preload injection, unlike pinned upstream's non-http(s) external handling.
- **Allowed files:** app/src/main/java/app/badcat/client/runtime/SourceWebViewPreloadPolicy.kt; app/src/main/java/app/badcat/client/SourceBrowserDialogHost.kt; app/src/test/kotlin/app/badcat/client/runtime/SourceWebViewPreloadPolicyTest.kt; app/src/test/kotlin/app/badcat/client/SourceBrowserDialogHostTest.kt if it exists; this audit; docs/required/03-LEGADO-RUNTIME-OVERVIEW.md.
- **Acceptance:** preload script is inserted before page scripts for normal HTML with or without a head element; transformed responses cannot retain CSP headers that block the injected script; uninstrumented executable main-frame schemes do not silently load with native bridge interfaces present; redirects, POST/data pass-through, attachments, cookies and teardown remain correct and are covered by focused tests.
- **Validation:** source comparison and focused tests authored first. No CI/build/device validation until the complete WebView review batch is finished. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### WEBVIEW-CORE-018-PRELOAD-COMPAT-001 implementation review result

- **Headless/malformed HTML:** insertSourcePreloadTag now prefixes the preload script when no usable opening head tag exists, matching the pinned upstream fallback. With a head tag it remains inserted immediately after the opening tag.
- **CSP:** transformed HTML responses now remove Content-Security-Policy, Content-Security-Policy-Report-Only, X-Content-Security-Policy and X-WebKit-CSP headers so the injected virtual script URL is not blocked. Untransformed response headers remain intact apart from existing hop-by-hop/cookie filtering.
- **Navigation:** about:, data: and blob: top-level/subframe navigations no longer silently load inside the source WebView; they follow the external-confirm path. javascript:, file:, content: and chrome: remain blocked. HTTP(S) navigation remains in WebView.
- **Regression coverage authored:** script insertion for normal/headless/malformed HTML; CSP header removal only for transformed responses; navigation classification for about/data/blob and unsafe schemes.
- **Residual boundary:** POST documents remain pass-through, matching pinned upstream; main-document interception failures or body-size-limit failures can also fall back to WebView's normal network load without the preload wrapper. This path still needs a focused fail-open review before accepting the entire preload lifecycle.
- **Validation:** source comparison and test code review only. Tests/build/CI/device validation not run. Code snapshot before this documentation update: b7c6aacdf6e84985b01a7feb9fae3ab9536d6c0e. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### WEBVIEW-CORE-018-SYNC-JAVA-ABI-002 return-type and adapter extension

- **Finding:** pinned WebJsExtensions.connect returns String by calling StrResponse.toString(). Badcat's native JavaScript bridge currently returns RhinoSourceHttpResponse, exposing a richer response object where upstream returns a response string. This changes JavaScript type and method behavior.
- **Finding:** pinned setContent accepts Any?; the Badcat native bridge narrows this to String even though its safe AnalyzeRule adapter already supports Any?.
- **Finding:** pinned head serializes OkHttp Headers through GSON. The local bridge currently serializes its custom RhinoSourceHttpHeaders wrapper, yielding a different JSON shape.
- **Goal:** make WebView connect return the upstream response string, widen setContent's native parameter to Any? while retaining the safe facade return, and serialize head headers using the upstream namesAndValues representation. Keep RhinoSourceHttpResponse available to internal Rhino scripts where it is intentionally used.
- **Allowed files:** existing SourceBrowserJavascriptBridge.kt; existing RhinoSafeSourceJavaExtensions.kt; existing SourceBrowserApiAbiTest.kt; existing SourceBrowserJavascriptBridgeTest.kt; this audit; docs/required/03-LEGADO-RUNTIME-OVERVIEW.md.
- **Acceptance:** connect returns String from the annotated JavaScript method; setContent accepts Object/Any? and still returns the guarded safe facade; head JSON matches pinned OkHttp Headers namesAndValues shape including repeated values; tests verify Java return/parameter types and serialized output. Overall WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### WEBVIEW-CORE-018-SYNC-JAVA-ABI-002 return-type adapter implementation result

- The annotated WebView java.connect overload now returns String via the safe StrResponse facade's toString(), matching pinned WebJsExtensions.connect. The richer RhinoSourceHttpResponse remains available to internal Rhino source scripts but is no longer returned by the WebView Java bridge.
- The annotated setContent parameter now accepts Any?/Java Object and forwards it to the existing safe AnalyzeRule adapter, which rejects null content and bounds stringified content. The returned object remains a guarded RhinoSourceAnalyzeRuleFacade rather than leaking the upstream AnalyzeRule instance.
- java.head now serializes the response header pairs as the OkHttp Headers namesAndValues field shape used by pinned GSON serialization. Repeated header values are preserved.
- Regression tests now assert connect's Java return type, setContent's Object parameter, response-string formatting, and head's JSON shape.
- **Intentional safe adapters retained:** getStringList crosses the Android bridge as JSON text and the injected Proxy decodes it to a JavaScript array/null; setContent/setBaseUrl return the restricted annotated AnalyzeRule facade; no raw OkHttp or AnalyzeRule implementation objects escape.
- **Validation:** source and test review only; tests/build/CI/device validation not run. Code snapshot before this documentation update: 067f022291fbab4279a81434a63203b66be15cbc. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### WEBVIEW-CORE-018 AnalyzeRule facade shared-state correction amendment

- **Finding:** upstream setContent/setBaseUrl mutate and return the same AnalyzeRule instance. Badcat's safe facade currently snapshots content per facade instance; a later java.setContent call can leave previously returned facades reading stale content.
- **Goal:** make all guarded RhinoSourceAnalyzeRuleFacade instances read the current source-scoped content state while preserving their own lifecycle guard and chaining identity for facade.setContent/setBaseUrl.
- **Allowed files:** existing app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt; existing app/src/test/kotlin/app/badcat/client/runtime/RhinoSafeSourceJavaExtensionsCompatTest.kt; existing app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserApiAbiTest.kt; this audit; docs/required/03-LEGADO-RUNTIME-OVERVIEW.md.
- **Acceptance:** a facade returned earlier sees content changes made through java.setContent later; chained facade.setContent/setBaseUrl returns the same facade; element/list wrappers remain snapshots of the content they were created from; no raw AnalyzeRule or Rhino object is exposed.
- **Validation:** focused state/chain tests authored; no CI/build/device validation until the full WebView review batch is complete.

### WEBVIEW-CORE-018 AnalyzeRule facade JVM overload correction amendment

- **Finding:** the returned JavaScript AnalyzeRule facade currently declares default Kotlin arguments for getStringList(rule, isUrl = false) and setContent(content, baseUrl = null) without generating explicit Java overloads. The injected Proxy forwards the supplied argument count unchanged, so one-argument JavaScript calls may not resolve to a Java bridge method.
- **Goal:** provide explicit @JavascriptInterface one- and two-argument overloads for getStringList and setContent, with the one-argument overloads delegating to the same guarded facade state.
- **Allowed files:** existing RhinoSafeSourceJavaExtensions.kt; existing RhinoSafeSourceJavaExtensionsCompatTest.kt; existing SourceBrowserApiAbiTest.kt; this audit.
- **Acceptance:** Java reflection shows both arities annotated; one-argument JS-style calls and two-argument calls work; chained mutation retains the same facade and shared current content.

### WEBVIEW-CORE-018 top-level Proxy surface correction amendment

- **Finding:** the injected javaApi Proxy still special-cases top-level getStringList and decodes a private __badcatResponse envelope from one-argument get(key), although the pinned WebView Java surface does not expose top-level getStringList and RssJsExtensions.get(key) returns the stored string unchanged. The custom response envelope is unreachable after connect is restored to its pinned String result.
- **Goal:** remove these stale top-level Proxy branches and the dead response-envelope conversion; retain getStringList decoding only on the guarded AnalyzeRule facade returned by setContent/setBaseUrl.
- **Acceptance:** top-level get(key) remains a raw string; top-level getStringList is not fabricated by the Proxy; returned AnalyzeRule facade getStringList still decodes JSON null/arrays.

### WEBVIEW-CORE-018 upConfig duplicate-forwarding correction amendment

- **Finding:** pinned WebJsExtensions.upConfig suppresses repeated identical config payloads. The local Java bridge currently forwards every repeated payload to the host callback.
- **Goal:** preserve per-dialog last-forwarded config semantics while retaining the local active-state and 64 KiB guards.
- **Allowed files:** existing SourceBrowserJavascriptBridge.kt; existing SourceBrowserJavascriptBridgeTest.kt; this audit.
- **Acceptance:** identical consecutive config payloads are forwarded once; changed payloads are forwarded; inactive or oversized payloads are ignored.

### WEBVIEW-CORE-018-SYNC-JAVA-ABI-002 implementation review result

- **Pinned return/argument ABI:** WebJsExtensions.connect returns String via StrResponse.toString(); Badcat's annotated Java bridge returns String. setContent accepts Any? and still returns the guarded AnalyzeRule facade. head returns the pinned Gson JSON shape with a namesAndValues array, preserving repeated header values for both synchronous head and headAwait.
- **Selector and redirect ABI:** the subclass WebJsExtensions declarations for three-argument getStringList/getString are annotated; getString also retains the two-argument (rule, unescape) overload. setRedirectUrl returns java.net.URL?, matching RssJsExtensions.
- **Overload behavior:** one-argument java.get(key) reads the source key/value store; HTTP GET uses the two-/three-argument WebJsExtensions overload. The prior local URL-detection behavior for one-argument get was removed.
- **Adapter boundary:** RhinoSourceHttpResponse remains an internal Rhino facade and is not returned from the annotated WebView connect method or expanded with JavaScript-interface methods.
- **Regression coverage authored:** connect String return type, setContent Any? parameter, setRedirectUrl URL? return, exact selector arities, one-argument key lookup versus HTTP GET, and synchronous/asynchronous head namesAndValues serialization.
- **Validation:** code and test review only; no tests/CI/build/device validation run. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### WEBVIEW-CORE-018 request dispatch and transport corrections

- Both runtime entry points now create a fresh source-bound ScriptBindings child for run, chained to the active source scope/shared-global handle and populated only with bounded safe facades/context JSON. The page-facing window.run wrapper is retained for pinned compatibility; the raw native request dispatcher remains hidden behind the injected closure. No Rhino scope, engine, Android Context, Activity or WebView object is returned to page JavaScript.
- ajaxAwait preserves pinned nullable-to-string behavior (a null result becomes the literal string "null"); synchronous java.ajax remains nullable. SourceHttpResponse now carries bodyPresent so the transport distinguishes an absent entity from a present empty body. java.ajax and Rhino StrResponse.body() preserve null for absent entities; WebJsExtensions get/post boundaries normalize to empty strings as upstream Jsoup does.
- java.ajax now returns bodies for non-2xx HTTP responses, preserving the upstream AnalyzeUrl behavior instead of converting 4xx/5xx bodies into transport errors. Original transport causes are retained when available.
- Unspecified java.ajax and connectAwait GET timeouts now preserve source/URL timeout options and otherwise use the shared 60-second client defaults instead of forcing a 15-second per-call timeout. The WebView main-document preload client now uses the pinned 15s connect / 60s read / 15s write / 60s call timeout profile. Explicit per-call timeouts remain bounded by the source transport.
- Async headAwait now serializes the same namesAndValues representation as synchronous head.
- **Regression coverage authored:** non-2xx ajax body, invalid/empty header JSON fallback, numeric/invalid/zero request timeout coercion, null-rule coercion, run source-child scope, connect response string, and head/headAwait repeated headers.
- **Scope extension recorded:** these ajax transport corrections also touch BadcatReadingEngineFactory.kt, OkHttpSourceRequestClient.kt and BadcatReadingEngineFactoryTest.kt; the change is limited to the existing source HTTP adapter/defaults and does not change the shared response model.

### WEBVIEW-CORE-018-PRELOAD-COMPAT-001 fail-closed bridge activation

- Source Java/source/cache interfaces start inactive. A new main-frame navigation disables them until the injected preload script is actually served. POST/pass-through documents and main-document interception/body-limit failures continue rendering normally but do not receive active source capabilities.
- The small basic UI interface (close/orientation only) has a separate dialog-lifetime flag; basicScript captures and deletes its randomized Java interface on every page start, even when source capabilities are disabled.
- Source capabilities are re-enabled only when the per-dialog preload script is served. Dialog dismissal/cancellation disables both flags, cancels the bridge scope and removes all interfaces.
- This resolves the prior POST/interception fail-open item for main-frame documents. Focused tests for policy decisions and bridge contracts are authored; no tests/CI/build/device validation run.
- **Remaining security boundary:** Android addJavascriptInterface is frame-wide. The main-frame injected proxy hides the raw request method, but cross-origin iframe access to randomized native interface names has not been origin-isolated or device-verified. Do not claim origin-level bridge isolation or mark WebView core accepted.

### Current review status

- Current implementation snapshot before this audit update: 6155bafbedffda4f277dc5787895c8d41de044c7.
- Source and test code have been re-read after edits. No test, CI, build, or device validation has been run.
- Required verification remains limited to the three categories in 00-MASTER-WORKFLOW.md: contract tests; fixed Rhino dependency identity check; restricted Rhino host tests. Do not start independent production builds or the paused broad suites.
- WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED until the remaining frame-isolation and TLS trust-policy differences are resolved or explicitly accepted, and the permitted tests pass on exact HEAD.

### Correction — top-level getStringList is part of the pinned WebView ABI

- The preceding top-level Proxy correction incorrectly stated that WebJsExtensions does not expose getStringList. Direct inspection of pinned WebJsExtensions.kt shows it overrides getStringList(rule, mContent, isUrl) with @JavascriptInterface, and likewise overrides the three-argument getString overload with @JavascriptInterface.
- Therefore the JavaScript Proxy must decode the local JSON-string adapter for top-level java.getStringList as well as for the returned AnalyzeRule facade. The top-level getStringList Proxy branch has been restored; the current regression test verifies both top-level and returned-facade decoders.
- The separate removal of the unreachable __badcatResponse envelope conversion remains valid: one-argument RssJsExtensions.get(key) returns the stored string, and connect now returns the upstream String.
- This correction supersedes the statement that top-level getStringList is not exposed; the exact ABI test already asserts its three-argument annotation.

### WEBVIEW-CORE-018 return adapters and facade state — consolidated implementation snapshot

- Restored top-level java.getStringList JSON decoding in the injected Proxy after confirming pinned WebJsExtensions overrides it with @JavascriptInterface. The same decoder remains on returned AnalyzeRule facades; nativeJava.request stays hidden.
- Removed the obsolete response-envelope path for one-argument java.get(key); it now remains the raw Rss key/value string.
- Explicitly exposed annotated one- and two-argument AnalyzeRule facade overloads for getStringList and setContent. All facade instances read the source's current content state, so an earlier facade observes later java.setContent updates; facade-level setContent/setBaseUrl still return the same facade.
- The Java bridge connect result is String, setContent accepts Object/Any?, setRedirectUrl returns URL?, and head serializes the OkHttp namesAndValues shape. Added return-type reflection assertions for connect/ajax/head/getStringList/getString/timeFormatUTC.
- Added focused tests for scoped run dispatch, config de-duplication, facade state/overloads, top-level Proxy decoding, connect response string and head header JSON. Tests remain authored but unrun.
- **Validation:** static source/call-chain review only. No contract tests, production build, Rhino ABI CI or device run yet. Code snapshot before this documentation update: 6155bafbedffda4f277dc5787895c8d41de044c7. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### PRELOAD-COMPAT-001 residual boundary disposition

- Reviewed the remaining pass-through cases. POST main-document navigation is intentionally not intercepted because Android does not expose the request body through shouldInterceptRequest; pinned BottomWebViewDialog also passes POST through. This preserves ordinary login/form submissions and is not a local regression.
- The 8 MiB main-document cap and OkHttp interception-failure fallback can leave a very large or failed-interception HTML navigation on WebView's normal loader without the preload wrapper. These are low-frequency boundary cases; increasing the cap or failing closed would risk memory spikes or breaking pages that WebView can load when OkHttp cannot. Per the project rule to prioritize bugs affecting normal use, no change is made in this batch.
- about:/data:/blob: no longer load silently in the source WebView; they go through external confirmation. Normal HTTP(S) pages, redirects, cookies and standard GET/POST flows retain the pinned behavior.
- PRELOAD-COMPAT-001 code review is complete with the above low-frequency boundary documented; test/build validation remains pending.

### WEBVIEW-CORE-018 timeFormatUTC semantic correction amendment

- **Finding:** pinned JsExtensions.timeFormatUTC uses SimpleTimeZone(sh, "UTC") and SimpleDateFormat(format, Locale.getDefault()). The local implementation currently interprets sh as hours through ZoneOffset.ofHours and uses DateTimeFormatter, which changes offset units, pattern semantics and invalid-pattern exception behavior.
- **Goal:** match the pinned raw offset in milliseconds, SimpleDateFormat pattern syntax, default locale, UTC zone ID and exception propagation.
- **Allowed files:** existing RhinoSafeSourceJavaExtensions.kt; existing RhinoSafeSourceJavaExtensionsCompatTest.kt; this audit.
- **Acceptance:** non-zero raw offsets match SimpleTimeZone semantics; common SimpleDateFormat patterns match upstream; invalid patterns propagate the same IllegalArgumentException rather than being converted to null.

### Correction — timeFormatUTC implementation already matches pinned upstream

- Re-reading the current branch at 255fc2a53cb6db6851427b3a246810a98b7d7b02 shows the implementation already uses SimpleTimeZone(sh, "UTC"), SimpleDateFormat(format, Locale.getDefault()) and Date(timestamp), matching pinned JsExtensions exactly. The preceding amendment's claim that the local implementation uses ZoneOffset/DateTimeFormatter was stale and is withdrawn.
- No production code change is required for timeFormatUTC. A focused regression test will be added for raw millisecond offset, SimpleDateFormat pattern behavior and invalid-pattern exception propagation.
- The annotated WebView bridge signature remains Long/String/Int -> nullable String, matching upstream.

### WEBVIEW-CORE-018 AnalyzeRule facade overload parity correction amendment

- **Finding:** the restricted AnalyzeRule facade currently maps its two-argument getString(rule, Boolean) and getStringList(rule, Boolean) methods to isUrl, while pinned AnalyzeRule defines getString(rule, Boolean) as the unescape overload and defines getString(rule, content, isUrl) / getStringList(rule, content, isUrl) with optional content and URL flag. The facade also omits the two-argument explicit-content and three-argument selector overloads.
- **Goal:** expose safe annotated overloads matching the pinned AnalyzeRule string-rule API: getString(rule), getString(rule, unescape), getString(rule, content), getString(rule, content, isUrl); getStringList(rule), getStringList(rule, content), getStringList(rule, content, isUrl). Keep the current-content default and lifecycle guard.
- **Allowed files:** existing RhinoSafeSourceJavaExtensions.kt; existing RhinoSafeSourceJavaExtensionsCompatTest.kt; existing SourceBrowserApiAbiTest.kt; existing SourceBrowserJavascriptBridgeTest.kt; this audit.
- **Acceptance:** reflection confirms the overloads and parameter types; Boolean second argument selects unescape semantics, content second argument selects explicit content; URL resolution is available only on the three-argument overload; returned arrays are decoded by the Proxy.

### WEBVIEW-CORE-018 AnalyzeRule facade overload implementation result

- Replaced the facade's incorrect `(rule, Boolean isUrl)` two-argument overloads with pinned AnalyzeRule semantics: getString(rule), getString(rule, unescape:Boolean), getString(rule, content:Any?), getString(rule, content:Any?, isUrl:Boolean); getStringList(rule), getStringList(rule, content:Any?), getStringList(rule, content:Any?, isUrl:Boolean).
- One-argument and null-content paths read current shared facade content. Boolean getString performs HTML unescaping; URL resolution is only applied by the three-argument overload.
- Added reflection assertions for overload arities/parameter types and compatibility tests for unescaping, explicit content, URL extraction and list selectors. All methods remain lifecycle-guarded and @JavascriptInterface-annotated.
- timeFormatUTC source was re-read and already matches pinned SimpleTimeZone(rawOffsetMillis, UTC) + SimpleDateFormat semantics; added tests for positive/negative raw offsets and invalid-pattern exception propagation. No production change required.
- ajaxAwait dispatch passes nullable Long timeout through the inherited ajax path (null retains default transport timeout); direct synchronous java.ajax uses the Int default. Removed an outer validation that bypassed upstream stack-trace-string error handling; added a zero-timeout regression test.
- Validation: source/test review only; no tests/build/CI/device validation run. Code snapshot before this docs update: f56f4ae6f1b17f1a740da79d2cf6d344bc8879f7. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.
### WEBVIEW-CORE-018 nullable HTTP entity parity correction

- Extended the shared SourceHttpResponse contract with bodyPresent (default true for existing/fake responses). OkHttpSourceRequestClient sets it from whether OkHttp supplied an entity, distinguishing 204/304-style absent bodies from a present zero-byte body.
- sourceAjaxResponseBody returns null for an absent entity while retaining non-2xx response bodies and the configured response-size bound. RhinoSourceHttpResponse.body()/getBody() now preserve nullable StrResponse.body semantics. WebView Jsoup get/post and getAwait/postAwait normalize null to empty String, matching their upstream String return contract; ajaxAwait still converts null to the literal string "null".
- Regression tests authored: actual HTTP 204 absent entity vs HTTP 200 Content-Length: 0, factory ajax null propagation, and Rhino connect StrResponse.body null.
- Scope extension: integration-contract SourceRuntime.kt and OkHttpSourceRequestClient.kt plus their focused tests are now part of this compatibility correction.
- No tests/CI/build/device validation has run.

### 2026-12-06 — focused validation CI evidence (runs #25/#26)

- **#25:** Run ID `47560006827`, exact HEAD `02bbdabb68fc67cac3bbfa4fab3b34545b1d613c`, workflow conclusion `success`. Contract tests, fixed-version Rhino dependency/artifact verification, and restricted Rhino host/WebView bridge tests all completed successfully. This result applies only to that exact older SHA.
- **#26:** Run ID `47565744661`, exact HEAD `1d037a777ee8e14f05a5418dbf4cf88a8cbfba78`, workflow conclusion `failure`. Contract tests and fixed-version Rhino dependency/artifact verification succeeded. Restricted Rhino host/WebView bridge step failed during the required app test-compilation prerequisite at `:app:compileDebugKotlin`.
- **Failure evidence:** compiler reported ScriptBindings/Scriptable and VarScope assignment type mismatches in RhinoSourceScriptRuntime, stale return-type mismatches in SourceBrowserJavascriptBridge, and unresolved upstream app symbols in SourceBrowserDialogHost plus a Rhino response text reference. These are compile errors, not failed runtime assertions. Later commits changed the affected files, so this log is historical evidence only and does not establish the current HEAD's compile/test status.
- **Current HEAD:** `193bf9492d6eb154787efbf10b7a4f3357e9f04f`; no workflow run is attached to this SHA. No current-HEAD pass is claimed. No additional CI was started in this review.
- **Validation status:** #25 is a historical exact-SHA pass; #26 is a historical exact-SHA failure; current HEAD remains unverified. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### WEBVIEW-CORE-018-FRAME-CAPABILITY-001 preregistration

- **Status:** REGISTERED. **Start HEAD:** b4b6b4660dd180f5015f421b31828a0d8a5ff224. This is a security-critical continuation of the existing WebView core review.
- **Finding:** Android `addJavascriptInterface` objects are exposed to every frame, not only the main frame. The current randomized interface names and main-frame preload activation do not provide origin/frame isolation; a cross-origin iframe can still obtain the native Java/source/cache/basic objects and call annotated methods directly.
- **Compatibility-preserving approach:** retain the synchronous Legado JavaScript API and its page-facing names/overloads, but require a per-dialog unguessable capability argument on every annotated native interface method. The injected main-frame Proxy/basic wrapper supplies the capability internally; page scripts continue calling the pinned API without knowing it. Calls from frames that cannot read the main-frame closure lack the capability and must fail closed.
- **Allowed files:** existing `SourceBrowserJavascriptBridge.kt`; existing `SourceBrowserDialogHost.kt`; existing `SourceBrowserJavascriptBridgeTest.kt`; existing `SourceBrowserApiAbiTest.kt`; existing host test files if needed; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** all annotated Java/source/cache/basic methods reject missing or incorrect capability before side effects; every injected main-frame wrapper adds the per-dialog capability to synchronous, Promise, result-cache and basic UI calls; nested AnalyzeRule/element/list facades remain wrapped; page-facing JS method names, argument arities, return values and overload behavior remain unchanged; tests verify missing/wrong token rejection and wrapper injection; teardown invalidates the token and interfaces.
- **Security note:** the capability is kept only in the main-frame injected closure and is never attached to a DOM attribute/global property. Cross-origin frames cannot read the parent closure under the same-origin policy. This is defense against cross-origin iframe access, not protection against arbitrary same-origin page scripts.
- **Validation:** code/test review first. No CI until the whole WebView review batch is complete; afterward only the three verification categories in the master workflow are allowed.



### WEBVIEW-CORE-018-FRAME-CAPABILITY-001 — native-interface negative-test alignment amendment

- **Status:** IN_PROGRESS. **Review snapshot:** SourceBrowserJavascriptBridge.kt blob `86973e30527b934d46f5032b76fd9f1ecc9f9315`; SourceBrowserJavascriptBridgeTest.kt blob `d97c6cd011e533363c69656b47c428b9ab1aaf49`.
- **Finding:** production bridge interfaces now require the per-dialog capability on source, cache and basic methods, and the injected Proxy supplies it. Existing JVM tests still instantiate the old constructor shapes and invoke methods without the token; the generated-script assertion also expects the obsolete `nativeJava.request(name,...)` call instead of `nativeJava.request(capability,...)`. The current tests therefore do not validate the implemented frame-capability contract and include stale ABI expectations.
- **Allowed files (within the existing FRAME-CAPABILITY-001 allowlist):** `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserJavascriptBridgeTest.kt`; `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserApiAbiTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`. Production bridge code is not to be changed unless the updated negative tests expose a concrete defect.
- **Goal/acceptance:** update all interface tests to use a matching capability; verify missing and wrong capabilities reject before source-store/cache/UI side effects for source, cache and basic interfaces; verify valid capability continues to work; verify closed interfaces reject even a correct capability; update JS injection assertions for capability-bearing request/cache/basic calls; update ABI reflection expectations for the capability argument while preserving the page-facing proxy API.
- **Validation:** after source/test review, only the three master-approved WebView checks may be run on the resulting exact HEAD: contract tests, fixed Rhino dependency identity check, and restricted Rhino host tests. No broad suites or production build.


### WEBVIEW-CORE-018-FRAME-CAPABILITY-001 — negative-test alignment implementation result

- Updated the WebView bridge JVM test fixtures to instantiate source/cache/basic interfaces with the per-dialog capability and pass that capability on native-interface calls. The generated-script assertions now verify `nativeJava.request(capability,...)`, the capability-aware AnalyzeRule facade wrapper, the safe cache proxy, and capability-bearing basic UI calls.
- Added active-session negative assertions for wrong capability on source mutation, login-info mutation, cache mutation/deletion, orientation and close callbacks; valid capability still permits the expected operations; after deactivation, even the valid capability is rejected.
- Updated the annotated WebView Java ABI test to normalize the leading capability argument when comparing the page-facing Legado arities, while checking that every annotated Java/source/cache/basic native method has a leading String capability. Adjusted reflected parameter indices for the capability-prefixed methods.
- **Files changed:** `SourceBrowserJavascriptBridgeTest.kt`, `SourceBrowserApiAbiTest.kt`. No production bridge implementation changed in this slice.
- **Validation:** source/test review only. Tests have not yet been executed; no CI/build/device validation started. The task remains IN_PROGRESS / NOT ACCEPTED pending full WebView review and the three permitted exact-HEAD validation categories.

### WEBVIEW-CORE-018-FRAME-CAPABILITY-001 — production wiring and TLS policy source review

- Re-read the current bridge source and host wiring. All annotated methods on the Java, source, cache and basic interfaces take the per-dialog capability as their first argument and validate it before dispatch/side effects. The host supplies the same per-dialog token to all four interfaces; source/cache activation remains disabled until the preload script is served; basic UI calls use a separately active flag. Dialog dismissal/cancellation disables both flags, cancels the bridge scope and removes all four interfaces.
- The injected main-frame script keeps the capability in a local closure, wraps Java/source/cache calls, supplies it to Promise dispatch and result-cache operations, and does not assign it to a window property, DOM attribute or dataset. The basic script closes over the token rather than publishing it. The frame-capability implementation review is complete at source level; Android cross-origin iframe behavior is still not device-verified.
- The updated tests now assert that the token is not exposed through page globals/DOM attributes. All 94 visible @JavascriptInterface annotation sites in the bridge source were reviewed; each associated callable method has the capability as its first parameter. The reflection test checks this invariant across the four native interface classes.
- TLS compatibility finding verified against pinned source SHA 330e606c4d57e08adc056ff8ab7a4132c784da9: upstream JsExtensions.get/head/post explicitly use SSLHelper.unsafeSSLSocketFactory (source lines 587–589, 614–616, 641–643). Badcat's WebView JS methods route through OkHttpSourceRequestClient, whose client builder uses platform-default TLS trust and does not install a trust-all socket factory. This intentionally rejects expired/self-signed/otherwise untrusted certificates that pinned upstream may accept.
- TLS disposition: keep platform certificate validation; do not introduce a global trust-all TLS policy because it would expose every imported source request to certificate impersonation. Record this as a deliberate security/compatibility divergence. If exact parity is later required, it must be an explicit per-source opt-in with clear UI and tests, not a silent global downgrade. This divergence remains disclosed and prevents claiming byte-for-byte/upstream-identical TLS behavior.
- Validation: source comparison and call-chain review only. No tests, CI, build or device validation run. FRAME-CAPABILITY-001 implementation review is source-complete but validation-pending; WEBVIEW-CORE-018 remains IN_PROGRESS / NOT ACCEPTED.

### WEBVIEW-CORE-018-REQUEST-DISPATCH-001 — WebView extraction operation regression extension

- **Status:** REGISTERED. This extends the existing request-dispatch task; no production scope expansion.
- **Finding:** the production dispatcher maps pinned request operations webViewAwait and webViewGetSourceAwait into the source-owned WebView executor, but the current bridge test file has no assertions for those two operation names or their positional option mapping.
- **Allowed files:** existing app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserJavascriptBridgeTest.kt; this audit; docs/required/03-LEGADO-RUNTIME-OVERVIEW.md. Production code remains read-only unless the focused test exposes a concrete normal-use defect.
- **Acceptance:** fake source WebView executor receives source identity, HTML/URL/JavaScript, cacheFirst, sourceRegex and delayMillis exactly from the pinned request positional arguments; dispatch returns the executor response body; invalid or unsupported requests fail through the existing bounded SourceWebViewRequest validation.
- **Validation:** code/test review first; no CI until the full WebView review batch is complete. Thereafter only the three master-approved validation categories on exact HEAD.

### WEBVIEW-CORE-018-REQUEST-DISPATCH-001 — WebView extraction regression implementation result

- Added a fake source WebView executor test for webViewAwait and webViewGetSourceAwait. It verifies source ID, HTML, URL, JavaScript, cacheFirst, sourceRegex, delayMillis and response-body return semantics.
- Added a boundary assertion that delayMillis=60001 is rejected by the existing SourceWebViewRequest validation before reaching the executor.
- No production code changed. Test is authored and source-reviewed but not run; no CI/build/device validation started. Request-dispatch validation remains pending the full review and the three master-approved exact-HEAD checks.

### FRAME-CAPABILITY-001 constant-time cache token check amendment

- **Finding:** Java, source and basic interfaces use the shared MessageDigest.isEqual capability verifier, but SourceBrowserCacheJavascriptInterface still compares the token with Kotlin String equality. This leaves one native interface outside the common constant-time validation path.
- **Allowed file:** existing app/src/main/java/app/badcat/client/runtime/SourceBrowserJavascriptBridge.kt, already in FRAME-CAPABILITY-001 allowlist; existing SourceBrowserJavascriptBridgeTest.kt if needed; this audit.
- **Acceptance:** cache interface delegates to requireSourceBridgeCapability before every cache read/write/delete; wrong-token and closed-session negative tests remain valid; no cache side effect occurs before validation.
- **Validation:** source/test review only until the full WebView review batch closes; afterward only the three master-approved checks.

### FRAME-CAPABILITY-001 constant-time cache token check implementation result

- Changed SourceBrowserCacheJavascriptInterface.ensureActive to use the shared requireSourceBridgeCapability verifier, matching Java/source/basic interfaces and MessageDigest.isEqual comparison.
- Re-read the bridge source: all four native interface classes now route capability checks through the shared verifier; no direct token String equality remains.
- Existing tests cover wrong-token rejection before cache side effects, valid-token operations, and closed-session rejection. Tests remain unrun; no CI/build/device validation started.

### WEBVIEW-CORE-018-FRAME-CAPABILITY-001 — final source audit snapshot

- **Code snapshot:** `81ee7d7994ae4505c1d6b2ee375f0dff91c512fe`.
- Centralized native bridge capability validation in `requireSourceBridgeCapability`, using `MessageDigest.isEqual` and the per-dialog active flag. The Java, source, cache and basic interfaces all validate the capability before dispatch; every one of the 94 `@JavascriptInterface` methods has the capability as its first parameter.
- Host wiring passes the same dialog capability to all four interfaces. The injected main-frame Proxy supplies it to every synchronous Java/source/cache call, Promise request dispatch and result-cache read/delete; the basic script supplies it to orientation/close calls. The token is closure-local and not written to window properties, DOM attributes or datasets.
- Returned AnalyzeRule/element/list facades remain on their own lifecycle-guarded API; the token is not injected into these returned objects because they are returned only to the calling main-frame JavaScript context. The two top-level AnalyzeRule entry points retain a dialog-open guard after return.
- Static source check: 94 annotated methods; zero missing token-first signatures; zero missing active/token guard bodies; all host constructor call sites pass the same capability. Focused tests cover random per-dialog tokens, no global/DOM exposure, wrong-token rejection before source/cache/UI side effects, valid-token operation, and rejection after deactivation. The ABI reflection test normalizes the hidden token to confirm unchanged page-facing arities.
- **Remaining verification:** no current-HEAD workflow run; tests are authored but unrun; no device-level cross-origin iframe test. Same-origin page scripts remain within the page trust boundary.
- **TLS disposition unchanged:** retain platform certificate validation; do not globally copy pinned Legado's trust-all TLS behavior. Invalid/self-signed certificates may therefore fail where upstream succeeds; exact TLS parity requires a future explicit per-source opt-in.
- WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED until the three master-approved exact-HEAD validation categories and device/security review are complete.


### WEBVIEW-CORE-018 — inherited reader/theme config getter contract correction

- **Status:** REGISTERED. This corrects an older audit statement: the production host no longer throws for reader/theme getters; it currently returns a Badcat-specific JSON shape that does not match the pinned Legado schema.
- **Pinned evidence:** JsExtensions.getReadBookConfig serializes ReadBookConfig.durConfig; getThemeMode returns the documented string enum (0 system, 1 light, 2 dark, 3 EInk); getThemeConfig serializes ThemeConfig.Config with keys themeName, isNightTheme, primaryColor, accentColor, backgroundColor, bottomBackground, transparentNavBar, backgroundImgPath and backgroundImgBlur.
- **Finding:** Badcat getThemeMode currently returns "light"/"dark"; getThemeConfig returns unrelated page/surface/raised/text keys; getReadBookConfig returns Badcat-only keys (lockMinutes/showProgress/etc.) instead of pinned ReadBookConfig property names. This is a real JS contract mismatch.
- **Goal:** return pinned theme-mode values for the two supported Badcat modes; serialize getThemeConfig using the exact pinned ThemeConfig.Config keys with actual Badcat palette values; for getReadBookConfig, expose only values that have a real Badcat setting and exact pinned property names (tipHeaderLeft/time, tipHeaderRight/battery, tipFooterRight/page/totalProgress); do not fabricate unavailable Legado reader typography/layout fields. Document the remaining partial ReadBookConfig limitation.
- **Allowed files:** existing app/src/main/java/app/badcat/client/SourceBrowserDialogHost.kt; new pure helper app/src/main/java/app/badcat/client/runtime/SourceBrowserHostConfigCompat.kt; existing app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserApiContractTest.kt; this audit; docs/required/03-LEGADO-RUNTIME-OVERVIEW.md.
- **Acceptance:** tests assert exact JSON key names, enum values and color formatting; no Badcat-only key names leak into the pinned API; unsupported reader style fields are omitted rather than filled with invented values. Production code remains limited to these getters.
- **Validation:** only the three master-approved exact-HEAD checks after full WebView review; no CI yet.

### WEBVIEW-CORE-018 inherited reader/theme config getter correction implementation result

- Added a pure compatibility projection for the pinned ReadBookConfig/ThemeConfig JS shapes. getReadBookConfig now returns only backed pinned fields: tipHeaderLeft, tipHeaderRight and tipFooterRight; unsupported Legado typography/layout properties are omitted rather than replaced with unrelated Badcat keys or invented defaults.
- getThemeMode now returns the pinned enum strings for the supported Badcat modes: "1" light and "2" dark. System-follow and EInk modes remain unsupported because Badcat does not expose those modes.
- getThemeConfig now serializes the pinned ThemeConfig.Config key schema using actual Badcat palette colors; the null background image path is omitted by Gson's normal null handling, matching the pinned serializer behavior.
- Added SourceBrowserApiContractTest coverage for reader-tip mappings, theme-mode enum values, theme-config key names and color formatting. No broad reader/theme UI or new product features were introduced.
- **Validation:** source/test review only; tests not run. No CI/build/device validation started. Full ReadBookConfig parity remains partial by design because Badcat has no equivalent of Legado's reader typography/layout configuration; this limitation is explicit and no false full parity is claimed.

- Follow-up test hardening: SourceBrowserApiContractTest now also serializes the reader-config projection through Gson and asserts that only the three supported pinned ReadTipConfig keys are emitted. This prevents Badcat-only preference names from reappearing in the JSON bridge contract.

### WEBVIEW-CORE-018-REQUEST-HEADERS-001 preregistration

- **Status:** REGISTERED. **Start HEAD:** `1949318d269e448b38f056097df5b3d21aad7ac1`. Fixed upstream remains LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- **Pinned behavior:** upstream `WebViewRequestConfig.toWebViewRequestConfig` removes `User-Agent`, `CookieJar` and `proxy` from additional HTTP headers; User-Agent is applied through WebSettings and cookies through CookieManager.
- **Finding:** Badcat's background `AndroidSourceWebViewHost` filters User-Agent/Cookie/transport headers but currently forwards `CookieJar` and `proxy` as ordinary request headers. The interactive `SourceBrowserDialogHost` initial load and source-photo request context also forward source header maps without removing these two internal options.
- **Goal:** centralize a pure source-WebView additional-header filter and apply it to background extraction, interactive dialog initial navigation and source-photo WebView requests. Keep legitimate website headers, keep cookies in CookieManager, and keep User-Agent in WebSettings.
- **Allowed files:** `app/src/main/java/app/badcat/client/runtime/SourceWebViewHostPort.kt`; `app/src/main/java/app/badcat/client/runtime/AndroidSourceWebViewHost.kt`; `app/src/main/java/app/badcat/client/SourceBrowserDialogHost.kt`; `app/src/test/kotlin/app/badcat/client/runtime/SourceWebViewCookieHeaderTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** tests prove case-insensitive removal of User-Agent, Cookie, CookieJar, proxy and transport-only headers; preserve unrelated custom headers and insertion order; all three production request paths use the helper. No source cookie or proxy credential is emitted as a website header.
- **Validation:** source/test review first. No CI/build/device validation until the complete WebView review batch is finished; afterward only the three master-approved exact-HEAD verification categories.

### REQUEST-HEADERS-001 scope clarification — explicit Cookie and CAPTCHA WebView

- **Start snapshot:** `7611a3cd2af6325d0500c97329697b03a789ed01`.
- Pinned `WebViewRequestConfig` removes only the internal `CookieJar` and `proxy` options plus the separately configured User-Agent; it does **not** strip an explicit source `Cookie` header from additional headers.
- Preserve explicit Cookie headers for background extraction, interactive source-browser navigation and CAPTCHA image WebView requests. The source-photo helper is different: it merges explicit Cookie into its CookieManager cookie header, so it must remove Cookie from its separate additional-header map after merging.
- Add `app/src/main/java/app/badcat/client/SourceVerificationCodeActivity.kt` to the allowed files and apply the same filter there. Keep transport-header filtering (Host/Content-Length/Connection/Proxy-/Sec-WebSocket-) as the local safety boundary.
- This amendment supersedes any interpretation of the earlier preregistration that all Cookie headers should be removed from WebView additional headers.

### REQUEST-HEADERS-001 scope amendment — interactive browser activity

- **Snapshot:** `a97603433244b2e0f54f7515cd5fcdb87be7e0ac`.
- Additional caller review found `SourceBrowserActivity` (the openBrowser/awaitBrowser verification/refetch flow) has its own duplicate header filter. It also strips explicit Cookie while failing to strip CookieJar/proxy.
- Add `app/src/main/java/app/badcat/client/SourceBrowserActivity.kt` to the allowed files and replace that filter with the shared helper, preserving explicit Cookie and removing internal options.

### WEBVIEW-CORE-018-REQUEST-HEADERS-001 implementation review result

- Added the pure `sourceWebViewAdditionalHeaders` filter. It removes `User-Agent`, `CookieJar`, `proxy`, Host/Content-Length/Connection, Proxy-* and Sec-WebSocket-* transport fields case-insensitively, while preserving explicit `Cookie` and unrelated custom headers in insertion order.
- Applied the shared filter to background extraction (`AndroidSourceWebViewHost`), interactive bottom-sheet initial navigation (`SourceBrowserDialogHost`), legacy openBrowser/awaitBrowser navigation (`SourceBrowserActivity`), and CAPTCHA image WebView (`SourceVerificationCodeActivity`).
- Source-photo context uses the same filter, then removes explicit Cookie from the separate additional-header map only after merging it into the CookieManager cookie header. This prevents duplicate cookie delivery while preserving upstream behavior.
- Regression tests cover case-insensitive CookieJar/proxy removal, User-Agent and transport filtering, explicit Cookie preservation, custom header ordering, and source-photo Cookie merging.
- **Validation:** static source review confirms all five production paths use the shared policy. Tests are authored but unrun; no CI/build/device validation started. Current code snapshot: `9d57fddbf7f73cd10c14d273de799a25cbc7627a`. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


### WEBVIEW-CORE-018-REQUEST-HEADERS-001 navigation-reload path amendment

- **Start HEAD:** `2550faf2fdada728433dd13827ba0f4a268e070d`.
- **Additional caller finding:** `SourceBrowserDialogHost` replays a main-frame GET after source-cookie synchronization using `WebResourceRequest.requestHeaders` and removes only Cookie. This is a distinct WebView-generated navigation-header path; it bypasses the shared policy used by initial navigation and may replay browser-managed User-Agent/transport headers as additional headers.
- **Goal:** route the replayed navigation headers through the same case-insensitive WebView header policy, then remove Cookie because cookie state is synchronized through CookieManager. Preserve ordinary site headers and insertion order.
- **Allowed files:** `app/src/main/java/app/badcat/client/runtime/SourceWebViewHostPort.kt`; `app/src/main/java/app/badcat/client/SourceBrowserDialogHost.kt`; `app/src/test/kotlin/app/badcat/client/runtime/SourceWebViewCookieHeaderTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** a pure projection test proves User-Agent/CookieJar/proxy/transport fields are excluded, Cookie is excluded only from this replay path, and ordinary custom headers/order survive; the production replay call uses that projection. No change to cookie seeding, source session isolation, or the other WebView paths.
- **Exclusions:** no unrelated WebView behavior changes; no CI/build/device validation until the full review batch closes.

### REQUEST-HEADERS-001 navigation-reload path implementation result

- Added `sourceWebViewNavigationReplayHeaders`, which applies the shared case-insensitive WebView header filter and then removes Cookie because the dialog synchronizes cookie state through CookieManager before replay.
- Replaced the cookie-synchronized main-frame GET replay's one-off Cookie-only filter with the shared projection. Ordinary site headers and insertion order are retained; User-Agent, CookieJar, proxy and browser-managed transport headers are not replayed as extra headers.
- Added `cookieSyncedNavigationReplayDropsCookieAndBrowserManagedHeaders` regression coverage.
- **Validation:** source and diff re-review only; test authored but not run. No CI/build/device validation started. Current code HEAD: `cec55a80c5e3098585b8cca510fe0f22ecc9b49a`. This closes the additional caller gap at source-review level only; WebView core remains IN PROGRESS / NOT ACCEPTED.

### WEBVIEW-CORE-018-REQUEST-HEADERS-002 dynamic BookSource header rule preregistration

- **Status:** REGISTERED. **Start HEAD:** `f3c665eac96926405f7236aadb5dd0ddaec592d1`. Fixed upstream remains LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- **Pinned behavior:** `BaseSource.getHeaderMap(true)` extracts an entire `<js>...</js>` or `@js:...` header rule, evaluates it in the active AnalyzeRule scope, normalizes Rhino object/array/string results through `JsSourceEngine.normalizeJsResult`, parses the resulting JSON string map, then overlays the stored login header.
- **Finding:** local `sourceWebViewHeaders` currently calls `parseWebViewHeaderObject(source.header)` directly. A dynamic source.header rule is treated as invalid JSON and silently becomes an empty header map, so WebView extraction/login flows lose computed authentication and anti-bot headers.
- **Goal:** evaluate only the exact pinned inline-JS forms in the active source Rhino scope, preserve coroutine cancellation, normalize the result with the pinned JsSourceEngine helper, parse only string-valued JSON headers, then merge stored login headers with the existing case-insensitive overlay semantics. Static JSON behavior remains unchanged.
- **Allowed files:** existing `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt`; existing `app/src/test/kotlin/app/badcat/client/runtime/RhinoSourceScriptRuntimeTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** tests cover `<js>` and `@js:` rules returning JSON strings and Rhino objects, dynamic values reading active source bindings, stored login-header overlay precedence, malformed/throwing header rules falling back to no source header without swallowing cancellation. All WebView/header call sites use the suspend resolver.
- **Validation:** source/test review only until the complete WebView review batch is closed; afterward only the three master-approved exact-HEAD verification categories.


### WEBVIEW-CORE-018-REQUEST-HEADERS-002 implementation result

- **Implementation commits:** active source-scope wiring `52fbc07d28e8e34361f2ef2e19c1b65d35dc1883`; regression test `65e6bac0e373fd8080531a55dae294becdd06d34`.
- `createSourceWebViewHeaderScope` now accepts the active source `ScriptBindings` as its parent and chains the header evaluation scope to it. The production `sourceWebViewHeaders` resolver passes the currently active scope, so inline header rules can resolve functions and bindings initialized by the source's jsLib/main evaluation rather than only the copied `java`/`source`/`cache`/`cookie` facade objects.
- Kept `baseUrl = source.id`, matching pinned `BaseSource.evalJS` (`baseUrl = getKey()`); did not substitute the current page URL. Dynamic result normalization, string-only JSON header parsing, static JSON behavior, login-header overlay, and cancellation propagation remain unchanged.
- Extended `dynamicSourceHeaderRulesEvaluateInTheSourceScopeAndNormalizeRhinoObjects` with a function declared in the parent source scope and asserted that the dynamic header rule can call it.
- **Validation:** source and test re-read only. Regression test authored but not run; no CI/build/device validation started. This closes the registered scope-isolation gap at source-review level only. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.

### REQUEST-HEADERS-002 acceptance wording clarification

- The preregistration's phrase “suspend resolver” is not the pinned upstream contract: `BaseSource.getHeaderMap(true)` calls synchronous `evalJS`, and `AnalyzeRule` supplies the active coroutine context through `runScriptWithContext`. Badcat's `RhinoScriptEngine.eval(js, scope, coroutineContext)` is the corresponding context-aware synchronous path; it checks cancellation inside Rhino and rethrows the cancellation cause through the Rhino interrupt boundary.
- Therefore acceptance is: every WebView/header call site uses the context-aware resolver with the active evaluation coroutine context, and cancellation is propagated rather than converted to an empty header map. Do not convert this to `evalSuspend` merely to satisfy the earlier wording, because that would diverge from pinned `BaseSource.evalJS` execution semantics.

### REQUEST-HEADERS-002 normalization and execution-mode clarification

- **Current code snapshot:** `e8b4c03b6397ba2079e64c2e6a44b45b2a776953`.
- The resolver is intentionally **synchronous**, not suspend: pinned `BaseSource.getHeaderMap(true)` calls synchronous `evalJS`. Badcat uses `RhinoScriptEngine.eval(js, headerScope, evaluationCoroutineContext)`, preserving Rhino instruction/cancellation checks without changing the upstream execution model. This supersedes the preregistration phrase “suspend resolver”.
- The app-only `JsSourceEngine.normalizeJsResult` is not bundled in this client module. `normalizeWebViewHeaderJsResult` mirrors its behavior locally: unwrap Rhino return values; preserve strings; stringify Scriptable values through `NativeJSON.stringify` with the active coroutine context; use Gson for other Java values. JSON primitive header values (string, number, boolean) are coerced to strings as the pinned Gson map conversion does.
- Added an end-to-end runtime regression test that calls `java.webView(...)` and asserts the evaluated dynamic Authorization and User-Agent headers reach the fake `SourceWebViewHostPort`. Existing tests also cover parent jsLib function lookup, `<js>`, `@js:`, static JSON, invalid script fallback, cancellation propagation and login-header precedence.
- Tests remain authored but unrun. No CI/build/device validation. WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.


### WEBVIEW-CORE-018-TLS-001 active WebView SSL-error policy correction preregistration

- **Status:** REGISTERED. **Start code snapshot:** `e8b4c03b6397ba2079e64c2e6a44b45b2a776953` (latest recorded dynamic-header source snapshot; branch ref is re-read before implementation). Fixed upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Finding:** `AndroidSourceWebViewHost.onReceivedSslError` calls `handler.proceed()` whenever the WebView request is still active. This accepts expired, hostname-mismatched, untrusted and otherwise invalid TLS certificates in the background source-WebView path. `SourceBrowserActivity` already cancels SSL errors, and the recorded security policy explicitly requires platform certificate validation; the active background callback contradicts that policy.
- **Goal:** fail closed for every WebView SSL certificate error regardless of whether the request is active; do not call `proceed()` or add trust-all behavior. Keep normal successful platform-validated TLS connections unchanged.
- **Allowed files:** `app/src/main/java/app/badcat/client/runtime/AndroidSourceWebViewHost.kt`; `app/src/androidTest/kotlin/app/badcat/client/runtime/AndroidSourceWebViewHostInstrumentedTest.kt` only if a focused local TLS regression fixture can be added without introducing external trust material; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** production callback always cancels the `SslErrorHandler`; full source scan confirms no other production WebView callback proceeds on certificate errors; existing request cancellation/lifecycle behavior remains unchanged. Prefer a local instrumented self-signed TLS fixture if it can be safely self-contained; otherwise explicitly record that only static callback review is available and leave runtime TLS behavior pending the authorized validation stage.
- **Exclusions:** no OkHttp TLS policy change, no per-source trust-all option, no unrelated navigation/cookie changes, no CI/build/device run until the full WebView review batch closes; later validation remains restricted to the three master-approved categories.

### TLS-001 implementation result

- **Code commit:** `a190248a774693010bed0270269443ebab280a84`.
- Changed `AndroidSourceWebViewHost.onReceivedSslError` to always call `handler.cancel()`. If the request is still active, the host now fails the in-flight extraction with `SecurityException("WebView TLS certificate validation failed")`; stale/finished requests are simply cancelled. No active request can authorize accepting an invalid certificate.
- Scanned every Kotlin production file in the WebView/browser/CAPTCHA-related source set at the resulting commit tree. `SourceBrowserActivity` also cancels SSL errors; no other production WebView SSL callback or `SslErrorHandler.proceed()` call was found. `SourceVerificationCodeActivity` and `SourceBrowserDialogHost` do not override the SSL callback, so Android's default rejection remains in force.
- No local self-signed TLS fixture was added: the current instrumented fixture server is plain HTTP and the repo has no dedicated test certificate/keystore fixture. Adding a generated/trust-all test artifact would widen the task and risk confusing the production trust policy. Runtime invalid-certificate behavior therefore remains pending the authorized Android validation stage.
- **Validation:** exact source and full candidate-file scan only. No tests/build/CI/device run. The strict TLS production policy is now internally consistent at source-review level; WebView core remains IN PROGRESS / NOT ACCEPTED.

### TLS-001 upstream-behavior clarification

- Additional pinned-source comparison of `BackstageWebView.kt` confirms both its `HtmlWebViewClient` and `SnifferWebClient` call `SslErrorHandler.proceed()` while the WebView still owns the active navigation. Badcat's new always-cancel behavior is therefore an explicit security hardening divergence from pinned WebView behavior as well as from the upstream JsExtensions HTTP trust-all socket factory.
- This divergence is intentional: accepting an invalid certificate based only on an active request would allow source-controlled navigation to bypass platform hostname/chain/expiry validation. Do not restore upstream `proceed()` for compatibility. Normal valid-certificate navigation remains unchanged. The divergence must remain listed as a known compatibility difference and be covered by the security acceptance record.

### WEBVIEW-CORE-018-RUN-CONTEXT-003 preregistration

- **Status:** REGISTERED. **Start HEAD:** `939c0f1a7bd0c932af04e660be7c725b424742c8`. Fixed upstream remains LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9.
- **Pinned behavior:** `WebJsExtensions.run` calls `AnalyzeRule.evalJS(code)` with no result argument. Pinned `AnalyzeRule.evalJS` binds `result=null`, `src=content`, `baseUrl`, `book`, `chapter`, `chapters`, `title`, `nextChapterUrl`, `rssArticle`, `fromBookInfo`, and local `paraIndex`/`paraData`/`page` where present.
- **Findings:** local `createWebViewRunScope` currently assigns current content to both `result` and `src`, and unconditionally overwrites inherited book/chapter/title/chapters/nextChapterUrl/rssArticle/fromBookInfo values with null/false. Also, the current chapter-content caller supplies no `bookJson`/`chapterJson`, so the bounded object conversion is not reached in real chapter reads.
- **Goal:** align `run` bindings with pinned AnalyzeRule semantics; preserve inherited values when no explicit context snapshot is supplied; pass bounded Book and BookChapter JSON snapshots from SourceChapterContentService through CssChapterContentParser, LegadoEmbeddedRuleTemplate and LegadoPutRule into every chapter-content JS evaluation path.
- **Book snapshot boundary:** only serialize known values available at this layer (book name/URL and source identity/origin); do not fabricate author/cover/intro/TOC metadata. Chapter snapshot serializes the actual BookChapter model.
- **Allowed files:** `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt`; `app/src/test/kotlin/app/badcat/client/runtime/RhinoSourceScriptRuntimeTest.kt`; `integration-contract/src/main/kotlin/app/badcat/engine/CssChapterContentParser.kt`; `SourceChapterContentService.kt`; `LegadoEmbeddedRuleTemplate.kt`; `LegadoPutRule.kt`; their focused existing tests `CssChapterContentParserTest.kt`, `SourceChapterContentServiceTest.kt`, `LegadoPutRuleTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** tests prove result is null and src is current content; inherited values are not shadowed; real chapter JS receives book/chapter objects and can read common properties; direct JS, embedded JS, @put and replaceRegex all receive the same context; JSON size/depth/node limits remain enforced.
- **Validation:** source and focused test review only until the full WebView review batch closes. No CI/build/device validation before then; afterward only the three master-approved exact-HEAD verification categories.



### RUN-CONTEXT-003 amendment — transport JSON must become Rhino Book/BookChapter objects

- **Review HEAD:** `ec1b5e0f94e1af141870859949355c21f1d1c4ae`.
- The chapter context JSON is now passed through `SourceChapterContentService`, `CssChapterContentParser`, `LegadoEmbeddedRuleTemplate` and `LegadoPutRule` into all four script paths. However, `RhinoSourceScriptRuntime.evaluate` currently copies every binding value directly as a String into the persistent source scope; it does not project `bookJson`/`chapterJson` into native Rhino `book`/`chapter` objects for direct, embedded, `@put`, or replacement scripts. Only `createWebViewRunScope` performs that object conversion, so the new parser test currently proves transport but not the actual JS object contract.
- **Required correction within existing allowlist:** build a per-evaluation child `ScriptBindings` chained to the persistent source scope/shared global state; keep initialization (`LEGADO_CRYPTO_COMPAT_JS`, `jsLib`, `mainJs`) on the persistent scope; put request bindings on the child, exclude the internal JSON transport keys from exposed JS variables, parse bounded snapshots into Rhino-native `book` and `chapter` objects, set chapter `title`, and preserve inherited context values when snapshots are absent. Use this active child scope for source-header evaluation, login callback evaluation, and WebView `run` parent scope so all script paths see the same context. Discard the child after evaluation to prevent request metadata leaking into later source evaluations.
- **Acceptance refinement:** a real `RhinoSourceScriptRuntime.evaluate` test must read `book.name` and `chapter.title` as object properties in a chapter rule, then prove a later context-free evaluation does not inherit those request objects. Existing parser test continues to verify direct/embedded/`@put`/replace paths carry identical bounded JSON snapshots.
- **Allowed files unchanged:** `RhinoSourceScriptRuntime.kt`, `RhinoSourceScriptRuntimeTest.kt`, the existing chapter parser/service/template/put files and their focused tests, this audit and runtime overview. No unrelated source runtime redesign or schema changes.

### RUN-CONTEXT-003 amendment — preserve persistent Rhino lexical semantics

- **Finding from implementation review:** `legado-rhino/ScriptBindings.kt` explicitly keeps top-level declarations and injected bindings in the current `ScriptBindings`; `chainTo(parent, sharedGlobalState)` only redirects explicit `globalThis`/`global` to the source-shared object. Evaluating every source rule in a fresh child would therefore move top-level `var`/`let`/`const` declarations out of the persistent source `VarScope` and break existing cross-rule source state (`clearsSourceGlobalsUnderTheEvaluationLock`, lexical jsLib and mainJs tests). Parent-defined jsLib/mainJs functions also need the active request values to remain visible through their persistent lexical scope.
- **Corrected implementation shape:** keep the actual source rule and once-only `LEGADO_CRYPTO_COMPAT_JS`/jsLib/mainJs initialization on the existing persistent source scope. Snapshot and temporarily overlay request bindings plus bounded Rhino-native `book`/`chapter`/`title` objects on that scope for the duration of the serialized evaluation, then restore prior values (or delete newly introduced ones) in `finally`; never expose `bookJson`/`chapterJson` transport strings as JS variables. In parallel, create a per-evaluation child `ScriptBindings` chained to the persistent scope/shared handle. Use that child as the parent for dynamic source-header evaluation, login callback evaluation, `functionInvoker` fallback, and WebView `run` scope so nested paths share the exact active request context. Discard the child after the evaluation completes.
- This preserves both acceptance goals: no request Book/Chapter objects leak to later context-free evaluations, and the established per-source lexical/global semantics remain unchanged. This amendment supersedes any interpretation that the top-level source rule itself should execute in a fresh child.

### RUN-CONTEXT-003 Book projection schema clarification

- Pinned `Book` at `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9` exposes `bookUrl`, `origin`, `originName` and `name` as the fields available from this caller. It does not define `sourceId` or `sourceName` properties.
- Therefore the chapter-content Book snapshot must use only the four pinned, actually-known fields (`bookUrl`, `origin`, `originName`, `name`). Do not add Badcat-only `sourceId`/`sourceName` aliases to the JS Book object; `origin` and `originName` already carry the source identity. This narrows the existing registered allowlist task and supersedes the later alias addition.

### RUN-CONTEXT-003 implementation result

- **Implementation code/test snapshot:** `4f9577e423490844fc070704043e2379c38075f9` (after persistent-scope correction and removal of the duplicate service fixture). Documentation-only review snapshots followed at `dd501c928ab3e86886b5315b7c4d75f371f86961` and `c3cd0227565f357ffccf30e21f891022b0a0616f`. The branch includes the following implementation/test commits: `32c24f13206cd33e55333d01aad8dbc5a65c9b03`, `305e0615a443d9b547a93a0569e2186d48542676`, `bf79b0a5c791bdc33711fc8643cad053d3c86928`, `1212d2795693ec8c80dda10331ad93106f192caa`, `afb904dfd5f6546fcfb7988d49bf94147ef7fd09`, `81c50e45d4b4db989c07b63bbc54c753056ce5f0`, `c1fce53ce3955c301511833347e67eb2f93f81a8`, `154ddcf541bfe49de204835020990b7e70753c69`, plus focused regression commits.
- `createWebViewRunScope` now matches pinned `WebJsExtensions.run` semantics: `result` is null, `src` is current content, page preserves its incoming number/string type, and inherited book/chapter/title/chapters/nextChapterUrl/rssArticle/fromBookInfo/paragraph values are not overwritten when no snapshot is supplied.
- `SourceChapterContentService` now serializes bounded caller-known snapshots: Book uses only pinned `Book` keys `bookUrl`, `origin`, `originName`, `name`; Chapter uses the actual known `BookChapter` fields `url`, `title`, `baseUrl`, `bookUrl`, `index`, `isVip`, `isPay`, `tag`. No author, cover, intro, TOC or Badcat-only sourceId/sourceName fields are fabricated.
- `CssChapterContentParser` carries the same JSON context into direct `@js`/`javascript:` rules, embedded templates, `@put` assignments and `replaceRegex` scripts. `LegadoEmbeddedRuleTemplate` and `LegadoPutRule` merge the supplied extra bindings without replacing their own result/baseUrl/key/page values.
- `RhinoSourceScriptRuntime` excludes `bookJson`/`chapterJson` transport keys from JavaScript variables; parses the bounded snapshots into Rhino-native `book`/`chapter` objects and sets chapter `title`; snapshots and restores request bindings in `finally`; and retains the persistent source VarScope for actual rule execution so existing top-level source globals and jsLib/mainJs declarations keep their established lifetime. A per-evaluation child scope is used as the active parent for dynamic source-header evaluation, login callbacks, `functionInvoker` fallback and WebView `run` callbacks. This avoids request Book/Chapter leakage without breaking persistent `var`/`let`/`const` state.
- Regression coverage now includes: result-null/src-current-content and inherited WebView run context; bounded JSON size/depth/node limits; a real `RhinoSourceScriptRuntime.evaluate` reading `book.name`/`chapter.title`; later context-free evaluation proving no request object leakage while source globals persist; dynamic WebView headers reading the same Book/Chapter context; service-level exact snapshot keys; and parser-level equality of context across direct, embedded, `@put` and replacement JS paths.
- **Validation:** source and test diff review only. Tests are authored but not run; no CI/build/device validation started. The exact HEAD above has no workflow run. RUN-CONTEXT-003 is IMPLEMENTED_PENDING_VALIDATION; WEBVIEW-CORE-018 remains IN PROGRESS / NOT ACCEPTED.
- Duplicate-test cleanup: removed the earlier overlapping service fixture and retained `chapterScriptRuntimeReceivesOnlyKnownBookAndChapterSnapshots`, which asserts the exact pinned Book and BookChapter key sets and their known values.
- **Exact-HEAD workflow status:** no workflow run is attached to the current documentation/code branch snapshot; no test, build, CI or device validation was started in this review.


### 2026-12-06 — final source-level WebView review reconciliation

- **Reviewed code snapshot:** `6fa0800261f82d1f7ca37afb2e0c31782e7198b4`.
- Re-scanned all production Kotlin WebView/browser/CAPTCHA entry points: the only two explicit `onReceivedSslError` overrides (`AndroidSourceWebViewHost` and `SourceBrowserActivity`) call `cancel()`; no production `.proceed()` call remains. The earlier review statement that the TLS trust-policy difference was still unresolved is superseded by TLS-001. The deliberate divergence remains: Badcat rejects invalid certificates while pinned BackstageWebView proceeds on an active request.
- Rechecked the native bridge ABI: 94 `@JavascriptInterface` methods; all 94 have a leading String capability argument. The shared constant-time validator is used by Java/source/cache/basic interfaces. This is source-level evidence only; Android cross-origin iframe execution has not been device-verified, and the authorized three-category workflow intentionally contains no device matrix.
- Rechecked request-header integration: background extraction, interactive dialog initial navigation, cookie-synchronized navigation replay, legacy openBrowser/awaitBrowser, CAPTCHA WebView and source-photo paths use the shared additional-header policy (with the replay/photo-specific Cookie handling). The replay path removes Cookie only after CookieManager synchronization.
- Rechecked focused workflow selection: `:integration-contract:test` includes the parser/service context tests; the restricted app test selection includes `RhinoSourceScriptRuntimeTest`, `SourceBrowserJavascriptBridgeTest`, `SourceBrowserApiAbiTest`, `SourceWebViewCookieHeaderTest` and `SourceWebViewInteractionCoordinatorTest`. The workflow remains `workflow_dispatch` only.
- No additional high-priority production defect affecting the ordinary BookSource WebView/login/extraction path was identified in this pass. Remaining differences are explicitly bounded: partial reader typography config; invalid-TLS rejection as an intentional security hardening divergence; no device-level iframe/TLS verification under the current validation authorization; `customButtonKey` duplicate-dialog suppression; native floating video/RSS UI and old declarative login-form UI are separate product/provider boundaries; image-folder picker and API 28 data-image save are not exact upstream parity. Do not expand these into unrelated product features or describe them as implemented.
- **Validation:** reviewed code snapshot `6fa0800261f82d1f7ca37afb2e0c31782e7198b4`; current branch HEAD after documentation reconciliation is `f2f9fc2e00e4e55de3fb8fe5972eb90203247f60` and has no workflow run. No tests/build/CI/device run was started. All authored tests remain unexecuted. Overall WEBVIEW-CORE-018 remains IMPLEMENTED_PENDING_VALIDATION / IN PROGRESS / NOT ACCEPTED.
