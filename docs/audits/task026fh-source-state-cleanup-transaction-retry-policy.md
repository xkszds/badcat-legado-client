# Task 026FH — source-state cleanup transaction, retry and retention policy

## 4.27.431 Task 026FH preregistration — source-state cleanup contract and recovery policy (2026-11-29)

- **Task ID:** R3-S0-T026-PHASE-A-SOURCE-STATE-CLEANUP-TRANSACTION-RETRY-RETENTION-CONTRACT-026FH
- **Status:** registered; static design audit not yet started.
- **Registration HEAD:** 64aef7bfb568a370f21187a9a65bb6085b353c32; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Task 026FG identified a non-atomic catalog-commit/multi-store-cleanup boundary, non-retryable delete/replacement cleanup failures, domain-wide cookie blast radius, uncollected Login UI v2 state, chapter-cache staleness, un-fenced in-flight work and swallowed physical-cache deletion failures. This task defines policy/contracts only; it must not implement or mutate those behaviors.
- **Goal:** define a Runtime-3.0-compatible, crash-recoverable source-state lifecycle contract that distinguishes catalog identity changes from state deletion, makes cleanup idempotent/retryable, preserves shared and user-owned data unless policy explicitly authorizes deletion, and specifies cancellation/fencing and observability requirements.
- **Scope:** static design using Task 026FG evidence and current master data rules. Define state-domain classifications (source-owned, domain-shared, book/user-owned, derived cache); identity and namespace rules; mutation intents (disable, update same identity, replace identity, delete source, clear login, clear source cache); cleanup journal/outbox or equivalent recovery contract; idempotency/retry/partial-failure semantics; ordering and active-runtime fence; process restart reconciliation; retention/tombstone/expiry policy; UI wording/confirmation requirements for broad shared-domain effects; typed Runtime HostPort boundary and testable acceptance matrix. No new storage technology is selected absent a separately proven Runtime-3.0 owner decision.
- **Required outputs:** (1) immutable starting code/pin and Task 026FG evidence references; (2) per-domain ownership/retention policy matrix for catalog, Rhino scope, source vars/KV, source file cache, login header/info, Login UI v2 state/form, Cookie persistent/session/WebView metadata, chapter content cache, and Badcat reading-state; (3) operation × domain action matrix for disable/update/replacement/delete/clear-login/clear-cache; (4) durable cleanup intent state machine and idempotency key definition; (5) atomicity boundary, commit ordering, retry/backoff/dead-letter/manual repair and crash/restart recovery contract; (6) runtime/request cancellation, per-source fencing and disposal ordering contract; (7) shared eTLD+1 cookie ownership and safe user-consent policy; (8) sourceId URL changes and old/new identity migration policy; (9) failure observability and truthful UI/API result semantics; (10) contract-level acceptance criteria and focused future tests; (11) explicit unresolved decisions and no-go conditions.
- **Allowed tracked files:** this overview and `docs/audits/task026fh-source-state-cleanup-transaction-retry-policy.md` only. Temporary evidence under `/tmp/task026fh-source-state-policy/`.
- **Exclusions:** no production/upstream source or test edits; no Gradle/module/dependency/workflow/DB/schema/manifest/license/UI changes; no storage-provider selection, migration, cleanup journal implementation, cache/cookie/login mutation, data deletion or migration; no build/test/CI/device/network/live-source execution; no Stage-1 authorization, Task 027 unblock or full-compatibility claim.
- **Acceptance:** every relevant domain and operation has an explicit retain/clear/defer rule and named owner; shared-cookie collateral effects are fail-closed absent explicit consent; catalog mutation cannot be described as fully successful when cleanup is pending; recovery is idempotent across process death and repeated requests; runtime work cannot publish stale results after a replacement/delete fence; all proposals fit the current Runtime-3.0 typed HostPort and single-writer rules or are marked unresolved; only the two allowed docs change; registration/result and overview are reread and self-reviewed.
- **Stop conditions:** evidence conflicts with Task 026FG/current source snapshot; a policy would delete Badcat user reading data or shared cookies without a product owner decision; design requires selecting a database/schema before Stage-0 architecture closure; any need for source/test/schema/UI changes; or tracked diff outside allowed docs. Record the unresolved decision and stop without implementation.
- **Gate at registration:** Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** derive the domain/operation policy matrix and durable cleanup/recovery contract from the static lifecycle evidence; do not modify code or data.



## Result — cleanup transaction, retry and retention contract (2026-11-29)

### Evidence basis and decision boundary

