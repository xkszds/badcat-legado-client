## 1461 — Transfer caller-owned live HTTP responses through the shared transport

- Added real caller-owned `Call`/`Response`/`ResponseBody` handoff through the existing shared OkHttp owner, with retry selection before handoff and idempotent close/cancel.
- Added fail-closed host contract and regression sources for live body ownership, retry handoff and cancellation. Test sources are not executed; no Gradle/CI/APK/server action. First-layer CI remains blocked until all Stage 3 gaps close.

