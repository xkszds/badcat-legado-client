# Task 026FI — Runtime-3.0 transaction owner candidate feasibility audit

## 4.27.433 Task 026FI preregistration — static transaction/outbox owner candidate feasibility (2026-11-29)

- **Task ID:** R3-S0-T026-PHASE-A-RUNTIME3-TRANSACTION-OWNER-CANDIDATE-FEASIBILITY-026FI
- **Status:** registered; read-only source/architecture feasibility audit not yet started.
- **Registration HEAD:** e17a2bd58fe94daea96a19c6affe6570ee919e67; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026FH defined the logical atomic mutation + durable cleanup intent + generation fence contract but deliberately selected no storage technology. The Runtime-3.0 master plan requires one authoritative owner/writer per data domain and explicitly forbids preselecting Room/schema or introducing dual writes before Stage-0 closure. Existing Task 026FG evidence identifies FileBookSourceCatalog/AtomicFile and separate SharedPreferences/file/runtime stores, but does not establish a viable atomic owner for catalog + outbox + generation fence.
- **Goal:** determine, from the current Badcat code and Runtime-3.0 architecture evidence, whether any already-existing authoritative owner/candidate can support the Task 026FH transaction contract without selecting a database, changing schema, adding a second writer, or crossing the Runtime/HostPort/Product boundaries. Identify exact missing capabilities and a falsifiable next proof boundary.
- **Scope:** read-only review of the current Badcat source catalog/repository and its callers; existing catalog AtomicFile serialization/locking; existing SharedPreferences source-state owners; Runtime factory/lifecycle interfaces; Gradle module boundaries and architecture rules; Task 026FG/026FH evidence; Runtime-3.0 master-plan single-writer and Stage-0 constraints. Assess atomic co-commit of catalog state/tombstone, cleanup intent, and generation fence; crash consistency; idempotent replay; backup/restore; writer ownership; multi-process assumptions; typed HostPort fit; and whether the candidate is actually authoritative or merely an adapter.
- **Required outputs:** (1) exact branch/head, code snapshot, pinned gitlink and all inspected blob hashes; (2) candidate inventory and current owner/writer/caller matrix; (3) transaction capability matrix for atomic catalog+intent+fence commit, durable claims/leases, replay/idempotency, crash recovery, backup/restore and concurrency; (4) explicit distinction between a true single authoritative owner and sequential multi-store coordination; (5) Runtime core vs typed HostPort vs Badcat Product responsibilities; (6) candidate feasibility verdict (feasible / conditionally feasible / not established) with evidence; (7) unresolved runtime/CI proof requirements and no-go conditions; (8) a minimal next-step proposal that does not choose Room, another DB, schema, or implementation; (9) exact docs-only diff and readback verification.
- **Allowed tracked files:** this overview and `docs/audits/task026fi-runtime3-transaction-owner-candidate-feasibility.md` only. Temporary evidence under `/tmp/task026fi-runtime3-owner-feasibility/`.
- **Exclusions:** no production/upstream source or test edits; no Gradle/module/dependency/workflow changes; no DB/Room/schema/catalog format change; no journal/outbox/generation implementation; no migrations, data writes/deletion, cache/cookie/login mutation; no compiler/build/test/CI/device/network/live-source execution; no Stage-1 authorization, Task 027 unblock or full compatibility claim. This is a static feasibility audit, **not an executed PoC**.
- **Acceptance:** all current candidates and direct callers are mapped from exact source; no sequential independent writes are described as atomic; the Stage-0 single-writer and typed HostPort constraints are applied; no storage technology is selected; any capability requiring dynamic proof is marked unresolved; only the two allowed docs change; registration/result and overview are reread and self-reviewed.
- **Stop conditions:** branch/pin/source snapshot drift; missing caller/owner evidence; proof requires runtime or fault-injection execution outside scope; any need for source/test/schema/Gradle changes; any proposal would create dual writers or delete shared/user-owned data; or tracked diff outside the allowed docs. Record the blocker and stop without broadening scope.
- **Gate at registration:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** inspect only the registered current owner candidates and architecture constraints; write a bounded static verdict and exact unresolved proof plan. Do not implement the transaction/outbox or choose a storage provider.



## Result — static owner-candidate feasibility assessment (2026-11-29)

### Snapshot and evidence provenance

