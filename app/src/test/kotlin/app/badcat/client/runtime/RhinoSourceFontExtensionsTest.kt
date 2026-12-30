package app.badcat.client.runtime

import io.legado.app.model.analyzeRule.QueryTTF
import app.badcat.engine.SourceHttpResponse
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class RhinoSourceFontExtensionsTest {
    private fun fontBytes(): ByteArray =
        requireNotNull(javaClass.getResourceAsStream("/legado/number.ttf")).use { it.readBytes() }

    private fun extensions(fetch: (String) -> ByteArray = { error("Unexpected URL fetch") }) =
        RhinoSourceFontExtensions(
            fetchFontBytes = fetch,
            decodeBase64 = { value ->
                value?.takeUnless(String::isBlank)?.let(Base64.getDecoder()::decode)
            },
        )

    @Test
    fun parsesPinnedFontAndExposesBidirectionalGlyphMappings() {
        val font = QueryTTF(fontBytes())
        assertTrue(font.unicodeToGlyphId.isNotEmpty())
        assertTrue(font.glyphToUnicode.isNotEmpty())
        val mapping = font.glyphToUnicode.entries.first()
        assertEquals(mapping.value, font.getUnicodeByGlyf(mapping.key))
        assertNotNull(font.getGlyfByUnicode(mapping.value))
    }

    @Test
    fun queryTtfSupportsByteArrayBase64AndAbsoluteHttpUrlInputs() {
        val bytes = fontBytes()
        val helper = extensions { url ->
            assertEquals("https://font.example.test/number.ttf", url)
            bytes
        }

        assertNotNull(helper.queryTTF(bytes, false))
        assertNotNull(helper.queryTTF(Base64.getEncoder().encodeToString(bytes), false))
        assertNotNull(helper.queryTTF("https://font.example.test/number.ttf", false))
        assertNull(helper.queryTTF(42, false))
        assertNull(helper.queryTTF("", false))
    }

    @Test
    fun queryTtfUsesFourEntryProcessCacheAndHonorsCacheSwitch() {
        val bytes = fontBytes()
        val helper = extensions()
        val first = helper.queryTTF(bytes, true)
        val second = helper.queryTTF(bytes, true)
        val uncached = helper.queryTTF(bytes, false)

        assertNotNull(first)
        assertSame(first, second)
        assertNotSame(first, uncached)
    }

    @Test
    fun bridgeUsesRawAnalyzeUrlBytesForRemoteQueryTtf() {
        val bytes = fontBytes()
        val bridge = RhinoSafeSourceJavaExtensions(
            sourceId = "font-byte-bridge",
            store = InMemorySourceScriptKeyValueStore,
            httpConnectBytesRequest = { url ->
                assertEquals("https://font.example.test/number.ttf", url)
                SourceHttpResponse(
                    statusCode = 200,
                    finalUrl = url,
                    body = "",
                    bodyBytes = bytes,
                )
            },
        )

        assertNotNull(bridge.queryTTF("https://font.example.test/number.ttf", false))
    }

    @Test
    fun replaceFontMapsGlyphsAndOptionallyFiltersMissingGlyphs() {
        val helper = extensions()
        val font = requireNotNull(helper.queryTTF(fontBytes(), false))
        val mappedCodePoint = font.glyphToUnicode.values.first()
        val mappedText = String(Character.toChars(mappedCodePoint))
        assertEquals(mappedText, helper.replaceFont(mappedText, font, font, false))

        val missingCodePoint = (0xE000..0xF8FF).first { !font.unicodeToGlyphId.containsKey(it) }
        val missingText = String(Character.toChars(missingCodePoint))
        assertEquals("", helper.replaceFont(missingText, font, font, true))
        assertEquals(missingText, helper.replaceFont(missingText, font, font, false))
    }
}