- Design basis: Task 026FG static lifecycle report `docs/audits/task026fg-source-state-data-owner-lifecycle-crosswalk.md`, audited code snapshot `0b908512268602b78878527d994df4399fff143b`, pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Task 026FG evidence confirms catalog AtomicFile commit precedes independent multi-store cleanup; failed cleanup is not retried by repeating delete or identical replacement; Cookie buckets are effective-domain shared; Login UI v2 state/form is outside the current cleanup path; chapter cache is separate; in-flight network/service work is not fully fenced; physical JS directory deletion failures can be swallowed.
- This is a **logical contract/design**, not a database/schema or implementation decision. No Room, journal file, catalog format, migration strategy or new persistence provider is selected. Runtime-3.0's single-writer and typed HostPort requirements remain controlling.
- Policy principle: **preserve user-owned and shared data by default; invalidate derived execution state on generation change; delete only data whose owner and scope are explicit; report partial cleanup honestly.**

### Identity and generation contract

- Retain upstream-compatible source identity as normalized `bookSourceUrl` / sourceId for lookup and import compatibility. Do not silently redefine it to an unrelated random ID.
- Add a distinct monotonically increasing source-definition generation (or equivalent immutable revision identity) for each committed execution-affecting definition. The generation is not a replacement for sourceId; it prevents stale cleanup from deleting data written by a newer definition under the same URL.
- Every runtime instance, source-owned persistent namespace, asynchronous request and derived cache entry must carry the sourceId + generation pair. A result may publish only if its captured generation is still current and its operation has not been cancelled/fenced.
- If generation-scoped storage cannot be implemented immediately, fail closed: do not activate the new generation while cleanup for the old generation is pending. Never allow an old cleanup worker to clear newly written same-source state.
- Separate definition fingerprint from display-only metadata. A name/group/intro change alone must not erase login or source variables. Changes to execution-affecting rules, headers, login config, URL, JS libraries or request behavior create a new generation and invalidate affected derived runtime state.

### Domain ownership and retention policy

| Domain | Classification / owner | Disable | Same-ID update / replacement | Delete source | Explicit clear action |
|---|---|---|---|---|---|
| Book-source catalog | Source definition; catalog repository is sole writer | Retain disabled record | Commit new revision/generation | Remove from active catalog; retain tombstone until cleanup completes | Not applicable |
| Rhino scopes, globals, active runtime jobs | Derived execution state; Runtime lifecycle owner | Fence/cancel active work; scope may be evicted | Fence old generation, cancel and dispose it before new generation serves | Fence and dispose all old-generation runtimes | Clear source runtime |
| Source variables / source KV | Source-owned persistent state; typed HostPort store | Retain | Retain on display-only edits; reset only where changed rule semantics explicitly require it; policy must be recorded per domain | Clear old-generation namespace after durable intent | Clear source variables |
| JS source file cache / JS cache | Derived generation-owned cache | May retain or evict | Invalidate old generation | Clear old generation | Clear source cache |
| Login header/info and Login UI v2 state/form | Source-owned sensitive auth/UI state; one logical login-state owner | Retain | Retain if auth identity/config fingerprint unchanged; otherwise invalidate old auth state | Clear source-owned credentials, form fields and duplicate serialized login state | Clear this source's login state |
| HTTP Cookie persistent/session/WebView metadata | Domain-shared protocol state, not source-owned under current upstream-compatible semantics | Retain | Retain; do not clear merely because one source changed | Retain by default; never silently clear the shared eTLD+1 bucket | Separate explicit “clear shared domain cookies” action, name the domain and affected sources, require confirmation |
| Chapter body cache | Derived content cache; Badcat cache owner | Retain | Invalidate entries for old execution generation when content/rule/request semantics change | Invalidate old source-generation entries | Clear source chapter cache |
| Favorites, history, bookmarks, reading progress and user annotations | User-owned product data; Badcat product data owner | Retain | Retain even when source definition changes | Retain; source deletion must not delete reading history or user data | Separate user-facing deletion workflow only |

**Cookie policy rationale:** current provider intentionally shares cookies by effective registrable domain. A sourceId-only delete cannot safely identify which cookie records belong exclusively to one source. Domain-wide deletion is therefore not a valid implicit side effect of deleting a source or of a button labelled “clear this source”. Keep the upstream-compatible shared cookie jar; make domain-wide clearing a distinct, explicit and accurately labelled operation. A future per-source cookie partition would be a compatibility change requiring its own upstream differential proof and migration decision.

