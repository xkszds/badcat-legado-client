# Reader CSS customization

The development reader exposes a local CSS profile editor from the reading controls. Profiles can be exported to a JSON file or imported through Android's document picker; imports are appended without overwriting existing profiles. Import files are limited to 24 MiB (the UTF-8 upper bound for an 8 MiB character-count profile), 100 profiles, and 120 child selectors per profile, with bounded field lengths. The reader renderer collects at most 12,000 enabled child-selector rules across all profiles (the combined 100 × 120 profile/rule maximum) and caps emitted CSS at 1,000,000 characters. Stored profile JSON is limited to 8 MiB: the editor rejects any save or import that would exceed this aggregate limit, and the renderer independently rejects oversized stored data without modifying it. Rules are applied in profile order and then child-selector list order; invalid selectors or empty/blocked declarations are skipped and do not consume the render budget. Imported selectors are syntax-validated before any profile is saved. The editor enforces the same profile/rule counts and rejects malformed selectors before saving. Profiles are stored on-device in the app's private preferences and are independent of book-source rules.

## Document structure

Chapter text is escaped and rendered as local HTML with JavaScript, file access, and content access disabled. The stable reader elements are:

- `.reader-root`: reader content wrapper
- `.reader-content`: chapter content container
- `.reader-paragraph`: each paragraph split from the parsed chapter text

Examples:

```css
.reader-content {
  font-family: serif;
}

.reader-paragraph {
  text-indent: 2em;
  line-height: 1.9;
}

.reader-paragraph:nth-child(2) {
  color: #666666;
  font-size: 20px;
}
```

Comma-separated selector groups are supported. Each group is scoped independently to the reader root, so a rule such as `.reader-paragraph, .reader-content` cannot accidentally apply its second selector outside the reader. Commas inside bracket values or functional selectors are not treated as group separators.

Enter the selector in the selector field and declarations (without braces) in the multiline CSS field. Unbalanced parentheses/brackets, unclosed quotes, and empty comma-separated selector groups are rejected instead of being passed to the WebView. The editor includes a local preview button that renders sample paragraphs with the current selector and CSS declarations (unsaved changes are previewed without applying them to the chapter). The profile manager can preview all rules in a profile together, preserving their saved order, so interacting selectors and cascade precedence can be checked before returning to the reader. It also includes quick-insert presets for the reader root, content container, all paragraphs, first paragraph, second paragraph, and last paragraph. Each child selector can have its own display name and note. Rules can be duplicated as a starting point for a related selector, then renamed and edited independently. Copying a child selector respects the per-profile 120-rule limit. The editor validates selector syntax and bounds declaration size; unsupported properties and active/external CSS values are discarded by the sanitizer. Entire profiles can also be duplicated; the copy receives a new ID and is disabled by default so it cannot unexpectedly change the reading page. A built-in default reading-style profile can be added without replacing existing profiles. The conflict checker reports identical selectors across enabled profiles; it is a duplicate-selector warning, not a complete CSS cascade or semantic-overlap analyzer. Rules can be moved up or down; their saved order controls the order in which matching declarations are emitted, so later matching declarations normally win when specificity is equal. The `.reader-root` selector targets the outer reader wrapper directly.

## Safety and current limits

- Only a bounded selector character set and a CSS property allowlist are accepted.
- External URLs, JavaScript, imports, and active content are not permitted in custom CSS.
- The renderer currently styles the normalized chapter text, not the source site's original DOM. It therefore exposes reader-generated paragraph/container selectors rather than every original website element.
- Complex selectors and arbitrary CSS at-rules are not supported.
- This feature changes the development reader's content presentation only; it does not alter the original Badcat APK.


Imported profiles preserve an explicit Boolean enabled flag; if that field is absent, the profile defaults to disabled to avoid unexpectedly activating incomplete backup data. Import also rejects fields whose JSON types are incorrect instead of coercing numbers or text into names, selectors, CSS declarations, enabled states, or rule collections.


## Source-provided CSS resources in the native reader

When the chapter's original HTML is measured by the native Canvas reader, embedded `<style>` imports and linked stylesheet imports are resolved in document order through the same Legado `AnalyzeUrl` request context (BookSource, Book and BookChapter). Relative font URLs in `@font-face` are resolved against the stylesheet response URL. Successfully loaded fonts are attached to the immutable layout input and used by the native Spanned text measurement and drawing path; the selected family/weight/italic variant is resolved before pagination so line breaks are measured with the same Typeface that is drawn.

