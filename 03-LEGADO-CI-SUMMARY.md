## 1818 — Include PILL-only ranges in punctuation-aware native neighbour advances (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；基于 main `2f923a30661b6e2913affe7c82a19e601ae355e6`。
- Final review found record 1813's native paragraph advance prepass was gated only by explicit `resolvedHorizontalPadding`. Pinned `needsSpacing` also includes overlay-only PILL ranges, so those ranges still used `Paint.measureText` and could miss punctuation-compressed residual image clearance.
- The prepass now runs for every paragraph containing any `needsSpacing` style, including PILL-only overlays. Added a PILL-only regression with adjacent full-width punctuation and an image placeholder. Test NOT EXECUTED; no CI/workflow/APK/server/original APK/data action.

## 1817 — Guard concurrent page turns and clear native readiness on unsupported animation fallback (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；基于 main `1d48579e96078bdfd9bbea8b04cc23c25ff7b4c0`。
- Follow-up review found two lifecycle hazards in 1816: a second programmatic page request could overlap an active animator, and the WebView fallback left `nativePageReady` true, allowing paragraph-mode exit to reactivate a native view for unsupported simulation/scroll modes.
- Navigation now rejects overlapping transitions; unsupported-mode fallback clears native readiness, offset table and native layout result before exposing WebView. Added a contract assertion for this state reset. Test NOT EXECUTED; no CI/workflow/APK/server/original APK/data action.

## 1816 — Native cover/slide/no-animation page transitions; explicit fallback for simulation/scroll (SOURCE + GEOMETRY REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ed238e8f1f5853fbc664d6734c488c1ee3524485`。
- The native measured-page view previously changed pages immediately for every stored `PageAnim` value. It now receives the persisted book page-animation mode and implements pinned horizontal cover/slide transitions with finger tracking, 300 ms proportional settle animation, cover-edge shadow, adjacent-page image prefetch, and an 8 MiB bitmap LRU. `noAnim` remains immediate.
- Simulation and continuous-scroll modes are deliberately not presented as native-supported: `SourceChapterActivity` leaves the existing WebView reader visible for those modes rather than silently substituting an incorrect animation. The native view is selected only for cover/slide/no-animation.
- Added pure geometry tests for cover/slide forward/backward offsets and a contract for the explicit fallback. Tests NOT EXECUTED; Android compilation/device verification pending. No CI/workflow/APK/server/original APK/data action.

## 1815 — Apply paragraph-edge highlight spacing to title pages and title review columns (SOURCE + REGRESSION SOURCES ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `f02ff3fd1422f9d59f4d5284883ec87fbac67b33`。
- The coordinator previously resolved `HighlightSpacing` only for `mappedBodyHighlights`; title highlights were drawn but title-image adjacency and paragraph-end title ReviewColumn gaps were not passed through the same measured spacing path.
- Resolve title ranges from the same request-fenced source/layout map after the final title metric pass, apply the measured title columns, and merge title paragraph edges with body edges before the assembler. The existing assembler → ReviewColumnProducer handoff now covers both title and body paragraphs, including title image placeholders and title review counts. No global reader cursor/config reads.
- Added title paragraph-end review geometry and coordinator handoff regressions. Tests NOT EXECUTED; compilation/device verification pending. No CI/workflow/APK/server/original APK/data action.

## 1814 — Preserve upstream review-column gap after highlighted paragraph edges (SOURCE + REGRESSION SOURCES ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `b3ba896577ca0f00b846cc5ecf95992fd2f4f028`。
- Pinned `HighlightSpacing.resolve` adds the residual highlight padding to the paragraph's trailing `Insets.after` when a PILL/explicit-padding run reaches a paragraph end with a review column. The native pipeline previously computed `ParagraphEdge` and `ReviewColumn` independently, so the review icon could touch or overlap the highlight capsule.
- Extended the immutable paragraph edge with its paragraph number and residual review gap, calculated from the same measured trailing-cell advances (including record 1813 punctuation compression). Passed the edge snapshot through the coordinator and chapter assembler; the review producer applies the gap only to a paragraph-ending line with an actual review count. No global ChapterProvider/ReadBookConfig reads were added.
- Added Android spacing and JVM review-column regressions plus a coordinator/assembler handoff contract. Tests NOT EXECUTED; compilation/device verification pending. No CI/workflow/APK/server/original APK/data action.

