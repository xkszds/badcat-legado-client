## 1768 — Keep native highlight decorations aligned with HTML font metrics (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c11eb4ba2e4fd75380828a6f591383923a88b5fa`。
- Follow-up call-chain review after 1767 found a real downstream omission: the HTML glyph renderer applied the retained Typeface and superscript/subscript baseline shift, but the persistent-highlight decoration renderer still measured/drew underline, strike and box runs with the base line paint. It also merged adjacent HTML columns with incompatible font metrics into one decoration run. Decoration drawing now uses the HTML run's Typeface/bold/italic state and shifted baseline; adjacent runs split when text size, typeface, bold/italic or baseline shift differ, and HTML/plain runs cannot be merged as if they shared metrics.
- Extended the native reader contract regression to guard the exact decoration paint and run-splitting path. Test NOT EXECUTED; compilation and visual verification remain unverified. This closes decoration parity for retained standard HTML run metrics only; full HighlightSpacing second-pass reflow, horizontal padding/PILL geometry and custom font-provider parity remain open. No CI/workflow/build/APK/server/original APK/data action.

## Purpose

Concise status for the third-category pagination migration and its first-layer validation boundary; this is not a per-run CI ledger.

## Current status — record 1767

- Native measured-page Canvas reader is live-wired with request fencing and WebView fallback.
- Common HTML bold/italic/underline/strike-through/background-color, superscript/subscript baseline shift, and standard MetricAffectingSpan typeface runs now retain metadata through native measurement and Canvas drawing, including highlight decoration metrics; regression sources added, NOT EXECUTED. Compatible persistent highlights render in Canvas. PILL fills, text-metric/horizontal-padding/custom-font styles and custom CSS remain on WebView until their exact geometry/layout support is complete.
- Unsupported highlight geometry falls back before native chapter measurement; renderer-level checks remain in place. Native layout requests now snapshot chapter blocks and paints before asynchronous execution. Regression sources NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server action.

## Remaining pagination closure

Full HighlightSpacing second-pass geometry/reflow, pill-cap metrics, text metrics and horizontal padding, custom font-provider parity, remaining HTML span styling (custom font-provider parity, relative baseline cases, margins/padding and custom spans), double-page layout, remaining page animations and authorized end-to-end validation. Source presence is not validation evidence.
