## 1462 — Add raw byte and caller-owned InputStream APIs

- Added `newCallByteArray()` over the live response owner; it consumes raw entity bytes and closes the response in all cases.
- Added `newCallInputStream()` and `OwnedResponseInputStream`; the stream remains backed by the live OkHttp body, `close()` releases its response owner, and `cancel()` aborts the underlying Call.
- Added adapter regression source for byte and streaming consumption through `executeOwned()`, proving these paths do not fall back to decoded snapshots. Test source is not executed; no Gradle/CI/APK/server action.
- Remaining: compare and complete the full pinned byte/stream/ResponseBody helper ABI and AnalyzeUrl call sites; migrate Cronet runtime artifacts/loader/init. Stage 3 remains open.

