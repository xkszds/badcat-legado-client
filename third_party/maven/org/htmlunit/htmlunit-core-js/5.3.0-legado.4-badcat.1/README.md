# API 28-safe pinned Legado Rhino artifact

Maven coordinate: `org.htmlunit:htmlunit-core-js:5.3.0-legado.4-badcat.1`.

This artifact is built from the exact pinned Legado HtmlUnit fork sources:
- Rhino fork: `mgz0227/htmlunit-rhino-fork@76460c0312bfd351df6f2bb11168102cdb54170a`
- Packaging: `mgz0227/htmlunit-core-js@3eb5071cdca4a357119d1063a53d5f2d47984ed2`

The build applies the repository-tracked `third_party/htmlunit-core-js-5.3.0-legado.4/SlotMapOwner.patch`.
That patch removes API-33-only VarHandle linkage from SlotMap promotion, uses a volatile
map reference, and implements the compare-and-replace witness contract under the owner
monitor. It does not substitute stock Rhino or discard Legado fork changes.

Build/restore: `.github/scripts/restore-api28-safe-pinned-rhino.sh`.
The JAR is intentionally generated from pinned source in CI and is not committed as an
opaque binary. The script verifies source commit IDs, patch application, class bytecode,
and writes the JAR into this Maven directory before Gradle resolves it.

The original upstream coordinate `5.3.0-legado.4` remains as an unmodified diagnostic
baseline only. Production uses `5.3.0-legado.4-badcat.1`.