## 1813 — Match pinned punctuation-compressed paragraph advances in native highlight/image clearance (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `32bee4c5f12b13e9c174bda683868275c1f56817`。
- Pinned `HighlightSpacing.resolve` measures paragraph-native advances with `getTextWidthsCompat` and `PunctuationCompressor` under the active punctuation mode before traversing neighbours. The native resolver previously relied only on measured column bounds / `Paint.measureText`, which could overestimate the residual distance across compressed full-width punctuation and leave an adjacent image without the required highlight clearance.
- Passed the immutable request's `punctuationMode` into all spacing passes; native text advances are now measured per paragraph/base font size with the pinned punctuation compressor. HTML continues to use its measured StaticLayout advance, and metric-changing text continues to use its second-pass measured width. No global `ReadBookConfig` or `ChapterProvider` reads were added.
- Added an Android regression proving adjacent punctuation compression changes the remaining image inset without changing chapter UTF-16 positions. Test NOT EXECUTED; compilation/device verification pending. No CI/workflow/APK/server/original APK/data action.

## 1812 — Propagate per-book scroll-page animation semantics into native image layout (SOURCE + ACTIVITY CONTRACT UPDATED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0223c08d338a3352b6b338345f5413b0c3cd18bc`。
- Pinned `TextChapterLayout` captures `book.getPageAnim()` and checks `PageAnim.scrollPageAnim` when laying out FULL images: scroll-page mode must not force the page break/clipping used by other page-turn modes. The native title/body producers already accept this immutable request flag, but `SourceBookActivity` omitted it, so every book silently used the default `false`. The live Activity now passes the resolved book's own page-animation setting into the same request-fenced layout pipeline.
- Added a reader Activity contract assertion for the real call-site handoff. This closes the image-layout semantic mismatch only; native animated page-turn rendering (cover/slide/simulation/scroll) and double-page presentation remain separate open reader work. Tests NOT EXECUTED; no Gradle/CI/APK/device verification.

当前状态：第三类独立分页迁移继续推进；1812 已把书籍级 scrollPageAnim 传入原生图片分页测量调用链。源码/契约已更新，未执行 Gradle、CI、APK 或设备验收；不得据此宣称页面翻页动画已完成。

## 1811 — Clamp inline review-badge scale to the pinned 50–200% range (SOURCE + ANDROID REGRESSION UPDATED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `784c5b61c015ca2ce076c43a4a22522c950c5aa5`。
- `ChapterProvider.getReviewHeight` clamps the configured review scale to 50–200%. Applied the same clamp when producing inline image review-badge geometry for body, HTML and title images; previously those paths multiplied by the raw setting while ordinary ReviewColumns used the clamped value.
- Updated the Android producer regression to verify a 250% input is rendered at the upstream 200% cap. Tests NOT EXECUTED; compilation/device verification remains pending.

## 1810 — Capture and apply upstream review-icon paint color (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5815977b303d43d48a8cf9959812921e70e97ab2`。
- Pinned `ChapterProvider.upStyle` applies `ReadBookConfig.reviewIconColor`, otherwise lightens the content color in night mode or darkens it in day mode; fallback review text is 45% of body text size and centered. The native renderer previously used its generic text color. Captured the resolved review color in the immutable style snapshot and applies it to both normal and inline-image fallback badges.
- Added a reader Activity contract assertion for the snapshot-to-view color handoff. Tests NOT EXECUTED; compilation/device verification remains pending.