The native CSS span bridge preserves numeric `font-weight` values from 100 through 900 in 100-step increments (including the common 500/800 weights) for custom `@font-face` and system families; `normal` and `bold` map to 400 and 700. Face matching keeps `normal`, `italic` and `oblique` distinct. An oblique face may declare the default 14deg angle or one bounded `deg` angle in [-30deg, 30deg]. Discrete oblique faces follow CSS Fonts 4 §5.2 directional matching: positive and negative requests mirror one another; at absolute requested angles of 11deg or more, larger same-direction angles are preferred first, while below 11deg smaller same-direction angles are preferred first. If no same-direction face is available, the native bridge uses a normal face with synthetic TextPaint skew, then an italic face if needed, and only then an opposite-direction oblique face. A 0deg request follows the non-negative below-11deg branch: positive oblique faces are tried from the smallest angle before synthetic normal, italic, and negative oblique fallback. Angle/style selection precedes CSS weight matching. A selected authored oblique face receives only the residual shear needed to reach the requested angle, avoiding double slant. Angle ranges, non-`deg` units and out-of-range values remain fail-closed. Font loading is bounded to 16 faces, 4 MiB per font, 8 MiB aggregate and a 15-second request timeout. A small source/book/resource/face cache avoids repeated downloads. The native path accepts font formats supported by Android's `Typeface.Builder`; local-only declarations, malformed rules, unsupported formats or failed resources fail closed with an explicit unsupported-content state rather than publishing pages with substituted metrics; the reader WebView fallback is retired. User-created CSS profiles remain a separate local styling layer and do not gain permission to fetch external resources.


## Native CSS line-breaking defaults

The native Canvas HTML path accepts explicit `word-break: normal` and `overflow-wrap: normal` as declarations of the platform's default line-breaking behavior. No transformation span is added; measured `StaticLayout` line breaks remain the source of truth for Canvas columns and UTF-16 source mapping. Non-default modes (`break-all`, `keep-all`, `anywhere`, `break-word`) remain fail-closed as unsupported native content.

## Native source CSS text metrics

Source-provided CSS `letter-spacing` is translated into a native MetricAffectingSpan before pagination. The implementation supports `normal`, unitless zero, signed `px`/`pt` and `em` lengths. Pixel/point values are converted using the resolved text size, while em values are retained directly; the measured HTML column snapshots carry the resulting TextPaint letterSpacing into Canvas drawing. This is separate from user-created profile CSS, whose sanitizer continues to use its own local property allowlist.


## Native source CSS line and character metrics

The native Spanned pipeline now maps source CSS `letter-spacing` (normal, zero, signed px/pt/em) into TextPaint's em spacing after font-size application. It also maps `line-height` (normal, unitless multiplier, percentage, em, px and pt) into a LineHeightSpan consumed by StaticLayout before measured page coordinates are published. These source-book CSS capabilities are separate from the local profile editor's sanitizer and do not permit external resource fetching from user-created profiles.


Native CSS metric inputs for font-size, letter-spacing and line-height are capped at 4096 (after parsing the authored numeric value); values outside the bound fail closed rather than publishing unsafe TextPaint/StaticLayout measurements.


Relative CSS font-size and line-height multipliers are capped at 16×, as is em-based letter spacing (±16em); absolute authored metric values remain bounded by the 4096 CSS metric ceiling. This prevents extreme finite values from creating runaway measured pages.


CSS `vertical-align:super` and `sub` use Android's metric-affecting baseline spans; `baseline` is accepted as a no-op. Other vertical-align modes remain fail-closed until their geometry can be represented accurately in the native line model.


The native @font-face resolver applies CSS Fonts 4 style matching before CSS weight matching. For a normal request, non-negative oblique faces are checked in ascending angle order, followed by normal, italic, and then negative oblique faces (closest to zero first). For an italic request, an authored italic face wins; when absent, positive oblique faces at or above 11deg are checked in ascending order, then positive angles below 11deg in descending order, followed by normal and non-positive oblique faces. For an oblique request, the directional 11deg rules below apply; an authored oblique:0deg face remains distinct from the normal face for nonzero requests. When normal or italic matching selects an authored oblique face, the resolver preserves that face instead of rebuilding it as a synthetic normal/italic Typeface. After the style stage is selected, weight matching follows CSS order: for requested 100–300 it searches lower weights first, for 400–500 it searches upward to 500 then downward then above 500, and for 600–900 it searches higher weights first. The requested weight is then applied through Typeface.create.

## Native CSS font-family fallback lists

When a descendant overrides only `font-family` while inheriting an oblique `font-style`, HTML normalization carries the inherited oblique angle into that descendant's native CSS span. This lets the new family select its own matching oblique `@font-face` (or synthesize the inherited angle) instead of accidentally selecting its normal face and reusing only the parent's paint skew.
 
The native HTML Spanned parser preserves the order of comma-separated CSS font families, including quoted family names that contain commas. It selects the first loaded source `@font-face` family or supported Android generic family; `system-ui` maps to `sans-serif`. Malformed lists or lists with no supported candidate fail closed rather than silently selecting an unrelated face; no reader WebView fallback is available.


