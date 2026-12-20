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
