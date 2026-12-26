package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LegadoPageCssFontResolverTest {
    @Test
    fun parsesFontFaceDescriptorsAndUrlFallbacks() {
        val css = """
            @font-face {
                font-family: "Reader Serif";
                src: local("Reader Serif"), url("../fonts/reader.woff2") format("woff2"),
                     url("../fonts/reader.ttf") format("truetype");
                font-weight: 700;
                font-style: italic;
                font-display: swap;
            }
        """.trimIndent()
        val face = LegadoPageCssFontResolver.parseFontFaceRules(listOf(css))?.single()
        assertNotNull(face)
        assertEquals("reader serif", face?.family)
        assertEquals(700, face?.weight)
        assertEquals(true, face?.italic)
        assertEquals(null, face?.obliqueAngleDegrees)
        assertEquals(
            listOf("../fonts/reader.woff2", "../fonts/reader.ttf"),
            face?.urls,
        )
    }

    @Test
    fun fontFaceCommentRemovalPreservesQuotedCommentMarkers() {
        val css = """
            @font-face {
                font-family: "Reader/*Family*/";
                src: /* source comment */ url("font/*literal*/.ttf");
            }
        """.trimIndent()
        val face = LegadoPageCssFontResolver.parseFontFaceRules(listOf(css))?.single()
        assertNotNull(face)
        assertEquals("reader/*family*/", face?.family)
        assertEquals(listOf("font/*literal*/.ttf"), face?.urls)
    }

    @Test
    fun rejectsMalformedAndLocalOnlyFontFaces() {
        assertNull(
            LegadoPageCssFontResolver.parseFontFaceRules(
                listOf("""@font-face { font-family: "Reader"; src: local("Reader"); }"""),
            ),
        )
        assertNull(
            LegadoPageCssFontResolver.parseFontFaceRules(
                listOf("""@font-face { font-family: "Reader"; src: url("reader.ttf");"""),
            ),
        )
    }

    @Test
    fun rejectsFontFaceDescriptorsThatNativeTypefaceMatchingCannotRepresent() {
        val unsupportedDescriptors = listOf(
            "unicode-range: U+4E00-9FFF;",
            "font-stretch: condensed;",
            """font-feature-settings: "smcp";""",
            """font-variation-settings: "wght" 500;""",
            "size-adjust: 90%;",
            "ascent-override: 90%;",
        )
        unsupportedDescriptors.forEach { descriptor ->
            val css = """
                @font-face {
                    font-family: "Reader";
                    src: url("reader.ttf");
                    $descriptor
                }
            """.trimIndent()
            assertNull(LegadoPageCssFontResolver.parseFontFaceRules(listOf(css)))
        }
    }

    @Test
    fun rejectsUnknownFontDisplayValues() {
        val css = """
            @font-face {
                font-family: "Reader";
                src: url("reader.ttf");
                font-display: instant;
            }
        """.trimIndent()
        assertNull(LegadoPageCssFontResolver.parseFontFaceRules(listOf(css)))
    }

    @Test
    fun parsesObliqueFontFaceDescriptorsAsDistinctAngleMatchedFaces() {
        val styles = listOf("oblique" to 14f, "oblique 10deg" to 10f, "oblique -12deg" to -12f)
        styles.forEach { (style, expectedAngle) ->
            val css = """
                @font-face {
                    font-family: "Reader";
                    src: url("reader.ttf");
                    font-style: $style;
                }
            """.trimIndent()
            val face = LegadoPageCssFontResolver.parseFontFaceRules(listOf(css))?.single()
            assertNotNull(face)
            assertEquals(false, face?.italic)
            assertEquals(expectedAngle, face?.obliqueAngleDegrees)
        }
    }

    @Test
    fun rejectsObliqueFontFaceAnglesOutsideTheNativeSkewRangeOrWithUnsupportedSyntax() {
        listOf("oblique 31deg", "oblique -31deg", "oblique 10deg 20deg", "oblique 10rad", "oblique 10grad").forEach { style ->
            val css = """
                @font-face {
                    font-family: "Reader";
                    src: url("reader.ttf");
                    font-style: $style;
                }
            """.trimIndent()
            assertNull(LegadoPageCssFontResolver.parseFontFaceRules(listOf(css)))
        }
    }

    @Test
    fun obliqueFaceMatchingPrefersClosestAngleAndKeepsItalicFacesSeparate() {
        val keys = listOf("reader|400|normal", "reader|400|italic", "reader|400|oblique:10.0", "reader|400|oblique:20.0")
        assertEquals("reader|400|oblique:10.0",
            LegadoPageCssFontResolver.selectFontFaceKey(keys, "Reader", 400, false, 12f))
        assertEquals("reader|400|oblique:20.0",
            LegadoPageCssFontResolver.selectFontFaceKey(keys, "Reader", 400, false, 18f))
        assertEquals("reader|400|italic",
            LegadoPageCssFontResolver.selectFontFaceKey(keys, "Reader", 400, true))
        assertEquals("reader|400|normal",
            LegadoPageCssFontResolver.selectFontFaceKey(keys, "Reader", 400, false))
        val crossWeightKeys = listOf("reader|500|oblique:14.0", "reader|700|oblique:10.0")
        assertEquals(
            "reader|700|oblique:10.0",
            LegadoPageCssFontResolver.selectFontFaceKey(crossWeightKeys, "Reader", 500, false, 10f),
        )
    }

    @Test
    fun fontFaceSelectionUsesCssWeightSearchOrderAndPreferredStyle() {
        val family = "reader"
        assertEquals(
            "reader|900|normal",
            LegadoPageCssFontResolver.selectFontFaceKey(
                listOf("reader|700|normal", "reader|900|normal"), family, 800, false,
            ),
        )
        assertEquals(
            "reader|400|normal",
            LegadoPageCssFontResolver.selectFontFaceKey(
                listOf("reader|400|normal", "reader|700|normal"), family, 500, false,
            ),
        )
        assertEquals(
            "reader|400|italic",
            LegadoPageCssFontResolver.selectFontFaceKey(
                listOf("reader|700|normal", "reader|400|italic"), family, 700, true,
            ),
        )
    }

    @Test
    fun fontFaceKeysNormalizeFamilyAndSeparateStyleVariants() {
        assertEquals(
            "reader|400|normal",
            LegadoPageCssFontResolver.fontFaceKey("Reader", 400, false),
        )
        assertEquals(
            false,
            LegadoPageCssFontResolver.fontFaceKey("Reader", 400, false) ==
                LegadoPageCssFontResolver.fontFaceKey("reader", 400, true),
        )
        assertEquals("reader|400|oblique:14.0", LegadoPageCssFontResolver.obliqueFontFaceKey("Reader", 400, 14f))
    }
}
