# Runtime-3.2f.40 mainline recheck — 2026-11-30

## Scope and evidence

This audit re-reads the current `main` branch after the previous implementation-registration branch could not be fetched from the repository. It does not assume that an earlier audit branch or its commits are present in main.

Reviewed project gates:
- `docs/licensing.md`
- `docs/legado-integration.md`
- `docs/project-completion-checklist.md`
- `docs/build-status.md`
- `docs/legado-upstream-baseline.md`
- `docs/legado-compatibility-matrix.md`
- `docs/architecture.md`
- `docs/badcat-apk-ui-baseline.md`
- `docs/badcat-ui-reconstruction-map.md`
- `docs/badcat-original-purification-evidence.md`
- `docs/badcat-pp-rule-runtime-evidence.md`
- `docs/ui-reference-spec.md`

Required baseline: Legado commit `330e606c4d57e08adc056ff8ab7a4132c784da9`, GPL-3.0. Distribution remains blocked until corresponding source for workflow-retrieved Rhino artifacts and all modifications is reproducibly supplied. A CI Debug APK is not a release or device acceptance.

## Confirmed current-main findings

1. `app/src/main/java/app/badcat/client/runtime/SourceLoginSession.kt` contains `SourceLoginSessionRequestClient.execute()`. It reads saved login headers by `request.sourceId` and merges them into every request for that source. It does not compare the target URL with the source origin.
2. `integration-contract/src/main/kotlin/app/badcat/engine/SourceRequestFactory.kt` receives a `BookSource` and constructs `SourceHttpRequest`, but currently supplies only `sourceId`, target `url`, method, headers and request options. It does not pass `source.bookSourceUrl` as a trusted source origin.
3. Existing `SourceLoginSessionTest` covers case-insensitive header merge and sourceId isolation, but not same-source cross-origin requests or redirect credential leakage.
4. `app/build.gradle.kts` currently sets `minSdk = 26`. The final delivery requirement is Android API 28 or higher; this discrepancy remains open and must be changed/tested in a dedicated compatibility change, not silently treated as satisfied.
5. The source JSON codec and bounded parser are not a complete Legado runtime. The project checklist still lists full AnalyzeRule/AnalyzeUrl host environment, original UI parity, Badcat purification parity, device acceptance, release signing and GPL corresponding-source delivery as incomplete.
6. The original APK and companion DEX remain read-only references. This audit makes no change to either artifact and does not claim fresh binary analysis.

## Next implementation gate

The next safe production change must be limited to source-origin propagation and automatic saved-login-header origin checks. The implementation must:
- carry a validated immutable `sourceBaseUrl` from `BookSource.bookSourceUrl` through `SourceRequestFactory` into `SourceHttpRequest`;
- compare registrable domains using the pinned OkHttp 5.4.0 Public Suffix List API only after confirming behavior in tests; fail closed for invalid URL, IP literal, public suffix, unknown host and non-HTTP(S);
- avoid unsafe string suffix checks;
- prove redirect handling does not forward automatic Authorization/Cookie credentials across registrable domains (or fail closed by rejecting cross-site redirects);
- keep explicitly configured per-request URL-option headers distinguishable from automatically injected saved login headers;
- add tests for subdomains, unrelated domains, deceptive suffixes, IDN, trailing dot, co.uk, IPs, malformed URLs, schemes, same-site and cross-site redirects, source isolation and redacted logs.

Do not implement dynamic header evaluation in this change. The Rhino mutex/reentrancy issue remains a separate NO-GO gate. Do not change CookieJar storage semantics in this task.

## Status

- Documentation review: completed for the files listed above.
- Source inspection: completed for login session, request factory, app Gradle config and upstream pin.
- Production source changes: none.
- Tests/CI: not run in this audit.
- APK build/install: not performed.
- Original APK/data: untouched.
