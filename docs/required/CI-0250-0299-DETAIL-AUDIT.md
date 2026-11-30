# 第三类历史 CI 详细审计：#0250–#0299（50 次运行）

- Repository: xkszds/badcat-legado-client
- Branch/event: main / push
- Workflow: Android debug build
- Scope: #250–#299 inclusive; 50 real runs.
- Outcome: 0 success / 50 failure / 0 pending.
- All 50 jobs fail at Android SDK setup Step 4. Platform install, Gradle setup, contract tests, Debug APK assembly and upload are skipped. Logs sampled at #250 and #300 show sdkmanager package tools missing, after preinstalled sdkmanager version mismatch; the step exits code 1. No JUnit/APK/DEX/instrumentation/source-smoke evidence is produced.
- The exact source/docs changes below were committed, but none was compiled or tested by these CI runs.
- Per-run seven-part evidence audit progress: **36/50**; CI #250–#285 are fully recorded in §§1–36, and #286 is the next candidate. The aggregate index below is not a substitute for the remaining per-run evidence records.

## Per-run identity and commit diff

| CI | Run ID | Job ID | Created UTC | Exact HEAD SHA | Actual change |
|---:|---:|---:|---|---|---|
| #250 | 43699774743 | 132768147190 | 2026-11-15 09:32:58 | fc75b8f1acca892e88da48eb38aa5e35aefbe279 | Added AnalyzeUrl JS compatibility gate documentation |
| #251 | 43699778269 | 132768157637 | 2026-11-15 09:33:00 | 305ca8f1d26811a57348dfced31f2f98e989c78d | Updated build-status docs for AnalyzeUrl audit |
| #252 | 43699924825 | 132768607709 | 2026-11-15 09:34:49 | 8fc681e9593dcba81bee3b56dba69dcc16a1781d | Added isolated Legado embedded URL template evaluator (81 lines) |
| #253 | 43699927477 | 132768616514 | 2026-11-15 09:34:51 | c94e5abab1c8e2a8cf89411a112de05bf514355a | Added embedded URL template compatibility tests (67 lines); not run |
| #254 | 43699965749 | 132768724986 | 2026-11-15 09:35:16 | 391cba4b8b411e0d1c85e31e5d1c562ffe6218c7 | Changed empty embedded expression semantics in template evaluator |
| #255 | 43699969391 | 132768735884 | 2026-11-15 09:35:18 | b7399cddfc16e956b9c63a10bf227c3835c39f24 | Updated template tests to use existing coroutine core; not run |
| #256 | 43699998837 | 132768825505 | 2026-11-15 09:35:40 | 7031c0abcda44df680449ed44e5e1a0624fcdfc6 | Added explicit numeric conversion branch in embedded template evaluator |
| #257 | 43700001634 | 132768834327 | 2026-11-15 09:35:42 | 17ab69f7ebcf48ad099f4ecb6ac8e276ac3f293e | Corrected empty template replacement expectation in tests; not run |
| #258 | 43700028556 | 132768918955 | 2026-11-15 09:36:02 | 4f5f3dcca8e0b76303bbd5c7207bc719eee8292a | Documented isolated embedded URL template helper |
| #259 | 43700031246 | 132768927613 | 2026-11-15 09:36:04 | a7ca5f999605b93e5296d979c28b54d20d71720b | Updated build-status docs for embedded template helper |
| #260 | 43700057836 | 132769008457 | 2026-11-15 09:36:25 | 5b1482e6d75dfa53e6b69685a661bbe09e57fcdd | Preserved literal text around empty embedded results |
| #261 | 43700059525 | 132769013339 | 2026-11-15 09:36:26 | 6074ffda9e732e72fc4375b033765be4f0bcae0d | Added upstream empty-result prefix-retention test; not run |
| #262 | 43700070807 | 132769048428 | 2026-11-15 09:36:34 | 2e92e32b7ef81de5204369ad68355a3a20322708 | Clarified upstream empty expression semantics in docs |
| #263 | 43700072693 | 132769054222 | 2026-11-15 09:36:36 | 1febb77ba12192df983db3313a96bf1fee1e6bce | Updated build-status docs for empty expression semantics |
| #264 | 43700663682 | 132770860482 | 2026-11-15 09:44:11 | 697c4dff1f3445178017700f07e5eda31cc1ec2d | Added Legado query/form parameter encoder (138 lines) |
| #265 | 43700688357 | 132770933458 | 2026-11-15 09:44:30 | 738c22168f51b0a8ac07a618989aa5c801ff27b3 | Aligned escape and query encoding semantics |
| #266 | 43700696173 | 132770958450 | 2026-11-15 09:44:36 | 82055152c8449f96a7298e2cae28bcee6120ad2e | Added URL parameter encoder regression tests (55 lines); not run |
| #267 | 43700716214 | 132771019393 | 2026-11-15 09:44:51 | fc52f144866cf444fd8b9571de130d3721d298d2 | Corrected URL encoder test vectors; not run |
| #268 | 43700804257 | 132771283493 | 2026-11-15 09:45:53 | 6368d9983098d3d411ea9ff8256dcb4f23bdb1f8 | Test-vector commit; GitHub commit file list empty, no code diff |
| #269 | 43700817969 | 132771325790 | 2026-11-15 09:46:04 | 5bdc90c3ace28bfb252a5c938c59a3301832e504 | Repaired URL encoder regression vectors; not run |
| #270 | 43700830038 | 132771364554 | 2026-11-15 09:46:13 | c2bc7dfc81ecb9ce1353a99eed163e1f01731d6c | Updated AnalyzeUrl URL parameter encoding gate docs |
| #271 | 43700837403 | 132771387671 | 2026-11-15 09:46:19 | 5e5a6c18d96975dc75fba6a9b6dd57c1ef6a4144 | Updated build-status docs for URL parameter encoder |
| #272 | 43700878245 | 132771517706 | 2026-11-15 09:46:50 | 5034aa370b9662dcf98b0e5c48df75e4a1299e50 | Fixed URL encoder character-set construction |
| #273 | 43700927535 | 132771671838 | 2026-11-15 09:47:27 | baa580bec1ec4ecf211ea0beccd14fc111317feb | Corrected UTF-8 query encoding test expectation; not run |
| #274 | 43700949309 | 132771738350 | 2026-11-15 09:47:44 | 884b7c75ea07acfe742ac78ab85470bd98548555 | Updated build-status docs for isolated Kotlin encoder |
| #275 | 43701332945 | 132772907006 | 2026-11-15 09:52:30 | d012fb2384647c5ab6246345b234508d3a33196b | Repaired URL encoder character sets and upstream branching |
| #276 | 43701357553 | 132772980371 | 2026-11-15 09:52:49 | 53ac1083d87f267ede0d4b6c7243210f2d112190 | Matched Legado query PercentCodec path |
| #277 | 43701423186 | 132773183436 | 2026-11-15 09:53:39 | e9b695bb5d1037b97e40d386863743f809ef4abf | Added method-aware URL and form preparation (37 lines) |
| #278 | 43701436001 | 132773221560 | 2026-11-15 09:53:48 | e451cf3f36802e8b8374765f52a7b28f35d165e8 | Wired query/form preparation into SourceRequestFactory |
| #279 | 43701461603 | 132773298470 | 2026-11-15 09:54:07 | 668dee64b9a19ce93702b441f639713ff11f6d2e | Added GET query / POST form preparation tests (52 lines); not run |
| #280 | 43701494303 | 132773405489 | 2026-11-15 09:54:34 | 00c0a4d7cd00485d8a5fde46292f28f1d3740622 | Corrected upstream URL-safe backslash character set |
| #281 | 43701510804 | 132773456702 | 2026-11-15 09:54:47 | ae9f93aa29917fc8fdaab3a566e25e945412e95b | Added raw URL query encoding before URI resolution |
| #282 | 43701519313 | 132773483390 | 2026-11-15 09:54:53 | 0cc5cf50c45f618bb5b583b41fa5cdd321512368 | Removed premature prepared-URL validation from SourceRequestFactory |
| #283 | 43701547486 | 132773568305 | 2026-11-15 09:55:14 | b91b148adc7af923280f34ca893bc16af8e63e4e | Aligned encoded-query allowlist with Legado NetworkUtils |
| #284 | 43701555667 | 132773593665 | 2026-11-15 09:55:20 | 4fd14f60eaf4b4206427fd7b890a29e31e78c296 | Added raw Unicode query handling tests; not run |
| #285 | 43701668494 | 132773939656 | 2026-11-15 09:56:48 | 6619f2fcb4d3d7c496205c4b8344b721d88dfa2e | Documented static query/form request integration |
| #286 | 43701679667 | 132773975266 | 2026-11-15 09:56:57 | c6fa6f6b0e7ded518f80bb02bd9871365524dd45 | Updated build-status docs for static URL request preparation |
| #287 | 43702117964 | 132775302401 | 2026-11-15 10:02:25 | 94fcff31a55ca632f03677f20f6687902cc8b983 | Wired opt-in embedded URL templates into SourceHttpGateway |
| #288 | 43702121854 | 132775313902 | 2026-11-15 10:02:28 | 00e114ccc0f335d2d207672d6f5593fc19c4440c | Added bounded URL template gateway integration tests; not run |
| #289 | 43702128706 | 132775334912 | 2026-11-15 10:02:34 | 91ddda95d98ccc48d5e4085c7a9504e3edb77152 | Added bounded Rhino URL template evaluator adapter (22 lines) |
| #290 | 43702166804 | 132775448950 | 2026-11-15 10:03:01 | 545224c1547be84915bd236b466a19411e3f7a82 | Passed search keyword into opt-in URL template evaluation |
| #291 | 43702169834 | 132775457988 | 2026-11-15 10:03:03 | f9aba0017c9ac9d7ca618838b483a38c672c4e1f | Forwarded search keyword to SourceReadingEngine |
| #292 | 43702196149 | 132775537121 | 2026-11-15 10:03:22 | ee7947d42a970ca7fbab4cee99055381c219adf9 | Preserved upstream string conversion for primitive template results |
| #293 | 43702216706 | 132775601156 | 2026-11-15 10:03:37 | 5f96f11d3cd95fa38b444d37c29784718fd3cb8e | Updated build-status docs for bounded URL template gateway |
| #294 | 43702219630 | 132775610939 | 2026-11-15 10:03:39 | 241b69dc788505d904f835477107543fb4945f32 | Documented bounded AnalyzeUrl template integration gate |
| #295 | 43702839115 | 132777496794 | 2026-11-15 10:11:10 | 87e2c5fcaa19574a289237cdc7cf89842c2ced77 | Added Android source HTTP gateway factory (31 lines) |
| #296 | 43702849737 | 132777527655 | 2026-11-15 10:11:18 | 8d077573bca4a32a0bfbbd81ff93c16bfa67ad3a | Documented Android gateway composition entry point |
| #297 | 43702955825 | 132777847908 | 2026-11-15 10:12:36 | 14a96c5f795bc3577df2fe7a60e88444cb888625 | Added bounded BookSource search URL resolver (43 lines) |
| #298 | 43702965348 | 132777877034 | 2026-11-15 10:12:42 | b8e64fcd6a14a9e17618a865dc15b372dcad9bd1 | Added bounded source search URL resolution tests (54 lines); not run |
| #299 | 43702977187 | 132777912645 | 2026-11-15 10:12:51 | ec0b4a222eaa033bb3d7ad107b138a581e0f72c7 | Documented concrete bounded search URL resolver |

## Functional coverage and hard boundary

