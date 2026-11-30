# R3-S0-SOURCE-REPLACEMENT-DELETION-CLEANUP-LIFECYCLE-012 — static lifecycle audit

- Audit date: 2026-11-30
- Registration HEAD: `06e35a6cdc06ddb0182283ffe7aa9a20d3cd917d`
- Audited branch: `integration/legado-upstream-runtime`
- Pinned Legado revision: `330e606c4d57e08adc056ff8ab7a4132c784da9a`
- Scope: read-only source lifecycle caller/data-owner audit. No source, test, Gradle, workflow, database/schema or UI changes; no build/test/CI/device/network/live-source execution.

## 1. Exact evidence snapshots

### Pinned Legado

| Evidence | Blob | Relevant lines / inspected surface |
|---|---|---|
| `BookSourceViewModel.kt` | `f0d1230b2baef6573f958bbdf2bbfeac6c20a9d0` | 54–92: delete, update and enable/disable callers |
| `BookSourceEditViewModel.kt` | `f6b6bff60998be80b6edb985d600ee4607179305` | 52–85: edit/save, URL change, explore/jsLib invalidation |
| `ImportBookSourceViewModel.kt` | `65ef5602476f145e1f95a95eead1ac0551378549` | 129–190: confirmed import publication |
| `BookSourceActivity.kt` | `d766d43011b7f6af51f3b3d5f6657534b5f7dfea` | 535–538, 823–850, 563–572: delete, enable/disable and selection actions |
| `BookSourceDao.kt` | `1c4fbe213aceb96393f1795abe46be6d09249154` | 344–354: DAO delete; enable methods reached from ViewModel |
| `SourceHelp.kt` | `09145629dfb8d92772cf5fa339fda5ed33fb555d` | 73–99, 141–154: source deletion and insertion |
| `SourceConfig.kt` | `6ee84f8ffa0d92902be4b7c8041f3fec16303b49` | 33–47: source preference cleanup |
| `BaseSourceExtensions.kt` | `4b70e9848dde0c3adad44f8cc5147a2abe128cb1` | 17–34: shared-global-state key and removal |
| `CacheDao.kt` | `2d6ababf7c317367c9d0fc71034e060ef6bc2ce3` | 24–42: source-variable/login cache key deletion |
| `CookieStore.kt` | `09720d79f7009db052c080b54fc5fa2805257b64` | full provider previously inspected in Task 026FF; domain/session/WebView side effects |
| `CacheManager.kt` | `9575697d8ed60c0864aa3fd52d548ba059054205` | full provider previously inspected in Task 026FF |
| `SharedJsScope.kt` | `dab7770d746c851c06ad05c08a35a2866a6100b3` | 126–145 and shared-scope invalidation implementation |

### Badcat host

| Evidence | Blob | Relevant lines / inspected surface |
|---|---|---|
| `SourceCatalogActivity.kt` | `3ce197c1019c24591c89ba0036e21cec57405326` | 44–69, 188–224, 424–431, 494–501, 527–530 |
| `FileBookSourceCatalog.kt` | `a26a8ff83734a0caf7dea7d8b6579cc0487bb3e9` | 22–24, 58–159, 187–205 |
| `BadcatReadingEngineFactory.kt` | `fd83183b2570371fca20b0f8b1a7b9a31066c774` | 48–55, 77–105, 223–229, 270–329 |
| `RhinoSourceScriptRuntime.kt` | `879d6ed978894b16271cf5207348176fd040eda7` | 209–215, 561–600, 790–802 |
| `RhinoSourceCookieExtensions.kt` | `c299469c6fb3a70929ac06c7a09c49773d7fc42d` | 7–39 |
| `RhinoSourceCacheExtensions.kt` | `b014c4f03f4161a49f1037993267934cfbcb2a5e` | 13–18, 21–76 and clear implementation |
| `SourceLoginSession.kt` | `47707cce281d9cdaf79da53d16237334261f69a0` | 63–84, 115–147, 150–201 |
| `SharedPreferencesSourceCookieJar.kt` | `2f389d365128529813020b2bd81e242298c298a5` | 25–29, 259–282, 292–359 |
| `SourceScriptKeyValueStore.kt` | `9e369657a1d1f531151428373aa72408b612f5c3` | 4–10, 39–45 |
| `SourceScriptFileCacheStore.kt` | `e2e6ca097ca837926851aae09b81291db28ac583` | 9–18 and source clear implementation |
| `FileChapterContentCache.kt` | `af131b2a946354d3ee485b8f40fa1481da7ed454` | 37, 197–203 |
| `FileBookSourceCatalogLifecycleTest.kt` | `2a9fee01f68ed18109e20b144f5c9e98f8b06996` | lifecycle, retry, cancellation and cache invalidation fixtures |
| `SharedPreferencesSourceCookieJarTest.kt` | `cc76faad660fed243eba4d7cc59d143177b8093d` | 31–51, 124–133, 187–219 |

## 2. Pinned upstream lifecycle

