# R3 BookSource multi-format import compatibility — 2026-12-06

- Task ID: `R3-SOURCE-IMPORT-FORMAT-COMPAT-20261206-002`
- Status: REGISTERED / IN PROGRESS; no implementation or validation is claimed by this registration.
- Starting branch/HEAD: `integration/legado-upstream-runtime` / `8052b53503eb8161cf7e9758017026e033ea6c2b`.
- Fixed upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Parent work: R10 `R3-NETWORK-BOOKSOURCE-IMPORT-20261206-001` (network bounds/aggregate import); this task adds input-format and dispatch parity, not a second importer or workflow.

## Confirmed upstream behavior

Pinned `ImportBookSourceViewModel.importSource()` dispatches JSON object/array, absolute URL, URI, and otherwise pure-JavaScript source text. URL and URI content are re-dispatched by `importSourceText()` as JSON object/array or `JsSourceConfig.extract()`. JSON `sourceUrls` manifests are resolved sequentially by `importBookSourceJson()`. Pinned `BookSourceImport.kt` accepts a single object, array, and sourceUrls object; it does not define NDJSON or arbitrary line-delimited source records. `JsSourceConfig.extract()` executes the source configuration in the pinned Rhino scope, supports `config` and legacy `source`, validates required functions and retains the script as `mainJs`.

Pinned `GsonExtensions.kt` also uses a custom String deserializer: primitive values become strings, null remains null, and object/array values are serialized as compact JSON text. The host codec currently rejects non-string values in known string fields. Host `FileBookSourceCatalog.importJson()` calls `decode()` with manifests disallowed, so its existing sourceUrls parser is not connected to production import.

## Goal

Make every supported source-import entry point content-sniffed and behaviorally aligned with the fixed upstream. Do not use filename extension as the format discriminator. Preserve complete raw source data and distinguish parse, JS extraction, nested fetch, duplicate identity, limits, and persistence failures.

## Required behavior / investigation

1. JSON single object and JSON array.
2. JSON `sourceUrls` manifest; resolve each child sequentially through the same bounded network importer, with explicit depth/count/byte/redirect/cycle limits, deterministic deduplication and clear partial-failure semantics. Use the pinned upstream OkHttp URL/TLS/redirect behavior for child requests; do not add HTTPS-downgrade or URL-user-info rejection. Keep the upstream import dispatch rule that fetched child content is JSON/JS, not a nested manifest.
3. Local document/URI text; dispatch by content, not `.txt`/ `.json` extension.
4. Pure JavaScript single-file source using the pinned `JsSourceConfig.extract()` behavior and pinned Rhino dependency; validate required functions/config/source fallback and preserve `mainJs`. Do not replace this with regex extraction or JSON-only placeholders. Explicitly test and document the security boundary because extraction executes top-level JS.
5. Exact pinned Gson StringJsonDeserializer coercion for supported BookSource fields; retain object/array rule payload shapes and unknown fields. Do not silently coerce malformed required identities.
6. Verify upstream DAO conflict/duplicate semantics before changing host duplicate rejection or merge policy.
7. Do not add NDJSON, YAML, arbitrary XML, or other undocumented formats unless fixed upstream evidence proves they are accepted.
8. Keep user-facing errors specific and sanitized; never echo credentials, cookies, authorization values, full query URLs or raw scripts.

## Allowed files

- `integration-contract/src/main/kotlin/app/badcat/engine/LegadoBookSourceCodec.kt`
- `app/src/main/java/app/badcat/client/FileBookSourceCatalog.kt`
- `app/src/main/java/app/badcat/client/BookSourceNetworkImporter.kt`
- `app/src/main/java/app/badcat/client/SourceCatalogActivity.kt` (only import dispatch/wiring)
- focused codec/catalog/importer tests under `integration-contract/src/test/`, `app/src/test/`, and `app/src/androidTest/`
- `docs/required/03-LEGADO-VALIDATION-2026-12-06.md`
- `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`
- this audit note

No new branch, no new workflow, no original APK/data access, no UI redesign, no independent TLS/hostname/HTTPS-downgrade/credential policy beyond the fixed upstream, no broad runtime refactor.

