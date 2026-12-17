## 1462 — Add raw byte and caller-owned InputStream APIs

- Added raw byte and live InputStream adapter APIs over the same caller-owned OkHttp response; close/cancel ownership is explicit. Regression sources are not executed. No Gradle/CI/APK/server action; first-layer CI remains blocked pending full Stage 3 closure.

