# Final Badcat APK package — 2026-12-08

## Authorization
- User explicitly granted a one-time exception to package the final APK.
- This authorization is one-time only; do not reuse it for later package runs.

## Source and package
- Source branch: `integration/legado-upstream-runtime`
- Exact source commit: `f7a650d164dbd70a71d4b53a077f0f1cb9a7d778`
- Workflow branch: `one-time/apk-299d043` (reused existing one-time packaging branch; no new branch)
- Workflow commit: `82983586ae9935e4dfdaea6422dd00520d1668f5`
- Workflow run: #4 / `47976428785`
- Job: `147174816542`
- Result: SUCCESS; all package steps completed.
- Artifact: `badcat-final-debug-apk-f7a6500-one-time`
- Artifact ID: `16130887031`
- Artifact size: 17,830,044 bytes (ZIP)
- Artifact SHA-256: `babc9161b915f10b541ceaed650e01caaa010b086932a98651643d50a1a241f9`
- APK path inside artifact: `app/build/outputs/apk/debug/app-debug.apk`
- APK size: 42,774,356 bytes
- APK SHA-256: `cbda2d8d52fe9116011d2828099c17d1c18a64549cc576b7ff6f1e3075b6dd32`
- Signature: APK v3 verified; signer CN=Badcat Debug, O=Badcat, C=US.
- Signing key: one-run temporary debug key; installable as a Debug APK, not production/release signed. A later build with a different temporary key may not install as an in-place update over this APK.
- Artifact expiry: 2026-12-15T03:11:39Z.

## Scope and limitations
- Package workflow checked out and verified the exact source commit above.
- It restored and verified the pinned API-28-safe Rhino artifact, assembled the Debug APK, aligned and signed it, verified the APK checksum/signature, and uploaded the APK plus provenance.
- This packaging run is not the eight-category Layer-2 acceptance and does not certify unresolved physical-device, real-source, memory/ANR, or complete Legado compatibility gates as passed.
- Do not describe this artifact as production/release-signed.
- No main Build workflow, CI validation workflow, or other acceptance workflow was triggered by this one-time packaging task.
