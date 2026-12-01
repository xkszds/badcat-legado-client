# Deferred compatibility issues

Updated: 2026-12-01

This is a deferred issue register. These items are remembered and retained for the compatibility pass; the current priority is restoring the Badcat 1.5.0.5 original UI and interaction flow. Do not silently treat them as fixed.

## Confirmed environment issue

### VPN-related source connection timeouts
- User confirmed on 2026-12-01 that VPN use caused the previously observed book-source connection failures/timeouts.
- Earlier CI diagnostics showed DNS resolution followed by TCP connect timeout for Tangsan Chinese, and a successful connection to the original 00shu host followed by a redirect whose target TCP connection timed out. Those CI observations alone did not prove a device-side cause; the user's VPN finding is the new environment evidence.
- Deferred action: when compatibility work resumes, compare VPN enabled/disabled using the same source and network, recording DNS, TCP, TLS, redirect target and effective proxy route separately.
- Do not classify VPN-caused transport failure as a selector/parser defect. Do not increase timeouts, bypass VPN, or rewrite source domains as a workaround.

## Previously identified small runtime compatibility issues

### API 28-32 HtmlUnit/Rhino VarHandle compatibility
- The pinned HtmlUnit/Rhino runtime has an identified VarHandle / atomic-updater compatibility risk on Android API 28-32.
- Keep minSdk at API 28; do not raise it to hide the issue.
- Deferred action: verify the proposed SlotMap atomic-updater compatibility patch with API 28 and API 32 runtime tests before changing production code.

### Rhino parseHtml selector invocation semantics
- Dynamic invocation and return semantics for parseHtml().select().first() and get() (including object identity/property access) were not fully verified.
- A dedicated test was previously added; production changes were deferred pending CI confirmation.
- Deferred action: inspect that test and CI history, then verify actual Rhino host behavior and object/property semantics before patching.

## Priority rule
- Current priority: original Badcat 1.5.0.5 UI and navigation reconstruction.
- Keep the above issues open and visible; do not spend the current UI-reconstruction pass on them unless one blocks the UI build or launch.
- Original APK and its local data remain read-only. Work only on the isolated GitHub branch; prefer GitHub Actions for build/test validation.
