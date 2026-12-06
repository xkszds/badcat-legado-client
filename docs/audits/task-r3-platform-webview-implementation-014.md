# R3-PLATFORM-WEBVIEW-IMPLEMENT-014 — Implementation and CI audit

- Date: 2026-12-05
- Branch: `integration/legado-upstream-runtime`
- Current production-code snapshot SHA: `ed2b1067881b987960a08cd224001f8a1e4f4b85`
- Pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`
- Status: **CORE IMPLEMENTATION MOSTLY COMPLETE / EXACT CODE-SHA CI QUEUED / NOT ACCEPTED**
- Scope: WebView extraction, source browser, browser-await/refetch, image CAPTCHA, response ABI and lifecycle only. Stage-0/Stage-1 and full Legado compatibility remain unchanged.

## Implementation delivered

1. Typed `SourceWebViewHostPort` requests/responses, HTTP(S)-only URL validation through OkHttp `HttpUrl`, bounded HTML/JS/header/cookie/delay/timeout inputs and regex validation.
2. `AndroidSourceWebViewHost`: main-thread-only WebView ownership; background-thread entry; cache-first; source UA and request headers; multi-pair Cookie header split into sequential `CookieManager.setCookie` calls and flush; HTML or URL load; JavaScript evaluation; bounded JS retries; default no-JS delay; source-resource and override-navigation capture; redirect metadata; timeout/cancellation/error cleanup; stale SSL callbacks are cancelled while active owned callbacks follow the pinned Legado proceed behavior.
3. `RhinoSafeSourceJavaExtensions`: all pinned overloads for `webView`, `webViewGetSource`, `webViewGetOverrideUrl`, plus `startBrowser`, `startBrowserAwait`, and `getVerificationCode`; bridge remains typed and does not expose Android objects.
4. Browser/CAPTCHA Activities carry source identity, source type, headers, UA and cookies; return page response vs refetch distinctly; cookie updates are imported with the pinned domain-bucket persistence policy; Activities release their WebViews and report cancel/destroy.
5. Interactive coordinator serializes browser-await and CAPTCHA UI, coalesces same-source/type/origin refetchable browser verification, returns Refetch to followers, retries ownership after owner cancellation, and cleans result-key waiters.
6. Added the pinned `io.legado.app.help.http.StrResponse` ABI shim so `startBrowserAwait` returns the expected object rather than a local DTO; redirect prior-response and HTTP metadata projection are retained.
7. Added context-scoped source-navigation suppression policy and wired it through the factory/runtime without globally blocking unrelated operations.

## Files changed

- `app/src/main/java/app/badcat/client/runtime/SourceWebViewHostPort.kt`
- `app/src/main/java/app/badcat/client/runtime/AndroidSourceWebViewHost.kt`
- `app/src/main/java/app/badcat/client/runtime/AndroidSourceWebViewCookieSync.kt`
- `app/src/main/java/app/badcat/client/runtime/SourceWebViewCookieHeader.kt`
- `app/src/main/java/app/badcat/client/runtime/SourceWebViewInteractionCoordinator.kt`
- `app/src/main/java/app/badcat/client/runtime/SourceNavigationPolicy.kt`
- `app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt`
- `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt`
- `app/src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt`
- `app/src/main/java/app/badcat/client/SourceBrowserActivity.kt`
- `app/src/main/java/app/badcat/client/SourceVerificationCodeActivity.kt`
- `app/src/main/java/io/legado/app/help/http/StrResponse.kt`
- `app/src/main/AndroidManifest.xml`
- `app/src/test/kotlin/app/badcat/client/runtime/RhinoSourceWebViewExtensionsTest.kt`
- `app/src/test/kotlin/app/badcat/client/runtime/SourceWebViewInteractionCoordinatorTest.kt`
- `app/src/test/kotlin/app/badcat/client/runtime/SourceNavigationPolicyTest.kt`
- `app/src/test/kotlin/app/badcat/client/runtime/SourceWebViewCookieHeaderTest.kt`
- `app/src/androidTest/kotlin/app/badcat/client/runtime/AndroidSourceWebViewHostInstrumentedTest.kt`

## Focused test coverage added (not yet executed)

- Unit: overload defaults/cache/delay/regex mapping; browser start and await; response vs refetch; exact `StrResponse` object and redirect chain; CAPTCHA source context; source UI suppression; browser single-flight; cancellation retry; interactive UI serialization; unsafe URL/input bounds.
- Android instrumentation: actual WebView HTML+JS extraction and cookie sync; matching resource URL capture via local HTTP fixture; override-navigation capture; caller cancellation cleanup.
- **Not run locally or on CI yet.** Android provider/device behavior, instrumentation outcomes and build compatibility remain unverified until the exact-HEAD workflows finish.

## GitHub Actions queue audit

Snapshot time: 2026-12-05 (UTC).
- Production code snapshot: `ed2b1067881b987960a08cd224001f8a1e4f4b85`.
- Exact CI trigger commit: `36684b84b3e167346d0d766a4363c69070931344` (documentation-only commit; production/test files are unchanged from the code snapshot).
- Queried newest-first across pages 1–5, 100 records per page; 500 run records inspected.
- 156 runs were queued/in progress at this snapshot: 153 stale runs on superseded SHAs and 3 current-code-snapshot runs.
- Stale runs by workflow: Pinned upstream Room and model persistence contracts: 51; Android debug build: 52; HtmlUnit SlotMap API 28 compatibility source PoC: 50.

Current code-snapshot CI:
- Pinned upstream Room and model persistence contracts: run #346, ID `47461463191`, SHA `36684b84b3e167346d0d766a4363c69070931344`, status `queued`
- HtmlUnit SlotMap API 28 compatibility source PoC: run #332, ID `47461463233`, SHA `36684b84b3e167346d0d766a4363c69070931344`, status `queued`
- Android debug build: run #5014, ID `47461463263`, SHA `36684b84b3e167346d0d766a4363c69070931344`, status `queued`

### Stale runs — cancellation blocked

The 153 pending runs below are superseded and should be cancelled, but **none has been cancelled**. The GitHub connector available in this session exposes Actions reads but no Actions cancel/write operation. The authorized Ubuntu VM `VM-0-5-ubuntu` was checked: `gh` is not installed and neither `GH_TOKEN` nor `GITHUB_TOKEN` is present. Per `docs/required/00-MASTER-WORKFLOW.md`, this is recorded as **BLOCKED**, not as cancelled. No unauthenticated POST or fabricated cancellation result was attempted.

### Pinned upstream Room and model persistence contracts — 51 stale pending runs
  - run #345 / ID `47461449540` / old SHA `cda0f0322453186afcff2fb708233a4505b6115f` / status `queued`
  - run #344 / ID `47461369093` / old SHA `ed2b1067881b987960a08cd224001f8a1e4f4b85` / status `queued`
  - run #343 / ID `47461279017` / old SHA `0f1cf603c678ae03d63bb83f83272bbcd5c46cde` / status `queued`
  - run #342 / ID `47460872041` / old SHA `292ad9e47abcaf77ed9c3dfaf530154ff0403a48` / status `queued`
  - run #341 / ID `47460853507` / old SHA `c3e49465af1748fc3f0e657cb24473caf5a93847` / status `queued`
  - run #340 / ID `47460816888` / old SHA `d47a734142e7829111426bcb39664cf81a98f933` / status `queued`
  - run #339 / ID `47460808161` / old SHA `d5bf56201ca7d50ff5ab4c86f26f1cd4f1e45c64` / status `queued`
  - run #338 / ID `47460799732` / old SHA `a16f78a0f1f3103c8f11ea24aa049bf40b7e3676` / status `queued`
  - run #337 / ID `47460789856` / old SHA `ac5c1c63c90c5d2d4bfea95b9a4b25f25b1c951b` / status `queued`
  - run #336 / ID `47460740013` / old SHA `0618053ae86e4bc5acbd46e47e5b088c72690ea9` / status `queued`
  - run #335 / ID `47460726071` / old SHA `71fcfa2778ca39b0bb02e57e219617d8215702a0` / status `queued`
  - run #334 / ID `47460720685` / old SHA `346e0571368cb95d3b0db8fa6bfe6194281c892f` / status `queued`
  - run #333 / ID `47460713898` / old SHA `8c8f5f12142c7363f95e5f56d422b23d037e4ad3` / status `queued`
  - run #332 / ID `47460703623` / old SHA `0257217894c01b82dfd6bb8dc4823041b3414a17` / status `queued`
  - run #331 / ID `47460694071` / old SHA `a47844e008fd9e55305bd86d105be57c34b48574` / status `queued`
  - run #330 / ID `47460684812` / old SHA `59910c158b4aa1e13ceedfec2c70ebe747ce1134` / status `queued`
  - run #329 / ID `47460676453` / old SHA `a4446bfe2538b0a4743285135044fca22bd1aa0d` / status `queued`
  - run #328 / ID `47460644341` / old SHA `e5a65970447ea9136f0eb14b05cd0568fdc138f4` / status `queued`
  - run #327 / ID `47460633578` / old SHA `ee42d51e8b51c36703f8b83a5746e89462d355f8` / status `queued`
  - run #326 / ID `47460622816` / old SHA `48c6fa9793f152ebd005ec3c95b8805ba0b5e0ab` / status `queued`
  - run #325 / ID `47460601588` / old SHA `ccde33b03a00fb8db047a192620ddbfc31e95b79` / status `queued`
  - run #324 / ID `47460591092` / old SHA `adcb10257636c9a8c5e01da5c5cdd36d46691372` / status `queued`
  - run #323 / ID `47460505881` / old SHA `20720837b76504938034e5fbb1eb6508259b2ebb` / status `queued`
  - run #322 / ID `47460474202` / old SHA `9647c46c11c6e3ebee5041871e382b14543e5c5b` / status `queued`
  - run #321 / ID `47460463603` / old SHA `820d71a0594027cb0748f0dac253469b2fedc562` / status `queued`
  - run #320 / ID `47460430389` / old SHA `5a4a6243e2a77b4ba1054b8f2a2178a684029486` / status `queued`
  - run #319 / ID `47460418388` / old SHA `303d7c4762f1c4d1c23e05a4c8dbfadd168ddf9b` / status `queued`
  - run #318 / ID `47460408276` / old SHA `19c8d2e942dfd3b575dbacf011838758d7341670` / status `queued`
  - run #317 / ID `47460393520` / old SHA `2bff02e7e785517fc409d6c0f0e8d950603f334f` / status `queued`
  - run #316 / ID `47460363718` / old SHA `0923ad9651025b9787eddf6e668925adce18317a` / status `queued`
  - run #315 / ID `47460347641` / old SHA `234b919cf078b082d04d16dd6da27c188752dd08` / status `queued`
  - run #314 / ID `47460137577` / old SHA `bf573b88a8ab1a9e2c073fff1e151b8647bcb378` / status `queued`
  - run #313 / ID `47460118916` / old SHA `b5f13427ef50bd59d5db8728b86a294692a80279` / status `queued`
  - run #312 / ID `47460114657` / old SHA `35293fd0d29424e3ae3816b6acd56ac1450cc7c4` / status `queued`
  - run #311 / ID `47460106209` / old SHA `a3883dcf954c55ad99228cfdeb73260727721e89` / status `queued`
  - run #310 / ID `47460100105` / old SHA `126d113c5870bfb869aba0d41725e2892b997025` / status `queued`
  - run #309 / ID `47460070543` / old SHA `62a0c7cf17a0f3f50645ada77377be8f2506f91b` / status `queued`
  - run #308 / ID `47460066476` / old SHA `36936773f6f7825a3c8d057cb647ef4e2252b60d` / status `queued`
  - run #307 / ID `47460044249` / old SHA `17a6d28120b384c72565802a05c2808bd61e66c0` / status `queued`
  - run #306 / ID `47460039405` / old SHA `45e8b3c46eb0bf68e704583b5b521b3dff44b783` / status `queued`
  - run #305 / ID `47460016760` / old SHA `fcfc506072e45ad6d3bb80ca197dcf13d9a88a41` / status `queued`
  - run #304 / ID `47459999614` / old SHA `dac7b63852b6c77d24422e06e776867c09bf9cfb` / status `queued`
  - run #303 / ID `47459954925` / old SHA `f18f05c1c59ee61c48196842b4cdb56ceca3c4d2` / status `queued`
  - run #302 / ID `47459950568` / old SHA `9bb4568f2d9f9b97318ffbd5e7c4047f2412bb78` / status `queued`
  - run #301 / ID `47459943590` / old SHA `74422dfb07cb783c47b20f729f4999e7c6a5c933` / status `queued`
  - run #300 / ID `47459924290` / old SHA `5edf1478ebcd2104672bff0b2841e2161c8b9d0b` / status `in_progress`
  - run #299 / ID `47459907620` / old SHA `b0c59bb38ed8a460f87d81366cd4887cbc934da2` / status `in_progress`
  - run #298 / ID `47459883598` / old SHA `685b5fbff544b6412fd607060ff71475b42b3801` / status `in_progress`
  - run #297 / ID `47459862146` / old SHA `81fec142e1cb97fbff63b1aafb89d6b64308fd6e` / status `in_progress`
  - run #296 / ID `47459826968` / old SHA `fb97781dfc8954a2c80bdf4752e116e527f0b215` / status `in_progress`
  - run #295 / ID `47459821941` / old SHA `77e8d1cbdf414a472d3d8df736c48caae77bd5fc` / status `in_progress`

### Android debug build — 52 stale pending runs
  - run #5013 / ID `47461449580` / old SHA `cda0f0322453186afcff2fb708233a4505b6115f` / status `queued`
  - run #5012 / ID `47461369089` / old SHA `ed2b1067881b987960a08cd224001f8a1e4f4b85` / status `queued`
  - run #5011 / ID `47461278970` / old SHA `0f1cf603c678ae03d63bb83f83272bbcd5c46cde` / status `queued`
  - run #5010 / ID `47460871998` / old SHA `292ad9e47abcaf77ed9c3dfaf530154ff0403a48` / status `queued`
  - run #5009 / ID `47460853519` / old SHA `c3e49465af1748fc3f0e657cb24473caf5a93847` / status `queued`
  - run #5008 / ID `47460816827` / old SHA `d47a734142e7829111426bcb39664cf81a98f933` / status `queued`
  - run #5007 / ID `47460808162` / old SHA `d5bf56201ca7d50ff5ab4c86f26f1cd4f1e45c64` / status `queued`
  - run #5006 / ID `47460797822` / old SHA `a16f78a0f1f3103c8f11ea24aa049bf40b7e3676` / status `queued`
  - run #5005 / ID `47460789857` / old SHA `ac5c1c63c90c5d2d4bfea95b9a4b25f25b1c951b` / status `queued`
  - run #5004 / ID `47460740096` / old SHA `0618053ae86e4bc5acbd46e47e5b088c72690ea9` / status `queued`
  - run #5003 / ID `47460726137` / old SHA `71fcfa2778ca39b0bb02e57e219617d8215702a0` / status `queued`
  - run #5002 / ID `47460720742` / old SHA `346e0571368cb95d3b0db8fa6bfe6194281c892f` / status `queued`
  - run #5001 / ID `47460713897` / old SHA `8c8f5f12142c7363f95e5f56d422b23d037e4ad3` / status `queued`
  - run #5000 / ID `47460703621` / old SHA `0257217894c01b82dfd6bb8dc4823041b3414a17` / status `queued`
  - run #4999 / ID `47460694067` / old SHA `a47844e008fd9e55305bd86d105be57c34b48574` / status `queued`
  - run #4998 / ID `47460684693` / old SHA `59910c158b4aa1e13ceedfec2c70ebe747ce1134` / status `queued`
  - run #4997 / ID `47460676627` / old SHA `a4446bfe2538b0a4743285135044fca22bd1aa0d` / status `queued`
  - run #4996 / ID `47460644251` / old SHA `e5a65970447ea9136f0eb14b05cd0568fdc138f4` / status `queued`
  - run #4995 / ID `47460633566` / old SHA `ee42d51e8b51c36703f8b83a5746e89462d355f8` / status `queued`
  - run #4994 / ID `47460622690` / old SHA `48c6fa9793f152ebd005ec3c95b8805ba0b5e0ab` / status `queued`
  - run #4993 / ID `47460601630` / old SHA `ccde33b03a00fb8db047a192620ddbfc31e95b79` / status `queued`
  - run #4992 / ID `47460591151` / old SHA `adcb10257636c9a8c5e01da5c5cdd36d46691372` / status `queued`
  - run #4991 / ID `47460505793` / old SHA `20720837b76504938034e5fbb1eb6508259b2ebb` / status `queued`
  - run #4990 / ID `47460474170` / old SHA `9647c46c11c6e3ebee5041871e382b14543e5c5b` / status `queued`
  - run #4989 / ID `47460463755` / old SHA `820d71a0594027cb0748f0dac253469b2fedc562` / status `queued`
  - run #4988 / ID `47460430504` / old SHA `5a4a6243e2a77b4ba1054b8f2a2178a684029486` / status `queued`
  - run #4987 / ID `47460418344` / old SHA `303d7c4762f1c4d1c23e05a4c8dbfadd168ddf9b` / status `queued`
  - run #4986 / ID `47460408115` / old SHA `19c8d2e942dfd3b575dbacf011838758d7341670` / status `queued`
  - run #4985 / ID `47460393516` / old SHA `2bff02e7e785517fc409d6c0f0e8d950603f334f` / status `queued`
  - run #4984 / ID `47460363943` / old SHA `0923ad9651025b9787eddf6e668925adce18317a` / status `queued`
  - run #4983 / ID `47460347616` / old SHA `234b919cf078b082d04d16dd6da27c188752dd08` / status `queued`
  - run #4982 / ID `47460137321` / old SHA `bf573b88a8ab1a9e2c073fff1e151b8647bcb378` / status `queued`
  - run #4981 / ID `47460119023` / old SHA `b5f13427ef50bd59d5db8728b86a294692a80279` / status `queued`
  - run #4980 / ID `47460114851` / old SHA `35293fd0d29424e3ae3816b6acd56ac1450cc7c4` / status `queued`
  - run #4979 / ID `47460106129` / old SHA `a3883dcf954c55ad99228cfdeb73260727721e89` / status `queued`
  - run #4978 / ID `47460100167` / old SHA `126d113c5870bfb869aba0d41725e2892b997025` / status `queued`
  - run #4977 / ID `47460070488` / old SHA `62a0c7cf17a0f3f50645ada77377be8f2506f91b` / status `queued`
  - run #4976 / ID `47460066639` / old SHA `36936773f6f7825a3c8d057cb647ef4e2252b60d` / status `queued`
  - run #4975 / ID `47460044025` / old SHA `17a6d28120b384c72565802a05c2808bd61e66c0` / status `queued`
  - run #4974 / ID `47460039715` / old SHA `45e8b3c46eb0bf68e704583b5b521b3dff44b783` / status `queued`
  - run #4973 / ID `47460016588` / old SHA `fcfc506072e45ad6d3bb80ca197dcf13d9a88a41` / status `queued`
  - run #4972 / ID `47459999516` / old SHA `dac7b63852b6c77d24422e06e776867c09bf9cfb` / status `queued`
  - run #4971 / ID `47459954874` / old SHA `f18f05c1c59ee61c48196842b4cdb56ceca3c4d2` / status `queued`
  - run #4970 / ID `47459950661` / old SHA `9bb4568f2d9f9b97318ffbd5e7c4047f2412bb78` / status `queued`
  - run #4969 / ID `47459943565` / old SHA `74422dfb07cb783c47b20f729f4999e7c6a5c933` / status `queued`
  - run #4968 / ID `47459924557` / old SHA `5edf1478ebcd2104672bff0b2841e2161c8b9d0b` / status `queued`
  - run #4967 / ID `47459907647` / old SHA `b0c59bb38ed8a460f87d81366cd4887cbc934da2` / status `in_progress`
  - run #4966 / ID `47459883576` / old SHA `685b5fbff544b6412fd607060ff71475b42b3801` / status `in_progress`
  - run #4965 / ID `47459862420` / old SHA `81fec142e1cb97fbff63b1aafb89d6b64308fd6e` / status `in_progress`
  - run #4964 / ID `47459826057` / old SHA `fb97781dfc8954a2c80bdf4752e116e527f0b215` / status `in_progress`
  - run #4963 / ID `47459821897` / old SHA `77e8d1cbdf414a472d3d8df736c48caae77bd5fc` / status `in_progress`
  - run #4962 / ID `47459796339` / old SHA `fdc510e8909c7f28bdafb050cb53e87564ef7a35` / status `in_progress`

### HtmlUnit SlotMap API 28 compatibility source PoC — 50 stale pending runs
  - run #331 / ID `47461449548` / old SHA `cda0f0322453186afcff2fb708233a4505b6115f` / status `queued`
  - run #330 / ID `47461369191` / old SHA `ed2b1067881b987960a08cd224001f8a1e4f4b85` / status `queued`
  - run #329 / ID `47461278958` / old SHA `0f1cf603c678ae03d63bb83f83272bbcd5c46cde` / status `queued`
  - run #328 / ID `47460871984` / old SHA `292ad9e47abcaf77ed9c3dfaf530154ff0403a48` / status `queued`
  - run #327 / ID `47460853529` / old SHA `c3e49465af1748fc3f0e657cb24473caf5a93847` / status `queued`
  - run #326 / ID `47460816836` / old SHA `d47a734142e7829111426bcb39664cf81a98f933` / status `queued`
  - run #325 / ID `47460808147` / old SHA `d5bf56201ca7d50ff5ab4c86f26f1cd4f1e45c64` / status `queued`
  - run #324 / ID `47460797826` / old SHA `a16f78a0f1f3103c8f11ea24aa049bf40b7e3676` / status `queued`
  - run #323 / ID `47460789867` / old SHA `ac5c1c63c90c5d2d4bfea95b9a4b25f25b1c951b` / status `queued`
  - run #322 / ID `47460739993` / old SHA `0618053ae86e4bc5acbd46e47e5b088c72690ea9` / status `queued`
  - run #321 / ID `47460726061` / old SHA `71fcfa2778ca39b0bb02e57e219617d8215702a0` / status `queued`
  - run #320 / ID `47460720680` / old SHA `346e0571368cb95d3b0db8fa6bfe6194281c892f` / status `queued`
  - run #319 / ID `47460713900` / old SHA `8c8f5f12142c7363f95e5f56d422b23d037e4ad3` / status `queued`
  - run #318 / ID `47460703629` / old SHA `0257217894c01b82dfd6bb8dc4823041b3414a17` / status `queued`
  - run #317 / ID `47460694183` / old SHA `a47844e008fd9e55305bd86d105be57c34b48574` / status `queued`
  - run #316 / ID `47460684781` / old SHA `59910c158b4aa1e13ceedfec2c70ebe747ce1134` / status `queued`
  - run #315 / ID `47460676452` / old SHA `a4446bfe2538b0a4743285135044fca22bd1aa0d` / status `queued`
  - run #314 / ID `47460644232` / old SHA `e5a65970447ea9136f0eb14b05cd0568fdc138f4` / status `queued`
  - run #313 / ID `47460633553` / old SHA `ee42d51e8b51c36703f8b83a5746e89462d355f8` / status `queued`
  - run #312 / ID `47460622687` / old SHA `48c6fa9793f152ebd005ec3c95b8805ba0b5e0ab` / status `queued`
  - run #311 / ID `47460601557` / old SHA `ccde33b03a00fb8db047a192620ddbfc31e95b79` / status `queued`
  - run #310 / ID `47460591111` / old SHA `adcb10257636c9a8c5e01da5c5cdd36d46691372` / status `queued`
  - run #309 / ID `47460505788` / old SHA `20720837b76504938034e5fbb1eb6508259b2ebb` / status `queued`
  - run #308 / ID `47460474250` / old SHA `9647c46c11c6e3ebee5041871e382b14543e5c5b` / status `queued`
  - run #307 / ID `47460463542` / old SHA `820d71a0594027cb0748f0dac253469b2fedc562` / status `queued`
  - run #306 / ID `47460430364` / old SHA `5a4a6243e2a77b4ba1054b8f2a2178a684029486` / status `queued`
  - run #305 / ID `47460418363` / old SHA `303d7c4762f1c4d1c23e05a4c8dbfadd168ddf9b` / status `queued`
  - run #304 / ID `47460408124` / old SHA `19c8d2e942dfd3b575dbacf011838758d7341670` / status `queued`
  - run #303 / ID `47460393614` / old SHA `2bff02e7e785517fc409d6c0f0e8d950603f334f` / status `queued`
  - run #302 / ID `47460363777` / old SHA `0923ad9651025b9787eddf6e668925adce18317a` / status `queued`
  - run #301 / ID `47460347694` / old SHA `234b919cf078b082d04d16dd6da27c188752dd08` / status `queued`
  - run #300 / ID `47460137241` / old SHA `bf573b88a8ab1a9e2c073fff1e151b8647bcb378` / status `queued`
  - run #299 / ID `47460119065` / old SHA `b5f13427ef50bd59d5db8728b86a294692a80279` / status `queued`
  - run #298 / ID `47460114847` / old SHA `35293fd0d29424e3ae3816b6acd56ac1450cc7c4` / status `queued`
  - run #297 / ID `47460106191` / old SHA `a3883dcf954c55ad99228cfdeb73260727721e89` / status `queued`
  - run #296 / ID `47460100039` / old SHA `126d113c5870bfb869aba0d41725e2892b997025` / status `queued`
  - run #295 / ID `47460070553` / old SHA `62a0c7cf17a0f3f50645ada77377be8f2506f91b` / status `queued`
  - run #294 / ID `47460066640` / old SHA `36936773f6f7825a3c8d057cb647ef4e2252b60d` / status `queued`
  - run #293 / ID `47460044788` / old SHA `17a6d28120b384c72565802a05c2808bd61e66c0` / status `queued`
  - run #292 / ID `47460039470` / old SHA `45e8b3c46eb0bf68e704583b5b521b3dff44b783` / status `queued`
  - run #291 / ID `47460016647` / old SHA `fcfc506072e45ad6d3bb80ca197dcf13d9a88a41` / status `queued`
  - run #290 / ID `47459999517` / old SHA `dac7b63852b6c77d24422e06e776867c09bf9cfb` / status `queued`
  - run #289 / ID `47459954924` / old SHA `f18f05c1c59ee61c48196842b4cdb56ceca3c4d2` / status `in_progress`
  - run #288 / ID `47459950602` / old SHA `9bb4568f2d9f9b97318ffbd5e7c4047f2412bb78` / status `in_progress`
  - run #287 / ID `47459943588` / old SHA `74422dfb07cb783c47b20f729f4999e7c6a5c933` / status `in_progress`
  - run #286 / ID `47459924405` / old SHA `5edf1478ebcd2104672bff0b2841e2161c8b9d0b` / status `in_progress`
  - run #285 / ID `47459908061` / old SHA `b0c59bb38ed8a460f87d81366cd4887cbc934da2` / status `in_progress`
  - run #284 / ID `47459883612` / old SHA `685b5fbff544b6412fd607060ff71475b42b3801` / status `in_progress`
  - run #280 / ID `47459796410` / old SHA `fdc510e8909c7f28bdafb050cb53e87564ef7a35` / status `in_progress`
  - run #279 / ID `47459784382` / old SHA `f1ae65fd2bd894a44a643a1250abbdebbe600564` / status `in_progress`

## Acceptance and next gate

- Core implementation is mostly complete, not fully verified.
- Wait for the three current-code-snapshot workflows; inspect exact jobs/steps/logs/artifacts and Android instrumentation output.
- If a build or focused test fails, fix only within the registered allowlist, then use one consolidated commit and re-check the queue.
- Cancellation of stale runs remains blocked until an authorized GitHub Actions write path or authenticated CLI becomes available.
- No APK is declared release-ready; no full Legado compatibility claim; no Stage-0/Stage-1 promotion.


## 2026-12-05 follow-up — timeout boundary, cookie fail-closed behavior, and remaining upstream APIs

- Timeout fix: AndroidSourceWebViewHost.execute now wraps both webViewMutex acquisition and the UI-thread WebView operation in the same request timeout (withSourceWebViewLock). A deterministic unit regression test holds the mutex and asserts the queued request times out before entering its block. This closes the previous gap where mutex queue time was outside the timeout budget.
- Cookie parser hardening: parseSourceWebViewCookiePairs now preserves embedded = characters, validates cookie token names and control characters, rejects malformed segments instead of silently dropping them, and caps the header at 128 pairs. Empty headers remain a no-op.
- CookieManager result handling: each asynchronous CookieManager.setCookie callback is checked. A rejected cookie or synchronous error stops the sequence and fails the extraction/browser flow; WebView loading no longer proceeds as if cookie synchronization succeeded. The browser Activity surfaces the failure and completes an awaiting browser ticket exceptionally.
- Real Android host instrumentation workflow: .github/workflows/android-build.yml now invokes :app:connectedDebugAndroidTest with AndroidSourceWebViewHostInstrumentedTest selected after the existing API 28 and API 35 provider probes. The provider probe itself is not counted as host-test evidence.
- Upstream API audit uncovered unresolved entry points: pinned JsExtensions.kt defines openUrl(String), openUrl(String, String?), and four showBrowser overloads (url, optional html, optional preloadJs, optional config). SourceLoginJsExtensions overrides showBrowser and displays BottomWebViewDialog with bookType and customButtonKey. The Badcat RhinoSafeSourceJavaExtensions currently has no openUrl or showBrowser methods, and RhinoSourceScriptRuntime does not inject the upstream login extension. BottomWebViewDialog preload-JS injection and JSON config/bottom-sheet behavior are not represented by the current full-screen SourceBrowserActivity. These are explicit compatibility blockers; do not claim full WebView/JS API parity until implemented or proven equivalent.
- Current validation: the instrumentation workflow change was first pushed at 938c0f3a2ae041fe9b5a630e8ecbed4fe47120f0 (Android debug build #5028); subsequent cookie hardening commits superseded that SHA. The current branch head at this audit update must be re-read; no passing CI or API 28/35 host instrumentation result is claimed for the follow-up changes.
- Status: CORE IMPLEMENTATION MOSTLY COMPLETE / FOLLOW-UP FIXES UNVERIFIED / NOT ACCEPTED. showBrowser, openUrl, login-extension wiring, and bottom-sheet config/preload semantics remain open.

## 2026-12-05 exact-HEAD CI failure follow-up

- Current branch HEAD at review: `448431987c899f251c033037c50124560d61d665`; Android debug run #5034 / `47508697301` concluded **failure**. The `cancel-duplicates` job succeeded; the `assemble-debug` job failed.
- Confirmed compile blocker from job log: `SourceVerificationCodeActivity.kt:108:13 No value passed for parameter 'onComplete'`. The activity called `setSourceWebViewCookies` using the old trailing-lambda form after the helper added a required `onFailure` callback. This is a host compile error, not a source-site or emulator failure.
- The unit-suite, API 28/API 35 instrumentation and APK steps were consequently not validated; the instrumentation attempts also failed at the same Kotlin compile error before their tests could execute. APK/DEX and live-source steps were skipped. Do not count these as WebView test failures or passes.
- Independent same-SHA workflow `Pinned upstream Room and model persistence contracts` run `47508697321` succeeded; it is not a substitute for Android WebView validation. HtmlUnit SlotMap run `47508697277` failed and is an independent workflow.
- This commit corrects the missing completion/failure callbacks only. It does not close the open `openUrl`, `showBrowser`, login extension or BottomWebViewDialog parity gaps. Re-run CI on the new exact HEAD before claiming compilation or instrumentation.

## 2026-12-05 exact-HEAD success — Android Debug Build #5035

- Exact SHA: 9b5e624d8604ee3e93e0f196b452cb3515631205; run #5035 / 47509658159; conclusion SUCCESS. Jobs: cancel-duplicates success; assemble-debug success.
- API 28: explicit AndroidSourceWebViewHostInstrumentedTest invocation started/finished 5 tests; Gradle BUILD SUCCESSFUL. API 35: same class started/finished 5 tests; Gradle BUILD SUCCESSFUL. The provider probe and RuleAnalyzer test invocations are additional suites and are not conflated with these 5 host tests.
- Third-category unit suite passed (workflow proceeded through its successful completion); unit report artifact 15929205784. Debug APK artifact 15928802209, ZIP SHA-256 e172d6fb57bd7e3f7ff83a1029e7e6e5598aa521612cd092da45ab9bfc8d1dc9. Host JVM ABI artifact 15928448136.
- API28/35 WebView provider artifacts 15929076026 and 15929235757; RuleAnalyzer instrumentation artifacts 15928836956 and 15929156124.
- Independent same-SHA Room/model run 47509658175 and HtmlUnit SlotMap run 47509658210 both succeeded.
- Live Pinshuzhai smoke reached search, detail, TOC (1650 chapters), and chapter content; artifact 15929231074. This does not prove other sources or WebView JS API parity.
- Task 014 follow-up validation is now VERIFIED on this SHA for compilation, unit suite, API 28/35 Host instrumentation and APK creation. Overall WebView compatibility remains NOT ACCEPTED because Task 017 APIs/dialog/login semantics remain unimplemented. Stale CI cancellation remains blocked.


## WEBVIEW-IMPLEMENT-014-EMPTY-RESULT-001 — preserve a valid empty JavaScript result

- **Status:** REGISTERED. **Start HEAD:** `e8b4c03b6397ba2079e64c2e6a44b45b2a776953`. Pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Finding:** pinned `BackstageWebView.EvalJsRunnable.handleResult` treats the raw WebView result as complete whenever it is non-empty and not the literal `null`. A JavaScript empty-string result is serialized by `evaluateJavascript` as the non-empty JSON string `"\"\""` and is returned as an empty `StrResponse.body`. Badcat currently parses the JSON string and then uses `!value.isNullOrEmpty()`, incorrectly treating the valid empty string as “not ready” and retrying until timeout.
- **Goal:** distinguish JavaScript `null`/undefined from a valid empty string. Complete immediately for any successfully decoded non-null result, including `""`; retain retries only for null/undefined or malformed/unavailable callback data, and preserve existing body serialization for non-string results.
- **Allowed files:** `app/src/main/java/app/badcat/client/runtime/AndroidSourceWebViewHost.kt`; `app/src/androidTest/kotlin/app/badcat/client/runtime/AndroidSourceWebViewHostInstrumentedTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Acceptance:** Android instrumentation loads local HTML and evaluates `''`; it completes within the normal callback path with an empty body instead of retry timeout. Existing null-result retry behavior remains unchanged. No unrelated host, request, cookie, dialog or UI changes.
- **Validation:** source review and test authoring only until the complete WebView review batch closes; no CI/build/device run in this slice. Only the three master-approved exact-HEAD validation categories remain authorized later.


