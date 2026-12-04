# Vendored Legado ICU charset detector subset

Source: LegadoTeam/legado, revision 330e606c4d57e08adc056ff8ab7a4132c784da9
Original directory: app/src/main/java/io/legado/app/lib/icu4j/

The eight Java source files in this directory are a focused copy of Legado's ICU-derived charset detector implementation. Their original per-file Unicode/IBM copyright notices are retained.

Local modification:
- CharsetDetector.java removes the ParcelFileDescriptor-specific input overload and AndroidX nullability annotations so the byte-array and InputStream detector can compile as ordinary application source. The byte-array detection algorithm and recognizer tables are retained.
- No ICU data files or unrelated ICU libraries are included.

The applicable Unicode and ICU license notices are in LICENSE.
