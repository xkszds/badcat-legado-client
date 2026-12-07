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

No new branch, no workflow edits, no original APK/data access, no user-data clearing/migration, no UI redesign, no unrelated runtime/API changes.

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
- **Still open:** the incoming JSON/manifest pipeline still returns and retains a full `List<LegadoBookSource>`; `setEnabled()` and `remove()` still use `readSources()`; export necessarily materializes a JSON String. The 32 MiB/5,000-source and 100/500-manifest caps are unchanged. The full end-to-end import path is therefore not yet bounded-memory, and this task remains IN PROGRESS.
- No CI was manually started/cancelled; no workflow or branch structure changed; no user data was read or modified.

 
## Streaming implementation checkpoint — 2026-12-07

- Implementation commits: 54d1728b4903d658fc1e76b06a53b0d257f9ce33 (disk staging and atomic merge), 7989410e399a45ee1eecbe883067a72cbd357a80 (streaming setEnabled/remove), 9161ad65a158a899e9f7f9a56d0fc6f204e0f872 (allocation-free UTF-8 size checks), 1b8fc23e4590ff3a9551a2b006cfde1579e88c98 (route importJson through disk staging). Test commits: cc236f948329a44cd85069e20ec3b6746f4c4612 and 1d2a40a0ae975060e8184f6b551f15b50cf92625.
- Production text, network, selected-file, and catalog importJson paths now use callback decoding and disk staging; Activity paths call decodeTextEach, which emits one decoded source at a time. JSON arrays are parsed one element at a time; manifest children are fetched sequentially and emitted without building a combined descriptor list. Existing decodeText and codec list APIs remain for compatibility callers/tests.
- Activity import writes each descriptor to a disk-backed staging file as a length-prefixed JSON record. The in-memory staging index stores source ID → record offset only; duplicate IDs replace the offset without changing first-seen order. The staged catalog merge reads one incoming descriptor at a time and commits via AtomicFile only after all parsing/fetching succeeds.
- Added staged merge test coverage for 2,000 staged entries and the configured 5,000-source boundary, duplicate last-write-wins, newer timestamp replacement, customOrder preservation, and raw unknown fields. Added callback decoder/coordinator tests, large-catalog mutation coverage, and UTF-8 byte-count tests. These tests are authored but not executed.
- Parsing and stage writes run on Dispatchers.IO so the Activity main thread does not perform the heavy work.
- setEnabled and remove now use streaming atomic rewrites; all() and exportJson() intentionally still materialize complete runtime/export results. The management index retains lightweight metadata for up to 5,000 rows and renders a bounded 30-row page.
- Remaining limits remain 5,000 source records and 32 MiB per document/catalog; manifest default/max remain 100/500. No capacity increase is claimed. UTF-8 byte-limit checks now count bytes without allocating another full input byte array.
- Network response and selected-file contents are still initially materialized as a bounded String/byte buffer by their existing fetch/read APIs. This is a remaining memory copy, not a fully streaming network transport.
- No CI was manually dispatched/cancelled; no workflow files or branches were changed; no user data was cleared. Device/CI verification and APK assembly remain pending.
