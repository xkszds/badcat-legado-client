# R3 Network BookSource Import Compatibility — 2026-12-06

- Task: `R3-NETWORK-BOOKSOURCE-IMPORT-20261206-001`
- Starting branch/HEAD: `integration/legado-upstream-runtime` / `f7242f7277bf2779f47c34d4b5b50492e5d56ecd`
- Fixed upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`
- Status: REGISTERED / NOT YET EXECUTED.

## Starting implementation facts

- `SourceCatalogActivity.importFromNetwork` reads one HTTP(S) response, with 15-second connect/write, 60-second read/call timeouts, OkHttp-managed redirects (including HTTPS-to-HTTP), the pinned trust-all TLS/hostname policy, and no importer-level URL-credential rejection. The current 32 MiB decoded-body cap is a Badcat resource guard, not an upstream transport rule.
- `LegadoBookSourceCodec.MAX_IMPORT_BYTES` is 5 MiB; `MAX_SOURCES` is 2,000.
- `FileBookSourceCatalog.writeSources` serializes the entire catalog and applies the same 5 MiB cap, so individually valid imports can fail when the cumulative catalog crosses that bound.
- `LegadoBookSourceCodec.decodeSourceEntries` rejects any repeated `bookSourceUrl` within one incoming JSON document. Whether that exactly matches the pinned DAO upsert behavior needs source-level confirmation.
- The catalog currently converts write exceptions into a generic “Unable to save imported book sources” message, obscuring whether the real cause was the aggregate byte cap, source count, disk/AtomicFile, or another error.
- The codec has a parser for a `sourceUrls` wrapper, but the production catalog calls `decode()`, which explicitly rejects that manifest. No recursive network fetch is wired.

## Public bundles selected for the attempt

| Set | Public descriptor | Published size/count | Safety boundary |
|---|---|---:|---|
| XIU2/Yuedu | `https://bitbucket.org/xiu2/yuedu/raw/master/shuyuan` and public mirrors | 163 KB / 22 | Import descriptors only |
| YCK novel | `https://raw.githubusercontent.com/liufuyou/read/main/sources/yck-novel.json` | 267 | CC BY-SA 4.0; preserve attribution |
| Yiove novel | `https://raw.githubusercontent.com/liufuyou/read/main/sources/yiove-novel.json` | 714 | CC BY-SA 4.0; preserve attribution |
| Shidahuilang backup | `https://raw.githubusercontent.com/shidahuilang/shuyuan-bak/main/good.json` | 16.1 MB / about 2,973 | Isolated metadata-only stress test; no script execution or book-site requests |
| cjj aggregate | `https://raw.githubusercontent.com/cjj200011222/legado-booksource/master/all.json` | Verify at run time | Import descriptors only |

The source-index evidence reports the two liufuyou/read novel files as about 3 MB each and 888 distinct entries after cross-list deduplication. The Shidahuilang backup is reported as about 16.1 MB / 2,973 descriptors and contains many HTTP endpoints. These published values are test-selection hints, not measured importer results; the Android run must record actual bytes and counts.

## Required experiment

1. Exercise the same production network importer used by the source-management screen.
2. Run each public bundle independently in isolated test-app storage.
3. Run the small and medium sets sequentially in one isolated catalog to test cumulative size/count limits and repeated imports.
4. Record response bytes, HTTP/redirect outcome, root JSON shape, decoded count, duplicate IDs, parse result, import result, persisted catalog count/bytes and sanitized failure cause.
5. Never execute third-party JS, login scripts, or source requests during import validation. The large backup is parser/storage stress only.
6. Keep the original Badcat APK and all user app data untouched.

## Non-goals / gates

- Do not invent a stricter transport boundary than the pinned upstream. Its shared client accepts untrusted certificates/hostnames and follows HTTPS-to-HTTP redirects; the importer must match that behavior.
- Do not remove size/count limits without measured Android memory/storage evidence.
- Do not change duplicate-ID semantics until the exact pinned Legado import/DAO path is verified.
- Do not implement recursive `sourceUrls` fetching until upstream recursion, redirect, cycles, duplicate handling, partial failures and security boundaries are confirmed.
- No UI redesign or unrelated reading-runtime changes.

## Result

Pending. No live URL has yet been fetched through the production Android import path for this task.