## 1809 — Match upstream review-icon maximum page-width ratio (SOURCE + CONTRACT REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0b4f1092df04d2864cb1d258184f042a12a894cd`。
- The final comparison of `ChapterProvider.getReviewWidth` showed the native Activity snapshot used a 0.2 page-width cap while pinned upstream uses `reviewIconMaxPageWidthRatio = 0.5f`. Corrected the captured style input so both normal ReviewColumns and inline image review badges receive upstream-sized geometry.
- Added an Activity contract assertion for the pinned 0.5 ratio. Tests NOT EXECUTED; compilation/device verification remains pending.

## 1808 — Render the captured Legado review SVG in the native Canvas reader (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `c91b2d2023d537cf06ed64dfbd533ac4217b917a`。
- Completed the review-icon rendering path that had remained a fallback-only port: the immutable layout input already captured the review SVG template and aspect ratio, but the native view passed `null` to every ReviewColumn draw. The Activity now publishes those captured values with the measured chapter.
- Added a bounded 1 MiB bitmap LRU keyed by count and requested dimensions, uses the pinned `{{count}}` replacement and rejects unsupported aspect ratios / invalid SVG just as upstream does. Both ordinary chapter ReviewColumns and image-option reviewCount badges use the cache; the existing vector/text fallback remains when SVG is absent or invalid. No global ReadBookConfig or ChapterProvider reads were introduced.
- Added Android SVG cache/render regressions and updated reader/Activity contract tests for the live snapshot-to-Canvas call chain. Tests NOT EXECUTED; compilation and device rendering unverified. No CI/workflow/APK/server/original APK/data action.

## 1807 — Restrict image reviewCount to the explicit upstream URL style option (SOURCE + JVM REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fb609932d88253287b5c5a7de628ddbfc198a70a`。
- A second pass over pinned `parseImageReviewOption(src, click)` found that it inspects the literal URL-option `style`, not the effective style inferred from global settings or small-image defaults. Tightened body, HTML and title parsing so only explicit exact `text`/`TEXT` options can activate `reviewCount`; inferred inline style and mixed-case style cannot.
- Extended the JVM regression for a small image whose effective style defaults to `text` but whose URL options omit `style`; it must remain an ordinary image. Tests NOT EXECUTED; compilation unverified. No CI/workflow/APK/server/original APK/data action.

## 1806 — Port image reviewCount badges through the native reader image-column pipeline (SOURCE + REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `bcf836e9c69b12125c0534d69a0f0435e23d8368`。
- Compared pinned `ImageColumn.parseImageReviewOption` and `ImageColumn.draw`: only exact per-image `text`/`TEXT` options with a positive `reviewCount` and a nonblank click action replace the inline bitmap with the review badge. Previously the native parser discarded `reviewCount`, so the Canvas reader downloaded/drew the image and never exposed the review action.
- Carried the validated count through body, HTML and title image resolution into the real `LegadoPageImageColumn`; the production Canvas renderer now draws the count badge instead of requesting/drawing the bitmap, keeps the existing image click callback, and derives icon height from the captured review scale. Global TEXT mode retains its separate upstream fast path.
- Added JVM option-resolution regressions and an Android body-producer integration regression covering count, click, scale and no-image-size inline behavior. Tests NOT EXECUTED; compilation and device rendering unverified. No CI/workflow/APK/server/original APK/data action.