## Required tests / acceptance

- Contract matrix for object, array, sourceUrls, malformed JSON, blank/null/primitive/object-valued known fields, unknown fields, object-vs-string rule models, and round-trip preservation.
- JS-source fixtures: valid `config`, legacy `source`, missing required functions, malformed script, wrong config types, file source required-function variant, and cancellation/timeout handling. Use only controlled local fixtures; never execute public third-party scripts in the aggregate metadata stress campaign.
- Manifest tests: mixed child formats, nested manifests if allowed by the bounded design, cycles, duplicate URLs, upstream redirect behavior including HTTPS-to-HTTP, TLS/hostname compatibility, URL user-info handling, HTTP response bodies, count/depth/aggregate-byte limits and partial failure reporting.
- Local file import tests for identical content with `.txt` and `.json` names; prove extension is not the parser.
- Verify duplicate BookSource URL behavior against pinned DAO and test idempotent/replacement semantics.
- Run focused codec/importer/catalog tests, full `:integration-contract:test`, third-category App tests, complete App JVM tests, API 28/35 applicable Android instrumentation, and the unified Android Build on the final exact HEAD. Inspect JUnit, source import report, job/step logs and artifacts.
- Acceptance only when actual production file and network entry points accept all upstream-supported forms, each failure category is distinguishable, and exact-HEAD CI evidence exists. No full Legado compatibility claim from import tests alone.

## Initial confirmed host gaps

- Host `LegadoBookSourceCodec.decodeImportDocument()` parses JSON object/array and can parse `sourceUrls`, but `FileBookSourceCatalog.importJson()` invokes `decode()` with `allowSourceUrls=false`.
- Host known string fields are stricter than pinned Gson's StringJsonDeserializer.
- Host catalog import has no `JsSourceConfig.extract()` path.
- R10 network importer fetches bounded text but does not itself dispatch fetched content into JSON/manifest/JS parsing.
- Current exact-HEAD validation blocker is tracked separately below; do not count the latest failed aggregate workflow as parser test evidence.


## Focused self-function validation inventory (2026-12-06)

User scope confirmed: validate only Badcat-owned BookSource import functions; do not run unrelated upstream/WebView/reader/login/cookie/full compatibility suites or public-source campaigns.

### Existing tests found (test definitions inspected; execution not confirmed)

- `integration-contract/src/test/kotlin/app/badcat/engine/LegadoBookSourceCodecTest.kt`: JSON single/array, UTF-8 and size guards, sourceUrls manifest parsing/coercion, malformed manifest rejection, field preservation/defaults, enabled toggle and round-trip checks.
- `app/src/test/kotlin/app/badcat/client/BookSourceNetworkImporterTest.kt`: relative redirects, HTTPS downgrade rejection, credential URL rejection, sanitized HTTP status, gzip decompression, decompressed byte limit. Six focused tests currently exist; no explicit timeout, unsupported encoding, malformed UTF-8 response, redirect loop/max, or content-dispatch test was observed in this test file.
- `app/src/androidTest/kotlin/app/badcat/client/NetworkBookSourceImportInstrumentedTest.kt`: five public aggregate endpoints; explicitly excluded from this user-requested round because it is a public-source campaign, not a self-function-only test.
- `SourceCatalogActivity` local picker currently advertises only `application/json`; network and file paths both call `catalog.importJson()`; network fetch returns text and no format dispatcher exists. This is a code inspection finding, not a runtime test result.
- `FileBookSourceCatalog.importJson()` only calls codec `decode()`; sourceUrls manifest is therefore rejected in the production path even though codec `decodeImportDocument()` can parse it. JS source extraction is absent from production import path.

### Existing CI evidence inspected