**Login UI policy:** Login UI v2 state/form and duplicate login JSON are one logical source-owned auth-state domain, not independent owners. The future implementation must centralize their writes/clear operation behind one typed owner; no direct preference writes from UI components. Deleting a source clears this source-owned auth material, but not domain-shared HTTP cookies without explicit domain consent.

### Mutation × domain contract

| Operation | Required state transition |
|---|---|
| Disable | Commit disabled flag; fence/cancel active operations if product semantics require disable to stop execution; retain credentials, variables, cookies and caches. No destructive cleanup. |
| Display-only update | Commit metadata; retain generation and all state; no cleanup intent. |
| Execution-affecting same-ID update | Atomically publish new generation + durable cleanup intent for old generation; fence old generation; preserve user-owned data; invalidate old derived caches; selectively clear auth state only if auth fingerprint changed; do not clear shared domain cookies. |
| Source URL/sourceId change | Treat as old-identity removal plus new-identity creation, linked by an explicit replacement operation; create durable intents for old generation; never alias old and new state by accident. Preserve reading records under the old identity pending a separately approved product-data migration policy. |
| Delete source | Atomically remove from active catalog and create durable tombstone/cleanup intent; immediately fence old generation; clear source-owned login state, variables and derived caches; preserve domain-shared cookies and all Badcat user-owned reading data. |
| Clear login | Clear source-owned login header/info and Login UI v2 state/form atomically under the login-state owner; do not clear shared domain cookies unless the user separately confirms a domain-wide action. |
| Clear source cache | Clear derived source JS/file/chapter caches for the selected generation; preserve login, cookies, variables and reading state unless separately selected. |
| Clear shared domain cookies | Explicitly show effective domain and that all sources sharing it are affected; require confirmation; clear persistent/session/WebView domain state as one logical operation and report partial failure. |

### Durable intent, idempotency and transaction boundary

- A source mutation that requires cleanup must atomically commit: (a) the new catalog state or deletion tombstone, (b) the old and new generation identities, (c) the cleanup intent and its operation kind, and (d) the generation fence/version visible to runtime admission. These records form one logical transaction.
- The catalog write and independent cleanup stores in the current implementation do not provide this atomicity. Therefore the current implementation must not claim “delete fully completed” merely because the catalog AtomicFile commit succeeded.
- The logical cleanup intent state machine is: `PENDING → CLAIMED → APPLYING → COMPLETE`; retryable failure returns to `PENDING` with attempt count, next-attempt time and last error; permanent/unknown failure enters `NEEDS_REPAIR` without discarding the intent. Claim leases must expire/recover after process death.
- Deterministic idempotency key: hash of `sourceId | oldGeneration | operationKind | targetGeneration-or-empty | policyVersion`. Replaying the same intent must be safe; each cleanup adapter operation must be idempotent and generation-scoped. A later generation must never be targeted by an older intent.
- The durable intent and source mutation must share a real transaction/atomic commit boundary. If the selected store cannot do so, use a transactional outbox in the same authoritative owner; do not emulate atomicity with two sequential SharedPreferences/AtomicFile writes or best-effort callbacks.
- Completion is recorded only after every required source-owned and derived-state adapter acknowledges success. Optional/non-destructive domain-shared cookie cleanup is excluded unless explicitly consented and separately represented as an intent.
- Cleanup workers use bounded exponential backoff with jitter and a capped delay; preserve attempt/error history. After a policy-defined threshold, surface `NEEDS_REPAIR` and retain the tombstone/intent for retry or explicit repair. No silent drop, infinite hot loop or success-shaped Boolean.
- UI/API outcomes distinguish `CATALOG_COMMITTED_CLEANUP_PENDING`, `COMPLETE`, `FAILED_RETRYABLE`, `NEEDS_REPAIR` and `CANCELLED`. A pending delete is removed from active browsing but visibly reports that local cleanup is pending; do not roll the catalog back blindly after irreversible partial cleanup.

### Ordering, cancellation, crash and restart contract

1. Under the source lifecycle coordinator, validate expected generation and atomically commit catalog mutation + durable intent + new generation fence.
2. Reject new work against the old generation immediately. New generation admission is held until its old-generation cleanup reaches the required safe point; no stale state can be observed.
3. Cancel all registered runtime/request jobs for the old generation, propagate coroutine cancellation to HTTP/WebView/script work, and await termination or a bounded timeout with a fail-closed stale-result fence.
4. Dispose Rhino scopes, bridges, callbacks and adapter resources; then apply generation-scoped login/KV/cache/file cleanup. Every adapter reports success/failure; filesystem deletion failures are not swallowed.
5. Mark the intent complete only after all mandatory adapters succeed. Then admit the new generation (or finalize deleted-source tombstone).
6. On process startup, load the catalog and pending intents before exposing source runtimes. Reconcile expired claims and replay idempotently. A source with pending destructive cleanup is not runnable if old state could collide with its new generation.
7. A crash at any point must leave either no committed mutation/no intent, or a committed mutation with a durable replayable intent. “Catalog removed, cleanup forgotten” is forbidden.

