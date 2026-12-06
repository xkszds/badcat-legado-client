# Task R3-SOURCE-HEADER-RULE-COMPAT-019 — audit and implementation record

## Pinned upstream contract

Source: `LegadoTeam/legado@app/src/main/java/io/legado/app/data/entities/BaseSource.kt` at `330e606c4d57e08adc056ff8ab7a4132c784da9a`.

The upstream `getHeaderMap(hasLoginHeader)` extracts a full inline `<js>...</js>` or `@js:` rule, evaluates it through the current source JS runtime, normalizes the result, parses a string map, catches ordinary evaluation/parse errors, rethrows coroutine cancellation, inserts `AppConfig.userAgent` if no User-Agent exists, and optionally merges login headers.

## Confirmed host defect

The original `SourceRequestFactory.parseHeaders` accepted only static JSON and returned `INVALID_SOURCE` for ordinary dynamic header rules. The API 35 80-source campaign had several failures with the diagnostic `Source header must be a JSON object with string values`.

## Implemented on exact HEAD

- Commit `fe44295c19542031536a5189203f60f0af6a8758`: added shared header resolver and contract tests.
- Commit `08d4675fe667a1ead62ffba308255ed734a45ccd`: wired the resolver into the shared reading `SourceHttpGateway` and source-specific gateway entry points.
- Standard reading requests now evaluate dynamic headers before transport, use the configured pinned-style default User-Agent, then pass through the existing case-insensitive header merge and CRLF/count/size validation.
- Existing `SourceLoginSessionRequestClient` remains responsible for same-domain login-header merge and login precedence.

## Important remaining gap

The direct Rhino Java helper request callbacks (`java.ajax`, `java.get`, `connect`, and timeout variants) run inside `RhinoSourceScriptRuntime.evaluate()` while the source mutex is held. They must not call `SourceScriptRuntime.evaluate()` recursively. A reentrant attempt was removed before validation. Dynamic header resolution in these callbacks requires evaluation in the already-active Rhino scope and is tracked separately as Task 021.

## Validation status

- Contract regression tests added for inline JS resolution, malformed-rule fallback, default User-Agent, cancellation propagation, and gateway application.
- Android Build Run ID: `47646648046`, exact code HEAD: `08d4675fe667a1ead62ffba308255ed734a45ccd`.
- Run was in progress when this record was written. No test, APK, DEX, API 28/35, or 80-source campaign result is claimed yet.
- Task status: **IN PROGRESS / NOT ACCEPTED**.