- Run #5222 / ID `47653481864` at HEAD `8052b53503eb8161cf7e9758017026e033ea6c2b`: duplicate-cancellation guard failed; all substantive jobs including App JVM unit tests were skipped. No test evidence.
- Run #5221 / ID `47652784231` at HEAD `6d739cddd3a8df1e1944556d87534315c45617d0`: duplicate guard passed; third-category App unit suite failed, API 28 CookieManager and RuleAnalyzer instrumentation failed, and later jobs were cancelled. Its source SHA predates the resolved-URL compile fix. The App unit job artifact exists, but its job log endpoint returned BlobNotFound during inspection; no individual BookSource test outcomes could be verified. Do not treat this run as a pass.
- Current branch HEAD is documentation-only commits after those runs; there is no CI run on current HEAD. The checked-in `app-unit-tests-only.yml` is `workflow_call` only and cannot be independently dispatched; the parent Android workflow also runs unrelated jobs. No targeted CI dispatch/write action is available in the current GitHub connection.

### Result

No test execution is claimed in this round. Existing focused test definitions were audited; runtime validation remains BLOCKED pending a targeted invocation on the current source revision. Do not broaden into public aggregate endpoints or unrelated app suites. Next run should invoke only `LegadoBookSourceCodecTest` and `BookSourceNetworkImporterTest`, then add/run focused local-file/catalog import tests after format dispatch is implemented.


---

## 2026-12-06 implementation pass — local snapshot only, not yet merged

The branch had advanced from the original snapshot to `edda166d9b94102531e470187967c5b12761b9a4`. The following changes were developed against a server source snapshot based on `e5f5c348`; they are not yet part of GitHub HEAD and must be merged as one reviewed commit before GitHub verification.

### Implemented in the working snapshot

- **Gson string compatibility:** known String fields now follow the pinned `StringJsonDeserializer`: JSON primitives become strings, null remains null, and objects/arrays become compact JSON strings.
- **Duplicate source identity behavior:** codec preserves duplicate source entries and their order; catalog persistence uses last-write-wins for repeated IDs, matching pinned `BookSourceDao.insertSources(... REPLACE)`.
- **Network marker:** `#requestWithoutUA` is stripped from the actual request URL and sends the pinned `User-Agent: null` marker. A regression test checks the normalized URL and header.
- **JS source extraction:** added a pinned-Rhino extractor for `config` and legacy `source`, normal/file-source required functions, `exploreUrl` pairing, and preservation of the original script as `mainJs`.
- **Restricted import scope:** the general Legado Rhino standard scope exposes Java package aliases. The importer now shadows `Packages`, `java`, `javax`, `org`, `com`, `Java`, `JavaAdapter`, `JavaImporter`, `importPackage`, and `importClass` before executing untrusted import scripts. A regression test confirms Java package reflection is unavailable in this import scope.
- **Content dispatch:** added a coordinator for JSON object/array and JS text. Direct pasted text can resolve a top-level `sourceUrls` manifest sequentially; downloaded children may be JSON or JS, but nested manifests are rejected, matching the pinned upstream entry-point distinction. The coordinator bounds manifest URLs, aggregate bytes, and total source count.
- **Production entry points:** network URL and local document imports now use the same content dispatcher; local picker accepts JSON/text/JavaScript MIME types; a direct text/manifest import entry was added.
- **Catalog persistence:** added a decoded-source persistence path so JS-extracted sources and manifest results share the existing atomic catalog write, runtime invalidation, and revision publication path.
- **Focused CI inventory:** updated the book-source-only test script to include the coordinator and JS extractor tests and initialize its retry summary before updating it.

### Local snapshot verification

- `:integration-contract:test --tests LegadoBookSourceCodecTest`: **22 tests, 0 failures, 0 errors, 0 skipped**.
- `:app:testDebugUnitTest` for `BookSourceNetworkImporterTest`, `BookSourceImportCoordinatorTest`, `LegadoJsBookSourceExtractorTest`, and `SourceBookImportUriTest`: **21 tests, 0 failures, 0 errors, 0 skipped**.
- Combined focused non-Robolectric run: **43 tests, all passed**; Kotlin main/test compilation succeeded.
- CI script retry-classifier self-test: **PASS**.
- `FileBookSourceCatalogLifecycleTest` / `FileBookSourceCatalogOrderTest` were not completed locally: Robolectric blocked while fetching its Android framework artifact from the configured Maven mirror. The lifecycle test for duplicate-ID last-write-wins was added but remains unverified locally.
- Earlier GitHub HEAD `edda166d` book-source-only job passed **46 tests** before these new changes; this is baseline evidence only, not validation of this working snapshot.