### 2.1 Delete

The product delete action calls `BookSourceViewModel.del` → `SourceHelp.deleteBookSourceParts` → `deleteBookSourceKeys`. The latter deletes source rows inside a Room transaction, then removes source preference keys and clears the in-memory source-variable cache. Per-source deletion clears the shared JS global state by source key and deletes the source's `v_*`, `userInfo_*`, `loginHeader_*`, `sourceVariable_*` and `infoMap_*` CacheDao rows.

The inspected deletion chain does **not** call `CookieStore.removeCookie`, clear the domain cookie row, clear the session-cookie bucket or remove WebView cookies. Cookie deletion is a separate explicit operation: the BaseSource login-header removal path calls CookieStore, and the edit UI has a separate clear-cookie action. Do not conflate deleting a BookSource row with logging out/removing its cookies.

### 2.2 Enable / disable

`BookSourceViewModel.enable`, `enableSelection` and `disableSelection` delegate to `BookSourceDao.enable`. The inspected caller path only changes the enabled flag; it does not invoke source-state cleanup, remove cookies, delete login state or clear source caches.

### 2.3 Edit / replace

`BookSourceEditViewModel.save` has targeted invalidation:
- if `exploreUrl` changes, it clears the old explore-kind cache;
- if `jsLib` changes, it removes the old SharedJsScope entry and its imported-library cache/global state;
- if the source URL changes, it calls `SourceHelp.deleteBookSource(oldUrl)` before inserting the new source;
- if the URL is unchanged, it deletes the old row and removes source preference keys, then inserts the replacement. It does not use the full `deleteBookSource` path in this branch.

The URL-change delete path therefore clears the old shared-global state and source-variable/login cache keys through SourceHelp, but still does not explicitly clear CookieStore's domain/session/WebView cookies. The same-URL edit path performs the narrower preference cleanup plus the explicit explore/jsLib invalidations above.

### 2.4 Import replacement

After import selection, `ImportBookSourceViewModel.importSelect` publishes selected source records through `SourceHelp.insertBookSource` inside `NonCancellable`, then updates replacement rules and any matching active ReadBook source reference. The insert path is a DAO upsert; it does not call the delete cleanup path, clear CookieStore, remove source variables or invalidate SharedJsScope as part of this import caller.

## 3. Host lifecycle and actual fan-out

### 3.1 Catalog mutation order

Production catalog construction in both `SourceCatalogActivity` and `BadcatReadingEngineFactory` supplies `HostSourceLifecycleCoordinator.invalidateSource` as the invalidation callback. The catalog uses one process-wide Mutex for its AtomicFile, and a process-local `pendingSourceCleanupIds` set shared across catalog instances.

- `importJson`: decode; compare by sourceId; only changed existing IDs enter the replacement cleanup list; write the merged catalog; publish the new revision snapshot; then invalidate those IDs. New IDs and unchanged existing records do not trigger cleanup.
- `setEnabled`: persist and publish first; when the value changes, invalidate the source. A repeated same-value call does not add that ID, but does retry any previously pending cleanup IDs.
- `remove`: write the reduced catalog and publish first; then invalidate the requested source ID even when the record was already absent, allowing a pending cleanup retry.
- Cleanup failures are returned after the catalog mutation has committed. Cancellation queues the not-yet-confirmed target IDs before propagating. Non-cancellation failures remain queued for a later catalog mutation to retry.

The Activity UI routes network and file imports through the same `catalog.importJson`; enable switches call `catalog.setEnabled`; delete confirmation calls `catalog.remove`.

### 3.2 Cleanup fan-out

`HostSourceLifecycleCoordinator.invalidateSource` snapshots all live chapter-cache and script-runtime consumers. Each registered `FileChapterContentCache` receives `invalidateSource`; the cache self-registers at construction and invalidates its save fence before purging source-owned entries.

For Rhino, the coordinator calls one registered `RhinoSourceScriptRuntime.clearSourceState`. That method serializes against source evaluation using the source mutex, clears source scopes/globals/library hashes/shared globals, then iterates all live Rhino runtime instances and clears their Java/source/cache extension objects, cache-extension memory, source KV, file cache, physical source cache, login session and configured cookie clearer. Non-Rhino runtime implementations registered with the coordinator are reported as unsupported cleanup consumers.

Production factory injection maps the cookie clearer to `SharedPreferencesSourceCookieJar.clearDomain(sourceId)`; the catalog Activity's own runtime uses the same domain-clear callback. The login store is sourceId-keyed; KV/file/chapter caches are sourceId-keyed; the cookie jar itself is keyed by effective registrable domain.

### 3.3 Cookie sharing and cross-source effect

The host cookie jar intentionally shares name/value cookie state across hosts/paths in the same effective domain. Its tests explicitly establish same-domain sharing and full-domain removal. `clearDomain(sourceId)` treats the source URL as the lookup URL and removes the entire effective-domain bucket, including session state and WebView import metadata.

