# Legado licensing and distribution checklist

Legado is published under GPL-3.0. Before distributing a combined client that incorporates Legado code or creates a derivative/combined work, review the exact pinned upstream revision and satisfy the applicable GPL-3.0 obligations.

## Required project controls

- Record the exact upstream repository URL, commit SHA, retrieval date and license file for every incorporated Legado component.
- Preserve copyright notices, license texts and modification notices.
- Identify modified files and describe material modifications.
- Provide the complete corresponding source code for the covered combined work in the manner required by GPL-3.0.
- Include required build/install scripts and interface definition materials where applicable.
- Ensure recipients receive the license and no additional restrictions inconsistent with GPL-3.0.
- Review distribution of app stores, direct APKs and source archives separately with qualified counsel if needed.

## Current state

The repository pins Legado revision `330e606c4d57e08adc056ff8ab7a4132c784da9`. The Android CI workflow downloads the pinned Rhino JAR and 12 Rhino extension source files (including XML implementation classes) from that upstream revision into the build workspace; those downloaded files are not currently committed as ordinary repository source files. The resulting debug APK therefore includes upstream Legado/Rhino components. The project also carries the upstream GPL-3.0 license text under `third_party/legado/LICENSE`.

Before distributing any combined APK, verify the exact license and notice obligations for every included upstream component and dependency, publish complete corresponding source for the distributed build (including the workflow-retrieved files and modifications), and ensure the source archive/build instructions reproduce the artifact. This document is a compliance gate, not a legal opinion.

## Release must be blocked if

- The upstream revision or its license cannot be identified.
- Required corresponding source cannot be supplied.
- Third-party assets or dependencies have incompatible or unreviewed terms.
- A release artifact is built from source that is not represented by the published source archive.


## HTML4 entity decoding dependency

- `org.apache.commons:commons-text:1.13.1` — Apache License 2.0. The Android app uses `StringEscapeUtils.unescapeHtml4` to match the pinned Legado `AnalyzeRule.getString()` scalar-result semantics. The version matches the pinned upstream dependency catalog; preserve the version and include the corresponding license/notice in release source and dependency notices.


## JsoupXpath app-side API exposure

- `cn.wanghaomiao:JsoupXpath:2.5.3` — Apache License 2.0. The Android host declares the same pinned version directly because the Rhino XPath facade delegates to the retained JXNode and Jsoup Element API. Keep the version aligned with `integration-contract` and include the dependency license/notice in release materials.


## Vendored ICU charset detector subset

The app vendors eight ICU-derived Java charset detector files from Legado revision 330e606c4d57e08adc056ff8ab7a4132c784da9 under app/src/main/java/io/legado/app/lib/icu4j. Their original per-file Unicode/IBM copyright headers are retained. The focused local adaptation removes only CharsetDetector's ParcelFileDescriptor overload and AndroidX nullability annotations; byte-array/InputStream detection remains. The applicable Unicode and ICU license texts and provenance/modification notice are recorded in third_party/legado/icu4j/. No additional binary dependency is added.


## 2026-12-05 RAR/7z native archive dependency audit — incomplete, do not integrate yet

The pinned Legado archive wrapper candidate is zhanghai/libarchive-android tag v1.1.6, resolved to commit d3ee9c472173fcaf28e737f59dd34ef6cf3d1c88. Its root wrapper license is Apache-2.0. The wrapper bundles native source submodules at these exact commits:

| Component | Pinned submodule commit | License evidence / status |
|---|---|---|
| libarchive | 9525f90ca4bd14c7b335e2f8c84a4607b0af6bdf | COPYING documents mixed per-file terms (BSD-style, UC Regents, public domain and selected CC0/OpenSSL/Apache files); each compiled file still needs review |
| bzip2 | 6a8690fc8d26c815e798c588f796eabe9d684cf0 | GitLab-hosted submodule; exact license file and compiled-file notices not yet retrieved |
| lz4 | ebb370ca83af193212df4dcbadcc5d87bc0de2f0 | Repository license says lib/ is BSD-2-Clause and other directories are GPL-2.0-or-later; confirm the exact compiled source set |
| mbedTLS | 2fc8413bfcb51354c8e679141b17b3f1a5942561 | LICENSE offers Apache-2.0 OR GPL-2.0-or-later; confirm exact compiled files and notices |
| XZ/liblzma | a522a226545730551f7e7c2685fab27cf567746c | COPYING says liblzma is 0BSD; build scripts and non-library files have other terms |
| zstd | f8745da6ff1ad1e7bab384bd1f9d742439278e99 | Exact pinned tree/license retrieval remains unresolved |

The wrapper library/build.gradle specifies NDK 28.1.13356709, minSdk 21 and compileSdk 36, and delegates native compilation to CMake. No explicit abiFilters are declared there; actual published AAR ABI contents have not been verified. This is not sufficient for dependency approval. Keep RAR/7z disabled until the missing license/source-file and ABI checks are complete, and include all required notices/source if the library is later adopted.