## 1805 — Preserve upstream inline-image aspect ratio in the native Canvas reader (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `39d6c0713c84aac90799990f0cb0e9ee01f7e29b`。
- Compared the pinned `ImageColumn.draw`: standalone image lines fill their measured line bounds, but inline images use the measured column width to preserve the decoded bitmap's aspect ratio and center vertically; tall inline images may extend above/below the text line. The native reader previously stretched every bitmap to the full line rectangle.
- Added `LegadoPageImageGeometry` and routed Canvas image drawing through it. The image paint now follows the upstream `AppConfig.useAntiAlias` setting. Added Android regressions for wide/tall inline images, standalone image bounds and invalid dimensions.
- Tests NOT EXECUTED; compilation and device rendering unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1804 — Make the styled-font clearance regression device-independent (TEST REFINED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `ccee9ea5ea85b954ce5b0448e831ec0ea75a669f`。
- Refined the 1802/1803 regression to derive a textScaleX between the base-font and highlighted-font PILL thresholds from the runtime's actual font metrics. This keeps the test discriminating without depending on a hard-coded Roboto glyph width or assuming a fixed scaled-density value.
- Test NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1803 — Make the styled-font image-clearance regression discriminating (TEST FIXED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `2cc5a41e50fb2a8060691e99640d1ddcc9c24c36`。
- Tightened the 1802 Android regression so the chosen glyph width is explicitly asserted to fall below the base-font PILL cap but above the highlighted-font cap. This ensures the test fails with the old base-font advance/radius behavior and passes only when both use the effective highlighted size.
- Test NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1802 — Measure highlight neighbour clearance at the effective font size (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `7089cf016a40e3423637daece0517e46052349d8`。
- Corrected a pinned Cell metric mismatch: local PILL radius and text-neighbour advance previously used the unstyled paragraph text size, while the upstream cell uses `HighlightDraw.textSize(baseTextSize, style)`. The resolver now uses the effective highlighted font size for both the cap radius and ordinary-text advance; HTML continues to use its StaticLayout measured advance. This prevents a font-size + PILL highlight from reserving incorrect clearance against adjacent images.
- Added an Android regression combining a larger highlighted font size, PILL geometry and an adjacent image. Test NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1801 — Use measured HTML advance for adjacent image clearance (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3dee9bd1368fba62cbe5093d0ba8a8529a3b58c2`。
- Corrected neighbour traversal for HTML columns: their `startPx/endPx` are taken from StaticLayout and already include Layout-only advances such as letter spacing. Capping that measured advance with `Paint.measureText` (which omits some Layout-only spacing) undercounted the HTML run and could unnecessarily inset an adjacent image for a PILL highlight. HTML now uses its measured column advance; ordinary text retains the upstream conservative measured/paint-width minimum.
- Added an Android regression where the HTML measured advance exceeds its paint width and verifies the adjacent image geometry remains unchanged. Test NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1800 — Scope HTML padding suppression to its measured run (SOURCE + ANDROID REGRESSION ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `4a4cb2f5c2932f7b60adc50d3c8bce38736ee47d`。
- Fixed a mixed-content paragraph spacing leak: an HTML explicit-padding run no longer suppresses residual image clearance for a separate plain-text explicit-padding run elsewhere in the same paragraph. The previous paragraph-wide HTML check incorrectly treated unrelated runs as already measured by HTML ReplacementSpans; the decision is now scoped to the current contiguous run, preserving the existing no-double-reservation behavior for HTML runs.
- Added an Android regression with an HTML run, a separate plain-text run and an adjacent image. Test NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1799 — Preserve metric-highlight reflow across body image placeholders (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `dc52e81f735ccf8d8436bf38eb61fd2c7f72fb25`。
- Removed the coordinator's chapter-wide WebView fallback when a body metric-highlight range intersects an inline/standalone image placeholder. The pinned model assigns ImageColumn one UTF-16 position, but ImageColumn is not a TextBaseColumn/MetricAffectingSpan target; the native body producer already splits source text around each image and measures the prefix/suffix independently. Keeping the original mapped range therefore applies metrics to neighbouring text while leaving image geometry and its one-unit anchor unchanged.
- Updated the Android body-layout regression to use one font-size range spanning text + image placeholder + following text, asserting both text segments reflow while the image anchor, source/layout length and producer cursor remain stable. Updated coordinator contract coverage for the split-measurement path. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1798 — Keep title metric reflow aligned after standalone title-image placeholder (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `3a835c715baca32345f841646eb27fc10f5c7c6b`。
- Title metric requests now remain on the measured path when the pinned title-image resolver can produce either an inline placeholder or a standalone image with captured dimensions. Unresolved standalone images still fail closed.
- The title orchestrator shifts title-text-relative highlight ranges by the exact one-unit UTF-16 prefix consumed by a standalone title image; inline images remain appended to title text and receive no shift. This keeps partial ranges attached to the same text glyphs and preserves the title/image chapter anchors.
- Added a regression using an emoji title and a one-code-unit highlight at the first title glyph after a standalone image; it checks image/title positions, measured font-size height and stable total title length. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1797 — Reflow title text metrics beside inline title-image placeholders (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5275fc2f4c792470ba97105ab7565cb268614798`。
- The coordinator now admits title metric ranges when the pinned title-image resolver confirms the image uses an inline `text`/`TEXT` placeholder; standalone title images remain on WebView for metric-highlight requests. The title orchestrator also passes the pinned global SINGLE-image centering mode into title-text layout so reflow is measured before vertical placement.
- Fixed inline title-image width override indexing to use the UTF-16 text length (the placeholder's actual layout position), not Unicode code-point count. This preserves correct image anchors after supplementary characters such as emoji.
- Added a regression for font-size reflow on title text with an inline image, stable placeholder/source/click metadata and unchanged title layout length; added coordinator contract coverage. Tests NOT EXECUTED; compilation unverified. Standalone title-image metric/padding parity remains open. No CI/workflow/build/APK/server/original APK/data action.

## 1796 — Port pinned per-line font metrics into ZhLayout highlight reflow (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `33bd7c754c628e9db0942ba4cc4e5d7e33069335`。
- Fixed the ZhLayout metric path against the pinned `TextChapterLayout` line-metric algorithm. ZhLayout returns zero for Layout line-top/baseline/bottom APIs, so the previous generic “measured metric run” branch collapsed vertical geometry whenever letter-spacing or reserved-padding width overrides were present. ZhLayout now advances each line using its measured base line height and per-line ascent/descent; font-size runs capture styled-paint font/ink bounds per UTF-16 code point and expand only the lines they touch.
- Removed the coordinator's ZhLayout font-size fallback for supported text/title ranges. The existing title-anchor UTF-16 equality fence, request-fenced second pass, image/title-image/centering restrictions and image-placeholder overlap guard remain in force.
- Added regressions for non-zero ZhLayout line progression under letter-spacing, per-line font-size height changes in body and title, and stable UTF-16 positions/anchors. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1795 — Allow text metric reflow around measured inline/standalone images (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `fc76ade9777d46d6c04d5445ccb5a138ca89563e`。
- Removed the coordinator's blanket rejection of metric-highlight chapters containing image-bearing text blocks. The existing body producer already measures each image as one UTF-16 placeholder and continues measuring surrounding text segments; the request-fenced second pass now uses that path when mapped metric ranges stay outside image placeholders.
- Added an explicit overlap guard: any metric/reserved-padding range intersecting an inline, standalone or HTML image column remains on WebView because the image placeholder itself is not a text MetricAffectingSpan target. Source/layout length and image chapter positions are unchanged.
- Replaced the stale “stop before inline image” Android test with a regression proving font-size reflow on both neighbouring text segments while image position and source/layout map remain stable. Added coordinator and reader contract coverage. Tests NOT EXECUTED; compilation unverified. This is not full image metric/padding parity. No CI/workflow/build/APK/server/original APK/data action.

## 1794 — Admit safe ZhLayout title letter-spacing and reserved-padding reflow (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `62c6818f387c9aca186839277eb9499d22f7eaeb`。
- Chapter-title metric highlights now share the safe ZhLayout subset: letter-spacing and reserved horizontal padding can reflow title lines when there is no title image and vertical-centering mode is off. UTF-16 title-anchor length is still compared between unstyled and measured title passes before body offsets are published. ZhLayout font-size title highlights remain on WebView until variable per-run line-height metrics are implemented.
- Added chapter-title ZhLayout letter-spacing reflow/anchor-length regression and coordinator gate coverage. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1793 — Admit safe ZhLayout letter-spacing and reserved-padding reflow (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `5e93c94a1416c79c8615ef78d06d956199a8af8a`。
- The native paragraph producer now uses its existing per-codepoint width-override and draw-offset path for ZhLayout letter-spacing and reserved horizontal padding. The coordinator admits these safe body metric ranges when block types are native-supported, but keeps ZhLayout font-size highlights on WebView because the current ZhLayout line-height model cannot yet represent variable per-run font metrics. StaticLayout HTML/text font-size highlights remain supported.
- Added ZhLayout letter-spacing wrap, reserved-padding draw-offset and font-size fail-closed regressions plus coordinator contract coverage. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1792 — Reflow native HTML font-size and letter-spacing highlight runs (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `0a7b25e016358d6827d257d50694f9a6f86804ae`。
- HTML highlight `fontSize`/`letterSpacing` now use a dedicated `HtmlHighlightMetricsSpan` in the request-fenced second body measurement. The measured Spanned stream drives StaticLayout reflow, while HTML column metadata retains the base HTML paint so the Canvas renderer applies highlight metrics exactly once. Existing HTML MetricAffectingSpan measure/draw parity checks remain in place; reserved padding and PILL paragraph-edge handling compose with the metric span path.
- Coordinator now admits body metric highlights for non-ZhLayout chapters whose blocks are supported native HTML, page-break, or text-without-inline-image blocks. Unsupported CSS, unsupported HTML spans, image-bearing ordinary text blocks, and ZhLayout combinations still fail closed to WebView.
- Added font-size HTML reflow/source-map regression and coordinator contract coverage. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

## 1791 — Port HTML reserveTextSpace padding through per-codepoint ReplacementSpan measurement (SOURCE + ANDROID/CONTRACT REGRESSIONS ADDED; NOT RUN)

- 日期：2026-12-20；固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`；基于 main `88be183be57b35811fe1e422a3db62aff35a0158`。
- Native HTML now consumes mapped highlight ranges for padding-only `reserveTextSpace` rules. It applies breakable per-codepoint ReplacementSpans with copied font metrics, pinned API 35 half-letter-spacing edge compensation and ink-aware run clearance from the first-pass ParagraphEdge; measured Canvas columns exclude the reserved before/after advance so glyph drawing stays on the actual ink position. Paragraph-edge spans are still applied before StaticLayout, and the request-fenced second pass verifies the unchanged UTF-16 source map and edge geometry.
- The coordinator admits HTML only when the body metric ranges are padding-only (no metric-changing style and no ZhLayout); HTML explicit padding no longer falls back. The post-layout resolver avoids double-reserving adjacent images for HTML spans already measured into the layout, while retaining the existing plain-text image-clearance path.
- HTML metric-changing highlight styles, CSS, remaining HTML span/font-provider gaps, image/ZhLayout/title-image metric parity, double-page/animations and API 28/35 rendering remain open. Added HTML glyph-position/source-map, spacing and coordinator contract regressions. Tests NOT EXECUTED; compilation unverified. No CI/workflow/build/APK/server/original APK/data action.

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

## 1795 — Image-adjacent text metric reflow source added; tests NOT RUN

- Metric highlights may now reflow ordinary text segments around measured image columns; ranges intersecting an image placeholder still use WebView. Added Android/contract regressions; compilation and execution unverified. No CI/workflow/build/APK/server action.

## Current status — record 1818

- Native measured-page Canvas reader is live-wired with request fencing, page progress/bookmark/read-aloud mapping and WebView fallback. Record 1812 passes each persisted Book's scrollPageAnim into FULL-image measurement; record 1813 passes the immutable request punctuation mode into HighlightSpacing's paragraph-native advances; record 1814 carries the residual body paragraph-edge review gap into the actual ReviewColumn layout; record 1815 applies the same request-fenced spacing pass to title ranges and merges title/body edges before assembly; record 1816 implements native cover/slide/no-animation transitions and keeps simulation/scroll on the WebView fallback; record 1817 guards concurrent transitions and clears native layout readiness when falling back; record 1818 extends punctuation-aware native advances to PILL-only highlight ranges.
- Common HTML inline and complete MetricAffectingSpan paint state, BulletSpan/QuoteSpan decorations, superscript/subscript baselines, compatible non-metric custom-font highlights, line-local-to-page-local highlight drawing, and PILL-only rounded caps are retained. Inline images now preserve decoded bitmap aspect ratio and vertical centering; standalone image lines retain full measured bounds (record 1805; tests not run).
- Body font-size, highlight letter-spacing and custom-font metric styles on plain StaticLayout text use a request-fenced second measurement pass; plain StaticLayout chapter titles now receive their own fenced metric-highlight remeasurement, with UTF-16 title-anchor equality checked before body measurement. Body source-map stability and source/book/body/title/highlight-markup and viewport lifecycle fences remain checked. Run widths preserve pinned API 35 letter-spacing edge compensation and review-marker semantics. Android regressions include title width/line height, body wrapping, indent, final page boundaries, read-aloud offsets and metric+PILL renderer support. Unit expectations cover combined/overlapping/separate metric+PILL ranges. NOT EXECUTED.
- Metric + PILL and explicit horizontal-padding highlights are admitted for supported plain StaticLayout text; PILL-only HTML paragraph edges use a request-fenced second StaticLayout measurement; explicit HTML reserveTextSpace padding uses breakable per-codepoint ReplacementSpans; HTML fontSize/letterSpacing highlights use a request-fenced HtmlHighlightMetricsSpan while retaining base HTML paint metadata for single-pass Canvas drawing; ZhLayout body and non-centered/no-image chapter-title letter-spacing and reserved-padding ranges now use per-codepoint width overrides and draw offsets; ZhLayout body/title text font-size highlights now use per-line ascent/descent metrics in the measured path; reserveTextSpace uses per-glyph measured advances on a fenced second pass, while overlay-only padding expands ink-aware fill/decoration bounds without reflow. Image-placeholder metric ranges may span the one-unit image token; the image itself remains outside text MetricAffectingSpan measurement. Full body-image metric/padding and ZhLayout image/decorations, custom CSS, remaining HTML spans, double-page/animations and API 28/35 rendering remain open; title-text metric reflow now supports resolvable inline and standalone title images. ZhLayout text font-size ranges now expand only the affected measured line heights while preserving UTF-16 anchors; inline title-image placeholders and resolved standalone title images can share title-text metric reflow; standalone images without captured dimensions still fall back. Regression sources NOT EXECUTED; no CI/workflow/build/APK/server action.

## Record 1787

- Added a request-fenced post-measurement resolver for PILL/horizontal-padding clearance on adjacent image columns, preserving UTF-16/source-layout offsets. Android instrumentation regressions were added but NOT EXECUTED.
- This is a narrow closure only; HTML paragraph insets, full ParagraphEdge behavior and the remaining groups below are still open.

## Remaining pagination closure

Remaining HTML metric-changing highlight parity, HTML/image/ZhLayout/title-image metric and padding parity, custom CSS and remaining HTML span/font-provider parity, double-page layout, native page-turn animations, API 28/35 rendering and authorized end-to-end validation. Records 1812–1818 close only book-specific scroll-image measurement semantics, punctuation-aware highlight/image neighbour advances (including PILL-only overlays), title/body paragraph-end review gaps, cover/slide/no-animation transitions, and unsupported-mode lifecycle fencing; they do not implement native page-turn animation, double-page presentation, or complete HighlightSpacing parity. PILL-only HTML paragraph-edge reflow and padding-only HTML ReplacementSpan reflow are implemented in records 1790–1791 but remain unexecuted. Source presence is not validation evidence.