The @font-face descriptor parser uses the same quote/escape-aware comment scanner as the native CSS parser. Comment markers inside quoted font-family and URL values are preserved, while malformed comments fail closed.


Native source CSS supports `font-variant` and `font-variant-caps` for `normal`, `small-caps`, `all-small-caps`, `petite-caps`, `all-petite-caps`, `unicase`, and `titling-caps`, mapped to the OpenType `smcp`, `c2sc`, `pcap`, `c2pc`, `unic`, and `titl` features on measured TextPaint. `normal` clears the caps feature. The native path rejects rules that combine a caps variant with `font-feature-settings` because this bounded native cascade does not yet merge those independent properties; other shorthand combinations remain unsupported in the native projection.


The CSS parser treats `line-height:normal` as a supported no-op: it does not add a LineHeightSpan and leaves Android's default line metrics intact.


External source CSS now uses the first nonblank HTML `<base href>` (resolved through Legado AnalyzeUrl with the BookSource/Book/BookChapter context) as the base for linked stylesheets, inline `@import`, and inline `@font-face` URLs. Only HTTP(S) base URLs are accepted; invalid schemes fail closed as unsupported native content.

## Native CSS text-decoration lines

The native Spanned-to-Canvas path accepts the `text-decoration-line` longhand for `underline`, `overline`, and `line-through`, including supported combinations and `none`. The longhand uses the same measured HTML column flags and Canvas decoration painter as the existing `text-decoration` shorthand; it does not change glyph metrics, wrapping, or UTF-16/source-layout offsets. Unsupported line tokens (including `blink`, spelling/grammar markers, duplicate tokens, or `none` mixed with another token) remain fail-closed. The `text-decoration` shorthand still resets the color/style/thickness longhands, while a later `text-decoration-line` declaration replaces only the line selection.

## Native CSS text-shadow

The native Spanned-to-Canvas path supports one bounded shadow layer: two offsets, optional non-negative blur, and optional color/currentColor. Lengths accept bounded `px`, `pt`, and `em` values (unitless zero is also accepted). `em` values are resolved against each measured text run's computed font size, so an inherited shadow scales with a descendant's font size; `currentColor` is resolved against that text run's color. Multiple shadow layers, `rem`, `calc()`, `var()`, and unsupported color syntax remain unsupported in the native projection.

## Native CSS text-decoration-thickness

