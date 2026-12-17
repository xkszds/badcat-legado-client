## 1461 — Transfer caller-owned live HTTP responses through the shared transport

- Added `SourceOwnedHttpResponse`, an idempotent close/cancel owner for the actual OkHttp `Call` and unconsumed `Response`/`ResponseBody`.
- Refactored request preparation so buffered, callback-streaming and caller-owned execution all use the same `OkHttpSourceRequestClient`, client cache, headers, cookies, proxy, DNS, TLS, redirect and timeout policy. The owned path selects retries before handing the final response to the caller and keeps cancellation wired until ownership transfer.
- Added `SourceRequestClient.executeOwned()` with a fail-closed default for hosts that cannot provide a real live response; added `SharedHttpHelperAdapter.newCallResponseHandle()` as the lifecycle-safe API. Existing `newCallResponse()` and `newCallResponseBody()` now use the live response path instead of the buffered snapshot.
- Added regression sources for real live-body ownership, idempotent close/cancel, unsupported-host refusal and retry-before-handoff. These tests are authored but not executed; no Gradle, CI, APK or server action.
- Remaining: complete the rest of the raw byte/InputStream/ResponseBody ABI; migrate pinned Cronet runtime artifacts/loader/init; then close AnalyzeUrl. This record does not claim those items or Stage 3 complete.

