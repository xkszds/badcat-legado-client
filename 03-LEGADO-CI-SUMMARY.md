## Purpose

第三类原生分页迁移的简明状态与第一层验证边界。此文件只保留当前基线、范围和验证状态，不作为逐次 CI/提交流水账。

## Current status — record 1836

- 固定上游：`LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9`。
- Native Canvas reader: request-fenced measured layout, source-map/read-aloud/progress wiring, cover/slide/simulation/no-animation transitions, and continuous scroll are connected to the live reader Activity.
- Record 1819 follows pinned `ScrollPageDelegate` / `ContentTextView.scroll`: variable measured page heights, viewport composition, pointer-aware vertical drag/Scroller fling, line-aware next/previous movement, `noAnimScrollPage`, image prefetch/hit testing, source-position progress and scroll-position persistence/restore.
- Native Canvas simulation curl now uses pinned Bezier geometry, separate fold/back paths, mirrored back-face rendering and programmatic next/previous start points aligned with HorizontalPageDelegate. Double-page mode is wired through half-width layout, spread composition, left/right hit geometry and read-aloud offset rebuilding. Record 1824 closes the missing AppConfig preference getter, odd-width half-screen rounding, narrow split-screen fallback, viewport resize re-layout and redundant review attachment. Record 1822 fixes HTML button labels and link/read-aloud accent rendering. Pure geometry compilation/sweep passed; new AppConfig/double-page lifecycle contract sources added but Android/JUnit tests remain NOT RUN. Record 1829 adds native HTML advance measurement for HighlightSpacing image-neighbour clearance. Record 1830 corrects the folded-back simulation shadow width to the minimum of both Bezier axes. Record 1831 aligns all four simulation shadow-gradient directions with the pinned corner orientation. Record 1832 extends embedded CSS matching to structural/attribute selectors while preserving source maps. Record 1833 corrects :not() argument specificity in the live cascade. Record 1834 adds adjacent/general sibling combinators to the live embedded CSS matcher. Record 1835 changes previous-sibling retention to a linear linked chain. Record 1836 isolates native text punctuation advances from HTML runs so an HTML first line does not disable following plain-text compression. Local Kotlin smoke checks passed; Android/JUnit tests remain NOT RUN. Embedded/inline CSS normalization and source-map preservation are added in record 1825. Record 1826 aligns HighlightSpacing paragraph segmentation, edge aggregation and UTF-16-scoped review gaps; record 1827 fixes its undefined paragraph-edge references; record 1828 wires HTML button actions into the live source Rhino context with generation/lifecycle cancellation. Android/JUnit tests remain NOT RUN.  external stylesheets, @font-face/custom font-provider, sibling/pseudo-element selector and broader CSS property parity, remaining image/title-image/ZhLayout metric/padding, paragraph-boundary and paragraph-wide HighlightSpacing edge behavior is now aligned; native HTML neighbour advances now use the captured HTML paint; API 28/35 rendering and real-chapter E2E remain open.
- Pure variable-height scroll geometry assertions executed with `kotlinc`: PASS. Added JUnit/Android contract regression sources: NOT RUN. Android compilation, API 28/35 emulator and device rendering: NOT RUN. No CI/workflow/APK/server/original APK/data action.

## First-layer validation boundary

Only after the entire third-category source migration is complete and explicitly authorized:
1. Current implemented-feature tests and contract tests.
2. Fixed-version Rhino dependency check and restricted Rhino host tests.
3. Third-category app unit tests.

Do not add unrelated tests, start full acceptance early, change workflow triggers, or run the first-layer workflow while third-category implementation remains open. After first-layer completion, the separately defined eight-category full acceptance is the next authorized stage.
