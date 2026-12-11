package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class LegadoSourceRulePreparerTest {

    private open class Context : LegadoSourceRuleContext {
        val variables = linkedMapOf<String, String>()
        override fun getVariable(name: String): String = variables[name].orEmpty()
        override fun putVariable(name: String, value: String) { variables[name] = value }
        override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> =
            EngineResult.Success(if (rule == "nextPage") "3" else "nested:$rule")
        override fun evaluateJavaScript(script: String, content: Any?): EngineResult<String> =
            EngineResult.Success("js:$script")
    }

    @Test
    fun evaluatesPutRulesInOrderBeforeResolvingGetVariables() {
        val context = Context()
        val parsed = LegadoSourceRuleParser.parseSingle(
            """@put:{"page":"2"}@put:{"page":"nextPage","token":"abc"}@get:{page}/book"""
        )
        val prepared = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, "<html/>", context),
        ).value
        assertEquals("3/book", prepared.expression)
        assertEquals("3", context.variables["page"])
        assertEquals("abc", context.variables["token"])
    }

    @Test
    fun expandsCaptureGroupsAndDistinguishesNestedRulesFromInlineJavaScript() {
        val context = Context()
        val parsed = LegadoSourceRuleParser.parseSingle(
            """@get:{token}-$1-{{page + 1}}-{{@XPath: //a}}"""
        )
        context.variables["token"] = "saved"
        val prepared = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, listOf("whole", "capture-one"), context),
        ).value
        assertEquals("saved-capture-one-js:page + 1-nested:@XPath: //a", prepared.expression)
    }

    @Test
    fun separatesReplacementSuffixOnlyAfterDynamicPartsAreExpanded() {
        val context = Context()
        val parsed = LegadoSourceRuleParser.parseSingle("""title-{{suffix}}##old##new###""")
        val prepared = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, null, context),
        ).value
        assertEquals("title-js:suffix", prepared.expression)
        assertEquals("old", prepared.replacement.replaceRegex)
        assertEquals("new", prepared.replacement.replacement)
        assertEquals(true, prepared.replacement.replaceFirst)
    }

    @Test
    fun propagatesNestedRuleFailuresWithoutReturningAPreparedSelector() {
        val context = object : Context() {
            override fun evaluateNestedRule(rule: String, content: Any?): EngineResult<String> =
                EngineResult.Failure(EngineErrorCode.PARSE, "nested failed")
        }
        val parsed = LegadoSourceRuleParser.parseSingle("@get:{missing}")
        val result = LegadoSourceRulePreparer.prepare(parsed, null, context)
        assertEquals(EngineErrorCode.PARSE, assertIs<EngineResult.Failure>(result).code)
    }
    @Test
    fun appliesUpstreamSourceRuleFirstReplacementSemantics() {
        assertEquals(
            "chapter-12",
            assertIs<EngineResult.Success<String>>(
                LegadoRegexElementEvaluator.replaceSourceRule("chapter-12-tail", "(\\\\d+)", "chapter-\$1", true),
            ).value,
        )
        assertEquals(
            "",
            assertIs<EngineResult.Success<String>>(
                LegadoRegexElementEvaluator.replaceSourceRule("no match", "(\\\\d+)", "x", true),
            ).value,
        )
        assertEquals(
            "x x",
            assertIs<EngineResult.Success<String>>(
                LegadoRegexElementEvaluator.replaceSourceRule("1 2", "\\\\d+", "x", false),
            ).value,
        )
    }

    @Test
    fun captureReferencesFollowUpstreamListAndNonListFallbackRules() {
        val context = Context()
        val parsed = LegadoSourceRuleParser.parseSingle("item-\$0-\$1")
        val listResult = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, listOf("whole"), context),
        ).value
        assertEquals("item-\$0-", listResult.expression)

        val scalarResult = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, "scalar", context),
        ).value
        assertEquals("item-\$0-\$1", scalarResult.expression)
    }

    @Test
    fun fallsBackToLiteralReplacementWhenFirstReplacementPatternIsInvalid() {
        assertEquals(
            "replacement",
            assertIs<EngineResult.Success<String>>(
                LegadoRegexElementEvaluator.replaceSourceRule("source", "[", "replacement", true),
            ).value,
        )
    }


    @Test
    fun appliesPreparedSourceRuleReplacementAfterDynamicExpansion() {
        val context = Context()
        val regular = LegadoSourceRuleParser.parseSingle("title##old##new")
        val regularPrepared = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(regular, null, context),
        ).value
        assertEquals(
            listOf("a new value"),
            assertIs<EngineResult.Success<List<String>>>(
                regularPrepared.applyReplacement(listOf("a old value")),
            ).value,
        )

        val first = LegadoSourceRuleParser.parseSingle("title##old##new###")
        val firstPrepared = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(first, null, context),
        ).value
        assertEquals(
            listOf("new"),
            assertIs<EngineResult.Success<List<String>>>(
                firstPrepared.applyReplacement(listOf("a old value")),
            ).value,
        )
    }


    @Test
    fun recognizesSingleSlashXPathAsAnEmbeddedRuleReference() {
        val parsed = LegadoSourceRuleParser.parseSingle("{{/html/body/h1/text()}}")
        val prepared = assertIs<EngineResult.Success<PreparedLegadoSourceRule>>(
            LegadoSourceRulePreparer.prepare(parsed, "<h1>Title</h1>", Context()),
        ).value
        assertEquals("nested:/html/body/h1/text()", prepared.expression)
    }

}
