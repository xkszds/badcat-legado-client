


## 2026-12-04 RssJsExtensions search routing contract

Pinned `RssJsExtensions.searchBook(key, searchScope)` forwards the scope string to `SearchActivity.start`. Upstream `SearchScope` encodes a single source as `displayName::bookSourceUrl`, group scopes as comma-separated exact group names, and an empty or unresolved scope as all enabled sources. Pinned `open("search", url, title, origin)` uses `title` as the keyword; when `origin` resolves to a book source it performs source-scoped search, otherwise it falls back to the current/global search scope. The host now maps these two actions to SourceSearchActivity and applies the source/group scope before rendering source tabs. This does not implement the remaining RSS, login, sort, explore, or photo UI routes.
