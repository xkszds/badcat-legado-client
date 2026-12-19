## Purpose

Concise status for the third-category pagination migration and its first-layer validation boundary; not a per-run CI ledger.

## Current status — record 1787

- Native measured-page Canvas reader is live-wired with request fencing, page progress/bookmark/read-aloud mapping and WebView fallback.
- Common HTML inline and complete MetricAffectingSpan paint state, BulletSpan/QuoteSpan decorations, superscript/subscript baselines, compatible non-metric custom-font highlights, line-local-to-page-local highlight drawing, and PILL-only rounded caps are retained.
- Body font-size, highlight letter-spacing and custom-font metric styles on plain StaticLayout text use a request-fenced second measurement pass; plain StaticLayout chapter titles now receive their own fenced metric-highlight remeasurement, with UTF-16 title-anchor equality checked before body measurement. Body source-map stability and source/book/body/title/highlight-markup and viewport lifecycle fences remain checked. Run widths preserve pinned API 35 letter-spacing edge compensation and review-marker semantics. Android regressions include title width/line height, body wrapping, indent, final page boundaries, read-aloud offsets and metric+PILL renderer support. Unit expectations cover combined/overlapping/separate metric+PILL ranges. NOT EXECUTED.
- Metric + PILL and explicit horizontal-padding highlights are admitted for supported plain StaticLayout text; reserveTextSpace uses per-glyph measured advances on a fenced second pass, while overlay-only padding expands ink-aware fill/decoration bounds without reflow. HTML/image/ZhLayout/title-image metric/padding, custom CSS, remaining HTML spans, double-page/animations and API 28/35 rendering remain open. Regression sources NOT EXECUTED; no CI/workflow/build/APK/server action.

## Record 1787

- Added a request-fenced post-measurement resolver for PILL/horizontal-padding clearance on adjacent image columns, preserving UTF-16/source-layout offsets. Android instrumentation regressions were added but NOT EXECUTED.
- This is a narrow closure only; HTML paragraph insets, full ParagraphEdge behavior and the remaining groups below are still open.

## Remaining pagination closure

Full HighlightSpacing paragraph-edge/HTML inset parity, HTML/image/ZhLayout/title-image metric and padding parity, custom CSS and remaining HTML span/font-provider parity, double-page layout, remaining page animations, API 28/35 rendering and authorized end-to-end validation. Source presence is not validation evidence.