### Remaining compatibility gaps before claiming full JS parity

- The upstream `JsSourceConfig.extract()` calls `SharedJsScope.installCryptoJs()`; this extractor currently does not install the upstream CryptoJS shared scope. JS sources that execute CryptoJS while constructing `config` at top level may still fail.
- Upstream loginUi function pairing / marker behavior, review-function capability flags, and `maxBatchSize` normalization are not yet mirrored.
- Add/complete tests for network timeout/cancellation resource release, malformed UTF-8 response, redirect loop/max, gzip/deflate corruption, unsupported encoding, and sourceUrls partial-failure/aggregate limits.
- GitHub validation on the new commit must run the expanded book-source-only job. Do not count the previous 46-test run as validating these changes.
- Keep the task in progress until the missing upstream JS behaviors and the new catalog lifecycle test are verified.


## 2026-12-06 continuation — Rhino timeout and runtime CryptoJS

Further tests found and corrected two additional compatibility defects:

- `RhinoScriptEngine.evalSuspend()` created a Rhino context but did not bind the active coroutine context to it. The Rhino instruction observer therefore could not see coroutine cancellation, and a top-level `while (true) {}` import script ignored `withTimeout`. The method now binds `currentCoroutineContext()` before evaluation and restores the previous context in `finally`. The JS extractor's bounded infinite-loop test now terminates as expected.
- Extracted the pinned Legado CryptoJS asset into app assets and added a shared installer. It evaluates CryptoJS and applies Legado's `SecureRandom`-backed `WordArray.random` patch. Both JS config extraction and the persistent per-source Rhino runtime now install it; a runtime test verifies CryptoJS from both `mainJs` and rule execution.

The JS extractor now also mirrors the pinned `JsSourceConfig` normalization for:
- `exploreUrl` array entries and required `explore()` function;
- login UI data arrays, legacy `login()`, and v2 `loginUi()` + `loginAction()` marker;
- `maxBatchSize` validation/clamping (pinned limit 50) and required `getContentBatch()`;
- review function pairing/type checks.

### Latest local verification

- Focused non-Robolectric group: **55 tests passed in the final combined run**:
  - Codec contract: 22
  - Network importer: 11
  - Import coordinator: 6
  - JS extractor: 12
  - URI import: 3
- Persistent source-runtime CryptoJS regression: **1 test passed** (included in the final 55-test combined run).
- Rhino timeout regression: included in the 12 JS extractor tests and passed after the `evalSuspend` fix.
- CI script syntax and retry-classifier self-test: **PASS**.
- The two Robolectric-backed catalog tests (lifecycle and order) remain unverified in this server snapshot because the Android framework artifact download from the configured Maven mirror did not complete. The duplicate-ID lifecycle regression is present in the test source and is included in the GitHub focused test job.

### Remaining items

- Review function pairs are validated, but the upstream in-memory review-capability registration is not yet represented in the current engine/catalog model; do not claim review feature parity.
- Re-run the expanded focused job on GitHub HEAD after the changes are committed. The previous 46-test GitHub pass is baseline-only.
- Confirm the new lifecycle duplicate-replacement test and the complete import job on GitHub before closing this task.


> Supersedes the earlier “Remaining compatibility gaps before claiming full JS parity” list above: CryptoJS extraction/runtime installation, loginUi/exploreUrl normalization, maxBatchSize pairing, and the listed network cancellation/encoding/redirect/compression tests have since been implemented and locally verified. The remaining review-capability registration gap and the GitHub/Robolectric verification gate are listed in the latest section.

## 2026-12-06 — exact-HEAD GitHub import acceptance

