package app.badcat.engine

import kotlin.test.Test
import kotlin.test.assertEquals

class LegadoSourceRuleStageParserTest {
    @Test
    fun splitsSelectorAndInlineJavaScriptInOrder() {
        assertEquals(
            listOf(
                LegadoSourceRuleStage(LegadoSourceRuleMode.DEFAULT, "div.item"),
                LegadoSourceRuleStage(LegadoSourceRuleMode.JAVASCRIPT, "return result.length;"),
                LegadoSourceRuleStage(LegadoSourceRuleMode.DEFAULT, "a@href"),
            ),
            LegadoSourceRuleStageParser.split(
                "div.item<js>return result.length;</js>a@href",
            ),
        )
    }

    @Test
    fun supportsAtJsFormAndTreatsItAsTheFinalJavaScriptStage() {
        assertEquals(
            listOf(
                LegadoSourceRuleStage(LegadoSourceRuleMode.XPATH, "//a"),
                LegadoSourceRuleStage(LegadoSourceRuleMode.JAVASCRIPT, "return result;"),
            ),
            LegadoSourceRuleStageParser.split("//a@js:return result;"),
        )
    }

    @Test
    fun identifiesWebJsStageSeparatelyFromRhinoJs() {
        assertEquals(
            listOf(
                LegadoSourceRuleStage(LegadoSourceRuleMode.DEFAULT, "div.card"),
                LegadoSourceRuleStage(LegadoSourceRuleMode.WEB_JAVASCRIPT, "document.title"),
            ),
            LegadoSourceRuleStageParser.split("div.card@webjs:document.title"),
        )
    }

    @Test
    fun resolvesExplicitAndImplicitSelectorModes() {
        assertEquals(
            listOf(
                LegadoSourceRuleStage(LegadoSourceRuleMode.XPATH, "//div"),
                LegadoSourceRuleStage(LegadoSourceRuleMode.JSON, "$.books[*]"),
                LegadoSourceRuleStage(LegadoSourceRuleMode.JSON, "$['items']"),
                LegadoSourceRuleStage(LegadoSourceRuleMode.DEFAULT, "@CSS:div.item@text"),
                LegadoSourceRuleStage(LegadoSourceRuleMode.DEFAULT, "div.card"),
            ),
            LegadoSourceRuleStageParser.split(
                "@XPath://div@Json:$.books[*]$['items']@CSS:div.item@text@@div.card",
            ),
        )
    }

    @Test
    fun preservesUpstreamLeadingColonRegexAndInitialRegexState() {
        assertEquals(
            listOf(LegadoSourceRuleStage(LegadoSourceRuleMode.REGEX, "(chapter)")),
            LegadoSourceRuleStageParser.split(":(chapter)", allInOne = true),
        )
        assertEquals(
            listOf(LegadoSourceRuleStage(LegadoSourceRuleMode.REGEX, "(chapter)")),
            LegadoSourceRuleStageParser.split("(chapter)", initialRegex = true),
        )
    }

    @Test
    fun ignoresEmptyStagesAndEmptyRules() {
        assertEquals(emptyList(), LegadoSourceRuleStageParser.split(null))
        assertEquals(emptyList(), LegadoSourceRuleStageParser.split(""))
        assertEquals(
            listOf(LegadoSourceRuleStage(LegadoSourceRuleMode.JAVASCRIPT, "return 1;")),
            LegadoSourceRuleStageParser.split("<js>return 1;</js>"),
        )
    }
}