The implementation attempts in this range form these groups:
1. **Rhino/AnalyzeUrl embedded URL template** (#250–#263, #287–#294): primitive expression substitution, empty expression semantics, source-isolated Rhino evaluator, search keyword forwarding and bounded template gateway.
2. **Legado URL query/form compatibility** (#264–#286): query percent encoding, GET query parameters, POST form bodies, raw Unicode handling, allowlist and URL resolution.
3. **Android source gateway and source search URL** (#295–#299): Android HTTP gateway factory and bounded source search URL resolver.

**None of these changes was compiled or tested.** The SDK setup failure occurs before Gradle. Tests in #253, #255, #257, #261, #266–#269, #273, #279, #284 and #288 were not executed. No evidence proves URL template evaluation runs in Rhino, query/form requests match Legado NetworkUtils, or Android source search works.

## Reconciliation

- 50/50 workflows failure at Android SDK setup Step 4.
- Gradle, contract tests, compile, Debug APK, DEX, instrumentation and live-source steps skipped.
- No JUnit/APK/DEX/source artifacts.
- All code changes are historical implementation attempts; not accepted Runtime features.


## §1 CI #250 — Document pinned AnalyzeUrl JavaScript compatibility gate

**1. CI identity and snapshot**
- CI #250; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43699774743`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43699774743
- Exact HEAD SHA: `fc75b8f1acca892e88da48eb38aa5e35aefbe279`; created `2026-11-15T09:32:58Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID `132768147190`; completed/failure.

**2. Job / Step matrix**
- Steps 1–3 (Set up job, Check out source, Set up JDK 21): completed/success.
- Step 4 `Set up Android SDK`: completed/failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Log evidence: preinstalled sdkmanager revision 20.0 was rejected; command-line tools 16.0 were downloaded and SDK licenses accepted; the action then executed `sdkmanager tools`, emitted `Warning: Failed to find package 'tools'`, and exited 1. The fatal condition is the unavailable legacy `tools` SDK package, not an observed Gradle or project-code failure.

**3. Actual functional coverage**
- Commit `fc75b8f1...` adds only `docs/analyze-url-js-compatibility-gate.md` (43 lines).
- The document records the pinned AnalyzeUrl processing order (`analyzeJs`, embedded `{{...}}` replacement, then URL/options/query-or-form preparation), relevant upstream bindings/conversions, and why the current primitive-only Rhino sandbox is insufficient for full AnalyzeUrl semantics.
- It explicitly keeps script-bearing URL rules fail-closed and defines a safe future implementation sequence. This is a source-level design audit/documentation change only; it does not implement or enable AnalyzeUrl JS.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4 because `sdkmanager tools` could not find package `tools`.
- Gradle, contract tests, APK assembly and upload were skipped. No compile/test result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime URL-template execution, HTTP request, Cookie/Login, search/detail/TOC/content flow, or real-source request was run.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: SDK setup failure. Automated tests: not executed.
- Functional coverage: AnalyzeUrl compatibility requirements and fail-closed boundary documented only; runtime behavior unverified.
- Real-source coverage: none. Product acceptance: not accepted.

**7. Evidence and review**
- Run `43699774743`; Job `132768147190`; exact SHA `fc75b8f1acca892e88da48eb38aa5e35aefbe279`.
- Job step list and complete decoded job log retrieved; log failure lines include `sdkmanager tools`, `Failed to find package 'tools'`, and exit code 1.
- Workflow artifacts: none. Commit diff: one added documentation file, `docs/analyze-url-js-compatibility-gate.md`, 43 additions / 0 deletions.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/artifact cross-check complete.


## §2 CI #251 — Record AnalyzeUrl JavaScript compatibility audit

**1. CI identity and snapshot**
- CI #251; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43699778269`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43699778269
- Exact HEAD SHA: `305ca8f1d26811a57348dfced31f2f98e989c78d`; created `2026-11-15T09:33:00Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID `132768157637`; completed/failure.

**2. Job / Step matrix**
- Steps 1–3 (Set up job, Check out source, Set up JDK 21): completed/success.
- Step 4 `Set up Android SDK`: completed/failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Log evidence: preinstalled sdkmanager revision 20.0 was rejected; command-line tools 16.0 were downloaded; the action then executed `sdkmanager tools`, emitted `Warning: Failed to find package 'tools'`, and exited 1. No Gradle step ran.

**3. Actual functional coverage**
- Commit `305ca8f1...` modifies only `docs/build-status.md` (+6 lines).
- It records the source-level AnalyzeUrl compatibility gate: embedded JS runs before URL option parsing and query/form encoding; the sandbox lacks the full upstream binding set and exact encoding pipeline; script-bearing URL rules therefore remain fail-closed.
- This is status/documentation bookkeeping. It adds no executable code and does not verify runtime behavior.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4 because `sdkmanager tools` could not find package `tools`.
- Gradle, contract tests, APK assembly and upload were skipped. No compile/test result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime AnalyzeUrl or source URL JavaScript request was executed.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: SDK setup failure. Automated tests: not executed.
- Functional coverage: documentation records the fail-closed AnalyzeUrl boundary only; no runtime feature is accepted.
- Real-source coverage: none. Product acceptance: not accepted.

**7. Evidence and review**
- Run `43699778269`; Job `132768157637`; exact SHA `305ca8f1d26811a57348dfced31f2f98e989c78d`.
- Job step list and complete decoded job log retrieved; log failure lines include `sdkmanager tools`, `Failed to find package 'tools'`, and exit code 1.
- Workflow artifacts: none. Commit diff: one modified file, `docs/build-status.md`, 6 additions / 0 deletions.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/artifact cross-check complete.


## §3 CI #252 — Add isolated Legado embedded URL template evaluator

**1. CI identity and snapshot**
- CI #252; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43699924825`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43699924825
- Exact HEAD SHA: `8fc681e9593dcba81bee3b56dba69dcc16a1781d`; created `2026-11-15T09:34:49Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID `132768607709`; completed/failure.

**2. Job / Step matrix**
- Steps 1–3 (Set up job, Check out source, Set up JDK 21): completed/success.
- Step 4 `Set up Android SDK`: completed/failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Log evidence: preinstalled sdkmanager revision 20.0 was rejected; command-line tools 16.0 were downloaded; `sdkmanager tools` then emitted `Warning: Failed to find package 'tools'` and exited 1. Gradle did not start.

**3. Actual functional coverage**
- Commit `8fc681e9...` adds only `integration-contract/src/main/kotlin/app/badcat/engine/LegadoEmbeddedUrlTemplate.kt` (81 lines).
- The new contract API injects a `LegadoEmbeddedScriptEvaluator` and resolves the narrow `{{...}}` embedded expression form separately from URL parsing, page tokens, options, and HTTP. It describes null/string/Double/stringification conversion and empty-result behavior.
- Actual runtime coverage: none. No caller wiring, Android Rhino evaluator implementation, contract test, compile, or execution is evidenced by this CI. The added source must not be treated as a passed or enabled AnalyzeUrl feature.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4 because `sdkmanager tools` could not find package `tools`.
- Gradle, contract tests, APK assembly and upload were skipped. The new Kotlin source was not compiled by this run.

**5. Real-source E2E**
- None. No URL-template evaluation or source HTTP request was executed.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: SDK setup failure. Automated tests: not executed.
- Functional coverage: a narrow injected evaluator contract was added as source only; it is not validated, wired, or accepted.
- Real-source coverage: none. Product acceptance: not accepted.

**7. Evidence and review**
- Run `43699924825`; Job `132768607709`; exact SHA `8fc681e9593dcba81bee3b56dba69dcc16a1781d`.
- Job step list and complete decoded job log retrieved; log failure lines include `sdkmanager tools`, `Failed to find package 'tools'`, and exit code 1.
- Workflow artifacts: none. Commit diff: one added file, `integration-contract/src/main/kotlin/app/badcat/engine/LegadoEmbeddedUrlTemplate.kt`, 81 additions / 0 deletions.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/artifact cross-check complete.


## §4 CI #253 — Test embedded URL template compatibility

**1. CI identity and snapshot**
- CI #253; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43699927477`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43699927477
- Exact HEAD SHA: `c94e5abab1c8e2a8cf89411a112de05bf514355a`; created `2026-11-15T09:34:51Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID `132768616514`; completed/failure.

**2. Job / Step matrix**
- Steps 1–3 (Set up job, Check out source, Set up JDK 21): completed/success.
- Step 4 `Set up Android SDK`: completed/failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Log evidence: preinstalled sdkmanager revision 20.0 was rejected; command-line tools 16.0 were downloaded; `sdkmanager tools` emitted `Warning: Failed to find package 'tools'` and exited 1. Gradle did not start.

**3. Actual functional coverage**
- Commit `c94e5aba...` adds only `integration-contract/src/test/kotlin/app/badcat/engine/LegadoEmbeddedUrlTemplateTest.kt` (67 lines).
- Four test cases are authored: multiple embedded expressions in order; null and integral-Double conversion; unclosed marker retention; and script failure propagation without partial URL output.
- Actual execution: none. The CI stopped before Gradle, so none of the four tests ran and no production behavior was validated.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4 because `sdkmanager tools` could not find package `tools`.
- Gradle and the newly added contract tests, APK assembly and upload were skipped.

**5. Real-source E2E**
- None. Tests use injected evaluator fixtures; no real source or Android Runtime URL-template request was executed.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: SDK setup failure. Automated tests: authored but not executed.
- Functional coverage: four focused test cases exist in source, but none is a passing test result; the template evaluator remains unverified.
- Real-source coverage: none. Product acceptance: not accepted.

**7. Evidence and review**
- Run `43699927477`; Job `132768616514`; exact SHA `c94e5abab1c8e2a8cf89411a112de05bf514355a`.
- Job step list and complete decoded job log retrieved; log failure lines include `sdkmanager tools`, `Failed to find package 'tools'`, and exit code 1.
- Workflow artifacts: none. Commit diff: one added test file, `integration-contract/src/test/kotlin/app/badcat/engine/LegadoEmbeddedUrlTemplateTest.kt`, 67 additions / 0 deletions.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/artifact cross-check complete.


## §5 CI #254 — Align empty embedded expression handling with upstream

**1. CI identity and snapshot**
- CI #254; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43699965749`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43699965749
- Exact HEAD SHA: `391cba4b8b411e0d1c85e31e5d1c562ffe6218c7`; created `2026-11-15T09:35:16Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID `132768724986`; completed/failure.

**2. Job / Step matrix**
- Steps 1–3 (Set up job, Check out source, Set up JDK 21): completed/success.
- Step 4 `Set up Android SDK`: completed/failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Log evidence: preinstalled sdkmanager revision 20.0 was rejected; command-line tools 16.0 were downloaded; `sdkmanager tools` emitted `Warning: Failed to find package 'tools'` and exited 1. Gradle did not start.

**3. Actual functional coverage**
- Commit `391cba4b...` modifies only `integration-contract/src/main/kotlin/app/badcat/engine/LegadoEmbeddedUrlTemplate.kt` (19 additions / 29 deletions).
- It changes the embedded-expression builder to track the next copied position and omit empty replacement strings, simplifying the prior special-case handling; documentation now describes empty replacements as omitted.
- This is source-only behavior adjustment. No compile, test, or runtime execution occurred, so equivalence to pinned upstream remains unverified.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4 because `sdkmanager tools` could not find package `tools`.
- Gradle, contract tests, APK assembly and upload were skipped. The modified Kotlin source was not compiled by this run.

**5. Real-source E2E**
- None. No Android Runtime AnalyzeUrl execution or real-source request occurred.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: SDK setup failure. Automated tests: not executed.
- Functional coverage: embedded-expression empty-result logic changed in source only; no passing evidence and no accepted feature.
- Real-source coverage: none. Product acceptance: not accepted.

**7. Evidence and review**
- Run `43699965749`; Job `132768724986`; exact SHA `391cba4b8b411e0d1c85e31e5d1c562ffe6218c7`.
- Job step list and complete decoded job log retrieved; log failure lines include `sdkmanager tools`, `Failed to find package 'tools'`, and exit code 1.
- Workflow artifacts: none. Commit diff: one modified Kotlin file, 19 additions / 29 deletions.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/artifact cross-check complete.


## §6 CI #255 — Use existing coroutine core in template tests

**1. CI identity and snapshot**
- CI #255; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43699969391`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43699969391
- Exact HEAD SHA: `b7399cddfc16e956b9c63a10bf227c3835c39f24`; created `2026-11-15T09:35:18Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID `132768735884`; completed/failure.

**2. Job / Step matrix**
- Steps 1–3 (Set up job, Check out source, Set up JDK 21): completed/success.
- Step 4 `Set up Android SDK`: completed/failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Log evidence: preinstalled sdkmanager revision 20.0 was rejected; command-line tools 16.0 were downloaded; `sdkmanager tools` emitted `Warning: Failed to find package 'tools'` and exited 1. Gradle did not start.

**3. Actual functional coverage**
- Commit `b7399cdd...` modifies only `integration-contract/src/test/kotlin/app/badcat/engine/LegadoEmbeddedUrlTemplateTest.kt` (4 additions / 4 deletions).
- It replaces `kotlinx.coroutines.test.runTest` with `kotlinx.coroutines.runBlocking` in the four focused template tests, avoiding reliance on the coroutine-test API in this test source.
- This changes test harness setup only; it does not add production behavior. None of the tests executed in this CI.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4 because `sdkmanager tools` could not find package `tools`.
- Gradle, contract tests, APK assembly and upload were skipped. The modified tests were not compiled or executed.

**5. Real-source E2E**
- None. The tests use an injected evaluator fixture and no real source or Android Runtime request was run.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: SDK setup failure. Automated tests: not executed.
- Functional coverage: test harness switched to `runBlocking`; the tests remain authored but unexecuted.
- Real-source coverage: none. Product acceptance: not accepted.

**7. Evidence and review**
- Run `43699969391`; Job `132768735884`; exact SHA `b7399cddfc16e956b9c63a10bf227c3835c39f24`.
- Job step list and complete decoded job log retrieved; log failure lines include `sdkmanager tools`, `Failed to find package 'tools'`, and exit code 1.
- Workflow artifacts: none. Commit diff: one modified test file, 4 additions / 4 deletions.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/artifact cross-check complete.


## §7 CI #256 — Use explicit numeric conversion branch

**1. CI identity and snapshot**
- CI #256; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43699998837`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43699998837
- Exact HEAD SHA: `7031c0abcda44df680449ed44e5e1a0624fcdfc6`; created `2026-11-15T09:35:40Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID `132768825505`; completed/failure.

**2. Job / Step matrix**
- Steps 1–3 (Set up job, Check out source, Set up JDK 21): completed/success.
- Step 4 `Set up Android SDK`: completed/failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Log evidence: preinstalled sdkmanager revision 20.0 was rejected; command-line tools 16.0 were downloaded; `sdkmanager tools` emitted `Warning: Failed to find package 'tools'` and exited 1. Gradle did not start.

**3. Actual functional coverage**
- Commit `7031c0ab...` modifies only `integration-contract/src/main/kotlin/app/badcat/engine/LegadoEmbeddedUrlTemplate.kt` (4 additions / 2 deletions).
- It rewrites the integral-Double formatting branch from a guarded `when` branch to an explicit `is Double` branch with an integral/non-integral conditional.
- This is a source-level syntax/logic adjustment; no compiler or test result exists for this SHA.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4 because `sdkmanager tools` could not find package `tools`.
- Gradle, contract tests, APK assembly and upload were skipped. The modified Kotlin source was not compiled by this run.

**5. Real-source E2E**
- None. No Android Runtime URL-template evaluation or real-source request was executed.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: SDK setup failure. Automated tests: not executed.
- Functional coverage: explicit numeric formatting branch added in source only; compilation and behavior remain unverified.
- Real-source coverage: none. Product acceptance: not accepted.

**7. Evidence and review**
- Run `43699998837`; Job `132768825505`; exact SHA `7031c0abcda44df680449ed44e5e1a0624fcdfc6`.
- Job step list and complete decoded job log retrieved; log failure lines include `sdkmanager tools`, `Failed to find package 'tools'`, and exit code 1.
- Workflow artifacts: none. Commit diff: one modified Kotlin file, 4 additions / 2 deletions.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/artifact cross-check complete.


## §8 CI #257 — Correct empty template replacement expectation in tests

**1. CI identity and snapshot**
- CI #257; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43700001634`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700001634
- Exact HEAD SHA: `17ab69f7ebcf48ad099f4ecb6ac8e276ac3f293e`; created `2026-11-15T09:35:42Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID `132768834327`; completed/failure.

**2. Job / Step matrix**
- Steps 1–3 (`Set up job`, `Check out source`, `Set up JDK 21`): completed/success.
- Step 4 (`Set up Android SDK`): completed/failure.
- Steps 5–9 (`Install Android platform and build tools`, `Set up Gradle`, `Run contract unit tests`, `Assemble debug APK`, `Upload debug APK`): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Complete Job log shows `sdkmanager tools` emitted `Warning: Failed to find package 'tools'`; sdkmanager exited with code 1. Gradle did not start.

**3. Actual functional coverage**
- Commit `17ab69f7...` modifies only `integration-contract/src/test/kotlin/app/badcat/engine/LegadoEmbeddedUrlTemplateTest.kt` (1 addition / 1 deletion); no production file changed.
- In `convertsNullAndIntegralDoubleLikePinnedUpstream`, the null-expression case for template `a{{empty}}b` changes its expected result from the empty string to `b`. The test now asserts the helper's current empty-replacement behavior, where the prefix preceding an empty replacement is not appended and the trailing suffix remains.
- This is a test-expectation correction only. The test was not compiled or executed by this run; no new production behavior is validated.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4 because the legacy SDK package `tools` could not be found; sdkmanager exited 1.
- Gradle setup, contract tests, APK assembly and upload were skipped. The changed test was not compiled or executed.

**5. Real-source E2E**
- None. No Android Runtime URL-template evaluation or real-source request/business flow ran.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: Android SDK setup failure. Automated tests: skipped/not executed.
- Functional coverage: one test assertion was aligned with the helper's empty-replacement output; there is no passing test or runtime evidence.
- Real-source coverage: none. Product/Runtime acceptance: not accepted.

**7. Evidence and review**
- Run `43700001634`; Job `132768834327`; exact SHA `17ab69f7ebcf48ad099f4ecb6ac8e276ac3f293e`.
- Retrieved run metadata, complete Job step list, decoded Job log, and exact commit diff. Failure lines show `Failed to find package 'tools'` followed by sdkmanager exit code 1.
- Workflow artifacts: none. Commit diff: one modified test file, 1 addition / 1 deletion; no production source changes.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/commit diff/artifact cross-check complete.


## §9 CI #258 — Document isolated embedded URL template helper

**1. CI identity and snapshot**
- CI #258; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43700028556`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700028556
- Exact HEAD SHA: `4f5f3dcca8e0b76303bbd5c7207bc719eee8292a`; created `2026-11-15T09:36:02Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID `132768918955`; completed/failure.

**2. Job / Step matrix**
- Steps 1–3 (`Set up job`, `Check out source`, `Set up JDK 21`): completed/success.
- Step 4 (`Set up Android SDK`): completed/failure.
- Steps 5–9 (`Install Android platform and build tools`, `Set up Gradle`, `Run contract unit tests`, `Assemble debug APK`, `Upload debug APK`): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Complete Job log shows `sdkmanager tools` emitted `Warning: Failed to find package 'tools'`; sdkmanager exited with code 1. Gradle did not start.

**3. Actual functional coverage**
- Commit `4f5f3dcc...` adds only `docs/analyze-url-js-compatibility-gate.md` (15 lines); no source or test file changed.
- The added section documents the isolated `LegadoEmbeddedUrlTemplate` helper and injected evaluator, its sequential expression handling, failure propagation, primitive conversion, unmatched-marker behavior and regression-test intent.
- The same note explicitly states the helper is not wired into `LegadoUrlResolver`, `SearchUrlResolver` or the HTTP gateway, and query/form percent-encoding is not implemented. The tests are described as authored but unrun. This commit is documentation only and validates no executable behavior.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4 because the legacy SDK package `tools` could not be found; sdkmanager exited 1.
- Gradle setup, contract tests, APK assembly and upload were skipped. No code was compiled or tested.

**5. Real-source E2E**
- None. No Android Runtime AnalyzeUrl request, HTTP gateway call, or real-source search/detail/TOC/content flow ran.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: Android SDK setup failure. Automated tests: skipped/not executed.
- Functional coverage: the helper's bounded scope and integration gap were documented only; URL template behavior remains unverified and not wired into production orchestration.
- Real-source coverage: none. Product/Runtime acceptance: not accepted.

**7. Evidence and review**
- Run `43700028556`; Job `132768918955`; exact SHA `4f5f3dcca8e0b76303bbd5c7207bc719eee8292a`.
- Retrieved run metadata, complete Job step list, decoded Job log and exact commit diff. Failure lines show `Failed to find package 'tools'` followed by sdkmanager exit code 1.
- Workflow artifacts: none. Commit diff: one added documentation file, 15 lines; no source/test changes.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/commit diff/artifact cross-check complete.


## §10 CI #259 — Record isolated embedded URL template helper

**1. CI identity and snapshot**
- CI #259; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43700031246`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700031246
- Exact HEAD SHA: `a7ca5f999605b93e5296d979c28b54d20d71720b`; created `2026-11-15T09:36:04Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID `132768927613`; completed/failure.

**2. Job / Step matrix**
- Steps 1–3 (`Set up job`, `Check out source`, `Set up JDK 21`): completed/success.
- Step 4 (`Set up Android SDK`): completed/failure.
- Steps 5–9 (`Install Android platform and build tools`, `Set up Gradle`, `Run contract unit tests`, `Assemble debug APK`, `Upload debug APK`): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Complete Job log shows `sdkmanager tools` emitted `Warning: Failed to find package 'tools'`; sdkmanager exited with code 1. Gradle did not start.

**3. Actual functional coverage**
- Commit `a7ca5f99...` updates only `docs/build-status.md` (a documentation/status change; no production or test source changed).
- It records the isolated `LegadoEmbeddedUrlTemplate` / injected evaluator helper, its supported marker and conversion semantics, and that regression tests are authored but not executed.
- It explicitly keeps the helper disconnected from `LegadoUrlResolver` and search because upstream query/form encoding and already-encoded detection are not implemented; script-bearing URLs remain fail-closed. This is documentation only and does not establish executable behavior.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4 because the legacy SDK package `tools` could not be found; sdkmanager exited 1.
- Gradle setup, contract tests, APK assembly and upload were skipped. No source or test was compiled or executed.

**5. Real-source E2E**
- None. No Android Runtime URL-template evaluation, source URL resolution, HTTP request, or real-source business flow ran.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: Android SDK setup failure. Automated tests: skipped/not executed.
- Functional coverage: helper behavior and its non-integration boundary were documented; query/form encoding, resolver wiring and runtime execution remain unverified.
- Real-source coverage: none. Product/Runtime acceptance: not accepted.

**7. Evidence and review**
- Run `43700031246`; Job `132768927613`; exact SHA `a7ca5f999605b93e5296d979c28b54d20d71720b`.
- Retrieved run metadata, complete Job step list, decoded Job log and exact commit diff. Failure lines show `Failed to find package 'tools'` followed by sdkmanager exit code 1.
- Workflow artifacts: none. Commit diff: one documentation/status file changed; no production/test source changes.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/commit diff/artifact cross-check complete.


## §11 CI #260 — Preserve literal text around empty embedded results

**1. CI identity and snapshot**
- CI #260; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43700057836`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700057836
- Exact HEAD SHA: `5b1482e6d75dfa53e6b69685a661bbe09e57fcdd`; created `2026-11-15T09:36:25Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID `132769008457`; completed/failure.

**2. Job / Step matrix**
- Steps 1–3 (`Set up job`, `Check out source`, `Set up JDK 21`): completed/success.
- Step 4 (`Set up Android SDK`): completed/failure.
- Steps 5–9 (`Install Android platform and build tools`, `Set up Gradle`, `Run contract unit tests`, `Assemble debug APK`, `Upload debug APK`): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Complete Job log shows `sdkmanager tools` emitted `Warning: Failed to find package 'tools'`; sdkmanager exited with code 1. Gradle did not start.

**3. Actual functional coverage**
- Commit `5b1482e6...` modifies only `integration-contract/src/main/kotlin/app/badcat/engine/LegadoEmbeddedUrlTemplate.kt` (2 additions / 4 deletions).
- It removes the conditional that appended the literal prefix only when the replacement was non-empty. The helper now always appends the literal text before each expression and then appends the replacement, so an empty result removes only the expression itself while preserving surrounding literal prefix and suffix.
- Static cross-file check at this exact SHA: `LegadoEmbeddedUrlTemplateTest.kt` still expects `b` for input `a{{empty}}b`, while the revised implementation produces `ab`. This is a likely stale assertion requiring the next test correction; it is **not** an observed CI test failure because Gradle/tests never ran.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4 because the legacy SDK package `tools` could not be found; sdkmanager exited 1.
- Gradle setup, contract tests, APK assembly and upload were skipped. The production change was not compiled; the suspected assertion mismatch was not dynamically confirmed.

**5. Real-source E2E**
- None. No Android Runtime URL-template evaluation, HTTP request, or real-source business flow ran.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: Android SDK setup failure. Automated tests: skipped/not executed.
- Functional coverage: source code now preserves literal prefix/suffix around an empty embedded result, but compile/runtime behavior is unverified and a focused test expectation appears stale.
- Real-source coverage: none. Product/Runtime acceptance: not accepted.

**7. Evidence and review**
- Run `43700057836`; Job `132769008457`; exact SHA `5b1482e6d75dfa53e6b69685a661bbe09e57fcdd`.
- Retrieved run metadata, complete Job step list, decoded Job log, exact commit diff, and the test/source files at the run SHA. Failure lines show `Failed to find package 'tools'` followed by sdkmanager exit code 1.
- Workflow artifacts: none. Commit diff: one modified production Kotlin file, 2 additions / 4 deletions.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/commit diff/artifact and cross-file assertion review complete.


## §12 CI #261 — Assert upstream empty-result prefix retention

**1. CI identity and snapshot**
- CI #261; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43700059525`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700059525
- Exact HEAD SHA: `6074ffda9e732e72fc4375b033765be4f0bcae0d`; created `2026-11-15T09:36:26Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID `132769013339`; completed/failure.

**2. Job / Step matrix**
- Steps 1–3 (`Set up job`, `Check out source`, `Set up JDK 21`): completed/success.
- Step 4 (`Set up Android SDK`): completed/failure.
- Steps 5–9 (`Install Android platform and build tools`, `Set up Gradle`, `Run contract unit tests`, `Assemble debug APK`, `Upload debug APK`): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Complete Job log shows `sdkmanager tools` emitted `Warning: Failed to find package 'tools'`; sdkmanager exited with code 1. Gradle did not start.

**3. Actual functional coverage**
- Commit `6074ffda...` modifies only `integration-contract/src/test/kotlin/app/badcat/engine/LegadoEmbeddedUrlTemplateTest.kt` (1 addition / 1 deletion); no production file changed.
- It changes the null-expression expectation for template `a{{empty}}b` from `b` to `ab`, matching the #260 implementation that preserves the literal prefix and suffix when the replacement is empty.
- This repairs the static test/source mismatch identified at #260. The assertion remains unexecuted in this CI; it is not a passing test result.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4 because the legacy SDK package `tools` could not be found; sdkmanager exited 1.
- Gradle setup, contract tests, APK assembly and upload were skipped. The updated assertion was not compiled or executed.

**5. Real-source E2E**
- None. No Android Runtime URL-template evaluation or real-source request/business flow ran.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: Android SDK setup failure. Automated tests: skipped/not executed.
- Functional coverage: the test expectation now agrees statically with the empty-result prefix-retention implementation; dynamic confirmation is absent.
- Real-source coverage: none. Product/Runtime acceptance: not accepted.

**7. Evidence and review**
- Run `43700059525`; Job `132769013339`; exact SHA `6074ffda9e732e72fc4375b033765be4f0bcae0d`.
- Retrieved run metadata, complete Job step list, decoded Job log and exact commit diff. Failure lines show `Failed to find package 'tools'` followed by sdkmanager exit code 1.
- Workflow artifacts: none. Commit diff: one modified test file, 1 addition / 1 deletion; no production source changes.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/commit diff/artifact and preceding source/test mismatch cross-check complete.


## §13 CI #262 — Clarify upstream empty expression semantics

**1. CI identity and snapshot**
- CI #262; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43700070807`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700070807
- Exact HEAD SHA: `2e92e32b7ef81de5204369ad68355a3a20322708`; created `2026-11-15T09:36:34Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID `132769048428`; completed/failure.

**2. Job / Step matrix**
- Steps 1–3 (`Set up job`, `Check out source`, `Set up JDK 21`): completed/success.
- Step 4 (`Set up Android SDK`): completed/failure.
- Steps 5–9 (`Install Android platform and build tools`, `Set up Gradle`, `Run contract unit tests`, `Assemble debug APK`, `Upload debug APK`): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Complete Job log shows `sdkmanager tools` emitted `Warning: Failed to find package 'tools'`; sdkmanager exited with code 1. Gradle did not start.

**3. Actual functional coverage**
- Commit `2e92e32b...` modifies only `docs/analyze-url-js-compatibility-gate.md` (1 addition / 1 deletion); no source or test file changed.
- It clarifies that the documented `RuleAnalyzer.innerRule("{{", "}}")` empty-result behavior retains literal text surrounding an empty expression, aligning the documentation with the #260 implementation and #261 test expectation.
- This is documentation clarification only. It does not independently verify the pinned upstream behavior or execute the helper.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4 because the legacy SDK package `tools` could not be found; sdkmanager exited 1.
- Gradle setup, contract tests, APK assembly and upload were skipped. No source or test was compiled or executed.

**5. Real-source E2E**
- None. No Android Runtime AnalyzeUrl execution, HTTP request, or real-source business flow ran.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: Android SDK setup failure. Automated tests: skipped/not executed.
- Functional coverage: one compatibility note was clarified; no executable behavior or upstream equivalence is validated.
- Real-source coverage: none. Product/Runtime acceptance: not accepted.

**7. Evidence and review**
- Run `43700070807`; Job `132769048428`; exact SHA `2e92e32b7ef81de5204369ad68355a3a20322708`.
- Retrieved run metadata, complete Job step list, decoded Job log and exact commit diff. Failure lines show `Failed to find package 'tools'` followed by sdkmanager exit code 1.
- Workflow artifacts: none. Commit diff: one documentation file, 1 addition / 1 deletion; no source/test changes.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/commit diff/artifact cross-check complete.


## §14 CI #263 — Clarify empty-result semantics in build status

**1. CI identity and snapshot**
- CI #263; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43700072693`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700072693
- Exact HEAD SHA: `1febb77ba12192df983db3313a96bf1fee1e6bce`; created `2026-11-15T09:36:36Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID `132769054222`; completed/failure.

**2. Job / Step matrix**
- Steps 1–3 (`Set up job`, `Check out source`, `Set up JDK 21`): completed/success.
- Step 4 (`Set up Android SDK`): completed/failure.
- Steps 5–9 (`Install Android platform and build tools`, `Set up Gradle`, `Run contract unit tests`, `Assemble debug APK`, `Upload debug APK`): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Complete Job log shows `sdkmanager tools` emitted `Warning: Failed to find package 'tools'`; sdkmanager exited with code 1. Gradle did not start.

**3. Actual functional coverage**
- Commit `1febb77b...` modifies only `docs/build-status.md` (1 line changed); no production or test source changed.
- It updates the status description of `LegadoEmbeddedUrlTemplate` to say empty expression results preserve surrounding literal text, matching the #260 implementation and #261 assertion correction.
- This is documentation/status bookkeeping only. It does not test or validate the helper or pinned upstream equivalence.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4 because the legacy SDK package `tools` could not be found; sdkmanager exited 1.
- Gradle setup, contract tests, APK assembly and upload were skipped. No source or test was compiled or executed.

**5. Real-source E2E**
- None. No Android Runtime URL-template execution, HTTP request, or real-source business flow ran.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: Android SDK setup failure. Automated tests: skipped/not executed.
- Functional coverage: status text now describes prefix/suffix retention; no executable behavior or test result is established.
- Real-source coverage: none. Product/Runtime acceptance: not accepted.

**7. Evidence and review**
- Run `43700072693`; Job `132769054222`; exact SHA `1febb77ba12192df983db3313a96bf1fee1e6bce`.
- Retrieved run metadata, complete Job step list, decoded Job log and exact commit diff. Failure lines show `Failed to find package 'tools'` followed by sdkmanager exit code 1.
- Workflow artifacts: none. Commit diff: one modified documentation file, 1 addition / 1 deletion; no source/test changes.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/commit diff/artifact cross-check complete.


## §15 CI #264 — Add Legado query and form parameter encoder

**1. CI identity and snapshot**
- CI #264; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43700663682`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700663682
- Exact HEAD SHA: `697c4dff1f3445178017700f07e5eda31cc1ec2d`; created `2026-11-15T09:44:11Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID `132770860482`; completed/failure.

**2. Job / Step matrix**
- Steps 1–3 (`Set up job`, `Check out source`, `Set up JDK 21`): completed/success.
- Step 4 (`Set up Android SDK`): completed/failure.
- Steps 5–9 (`Install Android platform and build tools`, `Set up Gradle`, `Run contract unit tests`, `Assemble debug APK`, `Upload debug APK`): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Complete Job log shows `sdkmanager tools` emitted `Warning: Failed to find package 'tools'`; sdkmanager exited with code 1. Gradle did not start.

**3. Actual functional coverage**
- Commit `697c4dff...` adds one production source file: `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlParameterEncoder.kt` (138 lines).
- The new helper provides separate query and form encoding paths, configurable charset handling, preservation checks for already-encoded input, legacy JavaScript-style `escape(char)` conversion, and byte-wise percent encoding. It is deliberately separate from URL resolution and embedded JavaScript evaluation.
- No test file is added in this commit. The implementation was not compiled or executed by this CI; behavior and parity with pinned `AnalyzeUrl.kt` / `NetworkUtils.kt` remain unverified.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4 because the legacy SDK package `tools` could not be found; sdkmanager exited 1.
- Gradle setup, contract tests, APK assembly and upload were skipped. The new Kotlin source was not compiled and no encoder tests ran.

**5. Real-source E2E**
- None. No encoded query/form request was issued through the Android Runtime or against a real source.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: Android SDK setup failure. Automated tests: skipped/not executed.
- Functional coverage: a new isolated query/form encoder implementation was added, but compilation, tests, upstream differential behavior and integration are not established.
- Real-source coverage: none. Product/Runtime acceptance: not accepted.

**7. Evidence and review**
- Run `43700663682`; Job `132770860482`; exact SHA `697c4dff1f3445178017700f07e5eda31cc1ec2d`.
- Retrieved run metadata, complete Job step list, decoded Job log and exact commit diff. Failure lines show `Failed to find package 'tools'` followed by sdkmanager exit code 1.
- Workflow artifacts: none. Commit diff: one new production Kotlin file, 138 additions; no tests, APK or reports.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/commit diff/artifact cross-check complete.


## §16 CI #265 — Match Legado escape and query encoding semantics

**1. CI identity and snapshot**
- CI #265; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43700688357`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700688357
- Exact HEAD SHA: `738c22168f51b0a8ac07a618989aa5c801ff27b3`; created `2026-11-15T09:44:30Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID: `132770933458`; completed/failure.

**2. Job / Step actual execution matrix**
- Steps 1–3 (`Set up job`, `Check out source`, `Set up JDK 21`): completed/success.
- Step 4 (`Set up Android SDK`): completed/failure.
- Steps 5–9 (`Install Android platform and build tools`, `Set up Gradle`, `Run contract unit tests`, `Assemble debug APK`, `Upload debug APK`): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Full Job log shows command `sdkmanager tools`, warning `Failed to find package 'tools'`, then sdkmanager exit code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit `738c2216...` changes only `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlParameterEncoder.kt` (the preceding #264 commit introduced this file).
- The diff narrows the Kotlin query-safe character literal's backslash content from two backslash characters to one; changes `encodeQuery(..., "escape")` to delegate to the form/legacy-escape path; makes UTF-8 the fallback when charset resolution returns null; applies the already-encoded query preservation check even when charset is not explicitly resolved; and passes `charset.name()` to `URLEncoder.encode`.
- This is a production helper behavior adjustment only. This commit adds or modifies no test source; no compile, unit test, contract test, upstream differential test, or runtime execution occurred in this run.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4: `sdkmanager tools` could not find package `tools`; process exit code 1.
- Gradle setup, contract unit tests, APK assembly and artifact upload were skipped. No source compilation or test execution evidence exists for this SHA.
- Workflow artifacts: none.

**5. Real-source E2E**
- None. No query/form request was issued by the Android Runtime; no real book source, HTTP request, or search/detail/TOC/content flow was exercised.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: Android SDK setup failure. Automated tests: skipped/not executed.
- Functional coverage: encoder implementation was modified as described, but compilation, regression behavior and pinned-upstream parity remain unverified.
- Real-source coverage: none. Product/Runtime acceptance: not accepted.

**7. Evidence and review**
- Run `43700688357`; Job `132770933458`; exact SHA `738c22168f51b0a8ac07a618989aa5c801ff27b3`.
- Retrieved Run metadata, full Job step summary, decoded Job log, and exact commit diff. Failure log includes `Failed to find package 'tools'` and sdkmanager exit code 1.
- No workflow artifacts. Commit diff is limited to the encoder helper; no test file changes.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/commit diff/artifact cross-check complete.


## §17 CI #266 — Add Legado URL parameter encoder regression tests

**1. CI identity and snapshot**
- CI #266; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43700696173`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700696173
- Exact HEAD SHA: `82055152c8449f96a7298e2cae28bcee6120ad2e`; created `2026-11-15T09:44:36Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID: `132770958450`; completed/failure.

**2. Job / Step actual execution matrix**
- Steps 1–3 (`Set up job`, `Check out source`, `Set up JDK 21`): completed/success.
- Step 4 (`Set up Android SDK`): completed/failure.
- Steps 5–9 (`Install Android platform and build tools`, `Set up Gradle`, `Run contract unit tests`, `Assemble debug APK`, `Upload debug APK`): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Full Job log shows `sdkmanager tools`, warning `Failed to find package 'tools'`, then sdkmanager exit code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit `82055152...` adds only `integration-contract/src/test/kotlin/app/badcat/engine/LegadoUrlParameterEncoderTest.kt` (55 lines; 9 test methods; no production source change).
- The authored assertions cover: preservation of the query-safe character set and valid percent escapes; UTF-8 and requested-charset query encoding; form key/value encoding and first-equals splitting; implicit-charset preservation of valid escapes; explicit-charset re-encoding of percent escapes; legacy `escape` code-unit behavior for query and form; empty/repeated form segments; and rejection of invalid charsets.
- These are test cases present in the commit, not passing test evidence. Because the SDK setup failed before Gradle, none of the 9 tests ran; no compilation or assertion result is available.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4: `sdkmanager tools` could not find package `tools`; process exit code 1.
- Gradle setup, contract unit tests, APK assembly and artifact upload were skipped. No JUnit report or APK exists for this run; workflow artifacts list is empty.

**5. Real-source E2E**
- None. No encoded query/form request was sent through the Android Runtime or against a real book source. The added tests are isolated unit-level test definitions only.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: Android SDK setup failure. Automated tests: authored (9) but not executed.
- Functional coverage: regression assertions were added for query/form/escape behavior, but no pass/fail outcome or upstream differential parity is established.
- Real-source coverage: none. Product/Runtime acceptance: not accepted.

**7. Evidence and review**
- Run `43700696173`; Job `132770958450`; exact SHA `82055152c8449f96a7298e2cae28bcee6120ad2e`.
- Retrieved Run metadata, full Job step summary, decoded Job log and exact commit diff. Failure log includes `Failed to find package 'tools'` and sdkmanager exit code 1.
- No workflow artifacts. Commit diff adds one 55-line test file with 9 methods; no production source changes.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/commit diff/artifact cross-check complete.


## §18 CI #267 — Correct URL encoder test vectors to upstream semantics

**1. CI identity and snapshot**
- CI #267; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43700716214`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700716214
- Exact HEAD SHA: `fc52f144866cf444fd8b9571de130d3721d298d2`; created `2026-11-15T09:44:51Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID: `132771019393`; completed/failure.

**2. Job / Step actual execution matrix**
- Steps 1–3 (`Set up job`, `Check out source`, `Set up JDK 21`): completed/success.
- Step 4 (`Set up Android SDK`): completed/failure.
- Steps 5–9 (`Install Android platform and build tools`, `Set up Gradle`, `Run contract unit tests`, `Assemble debug APK`, `Upload debug APK`): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Full Job log shows `sdkmanager tools`, warning `Failed to find package 'tools'`, then sdkmanager exit code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit `fc52f144...` changes only `integration-contract/src/test/kotlin/app/badcat/engine/LegadoUrlParameterEncoderTest.kt` (3 assertion expectations; no production source change).
- It revises the query-safe character-vector expectation, changes the query vector for `q=中文 x%x` to expect UTF-8 percent encoding for Chinese/space while leaving the literal percent sequence as `%x`, and changes the form vector to expect segment-wise encoding (`q=a+b`) while preserving already-safe `c=d` and the remaining fields.
- The full test file still contains 9 test methods. These assertions are authored expectations only; the CI did not execute any of them.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4: `sdkmanager tools` could not find package `tools`; process exit code 1.
- Gradle setup, contract unit tests, APK assembly and artifact upload were skipped. No JUnit report or APK exists for this run; artifact list is empty.

**5. Real-source E2E**
- None. No Android Runtime query/form request or real book-source HTTP flow was executed.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: Android SDK setup failure. Automated tests: test expectations adjusted (9 methods total), but none executed.
- Functional coverage: the test vectors were aligned to the intended query/form encoder behavior at source level; no passing test result, compilation, or pinned-upstream differential proof is established.
- Real-source coverage: none. Product/Runtime acceptance: not accepted.

**7. Evidence and review**
- Run `43700716214`; Job `132771019393`; exact SHA `fc52f144866cf444fd8b9571de130d3721d298d2`.
- Retrieved Run metadata, full Job step summary, decoded Job log, exact commit diff and full test file. Failure log includes `Failed to find package 'tools'` and sdkmanager exit code 1.
- No workflow artifacts. Commit diff changes only 3 assertions in the encoder test file; no production source changes.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/commit diff/test source/artifact cross-check complete.


## §19 CI #268 — Align query and form test cases with upstream encoding behavior

**1. CI identity and snapshot**
- CI #268; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43700804257`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700804257
- Exact HEAD SHA: `6368d9983098d3d411ea9ff8256dcb4f23bdb1f8`; created `2026-11-15T09:45:53Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID: `132771283493`; completed/failure.

**2. Job / Step actual execution matrix**
- Steps 1–3 (`Set up job`, `Check out source`, `Set up JDK 21`): completed/success.
- Step 4 (`Set up Android SDK`): completed/failure.
- Steps 5–9 (`Install Android platform and build tools`, `Set up Gradle`, `Run contract unit tests`, `Assemble debug APK`, `Upload debug APK`): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Full Job log shows `sdkmanager tools`, warning `Failed to find package 'tools'`, then sdkmanager exit code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit `6368d998...` has the same Git tree SHA as its parent `fc52f144...` (`5eff48d1707e76965e9591100cea8155f8be7584`); GitHub commit metadata reports 0 additions / 0 deletions and no changed files.
- The encoder test file blob is identical at parent and current SHA (`145c961294f85daeba6067eaf1ea41b23aaf0ea5`). Despite the commit message, this commit introduces no source or test content change. The 9 test methods remain present from #266/#267 but are not newly changed here.
- Therefore the actual code/test functional coverage contributed by this commit is **none**. No test was executed in this CI.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4: `sdkmanager tools` could not find package `tools`; process exit code 1.
- Gradle setup, contract unit tests, APK assembly and artifact upload were skipped. No JUnit report or APK exists; artifact list is empty.

**5. Real-source E2E**
- None. No Android Runtime request or real book-source flow was executed.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: Android SDK setup failure. Automated tests: skipped/not executed.
- Functional coverage: none from this commit (empty tree delta). Existing encoder tests remain unexecuted.
- Real-source coverage: none. Product/Runtime acceptance: not accepted.

**7. Evidence and review**
- Run `43700804257`; Job `132771283493`; exact SHA `6368d9983098d3d411ea9ff8256dcb4f23bdb1f8`.
- Retrieved Run metadata, complete Job step summary, decoded Job log, commit metadata, parent tree comparison and test-file blob identity.
- No workflow artifacts. GitHub reports zero changed files; current and parent tree SHA and test-file blob SHA match exactly.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/tree/diff/test-blob/artifact cross-check complete.


## §20 CI #269 — Repair Legado URL encoder regression vectors

**1. CI identity and snapshot**
- CI #269; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43700817969`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700817969
- Exact HEAD SHA: `5bdc90c3ace28bfb252a5c938c59a3301832e504`; created `2026-11-15T09:46:04Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID: `132771325790`; completed/failure.

**2. Job / Step actual execution matrix**
- Steps 1–3 (`Set up job`, `Check out source`, `Set up JDK 21`): completed/success.
- Step 4 (`Set up Android SDK`): completed/failure.
- Steps 5–9 (`Install Android platform and build tools`, `Set up Gradle`, `Run contract unit tests`, `Assemble debug APK`, `Upload debug APK`): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Full Job log shows `sdkmanager tools`, warning `Failed to find package 'tools'`, then sdkmanager exit code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit `5bdc90c3...` changes only `integration-contract/src/test/kotlin/app/badcat/engine/LegadoUrlParameterEncoderTest.kt` (3 assertion/input-vector edits and removal of a blank line; no production source change).
- It simplifies the query-safe input vector to a Kotlin-safe interpolation for literal `$` and removes characters not intended in the expected vector; updates the UTF-8 query vector to expect the Chinese character plus space encoded while the literal suffix `x%x` remains; and changes the form vector to `q=a=b c`, expecting `q=a%3Db+c` to verify that only the first equals sign separates key from value and the second equals is encoded within the value.
- The full test file contains 9 test methods. These are revised assertions only; this CI did not execute the tests.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4: `sdkmanager tools` could not find package `tools`; process exit code 1.
- Gradle setup, contract unit tests, APK assembly and artifact upload were skipped. No JUnit report or APK exists; workflow artifact list is empty.

**5. Real-source E2E**
- None. No Android Runtime query/form request or real book-source HTTP flow was executed.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: Android SDK setup failure. Automated tests: test source revised (9 methods total), but none executed.
- Functional coverage: test vectors now explicitly exercise literal dollar/safe characters and form values containing a second equals sign; no passing result, compilation, or upstream differential proof is established.
- Real-source coverage: none. Product/Runtime acceptance: not accepted.

**7. Evidence and review**
- Run `43700817969`; Job `132771325790`; exact SHA `5bdc90c3ace28bfb252a5c938c59a3301832e504`.
- Retrieved Run metadata, full Job step summary, decoded Job log, exact commit diff and full test file. Failure log includes `Failed to find package 'tools'` and sdkmanager exit code 1.
- No workflow artifacts. Commit diff changes only the encoder test file; no production source changes.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/commit diff/test source/artifact cross-check complete.


## §21 CI #270 — Document isolated Legado URL parameter encoding gate

**1. CI identity and snapshot**
- CI #270; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: `43700830038`; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700830038
- Exact HEAD SHA: `c2bc7dfc81ecb9ce1353a99eed163e1f01731d6c`; created `2026-11-15T09:46:13Z`; workflow completed/failure.
- Job `assemble-debug`; Job ID: `132771364554`; completed/failure.

**2. Job / Step actual execution matrix**
- Steps 1–3 (`Set up job`, `Check out source`, `Set up JDK 21`): completed/success.
- Step 4 (`Set up Android SDK`): completed/failure.
- Steps 5–9 (`Install Android platform and build tools`, `Set up Gradle`, `Run contract unit tests`, `Assemble debug APK`, `Upload debug APK`): completed/skipped.
- Steps 17–19 (post JDK, post checkout, complete job): completed/success.
- Full Job log shows `sdkmanager tools`, warning `Failed to find package 'tools'`, then sdkmanager exit code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit `c2bc7dfc...` changes only `docs/...` documentation (diff updates the isolated AnalyzeUrl compatibility gate and its next-step sequence); no production or test source is changed.
- The document now states that the isolated `LegadoUrlParameterEncoder` separately ports pinned query/form encoding behavior and lists nine regression test cases authored in the preceding commit. It explicitly says the tests have not been run and that the helper is not yet integrated into the static URL preparation pipeline.
- This CI therefore validates no URL encoder, template evaluator, orchestration, or application behavior. The documentation itself was not built or tested.

**4. Failure, skipped, and unexecuted work**
- Android SDK setup failed at Step 4: `sdkmanager tools` could not find package `tools`; process exit code 1.
- Gradle setup, contract unit tests, APK assembly and artifact upload were skipped. No JUnit report, APK or workflow artifact exists.

**5. Real-source E2E**
- None. No Android Runtime URL preparation or real book-source HTTP request was executed. Script-bearing source URLs remain documented as fail-closed / not integrated.

**6. Layered conclusion**
- Workflow: failure. Job: failure. Step: Android SDK setup failure. Automated tests: not executed.
- Functional coverage: documentation-only change; no production code, no test execution, and no runtime integration evidence.
- Real-source coverage: none. Product/Runtime acceptance: not accepted.

**7. Evidence and review**
- Run `43700830038`; Job `132771364554`; exact SHA `c2bc7dfc81ecb9ce1353a99eed163e1f01731d6c`.
- Retrieved Run metadata, complete Job step list, decoded Job log, exact commit diff and artifact listing. Failure evidence: `Failed to find package 'tools'`, sdkmanager exit code 1.
- No workflow artifacts. Commit diff is documentation-only; no source/test file modifications.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/commit diff/artifact cross-check complete.


## §22 CI #271 — Record Legado URL parameter encoder implementation

**1. CI identity and snapshot**
- CI #271; attempt 1; workflow Android debug build; event push; historical branch main.
- Run ID: 43700837403; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700837403
- Exact HEAD SHA: 5e5a6c18d96975dc75fba6a9b6dd57c1ef6a4144; created 2026-11-15T09:46:19Z; completed/failure.
- Workflow ID: 418958540; Job assemble-debug; Job ID: 132771387671; completed/failure.

**2. Job / Step actual execution matrix**
- Step 1 Set up job: success.
- Step 2 Check out source: success.
- Step 3 Set up JDK 21: success.
- Step 4 Set up Android SDK: failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): skipped.
- Steps 17–19 (Post Set up JDK 21, Post Check out source, Complete job): success.
- Decoded Job log confirms the action accepted SDK licenses, invoked `sdkmanager tools`, emitted `Warning: Failed to find package 'tools'`, and exited with code 1. No Gradle step started.

**3. Actual functional coverage from this commit**
- Commit 5e5a6c18... modifies only `docs/build-status.md` (+7 lines, 0 deletions). It records the isolated LegadoUrlParameterEncoder implementation, its nine authored regression cases and the fact that the encoder remains separate from URL-template orchestration.
- There is no production source or test source change in this commit. The commit message says “implementation”, but the actual diff is documentation-only; the encoder behavior itself was not changed or exercised by this CI.
- The documentation says nine regression tests exist from earlier commits. Their presence is not execution evidence for this run.

**4. Failure, skipped, and unexecuted work**
- Direct failure point: Android SDK setup Step 4; sdkmanager cannot resolve package `tools`; process exit code 1.
- Root-cause classification: Android SDK/toolchain setup/package-resolution failure. The log proves the requested package was unavailable; it does not establish an application-code defect.
- Gradle setup, contract unit tests, APK assembly and artifact upload were skipped. No JUnit report, compile result, APK, DEX or instrumentation result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime request, query/form preparation, URL-template execution, or real book-source search/detail/TOC/content request was issued.

**6. Layered conclusion**
- Workflow: failure.
- Job: failure.
- Step: Android SDK setup failure.
- Automated tests: skipped / not executed.
- Functional coverage: documentation-only; no URL encoder or runtime behavior verified.
- Real-source coverage: none.
- Product / Runtime acceptance: not accepted.

**7. Evidence and review**
- Run 43700837403; Job 132771387671; exact SHA 5e5a6c18d96975dc75fba6a9b6dd57c1ef6a4144.
- Retrieved Run metadata, Job list, all Job steps, decoded full Job log, commit metadata/diff and artifact list.
- Artifact list is empty. Commit diff contains only `docs/build-status.md` (+7/-0).
- Audit date: 2026-11-30; review status: Run/Job/Step/log/commit-diff/artifact cross-check complete.


## §23 CI #272 — Fix character-set construction in URL encoder

**1. CI identity and snapshot**
- CI #272; attempt 1; workflow Android debug build; event push; historical branch main.
- Run ID: 43700878245; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700878245
- Exact HEAD SHA: 5034aa370b9662dcf98b0e5c48df75e4a1299e50; created 2026-11-15T09:46:50Z; completed/failure.
- Workflow ID: 418958540; Job assemble-debug; Job ID: 132771517706; completed/failure.

**2. Job / Step actual execution matrix**
- Step 1 Set up job: success.
- Step 2 Check out source: success.
- Step 3 Set up JDK 21: success.
- Step 4 Set up Android SDK: failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): skipped.
- Steps 17–19 (Post Set up JDK 21, Post Check out source, Complete job): success.
- Decoded Job log confirms `sdkmanager tools` emitted `Warning: Failed to find package 'tools'` and exited with code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit 5034aa37... changes only `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlParameterEncoder.kt`. The parent blob was `fa9a20048119eba54d60f74bb77d52bdb8c8fd37`; the new blob is `e13a98dd47a37ad50dda4e682781554b2ec4d180`.
- Intended change: construct query-safe, already-encoded-safe and form-safe character sets by iterating each character with `forEach(::add)` instead of the previous `addAll(String)` calls.
- **Static source defect found:** line 21 in the exact committed blob is `"!addAll("!$&()*+,-./:;=?@[\\\\]^_\u0060{|}~")()*+,-./:;=?@[\\\\]^_\u0060{|}~".forEach(::add)`. The nested quote placement leaves an unterminated/fragmented Kotlin expression and is a clear source-level syntax/compile risk. The raw.githubusercontent.com copy matches the Git blob exactly; this is not a display-only formatting artifact.
- The parent line 21 was the valid `addAll("!$&()*+,-./:;=?@[\\\\]^_\u0060{|}~")`. The commit therefore introduces the malformed line while changing the construction style.
- The test file is unchanged in this commit (blob `483fd2feb4d7f2766d76977309436f6a21a8fba3`); the nine previously authored encoder tests are not executed by this run.
- This static source finding is **not** the CI's observed failure cause: the workflow stopped earlier during Android SDK setup and never invoked Kotlin compilation.

**4. Failure, skipped, and unexecuted work**
- Direct failure point: Android SDK setup Step 4; sdkmanager cannot resolve package `tools`; process exit code 1.
- Root-cause classification for the CI: Android SDK/toolchain setup/package-resolution failure, not an observed application-code failure.
- Gradle setup, Kotlin compilation, contract tests, APK assembly and upload were skipped. No JUnit report, compile diagnostic, APK, DEX or instrumentation result exists for this SHA.
- Separately, static inspection identifies the malformed line 21 as a likely compile blocker that requires a later code fix and an actual compile/test run to confirm.

**5. Real-source E2E**
- None. No Android Runtime query/form encoding or real book-source request was executed.

**6. Layered conclusion**
- Workflow: failure.
- Job: failure.
- Step: Android SDK setup failure.
- Automated tests: skipped / not executed.
- Functional coverage: source file changed, but the changed encoder was neither compiled nor tested; static line 21 is malformed.
- Real-source coverage: none.
- Product / Runtime acceptance: not accepted.

**7. Evidence and review**
- Run 43700878245; Job 132771517706; exact SHA 5034aa370b9662dcf98b0e5c48df75e4a1299e50.
- Retrieved Run metadata, Job list, all Job steps, decoded full Job log, commit metadata/diff, exact source file, parent source file, test file and artifact list.
- Artifact list is empty. Commit diff changes only LegadoUrlParameterEncoder.kt; test source is unchanged.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/source-blob/raw-source/test/artifact cross-check complete.


## §24 CI #273 — Correct UTF-8 query encoding expectation

**1. CI identity and snapshot**
- CI #273; attempt 1; workflow Android debug build; event push; historical branch main.
- Run ID: 43700927535; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700927535
- Exact HEAD SHA: baa580bec1ec4ecf211ea0beccd14fc111317feb; created 2026-11-15T09:47:27Z; completed/failure.
- Workflow ID: 418958540; Job assemble-debug; Job ID: 132771671838; completed/failure.

**2. Job / Step actual execution matrix**
- Step 1 Set up job: success.
- Step 2 Check out source: success.
- Step 3 Set up JDK 21: success.
- Step 4 Set up Android SDK: failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): skipped.
- Steps 17–19 (Post Set up JDK 21, Post Check out source, Complete job): success.
- Decoded Job log confirms `sdkmanager tools` emitted `Warning: Failed to find package 'tools'` and exited with code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit baa580be... changes only `integration-contract/src/test/kotlin/app/badcat/engine/LegadoUrlParameterEncoderTest.kt` (one expected-value edit).
- The test now expects the UTF-8 encoding of both Chinese characters in `中文`: `%E4%B8%AD%E6%96%87`, followed by the encoded space `%20`; the literal suffix `x%x` remains as authored. The previous expectation encoded only the first Chinese character.
- This is a test expectation correction only. It adds no production behavior and this CI did not execute the test.
- The exact encoder source blob remains `e13a98dd47a37ad50dda4e682781554b2ec4d180`; its malformed line 21 from #272 is still present at this SHA. This static issue is not the observed CI failure cause because compilation never started.

**4. Failure, skipped, and unexecuted work**
- Direct failure point: Android SDK setup Step 4; sdkmanager cannot resolve package `tools`; process exit code 1.
- Root-cause classification for the CI: Android SDK/toolchain setup/package-resolution failure, not an observed application-code failure.
- Gradle setup, Kotlin compilation, contract tests, APK assembly and upload were skipped. No JUnit report, compile diagnostic, APK, DEX or instrumentation result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime query/form encoding or real book-source request was executed.

**6. Layered conclusion**
- Workflow: failure.
- Job: failure.
- Step: Android SDK setup failure.
- Automated tests: skipped / not executed.
- Functional coverage: one test expectation was corrected; it was not compiled or executed, and the implementation remains unverified with a static syntax defect still visible.
- Real-source coverage: none.
- Product / Runtime acceptance: not accepted.

**7. Evidence and review**
- Run 43700927535; Job 132771671838; exact SHA baa580bec1ec4ecf211ea0beccd14fc111317feb.
- Retrieved Run metadata, Job list, all Job steps, decoded full Job log, commit metadata/diff, exact test file, encoder source and artifact list.
- Artifact list is empty. Commit diff changes only the encoder test file (one assertion expectation); encoder source is unchanged from #272.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/test/source/artifact cross-check complete.


## §25 CI #274 — Record isolated Kotlin encoder smoke verification

**1. CI identity and snapshot**
- CI #274; attempt 1; workflow Android debug build; event push; historical branch main.
- Run ID: 43700949309; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43700949309
- Exact HEAD SHA: 884b7c75ea07acfe742ac78ab85470bd98548555; created 2026-11-15T09:47:44Z; completed/failure.
- Workflow ID: 418958540; Job assemble-debug; Job ID: 132771738350; completed/failure.

**2. Job / Step actual execution matrix**
- Step 1 Set up job: success.
- Step 2 Check out source: success.
- Step 3 Set up JDK 21: success.
- Step 4 Set up Android SDK: failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): skipped.
- Steps 17–19 (Post Set up JDK 21, Post Check out source, Complete job): success.
- Decoded Job log confirms `sdkmanager tools` emitted `Warning: Failed to find package 'tools'` and exited with code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit 884b7c75... modifies only `docs/build-status.md` (one line replaced; +1/-1).
- The document adds a claim that a standalone `kotlinc` smoke harness passed UTF-8/GBK query encoding, form splitting, existing/malformed percent escapes, escape mode, empty segments and the query-safe set. It explicitly says this was not the repository Kotlin test suite or Android/Gradle build.
- This CI did not execute that standalone harness: the only job failed during Android SDK setup before Gradle. The commit contains no harness source, command transcript, exact input/output report, log or artifact. Therefore the local smoke claim is recorded as documentation context but is **not independently verifiable from this run** and is not counted as test evidence.
- The checked-in encoder source at this exact SHA remains blob `e13a98dd47a37ad50dda4e682781554b2ec4d180`, including the malformed line 21 identified in #272. The test source remains blob `c3a49a780350efa8f5218f6d18ff28109732b7df`. The commit changes neither file.
- Since the document does not bind the claimed local-copy smoke harness to the exact checked-in source blob, it cannot establish that the malformed checked-in file was compiled.

**4. Failure, skipped, and unexecuted work**
- Direct failure point: Android SDK setup Step 4; sdkmanager cannot resolve package `tools`; process exit code 1.
- Root-cause classification for the CI: Android SDK/toolchain setup/package-resolution failure, not an observed application-code failure.
- Gradle setup, Kotlin compilation, contract tests, APK assembly and upload were skipped. No JUnit report, compile diagnostic, APK, DEX or instrumentation result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime query/form encoding or real book-source request was executed.

**6. Layered conclusion**
- Workflow: failure.
- Job: failure.
- Step: Android SDK setup failure.
- Automated tests: skipped / not executed.
- Functional coverage: documentation-only. A local smoke test is claimed in prose but lacks reproducible evidence and is not part of this workflow.
- Static source status: the checked-in encoder still contains the malformed line 21 from #272; no compile confirmation.
- Real-source coverage: none.
- Product / Runtime acceptance: not accepted.

**7. Evidence and review**
- Run 43700949309; Job 132771738350; exact SHA 884b7c75ea07acfe742ac78ab85470bd98548555.
- Retrieved Run metadata, Job list, all Job steps, decoded full Job log, commit metadata/diff, exact build-status document, encoder source, test source and artifact list.
- Artifact list is empty. Commit diff changes only docs/build-status.md; encoder and test blobs are unchanged.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/document/source/test/artifact cross-check complete.


## §26 CI #275 — Repair Legado URL encoder character sets and upstream branching

**1. CI identity and snapshot**
- CI #275; attempt 1; workflow Android debug build; event push; historical branch main.
- Run ID: 43701332945; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43701332945
- Exact HEAD SHA: d012fb2384647c5ab6246345b234508d3a33196b; created 2026-11-15T09:52:30Z; completed/failure.
- Workflow ID: 418958540; Job assemble-debug; Job ID: 132772907006; completed/failure.

**2. Job / Step actual execution matrix**
- Step 1 Set up job: success.
- Step 2 Check out source: success.
- Step 3 Set up JDK 21: success.
- Step 4 Set up Android SDK: failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): skipped.
- Steps 17–19 (Post Set up JDK 21, Post Check out source, Complete job): success.
- Decoded Job log confirms `sdkmanager tools` emitted `Warning: Failed to find package 'tools'` and exited with code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit d012fb23... changes only `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlParameterEncoder.kt`.
- It fixes the malformed character-set literal introduced by #272 by escaping the dollar sign as `${'$'}`, and consolidates form-field processing into encodeFields.
- Exact source blob: `e5a2c762a469a3f651cc7a02c0984ff900bd2b6d`. The earlier #272 syntax defect is no longer present in this version.
- **Static semantic mismatch against pinned upstream:** upstream AnalyzeUrl.kt blob `d898c88dfd844d73f06d9396d0b46f39939f7e6c`, lines 333–345, takes the query branch through `queryEncoder.encode(params, charset)`; its RFC3986 encoder is defined at lines 816–821. NetworkUtils.kt blob `517f63c18998be2f57087486069df9f67281d642`, lines 93–122, is only the already-encoded query check. The host implementation's encodeQuery at lines 26–30 instead routes every non-already-encoded query into encodeFields; encodeFields splits on '&' and '=', then encodePart uses Java URLEncoder at line 70.
- This changes query behavior: Java URLEncoder encodes spaces as '+', while the pinned RFC3986 query encoder uses '%20'; it also treats query components as form fields rather than encoding the full query with the pinned query-safe set. The declared querySafe set is no longer used by encodeQuery.
- The unchanged test blob `c3a49a780350efa8f5218f6d18ff28109732b7df` still expects `q=%E4%B8%AD%E6%96%87%20x%x` for the UTF-8 query case. Based on the source path above, that expectation is likely incompatible with the current URLEncoder '+' path. This is a **static predicted mismatch**, not an observed test failure; this CI did not run the test.
- This commit fixes the obvious #272 syntax defect but does not establish correct query parity.

**4. Failure, skipped, and unexecuted work**
- Direct failure point: Android SDK setup Step 4; sdkmanager cannot resolve package `tools`; process exit code 1.
- Root-cause classification for the CI: Android SDK/toolchain setup/package-resolution failure, not an observed application-code failure.
- Gradle setup, Kotlin compilation, contract tests, APK assembly and upload were skipped. No JUnit report, compile diagnostic, APK, DEX or instrumentation result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime query/form encoding or real book-source request was executed.

**6. Layered conclusion**
- Workflow: failure.
- Job: failure.
- Step: Android SDK setup failure.
- Automated tests: skipped / not executed.
- Functional coverage: encoder source was changed and the #272 syntax defect was corrected; static comparison identifies a likely query-encoding semantic mismatch against pinned Legado.
- Real-source coverage: none.
- Product / Runtime acceptance: not accepted.

**7. Evidence and review**
- Run 43701332945; Job 132772907006; exact SHA d012fb2384647c5ab6246345b234508d3a33196b.
- Retrieved Run metadata, Job list, all Job steps, decoded full Job log, commit metadata/diff, exact encoder source, unchanged test source and pinned upstream AnalyzeUrl/NetworkUtils sources.
- Artifact list is empty. Commit diff changes only LegadoUrlParameterEncoder.kt; test source is unchanged.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/source/test/upstream-contract/artifact cross-check complete.


## §27 CI #276 — Match Legado query PercentCodec path

**1. CI identity and snapshot**
- CI #276; attempt 1; workflow Android debug build; event push; historical branch main.
- Run ID: 43701357553; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43701357553
- Exact HEAD SHA: 53ac1083d87f267ede0d4b6c7243210f2d112190; created 2026-11-15T09:52:49Z; completed/failure.
- Workflow ID: 418958540; Job assemble-debug; Job ID: 132772980371; completed/failure.

**2. Job / Step actual execution matrix**
- Step 1 Set up job: success.
- Step 2 Check out source: success.
- Step 3 Set up JDK 21: success.
- Step 4 Set up Android SDK: failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): skipped.
- Steps 17–19 (Post Set up JDK 21, Post Check out source, Complete job): success.
- Decoded Job log confirms `sdkmanager tools` emitted `Warning: Failed to find package 'tools'` and exited with code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit 53ac1083... changes only `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlParameterEncoder.kt`; new blob `977743557b2167cd0d0dda70c8c94153e7d114fc`.
- It restores a dedicated query path: when a charset exists, already-encoded queries are checked first; otherwise the full query string is percent-encoded using the RFC3986 query-safe set. Escape mode continues through the form-field splitter with the legacy escape encoder. Form requests remain on their separate segment-wise path.
- Static comparison against pinned upstream supports this correction: AnalyzeUrl.kt `d898c88dfd844d73f06d9396d0b46f39939f7e6c` lines 333–345 uses NetworkUtils.encodedQuery then queryEncoder.encode; its queryEncoder is defined at lines 816–821. NetworkUtils.kt `517f63c18998be2f57087486069df9f67281d642` lines 59–73 defines the encoded-query safe set and lines 99–122 validates existing percent escapes. The host implementation now has the same high-level branch split and uses percentEncode for unencoded query text.
- The #275 semantic mismatch is therefore corrected at source level: query encoding no longer routes ordinary UTF-8 query text through form-style URLEncoder, so spaces follow the RFC3986 percent-encoding path rather than becoming '+'.
- The test file is unchanged at blob `c3a49a780350efa8f5218f6d18ff28109732b7df` and still contains nine test methods, including the UTF-8 expectation with `%20`. This CI did not execute them; the source-level alignment is not a passing test result.

**4. Failure, skipped, and unexecuted work**
- Direct failure point: Android SDK setup Step 4; sdkmanager cannot resolve package `tools`; process exit code 1.
- Root-cause classification for the CI: Android SDK/toolchain setup/package-resolution failure, not an observed application-code failure.
- Gradle setup, Kotlin compilation, contract tests, APK assembly and upload were skipped. No JUnit report, compile diagnostic, APK, DEX or instrumentation result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime query/form encoding or real book-source request was executed.

**6. Layered conclusion**
- Workflow: failure.
- Job: failure.
- Step: Android SDK setup failure.
- Automated tests: skipped / not executed.
- Functional coverage: query-path source correction is present and statically aligns with the pinned branch structure; no compilation or test pass is established.
- Real-source coverage: none.
- Product / Runtime acceptance: not accepted.

**7. Evidence and review**
- Run 43701357553; Job 132772980371; exact SHA 53ac1083d87f267ede0d4b6c7243210f2d112190.
- Retrieved Run metadata, Job list, all Job steps, decoded full Job log, commit metadata/diff, exact encoder source, unchanged test source and pinned upstream AnalyzeUrl/NetworkUtils sources.
- Artifact list is empty. Commit diff changes only LegadoUrlParameterEncoder.kt; test source is unchanged.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/source/test/upstream-contract/artifact cross-check complete.


## §28 CI #277 — Add Legado method-aware URL and form preparation

**1. CI identity and snapshot**
- CI #277; attempt 1; workflow Android debug build; event push; historical branch main.
- Run ID: 43701423186; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43701423186
- Exact HEAD SHA: e9b695bb5d1037b97e40d386863743f809ef4abf; created 2026-11-15T09:53:39Z; completed/failure.
- Workflow ID: 418958540; Job assemble-debug; Job ID: 132773183436; completed/failure.

**2. Job / Step actual execution matrix**
- Step 1 Set up job: success.
- Step 2 Check out source: success.
- Step 3 Set up JDK 21: success.
- Step 4 Set up Android SDK: failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): skipped.
- Steps 17–19 (Post Set up JDK 21, Post Check out source, Complete job): success.
- Decoded Job log confirms `sdkmanager tools` emitted `Warning: Failed to find package 'tools'` and exited with code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit e9b695bb... changes only `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlParameterEncoder.kt`; new blob `f66d4cb8b66b714ac26c47f71e32d66abcfa87cf`.
- It adds PreparedRequest and prepareRequest(url, method, body, headers, charsetName): non-POST methods encode the query; POST leaves JSON/XML/content-type bodies unchanged and encodes other bodies as form fields.
- **The helper is not wired into request creation at this SHA.** SourceRequestFactory.kt blob `7660a676284df807ad37fef7bbe1d3b513c5251d` still copies url/method/headers/body into SourceHttpRequest and contains no call to prepareRequest or LegadoUrlParameterEncoder. SourceHttpGateway.kt blob `a175d1def8012123f64201c00d461af7bc81e537` likewise has no call. The commit changes no caller or test file.
- Static comparison to pinned AnalyzeUrl.kt `d898c88dfd844d73f06d9396d0b46f39939f7e6c`, lines 248–317, shows the method branch and body gate are similar, but exact parity is not established:
  - upstream POST bypasses encoding when `headerMap["Content-Type"].isNullOrEmpty()` is false; host searches case-insensitively and treats blank whitespace as absent (`isNullOrBlank`), so whitespace and key-case behavior differ;
  - upstream query extraction takes `url.substring(pos + 1)` through the end; host strips and preserves a URL fragment separately, so a URL containing a fragment can produce different query bytes;
  - upstream uses its own `String.isJson()` and `isXml()`; host uses Gson parsing plus a trimStart/startsWith("<") check. Differential equivalence is not proven.
- The existing nine-test encoder file remains unchanged at blob `c3a49a780350efa8f5218f6d18ff28109732b7df`; it contains no prepareRequest method/body/fragment/header tests.

**4. Failure, skipped, and unexecuted work**
- Direct failure point: Android SDK setup Step 4; sdkmanager cannot resolve package `tools`; process exit code 1.
- Root-cause classification for the CI: Android SDK/toolchain setup/package-resolution failure, not an observed application-code failure.
- Gradle setup, Kotlin compilation, contract tests, APK assembly and upload were skipped. No JUnit report, compile diagnostic, APK, DEX or instrumentation result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime request preparation, HTTP request, or real book-source flow was executed.

**6. Layered conclusion**
- Workflow: failure.
- Job: failure.
- Step: Android SDK setup failure.
- Automated tests: skipped / not executed.
- Functional coverage: a method-aware preparation helper was added, but remains unreferenced by the request factory; exact header/fragment/body-detection parity is incomplete.
- Real-source coverage: none.
- Product / Runtime acceptance: not accepted.

**7. Evidence and review**
- Run 43701423186; Job 132773183436; exact SHA e9b695bb5d1037b97e40d386863743f809ef4abf.
- Retrieved Run metadata, Job list, all Job steps, decoded full Job log, commit metadata/diff, exact encoder source, request factory, HTTP gateway, unchanged tests and pinned AnalyzeUrl source.
- Artifact list is empty. Commit diff changes only LegadoUrlParameterEncoder.kt; no callsite or test was changed.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/source/callsite/test/upstream-contract/artifact cross-check complete.


## §29 CI #278 — Wire Legado query and form preparation into HTTP request factory

**1. CI identity and snapshot**
- CI #278; attempt 1; workflow Android debug build; event push; historical branch main.
- Run ID: 43701436001; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43701436001
- Exact HEAD SHA: e451cf3f36802e8b8374765f52a7b28f35d165e8; created 2026-11-15T09:53:48Z; completed/failure.
- Workflow ID: 418958540; Job assemble-debug; Job ID: 132773221560; completed/failure.

**2. Job / Step actual execution matrix**
- Step 1 Set up job: success.
- Step 2 Check out source: success.
- Step 3 Set up JDK 21: success.
- Step 4 Set up Android SDK: failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): skipped.
- Steps 17–19 (Post Set up JDK 21, Post Check out source, Complete job): success.
- Decoded Job log confirms `sdkmanager tools` emitted `Warning: Failed to find package 'tools'` and exited with code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit e451cf3f... changes only `integration-contract/src/main/kotlin/app/badcat/engine/SourceRequestFactory.kt`; new blob `04739bbb5e02afcf66ad04c09e4e33dc38ae1578`.
- It now calls LegadoUrlParameterEncoder.prepareRequest after source/request headers are merged, then validates the prepared URL and uses prepared.url / prepared.body in SourceHttpRequest. This wires the #277 helper into the factory.
- **Static integration defect:** SourceRequestFactory still parses and validates the original URL with `URI(url)` at lines 62–72, before it calls prepareRequest at lines 120–126. Raw Unicode or spaces in a query string are rejected by that first URI construction, so the new query encoder cannot receive the very raw query input it is meant to encode. The later preparedUri validation (128–138) occurs only after the early rejection point. This is a source-order finding, not an observed CI/test failure.
- Existing SourceRequestFactoryTest blob `f2bcb02f590a7f695ca73f5ca138ab069b97c2a6` has 11 test methods covering headers, method normalization, URL validity, cookies, retries/timeouts and option forwarding, but no raw Unicode/space query preparation or method-aware encoder integration assertion. The commit does not change this test file.
- The nine LegadoUrlParameterEncoder tests are also unchanged. Neither test suite ran in this CI.

**4. Failure, skipped, and unexecuted work**
- Direct failure point: Android SDK setup Step 4; sdkmanager cannot resolve package `tools`; process exit code 1.
- Root-cause classification for the CI: Android SDK/toolchain setup/package-resolution failure, not an observed application-code failure.
- Gradle setup, Kotlin compilation, contract tests, APK assembly and upload were skipped. No JUnit report, compile diagnostic, APK, DEX or instrumentation result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime request preparation, HTTP request, or real book-source flow was executed.

**6. Layered conclusion**
- Workflow: failure.
- Job: failure.
- Step: Android SDK setup failure.
- Automated tests: skipped / not executed.
- Functional coverage: method-aware encoder is now wired into SourceRequestFactory, but the original URL is validated before encoding, leaving raw Unicode/space query inputs rejected; no regression test or runtime proof exists.
- Real-source coverage: none.
- Product / Runtime acceptance: not accepted.

**7. Evidence and review**
- Run 43701436001; Job 132773221560; exact SHA e451cf3f36802e8b8374765f52a7b28f35d165e8.
- Retrieved Run metadata, Job list, all Job steps, decoded full Job log, commit metadata/diff, exact SourceRequestFactory source, its test file and encoder source.
- Artifact list is empty. Commit diff changes only SourceRequestFactory.kt; no test source changed.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/source/test/call-order/artifact cross-check complete.


## §30 CI #279 — Test Legado GET query and POST form request preparation

**1. CI identity and snapshot**
- CI #279; attempt 1; workflow Android debug build; event push; historical branch main.
- Run ID: 43701461603; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43701461603
- Exact HEAD SHA: 668dee64b9a19ce93702b441f639713ff11f6d2e; created 2026-11-15T09:54:07Z; completed/failure.
- Workflow ID: 418958540; Job assemble-debug; Job ID: 132773298470; completed/failure.

**2. Job / Step actual execution matrix**
- Step 1 Set up job: success.
- Step 2 Check out source: success.
- Step 3 Set up JDK 21: success.
- Step 4 Set up Android SDK: failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): skipped.
- Steps 17–19 (Post Set up JDK 21, Post Check out source, Complete job): success.
- Decoded Job log confirms `sdkmanager tools` emitted `Warning: Failed to find package 'tools'` and exited with code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit 668dee64... changes only `integration-contract/src/test/kotlin/app/badcat/engine/SourceRequestFactoryTest.kt` (+52 lines).
- It adds three tests:
  1. GET query with raw Chinese and a space, expecting RFC3986 percent encoding and preservation of an existing `a+b` query segment;
  2. POST text body form encoding when Content-Type is absent;
  3. JSON and explicit Content-Type bodies remain unchanged.
- The test file now has 14 test methods; its blob is `63a61d413331c8a78f4dbd01f7b4d359ccfc6bd8`.
- **The first new test exposes the #278 call-order defect:** its input URL contains a literal space (`...?q=中文 x&tag=a+b`). SourceRequestFactory at blob `04739bbb5e02afcf66ad04c09e4e33dc38ae1578` still constructs `URI(url)` and returns INVALID_SOURCE at lines 62–72 before calling prepareRequest at lines 120–126. Java URI rejects an unescaped space, so this test is statically expected to receive EngineResult.Failure rather than the asserted Success. This is a predicted test failure from source order, not a test result observed in CI.
- The POST-body and JSON/content-type tests do not exercise that initial raw-query URI failure path. They are also not executed in this run.
- No production source changes in this commit; SourceRequestFactory and LegadoUrlParameterEncoder blobs are unchanged from #278.

**4. Failure, skipped, and unexecuted work**
- Direct failure point: Android SDK setup Step 4; sdkmanager cannot resolve package `tools`; process exit code 1.
- Root-cause classification for the CI: Android SDK/toolchain setup/package-resolution failure, not an observed application-code failure.
- Gradle setup, Kotlin compilation, all 14 contract tests, APK assembly and upload were skipped. No JUnit report, compile diagnostic, APK, DEX or instrumentation result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime request preparation, HTTP request, or real book-source flow was executed.

**6. Layered conclusion**
- Workflow: failure.
- Job: failure.
- Step: Android SDK setup failure.
- Automated tests: skipped / not executed.
- Functional coverage: three regression tests were authored, including a raw-query case that statically conflicts with the current pre-encoding URI validation order; no test result exists.
- Real-source coverage: none.
- Product / Runtime acceptance: not accepted.

**7. Evidence and review**
- Run 43701461603; Job 132773298470; exact SHA 668dee64b9a19ce93702b441f639713ff11f6d2e.
- Retrieved Run metadata, Job list, all Job steps, decoded full Job log, commit metadata/diff, exact test file and unchanged SourceRequestFactory source.
- Artifact list is empty. Commit diff changes only SourceRequestFactoryTest.kt; production code is unchanged.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/test/source/call-order/artifact cross-check complete.


## §31 CI #280 — Correct upstream URL-safe backslash character sets

**1. CI identity and snapshot**
- CI #280; attempt 1; workflow Android debug build; event push; historical branch main.
- Run ID: 43701494303; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43701494303
- Exact HEAD SHA: 00c0a4d7cd00485d8a5fde46292f28f1d3740622; created 2026-11-15T09:54:34Z; completed/failure.
- Workflow ID: 418958540; Job assemble-debug; Job ID: 132773405489; completed/failure.

**2. Job / Step actual execution matrix**
- Step 1 Set up job: success.
- Step 2 Check out source: success.
- Step 3 Set up JDK 21: success.
- Step 4 Set up Android SDK: failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): skipped.
- Steps 17–19 (Post Set up JDK 21, Post Check out source, Complete job): success.
- Decoded Job log explicitly shows `sdkmanager tools`, `Warning: Failed to find package 'tools'`, and exit code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit 00c0a4d7... changes one line in `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlParameterEncoder.kt`; new blob `10fb1b20513494c967d87d6aeccbae678ef12535`.
- It changes the query-safe character-set literal from four source backslashes to two source backslashes, so the Kotlin string represents one literal backslash, matching the pinned Legado query encoder's safe-character string.
- The prior set contained the backslash character twice; because it is a Set<Char>, duplicate insertion does not change membership. This is a source-literal fidelity correction, not a change to the effective safe-character membership.
- The unchanged encoder test file is blob `c3a49a780350efa8f5218f6d18ff28109732b7df` with nine tests. No tests or other production files changed in this commit.

**4. Failure, skipped, and unexecuted work**
- Direct failure point: Android SDK setup Step 4; sdkmanager cannot resolve package `tools`; process exit code 1.
- Root-cause classification for the CI: Android SDK/toolchain setup/package-resolution failure, not an observed application-code failure.
- Gradle setup, Kotlin compilation, encoder tests, APK assembly and upload were skipped. No JUnit report, compile diagnostic, APK, DEX or instrumentation result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime query/form encoding or real book-source request was executed.

**6. Layered conclusion**
- Workflow: failure.
- Job: failure.
- Step: Android SDK setup failure.
- Automated tests: skipped / not executed.
- Functional coverage: one source literal was aligned with the pinned upstream safe-character spelling; no behavior change is established and no test/compile result exists.
- Real-source coverage: none.
- Product / Runtime acceptance: not accepted.

**7. Evidence and review**
- Run 43701494303; Job 132773405489; exact SHA 00c0a4d7cd00485d8a5fde46292f28f1d3740622.
- Retrieved Run metadata, Job list, all Job steps, decoded full Job log, commit metadata/diff, exact encoder source and unchanged encoder tests.
- Artifact list is empty. Commit diff changes only LegadoUrlParameterEncoder.kt (one line).
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/source/test/upstream-character-set/artifact cross-check complete.


## §32 CI #281 — Encode raw URL query before URI resolution

**1. CI identity and snapshot**
- CI #281; attempt 1; workflow Android debug build; event push; historical branch main.
- Run ID: 43701510804; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43701510804
- Exact HEAD SHA: ae9f93aa29917fc8fdaab3a566e25e945412e95b; created 2026-11-15T09:54:47Z; completed/failure.
- Workflow ID: 418958540; Job assemble-debug; Job ID: 132773456702; completed/failure.

**2. Job / Step actual execution matrix**
- Step 1 Set up job: success.
- Step 2 Check out source: success.
- Step 3 Set up JDK 21: success.
- Step 4 Set up Android SDK: failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): skipped.
- Steps 17–19 (Post Set up JDK 21, Post Check out source, Complete job): success.
- Decoded Job log confirms `sdkmanager tools` emitted `Warning: Failed to find package 'tools'` and exited with code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit ae9f93aa... changes only `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlResolver.kt`; new blob `f2c964419ae4a91fcac6f99d1540016e3b266a81`.
- It adds encodeQueryForUri and calls it after page-token/URL-option expansion but before URI(baseUrl).resolve(expanded). This addresses the real LegadoUrlResolver path where raw Unicode or spaces in the query previously reached URI resolution unencoded.
- The new helper isolates the query before a fragment, calls LegadoUrlParameterEncoder.encodeQuery with the URL option charset, and reinserts the encoded query while preserving the fragment. The resolved URL then flows to SourceRequestFactory.create(source, resolved), whose prepareRequest sees the query as already encoded and should leave it unchanged.
- **Remaining direct-factory gap:** SourceRequestFactory.create(source, url, ...) still validates URI(url) before prepareRequest. The #279 test getQueryUsesLegadoRfc3986EncodingAfterSourceAndRequestHeadersMerge calls that direct overload with a raw space in the query; that test remains unchanged at blob `63a61d413331c8a78f4dbd01f7b4d359ccfc6bd8` and is still statically expected to fail before the encoder runs. The new resolver preprocessing does not change this direct overload.
- LegadoUrlResolverTest is unchanged at blob `544ff5bd1dcb99736793af83aa687554055be212` (13 tests); no raw-Unicode/space-query resolver test was added in this commit.
- The resolver still explicitly rejects charset=escape at lines 97–101, so the pinned upstream escape-charset query/form path remains unsupported. The helper's fragment-preservation behavior also differs from the pinned AnalyzeUrl query extraction, which takes the substring after '?' through the end of the URL.
- The commit adds no test source. These are source-level observations only; this CI did not compile or execute them.

**4. Failure, skipped, and unexecuted work**
- Direct failure point: Android SDK setup Step 4; sdkmanager cannot resolve package `tools`; process exit code 1.
- Root-cause classification for the CI: Android SDK/toolchain setup/package-resolution failure, not an observed application-code failure.
- Gradle setup, Kotlin compilation, contract tests, APK assembly and upload were skipped. No JUnit report, compile diagnostic, APK, DEX or instrumentation result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime URL resolution, HTTP request, or real book-source flow was executed.

**6. Layered conclusion**
- Workflow: failure.
- Job: failure.
- Step: Android SDK setup failure.
- Automated tests: skipped / not executed.
- Functional coverage: resolver-level raw query preprocessing was added before URI resolution; direct factory raw-query handling, escape charset, fragment parity and regression tests remain open.
- Real-source coverage: none.
- Product / Runtime acceptance: not accepted.

**7. Evidence and review**
- Run 43701510804; Job 132773456702; exact SHA ae9f93aa29917fc8fdaab3a566e25e945412e95b.
- Retrieved Run metadata, Job list, all Job steps, decoded full Job log, commit metadata/diff, exact resolver source, unchanged SourceRequestFactory and both relevant test files.
- Artifact list is empty. Commit diff changes only LegadoUrlResolver.kt; no test source changed.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/source/callsite/test/upstream-contract/artifact cross-check complete.


## §33 CI #282 — Validate prepared URL after Legado query encoding

**1. CI identity and snapshot**
- CI #282; attempt 1; workflow Android debug build; event push; historical branch main.
- Run ID: 43701519313; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43701519313
- Exact HEAD SHA: 0cc5cf50c45f618bb5b583b41fa5cdd321512368; created 2026-11-15T09:54:53Z; completed/failure.
- Workflow ID: 418958540; Job assemble-debug; Job ID: 132773483390; completed/failure.

**2. Job / Step actual execution matrix**
- Step 1 Set up job: success.
- Step 2 Check out source: success.
- Step 3 Set up JDK 21: success.
- Step 4 Set up Android SDK: failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): skipped.
- Steps 17–19 (Post Set up JDK 21, Post Check out source, Complete job): success.
- Decoded Job log confirms `sdkmanager tools` emitted `Warning: Failed to find package 'tools'` and exited with code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit 0cc5cf50... changes only `integration-contract/src/main/kotlin/app/badcat/engine/SourceRequestFactory.kt`; new blob `e7fbee060f08b131fea832894071ab73f9f79e81`.
- It removes the initial `URI(url)` validation that ran before LegadoUrlParameterEncoder.prepareRequest. It retains the HTTP(S), host and no-embedded-credentials validation on prepared.url after encoding (lines 108–126).
- This corrects the #278 call order for the direct factory overload: raw query text can now reach prepareRequest before URI validation, and the resulting encoded URL is then validated. The #279 raw Chinese/space query test (unchanged blob `63a61d413331c8a78f4dbd01f7b4d359ccfc6bd8`, 14 tests) is now statically consistent with the source order and is no longer blocked by the old early URI check.
- The prepared-URL validation remains in place, so the original URL is not simply accepted without validation. No tests were added or modified in this commit.
- This is a static source-order correction only. No test execution confirms the raw-query case or the security behavior for malformed schemes, credentials and invalid hosts.

**4. Failure, skipped, and unexecuted work**
- Direct failure point: Android SDK setup Step 4; sdkmanager cannot resolve package `tools`; process exit code 1.
- Root-cause classification for the CI: Android SDK/toolchain setup/package-resolution failure, not an observed application-code failure.
- Gradle setup, Kotlin compilation, contract tests, APK assembly and upload were skipped. No JUnit report, compile diagnostic, APK, DEX or instrumentation result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime request preparation, HTTP request, or real book-source flow was executed.

**6. Layered conclusion**
- Workflow: failure.
- Job: failure.
- Step: Android SDK setup failure.
- Automated tests: skipped / not executed.
- Functional coverage: the raw-query-before-URI validation order was corrected in source; HTTP(S)/host/credential checks remain after preparation; no compile/test proof exists.
- Real-source coverage: none.
- Product / Runtime acceptance: not accepted.

**7. Evidence and review**
- Run 43701519313; Job 132773483390; exact SHA 0cc5cf50c45f618bb5b583b41fa5cdd321512368.
- Retrieved Run metadata, Job list, all Job steps, decoded full Job log, commit metadata/diff, exact SourceRequestFactory source and unchanged 14-test file.
- Artifact list is empty. Commit diff removes only the pre-encoding URI-validation block from SourceRequestFactory.kt.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/source/test/call-order/artifact cross-check complete.


## §34 CI #283 — Align encoded-query allowlist with Legado NetworkUtils

**1. CI identity and snapshot**
- CI #283; attempt 1; workflow Android debug build; event push; historical branch main.
- Run ID: 43701547486; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43701547486
- Exact HEAD SHA: b91b148adc7af923280f34ca893bc16af8e63e4e; created 2026-11-15T09:55:14Z; completed/failure.
- Workflow ID: 418958540; Job assemble-debug; Job ID: 132773568305; completed/failure.

**2. Job / Step actual execution matrix**
- Step 1 Set up job: success.
- Step 2 Check out source: success.
- Step 3 Set up JDK 21: success.
- Step 4 Set up Android SDK: failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): skipped.
- Steps 17–19 (Post Set up JDK 21, Post Check out source, Complete job): success.
- Decoded Job log confirms `sdkmanager tools` emitted `Warning: Failed to find package 'tools'` and exited with code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit b91b148a... changes one line in `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlParameterEncoder.kt`; new blob `1ac60b2a6c136156aae247896ddc7443df8cb7c8`.
- It changes the encoded-query-safe character literal from four source backslashes to two source backslashes, so the Kotlin string represents one literal backslash and matches pinned Legado NetworkUtils.notNeedEncodingQuery.
- As with #280, the previous set was a Set<Char> and adding the same backslash twice did not change membership. This is a literal/source-fidelity correction rather than an effective allowlist behavior change.
- The nine encoder tests remain unchanged at blob `c3a49a780350efa8f5218f6d18ff28109732b7df`; no test or other production file changed.

**4. Failure, skipped, and unexecuted work**
- Direct failure point: Android SDK setup Step 4; sdkmanager cannot resolve package `tools`; process exit code 1.
- Root-cause classification for the CI: Android SDK/toolchain setup/package-resolution failure, not an observed application-code failure.
- Gradle setup, Kotlin compilation, encoder tests, APK assembly and upload were skipped. No JUnit report, compile diagnostic, APK, DEX or instrumentation result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime query/form encoding or real book-source request was executed.

**6. Layered conclusion**
- Workflow: failure.
- Job: failure.
- Step: Android SDK setup failure.
- Automated tests: skipped / not executed.
- Functional coverage: one encoded-query allowlist literal was aligned with the pinned upstream spelling; no effective Set membership change or runtime result is established.
- Real-source coverage: none.
- Product / Runtime acceptance: not accepted.

**7. Evidence and review**
- Run 43701547486; Job 132773568305; exact SHA b91b148adc7af923280f34ca893bc16af8e63e4e.
- Retrieved Run metadata, Job list, all Job steps, decoded full Job log, commit metadata/diff, exact encoder source and unchanged tests.
- Artifact list is empty. Commit diff changes only LegadoUrlParameterEncoder.kt (one line).
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/source/test/upstream-allowlist/artifact cross-check complete.


## §35 CI #284 — Test raw Unicode query handling in Legado URL resolver

**1. CI identity and snapshot**
- CI #284; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: 43701555667; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43701555667
- Exact HEAD SHA: `4fd14f60eaf4b4206427fd7b890a29e31e78c296`; created 2026-11-15T09:55:20Z; completed/failure.
- Workflow ID: 418958540; Job `assemble-debug`; Job ID: 132773593665; completed/failure.

**2. Job / Step actual execution matrix**
- Step 1 Set up job: success.
- Step 2 Check out source: success.
- Step 3 Set up JDK 21: success.
- Step 4 Set up Android SDK: failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): skipped.
- Steps 17–19 (Post Set up JDK 21, Post Check out source, Complete job): success.
- Decoded Job log explicitly shows `sdkmanager tools`, `Warning: Failed to find package 'tools'`, and exit code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit `4fd14f60...` changes only `integration-contract/src/test/kotlin/app/badcat/engine/LegadoUrlResolverTest.kt`; the new blob is `f0174653fd70c70bed6bce93e1a0b6216f50d5b3`.
- Adds `encodesUnicodeAndSpacesInRawQueryBeforeResolvingUri`: resolves relative rule `search?q=中文 x&tag=a+b` against `https://example.com/` and asserts `https://example.com/search?q=%E4%B8%AD%E6%96%87%20x&tag=a+b`. This covers the resolver preprocessing introduced in #281 and verifies that the existing plus sign is preserved.
- `LegadoUrlResolver.kt` remains unchanged at blob `f2c964419ae4a91fcac6f99d1540016e3b266a81`; the new test file now has 14 test methods. `SourceRequestFactoryTest.kt` remains unchanged at blob `63a61d413331c8a78f4dbd01f7b4d359ccfc6bd8`, including the separate direct-factory raw-query test added in #279.
- This is test-source coverage only. The new test was not executed in this CI. The direct factory test and resolver test are separate call paths; the #281 resolver preprocessing and #282 post-preparation factory validation are distinct changes.

**4. Failure, skipped, and unexecuted work**
- Direct failure point: Android SDK setup Step 4; `sdkmanager tools` cannot resolve package `tools`; process exit code 1.
- Root-cause classification for this CI: Android SDK/toolchain setup/package-resolution failure, not an observed application-code or test failure.
- Gradle setup, Kotlin compilation, all contract tests (including the new resolver test), APK assembly and upload were skipped. No JUnit report, test result, compile diagnostic, APK, DEX or instrumentation result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime URL resolution, HTTP request, or real book-source flow was executed.

**6. Layered conclusion**
- Workflow: failure.
- Job: failure.
- Step: Android SDK setup failure.
- Automated tests: skipped / not executed; the added assertion has no execution evidence.
- Functional coverage: a focused resolver regression test was added for raw Chinese/space query encoding and preservation of an existing plus sign; no runtime behavior is proven by this CI.
- Real-source coverage: none.
- Product / Runtime acceptance: not accepted.

**7. Evidence and review**
- Run 43701555667; Job 132773593665; exact SHA 4fd14f60eaf4b4206427fd7b890a29e31e78c296.
- Retrieved Run metadata, Job list, all Job steps, decoded full Job log, commit metadata/diff, exact resolver test and unchanged resolver/factory tests.
- Artifact list is empty. Commit diff adds one resolver test method (13 lines); no production source changed.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/source/test/call-path/artifact cross-check complete.


## §36 CI #285 — Document static Legado query and form request integration

**1. CI identity and snapshot**
- CI #285; attempt 1; workflow Android debug build; event push; historical branch `main`.
- Run ID: 43701668494; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43701668494
- Exact HEAD SHA: `6619f2fcb4d3d7c496205c4b8344b721d88dfa2e`; created 2026-11-15T09:56:48Z; completed/failure.
- Workflow ID: 418958540; Job `assemble-debug`; Job ID: 132773939656; completed/failure.

**2. Job / Step actual execution matrix**
- Step 1 Set up job: success.
- Step 2 Check out source: success.
- Step 3 Set up JDK 21: success.
- Step 4 Set up Android SDK: failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): skipped.
- Steps 17–19 (Post Set up JDK 21, Post Check out source, Complete job): success.
- Decoded Job log explicitly shows `sdkmanager tools`, `Warning: Failed to find package 'tools'`, and exit code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit `6619f2fc...` changes only `docs/analyze-url-js-compatibility-gate.md`; new blob `6cdd9f5a6538cb1579b2e3d139480bf0dee7c7db`. No production or test source changed.
- The document records the existing static-request path: the Legado query/form encoder is wired into `SourceRequestFactory`; non-POST query strings are encoded, POST bodies use form encoding only when effective headers have no Content-Type and the body is neither JSON nor XML; the resolver pre-encodes raw Unicode/space query values before URI resolution.
- It also records the compatibility boundary: the embedded URL-template helper exists but remains unwired; `@js`, URL-option `js`, `bodyJs`, login/session, proxy and WebView behavior remain gated, and script-bearing source URLs are still rejected. This is a static-request subset, not full AnalyzeUrl/Legado JS compatibility.
- The documentation says a standalone `kotlinc` smoke harness passed eight encoder/preparation checks, while repository tests and the full Android build had not run. The commit tree contains no smoke/harness file or corresponding log/artifact, so this is a documentation-recorded claim only, not independently reproducible evidence in this CI.
- The document's Verification section explicitly characterizes itself as a source-level audit and does not claim a successful build, test, CI, device validation or APK.

**4. Failure, skipped, and unexecuted work**
- Direct failure point: Android SDK setup Step 4; `sdkmanager tools` cannot resolve package `tools`; process exit code 1.
- Root-cause classification for this CI: Android SDK/toolchain setup/package-resolution failure, not an observed application-code failure.
- Gradle setup, Kotlin compilation, contract tests, APK assembly and upload were skipped. No JUnit report, compile diagnostic, APK, DEX or instrumentation result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime request, HTTP request, or real book-source flow was executed.

**6. Layered conclusion**
- Workflow: failure.
- Job: failure.
- Step: Android SDK setup failure.
- Automated tests: skipped / not executed.
- Functional coverage: documentation updated to reflect the static query/form request path and explicitly preserve the JS/WebView compatibility gate; no executable functionality was tested by this run.
- Real-source coverage: none.
- Product / Runtime acceptance: not accepted.

**7. Evidence and review**
- Run 43701668494; Job 132773939656; exact SHA 6619f2fcb4d3d7c496205c4b8344b721d88dfa2e.
- Retrieved Run metadata, Job list, all Job steps, decoded full Job log, commit metadata/diff, exact changed documentation and complete commit tree search for smoke/harness artifacts.
- Artifact list is empty. Commit diff changes only docs/analyze-url-js-compatibility-gate.md.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/documentation/scope/artifact cross-check complete.


## §36 CI #285 — Document static Legado query and form request integration

**1. CI identity and snapshot**
- CI #285; attempt 1; workflow Android debug build; event push; historical branch main.
- Run ID: 43701668494; URL: https://github.com/xkszds/badcat-legado-client/actions/runs/43701668494
- Exact HEAD SHA: 6619f2fcb4d3d7c496205c4b8344b721d88dfa2e; created 2026-11-15T09:56:48Z; completed/failure.
- Workflow ID: 418958540; Job assemble-debug; Job ID: 132773939656; completed/failure.

**2. Job / Step actual execution matrix**
- Step 1 Set up job: success.
- Step 2 Check out source: success.
- Step 3 Set up JDK 21: success.
- Step 4 Set up Android SDK: failure.
- Steps 5–9 (Install Android platform and build tools, Set up Gradle, Run contract unit tests, Assemble debug APK, Upload debug APK): skipped.
- Steps 17–19 (Post Set up JDK 21, Post Check out source, Complete job): success.
- Decoded Job log confirms `sdkmanager tools` emitted `Warning: Failed to find package 'tools'` and exited with code 1. Gradle did not start.

**3. Actual functional coverage from this commit**
- Commit 6619f2fc... changes only `docs/analyze-url-js-compatibility-gate.md` (documentation-only; the commit diff replaces two prose sections).
- The updated document records the static request path: LegadoUrlParameterEncoder is wired into SourceRequestFactory after header merging; non-POST query strings and eligible POST form bodies are prepared; LegadoUrlResolver pre-encodes raw Unicode/space query values before URI resolution.
- It also records the boundary correctly: template evaluation remains unwired and script-bearing source URLs remain rejected. The earlier detailed audit additionally identifies remaining exact-parity differences in whitespace Content-Type handling and fragment treatment; the phrase “ports” in the document should be read as a partial static-request implementation, not full AnalyzeUrl parity.
- The document states that a standalone kotlinc smoke harness passed eight encoder/preparation checks, while repository tests and the full Android build have not run. This CI did not run that harness: the commit includes no harness source, command transcript, exact input/output report, log or artifact. The manual smoke claim is therefore recorded as documentation context but is not independently verifiable from this run.
- No production or test source changed in this commit. The smoke harness claim is not counted as CI test coverage.

**4. Failure, skipped, and unexecuted work**
- Direct failure point: Android SDK setup Step 4; sdkmanager cannot resolve package `tools`; process exit code 1.
- Root-cause classification for the CI: Android SDK/toolchain setup/package-resolution failure, not an observed application-code failure.
- Gradle setup, Kotlin compilation, repository contract tests, APK assembly and upload were skipped. No JUnit report, compile diagnostic, APK, DEX or instrumentation result exists for this SHA.

**5. Real-source E2E**
- None. No Android Runtime request or real book-source search/detail/TOC/content request was executed.

**6. Layered conclusion**
- Workflow: failure.
- Job: failure.
- Step: Android SDK setup failure.
- Automated tests: skipped / not executed.
- Functional coverage: documentation-only status update; it records the static encoder integration and its limitations, but adds no executable evidence.
- Real-source coverage: none.
- Product / Runtime acceptance: not accepted.

**7. Evidence and review**
- Run 43701668494; Job 132773939656; exact SHA 6619f2fcb4d3d7c496205c4b8344b721d88dfa2e.
- Retrieved Run metadata, Job list, all Job steps, decoded full Job log, commit metadata/diff and exact updated compatibility-gate document.
- Artifact list is empty. Commit diff changes only docs/analyze-url-js-compatibility-gate.md; no production/test file changed.
- Audit date: 2026-11-30; review status: Run/Job/Step/log/diff/document/claims/artifact cross-check complete.
