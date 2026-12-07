# BADCAT-SEARCH-DETAIL-BACKSTACK-20261208-001

## Registration

- Date: 2026-12-08
- Branch: `integration/legado-upstream-runtime`
- Starting exact HEAD: `0ad9f17cca02e26aab723419db8a5faccae1e4e8`
- Category: First category — Badcat UI / Search flow / Detail navigation
- Status: REGISTERED / INVESTIGATION PENDING / NOT VERIFIED
- User authorization: The user's report and “继续” authorize investigation and repair of this exact navigation defect. No authorization for Layer 2 or eight-category acceptance.

## User-visible defect

Reproduction reported by the user:
1. Search for a book.
2. Open the book introduction/detail page.
3. Tap the top-left back control.
4. The app returns directly to the search bar/home search screen rather than the prior search results.
5. Search again from that bar; the app then returns directly to the app home page instead of showing the new results.

## Target behavior

- Detail back returns to the exact prior search-results screen.
- A new query from that restored search screen displays its results in the search flow, not the app home.
- Preserve query/filter/source/type/page state where the current screen model supports it.
- Preserve existing Badcat UI and visual layout.

## Scope and allowed paths

- Investigate the concrete Search/SearchResults/BookDetail navigation and back handlers.
- Production changes: only the actual affected files under `app/src/main/java/**` once identified; record the exact paths before implementation.
- Regression tests: only corresponding affected files under `app/src/test/**` or `app/src/androidTest/**` once identified.
- Documentation: this audit and `docs/required/01-BADCAT-UI.md`.
- Excluded: Legado runtime, source parsing, persistence schema, unrelated UI, Gradle/dependency changes, workflows, branch configuration, Layer 2 and eight-category acceptance.

## Required investigation

Trace initial search entry, result-to-detail navigation, toolbar back and system back, Activity/Fragment/NavController launch and finish semantics, repeated search submission, task/launchMode/intent flags, and ownership of query/filter/page/scroll state. Confirm the actual root cause from source and tests before editing.

## Risks

- Avoid duplicate Search activities or accumulating stale back-stack entries.
- Do not finish/destroy the original SearchResults screen when opening detail.
- Do not redirect a second search to MainActivity or clear the task.
- Avoid divergent toolbar/system back behavior.
- Avoid losing search query, selected type/source, page and scroll state.
- Do not change unrelated entry paths or visual design.

## Regression acceptance

1. Home → search → results → detail → toolbar back returns to the same results screen.
2. System back from detail returns to the same results screen.
3. Search again after returning shows the new results in the search flow, not Home.
4. Open and back from multiple different details without stack corruption or unexpected page jumps.
5. Initial search entry and other existing search entry paths remain valid.
6. Query and currently supported filters/pagination state are preserved.

## Validation boundary

Only focused checks directly relevant to this UI fix are in scope. Do not trigger Layer 2/eight-category acceptance. Do not modify or cancel workflows/CI. Any Android instrumentation or physical-device acceptance that belongs to Layer 2 remains unrun unless the user separately authorizes it.

## Results

Pending investigation. No production changes or tests have been made at registration.


## Investigation checkpoint — 9e93d2cf920be69271b1ea873525d7459c12fa69

- Source call chain confirmed: search result card → plain `startActivity(SourceBookActivity)`; detail toolbar back → `finish()`. No task-clearing flags on that edge.
- Concrete state-loss gap: saved search data is written even for incomplete searches, but restore exits early unless `saved_search_has_snapshot` is true. That flag is only set on the completed result snapshot. Query, content type and scroll position are therefore not reliably restored for an Activity recreation during a search.
- `SourceSearchActivity.search()` itself contains no MainActivity navigation or finish call. The only inspected clear-top-to-home search navigation is the shared bottom-nav handler; it is not attached to these two screens. The second symptom remains un-attributed and will not be “fixed” by speculative intent flags.
- Implementation allowlist narrowed to: `app/src/main/java/app/badcat/client/SourceSearchActivity.kt`, `app/src/main/java/app/badcat/client/SearchScreenState.kt`, `app/src/test/kotlin/app/badcat/client/SearchScreenStateTest.kt`, this audit, and `docs/required/01-BADCAT-UI.md`.
- Planned regression coverage: completed snapshot round-trip; incomplete snapshot retains query and partial results and is marked retryable; content type/page/source selection/failures/scroll round-trip; malformed saved state safely falls back to the intent query. Normal Activity stack is preserved.
- Status: INVESTIGATION PARTIAL / STATE RESTORATION DEFECT CONFIRMED / SECOND HOME-JUMP CAUSE NOT YET ATTRIBUTED / NO CODE CHANGED.


## Implementation checkpoint

- Added SearchScreenState and a Gson codec for query, content type, page, selected source, partial/completed results, source failures and scroll position.
- SourceSearchActivity now restores query/type even when a search was incomplete; incomplete snapshots remain retryable after source loading instead of being discarded by the old early return. Completed snapshots restore their results without an unnecessary second request. Legacy Bundle keys remain readable.
- Focused tests added for completed-state round-trip, incomplete-state retry behavior and malformed/unsupported snapshots.
- Files changed in this slice: app/src/main/java/app/badcat/client/SourceSearchActivity.kt, app/src/main/java/app/badcat/client/SearchScreenState.kt, app/src/test/kotlin/app/badcat/client/SearchScreenStateTest.kt.
- Validation: pending. This change does not alter Activity launch flags or the normal detail back-stack behavior. The reported second jump to Home remains un-attributed pending additional navigation evidence/runtime reproduction.


## CI linkage — 2026-12-08

- Added regression coverage for the empty in-flight query snapshot and for a blank query that must not schedule a keyword retry.
- Exact-SHA validation commit: `299d043716a2748cb64e08483d27b5987e958be8`.
- First-layer Build #5331 / `47947496988` is queued for that exact SHA; previous Build #5330 / `47947285431` validates the earlier test-only commit and is not final evidence.
- The detail-to-search Activity back stack remains the normal Android stack (`startActivity` then detail `finish()`). The separate second-search-to-Home report remains unattributed and unverified; no speculative task-clearing or navigation changes were made.

## Follow-up authorization and regression checkpoint — 2026-12-08

- User explicitly authorized continuing the API 35 ten-source diagnostic workflow repair and asked to carry forward the prior book-detail/back-to-search repair.
- The existing product fix is present on this branch and is retained: `SourceSearchActivity.kt` restores query/type/page/source/results/failures/scroll, including incomplete searches; `SearchScreenState.kt` encodes/decodes the state; `SearchScreenStateTest.kt` covers completed, partial/incomplete and malformed snapshots.
- Added a regression for the empty in-flight case (query saved, no partial rows/failures yet): it must still decode and remain retryable after sources reload.
- Source review reconfirmed the ordinary detail edge is a plain `startActivity(SourceBookActivity)`, and the detail toolbar back calls `finish()`; neither edge clears the task. Search submission inside `SourceSearchActivity` does not launch `MainActivity`. Therefore the second reported “search again → Home” symptom is still not source-attributed; no speculative task flags or alternate navigation were added.
- This continuation does not claim physical-device navigation acceptance. The focused state tests and first-layer App unit suite are the automated checks available in this slice; actual device back-stack acceptance remains pending.