- Registration HEAD: `e17a2bd58fe94daea96a19c6affe6570ee919e67`. Post-registration documentation HEAD before source review: `2fe936b36801bd2168612f150bf285b7362edb63`.
- Audited production-code baseline: `0b908512268602b78878527d994df4399fff143b`. Compare from that baseline to the post-registration HEAD reports 27 commits, and the complete changed-file set is documentation only; no production code moved during this audit.
- Pinned Legado gitlink: `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Architecture sources: `docs/audits/legado-runtime-3.0-architecture-master-plan.md` blob `abe4e17948034007a0f3283c6842e5448edbca8a`; current Stage-0 owner constraints in master plan §6.4 and no-schema/Room/dual-write exclusion in §§6.4–7. The separate `docs/audits/legado-runtime-3.0-stage0-architecture-audit.md` currently contains no substantive text and is not treated as evidence of closure.
- Prior policy/lifecycle evidence: Task 026FG blob `26f665a5afe6b3618b1fc222464fa1958cf8402c`; Task 026FH blob `4a127820044df81556470c5540210868dfbf18d5`.

### Current owner/candidate inventory

| Candidate / domain | Current owner and writer evidence | Transaction capability against 026FH |
|---|---|---|
| Book-source catalog | `FileBookSourceCatalog` blob `815c081940767dc3ab156f07fc94d3688dab1257`; sole current catalog writer; `filesDir/legado-book-sources.json` via Android `AtomicFile`; process-wide Kotlin `Mutex` shared by instances in this process | Atomic replacement protects this one catalog file only. The current record is a JSON array; no cleanup-intent journal, generation fence, claim/lease, retry ledger or recovery worker exists. Import/remove commit the catalog before calling the external invalidation callback. Therefore it does not atomically co-commit catalog + intent + fence. The Mutex is process-local; cross-process serialization is not established. |
| Source variables / KV | `SharedPreferencesSourceScriptKeyValueStore` blob `008996bf594f4e71a397bf6c886f7ac3876d609e`; sourceId-prefixed keys in its own preferences file; writes/removes use `Editor.apply()` | Separate owner/file from catalog and login/cookie/cache; no shared transaction boundary with catalog. No durable intent or generation namespace. |
| Login header/info | `SourceLoginSession.kt` blob `47707cce281d9cdaf79da53d16237334261f69a0`; `SharedPreferencesSourceLoginSessionStore`, separate preferences file; header and encrypted info writes/removals use `apply()` | Source-owned auth state, but not part of catalog commit. Cannot atomically co-commit catalog + cleanup intent + generation fence. Login UI v2 state is separately owned as already documented in 026FG. |
| Cookie | `SharedPreferencesSourceCookieJar.kt` blob `2f389d365128529813020b2bd81e242298c298a5`; domain-keyed persistent preferences plus process-memory session store and domain locks | Domain-shared and multi-owner in effect; not a source catalog authority. Persistent writes use `apply()`; session state is memory-only. Cannot participate in a durable catalog/outbox transaction. |
| Source file cache | `SourceScriptFileCacheStore.kt` blob `e2e6ca097ca837926851aae09b81291db28ac583`; separate per-file `AtomicFile` cache directory and process-local lock | Atomicity applies per cache file only; cache is derived state, not authoritative catalog/intent owner. |
| Chapter body cache | `FileChapterContentCache.kt` blob `585b3fb96b70d2d84536d507dd67112b5a0d312c`; separate directory, `AtomicFile` per entry and process-wide cache Mutex/save fence | Separate owner and key space. Existing save fence is chapter-content publication protection, not source-definition generation or catalog transaction. |
| Badcat reading state | `BadcatReadingStateRepository.kt` blob `916465a757f4430bd17975b4986c352c07d6d413`; progress/bookmark and history SharedPreferences | User-owned product state, explicitly preserved by 026FH. It must not be repurposed as source lifecycle journal or cleared by source deletion. |
| Runtime lifecycle / host ports | `RhinoSourceScriptRuntime.kt` blob `879d6ed978894b16271cf5207348176fd040eda7`; `RuntimeHostPort.kt` blob `3cd69efbe963eb4f4ca89e36a3a7796961238ef8`; `SourceRuntime.kt` blob `c99001865c1c4eae7979af7d5c85daabe9f09c` | Runtime currently has sourceId-keyed process locks and cleanup callbacks, but no source generation in execution identity. RuntimeHostPort currently declares UI/browser/verification/event ports, not catalog/persistence/transaction/outbox ports. SourceRuntime contracts do not expose a transaction owner. |

### Architecture and module boundary findings

- Runtime-3.0 master plan §6.4 requires a single fact source/writer for each domain and explicit owner, transaction, recovery and migration. §§6.4–7 explicitly defer schema freeze, Room, dual writes and user-data migration until the architecture and data-owner evidence supports a separate decision.
- `legado-runtime` build file blob `1b69f4cb93a93caf913d13b53e7c6596bedde68b` depends on coroutines, Gson and annotations; its current `RuntimeHostPort` file contains execution/UI/browser/verification/event ports but no durable catalog, login, Cookie, KV, cache or transaction store port.
- `integration-contract` build file blob `07ddcb75674723c31bbf43b44435670c44387e24` contains platform-neutral contracts including `ReadingProgressStore` and `ChapterContentCache`; these are separate product/cache contracts, not a unified source catalog transaction owner.
- `app` build file blob `c7b26e4d025f8b247d421050c32fe122987046b1` directly wires `:integration-contract`, `:legado-runtime` and `:legado-rhino` plus parser/HTTP/crypto dependencies. No app-owned Room database or DataStore persistence implementation is configured in this file. This finding does not treat any unrelated transitive dependency as an application data owner.
- `BadcatReadingEngineFactory` blob `cd8946aaaffacef3d2a748a537736cf2798c96c8` constructs the catalog, login store, Cookie jar, KV store and file cache as distinct concrete owners. The factory assembles them; it does not provide a shared transactional commit boundary.
- Catalog lifecycle test blob `6c8e47dcc13cefc8cfa18d128db14f1b39e7da0a` covers AtomicFile interrupted-write recovery, callback ordering and reporting cleanup failure after catalog commit. It does not establish multi-store crash recovery, outbox replay, generation fencing or cross-process locking. Tests were inspected, not executed.

### Transaction capability matrix

| Requirement from 026FH | Existing evidence | Static assessment |
|---|---|---|
| Atomic catalog + tombstone + cleanup intent + generation fence | One catalog AtomicFile; invalidation callback follows commit | **Not supported by current implementation** |
| Durable retry intent / attempt ledger / lease recovery | No intent/claim/retry owner found in inspected source and RuntimeHostPort | **Not present / not established** |
| Idempotent generation-scoped cleanup | Current cleanup keys are sourceId/domain based; no source generation in Runtime execution identity | **Not supported by current implementation** |
| Process-death recovery across all stores | AtomicFile recovery exists per catalog/cache file; no cross-store reconciliation owner | **Not established** |
| Backup/restore of one authoritative lifecycle transaction | No catalog+intent backup or restore contract found | **Not established** |
| Single writer across catalog and source state | Separate catalog, login, Cookie, KV, file-cache and chapter-cache owners | **Not present across domains** |
| Concurrency / multi-process safety | Catalog and chapter locks are process-wide coroutine Mutex; other owners use per-domain/process locks or SharedPreferences; no cross-process protocol found | **Not established** |
| Typed Runtime HostPort fit | RuntimeHostPort lacks data lifecycle transaction ports and source generation | **Requires a separately registered typed-port design** |

### Feasibility verdict

- **No existing owner is currently demonstrated to satisfy Task 026FH's atomic transaction/outbox contract.** The current catalog is the sole catalog writer and the strongest possible *anchor candidate*, but it is not currently a transaction owner for source state: the invalidation callback is outside the AtomicFile commit, and the other stores cannot join that file's atomic replacement.
- **Conditional future candidate only:** a future authoritative catalog/lifecycle owner could theoretically co-locate catalog revision/tombstone, generation fence and durable cleanup intent behind one transaction boundary, with typed adapters for downstream cleanup. That would be a new architecture/format/implementation decision, not a capability already present in the current AtomicFile catalog. This audit does not decide whether a single-file envelope, database transaction or another owner is appropriate.
- Existing SharedPreferences stores are not a viable cross-domain owner as currently composed: they are separate files/owners from the catalog and use asynchronous `apply()` writes; they cannot atomically join the catalog AtomicFile transaction.
- Do not use Badcat reading-state storage as a journal. Do not treat the chapter cache's save fence as a source-generation fence. Do not clear domain-shared Cookie or user-owned reading records to simulate transaction completion.
- **Disposition: SCOPED COMPLETE / ACCEPTED for static feasibility mapping only. No executed PoC, no storage selection and no implementation feasibility claim.**

### Required proof before a future implementation decision

1. Stage-0 must first close the Runtime-3.0 authoritative data-owner map and identify the exact writer for source definition, generation/fence and durable cleanup intent.
2. A separately preregistered design decision must define whether those records share one authoritative transaction owner and how existing catalog JSON/import-export compatibility is preserved.
3. Only after that decision, register a bounded fault-injection PoC for crash points before/after commit, partial adapter failure, duplicate/replayed intents, process restart, concurrent mutation and backup/restore. The PoC must use disposable test data and prove no lost intent, no stale-generation write and no user/shared data deletion.
4. No Room/schema/format/provider choice is authorized by this audit. Stage-1 remains NO-GO until its own registered gates are met.

### Verification and limits

- Reviewed exact source blobs listed above and the Runtime-3.0 master plan; compared the code baseline with the post-registration branch and confirmed the intervening changes were docs-only.
- No production source, tests, Gradle, module, dependency, workflow, database/schema, UI or user data changed. No build, unit test, CI, device, network or live-source execution occurred.
- Only the registered audit note and Runtime overview are in scope. This result does not close Stage-0 or establish full pinned Legado compatibility.
- **Global gates unchanged:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
