# R3 source-rule root-cause fix 018 — `@@` default-mode dispatch

- Registration HEAD: `8128e6a40242f0c1b16cfc6aa8dad051939dd8dc`; implementation parent: `538fe0a8c7d340a9413020487fb0c605de7e015e`.
- Fixed upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Pinned source evidence:
  - `AnalyzeByJSoup.kt` blob `060cb745126aed3cf2fd9991a12ca11cb115fba7`: its `SourceRule` marks only `@CSS:` as explicit CSS; other input remains default mode.
  - `RuleAnalyzer.kt` at the fixed pin: `trim()` consumes leading `@` markers; default-mode `getStringList/getElements` splits nested selector steps on `@` and evaluates each step.
  - `AnalyzeRule.kt` blob `7591a026a072ac8a6fe4902add0795812fe0a0a6`: delegates to the mode-specific AnalyzeByJSoup path.
- Host root cause: `LegadoRuleExpressionDispatcher.toUpstreamCssRule` converted `@@...` into `@CSS:...`, changing the upstream default-mode chained grammar into explicit CSS direct-selector grammar.
- Implementation: strip the leading `@@` before invoking the pinned evaluator; preserve default mode. Explicit `@CSS:` remains unchanged.
- Regression coverage added:
  - scalar `@@a.highlight@span.text@text` compared to pinned `getStringList`;
  - collection `@@a.highlight@span.text` compared to pinned `getElementHtmlList`;
  - explicit `@CSS:` direct selector parity retained.
- Caller audit: dispatcher remains shared by search-result, book-info, TOC, chapter-content, selector runtime and Rhino rule-string paths; no caller-specific rewrite added.
- Scope: only dispatcher, its focused test, this note and the third-category overview. No network/TLS/WebView/UI/data behavior changed.
- Validation: pending exact-HEAD focused contract tests, full `:integration-contract:test`, Android app unit tests and Debug APK build. No pass is claimed until GitHub Actions logs/JUnit/artifacts are inspected.
- Status: IMPLEMENTED / VALIDATION PENDING. This is one confirmed parser root-cause fix, not a complete source-compatibility claim.


## Exact-HEAD GitHub validation update

- Run: `47645691326`
- Tested code HEAD: `ef2a8fde3a49d40fe3f10c780f1bb725836faf14`
- `:integration-contract:test`: SUCCESS.
- Third-category app unit suite: SUCCESS.
- Separate complete App JVM unit-test job: SUCCESS.
- Pinned Legado source verification, Android RuleAnalyzer classpath check, G2d stage-1 source manifest and compile probe: SUCCESS.
- At update time, API 28 CookieManager/WebView instrumentation was still running; API 35 instrumentation, large public-source E2E, Debug APK assembly and DEX verification were not yet complete.
- Status remains **IMPLEMENTED / PARTIALLY VALIDATED**. No complete Build/APK/API28/API35 or source-compatibility pass is claimed.
