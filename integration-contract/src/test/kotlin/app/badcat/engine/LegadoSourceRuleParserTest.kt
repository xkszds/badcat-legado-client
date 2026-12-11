package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LegadoSourceRuleParserTest {

    @Test
    fun recognizesExplicitModesAndUpstreamDefaultInference() {
        assertEquals(LegadoRuleMode.XPATH, LegadoSourceRuleParser.parseSingle("@XPath: //a").mode)
        assertEquals(LegadoRuleMode.JSON, LegadoSourceRuleParser.parseSingle("@Json: $.items").mode)
        assertEquals(LegadoRuleMode.JSON, LegadoSourceRuleParser.parseSingle("$.items[*]").mode)
        assertEquals(LegadoRuleMode.XPATH, LegadoSourceRuleParser.parseSingle("/html/body").mode)
        assertEquals(LegadoRuleMode.DEFAULT, LegadoSourceRuleParser.parseSingle("@@div.book").mode)
        assertEquals("div.book", LegadoSourceRuleParser.parseSingle("@@div.book").rule)
    }

    @Test
    fun parsesPutVariablesAndEmbeddedGetAndJsWithoutExecutingThem() {
        val parsed = LegadoSourceRuleParser.parseSingle(
            """@put:{"page":"2","token":"abc"}@get:{token}{{page + 1}}"""
        )
        assertEquals(mapOf("page" to "2", "token" to "abc"), parsed.putValues)
        assertEquals(
            listOf(LegadoRulePart(LegadoRulePartKind.GET_VARIABLE, "token"),
                LegadoRulePart(LegadoRulePartKind.JAVASCRIPT, "page + 1")),
            parsed.parts,
        )
        assertEquals(LegadoRuleMode.REGEX, parsed.mode)
    }

    @Test
    fun extractsRegexCaptureReferencesAndReplacementSuffix() {
        val parsed = LegadoSourceRuleParser.parseSingle(
            """@XPath: //a##(\d+)##chapter-$1###"""
        )
        assertEquals(LegadoRuleMode.XPATH, parsed.mode)
        assertEquals("//a", parsed.rule)
        assertEquals("""(\d+)""", parsed.replaceRegex)
        assertEquals("chapter-$1", parsed.replacement)
        assertTrue(parsed.replaceFirst)
    }

    @Test
    fun infersRegexModeWhenTheExpressionReferencesCaptureGroups() {
        val parsed = LegadoSourceRuleParser.parseSingle("@XPath: //a[$1]")
        assertEquals(LegadoRuleMode.REGEX, parsed.mode)
        assertTrue(parsed.parts.any { it.kind == LegadoRulePartKind.CAPTURE_GROUP && it.value == "1" })
    }

    @Test
    fun splitsInlineJavaScriptAndWebJavaScriptSegments() {
        val parsed = LegadoSourceRuleParser.splitSourceRule(
            """@XPath: //a<js>result + 1</js>@webjs:window.document.title"""
        )
        assertEquals(3, parsed.size)
        assertEquals(LegadoRuleMode.XPATH, parsed[0].mode)
        assertEquals(LegadoRuleMode.JS, parsed[1].mode)
        assertEquals("result + 1", parsed[1].rule)
        assertEquals(LegadoRuleMode.WEB_JS, parsed[2].mode)
    }

    @Test
    fun supportsAllInOneLeadingColonRegexMode() {
        val parsed = LegadoSourceRuleParser.splitSourceRule(""":(\d+)""", allInOne = true)
        assertEquals(1, parsed.size)
        assertEquals(LegadoRuleMode.REGEX, parsed.single().mode)
        assertEquals("""(\d+)""", parsed.single().rule)
    }
}
