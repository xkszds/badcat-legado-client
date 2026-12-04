# WebView structured RPC header compatibility

## Scope

The WebView JavaScript RPC bridge serializes object and array arguments as JSON. The native argument codec preserves those values as compact JSON strings, and `SourceWebViewRpcRequestFactory` parses header objects into the explicit HTTP request header map.

The regression suite `SourceWebViewRpcStructuredHeadersTest` covers the complete host-side path:

- JavaScript-style structured argument JSON -> native RPC argument codec -> `getAwait` request factory -> final `SourceHttpRequest.headers`.
- `postAwait` argument positions, request body, timeout, and structured headers.
- Rejection of non-string header values.

## Verification boundary

Core CI #4800 passed on `a74a46503c3b90302f3ee526887b5f9f30144601`. Its JUnit report recorded 297 tests, 0 failures, and 4 ignored tests. That run predates this end-to-end host regression.

The new tests do not perform network I/O and do not prove the Android WebView-to-foreground-process Messenger round trip. Real Android WebView IPC/device acceptance remains closed until the project checklist explicitly allows it. A passing CI for this increment will establish only the codec-to-request-factory host contract.