Consequently, deleting, disabling or replacing one host source can clear cookies used by another source with the same effective domain. This is not sourceId isolation: the other source's cookie bucket is shared. More importantly, it is not equivalent to the inspected pinned BookSource delete/enable/import paths, which do not clear CookieStore as part of those operations. Task 026FF's domain-wide CookieStore removal behavior remains valid for explicit cookie removal, but it must not be generalized to source deletion.

## 4. Lifecycle coverage and test evidence

Host lifecycle tests cover:
- cleanup occurs after catalog commit;
- changed same-ID imports invalidate, new/unchanged records do not;
- cleanup failure is surfaced after commit and can be retried;
- repeated enable value retries queued cleanup but does not re-invalidate on a no-op change;
- remove of an absent source retries pending cleanup;
- cancellation queues cleanup for a later operation;
- separate catalog instances share revision publication and chapter-cache invalidation;
- unsupported registered runtime consumers are surfaced.

Cookie tests cover same-effective-domain sharing, different-domain isolation, persistence versus process-only session cookies, explicit domain removal, single-name removal and WebView metadata cleanup. These tests establish the constituent behaviors; they do not test the combined product case “remove source A while source B shares the same domain”.

No test found in the inspected lifecycle fixtures proves process-death recovery of `pendingSourceCleanupIds`. The queue is a top-level in-memory `linkedSetOf`; `FileBookSourceCatalog.all()` only reads the AtomicFile and publishes a revision snapshot. Thus a process death after the durable catalog write but before cleanup confirmation loses the retry queue. Persistent login preferences, persistent cookies, KV/file caches and chapter cache entries may remain orphaned until some separate cleanup occurs. This is a static durability gap, not a reproduced crash test.

## 5. Crosswalk / confirmed deltas

| Lifecycle event | Pinned Legado behavior | Badcat host behavior | Result |
|---|---|---|---|
| Delete source | Room transaction; clear shared JS global state; delete source-variable/login cache keys and source config; no explicit CookieStore removal in inspected delete chain | Commit catalog removal, then clear runtime, login/KV/file/chapter caches and entire effective-domain cookie bucket | **Mismatch:** host deletion is more destructive for cookies and may affect another same-domain source |
| Disable / enable | DAO enabled flag only | Any changed enabled flag triggers full source-state invalidation | **Mismatch:** host discards login, cookies, variables, files and chapter cache on toggle |
| Import same-URL replacement | DAO upsert and replacement-rule refresh; no full source cleanup in inspected import path | Changed existing sourceId triggers full cleanup after write | **Mismatch:** host invalidates more state than pinned import path |
| Edit same URL | Targeted old explore/jsLib invalidation; row replace and SourceConfig cleanup | No source edit UI/path; import replacement uses full cleanup | **Not equivalent / edit path absent** |
| Edit changed URL | Delete old source through SourceHelp, then insert new; old shared global/source-variable state removed, cookie not explicitly removed | Importing new sourceId treats it as new; old ID remains unless separately removed | **Gap:** no atomic old-ID→new-ID replacement operation in host catalog |
| Cleanup failure | Upstream Room transaction protects row deletion; no host-style cross-store retry journal in inspected caller | Catalog mutation committed; error returned; in-memory pending set retries on later mutation | Host adds retry behavior but it is not restart durable |
| Same-domain cookie state | CookieStore is domain-scoped; explicit CookieStore removal is domain-wide; source delete/disable/import do not invoke it in inspected callers | Same-domain sources share bucket; lifecycle clear removes whole bucket | **Mismatch:** lifecycle event invokes a broader cookie removal than upstream caller |

## 6. Remaining unknowns and limits

- This is a static caller audit. It does not dynamically execute source import/edit/delete or multi-source cookie behavior.
- The inspected upstream product paths are BookSource manage, edit and import. This is not a compiler-generated call graph of every internal DAO mutation.
- Whether the host's stronger cleanup on disable/replacement is an intentional security policy is a product decision; it cannot be labeled upstream-compatible without an explicit exception and differential contract.
- No process-death/restart cleanup recovery was established.
- The host catalog has no dedicated edit operation; changing a source URL by importing a new URL is not linked to the old source ID.
- No build, unit test, CI, device, network or live-source execution was performed by this registered task.

## 7. Result

**COMPLETE — STATIC LIFECYCLE AUDIT ONLY.** The identified source mutation paths and cleanup fan-out are mapped. Confirmed compatibility blockers are the host's destructive cleanup on enable/disable and same-ID import replacement, whole-domain cookie removal on source lifecycle events, lack of old-ID/new-ID edit replacement, and the process-local cleanup retry queue's lack of restart durability.

Only the registered audit note, category-3 overview and category-3 checklist are allowed to change. No production code, tests, Gradle, workflow, database/schema, UI or APK was changed. Phase A remains OPEN; Stage-0 remains IN PROGRESS / NOT ACCEPTED; Stage-1 remains NO-GO; Task 027 remains BLOCKED; full pinned Legado compatibility remains NOT ESTABLISHED.
