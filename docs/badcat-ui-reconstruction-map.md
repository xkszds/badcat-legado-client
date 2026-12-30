# Badcat UI reconstruction map

## Purpose and fidelity rule

The enhanced client must keep Badcat 1.5.0.5 as the host experience. Legado is an engine/data provider behind adapters; it must not dictate a new navigation model. Do not replace the original page hierarchy with generic development screens as the final UI.

The original APK remains an immutable, read-only reference. This document records resource/class evidence and visual requirements; it does not claim that the proprietary UI source code has been recovered or that any current screen has visual parity.

## Verified reference inventory

The original APK inspection records identify these key layouts:

| User-facing area | Original resource | Integration responsibility |
|---|---|---|
| Main shell and bottom navigation | `res/layout/activity_main.xml` | Original APK has four tabs; current user-directed target keeps search/favorites/profile three-tab navigation and its custom bottom toolbar |
| Home | `res/layout/fragment_home.xml` | Preserve home content structure and entry points |
| Search home | `res/layout/fragment_search.xml` | Keep search category tabs, search input, quick entries and navigation |
| Search input | `res/layout/activity_search.xml` | Retain the original search entry flow |
| Search results | `res/layout/activity_search_result.xml` | Keep filter/type control, keyword bar, source tabs and result list; replace data provider behind the view model |
| Book detail | `res/layout/activity_book_detail.xml` | Preserve detail presentation, favorite and “go read” actions |
| Chapter list | `res/layout/activity_chapter_lsit.xml`, `frag_chapterlist_catalog.xml`, `item_chapter_list.xml` | Adapt Legado chapters into the original catalog view |
| Favorites / shelf | `res/layout/activity_favorites.xml`, `activity_favorites_folder.xml` | Preserve shelf grouping, folders and book-card presentation |
| Reader | `res/layout/activity_base_read.xml` | Keep original reader host and its toolbar/drawer interaction where legally and technically possible |
| Reader settings | `res/layout/activity_read_setting.xml` | Map new engine settings without changing existing setting semantics |

Related class evidence includes `MainActivity`, `SearchActivity`, `SearchResultActivity`, `BookDetailActivity`, `ChapterListActivity`, `BaseReadActivity`, `GenuineBookReadView`, `LocalBookReadView` and `ReadConfig`. These names and resources are static evidence only; behavior must be verified against the reference screens and available code paths.

## Visual reference requirements

The four uploaded reference-screen descriptions establish these baselines:

1. **Reader:** warm beige background, dark large reading text, top reader toolbar, bottom chapter progress and catalog/source-switch/brightness/settings actions.
2. **Favorites:** white background, novel-only collection tab (no book-sticker tab), grouped shelf-card grid, bottom navigation for search/favorites/profile.
3. **Search home:** blue cat-themed header, novel/comic/all category switch, rounded search field, original hot-search/comic recommendation content; user-directed target removes ranking/lottery/cash shortcuts and keeps the simplified three-item bottom navigation.
4. **Search results:** back action, type dropdown, keyword field, search button and multiple source tabs.

Treat exact colors, spacing, icon assets, typography and control states as values to measure from the actual reference images/resources before implementing them. Do not invent a “close enough” redesign and call it parity.

## Integration sequence

### UI shell first

1. Rebuild the main shell and bottom navigation.
2. Rebuild the search-home and search-results screens with fixture data.
3. Rebuild book detail and chapter catalog with fixture data.
4. Rebuild the favorites shelf and folder presentation.
5. Integrate the Legado adapter into the existing view models without moving controls or changing navigation.
6. Replace the temporary development launcher only after these screens have screenshot-based regression coverage.

### Reader compatibility

1. Keep online and local reader paths distinct until their data contracts are proven compatible.
2. Map Legado chapter content into the original reader's content model.
3. Preserve font size, line spacing, font, background, night/eye-care mode, brightness, orientation, auto-scroll, listening speed and page-turn preferences.
4. Keep chapter navigation, catalog drawer, source switching, progress and bookmarks in the original interaction flow.
5. Add new engine controls only as additive settings; do not overwrite existing preference keys.

