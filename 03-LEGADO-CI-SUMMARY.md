## 1778 — Fence MetricAffectingSpan measure/draw divergence and correct locale run grouping (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ba01705959d72e67518e401d50fe84c953faabad`。
- Final source review found two issues: the native HTML producer captured only MetricAffectingSpan draw state without checking that StaticLayout's measure state matched it, and LocaleList was duplicated in one run comparator but omitted from decoration-run grouping. The producer now captures measure and draw TextPaint independently and fails closed to WebView when any retained metric/shaping property differs; locale is compared exactly once in both run-grouping paths. The superscript fill regression fixture was also corrected to avoid overlapping duplicate columns.
- Added an Android regression for deliberately divergent measure/draw spans and strengthened reader contract assertions. Tests NOT EXECUTED; compilation and API 28/35 verification remain unverified. HighlightSpacing second-pass reflow, explicit horizontal padding, metric-changing highlight styles, custom CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1777 — Preserve LocaleSpan/TextPaint textLocales through native HTML measurement and drawing (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `937404e6690eb9a20843c6adf019c8a8300122f4`。
- HTML MetricAffectingSpan capture previously omitted TextPaint.textLocales. LocaleSpan could therefore measure with one language shaping context and be drawn with the device default locale. The immutable HTML column now retains LocaleList, and both the Canvas reader and highlight ink-measurement path restore it; run grouping also treats locale changes as distinct metrics.
- Extended the custom MetricAffectingSpan Android regression to set/assert a non-default locale and added reader contract assertions. Tests NOT EXECUTED; compilation and API 28/35 verification remain unverified. HighlightSpacing second-pass reflow, explicit horizontal padding, metric-changing highlight styles, custom CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1776 — Apply HTML superscript/subscript baseline shift to native highlight fill geometry (SOURCE + ANDROID PIXEL REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `8e797276e44d8618e2806ddccfe7b208b7899b66`。
- Follow-up rendering audit found HTML columns already moved glyphs and underline/box decorations by `baselineShiftPx`, but fill bands still used the unshifted line baseline. Superscript/subscript highlights therefore painted at the wrong vertical position. Fill-band measurement now includes the first run column's captured baseline shift, which also feeds PILL ink/cap clearance.
- Added an Android pixel regression for a superscript-like HTML column using BASELINE fill. Test NOT EXECUTED; compilation and API 28/35 visual verification remain unverified. Full HighlightSpacing second-pass reflow, explicit horizontal padding, metric-changing highlight styles, custom CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1775 — Fail closed for HTML CSS that the native parser cannot reproduce (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c4979e5d8d932dd686c90cf8dd0a04344e2b7e7d`。
- The native HTML path uses Android Spanned/StaticLayout but does not implement arbitrary inline CSS, embedded stylesheets or class/id selector resolution. It previously could publish a native page after silently dropping these CSS declarations. The producer now detects style blocks, linked stylesheets and class/id/style attributes before measurement and returns a non-publishable result so the live reader retains the WebView rendering for that chapter.
- Added Android regressions for inline style, class selector and linked stylesheet cases. Tests NOT EXECUTED; compilation and API 28/35 visual verification remain unverified. This is a fail-closed correctness guard, not native CSS support. HighlightSpacing second-pass reflow, explicit horizontal padding, metric-changing highlights, full CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1774 — Port upstream rounded PILL fill caps into the native highlight renderer (SOURCE + ANDROID/UNIT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a64181e19d85ace497ce43d2484844df5af3abaa`。
- Ported the pinned `TextLine.drawHighlightFills` capsule geometry: derive padding from the measured fill band, compute left/right ink-aware cap radii with `HighlightGeometry.pillRadiusX`, clip caps against adjacent non-text columns, and draw in page-local coordinates. Both the early markup gate and renderer support gate now allow PILL styles without explicit horizontal padding or metric-changing spans.
- Added native compatibility and Android pixel regressions for rounded caps. Tests NOT EXECUTED; compilation and visual/API 28/35 verification remain unverified. The full HighlightSpacing second pass, explicit horizontal padding, metric-changing highlight styles, custom CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1773 — Translate native highlight geometry from line-local to page-local coordinates (SOURCE + ANDROID PIXEL REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `a6bb08d525da04c0e3595df7ddeac1d390b46f21`。
- A renderer coordinate audit found `HighlightGeometry.fillBand`, `drawEmphasis` and `drawRun` consume line-local Y coordinates, while the Canvas host draws directly in page-local coordinates. The old code therefore placed fill bands, emphasis marks and box bounds at the wrong vertical position on every non-first line. Fill bands now compute against baseline minus line top and add the page offset; emphasis and underline/strike/box drawing translate the Canvas to the measured line origin and use local baseline/height.
- Added Android pixel regressions for fill, box and emphasis placement on a line starting below page origin. Tests NOT EXECUTED; compilation and visual/API 28/35 verification remain unverified. HighlightSpacing second-pass reflow, PILL/horizontal-padding geometry, metric-changing highlight styles, custom CSS, remaining HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1772 — Render HTML BulletSpan and QuoteSpan through immutable page-line decorations (SOURCE + ANDROID/UNIT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `d5e74772d18a447106142a23fbf5448aca028287`。
- Replaced the temporary 1771 fallback for standard HTML list/blockquote spans with actual measured decorations: the HTML producer derives bullet center/radius and quote stripe bounds from StaticLayout line geometry and pinned Android span metrics; immutable decorations travel through measured-line input, page-local assembly and the live Canvas reader. Unknown LeadingMarginSpan, LineBackgroundSpan and ReplacementSpan types still fail closed, so unsupported decorations cannot silently vanish.
- Added Android list/blockquote production regressions, page-local coordinate assembly regression and reader draw-contract assertions. Tests NOT EXECUTED; compilation and visual/API 28/35 verification remain unverified. HighlightSpacing second-pass reflow, PILL/horizontal-padding geometry, metric-changing highlight styles, custom CSS, other unsupported HTML spans, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1771 — Fail closed for HTML paragraph spans not drawn by the native Canvas host (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b1abd7ebfa226b5b726efc462d8bd754e7fb3e21`。
- Call-chain audit found StaticLayout honored HTML BulletSpan/QuoteSpan and other paragraph drawing spans, but the native column model retained only glyph columns; publishing those chapters silently omitted bullets, quote stripes and line backgrounds. The HTML producer now rejects unsupported non-standard LeadingMarginSpan, LineBackgroundSpan and unknown ReplacementSpan before creating a publishable native layout. Standard leading-margin geometry remains measured by StaticLayout; known image/button/horizontal-rule replacement spans retain their dedicated producers. The live coordinator therefore keeps these unsupported chapters on the established WebView fallback.
- Added Android regressions for unordered-list and blockquote HTML. Tests NOT EXECUTED; compilation and API 28/35 rendering remain unverified. This is a correctness guard, not a claim that native list/quote drawing is implemented. HighlightSpacing second-pass reflow, PILL/horizontal-padding geometry, metric-changing highlight styles, custom CSS, remaining HTML span drawing, double-page layout and page animations remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1770 — Preserve complete MetricAffectingSpan paint state in native HTML columns (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `41c58981de8ed639f4ab224fcb9cddd52d1ff8d8`。
- The native HTML producer previously retained only text size, typeface and baseline shift from MetricAffectingSpan, while StaticLayout measured the complete styled paint. Canvas therefore lost textScaleX, textSkewX, letterSpacing, fake-bold, font-feature and font-variation state for custom/extended metric spans. The producer now applies each run's MetricAffectingSpan set once to a private TextPaint snapshot, stores all shaping/draw properties on the immutable HTML column, and the Canvas glyph/highlight-decoration paths consume and compare those exact values. The follow-up source audit also found the renderer's sameBaseTextMetrics call had no definition; added the metric-aware implementation rather than leaving a latent compile failure.
- Added an Android regression that injects a custom MetricAffectingSpan and asserts the complete paint state survives into measured columns, plus reader contract guards. Tests NOT EXECUTED; compilation and API 28/35 visual verification remain unverified. This does not close HighlightSpacing second-pass reflow, PILL/horizontal-padding geometry, metric-changing persistent highlights, custom CSS, unsupported HTML spans, double-page layout or page animations. No CI/workflow/build/APK/server/original APK/data action.

## 1769 — Route compatible custom-font highlights through the pinned native font provider (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c869835c749213828fa7924d3ff8b3e504cd8d2a`。
- Call-chain review found both the early Activity markup gate and renderer support predicate rejected every non-empty `resolvedFontPath`, despite the pinned `HighlightDraw.obtainTextPaint()` path resolving `ChapterProvider.getHighlightTypeface()` and preserving the original text advance when the font does not change layout metrics. Compatible custom-font persistent highlights therefore never reached the native path. The gates now allow non-metric custom-font styles; decoration runs use the same pinned styled-paint helper for font metrics and split when font path/bold/italic differs.
- Added markup and native-renderer contract regressions for custom-font compatibility and decoration paint reuse. Tests NOT EXECUTED; compilation and visual/API 28/35 verification remain unverified. This closes only compatible persistent-highlight fontPath rendering; HighlightSpacing reflow, PILL/horizontal-padding geometry, metric-changing styles, custom CSS and remaining HTML custom-font behavior remain open. No CI/workflow/build/APK/server/original APK/data action.

## 1768 — Keep native highlight decorations aligned with HTML font metrics (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-19；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c11eb4ba2e4fd75380828a6f591383923a88b5fa`。
- Follow-up call-chain review after 1767 found a real downstream omission: the HTML glyph renderer applied the retained Typeface and superscript/subscript baseline shift, but the persistent-highlight decoration renderer still measured/drew underline, strike and box runs with the base line paint. It also merged adjacent HTML columns with incompatible font metrics into one decoration run. Decoration drawing now uses the HTML run's Typeface/bold/italic state and shifted baseline; adjacent runs split when text size, typeface, bold/italic or baseline shift differ, and HTML/plain runs cannot be merged as if they shared metrics.
- Extended the native reader contract regression to guard the exact decoration paint and run-splitting path. Test NOT EXECUTED; compilation and visual verification remain unverified. This closes decoration parity for retained standard HTML run metrics only; full HighlightSpacing second-pass reflow, horizontal padding/PILL geometry and custom font-provider parity remain open. No CI/workflow/build/APK/server/original APK/data action.

## Purpose

Concise status for the third-category pagination migration and its first-layer validation boundary; this is not a per-run CI ledger.

## Current status — record 1778

- Native measured-page Canvas reader is live-wired with request fencing and WebView fallback.
- Common HTML inline and complete MetricAffectingSpan paint state, including LocaleList, flow into Canvas; measure/draw metric divergence now fails closed. Compatible persistent-highlight custom fontPath uses the pinned provider. Standard BulletSpan/QuoteSpan render as immutable page-line decorations. Highlight geometry uses page-correct coordinates and default PILL fills use ink-aware rounded caps. Unsupported HTML CSS fails closed to WebView. Regression sources added, NOT EXECUTED. Explicit padding/metric-changing styles and custom CSS remain on WebView.
- Unsupported highlight geometry falls back before native chapter measurement; renderer-level checks remain in place. Native layout requests now snapshot chapter blocks and paints before asynchronous execution. Regression sources NOT EXECUTED; compilation/runtime unverified. No CI/workflow/build/APK/server action.

## Remaining pagination closure

Full HighlightSpacing second-pass geometry/reflow, explicit horizontal padding, metric-changing highlight styles, custom CSS and remaining HTML span/font-provider parity, double-page layout, remaining page animations, API 28/35 rendering and authorized end-to-end validation. Source presence is not validation evidence.
