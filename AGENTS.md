# Project working instructions

These instructions are persistent requirements for all future work on this repository. Read this file before making changes.

## User requirements

- **Hard pre-task checklist gate (mandatory for every technical task):** Before any code inspection intended to lead to edits, source/test changes, workflow changes, CI execution, commits, builds or APK packaging, reread this entire `AGENTS.md`, the entire `docs/required/00-MASTER-WORKFLOW.md`, the entire single relevant category checklist, and the current task audit/registration. Do not rely on chat memory, summaries or a previous session's reading. Confirm that the task has a registered ID, exact scope, allowed paths, pinned source revision where applicable, risks, tests and pass/fail exit criteria. If any required document is missing, unread or incomplete, stop before modifying files or triggering CI and repair the documentation gate first. This is a hard stop, not a suggestion.
- **Layered validation gate:** Layer 1 consists of exactly four groups: (1) contract tests, (2) fixed-version Rhino dependency verification, (3) restricted Rhino host tests, and (4) Third-category App unit tests. No other acceptance work may run as part of Layer 1. Layer 2/eight-category acceptance may begin only after all four Layer-1 groups pass on the same exact HEAD and the user explicitly approves it in the current conversation. A request to continue ordinary repair is not approval for Layer 2.
- Work directly from the repository and source URLs the user provides. Inspect source data and code yourself; do not ask the user to download or upload files that can be fetched from the supplied URL.
- Prioritize fixing reported defects with code changes and regression tests. Do not stop at explanations or merely list likely causes.
- Preserve the existing app UI and visual design unless the user explicitly requests UI changes.
- Do not repeatedly ask for project background or information already present in issues, commits, chats, or repository files.
- Be concise and action-oriented in user updates.
- Never claim a fix, test, build, source, or APK is successful unless it has actually been verified. Clearly separate app-side defects from upstream website/network failures (403/404/429/5xx, TLS, timeouts).
- After each meaningful change, run the narrowest relevant tests, then the full available test/build workflow when practical. Inspect CI results and artifacts before sharing them.
- Keep source compatibility broad: implement Legado-compatible JavaScript bridge APIs and rule semantics with regression tests; do not patch one source with brittle special cases when a shared compatibility fix is appropriate.
- Treat search, book detail, TOC extraction, chapter opening, and chapter content as one end-to-end reading flow. Verify each stage independently.
- Keep this file updated when the user gives new durable project requirements.
- **Eight-category full acceptance requires explicit approval:** before starting or triggering the eight-category complete acceptance, ask the user in the current conversation and wait for an explicit yes. Do not infer approval from “continue”, completion of a category, or a request for ordinary repair/validation. Do not push a commit that automatically triggers that acceptance before approval.
- For the user's current explicitly stated task scope, the words “开始” or “继续” authorize execution of that scope; do not repeatedly ask for the same approval. This does not waive the separate explicit approval gate before starting the second-layer eight-category full acceptance.
- Do not routinely cancel existing CI runs. Leave active runs intact unless the user explicitly asks to cancel them.

## Compatibility workstreams
Track these as separate workstreams and verify each with fixtures and tests:
1. Rhino/Legado JavaScript: `java.*` helpers, `java.ajax`, URL scripts, per-card scripts, `jsLib` and `mainJs`, source isolation and execution limits.
2. Rule engine: CSS, XPath, JSONPath, regex, selector collection-vs-scalar semantics, combined selectors, variables and replacement rules.
3. HTTP and URL: URI/fragment handling, encoding helpers, redirects, headers, cookies, TLS diagnostics, status codes, retries and timeouts.
4. Search and discovery: GET/POST search, bookList extraction, field rules and pagination.
5. Book detail: metadata extraction, detail scripts and TOC URL resolution.
6. Table of contents: multi-page TOCs, chapter URL resolution, ordering, deduplication and incremental updates.
7. Chapter content: body extraction, content scripts, next/previous navigation, decoding and replacement.
8. Import and diagnostics: source import/export compatibility, stage-specific actionable errors and reusable regression fixtures.
9. Android integration: end-to-end search -> detail -> TOC -> chapter content while preserving the existing UI.

Do not mark a workstream complete based only on compilation. Require focused tests and, where possible, an end-to-end fixture. Keep upstream site failures (403/404/429/5xx, TLS validation, timeouts) separate from engine compatibility defects.

