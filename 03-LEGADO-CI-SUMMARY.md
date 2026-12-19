## 1790 — Feed PILL paragraph-edge clearance into HTML StaticLayout reflow (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fae9421572a87acfa0904cf67bdbdfba79551422`。
- Ported the pinned HTML paragraph-edge step: the first request-fenced body measurement resolves PILL-only paragraph edges, the coordinator re-runs the body with those edges, and the HTML producer applies `LeadingMarginSpan.Standard(leftInset + rightInset)` before `StaticLayout`. The second source/layout map and paragraph-edge geometry must match the first pass before publication. UTF-16 text/source mapping remains unchanged.
- Fixed HTML paragraph identity so each actual newline-terminated paragraph receives its own paragraph number, and carried the next paragraph number into following body blocks. This prevents separate HTML paragraphs from being merged by the shared spacing resolver.
- Explicit horizontal-padding highlights inside HTML remain on WebView because their per-glyph ReplacementSpan advances are not yet ported. CSS, HTML metric highlights, image/ZhLayout/title-image metric parity, double-page/animations and API 28/35 rendering remain open. Added HTML measurement, paragraph identity, coordinator and source-contract regressions. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1789 — Fail closed for HTML highlight paragraph-edge spacing until HTML reflow is wired (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `226a04774e0599a1a371a024ed04f5e075b73912`。
- Upstream `TextChapterLayout.setTypeHtml` consumes `HighlightSpacing.paragraphEdges` by applying paragraph leading insets before `StaticLayout`. The current native HTML producer does not yet consume those edges; the post-measurement resolver alone cannot reproduce that reflow. The coordinator now rejects native publication for chapters containing HTML when body PILL/horizontal-padding highlights could require paragraph-edge spacing, retaining the existing WebView path rather than silently dropping the inset.
- Added a source contract regression proving the fallback guard precedes body measurement. This is a correctness guard, not HTML paragraph-edge implementation. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1788 — Match pinned per-cell highlight ink clearance and measured neighbour advances (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `1a73ac5ccf5a29675675e6329d8b82d6c0a071f6`。
- Follow-up source review replaced the initial radius-only estimate with the pinned per-cell ink-bound clearance calculation, including styled HTML paint state, PILL clearance, box minimums and Android 15 letter-spacing edge compensation. Neighbour traversal now uses the smaller of measured column advance and the matching paint-measured text width.
- Added Android instrumentation coverage distinguishing overlay-only padding (no layout/image inset) from reserveTextSpace padding (residual image clearance is applied), alongside the PILL and unchanged-geometry regressions.
- Source and tests are committed; tests NOT EXECUTED and compilation remains unverified. Full HTML paragraph insets/ParagraphEdge consumption and the other open pagination closure groups remain outstanding. No CI/workflow/build/APK/server/original APK/data action.

## Purpose

Concise status for the third-category pagination migration and its first-layer validation boundary; not a per-run CI ledger.

## Current status — record 1790

- Native measured-page Canvas reader is live-wired with request fencing, page progress/bookmark/read-aloud mapping and WebView fallback.
- Common HTML inline and complete MetricAffectingSpan paint state, BulletSpan/QuoteSpan decorations, superscript/subscript baselines, compatible non-metric custom-font highlights, line-local-to-page-local highlight drawing, and PILL-only rounded caps are retained.
- Body font-size, highlight letter-spacing and custom-font metric styles on plain StaticLayout text use a request-fenced second measurement pass; plain StaticLayout chapter titles now receive their own fenced metric-highlight remeasurement, with UTF-16 title-anchor equality checked before body measurement. Body source-map stability and source/book/body/title/highlight-markup and viewport lifecycle fences remain checked. Run widths preserve pinned API 35 letter-spacing edge compensation and review-marker semantics. Android regressions include title width/line height, body wrapping, indent, final page boundaries, read-aloud offsets and metric+PILL renderer support. Unit expectations cover combined/overlapping/separate metric+PILL ranges. NOT EXECUTED.
- Metric + PILL and explicit horizontal-padding highlights are admitted for supported plain StaticLayout text; PILL-only HTML paragraph edges now use a request-fenced second StaticLayout measurement with source-map/edge equality checks; explicit HTML horizontal-padding remains on WebView; reserveTextSpace uses per-glyph measured advances on a fenced second pass, while overlay-only padding expands ink-aware fill/decoration bounds without reflow. HTML/image/ZhLayout/title-image metric/padding, custom CSS, remaining HTML spans, double-page/animations and API 28/35 rendering remain open. Regression sources NOT EXECUTED; no CI/workflow/build/APK/server action.

## Record 1787

- Added a request-fenced post-measurement resolver for PILL/horizontal-padding clearance on adjacent image columns, preserving UTF-16/source-layout offsets. Android instrumentation regressions were added but NOT EXECUTED.
- This is a narrow closure only; HTML paragraph insets, full ParagraphEdge behavior and the remaining groups below are still open.

## Remaining pagination closure

Remaining explicit HTML horizontal-padding ReplacementSpan parity, HTML/image/ZhLayout/title-image metric and padding parity, custom CSS and remaining HTML span/font-provider parity, double-page layout, remaining page animations, API 28/35 rendering and authorized end-to-end validation. PILL-only HTML paragraph-edge reflow is implemented in record 1790 but remains unexecuted. Source presence is not validation evidence.
