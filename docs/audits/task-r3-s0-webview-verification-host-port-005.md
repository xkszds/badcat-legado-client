# R3-S0-PLATFORM-WEBVIEW-VERIFY-005 — pinned source WebView / browser / CAPTCHA host-port closure

## Status

**Static source-gap slice complete; Stage-0 overall remains IN PROGRESS / NOT ACCEPTED.** This record is not an implementation, runtime, test, or compatibility acceptance.

## Immutable baseline

- Badcat repository: `xkszds/badcat-legado-client`
- Branch: `integration/legado-upstream-runtime`
- Start HEAD: `fda264ea5d1eaa81db66a900dd2aac50038014db`
- Pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`
- License baseline: GPL-3.0; preserve the existing license/source-attribution requirements.

## Goal

Close the Runtime-3.0 Stage-0 source and platform-boundary inventory for the pinned book-source APIs that need Android WebView or interactive verification. Determine the exact public method/overload surface, upstream lifecycle and result semantics, current Badcat host implementation boundary, and the typed HostPort contract needed before any production implementation is authorized.

## Pinned upstream evidence

1. `app/src/main/java/io/legado/app/help/JsExtensions.kt`, blob `f6808edd2a0d312e8bd13649935dea444cb82581`, 1,390 lines:
   - `webView` overloads at lines 279 and 291.
   - `webViewGetSource` overloads at lines 307, 310 and 317.
   - `webViewGetOverrideUrl` overloads at lines 342, 345 and 352.
   - `startBrowser` overloads at lines 399 and 403.
   - `startBrowserAwait` overloads at lines 412, 416 and 420.
   - `getVerificationCode` at line 442.
   These are six API families with overload/default-argument behavior; matching a method name alone is not sufficient.

2. `app/src/main/java/io/legado/app/help/http/BackstageWebView.kt`, blob `285f229ff2f9f00e7588b221a8543a2879bafe86`, 435 lines:
   - cancellable suspend result lifecycle at line 74;
   - UI-thread WebView creation/load path at line 113;
   - pooled WebView construction at line 150;
   - destroy/release path at line 180.
   The pinned implementation uses a pooled Android WebView, source request headers and source tag, UA normalization, optional HTML or URL loading, JS evaluation, cache-first behavior, source/override URL regex extraction, delay and timeout. Cancellation schedules WebView destruction on the UI thread. This is not equivalent to an ordinary HTTP GET or a JavaScript parser.

3. `app/src/main/java/io/legado/app/help/source/SourceVerificationHelp.kt`, blob `d15769767513ca23bdbcc633709a348ae09c5b08`, 401 lines:
   - verification flight timeout at line 156;
   - cancellable UI lock at line 189;
   - `getVerificationResult` at line 202;
   - UI launch / wait / result cleanup at line 284;
   - browser launch at line 348.
   The pinned path requires a non-null source and background thread, serializes interactive verification UI, supports same-source/same-target single-flight for browser refetch, propagates cancellation, waits for a user result, and distinguishes a returned response from a refetch request. Image CAPTCHA and browser verification use different UI entry points. The browser path carries source identity/type, URL, title, optional HTML, save/refetch flags and a result key.

4. Pinned `SourceNavigationUiTest.kt`, blob `1debac6fec8b1e19b38b55c5ae02cd6bb9e129e2`, verifies source navigation suppression and confirms that ordinary HTTP/source rule execution remains available while incidental source UI navigation is blocked. Its coverage is not a substitute for WebView extraction or CAPTCHA result tests.

## Current Badcat host evidence

- `app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt`, blob `6a00e649895c4c1d223b768c6b288632ec033de9`, 2,181 lines:
  - constructor at line 49;
  - `getWebViewUA()` at line 1311;
  - no declarations for `webView`, `webViewGetSource`, `webViewGetOverrideUrl`, `startBrowser`, `startBrowserAwait`, or `getVerificationCode`.
  The constructor has no typed WebView/browser/verification callback dependency. The presence of a UA getter does not implement WebView behavior.
- `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt`, blob `879d6ed978894b16271cf5207348176fd040eda7`:
  - runtime constructor at line 169;
  - `RhinoSafeSourceJavaExtensions` construction at line 285;
  - WebView UA is passed at line 454.
  The runtime exposes an allow-listed source helper and deliberately does not expose Android Context or WebView objects. No browser or verification HostPort is injected.
- Current repository tree has source login UI v2 classes, but no Badcat `WebViewActivity` / source verification activity equivalent to the pinned interactive browser and image-CAPTCHA flows. Existing WebView cookie/purification tests cover separate host behavior and do not prove the six source-runtime API families above.

## Static conclusion

**Confirmed compatibility gap:** the Badcat source-script runtime currently has no implementation for the six pinned WebView/browser/CAPTCHA API families. `getWebViewUA()` is present, but it only returns a UA string. Existing HTTP, cookie, login UI v2, file and archive helpers do not replace these APIs. Do not silently return empty strings, fake success, or route them through ordinary HTTP.

**Dynamic status:** not tested in this task. No source runtime call, WebView, interactive browser, CAPTCHA UI, cancellation, cookie integration or real source was executed.

## Typed boundary required for the next implementation task

The implementation task must be separately preregistered after this source inventory. The intended boundary is typed and narrow:

- A headless WebView execution port for the three WebView API families, preserving input HTML/URL/JS, source headers/tag, UA, cache-first, extraction regex, override regex, delay, timeout, response URL/body, UI-thread confinement, pooled-resource release and cancellation.
- An interactive source-verification port for `startBrowser`, `startBrowserAwait` and `getVerificationCode`, preserving source identity/type, browser title/URL/optional HTML, refetch-after-success, response URL/body, user-entered CAPTCHA value, UI serialization/single-flight, result timeout and cancellation.
- Rhino receives only typed results and callable methods; it must never receive Android `Context`, Activity, WebView, CookieManager, arbitrary reflection, or a broad UI object.
- Host cookie/header/UA integration must reuse the existing source transport and source identity. UI suppression must be checked at the same semantic boundary as the pinned `canOpenSourceUi` behavior.
- The host must explicitly model unsupported/error/cancelled states. It must not convert a missing provider into an empty response or a successful verification.

## Allowed files for this Stage-0 slice

- Add this audit note.
- Update `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- Read pinned upstream and current Badcat source/test/manifest files as evidence only.

