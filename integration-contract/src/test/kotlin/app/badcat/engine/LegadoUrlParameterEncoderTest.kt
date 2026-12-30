package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

class LegadoUrlParameterEncoderTest {
    @Test
    fun queryPreservesLegadoSafeCharactersAndValidPercentEscapes() {
        val input = "a-z_~!${'$'}&()*+,-./:;=?@[]^`{|}%2f"
        assertEquals(input, LegadoUrlParameterEncoder.encodeQuery(input))
    }

    @Test
    fun queryPercentEncodesUtf8AndUnsafeCharactersButLeavesPercentLiteral() {
        assertEquals("q=%E4%B8%AD%E6%96%87%20x%x", LegadoUrlParameterEncoder.encodeQuery("q=中文 x%x"))
    }

    @Test
    fun queryUsesRequestedCharsetWhenEncodingIsNeeded() {
        assertEquals("q=%D6%D0", LegadoUrlParameterEncoder.encodeQuery("q=中", "GBK"))
    }

    @Test
    fun formEncodesEachKeyAndValueAndOnlySplitsAtFirstEquals() {
        assertEquals("q=a%3Db+c&empty=&flag&tail=", LegadoUrlParameterEncoder.encodeForm("q=a=b c&empty=&flag&tail="))
    }

    @Test
    fun formPreservesOnlyValidExistingEscapesWhenCharsetIsImplicit() {
        assertEquals("encoded=%2f&bad=%25XZ&space=a+b", LegadoUrlParameterEncoder.encodeForm("encoded=%2f&bad=%XZ&space=a b"))
    }

    @Test
    fun explicitFormCharsetReencodesExistingPercentEscapes() {
        assertEquals("q=%252F", LegadoUrlParameterEncoder.encodeForm("q=%2F", "UTF-8"))
    }

    @Test
    fun escapeModeUsesLegacyCodeUnitEncodingForQueryAndForm() {
        assertEquals("q=%u4e2d%20a", LegadoUrlParameterEncoder.encodeQuery("q=中 a", "escape"))
        assertEquals("q=%u4e2d%20a", LegadoUrlParameterEncoder.encodeForm("q=中 a", "escape"))
    }

    @Test
    fun formPreservesEmptySegmentsAndRepeatedSeparators() {
        assertEquals("a&&b&", LegadoUrlParameterEncoder.encodeForm("a&&b&"))
    }

    @Test
    fun getQueryBeforeFragmentEncodesFragmentTextAsPartOfTheQueryLikeUpstream() {
        listOf("GET", "HEAD").forEach { method ->
            val prepared = LegadoUrlParameterEncoder.prepareRequest(
                url = "https://reader.example/search?q=中文#chapter",
                method = method,
                body = null,
                headers = emptyMap(),
            )
            assertEquals(
                "https://reader.example/search?q=%E4%B8%AD%E6%96%87%23chapter",
                prepared.url,
                method,
            )
        }
    }

    @Test
    fun getQueryAfterFragmentIsInstalledBeforeTheFragmentLikeUpstream() {
        listOf("GET", "HEAD").forEach { method ->
            val prepared = LegadoUrlParameterEncoder.prepareRequest(
                url = "https://reader.example/search#chapter?q=中文",
                method = method,
                body = null,
                headers = emptyMap(),
            )
            assertEquals(
                "https://reader.example/search?q=%E4%B8%AD%E6%96%87#chapter",
                prepared.url,
                method,
            )
        }
    }

    @Test
    fun getEmptyQueryMarkerIsPreservedLikeUpstream() {
        listOf("GET", "HEAD").forEach { method ->
            val prepared = LegadoUrlParameterEncoder.prepareRequest(
                url = "https://reader.example/search?",
                method = method,
                body = null,
                headers = emptyMap(),
            )
            assertEquals("https://reader.example/search?", prepared.url, method)
        }
    }

    @Test
    fun postContentTypeLookupMatchesAnalyzeUrlExactHeaderKey() {
        val lowerCaseOnly = LegadoUrlParameterEncoder.prepareRequest(
            url = "https://reader.example/search",
            method = "POST",
            body = "q=中文",
            headers = mapOf("content-type" to "application/json"),
        )
        val exactCase = LegadoUrlParameterEncoder.prepareRequest(
            url = "https://reader.example/search",
            method = "POST",
            body = "q=中文",
            headers = mapOf("Content-Type" to "application/json"),
        )
        assertEquals("q=%E4%B8%AD%E6%96%87", lowerCaseOnly.body)
        assertEquals("q=中文", exactCase.body)
    }

    @Test
    fun postNullBodyBecomesAnEmptyFormPayloadLikeAnalyzeUrl() {
        val prepared = LegadoUrlParameterEncoder.prepareRequest(
            url = "https://reader.example/search",
            method = "POST",
            body = null,
            headers = emptyMap(),
        )
        assertEquals("", prepared.body)
    }

    @Test
    fun postXmlBodyWithoutExactContentTypeRemainsUnencoded() {
        val xml = "<query>中文</query>"
        val prepared = LegadoUrlParameterEncoder.prepareRequest(
            url = "https://reader.example/search",
            method = "POST",
            body = xml,
            headers = emptyMap(),
        )
        assertEquals(xml, prepared.body)
    }

    @Test
    fun postJsonDetectionMatchesUpstreamBoundaryShapeWithoutParsing() {
        val malformedObject = LegadoUrlParameterEncoder.prepareRequest(
            url = "https://reader.example/search",
            method = "POST",
            body = " {not-valid-json} ",
            headers = emptyMap(),
        )
        val malformedArray = LegadoUrlParameterEncoder.prepareRequest(
            url = "https://reader.example/search",
            method = "POST",
            body = "[not-valid-json]",
            headers = emptyMap(),
        )
        assertEquals(" {not-valid-json} ", malformedObject.body)
        assertEquals("[not-valid-json]", malformedArray.body)
    }

    @Test
    fun postXmlDetectionRequiresBothTrimmedBoundaryCharacters() {
        val incompleteXml = LegadoUrlParameterEncoder.prepareRequest(
            url = "https://reader.example/search",
            method = "POST",
            body = "<query>unfinished",
            headers = emptyMap(),
        )
        val completeXml = LegadoUrlParameterEncoder.prepareRequest(
            url = "https://reader.example/search",
            method = "POST",
            body = " <query>中文</query> ",
            headers = emptyMap(),
        )
        assertEquals("%3Cquery%3Eunfinished", incompleteXml.body)
        assertEquals(" <query>中文</query> ", completeXml.body)
    }

    @Test
    fun postWhitespaceBodyWithExplicitContentTypeBecomesEmptyFormPayload() {
        val prepared = LegadoUrlParameterEncoder.prepareRequest(
            url = "https://reader.example/search",
            method = "POST",
            body = "   ",
            headers = mapOf("Content-Type" to "application/custom"),
        )
        assertEquals("", prepared.body)
    }

    @Test
    fun invalidCharsetIsRejected() {
        assertFails { LegadoUrlParameterEncoder.encodeForm("q=value", "not-a-real-charset") }
    }
}
