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
    fun rejectsObliqueFontStyleBecauseNativeTypefaceCannotRepresentIt() {
        listOf("oblique", "oblique 10deg", "oblique -12deg").forEach { style ->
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
    }
}
