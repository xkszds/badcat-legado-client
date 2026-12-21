## Purpose

第三类 Legado 运行时迁移与第一层验证边界摘要。此文件只保留第三类范围、当前源码记录和验证状态，不作为逐次 CI/提交流水账。

## Current status — third-category record 330

- 固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Third-category item 3 remains active: Rhino Java helper ABI, source-bound BaseSource, nested scope ownership, request lifecycle and cancellation. Record 307 routes `java.ajaxAll/ajaxTestAll` through the installed source-bound nested batch host and retains that host across source/navigation refreshes. Record 308 restores pinned `java.openUrl` online-import dispatch; record 309 forwards source identity/name/type into the confirmation flow and reconnects disable/delete actions; record 310 makes `java.cacheContent` call the active typed BatchContentContext directly; record 311 makes the source-aware URL confirmation activity internal-only so external apps cannot spoof source-management extras; record 312 wires BookSource deletion into every live Rhino runtime's source-state cleanup; record 313 corrects the frozen JVM return types for BaseSource and typed BatchContentContext; record 314 routes the actual source-catalog deletion button through SourceHelp and the live Rhino runtime invalidation registry; record 315 also clears the durable login store when no runtime instance is alive; record 316 directly clears durable source JS key/value preferences even when no runtime instance is alive; record 317 reconciles stale host-capability status descriptions with current production browser/verification/font/media wiring.
- Batch URL/body JavaScript is dispatched back to the owning Rhino caller thread while HTTP transport remains concurrent on IO workers. The production `sourceAjaxHostCall` callback remains disabled; all PoC-3 gates must pass before production activation. Video overlay/GSY/episode-selection parity belongs to fifth-category PPRule, not third-category item 3. Actual batch-context injection/persistence remains third-category item 5.
- Record 318 corrected the nested AnalyzeUrl Java helper binding; record 319 aligned child-scope defaults and request-local get/put. Record 320 propagates AnalyzeUrl's resolved baseUrl to URL-option JS/bodyJs through recursive and batch evaluators. Record 321's recursive baseUrl inheritance assumption was corrected by record 323 after inspecting pinned AnalyzeUrl/JsExtensions: URL-option/bodyJs receive the resolved instance baseUrl, but a new recursive java.ajax AnalyzeUrl is created from source and does not inherit that instance baseUrl. Record 322's timeout-aware dispatch remains, using the source rule request baseUrl. Record 324 fixes the production no-nested-host explicit-timeout path by routing it through the same adapter with callTimeout, and passes the active source-bound BaseSource into the optional nested host so WebView/header/navigation context is not lost. Focused regression sources are added but unexecuted. Production sourceAjaxHostCall remains disabled; PoC-3 remains NOT APPROVED. Records 325–326 correct and lock the pure-JS BookSource versus navigation-bound BaseSource identity split, and confirm the real pinned BaseSource/BookSource/JsExtensions dependency chain. Records 327–328 repair and contract-test the Kotlin delegation receiver loss across all source-sensitive overloads, including archive/font helpers. Record 329 corrects the file/archive capability inventory and adds CookieStore lifecycle regression sources; SharedPreferences remains the deliberate single cookie persistence owner and differs from pinned Room. Record 330 adds 10,000-entry and 64 MiB aggregate decompressed-output quotas for archive extraction and JS entry reads. These source/contract regressions remain unexecuted; native archive Android fixtures and actual process-death/WebView cookie lifecycle remain unverified. Production sourceAjaxHostCall remains disabled; PoC-3 remains NOT APPROVED.

## Unintended push-triggered CI runs — 2026-12-21

- Early sequential GitHub Contents API commits unintentionally triggered 13 push workflow runs: 9 Legado Stage 1 runs and 4 Android debug builds.
- Three runs completed with failure: `50687480269`, `50687628395`, `50687749383`. Ten runs completed with `cancelled`; none were manually cancelled by the assistant.
- Failure logs were not inspected. These runs were not authorized validation and are not treated as PoC-3 gate evidence or a pass. Later `[skip ci]` atomic commits produced no workflow runs.
- No further workflow was started or modified.

## First-layer validation boundary

Only after the entire third-category source migration is complete and explicitly authorized:
1. Current implemented-feature tests and contract tests.
2. Fixed-version Rhino dependency check and restricted Rhino host tests.
3. Third-category app unit tests.

Do not add unrelated tests, start full acceptance early, change workflow triggers, or run the first-layer workflow while third-category implementation remains open. After first-layer completion, the separately defined eight-category full acceptance is the next authorized stage.
