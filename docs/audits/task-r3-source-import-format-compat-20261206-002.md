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
2. JSON `sourceUrls` manifest; resolve each child sequentially through the same bounded network importer, with explicit depth/count/byte/redirect/cycle limits, deterministic deduplication and clear partial-failure semantics. Do not fetch arbitrary schemes or relax HTTPS downgrade/credential policy.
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

No new branch, no new workflow, no original APK/data access, no UI redesign, no TLS relaxation, no broad runtime refactor.

## Required tests / acceptance

- Contract matrix for object, array, sourceUrls, malformed JSON, blank/null/primitive/object-valued known fields, unknown fields, object-vs-string rule models, and round-trip preservation.
- JS-source fixtures: valid `config`, legacy `source`, missing required functions, malformed script, wrong config types, file source required-function variant, and cancellation/timeout handling. Use only controlled local fixtures; never execute public third-party scripts in the aggregate metadata stress campaign.
- Manifest tests: mixed child formats, nested manifests if allowed by the bounded design, cycles, duplicate URLs, redirect/downgrade, HTTP failures, count/depth/aggregate-byte limits and partial failure reporting.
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