### Regression gates

- Screenshot comparisons for all four reference screens and each major state (normal, selected, empty, loading, error).
- Navigation tests for home → search → results → detail → catalog → reader and favorites → reader.
- Reader tests for previous/next chapter, catalog drawer, progress restore, bookmarks, text settings and theme settings.
- Verify that unsupported Legado rule behavior is reported explicitly and does not crash or silently return misleading content.
- Test on a physical Android device before claiming runtime or visual parity.

## Current implementation status

- CI debug APK packaging: verified on GitHub Actions run #43707974288.
- Temporary Android launcher and development-only source screens: present.
- Original Badcat UI layouts/views wired into the new app: not yet implemented.
- Screenshot parity, original reader integration, and physical-device regression: not yet verified.
- Full Legado `AnalyzeRule` / `AnalyzeUrl` runtime: not yet implemented.

## Evidence and safety boundaries

- APK layout/class inventories and the four-screen visual description are recorded in the project research notes.
- Static class names, layout names and DEX strings do not prove full runtime semantics.
- Do not remove original native libraries or protection-related components based solely on names. Do not bypass signatures, integrity checks or access controls.
- Do not claim an APK can replace the installed original app. A separately signed test build needs an isolated package identity/device and must not overwrite user data.
- Preserve the original APK and research inputs unchanged.


## Modern implementation, same experience

The old application is not a code template. Rebuild its visible behavior with modern Kotlin/Android components while treating the screenshots and observed flows as acceptance criteria.

- Compose is preferred for new screen implementation and state-driven UI, with interoperability for existing Android Views/WebView where necessary.
- Preserve the original visual language rather than accepting default Material 3 colors, shapes, typography or spacing.
- Use ViewModel + StateFlow for screen state, repositories for data access and the existing engine adapter for Legado operations.
- Migrate existing SharedPreferences data deliberately before moving structured entities to Room or settings to DataStore.
- Keep rendering and UI independent from source parsing, network requests and replacement rules.
- Add screenshot tests for layout fidelity and UI tests for actions/navigation. A screen is not complete merely because it compiles.
- Reuse original assets only where their use is authorized and technically appropriate; otherwise recreate equivalent assets without changing their visual role.


## 2026-11-16 implementation update: first home-shell pass

Implemented in `MainActivity.kt`:
- Search content types are now `小说 / 漫画 / 综合`, and the selected type is passed into the existing source-search route.
- The home shortcut strip now has the original three roles and labels: `排行榜 / 今日抽奖 / 赚取现金`; they are deliberately presentation-only until their service/API contracts are verified. They do not launch unrelated development tools.
- Bottom navigation now uses the original four labels: `搜索 / 收藏夹 / 喵星 / 我的`.
- Favorites routes to the existing shelf. `我的` routes to a dedicated tools hub with working entries for source catalog, reading history and replacement rules.
- `喵星` has its own explicit destination shell. It currently states that the original service contract is not verified; no fabricated community feed is shown.
- The old home-page row of four development shortcuts was removed.

This is a structural first pass, not screenshot parity. The current home remains a programmatic Android View layout; a Compose migration is not yet implemented. Exact spacing, icon artwork, shortcut actions and the original bottom-navigation icons still require screenshot/device comparison and verified service behavior.


## 2026-11-16 follow-up: home simplification and search screen

User-directed home adjustments:
- Removed the entire home shortcut area (including the former ranking, lottery and cash-entry shortcuts).
- Bottom navigation now contains only `搜索 / 收藏夹 / 我的`; the former `喵星` destination is removed from the visible navigation.

Search-screen implementation:
- Replaced the development Spinner + utility-button layout with a user-facing hierarchy: back/type selector, rounded keyword field, horizontal source tabs, copyright disclaimer, result list and bottom pagination.
- Source tabs are populated from enabled Legado sources. “全部” searches all eligible sources; each individual tab filters to one source.
- Search still calls the existing `ReadingEngine.searchPage`, deduplicates by source ID + book URL, and opens the existing book-detail flow.
- Empty/loading/error states are explicit. No legacy channel names or service endpoints are fabricated; the tab labels reflect actual imported sources.
- The content-type selector cycles through `小说 / 漫画 / 综合` and retains the selected type in the screen state. Actual source-side content-type filtering is not yet implemented.

