## Purpose

Concise status for the third-category pagination migration and its first-layer validation boundary; this is not a per-run CI ledger.

## Current status — record 1767

- Native measured-page Canvas reader is live-wired with request fencing and WebView fallback.
- Common HTML bold/italic/underline/strike-through/background-color, superscript/subscript baseline shift, and standard MetricAffectingSpan typeface runs now retain metadata through native measurement and Canvas drawing; Android regression sources added, NOT EXECUTED. Compatible persistent highlights render in Canvas. PILL fills, text-metric/horizontal-padding/custom-font styles and custom CSS remain on WebView until their exact geometry/layout support is complete.
- Unsupported highlight geometry falls back before native chapter measurement; renderer-level checks remain in place. Native layout requests now snapshot chapter blocks and paints before asynchronous execution. Regression sources NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server action.

## Remaining pagination closure

Full HighlightSpacing second-pass geometry/reflow, pill-cap metrics, text metrics and horizontal padding, custom font-provider parity, remaining HTML span styling (custom font-provider parity, relative baseline cases, margins/padding and custom spans), double-page layout, remaining page animations and authorized end-to-end validation. Source presence is not validation evidence.