## Implementation snapshot — production importer and larger-bundle diagnostic (pending CI)

- Starting source HEAD remained `cd0da9ceebba6feccbbd28fda6afa0c5fa0e63ce`; implementation is prepared on the same integration branch.
- Extracted the screen's HTTP(S) fetch into `BookSourceNetworkImporter`; the UI now calls that same class. It now uses OkHttp with the pinned 15s/15s/60s/60s timeouts, trust-all TLS and hostname verification, HTTPS downgrade redirects, OkHttp's redirect/retry behavior, upstream UA/header handling, gzip/raw-deflate/Brotli and ZIP decoding, and UTF-8 replacement decoding. The decoded response remains capped at 32 MiB as an explicit Badcat resource guard.
- Raised the descriptor/catalog limits from 5 MiB / 2,000 sources to 32 MiB / 5,000 sources, sized to cover the reviewed 16.1 MB / 2,973-entry stress set while retaining finite bounds. This is a candidate limit change and is not accepted until Android memory/storage and exact-HEAD tests complete.
- Catalog persistence errors now distinguish source-count and total-storage limits from other local write failures without echoing source URLs or query values.
- Added local-server JVM tests for more-than-five redirects, HTTPS downgrade, untrusted TLS/hostname, URL credentials, non-2xx response bodies, default headers, no-UA marker, gzip/raw-deflate/Brotli/ZIP, unknown encoding, malformed UTF-8, cancellation and the explicit resource cap.
- Added an API 28/35-independent live Android import campaign that attempts all five public aggregate URLs through the production importer, performs standalone and sequential imports into isolated test-package storage, and records byte size, SHA-256, descriptor count, duplicate IDs, import outcomes and persisted catalog size. It never executes third-party JS or requests book-site URLs.
- Status: implementation pending GitHub Build, JUnit and Android instrumentation. No live import result is claimed yet.


## Unified Android Build wiring

- The API 35 path in `.github/scripts/runtime-webview-emulator-suite.sh` now invokes `NetworkBookSourceImportInstrumentedTest` after the 80-source runtime E2E and preserves its JUnit XML and report logcat in `build/public-source-e2e-api35/network-import/`.
- The existing Android Build artifact upload already covers `build/public-source-e2e-api35/**`; no new workflow, branch or independent CI entry was added.
- This wiring is authored but not yet validated on a terminal exact-HEAD run.


## R10 prerequisite compile blocker discovered

- Run #5221 / Run ID 47652784231 failed in :app:compileDebugKotlin before JUnit execution. Four calls in BadcatSourceHttpGatewayFactory.kt used url = with a LegadoResolvedUrl result; SourceRequestFactory.create has a dedicated resolved = overload.
- A narrowly scoped compile-only correction is registered in docs/required/03-LEGADO-VALIDATION-2026-12-06.md. Preserve the complete resolved request options; do not reduce the object to .url.


## 2026-12-07 — pinned upstream HTTP boundary correction

The user explicitly directed that the BookSource import transport security boundary must be the same as the fixed Legado upstream, not independently tightened by Badcat. This supersedes the earlier R10 notes that required certificate/hostname validation, HTTPS downgrade blocking, credential-URL rejection, and a five-redirect cap.

Pinned evidence at `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`:
- `HttpHelper.kt` configures the shared OkHttp client with `SSLHelper.unsafeSSLSocketFactory`, `unsafeTrustManager`, and `unsafeHostnameVerifier`; enables `followRedirects(true)`, `followSslRedirects(true)`, and `retryOnConnectionFailure(true)`.
- `SSLHelper.kt` accepts every server certificate and hostname.
- `ImportBookSourceViewModel.importSourceUrl()` delegates to that client and does not reject HTTP error status bodies or URL user-info before the request.
- `DecompressInterceptor.kt` supports gzip, raw deflate, Brotli, and transparent `Accept-Encoding: gzip, deflate, br`; `ResponseBody.decompressed()` handles the first ZIP entry for exact `application/zip` content type.
- Import text is read through `bufferedReader().readText()`, which uses UTF-8 replacement decoding in this path.

Implementation/validation must not add certificate, hostname, HTTPS-downgrade, user-info, or five-redirect restrictions. The 32 MiB decoded-body cap remains a separately disclosed Badcat resource limit and is not claimed as upstream parity.
