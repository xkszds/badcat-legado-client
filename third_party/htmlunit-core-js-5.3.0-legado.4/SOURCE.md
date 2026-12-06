# htmlunit-core-js 5.3.0-legado.4

This binary is built from the following public source revisions:

- Packaging: `mgz0227/htmlunit-core-js@3eb5071cdca4a357119d1063a53d5f2d47984ed2`
- Rhino: `mgz0227/htmlunit-rhino-fork@76460c0312bfd351df6f2bb11168102cdb54170a`

`rhinoDiff.txt` records the Rhino changes from upstream merge base
`46d0904a3b4a1adc014a0d53d66a91b699a548de` to the pinned fork revision.

Build command:

```shell
mvn --batch-mode -T 1 -U clean install -Dmaven.test.skip=true -Dgpg.skip=true -Dmaven.javadoc.skip=true -Dmaven.compiler.showWarnings=false
```

SHA-256 of `htmlunit-core-js-5.3.0-legado.4.jar`:

```text
d720f34285515025e4ccc80a5b92aed42cb26c03a7715ca53583d2c74ae51df7
```

Licensing records from both source revisions are bundled in this APK asset
directory and preserved in the source tree:

- The packaging revision declares Apache License 2.0 in its POM, while its
  `LICENSE.txt` states that the generated JavaScript engine is provided under
  MPL 2.0.
- The Rhino revision is MPL 2.0 and includes additional third-party notices.
- `LICENSE-core-js.txt`, `LICENSE.txt`, `LICENSE-APACHE-2.0.txt`, `NOTICE.txt`,
  `NOTICE-tools.txt`, and `rhinoDiff.txt` contain those original records,
  referenced license texts, and source changes. The JAR itself does not embed
  them; Android packaging includes this directory unchanged in the APK assets.

The corresponding source remains available from the exact revisions above.

## Badcat API 28 compatibility derivative

The production artifact coordinate is `org.htmlunit:htmlunit-core-js:5.3.0-legado.4-badcat.1`.
It is rebuilt from the exact two source revisions above, applying `SlotMapOwner.patch` only.
The patch removes the API-33-only `VarHandle.compareAndExchange` linkage from
`SlotMapOwner.ThreadedAccess`, uses a volatile slot-map reference, and performs the
compare-and-replace under the owner monitor. The method preserves compare-and-exchange
witness semantics: it returns the previous/current map and only publishes the replacement
when the observed map is the expected old map.

The reproducible restore/build entry point is
`.github/scripts/restore-api28-safe-pinned-rhino.sh`. It verifies both upstream commits,
applies the checked-in patch, rebuilds the repackaged HtmlUnit JAR, checks the resulting
bytecode for unsupported VarHandle linkage, and writes the artifact into the local Maven
repository. The exact generated JAR SHA-256 is recorded per CI run in
`build/pinned-htmlunit-slotmap-api28/artifact.sha256`; it is not a fixed hash because the
Maven manifest includes the build timestamp.
