## 1468 — Migrate Cronet engine, callbacks and shared transport integration

- Migrated pinned CronetHelper engine initialization/custom-host mapping, AbsCallBack/NewCallBack/OldCallback response and redirect handling, CallbackResult/CallbackStep, both upload providers, CronetUnavailableException and CronetInterceptor.
- Cronet now enters through an app-layer interceptor provider injected into the existing OkHttpSourceRequestClient. It reuses that per-proxy client's Dispatcher executor and CookieStore jar; it does not create another OkHttpClient. Proxy-scoped clients omit Cronet, and explicit dnsIp/connectTimeout requests stay on the OkHttp path because Cronet cannot honor those request-specific overrides.
- Made the source-cookie request tag and cookie-merge contract public across the app/integration-contract module boundary. Cronet request/redirect cookies use the same LegadoCookieStoreJar; response cookies are saved only when the existing CookieJar marker requests persistence.
- Added integration-contract regression source proving the Cronet provider receives the exact shared dispatcher executor/jar, is ordered before decompression, and is omitted from proxy clients. Test source has not been executed.
- Static source review only. No Cronet artifact download, Gradle compile/test, CI, APK or server action. AnalyzeUrl call-site closure and runtime execution/acceptance remain open; Stage 3 remains open.

## 1467 — Correct Cronet version BuildConfig string literals

- Corrected the Kotlin DSL escaping for the two Cronet BuildConfig string fields. The generated Java constants now receive quoted string literals, rather than embedded backslash characters.
- Static source review only. No Gradle/configuration execution, artifact download, tests, CI or APK. The Cronet loader and runtime remain unverified.

## 1466 — Migrate the pinned Cronet 152 dynamic native-loader adaptation

- Added the exact pinned Cronet 152 bytecode adaptation task. It checks the official `cronet_impl_native_java.jar` SHA-256 before patching only the two Cronet native library load call sites; it leaves the original downloaded JAR untouched and delays the loaded flag until successful completion.
- Added the pinned Cronet Loader implementation and host lifecycle facade, using the app module's generated BuildConfig version fields and the already-installed AppConfig context. The app dependency graph now includes the six unmodified Cronet Java JARs plus the adapted native implementation JAR, and release shrinker rules preserve Cronet reflective/JNI entry points.
- The adaptation task depends on the explicit artifact bootstrap task; it is not attached directly to preBuild or CI. The first normal compile that resolves Cronet runtime dependencies will provision the pinned artifacts.
- Static source review only. No artifact download, Gradle execution, test, CI, APK or server action. CronetHelper/engine initialization, callback and upload providers, CronetInterceptor, shared per-proxy client/CookieStore integration and AnalyzeUrl call sites remain open. Stage 3 remains open.

## 1465 — Restore pinned AppConfig Cronet switch and custom-host map

- Added the pinned `AppConfig.isCronet` preference lookup and the `customHosts/hostMap` JSON facade over the existing default SharedPreferences keys. Values are read on demand, so switching Cronet or editing host mappings does not leave a stale process cache.
- Added Android regression source for default-preference persistence, String/List host-map values and immediate preference changes. This supplies the real host configuration contract required by the upcoming Cronet interceptor/helper migration.
- Static source review only. No Gradle/instrumentation execution, CI, APK, artifact download or server action. Cronet runtime/loader/interceptor/callback integration remains open; Stage 3 remains open.

## 1464 — Pin Cronet 152 artifact acquisition and reconcile HTTP helper coverage

- Audited pinned `OkHttpUtils.kt` against current main. Request.Builder query/form/multipart/JSON/header helpers and ResponseBody text/BOM/charset/ZIP helpers are already present with regression sources. `SharedHttpHelperAdapter` already exposes live caller-owned Response/ResponseBody, StrResponse, raw bytes and live InputStream over the single shared transport; added regression coverage for `newCallResponse()` and `newCallResponseBody()`. No duplicate helper implementation or second OkHttpClient was added.
- Pinned `CronetVersion=152.0.7977.54` and `CronetMainVersion=152.0.0.0`; added explicit artifact acquisition for seven Java JARs and five ABIs, plus the pinned upstream ABI MD5 manifest. The task verifies required artifacts and regenerates the manifest; it is not attached to `preBuild`.
- Static source review only. No artifact downloads, Gradle tests/build, CI, APK or server action. Cronet runtime classes, dynamic loader adaptation, interceptor/callback chain, shared-client integration and AnalyzeUrl call-site closure remain open. Stage 3 remains open.

## 1463 — Close an owned response if coroutine cancellation wins handoff dispatch

- Hardened the caller-owned response handoff with the cancellable-continuation `onCancellation` callback. If the coroutine is cancelled after the response is resumed but before the caller receives it, the transferred handle is closed instead of leaking the live response body/socket.
- Removed an unused response reference from the handoff path; cancellation while waiting for headers still cancels the active Call, and the callback closes a response that arrives after cancellation.
- Static source review only. No Gradle/test/CI/APK/server action; the existing lifecycle regression sources remain unexecuted.

## 1462 — Add raw byte and caller-owned InputStream APIs

- Added `newCallByteArray()` over the live response owner; it consumes raw entity bytes and closes the response in all cases.
- Added `newCallInputStream()` and `OwnedResponseInputStream`; the stream remains backed by the live OkHttp body, `close()` releases its response owner, and `cancel()` aborts the underlying Call.
- Added adapter regression source for byte and streaming consumption through `executeOwned()`, proving these paths do not fall back to decoded snapshots. Test source is not executed; no Gradle/CI/APK/server action.
- Remaining: compare and complete the full pinned byte/stream/ResponseBody helper ABI and AnalyzeUrl call sites; migrate Cronet runtime artifacts/loader/init. Stage 3 remains open.