This remains an initial View-based reconstruction. Exact original visual matching, source-side type semantics, race-safe cancellation for overlapping searches, and physical-device verification remain open.


## 2026-11-16 follow-up: favorites and personal center

User-directed changes:
- Favorites no longer exposes a book-sticker/notes category. The collection is labeled `小说`; folder organization remains available.
- Removed the entire `猫咪福利社` section from the personal center.
- Renamed the personal-center entry from `书贴管理` to `书签管理`.
- Added a central bookmark manager backed by the same `badcat_reading_progress` preference keys used by the reader. It lists saved chapter positions, opens the corresponding chapter at the saved position, and can delete individual bookmarks.
- New reader bookmarks also persist book/chapter labels for the manager. Existing bookmarks without labels remain readable using a URL-derived chapter fallback.

The personal center currently shows only implemented routes: reading history, bookmark manager, source catalog and replacement rules. No fake download, messaging, sync, welfare or community actions are displayed. Visual fidelity to the screenshot and physical-device verification remain open.


## 2026-11-16 follow-up: bookmark metadata integrity

- Reader bookmark metadata now records the stable chapter title rather than reusing the transient status label. This prevents a later save after a bookmark jump from overwriting the chapter title with a status message.
- New bookmarks record a save timestamp; the manager sorts newest first and removes timestamp metadata when a bookmark is deleted.
- Existing bookmarks without timestamps remain visible and sort after timestamped entries; existing book/title fallbacks remain intact.
- The saved scroll offset continues to be restored after the chapter document finishes loading. This is code-path verification only; WebView scroll restoration still requires physical-device testing with long chapters and different display settings.


## 2026-11-16 follow-up: reader navigation shell

- Replaced the development reader's always-visible multi-row button cluster with a compact top bar (back, chapter title, tools menu), chapter status, WebView reading area, and bottom previous/progress/next navigation.
- Chapter progress seeks through the loaded table of contents. The tools menu retains font size, line spacing, background, CSS profiles, chapter catalog, save bookmark, and jump-to-bookmark actions.
- Existing source-engine loading, reading history, per-chapter scroll persistence, and bookmark position restoration remain in the reader activity.
- This is a structural first pass, not a pixel-perfect reproduction of the original reader; no device rendering or touch-accuracy validation has been performed yet.


## 2026-11-16 follow-up: reader position slider

- The bottom reader slider now reflects the current WebView scroll percentage within the loaded chapter, rather than the chapter's ordinal position in the TOC.
- Dragging the slider seeks within the current chapter; previous/next buttons and the chapter catalog remain responsible for chapter navigation.
- Progress is recalculated on WebView scroll and after document load/scroll restoration. Stored pixel scroll offsets remain the persistence source, avoiding a second conflicting progress store.
- Physical-device validation is still required for very long chapters, font/CSS changes, and WebView content-height recalculation.


## 2026-11-16 follow-up: book detail cover and introduction

- Book detail now reads the cover URL from the engine's `BookDetail.coverUrl` field and loads it off the main thread.
- Cover requests accept only HTTP(S), use bounded connect/read timeouts, reject declared or streamed payloads above 2 MiB, validate image dimensions, and decode a downsampled bitmap. Failed or unavailable covers retain a local placeholder.
- The introduction is collapsed to four lines by default and can be tapped to expand/collapse.
- The book detail/catalog screen is still a structural reconstruction. Catalog filtering/sorting, original screenshot parity, and physical-device verification remain open.

## 2026-11-16 follow-up: catalog, favorite covers, and reader settings