The fence is authoritative even if cancellation is delayed: every asynchronous result, cache write and UI callback must compare its captured generation before publishing. This protects against non-cooperative network or WebView callbacks that outlive cancellation.

### HostPort / Runtime-3.0 boundary

- Runtime core owns source-generation semantics, request admission/fencing, lifecycle state transitions and the cleanup contract.
- Typed HostPorts own concrete platform operations: catalog transaction/outbox, login-state store, source KV, source-file/cache stores, shared CookieStore, chapter cache, job cancellation and resource disposal. Preserve upstream CookieStore domain-sharing semantics unless a separately accepted compatibility decision changes them.
- Badcat Product owns confirmation wording and user-owned reading-data retention. Product UI cannot directly mutate preferences/DAO or bypass the typed owner.
- No database or schema choice is made in this task. Stage-0 must first prove the real upstream closure and single-writer owner. The contract may be implemented only after a separate storage/transaction PoC proves atomic commit, backup, restart recovery and rollback.

### Focused future acceptance tests (design only; not executed)

1. Crash matrix at every boundary: before commit, after commit/before fence, after fence/before cancellation, after each adapter clear, before completion mark; restart must replay or show no mutation.
2. Delete cleanup failure then repeated delete and process restart: same intent retries and eventually completes; no false Success(false).
3. Replacement cleanup failure followed by repeated import of identical new definition: old intent retries; new generation never loses newly written state.
4. Two sources on the same eTLD+1: deleting one retains shared cookies; explicit domain-clear identifies both and clears only after confirmation.
5. Login clear/delete removes source header/info + UI v2 state/form, but does not clear shared cookies by default.
6. Disable and display-only edit preserve auth, variables and cache; execution-affecting edit invalidates only declared generation-owned domains.
7. Old in-flight HTTP/WebView/script result after replacement cannot publish content, cookie writes, cache entries or callbacks into the new generation.
8. Chapter cache invalidates on execution-generation change and delete; favorites/history/bookmarks/progress remain intact.
9. Physical directory deletion error is surfaced, retained as retryable intent and never reported as complete.
10. Replaying completed or partially applied intents is idempotent; duplicate workers are fenced by claim lease/version.
11. URL/sourceId replacement does not migrate or delete user-owned reading records without a separate explicit migration contract.
12. Property-based state-machine test proves no terminal state loses an intent and no stale generation writes after fence.

### Open decisions and stop conditions

- Exact atomic owner/transaction implementation is intentionally unresolved pending Stage-0 Runtime-3.0 storage closure; do not choose Room or alter catalog format here.
- Product owner must approve exact disable behavior (whether disable cancels active requests), source deletion UX for pending cleanup, and whether a separate domain-wide cookie-clear confirmation is acceptable.
- Product owner must define retention/visibility of reading records after source deletion and whether a future explicit remap workflow is desired. Default is preserve.
- Cookie partitioning by source is not approved and would change upstream semantics.
- Source generation storage migration and backup compatibility require a separate proof.
- Login state schema consolidation, chapter-cache generation keys and request cancellation need implementation tasks with separate allowed-file scopes.
- If a source-owned store cannot guarantee idempotent generation-scoped deletion or a stale writer can recreate old state after cleanup, do not activate the replacement generation.

### Disposition

- **Task 026FH: SCOPED COMPLETE / ACCEPTED as a logical policy and contract design only.** It resolves the policy-level questions sufficiently to define a future proof plan, but does not select a persistence implementation or authorize code/data changes.
- No product/upstream source, tests, Gradle, module, dependency, workflow, DB/schema, manifest, license or UI changes. No build/test/CI/device/network/live-source execution. No cookie/cache/login mutation or user-data deletion.
- Global gates unchanged: Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned Legado compatibility NOT ESTABLISHED.
- **Next:** separately preregister a transaction/outbox feasibility PoC against the Runtime-3.0 authoritative data-owner candidates, but only after the Stage-0 architecture/owner constraints are checked. Do not install Room or implement cleanup until the atomicity/recovery proof is accepted.
