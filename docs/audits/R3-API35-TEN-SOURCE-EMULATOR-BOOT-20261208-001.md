# API 35 ten-source search diagnostic runner repair — 2026-12-08

- Task ID: `R3-API35-TEN-SOURCE-EMULATOR-BOOT-20261208-001`
- Branch: `integration/legado-upstream-runtime`
- Starting HEAD before this registration: `f441ef9bbf93b37b5bbf760b4d92284518ea6cf1`
- Failed diagnostic run: #9 / `47934014176`, job `147029692293`, tested source SHA `c20dbbc6`
- Fixed Legado baseline: `330e606c4d57e08adc056ff8ab7a4132c784da9a`
- Status: AUTHORIZED / REGISTERED / IMPLEMENTATION IN PROGRESS

## User authorization

The user explicitly authorized repair of the dedicated API 35 ten-source diagnostic workflow and rerunning the original diagnostic. The user additionally requested that the existing book-detail/back-to-search restoration fix be carried forward. This is not authorization for the eight-category full acceptance.

## Evidence and root-cause boundary

- The failed run passed checkout, pinned Legado revision verification, and the exact-SHA Layer-1 gate.
- The failure occurred before instrumentation: the emulator did not boot and the action timed out. No ten-source request was executed; this run provides no evidence of source parser/search success or failure.
- Emulator logs showed the x86_64 emulator launched with `-accel off`, warned that x86_64 emulation may not work without hardware acceleration, and reported `Unable to connect to adb daemon on port: 5037`. Polling `sys.boot_completed` never returned completion.
- This is an emulator/ADB startup blocker, not a demonstrated application or book-source defect. The exact contribution of KVM availability and ADB server initialization must be distinguished by the rerun diagnostics.

## Allowed files

- `.github/workflows/search-timeout-diagnostic.yml` — enable KVM permissions when available, initialize ADB before emulator launch, use an explicit bounded emulator boot timeout, and preserve startup diagnostics even when boot fails.
- `app/src/test/kotlin/app/badcat/client/SearchScreenStateTest.kt` — retain and extend the already-authorized search-state restoration regression suite; this focused test path also causes the diagnostic workflow and first-layer Build to run on the same exact SHA.
- This audit file.
- No Legado runtime, source parser, dependency, Android manifest, build workflow, branch configuration, or unrelated workflow changes.

The previously authorized book-detail/search restoration remains in its separate allowlist:
- `app/src/main/java/app/badcat/client/SourceSearchActivity.kt`
- `app/src/main/java/app/badcat/client/SearchScreenState.kt`
- `app/src/test/kotlin/app/badcat/client/SearchScreenStateTest.kt`
- `docs/audits/BADCAT-SEARCH-DETAIL-BACKSTACK-20261208-001.md`
- `docs/required/01-BADCAT-UI.md`

## Implementation plan

1. Enable Linux KVM device permissions using the documented udev rule when `/dev/kvm` exists; do not fail setup solely because the runner has no KVM device.
2. Start/inspect ADB before emulator launch and again in the action's pre-launch hook.
3. Set an explicit 900-second emulator boot timeout; leave acceleration detection automatic so a runner with KVM can use it and a runner without it can report the software-emulation path.
4. Collect ADB version/server/devices, emulator process, KVM presence/permissions, and available logcat/startup logs in an `if: always()` step, including the boot-failure case.
5. Preserve the exact-SHA Layer-1 gate and run only the existing API 35 ten-source search timing instrumentation. Do not add eight-category acceptance, Reader acceptance, APK delivery, or additional source campaigns.

## GitHub execution record — current state

- Implementation/test commit: `299d043716a2748cb64e08483d27b5987e958be8`.
- First-layer Build run #5330 / `47947285431` validates earlier test-only SHA `63024387a5f08f69bed81be821b21da44229339f`; contract tests and pinned Rhino artifact verification passed, restricted Rhino host/WebView tests were still running at the latest inspection. This run does not validate the final SHA.
- Exact-SHA first-layer Build run #5331 / `47947496988`: queued on `299d043716a2748cb64e08483d27b5987e958be8`.
- Exact-SHA ten-source diagnostic run #12 / `47947496846`: queued on the same SHA. It will pass the Layer-1 gate before attempting API 35 instrumentation.
- Intermediate diagnostic run #10 / `47947340927` was triggered by workflow-only commit `dfbceaada60d46699aa788f4556f52171bfdb203`; it is still waiting for a Layer-1 run on that exact SHA. It is not the accepted final diagnostic attempt. No CI runs were cancelled.
- Current validation status: IMPLEMENTED / EXACT-SHA CI QUEUED / NOT YET VERIFIED.

## Acceptance

- Workflow syntax and diff are reviewed before the workflow file is committed.
- The resulting diagnostic run must pass the exact-SHA Layer-1 gate before starting the emulator test.
- Emulator reaches boot-complete and the original ten-source instrumentation actually executes; inspect per-source timing output and JUnit.
- If emulator boot still fails, retain and inspect the new startup diagnostics; do not claim the ten-source test ran.
- Record the exact source SHA, run/job IDs, test count, and any per-source outcomes here.

## Exclusions

- No changes to the main Android Build workflow.
- No eight-category full acceptance or Layer-2 Reader acceptance.
- No cancellation of existing CI, no duplicate cleanup, no new branch, and no unrelated workflow edits.


## Exact-SHA trigger refinement

The first workflow-only push does not trigger the Android Build workflow because that workflow intentionally ignores workflow YAML changes. To preserve the exact-SHA Layer-1 gate without editing the main Build workflow, the dedicated diagnostic workflow now also watches the focused `SearchScreenStateTest.kt` regression file. The paired test change adds coverage for a blank-query incomplete snapshot, which must not schedule a keyword retry. The resulting single commit will trigger both the first-layer Build and the ten-source diagnostic on the same exact SHA. This is a narrow trigger link to the search regression, not an eight-category acceptance request.