### WEBVIEW-IMPLEMENT-014-EMPTY-RESULT-001 implementation result

- Production fix: `AndroidSourceWebViewHost.evaluate` now treats every successfully decoded non-null JavaScript value as a completed result. An empty String is valid and is returned immediately; only null/undefined or undecodable callback values enter the existing bounded retry path.
- Regression coverage: added `emptyJavascriptStringIsReturnedAsACompletedResult` to `AndroidSourceWebViewHostInstrumentedTest`, using local HTML and JavaScript `''`, asserting an empty response body rather than timeout.
- **Commits:** production `5bef320701fcd91c3ae223c16671bdb939b99581`; instrumentation test `7db206ff213ea189637c366721500625893e649b`.
- **Validation:** diff/source re-review only. Instrumentation authored but not run; no build/CI/device result is claimed. Existing null-result retry logic is unchanged. Task 014 and overall WebView remain IN PROGRESS / NOT ACCEPTED pending the authorized exact-HEAD validations and remaining compatibility boundaries.


## 2026-12-06 reconciliation — browser API and login-dialog findings superseded

The 2026-12-05 follow-up above that described `openUrl`, `showBrowser`, login-extension wiring, and BottomWebViewDialog config/preload as absent is stale for the current branch and is superseded by the following source/test evidence:

- **Current branch snapshot:** `18461e6aadc4773e8edc98c50e5f9270496b24fb`. `RhinoSafeSourceJavaExtensions.kt` blob `d8354a974c2e59293e19f2e2e536ee190a64a1d3`; `SourceLoginSession.kt` blob `cdc909fb145c0081381176b43163ac69469e5cfe`; `RhinoSourceScriptRuntime.kt` blob `b070bc2ed947c221e18c461a278fbdeae966039b`; `SourceBrowserDialogHost.kt` blob `da96b74cc39dd2c2e0b77e6a9e78f2b6907a4c1a`; `SourceBrowserDialogConfig.kt` blob `09fd941d40d9a4ec6f4364aef7dee938181c3ca1`; `SourceBrowserApiContractTest.kt` blob `e53dbd61d3c985c72b0c265aef7fbf6d1904bbf1`.
- `RhinoSafeSourceJavaExtensions` now has `openUrl(String)` / `openUrl(String, String?)` and all four `showBrowser` overloads. `openUrl` uses the typed explicit-confirmation host; HTTP(S) and verified BookSource import links are accepted, while broader app import routes remain intentionally unsupported.
- `RhinoSourceLoginExtensions` now has all four `showBrowser` overloads and carries `sourceKey`, `bookType`, `customButtonKey`, source name/type, preload JS and config. `RhinoSourceScriptRuntime` injects it as the source-scoped `source` object and wires the browser dialog launcher with dynamic source headers, cookies, cookie snapshot/commit and User-Agent.
- `SourceBrowserDialogHost` consumes preload JS and the typed bottom-sheet config. The local config projects all 31 pinned `BottomWebViewDialog.Config` fields; the host applies the responsive sheet, WebView, scroll and long-press image-save options. Contract coverage includes `showBrowserPreservesOptionalArgumentsAndSourceContext`, `openUrlRequiresExplicitConfirmationAndPreservesMimeType`, and `loginBrowserCarriesBookTypeAndCustomButtonKey`.
- **Remaining narrow difference:** `customButtonKey` is transported but the Badcat host does not implement the upstream `BottomWebViewDialog.handlesCustomButton` duplicate-suppression integration used by `SourceCallBack`. The wider `SourceLoginJsExtensions` callback/UI methods are not claimed as implemented. This does not justify retaining the stale claim that the browser/login entry points themselves are absent.
- **Validation:** this is source/caller/test inventory only. Tests are authored but not run on the current exact HEAD; no current-HEAD CI/build/device pass is claimed. Overall WebView remains IN PROGRESS / NOT ACCEPTED.


## 2026-12-06 — API 28/35 WebView evidence preservation correction

- Inspected #5184 artifacts and exact emulator logs: API 28 RuleAnalyzer instrumentation ran 11/11 and WebView host instrumentation ran 6/6; API 35 also ran RuleAnalyzer 11/11 and WebView host instrumentation 6/6. Provider probes passed on both APIs.
- Found an evidence-retention issue, not a test failure: subsequent `:app:connectedDebugAndroidTest` invocations overwrite Gradle's connected-test XML directory. API 35's final source-campaign XML replaced the earlier host-test XML; the RuleAnalyzer report's referenced XML was also overwritten by later invocations.
- Updated the single emulator-suite helper to preserve each invocation's XML/report directory immediately after RuleAnalyzer, WebView host and source-campaign runs. Updated the RuleAnalyzer verifier to copy its XML files into its own immutable evidence folder and point the JSON report to those preserved files.
- The next exact-HEAD Android Build must verify these preserved artifacts; #5184 remains valid for its log-observed test counts but does not contain all three separate raw XML sets.
