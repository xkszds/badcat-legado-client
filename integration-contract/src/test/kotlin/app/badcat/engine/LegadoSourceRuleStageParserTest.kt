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
    fun resolvesExplicitAndImplicitSelectorModesForIndividualStages() {
        assertEquals(
            listOf(LegadoSourceRuleStage(LegadoSourceRuleMode.XPATH, "//div")),
            LegadoSourceRuleStageParser.split("@XPath://div"),
        )
        assertEquals(
            listOf(LegadoSourceRuleStage(LegadoSourceRuleMode.JSON, "$.books[*]")),
            LegadoSourceRuleStageParser.split("@Json:$.books[*]"),
        )
        assertEquals(
            listOf(LegadoSourceRuleStage(LegadoSourceRuleMode.JSON, "$['items']")),
            LegadoSourceRuleStageParser.split("$['items']"),
        )
        assertEquals(
            listOf(LegadoSourceRuleStage(LegadoSourceRuleMode.DEFAULT, "@CSS:div.item@text")),
            LegadoSourceRuleStageParser.split("@CSS:div.item@text"),
        )
        assertEquals(
            listOf(LegadoSourceRuleStage(LegadoSourceRuleMode.DEFAULT, "div.card")),
            LegadoSourceRuleStageParser.split("@@div.card"),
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
    @Test
    fun keepsInlineJsBeforeFinalWebJsStageInSourceOrder() {
        assertEquals(
            listOf(
                LegadoSourceRuleStage(LegadoSourceRuleMode.JAVASCRIPT, "return 1;"),
                LegadoSourceRuleStage(LegadoSourceRuleMode.WEB_JAVASCRIPT, "document.title"),
            ),
            LegadoSourceRuleStageParser.split("<js>return 1;</js>@webjs:document.title"),
        )
    }

    @Test
    fun marksCaptureInterpolationAsRegexAndPreservesReplacementSuffix() {
        assertEquals(
            listOf(
                LegadoSourceRuleStage(
                    mode = LegadoSourceRuleMode.REGEX,
                    rule = "chapter-$1",
                    replacementRegex = "\\s+",
                    replacement = " ",
                    replaceFirst = true,
                ),
            ),
            LegadoSourceRuleStageParser.split("chapter-$1##\\\\s+## ###"),
        )
    }

    @Test
    fun captureInterpolationMatchesUpstreamListAndNonListFallbacks() {
        assertEquals(
            "chapter-Alpha",
            LegadoSourceRuleCaptureInterpolator.interpolate(
                "chapter-$1",
                listOf("full match", "Alpha"),
            ),
        )
        assertEquals(
            "chapter-$1",
            LegadoSourceRuleCaptureInterpolator.interpolate("chapter-$1", "scalar input"),
        )
        assertEquals(
            "chapter-",
            LegadoSourceRuleCaptureInterpolator.interpolate("chapter-$1", emptyList<String>()),
        )
    }

}
