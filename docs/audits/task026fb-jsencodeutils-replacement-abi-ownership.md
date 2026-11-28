# Task 026FB — JsEncodeUtils inherited replacement-helper ABI and ownership audit

**Task ID:** R3-S0-T026-PHASE-A-JSENCODEUTILS-REPLACEMENT-ABI-OWNERSHIP-AUDIT-026FB  
**Status:** registered; read-only audit not yet started.  
**Start branch:** `integration/legado-upstream-runtime`  
**Start HEAD:** `c321a8f2d04156d5f3d5547701567a4ed765c93f`  
**Pinned Legado:** `330e606c4d57e08adc056ff8ab7a4132c784da9a`

## Registration

### 4.27.413 Task 026FB preregistration — JsEncodeUtils inherited replacement-helper ABI and ownership audit (2026-11-29)

- **Task ID:** R3-S0-T026-PHASE-A-JSENCODEUTILS-REPLACEMENT-ABI-OWNERSHIP-AUDIT-026FB
- **Status:** registered; read-only audit not yet started.
- **Start HEAD:** c321a8f2d04156d5f3d5547701567a4ed765c93f; branch `integration/legado-upstream-runtime`; pinned Legado submodule `330e606c4d57e08adc056ff8ab7a4132c784da9a` (verified from the Git tree entry `upstream/legado`).
- **Trigger/dependency:** Task 026FA §4.27.412 found that upstream `RegexJsExtensions` inherits 30 `JsEncodeUtils` declarations/overloads, while the host replacement helper exposes only a 10-method subset and lacks 24 inherited declarations/overloads. This task closes that exact dependency boundary; it does not re-audit RegexExtensions matching/timeout semantics.
- **Goal:** read-only exact audit of the pinned `JsEncodeUtils` declarations and implementations reachable from replacement JS; reconcile signatures, overloads, annotations/keep behavior, argument coercion, return types, encoding/crypto algorithms, errors/null/empty behavior, mutable state and thread/lifecycle requirements with all host implementations, bridges, callers and tests.
- **Target evidence:** pinned source `upstream/legado/app/src/main/java/io/legado/app/help/JsEncodeUtils.kt` (confirm exact path before audit); upstream `RegexJsExtensions` inheritance; host `LegadoRegexJsReplacementExtensions`, Rhino evaluator and any shared encode/crypto helpers; all direct/indirect production and test callers. Include supporting dependencies only where required to close exact method semantics.
- **Allowed tracked files:** this registration/result overview and the dedicated evidence note `docs/audits/task026fb-jsencodeutils-replacement-abi-ownership.md`. Read-only source/test/Gradle inspection only. No production or test source edits.
- **Acceptance:** exact pinned source SHA and per-declaration/body hashes; complete signature/overload/annotation matrix; caller/receiver and dynamic-dispatch matrix; host implementation/semantic delta matrix; crypto/encoding provider and platform dependency ownership; test coverage mapped to assertions; exact Runtime-facing vs typed HostPort vs App-owned decision; explicit unknown/dynamic-script caveats; deterministic input/output checksums and docs-only diff.
- **Risks to examine:** overload dispatch and JavaScript coercion; byte/string charset and Base64/hex conventions; digest/HMAC algorithm/provider availability; null/empty and malformed input behavior; exception propagation; @Keep/R8 ABI; shared helper state and concurrent invocation; accidentally treating a similarly named normal source-rule bridge as the replacement-only helper.
- **Verification plan:** hash pinned source and host files; inspect all exact declarations/callers/tests; produce static contract tables and checksums; re-read the updated overview and task evidence note. No executable behavior claim without differential runtime tests.
- **Explicit exclusions:** no helper implementation/migration, no behavior fixes, no test changes or test execution, no Gradle/dependency/module/workflow/DB/schema/UI changes, no build/CI/device/live-source execution, no Stage-1 GO or full-compatibility claim.
- **Next action:** perform the registered read-only audit using GitHub source snapshots and the exact pinned submodule SHA; retain all gates unchanged (Phase A OPEN; Stage-0 IN PROGRESS / NOT ACCEPTED; Stage-1 NO-GO; Task 027 BLOCKED; full pinned compatibility NOT ESTABLISHED).

## Evidence and result

To be completed only after the registered audit is performed. No source/test/build/CI/device execution is authorized by this registration. No compatibility or runtime parity claim is made.