## Exclusions

- No production or test source edits.
- No Gradle/dependency/module/manifest/schema/database/UI product changes.
- No test, build, CI, emulator, device, WebView or live-source execution.
- No change to the pinned Legado SHA, product UI/Reader scope, or any parent acceptance gate.
- No Stage-1 GO and no full Legado compatibility claim.

## Result / next action

This slice confirms the host API gap and identifies the upstream lifecycle contracts and typed port responsibilities. Next, finish the remaining Stage-0 closure review of the complete BackstageWebView/WebViewActivity/VerificationCodeActivity/WebJsExtensions caller and lifecycle paths, then preregister the Runtime-3.0 boundary PoC/implementation task with an exact file allowlist. Stage-0 remains IN PROGRESS / NOT ACCEPTED; Stage-1 remains NO-GO; full pinned Legado compatibility remains NOT ESTABLISHED.

No CI was queried or audited for this task.


## Additional lifecycle closure from the pinned UI and WebView helpers

The remaining upstream implementation files were inspected at the same pinned SHA:

- `BackstageWebView.kt` (blob `285f229ff2f9f00e7588b221a8543a2879bafe86`):
  - `getStrResponse()` wraps a cancellable continuation in a 60-second default timeout; cancellation posts `destroy()` to the UI thread.
  - The background WebView comes from `WebViewPool.acquire(..., forBackground = true)`; JS is enabled by the pool and network images are blocked for this extraction path.
  - Source headers are normalized so User-Agent is placed in WebSettings and internal CookieJar/proxy headers are not forwarded as website headers. Source tag controls console logging and cookie persistence.
  - With HTML input it uses `loadDataWithBaseURL`; otherwise it loads the URL with additional headers. It sets `cacheMode` from `cacheFirst`.
  - Standard extraction evaluates supplied JS or `document.documentElement.outerHTML`; it waits/retries for a non-null JS result (up to the bounded retry loop), unescapes JSON and returns a `StrResponse`. Redirect tracking preserves a 302 prior-response shape.
  - Sniffer mode detects resource URLs via `sourceRegex` and navigation targets via `overrideUrlRegex`; it returns the matching URL and destroys/releases the pooled WebView. Stale/cancelled navigation contexts cannot own or use the WebView.
  - SSL callback behavior is explicit: proceed only while the request still owns the active WebView; cancel stale callbacks.
- `WebViewPool.kt` (blob `ea31fac447e2176c68f590413ff7e272730019d8`) is not merely an object cache: it separates background-capable instances from attached UI instances, resets JS interfaces/settings/clients/listeners on release, reloads a unique recycle URL before reuse, and periodically destroys idle instances.
- `WebViewActivity.kt` and `WebViewModel.kt` are the interactive browser flow. The Activity attaches the verification result key, loads source headers/UA and cookies, exposes a close/orientation JS bridge, supports back-stack cleanup, fullscreen video, download/image actions, optional source disabling/deletion, and releases the pooled WebView on destroy. The model distinguishes returning the existing verified HTML/URL from refetching the original URL without WebView; the latter is the `refetchAfterSuccess` branch.
- `VerificationCodeActivity.kt` / `VerificationCodeDialog.kt` are a separate image-CAPTCHA flow. The dialog loads the image with source-origin context, returns user-entered text through `SourceVerificationHelp.setResult`, and notifies the waiting operation on dismissal/cancel.
- `WebJsExtensions.kt` (blob `dd6532396b8f02e37376885aa2c6c1e430af1ad9`) is the web-page JavaScript bridge used by the interactive/browser and rule WebView paths. Its asynchronous `request` dispatcher supports `webViewAwait` and `webViewGetSourceAwait` among other operations. It is not a safe substitute for the source-runtime `java` helper and must not be injected wholesale into Rhino source scripts.
- Pinned UI evidence: `WebViewActivity.kt`, `WebViewModel.kt`, `VerificationCodeActivity.kt`, `VerificationCodeDialog.kt`, `WebJsExtensions.kt`, `WebViewPool.kt`, and `SourceNavigationUiTest.kt`. These define the lifecycle/result behavior that a host adapter must preserve; merely displaying a WebView is insufficient.

### Host-side implication

A future implementation needs two independent typed capabilities, not one broad Android object:

1. **Headless extraction:** a bounded, cancellable WebView executor returning a typed response (including final URL / redirect information), with pooled resource ownership and source cookie/header/UA context.
2. **Interactive verification:** an activity/result broker with distinct browser and image-CAPTCHA requests, source-scoped request identity, result URL/body, refetch decision, single-flight/serialization, cancellation and timeout cleanup.

The existing source login UI v2 service remains a separate login contract. It does not satisfy browser verification or image-CAPTCHA. The current branch has no matching source WebView/browser/verification Activity implementation, so no implementation can be inferred from the login UI.

**Caller caveat:** repository search found the pinned API declarations/help and the upstream navigation UI test, but no finite inventory of externally imported source scripts is possible from the app repository alone. Dynamic source scripts must be covered by API-contract tests and recorded source fixtures; absence of an in-repo caller is not evidence that a public source API is unused.
