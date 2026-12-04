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