## Non-negotiable: deliver the complete upstream Legado runtime

The user's explicit requirement is a **complete Legado implementation**, not a simplified edition, a selector-only subset, a compatibility facade with missing behavior, or placeholder APIs. This section is mandatory reading before every work session and before every code change.

1. **Use the pinned upstream implementation as the behavioral source of truth.** The pinned revision is `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Integrate the real upstream models, rule lifecycle, AnalyzeRule/AnalyzeUrl behavior, script runtime/extensions, networking, source lifecycle, reading flow and batch behavior. Do not silently replace upstream behavior with locally invented subsets.
2. **No fake completion.** No no-op methods, null placeholders, unsupported stubs, selector-only substitutes, or simplified implementations may be presented as complete Legado APIs. If a host capability genuinely cannot exist in a particular context, preserve the exact upstream contract and implement its documented behavior/error semantics; document the limitation explicitly rather than pretending the API is complete.
3. **Every new upstream/original API triggers a full compatibility re-audit.** Before implementing it, inspect the exact pinned upstream declaration and call sites, then search the entire existing project for same-name methods, adapters, shims, fallback paths, duplicate implementations, overloads, test doubles and callers. After implementation, re-audit all affected old code and call paths—not just the new file—to find conflicting semantics, stale simplified code, shadowed overloads, changed nullability/types, lifecycle mismatches, threading issues, state leakage and regressions. Update or remove obsolete compatibility code where appropriate.
4. **Regression tests are mandatory for both sides of the change.** Add tests for the new API's upstream-compatible behavior and regression tests for existing callers/implementations affected by the change. Cover overloads, null/empty/error cases, source isolation, lifecycle/context, and persistence where relevant. Run focused tests, then the broadest practical test/build suite. Inspect CI logs and APK artifacts; never infer success from a commit or a queued workflow.
5. **Do not stop at compiling.** Verify behavior against pinned upstream tests/fixtures and real source flows where feasible. For reading, verify search -> detail -> TOC -> chapter content, including URL resolution, scripts, pagination, cookies/network behavior and replacement. For batch APIs, verify real batch context and durable cache persistence. A null batch context or fail-fast cache method is not batch support.
6. **Preserve the host product while completing the engine.** Keep Badcat's existing UI, navigation, page hierarchy, controls, gestures and existing features intact unless the user explicitly requests a change. The engine must be complete behind the host integration, not achieved by deleting or weakening host behavior.
7. **No partial release labeling.** Do not call the result “Legado complete/full version” and do not deliver it as the requested final APK until the required upstream runtime, host integration, regression suite, real-source checks and Android installation/device validation have passed. Report incomplete items plainly.
8. **Mandatory pre-change checklist (perform every time):**
   - Re-read this `AGENTS.md` in full.
   - Record the active branch and starting HEAD; honor the user's explicit current write-target instructions.
   - Confirm the pinned upstream revision and inspect the exact upstream API/source being changed.
   - Search all existing code, adapters, compatibility layers, call sites and tests for affected behavior.
   - Write down the compatibility and regression risks before editing.
   - Implement upstream-compatible behavior; avoid duplicate or simplified shims.
   - Add/update tests for the new API **and** all affected old behavior.
   - Run focused tests and the broadest practical build/CI; inspect failure logs.
   - Review the complete diff for regressions and verify the branch ref after pushing.
   - Update this checklist whenever the user adds a durable project requirement.

If a task appears to conflict with this policy, follow this policy and the user's complete-Legado requirement; do not take the shortcut of implementing only the newly mentioned method.

## Mandatory checklist navigation and work discipline (2026-11-20)

Canonical checklist system:
- `docs/required/00-MASTER-WORKFLOW.md` — read for every task.
- Read exactly the relevant category checklist for a single-category task:
  1. `docs/required/01-BADCAT-UI.md`
  2. `docs/required/02-READER.md`
  3. `docs/required/03-LEGADO-RUNTIME.md`
  4. `docs/required/04-ADBLOCK-ADMARK.md`
  5. `docs/required/05-PP-RULE.md`

Do not require every session to reread all five category lists or all historical audits. For a cross-category task, read only the additional category lists actually affected. Historical audit files are supporting evidence, not routine entry checklists. In particular, Legado work uses the master workflow plus the single consolidated category-3 checklist.

For every task:
1. Record the current branch and starting HEAD; honor the user's explicit current write-target instructions.
2. Read this AGENTS file, the master workflow and the relevant category checklist.
3. Before code changes, register scope, exact target, upstream source/pinned SHA, callers, data ownership, compatibility/security risks, contract/regression tests and acceptance/exit criteria in the relevant category checklist.
4. Execute only the registered scope. If the checklist is incomplete, correct it before code.
5. After work, record actual files/behavior, test commands/results, exact CI run/head, artifact hashes, unresolved items and checklist self-review in that category checklist.
6. Never mark completion based on a plan, documentation-only commit, compilation alone, pending CI or unverified APK.

This process is mandatory; do not begin a code change while its task and regression/acceptance requirements are absent from the checklist.


## Mandatory complete-Legado migration order (user-confirmed 2026-11-20)

Execute the remaining work in this dependency order; do not skip ahead or treat a later layer as complete while an earlier contract is still lossy:

1. **Official data models and lossless serialization** — pinned BookSource, Book, BookChapter, nested rule models, and related source/book/chapter state; preserve all official fields and unknown JSON fields through import, persistence, mutation, and export.
2. **Complete rule engine** — pinned AnalyzeRule / AnalyzeUrl lifecycle and CSS, XPath, JSONPath, regex, JS, variables, replacement, request and response semantics.
3. **Rhino extension compatibility** — close the audited JsExtensions declaration/overload gaps and reconcile host ABI differences such as java.getSource() without breaking existing callers.
4. **One unified reading lifecycle** — route search, discovery, detail, TOC, and chapter content through the same upstream-compatible model, rule, URL, script, HTTP, cookie and source-state lifecycle.
5. **Batch context and durable content cache** — implement upstream-compatible batch chapter context, deduplication, persistence, invalidation and resume behavior; an empty context or throwing cache method is not support.
6. **Badcat product parity and final acceptance** — preserve the original five product categories and existing UI/navigation/gestures; verify real sources, Android install/device behavior, and release packaging.

Each stage requires a separate pre-registration, full caller/adapter/test audit, focused and broad regression suite, exact-head CI/artifact inspection, and an honest remaining-gap report. The pinned upstream SHA remains 330e606c4d57e08adc056ff8ab7a4132c784da9a. Never claim complete Legado or deliver a final release APK before all gates pass.


## 2026-11-20 pre-registered implementation scope — Stage 1 official models and lossless serialization (NO RUNTIME CODE EDITS YET)

### Current branch and evidence baseline
- Historical baseline recorded at the time: integration/legado-upstream-runtime, inspected HEAD 2b2bf91afca2dce8c07642eae4ae95f1a228937c. This historical note does not impose a current branch-only restriction.
- Pinned upstream Legado revision: 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Latest exact-code-head Actions run: 44630795195, head 2b2bf91afca2dce8c07642eae4ae95f1a228937c; all reported job steps completed successfully, including contract tests, app unit tests, Rhino verification, Debug APK assembly and live source sampling. JUnit/APK/live-source artifacts still require inspection before recording detailed counts or source outcomes.
- Existing host boundary: integration-contract/.../ReadingEngine.kt defines simplified BookSource, BookCandidate, BookDetail, and BookChapter; LegadoBookSourceCodec parses selected source fields and stores rawJson, while the engine consumes selected fields. FileBookSourceCatalog persists descriptors and mutates enabled state through the codec. The rule entities currently present under app/src/main/java/io/legado/app/data/entities/rule/ are only a partial set of pinned models.
- Pinned upstream model sources identified: app/src/main/java/io/legado/app/data/entities/BookSource.kt, Book.kt, BookChapter.kt, and data/entities/rule/{ExploreRule,SearchRule,BookListRule,BookInfoRule,TocRule,ContentRule,ReviewRule}.kt. These models include Android/Room/Parcelable and runtime-facing contracts; they cannot be copied blindly into the platform-neutral module.

### Exact implementation target
Build a deliberate model/serialization compatibility boundary for Stage 1:
- Compare the exact pinned upstream declarations, nested types, default values, annotations/converters and serialization behavior for BookSource, Book, BookChapter and all source rule models.
- Inventory all current host model declarations, JSON codecs, catalog persistence/mutation/export paths, runtime constructors, UI adapters, tests and callers before changing any type or signature.
- Define and implement a lossless representation/adapter strategy that retains every official known field plus unknown/future fields across import -> in-memory representation -> persistence -> edit/toggle -> export. Preserve source identity semantics (bookSourceUrl) and book/chapter identity and ordering semantics.
- Map nested rule models using the pinned upstream contract; do not leave rule objects as opaque strings where runtime behavior needs typed models, and do not invent defaults that differ from upstream.
- Keep Android/Room/Parcelable concerns at the Android boundary; do not introduce an incompatible dependency or break the platform-neutral contract merely to copy upstream annotations.
- Keep existing UI and all current ReadingEngine callers source-compatible during the migration, or add explicit, tested adapters and migrate every caller in the same change.

### Compatibility/security risks to audit before edits
- Room annotations, Parcelable, ignored/transient properties, converters, lazy variables, BaseSource identity, and upstream helper dependencies may not compile or behave in the current host module.
- Gson/Kotlin serialization differences: missing vs null vs default values, numeric coercion, enum/unknown values, nested rule objects encoded as object or string, ordering, escaping, and unknown-field preservation.
- Existing code relies on BookSource.id/baseUrl for source identity and login/session scoping; do not change this identity path accidentally.
- Existing raw JSON preservation and import bounds/validation must not regress; mutations must alter only the intended fields and retain all other JSON members.
- Book/chapter key collisions, chapter indices, duplicate URLs, and runtime call sites must be audited before mapping to upstream Book / BookChapter.

### Required tests and acceptance
- Add pinned-upstream model contract tests for required/optional/default fields, nested rule types, unknown fields, null/missing values, enum/type edge cases, and identity/equality behavior where relevant.
- Add import/export round-trip fixtures from official upstream JSON, including future unknown keys and every rule family; verify semantic equality and field preservation.
- Add persistence round-trip and targeted mutation tests: import -> reload -> enable/disable or edit one field -> export; assert all unrelated fields remain byte/semantically intact.
- Add regression tests for every existing BookSource, BookChapter, LegadoBookSourceCodec, FileBookSourceCatalog, source-login identity, and ReadingEngine caller touched by the change.
- Run focused model/codec/catalog tests, :integration-contract:test, full :app:testDebugUnitTest, and :app:assembleDebug on the exact final code head; inspect XML reports and APK artifact. Verify all five rule models and all audited callers are represented in the adapter map.
- Acceptance is this Stage 1 slice only; it does not establish complete AnalyzeRule/AnalyzeUrl, full Rhino, unified runtime, batch support, UI parity, physical-device validation or release readiness.

### Explicit exclusions
No UI redesign; no changes to main; no selector/rule-engine rewrite; no Rhino extension expansion; no java.getSource() ABI change; no batch API/cache implementation; no unsupported stubs/no-op shims; no release APK claim.

### Required self-review before code
Re-read AGENTS, docs/required/00-MASTER-WORKFLOW.md, docs/required/03-LEGADO-RUNTIME.md and this registration; verify branch head again; inspect full pinned upstream model declarations and every affected host caller/adapter/test; list compatibility risks and test cases before editing. If inspection shows this registered scope is incomplete, amend this ledger first. After implementation, record exact changed paths, test results, CI run/head, artifact inspection, remaining gaps and a checklist self-review.


## Validation layer boundary — user-confirmed 2026-12-07 (highest priority)

There are exactly **two validation layers**. This boundary overrides any older checklist, workflow, task note, or historical CI plan that places additional validation in Layer 1.

### Layer 1 — only these four items
1. Self-written feature/functionality tests and contract tests.
2. Pinned/fixed-version Rhino dependency validation.
3. Restricted Rhino host tests.
4. Third-category App unit tests (第三类 App 单元测试).

No other validation, build, packaging, or acceptance activity belongs to Layer 1. The four items above are exhaustive, not examples.

### Layer 2 — everything else
All validation or verification not explicitly listed in Layer 1 belongs to Layer 2. This expressly includes, but is not limited to:
- Debug/release APK assembly, packaging, signing, DEX inspection, and artifact verification;
- Android API 28/API 35 emulator, device, instrumentation, compatibility, and installation tests;
- WebView device/emulator or end-to-end validation beyond the restricted Rhino host tests listed in Layer 1;
- large-scale real-book-source acceptance and full search/detail/TOC/content flow acceptance;
- the eight-category complete acceptance and any other broader integration, system, product, or release acceptance.

### Execution and authorization
- During a Layer 1 task, run only the four listed items. Do not add APK assembly, API matrices, device tests, broad integration checks, or other convenient CI jobs to Layer 1.
- Layer 2 must not start unless the user gives explicit approval in the current conversation. “开始” or “继续” for a Layer 1 task does not authorize Layer 2.
- Do not remove or weaken project requirements such as minimum Android API 28 merely because its compatibility verification is in Layer 2. A support requirement and the layer in which it is validated are separate things.
- Do not cancel active CI runs unless the user explicitly asks to cancel them. Do not change workflows or trigger additional CI beyond the authorized task scope.
- When workflow structure currently bundles Layer 1 with Layer 2 activities (for example, an assemble-debug job), separate/gate those activities so the Layer 1 path executes only the four permitted items. Preserve Layer 2 work behind its explicit approval gate.

## Book-source validation scope discipline — user correction (2026-12-08)

- The established broad public-source campaign is **80 distinct source hosts**. A later run that tests **10 sources** is a bounded cohort/subset or diagnostic run within that 80-source plan unless its registration explicitly says otherwise. Never silently replace the 80-source target with 10, and never treat a 10-source result as completion of the 80-source campaign.
- Read the exact task registration and CI workflow/test implementation before describing what a source-validation CI tests. Distinguish source runtime/compatibility validation (search/rules/detail/TOC/content, as actually invoked) from source import/export validation (file/network import, selection, persistence, catalog reopen). They are separate capabilities and must never be conflated.
- Preserve the campaign denominator and cohort relationship in every report: total planned corpus = 80; current run cohort = actual number selected (e.g. 10); identify the exact source IDs/hosts and stages executed; record passed/failed/blocked/not-run counts and remaining corpus. Do not infer “80 passed” from 80 descriptors loaded or requests attempted; only count a source as passed for the stage(s) it actually completed.
- A successful 10-source CI means only that its 10-source registered scope passed on that exact SHA. It neither proves the other 70 nor changes the 80-source acceptance target. Continue the original sequence and remaining cohort; do not invent an import task or switch task category because the word “source” appears.
- Before writing a next-step task, compare its purpose, inputs, test class, and expected output with the user's current plan and the prior registered task. If they differ, do not register or execute it without explicit user direction.

## Erroneous task registration rollback and sequence preservation (2026-12-08)

- If an assistant-created task registration is found to contradict the user's active task, mark it WITHDRAWN / INVALID NEXT STEP in the canonical task ledger before continuing. Do not let it reorder or replace existing registered work.
- Keep historical work items as historical records; withdrawing a mistaken next-step designation does not erase genuine unrelated gaps. Do not implement or trigger CI from a withdrawn entry.
- Restore the previously established task sequence from its original registration and exact CI evidence. Never invent a replacement task ID to compensate for an ordering mistake. For the 80-source campaign, preserve the 80-source denominator and treat smaller cohorts (including 10-source diagnostics) only as subsets unless the original registration says otherwise.


## User mandate — exact pinned Legado behavior, no locally retained semantic deltas (2026-12-12)

For all Legado source-runtime work, the fixed upstream commit 330e606c4d57e08adc056ff8ab7a4132c784da9a is the sole behavioral source of truth. Do not retain locally invented, simplified, narrowed, stricter, or otherwise divergent source-visible behavior merely because it is safer-looking, easier to compile, or already covered by tests. Match upstream signatures/overloads, Java-visible types, return objects, defaults/nullability, ordering, state mutation, exceptions, request/redirect/TLS/Cookie semantics, file/archive behavior, charset, cache/variable persistence, callbacks, coroutine/thread context, cancellation and cleanup.

Typed Host Ports may adapt Android/platform ownership only if the adaptation is invisible to source scripts and preserves every upstream observable contract. A platform/security constraint that prevents exact behavior is a hard blocker requiring an explicit product/security decision; do not silently substitute different behavior and call it compatible. Preserve Badcat UI/Reader and product-level Android API requirements; these do not authorize Legado runtime semantic differences.

Every identified delta must be mapped to the exact pinned declaration/caller, Badcat production caller, observable impact, data/security risk, replacement plan and differential test. Remove obsolete shims only after a complete caller audit. Stage-0 architecture audit must establish the complete dependency/resource/native/license, reflection/R8, typed Host Port and single-owner closure before any Stage-1 implementation. See docs/audits/legado-runtime-3.0-stage0-architecture-audit.md §24.441.