The native Spanned-to-Canvas path accepts `auto`, unitless zero, bounded `px`/`pt`, percentages, and `em` values. Relative `em`/percentage thickness is resolved against the font size of the element that originates the decoration; the resulting stroke remains constant across descendant boxes even when their font sizes differ. The measured producer resolves the owner element's font size from the font-size spans covering the complete decoration range, rather than using each child column's font size. Unsupported units such as `rem`, `calc()`, and `var()` remain unsupported in the native projection. This follows [CSS Text Decoration Module Level 4](https://www.w3.org/TR/css-text-decor-4/#text-decoration-thickness-property).

## Native CSS text-underline-offset

The native Spanned-to-Canvas bridge supports `text-underline-offset` values `auto`, unitless zero, signed `px`/`pt`, `em`, and percentages. Absolute units are density-aware; `em` and percentages are resolved against the actual measured run font size, after font-size and inherited Typeface metrics are applied. Positive values move only the underline away from the baseline; negative values move it toward the glyphs. The offset marker does not affect glyph measurement, wrapping, strike-through/overline placement, or UTF-16/source-layout coordinates. `from-font`, `calc()`, nonzero unitless values, and values beyond the bounded metric/relative-scale limits remain fail-closed.

## Native pagination support for user CSS profiles

Enabled profiles now enter the native `<usehtml>` Spanned pipeline when every active declaration is supported by the Canvas model. In addition to text spans, the native subset measures block `margin-left` + `padding-left` as per-line leading inset, `margin-right` + `padding-right` as per-line trailing inset, and top/bottom margins and padding as first/last-line vertical spacing. The `margin` and `padding` shorthands accept one to four bounded non-negative `px`/`pt` or zero values (including zero `0%`) and expand in CSS top/right/bottom/left order; each shorthand resets all four sides at its declaration position, and later longhands override their respective side. Only block elements are supported. Inline use, nonzero percentages, negative/relative units, more than four shorthand values, width/height, borders, display/flex and other unmodeled box properties fail closed to WebView. The measured producer uses StaticLayout's per-line right-indent array for trailing inset while preserving the existing LeadingMarginSpan left inset. Vertical values retain the bounded first/last-line spacing model; browser margin collapsing is not implemented. Ambiguous span ranges or incompatible layout combinations continue to fail closed.

Profile selectors are projected from the WebView `.reader-root` scope to the isolated HTML fragment. CSS is passed as a separate immutable parser input, not injected into source markup, so source-map offsets remain stable. Ordinary TEXT blocks with active user CSS are wrapped in the same `.reader-root > .reader-content > .reader-paragraph` ancestry as the WebView document and measured by the native HTML Spanned producer. Text characters are escaped, planned image tags are retained as ImageSpans, and a source/layout map is accepted only when every original UTF-16 character and image placeholder aligns exactly. The generated paragraph baseline carries the reader's line-spacing and indentation settings; saved profile rules are applied afterward in normal cascade order. Mixed TEXT + <usehtml> chapters can use native CSS when their complete layout is representable. Unsupported CSS, unresolvable images, or any text/source-map mismatch still keep the whole chapter on WebView; native support is not claimed for arbitrary original-site DOM or unmodeled CSS.


Native @font-face accepts the Canvas font bridge descriptors `font-family`, `src`, `font-weight`, and `font-style`, plus standard `font-display` values because native layout waits for the selected face before publishing pages. Oblique faces may declare the default 14deg or one explicit angle from -30deg through 30deg. Matching follows CSS Fonts 4 §5.2 directional face search rather than absolute nearest-angle distance: positive and negative requests mirror one another; at absolute requested angles of 11deg or more, larger same-direction angles are preferred first, while below 11deg smaller same-direction angles are preferred first. A 0deg request follows the non-negative below-11deg branch. For a nonzero oblique request, an authored `oblique:0deg` face is not treated as the normal face used for synthetic skew; it remains in the non-positive oblique fallback stage. A selected authored oblique face receives only the residual TextPaint shear needed to reach the requested CSS angle; an exact-angle face receives no additional skew. Descriptors that change character coverage or glyph metrics (including `unicode-range`, `font-stretch`, `font-feature-settings`, `font-variation-settings`, `size-adjust`, and ascent/descent overrides) remain unsupported in the native projection.


Ordinary stylesheet/inline declarations support `font-style: normal`, `italic`, and synthetic `oblique` (default 14deg or one explicit `deg` angle from -30deg through 30deg). Oblique remains distinct from italic and is rendered with the native Canvas `TextPaint.textSkewX` transform; unsupported units, angle ranges, and multi-angle syntax remain fail-closed. The same bounded angle model is used for `@font-face` oblique descriptors; when the closest available face does not exactly match the requested angle, the native span applies the residual shear rather than silently rendering the face's angle unchanged.



## CSS declaration priority
Reader CSS profiles accept a terminal priority marker in both compact `!important` and whitespace-separated `! important` forms (case-insensitive). The profile sanitizer removes the marker before checking the property's bounded native value, then preserves it in normalized CSS. The same declaration is retained in the WebView preview and in the native CSS projection; the HTML parser then applies it through the stylesheet/inline cascade. Important declarations outrank normal declarations regardless of selector specificity; among important author declarations, selector specificity and source order still apply, and inline important style wins over stylesheet important style. The marker is recognized only at the end of a declaration; unsafe or unsupported property values remain rejected and produce an explicit unsupported-content state.


## Native CSS text-indent hanging

- `text-indent: <px|pt|em|%> hanging` is supported by the Canvas HTML pipeline. The first formatted line remains flush and subsequent lines receive the indent; relative `em` uses the effective element font size and percentages use the HTML content width.
- The `hanging` flag may precede or follow the single supported length. `each-line`, duplicate flags, and unsupported/oversized values remain unsupported by the Canvas projection.


## Native CSS white-space support

- The Canvas HTML pipeline accepts the explicit CSS value `white-space: normal`. It uses the same source-mapped HTML whitespace collapse as the default reader document, including ASCII spaces, tabs, CR/LF and form-feed; non-breaking spaces remain significant.
- `white-space: pre`, `pre-wrap`, and `pre-line` are native: `pre` preserves spaces/tabs/form-feed and explicit line breaks without automatic wrapping when each no-wrap run fits the bounded widened layout; `pre-wrap` preserves whitespace while allowing wrapping; `pre-line` preserves explicit line breaks while collapsing space runs. HTML `<pre>` uses the UA `white-space: pre` default and follows the same fit gate. `tab-size` accepts 1–32 spaces.
- `nowrap` is native only when all visible text runs can be measured on one line within the bounded layout; mixed or overflowing RTL runs fail closed. `break-spaces` is supported only for isolated interior U+0020 spaces that do not fall at automatic line boundaries; consecutive/leading/trailing spaces, tabs/form-feed, or wrapping after a preserved space fail closed.


## Native Canvas box insets

The native projection and Spanned parser share a 4096 CSS-unit ceiling for absolute px/pt box insets. One-to-four-value margin/padding shorthands expand in top/right/bottom/left order. Nonzero percentages, negative values, relative units, unsupported functions, and inline box geometry fail closed as unsupported native content; even a shorthand with a zero right side is rejected on inline elements when its other sides would create block geometry.