- The book detail catalog now includes a chapter-title filter and a reversible order toggle. Filtering is performed against the loaded chapter list; chapter URLs and original chapter indices remain unchanged when opening a result.
- Favorite records now optionally persist `coverUrl`. The field is backward-compatible with existing saved JSON records that do not contain it.
- Search results pass the source cover URL into book detail. Once detail metadata loads, the latest cover URL is also written back to an existing favorite.
- The favorites grid now loads source covers through a shared bounded image loader. Requests accept HTTP(S), enforce connect/read timeouts, cap streamed image bytes at 2 MiB, validate dimensions and downsample before display. Failed loads retain a placeholder.
- Reader settings now show the current font size and line spacing and include a restore-default action for font size, line spacing and theme. Existing CSS profile editor and selector-level customization remain available.
- Automated build/test status is tracked separately; none of these UI changes should be considered device-verified until installed and exercised on Android hardware.
- The application manifest now declares `INTERNET`, which is required for source search, detail, chapter content and cover requests. Cleartext HTTP is enabled to retain compatibility with legacy HTTP-based book sources; this permits unencrypted transport, so HTTPS sources are preferable when available.
- Removed a duplicate `BookmarkActivity` manifest declaration found during the integration audit.
- Chapter filtering and display-order transformation were extracted into the platform-neutral `ChapterCatalogQuery` helper and covered by unit tests; filtering/reversal does not rewrite chapter indices or URLs.

- The book detail “开始阅读” action now opens the first real `BookChapter` directly when no saved progress exists. It no longer assumes the first child in the catalog container is a chapter row (the container may begin with continue-reading or bookmark actions).

## Latest integration notes (2026-11-16)

- The development book-detail screen now displays a source-provided cover when available, expands/collapses the introduction, and supports chapter-title filtering plus ascending/descending catalog order. Filtering preserves each chapter's original index and URL.
- “开始阅读” resumes the saved chapter when progress exists; otherwise it opens the first actual chapter entry rather than assuming the first child view is a chapter.
- Favorites now persist an optional cover URL and load it asynchronously with byte-size and image-dimension limits. Legacy favorite records without a cover URL remain readable.
- The “全部小说” folder is an aggregate view across the default and custom folders. A folder selected by its own ID shows only that folder's books. Unit tests cover aggregate counts and custom-folder filtering.
- The development reader exposes persisted font size, line spacing, theme cycling, reset-to-default, chapter navigation, scroll progress, and the CSS profile editor.
- These are functional improvements to the current development screens; they do **not** establish pixel-level parity with the original screenshots.真机运行、布局对照和完整原版导航仍需单独验收。

## Main UI reconstruction pass (2026-11-16)

- Added a shared three-destination bottom navigation component for the primary app surfaces: 搜索 / 收藏夹 / 我的. The removed destinations and shortcuts (喵星、排行榜、今日抽奖、赚取现金) are intentionally not brought back.
- Home, Favorites, and My now use the same navigation component, selected-state treatment, icon/label spacing, white elevated navigation surface, and destination routing.
- Updated the Android launcher/app display label to 坏坏猫.
- Favorites and My retain their own scrollable content above the persistent bottom navigation. The source-search page remains a focused search workflow with its own result pagination rather than being treated as a root tab.
- This is a shared navigation and visual-consistency pass, not a claim of pixel-perfect reconstruction. Original screenshots still need device-side comparison for typography, exact dimensions, icons, spacing, status/navigation bars, and scrolling behavior. Detail, chapter catalog, and reader surfaces remain separate task flows.
- The reader now has a dedicated lower action strip for chapter catalog, reading theme/brightness cycle, and reader settings, separate from previous/next chapter and scroll progress controls.
- Search content type now opens an explicit three-choice selector instead of cycling blindly through types.
- The My page title and profile affordance are clarified; tapping the displayed nickname edits and persists a local profile nickname (up to 24 characters).
- Search result cards now use the same asynchronous, bounded cover loader as book details and favorites, with a fixed portrait thumbnail beside title/author/latest-chapter/intro metadata.- Search source/channel chips now immediately rerun the current keyword against the newly selected source (or all sources), reset pagination to page 1, and show a selection status when no keyword has been entered.

## 2026-11-16 follow-up: personal-center truthfulness and search channel behavior

