## Purpose

Concise status for the third-category pagination migration and its first-layer validation boundary; not a per-run CI ledger.

## Current status — record 1780

- Native measured-page Canvas reader is live-wired with request fencing, page progress/bookmark/read-aloud mapping and WebView fallback.
- Common HTML inline and complete MetricAffectingSpan paint state, BulletSpan/QuoteSpan decorations, superscript/subscript baselines, compatible non-metric custom-font highlights, line-local-to-page-local highlight drawing, and PILL-only rounded caps are retained.
- Body font-size, highlight letter-spacing and custom-font metric styles on plain StaticLayout text now use a request-fenced second measurement pass; source-map stability and source/book/body/title/highlight-markup and viewport lifecycle fences are checked. Run widths preserve pinned API 35 letter-spacing edge compensation and review-marker semantics. Android regressions cover wrapping, line height, indent, final page boundaries and read-aloud offsets. NOT EXECUTED.
- Metric + PILL, explicit horizontal-padding, title-image/HTML/image/ZhLayout metric highlights, custom CSS, remaining HTML spans, double-page/animations and API 28/35 rendering remain open. No CI/workflow/build/APK/server action.

## Remaining pagination closure

Full HighlightSpacing paragraph-neighbour/Insets/ParagraphEdge parity, explicit horizontal padding and metric+PILL geometry, metric-highlight support outside supported plain title/body StaticLayout, custom CSS and remaining HTML span/font-provider parity, double-page layout, remaining page animations, API 28/35 rendering and authorized end-to-end validation. Source presence is not validation evidence.
