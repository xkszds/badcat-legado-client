# R3 — large BookSource import memory and merge correctness

- **Task ID:** `R3-LARGE-BOOKSOURCE-IMPORT-20261207-005`
- **Status:** REGISTERED / IN PROGRESS.
- **Registration HEAD:** `51e7ddd0a8ecccbc58e087561143b21aab6774c1`
- **Branch:** `integration/legado-upstream-runtime` only.
- **Pinned upstream:** `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **User symptom:** importing a large source collection can freeze/crash; reopening source management can freeze before another import. User also asks whether 1,000 entries is too few and requests a pinned-upstream compatibility/bug audit.
- **Priority:** P0 user-visible ANR/OOM/data preservation; P1 import compatibility and predictable capacity.

## Confirmed source facts at registration

1. The current configured source count ceiling is 5,000, not 1,000; codec/catalog JSON ceiling is 32 MiB. Manifest defaults to 100 URLs and allows at most 500. These are Badcat host limits, not limits established by the pinned upstream import entry points.
2. JSON array decoding uses JsonReader but still constructs a complete `List<LegadoBookSource>`; each descriptor retains `rawJson` and JS/rule payloads.
3. `BookSourceImportCoordinator.decodeText()` makes UTF-8 byte-array copies for size checks; codec checks size again. Manifest children accumulate into another complete list.
4. `FileBookSourceCatalog.importSources()` reads the complete existing catalog into full descriptors, builds a second LinkedHashMap merged collection, serializes it, and publishes a complete runtime snapshot. The writer streams bytes but does not make the merge pipeline streaming.
5. `readSources()` reads the complete persisted catalog into ByteArrayOutputStream and then decodes it.
6. Source manager reopen was separately changed to use a lightweight streaming index and 30-row pages, but the 1,200-source Robolectric regression on the repair HEAD is still pending exact-HEAD execution.
7. Pinned upstream `ImportBookSourceViewModel.importSelect()` compares local/imported `lastUpdateTime`, defaults selection to new/updated sources, and can preserve local name, group, enabled/enabledExplore and customOrder according to import preferences. The current host direct import path does not provide this comparison/selection/preservation workflow.
8. Pinned upstream DAO uses `INSERT OR REPLACE` keyed by `bookSourceUrl`; duplicate IDs in one import resolve last-write-wins. Do not alter this without new pinned-source evidence.

## Goal

Make large imports and catalog reopen safe on constrained Android devices without truncating or clearing existing user data, while preserving pinned Legado import identity/duplicate semantics and the host's existing atomic-write/recovery guarantees. Re-evaluate host-only size/count limits only after the import and merge path no longer requires whole-catalog object materialization. Do not claim unbounded import capacity; any retained safety budget must be explicit, measured and tested.

## Pre-change source/caller audit

- Upstream: `ImportBookSourceViewModel.importSource/importSourceUrl/importSourceText/importBookSourceJson/importSelect`, `BookSourceImport.kt`, `BookSourceDao.insertSources/insert`.
- Host: `BookSourceImportCoordinator`, `LegadoBookSourceCodec`, `FileBookSourceCatalog.importJson/importSources/readSources/writeSources`, `SourceRevisionRegistry.publishSnapshot`, `SourceCatalogActivity` network/text/file import and list rendering.
- Existing consumers of catalog snapshots and import entry points must be searched before implementation; preserve runtime source lookup, invalidation, duplicate handling, source ordering and atomic rollback.
- Existing focused tests: `BookSourceImportCoordinatorTest`, `LegadoBookSourceCodecTest`, `FileBookSourceCatalogLifecycleTest`, `FileBookSourceCatalogOrderTest`, `BookSourceNetworkImporterTest`, `LegadoJsBookSourceExtractorTest`, `SourceBookImportUriTest`.

## Allowed files

- `app/src/main/java/app/badcat/client/BookSourceImportCoordinator.kt`
- `app/src/main/java/app/badcat/client/FileBookSourceCatalog.kt`
- `app/src/main/java/app/badcat/client/SourceCatalogActivity.kt` (import flow and existing catalog screen only; no redesign)
- `integration-contract/src/main/kotlin/app/badcat/engine/LegadoBookSourceCodec.kt`
- `integration-contract/src/main/kotlin/app/badcat/engine/SourceRevisionRegistry.kt` only if snapshot ownership requires it and after all callers are audited
- focused tests under `integration-contract/src/test/`, `app/src/test/`, and `app/src/androidTest/`
- `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`
- this task audit

No new branch; the only workflow edit permitted for this task is to make the existing Android build default to first-layer-only, explicitly gate the second-layer Reader/eight-category jobs, and prevent automatic CI cancellation. No original APK/data access, no user-data clearing/migration, no UI redesign, no unrelated runtime/API changes.

## Compatibility and regression risks

- Streaming writes must preserve AtomicFile finish/fail behavior and old catalog recovery.
- Existing source descriptors and unknown JSON/rule/JS fields must remain byte/semantically intact except explicitly selected preservation/replacement fields.
- Preserve upstream source identity and duplicate-ID last-write-wins behavior.
- Do not silently overwrite local user preferences: compare update timestamps and preserve local name/group/enabled/enabledExplore/customOrder according to the pinned upstream import semantics, or explicitly expose an equivalent selection policy before committing.
- Preserve source replacement rule processing where the import flow supports it; do not bypass errors or mark failed replacements importable.
- Snapshot publication must not reintroduce a full duplicate object graph on the UI thread or leave runtime readers with stale data.
- Cancellation/failure at any point must leave the previous catalog intact; no partial catalog or data loss.
- JSON object/array, top-level sourceUrls, URL-fetched child JSON/JS, local URI/text and pure-JS source extraction must keep their current upstream-compatible dispatch distinctions.
- Resource caps are host policy, not upstream behavior. Do not raise/remove them speculatively; measure and test memory, disk, and runtime costs first.

## Required tests / acceptance

1. Large JSON fixtures at 1,200, 5,000 and 10,000 descriptors, with realistic distributions of small/large rules, mainJs/jsLib, unknown fields and duplicate IDs. Include aggregate manifest children without executing public third-party scripts.
2. Assert peak retained object shape is bounded by batch/window design (or provide deterministic allocation/memory evidence); tests must exercise production entry points, not only a helper parser.
3. Import into a pre-populated catalog and verify existing unrelated records, ordering, unknown fields, runtime invalidation, and atomic rollback on parse/write/cancellation failures.
4. Differential fixtures for pinned upstream update selection and preservation of local name/group/enabled/enabledExplore/customOrder; ensure unchanged/older imports do not silently replace local records.
5. Reopen Source Management with 1,200/5,000/10,000 records; index count/order/search/pagination and on-demand actions remain correct without loading all full descriptors or constructing all Android rows.
6. Verify 32 MiB/5,000 and manifest 100/500 limits against upstream behavior and actual measured device capacity; any policy change needs explicit boundary tests and documented rationale.
7. Run focused coordinator/codec/catalog tests first, then the Third-category first-layer set: contract tests, fixed-version Rhino dependency verification, restricted Rhino host tests, and Third-category App unit tests. Exact-HEAD results only. Do not run eight-category full acceptance until the entire user-designated category is complete.
8. Inspect test reports and CI job logs; do not claim tests passed if not executed. No APK delivery until its required gates are satisfied.

## Exit criteria

- Import and reopen no longer materialize duplicate whole-catalog object graphs or create unbounded UI rows.
- Existing catalog survives interrupted/failed import.
- Pinned upstream duplicate, update-selection and local-preference preservation behavior is matched or any deliberate UI adaptation is documented and tested.
- Large-corpus focused tests pass on exact final HEAD; all unresolved capacity/compatibility differences remain explicitly listed.

## Implementation snapshot — unverified on device / CI

- Source implementation HEAD: `85dd3122c5541e1414ca955986be78776d939509`.
- `FileBookSourceCatalog.importSources()` no longer calls `readSources()` and no longer constructs a full existing-catalog `List` plus merged `LinkedHashMap`. It opens the old AtomicFile reader before starting the atomic replacement, parses one existing JSON object at a time, writes the merged array incrementally, computes the source revision map from raw JSON, and commits/rolls back through AtomicFile.
- Existing source identities retain their prior catalog position; newly imported identities append in first-seen order; duplicate imported IDs still use the last descriptor, matching pinned DAO REPLACE behavior.
- Added `SourceRevisionRegistry.publishRevisions()` so catalog import can publish lightweight ID/hash state without constructing another full `BookSource` snapshot.
- Compared pinned `ImportBookSourceViewModel` more precisely: an existing source is selected for update only when imported `lastUpdateTime` is strictly newer; local `customOrder` is always preserved. `importKeepName`, `importKeepGroup`, and `importKeepEnable` default false upstream, so overwriting those fields is not inherently a default-behavior mismatch; optional preference parity remains open.
- Added lifecycle coverage for a 2,000-record existing catalog merged with 2,000 incoming records, preserving unrelated entries and order, plus older/newer timestamp and local customOrder behavior. Tests are authored only; no execution is claimed.
- **Superseded by the 2026-12-07 Reader repair:** production network/file/text import now decodes JSON arrays one source at a time into disk staging; the coordinator no longer returns a full `List<LegadoBookSource>`. `setEnabled()` and `remove()` use the streaming `rewriteCatalog()` path. `all()` and `exportJson()` still materialize complete results by contract. The 32 MiB/5,000-source and 100/500-manifest caps remain unchanged and are known compatibility differences from upstream; do not describe them as upstream limits.
- No CI was manually started/cancelled; no workflow or branch structure changed; no user data was read or modified.

 
## Streaming implementation checkpoint — 2026-12-07

- Implementation commits: 54d1728b4903d658fc1e76b06a53b0d257f9ce33 (disk staging and atomic merge), 7989410e399a45ee1eecbe883067a72cbd357a80 (streaming setEnabled/remove), 9161ad65a158a899e9f7f9a56d0fc6f204e0f872 (allocation-free UTF-8 size checks), 1b8fc23e4590ff3a9551a2b006cfde1579e88c98 (route importJson through disk staging). Test commits: cc236f948329a44cd85069e20ec3b6746f4c4612 and 1d2a40a0ae975060e8184f6b551f15b50cf92625.
- Production text, network, selected-file, and catalog importJson paths now use callback decoding and disk staging; Activity paths call decodeTextEach, which emits one decoded source at a time. JSON arrays are parsed one element at a time; manifest children are fetched sequentially and emitted without building a combined descriptor list. Existing decodeText and codec list APIs remain for compatibility callers/tests.
- Activity import writes each descriptor to a disk-backed staging file as a length-prefixed JSON record. The in-memory staging index stores source ID → record offset only; duplicate IDs replace the offset without changing first-seen order. The staged catalog merge reads one incoming descriptor at a time and commits via AtomicFile only after all parsing/fetching succeeds.
- Added staged merge test coverage for 2,000 staged entries and the configured 5,000-source boundary, duplicate last-write-wins, newer timestamp replacement, customOrder preservation, and raw unknown fields. Added callback decoder/coordinator tests, large-catalog mutation coverage, and UTF-8 byte-count tests. These tests are authored but not executed.
- Parsing and stage writes run on Dispatchers.IO so the Activity main thread does not perform the heavy work.
- setEnabled and remove now use streaming atomic rewrites; all() and exportJson() intentionally still materialize complete runtime/export results. The management index retains lightweight metadata for up to 5,000 rows and renders a bounded 30-row page.
- Remaining limits remain 5,000 source records and 32 MiB per document/catalog; manifest default/max remain 100/500. No capacity increase is claimed. UTF-8 byte-limit checks now count bytes without allocating another full input byte array.
- Superseded: network response and selected-file contents now enter the production import path as bounded Readers; no response-sized ByteArray/String copy is created. Direct EditText import reads the existing CharSequence incrementally without creating another full-size String. JS documents and one current JSON source descriptor still require bounded per-document materialization.
- No CI was manually dispatched/cancelled; no workflow files or branches were changed; no user data was cleared. Device/CI verification and APK assembly remain pending.


## 2026-12-07 — exact-HEAD revalidation and repair preparation

- Re-read the current branch's AGENTS, master workflow, category-3 checklist and this task registration before continuing. Current branch HEAD at inspection: `1bebf0b45b681faa9c6c0370f730bccdf294cf15`; pinned Legado SHA remains unchanged.
- GitHub Actions run #5286 / ID `47755014925` actually tested older code SHA `1b8fc23e4590ff3a9551a2b006cfde1579e88c98`, not the current docs-only HEAD. It is not exact-HEAD acceptance.
- BookSource import job `146416566572` failed at `:app:compileDebugKotlin` before executing its test assertions. Seven compiler diagnostics all originate in `FileBookSourceCatalog.kt`: public `listIndex` exposes internal `BookSourceCatalogIndex`; three calls incorrectly invoke instance method `revisionOfRawJson` as a static method; two calls pass `LinkedHashSet` to a `List` parameter; public `importStagedSources` exposes internal `StagedBookSourceImport`.
- Catalog lifecycle job `146416566503` failed before test execution for a separate validation-environment mismatch: its restore step copies upstream `5.3.0-legado.4` into that coordinate, while `legado-rhino/build.gradle.kts` requires the API-28-patched `5.3.0-legado.4-badcat.1` artifact. This is not a catalog lifecycle assertion failure. Workflow files remain outside this task's allowlist and will not be modified here.
- WebView-focused job `146416566619` also failed dependency resolution for the missing `.4-badcat.1` artifact after its contract and artifact-identity checks completed; this does not establish a restricted-host behavior failure.
- Prepared source corrections: make the two app-internal catalog entry points `internal`; route raw JSON revision calculation through `SourceRevisionRegistry.processWide`; pass replacement IDs as a List to the cleanup helper; use allocation-free `utf8Size` for per-record storage accounting. Added a production-entrypoint regression that submits 10,000 descriptors and asserts rejection leaves the pre-existing catalog intact.
- These are prepared changes only at this checkpoint; no branch ref has been moved and no new CI has been started. No test result is claimed.
- Remaining task gaps: network and selected-file entrypoints still materialize a bounded full response/document before staging; manager index still decodes each complete source object transiently; actual 1,200/5,000/10,000 reopen behavior and peak memory remain unmeasured; source capacity/resource limits remain unchanged pending evidence.
- **User's explicit gate:** never start the eight-category full acceptance without first asking in the current conversation and receiving an explicit approval. A commit that automatically triggers that workflow must not be pushed before approval. No active CI is to be cancelled as routine cleanup.
- Status remains REGISTERED / IN PROGRESS / NOT VERIFIED. This task's first-layer scope only; no eight-category acceptance, APK delivery or device success is claimed.

## CI trigger and cancellation guard — 2026-12-07

- Run #5286 / ID `47755014925` has now completed with FAILURE; there are currently no queued/in-progress runs on the integration branch. Its results remain bound to old code SHA `1b8fc23e4590ff3a9551a2b006cfde1579e88c98`.
- Inspected the existing `.github/workflows/android-build.yml` trigger and job graph read-only: a push changing app source/test files triggers the `Android debug build` workflow (only `docs/**` is ignored). It is explicitly named “Full compatibility validation + Debug APK”, has `concurrency.cancel-in-progress: true`, runs the `layer-2-reader` reusable workflow and the `layer-3-runtime` reusable workflow, and includes its own superseded-run cancellation job.
- Therefore pushing the prepared app fix would not be a narrow first-layer-only run: it would automatically start the second-layer Reader validation as well as the full configured compatibility workflow. This task explicitly excludes workflow edits, so no workflow was changed to bypass that behavior.
- No branch update has been made. The prepared commit object is not referenced by the branch and has not triggered CI. Ask the user before pushing/starting the workflow, because the workflow includes the next layer and the user requires explicit approval before eight-category complete acceptance.
- The previously cancelled runs #5281–#5285 are historical results from prior pushes; this task did not cancel them. No active CI has been cancelled in this task.


## 2026-12-07 — user clarification: two validation layers; first-layer execution authorized

- User clarified that saying “开始” or “继续” is approval to execute the currently stated scope; do not repeatedly ask for permission to do the same first-layer work.
- Validation has exactly two layers. First layer: self-authored feature and contract tests, fixed-version Rhino dependency verification, restricted Rhino host tests, and third-category App unit tests. “Third category” is a product category, not a third validation layer. Second layer: eight-category full acceptance, which still requires a separate explicit ask and approval before start.
- The previous .github/workflows/android-build.yml contradicted this by push-triggering reader and runtime reusable workflows, using a job labelled “Third-layer”, and auto-cancelling active runs. The user has authorized proceeding with first-layer-only work. The workflow is therefore narrowly corrected: push/default dispatch executes only assemble-debug (the first-layer validation suite); Reader and eight-category jobs are gated behind an explicit workflow_dispatch boolean input; concurrency no longer cancels active runs; the superseded-run cancellation job is removed.
- This workflow adjustment is a prerequisite to safely pushing the already-prepared source/test repair. It does not start second-layer acceptance and does not cancel any existing CI.
- Exact-HEAD first-layer results remain pending until the corrected commit is pushed and its run is inspected. The prepared 10,000-source regression and compile fixes remain unverified until that run executes.


## 2026-12-07 — final two-layer boundary and corrected first-layer workflow

- User's latest rule is exhaustive: Layer 1 contains only (1) self-written feature/functionality and contract tests, (2) fixed-version Rhino dependency verification, (3) restricted Rhino host tests, and (4) Third-category App unit tests. Every other check/build/acceptance is Layer 2, including APK assembly/DEX, API 28/35 emulator/device validation, WebView instrumentation, G2d probes, broad source E2E and public-source smoke.
- Current branch workflow was found to have approval-gated Reader/eight-category jobs, but its main assemble-debug job still ran second-layer API 28/35 instrumentation, APK/DEX, broad source smoke and other unrelated checks by default. This was a real workflow-scope defect; the already-running #5287 snapshot is not cancelled because the user has not asked to cancel active CI.
- Workflow corrected on the integration branch: all non-first-layer steps are now gated by inputs.run_eight_category_acceptance; the default push path keeps only contract/model contract tests, pinned Rhino dependency verification/setup, restricted-host coverage through the Third-category App unit profile, and the unit-test evidence upload. API 28/35, G2d, broad source, ABI, APK/DEX and source smoke steps are behind the explicit second-layer input. The first-layer aggregate remains active on default runs. Job ID is now first-layer-validation. Commits: 6e70cf924a8c2c5f866bc01f7a1c2ef14d47eda0, f91ff9aa3d51cbdd15ac06531a38ced4fcb8befd, 4ca0a0f72c15f17040784fad3a6317e0c6ceef09, 0d7055af084172b8d135dfadb451528326433fb5.
- Run #5287 / ID 47758322617 is bound to pre-correction SHA f04138a1e09c0af695c78af07cb43a23797effe4; it remains in progress. Contract tests and pinned Rhino artifact verification completed successfully; the Third-category App unit suite failed. API 28 instrumentation ran (success), API 35 WebView instrumentation was still in progress at last poll; APK and public-source steps had not yet run. Second-layer Reader/eight-category reusable jobs were skipped. This run is not valid evidence for the new workflow or current branch HEAD; no result is claimed for the failed App suite until logs/JUnit are inspected.
- Exact current branch HEAD at workflow dispatch is 0d7055af084172b8d135dfadb451528326433fb5. New first-layer-only run #5289 / ID 47760367915 is queued/pending on this exact SHA. No active CI was cancelled. Inspect its four allowed validation items and verify all second-layer steps are skipped before recording results.
- Task remains IN PROGRESS / NOT VERIFIED. Large-corpus and streaming regression tests are authored but not executed on the current head. Network/file transport no longer starts from a full response String/byte buffer. The 1,200 heavy-payload, 5,000 capacity, and 10,000 rejection cases have not yet been run on the current head; peak memory and real-device reopen behavior remain unmeasured.


## 2026-12-07 — confirmed source-manager reopen bottleneck and repair

- Re-opened the manager path and traced `SourceCatalogActivity.onCreate -> refreshCatalog -> FileBookSourceCatalog.listIndex`. The screen already paginates to 30 Android rows, but `listIndex` still parsed every stored source into a complete Gson `JsonElement`, serialized it back to a full JSON string, and decoded a full `LegadoBookSource` including rule JSON, `mainJs`, and `jsLib`, only to discard those large fields immediately.
- This was a concrete avoidable CPU/allocation spike on every manager reopen and a likely contributor to the reported freeze after a large import. The separate network/file response-buffering issue was subsequently repaired by the Reader-to-staging transport change below.
- Repair in progress: replace the list-index full-object decode with a field-only `JsonReader` pass. It reads only identity/name/enabled/explore/login UI/login-check/custom order metadata and calls `skipValue()` for large runtime/rule/unknown fields. Full descriptors remain loaded only for explicit source-specific actions.
- Strengthened the existing 1,200-source manager-index regression fixture: each source now carries 4 KiB `mainJs`, 4 KiB `jsLib`, and 4 KiB nested rule payloads. The test still asserts count, enabled count, ordering, and that script/rule content is not retained in management rows.
- No CI was started, no APK was built, and no active run was cancelled. Focused first-layer test execution remains pending; do not count the current patch as verified until the exact code head is tested.


## 2026-12-07 — streaming network/file import transport repair

- Added a Reader-based JSON codec entry point with streaming nesting validation. It parses each array item individually and leaves ownership/closure of the supplied Reader with the caller.
- Added `BookSourceImportCoordinator.decodeReaderEach`: it enforces one aggregate UTF-8 byte budget across the root document and sequential manifest children, emits each descriptor immediately to disk staging, rejects nested manifests, and materializes a String only for JavaScript source extraction.
- Added `BookSourceNetworkImporter.fetchEach`: HTTP response bodies are decoded directly from a bounded UTF-8 stream; the former response-sized `ByteArrayOutputStream -> toByteArray -> String` chain is removed from the production network path. Existing `fetch()` remains as a compatibility wrapper.
- Changed `SourceCatalogActivity` network and local-file imports to feed Readers directly into the staging pipeline. Local files retain strict malformed-UTF-8 rejection; network responses retain Legado's default UTF-8 replacement decoding. Manifest child URLs remain sequential.
- Added coordinator Reader-path regression tests for manifest child ordering and the shared aggregate byte budget.
- Remaining materialization: direct text pasted into the Android EditText already exists as a String; JS source documents still need one bounded String for Rhino extraction; each individual JSON source object is materialized once at a time to preserve its complete unknown fields. The source-count, byte and manifest caps are unchanged.
- No CI, APK build, device test or second-layer validation was started. Code and tests are not verified until the first-layer checks run on the exact final head.


## 2026-12-07 — implementation checkpoint after source-manager and streaming-import repairs

- Source implementation checkpoint: `68db9fe7f9d0e39c44680969499dd7c5774d6497`; latest branch HEAD after workflow boundary correction: `9380f7d10c4be8d5050bc7eac64551e5284cb0bd`. No workflow file was changed in this repair sequence; all source/test/doc commits used `[skip ci]`. No CI was started on this exact HEAD, no APK was built, and no active CI was cancelled.
- Source-manager reopen: `FileBookSourceCatalog.listIndex()` now reads only metadata through `JsonReader`; it skips large rule/script/unknown fields instead of building a complete `JsonElement`, serializing it, and decoding the full source model. The catalog reader retains the per-source nesting and field-count ceilings. The 1,200-source heavy-payload fixture now includes 4 KiB each of `mainJs`, `jsLib`, and nested rule data; the existing 5,000-source boundary and 10,000-source rejection tests remain.
- Import transport: JSON from network and local files now flows from a bounded Reader into callback decoding and disk staging. Manifest children are fetched sequentially and share one aggregate UTF-8 budget. Local files retain strict malformed-UTF-8 rejection; network uses the pinned Legado default UTF-8 replacement behavior. Direct EditText import reads the existing CharSequence incrementally without creating another full String copy. Only JS documents and the current individual JSON source object are materialized.
- Added/updated tests: Reader manifest sequencing and aggregate byte budget; streaming HTTP response consumption and bounded response stream; streaming JSON nesting; persisted catalog nesting-boundary parity; heavy 1,200-source index fixture; pinned upstream network expectations.
- Run #5289 / ID `47760367915` was executed on the old SHA `0d7055af084172b8d135dfadb451528326433fb5` and failed 2 App tests. Upstream source at pinned Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a` confirms that URL user-info does not synthesize an Authorization header and that a 205 response with a non-zero payload is invalid under the pinned OkHttp 5.4.0 transport. The two test expectations were corrected; production network policy was not weakened or changed to force those invalid expectations.
- Remaining gaps: the 32 MiB response/aggregate limit, 5,000-source limit, and 100/500 manifest limits remain Badcat-specific compatibility differences; their removal/expansion has not been authorized or implemented. Full import-preview/selection parity still needs a separate upstream comparison. The current tests have not been executed; exact-HEAD Layer-1 validation remains pending. Do not run APK/API/WebView/device/eight-category Layer-2 validation without the user's separate approval.


## 2026-12-07 — move upstream runtime model unit tests to Layer 2

- Final step-by-step workflow audit found `:legado-runtime:testDebugUnitTest` was still executing by default. This is the upstream runtime model test suite, not one of the user's four Layer-1 items.
- Added `if: inputs.run_eight_category_acceptance` to only that step. The self-written `:integration-contract:verifyPinnedLegadoRuntimeJar :integration-contract:test` remains in default Layer 1; Rhino dependency verification/setup and the restricted Rhino/App test lane remain default; API/device/WebView/APK/DEX/G2d/source E2E remain second-layer gated.
- No CI was started by this correction. The next first-layer run must verify that the upstream model test step is skipped while all four permitted Layer-1 items execute.


## 2026-12-07 — latest branch/workflow boundary verification

- Latest branch HEAD: `9380f7d10c4be8d5050bc7eac64551e5284cb0bd`.
- Default first-layer workflow steps were parsed by step boundaries and verified: contract unit tests run by default; pinned source verification and fixed Rhino dependency restore/verification run by default; Third-category App unit suite runs by default. The upstream `:legado-runtime:testDebugUnitTest` step is now gated by `inputs.run_eight_category_acceptance`. API 28/35, WebView, G2d, APK/DEX, broad source E2E and the two reusable acceptance jobs remain gated.
- There are no workflow runs attached to this exact HEAD. No CI was started; old #5289 remains a failed run on its old SHA and was not cancelled. Its two incorrect network-test expectations were corrected against the pinned upstream OkHttp 5.4.0 source.
- First-layer validation is still NOT RUN on the repaired code. The task is code-complete for this repair pass but NOT VERIFIED.


## 2026-12-07 — follow-up memory-path review

- Source-manager index no longer materializes the complete `loginCheckJs` string just to decide whether to show the login-check action; it skips that field through `JsonReader` and records non-null presence.
- Catalog merge/mutation paths now decode an already-parsed `JsonObject` directly instead of serializing it to a String and parsing it again. This removes one full object-tree allocation per existing source while scanning a large catalog.
- Staged catalog byte accounting uses the codec's allocation-free UTF-8 counter. The manager page filter counts matches and retains only the visible 30-row page instead of allocating a second full filtered list on every keystroke; enabled count is reused from the index.
- Extended the 1,200-source heavy-payload regression fixture with a 4 KiB `loginCheckJs` field. Aligned the bounded HTTP stream test class name with the focused test selector.
- Exact-HEAD execution remains pending. The authorized remote checkout could not be synchronized to HEAD `43552254d5b83b196b28fc3bf9e8c59d98cd4fff` because GitHub fetch terminated with a TLS transport error; its pre-existing dirty workspace was left untouched. No CI, APK, device test, or Layer-2 validation was started.


## 2026-12-07 — strict UTF-8 persisted-catalog repair

- Exact base HEAD: afb048a58b210f523a8750dad9bb220872ee2e0f; branch integration/legado-upstream-runtime; pinned Legado SHA unchanged.
- Caller audit: openCatalogReader() is shared by the lightweight management index, selected-source load, both import merge paths, and streaming mutation rewrites. Its previous InputStreamReader(..., Charsets.UTF_8) silently replaced malformed byte sequences, unlike the existing readSources() path which uses a UTF-8 decoder configured with CodingErrorAction.REPORT.
- Risk: malformed persisted bytes could be shown as replacement characters by the manager and, more seriously, parsed and rewritten during a later import/mutation, silently changing stored user data.
- Repair: use a strict UTF-8 decoder in the shared persisted-catalog reader so every caller fails closed consistently; network response decoding remains unchanged and continues to follow the pinned upstream replacement behavior.
- Regression: added a production-path test that writes malformed UTF-8, expects listIndex() to fail, then attempts a staged import and asserts the original catalog bytes survive AtomicFile rollback unchanged.
- Validation: test authored but not executed. The authorized remote checkout is stale and dirty; an isolated git ls-remote attempt timed out after 12 seconds. No CI, APK, device, or Layer-2 validation started. Status remains IN PROGRESS / NOT VERIFIED.
## 2026-12-07 — follow-up scope: bounded source-manager page materialization

- **Reason:** after the user's report that reopening the import/source-management screen can freeze before a new import starts, the current SourceCatalogActivity.onCreate -> refreshCatalog -> FileBookSourceCatalog.listIndex path was re-audited. The index avoids full source descriptors and the view layer creates only 30 rows, but listIndex() still retains and sorts metadata objects for the entire catalog (up to 5,000) before the first page is rendered. This is avoidable retained heap and sorting work on every screen entry.
- **Additional target:** replace the all-items metadata result used by the Activity with an IO-backed page query that scans the catalog but retains only the requested page window (first page is capped at 30 metadata rows), while preserving total count, enabled count, search filtering, customOrder/original-order tie breaking, and existing on-demand full-source actions.
- **Additional allowed files:** app/src/main/java/app/badcat/client/FileBookSourceCatalog.kt, app/src/main/java/app/badcat/client/SourceCatalogActivity.kt, app/src/test/java/app/badcat/client/FileBookSourceCatalogLifecycleTest.kt, and this task audit only. Existing allowlist remains otherwise unchanged.
- **Caller audit:** SourceCatalogActivity.refreshCatalog/renderCatalogPage is the production UI consumer of listIndex; lifecycle tests exercise it. Keep listIndex() only if another confirmed caller requires full metadata, otherwise migrate the Activity to the bounded page API and avoid retaining the full index in Activity state.
- **Compatibility risks:** page order must remain (customOrder ASC, originalIndex ASC); filtering must produce the same count and page boundaries as the current in-memory filter; next/previous and empty-page behavior must not skip or duplicate rows; parsing stays on Dispatchers.IO; no full descriptor, raw script, or Android row list may be materialized for non-visible sources.
- **Regression tests:** exercise page 1/page 2 with tied customOrder values, filtering, enabled count/total count, and a 1,200+ heavy-payload catalog; assert each returned page retains at most the requested page size while preserving exact order. Existing full-index tests remain as compatibility checks only if the API is still used.
- **Exclusions:** no changes to import security/TLS semantics, source count/byte limits, workflow files, CI triggers/cancellations, server execution, APK/device/API/second-layer acceptance, or original app/user data.
- **Status:** registered for implementation; no code changes or test results are claimed by this addendum.


## 2026-12-07 — bounded source-manager page materialization repair

- Follow-up audit found that the prior lightweight index still returned and sorted metadata for every stored source, even though the Activity displayed only 30 rows. The first screen entry therefore retained up to 5,000 metadata objects unnecessarily.
- Added FileBookSourceCatalog.listIndexPage(query, pageIndex, pageSize): catalog scanning remains on Dispatchers.IO; it counts total/enabled/matching sources while a reversed priority queue retains only the sorted window needed for the requested page. First-page retained metadata is capped at 30 rows.
- SourceCatalogActivity no longer stores the complete metadata index. Search, previous/next navigation, refresh after import/mutation, and page rendering request only the visible page. The existing customOrder ASC + originalIndex ASC order and case-insensitive name/URL search are preserved.
- Added regression coverage for 1,200 descriptors carrying 4 KiB mainJs, jsLib, loginCheckJs and nested rule payloads; verifies first/second page boundaries, bounded page result size, metadata-only rows, enabled/total counts, tied customOrder ordering and search-before-pagination.
- Code HEAD: 5dbf53df056ef046b012e0e973610acf8cdc64be. Changed files are limited to FileBookSourceCatalog.kt, SourceCatalogActivity.kt, FileBookSourceCatalogLifecycleTest.kt, and this task documentation.
- Validation status: tests have NOT been executed; no CI, server, APK, device or Layer-2 validation was started. This is an implementation checkpoint, not proof that the reported device freeze/crash is resolved.
- Remaining: each page request still scans the persisted catalog to compute exact counts/order, so CPU and disk read time remain O(N), although retained page metadata and Android rows are bounded. The 32 MiB/5,000-source/manifest caps and upstream import-preview/selection parity remain open. Exact-HEAD first-layer tests are pending.


## 2026-12-07 — stale page-scan cancellation and current implementation status

- Added cooperative cancellation checks every 32 catalog records in the page scan. Rapid search edits or navigation cancel the prior page job; the prior scan now exits promptly rather than continuing to consume IO/CPU behind the catalog mutex.
- Final implementation HEAD before this documentation update: dd10e549199704f1b1b290a09e8ac1c914d198ee.
- Validation remains NOT RUN on this exact code HEAD. No CI run, server, APK, device test or second-layer acceptance was started. Do not interpret the implementation commits as proof of a runtime fix.
- Remaining technical cost: each page/search request scans the persisted JSON catalog to calculate exact total/enabled/matching counts and identify the sorted page. Retained metadata is bounded by the requested page window, but scan time remains proportional to catalog size. A persisted sidecar index or measured device optimization is not part of this repair pass.


## 2026-12-07 — prevent oversized sourceUrls manifest materialization

- **Finding:** `LegadoBookSourceCodec.forEachImportDocument(Reader)` currently parses an entire top-level object with `JsonParser.parseReader(...).asJsonObject`, then converts its complete `sourceUrls` JsonArray to a `List<String>`. `BookSourceImportCoordinator` checks `maxManifestUrls` only after this allocation. A manifest under the 32 MiB text ceiling can therefore allocate a much larger Gson object graph and URL list before the configured 100/500 URL limit rejects it.
- **Scope:** stream the top-level manifest object's fields; parse `sourceUrls` entries one at a time and enforce the caller's manifest count limit before appending each entry. Preserve the current URL coercion and validation semantics, reject nested manifests as before, and keep ordinary BookSource objects' unknown fields intact.
- **Allowed files:** `integration-contract/src/main/kotlin/app/badcat/engine/LegadoBookSourceCodec.kt`, `app/src/main/java/app/badcat/client/BookSourceImportCoordinator.kt`, focused tests in `integration-contract/src/test/` and `app/src/test/`, plus this audit and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`. No workflow changes, CI, server, APK, device, or Layer-2 work.
- **Regression:** over-limit manifest with many URLs must fail as soon as the first excess URL is encountered, before any child fetch; retain coverage for null/blank/primitive/object URL values, valid manifests, nested manifest rejection, and aggregate byte accounting.
- **Status:** finding registered for implementation; no code/test result is claimed yet.


## 2026-12-07 — bounded sourceUrls manifest parsing implementation checkpoint

- Static caller review found the top-level sourceUrls manifest path materialized the entire root JsonObject and then its full JsonArray/List<String> before checking the coordinator's 100/500 URL limit. A valid but very large manifest could therefore allocate a large Gson tree/list before rejection.
- Added `LegadoBookSourceCodec.forEachImportDocumentBounded` for Reader inputs. It reads the top-level object field-by-field, parses sourceUrls entries sequentially, and throws immediately when the caller's URL ceiling would be exceeded. The previous `forEachImportDocument` signatures remain as compatibility wrappers using the codec's default ceiling; ordinary BookSource object fields and non-primitive sourceUrls coercion remain preserved.
- `BookSourceImportCoordinator.decodeReaderEach` now passes its configured `maxManifestUrls` directly into the bounded parser. The later count check remains as a defensive invariant. Added a 2,000-URL regression test with a tracking Reader asserting early stop, no child fetch, and the expected limit error.
- Implementation HEAD: `0c767e0f1653686a6f94c6008ab1bbae0f0da358` (branch `integration/legado-upstream-runtime`). Changed files: `LegadoBookSourceCodec.kt`, `BookSourceImportCoordinator.kt`, `BookSourceImportCoordinatorTest.kt`, and this task audit.
- Static review only: no tests or build were executed; no CI, server, APK, device, or Layer-2 acceptance was started. Exact-HEAD first-layer validation remains pending.
- Remaining bounded-memory caveat: each individual BookSource object is still materialized as one Gson object/model plus its `rawJson` string before being written to staging; staging currently creates a UTF-8 byte-array copy per source. Aggregate input is capped at 32 MiB, but peak memory for a single unusually large descriptor has not been measured. Existing-catalog merge parses one full existing descriptor at a time. Do not claim measured OOM safety until focused tests and memory profiling establish it.
- Other open R3 gaps remain: upstream import preview/selection and source replacement-rule parity; host-specific 32 MiB/5,000 source/100-or-500 manifest limits; and real-device manager reopen/import behavior.


## 2026-12-07 — eliminate per-record staging byte-array copies

- **Finding:** the disk spool still called `rawJson.toByteArray(UTF_8)` on append and allocated a second `ByteArray(recordSize)` on read. A single large descriptor therefore caused an avoidable full-record byte copy in addition to the live JSON string, parsed Gson tree/model and rule/script strings. The streaming transport and one-source-at-a-time parser did not remove this single-record OOM peak.
- **Repair:** staging now writes UTF-8 through an `OutputStreamWriter` directly to the length-prefixed `RandomAccessFile`, verifies the exact byte count using the allocation-free UTF-8 counter, and reads a record through a size-bounded InputStream + strict UTF-8 Reader. Added a Reader overload to the pinned codec that validates nesting, object shape and trailing data without first constructing an intermediate String. Record boundaries and strict UTF-8 rejection remain enforced.
- **Duplicate parse reduction:** `withEnabled` and `withCustomOrder` now decode their already-mutated `JsonObject` directly instead of serializing it to a String and parsing that String again.
- **Regression:** added a staged large UTF-8 descriptor round-trip fixture with CJK/emoji script content and unknown-field preservation.
- **Compatibility:** staging record layout remains a 4-byte length prefix plus UTF-8 JSON; import identity/order, last-duplicate-wins, timestamp selection, local customOrder, AtomicFile commit/rollback and source revision publication are unchanged.
- **Validation:** static source review only. No tests/build/CI were run; no server, APK, device or Layer-2 validation was performed. Peak memory is not measured and the full per-source Gson tree/model + rawJson string remains intentionally materialized once.


## 2026-12-07 — avoid decoding incoming sources that lose timestamp merge

- Current base HEAD: `405fe76872eb5c2abb3326e649f10d58dedf509f`.
- Finding: `importStagedSources` decoded every existing catalog object into a full `LegadoBookSource` (including script/rule model fields and a second `rawJson` string), then decoded the staged incoming object before deciding which timestamp won. Older/equal incoming records therefore caused avoidable full incoming materialization and duplicate old-source representation.
- Change: the staging ID/offset index now also retains the already-decoded incoming `lastUpdateTime`. The merge reads/validates only existing source merge metadata; it materializes a staged descriptor only when its timestamp is strictly newer, preserving the existing `customOrder`. Older/equal or absent incoming entries retain the existing JSON object and unknown fields. New regression covers older incoming data preserving local name, timestamp, customOrder and unknown fields.
- AtomicFile transaction, catalog position, duplicate last-write-wins, source revision publication, and runtime invalidation remain in the existing merge path.
- Static review only; tests/build/CI have not been run. No server, APK, device, or Layer-2 validation was started. Task remains IN PROGRESS / NOT VERIFIED.

## 2026-12-07 — post-commit review of staged merge memory path

- Exact branch HEAD reviewed: `0e4a51e81a0037cef10830a5676bb2957c05e399`; latest source commit is `[skip ci] fix: avoid materializing losing staged sources`.
- Confirmed improvement: `StagedBookSourceImport` stores the incoming timestamp alongside each source ID/offset. During `importStagedSources`, older/equal staged records are not decoded into a full incoming `LegadoBookSource`; strictly newer staged records are decoded and retain the existing local `customOrder`.
- Remaining concrete allocation path: the existing catalog record is still parsed with `JsonParser.parseReader(reader)` into a full `JsonElement`. If the staged timestamp is newer, that full old tree is still live while the staged descriptor is decoded and `withCustomOrder` materializes its JSON/model representations. If the old descriptor wins, `element.asJsonObject.toString()` creates a full serialized String before writing.
- The source-manager `listIndexPage` is bounded in retained page rows but still scans the full catalog for each request. This remains O(N) disk/CPU and has not been measured on the user's device. A persistent metadata sidecar is not yet justified because its atomic consistency/rebuild behavior has not been designed.
- No source/test/workflow change or validation was performed during this review. Tests/build/CI remain NOT RUN on exact HEAD `0e4a51e81a0037cef10830a5676bb2957c05e399`; no server, APK, device, or Layer-2 work was started.
- Next implementation target: replace the staged merge's per-record full `JsonElement` materialization with a validated token-copy path. It must preserve JSON values/unknown fields, top-level field-count and known-field validation, source identity/timestamp/customOrder coercion, strict UTF-8, nesting/trailing-data checks, AtomicFile rollback, output byte/source limits, revision hashes, and invalidation semantics. Add focused tests for old/new/equal timestamps, large nested scripts/rules, unknown fields, malformed types/depth, duplicate keys/IDs, and interrupted writes before considering a commit.


## 2026-12-07 — release old merge tree before decoding winning staged source

- Implementation commit: `1f8489570bb5338d7daeb30422cb458e77ae2949`.

- **Implementation checkpoint:** the staged merge now confines each existing catalog `JsonElement` to a short-lived inspection function. That function returns only source ID, local `customOrder`, the winner decision, and (only when the old record wins) its normalized JSON string. The caller decodes a newer staged descriptor only after the inspection function has returned, so the old Gson tree is no longer reachable from the merge caller during incoming model/script/rule materialization.
- The newer-wins path no longer serializes the losing old JSON tree to a String. The old-wins path still normalizes the old JSON object to the same Gson JSON string used previously, preserving the revision hash input and unknown fields. Existing timestamp comparison, duplicate incoming ID consumption, catalog position, local customOrder, revision publication, invalidation, and AtomicFile transaction remain in place.
- Added a production-path lifecycle regression with 256 KiB old/new script payloads, a strictly newer incoming timestamp, local customOrder preservation, and old/new unknown-field assertions.
- **Important limitation:** this is a targeted peak-overlap reduction, not the originally proposed token-streaming parser. Existing records are still parsed one at a time into a full JsonElement, and the old-wins path still creates one normalized raw JSON String. No deterministic heap bound or device memory measurement is claimed. Full token streaming remains deferred until duplicate-key semantics, field/type validation (including nested ruleContent.maxBatchSize), and revision-hash equivalence can be preserved without a large per-record buffer.
- Validation: regression test authored but NOT executed. No build, CI, server, APK, device, or Layer-2 validation was started. R3 remains IN PROGRESS / NOT VERIFIED.


## 2026-12-07 — decode newer staged source only once when preserving local customOrder

- **Finding:** after the prior peak-overlap mitigation released the old catalog tree, the strictly-newer path still called `staged.readSource()` to create a complete incoming model, then `withCustomOrder()` reparsed that model's `rawJson` into a second Gson tree and decoded a second model. This was a remaining avoidable per-source allocation peak.
- **Change:** the staged reader now accepts the existing local `customOrder` override. The codec applies it to the already-parsed staged JSON object before constructing the model and canonical `rawJson`. The newer-wins merge no longer creates the throwaway incoming model or reparses its raw JSON. The ordinary staged read path and existing `withCustomOrder` API remain available for other callers.
- **Regression extension:** the 256 KiB newer-wins lifecycle test now asserts the stored canonical JSON contains the preserved local order and that the published revision registry considers the loaded descriptor current.
- Validation remains pending on the exact resulting HEAD. No build/CI/APK/device/second-layer validation is claimed. R3 remains IN PROGRESS / NOT VERIFIED.


## 2026-12-07 — exact implementation snapshot and validation status

- Source/test implementation commit: `7073ee0eaa57ace50fe2b96911852de4552e2128`; preceding branch HEAD: `15257a31f0d59ad38bc2ba4366b46153d32d229e`.
- Changed production files: `FileBookSourceCatalog.kt` and `LegadoBookSourceCodec.kt`. Focused regression file: `FileBookSourceCatalogLifecycleTest.kt`.
- The new reader overload applies preserved local `customOrder` before model construction; the newer-wins path no longer decodes an incoming model and reparses it to produce a second model.
- **Exact-HEAD validation status:** no focused test, first-layer suite, build, CI, APK, device, or second-layer validation has been executed for this commit. The regression is authored only. R3 remains IN PROGRESS / NOT VERIFIED.


## 2026-12-07 — avoid structured exploreUrl materialization during manager reopen

- **Finding:** the lightweight manager index only needs to know whether `exploreUrl` is non-blank, but it routed object/array values through `JsonParser.parseReader(...).toString()`. That unnecessarily built a complete JSON tree and serialized string for a field whose UI use is only a boolean. A large structured value could therefore add avoidable allocation during every manager reopen.
- **Change:** the index now preserves the existing non-blank semantics for null, strings, numbers, booleans, objects and arrays, but calls `JsonReader.skipValue()` for structured values instead of materializing them. Empty objects/arrays remain non-blank, matching their compact JSON string forms.
- **Regression authored:** a 4 MiB structured `exploreUrl` value and an empty string verify the manager index keeps the same `canExplore` result. The test is authored only; no execution or memory measurement is claimed.
- **Scope:** only `FileBookSourceCatalog.kt`, its focused lifecycle test, this audit, and the category-3 overview were changed. No workflow, CI, server, APK, device, or Layer-2 action was taken. R3 remains IN PROGRESS / NOT VERIFIED.


## 2026-12-07 — R3 streaming old-record merge and manager-index reuse (implementation checkpoint)

- **Staged merge:** the existing-catalog record path now copies one canonical stored source directly from the validated JsonReader to the AtomicFile writer. It reads only merge metadata and validates the same known top-level field types, rule object forms, nested ruleContent.maxBatchSize, source ID, name-null rule, field count and JSON nesting/trailing-data constraints. Unknown fields and JSON values are copied without building a full JsonElement or a second full raw-JSON String.
- The old record is tentatively written before the timestamp decision. If a strictly newer staged record wins, the buffered writer is flushed and the just-written candidate (including its comma) is truncated from the AtomicFile output channel before the staged descriptor is decoded and written. If the old record wins, its streaming UTF-8 SHA-256 is published. AtomicFile rollback still protects the prior catalog if parsing, validation, size checks or writing fail.
- On-disk catalog entries are canonical Gson JsonObject.toString() output from existing import/rewrite paths. The streaming reader rejects duplicate top-level keys as a non-canonical/corrupt stored record; nested JSON values are streamed in order, and JSON text stored inside rule strings continues through Gson parsing for the existing rule validation semantics. This is not a change to duplicate-ID last-write-wins behavior for incoming sources.
- **Revision hashing:** SourceRevisionRegistry.revisionOfRawJson now uses a fixed 8 KiB UTF-8 encoder buffer, avoiding a full descriptor-sized byte-array allocation. Replacement behavior is retained for malformed surrogate input to match String.toByteArray(UTF_8).
- **Manager reopen:** a process-wide one-page result cache is reused across catalog/Activity instances. It stores only the requested page (at most 100 rows), keyed by query/page/size and file path, existence, length and modification time. It is invalidated after each successful AtomicFile catalog replacement. Reopening the same page avoids rescanning; a cold cache or a different search/page still performs the bounded metadata scan on IO, retaining only the requested sorted window.
- **Regression coverage authored:** canonical JSON copy/metadata parity, invalid nested maxBatchSize, large existing source stale/newer merge behavior and revision-current checks, cache invalidation after import/enable/remove, plus chunked UTF-8 hash equivalence for ASCII, CJK, supplementary characters, malformed surrogates and a large string. Existing 1,200-row manager, 5,000-source limit and 10,000-source rejection tests remain in place.
- **Validation status:** all new/affected tests are authored only and have NOT been executed. No build, CI, server, APK, device or Layer-2 acceptance was started. R3 remains **IN PROGRESS / NOT VERIFIED**. The 5,000-source and 32 MiB host limits remain unchanged; no unbounded capacity claim is made.
- **Remaining verification:** execute focused codec/catalog/revision tests on the exact final HEAD, then the required first-layer validation only when authorized by the workflow. Verify device import/reopen behavior and memory/latency before declaring the reported freeze/OOM resolved.


- **Implementation commits:** 316f7dad565c036b528ecab72a1b9166efd6d67e (streaming merge, bounded digest, initial manager cache), eadcc540567d68da028e15fe710cc795f27e0b8e (finalize digest encoder and remove duplicate page-index list copy), and 6b04e10daba9e0e46b5f7278e5cec2363628f295 (replace full-index cache with a bounded single-page cache).
- **Current implementation HEAD:** 6b04e10daba9e0e46b5f7278e5cec2363628f295 before this documentation-only update.


## 2026-12-07 — first-layer run #5290 failure and focused correction

- Run: [GitHub Actions #5290](https://github.com/xkszds/badcat-legado-client/actions/runs/47828446101), exact validation-trigger SHA `8703ce7f97db947fa45eb7db4f4a6de809d171fd`; result FAILURE.
- The pinned upstream source identity check passed and `:integration-contract:compilePinnedLegadoKotlin`, local contract compilation, and `:integration-contract:verifyPinnedLegadoRuntimeJar` completed. The contract suite executed 540 tests; 3 failed in the newly added `LegadoBookSourceCodecTest` streaming merge cases.
- Root cause: `copyStoredSourceForMerge` checked that the reader was positioned at `BEGIN_OBJECT`, but did not call `reader.beginObject()` before `hasNext()/nextName()`. Gson therefore threw `IllegalStateException: Expected a name but was BEGIN_OBJECT` for every object fixture. This is an implementation defect, not a source-data rejection.
- Repair commit: `bb9fc44a4bb5fe9e9378385fd975611fd5a7a165`; added the missing `reader.beginObject()` immediately after the root-object guard. Existing tests already cover canonical-copy parity, duplicate top-level-key rejection and invalid known-field rejection; no assertion was weakened.
- Run #5290 did not reach the Rhino artifact verification or third-category App unit tests because the contract suite failed first. The Reader and eight-category jobs were both skipped. No APK, emulator, live-source, or device validation ran.
- Exact repaired-HEAD tests remain pending. R3 remains IN PROGRESS / NOT VERIFIED; do not infer success from this correction.


## 2026-12-07 — first-layer run #5291 app-test compilation failure and correction

- Run: [GitHub Actions #5291](https://github.com/xkszds/badcat-legado-client/actions/runs/47829065626), exact tested SHA `bb9fc44a4bb5fe9e9378385fd975611fd5a7a165`; conclusion FAILURE.
- Exact run snapshot was confirmed from GitHub Actions metadata. The contract unit-test step completed successfully; the fixed pinned Rhino dependency artifact restore and verification steps also completed successfully.
- The third-category App unit-test step failed at `:app:compileDebugUnitTestKotlin`, before tests executed. Compiler evidence identified:
  1. `BookSourceNetworkImporterTest` was declared twice in the same package, once under `app/src/test/java` and once under `app/src/test/kotlin`. The resulting redeclaration made references in the latter test file unresolved.
  2. Two new lifecycle assertions called `toEngineSource()` on the host `BookSource` returned by `FileBookSourceCatalog.loadSource`; that conversion method belongs to `LegadoBookSource`, while `SourceRevisionRegistry.isCurrent` accepts the host `BookSource` directly.
- Focused test-only correction:
  - Renamed the bounded-response test class in the Java-root test directory to `BookSourceNetworkImporterBoundedResponseTest`, retaining both test files and all assertions.
  - Changed the two lifecycle assertions to pass the loaded host `BookSource` directly to `SourceRevisionRegistry.isCurrent`.
- Correction commits: `1c02e6561091a9efdee1ff86c231c751454b8d6b` and `bcfe543d8c77c05d954b10093f4d8d89b38a31d4`.
- The second-layer Reader and eight-category jobs remained skipped. No APK, emulator, live-source, device, server, or second-layer validation ran. The App test suite is not verified until a subsequent authorized first-layer run compiles and executes it.
- R3 remains IN PROGRESS / NOT VERIFIED. Do not infer import/reopen runtime resolution from these test-compilation corrections.


## 2026-12-07 — first-layer CI #5292 / #5293 exact results

- **#5292** — Run ID `47830537444`; exact tested SHA `1c02e6561091a9efdee1ff86c231c751454b8d6b`; conclusion FAILURE. Contract tests completed successfully. The pinned Rhino dependency steps were not reached in this run. App unit-test compilation failed before execution because two lifecycle assertions still invoked `toEngineSource()` on host `BookSource`; no App JUnit tests ran. This is the intermediate commit that renamed the duplicate bounded-response test class but did not yet include the lifecycle assertion correction.
- **#5293** — Run ID `47830543911`; exact tested SHA `bcfe543d8c77c05d954b10093f4d8d89b38a31d4`; conclusion SUCCESS. Verified exact run metadata and first-layer job logs:
  - pinned upstream Legado source identity check: success;
  - self-written contract test task: success (`:integration-contract:test`, Gradle build successful);
  - pinned Legado Rhino dependency artifact restore and verification: both success;
  - Third-category App unit suite: success; `:app:testDebugUnitTest` completed with `JUNIT_TESTS=575`, `JUNIT_FAILURES=0`, `JUNIT_ERRORS=0`, `JUNIT_SKIPPED=0`;
  - unit-test report and diagnostic artifacts uploaded successfully.
- The second-layer Reader and eight-category jobs were both **SKIPPED**. API 28/35 instrumentation, WebView tests, APK assembly/DEX checks, broad public-source checks and live-source E2E were not run. No device import/reopen or memory/latency measurement was performed.
- #5293 validates only its exact SHA above; it does not validate later branch HEADs or prove the R3 freeze/OOM symptom resolved. #5292 was not cancelled. No workflow changes or CI cancellation were performed in this checkpoint.
- **R3 status remains IN PROGRESS / NOT VERIFIED.** First-layer CI on #5293 is green, but required large-corpus import/reopen focused behavior, pinned upstream import-selection/local-preference parity, bounded memory evidence, and device behavior remain open.


## 2026-12-07 — production-path large-import stress tests added

- Added a lazy generated-Reader fixture exercising the same `BookSourceImportCoordinator.decodeReaderEach → StagedBookSourceImport.append → FileBookSourceCatalog.importStagedSources → listIndexPage/loadSource` pipeline used by the Activity import path.
- Added a 5,000-source success case with non-trivial `mainJs`, `jsLib`, nested rule data and unknown fields; it checks the 30-row manager page and on-demand full descriptor preservation.
- Added a 10,000-source overflow case that verifies decoding stops at the configured 5,000-source cap and the pre-existing catalog remains unchanged because the staged import is never committed.
- The generated Reader emits source records lazily, avoiding a second giant test-input String. These are test additions only; exact-HEAD first-layer validation is pending. No production behavior, workflow, APK, server, device or Layer-2 scope changed.


## 2026-12-07 — first-layer CI #5294 compile failure and focused test repair

- Run: [GitHub Actions #5294](https://github.com/xkszds/badcat-legado-client/actions/runs/47832805331), exact tested SHA `bb0a70018042d8ac3aa4e164c7c0e7878a13f23f`; conclusion FAILURE.
- Exact first-layer results: pinned upstream source identity check passed; `:integration-contract:test` passed; pinned Rhino dependency artifact restore and verification both passed. Third-category App unit-test compilation failed before JUnit execution.
- Compiler findings were confined to the newly added stress-test fixture:
  1. Kotlin string escaping in two unknown-field assertions was over-escaped, causing syntax/interpolation errors.
  2. The Java `String.getChars` method was not callable using that Kotlin syntax in the custom Reader.
- Focused test-only repair: assert the JSON field names using ordinary escaped Kotlin string literals and copy the current chunk with Kotlin `String.toCharArray().copyInto(...)`. The generated Reader remains lazy and does not build a full test-input JSON String.
- No production source, workflow, branch, or CI configuration changed. The next authorized first-layer run must compile and execute the App suite, including the 5,000/10,000 production-path stress cases. Second-layer Reader and eight-category jobs remain skipped. No APK/device/memory measurement is claimed; R3 remains IN PROGRESS / NOT VERIFIED.


## 2026-12-07 — first-layer run #5295: large-import limit assertion mismatch

- Run #5295 / ID `47833859897`; exact tested SHA `c52ad5ed1b3335a0f89936d2e779e085db621e6f`; overall FAILURE.
- Pinned upstream source identity verification passed; `:integration-contract:test` passed; pinned Rhino artifact restore and verification both passed.
- Third-category App unit tests compiled and executed: 577 tests, 1 failure. The sole failure was `FileBookSourceCatalogLifecycleTest.productionReaderPipelineRejectsTenThousandSourcesWithoutPartialCatalogCommit`, at the assertion requiring the error message to contain the Chinese phrase `超过限制`. The pinned codec's actual bounded-array error is `Book-source document exceeds the 5000 source limit`; the thrown exception is an `IllegalArgumentException`, so the mismatch is in the test's expected wording, not evidence of a production import defect. The subsequent staged-count, early-reader-stop and pre-existing-catalog-preservation assertions were not reached in this failed attempt and remain to be verified on rerun.
- Focused test-only correction: assert the stable `source limit` phrase emitted by the current parser. No production code or workflow change is included.
- Reader and eight-category jobs remained skipped. No APK, device, API 28/35, live-source or memory/latency validation ran. R3 remains **IN PROGRESS / NOT VERIFIED** until the corrected exact HEAD passes first-layer validation and device behavior is separately evidenced.


## 2026-12-07 — first-layer CI #5296 passed on corrected stress tests

- Run #5296 / ID `47838413393`; exact tested SHA `2627fbe02df7e3fdcd90d2eceb4402cc66d97739`; overall SUCCESS. [GitHub Actions run](https://github.com/xkszds/badcat-legado-client/actions/runs/47838413393).
- Pinned upstream identity check passed at `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- `:integration-contract:verifyPinnedLegadoRuntimeJar` and `:integration-contract:test` both completed successfully. The Gradle contract task ran with the authentic pinned Legado Kotlin sources compiled.
- Pinned Rhino dependency restore and verification steps both succeeded; the verified coordinate is `org.htmlunit:htmlunit-core-js:5.3.0-legado.4-badcat.1` (fork commit `76460c0312bfd351df6f2bb11168102cdb54170a`, packaging commit `3eb5071cdca4a357119d1063a53d5f2d47984ed2`, slot-map patch SHA-256 `11853a34f30a3eb1862134148c27827738a5d5734c42c4dca04b16d39f9caf8d`).
- Third-category App unit suite completed: `:app:testDebugUnitTest`; `JUNIT_TESTS=577`, failures 0, errors 0, skipped 0. This includes execution of the 5,000-source production-path staged-import/page/load regression and the 10,000-source overflow/early-stop/no-partial-catalog-commit regression. The prior #5295 message-only assertion mismatch is corrected; the later preservation and early-stop assertions now executed as part of the passing test.
- Reader and eight-category second-layer jobs were both SKIPPED. API 28/35 instrumentation, WebView instrumentation, APK assembly/DEX checks, public-source/live-source E2E, device import/reopen and memory/latency profiling did not run.
- This is first-layer validation success only for exact SHA `2627fbe02df7e3fdcd90d2eceb4402cc66d97739`. It does not prove the reported device freeze/OOM symptom is resolved or that capacity is safe above the configured 5,000-source / 32 MiB caps. Pinned-upstream import selection/local preference parity and cold reopen/device behavior remain open. R3 remains **IN PROGRESS / NOT VERIFIED**.


## 2026-12-07 — strengthen the 5,000-source reopen stress fixture

- The first-layer #5296 run passed the initial 5,000-source pipeline test, but review found its per-record JS/rule payload was only 64 repetitions of a short token. The separate 1,200-source regression already carries 4 KiB script/rule fields per source, but the 5,000-source case should also exercise a mixed realistic distribution near the configured 32 MiB document ceiling.
- Strengthened the generated production Reader fixture: every tenth descriptor now carries approximately 4 KiB each in `mainJs`, `jsLib`, and nested `ruleSearch.bookList`; other records remain small. The final descriptor is in the large cohort, so full descriptor preservation is still asserted. The overall generated document remains below the 32 MiB import cap.
- The 5,000-source case now explicitly invalidates the process-wide page cache and reopens through a new `FileBookSourceCatalog` instance before requesting the first 30-row manager page. This tests the cold metadata-scan path, not merely same-page cache reuse. Duplicate-ID last-write-wins behavior remains covered by the separate staged merge regression.
- This is a test-only strengthening; production code and workflow are unchanged. It requires a fresh exact-HEAD first-layer run. R3 remains **IN PROGRESS / NOT VERIFIED** pending that run and device/cold-start evidence.


## 2026-12-07 — first-layer CI #5297 passed on strengthened cold-reopen stress fixture

- Run #5297 / ID `47841858840`; exact tested SHA `66e60f9b6259b2e86610337f77ce19f1fbc9e081`; workflow conclusion SUCCESS. [GitHub Actions run](https://github.com/xkszds/badcat-legado-client/actions/runs/47841858840).
- Pinned upstream identity verification passed; `:integration-contract:verifyPinnedLegadoRuntimeJar` and `:integration-contract:test` completed successfully. Fixed pinned Rhino dependency artifact restore and verification both passed.
- Third-category App unit suite completed successfully: `:app:testDebugUnitTest`; `JUNIT_TESTS=577`, failures 0, errors 0, skipped 0.
- This exact run executes the strengthened 5,000-source production Reader import and cold manager-reopen path: every tenth source carries approximately 4 KiB in each of `mainJs`, `jsLib`, and nested rule data; the process page cache is invalidated and a new catalog instance loads the first manager page. The 10,000-source overflow/early-stop/no-partial-catalog-commit regression also remains in the passing App suite.
- Reader and eight-category second-layer jobs were SKIPPED. API 28/35 instrumentation, WebView instrumentation, APK/DEX checks, live/public-source E2E, physical-device import/reopen, and memory/latency profiling did not run.
- First-layer validation is green only for exact SHA `66e60f9b6259b2e86610337f77ce19f1fbc9e081`. It is stronger cold-reopen fixture evidence, not physical-device evidence and not proof the reported freeze/OOM is resolved. Host limits remain 5,000 sources and 32 MiB. R3 remains **IN PROGRESS / NOT VERIFIED**.


## 2026-12-07 — strengthen 5,000-source fixture to exercise the 32 MiB import boundary

- Review found the #5297 cold-reopen fixture generated about 6.85 MiB, not a near-limit payload as the previous note implied. The test has been corrected rather than treating that run as near-cap evidence.
- New fixture uses 5,000 lazily generated records with every second record carrying a 4,095-character value in each of `mainJs`, `jsLib`, and nested `ruleSearch.bookList`. The deterministic generated JSON size is approximately 31,745,561 UTF-8 bytes (30.27 MiB), about 94.6% of the 32 MiB cap; a reader-side byte/character count assertion enforces the 30–32 MiB range. The fixture remains lazy and does not retain a second complete input String.
- The production path remains `BookSourceImportCoordinator.decodeReaderEach → StagedBookSourceImport.append → FileBookSourceCatalog.importStagedSources → cold listIndexPage on a new catalog instance`. The separate 10,000-source case still checks early stop at 5,000 and preservation of the old catalog.
- Static call-path inspection confirms the Activity's network path uses `BookSourceNetworkImporter.fetchEach → decodeReaderEach → staged.append → importStagedSources`, so network response bodies are streamed into the same disk-staging/catalog transaction rather than first materialized as one response-sized String. The current large fixture exercises the shared decode/stage/catalog path with a generated Reader; it does not constitute a real HTTP transport test.
- Test-only change; no production code or workflow changes. Exact-HEAD first-layer validation is pending. Device import/reopen, memory/latency profiling, and pinned-upstream optional import-preference parity remain open. R3 remains **IN PROGRESS / NOT VERIFIED**.


## 2026-12-07 — first-layer CI #5298 passed on near-cap 5,000-source cold-reopen fixture

- Run #5298 / ID `47845406311`; exact tested SHA `3b3ffba4fad03b0ef11349361a432b8daf4f077a`; overall SUCCESS. [GitHub Actions run](https://github.com/xkszds/badcat-legado-client/actions/runs/47845406311).
- Pinned upstream source identity verification and `:integration-contract:verifyPinnedLegadoRuntimeJar` passed; `:integration-contract:test` passed; pinned Rhino artifact restore and verification both passed.
- Third-category App unit suite passed: `:app:testDebugUnitTest`, `JUNIT_TESTS=577`, `JUNIT_FAILURES=0`, `JUNIT_ERRORS=0`, `JUNIT_SKIPPED=0`. The 5,000-source generated Reader regression and 10,000-source overflow/early-stop/no-partial-commit regression executed in this suite.
- The 5,000-source fixture enforces a generated JSON stream between 30 and 32 MiB (documented deterministic estimate ~31,745,561 bytes / 30.27 MiB). Every second descriptor carries ~4 KiB in each of `mainJs`, `jsLib`, and nested rule data. It tests disk staging, atomic merge, cache invalidation, and first-page load from a new catalog instance.
- Reader and eight-category jobs were SKIPPED. API 28/35 instrumentation, WebView instrumentation, APK assembly/DEX checks, public/live-source E2E, physical-device import/reopen, and memory/latency profiling did not run.
- Exact-HEAD first-layer validation is green only for SHA `3b3ffba4fad03b0ef11349361a432b8daf4f077a`. This does not prove device freeze/OOM is resolved or establish measured peak memory/latency. Host limits remain 5,000 sources and 32 MiB; upstream import selection/local preference parity remains open. R3 remains **IN PROGRESS / NOT VERIFIED**.


## 2026-12-07 — selected-file UTF-8 decoding parity correction (pending first-layer CI)

- Pinned upstream URI import calls `bufferedReader().readText()`, which uses UTF-8 replacement decoding. The host's selected-file path instead configured a strict decoder (`CodingErrorAction.REPORT`), rejecting malformed UTF-8 before the shared JSON/JS import dispatcher. This was a concrete compatibility difference in the local-file entrypoint.
- Added `upstreamCompatibleUtf8Reader(InputStream)` using the same `InputStreamReader(input, UTF_8)` replacement behavior as upstream, routed selected-file import through it, and added a malformed-byte regression expecting the replacement character.
- Network decoding already used the same UTF-8 replacement behavior; JSON/JS dispatch remains unchanged. No transport security, redirect, or TLS policy changed.
- #5298 passed on exact code SHA `3b3ffba4fad03b0ef11349361a432b8daf4f077a` with 577 App JUnit tests and 0 failures/errors/skips; this new file-decoding correction is not included in that run and needs a new exact-HEAD first-layer validation.
- Remaining upstream import-flow gaps: host currently commits all new/strictly newer sources automatically and has no per-source selection/search/select-new/select-update workflow; no equivalent toggles exist for `importKeepName`, `importKeepGroup`, `importKeepEnable`, group assignment/remembering, or source-replacement candidate processing. Upstream defaults for the three keep-* preferences are false; local `customOrder` is always preserved. These remain explicit compatibility work, not silently considered complete.
- The 32 MiB/5,000-source response/document/catalog limits and 100/500 manifest URL limits remain disclosed Badcat host safety budgets, not upstream limits. No device capacity evidence authorizes changing them. R3 remains **IN PROGRESS / NOT VERIFIED**.


## 2026-12-07 — real public-bundle import failure: pinned Gson coercion mismatch

- **Evidence:** GitHub Actions #5245 / Run ID `47722957967`, exact tested SHA `25acb8e4cd041b7838b197e79306543e6bc9f9fe`, artifact `badcat-public-source-e2e-api35`. The production network-import campaign fetched all five selected bundles; four imported standalone and sequentially. `Shidahuilang-large` (16,138,248 response bytes; 2,973 descriptors; 294 duplicate IDs) failed standalone and sequential import with `INVALID_SOURCE` at descriptor index 0: `invalid 'lastUpdateTime' field`. This is not a network, source-count, or byte-limit failure: the bundle is below the configured 32 MiB / 5,000-source limits.
- **Corpus inspection:** the exact public JSON corpus contains eight descriptors whose `lastUpdateTime` is a quoted decimal string. Four descriptors also encode one or more of the six rule fields as empty arrays (`ruleExplore`, `ruleToc`, `ruleContent`, or `ruleReview`). A scan of all 2,973 descriptors found no other type-shape mismatch in the currently validated known fields.
- **Pinned upstream evidence:** `BookSource.lastUpdateTime` and `respondTime` are Kotlin `Long` fields decoded by pinned Gson's Long adapter, which accepts numeric strings. `ExploreRule`, `SearchRule`, `BookInfoRule`, `TocRule`, `ContentRule`, and `ReviewRule` custom deserializers return null for JSON arrays. `IntJsonDeserializer` ignores non-number values and uses `Number.toInt()` for numeric values; it does not require an exact integer JSON token. Boolean Gson decoding accepts JSON strings as well as boolean tokens.
- **Root cause:** Badcat's `validateKnownFieldTypes` imposed stricter host-only type checks than the fixed upstream adapters: it rejected quoted numeric Long values and empty-array rule fields before model decoding. The catalog streaming merge repeated the same incompatibility for persisted descriptors, so merely relaxing the initial decoder would still break later imports/merges. The additional `maxBatchSize` exact-integer check and top-level Int checks also diverged from the pinned adapters.
- **Repair:** align decode and streaming merge with the pinned Gson adapter behavior: accept exact numeric strings for Long fields; accept rule arrays and map them to null in the typed projection while preserving raw JSON; accept string booleans; use numeric-only `IntJsonDeserializer` semantics for integer fields; remove the extra `maxBatchSize` validation; and preserve quoted timestamps/rule arrays during streaming merge.
- **Regression tests:** added coverage for quoted `lastUpdateTime`/`respondTime`, empty arrays across all six rule fields, string boolean values, top-level Int coercion, ContentRule `maxBatchSize` coercion, and streaming merge of an already-persisted source with those shapes.
- **Validation boundary:** no workflow, branch, TLS/security policy, size/count cap, public source execution, or second-layer acceptance was changed. The repair is pending focused tests and the authorized Third-category first-layer CI on its exact new HEAD. Do not infer the full 2,973-source campaign passes until that campaign is separately authorized and rerun.


## CI #5300 — first-layer contract test feedback

- Run ID `47852157774`, exact SHA `60fcf13a499aed152615e4ec48744c3b868fd1fc`; pinned upstream identity and build setup passed.
- The contract module compiled, then 543 tests completed with 3 failures. All three were stale assertions that encoded the former stricter host-only policy: rejecting `enabledCookieJar:"true"`, rejecting arbitrary boolean strings such as `enabled:"yes"`, and rejecting fractional `ruleContent.maxBatchSize` during streaming copy. Pinned Gson actually accepts string booleans (using Boolean.parseBoolean), and the pinned ContentRule IntJsonDeserializer maps numeric values through Number.toInt().
- The new regression tests compiled; the failures were expectation mismatches, not production compile errors. The first-layer job stopped at contract tests, so Rhino verification and the App suite did not execute. Both approval-gated second-layer jobs were skipped.
- Updated the affected assertions to test the pinned adapter semantics and retained negative coverage for genuinely invalid numeric Long values, numeric Boolean fields, and non-JSON rule strings. This correction is pending a new exact-HEAD first-layer run.


## 2026-12-08 — first-layer Build #5326 exact-HEAD result

- Run #5326 / Run ID `47926479775`; exact tested HEAD `b69ea5a350ed21f6dec4a14b02c6be3d2474ce75`; branch `integration/legado-upstream-runtime`; workflow conclusion **SUCCESS**. [GitHub Actions run](https://github.com/xkszds/badcat-legado-client/actions/runs/47926479775).
- First-layer job `147003090116` completed successfully. The four allowed groups all passed on this exact SHA: self-written contract tests; pinned Rhino dependency restore and verification; restricted Rhino host/WebView bridge tests; Third-category App unit suite. Aggregate job `147007352664` also passed.
- App JUnit artifact `16108363228` was downloaded and inspected: **603 tests, 0 failures, 0 errors, 0 skipped**. BookSource import/catalog-related suites accounted for 77 passing tests: BookSourceImportCoordinator 11; BookSourceNetworkImporter 14; bounded-response 1; FileBookSourceCatalogLifecycle 35; catalog order 1; JS source extractor 12; URI import routing 3.
- The 35 lifecycle tests include `productionReaderPipelineImportsFiveThousandSourcesWithLargeScriptAndRuleFields` (5,000 lazy-generated descriptors; generated JSON asserted between 30 and 32 MiB; staged production import; AtomicFile catalog merge; cold page-cache invalidation; new catalog instance; first 30-row manager page; on-demand full descriptor preservation) and `productionReaderPipelineRejectsTenThousandSourcesWithoutPartialCatalogCommit` (early stop at the 5,000-source host cap and preservation of the pre-existing catalog). Both passed.
- Layer-2 Reader and eight-category jobs were **SKIPPED**. No API 28/35 emulator, WebView instrumentation, APK/DEX, live public aggregate URL import, physical-device import/reopen, ANR/OOM or memory/latency profiling was executed. The run therefore verifies first-layer JVM/contract behavior only; it does not prove the user's device freeze/crash is resolved.
- **Result:** first-layer CI for the large-import-related code/tests is green on exact SHA `b69ea5a350ed21f6dec4a14b02c6be3d2474ce75`. R3 remains **IN PROGRESS / NOT ACCEPTED**. Remaining work includes real-device import/reopen and measured memory/latency (Layer 2), plus pinned-upstream import preview/selection and local-preference parity. Do not mark the user-reported freeze/OOM fixed from this CI alone.


## 2026-12-08 — next implementation slice registered: upstream import selection and local preferences

- **Task ID:** `R3-BOOKSOURCE-IMPORT-SELECTION-PARITY-20261208-024`.
- **Starting HEAD:** `8c706e44de2488c90425c9653647955f9de7c144`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Reason / next open gap:** after Build #5326 passed the first-layer large-import stress tests, the remaining import-flow mismatch is that Badcat commits every staged source immediately. Pinned Legado first builds import candidates, compares local `lastUpdateTime`, defaults selection to new/strictly newer sources, allows manual per-source/new/update selection, and applies keep-name/group/enabled and group assignment preferences at commit.
- **Pinned source-of-truth files reviewed:** `ImportBookSourceViewModel.kt`, `BookSourceImport.kt`, `ImportBookSourceDialog.kt`, `BookSourceDao.kt`, `AppConfig.kt`, and `PreferKey.kt` at the fixed upstream SHA. Key rules: new if no local row; update only if imported timestamp is strictly greater; default selection is new/update; manual choice overrides; reimport may preselect the current source; `customOrder` is always preserved; keep-name/group/enabled defaults are false; keep-enabled preserves both `enabled` and `enabledExplore`; optional group can replace or append deduplicated groups; only selected and importable candidates are inserted.
- **Allowed files:** `app/src/main/java/app/badcat/client/SourceCatalogActivity.kt`; `app/src/main/java/app/badcat/client/BookSourceImportCoordinator.kt`; `app/src/main/java/app/badcat/client/FileBookSourceCatalog.kt`; new pure selection-policy file `app/src/main/java/app/badcat/client/BookSourceImportSelection.kt`; focused tests under `app/src/test/java/app/badcat/client/` for selection policy, coordinator and catalog lifecycle; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`. No workflow, Gradle/dependency, branch, database/schema, original APK/data, TLS/security-policy or unrelated UI changes.
- **Implementation boundary:** keep staged import disk-backed; preview/filter/page only lightweight candidate metadata; never materialize all full BookSource rule/JS payloads or all Android rows for a 5,000-source import. Preserve current AtomicFile rollback, duplicate-ID last-write-wins, timestamp comparison, source order, revision publication and runtime invalidation. Keep source replacement-rule execution out of this slice and explicitly open as a separate compatibility gap.
- **Required regression tests:** new/existing/strictly-newer classification including equal/older timestamps; default and manual selection; manual choices survive refresh; filtered select-all and select-new/select-update; keep-name/group/enabled semantics; preserve `customOrder`; group replace vs append/deduplicate; unselected candidates do not change local catalog; selected update/new commit counts; duplicate IDs; failed/cancelled commit leaves prior catalog and runtime state intact; metadata paging remains bounded and staged full descriptors are loaded only on demand.
- **Validation boundary:** focused tests then the existing Build workflow's four Layer-1 groups only, all on one exact HEAD. No live public URL campaign, Android API/device/instrumentation, APK/DEX, Reader or eight-category Layer-2 acceptance. Device import/reopen and memory/latency remain Layer 2 and are not authorized by this registration.
- **Exit criteria:** Badcat import candidate/selection/preservation behavior matches the pinned rules above; memory remains bounded by the staged metadata/page window; all required focused regressions and four Layer-1 groups pass on the exact final SHA; any omitted upstream replacement-rule feature remains explicit.
- **Status:** REGISTERED / IMPLEMENTATION NOT STARTED / NOT VERIFIED.