- Removed message, download, feedback and favorites-sync tiles because there is no implemented destination/service behind them. The personal center now exposes only reading history, bookmark management, source management, replacement rules and the working share action.
- Removed the theme/settings glyphs that previously displayed “not connected” placeholder toasts. Removed the unavailable reading-duration placeholder; the profile now shows the real local favorite count.
- Selecting a search source now resets pagination and immediately reruns the current keyword for that source; selecting “全部” reruns all eligible sources. When no keyword is present, the selected channel is stated without issuing a search.
- These changes improve behavioral honesty and consistency; they do not substitute for screenshot comparison or device validation.


## 2026-11-17 follow-up: home search position and useful home content

- Moved the home search field down by changing the default top spacing to 46dp. The layout page now offers 34dp, 46dp and 58dp positions; legacy values from earlier builds are normalized to the new 46dp default so the old 22dp setting cannot keep the field near the logo.
- Search-field position and style remain under **设置 → 布局**. Returning to the home screen detects changed preferences and rebuilds the header so the new position is applied.
- Replaced the previous empty weighted spacer in the home body with a compact **最近阅读** panel backed by the existing local reading-history records. It shows up to three most recently updated books, opens the saved chapter on tap, and links to the full reading-history screen.
- The panel uses real local records only. The removed ranking, lottery, cash-entry and Cat Star shortcuts are not reintroduced.
- These are source-level changes; screenshot comparison, touch testing and physical-device verification remain outstanding. The home page is still not claimed to be a complete pixel-level copy of the original.


## 2026-12-25 source audit: current implementation versus verified APK and user target

This section supersedes older implementation-status notes where they conflict with current source. The dated 2026-11-16 entries below remain historical records.

- `MainActivity.kt`: the header and search bar exist, but the current `buildHome()` body is an empty weighted View. The original APK has hot-search and comic-recommendation content below the header. Older notes mentioning a recent-reading panel are not confirmed by the current `MainActivity.kt` source.
- `MainBottomNavigation.kt`: current target has three destinations (search/favorites/mine), as directed; original APK baseline has four. Current 30dp icons, 12sp labels, 64dp item height, colors `#3789DE/#87919E` and rotation/scale feedback do not reproduce original 26dp/10sp/52dp, `#4F91FF/#C0C0C0` and one-shot Lottie animations. Do not restore the removed Cat Star destination; reproduce only retained destinations' visual feedback.
- `FavoritesActivity.kt`: “小说” title and absence of the original “书贴” page match the user target. However, the right-side `⋮` menu still includes the “开启/关闭小说文件夹” switch; book long-press enters multi-select and exposes batch move/delete rather than immediately opening the single-book move action. These are open interaction mismatches.
- `MyActivity.kt`: the cat-welfare section is absent; real reading duration, download manager, bookmark manager and five-tap version-gated source entry are present. The profile header and common-function grid are still a simplified programmatic reconstruction, not screenshot parity.
- Original APK evidence and current user target are deliberately different in places: the original bottom navigation has four entries, but the current target is three; the original Favorites page has “作品/书贴”, but the target removes “书贴” and calls the remaining collection “小说”. Never “fix” these user-directed differences by restoring the original baseline unchanged.
- No business code, original APK or original user data was changed in this source audit. No build, CI, device interaction or screenshot test was run.



## 2026-12-25 UI page-map consolidation

The first-category task register now contains a consolidated page map and a per-screen reconstruction baseline in [01-BADCAT-UI-005.md](task-registers/01-BADCAT-UI-005.md). It covers the verified main shell, home, search/results, book detail, catalog, favorites, personal center, and located login/settings/management layouts. It also separates first-category navigation/UI ownership from reader (category 2), Legado source/runtime (category 3), AdBlock/AdMark (category 4), and PPRule (category 5).

Important limitation: the APK inventory contains 665 layout XML files, and the current map does not claim every one has been individually traced. Exact runtime dp/sp values, full color/font/icon inventories, every dialog and state, remote data, and physical-device screenshot/interaction parity remain open. Use the task record as the current evidence-based baseline, not as a claim of completed pixel-perfect implementation.
