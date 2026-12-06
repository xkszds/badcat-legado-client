# R3 full Android validation and Debug APK — 2026-12-07

- Task ID: `R3-FULL-ANDROID-VALIDATION-APK-20261207-001`.
- Branch: `integration/legado-upstream-runtime`; starting HEAD: `26bb1ce0a5f9ff23289271994913d5c13fc06675`.
- Pinned Legado baseline: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Goal: execute the existing `.github/workflows/android-build.yml` complete validation graph on one exact current integration-branch HEAD, inspect every job/step/JUnit/instrumentation report, and retrieve the Debug APK produced by that same run.
- Scope: existing workflow only — App compile and unit suites, contract tests, pinned upstream model/ABI/chapter/Room contracts, Rhino dependency restoration and verification, API 28 and API 35 emulator checks, WebView/CookieManager/RuleAnalyzer, SlotMap API 28 proof, public-source E2E campaign, APK assembly and DEX verification. Preserve existing workflow scope and user-paused source exclusions.
- Production code changes: none. Do not silently patch failures as part of this validation run. Any required repair becomes a separately registered task and requires a new exact-HEAD run.
- Original app and user data: read-only; do not overwrite or access original APK/data.
- Acceptance: all required validation jobs pass on the same exact HEAD; inspect artifacts and test counts; Debug APK artifact exists on that HEAD; record artifact ID, SHA-256, package/version metadata and direct download path. If any job fails, report exact failing jobs and do not describe the build as fully accepted.
- CI trigger: repository workflow_dispatch is configured, but the available GitHub integration exposes no workflow-dispatch action. Use the minimal workflow metadata run-name update as a push-trigger fallback; it must not alter validation behavior.
- Status: REGISTERED / IN PROGRESS.
