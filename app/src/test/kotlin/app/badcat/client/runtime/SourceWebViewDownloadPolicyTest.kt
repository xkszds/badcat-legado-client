package app.badcat.client.runtime

import app.badcat.engine.EngineResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceWebViewDownloadPolicyTest {
    @Test
    fun downloadAndImportAnalyzeUrlCallsDefaultToZeroRetries() {
        val result = SourceWebViewDownloadPolicy.resolve(
            "https://reader.example/",
            "/assets/script.js",
        )
        assertTrue(result is EngineResult.Success)
        assertEquals(0, (result as EngineResult.Success).value.retryCount)
    }

    @Test
    fun explicitUrlOptionRetryOverridesAnalyzeUrlDefault() {
        val result = SourceWebViewDownloadPolicy.resolve(
            "https://reader.example/",
            """/assets/file.bin, {"retry":3}""",
        )
        assertTrue(result is EngineResult.Success)
        assertEquals(3, (result as EngineResult.Success).value.retryCount)
    }

    @Test
    fun suffixIgnoresQueryFragmentAndUrlOption() {
        assertEquals(
            "js",
            SourceWebViewDownloadPolicy.fileExtension(
                "https://reader.example/assets/app.min.js?version=4#top",
                null,
            ),
        )
        assertEquals(
            "woff2",
            SourceWebViewDownloadPolicy.fileExtension(
                """/assets/font.bin, {"type":"woff2"}""",
                "woff2",
            ),
        )
    }

    @Test
    fun missingOrIllegalSuffixUsesPinnedLegadoExtFallback() {
        assertEquals("ext", SourceWebViewDownloadPolicy.fileExtension("/download?id=7", null))
        assertEquals("ext", SourceWebViewDownloadPolicy.fileExtension("/asset.longext", null))
        assertEquals("ext", SourceWebViewDownloadPolicy.fileExtension("/asset.", null))
    }

    @Test
    fun decodesBase64DataUriAndIgnoresDefaultBase64Whitespace() {
        val bytes = SourceWebViewDownloadPolicy.decodeBase64DataUri(
            "data:application/octet-stream;base64,AAEC\n/w==",
        )
        assertEquals(listOf(0x00, 0x01, 0x02, 0xFF), bytes?.map { it.toInt() and 0xFF })
    }

    @Test
    fun dataUriTypeOptionOverridesExtFallbackLikeAnalyzeUrl() {
        val url = """data:image/png;base64,iVBORw0KGgo=, {"type":"png"}"""
        assertEquals("png", SourceWebViewDownloadPolicy.dataUriFileExtension(url))
        assertEquals("ext", SourceWebViewDownloadPolicy.dataUriFileExtension("data:image/png;base64,iVBORw0KGgo="))
    }

    @Test
    fun dataUriDecoderRejectsNonBase64MalformedAndOversizedValues() {
        assertTrue(SourceWebViewDownloadPolicy.decodeBase64DataUri("https://reader.example/file") == null)
        assertTrue(runCatching {
            SourceWebViewDownloadPolicy.decodeBase64DataUri("data:text/plain,hello")
        }.isFailure)
        assertTrue(runCatching {
            SourceWebViewDownloadPolicy.decodeBase64DataUri("data:text/plain;base64,@@@")
        }.isFailure)
        assertTrue(runCatching {
            SourceWebViewDownloadPolicy.decodeBase64DataUri(
                "data:text/plain;base64,QUJD",
                maxEncodedChars = 3,
            )
        }.isFailure)
        assertTrue(runCatching {
            SourceWebViewDownloadPolicy.decodeBase64DataUri(
                "data:text/plain;base64,QUJD",
                maxBytes = 2,
            )
        }.isFailure)
    }

    @Test
    fun decodesHexFileBytesAndRejectsMalformedOrOversizedInput() {
        assertEquals(listOf(0x00, 0xAB, 0xFF), SourceWebViewDownloadPolicy.decodeHexContent("00abff").map { it.toInt() and 0xFF })
        assertTrue(runCatching { SourceWebViewDownloadPolicy.decodeHexContent("0") }.isFailure)
        assertTrue(runCatching { SourceWebViewDownloadPolicy.decodeHexContent("gg") }.isFailure)
    }

    @Test
    fun fiveCharacterSuffixIsAccepted() {
        assertEquals("woff2", SourceWebViewDownloadPolicy.fileExtension("/font.woff2", null))
    }
}
