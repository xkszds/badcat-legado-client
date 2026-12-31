package app.badcat.client.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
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
        val styles = listOf(
            "oblique" to 14f,
            "oblique 0deg" to 0f,
            "oblique 10deg" to 10f,
            "oblique -12deg" to -12f,
        )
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
    fun obliqueFaceMatchingUsesCssDirectionalAngleSearchAndFallbackOrder() {
        val positiveLarge = listOf("reader|400|oblique:10.0", "reader|400|oblique:20.0")
        assertEquals(
            "reader|400|oblique:20.0",
            LegadoPageCssFontResolver.selectFontFaceKey(positiveLarge, "Reader", 400, false, 12f),
        )
        assertEquals(
            "reader|400|oblique:20.0",
            LegadoPageCssFontResolver.selectFontFaceKey(positiveLarge, "Reader", 400, false, 18f),
        )

        val positiveSmall = listOf("reader|400|oblique:8.0", "reader|400|oblique:12.0")
        assertEquals(
            "reader|400|oblique:8.0",
            LegadoPageCssFontResolver.selectFontFaceKey(positiveSmall, "Reader", 400, false, 10f),
        )

        val negativeLarge = listOf("reader|400|oblique:-10.0", "reader|400|oblique:-20.0")
        assertEquals(
            "reader|400|oblique:-20.0",
            LegadoPageCssFontResolver.selectFontFaceKey(negativeLarge, "Reader", 400, false, -12f),
        )
        val negativeSmall = listOf("reader|400|oblique:-8.0", "reader|400|oblique:-12.0")
        assertEquals(
            "reader|400|oblique:-8.0",
            LegadoPageCssFontResolver.selectFontFaceKey(negativeSmall, "Reader", 400, false, -10f),
        )

        val oppositeWithNormal = listOf("reader|400|normal", "reader|400|oblique:-10.0")
        assertEquals(
            "reader|400|normal",
            LegadoPageCssFontResolver.selectFontFaceKey(
                oppositeWithNormal, "Reader", 400, false, 20f,
            ),
        )
        val oppositeWithItalic = listOf("reader|400|italic", "reader|400|oblique:-10.0")
        assertEquals(
            "reader|400|italic",
            LegadoPageCssFontResolver.selectFontFaceKey(
                oppositeWithItalic, "Reader", 400, false, 20f,
            ),
        )
        val sameDirectionWithNormal = oppositeWithNormal + "reader|400|oblique:14.0"
        assertEquals(
            "reader|400|oblique:14.0",
            LegadoPageCssFontResolver.selectFontFaceKey(
                sameDirectionWithNormal, "Reader", 400, false, 12f,
            ),
        )
    }

    @Test
    fun zeroDegreeObliqueRequestUsesTheNonNegativeBelowElevenDegreeSearchOrder() {
        val withPositiveAndNormal = listOf(
            "reader|400|normal",
            "reader|400|oblique:12.0",
            "reader|400|oblique:8.0",
        )
        assertEquals(
            "reader|400|oblique:8.0",
            LegadoPageCssFontResolver.selectFontFaceKey(
                withPositiveAndNormal, "Reader", 400, false, 0f,
            ),
        )

        val withExactZero = withPositiveAndNormal + "reader|400|oblique:0.0"
        assertEquals(
            "reader|400|oblique:0.0",
            LegadoPageCssFontResolver.selectFontFaceKey(
                withExactZero, "Reader", 400, false, 0f,
            ),
        )

        val syntheticBeforeItalicAndOpposite = listOf(
            "reader|400|oblique:-8.0",
            "reader|400|italic",
            "reader|400|normal",
        )
        assertEquals(
            "reader|400|normal",
            LegadoPageCssFontResolver.selectFontFaceKey(
                syntheticBeforeItalicAndOpposite, "Reader", 400, false, 0f,
            ),
        )

        val italicBeforeOpposite = listOf(
            "reader|400|oblique:-8.0",
            "reader|400|italic",
        )
        assertEquals(
            "reader|400|italic",
            LegadoPageCssFontResolver.selectFontFaceKey(
                italicBeforeOpposite, "Reader", 400, false, 0f,
            ),
        )

        assertEquals(
            "reader|400|oblique:-8.0",
            LegadoPageCssFontResolver.selectFontFaceKey(
                listOf("reader|400|oblique:-12.0", "reader|400|oblique:-8.0"),
                "Reader", 400, false, 0f,
            ),
        )
    }

    @Test
    fun normalStyleMatchingChecksNonNegativeObliqueFacesBeforeNormalAndItalic() {
        assertEquals(
            "reader|400|oblique:0.0",
            LegadoPageCssFontResolver.selectFontFaceKey(
                listOf(
                    "reader|400|normal",
                    "reader|400|italic",
                    "reader|400|oblique:8.0",
                    "reader|400|oblique:0.0",
                    "reader|400|oblique:-8.0",
                ),
                "Reader", 400, false,
            ),
        )
        assertEquals(
            "reader|400|oblique:8.0",
            LegadoPageCssFontResolver.selectFontFaceKey(
                listOf("reader|400|normal", "reader|400|oblique:8.0", "reader|400|oblique:-8.0"),
                "Reader", 400, false,
            ),
        )
        assertEquals(
            "reader|400|normal",
            LegadoPageCssFontResolver.selectFontFaceKey(
                listOf("reader|400|italic", "reader|400|normal", "reader|400|oblique:-8.0"),
                "Reader", 400, false,
            ),
        )
        assertEquals(
            "reader|700|oblique:8.0",
            LegadoPageCssFontResolver.selectFontFaceKey(
                listOf("reader|400|normal", "reader|700|oblique:8.0"),
                "Reader", 400, false,
            ),
        )
    }

    @Test
    fun italicStyleMatchingUsesPositiveObliqueFacesBeforeNormalFallback() {
        assertEquals(
            "reader|400|italic",
            LegadoPageCssFontResolver.selectFontFaceKey(
                listOf("reader|400|normal", "reader|400|oblique:14.0", "reader|400|italic"),
                "Reader", 400, true,
            ),
        )
        assertEquals(
            "reader|400|oblique:12.0",
            LegadoPageCssFontResolver.selectFontFaceKey(
                listOf(
                    "reader|400|normal",
                    "reader|400|oblique:8.0",
                    "reader|400|oblique:14.0",
                    "reader|400|oblique:12.0",
                    "reader|400|oblique:-8.0",
                ),
                "Reader", 400, true,
            ),
        )
        assertEquals(
            "reader|400|oblique:12.0",
            LegadoPageCssFontResolver.selectFontFaceKey(
                listOf("reader|400|oblique:14.0", "reader|400|oblique:12.0"),
                "Reader", 400, true,
            ),
        )
        assertEquals(
            "reader|400|oblique:8.0",
            LegadoPageCssFontResolver.selectFontFaceKey(
                listOf("reader|400|normal", "reader|400|oblique:8.0", "reader|400|oblique:-8.0"),
                "Reader", 400, true,
            ),
        )
        assertEquals(
            "reader|400|normal",
            LegadoPageCssFontResolver.selectFontFaceKey(
                listOf("reader|400|normal", "reader|400|oblique:-8.0"),
                "Reader", 400, true,
            ),
        )
    }

    @Test
    fun zeroDegreeObliqueFaceIsNotTreatedAsNormalForNonzeroObliqueRequests() {
        assertEquals(
            "reader|400|normal",
            LegadoPageCssFontResolver.selectFontFaceKey(
                listOf("reader|400|oblique:0.0", "reader|400|normal", "reader|400|italic"),
                "Reader", 400, false, 20f,
            ),
        )
        assertEquals(
            "reader|400|italic",
            LegadoPageCssFontResolver.selectFontFaceKey(
                listOf("reader|400|oblique:0.0", "reader|400|italic"),
                "Reader", 400, false, 20f,
            ),
        )
        assertEquals(
            "reader|400|oblique:0.0",
            LegadoPageCssFontResolver.selectFontFaceKey(
                listOf("reader|400|oblique:0.0"),
                "Reader", 400, false, -20f,
            ),
        )
    }

    @Test
    fun obliqueAngleSearchPrecedesCssWeightMatching() {
        val angleFirst = listOf(
            "reader|500|oblique:14.0",
            "reader|700|oblique:10.0",
        )
        assertEquals(
            "reader|500|oblique:14.0",
            LegadoPageCssFontResolver.selectFontFaceKey(
                angleFirst, "Reader", 700, false, 12f,
            ),
        )
        val sameAngleWeight = listOf(
            "reader|400|oblique:14.0",
            "reader|700|oblique:14.0",
        )
        assertEquals(
            "reader|700|oblique:14.0",
            LegadoPageCssFontResolver.selectFontFaceKey(
                sameAngleWeight, "Reader", 700, false, 12f,
            ),
        )
        val italicKeys = listOf("reader|400|normal", "reader|400|italic")
        assertEquals(
            "reader|400|italic",
            LegadoPageCssFontResolver.selectFontFaceKey(italicKeys, "Reader", 400, true),
        )
        assertEquals(
            "reader|400|normal",
            LegadoPageCssFontResolver.selectFontFaceKey(italicKeys, "Reader", 400, false),
        )
    }

    @Test
    fun obliqueMatchingPreservesItalicTypefaceWhenUsedAsLastResort() {
        val key = LegadoPageCssFontResolver.fontFaceKey("Reader", 400, true)
        val face = android.graphics.Typeface.create(
            "serif",
            android.graphics.Typeface.ITALIC,
        )
        val resolved = LegadoPageCssFontResolver.resolveTypefaceMatch(
            "Reader", 400, false, 20f, mapOf(key to face),
        )
        assertNotNull(resolved)
        assertEquals(false, resolved?.matchedObliqueFace)
        assertEquals(
            true,
            ((resolved?.typeface?.style ?: 0) and android.graphics.Typeface.ITALIC) != 0,
        )
    }

    @Test
    fun selectedObliqueFaceIsPreservedWhenUsedForNormalOrItalicStyleFallback() {
        val key = LegadoPageCssFontResolver.obliqueFontFaceKey("Reader", 400, 14f)
        val face = android.graphics.Typeface.create(
            "serif",
            android.graphics.Typeface.NORMAL,
        )
        val normalFallback = LegadoPageCssFontResolver.resolveTypefaceMatch(
            "Reader", 400, false, null, mapOf(key to face),
        )
        assertNotNull(normalFallback)
        assertEquals(true, normalFallback?.matchedObliqueFace)
        assertEquals(0f, normalFallback?.obliqueResidualSkewX ?: Float.NaN, 0.0001f)

        val italicFallback = LegadoPageCssFontResolver.resolveTypefaceMatch(
            "Reader", 400, true, null, mapOf(key to face),
        )
        assertNotNull(italicFallback)
        assertEquals(true, italicFallback?.matchedObliqueFace)
        assertEquals(0f, italicFallback?.obliqueResidualSkewX ?: Float.NaN, 0.0001f)
    }

    @Test
    fun obliqueFaceMatchingComputesOnlyTheResidualShearForTheRequestedAngle() {
        val face = android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL)
        val key = LegadoPageCssFontResolver.obliqueFontFaceKey("Reader", 400, 10f)
        val exact = LegadoPageCssFontResolver.resolveTypefaceMatch(
            "Reader", 400, false, 10f, mapOf(key to face),
        )
        assertNotNull(exact)
        assertEquals(true, exact?.matchedObliqueFace)
        assertEquals(0f, exact?.obliqueResidualSkewX ?: Float.NaN, 0.0001f)

        val requested = LegadoPageCssFontResolver.resolveTypefaceMatch(
            "Reader", 400, false, 20f, mapOf(key to face),
        )
        assertNotNull(requested)
        val expected = (-kotlin.math.tan(Math.toRadians(20.0)) +
            kotlin.math.tan(Math.toRadians(10.0))).toFloat()
        assertEquals(expected, requested?.obliqueResidualSkewX ?: Float.NaN, 0.0001f)
        assertEquals(
            (-kotlin.math.tan(Math.toRadians(-12.0)) +
                kotlin.math.tan(Math.toRadians(10.0))).toFloat(),
            LegadoPageCssFontResolver.obliqueResidualSkewX(-12f, 10f),
            0.0001f,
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
