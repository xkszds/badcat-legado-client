# Branch cleanup inventory

Checked against `integration/legado-upstream-runtime` on 2026-12-07. This file records branch purpose and whether its unique commits/files have been preserved. A branch is not safe to delete merely because it is far behind the integration branch.

## Active work lines

| Branch | Purpose | Status |
|---|---|---|
| `integration/legado-upstream-runtime` | Main integration/build line; first-layer CI remains in `.github/workflows/android-build.yml` | KEEP |
| `layer-2-reader` | Second-category Badcat Reader work line | KEEP |
| `layer-3-runtime` | Third-category pinned Legado Runtime work line | KEEP |
| `main` | Repository protected/default history | KEEP; never delete |

## Legacy branches and disposition

| Branch | Purpose inferred from its unique files/commit delta | Difference from integration | Disposition |
|---|---|---:|---|
| `audit/runtime-3.2f.39-dynamic-header-20261130` | Historical runtime 3.2f.39 dynamic-header audit, older CI ledgers #1–#800, implementation gate | 57 ahead; audit/CI docs and workflow tweak | KEEP until audit/CI evidence is merged or archived into the canonical third-layer ledger |
| `audit/runtime-3.2f.40-mainline-recheck-20261130` | Runtime 3.2f.40 mainline recheck; older CI ledgers and audit report | 56 ahead; audit/CI docs and workflow tweak | KEEP until evidence is migrated |
| `automation/chapter-redirect-cycle-guard-20261116` | Chapter redirect-cycle guard experiment | 0 ahead; fully behind | DELETE CANDIDATE; no unique commits/files relative to integration |
| `catalog-lifecycle/026DH` | Catalog lifecycle task branch | 0 ahead; fully behind | DELETE CANDIDATE; no unique commits/files relative to integration |
| `feat/pprule-generic-chapter-order` | PPRule generic chapter-order evaluator and tests | 2 ahead; 2 files changed | MIGRATE to the appropriate product/PPRule work line before deletion |
| `fix/favorites-search-ui` | Favorites/search UI fix attempt | 0 ahead; fully behind | DELETE CANDIDATE; no unique commits/files relative to integration |
| `fix/novel-search-source-types` | Novel search source-type handling in SourceSearchActivity and planner tests | 3 ahead; 3 files changed | MIGRATE to integration/appropriate product line before deletion |
| `fix/runtime-3.2f.40-login-origin-guard-20261130` | Large Runtime/WebView/source-login implementation snapshot and CI/audit history | 1032 ahead; extensive production/test/docs changes | KEEP; do not delete. Requires a separate file-by-file migration and audit |
| `fix/toc-empty-match-diagnostics` | TOC empty-match diagnostics and parser regression tests | 4 ahead; 3 files changed | MIGRATE to third-layer runtime/contract tests before deletion |
| `phase1-ui-verification` | Phase-1 UI verification workflow adjustment | 1 ahead; android-build workflow only | REVIEW/MIGRATE workflow change before deletion |
| `runtime-proof/026BT` | Runtime-only Debug/Release/DebugUnitTest compile proof workflow | 4 ahead; one 195-line workflow | MIGRATE workflow to `layer-3-runtime` before deletion |
| `storage-poc/026CZ` | Storage ownership/lifecycle PoC | 0 ahead; fully behind | DELETE CANDIDATE; no unique commits/files relative to integration |
| `sync/required-docs-1b539a0` | Runtime-3.0 Stage-0 architecture and BaseSource host-port contract documentation | 8 ahead; audit docs and overview updates | KEEP/MIGRATE; preserve canonical audit evidence |
| `sync/required-docs-24b1609` | Duplicate/later synchronization of the same Runtime-3.0 architecture and host-port documentation | 6 ahead; substantially overlapping docs | COMPARE with 1b539a0, consolidate unique additions, then delete |
| `sync/required-docs-026bp-result` | Runtime task 026BP result added to third-category overview | 2 ahead; overview-only change | MIGRATE the 16-line result entry, then delete |
| `sync/required-docs-fa189ff` | Earlier/later synchronization of Runtime-3.0 architecture and host-port audit documentation | 1 ahead; substantially overlaps 1b539a0/24b1609 | COMPARE and consolidate any unique lines, then delete |

## Deletion rule

- The four fully-behind branches above are content-safe deletion candidates based on the current comparison snapshot: `automation/chapter-redirect-cycle-guard-20261116`, `catalog-lifecycle/026DH`, `fix/favorites-search-ui`, and `storage-poc/026CZ`.
- Branches with unique commits must not be deleted until their useful code, tests, workflows, and audit evidence have been migrated and verified on the correct active branch.
- Historical Actions runs remain attached to their original branch and exact commit SHA; they cannot be moved. Preserve their run URLs/SHA and record their test purpose/results in the appropriate canonical ledger.
- No branch deletion is recorded as completed by this inventory. Delete operations require a GitHub branch-ref DELETE capability and must be followed by a fresh branch-list verification.