- GitHub exact source HEAD: `8a17477ec13d91cf3eefe79a2b7a0c1a31fa4565`; fixed Legado pin unchanged.
- Workflow run #5225 / ID `47669570121`; focused job `BookSource import-focused tests` / job ID `146145396858`: **success**.
- Uploaded artifact `booksource-import-tests` / artifact ID `15996182019` was downloaded and its JUnit XML inspected directly.
- Exact result: **72 tests, 0 failures, 0 errors, 0 skipped**. Breakdown: Codec 22; coordinator 6; network importer 11; catalog lifecycle 16; catalog order 1; JS extractor 12; persistent-runtime CryptoJS 1; URI import 3.
- The duplicate-ID test `importUsesPinnedDaoReplaceSemanticsForDuplicateSourceIds` is present in the uploaded lifecycle XML and passed. Atomic-write recovery, cleanup retry, source invalidation and order tests also passed.
- This completes the R11 **Badcat-owned BookSource import-focused test gate** on GitHub. It does not establish full Legado compatibility.
- Overall Android workflow #5225 remains failed because separate broad App unit, API 28 CookieManager, API 35 WebView and SlotMap jobs failed. Those are outside this import-only acceptance result and are not counted as importer failures.
- Separate remaining compatibility gap: pinned `JsSourceConfig.extract()` registers in-memory review/reply capability through `JsSourceReview.rememberReviewCapability()` and `rememberReviewRepliesCapability()`; Badcat currently validates review function pairs but has no equivalent capability cache/consumer. Do not claim review feature parity; register and validate that as a separate runtime feature task.
- Status: **R11 import-focused acceptance PASS**; full Legado/JS review parity remains open.



## 2026-12-07 — network security boundary superseded by fixed upstream

The previous R11 wording that prohibited TLS relaxation and HTTPS downgrade blocking is superseded for the BookSource import HTTP transport by the user's explicit direction: match the fixed Legado upstream exactly. Do not independently reject untrusted certificates, hostname mismatches, HTTPS-to-HTTP redirects, or URL user-info. This amendment is limited to the import transport and does not authorize unrelated WebView or source-execution policy changes. Resource caps remain separately recorded as Badcat host limits, not as upstream security behavior.


## 2026-12-07 — large imported catalog freeze/crash repair

- User-reported production symptom: after importing a large source collection, opening Source Management freezes/crashes; reopening the screen freezes before any new import action.
- Confirmed root cause at exact branch HEAD `c0ef815ab9d255235214caa8d2803d1c83441cf6`: `refreshCatalog()` called `catalog.all()`, materializing every complete source descriptor (raw JSON and rule/script payloads), then created a full multi-control row for every source on the Main dispatcher inside a ScrollView. Reopening repeated this high-allocation UI path.
- Repair: add a streaming JSON catalog index that parses one source at a time and retains only management metadata; load the full descriptor only for an explicit login-check action; render at most 30 rows per page with local filtering and previous/next navigation. Existing catalog data is preserved without truncation, bulk deletion or migration.
- Added Robolectric regression coverage for a 1,200-source catalog, enabled counts/custom-order sorting, lightweight index and on-demand full-source loading. Tests are authored and pending execution on the repair commit.
- Acceptance: first-layer only — focused import/catalog tests, contract tests, fixed Rhino dependency verification, restricted Rhino host tests and third-class App unit tests. Do not start eight-category full acceptance for this single import/catalog usability repair.
- Status: IN PROGRESS pending exact-HEAD review and focused validation.


## 2026-12-07 continuation — reduce import-time peak memory

- The large-collection failure can occur during import as well as when reopening the manager. The original path parsed the complete JSON into a Gson tree to detect its shape, parsed it again in the codec, then the catalog writer built another complete Gson tree and encoded byte array while imported descriptors remained live.
- Replaced array decoding with a JsonReader loop that parses and validates one source object at a time; sourceUrls manifests remain object-shaped and retain the same entry/context semantics.
- Removed the coordinator's preliminary full-document JsonParser pass; leading JSON object/array content is dispatched directly to the codec, while JS text continues to the pinned Rhino extractor.
- Replaced catalog-wide Gson tree serialization with bounded AtomicFile streaming writes of already validated compact source JSON objects. The byte/source limits, duplicate-ID replacement behavior, atomic commit/rollback, source order and unknown-field preservation remain.
- The focused 1,200-source catalog test exercises the streaming codec and writer as well as the streaming reopen index. Exact-HEAD execution remains pending.
