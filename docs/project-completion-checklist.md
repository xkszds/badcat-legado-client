


## 2026-12-04 WebView host-action progress

- [x] `addBook(bookUrl)` is consumed only for the exact current source and book on SourceBookActivity.
- [x] `searchBook(key, searchScope)` and `open("search", ...)` now launch the existing SourceSearchActivity; upstream SearchScope's single-source and comma-separated group encodings are preserved and regression-tested, with upstream-compatible all-enabled fallback for unknown scopes.
- [ ] `showPhoto`, `open(login/sort/rss/explore)`, non-detail-page host consumers and `upConfig` remain incomplete or explicitly unsupported until their source identity, destination, and payload contracts are implemented.
- [ ] Actual Android WebView/Messenger IPC and device acceptance remain outside the current Core CI gate.
