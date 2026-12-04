


## 2026-12-04 RssJsExtensions searchBook and open(search) consumers

Compared with pinned Legado revision `330e606c4d57e08adc056ff8ab7a4132c784da9`, the detail-page host now consumes `searchBook(key, searchScope)` and `open("search", ..., title, origin)`. Both route to the existing SourceSearchActivity without changing its UI. The raw SearchScope string is preserved: `displayName::bookSourceUrl` selects one exact source, comma-separated values select exact source groups, and an unknown scope falls back to all enabled sources as upstream does. The request source ID must match the currently open detail source before either action is accepted. This is a host Activity contract increment; real Android WebView/Messenger delivery remains unverified.
